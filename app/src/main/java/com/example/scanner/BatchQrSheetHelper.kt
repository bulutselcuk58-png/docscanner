package com.example.scanner

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import com.example.core.CrashGuard
import com.example.data.DocumentWithPages
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object BatchQrSheetHelper {

    private const val A4_WIDTH_PT = 595
    private const val A4_HEIGHT_PT = 842

    fun buildLabelForDocument(
        doc: DocumentWithPages,
        workflowStatus: DocumentWorkflowStatus,
        shelfPrefix: String = ""
    ): QrArchiveLabelData {
        val categoryLabel = DocumentCategory.fromKey(doc.document.categoryKey).label
        val statusLabel = if (workflowStatus == DocumentWorkflowStatus.NONE) "" else workflowStatus.label
        val dateText = SimpleDateFormat("dd.MM.yyyy", Locale.forLanguageTag("tr-TR")).format(Date(doc.document.createdAt))
        val archiveCode = "DOC-${doc.document.id.toString().padStart(4, '0')}"
        val cleanShelf = shelfPrefix.trim()
        val payload = buildString {
            appendLine("DOCSCANNER ARŞİV")
            appendLine("Kod: $archiveCode")
            appendLine("Belge: ${doc.document.title}")
            appendLine("Kategori: $categoryLabel")
            if (statusLabel.isNotBlank()) appendLine("Durum: $statusLabel")
            appendLine("Tarih: $dateText")
            appendLine("Sayfa: ${doc.pages.size}")
            if (cleanShelf.isNotBlank()) appendLine("Konum: $cleanShelf")
        }.trim()

        return QrArchiveLabelData(
            title = doc.document.title,
            archiveCode = archiveCode,
            categoryLabel = categoryLabel,
            statusLabel = statusLabel,
            statusColorArgb = workflowStatus.colorArgb.toInt(),
            dateText = dateText,
            pageCount = doc.pages.size,
            shelfLocation = cleanShelf,
            note = doc.document.reminderNote.ifBlank { doc.document.tags }.take(80),
            qrPayload = payload
        )
    }

    fun exportBatchA4Pdf(
        context: Context,
        labels: List<QrArchiveLabelData>,
        layout: BatchQrSheetLayout,
        includeCutGuides: Boolean
    ): File {
        val pdf = PdfDocument()
        var outFile: File? = null
        try {
            val chunks = labels.chunked(layout.perPage)
            chunks.forEachIndexed { pageIndex, chunk ->
                val pageInfo = PdfDocument.PageInfo.Builder(A4_WIDTH_PT, A4_HEIGHT_PT, pageIndex + 1).create()
                val page = pdf.startPage(pageInfo)
                drawA4SheetPage(
                    canvas = page.canvas,
                    width = A4_WIDTH_PT.toFloat(),
                    height = A4_HEIGHT_PT.toFloat(),
                    labels = chunk,
                    layout = layout,
                    pageNumber = pageIndex + 1,
                    totalPages = chunks.size,
                    includeCutGuides = includeCutGuides,
                    stickerWidthPx = 900,
                    stickerHeightPx = 480
                )
                pdf.finishPage(page)
            }

            val file = File(
                DocumentImageProcessor.getExportDir(context),
                "Toplu_QR_Etiket_A4_${System.currentTimeMillis()}.pdf"
            )
            outFile = file
            FileOutputStream(file).use { fos ->
                pdf.writeTo(fos)
            }
            return file
        } catch (e: Throwable) {
            runCatching { outFile?.delete() }
            CrashGuard.recordException(context, "Toplu QR Etiket PDF Dışa Aktarma", e)
            throw e
        } finally {
            runCatching { pdf.close() }
        }
    }

    fun renderFirstPagePreviewFile(
        context: Context,
        labels: List<QrArchiveLabelData>,
        layout: BatchQrSheetLayout,
        includeCutGuides: Boolean
    ): File? {
        if (labels.isEmpty()) return null
        var bmp: Bitmap? = null
        var previewFile: File? = null
        return try {
            val previewW = 1190
            val previewH = 1684
            val canvasBmp = Bitmap.createBitmap(previewW, previewH, Bitmap.Config.ARGB_8888)
            bmp = canvasBmp
            val canvas = Canvas(canvasBmp)
            drawA4SheetPage(
                canvas = canvas,
                width = previewW.toFloat(),
                height = previewH.toFloat(),
                labels = labels.take(layout.perPage),
                layout = layout,
                pageNumber = 1,
                totalPages = ((labels.size - 1) / layout.perPage) + 1,
                includeCutGuides = includeCutGuides,
                stickerWidthPx = 760,
                stickerHeightPx = 405
            )
            val file = File(context.cacheDir, "batch_qr_sheet_preview.png")
            previewFile = file
            FileOutputStream(file).use { fos ->
                canvasBmp.compress(Bitmap.CompressFormat.PNG, 92, fos)
            }
            file
        } catch (e: Throwable) {
            runCatching { previewFile?.delete() }
            CrashGuard.recordException(context, "Toplu QR Etiket Önizleme", e)
            null
        } finally {
            runCatching { bmp?.recycle() }
        }
    }

    private fun drawA4SheetPage(
        canvas: Canvas,
        width: Float,
        height: Float,
        labels: List<QrArchiveLabelData>,
        layout: BatchQrSheetLayout,
        pageNumber: Int,
        totalPages: Int,
        includeCutGuides: Boolean,
        stickerWidthPx: Int,
        stickerHeightPx: Int
    ) {
        canvas.drawColor(Color.WHITE)
        val scale = width / A4_WIDTH_PT.toFloat()

        val marginX = 24f * scale
        val headerH = 28f * scale
        val marginBottom = 22f * scale
        val gapX = 12f * scale
        val gapY = 12f * scale

        val headerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#334155")
            textSize = 9.5f * scale
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val rightPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#64748B")
            textSize = 8.5f * scale
            textAlign = Paint.Align.RIGHT
        }
        canvas.drawText("TOPLU QR ARŞİV ETİKETLERİ (${layout.label})", marginX, 18f * scale, headerPaint)
        canvas.drawText("Sayfa $pageNumber / $totalPages", width - marginX, 18f * scale, rightPaint)

        val gridWidth = width - marginX * 2f
        val gridHeight = height - headerH - marginBottom
        val cellW = (gridWidth - gapX * (layout.columns - 1)) / layout.columns
        val cellH = (gridHeight - gapY * (layout.rows - 1)) / layout.rows

        val stickerAspect = 1200f / 640f
        var drawW = cellW
        var drawH = drawW / stickerAspect
        if (drawH > cellH) {
            drawH = cellH
            drawW = drawH * stickerAspect
        }

        val cutPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#94A3B8")
            style = Paint.Style.STROKE
            strokeWidth = 1f * scale
            pathEffect = DashPathEffect(floatArrayOf(5f * scale, 4f * scale), 0f)
        }

        labels.forEachIndexed { index, item ->
            val col = index % layout.columns
            val row = index / layout.columns
            if (row >= layout.rows) return@forEachIndexed

            val cellLeft = marginX + col * (cellW + gapX)
            val cellTop = headerH + row * (cellH + gapY)
            val left = cellLeft + (cellW - drawW) / 2f
            val top = cellTop + (cellH - drawH) / 2f
            val rect = RectF(left, top, left + drawW, top + drawH)

            val stickerBmp = QrArchiveLabelHelper.renderLabelBitmap(item, stickerWidthPx, stickerHeightPx)
            canvas.drawBitmap(stickerBmp, null, rect, null)
            stickerBmp.recycle()

            if (includeCutGuides) {
                val guideRect = RectF(cellLeft, cellTop, cellLeft + cellW, cellTop + cellH)
                canvas.drawRect(guideRect, cutPaint)
            }
        }
    }
}
