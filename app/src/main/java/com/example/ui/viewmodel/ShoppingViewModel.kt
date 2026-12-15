package com.example.ui.viewmodel

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import com.example.backup.BackupPreferences
import com.example.backup.GoogleDriveService
import com.example.backup.LastBackupInfo
import com.example.backup.model.RestoreSummary
import com.example.backup.model.ShoppingBackupPayload
import com.example.backup.model.ShoppingItemBackup
import com.example.backup.model.ShoppingListBackup
import com.example.backup.model.StorageItemBackup
import com.example.data.model.PriceHistoryPoint
import com.example.data.model.PriceWatchItem
import com.example.data.model.ProductPriceResult
import com.example.data.model.SharedListMember
import com.example.data.model.ShoppingItem
import com.example.data.model.ShoppingList
import com.example.data.model.StoreTag
import com.example.data.model.DissolvedNoticeRecord
import com.example.data.model.DissolvedStateRecord
import com.example.data.model.SharedListSnapshotRecord
import com.example.data.model.StorageItem
import com.example.data.model.ChainPrice
import com.example.data.model.CheapestNearbyLine
import com.example.data.model.NearbyBranchOption
import com.example.data.model.ReceiptLineItem
import com.example.data.model.ScannedReceipt
import com.example.data.model.SupermarketChain
import com.example.data.model.SupermarketStore
import com.example.data.model.buildNearbyOptions
import com.example.data.model.cheapestLineFor
import com.example.data.model.effectiveChainPrice
import com.example.data.model.normalizeCheapestName
import com.example.data.repository.LocalShoppingStorage
import com.example.data.repository.PriceHistoryStore
import com.example.data.repository.PriceMonitorEngine
import com.example.data.repository.ProductVisionRecognizer
import com.example.data.repository.ReceiptRecognizer
import com.example.data.repository.ReceiptStore
import com.example.data.repository.RecognizedProductResult
import com.example.data.repository.ShoppingRepository
import com.example.data.repository.LowStockSettings
import com.example.data.repository.LowStockStore
import com.example.data.repository.OpwBackfillUiState
import com.example.data.repository.OpwHistoryBackfill
import com.example.data.repository.StorageExpiryStore
import com.example.data.repository.SupermarketPriceRepository
import com.example.data.repository.SupermarketStoreRepository
import com.example.notifications.PriceAlertNotifier
import com.example.notifications.PriceMonitorScheduler
import com.example.util.ImageUploadHelper
import com.example.util.DeviceLocation
import com.example.util.fetchCurrentDeviceLocation
import com.example.util.hasAnyLocationPermission
import com.example.util.PreparedProductImage
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.auth
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

import com.example.data.model.PresetItem
import com.example.data.model.DEFAULT_PRESETS
import com.example.util.AppLanguage
import com.example.widget.WidgetSnapshotStore
import com.example.util.CategoryCatalog

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

sealed interface ImageScanUiState {
    data object Idle : ImageScanUiState
    data object Compressing : ImageScanUiState
    data object Analyzing : ImageScanUiState
    data class Success(val result: RecognizedProductResult) : ImageScanUiState
    data class Error(val message: String) : ImageScanUiState
}

// v54.19 「收據掃描入單」
sealed interface ReceiptScanUiState {
    data object Idle : ReceiptScanUiState
    data object Compressing : ReceiptScanUiState
    data object Analyzing : ReceiptScanUiState
    data class Success(val receipt: ScannedReceipt) : ReceiptScanUiState
    data class Error(val message: String) : ReceiptScanUiState
}

val CATEGORIES = CategoryCatalog.ALL_CATEGORIES

// v54.58：已加入存貨嘅收據 id（app_settings），防同一張收據入兩次存貨
private const val KEY_RECEIPT_STORAGE_DONE = "receipt_storage_added_ids"

val LIST_COLORS = listOf(
    "#1BCBF2", // 鮮明電光天藍 Vivid Sky Cyan
    "#FF6B4A", // 鮮明珊瑚橘 Vivid Coral
    "#18B26B", // 鮮明翡翠綠 Vivid Emerald
    "#1F8FEB", // 鮮明晴空藍 Vivid Ocean Blue
    "#F08A17", // 鮮明琥珀橘 Vivid Amber
    "#E84C8E", // 鮮明莓果粉 Vivid Berry Pink
    "#8B5CF6"  // 鮮明紫羅蘭 Vivid Violet
)

val LIST_ICONS = listOf(
    "cart" to "🛒 購物車",
    "food" to "🍎 生鮮食材",
    "home" to "🏠 居家日用",
    "costco" to "📦 大宗採購",
    "party" to "🎉 聚會派對",
    "pet" to "🐾 寵物用品"
)

class ShoppingViewModel(
    private val repository: ShoppingRepository,
    val currentUserId: String,
    private val localStore: LocalShoppingStorage? = null,
    val isGuestMode: Boolean = false
) : ViewModel() {

    private val _selectedListId = MutableStateFlow<String?>(null)
    val selectedListId = _selectedListId.asStateFlow()

    private val _selectedCategory = MutableStateFlow("全部")
    val selectedCategory = _selectedCategory.asStateFlow()

    // Filter status: null = 全部, false = 待購買, true = 已購買
    private val _filterPurchased = MutableStateFlow<Boolean?>(null)
    val filterPurchased = _filterPurchased.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery = _searchQuery.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage = _errorMessage.asStateFlow()

    private val visionRecognizer = ProductVisionRecognizer()

    private val _imageScanState = MutableStateFlow<ImageScanUiState>(ImageScanUiState.Idle)
    val imageScanState = _imageScanState.asStateFlow()

    private val _lastImageCompressionInfo = MutableStateFlow<String?>(null)
    val lastImageCompressionInfo = _lastImageCompressionInfo.asStateFlow()

    fun warmUpImageSearch(context: Context) {
        val appCtx = context.applicationContext ?: context
        viewModelScope.launch(Dispatchers.IO) {
            coroutineScope {
                launch { visionRecognizer.prewarm(appCtx) }
                launch { runCatching { SupermarketPriceRepository(appCtx).warmUp() } }
            }
        }
    }

    fun analyzeImageUri(
        context: Context,
        uri: Uri,
        onReadFailure: () -> Unit
    ) {
        val appCtx = context.applicationContext ?: context
        viewModelScope.launch {
            _imageScanState.value = ImageScanUiState.Compressing
            // Warm up supermarket catalog & Wellcome params independently without blocking Gemini start
            launch(Dispatchers.IO) {
                runCatching { SupermarketPriceRepository(appCtx).warmUp() }
            }
            try {
                val prepared = withContext(Dispatchers.IO) {
                    coroutineScope {
                        val compressDeferred = async {
                            ImageUploadHelper.prepareCompressedImageForAi(appCtx, uri)
                        }
                        val prewarmDeferred = async { visionRecognizer.prewarm(appCtx) }
                        val preparedImg = compressDeferred.await()
                        prewarmDeferred.await()
                        preparedImg
                    }
                }
                if (prepared == null) {
                    _imageScanState.value = ImageScanUiState.Idle
                    onReadFailure()
                    return@launch
                }
                runProductRecognition(prepared, appCtx)
            } catch (e: CancellationException) {
                _imageScanState.value = ImageScanUiState.Idle
                throw e
            } catch (e: Exception) {
                _imageScanState.value = ImageScanUiState.Error(
                    e.localizedMessage ?: "圖片分析發生錯誤，請再試一次。"
                )
            }
        }
    }

    fun analyzeProductImage(bitmap: Bitmap) {
        viewModelScope.launch {
            _imageScanState.value = ImageScanUiState.Compressing
            val prepared = withContext(Dispatchers.Default) {
                ImageUploadHelper.prepareCompressedBitmapForAi(bitmap)
            }
            runProductRecognition(prepared, contextOverride = null)
        }
    }

    fun analyzeProductImage(preparedImage: PreparedProductImage) {
        viewModelScope.launch {
            runProductRecognition(preparedImage, contextOverride = null)
        }
    }

    private suspend fun runProductRecognition(
        preparedImage: PreparedProductImage,
        contextOverride: Context?
    ) {
        _lastImageCompressionInfo.value = preparedImage.debugSummary
        _imageScanState.value = ImageScanUiState.Analyzing
        try {
            val result = visionRecognizer.recognizeProduct(preparedImage, contextOverride)
            result.onSuccess { recognized ->
                if (recognized.isRecognizable && contextOverride != null && recognized.searchKeyword.isNotBlank()) {
                    // Kick off supermarket search immediately so SupermarketPriceDialog attaches to the in-flight request
                    viewModelScope.launch(Dispatchers.IO) {
                        runCatching {
                            SupermarketPriceRepository(contextOverride).searchPricesWithFallbacks(
                                primaryQuery = recognized.searchKeyword,
                                fallbackQueries = recognized.fallbackKeywords
                            )
                        }
                    }
                }
                _imageScanState.value = ImageScanUiState.Success(recognized)
            }.onFailure { err ->
                _imageScanState.value = ImageScanUiState.Error(
                    err.localizedMessage ?: "無法辨識上載的商品圖片，請再試一次。"
                )
            }
        } catch (e: CancellationException) {
            _imageScanState.value = ImageScanUiState.Idle
            throw e
        } catch (e: Exception) {
            _imageScanState.value = ImageScanUiState.Error(
                e.localizedMessage ?: "圖片分析發生錯誤，請再試一次。"
            )
        }
    }

    fun clearImageScanState() {
        _imageScanState.value = ImageScanUiState.Idle
    }

    // ==================== Receipt Scan 收據掃描入單 (v54.19) ====================
    // 收據只存喺手機（ReceiptStore）＋可選 Drive 備份；唔寫 Firestore，
    // 所以唔使改 schema / rules。辨識用同產品搜尋一樣嘅 Gemini 管道。
    private val receiptRecognizer = ReceiptRecognizer()

    private val _receiptScanState = MutableStateFlow<ReceiptScanUiState>(ReceiptScanUiState.Idle)
    val receiptScanState = _receiptScanState.asStateFlow()

    private val _receiptHistory = MutableStateFlow<List<ScannedReceipt>>(emptyList())
    val receiptHistory = _receiptHistory.asStateFlow()

    fun warmUpReceiptScan(context: Context) {
        val appCtx = context.applicationContext ?: context
        viewModelScope.launch(Dispatchers.IO) {
            runCatching { receiptRecognizer.prewarm(appCtx) }
        }
    }

    fun clearReceiptScanState() {
        _receiptScanState.value = ReceiptScanUiState.Idle
    }

    fun analyzeReceiptUri(
        context: Context,
        uri: Uri,
        onReadFailure: () -> Unit
    ) {
        val appCtx = context.applicationContext ?: context
        viewModelScope.launch {
            _receiptScanState.value = ReceiptScanUiState.Compressing
            try {
                val prepared = withContext(Dispatchers.IO) {
                    coroutineScope {
                        val compressDeferred = async {
                            ImageUploadHelper.prepareCompressedImageForAi(appCtx, uri)
                        }
                        val prewarmDeferred = async { receiptRecognizer.prewarm(appCtx) }
                        val preparedImg = compressDeferred.await()
                        prewarmDeferred.await()
                        preparedImg
                    }
                }
                if (prepared == null) {
                    _receiptScanState.value = ReceiptScanUiState.Idle
                    onReadFailure()
                    return@launch
                }
                _receiptScanState.value = ReceiptScanUiState.Analyzing
                val result = receiptRecognizer.recognizeReceipt(prepared, appCtx)
                result.onSuccess { receipt ->
                    // 原相存入 receipts 目錄，等 PDF／分享／儲存到手機用
                    val imageFileName = withContext(Dispatchers.IO) {
                        ReceiptStore(appCtx).saveImageFromUri(uri, receipt.id)
                    }
                    _receiptScanState.value =
                        ReceiptScanUiState.Success(receipt.copy(imageFileName = imageFileName))
                }.onFailure { err ->
                    _receiptScanState.value = ReceiptScanUiState.Error(
                        err.localizedMessage ?: "收據辨識失敗，請再試一次。"
                    )
                }
            } catch (e: CancellationException) {
                _receiptScanState.value = ReceiptScanUiState.Idle
                throw e
            } catch (e: Exception) {
                _receiptScanState.value = ReceiptScanUiState.Error(
                    e.localizedMessage ?: "收據分析發生錯誤，請再試一次。"
                )
            }
        }
    }

    /**
     * 將收據行加入而家揀緊嘅清單，價錢記錄為實付價錢。
     * 同名未買項目唔會重複加入 —— 會更新佢嘅價錢（合併）。
     * 同一張收據入面重複嘅名會先合併做一行先加入。
     */
    fun addReceiptItemsToCurrentList(
        lines: List<ReceiptLineItem>,
        storeName: String,
        onFinished: (added: Int, updated: Int) -> Unit
    ) {
        val listId = _selectedListId.value
        if (listId == null) {
            _errorMessage.value = "請先建立至少一個清單，才能新增商品項目"
            onFinished(0, 0)
            return
        }
        // 同名行先合併（數量相加，價錢用第一個有價錢嘅）
        val mergedLines = lines.filter { it.name.isNotBlank() }
            .groupBy { it.name.trim().lowercase() }
            .values.map { group ->
                val first = group.first()
                val totalQty = group.sumOf { it.quantity.coerceAtLeast(1) }
                val unitPrice = group.firstNotNullOfOrNull { it.unitPrice }
                    ?: group.firstNotNullOfOrNull { it.lineTotal }?.let { it / totalQty }
                val lineTotal = group.sumOf { it.effectiveTotal() ?: 0.0 }
                    .takeIf { group.any { line -> line.effectiveTotal() != null } }
                first.copy(quantity = totalQty, unitPrice = unitPrice, lineTotal = lineTotal)
            }
        if (mergedLines.isEmpty()) {
            onFinished(0, 0)
            return
        }
        val currentItems = (rawItemsState.value as? UiState.Success)?.data.orEmpty()
        viewModelScope.launch {
            var added = 0
            var updated = 0
            for (line in mergedLines) {
                val unitPrice = line.unitPrice
                    ?: line.lineTotal?.let { it / line.quantity.coerceAtLeast(1) }
                val normalized = line.name.trim().lowercase()
                val existing = currentItems.firstOrNull {
                    !it.isPurchased && it.name.trim().lowercase() == normalized
                }
                if (existing != null) {
                    // 已經喺清單上面：有價錢就更新價錢，冇價錢就唔郁（唔重複加）
                    if (unitPrice != null) {
                        updateItem(existing.copy(price = unitPrice))
                        updated++
                    }
                } else {
                    addItem(
                        name = line.name,
                        category = CategoryCatalog.CATEGORY_OTHER,
                        quantity = line.quantity,
                        unit = "個",
                        price = unitPrice,
                        notes = "",
                        storeName = storeName
                    )
                    added++
                }
            }
            onFinished(added, updated)
        }
    }

    /**
     * 收據記錄存入手機（JSON）。相片喺辨識成功嗰陣已經存咗。
     * v54.58：儲存前後比較今個月總額，跨過每月預算 80%／100% 就通知
     * （每個門檻每個月最多一次，BudgetNotifier 去重）。
     */
    fun saveReceiptRecord(context: Context, receipt: ScannedReceipt): Boolean {
        val store = ReceiptStore(context)
        val before = runCatching { store.loadRecords() }.getOrDefault(emptyList())
        val saved = store.saveRecord(receipt)
        if (saved) {
            val after = runCatching { store.loadRecords() }.getOrDefault(before)
            runCatching {
                com.example.notifications.BudgetNotifier.checkAfterReceiptChange(
                    context, before, after, _currentLanguage.value
                )
            }
        }
        return saved
    }

    /**
     * v54.58 清單範本：成套範本加入揀好嘅清單。
     * 同目標清單已有嘅未買商品同名就唔重複加入（計入 skipped）。
     */
    fun applyListTemplate(
        template: com.example.data.repository.ListTemplate,
        targetListId: String,
        onFinished: (added: Int, skipped: Int) -> Unit
    ) {
        loadAllItemsForStoreBrowse { allItems ->
            val existingNames = allItems
                .filter { it.listId == targetListId && !it.isPurchased }
                .map { it.name }
            val plan = com.example.data.repository.TemplateApplyPlanner.plan(
                template.items, existingNames
            )
            plan.toAdd.forEach { item ->
                addItemToLists(
                    targetListIds = listOf(targetListId),
                    name = item.name,
                    category = item.category,
                    quantity = item.quantity,
                    unit = item.unit,
                    price = null,
                    notes = ""
                )
            }
            onFinished(plan.toAdd.size, plan.skippedCount)
        }
    }

    /**
     * v54.58 掃收據自動入存貨：已打勾嘅收據行加入家居存貨。
     * 同名存貨數量相加（補充），冇就新增；到期日按分類估計
     * （ReceiptToStorageLogic，介面已寫明係估計、可改）。
     * 同一張收據只入一次（本地記錄已入嘅收據 id，防重複撳掣加兩次）。
     */
    fun addReceiptLinesToStorage(
        context: Context,
        receipt: ScannedReceipt,
        onFinished: (added: Int, updated: Int, alreadyDone: Boolean) -> Unit
    ) {
        val appCtx = context.applicationContext ?: context
        val prefs = appCtx.getSharedPreferences("app_settings", Context.MODE_PRIVATE)
        val doneIds = prefs.getStringSet(KEY_RECEIPT_STORAGE_DONE, emptySet())
            .orEmpty().toMutableSet()
        if (receipt.id.isNotBlank() && receipt.id in doneIds) {
            onFinished(0, 0, true)
            return
        }
        // 同名行先合併數量（同 addReceiptItemsToCurrentList 一樣）
        val merged = receipt.lines.filter { it.name.isNotBlank() }
            .groupBy { it.name.trim().lowercase() }
            .values.map { group ->
                group.first() to group.sumOf { it.quantity.coerceAtLeast(1) }
            }
        if (merged.isEmpty()) {
            onFinished(0, 0, false)
            return
        }
        val currentStorage =
            (storageItemsState.value as? UiState.Success)?.data.orEmpty()
        var added = 0
        var updated = 0
        for ((line, qty) in merged) {
            val normalized = line.name.trim().lowercase()
            val existing = currentStorage.firstOrNull {
                it.name.trim().lowercase() == normalized
            }
            if (existing != null) {
                updateStorageItem(existing.copy(quantity = existing.quantity + qty))
                updated++
            } else {
                val category = com.example.data.repository.ReceiptToStorageLogic
                    .guessCategory(line.name)
                addStorageItem(
                    name = line.name.trim(),
                    category = category,
                    quantity = qty,
                    unit = "個",
                    notes = "",
                    expiryDateMillis = com.example.data.repository.ReceiptToStorageLogic
                        .estimatedExpiryMillis(category),
                    context = appCtx
                )
                added++
            }
        }
        if (receipt.id.isNotBlank()) {
            doneIds += receipt.id
            // 只保留最近 200 張，唔會無限咁大
            val trimmed = doneIds.toList().takeLast(200).toSet()
            prefs.edit().putStringSet(KEY_RECEIPT_STORAGE_DONE, trimmed).apply()
        }
        onFinished(added, updated, false)
    }

    fun refreshReceiptHistory(context: Context) {
        viewModelScope.launch(Dispatchers.IO) {
            // v54.64：手動開支唔係收據，收據記錄／最近收據唔顯示
            _receiptHistory.value = ReceiptStore(context).loadRecords().filterNot { it.isManual }
        }
    }

    fun deleteReceiptRecord(context: Context, receipt: ScannedReceipt) {
        viewModelScope.launch(Dispatchers.IO) {
            ReceiptStore(context).deleteRecord(receipt.id)
            _receiptHistory.value = ReceiptStore(context).loadRecords().filterNot { it.isManual }
        }
    }

    /** 取消掃描時清理未儲存嘅暫存相（有記錄就唔郁）。 */
    fun discardUnsavedReceipt(context: Context, receipt: ScannedReceipt) {
        viewModelScope.launch(Dispatchers.IO) {
            ReceiptStore(context).discardUnsavedImage(receipt.id)
        }
    }

    /** 收據相片存入 Downloads（Android 10+ 唔使額外權限）。舊機回傳 null 由 SAF 處理。 */
    fun saveReceiptImageToDownloads(
        context: Context,
        receipt: ScannedReceipt,
        onFinished: (String?) -> Unit
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            val fileName: String? = try {
                val store = ReceiptStore(context)
                val src = receipt.imageFileName?.let { store.imageFile(it) }
                    ?.takeIf { it.exists() }
                if (src == null) {
                    null
                } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    val displayName = receiptImageFileName(receipt)
                    val values = ContentValues().apply {
                        put(MediaStore.MediaColumns.DISPLAY_NAME, displayName)
                        put(MediaStore.MediaColumns.MIME_TYPE, "image/jpeg")
                        put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS)
                    }
                    val uri = context.contentResolver.insert(
                        MediaStore.Downloads.EXTERNAL_CONTENT_URI,
                        values
                    )
                    if (uri == null) {
                        null
                    } else {
                        context.contentResolver.openOutputStream(uri)?.use { out ->
                            src.inputStream().use { input -> input.copyTo(out) }
                        }
                        displayName
                    }
                } else {
                    null
                }
            } catch (e: Exception) {
                Log.e("ShoppingVM", "Save receipt image to Downloads failed", e)
                null
            }
            withContext(Dispatchers.Main) { onFinished(fileName) }
        }
    }

    fun receiptImageBytes(context: Context, receipt: ScannedReceipt): ByteArray? {
        return try {
            val store = ReceiptStore(context)
            receipt.imageFileName?.let { store.imageFile(it) }
                ?.takeIf { it.exists() }?.readBytes()
        } catch (e: Exception) {
            Log.e("ShoppingVM", "Read receipt image failed", e)
            null
        }
    }

    fun receiptImageFileName(receipt: ScannedReceipt): String {
        val stamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.getDefault())
            .format(Date(receipt.createdAtMillis))
        val store = receipt.storeName.ifBlank { "receipt" }
            .replace(Regex("[^A-Za-z0-9\\u4e00-\\u9fa5_-]"), "")
            .take(20).ifBlank { "receipt" }
        return "Receipt_${store}_$stamp.jpg"
    }

    /** 收據記錄 JSON＋相片上傳去 Google Drive（檔名有時間戳，每次都係新檔案）。 */
    fun uploadReceiptToDrive(
        context: Context,
        accessToken: String,
        receipt: ScannedReceipt,
        onFinished: (Boolean, String) -> Unit
    ) {
        viewModelScope.launch {
            try {
                val store = ReceiptStore(context)
                val moshi = Moshi.Builder().add(KotlinJsonAdapterFactory()).build()
                val json = moshi.adapter(ScannedReceipt::class.java).toJson(receipt)
                val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault())
                    .format(Date(receipt.createdAtMillis))
                val base = "Receipt_${receipt.storeName.ifBlank { "Unknown" }
                    .replace(Regex("[^A-Za-z0-9\\u4e00-\\u9fa5_-]"), "").take(20)
                    .ifBlank { "Unknown" }}_$stamp"
                val driveService = GoogleDriveService()
                val jsonResult = driveService.uploadFile(
                    accessToken = accessToken,
                    fileName = "$base.json",
                    bytes = json.toByteArray(Charsets.UTF_8),
                    mimeType = "application/json",
                    description = "記住買收據記錄"
                )
                if (jsonResult.isFailure) {
                    val err = jsonResult.exceptionOrNull()?.message ?: "上傳失敗"
                    onFinished(false, err)
                    return@launch
                }
                val imageFile = receipt.imageFileName?.let { store.imageFile(it) }
                    ?.takeIf { it.exists() }
                if (imageFile != null) {
                    val imgResult = driveService.uploadFile(
                        accessToken = accessToken,
                        fileName = "$base.jpg",
                        bytes = imageFile.readBytes(),
                        mimeType = "image/jpeg",
                        description = "記住買收據相片"
                    )
                    if (imgResult.isFailure) {
                        val err = imgResult.exceptionOrNull()?.message ?: "上傳失敗"
                        onFinished(false, err)
                        return@launch
                    }
                }
                onFinished(true, "ok")
            } catch (e: Exception) {
                Log.e("ShoppingVM", "Upload receipt to Drive failed", e)
                onFinished(false, e.localizedMessage ?: "上傳失敗")
            }
        }
    }

    // ---- 「附近邊間最平」 (v54.16) ----
    // Prices come from the OPW index only (per-chain online prices); nothing is
    // written to Firestore, so no schema / rules change. The cache is keyed by
    // normalised item name and lives only for this app session.
    private val _cheapestNearbyPrices = MutableStateFlow<Map<String, List<ChainPrice>>>(emptyMap())
    private val _cheapestNearbyLocation = MutableStateFlow<DeviceLocation?>(null)
    val cheapestNearbyLocation = _cheapestNearbyLocation.asStateFlow()
    private val _cheapestNearbyStores = MutableStateFlow<List<SupermarketStore>>(emptyList())
    private val _cheapestNearbyLines = MutableStateFlow<Map<String, CheapestNearbyLine>>(emptyMap())
    val cheapestNearbyLines = _cheapestNearbyLines.asStateFlow()
    private val cheapestNearbyInFlight = mutableSetOf<String>()
    private var cheapestNearbyStoresRequested = false
    private var cheapestNearbyLocationRequested = false

    /**
     * Loads, once per session, everything the cheapest-nearby line needs for
     * the given item names: OPW chain prices per name, the device location
     * (only if permission is already granted — never prompts here) and the
     * cached HK branch list. Safe to call on every home recomposition: names
     * already cached or in flight are skipped (a duplicate fetch is harmless —
     * same result, last write wins).
     */
    fun ensureCheapestNearbyData(context: Context, itemNames: List<String>) {
        val appCtx = context.applicationContext ?: context
        viewModelScope.launch(Dispatchers.IO) {
            if (!cheapestNearbyLocationRequested) {
                cheapestNearbyLocationRequested = true
                if (hasAnyLocationPermission(appCtx)) {
                    runCatching { fetchCurrentDeviceLocation(appCtx) }.getOrNull()?.let {
                        _cheapestNearbyLocation.value = it
                    }
                }
            }
            if (!cheapestNearbyStoresRequested) {
                cheapestNearbyStoresRequested = true
                runCatching { SupermarketStoreRepository(appCtx).getHongKongStores() }
                    .getOrNull()?.onSuccess { stores ->
                        if (stores.isNotEmpty()) _cheapestNearbyStores.value = stores
                    }
            }
            val pending = itemNames
                .map { it to normalizeCheapestName(it) }
                .filter { (_, key) -> key.isNotBlank() }
                .distinctBy { (_, key) -> key }
                .filter { (_, key) -> !_cheapestNearbyPrices.value.containsKey(key) && cheapestNearbyInFlight.add(key) }
            for ((originalName, key) in pending) {
                val result = runCatching {
                    SupermarketPriceRepository(appCtx).findBestOpwMatch(originalName)
                }.getOrNull()
                val chainPrices = listOfNotNull(
                    result?.wellcome?.let { comp ->
                        effectiveChainPrice(comp)?.let { price ->
                            ChainPrice(SupermarketChain.WELLCOME, price, comp.promoPricePerUnit != null)
                        }
                    },
                    result?.parknshop?.let { comp ->
                        effectiveChainPrice(comp)?.let { price ->
                            ChainPrice(SupermarketChain.PARKNSHOP, price, comp.promoPricePerUnit != null)
                        }
                    }
                )
                _cheapestNearbyPrices.value = _cheapestNearbyPrices.value + (key to chainPrices)
                cheapestNearbyInFlight.remove(key)
            }
            recomputeCheapestNearbyLines()
        }
    }

    /** Re-fetches the device location (call after the user grants permission) and refreshes the lines. */
    fun refreshCheapestNearbyLocation(context: Context) {
        val appCtx = context.applicationContext ?: context
        viewModelScope.launch(Dispatchers.IO) {
            if (hasAnyLocationPermission(appCtx)) {
                runCatching { fetchCurrentDeviceLocation(appCtx) }.getOrNull()?.let {
                    _cheapestNearbyLocation.value = it
                    recomputeCheapestNearbyLines()
                }
            }
        }
    }

    /** Nearest-branch rows for one item, cheapest first (for the bottom sheet). */
    fun cheapestNearbyOptionsFor(itemName: String): List<NearbyBranchOption> {
        val key = normalizeCheapestName(itemName)
        val prices = _cheapestNearbyPrices.value[key].orEmpty()
        if (prices.isEmpty()) return emptyList()
        val loc = _cheapestNearbyLocation.value
        return buildNearbyOptions(prices, _cheapestNearbyStores.value, loc?.latitude, loc?.longitude)
    }

    private fun recomputeCheapestNearbyLines() {
        val loc = _cheapestNearbyLocation.value
        val stores = _cheapestNearbyStores.value
        val lines = _cheapestNearbyPrices.value.mapNotNull { (key, prices) ->
            val options = buildNearbyOptions(prices, stores, loc?.latitude, loc?.longitude)
            cheapestLineFor(options)?.let { key to it }
        }.toMap()
        _cheapestNearbyLines.value = lines
    }

    // Language preference
    private val _currentLanguage = MutableStateFlow(localStore?.loadLanguage() ?: AppLanguage.ZH)
    val currentLanguage = _currentLanguage.asStateFlow()

    fun setLanguage(lang: AppLanguage) {
        _currentLanguage.value = lang
        localStore?.saveLanguage(lang)
    }

    // Customizable Quick Presets
    private val _presets = MutableStateFlow(localStore?.loadPresets() ?: DEFAULT_PRESETS)

    // 店舖標籤（名稱＋代表色）
    private val _storeTags = MutableStateFlow(localStore?.loadStoreTags() ?: StoreTag.DEFAULTS)
    val storeTags = _storeTags.asStateFlow()

    fun storeColorHex(name: String): String =
        _storeTags.value.firstOrNull { it.name == name }?.displayColorHex() ?: "#868E96"

    fun addStoreTag(name: String, colorHex: String) {
        val trimmed = name.trim()
        if (trimmed.isBlank() || _storeTags.value.any { it.name == trimmed }) return
        _storeTags.value = _storeTags.value + StoreTag(name = trimmed, colorHex = colorHex)
        localStore?.saveStoreTags(_storeTags.value)
    }

    // 改店舖名／代表色；改名會同步更新已有商品嘅店舖名
    fun updateStoreTag(oldName: String, newName: String, colorHex: String) {
        val trimmed = newName.trim()
        if (trimmed.isBlank()) return
        if (trimmed != oldName && _storeTags.value.any { it.name == trimmed }) return
        _storeTags.value = _storeTags.value.map {
            if (it.name == oldName) StoreTag(name = trimmed, colorHex = colorHex) else it
        }
        localStore?.saveStoreTags(_storeTags.value)
        if (trimmed != oldName) {
            if (isGuestMode) {
                _localItems.value = _localItems.value.map {
                    if (it.storeName == oldName) it.copy(storeName = trimmed) else it
                }
                persistLocalChanges()
            } else {
                viewModelScope.launch {
                    val sharedIds = ((listsState.value as? UiState.Success)?.data.orEmpty())
                        .filter { it.isShared }.map { it.id }
                    repository.fetchAllItemsOnce(currentUserId, sharedIds)
                        .filter { it.storeName == oldName }
                        .forEach { updateItem(it.copy(storeName = trimmed)) }
                }
            }
        }
    }

    // 刪除店舖標籤（商品上面嘅店舖名文字保留，標籤會變灰色）
    fun deleteStoreTag(name: String) {
        _storeTags.value = _storeTags.value.filterNot { it.name == name }
        localStore?.saveStoreTags(_storeTags.value)
    }

    // 「按店舖睇商品」頁：一次過攞晒所有清單嘅商品
    fun loadAllItemsForStoreBrowse(onResult: (List<ShoppingItem>) -> Unit) {
        if (isGuestMode) {
            onResult(_localItems.value)
            return
        }
        viewModelScope.launch {
            val sharedIds = ((listsState.value as? UiState.Success)?.data.orEmpty())
                .filter { it.isShared }.map { it.id }
            onResult(repository.fetchAllItemsOnce(currentUserId, sharedIds))
        }
    }
    val presets = _presets.asStateFlow()

    // Quick preset sync. The mutex serializes whole-document writes so older snapshots
    // cannot finish after newer edits. Empty lists are intentional data, not defaults.
    private var presetsCloudReady = false
    private var presetsSyncInProgress = false
    private val presetsSyncMutex = Mutex()
    private var presetsLocalRevision = 0L

    init {
        initializePresetCloudSync()
    }

    private fun initializePresetCloudSync() {
        if (isGuestMode || currentUserId.isBlank() || presetsCloudReady || presetsSyncInProgress) return
        presetsSyncInProgress = true
        viewModelScope.launch {
            val startingRevision = presetsLocalRevision
            var loaded = false
            try {
                repeat(3) { attempt ->
                    if (!loaded) {
                        val remote = repository.loadQuickPresets(currentUserId)
                        if (remote.isSuccess) {
                            val cloud = remote.getOrNull()
                            if (presetsLocalRevision != startingRevision) {
                                // A local edit occurred while the initial read was in flight.
                                loaded = repository.saveQuickPresets(currentUserId, _presets.value).isSuccess
                            } else if (cloud != null) {
                                val normalized = cloud.map { p ->
                                    p.copy(
                                        category = com.example.util.Strings.normalizeCategory(p.category, p.name),
                                        unit = com.example.util.Strings.normalizeUnit(p.unit)
                                    )
                                }
                                _presets.value = normalized
                                localStore?.savePresets(normalized)
                                loaded = true
                            } else {
                                loaded = repository.saveQuickPresets(currentUserId, _presets.value).isSuccess
                            }
                        }
                        if (!loaded && attempt < 2) delay(1_000L * (attempt + 1))
                    }
                }
            } finally {
                presetsCloudReady = loaded
                presetsSyncInProgress = false
            }
        }
    }

    private fun pushPresetsToCloud() {
        if (isGuestMode || currentUserId.isBlank()) return
        if (!presetsCloudReady) {
            initializePresetCloudSync()
            return
        }
        viewModelScope.launch {
            presetsSyncMutex.withLock {
                var saved = false
                repeat(3) { attempt ->
                    if (!saved) {
                        // Read only after acquiring the lock: always upload the latest state.
                        saved = repository.saveQuickPresets(currentUserId, _presets.value).isSuccess
                        if (!saved && attempt < 2) delay(1_000L * (attempt + 1))
                    }
                }
            }
        }
    }

    fun addPreset(preset: PresetItem) {
        val updated = _presets.value + preset
        _presets.value = updated
        presetsLocalRevision++
        localStore?.savePresets(updated)
        pushPresetsToCloud()
    }

    fun updatePreset(preset: PresetItem) {
        val updated = _presets.value.map { if (it.id == preset.id) preset else it }
        _presets.value = updated
        presetsLocalRevision++
        localStore?.savePresets(updated)
        pushPresetsToCloud()
    }

    fun deletePreset(presetId: String) {
        val updated = _presets.value.filter { it.id != presetId }
        _presets.value = updated
        presetsLocalRevision++
        localStore?.savePresets(updated)
        pushPresetsToCloud()
    }

    fun resetPresets() {
        _presets.value = DEFAULT_PRESETS
        presetsLocalRevision++
        localStore?.savePresets(DEFAULT_PRESETS)
        pushPresetsToCloud()
    }

    // Custom User Categories with Icons (alongside 11 built-in categories)
    private val _customCategories = MutableStateFlow(localStore?.loadCustomCategories() ?: emptyList())
    val customCategories = _customCategories.asStateFlow()

    private val _customCategoryIcons = MutableStateFlow(localStore?.loadCustomCategoryIcons() ?: emptyMap())
    val customCategoryIcons = _customCategoryIcons.asStateFlow()

    fun addCustomCategory(
        rawName: String,
        iconKey: String = CategoryCatalog.DEFAULT_CUSTOM_ICON_KEY
    ): Result<String> {
        val clean = rawName.trim().take(20)
        if (clean.isBlank()) {
            return Result.failure(IllegalArgumentException("分類名稱不能為空"))
        }
        if (clean == "全部" || clean.equals("All", ignoreCase = true) || CategoryCatalog.isBuiltInCategory(clean)) {
            return Result.failure(IllegalArgumentException("「$clean」為系統預設分類"))
        }
        val current = _customCategories.value
        if (current.any { it.equals(clean, ignoreCase = true) }) {
            return Result.failure(IllegalArgumentException("「$clean」分類已存在"))
        }
        val resolvedIcon = if (CategoryCatalog.isValidIconKey(iconKey)) iconKey else CategoryCatalog.DEFAULT_CUSTOM_ICON_KEY
        val updated = current + clean
        val updatedIcons = _customCategoryIcons.value + (clean to resolvedIcon)
        _customCategories.value = updated
        _customCategoryIcons.value = updatedIcons
        CategoryCatalog.syncCustomIcons(updatedIcons)
        localStore?.saveCustomCategories(updated)
        localStore?.saveCustomCategoryIcons(updatedIcons)
        return Result.success(clean)
    }

    fun updateCustomCategoryIcon(categoryName: String, iconKey: String) {
        if (!CategoryCatalog.isValidIconKey(iconKey)) return
        val updatedIcons = _customCategoryIcons.value + (categoryName to iconKey)
        _customCategoryIcons.value = updatedIcons
        CategoryCatalog.syncCustomIcons(updatedIcons)
        localStore?.saveCustomCategoryIcons(updatedIcons)
    }

    fun deleteCustomCategory(categoryName: String) {
        val updated = _customCategories.value.filterNot { it == categoryName }
        val updatedIcons = _customCategoryIcons.value - categoryName
        _customCategories.value = updated
        _customCategoryIcons.value = updatedIcons
        CategoryCatalog.syncCustomIcons(updatedIcons)
        localStore?.saveCustomCategories(updated)
        localStore?.saveCustomCategoryIcons(updatedIcons)
        if (_selectedCategory.value == categoryName) {
            _selectedCategory.value = "全部"
        }
        if (_storageCategoryFilter.value == categoryName) {
            _storageCategoryFilter.value = "全部"
        }
    }

    // Local in-memory state when running in guest/offline mode
    private val _localLists = MutableStateFlow<List<ShoppingList>>(emptyList())
    private val _localItems = MutableStateFlow<List<ShoppingItem>>(emptyList())
    private val _localStorageItems = MutableStateFlow<List<StorageItem>>(emptyList())
    private val _localPriceWatches = MutableStateFlow<List<PriceWatchItem>>(emptyList())

    private val _isCheckingPriceWatches = MutableStateFlow(false)
    val isCheckingPriceWatches = _isCheckingPriceWatches.asStateFlow()

    private val _priceMonitorNotificationsEnabled = MutableStateFlow(
        localStore?.isPriceMonitorNotificationsEnabled() ?: true
    )
    val priceMonitorNotificationsEnabled = _priceMonitorNotificationsEnabled.asStateFlow()

    private val _lastPriceCheckMillis = MutableStateFlow(
        localStore?.loadLastPriceCheckMillis() ?: 0L
    )
    val lastPriceCheckMillis = _lastPriceCheckMillis.asStateFlow()

    private val _storageCategoryFilter = MutableStateFlow("全部")
    val storageCategoryFilter = _storageCategoryFilter.asStateFlow()

    private val _storageSearchQuery = MutableStateFlow("")
    val storageSearchQuery = _storageSearchQuery.asStateFlow()

    init {
        if (localStore != null) {
            _localPriceWatches.value = localStore.loadPriceWatches(currentUserId)
        }
        if (isGuestMode && localStore != null) {
            val (savedLists, savedItems) = localStore.loadData()
            _localLists.value = savedLists
            _localItems.value = savedItems
            _localStorageItems.value = localStore.loadStorageItems()
            if (savedLists.isNotEmpty()) {
                _selectedListId.value = savedLists.first().id
            }
        }
    }

    val priceWatches: StateFlow<List<PriceWatchItem>> = if (isGuestMode) {
        _localPriceWatches.asStateFlow()
    } else {
        repository.observePriceWatches(currentUserId)
            .map { remote ->
                localStore?.savePriceWatches(currentUserId, remote)
                remote
            }
            .catch { error ->
                Log.w("ShoppingVM", "Error observing price watches", error)
                emit(localStore?.loadPriceWatches(currentUserId).orEmpty())
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = localStore?.loadPriceWatches(currentUserId).orEmpty()
            )
    }

    private fun persistLocalChanges() {
        if (isGuestMode && localStore != null) {
            localStore.saveData(_localLists.value, _localItems.value)
        }
    }

    private fun persistLocalStorageChanges() {
        if (isGuestMode && localStore != null) {
            localStore.saveStorageItems(_localStorageItems.value)
        }
    }

    private val _isCollabBusy = MutableStateFlow(false)
    val isCollabBusy = _isCollabBusy.asStateFlow()

    // 協力清單被建立者解除時嘅通知（俾成員選擇儲存副本做私人清單）
    data class DissolvedListNotice(
        val listId: String,
        val listName: String,
        val colorHex: String,
        val iconName: String,
        val budget: Double?,
        val items: List<ShoppingItem>,
        // true = 清單仲喺雲端（已解除未清理），儲存時由雲端複製；false = 用本機快取
        val cloudBacked: Boolean = false
    )

    // 建立者收到嘅「成員已退出」提示
    data class LeftNoticeItem(
        val listId: String,
        val listName: String,
        val memberName: String,
        val noticeId: String
    )

    private val _pendingLeftNotices = MutableStateFlow<List<LeftNoticeItem>>(emptyList())
    val pendingLeftNotices = _pendingLeftNotices.asStateFlow()

    private fun refreshLeftNotices() {
        if (isGuestMode) return
        viewModelScope.launch {
            val found = mutableListOf<LeftNoticeItem>()
            for (shared in sharedListsRaw.value) {
                if (shared.ownerId != currentUserId || shared.isDissolved) continue
                repository.fetchSharedNotices(shared.id).onSuccess { notices ->
                    notices.filter { it.type == "memberLeft" }.forEach { n ->
                        found.add(LeftNoticeItem(shared.id, shared.name, n.name, n.id))
                    }
                }
            }
            val existing = _pendingLeftNotices.value.map { it.noticeId }.toSet()
            _pendingLeftNotices.value = _pendingLeftNotices.value + found.filter { it.noticeId !in existing }
        }
    }

    fun acknowledgeLeftNotice(item: LeftNoticeItem) {
        _pendingLeftNotices.value = _pendingLeftNotices.value.filterNot { it.noticeId == item.noticeId }
        viewModelScope.launch {
            repository.deleteSharedNotice(item.listId, item.noticeId)
        }
    }

    private val persistedDissolvedState = localStore?.loadDissolvedState()
    private val _dissolvedNotices = MutableStateFlow(
        persistedDissolvedState?.notices?.map { rec ->
            DissolvedListNotice(
                listId = rec.listId,
                listName = rec.listName,
                colorHex = rec.colorHex,
                iconName = rec.iconName,
                budget = rec.budget,
                items = rec.items.map { it.toShoppingItem() },
                cloudBacked = rec.cloudBacked
            )
        } ?: emptyList()
    )
    val dissolvedNotices = _dissolvedNotices.asStateFlow()
    private val selfRemovedSharedIds = mutableSetOf<String>()
    private val sharedCacheJobs = mutableMapOf<String, Job>()
    private val sharedItemsCache = mutableMapOf<String, List<ShoppingItem>>().apply {
        persistedDissolvedState?.itemsCache?.forEach { (k, v) -> put(k, v.map { it.toShoppingItem() }) }
    }
    private var previousSharedSnapshot: Map<String, ShoppingList> =
        persistedDissolvedState?.previousShared?.associate { rec ->
            rec.id to ShoppingList(
                id = rec.id,
                name = rec.name,
                colorHex = rec.colorHex,
                iconName = rec.iconName,
                budget = rec.budget,
                isShared = true
            )
        } ?: emptyMap()

    private fun persistDissolvedState() {
        localStore?.saveDissolvedState(
            DissolvedStateRecord(
                notices = _dissolvedNotices.value.map { n ->
                    DissolvedNoticeRecord(
                        listId = n.listId,
                        listName = n.listName,
                        colorHex = n.colorHex,
                        iconName = n.iconName,
                        budget = n.budget,
                        items = n.items.map { ShoppingItemBackup.fromShoppingItem(it) },
                        cloudBacked = n.cloudBacked
                    )
                },
                previousShared = previousSharedSnapshot.values.map { l ->
                    SharedListSnapshotRecord(
                        id = l.id,
                        name = l.name,
                        colorHex = l.colorHex,
                        iconName = l.iconName,
                        budget = l.budget
                    )
                },
                itemsCache = sharedItemsCache.mapValues { (_, v) -> v.map { ShoppingItemBackup.fromShoppingItem(it) } }
            )
        )
    }

    private fun currentActorName(): String {
        val user = Firebase.auth.currentUser
        return user?.displayName?.trim()?.takeIf { it.isNotBlank() }
            ?: user?.email?.substringBefore("@")?.trim()?.takeIf { it.isNotBlank() }
            ?: "協作者"
    }

    // 雲端協作清單原始串流（包括已解除未清理嘅，俾解散偵測同提示用）
    val sharedListsRaw: StateFlow<List<ShoppingList>> = if (isGuestMode) {
        MutableStateFlow(emptyList())
    } else {
        repository.observeSharedLists(currentUserId)
            .catch { error ->
                Log.w("ShoppingVM", "Error observing shared lists", error)
                emit(emptyList())
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = emptyList()
            )
    }

    // Real-time Shopping Lists stream (private + collaborative shared lists)
    val listsState: StateFlow<UiState<List<ShoppingList>>> = if (isGuestMode) {
        _localLists.map { lists ->
            if (lists.isEmpty()) {
                _selectedListId.value = null
            } else if (_selectedListId.value == null || lists.none { it.id == _selectedListId.value }) {
                _selectedListId.value = lists.first().id
            }
            UiState.Success(lists)
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = UiState.Success(_localLists.value)
        )
    } else {
        combine(
            repository.observeLists(currentUserId),
            sharedListsRaw
        ) { privateLists, sharedLists ->
            // 已解除嘅清單唔再當正常清單顯示（會出儲存副本提示）
            val merged = (sharedLists.filter { !it.isDissolved } + privateLists).distinctBy { it.id }
            if (merged.isEmpty()) {
                _selectedListId.value = null
            } else if (_selectedListId.value == null || merged.none { it.id == _selectedListId.value }) {
                _selectedListId.value = merged.first().id
            }
            UiState.Success(merged) as UiState<List<ShoppingList>>
        }
            .catch { error ->
                Log.w("ShoppingVM", "Error observing lists", error)
                emit(UiState.Error(error.localizedMessage ?: "載入清單失敗"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = UiState.Loading
            )
    }

    private fun selectedListInfo(): ShoppingList? {
        val currentLists = (listsState.value as? UiState.Success)?.data ?: return null
        return currentLists.find { it.id == _selectedListId.value } ?: currentLists.firstOrNull()
    }

    // Items for current selected list (routes cleanly between private and collaborative lists)
    @OptIn(ExperimentalCoroutinesApi::class)
    val rawItemsState: StateFlow<UiState<List<ShoppingItem>>> = if (isGuestMode) {
        combine(_selectedListId, _localItems) { listId, items ->
            if (listId == null) {
                UiState.Success(emptyList())
            } else {
                UiState.Success(items.filter { it.listId == listId })
            }
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = UiState.Success(emptyList())
        )
    } else {
        combine(_selectedListId, listsState) { listId, state ->
            val lists = (state as? UiState.Success)?.data.orEmpty()
            val target = lists.find { it.id == listId }
            if (listId == null || target == null) null else (target.id to target.isShared)
        }
            .distinctUntilChanged()
            .flatMapLatest { target ->
                if (target == null) {
                    flowOf(UiState.Success(emptyList()))
                } else {
                    val (listId, isShared) = target
                    val itemsFlow = if (isShared) {
                        repository.observeSharedItemsForList(listId)
                    } else {
                        repository.observeItemsForList(currentUserId, listId)
                    }
                    itemsFlow
                        .map<List<ShoppingItem>, UiState<List<ShoppingItem>>> { UiState.Success(it) }
                        .catch { error ->
                            Log.w("ShoppingVM", "Error observing items", error)
                            emit(UiState.Error(error.localizedMessage ?: "載入品項失敗"))
                        }
                }
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = UiState.Loading
            )
    }

    // v54.33 主頁小工具：目前清單商品一有變（加/買咗/刪）就寫快照俾 widget
    init {
        val store = localStore
        if (store != null) {
            viewModelScope.launch {
                rawItemsState.collect { state ->
                    if (state is UiState.Success) {
                        runCatching {
                            WidgetSnapshotStore.writeListState(
                                context = store.context.applicationContext,
                                unpurchasedCount = state.data.count { !it.isPurchased },
                                listName = selectedListInfo()?.name.orEmpty(),
                                langEn = _currentLanguage.value == AppLanguage.EN
                            )
                        }
                    }
                }
            }
        }
    }

    // 偵測協力清單被建立者解除：快取已睇過嘅協力清單商品，清單消失時彈通知俾成員選擇儲存副本
    init {
        if (!isGuestMode) {
            viewModelScope.launch {
                rawItemsState.collect { state ->
                    if (state is UiState.Success) {
                        val target = selectedListInfo()
                        if (target != null && target.isShared) {
                            if (state.data.isNotEmpty() || sharedItemsCache[target.id].isNullOrEmpty()) {
                                sharedItemsCache[target.id] = state.data
                                persistDissolvedState()
                            }
                        }
                    }
                }
            }
            viewModelScope.launch {
                sharedListsRaw.collect { shared ->
                    run {
                        val currentShared = shared.associateBy { it.id }
                        // 為每份協力清單持續快取商品（唔再淨係睇緊嗰份），解除時先有副本可存
                        for ((sid, sl) in currentShared) {
                            if (sl.isDissolved) continue
                            if (sid !in sharedCacheJobs) {
                                sharedCacheJobs[sid] = viewModelScope.launch {
                                    try {
                                        repository.observeSharedItemsForList(sid).collect { items ->
                                            // 解散時建立者先刪商品後刪清單：空 snapshot 唔可以覆蓋快取，否則副本變空
                                            if (items.isNotEmpty() || sharedItemsCache[sid].isNullOrEmpty()) {
                                                sharedItemsCache[sid] = items
                                                persistDissolvedState()
                                            }
                                        }
                                    } catch (e: CancellationException) {
                                        throw e
                                    } catch (e: Exception) {
                                        Log.w("ShoppingVM", "shared items cache failed for $sid", e)
                                    }
                                }
                            }
                        }
                        // 已解除（雲端仲有文件）：出提示俾成員儲存副本（由雲端複製）；
                        // 超過 30 日就靜默清理，唔再彈提示
                        for ((sid, sl) in currentShared) {
                            if (!sl.isDissolved || sl.dissolvedBy == currentUserId) continue
                            if (sid in selfRemovedSharedIds) continue
                            val dissolvedAtMillis = sl.dissolvedAt?.toDate()?.time
                            if (dissolvedAtMillis != null &&
                                dissolvedAtMillis < System.currentTimeMillis() - 30L * 24 * 3600 * 1000
                            ) {
                                selfRemovedSharedIds.add(sid)
                                viewModelScope.launch {
                                    repository.acknowledgeDissolved(currentUserId, sl, saveCopy = false)
                                }
                                continue
                            }
                            if (_dissolvedNotices.value.any { it.listId == sid }) continue
                            _dissolvedNotices.value = _dissolvedNotices.value + DissolvedListNotice(
                                listId = sid,
                                listName = sl.name,
                                colorHex = sl.colorHex,
                                iconName = sl.iconName,
                                budget = sl.budget,
                                items = sharedItemsCache[sid].orEmpty(),
                                cloudBacked = true
                            )
                        }
                        val removedIds = previousSharedSnapshot.keys - currentShared.keys
                        for (rid in removedIds) {
                            if (rid in selfRemovedSharedIds) continue
                            if (_dissolvedNotices.value.any { it.listId == rid }) continue
                            val gone = previousSharedSnapshot[rid] ?: continue
                            var noticeItems = sharedItemsCache[rid].orEmpty()
                            if (noticeItems.isEmpty()) {
                                // 快取冇嘢時即時拉一次（清單文件已刪但商品文件可能仲喺度）
                                noticeItems = try {
                                    repository.observeSharedItemsForList(rid).first()
                                } catch (e: Exception) {
                                    emptyList()
                                }
                            }
                            _dissolvedNotices.value = _dissolvedNotices.value + DissolvedListNotice(
                                listId = rid,
                                listName = gone.name,
                                colorHex = gone.colorHex,
                                iconName = gone.iconName,
                                budget = gone.budget,
                                items = noticeItems
                            )
                        }
                        for (rid in removedIds) {
                            sharedCacheJobs.remove(rid)?.cancel()
                        }
                        selfRemovedSharedIds.removeAll(removedIds)
                        previousSharedSnapshot = currentShared
                        persistDissolvedState()
                        refreshLeftNotices()
                    }
                }
            }
        }
    }

    // 將被解除嘅協力清單副本儲存為自己嘅私人清單（固定 ID，重複儲存都唔會多一份）
    fun saveDissolvedListAsPrivate(notice: DissolvedListNotice) {
        if (isGuestMode) return
        viewModelScope.launch {
            if (notice.cloudBacked) {
                // 雲端仲有文件：由雲端複製完整內容，並確認退出
                val shared = sharedListsRaw.value.find { it.id == notice.listId }
                if (shared == null) {
                    _errorMessage.value = "儲存副本失敗: 找不到原協作清單"
                    return@launch
                }
                selfRemovedSharedIds.add(notice.listId)
                repository.acknowledgeDissolved(currentUserId, shared, saveCopy = true)
                    .onSuccess { newListId ->
                        if (newListId != null) _selectedListId.value = newListId
                        removeDissolvedNotice(notice)
                    }
                    .onFailure { e ->
                        selfRemovedSharedIds.remove(notice.listId)
                        _errorMessage.value = "儲存副本失敗: ${e.localizedMessage}"
                    }
                return@launch
            }
            // 舊流程（雲端已刪）：用本機快取，固定 ID 避免重複
            val template = ShoppingList(
                id = notice.listId,
                userId = currentUserId,
                name = notice.listName,
                colorHex = notice.colorHex,
                iconName = notice.iconName,
                budget = notice.budget
            )
            repository.saveCacheCopyAsPrivate(currentUserId, template, notice.items)
                .onSuccess { newListId ->
                    _selectedListId.value = newListId
                    removeDissolvedNotice(notice)
                }
                .onFailure { e ->
                    _errorMessage.value = "儲存副本失敗: ${e.localizedMessage}"
                }
        }
    }

    private fun removeDissolvedNotice(notice: DissolvedListNotice) {
        _dissolvedNotices.value = _dissolvedNotices.value.filterNot { it.listId == notice.listId }
        persistDissolvedState()
    }

    fun dismissDissolvedNotice(notice: DissolvedListNotice) {
        // 雲端仲有文件：唔儲存都要確認退出，俾最後一位成員可以清理
        if (notice.cloudBacked && !isGuestMode) {
            val shared = sharedListsRaw.value.find { it.id == notice.listId }
            if (shared != null) {
                selfRemovedSharedIds.add(notice.listId)
                viewModelScope.launch {
                    repository.acknowledgeDissolved(currentUserId, shared, saveCopy = false)
                }
            }
        }
        removeDissolvedNotice(notice)
    }

    // Real-time collaborators for the currently selected shared list
    @OptIn(ExperimentalCoroutinesApi::class)
    val sharedListMembers: StateFlow<List<SharedListMember>> = if (isGuestMode) {
        MutableStateFlow(emptyList())
    } else {
        combine(_selectedListId, listsState) { listId, state ->
            val lists = (state as? UiState.Success)?.data.orEmpty()
            val target = lists.find { it.id == listId }
            if (target != null && target.isShared) target.id else null
        }
            .distinctUntilChanged()
            .flatMapLatest { sharedId ->
                if (sharedId == null) {
                    flowOf(emptyList())
                } else {
                    repository.observeSharedListMembers(sharedId)
                        .catch { error ->
                            Log.w("ShoppingVM", "Error observing shared members", error)
                            emit(emptyList())
                        }
                }
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = emptyList()
            )
    }

    // 首頁店舖篩選：揀咗店舖就顯示所有清單入面屬於該店舖嘅商品
    private val _selectedStoreFilter = MutableStateFlow<String?>(null)
    val selectedStoreFilter: StateFlow<String?> = _selectedStoreFilter.asStateFlow()
    private val _allItemsForStoreFilter = MutableStateFlow<List<ShoppingItem>>(emptyList())

    private val storeFilteredBaseItems: StateFlow<List<ShoppingItem>> = combine(
        rawItemsState,
        _selectedStoreFilter,
        _allItemsForStoreFilter
    ) { itemsUi, storeFilter, allItems ->
        if (storeFilter != null) {
            allItems.filter { it.storeName == storeFilter }
        } else {
            (itemsUi as? UiState.Success)?.data.orEmpty()
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = emptyList()
    )

    // Combined filtered items based on category, purchased status, and search query
    val filteredItems: StateFlow<List<ShoppingItem>> = combine(
        storeFilteredBaseItems,
        _selectedCategory,
        _filterPurchased,
        _searchQuery
    ) { baseItems, category, purchased, query ->
        var list = baseItems
        if (category != "全部") {
            list = list.filter { it.category == category }
        }
        if (purchased != null) {
            list = list.filter { it.isPurchased == purchased }
        }
        if (query.isNotBlank()) {
            val q = query.trim().lowercase()
            list = list.filter { it.name.lowercase().contains(q) || it.notes.lowercase().contains(q) }
        }
        list
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = emptyList()
    )

    // Household Storage Inventory state
    val storageItemsState: StateFlow<UiState<List<StorageItem>>> = if (isGuestMode) {
        _localStorageItems.map { items ->
            UiState.Success(
                items.sortedWith(
                    compareBy<StorageItem> { it.quantity > 0 }
                        .thenByDescending { it.updatedAt?.seconds ?: it.createdAt?.seconds ?: 0L }
                )
            )
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = UiState.Success(_localStorageItems.value)
        )
    } else {
        repository.observeStorageItems(currentUserId)
            .map<List<StorageItem>, UiState<List<StorageItem>>> { UiState.Success(it) }
            .catch { error ->
                Log.w("ShoppingVM", "Error observing storage items", error)
                emit(UiState.Error(error.localizedMessage ?: "載入存放商品失敗"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = UiState.Loading
            )
    }

    val filteredStorageItems: StateFlow<List<StorageItem>> = combine(
        storageItemsState,
        _storageCategoryFilter,
        _storageSearchQuery
    ) { itemsUi, category, query ->
        if (itemsUi !is UiState.Success) return@combine emptyList()
        var list = itemsUi.data
        if (category != "全部") {
            list = list.filter { it.category == category }
        }
        if (query.isNotBlank()) {
            val q = query.trim().lowercase()
            list = list.filter { it.name.lowercase().contains(q) || it.notes.lowercase().contains(q) }
        }
        list
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = emptyList()
    )

    // All filter categories = built-in (11 categories) + user custom + any extra categories from active items
    val availableCategories: StateFlow<List<String>> = combine(
        _customCategories,
        rawItemsState,
        storageItemsState
    ) { customCats, itemsUi, storageUi ->
        val itemCats = (itemsUi as? UiState.Success)?.data.orEmpty().map { it.category }
        val storageCats = (storageUi as? UiState.Success)?.data.orEmpty().map { it.category }
        val extraCats = (customCats + itemCats + storageCats)
            .map { it.trim() }
            .filter {
                it.isNotBlank() &&
                    it != "全部" &&
                    !CategoryCatalog.isBuiltInCategory(it)
            }
            .distinct()
        CategoryCatalog.ALL_CATEGORIES + extraCats
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = CategoryCatalog.ALL_CATEGORIES + _customCategories.value
    )

    val itemCategories: StateFlow<List<String>> = availableCategories
        .map { list -> list.filter { it != "全部" } }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = CategoryCatalog.ITEM_CATEGORIES + _customCategories.value
        )

    fun selectList(listId: String) {
        _selectedStoreFilter.value = null
        _selectedListId.value = listId
    }

    fun setStoreFilter(storeName: String?) {
        _selectedStoreFilter.value = storeName
        if (storeName != null) refreshStoreFilterItems()
    }

    fun refreshStoreFilterItems() {
        if (_selectedStoreFilter.value == null) return
        loadAllItemsForStoreBrowse { items -> _allItemsForStoreFilter.value = items }
    }

    private fun findItemList(itemId: String): ShoppingList? {
        val item = _allItemsForStoreFilter.value.find { it.id == itemId }
            ?: (rawItemsState.value as? UiState.Success)?.data?.find { it.id == itemId }
            ?: return selectedListInfo()
        val allLists = (listsState.value as? UiState.Success)?.data.orEmpty()
        return allLists.find { it.id == item.listId } ?: selectedListInfo()
    }

    fun setCategory(category: String) {
        _selectedCategory.value = category
    }

    fun setFilterPurchased(purchased: Boolean?) {
        _filterPurchased.value = purchased
    }

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun clearError() {
        _errorMessage.value = null
    }

    fun createList(name: String, colorHex: String, iconName: String, budget: Double?) {
        val list = ShoppingList(
            id = if (isGuestMode) "local_list_${System.currentTimeMillis()}" else "",
            userId = currentUserId,
            name = name.ifBlank { "我的記住買" },
            colorHex = colorHex,
            iconName = iconName,
            budget = budget
        )
        if (isGuestMode) {
            _localLists.value = _localLists.value + list
            _selectedListId.value = list.id
            persistLocalChanges()
            return
        }
        viewModelScope.launch {
            val result = repository.createList(currentUserId, list)
            result.onSuccess { newListId ->
                _selectedListId.value = newListId
            }.onFailure { e ->
                _errorMessage.value = "新增清單失敗: ${e.localizedMessage}"
            }
        }
    }

    fun updateList(list: ShoppingList) {
        if (isGuestMode) {
            _localLists.value = _localLists.value.map { if (it.id == list.id) list else it }
            persistLocalChanges()
            return
        }
        viewModelScope.launch {
            val result = if (list.isShared) {
                repository.updateSharedList(list)
            } else {
                repository.updateList(currentUserId, list)
            }
            result.onFailure { e ->
                _errorMessage.value = "更新清單失敗: ${e.localizedMessage}"
            }
        }
    }

    fun deleteList(listId: String) {
        deleteLists(setOf(listId))
    }

    fun deleteLists(listIds: Set<String>) {
        if (listIds.isEmpty()) return
        if (isGuestMode) {
            _localLists.value = _localLists.value.filterNot { it.id in listIds }
            _localItems.value = _localItems.value.filterNot { it.listId in listIds }
            if (_selectedListId.value in listIds || _selectedListId.value == null) {
                _selectedListId.value = _localLists.value.firstOrNull()?.id
            }
            persistLocalChanges()
            return
        }
        // 自己刪除／退出嘅清單唔使彈「被解除」通知
        selfRemovedSharedIds.addAll(listIds)
        val knownLists = (listsState.value as? UiState.Success)?.data.orEmpty().associateBy { it.id }
        viewModelScope.launch {
            var failed = false
            listIds.forEach { listId ->
                val target = knownLists[listId]
                val result = when {
                    target != null && target.isShared && target.ownerId == currentUserId ->
                        repository.deleteSharedList(target.id, target.inviteCode)
                    target != null && target.isShared ->
                        repository.leaveSharedList(currentUserId, target.id, currentActorName(), notifyOwner = true)
                    else ->
                        repository.deleteList(currentUserId, listId)
                }
                result.onFailure { e ->
                    failed = true
                    _errorMessage.value = "刪除清單失敗: ${e.localizedMessage}"
                }
            }
            if (!failed && _selectedListId.value in listIds) {
                _selectedListId.value = null
            }
        }
    }

    // Collaboration Actions
    fun createSharedList(
        name: String,
        colorHex: String,
        iconName: String,
        budget: Double?,
        onFinished: (Boolean, String) -> Unit
    ) {
        if (isGuestMode) {
            onFinished(false, "請先登入 Google 帳號以使用共同協作功能")
            return
        }
        viewModelScope.launch {
            _isCollabBusy.value = true
            try {
                val list = ShoppingList(
                    name = name.trim().ifBlank { "協作記住買" },
                    colorHex = colorHex,
                    iconName = iconName,
                    budget = budget
                )
                val result = repository.createSharedList(currentUserId, currentActorName(), list)
                result.onSuccess { newListId ->
                    _selectedListId.value = newListId
                    onFinished(true, "已建立即時協作清單！")
                }.onFailure { e ->
                    onFinished(false, "建立協作清單失敗: ${e.localizedMessage}")
                }
            } finally {
                _isCollabBusy.value = false
            }
        }
    }

    fun convertCurrentListToShared(
        list: ShoppingList,
        items: List<ShoppingItem>,
        onFinished: (Boolean, String) -> Unit
    ) {
        if (isGuestMode) {
            onFinished(false, "請先登入 Google 帳號以開啟即時協作")
            return
        }
        if (list.isShared) {
            onFinished(true, "此清單已經是協作清單")
            return
        }
        viewModelScope.launch {
            _isCollabBusy.value = true
            try {
                val result = repository.convertPrivateListToShared(
                    userId = currentUserId,
                    userName = currentActorName(),
                    privateList = list,
                    items = items
                )
                result.onSuccess { newListId ->
                    _selectedListId.value = newListId
                    onFinished(true, "已將「${list.name}」升級為多人即時協作清單！")
                }.onFailure { e ->
                    onFinished(false, "升級協作失敗: ${e.localizedMessage}")
                }
            } finally {
                _isCollabBusy.value = false
            }
        }
    }

    fun convertSharedListToPrivate(
        list: ShoppingList,
        items: List<ShoppingItem>,
        dissolve: Boolean = true,
        onFinished: (Boolean, String) -> Unit
    ) {
        if (isGuestMode) {
            onFinished(false, "請先登入 Google 帳號")
            return
        }
        if (!list.isShared) {
            onFinished(true, "此清單已經是單人操作清單")
            return
        }
        // 自己轉存／解散，唔使彈「被解除」通知俾自己（只複製唔會離開協作清單）
        if (dissolve) selfRemovedSharedIds.add(list.id)
        viewModelScope.launch {
            _isCollabBusy.value = true
            try {
                val isOwner = list.ownerId == currentUserId
                val result = repository.convertSharedListToPrivate(
                    userId = currentUserId,
                    sharedList = list,
                    fallbackItems = items,
                    dissolve = dissolve,
                    userName = currentActorName()
                )
                result.onSuccess { newListId ->
                    _selectedListId.value = newListId
                    val msg = when {
                        !dissolve -> "已將「${list.name}」複製為您的單人操作清單，協作清單保持不變！"
                        isOwner -> "已將「${list.name}」改為單人操作清單，所有商品已完整保留！"
                        else -> "已將「${list.name}」轉存為您的單人操作清單並退出協作！"
                    }
                    onFinished(true, msg)
                }.onFailure { e ->
                    onFinished(false, "轉換為單人清單失敗: ${e.localizedMessage}")
                }
            } finally {
                _isCollabBusy.value = false
            }
        }
    }

    fun joinSharedListByCode(
        rawCode: String,
        onFinished: (Boolean, String) -> Unit
    ) {
        if (isGuestMode) {
            onFinished(false, "請先登入 Google 帳號才能加入協作清單")
            return
        }
        val normalized = rawCode.trim().uppercase()
        val existingShared = ((listsState.value as? UiState.Success)?.data ?: emptyList())
            .find { it.isShared && it.inviteCode.equals(normalized, ignoreCase = true) }
        if (existingShared != null) {
            _selectedListId.value = existingShared.id
            onFinished(true, "您已經在「${existingShared.name}」協作清單中")
            return
        }
        viewModelScope.launch {
            _isCollabBusy.value = true
            try {
                val result = repository.joinSharedListByCode(currentUserId, currentActorName(), normalized)
                result.onSuccess { (listId, listName) ->
                    _selectedListId.value = listId
                    onFinished(true, "已成功加入「$listName」協作清單！")
                }.onFailure { e ->
                    onFinished(false, e.message ?: "加入失敗，請檢查邀請碼")
                }
            } finally {
                _isCollabBusy.value = false
            }
        }
    }

    fun regenerateInviteCode(
        list: ShoppingList,
        onFinished: (Boolean, String) -> Unit
    ) {
        if (isGuestMode || !list.isShared) return
        viewModelScope.launch {
            _isCollabBusy.value = true
            try {
                val result = repository.regenerateInviteCode(
                    userId = currentUserId,
                    listId = list.id,
                    oldCode = list.inviteCode,
                    listName = list.name
                )
                result.onSuccess { newCode ->
                    onFinished(true, "已更新邀請碼：$newCode")
                }.onFailure { e ->
                    onFinished(false, "更新邀請碼失敗: ${e.localizedMessage}")
                }
            } finally {
                _isCollabBusy.value = false
            }
        }
    }

    fun removeCollaborator(
        list: ShoppingList,
        member: SharedListMember,
        onFinished: (Boolean, String) -> Unit
    ) {
        if (isGuestMode || !list.isShared || list.ownerId != currentUserId || member.uid == currentUserId) return
        viewModelScope.launch {
            _isCollabBusy.value = true
            try {
                val result = repository.removeMemberFromSharedList(list.id, member.uid)
                result.onSuccess {
                    onFinished(true, "已移除協作者「${member.displayName}」")
                }.onFailure { e ->
                    onFinished(false, "移除協作者失敗: ${e.localizedMessage}")
                }
            } finally {
                _isCollabBusy.value = false
            }
        }
    }

    fun leaveSharedList(
        list: ShoppingList,
        onFinished: (Boolean, String) -> Unit
    ) {
        if (isGuestMode || !list.isShared || list.ownerId == currentUserId) return
        // 自己退出，唔使彈「被解除」通知
        selfRemovedSharedIds.add(list.id)
        viewModelScope.launch {
            _isCollabBusy.value = true
            try {
                val result = repository.leaveSharedList(currentUserId, list.id, currentActorName(), notifyOwner = true)
                result.onSuccess {
                    if (_selectedListId.value == list.id) {
                        _selectedListId.value = null
                    }
                    onFinished(true, "已退出「${list.name}」協作清單")
                }.onFailure { e ->
                    onFinished(false, "退出失敗: ${e.localizedMessage}")
                }
            } finally {
                _isCollabBusy.value = false
            }
        }
    }

    fun addItem(
        name: String,
        category: String,
        quantity: Int,
        unit: String,
        price: Double?,
        notes: String,
        storeName: String = "",
        isPurchased: Boolean = false,
        createdAt: Timestamp? = null,
        expiryDate: Timestamp? = null
    ) {
        val listId = _selectedListId.value
        if (listId == null) {
            _errorMessage.value = "請先建立至少一個清單，才能新增商品項目"
            return
        }
        addItemToLists(
            targetListIds = listOf(listId),
            name = name,
            category = category,
            quantity = quantity,
            unit = unit,
            price = price,
            notes = notes,
            storeName = storeName,
            isPurchased = isPurchased,
            createdAt = createdAt,
            expiryDate = expiryDate
        )
    }

    fun addItemToLists(
        targetListIds: List<String>,
        name: String,
        category: String,
        quantity: Int,
        unit: String,
        price: Double?,
        notes: String,
        storeName: String = "",
        isPurchased: Boolean = false,
        createdAt: Timestamp? = null,
        expiryDate: Timestamp? = null
    ) {
        val availableLists = if (isGuestMode) {
            _localLists.value
        } else {
            (listsState.value as? UiState.Success)?.data.orEmpty()
        }
        if (availableLists.isEmpty()) {
            _errorMessage.value = "請先建立至少一個清單，才能新增商品項目"
            return
        }
        val listMap = availableLists.associateBy { it.id }
        val resolvedIds = targetListIds.distinct().filter { it in listMap }
        if (resolvedIds.isEmpty()) {
            _errorMessage.value = "請至少選擇一個有效清單"
            return
        }

        val normalizedCategory = CategoryCatalog.sanitizeCategory(category)

        if (isGuestMode) {
            val baseTime = System.currentTimeMillis()
            val newItems = resolvedIds.mapIndexed { index, listId ->
                ShoppingItem(
                    id = "local_item_${baseTime}_${index}_${(100..999).random()}",
                    listId = listId,
                    name = name.ifBlank { "未命名品項" },
                    category = normalizedCategory,
                    quantity = quantity.coerceAtLeast(1),
                    unit = unit.ifBlank { "個" },
                    price = price,
                    isPurchased = isPurchased,
                    notes = notes,
                    storeName = storeName,
                    expiryDate = expiryDate,
                    createdAt = createdAt ?: Timestamp.now()
                )
            }
            _localItems.value = _localItems.value + newItems
            persistLocalChanges()
            return
        }

        viewModelScope.launch {
            var failedMessage: String? = null
            resolvedIds.forEach { listId ->
                val targetList = listMap[listId] ?: return@forEach
                val item = ShoppingItem(
                    id = "",
                    listId = listId,
                    name = name.ifBlank { "未命名品項" },
                    category = normalizedCategory,
                    quantity = quantity.coerceAtLeast(1),
                    unit = unit.ifBlank { "個" },
                    price = price,
                    isPurchased = isPurchased,
                    notes = notes,
                    storeName = storeName,
                    expiryDate = expiryDate,
                    createdAt = createdAt ?: Timestamp.now()
                )
                val result = if (targetList.isShared) {
                    repository.createSharedItem(currentUserId, currentActorName(), targetList.id, item)
                } else {
                    repository.createItem(currentUserId, item)
                }
                result.onFailure { e ->
                    failedMessage = "新增商品失敗: ${e.localizedMessage}"
                }
            }
            if (failedMessage != null) {
                _errorMessage.value = failedMessage
            }
        }
    }

    fun saveEditedItemToLists(
        originalItem: ShoppingItem,
        updatedItem: ShoppingItem,
        targetListIds: List<String>
    ) {
        val cleanIds = targetListIds.distinct()
        if (cleanIds.isEmpty()) {
            _errorMessage.value = "請至少選擇一個清單"
            return
        }
        val keepInOriginalList = originalItem.listId in cleanIds
        val additionalListIds = cleanIds.filter { it != originalItem.listId }

        if (keepInOriginalList) {
            updateItem(updatedItem)
        } else {
            // Moved out of original list into newly chosen list(s)
            deleteItem(originalItem.id)
        }

        val idsToCreate = if (keepInOriginalList) additionalListIds else cleanIds
        if (idsToCreate.isNotEmpty()) {
            addItemToLists(
                targetListIds = idsToCreate,
                name = updatedItem.name,
                category = updatedItem.category,
                quantity = updatedItem.quantity,
                unit = updatedItem.unit,
                price = updatedItem.price,
                notes = updatedItem.notes,
                isPurchased = updatedItem.isPurchased,
                createdAt = updatedItem.createdAt,
                expiryDate = updatedItem.expiryDate
            )
        }
    }

    fun quickAddPreset(preset: PresetItem) {
        addItem(
            name = preset.name,
            category = preset.category,
            quantity = 1,
            unit = preset.unit,
            price = preset.estimatedPrice,
            notes = ""
        )
    }

    fun updateItem(item: ShoppingItem) {
        if (isGuestMode) {
            _localItems.value = _localItems.value.map { if (it.id == item.id) item else it }
            persistLocalChanges()
            return
        }
        val allLists = (listsState.value as? UiState.Success)?.data.orEmpty()
        val targetList = allLists.find { it.id == item.listId } ?: selectedListInfo()
        val isShared = targetList?.isShared == true && targetList.id == item.listId
        viewModelScope.launch {
            val result = if (isShared) {
                repository.updateSharedItem(currentUserId, currentActorName(), item.listId, item)
            } else {
                repository.updateItem(currentUserId, item)
            }
            result.onSuccess { refreshStoreFilterItems() }
            result.onFailure { e ->
                _errorMessage.value = "更新品項失敗: ${e.localizedMessage}"
            }
        }
    }

    fun toggleItemPurchased(itemId: String, currentPurchased: Boolean) {
        if (isGuestMode) {
            _localItems.value = _localItems.value.map {
                if (it.id == itemId) it.copy(isPurchased = !currentPurchased) else it
            }
            persistLocalChanges()
            return
        }
        val targetList = findItemList(itemId)
        viewModelScope.launch {
            val result = if (targetList?.isShared == true) {
                repository.toggleSharedItemPurchased(
                    userId = currentUserId,
                    userName = currentActorName(),
                    listId = targetList.id,
                    itemId = itemId,
                    isPurchased = !currentPurchased
                )
            } else {
                repository.toggleItemPurchased(currentUserId, itemId, !currentPurchased)
            }
            result.onSuccess { refreshStoreFilterItems() }
            result.onFailure { e ->
                _errorMessage.value = "更新狀態失敗: ${e.localizedMessage}"
            }
        }
    }

    fun adjustItemQuantity(item: ShoppingItem, delta: Int) {
        val newQty = (item.quantity + delta).coerceAtLeast(1)
        if (newQty != item.quantity) {
            updateItem(item.copy(quantity = newQty))
        }
    }

    fun deleteItem(itemId: String) {
        if (isGuestMode) {
            _localItems.value = _localItems.value.filterNot { it.id == itemId }
            persistLocalChanges()
            return
        }
        val targetList = findItemList(itemId)
        viewModelScope.launch {
            val result = if (targetList?.isShared == true) {
                repository.deleteSharedItem(targetList.id, itemId)
            } else {
                repository.deleteItem(currentUserId, itemId)
            }
            result.onSuccess { refreshStoreFilterItems() }
            result.onFailure { e ->
                _errorMessage.value = "刪除品項失敗: ${e.localizedMessage}"
            }
        }
    }

    fun clearPurchasedItems(items: List<ShoppingItem>) {
        if (isGuestMode) {
            val purchasedIds = items.filter { it.isPurchased }.map { it.id }.toSet()
            _localItems.value = _localItems.value.filterNot { it.id in purchasedIds }
            persistLocalChanges()
            return
        }
        val targetList = selectedListInfo()
        viewModelScope.launch {
            val purchased = items.filter { it.isPurchased }
            purchased.forEach { item ->
                if (targetList?.isShared == true) {
                    repository.deleteSharedItem(targetList.id, item.id)
                } else {
                    repository.deleteItem(currentUserId, item.id)
                }
            }
        }
    }

    fun setStorageCategoryFilter(category: String) {
        _storageCategoryFilter.value = category
    }

    fun setStorageSearchQuery(query: String) {
        _storageSearchQuery.value = query
    }

    fun addStorageItem(
        name: String,
        category: String,
        quantity: Int,
        unit: String,
        notes: String,
        // v54.20：存放商品到期日（本地 only，唔經 Firestore；context 用嚟存本地 JSON）
        expiryDateMillis: Long? = null,
        context: Context? = null
    ) {
        val now = Timestamp.now()
        val cleanName = name.trim().ifBlank { "未命名商品" }.take(100)
        val item = StorageItem(
            id = if (isGuestMode) "local_storage_${System.currentTimeMillis()}_${(100..999).random()}" else "",
            userId = currentUserId,
            name = cleanName,
            category = CategoryCatalog.sanitizeCategory(category),
            quantity = quantity.coerceIn(0, 99999),
            unit = unit.trim().ifBlank { "個" }.take(20),
            notes = notes.trim().take(500),
            createdAt = now,
            updatedAt = now
        )
        if (isGuestMode) {
            _localStorageItems.value = _localStorageItems.value + item
            persistLocalStorageChanges()
            if (expiryDateMillis != null && context != null) {
                saveStorageExpiry(context, item.id, expiryDateMillis)
            }
            return
        }
        viewModelScope.launch {
            val result = repository.createStorageItem(currentUserId, item)
            result.onSuccess { newId ->
                if (expiryDateMillis != null && context != null) {
                    saveStorageExpiry(context, newId, expiryDateMillis)
                }
            }
            result.onFailure { e ->
                _errorMessage.value = "新增存放商品失敗: ${e.localizedMessage}"
            }
        }
    }

    fun updateStorageItem(item: StorageItem) {
        val cleanName = item.name.trim().ifBlank { "未命名商品" }.take(100)
        val updated = item.copy(
            name = cleanName,
            category = CategoryCatalog.sanitizeCategory(item.category),
            quantity = item.quantity.coerceIn(0, 99999),
            unit = item.unit.trim().ifBlank { "個" }.take(20),
            notes = item.notes.trim().take(500),
            updatedAt = Timestamp.now()
        )
        if (isGuestMode) {
            _localStorageItems.value = _localStorageItems.value.map { if (it.id == updated.id) updated else it }
            persistLocalStorageChanges()
            return
        }
        viewModelScope.launch {
            val result = repository.updateStorageItem(currentUserId, updated)
            result.onFailure { e ->
                _errorMessage.value = "更新存放商品失敗: ${e.localizedMessage}"
            }
        }
    }

    fun adjustStorageQuantity(item: StorageItem, delta: Int) {
        val newQty = (item.quantity + delta).coerceIn(0, 99999)
        if (newQty != item.quantity) {
            updateStorageItem(item.copy(quantity = newQty))
        }
    }

    fun deleteStorageItem(itemId: String, context: Context? = null) {
        // v54.20：刪除存放商品時，一併清走佢嘅本地到期日
        if (context != null) {
            saveStorageExpiry(context, itemId, null)
        }
        if (isGuestMode) {
            _localStorageItems.value = _localStorageItems.value.filterNot { it.id == itemId }
            persistLocalStorageChanges()
            return
        }
        viewModelScope.launch {
            val result = repository.deleteStorageItem(currentUserId, itemId)
            result.onFailure { e ->
                _errorMessage.value = "刪除存放商品失敗: ${e.localizedMessage}"
            }
        }
    }

    fun addStorageItemToShoppingList(storageItem: StorageItem): Boolean {
        val availableLists = if (isGuestMode) {
            _localLists.value
        } else {
            (listsState.value as? UiState.Success)?.data.orEmpty()
        }
        if (availableLists.isEmpty() || _selectedListId.value == null) {
            _errorMessage.value = "請先建立至少一個清單，才能加入記住買"
            return false
        }
        addItem(
            name = storageItem.name,
            category = storageItem.category,
            quantity = 1,
            unit = storageItem.unit,
            price = null,
            notes = storageItem.notes
        )
        return true
    }

    private suspend fun fetchAllCurrentData(): Triple<List<ShoppingList>, List<ShoppingItem>, List<StorageItem>> {
        return if (isGuestMode) {
            val lists = _localLists.value.distinctBy { it.id }
            val validListIds = lists.map { it.id }.toSet()
            val items = _localItems.value
                .distinctBy { it.id }
                .filter { it.listId in validListIds }
            Triple(lists, items, _localStorageItems.value)
        } else {
            val activeLists = (listsState.value as? UiState.Success)?.data.orEmpty()
            val activeItems = (rawItemsState.value as? UiState.Success)?.data.orEmpty()
            val activeStorage = (storageItemsState.value as? UiState.Success)?.data.orEmpty()

            val remotePairResult = runCatching { repository.getAllUserData(currentUserId) }
            val remoteStorageResult = runCatching { repository.getAllStorageItems(currentUserId) }

            val remotePair = remotePairResult.getOrNull()
            if (remotePair == null && activeLists.isEmpty()) {
                throw remotePairResult.exceptionOrNull() ?: IllegalStateException("無法讀取雲端清單資料")
            }

            val lists = ((remotePair?.first.orEmpty()) + activeLists).distinctBy { it.id }
            val validListIds = lists.map { it.id }.toSet()
            val items = ((remotePair?.second.orEmpty()) + activeItems)
                .distinctBy { it.id }
                .filter { it.listId in validListIds }
            val storage = ((remoteStorageResult.getOrNull().orEmpty()) + activeStorage).distinctBy { it.id }
            Triple(lists, items, storage)
        }
    }

    private fun formatRestoreError(error: Throwable?): String {
        val raw = error?.message ?: error?.localizedMessage ?: "未知錯誤"
        val isPermissionDenied = generateSequence(error) { it.cause }
            .filterIsInstance<com.google.firebase.firestore.FirebaseFirestoreException>()
            .any { it.code == com.google.firebase.firestore.FirebaseFirestoreException.Code.PERMISSION_DENIED } ||
            raw.contains("PERMISSION_DENIED", ignoreCase = true) ||
            raw.contains("Missing or insufficient permissions", ignoreCase = true)
        return if (isPermissionDenied) {
            "沒有寫入資料庫權限（請確認已登入 Google 帳號，或先更新／重新連結帳戶）"
        } else {
            raw
        }
    }

    private fun formatRestoreSuccessMessage(prefix: String, summary: RestoreSummary): String {
        return if (summary.listCount == 0 && summary.itemCount == 0 && summary.storageCount > 0) {
            "$prefix！已回復 ${summary.storageCount} 個居家存放商品"
        } else {
            "$prefix！已回復 ${summary.listCount} 個清單 / ${summary.itemCount} 個商品"
        }
    }

    private suspend fun restoreAllData(payload: ShoppingBackupPayload): Result<RestoreSummary> {
        if (payload.lists.isEmpty() && payload.items.isEmpty() && payload.storageItems.isEmpty()) {
            return Result.failure(IllegalArgumentException("此備份檔內容為空（0 個清單 / 0 個商品）"))
        }
        return if (isGuestMode) {
            val restoredLists = payload.lists.map { it.toShoppingList() }
            val rawItems = payload.items.map { it.toShoppingItem() }
            val storageItems = payload.storageItems.map { it.toStorageItem() }

            var restoredListCount = restoredLists.size
            val finalLists: List<ShoppingList> = when {
                restoredLists.isNotEmpty() -> restoredLists
                rawItems.isNotEmpty() && _localLists.value.isNotEmpty() -> _localLists.value
                rawItems.isNotEmpty() -> {
                    restoredListCount = 1
                    listOf(
                        ShoppingList(
                            id = "local_list_${System.currentTimeMillis()}",
                            userId = currentUserId,
                            name = "日常清單",
                            colorHex = "#8B5CF6",
                            iconName = "cart",
                            budget = 300.0
                        )
                    )
                }
                else -> emptyList()
            }

            val validListIds = finalLists.map { it.id }.toSet()
            val fallbackListId = finalLists.firstOrNull()?.id
            val finalItems = if (fallbackListId == null) {
                emptyList()
            } else {
                rawItems.map { item ->
                    if (item.listId in validListIds) item else item.copy(listId = fallbackListId)
                }
            }

            if (restoredLists.isNotEmpty() || finalLists.isNotEmpty()) {
                _localLists.value = finalLists
            }
            _localItems.value = finalItems
            if (payload.storageItems.isNotEmpty()) {
                _localStorageItems.value = storageItems
                persistLocalStorageChanges()
            }
            _selectedListId.value = finalLists.firstOrNull()?.id
            persistLocalChanges()
            Result.success(
                RestoreSummary(
                    listCount = restoredListCount,
                    itemCount = finalItems.size,
                    storageCount = storageItems.size
                )
            )
        } else {
            repository.restoreUserData(currentUserId, payload)
        }
    }

    // Google Drive Backup State & Operations
    private val _isBackingUp = MutableStateFlow(false)
    val isBackingUp = _isBackingUp.asStateFlow()

    private val _isWeeklyBackupEnabled = MutableStateFlow(false)
    val isWeeklyBackupEnabled = _isWeeklyBackupEnabled.asStateFlow()

    private val _lastBackupInfo = MutableStateFlow<LastBackupInfo?>(null)
    val lastBackupInfo = _lastBackupInfo.asStateFlow()

    private val _lastLocalBackupInfo = MutableStateFlow<LastBackupInfo?>(null)
    val lastLocalBackupInfo = _lastLocalBackupInfo.asStateFlow()

    fun loadBackupPreferences(context: Context) {
        val prefs = BackupPreferences(context)
        _isWeeklyBackupEnabled.value = prefs.isWeeklyBackupEnabled
        _lastBackupInfo.value = prefs.getLastBackupInfo()
        _lastLocalBackupInfo.value = prefs.getLastLocalBackupInfo()
    }

    // ⚡ 一鍵快速備份到手機本機儲存
    fun performQuickLocalBackup(
        context: Context,
        onFinished: (Boolean, String) -> Unit
    ) {
        viewModelScope.launch {
            _isBackingUp.value = true
            try {
                val (lists, items, storageItems) = fetchAllCurrentData()
                val user = Firebase.auth.currentUser
                val payload = ShoppingBackupPayload.createClean(
                    userId = currentUserId,
                    userEmail = user?.email ?: if (isGuestMode) "本機離線訪客" else null,
                    lists = lists,
                    items = items,
                    storageItems = storageItems
                )

                val moshi = Moshi.Builder().add(KotlinJsonAdapterFactory()).build()
                val jsonString = moshi.adapter(ShoppingBackupPayload::class.java).toJson(payload)

                val localFile = File(context.filesDir, BackupPreferences.LOCAL_BACKUP_FILE_NAME)
                localFile.writeText(jsonString, Charsets.UTF_8)

                val prefs = BackupPreferences(context)
                prefs.recordLocalBackupSuccess(payload.totalLists, payload.totalItems)
                _lastLocalBackupInfo.value = prefs.getLastLocalBackupInfo()

                onFinished(true, "本機一鍵備份成功！已在手機儲存 ${payload.totalLists} 個清單 / ${payload.totalItems} 個商品")
            } catch (e: Exception) {
                Log.e("ShoppingVM", "Local backup failed", e)
                onFinished(false, "本機備份失敗: ${e.localizedMessage}")
            } finally {
                _isBackingUp.value = false
            }
        }
    }

    // ⚡ 一鍵從手機本機快速還原
    fun performQuickLocalRestore(
        context: Context,
        onFinished: (Boolean, String) -> Unit
    ) {
        viewModelScope.launch {
            _isBackingUp.value = true
            try {
                val localFile = File(context.filesDir, BackupPreferences.LOCAL_BACKUP_FILE_NAME)
                if (!localFile.exists()) {
                    onFinished(false, "找不到手機本機備份檔，請先執行一鍵備份")
                    return@launch
                }
                val jsonString = localFile.readText(Charsets.UTF_8)
                val moshi = Moshi.Builder().add(KotlinJsonAdapterFactory()).build()
                val payload = moshi.adapter(ShoppingBackupPayload::class.java).fromJson(jsonString)
                if (payload == null) {
                    onFinished(false, "本機備份檔解析失敗")
                    return@launch
                }

                val restoreResult = restoreAllData(payload)
                val summary = restoreResult.getOrNull()
                if (summary != null) {
                    onFinished(true, formatRestoreSuccessMessage("本機還原成功", summary))
                } else {
                    onFinished(false, "還原失敗: ${formatRestoreError(restoreResult.exceptionOrNull())}")
                }
            } catch (e: Exception) {
                Log.e("ShoppingVM", "Local restore failed", e)
                onFinished(false, "本機還原異常: ${e.localizedMessage}")
            } finally {
                _isBackingUp.value = false
            }
        }
    }

    // 📥 匯出備份檔案至手機自選檔案目錄 (SAF Uri)
    fun exportBackupToUri(
        context: Context,
        uri: Uri,
        onFinished: (Boolean, String) -> Unit
    ) {
        viewModelScope.launch {
            _isBackingUp.value = true
            try {
                val (lists, items, storageItems) = fetchAllCurrentData()
                val user = Firebase.auth.currentUser
                val payload = ShoppingBackupPayload.createClean(
                    userId = currentUserId,
                    userEmail = user?.email ?: if (isGuestMode) "本機離線訪客" else null,
                    lists = lists,
                    items = items,
                    storageItems = storageItems
                )

                val moshi = Moshi.Builder().add(KotlinJsonAdapterFactory()).build()
                val jsonString = moshi.adapter(ShoppingBackupPayload::class.java).toJson(payload)

                context.contentResolver.openOutputStream(uri)?.use { os ->
                    os.write(jsonString.toByteArray(Charsets.UTF_8))
                    os.flush()
                } ?: throw IllegalStateException("無法寫入選取的儲存空間")

                val prefs = BackupPreferences(context)
                prefs.recordLocalBackupSuccess(payload.totalLists, payload.totalItems)
                _lastLocalBackupInfo.value = prefs.getLastLocalBackupInfo()

                onFinished(true, "已成功將備份儲存至手機檔案！（${payload.totalLists} 個清單 / ${payload.totalItems} 個商品）")
            } catch (e: Exception) {
                Log.e("ShoppingVM", "Export to URI failed", e)
                onFinished(false, "匯出失敗: ${e.localizedMessage}")
            } finally {
                _isBackingUp.value = false
            }
        }
    }

    // 📤 從手機自選檔案目錄讀取並還原 (SAF Uri)
    fun importBackupFromUri(
        context: Context,
        uri: Uri,
        onFinished: (Boolean, String) -> Unit
    ) {
        viewModelScope.launch {
            _isBackingUp.value = true
            try {
                val jsonString = context.contentResolver.openInputStream(uri)?.use { input ->
                    input.bufferedReader(Charsets.UTF_8).readText()
                } ?: throw IllegalStateException("無法讀取選取的檔案")

                val moshi = Moshi.Builder().add(KotlinJsonAdapterFactory()).build()
                val payload = moshi.adapter(ShoppingBackupPayload::class.java).fromJson(jsonString)
                if (payload == null) {
                    onFinished(false, "檔案格式錯誤，請選擇有效的記住買備份 JSON 檔案")
                    return@launch
                }

                val restoreResult = restoreAllData(payload)
                val summary = restoreResult.getOrNull()
                if (summary != null) {
                    onFinished(true, formatRestoreSuccessMessage("從手機檔案還原成功", summary))
                } else {
                    onFinished(false, "還原失敗: ${formatRestoreError(restoreResult.exceptionOrNull())}")
                }
            } catch (e: Exception) {
                Log.e("ShoppingVM", "Import from URI failed", e)
                onFinished(false, "讀取檔案失敗: ${e.localizedMessage}")
            } finally {
                _isBackingUp.value = false
            }
        }
    }

    // 產生備份 JSON 字串以供分享
    fun getBackupJsonForSharing(onReady: (String?) -> Unit) {
        viewModelScope.launch {
            try {
                val (lists, items, storageItems) = fetchAllCurrentData()
                val user = Firebase.auth.currentUser
                val payload = ShoppingBackupPayload.createClean(
                    userId = currentUserId,
                    userEmail = user?.email ?: if (isGuestMode) "本機離線訪客" else null,
                    lists = lists,
                    items = items,
                    storageItems = storageItems
                )
                val moshi = Moshi.Builder().add(KotlinJsonAdapterFactory()).build()
                val jsonString = moshi.adapter(ShoppingBackupPayload::class.java).toJson(payload)
                onReady(jsonString)
            } catch (e: Exception) {
                Log.e("ShoppingVM", "Generate share json failed", e)
                onReady(null)
            }
        }
    }

    fun toggleWeeklyBackup(context: Context, enable: Boolean) {
        val prefs = BackupPreferences(context)
        prefs.isWeeklyBackupEnabled = enable
        prefs.updateWeeklyBackupSchedule(context, enable)
        _isWeeklyBackupEnabled.value = enable
    }

    fun performManualBackup(
        context: Context,
        accessToken: String,
        onFinished: (Boolean, String) -> Unit
    ) {
        viewModelScope.launch {
            _isBackingUp.value = true
            try {
                val (lists, items, storageItems) = fetchAllCurrentData()
                val user = Firebase.auth.currentUser
                val payload = ShoppingBackupPayload.createClean(
                    userId = currentUserId,
                    userEmail = user?.email ?: if (isGuestMode) "本機離線訪客" else null,
                    lists = lists,
                    items = items,
                    storageItems = storageItems
                )

                val moshi = Moshi.Builder().add(KotlinJsonAdapterFactory()).build()
                val jsonString = moshi.adapter(ShoppingBackupPayload::class.java).toJson(payload)

                val driveService = GoogleDriveService()
                val result = driveService.uploadBackup(accessToken, jsonString)

                if (result.isSuccess) {
                    val prefs = BackupPreferences(context)
                    prefs.recordBackupSuccess(payload.totalLists, payload.totalItems, "手動備份成功")
                    _lastBackupInfo.value = prefs.getLastBackupInfo()
                    onFinished(true, "備份成功！已備份 ${payload.totalLists} 個清單 / ${payload.totalItems} 個商品至 Google Drive")
                } else {
                    val err = result.exceptionOrNull()?.message ?: "上傳失敗"
                    BackupPreferences(context).recordBackupFailure(err)
                    _lastBackupInfo.value = BackupPreferences(context).getLastBackupInfo()
                    onFinished(false, "備份失敗: $err")
                }
            } catch (e: Exception) {
                Log.e("ShoppingVM", "Manual backup failed", e)
                onFinished(false, "備份異常: ${e.localizedMessage}")
            } finally {
                _isBackingUp.value = false
            }
        }
    }

    fun performRestoreFromDrive(
        context: Context,
        accessToken: String,
        onFinished: (Boolean, String) -> Unit
    ) {
        viewModelScope.launch {
            _isBackingUp.value = true
            try {
                val driveService = GoogleDriveService()
                val downloadResult = driveService.downloadBackup(accessToken)
                if (downloadResult.isFailure) {
                    val err = downloadResult.exceptionOrNull()?.message ?: "下載失敗"
                    onFinished(false, "無法下載備份: $err")
                    return@launch
                }
                val jsonString = downloadResult.getOrNull() ?: ""
                val moshi = Moshi.Builder().add(KotlinJsonAdapterFactory()).build()
                val payload = moshi.adapter(ShoppingBackupPayload::class.java).fromJson(jsonString)
                if (payload == null) {
                    onFinished(false, "備份檔案解析失敗")
                    return@launch
                }

                val restoreResult = restoreAllData(payload)
                val summary = restoreResult.getOrNull()
                if (summary != null) {
                    onFinished(true, formatRestoreSuccessMessage("還原成功", summary))
                } else {
                    onFinished(false, "還原失敗: ${formatRestoreError(restoreResult.exceptionOrNull())}")
                }
            } catch (e: Exception) {
                Log.e("ShoppingVM", "Restore failed", e)
                onFinished(false, "還原異常: ${e.localizedMessage}")
            } finally {
                _isBackingUp.value = false
            }
        }
    }

    // ==================== v54.20 價錢走勢＋存貨到期日（本地儲存） ====================
    // 價錢歷史同存貨到期日只存喺手機（filesDir 嘅 JSON），唔寫 Firestore，
    // 所以唔使改 schema / rules。價錢歷史係誠實累積：只記錄實際查到嘅價錢，
    // 唔會捏造或者補填。

    private val _priceHistories = MutableStateFlow<Map<String, List<PriceHistoryPoint>>>(emptyMap())
    val priceHistories = _priceHistories.asStateFlow()

    private val _storageExpiries = MutableStateFlow<Map<String, Long>>(emptyMap())
    val storageExpiries = _storageExpiries.asStateFlow()

    // v54.22：存貨低水位提醒設定（本地 only）
    private val _lowStockSettings = MutableStateFlow(LowStockSettings())
    val lowStockSettings = _lowStockSettings.asStateFlow()

    /** App 啟動／主頁載入時，讀返本地價錢歷史＋存貨到期日。 */
    fun warmUpLocalTrendData(context: Context) {
        val appCtx = context.applicationContext ?: context
        viewModelScope.launch(Dispatchers.IO) {
            _priceHistories.value = runCatching { PriceHistoryStore(appCtx).loadAll() }.getOrElse { emptyMap() }
            _storageExpiries.value = runCatching { StorageExpiryStore(appCtx).loadAll() }.getOrElse { emptyMap() }
            _lowStockSettings.value = runCatching { LowStockStore(appCtx).load() }.getOrElse { LowStockSettings() }
        }
    }

    private fun persistLowStockSettings(context: Context) {
        val appCtx = context.applicationContext ?: context
        val snapshot = _lowStockSettings.value
        viewModelScope.launch(Dispatchers.IO) {
            runCatching { LowStockStore(appCtx).save(snapshot) }
        }
    }

    /** 設定一件存貨嘅低水位提醒水平（0–99；預設 1）。 */
    fun setLowStockThreshold(context: Context, itemId: String, threshold: Int) {
        if (itemId.isBlank()) return
        val current = _lowStockSettings.value
        _lowStockSettings.value = current.copy(
            thresholds = current.thresholds + (itemId to threshold.coerceIn(0, 99))
        )
        persistLowStockSettings(context)
    }

    /** 開／關「低水位自動加入購物清單」。 */
    fun setLowStockAutoAdd(context: Context, enabled: Boolean) {
        _lowStockSettings.value = _lowStockSettings.value.copy(autoAddEnabled = enabled)
        persistLowStockSettings(context)
    }

    /**
     * v54.22 低水位自動加入：開咗自動加入嗰陣，存貨數量跌到提醒水平
     * （或以下）就自動加入目前清單，每次低水位只加一次；清單已經有
     * 同名未買項目就唔重複加。數量升返過水平會重置，下次再跌會再加。
     */
    fun checkLowStockAutoAdd(
        context: Context,
        storageItems: List<StorageItem>,
        currentListItemNames: Set<String>
    ) {
        val settings = _lowStockSettings.value
        if (!settings.autoAddEnabled) return
        if (_selectedListId.value == null) return

        var autoAdded = settings.autoAddedItemIds
        var changed = false
        storageItems.forEach { item ->
            val isLow = item.quantity <= settings.thresholdFor(item.id)
            if (!isLow) {
                if (item.id in autoAdded) {
                    autoAdded = autoAdded - item.id
                    changed = true
                }
            } else if (item.id !in autoAdded) {
                if (item.name !in currentListItemNames) {
                    addItem(
                        name = item.name,
                        category = item.category,
                        quantity = 1,
                        unit = item.unit,
                        price = null,
                        notes = "存貨低水位自動加入（剩 ${item.quantity} ${item.unit}）"
                    )
                }
                autoAdded = autoAdded + item.id
                changed = true
            }
        }
        if (changed) {
            _lowStockSettings.value = settings.copy(autoAddedItemIds = autoAdded)
            persistLowStockSettings(context)
        }
    }

    // v54.25：消委會歷史價回填狀態
    private val _opwBackfillState = MutableStateFlow(OpwBackfillUiState.IDLE)
    val opwBackfillState = _opwBackfillState.asStateFlow()
    private var opwBackfillRunning = false

    /**
     * 開價錢走勢圖時檢查使唔使回填：OPW 商品＋本地點數少過 14 先做。
     * 未同意過就先問（約 10MB 下載，唔靜靜雞下載）；拒絕過就顯示
     * 一個細掣畀用戶之後自己撳，唔次次彈。同意咗就背景下載。
     */
    fun onPriceTrendOpened(context: Context, watch: PriceWatchItem) {
        val appCtx = context.applicationContext ?: context
        viewModelScope.launch(Dispatchers.IO) {
            val backfill = OpwHistoryBackfill(appCtx)
            val localCount = PriceHistoryStore(appCtx).localPointCount(watch.id)
            if (!backfill.isEligible(watch, localCount)) {
                if (_opwBackfillState.value != OpwBackfillUiState.LOADING) {
                    _opwBackfillState.value = OpwBackfillUiState.IDLE
                }
                return@launch
            }
            val state = backfill.loadState()
            when {
                state.consentGranted -> startOpwBackfill(appCtx)
                state.consentDeclined -> _opwBackfillState.value = OpwBackfillUiState.DECLINED
                else -> _opwBackfillState.value = OpwBackfillUiState.NEEDS_CONSENT
            }
        }
    }

    /** 用戶同意下載回填（首次同意或之後撳載入掣）。 */
    fun acceptOpwBackfill(context: Context) {
        val appCtx = context.applicationContext ?: context
        viewModelScope.launch(Dispatchers.IO) {
            OpwHistoryBackfill(appCtx).grantConsent()
            startOpwBackfill(appCtx)
        }
    }

    /** 用戶暫時唔下載：記低，之後唔再彈，只留一個細掣。 */
    fun declineOpwBackfill(context: Context) {
        val appCtx = context.applicationContext ?: context
        viewModelScope.launch(Dispatchers.IO) {
            OpwHistoryBackfill(appCtx).declineConsent()
            _opwBackfillState.value = OpwBackfillUiState.DECLINED
        }
    }

    private fun startOpwBackfill(appCtx: Context) {
        synchronized(this) {
            if (opwBackfillRunning) return
            opwBackfillRunning = true
        }
        _opwBackfillState.value = OpwBackfillUiState.LOADING
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val ok = runCatching {
                    OpwHistoryBackfill(appCtx).run(priceWatches.value)
                }.getOrElse { e ->
                    Log.w("ShoppingVM", "OPW backfill failed", e)
                    false
                }
                _priceHistories.value = PriceHistoryStore(appCtx).loadAll()
                _opwBackfillState.value =
                    if (ok) OpwBackfillUiState.DONE else OpwBackfillUiState.UNAVAILABLE
            } finally {
                synchronized(this@ShoppingViewModel) { opwBackfillRunning = false }
            }
        }
    }

    /** 查價成功後，為每個有價錢嘅追蹤商品記錄一個快照（每日一個點）。 */
    private fun recordPriceHistorySnapshots(context: Context, watches: List<PriceWatchItem>) {
        if (watches.isEmpty()) return
        val appCtx = context.applicationContext ?: context
        viewModelScope.launch(Dispatchers.IO) {
            val store = PriceHistoryStore(appCtx)
            var changed = false
            watches.forEach { watch ->
                if (watch.id.isBlank()) return@forEach
                val recorded = store.recordSnapshot(
                    watchId = watch.id,
                    wellcomePrice = watch.lastWellcomePrice,
                    parknshopPrice = watch.lastParknshopPrice,
                    lowestPrice = watch.lastLowestPrice,
                    atMillis = watch.lastCheckedAtMillis.takeIf { it > 0 } ?: System.currentTimeMillis()
                )
                if (recorded) changed = true
            }
            if (changed) {
                _priceHistories.value = store.loadAll()
            }
        }
    }

    /** 儲存／清除一件存放商品嘅到期日（本地 only）。 */
    fun saveStorageExpiry(context: Context, itemId: String, expiryDateMillis: Long?) {
        if (itemId.isBlank()) return
        _storageExpiries.value = if (expiryDateMillis == null) {
            _storageExpiries.value - itemId
        } else {
            _storageExpiries.value + (itemId to expiryDateMillis)
        }
        val appCtx = context.applicationContext ?: context
        viewModelScope.launch(Dispatchers.IO) {
            val store = StorageExpiryStore(appCtx)
            if (expiryDateMillis == null) {
                store.clearExpiry(itemId)
            } else {
                store.saveExpiry(itemId, expiryDateMillis)
            }
        }
    }

    // ==================== Price Monitor (PARKnSHOP & Wellcome Deal Tracker) ====================

    private fun saveWatchSnapshot(context: Context, list: List<PriceWatchItem>) {
        if (isGuestMode) {
            _localPriceWatches.value = list.sortedWith(
                compareByDescending<PriceWatchItem> { it.hasDealAlert }
                    .thenByDescending { it.isUnreadAlert }
                    .thenByDescending { it.createdAtMillisOrNow() }
            )
        }
        localStore?.savePriceWatches(currentUserId, list)
        PriceMonitorScheduler.syncSchedule(
            context = context,
            enabled = _priceMonitorNotificationsEnabled.value,
            hasWatchedItems = list.isNotEmpty() ||
                LocalShoppingStorage(context.applicationContext)
                    .loadSubscribedKeywords().isNotEmpty()
        )
    }

    private fun PriceWatchItem.createdAtMillisOrNow(): Long =
        createdAt?.toDate()?.time ?: lastCheckedAtMillis

    fun syncPriceMonitorSchedule(context: Context) {
        PriceMonitorScheduler.syncSchedule(
            context = context,
            enabled = _priceMonitorNotificationsEnabled.value,
            hasWatchedItems = priceWatches.value.isNotEmpty() ||
                LocalShoppingStorage(context.applicationContext)
                    .loadSubscribedKeywords().isNotEmpty()
        )
    }

    fun setPriceMonitorNotifications(context: Context, enabled: Boolean) {
        _priceMonitorNotificationsEnabled.value = enabled
        localStore?.setPriceMonitorNotificationsEnabled(enabled)
        PriceMonitorScheduler.syncSchedule(
            context = context,
            enabled = enabled,
            hasWatchedItems = priceWatches.value.isNotEmpty() ||
                LocalShoppingStorage(context.applicationContext)
                    .loadSubscribedKeywords().isNotEmpty()
        )
    }

    fun toggleWatchFromComparison(
        context: Context,
        result: ProductPriceResult,
        searchKeyword: String = "",
        targetPrice: Double? = null,
        onResult: ((added: Boolean, watch: PriceWatchItem) -> Unit)? = null
    ) {
        viewModelScope.launch {
            val currentList = priceWatches.value
            val existing = currentList.firstOrNull { w ->
                (result.itemCode.isNotBlank() && w.itemCode.equals(result.itemCode, ignoreCase = true)) ||
                    w.productName.equals(result.productName, ignoreCase = true)
            }
            if (existing != null) {
                if (isGuestMode) {
                    saveWatchSnapshot(context, currentList.filterNot { it.id == existing.id })
                } else {
                    repository.deletePriceWatch(currentUserId, existing.id)
                    saveWatchSnapshot(context, currentList.filterNot { it.id == existing.id })
                }
                onResult?.invoke(false, existing)
            } else {
                val built = PriceMonitorEngine.buildWatchFromComparison(
                    result = result,
                    userId = currentUserId,
                    targetPrice = targetPrice,
                    searchKeywordOverride = searchKeyword
                )
                val newId = if (isGuestMode) {
                    "watch_${java.util.UUID.randomUUID().toString().take(12)}"
                } else {
                    repository.createPriceWatch(currentUserId, built).getOrElse {
                        "watch_${java.util.UUID.randomUUID().toString().take(12)}"
                    }
                }
                val saved = built.copy(id = newId)
                saveWatchSnapshot(context, listOf(saved) + currentList)
                onResult?.invoke(true, saved)
            }
        }
    }

    fun addManualPriceWatch(
        context: Context,
        keyword: String,
        targetPrice: Double? = null,
        onFinished: ((Boolean, String) -> Unit)? = null
    ) {
        val cleanKeyword = keyword.trim()
        if (cleanKeyword.isBlank()) return
        viewModelScope.launch {
            _isCheckingPriceWatches.value = true
            try {
                val existingList = priceWatches.value
                val duplicate = existingList.firstOrNull {
                    it.searchKeyword.equals(cleanKeyword, ignoreCase = true) ||
                        it.productName.equals(cleanKeyword, ignoreCase = true)
                }
                val repo = SupermarketPriceRepository(context.applicationContext)
                val searchRes = repo.searchPricesWithFallbacks(cleanKeyword)
                val topMatch = searchRes.getOrNull()?.results?.firstOrNull()

                val baseWatch = if (topMatch != null) {
                    PriceMonitorEngine.buildWatchFromComparison(
                        result = topMatch,
                        userId = currentUserId,
                        targetPrice = targetPrice,
                        searchKeywordOverride = cleanKeyword
                    )
                } else {
                    PriceWatchItem(
                        userId = currentUserId,
                        productName = cleanKeyword,
                        searchKeyword = cleanKeyword,
                        targetPrice = targetPrice,
                        lastCheckedAtMillis = System.currentTimeMillis()
                    )
                }

                val finalItem = if (duplicate != null) {
                    val merged = baseWatch.copy(id = duplicate.id)
                    if (!isGuestMode) {
                        repository.updatePriceWatch(currentUserId, merged)
                    }
                    saveWatchSnapshot(
                        context,
                        existingList.map { if (it.id == duplicate.id) merged else it }
                    )
                    merged
                } else {
                    val createdId = if (isGuestMode) {
                        "watch_${java.util.UUID.randomUUID().toString().take(12)}"
                    } else {
                        repository.createPriceWatch(currentUserId, baseWatch).getOrElse {
                            "watch_${java.util.UUID.randomUUID().toString().take(12)}"
                        }
                    }
                    val created = baseWatch.copy(id = createdId)
                    saveWatchSnapshot(context, listOf(created) + existingList)
                    created
                }

                // v54.20：新加入追蹤時，即時記錄一個快照（有價錢先記）
                recordPriceHistorySnapshots(context, listOf(finalItem))

                val now = System.currentTimeMillis()
                _lastPriceCheckMillis.value = now
                localStore?.saveLastPriceCheckMillis(now)

                if (finalItem.hasDealAlert && _priceMonitorNotificationsEnabled.value) {
                    PriceAlertNotifier.notifyDeals(context, listOf(finalItem), _currentLanguage.value)
                }

                val msg = if (finalItem.hasDealAlert) {
                    "已加入追蹤「${finalItem.productName}」• ${finalItem.alertSummary ?: "發現特價"}"
                } else {
                    "已加入追蹤「${finalItem.productName}」，有百佳或惠康特價時會即時通知"
                }
                onFinished?.invoke(true, msg)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("ShoppingVM", "Failed to add price watch", e)
                onFinished?.invoke(false, "加入追蹤失敗：${e.localizedMessage ?: "請重試"}")
            } finally {
                _isCheckingPriceWatches.value = false
            }
        }
    }

    fun updatePriceWatch(
        context: Context,
        watchId: String,
        newSearchKeyword: String,
        customProductName: String? = null,
        newTargetPrice: Double? = null,
        onFinished: ((Boolean, String) -> Unit)? = null
    ) {
        val cleanKeyword = newSearchKeyword.trim()
        val cleanCustomName = customProductName?.trim()?.takeIf { it.isNotBlank() }
        if (watchId.isBlank() || cleanKeyword.isBlank()) return

        viewModelScope.launch {
            _isCheckingPriceWatches.value = true
            try {
                val existingList = priceWatches.value
                val existing = existingList.firstOrNull { it.id == watchId } ?: return@launch

                val repo = SupermarketPriceRepository(context.applicationContext)
                val searchRes = repo.searchPricesWithFallbacks(cleanKeyword)
                val topMatch = searchRes.getOrNull()?.results?.firstOrNull()

                val updated = if (topMatch != null) {
                    val built = PriceMonitorEngine.buildWatchFromComparison(
                        result = topMatch,
                        userId = currentUserId,
                        targetPrice = newTargetPrice,
                        searchKeywordOverride = cleanKeyword
                    )
                    built.copy(
                        id = watchId,
                        productName = cleanCustomName ?: built.productName,
                        createdAt = existing.createdAt
                    )
                } else {
                    existing.copy(
                        itemCode = "",
                        productName = cleanCustomName ?: cleanKeyword,
                        searchKeyword = cleanKeyword,
                        targetPrice = newTargetPrice,
                        lastWellcomePrice = null,
                        lastWellcomeOffer = null,
                        lastParknshopPrice = null,
                        lastParknshopOffer = null,
                        lastLowestPrice = null,
                        lastBestStore = null,
                        baselinePrice = null,
                        hasActivePromo = false,
                        hasPriceDrop = false,
                        alertSummary = null,
                        lastAlertSignature = "",
                        isUnreadAlert = false,
                        lastCheckedAtMillis = System.currentTimeMillis(),
                        imageUrl = null
                    )
                }

                if (!isGuestMode) {
                    repository.updatePriceWatch(currentUserId, updated)
                }
                saveWatchSnapshot(
                    context,
                    existingList.map { if (it.id == watchId) updated else it }
                )
                // v54.20：更新追蹤後，記錄一個快照（有價錢先記）
                recordPriceHistorySnapshots(context, listOf(updated))

                val now = System.currentTimeMillis()
                _lastPriceCheckMillis.value = now
                localStore?.saveLastPriceCheckMillis(now)

                if (updated.hasDealAlert && _priceMonitorNotificationsEnabled.value) {
                    PriceAlertNotifier.notifyDeals(context, listOf(updated), _currentLanguage.value)
                }

                val isEn = _currentLanguage.value == AppLanguage.EN
                val msg = when {
                    updated.hasDealAlert -> if (isEn) {
                        "Updated \"${updated.productName}\" • ${updated.alertSummary ?: "Deal found"}"
                    } else {
                        "已更新追蹤「${updated.productName}」• ${updated.alertSummary ?: "發現特價"}"
                    }
                    topMatch != null -> if (isEn) {
                        "Updated tracker to \"${updated.productName}\""
                    } else {
                        "已更新追蹤「${updated.productName}」"
                    }
                    else -> if (isEn) {
                        "Updated search keyword to \"$cleanKeyword\" (no store match yet)"
                    } else {
                        "已更新搜尋名稱「$cleanKeyword」，暫未於超市資料庫找到即時價格"
                    }
                }
                onFinished?.invoke(true, msg)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("ShoppingVM", "Failed to update price watch", e)
                val msg = if (_currentLanguage.value == AppLanguage.EN) {
                    "Failed to update tracker: ${e.localizedMessage ?: "Please retry"}"
                } else {
                    "修改追蹤失敗：${e.localizedMessage ?: "請重試"}"
                }
                onFinished?.invoke(false, msg)
            } finally {
                _isCheckingPriceWatches.value = false
            }
        }
    }

    fun removePriceWatch(context: Context, watchId: String) {
        viewModelScope.launch {
            val currentList = priceWatches.value
            if (!isGuestMode) {
                repository.deletePriceWatch(currentUserId, watchId)
            }
            saveWatchSnapshot(context, currentList.filterNot { it.id == watchId })
            // v54.20：移除追蹤時，一併清走佢嘅本地價錢歷史
            viewModelScope.launch(Dispatchers.IO) {
                val store = PriceHistoryStore(context.applicationContext)
                store.removeWatch(watchId)
                _priceHistories.value = store.loadAll()
            }
        }
    }

    fun markPriceAlertsRead(context: Context) {
        val currentList = priceWatches.value
        val unread = currentList.filter { it.isUnreadAlert }
        if (unread.isEmpty()) return
        viewModelScope.launch {
            val cleared = currentList.map { if (it.isUnreadAlert) it.copy(isUnreadAlert = false) else it }
            saveWatchSnapshot(context, cleared)
            if (!isGuestMode) {
                unread.forEach { item ->
                    if (item.id.isNotBlank()) {
                        repository.updatePriceWatch(currentUserId, item.copy(isUnreadAlert = false))
                    }
                }
            }
        }
    }

    fun checkAllPriceWatchesNow(
        context: Context,
        isAutoCheck: Boolean = false,
        onFinished: ((checkedCount: Int, newDealsCount: Int, totalDealsCount: Int) -> Unit)? = null
    ) {
        val snapshot = priceWatches.value
        if (snapshot.isEmpty() || _isCheckingPriceWatches.value) {
            onFinished?.invoke(0, 0, snapshot.count { it.hasDealAlert })
            return
        }
        viewModelScope.launch {
            _isCheckingPriceWatches.value = true
            try {
                val batch = PriceMonitorEngine.checkAllWatches(context.applicationContext, snapshot)
                saveWatchSnapshot(context, batch.updatedItems)
                // v54.20：批量查價成功後，為每個有價錢嘅追蹤商品記錄快照
                recordPriceHistorySnapshots(context, batch.updatedItems)
                if (!isGuestMode) {
                    batch.updatedItems.forEach { updated ->
                        if (updated.id.isNotBlank()) {
                            repository.updatePriceWatch(currentUserId, updated)
                        }
                    }
                }
                val now = System.currentTimeMillis()
                _lastPriceCheckMillis.value = now
                localStore?.saveLastPriceCheckMillis(now)

                if (batch.newlyTriggeredDeals.isNotEmpty() && _priceMonitorNotificationsEnabled.value) {
                    PriceAlertNotifier.notifyDeals(
                        context = context.applicationContext,
                        deals = batch.newlyTriggeredDeals,
                        lang = _currentLanguage.value
                    )
                }
                // v54.44：手動查價發現價錢跌咗，即刻通知（去重：同一新價同一日一次）
                if (batch.priceDrops.isNotEmpty() && _priceMonitorNotificationsEnabled.value) {
                    PriceAlertNotifier.notifyPriceDropsIfNew(
                        context = context.applicationContext,
                        drops = batch.priceDrops,
                        lang = _currentLanguage.value
                    )
                }
                val totalDeals = batch.updatedItems.count { it.hasDealAlert }
                if (!isAutoCheck || batch.newlyTriggeredDeals.isNotEmpty()) {
                    onFinished?.invoke(batch.checkedCount, batch.newlyTriggeredDeals.size, totalDeals)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w("ShoppingVM", "Failed checking price watches", e)
                if (!isAutoCheck) {
                    onFinished?.invoke(0, 0, snapshot.count { it.hasDealAlert })
                }
            } finally {
                _isCheckingPriceWatches.value = false
            }
        }
    }

    fun refreshSinglePriceWatch(
        context: Context,
        watchId: String,
        onFinished: ((updated: PriceWatchItem?, message: String) -> Unit)? = null
    ) {
        val snapshot = priceWatches.value
        val target = snapshot.firstOrNull { it.id == watchId } ?: return
        if (_isCheckingPriceWatches.value) return

        viewModelScope.launch {
            _isCheckingPriceWatches.value = true
            try {
                val batch = PriceMonitorEngine.checkAllWatches(context.applicationContext, listOf(target))
                val updatedItem = batch.updatedItems.firstOrNull() ?: target
                val mergedList = priceWatches.value.map { if (it.id == watchId) updatedItem else it }
                saveWatchSnapshot(context, mergedList)
                // v54.20：單件查價成功後，記錄一個快照（有價錢先記）
                recordPriceHistorySnapshots(context, listOf(updatedItem))
                if (!isGuestMode && updatedItem.id.isNotBlank()) {
                    repository.updatePriceWatch(currentUserId, updatedItem)
                }
                val now = System.currentTimeMillis()
                _lastPriceCheckMillis.value = now
                localStore?.saveLastPriceCheckMillis(now)

                if (batch.newlyTriggeredDeals.isNotEmpty() && _priceMonitorNotificationsEnabled.value) {
                    PriceAlertNotifier.notifyDeals(
                        context = context.applicationContext,
                        deals = batch.newlyTriggeredDeals,
                        lang = _currentLanguage.value
                    )
                }
                // v54.44：單件手動查價發現價錢跌咗，即刻通知（去重：同一新價同一日一次）
                if (batch.priceDrops.isNotEmpty() && _priceMonitorNotificationsEnabled.value) {
                    PriceAlertNotifier.notifyPriceDropsIfNew(
                        context = context.applicationContext,
                        drops = batch.priceDrops,
                        lang = _currentLanguage.value
                    )
                }

                val isEn = _currentLanguage.value == AppLanguage.EN
                val msg = when {
                    updatedItem.hasDealAlert -> if (isEn) {
                        "Updated \"${updatedItem.productName}\" • ${updatedItem.alertSummary ?: "Deal active"}"
                    } else {
                        "已更新「${updatedItem.productName}」• ${updatedItem.alertSummary ?: "現有特價"}"
                    }
                    else -> if (isEn) {
                        "Checked latest prices for \"${updatedItem.productName}\""
                    } else {
                        "已更新「${updatedItem.productName}」最新價格資料"
                    }
                }
                onFinished?.invoke(updatedItem, msg)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w("ShoppingVM", "Failed refreshing single price watch", e)
                val msg = if (_currentLanguage.value == AppLanguage.EN) {
                    "Failed to refresh deal: ${e.localizedMessage ?: "Please retry"}"
                } else {
                    "更新特價失敗：${e.localizedMessage ?: "請重試"}"
                }
                onFinished?.invoke(null, msg)
            } finally {
                _isCheckingPriceWatches.value = false
            }
        }
    }
}
