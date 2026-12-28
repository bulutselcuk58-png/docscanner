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
import com.example.data.DocumentWithPages
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Generates a single Turkish-safe A4 weekly control center executive summary PDF.
 */
object WeeklyControlSummaryPdfExporter {
    private const val TAG = "WeeklyControlPdf"
    private const val PAGE_W = 595
    private const val PAGE_H = 842
    private const val MARGIN_X = 34f
    private const val TOP_MARGIN = 40f
    private const val BOTTOM_MARGIN = 46f
    private const val CONTENT_W = (PAGE_W - MARGIN_X * 2f).toInt()

    fun exportToFile(
        context: Context,
        reminderDocs: List<DocumentWithPages>,
        meetingRecords: List<SavedMeetingRecord>,
        openDocTaskCount: Int,
        completedTotalTasks: Int,
        priorityNote: String = ""
    ): File? {
        val outDir = DocumentImageProcessor.getExportDir(context)
        val file = File(outDir, "Haftalik_Kontrol_Ozeti_${System.currentTimeMillis()}.pdf")
        val doc = PdfDocument()
        return try {
            val trLocale = Locale.forLanguageTag("tr-TR")
            val nowStr = SimpleDateFormat("d MMMM yyyy, HH:mm", trLocale).format(Date())
            val shortFmt = SimpleDateFormat("d MMM yyyy", trLocale)
            val nowMs = System.currentTimeMillis()
            val overdueCount = reminderDocs.count { (it.document.reminderAt ?: Long.MAX_VALUE) < nowMs }
            val openMeetingTasks = meetingRecords.flatMap { rec ->
                rec.result.actionItems.mapIndexedNotNull { idx, item ->
                    if (idx in rec.completedActionIndices) null else rec.title to item
                }
            }

            val primary = Color.parseColor("#1D4ED8")
            val teal = Color.parseColor("#0F766E")
            val amber = Color.parseColor("#B45309")
            val textDark = Color.parseColor("#0F172A")
            val textMuted = Color.parseColor("#475569")
            val borderCol = Color.parseColor("#CBD5E1")
            val zebraCol = Color.parseColor("#F8FAFC")

            val bannerTitleP = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE; textSize = 16.5f; typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD) }
            val bannerSubP = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#DBEAFE"); textSize = 8.8f }
            val sectionP = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = primary; textSize = 11f; typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD) }
            val boldP = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = textDark; textSize = 9f; typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD) }
            val bodyP = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = textDark; textSize = 8.8f }
            val metaP = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = textMuted; textSize = 8f }
            val lineP = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = borderCol; strokeWidth = 0.6f; style = Paint.Style.STROKE }

            var pageNum = 1
            var page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_W, PAGE_H, pageNum).create())
            var canvas: Canvas = page.canvas
            var y = TOP_MARGIN

            fun finishPage() {
                canvas.drawText("docscanner Haftalık Kontrol Özeti • Sayfa $pageNum", PAGE_W / 2f, PAGE_H - 18f, TextPaint(metaP).apply { textAlign = Paint.Align.CENTER })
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
                }
            }

            fun makeLayout(text: String, paint: TextPaint, width: Int): StaticLayout =
                StaticLayout.Builder.obtain(text, 0, text.length, paint, width.coerceAtLeast(40))
                    .setLineSpacing(2f, 1.12f)
                    .build()

            canvas.drawColor(Color.WHITE)
            canvas.drawRoundRect(RectF(MARGIN_X, y, PAGE_W - MARGIN_X, y + 72f), 12f, 12f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = primary })
            canvas.drawText("Haftalık Kontrol Merkezi Özeti", MARGIN_X + 16f, y + 30f, bannerTitleP)
            canvas.drawText("Tarih: $nowStr", MARGIN_X + 16f, y + 50f, bannerSubP)
            y += 86f

            val gap = 8f
            val boxW = (CONTENT_W - gap * 3f) / 4f
            listOf(
                Triple("Tamamlanan", "$completedTotalTasks", teal),
                Triple("Açık Toplantı", "${openMeetingTasks.size}", amber),
                Triple("Belge Görevi", "$openDocTaskCount", primary),
                Triple("Geciken Tarih", "$overdueCount", Color.parseColor("#B91C1C"))
            ).forEachIndexed { idx, (l, v, col) ->
                val bx = MARGIN_X + idx * (boxW + gap)
                canvas.drawRoundRect(RectF(bx, y, bx + boxW, y + 44f), 8f, 8f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = zebraCol })
                canvas.drawRoundRect(RectF(bx, y, bx + boxW, y + 44f), 8f, 8f, lineP)
                canvas.drawText(l, bx + 8f, y + 15f, metaP)
                canvas.drawText(v, bx + 8f, y + 33f, TextPaint(boldP).apply { color = col; textSize = 12f })
            }
            y += 60f

            if (priorityNote.isNotBlank()) {
                val pLayout = makeLayout(priorityNote, bodyP, CONTENT_W - 20)
                val pH = pLayout.height + 24f
                ensureSpace(pH + 10f)
                canvas.drawRoundRect(RectF(MARGIN_X, y, PAGE_W - MARGIN_X, y + pH), 8f, 8f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#EFF6FF") })
                canvas.drawText("Öncelik Sıralaması (YZ)", MARGIN_X + 10f, y + 14f, sectionP)
                canvas.save(); canvas.translate(MARGIN_X + 10f, y + 20f); pLayout.draw(canvas); canvas.restore()
                y += pH + 14f
            }

            if (reminderDocs.isNotEmpty()) {
                ensureSpace(36f)
                canvas.drawText("Kritik Tarihler (${reminderDocs.size})", MARGIN_X, y, sectionP)
                y += 10f
                reminderDocs.take(20).forEach { d ->
                    val at = d.document.reminderAt ?: nowMs
                    val status = if (at < nowMs) "GECİKTİ" else shortFmt.format(Date(at))
                    val line = makeLayout("• ${d.document.title.ifBlank { "Belge" }} — $status ${if (d.document.reminderNote.isNotBlank()) "(${d.document.reminderNote})" else ""}", bodyP, CONTENT_W - 10)
                    ensureSpace(line.height + 8f)
                    canvas.save(); canvas.translate(MARGIN_X + 6f, y); line.draw(canvas); canvas.restore()
                    y += line.height + 6f
                }
                y += 10f
            }

            if (openMeetingTasks.isNotEmpty()) {
                ensureSpace(36f)
                canvas.drawText("Açık Toplantı Görevleri (${openMeetingTasks.size})", MARGIN_X, y, sectionP)
                y += 10f
                openMeetingTasks.take(30).forEach { (mTitle, item) ->
                    val text = "☐ ${item.task}  [${mTitle.take(20)}${if (item.owner.isNotBlank()) " • ${item.owner}" else ""}]"
                    val line = makeLayout(text, bodyP, CONTENT_W - 10)
                    ensureSpace(line.height + 8f)
                    canvas.save(); canvas.translate(MARGIN_X + 6f, y); line.draw(canvas); canvas.restore()
                    y += line.height + 6f
                }
            }

            finishPage()
            FileOutputStream(file).use { doc.writeTo(it) }
            if (file.exists() && file.length() > 0L) file else null
        } catch (e: Exception) {
            Log.e(TAG, "Weekly control summary PDF failed", e)
            CrashGuard.recordException(context, "Haftalık Kontrol Özeti PDF", e)
            runCatching { file.delete() }
            null
        } finally {
            runCatching { doc.close() }
        }
    }
}
