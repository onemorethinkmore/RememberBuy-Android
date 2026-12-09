package com.example.data.repository

import com.example.data.model.TodaySpecial
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class KeywordSpecialsMatcherTest {

    private fun special(
        name: String,
        brand: String = "",
        chain: String = "WELLCOME",
        code: String = "P000000001",
        price: Double? = 42.9,
        offer: String = "買2件$80",
        category: String = "咖啡"
    ) = TodaySpecial(
        itemCode = code,
        productName = name,
        brandName = brand,
        categoryTop = "飲品",
        categoryName = category,
        chainCode = chain,
        price = price,
        offerText = offer,
        searchText = "$brand $name 飲品 $category"
    )

    @Test
    fun `keyword in product name matches`() {
        assertTrue(KeywordSpecialsMatcher.matches("咖啡", special("即溶咖啡")))
        assertTrue(KeywordSpecialsMatcher.matches("雀巢", special("即溶咖啡", brand = "雀巢")))
    }

    @Test
    fun `short or absent keyword does not match`() {
        assertFalse(KeywordSpecialsMatcher.matches("啡", special("即溶咖啡")))
        assertFalse(KeywordSpecialsMatcher.matches("奶粉", special("即溶咖啡")))
        assertFalse(KeywordSpecialsMatcher.matches("  ", special("即溶咖啡")))
    }

    @Test
    fun `matchAll picks first keyword per special`() {
        val specials = listOf(special("即溶咖啡"), special("鮮牛奶", code = "P000000002", category = "牛奶"))
        val matches = KeywordSpecialsMatcher.matchAll(listOf("咖啡", "即溶", "牛奶"), specials)
        assertEquals(2, matches.size)
        assertEquals("咖啡", matches[0].keyword)
        assertEquals("牛奶", matches[1].keyword)
    }

    @Test
    fun `normalize trims dedups and drops short`() {
        assertEquals(
            listOf("咖啡", "Coffee"),
            KeywordSpecialsMatcher.normalize(listOf(" 咖啡 ", "咖啡", "啡", "Coffee", "coffee", ""))
        )
    }

    @Test
    fun `signature changes with price and offer`() {
        val a = KeywordSpecialsMatcher.Match("咖啡", special("即溶咖啡"))
        val b = KeywordSpecialsMatcher.Match("咖啡", special("即溶咖啡", price = 39.9))
        val c = KeywordSpecialsMatcher.Match("咖啡", special("即溶咖啡"))
        assertEquals(a.signature, c.signature)
        assertFalse(a.signature == b.signature)
    }
}
