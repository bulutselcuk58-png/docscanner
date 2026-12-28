package com.example.scanner

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.util.Log
import com.example.core.CrashGuard
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel
import java.io.File
import java.io.FileOutputStream

data class QrArchiveLabelData(
    val title: String,
    val archiveCode: String,
    val categoryLabel: String,
    val statusLabel: String = "",
    val statusColorArgb: Int = Color.parseColor("#0F766E"),
    val dateText: String = "",
    val pageCount: Int = 0,
    val shelfLocation: String = "",
    val note: String = "",
    val qrPayload: String
)

object QrArchiveLabelHelper {

    private const val TAG = "QrArchiveLabelHelper"

    fun generateQrBitmap(payload: String, sizePx: Int = 520, context: Context? = null): Bitmap? {
        return try {
            val hints = mapOf(
                EncodeHintType.CHARACTER_SET to "UTF-8",
                EncodeHintType.MARGIN to 1,
                EncodeHintType.ERROR_CORRECTION to ErrorCorrectionLevel.M
            )
            val matrix = QRCodeWriter().encode(
                payload.ifBlank { "docscanner" },
                BarcodeFormat.QR_CODE,
                sizePx,
                sizePx,
                hints
            )
            val pixels = IntArray(sizePx * sizePx)
            for (y in 0 until sizePx) {
                val offset = y * sizePx
                for (x in 0 until sizePx) {
                    pixels[offset + x] = if (matrix.get(x, y)) Color.BLACK else Color.WHITE
                }
            }
            Bitmap.createBitmap(pixels, sizePx, sizePx, Bitmap.Config.ARGB_8888)
        } catch (e: Exception) {
            Log.e(TAG, "QR encode failed", e)
            context?.let { CrashGuard.recordException(it, "QR Kod Oluşturma", e) }
            null
        }
    }

    /**
     * Renders a crisp horizontal sticker-style archive label (PNG bitmap) suitable for previewing and sharing.
     */
    fun renderLabelBitmap(
        data: QrArchiveLabelData,
        widthPx: Int = 1200,
        heightPx: Int = 640,
        context: Context? = null
    ): Bitmap {
        val bmp = Bitmap.createBitmap(widthPx, heightPx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        canvas.drawColor(Color.WHITE)

        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0F172A")
            style = Paint.Style.STROKE
            strokeWidth = 6f
        }
        canvas.drawRoundRect(RectF(18f, 18f, widthPx - 18f, heightPx - 18f), 28f, 28f, borderPaint)

        // Header bar
        val headerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0F766E")
            style = Paint.Style.FILL
        }
        canvas.drawRoundRect(RectF(18f, 18f, widthPx - 18f, 114f), 28f, 28f, headerPaint)
        canvas.drawRect(RectF(18f, 74f, widthPx - 18f, 114f), headerPaint)

        val headerTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 38f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText("ARŞİV ETİKETİ", 52f, 80f, headerTextPaint)

        val codePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 34f
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            textAlign = Paint.Align.RIGHT
        }
        canvas.drawText(data.archiveCode.take(20), widthPx - 52f, 80f, codePaint)

        // QR Code on left
        val qrSize = 400
        val qrBmp = generateQrBitmap(data.qrPayload, qrSize, context)
        val qrBoxPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#E2E8F0")
            style = Paint.Style.STROKE
            strokeWidth = 3f
        }
        val qrRect = RectF(52f, 160f, 52f + qrSize, 160f + qrSize)
        canvas.drawRoundRect(qrRect, 14f, 14f, qrBoxPaint)
        if (qrBmp != null) {
            canvas.drawBitmap(qrBmp, null, qrRect, null)
            qrBmp.recycle()
        }

        // Metadata on right
        val xText = 500f
        val maxTextW = widthPx - xText - 52f

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0F172A")
            textSize = 46f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val titleTrimmed = ellipsizeText(data.title.ifBlank { "Arşiv Belgesi" }, titlePaint, maxTextW)
        canvas.drawText(titleTrimmed, xText, 210f, titlePaint)

        var y = 266f
        val pillBg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#E2E8F0")
            style = Paint.Style.FILL
        }
        val pillText = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#1E293B")
            textSize = 26f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val catLabel = data.categoryLabel.ifBlank { "Belge" }
        val catW = pillText.measureText(catLabel) + 34f
        canvas.drawRoundRect(RectF(xText, y - 32f, xText + catW, y + 12f), 12f, 12f, pillBg)
        canvas.drawText(catLabel, xText + 17f, y, pillText)

        if (data.statusLabel.isNotBlank()) {
            val sx = xText + catW + 14f
            pillBg.color = Color.argb(38, Color.red(data.statusColorArgb), Color.green(data.statusColorArgb), Color.blue(data.statusColorArgb))
            pillText.color = data.statusColorArgb
            val stW = pillText.measureText(data.statusLabel) + 34f
            canvas.drawRoundRect(RectF(sx, y - 32f, sx + stW, y + 12f), 12f, 12f, pillBg)
            canvas.drawText(data.statusLabel, sx + 17f, y, pillText)
        }

        y = 334f
        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#475569")
            textSize = 28f
        }
        val valuePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0F172A")
            textSize = 30f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }

        if (data.dateText.isNotBlank()) {
            canvas.drawText("Tarih:", xText, y, labelPaint)
            canvas.drawText(data.dateText, xText + 140f, y, valuePaint)
            y += 50f
        }
        if (data.pageCount > 0) {
            canvas.drawText("Sayfa:", xText, y, labelPaint)
            canvas.drawText("${data.pageCount} sayfa", xText + 140f, y, valuePaint)
            y += 50f
        }
        if (data.shelfLocation.isNotBlank()) {
            canvas.drawText("Konum:", xText, y, labelPaint)
            canvas.drawText(ellipsizeText(data.shelfLocation, valuePaint, maxTextW - 140f), xText + 140f, y, valuePaint)
            y += 50f
        }
        if (data.note.isNotBlank()) {
            val notePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#334155")
                textSize = 25f
            }
            val lines = wrapText(data.note, notePaint, maxTextW, 2)
            y += 8f
            lines.forEach { line ->
                canvas.drawText(line, xText, y, notePaint)
                y += 34f
            }
        }

        return bmp
    }

    fun exportLabelAsPng(context: Context, data: QrArchiveLabelData): File {
        val bmp = renderLabelBitmap(data, context = context)
        val outFile = File(DocumentImageProcessor.getExportDir(context), "QR_Etiket_${System.currentTimeMillis()}.png")
        try {
            FileOutputStream(outFile).use { fos ->
                bmp.compress(Bitmap.CompressFormat.PNG, 100, fos)
            }
            return outFile
        } catch (e: Exception) {
            CrashGuard.recordException(context, "QR Etiket PNG Dışa Aktarma", e)
            throw e
        } finally {
            if (!bmp.isRecycled) bmp.recycle()
        }
    }

    fun exportLabelAsPdf(context: Context, data: QrArchiveLabelData): File {
        val bmp = renderLabelBitmap(data, widthPx = 1200, heightPx = 640, context = context)
        val pdf = PdfDocument()
        try {
            val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create()
            val page = pdf.startPage(pageInfo)
            val canvas = page.canvas
            canvas.drawColor(Color.WHITE)

            val margin = 36f
            val targetW = 595f - margin * 2f
            val targetH = targetW * (640f / 1200f)
            canvas.drawBitmap(bmp, null, RectF(margin, 44f, margin + targetW, 44f + targetH), null)

            val cutPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#94A3B8")
                textSize = 10f
                textAlign = Paint.Align.CENTER
            }
            canvas.drawText("✂  Klasör / Dosya Sırtı veya Kapak İçin Kesim Çizgisi  ✂", 595f / 2f, 44f + targetH + 22f, cutPaint)

            // Second smaller sticker copy at bottom for convenience
            val smallW = 360f
            val smallH = smallW * (640f / 1200f)
            val sx = (595f - smallW) / 2f
            val sy = 44f + targetH + 64f
            canvas.drawBitmap(bmp, null, RectF(sx, sy, sx + smallW, sy + smallH), null)

            pdf.finishPage(page)

            val outFile = File(DocumentImageProcessor.getExportDir(context), "QR_Etiket_${System.currentTimeMillis()}.pdf")
            FileOutputStream(outFile).use { fos ->
                pdf.writeTo(fos)
            }
            return outFile
        } catch (e: Exception) {
            CrashGuard.recordException(context, "QR Etiket PDF Dışa Aktarma", e)
            throw e
        } finally {
            if (!bmp.isRecycled) bmp.recycle()
            runCatching { pdf.close() }
        }
    }

    private fun ellipsizeText(text: String, paint: Paint, maxWidth: Float): String {
        if (paint.measureText(text) <= maxWidth) return text
        var trimmed = text
        while (trimmed.isNotEmpty() && paint.measureText("$trimmed…") > maxWidth) {
            trimmed = trimmed.dropLast(1)
        }
        return "$trimmed…"
    }

    private fun wrapText(text: String, paint: Paint, maxWidth: Float, maxLines: Int): List<String> {
        val words = text.split(Regex("\\s+")).filter { it.isNotBlank() }
        val lines = mutableListOf<String>()
        var current = StringBuilder()
        for (w in words) {
            val candidate = if (current.isEmpty()) w else "$current $w"
            if (paint.measureText(candidate) <= maxWidth) {
                current = StringBuilder(candidate)
            } else {
                lines.add(current.toString())
                if (lines.size == maxLines) {
                    lines[lines.lastIndex] = ellipsizeText(lines.last(), paint, maxWidth)
                    return lines
                }
                current = StringBuilder(w)
            }
        }
        if (current.isNotEmpty() && lines.size < maxLines) {
            lines.add(current.toString())
        }
        return lines
    }
}
