package com.example.scanner

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.text.StaticLayout
import android.text.TextPaint
import android.util.Log
import com.example.core.CrashGuard
import com.example.data.DocumentWithPages
import com.example.security.VaultSecurityManager
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.encryption.AccessPermission
import com.tom_roush.pdfbox.pdmodel.encryption.StandardProtectionPolicy
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID
import kotlin.math.min

/**
 * Bundles multiple documents into a single A4 archive PDF with an optional
 * Turkish cover/index page, diagonal translucent watermark on every page,
 * and optional 128-bit PDFBox password encryption.
 */
object BatchSecureArchivePdfExporter {

    private const val TAG = "BatchSecureArchivePdf"
    private const val PAGE_W = 595
    private const val PAGE_H = 842
    private const val MARGIN = 26f

    fun exportToFile(
        context: Context,
        documents: List<DocumentWithPages>,
        config: BatchSecureArchivePdfConfig
    ): File? {
        if (documents.isEmpty()) return null
        val exportDir = DocumentImageProcessor.getExportDir(context)
        val outFile = File(exportDir, "Guvenli_Arsiv_${System.currentTimeMillis()}.pdf")
        return if (buildArchivePdf(context, documents, config, outFile)) {
            outFile
        } else {
            runCatching { outFile.delete() }
            null
        }
    }

    fun exportToUri(
        context: Context,
        targetUri: Uri,
        documents: List<DocumentWithPages>,
        config: BatchSecureArchivePdfConfig
    ): Boolean {
        val tempFile = exportToFile(context, documents, config) ?: return false
        return try {
            context.contentResolver.openOutputStream(targetUri)?.use { out ->
                FileInputStream(tempFile).use { input -> input.copyTo(out) }
            } != null
        } catch (e: Exception) {
            Log.e(TAG, "exportToUri failed", e)
            CrashGuard.recordException(context, "Toplu Güvenli PDF Kaydetme", e)
            false
        } finally {
            runCatching { tempFile.delete() }
        }
    }

    private fun buildArchivePdf(
        context: Context,
        documents: List<DocumentWithPages>,
        config: BatchSecureArchivePdfConfig,
        outputFile: File
    ): Boolean {
        val doc = PdfDocument()
        val trLocale = Locale.forLanguageTag("tr-TR")
        val dateStr = SimpleDateFormat("d MMMM yyyy, HH:mm", trLocale).format(Date())
        val wmText = config.watermarkText.trim()
        val wmOpacity = config.watermarkOpacity.coerceIn(0.08f, 0.55f)
        val titleText = config.archiveTitle.trim().ifBlank { "Güvenli Belge Arşivi" }
        val totalDocPages = documents.sumOf { it.pages.size.coerceAtLeast(1) }

        return try {
            var pageNumber = 1

            // Optional Cover & Index Page
            if (config.includeCoverAndIndex) {
                val pageInfo = PdfDocument.PageInfo.Builder(PAGE_W, PAGE_H, pageNumber++).create()
                val page = doc.startPage(pageInfo)
                drawCoverAndIndexPage(
                    canvas = page.canvas,
                    title = titleText,
                    dateStr = dateStr,
                    documents = documents,
                    totalPages = totalDocPages,
                    watermarkText = wmText,
                    watermarkOpacity = wmOpacity,
                    isEncrypted = config.password.isNotBlank()
                )
                doc.finishPage(page)
            }

            // Document Image Pages
            val headerP = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#475569")
                textSize = 8.2f
            }
            val footerP = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#64748B")
                textSize = 8f
                textAlign = Paint.Align.CENTER
            }
            val imgPaint = Paint(Paint.FILTER_BITMAP_FLAG)
            val textBodyP = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#0F172A")
                textSize = 10f
            }

            documents.forEachIndexed { docIdx, dwp ->
                val docTitle = dwp.document.title.ifBlank { "Belge ${docIdx + 1}" }
                val catLabel = DocumentCategory.fromKey(dwp.document.categoryKey).label
                val sortedPages = dwp.pages.sortedBy { it.pageIndex }

                if (sortedPages.isEmpty()) {
                    val pageInfo = PdfDocument.PageInfo.Builder(PAGE_W, PAGE_H, pageNumber).create()
                    val page = doc.startPage(pageInfo)
                    val c = page.canvas
                    c.drawColor(Color.WHITE)
                    c.drawText("${docIdx + 1}. $docTitle ($catLabel)", MARGIN, 30f, headerP)
                    val fallbackText = dwp.document.extractedText.ifBlank { "Bu belgede görsel sayfa bulunmuyor." }.take(3500)
                    val layout = StaticLayout.Builder.obtain(
                        fallbackText, 0, fallbackText.length, textBodyP, (PAGE_W - MARGIN * 2).toInt()
                    ).setLineSpacing(2.5f, 1.1f).build()
                    c.save()
                    c.translate(MARGIN, 56f)
                    layout.draw(c)
                    c.restore()
                    if (wmText.isNotBlank()) {
                        drawDiagonalWatermark(c, wmText, wmOpacity)
                    }
                    c.drawText("$titleText • Sayfa $pageNumber", PAGE_W / 2f, PAGE_H - 14f, footerP)
                    doc.finishPage(page)
                    pageNumber++
                } else {
                    sortedPages.forEachIndexed { pIdx, p ->
                        val pageInfo = PdfDocument.PageInfo.Builder(PAGE_W, PAGE_H, pageNumber).create()
                        val page = doc.startPage(pageInfo)
                        val c = page.canvas
                        c.drawColor(Color.WHITE)
                        c.drawText(
                            "${docIdx + 1}. $docTitle ($catLabel) • s.${pIdx + 1}/${sortedPages.size}",
                            MARGIN,
                            24f,
                            headerP
                        )
                        val readablePath = runCatching {
                            VaultSecurityManager.resolveReadablePath(context, p.processedPath)
                        }.getOrNull()
                        val bmp = readablePath?.let { path ->
                            runCatching { DocumentImageProcessor.loadBitmapFromFile(path, 1650) }.getOrNull()
                        }
                        if (bmp != null) {
                            try {
                                val topBound = 32f
                                val bottomBound = PAGE_H - 28f
                                val availW = PAGE_W - MARGIN * 2f
                                val availH = bottomBound - topBound
                                val scale = min(availW / bmp.width.toFloat(), availH / bmp.height.toFloat())
                                val drawW = bmp.width * scale
                                val drawH = bmp.height * scale
                                val left = MARGIN + (availW - drawW) / 2f
                                val top = topBound + (availH - drawH) / 2f
                                c.drawBitmap(bmp, null, RectF(left, top, left + drawW, top + drawH), imgPaint)
                            } finally {
                                bmp.recycle()
                            }
                        } else {
                            c.drawText("Sayfa görseli okunamadı.", MARGIN, 80f, textBodyP)
                        }

                        if (wmText.isNotBlank()) {
                            drawDiagonalWatermark(c, wmText, wmOpacity)
                        }
                        c.drawText("$titleText • Sayfa $pageNumber", PAGE_W / 2f, PAGE_H - 12f, footerP)
                        doc.finishPage(page)
                        pageNumber++
                    }
                }
            }

            FileOutputStream(outputFile).use { out -> doc.writeTo(out) }
            doc.close()

            val password = config.password.trim()
            if (password.isNotEmpty()) {
                encryptInPlace(context, outputFile, password, config.allowPrinting)
            }
            outputFile.exists() && outputFile.length() > 0L
        } catch (e: Exception) {
            Log.e(TAG, "buildArchivePdf failed", e)
            CrashGuard.recordException(context, "Toplu Güvenli PDF Oluşturma", e)
            runCatching { doc.close() }
            false
        }
    }

    private fun drawCoverAndIndexPage(
        canvas: Canvas,
        title: String,
        dateStr: String,
        documents: List<DocumentWithPages>,
        totalPages: Int,
        watermarkText: String,
        watermarkOpacity: Float,
        isEncrypted: Boolean
    ) {
        canvas.drawColor(Color.WHITE)
        val accent = Color.parseColor("#0F766E")
        val textDark = Color.parseColor("#0F172A")
        val textMuted = Color.parseColor("#475569")
        val tint = Color.parseColor("#F0FDFA")
        val borderCol = Color.parseColor("#CBD5E1")

        // Header Banner
        val bannerP = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accent }
        canvas.drawRoundRect(RectF(MARGIN, 34f, PAGE_W - MARGIN, 134f), 14f, 14f, bannerP)

        val titleP = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 20f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val subP = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#CCFBF1")
            textSize = 10f
        }
        val badgeText = buildString {
            append("${documents.size} Belge • $totalPages Sayfa • $dateStr")
            if (isEncrypted) append(" • 128-bit Şifreli")
        }
        canvas.drawText(title.take(44), MARGIN + 20f, 76f, titleP)
        canvas.drawText(badgeText, MARGIN + 20f, 102f, subP)
        if (watermarkText.isNotBlank()) {
            canvas.drawText("Filigran: $watermarkText", MARGIN + 20f, 120f, subP)
        }

        // Security Info Box
        val infoBoxP = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = tint }
        val infoStrokeP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accent
            style = Paint.Style.STROKE
            strokeWidth = 0.8f
        }
        val infoRect = RectF(MARGIN, 150f, PAGE_W - MARGIN, 192f)
        canvas.drawRoundRect(infoRect, 10f, 10f, infoBoxP)
        canvas.drawRoundRect(infoRect, 10f, 10f, infoStrokeP)

        val infoTextP = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = textDark
            textSize = 9f
        }
        val secStatus = if (isEncrypted) "Şifre Koruması: Etkin (128-bit)" else "Şifre Koruması: Yok"
        val wmStatus = if (watermarkText.isNotBlank()) "Filigran: $watermarkText" else "Filigran: Kapalı"
        canvas.drawText("$secStatus   |   $wmStatus", MARGIN + 14f, 175f, infoTextP)

        // Table Header
        var y = 220f
        val sectionP = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accent
            textSize = 12f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText("İçindekiler ve Belge Dizini", MARGIN, y, sectionP)
        y += 14f

        val rowHeaderBg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accent }
        canvas.drawRect(MARGIN, y, PAGE_W - MARGIN, y + 22f, rowHeaderBg)
        val thP = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 8.8f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText("#", MARGIN + 8f, y + 14.5f, thP)
        canvas.drawText("Belge Başlığı", MARGIN + 34f, y + 14.5f, thP)
        canvas.drawText("Kategori", PAGE_W - MARGIN - 160f, y + 14.5f, thP)
        canvas.drawText("Sayfa", PAGE_W - MARGIN - 64f, y + 14.5f, thP)
        y += 22f

        val rowBodyP = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = textDark
            textSize = 8.8f
        }
        val rowMutedP = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = textMuted
            textSize = 8.4f
        }
        val zebraP = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#F8FAFC") }
        val lineP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = borderCol
            strokeWidth = 0.6f
        }

        var runningPage = 2 // cover is page 1
        documents.forEachIndexed { idx, dwp ->
            if (y > PAGE_H - 64f) return@forEachIndexed
            val rowH = 22f
            if (idx % 2 == 1) {
                canvas.drawRect(MARGIN, y, PAGE_W - MARGIN, y + rowH, zebraP)
            }
            val titleItem = dwp.document.title.ifBlank { "Belge ${idx + 1}" }.take(44)
            val catItem = DocumentCategory.fromKey(dwp.document.categoryKey).label.take(18)
            val pCount = dwp.pages.size.coerceAtLeast(1)
            val pRange = if (pCount == 1) "s.$runningPage" else "s.$runningPage–${runningPage + pCount - 1}"
            runningPage += pCount

            canvas.drawText("${idx + 1}", MARGIN + 8f, y + 14.5f, rowMutedP)
            canvas.drawText(titleItem, MARGIN + 34f, y + 14.5f, rowBodyP)
            canvas.drawText(catItem, PAGE_W - MARGIN - 160f, y + 14.5f, rowMutedP)
            canvas.drawText(pRange, PAGE_W - MARGIN - 64f, y + 14.5f, rowBodyP)
            y += rowH
            canvas.drawLine(MARGIN, y, PAGE_W - MARGIN, y, lineP)
        }

        if (watermarkText.isNotBlank()) {
            drawDiagonalWatermark(canvas, watermarkText, watermarkOpacity * 0.7f)
        }

        val footerP = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = textMuted
            textSize = 8f
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText("docscanner Güvenli Arşiv • Kapak Sayfası (1)", PAGE_W / 2f, PAGE_H - 16f, footerP)
    }

    private fun drawDiagonalWatermark(canvas: Canvas, text: String, opacity: Float) {
        val alpha = (opacity.coerceIn(0.08f, 0.55f) * 255).toInt()
        val wmPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(alpha, 15, 23, 42)
            textSize = if (text.length <= 12) 48f else 34f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        canvas.save()
        canvas.rotate(-36f, PAGE_W / 2f, PAGE_H / 2f)
        // Draw crisp tiled diagonal watermark lines for tamper-evident coverage
        val yPositions = listOf(140f, 320f, 500f, 680f)
        yPositions.forEach { y ->
            canvas.drawText(text, PAGE_W / 2f, y, wmPaint)
        }
        canvas.restore()
    }

    private fun encryptInPlace(
        context: Context,
        pdfFile: File,
        userPassword: String,
        allowPrinting: Boolean
    ) {
        PDFBoxResourceLoader.init(context.applicationContext)
        val tempEnc = File(pdfFile.parentFile, "sec_enc_${UUID.randomUUID()}.pdf")
        val ownerPassword = UUID.randomUUID().toString()
        try {
            PDDocument.load(pdfFile).use { pdDoc ->
                val permission = AccessPermission().apply {
                    setCanPrint(allowPrinting)
                    setCanPrintFaithful(allowPrinting)
                    setCanModify(false)
                    setCanExtractContent(false)
                    setCanAssembleDocument(false)
                    setCanFillInForm(false)
                    setCanModifyAnnotations(false)
                }
                val policy = StandardProtectionPolicy(ownerPassword, userPassword, permission).apply {
                    encryptionKeyLength = 128
                    permissions = permission
                }
                pdDoc.protect(policy)
                pdDoc.save(tempEnc)
            }
            if (tempEnc.exists() && tempEnc.length() > 0L) {
                pdfFile.delete()
                if (!tempEnc.renameTo(pdfFile)) {
                    tempEnc.copyTo(pdfFile, overwrite = true)
                    tempEnc.delete()
                }
            }
        } catch (e: Exception) {
            CrashGuard.recordException(context, "Toplu Güvenli PDF Şifreleme", e)
            runCatching { tempEnc.delete() }
            throw e
        }
    }
}
