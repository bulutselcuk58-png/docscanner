package com.example.scanner

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.pdf.PdfDocument
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.util.Log
import com.example.core.CrashGuard
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream

object SmartRedactionHelper {

    private const val TAG = "SmartRedactionHelper"

    fun renderRedactedBitmap(
        source: Bitmap,
        items: List<DetectedPiiItem>,
        style: RedactionStyle
    ): Bitmap {
        val out = source.copy(Bitmap.Config.ARGB_8888, true)
        val selected = items.filter { it.isSelected }
        if (selected.isEmpty()) return out

        val canvas = Canvas(out)
        val w = out.width.toFloat()
        val h = out.height.toFloat()

        selected.forEach { item ->
            val left = (item.left * w).toInt().coerceIn(0, out.width - 1)
            val top = (item.top * h).toInt().coerceIn(0, out.height - 1)
            val right = (item.right * w).toInt().coerceIn(left + 2, out.width)
            val bottom = (item.bottom * h).toInt().coerceIn(top + 2, out.height)
            val boxW = (right - left).coerceAtLeast(2)
            val boxH = (bottom - top).coerceAtLeast(2)
            val dstRect = Rect(left, top, right, bottom)
            val dstRectF = RectF(dstRect)

            when (style) {
                RedactionStyle.BLACK_BAR -> {
                    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = Color.parseColor("#0B0F19")
                        this.style = Paint.Style.FILL
                    }
                    canvas.drawRoundRect(dstRectF, 6f, 6f, paint)
                }

                RedactionStyle.PIXELATE -> {
                    val crop = Bitmap.createBitmap(out, left, top, boxW, boxH)
                    val cols = (boxW / 14).coerceIn(3, 18)
                    val rows = (boxH / 10).coerceIn(2, 10)
                    val tiny = Bitmap.createScaledBitmap(crop, cols, rows, true)
                    val paint = Paint().apply {
                        isFilterBitmap = false
                        isAntiAlias = false
                    }
                    canvas.drawBitmap(tiny, null, dstRect, paint)
                    tiny.recycle()
                    crop.recycle()
                }

                RedactionStyle.BLUR_MASK -> {
                    val crop = Bitmap.createBitmap(out, left, top, boxW, boxH)
                    val tinyW = (boxW / 18).coerceIn(2, 12)
                    val tinyH = (boxH / 12).coerceIn(2, 8)
                    val tiny = Bitmap.createScaledBitmap(crop, tinyW, tinyH, true)
                    val smoothPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        isFilterBitmap = true
                    }
                    canvas.drawBitmap(tiny, null, dstRect, smoothPaint)
                    val frostPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = Color.argb(145, 226, 232, 240)
                        this.style = Paint.Style.FILL
                    }
                    canvas.drawRoundRect(dstRectF, 6f, 6f, frostPaint)
                    tiny.recycle()
                    crop.recycle()
                }
            }
        }
        return out
    }

    fun renderRedactedPreviewFile(
        context: Context,
        sourceImagePath: String,
        items: List<DetectedPiiItem>,
        style: RedactionStyle
    ): File? {
        val base = DocumentImageProcessor.loadBitmapFromFile(sourceImagePath, 1500) ?: return null
        return try {
            val redacted = renderRedactedBitmap(base, items, style)
            val cacheDir = File(context.cacheDir, "redact_previews").apply { mkdirs() }
            cacheDir.listFiles()?.forEach { old ->
                if (System.currentTimeMillis() - old.lastModified() > 15 * 60 * 1000L) {
                    old.delete()
                }
            }
            val outFile = File(cacheDir, "redact_preview_${System.currentTimeMillis()}.jpg")
            FileOutputStream(outFile).use { fos ->
                redacted.compress(Bitmap.CompressFormat.JPEG, 90, fos)
            }
            redacted.recycle()
            outFile
        } finally {
            base.recycle()
        }
    }

    fun exportRedactedPng(
        context: Context,
        sourceImagePath: String,
        items: List<DetectedPiiItem>,
        style: RedactionStyle
    ): File? {
        val base = DocumentImageProcessor.loadBitmapFromFile(sourceImagePath, 2400) ?: return null
        return try {
            val redacted = renderRedactedBitmap(base, items, style)
            val outFile = File(DocumentImageProcessor.getExportDir(context), "Sansurlu_Belge_${System.currentTimeMillis()}.png")
            FileOutputStream(outFile).use { fos ->
                redacted.compress(Bitmap.CompressFormat.PNG, 100, fos)
            }
            redacted.recycle()
            outFile
        } finally {
            base.recycle()
        }
    }

    fun getImageAspectRatio(sourceImagePath: String): Float {
        return try {
            val opts = android.graphics.BitmapFactory.Options().apply {
                inJustDecodeBounds = true
            }
            android.graphics.BitmapFactory.decodeFile(sourceImagePath, opts)
            if (opts.outWidth > 0 && opts.outHeight > 0) {
                (opts.outWidth.toFloat() / opts.outHeight.toFloat()).coerceIn(0.35f, 3.0f)
            } else {
                0.75f
            }
        } catch (e: Exception) {
            android.util.Log.w("SmartRedactionHelper", "Failed to read image aspect ratio: $sourceImagePath", e)
            0.75f
        }
    }

    /**
     * Generates an irreversible, flattened raster PDF where original pixels under redacted boxes
     * are permanently overwritten, re-encoded to strip EXIF/source metadata, and written with no
     * recoverable text, annotation, or vector overlay layers.
     */
    private fun writeFlattenedRedactedPdf(
        outputStream: java.io.OutputStream,
        sourceImagePath: String,
        items: List<DetectedPiiItem>,
        style: RedactionStyle
    ): Boolean {
        val base = DocumentImageProcessor.loadBitmapFromFile(sourceImagePath, 2200) ?: return false
        var redacted: Bitmap? = null
        var flattened: Bitmap? = null
        var pdf: PdfDocument? = null
        return try {
            redacted = renderRedactedBitmap(base, items, style)
            // Re-encode to an in-memory JPEG and decode back so no source alpha/EXIF/layer survives
            val baos = java.io.ByteArrayOutputStream()
            redacted.compress(Bitmap.CompressFormat.JPEG, 92, baos)
            val cleanBytes = baos.toByteArray()
            redacted.recycle()
            redacted = null

            flattened = android.graphics.BitmapFactory.decodeByteArray(cleanBytes, 0, cleanBytes.size)
                ?: return false

            pdf = PdfDocument()
            val pageW = 595
            val pageH = 842
            val page = pdf.startPage(PdfDocument.PageInfo.Builder(pageW, pageH, 1).create())
            val canvas = page.canvas
            canvas.drawColor(Color.WHITE)
            val margin = 20f
            val availW = pageW - margin * 2f
            val availH = pageH - margin * 2f
            val scale = minOf(availW / flattened.width.toFloat(), availH / flattened.height.toFloat())
            val drawW = flattened.width * scale
            val drawH = flattened.height * scale
            val left = (pageW - drawW) / 2f
            val top = (pageH - drawH) / 2f
            canvas.drawBitmap(flattened, null, RectF(left, top, left + drawW, top + drawH), null)
            pdf.finishPage(page)
            pdf.writeTo(outputStream)
            true
        } catch (e: Exception) {
            Log.e(TAG, "writeFlattenedRedactedPdf failed", e)
            false
        } finally {
            pdf?.close()
            flattened?.recycle()
            redacted?.recycle()
            base.recycle()
        }
    }

    fun exportRedactedPdf(
        context: Context,
        sourceImagePath: String,
        items: List<DetectedPiiItem>,
        style: RedactionStyle
    ): File? {
        val outFile = File(
            DocumentImageProcessor.getExportDir(context),
            "Sansurlu_Kalici_${System.currentTimeMillis()}.pdf"
        )
        val ok = FileOutputStream(outFile).use { fos ->
            writeFlattenedRedactedPdf(fos, sourceImagePath, items, style)
        }
        return if (ok && outFile.exists() && outFile.length() > 0L) {
            outFile
        } else {
            outFile.delete()
            null
        }
    }

    fun exportRedactedPdfToUri(
        context: Context,
        targetUri: android.net.Uri,
        sourceImagePath: String,
        items: List<DetectedPiiItem>,
        style: RedactionStyle
    ): Boolean {
        return try {
            context.contentResolver.openOutputStream(targetUri)?.use { out ->
                writeFlattenedRedactedPdf(out, sourceImagePath, items, style)
            } ?: false
        } catch (e: Exception) {
            Log.e(TAG, "exportRedactedPdfToUri failed", e)
            CrashGuard.recordException(context, "Akıllı Sansür PDF Kaydetme", e)
            false
        }
    }


    fun saveImageFileToGallery(context: Context, file: File): Boolean {
        if (!file.exists()) return false
        val resolver = context.contentResolver
        val values = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, "docscanner_sansurlu_${System.currentTimeMillis()}.png")
            put(MediaStore.Images.Media.MIME_TYPE, "image/png")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/docscanner")
                put(MediaStore.Images.Media.IS_PENDING, 1)
            }
        }
        val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values) ?: return false
        return try {
            resolver.openOutputStream(uri)?.use { out ->
                FileInputStream(file).use { input -> input.copyTo(out) }
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                values.clear()
                values.put(MediaStore.Images.Media.IS_PENDING, 0)
                resolver.update(uri, values, null, null)
            }
            true
        } catch (e: Exception) {
            Log.e(TAG, "saveImageFileToGallery failed", e)
            CrashGuard.recordException(context, "Akıllı Sansür Görsel Galeri Kaydı", e)
            resolver.delete(uri, null, null)
            false
        }
    }
}
