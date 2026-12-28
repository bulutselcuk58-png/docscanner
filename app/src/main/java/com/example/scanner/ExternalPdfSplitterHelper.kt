package com.example.scanner

import android.content.Context
import android.net.Uri
import android.util.Log
import com.example.core.CrashGuard
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import com.tom_roush.pdfbox.pdmodel.PDDocument
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.util.UUID
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

sealed interface PdfSplitLoadResult {
    data class Success(
        val tempPdfPath: String,
        val displayName: String,
        val pageCount: Int,
        val sizeBytes: Long
    ) : PdfSplitLoadResult

    data class Error(val message: String) : PdfSplitLoadResult
}

sealed interface PdfSplitOutputResult {
    data class Success(
        val outputFile: File,
        val isZip: Boolean,
        val mimeType: String,
        val partCount: Int,
        val extractedPageCount: Int,
        val sizeBytes: Long
    ) : PdfSplitOutputResult

    data class Error(val message: String) : PdfSplitOutputResult
}

object ExternalPdfSplitterHelper {

    private const val TAG = "ExternalPdfSplitter"

    private fun workDir(context: Context): File {
        val dir = File(context.cacheDir, "pdf_splitter")
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    fun loadPdf(context: Context, uri: Uri): PdfSplitLoadResult {
        val displayName = PdfSecurityHelper.resolveDisplayName(context, uri)
        val tempFile = File(workDir(context), "split_src_${UUID.randomUUID().toString().take(8)}.pdf")
        return try {
            PDFBoxResourceLoader.init(context.applicationContext)
            val stream = context.contentResolver.openInputStream(uri)
                ?: return PdfSplitLoadResult.Error("Seçilen PDF dosyası açılamadı.")
            stream.use { input ->
                FileOutputStream(tempFile).use { output -> input.copyTo(output) }
            }
            val (isEncrypted, pageCount) = PDDocument.load(tempFile).use { doc ->
                doc.isEncrypted to doc.numberOfPages
            }
            if (isEncrypted) {
                tempFile.delete()
                return PdfSplitLoadResult.Error("Bu PDF şifre korumalı. Önce şifresini kaldırın.")
            }
            if (pageCount <= 0) {
                tempFile.delete()
                return PdfSplitLoadResult.Error("Bu PDF dosyasında sayfa bulunamadı.")
            }
            PdfSplitLoadResult.Success(
                tempPdfPath = tempFile.absolutePath,
                displayName = displayName,
                pageCount = pageCount,
                sizeBytes = tempFile.length()
            )
        } catch (e: SecurityException) {
            tempFile.delete()
            PdfSplitLoadResult.Error("Bu PDF şifre korumalı veya erişilemiyor.")
        } catch (oom: OutOfMemoryError) {
            Log.e(TAG, "loadPdf OOM", oom)
            CrashGuard.recordException(context, "PDF Bölücü Yükleme OOM", oom)
            tempFile.delete()
            PdfSplitLoadResult.Error("PDF dosyası bellek sınırı için çok büyük.")
        } catch (e: Exception) {
            Log.e(TAG, "loadPdf failed", e)
            CrashGuard.recordException(context, "PDF Bölücü Yükleme", e)
            tempFile.delete()
            PdfSplitLoadResult.Error("PDF okunamadı. Geçerli bir PDF seçin.")
        }
    }

    /**
     * Parses expressions like "1-3, 5, 8-10" into sorted unique 1-based page numbers within 1..maxPage.
     */
    fun parsePageRange(spec: String, maxPage: Int): List<Int> {
        if (spec.isBlank() || maxPage <= 0) return emptyList()
        val result = linkedSetOf<Int>()
        val parts = spec.split(',', ';', ' ').map { it.trim() }.filter { it.isNotEmpty() }
        for (part in parts) {
            if (part.contains('-')) {
                val bounds = part.split('-').map { it.trim() }
                if (bounds.size != 2) continue
                val start = bounds[0].toIntOrNull() ?: continue
                val end = bounds[1].toIntOrNull() ?: continue
                val low = minOf(start, end).coerceIn(1, maxPage)
                val high = maxOf(start, end).coerceIn(1, maxPage)
                for (p in low..high) result.add(p)
            } else {
                val p = part.toIntOrNull() ?: continue
                if (p in 1..maxPage) result.add(p)
            }
        }
        return result.toList()
    }

    fun sanitizeName(raw: String, fallback: String): String {
        val trimmed = raw.trim()
        val withoutExt = when {
            trimmed.endsWith(".pdf", ignoreCase = true) -> trimmed.dropLast(4)
            trimmed.endsWith(".zip", ignoreCase = true) -> trimmed.dropLast(4)
            else -> trimmed
        }
        return withoutExt
            .replace(Regex("[/\\\\]+"), " ")
            .replace(Regex("[^a-zA-Z0-9çÇğĞıİöÖşŞüÜ _-]"), "")
            .trim()
            .replace(Regex("\\s+"), "_")
            .trim('_')
            .ifBlank { fallback }
            .take(36)
    }

    fun extractPageRange(
        context: Context,
        sourcePdfPath: String,
        rangeSpec: String,
        totalPages: Int,
        outputName: String
    ): PdfSplitOutputResult {
        val pages = parsePageRange(rangeSpec, totalPages)
        if (pages.isEmpty()) {
            return PdfSplitOutputResult.Error("Geçerli bir sayfa aralığı girin (örn. 1-3, 5).")
        }
        val srcFile = File(sourcePdfPath)
        if (!srcFile.exists()) {
            return PdfSplitOutputResult.Error("Kaynak PDF bulunamadı. Lütfen yeniden seçin.")
        }
        val safeName = sanitizeName(outputName, "Secilen_Sayfalar")
        val outFile = File(DocumentImageProcessor.getExportDir(context), "${safeName}_${System.currentTimeMillis()}.pdf")

        return try {
            PDFBoxResourceLoader.init(context.applicationContext)
            PDDocument.load(srcFile).use { srcDoc ->
                PDDocument().use { dstDoc ->
                    for (oneBased in pages) {
                        val idx = oneBased - 1
                        if (idx in 0 until srcDoc.numberOfPages) {
                            dstDoc.importPage(srcDoc.getPage(idx))
                        }
                    }
                    if (dstDoc.numberOfPages == 0) {
                        outFile.delete()
                        return PdfSplitOutputResult.Error("Seçilen aralıkta geçerli sayfa bulunamadı.")
                    }
                    dstDoc.save(outFile)
                }
            }
            PdfSplitOutputResult.Success(
                outputFile = outFile,
                isZip = false,
                mimeType = "application/pdf",
                partCount = 1,
                extractedPageCount = pages.size,
                sizeBytes = outFile.length()
            )
        } catch (e: SecurityException) {
            outFile.delete()
            PdfSplitOutputResult.Error("Bu PDF şifre korumalı veya erişilemiyor.")
        } catch (oom: OutOfMemoryError) {
            Log.e(TAG, "extractPageRange OOM", oom)
            CrashGuard.recordException(context, "PDF Aralık Çıkarma OOM", oom)
            outFile.delete()
            PdfSplitOutputResult.Error("Bellek yetersizliği nedeniyle sayfalar çıkarılamadı.")
        } catch (e: Exception) {
            Log.e(TAG, "extractPageRange failed", e)
            CrashGuard.recordException(context, "PDF Aralık Çıkarma", e)
            outFile.delete()
            PdfSplitOutputResult.Error(e.localizedMessage ?: "Sayfalar çıkarılamadı.")
        }
    }

    fun splitEveryNPages(
        context: Context,
        sourcePdfPath: String,
        pagesPerPart: Int,
        outputName: String
    ): PdfSplitOutputResult {
        val chunkSize = pagesPerPart.coerceAtLeast(1)
        val srcFile = File(sourcePdfPath)
        if (!srcFile.exists()) {
            return PdfSplitOutputResult.Error("Kaynak PDF bulunamadı. Lütfen yeniden seçin.")
        }
        val safeBase = sanitizeName(outputName, "Bolunmus_PDF")
        val tempParts = mutableListOf<File>()
        val zipFile = File(DocumentImageProcessor.getExportDir(context), "${safeBase}_parcalar_${System.currentTimeMillis()}.zip")

        return try {
            PDFBoxResourceLoader.init(context.applicationContext)
            val totalPages: Int
            PDDocument.load(srcFile).use { srcDoc ->
                totalPages = srcDoc.numberOfPages
                if (totalPages <= 0) {
                    return PdfSplitOutputResult.Error("Kaynak PDF boş.")
                }
                var partIdx = 1
                var startIdx = 0
                while (startIdx < totalPages) {
                    val endIdx = minOf(startIdx + chunkSize, totalPages)
                    val partFile = File(
                        workDir(context),
                        "${safeBase}_parca_${partIdx}_s${startIdx + 1}-${endIdx}.pdf"
                    )
                    PDDocument().use { dstDoc ->
                        for (i in startIdx until endIdx) {
                            dstDoc.importPage(srcDoc.getPage(i))
                        }
                        dstDoc.save(partFile)
                    }
                    tempParts.add(partFile)
                    startIdx = endIdx
                    partIdx++
                }
            }

            if (tempParts.size == 1) {
                val singleOut = File(DocumentImageProcessor.getExportDir(context), "${safeBase}_${System.currentTimeMillis()}.pdf")
                tempParts.first().copyTo(singleOut, overwrite = true)
                tempParts.forEach { it.delete() }
                return PdfSplitOutputResult.Success(
                    outputFile = singleOut,
                    isZip = false,
                    mimeType = "application/pdf",
                    partCount = 1,
                    extractedPageCount = totalPages,
                    sizeBytes = singleOut.length()
                )
            }

            ZipOutputStream(BufferedOutputStream(FileOutputStream(zipFile))).use { zos ->
                for (part in tempParts) {
                    zos.putNextEntry(ZipEntry(part.name))
                    FileInputStream(part).use { it.copyTo(zos) }
                    zos.closeEntry()
                }
            }
            tempParts.forEach { it.delete() }

            PdfSplitOutputResult.Success(
                outputFile = zipFile,
                isZip = true,
                mimeType = "application/zip",
                partCount = tempParts.size,
                extractedPageCount = totalPages,
                sizeBytes = zipFile.length()
            )
        } catch (e: SecurityException) {
            tempParts.forEach { it.delete() }
            zipFile.delete()
            PdfSplitOutputResult.Error("Bu PDF şifre korumalı veya erişilemiyor.")
        } catch (oom: OutOfMemoryError) {
            Log.e(TAG, "splitEveryNPages OOM", oom)
            CrashGuard.recordException(context, "PDF Sayfa Bölme OOM", oom)
            tempParts.forEach { it.delete() }
            zipFile.delete()
            PdfSplitOutputResult.Error("Bellek yetersizliği nedeniyle PDF bölünemedi.")
        } catch (e: Exception) {
            Log.e(TAG, "splitEveryNPages failed", e)
            CrashGuard.recordException(context, "PDF Sayfa Bölme", e)
            tempParts.forEach { it.delete() }
            zipFile.delete()
            PdfSplitOutputResult.Error(e.localizedMessage ?: "PDF bölünemedi.")
        }
    }
}
