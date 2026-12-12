package com.example.util

import com.example.data.model.ShoppingItem
import org.junit.Assert.assertEquals
import org.junit.Test

class ListShareImageTest {

    @Test
    fun shareRows_unpurchasedFirstDetailAndStore() {
        val items = listOf(
            ShoppingItem(id = "1", name = "牛奶", category = "飲料", quantity = 2, unit = "盒", storeName = "惠康", isPurchased = false),
            ShoppingItem(id = "2", name = "麵包", category = "烘焙", quantity = 1, unit = "包", storeName = "", isPurchased = true),
            ShoppingItem(id = "3", name = "雞蛋", category = "蛋奶", quantity = 1, unit = "排", storeName = "百佳", isPurchased = false)
        )
        val rows = ListShareImage.shareRows(items)
        assertEquals(3, rows.size)
        // 未買行先（按分類再按名），已買行最後
        assertEquals(false, rows[0].purchased)
        assertEquals(false, rows[1].purchased)
        assertEquals("麵包", rows[2].name)
        assertEquals(true, rows[2].purchased)
        val milk = rows.first { it.name == "牛奶" }
        assertEquals("2 盒 · 惠康", milk.detail)
        val bread = rows.first { it.name == "麵包" }
        assertEquals("1 包", bread.detail)
    }
}
