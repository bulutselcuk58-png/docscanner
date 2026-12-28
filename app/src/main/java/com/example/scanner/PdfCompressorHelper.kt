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
import com.example.core.CrashGuard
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
        val afterPreviewPath: String?,
        val targetBytes: Long = 0L,
        val hitTargetSize: Boolean = true,
        val appliedQuality: Int = 60,
        val appliedMaxSidePx: Int = 1240
    ) : PdfCompressResult

    data class Error(val message: String) : PdfCompressResult
}

fun sanitizeCompressedPdfBaseName(raw: String): String {
    return raw
        .trim()
        .removeSuffix(".pdf")
        .removeSuffix(".PDF")
        .replace(Regex("[/\\\\]+"), " ")
        .replace(Regex("[^a-zA-Z0-9çÇğĞıİöÖşŞüÜ _-]"), "")
        .trim()
        .replace(Regex("\\s+"), "_")
        .ifBlank { "Kucultulmus_PDF" }
        .take(36)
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
        } catch (oom: OutOfMemoryError) {
            Log.e(TAG, "loadPdfFromUri OOM", oom)
            CrashGuard.recordException(context, "PDF Sıkıştırma Bellek Hatası", oom)
            tempPdf.delete()
            PdfCompressLoadResult.Error("PDF önizlemesi için bellek yetersiz kaldı.")
        } catch (e: Exception) {
            Log.e(TAG, "loadPdfFromUri failed", e)
            CrashGuard.recordException(context, "PDF Sıkıştırma Yükleme", e)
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
        } catch (oom: OutOfMemoryError) {
            Log.e(TAG, "loadPdfFromFile OOM", oom)
            CrashGuard.recordException(context, "PDF Sıkıştırma Bellek Hatası", oom)
            tempPdf.delete()
            PdfCompressLoadResult.Error("Belge PDF önizlemesi için bellek yetersiz kaldı.")
        } catch (e: Exception) {
            Log.e(TAG, "loadPdfFromFile failed", e)
            CrashGuard.recordException(context, "PDF Sıkıştırma Dosya Okuma", e)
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
                    try {
                        bmp.eraseColor(Color.WHITE)
                        page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                        val prevFile = File(dir, "before_${UUID.randomUUID().toString().take(6)}.jpg")
                        FileOutputStream(prevFile).use { fos ->
                            bmp.compress(Bitmap.CompressFormat.JPEG, 85, fos)
                        }
                        previewPath = prevFile.absolutePath
                    } finally {
                        if (!bmp.isRecycled) bmp.recycle()
                    }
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

    private data class TargetRenderProfile(val maxSidePx: Int, val jpegQuality: Int)

    private val TARGET_PROFILES = listOf(
        TargetRenderProfile(1650, 82),
        TargetRenderProfile(1400, 70),
        TargetRenderProfile(1240, 58),
        TargetRenderProfile(1040, 48),
        TargetRenderProfile(880, 38),
        TargetRenderProfile(740, 30),
        TargetRenderProfile(620, 24)
    )

    fun compressPdfToTargetSize(
        context: Context,
        sourcePdfPath: String,
        baseName: String,
        targetBytes: Long,
        grayscale: Boolean
    ): PdfCompressResult {
        val sourceFile = File(sourcePdfPath)
        if (!sourceFile.exists()) {
            return PdfCompressResult.Error("Kaynak PDF bulunamadı. Lütfen yeniden seçin.")
        }
        val safeTarget = targetBytes.coerceAtLeast(200L * 1024L)
        val pageCount = try {
            ParcelFileDescriptor.open(sourceFile, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                PdfRenderer(pfd).use { it.pageCount.coerceIn(1, MAX_PAGES) }
            }
        } catch (e: SecurityException) {
            return PdfCompressResult.Error("Bu PDF şifre korumalı. Önce PDF Şifre Kaldırma aracını kullanın.")
        } catch (oom: OutOfMemoryError) {
            CrashGuard.recordException(context, "PDF Sıkıştırma Sayfa Sayımı (OOM)", oom)
            return PdfCompressResult.Error("PDF okunurken bellek yetersiz kaldı.")
        } catch (e: Exception) {
            CrashGuard.recordException(context, "PDF Sıkıştırma Sayfa Sayımı", e)
            return PdfCompressResult.Error("PDF okunamadı.")
        }

        val perPageBudget = safeTarget / pageCount
        var idx = when {
            perPageBudget >= 280_000L -> 0
            perPageBudget >= 145_000L -> 1
            perPageBudget >= 85_000L -> 2
            perPageBudget >= 48_000L -> 3
            perPageBudget >= 28_000L -> 4
            else -> 5
        }

        var bestResult: PdfCompressResult.Success? = null
        var attempts = 0
        while (idx < TARGET_PROFILES.size && attempts < 4) {
            val profile = TARGET_PROFILES[idx]
            val res = renderAndPackPdf(
                context = context,
                sourceFile = sourceFile,
                baseName = baseName,
                maxSide = profile.maxSidePx,
                quality = profile.jpegQuality,
                grayscale = grayscale,
                targetBytes = safeTarget
            )
            when (res) {
                is PdfCompressResult.Error -> return res
                is PdfCompressResult.Success -> {
                    if (bestResult == null || res.compressedSizeBytes < bestResult.compressedSizeBytes) {
                        bestResult?.outputFile?.delete()
                        bestResult = res
                    } else {
                        res.outputFile.delete()
                    }
                    if (res.compressedSizeBytes <= safeTarget) {
                        return bestResult
                    }
                    val ratio = res.compressedSizeBytes.toFloat() / safeTarget.toFloat()
                    val step = when {
                        ratio > 2.4f -> 2
                        else -> 1
                    }
                    idx += step
                    attempts++
                }
            }
        }
        return bestResult ?: PdfCompressResult.Error("Hedef boyutlu PDF oluşturulamadı.")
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
        val quality = (customJpegQuality ?: level.jpegQuality).coerceIn(22, 92)
        val maxSide = level.maxSidePx
        return renderAndPackPdf(
            context = context,
            sourceFile = sourceFile,
            baseName = baseName,
            maxSide = maxSide,
            quality = quality,
            grayscale = grayscale,
            targetBytes = 0L
        )
    }

    private fun renderAndPackPdf(
        context: Context,
        sourceFile: File,
        baseName: String,
        maxSide: Int,
        quality: Int,
        grayscale: Boolean,
        targetBytes: Long
    ): PdfCompressResult {
        val originalSize = sourceFile.length()
        val dir = workDir(context)

        val safeName = sanitizeCompressedPdfBaseName(baseName)
        val suffix = if (targetBytes > 0L) "hedef" else "kucultuldu"
        val outFile = File(DocumentImageProcessor.getExportDir(context), "${safeName}_${suffix}_${System.currentTimeMillis()}.pdf")

        return try {
            PDFBoxResourceLoader.init(context.applicationContext)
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

                                var rawBmp: Bitmap? = null
                                var finalBmp: Bitmap? = null
                                val jpegBytes = try {
                                    rawBmp = Bitmap.createBitmap(renderW, renderH, Bitmap.Config.ARGB_8888)
                                    rawBmp.eraseColor(Color.WHITE)
                                    page.render(rawBmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_PRINT)

                                    finalBmp = if (grayscale) {
                                        toGrayscale(rawBmp).also {
                                            if (!rawBmp.isRecycled) rawBmp.recycle()
                                        }
                                    } else {
                                        rawBmp
                                    }

                                    ByteArrayOutputStream().use { baos ->
                                        finalBmp.compress(Bitmap.CompressFormat.JPEG, quality, baos)
                                        baos.toByteArray()
                                    }
                                } finally {
                                    if (finalBmp != null && !finalBmp.isRecycled) finalBmp.recycle()
                                    if (rawBmp != null && rawBmp !== finalBmp && !rawBmp.isRecycled) rawBmp.recycle()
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
                                outPageCount++
                            }
                        }
                    }
                }
                dstDoc.save(outFile)
            }
            val outLen = outFile.length()
            PdfCompressResult.Success(
                outputFile = outFile,
                originalSizeBytes = originalSize,
                compressedSizeBytes = outLen,
                pageCount = outPageCount,
                afterPreviewPath = afterPreviewPath,
                targetBytes = targetBytes,
                hitTargetSize = targetBytes <= 0L || outLen <= targetBytes,
                appliedQuality = quality,
                appliedMaxSidePx = maxSide
            )
        } catch (e: SecurityException) {
            outFile.delete()
            PdfCompressResult.Error("Bu PDF şifre korumalı görünüyor. Önce şifresini kaldırın.")
        } catch (oom: OutOfMemoryError) {
            Log.e(TAG, "compressPdf OOM", oom)
            CrashGuard.recordException(context, "PDF Sıkıştırma Bellek Hatası", oom)
            outFile.delete()
            PdfCompressResult.Error("Sayfa işlenirken bellek yetersiz kaldı. Daha düşük bir kalite seçin.")
        } catch (e: Exception) {
            Log.e(TAG, "compressPdf failed", e)
            CrashGuard.recordException(context, "PDF Sıkıştırma İşlemi", e)
            outFile.delete()
            PdfCompressResult.Error(e.localizedMessage ?: "PDF sıkıştırılamadı.")
        }
    }

    private fun toGrayscale(src: Bitmap): Bitmap {
        val out = Bitmap.createBitmap(src.width, src.height, Bitmap.Config.RGB_565)
        val canvas = Canvas(out)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        val cm = ColorMatrix().apply { setSaturation(0f) }
        paint.colorFilter = ColorMatrixColorFilter(cm)
        canvas.drawBitmap(src, 0f, 0f, paint)
        return out
    }
}
