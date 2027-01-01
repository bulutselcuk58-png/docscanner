package com.example.ui.components

import com.example.scanner.NormPoint
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Clamps the annotation canvas zoom factor to a safe interactive range.
 */
internal fun clampAnnotationZoom(
    scale: Float,
    minScale: Float = 1f,
    maxScale: Float = 5f
): Float {
    if (scale.isNaN() || scale.isInfinite()) return minScale
    return scale.coerceIn(minScale, maxScale)
}

/**
 * Clamps pan offset in viewport pixels so the zoomed page never drifts fully off-screen.
 */
internal fun clampAnnotationPanOffset(
    offsetX: Float,
    offsetY: Float,
    viewportWidth: Float,
    viewportHeight: Float,
    contentWidth: Float,
    contentHeight: Float,
    scale: Float
): Pair<Float, Float> {
    val safeScale = clampAnnotationZoom(scale)
    if (safeScale <= 1.01f) return 0f to 0f
    val maxPanX = ((contentWidth * safeScale - viewportWidth) * 0.5f).coerceAtLeast(0f) + viewportWidth * 0.08f
    val maxPanY = ((contentHeight * safeScale - viewportHeight) * 0.5f).coerceAtLeast(0f) + viewportHeight * 0.08f
    return offsetX.coerceIn(-maxPanX, maxPanX) to offsetY.coerceIn(-maxPanY, maxPanY)
}

/**
 * Snaps a straight line endpoint to the nearest angle increment (default 45°: horizontal,
 * vertical, or diagonal) while clamping the result inside normalized page coordinates [0f..1f].
 */
internal fun snapLineEndPoint(
    start: NormPoint,
    end: NormPoint,
    snapEnabled: Boolean,
    stepDegrees: Float = 45f,
    aspectRatioWidthOverHeight: Float = 1f
): NormPoint {
    val clampedEnd = NormPoint(end.x.coerceIn(0f, 1f), end.y.coerceIn(0f, 1f))
    if (!snapEnabled || stepDegrees <= 0f) return clampedEnd

    val safeAspect = if (aspectRatioWidthOverHeight.isNaN() || aspectRatioWidthOverHeight <= 0.01f) {
        1f
    } else {
        aspectRatioWidthOverHeight
    }

    // Work in visual (aspect-corrected) space so 45° looks truly 45° on rectangular pages.
    val dx = (clampedEnd.x - start.x) * safeAspect
    val dy = clampedEnd.y - start.y
    val len = hypot(dx, dy)
    if (len < 0.0001f) return clampedEnd

    val stepRad = stepDegrees * (PI.toFloat() / 180f)
    val rawAngle = atan2(dy, dx)
    val snappedAngle = (rawAngle / stepRad).roundToInt() * stepRad

    val sx = start.x + (cos(snappedAngle) * len) / safeAspect
    val sy = start.y + sin(snappedAngle) * len
    return NormPoint(sx.coerceIn(0f, 1f), sy.coerceIn(0f, 1f))
}

/**
 * Computes normalized Euclidean length between two line endpoints.
 */
internal fun computeStraightLineLengthFraction(start: NormPoint, end: NormPoint): Float =
    hypot(end.x - start.x, end.y - start.y)
