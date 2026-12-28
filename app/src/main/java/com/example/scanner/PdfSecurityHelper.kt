package com.example.scanner

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import android.util.Log
import androidx.core.content.FileProvider
import com.example.core.CrashGuard
import com.example.core.safeStartActivity
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.encryption.AccessPermission
import com.tom_roush.pdfbox.pdmodel.encryption.InvalidPasswordException
import com.tom_roush.pdfbox.pdmodel.encryption.StandardProtectionPolicy
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.util.UUID

sealed interface PdfSecurityResult {
    data class Success(val file: File, val pageCount: Int, val sizeBytes: Long) : PdfSecurityResult
    data class Error(val message: String) : PdfSecurityResult
}

object PdfSecurityHelper {

    private const val TAG = "PdfSecurityHelper"

    private fun ensureInitialized(context: Context) {
        PDFBoxResourceLoader.init(context.applicationContext)
    }

    private fun exportDir(context: Context): File {
        val dir = File(context.cacheDir, "exports")
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    private fun sanitizeFileName(raw: String, fallback: String): String {
        val cleaned = raw
            .removeSuffix(".pdf")
            .removeSuffix(".PDF")
            .replace(Regex("[/\\\\:*?\"<>|]"), "_")
            .trim()
            .take(80)
        return cleaned.ifBlank { fallback }
    }

    fun resolveDisplayName(context: Context, uri: Uri): String {
        return runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0) cursor.getString(idx) else null
                } else null
            }
        }.getOrNull().orEmpty().ifBlank { "belge.pdf" }
    }

    fun isPdfEncrypted(context: Context, uri: Uri): Boolean {
        return try {
            ensureInitialized(context)
            context.contentResolver.openInputStream(uri)?.use { stream ->
                PDDocument.load(stream).use { doc ->
                    doc.isEncrypted
                }
            } ?: false
        } catch (_: InvalidPasswordException) {
            true
        } catch (e: Exception) {
            CrashGuard.recordException(context, "PDF Şifre Kontrolü", e)
            false
        }
    }

    fun encryptPdfUri(
        context: Context,
        sourceUri: Uri,
        baseName: String,
        userPassword: String,
        allowPrint: Boolean,
        allowCopy: Boolean,
        currentPassword: String? = null
    ): PdfSecurityResult {
        if (userPassword.isBlank()) {
            return PdfSecurityResult.Error("Lütfen geçerli bir şifre girin.")
        }
        val outFile = File(exportDir(context), "${sanitizeFileName(baseName, "sifreli_belge")}_sifreli_${UUID.randomUUID().toString().take(6)}.pdf")
        return try {
            ensureInitialized(context)
            val stream = context.contentResolver.openInputStream(sourceUri)
                ?: return PdfSecurityResult.Error("Seçilen PDF dosyası açılamadı.")
            stream.use { input ->
                val pdDoc = if (!currentPassword.isNullOrEmpty()) {
                    PDDocument.load(input, currentPassword)
                } else {
                    PDDocument.load(input)
                }
                pdDoc.use { doc ->
                    applyEncryptionAndSave(doc, outFile, userPassword, allowPrint, allowCopy)
                }
            }
        } catch (_: InvalidPasswordException) {
            outFile.delete()
            PdfSecurityResult.Error("Bu PDF zaten şifreli. Önce mevcut şifreyi kaldırın veya geçerli şifreyi girin.")
        } catch (e: OutOfMemoryError) {
            outFile.delete()
            Log.e(TAG, "encryptPdfUri OOM", e)
            CrashGuard.recordException(context, "PDF Şifreleme Bellek Sınırı", e)
            PdfSecurityResult.Error("Cihaz belleği bu PDF'yi şifrelemek için yetersiz kaldı.")
        } catch (e: Exception) {
            outFile.delete()
            Log.e(TAG, "encryptPdfUri failed", e)
            CrashGuard.recordException(context, "PDF Şifreleme (URI)", e)
            PdfSecurityResult.Error("PDF şifrelenemedi: ${e.localizedMessage ?: "Bilinmeyen hata"}")
        }
    }

    fun encryptPdfFile(
        context: Context,
        sourceFile: File,
        baseName: String,
        userPassword: String,
        allowPrint: Boolean,
        allowCopy: Boolean
    ): PdfSecurityResult {
        if (userPassword.isBlank()) {
            return PdfSecurityResult.Error("Lütfen geçerli bir şifre girin.")
        }
        if (!sourceFile.exists() || sourceFile.length() == 0L) {
            return PdfSecurityResult.Error("Kaynak PDF dosyası bulunamadı.")
        }
        val outFile = File(exportDir(context), "${sanitizeFileName(baseName, "sifreli_belge")}_sifreli_${UUID.randomUUID().toString().take(6)}.pdf")
        return try {
            ensureInitialized(context)
            FileInputStream(sourceFile).use { input ->
                PDDocument.load(input).use { doc ->
                    applyEncryptionAndSave(doc, outFile, userPassword, allowPrint, allowCopy)
                }
            }
        } catch (e: OutOfMemoryError) {
            outFile.delete()
            Log.e(TAG, "encryptPdfFile OOM", e)
            CrashGuard.recordException(context, "PDF Şifreleme Bellek Sınırı", e)
            PdfSecurityResult.Error("Cihaz belleği bu PDF'yi şifrelemek için yetersiz kaldı.")
        } catch (e: Exception) {
            outFile.delete()
            Log.e(TAG, "encryptPdfFile failed", e)
            CrashGuard.recordException(context, "PDF Şifreleme (Dosya)", e)
            PdfSecurityResult.Error("PDF şifrelenemedi: ${e.localizedMessage ?: "Bilinmeyen hata"}")
        }
    }

    private fun applyEncryptionAndSave(
        doc: PDDocument,
        outFile: File,
        userPassword: String,
        allowPrint: Boolean,
        allowCopy: Boolean
    ): PdfSecurityResult {
        val ap = AccessPermission().apply {
            setCanPrint(allowPrint)
            setCanPrintFaithful(allowPrint)
            setCanExtractContent(allowCopy)
            setCanExtractForAccessibility(true)
            setCanModify(false)
            setCanAssembleDocument(false)
            setCanFillInForm(true)
            setCanModifyAnnotations(false)
        }
        val policy = StandardProtectionPolicy(userPassword, userPassword, ap).apply {
            encryptionKeyLength = 128
            permissions = ap
        }
        doc.protect(policy)
        doc.save(outFile)
        return PdfSecurityResult.Success(
            file = outFile,
            pageCount = doc.numberOfPages,
            sizeBytes = outFile.length()
        )
    }

    fun unlockPdfUri(
        context: Context,
        sourceUri: Uri,
        baseName: String,
        password: String
    ): PdfSecurityResult {
        if (password.isBlank()) {
            return PdfSecurityResult.Error("Lütfen PDF dosyasının mevcut şifresini girin.")
        }
        val outFile = File(exportDir(context), "${sanitizeFileName(baseName, "kilitsiz_belge")}_acik_${UUID.randomUUID().toString().take(6)}.pdf")
        return try {
            ensureInitialized(context)
            val stream = context.contentResolver.openInputStream(sourceUri)
                ?: return PdfSecurityResult.Error("Seçilen PDF dosyası açılamadı.")
            stream.use { input ->
                PDDocument.load(input, password).use { doc ->
                    if (!doc.isEncrypted) {
                        return PdfSecurityResult.Error("Bu PDF dosyası zaten şifresiz.")
                    }
                    doc.isAllSecurityToBeRemoved = true
                    doc.save(outFile)
                    PdfSecurityResult.Success(
                        file = outFile,
                        pageCount = doc.numberOfPages,
                        sizeBytes = outFile.length()
                    )
                }
            }
        } catch (_: InvalidPasswordException) {
            outFile.delete()
            PdfSecurityResult.Error("Girilen şifre hatalı. Lütfen tekrar kontrol edip deneyin.")
        } catch (e: OutOfMemoryError) {
            outFile.delete()
            Log.e(TAG, "unlockPdfUri OOM", e)
            CrashGuard.recordException(context, "PDF Şifre Kaldırma Bellek Sınırı", e)
            PdfSecurityResult.Error("Cihaz belleği bu PDF'nin şifresini kaldırmak için yetersiz kaldı.")
        } catch (e: Exception) {
            outFile.delete()
            Log.e(TAG, "unlockPdfUri failed", e)
            CrashGuard.recordException(context, "PDF Şifre Kaldırma", e)
            PdfSecurityResult.Error("Şifre kaldırılamadı: ${e.localizedMessage ?: "Bilinmeyen hata"}")
        }
    }

    fun copyPdfToUri(context: Context, sourceFile: File, targetUri: Uri): Boolean {
        return try {
            val out = context.contentResolver.openOutputStream(targetUri) ?: return false
            out.use { output ->
                FileInputStream(sourceFile).use { input ->
                    input.copyTo(output)
                }
            }
            true
        } catch (e: Exception) {
            Log.e(TAG, "copyPdfToUri failed", e)
            CrashGuard.recordException(context, "PDF Kopyalama", e)
            false
        }
    }

    fun sharePdfFile(context: Context, file: File, chooserTitle: String = "PDF Paylaş") {
        if (!file.exists()) {
            Log.w(TAG, "sharePdfFile skipped because file does not exist: ${file.absolutePath}")
            return
        }
        try {
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "application/pdf"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, file.nameWithoutExtension)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val chooser = Intent.createChooser(intent, chooserTitle).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            safeStartActivity(
                context = context,
                intent = chooser,
                source = "PDF Paylaşım",
                fallbackMessage = "PDF paylaşabilecek uygulama bulunamadı."
            )
        } catch (e: Exception) {
            Log.e(TAG, "sharePdfFile failed", e)
            CrashGuard.recordException(context, "PDF Paylaşım", e)
        }
    }
}
