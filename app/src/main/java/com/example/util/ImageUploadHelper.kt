package com.example.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ImageDecoder
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import android.os.Build
import android.os.SystemClock
import android.util.Log
import androidx.core.content.FileProvider
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.nio.ByteBuffer
import java.util.Locale
import kotlin.math.max
import kotlin.math.roundToInt

data class PreparedProductImage(
    val jpegBytes: ByteArray?,
    val fallbackBitmap: Bitmap? = null,
    val mimeType: String = "image/jpeg",
    val originalWidth: Int,
    val originalHeight: Int,
    val originalBytes: Long,
    val processedWidth: Int,
    val processedHeight: Int,
    val processedBytes: Long,
    val jpegQuality: Int,
    val usedFallbackOriginal: Boolean,
    val debugSummary: String
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is PreparedProductImage) return false
        return jpegBytes.contentEquals(other.jpegBytes) &&
            fallbackBitmap == other.fallbackBitmap &&
            mimeType == other.mimeType &&
            originalWidth == other.originalWidth &&
            originalHeight == other.originalHeight &&
            originalBytes == other.originalBytes &&
            processedWidth == other.processedWidth &&
            processedHeight == other.processedHeight &&
            processedBytes == other.processedBytes &&
            jpegQuality == other.jpegQuality &&
            usedFallbackOriginal == other.usedFallbackOriginal &&
            debugSummary == other.debugSummary
    }

    override fun hashCode(): Int {
        var result = jpegBytes?.contentHashCode() ?: 0
        result = 31 * result + (fallbackBitmap?.hashCode() ?: 0)
        result = 31 * result + mimeType.hashCode()
        result = 31 * result + originalWidth
        result = 31 * result + originalHeight
        result = 31 * result + originalBytes.hashCode()
        result = 31 * result + processedWidth
        result = 31 * result + processedHeight
        result = 31 * result + processedBytes.hashCode()
        result = 31 * result + jpegQuality
        result = 31 * result + usedFallbackOriginal.hashCode()
        result = 31 * result + debugSummary.hashCode()
        return result
    }
}

object ImageUploadHelper {
    private const val TAG = "ImageUploadHelper"
    private const val CAMERA_DIR = "camera_photos"
    private const val MAX_AGE_MS = 15 * 60 * 1000L

    const val MAX_LONG_EDGE_PX = 1280
    const val DEFAULT_JPEG_QUALITY = 78
    const val TARGET_MAX_BYTES = 800 * 1024L
    const val MIN_READABLE_JPEG_QUALITY = 60

    fun createTempCameraUri(context: Context): Uri? {
        return try {
            val dir = File(context.cacheDir, CAMERA_DIR).apply { mkdirs() }
            cleanupOldTempPhotos(dir)
            val file = File(dir, "scan_${System.currentTimeMillis()}.jpg")
            FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )
        } catch (e: Exception) {
            Log.e(TAG, "Failed to create temp camera URI", e)
            null
        }
    }

    private fun cleanupOldTempPhotos(dir: File) {
        val cutoff = System.currentTimeMillis() - MAX_AGE_MS
        dir.listFiles()?.forEach { file ->
            if (file.isFile && file.lastModified() < cutoff) {
                runCatching { file.delete() }
            }
        }
    }

    /**
     * Preserves aspect ratio while capping the longest edge to [maxEdge].
     * Never upscales images that are already smaller than or equal to [maxEdge].
     */
    fun computeScaledDimensions(
        width: Int,
        height: Int,
        maxEdge: Int = MAX_LONG_EDGE_PX
    ): Pair<Int, Int> {
        if (width <= 0 || height <= 0 || maxEdge <= 0) return width to height
        val longestSide = max(width, height)
        if (longestSide <= maxEdge) {
            return width to height
        }
        val scale = maxEdge.toFloat() / longestSide.toFloat()
        val targetW = (width * scale).roundToInt().coerceAtLeast(1)
        val targetH = (height * scale).roundToInt().coerceAtLeast(1)
        return targetW to targetH
    }

    fun formatSizeKb(bytes: Long): String {
        if (bytes <= 0L) return "未知"
        val kb = bytes / 1024.0
        return if (kb >= 1024.0) {
            String.format(Locale.US, "%.2f MB (%.0f KB)", kb / 1024.0, kb)
        } else {
            String.format(Locale.US, "%.1f KB", kb)
        }
    }

    /**
     * Prepares a locally compressed JPEG payload before uploading to Gemini:
     * 1. Preserves aspect ratio and scales longest side to <= 1280px (never upscaling).
     * 2. Converts to JPEG at quality ~78% (and adapts gently down to >=60% only if >800KB).
     * 3. Falls back to the original image if compression fails, and logs before/after stats.
     */
    fun prepareCompressedImageForAi(
        context: Context,
        uri: Uri,
        maxDimension: Int = MAX_LONG_EDGE_PX,
        initialQuality: Int = DEFAULT_JPEG_QUALITY
    ): PreparedProductImage? {
        val startMs = SystemClock.elapsedRealtime()
        val afdBytes = runCatching {
            context.contentResolver.openAssetFileDescriptor(uri, "r")?.use { it.length } ?: -1L
        }.getOrDefault(-1L)

        // When AssetFileDescriptor length is unknown (e.g., cloud Photo Picker streams), read once
        // into memory so bounds/EXIF/decode/fallback never reopen the remote stream 4 times.
        val cachedUriBytes = if (afdBytes <= 0L) readAllBytes(context, uri) else null
        val originalBytes = when {
            afdBytes > 0L -> afdBytes
            cachedUriBytes != null -> cachedUriBytes.size.toLong()
            else -> -1L
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val fastDecoded = trySinglePassImageDecoder(
                context = context,
                uri = uri,
                cachedBytes = cachedUriBytes,
                originalBytes = originalBytes,
                maxDimension = maxDimension,
                initialQuality = initialQuality,
                startMs = startMs
            )
            if (fastDecoded != null) {
                return fastDecoded
            }
        }

        val boundsOptions = BitmapFactory.Options().apply {
            inJustDecodeBounds = true
        }
        try {
            if (cachedUriBytes != null) {
                BitmapFactory.decodeByteArray(cachedUriBytes, 0, cachedUriBytes.size, boundsOptions)
            } else {
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    BitmapFactory.decodeStream(stream, null, boundsOptions)
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to read image bounds", e)
        }

        val rawW = boundsOptions.outWidth
        val rawH = boundsOptions.outHeight
        if (rawW <= 0 || rawH <= 0) {
            val rawOriginal = cachedUriBytes ?: readAllBytes(context, uri)
            if (rawOriginal != null && rawOriginal.isNotEmpty()) {
                val mime = context.contentResolver.getType(uri)?.takeIf { it.startsWith("image/") } ?: "image/jpeg"
                val summary = "無法解析尺寸，直接回退原圖 (${formatSizeKb(rawOriginal.size.toLong())}, $mime)"
                Log.w(TAG, "[ImageCompression] $summary")
                return PreparedProductImage(
                    jpegBytes = rawOriginal,
                    fallbackBitmap = null,
                    mimeType = mime,
                    originalWidth = 0,
                    originalHeight = 0,
                    originalBytes = originalBytes.takeIf { it > 0L } ?: rawOriginal.size.toLong(),
                    processedWidth = 0,
                    processedHeight = 0,
                    processedBytes = rawOriginal.size.toLong(),
                    jpegQuality = 100,
                    usedFallbackOriginal = true,
                    debugSummary = summary
                )
            }
            return null
        }

        val skipExif = boundsOptions.outMimeType.equals("image/png", ignoreCase = true)
        val orientation = if (skipExif) {
            ExifInterface.ORIENTATION_NORMAL
        } else {
            runCatching {
                if (cachedUriBytes != null) {
                    ByteArrayInputStream(cachedUriBytes).use { stream ->
                        ExifInterface(stream).getAttributeInt(
                            ExifInterface.TAG_ORIENTATION,
                            ExifInterface.ORIENTATION_NORMAL
                        )
                    }
                } else {
                    context.contentResolver.openInputStream(uri)?.use { stream ->
                        ExifInterface(stream).getAttributeInt(
                            ExifInterface.TAG_ORIENTATION,
                            ExifInterface.ORIENTATION_NORMAL
                        )
                    }
                }
            }.getOrNull() ?: ExifInterface.ORIENTATION_NORMAL
        }

        val swapAxes = orientation == ExifInterface.ORIENTATION_ROTATE_90 ||
            orientation == ExifInterface.ORIENTATION_ROTATE_270 ||
            orientation == ExifInterface.ORIENTATION_TRANSPOSE ||
            orientation == ExifInterface.ORIENTATION_TRANSVERSE
        val origUprightW = if (swapAxes) rawH else rawW
        val origUprightH = if (swapAxes) rawW else rawH

        var decodedBitmap: Bitmap? = null
        return try {
            var inSampleSize = 1
            while (max(rawW / (inSampleSize * 2), rawH / (inSampleSize * 2)) >= maxDimension) {
                inSampleSize *= 2
            }
            val decodeOptions = BitmapFactory.Options().apply {
                this.inSampleSize = inSampleSize
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            val sampled = if (cachedUriBytes != null) {
                BitmapFactory.decodeByteArray(cachedUriBytes, 0, cachedUriBytes.size, decodeOptions)
            } else {
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    BitmapFactory.decodeStream(stream, null, decodeOptions)
                }
            } ?: throw IllegalStateException("BitmapFactory decode returned null")

            val upright = applyExifOrientation(sampled, orientation)
            if (upright !== sampled) {
                sampled.recycle()
            }
            decodedBitmap = upright

            compressBitmapWithStats(
                sourceBitmap = upright,
                originalWidth = origUprightW,
                originalHeight = origUprightH,
                originalBytes = originalBytes,
                maxDimension = maxDimension,
                initialQuality = initialQuality,
                recycleSourceWhenDone = true,
                startMs = startMs
            )
        } catch (e: Exception) {
            Log.w(TAG, "[ImageCompression] Compression failed, attempting original image fallback", e)
            val fallbackBytes = cachedUriBytes ?: readAllBytes(context, uri)
            if (fallbackBytes != null && fallbackBytes.isNotEmpty()) {
                decodedBitmap?.let { if (!it.isRecycled) it.recycle() }
                val mime = context.contentResolver.getType(uri)?.takeIf { it.startsWith("image/") } ?: "image/jpeg"
                val sizeVal = originalBytes.takeIf { it > 0L } ?: fallbackBytes.size.toLong()
                val summary = "壓縮失敗，回退原圖: ${origUprightW}x${origUprightH} (${formatSizeKb(sizeVal)}, $mime)"
                Log.w(TAG, "[ImageCompression] $summary")
                PreparedProductImage(
                    jpegBytes = fallbackBytes,
                    fallbackBitmap = null,
                    mimeType = mime,
                    originalWidth = origUprightW,
                    originalHeight = origUprightH,
                    originalBytes = sizeVal,
                    processedWidth = origUprightW,
                    processedHeight = origUprightH,
                    processedBytes = fallbackBytes.size.toLong(),
                    jpegQuality = 100,
                    usedFallbackOriginal = true,
                    debugSummary = summary
                )
            } else if (decodedBitmap != null && !decodedBitmap.isRecycled) {
                val summary = "壓縮失敗，回退解碼原圖: ${decodedBitmap.width}x${decodedBitmap.height} (${formatSizeKb(originalBytes)})"
                Log.w(TAG, "[ImageCompression] $summary")
                PreparedProductImage(
                    jpegBytes = null,
                    fallbackBitmap = decodedBitmap,
                    mimeType = "image/jpeg",
                    originalWidth = origUprightW,
                    originalHeight = origUprightH,
                    originalBytes = originalBytes,
                    processedWidth = decodedBitmap.width,
                    processedHeight = decodedBitmap.height,
                    processedBytes = originalBytes,
                    jpegQuality = 100,
                    usedFallbackOriginal = true,
                    debugSummary = summary
                )
            } else {
                null
            }
        }
    }

    private fun trySinglePassImageDecoder(
        context: Context,
        uri: Uri,
        cachedBytes: ByteArray?,
        originalBytes: Long,
        maxDimension: Int,
        initialQuality: Int,
        startMs: Long
    ): PreparedProductImage? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) return null
        var decoded: Bitmap? = null
        return try {
            val source = if (cachedBytes != null) {
                ImageDecoder.createSource(ByteBuffer.wrap(cachedBytes))
            } else {
                ImageDecoder.createSource(context.contentResolver, uri)
            }
            var origW = 0
            var origH = 0
            decoded = ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                origW = info.size.width
                origH = info.size.height
                val (targetW, targetH) = computeScaledDimensions(origW, origH, maxDimension)
                if (targetW > 0 && targetH > 0 && (targetW != origW || targetH != origH)) {
                    decoder.setTargetSize(targetW, targetH)
                }
            }
            if (origW <= 0 || origH <= 0) {
                origW = decoded.width
                origH = decoded.height
            }
            compressBitmapWithStats(
                sourceBitmap = decoded,
                originalWidth = origW,
                originalHeight = origH,
                originalBytes = originalBytes,
                maxDimension = maxDimension,
                initialQuality = initialQuality,
                recycleSourceWhenDone = true,
                startMs = startMs
            )
        } catch (t: Throwable) {
            decoded?.let { if (!it.isRecycled) it.recycle() }
            Log.d(TAG, "ImageDecoder fast path skipped, falling back to BitmapFactory: ${t.message}")
            null
        }
    }

    fun prepareCompressedBitmapForAi(
        bitmap: Bitmap,
        maxDimension: Int = MAX_LONG_EDGE_PX,
        initialQuality: Int = DEFAULT_JPEG_QUALITY
    ): PreparedProductImage {
        val startMs = SystemClock.elapsedRealtime()
        val estimatedBytes = bitmap.allocationByteCount.toLong()
        return try {
            compressBitmapWithStats(
                sourceBitmap = bitmap,
                originalWidth = bitmap.width,
                originalHeight = bitmap.height,
                originalBytes = estimatedBytes,
                maxDimension = maxDimension,
                initialQuality = initialQuality,
                recycleSourceWhenDone = false,
                startMs = startMs
            )
        } catch (e: Exception) {
            val summary = "壓縮失敗，回退原圖 Bitmap: ${bitmap.width}x${bitmap.height} (${formatSizeKb(estimatedBytes)})"
            Log.w(TAG, "[ImageCompression] $summary", e)
            PreparedProductImage(
                jpegBytes = null,
                fallbackBitmap = bitmap,
                mimeType = "image/jpeg",
                originalWidth = bitmap.width,
                originalHeight = bitmap.height,
                originalBytes = estimatedBytes,
                processedWidth = bitmap.width,
                processedHeight = bitmap.height,
                processedBytes = estimatedBytes,
                jpegQuality = 100,
                usedFallbackOriginal = true,
                debugSummary = summary
            )
        }
    }

    private fun compressBitmapWithStats(
        sourceBitmap: Bitmap,
        originalWidth: Int,
        originalHeight: Int,
        originalBytes: Long,
        maxDimension: Int,
        initialQuality: Int,
        recycleSourceWhenDone: Boolean,
        startMs: Long = SystemClock.elapsedRealtime()
    ): PreparedProductImage {
        val (targetW, targetH) = computeScaledDimensions(
            width = sourceBitmap.width,
            height = sourceBitmap.height,
            maxEdge = maxDimension
        )
        val scaledBitmap = if (targetW != sourceBitmap.width || targetH != sourceBitmap.height) {
            Bitmap.createScaledBitmap(sourceBitmap, targetW, targetH, true).also {
                if (recycleSourceWhenDone && it !== sourceBitmap && !sourceBitmap.isRecycled) {
                    sourceBitmap.recycle()
                }
            }
        } else {
            sourceBitmap
        }

        val jpegSource = flattenAlphaIfNeeded(scaledBitmap)
        if (jpegSource !== scaledBitmap && (recycleSourceWhenDone || scaledBitmap !== sourceBitmap) && !scaledBitmap.isRecycled) {
            scaledBitmap.recycle()
        }

        return try {
            var quality = initialQuality.coerceIn(MIN_READABLE_JPEG_QUALITY, 95)
            var compressedBytes = encodeJpeg(jpegSource, quality)
                ?: throw IllegalStateException("JPEG compression produced empty output")

            while (compressedBytes.size > TARGET_MAX_BYTES && quality > MIN_READABLE_JPEG_QUALITY) {
                quality = (quality - 6).coerceAtLeast(MIN_READABLE_JPEG_QUALITY)
                val nextBytes = encodeJpeg(jpegSource, quality)
                if (nextBytes != null && nextBytes.isNotEmpty()) {
                    compressedBytes = nextBytes
                } else {
                    break
                }
            }

            val finalW = jpegSource.width
            val finalH = jpegSource.height
            val finalBytesLen = compressedBytes.size.toLong()
            val elapsedMs = (SystemClock.elapsedRealtime() - startMs).coerceAtLeast(0L)
            val summary = "壓縮前: ${originalWidth}x${originalHeight} (${formatSizeKb(originalBytes)}) -> 壓縮後: ${finalW}x${finalH} (${formatSizeKb(finalBytesLen)}), JPEG q=$quality"
            Log.i(TAG, "[ImageCompression] $summary (${elapsedMs}ms)")

            PreparedProductImage(
                jpegBytes = compressedBytes,
                fallbackBitmap = null,
                mimeType = "image/jpeg",
                originalWidth = originalWidth,
                originalHeight = originalHeight,
                originalBytes = originalBytes,
                processedWidth = finalW,
                processedHeight = finalH,
                processedBytes = finalBytesLen,
                jpegQuality = quality,
                usedFallbackOriginal = false,
                debugSummary = summary
            )
        } finally {
            if ((recycleSourceWhenDone || jpegSource !== sourceBitmap) && !jpegSource.isRecycled) {
                jpegSource.recycle()
            }
        }
    }

    private fun flattenAlphaIfNeeded(bitmap: Bitmap): Bitmap {
        if (!bitmap.hasAlpha()) return bitmap
        val flattened = Bitmap.createBitmap(bitmap.width, bitmap.height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(flattened)
        canvas.drawColor(Color.WHITE)
        canvas.drawBitmap(bitmap, 0f, 0f, null)
        return flattened
    }

    private fun encodeJpeg(bitmap: Bitmap, quality: Int): ByteArray? {
        val baos = ByteArrayOutputStream(96 * 1024)
        val ok = bitmap.compress(Bitmap.CompressFormat.JPEG, quality, baos)
        val bytes = baos.toByteArray()
        return if (ok && bytes.isNotEmpty()) bytes else null
    }

    private fun readAllBytes(context: Context, uri: Uri): ByteArray? {
        return runCatching {
            context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
        }.getOrNull()
    }

    /**
     * Decodes a downscaled upright Bitmap (<= maxDimension px on its longest side)
     * from a camera capture or Photo Picker content Uri so multimodal payloads stay lightweight.
     */
    fun decodeDownscaledBitmap(
        context: Context,
        uri: Uri,
        maxDimension: Int = MAX_LONG_EDGE_PX
    ): Bitmap? {
        return try {
            val boundsOptions = BitmapFactory.Options().apply {
                inJustDecodeBounds = true
            }
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, boundsOptions)
            }

            val srcWidth = boundsOptions.outWidth
            val srcHeight = boundsOptions.outHeight
            if (srcWidth <= 0 || srcHeight <= 0) {
                return null
            }

            var inSampleSize = 1
            while (max(srcWidth / (inSampleSize * 2), srcHeight / (inSampleSize * 2)) >= maxDimension) {
                inSampleSize *= 2
            }

            val decodeOptions = BitmapFactory.Options().apply {
                this.inSampleSize = inSampleSize
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            val sampled = context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, decodeOptions)
            } ?: return null

            val orientation = context.contentResolver.openInputStream(uri)?.use { stream ->
                ExifInterface(stream).getAttributeInt(
                    ExifInterface.TAG_ORIENTATION,
                    ExifInterface.ORIENTATION_NORMAL
                )
            } ?: ExifInterface.ORIENTATION_NORMAL

            val upright = applyExifOrientation(sampled, orientation)
            if (upright !== sampled) {
                sampled.recycle()
            }

            val (targetW, targetH) = computeScaledDimensions(upright.width, upright.height, maxDimension)
            if (targetW != upright.width || targetH != upright.height) {
                val scaled = Bitmap.createScaledBitmap(upright, targetW, targetH, true)
                if (scaled !== upright) {
                    upright.recycle()
                }
                scaled
            } else {
                upright
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to decode selected image", e)
            null
        }
    }

    private fun applyExifOrientation(bitmap: Bitmap, orientation: Int): Bitmap {
        val matrix = Matrix()
        when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
            ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
            ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.postScale(-1f, 1f)
            ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.postScale(1f, -1f)
            ExifInterface.ORIENTATION_TRANSPOSE -> {
                matrix.postRotate(90f)
                matrix.postScale(-1f, 1f)
            }
            ExifInterface.ORIENTATION_TRANSVERSE -> {
                matrix.postRotate(270f)
                matrix.postScale(-1f, 1f)
            }
            else -> return bitmap
        }
        return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
    }
}
