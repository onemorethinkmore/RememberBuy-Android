package com.example.data.model

import androidx.annotation.Keep
import com.example.backup.model.ShoppingItemBackup

// 協作清單被解散偵測嘅本機持久化狀態（重開 App 都仲喺度，閂 App 期間被解散都偵測到）
@Keep
data class DissolvedNoticeRecord(
    val listId: String = "",
    val listName: String = "",
    val colorHex: String = "#FF6B4A",
    val iconName: String = "cart",
    val budget: Double? = null,
    val items: List<ShoppingItemBackup> = emptyList(),
    // true = 清單仲喺雲端（已解除未清理），儲存時由雲端複製；舊記錄冇此欄 = false（用本機快取）
    val cloudBacked: Boolean = false
)

@Keep
data class SharedListSnapshotRecord(
    val id: String = "",
    val name: String = "",
    val colorHex: String = "#FF6B4A",
    val iconName: String = "cart",
    val budget: Double? = null
)

@Keep
data class DissolvedStateRecord(
    val notices: List<DissolvedNoticeRecord> = emptyList(),
    val previousShared: List<SharedListSnapshotRecord> = emptyList(),
    val itemsCache: Map<String, List<ShoppingItemBackup>> = emptyMap()
)
