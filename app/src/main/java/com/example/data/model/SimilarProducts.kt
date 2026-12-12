package com.example.data.model

import java.text.Normalizer

/**
 * v54.57 「類似商品」配對（純邏輯，可單元測試）。
 *
 * 資料來源：消委會 OPW 已下載數據（同格價頁共用，冇新來源、冇作價）。
 * 種子 = 搜尋結果頭幾件；候選 = OPW 全表入面有惠康／百佳價錢或優惠嘅貨。
 *
 * 配對規則（分數高排先，同分平價排先）：
 * - 同 OPW cat3 細分類（例如同屬「豆漿」）：+60，本身已經入圍
 * - 否則同 cat2 中分類：+35，要再有 ≥1 個共通名稱關鍵字先入圍
 * - 否則同 cat1 大分類：+12，要再有 ≥2 個共通名稱關鍵字先入圍
 * - 名稱關鍵字重疊（貨名去品牌、去規格單位後嘅中文雙字詞／英文詞）：每個 +10，上限 +40
 * - 同品牌輕微扣 4 分，令其他品牌嘅替代選擇排前少少
 * - 種子冇分類資料（例如淨係即時網站結果、OPW 冇呢件貨）時，退而用關鍵字：
 *   要 ≥2 個共通關鍵字先入圍
 *
 * 排除：已經喺搜尋結果顯示嘅貨（itemCode 或品牌＋貨名相同），同埋候選之間
 * 品牌＋貨名重複嘅只留最平嗰件。
 *
 * 限制：OPW 分類粗幼不一，個別 cat3 可能包埋唔同種類嘅貨；關鍵字係字面
 * 重疊，唔識同義詞（例如「豆漿」同「豆奶」唔會當共通），所以類似商品
 * 係「同分類＋名稱相似」嘅近似，唔保證每件都係完美替代品。
 */
data class SimilarProductSeed(
    val itemCode: String,
    val productName: String,
    val brandName: String,
    val cat1: String,
    val cat2: String,
    val cat3: String
)

data class SimilarProductCandidate(
    val itemCode: String,
    val productName: String,
    val brandName: String,
    val cat1: String,
    val cat2: String,
    val cat3: String,
    val lowestPrice: Double?
)

object SimilarProductMatcher {

    // 規格：數字＋單位（可跟「裝」），例如 236毫升、6罐裝、1.5公斤、500g。
    // 單位詞只喺跟住數字嗰陣先刪，唔好食咗「麵包」「薯片」入面嘅字。
    private val SPEC_REGEX = Regex(
        "[0-9]+(\\.[0-9]+)?\\s*(毫升|公升|公斤|安士|升|克|磅|件|包|盒|支|罐|袋|瓶|排|條|片|粒|個|隻|樽|筒|卷|塊|對|雙|ml|cl|kg|oz|pcs|pack|g|l)?裝?"
    )
    private val PACK_WORDS = listOf("家庭裝", "孖裝", "套裝", "大包裝", "經濟裝")
    private val ENGLISH_STOP_WORDS = setOf("ml", "cl", "kg", "oz", "pcs", "pack", "the", "and", "for")

    /** 正規化：NFKC、細楷、去空白標點。 */
    fun normalize(input: String): String =
        Normalizer.normalize(input, Normalizer.Form.NFKC)
            .lowercase()
            .replace(Regex("[\\s\\p{P}]+"), "")
            .trim()

    /** 品牌＋貨名嘅去重鍵（已顯示結果排除、候選去重用）。 */
    fun nameKey(brandName: String, productName: String): String =
        normalize(brandName + productName)

    /**
     * 貨名關鍵字：去品牌前綴、去數字規格同單位詞之後，
     * 中文取雙字詞（bigram），英文取長度 ≥3 嘅詞。
     * 例：「維他奶 原味豆漿 236毫升」品牌「維他奶」→ {原味, 味豆, 豆漿}
     */
    fun keywords(productName: String, brandName: String): Set<String> {
        // 輕量正規化（保留空格俾英文分詞）：NFKC、細楷、標點轉空格
        var text = Normalizer.normalize(productName, Normalizer.Form.NFKC)
            .lowercase()
            .replace(Regex("\\p{P}+"), " ")
        // 去規格（數字＋單位）同包裝詞
        text = SPEC_REGEX.replace(text, " ")
        for (pack in PACK_WORDS) {
            text = text.replace(pack, " ")
        }
        val result = mutableSetOf<String>()
        // 英文詞（去品牌詞）
        val brandWords = Normalizer.normalize(brandName, Normalizer.Form.NFKC)
            .lowercase()
            .split(Regex("[^a-z]+"))
            .filter { it.isNotBlank() }
            .toSet()
        for (word in text.split(Regex("[^a-z]+"))) {
            if (word.length >= 3 && word !in ENGLISH_STOP_WORDS && word !in brandWords) {
                result.add(word)
            }
        }
        // 中文雙字詞：先去品牌前綴，再逐段連續中文字取 bigram
        var compact = normalize(text)
        val brand = normalize(brandName)
        if (brand.isNotBlank() && compact.startsWith(brand)) {
            compact = compact.removePrefix(brand)
        }
        for (run in compact.split(Regex("[^\\u4e00-\\u9fff]+"))) {
            if (run.length >= 2) {
                for (i in 0 until run.length - 1) {
                    result.add(run.substring(i, i + 2))
                }
            }
        }
        return result
    }

    private data class Scored(val candidate: SimilarProductCandidate, val score: Int)

    private fun scoreAgainstSeed(
        seed: SimilarProductSeed,
        seedKeywords: Set<String>,
        candidate: SimilarProductCandidate,
        candidateKeywords: Set<String>
    ): Int? {
        val sameCat3 = seed.cat3.isNotBlank() && normalize(seed.cat3) == normalize(candidate.cat3)
        val sameCat2 = seed.cat2.isNotBlank() && normalize(seed.cat2) == normalize(candidate.cat2)
        val sameCat1 = seed.cat1.isNotBlank() && normalize(seed.cat1) == normalize(candidate.cat1)
        val seedHasCategory = seed.cat1.isNotBlank() || seed.cat2.isNotBlank() || seed.cat3.isNotBlank()
        val shared = seedKeywords.intersect(candidateKeywords).size

        val qualifies = when {
            sameCat3 -> true
            sameCat2 -> shared >= 1
            sameCat1 -> shared >= 2
            !seedHasCategory -> shared >= 2
            else -> false
        }
        if (!qualifies) return null

        var score = when {
            sameCat3 -> 60
            sameCat2 -> 35
            sameCat1 -> 12
            else -> 0
        }
        score += minOf(shared * 10, 40)
        if (seed.brandName.isNotBlank() &&
            normalize(seed.brandName) == normalize(candidate.brandName)
        ) {
            score -= 4
        }
        return score
    }

    /**
     * 由候選入面揀出類似商品：排除已顯示、去重、評分、排序、截上限。
     * 冇入圍候選就回空 list（UI 會成欄隱藏）。
     */
    fun rank(
        seeds: List<SimilarProductSeed>,
        candidates: List<SimilarProductCandidate>,
        excludeCodes: Set<String>,
        excludeNameKeys: Set<String>,
        limit: Int = 10
    ): List<SimilarProductCandidate> {
        if (seeds.isEmpty() || candidates.isEmpty() || limit <= 0) return emptyList()
        val seedKeywords = seeds.map { keywords(it.productName, it.brandName) }
        val seedNameKeys = seeds.map { nameKey(it.brandName, it.productName) }.toSet()

        // 候選去重：品牌＋貨名相同只留最平嗰件（冇價排最後）
        val deduped = candidates
            .filter { it.itemCode.isBlank() || it.itemCode !in excludeCodes }
            .filter {
                val key = nameKey(it.brandName, it.productName)
                key !in excludeNameKeys && key !in seedNameKeys
            }
            .groupBy { nameKey(it.brandName, it.productName) }
            .values
            .map { group -> group.minByOrNull { it.lowestPrice ?: Double.MAX_VALUE } ?: group.first() }

        val scored = mutableListOf<Scored>()
        for (candidate in deduped) {
            val candidateKeywords = keywords(candidate.productName, candidate.brandName)
            val best = seeds.indices.mapNotNull { idx ->
                scoreAgainstSeed(seeds[idx], seedKeywords[idx], candidate, candidateKeywords)
            }.maxOrNull() ?: continue
            scored.add(Scored(candidate, best))
        }

        return scored
            .sortedWith(
                compareByDescending<Scored> { it.score }
                    .thenBy { it.candidate.lowestPrice ?: Double.MAX_VALUE }
                    .thenBy { it.candidate.productName }
            )
            .take(limit)
            .map { it.candidate }
    }
}
