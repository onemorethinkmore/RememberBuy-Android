package com.example.backup

import android.content.Context
import android.content.SharedPreferences
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

data class LastBackupInfo(
    val timestamp: Long,
    val formattedTime: String,
    val status: String,
    val listCount: Int,
    val itemCount: Int
)

class BackupPreferences(context: Context) {
    private val prefs: SharedPreferences = context.getSharedPreferences("shopping_backup_prefs", Context.MODE_PRIVATE)

    companion object {
        const val KEY_WEEKLY_ENABLED = "weekly_backup_enabled"
        const val KEY_LAST_TIMESTAMP = "last_backup_timestamp"
        const val KEY_LAST_STATUS = "last_backup_status"
        const val KEY_LAST_LIST_COUNT = "last_backup_list_count"
        const val KEY_LAST_ITEM_COUNT = "last_backup_item_count"
        const val KEY_LOCAL_LAST_TIMESTAMP = "local_last_backup_timestamp"
        const val KEY_LOCAL_LAST_LIST_COUNT = "local_last_backup_list_count"
        const val KEY_LOCAL_LAST_ITEM_COUNT = "local_last_backup_item_count"
        const val LOCAL_BACKUP_FILE_NAME = "local_shopping_backup.json"
        const val WORK_NAME_WEEKLY_BACKUP = "weekly_shopping_backup_work"
    }

    var isWeeklyBackupEnabled: Boolean
        get() = prefs.getBoolean(KEY_WEEKLY_ENABLED, false)
        set(value) = prefs.edit().putBoolean(KEY_WEEKLY_ENABLED, value).apply()

    fun recordBackupSuccess(listCount: Int, itemCount: Int, status: String = "備份成功") {
        val now = System.currentTimeMillis()
        prefs.edit()
            .putLong(KEY_LAST_TIMESTAMP, now)
            .putString(KEY_LAST_STATUS, status)
            .putInt(KEY_LAST_LIST_COUNT, listCount)
            .putInt(KEY_LAST_ITEM_COUNT, itemCount)
            .apply()
    }

    fun recordBackupFailure(error: String) {
        prefs.edit()
            .putString(KEY_LAST_STATUS, "失敗: $error")
            .apply()
    }

    fun recordLocalBackupSuccess(listCount: Int, itemCount: Int) {
        val now = System.currentTimeMillis()
        prefs.edit()
            .putLong(KEY_LOCAL_LAST_TIMESTAMP, now)
            .putInt(KEY_LOCAL_LAST_LIST_COUNT, listCount)
            .putInt(KEY_LOCAL_LAST_ITEM_COUNT, itemCount)
            .apply()
    }

    fun getLastLocalBackupInfo(): LastBackupInfo? {
        val ts = prefs.getLong(KEY_LOCAL_LAST_TIMESTAMP, 0L)
        if (ts <= 0L) return null
        val listCount = prefs.getInt(KEY_LOCAL_LAST_LIST_COUNT, 0)
        val itemCount = prefs.getInt(KEY_LOCAL_LAST_ITEM_COUNT, 0)
        val formatted = SimpleDateFormat("yyyy/MM/dd HH:mm", Locale.getDefault()).format(Date(ts))
        return LastBackupInfo(
            timestamp = ts,
            formattedTime = formatted,
            status = "已儲存於本機",
            listCount = listCount,
            itemCount = itemCount
        )
    }

    fun getLastBackupInfo(): LastBackupInfo? {
        val ts = prefs.getLong(KEY_LAST_TIMESTAMP, 0L)
        if (ts <= 0L) return null
        val status = prefs.getString(KEY_LAST_STATUS, "成功") ?: "成功"
        val listCount = prefs.getInt(KEY_LAST_LIST_COUNT, 0)
        val itemCount = prefs.getInt(KEY_LAST_ITEM_COUNT, 0)
        val formatted = SimpleDateFormat("yyyy/MM/dd HH:mm", Locale.getDefault()).format(Date(ts))
        return LastBackupInfo(
            timestamp = ts,
            formattedTime = formatted,
            status = status,
            listCount = listCount,
            itemCount = itemCount
        )
    }

    /**
     * Schedules or cancels the weekly periodic backup WorkManager task.
     */
    fun updateWeeklyBackupSchedule(context: Context, enable: Boolean) {
        val workManager = WorkManager.getInstance(context)
        if (enable) {
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()

            // 7 days periodic work request
            val backupWorkRequest = PeriodicWorkRequestBuilder<WeeklyBackupWorker>(7, TimeUnit.DAYS)
                .setConstraints(constraints)
                .build()

            workManager.enqueueUniquePeriodicWork(
                WORK_NAME_WEEKLY_BACKUP,
                ExistingPeriodicWorkPolicy.UPDATE,
                backupWorkRequest
            )
        } else {
            workManager.cancelUniqueWork(WORK_NAME_WEEKLY_BACKUP)
        }
    }
}
