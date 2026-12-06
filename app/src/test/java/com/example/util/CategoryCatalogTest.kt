package com.example.util

import com.example.ui.theme.LucideIcons
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CategoryCatalogTest {

    @Test
    fun builtInCategories_restoreAllElevenCategoriesPlusAllFilter() {
        val expectedItemCategories = listOf(
            "蔬菜", "生果", "肉品", "海鮮", "飲料", "零食", "乾貨", "調味料", "日常用品", "冷凍", "其他"
        )
        assertEquals(expectedItemCategories, CategoryCatalog.ITEM_CATEGORIES)
        assertEquals(listOf("全部") + expectedItemCategories, CategoryCatalog.ALL_CATEGORIES)

        expectedItemCategories.forEach { cat ->
            assertTrue("Expected built-in category: $cat", CategoryCatalog.isBuiltInCategory(cat))
        }
        assertFalse(CategoryCatalog.isBuiltInCategory("寵物用品"))
    }

    @Test
    fun sanitizeCategory_preservesBuiltInLegacyAndCustomCategoriesWithoutCollapsing() {
        assertEquals("蔬菜", CategoryCatalog.sanitizeCategory("蔬菜"))
        assertEquals("生果", CategoryCatalog.sanitizeCategory("生果"))
        assertEquals("冷凍", CategoryCatalog.sanitizeCategory("冷凍"))
        assertEquals("日常用品", CategoryCatalog.sanitizeCategory("日常用品"))
        assertEquals("生鮮", CategoryCatalog.sanitizeCategory("生鮮"))
        assertEquals("日用品", CategoryCatalog.sanitizeCategory("日用品"))
        assertEquals("寵物用品", CategoryCatalog.sanitizeCategory("  寵物用品  "))
        assertEquals("其他", CategoryCatalog.sanitizeCategory("其它"))
        assertEquals("其他", CategoryCatalog.sanitizeCategory(""))
        assertEquals("其他", CategoryCatalog.sanitizeCategory("全部"))
    }

    @Test
    fun customIcons_distinctKeysAndResolveSelectedIcons() {
        val keys = CategoryCatalog.CUSTOM_ICON_OPTIONS.map { it.key }
        assertEquals(keys.size, keys.distinct().size)
        assertTrue(CategoryCatalog.isValidIconKey("paw"))
        assertFalse(CategoryCatalog.isValidIconKey("nonexistent_icon"))

        val customIcons = mapOf(
            "寵物用品" to "paw",
            "烘焙材料" to "cookie"
        )
        assertEquals(LucideIcons.PawPrint, CategoryCatalog.iconForCategory("寵物用品", customIcons))
        assertEquals(LucideIcons.Cookie, CategoryCatalog.iconForCategory("烘焙材料", customIcons))
        assertEquals(LucideIcons.Bookmark, CategoryCatalog.iconForCategory("未設定圖示分類", customIcons))
        assertEquals(LucideIcons.Leaf, CategoryCatalog.iconForCategory("蔬菜", customIcons))
        assertEquals(LucideIcons.Apple, CategoryCatalog.iconForCategory("生果", customIcons))
        assertEquals(LucideIcons.Snowflake, CategoryCatalog.iconForCategory("冷凍", customIcons))
    }

    @Test
    fun voiceGroceryParser_usesSelectedDefaultCategoryWithoutSmartOverwriting() {
        val single = VoiceGroceryParser.parseSingleItem("2盒鮮奶", defaultCategory = "寵物用品")
        assertEquals("鮮奶", single.name)
        assertEquals(2, single.quantity)
        assertEquals("盒", single.unit)
        assertEquals("寵物用品", single.category)

        val items = VoiceGroceryParser.parseItems("蘋果、洗潔精", defaultCategory = "烘焙材料")
        assertEquals(2, items.size)
        assertEquals("烘焙材料", items[0].category)
        assertEquals("烘焙材料", items[1].category)
    }
}
