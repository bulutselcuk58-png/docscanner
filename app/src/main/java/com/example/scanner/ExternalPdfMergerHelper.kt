package com.example.scanner

import android.content.Context
import android.net.Uri
import android.util.Log
import com.example.core.CrashGuard
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.encryption.InvalidPasswordException
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

sealed interface ExternalPdfMergeResult {
    data class Success(
        val outputFile: File,
        val totalPages: Int,
        val sizeBytes: Long
    ) : ExternalPdfMergeResult

    data class Error(val message: String) : ExternalPdfMergeResult
}

fun sanitizeMergedPdfOutputName(raw: String): String {
    return raw
        .trim()
        .removeSuffix(".pdf")
        .removeSuffix(".PDF")
        .replace(Regex("[/\\\\]+"), " ")
        .replace(Regex("[^a-zA-Z0-9çÇğĞıİöÖşŞüÜ _-]"), "")
        .trim()
        .replace(Regex("\\s+"), "_")
        .ifBlank { "Birlestirilmis_PDF" }
        .take(40)
}

object ExternalPdfMergerHelper {

    private const val TAG = "ExternalPdfMerger"

    private fun workDir(context: Context): File {
        val dir = File(context.cacheDir, "pdf_merger")
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    fun importPdfItems(
        context: Context,
        uris: List<Uri>
    ): Pair<List<ExternalPdfMergeItem>, List<String>> {
        try {
            PDFBoxResourceLoader.init(context.applicationContext)
        } catch (t: Throwable) {
            CrashGuard.recordException(context, "PDF Birleştirici Başlatma", t)
            return emptyList<ExternalPdfMergeItem>() to listOf("PDF motoru başlatılamadı.")
        }
        val dir = workDir(context)
        val added = mutableListOf<ExternalPdfMergeItem>()
        val errors = mutableListOf<String>()

        for (uri in uris) {
            val displayName = PdfSecurityHelper.resolveDisplayName(context, uri)
            val tempFile = File(dir, "merge_src_${UUID.randomUUID().toString().take(8)}.pdf")
            try {
                val stream = context.contentResolver.openInputStream(uri)
                if (stream == null) {
                    errors.add("$displayName açılamadı.")
                    continue
                }
                stream.use { input ->
                    FileOutputStream(tempFile).use { output -> input.copyTo(output) }
                }
                val (isEncrypted, pageCount) = PDDocument.load(tempFile).use { doc ->
                    doc.isEncrypted to doc.numberOfPages
                }
                if (isEncrypted) {
                    tempFile.delete()
                    errors.add("$displayName şifre korumalı. Önce şifresini kaldırın.")
                    continue
                }
                if (pageCount <= 0) {
                    tempFile.delete()
                    errors.add("$displayName boş görünüyor.")
                    continue
                }
                added.add(
                    ExternalPdfMergeItem(
                        id = UUID.randomUUID().toString().take(10),
                        tempPath = tempFile.absolutePath,
                        displayName = displayName,
                        pageCount = pageCount,
                        sizeBytes = tempFile.length()
                    )
                )
            } catch (_: InvalidPasswordException) {
                tempFile.delete()
                errors.add("$displayName şifre korumalı. Önce şifresini kaldırın.")
            } catch (e: SecurityException) {
                Log.e(TAG, "Permission denied reading $displayName", e)
                CrashGuard.recordException(context, "PDF Birleştirici İzin Hatası", e)
                tempFile.delete()
                errors.add("$displayName için okuma izni alınamadı.")
            } catch (oom: OutOfMemoryError) {
                Log.e(TAG, "OOM importing $displayName", oom)
                CrashGuard.recordException(context, "PDF Birleştirici Bellek Hatası", oom)
                tempFile.delete()
                errors.add("$displayName bellek sınırını aştı.")
            } catch (e: Exception) {
                Log.e(TAG, "importPdfItem failed for $displayName", e)
                CrashGuard.recordException(context, "PDF Birleştirici Dosya Yükleme", e)
                tempFile.delete()
                errors.add("$displayName okunamadı.")
            }
        }
        return added to errors
    }

    fun mergeItems(
        context: Context,
        items: List<ExternalPdfMergeItem>,
        outputName: String
    ): ExternalPdfMergeResult {
        if (items.size < 2) {
            return ExternalPdfMergeResult.Error("Birleştirmek için en az 2 PDF dosyası ekleyin.")
        }
        val safeName = sanitizeMergedPdfOutputName(outputName)
        val outFile = File(DocumentImageProcessor.getExportDir(context), "${safeName}_${System.currentTimeMillis()}.pdf")

        return try {
            PDFBoxResourceLoader.init(context.applicationContext)
            var totalPages = 0
            val openSources = mutableListOf<PDDocument>()
            try {
                PDDocument().use { dstDoc ->
                    for (item in items) {
                        val file = File(item.tempPath)
                        if (!file.exists()) continue
                        val srcDoc = PDDocument.load(file)
                        openSources.add(srcDoc)
                        for (i in 0 until srcDoc.numberOfPages) {
                            dstDoc.importPage(srcDoc.getPage(i))
                            totalPages++
                        }
                    }
                    if (totalPages == 0) {
                        outFile.delete()
                        return ExternalPdfMergeResult.Error("Birleştirilecek geçerli sayfa bulunamadı.")
                    }
                    dstDoc.save(outFile)
                }
            } finally {
                openSources.forEach { runCatching { it.close() } }
            }
            ExternalPdfMergeResult.Success(
                outputFile = outFile,
                totalPages = totalPages,
                sizeBytes = outFile.length()
            )
        } catch (oom: OutOfMemoryError) {
            Log.e(TAG, "mergeItems OOM", oom)
            CrashGuard.recordException(context, "PDF Birleştirme Bellek Hatası", oom)
            outFile.delete()
            ExternalPdfMergeResult.Error("PDF dosyaları çok büyük olduğu için bellek yetersiz kaldı.")
        } catch (e: Exception) {
            Log.e(TAG, "mergeItems failed", e)
            CrashGuard.recordException(context, "PDF Birleştirme İşlemi", e)
            outFile.delete()
            ExternalPdfMergeResult.Error(e.localizedMessage ?: "PDF dosyaları birleştirilemedi.")
        }
    }
}
