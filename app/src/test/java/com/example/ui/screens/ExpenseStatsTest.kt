package com.example.ui.screens

import com.example.data.model.ReceiptLineItem
import com.example.data.model.ScannedReceipt
import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.Calendar

class ExpenseStatsTest {

    private fun millis(year: Int, month: Int, day: Int): Long {
        val cal = Calendar.getInstance()
        cal.set(year, month - 1, day, 12, 0, 0)
        cal.set(Calendar.MILLISECOND, 0)
        return cal.timeInMillis
    }

    @Test
    fun summarize_monthsStoreShareAndSkipped() {
        val now = millis(2026, 12, 9)
        val receipts = listOf(
            ScannedReceipt(id = "1", storeName = "惠康超級市場", dateText = "2026-12-02", total = 300.0),
            ScannedReceipt(id = "2", storeName = "PARKnSHOP 百佳", dateText = "2026-12-05", total = 100.0),
            ScannedReceipt(id = "3", storeName = "759阿信屋", dateText = "2026-12-06", total = 100.0),
            ScannedReceipt(id = "4", storeName = "惠康", dateText = "2026-11-20", total = 250.0),
            // 冇日期：用儲存時間入 10 月；冇總額但有行價
            ScannedReceipt(
                id = "5", storeName = "TASTE", dateText = "", total = null,
                lines = listOf(ReceiptLineItem(name = "牛奶", quantity = 2, unitPrice = 25.0)),
                createdAtMillis = millis(2026, 10, 15)
            ),
            // 冇總額冇行價：skipped
            ScannedReceipt(id = "6", storeName = "惠康", dateText = "2026-12-07", total = null),
            // 超出 6 個月範圍：唔計亦唔算 skipped
            ScannedReceipt(id = "7", storeName = "惠康", dateText = "2026-01-10", total = 999.0)
        )
        val s = summarizeExpenses(receipts, nowMillis = now)
        assertEquals(6, s.months.size)
        assertEquals(7, s.months.first().month)
        assertEquals(12, s.months.last().month)
        assertEquals(500.0, s.thisMonthTotal, 0.001)
        assertEquals(250.0, s.lastMonthTotal, 0.001)
        assertEquals(300.0, s.wellcomeTotal, 0.001)
        assertEquals(100.0, s.parknShopTotal, 0.001)
        assertEquals(100.0, s.otherStoreTotal, 0.001)
        assertEquals(50.0, s.months[3].total, 0.001) // 10 月
        assertEquals(5, s.countedReceipts)
        assertEquals(1, s.skippedReceipts)
    }

    @Test
    fun storeClassification() {
        assertEquals(ExpenseStore.WELLCOME, expenseStoreOf("Wellcome Superstore"))
        assertEquals(ExpenseStore.PARKNSHOP, expenseStoreOf("百佳超級市場"))
        assertEquals(ExpenseStore.OTHER, expenseStoreOf(""))
    }

    // v54.46 收據修改：金額驗證
    @Test
    fun parseReceiptAmount_validation() {
        assertEquals(300.0, parseReceiptAmount("300")!!, 0.001)
        assertEquals(18.9, parseReceiptAmount("18.9")!!, 0.001)
        assertEquals(50.0, parseReceiptAmount(" 50 ")!!, 0.001)
        assertEquals(null, parseReceiptAmount("0"))
        assertEquals(null, parseReceiptAmount("-5"))
        assertEquals(null, parseReceiptAmount(""))
        assertEquals(null, parseReceiptAmount("abc"))
        assertEquals(null, parseReceiptAmount("NaN"))
    }

    // v54.46 收據修改：改日期會搬去另一個月，統計即刻跟住變
    @Test
    fun editReceiptDate_movesMonthTotal() {
        val now = millis(2026, 12, 9)
        val original = ScannedReceipt(
            id = "1", storeName = "惠康", dateText = "2026-12-02", total = 300.0
        )
        val before = summarizeExpenses(listOf(original), nowMillis = now)
        assertEquals(300.0, before.thisMonthTotal, 0.001)
        assertEquals(0.0, before.lastMonthTotal, 0.001)

        val edited = original.copy(dateText = "2026-11-20")
        val after = summarizeExpenses(listOf(edited), nowMillis = now)
        assertEquals(0.0, after.thisMonthTotal, 0.001)
        assertEquals(300.0, after.lastMonthTotal, 0.001)
    }

    // v54.46 收據修改：改總額會改統計；改商戶會改超市比例
    @Test
    fun editReceiptAmountAndStore_updatesSummary() {
        val now = millis(2026, 12, 9)
        val original = ScannedReceipt(
            id = "1", storeName = "惠康", dateText = "2026-12-02", total = 300.0
        )
        val edited = original.copy(total = 100.0, storeName = "百佳")
        val s = summarizeExpenses(listOf(edited), nowMillis = now)
        assertEquals(100.0, s.thisMonthTotal, 0.001)
        assertEquals(0.0, s.wellcomeTotal, 0.001)
        assertEquals(100.0, s.parknShopTotal, 0.001)
    }

    // v54.46 收據記錄分組：按月分組、由新到舊，超出 6 個月唔列出
    @Test
    fun groupReceiptsByMonth_groupsAndExcludesOld() {
        val now = millis(2026, 12, 9)
        val receipts = listOf(
            ScannedReceipt(id = "1", storeName = "惠康", dateText = "2026-12-02", total = 300.0),
            ScannedReceipt(id = "2", storeName = "百佳", dateText = "2026-12-05", total = 100.0),
            ScannedReceipt(id = "3", storeName = "惠康", dateText = "2026-11-20", total = 250.0),
            ScannedReceipt(id = "4", storeName = "惠康", dateText = "2026-01-10", total = 999.0)
        )
        val groups = groupReceiptsByMonth(receipts, nowMillis = now)
        assertEquals(2, groups.size)
        assertEquals(12, groups[0].month)
        assertEquals(2, groups[0].receipts.size)
        assertEquals(11, groups[1].month)
        assertEquals(1, groups[1].receipts.size)
    }

    // v54.46 分類欄位：舊收據預設未分類，copy 改分類唔會郁其他欄位
    @Test
    fun receiptCategory_defaultAndCopy() {
        val original = ScannedReceipt(
            id = "1", storeName = "惠康", dateText = "2026-12-02", total = 300.0,
            lines = listOf(ReceiptLineItem(name = "牛奶", quantity = 1, unitPrice = 30.0))
        )
        assertEquals("", original.category)
        val edited = original.copy(category = "食品雜貨")
        assertEquals("食品雜貨", edited.category)
        assertEquals(300.0, edited.displayTotal()!!, 0.001)
        assertEquals("惠康", edited.storeName)
        assertEquals(1, edited.lines.size)
    }

    // v54.59 開支分類統計：今個月按分類拆、未分類自成一類、金額大到小
    @Test
    fun categoryExpenses_thisMonthOnlySortedUncategorisedOwnSlice() {
        val now = millis(2026, 12, 12)
        val receipts = listOf(
            ScannedReceipt(id = "1", dateText = "2026-12-02", total = 300.0, category = "食品雜貨"),
            ScannedReceipt(id = "2", dateText = "2026-12-03", total = 100.0, category = "食品雜貨"),
            ScannedReceipt(id = "3", dateText = "2026-12-04", total = 250.0, category = "日用品"),
            ScannedReceipt(id = "4", dateText = "2026-12-05", total = 50.0, category = ""),
            ScannedReceipt(id = "5", dateText = "2026-11-30", total = 999.0, category = "食品雜貨"),
            ScannedReceipt(id = "6", dateText = "2026-12-06", total = null, category = "藥品")
        )
        val result = summarizeCategoryExpenses(receipts, nowMillis = now)
        assertEquals(3, result.size)
        assertEquals("食品雜貨", result[0].category)
        assertEquals(400.0, result[0].total, 0.001)
        assertEquals(2, result[0].receiptCount)
        assertEquals("日用品", result[1].category)
        assertEquals(250.0, result[1].total, 0.001)
        assertEquals("", result[2].category) // 未分類
        assertEquals(50.0, result[2].total, 0.001)
        assertEquals(emptyList<CategoryExpense>(), summarizeCategoryExpenses(emptyList(), nowMillis = now))
    }

    // v54.64 手動開支：月結 = 收據 + 手動，拆分、超市比例、分類、柱圖一齊計
    @Test
    fun manualEntries_combinedIntoMonthTotalAndSplit() {
        val now = millis(2026, 12, 15)
        val entries = listOf(
            ScannedReceipt(id = "r1", storeName = "惠康", dateText = "2026-12-02", total = 300.0, category = "食品雜貨"),
            ScannedReceipt(
                id = "manual_1", itemName = "雞蛋", storeName = "惠康",
                dateText = "2026-12-10", total = 45.0, category = "食品雜貨", isManual = true
            ),
            ScannedReceipt(
                id = "manual_2", itemName = "洗頭水", storeName = "萬寧",
                dateText = "2026-12-11", total = 88.0, category = "個人護理", isManual = true
            ),
            // 上個月手動項：入上月柱，唔入今個月拆分
            ScannedReceipt(
                id = "manual_3", itemName = "米", dateText = "2026-11-20",
                total = 120.0, isManual = true
            )
        )
        val s = summarizeExpenses(entries, nowMillis = now)
        assertEquals(433.0, s.thisMonthTotal, 0.001) // 300 收據 + 133 手動
        assertEquals(300.0, s.thisMonthReceiptTotal, 0.001)
        assertEquals(133.0, s.thisMonthManualTotal, 0.001)
        assertEquals(s.thisMonthTotal, s.thisMonthReceiptTotal + s.thisMonthManualTotal, 0.001)
        assertEquals(120.0, s.lastMonthTotal, 0.001)
        assertEquals(345.0, s.wellcomeTotal, 0.001) // 超市比例包手動惠康
        assertEquals(88.0, s.otherStoreTotal, 0.001)
        assertEquals(1, s.countedReceipts)
        assertEquals(3, s.countedManualEntries)
        assertEquals(0, s.skippedReceipts)
        // 分類統計包手動項
        val cats = summarizeCategoryExpenses(entries, nowMillis = now)
        assertEquals(345.0, cats.first { it.category == "食品雜貨" }.total, 0.001)
        assertEquals(88.0, cats.first { it.category == "個人護理" }.total, 0.001)
        // 記錄分組包手動項（同收據同月一齊列）
        val groups = groupReceiptsByMonth(entries, nowMillis = now)
        assertEquals(3, groups.first { it.month == 12 }.receipts.size)
        assertEquals(2, groups.first { it.month == 12 }.receipts.count { it.isManual })
    }

    // v54.64：得手動開支冇收據，統計照計（唔跌入空狀態嘅數據條件）
    @Test
    fun manualOnly_stillCountsAsData() {
        val now = millis(2026, 12, 15)
        val s = summarizeExpenses(
            listOf(
                ScannedReceipt(
                    id = "manual_1", itemName = "麵包", dateText = "2026-12-15",
                    total = 12.0, isManual = true
                )
            ),
            nowMillis = now
        )
        assertEquals(12.0, s.thisMonthTotal, 0.001)
        assertEquals(0, s.countedReceipts)
        assertEquals(1, s.countedManualEntries)
    }
}
