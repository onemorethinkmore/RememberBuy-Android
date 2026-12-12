package com.example.data.repository

import com.example.util.CategoryCatalog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

class ReceiptToStorageTest {

    @Test
    fun guessCategory_commonItems() {
        assertEquals(CategoryCatalog.CATEGORY_MEAT, ReceiptToStorageLogic.guessCategory("豬肉片"))
        assertEquals(CategoryCatalog.CATEGORY_VEGETABLES, ReceiptToStorageLogic.guessCategory("生菜"))
        assertEquals(CategoryCatalog.CATEGORY_DRINKS, ReceiptToStorageLogic.guessCategory("維他奶豆漿"))
        assertEquals(CategoryCatalog.CATEGORY_HOUSEHOLD, ReceiptToStorageLogic.guessCategory("廁紙"))
        assertEquals(CategoryCatalog.CATEGORY_OTHER, ReceiptToStorageLogic.guessCategory("神秘物品XYZ"))
    }

    @Test
    fun guessCategory_priorityCases() {
        // 生抽係調味料，唔係蔬菜；魚蛋係冷凍，唔係海鮮
        assertEquals(CategoryCatalog.CATEGORY_CONDIMENTS, ReceiptToStorageLogic.guessCategory("生抽"))
        assertEquals(CategoryCatalog.CATEGORY_FROZEN, ReceiptToStorageLogic.guessCategory("魚蛋"))
    }

    @Test
    fun estimatedExpiryDays_freshShortDryLong() {
        assertTrue(
            ReceiptToStorageLogic.estimatedExpiryDays(CategoryCatalog.CATEGORY_SEAFOOD) <
                ReceiptToStorageLogic.estimatedExpiryDays(CategoryCatalog.CATEGORY_PANTRY)
        )
        assertEquals(14, ReceiptToStorageLogic.estimatedExpiryDays(CategoryCatalog.CATEGORY_OTHER))
        assertEquals(14, ReceiptToStorageLogic.estimatedExpiryDays("未知分類"))
    }

    @Test
    fun estimatedExpiryMillis_addsDaysFromToday() {
        val now = Calendar.getInstance().apply {
            set(2026, 11, 12, 15, 30, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        val expiry = ReceiptToStorageLogic.estimatedExpiryMillis(
            CategoryCatalog.CATEGORY_MEAT, now
        )
        val cal = Calendar.getInstance().apply { timeInMillis = expiry }
        assertEquals(2026, cal.get(Calendar.YEAR))
        assertEquals(11, cal.get(Calendar.MONTH)) // 12月
        assertEquals(15, cal.get(Calendar.DAY_OF_MONTH)) // 12 + 3 日
        assertEquals(0, cal.get(Calendar.HOUR_OF_DAY))
    }
}
