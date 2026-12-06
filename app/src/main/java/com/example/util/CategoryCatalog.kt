package com.example.util

import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.ui.theme.LucideIcons

data class CategoryIconOption(
    val key: String,
    val labelZh: String,
    val labelEn: String,
    val icon: ImageVector
)

/**
 * Central catalog for built-in grocery categories and user-defined custom categories with selectable icons.
 */
object CategoryCatalog {
    const val CATEGORY_ALL = "全部"
    const val CATEGORY_VEGETABLES = "蔬菜"
    const val CATEGORY_FRUITS = "生果"
    const val CATEGORY_MEAT = "肉品"
    const val CATEGORY_SEAFOOD = "海鮮"
    const val CATEGORY_DRINKS = "飲料"
    const val CATEGORY_SNACKS = "零食"
    const val CATEGORY_PANTRY = "乾貨"
    const val CATEGORY_CONDIMENTS = "調味料"
    const val CATEGORY_HOUSEHOLD = "日常用品"
    const val CATEGORY_FROZEN = "冷凍"
    const val CATEGORY_OTHER = "其他"

    const val DEFAULT_CUSTOM_ICON_KEY = "bookmark"

    val ITEM_CATEGORIES = listOf(
        CATEGORY_VEGETABLES,
        CATEGORY_FRUITS,
        CATEGORY_MEAT,
        CATEGORY_SEAFOOD,
        CATEGORY_DRINKS,
        CATEGORY_SNACKS,
        CATEGORY_PANTRY,
        CATEGORY_CONDIMENTS,
        CATEGORY_HOUSEHOLD,
        CATEGORY_FROZEN,
        CATEGORY_OTHER
    )

    val ALL_CATEGORIES = listOf(CATEGORY_ALL) + ITEM_CATEGORIES

    val CUSTOM_ICON_OPTIONS: List<CategoryIconOption> by lazy {
        listOf(
            CategoryIconOption("bookmark", "書籤", "Bookmark", LucideIcons.Bookmark),
            CategoryIconOption("star", "精選", "Star", LucideIcons.Star),
            CategoryIconOption("heart", "喜愛", "Heart", LucideIcons.Heart),
            CategoryIconOption("leaf", "蔬食", "Veggies", LucideIcons.Leaf),
            CategoryIconOption("apple", "鮮果", "Fruit", LucideIcons.Apple),
            CategoryIconOption("utensils", "餐廚", "Kitchen", LucideIcons.Utensils),
            CategoryIconOption("fish", "海鮮", "Seafood", LucideIcons.Fish),
            CategoryIconOption("coffee", "飲品", "Drinks", LucideIcons.Coffee),
            CategoryIconOption("cookie", "烘焙", "Snacks", LucideIcons.Cookie),
            CategoryIconOption("flame", "調味", "Spices", LucideIcons.Flame),
            CategoryIconOption("snowflake", "冷凍", "Frozen", LucideIcons.Snowflake),
            CategoryIconOption("spray_can", "日用", "Household", LucideIcons.SprayCan),
            CategoryIconOption("home", "居家", "Home", LucideIcons.Home),
            CategoryIconOption("paw", "寵物", "Pets", LucideIcons.PawPrint),
            CategoryIconOption("baby", "母嬰", "Baby", LucideIcons.Baby),
            CategoryIconOption("gift", "送禮", "Gifts", LucideIcons.Gift),
            CategoryIconOption("pill", "保健", "Health", LucideIcons.Pill),
            CategoryIconOption("shirt", "服飾", "Apparel", LucideIcons.Shirt),
            CategoryIconOption("package", "儲物", "Storage", LucideIcons.Package),
            CategoryIconOption("cart", "採購", "Cart", LucideIcons.ShoppingCart),
            CategoryIconOption("tag", "標籤", "Tag", LucideIcons.Tag)
        )
    }

    // Reactive Compose snapshot map synced by ShoppingViewModel/LocalShoppingStorage
    val customIconRegistry = mutableStateMapOf<String, String>()

    fun syncCustomIcons(icons: Map<String, String>) {
        customIconRegistry.clear()
        icons.forEach { (cat, key) ->
            val cleanCat = cat.trim()
            if (cleanCat.isNotBlank() && isValidIconKey(key)) {
                customIconRegistry[cleanCat] = key
            }
        }
    }

    fun isValidIconKey(key: String): Boolean {
        return CUSTOM_ICON_OPTIONS.any { it.key == key }
    }

    fun iconForKey(iconKey: String?): ImageVector {
        return CUSTOM_ICON_OPTIONS.firstOrNull { it.key == iconKey }?.icon ?: LucideIcons.Bookmark
    }

    fun isBuiltInCategory(category: String): Boolean {
        val trimmed = category.trim()
        return trimmed in ITEM_CATEGORIES
    }

    fun sanitizeCategory(rawCategory: String): String {
        val trimmed = rawCategory.trim().take(20)
        return when {
            trimmed.isBlank() || trimmed == CATEGORY_ALL -> CATEGORY_OTHER
            trimmed == "其它" -> CATEGORY_OTHER
            else -> trimmed
        }
    }

    fun iconForCategory(
        category: String,
        customIcons: Map<String, String> = customIconRegistry
    ): ImageVector {
        val trimmed = category.trim()
        return when (trimmed) {
            CATEGORY_ALL -> LucideIcons.ShoppingBag
            CATEGORY_VEGETABLES, "蔬果生鮮", "生鮮" -> LucideIcons.Leaf
            CATEGORY_FRUITS -> LucideIcons.Apple
            CATEGORY_MEAT, "肉品海鮮" -> LucideIcons.Utensils
            CATEGORY_SEAFOOD -> LucideIcons.Fish
            CATEGORY_DRINKS, "飲料零食" -> LucideIcons.Coffee
            CATEGORY_SNACKS -> LucideIcons.Cookie
            CATEGORY_PANTRY, "糧食乾貨" -> LucideIcons.Package
            CATEGORY_CONDIMENTS -> LucideIcons.Flame
            CATEGORY_HOUSEHOLD, "日用品" -> LucideIcons.SprayCan
            CATEGORY_FROZEN, "冷凍食品" -> LucideIcons.Snowflake
            CATEGORY_OTHER, "其它" -> LucideIcons.Tag
            else -> {
                val customKey = customIcons[trimmed] ?: customIconRegistry[trimmed]
                iconForKey(customKey)
            }
        }
    }
}
