package com.example.util

data class ParsedVoiceItem(
    val name: String,
    val quantity: Int,
    val unit: String,
    val category: String
)

/**
 * Parses spoken Cantonese / Mandarin / English grocery phrases into structured items
 * with quantity, unit, and best-guess supermarket category.
 */
object VoiceGroceryParser {

    private val unitAliasMap = mapOf(
        "個" to "個", "个" to "個", "件" to "個",
        "隻" to "隻", "只" to "隻",
        "排" to "排",
        "包" to "包", "袋" to "包", "pack" to "包", "packs" to "包", "bag" to "包", "bags" to "包",
        "瓶" to "瓶", "支" to "瓶", "樽" to "瓶", "bottle" to "瓶", "bottles" to "瓶",
        "盒" to "盒", "箱" to "盒", "box" to "盒", "boxes" to "盒", "carton" to "盒", "cartons" to "盒",
        "份" to "份", "portion" to "份", "portions" to "份",
        "克" to "克", "g" to "克", "gram" to "克", "grams" to "克",
        "斤" to "斤",
        "公斤" to "公斤", "千克" to "公斤", "kg" to "公斤",
        "磅" to "磅", "lb" to "磅", "lbs" to "磅", "pound" to "磅", "pounds" to "磅",
        "罐" to "罐", "can" to "罐", "cans" to "罐", "tin" to "罐",
        "條" to "條", "条" to "條", "根" to "條",
        "顆" to "顆", "粒" to "顆", "pcs" to "個", "piece" to "個", "pieces" to "個"
    )

    private val chineseNumberMap = mapOf(
        "一" to 1, "兩" to 2, "两" to 2, "二" to 2, "三" to 3, "四" to 4,
        "五" to 5, "六" to 6, "七" to 7, "八" to 8, "九" to 9, "十" to 10,
        "one" to 1, "two" to 2, "three" to 3, "four" to 4, "five" to 5,
        "six" to 6, "seven" to 7, "eight" to 8, "nine" to 9, "ten" to 10
    )

    private val unitPattern = unitAliasMap.keys
        .sortedByDescending { it.length }
        .joinToString("|") { Regex.escape(it) }

    private val numPattern = "(\\d+|一|兩|两|二|三|四|五|六|七|八|九|十|one|two|three|four|five|six|seven|eight|nine|ten)"

    private val leadingQtyUnitRegex = Regex(
        "^$numPattern\\s*($unitPattern)?\\s*(?:of|的)?\\s*(.+)$",
        RegexOption.IGNORE_CASE
    )

    private val trailingQtyUnitRegex = Regex(
        "^(.+?)\\s*$numPattern\\s*($unitPattern)$",
        RegexOption.IGNORE_CASE
    )

    fun parseItems(
        rawSpeech: String,
        defaultCategory: String = CategoryCatalog.CATEGORY_OTHER
    ): List<ParsedVoiceItem> {
        val cleaned = rawSpeech
            .replace("我要買", "")
            .replace("買", "")
            .replace("新增", "")
            .replace("加入", "")
            .replace("add ", "", ignoreCase = true)
            .replace("buy ", "", ignoreCase = true)
            .trim()

        if (cleaned.isBlank()) return emptyList()

        // Split multi-item utterances on punctuation or common spoken connectors
        val segments = cleaned
            .split(Regex("[、,，。;；]+|\\s*(?:同埋|仲有|以及|加上|and|plus)\\s*|\\s+(?=\\d+|一|兩|二|三|四|五|六|七|八|九|十)"))
            .map { it.trim() }
            .filter { it.isNotBlank() }

        val parsed = segments.mapNotNull { seg ->
            val item = parseSingleItem(seg, defaultCategory)
            if (item.name.isBlank()) null else item
        }

        return if (parsed.isNotEmpty()) parsed else listOf(parseSingleItem(cleaned, defaultCategory))
    }

    fun parseSingleItem(
        rawSegment: String,
        defaultCategory: String = CategoryCatalog.CATEGORY_OTHER
    ): ParsedVoiceItem {
        var name = rawSegment.trim()
        var qty = 1
        var unit = "個"

        val trailingMatch = trailingQtyUnitRegex.matchEntire(name)
        val leadingMatch = if (trailingMatch == null) leadingQtyUnitRegex.matchEntire(name) else null

        if (trailingMatch != null) {
            val rawName = trailingMatch.groupValues[1].trim()
            val rawNum = trailingMatch.groupValues[2].lowercase()
            val rawUnit = trailingMatch.groupValues[3].lowercase()
            if (rawName.isNotBlank()) {
                name = rawName
                qty = parseNumber(rawNum)
                unit = unitAliasMap[rawUnit] ?: "個"
            }
        } else if (leadingMatch != null) {
            val rawNum = leadingMatch.groupValues[1].lowercase()
            val rawUnit = leadingMatch.groupValues[2].lowercase()
            val rawName = leadingMatch.groupValues[3].trim()
            if (rawName.isNotBlank()) {
                name = rawName
                qty = parseNumber(rawNum)
                unit = if (rawUnit.isNotBlank()) (unitAliasMap[rawUnit] ?: "個") else "個"
            }
        }

        val cleanName = name.trim().trimStart('的', '個', ' ')

        return ParsedVoiceItem(
            name = cleanName.ifBlank { rawSegment.trim() },
            quantity = qty.coerceIn(1, 999),
            unit = unit,
            category = CategoryCatalog.sanitizeCategory(defaultCategory)
        )
    }

    private fun parseNumber(token: String): Int {
        return token.toIntOrNull() ?: chineseNumberMap[token.lowercase()] ?: 1
    }
}
