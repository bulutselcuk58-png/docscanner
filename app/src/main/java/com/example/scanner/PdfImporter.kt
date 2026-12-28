package com.example.scanner

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.net.Uri
import android.os.ParcelFileDescriptor
import android.provider.OpenableColumns
import android.graphics.pdf.PdfRenderer
import com.example.core.CrashGuard
import java.io.File
import java.io.FileOutputStream
import java.util.UUID
import kotlin.math.min

/**
 * Imports PDF files from Android SAF URIs using the built-in PdfRenderer and rasterizes
 * each page into crisp, editable JPEGs inside filesDir/scans/.
 */
object PdfImporter {

    private const val MAX_PDF_BYTES = 80L * 1024L * 1024L // 80 MB safety cap
    private const val MAX_PAGES = 50
    private const val MAX_RENDER_DIM = 2000

    data class ImportedPdfResult(
        val suggestedTitle: String,
        val pagePaths: List<String>,
        val totalSourcePages: Int,
        val truncated: Boolean
    )

    fun importPdfPages(
        context: Context,
        uri: Uri,
        jpegQuality: Int = 88,
        onProgress: (current: Int, total: Int) -> Unit = { _, _ -> }
    ): ImportedPdfResult {
        val suggestedTitle = queryDisplayName(context, uri)
            ?.removeSuffix(".pdf")
            ?.removeSuffix(".PDF")
            ?.trim()
            ?.take(60)
            .orEmpty()

        val tempPdf = File(
            DocumentImageProcessor.getTempDir(context),
            "imp_src_${UUID.randomUUID()}.pdf"
        )

        try {
            var copiedBytes = 0L
            val input = context.contentResolver.openInputStream(uri)
                ?: throw IllegalStateException("PDF dosyası açılamadı.")
            input.use { src ->
                FileOutputStream(tempPdf).use { dst ->
                    val buffer = ByteArray(16 * 1024)
                    while (true) {
                        val read = src.read(buffer)
                        if (read <= 0) break
                        copiedBytes += read
                        if (copiedBytes > MAX_PDF_BYTES) {
                            throw IllegalArgumentException("PDF dosyası çok büyük (en fazla 80 MB).")
                        }
                        dst.write(buffer, 0, read)
                    }
                }
            }
            if (copiedBytes == 0L) {
                throw IllegalStateException("PDF dosyası boş.")
            }

            val scansDir = DocumentImageProcessor.getScansDir(context)
            val savedPaths = mutableListOf<String>()
            var totalSourcePages = 0
            var truncated = false

            val pfd = ParcelFileDescriptor.open(tempPdf, ParcelFileDescriptor.MODE_READ_ONLY)
            pfd.use { descriptor ->
                val renderer = PdfRenderer(descriptor)
                renderer.use { pdf ->
                    totalSourcePages = pdf.pageCount
                    if (totalSourcePages <= 0) {
                        throw IllegalStateException("PDF içinde sayfa bulunamadı.")
                    }
                    val importCount = min(totalSourcePages, MAX_PAGES)
                    truncated = totalSourcePages > MAX_PAGES

                    for (index in 0 until importCount) {
                        onProgress(index + 1, importCount)
                        pdf.openPage(index).use { page ->
                            val targetScale = min(
                                MAX_RENDER_DIM.toFloat() / page.width.coerceAtLeast(1),
                                MAX_RENDER_DIM.toFloat() / page.height.coerceAtLeast(1)
                            ).coerceIn(1.0f, 3.0f)
                            val (outW, outH) = PdfHighResImageHelper.computeSafePdfRenderSize(
                                pageWidthPts = page.width,
                                pageHeightPts = page.height,
                                targetScale = targetScale,
                                maxDimPx = MAX_RENDER_DIM
                            )

                            val bitmap = Bitmap.createBitmap(outW, outH, Bitmap.Config.ARGB_8888)
                            try {
                                val canvas = Canvas(bitmap)
                                canvas.drawColor(Color.WHITE)
                                page.render(
                                    bitmap,
                                    null,
                                    null,
                                    PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY
                                )
                                val outFile = DocumentImageProcessor.saveBitmapAsJpeg(
                                    bitmap = bitmap,
                                    directory = scansDir,
                                    prefix = "pdf_p${index + 1}",
                                    quality = jpegQuality
                                )
                                savedPaths.add(outFile.absolutePath)
                            } finally {
                                bitmap.recycle()
                            }
                        }
                    }
                }
            }

            return ImportedPdfResult(
                suggestedTitle = suggestedTitle,
                pagePaths = savedPaths,
                totalSourcePages = totalSourcePages,
                truncated = truncated
            )
        } catch (e: Throwable) {
            CrashGuard.recordException(context, "PDF İçe Aktarma", e)
            throw e
        } finally {
            runCatching { tempPdf.delete() }
        }
    }

    private fun queryDisplayName(context: Context, uri: Uri): String? {
        return runCatching {
            context.contentResolver.query(
                uri,
                arrayOf(OpenableColumns.DISPLAY_NAME),
                null,
                null,
                null
            )?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0) cursor.getString(idx) else null
                } else null
            }
        }.onFailure { err ->
            CrashGuard.recordException(context, "PDF Dosya Adı Okuma", err)
        }.getOrNull()
    }
}
