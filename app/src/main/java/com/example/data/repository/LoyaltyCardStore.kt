package com.example.data.repository

import android.content.Context
import android.util.Log
import com.example.util.LoyaltyBarcodeFormat
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import java.io.File
import java.util.UUID

/**
 * v54.32 會員卡錢包：一張會員卡。
 * 卡號係私人資料，只存喺手機（filesDir/loyalty_cards/cards.json），
 * 永遠唔寫 Firestore、唔同步、唔 log。
 */
data class LoyaltyCard(
    val id: String = UUID.randomUUID().toString(),
    val name: String = "",
    val colorHex: String = DEFAULT_COLOR_HEX,
    val barcodeValue: String = "",
    /** LoyaltyBarcodeFormat.name */
    val format: String = LoyaltyBarcodeFormat.CODE128.name,
    val createdAt: Long = System.currentTimeMillis(),
    /**
     * v54.47 動態二維碼：開咗而且格式係 QR 嗰陣，全屏顯示嘅 QR 內容係
     *「<卡號>;<即時 epoch millis>」，每次打開／撳刷新都重新生成。
     * 預設關——舊卡同靜態卡（例如 yuu）唔受影響；只存本地，唔經 Firestore。
     */
    val dynamicQr: Boolean = false
) {
    val barcodeFormat: LoyaltyBarcodeFormat
        get() = runCatching { LoyaltyBarcodeFormat.valueOf(format) }
            .getOrDefault(LoyaltyBarcodeFormat.CODE128)

    /**
     * v54.47：呢張卡而家要顯示嘅 QR 內容。動態 QR 卡回傳
     *「<卡號>;<nowMillis>」；其他卡回傳原本卡號。
     */
    fun dynamicQrContent(nowMillis: Long = System.currentTimeMillis()): String =
        if (dynamicQr && barcodeFormat == LoyaltyBarcodeFormat.QR) {
            "${barcodeValue.trim()};$nowMillis"
        } else {
            barcodeValue
        }

    companion object {
        const val DEFAULT_COLOR_HEX = "#8B5CF6"
    }
}

class LoyaltyCardStore(private val context: Context) {
    companion object {
        private const val TAG = "LoyaltyCardStore"
        const val WALLET_DIR = "loyalty_cards"
        const val CARDS_FILE = "cards.json"
    }

    private val dir: File = File(context.filesDir, WALLET_DIR).apply { mkdirs() }
    private val file: File get() = File(dir, CARDS_FILE)
    private val moshi = Moshi.Builder().add(KotlinJsonAdapterFactory()).build()
    private val adapter = moshi.adapter<List<LoyaltyCard>>(
        Types.newParameterizedType(List::class.java, LoyaltyCard::class.java)
    )

    @Synchronized
    fun load(): List<LoyaltyCard> {
        if (!file.exists()) return emptyList()
        return try {
            adapter.fromJson(file.readText(Charsets.UTF_8)).orEmpty()
        } catch (e: Exception) {
            // 唔好 log 檔案內容（有卡號）
            Log.e(TAG, "Failed to load loyalty cards: ${e.javaClass.simpleName}")
            emptyList()
        }
    }

    @Synchronized
    fun save(cards: List<LoyaltyCard>) {
        try {
            file.writeText(adapter.toJson(cards), Charsets.UTF_8)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to save loyalty cards: ${e.javaClass.simpleName}")
        }
    }
}
