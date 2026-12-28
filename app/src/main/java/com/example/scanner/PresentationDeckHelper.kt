package com.example.scanner

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import com.example.core.CrashGuard
import java.io.File
import java.io.FileOutputStream

object PresentationDeckHelper {

    private const val SLIDE_WIDTH_PT = 842
    private const val SLIDE_HEIGHT_PT = 474 // 16:9 widescreen landscape

    fun buildSpeakerNotesText(result: AiPresentationResult): String {
        return buildString {
            appendLine("# ${result.title}")
            if (result.subtitle.isNotBlank()) appendLine(result.subtitle)
            val meta = listOfNotNull(
                result.targetAudience.takeIf { it.isNotBlank() }?.let { "Hedef Kitle: $it" },
                "Tahmini Süre: ~${result.estimatedMinutes} dk",
                "${result.slides.size} Slayt"
            ).joinToString(" • ")
            if (meta.isNotBlank()) appendLine(meta)
            appendLine()
            result.slides.forEach { slide ->
                appendLine("## Slayt ${slide.slideNumber}: ${slide.heading}")
                slide.bulletPoints.forEach { bullet ->
                    appendLine("• $bullet")
                }
                if (slide.visualSuggestion.isNotBlank()) {
                    appendLine("Görsel Önerisi: ${slide.visualSuggestion}")
                }
                if (slide.speakerNotes.isNotBlank()) {
                    appendLine("Konuşma Notu: ${slide.speakerNotes}")
                }
                appendLine()
            }
        }.trim()
    }

    fun exportSlidesPdf(
        context: Context,
        result: AiPresentationResult,
        includeNotesFooter: Boolean = true
    ): File {
        val pdf = PdfDocument()
        var outFile: File? = null
        try {
            val accentColor = Color.parseColor("#0F766E")
            val darkInk = Color.parseColor("#0F172A")
            val mutedInk = Color.parseColor("#475569")
            val cardBg = Color.parseColor("#F8FAFC")
            val borderStroke = Color.parseColor("#E2E8F0")

            // Page 1: Cover Slide
            val coverInfo = PdfDocument.PageInfo.Builder(SLIDE_WIDTH_PT, SLIDE_HEIGHT_PT, 1).create()
            val coverPage = pdf.startPage(coverInfo)
            drawCoverSlide(coverPage.canvas, result, accentColor, darkInk, mutedInk)
            pdf.finishPage(coverPage)

            // Content Slides
            result.slides.forEachIndexed { idx, slide ->
                val pageNumber = idx + 2
                val pageInfo = PdfDocument.PageInfo.Builder(SLIDE_WIDTH_PT, SLIDE_HEIGHT_PT, pageNumber).create()
                val page = pdf.startPage(pageInfo)
                drawContentSlide(
                    canvas = page.canvas,
                    slide = slide,
                    totalSlides = result.slides.size,
                    deckTitle = result.title,
                    includeNotesFooter = includeNotesFooter,
                    accentColor = accentColor,
                    darkInk = darkInk,
                    mutedInk = mutedInk,
                    cardBg = cardBg,
                    borderStroke = borderStroke
                )
                pdf.finishPage(page)
            }

            val safeBase = result.title
                .replace(Regex("[^a-zA-Z0-9çğıöşüÇĞİÖŞÜ _-]"), "")
                .trim()
                .replace(Regex("\\s+"), "_")
                .take(32)
                .ifBlank { "Sunum" }
            val file = File(
                DocumentImageProcessor.getExportDir(context),
                "${safeBase}_Sunum_${System.currentTimeMillis()}.pdf"
            )
            outFile = file
            FileOutputStream(file).use { fos ->
                pdf.writeTo(fos)
            }
            return file
        } catch (e: Throwable) {
            runCatching { outFile?.delete() }
            CrashGuard.recordException(context, "Sunum Slaytları PDF Dışa Aktarma", e)
            throw e
        } finally {
            runCatching { pdf.close() }
        }
    }

    private fun drawCoverSlide(
        canvas: Canvas,
        result: AiPresentationResult,
        accentColor: Int,
        darkInk: Int,
        mutedInk: Int
    ) {
        canvas.drawColor(Color.WHITE)
        val bandPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accentColor }
        canvas.drawRect(0f, 0f, 32f, SLIDE_HEIGHT_PT.toFloat(), bandPaint)

        val pillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(28, Color.red(accentColor), Color.green(accentColor), Color.blue(accentColor))
        }
        val pillTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accentColor
            textSize = 14f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val tagText = "${result.slides.size} SLAYT • ~${result.estimatedMinutes} DK"
        val tagW = pillTextPaint.measureText(tagText) + 28f
        canvas.drawRoundRect(RectF(72f, 86f, 72f + tagW, 114f), 14f, 14f, pillPaint)
        canvas.drawText(tagText, 86f, 105f, pillTextPaint)

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = darkInk
            textSize = 34f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        var y = 174f
        wrapLines(result.title.ifBlank { "Sunum Özeti" }, titlePaint, SLIDE_WIDTH_PT - 140f, 3).forEach { line ->
            canvas.drawText(line, 72f, y, titlePaint)
            y += 44f
        }

        if (result.subtitle.isNotBlank()) {
            y += 8f
            val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = mutedInk
                textSize = 18f
            }
            wrapLines(result.subtitle, subPaint, SLIDE_WIDTH_PT - 140f, 2).forEach { line ->
                canvas.drawText(line, 72f, y, subPaint)
                y += 26f
            }
        }

        if (result.targetAudience.isNotBlank()) {
            val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = mutedInk
                textSize = 14f
            }
            canvas.drawText("Hedef Kitle: ${result.targetAudience}", 72f, SLIDE_HEIGHT_PT - 48f, footerPaint)
        }
    }

    private fun drawContentSlide(
        canvas: Canvas,
        slide: PresentationSlide,
        totalSlides: Int,
        deckTitle: String,
        includeNotesFooter: Boolean,
        accentColor: Int,
        darkInk: Int,
        mutedInk: Int,
        cardBg: Int,
        borderStroke: Int
    ) {
        canvas.drawColor(Color.WHITE)

        // Top accent line
        val topBarPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accentColor }
        canvas.drawRect(0f, 0f, SLIDE_WIDTH_PT.toFloat(), 6f, topBarPaint)

        // Header badge & deck title
        val badgePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accentColor
            textSize = 13f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText("SLAYT ${slide.slideNumber} / $totalSlides", 48f, 40f, badgePaint)

        val deckPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = mutedInk
            textSize = 12f
            textAlign = Paint.Align.RIGHT
        }
        canvas.drawText(ellipsize(deckTitle, deckPaint, 340f), SLIDE_WIDTH_PT - 48f, 40f, deckPaint)

        // Heading
        val headingPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = darkInk
            textSize = 25f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        var y = 78f
        wrapLines(slide.heading, headingPaint, SLIDE_WIDTH_PT - 96f, 2).forEach { line ->
            canvas.drawText(line, 48f, y, headingPaint)
            y += 30f
        }

        // Divider
        val divPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = borderStroke
            strokeWidth = 1.5f
        }
        canvas.drawLine(48f, y - 8f, SLIDE_WIDTH_PT - 48f, y - 8f, divPaint)
        y += 18f

        val footerReserve = if (includeNotesFooter && slide.speakerNotes.isNotBlank()) 104f else 56f
        val maxContentY = SLIDE_HEIGHT_PT - footerReserve

        // Bullet points
        val bulletDotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accentColor }
        val bulletTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = darkInk
            textSize = 15.5f
        }

        slide.bulletPoints.forEach { bullet ->
            if (y > maxContentY - 18f) return@forEach
            canvas.drawCircle(56f, y - 5f, 4f, bulletDotPaint)
            val lines = wrapLines(bullet, bulletTextPaint, SLIDE_WIDTH_PT - 130f, 3)
            lines.forEach { line ->
                if (y <= maxContentY) {
                    canvas.drawText(line, 72f, y, bulletTextPaint)
                    y += 22f
                }
            }
            y += 6f
        }

        // Visual suggestion pill if space remains
        if (slide.visualSuggestion.isNotBlank() && y + 32f <= maxContentY) {
            val boxTop = (maxContentY - 34f).coerceAtLeast(y + 4f)
            val boxPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = cardBg }
            val boxStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = borderStroke
                style = Paint.Style.STROKE
                strokeWidth = 1f
            }
            val rect = RectF(48f, boxTop, SLIDE_WIDTH_PT - 48f, boxTop + 28f)
            canvas.drawRoundRect(rect, 8f, 8f, boxPaint)
            canvas.drawRoundRect(rect, 8f, 8f, boxStroke)

            val cuePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = accentColor
                textSize = 12f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            canvas.drawText(
                ellipsize("Görsel Önerisi: ${slide.visualSuggestion}", cuePaint, SLIDE_WIDTH_PT - 120f),
                60f,
                boxTop + 18f,
                cuePaint
            )
        }

        // Speaker notes footer
        if (includeNotesFooter && slide.speakerNotes.isNotBlank()) {
            val noteTop = SLIDE_HEIGHT_PT - 92f
            val noteBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = cardBg }
            canvas.drawRect(0f, noteTop, SLIDE_WIDTH_PT.toFloat(), SLIDE_HEIGHT_PT.toFloat(), noteBgPaint)
            canvas.drawLine(0f, noteTop, SLIDE_WIDTH_PT.toFloat(), noteTop, divPaint)

            val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = accentColor
                textSize = 11f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            canvas.drawText("KONUŞMA NOTU", 48f, noteTop + 18f, labelPaint)

            val notePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = mutedInk
                textSize = 12f
            }
            var ny = noteTop + 36f
            wrapLines(slide.speakerNotes, notePaint, SLIDE_WIDTH_PT - 96f, 3).forEach { line ->
                canvas.drawText(line, 48f, ny, notePaint)
                ny += 16f
            }
        }
    }

    private fun ellipsize(text: String, paint: Paint, maxWidth: Float): String {
        if (paint.measureText(text) <= maxWidth) return text
        var trimmed = text
        while (trimmed.isNotEmpty() && paint.measureText("$trimmed…") > maxWidth) {
            trimmed = trimmed.dropLast(1)
        }
        return "$trimmed…"
    }

    private fun wrapLines(text: String, paint: Paint, maxWidth: Float, maxLines: Int): List<String> {
        val words = text.split(Regex("\\s+")).filter { it.isNotBlank() }
        if (words.isEmpty()) return emptyList()
        val lines = mutableListOf<String>()
        var current = StringBuilder()
        for (w in words) {
            val candidate = if (current.isEmpty()) w else "$current $w"
            if (paint.measureText(candidate) <= maxWidth) {
                current = StringBuilder(candidate)
            } else {
                if (current.isNotEmpty()) lines.add(current.toString())
                if (lines.size == maxLines) {
                    lines[lines.lastIndex] = ellipsize(lines.last(), paint, maxWidth)
                    return lines
                }
                current = StringBuilder(w)
            }
        }
        if (current.isNotEmpty() && lines.size < maxLines) {
            lines.add(current.toString())
        }
        return lines
    }
}
