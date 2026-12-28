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
 * Generates a Turkish-safe multi-page A4 professional meeting minutes PDF report
 * with header banner, attendee summary, executive summary, decisions, action items table,
 * and color-coded speaker transcript segments.
 */
object MeetingMinutesPdfExporter {

    private const val TAG = "MeetingMinutesPdf"
    private const val PAGE_W = 595
    private const val PAGE_H = 842
    private const val MARGIN_X = 34f
    private const val TOP_MARGIN = 40f
    private const val BOTTOM_MARGIN = 46f
    private const val CONTENT_W = (PAGE_W - MARGIN_X * 2f).toInt()

    private val SPEAKER_COLORS = listOf(
        Color.parseColor("#6D28D9"),
        Color.parseColor("#0F766E"),
        Color.parseColor("#0369A1"),
        Color.parseColor("#B45309"),
        Color.parseColor("#BE123C"),
        Color.parseColor("#475569")
    )

    fun exportToFile(
        context: Context,
        result: AiMeetingMinutesResult,
        sourceLabel: String = ""
    ): File? {
        val outDir = DocumentImageProcessor.getExportDir(context)
        val safeName = result.title.ifBlank { "Toplanti_Tutanagi" }
            .replace(Regex("[^\\p{L}\\p{N}_-]+"), "_")
            .trim('_')
            .take(36)
            .ifBlank { "Toplanti_Tutanagi" }
        val file = File(outDir, "${safeName}_${System.currentTimeMillis()}.pdf")
        return try {
            val ok = FileOutputStream(file).use { out -> writePdf(out, result, sourceLabel, context) }
            if (ok && file.exists() && file.length() > 0L) file else null
        } catch (e: Exception) {
            Log.e(TAG, "exportToFile failed", e)
            CrashGuard.recordException(context, "Toplantı Tutanağı PDF Oluşturma", e)
            runCatching { file.delete() }
            null
        }
    }

    fun exportToUri(
        context: Context,
        targetUri: Uri,
        result: AiMeetingMinutesResult,
        sourceLabel: String = ""
    ): Boolean {
        return try {
            context.contentResolver.openOutputStream(targetUri)?.use { out ->
                writePdf(out, result, sourceLabel, context)
            } ?: false
        } catch (e: Exception) {
            Log.e(TAG, "exportToUri failed", e)
            CrashGuard.recordException(context, "Toplantı Tutanağı PDF Kaydetme", e)
            false
        }
    }

    private fun writePdf(
        outputStream: OutputStream,
        result: AiMeetingMinutesResult,
        sourceLabel: String,
        context: Context? = null
    ): Boolean {
        val doc = PdfDocument()
        return try {
            val trLocale = Locale.forLanguageTag("tr-TR")
            val dateStr = SimpleDateFormat("d MMMM yyyy, HH:mm", trLocale).format(Date())
            val accent = Color.parseColor("#6D28D9")
            val accentTint = Color.parseColor("#F5F3FF")
            val teal = Color.parseColor("#0F766E")
            val amber = Color.parseColor("#B45309")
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
                color = Color.parseColor("#EDE9FE")
                textSize = 8.8f
            }
            val sectionP = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = accent
                textSize = 11f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val boldP = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = textDark
                textSize = 9.2f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val bodyP = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = textDark
                textSize = 9f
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

            fun finishCurrentPage() {
                canvas.drawText(
                    "docscanner Toplantı Tutanağı • Sayfa $pageNum",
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
                    canvas.drawText(
                        result.title.ifBlank { "Toplantı Tutanağı" }.take(64),
                        MARGIN_X,
                        y - 10f,
                        metaP
                    )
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
            val bannerH = 82f
            val bannerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accent }
            canvas.drawRoundRect(
                RectF(MARGIN_X, y, PAGE_W - MARGIN_X, y + bannerH),
                12f,
                12f,
                bannerPaint
            )
            val titleLayout = makeLayout(
                result.title.ifBlank { "Toplantı Tutanağı & Karar Raporu" },
                bannerTitleP,
                CONTENT_W - 28
            )
            canvas.save()
            canvas.translate(MARGIN_X + 16f, y + 14f)
            titleLayout.draw(canvas)
            canvas.restore()

            val subParts = buildList {
                add(dateStr)
                if (result.durationHint.isNotBlank()) add("Süre: ${result.durationHint}")
                if (sourceLabel.isNotBlank()) add("Kaynak: ${sourceLabel.take(28)}")
            }.joinToString("  •  ")
            canvas.drawText(subParts, MARGIN_X + 16f, y + bannerH - 15f, bannerSubP)
            y += bannerH + 16f

            // Metadata Strip (3 compact KPI cards)
            val gap = 8f
            val boxW = (CONTENT_W - gap * 2f) / 3f
            val kpis = listOf(
                Triple("Katılımcı", "${result.attendees.size} kişi", accent),
                Triple("Alınan Karar", "${result.decisions.size} madde", teal),
                Triple("Aksiyon Görevi", "${result.actionItems.size} görev", amber)
            )
            val kpiBg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = zebraCol }
            kpis.forEachIndexed { idx, (label, value, col) ->
                val bx = MARGIN_X + idx * (boxW + gap)
                val rect = RectF(bx, y, bx + boxW, y + 42f)
                canvas.drawRoundRect(rect, 8f, 8f, kpiBg)
                canvas.drawRoundRect(rect, 8f, 8f, lineP)
                canvas.drawText(label, bx + 10f, y + 15f, metaP)
                val valP = TextPaint(boldP).apply { color = col; textSize = 11.5f }
                canvas.drawText(value, bx + 10f, y + 32f, valP)
            }
            y += 54f

            if (result.attendees.isNotEmpty() || result.nextMeetingDate.isNotBlank()) {
                val infoText = buildString {
                    if (result.attendees.isNotEmpty()) append("Katılımcılar: ${result.attendees.joinToString(", ")}")
                    if (result.attendees.isNotEmpty() && result.nextMeetingDate.isNotBlank()) append("   |   ")
                    if (result.nextMeetingDate.isNotBlank()) append("Sonraki Toplantı: ${result.nextMeetingDate}")
                }
                val infoLayout = makeLayout(infoText, metaP, CONTENT_W - 20)
                val infoH = infoLayout.height + 16f
                ensureSpace(infoH + 6f)
                val bg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accentTint }
                canvas.drawRoundRect(RectF(MARGIN_X, y, PAGE_W - MARGIN_X, y + infoH), 8f, 8f, bg)
                canvas.save()
                canvas.translate(MARGIN_X + 10f, y + 8f)
                infoLayout.draw(canvas)
                canvas.restore()
                y += infoH + 14f
            }

            // Executive Summary
            if (result.summary.isNotBlank()) {
                ensureSpace(48f)
                canvas.drawText("Yönetici Özeti", MARGIN_X, y, sectionP)
                y += 10f
                val sumLayout = makeLayout(result.summary, bodyP, CONTENT_W - 18)
                val boxH = sumLayout.height + 18f
                ensureSpace(boxH + 6f)
                val sumBg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = zebraCol }
                val barP = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accent }
                canvas.drawRoundRect(RectF(MARGIN_X, y, PAGE_W - MARGIN_X, y + boxH), 8f, 8f, sumBg)
                canvas.drawRect(MARGIN_X, y, MARGIN_X + 4f, y + boxH, barP)
                canvas.save()
                canvas.translate(MARGIN_X + 12f, y + 9f)
                sumLayout.draw(canvas)
                canvas.restore()
                y += boxH + 16f
            }

            // Decisions
            if (result.decisions.isNotEmpty()) {
                ensureSpace(36f)
                val decSectionP = TextPaint(sectionP).apply { color = teal }
                canvas.drawText("Alınan Kararlar (${result.decisions.size})", MARGIN_X, y, decSectionP)
                y += 12f
                result.decisions.forEachIndexed { idx, decision ->
                    val dLayout = makeLayout("${idx + 1}. $decision", bodyP, CONTENT_W - 16)
                    ensureSpace(dLayout.height + 10f)
                    val dotP = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = teal }
                    canvas.drawCircle(MARGIN_X + 4f, y + 5f, 2.5f, dotP)
                    canvas.save()
                    canvas.translate(MARGIN_X + 12f, y - 3f)
                    dLayout.draw(canvas)
                    canvas.restore()
                    y += dLayout.height + 6f
                }
                y += 10f
            }

            // Action Items Table
            if (result.actionItems.isNotEmpty()) {
                ensureSpace(50f)
                val actSectionP = TextPaint(sectionP).apply { color = amber }
                canvas.drawText("Aksiyon Maddeleri & Görevler (${result.actionItems.size})", MARGIN_X, y, actSectionP)
                y += 10f

                val taskW = (CONTENT_W * 0.56f).toInt()
                val ownerW = (CONTENT_W * 0.24f).toInt()
                val dueW = CONTENT_W - taskW - ownerW
                val thBg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = amber }
                val thP = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.WHITE
                    textSize = 8.4f
                    typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                }
                canvas.drawRect(MARGIN_X, y, PAGE_W - MARGIN_X, y + 20f, thBg)
                canvas.drawText("Görev", MARGIN_X + 8f, y + 13.5f, thP)
                canvas.drawText("Sorumlu", MARGIN_X + taskW + 6f, y + 13.5f, thP)
                canvas.drawText("Hedef Tarih", MARGIN_X + taskW + ownerW + 6f, y + 13.5f, thP)
                y += 20f

                val rowZebra = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = zebraCol }
                result.actionItems.forEachIndexed { idx, item ->
                    val tLayout = makeLayout(item.task, bodyP, taskW - 14)
                    val oLayout = makeLayout(item.owner.ifBlank { "—" }, metaP, ownerW - 10)
                    val dLayout = makeLayout(item.dueDate.ifBlank { "—" }, metaP, dueW - 10)
                    val rowH = maxOf(tLayout.height, oLayout.height, dLayout.height) + 12f
                    ensureSpace(rowH + 4f)
                    if (idx % 2 == 1) {
                        canvas.drawRect(MARGIN_X, y, PAGE_W - MARGIN_X, y + rowH, rowZebra)
                    }
                    canvas.save()
                    canvas.translate(MARGIN_X + 8f, y + 6f)
                    tLayout.draw(canvas)
                    canvas.restore()
                    canvas.save()
                    canvas.translate(MARGIN_X + taskW + 6f, y + 6f)
                    oLayout.draw(canvas)
                    canvas.restore()
                    canvas.save()
                    canvas.translate(MARGIN_X + taskW + ownerW + 6f, y + 6f)
                    dLayout.draw(canvas)
                    canvas.restore()
                    y += rowH
                    canvas.drawLine(MARGIN_X, y, PAGE_W - MARGIN_X, y, lineP)
                }
                y += 16f
            }

            // Speaker-Separated Transcript
            if (result.speakerTranscript.isNotEmpty()) {
                ensureSpace(46f)
                canvas.drawText("Konuşmacı Ayrımı & Öne Çıkan Beyanlar (${result.speakerTranscript.size})", MARGIN_X, y, sectionP)
                y += 12f

                val speakerColorMap = mutableMapOf<String, Int>()
                result.speakerTranscript.forEach { seg ->
                    val spColor = speakerColorMap.getOrPut(seg.speaker) {
                        SPEAKER_COLORS[speakerColorMap.size % SPEAKER_COLORS.size]
                    }
                    val headerText = buildString {
                        append(seg.speaker)
                        if (seg.timestamp.isNotBlank()) append("  •  ${seg.timestamp}")
                    }
                    val sLayout = makeLayout(seg.statement, bodyP, CONTENT_W - 22)
                    val segH = sLayout.height + 28f
                    ensureSpace(segH + 6f)
                    val spBg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = zebraCol }
                    val spBar = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = spColor }
                    canvas.drawRoundRect(RectF(MARGIN_X, y, PAGE_W - MARGIN_X, y + segH), 7f, 7f, spBg)
                    canvas.drawRect(MARGIN_X, y, MARGIN_X + 4f, y + segH, spBar)

                    val spLabelP = TextPaint(boldP).apply { color = spColor; textSize = 8.4f }
                    canvas.drawText(headerText, MARGIN_X + 12f, y + 13f, spLabelP)
                    canvas.save()
                    canvas.translate(MARGIN_X + 12f, y + 19f)
                    sLayout.draw(canvas)
                    canvas.restore()
                    y += segH + 6f
                }
            }

            finishCurrentPage()
            doc.writeTo(outputStream)
            true
        } catch (e: Exception) {
            Log.e(TAG, "writePdf failed", e)
            context?.let { CrashGuard.recordException(it, "Toplantı Tutanağı PDF Yazma", e) }
            false
        } finally {
            runCatching { doc.close() }
        }
    }
}
