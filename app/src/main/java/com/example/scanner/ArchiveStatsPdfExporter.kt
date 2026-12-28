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

data class ArchiveCategoryStat(
    val label: String,
    val count: Int,
    val colorHex: Int
)

data class ArchiveMonthStat(
    val monthLabel: String,
    val count: Int
)

data class ArchiveStatsPdfPayload(
    val totalDocs: Int,
    val totalPages: Int,
    val ocrCoveragePercent: Int,
    val totalReceiptSpendFormatted: String,
    val totalFolders: Int,
    val emptyFoldersCount: Int,
    val categoryStats: List<ArchiveCategoryStat>,
    val monthlyStats: List<ArchiveMonthStat>,
    val aiInsight: String = ""
)

/**
 * Generates a graphical Turkish-safe A4 monthly archive statistics PDF with vector bar charts.
 */
object ArchiveStatsPdfExporter {
    private const val TAG = "ArchiveStatsPdf"
    private const val PAGE_W = 595
    private const val PAGE_H = 842
    private const val MARGIN_X = 34f
    private const val TOP_MARGIN = 40f
    private const val CONTENT_W = (PAGE_W - MARGIN_X * 2f).toInt()

    fun exportToFile(context: Context, payload: ArchiveStatsPdfPayload): File? {
        val outDir = DocumentImageProcessor.getExportDir(context)
        val file = File(outDir, "Arsiv_Istatistik_Raporu_${System.currentTimeMillis()}.pdf")
        val doc = PdfDocument()
        return try {
            val dateStr = SimpleDateFormat("d MMMM yyyy, HH:mm", Locale.forLanguageTag("tr-TR")).format(Date())
            val primary = Color.parseColor("#0F766E")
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
                color = Color.parseColor("#CCFBF1")
                textSize = 8.8f
            }
            val sectionP = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = primary
                textSize = 11f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val boldP = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = textDark
                textSize = 9.4f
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
            val lineP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = borderCol
                strokeWidth = 0.6f
                style = Paint.Style.STROKE
            }

            val page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_W, PAGE_H, 1).create())
            val canvas: Canvas = page.canvas
            canvas.drawColor(Color.WHITE)
            var y = TOP_MARGIN

            // Banner
            val bannerH = 72f
            canvas.drawRoundRect(RectF(MARGIN_X, y, PAGE_W - MARGIN_X, y + bannerH), 12f, 12f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = primary })
            canvas.drawText("Aylık Arşiv & Kategori İstatistik Raporu", MARGIN_X + 16f, y + 30f, bannerTitleP)
            canvas.drawText("Oluşturulma: $dateStr", MARGIN_X + 16f, y + 50f, bannerSubP)
            y += bannerH + 16f

            // KPI row
            val gap = 8f
            val boxW = (CONTENT_W - gap * 3f) / 4f
            listOf(
                "Belge" to "${payload.totalDocs}",
                "Sayfa" to "${payload.totalPages}",
                "OCR Oranı" to "%${payload.ocrCoveragePercent}",
                "Harcama" to payload.totalReceiptSpendFormatted
            ).forEachIndexed { idx, (label, value) ->
                val bx = MARGIN_X + idx * (boxW + gap)
                val rect = RectF(bx, y, bx + boxW, y + 46f)
                canvas.drawRoundRect(rect, 8f, 8f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = zebraCol })
                canvas.drawRoundRect(rect, 8f, 8f, lineP)
                canvas.drawText(label, bx + 8f, y + 15f, metaP)
                canvas.drawText(value.take(12), bx + 8f, y + 34f, TextPaint(boldP).apply { color = primary; textSize = 11f })
            }
            y += 62f

            // Category Horizontal Bar Chart
            canvas.drawText("Kategori Dağılımı", MARGIN_X, y, sectionP)
            y += 12f
            val maxCat = payload.categoryStats.maxOfOrNull { it.count }?.coerceAtLeast(1) ?: 1
            val labelColW = 105f
            val maxBarW = CONTENT_W - labelColW - 44f
            payload.categoryStats.forEach { stat ->
                canvas.drawText(stat.label.take(18), MARGIN_X, y + 12f, bodyP)
                val trackRect = RectF(MARGIN_X + labelColW, y + 2f, MARGIN_X + labelColW + maxBarW, y + 14f)
                canvas.drawRoundRect(trackRect, 4f, 4f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#E2E8F0") })
                val bw = (stat.count.toFloat() / maxCat.toFloat()) * maxBarW
                if (bw > 0f) {
                    canvas.drawRoundRect(
                        RectF(trackRect.left, trackRect.top, trackRect.left + bw.coerceAtLeast(6f), trackRect.bottom),
                        4f, 4f,
                        Paint(Paint.ANTI_ALIAS_FLAG).apply { color = stat.colorHex }
                    )
                }
                canvas.drawText("${stat.count}", trackRect.right + 8f, y + 12f, boldP)
                y += 22f
            }
            y += 18f

            // Monthly Column Bar Chart
            canvas.drawText("Son 6 Ay Tarama Aktivitesi", MARGIN_X, y, sectionP)
            y += 14f
            val chartH = 120f
            val chartBottom = y + chartH
            val maxM = payload.monthlyStats.maxOfOrNull { it.count }?.coerceAtLeast(1) ?: 1
            val colSlot = if (payload.monthlyStats.isNotEmpty()) CONTENT_W.toFloat() / payload.monthlyStats.size else CONTENT_W.toFloat()
            canvas.drawLine(MARGIN_X, chartBottom, PAGE_W - MARGIN_X, chartBottom, lineP)
            payload.monthlyStats.forEachIndexed { idx, m ->
                val cx = MARGIN_X + idx * colSlot + colSlot / 2f
                val barW = (colSlot * 0.48f).coerceAtMost(36f)
                val barH = (m.count.toFloat() / maxM.toFloat()) * (chartH - 22f)
                if (barH > 0f) {
                    canvas.drawRoundRect(
                        RectF(cx - barW / 2f, chartBottom - barH, cx + barW / 2f, chartBottom),
                        5f, 5f,
                        Paint(Paint.ANTI_ALIAS_FLAG).apply { color = primary }
                    )
                }
                val countP = TextPaint(boldP).apply { textAlign = Paint.Align.CENTER; textSize = 8.4f }
                canvas.drawText("${m.count}", cx, chartBottom - barH - 5f, countP)
                val monthP = TextPaint(metaP).apply { textAlign = Paint.Align.CENTER }
                canvas.drawText(m.monthLabel, cx, chartBottom + 13f, monthP)
            }
            y = chartBottom + 34f

            // Folder summary
            canvas.drawText("Klasör Özeti: ${payload.totalFolders} toplam klasör (${payload.emptyFoldersCount} boş)", MARGIN_X, y, bodyP)
            y += 22f

            // AI Insight
            if (payload.aiInsight.isNotBlank()) {
                canvas.drawText("Yapay Zeka Aylık Arşiv Yorumu", MARGIN_X, y, sectionP)
                y += 10f
                val insightLayout = StaticLayout.Builder.obtain(payload.aiInsight, 0, payload.aiInsight.length, bodyP, CONTENT_W - 22)
                    .setLineSpacing(2f, 1.15f)
                    .build()
                val boxH = insightLayout.height + 20f
                canvas.drawRoundRect(RectF(MARGIN_X, y, PAGE_W - MARGIN_X, y + boxH), 8f, 8f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#F0FDFA") })
                canvas.drawRect(MARGIN_X, y, MARGIN_X + 4f, y + boxH, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = primary })
                canvas.save()
                canvas.translate(MARGIN_X + 12f, y + 10f)
                insightLayout.draw(canvas)
                canvas.restore()
            }

            canvas.drawText(
                "docscanner Arşiv İstatistik Raporu • Sayfa 1",
                PAGE_W / 2f,
                PAGE_H - 18f,
                TextPaint(metaP).apply { textAlign = Paint.Align.CENTER }
            )
            doc.finishPage(page)
            FileOutputStream(file).use { doc.writeTo(it) }
            if (file.exists() && file.length() > 0L) file else null
        } catch (e: Exception) {
            Log.e(TAG, "Archive stats PDF failed", e)
            CrashGuard.recordException(context, "Arşiv İstatistikleri PDF", e)
            runCatching { file.delete() }
            null
        } finally {
            runCatching { doc.close() }
        }
    }
}
