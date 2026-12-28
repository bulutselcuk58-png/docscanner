package com.example.scanner

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import com.example.core.CrashGuard
import java.nio.ByteBuffer
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

data class DetectionResult(
    val quad: DocumentQuad,
    val confidence: Float,
    val detected: Boolean
)

/**
 * High-accuracy, pure-Kotlin on-device document boundary detector.
 * Runs in real-time on CameraX Y-plane buffers and on imported/captured Bitmaps
 * using multi-threshold bright/dark segmentation, Sobel edge filtering, and
 * convex quadrilateral validation.
 */
object DocumentEdgeDetector {

    private const val ANALYSIS_WIDTH = 240

    fun detectFromBitmap(bitmap: Bitmap, context: Context? = null): DetectionResult {
        if (bitmap.isRecycled || bitmap.width <= 0 || bitmap.height <= 0) {
            return DetectionResult(quad = DocumentQuad.fullFrame(), confidence = 0f, detected = false)
        }
        return try {
            val aspect = bitmap.height.toFloat() / bitmap.width.toFloat().coerceAtLeast(1f)
            val w = ANALYSIS_WIDTH
            val h = (w * aspect).toInt().coerceIn(120, 360)
            val scaled = Bitmap.createScaledBitmap(bitmap, w, h, true)
            val pixels = IntArray(w * h)
            try {
                scaled.getPixels(pixels, 0, w, 0, 0, w, h)
            } finally {
                if (scaled !== bitmap && !scaled.isRecycled) scaled.recycle()
            }

            val luma = FloatArray(w * h) { i ->
                val p = pixels[i]
                val r = Color.red(p)
                val g = Color.green(p)
                val b = Color.blue(p)
                0.299f * r + 0.587f * g + 0.114f * b
            }
            detectFromLuminanceGrid(luma, w, h)
        } catch (e: Throwable) {
            if (context != null) CrashGuard.recordException(context, "Belge Kenar Algılama (Görsel)", e)
            DetectionResult(quad = DocumentQuad.fullFrame(), confidence = 0f, detected = false)
        }
    }

    fun detectFromYPlane(
        yBuffer: ByteBuffer,
        width: Int,
        height: Int,
        rowStride: Int,
        pixelStride: Int,
        rotationDegrees: Int,
        context: Context? = null
    ): DetectionResult {
        if (width <= 0 || height <= 0 || rowStride <= 0 || pixelStride <= 0) {
            return DetectionResult(quad = DocumentQuad.fullFrame(), confidence = 0f, detected = false)
        }
        return try {
            val rotated = rotationDegrees == 90 || rotationDegrees == 270
            val targetW = ANALYSIS_WIDTH
            val targetH = if (rotated) {
                (targetW * (width.toFloat() / height.toFloat().coerceAtLeast(1f))).toInt().coerceIn(120, 360)
            } else {
                (targetW * (height.toFloat() / width.toFloat().coerceAtLeast(1f))).toInt().coerceIn(120, 360)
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
            detectFromLuminanceGrid(luma, targetW, targetH)
        } catch (e: Throwable) {
            if (context != null) CrashGuard.recordException(context, "Belge Kenar Algılama (Kamera)", e)
            DetectionResult(quad = DocumentQuad.fullFrame(), confidence = 0f, detected = false)
        }
    }

    /**
     * Pure-Kotlin detection entry point (also directly unit-testable on JVM).
     */
    fun detectFromLuminanceGrid(luma: FloatArray, w: Int, h: Int): DetectionResult {
        if (w < 24 || h < 24 || luma.size < w * h) {
            return DetectionResult(
                quad = DocumentQuad.fullFrame(),
                confidence = 0f,
                detected = false
            )
        }

        // 1. Two-pass 3x3 box blur (approximates Gaussian) to suppress fine text noise
        val pass1 = boxBlur3x3(luma, w, h)
        val smoothed = boxBlur3x3(pass1, w, h)

        // 2. Robust border & center luminance estimates using trimmed averages
        val bx = max(2, w / 14)
        val by = max(2, h / 14)
        val borderSamples = ArrayList<Float>((w + h) * 4)
        for (y in 0 until h) {
            val rowOff = y * w
            for (x in 0 until w) {
                if (x < bx || x >= w - bx || y < by || y >= h - by) {
                    borderSamples.add(smoothed[rowOff + x])
                }
            }
        }
        borderSamples.sort()
        val borderMean = if (borderSamples.isNotEmpty()) {
            borderSamples[(borderSamples.size * 0.45f).toInt().coerceIn(0, borderSamples.lastIndex)]
        } else {
            100f
        }

        val centerSamples = ArrayList<Float>((w * h) / 4)
        for (y in h / 4 until (h * 3) / 4 step 2) {
            val rowOff = y * w
            for (x in w / 4 until (w * 3) / 4 step 2) {
                centerSamples.add(smoothed[rowOff + x])
            }
        }
        centerSamples.sort()
        val centerMean = if (centerSamples.isNotEmpty()) {
            centerSamples[(centerSamples.size * 0.65f).toInt().coerceIn(0, centerSamples.lastIndex)]
        } else {
            128f
        }
        val centerMedian = if (centerSamples.isNotEmpty()) {
            centerSamples[(centerSamples.size * 0.50f).toInt().coerceIn(0, centerSamples.lastIndex)]
        } else {
            128f
        }

        var bestCandidate: DetectionResult? = null
        fun consider(candidate: DetectionResult?) {
            if (candidate == null || !candidate.detected) return
            if (!isValidConvexQuad(candidate.quad)) return
            if (bestCandidate == null || candidate.confidence > bestCandidate!!.confidence) {
                bestCandidate = candidate
            }
        }

        // Estimate overall frame brightness & spread for low-light enhancement
        var lumaSum = 0.0
        var lumaMin = 255f
        var lumaMax = 0f
        for (v in smoothed) {
            lumaSum += v
            if (v < lumaMin) lumaMin = v
            if (v > lumaMax) lumaMax = v
        }
        val frameMean = (lumaSum / smoothed.size.coerceAtLeast(1)).toFloat()
        val isLowLight = frameMean < 90f
        val dynamicRange = lumaMax - lumaMin

        // Strategy A1: Bright document on darker surface (multi-threshold for uneven shadows & low light)
        val brightContrast = centerMean - borderMean
        val minBrightContrast = if (isLowLight) 4.5f else 8f
        if (brightContrast > minBrightContrast) {
            val tLow = borderMean + brightContrast * 0.34f
            val tMid = borderMean + brightContrast * 0.48f
            consider(extractQuadFromLargestComponent(BooleanArray(w * h) { i -> smoothed[i] >= tLow }, w, h))
            consider(extractQuadFromLargestComponent(BooleanArray(w * h) { i -> smoothed[i] >= tMid }, w, h))
        }

        // Strategy A2: Dark or colored document on lighter surface
        val borderHigh = if (borderSamples.isNotEmpty()) {
            borderSamples[(borderSamples.size * 0.60f).toInt().coerceIn(0, borderSamples.lastIndex)]
        } else {
            borderMean
        }
        val darkContrast = borderHigh - centerMedian
        val minDarkContrast = if (isLowLight) 7f else 12f
        if (darkContrast > minDarkContrast) {
            val tDark = borderHigh - darkContrast * 0.42f
            consider(extractQuadFromLargestComponent(BooleanArray(w * h) { i -> smoothed[i] <= tDark }, w, h))
        }

        // Fast return if segmentation already found a very strong, clean silhouette
        bestCandidate?.let {
            if (it.confidence >= 0.68f) return it
        }

        // Strategy A3: Otsu global adaptive threshold (handles warm indoor desks & glossy receipts)
        val otsu = computeOtsuThreshold(smoothed)
        val otsuSpread = abs(centerMedian - borderMean)
        if (otsuSpread > (if (isLowLight) 3.5f else 6f) || bestCandidate == null) {
            consider(extractQuadFromLargestComponent(BooleanArray(w * h) { i -> smoothed[i] >= otsu }, w, h))
            consider(extractQuadFromLargestComponent(BooleanArray(w * h) { i -> smoothed[i] < otsu }, w, h))
        }

        bestCandidate?.let {
            if (it.confidence >= 0.66f) return it
        }

        // Strategy A4 (Low-Light Adaptive Stretch): Normalize compressed dim frames when signal >= 9 luma levels
        if (isLowLight && dynamicRange >= 9f && (bestCandidate?.confidence ?: 0f) < 0.52f) {
            val lowClip = lumaMin + dynamicRange * 0.04f
            val highClip = lumaMax - dynamicRange * 0.04f
            val span = (highClip - lowClip).coerceAtLeast(8f)
            val stretched = FloatArray(w * h) { i ->
                (((smoothed[i] - lowClip) / span) * 255f).coerceIn(0f, 255f)
            }
            val stretchedOtsu = computeOtsuThreshold(stretched)
            consider(extractQuadFromLargestComponent(BooleanArray(w * h) { i -> stretched[i] >= stretchedOtsu }, w, h))
            consider(extractQuadFromLargestComponent(BooleanArray(w * h) { i -> stretched[i] < stretchedOtsu }, w, h))
            val stretchedMid = 112f
            consider(extractQuadFromLargestComponent(BooleanArray(w * h) { i -> stretched[i] >= stretchedMid }, w, h))
        }

        bestCandidate?.let {
            if (it.confidence >= 0.62f) return it
        }

        // Strategy B: Sobel gradient envelope with isolated-speckle suppression (lower floor for low light)
        val grad = FloatArray(w * h)
        var gradMax = 1f
        var gradSum = 0f
        for (y in 2 until h - 2) {
            val prev = (y - 1) * w
            val row = y * w
            val next = (y + 1) * w
            for (x in 2 until w - 2) {
                val gx = -smoothed[prev + x - 1] + smoothed[prev + x + 1] -
                    2f * smoothed[row + x - 1] + 2f * smoothed[row + x + 1] -
                    smoothed[next + x - 1] + smoothed[next + x + 1]
                val gy = -smoothed[prev + x - 1] - 2f * smoothed[prev + x] - smoothed[prev + x + 1] +
                    smoothed[next + x - 1] + 2f * smoothed[next + x] + smoothed[next + x + 1]
                val mag = sqrt(gx * gx + gy * gy)
                grad[row + x] = mag
                if (mag > gradMax) gradMax = mag
                gradSum += mag
            }
        }

        val gradMean = gradSum / ((w - 4) * (h - 4)).coerceAtLeast(1)
        val minGradMean = if (isLowLight) 1.25f else 2.2f
        val minGradMax = if (isLowLight) 10f else 18f
        if (gradMean > minGradMean && gradMax > minGradMax) {
            val baseFloor = if (isLowLight) 12f else 24f
            val edgeThresh = max(baseFloor, gradMean * 1.9f).coerceAtMost(gradMax * 0.58f)
            val rawEdges = BooleanArray(w * h) { i -> grad[i] >= edgeThresh }
            val cleanEdges = suppressIsolatedEdges(rawEdges, w, h, minNeighbors = 2)
            consider(extractQuadFromEdgeBounds(cleanEdges, w, h))
        }

        return bestCandidate ?: DetectionResult(
            quad = DocumentQuad.defaultInset(0.04f),
            confidence = 0f,
            detected = false
        )
    }

    fun isValidConvexQuad(quad: DocumentQuad): Boolean {
        val pts = listOf(quad.topLeft, quad.topRight, quad.bottomRight, quad.bottomLeft)
        val area = quad.area()
        if (area < 0.08f || area > 0.99f) return false

        // Every edge must be meaningfully long so degenerate/collapsed triangles are rejected
        for (i in 0 until 4) {
            val a = pts[i]
            val b = pts[(i + 1) % 4]
            if (hypot(b.x - a.x, b.y - a.y) < 0.06f) return false
        }

        // Check consistent non-zero cross-product sign (strict convexity & non-self-intersecting)
        var sign = 0
        for (i in 0 until 4) {
            val a = pts[i]
            val b = pts[(i + 1) % 4]
            val c = pts[(i + 2) % 4]
            val cross = (b.x - a.x) * (c.y - b.y) - (b.y - a.y) * (c.x - b.x)
            if (abs(cross) < 0.002f) return false
            val s = if (cross > 0f) 1 else -1
            if (sign == 0) sign = s else if (s != sign) return false
        }
        return true
    }

    private fun boxBlur3x3(src: FloatArray, w: Int, h: Int): FloatArray {
        val dst = FloatArray(w * h)
        for (y in 0 until h) {
            val y0 = max(0, y - 1)
            val y1 = min(h - 1, y + 1)
            val rowOff = y * w
            for (x in 0 until w) {
                val x0 = max(0, x - 1)
                val x1 = min(w - 1, x + 1)
                var sum = 0f
                var cnt = 0
                for (ny in y0..y1) {
                    val nr = ny * w
                    for (nx in x0..x1) {
                        sum += src[nr + nx]
                        cnt++
                    }
                }
                dst[rowOff + x] = sum / max(1, cnt)
            }
        }
        return dst
    }

    private fun suppressIsolatedEdges(mask: BooleanArray, w: Int, h: Int, minNeighbors: Int): BooleanArray {
        val out = BooleanArray(w * h)
        for (y in 1 until h - 1) {
            val rowOff = y * w
            for (x in 1 until w - 1) {
                val idx = rowOff + x
                if (!mask[idx]) continue
                var neighbors = 0
                for (dy in -1..1) {
                    val nr = (y + dy) * w
                    for (dx in -1..1) {
                        if (dx == 0 && dy == 0) continue
                        if (mask[nr + x + dx]) neighbors++
                    }
                }
                if (neighbors >= minNeighbors) out[idx] = true
            }
        }
        return out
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

        val minComponentSize = (w * h * 0.06f).toInt()
        val maxComponentSize = (w * h * 0.96f).toInt()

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

        val rawQuad = findExtremeQuad(boundary)
        val quad = PerspectiveCorrectionEngine.refineQuadByEdgeLineFitting(boundary, rawQuad)
        val area = quad.area()
        if (area < 0.09f || area > 0.97f) return null

        val maskArea = bestCount.toFloat() / (w * h).toFloat()
        val fillRatio = (maskArea / area).coerceIn(0f, 1.2f)
        if (fillRatio < 0.58f) return null

        // If document spans nearly the entire frame, snap cleanly to full frame
        val finalQuad = if (area >= 0.89f && fillRatio >= 0.82f) {
            DocumentQuad.fullFrame()
        } else {
            quad.coerceInBounds()
        }
        if (!isValidConvexQuad(finalQuad)) return null

        val confidence = ((fillRatio - 0.45f) * 1.35f + min(area, 0.75f) * 0.35f).coerceIn(0f, 0.98f)
        return DetectionResult(
            quad = finalQuad,
            confidence = confidence,
            detected = confidence >= 0.42f
        )
    }

    private fun extractQuadFromEdgeBounds(
        edgeMask: BooleanArray,
        w: Int,
        h: Int
    ): DetectionResult? {
        val edgePoints = ArrayList<NormPoint>()
        for (y in 3 until h - 3) {
            val rowOff = y * w
            for (x in 3 until w - 3) {
                if (edgeMask[rowOff + x]) {
                    edgePoints.add(NormPoint(x.toFloat() / (w - 1), y.toFloat() / (h - 1)))
                }
            }
        }
        val minEdges = (w * h * 0.015f).toInt()
        if (edgePoints.size < minEdges) return null

        // Percentile clamping ignores stray outlier marks outside the page
        val xs = edgePoints.map { it.x }.sorted()
        val ys = edgePoints.map { it.y }.sorted()
        val pLow = 0.03f
        val pHigh = 0.97f
        val minX = xs[(xs.size * pLow).toInt().coerceIn(0, xs.lastIndex)]
        val maxX = xs[(xs.size * pHigh).toInt().coerceIn(0, xs.lastIndex)]
        val minY = ys[(ys.size * pLow).toInt().coerceIn(0, ys.lastIndex)]
        val maxY = ys[(ys.size * pHigh).toInt().coerceIn(0, ys.lastIndex)]

        val width = maxX - minX
        val height = maxY - minY
        val boxArea = width * height
        // Allow tall narrow receipts down to 20% width
        if (width < 0.20f || height < 0.20f || boxArea < 0.10f || boxArea > 0.95f) return null

        val filtered = edgePoints.filter {
            it.x in (minX - 0.03f)..(maxX + 0.03f) && it.y in (minY - 0.03f)..(maxY + 0.03f)
        }
        if (filtered.size < 20) return null

        val rawQuad = findExtremeQuad(filtered)
        val quad = PerspectiveCorrectionEngine.refineQuadByEdgeLineFitting(filtered, rawQuad)
        if (!isValidConvexQuad(quad)) return null
        val quadArea = quad.area()
        if (quadArea < 0.09f || quadArea > 0.95f) return null

        val aspectScore = min(width / height, height / width).coerceIn(0f, 1f)
        val fillDensity = (quadArea / boxArea.coerceAtLeast(0.01f)).coerceIn(0f, 1f)
        val score = (0.24f + fillDensity * 0.22f + aspectScore * 0.14f + min(quadArea, 0.7f) * 0.14f)
            .coerceIn(0f, 0.70f)
        return DetectionResult(
            quad = quad.coerceInBounds(),
            confidence = score,
            detected = score >= 0.43f
        )
    }

    /**
     * Finds the 4 outer corners of a boundary point cloud and stabilizes each corner
     * by averaging nearby extreme points to reduce jagged 1-pixel noise.
     */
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

        val refined = listOf(
            averageNearExtreme(points, tl),
            averageNearExtreme(points, tr),
            averageNearExtreme(points, br),
            averageNearExtreme(points, bl)
        )
        return DocumentQuad.orderCorners(refined)
    }

    private fun averageNearExtreme(points: List<NormPoint>, target: NormPoint, radius: Float = 0.024f): NormPoint {
        var sx = 0f
        var sy = 0f
        var cnt = 0
        for (p in points) {
            if (abs(p.x - target.x) <= radius && abs(p.y - target.y) <= radius) {
                sx += p.x
                sy += p.y
                cnt++
            }
        }
        return if (cnt > 0) NormPoint(sx / cnt, sy / cnt) else target
    }

    /**
     * Computes the optimal Otsu between-class-variance luminance threshold (0..255).
     */
    fun computeOtsuThreshold(luma: FloatArray): Float {
        if (luma.isEmpty()) return 128f
        val hist = IntArray(256)
        for (v in luma) {
            val bin = v.toInt().coerceIn(0, 255)
            hist[bin]++
        }
        val total = luma.size
        var sumAll = 0.0
        for (i in 0..255) sumAll += i * hist[i].toDouble()

        var sumB = 0.0
        var weightB = 0
        var bestVar = -1.0
        var bestThresh = 128

        for (t in 0..255) {
            weightB += hist[t]
            if (weightB == 0) continue
            val weightF = total - weightB
            if (weightF == 0) break
            sumB += t * hist[t].toDouble()
            val meanB = sumB / weightB
            val meanF = (sumAll - sumB) / weightF
            val diff = meanB - meanF
            val betweenVar = weightB.toDouble() * weightF.toDouble() * diff * diff
            if (betweenVar > bestVar) {
                bestVar = betweenVar
                bestThresh = t
            }
        }
        return bestThresh.toFloat()
    }

    /**
     * Exponentially smooths detected live camera quads to reduce viewfinder jitter.
     */
    fun smoothQuad(previous: DocumentQuad?, current: DocumentQuad, alpha: Float = 0.35f): DocumentQuad {
        if (previous == null) return current.coerceInBounds()
        val a = alpha.coerceIn(0.05f, 1f)
        val inv = 1f - a
        fun lerp(p: NormPoint, c: NormPoint) = NormPoint(p.x * inv + c.x * a, p.y * inv + c.y * a)
        return DocumentQuad(
            topLeft = lerp(previous.topLeft, current.topLeft),
            topRight = lerp(previous.topRight, current.topRight),
            bottomRight = lerp(previous.bottomRight, current.bottomRight),
            bottomLeft = lerp(previous.bottomLeft, current.bottomLeft)
        ).coerceInBounds()
    }

    /**
     * Adaptive temporal smoothing that dampens corner jitter in low light while staying
     * responsive during large framing shifts.
     */
    fun smoothQuadAdaptive(
        previous: DocumentQuad?,
        current: DocumentQuad,
        isLowLight: Boolean,
        isLevel: Boolean
    ): DocumentQuad {
        if (previous == null) return current.coerceInBounds()
        val isNearSteady = previous.isRoughlyEqual(current, threshold = 0.05f)
        val alpha = when {
            isLowLight && isNearSteady && isLevel -> 0.18f
            isLowLight && isNearSteady -> 0.24f
            isLowLight -> 0.34f
            isNearSteady -> 0.30f
            else -> 0.44f
        }
        return smoothQuad(previous, current, alpha)
    }

    /**
     * Computes a normalized perspective symmetry & edge-balance score (0f..1f) for a quad.
     * Higher scores mean opposite edges are closer in length (less trapezoid distortion).
     */
    fun evaluateQuadPerspectiveBalance(quad: DocumentQuad): Float {
        if (!isValidConvexQuad(quad)) return 0f
        val topW = hypot(quad.topRight.x - quad.topLeft.x, quad.topRight.y - quad.topLeft.y)
        val bottomW = hypot(quad.bottomRight.x - quad.bottomLeft.x, quad.bottomRight.y - quad.bottomLeft.y)
        val leftH = hypot(quad.bottomLeft.x - quad.topLeft.x, quad.bottomLeft.y - quad.topLeft.y)
        val rightH = hypot(quad.bottomRight.x - quad.topRight.x, quad.bottomRight.y - quad.topRight.y)
        val horizBalance = (min(topW, bottomW) / max(topW, bottomW).coerceAtLeast(0.001f)).coerceIn(0f, 1f)
        val vertBalance = (min(leftH, rightH) / max(leftH, rightH).coerceAtLeast(0.001f)).coerceIn(0f, 1f)
        return ((horizBalance + vertBalance) * 0.5f).coerceIn(0f, 1f)
    }

    /**
     * Returns rounded percentage (0..100) of the image area covered by [quad].
     */
    fun quadCoveragePercent(quad: DocumentQuad): Int =
        Math.round(quad.area().coerceIn(0f, 1f) * 100f)
}
