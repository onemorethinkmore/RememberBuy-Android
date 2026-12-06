package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class StorageItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val category: String = "其他",
    val quantity: Int = 1,
    val unit: String = "個",
    val notes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun formatUpdatedDate(isEnglish: Boolean = false): String {
        val ts = updatedAt ?: createdAt ?: return if (isEnglish) "Just now" else "剛剛"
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

    fun toCreateMap(uid: String): Map<String, Any> {
        val map = mutableMapOf<String, Any>(
            "userId" to uid,
            "name" to name.trim().take(100),
            "category" to category.trim().ifBlank { "其他" }.take(50),
            "quantity" to quantity.coerceIn(0, 99999),
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        val cleanUnit = unit.trim().take(20)
        if (cleanUnit.isNotEmpty()) {
            map["unit"] = cleanUnit
        }
        val cleanNotes = notes.trim().take(500)
        if (cleanNotes.isNotEmpty()) {
            map["notes"] = cleanNotes
        }
        return map
    }

    companion object {
        fun fromDocument(doc: DocumentSnapshot): StorageItem? {
            if (!doc.exists()) return null
            val qty = (doc.get("quantity") as? Number)?.toInt() ?: 0
            val itemName = doc.getString("name") ?: ""
            val rawCategory = doc.getString("category") ?: "其他"
            val rawUnit = doc.getString("unit") ?: "個"
            return StorageItem(
                id = doc.id,
                userId = doc.getString("userId") ?: "",
                name = itemName,
                category = com.example.util.Strings.normalizeCategory(rawCategory, itemName),
                quantity = qty.coerceIn(0, 99999),
                unit = com.example.util.Strings.normalizeUnit(rawUnit),
                notes = doc.getString("notes") ?: "",
                createdAt = doc.getTimestamp("createdAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE),
                updatedAt = doc.getTimestamp("updatedAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            )
        }
    }
}
