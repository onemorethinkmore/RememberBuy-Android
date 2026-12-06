package com.example.data.model

import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class PresetItem(
    val id: String = java.util.UUID.randomUUID().toString(),
    val name: String,
    val category: String,
    val unit: String,
    val estimatedPrice: Double? = null,
    val emoji: String = "🛒"
)

val DEFAULT_PRESETS = listOf(
    PresetItem(id = "preset_milk", name = "鮮奶", category = "飲料", unit = "瓶", estimatedPrice = 28.0, emoji = "🥛"),
    PresetItem(id = "preset_egg", name = "雞蛋", category = "肉品", unit = "盒", estimatedPrice = 32.0, emoji = "🥚"),
    PresetItem(id = "preset_bread", name = "吐司", category = "零食", unit = "包", estimatedPrice = 16.0, emoji = "🍞"),
    PresetItem(id = "preset_apple", name = "蘋果", category = "生果", unit = "顆", estimatedPrice = 15.0, emoji = "🍎"),
    PresetItem(id = "preset_veggie", name = "蔬菜", category = "蔬菜", unit = "包", estimatedPrice = 18.0, emoji = "🥬"),
    PresetItem(id = "preset_tissue", name = "衛生紙", category = "日常用品", unit = "串", estimatedPrice = 42.0, emoji = "🧻"),
    PresetItem(id = "preset_pork", name = "豬肉片", category = "肉品", unit = "盒", estimatedPrice = 55.0, emoji = "🥩"),
    PresetItem(id = "preset_coffee", name = "咖啡", category = "飲料", unit = "罐", estimatedPrice = 22.0, emoji = "☕")
)
