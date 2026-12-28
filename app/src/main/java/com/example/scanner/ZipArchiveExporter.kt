package com.example.scanner

import android.content.Context
import android.net.Uri
import android.util.Log
import com.example.core.CrashGuard
import com.example.data.DocumentWithPages
import com.example.security.VaultSecurityManager
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

sealed interface ZipExportResult {
    data class Success(
        val zipFile: File,
        val documentCount: Int,
        val entryCount: Int,
        val sizeBytes: Long
    ) : ZipExportResult

    data class Error(val message: String) : ZipExportResult
}

object ZipArchiveExporter {

    private const val TAG = "ZipArchiveExporter"

    fun createArchive(
        context: Context,
        documents: List<DocumentWithPages>,
        archiveName: String,
        includePdf: Boolean,
        includeTxt: Boolean,
        includeIndexCsv: Boolean,
        pageSize: PdfPageSize,
        onProgress: (current: Int, total: Int, label: String) -> Unit = { _, _, _ -> }
    ): ZipExportResult {
        if (documents.isEmpty()) {
            return ZipExportResult.Error("Arşivlemek için en az 1 belge seçin.")
        }
        if (!includePdf && !includeTxt && !includeIndexCsv) {
            return ZipExportResult.Error("En az bir dosya türü (PDF, TXT veya CSV) seçin.")
        }

        val safeArchiveName = sanitizeName(archiveName, "Belge_Arsivi")
        val outFile = File(
            DocumentImageProcessor.getExportDir(context),
            "${safeArchiveName}_${System.currentTimeMillis()}.zip"
        )
        val dateFmt = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.forLanguageTag("tr-TR"))
        val usedFolderNames = mutableSetOf<String>()
        var entryCount = 0

        return try {
            val csvRows = StringBuilder()
            csvRows.appendLine("Sira,Baslik,Kategori,SayfaSayisi,Firma,Tutar,Etiketler,OlusturmaTarihi,MetinVarMi")

            ZipOutputStream(BufferedOutputStream(FileOutputStream(outFile))).use { zos ->
                documents.forEachIndexed { idx, docWithPages ->
                    val doc = docWithPages.document
                    onProgress(idx + 1, documents.size, doc.title)

                    val baseFolder = "${String.format(Locale.US, "%02d", idx + 1)}_${sanitizeName(doc.title, "Belge")}"
                    var folderName = baseFolder
                    var suffix = 2
                    while (!usedFolderNames.add(folderName)) {
                        folderName = "${baseFolder}_$suffix"
                        suffix++
                    }

                    val catLabel = DocumentCategory.fromKey(doc.categoryKey).label
                    val pages = docWithPages.sortedPages

                    // 1. Export PDF
                    if (includePdf && pages.isNotEmpty()) {
                        val readablePaths = pages.map {
                            VaultSecurityManager.resolveReadablePath(context, it.processedPath)
                        }
                        val tempPdf = runCatching {
                            PdfExporter.generatePdf(
                                context = context,
                                title = doc.title,
                                imagePaths = readablePaths,
                                options = PdfExportOptions(
                                    pageSize = pageSize,
                                    compression = PdfCompressionPreset.BALANCED,
                                    includePageNumbers = true,
                                    watermarkEnabled = doc.watermarkText.isNotBlank(),
                                    watermarkText = doc.watermarkText
                                )
                            )
                        }.getOrNull()

                        if (tempPdf != null && tempPdf.exists()) {
                            val pdfEntryName = "$folderName/${sanitizeName(doc.title, "belge")}.pdf"
                            zos.putNextEntry(ZipEntry(pdfEntryName))
                            tempPdf.inputStream().use { input -> input.copyTo(zos) }
                            zos.closeEntry()
                            tempPdf.delete()
                            entryCount++
                        }
                    }

                    // 2. Export OCR / metadata TXT
                    if (includeTxt) {
                        val txtContent = buildString {
                            appendLine(doc.title)
                            appendLine("Kategori: $catLabel")
                            appendLine("Tarih: ${dateFmt.format(Date(doc.createdAt))}")
                            appendLine("Sayfa Sayısı: ${pages.size}")
                            if (doc.receiptMerchant.isNotBlank()) appendLine("Firma: ${doc.receiptMerchant}")
                            if (doc.receiptTotal.isNotBlank()) appendLine("Tutar: ${doc.receiptTotal} ${doc.receiptCurrency}")
                            if (doc.tagList.isNotEmpty()) appendLine("Etiketler: ${doc.tagList.joinToString(", ")}")
                            if (doc.extractedText.isNotBlank()) {
                                appendLine()
                                appendLine("— BELGE METNİ —")
                                appendLine(doc.extractedText.trim())
                            }
                        }.trim()
                        val txtEntryName = "$folderName/${sanitizeName(doc.title, "belge")}.txt"
                        zos.putNextEntry(ZipEntry(txtEntryName))
                        zos.write(txtContent.toByteArray(Charsets.UTF_8))
                        zos.closeEntry()
                        entryCount++
                    }

                    // Add CSV row
                    csvRows.appendLine(
                        listOf(
                            (idx + 1).toString(),
                            csvCell(doc.title),
                            csvCell(catLabel),
                            pages.size.toString(),
                            csvCell(doc.receiptMerchant),
                            csvCell(if (doc.receiptTotal.isNotBlank()) "${doc.receiptTotal} ${doc.receiptCurrency}" else ""),
                            csvCell(doc.tagList.joinToString("; ")),
                            csvCell(dateFmt.format(Date(doc.createdAt))),
                            if (doc.extractedText.isNotBlank()) "Evet" else "Hayir"
                        ).joinToString(",")
                    )
                }

                // 3. Export summary index.csv
                if (includeIndexCsv) {
                    zos.putNextEntry(ZipEntry("index.csv"))
                    // UTF-8 BOM for proper Turkish characters in Excel
                    zos.write(byteArrayOf(0xEF.toByte(), 0xBB.toByte(), 0xBF.toByte()))
                    zos.write(csvRows.toString().toByteArray(Charsets.UTF_8))
                    zos.closeEntry()
                    entryCount++
                }
            }

            if (entryCount == 0) {
                outFile.delete()
                return ZipExportResult.Error("Arşive eklenecek içerik bulunamadı.")
            }

            ZipExportResult.Success(
                zipFile = outFile,
                documentCount = documents.size,
                entryCount = entryCount,
                sizeBytes = outFile.length()
            )
        } catch (e: Exception) {
            Log.e(TAG, "createArchive failed", e)
            CrashGuard.recordException(context, "ZIP Arşiv Oluşturma", e)
            outFile.delete()
            ZipExportResult.Error(e.localizedMessage ?: "ZIP arşivi oluşturulamadı.")
        }
    }

    fun copyZipToUri(context: Context, zipFile: File, targetUri: Uri): Boolean {
        return try {
            context.contentResolver.openOutputStream(targetUri)?.use { out ->
                zipFile.inputStream().use { input -> input.copyTo(out) }
            } != null
        } catch (e: Exception) {
            Log.e(TAG, "copyZipToUri failed", e)
            CrashGuard.recordException(context, "ZIP Dosya Kaydetme", e)
            false
        }
    }

    private fun sanitizeName(raw: String, fallback: String): String {
        val cleaned = raw
            .replace(Regex("[^a-zA-Z0-9çÇğĞıİöÖşŞüÜ _-]"), "")
            .trim()
            .replace(Regex("\\s+"), "_")
            .take(40)
        return cleaned.ifBlank { fallback }
    }

    private fun csvCell(raw: String): String {
        val escaped = raw.replace("\"", "\"\"")
        return "\"$escaped\""
    }
}
