package com.example.backup.model

import com.example.data.model.ShoppingItem
import com.example.data.model.ShoppingList
import com.example.data.model.StorageItem
import com.squareup.moshi.JsonClass
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@JsonClass(generateAdapter = true)
data class ShoppingListBackup(
    val id: String = "",
    val userId: String = "",
    val name: String = "",
    val colorHex: String = "#006C4C",
    val iconName: String = "cart",
    val budget: Double? = null,
    val createdAtSeconds: Long? = null,
    val updatedAtSeconds: Long? = null
) {
    fun toShoppingList(): ShoppingList {
        return ShoppingList(
            id = id,
            userId = userId,
            name = name,
            colorHex = colorHex,
            iconName = iconName,
            budget = budget,
            createdAt = createdAtSeconds?.let { com.google.firebase.Timestamp(it, 0) },
            updatedAt = updatedAtSeconds?.let { com.google.firebase.Timestamp(it, 0) }
        )
    }

    companion object {
        fun fromShoppingList(list: ShoppingList): ShoppingListBackup {
            return ShoppingListBackup(
                id = list.id,
                userId = list.userId,
                name = list.name,
                colorHex = list.colorHex,
                iconName = list.iconName,
                budget = list.budget,
                createdAtSeconds = list.createdAt?.seconds,
                updatedAtSeconds = list.updatedAt?.seconds
            )
        }
    }
}

@JsonClass(generateAdapter = true)
data class ShoppingItemBackup(
    val id: String = "",
    val userId: String = "",
    val listId: String = "",
    val name: String = "",
    val category: String = "其他",
    val quantity: Int = 1,
    val unit: String = "個",
    val price: Double? = null,
    val isPurchased: Boolean = false,
    val notes: String = "",
    val storeName: String = "",
    val expiryDateSeconds: Long? = null,
    val createdAtSeconds: Long? = null,
    val updatedAtSeconds: Long? = null
) {
    fun toShoppingItem(): ShoppingItem {
        return ShoppingItem(
            id = id,
            userId = userId,
            listId = listId,
            name = name,
            category = com.example.util.Strings.normalizeCategory(category, name),
            quantity = quantity,
            unit = com.example.util.Strings.normalizeUnit(unit),
            price = price,
            isPurchased = isPurchased,
            notes = notes,
            storeName = storeName,
            expiryDate = expiryDateSeconds?.let { com.google.firebase.Timestamp(it, 0) },
            createdAt = createdAtSeconds?.let { com.google.firebase.Timestamp(it, 0) },
            updatedAt = updatedAtSeconds?.let { com.google.firebase.Timestamp(it, 0) }
        )
    }

    companion object {
        fun fromShoppingItem(item: ShoppingItem): ShoppingItemBackup {
            return ShoppingItemBackup(
                id = item.id,
                userId = item.userId,
                listId = item.listId,
                name = item.name,
                category = item.category,
                quantity = item.quantity,
                unit = item.unit,
                price = item.price,
                isPurchased = item.isPurchased,
                notes = item.notes,
                storeName = item.storeName,
                expiryDateSeconds = item.expiryDate?.seconds,
                createdAtSeconds = item.createdAt?.seconds,
                updatedAtSeconds = item.updatedAt?.seconds
            )
        }
    }
}

@JsonClass(generateAdapter = true)
data class StorageItemBackup(
    val id: String = "",
    val userId: String = "",
    val name: String = "",
    val category: String = "其他",
    val quantity: Int = 1,
    val unit: String = "個",
    val notes: String = "",
    val createdAtSeconds: Long? = null,
    val updatedAtSeconds: Long? = null
) {
    fun toStorageItem(): StorageItem {
        return StorageItem(
            id = id,
            userId = userId,
            name = name,
            category = com.example.util.Strings.normalizeCategory(category, name),
            quantity = quantity.coerceIn(0, 99999),
            unit = com.example.util.Strings.normalizeUnit(unit),
            notes = notes,
            createdAt = createdAtSeconds?.let { com.google.firebase.Timestamp(it, 0) },
            updatedAt = updatedAtSeconds?.let { com.google.firebase.Timestamp(it, 0) }
        )
    }

    companion object {
        fun fromStorageItem(item: StorageItem): StorageItemBackup {
            return StorageItemBackup(
                id = item.id,
                userId = item.userId,
                name = item.name,
                category = item.category,
                quantity = item.quantity,
                unit = item.unit,
                notes = item.notes,
                createdAtSeconds = item.createdAt?.seconds,
                updatedAtSeconds = item.updatedAt?.seconds
            )
        }
    }
}

@JsonClass(generateAdapter = true)
data class ShoppingBackupPayload(
    val version: Int = 1,
    val app: String = "SmartShoppingList",
    val exportedAt: Long = System.currentTimeMillis(),
    val exportedAtFormatted: String = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(Date()),
    val userId: String = "",
    val userEmail: String? = null,
    val totalLists: Int = 0,
    val totalItems: Int = 0,
    val lists: List<ShoppingListBackup> = emptyList(),
    val items: List<ShoppingItemBackup> = emptyList(),
    val storageItems: List<StorageItemBackup> = emptyList()
) {
    companion object {
        fun createClean(
            userId: String,
            userEmail: String?,
            lists: List<ShoppingList>,
            items: List<ShoppingItem>,
            storageItems: List<StorageItem> = emptyList(),
            exportedAt: Long = System.currentTimeMillis()
        ): ShoppingBackupPayload {
            val distinctLists = lists.distinctBy { it.id }
            val validListIds = distinctLists.map { it.id }.toSet()
            val validItems = items
                .distinctBy { it.id }
                .filter { it.listId in validListIds }
            val distinctStorage = storageItems.distinctBy { it.id }
            return ShoppingBackupPayload(
                version = 1,
                app = "SmartShoppingList",
                exportedAt = exportedAt,
                userId = userId,
                userEmail = userEmail,
                totalLists = distinctLists.size,
                totalItems = validItems.size,
                lists = distinctLists.map { ShoppingListBackup.fromShoppingList(it) },
                items = validItems.map { ShoppingItemBackup.fromShoppingItem(it) },
                storageItems = distinctStorage.map { StorageItemBackup.fromStorageItem(it) }
            )
        }
    }
}

data class RestoreSummary(
    val listCount: Int,
    val itemCount: Int,
    val storageCount: Int
)
