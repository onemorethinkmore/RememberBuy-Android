package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.PropertyName
import com.google.firebase.firestore.ServerTimestamp

enum class ExpiryStatus {
    NONE,
    EXPIRED,
    EXPIRING_SOON,
    NORMAL
}

@Keep
@IgnoreExtraProperties
data class ShoppingItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val listId: String = "",
    val name: String = "",
    val category: String = "其他",
    val quantity: Int = 1,
    val unit: String = "個",
    val price: Double? = null,
    @get:PropertyName("isPurchased")
    @set:PropertyName("isPurchased")
    var isPurchased: Boolean = false,
    val notes: String = "",
    val storeName: String = "",
    val expiryDate: Timestamp? = null,
    val updatedByUid: String = "",
    val updatedByName: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun daysUntilExpiry(nowMillis: Long = System.currentTimeMillis()): Int? {
        val exp = expiryDate ?: return null
        val todayCal = java.util.Calendar.getInstance().apply {
            timeInMillis = nowMillis
            set(java.util.Calendar.HOUR_OF_DAY, 0)
            set(java.util.Calendar.MINUTE, 0)
            set(java.util.Calendar.SECOND, 0)
            set(java.util.Calendar.MILLISECOND, 0)
        }
        val expCal = java.util.Calendar.getInstance().apply {
            time = exp.toDate()
            set(java.util.Calendar.HOUR_OF_DAY, 0)
            set(java.util.Calendar.MINUTE, 0)
            set(java.util.Calendar.SECOND, 0)
            set(java.util.Calendar.MILLISECOND, 0)
        }
        val diffMillis = expCal.timeInMillis - todayCal.timeInMillis
        return kotlin.math.round(diffMillis / 86_400_000.0).toInt()
    }

    fun expiryStatus(nowMillis: Long = System.currentTimeMillis(), warningDays: Int = 3): ExpiryStatus {
        val days = daysUntilExpiry(nowMillis) ?: return ExpiryStatus.NONE
        return when {
            days < 0 -> ExpiryStatus.EXPIRED
            days <= warningDays -> ExpiryStatus.EXPIRING_SOON
            else -> ExpiryStatus.NORMAL
        }
    }

    fun formatExpiryLabel(isEnglish: Boolean = false, nowMillis: Long = System.currentTimeMillis()): String? {
        val exp = expiryDate ?: return null
        val days = daysUntilExpiry(nowMillis) ?: return null
        val date = exp.toDate()
        val nowCal = java.util.Calendar.getInstance().apply { timeInMillis = nowMillis }
        val expCal = java.util.Calendar.getInstance().apply { time = date }
        val sameYear = nowCal.get(java.util.Calendar.YEAR) == expCal.get(java.util.Calendar.YEAR)
        val dateFmt = java.text.SimpleDateFormat(
            if (sameYear) "MM/dd" else "yyyy/MM/dd",
            java.util.Locale.getDefault()
        )
        val dateStr = dateFmt.format(date)

        return when {
            days < 0 -> if (isEnglish) "Expired ($dateStr)" else "已過期 ($dateStr)"
            days == 0 -> if (isEnglish) "Due today ($dateStr)" else "今天到期 ($dateStr)"
            days <= 3 -> if (isEnglish) "Due in ${days}d ($dateStr)" else "剩 ${days} 天到期 ($dateStr)"
            else -> if (isEnglish) "Exp $dateStr" else "到期 $dateStr"
        }
    }

    fun formatCreatedDate(isEnglish: Boolean = false): String {
        val ts = createdAt ?: return if (isEnglish) "Just now" else "剛剛"
        val date = ts.toDate()
        val nowCal = java.util.Calendar.getInstance()
        val itemCal = java.util.Calendar.getInstance().apply { time = date }

        val timeFormat = java.text.SimpleDateFormat("HH:mm", java.util.Locale.getDefault())
        val dateFormat = java.text.SimpleDateFormat("yyyy/MM/dd", java.util.Locale.getDefault())
        val monthDayFormat = if (isEnglish) {
            java.text.SimpleDateFormat("MMM dd HH:mm", java.util.Locale.ENGLISH)
        } else {
            java.text.SimpleDateFormat("MM/dd HH:mm", java.util.Locale.getDefault())
        }

        val isSameYear = nowCal.get(java.util.Calendar.YEAR) == itemCal.get(java.util.Calendar.YEAR)
        val isToday = isSameYear && nowCal.get(java.util.Calendar.DAY_OF_YEAR) == itemCal.get(java.util.Calendar.DAY_OF_YEAR)
        val isYesterday = isSameYear && (nowCal.get(java.util.Calendar.DAY_OF_YEAR) - itemCal.get(java.util.Calendar.DAY_OF_YEAR) == 1)

        return when {
            isToday -> if (isEnglish) "Today ${timeFormat.format(date)}" else "今天 ${timeFormat.format(date)}"
            isYesterday -> if (isEnglish) "Yesterday ${timeFormat.format(date)}" else "昨天 ${timeFormat.format(date)}"
            isSameYear -> monthDayFormat.format(date)
            else -> "${dateFormat.format(date)} ${timeFormat.format(date)}"
        }
    }

    fun toCreateMap(uid: String, forceServerCreatedAt: Boolean = false): Map<String, Any> {
        val nowSeconds = System.currentTimeMillis() / 1000L
        val safeCreatedAt: Any = if (
            forceServerCreatedAt ||
            createdAt == null ||
            createdAt.seconds >= nowSeconds - 5L
        ) {
            FieldValue.serverTimestamp()
        } else {
            createdAt
        }
        val map = mutableMapOf<String, Any>(
            "userId" to uid,
            "listId" to listId,
            "name" to name.trim().ifBlank { "未命名品項" }.take(100),
            "category" to category.take(50),
            "quantity" to quantity.coerceIn(1, 99999),
            "isPurchased" to isPurchased,
            "createdAt" to safeCreatedAt,
            "updatedAt" to FieldValue.serverTimestamp()
        )
        if (unit.isNotBlank()) {
            map["unit"] = unit.trim().take(20)
        }
        if (price != null && price >= 0.0) {
            map["price"] = price
        }
        if (notes.isNotBlank()) {
            map["notes"] = notes.trim().take(500)
        }
        if (storeName.isNotBlank()) {
            map["storeName"] = storeName.trim().take(50)
        }
        if (expiryDate != null) {
            map["expiryDate"] = expiryDate
        }
        return map
    }

    fun toSharedCreateMap(
        uid: String,
        targetListId: String,
        actorName: String,
        forceServerCreatedAt: Boolean = false
    ): Map<String, Any> {
        val nowSeconds = System.currentTimeMillis() / 1000L
        val safeCreatedAt: Any = if (
            forceServerCreatedAt ||
            createdAt == null ||
            createdAt.seconds >= nowSeconds - 5L
        ) {
            FieldValue.serverTimestamp()
        } else {
            createdAt
        }
        val map = mutableMapOf<String, Any>(
            "userId" to uid,
            "listId" to targetListId,
            "name" to name.trim().ifBlank { "未命名品項" }.take(100),
            "category" to category.take(50),
            "quantity" to quantity.coerceIn(1, 99999),
            "isPurchased" to isPurchased,
            "updatedByUid" to uid,
            "updatedByName" to actorName.trim().ifBlank { "協作者" }.take(80),
            "createdAt" to safeCreatedAt,
            "updatedAt" to FieldValue.serverTimestamp()
        )
        if (unit.isNotBlank()) {
            map["unit"] = unit.trim().take(20)
        }
        if (price != null && price >= 0.0) {
            map["price"] = price
        }
        if (notes.isNotBlank()) {
            map["notes"] = notes.trim().take(500)
        }
        if (storeName.isNotBlank()) {
            map["storeName"] = storeName.trim().take(50)
        }
        if (expiryDate != null) {
            map["expiryDate"] = expiryDate
        }
        return map
    }

    companion object {
        fun fromDocument(doc: DocumentSnapshot): ShoppingItem? {
            if (!doc.exists()) return null
            val isPurchasedVal = doc.getBoolean("isPurchased")
                ?: doc.getBoolean("purchased")
                ?: false
            val itemName = doc.getString("name") ?: ""
            val rawCategory = doc.getString("category") ?: "其他"
            val rawUnit = doc.getString("unit") ?: "個"
            return ShoppingItem(
                id = doc.id,
                userId = doc.getString("userId") ?: "",
                listId = doc.getString("listId") ?: "",
                name = itemName,
                category = com.example.util.Strings.normalizeCategory(rawCategory, itemName),
                quantity = (doc.getLong("quantity") ?: 1L).toInt(),
                unit = com.example.util.Strings.normalizeUnit(rawUnit),
                price = doc.getDouble("price"),
                isPurchased = isPurchasedVal,
                notes = doc.getString("notes") ?: "",
                storeName = doc.getString("storeName") ?: "",
                expiryDate = doc.getTimestamp("expiryDate"),
                updatedByUid = doc.getString("updatedByUid") ?: "",
                updatedByName = doc.getString("updatedByName") ?: "",
                createdAt = doc.getTimestamp("createdAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE),
                updatedAt = doc.getTimestamp("updatedAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            )
        }
    }
}
