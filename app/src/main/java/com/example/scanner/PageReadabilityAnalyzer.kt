package com.example.scanner

import android.graphics.Bitmap
import kotlin.math.abs
import kotlin.math.roundToInt

enum class ReadabilityGrade(val label: String) {
    EXCELLENT("Çok Net"),
    GOOD("İyi"),
    FAIR("Orta"),
    POOR("Bulanık / Soluk")
}

data class PageReadabilityReport(
    val scorePercent: Int,
    val grade: ReadabilityGrade,
    val contrastRange: Int,
    val edgeSharpness: Float,
    val glarePercent: Int,
    val suggestionText: String?,
    val suggestedFilter: ScanFilter?
)

/**
 * Pure-Kotlin readability scorer operating on a downscaled grayscale luminance grid (0..255).
 * Estimates dynamic contrast (p95 - p5), edge crispness (mean local gradient), and blown-out glare.
 */
fun computeReadabilityReportFromLuma(
    luma: IntArray,
    width: Int,
    height: Int
): PageReadabilityReport {
    if (luma.isEmpty() || width < 2 || height < 2 || luma.size < width * height) {
        return PageReadabilityReport(
            scorePercent = 70,
            grade = ReadabilityGrade.GOOD,
            contrastRange = 120,
            edgeSharpness = 12f,
            glarePercent = 0,
            suggestionText = null,
            suggestedFilter = null
        )
    }

    val total = width * height
    val hist = IntArray(256)
    var glareCount = 0
    for (i in 0 until total) {
        val v = luma[i].coerceIn(0, 255)
        hist[v]++
        if (v >= 250) glareCount++
    }

    val lowTarget = (total * 0.05).roundToInt().coerceAtLeast(1)
    val highTarget = (total * 0.95).roundToInt().coerceAtLeast(lowTarget)
    var cum = 0
    var p5 = 0
    var p95 = 255
    var foundLow = false
    for (bin in 0..255) {
        cum += hist[bin]
        if (!foundLow && cum >= lowTarget) {
            p5 = bin
            foundLow = true
        }
        if (cum >= highTarget) {
            p95 = bin
            break
        }
    }
    val contrastRange = (p95 - p5).coerceIn(0, 255)

    // Measure average horizontal + vertical gradient magnitude (sharpness proxy)
    var gradSum = 0L
    var gradCount = 0
    for (y in 0 until height - 1) {
        val row = y * width
        val nextRow = (y + 1) * width
        for (x in 0 until width - 1) {
            val c = luma[row + x]
            val dx = abs(luma[row + x + 1] - c)
            val dy = abs(luma[nextRow + x] - c)
            gradSum += (dx + dy)
            gradCount++
        }
    }
    val edgeSharpness = if (gradCount > 0) gradSum.toFloat() / gradCount.toFloat() else 0f
    val glarePercent = ((glareCount.toFloat() / total.toFloat()) * 100f).roundToInt().coerceIn(0, 100)

    // Weighted score out of 100
    val contrastScore = (contrastRange / 170f).coerceIn(0f, 1f) * 52f
    val sharpScore = (edgeSharpness / 22f).coerceIn(0f, 1f) * 38f
    val glarePenalty = if (glarePercent > 75) 14f else if (glarePercent > 60) 6f else 0f
    val baseBonus = 10f
    val score = (contrastScore + sharpScore + baseBonus - glarePenalty).roundToInt().coerceIn(15, 99)

    val grade = when {
        score >= 82 -> ReadabilityGrade.EXCELLENT
        score >= 66 -> ReadabilityGrade.GOOD
        score >= 48 -> ReadabilityGrade.FAIR
        else -> ReadabilityGrade.POOR
    }

    val (suggestion, filter) = when {
        contrastRange < 95 -> "Düşük kontrast • Otsu S/B öner" to ScanFilter.BW_OTSU
        edgeSharpness < 6f -> "Yumuşak odak • Sihirli Renk öner" to ScanFilter.MAGIC_COLOR
        glarePercent > 75 -> "Yüksek parlama • Gri Ton öner" to ScanFilter.GRAY
        score < 60 -> "Metin netleştirme • Wolf S/B öner" to ScanFilter.WOLF_BW
        else -> null to null
    }

    return PageReadabilityReport(
        scorePercent = score,
        grade = grade,
        contrastRange = contrastRange,
        edgeSharpness = edgeSharpness,
        glarePercent = glarePercent,
        suggestionText = suggestion,
        suggestedFilter = filter
    )
}

/**
 * Downsamples a bitmap to ~160px on its longest side and computes its readability report off the UI thread.
 */
fun analyzeBitmapReadability(bitmap: Bitmap): PageReadabilityReport {
    val maxDim = 160
    val srcW = bitmap.width.coerceAtLeast(1)
    val srcH = bitmap.height.coerceAtLeast(1)
    val scale = maxDim.toFloat() / maxOf(srcW, srcH).toFloat()
    val w = (srcW * scale).roundToInt().coerceIn(8, maxDim)
    val h = (srcH * scale).roundToInt().coerceIn(8, maxDim)
    val scaled = Bitmap.createScaledBitmap(bitmap, w, h, true)
    val pixels = IntArray(w * h)
    scaled.getPixels(pixels, 0, w, 0, 0, w, h)
    if (scaled !== bitmap) scaled.recycle()

    val luma = IntArray(w * h)
    for (i in pixels.indices) {
        val px = pixels[i]
        val r = (px shr 16) and 0xFF
        val g = (px shr 8) and 0xFF
        val b = px and 0xFF
        luma[i] = ((299 * r + 587 * g + 114 * b) / 1000).coerceIn(0, 255)
    }
    return computeReadabilityReportFromLuma(luma, w, h)
}
