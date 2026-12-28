package com.example.scanner

import android.content.Context
import android.net.Uri
import android.util.Log
import com.example.core.CrashGuard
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

    fun resolveDynamicTokens(
        template: String,
        pageNumber: Int,
        totalPages: Int,
        fileName: String = "",
        now: Date = Date()
    ): String {
        val tr = Locale.forLanguageTag("tr-TR")
        val dateStr = SimpleDateFormat("dd.MM.yyyy", tr).format(now)
        val timeStr = SimpleDateFormat("HH:mm", tr).format(now)
        val cleanDoc = fileName.removeSuffix(".pdf").removeSuffix(".PDF").trim().ifBlank { "Belge" }
        return template
            .replace("{TARIH}", dateStr, ignoreCase = true)
            .replace("{SAAT}", timeStr, ignoreCase = true)
            .replace("{SAYFA}", pageNumber.toString(), ignoreCase = true)
            .replace("{TOPLAM}", totalPages.toString(), ignoreCase = true)
            .replace("{DOSYA}", cleanDoc, ignoreCase = true)
    }

    fun loadPdf(context: Context, uri: Uri): PdfWatermarkLoadResult {
        val displayName = PdfSecurityHelper.resolveDisplayName(context, uri)
        val tempFile = File(workDir(context), "wm_src_${UUID.randomUUID().toString().take(8)}.pdf")
        return try {
            PDFBoxResourceLoader.init(context.applicationContext)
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
        } catch (e: SecurityException) {
            tempFile.delete()
            PdfWatermarkLoadResult.Error("Bu PDF şifre korumalı veya erişilemiyor.")
        } catch (oom: OutOfMemoryError) {
            Log.e(TAG, "loadPdf OOM", oom)
            CrashGuard.recordException(context, "PDF Filigran Yükleme OOM", oom)
            tempFile.delete()
            PdfWatermarkLoadResult.Error("PDF dosyası bellek sınırı için çok büyük.")
        } catch (e: Exception) {
            Log.e(TAG, "loadPdf failed", e)
            CrashGuard.recordException(context, "PDF Filigran Yükleme", e)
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
        val safeBase = ExternalPdfSplitterHelper.sanitizeName(baseName, "Damgali_Belge")
        val outFile = File(
            DocumentImageProcessor.getExportDir(context),
            "${safeBase}_Damgali_${System.currentTimeMillis()}.pdf"
        )

        return try {
            PDFBoxResourceLoader.init(context.applicationContext)
            val now = Date()
            val tr = Locale.forLanguageTag("tr-TR")
            val todayStr = SimpleDateFormat("dd.MM.yyyy", tr).format(now)
            val stampDateLine = if (config.includeTimeInStamp) {
                SimpleDateFormat("dd.MM.yyyy HH:mm", tr).format(now)
            } else {
                todayStr
            }
            val colorInt = config.watermarkColorArgb.toInt()
            val r = (colorInt shr 16) and 0xFF
            val g = (colorInt shr 8) and 0xFF
            val b = colorInt and 0xFF
            val angleDeg = config.watermarkAngleDeg.coerceIn(0f, 65f)
            val angleRad = Math.toRadians(angleDeg.toDouble())
            val cos = kotlin.math.cos(angleRad).toFloat()
            val sin = kotlin.math.sin(angleRad).toFloat()

            val pageCount = PDDocument.load(src).use { doc ->
                val total = doc.numberOfPages
                val font = context.resources.openRawResource(R.font.inter).use { fontStream ->
                    PDType0Font.load(doc, fontStream)
                }

                for (pageIdx in 0 until total) {
                    val pageNum = pageIdx + 1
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
                        // 1. Dynamic Diagonal or Tiled Watermark
                        val resolvedWm = resolveDynamicTokens(
                            template = config.watermarkText.trim(),
                            pageNumber = pageNum,
                            totalPages = total,
                            fileName = baseName,
                            now = now
                        )
                        val wmSafe = filterEncodable(font, resolvedWm)
                        if (wmSafe.isNotEmpty()) {
                            val gs = PDExtendedGraphicsState().apply {
                                nonStrokingAlphaConstant = config.watermarkOpacity.coerceIn(0.10f, 0.75f)
                            }
                            cs.saveGraphicsState()
                            cs.setGraphicsStateParameters(gs)
                            cs.setNonStrokingColor(r / 255f, g / 255f, b / 255f)

                            if (config.repeatTiledWatermark) {
                                var fontSize = (minOf(pageW, pageH) * 0.048f).coerceIn(14f, 26f)
                                val maxTileW = pageW * 0.42f
                                var textW = runCatching { font.getStringWidth(wmSafe) / 1000f * fontSize }
                                    .getOrDefault(maxTileW * 0.5f)
                                if (textW > maxTileW && textW > 1f) {
                                    fontSize *= (maxTileW / textW)
                                    textW = maxTileW
                                }
                                val anchorsY = listOf(0.18f, 0.40f, 0.62f, 0.84f)
                                val anchorsX = listOf(0.26f, 0.74f)
                                cs.setFont(font, fontSize)
                                anchorsY.forEachIndexed { rowIdx, fy ->
                                    anchorsX.forEach { fx ->
                                        val shift = if (rowIdx % 2 == 0) 0f else 0.05f
                                        val cx = boxX + pageW * (fx + shift).coerceIn(0.15f, 0.88f)
                                        val cy = boxY + pageH * fy
                                        val offsetX = -textW / 2f
                                        val offsetY = -fontSize * 0.3f
                                        val drawX = cx + offsetX * cos - offsetY * sin
                                        val drawY = cy + offsetX * sin + offsetY * cos
                                        cs.beginText()
                                        cs.setTextMatrix(Matrix.getRotateInstance(angleRad, drawX, drawY))
                                        cs.showText(wmSafe)
                                        cs.endText()
                                    }
                                }
                            } else {
                                var fontSize = (minOf(pageW, pageH) * 0.105f).coerceIn(24f, 64f)
                                val maxDiagWidth = pageW * 0.86f
                                var textW = runCatching { font.getStringWidth(wmSafe) / 1000f * fontSize }
                                    .getOrDefault(maxDiagWidth * 0.5f)
                                if (textW > maxDiagWidth && textW > 1f) {
                                    fontSize *= (maxDiagWidth / textW)
                                    textW = maxDiagWidth
                                }

                                val cx = boxX + pageW / 2f
                                val cy = boxY + pageH / 2f
                                val offsetX = -textW / 2f
                                val offsetY = -fontSize * 0.3f
                                val drawX = cx + offsetX * cos - offsetY * sin
                                val drawY = cy + offsetX * sin + offsetY * cos

                                cs.beginText()
                                cs.setFont(font, fontSize)
                                cs.setTextMatrix(Matrix.getRotateInstance(angleRad, drawX, drawY))
                                cs.showText(wmSafe)
                                cs.endText()
                            }
                            cs.restoreGraphicsState()
                        }

                        // 2. Official Approval / Date Stamp Badge
                        if (config.includeStampBadge && config.stampText.isNotBlank()) {
                            val resolvedStamp = resolveDynamicTokens(
                                template = config.stampText.trim(),
                                pageNumber = pageNum,
                                totalPages = total,
                                fileName = baseName,
                                now = now
                            ).uppercase(tr)
                            val stampTitle = filterEncodable(font, resolvedStamp)
                            if (stampTitle.isNotEmpty()) {
                                val badgeGs = PDExtendedGraphicsState().apply {
                                    nonStrokingAlphaConstant = 0.90f
                                    strokingAlphaConstant = 0.90f
                                }
                                cs.saveGraphicsState()
                                cs.setGraphicsStateParameters(badgeGs)
                                cs.setStrokingColor(r / 255f, g / 255f, b / 255f)
                                cs.setNonStrokingColor(r / 255f, g / 255f, b / 255f)

                                val titleSize = 10f
                                val dateSize = 7.6f
                                val titleW = runCatching { font.getStringWidth(stampTitle) / 1000f * titleSize }
                                    .getOrDefault(82f)
                                val dateW = if (config.includeDateInStamp) {
                                    runCatching { font.getStringWidth(stampDateLine) / 1000f * dateSize }.getOrDefault(54f)
                                } else 0f
                                val padX = 11f
                                val rectW = maxOf(titleW, dateW) + padX * 2f
                                val rectH = if (config.includeDateInStamp) 34f else 23f
                                val rectX = when (config.stampPosition) {
                                    PdfStampPosition.TOP_RIGHT -> boxX + pageW - rectW - 22f
                                    PdfStampPosition.TOP_LEFT,
                                    PdfStampPosition.BOTTOM_LEFT -> boxX + 22f
                                }
                                val rectY = when (config.stampPosition) {
                                    PdfStampPosition.TOP_RIGHT,
                                    PdfStampPosition.TOP_LEFT -> boxY + pageH - rectH - 18f
                                    PdfStampPosition.BOTTOM_LEFT -> boxY + 28f
                                }

                                // Double-line official seal frame
                                cs.setLineWidth(1.5f)
                                cs.addRect(rectX, rectY, rectW, rectH)
                                cs.stroke()
                                cs.setLineWidth(0.6f)
                                cs.addRect(rectX + 2.2f, rectY + 2.2f, rectW - 4.4f, rectH - 4.4f)
                                cs.stroke()

                                cs.beginText()
                                cs.setFont(font, titleSize)
                                val tx = rectX + (rectW - titleW) / 2f
                                val ty = if (config.includeDateInStamp) rectY + rectH - 13.5f else rectY + 8f
                                cs.newLineAtOffset(tx, ty)
                                cs.showText(stampTitle)
                                cs.endText()

                                if (config.includeDateInStamp) {
                                    val dividerY = rectY + 15.5f
                                    cs.setLineWidth(0.5f)
                                    cs.moveTo(rectX + 6f, dividerY)
                                    cs.lineTo(rectX + rectW - 6f, dividerY)
                                    cs.stroke()

                                    cs.beginText()
                                    cs.setFont(font, dateSize)
                                    val dx = rectX + (rectW - dateW) / 2f
                                    val dy = rectY + 5.8f
                                    cs.newLineAtOffset(dx, dy)
                                    cs.showText(stampDateLine)
                                    cs.endText()
                                }
                                cs.restoreGraphicsState()
                            }
                        }

                        // 3. Page Numbers / Bates Stamp
                        if (config.includePageNumbers) {
                            val batesRaw = config.batesPrefix.trim()
                            val labelRaw = if (batesRaw.isNotEmpty()) {
                                "${batesRaw}-${String.format(Locale.US, "%04d", pageNum)}"
                            } else {
                                "Sayfa $pageNum / $total"
                            }
                            val label = filterEncodable(font, labelRaw)
                            if (label.isNotEmpty()) {
                                val numGs = PDExtendedGraphicsState().apply {
                                    nonStrokingAlphaConstant = 0.85f
                                }
                                cs.saveGraphicsState()
                                cs.setGraphicsStateParameters(numGs)
                                cs.setNonStrokingColor(45 / 255f, 55 / 255f, 72 / 255f)

                                val numSize = 9.5f
                                val textW = runCatching { font.getStringWidth(label) / 1000f * numSize }
                                    .getOrDefault(54f)
                                val drawX = when (config.pageNumPosition) {
                                    PdfBatesPosition.BOTTOM_CENTER -> boxX + (pageW - textW) / 2f
                                    PdfBatesPosition.BOTTOM_RIGHT -> boxX + pageW - textW - 22f
                                    PdfBatesPosition.TOP_RIGHT -> {
                                        if (config.includeStampBadge && config.stampText.isNotBlank() && config.stampPosition == PdfStampPosition.TOP_RIGHT) {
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
        } catch (e: SecurityException) {
            outFile.delete()
            PdfWatermarkOutputResult.Error("Bu PDF şifre korumalı veya erişilemiyor.")
        } catch (oom: OutOfMemoryError) {
            Log.e(TAG, "applyWatermarkAndStamps OOM", oom)
            CrashGuard.recordException(context, "PDF Filigran Uygulama OOM", oom)
            outFile.delete()
            PdfWatermarkOutputResult.Error("Bellek yetersizliği nedeniyle filigran uygulanamadı.")
        } catch (e: Exception) {
            Log.e(TAG, "applyWatermarkAndStamps failed", e)
            CrashGuard.recordException(context, "PDF Filigran Uygulama", e)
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
