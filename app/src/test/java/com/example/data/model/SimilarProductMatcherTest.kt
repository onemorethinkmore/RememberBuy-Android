package com.example.data.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SimilarProductMatcherTest {

    private fun seed(
        code: String = "P1",
        name: String = "原味豆漿 236毫升",
        brand: String = "維他奶",
        cat1: String = "飲品",
        cat2: String = "豆類飲品",
        cat3: String = "豆漿"
    ) = SimilarProductSeed(code, name, brand, cat1, cat2, cat3)

    private fun candidate(
        code: String,
        name: String,
        brand: String,
        cat1: String = "飲品",
        cat2: String = "豆類飲品",
        cat3: String = "豆漿",
        price: Double? = 10.0
    ) = SimilarProductCandidate(code, name, brand, cat1, cat2, cat3, price)

    @Test
    fun `keywords strip brand and specs but keep product words`() {
        val kw = SimilarProductMatcher.keywords("維他奶 原味豆漿 236毫升", "維他奶")
        assertTrue("豆漿" in kw)
        assertTrue("原味" in kw)
        assertTrue(kw.none { it.contains("毫") || it.contains("236") })
        // 「麵包」入面個「包」唔應該俾單位刪除食咗
        assertTrue("麵包" in SimilarProductMatcher.keywords("白麵包 400克", "嘉頓"))
    }

    @Test
    fun `same cat3 qualifies and ranks keyword matches first`() {
        val ranked = SimilarProductMatcher.rank(
            seeds = listOf(seed()),
            candidates = listOf(
                candidate("P2", "豆腐花 200克", "百福", price = 8.0),
                candidate("P3", "原味豆漿 946毫升", "陽光", price = 18.0),
                candidate("P4", "鮮牛奶 1公升", "明治", cat2 = "奶類飲品", cat3 = "鮮奶", price = 25.0)
            ),
            excludeCodes = setOf("P1"),
            excludeNameKeys = emptySet()
        )
        // 陽光豆漿（同 cat3＋關鍵字重疊）排第一；豆腐花同 cat3 入圍排第二；
        // 鮮牛奶只同 cat1 又冇共通關鍵字，唔入圍
        assertEquals(listOf("P3", "P2"), ranked.map { it.itemCode })
    }

    @Test
    fun `already shown results are excluded by code and by brand plus name`() {
        val ranked = SimilarProductMatcher.rank(
            seeds = listOf(seed()),
            candidates = listOf(
                candidate("P1", "原味豆漿 236毫升", "維他奶"),
                candidate("LIVE9", "原味豆漿 236毫升", "維他奶"),
                candidate("P5", "低糖豆漿 236毫升", "陽光")
            ),
            excludeCodes = setOf("P1"),
            excludeNameKeys = setOf(SimilarProductMatcher.nameKey("維他奶", "原味豆漿 236毫升"))
        )
        assertEquals(listOf("P5"), ranked.map { it.itemCode })
    }

    @Test
    fun `duplicate candidates keep cheapest and limit is honoured`() {
        val many = (1..15).map { i ->
            candidate("PX$i", "豆漿口味$i 236毫升", "品牌$i", price = 20.0 - i)
        } + candidate("PDUP", "豆漿口味1 236毫升", "品牌1", price = 99.0)
        val ranked = SimilarProductMatcher.rank(
            seeds = listOf(seed()),
            candidates = many,
            excludeCodes = emptySet(),
            excludeNameKeys = emptySet(),
            limit = 10
        )
        assertEquals(10, ranked.size)
        assertTrue(ranked.none { it.itemCode == "PDUP" })
    }

    @Test
    fun `seed without category falls back to keyword overlap`() {
        val ranked = SimilarProductMatcher.rank(
            seeds = listOf(seed(cat1 = "", cat2 = "", cat3 = "")),
            candidates = listOf(
                candidate("P6", "原味豆漿 946毫升", "陽光"),
                candidate("P7", "橙汁 1公升", "果汁先生", cat2 = "果汁", cat3 = "橙汁")
            ),
            excludeCodes = setOf("P1"),
            excludeNameKeys = emptySet()
        )
        assertEquals(listOf("P6"), ranked.map { it.itemCode })
    }

    @Test
    fun `no qualifying candidate returns empty`() {
        val ranked = SimilarProductMatcher.rank(
            seeds = listOf(seed()),
            candidates = listOf(
                candidate("P8", "洗衣粉 2公斤", "潔霸", cat1 = "家居用品", cat2 = "洗衣", cat3 = "洗衣粉")
            ),
            excludeCodes = emptySet(),
            excludeNameKeys = emptySet()
        )
        assertTrue(ranked.isEmpty())
    }
}
