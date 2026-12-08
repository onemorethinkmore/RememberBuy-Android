package com.example.data.repository

import android.content.Context
import android.util.Log
import com.example.data.model.PriceHistoryPoint
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import java.io.File
import java.util.Calendar

/**
 * v54.20 價錢走勢：追蹤商品嘅價錢歷史快照，只存喺手機
 *（app filesDir/price_history/history.json，一個 JSON 檔，watchId → 點列）。
 * 唔經 Firestore，唔使改 rules / schema。
 *
 * 記錄規則（誠實累積，唔捏造歷史）：
 * - 每次成功查價先記錄；查唔到價（兩間店都冇價）唔記錄。
 * - 每件商品每日最多一個點：同日再查價，價錢有變就更新嗰日個點，
 *   價錢冇變就唔郁。
 * - 只保留最近 120 日、每件商品最多 150 個點，舊嘅自動清理。
 */
class PriceHistoryStore(private val context: Context) {
    companion object {
        private const val TAG = "PriceHistoryStore"
        const val HISTORY_DIR = "price_history"
        const val HISTORY_FILE = "history.json"
        const val MAX_DAYS = 120L
        const val MAX_POINTS_PER_WATCH = 150
        private const val DAY_MILLIS = 24L * 60 * 60 * 1000
    }

    private val dir: File = File(context.filesDir, HISTORY_DIR).apply { mkdirs() }
    private val file: File get() = File(dir, HISTORY_FILE)
    private val moshi = Moshi.Builder().add(KotlinJsonAdapterFactory()).build()
    private val mapType = Types.newParameterizedType(
        Map::class.java,
        String::class.java,
        Types.newParameterizedType(List::class.java, PriceHistoryPoint::class.java)
    )
    private val adapter = moshi.adapter<Map<String, List<PriceHistoryPoint>>>(mapType)

    @Synchronized
    fun loadAll(): Map<String, List<PriceHistoryPoint>> {
        if (!file.exists()) return emptyMap()
        return try {
            val parsed = adapter.fromJson(file.readText(Charsets.UTF_8)).orEmpty()
            parsed.mapValues { (_, points) -> points.sortedBy { it.atMillis } }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to load price history", e)
            emptyMap()
        }
    }

    /**
     * 記錄一個快照。回傳 true 表示數據有變（新加／更新咗一個點），
     * false 表示冇嘢好記（冇價錢／同日價錢冇變）。
     */
    @Synchronized
    fun recordSnapshot(
        watchId: String,
        wellcomePrice: Double?,
        parknshopPrice: Double?,
        lowestPrice: Double?,
        atMillis: Long
    ): Boolean {
        if (watchId.isBlank()) return false
        if (wellcomePrice == null && parknshopPrice == null && lowestPrice == null) return false
        return try {
            val all = loadAll().toMutableMap()
            val cutoff = atMillis - MAX_DAYS * DAY_MILLIS
            val kept = all[watchId].orEmpty()
                .filter { it.atMillis >= cutoff }
                .sortedBy { it.atMillis }
                .toMutableList()
            val newPoint = PriceHistoryPoint(
                atMillis = atMillis,
                wellcomePrice = wellcomePrice,
                parknshopPrice = parknshopPrice,
                lowestPrice = lowestPrice
            )
            val sameDayIndex = kept.indexOfFirst { isSameDay(it.atMillis, atMillis) }
            if (sameDayIndex >= 0) {
                val existing = kept[sameDayIndex]
                if (existing.wellcomePrice == wellcomePrice &&
                    existing.parknshopPrice == parknshopPrice &&
                    existing.lowestPrice == lowestPrice
                ) {
                    return false
                }
                kept[sameDayIndex] = newPoint
            } else {
                kept.add(newPoint)
            }
            while (kept.size > MAX_POINTS_PER_WATCH) {
                kept.removeAt(0)
            }
            all[watchId] = kept
            saveAll(all)
            true
        } catch (e: Exception) {
            Log.e(TAG, "Failed to record price snapshot for $watchId", e)
            false
        }
    }

    /** 移除追蹤商品時，一併清走佢嘅歷史。 */
    @Synchronized
    fun removeWatch(watchId: String) {
        if (watchId.isBlank()) return
        try {
            val all = loadAll().toMutableMap()
            if (all.remove(watchId) != null) {
                saveAll(all)
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to remove price history for $watchId", e)
        }
    }

    private fun saveAll(all: Map<String, List<PriceHistoryPoint>>) {
        file.writeText(adapter.toJson(all), Charsets.UTF_8)
    }

    private fun isSameDay(aMillis: Long, bMillis: Long): Boolean {
        val a = Calendar.getInstance().apply { timeInMillis = aMillis }
        val b = Calendar.getInstance().apply { timeInMillis = bMillis }
        return a.get(Calendar.YEAR) == b.get(Calendar.YEAR) &&
            a.get(Calendar.DAY_OF_YEAR) == b.get(Calendar.DAY_OF_YEAR)
    }
}
