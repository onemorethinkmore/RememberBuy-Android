package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import com.squareup.moshi.JsonClass

@Keep
@IgnoreExtraProperties
data class PriceWatchItem(
    val id: String = "",
    val userId: String = "",
    val itemCode: String = "",
    val productName: String = "",
    val searchKeyword: String = "",
    val targetPrice: Double? = null,
    val notifyOnPromo: Boolean = true,
    val notifyOnPriceDrop: Boolean = true,
    val lastWellcomePrice: Double? = null,
    val lastWellcomeOffer: String? = null,
    val lastParknshopPrice: Double? = null,
    val lastParknshopOffer: String? = null,
    val lastLowestPrice: Double? = null,
    val lastBestStore: String? = null,
    val baselinePrice: Double? = null,
    val hasActivePromo: Boolean = false,
    val hasPriceDrop: Boolean = false,
    val alertSummary: String? = null,
    val lastAlertSignature: String = "",
    val isUnreadAlert: Boolean = false,
    val lastCheckedAtMillis: Long = 0L,
    val lastAlertedAtMillis: Long = 0L,
    val imageUrl: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val hasDealAlert: Boolean
        get() = hasActivePromo || hasPriceDrop

    fun matchesListItemName(listItemName: String): Boolean {
        val cleanItem = listItemName.trim()
        if (cleanItem.length < 2) return false
        val cleanProduct = productName.trim()
        val cleanKeyword = searchKeyword.trim()
        return (cleanKeyword.length >= 2 && (cleanItem.contains(cleanKeyword, ignoreCase = true) || cleanKeyword.contains(cleanItem, ignoreCase = true))) ||
            (cleanProduct.length >= 2 && (cleanItem.contains(cleanProduct, ignoreCase = true) || cleanProduct.contains(cleanItem, ignoreCase = true)))
    }

    fun toCreateMap(uid: String): Map<String, Any> {
        val map = mutableMapOf<String, Any>(
            "userId" to uid,
            "itemCode" to itemCode.trim().take(80),
            "productName" to productName.trim().ifBlank { searchKeyword.trim() }.ifBlank { "商品" }.take(120),
            "searchKeyword" to searchKeyword.trim().ifBlank { productName.trim() }.ifBlank { "商品" }.take(80),
            "notifyOnPromo" to notifyOnPromo,
            "notifyOnPriceDrop" to notifyOnPriceDrop,
            "hasActivePromo" to hasActivePromo,
            "hasPriceDrop" to hasPriceDrop,
            "lastAlertSignature" to lastAlertSignature.take(200),
            "isUnreadAlert" to isUnreadAlert,
            "lastCheckedAtMillis" to lastCheckedAtMillis,
            "lastAlertedAtMillis" to lastAlertedAtMillis,
            "createdAt" to (createdAt ?: FieldValue.serverTimestamp()),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        targetPrice?.takeIf { it >= 0.0 }?.let { map["targetPrice"] = it }
        lastWellcomePrice?.takeIf { it >= 0.0 }?.let { map["lastWellcomePrice"] = it }
        lastWellcomeOffer?.trim()?.takeIf { it.isNotEmpty() }?.let { map["lastWellcomeOffer"] = it.take(200) }
        lastParknshopPrice?.takeIf { it >= 0.0 }?.let { map["lastParknshopPrice"] = it }
        lastParknshopOffer?.trim()?.takeIf { it.isNotEmpty() }?.let { map["lastParknshopOffer"] = it.take(200) }
        lastLowestPrice?.takeIf { it >= 0.0 }?.let { map["lastLowestPrice"] = it }
        lastBestStore?.trim()?.takeIf { it.isNotEmpty() }?.let { map["lastBestStore"] = it.take(60) }
        baselinePrice?.takeIf { it >= 0.0 }?.let { map["baselinePrice"] = it }
        alertSummary?.trim()?.takeIf { it.isNotEmpty() }?.let { map["alertSummary"] = it.take(240) }
        imageUrl?.trim()?.takeIf { it.isNotEmpty() }?.let { map["imageUrl"] = it.take(500) }
        return map
    }

    companion object {
        fun fromDocument(doc: DocumentSnapshot): PriceWatchItem? {
            if (!doc.exists()) return null
            val productName = doc.getString("productName") ?: ""
            val searchKeyword = doc.getString("searchKeyword") ?: productName
            if (productName.isBlank() && searchKeyword.isBlank()) return null
            return PriceWatchItem(
                id = doc.id,
                userId = doc.getString("userId") ?: "",
                itemCode = doc.getString("itemCode") ?: "",
                productName = productName.ifBlank { searchKeyword },
                searchKeyword = searchKeyword.ifBlank { productName },
                targetPrice = doc.getDouble("targetPrice"),
                notifyOnPromo = doc.getBoolean("notifyOnPromo") ?: true,
                notifyOnPriceDrop = doc.getBoolean("notifyOnPriceDrop") ?: true,
                lastWellcomePrice = doc.getDouble("lastWellcomePrice"),
                lastWellcomeOffer = doc.getString("lastWellcomeOffer"),
                lastParknshopPrice = doc.getDouble("lastParknshopPrice"),
                lastParknshopOffer = doc.getString("lastParknshopOffer"),
                lastLowestPrice = doc.getDouble("lastLowestPrice"),
                lastBestStore = doc.getString("lastBestStore"),
                baselinePrice = doc.getDouble("baselinePrice"),
                hasActivePromo = doc.getBoolean("hasActivePromo") ?: false,
                hasPriceDrop = doc.getBoolean("hasPriceDrop") ?: false,
                alertSummary = doc.getString("alertSummary"),
                lastAlertSignature = doc.getString("lastAlertSignature") ?: "",
                isUnreadAlert = doc.getBoolean("isUnreadAlert") ?: false,
                lastCheckedAtMillis = doc.getLong("lastCheckedAtMillis") ?: 0L,
                lastAlertedAtMillis = doc.getLong("lastAlertedAtMillis") ?: 0L,
                imageUrl = doc.getString("imageUrl"),
                createdAt = doc.getTimestamp("createdAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE),
                updatedAt = doc.getTimestamp("updatedAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            )
        }
    }
}

@JsonClass(generateAdapter = true)
data class PriceWatchStorageEntry(
    val id: String,
    val userId: String,
    val itemCode: String = "",
    val productName: String,
    val searchKeyword: String,
    val targetPrice: Double? = null,
    val notifyOnPromo: Boolean = true,
    val notifyOnPriceDrop: Boolean = true,
    val lastWellcomePrice: Double? = null,
    val lastWellcomeOffer: String? = null,
    val lastParknshopPrice: Double? = null,
    val lastParknshopOffer: String? = null,
    val lastLowestPrice: Double? = null,
    val lastBestStore: String? = null,
    val baselinePrice: Double? = null,
    val hasActivePromo: Boolean = false,
    val hasPriceDrop: Boolean = false,
    val alertSummary: String? = null,
    val lastAlertSignature: String = "",
    val isUnreadAlert: Boolean = false,
    val lastCheckedAtMillis: Long = 0L,
    val lastAlertedAtMillis: Long = 0L,
    val imageUrl: String? = null,
    val createdAtSeconds: Long? = null
) {
    fun toPriceWatchItem(): PriceWatchItem = PriceWatchItem(
        id = id,
        userId = userId,
        itemCode = itemCode,
        productName = productName,
        searchKeyword = searchKeyword,
        targetPrice = targetPrice,
        notifyOnPromo = notifyOnPromo,
        notifyOnPriceDrop = notifyOnPriceDrop,
        lastWellcomePrice = lastWellcomePrice,
        lastWellcomeOffer = lastWellcomeOffer,
        lastParknshopPrice = lastParknshopPrice,
        lastParknshopOffer = lastParknshopOffer,
        lastLowestPrice = lastLowestPrice,
        lastBestStore = lastBestStore,
        baselinePrice = baselinePrice,
        hasActivePromo = hasActivePromo,
        hasPriceDrop = hasPriceDrop,
        alertSummary = alertSummary,
        lastAlertSignature = lastAlertSignature,
        isUnreadAlert = isUnreadAlert,
        lastCheckedAtMillis = lastCheckedAtMillis,
        lastAlertedAtMillis = lastAlertedAtMillis,
        imageUrl = imageUrl,
        createdAt = createdAtSeconds?.let { Timestamp(it, 0) }
    )

    companion object {
        fun fromPriceWatchItem(item: PriceWatchItem): PriceWatchStorageEntry = PriceWatchStorageEntry(
            id = item.id,
            userId = item.userId,
            itemCode = item.itemCode,
            productName = item.productName,
            searchKeyword = item.searchKeyword,
            targetPrice = item.targetPrice,
            notifyOnPromo = item.notifyOnPromo,
            notifyOnPriceDrop = item.notifyOnPriceDrop,
            lastWellcomePrice = item.lastWellcomePrice,
            lastWellcomeOffer = item.lastWellcomeOffer,
            lastParknshopPrice = item.lastParknshopPrice,
            lastParknshopOffer = item.lastParknshopOffer,
            lastLowestPrice = item.lastLowestPrice,
            lastBestStore = item.lastBestStore,
            baselinePrice = item.baselinePrice,
            hasActivePromo = item.hasActivePromo,
            hasPriceDrop = item.hasPriceDrop,
            alertSummary = item.alertSummary,
            lastAlertSignature = item.lastAlertSignature,
            isUnreadAlert = item.isUnreadAlert,
            lastCheckedAtMillis = item.lastCheckedAtMillis,
            lastAlertedAtMillis = item.lastAlertedAtMillis,
            imageUrl = item.imageUrl,
            createdAtSeconds = item.createdAt?.seconds
        )
    }
}
