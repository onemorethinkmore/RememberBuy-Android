package com.example.data.repository

import com.example.data.model.PriceWatchItem
import com.example.data.model.ProductPriceResult
import com.example.data.model.SupermarketComparison
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PriceMonitorEngineTest {

    private fun storeQuote(
        code: String,
        name: String,
        currentPrice: Double?,
        promoPricePerUnit: Double? = null,
        offerDescription: String? = null
    ) = SupermarketComparison(
        supermarketName = name,
        supermarketCode = code,
        currentPrice = currentPrice,
        formattedCurrentPrice = currentPrice?.let { "HK$ ${String.format("%.2f", it)}" } ?: "暫無報價",
        offerDescription = offerDescription,
        promoPricePerUnit = promoPricePerUnit,
        hasDiscount = !offerDescription.isNullOrBlank() || (promoPricePerUnit != null && currentPrice != null && promoPricePerUnit < currentPrice),
        officialWebUrl = if (code == "WELLCOME") "https://www.wellcome.com.hk/" else "https://www.pns.hk/"
    )

    @Test
    fun `buildWatchFromComparison detects active promo and sets unread alert`() {
        val result = ProductPriceResult(
            itemCode = "ITEM001",
            productName = "維他檸檬茶 250ml x 6包",
            brandName = "維他",
            categoryName = "飲料",
            wellcome = storeQuote(
                code = "WELLCOME",
                name = "惠康",
                currentPrice = 24.0,
                promoPricePerUnit = 19.5,
                offerDescription = "買2件$39"
            ),
            parknshop = storeQuote(
                code = "PARKNSHOP",
                name = "百佳",
                currentPrice = 23.0
            ),
            lowestPrice = 19.5,
            bestSupermarket = "惠康 Wellcome"
        )

        val watch = PriceMonitorEngine.buildWatchFromComparison(
            result = result,
            userId = "user1",
            targetPrice = null,
            searchKeywordOverride = "維他檸檬茶"
        )

        assertTrue(watch.hasActivePromo)
        assertTrue(watch.hasDealAlert)
        assertTrue(watch.isUnreadAlert)
        assertEquals(19.5, watch.lastLowestPrice ?: 0.0, 0.001)
        assertTrue(watch.alertSummary?.contains("惠康：買2件$39") == true)
    }

    @Test
    fun `evaluateWatchAgainstResult triggers notification once for new promo then deduplicates unchanged promo`() {
        val baselineWatch = PriceWatchItem(
            id = "w1",
            userId = "u1",
            itemCode = "TEA1",
            productName = "維他檸檬茶",
            searchKeyword = "維他檸檬茶",
            lastWellcomePrice = 25.0,
            lastParknshopPrice = 24.0,
            lastLowestPrice = 24.0,
            baselinePrice = 24.0
        )

        val promoResult = ProductPriceResult(
            itemCode = "TEA1",
            productName = "維他檸檬茶",
            brandName = "維他",
            categoryName = "飲料",
            wellcome = storeQuote("WELLCOME", "惠康", 25.0),
            parknshop = storeQuote("PARKNSHOP", "百佳", 24.0, promoPricePerUnit = 18.0, offerDescription = "減價特賣$18"),
            lowestPrice = 18.0,
            bestSupermarket = "百佳 PARKnSHOP"
        )

        val firstEval = PriceMonitorEngine.evaluateWatchAgainstResult(baselineWatch, promoResult, 1000L)
        assertTrue(firstEval.shouldNotifyUser)
        assertTrue(firstEval.updatedItem.hasActivePromo)
        assertTrue(firstEval.updatedItem.hasPriceDrop)
        assertTrue(firstEval.updatedItem.isUnreadAlert)
        assertNotNull(firstEval.updatedItem.alertSummary)

        // Same promo and price on subsequent poll should NOT re-notify
        val secondEval = PriceMonitorEngine.evaluateWatchAgainstResult(
            firstEval.updatedItem.copy(isUnreadAlert = false),
            promoResult,
            2000L
        )
        assertFalse(secondEval.shouldNotifyUser)
        assertTrue(secondEval.updatedItem.hasActivePromo)
        assertFalse(secondEval.updatedItem.isUnreadAlert)
    }

    @Test
    fun `evaluateWatchAgainstResult triggers price drop when target price reached without offer text`() {
        val watch = PriceWatchItem(
            id = "w2",
            userId = "u1",
            itemCode = "RICE1",
            productName = "金象米 5公斤",
            searchKeyword = "金象米",
            targetPrice = 65.0,
            lastLowestPrice = 72.0,
            baselinePrice = 72.0
        )

        val droppedResult = ProductPriceResult(
            itemCode = "RICE1",
            productName = "金象米 5公斤",
            brandName = "金象",
            categoryName = "乾貨",
            wellcome = storeQuote("WELLCOME", "惠康", 62.0),
            parknshop = storeQuote("PARKNSHOP", "百佳", 69.0),
            lowestPrice = 62.0,
            bestSupermarket = "惠康 Wellcome"
        )

        val eval = PriceMonitorEngine.evaluateWatchAgainstResult(watch, droppedResult, 5000L)
        assertTrue(eval.shouldNotifyUser)
        assertFalse(eval.updatedItem.hasActivePromo)
        assertTrue(eval.updatedItem.hasPriceDrop)
        assertTrue(eval.updatedItem.alertSummary?.contains("低於目標價 HK$65") == true)
    }

    @Test
    fun `evaluateWatchAgainstResult reports priceDrop with old and new price and chain`() {
        val watch = PriceWatchItem(
            id = "w3",
            userId = "u1",
            itemCode = "MILK1",
            productName = "維他奶豆奶 250ml",
            searchKeyword = "維他奶豆奶",
            lastWellcomePrice = 24.0,
            lastParknshopPrice = 23.0,
            lastLowestPrice = 23.0,
            baselinePrice = 23.0
        )

        val droppedResult = ProductPriceResult(
            itemCode = "MILK1",
            productName = "維他奶豆奶 250ml",
            brandName = "維他",
            categoryName = "飲料",
            wellcome = storeQuote("WELLCOME", "惠康", 20.0),
            parknshop = storeQuote("PARKNSHOP", "百佳", 21.0),
            lowestPrice = 20.0,
            bestSupermarket = "惠康 Wellcome"
        )

        val eval = PriceMonitorEngine.evaluateWatchAgainstResult(watch, droppedResult, 9000L)
        val drop = eval.priceDrop
        assertNotNull(drop)
        assertEquals(23.0, drop!!.oldPrice, 0.001)
        assertEquals(20.0, drop.newPrice, 0.001)
        assertEquals("惠康 Wellcome", drop.chain)

        // 同一個價再查一次，唔再係下跌
        val secondEval = PriceMonitorEngine.evaluateWatchAgainstResult(
            eval.updatedItem,
            droppedResult,
            10000L
        )
        assertEquals(null, secondEval.priceDrop)
    }

    @Test
    fun `matchesListItemName matches keyword or product name bidirectionally`() {
        val watch = PriceWatchItem(
            productName = "維他奶 低糖檸檬茶 250毫升x6",
            searchKeyword = "檸檬茶"
        )
        assertTrue(watch.matchesListItemName("維他檸檬茶"))
        assertTrue(watch.matchesListItemName("檸檬茶"))
        assertFalse(watch.matchesListItemName("Tempo 紙巾"))
    }
}
