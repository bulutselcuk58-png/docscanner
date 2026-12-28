package com.example.scanner

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import com.example.core.CrashGuard
import com.example.data.DocumentWithPages
import com.example.security.VaultSecurityManager
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object PortfolioPdfHelper {

    private const val A4_WIDTH = 595
    private const val A4_HEIGHT = 842

    fun exportPortfolioPdf(
        context: Context,
        documents: List<DocumentWithPages>,
        statuses: Map<Long, DocumentWorkflowStatus>,
        config: PortfolioPdfConfig
    ): File {
        val pdf = PdfDocument()
        var outFile: File? = null
        try {
            val accentColor = runCatching { Color.parseColor(config.accentHex) }.getOrDefault(Color.parseColor("#0F766E"))
            val darkInk = Color.parseColor("#0F172A")
            val mutedInk = Color.parseColor("#475569")
            val borderStroke = Color.parseColor("#E2E8F0")

            val tocEntriesPerPage = 14
            val tocPageCount = if (config.includeToc) {
                ((documents.size - 1).coerceAtLeast(0) / tocEntriesPerPage) + 1
            } else 0
            val coverCount = if (config.includeCover) 1 else 0
            val frontMatterCount = coverCount + tocPageCount
            val dividerPerDoc = if (config.includeSectionDividers) 1 else 0

            // Pre-calculate starting page number (1-based within final PDF) for each document
            var runningPage = frontMatterCount + 1
            val docStartPages = documents.map { doc ->
                val start = runningPage
                runningPage += dividerPerDoc + doc.sortedPages.size.coerceAtLeast(1)
                start
            }
            val totalContentPages = documents.sumOf { it.sortedPages.size.coerceAtLeast(1) }
            val grandTotalPages = frontMatterCount + documents.size * dividerPerDoc + totalContentPages

            var pdfPageNum = 1

            // 1. Cover Page
            if (config.includeCover) {
                val info = PdfDocument.PageInfo.Builder(A4_WIDTH, A4_HEIGHT, pdfPageNum++).create()
                val page = pdf.startPage(info)
                drawCoverPage(
                    canvas = page.canvas,
                    config = config,
                    docCount = documents.size,
                    totalContentPages = totalContentPages,
                    accentColor = accentColor,
                    darkInk = darkInk,
                    mutedInk = mutedInk
                )
                pdf.finishPage(page)
            }

            // 2. Table of Contents Pages
            if (config.includeToc) {
                val chunks = documents.mapIndexed { idx, doc -> Triple(idx, doc, docStartPages[idx]) }
                    .chunked(tocEntriesPerPage)
                chunks.forEachIndexed { tocIdx, chunk ->
                    val info = PdfDocument.PageInfo.Builder(A4_WIDTH, A4_HEIGHT, pdfPageNum++).create()
                    val page = pdf.startPage(info)
                    drawTocPage(
                        canvas = page.canvas,
                        entries = chunk,
                        statuses = statuses,
                        tocPageIndex = tocIdx + 1,
                        tocTotalPages = chunks.size,
                        portfolioTitle = config.title.ifBlank { "Belge Dosyası" },
                        accentColor = accentColor,
                        darkInk = darkInk,
                        mutedInk = mutedInk,
                        borderStroke = borderStroke
                    )
                    pdf.finishPage(page)
                }
            }

            // 3. Document Pages
            val maxDim = config.compression.maxDimPx
            val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = mutedInk
                textSize = 9.5f
            }
            val pageNumPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = mutedInk
                textSize = 9.5f
                textAlign = Paint.Align.RIGHT
            }

            documents.forEachIndexed { docIdx, doc ->
                if (config.includeSectionDividers) {
                    val info = PdfDocument.PageInfo.Builder(A4_WIDTH, A4_HEIGHT, pdfPageNum).create()
                    val divPage = pdf.startPage(info)
                    drawSectionDividerPage(
                        canvas = divPage.canvas,
                        sectionNumber = docIdx + 1,
                        totalSections = documents.size,
                        doc = doc,
                        status = statuses[doc.document.id] ?: DocumentWorkflowStatus.NONE,
                        accentColor = accentColor,
                        darkInk = darkInk,
                        mutedInk = mutedInk
                    )
                    if (config.includePageNumbers) {
                        divPage.canvas.drawText("$pdfPageNum / $grandTotalPages", A4_WIDTH - 28f, A4_HEIGHT - 16f, pageNumPaint)
                    }
                    pdf.finishPage(divPage)
                    pdfPageNum++
                }
                val pages = doc.sortedPages
                if (pages.isEmpty()) {
                    val info = PdfDocument.PageInfo.Builder(A4_WIDTH, A4_HEIGHT, pdfPageNum).create()
                    val page = pdf.startPage(info)
                    page.canvas.drawColor(Color.WHITE)
                    val emptyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = mutedInk
                        textSize = 14f
                    }
                    page.canvas.drawText("${docIdx + 1}. ${doc.document.title} (Sayfa yok)", 48f, 120f, emptyPaint)
                    if (config.includePageNumbers) {
                        page.canvas.drawText("Sayfa $pdfPageNum / $grandTotalPages", A4_WIDTH - 28f, A4_HEIGHT - 16f, pageNumPaint)
                    }
                    pdf.finishPage(page)
                    pdfPageNum++
                } else {
                    pages.forEachIndexed { pIdx, p ->
                        val info = PdfDocument.PageInfo.Builder(A4_WIDTH, A4_HEIGHT, pdfPageNum).create()
                        val page = pdf.startPage(info)
                        val canvas = page.canvas
                        canvas.drawColor(Color.WHITE)

                        val readablePath = VaultSecurityManager.resolveReadablePath(context, p.processedPath)
                        val bmp = DocumentImageProcessor.loadBitmapFromFile(readablePath, maxDim)
                        val marginX = 24f
                        val topMargin = 28f
                        val bottomMargin = 30f
                        val availW = A4_WIDTH - marginX * 2f
                        val availH = A4_HEIGHT - topMargin - bottomMargin

                        if (bmp != null) {
                            try {
                                val scale = minOf(availW / bmp.width.toFloat(), availH / bmp.height.toFloat())
                                val drawW = bmp.width * scale
                                val drawH = bmp.height * scale
                                val left = (A4_WIDTH - drawW) / 2f
                                val top = topMargin + (availH - drawH) / 2f
                                canvas.drawBitmap(bmp, null, RectF(left, top, left + drawW, top + drawH), null)
                            } finally {
                                bmp.recycle()
                            }
                        }

                        // Subtle section header & page number footer
                        canvas.drawText(
                            ellipsize("${docIdx + 1}. ${doc.document.title} (Sayfa ${pIdx + 1}/${pages.size})", footerPaint, A4_WIDTH - 64f),
                            marginX,
                            18f,
                            footerPaint
                        )
                        if (config.includePageNumbers) {
                            canvas.drawText("$pdfPageNum / $grandTotalPages", A4_WIDTH - marginX, A4_HEIGHT - 12f, pageNumPaint)
                        }

                        pdf.finishPage(page)
                        pdfPageNum++
                    }
                }
            }

            val safeTitle = config.title
                .replace(Regex("[^a-zA-Z0-9çğıöşüÇĞİÖŞÜ _-]"), "")
                .trim()
                .replace(Regex("\\s+"), "_")
                .take(30)
                .ifBlank { "Portfoy" }
            val file = File(
                DocumentImageProcessor.getExportDir(context),
                "${safeTitle}_DosyaPaketi_${System.currentTimeMillis()}.pdf"
            )
            outFile = file
            FileOutputStream(file).use { fos ->
                pdf.writeTo(fos)
            }
            return file
        } catch (e: Throwable) {
            runCatching { outFile?.delete() }
            CrashGuard.recordException(context, "Portföy PDF Paketi Dışa Aktarma", e)
            throw e
        } finally {
            runCatching { pdf.close() }
        }
    }

    private fun drawCoverPage(
        canvas: Canvas,
        config: PortfolioPdfConfig,
        docCount: Int,
        totalContentPages: Int,
        accentColor: Int,
        darkInk: Int,
        mutedInk: Int
    ) {
        canvas.drawColor(Color.WHITE)
        val bandPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accentColor }
        canvas.drawRect(0f, 0f, 28f, A4_HEIGHT.toFloat(), bandPaint)

        val dateStr = SimpleDateFormat("dd MMMM yyyy", Locale.forLanguageTag("tr-TR")).format(Date())
        val badgePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(28, Color.red(accentColor), Color.green(accentColor), Color.blue(accentColor))
        }
        val badgeTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accentColor
            textSize = 11.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val pillText = "BELGE DOSYASI • $docCount BELGE • $totalContentPages SAYFA"
        val pillW = badgeTextPaint.measureText(pillText) + 24f
        canvas.drawRoundRect(RectF(64f, 120f, 64f + pillW, 146f), 12f, 12f, badgePaint)
        canvas.drawText(pillText, 76f, 137f, badgeTextPaint)

        if (config.projectCode.isNotBlank()) {
            val codePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = accentColor
                textSize = 11f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            canvas.drawText("PROJE KODU: ${config.projectCode.uppercase(Locale.forLanguageTag("tr-TR"))}", 64f, 102f, codePaint)
        }

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = darkInk
            textSize = 30f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        var y = 216f
        wrapLines(config.title.ifBlank { "Belge Dosyası" }, titlePaint, A4_WIDTH - 120f, 4).forEach { line ->
            canvas.drawText(line, 64f, y, titlePaint)
            y += 38f
        }

        if (config.subtitle.isNotBlank()) {
            y += 10f
            val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = mutedInk
                textSize = 15f
            }
            wrapLines(config.subtitle, subPaint, A4_WIDTH - 120f, 3).forEach { line ->
                canvas.drawText(line, 64f, y, subPaint)
                y += 22f
            }
        }

        if (config.executiveNote.isNotBlank()) {
            val noteTop = (y + 28f).coerceAtMost(A4_HEIGHT - 280f)
            val noteLines = wrapLines(
                config.executiveNote,
                Paint(Paint.ANTI_ALIAS_FLAG).apply { textSize = 11.5f },
                A4_WIDTH - 156f,
                7
            )
            val boxHeight = 36f + noteLines.size * 16f
            val boxRect = RectF(64f, noteTop, A4_WIDTH - 56f, noteTop + boxHeight)
            val boxBg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.argb(18, Color.red(accentColor), Color.green(accentColor), Color.blue(accentColor))
            }
            val boxBorder = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.argb(65, Color.red(accentColor), Color.green(accentColor), Color.blue(accentColor))
                style = Paint.Style.STROKE
                strokeWidth = 1f
            }
            canvas.drawRoundRect(boxRect, 10f, 10f, boxBg)
            canvas.drawRoundRect(boxRect, 10f, 10f, boxBorder)
            val noteTitle = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = accentColor
                textSize = 10f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            canvas.drawText("PROJE ÖZETİ / NOT", 78f, noteTop + 19f, noteTitle)
            val noteBody = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = darkInk
                textSize = 11.5f
            }
            var ny = noteTop + 37f
            noteLines.forEach { ln ->
                canvas.drawText(ln, 78f, ny, noteBody)
                ny += 16f
            }
        }

        val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#E2E8F0")
            strokeWidth = 1.5f
        }
        canvas.drawLine(64f, A4_HEIGHT - 140f, A4_WIDTH - 52f, A4_HEIGHT - 140f, linePaint)

        val metaLabel = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = mutedInk
            textSize = 12f
        }
        val metaVal = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = darkInk
            textSize = 13f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        if (config.preparedFor.isNotBlank()) {
            canvas.drawText("Hazırlayan / Muhatap:", 64f, A4_HEIGHT - 108f, metaLabel)
            canvas.drawText(ellipsize(config.preparedFor, metaVal, A4_WIDTH - 120f), 64f, A4_HEIGHT - 90f, metaVal)
        }
        canvas.drawText("Tarih: $dateStr", 64f, A4_HEIGHT - 56f, metaLabel)
    }

    private fun drawSectionDividerPage(
        canvas: Canvas,
        sectionNumber: Int,
        totalSections: Int,
        doc: DocumentWithPages,
        status: DocumentWorkflowStatus,
        accentColor: Int,
        darkInk: Int,
        mutedInk: Int
    ) {
        canvas.drawColor(Color.WHITE)
        val band = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accentColor }
        canvas.drawRect(0f, 0f, A4_WIDTH.toFloat(), 10f, band)
        canvas.drawRect(54f, 290f, 118f, 295f, band)

        val kPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accentColor
            textSize = 13f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText("BÖLÜM $sectionNumber / $totalSections", 54f, 274f, kPaint)

        val tPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = darkInk
            textSize = 26f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        var y = 336f
        wrapLines(doc.document.title, tPaint, A4_WIDTH - 108f, 3).forEach { ln ->
            canvas.drawText(ln, 54f, y, tPaint)
            y += 34f
        }

        val catLabel = DocumentCategory.fromKey(doc.document.categoryKey).label
        val statusPart = if (status != DocumentWorkflowStatus.NONE) " • ${status.label}" else ""
        val metaPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = mutedInk
            textSize = 13f
        }
        canvas.drawText("$catLabel$statusPart • ${doc.sortedPages.size.coerceAtLeast(1)} sayfa", 54f, y + 14f, metaPaint)

        if (doc.document.tagList.isNotEmpty()) {
            val tagPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = accentColor
                textSize = 11f
            }
            canvas.drawText("Etiketler: ${doc.document.tagList.take(6).joinToString(", ")}", 54f, y + 38f, tagPaint)
        }
    }

    private fun drawTocPage(
        canvas: Canvas,
        entries: List<Triple<Int, DocumentWithPages, Int>>,
        statuses: Map<Long, DocumentWorkflowStatus>,
        tocPageIndex: Int,
        tocTotalPages: Int,
        portfolioTitle: String,
        accentColor: Int,
        darkInk: Int,
        mutedInk: Int,
        borderStroke: Int
    ) {
        canvas.drawColor(Color.WHITE)
        val topBar = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accentColor }
        canvas.drawRect(0f, 0f, A4_WIDTH.toFloat(), 6f, topBar)

        val headerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = darkInk
            textSize = 20f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText("İÇİNDEKİLER", 42f, 58f, headerPaint)

        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = mutedInk
            textSize = 11f
        }
        val pageLabel = if (tocTotalPages > 1) "$portfolioTitle • Sayfa $tocPageIndex/$tocTotalPages" else portfolioTitle
        canvas.drawText(ellipsize(pageLabel, subPaint, A4_WIDTH - 84f), 42f, 78f, subPaint)

        val divPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = borderStroke
            strokeWidth = 1f
        }
        canvas.drawLine(42f, 92f, A4_WIDTH - 42f, 92f, divPaint)

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = darkInk
            textSize = 12.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val metaPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = mutedInk
            textSize = 10f
        }
        val pageNumPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accentColor
            textSize = 12f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.RIGHT
        }

        var y = 124f
        entries.forEach { (idx, doc, startPage) ->
            val cat = DocumentCategory.fromKey(doc.document.categoryKey).label
            val st = statuses[doc.document.id] ?: DocumentWorkflowStatus.NONE
            val stPart = if (st != DocumentWorkflowStatus.NONE) " • ${st.label}" else ""

            canvas.drawText(
                ellipsize("${idx + 1}. ${doc.document.title}", titlePaint, A4_WIDTH - 165f),
                42f,
                y,
                titlePaint
            )
            canvas.drawText("S. $startPage", A4_WIDTH - 42f, y, pageNumPaint)
            y += 15f
            canvas.drawText("$cat$stPart • ${doc.pages.size} sayfa", 56f, y, metaPaint)
            y += 12f
            canvas.drawLine(42f, y, A4_WIDTH - 42f, y, divPaint)
            y += 22f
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
