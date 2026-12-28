package com.example.scanner

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.Paint
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sqrt

/**
 * Pure-Kotlin 3x3 projective homography matrix stored in row-major order:
 *   [ h0  h1  h2 ]
 *   [ h3  h4  h5 ]
 *   [ h6  h7  h8 ]
 */
data class HomographyMatrix(val values: DoubleArray) {
    init {
        require(values.size == 9) { "HomographyMatrix must have exactly 9 elements" }
    }

    /** Projects (x, y) through this 3x3 homography, returning null if degenerate (w ≈ 0). */
    fun project(x: Double, y: Double): Pair<Double, Double>? {
        val h = values
        val w = h[6] * x + h[7] * y + h[8]
        if (!w.isFinite() || abs(w) < 1e-10) return null
        val px = (h[0] * x + h[1] * y + h[2]) / w
        val py = (h[3] * x + h[4] * y + h[5]) / w
        if (!px.isFinite() || !py.isFinite()) return null
        return px to py
    }

    /** Converts this row-major 3x3 matrix into an Android graphics [Matrix]. */
    fun toAndroidMatrix(): Matrix {
        val out = Matrix()
        val f = FloatArray(9) { idx -> values[idx].toFloat() }
        out.setValues(f)
        return out
    }

    /** Computes the inverse 3x3 homography via adjugate / determinant, or null if singular. */
    fun inverse(): HomographyMatrix? {
        val m = values
        val c00 = m[4] * m[8] - m[5] * m[7]
        val c01 = -(m[3] * m[8] - m[5] * m[6])
        val c02 = m[3] * m[7] - m[4] * m[6]
        val c10 = -(m[1] * m[8] - m[2] * m[7])
        val c11 = m[0] * m[8] - m[2] * m[6]
        val c12 = -(m[0] * m[7] - m[1] * m[6])
        val c20 = m[1] * m[5] - m[2] * m[4]
        val c21 = -(m[0] * m[5] - m[2] * m[3])
        val c22 = m[0] * m[4] - m[1] * m[3]

        val det = m[0] * c00 + m[1] * c01 + m[2] * c02
        if (!det.isFinite() || abs(det) < 1e-12) return null
        val invDet = 1.0 / det
        val inv = doubleArrayOf(
            c00 * invDet, c10 * invDet, c20 * invDet,
            c01 * invDet, c11 * invDet, c21 * invDet,
            c02 * invDet, c12 * invDet, c22 * invDet
        )
        if (inv.any { !it.isFinite() }) return null
        return HomographyMatrix(inv)
    }

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is HomographyMatrix) return false
        return values.contentEquals(other.values)
    }

    override fun hashCode(): Int = values.contentHashCode()
}

/** Implicit 2D line in normal form: a*x + b*y + c = 0 with sqrt(a^2 + b^2) = 1. */
internal data class Line2D(val a: Double, val b: Double, val c: Double) {
    fun distanceTo(x: Double, y: Double): Double = abs(a * x + b * y + c)

    fun intersect(other: Line2D): NormPoint? {
        val det = a * other.b - other.a * b
        if (!det.isFinite() || abs(det) < 1e-6) return null
        val ix = (b * other.c - other.b * c) / det
        val iy = (c * other.a - other.c * a) / det
        if (!ix.isFinite() || !iy.isFinite()) return null
        return NormPoint(ix.toFloat(), iy.toFloat())
    }
}

/**
 * Result of flattening and cropping a detected document via perspective homography.
 */
data class FlattenedDocumentResult(
    val bitmap: Bitmap,
    val sourceQuad: DocumentQuad,
    val refinedByEdges: Boolean,
    val outputWidth: Int,
    val outputHeight: Int
)

/**
 * Pure-Kotlin perspective correction engine implementing:
 * 1. Direct Linear Transform (DLT) 3x3 homography solver using 8x8 Gaussian elimination with partial pivoting.
 * 2. Robust edge-line fitting (Iteratively Reweighted Least Squares with Huber weights) & adjacent-line
 *    intersection to recover crisp sub-pixel corners even when document edges are noisy or partially occluded.
 * 3. Vanishing-point aspect-ratio recovery (principal-point model) so tilted A4 sheets, receipts, and
 *    graphics preserve true physical proportions when flattened.
 * 4. Inverse-mapped bilinear pixel resampling for pure-Kotlin flattening and Android fallback paths.
 */
object PerspectiveCorrectionEngine {

    /**
     * Solves for the 3x3 projective homography mapping 4 source points -> 4 destination points
     * via Direct Linear Transform (8x8 linear system with h8 = 1.0) and Gaussian elimination
     * with partial pivoting. Returns null if the correspondence is degenerate/collinear.
     */
    fun solveHomography3x3(
        src: List<Pair<Double, Double>>,
        dst: List<Pair<Double, Double>>
    ): HomographyMatrix? {
        if (src.size != 4 || dst.size != 4) return null
        val a = Array(8) { DoubleArray(9) } // augmented 8x9 matrix [A | b]

        for (i in 0 until 4) {
            val (sx, sy) = src[i]
            val (dx, dy) = dst[i]
            if (!sx.isFinite() || !sy.isFinite() || !dx.isFinite() || !dy.isFinite()) return null

            val r1 = i * 2
            a[r1][0] = sx
            a[r1][1] = sy
            a[r1][2] = 1.0
            a[r1][3] = 0.0
            a[r1][4] = 0.0
            a[r1][5] = 0.0
            a[r1][6] = -dx * sx
            a[r1][7] = -dx * sy
            a[r1][8] = dx

            val r2 = r1 + 1
            a[r2][0] = 0.0
            a[r2][1] = 0.0
            a[r2][2] = 0.0
            a[r2][3] = sx
            a[r2][4] = sy
            a[r2][5] = 1.0
            a[r2][6] = -dy * sx
            a[r2][7] = -dy * sy
            a[r2][8] = dy
        }

        val h8 = solveLinearSystem8x8(a) ?: return null
        val matrix = doubleArrayOf(
            h8[0], h8[1], h8[2],
            h8[3], h8[4], h8[5],
            h8[6], h8[7], 1.0
        )
        if (matrix.any { !it.isFinite() }) return null
        return HomographyMatrix(matrix)
    }

    /**
     * Gaussian elimination with partial pivoting for an 8x8 system in augmented form (8x9).
     */
    private fun solveLinearSystem8x8(aug: Array<DoubleArray>): DoubleArray? {
        val n = 8
        for (col in 0 until n) {
            var pivotRow = col
            var maxAbs = abs(aug[col][col])
            for (row in col + 1 until n) {
                val candidate = abs(aug[row][col])
                if (candidate > maxAbs) {
                    maxAbs = candidate
                    pivotRow = row
                }
            }
            if (maxAbs < 1e-12 || !maxAbs.isFinite()) return null
            if (pivotRow != col) {
                val tmp = aug[col]
                aug[col] = aug[pivotRow]
                aug[pivotRow] = tmp
            }

            val pivot = aug[col][col]
            for (row in col + 1 until n) {
                val factor = aug[row][col] / pivot
                if (factor == 0.0) continue
                aug[row][col] = 0.0
                for (k in col + 1..n) {
                    aug[row][k] -= factor * aug[col][k]
                }
            }
        }

        val x = DoubleArray(n)
        for (row in n - 1 downTo 0) {
            var sum = aug[row][n]
            for (k in row + 1 until n) {
                sum -= aug[row][k] * x[k]
            }
            val diag = aug[row][row]
            if (abs(diag) < 1e-12) return null
            x[row] = sum / diag
            if (!x[row].isFinite()) return null
        }
        return x
    }

    /**
     * Estimates the un-foreshortened physical output size (width x height) for a perspective
     * quadrilateral on an image of size ([srcWidth] x [srcHeight]).
     *
     * Uses vanishing-point / principal-point aspect-ratio recovery (Zhang's planar rectangle
     * formulation) when two finite vanishing points are well-conditioned, and blends safely
     * with the foreshortening-aware edge-length fallback otherwise.
     */
    fun estimateRectifiedSize(
        quad: DocumentQuad,
        srcWidth: Float,
        srcHeight: Float,
        maxOutputDimPx: Int = 3000
    ): Pair<Int, Int> {
        val safeW = if (srcWidth.isFinite() && srcWidth > 1f) srcWidth else 1000f
        val safeH = if (srcHeight.isFinite() && srcHeight > 1f) srcHeight else 1400f
        val q = quad.coerceInBounds()

        val tlx = q.topLeft.x * safeW; val tly = q.topLeft.y * safeH
        val trx = q.topRight.x * safeW; val tryY = q.topRight.y * safeH
        val brx = q.bottomRight.x * safeW; val bry = q.bottomRight.y * safeH
        val blx = q.bottomLeft.x * safeW; val bly = q.bottomLeft.y * safeH

        val topWidth = hypot(trx - tlx, tryY - tly)
        val bottomWidth = hypot(brx - blx, bry - bly)
        val leftHeight = hypot(blx - tlx, bly - tly)
        val rightHeight = hypot(brx - trx, bry - tryY)

        val fallback = DocumentImageProcessor.computeRectifiedOutputDimensions(
            topWidth = topWidth,
            bottomWidth = bottomWidth,
            leftHeight = leftHeight,
            rightHeight = rightHeight,
            maxOutputDimPx = maxOutputDimPx
        )

        val recoveredRatio = estimateTrueAspectRatioFromVanishingPoints(
            tl = tlx.toDouble() to tly.toDouble(),
            tr = trx.toDouble() to tryY.toDouble(),
            br = brx.toDouble() to bry.toDouble(),
            bl = blx.toDouble() to bly.toDouble(),
            cx = safeW * 0.5,
            cy = safeH * 0.5
        ) ?: return fallback

        val fallbackRatio = fallback.first.toDouble() / fallback.second.coerceAtLeast(1).toDouble()
        // Reject extreme aspect ratios that disagree wildly with the observed quad
        if (recoveredRatio !in 0.22..4.5) return fallback
        if (recoveredRatio > fallbackRatio * 1.65 || recoveredRatio < fallbackRatio / 1.65) {
            return fallback
        }

        val maxSide = max(fallback.first, fallback.second).coerceIn(160, maxOutputDimPx.coerceAtLeast(160))
        val outW: Int
        val outH: Int
        if (recoveredRatio >= 1.0) {
            outW = maxSide
            outH = (maxSide / recoveredRatio).roundToInt().coerceIn(160, maxSide)
        } else {
            outH = maxSide
            outW = (maxSide * recoveredRatio).roundToInt().coerceIn(160, maxSide)
        }
        return outW to outH
    }

    /**
     * Classical single-view planar rectangle aspect-ratio estimator using the image center
     * as the principal point (Zhang / White & Forsyth method).
     * Returns width / height, or null when opposite edges are nearly parallel (affine case).
     */
    internal fun estimateTrueAspectRatioFromVanishingPoints(
        tl: Pair<Double, Double>,
        tr: Pair<Double, Double>,
        br: Pair<Double, Double>,
        bl: Pair<Double, Double>,
        cx: Double,
        cy: Double
    ): Double? {
        // Shift origin to principal point (image center)
        val m1x = tl.first - cx; val m1y = tl.second - cy
        val m2x = tr.first - cx; val m2y = tr.second - cy
        val m3x = bl.first - cx; val m3y = bl.second - cy
        val m4x = br.first - cx; val m4y = br.second - cy

        // Exact scalar-triple-product solution for coplanar rectangle P4 = P2 + P3 - P1
        // with m_i = P_i / z_i (all z=1), yielding alpha2 = z2/z1 and alpha3 = z3/z1.
        val denom = det3(
            m2x, m3x, m4x,
            m2y, m3y, m4y,
            1.0, 1.0, 1.0
        )
        if (!denom.isFinite() || abs(denom) < 1e-4) return null
        val alpha2 = det3(
            m1x, m3x, m4x,
            m1y, m3y, m4y,
            1.0, 1.0, 1.0
        ) / denom
        val alpha3 = det3(
            m2x, m1x, m4x,
            m2y, m1y, m4y,
            1.0, 1.0, 1.0
        ) / denom
        if (!alpha2.isFinite() || !alpha3.isFinite()) return null

        val f2Denom = (alpha2 - 1.0) * (alpha3 - 1.0)
        if (abs(alpha2 - 1.0) < 0.04 || abs(alpha3 - 1.0) < 0.04 || abs(f2Denom) < 1e-4) return null

        val u2x = alpha2 * m2x - m1x
        val u2y = alpha2 * m2y - m1y
        val u2z = alpha2 - 1.0

        val u3x = alpha3 * m3x - m1x
        val u3y = alpha3 * m3y - m1y
        val u3z = alpha3 - 1.0

        val fSq = -(u2x * u3x + u2y * u3y) / (u2z * u3z)
        if (!fSq.isFinite() || fSq <= 100.0) return null

        val num = u2x * u2x + u2y * u2y + fSq * u2z * u2z
        val den = u3x * u3x + u3y * u3y + fSq * u3z * u3z
        if (!num.isFinite() || !den.isFinite() || den <= 1e-6 || num <= 1e-6) return null

        val ratio = sqrt(num / den)
        return ratio.takeIf { it.isFinite() && it > 0.0 }
    }

    private fun det3(
        a: Double, b: Double, c: Double,
        d: Double, e: Double, f: Double,
        g: Double, h: Double, i: Double
    ): Double = a * (e * i - f * h) - b * (d * i - f * g) + c * (d * h - e * g)

    /**
     * Refines a rough 4-corner quadrilateral by assigning document boundary points to each
     * of the 4 sides, fitting robust lines via Iteratively Reweighted Least Squares (Huber
     * weights to ignore fingers, shadows, or rounded corners), and intersecting adjacent lines
     * to obtain sub-pixel sharp corners.
     *
     * Falls back cleanly to [initialQuad] if any edge lacks support or intersections fail
     * convexity/deviation checks.
     */
    fun refineQuadByEdgeLineFitting(
        boundaryPoints: List<NormPoint>,
        initialQuad: DocumentQuad,
        maxEdgeBand: Float = 0.055f,
        maxCornerShift: Float = 0.09f
    ): DocumentQuad {
        if (boundaryPoints.size < 24) return initialQuad.coerceInBounds()
        val q = initialQuad.coerceInBounds()

        val corners = listOf(q.topLeft, q.topRight, q.bottomRight, q.bottomLeft)
        val edgeBuckets = Array(4) { ArrayList<NormPoint>() }

        for (p in boundaryPoints) {
            var bestEdge = -1
            var bestDist = maxEdgeBand.toDouble()
            for (e in 0 until 4) {
                val p1 = corners[e]
                val p2 = corners[(e + 1) % 4]
                val segLen = hypot((p2.x - p1.x).toDouble(), (p2.y - p1.y).toDouble())
                if (segLen < 0.05) continue
                // Exclude corner caps (first/last 12%) so rounded corners do not bias edge angles
                val t = (((p.x - p1.x) * (p2.x - p1.x) + (p.y - p1.y) * (p2.y - p1.y)).toDouble()) / (segLen * segLen)
                if (t < 0.12 || t > 0.88) continue
                val d = pointToLineDistance(p, p1, p2)
                if (d < bestDist) {
                    bestDist = d
                    bestEdge = e
                }
            }
            if (bestEdge >= 0) {
                edgeBuckets[bestEdge].add(p)
            }
        }

        val fittedLines = Array<Line2D?>(4) { e ->
            val pts = edgeBuckets[e]
            if (pts.size < 6) {
                lineFromTwoPoints(corners[e], corners[(e + 1) % 4])
            } else {
                fitRobustLineIrls(pts) ?: lineFromTwoPoints(corners[e], corners[(e + 1) % 4])
            }
        }
        val lines = fittedLines.map { it ?: return initialQuad.coerceInBounds() }

        val newTL = lines[3].intersect(lines[0]) ?: return initialQuad.coerceInBounds()
        val newTR = lines[0].intersect(lines[1]) ?: return initialQuad.coerceInBounds()
        val newBR = lines[1].intersect(lines[2]) ?: return initialQuad.coerceInBounds()
        val newBL = lines[2].intersect(lines[3]) ?: return initialQuad.coerceInBounds()

        val rawRefined = listOf(newTL, newTR, newBR, newBL)
        for (i in 0 until 4) {
            val pt = rawRefined[i]
            if (pt.x < -0.02f || pt.x > 1.02f || pt.y < -0.02f || pt.y > 1.02f) {
                return initialQuad.coerceInBounds()
            }
            val orig = corners[i]
            val shift = hypot(pt.x - orig.x, pt.y - orig.y)
            if (!shift.isFinite() || shift > maxCornerShift) {
                return initialQuad.coerceInBounds()
            }
        }

        val candidate = DocumentQuad(
            topLeft = newTL,
            topRight = newTR,
            bottomRight = newBR,
            bottomLeft = newBL
        ).coerceInBounds()

        return if (DocumentEdgeDetector.isValidConvexQuad(candidate) && candidate.area() >= 0.08f) {
            candidate
        } else {
            initialQuad.coerceInBounds()
        }
    }

    private fun pointToLineDistance(p: NormPoint, a: NormPoint, b: NormPoint): Double {
        val dx = (b.x - a.x).toDouble()
        val dy = (b.y - a.y).toDouble()
        val len = hypot(dx, dy)
        if (len < 1e-6) return Double.MAX_VALUE
        return abs(dy * p.x - dx * p.y + b.x.toDouble() * a.y - b.y.toDouble() * a.x) / len
    }

    private fun lineFromTwoPoints(a: NormPoint, b: NormPoint): Line2D? {
        val dx = (b.x - a.x).toDouble()
        val dy = (b.y - a.y).toDouble()
        val len = hypot(dx, dy)
        if (len < 1e-6) return null
        val la = -dy / len
        val lb = dx / len
        val lc = -(la * a.x + lb * a.y)
        return Line2D(la, lb, lc)
    }

    /**
     * Fits a unit-normal 2D line via Iteratively Reweighted Least Squares (orthogonal PCA
     * / total least squares with Huber downweighting for outlier resistance).
     */
    internal fun fitRobustLineIrls(
        points: List<NormPoint>,
        iterations: Int = 4,
        huberDelta: Double = 0.012
    ): Line2D? {
        if (points.size < 2) return null
        val n = points.size
        val weights = DoubleArray(n) { 1.0 }
        var line: Line2D? = null

        repeat(iterations) {
            var wSum = 0.0
            var mx = 0.0
            var my = 0.0
            for (i in 0 until n) {
                val w = weights[i]
                wSum += w
                mx += w * points[i].x
                my += w * points[i].y
            }
            if (wSum <= 1e-9) return line
            mx /= wSum
            my /= wSum

            var sxx = 0.0
            var syy = 0.0
            var sxy = 0.0
            for (i in 0 until n) {
                val w = weights[i]
                val dx = points[i].x - mx
                val dy = points[i].y - my
                sxx += w * dx * dx
                syy += w * dy * dy
                sxy += w * dx * dy
            }

            // Principal direction of 2x2 symmetric covariance matrix [[sxx, sxy], [sxy, syy]]
            val theta = 0.5 * kotlin.math.atan2(2.0 * sxy, sxx - syy)
            val dirX = kotlin.math.cos(theta)
            val dirY = kotlin.math.sin(theta)
            // Normal is perpendicular to principal direction
            val a = -dirY
            val b = dirX
            val c = -(a * mx + b * my)
            val current = Line2D(a, b, c)
            line = current

            for (i in 0 until n) {
                val d = current.distanceTo(points[i].x.toDouble(), points[i].y.toDouble())
                weights[i] = if (d <= huberDelta) 1.0 else (huberDelta / d.coerceAtLeast(1e-6))
            }
        }
        return line
    }

    /**
     * Pure-Kotlin inverse-mapped bilinear perspective warp on raw ARGB pixel arrays.
     * Computes H_dst_to_src via [solveHomography3x3] and samples every output pixel with
     * smooth bilinear interpolation, filling out-of-bounds pixels with [fillColor].
     */
    fun flattenPixelsBilinear(
        srcPixels: IntArray,
        srcWidth: Int,
        srcHeight: Int,
        quad: DocumentQuad,
        dstWidth: Int,
        dstHeight: Int,
        fillColor: Int = 0xFFFFFFFF.toInt()
    ): IntArray {
        val outW = dstWidth.coerceAtLeast(1)
        val outH = dstHeight.coerceAtLeast(1)
        val out = IntArray(outW * outH) { fillColor }
        if (srcWidth < 2 || srcHeight < 2 || srcPixels.size < srcWidth * srcHeight) return out

        val q = quad.coerceInBounds()
        val maxSx = (srcWidth - 1).toDouble()
        val maxSy = (srcHeight - 1).toDouble()
        val maxDx = (outW - 1).coerceAtLeast(1).toDouble()
        val maxDy = (outH - 1).coerceAtLeast(1).toDouble()

        val dstCorners = listOf(
            0.0 to 0.0,
            maxDx to 0.0,
            maxDx to maxDy,
            0.0 to maxDy
        )
        val srcCorners = listOf(
            q.topLeft.x * maxSx to q.topLeft.y * maxSy,
            q.topRight.x * maxSx to q.topRight.y * maxSy,
            q.bottomRight.x * maxSx to q.bottomRight.y * maxSy,
            q.bottomLeft.x * maxSx to q.bottomLeft.y * maxSy
        )

        val hInv = solveHomography3x3(dstCorners, srcCorners)?.values ?: return out
        val h0 = hInv[0]; val h1 = hInv[1]; val h2 = hInv[2]
        val h3 = hInv[3]; val h4 = hInv[4]; val h5 = hInv[5]
        val h6 = hInv[6]; val h7 = hInv[7]; val h8 = hInv[8]

        for (dy in 0 until outH) {
            val dyD = dy.toDouble()
            val rowOff = dy * outW
            var numX = h1 * dyD + h2
            var numY = h4 * dyD + h5
            var den = h7 * dyD + h8
            for (dx in 0 until outW) {
                if (abs(den) > 1e-10) {
                    val sx = numX / den
                    val sy = numY / den
                    if (sx >= 0.0 && sy >= 0.0 && sx <= maxSx && sy <= maxSy) {
                        val x0 = sx.toInt().coerceIn(0, srcWidth - 1)
                        val y0 = sy.toInt().coerceIn(0, srcHeight - 1)
                        val x1 = min(x0 + 1, srcWidth - 1)
                        val y1 = min(y0 + 1, srcHeight - 1)
                        val fx = (sx - x0).toFloat()
                        val fy = (sy - y0).toFloat()
                        val w00 = (1f - fx) * (1f - fy)
                        val w10 = fx * (1f - fy)
                        val w01 = (1f - fx) * fy
                        val w11 = fx * fy

                        val c00 = srcPixels[y0 * srcWidth + x0]
                        val c10 = srcPixels[y0 * srcWidth + x1]
                        val c01 = srcPixels[y1 * srcWidth + x0]
                        val c11 = srcPixels[y1 * srcWidth + x1]

                        val r = (((c00 shr 16) and 0xFF) * w00 +
                            ((c10 shr 16) and 0xFF) * w10 +
                            ((c01 shr 16) and 0xFF) * w01 +
                            ((c11 shr 16) and 0xFF) * w11).roundToInt().coerceIn(0, 255)
                        val g = (((c00 shr 8) and 0xFF) * w00 +
                            ((c10 shr 8) and 0xFF) * w10 +
                            ((c01 shr 8) and 0xFF) * w01 +
                            ((c11 shr 8) and 0xFF) * w11).roundToInt().coerceIn(0, 255)
                        val b = ((c00 and 0xFF) * w00 +
                            (c10 and 0xFF) * w10 +
                            (c01 and 0xFF) * w01 +
                            (c11 and 0xFF) * w11).roundToInt().coerceIn(0, 255)
                        out[rowOff + dx] = (0xFF shl 24) or (r shl 16) or (g shl 8) or b
                    }
                }
                numX += h0
                numY += h3
                den += h6
            }
        }
        return out
    }

    /**
     * Flattens and crops [source] using a vanishing-point-aware 3x3 projective homography.
     * Uses hardware-accelerated Canvas drawing with our solved homography matrix and falls back
     * seamlessly to pure-Kotlin bilinear inverse mapping ([flattenPixelsBilinear]) if needed.
     */
    fun flattenAndCropBitmap(
        source: Bitmap,
        quad: DocumentQuad,
        maxOutputDimPx: Int = 3000
    ): Bitmap {
        val w = source.width.toFloat()
        val h = source.height.toFloat()
        val q = quad.coerceInBounds()

        val (outW, outH) = estimateRectifiedSize(
            quad = q,
            srcWidth = w,
            srcHeight = h,
            maxOutputDimPx = maxOutputDimPx
        )

        val srcPts = listOf(
            q.topLeft.x * w.toDouble() to q.topLeft.y * h.toDouble(),
            q.topRight.x * w.toDouble() to q.topRight.y * h.toDouble(),
            q.bottomRight.x * w.toDouble() to q.bottomRight.y * h.toDouble(),
            q.bottomLeft.x * w.toDouble() to q.bottomLeft.y * h.toDouble()
        )
        val dstPts = listOf(
            0.0 to 0.0,
            outW.toDouble() to 0.0,
            outW.toDouble() to outH.toDouble(),
            0.0 to outH.toDouble()
        )

        val solved = solveHomography3x3(srcPts, dstPts)
        if (solved != null) {
            val output = Bitmap.createBitmap(outW, outH, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(output)
            canvas.drawColor(Color.WHITE)
            val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG or Paint.DITHER_FLAG)
            canvas.drawBitmap(source, solved.toAndroidMatrix(), paint)
            return output
        }

        // Pure-Kotlin bilinear inverse-mapping fallback for numerically challenging quads
        val srcPixels = IntArray(source.width * source.height)
        source.getPixels(srcPixels, 0, source.width, 0, 0, source.width, source.height)
        val flattened = flattenPixelsBilinear(
            srcPixels = srcPixels,
            srcWidth = source.width,
            srcHeight = source.height,
            quad = q,
            dstWidth = outW,
            dstHeight = outH,
            fillColor = Color.WHITE
        )
        val output = Bitmap.createBitmap(outW, outH, Bitmap.Config.ARGB_8888)
        output.setPixels(flattened, 0, outW, 0, 0, outW, outH)
        return output
    }

    /**
     * End-to-end edge detection + perspective homography flattening & cropping for [source].
     * Uses full-frame safely when no reliable document boundary is detected.
     */
    fun detectAndFlattenDocument(
        source: Bitmap,
        maxOutputDimPx: Int = 3000
    ): FlattenedDocumentResult {
        val detection = DocumentEdgeDetector.detectFromBitmap(source)
        val targetQuad = if (detection.detected && detection.quad.area() >= 0.09f) {
            detection.quad.coerceInBounds()
        } else {
            DocumentQuad.fullFrame()
        }
        val flattened = flattenAndCropBitmap(
            source = source,
            quad = targetQuad,
            maxOutputDimPx = maxOutputDimPx
        )
        return FlattenedDocumentResult(
            bitmap = flattened,
            sourceQuad = targetQuad,
            refinedByEdges = detection.detected,
            outputWidth = flattened.width,
            outputHeight = flattened.height
        )
    }
}
