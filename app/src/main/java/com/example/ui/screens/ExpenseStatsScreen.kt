package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.ScannedReceipt
import com.example.data.model.StoreTag
import com.example.data.repository.MonthlyBudgetLogic
import com.example.data.repository.MonthlyBudgetStore
import com.example.ui.dialogs.CustomCategoryDialog
import com.example.ui.dialogs.DarkCalendarDatePickerDialog
import com.example.ui.dialogs.StoreManagerDialog
import com.example.ui.theme.CoralCTA
import com.example.ui.theme.CloseCancelButtonBg
import com.example.ui.theme.DarkCardSurface
import com.example.ui.theme.DarkEspressoBg
import com.example.ui.theme.DarkWarmBorder
import com.example.ui.theme.OnCloseCancelButton
import com.example.ui.theme.EmptyIconBg
import com.example.ui.theme.LucideIcons
import com.example.ui.theme.OceanBlueSolid
import com.example.ui.theme.OnCoralCTA
import com.example.ui.theme.PlumSolid
import com.example.ui.theme.categoryColorScheme
import com.example.ui.theme.WarmIvoryText
import com.example.ui.theme.WarmMutedHint
import com.example.ui.theme.WarmSandSubtext
import com.example.ui.theme.techoCardStyle
import com.example.util.AppLanguage
import com.example.util.CategoryCatalog
import com.example.util.Strings
import java.util.Calendar
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * v54.29 每月開支統計（Wong 揀嘅新功能 1/4）。
 *
 * 入口係現有頂欄 icon 行（導覽列）入面新增嘅柱圖 icon（收據掃描隔籬，
 * Wong 2026-12-09 更正：唔加新導覽列）；之後訂閱／會員卡 icon 都加喺嗰行。
 *
 * 開支數據嚟自本地收據記錄（ReceiptStore，filesDir/receipts/，唔經 Firestore）：
 * 每張收據有店名、日期（YYYY-MM-DD，睇唔到就用儲存時間）、總額。
 * 收據行冇分類資料，所以唔做分類拆分，只做每月總額＋超市比例，唔作數。
 */

private val ParknShopBlue = Color(0xFF005EB8)
private val WellcomeRed = Color(0xFFE31837)
private val OtherStoreGray = Color(0xFF8B94A1)

// ---------- 開支統計（純計算，方便測試） ----------

data class MonthExpense(
    val year: Int,
    val month: Int, // 1-12
    val total: Double,
    val receiptCount: Int
)

data class ExpenseSummary(
    val months: List<MonthExpense>, // 由舊到新，最後一個係今個月
    val thisMonthTotal: Double,
    val lastMonthTotal: Double,
    val wellcomeTotal: Double,
    val parknShopTotal: Double,
    val otherStoreTotal: Double,
    val countedReceipts: Int,
    val skippedReceipts: Int, // 冇總額、計唔到嘅收據
    // v54.64：今個月總額拆分（月結 = 收據 + 手動，兩個加埋等於 thisMonthTotal）
    val thisMonthReceiptTotal: Double = 0.0,
    val thisMonthManualTotal: Double = 0.0,
    val countedManualEntries: Int = 0
)

/** 收據所屬月份：優先用收據日期，冇日期就用儲存時間。 */
fun receiptYearMonth(receipt: ScannedReceipt): Pair<Int, Int>? {
    val parts = receipt.dateText.trim().split("-")
    if (parts.size == 3) {
        val y = parts[0].toIntOrNull()
        val m = parts[1].toIntOrNull()
        if (y != null && m != null && y in 2000..2100 && m in 1..12) return y to m
    }
    if (receipt.createdAtMillis > 0L) {
        val cal = Calendar.getInstance()
        cal.timeInMillis = receipt.createdAtMillis
        return cal.get(Calendar.YEAR) to (cal.get(Calendar.MONTH) + 1)
    }
    return null
}

enum class ExpenseStore { WELLCOME, PARKNSHOP, OTHER }

fun expenseStoreOf(storeName: String): ExpenseStore {
    val name = storeName.lowercase()
    return when {
        name.contains("惠康") || name.contains("wellcome") -> ExpenseStore.WELLCOME
        name.contains("百佳") || name.contains("parknshop") || name.contains("park'n shop") ||
            name.contains("taste") || name.contains("fusion") -> ExpenseStore.PARKNSHOP
        else -> ExpenseStore.OTHER
    }
}

/**
 * 最近 [monthCount] 個月（包今個月）嘅開支。超市比例只計今個月，
 * 同 demo 一致；冇總額嘅收據唔計入，數目另外報。
 */
fun summarizeExpenses(
    receipts: List<ScannedReceipt>,
    monthCount: Int = 6,
    nowMillis: Long = System.currentTimeMillis()
): ExpenseSummary {
    val cal = Calendar.getInstance()
    cal.timeInMillis = nowMillis
    val curYear = cal.get(Calendar.YEAR)
    val curMonth = cal.get(Calendar.MONTH) + 1

    val monthKeys = (monthCount - 1 downTo 0).map { back ->
        var y = curYear
        var m = curMonth - back
        while (m <= 0) {
            m += 12
            y -= 1
        }
        y to m
    }
    val totals = monthKeys.associateWith { 0.0 }.toMutableMap()
    val counts = monthKeys.associateWith { 0 }.toMutableMap()
    var wellcome = 0.0
    var parknShop = 0.0
    var other = 0.0
    var counted = 0
    var skipped = 0
    var countedManual = 0
    var thisMonthReceipt = 0.0
    var thisMonthManual = 0.0

    for (receipt in receipts) {
        val total = receipt.displayTotal()
        val ym = receiptYearMonth(receipt)
        if (total == null || total <= 0.0 || ym == null) {
            skipped++
            continue
        }
        if (ym !in totals) continue // 超出顯示範圍嘅舊收據唔計，亦唔當 skipped
        totals[ym] = totals.getValue(ym) + total
        counts[ym] = counts.getValue(ym) + 1
        if (receipt.isManual) countedManual++ else counted++
        if (ym.first == curYear && ym.second == curMonth) {
            // v54.64：月結拆分，收據同手動分開計、加埋係月結總數
            if (receipt.isManual) thisMonthManual += total else thisMonthReceipt += total
            when (expenseStoreOf(receipt.storeName)) {
                ExpenseStore.WELLCOME -> wellcome += total
                ExpenseStore.PARKNSHOP -> parknShop += total
                ExpenseStore.OTHER -> other += total
            }
        }
    }

    val months = monthKeys.map { (y, m) ->
        MonthExpense(y, m, totals.getValue(y to m), counts.getValue(y to m))
    }
    return ExpenseSummary(
        months = months,
        thisMonthTotal = months.lastOrNull()?.total ?: 0.0,
        lastMonthTotal = months.getOrNull(months.size - 2)?.total ?: 0.0,
        wellcomeTotal = wellcome,
        parknShopTotal = parknShop,
        otherStoreTotal = other,
        countedReceipts = counted,
        skippedReceipts = skipped,
        thisMonthReceiptTotal = thisMonthReceipt,
        thisMonthManualTotal = thisMonthManual,
        countedManualEntries = countedManual
    )
}


// ---------- v54.59 開支分類統計 ----------

/** 一個分類喺今個月嘅開支；[category] 空字串 = 未分類（舊收據冇分類）。 */
data class CategoryExpense(
    val category: String,
    val total: Double,
    val receiptCount: Int
)

/**
 * 今個月按收據分類拆分開支（同超市比例同一口徑：只計今個月、有總額嘅收據）。
 * 未分類（category 空白）誠實咁自成一類，唔會撥入其他分類；按金額由大到小排。
 */
fun summarizeCategoryExpenses(
    receipts: List<ScannedReceipt>,
    nowMillis: Long = System.currentTimeMillis()
): List<CategoryExpense> {
    val cal = Calendar.getInstance()
    cal.timeInMillis = nowMillis
    val curYear = cal.get(Calendar.YEAR)
    val curMonth = cal.get(Calendar.MONTH) + 1
    val totals = mutableMapOf<String, Double>()
    val counts = mutableMapOf<String, Int>()
    for (receipt in receipts) {
        val total = receipt.displayTotal()
        val ym = receiptYearMonth(receipt)
        if (total == null || total <= 0.0 || ym == null) continue
        if (ym.first != curYear || ym.second != curMonth) continue
        val key = receipt.category.trim()
        totals[key] = (totals[key] ?: 0.0) + total
        counts[key] = (counts[key] ?: 0) + 1
    }
    return totals.entries
        .map { (category, total) -> CategoryExpense(category, total, counts[category] ?: 0) }
        .sortedWith(compareByDescending<CategoryExpense> { it.total }.thenBy { it.category })
}

/** 分類固定色（快選分類各自一隻色，圖例同圓餅一致）；自訂分類按次序輪住用色盤。 */
private fun categoryExpenseColor(category: String, index: Int): Color = when (category) {
    "食品雜貨", "Groceries" -> Color(0xFF18B26B)
    "日用品", "Household" -> Color(0xFF1F8FEB)
    "個人護理", "Personal care" -> Color(0xFFEC759F)
    "藥品", "Medicine" -> Color(0xFFF08A17)
    "其他", "Other" -> Color(0xFF8B5CF6)
    "" -> Color(0xFF8B94A1) // 未分類：灰
    else -> listOf(
        Color(0xFF00A0B0), Color(0xFFE84C8E), Color(0xFF5B8C00),
        Color(0xFFB7791F), Color(0xFF005BAC), Color(0xFFC8102E)
    )[index % 6]
}

private fun moneyText(amount: Double): String =
    if (amount == amount.roundToInt().toDouble()) "$${amount.roundToInt()}"
    else "$${String.format(java.util.Locale.US, "%.1f", amount)}"

// ---------- v54.46 收據記錄修改（金額／日期／商戶／分類／刪除） ----------

/** 金額輸入驗證：一定要係有限、大過 0 嘅數字，否則 null。 */
fun parseReceiptAmount(text: String): Double? {
    val value = text.trim().toDoubleOrNull() ?: return null
    return if (value.isFinite() && value > 0.0) value else null
}

/** 金額填入編輯框用嘅純數字（唔帶 $ 號）：整數唔寫小數點。 */
fun formatAmountInput(total: Double?): String {
    if (total == null) return ""
    return if (total == total.roundToInt().toDouble()) total.roundToInt().toString()
    else String.format(java.util.Locale.US, "%.2f", total)
}

private val receiptDateFormat =
    java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US)

/** 收據日期 YYYY-MM-DD 轉 Date（日期選擇器初始值用）；解唔到就用儲存時間，冇就今日。 */
fun receiptDateOrFallback(receipt: ScannedReceipt): java.util.Date {
    if (receipt.dateText.isNotBlank()) {
        runCatching { receiptDateFormat.parse(receipt.dateText) }?.getOrNull()?.let { return it }
    }
    return if (receipt.createdAtMillis > 0L) java.util.Date(receipt.createdAtMillis)
    else java.util.Date()
}

/** 收據行顯示嘅短日期（MM-DD）：優先用收據日期，否則用儲存時間。 */
fun receiptShortDate(receipt: ScannedReceipt): String {
    val dateText = receipt.dateText.trim()
    if (dateText.length >= 10 && dateText[4] == '-' && dateText[7] == '-') return dateText.substring(5, 10)
    if (receipt.createdAtMillis > 0L) {
        return java.text.SimpleDateFormat("MM-dd", java.util.Locale.US)
            .format(java.util.Date(receipt.createdAtMillis))
    }
    return ""
}

data class ReceiptMonthGroup(
    val year: Int,
    val month: Int, // 1-12
    val receipts: List<ScannedReceipt>
)

/**
 * 同統計圖一樣嘅最近 [monthCount] 個月範圍內嘅收據，按月分組（由新到舊），
 * 每組入面按日期由新到舊。超出範圍嘅舊收據唔列出嚟（收據記錄頁先睇得晒）。
 */
fun groupReceiptsByMonth(
    receipts: List<ScannedReceipt>,
    monthCount: Int = 6,
    nowMillis: Long = System.currentTimeMillis()
): List<ReceiptMonthGroup> {
    val cal = Calendar.getInstance()
    cal.timeInMillis = nowMillis
    val curYear = cal.get(Calendar.YEAR)
    val curMonth = cal.get(Calendar.MONTH) + 1
    val monthKeys = (0 until monthCount).map { back ->
        var y = curYear
        var m = curMonth - back
        while (m <= 0) {
            m += 12
            y -= 1
        }
        y to m
    }.toSet()
    return monthKeys.mapNotNull { (y, m) ->
        val inMonth = receipts.filter { receiptYearMonth(it) == (y to m) }
            .sortedWith(
                compareByDescending<ScannedReceipt> { it.dateText }
                    .thenByDescending { it.createdAtMillis }
            )
        if (inMonth.isEmpty()) null else ReceiptMonthGroup(y, m, inMonth)
    }
}

@Composable
fun ExpenseStatsContent(
    receipts: List<ScannedReceipt>,
    lang: AppLanguage,
    onScanReceipt: () -> Unit,
    onSaveReceipt: (ScannedReceipt) -> Unit = {},
    onDeleteReceipt: (ScannedReceipt) -> Unit = {},
    // v54.65：新增開支商店／分類跟返 app 內清單（全部商店／全部種類），
    // 新增商店／分類掣開返管理頁，改完即刻反映（state 由 Activity 持有）
    storeTags: List<StoreTag> = emptyList(),
    customCategories: List<String> = emptyList(),
    customCategoryIcons: Map<String, String> = emptyMap(),
    onAddStore: (String, String) -> Unit = { _, _ -> },
    onUpdateStore: (String, String, String) -> Unit = { _, _, _ -> },
    onDeleteStore: (String) -> Unit = {},
    onAddCategory: (String, String) -> Result<String> = { name, _ -> Result.success(name) },
    onUpdateCategoryIcon: (String, String) -> Unit = { _, _ -> },
    onDeleteCategory: (String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val summary = remember(receipts) { summarizeExpenses(receipts) }
    // v54.64：得手動開支、冇收據都顯示統計（唔好跌入空狀態）
    val hasData = summary.countedReceipts > 0 || summary.countedManualEntries > 0
    var editingReceipt by remember { mutableStateOf<ScannedReceipt?>(null) }
    var deletingReceipt by remember { mutableStateOf<ScannedReceipt?>(null) }
    var addingManual by remember { mutableStateOf(false) }
    var editingManual by remember { mutableStateOf<ScannedReceipt?>(null) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp)
            .testTag("expense_stats_page"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // v54.58 每月預算上限（未設定就只顯示設定入口，唔阻住下面統計）
        MonthlyBudgetCard(spentThisMonth = summary.thisMonthTotal, lang = lang)

        // v54.64 新增開支入口：預算卡下面，空狀態都見到
        // （未有收據都可以先手動入第一筆，計入月結總數）
        // v54.66：隔籬加「掃描單據」掣（Wong 要求），撳落去閂統計視窗
        // 返主頁開收據掃描選擇器（用返空狀態嗰條 EXTRA_OPEN_RECEIPT_SCAN 路）。
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Button(
                onClick = { addingManual = true },
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(
                    containerColor = CoralCTA,
                    contentColor = OnCoralCTA
                ),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                modifier = Modifier.weight(1f).testTag("expense_add_manual_btn")
            ) {
                Icon(LucideIcons.Plus, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(text = Strings.expenseAddManualBtn(lang), fontWeight = FontWeight.Bold)
            }
            Button(
                onClick = onScanReceipt,
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(
                    containerColor = OceanBlueSolid,
                    contentColor = Color.White
                ),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                modifier = Modifier.weight(1f).testTag("expense_scan_bill_btn")
            ) {
                Icon(LucideIcons.Camera, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(text = Strings.expenseScanBillBtn(lang), fontWeight = FontWeight.Bold)
            }
        }

        if (!hasData) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .techoCardStyle(
                        cornerRadius = 18.dp,
                        elevation = 4.dp,
                        containerColor = DarkCardSurface.copy(alpha = 0.96f),
                        borderColor = DarkWarmBorder
                    )
                    .padding(horizontal = 20.dp, vertical = 28.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .clip(CircleShape)
                            .background(EmptyIconBg),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = LucideIcons.Receipt,
                            contentDescription = null,
                            tint = WarmMutedHint,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                    Text(
                        text = Strings.expenseEmptyTitle(lang),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = WarmIvoryText,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = Strings.expenseEmptyHint(lang),
                        style = MaterialTheme.typography.bodyMedium,
                        color = WarmSandSubtext,
                        textAlign = TextAlign.Center
                    )
                    Button(
                        onClick = onScanReceipt,
                        shape = RoundedCornerShape(50),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = CoralCTA,
                            contentColor = OnCoralCTA
                        ),
                        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 8.dp),
                        modifier = Modifier.testTag("expense_empty_scan_btn")
                    ) {
                        Icon(LucideIcons.Camera, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = Strings.expenseScanReceiptBtn(lang),
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
            // v54.64：空狀態撳「新增開支」都要開到對話框（唔好俾 return 截住）
            if (addingManual) {
                ManualExpenseDialog(
                    existing = null,
                    lang = lang,
                    storeTags = storeTags,
                    customCategories = customCategories,
                    customCategoryIcons = customCategoryIcons,
                    onAddStore = onAddStore,
                    onUpdateStore = onUpdateStore,
                    onDeleteStore = onDeleteStore,
                    onAddCategory = onAddCategory,
                    onUpdateCategoryIcon = onUpdateCategoryIcon,
                    onDeleteCategory = onDeleteCategory,
                    onDismiss = { addingManual = false },
                    onSave = { entry ->
                        onSaveReceipt(entry)
                        addingManual = false
                    }
                )
            }
            return@Column
        }

        // 今個月總額 + 同上月比較
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .techoCardStyle(
                    cornerRadius = 18.dp,
                    elevation = 4.dp,
                    containerColor = DarkCardSurface.copy(alpha = 0.96f),
                    borderColor = DarkWarmBorder
                )
                .padding(horizontal = 18.dp, vertical = 16.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                val thisMonth = summary.months.last()
                Text(
                    text = Strings.expenseThisMonthLabel(thisMonth.month, lang),
                    style = MaterialTheme.typography.bodyMedium,
                    color = WarmSandSubtext
                )
                Text(
                    text = moneyText(summary.thisMonthTotal),
                    style = MaterialTheme.typography.headlineLarge.copy(fontWeight = FontWeight.Bold),
                    color = WellcomeRed
                )
                val diffText = when {
                    summary.lastMonthTotal <= 0.0 -> Strings.expenseNoLastMonth(lang)
                    else -> {
                        val pct = ((summary.thisMonthTotal - summary.lastMonthTotal) /
                            summary.lastMonthTotal * 100).roundToInt()
                        when {
                            pct > 0 -> Strings.expenseVsLastMonthUp(pct, lang)
                            pct < 0 -> Strings.expenseVsLastMonthDown(abs(pct), lang)
                            else -> Strings.expenseVsLastMonthSame(lang)
                        }
                    }
                }
                // v54.64：月結拆分（有手動開支先顯示，收據＋手動＝上面總數）
                if (summary.thisMonthManualTotal > 0) {
                    Text(
                        text = Strings.expenseManualSplit(
                            lang,
                            moneyText(summary.thisMonthReceiptTotal).removePrefix("$"),
                            moneyText(summary.thisMonthManualTotal).removePrefix("$")
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                        color = WarmSandSubtext,
                        modifier = Modifier.testTag("expense_manual_split")
                    )
                }
                Text(
                    text = diffText,
                    style = MaterialTheme.typography.bodyMedium,
                    color = WarmSandSubtext
                )
            }
        }

        // 每月柱圖（最近 6 個月，今個月紅色）
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .techoCardStyle(
                    cornerRadius = 18.dp,
                    elevation = 4.dp,
                    containerColor = DarkCardSurface.copy(alpha = 0.96f),
                    borderColor = DarkWarmBorder
                )
                .padding(horizontal = 18.dp, vertical = 16.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = Strings.expenseMonthlyChartTitle(lang),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = WarmIvoryText
                )
                val maxTotal = summary.months.maxOfOrNull { it.total }?.takeIf { it > 0 } ?: 1.0
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.Bottom
                ) {
                    summary.months.forEachIndexed { index, month ->
                        val isCurrent = index == summary.months.lastIndex
                        Column(
                            modifier = Modifier.weight(1f),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = if (month.total > 0) moneyText(month.total) else "",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = if (isCurrent) WellcomeRed else WarmSandSubtext,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            val barHeight = (120f * (month.total / maxTotal).toFloat())
                                .coerceAtLeast(if (month.total > 0) 6f else 2f)
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(barHeight.dp)
                                    .clip(RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp))
                                    .background(if (isCurrent) WellcomeRed else ParknShopBlue)
                            )
                            Text(
                                text = Strings.expenseMonthLabel(month.month, lang),
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Normal
                                ),
                                color = if (isCurrent) WarmIvoryText else WarmSandSubtext,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }

        // 今個月超市比例
        if (summary.thisMonthTotal > 0) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .techoCardStyle(
                        cornerRadius = 18.dp,
                        elevation = 4.dp,
                        containerColor = DarkCardSurface.copy(alpha = 0.96f),
                        borderColor = DarkWarmBorder
                    )
                    .padding(horizontal = 18.dp, vertical = 16.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = Strings.expenseStoreShareTitle(lang),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = WarmIvoryText
                    )
                    val shares = listOf(
                        Triple(Strings.expenseStoreWellcome(lang), summary.wellcomeTotal, WellcomeRed),
                        Triple(Strings.expenseStoreParknShop(lang), summary.parknShopTotal, ParknShopBlue),
                        Triple(Strings.expenseStoreOther(lang), summary.otherStoreTotal, OtherStoreGray)
                    ).filter { it.second > 0 }
                    // 比例條
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(14.dp)
                            .clip(RoundedCornerShape(50))
                    ) {
                        shares.forEach { (_, amount, color) ->
                            Box(
                                modifier = Modifier
                                    .weight((amount / summary.thisMonthTotal).toFloat().coerceAtLeast(0.01f))
                                    .fillMaxSize()
                                    .background(color)
                            )
                        }
                    }
                    shares.forEach { (label, amount, color) ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .clip(CircleShape)
                                    .background(color)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = label,
                                style = MaterialTheme.typography.bodyMedium,
                                color = WarmIvoryText,
                                modifier = Modifier.weight(1f)
                            )
                            val pct = (amount / summary.thisMonthTotal * 100).roundToInt()
                            Text(
                                text = "${moneyText(amount)} · $pct%",
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                color = WarmIvoryText
                            )
                        }
                    }
                }
            }
        }


        // v54.59 今個月開支分類（圓餅圖＋圖例；未分類自成一格）
        val categoryExpenses = remember(receipts) { summarizeCategoryExpenses(receipts) }
        if (summary.thisMonthTotal > 0 && categoryExpenses.isNotEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .techoCardStyle(
                        cornerRadius = 18.dp,
                        elevation = 4.dp,
                        containerColor = DarkCardSurface.copy(alpha = 0.96f),
                        borderColor = DarkWarmBorder
                    )
                    .padding(horizontal = 18.dp, vertical = 16.dp)
                    .testTag("expense_category_card")
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = Strings.expenseCategoryShareTitle(lang),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = WarmIvoryText
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        // 圓餅（donut）：Compose Canvas 畫弧，中間寫今個月總額
                        Box(
                            modifier = Modifier.size(132.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val stroke = 30.dp.toPx()
                                val inset = stroke / 2f
                                val arcSize = androidx.compose.ui.geometry.Size(
                                    size.width - stroke, size.height - stroke
                                )
                                var startAngle = -90f
                                categoryExpenses.forEachIndexed { index, entry ->
                                    val sweep = (entry.total / summary.thisMonthTotal * 360.0)
                                        .toFloat().coerceAtLeast(1.5f)
                                    drawArc(
                                        color = categoryExpenseColor(entry.category, index),
                                        startAngle = startAngle,
                                        sweepAngle = sweep,
                                        useCenter = false,
                                        topLeft = androidx.compose.ui.geometry.Offset(inset, inset),
                                        size = arcSize,
                                        style = Stroke(width = stroke, cap = StrokeCap.Butt)
                                    )
                                    startAngle += sweep
                                }
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = moneyText(summary.thisMonthTotal),
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = WarmIvoryText
                                )
                                Text(
                                    text = Strings.expenseThisMonthLabel(summary.months.last().month, lang),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = WarmSandSubtext
                                )
                            }
                        }
                        // 圖例：分類名＋金額＋百分比（金額由大到小）
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            categoryExpenses.forEachIndexed { index, entry ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(10.dp)
                                            .clip(CircleShape)
                                            .background(categoryExpenseColor(entry.category, index))
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = entry.category.ifBlank { Strings.expenseReceiptNoCategory(lang) },
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = WarmIvoryText,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    val pct = (entry.total / summary.thisMonthTotal * 100).roundToInt()
                                    Text(
                                        text = "${moneyText(entry.total)} · $pct%",
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                        color = WarmIvoryText
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // v54.46 收據記錄：最近 6 個月嘅收據，撳鉛筆改（金額／日期／商戶／分類），
        // 撳垃圾桶刪除；改完／刪完即刻重新統計（上面總額、柱圖、超市比例）。
        val monthGroups = remember(receipts) { groupReceiptsByMonth(receipts) }
        if (monthGroups.isNotEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .techoCardStyle(
                        cornerRadius = 18.dp,
                        elevation = 4.dp,
                        containerColor = DarkCardSurface.copy(alpha = 0.96f),
                        borderColor = DarkWarmBorder
                    )
                    .padding(horizontal = 18.dp, vertical = 16.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = Strings.expenseReceiptRecordsTitle(lang),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = WarmIvoryText
                    )
                    monthGroups.forEach { group ->
                        val groupTotal = group.receipts.sumOf { it.displayTotal() ?: 0.0 }
                        val groupManualCount = group.receipts.count { it.isManual }
                        Text(
                            text = "${Strings.expenseReceiptMonthTitle(group.year, group.month, lang)} · ${moneyText(groupTotal)} · ${Strings.expenseRecordsCount(lang, group.receipts.size - groupManualCount, groupManualCount)}",
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                            color = WarmSandSubtext
                        )
                        group.receipts.forEach { receipt ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = receiptShortDate(receipt),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = WarmSandSubtext
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    // v54.64：手動項顯示商品名＋「手動」標記，收據照舊顯示商戶
                                    Text(
                                        text = if (receipt.isManual) {
                                            receipt.itemName.ifBlank { Strings.expenseManualMarker(lang) }
                                        } else {
                                            receipt.storeName.ifBlank { Strings.expenseStoreOther(lang) }
                                        },
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                        color = WarmIvoryText,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    val subText = if (receipt.isManual) {
                                        listOf(
                                            Strings.expenseManualMarker(lang),
                                            receipt.storeName,
                                            receipt.category
                                        ).filter { it.isNotBlank() }.joinToString(" · ")
                                    } else {
                                        receipt.category
                                    }
                                    if (subText.isNotBlank()) {
                                        Text(
                                            text = subText,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = WarmSandSubtext,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                val total = receipt.displayTotal()
                                Text(
                                    text = if (total != null) moneyText(total) else Strings.expenseReceiptNoTotal(lang),
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                    color = if (total != null) WarmIvoryText else WarmMutedHint
                                )
                                IconButton(
                                    onClick = {
                                        if (receipt.isManual) editingManual = receipt
                                        else editingReceipt = receipt
                                    },
                                    modifier = Modifier.size(36.dp).testTag("expense_edit_receipt_${receipt.id}")
                                ) {
                                    Icon(
                                        imageVector = LucideIcons.Pencil,
                                        contentDescription = Strings.expenseEditReceiptTitle(lang),
                                        tint = WarmSandSubtext,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                                IconButton(
                                    onClick = { deletingReceipt = receipt },
                                    modifier = Modifier.size(36.dp).testTag("expense_delete_receipt_${receipt.id}")
                                ) {
                                    Icon(
                                        imageVector = LucideIcons.Trash2,
                                        contentDescription = Strings.delete(lang),
                                        tint = WellcomeRed,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                            HorizontalDivider(thickness = 1.dp, color = DarkWarmBorder.copy(alpha = 0.6f))
                        }
                    }
                }
            }
        }

        Text(
            text = Strings.expenseSourceNote(
                summary.countedReceipts, summary.skippedReceipts, lang, summary.countedManualEntries
            ),
            style = MaterialTheme.typography.bodySmall,
            color = WarmMutedHint
        )
        Spacer(modifier = Modifier.height(72.dp))

        // v54.46 修改收據對話框（金額／日期／商戶／分類）
        val toEdit = editingReceipt
        if (toEdit != null) {
            EditReceiptDialog(
                receipt = toEdit,
                lang = lang,
                storeTags = storeTags,
                customCategories = customCategories,
                customCategoryIcons = customCategoryIcons,
                onAddStore = onAddStore,
                onUpdateStore = onUpdateStore,
                onDeleteStore = onDeleteStore,
                onAddCategory = onAddCategory,
                onUpdateCategoryIcon = onUpdateCategoryIcon,
                onDeleteCategory = onDeleteCategory,
                onDismiss = { editingReceipt = null },
                onSave = { updated ->
                    onSaveReceipt(updated)
                    editingReceipt = null
                }
            )
        }
        // v54.46 刪除收據確認
        val toDelete = deletingReceipt
        if (toDelete != null) {
            val deleteTotal = toDelete.displayTotal()
            AlertDialog(
                onDismissRequest = { deletingReceipt = null },
                title = {
                    Text(
                        text = if (toDelete.isManual) Strings.expenseManualDeleteTitle(lang)
                        else Strings.expenseReceiptDeleteTitle(lang),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                    )
                },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "${if (toDelete.isManual) toDelete.itemName.ifBlank { Strings.expenseManualMarker(lang) } else toDelete.storeName.ifBlank { Strings.expenseStoreOther(lang) }} · ${receiptShortDate(toDelete)} · ${if (deleteTotal != null) moneyText(deleteTotal) else Strings.expenseReceiptNoTotal(lang)}",
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold)
                        )
                        Text(
                            text = if (toDelete.isManual) Strings.expenseManualDeleteBody(lang)
                            else Strings.expenseReceiptDeleteBody(lang),
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            onDeleteReceipt(toDelete)
                            deletingReceipt = null
                        },
                        modifier = Modifier.testTag("expense_confirm_delete_receipt")
                    ) {
                        Text(text = Strings.delete(lang), color = WellcomeRed, fontWeight = FontWeight.Bold)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { deletingReceipt = null }) {
                        Text(text = Strings.close(lang))
                    }
                }
            )
        }
        // v54.64 新增／修改手動開支對話框
        if (addingManual) {
            ManualExpenseDialog(
                existing = null,
                lang = lang,
                storeTags = storeTags,
                customCategories = customCategories,
                customCategoryIcons = customCategoryIcons,
                onAddStore = onAddStore,
                onUpdateStore = onUpdateStore,
                onDeleteStore = onDeleteStore,
                onAddCategory = onAddCategory,
                onUpdateCategoryIcon = onUpdateCategoryIcon,
                onDeleteCategory = onDeleteCategory,
                onDismiss = { addingManual = false },
                onSave = { entry ->
                    onSaveReceipt(entry)
                    addingManual = false
                }
            )
        }
        val manualToEdit = editingManual
        if (manualToEdit != null) {
            ManualExpenseDialog(
                existing = manualToEdit,
                lang = lang,
                storeTags = storeTags,
                customCategories = customCategories,
                customCategoryIcons = customCategoryIcons,
                onAddStore = onAddStore,
                onUpdateStore = onUpdateStore,
                onDeleteStore = onDeleteStore,
                onAddCategory = onAddCategory,
                onUpdateCategoryIcon = onUpdateCategoryIcon,
                onDeleteCategory = onDeleteCategory,
                onDismiss = { editingManual = null },
                onSave = { entry ->
                    onSaveReceipt(entry)
                    editingManual = null
                }
            )
        }
    }
}

/**
 * v54.46 修改收據對話框：總額（必填，大過 0）／日期（日曆選擇器）／
 * 商店／分類。改完儲存會寫返 ReceiptStore，統計即刻重新計；總額會直接
 * 取代原本嘅總額（如果原本係由各行加出嚟嘅，改完就以手動總額為準）。
 *
 * v54.67（Wong 要求）：標題前加鉛筆圓底 icon；「商戶」改名「全部商店」、
 * 「分類」改名「全部分類」，攞返 app 內全部商店／全部種類清單做實色 chips
 * （跟新增開支 v54.65/v54.66 同一做法），另有「新增商店」／「新增分類」掣
 * 開管理頁、新增完自動揀返；手打欄保留，舊值（例如錢大媽、食品雜貨）
 * 唔喺清單入面都照顯示照儲存。
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EditReceiptDialog(
    receipt: ScannedReceipt,
    lang: AppLanguage,
    storeTags: List<StoreTag> = emptyList(),
    customCategories: List<String> = emptyList(),
    customCategoryIcons: Map<String, String> = emptyMap(),
    onAddStore: (String, String) -> Unit = { _, _ -> },
    onUpdateStore: (String, String, String) -> Unit = { _, _, _ -> },
    onDeleteStore: (String) -> Unit = {},
    onAddCategory: (String, String) -> Result<String> = { name, _ -> Result.success(name) },
    onUpdateCategoryIcon: (String, String) -> Unit = { _, _ -> },
    onDeleteCategory: (String) -> Unit = {},
    onDismiss: () -> Unit,
    onSave: (ScannedReceipt) -> Unit
) {
    var amountText by remember(receipt.id) { mutableStateOf(formatAmountInput(receipt.displayTotal())) }
    var dateText by remember(receipt.id) {
        mutableStateOf(
            receipt.dateText.ifBlank {
                if (receipt.createdAtMillis > 0L) receiptDateFormat.format(java.util.Date(receipt.createdAtMillis)) else ""
            }
        )
    }
    var storeText by remember(receipt.id) { mutableStateOf(receipt.storeName) }
    var categoryText by remember(receipt.id) { mutableStateOf(receipt.category) }
    var amountError by remember(receipt.id) { mutableStateOf(false) }
    var showDatePicker by remember { mutableStateOf(false) }
    // v54.67：新增商店／分類管理頁（疊喺呢個對話框上面，返嚟清單即刻更新）
    var showStoreManager by remember { mutableStateOf(false) }
    var showCategoryManager by remember { mutableStateOf(false) }

    // v54.67：商店跟返 app 內「全部商店」清單；分類跟返「全部種類」
    // （內置分類＋自訂分類），唔再用寫死嘅快選（同新增開支一致）
    val storePicks = storeTags.map { it.name }.filter { it.isNotBlank() }.distinct()
    val categoryPicks = (CategoryCatalog.ITEM_CATEGORIES + customCategories).distinct()

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            // v54.67：標題前加鉛筆圓底 icon（Wong 要求，同其他對話框一致）
            Row(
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
                        imageVector = LucideIcons.Pencil,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Text(
                    text = Strings.expenseEditReceiptTitle(lang),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                )
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // 總額
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it; amountError = false },
                    label = { Text(Strings.expenseReceiptAmountLabel(lang)) },
                    singleLine = true,
                    isError = amountError,
                    supportingText = if (amountError) {
                        { Text(Strings.expenseReceiptAmountInvalid(lang), color = WellcomeRed) }
                    } else null,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth().testTag("edit_receipt_amount")
                )
                // 日期（撳開日曆選擇器）
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { showDatePicker = true }
                        .padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = LucideIcons.Calendar,
                        contentDescription = null,
                        tint = WarmSandSubtext,
                        modifier = Modifier.size(18.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = Strings.expenseReceiptDateLabel(lang),
                            style = MaterialTheme.typography.labelSmall,
                            color = WarmSandSubtext
                        )
                        Text(
                            text = dateText.ifBlank { receiptShortDate(receipt) },
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                            color = WarmIvoryText
                        )
                    }
                }
                // 全部商店（跟返 app 內商店清單＋手打；新增商店去管理頁）
                // v54.67：分區標題「商戶」改名「全部商店」（Wong 要求）
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = Strings.expenseAllStoresSectionLabel(lang),
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = WarmIvoryText,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(
                        onClick = { showStoreManager = true },
                        modifier = Modifier.testTag("edit_receipt_add_store_btn")
                    ) {
                        Icon(LucideIcons.Plus, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = Strings.expenseAddStoreBtn(lang),
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                // v54.67：商店 chips 實色底跟返首頁品牌色（百佳藍／惠康紅等），
                // 白字；揀咗嗰粒加白邊＋剔號分清楚（同新增開支一致）
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    storePicks.forEach { pick ->
                        val hex = storeTags.firstOrNull { it.name.trim() == pick }
                            ?.displayColorHex()
                            ?: StoreTag.DEFAULTS.firstOrNull { it.name == pick }
                                ?.displayColorHex()
                        val chipColor = hex?.let {
                            runCatching { Color(android.graphics.Color.parseColor(it)) }
                                .getOrNull()
                        } ?: PlumSolid
                        SolidPickChip(
                            label = pick,
                            backgroundColor = chipColor,
                            selected = storeText == pick,
                            onClick = { storeText = if (storeText == pick) "" else pick }
                        )
                    }
                }
                OutlinedTextField(
                    value = storeText,
                    onValueChange = { storeText = it },
                    label = { Text(Strings.expenseAllStoresSectionLabel(lang)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("edit_receipt_store")
                )
                // 全部分類（跟返全部種類清單＋手打；新增分類去管理頁）
                // v54.67：分區標題「分類」改名「全部分類」（Wong 要求）
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = Strings.expenseAllCategoriesSectionLabel(lang),
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = WarmIvoryText,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(
                        onClick = { showCategoryManager = true },
                        modifier = Modifier.testTag("edit_receipt_add_category_btn")
                    ) {
                        Icon(LucideIcons.Plus, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = Strings.expenseAddCategoryBtn(lang),
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                // v54.67：分類 chips 實色底跟返首頁種類色（categoryColorScheme），
                // 白字；揀咗嗰粒加白邊＋剔號分清楚（同新增開支一致）
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    categoryPicks.forEach { pick ->
                        SolidPickChip(
                            label = Strings.category(pick, lang),
                            backgroundColor = categoryColorScheme(pick).solidDeep,
                            selected = categoryText == pick,
                            onClick = {
                                categoryText = if (categoryText == pick) "" else pick
                            }
                        )
                    }
                }
                OutlinedTextField(
                    value = categoryText,
                    onValueChange = { categoryText = it.take(20) },
                    label = { Text(Strings.expenseAllCategoriesSectionLabel(lang)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("edit_receipt_category")
                )
            }
        },
        // v54.67（Wong 追加）：底部掣俾返底色 — 「儲存」實色底白字喺左，
        // 「關閉」改名「取消」灰底白字放最右邊（只限呢個對話框）。
        // AlertDialog 右邊係 confirmButton slot，所以取消掣放 confirm slot、
        // 儲存掣放 dismiss slot（同新增開支 v54.66 模式）。
        confirmButton = {
            Button(
                onClick = onDismiss,
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(
                    containerColor = CloseCancelButtonBg,
                    contentColor = OnCloseCancelButton
                ),
                contentPadding = PaddingValues(horizontal = 22.dp, vertical = 8.dp),
                modifier = Modifier.testTag("edit_receipt_cancel")
            ) {
                Text(text = Strings.expenseEditReceiptCancelBtn(lang), fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            Button(
                onClick = {
                    val amount = parseReceiptAmount(amountText)
                    if (amount == null) {
                        amountError = true
                        return@Button
                    }
                    onSave(
                        receipt.copy(
                            total = amount,
                            dateText = dateText.trim(),
                            storeName = storeText.trim(),
                            category = categoryText.trim().take(20)
                        )
                    )
                },
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(
                    containerColor = CoralCTA,
                    contentColor = OnCoralCTA
                ),
                contentPadding = PaddingValues(horizontal = 22.dp, vertical = 8.dp),
                modifier = Modifier.testTag("edit_receipt_save")
            ) {
                Text(text = Strings.save(lang), fontWeight = FontWeight.Bold)
            }
        }
    )

    if (showDatePicker) {
        DarkCalendarDatePickerDialog(
            initialDate = receiptDateOrFallback(receipt),
            titleText = Strings.expenseReceiptDateLabel(lang),
            lang = lang,
            onDismiss = { showDatePicker = false },
            onConfirm = { picked ->
                dateText = receiptDateFormat.format(picked)
                showDatePicker = false
            }
        )
    }

    // v54.67：「新增商店」→ 管理/新增商店頁；新增完自動揀返新商店
    if (showStoreManager) {
        StoreManagerDialog(
            storeTags = storeTags,
            lang = lang,
            onAddStore = { name, color ->
                onAddStore(name, color)
                storeText = name
            },
            onUpdateStore = onUpdateStore,
            onDeleteStore = onDeleteStore,
            onDismiss = { showStoreManager = false }
        )
    }
    // v54.67：「新增分類」→ 管理/新增分類頁；新增完自動揀返新分類
    if (showCategoryManager) {
        CustomCategoryDialog(
            customCategories = customCategories,
            customCategoryIcons = customCategoryIcons,
            lang = lang,
            onAddCategory = { name, iconKey ->
                val result = onAddCategory(name, iconKey)
                result.onSuccess { added -> categoryText = added }
                result
            },
            onUpdateCategoryIcon = onUpdateCategoryIcon,
            onDeleteCategory = onDeleteCategory,
            onDismiss = { showCategoryManager = false }
        )
    }
}


/**
 * v54.66 新增開支商店／分類實色 chip：實色底＋白字（跟返首頁顏色），
 * 揀咗嗰粒加 2.5dp 白邊＋剔號，未揀嘅冇邊，一眼分得清。
 */
@Composable
private fun SolidPickChip(
    label: String,
    backgroundColor: Color,
    selected: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(backgroundColor)
            .then(
                if (selected) {
                    Modifier.border(2.5.dp, Color.White, RoundedCornerShape(50))
                } else {
                    Modifier
                }
            )
            .clickable { onClick() }
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        if (selected) {
            Icon(
                imageVector = LucideIcons.Check,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(14.dp)
            )
        }
        Text(
            text = label,
            color = Color.White,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
            fontSize = 14.sp
        )
    }
}

/**
 * v54.64 新增／修改手動開支對話框（Wong：自建輸入商品、價錢，
 * 計入月結總數，可以加埋掃描單據嘅錢）。
 *
 * 商品／項目名稱必填、價錢必填大過 0、日期預設今日（日曆選擇器）、
 * 店舖可選、分類可選（v54.65：跟返 app 內全部商店／全部種類清單，
 * 另有「新增商店」／「新增分類」掣開管理頁，新增完自動揀返；手打照舊得）。
 * 儲存做一筆 isManual 記錄入 ReceiptStore，同收據同一個數據來源，
 * 月結／柱圖／超市比例／分類／預算全部一齊計。
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ManualExpenseDialog(
    existing: ScannedReceipt?,
    lang: AppLanguage,
    storeTags: List<StoreTag> = emptyList(),
    customCategories: List<String> = emptyList(),
    customCategoryIcons: Map<String, String> = emptyMap(),
    onAddStore: (String, String) -> Unit = { _, _ -> },
    onUpdateStore: (String, String, String) -> Unit = { _, _, _ -> },
    onDeleteStore: (String) -> Unit = {},
    onAddCategory: (String, String) -> Result<String> = { name, _ -> Result.success(name) },
    onUpdateCategoryIcon: (String, String) -> Unit = { _, _ -> },
    onDeleteCategory: (String) -> Unit = {},
    onDismiss: () -> Unit,
    onSave: (ScannedReceipt) -> Unit
) {
    var itemText by remember(existing?.id) { mutableStateOf(existing?.itemName ?: "") }
    var amountText by remember(existing?.id) {
        mutableStateOf(formatAmountInput(existing?.displayTotal()))
    }
    var dateText by remember(existing?.id) {
        mutableStateOf(
            existing?.dateText?.ifBlank { null }
                ?: receiptDateFormat.format(java.util.Date())
        )
    }
    var storeText by remember(existing?.id) { mutableStateOf(existing?.storeName ?: "") }
    var categoryText by remember(existing?.id) { mutableStateOf(existing?.category ?: "") }
    var itemError by remember(existing?.id) { mutableStateOf(false) }
    var amountError by remember(existing?.id) { mutableStateOf(false) }
    var showDatePicker by remember { mutableStateOf(false) }
    // v54.65：新增商店／分類管理頁（疊喺呢個對話框上面，返嚟清單即刻更新）
    var showStoreManager by remember { mutableStateOf(false) }
    var showCategoryManager by remember { mutableStateOf(false) }

    // v54.65：商店跟返 app 內「全部商店」清單；分類跟返「全部種類」
    // （內置分類＋自訂分類），唔再用寫死嘅快選
    val storePicks = storeTags.map { it.name }.filter { it.isNotBlank() }.distinct()
    val categoryPicks = (CategoryCatalog.ITEM_CATEGORIES + customCategories).distinct()

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            // v54.65：標題加返 icon（圓底＋收據圖案，同其他對話框一致）
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(CoralCTA),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = LucideIcons.Receipt,
                        contentDescription = null,
                        tint = OnCoralCTA,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Text(
                    text = if (existing == null) Strings.expenseAddManualTitle(lang)
                    else Strings.expenseEditManualTitle(lang),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                )
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // 商品／項目名稱（必填）
                OutlinedTextField(
                    value = itemText,
                    onValueChange = { itemText = it; itemError = false },
                    label = { Text(Strings.expenseManualItemLabel(lang)) },
                    singleLine = true,
                    isError = itemError,
                    supportingText = if (itemError) {
                        { Text(Strings.expenseManualItemInvalid(lang), color = WellcomeRed) }
                    } else null,
                    modifier = Modifier.fillMaxWidth().testTag("manual_expense_item")
                )
                // 價錢（必填，大過 0）
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it; amountError = false },
                    label = { Text(Strings.expenseManualPriceLabel(lang)) },
                    singleLine = true,
                    isError = amountError,
                    supportingText = if (amountError) {
                        { Text(Strings.expenseReceiptAmountInvalid(lang), color = WellcomeRed) }
                    } else null,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth().testTag("manual_expense_amount")
                )
                // 日期（預設今日，撳開日曆選擇器）
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { showDatePicker = true }
                        .padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = LucideIcons.Calendar,
                        contentDescription = null,
                        tint = WarmSandSubtext,
                        modifier = Modifier.size(18.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = Strings.expenseReceiptDateLabel(lang),
                            style = MaterialTheme.typography.labelSmall,
                            color = WarmSandSubtext
                        )
                        Text(
                            text = dateText,
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                            color = WarmIvoryText
                        )
                    }
                }
                // 店舖（可選，跟返全部商店清單＋手打；新增商店去管理頁）
                // v54.66：分區標題「商戶」改名「各商店」（Wong 要求）
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = Strings.expenseStoresSectionLabel(lang),
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = WarmIvoryText,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(
                        onClick = { showStoreManager = true },
                        modifier = Modifier.testTag("manual_expense_add_store_btn")
                    ) {
                        Icon(LucideIcons.Plus, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = Strings.expenseAddStoreBtn(lang),
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                // v54.66：商店 chips 實色底跟返首頁品牌色（百佳藍／惠康紅等），
                // 白字；揀咗嗰粒加白邊＋剔號分清楚
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    storePicks.forEach { pick ->
                        val hex = storeTags.firstOrNull { it.name.trim() == pick }
                            ?.displayColorHex()
                            ?: StoreTag.DEFAULTS.firstOrNull { it.name == pick }
                                ?.displayColorHex()
                        val chipColor = hex?.let {
                            runCatching { Color(android.graphics.Color.parseColor(it)) }
                                .getOrNull()
                        } ?: PlumSolid
                        SolidPickChip(
                            label = pick,
                            backgroundColor = chipColor,
                            selected = storeText == pick,
                            onClick = { storeText = if (storeText == pick) "" else pick }
                        )
                    }
                }
                OutlinedTextField(
                    value = storeText,
                    onValueChange = { storeText = it },
                    label = { Text(Strings.expenseStoresSectionLabel(lang)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("manual_expense_store")
                )
                // 分類（跟返全部種類清單＋手打；新增分類去管理頁）
                // v54.66：分區標題「分類」改名「各分類」（Wong 要求）
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = Strings.expenseCategoriesSectionLabel(lang),
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = WarmIvoryText,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(
                        onClick = { showCategoryManager = true },
                        modifier = Modifier.testTag("manual_expense_add_category_btn")
                    ) {
                        Icon(LucideIcons.Plus, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = Strings.expenseAddCategoryBtn(lang),
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                // v54.66：分類 chips 實色底跟返首頁種類色（categoryColorScheme），
                // 白字；揀咗嗰粒加白邊＋剔號分清楚
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    categoryPicks.forEach { pick ->
                        SolidPickChip(
                            label = Strings.category(pick, lang),
                            backgroundColor = categoryColorScheme(pick).solidDeep,
                            selected = categoryText == pick,
                            onClick = {
                                categoryText = if (categoryText == pick) "" else pick
                            }
                        )
                    }
                }
                OutlinedTextField(
                    value = categoryText,
                    onValueChange = { categoryText = it.take(20) },
                    label = { Text(Strings.expenseCategoriesSectionLabel(lang)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("manual_expense_category")
                )
            }
        },
        // v54.66：「儲存」同「關閉」比返按鍵底色（唔再係純文字掣），
        // 「關閉」放最右邊 — AlertDialog 右邊係 confirmButton slot，
        // 所以關閉掣放 confirm slot、儲存掣放 dismiss slot（同 v54.24 模式）。
        confirmButton = {
            Button(
                onClick = onDismiss,
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(
                    containerColor = CloseCancelButtonBg,
                    contentColor = OnCloseCancelButton
                ),
                contentPadding = PaddingValues(horizontal = 22.dp, vertical = 8.dp),
                modifier = Modifier.testTag("manual_expense_close")
            ) {
                Text(text = Strings.close(lang), fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            Button(
                onClick = {
                    val item = itemText.trim()
                    val amount = parseReceiptAmount(amountText)
                    itemError = item.isEmpty()
                    amountError = amount == null
                    if (item.isEmpty() || amount == null) return@Button
                    val now = System.currentTimeMillis()
                    onSave(
                        (existing ?: ScannedReceipt(
                            id = "manual_" + java.util.UUID.randomUUID().toString(),
                            createdAtMillis = now
                        )).copy(
                            itemName = item,
                            total = amount,
                            dateText = dateText.trim(),
                            storeName = storeText.trim(),
                            category = categoryText.trim().take(20),
                            isManual = true,
                            lines = emptyList(),
                            imageFileName = null
                        )
                    )
                },
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(
                    containerColor = CoralCTA,
                    contentColor = OnCoralCTA
                ),
                contentPadding = PaddingValues(horizontal = 22.dp, vertical = 8.dp),
                modifier = Modifier.testTag("manual_expense_save")
            ) {
                Text(text = Strings.save(lang), fontWeight = FontWeight.Bold)
            }
        }
    )

    if (showDatePicker) {
        val initial = runCatching { receiptDateFormat.parse(dateText) }.getOrNull()
            ?: java.util.Date()
        DarkCalendarDatePickerDialog(
            initialDate = initial,
            titleText = Strings.expenseReceiptDateLabel(lang),
            lang = lang,
            onDismiss = { showDatePicker = false },
            onConfirm = { picked ->
                dateText = receiptDateFormat.format(picked)
                showDatePicker = false
            }
        )
    }

    // v54.65：「新增商店」→ 管理/新增商店頁；新增完自動揀返新商店
    if (showStoreManager) {
        StoreManagerDialog(
            storeTags = storeTags,
            lang = lang,
            onAddStore = { name, color ->
                onAddStore(name, color)
                storeText = name
            },
            onUpdateStore = onUpdateStore,
            onDeleteStore = onDeleteStore,
            onDismiss = { showStoreManager = false }
        )
    }
    // v54.65：「新增分類」→ 管理/新增分類頁；新增完自動揀返新分類
    if (showCategoryManager) {
        CustomCategoryDialog(
            customCategories = customCategories,
            customCategoryIcons = customCategoryIcons,
            lang = lang,
            onAddCategory = { name, iconKey ->
                val result = onAddCategory(name, iconKey)
                result.onSuccess { added -> categoryText = added }
                result
            },
            onUpdateCategoryIcon = onUpdateCategoryIcon,
            onDeleteCategory = onDeleteCategory,
            onDismiss = { showCategoryManager = false }
        )
    }
}

/**
 * v54.58 每月預算卡：未設定就顯示「設定每月預算」入口；
 * 設定咗就顯示已使／預算、進度條（80% 轉琥珀色、超支轉紅色）、
 * 仲剩幾多／超支幾多，可以修改或者清除。預算只存本地。
 */
@Composable
private fun MonthlyBudgetCard(spentThisMonth: Double, lang: AppLanguage) {
    val context = LocalContext.current
    val store = remember { MonthlyBudgetStore(context.applicationContext) }
    var budget by remember { mutableStateOf(store.loadBudget()) }
    var showEdit by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .techoCardStyle(
                cornerRadius = 18.dp,
                elevation = 4.dp,
                containerColor = DarkCardSurface.copy(alpha = 0.96f),
                borderColor = DarkWarmBorder
            )
            .padding(horizontal = 18.dp, vertical = 16.dp)
            .testTag("monthly_budget_card")
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = Strings.budgetTitle(lang),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = WarmIvoryText,
                    modifier = Modifier.weight(1f)
                )
                TextButton(
                    onClick = { showEdit = true },
                    modifier = Modifier.testTag("monthly_budget_edit_btn")
                ) {
                    Text(
                        text = if (budget == null) Strings.budgetSetEntry(lang)
                        else Strings.budgetEdit(lang),
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            val currentBudget = budget
            if (currentBudget == null) {
                Text(
                    text = Strings.budgetSetHint(lang),
                    style = MaterialTheme.typography.bodyMedium,
                    color = WarmSandSubtext
                )
            } else {
                val level = MonthlyBudgetLogic.level(spentThisMonth, currentBudget)
                val barColor = when (level) {
                    MonthlyBudgetLogic.Level.OVER -> WellcomeRed
                    MonthlyBudgetLogic.Level.NEAR -> Color(0xFFF08A17)
                    else -> Color(0xFF18B26B)
                }
                Text(
                    text = Strings.budgetUsedOf(
                        lang,
                        moneyText(spentThisMonth).removePrefix("$"),
                        moneyText(currentBudget).removePrefix("$")
                    ),
                    style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Bold),
                    color = WarmIvoryText
                )
                // 進度條
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(12.dp)
                        .clip(RoundedCornerShape(50))
                        .background(DarkWarmBorder.copy(alpha = 0.5f))
                ) {
                    val fraction = MonthlyBudgetLogic
                        .progressFraction(spentThisMonth, currentBudget)
                        .coerceIn(0f, 1f)
                    if (fraction > 0f) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(fraction)
                                .height(12.dp)
                                .clip(RoundedCornerShape(50))
                                .background(barColor)
                        )
                    }
                }
                val remaining = currentBudget - spentThisMonth
                Text(
                    text = if (remaining >= 0) {
                        Strings.budgetRemaining(lang, moneyText(remaining).removePrefix("$"))
                    } else {
                        Strings.budgetOverBy(lang, moneyText(-remaining).removePrefix("$"))
                    },
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                    color = barColor
                )
            }
        }
    }

    if (showEdit) {
        var amountText by remember {
            mutableStateOf(budget?.let { formatAmountInput(it) } ?: "")
        }
        var amountError by remember { mutableStateOf(false) }
        AlertDialog(
            onDismissRequest = { showEdit = false },
            title = {
                Text(
                    text = Strings.budgetTitle(lang),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = amountText,
                        onValueChange = { amountText = it; amountError = false },
                        label = { Text(Strings.budgetAmountLabel(lang)) },
                        singleLine = true,
                        isError = amountError,
                        supportingText = if (amountError) {
                            { Text(Strings.budgetAmountInvalid(lang), color = WellcomeRed) }
                        } else null,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.fillMaxWidth().testTag("monthly_budget_amount")
                    )
                    if (budget != null) {
                        TextButton(
                            onClick = {
                                store.saveBudget(null)
                                budget = null
                                showEdit = false
                            },
                            modifier = Modifier.testTag("monthly_budget_clear_btn")
                        ) {
                            Text(text = Strings.budgetClear(lang), color = WellcomeRed)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val amount = parseReceiptAmount(amountText)
                        if (amount == null) {
                            amountError = true
                            return@TextButton
                        }
                        store.saveBudget(amount)
                        budget = amount
                        showEdit = false
                    },
                    modifier = Modifier.testTag("monthly_budget_save_btn")
                ) {
                    Text(text = Strings.save(lang), fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showEdit = false }) {
                    Text(text = Strings.close(lang))
                }
            }
        )
    }
}

/**
 * v54.35：每月開支統計改為新一頁全屏顯示（Wong 2026-12-09 要求），
 * 有自己嘅頂欄（返回＋標題＋關閉），唔再同首頁共用頂欄/內容區。
 * v54.42：呢頁改由獨立新視窗 ExpenseStatsActivity 承載（Wong 2026-12-10 更正：
 * 唔要冚住主頁嘅全屏 overlay，要開新視窗）。
 * v54.43：ExpenseStatsActivity 改為浮動細視窗，呢頁加 20dp 圓角裁剪，等頁面
 * 自己嘅底色唔會畫出圓角視窗外面；內容不變，依然可以捲動。
 */
@Composable
fun ExpenseStatsPage(
    receipts: List<ScannedReceipt>,
    lang: AppLanguage,
    onScanReceipt: () -> Unit,
    onSaveReceipt: (ScannedReceipt) -> Unit = {},
    onDeleteReceipt: (ScannedReceipt) -> Unit = {},
    // v54.65：新增開支商店／分類跟返 app 內清單（全部商店／全部種類），
    // 新增商店／分類掣開返管理頁，改完即刻反映（state 由 Activity 持有）
    storeTags: List<StoreTag> = emptyList(),
    customCategories: List<String> = emptyList(),
    customCategoryIcons: Map<String, String> = emptyMap(),
    onAddStore: (String, String) -> Unit = { _, _ -> },
    onUpdateStore: (String, String, String) -> Unit = { _, _, _ -> },
    onDeleteStore: (String) -> Unit = {},
    onAddCategory: (String, String) -> Result<String> = { name, _ -> Result.success(name) },
    onUpdateCategoryIcon: (String, String) -> Unit = { _, _ -> },
    onDeleteCategory: (String) -> Unit = {},
    onClose: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(20.dp))
            .background(DarkEspressoBg)
            .testTag("expense_stats_full_page")
    ) {
        // v54.48：頂欄跟「掃描收據」頁樣式——冇粉紅底、冇返回箭嘴，
        // 右邊 X 用圓灰底（CloseCancelButtonBg 34dp 圓）；標題 icon 保留。
        // v54.49：標題 icon 唔再貼邊——左邊距由 4dp 加到 16dp，對齊下面內容卡片（16dp），
        // 同其他頁標題（今日特價 18dp）睇落一致；右邊 X 圓灰底本身已有 15dp 邊距，不變。
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(start = 16.dp, end = 8.dp, top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(WellcomeRed),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = LucideIcons.ChartColumn,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(18.dp)
                )
            }
            Text(
                text = Strings.expenseTitle(lang),
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = WarmIvoryText,
                modifier = Modifier.weight(1f)
            )
            IconButton(onClick = onClose, modifier = Modifier.size(48.dp).testTag("expense_page_close_btn")) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(CloseCancelButtonBg),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = LucideIcons.X,
                        contentDescription = Strings.close(lang),
                        tint = OnCloseCancelButton,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
        HorizontalDivider(thickness = 1.dp, color = DarkWarmBorder.copy(alpha = 0.85f))
        ExpenseStatsContent(
            receipts = receipts,
            lang = lang,
            onScanReceipt = onScanReceipt,
            onSaveReceipt = onSaveReceipt,
            onDeleteReceipt = onDeleteReceipt,
            storeTags = storeTags,
            customCategories = customCategories,
            customCategoryIcons = customCategoryIcons,
            onAddStore = onAddStore,
            onUpdateStore = onUpdateStore,
            onDeleteStore = onDeleteStore,
            onAddCategory = onAddCategory,
            onUpdateCategoryIcon = onUpdateCategoryIcon,
            onDeleteCategory = onDeleteCategory,
            modifier = Modifier
                .weight(1f)
                .navigationBarsPadding()
        )
        // v54.48：底部「取消」掣（跟「掃描收據」頁底部掣同款：圓角 50、深灰底白字、最右）
        HorizontalDivider(thickness = 1.dp, color = DarkWarmBorder.copy(alpha = 0.85f))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Button(
                onClick = onClose,
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(
                    containerColor = CloseCancelButtonBg,
                    contentColor = OnCloseCancelButton
                ),
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text(Strings.close(lang), fontWeight = FontWeight.SemiBold)
            }
        }
    }
}
