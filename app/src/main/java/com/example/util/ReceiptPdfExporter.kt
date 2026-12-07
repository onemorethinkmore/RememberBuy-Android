package com.example.util

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import com.example.data.model.ScannedReceipt
import java.io.ByteArrayOutputStream
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * v54.19 「收據掃描入單」：將收據輸出做 PDF（Android PdfDocument，唔使新 dependency）。
 *
 * 第 1 頁：店名、日期、商品表（名、數量、單價、行總價）、合計、備註。
 * 第 2 頁（如有相片）：收據原相。
 */
object ReceiptPdfExporter {
    private const val PAGE_W = 595
    private const val PAGE_H = 842
    private const val MARGIN = 48f

    fun buildPdf(receipt: ScannedReceipt, imageFile: File?): ByteArray {
        val doc = PdfDocument()
        try {
            drawSummaryPage(doc, receipt)
            if (imageFile != null && imageFile.exists()) {
                drawPhotoPage(doc, imageFile)
            }
            val out = ByteArrayOutputStream()
            doc.writeTo(out)
            return out.toByteArray()
        } finally {
            doc.close()
        }
    }

    fun pdfFileName(receipt: ScannedReceipt): String {
        val stamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.getDefault())
            .format(Date(receipt.createdAtMillis))
        val store = receipt.storeName.ifBlank { "receipt" }
            .replace(Regex("[^A-Za-z0-9\\u4e00-\\u9fa5_-]"), "")
            .take(20).ifBlank { "receipt" }
        return "Receipt_${store}_$stamp.pdf"
    }

    private fun titlePaint() = Paint().apply {
        color = Color.BLACK
        textSize = 20f
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        isAntiAlias = true
    }

    private fun bodyPaint(bold: Boolean = false) = Paint().apply {
        color = Color.BLACK
        textSize = 12f
        typeface = if (bold) Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        else Typeface.DEFAULT
        isAntiAlias = true
    }

    private fun mutedPaint() = Paint().apply {
        color = Color.DKGRAY
        textSize = 11f
        isAntiAlias = true
    }

    private fun money(value: Double?): String =
        if (value == null) "—" else "$${String.format(Locale.US, "%.2f", value)}"

    private fun drawSummaryPage(doc: PdfDocument, receipt: ScannedReceipt) {
        val pageInfo = PdfDocument.PageInfo.Builder(PAGE_W, PAGE_H, 1).create()
        val page = doc.startPage(pageInfo)
        val canvas = page.canvas
        var y = MARGIN + 8f

        val storeLabel = receipt.storeName.ifBlank { "掃描結果" }
        canvas.drawText("收據掃描 — $storeLabel", MARGIN, y, titlePaint())
        y += 30f
        val dateLabel = when {
            receipt.dateText.isNotBlank() -> receipt.dateText
            else -> SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault())
                .format(Date(receipt.createdAtMillis))
        }
        canvas.drawText("日期：$dateLabel", MARGIN, y, mutedPaint())
        y += 28f

        // 表頭
        val colName = MARGIN
        val colQty = 340f
        val colUnit = 400f
        val colTotal = 470f
        canvas.drawText("商品", colName, y, bodyPaint(bold = true))
        canvas.drawText("數量", colQty, y, bodyPaint(bold = true))
        canvas.drawText("單價", colUnit, y, bodyPaint(bold = true))
        canvas.drawText("總價", colTotal, y, bodyPaint(bold = true))
        y += 8f
        canvas.drawLine(MARGIN, y, PAGE_W - MARGIN, y, Paint().apply { color = Color.LTGRAY; strokeWidth = 1f })
        y += 22f

        for (line in receipt.lines) {
            if (y > PAGE_H - 90f) break // 超出第 1 頁嘅行唔印（相片頁唔重印表）
            canvas.drawText(line.name.take(28), colName, y, bodyPaint())
            canvas.drawText("x${line.quantity}", colQty, y, bodyPaint())
            canvas.drawText(money(line.unitPrice), colUnit, y, bodyPaint())
            canvas.drawText(money(line.effectiveTotal()), colTotal, y, bodyPaint())
            y += 20f
        }

        y += 6f
        canvas.drawLine(MARGIN, y, PAGE_W - MARGIN, y, Paint().apply { color = Color.LTGRAY; strokeWidth = 1f })
        y += 26f
        val totalLabel = receipt.displayTotal()
        canvas.drawText("合計", colName, y, bodyPaint(bold = true))
        canvas.drawText(money(totalLabel), colTotal, y, bodyPaint(bold = true))
        y += 30f
        canvas.drawText("價錢已記錄為實付價錢（記住買 v54.19 收據掃描）", MARGIN, y, mutedPaint())
        doc.finishPage(page)
    }

    private fun drawPhotoPage(doc: PdfDocument, imageFile: File) {
        val bitmap = runCatching {
            BitmapFactory.decodeFile(imageFile.absolutePath)
        }.getOrNull() ?: return
        try {
            val pageInfo = PdfDocument.PageInfo.Builder(PAGE_W, PAGE_H, 2).create()
            val page = doc.startPage(pageInfo)
            val canvas: Canvas = page.canvas
            val maxW = PAGE_W - MARGIN * 2
            val maxH = PAGE_H - MARGIN * 2 - 30f
            val scale = minOf(maxW / bitmap.width, maxH / bitmap.height, 1f)
            val w = (bitmap.width * scale).toInt().coerceAtLeast(1)
            val h = (bitmap.height * scale).toInt().coerceAtLeast(1)
            val scaled = Bitmap.createScaledBitmap(bitmap, w, h, true)
            canvas.drawBitmap(scaled, MARGIN, MARGIN + 24f, null)
            canvas.drawText("收據原相", MARGIN, MARGIN + 8f, bodyPaint(bold = true))
            if (scaled !== bitmap) scaled.recycle()
            doc.finishPage(page)
        } finally {
            if (!bitmap.isRecycled) bitmap.recycle()
        }
    }
}
