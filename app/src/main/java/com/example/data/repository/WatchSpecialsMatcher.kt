package com.example.data.repository

import com.example.data.model.PriceWatchItem
import com.example.data.model.TodaySpecial
import java.util.Locale

/**
 * v54.24 關注貨品 × 今日特價配對。
 *
 * 配對規則（只限 notifyOnPromo = true 嘅關注貨）：
 * - itemCode 相同（非空白），或
 * - 貨名／關鍵字互相包含（沿用 PriceWatchItem.matchesListItemName
 *   嘅邏輯，最少 2 個字），或關鍵字／貨名出現喺特價嘅搜尋文字入面。
 */
object WatchSpecialsMatcher {

    data class Match(
        val watch: PriceWatchItem,
        val special: TodaySpecial
    ) {
        /** 去重簽名：同一關注貨＋同一超市＋同一優惠＋同一價錢只通知一次。 */
        val signature: String
            get() {
                val watchKey = watch.id.ifBlank { watch.itemCode }
                    .ifBlank { watch.productName }
                val priceKey = special.price?.let { String.format(Locale.US, "%.2f", it) } ?: ""
                return listOf(
                    watchKey,
                    special.chainCode,
                    special.itemCode,
                    special.offerText.trim(),
                    priceKey
                ).joinToString("|") { it.replace("\n", " ").replace("\t", " ") }
            }
    }

    fun matches(watch: PriceWatchItem, special: TodaySpecial): Boolean {
        if (!watch.notifyOnPromo) return false
        val watchCode = watch.itemCode.trim()
        if (watchCode.isNotEmpty() &&
            watchCode.equals(special.itemCode.trim(), ignoreCase = true)
        ) {
            return true
        }
        if (watch.matchesListItemName(special.displayName)) return true
        val keyword = watch.searchKeyword.trim()
        val product = watch.productName.trim()
        return (keyword.length >= 2 &&
            special.searchText.contains(keyword, ignoreCase = true)) ||
            (product.length >= 2 &&
                special.searchText.contains(product, ignoreCase = true))
    }

    /**
     * 全部配對。同一件特價只配第一件合適嘅關注貨，
     * 避免同一行特價重複置頂／重複通知。
     */
    fun matchAll(
        watches: List<PriceWatchItem>,
        specials: List<TodaySpecial>
    ): List<Match> {
        val promoWatches = watches.filter { it.notifyOnPromo }
        if (promoWatches.isEmpty() || specials.isEmpty()) return emptyList()
        return specials.mapNotNull { special ->
            promoWatches.firstOrNull { matches(it, special) }
                ?.let { Match(it, special) }
        }
    }
}
