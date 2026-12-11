package com.example.data.repository

import com.example.util.BarcodeEncoder
import com.example.util.LoyaltyBarcodeFormat
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * v54.47 動態二維碼：內容係「<卡號>;<即時 epoch millis>」，
 * 分隔符係分號；靜態卡／非 QR 卡維持原本卡號。
 */
class LoyaltyCardDynamicQrTest {

    @Test
    fun dynamicQr_qrCard_contentIsNumberSemicolonMillis() {
        val card = LoyaltyCard(
            name = "外賣自取",
            barcodeValue = "61331049",
            format = LoyaltyBarcodeFormat.QR.name,
            dynamicQr = true
        )
        val content = card.dynamicQrContent(1796962377444L)
        assertEquals("61331049;1796962377444", content)
        // 動態 QR 內容可以生成真 QR
        assertNotNull(BarcodeEncoder.encodeQr(content))
    }

    @Test
    fun dynamicQr_off_staticCardReturnsNumberOnly() {
        val card = LoyaltyCard(
            name = "yuu",
            barcodeValue = "123456789012345",
            format = LoyaltyBarcodeFormat.QR.name,
            dynamicQr = false
        )
        assertEquals("123456789012345", card.dynamicQrContent(1796962377444L))
    }

    @Test
    fun dynamicQr_defaultIsOff() {
        val card = LoyaltyCard(
            name = "易賞錢",
            barcodeValue = "12345678901",
            format = LoyaltyBarcodeFormat.QR.name
        )
        assertFalse(card.dynamicQr)
        assertEquals("12345678901", card.dynamicQrContent(1796962377444L))
    }

    @Test
    fun dynamicQr_onNonQrCard_hasNoEffect() {
        val card = LoyaltyCard(
            name = "百佳",
            barcodeValue = "123456789012",
            format = LoyaltyBarcodeFormat.CODE128.name,
            dynamicQr = true
        )
        assertEquals("123456789012", card.dynamicQrContent(1796962377444L))
    }

    @Test
    fun dynamicQr_numberWithSpaces_isTrimmed() {
        val card = LoyaltyCard(
            name = "外賣自取",
            barcodeValue = " 61331049 ",
            format = LoyaltyBarcodeFormat.QR.name,
            dynamicQr = true
        )
        assertEquals("61331049;1000", card.dynamicQrContent(1000L))
    }

    @Test
    fun dynamicQr_twoRefreshes_produceDifferentContent() {
        val card = LoyaltyCard(
            name = "外賣自取",
            barcodeValue = "61331049",
            format = LoyaltyBarcodeFormat.QR.name,
            dynamicQr = true
        )
        val first = card.dynamicQrContent(1000L)
        val second = card.dynamicQrContent(2000L)
        assertTrue(first != second)
        assertTrue(first.startsWith("61331049;"))
        assertTrue(second.startsWith("61331049;"))
    }
}
