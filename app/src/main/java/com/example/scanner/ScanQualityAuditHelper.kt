package com.example.scanner

import android.content.Context
import android.graphics.BitmapFactory
import android.graphics.Color
import com.example.core.CrashGuard
import com.example.data.DocumentWithPages
import com.example.security.VaultSecurityManager
import java.io.File
import kotlin.math.sqrt

object ScanQualityAuditHelper {

    fun auditDocument(
        context: Context,
        doc: DocumentWithPages,
        workflowStatus: DocumentWorkflowStatus
    ): DocumentQualityAuditResult {
        val pages = doc.sortedPages
        val pageResults = pages.mapIndexed { idx, page ->
            auditSinglePage(context, page.id, idx + 1, page.processedPath)
        }

        val hasOcrText = doc.document.extractedText.isNotBlank()
        val hasWorkflowStatus = workflowStatus != DocumentWorkflowStatus.NONE
        val hasTagsOrReminder = doc.document.tagList.isNotEmpty() || doc.document.reminderAt != null

        val avgVisualScore = if (pageResults.isEmpty()) {
            0
        } else {
            pageResults.map {
                (it.sharpnessScore * 0.45 + it.contrastScore * 0.30 + it.brightnessScore * 0.25).toInt()
            }.average().toInt()
        }

        var bonusPenalty = 0
        if (hasOcrText) bonusPenalty += 5 else bonusPenalty -= 8
        if (hasWorkflowStatus) bonusPenalty += 3
        if (hasTagsOrReminder) bonusPenalty += 2

        val overall = (avgVisualScore + bonusPenalty).coerceIn(0, 100)
        val severity = when {
            overall >= 74 && pageResults.none { it.severity == QualityAuditSeverity.FAIL } -> QualityAuditSeverity.PASS
            overall >= 52 -> QualityAuditSeverity.WARN
            else -> QualityAuditSeverity.FAIL
        }

        val recommendations = buildList {
            val blurryCount = pageResults.count { it.sharpnessScore < 45 }
            val darkCount = pageResults.count { it.brightnessScore < 45 }
            val lowContrastCount = pageResults.count { it.contrastScore < 45 }
            val lowResCount = pageResults.count { minOf(it.widthPx, it.heightPx) in 1 until 900 }

            if (pages.isEmpty()) add("Belgede taranmış sayfa bulunmuyor.")
            if (blurryCount > 0) add("$blurryCount sayfada netlik düşük görünüyor; yeniden tarama veya Belge+ filtresi önerilir.")
            if (darkCount > 0) add("$darkCount sayfa karanlık veya gölgeli; Gölge Temizle / Aydınlık filtresini deneyin.")
            if (lowContrastCount > 0) add("$lowContrastCount sayfada metin kontrastı düşük; Siyah-Beyaz veya Belge+ filtresi okunurluğu artırır.")
            if (lowResCount > 0) add("$lowResCount sayfa düşük çözünürlüklü (< 900 px); baskı için yüksek kalite tarama önerilir.")
            if (!hasOcrText && pages.isNotEmpty()) add("Aranabilirlik için belgede OCR metin taraması henüz yapılmamış.")
            if (!hasWorkflowStatus) add("Takip kolaylığı için bir durum etiketi (Bekliyor / Onaylandı / Ödendi) atayabilirsiniz.")
            if (isEmpty()) add("Tüm sayfalar net, iyi aydınlatılmış ve arşive hazır durumda.")
        }

        return DocumentQualityAuditResult(
            documentId = doc.document.id,
            documentTitle = doc.document.title,
            overallScore = overall,
            severity = severity,
            hasOcrText = hasOcrText,
            hasWorkflowStatus = hasWorkflowStatus,
            hasTagsOrReminder = hasTagsOrReminder,
            pageMetrics = pageResults,
            recommendations = recommendations
        )
    }

    private fun auditSinglePage(
        context: Context,
        pageId: Long,
        pageNumber: Int,
        rawPath: String
    ): PageQualityMetrics {
        var sampleBmp: android.graphics.Bitmap? = null
        return try {
            val readablePath = VaultSecurityManager.resolveReadablePath(context, rawPath)
            val file = File(readablePath)
            if (!file.exists()) {
                return PageQualityMetrics(
                    pageId = pageId,
                    pageNumber = pageNumber,
                    widthPx = 0,
                    heightPx = 0,
                    sharpnessScore = 0,
                    brightnessScore = 0,
                    contrastScore = 0,
                    severity = QualityAuditSeverity.FAIL,
                    issues = listOf("Görsel dosyası bulunamadı")
                )
            }

            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(readablePath, bounds)
            val fullW = bounds.outWidth.coerceAtLeast(0)
            val fullH = bounds.outHeight.coerceAtLeast(0)

            val loaded = DocumentImageProcessor.loadBitmapFromFile(readablePath, 240)
                ?: return PageQualityMetrics(
                    pageId = pageId,
                    pageNumber = pageNumber,
                    widthPx = fullW,
                    heightPx = fullH,
                    sharpnessScore = 0,
                    brightnessScore = 0,
                    contrastScore = 0,
                    severity = QualityAuditSeverity.FAIL,
                    issues = listOf("Görsel çözümlenemedi")
                )
            sampleBmp = loaded

            val w = loaded.width
            val h = loaded.height
            val pixels = IntArray(w * h)
            loaded.getPixels(pixels, 0, w, 0, 0, w, h)

            val lum = FloatArray(pixels.size)
            var sum = 0.0
            for (i in pixels.indices) {
                val c = pixels[i]
                val y = 0.299f * Color.red(c) + 0.587f * Color.green(c) + 0.114f * Color.blue(c)
                lum[i] = y
                sum += y
            }
            val mean = (sum / pixels.size.coerceAtLeast(1)).toFloat()

            var varSum = 0.0
            for (v in lum) {
                val d = v - mean
                varSum += d * d
            }
            val stdDev = sqrt(varSum / pixels.size.coerceAtLeast(1)).toFloat()

            // Discrete Laplacian variance for edge sharpness
            var lapSum = 0.0
            var lapSqSum = 0.0
            var lapCount = 0
            if (w > 2 && h > 2) {
                for (y in 1 until h - 1) {
                    val rowOffset = y * w
                    for (x in 1 until w - 1) {
                        val idx = rowOffset + x
                        val lap = lum[idx - 1] + lum[idx + 1] + lum[idx - w] + lum[idx + w] - 4f * lum[idx]
                        lapSum += lap
                        lapSqSum += lap * lap
                        lapCount++
                    }
                }
            }
            val lapMean = if (lapCount > 0) lapSum / lapCount else 0.0
            val lapVar = if (lapCount > 0) (lapSqSum / lapCount) - lapMean * lapMean else 0.0

            val sharpnessScore = when {
                lapVar >= 900 -> 96
                lapVar >= 520 -> 84
                lapVar >= 280 -> 70
                lapVar >= 140 -> 52
                lapVar >= 60 -> 34
                else -> 18
            }

            // Ideal scanned document brightness is roughly 145..235 (bright paper)
            val brightnessScore = when {
                mean in 145f..235f -> 95
                mean in 115f..145f -> 78
                mean in 235f..248f -> 80
                mean in 85f..115f -> 56
                mean > 248f -> 50
                else -> 30
            }

            val contrastScore = when {
                stdDev >= 54f -> 94
                stdDev >= 38f -> 82
                stdDev >= 25f -> 65
                stdDev >= 16f -> 46
                else -> 24
            }

            val issues = buildList {
                if (minOf(fullW, fullH) in 1 until 900) add("Düşük çözünürlük (${fullW}×${fullH})")
                if (sharpnessScore < 50) add("Bulanıklık / düşük netlik")
                if (mean < 110f) add("Karanlık veya gölgeli pozlama")
                if (mean > 248f) add("Aşırı parlak / soluk tarama")
                if (contrastScore < 48) add("Düşük metin kontrastı")
            }

            val pageComposite = (sharpnessScore * 0.45 + contrastScore * 0.30 + brightnessScore * 0.25).toInt()
            val severity = when {
                pageComposite >= 74 && issues.isEmpty() -> QualityAuditSeverity.PASS
                pageComposite >= 52 -> QualityAuditSeverity.WARN
                else -> QualityAuditSeverity.FAIL
            }

            PageQualityMetrics(
                pageId = pageId,
                pageNumber = pageNumber,
                widthPx = fullW,
                heightPx = fullH,
                sharpnessScore = sharpnessScore,
                brightnessScore = brightnessScore,
                contrastScore = contrastScore,
                severity = severity,
                issues = issues
            )
        } catch (e: Throwable) {
            CrashGuard.recordException(context, "Tarama Kalitesi Denetimi", e)
            PageQualityMetrics(
                pageId = pageId,
                pageNumber = pageNumber,
                widthPx = 0,
                heightPx = 0,
                sharpnessScore = 0,
                brightnessScore = 0,
                contrastScore = 0,
                severity = QualityAuditSeverity.FAIL,
                issues = listOf("Görsel analiz edilirken hata oluştu")
            )
        } finally {
            runCatching { sampleBmp?.recycle() }
        }
    }
}
