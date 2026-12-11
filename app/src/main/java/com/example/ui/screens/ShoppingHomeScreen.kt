package com.example.ui.screens

import android.Manifest
import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.net.Uri
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.BuildConfig
import com.example.ExpenseStatsActivity
import com.example.R
import com.example.backup.GoogleDriveAuthManager
import com.example.data.model.ExpiryStatus
import com.example.data.model.PriceTrendSummary
import com.example.data.model.PriceWatchItem
import com.example.data.model.ShoppingItem
import com.example.data.model.StorageItem
import com.example.data.model.StoreTag
import com.example.data.repository.daysUntilExpiryMillis
import com.example.notifications.CouponNotifier
import com.example.notifications.CouponReminderScheduler
import com.example.notifications.PriceAlertNotifier
import com.example.ui.components.CategoryAisleCard
import com.example.ui.components.ExpiryReminderBanner
import com.example.ui.components.InlineQuickAddBar
import com.example.ui.components.PriceMonitorBanner
import com.example.ui.components.StandardNavDialog
import com.example.ui.components.StatusSegmentedPillBar
import com.example.ui.components.StoreTagBadge
import com.example.ui.dialogs.AddEditItemDialog
import com.example.ui.dialogs.CheapestNearbyBottomSheet
import com.example.ui.dialogs.AddEditListDialog
import com.example.ui.dialogs.BackupAndRestoreDialog
import com.example.ui.dialogs.BarcodeScannerDialog
import com.example.ui.dialogs.CollaborationDialog
import com.example.ui.dialogs.CustomCategoryDialog
import com.example.ui.dialogs.DeleteListsDialog
import com.example.ui.dialogs.ExpiryListDialog
import com.example.ui.dialogs.LowStockBanner
import com.example.ui.dialogs.LowStockDialog
import com.example.ui.dialogs.AppearanceDialog
import com.example.data.repository.CouponReminders
import com.example.data.repository.CouponStore
import com.example.data.repository.LocalShoppingStorage
import com.example.ui.dialogs.KeywordSubscriptionsDialog
import com.example.ui.dialogs.KeywordSubsBlue
import com.example.ui.dialogs.LoyaltyWalletDialog
import com.example.ui.dialogs.WalletTab
import com.example.ui.dialogs.WalletPurple
import com.example.ui.dialogs.TodaySpecialsDialog
import com.example.ui.dialogs.TodaySpecialsEntryButton
import com.example.ui.dialogs.ExpiryListEntry
import com.example.ui.dialogs.ExpirySource
import com.example.ui.dialogs.ManagePresetsDialog
import com.example.ui.dialogs.PriceMonitorDialog
import com.example.ui.dialogs.PriceTrendDialog
import com.example.ui.dialogs.ShareListDialog
import com.example.ui.dialogs.StorageInventoryDialog
import com.example.ui.dialogs.StoreBrowseDialog
import com.example.ui.dialogs.StoreManagerDialog
import com.example.ui.dialogs.SupermarketMapDialog
import com.example.ui.dialogs.SupermarketPriceDialog
import com.example.ui.dialogs.WatchDealDetailDialog
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import com.example.data.model.ScannedReceipt
import com.example.data.repository.ReceiptStore
import com.example.ui.dialogs.ReceiptHistoryDialog
import com.example.ui.dialogs.ReceiptScanResultDialog
import com.example.ui.viewmodel.ReceiptScanUiState
import com.example.ui.theme.AmberSolid
import com.example.ui.theme.BurntTerracotta
import com.example.ui.theme.CatFrozenColors
import com.example.ui.theme.CatOtherColors
import com.example.ui.theme.CloseCancelButtonBg
import com.example.ui.theme.CoralCTA
import com.example.ui.theme.CrimsonSolid
import com.example.ui.theme.DarkButtonNeutral
import com.example.ui.theme.DarkCardElevated
import com.example.ui.theme.DarkCardSurface
import com.example.ui.theme.DarkEspressoBg
import com.example.ui.theme.DarkWarmBorder
import com.example.ui.theme.EmeraldSolid
import com.example.ui.theme.InputLightGrayBorder
import com.example.ui.theme.LightPinkTopBar
import com.example.ui.theme.LucideIcons
import com.example.ui.theme.OceanBlueSolid
import com.example.ui.theme.OnCloseCancelButton
import com.example.ui.theme.OnCoralCTA
import com.example.ui.theme.OnDarkButtonNeutral
import com.example.ui.theme.PlumSolid
import com.example.ui.theme.WarmMutedHint
import com.example.ui.theme.StampApricot
import com.example.ui.theme.StampIndigo
import com.example.ui.theme.StampRose
import com.example.ui.theme.SupermarketAisleBackdrop
import com.example.ui.theme.VividRedCTA
import com.example.ui.theme.WarmIvoryText
import com.example.ui.theme.WarmSandSubtext
import com.example.ui.theme.WarmShadowColor
import com.example.ui.theme.categoryColorScheme
import com.example.ui.theme.techoCardStyle
import com.example.ui.theme.EmptyIconBg
import com.example.ui.viewmodel.ImageScanUiState
import com.example.ui.viewmodel.ShoppingViewModel
import com.example.ui.viewmodel.UiState
import com.example.data.repository.RecognizedProductResult
import com.example.util.AppLanguage
import com.example.util.CategoryCatalog
import com.example.util.ImageUploadHelper
import com.example.util.ReceiptPdfExporter
import com.example.util.Strings
import com.example.util.VoiceGroceryParser
import com.example.util.getAppCheckDebugSecret
import com.example.util.rememberVoiceSpeechController
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.auth
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class, ExperimentalLayoutApi::class)
@Composable
fun ShoppingHomeScreen(
    viewModel: ShoppingViewModel,
    openPriceMonitorSignal: Boolean = false,
    onConsumedOpenPriceMonitor: () -> Unit = {},
    // v54.42：由開支統計新視窗空狀態掃收據掣返嚟開收據掃描
    openReceiptScanSignal: Boolean = false,
    onConsumedOpenReceiptScan: () -> Unit = {},
    // v54.44：由優惠券到期提醒通知撳入嚟開錢包優惠券分頁
    openCouponsSignal: Boolean = false,
    onConsumedOpenCoupons: () -> Unit = {},
    onOpenStorageInventory: () -> Unit = {},
    onSignOut: () -> Unit
) {
    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    val isLandscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
    val currentLanguage by viewModel.currentLanguage.collectAsState()
    val presets by viewModel.presets.collectAsState()
    val storeTags by viewModel.storeTags.collectAsState()
    val selectedStoreFilter by viewModel.selectedStoreFilter.collectAsState()
    val listsUiState by viewModel.listsState.collectAsState()
    val rawItemsUiState by viewModel.rawItemsState.collectAsState()
    val filteredItems by viewModel.filteredItems.collectAsState()
    val selectedListId by viewModel.selectedListId.collectAsState()
    val selectedCategory by viewModel.selectedCategory.collectAsState()
    val filterPurchased by viewModel.filterPurchased.collectAsState()
    val searchQuery by viewModel.searchQuery.collectAsState()
    val errorMessage by viewModel.errorMessage.collectAsState()
    val sharedListMembers by viewModel.sharedListMembers.collectAsState()
    val isCollabBusy by viewModel.isCollabBusy.collectAsState()
    val dissolvedNotices by viewModel.dissolvedNotices.collectAsState()
    val pendingLeftNotices by viewModel.pendingLeftNotices.collectAsState()
    val availableCategories by viewModel.availableCategories.collectAsState()
    val customCategories by viewModel.customCategories.collectAsState()
    val customCategoryIcons by viewModel.customCategoryIcons.collectAsState()
    val priceWatches by viewModel.priceWatches.collectAsState()
    val cheapestNearbyLines by viewModel.cheapestNearbyLines.collectAsState()
    val cheapestNearbyLocation by viewModel.cheapestNearbyLocation.collectAsState()
    val isCheckingPriceWatches by viewModel.isCheckingPriceWatches.collectAsState()
    val priceMonitorNotificationsEnabled by viewModel.priceMonitorNotificationsEnabled.collectAsState()
    val lastPriceCheckMillis by viewModel.lastPriceCheckMillis.collectAsState()
    // v54.20：價錢走勢（本地歷史）＋存貨到期日（本地 only）
    val priceHistories by viewModel.priceHistories.collectAsState()
    val opwBackfillState by viewModel.opwBackfillState.collectAsState()
    val storageUiState by viewModel.storageItemsState.collectAsState()
    val storageExpiries by viewModel.storageExpiries.collectAsState()
    val lowStockSettings by viewModel.lowStockSettings.collectAsState()
    val priceTrendSummaries = remember(priceHistories) {
        priceHistories.mapValues { (_, points) -> PriceTrendSummary.from(points) }
    }

    // Dialog States
    var showAddListDialog by remember { mutableStateOf(false) }
    var showEditListDialog by remember { mutableStateOf(false) }
    var showAddItemDialog by remember { mutableStateOf(false) }
    var editingItem by remember { mutableStateOf<ShoppingItem?>(null) }
    var showShareDialog by remember { mutableStateOf(false) }
    var showCollaborationDialog by remember { mutableStateOf(false) }
    var showDeleteListConfirm by remember { mutableStateOf(false) }
    var showClearPurchasedConfirm by remember { mutableStateOf(false) }
    var showMenu by remember { mutableStateOf(false) }
    var showBackupDialog by remember { mutableStateOf(false) }
    var showManagePresetsDialog by remember { mutableStateOf(false) }
    var showQuickPresetsPickerDialog by remember { mutableStateOf(false) }
    var showStorageInventoryDialog by remember { mutableStateOf(false) }
    var showCustomCategoryDialog by remember { mutableStateOf(false) }
    var showPriceMonitorDialog by remember { mutableStateOf(false) }
    var showStoreMapDialog by remember { mutableStateOf(false) }
    var showStoreBrowseDialog by remember { mutableStateOf(false) }
    var showStoreManagerDialog by remember { mutableStateOf(false) }
    var storeBrowseItems by remember { mutableStateOf<List<com.example.data.model.ShoppingItem>>(emptyList()) }
    var selectedWatchForDetail by remember { mutableStateOf<PriceWatchItem?>(null) }
    // v54.20：價錢走勢對話框／到期清單對話框／由到期清單指定要編輯嘅存放商品
    var selectedWatchForTrend by remember { mutableStateOf<PriceWatchItem?>(null) }
    var showExpiryListDialog by remember { mutableStateOf(false) }
    // v54.21：今日特價對話框（語音新增 bar 旁邊個掣開）
    var showTodaySpecialsDialog by remember { mutableStateOf(false) }
    // v54.22：存貨低水位清單對話框（低水位橫幅撳入）
    var showLowStockDialog by remember { mutableStateOf(false) }
    // v54.26：外觀設定（暗黑模式 + 自訂主色）
    var showAppearanceDialog by remember { mutableStateOf(false) }
    // v54.29：開支統計頁（入口係現有頂欄 icon 行新增嘅柱圖 icon）；
    // v54.42：改為獨立新視窗 ExpenseStatsActivity，唔再係主頁入面嘅全屏 overlay
    // （v54.41 嗰個冚住 Scaffold 嘅 overlay 已拆走）。
    // v54.31：關鍵字特價訂閱（入口係現有頂欄 icon 行新增嘅鈴 icon）
    var showKeywordSubsDialog by remember { mutableStateOf(false) }
    // v54.32：會員卡錢包（入口係現有頂欄 icon 行新增嘅錢包 icon）
    var showWalletDialog by remember { mutableStateOf(false) }
    // v54.44：錢包開邊個分頁（頂欄 icon 開會員卡；⋮ 選單／通知開優惠券）
    var walletInitialTab by remember { mutableStateOf(WalletTab.CARDS) }
    var subscribedKeywords by remember {
        mutableStateOf(
            LocalShoppingStorage(context.applicationContext).loadSubscribedKeywords()
        )
    }
    var pendingStorageEditItemId by remember { mutableStateOf<String?>(null) }
    var showAboutDialog by remember { mutableStateOf(false) }
    var showSearchDialog by remember { mutableStateOf(false) }
    var priceCheckItemName by remember { mutableStateOf<String?>(null) }
    // v54.41：格價頁語音辨識結果（只做格價搜尋，唔加入清單）；null = 冇待處理嘅語音搜尋
    var priceVoiceQuery by remember { mutableStateOf<String?>(null) }
    var priceCheckTargetItem by remember { mutableStateOf<ShoppingItem?>(null) }
    var cheapestNearbySheetItem by remember { mutableStateOf<ShoppingItem?>(null) }
    var aiRecognizedProduct by remember { mutableStateOf<RecognizedProductResult?>(null) }
    var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }
    var showImageSourcePickerDialog by remember { mutableStateOf(false) }
    // v54.38 語音輸入語言選擇對話框（粵語／國語／英語）
    var showVoiceLanguageDialog by remember { mutableStateOf(false) }
    var showBarcodeScannerDialog by remember { mutableStateOf(false) }
    var showImageUnrecognizedDialog by remember { mutableStateOf(false) }
    var imageErrorMessage by remember { mutableStateOf<String?>(null) }
    // v54.45：辨識失敗對話框要識得分係圖片搜尋定收據掃描出錯，
    // 「再試」先可以開返啱嗰個來源選擇器
    var imageErrorIsReceipt by remember { mutableStateOf(false) }

    // v54.19 收據掃描入單
    var receiptScanResult by remember { mutableStateOf<ScannedReceipt?>(null) }
    var showReceiptHistoryDialog by remember { mutableStateOf(false) }
    var showReceiptSourcePickerDialog by remember { mutableStateOf(false) }
    var pendingReceiptCameraUri by remember { mutableStateOf<Uri?>(null) }
    var pendingReceiptPdfBytes by remember { mutableStateOf<ByteArray?>(null) }
    var pendingReceiptImageBytes by remember { mutableStateOf<ByteArray?>(null) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (!granted && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val msg = if (currentLanguage == AppLanguage.EN) {
                "Notification permission denied — deals will still show inside the app"
            } else {
                "未允許系統通知，特價訊息仍會直接顯示於 App 內"
            }
            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
        }
    }

    fun requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !PriceAlertNotifier.hasNotificationPermission(context)
        ) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    // v54.16 「附近邊間最平」：只喺比較表入面撳「開啟定位」先會問權限，首頁本身唔會彈出嚟問
    val cheapestNearbyLocationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        val granted = results[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            results[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) {
            viewModel.refreshCheapestNearbyLocation(context)
        }
    }

    LaunchedEffect(openPriceMonitorSignal) {
        if (openPriceMonitorSignal) {
            showPriceMonitorDialog = true
            viewModel.markPriceAlertsRead(context)
            onConsumedOpenPriceMonitor()
        }
    }

    // v54.44：由優惠券到期提醒通知撳入嚟，開錢包優惠券分頁
    LaunchedEffect(openCouponsSignal) {
        if (openCouponsSignal) {
            walletInitialTab = WalletTab.COUPONS
            showWalletDialog = true
            onConsumedOpenCoupons()
        }
    }

    // v54.44：開 app 時即刻檢查一次優惠券到期提醒（去重後先發），
    // 同步每日一次嘅背景提醒排程（有有效券先排）。
    LaunchedEffect(Unit) {
        runCatching {
            CouponNotifier.checkAndNotifyNow(context.applicationContext)
            val now = System.currentTimeMillis()
            val hasActive = CouponStore(context.applicationContext).load()
                .any { CouponReminders.isActive(it, now) }
            CouponReminderScheduler.syncSchedule(context.applicationContext, hasActive)
        }
    }

    LaunchedEffect(priceWatches.size, priceMonitorNotificationsEnabled) {
        viewModel.syncPriceMonitorSchedule(context)
    }

    // v54.20：主頁載入時，讀返本地價錢歷史＋存貨到期日
    LaunchedEffect(Unit) {
        viewModel.warmUpLocalTrendData(context)
    }

    LaunchedEffect(priceWatches.isNotEmpty(), lastPriceCheckMillis) {
        val twoHoursMillis = 2 * 60 * 60 * 1000L
        if (priceWatches.isNotEmpty() && System.currentTimeMillis() - lastPriceCheckMillis > twoHoursMillis) {
            viewModel.checkAllPriceWatchesNow(context, isAutoCheck = true)
        }
    }

    // v54.16 「附近邊間最平」：為目前顯示嘅商品預先查 OPW 連鎖店價錢＋最近分店
    // （ViewModel 入面有快取，名已查過就唔會再查）
    LaunchedEffect(filteredItems.map { it.id to it.name }) {
        if (filteredItems.isNotEmpty()) {
            viewModel.ensureCheapestNearbyData(context, filteredItems.map { it.name })
        }
    }

    val coroutineScope = rememberCoroutineScope()
    val imageScanState by viewModel.imageScanState.collectAsState()
    val lastCompressionInfo by viewModel.lastImageCompressionInfo.collectAsState()
    val receiptScanState by viewModel.receiptScanState.collectAsState()
    val receiptHistory by viewModel.receiptHistory.collectAsState()

    fun analyzeImageUri(uri: Uri) {
        viewModel.analyzeImageUri(context, uri) {
            Toast.makeText(
                context,
                Strings.imageReadErrorMsg(currentLanguage),
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    val takePictureLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        val capturedUri = pendingCameraUri
        pendingCameraUri = null
        if (success && capturedUri != null) {
            analyzeImageUri(capturedUri)
        }
    }

    val pickImageLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { selectedUri ->
        if (selectedUri != null) {
            analyzeImageUri(selectedUri)
        }
    }

    // v54.45：相簿上載函數要放喺影相函數前面——Kotlin local function 唔可以喺聲明之前調用，
    // 而家影相嘅 SecurityException 後備要調用佢哋。
    fun launchImagePickerForPriceSearch() {
        try {
            pickImageLauncher.launch(
                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
            )
        } catch (_: ActivityNotFoundException) {
            Toast.makeText(context, Strings.imagePickerUnavailableMsg(currentLanguage), Toast.LENGTH_SHORT).show()
        } catch (e: Exception) {
            Toast.makeText(context, e.localizedMessage ?: Strings.imagePickerUnavailableMsg(currentLanguage), Toast.LENGTH_SHORT).show()
        }
    }

    fun launchCameraForPriceSearch() {
        val uri = ImageUploadHelper.createTempCameraUri(context)
        if (uri == null) {
            Toast.makeText(context, Strings.cameraUnavailableMsg(currentLanguage), Toast.LENGTH_SHORT).show()
            return
        }
        pendingCameraUri = uri
        try {
            takePictureLauncher.launch(uri)
        } catch (_: ActivityNotFoundException) {
            pendingCameraUri = null
            Toast.makeText(context, Strings.cameraUnavailableMsg(currentLanguage), Toast.LENGTH_SHORT).show()
        } catch (_: SecurityException) {
            // v54.45：權限喺檢查同啟動之間被收回（或裝置強制要求權限）——
            // 唔好將系統原文 toast 出嚟，改用相簿上載做後備
            pendingCameraUri = null
            Toast.makeText(context, Strings.cameraPermissionDeniedUseGalleryMsg(currentLanguage), Toast.LENGTH_LONG).show()
            launchImagePickerForPriceSearch()
        } catch (_: Exception) {
            pendingCameraUri = null
            Toast.makeText(context, Strings.cameraUnavailableMsg(currentLanguage), Toast.LENGTH_SHORT).show()
        }
    }

    fun openImageSearchChooser() {
        viewModel.warmUpImageSearch(context)
        showImageSourcePickerDialog = true
    }

    // v54.19 收據掃描入單：影相／揀相 → analyzeReceiptUri（Gemini 讀收據）
    val receiptCameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        val capturedUri = pendingReceiptCameraUri
        pendingReceiptCameraUri = null
        if (success && capturedUri != null) {
            viewModel.analyzeReceiptUri(context, capturedUri) {
                Toast.makeText(
                    context,
                    Strings.imageReadErrorMsg(currentLanguage),
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    val receiptPickImageLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { selectedUri ->
        if (selectedUri != null) {
            viewModel.analyzeReceiptUri(context, selectedUri) {
                Toast.makeText(
                    context,
                    Strings.imageReadErrorMsg(currentLanguage),
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    val receiptPdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri ->
        val bytes = pendingReceiptPdfBytes
        pendingReceiptPdfBytes = null
        if (uri != null && bytes != null) {
            try {
                context.contentResolver.openOutputStream(uri)?.use { it.write(bytes) }
                Toast.makeText(context, Strings.receiptPdfExportedMsg(currentLanguage), Toast.LENGTH_SHORT).show()
            } catch (e: Exception) {
                Toast.makeText(context, e.localizedMessage ?: Strings.receiptPdfExportedMsg(currentLanguage), Toast.LENGTH_LONG).show()
            }
        }
    }

    // Android 9 或以下儲存收據相片到手機嘅後備（SAF 揀位置）
    val receiptImageSaveLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("image/jpeg")
    ) { uri ->
        val bytes = pendingReceiptImageBytes
        pendingReceiptImageBytes = null
        if (uri != null && bytes != null) {
            try {
                context.contentResolver.openOutputStream(uri)?.use { it.write(bytes) }
                Toast.makeText(context, Strings.receiptSavedToPhoneMsg(currentLanguage), Toast.LENGTH_SHORT).show()
            } catch (e: Exception) {
                Toast.makeText(context, e.localizedMessage ?: Strings.receiptSavedToPhoneMsg(currentLanguage), Toast.LENGTH_LONG).show()
            }
        }
    }

    fun launchImagePickerForReceiptScan() {
        try {
            receiptPickImageLauncher.launch(
                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
            )
        } catch (_: ActivityNotFoundException) {
            Toast.makeText(context, Strings.imagePickerUnavailableMsg(currentLanguage), Toast.LENGTH_SHORT).show()
        } catch (e: Exception) {
            Toast.makeText(context, e.localizedMessage ?: Strings.imagePickerUnavailableMsg(currentLanguage), Toast.LENGTH_SHORT).show()
        }
    }

    fun launchCameraForReceiptScan() {
        val uri = ImageUploadHelper.createTempCameraUri(context)
        if (uri == null) {
            Toast.makeText(context, Strings.cameraUnavailableMsg(currentLanguage), Toast.LENGTH_SHORT).show()
            return
        }
        pendingReceiptCameraUri = uri
        try {
            receiptCameraLauncher.launch(uri)
        } catch (_: ActivityNotFoundException) {
            pendingReceiptCameraUri = null
            Toast.makeText(context, Strings.cameraUnavailableMsg(currentLanguage), Toast.LENGTH_SHORT).show()
        } catch (_: SecurityException) {
            // v54.45：同 launchCameraForPriceSearch — 權限問題改用相簿上載做後備
            pendingReceiptCameraUri = null
            Toast.makeText(context, Strings.cameraPermissionDeniedUseGalleryMsg(currentLanguage), Toast.LENGTH_LONG).show()
            launchImagePickerForReceiptScan()
        } catch (_: Exception) {
            pendingReceiptCameraUri = null
            Toast.makeText(context, Strings.cameraUnavailableMsg(currentLanguage), Toast.LENGTH_SHORT).show()
        }
    }

    // v54.45：影相之前一定要先有 CAMERA 權限。
    // TakePicture 合約本身唔會申請權限；Android 12+／ColorOS 會喺未授權嗰陣
    // 直接擲 SecurityException「Permission Denial: starting Intent
    // { act=android.media.action.IMAGE_CAPTURE ... }」。
    // 拒絕權限就唔好死路一條——提示後自動改用相簿上載同一流程。
    var pendingCameraFlow by remember { mutableStateOf<CameraFlow?>(null) }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        val flow = pendingCameraFlow
        pendingCameraFlow = null
        if (flow == null) return@rememberLauncherForActivityResult
        if (granted) {
            when (flow) {
                CameraFlow.PRICE_SEARCH -> launchCameraForPriceSearch()
                CameraFlow.RECEIPT_SCAN -> launchCameraForReceiptScan()
            }
        } else {
            Toast.makeText(context, Strings.cameraPermissionDeniedUseGalleryMsg(currentLanguage), Toast.LENGTH_LONG).show()
            when (flow) {
                CameraFlow.PRICE_SEARCH -> launchImagePickerForPriceSearch()
                CameraFlow.RECEIPT_SCAN -> launchImagePickerForReceiptScan()
            }
        }
    }

    fun hasCameraPermission(): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
            PackageManager.PERMISSION_GRANTED

    fun requestCameraForPriceSearch() {
        if (hasCameraPermission()) {
            launchCameraForPriceSearch()
        } else {
            pendingCameraFlow = CameraFlow.PRICE_SEARCH
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    fun requestCameraForReceiptScan() {
        if (hasCameraPermission()) {
            launchCameraForReceiptScan()
        } else {
            pendingCameraFlow = CameraFlow.RECEIPT_SCAN
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    fun openReceiptScanChooser() {
        viewModel.warmUpReceiptScan(context)
        showReceiptSourcePickerDialog = true
    }

    // v54.42：由開支統計新視窗空狀態掃收據掣返嚟，開收據掃描來源選擇
    LaunchedEffect(openReceiptScanSignal) {
        if (openReceiptScanSignal) {
            openReceiptScanChooser()
            onConsumedOpenReceiptScan()
        }
    }

    LaunchedEffect(imageScanState) {
        when (val state = imageScanState) {
            is ImageScanUiState.Success -> {
                if (state.result.isRecognizable) {
                    aiRecognizedProduct = state.result
                    priceCheckTargetItem = null
                    priceCheckItemName = state.result.searchKeyword
                } else {
                    showImageUnrecognizedDialog = true
                }
                viewModel.clearImageScanState()
            }
            is ImageScanUiState.Error -> {
                imageErrorIsReceipt = false
                imageErrorMessage = state.message
                viewModel.clearImageScanState()
            }
            else -> Unit
        }
    }

    // v54.19 收據掃描入單：辨識成功開結果頁，失敗沿用圖片錯誤對話框
    LaunchedEffect(receiptScanState) {
        when (val state = receiptScanState) {
            is ReceiptScanUiState.Success -> {
                receiptScanResult = state.receipt
                viewModel.clearReceiptScanState()
            }
            is ReceiptScanUiState.Error -> {
                imageErrorIsReceipt = true
                imageErrorMessage = state.message
                viewModel.clearReceiptScanState()
            }
            else -> Unit
        }
    }

    // Backup States
    val isWeeklyBackupEnabled by viewModel.isWeeklyBackupEnabled.collectAsState()
    val lastBackupInfo by viewModel.lastBackupInfo.collectAsState()
    val lastLocalBackupInfo by viewModel.lastLocalBackupInfo.collectAsState()
    val isBackingUp by viewModel.isBackingUp.collectAsState()

    // SAF Local File Launchers
    val exportFileLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        uri?.let {
            viewModel.exportBackupToUri(context, it) { _, msg ->
                Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
            }
        }
    }

    val importFileLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        uri?.let {
            viewModel.importBackupFromUri(context, it) { _, msg ->
                Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
            }
        }
    }

    LaunchedEffect(Unit) {
        viewModel.loadBackupPreferences(context)
    }

    var pendingDriveAction by remember { mutableStateOf<((String) -> Unit)?>(null) }

    val driveAuthLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val token = GoogleDriveAuthManager.extractAccessTokenFromIntent(context, result.data)
            if (!token.isNullOrBlank()) {
                pendingDriveAction?.invoke(token)
            } else {
                Toast.makeText(context, "未能取得 Google Drive 授權", Toast.LENGTH_SHORT).show()
            }
        } else {
            Toast.makeText(context, "已取消 Google Drive 授權", Toast.LENGTH_SHORT).show()
        }
        pendingDriveAction = null
    }

    val credentialManager = remember { androidx.credentials.CredentialManager.create(context) }
    var currentGoogleUser by remember { mutableStateOf(Firebase.auth.currentUser) }

    fun performGoogleSignIn(onSuccess: () -> Unit) {
        com.example.auth.onGoogleSignInClicked(
            context = context,
            credentialManager = credentialManager,
            onAuthSuccess = {
                currentGoogleUser = Firebase.auth.currentUser
                Toast.makeText(context, "Google 帳號登入成功！", Toast.LENGTH_SHORT).show()
                onSuccess()
            },
            onAuthError = { msg ->
                Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
            },
            scope = coroutineScope
        )
    }

    fun executeDriveAction(action: (String) -> Unit) {
        val user = Firebase.auth.currentUser
        if (user == null) {
            Toast.makeText(context, "備份至 Google Drive 需要先登入 Google 帳號", Toast.LENGTH_SHORT).show()
            performGoogleSignIn {
                executeDriveAction(action)
            }
            return
        }
        val activity = context as? Activity
        if (activity == null) {
            Toast.makeText(context, "無法取得視窗主體", Toast.LENGTH_SHORT).show()
            return
        }
        pendingDriveAction = action
        GoogleDriveAuthManager.requestAuthorization(
            activity = activity,
            launcher = driveAuthLauncher,
            onTokenReady = { token ->
                action(token)
                pendingDriveAction = null
            },
            onError = { err ->
                Toast.makeText(context, err, Toast.LENGTH_LONG).show()
                pendingDriveAction = null
            }
        )
    }

    val allLists = (listsUiState as? UiState.Success)?.data ?: emptyList()
    val currentList = allLists.find { it.id == selectedListId } ?: allLists.firstOrNull()
    val allItemsForList = (rawItemsUiState as? UiState.Success)?.data ?: emptyList()

    // Group filtered items into ordered supermarket aisles for Pinterest-style Category Aisle Cards
    val groupedAisles = remember(filteredItems, availableCategories) {
        val ordered = availableCategories.filter { it != "全部" }
        val byCat = filteredItems.groupBy { it.category }
        buildList {
            ordered.forEach { cat ->
                val list = byCat[cat]
                if (!list.isNullOrEmpty()) add(cat to list)
            }
            byCat.keys.filter { it !in ordered }.forEach { extraCat ->
                val list = byCat[extraCat]
                if (!list.isNullOrEmpty()) add(extraCat to list)
            }
        }
    }

    // Error Toast
    errorMessage?.let { msg ->
        Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
        viewModel.clearError()
    }

    val listThemeColor = remember(currentList?.colorHex, currentList?.name) {
        val hex = currentList?.colorHex
        val isDefaultDaily = currentList?.name == "日常採買清單" || currentList?.name == "日常採購清單" || currentList?.name == "日常購物清單" || currentList?.name == "日常記住買" || currentList?.name == "日常清單"
        if (hex.isNullOrBlank() || (isDefaultDaily && (hex == "#006C4C" || hex == "#B67C5E" || hex == "#1BCBF2"))) {
            PlumSolid
        } else {
            try {
                Color(android.graphics.Color.parseColor(hex))
            } catch (_: Exception) {
                PlumSolid
            }
        }
    }

    val totalCount = allItemsForList.size
    val completedCount = allItemsForList.count { it.isPurchased }
    val totalEstCost = allItemsForList.sumOf { (it.price ?: 0.0) * it.quantity }
    val completedCost = allItemsForList.filter { it.isPurchased }.sumOf { (it.price ?: 0.0) * it.quantity }

    val unpurchasedExpiringItems = remember(allItemsForList) {
        allItemsForList.filter { !it.isPurchased && it.expiryStatus() != ExpiryStatus.NONE && it.expiryStatus() != ExpiryStatus.NORMAL }
    }
    // v54.20：存放商品到期日（本地 only）都計入主頁橫幅＋到期清單
    val storageExpiringPairs = remember(storageUiState, storageExpiries) {
        val items = (storageUiState as? UiState.Success)?.data.orEmpty()
        items.mapNotNull { item ->
            val exp = storageExpiries[item.id] ?: return@mapNotNull null
            val days = daysUntilExpiryMillis(exp)
            if (days <= 3) item.name to days else null
        }
    }
    val expiredCount = remember(unpurchasedExpiringItems, storageExpiringPairs) {
        unpurchasedExpiringItems.count { it.expiryStatus() == ExpiryStatus.EXPIRED } +
            storageExpiringPairs.count { it.second < 0 }
    }
    val expiringSoonCount = remember(unpurchasedExpiringItems, storageExpiringPairs) {
        unpurchasedExpiringItems.count { it.expiryStatus() == ExpiryStatus.EXPIRING_SOON } +
            storageExpiringPairs.count { it.second in 0..3 }
    }
    val expiringSampleNames = remember(unpurchasedExpiringItems, storageExpiringPairs, currentLanguage) {
        val shoppingSamples = unpurchasedExpiringItems.map { item ->
            item.name to (item.daysUntilExpiry() ?: Int.MAX_VALUE)
        }
        (shoppingSamples + storageExpiringPairs)
            .sortedBy { it.second }
            .take(3)
            .map { (name, days) ->
                when {
                    days < 0 -> Strings.expirySampleExpired(name, currentLanguage)
                    days == 0 -> Strings.expirySampleToday(name, currentLanguage)
                    else -> Strings.expirySampleSoon(name, days, currentLanguage)
                }
            }
    }
    // v54.20：到期清單用嘅合併項目（購物清單＋存貨，按到期日由近到遠）
    val expiryListEntries = remember(unpurchasedExpiringItems, storageUiState, storageExpiries) {
        val shopping = unpurchasedExpiringItems.mapNotNull { item ->
            val days = item.daysUntilExpiry() ?: return@mapNotNull null
            ExpiryListEntry(
                name = item.name,
                expiryMillis = item.expiryDate?.toDate()?.time ?: 0L,
                daysLeft = days,
                source = ExpirySource.LIST,
                shoppingItem = item
            )
        }
        val storageItems = (storageUiState as? UiState.Success)?.data.orEmpty()
        val storage = storageItems.mapNotNull { item ->
            val exp = storageExpiries[item.id] ?: return@mapNotNull null
            val days = daysUntilExpiryMillis(exp)
            if (days > 3) return@mapNotNull null
            ExpiryListEntry(
                name = item.name,
                expiryMillis = exp,
                daysLeft = days,
                source = ExpirySource.STORAGE,
                storageItem = item
            )
        }
        (shopping + storage).sortedBy { it.daysLeft }
    }

    // v54.22：存貨低水位（數量跌到提醒水平或以下）
    val lowStockItems = remember(storageUiState, lowStockSettings) {
        val items = (storageUiState as? UiState.Success)?.data.orEmpty()
        items.filter { it.quantity <= lowStockSettings.thresholdFor(it.id) }
            .sortedWith(compareBy<StorageItem> { it.quantity }.thenBy { it.name })
    }
    // v54.22：開咗自動加入就喺低水位嗰陣自動加入清單（每次低水位只加一次）
    LaunchedEffect(lowStockItems, lowStockSettings.autoAddEnabled, allItemsForList) {
        if (lowStockSettings.autoAddEnabled && allLists.isNotEmpty()) {
            val storageItems = (storageUiState as? UiState.Success)?.data.orEmpty()
            viewModel.checkLowStockAutoAdd(
                context = context,
                storageItems = storageItems,
                currentListItemNames = allItemsForList.filter { !it.isPurchased }.map { it.name }.toSet()
            )
        }
    }

    // v54.39：語音輸入語言，記住上次選擇（本地 app_settings，粵語 zh-HK／國語 zh-TW／英語 en-US）；語音 bar 由主頁移入格價頁
    var voiceLocaleTag by rememberSaveable {
        mutableStateOf(LocalShoppingStorage(context.applicationContext).loadVoiceLocaleTag())
    }
    fun setVoiceLocaleTag(tag: String) {
        voiceLocaleTag = tag
        LocalShoppingStorage(context.applicationContext).saveVoiceLocaleTag(tag)
    }
    val voiceController = rememberVoiceSpeechController(
        lang = currentLanguage,
        voiceLocaleTag = voiceLocaleTag,
        onResult = { spokenText ->
            // v54.41：格價頁開住嗰陣，語音結果只係傳去格價頁做搜尋，絕對唔加入清單。
            if (priceCheckItemName != null) {
                val q = spokenText.trim()
                if (q.isNotBlank()) priceVoiceQuery = q
                return@rememberVoiceSpeechController
            }
            if (allLists.isEmpty()) {
                Toast.makeText(context, Strings.createListFirstPrompt(currentLanguage), Toast.LENGTH_LONG).show()
                showAddListDialog = true
                return@rememberVoiceSpeechController
            }
            val fallbackCategory = if (selectedCategory != "全部") selectedCategory else CategoryCatalog.CATEGORY_OTHER
            val parsedItems = VoiceGroceryParser.parseItems(spokenText, fallbackCategory)
            parsedItems.forEach { parsed ->
                viewModel.addItem(
                    name = parsed.name,
                    category = parsed.category,
                    quantity = parsed.quantity,
                    unit = parsed.unit,
                    price = null,
                    notes = ""
                )
            }
            val summary = parsedItems.joinToString("、") {
                if (it.quantity > 1 || it.unit != "個") {
                    "${it.name}×${it.quantity}${Strings.unit(it.unit, currentLanguage)}"
                } else {
                    it.name
                }
            }
            Toast.makeText(context, Strings.voiceAddedSuccess(summary, currentLanguage), Toast.LENGTH_LONG).show()
        },
        onError = { errMsg ->
            Toast.makeText(context, errMsg, Toast.LENGTH_SHORT).show()
        }
    )

    // v54.42：開支統計已搬去獨立新視窗 ExpenseStatsActivity，主頁唔再有全屏 overlay。
    Box(modifier = Modifier.fillMaxSize()) {
        SupermarketAisleBackdrop {
        Scaffold(
            containerColor = Color.Transparent,
            // v54.40：成行頂部導覽列移到底部做 bottom bar；icon 順序、顏色、badge、撳掣行為原封不動，只係位置變咗。
            // Scaffold 嘅 innerPadding 會自動包埋 bottom bar 高度，內容唔會俾條 bar 遮住；navigationBarsPadding 令條 bar 唔會跌入手勢操作列下面。
            bottomBar = {
                // v54.42：開支統計改為獨立新視窗，唔再冚住主頁，bottom bar 恆常顯示。
                Column(modifier = Modifier.navigationBarsPadding()) {
                    HorizontalDivider(thickness = 1.dp, color = DarkWarmBorder.copy(alpha = 0.85f))
                    TopAppBar(
                        expandedHeight = if (isLandscape) 48.dp else TopAppBarDefaults.TopAppBarExpandedHeight,
                        // 唔用預設 statusBars windowInsets：條 bar 依家喺底部，唔需要頂部狀態列留白
                        windowInsets = WindowInsets(0, 0, 0, 0),
                        title = {
                            if (isLandscape) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Image(
                                        painter = painterResource(id = R.drawable.app_icon_pink_basket_1794848062253),
                                        contentDescription = null,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .size(26.dp)
                                            .clip(RoundedCornerShape(7.dp))
                                    )
                                    Text(
                                        text = Strings.appName(currentLanguage),
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.Bold
                                        ),
                                        color = WarmIvoryText,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        },
                        actions = {
                            val searchActionColor = if (searchQuery.isNotBlank()) CoralCTA else AmberSolid

                            // 導覽列 icon 可左右滑動；最後嘅「3點」選單固定喺右邊
                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .horizontalScroll(rememberScrollState()),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                            // 0. Receipt Scan 收據掃描入單 (v54.19)
                            IconButton(
                                onClick = { openReceiptScanChooser() },
                                modifier = Modifier
                                    .size(width = 31.dp, height = 48.dp)
                                    .testTag("action_receipt_scan_btn")
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(29.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xFFE64980)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = LucideIcons.Receipt,
                                        contentDescription = Strings.receiptScanMenu(currentLanguage),
                                        tint = Color.White,
                                        modifier = Modifier.size(15.dp)
                                    )
                                }
                            }

                            // 0b. Expense Stats 開支統計 (v54.29，新 icon 加入現有導覽列，收據掃描隔籬；
                            // v54.42：開獨立新視窗 ExpenseStatsActivity，唔再係主頁 overlay）
                            IconButton(
                                onClick = {
                                    context.startActivity(
                                        Intent(context, ExpenseStatsActivity::class.java)
                                    )
                                },
                                modifier = Modifier
                                    .size(width = 31.dp, height = 48.dp)
                                    .testTag("action_expense_stats_btn")
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(29.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xFFE31837)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = LucideIcons.ChartColumn,
                                        contentDescription = Strings.expenseTitle(currentLanguage),
                                        tint = Color.White,
                                        modifier = Modifier.size(15.dp)
                                    )
                                }
                            }

                            // 0c. Keyword Special Alerts 關鍵字特價訂閱 (v54.31，新 icon 加入現有導覽列，開支統計隔籬)
                            IconButton(
                                onClick = { showKeywordSubsDialog = true },
                                modifier = Modifier
                                    .size(width = 31.dp, height = 48.dp)
                                    .testTag("action_keyword_subs_btn")
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(29.dp)
                                        .clip(CircleShape)
                                        .background(KeywordSubsBlue),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = LucideIcons.Bell,
                                        contentDescription = Strings.keywordSubsTitle(currentLanguage),
                                        tint = Color.White,
                                        modifier = Modifier.size(15.dp)
                                    )
                                }
                            }

                            // 0d. Loyalty Card Wallet 會員卡錢包 (v54.32，新 icon 加入現有導覽列，訂閱鈴隔籬)
                            IconButton(
                                onClick = {
                                    walletInitialTab = WalletTab.CARDS
                                    showWalletDialog = true
                                },
                                modifier = Modifier
                                    .size(width = 31.dp, height = 48.dp)
                                    .testTag("action_wallet_btn")
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(29.dp)
                                        .clip(CircleShape)
                                        .background(WalletPurple),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = LucideIcons.Wallet,
                                        contentDescription = Strings.walletTitle(currentLanguage),
                                        tint = Color.White,
                                        modifier = Modifier.size(15.dp)
                                    )
                                }
                            }

                            // 1. Household Item Storage Inventory (Package)
                            IconButton(
                                onClick = {
                                    showStorageInventoryDialog = true
                                    onOpenStorageInventory()
                                },
                                modifier = Modifier
                                    .size(width = 31.dp, height = 48.dp)
                                    .testTag("action_storage_inventory_btn")
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(29.dp)
                                        .clip(CircleShape)
                                        .background(CatFrozenColors.accent),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = LucideIcons.Package,
                                        contentDescription = Strings.storageInventoryTitle(currentLanguage),
                                        tint = Color.White,
                                        modifier = Modifier.size(15.dp)
                                    )
                                }
                            }

                            // 2. Supermarket Price Comparison (Store)
                            IconButton(
                                onClick = {
                                    aiRecognizedProduct = null
                                    priceCheckTargetItem = null
                                    priceCheckItemName = ""
                                },
                                modifier = Modifier
                                    .size(width = 31.dp, height = 48.dp)
                                    .testTag("action_supermarket_price_btn")
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(29.dp)
                                        .clip(CircleShape)
                                        .background(OceanBlueSolid),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = LucideIcons.Store,
                                        contentDescription = Strings.supermarketPriceCheck(currentLanguage),
                                        tint = Color.White,
                                        modifier = Modifier.size(15.dp)
                                    )
                                }
                            }

                            // 2b. Hong Kong PARKnSHOP & Wellcome Store Map (MapPin)
                            IconButton(
                                onClick = { showStoreMapDialog = true },
                                modifier = Modifier
                                    .size(width = 31.dp, height = 48.dp)
                                    .testTag("action_store_map_btn")
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(29.dp)
                                        .clip(CircleShape)
                                        .background(EmeraldSolid),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = LucideIcons.MapPin,
                                        contentDescription = Strings.storeMapMenu(currentLanguage),
                                        tint = Color.White,
                                        modifier = Modifier.size(15.dp)
                                    )
                                }
                            }

                            // 2c. Browse by Store（按店舖睇商品）
                            IconButton(
                                onClick = {
                                    showStoreBrowseDialog = true
                                    viewModel.loadAllItemsForStoreBrowse { items -> storeBrowseItems = items }
                                },
                                modifier = Modifier
                                    .size(width = 31.dp, height = 48.dp)
                                    .testTag("action_store_browse_btn")
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(29.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xFFE31837)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = LucideIcons.Tag,
                                        contentDescription = if (currentLanguage == AppLanguage.EN) "Items by Store" else "各店舖的商品",
                                        tint = Color.White,
                                        modifier = Modifier.size(15.dp)
                                    )
                                }
                            }

                            // 3. Photo / Upload Image -> Auto PARKnSHOP & Wellcome AI Price Search
                            IconButton(
                                onClick = { openImageSearchChooser() },
                                modifier = Modifier
                                    .size(width = 31.dp, height = 48.dp)
                                    .testTag("action_image_price_scan_btn")
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(29.dp)
                                        .clip(CircleShape)
                                        .background(StampRose),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = LucideIcons.ImageUp,
                                        contentDescription = Strings.imagePriceScanMenu(currentLanguage),
                                        tint = Color.White,
                                        modifier = Modifier.size(15.dp)
                                    )
                                }
                            }

                            // 4. Barcode Scanner (EAN / UPC / QR)
                            IconButton(
                                onClick = { showBarcodeScannerDialog = true },
                                modifier = Modifier
                                    .size(width = 31.dp, height = 48.dp)
                                    .testTag("action_barcode_scan_btn")
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(29.dp)
                                        .clip(CircleShape)
                                        .background(StampIndigo),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = LucideIcons.ScanBarcode,
                                        contentDescription = Strings.barcodeScanMenu(currentLanguage),
                                        tint = Color.White,
                                        modifier = Modifier.size(15.dp)
                                    )
                                }
                            }

                            // 5. Supermarket Price Monitor (PARKnSHOP & Wellcome Deal Tracker)
                            val topBarDealCount = priceWatches.count { it.hasDealAlert }
                            IconButton(
                                onClick = {
                                    showPriceMonitorDialog = true
                                    viewModel.markPriceAlertsRead(context)
                                },
                                modifier = Modifier
                                    .size(width = 31.dp, height = 48.dp)
                                    .testTag("action_price_monitor_btn")
                            ) {
                                Box(
                                    modifier = Modifier.size(30.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(29.dp)
                                            .clip(CircleShape)
                                            .background(StampApricot),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = LucideIcons.Bell,
                                            contentDescription = Strings.priceMonitorMenu(currentLanguage),
                                            tint = Color.White,
                                            modifier = Modifier.size(15.dp)
                                        )
                                    }
                                    if (topBarDealCount > 0) {
                                        Box(
                                            modifier = Modifier
                                                .size(8.dp)
                                                .align(Alignment.TopEnd)
                                                .clip(CircleShape)
                                                .background(CrimsonSolid)
                                                .border(1.dp, Color.White, CircleShape)
                                        )
                                    }
                                }
                            }

                            // 6. Backup & Restore (Cloud)
                            IconButton(
                                onClick = { showBackupDialog = true },
                                modifier = Modifier
                                    .size(width = 31.dp, height = 48.dp)
                                    .testTag("action_google_drive_backup_btn")
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(29.dp)
                                        .clip(CircleShape)
                                        .background(EmeraldSolid),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = LucideIcons.Cloud,
                                        contentDescription = Strings.driveBackup(currentLanguage),
                                        tint = Color.White,
                                        modifier = Modifier.size(15.dp)
                                    )
                                }
                            }

                            // 7. Quick Presets Picker (Zap)
                            IconButton(
                                onClick = { showQuickPresetsPickerDialog = true },
                                modifier = Modifier
                                    .size(width = 31.dp, height = 48.dp)
                                    .testTag("action_quick_presets_btn")
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(29.dp)
                                        .clip(CircleShape)
                                        .background(CatOtherColors.accent),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = LucideIcons.Zap,
                                        contentDescription = Strings.quickPresetsMenu(currentLanguage),
                                        tint = Color.White,
                                        modifier = Modifier.size(15.dp)
                                    )
                                }
                            }

                            // 8. Search Items (Search)
                            IconButton(
                                onClick = { showSearchDialog = true },
                                modifier = Modifier
                                    .size(width = 31.dp, height = 48.dp)
                                    .testTag("action_search_btn")
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(29.dp)
                                        .clip(CircleShape)
                                        .background(searchActionColor),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = LucideIcons.Search,
                                        contentDescription = Strings.searchItemsMenu(currentLanguage),
                                        tint = Color.White,
                                        modifier = Modifier.size(15.dp)
                                    )
                                }
                            }

                            // 9. Share List (Share2)
                            IconButton(
                                onClick = {
                                    if (currentList != null) {
                                        showShareDialog = true
                                    } else {
                                        Toast.makeText(context, Strings.createListBeforeSharePrompt(currentLanguage), Toast.LENGTH_SHORT).show()
                                    }
                                },
                                modifier = Modifier
                                    .size(width = 31.dp, height = 48.dp)
                                    .testTag("action_share_btn")
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(29.dp)
                                        .clip(CircleShape)
                                        .background(PlumSolid),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = LucideIcons.Share2,
                                        contentDescription = Strings.shareList(currentLanguage),
                                        tint = Color.White,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            }

                            // 10. Real-Time Collaboration (Users)
                            IconButton(
                                onClick = { showCollaborationDialog = true },
                                modifier = Modifier
                                    .size(width = 31.dp, height = 48.dp)
                                    .testTag("action_collaborate_btn")
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(29.dp)
                                        .clip(CircleShape)
                                        .background(CoralCTA),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = LucideIcons.Users,
                                        contentDescription = Strings.collaborateMenu(currentLanguage),
                                        tint = Color.White,
                                        modifier = Modifier.size(15.dp)
                                    )
                                }
                            }

                            // 11. Language Switcher Icon (Globe only, no "EN" text)
                            IconButton(
                                onClick = {
                                    val next = if (currentLanguage == AppLanguage.ZH) AppLanguage.EN else AppLanguage.ZH
                                    viewModel.setLanguage(next)
                                },
                                modifier = Modifier
                                    .size(width = 31.dp, height = 48.dp)
                                    .testTag("action_language_toggle")
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(29.dp)
                                        .clip(CircleShape)
                                        .background(BurntTerracotta),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = LucideIcons.Globe,
                                        contentDescription = Strings.currentLanguageLabel(currentLanguage),
                                        tint = Color.White,
                                        modifier = Modifier.size(15.dp)
                                    )
                                }
                            }

                            }

                            // 12. More Menu (3-dots) - mirrors TopAppBar icons & order identically
                            Box {
                                IconButton(
                                    onClick = { showMenu = true },
                                    modifier = Modifier
                                        .size(width = 31.dp, height = 48.dp)
                                        .testTag("action_more_menu_btn")
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(29.dp)
                                            .clip(CircleShape)
                                            .background(Color(0xFF868E96)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = LucideIcons.MoreVertical,
                                            contentDescription = Strings.moreOptions(currentLanguage),
                                            tint = Color.White,
                                            modifier = Modifier.size(15.dp)
                                        )
                                    }
                                }

                                if (showMenu) {
                                    Dialog(
                                        onDismissRequest = { showMenu = false },
                                        properties = DialogProperties(
                                            usePlatformDefaultWidth = false,
                                            decorFitsSystemWindows = false
                                        )
                                    ) {
                                        val menuScrollState = rememberScrollState()
                                        BoxWithConstraints(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .statusBarsPadding()
                                                .navigationBarsPadding()
                                                .clickable(
                                                    interactionSource = remember { MutableInteractionSource() },
                                                    indication = null,
                                                    onClick = { showMenu = false }
                                                )
                                                .padding(
                                                    // v54.40：選單跟住導覽列移到底部，改為喺 bottom bar 上面彈出（留位 = bar 高 + 少少空隙）
                                                    bottom = if (isLandscape) 56.dp else 72.dp,
                                                    end = 10.dp,
                                                    top = if (isLandscape) 16.dp else 52.dp
                                                ),
                                            contentAlignment = Alignment.BottomEnd
                                        ) {
                                            val safeMenuMaxHeight = (maxHeight * 0.85f).coerceIn(220.dp, 540.dp)
                                            Surface(
                                                shape = RoundedCornerShape(16.dp),
                                                color = DarkCardSurface,
                                                border = BorderStroke(1.dp, DarkWarmBorder),
                                                shadowElevation = 10.dp,
                                                modifier = Modifier
                                                    .widthIn(min = 250.dp, max = 310.dp)
                                                    .heightIn(max = safeMenuMaxHeight)
                                                    .clickable(
                                                        interactionSource = remember { MutableInteractionSource() },
                                                        indication = null,
                                                        onClick = {}
                                                    )
                                            ) {
                                                Column(modifier = Modifier.fillMaxWidth()) {
                                                    // 帳戶列（固定置頂，唔會跟住捲走）：已登入顯示名稱，未登入顯示訪客模式
                                                    Row(
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .padding(horizontal = 16.dp, vertical = 10.dp)
                                                            .testTag("more_menu_account_header"),
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                                    ) {
                                                        Box(
                                                            modifier = Modifier
                                                                .size(36.dp)
                                                                .clip(CircleShape)
                                                                .background(OceanBlueSolid),
                                                            contentAlignment = Alignment.Center
                                                        ) {
                                                            Icon(
                                                                imageVector = LucideIcons.Users,
                                                                contentDescription = null,
                                                                tint = Color.White,
                                                                modifier = Modifier.size(18.dp)
                                                            )
                                                        }
                                                        Text(
                                                            text = currentGoogleUser?.displayName?.takeIf { it.isNotBlank() }
                                                                ?: currentGoogleUser?.email
                                                                ?: Strings.guestMode(currentLanguage),
                                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                                            color = WarmIvoryText,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis,
                                                            modifier = Modifier.weight(1f, fill = false)
                                                        )
                                                        // 未登入時，帳戶列最右邊加「登入」按鈕（撳落去即用 Google 登入）
                                                        if (currentGoogleUser == null) {
                                                            Button(
                                                                onClick = {
                                                                    showMenu = false
                                                                    performGoogleSignIn { }
                                                                },
                                                                colors = ButtonDefaults.buttonColors(
                                                                    containerColor = CoralCTA,
                                                                    contentColor = OnCoralCTA
                                                                ),
                                                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp),
                                                                shape = RoundedCornerShape(50),
                                                                modifier = Modifier.testTag("more_menu_sign_in_btn")
                                                            ) {
                                                                Text(
                                                                    text = Strings.signInShort(currentLanguage),
                                                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                                                                )
                                                            }
                                                        }
                                                    }
                                                    HorizontalDivider(color = DarkWarmBorder)
                                                    Column(
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .weight(1f, fill = false)
                                                            .verticalScroll(menuScrollState)
                                                            .padding(vertical = 4.dp)
                                                    ) {
                                    // 0. Receipt Scan 收據掃描入單 (matches TopAppBar #0, v54.19)
                                    DropdownMenuItem(
                                        text = { Text(Strings.receiptScanMenu(currentLanguage)) },
                                        onClick = {
                                            showMenu = false
                                            openReceiptScanChooser()
                                        },
                                        leadingIcon = {
                                            Box(
                                                modifier = Modifier
                                                    .size(24.dp)
                                                    .clip(CircleShape)
                                                    .background(Color(0xFFE64980)),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(LucideIcons.Receipt, contentDescription = null, tint = Color.White, modifier = Modifier.size(13.dp))
                                            }
                                        },
                                        modifier = Modifier.testTag("menu_receipt_scan")
                                    )
                                    // 0b. Receipt History 收據記錄 (v54.19)
                                    DropdownMenuItem(
                                        text = { Text(Strings.receiptHistoryTitle(currentLanguage)) },
                                        onClick = {
                                            showMenu = false
                                            viewModel.refreshReceiptHistory(context)
                                            showReceiptHistoryDialog = true
                                        },
                                        leadingIcon = {
                                            Box(
                                                modifier = Modifier
                                                    .size(24.dp)
                                                    .clip(CircleShape)
                                                    .background(PlumSolid),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(LucideIcons.History, contentDescription = null, tint = Color.White, modifier = Modifier.size(13.dp))
                                            }
                                        },
                                        modifier = Modifier.testTag("menu_receipt_history")
                                    )
                                    // 0c. Expense Stats 開支統計 (v54.29，鏡像頂欄新 icon；v54.42 開新視窗）
                                    DropdownMenuItem(
                                        text = { Text(Strings.expenseTitle(currentLanguage)) },
                                        onClick = {
                                            showMenu = false
                                            context.startActivity(
                                                Intent(context, ExpenseStatsActivity::class.java)
                                            )
                                        },
                                        leadingIcon = {
                                            Box(
                                                modifier = Modifier
                                                    .size(24.dp)
                                                    .clip(CircleShape)
                                                    .background(Color(0xFFE31837)),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(LucideIcons.ChartColumn, contentDescription = null, tint = Color.White, modifier = Modifier.size(13.dp))
                                            }
                                        },
                                        modifier = Modifier.testTag("menu_expense_stats")
                                    )
                                    // 0d. Keyword Special Alerts 關鍵字特價訂閱 (v54.31，鏡像頂欄新 icon)
                                    DropdownMenuItem(
                                        text = { Text(Strings.keywordSubsTitle(currentLanguage)) },
                                        onClick = {
                                            showMenu = false
                                            showKeywordSubsDialog = true
                                        },
                                        leadingIcon = {
                                            Box(
                                                modifier = Modifier
                                                    .size(24.dp)
                                                    .clip(CircleShape)
                                                    .background(KeywordSubsBlue),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(LucideIcons.Bell, contentDescription = null, tint = Color.White, modifier = Modifier.size(13.dp))
                                            }
                                        },
                                        modifier = Modifier.testTag("menu_keyword_subs")
                                    )
                                    // 0e. Loyalty Card Wallet 會員卡錢包 (v54.32，鏡像頂欄新 icon)
                                    DropdownMenuItem(
                                        text = { Text(Strings.walletTitle(currentLanguage)) },
                                        onClick = {
                                            showMenu = false
                                            walletInitialTab = WalletTab.CARDS
                                            showWalletDialog = true
                                        },
                                        leadingIcon = {
                                            Box(
                                                modifier = Modifier
                                                    .size(24.dp)
                                                    .clip(CircleShape)
                                                    .background(WalletPurple),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(LucideIcons.Wallet, contentDescription = null, tint = Color.White, modifier = Modifier.size(13.dp))
                                            }
                                        },
                                        modifier = Modifier.testTag("menu_wallet")
                                    )
                                    // 0f. 優惠券到期提醒 (v54.44，鏡像錢包優惠券分頁；Tag icon，同一紫色)
                                    DropdownMenuItem(
                                        text = { Text(Strings.couponTitle(currentLanguage)) },
                                        onClick = {
                                            showMenu = false
                                            walletInitialTab = WalletTab.COUPONS
                                            showWalletDialog = true
                                        },
                                        leadingIcon = {
                                            Box(
                                                modifier = Modifier
                                                    .size(24.dp)
                                                    .clip(CircleShape)
                                                    .background(WalletPurple),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(LucideIcons.Tag, contentDescription = null, tint = Color.White, modifier = Modifier.size(13.dp))
                                            }
                                        },
                                        modifier = Modifier.testTag("menu_coupons")
                                    )
                                    // 1. Storage Inventory (matches TopAppBar #1)
                                    DropdownMenuItem(
                                        text = { Text(Strings.storageInventoryTitle(currentLanguage)) },
                                        onClick = {
                                            showMenu = false
                                            showStorageInventoryDialog = true
                                            onOpenStorageInventory()
                                        },
                                        leadingIcon = {
                                            Box(
                                                modifier = Modifier
                                                    .size(24.dp)
                                                    .clip(CircleShape)
                                                    .background(CatFrozenColors.accent),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(LucideIcons.Package, contentDescription = null, tint = Color.White, modifier = Modifier.size(13.dp))
                                            }
                                        },
                                        modifier = Modifier.testTag("menu_storage_inventory")
                                    )
                                    // 2. Supermarket Price Comparison (matches TopAppBar #2)
                                    DropdownMenuItem(
                                        text = { Text(Strings.supermarketPriceCheck(currentLanguage)) },
                                        onClick = {
                                            showMenu = false
                                            aiRecognizedProduct = null
                                            priceCheckTargetItem = null
                                            priceCheckItemName = ""
                                        },
                                        leadingIcon = {
                                            Box(
                                                modifier = Modifier
                                                    .size(24.dp)
                                                    .clip(CircleShape)
                                                    .background(OceanBlueSolid),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(LucideIcons.Store, contentDescription = null, tint = Color.White, modifier = Modifier.size(13.dp))
                                            }
                                        },
                                        modifier = Modifier.testTag("menu_supermarket_price")
                                    )
                                    // 2b. HK Store Map (matches TopAppBar #2b)
                                    DropdownMenuItem(
                                        text = { Text(Strings.storeMapMenu(currentLanguage)) },
                                        onClick = {
                                            showMenu = false
                                            showStoreMapDialog = true
                                        },
                                        leadingIcon = {
                                            Box(
                                                modifier = Modifier
                                                    .size(24.dp)
                                                    .clip(CircleShape)
                                                    .background(EmeraldSolid),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(LucideIcons.MapPin, contentDescription = null, tint = Color.White, modifier = Modifier.size(13.dp))
                                            }
                                        },
                                        modifier = Modifier.testTag("menu_store_map")
                                    )
                                    // 3. Photo or Upload Image Price Search (matches TopAppBar #3)
                                    DropdownMenuItem(
                                        text = { Text(Strings.imagePriceScanMenu(currentLanguage)) },
                                        onClick = {
                                            showMenu = false
                                            openImageSearchChooser()
                                        },
                                        leadingIcon = {
                                            Box(
                                                modifier = Modifier
                                                    .size(24.dp)
                                                    .clip(CircleShape)
                                                    .background(StampRose),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(LucideIcons.ImageUp, contentDescription = null, tint = Color.White, modifier = Modifier.size(13.dp))
                                            }
                                        },
                                        modifier = Modifier.testTag("menu_image_price_scan")
                                    )
                                    // 4. Barcode Scanner (matches TopAppBar #4)
                                    DropdownMenuItem(
                                        text = { Text(Strings.barcodeScanMenu(currentLanguage)) },
                                        onClick = {
                                            showMenu = false
                                            showBarcodeScannerDialog = true
                                        },
                                        leadingIcon = {
                                            Box(
                                                modifier = Modifier
                                                    .size(24.dp)
                                                    .clip(CircleShape)
                                                    .background(StampIndigo),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(LucideIcons.ScanBarcode, contentDescription = null, tint = Color.White, modifier = Modifier.size(13.dp))
                                            }
                                        },
                                        modifier = Modifier.testTag("menu_barcode_scan")
                                    )
                                    // 3b. Price Monitor (PARKnSHOP & Wellcome Deal Tracker)
                                    val dealBadgeCount = priceWatches.count { it.hasDealAlert }
                                    DropdownMenuItem(
                                        text = {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Text(Strings.priceMonitorMenu(currentLanguage))
                                                if (dealBadgeCount > 0) {
                                                    Surface(
                                                        shape = RoundedCornerShape(50),
                                                        color = StampApricot
                                                    ) {
                                                        Text(
                                                            text = "$dealBadgeCount",
                                                            style = MaterialTheme.typography.labelSmall.copy(
                                                                fontWeight = FontWeight.Bold,
                                                                fontSize = 10.5.sp
                                                            ),
                                                            color = Color.White,
                                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                                        )
                                                    }
                                                }
                                            }
                                        },
                                        onClick = {
                                            showMenu = false
                                            showPriceMonitorDialog = true
                                            viewModel.markPriceAlertsRead(context)
                                        },
                                        leadingIcon = {
                                            Box(
                                                modifier = Modifier
                                                    .size(24.dp)
                                                    .clip(CircleShape)
                                                    .background(StampApricot),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(LucideIcons.Bell, contentDescription = null, tint = Color.White, modifier = Modifier.size(13.dp))
                                            }
                                        },
                                        modifier = Modifier.testTag("menu_price_monitor")
                                    )
                                    // 4. Backup & Restore (matches TopAppBar #4)
                                    DropdownMenuItem(
                                        text = { Text(Strings.backupRestoreMenu(currentLanguage)) },
                                        onClick = {
                                            showMenu = false
                                            showBackupDialog = true
                                        },
                                        leadingIcon = {
                                            Box(
                                                modifier = Modifier
                                                    .size(24.dp)
                                                    .clip(CircleShape)
                                                    .background(EmeraldSolid),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(LucideIcons.Cloud, contentDescription = null, tint = Color.White, modifier = Modifier.size(13.dp))
                                            }
                                        },
                                        modifier = Modifier.testTag("menu_backup_restore")
                                    )
                                    // 5. Quick Presets Picker (matches TopAppBar #5)
                                    DropdownMenuItem(
                                        text = { Text(Strings.quickPresetsMenu(currentLanguage)) },
                                        onClick = {
                                            showMenu = false
                                            showQuickPresetsPickerDialog = true
                                        },
                                        leadingIcon = {
                                            Box(
                                                modifier = Modifier
                                                    .size(24.dp)
                                                    .clip(CircleShape)
                                                    .background(CatOtherColors.accent),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(LucideIcons.Zap, contentDescription = null, tint = Color.White, modifier = Modifier.size(13.dp))
                                            }
                                        },
                                        modifier = Modifier.testTag("menu_quick_presets")
                                    )
                                    // 6. Search Items (matches TopAppBar #6)
                                    DropdownMenuItem(
                                        text = { Text(Strings.searchItemsMenu(currentLanguage)) },
                                        onClick = {
                                            showMenu = false
                                            showSearchDialog = true
                                        },
                                        leadingIcon = {
                                            Box(
                                                modifier = Modifier
                                                    .size(24.dp)
                                                    .clip(CircleShape)
                                                    .background(searchActionColor),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(LucideIcons.Search, contentDescription = null, tint = Color.White, modifier = Modifier.size(13.dp))
                                            }
                                        },
                                        modifier = Modifier.testTag("menu_search_items")
                                    )
                                    // 7. Share List (matches TopAppBar #7)
                                    DropdownMenuItem(
                                        text = { Text(Strings.shareList(currentLanguage)) },
                                        onClick = {
                                            showMenu = false
                                            if (currentList != null) {
                                                showShareDialog = true
                                            } else {
                                                Toast.makeText(context, Strings.createListBeforeSharePrompt(currentLanguage), Toast.LENGTH_SHORT).show()
                                            }
                                        },
                                        leadingIcon = {
                                            Box(
                                                modifier = Modifier
                                                    .size(24.dp)
                                                    .clip(CircleShape)
                                                    .background(PlumSolid),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(LucideIcons.Share2, contentDescription = null, tint = Color.White, modifier = Modifier.size(12.dp))
                                            }
                                        },
                                        modifier = Modifier.testTag("menu_share_list")
                                    )
                                    // 8. Real-Time Collaboration (matches TopAppBar #8)
                                    DropdownMenuItem(
                                        text = { Text(Strings.collaborateMenu(currentLanguage)) },
                                        onClick = {
                                            showMenu = false
                                            showCollaborationDialog = true
                                        },
                                        leadingIcon = {
                                            Box(
                                                modifier = Modifier
                                                    .size(24.dp)
                                                    .clip(CircleShape)
                                                    .background(CoralCTA),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(LucideIcons.Users, contentDescription = null, tint = Color.White, modifier = Modifier.size(13.dp))
                                            }
                                        },
                                        modifier = Modifier.testTag("menu_collaborate")
                                    )
                                    // 9. Language Switcher (matches TopAppBar #9)
                                    DropdownMenuItem(
                                        text = { Text(if (currentLanguage == AppLanguage.ZH) "Switch to English (切換英文)" else "切換為繁體中文 (Chinese)") },
                                        onClick = {
                                            showMenu = false
                                            val next = if (currentLanguage == AppLanguage.ZH) AppLanguage.EN else AppLanguage.ZH
                                            viewModel.setLanguage(next)
                                        },
                                        leadingIcon = {
                                            Box(
                                                modifier = Modifier
                                                    .size(24.dp)
                                                    .clip(CircleShape)
                                                    .background(BurntTerracotta),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(LucideIcons.Globe, contentDescription = null, tint = Color.White, modifier = Modifier.size(13.dp))
                                            }
                                        },
                                        modifier = Modifier.testTag("menu_switch_language")
                                    )
                                    // v54.26 外觀設定（暗黑模式 + 自訂主色）
                                    DropdownMenuItem(
                                        text = { Text(Strings.appearanceTitle(currentLanguage)) },
                                        onClick = {
                                            showMenu = false
                                            showAppearanceDialog = true
                                        },
                                        leadingIcon = {
                                            Box(
                                                modifier = Modifier
                                                    .size(24.dp)
                                                    .clip(CircleShape)
                                                    .background(CoralCTA),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(LucideIcons.Sparkles, contentDescription = null, tint = Color.White, modifier = Modifier.size(13.dp))
                                            }
                                        },
                                        modifier = Modifier.testTag("menu_appearance")
                                    )
                                    HorizontalDivider(color = DarkWarmBorder, modifier = Modifier.padding(vertical = 2.dp))
                                    DropdownMenuItem(
                                        text = { Text(Strings.manageCategoriesTitle(currentLanguage)) },
                                        onClick = {
                                            showMenu = false
                                            showCustomCategoryDialog = true
                                        },
                                        leadingIcon = {
                                            Icon(LucideIcons.Bookmark, contentDescription = null, tint = PlumSolid, modifier = Modifier.size(18.dp))
                                        },
                                        modifier = Modifier.testTag("menu_custom_categories")
                                    )
                                    DropdownMenuItem(
                                        text = { Text(Strings.managePresetsTitle(currentLanguage)) },
                                        onClick = {
                                            showMenu = false
                                            showManagePresetsDialog = true
                                        },
                                        leadingIcon = {
                                            Icon(LucideIcons.SlidersHorizontal, contentDescription = null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(18.dp))
                                        },
                                        modifier = Modifier.testTag("menu_manage_presets")
                                    )
                                    if (currentList != null) {
                                        DropdownMenuItem(
                                            text = { Text(Strings.editListMenu(currentLanguage)) },
                                            onClick = {
                                                showMenu = false
                                                showEditListDialog = true
                                            },
                                            leadingIcon = {
                                                Icon(LucideIcons.Pencil, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
                                            },
                                            modifier = Modifier.testTag("menu_edit_list")
                                        )
                                        DropdownMenuItem(
                                            text = { Text(Strings.clearPurchasedMenu(currentLanguage)) },
                                            onClick = {
                                                showMenu = false
                                                showClearPurchasedConfirm = true
                                            },
                                            leadingIcon = {
                                                Icon(LucideIcons.Eraser, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
                                            },
                                            modifier = Modifier.testTag("menu_clear_purchased")
                                        )
                                        DropdownMenuItem(
                                            text = { Text(Strings.deleteListMenu(currentLanguage), color = MaterialTheme.colorScheme.error) },
                                            onClick = {
                                                showMenu = false
                                                showDeleteListConfirm = true
                                            },
                                            leadingIcon = {
                                                Icon(LucideIcons.Trash2, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                                            },
                                            modifier = Modifier.testTag("menu_delete_list")
                                        )
                                    }
                                                    }
                                                    HorizontalDivider(color = DarkWarmBorder)
                                                    val isSignedIn = currentGoogleUser != null || Firebase.auth.currentUser != null
                                                    Row(
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .padding(horizontal = 6.dp, vertical = 4.dp),
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                                    ) {
                                                        Row(
                                                            verticalAlignment = Alignment.CenterVertically,
                                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                            modifier = Modifier
                                                                .weight(1f)
                                                                .heightIn(min = 48.dp)
                                                                .clip(RoundedCornerShape(10.dp))
                                                                .clickable {
                                                                    showMenu = false
                                                                    showAboutDialog = true
                                                                }
                                                                .padding(horizontal = 10.dp, vertical = 8.dp)
                                                                .testTag("menu_about")
                                                        ) {
                                                            Icon(
                                                                LucideIcons.Info,
                                                                contentDescription = null,
                                                                tint = CoralCTA,
                                                                modifier = Modifier.size(18.dp)
                                                            )
                                                            Text(
                                                                text = Strings.aboutMenu(currentLanguage),
                                                                style = MaterialTheme.typography.bodyMedium.copy(
                                                                    fontWeight = FontWeight.Medium
                                                                ),
                                                                color = WarmIvoryText,
                                                                maxLines = 1,
                                                                overflow = TextOverflow.Ellipsis
                                                            )
                                                            Surface(
                                                                shape = RoundedCornerShape(50),
                                                                color = CoralCTA.copy(alpha = 0.12f)
                                                            ) {
                                                                Text(
                                                                    text = "v${BuildConfig.VERSION_NAME}",
                                                                    style = MaterialTheme.typography.labelSmall.copy(
                                                                        fontSize = 10.sp,
                                                                        fontWeight = FontWeight.Bold
                                                                    ),
                                                                    color = CoralCTA,
                                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                                                )
                                                            }
                                                        }
                                                        if (isSignedIn) {
                                                            Row(
                                                                verticalAlignment = Alignment.CenterVertically,
                                                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                                                                modifier = Modifier
                                                                    .heightIn(min = 48.dp)
                                                                    .clip(RoundedCornerShape(10.dp))
                                                                    .clickable {
                                                                        showMenu = false
                                                                        currentGoogleUser = null
                                                                        onSignOut()
                                                                    }
                                                                    .padding(horizontal = 10.dp, vertical = 8.dp)
                                                                    .testTag("menu_sign_out")
                                                            ) {
                                                                Icon(
                                                                    LucideIcons.LogOut,
                                                                    contentDescription = null,
                                                                    tint = WarmSandSubtext,
                                                                    modifier = Modifier.size(16.dp)
                                                                )
                                                                Text(
                                                                    text = Strings.signOutMenu(currentLanguage),
                                                                    style = MaterialTheme.typography.bodySmall.copy(
                                                                        fontWeight = FontWeight.Medium
                                                                    ),
                                                                    color = WarmSandSubtext,
                                                                    maxLines = 1
                                                                )
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        },
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = LightPinkTopBar
                        )
                    )
                }
            },
            floatingActionButton = {
                ExtendedFloatingActionButton(
                    onClick = {
                        if (allLists.isEmpty()) {
                            Toast.makeText(context, Strings.createListFirstPrompt(currentLanguage), Toast.LENGTH_LONG).show()
                            showAddListDialog = true
                        } else {
                            showAddItemDialog = true
                        }
                    },
                    icon = {
                        Icon(
                            imageVector = LucideIcons.Plus,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                    },
                    text = {
                        Text(
                            text = Strings.addNewItem(currentLanguage),
                            fontWeight = FontWeight.Bold
                        )
                    },
                    shape = RoundedCornerShape(50),
                    containerColor = VividRedCTA,
                    contentColor = Color.White,
                    elevation = FloatingActionButtonDefaults.elevation(
                        defaultElevation = 8.dp,
                        pressedElevation = 12.dp
                    ),
                    modifier = Modifier
                        .shadow(
                            elevation = 12.dp,
                            shape = RoundedCornerShape(50),
                            ambientColor = WarmShadowColor.copy(alpha = 0.45f),
                            spotColor = WarmShadowColor.copy(alpha = 0.35f)
                        )
                        .testTag("fab_add_item")
                )
            }
        ) { innerPadding ->
            if (isLandscape) {
                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .displayCutoutPadding()
                ) {
                    val leftPaneWidth = (maxWidth * 0.37f).coerceIn(250.dp, 336.dp)
                    Row(modifier = Modifier.fillMaxSize()) {
                        // Left Pane: Lists, Hero Progress Ring Card, Quick Add
                        Surface(
                            modifier = Modifier
                                .width(leftPaneWidth)
                                .fillMaxHeight(),
                            color = DarkCardSurface.copy(alpha = 0.94f)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .verticalScroll(rememberScrollState())
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = Strings.shoppingListsTitle(currentLanguage),
                                        style = MaterialTheme.typography.titleSmall.copy(
                                            fontSize = 14.5.sp,
                                            fontWeight = FontWeight.Bold
                                        ),
                                        color = WarmIvoryText,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Surface(
                                            shape = RoundedCornerShape(50),
                                            color = CoralCTA,
                                            modifier = Modifier
                                                .clickable { showAddListDialog = true }
                                                .testTag("chip_add_new_list")
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Icon(LucideIcons.Plus, contentDescription = "新增清單", modifier = Modifier.size(12.dp), tint = OnCoralCTA)
                                                Spacer(modifier = Modifier.width(3.dp))
                                                Text(
                                                    text = if (currentLanguage == AppLanguage.EN) "New" else "新增",
                                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 12.sp, fontWeight = FontWeight.Bold),
                                                    color = OnCoralCTA
                                                )
                                            }
                                        }
                                        if (currentList != null) {
                                            Surface(
                                                shape = RoundedCornerShape(50),
                                                color = PlumSolid,
                                                modifier = Modifier
                                                    .clickable { showEditListDialog = true }
                                                    .testTag("chip_edit_list_land")
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Icon(LucideIcons.Pencil, contentDescription = Strings.editListShort(currentLanguage), modifier = Modifier.size(12.dp), tint = Color.White)
                                                    Spacer(modifier = Modifier.width(3.dp))
                                                    Text(
                                                        text = if (currentLanguage == AppLanguage.EN) "Edit" else "編輯",
                                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 12.sp, fontWeight = FontWeight.Bold),
                                                        color = Color.White
                                                    )
                                                }
                                            }
                                        }
                                        if (currentList != null) {
                                            Surface(
                                                shape = RoundedCornerShape(50),
                                                color = CrimsonSolid,
                                                modifier = Modifier
                                                    .clickable { showDeleteListConfirm = true }
                                                    .testTag("chip_delete_list_land")
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Icon(LucideIcons.Trash2, contentDescription = Strings.deleteListShort(currentLanguage), modifier = Modifier.size(12.dp), tint = Color.White)
                                                    Spacer(modifier = Modifier.width(3.dp))
                                                    Text(
                                                        text = Strings.delete(currentLanguage),
                                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 12.sp, fontWeight = FontWeight.Bold),
                                                        color = Color.White
                                                    )
                                                }
                                            }
                                        }
                                        Surface(
                                            shape = RoundedCornerShape(50),
                                            color = OceanBlueSolid,
                                            modifier = Modifier
                                                .clickable { showCollaborationDialog = true }
                                                .testTag("chip_collaborate_land")
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Icon(LucideIcons.Users, contentDescription = Strings.collaborateShort(currentLanguage), modifier = Modifier.size(12.dp), tint = Color.White)
                                                Spacer(modifier = Modifier.width(3.dp))
                                                Text(
                                                    text = if (currentLanguage == AppLanguage.EN) "Share" else "協作",
                                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 12.sp, fontWeight = FontWeight.Bold),
                                                    color = Color.White
                                                )
                                            }
                                        }
                                    }
                                }

                                // 店舖篩選列（清單列上面）：撳店舖即出該店舖所有商品
                                StoreFilterRow(
                                    storeTags = storeTags,
                                    selectedStoreFilter = selectedStoreFilter,
                                    lang = currentLanguage,
                                    onSelectStore = { viewModel.setStoreFilter(it) },
                                    onManageStores = { showStoreManagerDialog = true },
                                    horizontalPadding = 0.dp
                                )

                                // Solid Lists Pills
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    allLists.forEach { list ->
                                        val isSelected = list.id == selectedListId
                                        val isDefaultDailyList = list.name == "日常採買清單" || list.name == "日常採購清單" || list.name == "日常購物清單" || list.name == "日常記住買" || list.name == "日常清單"
                                        val chipColor = if (isDefaultDailyList && (list.colorHex == "#006C4C" || list.colorHex == "#B67C5E" || list.colorHex == "#1BCBF2" || list.colorHex.isBlank())) {
                                            PlumSolid
                                        } else {
                                            try {
                                                Color(android.graphics.Color.parseColor(list.colorHex))
                                            } catch (_: Exception) {
                                                PlumSolid
                                            }
                                        }
                                        val displayName = if (isDefaultDailyList) {
                                            Strings.defaultListName(currentLanguage)
                                        } else {
                                            list.name
                                        }
                                        val isCyanPill = !isSelected || chipColor == DarkButtonNeutral
                                        val pillContentColor = if (isCyanPill) OnDarkButtonNeutral else Color.White

                                        Surface(
                                            shape = RoundedCornerShape(50),
                                            color = if (isSelected) chipColor else DarkButtonNeutral,
                                            modifier = Modifier
                                                .then(
                                                    if (isSelected) Modifier
                                                        .shadow(
                                                            elevation = 3.dp,
                                                            shape = RoundedCornerShape(50),
                                                            ambientColor = WarmShadowColor.copy(alpha = 0.4f),
                                                            spotColor = WarmShadowColor.copy(alpha = 0.3f)
                                                        )
                                                        .border(
                                                            width = 1.5.dp,
                                                            color = Color.White,
                                                            shape = RoundedCornerShape(50)
                                                        ) else Modifier
                                                )
                                                .clickable { viewModel.selectList(list.id) }
                                                .testTag("list_tab_${list.id}")
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(7.dp)
                                                        .clip(CircleShape)
                                                        .background(
                                                            if (isSelected) pillContentColor
                                                            else if (chipColor == DarkButtonNeutral) OnDarkButtonNeutral.copy(alpha = 0.7f)
                                                            else chipColor
                                                        )
                                                )
                                                Spacer(modifier = Modifier.width(5.dp))
                                                Text(
                                                    text = displayName,
                                                    style = MaterialTheme.typography.labelMedium.copy(
                                                        fontSize = 13.sp,
                                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold
                                                    ),
                                                    color = pillContentColor
                                                )
                                                if (list.isShared) {
                                                    Spacer(modifier = Modifier.width(4.dp))
                                                    Icon(
                                                        imageVector = LucideIcons.Users,
                                                        contentDescription = Strings.collaborateShort(currentLanguage),
                                                        tint = pillContentColor,
                                                        modifier = Modifier.size(12.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }

                                // （採購進度卡已移除）

                                // v54.21：語音新增 bar 縮短，旁邊加「今日特價」掣；其他 layout 不變
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                InlineQuickAddBar(
                                    lang = currentLanguage,
                                    isVoiceListening = voiceController.isListening,
                                    voicePartialText = voiceController.partialText,
                                    voiceRmsLevel = voiceController.rmsLevel,
                                    voiceLocaleTag = voiceLocaleTag,
                                    onVoiceLocaleChange = { setVoiceLocaleTag(it) },
                                    onMicClick = { voiceController.toggleListening() },
                                    onBarcodeClick = { showBarcodeScannerDialog = true },
                                    onQuickAdd = { itemName ->
                                        if (allLists.isEmpty()) {
                                            Toast.makeText(context, Strings.createListFirstPrompt(currentLanguage), Toast.LENGTH_LONG).show()
                                            showAddListDialog = true
                                        } else {
                                            val fallbackCat = if (selectedCategory != "全部") selectedCategory else CategoryCatalog.CATEGORY_OTHER
                                            val parsed = VoiceGroceryParser.parseSingleItem(itemName, fallbackCat)
                                            viewModel.addItem(
                                                name = parsed.name,
                                                category = parsed.category,
                                                quantity = parsed.quantity,
                                                unit = parsed.unit,
                                                price = null,
                                                notes = ""
                                            )
                                        }
                                    },
                                    modifier = Modifier.weight(1f)
                                )
                                TodaySpecialsEntryButton(lang = currentLanguage) { showTodaySpecialsDialog = true }
                                }

                                if (allItemsForList.any { it.isPurchased }) {
                                    Button(
                                        onClick = { showClearPurchasedConfirm = true },
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = RoundedCornerShape(50),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = CrimsonSolid,
                                            contentColor = Color.White
                                        ),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                                    ) {
                                        Icon(LucideIcons.Eraser, contentDescription = null, modifier = Modifier.size(14.dp))
                                        Spacer(modifier = Modifier.width(5.dp))
                                        Text(
                                            text = if (currentLanguage == AppLanguage.EN) "Clear Purchased" else "清除已購項目",
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                            }
                        }

                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .width(1.dp)
                                .background(DarkWarmBorder.copy(alpha = 0.7f))
                        )

                        // Right Pane: Slim Pinned Status Bar + Unified Scrollable Canvas (Categories + Price Monitor + Aisle Cards)
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            StatusSegmentedPillBar(
                                filterPurchased = filterPurchased,
                                allCount = allItemsForList.size,
                                toBuyCount = allItemsForList.count { !it.isPurchased },
                                purchasedCount = allItemsForList.count { it.isPurchased },
                                lang = currentLanguage,
                                onSelect = { viewModel.setFilterPurchased(it) },
                                modifier = Modifier.fillMaxWidth()
                            )

                            if (searchQuery.isNotBlank()) {
                                Spacer(modifier = Modifier.height(6.dp))
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = AmberSolid.copy(alpha = 0.14f),
                                    border = BorderStroke(1.dp, AmberSolid),
                                    modifier = Modifier
                                        .clickable { showSearchDialog = true }
                                        .testTag("active_search_chip_land")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(LucideIcons.Search, contentDescription = null, tint = AmberSolid, modifier = Modifier.size(14.dp))
                                        Text(
                                            text = if (currentLanguage == AppLanguage.EN) "Search: $searchQuery" else "搜尋：$searchQuery",
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                            color = WarmIvoryText,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Icon(
                                            imageVector = LucideIcons.X,
                                            contentDescription = Strings.clearSearch(currentLanguage),
                                            tint = WarmSandSubtext,
                                            modifier = Modifier
                                                .size(15.dp)
                                                .clickable { viewModel.setSearchQuery("") }
                                        )
                                    }
                                }
                            }

                            LazyColumn(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                                contentPadding = PaddingValues(top = 6.dp, bottom = 78.dp)
                            ) {
                                item(key = "land_price_monitor") {
                                    PriceMonitorBanner(
                                        watches = priceWatches,
                                        isChecking = isCheckingPriceWatches,
                                        lang = currentLanguage,
                                        onOpenMonitor = {
                                            showPriceMonitorDialog = true
                                            viewModel.markPriceAlertsRead(context)
                                        },
                                        onRefreshNow = {
                                            viewModel.checkAllPriceWatchesNow(context) { checked, newDeals, totalDeals ->
                                                val msg = if (currentLanguage == AppLanguage.EN) {
                                                    "Checked $checked items: $totalDeals deal(s) ($newDeals new)"
                                                } else {
                                                    "已檢查 $checked 項追蹤商品：共有 $totalDeals 項特價（新觸發 $newDeals 項）"
                                                }
                                                Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                                            }
                                        },
                                        onSelectWatch = { watch ->
                                            // v54.20：撳追蹤商品開價錢走勢（舊嘅特價詳情喺走勢頁「查看詳情」入面）
                                            selectedWatchForTrend = watch
                                            viewModel.markPriceAlertsRead(context)
                                        },
                                        trendSummaries = priceTrendSummaries
                                    )
                                }

                                if (expiredCount > 0 || expiringSoonCount > 0) {
                                    item(key = "land_expiry_banner") {
                                        ExpiryReminderBanner(
                                            expiredCount = expiredCount,
                                            expiringSoonCount = expiringSoonCount,
                                            sampleNames = expiringSampleNames,
                                            lang = currentLanguage,
                                            onClick = { showExpiryListDialog = true }
                                        )
                                    }
                                }

                                item(key = "land_category_chips") {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        availableCategories.forEach { cat ->
                                            val isSelected = selectedCategory == cat
                                            val catColors = categoryColorScheme(cat)
                                            FilterChip(
                                                selected = isSelected,
                                                onClick = { viewModel.setCategory(cat) },
                                                leadingIcon = if (cat != "全部") {
                                                    {
                                                        Icon(
                                                            imageVector = Strings.categoryIcon(cat, customCategoryIcons),
                                                            contentDescription = null,
                                                            tint = Color.White,
                                                            modifier = Modifier.size(14.dp)
                                                        )
                                                    }
                                                } else null,
                                                label = {
                                                    Text(
                                                        text = Strings.category(cat, currentLanguage),
                                                        fontSize = 13.sp,
                                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold
                                                    )
                                                },
                                                shape = RoundedCornerShape(50),
                                                colors = FilterChipDefaults.filterChipColors(
                                                    containerColor = catColors.solidDeep,
                                                    labelColor = Color.White,
                                                    selectedContainerColor = catColors.accent,
                                                    selectedLabelColor = Color.White
                                                ),
                                                border = FilterChipDefaults.filterChipBorder(
                                                    enabled = true,
                                                    selected = isSelected,
                                                    borderColor = Color.Transparent,
                                                    selectedBorderColor = Color.White.copy(alpha = 0.85f),
                                                    borderWidth = 0.dp,
                                                    selectedBorderWidth = 1.5.dp
                                                ),
                                                modifier = Modifier.testTag("category_filter_$cat")
                                            )
                                        }
                                        FilterChip(
                                            selected = false,
                                            onClick = { showCustomCategoryDialog = true },
                                            leadingIcon = {
                                                Icon(
                                                    imageVector = LucideIcons.Plus,
                                                    contentDescription = null,
                                                    tint = WarmIvoryText,
                                                    modifier = Modifier.size(14.dp)
                                                )
                                            },
                                            label = {
                                                Text(
                                                    text = Strings.addCustomCategoryShort(currentLanguage),
                                                    fontSize = 13.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = WarmIvoryText
                                                )
                                            },
                                            shape = RoundedCornerShape(50),
                                            colors = FilterChipDefaults.filterChipColors(
                                                containerColor = DarkCardElevated,
                                                labelColor = WarmIvoryText
                                            ),
                                            border = FilterChipDefaults.filterChipBorder(
                                                enabled = true,
                                                selected = false,
                                                borderColor = DarkWarmBorder,
                                                borderWidth = 1.dp
                                            ),
                                            modifier = Modifier.testTag("add_custom_category_chip_land")
                                        )
                                    }
                                }

                                if (lowStockItems.isNotEmpty()) {
                                    item(key = "land_low_stock_banner") {
                                        LowStockBanner(
                                            lowItems = lowStockItems,
                                            lang = currentLanguage,
                                            onClick = { showLowStockDialog = true }
                                        )
                                    }
                                }

                                if (rawItemsUiState is UiState.Loading) {
                                    item(key = "land_loading") {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(vertical = 32.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            CircularProgressIndicator(color = CoralCTA)
                                        }
                                    }
                                } else if (groupedAisles.isEmpty()) {
                                    item(key = "land_empty") {
                                        val isFilteredEmpty = searchQuery.isNotBlank() || selectedCategory != "全部" || filterPurchased != null
                                        val hasNoLists = allLists.isEmpty() && !isFilteredEmpty
                                        Surface(
                                            shape = RoundedCornerShape(18.dp),
                                            color = DarkCardSurface.copy(alpha = 0.92f),
                                            border = BorderStroke(1.dp, DarkWarmBorder),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Column(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(vertical = 22.dp, horizontal = 16.dp),
                                                horizontalAlignment = Alignment.CenterHorizontally,
                                                verticalArrangement = Arrangement.Center
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(48.dp)
                                                        .clip(RoundedCornerShape(14.dp))
                                                        .background(if (isFilteredEmpty) EmptyIconBg else BurntTerracotta),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Icon(
                                                        imageVector = if (isFilteredEmpty) LucideIcons.Search else LucideIcons.ShoppingBag,
                                                        contentDescription = null,
                                                        tint = if (isFilteredEmpty) Color(0xFF6B7280) else Color.White,
                                                        modifier = Modifier.size(22.dp)
                                                    )
                                                }
                                                Spacer(modifier = Modifier.height(8.dp))
                                                Text(
                                                    text = when {
                                                        isFilteredEmpty -> Strings.noMatchTitle(currentLanguage)
                                                        hasNoLists -> Strings.noListsYetTitle(currentLanguage)
                                                        else -> Strings.emptyListTitle(currentLanguage)
                                                    },
                                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                                    color = WarmIvoryText
                                                )
                                                Spacer(modifier = Modifier.height(3.dp))
                                                Text(
                                                    text = if (hasNoLists) Strings.noListsYetHint(currentLanguage) else Strings.emptyListHint(currentLanguage),
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = WarmSandSubtext
                                                )
                                            }
                                        }
                                    }
                                } else {
                                    items(
                                        items = groupedAisles,
                                        key = { (cat, _) -> cat }
                                    ) { (cat, aisleItems) ->
                                        CategoryAisleCard(
                                            category = cat,
                                            items = aisleItems,
                                            lang = currentLanguage,
                                            priceWatches = priceWatches,
                                            onDealBadgeClick = {
                                                showPriceMonitorDialog = true
                                                viewModel.markPriceAlertsRead(context)
                                            },
                                            storeTags = storeTags,
                                            cheapestNearbyLines = cheapestNearbyLines,
                                            onCheapestNearbyClick = { item -> cheapestNearbySheetItem = item },
                                            onTogglePurchased = { item -> viewModel.toggleItemPurchased(item.id, item.isPurchased) },
                                            onIncrement = { item -> viewModel.adjustItemQuantity(item, 1) },
                                            onDecrement = { item -> viewModel.adjustItemQuantity(item, -1) },
                                            onEdit = { item -> editingItem = item },
                                            onCheckPrice = { item ->
                                                aiRecognizedProduct = null
                                                priceCheckTargetItem = item
                                                priceCheckItemName = item.name
                                            },
                                            onDelete = { item -> viewModel.deleteItem(item.id) },
                                            modifier = Modifier.animateItem()
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                // Portrait Layout: Seamless Editorial Scrollable Grocery Canvas (Pinterest Grocery UI)
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(top = 8.dp, bottom = 96.dp)
                ) {
                    // 1. （採購進度卡已移除）

                    // v54.41：價格追蹤橫幅放最頂（Wong 2026-12-10 要求），到期橫幅第二
                    item(key = "price_monitor_banner_item") {
                        PriceMonitorBanner(
                            watches = priceWatches,
                            isChecking = isCheckingPriceWatches,
                            lang = currentLanguage,
                            onOpenMonitor = {
                                showPriceMonitorDialog = true
                                viewModel.markPriceAlertsRead(context)
                            },
                            onRefreshNow = {
                                viewModel.checkAllPriceWatchesNow(context) { checked, newDeals, totalDeals ->
                                    val msg = if (currentLanguage == AppLanguage.EN) {
                                        "Checked $checked items: $totalDeals deal(s) ($newDeals new)"
                                    } else {
                                        "已檢查 $checked 項追蹤商品：共有 $totalDeals 項特價（新觸發 $newDeals 項）"
                                    }
                                    Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                                }
                            },
                            onSelectWatch = { watch ->
                                // v54.20：撳追蹤商品開價錢走勢（舊嘅特價詳情喺走勢頁「查看詳情」入面）
                                selectedWatchForTrend = watch
                                viewModel.markPriceAlertsRead(context)
                            },
                            modifier = Modifier.padding(horizontal = 16.dp),
                            trendSummaries = priceTrendSummaries
                        )
                    }

                    // v54.20：就快到期橫幅（價格追蹤卡下面；v54.41 由中間移上嚟最頂第二位）
                    if (expiredCount > 0 || expiringSoonCount > 0) {
                        item(key = "expiry_reminder_banner_item") {
                            ExpiryReminderBanner(
                                expiredCount = expiredCount,
                                expiringSoonCount = expiringSoonCount,
                                sampleNames = expiringSampleNames,
                                lang = currentLanguage,
                                modifier = Modifier.padding(horizontal = 16.dp),
                                onClick = { showExpiryListDialog = true }
                            )
                        }
                    }

                    // 2. Inline Voice & Quick-Add Bar（v54.41：價格追蹤／到期橫幅移咗上最頂，呢條 bar 排第三）
                    item(key = "quick_add_bar") {
                        // v54.21：語音新增 bar 縮短，旁邊加「今日特價」掣；其他 layout 不變
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                        InlineQuickAddBar(
                            lang = currentLanguage,
                            isVoiceListening = voiceController.isListening,
                            voicePartialText = voiceController.partialText,
                            voiceRmsLevel = voiceController.rmsLevel,
                            voiceLocaleTag = voiceLocaleTag,
                            onVoiceLocaleChange = { setVoiceLocaleTag(it) },
                            onMicClick = { voiceController.toggleListening() },
                            onBarcodeClick = { showBarcodeScannerDialog = true },
                            onQuickAdd = { itemName ->
                                if (allLists.isEmpty()) {
                                    Toast.makeText(context, Strings.createListFirstPrompt(currentLanguage), Toast.LENGTH_LONG).show()
                                    showAddListDialog = true
                                } else {
                                    val fallbackCat = if (selectedCategory != "全部") selectedCategory else CategoryCatalog.CATEGORY_OTHER
                                    val parsed = VoiceGroceryParser.parseSingleItem(itemName, fallbackCat)
                                    viewModel.addItem(
                                        name = parsed.name,
                                        category = parsed.category,
                                        quantity = parsed.quantity,
                                        unit = parsed.unit,
                                        price = null,
                                        notes = ""
                                    )
                                }
                            },
                            modifier = Modifier.weight(1f)
                        )
                        TodaySpecialsEntryButton(lang = currentLanguage) { showTodaySpecialsDialog = true }
                        }
                    }

                    // v54.22：存貨低水位橫幅（位置不變；冇低水位就唔出現）
                    if (lowStockItems.isNotEmpty()) {
                        item(key = "low_stock_banner_item") {
                            LowStockBanner(
                                lowItems = lowStockItems,
                                lang = currentLanguage,
                                modifier = Modifier.padding(horizontal = 16.dp),
                                onClick = { showLowStockDialog = true }
                            )
                        }
                    }

                    // 4. Status Segmented Pills + Solid Colorful Category Pills
                    item(key = "filters_section") {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(0.dp)
                        ) {
                            StatusSegmentedPillBar(
                                filterPurchased = filterPurchased,
                                allCount = allItemsForList.size,
                                toBuyCount = allItemsForList.count { !it.isPurchased },
                                purchasedCount = allItemsForList.count { it.isPurchased },
                                lang = currentLanguage,
                                onSelect = { viewModel.setFilterPurchased(it) },
                                modifier = Modifier.padding(horizontal = 16.dp)
                            )

                            if (searchQuery.isNotBlank()) {
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = AmberSolid.copy(alpha = 0.14f),
                                    border = BorderStroke(1.dp, AmberSolid),
                                    modifier = Modifier
                                        .padding(horizontal = 16.dp)
                                        .clickable { showSearchDialog = true }
                                        .testTag("active_search_chip_portrait")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(LucideIcons.Search, contentDescription = null, tint = AmberSolid, modifier = Modifier.size(14.dp))
                                        Text(
                                            text = if (currentLanguage == AppLanguage.EN) "Search: $searchQuery" else "搜尋：$searchQuery",
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                            color = WarmIvoryText,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Icon(
                                            imageVector = LucideIcons.X,
                                            contentDescription = Strings.clearSearch(currentLanguage),
                                            tint = WarmSandSubtext,
                                            modifier = Modifier
                                                .size(16.dp)
                                                .clickable { viewModel.setSearchQuery("") }
                                        )
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState())
                                    .padding(horizontal = 16.dp),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                availableCategories.forEach { cat ->
                                    val isSelected = selectedCategory == cat
                                    val catColors = categoryColorScheme(cat)
                                    FilterChip(
                                        selected = isSelected,
                                        onClick = { viewModel.setCategory(cat) },
                                        leadingIcon = if (cat != "全部") {
                                            {
                                                Icon(
                                                    imageVector = Strings.categoryIcon(cat, customCategoryIcons),
                                                    contentDescription = null,
                                                    tint = Color.White,
                                                    modifier = Modifier.size(15.dp)
                                                )
                                            }
                                        } else null,
                                        label = {
                                            Text(
                                                text = Strings.category(cat, currentLanguage),
                                                fontSize = 14.sp,
                                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold
                                            )
                                        },
                                        shape = RoundedCornerShape(50),
                                        colors = FilterChipDefaults.filterChipColors(
                                            containerColor = catColors.solidDeep,
                                            labelColor = Color.White,
                                            selectedContainerColor = catColors.accent,
                                            selectedLabelColor = Color.White
                                        ),
                                        border = FilterChipDefaults.filterChipBorder(
                                            enabled = true,
                                            selected = isSelected,
                                            borderColor = Color.Transparent,
                                            selectedBorderColor = Color.White.copy(alpha = 0.85f),
                                            borderWidth = 0.dp,
                                            selectedBorderWidth = 1.5.dp
                                        ),
                                        modifier = Modifier.testTag("category_filter_$cat")
                                    )
                                }
                                FilterChip(
                                    selected = false,
                                    onClick = { showCustomCategoryDialog = true },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = LucideIcons.Plus,
                                            contentDescription = null,
                                            tint = WarmIvoryText,
                                            modifier = Modifier.size(15.dp)
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = Strings.addCustomCategoryShort(currentLanguage),
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = WarmIvoryText
                                        )
                                    },
                                    shape = RoundedCornerShape(50),
                                    colors = FilterChipDefaults.filterChipColors(
                                        containerColor = DarkCardElevated,
                                        labelColor = WarmIvoryText
                                    ),
                                    border = FilterChipDefaults.filterChipBorder(
                                        enabled = true,
                                        selected = false,
                                        borderColor = DarkWarmBorder,
                                        borderWidth = 1.dp
                                    ),
                                    modifier = Modifier.testTag("add_custom_category_chip")
                                )
                            }
                            // 店舖篩選列（第三行，同上面兩行共用 4.dp 間距）
                            StoreFilterRow(
                                storeTags = storeTags,
                                selectedStoreFilter = selectedStoreFilter,
                                lang = currentLanguage,
                                onSelectStore = { viewModel.setStoreFilter(it) },
                                onManageStores = { showStoreManagerDialog = true }
                            )
                        }
                    }

                    // 4. Moved Lists Switcher Strip (Centered at the active list position above category cards)
                    item(key = "header_lists") {
                        Box(
                            modifier = Modifier.fillMaxWidth(),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(
                                modifier = Modifier
                                    .horizontalScroll(rememberScrollState())
                                    .padding(horizontal = 16.dp, vertical = 2.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                allLists.forEach { list ->
                                    val isSelected = list.id == selectedListId
                                    val isDefaultDailyList = list.name == "日常採買清單" || list.name == "日常採購清單" || list.name == "日常購物清單" || list.name == "日常記住買" || list.name == "日常清單"
                                    val chipColor = if (isDefaultDailyList && (list.colorHex == "#006C4C" || list.colorHex == "#B67C5E" || list.colorHex == "#1BCBF2" || list.colorHex.isBlank())) {
                                        PlumSolid
                                    } else {
                                        try {
                                            Color(android.graphics.Color.parseColor(list.colorHex))
                                        } catch (_: Exception) {
                                            PlumSolid
                                        }
                                    }
                                    val displayName = if (isDefaultDailyList) {
                                        Strings.defaultListName(currentLanguage)
                                    } else {
                                        list.name
                                    }
                                    val isCyanPill = !isSelected || chipColor == DarkButtonNeutral
                                    val pillContentColor = if (isCyanPill) OnDarkButtonNeutral else Color.White

                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = if (isSelected) chipColor else DarkButtonNeutral,
                                        modifier = Modifier
                                            .then(
                                                if (isSelected) Modifier
                                                    .shadow(
                                                        elevation = 5.dp,
                                                        shape = RoundedCornerShape(50),
                                                        ambientColor = WarmShadowColor.copy(alpha = 0.4f),
                                                        spotColor = WarmShadowColor.copy(alpha = 0.3f)
                                                    )
                                                    .border(
                                                        width = 2.dp,
                                                        color = Color.White,
                                                        shape = RoundedCornerShape(50)
                                                    ) else Modifier
                                            )
                                            .clickable { viewModel.selectList(list.id) }
                                            .testTag("list_tab_${list.id}")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(8.dp)
                                                    .clip(CircleShape)
                                                    .background(
                                                        if (isSelected) pillContentColor
                                                        else if (chipColor == DarkButtonNeutral) OnDarkButtonNeutral.copy(alpha = 0.7f)
                                                        else chipColor
                                                    )
                                            )
                                            Spacer(modifier = Modifier.width(7.dp))
                                            Text(
                                                text = displayName,
                                                style = MaterialTheme.typography.labelLarge.copy(
                                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold
                                                ),
                                                color = pillContentColor
                                            )
                                            if (list.isShared) {
                                                Spacer(modifier = Modifier.width(5.dp))
                                                Icon(
                                                    imageVector = LucideIcons.Users,
                                                    contentDescription = Strings.collaborateShort(currentLanguage),
                                                    tint = pillContentColor,
                                                    modifier = Modifier.size(14.dp)
                                                )
                                            }
                                        }
                                    }
                                }

                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = CoralCTA,
                                    modifier = Modifier
                                        .clickable { showAddListDialog = true }
                                        .testTag("chip_add_new_list")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(LucideIcons.Plus, contentDescription = "新增清單", modifier = Modifier.size(14.dp), tint = OnCoralCTA)
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = Strings.createNewList(currentLanguage),
                                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                            color = OnCoralCTA
                                        )
                                    }
                                }

                                if (currentList != null) {
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = PlumSolid,
                                        modifier = Modifier
                                            .clickable { showEditListDialog = true }
                                            .testTag("chip_edit_list")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(LucideIcons.Pencil, contentDescription = Strings.editListShort(currentLanguage), modifier = Modifier.size(14.dp), tint = Color.White)
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(
                                                text = Strings.editListShort(currentLanguage),
                                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                                color = Color.White
                                            )
                                        }
                                    }
                                }

                                if (currentList != null) {
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = CrimsonSolid,
                                        modifier = Modifier
                                            .clickable { showDeleteListConfirm = true }
                                            .testTag("chip_delete_list")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(LucideIcons.Trash2, contentDescription = Strings.deleteListShort(currentLanguage), modifier = Modifier.size(14.dp), tint = Color.White)
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(
                                                text = Strings.deleteListShort(currentLanguage),
                                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                                color = Color.White
                                            )
                                        }
                                    }
                                }

                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = OceanBlueSolid,
                                    modifier = Modifier
                                        .clickable { showCollaborationDialog = true }
                                        .testTag("chip_collaborate")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(LucideIcons.Users, contentDescription = Strings.collaborateShort(currentLanguage), modifier = Modifier.size(14.dp), tint = Color.White)
                                        Spacer(modifier = Modifier.width(5.dp))
                                        Text(
                                            text = Strings.collaborateShort(currentLanguage),
                                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                            color = Color.White
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (rawItemsUiState is UiState.Loading) {
                        item(key = "loading_state") {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 48.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator(color = CoralCTA)
                            }
                        }
                    } else if (groupedAisles.isEmpty()) {
                        item(key = "empty_state") {
                            val isFilteredEmpty = searchQuery.isNotBlank() || selectedCategory != "全部" || filterPurchased != null
                            val hasNoLists = allLists.isEmpty() && !isFilteredEmpty
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 32.dp, vertical = 36.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(72.dp)
                                        .clip(RoundedCornerShape(22.dp))
                                        .background(if (isFilteredEmpty) EmptyIconBg else BurntTerracotta),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = if (isFilteredEmpty) LucideIcons.Search else LucideIcons.ShoppingBag,
                                        contentDescription = null,
                                        tint = if (isFilteredEmpty) Color(0xFF6B7280) else Color.White,
                                        modifier = Modifier.size(32.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.height(14.dp))
                                Text(
                                    text = when {
                                        isFilteredEmpty -> Strings.noMatchTitle(currentLanguage)
                                        hasNoLists -> Strings.noListsYetTitle(currentLanguage)
                                        else -> Strings.emptyListTitle(currentLanguage)
                                    },
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = WarmIvoryText
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = if (hasNoLists) Strings.noListsYetHint(currentLanguage) else Strings.emptyListHint(currentLanguage),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = WarmSandSubtext
                                )
                            }
                        }
                    } else {
                        items(
                            items = groupedAisles,
                            key = { (cat, _) -> cat }
                        ) { (cat, aisleItems) ->
                            CategoryAisleCard(
                                category = cat,
                                items = aisleItems,
                                lang = currentLanguage,
                                priceWatches = priceWatches,
                                onDealBadgeClick = {
                                    showPriceMonitorDialog = true
                                    viewModel.markPriceAlertsRead(context)
                                },
                                storeTags = storeTags,
                                cheapestNearbyLines = cheapestNearbyLines,
                                onCheapestNearbyClick = { item -> cheapestNearbySheetItem = item },
                                onTogglePurchased = { item -> viewModel.toggleItemPurchased(item.id, item.isPurchased) },
                                onIncrement = { item -> viewModel.adjustItemQuantity(item, 1) },
                                onDecrement = { item -> viewModel.adjustItemQuantity(item, -1) },
                                onEdit = { item -> editingItem = item },
                                onCheckPrice = { item ->
                                    aiRecognizedProduct = null
                                    priceCheckTargetItem = item
                                    priceCheckItemName = item.name
                                },
                                onDelete = { item -> viewModel.deleteItem(item.id) },
                                modifier = Modifier
                                    .padding(horizontal = 16.dp)
                                    .animateItem()
                            )
                        }
                    }
                }
            }
        }
        }

    }

    // Dialog: Add Item
    if (showAddItemDialog) {
        AddEditItemDialog(
            initialItem = null,
            availableLists = allLists,
            selectedListId = currentList?.id ?: selectedListId,
            availableCategories = availableCategories.filter { it != "全部" },
            initialCategory = selectedCategory,
            customCategoryIcons = customCategoryIcons,
            onAddCustomCategory = { name, iconKey -> viewModel.addCustomCategory(name, iconKey) },
            storeTags = storeTags,
            onManageStores = { showStoreManagerDialog = true },
            lang = currentLanguage,
            onDismiss = { showAddItemDialog = false },
            onConfirm = { name, category, quantity, unit, price, notes, storeName, isPurchased, createdDate, expiryDate, selectedListIds ->
                showAddItemDialog = false
                viewModel.addItemToLists(
                    targetListIds = selectedListIds,
                    name = name,
                    category = category,
                    quantity = quantity,
                    unit = unit,
                    price = price,
                    notes = notes,
                    storeName = storeName,
                    isPurchased = isPurchased,
                    createdAt = Timestamp(createdDate),
                    expiryDate = expiryDate?.let { Timestamp(it) }
                )
                if (selectedListIds.size > 1) {
                    val msg = if (currentLanguage == AppLanguage.EN) {
                        "Added \"$name\" to ${selectedListIds.size} lists"
                    } else {
                        "已將「$name」同時加入 ${selectedListIds.size} 個清單"
                    }
                    Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                }
            }
        )
    }

    // Dialog: Edit Item
    editingItem?.let { item ->
        AddEditItemDialog(
            initialItem = item,
            availableLists = allLists,
            selectedListId = item.listId,
            availableCategories = availableCategories.filter { it != "全部" },
            initialCategory = item.category,
            customCategoryIcons = customCategoryIcons,
            onAddCustomCategory = { name, iconKey -> viewModel.addCustomCategory(name, iconKey) },
            storeTags = storeTags,
            onManageStores = { showStoreManagerDialog = true },
            lang = currentLanguage,
            onDismiss = { editingItem = null },
            onConfirm = { name, category, quantity, unit, price, notes, storeName, isPurchased, _, expiryDate, selectedListIds ->
                editingItem = null
                viewModel.saveEditedItemToLists(
                    originalItem = item,
                    updatedItem = item.copy(
                        name = name,
                        category = category,
                        quantity = quantity,
                        unit = unit,
                        price = price,
                        notes = notes,
                        storeName = storeName,
                        isPurchased = isPurchased,
                        expiryDate = expiryDate?.let { Timestamp(it) }
                    ),
                    targetListIds = selectedListIds
                )
            }
        )
    }

    // Dialog: Add List
    if (showAddListDialog) {
        AddEditListDialog(
            initialList = null,
            lang = currentLanguage,
            onDismiss = { showAddListDialog = false },
            onConfirm = { name, colorHex, iconName, budget ->
                showAddListDialog = false
                viewModel.createList(name, colorHex, iconName, budget)
            }
        )
    }

    // Dialog: Edit List
    if (showEditListDialog && currentList != null) {
        AddEditListDialog(
            initialList = currentList,
            lang = currentLanguage,
            onDismiss = { showEditListDialog = false },
            onDelete = {
                showEditListDialog = false
                showDeleteListConfirm = true
            },
            onConfirm = { name, colorHex, iconName, budget ->
                showEditListDialog = false
                viewModel.updateList(
                    currentList.copy(
                        name = name,
                        colorHex = colorHex,
                        iconName = iconName,
                        budget = budget
                    )
                )
            }
        )
    }

    // Dialog: Share List
    if (showShareDialog && currentList != null) {
        ShareListDialog(
            list = currentList,
            items = allItemsForList,
            onOpenCollaboration = { showCollaborationDialog = true },
            onDismiss = { showShareDialog = false }
        )
    }

    // Dialog: Real-Time Collaboration
    if (showCollaborationDialog) {
        CollaborationDialog(
            isGuestMode = viewModel.isGuestMode,
            currentUserId = viewModel.currentUserId,
            currentList = currentList,
            members = sharedListMembers,
            isBusy = isCollabBusy,
            lang = currentLanguage,
            onGoogleSignInClick = {
                performGoogleSignIn {
                    currentGoogleUser = Firebase.auth.currentUser
                }
            },
            onConvertCurrentList = { onResult ->
                val target = currentList
                if (target != null) {
                    viewModel.convertCurrentListToShared(target, allItemsForList, onResult)
                }
            },
            onCreateSharedList = { name, onResult ->
                viewModel.createSharedList(
                    name = name,
                    colorHex = "#1F8FEB",
                    iconName = "cart",
                    budget = null,
                    onFinished = onResult
                )
            },
            onJoinByCode = { code, onResult ->
                viewModel.joinSharedListByCode(code, onResult)
            },
            onRegenerateCode = { onResult ->
                val target = currentList
                if (target != null) {
                    viewModel.regenerateInviteCode(target, onResult)
                }
            },
            onRemoveMember = { member, onResult ->
                val target = currentList
                if (target != null) {
                    viewModel.removeCollaborator(target, member, onResult)
                }
            },
            onLeaveSharedList = { onResult ->
                val target = currentList
                if (target != null) {
                    viewModel.leaveSharedList(target, onResult)
                }
            },
            onConvertToPrivate = { dissolve, onResult ->
                val target = currentList
                if (target != null) {
                    viewModel.convertSharedListToPrivate(target, allItemsForList, dissolve, onResult)
                }
            },
            onDismiss = { showCollaborationDialog = false }
        )
    }

    // Dialog: Confirm Clear Purchased
    if (showClearPurchasedConfirm) {
        AlertDialog(
            onDismissRequest = { showClearPurchasedConfirm = false },
            containerColor = DarkCardSurface,
            shape = RoundedCornerShape(24.dp),
            title = { Text("清除已購買品項？", fontWeight = FontWeight.Bold, color = WarmIvoryText) },
            text = { Text("確定要從此清單中移除所有已勾選為「已購買」的商品嗎？此動作無法復原。", color = WarmSandSubtext) },
            // v54.24：關閉放最右（AlertDialog 右邊係 confirmButton slot，故關閉掣放 confirm slot、確認動作放 dismiss slot）
            confirmButton = {
                Button(
                    onClick = { showClearPurchasedConfirm = false },
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = CloseCancelButtonBg,
                        contentColor = OnCloseCancelButton
                    ),
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text(Strings.close(currentLanguage), fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                Button(
                    onClick = {
                        showClearPurchasedConfirm = false
                        viewModel.clearPurchasedItems(allItemsForList)
                    },
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(containerColor = CrimsonSolid, contentColor = Color.White),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("confirm_clear_purchased_btn")
                ) {
                    Text("確定清除", fontWeight = FontWeight.Bold)
                }
            }
        )
    }

    // Dialog: 協力清單被建立者解除，俾成員選擇儲存副本
    dissolvedNotices.firstOrNull()?.let { notice ->
        AlertDialog(
            onDismissRequest = { viewModel.dismissDissolvedNotice(notice) },
            containerColor = DarkCardSurface,
            shape = RoundedCornerShape(24.dp),
            title = { Text("協力清單已解除", fontWeight = FontWeight.Bold, color = WarmIvoryText) },
            text = {
                Text(
                    if (notice.items.isNotEmpty()) {
                        "「${notice.listName}」已被建立者改為單人操作，你已無法再存取該清單。要唔要將入面 ${notice.items.size} 件商品儲存為你嘅私人清單？"
                    } else {
                        "「${notice.listName}」已被建立者改為單人操作，你已無法再存取該清單。"
                    },
                    color = WarmSandSubtext
                )
            },
            confirmButton = {
                if (notice.items.isNotEmpty() || notice.cloudBacked) {
                    Button(
                        onClick = { viewModel.saveDissolvedListAsPrivate(notice) },
                        shape = RoundedCornerShape(50),
                        colors = ButtonDefaults.buttonColors(containerColor = CoralCTA, contentColor = Color.White),
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text("儲存為私人清單", fontWeight = FontWeight.Bold)
                    }
                }
            },
            dismissButton = {
                Button(
                    onClick = { viewModel.dismissDissolvedNotice(notice) },
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = CloseCancelButtonBg,
                        contentColor = OnCloseCancelButton
                    ),
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text(if (notice.items.isNotEmpty() || notice.cloudBacked) "唔使" else "知道", fontWeight = FontWeight.SemiBold)
                }
            }
        )
    }

    // Dialog: 有成員退出咗自己建立嘅協作清單
    pendingLeftNotices.firstOrNull()?.let { item ->
        AlertDialog(
            onDismissRequest = { viewModel.acknowledgeLeftNotice(item) },
            containerColor = DarkCardSurface,
            shape = RoundedCornerShape(24.dp),
            title = { Text("成員已退出", fontWeight = FontWeight.Bold, color = WarmIvoryText) },
            text = {
                Text(
                    "「${item.memberName}」已退出協力清單「${item.listName}」。清單同商品會繼續保留。",
                    color = WarmSandSubtext
                )
            },
            confirmButton = {
                Button(
                    onClick = { viewModel.acknowledgeLeftNotice(item) },
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(containerColor = CoralCTA, contentColor = Color.White),
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("知道", fontWeight = FontWeight.Bold)
                }
            }
        )
    }

    // Dialog: Multi-Select Delete Lists
    if (showDeleteListConfirm && allLists.isNotEmpty()) {
        DeleteListsDialog(
            lists = allLists,
            currentListId = currentList?.id ?: selectedListId,
            lang = currentLanguage,
            onDismiss = { showDeleteListConfirm = false },
            onConfirmDelete = { idsToDelete ->
                showDeleteListConfirm = false
                viewModel.deleteLists(idsToDelete)
                val msg = if (currentLanguage == AppLanguage.EN) {
                    "Deleted ${idsToDelete.size} list(s)"
                } else {
                    "已刪除 ${idsToDelete.size} 個記住買清單"
                }
                Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
            }
        )
    }

    // Dialog: Local & Cloud Backup & Restore
    if (showBackupDialog) {
        BackupAndRestoreDialog(
            userEmail = currentGoogleUser?.email ?: Firebase.auth.currentUser?.email,
            isWeeklyBackupEnabled = isWeeklyBackupEnabled,
            lastBackupInfo = lastBackupInfo,
            lastLocalBackupInfo = lastLocalBackupInfo,
            isBackingUp = isBackingUp,
            onToggleWeeklyBackup = { enable ->
                viewModel.toggleWeeklyBackup(context, enable)
            },
            onQuickLocalBackupClick = {
                viewModel.performQuickLocalBackup(context) { _, msg ->
                    Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
                }
            },
            onQuickLocalRestoreClick = {
                viewModel.performQuickLocalRestore(context) { _, msg ->
                    Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
                }
            },
            onExportFileClick = {
                val filename = "shopping_list_backup_${SimpleDateFormat("yyyyMMdd_HHmm", Locale.getDefault()).format(Date())}.json"
                exportFileLauncher.launch(filename)
            },
            onImportFileClick = {
                importFileLauncher.launch(arrayOf("application/json", "text/*", "*/*"))
            },
            onShareBackupClick = {
                viewModel.getBackupJsonForSharing { json ->
                    if (json != null) {
                        val sendIntent = Intent().apply {
                            action = Intent.ACTION_SEND
                            putExtra(Intent.EXTRA_TEXT, json)
                            type = "text/plain"
                        }
                        val shareIntent = Intent.createChooser(sendIntent, "分享記住買備份資料")
                        context.startActivity(shareIntent)
                    } else {
                        Toast.makeText(context, "產生分享資料失敗", Toast.LENGTH_SHORT).show()
                    }
                }
            },
            onDriveManualBackupClick = {
                executeDriveAction { token ->
                    viewModel.performManualBackup(context, token) { _, msg ->
                        Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
                    }
                }
            },
            onDriveRestoreClick = {
                executeDriveAction { token ->
                    viewModel.performRestoreFromDrive(context, token) { _, msg ->
                        Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
                    }
                }
            },
            onGoogleSignInClick = {
                performGoogleSignIn {
                    currentGoogleUser = Firebase.auth.currentUser
                }
            },
            onDismiss = { showBackupDialog = false }
        )
    }

    // Dialog: Hong Kong Supermarket Price Comparison
    priceCheckItemName?.let { query ->
        SupermarketPriceDialog(
            initialQuery = query,
            lang = currentLanguage,
            recognizedProduct = aiRecognizedProduct,
            watchedCount = priceWatches.size,
            isProductWatched = { product ->
                priceWatches.any { w ->
                    (product.itemCode.isNotBlank() && w.itemCode.equals(product.itemCode, ignoreCase = true)) ||
                        w.productName.equals(product.productName, ignoreCase = true)
                }
            },
            onToggleWatch = { product, usedKeyword ->
                if (priceMonitorNotificationsEnabled) {
                    requestNotificationPermissionIfNeeded()
                }
                viewModel.toggleWatchFromComparison(
                    context = context,
                    result = product,
                    searchKeyword = usedKeyword.ifBlank { query }
                ) { added, watch ->
                    val msg = if (added) {
                        if (currentLanguage == AppLanguage.EN) {
                            "Tracking deals for \"${watch.productName}\""
                        } else {
                            "已加入特價追蹤「${watch.productName}」"
                        }
                    } else {
                        if (currentLanguage == AppLanguage.EN) {
                            "Stopped tracking \"${watch.productName}\""
                        } else {
                            "已取消追蹤「${watch.productName}」"
                        }
                    }
                    Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                }
            },
            onOpenPriceMonitor = {
                priceCheckItemName = null
                priceCheckTargetItem = null
                aiRecognizedProduct = null
                showPriceMonitorDialog = true
                viewModel.markPriceAlertsRead(context)
            },
            onTriggerImageScan = {
                priceCheckItemName = null
                priceCheckTargetItem = null
                aiRecognizedProduct = null
                openImageSearchChooser()
            },
            onTriggerBarcodeScan = {
                priceCheckItemName = null
                priceCheckTargetItem = null
                aiRecognizedProduct = null
                showBarcodeScannerDialog = true
            },
            // v54.39：語音輸入由主頁移入格價頁，用返主頁同一個 controller + 語言
            voiceController = voiceController,
            voiceLocaleTag = voiceLocaleTag,
            onShowVoiceLanguagePicker = { showVoiceLanguageDialog = true },
            // v54.41：格價頁語音 = 搜尋，唔係加入清單
            voiceSearchQuery = priceVoiceQuery,
            onVoiceSearchConsumed = { priceVoiceQuery = null },
            adoptButtonLabel = if (priceCheckTargetItem != null) {
                "套用此價"
            } else {
                Strings.applyAndAddToList(currentLanguage)
            },
            // v54.40：套用邊間超市嘅價，就將嗰間店舖名寫入商品 storeName（新加或更新都一樣；已有其他店舖牌就由新套用嘅一間取代，價錢嚟自嗰間店）
            onApplyPrice = { price, adoptedName, storeName ->
                val target = priceCheckTargetItem
                if (target != null) {
                    viewModel.updateItem(target.copy(price = price, storeName = storeName))
                    Toast.makeText(context, "已更新「${target.name}」單價為 HK$ $price", Toast.LENGTH_SHORT).show()
                } else {
                    if (allLists.isEmpty()) {
                        Toast.makeText(context, Strings.createListFirstPrompt(currentLanguage), Toast.LENGTH_LONG).show()
                        showAddListDialog = true
                    } else {
                        val itemName = adoptedName
                            .ifBlank { aiRecognizedProduct?.productName ?: query }
                            .trim()
                            .ifBlank { "商品" }
                        val resolvedCategory = if (selectedCategory != "全部") {
                            selectedCategory
                        } else {
                            CategoryCatalog.sanitizeCategory(
                                aiRecognizedProduct?.suggestedCategory ?: CategoryCatalog.CATEGORY_OTHER
                            )
                        }
                        val resolvedUnit = aiRecognizedProduct?.suggestedUnit ?: "個"
                        viewModel.addItem(
                            name = itemName,
                            category = resolvedCategory,
                            quantity = 1,
                            unit = resolvedUnit,
                            price = price,
                            notes = "",
                            storeName = storeName
                        )
                        val msg = if (currentLanguage == AppLanguage.EN) {
                            "Added \"$itemName\" (HK$$price) to list"
                        } else {
                            "已將「$itemName」（HK$$price）加入清單"
                        }
                        Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                    }
                }
            },
            onDismiss = {
                priceCheckItemName = null
                priceCheckTargetItem = null
                aiRecognizedProduct = null
            }
        )
    }

    // Dialog: v54.16 「附近邊間最平」 bottom sheet
    cheapestNearbySheetItem?.let { sheetItem ->
        CheapestNearbyBottomSheet(
            item = sheetItem,
            lang = currentLanguage,
            options = viewModel.cheapestNearbyOptionsFor(sheetItem.name),
            hasLocation = cheapestNearbyLocation != null,
            onRequestLocation = {
                cheapestNearbyLocationLauncher.launch(
                    arrayOf(
                        Manifest.permission.ACCESS_FINE_LOCATION,
                        Manifest.permission.ACCESS_COARSE_LOCATION
                    )
                )
            },
            onDismissRequest = { cheapestNearbySheetItem = null }
        )
    }

    // Dialog: Receipt Scan Result (v54.19 收據掃描入單）
    receiptScanResult?.let { scanned ->
        ReceiptScanResultDialog(
            receipt = scanned,
            lang = currentLanguage,
            onSaveToPhone = { edited ->
                val saved = viewModel.saveReceiptRecord(context, edited)
                if (saved) {
                    viewModel.refreshReceiptHistory(context)
                }
                viewModel.saveReceiptImageToDownloads(context, edited) { fileName ->
                    if (fileName != null) {
                        Toast.makeText(
                            context,
                            Strings.receiptSavedToDownloadsMsg(fileName, currentLanguage),
                            Toast.LENGTH_SHORT
                        ).show()
                    } else if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
                        val bytes = viewModel.receiptImageBytes(context, edited)
                        if (bytes != null) {
                            pendingReceiptImageBytes = bytes
                            receiptImageSaveLauncher.launch(viewModel.receiptImageFileName(edited))
                        } else {
                            Toast.makeText(context, Strings.receiptSavedToPhoneMsg(currentLanguage), Toast.LENGTH_SHORT).show()
                        }
                    } else {
                        Toast.makeText(context, Strings.receiptSavedToPhoneMsg(currentLanguage), Toast.LENGTH_SHORT).show()
                    }
                }
            },
            onBackupToDrive = { edited ->
                if (viewModel.saveReceiptRecord(context, edited)) {
                    viewModel.refreshReceiptHistory(context)
                }
                executeDriveAction { token ->
                    viewModel.uploadReceiptToDrive(context, token, edited) { ok, _ ->
                        Toast.makeText(
                            context,
                            if (ok) Strings.receiptDriveUploadedMsg(currentLanguage)
                            else Strings.receiptDriveFailedMsg(currentLanguage),
                            Toast.LENGTH_LONG
                        ).show()
                    }
                }
            },
            onExportPdf = { edited ->
                coroutineScope.launch(Dispatchers.IO) {
                    val store = ReceiptStore(context)
                    val imageFile = edited.imageFileName?.let { store.imageFile(it) }
                        ?.takeIf { it.exists() }
                    val bytes = ReceiptPdfExporter.buildPdf(edited, imageFile)
                    withContext(Dispatchers.Main) {
                        pendingReceiptPdfBytes = bytes
                        receiptPdfLauncher.launch(ReceiptPdfExporter.pdfFileName(edited))
                    }
                }
            },
            onShare = { edited ->
                coroutineScope.launch(Dispatchers.IO) {
                    try {
                        val shareDir = File(context.cacheDir, "receipt_share").apply { mkdirs() }
                        val shareFile = File(shareDir, ReceiptPdfExporter.pdfFileName(edited))
                        val store = ReceiptStore(context)
                        val imageFile = edited.imageFileName?.let { store.imageFile(it) }
                            ?.takeIf { it.exists() }
                        shareFile.writeBytes(ReceiptPdfExporter.buildPdf(edited, imageFile))
                        withContext(Dispatchers.Main) {
                            val uri = FileProvider.getUriForFile(
                                context,
                                "${context.packageName}.fileprovider",
                                shareFile
                            )
                            val intent = Intent(Intent.ACTION_SEND).apply {
                                type = "application/pdf"
                                putExtra(Intent.EXTRA_STREAM, uri)
                                putExtra(
                                    Intent.EXTRA_SUBJECT,
                                    Strings.receiptScanResultTitle(edited.storeName, currentLanguage)
                                )
                                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                            }
                            try {
                                context.startActivity(
                                    Intent.createChooser(intent, Strings.receiptShare(currentLanguage))
                                )
                            } catch (_: ActivityNotFoundException) {
                                Toast.makeText(context, Strings.receiptShareUnavailableMsg(currentLanguage), Toast.LENGTH_SHORT).show()
                            }
                        }
                    } catch (e: Exception) {
                        withContext(Dispatchers.Main) {
                            Toast.makeText(context, e.localizedMessage ?: Strings.receiptShareUnavailableMsg(currentLanguage), Toast.LENGTH_LONG).show()
                        }
                    }
                }
            },
            onAddToList = { edited ->
                if (edited.lines.isEmpty()) {
                    Toast.makeText(context, Strings.receiptNoCheckedItemsMsg(currentLanguage), Toast.LENGTH_SHORT).show()
                } else {
                    if (viewModel.saveReceiptRecord(context, edited)) {
                        viewModel.refreshReceiptHistory(context)
                    }
                    viewModel.addReceiptItemsToCurrentList(edited.lines, edited.storeName) { added, updated ->
                        Toast.makeText(
                            context,
                            Strings.receiptAddedToListMsg(added, updated, currentLanguage),
                            Toast.LENGTH_LONG
                        ).show()
                        if (added > 0 || updated > 0) {
                            receiptScanResult = null
                        }
                    }
                }
            },
            onDismissRequest = {
                val dismissed = receiptScanResult
                receiptScanResult = null
                if (dismissed != null) {
                    viewModel.discardUnsavedReceipt(context, dismissed)
                }
            }
        )
    }

    // Dialog: Receipt History (v54.19 收據記錄）
    if (showReceiptHistoryDialog) {
        ReceiptHistoryDialog(
            receipts = receiptHistory,
            lang = currentLanguage,
            onOpenReceipt = { receipt ->
                showReceiptHistoryDialog = false
                receiptScanResult = receipt
            },
            onDeleteReceipt = { receipt ->
                viewModel.deleteReceiptRecord(context, receipt)
            },
            onDismissRequest = { showReceiptHistoryDialog = false }
        )
    }

    // Dialog: PARKnSHOP & Wellcome Price Monitor
    if (showPriceMonitorDialog) {
        PriceMonitorDialog(
            watches = priceWatches,
            currentListItems = allItemsForList,
            availableLists = allLists,
            selectedListId = currentList?.id ?: selectedListId,
            isChecking = isCheckingPriceWatches,
            notificationsEnabled = priceMonitorNotificationsEnabled,
            lastCheckMillis = lastPriceCheckMillis,
            lang = currentLanguage,
            onToggleNotifications = { enabled ->
                if (enabled) {
                    requestNotificationPermissionIfNeeded()
                }
                viewModel.setPriceMonitorNotifications(context, enabled)
            },
            onCheckAllNow = {
                viewModel.checkAllPriceWatchesNow(context) { checked, newDeals, totalDeals ->
                    val msg = if (currentLanguage == AppLanguage.EN) {
                        "Checked $checked items: $totalDeals deal(s) ($newDeals new)"
                    } else {
                        "已檢查 $checked 項追蹤商品：共有 $totalDeals 項特價（新觸發 $newDeals 項）"
                    }
                    Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                }
            },
            onAddWatch = { keyword, targetPrice ->
                if (priceMonitorNotificationsEnabled) {
                    requestNotificationPermissionIfNeeded()
                }
                viewModel.addManualPriceWatch(context, keyword, targetPrice) { _, msg ->
                    Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                }
            },
            onUpdateWatch = { watchId, newKeyword, customName, newTargetPrice ->
                if (priceMonitorNotificationsEnabled) {
                    requestNotificationPermissionIfNeeded()
                }
                viewModel.updatePriceWatch(
                    context = context,
                    watchId = watchId,
                    newSearchKeyword = newKeyword,
                    customProductName = customName,
                    newTargetPrice = newTargetPrice
                ) { _, msg ->
                    Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                }
            },
            onRemoveWatch = { watchId ->
                viewModel.removePriceWatch(context, watchId)
            },
            onCompareWatch = { watch ->
                showPriceMonitorDialog = false
                aiRecognizedProduct = null
                priceCheckTargetItem = null
                priceCheckItemName = watch.searchKeyword.ifBlank { watch.productName }
            },
            onAddToShoppingList = { watch, targetListIds ->
                if (allLists.isEmpty() || targetListIds.isEmpty()) {
                    Toast.makeText(context, Strings.createListFirstPrompt(currentLanguage), Toast.LENGTH_LONG).show()
                    showAddListDialog = true
                } else {
                    val bestPrice = watch.lastLowestPrice ?: watch.lastWellcomePrice ?: watch.lastParknshopPrice
                    val noteText = watch.alertSummary?.take(120) ?: ""
                    viewModel.addItemToLists(
                        targetListIds = targetListIds,
                        name = watch.productName,
                        category = if (selectedCategory != "全部") selectedCategory else CategoryCatalog.CATEGORY_OTHER,
                        quantity = 1,
                        unit = "個",
                        price = bestPrice,
                        notes = noteText
                    )
                    val msg = if (targetListIds.size == 1) {
                        val chosenListName = allLists.find { it.id == targetListIds.first() }?.let { list ->
                            val isDefaultDaily = list.name == "日常採買清單" || list.name == "日常採購清單" ||
                                list.name == "日常購物清單" || list.name == "日常記住買" || list.name == "日常清單"
                            if (isDefaultDaily) Strings.defaultListName(currentLanguage) else list.name
                        } ?: ""
                        if (currentLanguage == AppLanguage.EN) {
                            "Added \"${watch.productName}\" to \"$chosenListName\""
                        } else {
                            "已將「${watch.productName}」加入「$chosenListName」"
                        }
                    } else {
                        if (currentLanguage == AppLanguage.EN) {
                            "Added \"${watch.productName}\" to ${targetListIds.size} lists"
                        } else {
                            "已將「${watch.productName}」加入 ${targetListIds.size} 個清單"
                        }
                    }
                    Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                }
            },
            onDismiss = {
                showPriceMonitorDialog = false
                viewModel.markPriceAlertsRead(context)
            }
        )
    }

    // v54.20 Dialog: 價錢走勢（由價格追蹤卡撳入；「查看詳情」開返舊嘅特價詳情）
    selectedWatchForTrend?.let { trendWatch ->
        val liveWatch = priceWatches.firstOrNull { it.id == trendWatch.id } ?: trendWatch
        PriceTrendDialog(
            watch = liveWatch,
            points = priceHistories[liveWatch.id].orEmpty(),
            isAlreadyTracked = priceWatches.any { it.id == liveWatch.id },
            lang = currentLanguage,
            backfillState = opwBackfillState,
            onTrendOpened = { viewModel.onPriceTrendOpened(context, liveWatch) },
            onAcceptBackfill = { viewModel.acceptOpwBackfill(context) },
            onDeclineBackfill = { viewModel.declineOpwBackfill(context) },
            onAddWatch = {
                viewModel.addManualPriceWatch(
                    context,
                    liveWatch.searchKeyword.ifBlank { liveWatch.productName }
                ) { _, msg -> Toast.makeText(context, msg, Toast.LENGTH_SHORT).show() }
                selectedWatchForTrend = null
            },
            onViewDetails = {
                selectedWatchForDetail = liveWatch
                selectedWatchForTrend = null
            },
            onDismiss = { selectedWatchForTrend = null }
        )
    }

    // v54.20 Dialog: 到期清單（由「就快到期」橫幅撳入；撳一行開返嗰件商品嘅編輯框）
    if (showExpiryListDialog) {
        ExpiryListDialog(
            entries = expiryListEntries,
            lang = currentLanguage,
            onEditShoppingItem = { item ->
                showExpiryListDialog = false
                editingItem = item
            },
            onEditStorageItem = { item ->
                showExpiryListDialog = false
                pendingStorageEditItemId = item.id
                showStorageInventoryDialog = true
            },
            onDismiss = { showExpiryListDialog = false }
        )
    }

    // v54.22 Dialog: 存貨低水位清單（改提醒水平、自動加入開關、加入清單）
    if (showLowStockDialog) {
        LowStockDialog(
            storageItems = (storageUiState as? UiState.Success)?.data.orEmpty(),
            settings = lowStockSettings,
            lang = currentLanguage,
            onThresholdChange = { itemId, threshold ->
                viewModel.setLowStockThreshold(context, itemId, threshold)
            },
            onAutoAddChange = { enabled ->
                viewModel.setLowStockAutoAdd(context, enabled)
            },
            onAddToList = { item ->
                if (allLists.isEmpty()) {
                    Toast.makeText(context, Strings.createListFirstPrompt(currentLanguage), Toast.LENGTH_LONG).show()
                    showLowStockDialog = false
                    showAddListDialog = true
                    false
                } else {
                    viewModel.addItem(
                        name = item.name,
                        category = item.category,
                        quantity = 1,
                        unit = item.unit,
                        price = null,
                        notes = "存貨低水位（剩 ${item.quantity} ${item.unit}）"
                    )
                    Toast.makeText(
                        context,
                        Strings.lowStockAdded(currentLanguage, item.name),
                        Toast.LENGTH_SHORT
                    ).show()
                    true
                }
            },
            onDismiss = { showLowStockDialog = false }
        )
    }

    // v54.26 Dialog: 外觀設定（暗黑模式 + 自訂主色）
    if (showAppearanceDialog) {
        AppearanceDialog(
            lang = currentLanguage,
            onDismiss = { showAppearanceDialog = false }
        )
    }

    // v54.31 Dialog: 關鍵字特價訂閱
    if (showKeywordSubsDialog) {
        KeywordSubscriptionsDialog(
            lang = currentLanguage,
            onKeywordsChanged = {
                subscribedKeywords = LocalShoppingStorage(context.applicationContext)
                    .loadSubscribedKeywords()
                viewModel.syncPriceMonitorSchedule(context)
            },
            onDismiss = { showKeywordSubsDialog = false }
        )
    }

    // v54.32 Dialog: 會員卡錢包
    if (showWalletDialog) {
        LoyaltyWalletDialog(
            lang = currentLanguage,
            onDismiss = { showWalletDialog = false },
            initialTab = walletInitialTab
        )
    }

    // v54.21 Dialog: 今日特價（百佳／惠康當日所有優惠品，撳 + 加入清單）
    if (showTodaySpecialsDialog) {
        TodaySpecialsDialog(
            lang = currentLanguage,
            watches = priceWatches,
            subscribedKeywords = subscribedKeywords,
            onAddToList = { special ->
                if (allLists.isEmpty()) {
                    Toast.makeText(context, Strings.createListFirstPrompt(currentLanguage), Toast.LENGTH_LONG).show()
                    showTodaySpecialsDialog = false
                    showAddListDialog = true
                    false
                } else {
                    val appCategory = when {
                        special.categoryTop.contains("飲品") || special.categoryTop.contains("酒類") ->
                            CategoryCatalog.CATEGORY_DRINKS
                        special.categoryTop.contains("糖果") -> CategoryCatalog.CATEGORY_SNACKS
                        special.categoryTop.contains("家居") || special.categoryTop.contains("個人護理") ||
                            special.categoryTop.contains("奶粉") -> CategoryCatalog.CATEGORY_HOUSEHOLD
                        special.categoryTop.contains("米") || special.categoryTop.contains("粉麵") ->
                            CategoryCatalog.CATEGORY_PANTRY
                        else -> CategoryCatalog.CATEGORY_OTHER
                    }
                    viewModel.addItem(
                        name = special.displayName,
                        category = appCategory,
                        quantity = 1,
                        unit = "件",
                        price = special.price,
                        notes = "${special.chainNameZh}特價：${special.offerText}",
                        storeName = special.chainNameZh
                    )
                    Toast.makeText(
                        context,
                        Strings.todaySpecialsAdded(currentLanguage, special.displayName),
                        Toast.LENGTH_SHORT
                    ).show()
                    true
                }
            },
            onDismiss = { showTodaySpecialsDialog = false }
        )
    }

    // Dialog: Single Tracked Product Deal Details (opened from Home Price Tracker Carousel)
    selectedWatchForDetail?.let { initialWatch ->
        val liveWatch = priceWatches.firstOrNull { it.id == initialWatch.id } ?: initialWatch
        WatchDealDetailDialog(
            watch = liveWatch,
            availableLists = allLists,
            selectedListId = currentList?.id ?: selectedListId,
            isChecking = isCheckingPriceWatches,
            lang = currentLanguage,
            onRefreshWatch = {
                viewModel.refreshSinglePriceWatch(context, liveWatch.id) { _, msg ->
                    Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                }
            },
            onCompareWatch = {
                selectedWatchForDetail = null
                aiRecognizedProduct = null
                priceCheckTargetItem = null
                priceCheckItemName = liveWatch.searchKeyword.ifBlank { liveWatch.productName }
            },
            onAddToShoppingList = { targetListIds ->
                if (allLists.isEmpty() || targetListIds.isEmpty()) {
                    Toast.makeText(context, Strings.createListFirstPrompt(currentLanguage), Toast.LENGTH_LONG).show()
                    showAddListDialog = true
                } else {
                    val bestPrice = liveWatch.lastLowestPrice
                        ?: liveWatch.lastWellcomePrice
                        ?: liveWatch.lastParknshopPrice
                    val noteText = liveWatch.alertSummary?.take(120) ?: ""
                    viewModel.addItemToLists(
                        targetListIds = targetListIds,
                        name = liveWatch.productName,
                        category = if (selectedCategory != "全部") selectedCategory else CategoryCatalog.CATEGORY_OTHER,
                        quantity = 1,
                        unit = "個",
                        price = bestPrice,
                        notes = noteText
                    )
                    val msg = if (targetListIds.size == 1) {
                        val chosenListName = allLists.find { it.id == targetListIds.first() }?.let { list ->
                            val isDefaultDaily = list.name == "日常採買清單" || list.name == "日常採購清單" ||
                                list.name == "日常購物清單" || list.name == "日常記住買" || list.name == "日常清單"
                            if (isDefaultDaily) Strings.defaultListName(currentLanguage) else list.name
                        } ?: ""
                        if (currentLanguage == AppLanguage.EN) {
                            "Added \"${liveWatch.productName}\" to \"$chosenListName\""
                        } else {
                            "已將「${liveWatch.productName}」加入「$chosenListName」"
                        }
                    } else {
                        if (currentLanguage == AppLanguage.EN) {
                            "Added \"${liveWatch.productName}\" to ${targetListIds.size} lists"
                        } else {
                            "已將「${liveWatch.productName}」加入 ${targetListIds.size} 個清單"
                        }
                    }
                    Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                }
            },
            onOpenFullMonitor = {
                selectedWatchForDetail = null
                showPriceMonitorDialog = true
            },
            onDismiss = {
                selectedWatchForDetail = null
                viewModel.markPriceAlertsRead(context)
            }
        )
    }

    // Dialog: Hong Kong PARKnSHOP & Wellcome Store Map
    if (showStoreMapDialog) {
        SupermarketMapDialog(
            lang = currentLanguage,
            onDismiss = { showStoreMapDialog = false }
        )
    }

    // Dialog: Browse by Store（按店舖睇商品）
    if (showStoreBrowseDialog) {
        StoreBrowseDialog(
            storeTags = storeTags,
            allItems = storeBrowseItems,
            allLists = allLists,
            lang = currentLanguage,
            onManageStores = { showStoreManagerDialog = true },
            onDismiss = { showStoreBrowseDialog = false }
        )
    }

    // Dialog: Manage Stores（店舖管理）
    if (showStoreManagerDialog) {
        StoreManagerDialog(
            storeTags = storeTags,
            lang = currentLanguage,
            onAddStore = { name, colorHex -> viewModel.addStoreTag(name, colorHex) },
            onUpdateStore = { oldName, newName, colorHex -> viewModel.updateStoreTag(oldName, newName, colorHex) },
            onDeleteStore = { name -> viewModel.deleteStoreTag(name) },
            onDismiss = { showStoreManagerDialog = false }
        )
    }

    // Dialog: Barcode Scanner (EAN-13 / EAN-8 / UPC / Code-128 / QR)
    if (showBarcodeScannerDialog) {
        BarcodeScannerDialog(
            lang = currentLanguage,
            availableLists = allLists,
            selectedListId = currentList?.id ?: selectedListId,
            onAddToLists = { targetListIds, itemName, cat, itemUnit, bestPrice, barcode ->
                if (allLists.isEmpty() || targetListIds.isEmpty()) {
                    Toast.makeText(context, Strings.createListFirstPrompt(currentLanguage), Toast.LENGTH_LONG).show()
                    showBarcodeScannerDialog = false
                    showAddListDialog = true
                } else {
                    val resolvedCat = if (selectedCategory != "全部" && cat == CategoryCatalog.CATEGORY_OTHER) {
                        selectedCategory
                    } else {
                        CategoryCatalog.sanitizeCategory(cat)
                    }
                    viewModel.addItemToLists(
                        targetListIds = targetListIds,
                        name = itemName,
                        category = resolvedCat,
                        quantity = 1,
                        unit = Strings.normalizeUnit(itemUnit),
                        price = bestPrice,
                        notes = if (barcode.isNotBlank()) "[條碼: $barcode]" else ""
                    )
                    Toast.makeText(
                        context,
                        Strings.barcodeAddedToast(itemName, targetListIds.size, currentLanguage),
                        Toast.LENGTH_SHORT
                    ).show()
                    showBarcodeScannerDialog = false
                }
            },
            onCompareSupermarket = { recognized, query ->
                showBarcodeScannerDialog = false
                aiRecognizedProduct = recognized
                priceCheckTargetItem = null
                priceCheckItemName = query
            },
            onTrackDeal = { keyword, targetPrice ->
                if (priceMonitorNotificationsEnabled) {
                    requestNotificationPermissionIfNeeded()
                }
                showBarcodeScannerDialog = false
                viewModel.addManualPriceWatch(context, keyword, targetPrice) { _, msg ->
                    Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                }
            },
            onSwitchToPhotoAi = {
                showBarcodeScannerDialog = false
                openImageSearchChooser()
            },
            onDismiss = { showBarcodeScannerDialog = false }
        )
    }

    // Dialog: Choose Voice Input Language（v54.38 加入、v54.39 移入格價頁：粵語／國語／英語；揀完即用該語言開始聆聽）
    if (showVoiceLanguageDialog) {
        StandardNavDialog(
            onDismissRequest = { showVoiceLanguageDialog = false },
            containerColor = DarkCardSurface,
            surfaceModifier = Modifier.testTag("voice_language_picker_dialog")
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(OceanBlueSolid),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = LucideIcons.Mic,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Text(
                        text = Strings.voiceLanguageTitle(currentLanguage),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = WarmIvoryText
                    )
                }
                IconButton(
                    onClick = { showVoiceLanguageDialog = false },
                    modifier = Modifier.size(48.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(CloseCancelButtonBg),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = LucideIcons.X,
                            contentDescription = Strings.close(currentLanguage),
                            tint = OnCloseCancelButton,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            HorizontalDivider(color = DarkWarmBorder)

            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 16.dp)
            ) {
                listOf("zh-HK", "zh-TW", "en-US").forEach { tag ->
                    val selected = voiceLocaleTag == tag
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (selected) OceanBlueSolid.copy(alpha = 0.14f) else DarkCardElevated,
                        border = BorderStroke(
                            1.dp,
                            if (selected) OceanBlueSolid else DarkWarmBorder
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                setVoiceLocaleTag(tag)
                                showVoiceLanguageDialog = false
                                voiceController.startListening()
                            }
                            .testTag("voice_language_option_$tag")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = Strings.voiceLocaleLabel(tag, currentLanguage),
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                color = WarmIvoryText,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = tag,
                                style = MaterialTheme.typography.bodySmall,
                                color = WarmSandSubtext
                            )
                            if (selected) {
                                Icon(
                                    imageVector = LucideIcons.Check,
                                    contentDescription = null,
                                    tint = OceanBlueSolid,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
                Text(
                    text = Strings.voiceLanguageNote(currentLanguage),
                    style = MaterialTheme.typography.bodySmall,
                    color = WarmSandSubtext
                )
            }
        }
    }

    // Dialog: Choose Photo or Upload Image Source for AI Price Search
    if (showImageSourcePickerDialog) {
        StandardNavDialog(
            onDismissRequest = { showImageSourcePickerDialog = false },
            containerColor = DarkCardSurface,
            surfaceModifier = Modifier.testTag("image_source_picker_dialog")
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(StampRose),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = LucideIcons.Sparkles,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Text(
                        text = Strings.imageSourcePickerTitle(currentLanguage),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = WarmIvoryText
                    )
                }
                IconButton(
                    onClick = { showImageSourcePickerDialog = false },
                    modifier = Modifier.size(48.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(CloseCancelButtonBg),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = LucideIcons.X,
                            contentDescription = Strings.close(currentLanguage),
                            tint = OnCloseCancelButton,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            HorizontalDivider(color = DarkWarmBorder)

            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 16.dp)
            ) {
                Text(
                    text = Strings.imageSourcePickerSubtitle(currentLanguage),
                    style = MaterialTheme.typography.bodyMedium,
                    color = WarmSandSubtext
                )
                Button(
                    onClick = {
                        showImageSourcePickerDialog = false
                        requestCameraForPriceSearch()
                    },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = StampRose, contentColor = Color.White),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp)
                        .testTag("chooser_take_photo_btn")
                ) {
                    Icon(LucideIcons.Camera, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(Strings.takePhotoOption(currentLanguage), fontWeight = FontWeight.Bold)
                }
                Button(
                    onClick = {
                        showImageSourcePickerDialog = false
                        launchImagePickerForPriceSearch()
                    },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = OceanBlueSolid, contentColor = Color.White),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp)
                        .testTag("chooser_upload_image_btn")
                ) {
                    Icon(LucideIcons.ImageUp, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(Strings.uploadImageOption(currentLanguage), fontWeight = FontWeight.Bold)
                }
                if (BuildConfig.DEBUG) {
                    DebugAppCheckTokenBanner(
                        currentLanguage = currentLanguage,
                        testTagPrefix = "chooser"
                    )
                }
            }

            HorizontalDivider(color = DarkWarmBorder)

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Button(
                    onClick = { showImageSourcePickerDialog = false },
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = CloseCancelButtonBg,
                        contentColor = OnCloseCancelButton
                    ),
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text(Strings.close(currentLanguage), fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }

    // Dialog: Receipt Scan Source Picker (v54.19 收據掃描入單）
    if (showReceiptSourcePickerDialog) {
        StandardNavDialog(
            onDismissRequest = { showReceiptSourcePickerDialog = false },
            containerColor = DarkCardSurface,
            surfaceModifier = Modifier.testTag("receipt_source_picker_dialog")
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(Color(0xFFE64980)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = LucideIcons.Receipt,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Text(
                        text = Strings.receiptSourcePickerTitle(currentLanguage),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = WarmIvoryText
                    )
                }
                IconButton(
                    onClick = { showReceiptSourcePickerDialog = false },
                    modifier = Modifier.size(48.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(CloseCancelButtonBg),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = LucideIcons.X,
                            contentDescription = Strings.close(currentLanguage),
                            tint = OnCloseCancelButton,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            HorizontalDivider(color = DarkWarmBorder)

            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 16.dp)
            ) {
                Text(
                    text = Strings.receiptSourcePickerSubtitle(currentLanguage),
                    style = MaterialTheme.typography.bodyMedium,
                    color = WarmSandSubtext
                )
                Button(
                    onClick = {
                        showReceiptSourcePickerDialog = false
                        requestCameraForReceiptScan()
                    },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFE64980), contentColor = Color.White),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp)
                        .testTag("receipt_take_photo_btn")
                ) {
                    Icon(LucideIcons.Camera, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(Strings.receiptTakePhotoOption(currentLanguage), fontWeight = FontWeight.Bold)
                }
                Button(
                    onClick = {
                        showReceiptSourcePickerDialog = false
                        launchImagePickerForReceiptScan()
                    },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = OceanBlueSolid, contentColor = Color.White),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp)
                        .testTag("receipt_upload_image_btn")
                ) {
                    Icon(LucideIcons.ImageUp, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(Strings.receiptUploadImageOption(currentLanguage), fontWeight = FontWeight.Bold)
                }
            }

            HorizontalDivider(color = DarkWarmBorder)

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Button(
                    onClick = { showReceiptSourcePickerDialog = false },
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = CloseCancelButtonBg,
                        contentColor = OnCloseCancelButton
                    ),
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text(Strings.close(currentLanguage), fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }

    // Dialog: AI Image Compressing / Analyzing (v54.19: 收據掃描共用呢個進度框)
    val isReceiptScanning = receiptScanState is ReceiptScanUiState.Compressing ||
        receiptScanState is ReceiptScanUiState.Analyzing
    if (imageScanState is ImageScanUiState.Compressing || imageScanState is ImageScanUiState.Analyzing || isReceiptScanning) {
        val isCompressingStage = imageScanState is ImageScanUiState.Compressing ||
            receiptScanState is ReceiptScanUiState.Compressing
        AlertDialog(
            onDismissRequest = {},
            containerColor = DarkCardSurface,
            shape = RoundedCornerShape(24.dp),
            title = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(StampRose),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = LucideIcons.Sparkles,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Text(
                        text = when {
                            isReceiptScanning -> Strings.receiptAnalyzingTitle(currentLanguage)
                            isCompressingStage -> Strings.imageCompressingTitle(currentLanguage)
                            else -> Strings.imageAnalyzingTitle(currentLanguage)
                        },
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = WarmIvoryText
                    )
                }
            },
            text = {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        CircularProgressIndicator(
                            color = StampRose,
                            modifier = Modifier.size(28.dp),
                            strokeWidth = 3.dp
                        )
                        Text(
                            text = when {
                                isReceiptScanning -> Strings.receiptAnalyzingHint(currentLanguage)
                                isCompressingStage -> Strings.imageCompressingHint(currentLanguage)
                                else -> Strings.imageAnalyzingHint(currentLanguage)
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = WarmSandSubtext,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    if (BuildConfig.DEBUG && !isReceiptScanning && !isCompressingStage && !lastCompressionInfo.isNullOrBlank()) {
                        Text(
                            text = lastCompressionInfo.orEmpty(),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = FontFamily.Monospace,
                                fontSize = 11.sp
                            ),
                            color = WarmSandSubtext.copy(alpha = 0.85f)
                        )
                    }
                }
            },
            confirmButton = {}
        )
    }

    // Dialog: Image Unrecognized Fallback
    if (showImageUnrecognizedDialog) {
        AlertDialog(
            onDismissRequest = { showImageUnrecognizedDialog = false },
            containerColor = DarkCardSurface,
            shape = RoundedCornerShape(24.dp),
            title = {
                Text(
                    text = Strings.imagePriceScanMenu(currentLanguage),
                    fontWeight = FontWeight.Bold,
                    color = WarmIvoryText
                )
            },
            text = {
                Text(
                    text = Strings.imageUnrecognizedMsg(currentLanguage),
                    style = MaterialTheme.typography.bodyMedium,
                    color = WarmSandSubtext
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showImageUnrecognizedDialog = false
                        openImageSearchChooser()
                    },
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(containerColor = StampRose, contentColor = Color.White),
                    modifier = Modifier.testTag("image_retry_btn")
                ) {
                    Text(Strings.imageRetryBtn(currentLanguage), fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                Button(
                    onClick = {
                        showImageUnrecognizedDialog = false
                        aiRecognizedProduct = null
                        priceCheckTargetItem = null
                        priceCheckItemName = ""
                    },
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(containerColor = DarkButtonNeutral, contentColor = OnDarkButtonNeutral),
                    modifier = Modifier.testTag("image_manual_search_btn")
                ) {
                    Text(Strings.imageManualSearchBtn(currentLanguage), fontWeight = FontWeight.SemiBold)
                }
            }
        )
    }

    // Dialog: Image AI Recognition Error
    // v54.45：收據掃描出錯都係用呢個對話框——標題、「再試」同關閉掣要跟返收據流程，
    // 唔可以一律當圖片搜尋（之前收據失敗撳「再試」會錯開圖片搜尋選擇器）。
    imageErrorMessage?.let { errMsg ->
        AlertDialog(
            onDismissRequest = { imageErrorMessage = null; imageErrorIsReceipt = false },
            containerColor = DarkCardSurface,
            shape = RoundedCornerShape(24.dp),
            title = {
                Text(
                    text = if (imageErrorIsReceipt) Strings.receiptSourcePickerTitle(currentLanguage)
                    else Strings.imagePriceScanMenu(currentLanguage),
                    fontWeight = FontWeight.Bold,
                    color = CrimsonSolid
                )
            },
            text = {
                Column(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                ) {
                    Text(
                        text = errMsg,
                        style = MaterialTheme.typography.bodyMedium,
                        color = WarmSandSubtext
                    )
                    if (BuildConfig.DEBUG && !lastCompressionInfo.isNullOrBlank()) {
                        Text(
                            text = lastCompressionInfo.orEmpty(),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = FontFamily.Monospace,
                                fontSize = 11.sp
                            ),
                            color = WarmSandSubtext.copy(alpha = 0.85f)
                        )
                    }
                    if (BuildConfig.DEBUG) {
                        DebugAppCheckTokenBanner(
                            currentLanguage = currentLanguage,
                            testTagPrefix = "error"
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val wasReceipt = imageErrorIsReceipt
                        imageErrorMessage = null
                        imageErrorIsReceipt = false
                        if (wasReceipt) openReceiptScanChooser() else openImageSearchChooser()
                    },
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(containerColor = StampRose, contentColor = Color.White),
                    modifier = Modifier.testTag("image_error_retry_btn")
                ) {
                    Text(Strings.imageRetryBtn(currentLanguage), fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                Button(
                    onClick = {
                        val wasReceipt = imageErrorIsReceipt
                        imageErrorMessage = null
                        imageErrorIsReceipt = false
                        if (!wasReceipt) {
                            aiRecognizedProduct = null
                            priceCheckTargetItem = null
                            priceCheckItemName = ""
                        }
                    },
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(containerColor = DarkButtonNeutral, contentColor = OnDarkButtonNeutral),
                    modifier = Modifier.testTag("image_error_manual_search_btn")
                ) {
                    Text(
                        if (imageErrorIsReceipt) Strings.close(currentLanguage)
                        else Strings.imageManualSearchBtn(currentLanguage),
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        )
    }

    // Dialog: Manage Custom Presets
    if (showManagePresetsDialog) {
        ManagePresetsDialog(
            presets = presets,
            availableCategories = availableCategories.filter { it != "全部" },
            lang = currentLanguage,
            onDismiss = { showManagePresetsDialog = false },
            onAddPreset = { viewModel.addPreset(it) },
            onUpdatePreset = { viewModel.updatePreset(it) },
            onDeletePreset = { viewModel.deletePreset(it) },
            onResetPresets = { viewModel.resetPresets() }
        )
    }

    // Dialog: About App
    if (showAboutDialog) {
        StandardNavDialog(
            onDismissRequest = { showAboutDialog = false },
            containerColor = DarkCardSurface,
            surfaceModifier = Modifier.testTag("about_app_dialog")
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.app_icon_pink_basket_1794848062253),
                        contentDescription = Strings.appName(currentLanguage),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(14.dp))
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = Strings.appName(currentLanguage),
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            color = WarmIvoryText
                        )
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = BurntTerracotta
                        ) {
                            Text(
                                text = Strings.aboutVersionLabel("v${BuildConfig.VERSION_NAME}", currentLanguage),
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                            )
                        }
                    }
                }
                IconButton(
                    onClick = { showAboutDialog = false },
                    modifier = Modifier.size(48.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(CloseCancelButtonBg),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = LucideIcons.X,
                            contentDescription = Strings.close(currentLanguage),
                            tint = OnCloseCancelButton,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            HorizontalDivider(color = DarkWarmBorder)

            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 16.dp)
            ) {
                Text(
                    text = Strings.aboutIntro(currentLanguage),
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontSize = 16.sp,
                        lineHeight = 22.sp
                    ),
                    color = WarmIvoryText
                )
                Text(
                    text = Strings.aboutFeaturesHeader(currentLanguage),
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = CoralCTA
                )
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Strings.aboutFeatures(currentLanguage).forEach { feature ->
                        Row(
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "•",
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = CoralCTA
                            )
                            Text(
                                text = feature,
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontSize = 14.sp,
                                    lineHeight = 20.sp
                                ),
                                color = WarmSandSubtext
                            )
                        }
                    }
                }
                if (BuildConfig.DEBUG) {
                    DebugAppCheckTokenBanner(
                        currentLanguage = currentLanguage,
                        testTagPrefix = "about"
                    )
                }
                Surface(
                    shape = RoundedCornerShape(50),
                    color = VividRedCTA,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .clickable {
                            try {
                                val emailIntent = Intent(Intent.ACTION_SENDTO).apply {
                                    data = android.net.Uri.parse("mailto:onemorethinkmore@gmail.com")
                                }
                                context.startActivity(emailIntent)
                            } catch (_: Exception) {
                            }
                        }
                        .testTag("about_feedback_email")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)
                    ) {
                        Icon(
                            imageVector = LucideIcons.Mail,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = Strings.aboutFeedbackHeader(currentLanguage),
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            color = Color.White
                        )
                    }
                }
            }

            HorizontalDivider(color = DarkWarmBorder)

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Button(
                    onClick = { showAboutDialog = false },
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = CloseCancelButtonBg,
                        contentColor = OnCloseCancelButton
                    ),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("about_close_btn")
                ) {
                    Text(Strings.close(currentLanguage), fontWeight = FontWeight.Bold)
                }
            }
        }
    }

    // Dialog: Search Items
    if (showSearchDialog) {
        var draftSearchQuery by remember(showSearchDialog) { mutableStateOf(searchQuery) }
        val focusRequester = remember { FocusRequester() }
        val keyboardController = LocalSoftwareKeyboardController.current
        val trimmedDraft = draftSearchQuery.trim()
        val matchingItems = remember(allItemsForList, trimmedDraft) {
            if (trimmedDraft.isBlank()) {
                allItemsForList
            } else {
                allItemsForList.filter { item ->
                    item.name.contains(trimmedDraft, ignoreCase = true) ||
                        item.category.contains(trimmedDraft, ignoreCase = true) ||
                        item.notes.contains(trimmedDraft, ignoreCase = true)
                }
            }
        }

        LaunchedEffect(showSearchDialog) {
            focusRequester.requestFocus()
        }

        StandardNavDialog(
            onDismissRequest = {
                keyboardController?.hide()
                showSearchDialog = false
            },
            containerColor = DarkCardSurface,
            surfaceModifier = Modifier.testTag("search_items_dialog")
        ) {
            // Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(AmberSolid),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = LucideIcons.Search,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Text(
                        text = if (currentLanguage == AppLanguage.EN) "Search Items" else "搜尋商品項目",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = WarmIvoryText
                    )
                }
                IconButton(
                    onClick = {
                        keyboardController?.hide()
                        showSearchDialog = false
                    },
                    modifier = Modifier.size(48.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(CloseCancelButtonBg),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = LucideIcons.X,
                            contentDescription = Strings.close(currentLanguage),
                            tint = OnCloseCancelButton,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            HorizontalDivider(color = DarkWarmBorder)

            // Body
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = draftSearchQuery,
                    onValueChange = { draftSearchQuery = it },
                    placeholder = { Text(Strings.searchPlaceholder(currentLanguage)) },
                    leadingIcon = {
                        Icon(LucideIcons.Search, contentDescription = null, tint = WarmSandSubtext, modifier = Modifier.size(18.dp))
                    },
                    trailingIcon = if (draftSearchQuery.isNotEmpty()) {
                        {
                            IconButton(onClick = { draftSearchQuery = "" }) {
                                Icon(LucideIcons.X, contentDescription = Strings.clearSearch(currentLanguage), modifier = Modifier.size(17.dp))
                            }
                        }
                    } else null,
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        unfocusedContainerColor = DarkCardElevated,
                        focusedContainerColor = DarkCardElevated,
                        unfocusedBorderColor = InputLightGrayBorder,
                        focusedBorderColor = AmberSolid
                    ),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(
                        onSearch = {
                            keyboardController?.hide()
                            viewModel.setSearchQuery(trimmedDraft)
                            showSearchDialog = false
                        }
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(focusRequester)
                        .testTag("search_items_input")
                )

                Text(
                    text = if (trimmedDraft.isBlank()) {
                        if (currentLanguage == AppLanguage.EN) {
                            "${allItemsForList.size} item(s) in current list — type to filter or tap one"
                        } else {
                            "目前清單共 ${allItemsForList.size} 項商品（輸入關鍵字即時篩選，或點選項目套用搜尋）"
                        }
                    } else {
                        if (currentLanguage == AppLanguage.EN) {
                            "${matchingItems.size} match(es) for \"$trimmedDraft\""
                        } else {
                            "符合「$trimmedDraft」的項目：共 ${matchingItems.size} 項"
                        }
                    },
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                    color = WarmSandSubtext
                )

                if (matchingItems.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (allItemsForList.isEmpty()) {
                                if (currentLanguage == AppLanguage.EN) "No items in this list yet." else "目前清單尚未有購物項目"
                            } else {
                                if (currentLanguage == AppLanguage.EN) "No matching items found." else "找不到相符的購物項目"
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = WarmSandSubtext
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(matchingItems, key = { it.id }) { item ->
                            val itemColors = categoryColorScheme(item.category)
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = DarkCardElevated,
                                border = BorderStroke(1.dp, DarkWarmBorder),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        keyboardController?.hide()
                                        viewModel.setSearchQuery(item.name)
                                        showSearchDialog = false
                                    }
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        Text(
                                            text = item.name,
                                            style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Bold),
                                            color = WarmIvoryText,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Surface(
                                                shape = RoundedCornerShape(50),
                                                color = itemColors.solidDeep
                                            ) {
                                                Text(
                                                    text = Strings.category(item.category, currentLanguage),
                                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                    color = Color.White,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                                )
                                            }
                                            Text(
                                                text = "${item.quantity} ${item.unit}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = WarmSandSubtext
                                            )
                                            if (item.notes.isNotBlank()) {
                                                Text(
                                                    text = "• ${item.notes}",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = WarmSandSubtext,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                    }
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = if (item.isPurchased) EmeraldSolid.copy(alpha = 0.2f) else AmberSolid.copy(alpha = 0.2f)
                                    ) {
                                        Text(
                                            text = if (item.isPurchased) {
                                                if (currentLanguage == AppLanguage.EN) "Bought" else "已購買"
                                            } else {
                                                if (currentLanguage == AppLanguage.EN) "To buy" else "待購買"
                                            },
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = if (item.isPurchased) EmeraldSolid else AmberSolid,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            HorizontalDivider(color = DarkWarmBorder)

            // Footer
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Button(
                    onClick = {
                        keyboardController?.hide()
                        viewModel.setSearchQuery(trimmedDraft)
                        showSearchDialog = false
                    },
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(containerColor = CoralCTA, contentColor = OnCoralCTA),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("search_dialog_confirm_btn")
                ) {
                    Text(if (currentLanguage == AppLanguage.EN) "Search" else "搜尋", fontWeight = FontWeight.Bold)
                }
                if (searchQuery.isNotBlank()) {
                    Button(
                        onClick = {
                            keyboardController?.hide()
                            viewModel.setSearchQuery("")
                            showSearchDialog = false
                        },
                        shape = RoundedCornerShape(50),
                        colors = ButtonDefaults.buttonColors(containerColor = CrimsonSolid, contentColor = Color.White),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("search_dialog_clear_btn")
                    ) {
                        Text(if (currentLanguage == AppLanguage.EN) "Clear" else "清除", fontWeight = FontWeight.SemiBold)
                    }
                }
                Button(
                    onClick = {
                        keyboardController?.hide()
                        showSearchDialog = false
                    },
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = CloseCancelButtonBg,
                        contentColor = OnCloseCancelButton
                    ),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("search_dialog_cancel_btn")
                ) {
                    Text(Strings.close(currentLanguage), fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }

    // Dialog: Quick Presets Picker
    if (showQuickPresetsPickerDialog) {
        var addedCounts by remember(showQuickPresetsPickerDialog) { mutableStateOf<Map<String, Int>>(emptyMap()) }
        var lastAddedLabel by remember(showQuickPresetsPickerDialog) { mutableStateOf<String?>(null) }

        StandardNavDialog(
            onDismissRequest = { showQuickPresetsPickerDialog = false },
            containerColor = DarkCardSurface,
            surfaceModifier = Modifier.testTag("quick_presets_picker_dialog")
        ) {
            // Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(CatOtherColors.accent),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = LucideIcons.Zap,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Column {
                        Text(
                            text = if (currentLanguage == AppLanguage.EN) "Quick Presets" else "一鍵常備快捷",
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = WarmIvoryText
                        )
                        Text(
                            text = if (currentLanguage == AppLanguage.EN) "Tap items to add to list" else "點選品項即可加入記住買",
                            style = MaterialTheme.typography.bodySmall,
                            color = WarmSandSubtext
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = PlumSolid,
                        modifier = Modifier
                            .heightIn(min = 38.dp)
                            .clickable { showManagePresetsDialog = true }
                            .testTag("picker_edit_presets_btn")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(LucideIcons.SlidersHorizontal, contentDescription = null, modifier = Modifier.size(13.dp), tint = Color.White)
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = Strings.editPresets(currentLanguage),
                                style = MaterialTheme.typography.labelMedium.copy(fontSize = 14.sp, fontWeight = FontWeight.Bold),
                                color = Color.White
                            )
                        }
                    }
                    IconButton(
                        onClick = { showQuickPresetsPickerDialog = false },
                        modifier = Modifier.size(48.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(CloseCancelButtonBg),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = LucideIcons.X,
                                contentDescription = Strings.close(currentLanguage),
                                tint = OnCloseCancelButton,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }

            HorizontalDivider(color = DarkWarmBorder)

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (lastAddedLabel != null) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = EmeraldSolid.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, EmeraldSolid.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = lastAddedLabel!!,
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = EmeraldSolid,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }
                }

                // Presets Flow Grid
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                ) {
                    if (presets.isEmpty()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 28.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = if (currentLanguage == AppLanguage.EN) "No quick presets yet" else "暫無常備快捷品項",
                                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                                color = WarmSandSubtext
                            )
                            Button(
                                onClick = { showManagePresetsDialog = true },
                                shape = RoundedCornerShape(50),
                                colors = ButtonDefaults.buttonColors(containerColor = PlumSolid, contentColor = Color.White),
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Text(Strings.addPresetBtn(currentLanguage), fontWeight = FontWeight.Bold)
                            }
                        }
                    } else {
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            presets.forEach { preset ->
                                val pColors = categoryColorScheme(preset.category)
                                val addedTimes = addedCounts[preset.id] ?: 0
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = pColors.solidDeep,
                                    shadowElevation = 2.dp,
                                    border = if (addedTimes > 0) BorderStroke(2.dp, Color.White) else null,
                                    modifier = Modifier
                                        .clickable {
                                            if (allLists.isEmpty()) {
                                                Toast.makeText(context, Strings.createListFirstPrompt(currentLanguage), Toast.LENGTH_LONG).show()
                                                showQuickPresetsPickerDialog = false
                                                showAddListDialog = true
                                            } else {
                                                viewModel.quickAddPreset(preset)
                                                val nextCount = addedTimes + 1
                                                addedCounts = addedCounts + (preset.id to nextCount)
                                                lastAddedLabel = if (currentLanguage == AppLanguage.EN) {
                                                    "Added ${preset.emoji} ${preset.name} to list"
                                                } else {
                                                    "已加入「${preset.emoji} ${preset.name}」至清單"
                                                }
                                            }
                                        }
                                        .testTag("preset_${preset.name}")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 13.dp, vertical = 9.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(preset.emoji, fontSize = 16.sp)
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = preset.name,
                                            style = MaterialTheme.typography.labelLarge.copy(fontSize = 15.sp, fontWeight = FontWeight.Bold),
                                            color = Color.White
                                        )
                                        if (preset.estimatedPrice != null) {
                                            Spacer(modifier = Modifier.width(5.dp))
                                            Text(
                                                text = "$${preset.estimatedPrice.toInt()}",
                                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 12.sp, fontWeight = FontWeight.SemiBold),
                                                color = Color.White.copy(alpha = 0.88f)
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(5.dp))
                                        if (addedTimes > 0) {
                                            Box(
                                                modifier = Modifier
                                                    .clip(CircleShape)
                                                    .background(Color.White)
                                                    .padding(horizontal = 6.dp, vertical = 1.dp),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(
                                                    text = "+$addedTimes",
                                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp, fontWeight = FontWeight.ExtraBold),
                                                    color = pColors.solidDeep
                                                )
                                            }
                                        } else {
                                            Icon(
                                                imageVector = LucideIcons.Plus,
                                                contentDescription = Strings.addNewItem(currentLanguage),
                                                modifier = Modifier.size(14.dp),
                                                tint = Color.White
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            HorizontalDivider(color = DarkWarmBorder)

            // Footer
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                val totalAdded = addedCounts.values.sum()
                Text(
                    text = if (totalAdded > 0) {
                        if (currentLanguage == AppLanguage.EN) "$totalAdded added" else "已選取加入 $totalAdded 項"
                    } else {
                        if (currentLanguage == AppLanguage.EN) "${presets.size} presets" else "共 ${presets.size} 個常備品項"
                    },
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                    color = if (totalAdded > 0) EmeraldSolid else WarmSandSubtext
                )
                Button(
                    onClick = { showQuickPresetsPickerDialog = false },
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = CloseCancelButtonBg,
                        contentColor = OnCloseCancelButton
                    ),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("quick_presets_picker_close_btn")
                ) {
                    Text(Strings.close(currentLanguage), fontWeight = FontWeight.Bold)
                }
            }
        }
    }

    // Dialog: Storage Inventory Modal Window
    if (showStorageInventoryDialog) {
        StorageInventoryDialog(
            viewModel = viewModel,
            initialEditingItemId = pendingStorageEditItemId,
            onDismiss = {
                showStorageInventoryDialog = false
                pendingStorageEditItemId = null
            }
        )
    }

    // Dialog: Custom Categories Management
    if (showCustomCategoryDialog) {
        CustomCategoryDialog(
            customCategories = customCategories,
            customCategoryIcons = customCategoryIcons,
            lang = currentLanguage,
            onAddCategory = { name, iconKey -> viewModel.addCustomCategory(name, iconKey) },
            onUpdateCategoryIcon = { name, iconKey -> viewModel.updateCustomCategoryIcon(name, iconKey) },
            onDeleteCategory = { viewModel.deleteCustomCategory(it) },
            onSelectCategory = { viewModel.setCategory(it) },
            onDismiss = { showCustomCategoryDialog = false }
        )
    }
}

// v54.45：影相申請 CAMERA 權限時，要記住批咗之後開邊個流程
private enum class CameraFlow { PRICE_SEARCH, RECEIPT_SCAN }

@Composable
private fun DebugAppCheckTokenBanner(
    currentLanguage: AppLanguage,
    testTagPrefix: String
) {
    if (!BuildConfig.DEBUG) return
    val context = LocalContext.current
    val debugToken = remember(context) { getAppCheckDebugSecret(context) }
    if (!debugToken.isNullOrBlank()) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = DarkCardElevated,
            border = BorderStroke(1.dp, DarkWarmBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(12.dp)
            ) {
                Text(
                    text = Strings.debugAppCheckTokenLabel(currentLanguage),
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = CoralCTA
                )
                Text(
                    text = debugToken,
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontFamily = FontFamily.Monospace,
                        fontSize = 12.sp
                    ),
                    color = WarmIvoryText
                )
                Button(
                    onClick = {
                        getAppCheckDebugSecret(context)
                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                        clipboard?.setPrimaryClip(ClipData.newPlainText("AppCheck Debug Token", debugToken))
                        Toast.makeText(
                            context,
                            Strings.debugTokenCopiedMsg(currentLanguage),
                            Toast.LENGTH_SHORT
                        ).show()
                    },
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = DarkButtonNeutral,
                        contentColor = OnDarkButtonNeutral
                    ),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("${testTagPrefix}_copy_debug_token_btn")
                ) {
                    Icon(
                        imageVector = LucideIcons.Copy,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = Strings.copyDebugTokenBtn(currentLanguage),
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold)
                    )
                }
            }
        }
    }
}

// 首頁店舖列：各店舖按鈕（撳落篩選出該店舖所有商品）＋建立／編輯／刪除店舖（開店舖管理）
@Composable
private fun StoreFilterRow(
    storeTags: List<StoreTag>,
    selectedStoreFilter: String?,
    lang: AppLanguage,
    onSelectStore: (String?) -> Unit,
    onManageStores: () -> Unit,
    horizontalPadding: Dp = 16.dp
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = horizontalPadding, vertical = 2.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (selectedStoreFilter != null) {
            Surface(
                shape = RoundedCornerShape(50),
                color = WarmMutedHint,
                modifier = Modifier
                    .clickable { onSelectStore(null) }
                    .testTag("store_filter_all")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(LucideIcons.X, contentDescription = null, tint = Color.White, modifier = Modifier.size(13.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = if (lang == AppLanguage.EN) "All Stores" else "全部店舖",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold, fontSize = 13.sp),
                        color = Color.White
                    )
                }
            }
        }

        storeTags.forEach { tag ->
            val isSelected = selectedStoreFilter == tag.name
            val tagColor = try {
                Color(android.graphics.Color.parseColor(tag.displayColorHex()))
            } catch (_: Exception) {
                PlumSolid
            }
            StoreTagBadge(
                text = tag.name,
                backgroundColor = tagColor,
                fontSize = 13.sp,
                height = 30.dp,
                selected = isSelected,
                onClick = { onSelectStore(if (isSelected) null else tag.name) },
                modifier = Modifier.testTag("store_filter_${tag.name}")
            )
        }

        Surface(
            shape = RoundedCornerShape(50),
            color = CoralCTA,
            modifier = Modifier
                .clickable { onManageStores() }
                .testTag("store_create_btn")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(LucideIcons.Plus, contentDescription = null, tint = Color.White, modifier = Modifier.size(13.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = if (lang == AppLanguage.EN) "New Store" else "建立店舖",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold, fontSize = 13.sp),
                    color = Color.White
                )
            }
        }

        Surface(
            shape = RoundedCornerShape(50),
            color = PlumSolid,
            modifier = Modifier
                .clickable { onManageStores() }
                .testTag("store_edit_btn")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(LucideIcons.Pencil, contentDescription = null, tint = Color.White, modifier = Modifier.size(13.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = if (lang == AppLanguage.EN) "Edit Store" else "編輯店舖",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold, fontSize = 13.sp),
                    color = Color.White
                )
            }
        }

        Surface(
            shape = RoundedCornerShape(50),
            color = CrimsonSolid,
            modifier = Modifier
                .clickable { onManageStores() }
                .testTag("store_delete_btn")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(LucideIcons.Trash2, contentDescription = null, tint = Color.White, modifier = Modifier.size(13.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = if (lang == AppLanguage.EN) "Delete Store" else "刪除店舖",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold, fontSize = 13.sp),
                    color = Color.White
                )
            }
        }
    }
}
