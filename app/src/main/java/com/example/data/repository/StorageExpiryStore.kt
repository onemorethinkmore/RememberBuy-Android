package com.example.data.repository

import android.content.Context
import android.util.Log
import com.example.data.model.ExpiryStatus
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import java.io.File
import java.util.Calendar
import kotlin.math.round

/**
 * v54.20 存貨到期日：存放商品嘅到期日只存喺手機
 *（app filesDir/storage_expiry/expiries.json，storageItemId → 到期日毫秒）。
 *
 * 點解唔寫入 Firestore：storageItems 嘅 rules 用咗嚴格 allowlist，
 * create / update 唔接受 expiry 相關欄位（未經部署嘅 rules 會拒絕寫入），
 * 而家唔可以改 rules，所以到期日只存本地。存放商品本身（名、數量等）
 * 仍然照舊經 Firestore 同步；到期日唔會同步去其他裝置，刪除存放商品
 * 時會一併清走佢嘅本地到期日。
 */

/** 由到期日毫秒計仲有幾多日（負數 = 已過期；以日曆日計，同 ShoppingItem 一致）。 */
fun daysUntilExpiryMillis(
    expiryMillis: Long,
    nowMillis: Long = System.currentTimeMillis()
): Int {
    val todayCal = Calendar.getInstance().apply {
        timeInMillis = nowMillis
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }
    val expCal = Calendar.getInstance().apply {
        timeInMillis = expiryMillis
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }
    val diffMillis = expCal.timeInMillis - todayCal.timeInMillis
    return round(diffMillis / 86_400_000.0).toInt()
}

/** 同 ShoppingItem.expiryStatus() 一樣嘅判斷：過期／3 日內到期／正常。 */
fun expiryStatusForMillis(
    expiryMillis: Long,
    nowMillis: Long = System.currentTimeMillis(),
    warningDays: Int = 3
): ExpiryStatus {
    val days = daysUntilExpiryMillis(expiryMillis, nowMillis)
    return when {
        days < 0 -> ExpiryStatus.EXPIRED
        days <= warningDays -> ExpiryStatus.EXPIRING_SOON
        else -> ExpiryStatus.NORMAL
    }
}

class StorageExpiryStore(private val context: Context) {
    companion object {
        private const val TAG = "StorageExpiryStore"
        const val EXPIRY_DIR = "storage_expiry"
        const val EXPIRY_FILE = "expiries.json"
    }

    private val dir: File = File(context.filesDir, EXPIRY_DIR).apply { mkdirs() }
    private val file: File get() = File(dir, EXPIRY_FILE)
    private val moshi = Moshi.Builder().add(KotlinJsonAdapterFactory()).build()
    private val mapType = Types.newParameterizedType(
        Map::class.java,
        String::class.java,
        Long::class.javaObjectType
    )
    private val adapter = moshi.adapter<Map<String, Long>>(mapType)

    @Synchronized
    fun loadAll(): Map<String, Long> {
        if (!file.exists()) return emptyMap()
        return try {
            adapter.fromJson(file.readText(Charsets.UTF_8)).orEmpty()
        } catch (e: Exception) {
            Log.e(TAG, "Failed to load storage expiries", e)
            emptyMap()
        }
    }

    @Synchronized
    fun saveExpiry(itemId: String, expiryMillis: Long) {
        if (itemId.isBlank()) return
        try {
            val all = loadAll().toMutableMap()
            all[itemId] = expiryMillis
            file.writeText(adapter.toJson(all), Charsets.UTF_8)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to save storage expiry for $itemId", e)
        }
    }

    @Synchronized
    fun clearExpiry(itemId: String) {
        if (itemId.isBlank()) return
        try {
            val all = loadAll().toMutableMap()
            if (all.remove(itemId) != null) {
                file.writeText(adapter.toJson(all), Charsets.UTF_8)
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to clear storage expiry for $itemId", e)
        }
    }
}
