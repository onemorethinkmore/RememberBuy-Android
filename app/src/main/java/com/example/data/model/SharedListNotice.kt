package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentSnapshot

// 協作成員退出通知（sharedLists/{id}/notices）：建立者下次開 App 會見到
@Keep
data class SharedListNotice(
    val id: String = "",
    val type: String = "",
    val uid: String = "",
    val name: String = "",
    val createdAt: Timestamp? = null
) {
    companion object {
        fun fromDocument(doc: DocumentSnapshot): SharedListNotice? {
            if (!doc.exists()) return null
            return SharedListNotice(
                id = doc.id,
                type = doc.getString("type") ?: "",
                uid = doc.getString("uid") ?: "",
                name = doc.getString("name") ?: "",
                createdAt = doc.getTimestamp("createdAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            )
        }
    }
}
