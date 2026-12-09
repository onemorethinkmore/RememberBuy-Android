package com.example.util

/**
 * v54.32 會員卡錢包：條碼生成（唔加新 dependency，項目冇 ZXing）。
 *
 * 支援 Code 128（B 集 ASCII 32–126；純數字用 C 集壓縮數字對）
 * 同 EAN-13（12 位自動補檢查碼，13 位驗證／修正檢查碼）。
 * QR 碼生成需要完整 QR 編碼器（Reed-Solomon + 遮罩評估），
 * 未驗證嘅自寫實作好易出掃唔到嘅碼，所以 QR 卡只儲存內容
 * 大字顯示，唔畫假 QR（見 CHANGES-V54.32）。
 *
 * encode() 回傳模組陣列（true = 黑條），唔包靜區（quiet zone），
 * 畫嗰陣要左右各留至少 10 個模組空白。
 */
enum class LoyaltyBarcodeFormat { CODE128, EAN13, QR }

object BarcodeEncoder {

    /** 按內容估計格式：12/13 位純數字 → EAN-13，其餘 → Code 128。 */
    fun detectFormat(value: String): LoyaltyBarcodeFormat {
        val v = value.trim()
        return if ((v.length == 12 || v.length == 13) && v.all { it.isDigit() }) {
            LoyaltyBarcodeFormat.EAN13
        } else {
            LoyaltyBarcodeFormat.CODE128
        }
    }

    /** 掃描器格式標籤 → 錢包格式。 */
    fun formatFromScanLabel(label: String): LoyaltyBarcodeFormat = when (label) {
        "QR Code", "Data Matrix" -> LoyaltyBarcodeFormat.QR
        "EAN-13" -> LoyaltyBarcodeFormat.EAN13
        else -> LoyaltyBarcodeFormat.CODE128
    }

    fun isEncodable(value: String, format: LoyaltyBarcodeFormat): Boolean = when (format) {
        LoyaltyBarcodeFormat.QR -> value.isNotBlank()
        LoyaltyBarcodeFormat.EAN13 -> {
            val v = value.trim()
            (v.length == 12 || v.length == 13) && v.all { it.isDigit() }
        }
        LoyaltyBarcodeFormat.CODE128 -> {
            val v = value.trim()
            v.isNotEmpty() && v.all { it.code in 32..126 }
        }
    }

    /** 回傳模組陣列；QR 或唔合格式回傳 null。 */
    fun encode(value: String, format: LoyaltyBarcodeFormat): BooleanArray? = when (format) {
        LoyaltyBarcodeFormat.QR -> null
        LoyaltyBarcodeFormat.EAN13 -> encodeEan13(value.trim())
        LoyaltyBarcodeFormat.CODE128 -> encodeCode128(value.trim())
    }

    /** EAN-13 完整 13 位（含正確檢查碼）；唔合格式回傳 null。 */
    fun ean13FullDigits(value: String): String? {
        val v = value.trim()
        if ((v.length != 12 && v.length != 13) || !v.all { it.isDigit() }) return null
        val body = v.take(12)
        var sum = 0
        for (i in body.indices) {
            val d = body[i].digitToInt()
            sum += if (i % 2 == 0) d else d * 3
        }
        val check = (10 - sum % 10) % 10
        return body + check
    }

    private fun encodeEan13(value: String): BooleanArray? {
        val digits = ean13FullDigits(value) ?: return null
        val parity = EAN13_PARITY[digits[0].digitToInt()]
        val sb = StringBuilder(95)
        sb.append("101")
        for (i in 1..6) {
            val d = digits[i].digitToInt()
            sb.append(if (parity[i - 1] == 'L') EAN13_L[d] else EAN13_G[d])
        }
        sb.append("01010")
        for (i in 7..12) {
            sb.append(EAN13_R[digits[i].digitToInt()])
        }
        sb.append("101")
        return BooleanArray(sb.length) { sb[it] == '1' }
    }

    private fun encodeCode128(value: String): BooleanArray? {
        if (value.isEmpty() || !value.all { it.code in 32..126 }) return null
        val codes = mutableListOf<Int>()
        val allDigits = value.all { it.isDigit() }
        when {
            allDigits && value.length >= 4 && value.length % 2 == 0 -> {
                codes += START_C
                var i = 0
                while (i < value.length) {
                    codes += value.substring(i, i + 2).toInt()
                    i += 2
                }
            }
            allDigits && value.length >= 5 -> {
                // 奇數位數字：第一個用 B，之後轉 C 壓縮其餘數字對
                codes += START_B
                codes += value[0].code - 32
                codes += CODE_C_FROM_B
                var i = 1
                while (i < value.length) {
                    codes += value.substring(i, i + 2).toInt()
                    i += 2
                }
            }
            else -> {
                codes += START_B
                for (ch in value) codes += ch.code - 32
            }
        }
        var checksum = codes[0]
        for (i in 1 until codes.size) checksum += i * codes[i]
        codes += checksum % 103
        codes += STOP

        val modules = mutableListOf<Boolean>()
        for (code in codes) {
            val pattern = CODE128_PATTERNS[code]
            var bar = true
            for (w in pattern) {
                repeat(w.digitToInt()) { modules += bar }
                bar = !bar
            }
        }
        return BooleanArray(modules.size) { modules[it] }
    }

    private const val START_B = 104
    private const val START_C = 105
    private const val CODE_C_FROM_B = 99
    private const val STOP = 106

    // Code 128 每個值嘅條／空闊度（6 個數字，合共 11 模組；STOP 7 個數字 13 模組）
    private val CODE128_PATTERNS = arrayOf(
        "212222", "222122", "222221", "121223", "121322", "131222", "122213", "122312",
        "132212", "221213", "221312", "231212", "112232", "122132", "122231", "113222",
        "123122", "123221", "223211", "221132", "221231", "213212", "223112", "312131",
        "311222", "321122", "321221", "312212", "322112", "322211", "212123", "212321",
        "232121", "111323", "131123", "131321", "112313", "132113", "132311", "211313",
        "231113", "231311", "112133", "112331", "132131", "113123", "113321", "133121",
        "313121", "211331", "231131", "213113", "213311", "213131", "311123", "311321",
        "331121", "312113", "312311", "332111", "314111", "221411", "431111", "111224",
        "111422", "121124", "121421", "141122", "141221", "112214", "112412", "122114",
        "122411", "142112", "142211", "241211", "221114", "413111", "241112", "134111",
        "111242", "121142", "121241", "114212", "124112", "124211", "411212", "421112",
        "421211", "212141", "214121", "412121", "111143", "111341", "131141", "114113",
        "114311", "411113", "411311", "113141", "114131", "311141", "411131", "211412",
        "211214", "211232", "2331112"
    )

    private val EAN13_L = arrayOf(
        "0001101", "0011001", "0010011", "0111101", "0100011",
        "0110001", "0101111", "0111011", "0110111", "0001011"
    )
    private val EAN13_G = arrayOf(
        "0100111", "0110011", "0011011", "0100001", "0011101",
        "0111001", "0000101", "0010001", "0001001", "0010111"
    )
    private val EAN13_R = arrayOf(
        "1110010", "1100110", "1101100", "1000010", "1011100",
        "1001110", "1010000", "1000100", "1001000", "1110100"
    )
    private val EAN13_PARITY = arrayOf(
        "LLLLLL", "LLGLGG", "LLGGLG", "LLGGGL", "LGLLGG",
        "LGGLLG", "LGGGLL", "LGLGLG", "LGLGGL", "LGGLGL"
    )
}
