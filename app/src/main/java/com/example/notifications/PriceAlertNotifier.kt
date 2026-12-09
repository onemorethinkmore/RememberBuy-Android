package com.example.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.data.model.PriceWatchItem
import com.example.util.Strings
import com.example.util.AppLanguage

object PriceAlertNotifier {
    private const val TAG = "PriceAlertNotifier"
    const val CHANNEL_ID = "price_watch_deals"
    const val EXTRA_OPEN_PRICE_MONITOR = "extra_open_price_monitor"
    private const val SUMMARY_NOTIFICATION_ID = 4201
    private const val WATCH_SPECIALS_NOTIFICATION_ID = 4202
    private const val KEYWORD_SPECIALS_NOTIFICATION_ID = 4203

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun ensureChannel(context: Context, lang: AppLanguage = AppLanguage.ZH) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                ?: return
            val name = if (lang == AppLanguage.EN) {
                "Supermarket Deal Alerts"
            } else {
                "百佳・惠康特價通知"
            }
            val desc = if (lang == AppLanguage.EN) {
                "Alerts when tracked Wellcome or PARKnSHOP items go on sale or drop in price."
            } else {
                "當追蹤的商品於百佳或惠康有優惠、特價或減價時發出通知。"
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

    fun notifyDeals(
        context: Context,
        deals: List<PriceWatchItem>,
        lang: AppLanguage = AppLanguage.ZH
    ) {
        if (deals.isEmpty()) return
        if (!hasNotificationPermission(context)) {
            Log.d(TAG, "POST_NOTIFICATIONS permission not granted; skipping system notification.")
            return
        }

        ensureChannel(context, lang)

        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_OPEN_PRICE_MONITOR, true)
        }
        val pendingFlags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        val pendingIntent = PendingIntent.getActivity(context, 4201, intent, pendingFlags)

        val first = deals.first()
        val title = if (deals.size == 1) {
            if (lang == AppLanguage.EN) {
                "Supermarket Deal: ${first.productName}"
            } else {
                "超市特價通知：${first.productName}"
            }
        } else {
            if (lang == AppLanguage.EN) {
                "${deals.size} Tracked Products Have Deals!"
            } else {
                "發現 ${deals.size} 項追蹤商品特價／減價！"
            }
        }

        val body = if (deals.size == 1) {
            first.alertSummary?.takeIf { it.isNotBlank() }
                ?: if (lang == AppLanguage.EN) "Price update at Wellcome / PARKnSHOP" else "百佳／惠康發現最新優惠價"
        } else {
            deals.take(3).joinToString("；") { item ->
                val detail = item.alertSummary?.takeIf { it.isNotBlank() }
                    ?: item.lastLowestPrice?.let { "HK$${String.format("%.1f", it)}" }
                    ?: "有特價"
                "${item.productName}（$detail）"
            }
        }

        val builder = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_price_alert)
            .setContentTitle(title)
            .setContentText(body)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setContentIntent(pendingIntent)

        if (deals.size > 1) {
            val inbox = NotificationCompat.InboxStyle().setBigContentTitle(title)
            deals.take(5).forEach { deal ->
                val line = "${deal.productName} — ${deal.alertSummary ?: "有特價"}"
                inbox.addLine(line)
            }
            builder.setStyle(inbox)
        } else {
            builder.setStyle(NotificationCompat.BigTextStyle().bigText(body))
        }

        try {
            NotificationManagerCompat.from(context).notify(SUMMARY_NOTIFICATION_ID, builder.build())
        } catch (se: SecurityException) {
            Log.w(TAG, "Notification security exception", se)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to post deal notification", e)
        }
    }

    /**
     * v54.24：關注貨品出現喺今日特價清單嘅通知。
     * lines 每行一件，例如「維他奶豆奶 惠康 $18.90 買1件送1件」。
     */
    fun notifyWatchSpecials(
        context: Context,
        lines: List<String>,
        lang: AppLanguage = AppLanguage.ZH
    ) = notifySpecialLines(
        context, lines, lang,
        title = Strings.watchSpecialsNotifyTitle(lang),
        notificationId = WATCH_SPECIALS_NOTIFICATION_ID
    )

    /**
     * v54.31：訂閱關鍵字出現喺今日特價清單嘅通知。
     * lines 每行一件，例如「咖啡：雀巢咖啡 惠康 $42.90 買2件$80」。
     */
    fun notifyKeywordSpecials(
        context: Context,
        lines: List<String>,
        lang: AppLanguage = AppLanguage.ZH
    ) = notifySpecialLines(
        context, lines, lang,
        title = Strings.keywordSubsNotifyTitle(lang),
        notificationId = KEYWORD_SPECIALS_NOTIFICATION_ID
    )

    private fun notifySpecialLines(
        context: Context,
        lines: List<String>,
        lang: AppLanguage,
        title: String,
        notificationId: Int
    ) {
        if (lines.isEmpty()) return
        if (!hasNotificationPermission(context)) {
            Log.d(TAG, "POST_NOTIFICATIONS permission not granted; skipping specials notification.")
            return
        }

        ensureChannel(context, lang)

        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_OPEN_PRICE_MONITOR, true)
        }
        val pendingFlags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        val pendingIntent = PendingIntent.getActivity(context, notificationId, intent, pendingFlags)

        val body = lines.take(3).joinToString("；")

        val builder = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_price_alert)
            .setContentTitle(title)
            .setContentText(body)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setContentIntent(pendingIntent)

        if (lines.size > 1) {
            val inbox = NotificationCompat.InboxStyle().setBigContentTitle(title)
            lines.take(5).forEach { inbox.addLine(it) }
            builder.setStyle(inbox)
        } else {
            builder.setStyle(NotificationCompat.BigTextStyle().bigText(body))
        }

        try {
            NotificationManagerCompat.from(context)
                .notify(notificationId, builder.build())
        } catch (se: SecurityException) {
            Log.w(TAG, "Notification security exception", se)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to post watch specials notification", e)
        }
    }
}
