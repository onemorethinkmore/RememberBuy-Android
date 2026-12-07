package com.example.data.repository

import android.content.Context
import android.util.Log
import com.example.R
import com.example.data.OperationType
import com.example.data.handleFirestoreError
import com.example.data.model.PresetItem
import com.example.data.model.PriceWatchItem
import com.example.data.model.SharedListMember
import com.example.data.model.SharedListNotice
import com.example.data.model.ShoppingItem
import com.example.data.model.ShoppingList
import com.example.data.model.StorageItem
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.security.MessageDigest
import java.security.SecureRandom

class ShoppingRepository(private val db: FirebaseFirestore) {

    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    companion object {
        private const val INVITE_DIGITS = "0123456789"
        private val secureRandom = SecureRandom()
        private val INVITE_CODE_REGEX = Regex("^([0-9]{4}|[A-Z0-9]{6,12})$")
        const val MAX_COLLABORATORS = 20
    }

    // 新邀請碼：4 位隨機數字（舊嘅 6–12 位英數字碼仍然有效，join 時兩種格式都接受）
    private fun randomDigitInviteCode(): String =
        buildString(4) {
            repeat(4) {
                append(INVITE_DIGITS[secureRandom.nextInt(INVITE_DIGITS.length)])
            }
        }

    private suspend fun generateUniqueInviteCode(): String {
        repeat(20) {
            val candidate = randomDigitInviteCode()
            val existing = db.collection("listInvites").document(candidate).get().await()
            if (!existing.exists()) return candidate
        }
        throw IllegalStateException("無法產生不重複的邀請碼，請稍後再試")
    }

    // Observe all private shopping lists owned by the user
    fun observeLists(userId: String): Flow<List<ShoppingList>> {
        val listsRef = db.collection("users").document(userId).collection("lists")
        return listsRef.snapshots()
            .map { snapshot ->
                snapshot.documents.mapNotNull { ShoppingList.fromDocument(it) }
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
            }
            .catch { e ->
                if (e is Exception) handleFirestoreError(e, OperationType.LIST, listsRef.path)
                throw e
            }
    }

    // Observe all collaborative shared lists the user is a member of
    fun observeSharedLists(userId: String): Flow<List<ShoppingList>> {
        val sharedRef = db.collection("sharedLists")
        return sharedRef
            .whereArrayContains("memberUids", userId)
            .snapshots()
            .map { snapshot ->
                snapshot.documents.mapNotNull { ShoppingList.fromSharedDocument(it) }
                    .sortedByDescending { it.updatedAt?.seconds ?: it.createdAt?.seconds ?: 0L }
            }
            .catch { e ->
                if (e is Exception) handleFirestoreError(e, OperationType.LIST, sharedRef.path)
                throw e
            }
    }

    // Observe members of a collaborative shared list
    fun observeSharedListMembers(listId: String): Flow<List<SharedListMember>> {
        val membersRef = db.collection("sharedLists").document(listId).collection("members")
        return membersRef.snapshots()
            .map { snapshot ->
                snapshot.documents.mapNotNull { SharedListMember.fromDocument(it) }
                    .sortedWith(
                        compareByDescending<SharedListMember> { it.isOwner }
                            .thenBy { it.joinedAt?.seconds ?: 0L }
                    )
            }
            .catch { e ->
                if (e is Exception) handleFirestoreError(e, OperationType.LIST, membersRef.path)
                throw e
            }
    }

    // Observe items for a specific private list
    fun observeItemsForList(userId: String, listId: String): Flow<List<ShoppingItem>> {
        val itemsRef = db.collection("users").document(userId).collection("items")
        return itemsRef.snapshots()
            .map { snapshot ->
                snapshot.documents.mapNotNull { ShoppingItem.fromDocument(it) }
                    .filter { it.listId == listId }
                    .sortedWith(
                        compareBy<ShoppingItem> { it.isPurchased }
                            .thenByDescending { it.createdAt?.seconds ?: 0L }
                    )
            }
            .catch { e ->
                if (e is Exception) handleFirestoreError(e, OperationType.LIST, itemsRef.path)
                throw e
            }
    }

    // Observe items for a specific collaborative shared list
    fun observeSharedItemsForList(listId: String): Flow<List<ShoppingItem>> {
        val itemsRef = db.collection("sharedLists").document(listId).collection("items")
        return itemsRef.snapshots()
            .map { snapshot ->
                snapshot.documents.mapNotNull { ShoppingItem.fromDocument(it) }
                    .sortedWith(
                        compareBy<ShoppingItem> { it.isPurchased }
                            .thenByDescending { it.createdAt?.seconds ?: 0L }
                    )
            }
            .catch { e ->
                if (e is Exception) handleFirestoreError(e, OperationType.LIST, itemsRef.path)
                throw e
            }
    }

    // Create a new private shopping list
    // 一次過攞晒所有私人＋協作清單嘅商品（俾「按店舖睇商品」頁用）
    suspend fun fetchAllItemsOnce(userId: String, sharedListIds: List<String>): List<ShoppingItem> {
        val result = mutableListOf<ShoppingItem>()
        try {
            val privateSnap = db.collection("users").document(userId).collection("items").get().await()
            result += privateSnap.documents.mapNotNull { ShoppingItem.fromDocument(it) }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w("ShoppingRepo", "fetchAllItemsOnce private failed", e)
        }
        for (listId in sharedListIds) {
            try {
                val snap = db.collection("sharedLists").document(listId).collection("items").get().await()
                result += snap.documents.mapNotNull { ShoppingItem.fromDocument(it) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w("ShoppingRepo", "fetchAllItemsOnce shared $listId failed", e)
            }
        }
        return result
    }

    suspend fun createList(userId: String, list: ShoppingList): Result<String> {
        val listsRef = db.collection("users").document(userId).collection("lists")
        return try {
            val docRef = listsRef.document()
            val payload = list.toCreateMap(userId)
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, listsRef.path)
            Result.failure(e)
        }
    }

    // Create a new collaborative shared list + owner member + invite doc
    suspend fun createSharedList(
        userId: String,
        userName: String,
        list: ShoppingList
    ): Result<String> {
        require(userId.isNotBlank()) { "User ID must not be blank" }
        val sharedRef = db.collection("sharedLists")
        return try {
            val safeName = userName.trim().ifBlank { "建立者" }.take(80)
            val safeListName = list.name.trim().ifBlank { "協作記住買" }.take(100)
            val inviteCode = generateUniqueInviteCode()
            val docRef = sharedRef.document()

            docRef.set(
                list.copy(name = safeListName).toSharedCreateMap(
                    ownerUid = userId,
                    ownerDisplayName = safeName,
                    code = inviteCode
                )
            ).await()

            docRef.collection("members").document(userId)
                .set(
                    SharedListMember(
                        uid = userId,
                        displayName = safeName,
                        role = "owner"
                    ).toCreateMap()
                )
                .await()

            db.collection("listInvites").document(inviteCode)
                .set(
                    mapOf(
                        "listId" to docRef.id,
                        "ownerId" to userId,
                        "listName" to safeListName,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
                .await()

            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, sharedRef.path)
            Result.failure(e)
        }
    }

    // Convert an existing private list (and all its items) into a real-time collaborative list
    suspend fun convertPrivateListToShared(
        userId: String,
        userName: String,
        privateList: ShoppingList,
        items: List<ShoppingItem>
    ): Result<String> {
        require(userId.isNotBlank()) { "User ID must not be blank" }
        require(privateList.id.isNotBlank()) { "List ID must not be blank" }
        val sharedRef = db.collection("sharedLists")
        return try {
            val safeName = userName.trim().ifBlank { "建立者" }.take(80)
            val safeListName = privateList.name.trim().ifBlank { "協作記住買" }.take(100)
            val inviteCode = generateUniqueInviteCode()
            val docRef = sharedRef.document()

            // 1. Create parent shared list document first (required by security rule parent gates)
            docRef.set(
                privateList.copy(name = safeListName).toSharedCreateMap(
                    ownerUid = userId,
                    ownerDisplayName = safeName,
                    code = inviteCode
                )
            ).await()

            // 2. Create owner member + invite doc
            docRef.collection("members").document(userId)
                .set(
                    SharedListMember(
                        uid = userId,
                        displayName = safeName,
                        role = "owner"
                    ).toCreateMap()
                )
                .await()

            db.collection("listInvites").document(inviteCode)
                .set(
                    mapOf(
                        "listId" to docRef.id,
                        "ownerId" to userId,
                        "listName" to safeListName,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
                .await()

            // 3. Copy existing items into shared subcollection in chunks of <= 450
            val sharedItemsCol = docRef.collection("items")
            items.chunked(450).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { item ->
                    val newItemRef = sharedItemsCol.document()
                    batch.set(
                        newItemRef,
                        item.toSharedCreateMap(
                            uid = userId,
                            targetListId = docRef.id,
                            actorName = safeName,
                            forceServerCreatedAt = false
                        )
                    )
                }
                batch.commit().await()
            }

            // 4. Delete old private items and private list document
            val privateItemsCol = db.collection("users").document(userId).collection("items")
            val oldItemsSnap = privateItemsCol.whereEqualTo("listId", privateList.id).get().await()
            oldItemsSnap.documents.chunked(450).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { batch.delete(it.reference) }
                batch.commit().await()
            }
            db.collection("users").document(userId).collection("lists")
                .document(privateList.id).delete().await()

            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, sharedRef.path)
            Result.failure(e)
        }
    }

    // Convert a collaborative shared list back into a single-user private list while preserving items
    suspend fun convertSharedListToPrivate(
        userId: String,
        sharedList: ShoppingList,
        fallbackItems: List<ShoppingItem> = emptyList(),
        dissolve: Boolean = true,
        userName: String = ""
    ): Result<String> {
        require(userId.isNotBlank()) { "User ID must not be blank" }
        require(sharedList.id.isNotBlank()) { "Shared list ID must not be blank" }
        val sharedDocRef = db.collection("sharedLists").document(sharedList.id)
        val privateListsRef = db.collection("users").document(userId).collection("lists")
        val privateItemsRef = db.collection("users").document(userId).collection("items")
        return try {
            val isOwner = sharedList.ownerId == userId
            val subItemsSnap = sharedDocRef.collection("items").get().await()
            val itemsToCopy = subItemsSnap.documents
                .mapNotNull { ShoppingItem.fromDocument(it) }
                .ifEmpty { fallbackItems }

            val newListRef = privateListsRef.document()
            val safeListName = sharedList.name.trim().ifBlank { "日常清單" }.take(100)
            newListRef.set(
                sharedList.copy(name = safeListName).toCreateMap(userId)
            ).await()

            itemsToCopy.chunked(450).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { item ->
                    val newItemRef = privateItemsRef.document()
                    batch.set(
                        newItemRef,
                        item.copy(listId = newListRef.id).toCreateMap(
                            uid = userId,
                            forceServerCreatedAt = true
                        )
                    )
                }
                batch.commit().await()
            }

            // 只複製：協作清單保持不變，只係加入新嘅單人清單
            if (!dissolve) {
                return Result.success(newListRef.id)
            }

            if (isOwner) {
                if (sharedList.inviteCode.isNotBlank()) {
                    runCatching {
                        db.collection("listInvites").document(sharedList.inviteCode).delete().await()
                    }
                }
                if (sharedList.memberUids.size <= 1) {
                    // 冇其他成員：唔使留低俾人儲存副本，直接刪走全部文件
                    subItemsSnap.documents.chunked(450).forEach { chunk ->
                        val batch = db.batch()
                        chunk.forEach { batch.delete(it.reference) }
                        batch.commit().await()
                    }
                    val membersSnap = sharedDocRef.collection("members").get().await()
                    membersSnap.documents.chunked(450).forEach { chunk ->
                        val batch = db.batch()
                        chunk.forEach { batch.delete(it.reference) }
                        batch.commit().await()
                    }
                    sharedDocRef.delete().await()
                } else {
                    // 有其他成員：唔即刻刪，標記已解除並移除自己，商品保留喺雲端
                    // 俾成員下次開 App 時儲存副本；全部成員處理完先由最後一位清理。
                    sharedDocRef.update(
                        mapOf(
                            "status" to "dissolved",
                            "dissolvedAt" to FieldValue.serverTimestamp(),
                            "dissolvedBy" to userId,
                            "memberUids" to FieldValue.arrayRemove(userId),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                    runCatching {
                        sharedDocRef.collection("members").document(userId).delete().await()
                    }
                }
            } else {
                leaveSharedList(userId, sharedList.id, userName, notifyOwner = !sharedList.isDissolved)
            }

            Result.success(newListRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, privateListsRef.path)
            Result.failure(e)
        }
    }

    // Join an existing collaborative shared list via invite code
    suspend fun joinSharedListByCode(
        userId: String,
        userName: String,
        rawCode: String
    ): Result<Pair<String, String>> {
        require(userId.isNotBlank()) { "User ID must not be blank" }
        val code = rawCode.trim().uppercase()
        if (!INVITE_CODE_REGEX.matches(code)) {
            return Result.failure(IllegalArgumentException("邀請碼格式不正確，請輸入 4 位數字或 6 至 12 位英數字"))
        }
        val inviteRef = db.collection("listInvites").document(code)
        return try {
            val inviteDoc = inviteRef.get().await()
            if (!inviteDoc.exists()) {
                return Result.failure(IllegalArgumentException("找不到此邀請碼，請確認是否正確或已被更新"))
            }
            val listId = inviteDoc.getString("listId")?.trim().orEmpty()
            val listName = inviteDoc.getString("listName")?.trim().orEmpty().ifBlank { "協作記住買" }
            if (listId.isBlank()) {
                return Result.failure(IllegalStateException("邀請碼資料異常"))
            }

            val safeName = userName.trim().ifBlank { "協作者" }.take(80)
            val sharedDocRef = db.collection("sharedLists").document(listId)

            sharedDocRef.update(
                mapOf(
                    "memberUids" to FieldValue.arrayUnion(userId),
                    "joinCodeAttempt" to code,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            sharedDocRef.collection("members").document(userId)
                .set(
                    SharedListMember(
                        uid = userId,
                        displayName = safeName,
                        role = "editor"
                    ).toCreateMap()
                )
                .await()

            Result.success(listId to listName)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "sharedLists/join/$code")
            Result.failure(e)
        }
    }

    // Owner regenerates invite code (creates new invite doc, updates shared list, deletes old invite doc)
    suspend fun regenerateInviteCode(
        userId: String,
        listId: String,
        oldCode: String,
        listName: String
    ): Result<String> {
        require(userId.isNotBlank() && listId.isNotBlank())
        val sharedDocRef = db.collection("sharedLists").document(listId)
        return try {
            val newCode = generateUniqueInviteCode()
            val safeListName = listName.trim().ifBlank { "協作記住買" }.take(100)

            db.collection("listInvites").document(newCode)
                .set(
                    mapOf(
                        "listId" to listId,
                        "ownerId" to userId,
                        "listName" to safeListName,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
                .await()

            sharedDocRef.update(
                mapOf(
                    "inviteCode" to newCode,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            if (oldCode.isNotBlank() && oldCode != newCode) {
                runCatching {
                    db.collection("listInvites").document(oldCode).delete().await()
                }
            }

            Result.success(newCode)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, sharedDocRef.path)
            Result.failure(e)
        }
    }

    // Owner removes another collaborator from a shared list
    suspend fun removeMemberFromSharedList(
        listId: String,
        targetUid: String
    ): Result<Unit> {
        require(listId.isNotBlank() && targetUid.isNotBlank())
        val sharedDocRef = db.collection("sharedLists").document(listId)
        return try {
            sharedDocRef.update(
                mapOf(
                    "memberUids" to FieldValue.arrayRemove(targetUid),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            runCatching {
                sharedDocRef.collection("members").document(targetUid).delete().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, sharedDocRef.path)
            Result.failure(e)
        }
    }

    // Non-owner leaves a shared list（notifyOwner 時先寫一條退出通知俾建立者）
    suspend fun leaveSharedList(
        userId: String,
        listId: String,
        userName: String = "",
        notifyOwner: Boolean = true
    ): Result<Unit> {
        require(userId.isNotBlank() && listId.isNotBlank())
        val sharedDocRef = db.collection("sharedLists").document(listId)
        return try {
            if (notifyOwner && userName.isNotBlank()) {
                runCatching {
                    sharedDocRef.collection("notices").document().set(
                        mapOf(
                            "type" to "memberLeft",
                            "uid" to userId,
                            "name" to userName.trim().take(80),
                            "createdAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }
            runCatching {
                sharedDocRef.collection("members").document(userId).delete().await()
            }
            sharedDocRef.update(
                mapOf(
                    "memberUids" to FieldValue.arrayRemove(userId),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, sharedDocRef.path)
            Result.failure(e)
        }
    }

    // 協作清單通知（成員退出 → 建立者）
    suspend fun fetchSharedNotices(listId: String): Result<List<SharedListNotice>> {
        val ref = db.collection("sharedLists").document(listId).collection("notices")
        return try {
            val snap = ref.get().await()
            Result.success(
                snap.documents.mapNotNull { SharedListNotice.fromDocument(it) }
                    .sortedBy { it.createdAt?.seconds ?: 0L }
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, ref.path)
            Result.failure(e)
        }
    }

    suspend fun deleteSharedNotice(listId: String, noticeId: String): Result<Unit> {
        val ref = db.collection("sharedLists").document(listId).collection("notices").document(noticeId)
        return try {
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, ref.path)
            Result.failure(e)
        }
    }

    // 轉存商品嘅固定 ID：sharedId + 來源商品 ID 嘅 SHA-256 前綴，長度固定 43 字，
    // 避免來源 ID 本身好長（反覆轉存／再分享巢狀累積）時超過 rules 128 字上限。
    private fun convertedItemId(sharedId: String, sourceItemId: String): String {
        val digest = java.security.MessageDigest.getInstance("SHA-256")
            .digest("$sharedId|$sourceItemId".toByteArray(Charsets.UTF_8))
        val hex = digest.joinToString("") { "%02x".format(it) }
        return "sc-" + hex.take(40)
    }

    // 用固定 ID 將協作清單內容寫入私人空間（重試／重複儲存都唔會多一份）
    private suspend fun writePrivateCopyDeterministic(
        userId: String,
        sourceListId: String,
        template: ShoppingList,
        items: List<ShoppingItem>
    ): String {
        val privateListsRef = db.collection("users").document(userId).collection("lists")
        val privateItemsRef = db.collection("users").document(userId).collection("items")
        val detListId = "shared-convert-$sourceListId-$userId"
        val safeListName = template.name.trim().ifBlank { "日常清單" }.take(100)
        privateListsRef.document(detListId).set(
            template.copy(name = safeListName).toCreateMap(userId)
        ).await()
        items.chunked(450).forEach { chunk ->
            val batch = db.batch()
            chunk.forEach { item ->
                val detItemId = convertedItemId(
                    sourceListId,
                    item.id.ifBlank { "${item.name}|${item.category}|${item.quantity}" }
                )
                batch.set(
                    privateItemsRef.document(detItemId),
                    item.copy(listId = detListId).toCreateMap(
                        uid = userId,
                        forceServerCreatedAt = true
                    )
                )
            }
            batch.commit().await()
        }
        return detListId
    }

    // 將本機快取嘅已解除清單內容儲存為私人清單（固定 ID，唔重複）
    suspend fun saveCacheCopyAsPrivate(
        userId: String,
        template: ShoppingList,
        items: List<ShoppingItem>
    ): Result<String> {
        return try {
            Result.success(writePrivateCopyDeterministic(userId, template.id, template, items))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "users/$userId/lists")
            Result.failure(e)
        }
    }

    // 成員處理「已解除」嘅協作清單：可選擇先儲存副本（固定 ID），之後移除自己；
    // 如果係最後一位未處理成員，順手清理雲端文件。回傳新私人清單 ID（冇儲存時 null）。
    suspend fun acknowledgeDissolved(
        userId: String,
        sharedList: ShoppingList,
        saveCopy: Boolean
    ): Result<String?> {
        require(userId.isNotBlank() && sharedList.id.isNotBlank())
        val sharedDocRef = db.collection("sharedLists").document(sharedList.id)
        return try {
            var newListId: String? = null
            if (saveCopy) {
                val cloudItems = observeSharedItemsForList(sharedList.id).first()
                newListId = writePrivateCopyDeterministic(userId, sharedList.id, sharedList, cloudItems)
            }
            // 用雲端最新 memberUids 判斷係咪最後一位（本機快照可能過時）
            val freshMembers = (sharedDocRef.get().await().get("memberUids") as? List<*>)
                ?.mapNotNull { it as? String } ?: sharedList.memberUids
            val isLastPending = freshMembers.size <= 1
            if (isLastPending) {
                // 仲係成員嗰陣先有權刪商品；退出之後就冇權，所以次序唔可以調轉
                val itemsSnap = sharedDocRef.collection("items").get().await()
                itemsSnap.documents.chunked(450).forEach { chunk ->
                    val batch = db.batch()
                    chunk.forEach { batch.delete(it.reference) }
                    batch.commit().await()
                }
            }
            leaveSharedList(userId, sharedList.id, notifyOwner = false).getOrThrow()
            if (isLastPending) {
                sharedDocRef.delete().await()
            }
            Result.success(newListId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, sharedDocRef.path)
            Result.failure(e)
        }
    }

    // Update an existing private shopping list
    suspend fun updateList(userId: String, list: ShoppingList): Result<Unit> {
        require(list.id.isNotBlank()) { "List ID must not be blank" }
        val docRef = db.collection("users").document(userId).collection("lists").document(list.id)
        return try {
            val updates = mutableMapOf<String, Any>(
                "name" to list.name.trim().ifBlank { "我的記住買" }.take(100),
                "colorHex" to list.colorHex.take(16),
                "iconName" to list.iconName.take(50),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (list.budget != null && list.budget >= 0.0) {
                updates["budget"] = list.budget
            } else {
                updates["budget"] = FieldValue.delete()
            }
            docRef.update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docRef.path)
            Result.failure(e)
        }
    }

    // Update an existing collaborative shared list metadata
    suspend fun updateSharedList(list: ShoppingList): Result<Unit> {
        require(list.id.isNotBlank()) { "Shared list ID must not be blank" }
        val docRef = db.collection("sharedLists").document(list.id)
        return try {
            val updates = mutableMapOf<String, Any>(
                "name" to list.name.trim().ifBlank { "協作記住買" }.take(100),
                "colorHex" to list.colorHex.take(16),
                "iconName" to list.iconName.take(50),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (list.budget != null && list.budget >= 0.0) {
                updates["budget"] = list.budget
            } else {
                updates["budget"] = FieldValue.delete()
            }
            docRef.update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docRef.path)
            Result.failure(e)
        }
    }

    // Delete a private list and cascade-delete all items belonging to it
    suspend fun deleteList(userId: String, listId: String): Result<Unit> {
        val listDoc = db.collection("users").document(userId).collection("lists").document(listId)
        val itemsRef = db.collection("users").document(userId).collection("items")
        return try {
            val itemsSnap = itemsRef.whereEqualTo("listId", listId).get().await()
            itemsSnap.documents.chunked(450).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { batch.delete(it.reference) }
                batch.commit().await()
            }
            listDoc.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, listDoc.path)
            Result.failure(e)
        }
    }

    // Delete a collaborative shared list (owner only: clean up invite, items, members, then parent list)
    suspend fun deleteSharedList(listId: String, inviteCode: String): Result<Unit> {
        val sharedDocRef = db.collection("sharedLists").document(listId)
        return try {
            if (inviteCode.isNotBlank()) {
                runCatching {
                    db.collection("listInvites").document(inviteCode).delete().await()
                }
            }
            val itemsSnap = sharedDocRef.collection("items").get().await()
            itemsSnap.documents.chunked(450).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { batch.delete(it.reference) }
                batch.commit().await()
            }
            val membersSnap = sharedDocRef.collection("members").get().await()
            membersSnap.documents.chunked(450).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { batch.delete(it.reference) }
                batch.commit().await()
            }
            sharedDocRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, sharedDocRef.path)
            Result.failure(e)
        }
    }

    // Create a new private shopping item
    suspend fun createItem(userId: String, item: ShoppingItem): Result<String> {
        val itemsRef = db.collection("users").document(userId).collection("items")
        return try {
            val docRef = itemsRef.document()
            val payload = item.toCreateMap(userId)
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, itemsRef.path)
            Result.failure(e)
        }
    }

    // Create a new item in a collaborative shared list
    suspend fun createSharedItem(
        userId: String,
        userName: String,
        listId: String,
        item: ShoppingItem
    ): Result<String> {
        val itemsRef = db.collection("sharedLists").document(listId).collection("items")
        return try {
            val docRef = itemsRef.document()
            val payload = item.toSharedCreateMap(
                uid = userId,
                targetListId = listId,
                actorName = userName,
                forceServerCreatedAt = true
            )
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, itemsRef.path)
            Result.failure(e)
        }
    }

    // Update private item details
    suspend fun updateItem(userId: String, item: ShoppingItem): Result<Unit> {
        require(item.id.isNotBlank()) { "Item ID must not be blank" }
        val docRef = db.collection("users").document(userId).collection("items").document(item.id)
        return try {
            val updates = mutableMapOf<String, Any>(
                "name" to item.name.trim().ifBlank { "未命名品項" }.take(100),
                "category" to item.category.take(50),
                "quantity" to item.quantity.coerceIn(1, 99999),
                "unit" to item.unit.trim().take(20),
                "isPurchased" to item.isPurchased,
                "notes" to item.notes.trim().take(500),
                "listId" to item.listId,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (item.price != null && item.price >= 0.0) {
                updates["price"] = item.price
            } else {
                updates["price"] = FieldValue.delete()
            }
            if (item.storeName.isNotBlank()) {
                updates["storeName"] = item.storeName.trim().take(50)
            } else {
                updates["storeName"] = FieldValue.delete()
            }
            if (item.expiryDate != null) {
                updates["expiryDate"] = item.expiryDate
            } else {
                updates["expiryDate"] = FieldValue.delete()
            }
            docRef.update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docRef.path)
            Result.failure(e)
        }
    }

    // Update shared item details
    suspend fun updateSharedItem(
        userId: String,
        userName: String,
        listId: String,
        item: ShoppingItem
    ): Result<Unit> {
        require(listId.isNotBlank() && item.id.isNotBlank()) { "Shared item ID must not be blank" }
        val docRef = db.collection("sharedLists").document(listId).collection("items").document(item.id)
        return try {
            val safeName = userName.trim().ifBlank { "協作者" }.take(80)
            val updates = mutableMapOf<String, Any>(
                "name" to item.name.trim().ifBlank { "未命名品項" }.take(100),
                "category" to item.category.take(50),
                "quantity" to item.quantity.coerceIn(1, 99999),
                "isPurchased" to item.isPurchased,
                "updatedByUid" to userId,
                "updatedByName" to safeName,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (item.unit.isNotBlank()) {
                updates["unit"] = item.unit.trim().take(20)
            } else {
                updates["unit"] = FieldValue.delete()
            }
            if (item.price != null && item.price >= 0.0) {
                updates["price"] = item.price
            } else {
                updates["price"] = FieldValue.delete()
            }
            if (item.notes.isNotBlank()) {
                updates["notes"] = item.notes.trim().take(500)
            } else {
                updates["notes"] = FieldValue.delete()
            }
            if (item.storeName.isNotBlank()) {
                updates["storeName"] = item.storeName.trim().take(50)
            } else {
                updates["storeName"] = FieldValue.delete()
            }
            if (item.expiryDate != null) {
                updates["expiryDate"] = item.expiryDate
            } else {
                updates["expiryDate"] = FieldValue.delete()
            }
            docRef.update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docRef.path)
            Result.failure(e)
        }
    }

    // Toggle purchase status (private)
    suspend fun toggleItemPurchased(userId: String, itemId: String, isPurchased: Boolean): Result<Unit> {
        val docRef = db.collection("users").document(userId).collection("items").document(itemId)
        return try {
            docRef.update(
                mapOf(
                    "isPurchased" to isPurchased,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docRef.path)
            Result.failure(e)
        }
    }

    // Toggle purchase status (shared)
    suspend fun toggleSharedItemPurchased(
        userId: String,
        userName: String,
        listId: String,
        itemId: String,
        isPurchased: Boolean
    ): Result<Unit> {
        val docRef = db.collection("sharedLists").document(listId).collection("items").document(itemId)
        return try {
            val safeName = userName.trim().ifBlank { "協作者" }.take(80)
            docRef.update(
                mapOf(
                    "isPurchased" to isPurchased,
                    "updatedByUid" to userId,
                    "updatedByName" to safeName,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docRef.path)
            Result.failure(e)
        }
    }

    // Delete a single private item
    suspend fun deleteItem(userId: String, itemId: String): Result<Unit> {
        val docRef = db.collection("users").document(userId).collection("items").document(itemId)
        return try {
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docRef.path)
            Result.failure(e)
        }
    }

    // Delete a single shared item
    suspend fun deleteSharedItem(listId: String, itemId: String): Result<Unit> {
        val docRef = db.collection("sharedLists").document(listId).collection("items").document(itemId)
        return try {
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docRef.path)
            Result.failure(e)
        }
    }

    // Observe all household stored items owned by the user
    fun observeStorageItems(userId: String): Flow<List<StorageItem>> {
        val storageRef = db.collection("users").document(userId).collection("storageItems")
        return storageRef.snapshots()
            .map { snapshot ->
                snapshot.documents.mapNotNull { StorageItem.fromDocument(it) }
                    .sortedWith(
                        compareBy<StorageItem> { it.quantity > 0 }
                            .thenByDescending { it.updatedAt?.seconds ?: it.createdAt?.seconds ?: 0L }
                    )
            }
            .catch { e ->
                if (e is Exception) handleFirestoreError(e, OperationType.LIST, storageRef.path)
                throw e
            }
    }

    // Create a new stored item
    suspend fun createStorageItem(userId: String, item: StorageItem): Result<String> {
        require(userId.isNotBlank()) { "User ID must not be blank" }
        val storageRef = db.collection("users").document(userId).collection("storageItems")
        return try {
            val docRef = storageRef.document()
            val payload = item.toCreateMap(userId)
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, storageRef.path)
            Result.failure(e)
        }
    }

    // Update stored item details or quantity
    suspend fun updateStorageItem(userId: String, item: StorageItem): Result<Unit> {
        require(userId.isNotBlank()) { "User ID must not be blank" }
        require(item.id.isNotBlank()) { "Storage item ID must not be blank" }
        val docRef = db.collection("users").document(userId).collection("storageItems").document(item.id)
        return try {
            val cleanName = item.name.trim().take(100)
            val updates = mutableMapOf<String, Any>(
                "name" to cleanName,
                "category" to com.example.util.CategoryCatalog.sanitizeCategory(item.category),
                "quantity" to item.quantity.coerceIn(0, 99999),
                "unit" to item.unit.trim().take(20),
                "notes" to item.notes.trim().take(500),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docRef.path)
            Result.failure(e)
        }
    }

    // Delete a stored item
    suspend fun deleteStorageItem(userId: String, itemId: String): Result<Unit> {
        require(userId.isNotBlank()) { "User ID must not be blank" }
        val docRef = db.collection("users").document(userId).collection("storageItems").document(itemId)
        return try {
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docRef.path)
            Result.failure(e)
        }
    }

    // Retrieve all lists and items accessible to the user (private + collaborative shared lists)
    suspend fun getAllUserData(userId: String): Pair<List<ShoppingList>, List<ShoppingItem>> {
        val listsRef = db.collection("users").document(userId).collection("lists")
        val itemsRef = db.collection("users").document(userId).collection("items")

        val listsSnapshot = listsRef.get().await()
        val itemsSnapshot = itemsRef.get().await()

        val privateLists = listsSnapshot.documents.mapNotNull { ShoppingList.fromDocument(it) }
        val privateItems = itemsSnapshot.documents.mapNotNull { ShoppingItem.fromDocument(it) }

        val sharedLists = mutableListOf<ShoppingList>()
        val sharedItems = mutableListOf<ShoppingItem>()

        try {
            val sharedSnap = db.collection("sharedLists")
                .whereArrayContains("memberUids", userId)
                .get()
                .await()

            for (doc in sharedSnap.documents) {
                val sharedList = ShoppingList.fromSharedDocument(doc) ?: continue
                sharedLists.add(sharedList)
                try {
                    val subItemsSnap = doc.reference.collection("items").get().await()
                    for (itemDoc in subItemsSnap.documents) {
                        ShoppingItem.fromDocument(itemDoc)?.let { item ->
                            sharedItems.add(item.copy(listId = sharedList.id))
                        }
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    handleFirestoreError(e, OperationType.LIST, "${doc.reference.path}/items")
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, "sharedLists")
        }

        val allLists = (privateLists + sharedLists).distinctBy { it.id }
        val validListIds = allLists.map { it.id }.toSet()
        val allItems = (privateItems + sharedItems)
            .distinctBy { it.id }
            .filter { it.listId in validListIds }
        return Pair(allLists, allItems)
    }

    // Retrieve all stored items owned by the user (for backup)
    suspend fun getAllStorageItems(userId: String): List<StorageItem> {
        val storageRef = db.collection("users").document(userId).collection("storageItems")
        val snapshot = storageRef.get().await()
        return snapshot.documents.mapNotNull { StorageItem.fromDocument(it) }
    }

    // Restore lists, items, and storage items from backup safely under strict Firestore security rules
    suspend fun restoreUserData(
        userId: String,
        payload: com.example.backup.model.ShoppingBackupPayload
    ): Result<com.example.backup.model.RestoreSummary> {
        require(userId.isNotBlank()) { "User ID must not be blank" }
        val listsRef = db.collection("users").document(userId).collection("lists")
        val itemsRef = db.collection("users").document(userId).collection("items")
        val storageRef = db.collection("users").document(userId).collection("storageItems")
        val validIdRegex = Regex("^[a-zA-Z0-9_\\-]{1,128}$")

        return try {
            var restoredListCount = 0
            var restoredItemCount = 0
            var restoredStorageCount = 0

            val existingListIds = listsRef.get().await().documents.map { it.id }.toSet()
            val existingItemIds = itemsRef.get().await().documents.map { it.id }.toSet()
            val existingStorageIds = storageRef.get().await().documents.map { it.id }.toSet()

            val listIdMapping = mutableMapOf<String, String>()
            val restoredListIds = mutableSetOf<String>()

            for (listBackup in payload.lists) {
                val list = listBackup.toShoppingList()
                val rawId = list.id.trim()
                val docRef = if (validIdRegex.matches(rawId)) {
                    listsRef.document(rawId)
                } else {
                    listsRef.document()
                }
                if (rawId.isNotBlank()) {
                    listIdMapping[rawId] = docRef.id
                }
                restoredListIds.add(docRef.id)

                val safeName = list.name.trim().ifBlank { "日常清單" }.take(100)
                val safeColor = list.colorHex.trim().ifBlank { "#8B5CF6" }.take(16)
                val safeIcon = list.iconName.trim().ifBlank { "cart" }.take(50)
                val safeBudget = list.budget?.takeIf { it >= 0.0 }

                if (docRef.id in existingListIds) {
                    val updates = mutableMapOf<String, Any>(
                        "name" to safeName,
                        "colorHex" to safeColor,
                        "iconName" to safeIcon,
                        "updatedAt" to FieldValue.serverTimestamp(),
                        "budget" to (safeBudget ?: FieldValue.delete())
                    )
                    docRef.update(updates).await()
                } else {
                    val createData = mutableMapOf<String, Any>(
                        "userId" to userId,
                        "name" to safeName,
                        "colorHex" to safeColor,
                        "iconName" to safeIcon,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                    if (safeBudget != null) {
                        createData["budget"] = safeBudget
                    }
                    docRef.set(createData).await()
                }
                restoredListCount++
            }

            val validTargetListIds = (existingListIds + restoredListIds).toMutableSet()
            var fallbackListId = listIdMapping.values.firstOrNull() ?: existingListIds.firstOrNull()

            // If a legacy backup contains items with no lists and the account currently has no lists,
            // create a default list so the restored items are immediately visible.
            if (payload.items.isNotEmpty() && validTargetListIds.isEmpty()) {
                val fallbackDoc = listsRef.document()
                val createData = mutableMapOf<String, Any>(
                    "userId" to userId,
                    "name" to "日常清單",
                    "colorHex" to "#8B5CF6",
                    "iconName" to "cart",
                    "budget" to 300.0,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                fallbackDoc.set(createData).await()
                fallbackListId = fallbackDoc.id
                validTargetListIds.add(fallbackDoc.id)
                restoredListCount++
            }

            for (itemBackup in payload.items) {
                val item = itemBackup.toShoppingItem()
                val rawItemListId = item.listId.trim()
                val mappedListId = listIdMapping[rawItemListId]
                    ?: rawItemListId.takeIf { it in validTargetListIds }
                    ?: fallbackListId.orEmpty()
                if (mappedListId.isBlank()) continue

                val rawItemId = item.id.trim()
                val docRef = if (validIdRegex.matches(rawItemId)) {
                    itemsRef.document(rawItemId)
                } else {
                    itemsRef.document()
                }

                val safeName = item.name.trim().ifBlank { "未命名品項" }.take(100)
                val safeCategory = com.example.util.CategoryCatalog.sanitizeCategory(item.category)
                val safeQty = item.quantity.coerceIn(1, 99999)
                val safeUnit = item.unit.trim().take(20)
                val safePrice = item.price?.takeIf { it >= 0.0 }
                val safeNotes = item.notes.trim().take(500)

                if (docRef.id in existingItemIds) {
                    val updates = mutableMapOf<String, Any>(
                        "listId" to mappedListId,
                        "name" to safeName,
                        "category" to safeCategory,
                        "quantity" to safeQty,
                        "isPurchased" to item.isPurchased,
                        "updatedAt" to FieldValue.serverTimestamp(),
                        "unit" to if (safeUnit.isNotBlank()) safeUnit else FieldValue.delete(),
                        "price" to (safePrice ?: FieldValue.delete()),
                        "notes" to if (safeNotes.isNotBlank()) safeNotes else FieldValue.delete(),
                        "expiryDate" to (item.expiryDate ?: FieldValue.delete())
                    )
                    docRef.update(updates).await()
                } else {
                    val createData = mutableMapOf<String, Any>(
                        "userId" to userId,
                        "listId" to mappedListId,
                        "name" to safeName,
                        "category" to safeCategory,
                        "quantity" to safeQty,
                        "isPurchased" to item.isPurchased,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                    if (safeUnit.isNotBlank()) createData["unit"] = safeUnit
                    if (safePrice != null) createData["price"] = safePrice
                    if (safeNotes.isNotBlank()) createData["notes"] = safeNotes
                    if (item.expiryDate != null) createData["expiryDate"] = item.expiryDate
                    docRef.set(createData).await()
                }
                restoredItemCount++
            }

            for (storageBackup in payload.storageItems) {
                val storageItem = storageBackup.toStorageItem()
                val rawStorageId = storageItem.id.trim()
                val docRef = if (validIdRegex.matches(rawStorageId)) {
                    storageRef.document(rawStorageId)
                } else {
                    storageRef.document()
                }

                val safeName = storageItem.name.trim().ifBlank { "未命名物品" }.take(100)
                val safeCategory = com.example.util.CategoryCatalog.sanitizeCategory(storageItem.category)
                val safeQty = storageItem.quantity.coerceIn(0, 99999)
                val safeUnit = storageItem.unit.trim().take(20)
                val safeNotes = storageItem.notes.trim().take(500)

                if (docRef.id in existingStorageIds) {
                    val updates = mutableMapOf<String, Any>(
                        "name" to safeName,
                        "category" to safeCategory,
                        "quantity" to safeQty,
                        "updatedAt" to FieldValue.serverTimestamp(),
                        "unit" to if (safeUnit.isNotBlank()) safeUnit else FieldValue.delete(),
                        "notes" to if (safeNotes.isNotBlank()) safeNotes else FieldValue.delete()
                    )
                    docRef.update(updates).await()
                } else {
                    val createData = mutableMapOf<String, Any>(
                        "userId" to userId,
                        "name" to safeName,
                        "category" to safeCategory,
                        "quantity" to safeQty,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                    if (safeUnit.isNotBlank()) createData["unit"] = safeUnit
                    if (safeNotes.isNotBlank()) createData["notes"] = safeNotes
                    docRef.set(createData).await()
                }
                restoredStorageCount++
            }

            Result.success(
                com.example.backup.model.RestoreSummary(
                    listCount = restoredListCount,
                    itemCount = restoredItemCount,
                    storageCount = restoredStorageCount
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, listsRef.path)
            Result.failure(e)
        }
    }

    // Observe price watches for a signed-in user
    fun observePriceWatches(userId: String): Flow<List<PriceWatchItem>> {
        val watchRef = db.collection("users").document(userId).collection("priceWatches")
        return watchRef.snapshots()
            .map { snapshot ->
                snapshot.documents.mapNotNull { PriceWatchItem.fromDocument(it) }
                    .sortedWith(
                        compareByDescending<PriceWatchItem> { it.hasDealAlert }
                            .thenByDescending { it.isUnreadAlert }
                            .thenByDescending { it.createdAt?.seconds ?: 0L }
                    )
            }
            .catch { e ->
                if (e is Exception) handleFirestoreError(e, OperationType.LIST, watchRef.path)
                throw e
            }
    }

    suspend fun createPriceWatch(userId: String, watch: PriceWatchItem): Result<String> {
        val watchRef = db.collection("users").document(userId).collection("priceWatches")
        return try {
            val validIdRegex = Regex("^[a-zA-Z0-9_\\-]+$")
            val docRef = if (watch.id.isNotBlank() && validIdRegex.matches(watch.id)) {
                watchRef.document(watch.id)
            } else {
                watchRef.document()
            }
            docRef.set(watch.toCreateMap(userId)).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, watchRef.path)
            Result.failure(e)
        }
    }

    suspend fun updatePriceWatch(userId: String, watch: PriceWatchItem): Result<Unit> {
        if (watch.id.isBlank()) return Result.failure(IllegalArgumentException("Missing watch id"))
        val docRef = db.collection("users").document(userId).collection("priceWatches").document(watch.id)
        return try {
            val updates = mutableMapOf<String, Any>(
                "itemCode" to watch.itemCode.trim().take(80),
                "productName" to watch.productName.trim().ifBlank { watch.searchKeyword.trim() }.ifBlank { "商品" }.take(120),
                "searchKeyword" to watch.searchKeyword.trim().ifBlank { watch.productName.trim() }.ifBlank { "商品" }.take(80),
                "notifyOnPromo" to watch.notifyOnPromo,
                "notifyOnPriceDrop" to watch.notifyOnPriceDrop,
                "hasActivePromo" to watch.hasActivePromo,
                "hasPriceDrop" to watch.hasPriceDrop,
                "lastAlertSignature" to watch.lastAlertSignature.take(200),
                "isUnreadAlert" to watch.isUnreadAlert,
                "lastCheckedAtMillis" to watch.lastCheckedAtMillis,
                "lastAlertedAtMillis" to watch.lastAlertedAtMillis,
                "updatedAt" to FieldValue.serverTimestamp(),
                "targetPrice" to (watch.targetPrice?.takeIf { it >= 0.0 } ?: FieldValue.delete()),
                "lastWellcomePrice" to (watch.lastWellcomePrice?.takeIf { it >= 0.0 } ?: FieldValue.delete()),
                "lastWellcomeOffer" to (watch.lastWellcomeOffer?.trim()?.takeIf { it.isNotEmpty() }?.take(200) ?: FieldValue.delete()),
                "lastParknshopPrice" to (watch.lastParknshopPrice?.takeIf { it >= 0.0 } ?: FieldValue.delete()),
                "lastParknshopOffer" to (watch.lastParknshopOffer?.trim()?.takeIf { it.isNotEmpty() }?.take(200) ?: FieldValue.delete()),
                "lastLowestPrice" to (watch.lastLowestPrice?.takeIf { it >= 0.0 } ?: FieldValue.delete()),
                "lastBestStore" to (watch.lastBestStore?.trim()?.takeIf { it.isNotEmpty() }?.take(60) ?: FieldValue.delete()),
                "baselinePrice" to (watch.baselinePrice?.takeIf { it >= 0.0 } ?: FieldValue.delete()),
                "alertSummary" to (watch.alertSummary?.trim()?.takeIf { it.isNotEmpty() }?.take(240) ?: FieldValue.delete()),
                "imageUrl" to (watch.imageUrl?.trim()?.takeIf { it.isNotEmpty() }?.take(500) ?: FieldValue.delete())
            )
            docRef.update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docRef.path)
            Result.failure(e)
        }
    }

    // ---- Quick presets: users/{uid}/presetSettings/quickPresets（單一文件，items 為陣列）----
    /** 文件不存在時回傳 success(null)（代表雲端未有備份，應由本機上傳）。 */
    suspend fun loadQuickPresets(userId: String): Result<List<PresetItem>?> {
        val docRef = db.collection("users").document(userId).collection("presetSettings").document("quickPresets")
        return try {
            val snap = docRef.get().await()
            if (!snap.exists()) return Result.success(null)
            val raw = snap.get("items") as? List<*>
                ?: return Result.failure(IllegalStateException("雲端快捷品項格式錯誤：items 不是陣列"))
            if (raw.size > 100) {
                return Result.failure(IllegalStateException("雲端快捷品項超過 100 筆上限"))
            }
            val parsed = raw.mapIndexed { index, element ->
                val m = element as? Map<*, *>
                    ?: return Result.failure(IllegalStateException("雲端快捷品項第 ${index + 1} 筆格式錯誤"))
                val id = (m["id"] as? String)?.trim().orEmpty()
                val name = (m["name"] as? String)?.trim().orEmpty()
                val category = (m["category"] as? String)?.trim().orEmpty()
                val unit = (m["unit"] as? String)?.trim().orEmpty()
                val emoji = (m["emoji"] as? String)?.trim().orEmpty()
                val priceValue = m["estimatedPrice"]
                if ("estimatedPrice" in m && priceValue !is Number) {
                    return Result.failure(IllegalStateException("雲端快捷品項第 ${index + 1} 筆價格格式錯誤"))
                }
                val price = (priceValue as? Number)?.toDouble()
                if (id.isBlank() || id.length > 128 || name.isBlank() || name.length > 100 ||
                    category.length > 50 || unit.length > 20 || emoji.length > 16 ||
                    (price != null && (!price.isFinite() || price < 0.0))) {
                    return Result.failure(IllegalStateException("雲端快捷品項第 ${index + 1} 筆包含無效欄位"))
                }
                PresetItem(
                    id = id,
                    name = name,
                    category = category.ifBlank { "其他" },
                    unit = unit.ifBlank { "個" },
                    estimatedPrice = price,
                    emoji = emoji.ifBlank { "🛒" }
                )
            }
            if (parsed.map { it.id }.distinct().size != parsed.size) {
                return Result.failure(IllegalStateException("雲端快捷品項包含重複 ID"))
            }
            Result.success(parsed)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun saveQuickPresets(userId: String, presets: List<PresetItem>): Result<Unit> {
        val docRef = db.collection("users").document(userId).collection("presetSettings").document("quickPresets")
        return try {
            require(presets.size <= 100) { "快捷品項最多只能有 100 筆" }
            require(presets.all { p ->
                p.id.isNotBlank() && p.id.length <= 128 &&
                    p.name.trim().isNotEmpty() && p.name.trim().length <= 100 &&
                    p.category.length <= 50 && p.unit.length <= 20 && p.emoji.length <= 16 &&
                    (p.estimatedPrice == null || (p.estimatedPrice.isFinite() && p.estimatedPrice >= 0.0))
            }) { "快捷品項包含無效欄位" }
            require(presets.map { it.id }.distinct().size == presets.size) { "快捷品項 ID 不可重複" }
            val items = presets.map { p ->
                val m = mutableMapOf<String, Any>(
                    "id" to p.id,
                    "name" to p.name.trim(),
                    "category" to p.category,
                    "unit" to p.unit,
                    "emoji" to p.emoji
                )
                p.estimatedPrice?.let { m["estimatedPrice"] = it }
                m
            }
            docRef.set(mapOf("items" to items, "updatedAt" to FieldValue.serverTimestamp())).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun deletePriceWatch(userId: String, watchId: String): Result<Unit> {
        if (watchId.isBlank()) return Result.success(Unit)
        val docRef = db.collection("users").document(userId).collection("priceWatches").document(watchId)
        return try {
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docRef.path)
            Result.failure(e)
        }
    }
}
