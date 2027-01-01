package com.example.scanner

import android.graphics.Bitmap
import android.graphics.Color
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.TextRecognizer
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import java.nio.ByteBuffer
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Upright normalized (0..1) bounding box of a text region detected on-device by ML Kit.
 */
data class LiveTextBoundingBox(
    val left: Float,
    val top: Float,
    val right: Float,
    val bottom: Float,
    val isClippedRisk: Boolean = false
) {
    val width: Float get() = (right - left).coerceAtLeast(0f)
    val height: Float get() = (bottom - top).coerceAtLeast(0f)
    val isValid: Boolean get() = width > 0.005f && height > 0.005f
}

/**
 * Real-time summary describing how perspective correction will crop the detected page,
 * enriched with ML Kit text bounding boxes to warn when text sits near or outside the crop edge.
 */
data class LivePerspectiveCropFeedback(
    val quad: DocumentQuad,
    val coveragePercent: Int,
    val perspectiveBalance: Float,
    val estimatedOutputAspectHeightOverWidth: Float,
    val paperFormatLabel: String,
    val skewDegrees: Float,
    val textBlockBoxes: List<LiveTextBoundingBox> = emptyList(),
    val textEnvelopeBox: LiveTextBoundingBox? = null,
    val hasClippedTextRisk: Boolean = false,
    val isReadyToCropCleanly: Boolean = false
)

/**
 * Maps an ML Kit bounding rectangle from an upright image of size ([imageWidth], [imageHeight])
 * into clamped normalized 0..1 coordinates.
 */
fun mapMlKitRectToNormalized(
    left: Int,
    top: Int,
    right: Int,
    bottom: Int,
    imageWidth: Int,
    imageHeight: Int
): LiveTextBoundingBox? {
    if (imageWidth <= 0 || imageHeight <= 0) return null
    val w = imageWidth.toFloat()
    val h = imageHeight.toFloat()
    val nLeft = (min(left, right) / w).coerceIn(0f, 1f)
    val nRight = (max(left, right) / w).coerceIn(0f, 1f)
    val nTop = (min(top, bottom) / h).coerceIn(0f, 1f)
    val nBottom = (max(top, bottom) / h).coerceIn(0f, 1f)
    val box = LiveTextBoundingBox(left = nLeft, top = nTop, right = nRight, bottom = nBottom)
    return if (box.isValid) box else null
}

/**
 * Tests whether [point] lies inside the convex quadrilateral [quad] (with optional [edgeMarginFraction]
 * safety padding inward from each edge).
 */
fun isPointInsideConvexQuad(
    point: NormPoint,
    quad: DocumentQuad,
    edgeMarginFraction: Float = 0f
): Boolean {
    val verts = listOf(quad.topLeft, quad.topRight, quad.bottomRight, quad.bottomLeft)
    var expectedSign = 0
    for (i in 0 until 4) {
        val a = verts[i]
        val b = verts[(i + 1) % 4]
        val ex = b.x - a.x
        val ey = b.y - a.y
        val edgeLen = hypot(ex, ey)
        if (edgeLen < 1e-5f) return false
        val cross = ex * (point.y - a.y) - ey * (point.x - a.x)
        // Signed perpendicular distance from point to edge line
        val signedDist = cross / edgeLen
        if (expectedSign == 0) {
            expectedSign = if (cross >= 0f) 1 else -1
        }
        val directedDist = signedDist * expectedSign
        if (directedDist < edgeMarginFraction) return false
    }
    return true
}

/**
 * Computes the maximum interior corner deviation from 90 degrees in true aspect-corrected space
 * (so a flat rectangle in a 3:4 frame accurately reports ~0° skew).
 */
fun computeQuadCornerSkewDegrees(quad: DocumentQuad, frameAspectWidthOverHeight: Float): Float {
    val safeAspect = if (frameAspectWidthOverHeight.isFinite() && frameAspectWidthOverHeight in 0.3f..3.5f) {
        frameAspectWidthOverHeight
    } else {
        0.75f
    }
    val pts = listOf(
        quad.topLeft.x * safeAspect to quad.topLeft.y,
        quad.topRight.x * safeAspect to quad.topRight.y,
        quad.bottomRight.x * safeAspect to quad.bottomRight.y,
        quad.bottomLeft.x * safeAspect to quad.bottomLeft.y
    )
    var maxDeviation = 0f
    for (i in 0 until 4) {
        val prev = pts[(i + 3) % 4]
        val curr = pts[i]
        val next = pts[(i + 1) % 4]
        val v1x = prev.first - curr.first
        val v1y = prev.second - curr.second
        val v2x = next.first - curr.first
        val v2y = next.second - curr.second
        val len1 = hypot(v1x, v1y)
        val len2 = hypot(v2x, v2y)
        if (len1 < 1e-4f || len2 < 1e-4f) continue
        val cosAngle = ((v1x * v2x + v1y * v2y) / (len1 * len2)).coerceIn(-1f, 1f)
        val deg = Math.toDegrees(acos(cosAngle.toDouble())).toFloat()
        val dev = abs(deg - 90f)
        if (dev > maxDeviation) maxDeviation = dev
    }
    return maxDeviation
}

/**
 * Pure-Kotlin evaluator combining the live 4-corner document quad with ML Kit text block
 * bounding boxes to produce accurate perspective-crop preview metrics and clipping warnings.
 */
fun evaluateLivePerspectiveCropFeedback(
    quad: DocumentQuad,
    frameAspectWidthOverHeight: Float,
    textBoxes: List<LiveTextBoundingBox> = emptyList(),
    safetyMarginFraction: Float = 0.008f
): LivePerspectiveCropFeedback {
    val safeAspect = if (frameAspectWidthOverHeight.isFinite() && frameAspectWidthOverHeight in 0.3f..3.5f) {
        frameAspectWidthOverHeight
    } else {
        0.75f
    }
    val topW = hypot((quad.topRight.x - quad.topLeft.x) * safeAspect, quad.topRight.y - quad.topLeft.y)
    val botW = hypot((quad.bottomRight.x - quad.bottomLeft.x) * safeAspect, quad.bottomRight.y - quad.bottomLeft.y)
    val leftH = hypot((quad.bottomLeft.x - quad.topLeft.x) * safeAspect, quad.bottomLeft.y - quad.topLeft.y)
    val rightH = hypot((quad.bottomRight.x - quad.topRight.x) * safeAspect, quad.bottomRight.y - quad.topRight.y)
    val avgW = ((topW + botW) * 0.5f).coerceAtLeast(0.01f)
    val avgH = ((leftH + rightH) * 0.5f).coerceAtLeast(0.01f)
    val outputAspectHOverW = (avgH / avgW).coerceIn(0.45f, 2.2f)

    val formatLabel = when {
        outputAspectHOverW in 1.28f..1.58f -> "A4 Dikey"
        outputAspectHOverW in 0.62f..0.78f -> "A4 Yatay"
        outputAspectHOverW in 0.88f..1.14f -> "Kare"
        outputAspectHOverW < 0.62f -> "Kart/Geniş"
        outputAspectHOverW > 1.58f -> "Fiş/Uzun"
        outputAspectHOverW > 1.0f -> "Dikey"
        else -> "Yatay"
    }

    val coverage = DocumentEdgeDetector.quadCoveragePercent(quad)
    val balance = DocumentEdgeDetector.evaluateQuadPerspectiveBalance(quad)
    val skewDeg = computeQuadCornerSkewDegrees(quad, safeAspect)

    // Flag any ML Kit text block whose corners fall outside or too close to the perspective crop edge
    val evaluatedBoxes = textBoxes.filter { it.isValid }.map { box ->
        val corners = listOf(
            NormPoint(box.left, box.top),
            NormPoint(box.right, box.top),
            NormPoint(box.right, box.bottom),
            NormPoint(box.left, box.bottom)
        )
        val clipped = corners.any { !isPointInsideConvexQuad(it, quad, safetyMarginFraction) }
        box.copy(isClippedRisk = clipped)
    }

    val envelope = if (evaluatedBoxes.isNotEmpty()) {
        LiveTextBoundingBox(
            left = evaluatedBoxes.minOf { it.left },
            top = evaluatedBoxes.minOf { it.top },
            right = evaluatedBoxes.maxOf { it.right },
            bottom = evaluatedBoxes.maxOf { it.bottom },
            isClippedRisk = evaluatedBoxes.any { it.isClippedRisk }
        )
    } else {
        null
    }

    val clippedRisk = evaluatedBoxes.any { it.isClippedRisk }
    val ready = balance >= 0.78f && skewDeg <= 14f && coverage >= 22 && !clippedRisk

    return LivePerspectiveCropFeedback(
        quad = quad,
        coveragePercent = coverage,
        perspectiveBalance = balance,
        estimatedOutputAspectHeightOverWidth = outputAspectHOverW,
        paperFormatLabel = formatLabel,
        skewDegrees = skewDeg,
        textBlockBoxes = evaluatedBoxes,
        textEnvelopeBox = envelope,
        hasClippedTextRisk = clippedRisk,
        isReadyToCropCleanly = ready
    )
}

/**
 * Lightweight, throttled wrapper around the bundled on-device ML Kit [TextRecognizer].
 * Analyzes an upright sampled luminance [Bitmap] copy so CameraX `ImageProxy` frames can
 * always close immediately without blocking the camera pipeline.
 */
class MlKitLiveTextCornerHelper(
    private val minIntervalMs: Long = 600L
) {
    private val recognizer: TextRecognizer by lazy {
        TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
    }
    private val busy = AtomicBoolean(false)
    @Volatile
    private var lastAttemptMs: Long = 0L
    @Volatile
    private var isClosed: Boolean = false

    fun shouldAnalyzeNow(nowMs: Long = System.currentTimeMillis()): Boolean {
        if (isClosed || busy.get()) return false
        return (nowMs - lastAttemptMs) >= minIntervalMs
    }

    fun analyzeUprightBitmap(
        bitmap: Bitmap,
        onResult: (List<LiveTextBoundingBox>) -> Unit
    ) {
        val now = System.currentTimeMillis()
        if (isClosed || bitmap.isRecycled || !shouldAnalyzeNow(now)) {
            if (!bitmap.isRecycled) bitmap.recycle()
            return
        }
        if (!busy.compareAndSet(false, true)) {
            if (!bitmap.isRecycled) bitmap.recycle()
            return
        }
        lastAttemptMs = now
        val bmpW = bitmap.width
        val bmpH = bitmap.height
        try {
            val image = InputImage.fromBitmap(bitmap, 0)
            recognizer.process(image)
                .addOnSuccessListener { visionText ->
                    val boxes = visionText.textBlocks.mapNotNull { block ->
                        val rect = block.boundingBox ?: return@mapNotNull null
                        mapMlKitRectToNormalized(rect.left, rect.top, rect.right, rect.bottom, bmpW, bmpH)
                    }
                    if (!isClosed) onResult(boxes)
                }
                .addOnFailureListener {
                    if (!isClosed) onResult(emptyList())
                }
                .addOnCompleteListener {
                    busy.set(false)
                    if (!bitmap.isRecycled) bitmap.recycle()
                }
        } catch (_: Throwable) {
            busy.set(false)
            if (!bitmap.isRecycled) bitmap.recycle()
        }
    }

    fun close() {
        isClosed = true
        runCatching { recognizer.close() }
    }
}

/**
 * Samples an upright grayscale [Bitmap] directly from a CameraX Y-plane buffer so ML Kit text
 * detection can run asynchronously after the `ImageProxy` has already been released.
 */
fun sampleUprightLumaBitmapFromYPlane(
    yBuffer: ByteBuffer,
    width: Int,
    height: Int,
    rowStride: Int,
    pixelStride: Int,
    rotationDegrees: Int,
    targetWidth: Int = 320
): Bitmap? {
    if (width <= 0 || height <= 0 || rowStride <= 0 || pixelStride <= 0) return null
    return try {
        val rotated = rotationDegrees == 90 || rotationDegrees == 270
        val outW = targetWidth.coerceIn(160, 480)
        val outH = if (rotated) {
            (outW * (width.toFloat() / height.toFloat().coerceAtLeast(1f))).roundToInt().coerceIn(120, 640)
        } else {
            (outW * (height.toFloat() / width.toFloat().coerceAtLeast(1f))).roundToInt().coerceIn(120, 640)
        }
        val pixels = IntArray(outW * outH)
        val capacity = yBuffer.capacity()
        for (ty in 0 until outH) {
            val ny = ty.toFloat() / (outH - 1).coerceAtLeast(1)
            for (tx in 0 until outW) {
                val nx = tx.toFloat() / (outW - 1).coerceAtLeast(1)
                val (sxNorm, syNorm) = when (rotationDegrees) {
                    90 -> ny to (1f - nx)
                    180 -> (1f - nx) to (1f - ny)
                    270 -> (1f - ny) to nx
                    else -> nx to ny
                }
                val sx = (sxNorm * (width - 1)).toInt().coerceIn(0, width - 1)
                val sy = (syNorm * (height - 1)).toInt().coerceIn(0, height - 1)
                val idx = sy * rowStride + sx * pixelStride
                val yVal = if (idx in 0 until capacity) (yBuffer.get(idx).toInt() and 0xFF) else 0
                pixels[ty * outW + tx] = Color.rgb(yVal, yVal, yVal)
            }
        }
        Bitmap.createBitmap(pixels, outW, outH, Bitmap.Config.ARGB_8888)
    } catch (_: Throwable) {
        null
    }
}
