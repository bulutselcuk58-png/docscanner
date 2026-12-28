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
import com.tom_roush.pdfbox.pdmodel.graphics.state.PDExtendedGraphicsState
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.util.Locale
import java.util.UUID
import kotlin.math.max

sealed interface PdfFormLoadResult {
    data class Success(
        val tempSourcePath: String,
        val displayName: String,
        val pageCount: Int,
        val sizeBytes: Long
    ) : PdfFormLoadResult

    data class Error(val message: String) : PdfFormLoadResult
}

data class PdfFormPreviewResult(
    val previewFile: File,
    val aspectRatio: Float
)

sealed interface PdfFormExportResult {
    data class Success(
        val outputFile: File,
        val pageCount: Int,
        val annotationCount: Int,
        val sizeBytes: Long
    ) : PdfFormExportResult

    data class Error(val message: String) : PdfFormExportResult
}

object PdfFormFillHelper {

    private const val TAG = "PdfFormFillHelper"
    private const val MAX_PAGES = 60
    private const val PREVIEW_MAX_DIM_PX = 1400
    private const val EXPORT_MAX_DIM_PX = 1800
    private const val A4_WIDTH_PT = 595.28f
    private const val A4_LANDSCAPE_W_PT = 841.89f

    private fun workDir(context: Context): File {
        val dir = File(context.cacheDir, "pdf_form_fill")
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    fun inspectPdfUri(context: Context, uri: Uri): PdfFormLoadResult {
        val displayName = PdfSecurityHelper.resolveDisplayName(context, uri)
        val tempFile = File(workDir(context), "ff_src_${UUID.randomUUID().toString().take(8)}.pdf")
        return try {
            val stream = context.contentResolver.openInputStream(uri)
                ?: return PdfFormLoadResult.Error("Seçilen PDF dosyası açılamadı.")
            stream.use { input ->
                FileOutputStream(tempFile).use { output -> input.copyTo(output) }
            }
            inspectTempFile(tempFile, displayName)
        } catch (e: SecurityException) {
            tempFile.delete()
            PdfFormLoadResult.Error("Bu PDF şifre korumalı görünüyor. Önce şifresini kaldırın.")
        } catch (e: Exception) {
            Log.e(TAG, "inspectPdfUri failed", e)
            CrashGuard.recordException(context, "PDF Form İnceleme", e)
            tempFile.delete()
            PdfFormLoadResult.Error("PDF okunamadı. Geçerli bir PDF dosyası seçin.")
        }
    }

    fun inspectPdfFile(context: Context, sourceFile: File, displayName: String): PdfFormLoadResult {
        val tempFile = File(workDir(context), "ff_src_${UUID.randomUUID().toString().take(8)}.pdf")
        return try {
            sourceFile.inputStream().use { input ->
                FileOutputStream(tempFile).use { output -> input.copyTo(output) }
            }
            inspectTempFile(tempFile, displayName)
        } catch (e: Exception) {
            Log.e(TAG, "inspectPdfFile failed", e)
            CrashGuard.recordException(context, "PDF Form Hazırlama", e)
            tempFile.delete()
            PdfFormLoadResult.Error("Belge PDF olarak hazırlanamadı.")
        }
    }

    private fun inspectTempFile(tempFile: File, displayName: String): PdfFormLoadResult {
        val sizeBytes = tempFile.length()
        if (sizeBytes <= 0L) {
            tempFile.delete()
            return PdfFormLoadResult.Error("PDF dosyası boş görünüyor.")
        }
        val pfd = ParcelFileDescriptor.open(tempFile, ParcelFileDescriptor.MODE_READ_ONLY)
        var totalPages = 0
        pfd.use { descriptor ->
            PdfRenderer(descriptor).use { renderer ->
                totalPages = renderer.pageCount
                if (totalPages <= 0) {
                    tempFile.delete()
                    return PdfFormLoadResult.Error("PDF içinde sayfa bulunamadı.")
                }
            }
        }
        return PdfFormLoadResult.Success(
            tempSourcePath = tempFile.absolutePath,
            displayName = displayName,
            pageCount = totalPages.coerceAtMost(MAX_PAGES),
            sizeBytes = sizeBytes
        )
    }

    fun renderPagePreview(
        context: Context,
        sourcePdfPath: String,
        pageIndex: Int
    ): PdfFormPreviewResult? {
        val file = File(sourcePdfPath)
        if (!file.exists()) return null
        return try {
            val pfd = ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
            pfd.use { descriptor ->
                PdfRenderer(descriptor).use { renderer ->
                    if (pageIndex !in 0 until renderer.pageCount) return null
                    renderer.openPage(pageIndex).use { page ->
                        val srcW = page.width.toFloat().coerceAtLeast(1f)
                        val srcH = page.height.toFloat().coerceAtLeast(1f)
                        val aspect = (srcW / srcH).coerceIn(0.35f, 2.5f)
                        val scale = PREVIEW_MAX_DIM_PX.toFloat() / max(srcW, srcH)
                        val bmpW = (srcW * scale).toInt().coerceIn(320, PREVIEW_MAX_DIM_PX)
                        val bmpH = (srcH * scale).toInt().coerceIn(320, PREVIEW_MAX_DIM_PX)

                        val bmp = Bitmap.createBitmap(bmpW, bmpH, Bitmap.Config.ARGB_8888)
                        bmp.eraseColor(Color.WHITE)
                        page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)

                        val outFile = File(
                            workDir(context),
                            "ff_prev_${pageIndex}_${UUID.randomUUID().toString().take(6)}.png"
                        )
                        FileOutputStream(outFile).use { fos ->
                            bmp.compress(Bitmap.CompressFormat.PNG, 92, fos)
                        }
                        bmp.recycle()
                        PdfFormPreviewResult(previewFile = outFile, aspectRatio = aspect)
                    }
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "renderPagePreview failed", e)
            CrashGuard.recordException(context, "PDF Form Önizleme", e)
            null
        }
    }

    private fun rgbComponents(argb: Long): Triple<Int, Int, Int> {
        val r = ((argb shr 16) and 0xFF).toInt()
        val g = ((argb shr 8) and 0xFF).toInt()
        val b = (argb and 0xFF).toInt()
        return Triple(r, g, b)
    }

    private fun sanitizeTextForFont(font: PDType0Font, raw: String): String {
        val sb = StringBuilder()
        for (ch in raw) {
            if (ch == '\r') continue
            if (ch == '\n') {
                sb.append('\n')
                continue
            }
            if (ch.code < 32) continue
            val ok = runCatching {
                font.getStringWidth(ch.toString())
                true
            }.getOrDefault(false)
            sb.append(if (ok) ch else ' ')
        }
        return sb.toString()
    }

    fun exportFilledPdf(
        context: Context,
        sourcePdfPath: String,
        baseName: String,
        annotations: List<PdfFormAnnotation>
    ): PdfFormExportResult {
        val sourceFile = File(sourcePdfPath)
        if (!sourceFile.exists() || sourceFile.length() == 0L) {
            return PdfFormExportResult.Error("Kaynak PDF bulunamadı. Lütfen yeniden seçin.")
        }

        val safeBase = ExternalPdfSplitterHelper.sanitizeName(baseName, "Form")
        val outFile = File(
            DocumentImageProcessor.getExportDir(context),
            "${safeBase}_Doldurulmus_${System.currentTimeMillis()}.pdf"
        )

        return try {
            PDFBoxResourceLoader.init(context.applicationContext)
            val pfd = ParcelFileDescriptor.open(sourceFile, ParcelFileDescriptor.MODE_READ_ONLY)
            var totalPages = 0

            PDDocument().use { dstDoc ->
                val font = context.resources.openRawResource(R.font.inter).use { fontStream ->
                    PDType0Font.load(dstDoc, fontStream)
                }

                pfd.use { descriptor ->
                    PdfRenderer(descriptor).use { renderer ->
                        totalPages = renderer.pageCount.coerceAtMost(MAX_PAGES)
                        if (totalPages <= 0) {
                            return PdfFormExportResult.Error("PDF içinde sayfa bulunamadı.")
                        }

                        for (pageIdx in 0 until totalPages) {
                            var aspect = 595.28f / 841.89f
                            val jpegBytes = renderer.openPage(pageIdx).use { page ->
                                val srcW = page.width.toFloat().coerceAtLeast(1f)
                                val srcH = page.height.toFloat().coerceAtLeast(1f)
                                aspect = (srcW / srcH).coerceIn(0.35f, 2.5f)
                                val scale = EXPORT_MAX_DIM_PX.toFloat() / max(srcW, srcH)
                                val bmpW = (srcW * scale).toInt().coerceIn(400, EXPORT_MAX_DIM_PX)
                                val bmpH = (srcH * scale).toInt().coerceIn(400, EXPORT_MAX_DIM_PX)

                                val bmp = Bitmap.createBitmap(bmpW, bmpH, Bitmap.Config.ARGB_8888)
                                try {
                                    bmp.eraseColor(Color.WHITE)
                                    page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_PRINT)
                                    ByteArrayOutputStream().use { baos ->
                                        bmp.compress(Bitmap.CompressFormat.JPEG, 92, baos)
                                        baos.toByteArray()
                                    }
                                } finally {
                                    if (!bmp.isRecycled) bmp.recycle()
                                }
                            }

                            val pdfW = if (aspect > 1.05f) A4_LANDSCAPE_W_PT else A4_WIDTH_PT
                            val pdfH = pdfW / aspect
                            val pdPage = PDPage(PDRectangle(pdfW, pdfH))
                            dstDoc.addPage(pdPage)

                            val pageAnns = annotations.filter { it.pageIndex == pageIdx }

                            PDPageContentStream(dstDoc, pdPage).use { cs ->
                                val pdImg = JPEGFactory.createFromByteArray(dstDoc, jpegBytes)
                                cs.drawImage(pdImg, 0f, 0f, pdfW, pdfH)

                                for (ann in pageAnns) {
                                    val (r, g, b) = rgbComponents(ann.inkColor.colorArgb)
                                    val cx = ann.xFraction.coerceIn(0.03f, 0.97f) * pdfW
                                    val cy = (1f - ann.yFraction.coerceIn(0.03f, 0.97f)) * pdfH

                                    when (ann.type) {
                                        PdfFormElementType.TEXT,
                                        PdfFormElementType.DATE -> {
                                            val clean = sanitizeTextForFont(font, ann.text.trim())
                                            if (clean.isNotEmpty()) {
                                                val fontSize = ann.sizePreset.textPt
                                                val lines = clean.split('\n').filter { it.isNotBlank() }.ifEmpty { listOf(clean) }
                                                val lineHeight = fontSize * 1.28f
                                                val blockHeight = lines.size * lineHeight
                                                cs.setNonStrokingColor(r / 255f, g / 255f, b / 255f)
                                                lines.forEachIndexed { idx, line ->
                                                    val textW = runCatching {
                                                        font.getStringWidth(line) / 1000f * fontSize
                                                    }.getOrDefault(line.length * fontSize * 0.5f)
                                                    val drawX = (cx - textW / 2f).coerceIn(8f, (pdfW - textW - 8f).coerceAtLeast(8f))
                                                    val drawY = (cy + blockHeight / 2f - (idx + 0.82f) * lineHeight)
                                                        .coerceIn(8f, pdfH - fontSize - 4f)
                                                    cs.beginText()
                                                    cs.setFont(font, fontSize)
                                                    cs.newLineAtOffset(drawX, drawY)
                                                    cs.showText(line)
                                                    cs.endText()
                                                }
                                            }
                                        }

                                        PdfFormElementType.CHECKMARK -> {
                                            val s = ann.sizePreset.symbolPt
                                            cs.saveGraphicsState()
                                            cs.setStrokingColor(r / 255f, g / 255f, b / 255f)
                                            cs.setLineWidth((s * 0.14f).coerceIn(1.8f, 3.6f))
                                            cs.setLineCapStyle(1)
                                            cs.setLineJoinStyle(1)
                                            cs.moveTo(cx - 0.40f * s, cy + 0.02f * s)
                                            cs.lineTo(cx - 0.10f * s, cy - 0.34f * s)
                                            cs.lineTo(cx + 0.44f * s, cy + 0.38f * s)
                                            cs.stroke()
                                            cs.restoreGraphicsState()
                                        }

                                        PdfFormElementType.CROSS -> {
                                            val half = ann.sizePreset.symbolPt * 0.38f
                                            cs.saveGraphicsState()
                                            cs.setStrokingColor(r / 255f, g / 255f, b / 255f)
                                            cs.setLineWidth((ann.sizePreset.symbolPt * 0.14f).coerceIn(1.8f, 3.4f))
                                            cs.setLineCapStyle(1)
                                            cs.moveTo(cx - half, cy - half)
                                            cs.lineTo(cx + half, cy + half)
                                            cs.moveTo(cx - half, cy + half)
                                            cs.lineTo(cx + half, cy - half)
                                            cs.stroke()
                                            cs.restoreGraphicsState()
                                        }

                                        PdfFormElementType.STAMP -> {
                                            val rawLabel = ann.text.trim().ifBlank { "ONAYLANDI" }
                                                .uppercase(Locale.forLanguageTag("tr-TR"))
                                            val cleanLabel = sanitizeTextForFont(font, rawLabel).ifBlank { "ONAYLANDI" }
                                            val fontSize = ann.sizePreset.textPt
                                            val textW = runCatching {
                                                font.getStringWidth(cleanLabel) / 1000f * fontSize
                                            }.getOrDefault(cleanLabel.length * fontSize * 0.56f)
                                            val boxW = textW + 18f
                                            val boxH = fontSize + 13f
                                            val left = (cx - boxW / 2f).coerceIn(8f, (pdfW - boxW - 8f).coerceAtLeast(8f))
                                            val bottom = (cy - boxH / 2f).coerceIn(8f, (pdfH - boxH - 8f).coerceAtLeast(8f))

                                            cs.saveGraphicsState()
                                            val fillAlpha = PDExtendedGraphicsState().apply {
                                                nonStrokingAlphaConstant = 0.11f
                                            }
                                            cs.setGraphicsStateParameters(fillAlpha)
                                            cs.setNonStrokingColor(r / 255f, g / 255f, b / 255f)
                                            cs.addRect(left, bottom, boxW, boxH)
                                            cs.fill()
                                            cs.restoreGraphicsState()

                                            cs.saveGraphicsState()
                                            cs.setStrokingColor(r / 255f, g / 255f, b / 255f)
                                            cs.setLineWidth(1.8f)
                                            cs.addRect(left, bottom, boxW, boxH)
                                            cs.stroke()
                                            cs.restoreGraphicsState()

                                            cs.setNonStrokingColor(r / 255f, g / 255f, b / 255f)
                                            cs.beginText()
                                            cs.setFont(font, fontSize)
                                            cs.newLineAtOffset(left + 9f, bottom + (boxH - fontSize) / 2f + 1.5f)
                                            cs.showText(cleanLabel)
                                            cs.endText()
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                dstDoc.save(outFile)
            }

            PdfFormExportResult.Success(
                outputFile = outFile,
                pageCount = totalPages,
                annotationCount = annotations.size,
                sizeBytes = outFile.length()
            )
        } catch (e: SecurityException) {
            outFile.delete()
            PdfFormExportResult.Error("Bu PDF şifre korumalı görünüyor. Önce şifresini kaldırın.")
        } catch (oom: OutOfMemoryError) {
            Log.e(TAG, "exportFilledPdf OOM", oom)
            CrashGuard.recordException(context, "PDF Form Doldurma OOM", oom)
            outFile.delete()
            PdfFormExportResult.Error("Bellek yetersizliği nedeniyle form PDF oluşturulamadı.")
        } catch (e: Exception) {
            Log.e(TAG, "exportFilledPdf failed", e)
            CrashGuard.recordException(context, "PDF Form Doldurma Kaydetme", e)
            outFile.delete()
            PdfFormExportResult.Error("Form doldurulmuş PDF oluşturulamadı: ${e.localizedMessage ?: "Bilinmeyen hata"}")
        }
    }
}
