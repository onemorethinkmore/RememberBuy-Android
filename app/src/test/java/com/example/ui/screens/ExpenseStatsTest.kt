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
}
