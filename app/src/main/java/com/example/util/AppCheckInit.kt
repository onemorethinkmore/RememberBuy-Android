package com.example.util

import android.app.Application
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.SystemClock
import android.util.Log
import com.example.BuildConfig
import com.google.android.gms.common.ConnectionResult
import com.google.android.gms.common.GoogleApiAvailability
import com.google.android.gms.tasks.Task
import com.google.android.gms.tasks.Tasks
import com.google.android.recaptcha.Recaptcha
import com.google.android.recaptcha.RecaptchaAction
import com.google.android.recaptcha.RecaptchaException
import com.google.firebase.FirebaseApp
import com.google.firebase.appcheck.AppCheckProvider
import com.google.firebase.appcheck.AppCheckProviderFactory
import com.google.firebase.appcheck.AppCheckToken
import com.google.firebase.appcheck.FirebaseAppCheck
import com.google.firebase.appcheck.debug.DebugAppCheckProviderFactory
import com.google.firebase.appcheck.recaptcha.RecaptchaAppCheckProviderFactory
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL
import java.nio.charset.StandardCharsets
import java.security.MessageDigest
import java.util.UUID
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicReference
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

private const val TAG = "AppCheckInit"

// App Check contract keys required by Firebase SDK and runtime harness
private const val DEBUG_TOKEN_EXTRA = "FIREBASE_APPCHECK_DEBUG_TOKEN"
private const val DEBUG_STORE_PREFIX = "com.google.firebase.appcheck.debug.store."
private const val DEBUG_SECRET_KEY = "com.google.firebase.appcheck.debug.DEBUG_SECRET"
private const val RECAPTCHA_SITE_KEY_RES = "recaptcha_site_key"
private const val APP_CHECK_INIT_PREFS = "app_check_init_prefs"
private const val KEY_HAS_INJECTED_DEBUG_TOKEN = "has_injected_debug_token"
private const val DUMMY_APP_CHECK_TOKEN = "eyJlcnJvciI6IlVOS05PV05fRVJST1IifQ=="
private const val RECAPTCHA_TIMEOUT_MS = 20_000L

// v54.45：App Check 換 token 失敗後嘅冷卻期。未登記嘅 Debug token 每次換取都會失敗，
// 而每開一次相機／上載選擇器（prewarm）同每次辨識都會再試一次——
// 短時間內重複失敗只會撞正 Firebase 嘅 "Too many attempts" 限流。
// 冷卻期內直接回傳上次失敗，唔再打去 Firebase；冷卻過後先再試一次。
private const val APP_CHECK_FAILURE_COOLDOWN_MS = 30_000L
@Volatile
private var lastAppCheckFailureAtMs = 0L
@Volatile
private var lastAppCheckFailure: Throwable? = null

/**
 * Whether a fresh App Check token attempt should be skipped because the last
 * attempt failed very recently. Pure decision logic, unit-tested.
 */
internal fun shouldSkipAppCheckRetry(
    lastFailureAtMs: Long,
    nowMs: Long,
    cooldownMs: Long = APP_CHECK_FAILURE_COOLDOWN_MS
): Boolean = lastFailureAtMs > 0L && nowMs - lastFailureAtMs < cooldownMs

fun configureAppCheck(context: Context, intent: Intent?) {
    try {
        if (FirebaseApp.getApps(context).isEmpty()) {
            FirebaseApp.initializeApp(context)
        }

        if (BuildConfig.DEBUG) {
            val debugToken = intent?.getStringExtra(DEBUG_TOKEN_EXTRA)?.trim()
            val persistenceKey = FirebaseApp.getInstance().persistenceKey
            val debugPrefs = context.getSharedPreferences(
                "$DEBUG_STORE_PREFIX$persistenceKey",
                Context.MODE_PRIVATE
            )
            val markerPrefs = context.getSharedPreferences(
                APP_CHECK_INIT_PREFS,
                Context.MODE_PRIVATE
            )

            val activeSecret = if (!debugToken.isNullOrEmpty()) {
                // Must use synchronous commit() so secret is persisted before DebugAppCheckProviderFactory reads it.
                debugPrefs.edit()
                    .putString(DEBUG_SECRET_KEY, debugToken)
                    .commit()
                markerPrefs.edit()
                    .putBoolean(KEY_HAS_INJECTED_DEBUG_TOKEN, true)
                    .commit()
                Log.i(TAG, "Injected App Check debug token configured: $debugToken")
                debugToken
            } else {
                var existingSecret = debugPrefs.getString(DEBUG_SECRET_KEY, null)?.trim()
                if (existingSecret.isNullOrEmpty()) {
                    existingSecret = UUID.randomUUID().toString()
                    debugPrefs.edit()
                        .putString(DEBUG_SECRET_KEY, existingSecret)
                        .commit()
                }
                Log.i(
                    TAG,
                    "Enter this debug secret ($existingSecret) into the allow list in Firebase Console -> App Check -> Manage debug tokens."
                )
                existingSecret
            }

            FirebaseAppCheck.getInstance().installAppCheckProviderFactory(
                DebugAppCheckProviderFactory.getInstance()
            )
            Log.d(TAG, "DebugAppCheckProviderFactory installed (secret=$activeSecret).")
        } else {
            installRecaptchaProvider(context)
        }
    } catch (e: Exception) {
        Log.e(TAG, "Failed to initialize Firebase App Check", e)
    }
}

/**
 * Returns the active DebugAppCheckProvider UUID secret in debug builds (creating and persisting one
 * if absent) and logs it to Logcat so testers can easily locate or copy it. Returns null in release.
 */
fun getAppCheckDebugSecret(context: Context): String? {
    if (!BuildConfig.DEBUG) return null
    val appContext = context.applicationContext ?: context
    return try {
        if (FirebaseApp.getApps(appContext).isEmpty()) {
            FirebaseApp.initializeApp(appContext)
        }
        val persistenceKey = FirebaseApp.getInstance().persistenceKey
        val debugPrefs = appContext.getSharedPreferences(
            "$DEBUG_STORE_PREFIX$persistenceKey",
            Context.MODE_PRIVATE
        )
        var secret = debugPrefs.getString(DEBUG_SECRET_KEY, null)?.trim()
        if (secret.isNullOrEmpty()) {
            secret = UUID.randomUUID().toString()
            debugPrefs.edit()
                .putString(DEBUG_SECRET_KEY, secret)
                .commit()
        }
        Log.i(TAG, "App Check Debug Token: $secret")
        secret
    } catch (e: Exception) {
        Log.e(TAG, "Failed to resolve App Check debug token", e)
        null
    }
}

private fun resolveRecaptchaSiteKey(context: Context): String? {
    val resId = context.resources.getIdentifier(
        RECAPTCHA_SITE_KEY_RES,
        "string",
        context.packageName
    )
    if (resId == 0) {
        Log.e(TAG, "recaptcha_site_key string resource not found in package.")
        return null
    }
    val siteKey = context.getString(resId).trim()
    if (siteKey.isBlank()) {
        Log.e(TAG, "recaptcha_site_key resource string is blank.")
        return null
    }
    return siteKey
}

private fun installRecaptchaProvider(context: Context): Boolean {
    val siteKey = resolveRecaptchaSiteKey(context) ?: return false
    FirebaseAppCheck.getInstance().installAppCheckProviderFactory(
        RecaptchaAppCheckProviderFactory.getInstance(siteKey)
    )
    Log.d(TAG, "RecaptchaAppCheckProviderFactory installed.")
    return true
}

/**
 * Ensures a valid, non-dummy Firebase App Check token can be obtained before calling Firebase AI.
 * Failed attempts are throttled (see APP_CHECK_FAILURE_COOLDOWN_MS): within the cooldown
 * window the cached failure is returned without another network exchange, so repeated
 * failures cannot pile up into Firebase's "Too many attempts" rate limiting.
 */
suspend fun ensureValidAppCheckToken(context: Context): Result<String> {
    val appContext = context.applicationContext ?: context
    val cachedFailure = lastAppCheckFailure
    if (cachedFailure != null &&
        shouldSkipAppCheckRetry(lastAppCheckFailureAtMs, SystemClock.elapsedRealtime())
    ) {
        // v54.66：cachedFailure 本身已經係格式化好嘅錯誤訊息（連 Debug Token
        // 指示），冷卻期內原封不動回傳。之前再 format 一次，成段訊息會喺
        // detail 入面重複出現兩次（Wong 截圖：掃描收據錯誤成段出兩次）。
        return Result.failure(cachedFailure)
    }
    val result = ensureValidAppCheckTokenUncached(context)
    val failure = result.exceptionOrNull()
    if (failure != null) {
        lastAppCheckFailureAtMs = SystemClock.elapsedRealtime()
        lastAppCheckFailure = failure
    } else {
        lastAppCheckFailure = null
    }
    return result
}

private suspend fun ensureValidAppCheckTokenUncached(context: Context): Result<String> {
    val appContext = context.applicationContext ?: context
    return try {
        if (FirebaseApp.getApps(appContext).isEmpty()) {
            FirebaseApp.initializeApp(appContext)
        }
        val appCheck = FirebaseAppCheck.getInstance()
        val firstAttempt = runCatching {
            appCheck.getAppCheckToken(false).awaitResult()
        }
        val firstToken = firstAttempt.getOrNull()?.token
        if (firstAttempt.isSuccess && !firstToken.isNullOrBlank() && firstToken != DUMMY_APP_CHECK_TOKEN) {
            return Result.success(firstToken)
        }

        val firstError = firstAttempt.exceptionOrNull()
        if (firstError is CancellationException) throw firstError
        Log.w(TAG, "Initial App Check token retrieval failed: ${firstError?.message}", firstError)

        if (BuildConfig.DEBUG) {
            val debugSecret = getAppCheckDebugSecret(appContext)
            return Result.failure(
                IllegalStateException(
                    formatAppCheckFailureMessage(appContext, firstError, debugSecret),
                    firstError
                )
            )
        }

        val siteKey = resolveRecaptchaSiteKey(appContext)
        if (!siteKey.isNullOrBlank()) {
            val freshAttempt = fetchFreshRecaptchaAppCheckToken(appContext, siteKey)
            freshAttempt.onSuccess { freshToken ->
                appCheck.installAppCheckProviderFactory(
                    FreshRecaptchaAppCheckProviderFactory(siteKey, freshToken)
                )
                runCatching { appCheck.getAppCheckToken(true).awaitResult() }
                Log.d(TAG, "App Check token obtained cleanly via fresh reCAPTCHA exchange.")
                return Result.success(freshToken.token)
            }
            val freshError = freshAttempt.exceptionOrNull()
            if (freshError is CancellationException) throw freshError
            val finalError = freshError ?: firstError
            return Result.failure(
                IllegalStateException(formatAppCheckFailureMessage(appContext, finalError), finalError)
            )
        }

        Result.failure(
            IllegalStateException(formatAppCheckFailureMessage(appContext, firstError), firstError)
        )
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Log.e(TAG, "Unexpected App Check verification error", e)
        Result.failure(
            IllegalStateException(formatAppCheckFailureMessage(appContext, e, getAppCheckDebugSecret(appContext)), e)
        )
    }
}

private class SimpleAppCheckToken(
    private val tokenValue: String,
    private val expireTimeMs: Long
) : AppCheckToken() {
    override fun getToken(): String = tokenValue
    override fun getExpireTimeMillis(): Long = expireTimeMs
}

private class FreshRecaptchaAppCheckProviderFactory(
    private val siteKey: String,
    initialToken: AppCheckToken
) : AppCheckProviderFactory {
    private val pendingInitialToken = AtomicReference<AppCheckToken?>(initialToken)
    private val executor = Executors.newSingleThreadExecutor()

    override fun create(firebaseApp: FirebaseApp): AppCheckProvider {
        val appContext = firebaseApp.applicationContext
        return object : AppCheckProvider {
            override fun getToken(): Task<AppCheckToken> {
                val cached = pendingInitialToken.getAndSet(null)
                if (cached != null) {
                    return Tasks.forResult(cached)
                }
                return Tasks.call(executor) {
                    runBlocking {
                        fetchFreshRecaptchaAppCheckToken(appContext, siteKey).getOrThrow()
                    }
                }
            }
        }
    }
}

private suspend fun fetchFreshRecaptchaAppCheckToken(
    context: Context,
    siteKey: String
): Result<SimpleAppCheckToken> = withContext(Dispatchers.IO) {
    try {
        val application = context.applicationContext as? Application
            ?: return@withContext Result.failure(
                IllegalStateException("Application context unavailable for reCAPTCHA.")
            )
        val client = Recaptcha.getClient(application, siteKey, RECAPTCHA_TIMEOUT_MS).getOrElse { err ->
            if (err is CancellationException) throw err
            return@withContext Result.failure(err)
        }
        val recaptchaToken = client.execute(
            RecaptchaAction.custom("fire_app_check"),
            RECAPTCHA_TIMEOUT_MS
        ).getOrElse { err ->
            if (err is CancellationException) throw err
            return@withContext Result.failure(err)
        }
        exchangeRecaptchaTokenForAppCheck(context, recaptchaToken)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }
}

private fun exchangeRecaptchaTokenForAppCheck(
    context: Context,
    recaptchaToken: String
): Result<SimpleAppCheckToken> {
    val options = FirebaseApp.getInstance().options
    val projectId = options.projectId
        ?: return Result.failure(IllegalStateException("FirebaseOptions projectId missing."))
    val appId = options.applicationId
    val apiKey = options.apiKey

    val endpoint = URL(
        "https://firebaseappcheck.googleapis.com/v1/projects/$projectId/apps/$appId:exchangeRecaptchaEnterpriseToken?key=$apiKey"
    )
    val payload = JSONObject().apply {
        put("recaptchaEnterpriseToken", recaptchaToken)
        put("limitedUse", false)
    }.toString().toByteArray(StandardCharsets.UTF_8)

    val connection = (endpoint.openConnection() as HttpURLConnection).apply {
        requestMethod = "POST"
        connectTimeout = 15_000
        readTimeout = 15_000
        doOutput = true
        setFixedLengthStreamingMode(payload.size)
        setRequestProperty("Content-Type", "application/json")
        setRequestProperty("X-Android-Package", context.packageName)
        getPackageCertSha1(context)?.let { certSha1 ->
            setRequestProperty("X-Android-Cert", certSha1)
        }
    }

    return try {
        connection.outputStream.use { it.write(payload) }
        val statusCode = connection.responseCode
        val stream = if (statusCode in 200..299) connection.inputStream else connection.errorStream
        val bodyText = if (stream != null) {
            BufferedReader(InputStreamReader(stream, StandardCharsets.UTF_8)).use { it.readText() }
        } else {
            ""
        }
        if (statusCode !in 200..299) {
            val apiMessage = runCatching {
                JSONObject(bodyText).optJSONObject("error")?.optString("message").orEmpty()
            }.getOrDefault("")
            val detail = apiMessage.ifBlank { bodyText.take(240) }.ifBlank { "HTTP $statusCode" }
            Result.failure(IllegalStateException("AppCheck HTTP $statusCode: $detail"))
        } else {
            val json = JSONObject(bodyText)
            val appCheckToken = json.optString("token", "")
            if (appCheckToken.isBlank()) {
                Result.failure(IllegalStateException("AppCheck server returned an empty token."))
            } else {
                val ttlSeconds = json.optString("ttl", "3600s")
                    .trim()
                    .removeSuffix("s")
                    .toDoubleOrNull() ?: 3600.0
                val expireAt = System.currentTimeMillis() + (ttlSeconds * 1000.0).toLong()
                Result.success(SimpleAppCheckToken(appCheckToken, expireAt))
            }
        }
    } catch (e: Exception) {
        Result.failure(e)
    } finally {
        connection.disconnect()
    }
}

@Suppress("DEPRECATION")
private fun getPackageCertSha1(context: Context): String? {
    return try {
        val pm = context.packageManager
        val signatures = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val info = pm.getPackageInfo(context.packageName, PackageManager.GET_SIGNING_CERTIFICATES)
            val signingInfo = info.signingInfo ?: return null
            if (signingInfo.hasMultipleSigners()) signingInfo.apkContentsSigners else signingInfo.signingCertificateHistory
        } else {
            pm.getPackageInfo(context.packageName, PackageManager.GET_SIGNATURES).signatures
        }
        val certBytes = signatures?.firstOrNull()?.toByteArray() ?: return null
        val digest = MessageDigest.getInstance("SHA-1").digest(certBytes)
        digest.joinToString("") { "%02X".format(it) }
    } catch (e: Exception) {
        Log.w(TAG, "Failed to compute package SHA-1 fingerprint", e)
        null
    }
}

private suspend fun <T> Task<T>.awaitResult(): T = suspendCancellableCoroutine { cont ->
    addOnSuccessListener { result ->
        if (cont.isActive) cont.resume(result)
    }
    addOnFailureListener { exception ->
        if (cont.isActive) cont.resumeWithException(exception)
    }
    addOnCanceledListener {
        if (cont.isActive) cont.cancel()
    }
}

private fun formatAppCheckFailureMessage(
    context: Context,
    error: Throwable?,
    debugSecret: String? = null
): String {
    // v54.66：已經格式化過嘅訊息唔好再包一層，否則成段會重複顯示。
    val existingMessage = error?.localizedMessage?.trim().orEmpty()
    if (existingMessage.startsWith("測試版 App Check 驗證未通過") ||
        existingMessage.startsWith("安全驗證無法完成") ||
        existingMessage.startsWith("reCAPTCHA 安全驗證失敗")
    ) {
        return existingMessage
    }

    val gmsStatus = runCatching {
        GoogleApiAvailability.getInstance().isGooglePlayServicesAvailable(context)
    }.getOrDefault(ConnectionResult.SUCCESS)

    val causeChain = generateSequence(error) { it.cause }.toList()
    val recaptchaEx = causeChain.filterIsInstance<RecaptchaException>().firstOrNull()
    val detailParts = causeChain
        .mapNotNull { t ->
            val msg = t.localizedMessage?.trim().orEmpty()
            if (msg.isNotBlank()) "${t.javaClass.simpleName}: $msg" else t.javaClass.simpleName
        }
        .distinct()
        .take(2)
    val detail = detailParts.joinToString(" -> ").ifBlank { "未知驗證錯誤" }

    if (BuildConfig.DEBUG && !debugSecret.isNullOrBlank()) {
        return "測試版 App Check 驗證未通過（$detail）。\n請將下方 Debug Token 加入 Firebase Console → App Check → 應用程式 → Manage debug tokens：\n$debugSecret"
    }

    return when {
        gmsStatus != ConnectionResult.SUCCESS -> {
            val gmsLabel = when (gmsStatus) {
                ConnectionResult.SERVICE_MISSING -> "缺少 Google Play 服務"
                ConnectionResult.SERVICE_VERSION_UPDATE_REQUIRED -> "Google Play 服務版本過舊，需更新"
                ConnectionResult.SERVICE_DISABLED -> "Google Play 服務已被停用"
                ConnectionResult.SERVICE_INVALID -> "裝置上的 Google Play 服務無效"
                else -> "Google Play 服務異常（代碼 $gmsStatus）"
            }
            "安全驗證無法完成（$gmsLabel；$detail）。請確認已啟用並更新 Google Play 服務後重試。"
        }
        recaptchaEx != null -> {
            "reCAPTCHA 安全驗證失敗（${recaptchaEx.errorCode.name}：${recaptchaEx.errorMessage}）。請確認網路可連線至 Google / reCAPTCHA 服務（若使用 VPN 可嘗試切換節點或暫停 VPN 後重試）。"
        }
        detail.contains("App attestation failed", ignoreCase = true) -> {
            "裝置安全驗證未通過（$detail）。此現象通常因目前開啟 VPN、裝置未通過 Google reCAPTCHA 風險評估，或側載的 Debug APK 受限所致；請先關閉／暫停 VPN 後再試，或改於 AI Studio 預覽模擬器測試。"
        }
        else -> {
            "安全驗證失敗（$detail）。請確認網路連線正常與裝置已開啟 Google Play 服務（若使用 VPN 可嘗試切換節點或暫停後重試）。"
        }
    }
}
