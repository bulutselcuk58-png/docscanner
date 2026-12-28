package com.example.scanner

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import android.util.Log
import com.example.core.CrashGuard
import java.io.File
import java.io.FileOutputStream
import java.io.OutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Generates clean, multi-page, Turkish-safe A4 reading PDFs from Audio Reader
 * summaries/scripts with section numbering, highlights, reading time, and page numbers.
 */
object ReadingPdfExporter {

    private const val TAG = "ReadingPdfExporter"
    private const val PAGE_W = 595
    private const val PAGE_H = 842
    private const val MARGIN_X = 42f
    private const val TOP_MARGIN = 46f
    private const val BOTTOM_MARGIN = 52f
    private const val CONTENT_W = (PAGE_W - MARGIN_X * 2).toInt()

    private fun writePdf(
        context: Context,
        outputStream: OutputStream,
        title: String,
        highlights: List<String>,
        chunks: List<String>,
        estimatedSeconds: Int?,
        isSummaryMode: Boolean
    ): Boolean {
        val doc = PdfDocument()
        return try {
            val safeTitle = title.ifBlank { "Sesli Okuma Notu" }
            val dateStr = SimpleDateFormat("d MMMM yyyy, HH:mm", Locale.forLanguageTag("tr-TR")).format(Date())
            val estLabel = when {
                estimatedSeconds != null && estimatedSeconds >= 60 -> "~${(estimatedSeconds / 60).coerceAtLeast(1)} dk dinleme"
                estimatedSeconds != null && estimatedSeconds > 0 -> "~$estimatedSeconds sn dinleme"
                else -> "${chunks.size} bölüm"
            }
            val modeBadge = if (isSummaryMode) "YZ HIZLI DİNLEME ÖZETİ" else "TAM METİN • BÖLÜMLÜ OKUMA"

            val accentColor = Color.parseColor("#0F766E")
            val mutedColor = Color.parseColor("#475569")
            val bodyColor = Color.parseColor("#0F172A")
            val cardBg = Color.parseColor("#F1F5F9")
            val cardStroke = Color.parseColor("#CBD5E1")

            val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = 18f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val badgePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#CCFBF1")
                textSize = 9.5f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val metaPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#E2E8F0")
                textSize = 9.5f
            }
            val sectionHeaderPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = accentColor
                textSize = 12f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val chunkLabelPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = accentColor
                textSize = 9.5f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val bodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = bodyColor
                textSize = 11f
            }
            val footerPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = mutedColor
                textSize = 9f
            }

            // Group raw sentences into comfortable reading sections (up to ~3 sentences per section)
            val groupedSections = buildList {
                val cleanChunks = chunks.filter { it.isNotBlank() }
                if (cleanChunks.size <= 4) {
                    cleanChunks.forEach { add(it) }
                } else {
                    var i = 0
                    while (i < cleanChunks.size) {
                        val end = (i + 3).coerceAtMost(cleanChunks.size)
                        add(cleanChunks.subList(i, end).joinToString(" "))
                        i = end
                    }
                }
            }

            var pageNumber = 1
            var page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_W, PAGE_H, pageNumber).create())
            var canvas: Canvas = page.canvas
            val maxY = PAGE_H - BOTTOM_MARGIN

            fun finishCurrentPage() {
                // Footer bar drawn later after knowing total? We draw page index clearly right here.
                val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = cardStroke
                    strokeWidth = 0.8f
                }
                canvas.drawLine(MARGIN_X, PAGE_H - 36f, PAGE_W - MARGIN_X, PAGE_H - 36f, linePaint)
                canvas.drawText("docscanner • Bölümlü Okuma PDF", MARGIN_X, PAGE_H - 22f, footerPaint)
                val pageLabel = "Sayfa $pageNumber"
                val pw = footerPaint.measureText(pageLabel)
                canvas.drawText(pageLabel, PAGE_W - MARGIN_X - pw, PAGE_H - 22f, footerPaint)
                doc.finishPage(page)
            }

            fun startNextPage(): Float {
                finishCurrentPage()
                pageNumber++
                page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_W, PAGE_H, pageNumber).create())
                canvas = page.canvas
                canvas.drawColor(Color.WHITE)
                canvas.drawText(safeTitle.take(56), MARGIN_X, 30f, footerPaint)
                val divider = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = cardStroke
                    strokeWidth = 0.6f
                }
                canvas.drawLine(MARGIN_X, 36f, PAGE_W - MARGIN_X, 36f, divider)
                return TOP_MARGIN + 8f
            }

            canvas.drawColor(Color.WHITE)

            // Header banner on Page 1
            val headerTitleLayout = StaticLayout.Builder.obtain(
                safeTitle, 0, safeTitle.length, titlePaint, (CONTENT_W - 28).coerceAtLeast(100)
            )
                .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                .setMaxLines(2)
                .build()
            val headerHeight = 46f + headerTitleLayout.height + 24f
            val headerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accentColor }
            canvas.drawRoundRect(
                RectF(MARGIN_X, 34f, PAGE_W - MARGIN_X, 34f + headerHeight),
                12f, 12f, headerPaint
            )
            canvas.drawText(modeBadge, MARGIN_X + 16f, 54f, badgePaint)
            canvas.save()
            canvas.translate(MARGIN_X + 16f, 64f)
            headerTitleLayout.draw(canvas)
            canvas.restore()
            canvas.drawText(
                "$dateStr  •  $estLabel  •  ${groupedSections.size} bölüm",
                MARGIN_X + 16f,
                34f + headerHeight - 12f,
                metaPaint
            )

            var y = 34f + headerHeight + 20f

            // Highlights card
            if (highlights.isNotEmpty()) {
                val bulletText = highlights.joinToString("\n") { "• $it" }
                val bulletLayout = StaticLayout.Builder.obtain(
                    bulletText, 0, bulletText.length, bodyPaint, (CONTENT_W - 28).coerceAtLeast(100)
                )
                    .setLineSpacing(4f, 1.1f)
                    .build()
                val boxH = 30f + bulletLayout.height + 14f
                if (y + boxH > maxY) y = startNextPage()

                val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#F0FDFA") }
                val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.parseColor("#99F6E4")
                    style = Paint.Style.STROKE
                    strokeWidth = 1f
                }
                canvas.drawRoundRect(RectF(MARGIN_X, y, PAGE_W - MARGIN_X, y + boxH), 10f, 10f, bgPaint)
                canvas.drawRoundRect(RectF(MARGIN_X, y, PAGE_W - MARGIN_X, y + boxH), 10f, 10f, borderPaint)
                canvas.drawText("Öne Çıkan Başlıklar", MARGIN_X + 14f, y + 20f, sectionHeaderPaint)
                canvas.save()
                canvas.translate(MARGIN_X + 14f, y + 30f)
                bulletLayout.draw(canvas)
                canvas.restore()
                y += boxH + 18f
            }

            // Sectioned body header
            if (y + 26f > maxY) y = startNextPage()
            canvas.drawText("Bölümlü Okuma Metni", MARGIN_X, y + 12f, sectionHeaderPaint)
            y += 22f

            val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = cardBg }
            val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = cardStroke
                style = Paint.Style.STROKE
                strokeWidth = 0.7f
            }

            groupedSections.forEachIndexed { idx, sectionText ->
                val layout = StaticLayout.Builder.obtain(
                    sectionText, 0, sectionText.length, bodyPaint, (CONTENT_W - 24).coerceAtLeast(100)
                )
                    .setLineSpacing(4f, 1.15f)
                    .build()
                val cardH = 22f + layout.height + 14f
                if (y + cardH > maxY && y > TOP_MARGIN + 20f) {
                    y = startNextPage()
                }
                canvas.drawRoundRect(RectF(MARGIN_X, y, PAGE_W - MARGIN_X, y + cardH), 8f, 8f, cardPaint)
                canvas.drawRoundRect(RectF(MARGIN_X, y, PAGE_W - MARGIN_X, y + cardH), 8f, 8f, strokePaint)
                canvas.drawText("BÖLÜM ${idx + 1}", MARGIN_X + 12f, y + 15f, chunkLabelPaint)
                canvas.save()
                canvas.translate(MARGIN_X + 12f, y + 23f)
                layout.draw(canvas)
                canvas.restore()
                y += cardH + 10f
            }

            finishCurrentPage()
            doc.writeTo(outputStream)
            true
        } catch (e: Exception) {
            Log.e(TAG, "writePdf failed", e)
            CrashGuard.recordException(context, "Okuma Modu PDF Yazma", e)
            false
        } finally {
            doc.close()
        }
    }

    fun exportToFile(
        context: Context,
        title: String,
        highlights: List<String>,
        chunks: List<String>,
        estimatedSeconds: Int?,
        isSummaryMode: Boolean
    ): File? {
        val cleanName = title.ifBlank { "Sesli_Okuma" }
            .replace(Regex("[^a-zA-Z0-9çğıöşüÇĞİÖŞÜ_-]"), "_")
            .take(36)
        val outFile = File(
            DocumentImageProcessor.getExportDir(context),
            "${cleanName}_Bolumlu_Okuma_${System.currentTimeMillis()}.pdf"
        )
        return try {
            val ok = FileOutputStream(outFile).use { fos ->
                writePdf(context, fos, title, highlights, chunks, estimatedSeconds, isSummaryMode)
            }
            if (ok && outFile.exists() && outFile.length() > 0L) {
                outFile
            } else {
                outFile.delete()
                null
            }
        } catch (e: Exception) {
            Log.e(TAG, "exportToFile failed", e)
            CrashGuard.recordException(context, "Okuma Modu PDF Dosya", e)
            outFile.delete()
            null
        }
    }

    fun exportToUri(
        context: Context,
        targetUri: Uri,
        title: String,
        highlights: List<String>,
        chunks: List<String>,
        estimatedSeconds: Int?,
        isSummaryMode: Boolean
    ): Boolean {
        return try {
            context.contentResolver.openOutputStream(targetUri)?.use { out ->
                writePdf(context, out, title, highlights, chunks, estimatedSeconds, isSummaryMode)
            } ?: false
        } catch (e: Exception) {
            Log.e(TAG, "exportToUri failed", e)
            CrashGuard.recordException(context, "Okuma Modu PDF Kaydetme", e)
            false
        }
    }
}
