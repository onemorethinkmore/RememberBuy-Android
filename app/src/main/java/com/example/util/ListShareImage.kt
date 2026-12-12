package com.example.util

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.widget.Toast
import androidx.core.content.FileProvider
import com.example.data.model.ShoppingItem
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * v54.59 清單分享做圖片：將目前清單畫成一張乾淨嘅圖（唔係截圖，
 * 唔會包埋貨架底圖同導覽列），經系統分享表傳去 WhatsApp 等，
 * 屋企人唔使裝 app 都睇到。粉紅色 header 用返 app icon 嗰隻粉紅 #EC759F。
 *
 * 版面：header（記住買 · 清單名＋日期＋件數）→「待購買」逐行
 * （方格＋貨名＋數量單位＋店舖標籤）→「已購買」逐行（灰色刪除線）
 * → footer。長清單張圖跟住高；最多畫 [MAX_ITEMS] 件，超出就喺尾
 * 註明仲有幾多件，唔會整爆記憶體。
 */
object ListShareImage {

    const val MAX_ITEMS = 300
    private const val WIDTH = 1080
    private const val MARGIN = 64f
    private const val HEADER_HEIGHT = 230f
    private const val SECTION_HEIGHT = 84f
    private const val ROW_HEIGHT = 92f
    private const val FOOTER_HEIGHT = 110f

    private val PINK = 0xFFEC759F.toInt()
    private val INK = 0xFF2B2B2B.toInt()
    private val MUTED = 0xFF8B94A1.toInt()
    private val LINE = 0xFFE8E2DC.toInt()
    private val WHITE = 0xFFFFFFFF.toInt()

    /** 分享圖入面一行嘅純文字內容（方便測試排版邏輯）。 */
    data class ShareRow(
        val name: String,
        val detail: String, // 「2 包 · 惠康」；冇就空
        val purchased: Boolean
    )

    fun shareRows(items: List<ShoppingItem>): List<ShareRow> {
        val sorted = items.sortedWith(
            compareBy<ShoppingItem> { it.isPurchased }
                .thenBy { it.category }
                .thenBy { it.name }
        )
        return sorted.map { item ->
            val qty = "${item.quantity} ${item.unit}".trim()
            val detail = listOf(qty, item.storeName.trim())
                .filter { it.isNotBlank() }
                .joinToString(" · ")
            ShareRow(name = item.name, detail = detail, purchased = item.isPurchased)
        }
    }

    fun buildBitmap(
        listName: String,
        items: List<ShoppingItem>,
        lang: AppLanguage,
        nowMillis: Long = System.currentTimeMillis()
    ): Bitmap {
        val rows = shareRows(items)
        val shown = rows.take(MAX_ITEMS)
        val hiddenCount = rows.size - shown.size
        val toBuy = shown.filter { !it.purchased }
        val bought = shown.filter { it.purchased }

        val namePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = INK; textSize = 46f; typeface = Typeface.DEFAULT
        }
        // 先量度每行貨名要幾多行（長名自動換行，行高跟住加）
        fun rowHeight(row: ShareRow): Float {
            val avail = WIDTH - MARGIN * 2 - 76f - 300f // 減方格同右邊詳情
            val lines = wrapText(row.name, namePaint, avail.coerceAtLeast(200f)).size
            return ROW_HEIGHT + (lines - 1).coerceAtLeast(0) * 56f
        }
        var height = HEADER_HEIGHT + FOOTER_HEIGHT + 32f
        if (toBuy.isNotEmpty()) height += SECTION_HEIGHT + toBuy.sumOf { rowHeight(it).toDouble() }.toFloat()
        if (bought.isNotEmpty()) height += SECTION_HEIGHT + bought.sumOf { rowHeight(it).toDouble() }.toFloat()
        if (hiddenCount > 0) height += 72f
        val bitmapHeight = height.toInt().coerceIn(480, 16000)

        val bitmap = Bitmap.createBitmap(WIDTH, bitmapHeight, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.drawColor(WHITE)

        // Header：粉紅底＋清單名＋日期件數
        val headerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = PINK }
        canvas.drawRect(0f, 0f, WIDTH.toFloat(), HEADER_HEIGHT, headerPaint)
        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = WHITE; textSize = 64f; typeface = Typeface.DEFAULT_BOLD
        }
        val appName = if (lang == AppLanguage.EN) "RememberBuy" else "記住買"
        val title = "$appName · $listName"
        canvas.drawText(
            ellipsize(title, titlePaint, WIDTH - MARGIN * 2),
            MARGIN, 108f, titlePaint
        )
        val dateText = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(nowMillis))
        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = WHITE; textSize = 40f; alpha = 235
        }
        val counts = if (lang == AppLanguage.EN) {
            "$dateText · ${rows.count { !it.purchased }} to buy · ${rows.count { it.purchased }} bought"
        } else {
            "$dateText · 待購買 ${rows.count { !it.purchased }} 件 · 已購買 ${rows.count { it.purchased }} 件"
        }
        canvas.drawText(counts, MARGIN, 178f, subPaint)

        var y = HEADER_HEIGHT + 16f
        val sectionPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = PINK; textSize = 44f; typeface = Typeface.DEFAULT_BOLD
        }
        val detailPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = MUTED; textSize = 40f; textAlign = Paint.Align.RIGHT
        }
        val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = LINE; strokeWidth = 2f }
        val boxPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = MUTED; style = Paint.Style.STROKE; strokeWidth = 4f
        }
        val checkPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFF18B26B.toInt(); style = Paint.Style.STROKE
            strokeWidth = 7f; strokeCap = Paint.Cap.ROUND
        }

        fun drawSection(title: String, sectionRows: List<ShareRow>) {
            if (sectionRows.isEmpty()) return
            canvas.drawText(title, MARGIN, y + 58f, sectionPaint)
            y += SECTION_HEIGHT
            for (row in sectionRows) {
                val rh = rowHeight(row)
                val baseline = y + 60f
                // 方格（已購就打剔）
                val box = RectF(MARGIN, baseline - 40f, MARGIN + 48f, baseline + 8f)
                canvas.drawRoundRect(box, 10f, 10f, boxPaint)
                if (row.purchased) {
                    canvas.drawLine(box.left + 9f, box.centerY(), box.centerX() - 2f, box.bottom - 10f, checkPaint)
                    canvas.drawLine(box.centerX() - 2f, box.bottom - 10f, box.right - 7f, box.top + 10f, checkPaint)
                }
                val paint = Paint(namePaint).apply {
                    if (row.purchased) {
                        color = MUTED
                        flags = flags or Paint.STRIKE_THRU_TEXT_FLAG
                    }
                }
                val avail = WIDTH - MARGIN * 2 - 76f - 300f
                wrapText(row.name, paint, avail.coerceAtLeast(200f))
                    .forEachIndexed { i, line ->
                        canvas.drawText(line, MARGIN + 76f, baseline + i * 56f, paint)
                    }
                if (row.detail.isNotBlank()) {
                    canvas.drawText(row.detail, WIDTH - MARGIN, baseline, detailPaint)
                }
                y += rh
                canvas.drawLine(MARGIN, y - 8f, WIDTH - MARGIN, y - 8f, linePaint)
            }
        }

        drawSection(
            if (lang == AppLanguage.EN) "To Buy" else "待購買",
            toBuy
        )
        drawSection(
            if (lang == AppLanguage.EN) "Purchased" else "已購買",
            bought
        )
        if (hiddenCount > 0) {
            val morePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = MUTED; textSize = 40f }
            val moreText = if (lang == AppLanguage.EN) "…and $hiddenCount more item(s)"
            else "…仲有 $hiddenCount 件"
            canvas.drawText(moreText, MARGIN, y + 52f, morePaint)
            y += 72f
        }

        // Footer
        val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = MUTED; textSize = 36f; textAlign = Paint.Align.CENTER
        }
        canvas.drawText(
            if (lang == AppLanguage.EN) "Shared from RememberBuy" else "由「記住買」分享",
            WIDTH / 2f, bitmapHeight - 44f, footerPaint
        )
        return bitmap
    }

    private fun wrapText(text: String, paint: Paint, maxWidth: Float): List<String> {
        if (text.isBlank()) return listOf("")
        val lines = mutableListOf<String>()
        var rest = text
        while (rest.isNotEmpty()) {
            val count = paint.breakText(rest, true, maxWidth, null)
            if (count <= 0) break
            lines.add(rest.substring(0, count))
            rest = rest.substring(count)
            if (lines.size >= 3) {
                if (rest.isNotEmpty()) {
                    lines[lines.lastIndex] = ellipsize(lines.last() + rest, paint, maxWidth)
                }
                break
            }
        }
        return lines.ifEmpty { listOf(text) }
    }

    private fun ellipsize(text: String, paint: Paint, maxWidth: Float): String {
        if (paint.measureText(text) <= maxWidth) return text
        var end = paint.breakText(text, true, maxWidth - paint.measureText("…"), null)
        if (end < 0) end = 0
        return text.substring(0, end) + "…"
    }

    /** 整圖、寫入 cache、開系統分享表；空清單就提示，唔開分享表。 */
    fun shareListAsImage(
        context: Context,
        listName: String,
        items: List<ShoppingItem>,
        lang: AppLanguage
    ) {
        if (items.isEmpty()) {
            Toast.makeText(context, Strings.shareListImageEmpty(lang), Toast.LENGTH_SHORT).show()
            return
        }
        try {
            val bitmap = buildBitmap(listName, items, lang)
            val dir = File(context.cacheDir, "list_share").apply { mkdirs() }
            val file = File(dir, "rememberbuy-list-${System.currentTimeMillis()}.png")
            FileOutputStream(file).use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
            }
            bitmap.recycle()
            val uri = FileProvider.getUriForFile(
                context, "${context.packageName}.fileprovider", file
            )
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "image/png"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, listName)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(
                Intent.createChooser(intent, Strings.shareListImage(lang))
            )
        } catch (_: ActivityNotFoundException) {
            Toast.makeText(context, Strings.receiptShareUnavailableMsg(lang), Toast.LENGTH_SHORT).show()
        } catch (_: Exception) {
            Toast.makeText(context, Strings.shareListImageFailed(lang), Toast.LENGTH_LONG).show()
        }
    }
}
