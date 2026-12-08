package com.example.notifications

import android.content.Context
import android.util.Log
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.data.repository.LocalShoppingStorage
import com.example.data.repository.PriceHistoryStore
import com.example.data.repository.PriceMonitorEngine
import com.example.data.repository.ShoppingRepository
import com.example.data.repository.SupermarketPriceRepository
import com.example.data.repository.WatchSpecialsMatcher
import com.example.util.AppLanguage
import java.util.Locale
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import java.util.concurrent.TimeUnit

class PriceMonitorWorker(
    appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {

    companion object {
        private const val TAG = "PriceMonitorWorker"
        const val UNIQUE_WORK_NAME = "supermarket_price_monitor_periodic"
    }

    override suspend fun doWork(): Result {
        val localStore = LocalShoppingStorage(applicationContext)
        if (!localStore.isPriceMonitorNotificationsEnabled()) {
            return Result.success()
        }

        val currentUid = runCatching { Firebase.auth.currentUser?.uid }.getOrNull() ?: "guest_user"
        val watches = localStore.loadPriceWatches(currentUid)
        if (watches.isEmpty()) {
            return Result.success()
        }

        return try {
            val batch = PriceMonitorEngine.checkAllWatches(applicationContext, watches)
            localStore.savePriceWatches(currentUid, batch.updatedItems)
            localStore.saveLastPriceCheckMillis(System.currentTimeMillis())

            // v54.20：背景 6 小時查價成功後，同樣記錄本地價錢歷史快照
            runCatching {
                val historyStore = PriceHistoryStore(applicationContext)
                batch.updatedItems.forEach { updated ->
                    if (updated.id.isNotBlank()) {
                        historyStore.recordSnapshot(
                            watchId = updated.id,
                            wellcomePrice = updated.lastWellcomePrice,
                            parknshopPrice = updated.lastParknshopPrice,
                            lowestPrice = updated.lastLowestPrice,
                            atMillis = updated.lastCheckedAtMillis.takeIf { it > 0 }
                                ?: System.currentTimeMillis()
                        )
                    }
                }
            }.onFailure { e -> Log.w(TAG, "Failed to record price history", e) }

            if (currentUid != "guest_user") {
                val repo = runCatching { ShoppingRepository(applicationContext) }.getOrNull()
                if (repo != null) {
                    batch.updatedItems.forEach { updated ->
                        if (updated.id.isNotBlank()) {
                            runCatching { repo.updatePriceWatch(currentUid, updated) }
                        }
                    }
                }
            }

            if (batch.newlyTriggeredDeals.isNotEmpty()) {
                PriceAlertNotifier.notifyDeals(
                    context = applicationContext,
                    deals = batch.newlyTriggeredDeals,
                    lang = localStore.loadLanguage()
                )
            }

            // v54.24：關注貨品有特價即通知 — 同一輪 6 小時檢查入面，
            // 拎今日特價清單（共用 OPW 6 小時快取）同關注貨配對，
            // 新配對先通知；本地簽名去重，同一優惠唔重複通知。
            runCatching {
                if (PriceAlertNotifier.hasNotificationPermission(applicationContext)) {
                    val lang = localStore.loadLanguage()
                    // 同一輪已用舊路徑通知咗嘅關注貨唔再重複通知
                    val alreadyNotifiedWatchIds =
                        batch.newlyTriggeredDeals.map { it.id }.filter { it.isNotBlank() }.toSet()
                    val candidateWatches = batch.updatedItems.filter {
                        it.notifyOnPromo && it.id !in alreadyNotifiedWatchIds
                    }
                    if (candidateWatches.isNotEmpty()) {
                        val specials = SupermarketPriceRepository(applicationContext)
                            .loadTodaySpecials()
                        val matches = WatchSpecialsMatcher.matchAll(candidateWatches, specials)
                        val notified = localStore.loadNotifiedWatchSpecialSignatures()
                            .toMutableMap()
                        val fresh = matches.filter { it.signature !in notified }
                        if (fresh.isNotEmpty()) {
                            val lines = fresh.map { match ->
                                val special = match.special
                                val chainName = if (lang == AppLanguage.EN) {
                                    if (special.chainCode == "PARKNSHOP") "PARKnSHOP" else "Wellcome"
                                } else {
                                    special.chainNameZh
                                }
                                val priceText = special.price?.let {
                                    " $" + String.format(Locale.US, "%.2f", it)
                                } ?: ""
                                "${special.displayName} $chainName$priceText ${special.offerText}"
                                    .trim()
                            }
                            PriceAlertNotifier.notifyWatchSpecials(
                                context = applicationContext,
                                lines = lines,
                                lang = lang
                            )
                            val now = System.currentTimeMillis()
                            fresh.forEach { notified[it.signature] = now }
                            localStore.saveNotifiedWatchSpecialSignatures(notified)
                            Log.i(TAG, "Watch specials notified: ${fresh.size}")
                        }
                    }
                }
            }.onFailure { e -> Log.w(TAG, "Watch specials check failed", e) }
            Log.i(
                TAG,
                "Checked ${batch.checkedCount} watches (${batch.failedCount} failed), new deals=${batch.newlyTriggeredDeals.size}"
            )
            Result.success()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Price monitor worker failed", e)
            Result.retry()
        }
    }
}

object PriceMonitorScheduler {
    fun syncSchedule(
        context: Context,
        enabled: Boolean,
        hasWatchedItems: Boolean
    ) {
        val workManager = WorkManager.getInstance(context.applicationContext)
        if (enabled && hasWatchedItems) {
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()
            val request = PeriodicWorkRequestBuilder<PriceMonitorWorker>(6, TimeUnit.HOURS)
                .setConstraints(constraints)
                .build()
            workManager.enqueueUniquePeriodicWork(
                PriceMonitorWorker.UNIQUE_WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                request
            )
        } else {
            workManager.cancelUniqueWork(PriceMonitorWorker.UNIQUE_WORK_NAME)
        }
    }
}
