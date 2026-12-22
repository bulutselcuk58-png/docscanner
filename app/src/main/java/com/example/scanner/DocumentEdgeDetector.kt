package com.example.scanner

import android.graphics.Bitmap
import android.graphics.Color
import java.nio.ByteBuffer
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

data class DetectionResult(
    val quad: DocumentQuad,
    val confidence: Float,
    val detected: Boolean
)

/**
 * Fast, pure-Kotlin on-device document boundary detector.
 * Runs in real-time on CameraX Y-plane buffers and on imported/captured Bitmaps
 * to provide immediate corner snap before (or alongside) Firebase AI vision refinement.
 */
object DocumentEdgeDetector {

    private const val ANALYSIS_WIDTH = 168

    fun detectFromBitmap(bitmap: Bitmap): DetectionResult {
        val aspect = bitmap.height.toFloat() / bitmap.width.toFloat().coerceAtLeast(1f)
        val w = ANALYSIS_WIDTH
        val h = (w * aspect).toInt().coerceIn(84, 280)
        val scaled = Bitmap.createScaledBitmap(bitmap, w, h, true)
        val pixels = IntArray(w * h)
        scaled.getPixels(pixels, 0, w, 0, 0, w, h)
        if (scaled !== bitmap) scaled.recycle()

        val luma = FloatArray(w * h) { i ->
            val p = pixels[i]
            val r = Color.red(p)
            val g = Color.green(p)
            val b = Color.blue(p)
            0.299f * r + 0.587f * g + 0.114f * b
        }
        return detectFromLuminance(luma, w, h)
    }

    fun detectFromYPlane(
        yBuffer: ByteBuffer,
        width: Int,
        height: Int,
        rowStride: Int,
        pixelStride: Int,
        rotationDegrees: Int
    ): DetectionResult {
        val rotated = rotationDegrees == 90 || rotationDegrees == 270
        val targetW = ANALYSIS_WIDTH
        val targetH = if (rotated) {
            (targetW * (width.toFloat() / height.toFloat().coerceAtLeast(1f))).toInt().coerceIn(84, 280)
        } else {
            (targetW * (height.toFloat() / width.toFloat().coerceAtLeast(1f))).toInt().coerceIn(84, 280)
        }

        val luma = FloatArray(targetW * targetH)
        val capacity = yBuffer.capacity()

        for (ty in 0 until targetH) {
            val ny = ty.toFloat() / (targetH - 1).coerceAtLeast(1)
            for (tx in 0 until targetW) {
                val nx = tx.toFloat() / (targetW - 1).coerceAtLeast(1)

                val (sxNorm, syNorm) = when (rotationDegrees) {
                    90 -> ny to (1f - nx)
                    180 -> (1f - nx) to (1f - ny)
                    270 -> (1f - ny) to nx
                    else -> nx to ny
                }

                val sx = (sxNorm * (width - 1)).toInt().coerceIn(0, width - 1)
                val sy = (syNorm * (height - 1)).toInt().coerceIn(0, height - 1)
                val idx = sy * rowStride + sx * pixelStride
                luma[ty * targetW + tx] = if (idx in 0 until capacity) {
                    (yBuffer.get(idx).toInt() and 0xFF).toFloat()
                } else {
                    0f
                }
            }
        }
        return detectFromLuminance(luma, targetW, targetH)
    }

    private fun detectFromLuminance(luma: FloatArray, w: Int, h: Int): DetectionResult {
        // 1. Light box-blur (3x3) to suppress text noise and emphasize page silhouette
        val smoothed = FloatArray(w * h)
        for (y in 1 until h - 1) {
            for (x in 1 until w - 1) {
                var sum = 0f
                for (dy in -1..1) {
                    val row = (y + dy) * w
                    for (dx in -1..1) {
                        sum += luma[row + x + dx]
                    }
                }
                smoothed[y * w + x] = sum / 9f
            }
        }

        // 2. Estimate center brightness vs border brightness to detect bright paper on darker surface
        var borderSum = 0f
        var borderCount = 0
        val bx = max(2, w / 12)
        val by = max(2, h / 12)
        for (y in 0 until h) {
            for (x in 0 until w) {
                if (x < bx || x >= w - bx || y < by || y >= h - by) {
                    borderSum += smoothed[y * w + x]
                    borderCount++
                }
            }
        }
        val borderMean = if (borderCount > 0) borderSum / borderCount else 100f

        var centerSum = 0f
        var centerCount = 0
        for (y in h / 4 until (h * 3) / 4) {
            for (x in w / 4 until (w * 3) / 4) {
                centerSum += smoothed[y * w + x]
                centerCount++
            }
        }
        val centerMean = if (centerCount > 0) centerSum / centerCount else 128f

        // Strategy A: Bright document mask (works best when paper is brighter than desk/table)
        val brightContrast = centerMean - borderMean
        if (brightContrast > 11f) {
            val threshold = borderMean + brightContrast * 0.40f
            val mask = BooleanArray(w * h) { i -> smoothed[i] >= threshold }
            val result = extractQuadFromLargestComponent(mask, w, h)
            if (result != null && result.confidence >= 0.40f) {
                return result
            }
        }

        // Strategy B: Sobel edge map envelope (handles bright-on-bright or textured desks)
        val grad = FloatArray(w * h)
        var gradMax = 1f
        var gradSum = 0f
        for (y in 2 until h - 2) {
            for (x in 2 until w - 2) {
                val gx = -smoothed[(y - 1) * w + (x - 1)] + smoothed[(y - 1) * w + (x + 1)] -
                    2f * smoothed[y * w + (x - 1)] + 2f * smoothed[y * w + (x + 1)] -
                    smoothed[(y + 1) * w + (x - 1)] + smoothed[(y + 1) * w + (x + 1)]
                val gy = -smoothed[(y - 1) * w + (x - 1)] - 2f * smoothed[(y - 1) * w + x] - smoothed[(y - 1) * w + (x + 1)] +
                    smoothed[(y + 1) * w + (x - 1)] + 2f * smoothed[(y + 1) * w + x] + smoothed[(y + 1) * w + (x + 1)]
                val mag = sqrt(gx * gx + gy * gy)
                grad[y * w + x] = mag
                if (mag > gradMax) gradMax = mag
                gradSum += mag
            }
        }

        val gradMean = gradSum / ((w - 4) * (h - 4)).coerceAtLeast(1)
        val edgeThresh = max(36f, gradMean * 2.15f).coerceAtMost(gradMax * 0.65f)
        val edgeMask = BooleanArray(w * h) { i -> grad[i] >= edgeThresh }
        val edgeResult = extractQuadFromEdgeBounds(edgeMask, w, h)
        if (edgeResult != null && edgeResult.confidence >= 0.35f) {
            return edgeResult
        }

        return DetectionResult(
            quad = DocumentQuad.defaultInset(0.08f),
            confidence = 0f,
            detected = false
        )
    }

    private fun extractQuadFromLargestComponent(
        mask: BooleanArray,
        w: Int,
        h: Int
    ): DetectionResult? {
        val visited = BooleanArray(w * h)
        val queue = IntArray(w * h)
        var bestPixels: IntArray? = null
        var bestCount = 0

        val minComponentSize = (w * h * 0.08f).toInt()
        val maxComponentSize = (w * h * 0.94f).toInt()

        for (y in 2 until h - 2 step 2) {
            for (x in 2 until w - 2 step 2) {
                val start = y * w + x
                if (!mask[start] || visited[start]) continue

                var head = 0
                var tail = 0
                queue[tail++] = start
                visited[start] = true

                while (head < tail) {
                    val idx = queue[head++]
                    val cx = idx % w
                    val cy = idx / w
                    if (cx > 1 && mask[idx - 1] && !visited[idx - 1]) {
                        visited[idx - 1] = true; queue[tail++] = idx - 1
                    }
                    if (cx < w - 2 && mask[idx + 1] && !visited[idx + 1]) {
                        visited[idx + 1] = true; queue[tail++] = idx + 1
                    }
                    if (cy > 1 && mask[idx - w] && !visited[idx - w]) {
                        visited[idx - w] = true; queue[tail++] = idx - w
                    }
                    if (cy < h - 2 && mask[idx + w] && !visited[idx + w]) {
                        visited[idx + w] = true; queue[tail++] = idx + w
                    }
                }

                if (tail > bestCount && tail in minComponentSize..maxComponentSize) {
                    bestCount = tail
                    bestPixels = queue.copyOf(tail)
                }
            }
        }

        val pixels = bestPixels ?: return null
        if (pixels.isEmpty()) return null

        // Collect boundary points of the largest component and pick extreme corners
        val boundary = ArrayList<NormPoint>(pixels.size / 4)
        for (idx in pixels) {
            val x = idx % w
            val y = idx / w
            val isEdge = x <= 1 || x >= w - 2 || y <= 1 || y >= h - 2 ||
                !mask[idx - 1] || !mask[idx + 1] || !mask[idx - w] || !mask[idx + w]
            if (isEdge) {
                boundary.add(NormPoint(x.toFloat() / (w - 1), y.toFloat() / (h - 1)))
            }
        }
        if (boundary.size < 16) return null

        val quad = findExtremeQuad(boundary)
        val area = quad.area()
        if (area < 0.12f || area > 0.94f) return null

        // Solidity / rectangularity score: how densely does the mask fill the quad bounding area?
        val maskArea = bestCount.toFloat() / (w * h).toFloat()
        val fillRatio = (maskArea / area).coerceIn(0f, 1.2f)
        if (fillRatio < 0.62f) return null

        val confidence = ((fillRatio - 0.50f) * 1.4f + min(area, 0.7f) * 0.4f).coerceIn(0f, 0.98f)
        return DetectionResult(
            quad = quad.coerceInBounds(),
            confidence = confidence,
            detected = confidence >= 0.45f
        )
    }

    private fun extractQuadFromEdgeBounds(
        edgeMask: BooleanArray,
        w: Int,
        h: Int
    ): DetectionResult? {
        val edgePoints = ArrayList<NormPoint>()
        for (y in 3 until h - 3) {
            for (x in 3 until w - 3) {
                if (edgeMask[y * w + x]) {
                    edgePoints.add(NormPoint(x.toFloat() / (w - 1), y.toFloat() / (h - 1)))
                }
            }
        }
        val minEdges = (w * h * 0.025f).toInt()
        if (edgePoints.size < minEdges) return null

        // Use percentile clamping to ignore stray outliers
        val xs = edgePoints.map { it.x }.sorted()
        val ys = edgePoints.map { it.y }.sorted()
        val pLow = 0.04f
        val pHigh = 0.96f
        val minX = xs[(xs.size * pLow).toInt().coerceIn(0, xs.lastIndex)]
        val maxX = xs[(xs.size * pHigh).toInt().coerceIn(0, xs.lastIndex)]
        val minY = ys[(ys.size * pLow).toInt().coerceIn(0, ys.lastIndex)]
        val maxY = ys[(ys.size * pHigh).toInt().coerceIn(0, ys.lastIndex)]

        val width = maxX - minX
        val height = maxY - minY
        val boxArea = width * height
        if (width < 0.28f || height < 0.28f || boxArea < 0.16f || boxArea > 0.93f) return null

        val filtered = edgePoints.filter {
            it.x in (minX - 0.03f)..(maxX + 0.03f) && it.y in (minY - 0.03f)..(maxY + 0.03f)
        }
        if (filtered.size < 20) return null

        val quad = findExtremeQuad(filtered)
        val quadArea = quad.area()
        if (quadArea < 0.14f || quadArea > 0.93f) return null

        val aspectScore = min(width / height, height / width).coerceIn(0f, 1f)
        val score = (0.28f + aspectScore * 0.22f + min(quadArea, 0.7f) * 0.18f).coerceIn(0f, 0.65f)
        return DetectionResult(
            quad = quad.coerceInBounds(),
            confidence = score,
            detected = score >= 0.44f
        )
    }

    private fun findExtremeQuad(points: List<NormPoint>): DocumentQuad {
        var tl = points[0]
        var tr = points[0]
        var br = points[0]
        var bl = points[0]

        var minSum = Float.MAX_VALUE
        var maxSum = -Float.MAX_VALUE
        var minDiff = Float.MAX_VALUE
        var maxDiff = -Float.MAX_VALUE

        for (p in points) {
            val sum = p.x + p.y
            val diff = p.y - p.x
            if (sum < minSum) { minSum = sum; tl = p }
            if (sum > maxSum) { maxSum = sum; br = p }
            if (diff < minDiff) { minDiff = diff; tr = p }
            if (diff > maxDiff) { maxDiff = diff; bl = p }
        }
        return DocumentQuad(tl, tr, br, bl).coerceInBounds()
    }
}
