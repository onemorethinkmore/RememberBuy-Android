package com.example.backup

import android.content.Context
import android.util.Log
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.backup.model.ShoppingBackupPayload
import com.example.backup.model.ShoppingItemBackup
import com.example.backup.model.ShoppingListBackup
import com.example.data.repository.ShoppingRepository
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory

class WeeklyBackupWorker(
    appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {

    companion object {
        private const val TAG = "WeeklyBackupWorker"
    }

    override suspend fun doWork(): Result {
        Log.i(TAG, "Starting weekly automated Google Drive backup...")
        val prefs = BackupPreferences(applicationContext)

        val currentUser = Firebase.auth.currentUser
        if (currentUser == null) {
            Log.w(TAG, "User not signed in, skipping automated backup.")
            return Result.success()
        }

        val token = GoogleDriveAuthManager.getAccessTokenSilently(applicationContext)
        if (token.isNullOrBlank()) {
            Log.w(TAG, "Cannot get silent Google Drive access token. User authorization may have expired.")
            prefs.recordBackupFailure("需要重新授權 Google Drive")
            return Result.retry()
        }

        return try {
            val repository = ShoppingRepository(applicationContext)
            val (lists, items) = repository.getAllUserData(currentUser.uid)
            val storageItems = repository.getAllStorageItems(currentUser.uid)

            val payload = ShoppingBackupPayload.createClean(
                userId = currentUser.uid,
                userEmail = currentUser.email,
                lists = lists,
                items = items,
                storageItems = storageItems
            )

            val moshi = Moshi.Builder()
                .add(KotlinJsonAdapterFactory())
                .build()
            val adapter = moshi.adapter(ShoppingBackupPayload::class.java)
            val jsonString = adapter.toJson(payload)

            val driveService = GoogleDriveService()
            val uploadResult = driveService.uploadBackup(token, jsonString)

            if (uploadResult.isSuccess) {
                Log.i(TAG, "Weekly automated backup to Google Drive completed successfully!")
                prefs.recordBackupSuccess(payload.totalLists, payload.totalItems, "每週自動備份成功")
                Result.success()
            } else {
                val errorMsg = uploadResult.exceptionOrNull()?.message ?: "上傳失敗"
                Log.e(TAG, "Weekly automated backup failed: $errorMsg")
                prefs.recordBackupFailure(errorMsg)
                Result.retry()
            }
        } catch (e: Exception) {
            Log.e(TAG, "Exception during weekly automated backup", e)
            prefs.recordBackupFailure(e.localizedMessage ?: "備份異常")
            Result.retry()
        }
    }
}
