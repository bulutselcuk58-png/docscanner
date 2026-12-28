package com.example.scanner

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.ParcelFileDescriptor
import android.provider.MediaStore
import android.provider.OpenableColumns
import android.util.Log
import com.example.core.CrashGuard
import com.example.core.safeStartActivity
import androidx.core.content.FileProvider
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import com.tom_roush.pdfbox.pdmodel.PDDocument
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.util.UUID
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

data class HighResPdfSourceInfo(
    val tempPdfPath: String,
    val displayName: String,
    val pageCount: Int,
    val sizeBytes: Long
)

object PdfHighResImageHelper {

    private const val TAG = "PdfHighResImageHelper"

    private fun cacheWorkingDir(context: Context): File =
        File(context.cacheDir, "pdf_hires_exports").apply { mkdirs() }

    fun loadExternalPdf(context: Context, uri: Uri): Result<HighResPdfSourceInfo> {
        val dir = cacheWorkingDir(context)
        val tempFile = File(dir, "src_${UUID.randomUUID().toString().take(8)}.pdf")
        return try {
            PDFBoxResourceLoader.init(context.applicationContext)
            val displayName = resolveDisplayName(context, uri)
            val input = context.contentResolver.openInputStream(uri)
                ?: throw IllegalStateException("PDF dosyası açılamadı.")
            input.use { src ->
                FileOutputStream(tempFile).use { dst -> src.copyTo(dst) }
            }
            val (encrypted, pageCount) = PDDocument.load(tempFile).use { doc ->
                doc.isEncrypted to doc.numberOfPages
            }
            if (encrypted) {
                tempFile.delete()
                throw IllegalStateException("Şifreli PDF dosyası. Önce 'PDF Şifre Kaldır' ile kilidi açın.")
            }
            if (pageCount <= 0) {
                tempFile.delete()
                throw IllegalStateException("PDF içinde geçerli sayfa bulunamadı.")
            }
            Result.success(
                HighResPdfSourceInfo(
                    tempPdfPath = tempFile.absolutePath,
                    displayName = displayName,
                    pageCount = pageCount,
                    sizeBytes = tempFile.length()
                )
            )
        } catch (t: Throwable) {
            tempFile.delete()
            CrashGuard.recordException(context, "PDF HD Görsel Yükleme", t)
            Result.failure(t)
        }
    }

    fun parsePageSelection(spec: String, totalPages: Int): List<Int> {
        if (totalPages <= 0) return emptyList()
        val trimmed = spec.trim()
        if (trimmed.isEmpty()) return (1..totalPages).toList()

        val result = linkedSetOf<Int>()
        trimmed.split(",", ";").forEach { token ->
            val part = token.trim()
            if (part.isEmpty()) return@forEach
            if (part.contains("-")) {
                val bounds = part.split("-", limit = 2)
                val start = bounds.getOrNull(0)?.trim()?.toIntOrNull()
                val end = bounds.getOrNull(1)?.trim()?.toIntOrNull()
                if (start != null && end != null) {
                    val lo = minOf(start, end).coerceIn(1, totalPages)
                    val hi = maxOf(start, end).coerceIn(1, totalPages)
                    for (p in lo..hi) result.add(p)
                }
            } else {
                val single = part.toIntOrNull()
                if (single != null && single in 1..totalPages) {
                    result.add(single)
                }
            }
        }
        return result.toList().sorted()
    }

    /**
     * Pure-Kotlin helper that computes safe ARGB_8888 bitmap dimensions for PdfRenderer,
     * honoring both the requested max edge and a total pixel ceiling (default 16 MP ≈ 64 MB)
     * so large-format or landscape PDFs cannot trigger OutOfMemoryError.
     */
    fun computeSafePdfRenderSize(
        pageWidthPts: Int,
        pageHeightPts: Int,
        targetScale: Float,
        maxDimPx: Int,
        maxTotalPixels: Long = 16_000_000L
    ): Pair<Int, Int> {
        val safeW = pageWidthPts.coerceAtLeast(1).toFloat()
        val safeH = pageHeightPts.coerceAtLeast(1).toFloat()
        val safeMaxDim = maxDimPx.coerceIn(64, 5000).toFloat()
        val safeTarget = if (targetScale.isFinite()) targetScale.coerceAtLeast(0.5f) else 1f
        val longest = maxOf(safeW, safeH)
        var effectiveScale = minOf(safeTarget, safeMaxDim / longest).coerceAtLeast(0.1f)
        val estPixels = (safeW * effectiveScale).toDouble() * (safeH * effectiveScale).toDouble()
        val safePixelCap = maxTotalPixels.coerceAtLeast(64L * 64L).toDouble()
        if (estPixels > safePixelCap) {
            effectiveScale *= kotlin.math.sqrt(safePixelCap / estPixels).toFloat()
        }
        val widthPx = (safeW * effectiveScale).toInt().coerceIn(1, safeMaxDim.toInt())
        val heightPx = (safeH * effectiveScale).toInt().coerceIn(1, safeMaxDim.toInt())
        return widthPx to heightPx
    }

    fun renderHighResPages(
        context: Context,
        pdfPath: String,
        pageNumbers1Based: List<Int>,
        dpiPreset: HighResDpiPreset,
        format: ExportImageFormat,
        onProgress: (Int, Int) -> Unit = { _, _ -> }
    ): List<HighResRenderedPage> {
        val pdfFile = File(pdfPath)
        if (!pdfFile.exists()) return emptyList()
        val outDir = cacheWorkingDir(context)
        val rendered = mutableListOf<HighResRenderedPage>()
        val total = pageNumbers1Based.size

        try {
            ParcelFileDescriptor.open(pdfFile, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                PdfRenderer(pfd).use { renderer ->
                    pageNumbers1Based.forEachIndexed { idx, pageNo1 ->
                        val pageIdx = pageNo1 - 1
                        if (pageIdx !in 0 until renderer.pageCount) return@forEachIndexed
                        onProgress(idx + 1, total)
                        renderer.openPage(pageIdx).use { page ->
                            // PdfRenderer unit is 1/72 inch (points).
                            val targetScale = dpiPreset.dpi.toFloat() / 72f
                            val (widthPx, heightPx) = computeSafePdfRenderSize(
                                pageWidthPts = page.width,
                                pageHeightPts = page.height,
                                targetScale = targetScale,
                                maxDimPx = dpiPreset.maxDimPx
                            )

                            val bmp = Bitmap.createBitmap(widthPx, heightPx, Bitmap.Config.ARGB_8888)
                            val outFile = File(
                                outDir,
                                "hires_p${pageNo1}_${dpiPreset.dpi}dpi_${UUID.randomUUID().toString().take(5)}.${format.ext}"
                            )
                            try {
                                bmp.eraseColor(Color.WHITE)
                                page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_PRINT)
                                FileOutputStream(outFile).use { fos ->
                                    when (format) {
                                        ExportImageFormat.PNG -> bmp.compress(Bitmap.CompressFormat.PNG, 100, fos)
                                        ExportImageFormat.JPEG -> bmp.compress(Bitmap.CompressFormat.JPEG, 95, fos)
                                    }
                                }
                                rendered.add(
                                    HighResRenderedPage(
                                        id = outFile.name,
                                        pageNumber = pageNo1,
                                        filePath = outFile.absolutePath,
                                        widthPx = widthPx,
                                        heightPx = heightPx,
                                        sizeBytes = outFile.length(),
                                        format = format,
                                        isSelected = true
                                    )
                                )
                            } catch (e: Throwable) {
                                outFile.delete()
                                throw e
                            } finally {
                                if (!bmp.isRecycled) bmp.recycle()
                            }
                        }
                    }
                }
            }
        } catch (oom: OutOfMemoryError) {
            Log.e(TAG, "renderHighResPages OOM", oom)
            CrashGuard.recordException(context, "PDF HD Görsel Dönüştürme OOM", oom)
        } catch (e: Exception) {
            Log.e(TAG, "renderHighResPages failed", e)
            CrashGuard.recordException(context, "PDF HD Görsel Dönüştürme", e)
        }
        return rendered
    }

    fun saveToGallery(context: Context, items: List<HighResRenderedPage>): Int {
        var count = 0
        val resolver = context.contentResolver
        items.forEachIndexed { idx, item ->
            val src = File(item.filePath)
            if (!src.exists()) return@forEachIndexed
            val values = ContentValues().apply {
                put(
                    MediaStore.Images.Media.DISPLAY_NAME,
                    "docscanner_hires_p${item.pageNumber}_${idx + 1}_${System.currentTimeMillis()}.${item.format.ext}"
                )
                put(MediaStore.Images.Media.MIME_TYPE, item.format.mimeType)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/docscanner")
                    put(MediaStore.Images.Media.IS_PENDING, 1)
                }
            }
            val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values) ?: return@forEachIndexed
            try {
                resolver.openOutputStream(uri)?.use { out ->
                    FileInputStream(src).use { input -> input.copyTo(out) }
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    values.clear()
                    values.put(MediaStore.Images.Media.IS_PENDING, 0)
                    resolver.update(uri, values, null, null)
                }
                count++
            } catch (e: Exception) {
                Log.e(TAG, "saveToGallery failed", e)
                CrashGuard.recordException(context, "PDF Görsel Galeri Kaydı", e)
                resolver.delete(uri, null, null)
            }
        }
        return count
    }

    fun createZipArchive(context: Context, items: List<HighResRenderedPage>, baseName: String): File? {
        if (items.isEmpty()) return null
        return try {
            val exportDir = DocumentImageProcessor.getExportDir(context)
            val safeBase = baseName
                .replace(Regex("[/\\\\:*?\"<>|]"), "_")
                .replace(Regex("\\.pdf$", RegexOption.IGNORE_CASE), "")
                .trim()
                .ifBlank { "PDF_Gorseller" }
                .take(40)
            val zipFile = File(exportDir, "${safeBase}_HD_${System.currentTimeMillis()}.zip")
            ZipOutputStream(FileOutputStream(zipFile)).use { zos ->
                items.forEach { item ->
                    val file = File(item.filePath)
                    if (!file.exists()) return@forEach
                    val entryName = "${safeBase}_sayfa_${item.pageNumber.toString().padStart(3, '0')}.${item.format.ext}"
                    zos.putNextEntry(ZipEntry(entryName))
                    FileInputStream(file).use { input -> input.copyTo(zos) }
                    zos.closeEntry()
                }
            }
            zipFile
        } catch (e: Exception) {
            Log.e(TAG, "createZipArchive failed", e)
            CrashGuard.recordException(context, "PDF HD Görsel ZIP", e)
            null
        }
    }

    fun shareImages(context: Context, items: List<HighResRenderedPage>) {
        if (items.isEmpty()) return
        val uris = ArrayList(
            items.mapNotNull { item ->
                val f = File(item.filePath)
                if (!f.exists()) null
                else runCatching {
                    FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", f)
                }.getOrNull()
            }
        )
        if (uris.isEmpty()) return
        val mime = if (items.all { it.format == ExportImageFormat.PNG }) "image/png" else "image/jpeg"
        val intent = if (uris.size == 1) {
            Intent(Intent.ACTION_SEND).apply {
                type = mime
                putExtra(Intent.EXTRA_STREAM, uris.first())
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
        } else {
            Intent(Intent.ACTION_SEND_MULTIPLE).apply {
                type = mime
                putParcelableArrayListExtra(Intent.EXTRA_STREAM, uris)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
        }
        safeStartActivity(
            context = context,
            intent = Intent.createChooser(intent, "Yüksek Çözünürlüklü Görselleri Paylaş").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            },
            source = "PDF HD Görsel Paylaşım",
            fallbackMessage = "Görselleri paylaşacak uygulama bulunamadı."
        )
    }

    private fun resolveDisplayName(context: Context, uri: Uri): String {
        runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                if (c.moveToFirst()) {
                    val idx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0) {
                        val name = c.getString(idx)
                        if (!name.isNullOrBlank()) return name
                    }
                }
            }
        }
        return uri.lastPathSegment?.substringAfterLast('/') ?: "Belge.pdf"
    }
}
