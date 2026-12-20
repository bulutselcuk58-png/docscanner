package com.example.scanner

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Paint
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import android.util.Log
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.PDPage
import com.tom_roush.pdfbox.pdmodel.PDPageContentStream
import com.tom_roush.pdfbox.pdmodel.common.PDRectangle
import com.tom_roush.pdfbox.pdmodel.graphics.image.JPEGFactory
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

sealed interface PdfCompressLoadResult {
    data class Success(
        val tempSourcePath: String,
        val displayName: String,
        val originalSizeBytes: Long,
        val pageCount: Int,
        val beforePreviewPath: String?
    ) : PdfCompressLoadResult

    data class Error(val message: String) : PdfCompressLoadResult
}

sealed interface PdfCompressResult {
    data class Success(
        val outputFile: File,
        val originalSizeBytes: Long,
        val compressedSizeBytes: Long,
        val pageCount: Int,
        val afterPreviewPath: String?
    ) : PdfCompressResult

    data class Error(val message: String) : PdfCompressResult
}

object PdfCompressorHelper {

    private const val TAG = "PdfCompressorHelper"
    private const val MAX_PAGES = 80

    private fun workDir(context: Context): File {
        val dir = File(context.cacheDir, "pdf_compressor")
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    fun loadPdfFromUri(context: Context, uri: Uri): PdfCompressLoadResult {
        val displayName = PdfSecurityHelper.resolveDisplayName(context, uri)
        val dir = workDir(context)
        val tempPdf = File(dir, "src_${UUID.randomUUID().toString().take(8)}.pdf")
        return try {
            val stream = context.contentResolver.openInputStream(uri)
                ?: return PdfCompressLoadResult.Error("PDF dosyası açılamadı.")
            stream.use { input ->
                FileOutputStream(tempPdf).use { output -> input.copyTo(output) }
            }
            inspectTempPdf(dir, tempPdf, displayName)
        } catch (e: SecurityException) {
            tempPdf.delete()
            PdfCompressLoadResult.Error("Bu PDF şifre korumalı. Önce PDF Şifre Kaldırma aracını kullanın.")
        } catch (e: Exception) {
            Log.e(TAG, "loadPdfFromUri failed", e)
            tempPdf.delete()
            PdfCompressLoadResult.Error("PDF okunamadı. Dosyanın geçerli ve şifresiz olduğundan emin olun.")
        }
    }

    fun loadPdfFromFile(context: Context, sourceFile: File, displayName: String): PdfCompressLoadResult {
        val dir = workDir(context)
        val tempPdf = File(dir, "src_${UUID.randomUUID().toString().take(8)}.pdf")
        return try {
            sourceFile.inputStream().use { input ->
                FileOutputStream(tempPdf).use { output -> input.copyTo(output) }
            }
            inspectTempPdf(dir, tempPdf, displayName)
        } catch (e: Exception) {
            Log.e(TAG, "loadPdfFromFile failed", e)
            tempPdf.delete()
            PdfCompressLoadResult.Error("Belge PDF olarak hazırlanamadı.")
        }
    }

    private fun inspectTempPdf(dir: File, tempPdf: File, displayName: String): PdfCompressLoadResult {
        val size = tempPdf.length()
        if (size <= 0L) {
            tempPdf.delete()
            return PdfCompressLoadResult.Error("PDF dosyası boş görünüyor.")
        }
        val pfd = ParcelFileDescriptor.open(tempPdf, ParcelFileDescriptor.MODE_READ_ONLY)
        var pageCount = 0
        var previewPath: String? = null
        pfd.use { descriptor ->
            PdfRenderer(descriptor).use { renderer ->
                pageCount = renderer.pageCount
                if (pageCount <= 0) {
                    tempPdf.delete()
                    return PdfCompressLoadResult.Error("PDF içinde sayfa bulunamadı.")
                }
                renderer.openPage(0).use { page ->
                    val scale = 520f / maxOf(page.width, page.height).coerceAtLeast(1)
                    val w = (page.width * scale).toInt().coerceAtLeast(80)
                    val h = (page.height * scale).toInt().coerceAtLeast(80)
                    val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
                    bmp.eraseColor(Color.WHITE)
                    page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                    val prevFile = File(dir, "before_${UUID.randomUUID().toString().take(6)}.jpg")
                    FileOutputStream(prevFile).use { fos ->
                        bmp.compress(Bitmap.CompressFormat.JPEG, 85, fos)
                    }
                    bmp.recycle()
                    previewPath = prevFile.absolutePath
                }
            }
        }
        return PdfCompressLoadResult.Success(
            tempSourcePath = tempPdf.absolutePath,
            displayName = displayName,
            originalSizeBytes = size,
            pageCount = pageCount,
            beforePreviewPath = previewPath
        )
    }

    fun compressPdf(
        context: Context,
        sourcePdfPath: String,
        baseName: String,
        level: PdfCompressLevel,
        grayscale: Boolean,
        customJpegQuality: Int? = null
    ): PdfCompressResult {
        val sourceFile = File(sourcePdfPath)
        if (!sourceFile.exists()) {
            return PdfCompressResult.Error("Kaynak PDF bulunamadı. Lütfen yeniden seçin.")
        }
        val originalSize = sourceFile.length()
        val quality = (customJpegQuality ?: level.jpegQuality).coerceIn(22, 92)
        val maxSide = level.maxSidePx
        val dir = workDir(context)

        PDFBoxResourceLoader.init(context.applicationContext)
        val safeName = baseName
            .removeSuffix(".pdf")
            .removeSuffix(".PDF")
            .replace(Regex("[^a-zA-Z0-9çÇğĞıİöÖşŞüÜ _-]"), "")
            .trim()
            .replace(Regex("\\s+"), "_")
            .ifBlank { "Kucultulmus_PDF" }
            .take(36)
        val outFile = File(DocumentImageProcessor.getExportDir(context), "${safeName}_kucultuldu_${System.currentTimeMillis()}.pdf")

        return try {
            val pfd = ParcelFileDescriptor.open(sourceFile, ParcelFileDescriptor.MODE_READ_ONLY)
            var outPageCount = 0
            var afterPreviewPath: String? = null
            PDDocument().use { dstDoc ->
                pfd.use { descriptor ->
                    PdfRenderer(descriptor).use { renderer ->
                        val count = renderer.pageCount.coerceAtMost(MAX_PAGES)
                        if (count <= 0) {
                            return PdfCompressResult.Error("PDF içinde sayfa bulunamadı.")
                        }
                        for (i in 0 until count) {
                            renderer.openPage(i).use { page ->
                                val origW = page.width.coerceAtLeast(1)
                                val origH = page.height.coerceAtLeast(1)
                                val scale = maxSide.toFloat() / maxOf(origW, origH)
                                val renderW = (origW * scale).toInt().coerceIn(240, maxSide)
                                val renderH = (origH * scale).toInt().coerceIn(240, maxSide)

                                val rawBmp = Bitmap.createBitmap(renderW, renderH, Bitmap.Config.ARGB_8888)
                                rawBmp.eraseColor(Color.WHITE)
                                page.render(rawBmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_PRINT)

                                val finalBmp = if (grayscale) {
                                    toGrayscale(rawBmp).also { rawBmp.recycle() }
                                } else {
                                    rawBmp
                                }

                                val jpegBytes = ByteArrayOutputStream().use { baos ->
                                    finalBmp.compress(Bitmap.CompressFormat.JPEG, quality, baos)
                                    baos.toByteArray()
                                }

                                if (i == 0) {
                                    val prevFile = File(dir, "after_${UUID.randomUUID().toString().take(6)}.jpg")
                                    FileOutputStream(prevFile).use { fos -> fos.write(jpegBytes) }
                                    afterPreviewPath = prevFile.absolutePath
                                }

                                val pageRect = PDRectangle(origW.toFloat(), origH.toFloat())
                                val pdPage = PDPage(pageRect)
                                dstDoc.addPage(pdPage)

                                val pdImage = JPEGFactory.createFromByteArray(dstDoc, jpegBytes)
                                PDPageContentStream(dstDoc, pdPage).use { cs ->
                                    cs.drawImage(pdImage, 0f, 0f, pageRect.width, pageRect.height)
                                }

                                finalBmp.recycle()
                                outPageCount++
                            }
                        }
                    }
                }
                dstDoc.save(outFile)
            }
            PdfCompressResult.Success(
                outputFile = outFile,
                originalSizeBytes = originalSize,
                compressedSizeBytes = outFile.length(),
                pageCount = outPageCount,
                afterPreviewPath = afterPreviewPath
            )
        } catch (e: SecurityException) {
            outFile.delete()
            PdfCompressResult.Error("Bu PDF şifre korumalı görünüyor. Önce şifresini kaldırın.")
        } catch (e: Exception) {
            Log.e(TAG, "compressPdf failed", e)
            outFile.delete()
            PdfCompressResult.Error(e.localizedMessage ?: "PDF sıkıştırılamadı.")
        }
    }

    private fun toGrayscale(src: Bitmap): Bitmap {
        val out = Bitmap.createBitmap(src.width, src.height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        val cm = ColorMatrix().apply { setSaturation(0f) }
        paint.colorFilter = ColorMatrixColorFilter(cm)
        canvas.drawBitmap(src, 0f, 0f, paint)
        return out
    }
}
