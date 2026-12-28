package com.example.scanner

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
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
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

sealed interface PdfNormalizeLoadResult {
    data class Success(
        val tempSourcePath: String,
        val displayName: String,
        val pageCount: Int,
        val sizeBytes: Long,
        val pages: List<PdfNormalizedPageInfo>,
        val distinctSizeCount: Int
    ) : PdfNormalizeLoadResult

    data class Error(val message: String) : PdfNormalizeLoadResult
}

sealed interface PdfNormalizeOutputResult {
    data class Success(
        val outputFile: File,
        val pageCount: Int,
        val sizeBytes: Long
    ) : PdfNormalizeOutputResult

    data class Error(val message: String) : PdfNormalizeOutputResult
}

object PdfPageNormalizerHelper {

    private const val TAG = "PdfPageNormalizer"
    private const val MAX_PAGES = 80
    private const val A4_PORTRAIT_W = 595.28f
    private const val A4_PORTRAIT_H = 841.89f
    private const val RENDER_MAX_SIDE_PX = 2100

    private fun workDir(context: Context): File {
        val dir = File(context.cacheDir, "pdf_normalizer")
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    fun inspectPdfUri(context: Context, uri: Uri): PdfNormalizeLoadResult {
        val displayName = PdfSecurityHelper.resolveDisplayName(context, uri)
        val tempFile = File(workDir(context), "norm_src_${UUID.randomUUID().toString().take(8)}.pdf")
        return try {
            val stream = context.contentResolver.openInputStream(uri)
                ?: return PdfNormalizeLoadResult.Error("Seçilen PDF dosyası açılamadı.")
            stream.use { input ->
                FileOutputStream(tempFile).use { output -> input.copyTo(output) }
            }
            inspectTempFile(tempFile, displayName)
        } catch (e: SecurityException) {
            tempFile.delete()
            PdfNormalizeLoadResult.Error("Bu PDF şifre korumalı görünüyor. Önce şifresini kaldırın.")
        } catch (e: Exception) {
            Log.e(TAG, "inspectPdfUri failed", e)
            CrashGuard.recordException(context, "PDF Sayfa Boyut İnceleme", e)
            tempFile.delete()
            PdfNormalizeLoadResult.Error("PDF okunamadı. Geçerli bir PDF dosyası seçin.")
        }
    }

    fun inspectPdfFile(context: Context, sourceFile: File, displayName: String): PdfNormalizeLoadResult {
        val tempFile = File(workDir(context), "norm_src_${UUID.randomUUID().toString().take(8)}.pdf")
        return try {
            sourceFile.inputStream().use { input ->
                FileOutputStream(tempFile).use { output -> input.copyTo(output) }
            }
            inspectTempFile(tempFile, displayName)
        } catch (e: Exception) {
            Log.e(TAG, "inspectPdfFile failed", e)
            CrashGuard.recordException(context, "PDF Sayfa Boyut Hazırlama", e)
            tempFile.delete()
            PdfNormalizeLoadResult.Error("Belge PDF olarak hazırlanamadı.")
        }
    }

    private fun inspectTempFile(tempFile: File, displayName: String): PdfNormalizeLoadResult {
        val sizeBytes = tempFile.length()
        if (sizeBytes <= 0L) {
            tempFile.delete()
            return PdfNormalizeLoadResult.Error("PDF dosyası boş görünüyor.")
        }
        val pfd = ParcelFileDescriptor.open(tempFile, ParcelFileDescriptor.MODE_READ_ONLY)
        val pageInfos = mutableListOf<PdfNormalizedPageInfo>()
        var totalPages = 0
        pfd.use { descriptor ->
            PdfRenderer(descriptor).use { renderer ->
                totalPages = renderer.pageCount
                if (totalPages <= 0) {
                    tempFile.delete()
                    return PdfNormalizeLoadResult.Error("PDF içinde sayfa bulunamadı.")
                }
                val inspectCount = min(totalPages, MAX_PAGES)
                for (i in 0 until inspectCount) {
                    renderer.openPage(i).use { page ->
                        val w = page.width.toFloat().coerceAtLeast(1f)
                        val h = page.height.toFloat().coerceAtLeast(1f)
                        pageInfos.add(
                            PdfNormalizedPageInfo(
                                pageNumber = i + 1,
                                widthPt = w,
                                heightPt = h,
                                detectedLabel = classifySizeLabel(w, h)
                            )
                        )
                    }
                }
            }
        }
        val distinctSizes = pageInfos
            .map { "${(it.widthPt / 14f).toInt()}x${(it.heightPt / 14f).toInt()}" }
            .distinct()
            .size

        return PdfNormalizeLoadResult.Success(
            tempSourcePath = tempFile.absolutePath,
            displayName = displayName,
            pageCount = totalPages,
            sizeBytes = sizeBytes,
            pages = pageInfos,
            distinctSizeCount = distinctSizes
        )
    }

    fun normalizeToA4(
        context: Context,
        sourcePdfPath: String,
        baseName: String,
        config: PdfNormalizeConfig
    ): PdfNormalizeOutputResult {
        val sourceFile = File(sourcePdfPath)
        if (!sourceFile.exists() || sourceFile.length() == 0L) {
            return PdfNormalizeOutputResult.Error("Kaynak PDF bulunamadı. Lütfen yeniden seçin.")
        }

        val safeBase = ExternalPdfSplitterHelper.sanitizeName(baseName, "Hizali_A4_Belge")
        val outFile = File(
            DocumentImageProcessor.getExportDir(context),
            "${safeBase}_A4_${System.currentTimeMillis()}.pdf"
        )

        return try {
            PDFBoxResourceLoader.init(context.applicationContext)
            val pfd = ParcelFileDescriptor.open(sourceFile, ParcelFileDescriptor.MODE_READ_ONLY)
            var outPages = 0
            PDDocument().use { dstDoc ->
                val font = if (config.includePageNumbers) {
                    context.resources.openRawResource(R.font.inter).use { fontStream ->
                        PDType0Font.load(dstDoc, fontStream)
                    }
                } else null

                pfd.use { descriptor ->
                    PdfRenderer(descriptor).use { renderer ->
                        val count = renderer.pageCount.coerceAtMost(MAX_PAGES)
                        if (count <= 0) {
                            return PdfNormalizeOutputResult.Error("PDF içinde sayfa bulunamadı.")
                        }
                        for (i in 0 until count) {
                            renderer.openPage(i).use { page ->
                                val srcW = page.width.toFloat().coerceAtLeast(1f)
                                val srcH = page.height.toFloat().coerceAtLeast(1f)
                                val scaleRender = RENDER_MAX_SIDE_PX.toFloat() / max(srcW, srcH)
                                val renderW = (srcW * scaleRender).toInt().coerceIn(320, RENDER_MAX_SIDE_PX)
                                val renderH = (srcH * scaleRender).toInt().coerceIn(320, RENDER_MAX_SIDE_PX)

                                val rawBmp = Bitmap.createBitmap(renderW, renderH, Bitmap.Config.ARGB_8888)
                                var drawBmp: Bitmap? = null
                                val jpegBytes: ByteArray
                                val shouldRotate: Boolean
                                try {
                                    rawBmp.eraseColor(Color.WHITE)
                                    page.render(rawBmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_PRINT)

                                    val targetIsLandscape = when (config.orientation) {
                                        PdfNormalizeOrientation.PORTRAIT -> false
                                        PdfNormalizeOrientation.LANDSCAPE -> true
                                        PdfNormalizeOrientation.AUTO_PER_PAGE -> srcW > srcH
                                    }

                                    val srcIsLandscape = srcW > srcH * 1.05f
                                    val srcIsPortrait = srcH > srcW * 1.05f
                                    shouldRotate = config.autoRotateToMatch &&
                                        config.orientation != PdfNormalizeOrientation.AUTO_PER_PAGE &&
                                        ((!targetIsLandscape && srcIsLandscape) || (targetIsLandscape && srcIsPortrait))

                                    drawBmp = if (shouldRotate) rotateBitmap90(rawBmp) else rawBmp

                                    jpegBytes = ByteArrayOutputStream().use { baos ->
                                        drawBmp.compress(Bitmap.CompressFormat.JPEG, 90, baos)
                                        baos.toByteArray()
                                    }
                                } finally {
                                    if (drawBmp != null && drawBmp !== rawBmp && !drawBmp.isRecycled) {
                                        drawBmp.recycle()
                                    }
                                    if (!rawBmp.isRecycled) {
                                        rawBmp.recycle()
                                    }
                                }

                                val targetIsLandscape = when (config.orientation) {
                                    PdfNormalizeOrientation.PORTRAIT -> false
                                    PdfNormalizeOrientation.LANDSCAPE -> true
                                    PdfNormalizeOrientation.AUTO_PER_PAGE -> srcW > srcH
                                }
                                val targetRect = if (targetIsLandscape) {
                                    PDRectangle(A4_PORTRAIT_H, A4_PORTRAIT_W)
                                } else {
                                    PDRectangle(A4_PORTRAIT_W, A4_PORTRAIT_H)
                                }

                                val effectiveSrcPtW = if (shouldRotate) srcH else srcW
                                val effectiveSrcPtH = if (shouldRotate) srcW else srcH

                                val margin = config.marginPt.coerceIn(0f, 48f)
                                val footerReserve = if (config.includePageNumbers) 18f else 0f
                                val availW = (targetRect.width - margin * 2f).coerceAtLeast(80f)
                                val availH = (targetRect.height - margin * 2f - footerReserve).coerceAtLeast(80f)

                                val ratioW = availW / effectiveSrcPtW
                                val ratioH = availH / effectiveSrcPtH
                                val placementScale = when (config.fitMode) {
                                    PdfNormalizeFitMode.FIT_WITH_MARGINS -> min(ratioW, ratioH)
                                    PdfNormalizeFitMode.FILL_CROP -> max(ratioW, ratioH)
                                    PdfNormalizeFitMode.CENTER_NO_UPSCALE -> min(1f, min(ratioW, ratioH))
                                }

                                val drawW = effectiveSrcPtW * placementScale
                                val drawH = effectiveSrcPtH * placementScale
                                val drawX = (targetRect.width - drawW) / 2f
                                val drawY = margin + footerReserve + (availH - drawH) / 2f

                                val pdPage = PDPage(targetRect)
                                dstDoc.addPage(pdPage)

                                val pdImage = JPEGFactory.createFromByteArray(dstDoc, jpegBytes)
                                PDPageContentStream(dstDoc, pdPage).use { cs ->
                                    cs.saveGraphicsState()
                                    if (config.fitMode == PdfNormalizeFitMode.FILL_CROP) {
                                        cs.addRect(margin, margin + footerReserve, availW, availH)
                                        cs.clip()
                                    }
                                    cs.drawImage(pdImage, drawX, drawY, drawW, drawH)
                                    cs.restoreGraphicsState()

                                    if (font != null) {
                                        val label = "Sayfa ${i + 1} / $count"
                                        val fontSize = 9f
                                        val tw = runCatching { font.getStringWidth(label) / 1000f * fontSize }
                                            .getOrDefault(48f)
                                        cs.beginText()
                                        cs.setFont(font, fontSize)
                                        cs.setNonStrokingColor(90 / 255f, 98 / 255f, 110 / 255f)
                                        cs.newLineAtOffset((targetRect.width - tw) / 2f, 12f)
                                        cs.showText(label)
                                        cs.endText()
                                    }
                                }
                                outPages++
                            }
                        }
                    }
                }
                dstDoc.save(outFile)
            }

            PdfNormalizeOutputResult.Success(
                outputFile = outFile,
                pageCount = outPages,
                sizeBytes = outFile.length()
            )
        } catch (e: SecurityException) {
            outFile.delete()
            PdfNormalizeOutputResult.Error("Bu PDF şifre korumalı görünüyor. Önce şifresini kaldırın.")
        } catch (oom: OutOfMemoryError) {
            Log.e(TAG, "normalizeToA4 OOM", oom)
            CrashGuard.recordException(context, "PDF A4 Normalizasyon OOM", oom)
            outFile.delete()
            PdfNormalizeOutputResult.Error("Bellek yetersizliği nedeniyle A4 hizalama tamamlanamadı.")
        } catch (e: Exception) {
            Log.e(TAG, "normalizeToA4 failed", e)
            CrashGuard.recordException(context, "PDF A4 Normalizasyon", e)
            outFile.delete()
            PdfNormalizeOutputResult.Error("A4 hizalama başarısız: ${e.localizedMessage ?: "Bilinmeyen hata"}")
        }
    }

    private fun rotateBitmap90(src: Bitmap): Bitmap {
        val m = Matrix().apply { postRotate(90f) }
        val rotated = Bitmap.createBitmap(src, 0, 0, src.width, src.height, m, true)
        if (rotated !== src) {
            if (!rotated.hasAlpha()) return rotated
            val out = try {
                Bitmap.createBitmap(rotated.width, rotated.height, Bitmap.Config.ARGB_8888).apply {
                    eraseColor(Color.WHITE)
                    Canvas(this).drawBitmap(rotated, 0f, 0f, null)
                }
            } finally {
                if (!rotated.isRecycled) rotated.recycle()
            }
            return out
        }
        return src
    }

    private fun classifySizeLabel(w: Float, h: Float): String {
        val minSide = min(w, h)
        val maxSide = max(w, h)
        val orient = if (w > h * 1.05f) "Yatay" else "Dikey"
        val paper = when {
            abs(minSide - 595f) < 16f && abs(maxSide - 842f) < 16f -> "A4"
            abs(minSide - 612f) < 16f && abs(maxSide - 792f) < 16f -> "Letter"
            abs(minSide - 420f) < 16f && abs(maxSide - 595f) < 16f -> "A5"
            abs(minSide - 842f) < 20f && abs(maxSide - 1191f) < 20f -> "A3"
            else -> "${w.toInt()}×${h.toInt()}pt"
        }
        return "$paper ($orient)"
    }
}
