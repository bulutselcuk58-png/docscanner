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
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class ReceiptPdfMonthPoint(
    val shortLabel: String,
    val totalAmount: Double,
    val count: Int
)

data class ReceiptPdfCategorySlice(
    val label: String,
    val amount: Double,
    val sharePercent: Float,
    val colorArgb: Int,
    val count: Int
)

data class ReceiptPdfRow(
    val merchantOrTitle: String,
    val categoryLabel: String,
    val dateLabel: String,
    val vatAmount: Double,
    val totalAmount: Double
)

data class ReceiptPdfReportPayload(
    val currency: String,
    val filterSummary: String,
    val totalReceiptCount: Int,
    val totalSpend: Double,
    val totalVat: Double,
    val monthlyBudgetTarget: Double,
    val monthlyPoints: List<ReceiptPdfMonthPoint>,
    val categorySlices: List<ReceiptPdfCategorySlice>,
    val rows: List<ReceiptPdfRow>,
    val aiAnalysis: AiBudgetAnalysisResult?
)

/**
 * Generates a Turkish-safe multi-page A4 expense & budget report PDF with
 * native vector monthly bar chart, category donut chart, optional AI anomaly/savings
 * insights, and a categorized receipt table.
 */
object ReceiptReportPdfExporter {

    private const val TAG = "ReceiptReportPdf"
    private const val PAGE_W = 595
    private const val PAGE_H = 842
    private const val MARGIN_X = 34f
    private const val TOP_MARGIN = 42f
    private const val BOTTOM_MARGIN = 46f
    private const val CONTENT_W = (PAGE_W - MARGIN_X * 2f).toInt()

    private fun writePdf(
        outputStream: OutputStream,
        payload: ReceiptPdfReportPayload,
        context: Context? = null
    ): Boolean {
        val doc = PdfDocument()
        return try {
            val trLocale = Locale.forLanguageTag("tr-TR")
            val numFmt = NumberFormat.getNumberInstance(trLocale).apply {
                minimumFractionDigits = 2
                maximumFractionDigits = 2
            }
            val dateStr = SimpleDateFormat("d MMMM yyyy, HH:mm", trLocale).format(Date())
            val accent = Color.parseColor("#0F766E")
            val accentTint = Color.parseColor("#F0FDFA")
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
                textSize = 9f
            }
            val sectionP = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = accent
                textSize = 11f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val boldP = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = textDark
                textSize = 9.5f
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

            var pageNumber = 1
            var page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_W, PAGE_H, pageNumber).create())
            var canvas: Canvas = page.canvas
            val maxY = PAGE_H - BOTTOM_MARGIN

            fun finishCurrentPage() {
                canvas.drawLine(MARGIN_X, PAGE_H - 32f, PAGE_W - MARGIN_X, PAGE_H - 32f, lineP)
                canvas.drawText(
                    "docscanner • Kategorili Grafikli Harcama & Bütçe Raporu (${payload.currency})",
                    MARGIN_X,
                    PAGE_H - 18f,
                    metaP
                )
                val pText = "Sayfa $pageNumber"
                canvas.drawText(pText, PAGE_W - MARGIN_X - metaP.measureText(pText), PAGE_H - 18f, metaP)
                doc.finishPage(page)
            }

            fun startNextPage(): Float {
                finishCurrentPage()
                pageNumber++
                page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_W, PAGE_H, pageNumber).create())
                canvas = page.canvas
                canvas.drawColor(Color.WHITE)
                canvas.drawText("Harcama & Bütçe Raporu • ${payload.currency}", MARGIN_X, 24f, metaP)
                canvas.drawLine(MARGIN_X, 30f, PAGE_W - MARGIN_X, 30f, lineP)
                return TOP_MARGIN
            }

            canvas.drawColor(Color.WHITE)

            // Header Banner
            val bannerH = 66f
            canvas.drawRoundRect(
                RectF(MARGIN_X, 26f, PAGE_W - MARGIN_X, 26f + bannerH),
                10f, 10f,
                Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accent }
            )
            canvas.drawText("Kategorili Harcama & Bütçe Raporu", MARGIN_X + 14f, 50f, bannerTitleP)
            canvas.drawText(
                "Filtre: ${payload.filterSummary.take(64)}  •  $dateStr",
                MARGIN_X + 14f,
                68f,
                bannerSubP
            )
            canvas.drawText(
                "${payload.totalReceiptCount} fiş/fatura  •  Para Birimi: ${payload.currency}",
                MARGIN_X + 14f,
                82f,
                bannerSubP
            )

            var y = 26f + bannerH + 12f

            // 3 KPI Boxes
            val kpiGap = 8f
            val kpiW = (CONTENT_W - kpiGap * 2f) / 3f
            val kpiH = 48f
            val kpis = listOf(
                Triple("Fiş / Fatura Sayısı", "${payload.totalReceiptCount} kayıt", payload.currency),
                Triple("Toplam Harcama", "${numFmt.format(payload.totalSpend)}", payload.currency),
                Triple("Toplam KDV", "${numFmt.format(payload.totalVat)}", payload.currency)
            )
            kpis.forEachIndexed { idx, (lbl, valTxt, sub) ->
                val x = MARGIN_X + idx * (kpiW + kpiGap)
                val rect = RectF(x, y, x + kpiW, y + kpiH)
                canvas.drawRoundRect(rect, 7f, 7f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = if (idx == 1) accentTint else zebraCol })
                canvas.drawRoundRect(rect, 7f, 7f, Paint(lineP).apply { color = if (idx == 1) accent else borderCol })
                canvas.drawText(lbl, x + 9f, y + 14f, metaP)
                val vPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = if (idx == 1) accent else textDark
                    textSize = 12.5f
                    typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                }
                canvas.drawText(valTxt, x + 9f, y + 31f, vPaint)
                canvas.drawText(sub, x + 9f, y + 42f, metaP)
            }
            y += kpiH + 10f

            // Optional Budget Progress Bar
            if (payload.monthlyBudgetTarget > 0.0) {
                val ratio = (payload.totalSpend / payload.monthlyBudgetTarget).toFloat().coerceIn(0f, 1.5f)
                val barCol = when {
                    ratio >= 1f -> Color.parseColor("#DC2626")
                    ratio >= 0.8f -> Color.parseColor("#D97706")
                    else -> accent
                }
                val bRect = RectF(MARGIN_X, y, PAGE_W - MARGIN_X, y + 30f)
                canvas.drawRoundRect(bRect, 6f, 6f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = zebraCol })
                canvas.drawRoundRect(bRect, 6f, 6f, lineP)
                canvas.drawText(
                    "Bütçe Hedefi: ${numFmt.format(payload.totalSpend)} / ${numFmt.format(payload.monthlyBudgetTarget)} ${payload.currency} (%${(ratio * 100).toInt()})",
                    MARGIN_X + 10f, y + 13f, boldP
                )
                val track = RectF(MARGIN_X + 10f, y + 19f, PAGE_W - MARGIN_X - 10f, y + 25f)
                canvas.drawRoundRect(track, 3f, 3f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#E2E8F0") })
                val fillW = track.width() * ratio.coerceIn(0f, 1f)
                canvas.drawRoundRect(RectF(track.left, track.top, track.left + fillW, track.bottom), 3f, 3f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = barCol })
                y += 40f
            }

            // Native Vector Charts Row: Left = 6-month Bar Chart, Right = Category Donut Chart
            if (payload.monthlyPoints.isNotEmpty() || payload.categorySlices.isNotEmpty()) {
                val chartCardH = 166f
                val gap = 10f
                val leftW = (CONTENT_W - gap) * 0.52f
                val rightW = (CONTENT_W - gap) * 0.48f

                // Left Card: Monthly Bar Chart
                val lRect = RectF(MARGIN_X, y, MARGIN_X + leftW, y + chartCardH)
                canvas.drawRoundRect(lRect, 8f, 8f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE })
                canvas.drawRoundRect(lRect, 8f, 8f, lineP)
                canvas.drawText("Aylık Harcama Trendi", lRect.left + 10f, lRect.top + 16f, boldP)

                val maxBar = (payload.monthlyPoints.maxOfOrNull { it.totalAmount } ?: 0.0).coerceAtLeast(1.0)
                val plotL = lRect.left + 12f
                val plotR = lRect.right - 12f
                val plotT = lRect.top + 32f
                val plotB = lRect.bottom - 26f
                val plotH = plotB - plotT

                // Subtle grid lines
                for (step in listOf(0.25f, 0.5f, 0.75f, 1f)) {
                    val gy = plotB - plotH * step
                    canvas.drawLine(plotL, gy, plotR, gy, Paint(lineP).apply { color = Color.parseColor("#E2E8F0") })
                }

                val pts = payload.monthlyPoints
                if (pts.isNotEmpty()) {
                    val slotW = (plotR - plotL) / pts.size.toFloat()
                    val barW = (slotW * 0.52f).coerceIn(10f, 26f)
                    pts.forEachIndexed { idx, pt ->
                        val ratio = (pt.totalAmount / maxBar).toFloat().coerceIn(0f, 1f)
                        val barH = if (pt.totalAmount > 0.0) (plotH * ratio).coerceAtLeast(4f) else 2f
                        val bx = plotL + idx * slotW + (slotW - barW) / 2f
                        val by = plotB - barH
                        val col = if (idx == pts.lastIndex || pt.totalAmount == maxBar) accent else Color.parseColor("#5EEAD4")
                        canvas.drawRoundRect(RectF(bx, by, bx + barW, plotB), 3f, 3f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = col })
                        val lblW = metaP.measureText(pt.shortLabel)
                        canvas.drawText(pt.shortLabel, bx + barW / 2f - lblW / 2f, plotB + 12f, metaP)
                        if (pt.totalAmount > 0.0) {
                            val amtShort = "${pt.totalAmount.toInt()}"
                            val tinyP = TextPaint(metaP).apply { textSize = 6.8f; color = textDark }
                            val tw = tinyP.measureText(amtShort)
                            canvas.drawText(amtShort, bx + barW / 2f - tw / 2f, (by - 3f).coerceAtLeast(plotT), tinyP)
                        }
                    }
                }

                // Right Card: Category Donut Chart + Legend
                val rRect = RectF(MARGIN_X + leftW + gap, y, PAGE_W - MARGIN_X, y + chartCardH)
                canvas.drawRoundRect(rRect, 8f, 8f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE })
                canvas.drawRoundRect(rRect, 8f, 8f, lineP)
                canvas.drawText("Kategori Dağılımı", rRect.left + 10f, rRect.top + 16f, boldP)

                val cx = rRect.left + 58f
                val cy = rRect.top + 88f
                val radius = 38f
                val ringRect = RectF(cx - radius, cy - radius, cx + radius, cy + radius)
                val ringStroke = 15f
                val bgRingP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.parseColor("#E2E8F0")
                    style = Paint.Style.STROKE
                    strokeWidth = ringStroke
                }
                canvas.drawArc(ringRect, 0f, 360f, false, bgRingP)

                var startAngle = -90f
                val slices = payload.categorySlices
                slices.forEach { sl ->
                    val sweep = (sl.sharePercent / 100f) * 360f
                    if (sweep > 0.5f) {
                        val arcP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                            color = sl.colorArgb
                            style = Paint.Style.STROKE
                            strokeWidth = ringStroke
                        }
                        canvas.drawArc(ringRect, startAngle, (sweep - 1.5f).coerceAtLeast(1f), false, arcP)
                        startAngle += sweep
                    }
                }
                val centerP = TextPaint(boldP).apply { textSize = 8f; textAlign = Paint.Align.CENTER }
                canvas.drawText("${slices.size} grup", cx, cy + 3f, centerP)

                var ly = rRect.top + 36f
                slices.take(6).forEach { sl ->
                    val dotP = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = sl.colorArgb }
                    canvas.drawCircle(rRect.left + 114f, ly - 3f, 4f, dotP)
                    val lText = "${sl.label.take(15)} (%${sl.sharePercent.toInt()})"
                    canvas.drawText(lText, rRect.left + 123f, ly, metaP)
                    val aText = "${numFmt.format(sl.amount)}"
                    canvas.drawText(aText, rRect.left + 123f, ly + 9f, TextPaint(metaP).apply { textSize = 7f; color = textDark })
                    ly += 21f
                }

                y += chartCardH + 14f
            }

            // Optional AI Savings & Anomaly Section
            val ai = payload.aiAnalysis
            if (ai != null && ai.hasContent) {
                if (y + 90f > maxY) y = startNextPage()
                canvas.drawText("YZ Tasarruf ve Anormal Harcama Analizi", MARGIN_X, y + 10f, sectionP)
                y += 18f

                if (ai.summary.isNotBlank() || ai.potentialSavingsText.isNotBlank()) {
                    val txt = buildString {
                        if (ai.potentialSavingsText.isNotBlank()) appendLine("Tahmini Tasarruf Potansiyeli: ${ai.potentialSavingsText}")
                        if (ai.summary.isNotBlank()) append(ai.summary)
                    }.trim()
                    val sLayout = StaticLayout.Builder.obtain(txt, 0, txt.length, bodyP, CONTENT_W - 22)
                        .setLineSpacing(2f, 1.12f).build()
                    val bH = sLayout.height + 14f
                    if (y + bH > maxY) y = startNextPage()
                    canvas.drawRoundRect(RectF(MARGIN_X, y, PAGE_W - MARGIN_X, y + bH), 7f, 7f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accentTint })
                    canvas.drawRoundRect(RectF(MARGIN_X, y, PAGE_W - MARGIN_X, y + bH), 7f, 7f, Paint(lineP).apply { color = accent })
                    canvas.save()
                    canvas.translate(MARGIN_X + 11f, y + 7f)
                    sLayout.draw(canvas)
                    canvas.restore()
                    y += bH + 8f
                }

                if (ai.anomalies.isNotEmpty()) {
                    val aText = ai.anomalies.joinToString("\n") { a ->
                        val amt = if (a.amountText.isNotBlank()) " (${a.amountText})" else ""
                        "• [${a.severity}] ${a.title}$amt — ${a.reason}"
                    }
                    val aLayout = StaticLayout.Builder.obtain(aText, 0, aText.length, bodyP, CONTENT_W - 22)
                        .setLineSpacing(2f, 1.12f).build()
                    val aH = aLayout.height + 24f
                    if (y + aH > maxY) y = startNextPage()
                    canvas.drawRoundRect(RectF(MARGIN_X, y, PAGE_W - MARGIN_X, y + aH), 7f, 7f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#FEF2F2") })
                    canvas.drawRoundRect(RectF(MARGIN_X, y, PAGE_W - MARGIN_X, y + aH), 7f, 7f, Paint(lineP).apply { color = Color.parseColor("#DC2626") })
                    canvas.drawText("Anormal Harcama & Sapma Uyarıları", MARGIN_X + 11f, y + 14f, TextPaint(boldP).apply { color = Color.parseColor("#B91C1C") })
                    canvas.save()
                    canvas.translate(MARGIN_X + 11f, y + 20f)
                    aLayout.draw(canvas)
                    canvas.restore()
                    y += aH + 8f
                }

                if (ai.savingsTips.isNotEmpty()) {
                    val tText = ai.savingsTips.joinToString("\n") { "• $it" }
                    val tLayout = StaticLayout.Builder.obtain(tText, 0, tText.length, bodyP, CONTENT_W - 22)
                        .setLineSpacing(2f, 1.12f).build()
                    val tH = tLayout.height + 24f
                    if (y + tH > maxY) y = startNextPage()
                    canvas.drawRoundRect(RectF(MARGIN_X, y, PAGE_W - MARGIN_X, y + tH), 7f, 7f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = zebraCol })
                    canvas.drawRoundRect(RectF(MARGIN_X, y, PAGE_W - MARGIN_X, y + tH), 7f, 7f, lineP)
                    canvas.drawText("Tasarruf Önerileri", MARGIN_X + 11f, y + 14f, boldP)
                    canvas.save()
                    canvas.translate(MARGIN_X + 11f, y + 20f)
                    tLayout.draw(canvas)
                    canvas.restore()
                    y += tH + 12f
                }
            }

            // Receipt Detail Table
            if (payload.rows.isNotEmpty()) {
                if (y + 60f > maxY) y = startNextPage()
                canvas.drawText("Kategorili Fiş & Fatura Listesi (${payload.rows.size})", MARGIN_X, y + 10f, sectionP)
                y += 18f

                val colX = floatArrayOf(
                    MARGIN_X,
                    MARGIN_X + 185f,
                    MARGIN_X + 305f,
                    MARGIN_X + 375f,
                    MARGIN_X + 448f,
                    PAGE_W - MARGIN_X
                )
                val headers = listOf("Satıcı / Belge", "Kategori", "Tarih", "KDV", "Toplam")
                fun drawTableHeader(startY: Float): Float {
                    canvas.drawRect(RectF(MARGIN_X, startY, PAGE_W - MARGIN_X, startY + 20f), Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accent })
                    val thP = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = Color.WHITE
                        textSize = 8.3f
                        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                    }
                    headers.forEachIndexed { idx, h ->
                        canvas.drawText(h, colX[idx] + 6f, startY + 13f, thP)
                    }
                    return startY + 20f
                }

                y = drawTableHeader(y)
                payload.rows.forEachIndexed { rIdx, r ->
                    val rowH = 19f
                    if (y + rowH > maxY) {
                        y = startNextPage()
                        y = drawTableHeader(y)
                    }
                    val rect = RectF(MARGIN_X, y, PAGE_W - MARGIN_X, y + rowH)
                    canvas.drawRect(rect, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = if (rIdx % 2 == 1) zebraCol else Color.WHITE })
                    canvas.drawRect(rect, lineP)
                    canvas.drawText(r.merchantOrTitle.take(30), colX[0] + 6f, y + 12.5f, bodyP)
                    canvas.drawText(r.categoryLabel.take(20), colX[1] + 6f, y + 12.5f, metaP)
                    canvas.drawText(r.dateLabel.take(12), colX[2] + 6f, y + 12.5f, metaP)
                    canvas.drawText(numFmt.format(r.vatAmount), colX[3] + 6f, y + 12.5f, metaP)
                    canvas.drawText("${numFmt.format(r.totalAmount)}", colX[4] + 6f, y + 12.5f, boldP)
                    y += rowH
                }
            }

            finishCurrentPage()
            doc.writeTo(outputStream)
            true
        } catch (e: Exception) {
            Log.e(TAG, "writePdf failed", e)
            context?.let { CrashGuard.recordException(it, "Harcama Raporu PDF Oluşturma", e) }
            false
        } finally {
            doc.close()
        }
    }

    fun exportToFile(context: Context, payload: ReceiptPdfReportPayload): File? {
        val outFile = File(
            DocumentImageProcessor.getExportDir(context),
            "Harcama_Butce_Raporu_${payload.currency}_${System.currentTimeMillis()}.pdf"
        )
        val ok = FileOutputStream(outFile).use { fos -> writePdf(fos, payload, context) }
        return if (ok && outFile.exists() && outFile.length() > 0L) outFile else {
            outFile.delete()
            null
        }
    }

    fun exportToUri(context: Context, targetUri: Uri, payload: ReceiptPdfReportPayload): Boolean {
        return try {
            context.contentResolver.openOutputStream(targetUri)?.use { out ->
                writePdf(out, payload, context)
            } ?: false
        } catch (e: Exception) {
            Log.e(TAG, "exportToUri failed", e)
            CrashGuard.recordException(context, "Harcama Raporu PDF Kaydetme", e)
            false
        }
    }
}
