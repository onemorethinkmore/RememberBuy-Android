package com.example.data.repository

import com.example.data.model.ScannedReceipt
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

class MonthlyBudgetTest {

    private fun millis(year: Int, month: Int, day: Int): Long =
        Calendar.getInstance().apply {
            set(year, month - 1, day, 12, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

    @Test
    fun crossedThresholds_at80Percent() {
        assertEquals(
            listOf(80),
            MonthlyBudgetLogic.crossedThresholds(2000.0, 2600.0, 3000.0)
        )
    }

    @Test
    fun crossedThresholds_jumpOverBoth() {
        assertEquals(
            listOf(80, 100),
            MonthlyBudgetLogic.crossedThresholds(2000.0, 3200.0, 3000.0)
        )
    }

    @Test
    fun crossedThresholds_alreadyOver_noRepeat() {
        assertTrue(
            MonthlyBudgetLogic.crossedThresholds(3100.0, 3300.0, 3000.0).isEmpty()
        )
        assertTrue(
            MonthlyBudgetLogic.crossedThresholds(2500.0, 2700.0, 3000.0).isEmpty()
        )
    }

    @Test
    fun crossedThresholds_noBudget_empty() {
        assertTrue(MonthlyBudgetLogic.crossedThresholds(0.0, 9999.0, null).isEmpty())
        assertTrue(MonthlyBudgetLogic.crossedThresholds(0.0, 9999.0, 0.0).isEmpty())
    }

    @Test
    fun level_okNearOver() {
        assertEquals(MonthlyBudgetLogic.Level.NONE, MonthlyBudgetLogic.level(100.0, null))
        assertEquals(MonthlyBudgetLogic.Level.OK, MonthlyBudgetLogic.level(1000.0, 3000.0))
        assertEquals(MonthlyBudgetLogic.Level.NEAR, MonthlyBudgetLogic.level(2400.0, 3000.0))
        assertEquals(MonthlyBudgetLogic.Level.OVER, MonthlyBudgetLogic.level(3000.0, 3000.0))
    }

    @Test
    fun thisMonthTotal_countsOnlyCurrentMonth() {
        val now = millis(2026, 12, 12)
        val receipts = listOf(
            ScannedReceipt(id = "a", dateText = "2026-12-01", total = 100.0),
            ScannedReceipt(id = "b", dateText = "2026-11-30", total = 999.0),
            ScannedReceipt(id = "c", dateText = "", total = 50.0, createdAtMillis = millis(2026, 12, 10)),
            ScannedReceipt(id = "d", dateText = "2026-12-05", total = null)
        )
        assertEquals(150.0, MonthlyBudgetLogic.thisMonthTotal(receipts, now), 0.001)
    }

    @Test
    fun pruneNotified_keepsCurrentAndLastMonth() {
        val now = millis(2026, 12, 12)
        val notified = setOf("2026-12|80", "2026-11|100", "2026-10|80", "2025-12|80")
        assertEquals(
            setOf("2026-12|80", "2026-11|100"),
            MonthlyBudgetLogic.pruneNotified(notified, now)
        )
    }

    // v54.64：手動開支計入預算今個月總額（跨門檻通知同收據同一條路）
    @Test
    fun thisMonthTotal_includesManualEntries() {
        val now = millis(2026, 12, 15)
        val entries = listOf(
            ScannedReceipt(id = "r1", dateText = "2026-12-02", total = 700.0),
            ScannedReceipt(
                id = "manual_1", itemName = "雞蛋", dateText = "2026-12-15",
                total = 150.0, isManual = true
            )
        )
        assertEquals(850.0, MonthlyBudgetLogic.thisMonthTotal(entries, now), 0.001)
        // 預算 1000：加手動項前 700 未到 80%，加咗 850 跨過 80%
        assertEquals(
            listOf(80),
            MonthlyBudgetLogic.crossedThresholds(700.0, 850.0, 1000.0)
        )
    }
}
