package com.example.data.repository

import android.annotation.SuppressLint
import android.content.Context
import android.os.Build
import android.util.Log
import android.webkit.WebView
import android.webkit.WebViewClient
import com.example.data.model.PriceWatchRawItem
import com.example.data.model.ProductImageInfo
import com.example.data.model.ProductPriceResult
import com.example.data.model.SimilarProductCandidate
import com.example.data.model.SimilarProductMatcher
import com.example.data.model.SimilarProductSeed
import com.example.data.model.SupermarketComparison
import com.example.data.model.TodaySpecial
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import org.json.JSONTokener
import java.io.File
import java.net.URLEncoder
import java.text.Normalizer
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit
import java.util.regex.Pattern

data class SearchPriceOutcome(
    val results: List<ProductPriceResult>,
    val matchedQuery: String,
    val attemptedQueries: List<String>,
    val usedFallback: Boolean
)

class SupermarketPriceRepository(private val context: Context) {

    companion object {
        private const val TAG = "SupermarketPriceRepo"
        private const val OPW_URL = "https://online-price-watch.consumer.org.hk/opw/opendata/pricewatch.json"
        private const val WELLCOME_SEARCH_URL = "https://www.wellcome.com.hk/api/item/wareSearch"
        private const val WELLCOME_INIT_URL = "https://www.wellcome.com.hk/api/terns/init"
        private const val PNS_SEARCH_API_BASE = "https://api.pns.hk/api/v2/pnshk/products/search"
        private const val CACHE_FILE_NAME = "opw_pricewatch_cache.json"
        private const val CACHE_EXPIRY_MS = 6 * 60 * 60 * 1000L // 6 小時快取
        private const val SEARCH_OUTCOME_CACHE_TTL_MS = 2 * 60 * 1000L
        private const val PNS_BLOCK_COOLDOWN_MS = 10 * 60 * 1000L
        private const val BROWSER_USER_AGENT =
            "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Mobile Safari/537.36"
        private const val ACCEPT_IMAGE_HEADER =
            "image/webp,image/png,image/jpeg,image/*,*/*;q=0.8"

        private val JSON_MEDIA_TYPE = "application/json; charset=UTF-8".toMediaType()
        private val NG_STATE_REGEX = Regex(
            """<script[^>]*id=["']ng-state["'][^>]*>(.*?)</script>""",
            setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE)
        )
        private val EXCLUDED_IMAGE_TOKEN_REGEX = Regex(
            """(?:^|[/_\-.])(logo|icon|favicon|banner|badge|flag|arrow|avatar|placeholder|app-store|google-play|sprite|loading|spinner)(?:$|[/_\-.0-9])"""
        )
        private val NUMERIC_BARCODE_REGEX = Regex("^\\d{8,14}$")

        internal fun isNumericBarcodeQuery(query: String): Boolean =
            NUMERIC_BARCODE_REGEX.matches(query.trim())

        // Shared across dialog openings and ViewModel prefetches for near-instant lookups
        private val sharedClient: OkHttpClient by lazy {
            OkHttpClient.Builder()
                .connectTimeout(10, TimeUnit.SECONDS)
                .readTimeout(20, TimeUnit.SECONDS)
                .followRedirects(true)
                .build()
        }

        private val fastSearchClient: OkHttpClient by lazy {
            sharedClient.newBuilder()
                .connectTimeout(6, TimeUnit.SECONDS)
                .readTimeout(8, TimeUnit.SECONDS)
                .build()
        }

        private val sharedMoshi: Moshi by lazy {
            Moshi.Builder()
                .add(KotlinJsonAdapterFactory())
                .build()
        }

        private val sharedAdapter by lazy {
            val listType = Types.newParameterizedType(List::class.java, PriceWatchRawItem::class.java)
            sharedMoshi.adapter<List<PriceWatchRawItem>>(listType)
        }

        private val opwLoadMutex = Mutex()
        @Volatile
        private var opwMemoryCache: List<IndexedOpwItem>? = null
        @Volatile
        private var wellcomeParams = WellcomeStoreParams()
        @Volatile
        private var wellcomeParamsWarmed = false
        @Volatile
        private var pnsDirectApiBlockedUntilMs = 0L

        private data class CachedSearchOutcome(
            val outcome: SearchPriceOutcome,
            val timestampMs: Long
        )

        private val searchOutcomeCache = ConcurrentHashMap<String, CachedSearchOutcome>()
        private val inFlightSearches = ConcurrentHashMap<String, Deferred<Result<SearchPriceOutcome>>>()

        private val imageCache = ConcurrentHashMap<String, ProductImageInfo>()
        private val imageCandidatesCache = ConcurrentHashMap<String, List<ProductImageInfo>>()
        private val imageFetchSemaphore = Semaphore(4)
    }

    private data class IndexedOpwItem(
        val raw: PriceWatchRawItem,
        val nameZhHant: String,
        val nameZhHans: String,
        val nameEn: String,
        val brandZhHant: String,
        val brandZhHans: String,
        val brandEn: String,
        val catZh: String,
        val zhJoined: String,
        val hansJoined: String,
        val enJoined: String,
        val fullText: String,
        val fullCompact: String,
        val productName: String,
        val brandName: String,
        val categoryName: String,
        val searchLabel: String
    )

    private val inFlightImageFetches = ConcurrentHashMap<String, Deferred<ProductImageInfo?>>()

    private data class WellcomeStoreParams(
        val venderId: Int = 5,
        val storeId: Int = 43,
        val venderBrandId: Int = 6,
        val dmTenantId: Int = 15,
        val shipmentType: Int = 1
    )

    private data class LiveStoreProduct(
        val storeCode: String, // "WELLCOME" or "PARKNSHOP"
        val skuCode: String,
        val productName: String,
        val brandName: String,
        val categoryName: String,
        val comparison: SupermarketComparison,
        val imageInfo: ProductImageInfo?,
        val relevanceScore: Int
    )

    private data class ScoredResult(
        val result: ProductPriceResult,
        val score: Int
    )

    private data class SourceBundle(
        val opw: Result<List<ScoredResult>>,
        val wellcome: Result<List<LiveStoreProduct>>,
        val pns: Result<List<LiveStoreProduct>>
    ) {
        val allFailed: Boolean
            get() = opw.isFailure && wellcome.isFailure && pns.isFailure
    }

    private val client: OkHttpClient
        get() = sharedClient

    // PARKnSHOP direct API uses shared fast OkHttp pool, with SSR HTML & WebView fallbacks
    private val pnsClient: OkHttpClient
        get() = fastSearchClient

    private val adapter
        get() = sharedAdapter

    /**
     * Pre-warms Consumer Council OPW catalog in memory and refreshes Wellcome store params in background
     * so price searches after photo/barcode scan run with zero cold-load delay.
     */
    suspend fun warmUp() = withContext(Dispatchers.IO) {
        coroutineScope {
            val opwJob = async { runCatching { getOrFetchPriceData() } }
            val wellcomeJob = async {
                if (!wellcomeParamsWarmed) {
                    runCatching {
                        refreshWellcomeStoreParams()?.let {
                            wellcomeParams = it
                            wellcomeParamsWarmed = true
                        }
                    }
                }
            }
            opwJob.await()
            wellcomeJob.await()
        }
    }

    /**
     * v54.21 今日特價：由已下載嘅消委會 OPW 數據（6 小時快取，同查價共用）抽出
     * 百佳／惠康當日所有做緊優惠嘅貨，唔使額外網絡請求。
     * 按大分類 → 貨名 → 超市排序，同一件貨兩間嘅優惠會排埋一齊方便比較。
     */
    suspend fun loadTodaySpecials(): List<TodaySpecial> = withContext(Dispatchers.IO) {
        val items = getOrFetchPriceData()
        val result = mutableListOf<TodaySpecial>()
        for (item in items) {
            for (offer in item.raw.offers) {
                val chain = offer.supermarketCode.uppercase()
                if (chain != "WELLCOME" && chain != "PARKNSHOP") continue
                val offerText = offer.getOfferText().trim()
                if (offerText.isBlank()) continue
                val price = item.raw.prices
                    .firstOrNull { it.supermarketCode.equals(chain, ignoreCase = true) }
                    ?.price?.toDoubleOrNull()
                val categoryTop = item.raw.cat1Name?.getBestText()
                    ?.substringBefore(" / ")?.trim().orEmpty()
                result.add(
                    TodaySpecial(
                        itemCode = item.raw.code.orEmpty(),
                        productName = item.productName,
                        brandName = item.brandName,
                        categoryTop = categoryTop,
                        categoryName = item.categoryName,
                        chainCode = chain,
                        price = price,
                        offerText = offerText,
                        searchText = item.fullText
                    )
                )
            }
        }
        result.sortedWith(compareBy({ it.categoryTop }, { it.productName }, { it.chainCode }))
    }

    /**
     * Search products by keyword across Consumer Council Online Price Watch AND
     * live Wellcome (惠康) + PARKnSHOP (百佳) official search APIs in parallel.
     */
    suspend fun searchPrices(query: String): Result<List<ProductPriceResult>> = withContext(Dispatchers.IO) {
        val cleanQuery = query.trim()
        if (cleanQuery.isBlank()) {
            return@withContext Result.success(emptyList())
        }

        val normalizedQuery = normalizeText(cleanQuery)
        val tokens = normalizedQuery.split(Regex("[\\s,，+]+")).filter { it.isNotBlank() }
        val bundle = searchSingleQueryBundle(cleanQuery, normalizedQuery, tokens)
        if (bundle.allFailed) {
            return@withContext Result.failure(
                Exception("暫無可用的超市價格資料，請檢查網絡連線")
            )
        }

        val merged = mergeAllSources(
            bundle.opw.getOrDefault(emptyList()),
            bundle.wellcome.getOrDefault(emptyList()),
            bundle.pns.getOrDefault(emptyList()),
            normalizedQuery,
            tokens
        )
        Result.success(merged)
    }

    /**
     * v54.16 「附近邊間最平」: OPW-index-only best match for one item name.
     * Unlike [searchPrices] this never touches the live Wellcome / PARKnSHOP
     * sites (no WebView), so it is cheap enough to call once per visible
     * list item: the OPW JSON is loaded once and then searched in memory.
     * Returns null when the OPW index has no WELLCOME / PARKnSHOP price
     * for the item.
     */
    suspend fun findBestOpwMatch(query: String): ProductPriceResult? = withContext(Dispatchers.IO) {
        val cleanQuery = query.trim()
        if (cleanQuery.isBlank()) return@withContext null
        val normalizedQuery = normalizeText(cleanQuery)
        val tokens = normalizedQuery.split(Regex("[\\s,，+]+")).filter { it.isNotBlank() }
        val matched = searchOpwSafe(normalizedQuery, tokens).getOrNull().orEmpty()
        matched.firstOrNull()?.result
    }

    /**
     * v54.57 「類似商品」：格價頁搜尋結果下面，列出同類替代選擇連惠康／百佳價。
     * 純用已下載嘅 OPW 數據（同查價共用 6 小時快取，冇額外網絡請求、冇作價）：
     * 以頭 3 件結果做種子（分類由 OPW 索引查返 cat1/cat2/cat3；種子唔喺 OPW
     * 就用結果本身嘅 categoryName），候選係 OPW 入面有惠康／百佳價錢或優惠嘅貨，
     * 配對規則見 [SimilarProductMatcher]。已經顯示嘅結果會排除；冇類似商品回空 list。
     */
    suspend fun findSimilarProducts(
        results: List<ProductPriceResult>,
        limit: Int = 10
    ): List<ProductPriceResult> = withContext(Dispatchers.IO) {
        if (results.isEmpty()) return@withContext emptyList()
        val allItems = runCatching { getOrFetchPriceData() }.getOrNull().orEmpty()
        if (allItems.isEmpty()) return@withContext emptyList()

        val indexedByCode = allItems
            .filter { !it.raw.code.isNullOrBlank() }
            .associateBy { it.raw.code.orEmpty() }

        val seeds = results.take(3).map { result ->
            val indexed = indexedByCode[result.itemCode]
            if (indexed != null) {
                SimilarProductSeed(
                    itemCode = result.itemCode,
                    productName = indexed.productName,
                    brandName = indexed.brandName,
                    cat1 = indexed.raw.cat1Name?.getBestText().orEmpty(),
                    cat2 = indexed.raw.cat2Name?.getBestText().orEmpty(),
                    cat3 = indexed.raw.cat3Name?.getBestText().orEmpty()
                )
            } else {
                SimilarProductSeed(
                    itemCode = result.itemCode,
                    productName = result.productName,
                    brandName = result.brandName,
                    cat1 = "",
                    cat2 = "",
                    cat3 = result.categoryName
                )
            }
        }

        val candidates = allItems.mapNotNull { indexed ->
            if (indexed.raw.code.isNullOrBlank()) return@mapNotNull null
            val chainPrices = indexed.raw.prices.filter {
                it.supermarketCode.equals("WELLCOME", ignoreCase = true) ||
                    it.supermarketCode.equals("PARKNSHOP", ignoreCase = true)
            }
            val chainOffers = indexed.raw.offers.filter {
                it.supermarketCode.equals("WELLCOME", ignoreCase = true) ||
                    it.supermarketCode.equals("PARKNSHOP", ignoreCase = true)
            }
            if (chainPrices.isEmpty() && chainOffers.isEmpty()) return@mapNotNull null
            SimilarProductCandidate(
                itemCode = indexed.raw.code.orEmpty(),
                productName = indexed.productName,
                brandName = indexed.brandName,
                cat1 = indexed.raw.cat1Name?.getBestText().orEmpty(),
                cat2 = indexed.raw.cat2Name?.getBestText().orEmpty(),
                cat3 = indexed.raw.cat3Name?.getBestText().orEmpty(),
                lowestPrice = chainPrices.mapNotNull { it.price?.toDoubleOrNull() }.minOrNull()
            )
        }

        val ranked = SimilarProductMatcher.rank(
            seeds = seeds,
            candidates = candidates,
            excludeCodes = results.map { it.itemCode }.filter { it.isNotBlank() }.toSet(),
            excludeNameKeys = results
                .map { SimilarProductMatcher.nameKey(it.brandName, it.productName) }
                .toSet(),
            limit = limit
        )

        ranked.mapNotNull { candidate ->
            val indexed = indexedByCode[candidate.itemCode] ?: return@mapNotNull null
            val wellcomePrice = indexed.raw.prices.find {
                it.supermarketCode.equals("WELLCOME", ignoreCase = true)
            }
            val parknshopPrice = indexed.raw.prices.find {
                it.supermarketCode.equals("PARKNSHOP", ignoreCase = true)
            }
            val wellcomeOffer = indexed.raw.offers.find {
                it.supermarketCode.equals("WELLCOME", ignoreCase = true)
            }
            val parknshopOffer = indexed.raw.offers.find {
                it.supermarketCode.equals("PARKNSHOP", ignoreCase = true)
            }
            val wellcomeComp = buildComparison(
                supermarketName = "惠康 Wellcome",
                code = "WELLCOME",
                rawPrice = wellcomePrice?.price,
                offerText = wellcomeOffer?.getOfferText(),
                productName = indexed.searchLabel
            )
            val parknshopComp = buildComparison(
                supermarketName = "百佳 PARKnSHOP",
                code = "PARKNSHOP",
                rawPrice = parknshopPrice?.price,
                offerText = parknshopOffer?.getOfferText(),
                productName = indexed.searchLabel
            )
            if (wellcomeComp == null && parknshopComp == null) return@mapNotNull null
            finalizeProductResult(
                itemCode = candidate.itemCode,
                productName = indexed.productName,
                brandName = indexed.brandName,
                categoryName = indexed.categoryName,
                wellcome = wellcomeComp,
                parknshop = parknshopComp
            )
        }
    }

    /**
     * Search using primary query and automatically fall back to simpler/alternative keywords
     * when zero results are found, or supplement a missing supermarket store when only one store matched.
     * Deduplicates in-flight searches and caches non-empty outcomes briefly across dialog openings.
     */
    suspend fun searchPricesWithFallbacks(
        primaryQuery: String,
        fallbackQueries: List<String> = emptyList()
    ): Result<SearchPriceOutcome> = withContext(Dispatchers.IO) {
        val candidates = buildFallbackCandidates(primaryQuery, fallbackQueries)
        if (candidates.isEmpty()) {
            return@withContext Result.success(
                SearchPriceOutcome(
                    results = emptyList(),
                    matchedQuery = "",
                    attemptedQueries = emptyList(),
                    usedFallback = false
                )
            )
        }

        val cacheKey = candidates.joinToString("|") { it.lowercase() }
        val now = System.currentTimeMillis()
        searchOutcomeCache[cacheKey]?.let { cached ->
            if (now - cached.timestampMs <= SEARCH_OUTCOME_CACHE_TTL_MS && cached.outcome.results.isNotEmpty()) {
                return@withContext Result.success(cached.outcome)
            }
        }

        inFlightSearches[cacheKey]?.let { existing ->
            return@withContext existing.await()
        }

        val deferred = CompletableDeferred<Result<SearchPriceOutcome>>()
        val existing = inFlightSearches.putIfAbsent(cacheKey, deferred)
        if (existing != null) {
            return@withContext existing.await()
        }

        try {
            val result = executeSearchWithFallbacks(candidates)
            result.onSuccess { outcome ->
                if (outcome.results.isNotEmpty()) {
                    searchOutcomeCache[cacheKey] = CachedSearchOutcome(outcome, System.currentTimeMillis())
                }
            }
            deferred.complete(result)
            result
        } catch (e: Exception) {
            val failure = Result.failure<SearchPriceOutcome>(e)
            deferred.complete(failure)
            failure
        } finally {
            inFlightSearches.remove(cacheKey, deferred)
        }
    }

    private suspend fun executeSearchWithFallbacks(
        candidates: List<String>
    ): Result<SearchPriceOutcome> = coroutineScope {
        val primary = candidates.first()
        val primaryNorm = normalizeText(primary)
        val primaryTokens = primaryNorm.split(Regex("[\\s,，+]+")).filter { it.isNotBlank() }
        val attempted = mutableListOf(primary)

        val accumulatedOpw = mutableListOf<ScoredResult>()
        val accumulatedWellcome = mutableListOf<LiveStoreProduct>()
        val accumulatedPns = mutableListOf<LiveStoreProduct>()
        var allAttemptsFailed = true

        val firstBundle = searchSingleQueryBundle(primary, primaryNorm, primaryTokens)
        if (!firstBundle.allFailed) allAttemptsFailed = false
        accumulatedOpw += firstBundle.opw.getOrDefault(emptyList())
        accumulatedWellcome += firstBundle.wellcome.getOrDefault(emptyList())
        accumulatedPns += firstBundle.pns.getOrDefault(emptyList())

        var merged = mergeAllSources(
            accumulatedOpw,
            accumulatedWellcome,
            accumulatedPns,
            primaryNorm,
            primaryTokens
        )
        var matchedQuery = primary
        var usedFallback = false

        // 1. If primary yielded zero results, evaluate remaining candidates in parallel batches of 2
        var nextIdx = 1
        while (merged.isEmpty() && nextIdx < candidates.size) {
            val batch = candidates.subList(nextIdx, minOf(nextIdx + 2, candidates.size))
            nextIdx += batch.size

            val batchBundles = batch.map { cand ->
                attempted.add(cand)
                val norm = normalizeText(cand)
                val toks = norm.split(Regex("[\\s,，+]+")).filter { it.isNotBlank() }
                async {
                    Triple(cand, norm to toks, searchSingleQueryBundle(cand, norm, toks))
                }
            }.awaitAll()

            for ((cand, normToks, bundle) in batchBundles) {
                val (norm, toks) = normToks
                if (!bundle.allFailed) allAttemptsFailed = false
                accumulatedOpw += bundle.opw.getOrDefault(emptyList())
                accumulatedWellcome += bundle.wellcome.getOrDefault(emptyList())
                accumulatedPns += bundle.pns.getOrDefault(emptyList())

                if (merged.isEmpty()) {
                    val nextMerged = mergeAllSources(
                        accumulatedOpw,
                        accumulatedWellcome,
                        accumulatedPns,
                        norm,
                        toks
                    )
                    if (nextMerged.isNotEmpty()) {
                        merged = nextMerged
                        matchedQuery = cand
                        usedFallback = true
                    }
                }
            }
        }

        // 2. If we have results from only one supermarket, query up to 2 supplementary candidates in parallel
        if (merged.isNotEmpty() && nextIdx < candidates.size) {
            val hasWellcome = merged.any { it.wellcome != null }
            val hasPns = merged.any { it.parknshop != null }
            if (!hasWellcome || !hasPns) {
                val supBatch = candidates.subList(nextIdx, minOf(nextIdx + 2, candidates.size))
                val supBundles = supBatch.map { cand ->
                    attempted.add(cand)
                    val norm = normalizeText(cand)
                    val toks = norm.split(Regex("[\\s,，+]+")).filter { it.isNotBlank() }
                    async {
                        searchMissingStoreBundle(
                            rawQuery = cand,
                            normalizedQuery = norm,
                            tokens = toks,
                            needWellcome = !hasWellcome,
                            needPns = !hasPns
                        )
                    }
                }.awaitAll()

                for (supBundle in supBundles) {
                    if (!supBundle.allFailed) allAttemptsFailed = false
                    accumulatedOpw += supBundle.opw.getOrDefault(emptyList())
                    if (!hasWellcome) accumulatedWellcome += supBundle.wellcome.getOrDefault(emptyList())
                    if (!hasPns) accumulatedPns += supBundle.pns.getOrDefault(emptyList())
                }

                val activeNorm = normalizeText(matchedQuery)
                val activeToks = activeNorm.split(Regex("[\\s,，+]+")).filter { it.isNotBlank() }
                merged = mergeAllSources(
                    accumulatedOpw.distinctBy { it.result.itemCode.ifBlank { it.result.productName } },
                    accumulatedWellcome.distinctBy { it.skuCode },
                    accumulatedPns.distinctBy { it.skuCode },
                    activeNorm,
                    activeToks
                )
            }
        }

        if (merged.isEmpty() && allAttemptsFailed) {
            return@coroutineScope Result.failure(
                Exception("暫無可用的超市價格資料，請檢查網絡連線")
            )
        }

        Result.success(
            SearchPriceOutcome(
                results = merged,
                matchedQuery = matchedQuery,
                attemptedQueries = attempted.distinct(),
                usedFallback = usedFallback
            )
        )
    }

    private suspend fun searchSingleQueryBundle(
        rawQuery: String,
        normalizedQuery: String,
        tokens: List<String>
    ): SourceBundle = coroutineScope {
        // Wellcome wareSearch & Consumer Council OPW do not reliably index raw EAN/UPC barcodes
        // and Wellcome returns unrelated/recommended SKUs when queried with 8-14 digit numbers.
        val isBarcodeQuery = isNumericBarcodeQuery(rawQuery)
        val opwDeferred = if (isBarcodeQuery) {
            async { Result.success(emptyList()) }
        } else {
            async { searchOpwSafe(normalizedQuery, tokens) }
        }
        val wellcomeDeferred = if (isBarcodeQuery) {
            async { Result.success(emptyList()) }
        } else {
            async { searchWellcomeLiveSafe(rawQuery, normalizedQuery, tokens) }
        }
        val pnsDeferred = async { searchParknShopLiveSafe(rawQuery, normalizedQuery, tokens) }
        SourceBundle(
            opw = opwDeferred.await(),
            wellcome = wellcomeDeferred.await(),
            pns = pnsDeferred.await()
        )
    }

    private suspend fun searchMissingStoreBundle(
        rawQuery: String,
        normalizedQuery: String,
        tokens: List<String>,
        needWellcome: Boolean,
        needPns: Boolean
    ): SourceBundle = coroutineScope {
        val isBarcodeQuery = isNumericBarcodeQuery(rawQuery)
        val opwDeferred = if (isBarcodeQuery) {
            async { Result.success(emptyList()) }
        } else {
            async { searchOpwSafe(normalizedQuery, tokens) }
        }
        val wellcomeDeferred = if (needWellcome && !isBarcodeQuery) {
            async { searchWellcomeLiveSafe(rawQuery, normalizedQuery, tokens) }
        } else {
            async { Result.success(emptyList()) }
        }
        val pnsDeferred = if (needPns) {
            async { searchParknShopLiveSafe(rawQuery, normalizedQuery, tokens) }
        } else {
            async { Result.success(emptyList()) }
        }
        SourceBundle(
            opw = opwDeferred.await(),
            wellcome = wellcomeDeferred.await(),
            pns = pnsDeferred.await()
        )
    }

    private fun buildFallbackCandidates(primaryQuery: String, aiFallbacks: List<String>): List<String> {
        val cleanPrimary = primaryQuery.trim()
        if (cleanPrimary.isBlank()) return emptyList()

        val rawCandidates = mutableListOf<String>()
        rawCandidates.add(cleanPrimary)

        fun stripSpecs(s: String): String {
            return s
                .replace(Regex("[（(][^）)]*[）)]"), " ")
                .replace(
                    Regex(
                        "\\d+(?:\\.\\d+)?\\s*(?:毫升|公升|升|克|公斤|千克|kg|g|ml|l|pcs|個裝|包裝|罐裝|支裝|盒裝|條裝|裝|入|包|罐|盒|x\\s*\\d+)",
                        RegexOption.IGNORE_CASE
                    ),
                    " "
                )
                .replace(Regex("\\s+"), " ")
                .trim()
        }

        fun splitAsciiCjk(s: String): String {
            return s
                .replace(Regex("([A-Za-z0-9])([\\u4e00-\\u9fff])"), "$1 $2")
                .replace(Regex("([\\u4e00-\\u9fff])([A-Za-z])"), "$1 $2")
                .replace(Regex("\\s+"), " ")
                .trim()
        }

        val strippedPrimary = stripSpecs(cleanPrimary)
        if (strippedPrimary.length >= 2) rawCandidates.add(strippedPrimary)

        val hkNormalized = normalizeHkVariants(strippedPrimary.ifBlank { cleanPrimary })
        if (hkNormalized.length >= 2) rawCandidates.add(hkNormalized)

        val spacedPrimary = splitAsciiCjk(strippedPrimary.ifBlank { cleanPrimary })
        if (spacedPrimary.length >= 2) rawCandidates.add(spacedPrimary)

        aiFallbacks.forEach { fb ->
            val cleanFb = fb.trim()
            if (cleanFb.isNotBlank()) {
                rawCandidates.add(cleanFb)
                val strippedFb = stripSpecs(cleanFb)
                if (strippedFb.length >= 2) rawCandidates.add(strippedFb)
            }
        }

        val tokens = spacedPrimary.split(Regex("[\\s,，+]+")).filter { it.length >= 2 }
        if (tokens.size >= 2) {
            rawCandidates.add(tokens.last())
            rawCandidates.add(tokens.first())
        }

        val seen = HashSet<String>()
        return rawCandidates.mapNotNull { cand ->
            val trimmed = cand.trim()
            val key = trimmed.lowercase()
            if (trimmed.isNotBlank() && seen.add(key)) trimmed else null
        }.take(6)
    }

    private suspend fun searchOpwSafe(
        normalizedQuery: String,
        tokens: List<String>
    ): Result<List<ScoredResult>> {
        return try {
            val allItems = getOrFetchPriceData()
            if (allItems.isEmpty()) {
                return Result.failure(IllegalStateException("OPW empty"))
            }

            val contentTokens = tokens.filter { tok ->
                tok.isNotBlank() && !tok.matches(Regex("\\d+(?:\\.\\d+)?(?:ml|g|kg|l|pcs)?"))
            }

            fun evaluateOpwMatches(requireAllTokens: Boolean, useContentTokensOnly: Boolean): List<ScoredResult> {
                val activeTokens = if (useContentTokensOnly && contentTokens.isNotEmpty()) contentTokens else tokens
                val activeCompactTokens = activeTokens.map { compactText(it) }.filter { it.isNotBlank() }
                val list = mutableListOf<ScoredResult>()

                for (indexed in allItems) {
                    val item = indexed.raw
                    val isMatch = if (activeTokens.size > 1) {
                        val matchedCount = activeTokens.indices.count { idx ->
                            val tok = activeTokens[idx]
                            val cTok = activeCompactTokens.getOrElse(idx) { tok }
                            indexed.fullText.contains(tok) || indexed.fullCompact.contains(cTok)
                        }
                        if (requireAllTokens) {
                            matchedCount == activeTokens.size
                        } else {
                            matchedCount >= maxOf(1, activeTokens.size - 1)
                        }
                    } else {
                        val singleNorm = activeTokens.firstOrNull() ?: normalizedQuery
                        val singleCompact = compactText(singleNorm)
                        indexed.zhJoined.contains(singleCompact) ||
                            indexed.hansJoined.contains(singleCompact) ||
                            indexed.enJoined.contains(singleNorm) ||
                            indexed.fullCompact.contains(singleCompact) ||
                            indexed.fullText.contains(singleNorm)
                    }

                    if (!isMatch) continue

                    val wellcomePrice = item.prices.find { it.supermarketCode.equals("WELLCOME", ignoreCase = true) }
                    val parknshopPrice = item.prices.find { it.supermarketCode.equals("PARKNSHOP", ignoreCase = true) }
                    val wellcomeOffer = item.offers.find { it.supermarketCode.equals("WELLCOME", ignoreCase = true) }
                    val parknshopOffer = item.offers.find { it.supermarketCode.equals("PARKNSHOP", ignoreCase = true) }

                    if (wellcomePrice == null && parknshopPrice == null && wellcomeOffer == null && parknshopOffer == null) {
                        continue
                    }

                    val wellcomeComp = buildComparison(
                        supermarketName = "惠康 Wellcome",
                        code = "WELLCOME",
                        rawPrice = wellcomePrice?.price,
                        offerText = wellcomeOffer?.getOfferText(),
                        productName = indexed.searchLabel
                    )
                    val parknshopComp = buildComparison(
                        supermarketName = "百佳 PARKnSHOP",
                        code = "PARKNSHOP",
                        rawPrice = parknshopPrice?.price,
                        offerText = parknshopOffer?.getOfferText(),
                        productName = indexed.searchLabel
                    )

                    if (wellcomeComp == null && parknshopComp == null) continue

                    val baseResult = finalizeProductResult(
                        itemCode = item.code.orEmpty(),
                        productName = indexed.productName,
                        brandName = indexed.brandName,
                        categoryName = indexed.categoryName,
                        wellcome = wellcomeComp,
                        parknshop = parknshopComp
                    )

                    var score = scoreTextMatch(normalizedQuery, activeTokens, indexed.brandName, indexed.productName)
                    if (!requireAllTokens) score -= 20
                    if (wellcomeComp != null && parknshopComp != null) score += 25
                    list.add(ScoredResult(baseResult, score))
                }
                return list
            }

            var matched = evaluateOpwMatches(requireAllTokens = true, useContentTokensOnly = false)
            if (matched.isEmpty() && contentTokens.isNotEmpty() && contentTokens.size < tokens.size) {
                matched = evaluateOpwMatches(requireAllTokens = true, useContentTokensOnly = true)
            }
            if (matched.isEmpty() && contentTokens.size >= 2) {
                matched = evaluateOpwMatches(requireAllTokens = false, useContentTokensOnly = true)
            }

            Result.success(matched.sortedByDescending { it.score }.take(20))
        } catch (e: Exception) {
            Log.w(TAG, "OPW search failed", e)
            Result.failure(e)
        }
    }

    private suspend fun searchWellcomeLiveSafe(
        rawQuery: String,
        normalizedQuery: String,
        tokens: List<String>
    ): Result<List<LiveStoreProduct>> {
        return try {
            val responseJson = runCatching { executeWellcomeSearch(rawQuery, wellcomeParams) }.getOrNull()
            val finalJson = if (responseJson == null || responseJson.optString("code") != "0000") {
                val refreshed = refreshWellcomeStoreParams()
                if (refreshed != null) {
                    wellcomeParams = refreshed
                    wellcomeParamsWarmed = true
                    runCatching { executeWellcomeSearch(rawQuery, refreshed) }.getOrNull()
                } else {
                    responseJson
                }
            } else {
                wellcomeParamsWarmed = true
                responseJson
            }

            if (finalJson != null && finalJson.optString("code") == "0000") {
                val data = finalJson.optJSONObject("data")
                val wareList = data?.optJSONArray("wareList")
                val parsed = if (wareList != null && wareList.length() > 0) {
                    parseWellcomeWareList(wareList, normalizedQuery, tokens)
                } else {
                    emptyList()
                }
                // Wellcome API succeeded cleanly (even if 0 items) — never stall 10-16s in WebView
                return Result.success(parsed)
            }

            // Fallback to headless WebView DOM scraping ONLY when Wellcome API failed or blocked
            val webViewResults = fetchWellcomeProductsViaWebView(rawQuery, normalizedQuery, tokens)
            if (webViewResults != null) {
                Result.success(webViewResults)
            } else {
                Result.failure(IllegalStateException("Wellcome API failed"))
            }
        } catch (e: Exception) {
            Log.w(TAG, "Wellcome live search failed for '$rawQuery'", e)
            Result.failure(e)
        }
    }

    private fun parseWellcomeWareList(
        wareList: JSONArray,
        normalizedQuery: String,
        tokens: List<String>
    ): List<LiveStoreProduct> {

            val results = mutableListOf<LiveStoreProduct>()
            for (i in 0 until wareList.length()) {
                val ware = wareList.optJSONObject(i) ?: continue
                val wareName = ware.optString("wareName").trim()
                if (wareName.isBlank()) continue

                val sku = ware.optString("sku").ifBlank { ware.optString("wareId") }.trim()
                val promoVo = ware.optJSONObject("promotionWareVO")

                val onlinePrice = ware.optDouble("onlinePrice", -1.0).takeIf { it > 0 }?.div(100.0)
                val onlinePromoPrice = ware.optDouble("onlinePromotionPrice", -1.0).takeIf { it > 0 }?.div(100.0)
                val warePrice = ware.optString("warePrice").toDoubleOrNull()?.takeIf { it > 0 }?.div(100.0)

                val origPrice = promoVo?.optDouble("origPrice", -1.0)?.takeIf { it > 0 }?.div(100.0)
                    ?: onlinePrice
                    ?: warePrice
                val unitProPrice = promoVo?.optDouble("unitProPrice", -1.0)?.takeIf { it > 0 }?.div(100.0)
                    ?: onlinePromoPrice

                val currentPrice = unitProPrice ?: origPrice ?: continue
                if (currentPrice <= 0.0) continue

                val promoTags = mutableListOf<String>()
                val promoList = promoVo?.optJSONArray("promotionInfoList")
                if (promoList != null) {
                    for (j in 0 until promoList.length()) {
                        val pObj = promoList.optJSONObject(j) ?: continue
                        val displayInfo = pObj.optJSONObject("displayInfo")
                        val tag = displayInfo?.optString("proTag")?.trim().orEmpty()
                            .ifBlank { displayInfo?.optString("proSlogan")?.trim().orEmpty() }
                            .ifBlank { pObj.optString("proName").trim() }
                        if (tag.isNotBlank() && !promoTags.contains(tag)) {
                            promoTags.add(tag)
                        }
                    }
                }

                val isPriceReduced = origPrice != null && currentPrice + 0.01 < origPrice
                val rawOfferTag = promoTags.take(2).joinToString(" / ")
                val parsedPromoUnit = if (rawOfferTag.isNotBlank()) parsePromoUnit(rawOfferTag, currentPrice) else null

                val offerDescription = when {
                    rawOfferTag.isNotBlank() && isPriceReduced ->
                        "$rawOfferTag (原價 HK$ ${String.format("%.2f", origPrice)})"
                    rawOfferTag.isNotBlank() -> rawOfferTag
                    isPriceReduced -> "特價 (原價 HK$ ${String.format("%.2f", origPrice)})"
                    else -> null
                }

                val encodedSlug = URLEncoder.encode(wareName.replace("/", "|"), "UTF-8").replace("+", "%20")
                val productUrl = if (sku.isNotBlank()) {
                    "https://www.wellcome.com.hk/zh-hant/p/$encodedSlug/i/$sku.html"
                } else {
                    val encodedQ = URLEncoder.encode(wareName, "UTF-8").replace("+", "%20")
                    "https://www.wellcome.com.hk/zh-hant/search?keyword=$encodedQ"
                }

                val comparison = SupermarketComparison(
                    supermarketName = "惠康 Wellcome",
                    supermarketCode = "WELLCOME",
                    currentPrice = currentPrice,
                    formattedCurrentPrice = String.format("HK$ %.2f", currentPrice),
                    offerDescription = offerDescription,
                    promoPricePerUnit = parsedPromoUnit,
                    hasDiscount = !offerDescription.isNullOrBlank() || isPriceReduced ||
                        (parsedPromoUnit != null && parsedPromoUnit < currentPrice),
                    officialWebUrl = productUrl
                )

                val rawWareImg = listOf("wareImg", "imgUrl", "wareImgUrl", "picUrl", "mainImg")
                    .firstNotNullOfOrNull { key -> ware.optString(key).trim().takeIf { it.isNotBlank() } }
                    .orEmpty()
                val imgUrl = normalizeImageUrl(rawWareImg, "https://www.wellcome.com.hk")
                val imageInfo = imgUrl?.takeIf { isLikelyProductImageUrl(it) }?.let {
                    ProductImageInfo(imageUrl = it, sourceName = "惠康", sourceCode = "WELLCOME")
                }

                val score = scoreTextMatch(normalizedQuery, tokens, "", wareName) + (20 - i).coerceAtLeast(0)
                results.add(
                    LiveStoreProduct(
                        storeCode = "WELLCOME",
                        skuCode = sku.ifBlank { wareName.hashCode().toString() },
                        productName = wareName,
                        brandName = "",
                        categoryName = "",
                        comparison = comparison,
                        imageInfo = imageInfo,
                        relevanceScore = score
                    )
                )
            }

            return results
    }

    @SuppressLint("SetJavaScriptEnabled")
    private suspend fun fetchWellcomeProductsViaWebView(
        rawQuery: String,
        normalizedQuery: String,
        tokens: List<String>
    ): List<LiveStoreProduct>? {
        if (Build.FINGERPRINT.equals("robolectric", ignoreCase = true)) {
            return null
        }
        val encoded = URLEncoder.encode(rawQuery, "UTF-8").replace("+", "%20")
        val searchUrl = "https://www.wellcome.com.hk/zh-hant/search?keyword=$encoded"

        return withTimeoutOrNull(10_000L) {
            withContext(Dispatchers.Main) {
                val deferred = CompletableDeferred<String?>()
                val webView = WebView(context.applicationContext)
                var pollJob: kotlinx.coroutines.Job? = null
                try {
                    webView.settings.apply {
                        javaScriptEnabled = true
                        domStorageEnabled = true
                        loadsImagesAutomatically = false
                        blockNetworkImage = true
                        userAgentString = BROWSER_USER_AGENT
                    }

                    val mainScope = this
                    var checkScheduled = false

                    val extractScript = """
                        (function(){
                          function isUsableImg(u) {
                            if (!u) return false;
                            var s = u.trim().toLowerCase();
                            if (!s || s.indexOf('data:') === 0 || s.indexOf('blob:') === 0 || s.indexOf('.svg') >= 0) return false;
                            if (/(?:^|[\/_\-.])(logo|icon|badge|flag|spinner|loading|placeholder|avatar)(?:$|[\/_\-.0-9])/.test(s)) return false;
                            return true;
                          }
                          function pickImg(card) {
                            var imgs = Array.from(card.querySelectorAll('img, source'));
                            for (var k = 0; k < imgs.length; k++) {
                              var im = imgs[k];
                              var candidates = [
                                im.currentSrc,
                                im.getAttribute('data-src'),
                                im.getAttribute('data-original'),
                                im.getAttribute('data-lazy'),
                                im.getAttribute('data-lazy-src'),
                                im.getAttribute('data-url'),
                                im.getAttribute('src')
                              ];
                              var ss = im.getAttribute('srcset') || im.getAttribute('data-srcset') || '';
                              if (ss) {
                                var firstSet = ss.split(',')[0].trim().split(/\s+/)[0];
                                if (firstSet) candidates.push(firstSet);
                              }
                              for (var c = 0; c < candidates.length; c++) {
                                if (isUsableImg(candidates[c])) return candidates[c].trim();
                              }
                            }
                            return '';
                          }
                          var anchors = Array.from(document.querySelectorAll('a[href*="/p/"]'));
                          var items = [];
                          var seen = new Set();
                          for (var i = 0; i < anchors.length && items.length < 20; i++) {
                            var a = anchors[i];
                            var href = a.getAttribute('href') || '';
                            if (!href || seen.has(href)) continue;
                            var card = a.closest('[class*="ware"], [class*="product"], [class*="item"], li, article') || a.parentElement || a;
                            var txt = (card.innerText || a.innerText || '').trim();
                            if (!txt) continue;
                            var priceMatches = txt.match(/(?:HK\s*)?\$\s*\d+(?:\.\d+)?/g);
                            if (!priceMatches || priceMatches.length === 0) continue;
                            seen.add(href);
                            var imgSrc = pickImg(card);
                            var titleEl = card.querySelector('[class*="name"], [class*="title"], h3, h4, p') || a;
                            var title = (titleEl.innerText || '').split('\n')[0].trim();
                            if (!title || title.startsWith('$') || title.startsWith('HK$')) {
                              var lines = txt.split('\n').map(function(l){return l.trim();}).filter(function(l){return l.length > 1 && !/^(?:HK\s*)?\$/.test(l);});
                              title = lines[0] || '';
                            }
                            if (!title) continue;
                            var nums = priceMatches.map(function(p){return parseFloat(p.replace(/[^0-9.]/g, ''));}).filter(function(n){return !isNaN(n) && n > 0;});
                            if (nums.length === 0) continue;
                            var cur = nums[0];
                            var orig = nums.length > 1 ? Math.max.apply(null, nums) : 0;
                            items.push({name: title, price: cur, origPrice: orig, url: href, img: imgSrc});
                          }
                          if (items.length > 0) return JSON.stringify({status:'ok', items:items});
                          var bodyTxt = document.body ? (document.body.innerText || '') : '';
                          if (bodyTxt.indexOf('找不到相關') >= 0 || bodyTxt.indexOf('沒有相關') >= 0 || bodyTxt.indexOf('No results') >= 0) {
                            return JSON.stringify({status:'empty', items:[]});
                          }
                          return JSON.stringify({status:'loading', items:[]});
                        })()
                    """.trimIndent()

                    fun pollDom(attempt: Int) {
                        if (deferred.isCompleted) return
                        webView.evaluateJavascript(extractScript) { rawResult ->
                            if (deferred.isCompleted) return@evaluateJavascript
                            val decoded = try {
                                if (rawResult == null || rawResult == "null") ""
                                else (JSONTokener(rawResult).nextValue() as? String).orEmpty()
                            } catch (_: Exception) {
                                ""
                            }

                            val parsedObj = runCatching { if (decoded.isNotBlank()) JSONObject(decoded) else null }.getOrNull()
                            val status = parsedObj?.optString("status").orEmpty()
                            if (status == "ok" || (status == "empty" && attempt >= 3)) {
                                deferred.complete(decoded)
                            } else if (attempt < 14) {
                                pollJob = mainScope.launch {
                                    delay(300L)
                                    pollDom(attempt + 1)
                                }
                            } else {
                                deferred.complete(null)
                            }
                        }
                    }

                    webView.webViewClient = object : WebViewClient() {
                        override fun onPageFinished(view: WebView?, url: String?) {
                            if (!checkScheduled && !deferred.isCompleted) {
                                checkScheduled = true
                                pollDom(0)
                            }
                        }
                    }

                    webView.loadUrl(searchUrl)
                    val jsonText = deferred.await() ?: return@withContext null
                    val obj = JSONObject(jsonText)
                    val arr = obj.optJSONArray("items") ?: return@withContext emptyList()
                    parseWellcomeDomArray(arr, normalizedQuery, tokens)
                } catch (e: Exception) {
                    Log.w(TAG, "Wellcome WebView fallback failed for '$rawQuery'", e)
                    null
                } finally {
                    pollJob?.cancel()
                    webView.stopLoading()
                    webView.destroy()
                }
            }
        }
    }

    private fun parseWellcomeDomArray(
        arr: JSONArray,
        normalizedQuery: String,
        tokens: List<String>
    ): List<LiveStoreProduct> {
        val results = mutableListOf<LiveStoreProduct>()
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            val wareName = obj.optString("name").trim()
            val curPrice = obj.optDouble("price", -1.0).takeIf { it > 0 } ?: continue
            val origPrice = obj.optDouble("origPrice", -1.0).takeIf { it > curPrice + 0.01 }
            val rawUrl = obj.optString("url").trim()
            val fullUrl = when {
                rawUrl.startsWith("http") -> rawUrl
                rawUrl.startsWith("/") -> "https://www.wellcome.com.hk$rawUrl"
                else -> "https://www.wellcome.com.hk/zh-hant/search?keyword=${URLEncoder.encode(wareName, "UTF-8").replace("+", "%20")}"
            }
            val skuMatch = Regex("/i/([^/.]+)").find(fullUrl)
            val sku = skuMatch?.groupValues?.getOrNull(1).orEmpty().ifBlank { wareName.hashCode().toString() }
            val imgUrl = normalizeImageUrl(obj.optString("img"), "https://www.wellcome.com.hk")
            val imageInfo = imgUrl?.takeIf { isLikelyProductImageUrl(it) }?.let {
                ProductImageInfo(imageUrl = it, sourceName = "惠康", sourceCode = "WELLCOME")
            }
            val offerDescription = if (origPrice != null) {
                "特價 (原價 HK$ ${String.format("%.2f", origPrice)})"
            } else null

            val comparison = SupermarketComparison(
                supermarketName = "惠康 Wellcome",
                supermarketCode = "WELLCOME",
                currentPrice = curPrice,
                formattedCurrentPrice = String.format("HK$ %.2f", curPrice),
                offerDescription = offerDescription,
                promoPricePerUnit = null,
                hasDiscount = origPrice != null,
                officialWebUrl = fullUrl
            )
            val score = scoreTextMatch(normalizedQuery, tokens, "", wareName) + (20 - i).coerceAtLeast(0)
            results.add(
                LiveStoreProduct(
                    storeCode = "WELLCOME",
                    skuCode = sku,
                    productName = wareName,
                    brandName = "",
                    categoryName = "",
                    comparison = comparison,
                    imageInfo = imageInfo,
                    relevanceScore = score
                )
            )
        }
        return results
    }

    private fun executeWellcomeSearch(query: String, params: WellcomeStoreParams): JSONObject? {
        val paramObj = JSONObject().apply {
            put("businessCode", 1)
            put("categoryType", 1)
            put("erpStoreId", params.storeId)
            put("venderId", params.venderId)
            put("keyword", query)
            put("pageNum", 1)
            put("pageSize", 20)
            put("filterProperties", JSONArray())
            put("sortKey", 0)
            put("sortRule", 0)
        }
        val commObj = JSONObject().apply {
            put("venderId", params.venderId)
            put("storeId", params.storeId)
            put("venderBrandId", params.venderBrandId)
            put("dmTenantId", params.dmTenantId)
            put("shipmentType", params.shipmentType)
        }
        val payload = JSONObject().apply {
            put("param", paramObj)
            put("comm", commObj)
        }.toString()

        val request = Request.Builder()
            .url(WELLCOME_SEARCH_URL)
            .post(payload.toRequestBody(JSON_MEDIA_TYPE))
            .header("User-Agent", BROWSER_USER_AGENT)
            .header("Accept", "application/json, text/plain, */*")
            .header("Accept-Language", "zh-HK,zh-Hant;q=0.9,en;q=0.8")
            .header("domain-flag", "wellcome")
            .header("Origin", "https://www.wellcome.com.hk")
            .header("Referer", "https://www.wellcome.com.hk/zh-hant/search")
            .build()

        fastSearchClient.newCall(request).execute().use { response ->
            if (!response.isSuccessful) return null
            val body = response.body?.string().orEmpty()
            if (body.isBlank()) return null
            return JSONObject(body)
        }
    }

    private fun refreshWellcomeStoreParams(): WellcomeStoreParams? {
        return try {
            val payload = JSONObject().apply {
                put("param", JSONObject())
                put("comm", JSONObject())
            }.toString()
            val request = Request.Builder()
                .url(WELLCOME_INIT_URL)
                .post(payload.toRequestBody(JSON_MEDIA_TYPE))
                .header("User-Agent", BROWSER_USER_AGENT)
                .header("Accept", "application/json, text/plain, */*")
                .header("domain-flag", "wellcome")
                .header("Origin", "https://www.wellcome.com.hk")
                .header("Referer", "https://www.wellcome.com.hk/")
                .build()

            fastSearchClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return null
                val body = response.body?.string().orEmpty()
                val json = JSONObject(body)
                if (json.optString("code") != "0000") return null
                val data = json.optJSONObject("data") ?: return null
                WellcomeStoreParams(
                    venderId = data.optInt("venderId", 5),
                    storeId = data.optInt("storeId", 43),
                    venderBrandId = data.optInt("venderBrandId", 6),
                    dmTenantId = data.optInt("dmTenantId", 15),
                    shipmentType = data.optInt("shipmentType", 1)
                )
            }
        } catch (e: Exception) {
            Log.w(TAG, "Failed to refresh Wellcome init params", e)
            null
        }
    }

    private suspend fun searchParknShopLiveSafe(
        rawQuery: String,
        normalizedQuery: String,
        tokens: List<String>
    ): Result<List<LiveStoreProduct>> {
        return try {
            var products: JSONArray? = null
            var httpCode = 0

            if (System.currentTimeMillis() >= pnsDirectApiBlockedUntilMs) {
                val encoded = URLEncoder.encode(rawQuery, "UTF-8")
                val url = "$PNS_SEARCH_API_BASE?query=$encoded&sort=mostRelevant&fields=FULL&pageSize=20&lang=zh_HK&curr=HKD"
                val request = Request.Builder()
                    .url(url)
                    .header("User-Agent", BROWSER_USER_AGENT)
                    .header("Accept", "application/json")
                    .header("Accept-Language", "zh-HK,zh-Hant;q=0.9,en;q=0.8")
                    .header("Origin", "https://www.pns.hk")
                    .header("Referer", "https://www.pns.hk/")
                    .build()

                runCatching {
                    pnsClient.newCall(request).execute().use { response ->
                        httpCode = response.code
                        if (response.code == 403 || response.code == 401) {
                            pnsDirectApiBlockedUntilMs = System.currentTimeMillis() + PNS_BLOCK_COOLDOWN_MS
                        } else if (response.isSuccessful) {
                            val body = response.body?.string().orEmpty()
                            if (body.isNotBlank()) {
                                products = JSONObject(body).optJSONArray("products")
                            }
                        }
                    }
                }

                if (products != null && products!!.length() > 0) {
                    return Result.success(parseParknShopProductsArray(products!!, normalizedQuery, tokens))
                }
            }

            // Fast SSR ng-state HTML fallback (avoids Akamai API 403 and returns full product JSON + images in <1s)
            val ssrProducts = fetchParknShopProductsViaSsrHtml(rawQuery, normalizedQuery, tokens)
            if (ssrProducts != null) {
                return Result.success(ssrProducts)
            }

            // Secondary fallback to WebView (#ng-state + rendered DOM cards)
            val webViewFallback = fetchParknShopProductsViaWebView(rawQuery, normalizedQuery, tokens)
            if (webViewFallback != null) {
                return Result.success(webViewFallback)
            }

            if (products != null && httpCode in 200..299) {
                return Result.success(emptyList())
            }
            Result.failure(IllegalStateException("PNS API HTTP $httpCode"))
        } catch (e: Exception) {
            Log.w(TAG, "PARKnSHOP live search failed for '$rawQuery'", e)
            Result.failure(e)
        }
    }

    private fun fetchParknShopProductsViaSsrHtml(
        rawQuery: String,
        normalizedQuery: String,
        tokens: List<String>
    ): List<LiveStoreProduct>? {
        return try {
            val encoded = URLEncoder.encode(rawQuery, "UTF-8").replace("+", "%20")
            val searchUrl = "https://www.pns.hk/zh-hk/search?text=$encoded"
            val request = Request.Builder()
                .url(searchUrl)
                .header("User-Agent", BROWSER_USER_AGENT)
                .header("Accept", "text/html,application/xhtml+xml,application/xml;q=0.9,*/*;q=0.8")
                .header("Accept-Language", "zh-HK,zh-Hant;q=0.9,en;q=0.8")
                .build()

            val html = pnsClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return null
                response.body?.string().orEmpty()
            }
            if (html.isBlank()) return null

            val ngStateMatch = NG_STATE_REGEX.find(html) ?: return null
            val ngJsonText = ngStateMatch.groupValues.getOrNull(1)?.trim().orEmpty()
            if (ngJsonText.isBlank()) return null

            val root = JSONObject(ngJsonText)
            val searchResults = root.optJSONObject("cx-state")
                ?.optJSONObject("product")
                ?.optJSONObject("search")
                ?.optJSONObject("results")
                ?: return null
            val prods = searchResults.optJSONArray("products") ?: return null
            if (prods.length() == 0) return emptyList()
            parseParknShopProductsArray(prods, normalizedQuery, tokens)
        } catch (e: Exception) {
            Log.w(TAG, "PARKnSHOP SSR HTML search failed for '$rawQuery'", e)
            null
        }
    }

    @SuppressLint("SetJavaScriptEnabled")
    private suspend fun fetchParknShopProductsViaWebView(
        rawQuery: String,
        normalizedQuery: String,
        tokens: List<String>
    ): List<LiveStoreProduct>? {
        if (Build.FINGERPRINT.equals("robolectric", ignoreCase = true)) {
            return null
        }
        val encoded = URLEncoder.encode(rawQuery, "UTF-8").replace("+", "%20")
        val searchUrl = "https://www.pns.hk/zh-hk/search?text=$encoded"

        return withTimeoutOrNull(10_000L) {
            withContext(Dispatchers.Main) {
                val deferred = CompletableDeferred<String?>()
                val webView = WebView(context.applicationContext)
                var pollJob: kotlinx.coroutines.Job? = null
                try {
                    webView.settings.apply {
                        javaScriptEnabled = true
                        domStorageEnabled = true
                        loadsImagesAutomatically = false
                        blockNetworkImage = true
                        userAgentString = BROWSER_USER_AGENT
                    }

                    val mainScope = this
                    var checkScheduled = false

                    val inspectScript = """
                        (function(){
                          var ngEl = document.getElementById('ng-state');
                          if (ngEl && ngEl.textContent) {
                            try {
                              var st = JSON.parse(ngEl.textContent);
                              var prods = st && st['cx-state'] && st['cx-state'].product && st['cx-state'].product.search && st['cx-state'].product.search.results && st['cx-state'].product.search.results.products;
                              if (Array.isArray(prods) && prods.length > 0) {
                                return JSON.stringify({mode:'ngstate', products:prods});
                              }
                            } catch (e) {}
                          }
                          function isUsableImg(u) {
                            if (!u) return false;
                            var s = u.trim().toLowerCase();
                            if (!s || s.indexOf('data:') === 0 || s.indexOf('blob:') === 0 || s.indexOf('.svg') >= 0) return false;
                            if (/(?:^|[\/_\-.])(logo|icon|badge|flag|spinner|loading|placeholder|avatar)(?:$|[\/_\-.0-9])/.test(s)) return false;
                            return true;
                          }
                          function collectImgs(node, out) {
                            if (!node) return;
                            if (node.querySelectorAll) {
                              var found = node.querySelectorAll('img, source');
                              for (var i = 0; i < found.length; i++) out.push(found[i]);
                              var all = node.querySelectorAll('*');
                              for (var j = 0; j < all.length; j++) {
                                if (all[j].shadowRoot) collectImgs(all[j].shadowRoot, out);
                              }
                            }
                            if (node.shadowRoot) collectImgs(node.shadowRoot, out);
                          }
                          function pickImg(el) {
                            var imgs = [];
                            collectImgs(el, imgs);
                            for (var k = 0; k < imgs.length; k++) {
                              var im = imgs[k];
                              var candidates = [
                                im.currentSrc,
                                im.getAttribute('data-src'),
                                im.getAttribute('data-original'),
                                im.getAttribute('data-lazy'),
                                im.getAttribute('data-lazy-src'),
                                im.getAttribute('data-url'),
                                im.getAttribute('src')
                              ];
                              var ss = im.getAttribute('srcset') || im.getAttribute('data-srcset') || '';
                              if (ss) {
                                var firstSet = ss.split(',')[0].trim().split(/\s+/)[0];
                                if (firstSet) candidates.push(firstSet);
                              }
                              for (var c = 0; c < candidates.length; c++) {
                                if (isUsableImg(candidates[c])) return candidates[c].trim();
                              }
                            }
                            return '';
                          }
                          var tiles = Array.from(document.querySelectorAll('e2-product-tile, cx-product-grid-item, [class*="product-tile"], [class*="productTile"], [class*="product-card"], a[href*="/p/"]'));
                          var domItems = [];
                          var seen = new Set();
                          for (var i = 0; i < tiles.length && domItems.length < 20; i++) {
                            var el = tiles[i];
                            var a = el.tagName === 'A' ? el : (el.querySelector('a[href*="/p/"], a[href*="BP_"]') || el.querySelector('a'));
                            var href = a ? (a.getAttribute('href') || '') : '';
                            var txt = (el.innerText || '').trim();
                            if (!txt) continue;
                            var priceMatches = txt.match(/(?:HK\s*)?\$\s*\d+(?:\.\d+)?/g);
                            if (!priceMatches || priceMatches.length === 0) continue;
                            var titleEl = el.querySelector('.productName, [class*="productName"], [class*="product-name"], [class*="title"], h3, h4') || a;
                            var title = titleEl ? (titleEl.innerText || '').split('\n')[0].trim() : '';
                            if (!title || /^(?:HK\s*)?\$/.test(title)) {
                              var lines = txt.split('\n').map(function(l){return l.trim();}).filter(function(l){return l.length > 1 && !/^(?:HK\s*)?\$/.test(l);});
                              title = lines[0] || '';
                            }
                            if (!title) continue;
                            var key = href || title;
                            if (seen.has(key)) continue;
                            seen.add(key);
                            var imgSrc = pickImg(el);
                            var nums = priceMatches.map(function(p){return parseFloat(p.replace(/[^0-9.]/g, ''));}).filter(function(n){return !isNaN(n) && n > 0;});
                            if (nums.length === 0) continue;
                            var cur = nums[0];
                            var orig = nums.length > 1 ? Math.max.apply(null, nums) : 0;
                            domItems.push({name:title, price:cur, origPrice:orig, url:href, img:imgSrc});
                          }
                          if (domItems.length > 0) return JSON.stringify({mode:'dom', items:domItems});
                          var bodyTxt = document.body ? (document.body.innerText || '') : '';
                          if (bodyTxt.indexOf('找不到相關') >= 0 || bodyTxt.indexOf('沒有找到') >= 0 || bodyTxt.indexOf('No products found') >= 0 || bodyTxt.indexOf('0 件產品') >= 0) {
                            return JSON.stringify({mode:'empty'});
                          }
                          return JSON.stringify({mode:'loading'});
                        })()
                    """.trimIndent()

                    fun pollState(attempt: Int) {
                        if (deferred.isCompleted) return
                        webView.evaluateJavascript(inspectScript) { rawResult ->
                            if (deferred.isCompleted) return@evaluateJavascript
                            val decoded = try {
                                if (rawResult == null || rawResult == "null") ""
                                else (JSONTokener(rawResult).nextValue() as? String).orEmpty()
                            } catch (_: Exception) {
                                ""
                            }

                            val obj = runCatching { if (decoded.isNotBlank()) JSONObject(decoded) else null }.getOrNull()
                            val mode = obj?.optString("mode").orEmpty()
                            if (mode == "ngstate" || mode == "dom" || (mode == "empty" && attempt >= 3)) {
                                deferred.complete(decoded)
                            } else if (attempt < 16) {
                                pollJob = mainScope.launch {
                                    delay(300L)
                                    pollState(attempt + 1)
                                }
                            } else {
                                deferred.complete(null)
                            }
                        }
                    }

                    webView.webViewClient = object : WebViewClient() {
                        override fun onPageFinished(view: WebView?, url: String?) {
                            if (!checkScheduled && !deferred.isCompleted) {
                                checkScheduled = true
                                pollState(0)
                            }
                        }
                    }

                    webView.loadUrl(searchUrl)
                    val payload = deferred.await() ?: return@withContext null
                    val obj = JSONObject(payload)
                    when (obj.optString("mode")) {
                        "ngstate" -> {
                            val prods = obj.optJSONArray("products") ?: return@withContext emptyList()
                            parseParknShopProductsArray(prods, normalizedQuery, tokens)
                        }
                        "dom" -> {
                            val items = obj.optJSONArray("items") ?: return@withContext emptyList()
                            parseParknShopDomArray(items, normalizedQuery, tokens)
                        }
                        "empty" -> emptyList()
                        else -> null
                    }
                } catch (e: Exception) {
                    Log.w(TAG, "PARKnSHOP WebView fallback failed for '$rawQuery'", e)
                    null
                } finally {
                    pollJob?.cancel()
                    webView.stopLoading()
                    webView.destroy()
                }
            }
        }
    }

    private fun parseParknShopDomArray(
        items: JSONArray,
        normalizedQuery: String,
        tokens: List<String>
    ): List<LiveStoreProduct> {
        val results = mutableListOf<LiveStoreProduct>()
        for (i in 0 until items.length()) {
            val obj = items.optJSONObject(i) ?: continue
            val name = obj.optString("name").trim()
            val curPrice = obj.optDouble("price", -1.0).takeIf { it > 0 } ?: continue
            val origPrice = obj.optDouble("origPrice", -1.0).takeIf { it > curPrice + 0.01 }
            val rawUrl = obj.optString("url").trim()
            val fullUrl = when {
                rawUrl.startsWith("http") -> rawUrl
                rawUrl.startsWith("/") -> "https://www.pns.hk$rawUrl"
                else -> "https://www.pns.hk/zh-hk/search?text=${URLEncoder.encode(name, "UTF-8").replace("+", "%20")}"
            }
            val codeMatch = Regex("(BP_\\d+|/p/([^/?]+))").find(fullUrl)
            val code = codeMatch?.groupValues?.getOrNull(1)?.removePrefix("/p/")
                ?.ifBlank { name.hashCode().toString() }
                ?: name.hashCode().toString()
            val imgUrl = normalizeImageUrl(obj.optString("img"), "https://www.pns.hk")
            val imageInfo = imgUrl?.takeIf { isLikelyProductImageUrl(it) }?.let {
                ProductImageInfo(imageUrl = it, sourceName = "百佳", sourceCode = "PARKNSHOP")
            }
            val offerDesc = if (origPrice != null) {
                "特價 (原價 HK$ ${String.format("%.2f", origPrice)})"
            } else null

            val comparison = SupermarketComparison(
                supermarketName = "百佳 PARKnSHOP",
                supermarketCode = "PARKNSHOP",
                currentPrice = curPrice,
                formattedCurrentPrice = String.format("HK$ %.2f", curPrice),
                offerDescription = offerDesc,
                promoPricePerUnit = null,
                hasDiscount = origPrice != null,
                officialWebUrl = fullUrl
            )
            val score = scoreTextMatch(normalizedQuery, tokens, "", name) + (20 - i).coerceAtLeast(0)
            results.add(
                LiveStoreProduct(
                    storeCode = "PARKNSHOP",
                    skuCode = code,
                    productName = name,
                    brandName = "",
                    categoryName = "",
                    comparison = comparison,
                    imageInfo = imageInfo,
                    relevanceScore = score
                )
            )
        }
        return results
    }

    internal fun parseParknShopProductsFromJson(rawJson: String, rawQuery: String): List<ProductPriceResult> {
        val normalizedQuery = normalizeText(rawQuery)
        val tokens = normalizedQuery.split(Regex("[\\s,，+]+")).filter { it.isNotBlank() }
        val root = JSONObject(rawJson)
        val products = root.optJSONArray("products")
            ?: root.optJSONObject("cx-state")
                ?.optJSONObject("product")
                ?.optJSONObject("search")
                ?.optJSONObject("results")
                ?.optJSONArray("products")
            ?: return emptyList()

        return parseParknShopProductsArray(products, normalizedQuery, tokens).map { live ->
            val code = "P_${live.skuCode}"
            val candidates = collectImageCandidates(live.imageInfo)
            val res = finalizeProductResult(
                itemCode = code,
                productName = live.productName,
                brandName = live.brandName,
                categoryName = live.categoryName,
                wellcome = null,
                parknshop = live.comparison,
                imageCandidates = candidates
            )
            cacheImageCandidatesForItem(code, res.brandName, res.productName, candidates)
            res
        }
    }

    private fun parseParknShopProductsArray(
        products: JSONArray,
        normalizedQuery: String,
        tokens: List<String>
    ): List<LiveStoreProduct> {
        val results = mutableListOf<LiveStoreProduct>()
        for (i in 0 until products.length()) {
            val product = products.optJSONObject(i) ?: continue
            val code = product.optString("code").trim()
            val rawName = product.optString("elabProductName")
                .ifBlank { product.optString("name") }
                .trim()
            if (rawName.isBlank()) continue

            val brandName = product.optJSONObject("masterBrand")?.optString("name")?.trim().orEmpty()
            val sizeUnit = product.optString("contentSizeUnit").trim()
            val displayName = if (
                sizeUnit.isNotBlank() &&
                !compactText(normalizeText(rawName)).contains(compactText(normalizeText(sizeUnit)))
            ) {
                "$rawName $sizeUnit"
            } else {
                rawName
            }

            val categories = product.optJSONArray("categoryNameLevels")
            val categoryName = if (categories != null && categories.length() > 0) {
                categories.optJSONObject(categories.length() - 1)?.optString("name")?.trim().orEmpty()
            } else {
                ""
            }

            val priceVal = product.optJSONObject("price")?.optDouble("value", -1.0)?.takeIf { it > 0 }
            val markDownVal = product.optJSONObject("elabMarkDownPrice")?.optDouble("value", -1.0)?.takeIf { it > 0 }
            val origVal = product.optJSONObject("elabPrice")?.optDouble("value", -1.0)?.takeIf { it > 0 }
                ?: product.optJSONObject("elabOldPrice")?.optDouble("value", -1.0)?.takeIf { it > 0 }

            val currentPrice = markDownVal ?: priceVal ?: origVal ?: continue
            if (currentPrice <= 0.0) continue

            val promoTags = mutableListOf<String>()
            val firstTag = product.optString("promotionFirstTag").trim()
            if (firstTag.isNotBlank()) promoTags.add(firstTag)

            val topPromoTag = product.optJSONObject("topPromotion")
                ?.optJSONObject("tag")
                ?.optString("label")
                ?.trim()
                .orEmpty()
            if (topPromoTag.isNotBlank() && !promoTags.contains(topPromoTag)) {
                promoTags.add(topPromoTag)
            }

            val tagArray = product.optJSONArray("promotionTags")
            if (tagArray != null) {
                for (j in 0 until tagArray.length()) {
                    val tName = tagArray.optJSONObject(j)?.optString("name")?.trim().orEmpty()
                    if (tName.isNotBlank() && !promoTags.contains(tName)) {
                        promoTags.add(tName)
                    }
                }
            }

            val isPriceReduced = origVal != null && currentPrice + 0.01 < origVal
            val rawOfferTag = promoTags.take(2).joinToString(" / ")
            val parsedPromoUnit = if (rawOfferTag.isNotBlank()) parsePromoUnit(rawOfferTag, currentPrice) else null

            val offerDescription = when {
                rawOfferTag.isNotBlank() && isPriceReduced ->
                    "$rawOfferTag (原價 HK$ ${String.format("%.2f", origVal)})"
                rawOfferTag.isNotBlank() -> rawOfferTag
                isPriceReduced -> "特價 (原價 HK$ ${String.format("%.2f", origVal)})"
                else -> null
            }

            val rawProductUrl = product.optString("url").trim()
            val productUrl = when {
                rawProductUrl.startsWith("http") -> rawProductUrl
                rawProductUrl.startsWith("/zh-hk") || rawProductUrl.startsWith("/en") ->
                    "https://www.pns.hk$rawProductUrl"
                rawProductUrl.isNotBlank() ->
                    "https://www.pns.hk/zh-hk${if (rawProductUrl.startsWith("/")) rawProductUrl else "/$rawProductUrl"}"
                else -> {
                    val qEnc = URLEncoder.encode(rawName, "UTF-8").replace("+", "%20")
                    "https://www.pns.hk/zh-hk/search?text=$qEnc"
                }
            }

            val comparison = SupermarketComparison(
                supermarketName = "百佳 PARKnSHOP",
                supermarketCode = "PARKNSHOP",
                currentPrice = currentPrice,
                formattedCurrentPrice = String.format("HK$ %.2f", currentPrice),
                offerDescription = offerDescription,
                promoPricePerUnit = parsedPromoUnit,
                hasDiscount = !offerDescription.isNullOrBlank() || isPriceReduced ||
                    (parsedPromoUnit != null && parsedPromoUnit < currentPrice),
                officialWebUrl = productUrl
            )

            val imgUrl = extractPnsProductImageUrl(product)
            val imageInfo = imgUrl?.takeIf { isLikelyProductImageUrl(it) }?.let {
                ProductImageInfo(imageUrl = it, sourceName = "百佳", sourceCode = "PARKNSHOP")
            }

            val score = scoreTextMatch(normalizedQuery, tokens, brandName, displayName) + (20 - i).coerceAtLeast(0)
            results.add(
                LiveStoreProduct(
                    storeCode = "PARKNSHOP",
                    skuCode = code.ifBlank { displayName.hashCode().toString() },
                    productName = displayName,
                    brandName = brandName,
                    categoryName = categoryName,
                    comparison = comparison,
                    imageInfo = imageInfo,
                    relevanceScore = score
                )
            )
        }
        return results
    }

    private fun extractPnsProductImageUrl(product: JSONObject): String? {
        val imagesArr = product.optJSONArray("images")
        if (imagesArr != null) {
            var bestUrl: String? = null
            var bestScore = -1
            for (j in 0 until imagesArr.length()) {
                val img = imagesArr.optJSONObject(j) ?: continue
                val rawUrl = img.optString("url").trim()
                if (rawUrl.isBlank()) continue
                val format = img.optString("format").lowercase()
                val imageType = img.optString("imageType").lowercase()
                var score = 0
                if (imageType == "primary") score += 10
                when (format) {
                    "product" -> score += 5
                    "zoom" -> score += 4
                    "thumbnail" -> score += 3
                }
                if (score > bestScore) {
                    bestScore = score
                    bestUrl = rawUrl
                }
            }
            if (!bestUrl.isNullOrBlank()) {
                return normalizeImageUrl(bestUrl, "https://www.pns.hk")
            }
        }

        val imagesObj = product.optJSONObject("images")
        if (imagesObj != null) {
            val orderedGroups = buildList {
                imagesObj.optJSONObject("PRIMARY")?.let { add(it) }
                val keys = imagesObj.keys()
                while (keys.hasNext()) {
                    val k = keys.next()
                    if (!k.equals("PRIMARY", ignoreCase = true)) {
                        imagesObj.optJSONObject(k)?.let { add(it) }
                    }
                }
            }
            for (group in orderedGroups) {
                for (key in listOf("product", "zoom", "thumbnail")) {
                    val url = group.optJSONObject(key)?.optString("url")?.trim().orEmpty()
                    if (url.isNotBlank()) {
                        return normalizeImageUrl(url, "https://www.pns.hk")
                    }
                }
                val gKeys = group.keys()
                while (gKeys.hasNext()) {
                    val gk = gKeys.next()
                    val url = group.optJSONObject(gk)?.optString("url")?.trim().orEmpty()
                    if (url.isNotBlank()) {
                        return normalizeImageUrl(url, "https://www.pns.hk")
                    }
                }
            }
        }
        return null
    }

    private fun mergeAllSources(
        opwScored: List<ScoredResult>,
        wellcomeLive: List<LiveStoreProduct>,
        pnsLive: List<LiveStoreProduct>,
        normalizedQuery: String,
        tokens: List<String>
    ): List<ProductPriceResult> {
        val consumedWellcome = BooleanArray(wellcomeLive.size)
        val consumedPns = BooleanArray(pnsLive.size)
        val combined = mutableListOf<ScoredResult>()
        val allLiveWithImages = (wellcomeLive + pnsLive).filter { it.imageInfo != null }

        // 1. Keep OPW items and enrich missing store quotes / images from live results where confident
        for (scored in opwScored) {
            var item = scored.result
            var wellcomeComp = item.wellcome
            var pnsComp = item.parknshop
            var bestScore = scored.score
            val imageCandidates = mutableListOf<ProductImageInfo>()

            val wIdx = findBestMatchingLiveIndex(item.brandName, item.productName, wellcomeLive, consumedWellcome)
            if (wIdx >= 0) {
                consumedWellcome[wIdx] = true
                val wLive = wellcomeLive[wIdx]
                if (wellcomeComp == null) {
                    wellcomeComp = wLive.comparison
                } else {
                    wellcomeComp = wellcomeComp.copy(officialWebUrl = wLive.comparison.officialWebUrl)
                }
                wLive.imageInfo?.let { imageCandidates.add(it) }
                bestScore += 10
            }

            val pIdx = findBestMatchingLiveIndex(item.brandName, item.productName, pnsLive, consumedPns)
            if (pIdx >= 0) {
                consumedPns[pIdx] = true
                val pLive = pnsLive[pIdx]
                if (pnsComp == null) {
                    pnsComp = pLive.comparison
                } else {
                    pnsComp = pnsComp.copy(officialWebUrl = pLive.comparison.officialWebUrl)
                }
                pLive.imageInfo?.let { imageCandidates.add(it) }
                bestScore += 10
            }

            // If OPW item didn't strictly merge prices with a live item, still borrow a confident image match from already-fetched live results
            if (imageCandidates.isEmpty() && allLiveWithImages.isNotEmpty()) {
                val borrowedImages = findImageMatchesFromLivePool(
                    brandA = item.brandName,
                    nameA = item.productName,
                    preferParknShop = pnsComp != null && wellcomeComp == null,
                    candidates = allLiveWithImages
                )
                imageCandidates.addAll(borrowedImages)
            }

            val uniqueCandidates = collectImageCandidates(*imageCandidates.toTypedArray())
            cacheImageCandidatesForItem(item.itemCode, item.brandName, item.productName, uniqueCandidates)

            item = finalizeProductResult(
                itemCode = item.itemCode,
                productName = item.productName,
                brandName = item.brandName,
                categoryName = item.categoryName,
                wellcome = wellcomeComp,
                parknshop = pnsComp,
                imageCandidates = uniqueCandidates
            )
            combined.add(ScoredResult(item, bestScore))
        }

        // 2. Pair remaining Wellcome Live items with matching PARKnSHOP Live items
        for (wIdx in wellcomeLive.indices) {
            if (consumedWellcome[wIdx]) continue
            val w = wellcomeLive[wIdx]
            val pIdx = findBestMatchingLiveIndex(w.brandName, w.productName, pnsLive, consumedPns)
            if (pIdx >= 0) {
                consumedWellcome[wIdx] = true
                consumedPns[pIdx] = true
                val p = pnsLive[pIdx]
                val mergedCode = "WP_${w.skuCode}_${p.skuCode}"
                val candidates = collectImageCandidates(w.imageInfo, p.imageInfo)
                val mergedProduct = finalizeProductResult(
                    itemCode = mergedCode,
                    productName = w.productName,
                    brandName = p.brandName,
                    categoryName = p.categoryName,
                    wellcome = w.comparison,
                    parknshop = p.comparison,
                    imageCandidates = candidates
                )
                cacheImageCandidatesForItem(mergedCode, mergedProduct.brandName, mergedProduct.productName, candidates)
                val score = maxOf(w.relevanceScore, p.relevanceScore) + 30
                combined.add(ScoredResult(mergedProduct, score))
            }
        }

        // 3. Collect remaining single-store items and interleave Wellcome & PARKnSHOP so both stores are visible
        val wRemaining = wellcomeLive.indices
            .filter { !consumedWellcome[it] }
            .map { wIdx ->
                val w = wellcomeLive[wIdx]
                val code = "W_${w.skuCode}"
                val candidates = collectImageCandidates(w.imageInfo)
                val res = finalizeProductResult(
                    itemCode = code,
                    productName = w.productName,
                    brandName = w.brandName,
                    categoryName = w.categoryName,
                    wellcome = w.comparison,
                    parknshop = null,
                    imageCandidates = candidates
                )
                cacheImageCandidatesForItem(code, res.brandName, res.productName, candidates)
                ScoredResult(res, w.relevanceScore)
            }
            .sortedByDescending { it.score }

        val pRemaining = pnsLive.indices
            .filter { !consumedPns[it] }
            .map { pIdx ->
                val p = pnsLive[pIdx]
                val code = "P_${p.skuCode}"
                val candidates = collectImageCandidates(p.imageInfo)
                val res = finalizeProductResult(
                    itemCode = code,
                    productName = p.productName,
                    brandName = p.brandName,
                    categoryName = p.categoryName,
                    wellcome = null,
                    parknshop = p.comparison,
                    imageCandidates = candidates
                )
                cacheImageCandidatesForItem(code, res.brandName, res.productName, candidates)
                ScoredResult(res, p.relevanceScore)
            }
            .sortedByDescending { it.score }

        val interleaved = mutableListOf<ScoredResult>()
        val maxRem = maxOf(wRemaining.size, pRemaining.size)
        for (i in 0 until maxRem) {
            if (i < wRemaining.size) interleaved.add(wRemaining[i])
            if (i < pRemaining.size) interleaved.add(pRemaining[i])
        }

        val sortedCombined = combined.sortedByDescending { it.score }
        val finalResults = (sortedCombined + interleaved)
            .distinctBy { it.result.itemCode.ifBlank { "${it.result.brandName}_${it.result.productName}" } }
            .take(30)
            .map { it.result }

        return finalResults
    }

    private fun collectImageCandidates(vararg infos: ProductImageInfo?): List<ProductImageInfo> {
        return infos.filterNotNull()
            .filter { it.imageUrl.isNotBlank() }
            .distinctBy { it.imageUrl }
    }

    private fun findImageMatchesFromLivePool(
        brandA: String,
        nameA: String,
        preferParknShop: Boolean,
        candidates: List<LiveStoreProduct>
    ): List<ProductImageInfo> {
        val normA = normalizeText("$brandA $nameA")
        val compactA = compactForSimilarity(normA)
        val numsA = extractSizeNumbers(normA)
        val isCaseA = normA.contains("原箱") || normA.contains("箱")
        val isZeroSugarA = normA.contains("0糖") || normA.contains("無糖")

        val scored = candidates.mapNotNull { cand ->
            val info = cand.imageInfo ?: return@mapNotNull null
            val normB = normalizeText("${cand.brandName} ${cand.productName}")
            val isCaseB = normB.contains("原箱") || normB.contains("箱")
            if (isCaseA != isCaseB) return@mapNotNull null
            val isZeroSugarB = normB.contains("0糖") || normB.contains("無糖")
            if (isZeroSugarA != isZeroSugarB) return@mapNotNull null

            val numsB = extractSizeNumbers(normB)
            val numBonus = if (numsA.isNotEmpty() && numsB.isNotEmpty()) {
                if (numsA.intersect(numsB).isNotEmpty()) 0.12 else -0.15
            } else {
                0.0
            }
            val brandBonus = if (brandA.isNotBlank() && normB.contains(normalizeText(brandA))) 0.12 else 0.0
            val sim = bigramSimilarity(compactA, compactForSimilarity(normB)) + numBonus + brandBonus
            val storePref = if ((preferParknShop && cand.storeCode == "PARKNSHOP") || (!preferParknShop && cand.storeCode == "WELLCOME")) 0.02 else 0.0
            if (sim >= 0.50) Triple(info, sim + storePref, cand) else null
        }.sortedByDescending { it.second }

        return scored.take(2).map { it.first }.distinctBy { it.imageUrl }
    }

    private fun findBestMatchingLiveIndex(
        brandA: String,
        nameA: String,
        candidates: List<LiveStoreProduct>,
        consumed: BooleanArray
    ): Int {
        val normA = normalizeText("$brandA $nameA")
        val numsA = extractSizeNumbers(normA)
        val isCaseA = normA.contains("原箱") || normA.contains("箱")
        val isZeroSugarA = normA.contains("0糖") || normA.contains("無糖")
        val isLowSugarA = normA.contains("低糖")

        var bestIdx = -1
        var bestScore = 0.0

        for (i in candidates.indices) {
            if (consumed[i]) continue
            val cand = candidates[i]
            val normB = normalizeText("${cand.brandName} ${cand.productName}")

            // Do not falsely pair case/box vs single pack, or zero-sugar vs regular
            val isCaseB = normB.contains("原箱") || normB.contains("箱")
            if (isCaseA != isCaseB) continue
            val isZeroSugarB = normB.contains("0糖") || normB.contains("無糖")
            if (isZeroSugarA != isZeroSugarB) continue
            val isLowSugarB = normB.contains("低糖")
            if (isLowSugarA != isLowSugarB) continue

            // If both specify numeric sizes/pack counts, require strong numeric overlap
            val numsB = extractSizeNumbers(normB)
            if (numsA.isNotEmpty() && numsB.isNotEmpty()) {
                val commonNums = numsA.intersect(numsB)
                if (commonNums.isEmpty()) continue
                if (numsA.size >= 2 && numsB.size >= 2 && commonNums.size < minOf(numsA.size, numsB.size)) {
                    continue
                }
            }

            val sim = bigramSimilarity(
                compactForSimilarity(normA),
                compactForSimilarity(normB)
            )
            if (sim >= 0.58 && sim > bestScore) {
                bestScore = sim
                bestIdx = i
            }
        }
        return bestIdx
    }

    private fun extractSizeNumbers(normalizedText: String): Set<String> {
        val matches = Regex("\\d+(?:\\.\\d+)?").findAll(normalizedText)
        return matches.map { it.value }.toSet()
    }

    private fun compactForSimilarity(normalizedText: String): String {
        return normalizedText
            .replace(Regex("[（(][^）)]*[）)]"), "")
            .replace(Regex("[\\s\\p{P}+*/]+"), "")
    }

    private fun bigramSimilarity(a: String, b: String): Double {
        if (a.isBlank() || b.isBlank()) return 0.0
        if (a == b) return 1.0
        if (a.length < 2 || b.length < 2) {
            return if (a.contains(b) || b.contains(a)) 0.8 else 0.0
        }
        val bigramsA = (0 until a.length - 1).map { a.substring(it, it + 2) }.toSet()
        val bigramsB = (0 until b.length - 1).map { b.substring(it, it + 2) }.toSet()
        val intersection = bigramsA.intersect(bigramsB).size.toDouble()
        val union = (bigramsA.size + bigramsB.size).toDouble()
        return if (union == 0.0) 0.0 else (2.0 * intersection) / union
    }

    private fun scoreTextMatch(
        normalizedQuery: String,
        tokens: List<String>,
        brand: String,
        name: String
    ): Int {
        val combined = normalizeText("$brand $name")
        val compactCombined = compactText(combined)
        val compactQ = compactText(normalizedQuery)
        var score = 0
        if (compactCombined.contains(compactQ)) score += 60
        if (combined.contains(normalizedQuery)) score += 20
        for (tok in tokens) {
            if (combined.contains(tok) || compactCombined.contains(compactText(tok))) {
                score += 15
            }
        }
        if (compactCombined.startsWith(compactQ)) score += 10
        return score
    }

    private fun finalizeProductResult(
        itemCode: String,
        productName: String,
        brandName: String,
        categoryName: String,
        wellcome: SupermarketComparison?,
        parknshop: SupermarketComparison?,
        imageCandidates: List<ProductImageInfo> = emptyList()
    ): ProductPriceResult {
        val wEffective = wellcome?.promoPricePerUnit ?: wellcome?.currentPrice
        val pEffective = parknshop?.promoPricePerUnit ?: parknshop?.currentPrice
        val lowestPrice = listOfNotNull(wEffective, pEffective).minOrNull()
        val bestSupermarket = when {
            wEffective != null && pEffective != null -> {
                if (wEffective < pEffective) "惠康更抵"
                else if (pEffective < wEffective) "百佳更抵"
                else "兩間同價"
            }
            wEffective != null -> "惠康有售"
            pEffective != null -> "百佳有售"
            else -> null
        }

        return ProductPriceResult(
            itemCode = itemCode,
            productName = productName,
            brandName = brandName,
            categoryName = categoryName,
            wellcome = wellcome,
            parknshop = parknshop,
            lowestPrice = lowestPrice,
            bestSupermarket = bestSupermarket,
            imageInfo = imageCandidates.firstOrNull(),
            fallbackImages = if (imageCandidates.size > 1) imageCandidates.drop(1) else emptyList()
        )
    }

    private fun normalizeHkVariants(input: String): String {
        return input
            .replace('佰', '百')
            .replace('蕃', '番')
            .replace('菓', '果')
            .replace('臺', '台')
            .replace('麪', '麵')
            .replace('麺', '麵')
            .replace('衛', '衞')
            .replace('邨', '村')
            .replace('裏', '裡')
    }

    private fun normalizeText(input: String): String {
        return normalizeHkVariants(Normalizer.normalize(input, Normalizer.Form.NFKC))
            .lowercase()
            .replace(Regex("\\s+"), " ")
            .trim()
    }

    private fun compactText(normalized: String): String {
        return normalized.replace(Regex("[\\s\\p{P}]+"), "")
    }

    private fun buildComparison(
        supermarketName: String,
        code: String,
        rawPrice: String?,
        offerText: String?,
        productName: String
    ): SupermarketComparison? {
        val currentPrice = rawPrice?.toDoubleOrNull()
        if (currentPrice == null && offerText.isNullOrBlank()) return null

        val formatted = if (currentPrice != null) {
            String.format("HK$ %.2f", currentPrice)
        } else {
            "暫無單價"
        }

        var promoUnit: Double? = null
        if (!offerText.isNullOrBlank()) {
            promoUnit = parsePromoUnit(offerText, currentPrice)
        }

        val hasDiscount = !offerText.isNullOrBlank() || (promoUnit != null && currentPrice != null && promoUnit < currentPrice)

        val encodedName = URLEncoder.encode(productName, "UTF-8").replace("+", "%20")
        val webUrl = if (code.equals("WELLCOME", ignoreCase = true)) {
            "https://www.wellcome.com.hk/zh-hant/search?keyword=$encodedName"
        } else {
            "https://www.pns.hk/zh-hk/search?text=$encodedName"
        }

        return SupermarketComparison(
            supermarketName = supermarketName,
            supermarketCode = code,
            currentPrice = currentPrice,
            formattedCurrentPrice = formatted,
            offerDescription = offerText,
            promoPricePerUnit = promoUnit,
            hasDiscount = hasDiscount,
            officialWebUrl = webUrl
        )
    }

    private fun parsePromoUnit(offerText: String, currentPrice: Double?): Double? {
        try {
            val normalizedOffer = Normalizer.normalize(offerText, Normalizer.Form.NFKC)
            // Pattern 1: "買2件$14.00" or "2件$29" or "2 for $14.00"
            val patternCombo = Pattern.compile("買?(\\d+)件[\\$" + "只需]*([\\d\\.]+)")
            val matcher1 = patternCombo.matcher(normalizedOffer)
            if (matcher1.find()) {
                val qty = matcher1.group(1)?.toIntOrNull() ?: 1
                val total = matcher1.group(2)?.toDoubleOrNull()
                if (qty > 0 && total != null && total > 0) {
                    return total / qty
                }
            }

            // Pattern 2: "買2件慳$4.00"
            val patternSave = Pattern.compile("買?(\\d+)件慳[\\$" + "]*([\\d\\.]+)")
            val matcher2 = patternSave.matcher(normalizedOffer)
            if (matcher2.find() && currentPrice != null) {
                val qty = matcher2.group(1)?.toIntOrNull() ?: 1
                val save = matcher2.group(2)?.toDoubleOrNull() ?: 0.0
                if (qty > 0) {
                    val avg = ((currentPrice * qty) - save) / qty
                    return avg.coerceAtLeast(0.0)
                }
            }
        } catch (e: Exception) {
            Log.w(TAG, "Failed to parse promo unit from: $offerText", e)
        }
        return null
    }

    private fun buildIndexedOpwList(rawList: List<PriceWatchRawItem>): List<IndexedOpwItem> {
        return rawList.map { item ->
            val nameZhHant = normalizeText(item.name?.zhHant.orEmpty())
            val nameZhHans = normalizeText(item.name?.zhHans.orEmpty())
            val nameEn = normalizeText(item.name?.en.orEmpty())
            val brandZhHant = normalizeText(item.brand?.zhHant.orEmpty())
            val brandZhHans = normalizeText(item.brand?.zhHans.orEmpty())
            val brandEn = normalizeText(item.brand?.en.orEmpty())
            val catZh = normalizeText(item.cat3Name?.zhHant.orEmpty())

            val zhJoined = compactText("$brandZhHant$nameZhHant")
            val hansJoined = compactText("$brandZhHans$nameZhHans")
            val enJoined = "$brandEn $nameEn"
            val fullText = "$brandZhHant $brandEn $nameZhHant $nameEn $brandZhHans $nameZhHans $catZh"
            val fullCompact = compactText(fullText)

            val productName = item.name?.getBestText()?.takeIf { it.isNotBlank() } ?: "未知商品"
            val brandName = item.brand?.getBestText().orEmpty()
            val categoryName = item.cat3Name?.getBestText()?.takeIf { it.isNotBlank() }
                ?: item.cat2Name?.getBestText().orEmpty()
            val searchLabel = if (brandName.isNotBlank() && !productName.contains(brandName, ignoreCase = true)) {
                "$brandName $productName"
            } else {
                productName
            }

            IndexedOpwItem(
                raw = item,
                nameZhHant = nameZhHant,
                nameZhHans = nameZhHans,
                nameEn = nameEn,
                brandZhHant = brandZhHant,
                brandZhHans = brandZhHans,
                brandEn = brandEn,
                catZh = catZh,
                zhJoined = zhJoined,
                hansJoined = hansJoined,
                enJoined = enJoined,
                fullText = fullText,
                fullCompact = fullCompact,
                productName = productName,
                brandName = brandName,
                categoryName = categoryName,
                searchLabel = searchLabel
            )
        }
    }

    /**
     * Get data from shared memory cache, local disk cache, or fetch fresh from DATA.GOV.HK
     */
    private suspend fun getOrFetchPriceData(): List<IndexedOpwItem> {
        opwMemoryCache?.let { return it }

        return opwLoadMutex.withLock {
            opwMemoryCache?.let { return@withLock it }

            val cacheFile = File(context.cacheDir, CACHE_FILE_NAME)
            val now = System.currentTimeMillis()
            if (cacheFile.exists() && (now - cacheFile.lastModified()) < CACHE_EXPIRY_MS) {
                try {
                    val json = cacheFile.readText(Charsets.UTF_8)
                    val list = adapter.fromJson(json)
                    if (!list.isNullOrEmpty()) {
                        val indexed = buildIndexedOpwList(list)
                        opwMemoryCache = indexed
                        Log.d(TAG, "Loaded & indexed ${indexed.size} items from local disk cache")
                        return@withLock indexed
                    }
                } catch (e: Exception) {
                    Log.w(TAG, "Failed to read disk cache", e)
                }
            }

            try {
                val request = Request.Builder()
                    .url(OPW_URL)
                    .header("User-Agent", "ShoppingListHK/1.0 (Android)")
                    .build()

                val bodyString = client.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) {
                        throw IllegalStateException("API 回應錯誤碼: ${response.code}")
                    }
                    response.body?.string().orEmpty()
                }

                val parsedList = adapter.fromJson(bodyString).orEmpty()
                if (parsedList.isNotEmpty()) {
                    cacheFile.writeText(bodyString, Charsets.UTF_8)
                    val indexed = buildIndexedOpwList(parsedList)
                    opwMemoryCache = indexed
                    Log.d(TAG, "Successfully fetched and indexed ${indexed.size} items from Consumer Council")
                    indexed
                } else {
                    emptyList()
                }
            } catch (e: Exception) {
                Log.e(TAG, "OPW network fetch failed", e)
                if (cacheFile.exists()) {
                    try {
                        val fallbackJson = cacheFile.readText(Charsets.UTF_8)
                        val list = adapter.fromJson(fallbackJson).orEmpty()
                        buildIndexedOpwList(list).also { if (it.isNotEmpty()) opwMemoryCache = it }
                    } catch (ignored: Exception) {
                        emptyList()
                    }
                } else {
                    emptyList()
                }
            }
        }
    }

    private val noFollowClient by lazy {
        client.newBuilder()
            .followRedirects(false)
            .build()
    }

    private fun cacheImageCandidatesForItem(
        itemCode: String,
        brandName: String,
        productName: String,
        candidates: List<ProductImageInfo>
    ) {
        if (candidates.isEmpty()) return
        val cacheKey = itemCode.ifBlank { "${brandName}_${productName}" }
        val existing = imageCandidatesCache[cacheKey].orEmpty()
        val merged = (candidates + existing).distinctBy { it.imageUrl }
        imageCandidatesCache[cacheKey] = merged
        merged.firstOrNull()?.let { imageCache[cacheKey] = it }
    }

    /**
     * Extract a real product image URL from Wellcome (惠康) or PARKnSHOP (百佳).
     * Live search results pre-populate ProductPriceResult.imageInfo & imageCache;
     * OPW-only results resolve OPW photo links and fall back across all simplified
     * search queries on both Wellcome API and PARKnSHOP SSR/OCC endpoints.
     */
    suspend fun fetchProductImage(item: ProductPriceResult): ProductImageInfo? {
        return fetchProductImageExcluding(item, emptySet())
    }

    suspend fun fetchProductImageExcluding(
        item: ProductPriceResult,
        excludedUrls: Set<String>
    ): ProductImageInfo? = withContext(Dispatchers.IO) {
        val cacheKey = item.itemCode.ifBlank { "${item.brandName}_${item.productName}" }

        // 1. Check pre-hydrated item fields first
        val inlineCandidates = collectImageCandidates(item.imageInfo, *item.fallbackImages.toTypedArray())
        inlineCandidates.firstOrNull { it.imageUrl !in excludedUrls }?.let { return@withContext it }

        // 2. Check cached candidate lists
        val cachedList = imageCandidatesCache[cacheKey].orEmpty()
        cachedList.firstOrNull { it.imageUrl !in excludedUrls }?.let { return@withContext it }

        if (excludedUrls.isEmpty()) {
            imageCache[cacheKey]?.let { return@withContext it }
        }

        val flightKey = if (excludedUrls.isEmpty()) cacheKey else "$cacheKey#${excludedUrls.size}"
        inFlightImageFetches[flightKey]?.let { existingDeferred ->
            return@withContext existingDeferred.await()
        }

        val deferred = CompletableDeferred<ProductImageInfo?>()
        val prev = inFlightImageFetches.putIfAbsent(flightKey, deferred)
        if (prev != null) {
            return@withContext prev.await()
        }

        try {
            val resolved = imageFetchSemaphore.withPermit {
                val foundList = mutableListOf<ProductImageInfo>()

                if (item.itemCode.isNotBlank() && item.itemCode.startsWith("P0")) {
                    foundList.addAll(fetchImagesFromOpwProductPage(item, excludedUrls))
                }

                if (foundList.none { it.imageUrl !in excludedUrls }) {
                    val queries = buildSearchQueries(item.brandName, item.productName)
                    if (queries.isNotEmpty()) {
                        val preferPns = item.parknshop != null && item.wellcome == null
                        val primaryResult = if (preferPns) {
                            fetchImageFromParknShop(queries, item.brandName, item.productName, excludedUrls)
                                ?: fetchImageFromWellcome(queries, item.brandName, item.productName, excludedUrls)
                        } else {
                            fetchImageFromWellcome(queries, item.brandName, item.productName, excludedUrls)
                                ?: fetchImageFromParknShop(queries, item.brandName, item.productName, excludedUrls)
                        }
                        if (primaryResult != null) {
                            foundList.add(primaryResult)
                        }
                    }
                }

                val cleanCandidates = collectImageCandidates(*foundList.toTypedArray())
                if (cleanCandidates.isNotEmpty()) {
                    cacheImageCandidatesForItem(item.itemCode, item.brandName, item.productName, cleanCandidates)
                }
                cleanCandidates.firstOrNull { it.imageUrl !in excludedUrls }
            }
            deferred.complete(resolved)
            resolved
        } catch (e: Exception) {
            deferred.complete(null)
            null
        } finally {
            inFlightImageFetches.remove(flightKey, deferred)
        }
    }

    private fun fetchImagesFromOpwProductPage(
        item: ProductPriceResult,
        excludedUrls: Set<String> = emptySet()
    ): List<ProductImageInfo> {
        return try {
            val productUrl = "https://online-price-watch.consumer.org.hk/opw/product/${URLEncoder.encode(item.itemCode, "UTF-8")}"
            val req = Request.Builder()
                .url(productUrl)
                .header("User-Agent", BROWSER_USER_AGENT)
                .header("Accept", "text/html,application/xhtml+xml,application/xml;q=0.9,*/*;q=0.8")
                .header("Accept-Language", "zh-HK,zh-Hant;q=0.9,en;q=0.8")
                .build()

            val html = client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return emptyList()
                resp.body?.string().orEmpty()
            }
            if (html.isBlank()) return emptyList()

            val photoRegex = Regex("""/opw/photoRedirect/([^/"'\s]+)/([^/"'\s]+)/(\d+)""")
            val linksByStore = linkedMapOf<String, MutableList<String>>()
            for (match in photoRegex.findAll(html)) {
                val storeCode = match.groupValues[2].uppercase()
                val path = match.value
                linksByStore.getOrPut(storeCode) { mutableListOf() }.add(path)
            }
            if (linksByStore.isEmpty()) return emptyList()

            val storePriority = if (item.parknshop != null && item.wellcome == null) {
                listOf("PARKNSHOP", "WELLCOME", "JASONS", "AEON", "WATSONS", "MANNINGS", "DCHFOOD")
            } else {
                listOf("WELLCOME", "JASONS", "PARKNSHOP", "AEON", "WATSONS", "MANNINGS", "DCHFOOD")
            }

            val collected = mutableListOf<ProductImageInfo>()
            val orderedStores = (storePriority + linksByStore.keys).distinct()
            for (store in orderedStores) {
                val paths = linksByStore[store].orEmpty().distinct().take(4)
                for (path in paths) {
                    val resolvedUrl = resolveRedirectUrl("https://online-price-watch.consumer.org.hk$path")
                    if (resolvedUrl != null &&
                        resolvedUrl !in excludedUrls &&
                        isLikelyProductImageUrl(resolvedUrl) &&
                        isImageUrlReachable(resolvedUrl)
                    ) {
                        val (sourceName, sourceCode) = when (store) {
                            "WELLCOME", "JASONS" -> "惠康" to "WELLCOME"
                            "PARKNSHOP" -> "百佳" to "PARKNSHOP"
                            else -> "超巿" to store
                        }
                        collected.add(
                            ProductImageInfo(
                                imageUrl = resolvedUrl,
                                sourceName = sourceName,
                                sourceCode = sourceCode
                            )
                        )
                        if (collected.size >= 2) {
                            return collected
                        }
                        break // Move to next store so we have diverse fallbacks
                    }
                }
            }
            collected
        } catch (e: Exception) {
            Log.w(TAG, "OPW product image fetch failed for ${item.itemCode}", e)
            emptyList()
        }
    }

    private fun resolveRedirectUrl(redirectEndpoint: String): String? {
        return try {
            val req = Request.Builder()
                .url(redirectEndpoint)
                .header("User-Agent", BROWSER_USER_AGENT)
                .header("Accept", ACCEPT_IMAGE_HEADER)
                .build()
            noFollowClient.newCall(req).execute().use { resp ->
                val location = resp.header("Location")?.trim()
                if (!location.isNullOrBlank()) {
                    if (location.startsWith("//")) "https:$location"
                    else if (location.startsWith("http://")) location.replaceFirst("http://", "https://")
                    else location
                } else if (resp.isSuccessful) {
                    val ct = resp.header("Content-Type").orEmpty()
                    if (ct.startsWith("image/") || ct.contains("octet-stream")) redirectEndpoint else null
                } else {
                    null
                }
            }
        } catch (e: Exception) {
            Log.w(TAG, "Failed resolving redirect $redirectEndpoint", e)
            null
        }
    }

    private fun refererForImageUrl(imageUrl: String): String? {
        val lower = imageUrl.lowercase()
        return when {
            lower.contains("pns.hk") -> "https://www.pns.hk/"
            lower.contains("wellcome.com.hk") || lower.contains("rtacdn") -> "https://www.wellcome.com.hk/"
            lower.contains("consumer.org.hk") -> "https://online-price-watch.consumer.org.hk/"
            else -> null
        }
    }

    private fun isImageUrlReachable(imageUrl: String): Boolean {
        val referer = refererForImageUrl(imageUrl)
        fun executeProbe(useRange: Boolean): Int? {
            return try {
                val builder = Request.Builder()
                    .url(imageUrl)
                    .header("User-Agent", BROWSER_USER_AGENT)
                    .header("Accept", ACCEPT_IMAGE_HEADER)
                if (referer != null) {
                    builder.header("Referer", referer)
                }
                if (useRange) {
                    builder.header("Range", "bytes=0-63")
                }
                client.newCall(builder.build()).execute().use { resp ->
                    val ct = resp.header("Content-Type").orEmpty().lowercase()
                    if (ct.contains("text/html")) return -1
                    resp.code
                }
            } catch (e: Exception) {
                Log.w(TAG, "Image reachability check failed for $imageUrl", e)
                null
            }
        }

        val rangeCode = executeProbe(useRange = true) ?: return false
        if (rangeCode in 200..299 || rangeCode == 416) return true
        if (rangeCode == 405 || rangeCode == 501) {
            val getCode = executeProbe(useRange = false) ?: return false
            return getCode in 200..299
        }
        return false
    }

    private fun buildSearchQueries(brand: String, productName: String): List<String> {
        val cleanBrand = brand.trim()
        val cleanName = productName.trim()
        val combined = if (cleanBrand.isNotBlank() && !cleanName.contains(cleanBrand, ignoreCase = true)) {
            "$cleanBrand $cleanName"
        } else {
            cleanName
        }

        val simplified = combined
            .replace(Regex("[（(\\[【][^）)\\]】]*[）)\\]】]"), " ")
            .replace(Regex("\\d+(?:\\.\\d+)?\\s*(?:毫升|公升|升|克|公斤|千克|kg|g|ml|lt|l|pcs|個裝|包裝|罐裝|支裝|盒裝|裝|入|包|罐|盒|片|x\\s*\\d+)", RegexOption.IGNORE_CASE), " ")
            .replace(Regex("\\bx\\s*\\d+\\b", RegexOption.IGNORE_CASE), " ")
            .replace(Regex("[-–—]+"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()

        val brandPlusFirstWord = if (cleanBrand.isNotBlank()) {
            val coreName = simplified.removePrefix(cleanBrand).trim()
                .split(Regex("\\s+"))
                .firstOrNull { it.length >= 2 }
                .orEmpty()
            if (coreName.isNotBlank()) "$cleanBrand $coreName" else ""
        } else {
            ""
        }

        return listOf(combined, cleanName, simplified, brandPlusFirstWord)
            .filter { it.isNotBlank() }
            .distinct()
    }

    private fun fetchImageFromWellcome(
        queries: List<String>,
        brandName: String,
        productName: String,
        excludedUrls: Set<String> = emptySet()
    ): ProductImageInfo? {
        val normTarget = compactForSimilarity(normalizeText("$brandName $productName"))
        for (query in queries.take(3)) {
            try {
                val json = executeWellcomeSearch(query, wellcomeParams) ?: continue
                val wareList = json.optJSONObject("data")?.optJSONArray("wareList") ?: continue
                if (wareList.length() == 0) continue

                val candidates = mutableListOf<Pair<String, Double>>()
                for (i in 0 until minOf(5, wareList.length())) {
                    val ware = wareList.optJSONObject(i) ?: continue
                    val rawWareImg = listOf("wareImg", "imgUrl", "wareImgUrl", "picUrl", "mainImg")
                        .firstNotNullOfOrNull { key -> ware.optString(key).trim().takeIf { it.isNotBlank() } }
                        .orEmpty()
                    val imgUrl = normalizeImageUrl(rawWareImg, "https://www.wellcome.com.hk")
                    if (imgUrl != null && imgUrl !in excludedUrls && isLikelyProductImageUrl(imgUrl)) {
                        val wareName = ware.optString("wareName").trim()
                        val sim = bigramSimilarity(normTarget, compactForSimilarity(normalizeText(wareName)))
                        candidates.add(imgUrl to (sim - i * 0.02))
                    }
                }
                for ((imgUrl, _) in candidates.sortedByDescending { it.second }) {
                    if (isImageUrlReachable(imgUrl)) {
                        return ProductImageInfo(
                            imageUrl = imgUrl,
                            sourceName = "惠康",
                            sourceCode = "WELLCOME"
                        )
                    }
                }
            } catch (e: Exception) {
                Log.w(TAG, "Wellcome API image fetch failed for '$query'", e)
            }
        }
        return null
    }

    private fun fetchImageFromParknShop(
        queries: List<String>,
        brandName: String,
        productName: String,
        excludedUrls: Set<String> = emptySet()
    ): ProductImageInfo? {
        val normTarget = compactForSimilarity(normalizeText("$brandName $productName"))
        for (query in queries.take(3)) {
            val products = fetchParknShopProductsArrayForImage(query) ?: continue
            val candidates = mutableListOf<Pair<String, Double>>()
            for (i in 0 until minOf(5, products.length())) {
                val product = products.optJSONObject(i) ?: continue
                val imgUrl = extractPnsProductImageUrl(product)
                if (imgUrl != null && imgUrl !in excludedUrls && isLikelyProductImageUrl(imgUrl)) {
                    val candBrand = product.optJSONObject("masterBrand")?.optString("name")?.trim().orEmpty()
                    val candName = product.optString("elabProductName")
                        .ifBlank { product.optString("name") }
                        .trim()
                    val sim = bigramSimilarity(normTarget, compactForSimilarity(normalizeText("$candBrand $candName")))
                    candidates.add(imgUrl to (sim - i * 0.02))
                }
            }
            for ((imgUrl, _) in candidates.sortedByDescending { it.second }) {
                if (isImageUrlReachable(imgUrl)) {
                    return ProductImageInfo(
                        imageUrl = imgUrl,
                        sourceName = "百佳",
                        sourceCode = "PARKNSHOP"
                    )
                }
            }
        }
        return null
    }

    private fun fetchParknShopProductsArrayForImage(query: String): JSONArray? {
        // 1. Try OCC API
        runCatching {
            val encoded = URLEncoder.encode(query, "UTF-8")
            val url = "$PNS_SEARCH_API_BASE?query=$encoded&sort=mostRelevant&fields=FULL&pageSize=5&lang=zh_HK&curr=HKD"
            val request = Request.Builder()
                .url(url)
                .header("User-Agent", BROWSER_USER_AGENT)
                .header("Accept", "application/json")
                .header("Origin", "https://www.pns.hk")
                .header("Referer", "https://www.pns.hk/")
                .build()
            pnsClient.newCall(request).execute().use { response ->
                if (response.isSuccessful) {
                    val body = response.body?.string().orEmpty()
                    if (body.isNotBlank()) {
                        val arr = JSONObject(body).optJSONArray("products")
                        if (arr != null && arr.length() > 0) return arr
                    }
                }
            }
        }

        // 2. Fallback to www.pns.hk SSR ng-state HTML
        return runCatching {
            val encoded = URLEncoder.encode(query, "UTF-8").replace("+", "%20")
            val searchUrl = "https://www.pns.hk/zh-hk/search?text=$encoded"
            val request = Request.Builder()
                .url(searchUrl)
                .header("User-Agent", BROWSER_USER_AGENT)
                .header("Accept", "text/html,application/xhtml+xml,application/xml;q=0.9,*/*;q=0.8")
                .header("Accept-Language", "zh-HK,zh-Hant;q=0.9,en;q=0.8")
                .build()
            pnsClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return@runCatching null
                val html = response.body?.string().orEmpty()
                val ngJsonText = NG_STATE_REGEX.find(html)?.groupValues?.getOrNull(1)?.trim().orEmpty()
                if (ngJsonText.isBlank()) return@runCatching null
                JSONObject(ngJsonText)
                    .optJSONObject("cx-state")
                    ?.optJSONObject("product")
                    ?.optJSONObject("search")
                    ?.optJSONObject("results")
                    ?.optJSONArray("products")
                    ?.takeIf { it.length() > 0 }
            }
        }.getOrNull()
    }

    internal fun normalizeImageUrl(rawUrl: String, defaultBase: String): String? {
        val trimmed = rawUrl.trim()
        if (trimmed.isBlank()) return null
        val lower = trimmed.lowercase()
        if (lower.startsWith("data:") || lower.startsWith("blob:") || lower.startsWith("javascript:")) {
            return null
        }
        return when {
            lower.startsWith("http://") -> "https://" + trimmed.substring(7)
            lower.startsWith("https://") -> trimmed
            trimmed.startsWith("//") -> "https:$trimmed"
            trimmed.startsWith("/") -> "$defaultBase$trimmed"
            else -> "$defaultBase/$trimmed"
        }
    }

    internal fun isLikelyProductImageUrl(url: String): Boolean {
        val lower = url.lowercase()
        if (!lower.startsWith("https://") && !lower.startsWith("http://")) return false
        val pathOnly = lower.substringBefore('?').substringBefore('#')
        if (pathOnly.endsWith(".svg")) return false
        return !EXCLUDED_IMAGE_TOKEN_REGEX.containsMatchIn(pathOnly)
    }
}
