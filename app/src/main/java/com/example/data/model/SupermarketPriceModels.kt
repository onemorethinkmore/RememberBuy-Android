package com.example.data.model

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

/**
 * Raw data structures matching Consumer Council's Online Price Watch (格價資訊通) JSON schema
 * URL: https://online-price-watch.consumer.org.hk/opw/opendata/pricewatch.json
 */
@JsonClass(generateAdapter = true)
data class MultiLangText(
    @Json(name = "en") val en: String? = null,
    @Json(name = "zh-Hant") val zhHant: String? = null,
    @Json(name = "zh-Hans") val zhHans: String? = null
) {
    fun getBestText(): String {
        return zhHant?.takeIf { it.isNotBlank() }
            ?: zhHans?.takeIf { it.isNotBlank() }
            ?: en.orEmpty()
    }
}

@JsonClass(generateAdapter = true)
data class SupermarketPriceEntry(
    @Json(name = "supermarketCode") val supermarketCode: String,
    @Json(name = "price") val price: String?
)

@JsonClass(generateAdapter = true)
data class SupermarketOfferEntry(
    @Json(name = "supermarketCode") val supermarketCode: String,
    @Json(name = "en") val en: String? = null,
    @Json(name = "zh-Hant") val zhHant: String? = null,
    @Json(name = "zh-Hans") val zhHans: String? = null
) {
    fun getOfferText(): String {
        return zhHant?.takeIf { it.isNotBlank() }
            ?: zhHans?.takeIf { it.isNotBlank() }
            ?: en.orEmpty()
    }
}

@JsonClass(generateAdapter = true)
data class PriceWatchRawItem(
    @Json(name = "code") val code: String?,
    @Json(name = "brand") val brand: MultiLangText?,
    @Json(name = "name") val name: MultiLangText?,
    @Json(name = "cat1Name") val cat1Name: MultiLangText?,
    @Json(name = "cat2Name") val cat2Name: MultiLangText?,
    @Json(name = "cat3Name") val cat3Name: MultiLangText?,
    @Json(name = "prices") val prices: List<SupermarketPriceEntry> = emptyList(),
    @Json(name = "offers") val offers: List<SupermarketOfferEntry> = emptyList()
)

/**
 * Cleaned and formatted comparison model for Wellcome (惠康) & PARKnSHOP (百佳)
 */
data class SupermarketComparison(
    val supermarketName: String, // "惠康 Wellcome" or "百佳 PARKnSHOP"
    val supermarketCode: String, // "WELLCOME" or "PARKNSHOP"
    val currentPrice: Double?, // 現價 (例如 28.5)
    val formattedCurrentPrice: String, // "HK$ 28.50"
    val offerDescription: String?, // 特價/買2件慳/優惠描述 (例如 "買2件$50.00")
    val promoPricePerUnit: Double?, // 折算特價/優惠均價 (例如 25.0)
    val hasDiscount: Boolean, // 是否有優惠/特價
    val officialWebUrl: String // 惠康/百佳官網直接商品/搜尋頁網址
)

/**
 * v54.21 今日特價一列：消委會 OPW 數據入面，百佳／惠康當日做緊優惠嘅一件貨。
 * 同一件貨兩間超市都做優惠時，會有兩列（chainCode 分別係 PARKNSHOP / WELLCOME）。
 */
data class TodaySpecial(
    val itemCode: String,
    val productName: String,
    val brandName: String,
    val categoryTop: String,   // OPW cat1 第一段，例如「飲品」
    val categoryName: String,  // OPW cat3 細分類
    val chainCode: String,     // "PARKNSHOP" or "WELLCOME"
    val price: Double?,
    val offerText: String,     // 例如「買2件$14.00」
    val searchText: String     // 品牌＋貨名＋分類（搜尋用）
) {
    val chainNameZh: String get() = if (chainCode == "PARKNSHOP") "百佳" else "惠康"
    val displayName: String
        get() = if (brandName.isNotBlank() && !productName.contains(brandName, ignoreCase = true))
            "$brandName $productName" else productName
}

data class ProductImageInfo(
    val imageUrl: String,
    val sourceName: String, // "惠康" or "百佳"
    val sourceCode: String  // "WELLCOME" or "PARKNSHOP"
)

data class ProductPriceResult(
    val itemCode: String,
    val productName: String,
    val brandName: String,
    val categoryName: String,
    val wellcome: SupermarketComparison?,
    val parknshop: SupermarketComparison?,
    val lowestPrice: Double?,
    val bestSupermarket: String?,
    val imageInfo: ProductImageInfo? = null,
    val fallbackImages: List<ProductImageInfo> = emptyList()
)
