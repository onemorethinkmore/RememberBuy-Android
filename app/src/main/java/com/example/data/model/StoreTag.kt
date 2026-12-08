package com.example.data.model

import androidx.annotation.Keep

// 店舖標籤（名稱＋代表色），商品卡片會用代表色做標籤底色
@Keep
data class StoreTag(
    val name: String = "",
    val colorHex: String = "#868E96"
) {
    /**
     * v54.24 顯示色：百佳藍底、惠康紅底（Wong 指定）。
     * 舊版預設（百佳 #E31837 紅、惠康 #FF7A00 橙）已存入用戶數據，
     * 顯示時對應改返新牌色；用戶自己揀嘅其他顏色照舊尊重。
     * 唔改寫已存／Firestore 數據。
     */
    fun displayColorHex(): String = when {
        name.trim() == "百佳" && colorHex.trim().equals("#E31837", ignoreCase = true) -> "#005EB8"
        name.trim() == "惠康" && colorHex.trim().equals("#FF7A00", ignoreCase = true) -> "#E31837"
        else -> colorHex
    }

    companion object {
        val DEFAULTS: List<StoreTag> = listOf(
            StoreTag(name = "百佳", colorHex = "#005EB8"),
            StoreTag(name = "惠康", colorHex = "#E31837"),
            StoreTag(name = "優品360", colorHex = "#00A651"),
            StoreTag(name = "759阿信屋", colorHex = "#005BAC"),
            StoreTag(name = "大生", colorHex = "#8B5CF6"),
            StoreTag(name = "佳宝", colorHex = "#E84C8E"),
            StoreTag(name = "真好城", colorHex = "#1F8FEB")
        )

        // 管理頁可揀嘅代表色
        val COLOR_CHOICES: List<String> = listOf(
            "#E31837", "#FF7A00", "#F5A623", "#00A651", "#12B5BC",
            "#005BAC", "#1F8FEB", "#8B5CF6", "#E84C8E", "#868E96"
        )
    }
}
