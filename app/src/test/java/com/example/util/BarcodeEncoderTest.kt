package com.example.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BarcodeEncoderTest {

    @Test
    fun ean13_classicExample_checkDigitAndGuards() {
        // 經典例子 590123412345 → 檢查碼 7
        assertEquals("5901234123457", BarcodeEncoder.ean13FullDigits("590123412345"))
        assertEquals("5901234123457", BarcodeEncoder.ean13FullDigits("5901234123457"))
        // 檢查碼打錯會修正
        assertEquals("5901234123457", BarcodeEncoder.ean13FullDigits("5901234123450"))

        val modules = BarcodeEncoder.encode("590123412345", LoyaltyBarcodeFormat.EAN13)!!
        assertEquals(95, modules.size)
        // 左右護欄 101，中護欄 01010（第 46–50 模組）
        assertTrue(modules[0] && !modules[1] && modules[2])
        assertTrue(modules[92] && !modules[93] && modules[94])
        assertTrue(!modules[45] && modules[46] && !modules[47] && modules[48] && !modules[49])
    }

    @Test
    fun ean13_invalid_returnsNull() {
        assertNull(BarcodeEncoder.encode("12345", LoyaltyBarcodeFormat.EAN13))
        assertNull(BarcodeEncoder.encode("59012341234A", LoyaltyBarcodeFormat.EAN13))
        assertFalse(BarcodeEncoder.isEncodable("123", LoyaltyBarcodeFormat.EAN13))
    }

    @Test
    fun code128_evenDigits_usesCodeC() {
        // Start C + 12/34/56 + checksum 44 + stop = 5×11 + 13 = 68 模組
        val modules = BarcodeEncoder.encode("123456", LoyaltyBarcodeFormat.CODE128)!!
        assertEquals(68, modules.size)
        // Start C 圖案 211232 → 11010011100
        val prefix = modules.take(11).joinToString("") { if (it) "1" else "0" }
        assertEquals("11010011100", prefix)
        // Stop 圖案 2331112 → 1100011101011
        val suffix = modules.takeLast(13).joinToString("") { if (it) "1" else "0" }
        assertEquals("1100011101011", suffix)
    }

    @Test
    fun code128_oddDigits_startBThenCodeC() {
        // Start B + '1' + CodeC + 23/45 + checksum + stop = 6×11 + 13 = 79
        val modules = BarcodeEncoder.encode("12345", LoyaltyBarcodeFormat.CODE128)!!
        assertEquals(79, modules.size)
        // Start B 圖案 211214 → 11010010000
        val prefix = modules.take(11).joinToString("") { if (it) "1" else "0" }
        assertEquals("11010010000", prefix)
    }

    @Test
    fun code128_asciiText() {
        val modules = BarcodeEncoder.encode("ABC", LoyaltyBarcodeFormat.CODE128)!!
        assertEquals(68, modules.size)
        assertTrue(BarcodeEncoder.isEncodable("MB-1234 ab", LoyaltyBarcodeFormat.CODE128))
        assertFalse(BarcodeEncoder.isEncodable("易賞錢", LoyaltyBarcodeFormat.CODE128))
        assertNull(BarcodeEncoder.encode("易賞錢", LoyaltyBarcodeFormat.CODE128))
    }

    @Test
    fun qr_generated_squareWithFinderPatterns() {
        // 一維 encode 唔處理 QR
        assertNull(BarcodeEncoder.encode("123456", LoyaltyBarcodeFormat.QR))
        assertTrue(BarcodeEncoder.isEncodable("anything", LoyaltyBarcodeFormat.QR))

        // 易賞錢式 11 位會員編號
        val modules = BarcodeEncoder.encodeQr("12345678901")!!
        // 正方形、模組數 = 21 + 4×(version-1)
        assertEquals(modules.size, modules[0].size)
        assertEquals(0, (modules.size - 21) % 4)
        // 三個定位圖案（finder pattern）外框黑邊
        val n = modules.size
        for ((ox, oy) in listOf(0 to 0, n - 7 to 0, 0 to n - 7)) {
            for (i in 0..6) {
                assertTrue(modules[oy][ox + i])
                assertTrue(modules[oy + 6][ox + i])
                assertTrue(modules[oy + i][ox])
                assertTrue(modules[oy + i][ox + 6])
            }
            // 中心 3×3 黑
            assertTrue(modules[oy + 3][ox + 3])
            // 分隔白邊（內圈）
            assertFalse(modules[oy + 1][ox + 1])
        }
        // 確定性：同一內容兩次生成一樣
        val again = BarcodeEncoder.encodeQr("12345678901")!!
        assertTrue(modules.indices.all { y -> modules[y].contentEquals(again[y]) })
        // UTF-8 內容都得
        assertTrue(BarcodeEncoder.encodeQr("易賞錢123") != null)
    }

    @Test
    fun qr_blankOrTooLong_returnsNull() {
        assertNull(BarcodeEncoder.encodeQr(""))
        assertNull(BarcodeEncoder.encodeQr("   "))
        assertFalse(BarcodeEncoder.isEncodable("", LoyaltyBarcodeFormat.QR))
        // 超出 QR 容量（容錯 M 上限約 2.3KB）
        assertNull(BarcodeEncoder.encodeQr("A".repeat(5000)))
        assertFalse(BarcodeEncoder.isEncodable("A".repeat(5000), LoyaltyBarcodeFormat.QR))
    }

    @Test
    fun detectFormat() {
        assertEquals(LoyaltyBarcodeFormat.EAN13, BarcodeEncoder.detectFormat("5901234123457"))
        assertEquals(LoyaltyBarcodeFormat.EAN13, BarcodeEncoder.detectFormat("590123412345"))
        assertEquals(LoyaltyBarcodeFormat.CODE128, BarcodeEncoder.detectFormat("12345678"))
        assertEquals(LoyaltyBarcodeFormat.CODE128, BarcodeEncoder.detectFormat("MB1234"))
        assertEquals(
            LoyaltyBarcodeFormat.QR,
            BarcodeEncoder.formatFromScanLabel("QR Code")
        )
        assertEquals(
            LoyaltyBarcodeFormat.EAN13,
            BarcodeEncoder.formatFromScanLabel("EAN-13")
        )
    }
}
