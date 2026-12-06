package com.example.data.repository

import com.example.base.FirestoreEmulatorTestBase
import com.example.data.model.ShoppingItem
import com.example.data.model.ShoppingList
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

class ShoppingRepositoryRuleTest : FirestoreEmulatorTestBase() {

    @Test
    fun createAndObserveList_authenticatedOwner_succeeds() = runBlocking {
        val aliceUid = signInTestUser(ALICE_EMAIL)
        val repository = ShoppingRepository(firestore)

        val list = ShoppingList(
            name = "Costco Shopping",
            colorHex = "#2E7D32",
            iconName = "cart",
            budget = 1200.0
        )
        val createResult = withTimeout(DEFAULT_TIMEOUT_MS) {
            repository.createList(aliceUid, list)
        }
        assertTrue(createResult.isSuccess)
        val listId = createResult.getOrThrow()
        assertTrue(listId.isNotBlank())

        val lists = withTimeout(DEFAULT_TIMEOUT_MS) {
            repository.observeLists(aliceUid).first { it.any { item -> item.id == listId } }
        }
        val found = lists.first { it.id == listId }
        assertEquals("Costco Shopping", found.name)
    }

    @Test
    fun createAndObserveItem_authenticatedOwner_succeeds() = runBlocking {
        val aliceUid = signInTestUser(ALICE_EMAIL)
        val repository = ShoppingRepository(firestore)

        val item = ShoppingItem(
            listId = "list_123",
            name = "Fresh Milk",
            category = "飲料點心",
            quantity = 2,
            unit = "瓶",
            price = 90.0,
            notes = "低脂"
        )
        val createResult = withTimeout(DEFAULT_TIMEOUT_MS) {
            repository.createItem(aliceUid, item)
        }
        assertTrue(createResult.isSuccess)
        val itemId = createResult.getOrThrow()

        val items = withTimeout(DEFAULT_TIMEOUT_MS) {
            repository.observeItemsForList(aliceUid, "list_123").first { it.any { i -> i.id == itemId } }
        }
        val found = items.first { it.id == itemId }
        assertEquals("Fresh Milk", found.name)
        assertEquals(2, found.quantity)
        assertEquals(false, found.isPurchased)

        val toggleResult = withTimeout(DEFAULT_TIMEOUT_MS) {
            repository.toggleItemPurchased(aliceUid, itemId, true)
        }
        assertTrue(toggleResult.isSuccess)

        val toggledItems = withTimeout(DEFAULT_TIMEOUT_MS) {
            repository.observeItemsForList(aliceUid, "list_123").first { it.any { i -> i.id == itemId && i.isPurchased } }
        }
        val toggledFound = toggledItems.first { it.id == itemId }
        assertEquals(true, toggledFound.isPurchased)

        val updateResult = withTimeout(DEFAULT_TIMEOUT_MS) {
            repository.updateItem(aliceUid, toggledFound.copy(name = "Updated Fresh Milk", isPurchased = true))
        }
        assertTrue(updateResult.isSuccess)

        val updatedItems = withTimeout(DEFAULT_TIMEOUT_MS) {
            repository.observeItemsForList(aliceUid, "list_123").first { it.any { i -> i.id == itemId && i.name == "Updated Fresh Milk" && i.isPurchased } }
        }
        val updatedFound = updatedItems.first { it.id == itemId }
        assertEquals(true, updatedFound.isPurchased)
    }

    @Test
    fun observeLists_unauthenticatedUser_failsWithPermissionDenied() = runBlocking {
        auth.signOut()
        val repository = ShoppingRepository(firestore)

        var caught: Throwable? = null
        try {
            withTimeout(DEFAULT_TIMEOUT_MS) {
                repository.observeLists("some_user_uid").first()
            }
            fail("Expected exception for unauthenticated read")
        } catch (e: Exception) {
            caught = e
        }
        val firestoreException = checkNotNull(caught?.unwrapFirestoreException()) {
            "Expected nested FirebaseFirestoreException, got $caught"
        }
        assertEquals(FirebaseFirestoreException.Code.PERMISSION_DENIED, firestoreException.code)
    }

    private companion object {
        const val ALICE_EMAIL = "alice_test@shopping.app"
        const val DEFAULT_TIMEOUT_MS = 6000L
    }
}
