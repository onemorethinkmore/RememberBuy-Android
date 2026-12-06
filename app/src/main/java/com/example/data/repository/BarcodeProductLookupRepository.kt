package com.example.data.repository

import android.content.Context
import android.util.Log
import com.example.data.model.ProductPriceResult
import com.example.util.CategoryCatalog
import com.google.mlkit.vision.barcode.common.Barcode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.util.Locale
import java.util.concurrent.TimeUnit

enum class BarcodeLookupSource {
    SUPERMARKET_DIRECT,
    OPEN_FOOD_FACTS,
    OPEN_PRODUCTS_FACTS,
    OPEN_BEAUTY_FACTS,
    QR_TEXT,
    NOT_FOUND
}

data class BarcodeProductMatch(
    val rawCode: String,
    val normalizedCode: String,
    val formatLabel: String,
    val isRetailBarcode: Boolean,
    val productName: String,
    val brand: String = "",
    val quantitySpec: String = "",
    val suggestedCategory: String = CategoryCatalog.CATEGORY_OTHER,
    val suggestedUnit: String = "個",
    val searchKeyword: String = "",
    val fallbackKeywords: List<String> = emptyList(),
    val imageUrl: String? = null,
    val fallbackImageUrls: List<String> = emptyList(),
    val lowestSupermarketPrice: Double? = null,
    val supermarketResults: List<ProductPriceResult> = emptyList(),
    val source: BarcodeLookupSource = BarcodeLookupSource.NOT_FOUND
) {
    val hasProductMatch: Boolean
        get() = source != BarcodeLookupSource.NOT_FOUND && productName.isNotBlank()
}

private data class OpenFactsProduct(
    val productName: String,
    val brand: String,
    val quantitySpec: String,
    val categoriesTags: List<String>,
    val categoriesText: String,
    val imageUrl: String?,
    val source: BarcodeLookupSource
)

class BarcodeProductLookupRepository(
    context: Context,
    private val supermarketRepo: SupermarketPriceRepository = SupermarketPriceRepository(context)
) {

    companion object {
        private const val TAG = "BarcodeLookupRepo"
        private const val OFF_FIELDS =
            "product_name,product_name_zh,product_name_zh_hk,product_name_zh_tw,product_name_hant,product_name_en,generic_name,generic_name_zh,brands,quantity,categories,categories_tags,image_front_small_url,image_front_url,image_url"

        private val ENDPOINTS = listOf(
            BarcodeLookupSource.OPEN_FOOD_FACTS to "https://world.openfoodfacts.org/api/v2/product/%s.json?fields=$OFF_FIELDS",
            BarcodeLookupSource.OPEN_PRODUCTS_FACTS to "https://world.openproductsfacts.org/api/v2/product/%s.json?fields=$OFF_FIELDS",
            BarcodeLookupSource.OPEN_BEAUTY_FACTS to "https://world.openbeautyfacts.org/api/v2/product/%s.json?fields=$OFF_FIELDS"
        )

        private val NUMERIC_BARCODE_REGEX = Regex("^\\d{8,14}$")

        fun normalizeBarcode(raw: String): String {
            return raw.trim()
                .replace(Regex("[\\r\\n]+"), " ")
                .trim()
        }

        fun isNumericRetailBarcode(code: String): Boolean {
            return NUMERIC_BARCODE_REGEX.matches(code.trim())
        }

        fun expandBarcodeCandidates(code: String): List<String> {
            val clean = code.trim().filter { it.isDigit() }
            if (clean.isEmpty()) return emptyList()
            val candidates = mutableListOf(clean)
            if (clean.length == 12) {
                candidates.add("0$clean")
            } else if (clean.length == 13 && clean.startsWith("0")) {
                candidates.add(clean.substring(1))
            }
            return candidates.distinct()
        }

        fun formatLabelForMlKit(format: Int): String {
            return when (format) {
                Barcode.FORMAT_EAN_13 -> "EAN-13"
                Barcode.FORMAT_EAN_8 -> "EAN-8"
                Barcode.FORMAT_UPC_A -> "UPC-A"
                Barcode.FORMAT_UPC_E -> "UPC-E"
                Barcode.FORMAT_CODE_128 -> "Code 128"
                Barcode.FORMAT_CODE_39 -> "Code 39"
                Barcode.FORMAT_CODE_93 -> "Code 93"
                Barcode.FORMAT_ITF -> "ITF"
                Barcode.FORMAT_CODABAR -> "Codabar"
                Barcode.FORMAT_QR_CODE -> "QR Code"
                Barcode.FORMAT_DATA_MATRIX -> "Data Matrix"
                else -> "條碼"
            }
        }

        fun inferCategoryFromHints(
            productText: String,
            categoryTags: List<String> = emptyList()
        ): String {
            val combined = (listOf(productText) + categoryTags)
                .joinToString(" ")
                .lowercase(Locale.US)

            return when {
                containsAny(
                    combined,
                    "beverage", "beverages", "drink", "drinks", "tea", "coffee", "juice",
                    "soda", "cola", "water", "milk", "soy milk", "dairy", "beer", "wine",
                    "檸檬茶", "紅茶", "綠茶", "烏龍茶", "奶茶", "咖啡", "果汁", "汽水",
                    "可樂", "礦泉水", "蒸餾水", "牛奶", "鮮奶", "豆奶", "維他奶", "飲品", "飲料", "啤酒"
                ) -> CategoryCatalog.CATEGORY_DRINKS

                containsAny(
                    combined,
                    "frozen", "ice-cream", "ice cream", "dumpling", "dim sum",
                    "冷凍", "急凍", "雪糕", "冰淇淋", "水餃", "餃子", "湯圓", "點心", "魚蛋"
                ) -> CategoryCatalog.CATEGORY_FROZEN

                containsAny(
                    combined,
                    "seafood", "fish", "salmon", "shrimp", "prawn", "crab", "tuna", "sardine",
                    "海鮮", "三文魚", "吞拿魚", "沙甸魚", "蝦", "蟹", "貝", "魚柳"
                ) -> CategoryCatalog.CATEGORY_SEAFOOD

                containsAny(
                    combined,
                    "meat", "poultry", "pork", "beef", "chicken", "ham", "bacon", "sausage",
                    "肉", "豬", "牛", "雞", "腸仔", "火腿", "煙肉", "午餐肉"
                ) -> CategoryCatalog.CATEGORY_MEAT

                containsAny(
                    combined,
                    "fruit", "fruits", "apple", "banana", "orange", "grape", "berry", "mango",
                    "生果", "水果", "蘋果", "香蕉", "橙", "提子", "士多啤梨", "藍莓", "芒果"
                ) -> CategoryCatalog.CATEGORY_FRUITS

                containsAny(
                    combined,
                    "vegetable", "vegetables", "salad", "lettuce", "tomato", "mushroom",
                    "蔬菜", "菜", "番茄", "生菜", "菇", "薯仔", "洋蔥"
                ) -> CategoryCatalog.CATEGORY_VEGETABLES

                containsAny(
                    combined,
                    "sauce", "sauces", "condiment", "condiments", "spice", "spices", "seasoning",
                    "vinegar", "soy sauce", "oil", "olive oil", "salt", "sugar", "ketchup", "mayonnaise",
                    "生抽", "老抽", "頭抽", "豉油", "醬油", "蠔油", "魚露", "醋", "麻油", "食油",
                    "花生油", "橄欖油", "鹽", "糖", "雞粉", "調味", "辣椒醬", "沙律醬", "番茄醬",
                    "咖喱", "豆瓣醬", "xo醬", "胡椒"
                ) -> CategoryCatalog.CATEGORY_CONDIMENTS

                containsAny(
                    combined,
                    "snack", "snacks", "chips", "crisps", "biscuit", "biscuits", "cookie", "cookies",
                    "chocolate", "candy", "sweet", "wafer", "cracker", "popcorn", "nut", "nuts",
                    "零食", "薯片", "餅乾", "曲奇", "朱古力", "巧克力", "糖果", "威化", "蝦條", "紫菜", "果仁"
                ) -> CategoryCatalog.CATEGORY_SNACKS

                containsAny(
                    combined,
                    "noodle", "noodles", "pasta", "rice", "cereal", "oat", "flour", "canned", "soup",
                    "米", "白米", "麵", "即食麵", "公仔麵", "出前一丁", "意粉", "通心粉", "燕麥", "麥片", "罐頭", "乾貨"
                ) -> CategoryCatalog.CATEGORY_PANTRY

                containsAny(
                    combined,
                    "household", "cleaning", "cleaner", "detergent", "soap", "shampoo", "toothpaste",
                    "toothbrush", "tissue", "paper", "toilet", "napkin", "sponge", "bleach", "beauty",
                    "personal care", "紙巾", "面紙", "廁紙", "卷紙", "牙膏", "牙刷", "洗頭水", "沐浴露",
                    "洗衣液", "洗衣珠", "洗潔精", "潔廁", "漂白水", "肥皂", "濕紙巾", "護膚", "日用品"
                ) -> CategoryCatalog.CATEGORY_HOUSEHOLD

                else -> CategoryCatalog.CATEGORY_OTHER
            }
        }

        fun inferUnitFromSpec(quantitySpec: String, productName: String): String {
            val text = "$quantitySpec $productName".lowercase(Locale.US)
            return when {
                Regex("\\bx\\s*\\d+").containsMatchIn(text) ||
                    text.contains("pack") ||
                    text.contains("包裝") -> "排"
                text.contains("can") || text.contains("罐") -> "罐"
                text.contains("box") || text.contains("盒") -> "盒"
                text.contains("bottle") || text.contains("瓶") || text.contains("支") ||
                    Regex("\\d+(?:\\.\\d+)?\\s*(?:ml|l|毫升|公升)").containsMatchIn(text) -> "瓶"
                text.contains("bag") || text.contains("pouch") || text.contains("袋") || text.contains("包") -> "包"
                text.contains("條") -> "條"
                else -> "個"
            }
        }

        internal fun containsCjk(text: String): Boolean {
            return text.any { ch ->
                Character.UnicodeScript.of(ch.code) == Character.UnicodeScript.HAN
            }
        }

        fun buildSearchKeywordAndFallbacks(brand: String, productName: String): Pair<String, List<String>> {
            val cleanBrand = brand.split(",").firstOrNull()?.trim().orEmpty()
            val cleanName = productName.trim()
            if (cleanName.isBlank()) {
                return cleanBrand to emptyList()
            }

            fun stripQuantities(text: String): String {
                return text
                    .replace(Regex("[（(\\[【][^）)\\]】]*[）)\\]】]"), " ")
                    .replace(
                        Regex(
                            "\\d+(?:\\.\\d+)?\\s*(?:ml|l|g|kg|oz|pcs|pc|pack|packs|毫升|公升|升|克|公斤|千克|包裝|個裝|罐裝|支裝|盒裝|入|x\\s*\\d+)",
                            RegexOption.IGNORE_CASE
                        ),
                        " "
                    )
                    .replace(Regex("\\bx\\s*\\d+\\b", RegexOption.IGNORE_CASE), " ")
                    .replace(Regex("\\s+"), " ")
                    .trim()
            }

            val combined = if (cleanBrand.isNotBlank() && !cleanName.contains(cleanBrand, ignoreCase = true)) {
                "$cleanBrand $cleanName"
            } else {
                cleanName
            }

            val corePrimary = stripQuantities(combined).ifBlank { cleanName }
            val strippedName = stripQuantities(cleanName)
            val words = corePrimary.split(Regex("[\\s,，/]+")).filter { it.length >= 2 }

            val fallbacks = buildList {
                if (strippedName.isNotBlank() && !strippedName.equals(corePrimary, ignoreCase = true)) {
                    add(strippedName)
                }
                if (words.size >= 2 && containsCjk(corePrimary)) {
                    val compactCjk = words.joinToString("")
                    if (!compactCjk.equals(corePrimary, ignoreCase = true)) {
                        add(compactCjk)
                    }
                    val tailWords = words.drop(1).joinToString(" ")
                    if (tailWords.length >= 2 && !tailWords.equals(corePrimary, ignoreCase = true)) {
                        add(tailWords)
                    }
                }
                if (cleanBrand.isNotBlank() && !cleanBrand.equals(corePrimary, ignoreCase = true)) {
                    val secondWord = words.firstOrNull { !it.equals(cleanBrand, ignoreCase = true) }
                    if (!secondWord.isNullOrBlank()) {
                        add("$cleanBrand $secondWord")
                    }
                    add(cleanBrand)
                }
                if (words.size >= 2) {
                    val lastTwo = words.takeLast(2).joinToString(" ")
                    if (!lastTwo.equals(corePrimary, ignoreCase = true)) {
                        add(lastTwo)
                    }
                    val lastWord = words.last()
                    if (lastWord.length >= 2 && containsCjk(lastWord) && !lastWord.equals(corePrimary, ignoreCase = true)) {
                        add(lastWord)
                    }
                    val firstWord = words.first()
                    if (firstWord.length >= 2 && containsCjk(firstWord) && !firstWord.equals(corePrimary, ignoreCase = true)) {
                        add(firstWord)
                    }
                }
            }.distinct()
                .filterNot { it.equals(corePrimary, ignoreCase = true) }
                .take(6)

            return corePrimary to fallbacks
        }

        private fun containsAny(haystack: String, vararg needles: String): Boolean {
            return needles.any { haystack.contains(it) }
        }

        internal fun mergeBarcodeAndKeywordResults(
            barcodeHits: List<ProductPriceResult>,
            keywordHits: List<ProductPriceResult>
        ): List<ProductPriceResult> {
            if (barcodeHits.isEmpty()) return keywordHits
            if (keywordHits.isEmpty()) return barcodeHits

            fun normalizedNameKey(brand: String, name: String): String {
                return "$brand $name"
                    .lowercase(Locale.US)
                    .replace(Regex("[\\s\\p{Punct}]+"), "")
            }

            val merged = mutableListOf<ProductPriceResult>()
            val seenCodes = HashSet<String>()
            val seenPnsUrls = HashSet<String>()
            val seenNames = HashSet<String>()

            for (hit in barcodeHits) {
                merged.add(hit)
                hit.itemCode.trim().takeIf { it.isNotBlank() }?.let { seenCodes.add(it) }
                hit.parknshop?.officialWebUrl?.trim()?.takeIf { it.isNotBlank() }?.let { seenPnsUrls.add(it) }
                normalizedNameKey(hit.brandName, hit.productName).takeIf { it.isNotBlank() }?.let { seenNames.add(it) }
            }

            // Surface Wellcome-matched keyword hits immediately after exact barcode hits
            val orderedKeywordHits = keywordHits.filter { it.wellcome != null } +
                keywordHits.filter { it.wellcome == null }

            for (hit in orderedKeywordHits) {
                val code = hit.itemCode.trim()
                if (code.isNotBlank() && code in seenCodes) continue

                val pnsUrl = hit.parknshop?.officialWebUrl?.trim().orEmpty()
                val nameKey = normalizedNameKey(hit.brandName, hit.productName)
                if (hit.wellcome == null) {
                    if (pnsUrl.isNotBlank() && pnsUrl in seenPnsUrls) continue
                    if (nameKey.isNotBlank() && nameKey in seenNames) continue
                }

                merged.add(hit)
                if (code.isNotBlank()) seenCodes.add(code)
                if (pnsUrl.isNotBlank()) seenPnsUrls.add(pnsUrl)
                if (nameKey.isNotBlank()) seenNames.add(nameKey)
            }

            return merged
        }
    }

    private val client = OkHttpClient.Builder()
        .connectTimeout(8, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    suspend fun lookupBarcode(
        rawCode: String,
        formatLabel: String = "條碼"
    ): BarcodeProductMatch = withContext(Dispatchers.IO) {
        val normalized = normalizeBarcode(rawCode)
        if (normalized.isBlank()) {
            return@withContext BarcodeProductMatch(
                rawCode = rawCode,
                normalizedCode = "",
                formatLabel = formatLabel,
                isRetailBarcode = false,
                productName = "",
                source = BarcodeLookupSource.NOT_FOUND
            )
        }

        val isRetail = isNumericRetailBarcode(normalized)
        if (!isRetail) {
            return@withContext handleNonNumericCode(rawCode, normalized, formatLabel)
        }

        val candidates = expandBarcodeCandidates(normalized)
        val (openFacts, directSupermarket) = coroutineScope {
            val offDeferred = async { queryOpenFactsCatalogs(candidates) }
            val storeDeferred = async {
                runCatching { supermarketRepo.searchPrices(normalized).getOrNull().orEmpty() }
                    .getOrDefault(emptyList())
            }
            offDeferred.await() to storeDeferred.await()
        }

        if (openFacts != null) {
            val openFactsDisplayName = buildDisplayName(
                brand = openFacts.brand,
                name = openFacts.productName,
                quantitySpec = openFacts.quantitySpec
            )
            val (offPrimary, offFallbacks) = buildSearchKeywordAndFallbacks(
                brand = openFacts.brand,
                productName = openFacts.productName
            )

            val storeTop = directSupermarket.firstOrNull()
            val storeDisplayName = storeTop?.let {
                buildDisplayName(it.brandName, it.productName, "")
            }.orEmpty()
            val (storePrimary, storeFallbacks) = if (storeTop != null) {
                buildSearchKeywordAndFallbacks(storeTop.brandName, storeTop.productName)
            } else {
                "" to emptyList()
            }

            val preferStoreChinese = storeDisplayName.isNotBlank() &&
                !containsCjk(openFactsDisplayName) &&
                containsCjk(storeDisplayName)

            val displayName = if (preferStoreChinese) storeDisplayName else openFactsDisplayName
            val resolvedBrand = if (preferStoreChinese && storeTop?.brandName?.isNotBlank() == true) {
                storeTop.brandName
            } else {
                openFacts.brand.ifBlank { storeTop?.brandName.orEmpty() }
            }

            val searchKeyword = if (preferStoreChinese) {
                storePrimary.ifBlank { offPrimary }
            } else {
                offPrimary.ifBlank { storePrimary }
            }
            val fallbackKeywords = buildList {
                if (preferStoreChinese) {
                    addAll(storeFallbacks)
                    if (offPrimary.isNotBlank()) add(offPrimary)
                    addAll(offFallbacks)
                } else {
                    addAll(offFallbacks)
                    if (storePrimary.isNotBlank()) add(storePrimary)
                    addAll(storeFallbacks)
                }
            }.distinct()
                .filterNot { it.equals(searchKeyword, ignoreCase = true) }
                .take(6)

            val category = inferCategoryFromHints(
                productText = "$displayName $openFactsDisplayName ${storeTop?.categoryName.orEmpty()} ${openFacts.categoriesText}",
                categoryTags = openFacts.categoriesTags
            )
            val unit = inferUnitFromSpec(openFacts.quantitySpec, displayName)

            val needsKeywordLookup = directSupermarket.isEmpty() ||
                directSupermarket.none { it.wellcome != null } ||
                directSupermarket.none { it.parknshop != null }
            val priceResults = if (needsKeywordLookup && searchKeyword.isNotBlank()) {
                val keywordResults = runCatching {
                    supermarketRepo.searchPricesWithFallbacks(searchKeyword, fallbackKeywords)
                        .getOrNull()
                        ?.results
                        .orEmpty()
                }.getOrDefault(emptyList())
                mergeBarcodeAndKeywordResults(directSupermarket, keywordResults)
            } else {
                directSupermarket
            }

            val candidateImages = collectCandidateImageUrls(
                openFactsUrl = openFacts.imageUrl,
                priceResults = priceResults,
                resolvedBrand = resolvedBrand,
                searchKeyword = searchKeyword
            )
            val bestPrice = priceResults.mapNotNull { it.lowestPrice }.minOrNull()

            return@withContext BarcodeProductMatch(
                rawCode = rawCode,
                normalizedCode = normalized,
                formatLabel = formatLabel,
                isRetailBarcode = true,
                productName = displayName,
                brand = resolvedBrand,
                quantitySpec = openFacts.quantitySpec,
                suggestedCategory = category,
                suggestedUnit = unit,
                searchKeyword = searchKeyword,
                fallbackKeywords = fallbackKeywords,
                imageUrl = candidateImages.firstOrNull(),
                fallbackImageUrls = candidateImages.drop(1),
                lowestSupermarketPrice = bestPrice,
                supermarketResults = priceResults.take(10),
                source = openFacts.source
            )
        }

        if (directSupermarket.isNotEmpty()) {
            val top = directSupermarket.first()
            val displayName = buildDisplayName(top.brandName, top.productName, "")
            val (rawKeyword, fallbackKeywords) = buildSearchKeywordAndFallbacks(top.brandName, top.productName)
            val searchKeyword = rawKeyword.ifBlank { displayName }

            val needsMissingStoreLookup = directSupermarket.none { it.wellcome != null } ||
                directSupermarket.none { it.parknshop != null }
            val priceResults = if (needsMissingStoreLookup && searchKeyword.isNotBlank()) {
                val keywordResults = runCatching {
                    supermarketRepo.searchPricesWithFallbacks(searchKeyword, fallbackKeywords)
                        .getOrNull()
                        ?.results
                        .orEmpty()
                }.getOrDefault(emptyList())
                mergeBarcodeAndKeywordResults(directSupermarket, keywordResults)
            } else {
                directSupermarket
            }

            val category = inferCategoryFromHints("$displayName ${top.categoryName}")
            val unit = inferUnitFromSpec("", top.productName)
            val candidateImages = collectCandidateImageUrls(
                openFactsUrl = null,
                priceResults = priceResults,
                resolvedBrand = top.brandName,
                searchKeyword = searchKeyword
            )
            val bestPrice = priceResults.mapNotNull { it.lowestPrice }.minOrNull()

            return@withContext BarcodeProductMatch(
                rawCode = rawCode,
                normalizedCode = normalized,
                formatLabel = formatLabel,
                isRetailBarcode = true,
                productName = displayName,
                brand = top.brandName,
                suggestedCategory = category,
                suggestedUnit = unit,
                searchKeyword = searchKeyword,
                fallbackKeywords = fallbackKeywords,
                imageUrl = candidateImages.firstOrNull(),
                fallbackImageUrls = candidateImages.drop(1),
                lowestSupermarketPrice = bestPrice,
                supermarketResults = priceResults.take(10),
                source = BarcodeLookupSource.SUPERMARKET_DIRECT
            )
        }

        BarcodeProductMatch(
            rawCode = rawCode,
            normalizedCode = normalized,
            formatLabel = formatLabel,
            isRetailBarcode = true,
            productName = "",
            source = BarcodeLookupSource.NOT_FOUND
        )
    }

    private suspend fun handleNonNumericCode(
        rawCode: String,
        normalized: String,
        formatLabel: String
    ): BarcodeProductMatch {
        val isUrl = normalized.startsWith("http://", ignoreCase = true) ||
            normalized.startsWith("https://", ignoreCase = true)
        val extractedQuery = if (isUrl) {
            extractMeaningfulQueryFromUrl(normalized)
        } else {
            normalized.take(60)
        }

        val results = if (extractedQuery.isNotBlank() && extractedQuery.length >= 2) {
            runCatching {
                supermarketRepo.searchPricesWithFallbacks(extractedQuery).getOrNull()?.results.orEmpty()
            }.getOrDefault(emptyList())
        } else {
            emptyList()
        }

        val top = results.firstOrNull()
        val displayName = when {
            top != null -> buildDisplayName(top.brandName, top.productName, "")
            extractedQuery.isNotBlank() -> extractedQuery
            else -> ""
        }

        return BarcodeProductMatch(
            rawCode = rawCode,
            normalizedCode = normalized,
            formatLabel = formatLabel,
            isRetailBarcode = false,
            productName = displayName,
            brand = top?.brandName.orEmpty(),
            suggestedCategory = inferCategoryFromHints(displayName),
            suggestedUnit = inferUnitFromSpec("", displayName),
            searchKeyword = extractedQuery,
            imageUrl = top?.imageInfo?.imageUrl,
            lowestSupermarketPrice = results.mapNotNull { it.lowestPrice }.minOrNull(),
            supermarketResults = results.take(10),
            source = if (displayName.isNotBlank()) BarcodeLookupSource.QR_TEXT else BarcodeLookupSource.NOT_FOUND
        )
    }

    private fun extractMeaningfulQueryFromUrl(url: String): String {
        val cleaned = url.substringBefore("?").substringBefore("#").trimEnd('/')
        val segment = cleaned.substringAfterLast('/', "")
            .replace(Regex("\\.(html|htm|php|aspx)$", RegexOption.IGNORE_CASE), "")
            .replace('-', ' ')
            .replace('_', ' ')
            .trim()
        return if (segment.length in 2..40 && !segment.all { it.isDigit() }) segment else ""
    }

    private fun queryOpenFactsCatalogs(candidates: List<String>): OpenFactsProduct? {
        for ((source, template) in ENDPOINTS) {
            for (code in candidates) {
                val url = String.format(Locale.US, template, code)
                val hit = fetchSingleOpenFacts(url, source)
                if (hit != null) return hit
            }
        }
        return null
    }

    private fun fetchSingleOpenFacts(url: String, source: BarcodeLookupSource): OpenFactsProduct? {
        return try {
            val request = Request.Builder()
                .url(url)
                .header("User-Agent", "RememberBuyHK/1.0 (Android Barcode Lookup)")
                .header("Accept", "application/json")
                .build()

            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return null
                val body = response.body?.string().orEmpty()
                if (body.isBlank()) return null
                val json = JSONObject(body)
                if (json.optInt("status", 0) != 1) return null
                val prod = json.optJSONObject("product") ?: return null

                val rawName = listOf(
                    "product_name_zh_hk",
                    "product_name_zh_tw",
                    "product_name_hant",
                    "product_name_zh",
                    "product_name",
                    "product_name_en",
                    "generic_name_zh",
                    "generic_name"
                ).firstNotNullOfOrNull { key ->
                    prod.optString(key).trim().takeIf { it.isNotBlank() }
                }.orEmpty()

                val brand = prod.optString("brands")
                    .split(",")
                    .firstOrNull()
                    ?.trim()
                    .orEmpty()

                if (rawName.isBlank() && brand.isBlank()) return null

                val quantitySpec = prod.optString("quantity").trim()
                val categoriesText = prod.optString("categories").trim()
                val tagsJson = prod.optJSONArray("categories_tags")
                val tags = buildList {
                    if (tagsJson != null) {
                        for (i in 0 until tagsJson.length()) {
                            tagsJson.optString(i).trim().takeIf { it.isNotBlank() }?.let { add(it) }
                        }
                    }
                }
                val imgUrl = listOf("image_front_small_url", "image_front_url", "image_url")
                    .firstNotNullOfOrNull { key ->
                        prod.optString(key).trim().takeIf { it.startsWith("http") }
                    }

                OpenFactsProduct(
                    productName = rawName.ifBlank { brand },
                    brand = brand,
                    quantitySpec = quantitySpec,
                    categoriesTags = tags,
                    categoriesText = categoriesText,
                    imageUrl = imgUrl,
                    source = source
                )
            }
        } catch (e: Exception) {
            Log.w(TAG, "OpenFacts lookup failed for $url", e)
            null
        }
    }

    private suspend fun collectCandidateImageUrls(
        openFactsUrl: String?,
        priceResults: List<ProductPriceResult>,
        resolvedBrand: String,
        searchKeyword: String
    ): List<String> {
        val urls = buildList {
            openFactsUrl?.trim()?.takeIf { it.startsWith("http") }?.let { add(it) }
            priceResults.forEach { res ->
                res.imageInfo?.imageUrl?.trim()?.takeIf { it.startsWith("http") }?.let { add(it) }
                res.fallbackImages.forEach { img ->
                    img.imageUrl.trim().takeIf { it.startsWith("http") }?.let { add(it) }
                }
            }
        }.distinct()

        if (urls.isNotEmpty()) {
            return urls
        }

        val fallbackTarget = priceResults.firstOrNull()
            ?: if (searchKeyword.isNotBlank()) {
                ProductPriceResult(
                    itemCode = "BARCODE_${searchKeyword.hashCode()}",
                    productName = searchKeyword,
                    brandName = resolvedBrand,
                    categoryName = "",
                    wellcome = null,
                    parknshop = null,
                    lowestPrice = null,
                    bestSupermarket = null
                )
            } else {
                null
            }

        val fetched = fallbackTarget?.let { target ->
            runCatching {
                supermarketRepo.fetchProductImage(target)?.imageUrl
            }.getOrNull()?.trim()?.takeIf { it.startsWith("http") }
        }

        return listOfNotNull(fetched)
    }

    private fun buildDisplayName(brand: String, name: String, quantitySpec: String): String {
        val cleanBrand = brand.trim()
        val cleanName = name.trim()
        val base = when {
            cleanName.isBlank() -> cleanBrand
            cleanBrand.isNotBlank() && !cleanName.contains(cleanBrand, ignoreCase = true) -> "$cleanBrand $cleanName"
            else -> cleanName
        }
        val cleanQty = quantitySpec.trim()
        return if (cleanQty.isNotBlank() && !base.contains(cleanQty, ignoreCase = true)) {
            "$base ($cleanQty)"
        } else {
            base
        }
    }
}
