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
import java.io.File
import java.io.FileOutputStream
import java.io.OutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Generates an evidence-backed A4 PDF audit report containing trust score,
 * findings with severity & review status, verbatim evidence quotes,
 * recommended actions, verified clean points, and an optional objection letter draft.
 */
object AnomalyAuditPdfExporter {

    private const val TAG = "AnomalyAuditPdfExporter"
    private const val PAGE_W = 595
    private const val PAGE_H = 842
    private const val MARGIN_X = 36f
    private const val TOP_MARGIN = 44f
    private const val BOTTOM_MARGIN = 50f
    private const val CONTENT_W = (PAGE_W - MARGIN_X * 2f).toInt()

    private fun writePdf(
        context: Context,
        outputStream: OutputStream,
        documentTitle: String,
        result: AiAnomalyScanResult,
        reviewedFindingIds: Set<String>,
        disputeLetterText: String
    ): Boolean {
        val doc = PdfDocument()
        return try {
            val safeTitle = documentTitle.ifBlank { result.documentTitle.ifBlank { "Denetim Raporu" } }
            val dateStr = SimpleDateFormat("d MMMM yyyy, HH:mm", Locale.forLanguageTag("tr-TR")).format(Date())

            val accent = Color.parseColor("#B45309")
            val accentSoft = Color.parseColor("#FEF3C7")
            val scoreColor = when {
                result.trustScore >= 80 -> Color.parseColor("#0F766E")
                result.trustScore >= 55 -> Color.parseColor("#D97706")
                else -> Color.parseColor("#DC2626")
            }
            val scoreSoft = when {
                result.trustScore >= 80 -> Color.parseColor("#ECFDF5")
                result.trustScore >= 55 -> Color.parseColor("#FFFBEB")
                else -> Color.parseColor("#FEF2F2")
            }
            val textDark = Color.parseColor("#0F172A")
            val textMuted = Color.parseColor("#475569")
            val borderCol = Color.parseColor("#CBD5E1")
            val cardBg = Color.parseColor("#F8FAFC")
            val greenCol = Color.parseColor("#0F766E")
            val greenSoft = Color.parseColor("#ECFDF5")

            val bannerTitlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = 16f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val bannerSubPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#FDE68A")
                textSize = 9.5f
            }
            val sectionPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = accent
                textSize = 11.5f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val titleBoldPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = textDark
                textSize = 10.5f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val bodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = textDark
                textSize = 9.5f
            }
            val quotePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#334155")
                textSize = 9f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.ITALIC)
            }
            val badgePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                textSize = 8f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val metaPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = textMuted
                textSize = 8.5f
            }

            var pageNumber = 1
            var page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_W, PAGE_H, pageNumber).create())
            var canvas: Canvas = page.canvas
            val maxY = PAGE_H - BOTTOM_MARGIN

            fun finishCurrentPage() {
                val divider = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = borderCol
                    strokeWidth = 0.7f
                }
                canvas.drawLine(MARGIN_X, PAGE_H - 36f, PAGE_W - MARGIN_X, PAGE_H - 36f, divider)
                canvas.drawText(
                    "docscanner • Kanıtlı Gizli Ücret & Anomali Denetim Raporu",
                    MARGIN_X,
                    PAGE_H - 22f,
                    metaPaint
                )
                val pText = "Sayfa $pageNumber"
                canvas.drawText(pText, PAGE_W - MARGIN_X - metaPaint.measureText(pText), PAGE_H - 22f, metaPaint)
                doc.finishPage(page)
            }

            fun startNextPage(): Float {
                finishCurrentPage()
                pageNumber++
                page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_W, PAGE_H, pageNumber).create())
                canvas = page.canvas
                canvas.drawColor(Color.WHITE)
                canvas.drawText("${safeTitle.take(46)} • Kanıtlı Denetim Raporu", MARGIN_X, 26f, metaPaint)
                val line = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = borderCol
                    strokeWidth = 0.6f
                }
                canvas.drawLine(MARGIN_X, 32f, PAGE_W - MARGIN_X, 32f, line)
                return TOP_MARGIN
            }

            canvas.drawColor(Color.WHITE)

            // Header banner
            val tLayout = StaticLayout.Builder.obtain(
                safeTitle, 0, safeTitle.length, bannerTitlePaint, CONTENT_W - 28
            ).setMaxLines(2).build()
            val headerH = 20f + tLayout.height + 28f
            val bannerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accent }
            canvas.drawRoundRect(RectF(MARGIN_X, 28f, PAGE_W - MARGIN_X, 28f + headerH), 10f, 10f, bannerPaint)
            canvas.save()
            canvas.translate(MARGIN_X + 14f, 40f)
            tLayout.draw(canvas)
            canvas.restore()
            canvas.drawText(
                "Kanıtlı Denetim Raporu  •  ${result.documentKind.ifBlank { "Belge" }}  •  $dateStr",
                MARGIN_X + 14f,
                28f + headerH - 11f,
                bannerSubPaint
            )

            var y = 28f + headerH + 14f

            // Trust score & summary card
            val reviewedCount = result.findings.count { it.id in reviewedFindingIds }
            val verdictLayout = if (result.verdictSummary.isNotBlank()) {
                StaticLayout.Builder.obtain(
                    result.verdictSummary, 0, result.verdictSummary.length, bodyPaint, CONTENT_W - 24
                ).setLineSpacing(2.5f, 1.12f).build()
            } else null

            val sumCardH = 54f +
                (if (result.totalSuspiciousAmount.isNotBlank()) 22f else 0f) +
                (if (verdictLayout != null) verdictLayout.height + 10f else 0f)

            val sumBg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = scoreSoft }
            val sumBd = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = scoreColor
                style = Paint.Style.STROKE
                strokeWidth = 0.9f
            }
            canvas.drawRoundRect(RectF(MARGIN_X, y, PAGE_W - MARGIN_X, y + sumCardH), 8f, 8f, sumBg)
            canvas.drawRoundRect(RectF(MARGIN_X, y, PAGE_W - MARGIN_X, y + sumCardH), 8f, 8f, sumBd)

            val scoreText = "Güven Skoru: ${result.trustScore} / 100"
            val scorePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = scoreColor
                textSize = 12f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            canvas.drawText(scoreText, MARGIN_X + 12f, y + 20f, scorePaint)
            val statusSummary = "${result.findings.size} bulgu  •  $reviewedCount/${result.findings.size} kontrol edildi"
            canvas.drawText(
                statusSummary,
                PAGE_W - MARGIN_X - 12f - metaPaint.measureText(statusSummary),
                y + 19f,
                metaPaint
            )

            // Progress bar
            val barRect = RectF(MARGIN_X + 12f, y + 28f, PAGE_W - MARGIN_X - 12f, y + 36f)
            val trackP = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#E2E8F0") }
            val fillP = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = scoreColor }
            canvas.drawRoundRect(barRect, 4f, 4f, trackP)
            val fillW = (barRect.width() * (result.trustScore / 100f).coerceIn(0f, 1f))
            canvas.drawRoundRect(RectF(barRect.left, barRect.top, barRect.left + fillW, barRect.bottom), 4f, 4f, fillP)

            var innerY = y + 48f
            if (result.totalSuspiciousAmount.isNotBlank()) {
                val amtPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = scoreColor
                    textSize = 9.5f
                    typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                }
                canvas.drawText("Toplam Şüpheli / Ek Tutar Etkisi: ${result.totalSuspiciousAmount}", MARGIN_X + 12f, innerY + 6f, amtPaint)
                innerY += 20f
            }
            if (verdictLayout != null) {
                canvas.save()
                canvas.translate(MARGIN_X + 12f, innerY)
                verdictLayout.draw(canvas)
                canvas.restore()
            }
            y += sumCardH + 16f

            // Findings section
            if (result.findings.isNotEmpty()) {
                canvas.drawText("Tespit Edilen Bulgular (${result.findings.size})", MARGIN_X, y + 10f, sectionPaint)
                y += 18f

                result.findings.forEachIndexed { idx, f ->
                    val isReviewed = f.id in reviewedFindingIds
                    val sevCol = when (f.severity) {
                        AnomalySeverity.HIGH -> Color.parseColor("#DC2626")
                        AnomalySeverity.MEDIUM -> Color.parseColor("#D97706")
                        AnomalySeverity.LOW -> Color.parseColor("#0284C7")
                    }
                    val sevBg = when (f.severity) {
                        AnomalySeverity.HIGH -> Color.parseColor("#FEE2E2")
                        AnomalySeverity.MEDIUM -> Color.parseColor("#FEF3C7")
                        AnomalySeverity.LOW -> Color.parseColor("#E0F2FE")
                    }

                    val headingStr = "${idx + 1}. ${f.title}"
                    val headLayout = StaticLayout.Builder.obtain(
                        headingStr, 0, headingStr.length, titleBoldPaint, CONTENT_W - 140
                    ).setLineSpacing(1.5f, 1.05f).build()
                    val metaStr = buildString {
                        append(f.category.label)
                        if (f.amountOrImpact.isNotBlank()) append("  •  Etki: ${f.amountOrImpact}")
                    }
                    val explLayout = if (f.explanation.isNotBlank()) {
                        StaticLayout.Builder.obtain(
                            f.explanation, 0, f.explanation.length, bodyPaint, CONTENT_W - 24
                        ).setLineSpacing(2f, 1.12f).build()
                    } else null
                    val quoteLayout = if (f.evidenceQuote.isNotBlank()) {
                        val q = "Kanıt Alıntısı: \"${f.evidenceQuote}\""
                        StaticLayout.Builder.obtain(
                            q, 0, q.length, quotePaint, CONTENT_W - 36
                        ).setLineSpacing(1.8f, 1.1f).build()
                    } else null
                    val adviceLayout = if (f.actionAdvice.isNotBlank()) {
                        val a = "Önerilen Adım: ${f.actionAdvice}"
                        StaticLayout.Builder.obtain(
                            a, 0, a.length, bodyPaint, CONTENT_W - 24
                        ).setLineSpacing(1.8f, 1.1f).build()
                    } else null

                    val blockH = 14f +
                        headLayout.height + 16f +
                        (if (explLayout != null) explLayout.height + 8f else 0f) +
                        (if (quoteLayout != null) quoteLayout.height + 18f else 0f) +
                        (if (adviceLayout != null) adviceLayout.height + 10f else 0f) +
                        8f

                    if (y + blockH > maxY && y > TOP_MARGIN + 20f) {
                        y = startNextPage()
                    }

                    val bgP = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = if (isReviewed) greenSoft else cardBg }
                    val bdP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = if (isReviewed) greenCol else sevCol
                        style = Paint.Style.STROKE
                        strokeWidth = 0.8f
                    }
                    canvas.drawRoundRect(RectF(MARGIN_X, y, PAGE_W - MARGIN_X, y + blockH), 8f, 8f, bgP)
                    canvas.drawRoundRect(RectF(MARGIN_X, y, PAGE_W - MARGIN_X, y + blockH), 8f, 8f, bdP)

                    // Left stripe
                    val stripeP = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = if (isReviewed) greenCol else sevCol }
                    canvas.drawRoundRect(RectF(MARGIN_X, y, MARGIN_X + 4f, y + blockH), 2f, 2f, stripeP)

                    // Title
                    var cy = y + 10f
                    canvas.save()
                    canvas.translate(MARGIN_X + 12f, cy)
                    headLayout.draw(canvas)
                    canvas.restore()

                    // Severity & reviewed badges on top-right
                    val sevText = f.severity.label
                    val sevW = badgePaint.measureText(sevText) + 12f
                    val sevRect = RectF(PAGE_W - MARGIN_X - 10f - sevW, y + 9f, PAGE_W - MARGIN_X - 10f, y + 23f)
                    canvas.drawRoundRect(sevRect, 4f, 4f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = sevBg })
                    badgePaint.color = sevCol
                    canvas.drawText(sevText, sevRect.left + 6f, sevRect.bottom - 4f, badgePaint)

                    val revText = if (isReviewed) "✓ Kontrol Edildi" else "Bekliyor"
                    val revW = badgePaint.measureText(revText) + 12f
                    val revRect = RectF(sevRect.left - 5f - revW, y + 9f, sevRect.left - 5f, y + 23f)
                    canvas.drawRoundRect(
                        revRect, 4f, 4f,
                        Paint(Paint.ANTI_ALIAS_FLAG).apply {
                            color = if (isReviewed) Color.parseColor("#D1FAE5") else Color.parseColor("#E2E8F0")
                        }
                    )
                    badgePaint.color = if (isReviewed) greenCol else textMuted
                    canvas.drawText(revText, revRect.left + 6f, revRect.bottom - 4f, badgePaint)

                    cy += headLayout.height + 4f
                    canvas.drawText(metaStr, MARGIN_X + 12f, cy + 9f, metaPaint)
                    cy += 16f

                    if (explLayout != null) {
                        canvas.save()
                        canvas.translate(MARGIN_X + 12f, cy)
                        explLayout.draw(canvas)
                        canvas.restore()
                        cy += explLayout.height + 8f
                    }
                    if (quoteLayout != null) {
                        val qRect = RectF(MARGIN_X + 12f, cy, PAGE_W - MARGIN_X - 12f, cy + quoteLayout.height + 12f)
                        canvas.drawRoundRect(qRect, 5f, 5f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accentSoft })
                        canvas.save()
                        canvas.translate(MARGIN_X + 18f, cy + 6f)
                        quoteLayout.draw(canvas)
                        canvas.restore()
                        cy += quoteLayout.height + 18f
                    }
                    if (adviceLayout != null) {
                        canvas.save()
                        canvas.translate(MARGIN_X + 12f, cy)
                        adviceLayout.draw(canvas)
                        canvas.restore()
                    }
                    y += blockH + 9f
                }
            }

            // Verified clean points
            if (result.verifiedCleanPoints.isNotEmpty()) {
                val joined = result.verifiedCleanPoints.joinToString("\n") { "✓  $it" }
                val cleanLayout = StaticLayout.Builder.obtain(
                    joined, 0, joined.length, bodyPaint, CONTENT_W - 24
                ).setLineSpacing(3f, 1.15f).build()
                val cH = 26f + cleanLayout.height + 10f
                if (y + cH > maxY) y = startNextPage()
                canvas.drawRoundRect(
                    RectF(MARGIN_X, y, PAGE_W - MARGIN_X, y + cH), 8f, 8f,
                    Paint(Paint.ANTI_ALIAS_FLAG).apply { color = greenSoft }
                )
                canvas.drawRoundRect(
                    RectF(MARGIN_X, y, PAGE_W - MARGIN_X, y + cH), 8f, 8f,
                    Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = greenCol
                        style = Paint.Style.STROKE
                        strokeWidth = 0.8f
                    }
                )
                val gHead = TextPaint(sectionPaint).apply { color = greenCol }
                canvas.drawText("Doğrulanmış Temiz Kalemler", MARGIN_X + 12f, y + 17f, gHead)
                canvas.save()
                canvas.translate(MARGIN_X + 12f, y + 25f)
                cleanLayout.draw(canvas)
                canvas.restore()
                y += cH + 16f
            }

            // Optional Objection / Dispute Letter Draft (paginates line-by-line safely)
            val cleanLetter = disputeLetterText.trim()
            if (cleanLetter.isNotEmpty()) {
                if (y + 52f > maxY) y = startNextPage()
                canvas.drawText("İtiraz ve Düzeltme Talebi Metni (Ek)", MARGIN_X, y + 11f, sectionPaint)
                y += 19f

                val letterPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = textDark
                    textSize = 9.5f
                }
                val paragraphs = cleanLetter.split("\n")
                paragraphs.forEach { rawPara ->
                    val para = rawPara.trimEnd()
                    if (para.isEmpty()) {
                        y += 7f
                        if (y > maxY) y = startNextPage()
                        return@forEach
                    }
                    val pLayout = StaticLayout.Builder.obtain(
                        para, 0, para.length, letterPaint, CONTENT_W - 20
                    ).setLineSpacing(2.5f, 1.15f).build()
                    if (y + pLayout.height + 6f > maxY && y > TOP_MARGIN + 20f) {
                        y = startNextPage()
                    }
                    canvas.save()
                    canvas.translate(MARGIN_X + 10f, y)
                    pLayout.draw(canvas)
                    canvas.restore()
                    y += pLayout.height + 4.5f
                }
            }

            finishCurrentPage()
            doc.writeTo(outputStream)
            true
        } catch (e: Exception) {
            Log.e(TAG, "writePdf failed", e)
            CrashGuard.recordException(context, "Anomali Denetim PDF Yazma", e)
            false
        } finally {
            doc.close()
        }
    }

    fun exportToFile(
        context: Context,
        documentTitle: String,
        result: AiAnomalyScanResult,
        reviewedFindingIds: Set<String>,
        disputeLetterText: String
    ): File? {
        val cleanName = documentTitle.ifBlank { "Denetim_Raporu" }
            .replace(Regex("[^a-zA-Z0-9çğıöşüÇĞİÖŞÜ_-]"), "_")
            .take(36)
        val outFile = File(
            DocumentImageProcessor.getExportDir(context),
            "${cleanName}_Kanitli_Denetim_${System.currentTimeMillis()}.pdf"
        )
        return try {
            val ok = FileOutputStream(outFile).use { fos ->
                writePdf(context, fos, documentTitle, result, reviewedFindingIds, disputeLetterText)
            }
            if (ok && outFile.exists() && outFile.length() > 0L) {
                outFile
            } else {
                outFile.delete()
                null
            }
        } catch (e: Exception) {
            Log.e(TAG, "exportToFile failed", e)
            CrashGuard.recordException(context, "Anomali Denetim PDF Dosya", e)
            outFile.delete()
            null
        }
    }

    fun exportToUri(
        context: Context,
        targetUri: Uri,
        documentTitle: String,
        result: AiAnomalyScanResult,
        reviewedFindingIds: Set<String>,
        disputeLetterText: String
    ): Boolean {
        return try {
            context.contentResolver.openOutputStream(targetUri)?.use { out ->
                writePdf(context, out, documentTitle, result, reviewedFindingIds, disputeLetterText)
            } ?: false
        } catch (e: Exception) {
            Log.e(TAG, "exportToUri failed", e)
            CrashGuard.recordException(context, "Anomali Denetim PDF Kaydetme", e)
            false
        }
    }
}
