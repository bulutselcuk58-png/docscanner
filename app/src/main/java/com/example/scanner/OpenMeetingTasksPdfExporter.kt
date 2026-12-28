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
 * Exports all open (uncompleted) meeting action items across saved meeting records
 * into a single Turkish-safe printable A4 checklist PDF.
 */
object OpenMeetingTasksPdfExporter {

    private const val TAG = "OpenMeetingTasksPdf"
    private const val PAGE_W = 595
    private const val PAGE_H = 842
    private const val MARGIN_X = 34f
    private const val TOP_MARGIN = 40f
    private const val BOTTOM_MARGIN = 46f
    private const val CONTENT_W = (PAGE_W - MARGIN_X * 2f).toInt()

    fun exportToFile(
        context: Context,
        records: List<SavedMeetingRecord>
    ): File? {
        val outDir = DocumentImageProcessor.getExportDir(context)
        val file = File(outDir, "Acik_Toplanti_Gorevleri_${System.currentTimeMillis()}.pdf")
        return try {
            val ok = FileOutputStream(file).use { out -> writePdf(context, out, records) }
            if (ok && file.exists() && file.length() > 0L) file else null
        } catch (e: Exception) {
            Log.e(TAG, "exportToFile failed", e)
            CrashGuard.recordException(context, "Açık Toplantı Görevleri PDF", e)
            runCatching { file.delete() }
            null
        }
    }

    fun exportToUri(
        context: Context,
        targetUri: Uri,
        records: List<SavedMeetingRecord>
    ): Boolean {
        return try {
            context.contentResolver.openOutputStream(targetUri)?.use { out ->
                writePdf(context, out, records)
            } ?: false
        } catch (e: Exception) {
            Log.e(TAG, "exportToUri failed", e)
            CrashGuard.recordException(context, "Açık Toplantı Görevleri PDF Kaydetme", e)
            false
        }
    }

    private fun writePdf(
        context: Context,
        outputStream: OutputStream,
        records: List<SavedMeetingRecord>
    ): Boolean {
        val doc = PdfDocument()
        return try {
            val trLocale = Locale.forLanguageTag("tr-TR")
            val nowStr = SimpleDateFormat("d MMMM yyyy, HH:mm", trLocale).format(Date())
            val shortDateFmt = SimpleDateFormat("d MMM yyyy", trLocale)

            val grouped = records.mapNotNull { rec ->
                val openItems = rec.result.actionItems.mapIndexedNotNull { idx, item ->
                    if (idx in rec.completedActionIndices) null else item
                }
                if (openItems.isEmpty()) null else rec to openItems
            }
            val totalOpen = grouped.sumOf { it.second.size }
            val totalCompleted = records.sumOf { rec ->
                rec.result.actionItems.indices.count { it in rec.completedActionIndices }
            }

            val accent = Color.parseColor("#0F766E")
            val accentSoft = Color.parseColor("#F0FDFA")
            val amber = Color.parseColor("#B45309")
            val violet = Color.parseColor("#6D28D9")
            val textDark = Color.parseColor("#0F172A")
            val textMuted = Color.parseColor("#475569")
            val borderCol = Color.parseColor("#CBD5E1")
            val zebraCol = Color.parseColor("#F8FAFC")

            val bannerTitleP = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = 17f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val bannerSubP = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#CCFBF1")
                textSize = 9f
            }
            val sectionP = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = accent
                textSize = 10.6f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val bodyP = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = textDark
                textSize = 9.2f
            }
            val boldP = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = textDark
                textSize = 9.2f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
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
            val checkboxP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = accent
                strokeWidth = 1.2f
                style = Paint.Style.STROKE
            }

            var pageNum = 1
            var page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_W, PAGE_H, pageNum).create())
            var canvas: Canvas = page.canvas
            var y = TOP_MARGIN

            fun finishCurrentPage() {
                canvas.drawText(
                    "docscanner Açık Toplantı Görevleri • Sayfa $pageNum",
                    PAGE_W / 2f,
                    PAGE_H - 18f,
                    footerP
                )
                doc.finishPage(page)
            }

            fun ensureSpace(needed: Float) {
                if (y + needed > PAGE_H - BOTTOM_MARGIN) {
                    finishCurrentPage()
                    pageNum++
                    page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_W, PAGE_H, pageNum).create())
                    canvas = page.canvas
                    canvas.drawColor(Color.WHITE)
                    y = TOP_MARGIN
                    canvas.drawText("Açık Toplantı Görevleri Listesi", MARGIN_X, y - 10f, metaP)
                    y += 4f
                    canvas.drawLine(MARGIN_X, y, PAGE_W - MARGIN_X, y, lineP)
                    y += 14f
                }
            }

            fun makeLayout(text: String, paint: TextPaint, width: Int): StaticLayout =
                StaticLayout.Builder.obtain(text, 0, text.length, paint, width.coerceAtLeast(40))
                    .setLineSpacing(2f, 1.12f)
                    .build()

            canvas.drawColor(Color.WHITE)

            // Header Banner
            val bannerH = 74f
            canvas.drawRoundRect(
                RectF(MARGIN_X, y, PAGE_W - MARGIN_X, y + bannerH),
                12f,
                12f,
                Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accent }
            )
            canvas.drawText("Açık Toplantı Görevleri Listesi", MARGIN_X + 16f, y + 32f, bannerTitleP)
            canvas.drawText(
                "Oluşturulma: $nowStr  •  Toplam ${records.size} toplantı tarandı",
                MARGIN_X + 16f,
                y + 52f,
                bannerSubP
            )
            y += bannerH + 16f

            // KPI Row
            val gap = 8f
            val boxW = (CONTENT_W - gap * 2f) / 3f
            val kpis = listOf(
                Triple("Açık Görev", "$totalOpen madde", amber),
                Triple("İlgili Toplantı", "${grouped.size} kayıt", violet),
                Triple("Tamamlanan", "$totalCompleted madde", accent)
            )
            val kpiBg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = zebraCol }
            kpis.forEachIndexed { idx, (label, value, col) ->
                val bx = MARGIN_X + idx * (boxW + gap)
                val rect = RectF(bx, y, bx + boxW, y + 44f)
                canvas.drawRoundRect(rect, 8f, 8f, kpiBg)
                canvas.drawRoundRect(rect, 8f, 8f, lineP)
                canvas.drawText(label, bx + 10f, y + 15f, metaP)
                val valP = TextPaint(boldP).apply { color = col; textSize = 12f }
                canvas.drawText(value, bx + 10f, y + 33f, valP)
            }
            y += 60f

            if (grouped.isEmpty()) {
                val emptyBg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accentSoft }
                val rect = RectF(MARGIN_X, y, PAGE_W - MARGIN_X, y + 66f)
                canvas.drawRoundRect(rect, 10f, 10f, emptyBg)
                canvas.drawRoundRect(rect, 10f, 10f, checkboxP)
                canvas.drawText(
                    "Harika! Kayıtlı toplantılarda bekleyen açık görev bulunmuyor.",
                    MARGIN_X + 16f,
                    y + 38f,
                    sectionP
                )
            } else {
                val checkColW = 28f
                val ownerW = 112f
                val dueW = 92f
                val taskW = (CONTENT_W - checkColW - ownerW - dueW).toInt()

                grouped.forEach { (rec, openItems) ->
                    ensureSpace(70f)

                    // Group Header Pill
                    val hdrBg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accentSoft }
                    val hdrTitle = rec.title.ifBlank { "Toplantı Kaydı" }
                    val hdrLayout = makeLayout(hdrTitle, sectionP, CONTENT_W - 110)
                    val hdrH = (hdrLayout.height + 24f).coerceAtLeast(36f)
                    canvas.drawRoundRect(
                        RectF(MARGIN_X, y, PAGE_W - MARGIN_X, y + hdrH),
                        8f,
                        8f,
                        hdrBg
                    )
                    canvas.drawRect(
                        MARGIN_X,
                        y,
                        MARGIN_X + 4f,
                        y + hdrH,
                        Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accent }
                    )
                    canvas.save()
                    canvas.translate(MARGIN_X + 12f, y + 6f)
                    hdrLayout.draw(canvas)
                    canvas.restore()
                    canvas.drawText(
                        "${shortDateFmt.format(Date(rec.createdAt))}  •  ${openItems.size} açık görev",
                        MARGIN_X + 12f,
                        y + hdrH - 7f,
                        metaP
                    )
                    y += hdrH + 4f

                    // Column headers
                    val thBg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#E2E8F0") }
                    canvas.drawRect(MARGIN_X, y, PAGE_W - MARGIN_X, y + 18f, thBg)
                    val thP = TextPaint(boldP).apply { textSize = 7.8f; color = textMuted }
                    canvas.drawText("✓", MARGIN_X + 10f, y + 12.5f, thP)
                    canvas.drawText("Görev Açıklaması", MARGIN_X + checkColW + 4f, y + 12.5f, thP)
                    canvas.drawText("Sorumlu", MARGIN_X + checkColW + taskW + 6f, y + 12.5f, thP)
                    canvas.drawText("Hedef Tarih", MARGIN_X + checkColW + taskW + ownerW + 6f, y + 12.5f, thP)
                    y += 18f

                    val rowZebra = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = zebraCol }
                    openItems.forEachIndexed { idx, item ->
                        val tLayout = makeLayout(item.task, bodyP, taskW - 10)
                        val oLayout = makeLayout(item.owner.ifBlank { "—" }, metaP, (ownerW - 10).toInt())
                        val dLayout = makeLayout(item.dueDate.ifBlank { "—" }, metaP, (dueW - 10).toInt())
                        val rowH = maxOf(tLayout.height, oLayout.height, dLayout.height, 14) + 14f
                        ensureSpace(rowH + 6f)

                        if (idx % 2 == 1) {
                            canvas.drawRect(MARGIN_X, y, PAGE_W - MARGIN_X, y + rowH, rowZebra)
                        }

                        // Printable checkbox
                        val cbSize = 10f
                        val cbTop = y + (rowH - cbSize) / 2f
                        canvas.drawRoundRect(
                            RectF(MARGIN_X + 8f, cbTop, MARGIN_X + 8f + cbSize, cbTop + cbSize),
                            2f,
                            2f,
                            checkboxP
                        )

                        canvas.save()
                        canvas.translate(MARGIN_X + checkColW + 4f, y + 7f)
                        tLayout.draw(canvas)
                        canvas.restore()

                        canvas.save()
                        canvas.translate(MARGIN_X + checkColW + taskW + 6f, y + 7f)
                        oLayout.draw(canvas)
                        canvas.restore()

                        canvas.save()
                        canvas.translate(MARGIN_X + checkColW + taskW + ownerW + 6f, y + 7f)
                        dLayout.draw(canvas)
                        canvas.restore()

                        y += rowH
                        canvas.drawLine(MARGIN_X, y, PAGE_W - MARGIN_X, y, lineP)
                    }
                    y += 16f
                }
            }

            finishCurrentPage()
            doc.writeTo(outputStream)
            true
        } catch (e: Exception) {
            Log.e(TAG, "writePdf failed", e)
            CrashGuard.recordException(context, "Açık Toplantı Görevleri PDF Yazma", e)
            false
        } finally {
            runCatching { doc.close() }
        }
    }
}
