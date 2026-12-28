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
 * Exports a printable Turkish-safe A4 exam sheet & separate Answer Key PDF from a quiz.
 */
object QuizPdfExporter {
    private const val TAG = "QuizPdfExporter"
    private const val PAGE_W = 595
    private const val PAGE_H = 842
    private const val MARGIN_X = 34f
    private const val TOP_MARGIN = 40f
    private const val BOTTOM_MARGIN = 46f
    private const val CONTENT_W = (PAGE_W - MARGIN_X * 2f).toInt()

    fun exportToFile(
        context: Context,
        title: String,
        questions: List<StudyQuizQuestion>,
        selectedAnswers: Map<Int, Int> = emptyMap(),
        studyPlanText: String = ""
    ): File? {
        if (questions.isEmpty()) return null
        val outDir = DocumentImageProcessor.getExportDir(context)
        val safeName = title.ifBlank { "Sinav_Quiz" }
            .replace(Regex("[^\\p{L}\\p{N}_-]+"), "_")
            .trim('_')
            .take(36)
            .ifBlank { "Sinav_Quiz" }
        val file = File(outDir, "${safeName}_CevapAnahtarli_${System.currentTimeMillis()}.pdf")
        val doc = PdfDocument()
        return try {
            val trLocale = Locale.forLanguageTag("tr-TR")
            val dateStr = SimpleDateFormat("d MMMM yyyy, HH:mm", trLocale).format(Date())
            val accent = Color.parseColor("#4F46E5")
            val teal = Color.parseColor("#0F766E")
            val danger = Color.parseColor("#B91C1C")
            val textDark = Color.parseColor("#0F172A")
            val textMuted = Color.parseColor("#475569")
            val borderCol = Color.parseColor("#CBD5E1")
            val zebraCol = Color.parseColor("#F8FAFC")

            val bannerTitleP = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = 16f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val bannerSubP = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#E0E7FF")
                textSize = 8.8f
            }
            val sectionP = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = accent
                textSize = 11.2f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val boldP = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = textDark
                textSize = 9.4f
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

            fun makeLayout(text: String, paint: TextPaint, width: Int): StaticLayout =
                StaticLayout.Builder.obtain(text, 0, text.length, paint, width.coerceAtLeast(40))
                    .setLineSpacing(2f, 1.12f)
                    .build()

            fun finishPage() {
                canvas.drawText(
                    "docscanner Sınav & Cevap Anahtarı • Sayfa $pageNum",
                    PAGE_W / 2f,
                    PAGE_H - 18f,
                    footerP
                )
                doc.finishPage(page)
            }

            fun newPage(header: String) {
                finishPage()
                pageNum++
                page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_W, PAGE_H, pageNum).create())
                canvas = page.canvas
                canvas.drawColor(Color.WHITE)
                y = TOP_MARGIN
                canvas.drawText(header, MARGIN_X, y - 10f, metaP)
                y += 4f
                canvas.drawLine(MARGIN_X, y, PAGE_W - MARGIN_X, y, lineP)
                y += 14f
            }

            fun ensureSpace(needed: Float, header: String) {
                if (y + needed > PAGE_H - BOTTOM_MARGIN) newPage(header)
            }

            canvas.drawColor(Color.WHITE)

            // Header Banner
            val bannerH = 74f
            canvas.drawRoundRect(
                RectF(MARGIN_X, y, PAGE_W - MARGIN_X, y + bannerH),
                12f,
                12f,
                Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accent }
            )
            val titleLayout = makeLayout(title.ifBlank { "Çoktan Seçmeli Sınav" }, bannerTitleP, CONTENT_W - 28)
            canvas.save()
            canvas.translate(MARGIN_X + 16f, y + 14f)
            titleLayout.draw(canvas)
            canvas.restore()

            val answered = selectedAnswers.size
            val correct = selectedAnswers.entries.count { (idx, ans) ->
                questions.getOrNull(idx)?.correctIndex == ans
            }
            val subText = if (answered > 0) {
                "$dateStr  •  ${questions.size} Soru  •  Sonuç: $correct/${questions.size} Doğru"
            } else {
                "$dateStr  •  ${questions.size} Soru  •  Sınav Kağıdı & Cevap Anahtarı"
            }
            canvas.drawText(subText, MARGIN_X + 16f, y + bannerH - 14f, bannerSubP)
            y += bannerH + 14f

            // Name/Date fill line for printable test
            val boxRect = RectF(MARGIN_X, y, PAGE_W - MARGIN_X, y + 28f)
            canvas.drawRoundRect(boxRect, 6f, 6f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = zebraCol })
            canvas.drawRoundRect(boxRect, 6f, 6f, lineP)
            canvas.drawText("Ad Soyad: _____________________________   Tarih: ____ / ____ / ______   Puan: _____", MARGIN_X + 10f, y + 17.5f, metaP)
            y += 40f

            // Questions section
            canvas.drawText("SORULAR", MARGIN_X, y, sectionP)
            y += 10f

            questions.forEachIndexed { idx, q ->
                val qLayout = makeLayout("${idx + 1}. ${q.question}", boldP, CONTENT_W - 12)
                val optLayouts = q.options.mapIndexed { optIdx, opt ->
                    makeLayout("${'A' + optIdx}) $opt", bodyP, CONTENT_W - 28)
                }
                val blockH = qLayout.height + optLayouts.sumOf { it.height + 4 } + 16f
                ensureSpace(blockH, "Sınav Soruları — ${title.take(40)}")

                canvas.save()
                canvas.translate(MARGIN_X + 2f, y)
                qLayout.draw(canvas)
                canvas.restore()
                y += qLayout.height + 6f

                optLayouts.forEachIndexed { optIdx, ol ->
                    val isUserChoice = selectedAnswers[idx] == optIdx
                    if (isUserChoice) {
                        val isRight = optIdx == q.correctIndex
                        val pillCol = if (isRight) Color.parseColor("#D1FAE5") else Color.parseColor("#FEE2E2")
                        canvas.drawRoundRect(
                            RectF(MARGIN_X + 10f, y - 2f, PAGE_W - MARGIN_X - 8f, y + ol.height + 2f),
                            4f, 4f,
                            Paint(Paint.ANTI_ALIAS_FLAG).apply { color = pillCol }
                        )
                    }
                    canvas.save()
                    canvas.translate(MARGIN_X + 16f, y)
                    ol.draw(canvas)
                    canvas.restore()
                    y += ol.height + 4f
                }
                y += 8f
                canvas.drawLine(MARGIN_X, y, PAGE_W - MARGIN_X, y, lineP)
                y += 10f
            }

            // Answer Key on fresh page
            newPage("Cevap Anahtarı & Açıklamalar")
            canvas.drawText("CEVAP ANAHTARI", MARGIN_X, y, TextPaint(sectionP).apply { color = teal })
            y += 12f

            val keyCols = 5
            val cellW = CONTENT_W / keyCols.toFloat()
            val rowCount = (questions.size + keyCols - 1) / keyCols
            for (r in 0 until rowCount) {
                ensureSpace(26f, "Cevap Anahtarı")
                for (c in 0 until keyCols) {
                    val idx = r * keyCols + c
                    if (idx < questions.size) {
                        val q = questions[idx]
                        val correctLetter = ('A' + q.correctIndex).toString()
                        val userAns = selectedAnswers[idx]
                        val cx = MARGIN_X + c * cellW
                        val rect = RectF(cx + 2f, y, cx + cellW - 2f, y + 22f)
                        val bg = when {
                            userAns == null -> zebraCol
                            userAns == q.correctIndex -> Color.parseColor("#D1FAE5")
                            else -> Color.parseColor("#FEE2E2")
                        }
                        canvas.drawRoundRect(rect, 5f, 5f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = bg })
                        canvas.drawRoundRect(rect, 5f, 5f, lineP)
                        val labelCol = when {
                            userAns == null -> textDark
                            userAns == q.correctIndex -> teal
                            else -> danger
                        }
                        canvas.drawText(
                            "${idx + 1}: $correctLetter" + (if (userAns != null && userAns != q.correctIndex) " (${'A' + userAns})" else ""),
                            cx + 8f,
                            y + 14.5f,
                            TextPaint(boldP).apply { color = labelCol; textSize = 8.6f }
                        )
                    }
                }
                y += 26f
            }
            y += 12f

            // Explanations
            val withExp = questions.mapIndexedNotNull { idx, q ->
                if (q.explanation.isNotBlank()) idx to q else null
            }
            if (withExp.isNotEmpty()) {
                ensureSpace(36f, "Açıklamalar")
                canvas.drawText("Çözüm Açıklamaları", MARGIN_X, y, sectionP)
                y += 10f
                withExp.forEach { (idx, q) ->
                    val expLayout = makeLayout(
                        "${idx + 1}. [${'A' + q.correctIndex}] ${q.explanation}",
                        bodyP,
                        CONTENT_W - 14
                    )
                    ensureSpace(expLayout.height + 10f, "Çözüm Açıklamaları")
                    canvas.save()
                    canvas.translate(MARGIN_X + 6f, y)
                    expLayout.draw(canvas)
                    canvas.restore()
                    y += expLayout.height + 8f
                }
            }

            if (studyPlanText.isNotBlank()) {
                y += 10f
                ensureSpace(60f, "Kişisel Çalışma Planı")
                canvas.drawText("Kişisel Çalışma Planı", MARGIN_X, y, TextPaint(sectionP).apply { color = accent })
                y += 10f
                val spLayout = makeLayout(studyPlanText, bodyP, CONTENT_W - 16)
                ensureSpace(spLayout.height.coerceAtMost(600) + 18f, "Kişisel Çalışma Planı")
                canvas.save()
                canvas.translate(MARGIN_X + 8f, y)
                spLayout.draw(canvas)
                canvas.restore()
            }

            finishPage()
            FileOutputStream(file).use { doc.writeTo(it) }
            if (file.exists() && file.length() > 0L) file else null
        } catch (e: Exception) {
            Log.e(TAG, "Quiz PDF export failed", e)
            CrashGuard.recordException(context, "Quiz PDF Oluşturma", e)
            runCatching { file.delete() }
            null
        } finally {
            runCatching { doc.close() }
        }
    }
}
