package com.example.scanner

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.ParcelFileDescriptor
import android.provider.MediaStore
import android.util.Log
import com.example.core.CrashGuard
import com.example.core.safeStartActivity
import androidx.core.content.FileProvider
import com.example.data.DocumentWithPages
import com.example.security.VaultSecurityManager
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.PDResources
import com.tom_roush.pdfbox.pdmodel.graphics.form.PDFormXObject
import com.tom_roush.pdfbox.pdmodel.graphics.image.PDImageXObject
import com.tom_roush.pdfbox.text.PDFTextStripper
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.OutputStreamWriter
import java.util.UUID
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

data class ExtractedPdfImage(
    val id: String,
    val filePath: String,
    val pageNumber: Int,
    val width: Int,
    val height: Int,
    val sizeBytes: Long,
    val isRenderedPage: Boolean
)

object PdfImageExtractor {

    private const val TAG = "PdfImageExtractor"

    private fun extractDir(context: Context): File {
        val dir = File(context.cacheDir, "pdf_images")
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    fun extractEmbeddedImagesFromUri(context: Context, uri: Uri): List<ExtractedPdfImage> {
        val outDir = extractDir(context)
        val results = mutableListOf<ExtractedPdfImage>()
        try {
            PDFBoxResourceLoader.init(context.applicationContext)
            val stream = context.contentResolver.openInputStream(uri) ?: return emptyList()
            stream.use { input ->
                PDDocument.load(input).use { doc ->
                    var globalIndex = 0
                    for (pageIdx in 0 until doc.numberOfPages) {
                        val page = doc.getPage(pageIdx)
                        val resources = page.resources ?: continue
                        val visited = mutableSetOf<String>()
                        collectImagesRecursive(resources, visited) { pdImage ->
                            val bmp = runCatching { pdImage.image }.getOrNull() ?: return@collectImagesRecursive
                            try {
                                if (bmp.width < 24 || bmp.height < 24) return@collectImagesRecursive
                                globalIndex++
                                val outFile = File(
                                    outDir,
                                    "pdf_img_p${pageIdx + 1}_${globalIndex}_${UUID.randomUUID().toString().take(5)}.jpg"
                                )
                                FileOutputStream(outFile).use { fos ->
                                    bmp.compress(Bitmap.CompressFormat.JPEG, 92, fos)
                                }
                                results.add(
                                    ExtractedPdfImage(
                                        id = outFile.name,
                                        filePath = outFile.absolutePath,
                                        pageNumber = pageIdx + 1,
                                        width = bmp.width,
                                        height = bmp.height,
                                        sizeBytes = outFile.length(),
                                        isRenderedPage = false
                                    )
                                )
                            } finally {
                                if (!bmp.isRecycled) bmp.recycle()
                            }
                        }
                    }
                }
            }
        } catch (e: OutOfMemoryError) {
            Log.e(TAG, "extractEmbeddedImagesFromUri OOM", e)
            CrashGuard.recordException(context, "PDF Gömülü Görsel Bellek Sınırı", e)
        } catch (e: Exception) {
            Log.e(TAG, "extractEmbeddedImagesFromUri failed", e)
            CrashGuard.recordException(context, "PDF Gömülü Görsel Çıkarma", e)
        }
        return results
    }

    private fun collectImagesRecursive(
        resources: PDResources,
        visited: MutableSet<String>,
        onImage: (PDImageXObject) -> Unit
    ) {
        val names = resources.xObjectNames ?: return
        for (name in names) {
            val xObj = runCatching { resources.getXObject(name) }.getOrNull() ?: continue
            val key = "${name.name}_${System.identityHashCode(xObj)}"
            if (!visited.add(key)) continue
            when (xObj) {
                is PDImageXObject -> onImage(xObj)
                is PDFormXObject -> xObj.resources?.let { collectImagesRecursive(it, visited, onImage) }
            }
        }
    }

    fun renderPdfPagesFromUri(context: Context, uri: Uri, maxPages: Int = 50): List<ExtractedPdfImage> {
        val outDir = extractDir(context)
        val results = mutableListOf<ExtractedPdfImage>()
        val tempPdf = File(context.cacheDir, "tmp_render_${UUID.randomUUID().toString().take(6)}.pdf")
        try {
            val input = context.contentResolver.openInputStream(uri) ?: return emptyList()
            input.use { src ->
                FileOutputStream(tempPdf).use { dst -> src.copyTo(dst) }
            }
            ParcelFileDescriptor.open(tempPdf, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                PdfRenderer(pfd).use { renderer ->
                    val count = minOf(renderer.pageCount, maxPages)
                    for (i in 0 until count) {
                        renderer.openPage(i).use { page ->
                            val scale = (1400f / maxOf(page.width, page.height).coerceAtLeast(1)).coerceIn(1f, 2.5f)
                            val w = (page.width * scale).toInt().coerceAtLeast(1)
                            val h = (page.height * scale).toInt().coerceAtLeast(1)
                            val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
                            try {
                                bmp.eraseColor(Color.WHITE)
                                page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                                val outFile = File(
                                    outDir,
                                    "pdf_page_${i + 1}_${UUID.randomUUID().toString().take(5)}.jpg"
                                )
                                FileOutputStream(outFile).use { fos ->
                                    bmp.compress(Bitmap.CompressFormat.JPEG, 92, fos)
                                }
                                results.add(
                                    ExtractedPdfImage(
                                        id = outFile.name,
                                        filePath = outFile.absolutePath,
                                        pageNumber = i + 1,
                                        width = w,
                                        height = h,
                                        sizeBytes = outFile.length(),
                                        isRenderedPage = true
                                    )
                                )
                            } finally {
                                if (!bmp.isRecycled) bmp.recycle()
                            }
                        }
                    }
                }
            }
        } catch (e: OutOfMemoryError) {
            Log.e(TAG, "renderPdfPagesFromUri OOM", e)
            CrashGuard.recordException(context, "PDF Sayfa Görsel Bellek Sınırı", e)
        } catch (e: Exception) {
            Log.e(TAG, "renderPdfPagesFromUri failed", e)
            CrashGuard.recordException(context, "PDF Sayfa Görsel Oluşturma", e)
        } finally {
            tempPdf.delete()
        }
        return results
    }

    fun extractFromDocument(context: Context, docWithPages: DocumentWithPages): List<ExtractedPdfImage> {
        val outDir = extractDir(context)
        return docWithPages.sortedPages.mapIndexedNotNull { idx, page ->
            val readable = VaultSecurityManager.resolveReadablePath(context, page.processedPath)
            val src = File(readable)
            if (!src.exists()) return@mapIndexedNotNull null
            val outFile = File(
                outDir,
                "doc_${docWithPages.document.id}_p${idx + 1}_${UUID.randomUUID().toString().take(5)}.jpg"
            )
            src.copyTo(outFile, overwrite = true)
            val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(outFile.absolutePath, boundsOpts)
            ExtractedPdfImage(
                id = outFile.name,
                filePath = outFile.absolutePath,
                pageNumber = idx + 1,
                width = boundsOpts.outWidth.coerceAtLeast(0),
                height = boundsOpts.outHeight.coerceAtLeast(0),
                sizeBytes = outFile.length(),
                isRenderedPage = true
            )
        }
    }

    fun saveImagesToGallery(context: Context, images: List<ExtractedPdfImage>): Int {
        var savedCount = 0
        val resolver = context.contentResolver
        images.forEachIndexed { idx, img ->
            val file = File(img.filePath)
            if (!file.exists()) return@forEachIndexed
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, "docscanner_p${img.pageNumber}_${idx + 1}_${System.currentTimeMillis()}.jpg")
                put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/docscanner")
                    put(MediaStore.Images.Media.IS_PENDING, 1)
                }
            }
            val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values) ?: return@forEachIndexed
            try {
                resolver.openOutputStream(uri)?.use { out ->
                    FileInputStream(file).use { input -> input.copyTo(out) }
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    values.clear()
                    values.put(MediaStore.Images.Media.IS_PENDING, 0)
                    resolver.update(uri, values, null, null)
                }
                savedCount++
            } catch (e: Exception) {
                Log.e(TAG, "Failed saving extracted image to gallery", e)
                CrashGuard.recordException(context, "Çıkarılan Görsel Galeri Kaydı", e)
                resolver.delete(uri, null, null)
            }
        }
        return savedCount
    }

    fun shareImages(context: Context, images: List<ExtractedPdfImage>) {
        if (images.isEmpty()) return
        val uris = ArrayList(
            images.mapNotNull { img ->
                val f = File(img.filePath)
                if (!f.exists()) null
                else runCatching {
                    FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", f)
                }.getOrNull()
            }
        )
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
        val chooser = Intent.createChooser(intent, "Görselleri Paylaş").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        safeStartActivity(
            context = context,
            intent = chooser,
            source = "PDF Görsel Paylaşım",
            fallbackMessage = "Görselleri paylaşabilecek uygulama bulunamadı."
        )
    }

    fun shareImagesAsZip(context: Context, images: List<ExtractedPdfImage>, zipBaseName: String = "pdf_gorselleri"): Boolean {
        if (images.isEmpty()) return false
        return try {
            val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
            val safeName = zipBaseName.replace(Regex("[/\\\\:*?\"<>|]"), "_").trim().ifBlank { "pdf_gorselleri" }.take(50)
            val zipFile = File(exportDir, "${safeName}_${UUID.randomUUID().toString().take(6)}.zip")
            ZipOutputStream(FileOutputStream(zipFile)).use { zos ->
                images.forEachIndexed { idx, img ->
                    val f = File(img.filePath)
                    if (!f.exists()) return@forEachIndexed
                    val entryName = "sayfa_${img.pageNumber}_gorsel_${idx + 1}.jpg"
                    zos.putNextEntry(ZipEntry(entryName))
                    FileInputStream(f).use { input -> input.copyTo(zos) }
                    zos.closeEntry()
                }
            }
            PdfExporter.shareFile(context, zipFile, "application/zip", "Görselleri ZIP Olarak Paylaş")
            true
        } catch (e: Exception) {
            Log.e(TAG, "shareImagesAsZip failed", e)
            CrashGuard.recordException(context, "PDF Görsel ZIP Paylaşım", e)
            false
        }
    }

    fun extractTextPerPageFromUri(context: Context, uri: Uri, maxPages: Int = 80): List<ExtractedPdfPageText> {
        val results = mutableListOf<ExtractedPdfPageText>()
        try {
            PDFBoxResourceLoader.init(context.applicationContext)
            val stream = context.contentResolver.openInputStream(uri) ?: return emptyList()
            stream.use { input ->
                PDDocument.load(input).use { doc ->
                    val stripper = PDFTextStripper()
                    stripper.sortByPosition = true
                    val total = minOf(doc.numberOfPages, maxPages)
                    for (pageNum in 1..total) {
                        stripper.startPage = pageNum
                        stripper.endPage = pageNum
                        val raw = runCatching { stripper.getText(doc) }.getOrDefault("")
                        results.add(
                            ExtractedPdfPageText(
                                pageNumber = pageNum,
                                text = raw.trim()
                            )
                        )
                    }
                }
            }
        } catch (e: OutOfMemoryError) {
            Log.e(TAG, "extractTextPerPageFromUri OOM", e)
            CrashGuard.recordException(context, "PDF Metin Çıkarma Bellek Sınırı", e)
        } catch (e: Exception) {
            Log.e(TAG, "extractTextPerPageFromUri failed", e)
            CrashGuard.recordException(context, "PDF Sayfa Metin Çıkarma", e)
        }
        return results
    }

    fun extractTextPerPageFromDocument(docWithPages: DocumentWithPages): List<ExtractedPdfPageText> {
        val raw = docWithPages.document.extractedText.trim()
        if (raw.isEmpty()) return emptyList()
        val splitMarkers = Regex("(?m)^---\\s*Sayfa\\s+(\\d+)\\s*---\\s*$")
        val matches = splitMarkers.findAll(raw).toList()
        if (matches.isEmpty()) {
            return listOf(ExtractedPdfPageText(pageNumber = 1, text = raw))
        }
        val list = mutableListOf<ExtractedPdfPageText>()
        matches.forEachIndexed { idx, match ->
            val pageNum = match.groupValues.getOrNull(1)?.toIntOrNull() ?: (idx + 1)
            val start = match.range.last + 1
            val end = if (idx + 1 < matches.size) matches[idx + 1].range.first else raw.length
            val body = raw.substring(start, end).trim()
            if (body.isNotEmpty()) {
                list.add(ExtractedPdfPageText(pageNumber = pageNum, text = body))
            }
        }
        return if (list.isEmpty()) listOf(ExtractedPdfPageText(1, raw)) else list
    }

    fun shareExtractedTextFile(
        context: Context,
        text: String,
        baseName: String = "pdf_metin"
    ): Boolean {
        if (text.isBlank()) return false
        return try {
            val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
            val safeName = baseName.replace(Regex("[/\\\\:*?\"<>|]"), "_").trim().ifBlank { "pdf_metin" }.take(50)
            val txtFile = File(exportDir, "${safeName}_${UUID.randomUUID().toString().take(6)}.txt")
            OutputStreamWriter(FileOutputStream(txtFile), Charsets.UTF_8).use { writer ->
                writer.write(text)
            }
            PdfExporter.shareFile(context, txtFile, "text/plain", "Çıkarılan Metni Paylaş (.txt)")
            true
        } catch (e: Exception) {
            Log.e(TAG, "shareExtractedTextFile failed", e)
            CrashGuard.recordException(context, "PDF Metin Paylaşım", e)
            false
        }
    }

    fun saveExtractedTextToUri(context: Context, uri: Uri, text: String): Boolean {
        return try {
            val out = context.contentResolver.openOutputStream(uri) ?: return false
            OutputStreamWriter(out, Charsets.UTF_8).use { writer ->
                writer.write(text)
            }
            true
        } catch (e: Exception) {
            Log.e(TAG, "saveExtractedTextToUri failed", e)
            CrashGuard.recordException(context, "PDF Metin Kaydetme", e)
            false
        }
    }
}
