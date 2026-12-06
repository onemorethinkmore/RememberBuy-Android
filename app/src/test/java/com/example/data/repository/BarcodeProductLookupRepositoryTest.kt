package com.example.data.repository

import com.example.data.model.ProductPriceResult
import com.example.data.model.SupermarketComparison
import com.example.util.CategoryCatalog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BarcodeProductLookupRepositoryTest {

    private fun fakeComparison(storeCode: String, price: Double, url: String): SupermarketComparison {
        return SupermarketComparison(
            supermarketName = if (storeCode == "WELLCOME") "惠康 Wellcome" else "百佳 PARKnSHOP",
            supermarketCode = storeCode,
            currentPrice = price,
            formattedCurrentPrice = "HK$ %.2f".format(price),
            offerDescription = null,
            promoPricePerUnit = null,
            hasDiscount = false,
            officialWebUrl = url
        )
    }

    @Test
    fun normalizeBarcode_trimsWhitespaceAndNewlines() {
        assertEquals("4890008100309", BarcodeProductLookupRepository.normalizeBarcode("  4890008100309\n "))
        assertEquals("https://example.com/item", BarcodeProductLookupRepository.normalizeBarcode("https://example.com/item\r\n"))
    }

    @Test
    fun isNumericRetailBarcode_validatesRetailLengths() {
        assertTrue(BarcodeProductLookupRepository.isNumericRetailBarcode("4890008100309")) // EAN-13
        assertTrue(BarcodeProductLookupRepository.isNumericRetailBarcode("12345678")) // EAN-8
        assertTrue(BarcodeProductLookupRepository.isNumericRetailBarcode("012345678905")) // UPC-A
        assertFalse(BarcodeProductLookupRepository.isNumericRetailBarcode("12345")) // too short
        assertFalse(BarcodeProductLookupRepository.isNumericRetailBarcode("https://wellcome.com.hk"))
    }

    @Test
    fun supermarketRepo_isNumericBarcodeQuery_matchesOnlyRawRetailBarcodes() {
        assertTrue(SupermarketPriceRepository.isNumericBarcodeQuery("4890008100309"))
        assertTrue(SupermarketPriceRepository.isNumericBarcodeQuery(" 12345678 "))
        assertFalse(SupermarketPriceRepository.isNumericBarcodeQuery("維他檸檬茶 250ml"))
        assertFalse(SupermarketPriceRepository.isNumericBarcodeQuery("維他 6"))
    }

    @Test
    fun expandBarcodeCandidates_handlesUpcAndEan13Equivalence() {
        assertEquals(
            listOf("049000028904", "0049000028904"),
            BarcodeProductLookupRepository.expandBarcodeCandidates("049000028904")
        )
        assertEquals(
            listOf("0049000028904", "049000028904"),
            BarcodeProductLookupRepository.expandBarcodeCandidates("0049000028904")
        )
        assertEquals(
            listOf("4890008100309"),
            BarcodeProductLookupRepository.expandBarcodeCandidates("4890008100309")
        )
    }

    @Test
    fun inferCategoryFromHints_mapsExpectedCategories() {
        assertEquals(
            CategoryCatalog.CATEGORY_DRINKS,
            BarcodeProductLookupRepository.inferCategoryFromHints("維他檸檬茶 250ml", listOf("en:beverages"))
        )
        assertEquals(
            CategoryCatalog.CATEGORY_SNACKS,
            BarcodeProductLookupRepository.inferCategoryFromHints("卡樂B 熱浪薯片", listOf("en:snacks"))
        )
        assertEquals(
            CategoryCatalog.CATEGORY_HOUSEHOLD,
            BarcodeProductLookupRepository.inferCategoryFromHints("Tempo 袋裝面紙")
        )
        assertEquals(
            CategoryCatalog.CATEGORY_FROZEN,
            BarcodeProductLookupRepository.inferCategoryFromHints("灣仔碼頭急凍水餃")
        )
        assertEquals(
            CategoryCatalog.CATEGORY_SEAFOOD,
            BarcodeProductLookupRepository.inferCategoryFromHints("挪威三文魚柳")
        )
        assertEquals(
            CategoryCatalog.CATEGORY_CONDIMENTS,
            BarcodeProductLookupRepository.inferCategoryFromHints("李錦記特級鮮味生抽")
        )
        assertEquals(
            CategoryCatalog.CATEGORY_OTHER,
            BarcodeProductLookupRepository.inferCategoryFromHints("Mystery Gadget")
        )
    }

    @Test
    fun inferUnitFromSpec_detectsPackBottleCanBag() {
        assertEquals("排", BarcodeProductLookupRepository.inferUnitFromSpec("250ml x 6", "維他檸檬茶"))
        assertEquals("瓶", BarcodeProductLookupRepository.inferUnitFromSpec("500ml", "蒸餾水"))
        assertEquals("罐", BarcodeProductLookupRepository.inferUnitFromSpec("330ml 罐裝", "可口可樂"))
        assertEquals("包", BarcodeProductLookupRepository.inferUnitFromSpec("200g bag", "薯片"))
        assertEquals("盒", BarcodeProductLookupRepository.inferUnitFromSpec("1盒", "鮮奶"))
        assertEquals("個", BarcodeProductLookupRepository.inferUnitFromSpec("", "蘋果"))
    }

    @Test
    fun buildSearchKeywordAndFallbacks_stripsPackSizesAndBuildsFallbacks() {
        val (primary, fallbacks) = BarcodeProductLookupRepository.buildSearchKeywordAndFallbacks(
            brand = "Vitasoy, 維他",
            productName = "維他檸檬茶 (250ml x 6包)"
        )
        assertTrue(primary.contains("維他檸檬茶"))
        assertFalse(primary.contains("250ml"))
        assertTrue(fallbacks.any { it.contains("Vitasoy") || it.contains("維他檸檬茶") })

        val (lkkPrimary, lkkFallbacks) = BarcodeProductLookupRepository.buildSearchKeywordAndFallbacks(
            brand = "",
            productName = "李錦記 甜豉油 207ML"
        )
        assertEquals("李錦記 甜豉油", lkkPrimary)
        assertTrue(lkkFallbacks.contains("李錦記甜豉油"))
        assertTrue(lkkFallbacks.contains("甜豉油"))
        assertFalse(lkkFallbacks.contains(lkkPrimary))
    }

    @Test
    fun mergeBarcodeAndKeywordResults_prioritizesExactBarcodeThenWellcomeAndDeduplicates() {
        val pnsBarcodeHit = ProductPriceResult(
            itemCode = "P_101",
            productName = "維他檸檬茶 250毫升x6包裝",
            brandName = "維他",
            categoryName = "",
            wellcome = null,
            parknshop = fakeComparison("PARKNSHOP", 22.9, "https://www.pns.hk/p/101"),
            lowestPrice = 22.9,
            bestSupermarket = "百佳"
        )
        val duplicatePnsKeywordHit = pnsBarcodeHit.copy()
        val otherPnsKeywordHit = ProductPriceResult(
            itemCode = "P_103",
            productName = "維他低糖檸檬茶 6包裝",
            brandName = "維他",
            categoryName = "",
            wellcome = null,
            parknshop = fakeComparison("PARKNSHOP", 23.9, "https://www.pns.hk/p/103"),
            lowestPrice = 23.9,
            bestSupermarket = "百佳"
        )
        val wellcomeKeywordHit = ProductPriceResult(
            itemCode = "W_202",
            productName = "維他 檸檬茶 250毫升 6包裝",
            brandName = "維他",
            categoryName = "",
            wellcome = fakeComparison("WELLCOME", 23.5, "https://www.wellcome.com.hk/p/202"),
            parknshop = null,
            lowestPrice = 23.5,
            bestSupermarket = "惠康"
        )

        val merged = BarcodeProductLookupRepository.mergeBarcodeAndKeywordResults(
            barcodeHits = listOf(pnsBarcodeHit),
            keywordHits = listOf(duplicatePnsKeywordHit, otherPnsKeywordHit, wellcomeKeywordHit)
        )

        assertEquals(listOf("P_101", "W_202", "P_103"), merged.map { it.itemCode })
        assertEquals(listOf("P_101"), BarcodeProductLookupRepository.mergeBarcodeAndKeywordResults(listOf(pnsBarcodeHit), emptyList()).map { it.itemCode })
        assertEquals(listOf("W_202"), BarcodeProductLookupRepository.mergeBarcodeAndKeywordResults(emptyList(), listOf(wellcomeKeywordHit)).map { it.itemCode })
    }
}
