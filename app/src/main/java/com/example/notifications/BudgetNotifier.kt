package com.example.notifications

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.example.MainActivity
import com.example.R
import com.example.data.model.ScannedReceipt
import com.example.data.repository.MonthlyBudgetLogic
import com.example.data.repository.MonthlyBudgetStore
import com.example.util.AppLanguage
import com.example.util.Strings

/**
 * v54.58 每月預算提醒：新收據令今個月開支跨過預算 80%／100% 嗰陣，
 * 發一個本地通知（每個門檻每個月最多一次，去重存 app_settings）。
 * 冇設定預算就乜都唔做；通知權限跟現有（PriceAlertNotifier 同一個檢查）。
 */
object BudgetNotifier {
    private const val TAG = "BudgetNotifier"
    private const val NOTIFICATION_ID = 4204

    /**
     * 收據有變（新儲存／修改）之後叫呢度：比較變之前同之後嘅今個月總額，
     * 新跨過門檻而且今個月未提醒過就發通知。一次過跨晒兩個門檻
     * 只發最高嗰個（100%），兩個都記低已提醒，唔會之後再補發 80%。
     */
    fun checkAfterReceiptChange(
        context: Context,
        beforeReceipts: List<ScannedReceipt>,
        afterReceipts: List<ScannedReceipt>,
        lang: AppLanguage = AppLanguage.ZH
    ) {
        val appCtx = context.applicationContext ?: context
        val store = MonthlyBudgetStore(appCtx)
        val budget = store.loadBudget() ?: return
        val now = System.currentTimeMillis()
        val beforeTotal = MonthlyBudgetLogic.thisMonthTotal(beforeReceipts, now)
        val afterTotal = MonthlyBudgetLogic.thisMonthTotal(afterReceipts, now)
        val crossed = MonthlyBudgetLogic.crossedThresholds(beforeTotal, afterTotal, budget)
        if (crossed.isEmpty()) return

        val monthKey = MonthlyBudgetLogic.monthKey(now)
        val notified = MonthlyBudgetLogic.pruneNotified(store.loadNotified(), now).toMutableSet()
        val fresh = crossed.filter {
            MonthlyBudgetLogic.notifiedKey(monthKey, it) !in notified
        }
        // 無論發唔發到通知（例如未俾通知權限），都記低已處理，
        // 唔好每儲存一張收據就再試一次。
        crossed.forEach { notified += MonthlyBudgetLogic.notifiedKey(monthKey, it) }
        store.saveNotified(notified)
        if (fresh.isEmpty()) return
        if (!PriceAlertNotifier.hasNotificationPermission(appCtx)) {
            Log.d(TAG, "POST_NOTIFICATIONS permission not granted; skipping budget notification.")
            return
        }

        val threshold = fresh.max()
        PriceAlertNotifier.ensureChannel(appCtx, lang)
        val intent = Intent(appCtx, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingFlags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        val pendingIntent = PendingIntent.getActivity(appCtx, NOTIFICATION_ID, intent, pendingFlags)

        val spentText = PriceDropDedup.formatHkPrice(afterTotal)
        val budgetText = PriceDropDedup.formatHkPrice(budget)
        val title = if (threshold >= 100) {
            Strings.budgetNotifyOverTitle(lang)
        } else {
            Strings.budgetNotifyNearTitle(lang)
        }
        val body = Strings.budgetNotifyBody(lang, spentText, budgetText)

        val builder = NotificationCompat.Builder(appCtx, PriceAlertNotifier.CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_price_alert)
            .setContentTitle(title)
            .setContentText(body)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setContentIntent(pendingIntent)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))

        try {
            NotificationManagerCompat.from(appCtx).notify(NOTIFICATION_ID, builder.build())
        } catch (se: SecurityException) {
            Log.w(TAG, "Notification security exception", se)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to post budget notification", e)
        }
    }
}
