package com.example.data.repository

import android.content.Context
import android.net.Uri
import android.util.Log
import com.example.data.model.ScannedReceipt
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import java.io.File

/**
 * v54.19 「收據掃描入單」：收據本地儲存（app filesDir/receipts/）。
 *
 * 每張收據 = 一個 JSON 記錄檔（<id>.json）＋ 一張相（<id>.jpg）。
 * 唔經 Firestore，唔使改 rules / schema；Drive 備份係將呢啲檔案上傳。
 * 記錄清單由目錄列出，按建立時間由新到舊。
 */
class ReceiptStore(private val context: Context) {
    companion object {
        private const val TAG = "ReceiptStore"
        const val RECEIPTS_DIR = "receipts"
    }

    private val dir: File = File(context.filesDir, RECEIPTS_DIR).apply { mkdirs() }
    private val moshi = Moshi.Builder().add(KotlinJsonAdapterFactory()).build()
    private val adapter = moshi.adapter(ScannedReceipt::class.java)

    fun imageFile(fileName: String): File = File(dir, fileName)

    fun imageFileFor(id: String): File = File(dir, "$id.jpg")

    fun recordFileFor(id: String): File = File(dir, "$id.json")

    fun recordExists(id: String): Boolean = recordFileFor(id).exists()

    /** 由相機／相簿 Uri 複製收據相入 receipts 目錄，成功回傳檔名。 */
    fun saveImageFromUri(sourceUri: Uri, receiptId: String): String? {
        return try {
            val dest = imageFileFor(receiptId)
            context.contentResolver.openInputStream(sourceUri)?.use { input ->
                dest.outputStream().use { output ->
                    input.copyTo(output)
                }
            } ?: return null
            if (dest.exists() && dest.length() > 0L) dest.name else null
        } catch (e: Exception) {
            Log.e(TAG, "Failed to save receipt image", e)
            null
        }
    }

    fun saveRecord(receipt: ScannedReceipt): Boolean {
        return try {
            val json = adapter.toJson(receipt)
            recordFileFor(receipt.id).writeText(json, Charsets.UTF_8)
            true
        } catch (e: Exception) {
            Log.e(TAG, "Failed to save receipt record ${receipt.id}", e)
            false
        }
    }

    fun loadRecord(id: String): ScannedReceipt? {
        val file = recordFileFor(id)
        if (!file.exists()) return null
        return try {
            adapter.fromJson(file.readText(Charsets.UTF_8))
        } catch (e: Exception) {
            Log.e(TAG, "Failed to load receipt record $id", e)
            null
        }
    }

    fun loadRecords(): List<ScannedReceipt> {
        val files = dir.listFiles { f -> f.isFile && f.name.endsWith(".json") }.orEmpty()
        return files.mapNotNull { file ->
            runCatching { adapter.fromJson(file.readText(Charsets.UTF_8)) }.getOrNull()
        }.sortedByDescending { it.createdAtMillis }
    }

    /** 刪除記錄＋相片；其中一樣唔見都當成功。 */
    fun deleteRecord(id: String): Boolean {
        var ok = true
        runCatching { if (recordFileFor(id).exists() && !recordFileFor(id).delete()) ok = false }
        runCatching { if (imageFileFor(id).exists() && !imageFileFor(id).delete()) ok = false }
        return ok
    }

    /** 取消掃描時清理未儲存嘅暫存相（有記錄就唔郁）。 */
    fun discardUnsavedImage(receiptId: String) {
        if (recordExists(receiptId)) return
        runCatching { imageFileFor(receiptId).takeIf { it.exists() }?.delete() }
    }
}
