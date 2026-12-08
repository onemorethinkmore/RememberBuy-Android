package com.example.data.model

import com.squareup.moshi.JsonClass

/**
 * v54.20 價錢走勢：本地價錢歷史快照。
 *
 * App 本身只查即時價錢，冇歷史數據來源，所以走勢係誠實嘅本地累積：
 * 每次成功查價（手動／自動／背景 worker）就為嗰件追蹤商品記錄一個
 * 快照（當日一個點，價錢有變先更新）。圖表只畫已記錄嘅數據，絕對
 * 唔會捏造或者補填歷史價錢。呢啲記錄只存喺手機（PriceHistoryStore），
 * 唔寫 Firestore，唔使改 rules / schema。
 */
@JsonClass(generateAdapter = true)
data class PriceHistoryPoint(
    val atMillis: Long,
    val wellcomePrice: Double? = null,
    val parknshopPrice: Double? = null,
    val lowestPrice: Double? = null
) {
    /** 嗰日嘅最低價：優先用已計好嘅 lowestPrice，否則取兩間店較平嗰個。 */
    fun effectiveLowest(): Double? =
        lowestPrice ?: listOfNotNull(wellcomePrice, parknshopPrice).minOrNull()
}

/** 價格追蹤卡用嘅走勢摘要：過去 30 日最低價＋迷你走勢線數據。 */
data class PriceTrendSummary(
    val lowest30d: Double? = null,
    /** 由舊到新嘅每日最低價（最多 30 個點），畀卡上面條 sparkline 用。 */
    val sparkPoints: List<Double> = emptyList(),
    val pointCount: Int = 0
) {
    companion object {
        private const val THIRTY_DAYS_MILLIS = 30L * 24 * 60 * 60 * 1000

        fun from(
            points: List<PriceHistoryPoint>,
            nowMillis: Long = System.currentTimeMillis()
        ): PriceTrendSummary {
            if (points.isEmpty()) return PriceTrendSummary()
            val cutoff = nowMillis - THIRTY_DAYS_MILLIS
            val recent = points.filter { it.atMillis >= cutoff }
            val lowest = recent.mapNotNull { it.effectiveLowest() }.minOrNull()
            val spark = recent.mapNotNull { it.effectiveLowest() }.takeLast(30)
            return PriceTrendSummary(
                lowest30d = lowest,
                sparkPoints = spark,
                pointCount = points.size
            )
        }
    }
}
