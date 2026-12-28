package com.example.scanner

import android.content.Context
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.util.Log
import com.example.core.CrashGuard
import com.example.data.DocumentWithPages
import com.example.security.VaultSecurityManager
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Exports only the user's bookmarked pages of a document into a sleek A4 summary PDF
 * complete with a summary header page and original page number badges.
 */
object BookmarkedPagesPdfExporter {

    private const val TAG = "BookmarkedPagesPdf"
    private const val PAGE_W = 595
    private const val PAGE_H = 842

    fun exportToFile(
        context: Context,
        doc: DocumentWithPages,
        bookmarkedPageIds: Set<Long>
    ): File? {
        val allPages = doc.sortedPages
        val selected = allPages.mapIndexedNotNull { idx, page ->
            if (page.id in bookmarkedPageIds) (idx + 1) to page else null
        }
        if (selected.isEmpty()) return null

        val pdf = PdfDocument()
        return try {
            val amber = Color.parseColor("#B45309")
            val amberBg = Color.parseColor("#FEF3C7")
            val darkInk = Color.parseColor("#0F172A")
            val mutedInk = Color.parseColor("#475569")
            val dateStr = SimpleDateFormat("d MMMM yyyy, HH:mm", Locale.forLanguageTag("tr-TR")).format(Date())

            val totalPdfPages = selected.size + 1

            // Page 1: Summary Overview Header Page
            run {
                val info = PdfDocument.PageInfo.Builder(PAGE_W, PAGE_H, 1).create()
                val page = pdf.startPage(info)
                val canvas = page.canvas
                canvas.drawColor(Color.WHITE)

                val topBand = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = amber }
                canvas.drawRect(0f, 0f, PAGE_W.toFloat(), 14f, topBand)

                val pillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = amberBg }
                canvas.drawRoundRect(RectF(36f, 44f, 248f, 70f), 12f, 12f, pillPaint)
                val pillText = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = amber
                    textSize = 11f
                    typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                }
                canvas.drawText("YER İMLİ SAYFALAR ÖZETİ", 50f, 61f, pillText)

                val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = darkInk
                    textSize = 24f
                    typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                }
                canvas.drawText(doc.document.title.take(42), 36f, 114f, titlePaint)

                val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = mutedInk
                    textSize = 12f
                }
                val catLabel = DocumentCategory.fromKey(doc.document.categoryKey).label
                canvas.drawText(
                    "$catLabel • Toplam ${allPages.size} sayfadan ${selected.size} yer imli sayfa • $dateStr",
                    36f,
                    138f,
                    subPaint
                )

                val divPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.parseColor("#E2E8F0")
                    strokeWidth = 1f
                }
                canvas.drawLine(36f, 158f, PAGE_W - 36f, 158f, divPaint)

                val secTitle = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = darkInk
                    textSize = 14f
                    typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                }
                canvas.drawText("Seçilen Sayfa Dizini", 36f, 188f, secTitle)

                val rowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = darkInk
                    textSize = 12f
                }
                val rowAccent = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = amber
                    textSize = 12f
                    typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                    textAlign = Paint.Align.RIGHT
                }
                var y = 216f
                selected.take(20).forEachIndexed { i, (origNum, _) ->
                    canvas.drawText("${i + 1}. Orijinal Sayfa $origNum", 44f, y, rowPaint)
                    canvas.drawText("PDF S. ${i + 2}", PAGE_W - 44f, y, rowAccent)
                    canvas.drawLine(44f, y + 8f, PAGE_W - 44f, y + 8f, divPaint)
                    y += 28f
                }

                val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = mutedInk
                    textSize = 9.5f
                    textAlign = Paint.Align.RIGHT
                }
                canvas.drawText("1 / $totalPdfPages", PAGE_W - 30f, PAGE_H - 18f, footerPaint)
                pdf.finishPage(page)
            }

            // Content pages: Each bookmarked page rendered cleanly
            selected.forEachIndexed { idx, (origNum, pageEntity) ->
                val pdfNum = idx + 2
                val info = PdfDocument.PageInfo.Builder(PAGE_W, PAGE_H, pdfNum).create()
                val page = pdf.startPage(info)
                val canvas = page.canvas
                canvas.drawColor(Color.WHITE)

                val headerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = amber
                    textSize = 10.5f
                    typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                }
                canvas.drawText("YER İMLİ • Orijinal Sayfa $origNum / ${allPages.size}", 28f, 22f, headerPaint)

                val readablePath = VaultSecurityManager.resolveReadablePath(context, pageEntity.processedPath)
                val bmp = DocumentImageProcessor.loadBitmapFromFile(readablePath, 1600)
                if (bmp != null) {
                    val marginX = 24f
                    val topM = 32f
                    val bottomM = 28f
                    val availW = PAGE_W - marginX * 2f
                    val availH = PAGE_H - topM - bottomM
                    val scale = minOf(availW / bmp.width.toFloat(), availH / bmp.height.toFloat())
                    val drawW = bmp.width * scale
                    val drawH = bmp.height * scale
                    val left = (PAGE_W - drawW) / 2f
                    val top = topM + (availH - drawH) / 2f
                    canvas.drawBitmap(bmp, null, RectF(left, top, left + drawW, top + drawH), null)
                    bmp.recycle()
                }

                val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = mutedInk
                    textSize = 9.5f
                    textAlign = Paint.Align.RIGHT
                }
                canvas.drawText("$pdfNum / $totalPdfPages", PAGE_W - 28f, PAGE_H - 12f, footerPaint)
                pdf.finishPage(page)
            }

            val safeName = doc.document.title
                .replace(Regex("[^\\p{L}\\p{N}_-]+"), "_")
                .trim('_')
                .take(30)
                .ifBlank { "Belge" }
            val outFile = File(
                DocumentImageProcessor.getExportDir(context),
                "${safeName}_YerImli_Ozet_${System.currentTimeMillis()}.pdf"
            )
            FileOutputStream(outFile).use { pdf.writeTo(it) }
            if (outFile.exists() && outFile.length() > 0L) outFile else null
        } catch (e: Exception) {
            Log.e(TAG, "exportToFile failed", e)
            CrashGuard.recordException(context, "Yer İmli Sayfalar PDF", e)
            null
        } finally {
            pdf.close()
        }
    }
}
