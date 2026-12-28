package com.example.scanner

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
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
 * Generates a clean, Turkish-safe multi-page PDF table report with automatic
 * portrait/landscape orientation, wrapping cells, zebra striping, and repeating headers.
 */
object TablePdfExporter {

    private const val TAG = "TablePdfExporter"
    private const val MARGIN_X = 32f
    private const val TOP_MARGIN = 40f
    private const val BOTTOM_MARGIN = 46f

    private fun writePdf(
        outputStream: OutputStream,
        title: String,
        headers: List<String>,
        rows: List<List<String>>,
        note: String,
        context: Context? = null
    ): Boolean {
        val doc = PdfDocument()
        return try {
            val colCount = maxOf(headers.size, rows.maxOfOrNull { it.size } ?: 0).coerceAtLeast(1)
            val isLandscape = colCount >= 5
            val pageW = if (isLandscape) 842 else 595
            val pageH = if (isLandscape) 595 else 842
            val contentW = pageW - MARGIN_X * 2f
            val rowNumColW = 30f
            val dataAreaW = (contentW - rowNumColW).coerceAtLeast(120f)
            val colW = dataAreaW / colCount.toFloat()

            val safeTitle = title.ifBlank { "Taranan Tablo Raporu" }
            val dateStr = SimpleDateFormat("d MMMM yyyy, HH:mm", Locale.forLanguageTag("tr-TR")).format(Date())

            val accent = Color.parseColor("#0F766E")
            val headerBg = Color.parseColor("#115E59")
            val zebraBg = Color.parseColor("#F0FDFA")
            val borderCol = Color.parseColor("#CBD5E1")
            val textDark = Color.parseColor("#0F172A")
            val textMuted = Color.parseColor("#475569")

            val bannerTitlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = 15.5f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val bannerMetaPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#CCFBF1")
                textSize = 9f
            }
            val thPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = (if (colCount >= 7) 7.5f else 8.8f)
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val tdPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = textDark
                textSize = (if (colCount >= 7) 7.5f else 8.5f)
            }
            val notePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = textMuted
                textSize = 8.8f
            }
            val footerPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = textMuted
                textSize = 8f
            }

            val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = borderCol
                strokeWidth = 0.6f
                style = Paint.Style.STROKE
            }
            val fillHeaderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = headerBg }
            val fillZebraPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = zebraBg }
            val fillWhitePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }

            var pageNumber = 1
            var page = doc.startPage(PdfDocument.PageInfo.Builder(pageW, pageH, pageNumber).create())
            var canvas: Canvas = page.canvas
            val maxY = pageH - BOTTOM_MARGIN

            fun finishCurrentPage() {
                canvas.drawLine(MARGIN_X, pageH - 32f, pageW - MARGIN_X, pageH - 32f, linePaint)
                canvas.drawText(
                    "docscanner • Tablo PDF Raporu ($colCount sütun, ${rows.size} satır)",
                    MARGIN_X,
                    pageH - 19f,
                    footerPaint
                )
                val pStr = "Sayfa $pageNumber"
                canvas.drawText(pStr, pageW - MARGIN_X - footerPaint.measureText(pStr), pageH - 19f, footerPaint)
                doc.finishPage(page)
            }

            fun drawHeaderRow(startY: Float): Float {
                val cellTextW = (colW - 8f).toInt().coerceAtLeast(24)
                val layouts = (0 until colCount).map { c ->
                    val label = headers.getOrElse(c) { "Sütun ${c + 1}" }.ifBlank { "Sütun ${c + 1}" }
                    StaticLayout.Builder.obtain(label, 0, label.length, thPaint, cellTextW)
                        .setMaxLines(3)
                        .build()
                }
                val h = ((layouts.maxOfOrNull { it.height } ?: 12) + 12f).coerceAtLeast(22f)
                val rowRect = RectF(MARGIN_X, startY, pageW - MARGIN_X, startY + h)
                canvas.drawRect(rowRect, fillHeaderPaint)
                canvas.drawText("#", MARGIN_X + 10f, startY + h / 2f + 3f, thPaint)
                canvas.drawLine(MARGIN_X + rowNumColW, startY, MARGIN_X + rowNumColW, startY + h, linePaint)
                layouts.forEachIndexed { idx, layout ->
                    val cx = MARGIN_X + rowNumColW + idx * colW
                    canvas.save()
                    canvas.translate(cx + 4f, startY + (h - layout.height) / 2f)
                    layout.draw(canvas)
                    canvas.restore()
                    if (idx < colCount - 1) {
                        canvas.drawLine(cx + colW, startY, cx + colW, startY + h, linePaint)
                    }
                }
                canvas.drawRect(rowRect, linePaint)
                return startY + h
            }

            fun startNextPage(): Float {
                finishCurrentPage()
                pageNumber++
                page = doc.startPage(PdfDocument.PageInfo.Builder(pageW, pageH, pageNumber).create())
                canvas = page.canvas
                canvas.drawColor(Color.WHITE)
                canvas.drawText("${safeTitle.take(54)} • Tablo Raporu", MARGIN_X, 24f, footerPaint)
                canvas.drawLine(MARGIN_X, 30f, pageW - MARGIN_X, 30f, linePaint)
                return drawHeaderRow(TOP_MARGIN - 2f)
            }

            canvas.drawColor(Color.WHITE)

            // Banner header
            val titleLayout = StaticLayout.Builder.obtain(
                safeTitle, 0, safeTitle.length, bannerTitlePaint, (contentW - 28f).toInt()
            ).setMaxLines(2).build()
            val bannerH = 20f + titleLayout.height + 24f
            canvas.drawRoundRect(
                RectF(MARGIN_X, 24f, pageW - MARGIN_X, 24f + bannerH),
                10f, 10f,
                Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accent }
            )
            canvas.save()
            canvas.translate(MARGIN_X + 14f, 34f)
            titleLayout.draw(canvas)
            canvas.restore()
            canvas.drawText(
                "${rows.size} satır  •  $colCount sütun  •  ${if (isLandscape) "Yatay A4" else "Dikey A4"}  •  $dateStr",
                MARGIN_X + 14f,
                24f + bannerH - 9f,
                bannerMetaPaint
            )

            var y = 24f + bannerH + 12f
            if (note.isNotBlank()) {
                val nLayout = StaticLayout.Builder.obtain(
                    note, 0, note.length, notePaint, contentW.toInt()
                ).setLineSpacing(2f, 1.1f).build()
                canvas.save()
                canvas.translate(MARGIN_X, y)
                nLayout.draw(canvas)
                canvas.restore()
                y += nLayout.height + 10f
            }

            y = drawHeaderRow(y)

            val cellTextW = (colW - 8f).toInt().coerceAtLeast(24)
            rows.forEachIndexed { rIdx, row ->
                val layouts = (0 until colCount).map { c ->
                    val raw = row.getOrElse(c) { "" }.ifBlank { "—" }
                    StaticLayout.Builder.obtain(raw, 0, raw.length, tdPaint, cellTextW)
                        .setLineSpacing(1.5f, 1.06f)
                        .setMaxLines(8)
                        .build()
                }
                val h = ((layouts.maxOfOrNull { it.height } ?: 12) + 10f).coerceAtLeast(20f)
                if (y + h > maxY && y > TOP_MARGIN + 36f) {
                    y = startNextPage()
                }
                val rowRect = RectF(MARGIN_X, y, pageW - MARGIN_X, y + h)
                canvas.drawRect(rowRect, if (rIdx % 2 == 1) fillZebraPaint else fillWhitePaint)
                canvas.drawText("${rIdx + 1}", MARGIN_X + 8f, y + h / 2f + 3f, footerPaint)
                canvas.drawLine(MARGIN_X + rowNumColW, y, MARGIN_X + rowNumColW, y + h, linePaint)
                layouts.forEachIndexed { cIdx, layout ->
                    val cx = MARGIN_X + rowNumColW + cIdx * colW
                    canvas.save()
                    canvas.translate(cx + 4f, y + (h - layout.height) / 2f)
                    layout.draw(canvas)
                    canvas.restore()
                    if (cIdx < colCount - 1) {
                        canvas.drawLine(cx + colW, y, cx + colW, y + h, linePaint)
                    }
                }
                canvas.drawRect(rowRect, linePaint)
                y += h
            }

            finishCurrentPage()
            doc.writeTo(outputStream)
            true
        } catch (e: Exception) {
            Log.e(TAG, "writePdf failed", e)
            context?.let { CrashGuard.recordException(it, "Tablo PDF Oluşturma", e) }
            false
        } finally {
            doc.close()
        }
    }

    fun exportToFile(
        context: Context,
        title: String,
        headers: List<String>,
        rows: List<List<String>>,
        note: String
    ): File? {
        val cleanName = title.ifBlank { "Taranan_Tablo" }
            .replace(Regex("[^a-zA-Z0-9çğıöşüÇĞİÖŞÜ_-]"), "_")
            .take(36)
        val outFile = File(
            DocumentImageProcessor.getExportDir(context),
            "${cleanName}_Tablo_${System.currentTimeMillis()}.pdf"
        )
        val ok = FileOutputStream(outFile).use { fos ->
            writePdf(fos, title, headers, rows, note, context)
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
        title: String,
        headers: List<String>,
        rows: List<List<String>>,
        note: String
    ): Boolean {
        return try {
            context.contentResolver.openOutputStream(targetUri)?.use { out ->
                writePdf(out, title, headers, rows, note, context)
            } ?: false
        } catch (e: Exception) {
            Log.e(TAG, "exportToUri failed", e)
            CrashGuard.recordException(context, "Tablo PDF Kaydetme", e)
            false
        }
    }
}
