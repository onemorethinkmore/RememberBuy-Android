package com.example.backup

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.util.Log
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.IntentSenderRequest
import com.google.android.gms.auth.api.identity.AuthorizationClient
import com.google.android.gms.auth.api.identity.AuthorizationRequest
import com.google.android.gms.auth.api.identity.Identity
import com.google.android.gms.common.api.Scope
import kotlinx.coroutines.tasks.await

object GoogleDriveAuthManager {
    private const val TAG = "GoogleDriveAuthManager"
    const val DRIVE_FILE_SCOPE = "https://www.googleapis.com/auth/drive.file"

    private fun buildAuthorizationRequest(): AuthorizationRequest {
        return AuthorizationRequest.builder()
            .setRequestedScopes(listOf(Scope(DRIVE_FILE_SCOPE)))
            .build()
    }

    private fun hasDriveFileScope(grantedScopes: List<String>): Boolean {
        return grantedScopes.any { it.contains("drive.file") || it == DRIVE_FILE_SCOPE }
    }

    /**
     * Silently attempts to obtain an access token without showing UI.
     * Useful for background tasks like WeeklyBackupWorker and startup checks.
     */
    suspend fun getAccessTokenSilently(context: Context): String? {
        return try {
            val authClient: AuthorizationClient = Identity.getAuthorizationClient(context)
            val authResult = authClient.authorize(buildAuthorizationRequest()).await()
            if (!authResult.hasResolution()) {
                val granted = authResult.grantedScopes
                if (granted.isNotEmpty() && !hasDriveFileScope(granted)) {
                    Log.w(TAG, "Silent authorization missing drive.file scope: $granted")
                    return null
                }
                val token = authResult.accessToken
                Log.d(TAG, "Silent authorization succeeded, token available: ${!token.isNullOrBlank()}")
                token
            } else {
                Log.d(TAG, "Authorization requires user interaction")
                null
            }
        } catch (e: Exception) {
            Log.w(TAG, "Silent authorization failed: ${e.message}")
            null
        }
    }

    /**
     * Interactive authorization flow initiated from an Activity.
     * If user interaction is required, launches the IntentSender via the provided launcher.
     * If already authorized, calls onTokenReady immediately.
     */
    fun requestAuthorization(
        activity: Activity,
        launcher: ActivityResultLauncher<IntentSenderRequest>,
        onTokenReady: (String) -> Unit,
        onError: (String) -> Unit
    ) {
        try {
            val authClient = Identity.getAuthorizationClient(activity)
            val request = buildAuthorizationRequest()

            authClient.authorize(request)
                .addOnSuccessListener { result ->
                    if (result.hasResolution()) {
                        val pendingIntent = result.pendingIntent
                        if (pendingIntent != null) {
                            try {
                                val intentSenderRequest = IntentSenderRequest.Builder(pendingIntent.intentSender).build()
                                launcher.launch(intentSenderRequest)
                            } catch (e: Exception) {
                                Log.e(TAG, "Failed to launch resolution intent", e)
                                onError("啟動授權視窗失敗: ${e.message}")
                            }
                        } else {
                            onError("無法取得授權跳轉視窗")
                        }
                    } else {
                        val granted = result.grantedScopes
                        val token = result.accessToken
                        if (granted.isNotEmpty() && !hasDriveFileScope(granted)) {
                            Log.w(TAG, "Granted scopes missing drive.file: $granted")
                            onError("未勾選允許存取 Google Drive 檔案權限，請重新授權並勾選權限項目")
                        } else if (!token.isNullOrBlank()) {
                            onTokenReady(token)
                        } else {
                            onError("未取得 Google Drive 存取權限")
                        }
                    }
                }
                .addOnFailureListener { e ->
                    Log.e(TAG, "Authorization request failed", e)
                    onError("請求 Google Drive 授權失敗: ${e.localizedMessage ?: "未知錯誤"}")
                }
        } catch (e: Exception) {
            Log.e(TAG, "Exception during requestAuthorization", e)
            onError(e.localizedMessage ?: "授權發生異常")
        }
    }

    /**
     * Parses the result Intent from the ActivityResultLauncher.
     */
    fun extractAccessTokenFromIntent(context: Context, data: Intent?): String? {
        return try {
            val authClient = Identity.getAuthorizationClient(context)
            val authResult = authClient.getAuthorizationResultFromIntent(data)
            val granted = authResult.grantedScopes
            if (granted.isNotEmpty() && !hasDriveFileScope(granted)) {
                Log.w(TAG, "Intent authorization result missing drive.file scope: $granted")
                return null
            }
            authResult.accessToken
        } catch (e: Exception) {
            Log.e(TAG, "Failed to parse access token from intent", e)
            null
        }
    }
}
