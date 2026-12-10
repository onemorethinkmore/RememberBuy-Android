package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.auth.signOut
import com.example.data.repository.LocalShoppingStorage
import com.example.data.repository.ShoppingRepository
import com.example.notifications.CouponNotifier
import com.example.notifications.PriceAlertNotifier
import com.example.ui.screens.ShoppingHomeScreen
import com.example.ui.theme.AppThemeMode
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.theme.ThemeSettings
import androidx.compose.ui.graphics.Color
import com.example.ui.viewmodel.ShoppingViewModel
import com.example.util.configureAppCheck
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

class MainActivity : ComponentActivity() {
    private var openPriceMonitorRequest by mutableStateOf(false)
    // v54.42：由開支統計新視窗（ExpenseStatsActivity）空狀態掃收據掣返嚟開收據掃描
    private var openReceiptScanRequest by mutableStateOf(false)
    // v54.44：由優惠券到期提醒通知撳入嚟開錢包優惠券分頁
    private var openCouponsRequest by mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        configureAppCheck(this, intent)
        if (intent?.getBooleanExtra(PriceAlertNotifier.EXTRA_OPEN_PRICE_MONITOR, false) == true) {
            openPriceMonitorRequest = true
        }
        if (intent?.getBooleanExtra(ExpenseStatsActivity.EXTRA_OPEN_RECEIPT_SCAN, false) == true) {
            openReceiptScanRequest = true
        }
        if (intent?.getBooleanExtra(CouponNotifier.EXTRA_OPEN_COUPONS, false) == true) {
            openCouponsRequest = true
        }
        // v54.26：載入外觀設定（模式 + 主色）
        runCatching {
            val store = LocalShoppingStorage(applicationContext)
            ThemeSettings.mode = runCatching {
                AppThemeMode.valueOf(store.loadThemeModeName())
            }.getOrDefault(AppThemeMode.SYSTEM)
            ThemeSettings.accent = Color(store.loadAccentColorArgb())
        }
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(
                android.graphics.Color.TRANSPARENT,
                android.graphics.Color.TRANSPARENT
            ),
            navigationBarStyle = SystemBarStyle.light(
                android.graphics.Color.TRANSPARENT,
                android.graphics.Color.TRANSPARENT
            )
        )
        setContent {
            MyApplicationTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    AppNavigation(
                        openPriceMonitorSignal = openPriceMonitorRequest,
                        onConsumedOpenPriceMonitor = { openPriceMonitorRequest = false },
                        openReceiptScanSignal = openReceiptScanRequest,
                        onConsumedOpenReceiptScan = { openReceiptScanRequest = false },
                        openCouponsSignal = openCouponsRequest,
                        onConsumedOpenCoupons = { openCouponsRequest = false }
                    )
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        // v54.33：返到 app 時刷新主頁小工具顯示
        com.example.widget.WidgetSnapshotStore.requestUpdate(applicationContext)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (intent.getBooleanExtra(PriceAlertNotifier.EXTRA_OPEN_PRICE_MONITOR, false)) {
            openPriceMonitorRequest = true
        }
        if (intent.getBooleanExtra(ExpenseStatsActivity.EXTRA_OPEN_RECEIPT_SCAN, false)) {
            openReceiptScanRequest = true
        }
        if (intent.getBooleanExtra(CouponNotifier.EXTRA_OPEN_COUPONS, false)) {
            openCouponsRequest = true
        }
    }
}

@Composable
fun AppNavigation(
    openPriceMonitorSignal: Boolean = false,
    onConsumedOpenPriceMonitor: () -> Unit = {},
    openReceiptScanSignal: Boolean = false,
    onConsumedOpenReceiptScan: () -> Unit = {},
    // v54.44：由優惠券到期提醒通知撳入嚟開錢包優惠券分頁
    openCouponsSignal: Boolean = false,
    onConsumedOpenCoupons: () -> Unit = {}
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val credentialManager = remember { CredentialManager.create(context) }
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose {
            Firebase.auth.removeAuthStateListener(listener)
        }
    }

    val user = currentUser
    val isGuestMode = (user == null)

    val shoppingViewModel: ShoppingViewModel = viewModel(
        key = if (isGuestMode) "guest_user" else (user?.uid ?: "user_default"),
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val localStore = LocalShoppingStorage(app.applicationContext)
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                ShoppingViewModel(
                    repository = ShoppingRepository(db),
                    currentUserId = user?.uid ?: "guest_user",
                    localStore = localStore,
                    isGuestMode = isGuestMode
                )
            }
        }
    )

    ShoppingHomeScreen(
        viewModel = shoppingViewModel,
        openPriceMonitorSignal = openPriceMonitorSignal,
        onConsumedOpenPriceMonitor = onConsumedOpenPriceMonitor,
        openReceiptScanSignal = openReceiptScanSignal,
        onConsumedOpenReceiptScan = onConsumedOpenReceiptScan,
        openCouponsSignal = openCouponsSignal,
        onConsumedOpenCoupons = onConsumedOpenCoupons,
        onSignOut = {
            if (currentUser != null) {
                signOut(
                    context = context,
                    credentialManager = credentialManager,
                    onSignOutComplete = {
                        currentUser = null
                    },
                    scope = coroutineScope
                )
            }
        }
    )
}
