package com.example.notifications

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.MainActivity
import com.example.R
import com.example.data.repository.Coupon
import com.example.data.repository.CouponReminders
import com.example.data.repository.CouponStore
import com.example.data.repository.LocalShoppingStorage
import com.example.util.AppLanguage
import com.example.util.Strings
import java.util.concurrent.TimeUnit

/**
 * v54.44：優惠券到期提醒（本地 only）。
 * 提醒時機：到期前 3 日同到期當日各一次；同一張券同一種提醒唔重複發。
 * 由每日一次嘅 Worker 同開 app 時嘅即時檢查一齊觸發，共用去重記錄。
 */
object CouponNotifier {
    private const val TAG = "CouponNotifier"
    const val CHANNEL_ID = "coupon_reminders"
    const val EXTRA_OPEN_COUPONS = "extra_open_coupons"
    private const val COUPON_REMINDER_NOTIFICATION_ID = 4501

    fun ensureChannel(context: Context, lang: AppLanguage = AppLanguage.ZH) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                ?: return
            val name = if (lang == AppLanguage.EN) {
                "Coupon Expiry Reminders"
            } else {
                "優惠券到期提醒"
            }
            val desc = if (lang == AppLanguage.EN) {
                "Reminds you 3 days before and on the day a coupon expires."
            } else {
                "優惠券到期前 3 日同到期當日提醒你。"
            }
            val channel = NotificationChannel(
                CHANNEL_ID,
                name,
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = desc
            }
            manager.createNotificationChannel(channel)
        }
    }

    /**
     * 即刻檢查所有優惠券，發出今刻到期嘅提醒（去重後）。
     * 回傳今次實際發出咗幾多張券嘅提醒（0 = 冇嘢要提醒）。
     * Worker 同開 app 時都 call 呢個，共用同一份去重記錄。
     */
    fun checkAndNotifyNow(context: Context): Int {
        val appContext = context.applicationContext
        if (!PriceAlertNotifier.hasNotificationPermission(appContext)) {
            Log.d(TAG, "POST_NOTIFICATIONS permission not granted; skipping coupon reminders.")
            return 0
        }
        val now = System.currentTimeMillis()
        val coupons = CouponStore(appContext).load()
        if (coupons.isEmpty()) return 0

        val localStore = LocalShoppingStorage(appContext)
        val lang = localStore.loadLanguage()
        val notified = localStore.loadNotifiedCouponReminders().toMutableMap()

        // 每張券最多一種提醒係今刻到期（3 日前／當日唔會同一日）
        val due = coupons.mapNotNull { coupon ->
            val kinds = CouponReminders.dueKinds(coupon, now)
            val freshKind = kinds.firstOrNull { kind -> notified["${coupon.id}|$kind"] == null }
            if (freshKind != null) coupon to freshKind else null
        }
        if (due.isEmpty()) return 0

        notifyCouponReminders(
            context = appContext,
            due = due,
            nowMillis = now,
            lang = lang
        )
        due.forEach { (coupon, kind) ->
            notified["${coupon.id}|$kind"] = now
        }
        localStore.saveNotifiedCouponReminders(notified)
        Log.i(TAG, "Coupon reminders sent: ${due.size}")
        return due.size
    }

    fun notifyCouponReminders(
        context: Context,
        due: List<Pair<Coupon, String>>,
        nowMillis: Long = System.currentTimeMillis(),
        lang: AppLanguage = AppLanguage.ZH
    ) {
        if (due.isEmpty()) return
        if (!PriceAlertNotifier.hasNotificationPermission(context)) return

        ensureChannel(context, lang)

        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_OPEN_COUPONS, true)
        }
        val pendingFlags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        val pendingIntent = PendingIntent.getActivity(
            context, COUPON_REMINDER_NOTIFICATION_ID, intent, pendingFlags
        )

        val title = Strings.couponNotifyTitle(lang)
        val lines = due.take(5).map { (coupon, kind) ->
            Strings.couponNotifyLine(lang, coupon.store, coupon.title, kind)
        }
        val body = lines.joinToString("；")

        val builder = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_price_alert)
            .setContentTitle(title)
            .setContentText(body)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setContentIntent(pendingIntent)

        if (lines.size > 1) {
            val inbox = NotificationCompat.InboxStyle().setBigContentTitle(title)
            lines.forEach { inbox.addLine(it) }
            builder.setStyle(inbox)
        } else {
            builder.setStyle(NotificationCompat.BigTextStyle().bigText(body))
        }

        try {
            NotificationManagerCompat.from(context)
                .notify(COUPON_REMINDER_NOTIFICATION_ID, builder.build())
        } catch (se: SecurityException) {
            Log.w(TAG, "Notification security exception", se)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to post coupon reminder notification", e)
        }
    }
}

class CouponReminderWorker(
    appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {

    companion object {
        private const val TAG = "CouponReminderWorker"
        const val UNIQUE_WORK_NAME = "coupon_reminder_periodic"
    }

    override suspend fun doWork(): Result {
        return try {
            CouponNotifier.checkAndNotifyNow(applicationContext)
            // 順手同步排程：冇有效優惠券就唔使再每日跑
            val now = System.currentTimeMillis()
            val hasActive = CouponStore(applicationContext).load()
                .any { CouponReminders.isActive(it, now) }
            CouponReminderScheduler.syncSchedule(applicationContext, hasActive)
            Result.success()
        } catch (e: Exception) {
            Log.e(TAG, "Coupon reminder worker failed", e)
            Result.retry()
        }
    }
}

object CouponReminderScheduler {
    /** 有有效優惠券先排每日一次檢查；冇就取消，唔嘥電。 */
    fun syncSchedule(context: Context, hasActiveCoupons: Boolean) {
        val workManager = WorkManager.getInstance(context.applicationContext)
        if (hasActiveCoupons) {
            val request = PeriodicWorkRequestBuilder<CouponReminderWorker>(24, TimeUnit.HOURS)
                .build()
            workManager.enqueueUniquePeriodicWork(
                CouponReminderWorker.UNIQUE_WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                request
            )
        } else {
            workManager.cancelUniqueWork(CouponReminderWorker.UNIQUE_WORK_NAME)
        }
    }
}
