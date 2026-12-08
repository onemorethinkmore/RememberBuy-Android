package com.example.data.repository

import android.content.Context
import android.util.Log
import com.example.data.model.PriceHistoryPoint
import com.example.data.model.PriceWatchItem
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.io.BufferedInputStream
import java.io.BufferedReader
import java.io.File
import java.io.FileInputStream
import java.io.InputStreamReader
import java.net.URLEncoder
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.concurrent.TimeUnit
import java.util.zip.ZipInputStream

/** v54.25 消委會歷史價回填嘅 UI 狀態。 */
enum class OpwBackfillUiState {
    IDLE, NEEDS_CONSENT, LOADING, DECLINED, DONE, UNAVAILABLE
}

/** 回填狀態（本地 only）：同意與否、已下載檔案、每件追蹤商品嘅嘗試記錄。 */
data class OpwBackfillState(
    val consentGranted: Boolean = false,
    val consentDeclined: Boolean = false,
    val archivesDownloaded: Set<String> = emptySet(),
    val attemptedAtMillis: Map<String, Long> = emptyMap(),
    val foundByWatch: Map<String, Boolean> = emptyMap()
)

/**
 * v54.25：由消委會格價資訊通（OPW，經 DATA.GOV.HK Historical Archive）
 * 回填過去 90 日價錢入價錢走勢圖。
 *
 * - 冇 per-item endpoint：下載月度 zip（過去月份）＋逐日 zip（當月），
 *   一次過約 9.8MB，串流逐行掃 CSV，只留低追蹤商品 itemCode 嘅行。
 * - 月度／逐日 zip 留喺 cacheDir，新加追蹤商品重用，唔使再下載。
 * - 回填點存入 PriceHistoryStore 嘅 history_opw.json，同本地快照分開；
 *   合併時本地點優先。OPW「價格」係標價（優惠另欄），本地快照係
 *   優惠均價，所以做緊優惠嘅日子回填線可能高過本地線——唔 parse
 *   優惠文字計均價，靠本地優先＋來源標示講清楚。
 * - 只限 OPW 覆蓋商品（itemCode 以 P0 開頭、約 2,759 件）；搵唔到
 *   或者品牌／貨名對唔上就唔採用，30 日內唔重試。
 * - 失敗靜靜地保留現有圖表，下次開圖再試；部分檔案成功就用成功嗰啲。
 */
class OpwHistoryBackfill(private val context: Context) {
    companion object {
        private const val TAG = "OpwHistoryBackfill"
        private const val CSV_URL =
            "https://online-price-watch.consumer.org.hk/opw/opendata/pricewatch_zh-Hant.csv"
        private const val LIST_URL =
            "https://app.data.gov.hk/v1/historical-archive/list-file-versions"
        private const val GET_URL =
            "https://app.data.gov.hk/v1/historical-archive/get-file"
        private const val BACKFILL_DAYS = 90
        private const val RETRY_AFTER_MILLIS = 30L * 24 * 60 * 60 * 1000
        const val MIN_LOCAL_POINTS = 14
        private val DATE_IN_NAME = Regex("""(20\d{6})""")
    }

    private val stateFile: File =
        File(File(context.filesDir, PriceHistoryStore.HISTORY_DIR).apply { mkdirs() }, "opw_state.json")
    private val cacheDir: File = File(context.cacheDir, "opw_history").apply { mkdirs() }
    private val moshi = Moshi.Builder().add(KotlinJsonAdapterFactory()).build()
    private val stateAdapter = moshi.adapter(OpwBackfillState::class.java)
    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    @Synchronized
    fun loadState(): OpwBackfillState {
        if (!stateFile.exists()) return OpwBackfillState()
        return try {
            stateAdapter.fromJson(stateFile.readText(Charsets.UTF_8)) ?: OpwBackfillState()
        } catch (e: Exception) {
            Log.e(TAG, "Failed to load OPW backfill state", e)
            OpwBackfillState()
        }
    }

    @Synchronized
    private fun saveState(state: OpwBackfillState) {
        runCatching { stateFile.writeText(stateAdapter.toJson(state), Charsets.UTF_8) }
            .onFailure { Log.e(TAG, "Failed to save OPW backfill state", it) }
    }

    fun grantConsent() {
        saveState(loadState().copy(consentGranted = true, consentDeclined = false))
    }

    fun declineConsent() {
        saveState(loadState().copy(consentDeclined = true))
    }

    /**
     * 呢件追蹤商品使唔使（再）回填：OPW 編號、本地點數少過 14，
     * 而且唔係 30 日內已經嘗試過（搵到定搵唔到都計）。
     */
    fun isEligible(watch: PriceWatchItem, localPointCount: Int): Boolean {
        if (!watch.itemCode.startsWith("P0")) return false
        if (localPointCount >= MIN_LOCAL_POINTS) return false
        val attemptedAt = loadState().attemptedAtMillis[watch.id] ?: return true
        return System.currentTimeMillis() - attemptedAt >= RETRY_AFTER_MILLIS
    }

    /**
     * 執行回填（背景 thread 呼叫）：一次過處理所有傳入嘅追蹤商品。
     * 回傳 true 表示所有需要嘅檔案都拎到（下載或 cache）；false 表示
     * 有檔案失敗，今次結果可能唔完整，唔會標記已嘗試，下次再試。
     */
    fun run(watches: List<PriceWatchItem>): Boolean {
        val targets = watches.filter { it.itemCode.startsWith("P0") && it.id.isNotBlank() }
        if (targets.isEmpty()) return true
        val byCode = targets.groupBy { it.itemCode }

        val archives = listArchives() ?: return false
        if (archives.isEmpty()) return false

        var allOk = true
        val downloaded = loadState().archivesDownloaded.toMutableSet()
        // watchId -> dayMillis -> [wellcome, parknshop]
        val collected = mutableMapOf<String, MutableMap<Long, Array<Double?>>>()
        val identityOk = mutableMapOf<String, Boolean>()

        archives.forEach { archive ->
            val zipFile = ensureArchive(archive)
            if (zipFile == null) {
                allOk = false
                return@forEach
            }
            downloaded.add(archive.timestamp)
            val parsed = runCatching {
                parseArchive(zipFile, archive, byCode, collected, identityOk)
            }.onFailure { e ->
                Log.w(TAG, "Failed to parse archive ${archive.filename}", e)
                zipFile.delete()
            }.isSuccess
            if (!parsed) allOk = false
        }

        // 儲存回填點（品牌／貨名對唔上嘅商品唔採用）
        val pointsByWatch = mutableMapOf<String, List<PriceHistoryPoint>>()
        val foundByWatch = mutableMapOf<String, Boolean>()
        targets.forEach { watch ->
            val days = collected[watch.id].orEmpty()
            val adopt = identityOk[watch.id] == true && days.isNotEmpty()
            foundByWatch[watch.id] = adopt
            pointsByWatch[watch.id] = if (adopt) {
                days.entries.sortedBy { it.key }.map { (dayMillis, prices) ->
                    PriceHistoryPoint(
                        atMillis = dayMillis,
                        wellcomePrice = prices[0],
                        parknshopPrice = prices[1],
                        lowestPrice = listOfNotNull(prices[0], prices[1]).minOrNull()
                    )
                }
            } else {
                emptyList()
            }
        }
        PriceHistoryStore(context).saveOpwPoints(pointsByWatch)

        val state = loadState()
        saveState(
            state.copy(
                archivesDownloaded = downloaded,
                attemptedAtMillis = if (allOk) {
                    state.attemptedAtMillis + targets.associate { it.id to System.currentTimeMillis() }
                } else {
                    state.attemptedAtMillis
                },
                foundByWatch = state.foundByWatch + foundByWatch
            )
        )
        Log.i(
            TAG,
            "Backfill done: archives=${archives.size} allOk=$allOk " +
                "found=${foundByWatch.values.count { it }}/${targets.size}"
        )
        return allOk
    }

    private data class Archive(val timestamp: String, val filename: String, val period: String)

    /** 先問 list-file-versions 拎實際檔案清單，唔 hardcode 月度打包規則。 */
    private fun listArchives(): List<Archive>? {
        val fmt = SimpleDateFormat("yyyyMMdd", Locale.US)
        val end = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -1) }
        val start = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -BACKFILL_DAYS) }
        val url = "$LIST_URL?url=${URLEncoder.encode(CSV_URL, "UTF-8")}" +
            "&start=${fmt.format(start.time)}&end=${fmt.format(end.time)}"
        return try {
            client.newCall(Request.Builder().url(url).build()).execute().use { response ->
                if (!response.isSuccessful) {
                    Log.w(TAG, "list-file-versions HTTP ${response.code}")
                    return null
                }
                val body = response.body?.string() ?: return null
                val files = JSONObject(body).optJSONArray("data-files") ?: return null
                val result = mutableListOf<Archive>()
                for (i in 0 until files.length()) {
                    val item = files.optJSONObject(i) ?: continue
                    val timestamp = item.optString("timestamp")
                    val filename = item.optString("filename")
                    if (timestamp.isBlank() || filename.isBlank()) continue
                    result.add(Archive(timestamp, filename, item.optString("period")))
                }
                result.sortedBy { it.timestamp }
            }
        } catch (e: Exception) {
            Log.w(TAG, "list-file-versions failed", e)
            null
        }
    }

    /** Cache 有就重用，冇就下載（先寫 .tmp，成功先 rename）。 */
    private fun ensureArchive(archive: Archive): File? {
        val target = File(cacheDir, archive.filename)
        if (target.exists() && target.length() > 0) return target
        val url = "$GET_URL?url=${URLEncoder.encode(CSV_URL, "UTF-8")}&time=${archive.timestamp}"
        val tmp = File(cacheDir, archive.filename + ".tmp")
        return try {
            client.newCall(Request.Builder().url(url).build()).execute().use { response ->
                if (!response.isSuccessful) {
                    Log.w(TAG, "get-file ${archive.timestamp} HTTP ${response.code}")
                    return null
                }
                val body = response.body ?: return null
                tmp.outputStream().use { out -> body.byteStream().copyTo(out) }
            }
            if (tmp.length() == 0L) {
                tmp.delete()
                return null
            }
            if (!tmp.renameTo(target)) {
                tmp.copyTo(target, overwrite = true)
                tmp.delete()
            }
            target
        } catch (e: Exception) {
            Log.w(TAG, "Download archive ${archive.timestamp} failed", e)
            tmp.delete()
            null
        }
    }

    private fun parseArchive(
        zipFile: File,
        archive: Archive,
        byCode: Map<String, List<PriceWatchItem>>,
        collected: MutableMap<String, MutableMap<Long, Array<Double?>>>,
        identityOk: MutableMap<String, Boolean>
    ) {
        val cutoff = Calendar.getInstance().apply {
            add(Calendar.DAY_OF_YEAR, -BACKFILL_DAYS)
            set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
        }.timeInMillis

        ZipInputStream(BufferedInputStream(FileInputStream(zipFile))).use { zip ->
            var entry = zip.nextEntry
            while (entry != null) {
                val name = entry.name
                if (!entry.isDirectory && name.endsWith(".csv", ignoreCase = true)) {
                    val dayMillis = dayMillisFromName(name, archive)
                    if (dayMillis != null && dayMillis >= cutoff) {
                        parseCsv(zip, dayMillis, byCode, collected, identityOk)
                    }
                }
                zip.closeEntry()
                entry = zip.nextEntry
            }
        }
    }

    /** 檔案名格式：20261208-1103-pricewatch_zh-Hant.csv（前面可能有 URL 前綴路徑）。 */
    private fun dayMillisFromName(entryName: String, archive: Archive): Long? {
        val base = entryName.substringAfterLast('/')
        val dateText = DATE_IN_NAME.find(base)?.value
            ?: if (archive.period == "D") archive.timestamp else null
            ?: return null
        return try {
            val cal = Calendar.getInstance()
            cal.set(
                dateText.substring(0, 4).toInt(),
                dateText.substring(4, 6).toInt() - 1,
                dateText.substring(6, 8).toInt(),
                12, 0, 0
            )
            cal.set(Calendar.MILLISECOND, 0)
            cal.timeInMillis
        } catch (e: Exception) {
            null
        }
    }

    private fun parseCsv(
        zip: ZipInputStream,
        dayMillis: Long,
        byCode: Map<String, List<PriceWatchItem>>,
        collected: MutableMap<String, MutableMap<Long, Array<Double?>>>,
        identityOk: MutableMap<String, Boolean>
    ) {
        val reader = BufferedReader(InputStreamReader(zip, Charsets.UTF_8))
        var line = reader.readLine()
        while (line != null) {
            // 快速篩走：冇目標編號嘅行唔使 parse
            if (line.contains(",P0")) {
                val fields = parseCsvLine(line)
                if (fields.size >= 8) {
                    val watches = byCode[fields[3].trim()]
                    if (watches != null) {
                        val brand = fields[4].trim()
                        val productName = fields[5].trim()
                        val chain = fields[6].trim().uppercase(Locale.US)
                        val price = fields[7].trim().toDoubleOrNull()
                        if (price != null && price > 0 &&
                            (chain == "WELLCOME" || chain == "PARKNSHOP")
                        ) {
                            watches.forEach { watch ->
                                val ok = identityOk.getOrPut(watch.id) {
                                    identityMatches(watch, brand, productName)
                                }
                                if (ok) {
                                    val day = collected.getOrPut(watch.id) { mutableMapOf() }
                                        .getOrPut(dayMillis) { arrayOfNulls(2) }
                                    if (chain == "WELLCOME") day[0] = price else day[1] = price
                                }
                            }
                        }
                    }
                }
            }
            line = reader.readLine()
        }
    }

    /**
     * 核對品牌／貨名：追蹤商品名或搜尋字包含 OPW 品牌或貨名
     * （或反過來）先採用，防編號重用／配錯商品。
     */
    private fun identityMatches(watch: PriceWatchItem, brand: String, productName: String): Boolean {
        fun norm(s: String) = s.lowercase(Locale.ROOT)
            .replace(Regex("""[\s\p{Punct}]+"""), "")
        val watchText = norm(watch.productName + watch.searchKeyword)
        if (watchText.isBlank()) return true
        val brandNorm = norm(brand)
        val nameNorm = norm(productName)
        return (brandNorm.length >= 2 && watchText.contains(brandNorm)) ||
            (nameNorm.length >= 2 && watchText.contains(nameNorm)) ||
            (nameNorm.length >= 2 && nameNorm.contains(watchText))
    }

    /** 簡單 CSV 行 parser：支援引號包住同 "" 跳脫。 */
    private fun parseCsvLine(line: String): List<String> {
        val fields = mutableListOf<String>()
        val sb = StringBuilder()
        var inQuotes = false
        var i = 0
        while (i < line.length) {
            val c = line[i]
            when {
                inQuotes && c == '"' && i + 1 < line.length && line[i + 1] == '"' -> {
                    sb.append('"'); i++
                }
                c == '"' -> inQuotes = !inQuotes
                c == ',' && !inQuotes -> {
                    fields.add(sb.toString()); sb.clear()
                }
                else -> sb.append(c)
            }
            i++
        }
        fields.add(sb.toString())
        return fields
    }
}
