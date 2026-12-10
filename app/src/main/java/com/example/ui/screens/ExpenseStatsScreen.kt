package com.example.ui.screens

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.ScannedReceipt
import com.example.ui.theme.CoralCTA
import com.example.ui.theme.DarkCardSurface
import com.example.ui.theme.DarkEspressoBg
import com.example.ui.theme.LightPinkTopBar
import com.example.ui.theme.DarkWarmBorder
import com.example.ui.theme.EmptyIconBg
import com.example.ui.theme.LucideIcons
import com.example.ui.theme.OnCoralCTA
import com.example.ui.theme.WarmIvoryText
import com.example.ui.theme.WarmMutedHint
import com.example.ui.theme.WarmSandSubtext
import com.example.ui.theme.techoCardStyle
import com.example.util.AppLanguage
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
    val skippedReceipts: Int // 冇總額、計唔到嘅收據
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
        counted++
        if (ym.first == curYear && ym.second == curMonth) {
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
        skippedReceipts = skipped
    )
}

private fun moneyText(amount: Double): String =
    if (amount == amount.roundToInt().toDouble()) "$${amount.roundToInt()}"
    else "$${String.format(java.util.Locale.US, "%.1f", amount)}"

@Composable
fun ExpenseStatsContent(
    receipts: List<ScannedReceipt>,
    lang: AppLanguage,
    onScanReceipt: () -> Unit,
    modifier: Modifier = Modifier
) {
    val summary = remember(receipts) { summarizeExpenses(receipts) }
    val hasData = summary.countedReceipts > 0

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp)
            .testTag("expense_stats_page"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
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

        Text(
            text = Strings.expenseSourceNote(summary.countedReceipts, summary.skippedReceipts, lang),
            style = MaterialTheme.typography.bodySmall,
            color = WarmMutedHint
        )
        Spacer(modifier = Modifier.height(72.dp))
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
    onClose: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(20.dp))
            .background(DarkEspressoBg)
            .testTag("expense_stats_full_page")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(LightPinkTopBar)
                .statusBarsPadding()
                .padding(start = 4.dp, end = 8.dp, top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            IconButton(onClick = onClose, modifier = Modifier.size(48.dp).testTag("expense_page_back_btn")) {
                Icon(
                    imageVector = LucideIcons.ArrowLeft,
                    contentDescription = Strings.close(lang),
                    tint = WarmIvoryText,
                    modifier = Modifier.size(22.dp)
                )
            }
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
                Icon(
                    imageVector = LucideIcons.X,
                    contentDescription = Strings.close(lang),
                    tint = WarmSandSubtext,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
        HorizontalDivider(thickness = 1.dp, color = DarkWarmBorder.copy(alpha = 0.85f))
        ExpenseStatsContent(
            receipts = receipts,
            lang = lang,
            onScanReceipt = onScanReceipt,
            modifier = Modifier
                .weight(1f)
                .navigationBarsPadding()
        )
    }
}
