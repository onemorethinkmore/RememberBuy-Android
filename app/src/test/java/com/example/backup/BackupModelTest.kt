package com.example.backup

import com.example.backup.model.ShoppingBackupPayload
import com.example.backup.model.ShoppingItemBackup
import com.example.backup.model.ShoppingListBackup
import com.example.data.model.ShoppingItem
import com.example.data.model.ShoppingList
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BackupModelTest {

    @Test
    fun testSerializationAndDeserialization() {
        val list = ShoppingList(
            id = "list_1",
            userId = "user_123",
            name = "週末採買",
            colorHex = "#006C4C",
            iconName = "cart",
            budget = 500.0
        )
        val item = ShoppingItem(
            id = "item_1",
            userId = "user_123",
            listId = "list_1",
            name = "有機鮮奶",
            category = "飲料零食",
            quantity = 2,
            unit = "瓶",
            price = 28.5,
            isPurchased = true,
            notes = "要全脂",
            expiryDate = com.google.firebase.Timestamp(1700500000L, 0)
        )

        val payload = ShoppingBackupPayload(
            version = 1,
            app = "SmartShoppingList",
            exportedAt = 1700000000000L,
            userId = "user_123",
            userEmail = "zero908@gmail.com",
            totalLists = 1,
            totalItems = 1,
            lists = listOf(ShoppingListBackup.fromShoppingList(list)),
            items = listOf(ShoppingItemBackup.fromShoppingItem(item))
        )

        val moshi = Moshi.Builder().add(KotlinJsonAdapterFactory()).build()
        val adapter = moshi.adapter(ShoppingBackupPayload::class.java)

        val json = adapter.toJson(payload)
        assertNotNull(json)
        assertTrue(json.contains("週末採買"))
        assertTrue(json.contains("有機鮮奶"))

        val deserialized = adapter.fromJson(json)
        assertNotNull(deserialized)
        assertEquals(1, deserialized!!.totalLists)
        assertEquals(1, deserialized.totalItems)
        assertEquals("週末採買", deserialized.lists[0].name)
        assertEquals(500.0, deserialized.lists[0].budget!!, 0.01)
        assertEquals("有機鮮奶", deserialized.items[0].name)
        assertEquals(true, deserialized.items[0].isPurchased)
        assertEquals(2, deserialized.items[0].quantity)
        assertEquals(28.5, deserialized.items[0].price!!, 0.01)
        assertEquals(1700500000L, deserialized.items[0].expiryDateSeconds)
    }

    @Test
    fun testExpiryStatusLogic() {
        val nowMillis = 1_700_000_000_000L
        val dayMillis = 86_400_000L

        val noExpiry = ShoppingItem(name = "鹽")
        assertEquals(com.example.data.model.ExpiryStatus.NONE, noExpiry.expiryStatus(nowMillis))

        val expired = ShoppingItem(
            name = "過期牛奶",
            expiryDate = com.google.firebase.Timestamp((nowMillis - 2 * dayMillis) / 1000, 0)
        )
        assertEquals(com.example.data.model.ExpiryStatus.EXPIRED, expired.expiryStatus(nowMillis))

        val expiringSoon = ShoppingItem(
            name = "鮮奶",
            expiryDate = com.google.firebase.Timestamp((nowMillis + 2 * dayMillis) / 1000, 0)
        )
        assertEquals(com.example.data.model.ExpiryStatus.EXPIRING_SOON, expiringSoon.expiryStatus(nowMillis))

        val normal = ShoppingItem(
            name = "白米",
            expiryDate = com.google.firebase.Timestamp((nowMillis + 10 * dayMillis) / 1000, 0)
        )
        assertEquals(com.example.data.model.ExpiryStatus.NORMAL, normal.expiryStatus(nowMillis))
    }

    @Test
    fun testCreateCleanExcludesOrphanedItems() {
        val activeList = ShoppingList(
            id = "list_active",
            userId = "user_1",
            name = "日常清單"
        )
        val validItem = ShoppingItem(
            id = "item_valid",
            userId = "user_1",
            listId = "list_active",
            name = "鮮奶"
        )
        val orphanedItem = ShoppingItem(
            id = "item_orphan",
            userId = "user_1",
            listId = "deleted_list",
            name = "已刪除清單的舊物品"
        )

        val emptyPayload = ShoppingBackupPayload.createClean(
            userId = "user_1",
            userEmail = null,
            lists = emptyList(),
            items = listOf(orphanedItem)
        )
        assertEquals(0, emptyPayload.totalLists)
        assertEquals(0, emptyPayload.totalItems)
        assertTrue(emptyPayload.items.isEmpty())

        val partialPayload = ShoppingBackupPayload.createClean(
            userId = "user_1",
            userEmail = null,
            lists = listOf(activeList),
            items = listOf(validItem, orphanedItem)
        )
        assertEquals(1, partialPayload.totalLists)
        assertEquals(1, partialPayload.totalItems)
        assertEquals("item_valid", partialPayload.items.single().id)
    }
}
