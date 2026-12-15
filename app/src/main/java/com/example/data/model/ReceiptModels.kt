package com.example.data.model

import com.squareup.moshi.JsonClass

/**
 * v54.19 「收據掃描入單」：收據辨識結果＋本地收據記錄。
 *
 * 收據只存喺手機（app filesDir/receipts/），可經 Drive 備份上傳；
 * 呢個版本唔加任何 Firestore collection，唔使改 rules / schema。
 */
@JsonClass(generateAdapter = true)
data class ReceiptLineItem(
    val name: String = "",
    val quantity: Int = 1,
    /** 單價（每件）。睇唔到就 null，由用家喺結果頁補填。 */
    val unitPrice: Double? = null,
    /** 該行總價（quantity × unitPrice）。睇唔到就 null。 */
    val lineTotal: Double? = null,
    /** 收據上該行的原文。 */
    val rawText: String = "",
    /** true = 呢行拆唔晒（名／價錢有唔肯定），結果頁會提示用家覆核。 */
    val needsReview: Boolean = false
) {
    /** 該行應計入合計的金額：有行總價就用佢，否則單價 × 數量。 */
    fun effectiveTotal(): Double? {
        if (lineTotal != null) return lineTotal
        if (unitPrice != null) return unitPrice * quantity.coerceAtLeast(1)
        return null
    }
}

@JsonClass(generateAdapter = true)
data class ScannedReceipt(
    val id: String = "",
    val storeName: String = "",
    /** 收據日期，格式 YYYY-MM-DD；睇唔到就留空。 */
    val dateText: String = "",
    /** 收據總金額；睇唔到就 null（合計由各行加出嚟）。 */
    val total: Double? = null,
    val lines: List<ReceiptLineItem> = emptyList(),
    /** 收據相片檔名（filesDir/receipts/ 入面）；未儲存就 null。 */
    val imageFileName: String? = null,
    val createdAtMillis: Long = 0L,
    /**
     * v54.46：收據分類（例如「食品雜貨」／「日用品」），由用家喺開支統計
     * 手動改。本地 only（ReceiptStore JSON），唔經 Firestore；舊收據
     * 檔案冇呢個欄位，Moshi 會用預設值 ""（未分類），唔會讀唔到。
     */
    val category: String = "",
    /**
     * v54.64：手動輸入開支（Wong 要求喺開支統計自建輸入商品＋價錢，
     * 計入月結總數）。true = 用家手打嘅一筆開支，唔係掃描收據：
     * 冇相、冇逐行明細，[itemName] 係商品／項目名，[total] 係價錢。
     * 同收據存埋同一個 ReceiptStore JSON 目錄，咁月結總數、柱圖、
     * 超市比例、分類統計、每月預算全部用同一個數據來源一齊計，
     * 唔會對唔上數；舊記錄冇呢兩個欄位，預設 false／""，照讀。
     * 收據記錄頁（ReceiptHistory）會濾走手動項，唔當收據顯示。
     */
    val isManual: Boolean = false,
    /** v54.64：手動開支嘅商品／項目名稱；掃描收據留空。 */
    val itemName: String = ""
) {
    /** 各行金額加總（只計有價錢嘅行）；收據本身無總額時用呢個。 */
    fun computedTotal(): Double? {
        var sum = 0.0
        var any = false
        for (line in lines) {
            val t = line.effectiveTotal()
            if (t != null) {
                sum += t
                any = true
            }
        }
        return if (any) sum else null
    }

    fun displayTotal(): Double? = total ?: computedTotal()
}
