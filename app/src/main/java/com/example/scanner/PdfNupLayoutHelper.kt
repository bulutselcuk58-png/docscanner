package com.example.scanner

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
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
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.min

sealed interface PdfNupLoadResult {
    data class Success(
        val tempSourcePath: String,
        val displayName: String,
        val pageCount: Int,
        val sizeBytes: Long,
        val sourceMostlyLandscape: Boolean
    ) : PdfNupLoadResult

    data class Error(val message: String) : PdfNupLoadResult
}

sealed interface PdfNupOutputResult {
    data class Success(
        val outputFile: File,
        val sourcePageCount: Int,
        val sheetCount: Int,
        val sizeBytes: Long
    ) : PdfNupOutputResult

    data class Error(val message: String) : PdfNupOutputResult
}

object PdfNupLayoutHelper {

    private const val TAG = "PdfNupLayoutHelper"
    private const val MAX_PAGES = 120
    private const val A4_W = 595.28f
    private const val A4_H = 841.89f
    private const val RENDER_MAX_CELL_PX = 1400

    private fun workDir(context: Context): File {
        val dir = File(context.cacheDir, "pdf_nup")
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    fun inspectPdfUri(context: Context, uri: Uri): PdfNupLoadResult {
        val displayName = PdfSecurityHelper.resolveDisplayName(context, uri)
        val tempFile = File(workDir(context), "nup_src_${UUID.randomUUID().toString().take(8)}.pdf")
        return try {
            val stream = context.contentResolver.openInputStream(uri)
                ?: return PdfNupLoadResult.Error("Seçilen PDF dosyası açılamadı.")
            stream.use { input ->
                FileOutputStream(tempFile).use { output -> input.copyTo(output) }
            }
            inspectTempFile(tempFile, displayName)
        } catch (e: SecurityException) {
            tempFile.delete()
            PdfNupLoadResult.Error("Bu PDF şifre korumalı görünüyor. Önce şifresini kaldırın.")
        } catch (e: Exception) {
            Log.e(TAG, "inspectPdfUri failed", e)
            CrashGuard.recordException(context, "Çoklu Sayfa PDF İnceleme", e)
            tempFile.delete()
            PdfNupLoadResult.Error("PDF okunamadı. Geçerli bir PDF dosyası seçin.")
        }
    }

    fun inspectPdfFile(context: Context, sourceFile: File, displayName: String): PdfNupLoadResult {
        val tempFile = File(workDir(context), "nup_src_${UUID.randomUUID().toString().take(8)}.pdf")
        return try {
            sourceFile.inputStream().use { input ->
                FileOutputStream(tempFile).use { output -> input.copyTo(output) }
            }
            inspectTempFile(tempFile, displayName)
        } catch (e: Exception) {
            Log.e(TAG, "inspectPdfFile failed", e)
            CrashGuard.recordException(context, "Çoklu Sayfa PDF Hazırlama", e)
            tempFile.delete()
            PdfNupLoadResult.Error("Belge PDF olarak hazırlanamadı.")
        }
    }

    private fun inspectTempFile(tempFile: File, displayName: String): PdfNupLoadResult {
        val sizeBytes = tempFile.length()
        if (sizeBytes <= 0L) {
            tempFile.delete()
            return PdfNupLoadResult.Error("PDF dosyası boş görünüyor.")
        }
        val pfd = ParcelFileDescriptor.open(tempFile, ParcelFileDescriptor.MODE_READ_ONLY)
        var totalPages = 0
        var landscapeCount = 0
        pfd.use { descriptor ->
            PdfRenderer(descriptor).use { renderer ->
                totalPages = renderer.pageCount
                if (totalPages <= 0) {
                    tempFile.delete()
                    return PdfNupLoadResult.Error("PDF içinde sayfa bulunamadı.")
                }
                val sampleCount = min(totalPages, 12)
                for (i in 0 until sampleCount) {
                    renderer.openPage(i).use { page ->
                        if (page.width > page.height * 1.05f) landscapeCount++
                    }
                }
            }
        }
        return PdfNupLoadResult.Success(
            tempSourcePath = tempFile.absolutePath,
            displayName = displayName,
            pageCount = totalPages,
            sizeBytes = sizeBytes,
            sourceMostlyLandscape = landscapeCount > (min(totalPages, 12) / 2)
        )
    }

    fun resolveSheetIsLandscape(config: PdfNupConfig, sourceMostlyLandscape: Boolean): Boolean {
        return when (config.orientation) {
            PdfNupOrientation.PORTRAIT -> false
            PdfNupOrientation.LANDSCAPE -> true
            PdfNupOrientation.AUTO -> when (config.grid) {
                PdfNupGrid.TWO_UP -> !sourceMostlyLandscape
                PdfNupGrid.FOUR_UP -> sourceMostlyLandscape
                PdfNupGrid.SIX_UP -> sourceMostlyLandscape
            }
        }
    }

    fun resolveGridDimensions(config: PdfNupConfig, sheetIsLandscape: Boolean): Pair<Int, Int> {
        return if (sheetIsLandscape) {
            config.grid.columnsLandscape to config.grid.rowsLandscape
        } else {
            config.grid.columnsPortrait to config.grid.rowsPortrait
        }
    }

    fun calculateSheetCount(pageCount: Int, grid: PdfNupGrid): Int {
        if (pageCount <= 0) return 0
        return ceil(pageCount.toDouble() / grid.pagesPerSheet.toDouble()).toInt().coerceAtLeast(1)
    }

    fun generateNupPdf(
        context: Context,
        sourcePdfPath: String,
        baseName: String,
        config: PdfNupConfig,
        sourceMostlyLandscape: Boolean
    ): PdfNupOutputResult {
        val sourceFile = File(sourcePdfPath)
        if (!sourceFile.exists() || sourceFile.length() == 0L) {
            return PdfNupOutputResult.Error("Kaynak PDF bulunamadı. Lütfen yeniden seçin.")
        }

        val safeBase = ExternalPdfSplitterHelper.sanitizeName(baseName, "Coklu_Sayfa_A4")
        val outFile = File(
            DocumentImageProcessor.getExportDir(context),
            "${safeBase}_${config.grid.pagesPerSheet}li_A4_${System.currentTimeMillis()}.pdf"
        )

        val sheetIsLandscape = resolveSheetIsLandscape(config, sourceMostlyLandscape)
        val (cols, rows) = resolveGridDimensions(config, sheetIsLandscape)
        val perSheet = cols * rows
        val sheetRect = if (sheetIsLandscape) PDRectangle(A4_H, A4_W) else PDRectangle(A4_W, A4_H)

        return try {
            PDFBoxResourceLoader.init(context.applicationContext)
            val pfd = ParcelFileDescriptor.open(sourceFile, ParcelFileDescriptor.MODE_READ_ONLY)
            var totalSourcePages = 0
            var totalSheets = 0

            PDDocument().use { dstDoc ->
                val font = context.resources.openRawResource(R.font.inter).use { fontStream ->
                    PDType0Font.load(dstDoc, fontStream)
                }

                pfd.use { descriptor ->
                    PdfRenderer(descriptor).use { renderer ->
                        totalSourcePages = renderer.pageCount.coerceAtMost(MAX_PAGES)
                        if (totalSourcePages <= 0) {
                            return PdfNupOutputResult.Error("PDF içinde sayfa bulunamadı.")
                        }

                        totalSheets = ceil(totalSourcePages.toDouble() / perSheet.toDouble()).toInt().coerceAtLeast(1)
                        val margin = config.marginPt.coerceIn(8f, 36f)
                        val gap = config.cellGapPt.coerceIn(4f, 24f)
                        val footerReserve = 16f
                        val usableW = (sheetRect.width - margin * 2f).coerceAtLeast(100f)
                        val usableH = (sheetRect.height - margin * 2f - footerReserve).coerceAtLeast(100f)
                        val cellW = (usableW - gap * (cols - 1)) / cols
                        val cellH = (usableH - gap * (rows - 1)) / rows
                        val gridTopY = sheetRect.height - margin

                        for (sheetIdx in 0 until totalSheets) {
                            val pdPage = PDPage(sheetRect)
                            dstDoc.addPage(pdPage)

                            PDPageContentStream(dstDoc, pdPage).use { cs ->
                                if (config.drawCutGuides) {
                                    cs.saveGraphicsState()
                                    cs.setStrokingColor(150 / 255f, 158 / 255f, 170 / 255f)
                                    cs.setLineWidth(0.6f)
                                    cs.setLineDashPattern(floatArrayOf(4f, 4f), 0f)
                                    for (c in 1 until cols) {
                                        val guideX = margin + c * cellW + (c - 0.5f) * gap
                                        cs.moveTo(guideX, margin + footerReserve)
                                        cs.lineTo(guideX, sheetRect.height - margin)
                                        cs.stroke()
                                    }
                                    for (r in 1 until rows) {
                                        val guideY = gridTopY - r * cellH - (r - 0.5f) * gap
                                        cs.moveTo(margin, guideY)
                                        cs.lineTo(sheetRect.width - margin, guideY)
                                        cs.stroke()
                                    }
                                    cs.setLineDashPattern(floatArrayOf(), 0f)
                                    cs.restoreGraphicsState()
                                }

                                val startPage = sheetIdx * perSheet
                                val endPage = min(startPage + perSheet, totalSourcePages)
                                for (localIdx in 0 until (endPage - startPage)) {
                                    val srcIndex = startPage + localIdx
                                    val r = localIdx / cols
                                    val c = localIdx % cols
                                    val cellLeftX = margin + c * (cellW + gap)
                                    val cellBottomY = gridTopY - (r + 1) * cellH - r * gap

                                    renderer.openPage(srcIndex).use { page ->
                                        val srcW = page.width.toFloat().coerceAtLeast(1f)
                                        val srcH = page.height.toFloat().coerceAtLeast(1f)
                                        val renderScale = RENDER_MAX_CELL_PX.toFloat() / max(srcW, srcH)
                                        val bmpW = (srcW * renderScale).toInt().coerceIn(280, RENDER_MAX_CELL_PX)
                                        val bmpH = (srcH * renderScale).toInt().coerceIn(280, RENDER_MAX_CELL_PX)

                                        val bmp = Bitmap.createBitmap(bmpW, bmpH, Bitmap.Config.ARGB_8888)
                                        val jpegBytes = try {
                                            bmp.eraseColor(Color.WHITE)
                                            page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_PRINT)
                                            ByteArrayOutputStream().use { baos ->
                                                bmp.compress(Bitmap.CompressFormat.JPEG, 88, baos)
                                                baos.toByteArray()
                                            }
                                        } finally {
                                            if (!bmp.isRecycled) bmp.recycle()
                                        }

                                        val innerPad = if (config.drawCellBorders) 4f else 0f
                                        val targetW = (cellW - innerPad * 2f).coerceAtLeast(40f)
                                        val targetH = (cellH - innerPad * 2f).coerceAtLeast(40f)
                                        val fitScale = min(targetW / srcW, targetH / srcH)
                                        val drawW = srcW * fitScale
                                        val drawH = srcH * fitScale
                                        val drawX = cellLeftX + (cellW - drawW) / 2f
                                        val drawY = cellBottomY + (cellH - drawH) / 2f

                                        val pdImage = JPEGFactory.createFromByteArray(dstDoc, jpegBytes)
                                        cs.drawImage(pdImage, drawX, drawY, drawW, drawH)
                                    }

                                    if (config.drawCellBorders) {
                                        cs.saveGraphicsState()
                                        cs.setStrokingColor(203 / 255f, 213 / 255f, 225 / 255f)
                                        cs.setLineWidth(0.75f)
                                        cs.addRect(cellLeftX, cellBottomY, cellW, cellH)
                                        cs.stroke()
                                        cs.restoreGraphicsState()
                                    }

                                    if (config.includeCellPageNumbers) {
                                        val badge = "S.${srcIndex + 1}"
                                        cs.beginText()
                                        cs.setFont(font, 7.5f)
                                        cs.setNonStrokingColor(100 / 255f, 116 / 255f, 139 / 255f)
                                        cs.newLineAtOffset(cellLeftX + 5f, cellBottomY + 5f)
                                        cs.showText(badge)
                                        cs.endText()
                                    }
                                }

                                val footerText = "A4 Yaprak ${sheetIdx + 1} / $totalSheets • ${config.grid.shortLabel} Dizim ($totalSourcePages sayfa)"
                                val tw = runCatching { font.getStringWidth(footerText) / 1000f * 8.5f }.getOrDefault(120f)
                                cs.beginText()
                                cs.setFont(font, 8.5f)
                                cs.setNonStrokingColor(100 / 255f, 116 / 255f, 139 / 255f)
                                cs.newLineAtOffset((sheetRect.width - tw) / 2f, 10f)
                                cs.showText(footerText)
                                cs.endText()
                            }
                        }
                    }
                }
                dstDoc.save(outFile)
            }

            PdfNupOutputResult.Success(
                outputFile = outFile,
                sourcePageCount = totalSourcePages,
                sheetCount = totalSheets,
                sizeBytes = outFile.length()
            )
        } catch (e: SecurityException) {
            outFile.delete()
            PdfNupOutputResult.Error("Bu PDF şifre korumalı görünüyor. Önce şifresini kaldırın.")
        } catch (oom: OutOfMemoryError) {
            Log.e(TAG, "generateNupPdf OOM", oom)
            CrashGuard.recordException(context, "Çoklu Sayfa PDF Oluşturma OOM", oom)
            outFile.delete()
            PdfNupOutputResult.Error("Bellek yetersizliği nedeniyle çoklu sayfa PDF oluşturulamadı.")
        } catch (e: Exception) {
            Log.e(TAG, "generateNupPdf failed", e)
            CrashGuard.recordException(context, "Çoklu Sayfa PDF Oluşturma", e)
            outFile.delete()
            PdfNupOutputResult.Error("Çoklu sayfa PDF dizimi başarısız: ${e.localizedMessage ?: "Bilinmeyen hata"}")
        }
    }
}
