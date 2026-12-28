package com.example.scanner

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.text.StaticLayout
import android.text.TextPaint
import android.util.Log
import com.example.core.CrashGuard
import com.example.data.DocumentWithPages
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Generates a summary-card A4 Document Catalog PDF with thumbnails, category tags, dates, and OCR snippets.
 */
object CatalogPdfExporter {
    private const val TAG = "CatalogPdfExporter"
    private const val PAGE_W = 595
    private const val PAGE_H = 842
    private const val MARGIN_X = 34f
    private const val TOP_MARGIN = 40f
    private const val BOTTOM_MARGIN = 46f
    private const val CONTENT_W = (PAGE_W - MARGIN_X * 2f).toInt()

    fun exportToFile(context: Context, docs: List<DocumentWithPages>): File? {
        if (docs.isEmpty()) return null
        val outDir = DocumentImageProcessor.getExportDir(context)
        val file = File(outDir, "Belge_Katalogu_${System.currentTimeMillis()}.pdf")
        val pdf = PdfDocument()
        return try {
            val trLocale = Locale.forLanguageTag("tr-TR")
            val nowStr = SimpleDateFormat("d MMMM yyyy, HH:mm", trLocale).format(Date())
            val shortFmt = SimpleDateFormat("d MMM yyyy", trLocale)
            val accent = Color.parseColor("#334155")
            val textDark = Color.parseColor("#0F172A")
            val textMuted = Color.parseColor("#475569")
            val borderCol = Color.parseColor("#CBD5E1")
            val bgSoft = Color.parseColor("#F8FAFC")

            val bannerTitleP = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE; textSize = 17f; typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD) }
            val bannerSubP = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#E2E8F0"); textSize = 8.8f }
            val boldP = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = textDark; textSize = 10f; typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD) }
            val metaP = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = textMuted; textSize = 8.2f }
            val lineP = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = borderCol; strokeWidth = 0.7f; style = Paint.Style.STROKE }

            var pageNum = 1
            var page = pdf.startPage(PdfDocument.PageInfo.Builder(PAGE_W, PAGE_H, pageNum).create())
            var canvas: Canvas = page.canvas
            var y = TOP_MARGIN

            fun finishPage() {
                canvas.drawText("docscanner Belge Kataloğu • Sayfa $pageNum", PAGE_W / 2f, PAGE_H - 18f, TextPaint(metaP).apply { textAlign = Paint.Align.CENTER })
                pdf.finishPage(page)
            }

            canvas.drawColor(Color.WHITE)
            canvas.drawRoundRect(RectF(MARGIN_X, y, PAGE_W - MARGIN_X, y + 72f), 12f, 12f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accent })
            canvas.drawText("Özet Kartlı Belge Kataloğu", MARGIN_X + 16f, y + 30f, bannerTitleP)
            canvas.drawText("${docs.size} belge • $nowStr", MARGIN_X + 16f, y + 50f, bannerSubP)
            y += 88f

            val cardH = 88f
            val thumbW = 58f
            val thumbH = 72f

            docs.take(60).forEachIndexed { idx, d ->
                if (y + cardH > PAGE_H - BOTTOM_MARGIN) {
                    finishPage()
                    pageNum++
                    page = pdf.startPage(PdfDocument.PageInfo.Builder(PAGE_W, PAGE_H, pageNum).create())
                    canvas = page.canvas
                    canvas.drawColor(Color.WHITE)
                    y = TOP_MARGIN
                }
                val rect = RectF(MARGIN_X, y, PAGE_W - MARGIN_X, y + cardH)
                canvas.drawRoundRect(rect, 9f, 9f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = bgSoft })
                canvas.drawRoundRect(rect, 9f, 9f, lineP)

                val thumbRect = RectF(MARGIN_X + 8f, y + 8f, MARGIN_X + 8f + thumbW, y + 8f + thumbH)
                val coverPath = d.coverPath
                val bmp: Bitmap? = coverPath?.let { path ->
                    runCatching { DocumentImageProcessor.loadBitmapFromFile(path, 220) }.getOrNull()
                }
                if (bmp != null) {
                    canvas.drawBitmap(bmp, null, thumbRect, null)
                    bmp.recycle()
                } else {
                    canvas.drawRoundRect(thumbRect, 4f, 4f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#E2E8F0") })
                }

                val tx = MARGIN_X + thumbW + 20f
                val tw = (CONTENT_W - thumbW - 30f).toInt()
                val titleText = "${idx + 1}. ${d.document.title.ifBlank { "Belge" }}"
                val tL = StaticLayout.Builder.obtain(titleText, 0, titleText.length, boldP, tw).setMaxLines(1).build()
                canvas.save(); canvas.translate(tx, y + 10f); tL.draw(canvas); canvas.restore()

                val metaText = "${d.document.categoryKey}  •  ${d.pages.size} sayfa  •  ${shortFmt.format(Date(d.document.createdAt))}"
                canvas.drawText(metaText, tx, y + 36f, metaP)

                val snippet = d.document.extractedText.replace('\n', ' ').trim().take(150)
                if (snippet.isNotBlank()) {
                    val sL = StaticLayout.Builder.obtain(snippet, 0, snippet.length, metaP, tw).setMaxLines(2).build()
                    canvas.save(); canvas.translate(tx, y + 46f); sL.draw(canvas); canvas.restore()
                }
                y += cardH + 10f
            }

            finishPage()
            FileOutputStream(file).use { pdf.writeTo(it) }
            if (file.exists() && file.length() > 0L) file else null
        } catch (e: Exception) {
            Log.e(TAG, "Catalog PDF failed", e)
            CrashGuard.recordException(context, "Katalog PDF Oluşturma", e)
            runCatching { file.delete() }
            null
        } finally {
            runCatching { pdf.close() }
        }
    }
}
