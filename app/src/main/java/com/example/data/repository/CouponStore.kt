package com.example.data.repository

import android.content.Context
import android.util.Log
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import java.io.File
import java.util.Calendar
import java.util.UUID

/**
 * v54.44 優惠券到期提醒：一張優惠券（手動加入）。
 * 只存喺手機（filesDir/loyalty_cards/coupons.json），
 * 永遠唔寫 Firestore、唔同步、唔 log。
 */
data class Coupon(
    val id: String = UUID.randomUUID().toString(),
    /** 商戶／品牌，例如：百佳、惠康、萬寧 */
    val store: String = "",
    val title: String = "",
    /** 到期日（本地午夜毫秒；0 = 未設定） */
    val expiryDateMillis: Long = 0L,
    val notes: String = "",
    val used: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    /**
     * v54.58 優惠券掃碼加入：券上面條碼／二維碼嘅內容（掃描或手打）。
     * 空 = 冇碼，行為同以前一樣。舊 coupons.json 冇呢個欄位，
     * Moshi 會用預設值 ""，唔會讀唔到。
     */
    val codeValue: String = "",
    /** LoyaltyBarcodeFormat.name（CODE128／EAN13／QR）；空 = 按內容自動估。 */
    val codeFormat: String = ""
)

class CouponStore(private val context: Context) {
    companion object {
        private const val TAG = "CouponStore"
        const val COUPONS_FILE = "coupons.json"
    }

    private val dir: File = File(context.filesDir, LoyaltyCardStore.WALLET_DIR).apply { mkdirs() }
    private val file: File get() = File(dir, COUPONS_FILE)
    private val moshi = Moshi.Builder().add(KotlinJsonAdapterFactory()).build()
    private val adapter = moshi.adapter<List<Coupon>>(
        Types.newParameterizedType(List::class.java, Coupon::class.java)
    )

    @Synchronized
    fun load(): List<Coupon> {
        if (!file.exists()) return emptyList()
        return try {
            adapter.fromJson(file.readText(Charsets.UTF_8)).orEmpty()
        } catch (e: Exception) {
            Log.e(TAG, "Failed to load coupons: ${e.javaClass.simpleName}")
            emptyList()
        }
    }

    @Synchronized
    fun save(coupons: List<Coupon>) {
        try {
            file.writeText(adapter.toJson(coupons), Charsets.UTF_8)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to save coupons: ${e.javaClass.simpleName}")
        }
    }
}

/**
 * v54.44：優惠券到期提醒純邏輯（唔掂 Android，可單元測試）。
 * 提醒時機：到期前 3 日同到期當日各一次（本地通知）。
 */
object CouponReminders {
    const val KIND_3_DAYS = "3d"
    const val KIND_TODAY = "today"

    /** 本地當日午夜（毫秒）。 */
    fun startOfDayMillis(nowMillis: Long): Long {
        val cal = Calendar.getInstance().apply { timeInMillis = nowMillis }
        cal.set(Calendar.HOUR_OF_DAY, 0)
        cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        return cal.timeInMillis
    }

    /** 到期日仲有幾多日：0 = 今日到期，負數 = 已過期。未設定到期日回傳 null。 */
    fun daysUntilExpiry(coupon: Coupon, nowMillis: Long = System.currentTimeMillis()): Int? {
        if (coupon.expiryDateMillis <= 0L) return null
        val today = startOfDayMillis(nowMillis)
        val expiryDay = startOfDayMillis(coupon.expiryDateMillis)
        return ((expiryDay - today) / (24L * 60 * 60 * 1000)).toInt()
    }

    fun isExpired(coupon: Coupon, nowMillis: Long = System.currentTimeMillis()): Boolean {
        val days = daysUntilExpiry(coupon, nowMillis) ?: return false
        return days < 0
    }

    /** 呢張券係咪仲有效（未用、未過期、有到期日）。 */
    fun isActive(coupon: Coupon, nowMillis: Long = System.currentTimeMillis()): Boolean {
        if (coupon.used) return false
        val days = daysUntilExpiry(coupon, nowMillis) ?: return false
        return days >= 0
    }

    /**
     * 今刻應該發嘅提醒種類：到期前 3 日 → [3d]，到期當日 → [today]，
     * 其他日子、已用、已過期、未設到期日 → 空。
     */
    fun dueKinds(coupon: Coupon, nowMillis: Long = System.currentTimeMillis()): List<String> {
        if (coupon.used) return emptyList()
        return when (daysUntilExpiry(coupon, nowMillis)) {
            3 -> listOf(KIND_3_DAYS)
            0 -> listOf(KIND_TODAY)
            else -> emptyList()
        }
    }
}
