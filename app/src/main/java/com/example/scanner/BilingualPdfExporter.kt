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
 * Generates a two-column side-by-side comparison A4 PDF for bilingual translations,
 * including comparative summary, favorite markers, section notes, and optional term glossary.
 */
object BilingualPdfExporter {

    private const val TAG = "BilingualPdfExporter"
    private const val PAGE_W = 595
    private const val PAGE_H = 842
    private const val MARGIN_X = 32f
    private const val TOP_MARGIN = 42f
    private const val BOTTOM_MARGIN = 48f
    private const val TOTAL_W = PAGE_W - MARGIN_X * 2f
    private const val COL_GAP = 10f
    private const val COL_W = ((TOTAL_W - COL_GAP) / 2f).toInt()

    private fun writePdf(
        outputStream: OutputStream,
        result: AiBilingualTranslateResult,
        favoriteIndices: Set<Int>,
        glossary: List<BilingualGlossaryTerm>,
        context: Context? = null
    ): Boolean {
        val doc = PdfDocument()
        return try {
            val safeTitle = result.documentTitle.ifBlank { "İki Dilli Çeviri" }
            val dateStr = SimpleDateFormat("d MMMM yyyy, HH:mm", Locale.forLanguageTag("tr-TR")).format(Date())
            val accent = Color.parseColor("#0891B2")
            val accentTint = Color.parseColor("#ECFEFF")
            val srcBg = Color.parseColor("#F8FAFC")
            val strokeColor = Color.parseColor("#CBD5E1")
            val textColor = Color.parseColor("#0F172A")
            val mutedColor = Color.parseColor("#475569")
            val noteBg = Color.parseColor("#FEF3C7")
            val noteText = Color.parseColor("#92400E")

            val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = 16.5f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val metaPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#CFFAFE")
                textSize = 9.5f
            }
            val headPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = accent
                textSize = 10.5f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val colHeaderPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = 9f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val bodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = textColor
                textSize = 9.5f
            }
            val notePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = noteText
                textSize = 8.5f
            }
            val footerPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = mutedColor
                textSize = 8.5f
            }

            var pageNumber = 1
            var page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_W, PAGE_H, pageNumber).create())
            var canvas: Canvas = page.canvas
            val maxY = PAGE_H - BOTTOM_MARGIN

            fun finishCurrentPage() {
                val divider = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = strokeColor
                    strokeWidth = 0.7f
                }
                canvas.drawLine(MARGIN_X, PAGE_H - 34f, PAGE_W - MARGIN_X, PAGE_H - 34f, divider)
                canvas.drawText("docscanner • İki Sütunlu Karşılaştırmalı PDF", MARGIN_X, PAGE_H - 20f, footerPaint)
                val pText = "Sayfa $pageNumber"
                canvas.drawText(pText, PAGE_W - MARGIN_X - footerPaint.measureText(pText), PAGE_H - 20f, footerPaint)
                doc.finishPage(page)
            }

            fun drawTableHeader(startY: Float): Float {
                val hPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#334155") }
                val rPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accent }
                val leftRect = RectF(MARGIN_X, startY, MARGIN_X + COL_W, startY + 20f)
                val rightRect = RectF(MARGIN_X + COL_W + COL_GAP, startY, PAGE_W - MARGIN_X, startY + 20f)
                canvas.drawRoundRect(leftRect, 4f, 4f, hPaint)
                canvas.drawRoundRect(rightRect, 4f, 4f, rPaint)
                canvas.drawText("ORİJİNAL (${result.detectedSourceLanguage.uppercase()})", MARGIN_X + 8f, startY + 13.5f, colHeaderPaint)
                canvas.drawText("ÇEVİRİ (${result.targetLanguageLabel.uppercase()})", MARGIN_X + COL_W + COL_GAP + 8f, startY + 13.5f, colHeaderPaint)
                return startY + 26f
            }

            fun startNextPage(withTableHeader: Boolean): Float {
                finishCurrentPage()
                pageNumber++
                page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_W, PAGE_H, pageNumber).create())
                canvas = page.canvas
                canvas.drawColor(Color.WHITE)
                canvas.drawText("${safeTitle.take(44)} • ${result.detectedSourceLanguage} → ${result.targetLanguageLabel}", MARGIN_X, 26f, footerPaint)
                val line = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = strokeColor; strokeWidth = 0.6f }
                canvas.drawLine(MARGIN_X, 32f, PAGE_W - MARGIN_X, 32f, line)
                return if (withTableHeader) drawTableHeader(40f) else TOP_MARGIN
            }

            canvas.drawColor(Color.WHITE)

            // Header banner
            val titleLayout = StaticLayout.Builder.obtain(
                safeTitle, 0, safeTitle.length, titlePaint, (TOTAL_W - 28f).toInt()
            ).setMaxLines(2).build()
            val headerH = 22f + titleLayout.height + 24f
            val bannerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accent }
            canvas.drawRoundRect(RectF(MARGIN_X, 28f, PAGE_W - MARGIN_X, 28f + headerH), 10f, 10f, bannerPaint)
            canvas.save()
            canvas.translate(MARGIN_X + 14f, 40f)
            titleLayout.draw(canvas)
            canvas.restore()
            canvas.drawText(
                "${result.detectedSourceLanguage} → ${result.targetLanguageLabel}  •  ${result.sections.size} bölüm  •  $dateStr",
                MARGIN_X + 14f,
                28f + headerH - 10f,
                metaPaint
            )

            var y = 28f + headerH + 14f

            // Comparative summary
            if (result.comparativeSummary.isNotBlank()) {
                val sumLayout = StaticLayout.Builder.obtain(
                    result.comparativeSummary, 0, result.comparativeSummary.length, bodyPaint, (TOTAL_W - 24f).toInt()
                ).setLineSpacing(2.5f, 1.12f).build()
                val sumH = 24f + sumLayout.height + 10f
                val bg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accentTint }
                val bd = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = accent
                    style = Paint.Style.STROKE
                    strokeWidth = 0.8f
                }
                canvas.drawRoundRect(RectF(MARGIN_X, y, PAGE_W - MARGIN_X, y + sumH), 8f, 8f, bg)
                canvas.drawRoundRect(RectF(MARGIN_X, y, PAGE_W - MARGIN_X, y + sumH), 8f, 8f, bd)
                canvas.drawText("Karşılaştırmalı Özet", MARGIN_X + 12f, y + 16f, headPaint)
                canvas.save()
                canvas.translate(MARGIN_X + 12f, y + 23f)
                sumLayout.draw(canvas)
                canvas.restore()
                y += sumH + 14f
            }

            if (result.sections.isNotEmpty()) {
                y = drawTableHeader(y)
                val leftBg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = srcBg }
                val rightBg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accentTint }
                val boxStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = strokeColor
                    style = Paint.Style.STROKE
                    strokeWidth = 0.6f
                }
                val noteBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = noteBg }

                result.sections.forEach { sec ->
                    val isFav = sec.sectionIndex in favoriteIndices
                    val prefix = if (isFav) "★ Bölüm ${sec.sectionIndex}" else "Bölüm ${sec.sectionIndex}"
                    val srcLayout = StaticLayout.Builder.obtain(
                        sec.sourceParagraph.ifBlank { "—" }, 0, sec.sourceParagraph.ifBlank { "—" }.length,
                        bodyPaint, (COL_W - 14).coerceAtLeast(80)
                    ).setLineSpacing(2f, 1.12f).build()
                    val dstLayout = StaticLayout.Builder.obtain(
                        sec.translatedParagraph.ifBlank { "—" }, 0, sec.translatedParagraph.ifBlank { "—" }.length,
                        bodyPaint, (COL_W - 14).coerceAtLeast(80)
                    ).setLineSpacing(2f, 1.12f).build()
                    val noteLayout = if (sec.note.isNotBlank()) {
                        StaticLayout.Builder.obtain(
                            "Not: ${sec.note}", 0, "Not: ${sec.note}".length,
                            notePaint, (TOTAL_W - 16f).toInt()
                        ).setLineSpacing(1.5f, 1.08f).build()
                    } else null

                    val textBoxH = maxOf(srcLayout.height, dstLayout.height) + 26f
                    val noteH = if (noteLayout != null) noteLayout.height + 12f else 0f
                    val rowH = textBoxH + (if (noteH > 0f) noteH + 4f else 0f)

                    if (y + rowH > maxY && y > TOP_MARGIN + 40f) {
                        y = startNextPage(withTableHeader = true)
                    }

                    val leftRect = RectF(MARGIN_X, y, MARGIN_X + COL_W, y + textBoxH)
                    val rightRect = RectF(MARGIN_X + COL_W + COL_GAP, y, PAGE_W - MARGIN_X, y + textBoxH)
                    canvas.drawRoundRect(leftRect, 6f, 6f, leftBg)
                    canvas.drawRoundRect(leftRect, 6f, 6f, boxStroke)
                    canvas.drawRoundRect(rightRect, 6f, 6f, rightBg)
                    canvas.drawRoundRect(rightRect, 6f, 6f, boxStroke)

                    canvas.drawText(prefix, MARGIN_X + 7f, y + 13f, headPaint)
                    canvas.save()
                    canvas.translate(MARGIN_X + 7f, y + 19f)
                    srcLayout.draw(canvas)
                    canvas.restore()

                    canvas.drawText(if (isFav) "★ Çeviri" else "Çeviri", MARGIN_X + COL_W + COL_GAP + 7f, y + 13f, headPaint)
                    canvas.save()
                    canvas.translate(MARGIN_X + COL_W + COL_GAP + 7f, y + 19f)
                    dstLayout.draw(canvas)
                    canvas.restore()

                    if (noteLayout != null) {
                        val ny = y + textBoxH + 3f
                        val nRect = RectF(MARGIN_X, ny, PAGE_W - MARGIN_X, ny + noteH)
                        canvas.drawRoundRect(nRect, 5f, 5f, noteBgPaint)
                        canvas.save()
                        canvas.translate(MARGIN_X + 8f, ny + 6f)
                        noteLayout.draw(canvas)
                        canvas.restore()
                    }
                    y += rowH + 8f
                }
            }

            // Optional term glossary appendix
            if (glossary.isNotEmpty()) {
                if (y + 60f > maxY) y = startNextPage(withTableHeader = false)
                y += 8f
                canvas.drawText("Terim Sözlüğü (${glossary.size} terim)", MARGIN_X, y + 12f, headPaint)
                y += 20f
                val cardBg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = srcBg }
                val bd = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = strokeColor
                    style = Paint.Style.STROKE
                    strokeWidth = 0.6f
                }
                glossary.forEach { term ->
                    val line = "${term.sourceTerm}  →  ${term.translatedTerm}" +
                        if (term.category.isNotBlank()) "  [${term.category}]" else ""
                    val full = if (term.explanation.isNotBlank()) "$line\n${term.explanation}" else line
                    val gLayout = StaticLayout.Builder.obtain(
                        full, 0, full.length, bodyPaint, (TOTAL_W - 20f).toInt()
                    ).setLineSpacing(2f, 1.1f).build()
                    val gH = gLayout.height + 14f
                    if (y + gH > maxY) y = startNextPage(withTableHeader = false)
                    canvas.drawRoundRect(RectF(MARGIN_X, y, PAGE_W - MARGIN_X, y + gH), 6f, 6f, cardBg)
                    canvas.drawRoundRect(RectF(MARGIN_X, y, PAGE_W - MARGIN_X, y + gH), 6f, 6f, bd)
                    canvas.save()
                    canvas.translate(MARGIN_X + 10f, y + 7f)
                    gLayout.draw(canvas)
                    canvas.restore()
                    y += gH + 6f
                }
            }

            finishCurrentPage()
            doc.writeTo(outputStream)
            true
        } catch (e: Exception) {
            Log.e(TAG, "writePdf failed", e)
            context?.let { CrashGuard.recordException(it, "İki Dilli PDF Oluşturma", e) }
            false
        } finally {
            doc.close()
        }
    }

    fun exportToFile(
        context: Context,
        result: AiBilingualTranslateResult,
        favoriteIndices: Set<Int>,
        glossary: List<BilingualGlossaryTerm>
    ): File? {
        val cleanName = result.documentTitle.ifBlank { "Iki_Dilli_Ceviri" }
            .replace(Regex("[^a-zA-Z0-9çğıöşüÇĞİÖŞÜ_-]"), "_")
            .take(36)
        val outFile = File(
            DocumentImageProcessor.getExportDir(context),
            "${cleanName}_Iki_Sutun_${System.currentTimeMillis()}.pdf"
        )
        val ok = FileOutputStream(outFile).use { fos ->
            writePdf(fos, result, favoriteIndices, glossary, context)
        }
        return if (ok && outFile.exists() && outFile.length() > 0L) {
            outFile
        } else {
            outFile.delete()
            null
        }
    }

    fun exportToUri(
        context: Context,
        targetUri: Uri,
        result: AiBilingualTranslateResult,
        favoriteIndices: Set<Int>,
        glossary: List<BilingualGlossaryTerm>
    ): Boolean {
        return try {
            context.contentResolver.openOutputStream(targetUri)?.use { out ->
                writePdf(out, result, favoriteIndices, glossary, context)
            } ?: false
        } catch (e: Exception) {
            Log.e(TAG, "exportToUri failed", e)
            CrashGuard.recordException(context, "İki Dilli PDF Kaydetme", e)
            false
        }
    }
}
