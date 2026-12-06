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
