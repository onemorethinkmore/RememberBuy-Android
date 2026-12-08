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
        const val OPW_HISTORY_FILE = "history_opw.json"
        const val MAX_DAYS = 120L
        const val MAX_POINTS_PER_WATCH = 150
        private const val DAY_MILLIS = 24L * 60 * 60 * 1000
    }

    private val dir: File = File(context.filesDir, HISTORY_DIR).apply { mkdirs() }
    private val file: File get() = File(dir, HISTORY_FILE)
    private val opwFile: File get() = File(dir, OPW_HISTORY_FILE)
    private val moshi = Moshi.Builder().add(KotlinJsonAdapterFactory()).build()
    private val mapType = Types.newParameterizedType(
        Map::class.java,
        String::class.java,
        Types.newParameterizedType(List::class.java, PriceHistoryPoint::class.java)
    )
    private val adapter = moshi.adapter<Map<String, List<PriceHistoryPoint>>>(mapType)

    private fun loadFile(target: File): Map<String, List<PriceHistoryPoint>> {
        if (!target.exists()) return emptyMap()
        return try {
            val parsed = adapter.fromJson(target.readText(Charsets.UTF_8)).orEmpty()
            parsed.mapValues { (_, points) -> points.sortedBy { it.atMillis } }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to load price history ${target.name}", e)
            emptyMap()
        }
    }

    /** 本地查價快照（唔包消委會回填）。 */
    @Synchronized
    fun loadLocal(): Map<String, List<PriceHistoryPoint>> = loadFile(file)

    @Synchronized
    fun localPointCount(watchId: String): Int = loadFile(file)[watchId]?.size ?: 0

    /**
     * 合併本地快照 + 消委會 OPW 回填（v54.25）。
     * 同一日有本地點就用本地（真實查價、優惠均價），回填只補冇本地點嘅日子。
     */
    @Synchronized
    fun loadAll(): Map<String, List<PriceHistoryPoint>> {
        val local = loadFile(file)
        val opw = loadFile(opwFile)
        if (opw.isEmpty()) return local
        val cutoff = System.currentTimeMillis() - MAX_DAYS * DAY_MILLIS
        val merged = mutableMapOf<String, List<PriceHistoryPoint>>()
        (local.keys + opw.keys).forEach { watchId ->
            val byDay = mutableMapOf<String, PriceHistoryPoint>()
            opw[watchId].orEmpty().forEach { byDay[dayKey(it.atMillis)] = it }
            local[watchId].orEmpty().forEach { byDay[dayKey(it.atMillis)] = it }
            merged[watchId] = byDay.values
                .filter { it.atMillis >= cutoff }
                .sortedBy { it.atMillis }
                .takeLast(MAX_POINTS_PER_WATCH)
        }
        return merged
    }

    /** 儲存／更新消委會回填點（獨立檔案，唔郁本地 history.json）。 */
    @Synchronized
    fun saveOpwPoints(pointsByWatch: Map<String, List<PriceHistoryPoint>>) {
        try {
            val all = loadFile(opwFile).toMutableMap()
            val cutoff = System.currentTimeMillis() - MAX_DAYS * DAY_MILLIS
            pointsByWatch.forEach { (watchId, points) ->
                if (points.isEmpty()) {
                    all.remove(watchId)
                } else {
                    all[watchId] = points.filter { it.atMillis >= cutoff }
                        .sortedBy { it.atMillis }
                        .takeLast(MAX_POINTS_PER_WATCH)
                }
            }
            opwFile.writeText(adapter.toJson(all), Charsets.UTF_8)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to save OPW price history", e)
        }
    }

    private fun dayKey(millis: Long): String {
        val c = Calendar.getInstance().apply { timeInMillis = millis }
        return "${c.get(Calendar.YEAR)}-${c.get(Calendar.DAY_OF_YEAR)}"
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
            val all = loadFile(file).toMutableMap()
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
            val all = loadFile(file).toMutableMap()
            if (all.remove(watchId) != null) {
                saveAll(all)
            }
            val opw = loadFile(opwFile).toMutableMap()
            if (opw.remove(watchId) != null) {
                opwFile.writeText(adapter.toJson(opw), Charsets.UTF_8)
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
