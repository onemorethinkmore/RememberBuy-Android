package com.example.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.RemoteViews
import com.example.MainActivity
import com.example.R

/**
 * v54.33 主頁小工具：app 將最新數字寫入 SharedPreferences 快照，
 * widget 只讀快照（唔使登入、唔使網絡、唔會作假數字）。
 * 未有快照嘅數字（-1）就唔顯示嗰行。
 */
object WidgetSnapshotStore {
    private const val PREFS = "widget_snapshot"
    private const val KEY_UNPURCHASED = "unpurchased_count"
    private const val KEY_LIST_NAME = "list_name"
    private const val KEY_SPECIALS = "specials_count"
    private const val KEY_WATCH_MATCHES = "watch_matches"
    private const val KEY_KEYWORD_MATCHES = "keyword_matches"
    private const val KEY_LANG_EN = "lang_en"
    private const val KEY_UPDATED_AT = "updated_at"

    data class Snapshot(
        val unpurchasedCount: Int = -1,
        val listName: String = "",
        val specialsCount: Int = -1,
        val watchMatches: Int = -1,
        val keywordMatches: Int = -1,
        val langEn: Boolean = false,
        val updatedAt: Long = 0L
    )

    fun read(context: Context): Snapshot {
        val p = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        return Snapshot(
            unpurchasedCount = p.getInt(KEY_UNPURCHASED, -1),
            listName = p.getString(KEY_LIST_NAME, "").orEmpty(),
            specialsCount = p.getInt(KEY_SPECIALS, -1),
            watchMatches = p.getInt(KEY_WATCH_MATCHES, -1),
            keywordMatches = p.getInt(KEY_KEYWORD_MATCHES, -1),
            langEn = p.getBoolean(KEY_LANG_EN, false),
            updatedAt = p.getLong(KEY_UPDATED_AT, 0L)
        )
    }

    /** 清單未購數量（ViewModel 收集清單商品時寫入） */
    fun writeListState(context: Context, unpurchasedCount: Int, listName: String, langEn: Boolean) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putInt(KEY_UNPURCHASED, unpurchasedCount)
            .putString(KEY_LIST_NAME, listName)
            .putBoolean(KEY_LANG_EN, langEn)
            .putLong(KEY_UPDATED_AT, System.currentTimeMillis())
            .apply()
        requestUpdate(context)
    }

    /** 今日特價總數 + 關注/訂閱配對數（開特價頁或背景查價時寫入） */
    fun writeSpecialsState(
        context: Context,
        specialsCount: Int,
        watchMatches: Int,
        keywordMatches: Int
    ) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putInt(KEY_SPECIALS, specialsCount)
            .putInt(KEY_WATCH_MATCHES, watchMatches)
            .putInt(KEY_KEYWORD_MATCHES, keywordMatches)
            .putLong(KEY_UPDATED_AT, System.currentTimeMillis())
            .apply()
        requestUpdate(context)
    }

    fun requestUpdate(context: Context) {
        runCatching {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(
                ComponentName(context, RememberBuyWidgetProvider::class.java)
            )
            if (ids.isNotEmpty()) {
                val intent = Intent(context, RememberBuyWidgetProvider::class.java).apply {
                    action = AppWidgetManager.ACTION_APPWIDGET_UPDATE
                    putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, ids)
                }
                context.sendBroadcast(intent)
            }
        }
    }
}

class RememberBuyWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        appWidgetIds.forEach { id ->
            val options = appWidgetManager.getAppWidgetOptions(id)
            updateWidget(context, appWidgetManager, id, options)
        }
    }

    override fun onAppWidgetOptionsChanged(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: Bundle
    ) {
        updateWidget(context, appWidgetManager, appWidgetId, newOptions)
    }

    private fun updateWidget(
        context: Context,
        manager: AppWidgetManager,
        widgetId: Int,
        options: Bundle?
    ) {
        val minWidth = options?.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 0) ?: 0
        val medium = minWidth >= 250
        val snap = WidgetSnapshotStore.read(context)
        val en = snap.langEn

        val views = RemoteViews(
            context.packageName,
            if (medium) R.layout.widget_rememberbuy_medium else R.layout.widget_rememberbuy_small
        )

        views.setTextViewText(R.id.widget_app_name, if (en) "RememberBuy" else "記住買")

        val unpurchasedText = when {
            snap.unpurchasedCount < 0 ->
                if (en) "Open the app to sync" else "開 app 同步清單"
            snap.listName.isNotBlank() ->
                if (en) "${snap.listName}: ${snap.unpurchasedCount} to buy"
                else "${snap.listName} 未購 ${snap.unpurchasedCount} 件"
            else ->
                if (en) "${snap.unpurchasedCount} items to buy"
                else "清單未購 ${snap.unpurchasedCount} 件"
        }
        views.setTextViewText(R.id.widget_unpurchased, unpurchasedText)

        if (medium) {
            if (snap.specialsCount >= 0) {
                views.setViewVisibility(R.id.widget_specials, View.VISIBLE)
                views.setTextViewText(
                    R.id.widget_specials,
                    if (en) "Today's specials: ${snap.specialsCount}"
                    else "今日特價 ${snap.specialsCount} 件"
                )
            } else {
                views.setViewVisibility(R.id.widget_specials, View.GONE)
            }

            val matchParts = mutableListOf<String>()
            if (snap.watchMatches > 0) {
                matchParts += if (en) "Watched on offer: ${snap.watchMatches}"
                else "關注中有特價 ${snap.watchMatches} 件"
            }
            if (snap.keywordMatches > 0) {
                matchParts += if (en) "Keyword matches: ${snap.keywordMatches}"
                else "訂閱配對 ${snap.keywordMatches} 件"
            }
            if (matchParts.isNotEmpty()) {
                views.setViewVisibility(R.id.widget_matches, View.VISIBLE)
                views.setTextViewText(R.id.widget_matches, matchParts.joinToString(" · "))
            } else {
                views.setViewVisibility(R.id.widget_matches, View.GONE)
            }
        }

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pending = PendingIntent.getActivity(
            context,
            widgetId,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        views.setOnClickPendingIntent(R.id.widget_root, pending)

        manager.updateAppWidget(widgetId, views)
    }
}
