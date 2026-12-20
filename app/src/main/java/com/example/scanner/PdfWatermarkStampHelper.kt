package com.example.scanner

import android.content.Context
import android.net.Uri
import android.util.Log
import com.example.R
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.PDPageContentStream
import com.tom_roush.pdfbox.pdmodel.font.PDType0Font
import com.tom_roush.pdfbox.pdmodel.graphics.state.PDExtendedGraphicsState
import com.tom_roush.pdfbox.util.Matrix
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

sealed interface PdfWatermarkLoadResult {
    data class Success(
        val tempPdfPath: String,
        val displayName: String,
        val pageCount: Int,
        val sizeBytes: Long
    ) : PdfWatermarkLoadResult

    data class Error(val message: String) : PdfWatermarkLoadResult
}

sealed interface PdfWatermarkOutputResult {
    data class Success(
        val outputFile: File,
        val pageCount: Int,
        val sizeBytes: Long
    ) : PdfWatermarkOutputResult

    data class Error(val message: String) : PdfWatermarkOutputResult
}

object PdfWatermarkStampHelper {

    private const val TAG = "PdfWatermarkStamp"

    private fun workDir(context: Context): File {
        val dir = File(context.cacheDir, "pdf_watermark")
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    fun loadPdf(context: Context, uri: Uri): PdfWatermarkLoadResult {
        PDFBoxResourceLoader.init(context.applicationContext)
        val displayName = PdfSecurityHelper.resolveDisplayName(context, uri)
        val tempFile = File(workDir(context), "wm_src_${UUID.randomUUID().toString().take(8)}.pdf")
        return try {
            val stream = context.contentResolver.openInputStream(uri)
                ?: return PdfWatermarkLoadResult.Error("Seçilen PDF dosyası açılamadı.")
            stream.use { input ->
                FileOutputStream(tempFile).use { output -> input.copyTo(output) }
            }
            val (isEncrypted, pageCount) = PDDocument.load(tempFile).use { doc ->
                doc.isEncrypted to doc.numberOfPages
            }
            if (isEncrypted) {
                tempFile.delete()
                return PdfWatermarkLoadResult.Error("Bu PDF şifre korumalı. Önce şifresini kaldırın.")
            }
            if (pageCount <= 0) {
                tempFile.delete()
                return PdfWatermarkLoadResult.Error("Bu PDF dosyasında sayfa bulunamadı.")
            }
            PdfWatermarkLoadResult.Success(
                tempPdfPath = tempFile.absolutePath,
                displayName = displayName,
                pageCount = pageCount,
                sizeBytes = tempFile.length()
            )
        } catch (e: Exception) {
            Log.e(TAG, "loadPdf failed", e)
            tempFile.delete()
            PdfWatermarkLoadResult.Error("PDF okunamadı. Geçerli bir PDF seçin.")
        }
    }

    fun applyWatermarkAndStamps(
        context: Context,
        sourcePdfPath: String,
        baseName: String,
        config: PdfWatermarkStampConfig
    ): PdfWatermarkOutputResult {
        val src = File(sourcePdfPath)
        if (!src.exists() || src.length() == 0L) {
            return PdfWatermarkOutputResult.Error("Kaynak PDF dosyası bulunamadı.")
        }
        PDFBoxResourceLoader.init(context.applicationContext)
        val safeBase = baseName
            .removeSuffix(".pdf")
            .removeSuffix(".PDF")
            .replace(Regex("[^a-zA-Z0-9çğıöşüÇĞİÖŞÜ _-]"), "_")
            .trim()
            .take(36)
            .ifBlank { "Damgali_Belge" }
        val outFile = File(
            DocumentImageProcessor.getExportDir(context),
            "${safeBase}_Damgali_${System.currentTimeMillis()}.pdf"
        )

        return try {
            val todayStr = SimpleDateFormat("dd.MM.yyyy", Locale("tr", "TR")).format(Date())
            val colorInt = config.watermarkColorArgb.toInt()
            val r = (colorInt shr 16) and 0xFF
            val g = (colorInt shr 8) and 0xFF
            val b = colorInt and 0xFF

            val pageCount = PDDocument.load(src).use { doc ->
                val total = doc.numberOfPages
                val font = context.resources.openRawResource(R.font.inter).use { fontStream ->
                    PDType0Font.load(doc, fontStream)
                }

                for (pageIdx in 0 until total) {
                    val page = doc.getPage(pageIdx)
                    val box = page.cropBox ?: page.mediaBox
                    val boxX = box.lowerLeftX
                    val boxY = box.lowerLeftY
                    val pageW = box.width.coerceAtLeast(100f)
                    val pageH = box.height.coerceAtLeast(100f)

                    PDPageContentStream(
                        doc,
                        page,
                        PDPageContentStream.AppendMode.APPEND,
                        true,
                        true
                    ).use { cs ->
                        // 1. Diagonal Watermark
                        val wmSafe = filterEncodable(font, config.watermarkText.trim())
                        if (wmSafe.isNotEmpty()) {
                            val gs = PDExtendedGraphicsState().apply {
                                nonStrokingAlphaConstant = config.watermarkOpacity.coerceIn(0.10f, 0.75f)
                            }
                            cs.saveGraphicsState()
                            cs.setGraphicsStateParameters(gs)
                            cs.setNonStrokingColor(r, g, b)

                            var fontSize = (minOf(pageW, pageH) * 0.11f).coerceIn(28f, 68f)
                            val maxDiagWidth = pageW * 0.85f
                            var textW = runCatching { font.getStringWidth(wmSafe) / 1000f * fontSize }
                                .getOrDefault(maxDiagWidth * 0.5f)
                            if (textW > maxDiagWidth && textW > 1f) {
                                fontSize *= (maxDiagWidth / textW)
                                textW = maxDiagWidth
                            }

                            val cx = boxX + pageW / 2f
                            val cy = boxY + pageH / 2f
                            val angleRad = Math.toRadians(36.0)
                            val offsetX = (-textW / 2f)
                            val offsetY = (-fontSize * 0.3f)
                            val cos = kotlin.math.cos(angleRad).toFloat()
                            val sin = kotlin.math.sin(angleRad).toFloat()
                            val drawX = cx + offsetX * cos - offsetY * sin
                            val drawY = cy + offsetX * sin + offsetY * cos

                            cs.beginText()
                            cs.setFont(font, fontSize)
                            cs.setTextMatrix(Matrix.getRotateInstance(angleRad, drawX, drawY))
                            cs.showText(wmSafe)
                            cs.endText()
                            cs.restoreGraphicsState()
                        }

                        // 2. Top-Right Stamp Badge
                        if (config.includeStampBadge && config.stampText.isNotBlank()) {
                            val stampTitle = filterEncodable(font, config.stampText.trim().uppercase(Locale("tr", "TR")))
                            if (stampTitle.isNotEmpty()) {
                                val badgeGs = PDExtendedGraphicsState().apply {
                                    nonStrokingAlphaConstant = 0.88f
                                    strokingAlphaConstant = 0.88f
                                }
                                cs.saveGraphicsState()
                                cs.setGraphicsStateParameters(badgeGs)
                                cs.setStrokingColor(r, g, b)
                                cs.setNonStrokingColor(r, g, b)
                                cs.setLineWidth(1.4f)

                                val titleSize = 10f
                                val dateSize = 8f
                                val titleW = runCatching { font.getStringWidth(stampTitle) / 1000f * titleSize }
                                    .getOrDefault(80f)
                                val dateW = if (config.includeDateInStamp) {
                                    runCatching { font.getStringWidth(todayStr) / 1000f * dateSize }.getOrDefault(48f)
                                } else 0f
                                val padX = 10f
                                val rectW = maxOf(titleW, dateW) + padX * 2f
                                val rectH = if (config.includeDateInStamp) 32f else 22f
                                val rectX = boxX + pageW - rectW - 22f
                                val rectY = boxY + pageH - rectH - 18f

                                cs.addRect(rectX, rectY, rectW, rectH)
                                cs.stroke()

                                cs.beginText()
                                cs.setFont(font, titleSize)
                                val tx = rectX + (rectW - titleW) / 2f
                                val ty = if (config.includeDateInStamp) rectY + rectH - 13f else rectY + 7f
                                cs.newLineAtOffset(tx, ty)
                                cs.showText(stampTitle)
                                cs.endText()

                                if (config.includeDateInStamp) {
                                    cs.beginText()
                                    cs.setFont(font, dateSize)
                                    val dx = rectX + (rectW - dateW) / 2f
                                    val dy = rectY + 6f
                                    cs.newLineAtOffset(dx, dy)
                                    cs.showText(todayStr)
                                    cs.endText()
                                }
                                cs.restoreGraphicsState()
                            }
                        }

                        // 3. Page Numbers / Bates Stamp
                        if (config.includePageNumbers) {
                            val batesRaw = config.batesPrefix.trim()
                            val labelRaw = if (batesRaw.isNotEmpty()) {
                                "${batesRaw}-${String.format(Locale.US, "%04d", pageIdx + 1)}"
                            } else {
                                "Sayfa ${pageIdx + 1} / $total"
                            }
                            val label = filterEncodable(font, labelRaw)
                            if (label.isNotEmpty()) {
                                val numGs = PDExtendedGraphicsState().apply {
                                    nonStrokingAlphaConstant = 0.85f
                                }
                                cs.saveGraphicsState()
                                cs.setGraphicsStateParameters(numGs)
                                cs.setNonStrokingColor(45, 55, 72)

                                val numSize = 9.5f
                                val textW = runCatching { font.getStringWidth(label) / 1000f * numSize }
                                    .getOrDefault(54f)
                                val drawX = when (config.pageNumPosition) {
                                    PdfBatesPosition.BOTTOM_CENTER -> boxX + (pageW - textW) / 2f
                                    PdfBatesPosition.BOTTOM_RIGHT -> boxX + pageW - textW - 22f
                                    PdfBatesPosition.TOP_RIGHT -> {
                                        if (config.includeStampBadge && config.stampText.isNotBlank()) {
                                            boxX + 22f
                                        } else {
                                            boxX + pageW - textW - 22f
                                        }
                                    }
                                }
                                val drawY = when (config.pageNumPosition) {
                                    PdfBatesPosition.BOTTOM_CENTER,
                                    PdfBatesPosition.BOTTOM_RIGHT -> boxY + 14f
                                    PdfBatesPosition.TOP_RIGHT -> boxY + pageH - 22f
                                }

                                cs.beginText()
                                cs.setFont(font, numSize)
                                cs.newLineAtOffset(drawX, drawY)
                                cs.showText(label)
                                cs.endText()
                                cs.restoreGraphicsState()
                            }
                        }
                    }
                }
                doc.save(outFile)
                total
            }

            PdfWatermarkOutputResult.Success(
                outputFile = outFile,
                pageCount = pageCount,
                sizeBytes = outFile.length()
            )
        } catch (e: Exception) {
            Log.e(TAG, "applyWatermarkAndStamps failed", e)
            outFile.delete()
            PdfWatermarkOutputResult.Error("Filigran uygulanamadı: ${e.localizedMessage ?: "Bilinmeyen hata"}")
        }
    }

    private fun filterEncodable(font: PDType0Font, raw: String): String {
        val collapsed = raw.replace(Regex("\\s+"), " ").trim()
        if (collapsed.isEmpty()) return ""
        val quickOk = runCatching {
            font.encode(collapsed)
            true
        }.getOrDefault(false)
        if (quickOk) return collapsed

        val sb = StringBuilder(collapsed.length)
        for (ch in collapsed) {
            val ok = runCatching {
                font.encode(ch.toString())
                true
            }.getOrDefault(false)
            sb.append(if (ok) ch else ' ')
        }
        return sb.toString().trim()
    }
}
