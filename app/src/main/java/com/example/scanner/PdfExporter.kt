package com.example.scanner

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.pdf.PdfDocument
import android.os.Bundle
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import android.util.Log
import androidx.core.content.FileProvider
import com.example.R
import com.example.core.CrashGuard
import com.example.core.safeStartActivity
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.PDPageContentStream
import com.tom_roush.pdfbox.pdmodel.encryption.AccessPermission
import com.tom_roush.pdfbox.pdmodel.encryption.StandardProtectionPolicy
import com.tom_roush.pdfbox.pdmodel.font.PDType0Font
import com.tom_roush.pdfbox.pdmodel.graphics.state.RenderingMode
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID
import kotlin.math.ceil
import kotlin.math.min

object PdfExporter {

    private const val A4_WIDTH = 595
    private const val A4_HEIGHT = 842
    private const val LETTER_WIDTH = 612
    private const val LETTER_HEIGHT = 792
    private const val PAGE_MARGIN = 24f

    fun rawTotalSizeBytes(imagePaths: List<String>): Long = imagePaths.sumOf { path ->
        val f = File(path)
        if (f.exists()) f.length() else 0L
    }

    fun estimatePdfSizeBytes(
        imagePaths: List<String>,
        compression: PdfCompressionPreset
    ): Long = estimatePdfSizeBytes(
        imagePaths = imagePaths,
        options = PdfExportOptions(
            compression = compression,
            customQualityPercent = compression.jpegQuality
        )
    )

    fun estimatePdfSizeBytes(
        imagePaths: List<String>,
        options: PdfExportOptions
    ): Long {
        if (imagePaths.isEmpty()) return 0L
        val rawTotal = rawTotalSizeBytes(imagePaths)
        val baseFactor = when (options.compression) {
            PdfCompressionPreset.COMPACT -> 0.30
            PdfCompressionPreset.BALANCED -> 0.58
            PdfCompressionPreset.HIGH -> 0.96
        }
        val qualityRatio = (options.customQualityPercent.coerceIn(40, 95) / options.compression.jpegQuality.coerceAtLeast(1).toDouble())
            .coerceIn(0.45, 1.35)
        val grayFactor = if (options.grayscaleOptimization) 0.72 else 1.0
        val sheetCount = kotlin.math.ceil(imagePaths.size.toDouble() / options.layoutMode.pagesPerSheet.coerceAtLeast(1).toDouble())
            .toInt()
            .coerceAtLeast(1)
        val layoutFactor = when (options.layoutMode) {
            PdfPageLayoutMode.SINGLE -> 1.0
            PdfPageLayoutMode.TWO_UP -> 0.78
            PdfPageLayoutMode.FOUR_UP -> 0.62
        }
        val frontMatterCount = (if (options.includeCoverPage) 1 else 0) +
            (if (options.includeTableOfContents) 1 else 0)
        val overhead = 16_000L + (sheetCount + frontMatterCount) * 4_000L
        val estimatedContent = (rawTotal * baseFactor * qualityRatio * grayFactor * layoutFactor)
            .toLong()
            .coerceAtLeast(20_000L * sheetCount)
        val rawEst = estimatedContent + overhead
        return if (options.targetSizeEnabled && options.targetMaxSizeMb > 0f) {
            val capBytes = (options.targetMaxSizeMb * 1024f * 1024f).toLong().coerceAtLeast(100_000L)
            min(rawEst, capBytes)
        } else {
            rawEst
        }
    }

    fun printPdf(context: Context, pdfFile: File, jobName: String) {
        val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager ?: return
        val adapter = object : PrintDocumentAdapter() {
            override fun onLayout(
                oldAttributes: PrintAttributes?,
                newAttributes: PrintAttributes?,
                cancellationSignal: CancellationSignal?,
                callback: LayoutResultCallback?,
                extras: Bundle?
            ) {
                if (cancellationSignal?.isCanceled == true) {
                    callback?.onLayoutCancelled()
                    return
                }
                val info = PrintDocumentInfo.Builder(pdfFile.name)
                    .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
                    .build()
                callback?.onLayoutFinished(info, true)
            }

            override fun onWrite(
                pages: Array<out PageRange>?,
                destination: ParcelFileDescriptor?,
                cancellationSignal: CancellationSignal?,
                callback: WriteResultCallback?
            ) {
                if (destination == null) {
                    callback?.onWriteFailed("Yazdırma hedefi açılamadı.")
                    return
                }
                try {
                    FileInputStream(pdfFile).use { input ->
                        FileOutputStream(destination.fileDescriptor).use { output ->
                            input.copyTo(output)
                        }
                    }
                    callback?.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
                } catch (e: Exception) {
                    CrashGuard.recordException(context, "PDF Yazdırma", e)
                    callback?.onWriteFailed(e.localizedMessage ?: "Yazdırma hatası")
                }
            }
        }
        printManager.print(jobName.ifBlank { "docscanner Belge" }, adapter, null)
    }

    fun generatePdf(
        context: Context,
        title: String,
        imagePaths: List<String>,
        pageSize: PdfPageSize = PdfPageSize.A4,
        watermarkText: String = "",
        compression: PdfCompressionPreset = PdfCompressionPreset.BALANCED,
        includePageNumbers: Boolean = false
    ): File = generatePdf(
        context = context,
        title = title,
        imagePaths = imagePaths,
        options = PdfExportOptions(
            pageSize = pageSize,
            compression = compression,
            customQualityPercent = compression.jpegQuality,
            includePageNumbers = includePageNumbers,
            watermarkEnabled = watermarkText.isNotBlank(),
            watermarkText = watermarkText
        )
    )

    fun splitOcrTextForPages(fullText: String, pageCount: Int): List<String> {
        if (pageCount <= 0) return emptyList()
        val trimmed = fullText.trim()
        if (trimmed.isEmpty()) return List(pageCount) { "" }

        val markerRegex = Regex("(?m)^—\\s*Sayfa\\s+(\\d+)\\s*—\\s*$")
        val matches = markerRegex.findAll(trimmed).toList()
        if (matches.isEmpty()) {
            return List(pageCount) { idx -> if (idx == 0) trimmed else "" }
        }

        val byPage = MutableList(pageCount) { "" }
        matches.forEachIndexed { i, match ->
            val pageNum = match.groupValues[1].toIntOrNull() ?: return@forEachIndexed
            val targetIdx = pageNum - 1
            if (targetIdx !in 0 until pageCount) return@forEachIndexed
            val start = match.range.last + 1
            val end = if (i + 1 < matches.size) matches[i + 1].range.first else trimmed.length
            byPage[targetIdx] = trimmed.substring(start, end).trim()
        }
        return byPage
    }

    private data class PlacedImageRegion(
        val pdfPageIndex: Int,
        val sourceImageIndex: Int,
        val rect: RectF
    )

    private data class RenderedPdfResult(
        val file: File,
        val placedRegions: List<PlacedImageRegion>
    )

    fun generatePdf(
        context: Context,
        title: String,
        imagePaths: List<String>,
        options: PdfExportOptions,
        searchableTextByPage: List<String> = emptyList(),
        searchableLayers: List<SearchablePdfPageLayer> = emptyList()
    ): File {
        val resolvedLayers = if (searchableLayers.isNotEmpty()) {
            searchableLayers
        } else {
            searchableTextByPage.map { SearchablePdfPageLayer(plainText = it) }
        }

        val initialQuality = options.customQualityPercent.coerceIn(40, 95)
        val initialMaxDim = when {
            initialQuality <= 55 -> min(options.compression.maxDimPx, 1000)
            initialQuality <= 75 -> min(options.compression.maxDimPx, 1450)
            else -> options.compression.maxDimPx
        }

        var currentQuality = initialQuality
        var currentMaxDim = initialMaxDim
        var currentGray = options.grayscaleOptimization
        var renderResult = renderPdfPass(
            context = context,
            title = title,
            imagePaths = imagePaths,
            options = options,
            quality = currentQuality,
            maxDimPx = currentMaxDim,
            grayscale = currentGray
        )

        if (options.targetSizeEnabled && options.targetMaxSizeMb > 0f && imagePaths.isNotEmpty()) {
            val ocrOverhead = if (options.includeSearchableTextLayer && resolvedLayers.any { it.hasContent }) 24_576L else 0L
            val encryptOverhead = if (options.passwordEnabled) 8_192L else 0L
            val targetBytes = ((options.targetMaxSizeMb * 1024f * 1024f).toLong() - encryptOverhead - ocrOverhead)
                .coerceAtLeast(100_000L)

            var attempt = 0
            while (renderResult.file.length() > targetBytes && attempt < 4) {
                attempt++
                val ratio = (targetBytes.toDouble() / renderResult.file.length().coerceAtLeast(1L).toDouble())
                    .coerceIn(0.15, 0.95)
                val nextQuality = (currentQuality * kotlin.math.sqrt(ratio) * 0.92).toInt().coerceIn(22, currentQuality - 6)
                val dimScale = kotlin.math.sqrt(ratio).coerceIn(0.48, 0.92)
                val nextMaxDim = (currentMaxDim * dimScale).toInt().coerceIn(540, currentMaxDim)
                val nextGray = currentGray || (attempt >= 3 && ratio < 0.72)

                if (nextQuality == currentQuality && nextMaxDim == currentMaxDim && nextGray == currentGray) {
                    break
                }
                currentQuality = nextQuality
                currentMaxDim = nextMaxDim
                currentGray = nextGray

                renderResult.file.delete()
                renderResult = renderPdfPass(
                    context = context,
                    title = title,
                    imagePaths = imagePaths,
                    options = options,
                    quality = currentQuality,
                    maxDimPx = currentMaxDim,
                    grayscale = currentGray
                )
            }
        }

        val outputFile = renderResult.file

        if (options.includeSearchableTextLayer && resolvedLayers.any { it.hasContent }) {
            embedSearchableTextLayerWithPdfBox(
                context = context,
                pdfFile = outputFile,
                placedRegions = renderResult.placedRegions,
                searchableLayers = resolvedLayers
            )
        }

        if (options.passwordEnabled && options.pdfPassword.isNotBlank()) {
            encryptPdfInPlace(
                context = context,
                pdfFile = outputFile,
                userPassword = options.pdfPassword,
                allowPrinting = options.allowPdfPrinting
            )
        }
        return outputFile
    }

    private fun renderPdfPass(
        context: Context,
        title: String,
        imagePaths: List<String>,
        options: PdfExportOptions,
        quality: Int,
        maxDimPx: Int,
        grayscale: Boolean
    ): RenderedPdfResult {
        val exportDir = DocumentImageProcessor.getExportDir(context)
        val safeName = title
            .replace(Regex("[^a-zA-Z0-9çÇğĞıİöÖşŞüÜ _-]"), "")
            .trim()
            .replace(Regex("\\s+"), "_")
            .ifBlank { "docscanner_Dokuman" }
            .take(40)
        val outputFile = File(exportDir, "${safeName}_${System.currentTimeMillis()}.pdf")

        val wmAlpha = (options.watermarkOpacity.coerceIn(0.08f, 0.55f) * 255).toInt()
        val watermarkPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(wmAlpha, 15, 118, 110)
            textSize = if (options.watermarkStyle == WatermarkStyle.DIAGONAL_SINGLE) 54f else 34f
            textAlign = Paint.Align.CENTER
            isFakeBoldText = true
        }
        val watermarkBannerBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb((wmAlpha * 0.55f).toInt().coerceAtLeast(18), 15, 23, 42)
        }
        val watermarkBannerTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb((wmAlpha * 1.9f).toInt().coerceIn(70, 230), 255, 255, 255)
            textSize = 11.5f
            textAlign = Paint.Align.CENTER
            isFakeBoldText = true
        }

        val pageNumPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(195, 51, 65, 85)
            textSize = 10.5f
            textAlign = when (options.pageNumberPosition) {
                PageNumberPosition.BOTTOM_LEFT -> Paint.Align.LEFT
                PageNumberPosition.BOTTOM_RIGHT, PageNumberPosition.TOP_RIGHT -> Paint.Align.RIGHT
                PageNumberPosition.BOTTOM_CENTER -> Paint.Align.CENTER
            }
        }

        val pdf = PdfDocument()
        val totalPages = imagePaths.size
        val activeWatermark = if (options.watermarkEnabled) options.watermarkText.trim() else ""
        val placedRegions = mutableListOf<PlacedImageRegion>()
        var createdPageCount = 0

        try {
            val (frontW, frontH) = when (options.pageSize) {
                PdfPageSize.LETTER -> LETTER_WIDTH to LETTER_HEIGHT
                PdfPageSize.A4, PdfPageSize.FIT -> A4_WIDTH to A4_HEIGHT
            }
            val dateFormatted = SimpleDateFormat("d MMMM yyyy", Locale.forLanguageTag("tr-TR")).format(Date())

            // Calculate content sheet count and TOC pagination upfront so PDF page numbers match 100%
            val perSheetForToc = if (options.layoutMode == PdfPageLayoutMode.SINGLE) 1 else options.layoutMode.pagesPerSheet.coerceAtLeast(2)
            val contentLabels = if (options.layoutMode == PdfPageLayoutMode.SINGLE) {
                imagePaths.indices.map { idx -> "Sayfa ${idx + 1}" }
            } else {
                imagePaths.indices.chunked(perSheetForToc).mapIndexed { sheetIdx, chunk ->
                    val rangeLabel = if (chunk.size == 1) "Sayfa ${chunk.first() + 1}" else "Sayfa ${chunk.first() + 1}–${chunk.last() + 1}"
                    "Yaprak ${sheetIdx + 1} ($rangeLabel)"
                }
            }
            val tocItemsPerPage = 24
            val coverPagesCount = if (options.includeCoverPage) 1 else 0
            val tocBaseCount = (if (options.includeCoverPage) 1 else 0) + contentLabels.size
            val tocPageCount = if (options.includeTableOfContents) {
                ceil(tocBaseCount / tocItemsPerPage.toDouble()).toInt().coerceAtLeast(1)
            } else {
                0
            }
            val contentStartPdfPage = coverPagesCount + tocPageCount + 1

            if (options.includeCoverPage) {
                val coverInfo = PdfDocument.PageInfo.Builder(frontW, frontH, createdPageCount + 1).create()
                val coverPage = pdf.startPage(coverInfo)
                drawCoverPage(
                    canvas = coverPage.canvas,
                    pageW = frontW,
                    pageH = frontH,
                    title = title,
                    subtitle = options.coverSubtitle.trim(),
                    authorOrOrg = options.coverAuthorOrOrg.trim(),
                    notes = options.coverNotes.trim(),
                    dateText = dateFormatted,
                    contentPageCount = totalPages,
                    totalPdfPageCount = coverPagesCount + tocPageCount + contentLabels.size
                )
                pdf.finishPage(coverPage)
                createdPageCount++
            }

            if (options.includeTableOfContents) {
                val tocEntries = buildList {
                    if (options.includeCoverPage) add("Kapak Sayfası" to 1)
                    contentLabels.forEachIndexed { idx, label ->
                        add(label to (contentStartPdfPage + idx))
                    }
                }
                val entryChunks = tocEntries.chunked(tocItemsPerPage).ifEmpty { listOf(emptyList()) }
                entryChunks.forEachIndexed { tocIdx, chunk ->
                    val tocInfo = PdfDocument.PageInfo.Builder(frontW, frontH, createdPageCount + 1).create()
                    val tocPage = pdf.startPage(tocInfo)
                    drawTableOfContentsPage(
                        canvas = tocPage.canvas,
                        pageW = frontW,
                        pageH = frontH,
                        documentTitle = title,
                        dateText = dateFormatted,
                        layoutLabel = options.layoutMode.label,
                        contentPageCount = totalPages,
                        entries = chunk,
                        tocPartLabel = if (entryChunks.size > 1) "${tocIdx + 1}/${entryChunks.size}" else ""
                    )
                    pdf.finishPage(tocPage)
                    createdPageCount++
                }
            }

            if (options.layoutMode == PdfPageLayoutMode.SINGLE) {
                imagePaths.forEachIndexed { index, path ->
                    val rawBitmap = DocumentImageProcessor.loadBitmapFromFile(path, maxDimPx = maxDimPx)
                        ?: return@forEachIndexed

                    val preparedBitmap = prepareBitmapForPdf(
                        source = rawBitmap,
                        grayscale = grayscale,
                        jpegQuality = quality,
                        shouldRecompress = options.compression != PdfCompressionPreset.HIGH || quality < 92 || grayscale
                    )
                    if (preparedBitmap !== rawBitmap) rawBitmap.recycle()

                    val isLandscape = preparedBitmap.width > preparedBitmap.height
                    val (pageW, pageH) = when (options.pageSize) {
                        PdfPageSize.A4 -> if (isLandscape) A4_HEIGHT to A4_WIDTH else A4_WIDTH to A4_HEIGHT
                        PdfPageSize.LETTER -> if (isLandscape) LETTER_HEIGHT to LETTER_WIDTH else LETTER_WIDTH to LETTER_HEIGHT
                        PdfPageSize.FIT -> {
                            val scale = 842f / maxOf(preparedBitmap.width, preparedBitmap.height).toFloat()
                            val w = (preparedBitmap.width * scale).toInt().coerceAtLeast(200)
                            val h = (preparedBitmap.height * scale).toInt().coerceAtLeast(200)
                            w to h
                        }
                    }

                    val pageInfo = PdfDocument.PageInfo.Builder(pageW, pageH, createdPageCount + 1).create()
                    val page = pdf.startPage(pageInfo)
                    val canvas = page.canvas
                    canvas.drawColor(Color.WHITE)

                    val hasHeaderBand = options.headerText.isNotBlank()
                    val hasFooterBand = options.footerText.isNotBlank() || options.batesEnabled
                    val sideMargin = if (options.pageSize == PdfPageSize.FIT) 0f else PAGE_MARGIN
                    val topPageNumReserve = if (options.includePageNumbers && options.pageNumberPosition == PageNumberPosition.TOP_RIGHT) 20f else 0f
                    val topReserve = maxOf(topPageNumReserve, if (hasHeaderBand) 22f else 0f)
                    val bottomBannerReserve = if (activeWatermark.isNotBlank() && options.watermarkStyle == WatermarkStyle.FOOTER_BANNER) 24f else 0f
                    val bottomPageNumReserve = if (options.includePageNumbers && options.pageNumberPosition != PageNumberPosition.TOP_RIGHT) 22f else 0f
                    val bottomExtraReserve = if (hasFooterBand) 22f else 0f
                    val bottomReserve = maxOf(bottomPageNumReserve, bottomBannerReserve) + bottomExtraReserve

                    val availW = (pageW - sideMargin * 2f).coerceAtLeast(100f)
                    val availH = (pageH - sideMargin * 2f - topReserve - bottomReserve).coerceAtLeast(100f)
                    val scale = min(availW / preparedBitmap.width.toFloat(), availH / preparedBitmap.height.toFloat())
                    val drawW = preparedBitmap.width * scale
                    val drawH = preparedBitmap.height * scale
                    val left = (pageW - drawW) / 2f
                    val top = topReserve + ((pageH - topReserve - bottomReserve) - drawH) / 2f

                    val drawRect = RectF(left, top, left + drawW, top + drawH)
                    canvas.drawBitmap(preparedBitmap, null, drawRect, null)
                    placedRegions.add(
                        PlacedImageRegion(
                            pdfPageIndex = createdPageCount,
                            sourceImageIndex = index,
                            rect = drawRect
                        )
                    )

                    if (activeWatermark.isNotBlank()) {
                        drawWatermark(
                            canvas = canvas,
                            text = activeWatermark.uppercase(),
                            style = options.watermarkStyle,
                            pageW = pageW,
                            pageH = pageH,
                            watermarkPaint = watermarkPaint,
                            bannerBgPaint = watermarkBannerBgPaint,
                            bannerTextPaint = watermarkBannerTextPaint
                        )
                    }

                    if (options.includePageNumbers) {
                        val numText = options.formatPageNumber(index, totalPages)
                        val x = when (options.pageNumberPosition) {
                            PageNumberPosition.BOTTOM_LEFT -> sideMargin.coerceAtLeast(18f)
                            PageNumberPosition.BOTTOM_RIGHT, PageNumberPosition.TOP_RIGHT -> pageW - sideMargin.coerceAtLeast(18f)
                            PageNumberPosition.BOTTOM_CENTER -> pageW / 2f
                        }
                        val y = when (options.pageNumberPosition) {
                            PageNumberPosition.TOP_RIGHT -> 16f
                            else -> if (activeWatermark.isNotBlank() && options.watermarkStyle == WatermarkStyle.FOOTER_BANNER) {
                                pageH - 28f - bottomExtraReserve
                            } else {
                                pageH - 10f - bottomExtraReserve
                            }
                        }
                        canvas.drawText(numText, x, y, pageNumPaint)
                    }

                    drawHeaderFooterAndBates(
                        canvas = canvas,
                        pageW = pageW,
                        pageH = pageH,
                        sideMargin = sideMargin.coerceAtLeast(18f),
                        headerText = options.headerText.trim(),
                        footerText = options.footerText.trim(),
                        batesText = if (options.batesEnabled) options.formatBatesNumber(index) else ""
                    )

                    pdf.finishPage(page)
                    createdPageCount++
                    preparedBitmap.recycle()
                }
            } else {
                val perSheet = options.layoutMode.pagesPerSheet.coerceAtLeast(2)
                val chunks = imagePaths.indices.chunked(perSheet)
                val totalSheets = chunks.size.coerceAtLeast(1)
                val (pageW, pageH) = when (options.pageSize) {
                    PdfPageSize.LETTER -> LETTER_WIDTH to LETTER_HEIGHT
                    PdfPageSize.A4, PdfPageSize.FIT -> A4_WIDTH to A4_HEIGHT
                }
                val cellFramePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.rgb(203, 213, 225)
                    style = Paint.Style.STROKE
                    strokeWidth = 0.7f
                }
                val cellDimLimit = (maxDimPx * if (perSheet == 4) 0.65f else 0.80f).toInt().coerceAtLeast(480)

                chunks.forEachIndexed { sheetIdx, chunk ->
                    val pageInfo = PdfDocument.PageInfo.Builder(pageW, pageH, createdPageCount + 1).create()
                    val page = pdf.startPage(pageInfo)
                    val canvas = page.canvas
                    canvas.drawColor(Color.WHITE)

                    val hasHeaderBand = options.headerText.isNotBlank()
                    val hasFooterBand = options.footerText.isNotBlank() || options.batesEnabled
                    val sideMargin = PAGE_MARGIN
                    val topPageNumReserve = if (options.includePageNumbers && options.pageNumberPosition == PageNumberPosition.TOP_RIGHT) 20f else 0f
                    val topReserve = maxOf(topPageNumReserve, if (hasHeaderBand) 22f else 0f)
                    val bottomBannerReserve = if (activeWatermark.isNotBlank() && options.watermarkStyle == WatermarkStyle.FOOTER_BANNER) 24f else 0f
                    val bottomPageNumReserve = if (options.includePageNumbers && options.pageNumberPosition != PageNumberPosition.TOP_RIGHT) 22f else 0f
                    val bottomExtraReserve = if (hasFooterBand) 22f else 0f
                    val bottomReserve = maxOf(bottomPageNumReserve, bottomBannerReserve) + bottomExtraReserve

                    val availW = (pageW - sideMargin * 2f).coerceAtLeast(120f)
                    val availH = (pageH - sideMargin * 2f - topReserve - bottomReserve).coerceAtLeast(160f)
                    val contentTop = sideMargin + topReserve

                    val cols = if (perSheet == 4) 2 else 1
                    val gap = if (perSheet == 4) 10f else 12f
                    val cellW = (availW - gap * (cols - 1)) / cols.toFloat()
                    val cellH = (availH - gap) / 2f

                    chunk.forEachIndexed { slotIdx, origIdx ->
                        val col = slotIdx % cols
                        val row = slotIdx / cols
                        val cellLeft = sideMargin + col * (cellW + gap)
                        val cellTop = contentTop + row * (cellH + gap)
                        val cellRect = RectF(cellLeft, cellTop, cellLeft + cellW, cellTop + cellH)
                        canvas.drawRect(cellRect, cellFramePaint)

                        val rawBitmap = DocumentImageProcessor.loadBitmapFromFile(imagePaths[origIdx], maxDimPx = cellDimLimit)
                            ?: return@forEachIndexed
                        val preparedBitmap = prepareBitmapForPdf(
                            source = rawBitmap,
                            grayscale = grayscale,
                            jpegQuality = quality,
                            shouldRecompress = options.compression != PdfCompressionPreset.HIGH || quality < 92 || grayscale
                        )
                        if (preparedBitmap !== rawBitmap) rawBitmap.recycle()

                        val innerW = (cellW - 8f).coerceAtLeast(40f)
                        val innerH = (cellH - 8f).coerceAtLeast(40f)
                        val scale = min(innerW / preparedBitmap.width.toFloat(), innerH / preparedBitmap.height.toFloat())
                        val drawW = preparedBitmap.width * scale
                        val drawH = preparedBitmap.height * scale
                        val imgLeft = cellLeft + (cellW - drawW) / 2f
                        val imgTop = cellTop + (cellH - drawH) / 2f

                        val drawRect = RectF(imgLeft, imgTop, imgLeft + drawW, imgTop + drawH)
                        canvas.drawBitmap(preparedBitmap, null, drawRect, null)
                        placedRegions.add(
                            PlacedImageRegion(
                                pdfPageIndex = createdPageCount,
                                sourceImageIndex = origIdx,
                                rect = drawRect
                            )
                        )

                        preparedBitmap.recycle()
                    }

                    if (activeWatermark.isNotBlank()) {
                        drawWatermark(
                            canvas = canvas,
                            text = activeWatermark.uppercase(),
                            style = options.watermarkStyle,
                            pageW = pageW,
                            pageH = pageH,
                            watermarkPaint = watermarkPaint,
                            bannerBgPaint = watermarkBannerBgPaint,
                            bannerTextPaint = watermarkBannerTextPaint
                        )
                    }

                    if (options.includePageNumbers) {
                        val numText = options.formatPageNumber(sheetIdx, totalSheets)
                        val x = when (options.pageNumberPosition) {
                            PageNumberPosition.BOTTOM_LEFT -> sideMargin.coerceAtLeast(18f)
                            PageNumberPosition.BOTTOM_RIGHT, PageNumberPosition.TOP_RIGHT -> pageW - sideMargin.coerceAtLeast(18f)
                            PageNumberPosition.BOTTOM_CENTER -> pageW / 2f
                        }
                        val y = when (options.pageNumberPosition) {
                            PageNumberPosition.TOP_RIGHT -> 16f
                            else -> if (activeWatermark.isNotBlank() && options.watermarkStyle == WatermarkStyle.FOOTER_BANNER) {
                                pageH - 28f - bottomExtraReserve
                            } else {
                                pageH - 10f - bottomExtraReserve
                            }
                        }
                        canvas.drawText(numText, x, y, pageNumPaint)
                    }

                    drawHeaderFooterAndBates(
                        canvas = canvas,
                        pageW = pageW,
                        pageH = pageH,
                        sideMargin = sideMargin,
                        headerText = options.headerText.trim(),
                        footerText = options.footerText.trim(),
                        batesText = if (options.batesEnabled) options.formatBatesNumber(sheetIdx) else ""
                    )

                    pdf.finishPage(page)
                    createdPageCount++
                }
            }

            FileOutputStream(outputFile).use { out ->
                pdf.writeTo(out)
            }
        } finally {
            pdf.close()
        }

        return RenderedPdfResult(file = outputFile, placedRegions = placedRegions)
    }

    /**
     * Embeds an invisible, truly selectable and searchable Unicode OCR text layer
     * over each rendered scan using PDFBox RenderingMode.NEITHER (PDF mode 3 Tr).
     */
    private fun embedSearchableTextLayerWithPdfBox(
        context: Context,
        pdfFile: File,
        placedRegions: List<PlacedImageRegion>,
        searchableLayers: List<SearchablePdfPageLayer>
    ) {
        if (placedRegions.isEmpty()) return
        PDFBoxResourceLoader.init(context.applicationContext)
        val tempFile = File(pdfFile.parentFile, "ocr_${UUID.randomUUID()}.pdf")
        try {
            PDDocument.load(pdfFile).use { doc ->
                val font = context.resources.openRawResource(R.font.inter).use { fontStream ->
                    PDType0Font.load(doc, fontStream)
                }
                val byPdfPage = placedRegions.groupBy { it.pdfPageIndex }
                for ((pdfPageIdx, regions) in byPdfPage) {
                    if (pdfPageIdx !in 0 until doc.numberOfPages) continue
                    val pdPage = doc.getPage(pdfPageIdx)
                    val pageHeightPt = pdPage.mediaBox.height

                    PDPageContentStream(
                        doc,
                        pdPage,
                        PDPageContentStream.AppendMode.APPEND,
                        true,
                        true
                    ).use { cs ->
                        cs.setRenderingMode(RenderingMode.NEITHER)
                        for (region in regions) {
                            val layer = searchableLayers.getOrNull(region.sourceImageIndex) ?: continue
                            if (layer.blocks.isNotEmpty()) {
                                for (block in layer.blocks) {
                                    val safeText = filterEncodablePdfText(font, block.text)
                                    if (safeText.isBlank()) continue
                                    val boxW = ((block.right - block.left) * region.rect.width()).coerceAtLeast(12f)
                                    val boxH = ((block.bottom - block.top) * region.rect.height()).coerceAtLeast(7f)
                                    val fontSize = (boxH * 0.78f).coerceIn(5.5f, 26f)
                                    val pdfX = (region.rect.left + block.left * region.rect.width())
                                        .coerceIn(4f, (pdPage.mediaBox.width - 12f).coerceAtLeast(8f))
                                    val androidBottomY = region.rect.top + block.bottom * region.rect.height()
                                    val pdfY = (pageHeightPt - androidBottomY + fontSize * 0.14f)
                                        .coerceIn(4f, (pageHeightPt - 4f).coerceAtLeast(8f))

                                    val textWidth = runCatching { font.getStringWidth(safeText) / 1000f * fontSize }
                                        .getOrDefault(boxW)
                                    val hScale = if (textWidth > 1f) {
                                        ((boxW / textWidth) * 100f).coerceIn(30f, 130f)
                                    } else {
                                        100f
                                    }
                                    runCatching {
                                        cs.beginText()
                                        cs.setFont(font, fontSize)
                                        cs.setHorizontalScaling(hScale)
                                        cs.newLineAtOffset(pdfX, pdfY)
                                        cs.showText(safeText)
                                        cs.endText()
                                    }
                                }
                            } else if (layer.plainText.isNotBlank()) {
                                val lines = layer.plainText.replace("\r\n", "\n")
                                    .split('\n')
                                    .mapNotNull { raw ->
                                        val safe = filterEncodablePdfText(font, raw)
                                        safe.takeIf { it.isNotBlank() }
                                    }
                                if (lines.isNotEmpty()) {
                                    val availW = (region.rect.width() - 12f).coerceAtLeast(40f)
                                    val availH = (region.rect.height() - 12f).coerceAtLeast(40f)
                                    val stepY = (availH / lines.size.coerceAtLeast(1)).coerceIn(6.5f, 16f)
                                    val fontSize = (stepY * 0.78f).coerceIn(5.5f, 12f)
                                    var androidY = region.rect.top + 8f + fontSize
                                    val startX = region.rect.left + 6f
                                    val maxAndroidY = region.rect.bottom - 4f

                                    for (line in lines) {
                                        if (androidY > maxAndroidY) break
                                        val pdfY = (pageHeightPt - androidY).coerceIn(4f, pageHeightPt - 4f)
                                        val textW = runCatching { font.getStringWidth(line) / 1000f * fontSize }
                                            .getOrDefault(availW)
                                        val hScale = if (textW > availW && textW > 1f) {
                                            ((availW / textW) * 100f).coerceIn(30f, 100f)
                                        } else {
                                            100f
                                        }
                                        runCatching {
                                            cs.beginText()
                                            cs.setFont(font, fontSize)
                                            cs.setHorizontalScaling(hScale)
                                            cs.newLineAtOffset(startX, pdfY)
                                            cs.showText(line)
                                            cs.endText()
                                        }
                                        androidY += stepY
                                    }
                                }
                            }
                        }
                        cs.setHorizontalScaling(100f)
                    }
                }
                doc.save(tempFile)
            }
            if (tempFile.exists() && tempFile.length() > 0L) {
                pdfFile.delete()
                if (!tempFile.renameTo(pdfFile)) {
                    tempFile.copyTo(pdfFile, overwrite = true)
                    tempFile.delete()
                }
            }
        } catch (e: Exception) {
            Log.e("PdfExporter", "PDFBox searchable text embedding failed", e)
            CrashGuard.recordException(context, "PDF Aranabilir Metin Gömme", e)
            runCatching { tempFile.delete() }
        }
    }

    private fun filterEncodablePdfText(font: PDType0Font, raw: String): String {
        val collapsed = raw.replace(Regex("\\s+"), " ").trim()
        if (collapsed.isEmpty()) return ""
        val quickValid = runCatching {
            font.encode(collapsed)
            true
        }.getOrDefault(false)
        if (quickValid) return collapsed

        val sb = StringBuilder(collapsed.length)
        for (ch in collapsed) {
            val s = ch.toString()
            val ok = runCatching {
                font.encode(s)
                true
            }.getOrDefault(false)
            if (ok) sb.append(ch) else sb.append(' ')
        }
        return sb.toString().replace(Regex("\\s+"), " ").trim()
    }

    private fun encryptPdfInPlace(
        context: Context,
        pdfFile: File,
        userPassword: String,
        allowPrinting: Boolean
    ) {
        PDFBoxResourceLoader.init(context.applicationContext)
        val encryptedTemp = File(pdfFile.parentFile, "enc_${UUID.randomUUID()}.pdf")
        val ownerPassword = UUID.randomUUID().toString()
        try {
            PDDocument.load(pdfFile).use { doc ->
                val accessPermission = AccessPermission().apply {
                    setCanPrint(allowPrinting)
                    setCanPrintFaithful(allowPrinting)
                    setCanModify(false)
                    setCanExtractContent(false)
                    setCanAssembleDocument(false)
                    setCanFillInForm(false)
                    setCanModifyAnnotations(false)
                }
                val policy = StandardProtectionPolicy(ownerPassword, userPassword, accessPermission).apply {
                    encryptionKeyLength = 128
                    permissions = accessPermission
                }
                doc.protect(policy)
                doc.save(encryptedTemp)
            }
            if (encryptedTemp.exists() && encryptedTemp.length() > 0L) {
                pdfFile.delete()
                if (!encryptedTemp.renameTo(pdfFile)) {
                    encryptedTemp.copyTo(pdfFile, overwrite = true)
                    encryptedTemp.delete()
                }
            }
        } catch (e: Exception) {
            CrashGuard.recordException(context, "PDF Şifreleme", e)
            runCatching { encryptedTemp.delete() }
            throw e
        }
    }

    private fun prepareBitmapForPdf(
        source: Bitmap,
        grayscale: Boolean,
        jpegQuality: Int,
        shouldRecompress: Boolean
    ): Bitmap {
        var working = source
        if (grayscale) {
            val grayBmp = Bitmap.createBitmap(working.width, working.height, Bitmap.Config.RGB_565)
            val canvas = Canvas(grayBmp)
            val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                colorFilter = ColorMatrixColorFilter(ColorMatrix().apply { setSaturation(0f) })
            }
            canvas.drawBitmap(working, 0f, 0f, paint)
            working = grayBmp
        }
        if (!shouldRecompress) return working

        val baos = ByteArrayOutputStream()
        working.compress(Bitmap.CompressFormat.JPEG, jpegQuality, baos)
        val bytes = baos.toByteArray()
        val opts = BitmapFactory.Options().apply {
            inPreferredConfig = Bitmap.Config.RGB_565
        }
        val decoded = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)
        if (working !== source) working.recycle()
        return decoded ?: source
    }

    private fun drawWatermark(
        canvas: Canvas,
        text: String,
        style: WatermarkStyle,
        pageW: Int,
        pageH: Int,
        watermarkPaint: Paint,
        bannerBgPaint: Paint,
        bannerTextPaint: Paint
    ) {
        when (style) {
            WatermarkStyle.DIAGONAL_SINGLE -> {
                canvas.save()
                canvas.rotate(-34f, pageW / 2f, pageH / 2f)
                canvas.drawText(text, pageW / 2f, pageH / 2f + 16f, watermarkPaint)
                canvas.restore()
            }
            WatermarkStyle.DIAGONAL_TILED -> {
                canvas.save()
                canvas.rotate(-34f, pageW / 2f, pageH / 2f)
                val stepY = 175f
                var y = -pageH * 0.2f
                while (y < pageH * 1.4f) {
                    canvas.drawText(text, pageW / 2f, y, watermarkPaint)
                    y += stepY
                }
                canvas.restore()
            }
            WatermarkStyle.FOOTER_BANNER -> {
                val barHeight = 22f
                canvas.drawRect(0f, pageH - barHeight, pageW.toFloat(), pageH.toFloat(), bannerBgPaint)
                canvas.drawText(text, pageW / 2f, pageH - 7f, bannerTextPaint)
            }
        }
    }

    private fun wrapTextToWidth(text: String, paint: Paint, maxWidth: Float, maxLines: Int = 8): List<String> {
        val result = mutableListOf<String>()
        text.split('\n').forEach { paragraph ->
            val words = paragraph.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
            if (words.isEmpty()) {
                if (result.size < maxLines) result.add("")
                return@forEach
            }
            var current = ""
            for (word in words) {
                val candidate = if (current.isEmpty()) word else "$current $word"
                if (paint.measureText(candidate) <= maxWidth) {
                    current = candidate
                } else {
                    if (current.isNotEmpty()) {
                        result.add(current)
                        if (result.size >= maxLines) return result
                    }
                    current = word
                }
            }
            if (current.isNotEmpty() && result.size < maxLines) {
                result.add(current)
            }
            if (result.size >= maxLines) return result
        }
        return result
    }

    private fun drawCoverPage(
        canvas: Canvas,
        pageW: Int,
        pageH: Int,
        title: String,
        subtitle: String,
        authorOrOrg: String,
        notes: String,
        dateText: String,
        contentPageCount: Int,
        totalPdfPageCount: Int
    ) {
        canvas.drawColor(Color.WHITE)

        val tealPrimary = Color.rgb(15, 118, 110)
        val tealAccent = Color.rgb(20, 184, 166)
        val slateDark = Color.rgb(15, 23, 42)
        val slateMuted = Color.rgb(71, 85, 105)
        val cardBg = Color.rgb(248, 250, 252)
        val cardStroke = Color.rgb(226, 232, 240)

        // Header decorative band
        val headerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = tealPrimary }
        canvas.drawRect(0f, 0f, pageW.toFloat(), 148f, headerPaint)
        val stripePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = tealAccent }
        canvas.drawRect(0f, 148f, pageW.toFloat(), 156f, stripePaint)

        // Eyebrow badge in header
        val eyebrowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(235, 255, 255, 255)
            textSize = 11f
            isFakeBoldText = true
            letterSpacing = 0.14f
        }
        canvas.drawText("DOCSCANNER  •  BELGE DOSYASI", 48f, 64f, eyebrowPaint)

        val headerNotePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(200, 255, 255, 255)
            textSize = 11f
        }
        canvas.drawText(dateText, 48f, 88f, headerNotePaint)

        // Document title
        var cursorY = 236f
        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = slateDark
            textSize = 30f
            isFakeBoldText = true
        }
        val titleLines = wrapTextToWidth(title.ifBlank { "Belge Dosyası" }, titlePaint, pageW - 96f, maxLines = 4)
        titleLines.forEach { line ->
            canvas.drawText(line, 48f, cursorY, titlePaint)
            cursorY += 38f
        }

        if (subtitle.isNotBlank()) {
            cursorY += 6f
            val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = slateMuted
                textSize = 15f
            }
            wrapTextToWidth(subtitle, subPaint, pageW - 96f, maxLines = 3).forEach { line ->
                canvas.drawText(line, 48f, cursorY, subPaint)
                cursorY += 22f
            }
        }

        // Accent divider line
        cursorY += 16f
        val accentLinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = tealPrimary }
        canvas.drawRoundRect(RectF(48f, cursorY, 132f, cursorY + 4f), 2f, 2f, accentLinePaint)
        cursorY += 42f

        // Metadata card
        val metaRows = buildList {
            if (authorOrOrg.isNotBlank()) add("Hazırlayan / Kurum" to authorOrOrg)
            add("Tarih" to dateText)
            add("Taranan Belge Sayfası" to "$contentPageCount sayfa")
            add("Toplam PDF Sayfası" to "$totalPdfPageCount sayfa")
        }
        val metaRowH = 30f
        val metaCardH = 32f + metaRows.size * metaRowH
        val metaRect = RectF(48f, cursorY, pageW - 48f, cursorY + metaCardH)
        val cardFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = cardBg }
        val cardBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = cardStroke
            style = Paint.Style.STROKE
            strokeWidth = 1f
        }
        canvas.drawRoundRect(metaRect, 12f, 12f, cardFillPaint)
        canvas.drawRoundRect(metaRect, 12f, 12f, cardBorderPaint)

        val metaLabelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = slateMuted
            textSize = 11.5f
        }
        val metaValuePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = slateDark
            textSize = 12f
            isFakeBoldText = true
            textAlign = Paint.Align.RIGHT
        }
        var rowY = cursorY + 34f
        metaRows.forEachIndexed { idx, (label, value) ->
            canvas.drawText(label, 68f, rowY, metaLabelPaint)
            canvas.drawText(value, pageW - 68f, rowY, metaValuePaint)
            if (idx < metaRows.lastIndex) {
                val sepPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = cardStroke
                    strokeWidth = 0.7f
                }
                canvas.drawLine(68f, rowY + 10f, pageW - 68f, rowY + 10f, sepPaint)
            }
            rowY += metaRowH
        }
        cursorY += metaCardH + 28f

        // Optional notes box
        if (notes.isNotBlank()) {
            val notesHeadingPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = tealPrimary
                textSize = 11.5f
                isFakeBoldText = true
            }
            val notesBodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = slateDark
                textSize = 12f
            }
            val noteLines = wrapTextToWidth(notes, notesBodyPaint, pageW - 136f, maxLines = 8)
            val noteBoxH = 44f + noteLines.size * 18f
            val noteRect = RectF(48f, cursorY, pageW - 48f, (cursorY + noteBoxH).coerceAtMost(pageH - 96f))
            canvas.drawRoundRect(noteRect, 12f, 12f, cardFillPaint)
            canvas.drawRoundRect(noteRect, 12f, 12f, cardBorderPaint)
            canvas.drawText("Özet Not", 68f, cursorY + 24f, notesHeadingPaint)
            var ny = cursorY + 46f
            noteLines.forEach { line ->
                if (ny < noteRect.bottom - 10f) {
                    canvas.drawText(line, 68f, ny, notesBodyPaint)
                    ny += 18f
                }
            }
        }

        // Footer
        val footerLinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = cardStroke
            strokeWidth = 0.8f
        }
        canvas.drawLine(48f, pageH - 54f, pageW - 48f, pageH - 54f, footerLinePaint)
        val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = slateMuted
            textSize = 9.5f
        }
        canvas.drawText("Kapak Sayfası • DocScanner ile oluşturuldu", 48f, pageH - 34f, footerPaint)
    }

    private fun drawTableOfContentsPage(
        canvas: Canvas,
        pageW: Int,
        pageH: Int,
        documentTitle: String,
        dateText: String,
        layoutLabel: String,
        contentPageCount: Int,
        entries: List<Pair<String, Int>>,
        tocPartLabel: String
    ) {
        canvas.drawColor(Color.WHITE)
        val tealPrimary = Color.rgb(15, 118, 110)
        val slateDark = Color.rgb(15, 23, 42)
        val slateMuted = Color.rgb(71, 85, 105)
        val lineGray = Color.rgb(203, 213, 225)

        // Header bar
        val barPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = tealPrimary }
        canvas.drawRect(0f, 0f, pageW.toFloat(), 68f, barPaint)
        val headingPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 19f
            isFakeBoldText = true
        }
        val headingText = if (tocPartLabel.isNotBlank()) "İÇİNDEKİLER ($tocPartLabel)" else "İÇİNDEKİLER"
        canvas.drawText(headingText, 44f, 41f, headingPaint)

        // Sub-header
        val docTitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = slateDark
            textSize = 14f
            isFakeBoldText = true
        }
        val truncatedTitle = if (documentTitle.length > 52) documentTitle.take(49) + "…" else documentTitle
        canvas.drawText(truncatedTitle, 44f, 102f, docTitlePaint)

        val metaPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = slateMuted
            textSize = 10.5f
        }
        canvas.drawText("$contentPageCount içerik sayfası • $layoutLabel • $dateText", 44f, 122f, metaPaint)

        val sepPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = lineGray
            strokeWidth = 0.8f
        }
        canvas.drawLine(44f, 136f, pageW - 44f, 136f, sepPaint)

        // Column headers
        val colLabelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = slateMuted
            textSize = 9.5f
            isFakeBoldText = true
        }
        val colRightPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = slateMuted
            textSize = 9.5f
            isFakeBoldText = true
            textAlign = Paint.Align.RIGHT
        }
        canvas.drawText("BÖLÜM / SAYFA", 44f, 158f, colLabelPaint)
        canvas.drawText("PDF NO", pageW - 44f, 158f, colRightPaint)

        val itemPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = slateDark
            textSize = 12f
        }
        val numPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = tealPrimary
            textSize = 12f
            isFakeBoldText = true
            textAlign = Paint.Align.RIGHT
        }
        val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = lineGray
            textSize = 10.5f
        }

        var y = 188f
        val step = 25f
        entries.forEach { (label, pdfPageNum) ->
            if (y > pageH - 64f) return@forEach
            val pageStr = pdfPageNum.toString()
            canvas.drawText(label, 44f, y, itemPaint)
            canvas.drawText(pageStr, pageW - 44f, y, numPaint)

            val labelW = itemPaint.measureText(label)
            val numW = numPaint.measureText(pageStr)
            val dotStartX = 44f + labelW + 10f
            val dotEndX = pageW - 44f - numW - 10f
            if (dotEndX > dotStartX + 12f) {
                val dotChar = "."
                val dotW = dotPaint.measureText(dotChar).coerceAtLeast(3f)
                var dx = dotStartX
                while (dx < dotEndX) {
                    canvas.drawText(dotChar, dx, y, dotPaint)
                    dx += dotW + 2.5f
                }
            }
            y += step
        }

        // Footer
        canvas.drawLine(44f, pageH - 50f, pageW - 44f, pageH - 50f, sepPaint)
        canvas.drawText("İçindekiler Özeti • DocScanner", 44f, pageH - 32f, metaPaint)
    }

    private fun drawHeaderFooterAndBates(
        canvas: Canvas,
        pageW: Int,
        pageH: Int,
        sideMargin: Float,
        headerText: String,
        footerText: String,
        batesText: String
    ) {
        if (headerText.isBlank() && footerText.isBlank() && batesText.isBlank()) return

        val rulePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(226, 232, 240)
            strokeWidth = 0.7f
        }
        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(71, 85, 105)
            textSize = 9.5f
        }

        if (headerText.isNotBlank()) {
            canvas.drawLine(sideMargin, 22f, pageW - sideMargin, 22f, rulePaint)
            canvas.drawText(headerText.take(64), sideMargin, 16f, textPaint)
        }

        if (footerText.isNotBlank() || batesText.isNotBlank()) {
            canvas.drawLine(sideMargin, pageH - 24f, pageW - sideMargin, pageH - 24f, rulePaint)
        }

        if (footerText.isNotBlank()) {
            canvas.drawText(footerText.take(56), sideMargin, pageH - 10f, textPaint)
        }

        if (batesText.isNotBlank()) {
            val batesPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(15, 118, 110)
                textSize = 9.5f
                isFakeBoldText = true
                textAlign = Paint.Align.RIGHT
            }
            val textW = batesPaint.measureText(batesText)
            val pillRect = RectF(
                pageW - sideMargin - textW - 10f,
                pageH - 20f,
                pageW - sideMargin,
                pageH - 6f
            )
            val pillBg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(240, 253, 250)
            }
            canvas.drawRoundRect(pillRect, 4f, 4f, pillBg)
            canvas.drawText(batesText, pageW - sideMargin - 5f, pageH - 9.5f, batesPaint)
        }
    }

    fun shareFile(context: Context, file: File, mimeType: String, chooserTitle: String) {
        if (!file.exists()) {
            CrashGuard.recordException(
                context,
                "Dosya Paylaşımı",
                IllegalStateException("Paylaşılacak dosya bulunamadı: ${file.name}")
            )
            return
        }
        val uri = runCatching {
            FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )
        }.onFailure { err ->
            CrashGuard.recordException(context, "Dosya Paylaşımı URI", err)
        }.getOrNull() ?: return
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(intent, chooserTitle).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        safeStartActivity(
            context = context,
            intent = chooser,
            source = "Dosya Paylaşımı",
            fallbackMessage = "Dosyayı paylaşabilecek uygulama bulunamadı."
        )
    }

    fun shareMultipleImages(context: Context, imagePaths: List<String>, chooserTitle: String) {
        val uris = ArrayList(imagePaths.mapNotNull { path ->
            val file = File(path)
            if (file.exists()) {
                runCatching {
                    FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
                }.onFailure { err ->
                    CrashGuard.recordException(context, "Çoklu Görsel Paylaşımı URI", err)
                }.getOrNull()
            } else {
                null
            }
        })
        if (uris.isEmpty()) return
        val intent = if (uris.size == 1) {
            Intent(Intent.ACTION_SEND).apply {
                type = "image/jpeg"
                putExtra(Intent.EXTRA_STREAM, uris.first())
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
        } else {
            Intent(Intent.ACTION_SEND_MULTIPLE).apply {
                type = "image/jpeg"
                putParcelableArrayListExtra(Intent.EXTRA_STREAM, uris)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
        }
        val chooser = Intent.createChooser(intent, chooserTitle).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        safeStartActivity(
            context = context,
            intent = chooser,
            source = "Çoklu Görsel Paylaşımı",
            fallbackMessage = "Görselleri paylaşabilecek uygulama bulunamadı."
        )
    }
}
