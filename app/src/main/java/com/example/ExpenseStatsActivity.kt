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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import com.example.data.model.ScannedReceipt
import com.example.data.repository.LocalShoppingStorage
import com.example.data.repository.ReceiptStore
import com.example.ui.screens.ExpenseStatsPage
import com.example.ui.theme.AppThemeMode
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.theme.ThemeSettings

/**
 * v54.42：每月開支統計改為獨立新視窗（Wong 2026-12-10 更正）。
 *
 * v54.41 將開支統計做成冚住主頁 Scaffold 嘅全屏 overlay（底欄＋FAB 都唔見），
 * Wong 話唔要全屏，要開新視窗。所以呢度係一個獨立 Activity：自己嘅視窗、
 * 自己嘅頂欄（ExpenseStatsPage 本身已有返回＋標題＋關閉），返回／關閉就
 * finish() 返主頁；主頁底欄＋FAB 喺下面原封不動。
 *
 * 開支數據同 v54.29 一樣：本地 ReceiptStore（filesDir/receipts/），唔經 Firestore，
 * 冇分類拆分。空狀態嗰個「掃收據」掣：返主頁並開收據掃描（經 MainActivity
 * 嘅 EXTRA_OPEN_RECEIPT_SCAN），因為掃描流程喺主頁。
 */
class ExpenseStatsActivity : ComponentActivity() {

    companion object {
        /** 叫 MainActivity 開收據掃描（由開支統計空狀態嗰個掃收據掣用）。 */
        const val EXTRA_OPEN_RECEIPT_SCAN = "extra_open_receipt_scan"
    }

    private var receipts by mutableStateOf<List<ScannedReceipt>>(emptyList())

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
                        onClose = { finish() }
                    )
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        // 每次返嚟呢個視窗都重讀收據（例如掃完收據之後再入嚟，數字係最新嘅）
        receipts = runCatching { ReceiptStore(applicationContext).loadRecords() }.getOrDefault(emptyList())
    }
}
