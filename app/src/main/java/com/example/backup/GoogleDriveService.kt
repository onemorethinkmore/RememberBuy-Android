package com.example.backup

import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.io.IOException
import java.util.concurrent.TimeUnit

data class DriveFileInfo(
    val id: String,
    val name: String,
    val modifiedTime: String? = null,
    val size: Long = 0L
)

class GoogleDriveService(
    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .build()
) {
    companion object {
        private const val TAG = "GoogleDriveService"
        const val BACKUP_FILE_NAME = "ShoppingList_Backup.json"
        private const val DRIVE_FILES_URL = "https://www.googleapis.com/drive/v3/files"
        private const val DRIVE_UPLOAD_URL = "https://www.googleapis.com/upload/drive/v3/files"
    }

    private fun parseDriveHttpError(actionLabel: String, httpCode: Int, errorBody: String): IOException {
        var reason = ""
        var message = ""
        var status = ""
        try {
            if (errorBody.isNotBlank()) {
                val root = JSONObject(errorBody)
                val errObj = root.optJSONObject("error")
                if (errObj != null) {
                    message = errObj.optString("message", "")
                    status = errObj.optString("status", "")
                    val errorsArr = errObj.optJSONArray("errors")
                    if (errorsArr != null && errorsArr.length() > 0) {
                        reason = errorsArr.getJSONObject(0).optString("reason", "")
                    }
                }
            }
        } catch (_: Exception) {
            // Non-JSON response body
        }

        val combined = "$reason $status $message $errorBody".lowercase()
        val detail = when {
            combined.contains("accessnotconfigured") ||
                combined.contains("service_disabled") ||
                combined.contains("has not been used in project") ||
                combined.contains("drive api") && combined.contains("disabled") ->
                "Google Cloud 專案尚未啟用 Google Drive API，請至 Google Cloud Console 啟用「Google Drive API」"

            combined.contains("insufficientpermissions") ||
                combined.contains("access_token_scope_insufficient") ||
                combined.contains("insufficient authentication scopes") ->
                "未授予 Google Drive 檔案存取權限，請重新授權並勾選允許存取 Google Drive"

            combined.contains("storagequotaexceeded") ||
                combined.contains("quota") && combined.contains("exceeded") ->
                "Google Drive 雲端儲存空間已滿，無法寫入備份"

            reason.isNotBlank() && message.isNotBlank() -> "$reason ($message)"
            message.isNotBlank() -> message
            reason.isNotBlank() -> reason
            else -> ""
        }

        val fullMsg = if (detail.isNotBlank()) {
            "$actionLabel: HTTP $httpCode（$detail）"
        } else {
            "$actionLabel: HTTP $httpCode"
        }
        return IOException(fullMsg)
    }

    // Search for an existing backup file in Google Drive
    suspend fun findBackupFile(accessToken: String, fileName: String = BACKUP_FILE_NAME): Result<DriveFileInfo?> =
        withContext(Dispatchers.IO) {
            try {
                val query = "name = '$fileName' and trashed = false"
                val url = "$DRIVE_FILES_URL?q=${java.net.URLEncoder.encode(query, "UTF-8")}&fields=files(id,name,modifiedTime,size)"
                val request = Request.Builder()
                    .url(url)
                    .addHeader("Authorization", "Bearer $accessToken")
                    .get()
                    .build()

                client.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) {
                        val body = response.body?.string() ?: ""
                        Log.e(TAG, "Search backup file failed with code ${response.code}: $body")
                        return@withContext Result.failure(
                            parseDriveHttpError("查詢 Google Drive 檔案失敗", response.code, body)
                        )
                    }

                    val responseBody = response.body?.string() ?: "{}"
                    val json = JSONObject(responseBody)
                    val files = json.optJSONArray("files")
                    if (files != null && files.length() > 0) {
                        val fileObj = files.getJSONObject(0)
                        val id = fileObj.getString("id")
                        val name = fileObj.getString("name")
                        val modifiedTime = fileObj.optString("modifiedTime", null)
                        val size = fileObj.optLong("size", 0L)
                        Result.success(DriveFileInfo(id, name, modifiedTime, size))
                    } else {
                        Result.success(null)
                    }
                }
            } catch (e: Exception) {
                Log.e(TAG, "findBackupFile exception", e)
                Result.failure(e)
            }
        }

    // Upload backup to Google Drive (creates new or updates existing)
    suspend fun uploadBackup(
        accessToken: String,
        jsonContent: String,
        fileName: String = BACKUP_FILE_NAME
    ): Result<DriveFileInfo> = withContext(Dispatchers.IO) {
        try {
            val findResult = findBackupFile(accessToken, fileName)
            if (findResult.isFailure) {
                return@withContext Result.failure(
                    findResult.exceptionOrNull() ?: IOException("查詢 Google Drive 檔案失敗")
                )
            }
            val existing = findResult.getOrNull()
            if (existing != null) {
                // Update existing file content
                val updateUrl = "$DRIVE_UPLOAD_URL/${existing.id}?uploadType=media"
                val requestBody = jsonContent.toRequestBody("application/json; charset=UTF-8".toMediaType())
                val request = Request.Builder()
                    .url(updateUrl)
                    .addHeader("Authorization", "Bearer $accessToken")
                    .patch(requestBody)
                    .build()

                client.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) {
                        val errorBody = response.body?.string() ?: ""
                        Log.e(TAG, "Update backup file failed: $errorBody")
                        return@withContext Result.failure(
                            parseDriveHttpError("更新 Google Drive 備份失敗", response.code, errorBody)
                        )
                    }
                    val respBody = response.body?.string() ?: "{}"
                    val json = JSONObject(respBody)
                    val updatedId = json.optString("id", existing.id)
                    val updatedName = json.optString("name", existing.name)
                    Log.i(TAG, "Google Drive backup updated successfully: $updatedId")
                    Result.success(DriveFileInfo(updatedId, updatedName, null, jsonContent.toByteArray().size.toLong()))
                }
            } else {
                // Create new backup file via multipart upload
                val boundary = "drive_backup_boundary_" + System.currentTimeMillis()
                val metadata = JSONObject().apply {
                    put("name", fileName)
                    put("mimeType", "application/json")
                    put("description", "記住買備份檔案")
                }.toString()

                val multipartBody = MultipartBody.Builder(boundary)
                    .setType("multipart/related".toMediaType())
                    .addPart(metadata.toRequestBody("application/json; charset=UTF-8".toMediaType()))
                    .addPart(jsonContent.toRequestBody("application/json; charset=UTF-8".toMediaType()))
                    .build()

                val uploadUrl = "$DRIVE_UPLOAD_URL?uploadType=multipart"
                val request = Request.Builder()
                    .url(uploadUrl)
                    .addHeader("Authorization", "Bearer $accessToken")
                    .post(multipartBody)
                    .build()

                client.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) {
                        val errorBody = response.body?.string() ?: ""
                        Log.e(TAG, "Upload new backup file failed: $errorBody")
                        return@withContext Result.failure(
                            parseDriveHttpError("上傳 Google Drive 備份失敗", response.code, errorBody)
                        )
                    }
                    val respBody = response.body?.string() ?: "{}"
                    val json = JSONObject(respBody)
                    val newId = json.getString("id")
                    val newName = json.optString("name", fileName)
                    Log.i(TAG, "Google Drive backup created successfully: $newId")
                    Result.success(DriveFileInfo(newId, newName, null, jsonContent.toByteArray().size.toLong()))
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "uploadBackup exception", e)
            Result.failure(e)
        }
    }

    // v54.19 「收據掃描入單」：上傳單一檔案（收據 JSON 記錄／相片）到 Google Drive。
    // 收據每次都係新檔案（檔名有時間戳），所以只做新增，唔做更新。
    suspend fun uploadFile(
        accessToken: String,
        fileName: String,
        bytes: ByteArray,
        mimeType: String,
        description: String = ""
    ): Result<DriveFileInfo> = withContext(Dispatchers.IO) {
        try {
            val boundary = "drive_upload_boundary_" + System.currentTimeMillis()
            val metadata = JSONObject().apply {
                put("name", fileName)
                put("mimeType", mimeType)
                if (description.isNotBlank()) put("description", description)
            }.toString()

            val multipartBody = MultipartBody.Builder(boundary)
                .setType("multipart/related".toMediaType())
                .addPart(metadata.toRequestBody("application/json; charset=UTF-8".toMediaType()))
                .addPart(bytes.toRequestBody(mimeType.toMediaType()))
                .build()

            val uploadUrl = "$DRIVE_UPLOAD_URL?uploadType=multipart"
            val request = Request.Builder()
                .url(uploadUrl)
                .addHeader("Authorization", "Bearer $accessToken")
                .post(multipartBody)
                .build()

            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    val errorBody = response.body?.string() ?: ""
                    Log.e(TAG, "Upload file $fileName failed: $errorBody")
                    return@withContext Result.failure(
                        parseDriveHttpError("上傳 $fileName 到 Google Drive 失敗", response.code, errorBody)
                    )
                }
                val respBody = response.body?.string() ?: "{}"
                val json = JSONObject(respBody)
                val newId = json.getString("id")
                val newName = json.optString("name", fileName)
                Log.i(TAG, "Google Drive file uploaded: $newId ($newName)")
                Result.success(DriveFileInfo(newId, newName, null, bytes.size.toLong()))
            }
        } catch (e: Exception) {
            Log.e(TAG, "uploadFile exception", e)
            Result.failure(e)
        }
    }

    // Download backup file content from Google Drive
    suspend fun downloadBackup(
        accessToken: String,
        fileName: String = BACKUP_FILE_NAME
    ): Result<String> = withContext(Dispatchers.IO) {
        try {
            val findResult = findBackupFile(accessToken, fileName)
            if (findResult.isFailure) {
                return@withContext Result.failure(
                    findResult.exceptionOrNull() ?: IOException("查詢 Google Drive 檔案失敗")
                )
            }
            val fileInfo = findResult.getOrNull()
                ?: return@withContext Result.failure(IOException("在 Google Drive 上未找到備份檔案"))

            val downloadUrl = "$DRIVE_FILES_URL/${fileInfo.id}?alt=media"
            val request = Request.Builder()
                .url(downloadUrl)
                .addHeader("Authorization", "Bearer $accessToken")
                .get()
                .build()

            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    val errorBody = response.body?.string() ?: ""
                    Log.e(TAG, "Download backup file failed: $errorBody")
                    return@withContext Result.failure(
                        parseDriveHttpError("下載 Google Drive 備份失敗", response.code, errorBody)
                    )
                }
                val content = response.body?.string() ?: ""
                Result.success(content)
            }
        } catch (e: Exception) {
            Log.e(TAG, "downloadBackup exception", e)
            Result.failure(e)
        }
    }
}
