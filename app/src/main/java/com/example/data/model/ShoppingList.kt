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
data class ShoppingList(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val colorHex: String = "#006C4C",
    val iconName: String = "cart",
    val budget: Double? = null,
    val ownerId: String = "",
    val ownerName: String = "",
    val inviteCode: String = "",
    val memberUids: List<String> = emptyList(),
    val isShared: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
    // 解散流程（v54.7）：建立者解散時標記 dissolved 而唔即刻刪文件，
    // 商品保留喺雲端俾成員儲存副本；舊文件冇呢啲欄位 = active。
    val status: String = "",
    val dissolvedAt: Timestamp? = null,
    val dissolvedBy: String = ""
) {
    val isDissolved: Boolean get() = status == "dissolved"

    fun toCreateMap(uid: String): Map<String, Any> {
        val map = mutableMapOf<String, Any>(
            "userId" to uid,
            "name" to name.trim().ifBlank { "我的記住買" }.take(100),
            "colorHex" to colorHex.take(16),
            "iconName" to iconName.take(50),
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        if (budget != null && budget >= 0.0) {
            map["budget"] = budget
        }
        return map
    }

    fun toSharedCreateMap(
        ownerUid: String,
        ownerDisplayName: String,
        code: String
    ): Map<String, Any> {
        val map = mutableMapOf<String, Any>(
            "ownerId" to ownerUid,
            "ownerName" to ownerDisplayName.trim().ifBlank { "建立者" }.take(80),
            "name" to name.trim().ifBlank { "協作記住買" }.take(100),
            "colorHex" to colorHex.take(16),
            "iconName" to iconName.take(50),
            "inviteCode" to code,
            "memberUids" to listOf(ownerUid),
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        if (budget != null && budget >= 0.0) {
            map["budget"] = budget
        }
        return map
    }

    companion object {
        fun fromDocument(doc: DocumentSnapshot): ShoppingList? {
            if (!doc.exists()) return null
            return ShoppingList(
                id = doc.id,
                userId = doc.getString("userId") ?: "",
                name = doc.getString("name") ?: "",
                colorHex = doc.getString("colorHex") ?: "#006C4C",
                iconName = doc.getString("iconName") ?: "cart",
                budget = doc.getDouble("budget"),
                isShared = false,
                createdAt = doc.getTimestamp("createdAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE),
                updatedAt = doc.getTimestamp("updatedAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            )
        }

        fun fromSharedDocument(doc: DocumentSnapshot): ShoppingList? {
            if (!doc.exists()) return null
            val ownerId = doc.getString("ownerId") ?: ""
            val rawMembers = (doc.get("memberUids") as? List<*>)
                ?.mapNotNull { it as? String }
                ?.filter { it.isNotBlank() }
                ?: emptyList()
            return ShoppingList(
                id = doc.id,
                userId = ownerId,
                name = doc.getString("name") ?: "",
                colorHex = doc.getString("colorHex") ?: "#1F8FEB",
                iconName = doc.getString("iconName") ?: "cart",
                budget = doc.getDouble("budget"),
                ownerId = ownerId,
                ownerName = doc.getString("ownerName") ?: "",
                inviteCode = doc.getString("inviteCode") ?: "",
                memberUids = rawMembers,
                isShared = true,
                createdAt = doc.getTimestamp("createdAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE),
                updatedAt = doc.getTimestamp("updatedAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE),
                status = doc.getString("status") ?: "",
                dissolvedAt = doc.getTimestamp("dissolvedAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE),
                dissolvedBy = doc.getString("dissolvedBy") ?: ""
            )
        }
    }
}
