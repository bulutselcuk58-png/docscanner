package com.example.scanner

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.Rect
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import android.util.Log
import com.example.core.CrashGuard
import com.example.R
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.PDPage
import com.tom_roush.pdfbox.pdmodel.PDPageContentStream
import com.tom_roush.pdfbox.pdmodel.common.PDRectangle
import com.tom_roush.pdfbox.pdmodel.font.PDType0Font
import com.tom_roush.pdfbox.pdmodel.graphics.image.JPEGFactory
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.util.UUID
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

sealed interface PdfBookletLoadResult {
    data class Success(
        val tempSourcePath: String,
        val displayName: String,
        val pageCount: Int,
        val sizeBytes: Long
    ) : PdfBookletLoadResult

    data class Error(val message: String) : PdfBookletLoadResult
}

sealed interface PdfBookletOutputResult {
    data class Success(
        val outputFile: File,
        val sourcePageCount: Int,
        val outputPageCount: Int,
        val physicalSheets: Int,
        val trimmedAveragePercent: Int,
        val sizeBytes: Long
    ) : PdfBookletOutputResult

    data class Error(val message: String) : PdfBookletOutputResult
}

data class BookletSpreadPage(
    val sheetIndex: Int,
    val isFront: Boolean,
    val leftPageZeroBased: Int?,
    val rightPageZeroBased: Int?
)

object PdfBookletTrimHelper {

    private const val TAG = "PdfBookletTrimHelper"
    private const val MAX_PAGES = 120
    private const val A4_PORTRAIT_W = 595.28f
    private const val A4_PORTRAIT_H = 841.89f
    private const val RENDER_MAX_DIM_PX = 1400

    private fun workDir(context: Context): File {
        val dir = File(context.cacheDir, "pdf_booklet_trim")
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    fun inspectPdfUri(context: Context, uri: Uri): PdfBookletLoadResult {
        val displayName = PdfSecurityHelper.resolveDisplayName(context, uri)
        val tempFile = File(workDir(context), "bk_src_${UUID.randomUUID().toString().take(8)}.pdf")
        return try {
            val stream = context.contentResolver.openInputStream(uri)
                ?: return PdfBookletLoadResult.Error("Seçilen PDF dosyası açılamadı.")
            stream.use { input ->
                FileOutputStream(tempFile).use { output -> input.copyTo(output) }
            }
            inspectTempFile(tempFile, displayName)
        } catch (e: SecurityException) {
            tempFile.delete()
            PdfBookletLoadResult.Error("Bu PDF şifre korumalı görünüyor. Önce şifresini kaldırın.")
        } catch (e: Exception) {
            Log.e(TAG, "inspectPdfUri failed", e)
            CrashGuard.recordException(context, "PDF Kitapçık İnceleme", e)
            tempFile.delete()
            PdfBookletLoadResult.Error("PDF okunamadı. Geçerli bir PDF dosyası seçin.")
        }
    }

    fun inspectPdfFile(context: Context, sourceFile: File, displayName: String): PdfBookletLoadResult {
        val tempFile = File(workDir(context), "bk_src_${UUID.randomUUID().toString().take(8)}.pdf")
        return try {
            sourceFile.inputStream().use { input ->
                FileOutputStream(tempFile).use { output -> input.copyTo(output) }
            }
            inspectTempFile(tempFile, displayName)
        } catch (e: Exception) {
            Log.e(TAG, "inspectPdfFile failed", e)
            CrashGuard.recordException(context, "PDF Kitapçık Hazırlama", e)
            tempFile.delete()
            PdfBookletLoadResult.Error("Belge PDF olarak hazırlanamadı.")
        }
    }

    private fun inspectTempFile(tempFile: File, displayName: String): PdfBookletLoadResult {
        val sizeBytes = tempFile.length()
        if (sizeBytes <= 0L) {
            tempFile.delete()
            return PdfBookletLoadResult.Error("PDF dosyası boş görünüyor.")
        }
        val pfd = ParcelFileDescriptor.open(tempFile, ParcelFileDescriptor.MODE_READ_ONLY)
        var totalPages = 0
        pfd.use { descriptor ->
            PdfRenderer(descriptor).use { renderer ->
                totalPages = renderer.pageCount
                if (totalPages <= 0) {
                    tempFile.delete()
                    return PdfBookletLoadResult.Error("PDF içinde sayfa bulunamadı.")
                }
            }
        }
        return PdfBookletLoadResult.Success(
            tempSourcePath = tempFile.absolutePath,
            displayName = displayName,
            pageCount = totalPages,
            sizeBytes = sizeBytes
        )
    }

    fun computeBookletSpreads(
        pageCount: Int,
        printOrder: PdfBookletPrintOrder,
        bindingEdge: PdfBookletBindingEdge
    ): List<BookletSpreadPage> {
        if (pageCount <= 0) return emptyList()
        if (printOrder == PdfBookletPrintOrder.TRIM_ONLY_SINGLE) {
            return (0 until pageCount).map { idx ->
                BookletSpreadPage(
                    sheetIndex = idx,
                    isFront = true,
                    leftPageZeroBased = idx,
                    rightPageZeroBased = null
                )
            }
        }

        val totalSlots = ((pageCount + 3) / 4) * 4
        val sheets = totalSlots / 4
        val fronts = mutableListOf<BookletSpreadPage>()
        val backs = mutableListOf<BookletSpreadPage>()

        for (s in 0 until sheets) {
            val rawFrontLeft = totalSlots - 1 - (2 * s)
            val rawFrontRight = 2 * s
            val rawBackLeft = (2 * s) + 1
            val rawBackRight = totalSlots - 2 - (2 * s)

            val frontLeft = rawFrontLeft.takeIf { it < pageCount }
            val frontRight = rawFrontRight.takeIf { it < pageCount }
            val backLeft = rawBackLeft.takeIf { it < pageCount }
            val backRight = rawBackRight.takeIf { it < pageCount }

            if (bindingEdge == PdfBookletBindingEdge.LEFT_TO_RIGHT) {
                fronts += BookletSpreadPage(s, true, frontLeft, frontRight)
                backs += BookletSpreadPage(s, false, backLeft, backRight)
            } else {
                fronts += BookletSpreadPage(s, true, frontRight, frontLeft)
                backs += BookletSpreadPage(s, false, backRight, backLeft)
            }
        }

        return when (printOrder) {
            PdfBookletPrintOrder.DUPLEX_INTERLEAVED -> buildList {
                for (s in 0 until sheets) {
                    add(fronts[s])
                    add(backs[s])
                }
            }
            PdfBookletPrintOrder.FRONTS_THEN_BACKS -> fronts + backs
            PdfBookletPrintOrder.TRIM_ONLY_SINGLE -> emptyList()
        }
    }

    /** Returns Pair(physicalA4Sheets, outputPdfPages). */
    fun calculateSheetMetrics(pageCount: Int, printOrder: PdfBookletPrintOrder): Pair<Int, Int> {
        if (pageCount <= 0) return 0 to 0
        if (printOrder == PdfBookletPrintOrder.TRIM_ONLY_SINGLE) {
            return pageCount to pageCount
        }
        val totalSlots = ((pageCount + 3) / 4) * 4
        val physicalSheets = (totalSlots / 4).coerceAtLeast(1)
        val outputPages = physicalSheets * 2
        return physicalSheets to outputPages
    }

    private fun computeTrimmedRect(
        bitmap: Bitmap,
        autoTrimWhite: Boolean,
        manualTrimPct: Int,
        extraPadPct: Int
    ): Rect {
        val w = bitmap.width
        val h = bitmap.height
        var left = 0
        var top = 0
        var right = w
        var bottom = h

        if (autoTrimWhite && w > 40 && h > 40) {
            val pixels = IntArray(w * h)
            bitmap.getPixels(pixels, 0, w, 0, 0, w, h)
            val step = 2
            var minX = w
            var minY = h
            var maxX = -1
            var maxY = -1

            var y = 0
            while (y < h) {
                val rowOffset = y * w
                var x = 0
                while (x < w) {
                    val px = pixels[rowOffset + x]
                    val r = (px shr 16) and 0xFF
                    val g = (px shr 8) and 0xFF
                    val b = px and 0xFF
                    val isNearWhite = r >= 242 && g >= 242 && b >= 242
                    if (!isNearWhite) {
                        if (x < minX) minX = x
                        if (x > maxX) maxX = x
                        if (y < minY) minY = y
                        if (y > maxY) maxY = y
                    }
                    x += step
                }
                y += step
            }

            if (maxX > minX + 16 && maxY > minY + 16) {
                val padX = ((w * extraPadPct.coerceIn(0, 6)) / 100f).roundToInt()
                val padY = ((h * extraPadPct.coerceIn(0, 6)) / 100f).roundToInt()
                left = (minX - padX).coerceIn(0, w - 20)
                top = (minY - padY).coerceIn(0, h - 20)
                right = (maxX + 1 + padX).coerceIn(left + 20, w)
                bottom = (maxY + 1 + padY).coerceIn(top + 20, h)
            }
        }

        val clampedManual = manualTrimPct.coerceIn(0, 22)
        if (clampedManual > 0) {
            val curW = right - left
            val curH = bottom - top
            val insetX = ((curW * clampedManual) / 100f).roundToInt().coerceAtMost(curW / 3)
            val insetY = ((curH * clampedManual) / 100f).roundToInt().coerceAtMost(curH / 3)
            left = (left + insetX).coerceAtMost(right - 20)
            top = (top + insetY).coerceAtMost(bottom - 20)
            right = (right - insetX).coerceAtLeast(left + 20)
            bottom = (bottom - insetY).coerceAtLeast(top + 20)
        }

        return Rect(left, top, right, bottom)
    }

    private fun renderTrimmedPageJpeg(
        renderer: PdfRenderer,
        pageIndex: Int,
        config: PdfBookletTrimConfig
    ): Triple<ByteArray, Float, Int> {
        renderer.openPage(pageIndex).use { page ->
            val srcW = page.width.toFloat().coerceAtLeast(1f)
            val srcH = page.height.toFloat().coerceAtLeast(1f)
            val scale = RENDER_MAX_DIM_PX.toFloat() / max(srcW, srcH)
            val bmpW = (srcW * scale).toInt().coerceIn(320, RENDER_MAX_DIM_PX)
            val bmpH = (srcH * scale).toInt().coerceIn(320, RENDER_MAX_DIM_PX)

            val fullBmp = Bitmap.createBitmap(bmpW, bmpH, Bitmap.Config.ARGB_8888)
            var croppedBmp: Bitmap? = null
            try {
                fullBmp.eraseColor(Color.WHITE)
                page.render(fullBmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_PRINT)

                val trimRect = computeTrimmedRect(
                    bitmap = fullBmp,
                    autoTrimWhite = config.autoTrimWhiteMargins,
                    manualTrimPct = config.manualTrimPercent,
                    extraPadPct = config.extraPadPercent
                )
                val cropW = trimRect.width().coerceAtLeast(20)
                val cropH = trimRect.height().coerceAtLeast(20)
                val areaSavedPct = (100f - ((cropW.toFloat() * cropH.toFloat()) / (bmpW.toFloat() * bmpH.toFloat())) * 100f)
                    .roundToInt()
                    .coerceIn(0, 90)

                val targetBmp = if (trimRect.left == 0 && trimRect.top == 0 && cropW == bmpW && cropH == bmpH) {
                    fullBmp
                } else {
                    Bitmap.createBitmap(fullBmp, trimRect.left, trimRect.top, cropW, cropH).also {
                        fullBmp.recycle()
                    }
                }
                croppedBmp = targetBmp

                val aspect = targetBmp.width.toFloat() / targetBmp.height.toFloat().coerceAtLeast(1f)
                val jpegBytes = ByteArrayOutputStream().use { baos ->
                    targetBmp.compress(Bitmap.CompressFormat.JPEG, 90, baos)
                    baos.toByteArray()
                }
                return Triple(jpegBytes, aspect, areaSavedPct)
            } finally {
                if (!fullBmp.isRecycled) fullBmp.recycle()
                val cb = croppedBmp
                if (cb != null && !cb.isRecycled) cb.recycle()
            }
        }
    }

    fun generateBookletOrTrimPdf(
        context: Context,
        sourcePdfPath: String,
        baseName: String,
        config: PdfBookletTrimConfig
    ): PdfBookletOutputResult {
        val sourceFile = File(sourcePdfPath)
        if (!sourceFile.exists() || sourceFile.length() == 0L) {
            return PdfBookletOutputResult.Error("Kaynak PDF bulunamadı. Lütfen yeniden seçin.")
        }

        val safeBase = ExternalPdfSplitterHelper.sanitizeName(baseName, "Belge")
        val suffix = if (config.printOrder == PdfBookletPrintOrder.TRIM_ONLY_SINGLE) "Kirpilmis" else "Kitapcik"
        val outFile = File(
            DocumentImageProcessor.getExportDir(context),
            "${safeBase}_${suffix}_${System.currentTimeMillis()}.pdf"
        )

        return try {
            PDFBoxResourceLoader.init(context.applicationContext)
            val pfd = ParcelFileDescriptor.open(sourceFile, ParcelFileDescriptor.MODE_READ_ONLY)
            var totalSourcePages = 0
            var outputPagesCount = 0
            var physicalSheetsCount = 0
            var savedPctSum = 0
            var renderedSamples = 0

            PDDocument().use { dstDoc ->
                val font = context.resources.openRawResource(R.font.inter).use { fontStream ->
                    PDType0Font.load(dstDoc, fontStream)
                }

                pfd.use { descriptor ->
                    PdfRenderer(descriptor).use { renderer ->
                        totalSourcePages = renderer.pageCount.coerceAtMost(MAX_PAGES)
                        if (totalSourcePages <= 0) {
                            return PdfBookletOutputResult.Error("PDF içinde sayfa bulunamadı.")
                        }

                        val (sheets, outPages) = calculateSheetMetrics(totalSourcePages, config.printOrder)
                        physicalSheetsCount = sheets
                        outputPagesCount = outPages

                        if (config.printOrder == PdfBookletPrintOrder.TRIM_ONLY_SINGLE) {
                            val pageRect = PDRectangle(A4_PORTRAIT_W, A4_PORTRAIT_H)
                            val margin = 14f
                            val footerReserve = if (config.includePageNumbers) 16f else 0f
                            val maxDrawW = pageRect.width - margin * 2f
                            val maxDrawH = pageRect.height - margin * 2f - footerReserve

                            for (i in 0 until totalSourcePages) {
                                val (jpegBytes, aspect, savedPct) = renderTrimmedPageJpeg(renderer, i, config)
                                savedPctSum += savedPct
                                renderedSamples++

                                val pdPage = PDPage(pageRect)
                                dstDoc.addPage(pdPage)

                                PDPageContentStream(dstDoc, pdPage).use { cs ->
                                    val fitW: Float
                                    val fitH: Float
                                    if (maxDrawW / maxDrawH > aspect) {
                                        fitH = maxDrawH
                                        fitW = fitH * aspect
                                    } else {
                                        fitW = maxDrawW
                                        fitH = fitW / aspect.coerceAtLeast(0.1f)
                                    }
                                    val drawX = (pageRect.width - fitW) / 2f
                                    val drawY = margin + footerReserve + (maxDrawH - fitH) / 2f
                                    val pdImg = JPEGFactory.createFromByteArray(dstDoc, jpegBytes)
                                    cs.drawImage(pdImg, drawX, drawY, fitW, fitH)

                                    if (config.includePageNumbers) {
                                        val label = "${i + 1} / $totalSourcePages"
                                        val tw = runCatching { font.getStringWidth(label) / 1000f * 8.5f }.getOrDefault(36f)
                                        cs.beginText()
                                        cs.setFont(font, 8.5f)
                                        cs.setNonStrokingColor(100 / 255f, 116 / 255f, 139 / 255f)
                                        cs.newLineAtOffset((pageRect.width - tw) / 2f, 10f)
                                        cs.showText(label)
                                        cs.endText()
                                    }
                                }
                            }
                        } else {
                            // Landscape A4 duplex booklet spreads (2 trimmed pages side by side)
                            val sheetRect = PDRectangle(A4_PORTRAIT_H, A4_PORTRAIT_W)
                            val spreads = computeBookletSpreads(totalSourcePages, config.printOrder, config.bindingEdge)
                            val outerMargin = 14f
                            val centerGutter = 18f
                            val footerReserve = if (config.includePageNumbers) 15f else 0f
                            val cellW = (sheetRect.width - outerMargin * 2f - centerGutter) / 2f
                            val cellH = sheetRect.height - outerMargin * 2f - footerReserve
                            val leftCellX = outerMargin
                            val rightCellX = outerMargin + cellW + centerGutter
                            val cellBottomY = outerMargin + footerReserve

                            for (spread in spreads) {
                                val pdPage = PDPage(sheetRect)
                                dstDoc.addPage(pdPage)

                                PDPageContentStream(dstDoc, pdPage).use { cs ->
                                    if (config.drawFoldGuide) {
                                        cs.saveGraphicsState()
                                        cs.setStrokingColor(148 / 255f, 163 / 255f, 184 / 255f)
                                        cs.setLineWidth(0.75f)
                                        cs.setLineDashPattern(floatArrayOf(5f, 4f), 0f)
                                        val midX = sheetRect.width / 2f
                                        cs.moveTo(midX, outerMargin)
                                        cs.lineTo(midX, sheetRect.height - outerMargin)
                                        cs.stroke()
                                        cs.setLineDashPattern(floatArrayOf(), 0f)
                                        cs.restoreGraphicsState()
                                    }

                                    fun drawSlot(zeroIdx: Int?, slotX: Float) {
                                        if (zeroIdx == null) return
                                        val (jpegBytes, aspect, savedPct) = renderTrimmedPageJpeg(renderer, zeroIdx, config)
                                        savedPctSum += savedPct
                                        renderedSamples++

                                        val fitW: Float
                                        val fitH: Float
                                        if (cellW / cellH > aspect) {
                                            fitH = cellH
                                            fitW = fitH * aspect
                                        } else {
                                            fitW = cellW
                                            fitH = fitW / aspect.coerceAtLeast(0.1f)
                                        }
                                        val drawX = slotX + (cellW - fitW) / 2f
                                        val drawY = cellBottomY + (cellH - fitH) / 2f
                                        val pdImg = JPEGFactory.createFromByteArray(dstDoc, jpegBytes)
                                        cs.drawImage(pdImg, drawX, drawY, fitW, fitH)

                                        if (config.includePageNumbers) {
                                            val pageTag = "${zeroIdx + 1}"
                                            val tw = runCatching { font.getStringWidth(pageTag) / 1000f * 8f }.getOrDefault(14f)
                                            cs.beginText()
                                            cs.setFont(font, 8f)
                                            cs.setNonStrokingColor(100 / 255f, 116 / 255f, 139 / 255f)
                                            cs.newLineAtOffset(slotX + (cellW - tw) / 2f, 9f)
                                            cs.showText(pageTag)
                                            cs.endText()
                                        }
                                    }

                                    drawSlot(spread.leftPageZeroBased, leftCellX)
                                    drawSlot(spread.rightPageZeroBased, rightCellX)

                                    if (config.includePageNumbers) {
                                        val sideLabel = if (spread.isFront) "Ön" else "Arka"
                                        val sheetLabel = "Yaprak ${spread.sheetIndex + 1}/$physicalSheetsCount • $sideLabel"
                                        val tw = runCatching { font.getStringWidth(sheetLabel) / 1000f * 7.5f }.getOrDefault(80f)
                                        cs.beginText()
                                        cs.setFont(font, 7.5f)
                                        cs.setNonStrokingColor(148 / 255f, 163 / 255f, 184 / 255f)
                                        cs.newLineAtOffset((sheetRect.width - tw) / 2f, 9f)
                                        cs.showText(sheetLabel)
                                        cs.endText()
                                    }
                                }
                            }
                        }
                    }
                }

                dstDoc.save(outFile)
            }

            val avgTrimPct = if (renderedSamples > 0) (savedPctSum / renderedSamples).coerceIn(0, 90) else 0
            PdfBookletOutputResult.Success(
                outputFile = outFile,
                sourcePageCount = totalSourcePages,
                outputPageCount = outputPagesCount,
                physicalSheets = physicalSheetsCount,
                trimmedAveragePercent = avgTrimPct,
                sizeBytes = outFile.length()
            )
        } catch (e: OutOfMemoryError) {
            Log.e(TAG, "generateBookletOrTrimPdf OOM", e)
            CrashGuard.recordException(context, "PDF Kitapçık Bellek Sınırı", e)
            outFile.delete()
            PdfBookletOutputResult.Error("Cihaz belleği bu PDF için yetersiz kaldı. Daha az sayfalı bir dosya deneyin.")
        } catch (e: SecurityException) {
            outFile.delete()
            PdfBookletOutputResult.Error("Bu PDF şifre korumalı görünüyor. Önce şifresini kaldırın.")
        } catch (e: Exception) {
            Log.e(TAG, "generateBookletOrTrimPdf failed", e)
            CrashGuard.recordException(context, "PDF Kitapçık Oluşturma", e)
            outFile.delete()
            PdfBookletOutputResult.Error("Kitapçık & kenar kırpma işlemi başarısız: ${e.localizedMessage ?: "Bilinmeyen hata"}")
        }
    }
}
