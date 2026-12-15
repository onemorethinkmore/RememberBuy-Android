package com.example

import android.content.Intent
import android.content.res.Configuration
import android.os.Bundle
import android.util.TypedValue
import android.view.Gravity
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.data.model.ScannedReceipt
import com.example.data.model.StoreTag
import com.example.data.repository.LocalShoppingStorage
import com.example.data.repository.ReceiptStore
import com.example.ui.screens.ExpenseStatsPage
import com.example.ui.theme.AppThemeMode
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.theme.ThemeSettings
import com.example.util.CategoryCatalog

/**
 * v54.43：每月開支統計改為浮動細視窗（Wong 2026-12-10 澄清）。
 *
 * v54.42 係獨立新視窗，但係全屏 Activity；Wong 話要浮動細視窗，後面主頁
 * 見得到。所以呢個 Activity 用浮動主題（Theme.MyApplication.ExpenseStatsFloating，
 * windowIsFloating＋半透明遮罩），視窗大細由 applyFloatingWindowSize() 計：
 * 直向闊 92%／高 84%，橫向闊 72%／高 88%（闊最多 600dp），置中；轉向會
 * 重新計大細（onConfigurationChanged）。撳返回、關閉、系統返回掣，或者撳
 * 視窗外面（setFinishOnTouchOutside），都 finish() 返主頁。
 *
 * 開支內容同 v54.29／v54.42 一樣：本地 ReceiptStore（filesDir/receipts/），
 * 唔經 Firestore，冇分類拆分。空狀態嗰個「掃收據」掣：返主頁並開收據掃描
 * （經 MainActivity 嘅 EXTRA_OPEN_RECEIPT_SCAN），因為掃描流程喺主頁。
 * 外觀（暗黑模式＋主色）同語言同主頁一樣，由本地設定讀返；內容本身可以
 * 捲動，所以橫向矮屏都睇得晒。
 */
class ExpenseStatsActivity : ComponentActivity() {

    companion object {
        /** 叫 MainActivity 開收據掃描（由開支統計空狀態嗰個掃收據掣用）。 */
        const val EXTRA_OPEN_RECEIPT_SCAN = "extra_open_receipt_scan"
    }

    private var receipts by mutableStateOf<List<ScannedReceipt>>(emptyList())
    // v54.65：新增開支商店／分類跟返 app 內清單，管理頁改動即刻寫返本地儲存
    private var storeTags by mutableStateOf<List<StoreTag>>(StoreTag.DEFAULTS)
    private var customCategories by mutableStateOf<List<String>>(emptyList())
    private var customCategoryIcons by mutableStateOf<Map<String, String>>(emptyMap())

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // 外觀設定同 MainActivity 一樣：由本地讀返模式＋主色
        runCatching {
            val store = LocalShoppingStorage(applicationContext)
            ThemeSettings.mode = runCatching {
                AppThemeMode.valueOf(store.loadThemeModeName())
            }.getOrDefault(AppThemeMode.SYSTEM)
            ThemeSettings.accent = Color(store.loadAccentColorArgb())
        }
        receipts = runCatching { ReceiptStore(applicationContext).loadRecords() }.getOrDefault(emptyList())
        reloadStoresAndCategories()
        // 浮動視窗唔用 enableEdgeToEdge：視窗唔會畫到系統列下面，狀態列／導覽列
        // 維持系統預設，喺變暗咗嘅主頁上面先睇得清楚。
        setContent {
            MyApplicationTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.background
                ) {
                    val lang = runCatching {
                        LocalShoppingStorage(applicationContext).loadLanguage()
                    }.getOrDefault(com.example.util.AppLanguage.ZH)
                    ExpenseStatsPage(
                        receipts = receipts,
                        lang = lang,
                        onScanReceipt = {
                            // 返主頁並開收據掃描：MainActivity 已經喺下面，
                            // CLEAR_TOP + SINGLE_TOP 會將佢帶返前面並經 onNewIntent 收到 extra。
                            val intent = Intent(this, MainActivity::class.java).apply {
                                flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
                                putExtra(EXTRA_OPEN_RECEIPT_SCAN, true)
                            }
                            startActivity(intent)
                            finish()
                        },
                        // v54.46：收據修改即刻寫返 ReceiptStore 並更新 state，
                        // 統計（總額／柱圖／超市比例）即刻重新計。
                        onSaveReceipt = { updated ->
                            val before = receipts
                            val saved = runCatching {
                                ReceiptStore(applicationContext).saveRecord(updated)
                            }.getOrDefault(false)
                            if (saved) {
                                // v54.64：新增手動開支都經呢度（id 未存在就加入列表頭），
                                // 之後預算門檻檢查同改收據一樣（手動跨門檻都通知）。
                                receipts = if (receipts.any { it.id == updated.id }) {
                                    receipts.map { if (it.id == updated.id) updated else it }
                                } else {
                                    listOf(updated) + receipts
                                }
                                // v54.58：改完收據跨過每月預算門檻都提醒（去重）
                                runCatching {
                                    com.example.notifications.BudgetNotifier
                                        .checkAfterReceiptChange(
                                            applicationContext, before, receipts, lang
                                        )
                                }
                            }
                        },
                        onDeleteReceipt = { target ->
                            runCatching { ReceiptStore(applicationContext).deleteRecord(target.id) }
                            receipts = receipts.filterNot { it.id == target.id }
                        },
                        storeTags = storeTags,
                        customCategories = customCategories,
                        customCategoryIcons = customCategoryIcons,
                        onAddStore = { name, color ->
                            val trimmed = name.trim()
                            if (trimmed.isNotBlank() && storeTags.none { it.name == trimmed }) {
                                storeTags = storeTags + StoreTag(name = trimmed, colorHex = color)
                                runCatching {
                                    LocalShoppingStorage(applicationContext).saveStoreTags(storeTags)
                                }
                            }
                        },
                        onUpdateStore = { oldName, newName, color ->
                            val trimmed = newName.trim()
                            if (trimmed.isNotBlank() &&
                                (trimmed == oldName || storeTags.none { it.name == trimmed })
                            ) {
                                storeTags = storeTags.map {
                                    if (it.name == oldName) StoreTag(name = trimmed, colorHex = color) else it
                                }
                                runCatching {
                                    LocalShoppingStorage(applicationContext).saveStoreTags(storeTags)
                                }
                            }
                        },
                        onDeleteStore = { name ->
                            storeTags = storeTags.filterNot { it.name == name }
                            runCatching {
                                LocalShoppingStorage(applicationContext).saveStoreTags(storeTags)
                            }
                        },
                        onAddCategory = { rawName, iconKey ->
                            val clean = rawName.trim().take(20)
                            when {
                                clean.isBlank() -> Result.failure(
                                    IllegalArgumentException("分類名稱不能為空")
                                )
                                clean == "全部" || clean.equals("All", ignoreCase = true) ||
                                    CategoryCatalog.isBuiltInCategory(clean) -> Result.failure(
                                    IllegalArgumentException("「$clean」為系統預設分類")
                                )
                                customCategories.any { it.equals(clean, ignoreCase = true) } ->
                                    Result.failure(IllegalArgumentException("「$clean」分類已存在"))
                                else -> {
                                    val resolvedIcon = if (CategoryCatalog.isValidIconKey(iconKey)) {
                                        iconKey
                                    } else {
                                        CategoryCatalog.DEFAULT_CUSTOM_ICON_KEY
                                    }
                                    customCategories = customCategories + clean
                                    customCategoryIcons = customCategoryIcons + (clean to resolvedIcon)
                                    CategoryCatalog.syncCustomIcons(customCategoryIcons)
                                    runCatching {
                                        val storage = LocalShoppingStorage(applicationContext)
                                        storage.saveCustomCategories(customCategories)
                                        storage.saveCustomCategoryIcons(customCategoryIcons)
                                    }
                                    Result.success(clean)
                                }
                            }
                        },
                        onUpdateCategoryIcon = { categoryName, iconKey ->
                            if (CategoryCatalog.isValidIconKey(iconKey)) {
                                customCategoryIcons = customCategoryIcons + (categoryName to iconKey)
                                CategoryCatalog.syncCustomIcons(customCategoryIcons)
                                runCatching {
                                    LocalShoppingStorage(applicationContext)
                                        .saveCustomCategoryIcons(customCategoryIcons)
                                }
                            }
                        },
                        onDeleteCategory = { categoryName ->
                            customCategories = customCategories.filterNot { it == categoryName }
                            customCategoryIcons = customCategoryIcons - categoryName
                            CategoryCatalog.syncCustomIcons(customCategoryIcons)
                            runCatching {
                                val storage = LocalShoppingStorage(applicationContext)
                                storage.saveCustomCategories(customCategories)
                                storage.saveCustomCategoryIcons(customCategoryIcons)
                            }
                        },
                        onClose = { finish() }
                    )
                }
            }
        }
        // 浮動視窗：撳外面就關閉返主頁；大細喺呢度計（浮動主題先至受 setLayout 控制）。
        setFinishOnTouchOutside(true)
        applyFloatingWindowSize()
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        // 直／橫向切換要重新計視窗大細，否則會留住轉向之前嘅闊高。
        applyFloatingWindowSize()
    }

    /**
     * 浮動視窗大細：直向闊 92%／高 84%，橫向闊 72%／高 88%（闊上限 600dp，
     * 平板／大屏唔會拉到太闊），置中，四邊留空位，後面主頁見得到。
     */
    private fun applyFloatingWindowSize() {
        val window = window ?: return
        val metrics = resources.displayMetrics
        val isLandscape =
            resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
        val widthFraction = if (isLandscape) 0.72f else 0.92f
        val heightFraction = if (isLandscape) 0.88f else 0.84f
        val maxWidthPx = TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_DIP, 600f, metrics
        ).toInt()
        val width = minOf((metrics.widthPixels * widthFraction).toInt(), maxWidthPx)
        val height = (metrics.heightPixels * heightFraction).toInt()
        window.setLayout(width, height)
        window.setGravity(Gravity.CENTER)
        window.setDimAmount(0.55f)
    }

    override fun onResume() {
        super.onResume()
        // 每次返嚟呢個視窗都重讀收據（例如掃完收據之後再入嚟，數字係最新嘅）
        receipts = runCatching { ReceiptStore(applicationContext).loadRecords() }.getOrDefault(emptyList())
        reloadStoresAndCategories()
    }

    /** v54.65：由本地儲存重讀商店／自訂分類（同主頁 ViewModel 同一份數據）。 */
    private fun reloadStoresAndCategories() {
        runCatching {
            val storage = LocalShoppingStorage(applicationContext)
            storeTags = storage.loadStoreTags() ?: StoreTag.DEFAULTS
            customCategories = storage.loadCustomCategories()
            customCategoryIcons = storage.loadCustomCategoryIcons()
            CategoryCatalog.syncCustomIcons(customCategoryIcons)
        }
    }
}
