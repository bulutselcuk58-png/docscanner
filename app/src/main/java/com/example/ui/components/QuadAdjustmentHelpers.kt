package com.example.ui.components

import androidx.compose.ui.geometry.Offset
import com.example.scanner.DocumentEdgeDetector
import com.example.scanner.DocumentQuad
import com.example.scanner.NormPoint
import com.example.scanner.PendingScanPage
import java.util.Locale
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

enum class QuadCorner(
    val index: Int,
    val shortLabel: String,
    val fullLabel: String
) {
    TOP_LEFT(0, "ÜS", "Sol Üst"),
    TOP_RIGHT(1, "ÜSa", "Sağ Üst"),
    BOTTOM_RIGHT(2, "ASa", "Sağ Alt"),
    BOTTOM_LEFT(3, "AS", "Sol Alt");

    companion object {
        fun fromIndex(index: Int): QuadCorner? = entries.firstOrNull { it.index == index }
    }
}

data class QuadAspectSummary(
    val estimatedWidthPx: Int,
    val estimatedHeightPx: Int,
    val aspectRatio: Float,
    val formatLabel: String,
    val skewPercent: Int,
    val coveragePercent: Int,
    val isConvex: Boolean
)

data class QuadHistoryState(
    val past: List<DocumentQuad> = emptyList(),
    val current: DocumentQuad,
    val future: List<DocumentQuad> = emptyList(),
    val maxHistory: Int = 20
) {
    val canUndo: Boolean get() = past.isNotEmpty()
    val canRedo: Boolean get() = future.isNotEmpty()
}

fun getCornerPoint(quad: DocumentQuad, corner: QuadCorner): NormPoint = when (corner) {
    QuadCorner.TOP_LEFT -> quad.topLeft
    QuadCorner.TOP_RIGHT -> quad.topRight
    QuadCorner.BOTTOM_RIGHT -> quad.bottomRight
    QuadCorner.BOTTOM_LEFT -> quad.bottomLeft
}

fun setCornerPoint(quad: DocumentQuad, corner: QuadCorner, point: NormPoint): DocumentQuad {
    val safe = point.coerceInUnit()
    return when (corner) {
        QuadCorner.TOP_LEFT -> quad.copy(topLeft = safe)
        QuadCorner.TOP_RIGHT -> quad.copy(topRight = safe)
        QuadCorner.BOTTOM_RIGHT -> quad.copy(bottomRight = safe)
        QuadCorner.BOTTOM_LEFT -> quad.copy(bottomLeft = safe)
    }
}

/**
 * Nudges a single corner by normalized delta (dx, dy), clamped safely within [0f, 1f].
 */
fun nudgeQuadCorner(
    quad: DocumentQuad,
    corner: QuadCorner,
    dx: Float,
    dy: Float
): DocumentQuad {
    val p = getCornerPoint(quad, corner)
    return setCornerPoint(quad, corner, NormPoint(p.x + dx, p.y + dy))
}

/**
 * Translates the entire quad cleanly while keeping all 4 corners inside the normalized image bounds
 * so the shape and aspect of the selection do not collapse against an edge.
 */
fun translateQuadInBounds(
    quad: DocumentQuad,
    dx: Float,
    dy: Float
): DocumentQuad {
    val pts = listOf(quad.topLeft, quad.topRight, quad.bottomRight, quad.bottomLeft)
    val minX = pts.minOf { it.x }
    val maxX = pts.maxOf { it.x }
    val minY = pts.minOf { it.y }
    val maxY = pts.maxOf { it.y }

    val clampedDx = dx.coerceIn(-minX, 1f - maxX)
    val clampedDy = dy.coerceIn(-minY, 1f - maxY)

    return DocumentQuad(
        topLeft = NormPoint(quad.topLeft.x + clampedDx, quad.topLeft.y + clampedDy),
        topRight = NormPoint(quad.topRight.x + clampedDx, quad.topRight.y + clampedDy),
        bottomRight = NormPoint(quad.bottomRight.x + clampedDx, quad.bottomRight.y + clampedDy),
        bottomLeft = NormPoint(quad.bottomLeft.x + clampedDx, quad.bottomLeft.y + clampedDy)
    ).coerceInBounds()
}

/**
 * Gently snaps a dragged corner onto the exact photo edges when pulled close to a border.
 */
fun snapCornerToImageEdges(
    point: NormPoint,
    snapThreshold: Float = 0.016f
): NormPoint {
    val sx = when {
        point.x <= snapThreshold -> 0f
        point.x >= 1f - snapThreshold -> 1f
        else -> point.x
    }
    val sy = when {
        point.y <= snapThreshold -> 0f
        point.y >= 1f - snapThreshold -> 1f
        else -> point.y
    }
    return NormPoint(sx, sy).coerceInUnit()
}

/**
 * Snaps an arbitrary quad to its axis-aligned orthogonal bounding rectangle for straight crops.
 */
fun rectifyQuadBounds(quad: DocumentQuad): DocumentQuad {
    val pts = listOf(quad.topLeft, quad.topRight, quad.bottomRight, quad.bottomLeft)
    val minX = pts.minOf { it.x }.coerceIn(0f, 0.94f)
    val maxX = pts.maxOf { it.x }.coerceIn(minX + 0.06f, 1f)
    val minY = pts.minOf { it.y }.coerceIn(0f, 0.94f)
    val maxY = pts.maxOf { it.y }.coerceIn(minY + 0.06f, 1f)
    return DocumentQuad(
        topLeft = NormPoint(minX, minY),
        topRight = NormPoint(maxX, minY),
        bottomRight = NormPoint(maxX, maxY),
        bottomLeft = NormPoint(minX, maxY)
    )
}

/**
 * Uniformly moves all 4 corners inward (positive [delta]) or outward (negative [delta])
 * relative to the quad centroid while preventing the quad from collapsing or inverting.
 */
fun insetQuadUniform(
    quad: DocumentQuad,
    delta: Float
): DocumentQuad {
    val pts = listOf(quad.topLeft, quad.topRight, quad.bottomRight, quad.bottomLeft)
    val cx = pts.map { it.x }.average().toFloat()
    val cy = pts.map { it.y }.average().toFloat()

    fun moveCorner(p: NormPoint): NormPoint {
        val vx = cx - p.x
        val vy = cy - p.y
        val len = hypot(vx, vy)
        if (len < 0.001f) return p
        val step = if (delta >= 0f) {
            delta.coerceAtMost((len - 0.08f).coerceAtLeast(0f))
        } else {
            delta
        }
        val nx = p.x + (vx / len) * step
        val ny = p.y + (vy / len) * step
        return NormPoint(nx, ny).coerceInUnit()
    }

    val candidate = DocumentQuad(
        topLeft = moveCorner(quad.topLeft),
        topRight = moveCorner(quad.topRight),
        bottomRight = moveCorner(quad.bottomRight),
        bottomLeft = moveCorner(quad.bottomLeft)
    )
    return if (DocumentEdgeDetector.isValidConvexQuad(candidate) || !DocumentEdgeDetector.isValidConvexQuad(quad)) {
        candidate
    } else {
        quad
    }
}

/**
 * Fixes twisted/self-intersecting corners by reordering them clockwise around the centroid.
 */
fun autoOrderQuadCorners(quad: DocumentQuad): DocumentQuad {
    return DocumentQuad.orderCorners(
        listOf(quad.topLeft, quad.topRight, quad.bottomRight, quad.bottomLeft)
    )
}

/**
 * Checks whether a normalized point lies strictly inside the selected quad using ray casting.
 */
fun isPointInsideQuad(point: Offset, p1: Offset, p2: Offset, p3: Offset, p4: Offset): Boolean {
    val poly = arrayOf(p1, p2, p3, p4)
    var inside = false
    var j = poly.lastIndex
    for (i in poly.indices) {
        val xi = poly[i].x
        val yi = poly[i].y
        val xj = poly[j].x
        val yj = poly[j].y
        val intersects = ((yi > point.y) != (yj > point.y)) &&
            (point.x < (xj - xi) * (point.y - yi) / ((yj - yi).takeIf { abs(it) > 1e-6f } ?: 1e-6f) + xi)
        if (intersects) inside = !inside
        j = i
    }
    return inside
}

/**
 * Bilinear interpolation inside a quad [p1=TL, p2=TR, p3=BR, p4=BL] for drawing perspective grids.
 */
fun bilinearInterpolateQuad(
    p1: Offset,
    p2: Offset,
    p3: Offset,
    p4: Offset,
    u: Float,
    v: Float
): Offset {
    val cu = u.coerceIn(0f, 1f)
    val cv = v.coerceIn(0f, 1f)
    val topX = p1.x + (p2.x - p1.x) * cu
    val topY = p1.y + (p2.y - p1.y) * cu
    val botX = p4.x + (p3.x - p4.x) * cu
    val botY = p4.y + (p3.y - p4.y) * cu
    return Offset(
        x = topX + (botX - topX) * cv,
        y = topY + (botY - topY) * cv
    )
}

/**
 * Computes live output pixel dimensions, matched paper/card format, and perspective skew %.
 */
fun computeQuadAspectSummary(
    quad: DocumentQuad,
    imageWidth: Int,
    imageHeight: Int
): QuadAspectSummary {
    val w = imageWidth.coerceAtLeast(1).toFloat()
    val h = imageHeight.coerceAtLeast(1).toFloat()
    val q = quad.coerceInBounds()

    val tlx = q.topLeft.x * w; val tly = q.topLeft.y * h
    val trx = q.topRight.x * w; val tryY = q.topRight.y * h
    val brx = q.bottomRight.x * w; val bry = q.bottomRight.y * h
    val blx = q.bottomLeft.x * w; val bly = q.bottomLeft.y * h

    val topW = hypot(trx - tlx, tryY - tly)
    val botW = hypot(brx - blx, bry - bly)
    val leftH = hypot(blx - tlx, bly - tly)
    val rightH = hypot(brx - trx, bry - tryY)

    val outW = max(topW, botW).roundToInt().coerceAtLeast(1)
    val outH = max(leftH, rightH).roundToInt().coerceAtLeast(1)
    val ratio = outW.toFloat() / outH.toFloat().coerceAtLeast(1f)

    val widthSkew = if (max(topW, botW) > 1f) abs(topW - botW) / max(topW, botW) else 0f
    val heightSkew = if (max(leftH, rightH) > 1f) abs(leftH - rightH) / max(leftH, rightH) else 0f
    val skewPct = (max(widthSkew, heightSkew) * 100f).roundToInt().coerceIn(0, 100)

    val formatLabel = when {
        ratio in 0.67f..0.75f -> "A4 Dikey"
        ratio in 1.35f..1.48f -> "A4 Yatay"
        ratio in 1.50f..1.66f -> "Kimlik / Kart"
        ratio in 0.92f..1.08f -> "Kare"
        ratio < 0.62f -> "Fiş / Uzun"
        else -> "Serbest"
    }

    return QuadAspectSummary(
        estimatedWidthPx = outW,
        estimatedHeightPx = outH,
        aspectRatio = ratio,
        formatLabel = formatLabel,
        skewPercent = skewPct,
        coveragePercent = DocumentEdgeDetector.quadCoveragePercent(q),
        isConvex = DocumentEdgeDetector.isValidConvexQuad(q)
    )
}

fun formatQuadCoordinateLabel(point: NormPoint): String {
    val xp = (point.x.coerceIn(0f, 1f) * 100f)
    val yp = (point.y.coerceIn(0f, 1f) * 100f)
    return String.format(Locale.US, "X %.1f%% • Y %.1f%%", xp, yp)
}

fun pushQuadHistory(
    state: QuadHistoryState,
    next: DocumentQuad
): QuadHistoryState {
    val safeNext = next.coerceInBounds()
    if (safeNext.isRoughlyEqual(state.current, threshold = 0.0008f)) {
        return state
    }
    val updatedPast = (state.past + state.current).takeLast(state.maxHistory.coerceAtLeast(1))
    return state.copy(
        past = updatedPast,
        current = safeNext,
        future = emptyList()
    )
}

fun undoQuadHistory(state: QuadHistoryState): QuadHistoryState {
    if (state.past.isEmpty()) return state
    val previous = state.past.last()
    return state.copy(
        past = state.past.dropLast(1),
        current = previous,
        future = (listOf(state.current) + state.future).take(state.maxHistory.coerceAtLeast(1))
    )
}

fun redoQuadHistory(state: QuadHistoryState): QuadHistoryState {
    if (state.future.isEmpty()) return state
    val next = state.future.first()
    return state.copy(
        past = (state.past + state.current).takeLast(state.maxHistory.coerceAtLeast(1)),
        current = next,
        future = state.future.drop(1)
    )
}

/**
 * Normalizes a min/max ratio into a concise display label for the crop status bar.
 */
fun formatQuadStatusPillText(summary: QuadAspectSummary): String {
    if (!summary.isConvex) return "Köşeler kesişiyor — düzeltmek için dokunun"
    val skewPart = if (summary.skewPercent >= 4) " • Eğim %${summary.skewPercent}" else ""
    return "${summary.formatLabel} • %${summary.coveragePercent}$skewPart • ${summary.estimatedWidthPx}×${summary.estimatedHeightPx}"
}

/**
 * Computes edge-midpoint handle positions from the 4 quad corners.
 */
fun computeQuadEdgeMidpoints(quad: DocumentQuad): List<NormPoint> {
    fun mid(a: NormPoint, b: NormPoint) = NormPoint((a.x + b.x) * 0.5f, (a.y + b.y) * 0.5f)
    return listOf(
        mid(quad.topLeft, quad.topRight),
        mid(quad.topRight, quad.bottomRight),
        mid(quad.bottomRight, quad.bottomLeft),
        mid(quad.bottomLeft, quad.topLeft)
    )
}

data class CropSkewWarning(
    val message: String,
    val balancePercent: Int,
    val isSevere: Boolean
)

/**
 * Evaluates whether a crop quad has noticeable perspective skew or trapezoid distortion and
 * returns a concise Turkish warning with severity for a 1-tap straighten prompt.
 */
fun evaluateCropSkewWarning(
    summary: QuadAspectSummary,
    perspectiveBalance: Float
): CropSkewWarning? {
    if (!summary.isConvex) return null
    val safeBalance = if (perspectiveBalance.isFinite()) perspectiveBalance.coerceIn(0f, 1f) else 1f
    val balancePct = (safeBalance * 100f).roundToInt()
    return when {
        safeBalance < 0.68f || summary.skewPercent >= 26 -> CropSkewWarning(
            message = "Belirgin perspektif eğimi (%${summary.skewPercent}) • Düzleştirmeyi deneyin",
            balancePercent = balancePct,
            isSevere = true
        )
        safeBalance < 0.80f || summary.skewPercent >= 16 -> CropSkewWarning(
            message = "Hafif perspektif eğimi (%${summary.skewPercent}) • Düzleştirilebilir",
            balancePercent = balancePct,
            isSevere = false
        )
        else -> null
    }
}

data class BatchCropSummary(
    val totalPages: Int,
    val croppedOrAdjustedCount: Int,
    val aiDetectedCount: Int,
    val fullFrameCount: Int
)

/**
 * Summarizes crop readiness across multi-page scans so users can spot uncropped pages quickly.
 */
fun computeBatchCropSummary(pages: List<PendingScanPage>): BatchCropSummary {
    val fullFrame = DocumentQuad.fullFrame()
    val defaultInset = DocumentQuad.defaultInset()
    var adjusted = 0
    var aiCount = 0
    var fullCount = 0
    pages.forEach { page ->
        if (page.aiDetected) aiCount++
        val isFull = page.quad.isRoughlyEqual(fullFrame, threshold = 0.025f)
        val isUntouchedDefault = page.quad.isRoughlyEqual(defaultInset, threshold = 0.01f) && !page.aiDetected && page.croppedPath == null
        when {
            isFull -> fullCount++
            !isUntouchedDefault -> adjusted++
        }
    }
    return BatchCropSummary(
        totalPages = pages.size,
        croppedOrAdjustedCount = adjusted,
        aiDetectedCount = aiCount,
        fullFrameCount = fullCount
    )
}

/**
 * Computes the dominant tilt angle (degrees) of a crop quadrilateral's top and bottom edges.
 * Returns 0f for empty/invalid quads.
 */
fun computeQuadEdgeTiltDegrees(quad: DocumentQuad): Float {
    val q = quad.coerceInBounds()
    val topDx = (q.topRight.x - q.topLeft.x).toDouble()
    val topDy = (q.topRight.y - q.topLeft.y).toDouble()
    val botDx = (q.bottomRight.x - q.bottomLeft.x).toDouble()
    val botDy = (q.bottomRight.y - q.bottomLeft.y).toDouble()
    val topAngle = Math.toDegrees(kotlin.math.atan2(topDy, topDx))
    val botAngle = Math.toDegrees(kotlin.math.atan2(botDy, botDx))
    if (!topAngle.isFinite() || !botAngle.isFinite()) return 0f
    return maxOf(kotlin.math.abs(topAngle), kotlin.math.abs(botAngle)).toFloat().coerceIn(0f, 45f)
}

fun formatQuadTiltBadgeLabel(tiltDegrees: Float): String {
    val safe = if (tiltDegrees.isFinite()) kotlin.math.abs(tiltDegrees).coerceIn(0f, 45f) else 0f
    return if (safe < 1.0f) {
        "Düz"
    } else {
        String.format(java.util.Locale.US, "Eğim: %.1f°", safe)
    }
}


fun formatBatchCropSummaryLabel(summary: BatchCropSummary): String {
    if (summary.totalPages <= 1) return ""
    val parts = buildList {
        add("${summary.croppedOrAdjustedCount}/${summary.totalPages} kırpıldı")
        if (summary.aiDetectedCount > 0) add("${summary.aiDetectedCount} YZ")
        if (summary.fullFrameCount > 0) add("${summary.fullFrameCount} tam kare")
    }
    return parts.joinToString(" • ")
}
