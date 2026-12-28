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
 * Exports a color-coded Turkish-safe A4 Document Comparison Diff Report PDF.
 */
object DocumentComparePdfExporter {
    private const val TAG = "DocComparePdfExporter"
    private const val PAGE_W = 595
    private const val PAGE_H = 842
    private const val MARGIN_X = 34f
    private const val TOP_MARGIN = 40f
    private const val BOTTOM_MARGIN = 46f
    private const val CONTENT_W = (PAGE_W - MARGIN_X * 2f).toInt()

    fun exportToFile(
        context: Context,
        titleA: String,
        titleB: String,
        result: AiDocumentCompareResult
    ): File? {
        val outDir = DocumentImageProcessor.getExportDir(context)
        val file = File(outDir, "Karsilastirma_Fark_Raporu_${System.currentTimeMillis()}.pdf")
        val doc = PdfDocument()
        return try {
            val dateStr = SimpleDateFormat("d MMMM yyyy, HH:mm", Locale.forLanguageTag("tr-TR")).format(Date())
            val primary = Color.parseColor("#0369A1")
            val addedCol = Color.parseColor("#047857")
            val addedBg = Color.parseColor("#ECFDF5")
            val removedCol = Color.parseColor("#B91C1C")
            val removedBg = Color.parseColor("#FEF2F2")
            val modCol = Color.parseColor("#B45309")
            val modBg = Color.parseColor("#FFFBEB")
            val textDark = Color.parseColor("#0F172A")
            val textMuted = Color.parseColor("#475569")
            val borderCol = Color.parseColor("#CBD5E1")
            val zebraCol = Color.parseColor("#F8FAFC")

            val bannerTitleP = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = 16.5f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val bannerSubP = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#E0F2FE")
                textSize = 8.6f
            }
            val sectionP = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = primary
                textSize = 11f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val boldP = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = textDark
                textSize = 9.1f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val bodyP = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = textDark
                textSize = 8.8f
            }
            val metaP = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = textMuted
                textSize = 8f
            }
            val footerP = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = textMuted
                textSize = 7.8f
                textAlign = Paint.Align.CENTER
            }
            val lineP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = borderCol
                strokeWidth = 0.6f
                style = Paint.Style.STROKE
            }

            var pageNum = 1
            var page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_W, PAGE_H, pageNum).create())
            var canvas: Canvas = page.canvas
            var y = TOP_MARGIN

            fun makeLayout(text: String, paint: TextPaint, width: Int): StaticLayout =
                StaticLayout.Builder.obtain(text, 0, text.length, paint, width.coerceAtLeast(40))
                    .setLineSpacing(2f, 1.12f)
                    .build()

            fun finishPage() {
                canvas.drawText("docscanner Fark Raporu • Sayfa $pageNum", PAGE_W / 2f, PAGE_H - 18f, footerP)
                doc.finishPage(page)
            }

            fun ensureSpace(needed: Float) {
                if (y + needed > PAGE_H - BOTTOM_MARGIN) {
                    finishPage()
                    pageNum++
                    page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_W, PAGE_H, pageNum).create())
                    canvas = page.canvas
                    canvas.drawColor(Color.WHITE)
                    y = TOP_MARGIN
                    canvas.drawText("Belge Karşılaştırma Fark Raporu", MARGIN_X, y - 10f, metaP)
                    y += 4f
                    canvas.drawLine(MARGIN_X, y, PAGE_W - MARGIN_X, y, lineP)
                    y += 14f
                }
            }

            canvas.drawColor(Color.WHITE)

            // Banner
            val bannerH = 74f
            canvas.drawRoundRect(
                RectF(MARGIN_X, y, PAGE_W - MARGIN_X, y + bannerH),
                12f, 12f,
                Paint(Paint.ANTI_ALIAS_FLAG).apply { color = primary }
            )
            canvas.drawText("Belge Karşılaştırma Fark Raporu", MARGIN_X + 16f, y + 30f, bannerTitleP)
            canvas.drawText("$dateStr  •  ${titleA.ifBlank { "Belge A" }.take(24)}  vs  ${titleB.ifBlank { "Belge B" }.take(24)}", MARGIN_X + 16f, y + 50f, bannerSubP)
            y += bannerH + 14f

            // KPI counts
            val addedCount = result.changes.count { it.changeType == DiffChangeType.ADDED }
            val removedCount = result.changes.count { it.changeType == DiffChangeType.REMOVED }
            val modCount = result.changes.count { it.changeType == DiffChangeType.MODIFIED }
            val gap = 8f
            val boxW = (CONTENT_W - gap * 2f) / 3f
            listOf(
                Triple("Eklenen", "$addedCount fark", addedCol),
                Triple("Silinen", "$removedCount fark", removedCol),
                Triple("Değişen", "$modCount fark", modCol)
            ).forEachIndexed { idx, (label, valText, col) ->
                val bx = MARGIN_X + idx * (boxW + gap)
                val rect = RectF(bx, y, bx + boxW, y + 40f)
                canvas.drawRoundRect(rect, 8f, 8f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = zebraCol })
                canvas.drawRoundRect(rect, 8f, 8f, lineP)
                canvas.drawText(label, bx + 10f, y + 14f, metaP)
                canvas.drawText(valText, bx + 10f, y + 30f, TextPaint(boldP).apply { color = col; textSize = 11f })
            }
            y += 54f

            if (result.summary.isNotBlank()) {
                val sumLayout = makeLayout(result.summary, bodyP, CONTENT_W - 20)
                val sumH = sumLayout.height + 24f
                ensureSpace(sumH + 6f)
                canvas.drawRoundRect(RectF(MARGIN_X, y, PAGE_W - MARGIN_X, y + sumH), 8f, 8f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = zebraCol })
                canvas.drawText("Genel Değerlendirme", MARGIN_X + 10f, y + 14f, sectionP)
                canvas.save()
                canvas.translate(MARGIN_X + 10f, y + 20f)
                sumLayout.draw(canvas)
                canvas.restore()
                y += sumH + 14f
            }

            canvas.drawText("Renkli Fark Detayları (${result.changes.size})", MARGIN_X, y, sectionP)
            y += 10f

            result.changes.forEachIndexed { idx, item ->
                val (typeLabel, fg, bg) = when (item.changeType) {
                    DiffChangeType.ADDED -> Triple("EKLENDİ", addedCol, addedBg)
                    DiffChangeType.REMOVED -> Triple("SİLİNDİ", removedCol, removedBg)
                    DiffChangeType.MODIFIED -> Triple("DEĞİŞTİ", modCol, modBg)
                }
                val headLayout = makeLayout("${idx + 1}. ${item.sectionTitle.ifBlank { "Bölüm" }}  [$typeLabel]", TextPaint(boldP).apply { color = fg }, CONTENT_W - 22)
                val beforeLayout = if (item.beforeText.isNotBlank()) makeLayout("Önce: ${item.beforeText}", bodyP, CONTENT_W - 24) else null
                val afterLayout = if (item.afterText.isNotBlank()) makeLayout("Sonra: ${item.afterText}", bodyP, CONTENT_W - 24) else null
                val noteLayout = if (item.impactNote.isNotBlank()) makeLayout("Etki: ${item.impactNote}", metaP, CONTENT_W - 24) else null
                val cardH = headLayout.height + (beforeLayout?.height?.plus(4) ?: 0) + (afterLayout?.height?.plus(4) ?: 0) + (noteLayout?.height?.plus(4) ?: 0) + 18f

                ensureSpace(cardH + 8f)
                val rect = RectF(MARGIN_X, y, PAGE_W - MARGIN_X, y + cardH)
                canvas.drawRoundRect(rect, 8f, 8f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = bg })
                canvas.drawRect(MARGIN_X, y, MARGIN_X + 4f, y + cardH, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = fg })

                var cy = y + 8f
                canvas.save()
                canvas.translate(MARGIN_X + 12f, cy)
                headLayout.draw(canvas)
                canvas.restore()
                cy += headLayout.height + 4f
                beforeLayout?.let {
                    canvas.save(); canvas.translate(MARGIN_X + 12f, cy); it.draw(canvas); canvas.restore()
                    cy += it.height + 4f
                }
                afterLayout?.let {
                    canvas.save(); canvas.translate(MARGIN_X + 12f, cy); it.draw(canvas); canvas.restore()
                    cy += it.height + 4f
                }
                noteLayout?.let {
                    canvas.save(); canvas.translate(MARGIN_X + 12f, cy); it.draw(canvas); canvas.restore()
                }
                y += cardH + 8f
            }

            finishPage()
            FileOutputStream(file).use { doc.writeTo(it) }
            if (file.exists() && file.length() > 0L) file else null
        } catch (e: Exception) {
            Log.e(TAG, "Compare PDF failed", e)
            CrashGuard.recordException(context, "Belge Karşılaştırma PDF", e)
            runCatching { file.delete() }
            null
        } finally {
            runCatching { doc.close() }
        }
    }
}
