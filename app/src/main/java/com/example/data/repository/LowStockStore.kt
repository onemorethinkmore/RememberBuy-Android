package com.example.data.repository

import android.content.Context
import android.util.Log
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import java.io.File

/**
 * v54.22 存貨低水位提醒設定：只存喺手機
 *（app filesDir/low_stock/settings.json）。
 *
 * 同存貨到期日一樣唔寫 Firestore（storageItems rules 係嚴格 allowlist，
 * 唔接受新欄位），所以提醒水平、自動加入開關同「今次低水位已自動
 * 加入」記錄都只存本地，唔會同步去其他裝置。存放商品本身（名、
 * 數量等）仍然照舊經 Firestore 同步。
 */
data class LowStockSettings(
    /** storageItemId → 提醒水平（數量跌到呢個數或以下就提醒）；冇設定 = 預設 1。 */
    val thresholds: Map<String, Int> = emptyMap(),
    /** 開咗之後，存貨跌到低水位會自動加入購物清單，唔使撳。 */
    val autoAddEnabled: Boolean = false,
    /** 今次低水位已經自動加入咗清單嘅商品 id，避免重複加入；數量升返過水平會清除。 */
    val autoAddedItemIds: Set<String> = emptySet()
) {
    fun thresholdFor(itemId: String): Int = thresholds[itemId] ?: DEFAULT_THRESHOLD

    companion object {
        const val DEFAULT_THRESHOLD = 1
    }
}

class LowStockStore(private val context: Context) {
    companion object {
        private const val TAG = "LowStockStore"
        const val LOW_STOCK_DIR = "low_stock"
        const val SETTINGS_FILE = "settings.json"
    }

    private val dir: File = File(context.filesDir, LOW_STOCK_DIR).apply { mkdirs() }
    private val file: File get() = File(dir, SETTINGS_FILE)
    private val moshi = Moshi.Builder().add(KotlinJsonAdapterFactory()).build()
    private val adapter = moshi.adapter(LowStockSettings::class.java)

    @Synchronized
    fun load(): LowStockSettings {
        if (!file.exists()) return LowStockSettings()
        return try {
            adapter.fromJson(file.readText(Charsets.UTF_8)) ?: LowStockSettings()
        } catch (e: Exception) {
            Log.e(TAG, "Failed to load low stock settings", e)
            LowStockSettings()
        }
    }

    @Synchronized
    fun save(settings: LowStockSettings) {
        try {
            file.writeText(adapter.toJson(settings), Charsets.UTF_8)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to save low stock settings", e)
        }
    }
}
