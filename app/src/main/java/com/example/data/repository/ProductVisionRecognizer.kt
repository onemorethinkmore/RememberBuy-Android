package com.example.data.repository

import android.content.Context
import android.graphics.Bitmap
import android.os.SystemClock
import android.util.Log
import com.example.util.CategoryCatalog
import com.example.util.ImageUploadHelper
import com.example.util.PreparedProductImage
import com.example.util.ensureValidAppCheckToken
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.GenerateContentResponse
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.withTimeoutOrNull
import org.json.JSONObject

data class RecognizedProductResult(
    val isRecognizable: Boolean,
    val productName: String,
    val searchKeyword: String,
    val fallbackKeywords: List<String> = emptyList(),
    val suggestedCategory: String,
    val suggestedUnit: String
)

class ProductVisionRecognizer(
    private val appContext: Context? = null
) {
    companion object {
        private const val TAG = "ProductVisionRecognizer"
        // Use ultra-fast Gemini 3 Flash-Lite as primary for low-latency structured JSON extraction,
        // with Gemini 3.8 Flash as immediate fallback on busy/timeout.
        private const val PRIMARY_MODEL_NAME = "gemini-3.5-flash-lite"
        private const val FALLBACK_MODEL_NAME = "gemini-3.8-flash"
        private const val TIMEOUT_MS = 45_000L
        private const val PRIMARY_ATTEMPT_TIMEOUT_MS = 12_000L
        private const val FALLBACK_ATTEMPT_TIMEOUT_MS = 18_000L
        private const val RETRY_DELAY_MS = 600L

        private val COMPACT_PROMPT = """
            辨識圖片中的香港超市商品，輸出繁體中文 JSON（供惠康／百佳搜價）：
            - isRecognizable：見到食品、飲品、生鮮或日用品即為 true；太模糊／無關則 false（其餘留空／預設）。
            - productName：完整繁中名稱（含品牌及包裝規格，如「維他檸檬茶 250ml 6包裝」）。
            - searchKeyword：2-7字核心搜尋詞，去除容量／重量／數量（如「維他檸檬茶」「富士蘋果」「Tempo 紙巾」）。
            - fallbackKeywords：最多 2 個更簡短或中英別名（如「檸檬茶」「Tempo 面紙」「Colgate」）。
            - suggestedCategory / suggestedUnit：選最合適分類與香港常用單位。
        """.trimIndent()
    }

    private val recognitionSchema = Schema.obj(
        properties = mapOf(
            "isRecognizable" to Schema.boolean(
                description = "True if a grocery, food, drink, or household product is visible."
            ),
            "productName" to Schema.string(
                description = "Product display name in Traditional Chinese (HK)."
            ),
            "searchKeyword" to Schema.string(
                description = "2-7 char core search keyword for HK Wellcome & PARKnSHOP without pack size."
            ),
            "fallbackKeywords" to Schema.array(
                items = Schema.string(
                    description = "Broader or English/Chinese alias keyword for HK supermarkets."
                ),
                description = "1 to 2 concise alternative search keywords."
            ),
            "suggestedCategory" to Schema.enumeration(
                values = CategoryCatalog.ITEM_CATEGORIES,
                description = "Grocery category."
            ),
            "suggestedUnit" to Schema.enumeration(
                values = listOf("個", "隻", "排", "包", "瓶", "盒", "份", "罐", "條", "顆", "公斤", "斤", "磅"),
                description = "HK shopping unit."
            )
        )
    )

    private val structuredConfig by lazy {
        generationConfig {
            temperature = 0.1f
            maxOutputTokens = 220
            responseMimeType = "application/json"
            responseSchema = recognitionSchema
        }
    }

    private val primaryModel by lazy {
        Firebase.ai.generativeModel(
            modelName = PRIMARY_MODEL_NAME,
            generationConfig = structuredConfig
        )
    }

    private val fallbackModel by lazy {
        Firebase.ai.generativeModel(
            modelName = FALLBACK_MODEL_NAME,
            generationConfig = structuredConfig
        )
    }

    /**
     * Pre-warms lazy Firebase AI model instances and App Check token before the user finishes
     * capturing or picking a photo so recognition starts with zero cold-init overhead.
     */
    suspend fun prewarm(context: Context? = appContext) = withContext(Dispatchers.IO) {
        runCatching {
            primaryModel
            fallbackModel
            val resolvedCtx = context ?: runCatching { FirebaseApp.getInstance().applicationContext }.getOrNull()
            if (resolvedCtx != null) {
                ensureValidAppCheckToken(resolvedCtx)
            }
        }
    }

    suspend fun recognizeProduct(bitmap: Bitmap): Result<RecognizedProductResult> {
        val prepared = withContext(Dispatchers.Default) {
            ImageUploadHelper.prepareCompressedBitmapForAi(bitmap)
        }
        return recognizeProduct(prepared)
    }

    suspend fun recognizeProduct(
        preparedImage: PreparedProductImage,
        contextOverride: Context? = null
    ): Result<RecognizedProductResult> = withContext(Dispatchers.IO) {
        val totalStartMs = SystemClock.elapsedRealtime()
        try {
            val response = withTimeout(TIMEOUT_MS) {
                val appCheckStartMs = SystemClock.elapsedRealtime()
                val context = contextOverride
                    ?: appContext
                    ?: runCatching { FirebaseApp.getInstance().applicationContext }.getOrNull()
                if (context != null) {
                    val tokenCheck = ensureValidAppCheckToken(context)
                    if (tokenCheck.isFailure) {
                        val err = tokenCheck.exceptionOrNull()
                        throw IllegalStateException(
                            err?.localizedMessage ?: "安全驗證失敗，請確認網路連線正常後重試。",
                            err
                        )
                    }
                }
                val appCheckMs = SystemClock.elapsedRealtime() - appCheckStartMs

                Log.i(
                    TAG,
                    "[GeminiUpload] ${preparedImage.debugSummary} | mime=${preparedImage.mimeType} | fallbackOriginal=${preparedImage.usedFallbackOriginal}"
                )
                val promptContent = content {
                    val bytes = preparedImage.jpegBytes
                    val fallbackBmp = preparedImage.fallbackBitmap
                    when {
                        bytes != null && bytes.isNotEmpty() -> inlineData(bytes, preparedImage.mimeType)
                        fallbackBmp != null -> image(fallbackBmp)
                        else -> throw IllegalStateException("無法讀取待辨識圖片資料，請再試一次。")
                    }
                    text(COMPACT_PROMPT)
                }

                val geminiStartMs = SystemClock.elapsedRealtime()
                val genResponse = generateWithFallback(promptContent)
                val geminiMs = SystemClock.elapsedRealtime() - geminiStartMs
                val totalMs = SystemClock.elapsedRealtime() - totalStartMs
                Log.i(TAG, "[Timing] appCheck=${appCheckMs}ms | gemini=${geminiMs}ms | total=${totalMs}ms")
                genResponse
            }

            val rawJson = response.text
            if (rawJson.isNullOrBlank()) {
                return@withContext Result.failure(IllegalStateException("AI 辨識未傳回有效內容，請再試一次。"))
            }

            // Parse directly without regex or markdown fence stripping (structured JSON output guaranteed)
            val json = JSONObject(rawJson)
            val isRecognizable = json.optBoolean("isRecognizable", false)
            val productName = json.optString("productName", "").trim()
            val searchKeyword = json.optString("searchKeyword", "").trim()
            val fallbackArray = json.optJSONArray("fallbackKeywords")
            val fallbackKeywords = buildList {
                if (fallbackArray != null) {
                    for (i in 0 until fallbackArray.length()) {
                        val kw = fallbackArray.optString(i, "").trim()
                        if (kw.isNotBlank() && !kw.equals(searchKeyword, ignoreCase = true)) {
                            add(kw)
                        }
                    }
                }
            }.distinct().take(2)
            val rawCategory = json.optString("suggestedCategory", CategoryCatalog.CATEGORY_OTHER)
            val normalizedCategory = CategoryCatalog.sanitizeCategory(rawCategory)
            val suggestedUnit = json.optString("suggestedUnit", "個").trim().ifBlank { "個" }

            Result.success(
                RecognizedProductResult(
                    isRecognizable = isRecognizable && (productName.isNotBlank() || searchKeyword.isNotBlank()),
                    productName = productName.ifBlank { searchKeyword },
                    searchKeyword = searchKeyword.ifBlank { productName },
                    fallbackKeywords = fallbackKeywords,
                    suggestedCategory = normalizedCategory,
                    suggestedUnit = suggestedUnit
                )
            )
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Product recognition timed out", e)
            Result.failure(IllegalStateException("圖片辨識逾時（超過 45 秒），請檢查網絡連線後再試。"))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Product recognition failed", e)
            val rawMessage = e.localizedMessage?.trim().orEmpty()
            val userMessage = when {
                rawMessage.startsWith("安全驗證") ||
                    rawMessage.startsWith("裝置安全驗證") ||
                    rawMessage.startsWith("測試版 App Check") ||
                    rawMessage.startsWith("reCAPTCHA") -> rawMessage
                rawMessage.contains("App Check", ignoreCase = true) ->
                    "安全驗證失敗（$rawMessage）。請確認網路連線正常（若使用 VPN 可嘗試暫停或切換節點後重試）。"
                isTransientHighDemandError(e) ->
                    "AI 辨識伺服器目前高負荷（Google 暫時繁忙：$rawMessage）。已自動嘗試切換備援模型仍暫時無法連線，請稍候數秒後重試，或改用「手動輸入搜尋」。"
                rawMessage.isNotBlank() -> rawMessage
                else -> "圖片辨識失敗，請稍後再試。"
            }
            Result.failure(IllegalStateException(userMessage))
        }
    }

    private suspend fun generateWithFallback(promptContent: Content): GenerateContentResponse {
        val attempts = listOf(
            Triple(PRIMARY_MODEL_NAME, primaryModel, PRIMARY_ATTEMPT_TIMEOUT_MS to 0L),
            Triple(FALLBACK_MODEL_NAME, fallbackModel, FALLBACK_ATTEMPT_TIMEOUT_MS to 0L),
            Triple(PRIMARY_MODEL_NAME, primaryModel, FALLBACK_ATTEMPT_TIMEOUT_MS to RETRY_DELAY_MS)
        )
        var lastError: Throwable? = null
        for ((index, attempt) in attempts.withIndex()) {
            val (modelName, modelInstance, timing) = attempt
            val (attemptTimeoutMs, delayMs) = timing
            if (delayMs > 0L) {
                delay(delayMs)
            }
            try {
                if (index > 0) {
                    Log.i(TAG, "Switching product recognition to $modelName (attempt ${index + 1})")
                }
                val result = withTimeoutOrNull(attemptTimeoutMs) {
                    modelInstance.generateContent(promptContent)
                }
                if (result != null) {
                    return result
                }
                val timeoutErr = IllegalStateException("模型 $modelName 回應逾時 (${attemptTimeoutMs / 1000}s)")
                lastError = timeoutErr
                if (index == attempts.lastIndex) {
                    throw timeoutErr
                }
                Log.w(TAG, "Model $modelName exceeded ${attemptTimeoutMs}ms, switching immediately")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                lastError = e
                if (!isTransientHighDemandError(e) || index == attempts.lastIndex) {
                    throw e
                }
                Log.w(TAG, "Model $modelName temporarily busy/unavailable: ${e.message}")
            }
        }
        throw lastError ?: IllegalStateException("AI 辨識失敗，請稍後再試。")
    }

    private fun isTransientHighDemandError(error: Throwable): Boolean {
        val causeChain = generateSequence(error) { it.cause }.toList()
        return causeChain.any { t ->
            val className = t.javaClass.simpleName
            val msg = t.message.orEmpty()
            val isAppCheckOrAuth = msg.contains("AppCheck", ignoreCase = true) ||
                msg.contains("App Check", ignoreCase = true) ||
                msg.contains("attestation", ignoreCase = true) ||
                msg.contains("403")
            if (isAppCheckOrAuth) return@any false

            className.contains("ServiceUnavailable", ignoreCase = true) ||
                className.contains("QuotaExceeded", ignoreCase = true) ||
                msg.contains("high demand", ignoreCase = true) ||
                msg.contains("overloaded", ignoreCase = true) ||
                msg.contains("temporarily unavailable", ignoreCase = true) ||
                msg.contains("service unavailable", ignoreCase = true) ||
                msg.contains("resource_exhausted", ignoreCase = true) ||
                msg.contains("try again later", ignoreCase = true) ||
                msg.contains("503") ||
                msg.contains("429")
        }
    }
}
