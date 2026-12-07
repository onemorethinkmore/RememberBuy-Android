package com.example.data.repository

import android.content.Context
import android.os.SystemClock
import android.util.Log
import com.example.data.model.ReceiptLineItem
import com.example.data.model.ScannedReceipt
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
import java.util.UUID

/**
 * v54.19 「收據掃描入單」：用同 ProductVisionRecognizer 一樣嘅 Firebase AI Logic
 * （Gemini 3.5 Flash-Lite 主力＋Gemini 3.8 Flash 備援）辨識香港超市收據。
 *
 * 價錢一律用字串傳（"25.0"），再喺 Kotlin 轉 Double，避免 Schema 數字型別
 * 喺唔同 SDK 版本嘅差異。睇唔清楚、拆唔到價錢嘅行都要列出（name 填原文、
 * 價錢 null、needsReview 由解析邏輯判斷），絕對唔可以靜靜丟棄或者作大。
 */
class ReceiptRecognizer(
    private val appContext: Context? = null
) {
    companion object {
        private const val TAG = "ReceiptRecognizer"
        private const val PRIMARY_MODEL_NAME = "gemini-3.5-flash-lite"
        private const val FALLBACK_MODEL_NAME = "gemini-3.8-flash"
        private const val TIMEOUT_MS = 45_000L
        private const val PRIMARY_ATTEMPT_TIMEOUT_MS = 15_000L
        private const val FALLBACK_ATTEMPT_TIMEOUT_MS = 20_000L
        private const val RETRY_DELAY_MS = 600L

        private val RECEIPT_PROMPT = """
            你是香港超市收據辨識助手。分析圖片中的超市收據（惠康、百佳、優品360、759阿信屋等），輸出繁體中文 JSON：
            - isReceipt：圖片是否一張購物收據（true/false）。
            - storeName：店名，如「惠康」「百佳」；睇唔到就留空字串。
            - receiptDate：收據日期，格式 YYYY-MM-DD；睇唔到就留空字串。
            - items：逐行商品，每行 {name, quantity, unitPrice, lineTotal, rawText}。name 用繁中商品名；quantity 係數量（預設 "1"）；unitPrice 係單價（字串，如 "12.5"；睇唔到就 null）；lineTotal 係該行總價（字串；睇唔到就 null）；rawText 係收據上該行的原文。每一行都要列出，唔好漏；睇唔清楚、拆唔到價錢嘅行都要列出，name 填原文，價錢填 null。
            - total：收據總金額（字串，如 "105.5"；睇唔到就 null）。
            價錢全部用數字字串，唔好加 $ 號、逗號或者其他符號。
        """.trimIndent()
    }

    private val receiptSchema = Schema.obj(
        properties = mapOf(
            "isReceipt" to Schema.boolean(
                description = "True if the image shows a shopping receipt."
            ),
            "storeName" to Schema.string(
                description = "Supermarket name in Traditional Chinese, e.g. 惠康, 百佳. Empty if not visible."
            ),
            "receiptDate" to Schema.string(
                description = "Receipt date in YYYY-MM-DD format. Empty if not visible."
            ),
            "items" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "name" to Schema.string(
                            description = "Product name in Traditional Chinese, or the raw receipt line text if unclear."
                        ),
                        "quantity" to Schema.string(
                            description = "Quantity as a numeric string, default \"1\"."
                        ),
                        "unitPrice" to Schema.string(
                            description = "Unit price as a numeric string without $ or commas, or null if not visible."
                        ),
                        "lineTotal" to Schema.string(
                            description = "Line total as a numeric string without $ or commas, or null if not visible."
                        ),
                        "rawText" to Schema.string(
                            description = "The original receipt line text verbatim."
                        )
                    )
                ),
                description = "Every receipt line, including lines that could not be fully parsed."
            ),
            "total" to Schema.string(
                description = "Receipt total as a numeric string without $ or commas, or null if not visible."
            )
        )
    )

    private val structuredConfig by lazy {
        generationConfig {
            temperature = 0.1f
            maxOutputTokens = 1200
            responseMimeType = "application/json"
            responseSchema = receiptSchema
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

    suspend fun recognizeReceipt(
        preparedImage: PreparedProductImage,
        contextOverride: Context? = null
    ): Result<ScannedReceipt> = withContext(Dispatchers.IO) {
        val totalStartMs = SystemClock.elapsedRealtime()
        try {
            val response = withTimeout(TIMEOUT_MS) {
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
                Log.i(
                    TAG,
                    "[GeminiReceipt] ${preparedImage.debugSummary} | mime=${preparedImage.mimeType}"
                )
                val promptContent = content {
                    val bytes = preparedImage.jpegBytes
                    val fallbackBmp = preparedImage.fallbackBitmap
                    when {
                        bytes != null && bytes.isNotEmpty() -> inlineData(bytes, preparedImage.mimeType)
                        fallbackBmp != null -> image(fallbackBmp)
                        else -> throw IllegalStateException("無法讀取待辨識圖片資料，請再試一次。")
                    }
                    text(RECEIPT_PROMPT)
                }
                generateWithFallback(promptContent)
            }

            val rawJson = response.text
            if (rawJson.isNullOrBlank()) {
                return@withContext Result.failure(IllegalStateException("AI 辨識未傳回有效內容，請再試一次。"))
            }
            val totalMs = SystemClock.elapsedRealtime() - totalStartMs
            Log.i(TAG, "[ReceiptTiming] total=${totalMs}ms")
            Result.success(parseReceiptJson(rawJson))
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Receipt recognition timed out", e)
            Result.failure(IllegalStateException("收據辨識逾時（超過 45 秒），請檢查網絡連線後再試。"))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Receipt recognition failed", e)
            val rawMessage = e.localizedMessage?.trim().orEmpty()
            val userMessage = when {
                rawMessage.startsWith("安全驗證") ||
                    rawMessage.startsWith("裝置安全驗證") ||
                    rawMessage.startsWith("測試版 App Check") ||
                    rawMessage.startsWith("reCAPTCHA") -> rawMessage
                rawMessage.contains("App Check", ignoreCase = true) ->
                    "安全驗證失敗（$rawMessage）。請確認網路連線正常（若使用 VPN 可嘗試暫停或切換節點後重試）。"
                rawMessage.isNotBlank() -> rawMessage
                else -> "收據辨識失敗，請稍後再試。"
            }
            Result.failure(IllegalStateException(userMessage))
        }
    }

    private fun parseReceiptJson(rawJson: String): ScannedReceipt {
        val json = JSONObject(rawJson)
        val isReceipt = json.optBoolean("isReceipt", false)
        if (!isReceipt) {
            throw IllegalStateException("呢張相唔似係收據，請對準收據再影一次。")
        }
        val storeName = json.optString("storeName", "").trim()
        val dateText = json.optString("receiptDate", "").trim()
        val total = parseMoney(json.optString("total", "").trim())
        val itemsArray = json.optJSONArray("items")
        val lines = buildList {
            if (itemsArray != null) {
                for (i in 0 until itemsArray.length()) {
                    val itemJson = itemsArray.optJSONObject(i) ?: continue
                    val rawText = itemJson.optString("rawText", "").trim()
                    val name = itemJson.optString("name", "").trim().ifBlank { rawText }
                    if (name.isBlank()) continue
                    val quantity = itemJson.optString("quantity", "1").trim()
                        .toIntOrNull()?.coerceIn(1, 9999) ?: 1
                    val unitPrice = parseMoney(itemJson.optString("unitPrice", "").trim())
                    val lineTotal = parseMoney(itemJson.optString("lineTotal", "").trim())
                    val needsReview = unitPrice == null && lineTotal == null
                    add(
                        ReceiptLineItem(
                            name = name.take(100),
                            quantity = quantity,
                            unitPrice = unitPrice,
                            lineTotal = lineTotal,
                            rawText = rawText.take(200),
                            needsReview = needsReview
                        )
                    )
                }
            }
        }
        if (lines.isEmpty()) {
            throw IllegalStateException("收據上面搵唔到任何商品行，請影清楚啲再試一次。")
        }
        return ScannedReceipt(
            id = "receipt_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(8)}",
            storeName = storeName.take(50),
            dateText = dateText.take(20),
            total = total,
            lines = lines,
            createdAtMillis = System.currentTimeMillis()
        )
    }

    private fun parseMoney(raw: String?): Double? {
        if (raw.isNullOrBlank() || raw.equals("null", ignoreCase = true)) return null
        val cleaned = raw.replace("$", "").replace(",", "").replace("HK", "").trim()
        return cleaned.toDoubleOrNull()?.takeIf { it >= 0.0 }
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
                    Log.i(TAG, "Switching receipt recognition to $modelName (attempt ${index + 1})")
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
                if (index == attempts.lastIndex) {
                    throw e
                }
                Log.w(TAG, "Model $modelName failed for receipt: ${e.message}")
            }
        }
        throw lastError ?: IllegalStateException("收據辨識失敗，請稍後再試。")
    }
}
