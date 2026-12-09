package com.example.data.repository

import com.example.data.model.TodaySpecial
import java.util.Locale

/**
 * v54.31 關鍵字特價訂閱 × 今日特價配對。
 *
 * 配對規則：關鍵字最少 2 個字，出現喺特價嘅搜尋文字
 * （品牌＋貨名＋分類）或者顯示貨名入面（唔分大小寫）。
 * 同一件特價只配第一個合適嘅關鍵字，避免重複置頂／通知。
 */
object KeywordSpecialsMatcher {

    data class Match(
        val keyword: String,
        val special: TodaySpecial
    ) {
        /** 去重簽名：同一關鍵字＋同一超市＋同一優惠＋同一價錢只通知一次。 */
        val signature: String
            get() {
                val priceKey = special.price?.let { String.format(Locale.US, "%.2f", it) } ?: ""
                return listOf(
                    keyword.trim().lowercase(Locale.US),
                    special.chainCode,
                    special.itemCode,
                    special.offerText.trim(),
                    priceKey
                ).joinToString("|") { it.replace("\n", " ").replace("\t", " ") }
            }
    }

    /** 清理關鍵字清單：去空白、去重（唔分大小寫）、剔走太短嘅。 */
    fun normalize(keywords: List<String>): List<String> {
        val seen = mutableSetOf<String>()
        return keywords.map { it.trim() }
            .filter { it.length >= 2 }
            .filter { seen.add(it.lowercase(Locale.US)) }
    }

    fun matches(keyword: String, special: TodaySpecial): Boolean {
        val kw = keyword.trim()
        if (kw.length < 2) return false
        return special.searchText.contains(kw, ignoreCase = true) ||
            special.displayName.contains(kw, ignoreCase = true)
    }

    fun matchAll(
        keywords: List<String>,
        specials: List<TodaySpecial>
    ): List<Match> {
        val normalized = normalize(keywords)
        if (normalized.isEmpty() || specials.isEmpty()) return emptyList()
        return specials.mapNotNull { special ->
            normalized.firstOrNull { matches(it, special) }
                ?.let { Match(it, special) }
        }
    }
}
