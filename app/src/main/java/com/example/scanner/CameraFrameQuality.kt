package com.example.scanner

import java.nio.ByteBuffer
import kotlin.math.abs

/**
 * Lightweight real-time Y-plane camera frame metrics used in the scanner HUD
 * to warn against specular glare, motion blur / out-of-focus frames, and low light.
 */
data class CameraFrameQuality(
    val averageLuma: Float = 128f,
    val sharpnessScore: Int = 50,
    val glarePercent: Int = 0,
    val isGlareHigh: Boolean = false,
    val isBlurry: Boolean = false,
    val isLowLight: Boolean = false
) {
    val isReadyForCrispCapture: Boolean
        get() = !isGlareHigh && !isBlurry
}

object CameraFrameQualityAnalyzer {

    /**
     * Evaluates center-weighted luma, local edge sharpness, and specular highlight glare
     * directly from a YUV_420_888 Y-plane buffer with zero bitmap allocations.
     */
    fun evaluateYPlaneQuality(
        yBuffer: ByteBuffer,
        width: Int,
        height: Int,
        rowStride: Int,
        pixelStride: Int
    ): CameraFrameQuality? {
        if (width < 24 || height < 24 || rowStride <= 0 || pixelStride <= 0) return null
        val cap = yBuffer.capacity()
        if (cap <= 0) return null

        val gridW = 24
        val gridH = 24
        val samples = IntArray(gridW * gridH)

        // Focus on the central 76% framing area where the document normally sits
        val startX = (width * 0.12f).toInt().coerceIn(0, width - 1)
        val endX = (width * 0.88f).toInt().coerceIn(startX + 1, width)
        val startY = (height * 0.12f).toInt().coerceIn(0, height - 1)
        val endY = (height * 0.88f).toInt().coerceIn(startY + 1, height)
        val spanX = (endX - startX).coerceAtLeast(1)
        val spanY = (endY - startY).coerceAtLeast(1)

        for (gy in 0 until gridH) {
            val py = startY + (gy * spanY) / gridH
            val rowOffset = py * rowStride
            for (gx in 0 until gridW) {
                val px = startX + (gx * spanX) / gridW
                val idx = rowOffset + px * pixelStride
                samples[gy * gridW + gx] = if (idx in 0 until cap) {
                    yBuffer.get(idx).toInt() and 0xFF
                } else {
                    128
                }
            }
        }
        return evaluateSamplesQuality(samples, gridW, gridH)
    }

    /**
     * Pure JVM-testable evaluator operating on a 2D [gridW] x [gridH] luma sample grid (0..255).
     */
    fun evaluateSamplesQuality(
        samples: IntArray,
        gridW: Int,
        gridH: Int
    ): CameraFrameQuality {
        if (gridW < 2 || gridH < 2 || samples.size < gridW * gridH) {
            return CameraFrameQuality()
        }
        val total = gridW * gridH
        var sumLuma = 0L
        var glareCount = 0
        var gradSum = 0L
        var gradCount = 0

        for (y in 0 until gridH) {
            val rowBase = y * gridW
            for (x in 0 until gridW) {
                val v = samples[rowBase + x].coerceIn(0, 255)
                sumLuma += v
                if (v >= 246) {
                    glareCount++
                }
                if (x + 1 < gridW) {
                    gradSum += abs(v - samples[rowBase + x + 1].coerceIn(0, 255))
                    gradCount++
                }
                if (y + 1 < gridH) {
                    gradSum += abs(v - samples[rowBase + gridW + x].coerceIn(0, 255))
                    gradCount++
                }
            }
        }

        val avgLuma = sumLuma.toFloat() / total.toFloat()
        val glarePct = ((glareCount * 100f) / total.toFloat()).toInt().coerceIn(0, 100)
        val avgGrad = if (gradCount > 0) gradSum.toFloat() / gradCount.toFloat() else 0f
        val sharpness = ((avgGrad / 20f) * 100f).toInt().coerceIn(0, 100)
        val isLowLight = avgLuma < 65f
        val isGlareHigh = glarePct >= 14 && avgLuma >= 115f
        val isBlurry = sharpness < 20 && !isLowLight

        return CameraFrameQuality(
            averageLuma = avgLuma,
            sharpnessScore = sharpness,
            glarePercent = glarePct,
            isGlareHigh = isGlareHigh,
            isBlurry = isBlurry,
            isLowLight = isLowLight
        )
    }
}
