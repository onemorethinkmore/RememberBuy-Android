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
data class SharedListMember(
    @DocumentId val id: String = "",
    val uid: String = "",
    val displayName: String = "",
    val role: String = "editor",
    @ServerTimestamp val joinedAt: Timestamp? = null
) {
    val isOwner: Boolean
        get() = role == "owner"

    fun toCreateMap(): Map<String, Any> = mapOf(
        "uid" to uid,
        "displayName" to displayName.trim().ifBlank { "協作者" }.take(80),
        "role" to if (role == "owner") "owner" else "editor",
        "joinedAt" to FieldValue.serverTimestamp()
    )

    companion object {
        fun fromDocument(doc: DocumentSnapshot): SharedListMember? {
            if (!doc.exists()) return null
            val uid = doc.getString("uid") ?: doc.id
            if (uid.isBlank()) return null
            return SharedListMember(
                id = doc.id,
                uid = uid,
                displayName = doc.getString("displayName") ?: "協作者",
                role = doc.getString("role") ?: "editor",
                joinedAt = doc.getTimestamp("joinedAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            )
        }
    }
}
