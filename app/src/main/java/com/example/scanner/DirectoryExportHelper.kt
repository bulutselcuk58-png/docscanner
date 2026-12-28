package com.example.scanner

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.text.StaticLayout
import android.text.TextPaint
import android.util.Log
import com.example.core.CrashGuard
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Exports Inventory & Contacts directories as Turkish-safe printable A4 PDFs or UTF-8 CSV files.
 */
object DirectoryExportHelper {
    private const val TAG = "DirectoryExportHelper"
    private const val PAGE_W = 595
    private const val PAGE_H = 842
    private const val MARGIN_X = 34f
    private const val TOP_MARGIN = 40f
    private const val BOTTOM_MARGIN = 46f
    private const val CONTENT_W = (PAGE_W - MARGIN_X * 2f).toInt()

    fun exportInventoryPdf(context: Context, items: List<InventoryItem>): File? {
        val outDir = DocumentImageProcessor.getExportDir(context)
        val file = File(outDir, "Envanter_Listesi_${System.currentTimeMillis()}.pdf")
        val rows = items.map {
            val head = buildString {
                append(it.name)
                if (it.brandModel.isNotBlank()) append(" (${it.brandModel})")
            }
            val meta = listOfNotNull(
                it.location.takeIf { s -> s.isNotBlank() }?.let { s -> "Konum: $s" },
                it.serialNumber.takeIf { s -> s.isNotBlank() }?.let { s -> "Seri No: $s" },
                it.priceText.takeIf { s -> s.isNotBlank() }?.let { s -> "Tutar: $s" },
                it.warrantyEndDate.takeIf { s -> s.isNotBlank() }?.let { s -> "Garanti: $s" }
            ).joinToString("  •  ")
            Triple(head, meta, it.notes)
        }
        return writeDirectoryPdf(context, file, "Ev & Ofis Envanter Defteri", "${items.size} kayıtlı ürün • Garanti ve seri no listesi", Color.parseColor("#0F766E"), rows)
    }

    fun exportInventoryCsv(context: Context, items: List<InventoryItem>): File? {
        val outDir = DocumentImageProcessor.getExportDir(context)
        val file = File(outDir, "Envanter_Listesi_${System.currentTimeMillis()}.csv")
        return try {
            val csv = buildString {
                appendLine("Ürün Adı,Marka/Model,Seri No,Konum,Alış Tarihi,Garanti Bitiş,Fiyat,Not")
                items.forEach { it ->
                    appendLine(
                        listOf(it.name, it.brandModel, it.serialNumber, it.location, it.purchaseDate, it.warrantyEndDate, it.priceText, it.notes)
                            .joinToString(",") { cell -> "\"${cell.replace("\"", "\"\"")}\"" }
                    )
                }
            }
            file.writeText("\uFEFF$csv", Charsets.UTF_8)
            file
        } catch (e: Exception) {
            Log.e(TAG, "Inventory CSV failed", e)
            CrashGuard.recordException(context, "Envanter CSV Dışa Aktarma", e)
            null
        }
    }

    fun exportContactsPdf(context: Context, contacts: List<SavedContactRecord>): File? {
        val outDir = DocumentImageProcessor.getExportDir(context)
        val file = File(outDir, "Kisi_Rehberi_${System.currentTimeMillis()}.pdf")
        val rows = contacts.map { c ->
            val head = buildString {
                append(c.fullName)
                if (c.company.isNotBlank()) append(" — ${c.company}")
            }
            val meta = listOfNotNull(
                c.role.takeIf { s -> s.isNotBlank() },
                c.phone.takeIf { s -> s.isNotBlank() }?.let { s -> "Tel: $s" },
                c.email.takeIf { s -> s.isNotBlank() }
            ).joinToString("  •  ")
            Triple(head, meta, c.address.ifBlank { c.notes })
        }
        return writeDirectoryPdf(context, file, "Kartvizit & Kişi Rehberi", "${contacts.size} kayıtlı kişi • İletişim dizini", Color.parseColor("#0284C7"), rows)
    }

    fun exportContactsCsv(context: Context, contacts: List<SavedContactRecord>): File? {
        val outDir = DocumentImageProcessor.getExportDir(context)
        val file = File(outDir, "Kisi_Rehberi_${System.currentTimeMillis()}.csv")
        return try {
            val csv = buildString {
                appendLine("Ad Soyad,Şirket,Unvan,Telefon,E-posta,Adres,Not")
                contacts.forEach { c ->
                    appendLine(
                        listOf(c.fullName, c.company, c.role, c.phone, c.email, c.address, c.notes)
                            .joinToString(",") { cell -> "\"${cell.replace("\"", "\"\"")}\"" }
                    )
                }
            }
            file.writeText("\uFEFF$csv", Charsets.UTF_8)
            file
        } catch (e: Exception) {
            Log.e(TAG, "Contacts CSV failed", e)
            CrashGuard.recordException(context, "Kişi Rehberi CSV Dışa Aktarma", e)
            null
        }
    }

    private fun writeDirectoryPdf(
        context: Context,
        file: File,
        title: String,
        subtitle: String,
        accent: Int,
        rows: List<Triple<String, String, String>>
    ): File? {
        val doc = PdfDocument()
        return try {
            val dateStr = SimpleDateFormat("d MMMM yyyy, HH:mm", Locale.forLanguageTag("tr-TR")).format(Date())
            val textDark = Color.parseColor("#0F172A")
            val textMuted = Color.parseColor("#475569")
            val zebraCol = Color.parseColor("#F8FAFC")
            val lineP = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#CBD5E1"); strokeWidth = 0.6f; style = Paint.Style.STROKE }
            val titleP = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE; textSize = 16.5f; typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD) }
            val subP = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE; textSize = 8.6f; alpha = 225 }
            val boldP = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = textDark; textSize = 9.6f; typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD) }
            val metaP = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = textMuted; textSize = 8.4f }

            var pageNum = 1
            var page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_W, PAGE_H, pageNum).create())
            var canvas: Canvas = page.canvas
            var y = TOP_MARGIN

            fun finishPage() {
                canvas.drawText("docscanner • $title • Sayfa $pageNum", PAGE_W / 2f, PAGE_H - 18f, TextPaint(metaP).apply { textAlign = Paint.Align.CENTER })
                doc.finishPage(page)
            }

            fun ensureSpace(h: Float) {
                if (y + h > PAGE_H - BOTTOM_MARGIN) {
                    finishPage()
                    pageNum++
                    page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_W, PAGE_H, pageNum).create())
                    canvas = page.canvas
                    canvas.drawColor(Color.WHITE)
                    y = TOP_MARGIN
                }
            }

            fun makeLayout(text: String, paint: TextPaint, width: Int): StaticLayout =
                StaticLayout.Builder.obtain(text, 0, text.length, paint, width.coerceAtLeast(40))
                    .setLineSpacing(2f, 1.12f)
                    .build()

            canvas.drawColor(Color.WHITE)
            canvas.drawRoundRect(RectF(MARGIN_X, y, PAGE_W - MARGIN_X, y + 72f), 12f, 12f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accent })
            canvas.drawText(title, MARGIN_X + 16f, y + 30f, titleP)
            canvas.drawText("$subtitle  •  $dateStr", MARGIN_X + 16f, y + 50f, subP)
            y += 88f

            if (rows.isEmpty()) {
                canvas.drawText("Listede henüz kayıt bulunmuyor.", MARGIN_X + 8f, y + 18f, boldP)
            } else {
                rows.forEachIndexed { idx, (head, meta, extra) ->
                    val hL = makeLayout("${idx + 1}. $head", boldP, CONTENT_W - 20)
                    val mL = if (meta.isNotBlank()) makeLayout(meta, metaP, CONTENT_W - 20) else null
                    val eL = if (extra.isNotBlank()) makeLayout(extra, metaP, CONTENT_W - 20) else null
                    val cardH = hL.height + (mL?.height?.plus(3) ?: 0) + (eL?.height?.plus(3) ?: 0) + 16f
                    ensureSpace(cardH + 6f)
                    val rect = RectF(MARGIN_X, y, PAGE_W - MARGIN_X, y + cardH)
                    canvas.drawRoundRect(rect, 8f, 8f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = if (idx % 2 == 0) zebraCol else Color.WHITE })
                    canvas.drawRoundRect(rect, 8f, 8f, lineP)
                    var cy = y + 8f
                    canvas.save(); canvas.translate(MARGIN_X + 10f, cy); hL.draw(canvas); canvas.restore()
                    cy += hL.height + 3f
                    mL?.let { canvas.save(); canvas.translate(MARGIN_X + 10f, cy); it.draw(canvas); canvas.restore(); cy += it.height + 3f }
                    eL?.let { canvas.save(); canvas.translate(MARGIN_X + 10f, cy); it.draw(canvas); canvas.restore() }
                    y += cardH + 6f
                }
            }
            finishPage()
            FileOutputStream(file).use { doc.writeTo(it) }
            if (file.exists() && file.length() > 0L) file else null
        } catch (e: Exception) {
            Log.e(TAG, "writeDirectoryPdf failed", e)
            CrashGuard.recordException(context, "Rehber/Envanter PDF Dışa Aktarma", e)
            runCatching { file.delete() }
            null
        } finally {
            runCatching { doc.close() }
        }
    }
}
