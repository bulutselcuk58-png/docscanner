package com.example.scanner

import android.content.Context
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
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Generates a Turkish-safe A4 PDF report containing contract risk summary,
 * flagged clauses, recommended revisions, and the negotiation counter-proposal draft.
 */
object ContractAnalysisPdfExporter {
    private const val TAG = "ContractPdfExporter"
    private const val PAGE_W = 595
    private const val PAGE_H = 842
    private const val MARGIN_X = 34f
    private const val TOP_MARGIN = 40f
    private const val BOTTOM_MARGIN = 46f
    private const val CONTENT_W = (PAGE_W - MARGIN_X * 2f).toInt()

    fun exportToFile(
        context: Context,
        title: String,
        reportText: String,
        negotiationReplyText: String = ""
    ): File? {
        if (reportText.isBlank() && negotiationReplyText.isBlank()) return null
        val outDir = DocumentImageProcessor.getExportDir(context)
        val safeName = title.ifBlank { "Sozlesme_Risk_Raporu" }
            .replace(Regex("[^\\p{L}\\p{N}_-]+"), "_")
            .trim('_')
            .take(36)
            .ifBlank { "Sozlesme_Risk_Raporu" }
        val file = File(outDir, "${safeName}_${System.currentTimeMillis()}.pdf")
        val doc = PdfDocument()
        return try {
            val dateStr = SimpleDateFormat("d MMMM yyyy, HH:mm", Locale.forLanguageTag("tr-TR")).format(Date())
            val primary = Color.parseColor("#B45309")
            val primarySoft = Color.parseColor("#FFFBEB")
            val teal = Color.parseColor("#0F766E")
            val textDark = Color.parseColor("#0F172A")
            val textMuted = Color.parseColor("#475569")
            val borderCol = Color.parseColor("#CBD5E1")

            val bannerTitleP = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE; textSize = 16f; typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD) }
            val bannerSubP = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#FEF3C7"); textSize = 8.6f }
            val sectionP = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = primary; textSize = 11f; typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD) }
            val bodyP = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = textDark; textSize = 8.9f }
            val metaP = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = textMuted; textSize = 8f }
            val lineP = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = borderCol; strokeWidth = 0.6f; style = Paint.Style.STROKE }

            var pageNum = 1
            var page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_W, PAGE_H, pageNum).create())
            var canvas: Canvas = page.canvas
            var y = TOP_MARGIN

            fun finishPage() {
                canvas.drawText("docscanner Sözleşme & Revize Raporu • Sayfa $pageNum", PAGE_W / 2f, PAGE_H - 18f, TextPaint(metaP).apply { textAlign = Paint.Align.CENTER })
                doc.finishPage(page)
            }

            fun newPage() {
                finishPage()
                pageNum++
                page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_W, PAGE_H, pageNum).create())
                canvas = page.canvas
                canvas.drawColor(Color.WHITE)
                y = TOP_MARGIN
                canvas.drawText(title.ifBlank { "Sözleşme Risk Raporu" }.take(60), MARGIN_X, y - 10f, metaP)
                y += 4f
                canvas.drawLine(MARGIN_X, y, PAGE_W - MARGIN_X, y, lineP)
                y += 14f
            }

            fun drawWrappedParagraphs(raw: String, heading: String, accentCol: Int, bgTint: Int?) {
                if (y + 44f > PAGE_H - BOTTOM_MARGIN) newPage()
                canvas.drawText(heading, MARGIN_X, y, TextPaint(sectionP).apply { color = accentCol })
                y += 12f
                raw.lines().forEach { line ->
                    val clean = line.trimEnd()
                    if (clean.isBlank()) {
                        y += 6f
                    } else {
                        val layout = StaticLayout.Builder.obtain(clean, 0, clean.length, bodyP, CONTENT_W - 18)
                            .setLineSpacing(2f, 1.12f)
                            .build()
                        if (y + layout.height + 10f > PAGE_H - BOTTOM_MARGIN) newPage()
                        if (bgTint != null) {
                            canvas.drawRect(MARGIN_X, y - 2f, PAGE_W - MARGIN_X, y + layout.height + 3f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = bgTint })
                        }
                        canvas.save()
                        canvas.translate(MARGIN_X + 8f, y)
                        layout.draw(canvas)
                        canvas.restore()
                        y += layout.height + 4f
                    }
                }
                y += 12f
            }

            canvas.drawColor(Color.WHITE)
            canvas.drawRoundRect(RectF(MARGIN_X, y, PAGE_W - MARGIN_X, y + 72f), 12f, 12f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = primary })
            canvas.drawText("Sözleşme Risk & Revizyon Raporu", MARGIN_X + 16f, y + 30f, bannerTitleP)
            canvas.drawText("$dateStr  •  ${title.ifBlank { "Sözleşme Belgesi" }.take(38)}", MARGIN_X + 16f, y + 50f, bannerSubP)
            y += 88f

            if (reportText.isNotBlank()) {
                drawWrappedParagraphs(reportText, "Risk Analizi & İncelenen Maddeler", primary, null)
            }
            if (negotiationReplyText.isNotBlank()) {
                drawWrappedParagraphs(negotiationReplyText, "Müzakere & Karşı Teklif Taslağı", teal, primarySoft)
            }

            finishPage()
            FileOutputStream(file).use { doc.writeTo(it) }
            if (file.exists() && file.length() > 0L) file else null
        } catch (e: Exception) {
            Log.e(TAG, "Contract PDF export failed", e)
            CrashGuard.recordException(context, "Sözleşme Analiz PDF Oluşturma", e)
            runCatching { file.delete() }
            null
        } finally {
            runCatching { doc.close() }
        }
    }
}
