package com.example.scanner

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.text.StaticLayout
import android.text.TextPaint
import android.util.Log
import com.example.core.CrashGuard
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Generates a clean, formal Turkish-safe A4 official letter / petition PDF.
 */
object OfficialLetterPdfExporter {
    private const val TAG = "OfficialLetterPdf"
    private const val PAGE_W = 595
    private const val PAGE_H = 842
    private const val MARGIN_X = 54f
    private const val TOP_MARGIN = 62f
    private const val BOTTOM_MARGIN = 60f
    private const val CONTENT_W = (PAGE_W - MARGIN_X * 2f).toInt()

    fun exportToFile(
        context: Context,
        title: String,
        bodyText: String,
        senderName: String = ""
    ): File? {
        if (bodyText.isBlank()) return null
        val outDir = DocumentImageProcessor.getExportDir(context)
        val safeName = title.ifBlank { "Resmi_Dilekce" }
            .replace(Regex("[^\\p{L}\\p{N}_-]+"), "_")
            .trim('_')
            .take(36)
            .ifBlank { "Resmi_Dilekce" }
        val file = File(outDir, "${safeName}_${System.currentTimeMillis()}.pdf")
        val doc = PdfDocument()
        return try {
            val dateStr = SimpleDateFormat("d MMMM yyyy", Locale.forLanguageTag("tr-TR")).format(Date())
            val titleP = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#0F172A")
                textSize = 13.5f
                typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
                textAlign = Paint.Align.CENTER
            }
            val bodyP = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#0F172A")
                textSize = 10.6f
                typeface = Typeface.create(Typeface.SERIF, Typeface.NORMAL)
            }
            val dateP = TextPaint(bodyP).apply { textAlign = Paint.Align.RIGHT }

            var pageNum = 1
            var page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_W, PAGE_H, pageNum).create())
            var canvas: Canvas = page.canvas
            var y = TOP_MARGIN

            canvas.drawColor(Color.WHITE)
            canvas.drawText(dateStr, PAGE_W - MARGIN_X, y, dateP)
            y += 28f
            canvas.drawText(title.ifBlank { "DİLEKÇE" }.uppercase(Locale.forLanguageTag("tr-TR")), PAGE_W / 2f, y, titleP)
            y += 12f
            canvas.drawLine(MARGIN_X, y, PAGE_W - MARGIN_X, y, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#334155"); strokeWidth = 0.8f })
            y += 22f

            bodyText.lines().forEach { rawLine ->
                val line = rawLine.trimEnd()
                if (line.isBlank()) {
                    y += 10f
                } else {
                    val layout = StaticLayout.Builder.obtain(line, 0, line.length, bodyP, CONTENT_W)
                        .setLineSpacing(3.5f, 1.2f)
                        .build()
                    if (y + layout.height > PAGE_H - BOTTOM_MARGIN) {
                        doc.finishPage(page)
                        pageNum++
                        page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_W, PAGE_H, pageNum).create())
                        canvas = page.canvas
                        canvas.drawColor(Color.WHITE)
                        y = TOP_MARGIN
                    }
                    canvas.save()
                    canvas.translate(MARGIN_X, y)
                    layout.draw(canvas)
                    canvas.restore()
                    y += layout.height + 4f
                }
            }

            if (senderName.isNotBlank()) {
                y += 32f
                if (y > PAGE_H - BOTTOM_MARGIN) {
                    doc.finishPage(page)
                    pageNum++
                    page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_W, PAGE_H, pageNum).create())
                    canvas = page.canvas
                    canvas.drawColor(Color.WHITE)
                    y = TOP_MARGIN
                }
                canvas.drawText("Saygılarımla,", PAGE_W - MARGIN_X, y, dateP)
                y += 26f
                canvas.drawText(senderName, PAGE_W - MARGIN_X, y, dateP)
                y += 16f
                canvas.drawText("İmza: _______________", PAGE_W - MARGIN_X, y, dateP)
            }

            doc.finishPage(page)
            FileOutputStream(file).use { doc.writeTo(it) }
            if (file.exists() && file.length() > 0L) file else null
        } catch (e: Exception) {
            Log.e(TAG, "Official letter PDF failed", e)
            CrashGuard.recordException(context, "Resmi Yazı PDF Oluşturma", e)
            runCatching { file.delete() }
            null
        } finally {
            runCatching { doc.close() }
        }
    }
}
