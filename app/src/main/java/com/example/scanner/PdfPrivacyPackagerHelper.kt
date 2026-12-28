package com.example.scanner

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import android.util.Log
import com.example.core.CrashGuard
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.PDDocumentInformation
import com.tom_roush.pdfbox.pdmodel.PDPage
import com.tom_roush.pdfbox.pdmodel.PDPageContentStream
import com.tom_roush.pdfbox.pdmodel.common.PDRectangle
import com.tom_roush.pdfbox.pdmodel.encryption.AccessPermission
import com.tom_roush.pdfbox.pdmodel.encryption.InvalidPasswordException
import com.tom_roush.pdfbox.pdmodel.encryption.StandardProtectionPolicy
import com.tom_roush.pdfbox.pdmodel.graphics.image.JPEGFactory
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.UUID
import kotlin.math.max

sealed interface PdfPrivacyInspectResult {
    data class Success(
        val tempSourcePath: String,
        val displayName: String,
        val pageCount: Int,
        val sizeBytes: Long,
        val metadataFields: List<PdfMetadataField>,
        val hasXmpMetadata: Boolean,
        val annotationCount: Int,
        val hasFormFields: Boolean,
        val isEncrypted: Boolean
    ) : PdfPrivacyInspectResult

    data class Error(val message: String) : PdfPrivacyInspectResult
}

sealed interface PdfPrivacyPackageResult {
    data class Success(
        val outputFile: File,
        val pageCount: Int,
        val sizeBytes: Long,
        val strippedMetadataCount: Int,
        val removedXmp: Boolean,
        val removedAnnotationCount: Int,
        val flattenedPages: Boolean,
        val passwordProtected: Boolean
    ) : PdfPrivacyPackageResult

    data class Error(val message: String) : PdfPrivacyPackageResult
}

object PdfPrivacyPackagerHelper {

    private const val TAG = "PdfPrivacyPackager"
    private const val MAX_FLATTEN_PAGES = 80
    private const val FLATTEN_MAX_PX = 1800

    private fun workDir(context: Context): File {
        val dir = File(context.cacheDir, "pdf_privacy")
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    fun inspectPdfUri(context: Context, uri: Uri): PdfPrivacyInspectResult {
        val displayName = PdfSecurityHelper.resolveDisplayName(context, uri)
        val tempFile = File(workDir(context), "priv_src_${UUID.randomUUID().toString().take(8)}.pdf")
        return try {
            val stream = context.contentResolver.openInputStream(uri)
                ?: return PdfPrivacyInspectResult.Error("Seçilen PDF dosyası açılamadı.")
            stream.use { input ->
                FileOutputStream(tempFile).use { output -> input.copyTo(output) }
            }
            inspectTempFile(context, tempFile, displayName)
        } catch (e: Exception) {
            Log.e(TAG, "inspectPdfUri failed", e)
            CrashGuard.recordException(context, "PDF Gizlilik İnceleme", e)
            tempFile.delete()
            PdfPrivacyInspectResult.Error("PDF okunamadı. Geçerli bir PDF seçin.")
        }
    }

    fun inspectPdfFile(context: Context, sourceFile: File, displayName: String): PdfPrivacyInspectResult {
        val tempFile = File(workDir(context), "priv_src_${UUID.randomUUID().toString().take(8)}.pdf")
        return try {
            sourceFile.inputStream().use { input ->
                FileOutputStream(tempFile).use { output -> input.copyTo(output) }
            }
            inspectTempFile(context, tempFile, displayName)
        } catch (e: Exception) {
            Log.e(TAG, "inspectPdfFile failed", e)
            CrashGuard.recordException(context, "PDF Gizlilik Hazırlama", e)
            tempFile.delete()
            PdfPrivacyInspectResult.Error("Belge PDF incelemesi için hazırlanamadı.")
        }
    }

    private fun inspectTempFile(
        context: Context,
        tempFile: File,
        displayName: String
    ): PdfPrivacyInspectResult {
        if (!tempFile.exists() || tempFile.length() == 0L) {
            tempFile.delete()
            return PdfPrivacyInspectResult.Error("PDF dosyası boş görünüyor.")
        }
        return try {
            PDFBoxResourceLoader.init(context.applicationContext)
            PDDocument.load(tempFile).use { doc ->
                val info = doc.documentInformation
                val dateFormat = SimpleDateFormat("dd.MM.yyyy HH:mm", Locale.getDefault())
                val fields = buildList {
                    fun addField(key: String, label: String, value: String?) {
                        val trimmed = value?.trim().orEmpty()
                        if (trimmed.isNotEmpty()) add(PdfMetadataField(key, label, trimmed))
                    }
                    addField("title", "Başlık (Title)", info.title)
                    addField("author", "Yazar (Author)", info.author)
                    addField("creator", "Oluşturucu Uygulama (Creator)", info.creator)
                    addField("producer", "PDF Motoru (Producer)", info.producer)
                    addField("subject", "Konu (Subject)", info.subject)
                    addField("keywords", "Anahtar Kelimeler", info.keywords)
                    addField("created", "Oluşturulma Tarihi", info.creationDate?.let { dateFormat.format(it.time) })
                    addField("modified", "Değiştirilme Tarihi", info.modificationDate?.let { dateFormat.format(it.time) })
                    val standardKeys = setOf("Title", "Author", "Subject", "Keywords", "Creator", "Producer", "CreationDate", "ModDate")
                    info.metadataKeys.filterNot { it in standardKeys }.forEach { customKey ->
                        addField("custom_$customKey", "Özel Alan ($customKey)", info.getCustomMetadataValue(customKey))
                    }
                }
                val hasXmp = doc.documentCatalog?.metadata != null
                val annotationCount = doc.pages.sumOf { page ->
                    runCatching { page.annotations.size }.getOrDefault(0)
                }
                val hasForms = runCatching { doc.documentCatalog?.acroForm?.fields?.isNotEmpty() == true }.getOrDefault(false)
                PdfPrivacyInspectResult.Success(
                    tempSourcePath = tempFile.absolutePath,
                    displayName = displayName,
                    pageCount = doc.numberOfPages,
                    sizeBytes = tempFile.length(),
                    metadataFields = fields,
                    hasXmpMetadata = hasXmp,
                    annotationCount = annotationCount,
                    hasFormFields = hasForms,
                    isEncrypted = doc.isEncrypted
                )
            }
        } catch (_: InvalidPasswordException) {
            tempFile.delete()
            PdfPrivacyInspectResult.Error("Bu PDF şifre korumalı görünüyor. Önce şifresini açın.")
        } catch (e: Exception) {
            Log.e(TAG, "inspectTempFile failed", e)
            CrashGuard.recordException(context, "PDF Meta Veri Çözümleme", e)
            tempFile.delete()
            PdfPrivacyInspectResult.Error("PDF meta verisi çözümlenemedi: ${e.localizedMessage ?: "Bilinmeyen hata"}")
        }
    }

    fun sanitizeAndPackagePdf(
        context: Context,
        sourcePdfPath: String,
        baseName: String,
        config: PdfPrivacyPackageConfig
    ): PdfPrivacyPackageResult {
        val sourceFile = File(sourcePdfPath)
        if (!sourceFile.exists() || sourceFile.length() == 0L) {
            return PdfPrivacyPackageResult.Error("Kaynak PDF bulunamadı. Lütfen yeniden seçin.")
        }
        if (config.applyPasswordLock && config.password.isBlank()) {
            return PdfPrivacyPackageResult.Error("Şifreli paketleme açıkken lütfen geçerli bir şifre girin.")
        }

        val safeBase = ExternalPdfSplitterHelper.sanitizeName(baseName, "Guvenli_Belge")

        val outFile = File(
            DocumentImageProcessor.getExportDir(context),
            "${safeBase}_Temiz_${System.currentTimeMillis()}.pdf"
        )

        return try {
            PDFBoxResourceLoader.init(context.applicationContext)
            var strippedMetadataCount = 0
            var removedXmp = false
            var removedAnnotationCount = 0
            var totalPages = 0

            PDDocument.load(sourceFile).use { srcDoc ->
                totalPages = srcDoc.numberOfPages
                val info = srcDoc.documentInformation
                val existingKeys = info.metadataKeys.toList()
                strippedMetadataCount = existingKeys.size
                removedXmp = srcDoc.documentCatalog?.metadata != null
                removedAnnotationCount = srcDoc.pages.sumOf { page ->
                    runCatching { page.annotations.size }.getOrDefault(0)
                }

                if (config.flattenToCleanImages) {
                    val pfd = ParcelFileDescriptor.open(sourceFile, ParcelFileDescriptor.MODE_READ_ONLY)
                    PDDocument().use { flatDoc ->
                        pfd.use { descriptor ->
                            PdfRenderer(descriptor).use { renderer ->
                                val count = renderer.pageCount.coerceAtMost(MAX_FLATTEN_PAGES)
                                totalPages = count
                                for (i in 0 until count) {
                                    renderer.openPage(i).use { page ->
                                        val srcW = page.width.toFloat().coerceAtLeast(1f)
                                        val srcH = page.height.toFloat().coerceAtLeast(1f)
                                        val scale = FLATTEN_MAX_PX.toFloat() / max(srcW, srcH)
                                        val bmpW = (srcW * scale).toInt().coerceIn(320, FLATTEN_MAX_PX)
                                        val bmpH = (srcH * scale).toInt().coerceIn(320, FLATTEN_MAX_PX)

                                        val bmp = Bitmap.createBitmap(bmpW, bmpH, Bitmap.Config.ARGB_8888)
                                        val jpegBytes = try {
                                            bmp.eraseColor(Color.WHITE)
                                            page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_PRINT)
                                            ByteArrayOutputStream().use { baos ->
                                                bmp.compress(Bitmap.CompressFormat.JPEG, 90, baos)
                                                baos.toByteArray()
                                            }
                                        } finally {
                                            if (!bmp.isRecycled) bmp.recycle()
                                        }

                                        val targetRect = PDRectangle(srcW, srcH)
                                        val newPage = PDPage(targetRect)
                                        flatDoc.addPage(newPage)
                                        val pdImage = JPEGFactory.createFromByteArray(flatDoc, jpegBytes)
                                        PDPageContentStream(flatDoc, newPage).use { cs ->
                                            cs.drawImage(pdImage, 0f, 0f, targetRect.width, targetRect.height)
                                        }
                                    }
                                }
                            }
                        }
                        if (config.stripInfoDict) {
                            flatDoc.documentInformation = PDDocumentInformation()
                        }
                        if (config.stripXmpStream) {
                            flatDoc.documentCatalog?.metadata = null
                        }
                        if (config.applyPasswordLock) {
                            applyProtection(flatDoc, config.password, config.allowPrint, config.allowCopy)
                        }
                        flatDoc.save(outFile)
                    }
                } else {
                    if (config.stripInfoDict) {
                        val cleanInfo = PDDocumentInformation()
                        cleanInfo.title = null
                        cleanInfo.author = null
                        cleanInfo.subject = null
                        cleanInfo.keywords = null
                        cleanInfo.creator = null
                        cleanInfo.producer = null
                        cleanInfo.creationDate = null
                        cleanInfo.modificationDate = null
                        srcDoc.documentInformation = cleanInfo
                    }
                    if (config.stripXmpStream) {
                        srcDoc.documentCatalog?.metadata = null
                    }
                    if (config.stripAnnotations) {
                        srcDoc.pages.forEach { page ->
                            runCatching { page.annotations = emptyList() }
                        }
                    }
                    if (config.applyPasswordLock) {
                        applyProtection(srcDoc, config.password, config.allowPrint, config.allowCopy)
                    }
                    srcDoc.save(outFile)
                }
            }

            PdfPrivacyPackageResult.Success(
                outputFile = outFile,
                pageCount = totalPages,
                sizeBytes = outFile.length(),
                strippedMetadataCount = if (config.stripInfoDict || config.flattenToCleanImages) strippedMetadataCount else 0,
                removedXmp = (config.stripXmpStream || config.flattenToCleanImages) && removedXmp,
                removedAnnotationCount = if (config.stripAnnotations || config.flattenToCleanImages) removedAnnotationCount else 0,
                flattenedPages = config.flattenToCleanImages,
                passwordProtected = config.applyPasswordLock
            )
        } catch (e: InvalidPasswordException) {
            outFile.delete()
            PdfPrivacyPackageResult.Error("Şifreli PDF dosyası işlenemedi. Önce kilidi açın.")
        } catch (oom: OutOfMemoryError) {
            Log.e(TAG, "sanitizeAndPackagePdf OOM", oom)
            CrashGuard.recordException(context, "PDF Gizlilik Paketleme OOM", oom)
            outFile.delete()
            PdfPrivacyPackageResult.Error("Bellek yetersizliği nedeniyle PDF paketlenemedi.")
        } catch (e: Exception) {
            Log.e(TAG, "sanitizeAndPackagePdf failed", e)
            CrashGuard.recordException(context, "PDF Gizlilik Paketleme", e)
            outFile.delete()
            PdfPrivacyPackageResult.Error("PDF paketlenemedi: ${e.localizedMessage ?: "Bilinmeyen hata"}")
        }
    }

    private fun applyProtection(
        doc: PDDocument,
        password: String,
        allowPrint: Boolean,
        allowCopy: Boolean
    ) {
        val ap = AccessPermission().apply {
            setCanPrint(allowPrint)
            setCanPrintFaithful(allowPrint)
            setCanExtractContent(allowCopy)
            setCanExtractForAccessibility(true)
            setCanModify(false)
            setCanAssembleDocument(false)
            setCanFillInForm(false)
            setCanModifyAnnotations(false)
        }
        val policy = StandardProtectionPolicy(password, password, ap).apply {
            encryptionKeyLength = 128
            permissions = ap
        }
        doc.protect(policy)
    }
}
