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
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

sealed interface PdfOrganizeLoadResult {
    data class Success(
        val tempSourcePath: String,
        val displayName: String,
        val pages: List<OrganizedPdfPage>
    ) : PdfOrganizeLoadResult

    data class Error(val message: String) : PdfOrganizeLoadResult
}

sealed interface PdfOrganizeSaveResult {
    data class Success(
        val outputFile: File,
        val pageCount: Int,
        val sizeBytes: Long
    ) : PdfOrganizeSaveResult

    data class Error(val message: String) : PdfOrganizeSaveResult
}

object PdfPageOrganizerHelper {

    private const val TAG = "PdfPageOrganizer"
    private const val MAX_PAGES = 60

    private fun workDir(context: Context): File {
        val dir = File(context.cacheDir, "pdf_organizer")
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    fun loadPdfForEditing(context: Context, uri: Uri): PdfOrganizeLoadResult {
        val displayName = PdfSecurityHelper.resolveDisplayName(context, uri)
        val dir = workDir(context)
        val tempPdf = File(dir, "src_${UUID.randomUUID().toString().take(8)}.pdf")
        return try {
            val stream = context.contentResolver.openInputStream(uri)
                ?: return PdfOrganizeLoadResult.Error("PDF dosyası açılamadı.")
            stream.use { input ->
                FileOutputStream(tempPdf).use { output -> input.copyTo(output) }
            }
            val pfd = ParcelFileDescriptor.open(tempPdf, ParcelFileDescriptor.MODE_READ_ONLY)
            val pages = mutableListOf<OrganizedPdfPage>()
            pfd.use { descriptor ->
                PdfRenderer(descriptor).use { renderer ->
                    val count = renderer.pageCount.coerceAtMost(MAX_PAGES)
                    if (count <= 0) {
                        tempPdf.delete()
                        return PdfOrganizeLoadResult.Error("PDF içinde sayfa bulunamadı.")
                    }
                    for (i in 0 until count) {
                        renderer.openPage(i).use { page ->
                            val scale = 420f / maxOf(page.width, page.height).coerceAtLeast(1)
                            val w = (page.width * scale).toInt().coerceAtLeast(80)
                            val h = (page.height * scale).toInt().coerceAtLeast(80)
                            val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
                            val thumbFile = File(dir, "thumb_${i}_${UUID.randomUUID().toString().take(5)}.jpg")
                            try {
                                bmp.eraseColor(Color.WHITE)
                                page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                                FileOutputStream(thumbFile).use { fos ->
                                    bmp.compress(Bitmap.CompressFormat.JPEG, 82, fos)
                                }
                            } finally {
                                if (!bmp.isRecycled) bmp.recycle()
                            }
                            pages.add(
                                OrganizedPdfPage(
                                    id = "p_${i}_${UUID.randomUUID().toString().take(4)}",
                                    originalIndex = i,
                                    thumbnailPath = thumbFile.absolutePath,
                                    rotationDegrees = 0,
                                    isDeleted = false
                                )
                            )
                        }
                    }
                }
            }
            PdfOrganizeLoadResult.Success(
                tempSourcePath = tempPdf.absolutePath,
                displayName = displayName,
                pages = pages
            )
        } catch (e: SecurityException) {
            tempPdf.delete()
            PdfOrganizeLoadResult.Error("Bu PDF şifre korumalı görünüyor. Önce PDF Şifre Kaldırma aracını kullanın.")
        } catch (oom: OutOfMemoryError) {
            Log.e(TAG, "loadPdfForEditing OOM", oom)
            CrashGuard.recordException(context, "PDF Düzenleyici Yükleme OOM", oom)
            tempPdf.delete()
            PdfOrganizeLoadResult.Error("PDF sayfaları bellek sınırı nedeniyle yüklenemedi.")
        } catch (e: Exception) {
            Log.e(TAG, "loadPdfForEditing failed", e)
            CrashGuard.recordException(context, "PDF Düzenleyici Yükleme", e)
            tempPdf.delete()
            PdfOrganizeLoadResult.Error("PDF okunamadı. Dosyanın şifresiz ve geçerli olduğundan emin olun.")
        }
    }

    fun exportOrganizedPdf(
        context: Context,
        sourcePdfPath: String,
        baseName: String,
        pages: List<OrganizedPdfPage>
    ): PdfOrganizeSaveResult {
        val activePages = pages.filter { !it.isDeleted }
        if (activePages.isEmpty()) {
            return PdfOrganizeSaveResult.Error("Kaydetmek için en az 1 sayfa kalmalıdır.")
        }
        val sourceFile = File(sourcePdfPath)
        if (!sourceFile.exists()) {
            return PdfOrganizeSaveResult.Error("Kaynak PDF dosyası bulunamadı. Lütfen yeniden seçin.")
        }

        val safeName = ExternalPdfSplitterHelper.sanitizeName(baseName, "Duzenlenmis_PDF")
        val outFile = File(DocumentImageProcessor.getExportDir(context), "${safeName}_duzenlendi_${System.currentTimeMillis()}.pdf")

        return try {
            PDFBoxResourceLoader.init(context.applicationContext)
            var exportedCount = 0
            PDDocument.load(sourceFile).use { srcDoc ->
                PDDocument().use { dstDoc ->
                    for (item in activePages) {
                        if (item.originalIndex !in 0 until srcDoc.numberOfPages) continue
                        val srcPage = srcDoc.getPage(item.originalIndex)
                        val imported = dstDoc.importPage(srcPage)
                        if (item.rotationDegrees % 360 != 0) {
                            val newRot = ((srcPage.rotation + item.rotationDegrees) % 360 + 360) % 360
                            imported.rotation = newRot
                        }
                    }
                    exportedCount = dstDoc.numberOfPages
                    if (exportedCount == 0) {
                        outFile.delete()
                        return PdfOrganizeSaveResult.Error("Hiçbir sayfa dışa aktarılamadı.")
                    }
                    dstDoc.save(outFile)
                }
            }
            PdfOrganizeSaveResult.Success(
                outputFile = outFile,
                pageCount = exportedCount,
                sizeBytes = outFile.length()
            )
        } catch (e: SecurityException) {
            outFile.delete()
            PdfOrganizeSaveResult.Error("Bu PDF şifre korumalı veya erişilemiyor.")
        } catch (oom: OutOfMemoryError) {
            Log.e(TAG, "exportOrganizedPdf OOM", oom)
            CrashGuard.recordException(context, "PDF Düzenleyici Dışa Aktarma OOM", oom)
            outFile.delete()
            PdfOrganizeSaveResult.Error("Bellek yetersizliği nedeniyle PDF kaydedilemedi.")
        } catch (e: Exception) {
            Log.e(TAG, "exportOrganizedPdf failed", e)
            CrashGuard.recordException(context, "PDF Düzenleyici Dışa Aktarma", e)
            outFile.delete()
            PdfOrganizeSaveResult.Error(e.localizedMessage ?: "PDF kaydedilemedi.")
        }
    }
}
