package com.example.data.model

import androidx.annotation.Keep

// 店舖標籤（名稱＋代表色），商品卡片會用代表色做標籤底色
@Keep
data class StoreTag(
    val name: String = "",
    val colorHex: String = "#868E96"
) {
    companion object {
        val DEFAULTS: List<StoreTag> = listOf(
            StoreTag(name = "百佳", colorHex = "#E31837"),
            StoreTag(name = "惠康", colorHex = "#FF7A00"),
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
