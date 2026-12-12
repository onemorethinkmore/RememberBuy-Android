package com.example.data.repository

import android.content.Context
import com.example.data.model.ScannedReceipt
import java.util.Calendar

/**
 * v54.58 每月預算上限：預算金額同提醒去重只存喺手機
 * （app_settings SharedPreferences），唔經 Firestore，唔使改 rules。
 * 開支數字嚟自本地收據記錄，同每月開支統計同一個來源，唔作數。
 */
object MonthlyBudgetLogic {
    /** 提醒門檻（百分比）：去到 80% 提一次，過咗 100% 再提一次。 */
    val THRESHOLDS = listOf(80, 100)

    enum class Level { NONE, OK, NEAR, OVER }

    /** 今個月嘅 key，例如 "2026-12"（去重用，每個月重新計）。 */
    fun monthKey(nowMillis: Long = System.currentTimeMillis()): String {
        val cal = Calendar.getInstance().apply { timeInMillis = nowMillis }
        return "%04d-%02d".format(cal.get(Calendar.YEAR), cal.get(Calendar.MONTH) + 1)
    }

    /** 收據所屬月份 key：優先用收據日期，冇日期就用儲存時間（同開支統計一致）。 */
    fun receiptMonthKey(receipt: ScannedReceipt): String? {
        val parts = receipt.dateText.trim().split("-")
        if (parts.size == 3) {
            val y = parts[0].toIntOrNull()
            val m = parts[1].toIntOrNull()
            if (y != null && m != null && y in 2000..2100 && m in 1..12) {
                return "%04d-%02d".format(y, m)
            }
        }
        if (receipt.createdAtMillis > 0L) return monthKey(receipt.createdAtMillis)
        return null
    }

    /** 今個月收據總額（冇總額嘅收據唔計，同開支統計一致）。 */
    fun thisMonthTotal(
        receipts: List<ScannedReceipt>,
        nowMillis: Long = System.currentTimeMillis()
    ): Double {
        val key = monthKey(nowMillis)
        return receipts
            .filter { receiptMonthKey(it) == key }
            .sumOf { it.displayTotal()?.takeIf { total -> total > 0.0 } ?: 0.0 }
    }

    /**
     * 由 [beforeTotal] 去到 [afterTotal] 新跨過嘅門檻。
     * 例：預算 3000，之前 2000、之後 2600 → 跨過 80%（2400）→ [80]；
     * 一次過跳到 3200 → [80, 100]。冇預算／預算唔合理 → 空。
     */
    fun crossedThresholds(beforeTotal: Double, afterTotal: Double, budget: Double?): List<Int> {
        if (budget == null || budget <= 0.0 || !budget.isFinite()) return emptyList()
        return THRESHOLDS.filter { pct ->
            val line = budget * pct / 100.0
            beforeTotal < line && afterTotal >= line
        }
    }

    /** 用咗預算幾多（0..1 以上都可以，顯示嗰陣自己夾上限）。 */
    fun progressFraction(spent: Double, budget: Double?): Float {
        if (budget == null || budget <= 0.0 || !budget.isFinite()) return 0f
        return (spent / budget).toFloat().coerceAtLeast(0f)
    }

    fun level(spent: Double, budget: Double?): Level {
        if (budget == null || budget <= 0.0 || !budget.isFinite()) return Level.NONE
        val fraction = spent / budget
        return when {
            fraction >= 1.0 -> Level.OVER
            fraction >= 0.8 -> Level.NEAR
            else -> Level.OK
        }
    }

    /** 去重記錄值："2026-12|80"。 */
    fun notifiedKey(monthKey: String, thresholdPct: Int): String = "$monthKey|$thresholdPct"

    /** 只保留今個月同上個月嘅去重記錄，舊嘅清走，唔會無限咁大。 */
    fun pruneNotified(notified: Set<String>, nowMillis: Long = System.currentTimeMillis()): Set<String> {
        val cal = Calendar.getInstance().apply { timeInMillis = nowMillis }
        val keep = mutableSetOf(monthKey(nowMillis))
        cal.add(Calendar.MONTH, -1)
        keep += "%04d-%02d".format(cal.get(Calendar.YEAR), cal.get(Calendar.MONTH) + 1)
        return notified.filter { it.substringBefore("|") in keep }.toSet()
    }
}

/** 每月預算本地儲存（app_settings）。 */
class MonthlyBudgetStore(context: Context) {
    private val prefs = context.applicationContext
        .getSharedPreferences("app_settings", Context.MODE_PRIVATE)

    /** 已設定嘅每月預算（HK$）；未設定回傳 null。 */
    fun loadBudget(): Double? {
        val raw = prefs.getString(KEY_BUDGET, null) ?: return null
        return raw.toDoubleOrNull()?.takeIf { it > 0.0 && it.isFinite() }
    }

    fun saveBudget(amount: Double?) {
        prefs.edit().apply {
            if (amount == null || amount <= 0.0 || !amount.isFinite()) {
                remove(KEY_BUDGET)
            } else {
                putString(KEY_BUDGET, amount.toString())
            }
        }.apply()
    }

    fun loadNotified(): Set<String> =
        prefs.getStringSet(KEY_NOTIFIED, emptySet()).orEmpty().toSet()

    fun saveNotified(notified: Set<String>) {
        prefs.edit().putStringSet(KEY_NOTIFIED, notified).apply()
    }

    companion object {
        private const val KEY_BUDGET = "monthly_budget_amount"
        private const val KEY_NOTIFIED = "monthly_budget_notified"
    }
}
