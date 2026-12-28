package com.example

import com.example.scanner.DocumentQuad
import com.example.scanner.NormPoint
import com.example.scanner.PerspectiveCorrectionEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class PerspectiveCorrectionEngineTest {

    @Test
    fun solveHomography3x3_mapsCornersAndRoundTripsInverse() {
        val src = listOf(
            120.0 to 90.0,
            880.0 to 150.0,
            950.0 to 1240.0,
            70.0 to 1180.0
        )
        val dst = listOf(
            0.0 to 0.0,
            800.0 to 0.0,
            800.0 to 1100.0,
            0.0 to 1100.0
        )

        val h = PerspectiveCorrectionEngine.solveHomography3x3(src, dst)
        assertNotNull("Expected valid homography for convex quad", h)
        val hMat = h!!

        for (i in 0 until 4) {
            val projected = hMat.project(src[i].first, src[i].second)
            assertNotNull(projected)
            assertEquals("x corner $i", dst[i].first, projected!!.first, 1e-4)
            assertEquals("y corner $i", dst[i].second, projected.second, 1e-4)
        }

        val inv = hMat.inverse()
        assertNotNull("Expected invertible homography", inv)
        val sampleSrc = 450.0 to 620.0
        val mapped = hMat.project(sampleSrc.first, sampleSrc.second)!!
        val restored = inv!!.project(mapped.first, mapped.second)!!
        assertEquals(sampleSrc.first, restored.first, 1e-4)
        assertEquals(sampleSrc.second, restored.second, 1e-4)
    }

    @Test
    fun solveHomography3x3_rejectsCollinearAndInvalidPoints() {
        val collinear = listOf(
            0.0 to 0.0,
            100.0 to 100.0,
            200.0 to 200.0,
            300.0 to 300.0
        )
        val dst = listOf(0.0 to 0.0, 100.0 to 0.0, 100.0 to 100.0, 0.0 to 100.0)
        assertNull(PerspectiveCorrectionEngine.solveHomography3x3(collinear, dst))

        val nanPts = listOf(
            Double.NaN to 0.0,
            100.0 to 0.0,
            100.0 to 100.0,
            0.0 to 100.0
        )
        assertNull(PerspectiveCorrectionEngine.solveHomography3x3(nanPts, dst))
        assertNull(PerspectiveCorrectionEngine.solveHomography3x3(dst.take(3), dst.take(3)))
    }

    @Test
    fun refineQuadByEdgeLineFitting_recoversSharpCornersIgnoringOutliersAndRoundedCaps() {
        // True tilted document quad: TL(0.20, 0.14), TR(0.80, 0.18), BR(0.86, 0.86), BL(0.14, 0.82)
        val trueTL = NormPoint(0.20f, 0.14f)
        val trueTR = NormPoint(0.80f, 0.18f)
        val trueBR = NormPoint(0.86f, 0.86f)
        val trueBL = NormPoint(0.14f, 0.82f)
        val edges = listOf(
            trueTL to trueTR,
            trueTR to trueBR,
            trueBR to trueBL,
            trueBL to trueTL
        )

        val boundary = mutableListOf<NormPoint>()
        // Sample straight interior edges (skip corner caps to mimic rounded/occluded corners)
        for ((p1, p2) in edges) {
            for (k in 3..17) {
                val t = k / 20f
                boundary.add(
                    NormPoint(
                        p1.x + (p2.x - p1.x) * t,
                        p1.y + (p2.y - p1.y) * t
                    )
                )
            }
        }
        // Inject a few outlier points near edges (simulating thumb/shadow noise)
        boundary.add(NormPoint(0.50f, 0.20f))
        boundary.add(NormPoint(0.52f, 0.195f))

        // Start from a slightly perturbed/inward rough quad
        val roughQuad = DocumentQuad(
            topLeft = NormPoint(0.23f, 0.16f),
            topRight = NormPoint(0.77f, 0.20f),
            bottomRight = NormPoint(0.83f, 0.83f),
            bottomLeft = NormPoint(0.17f, 0.79f)
        )

        val refined = PerspectiveCorrectionEngine.refineQuadByEdgeLineFitting(boundary, roughQuad)
        assertEquals(trueTL.x, refined.topLeft.x, 0.015f)
        assertEquals(trueTL.y, refined.topLeft.y, 0.015f)
        assertEquals(trueTR.x, refined.topRight.x, 0.015f)
        assertEquals(trueTR.y, refined.topRight.y, 0.015f)
        assertEquals(trueBR.x, refined.bottomRight.x, 0.015f)
        assertEquals(trueBR.y, refined.bottomRight.y, 0.015f)
        assertEquals(trueBL.x, refined.bottomLeft.x, 0.015f)
        assertEquals(trueBL.y, refined.bottomLeft.y, 0.015f)

        // Insufficient points safely returns initial quad
        val fallback = PerspectiveCorrectionEngine.refineQuadByEdgeLineFitting(boundary.take(5), roughQuad)
        assertEquals(roughQuad, fallback)
    }

    @Test
    fun estimateRectifiedSize_handlesTrapezoidAndRespectsMaxDim() {
        val straight = DocumentQuad(
            topLeft = NormPoint(0.1f, 0.1f),
            topRight = NormPoint(0.9f, 0.1f),
            bottomRight = NormPoint(0.9f, 0.9f),
            bottomLeft = NormPoint(0.1f, 0.9f)
        )
        val straightSize = PerspectiveCorrectionEngine.estimateRectifiedSize(
            quad = straight,
            srcWidth = 1000f,
            srcHeight = 1400f,
            maxOutputDimPx = 1200
        )
        assertEquals(1120, straightSize.second)
        assertEquals(800, straightSize.first)

        // Strongly foreshortened trapezoid (top narrower than bottom) should boost height
        val trapezoid = DocumentQuad(
            topLeft = NormPoint(0.24f, 0.16f),
            topRight = NormPoint(0.76f, 0.16f),
            bottomRight = NormPoint(0.92f, 0.88f),
            bottomLeft = NormPoint(0.08f, 0.88f)
        )
        val trapSize = PerspectiveCorrectionEngine.estimateRectifiedSize(
            quad = trapezoid,
            srcWidth = 1000f,
            srcHeight = 1000f,
            maxOutputDimPx = 2000
        )
        assertTrue(
            "Expected rectified trapezoid height > observed width (${trapSize.first}), got ${trapSize.second}",
            trapSize.second > trapSize.first
        )
        assertTrue(maxOf(trapSize.first, trapSize.second) <= 2000)
    }

    @Test
    fun flattenPixelsBilinear_warpsTiltedQuadIntoFlatAxisAlignedDocument() {
        val srcW = 100
        val srcH = 100
        val white = 0xFFFFFFFF.toInt()
        val red = 0xFFFF0000.toInt()
        val green = 0xFF00FF00.toInt()
        val blue = 0xFF0000FF.toInt()
        val black = 0xFF000000.toInt()

        val quad = DocumentQuad(
            topLeft = NormPoint(0.20f, 0.15f),
            topRight = NormPoint(0.80f, 0.25f),
            bottomRight = NormPoint(0.85f, 0.85f),
            bottomLeft = NormPoint(0.15f, 0.75f)
        )

        // Paint the exact source quad corners with distinct marker colors via inverse fill
        val src = IntArray(srcW * srcH) { white }
        val dstW = 60
        val dstH = 60
        val srcPts = listOf(
            quad.topLeft.x * (srcW - 1.0) to quad.topLeft.y * (srcH - 1.0),
            quad.topRight.x * (srcW - 1.0) to quad.topRight.y * (srcH - 1.0),
            quad.bottomRight.x * (srcW - 1.0) to quad.bottomRight.y * (srcH - 1.0),
            quad.bottomLeft.x * (srcW - 1.0) to quad.bottomLeft.y * (srcH - 1.0)
        )
        val dstPts = listOf(
            0.0 to 0.0,
            (dstW - 1).toDouble() to 0.0,
            (dstW - 1).toDouble() to (dstH - 1).toDouble(),
            0.0 to (dstH - 1).toDouble()
        )
        val hToSrc = PerspectiveCorrectionEngine.solveHomography3x3(dstPts, srcPts)!!

        // Stamp a 5x5 black square centered in rectified space back into the tilted source
        for (dy in 24..36) {
            for (dx in 24..36) {
                val (sx, sy) = hToSrc.project(dx.toDouble(), dy.toDouble())!!
                src[sy.toInt() * srcW + sx.toInt()] = black
            }
        }
        // Stamp corner markers in the tilted source image
        fun stamp(pt: Pair<Double, Double>, color: Int) {
            val cx = pt.first.toInt()
            val cy = pt.second.toInt()
            for (y in (cy - 1)..(cy + 1)) {
                for (x in (cx - 1)..(cx + 1)) {
                    if (x in 0 until srcW && y in 0 until srcH) {
                        src[y * srcW + x] = color
                    }
                }
            }
        }
        stamp(srcPts[0], red)
        stamp(srcPts[1], green)
        stamp(srcPts[2], blue)

        val out = PerspectiveCorrectionEngine.flattenPixelsBilinear(
            srcPixels = src,
            srcWidth = srcW,
            srcHeight = srcH,
            quad = quad,
            dstWidth = dstW,
            dstHeight = dstH,
            fillColor = white
        )

        // Verify top-left is red, top-right is green, bottom-right is blue
        val tlPx = out[0]
        val trPx = out[dstW - 1]
        val brPx = out[(dstH - 1) * dstW + (dstW - 1)]
        assertTrue("Expected TL red-dominant, got #${Integer.toHexString(tlPx)}", ((tlPx shr 16) and 0xFF) > 200 && (tlPx and 0xFF) < 60)
        assertTrue("Expected TR green-dominant, got #${Integer.toHexString(trPx)}", ((trPx shr 8) and 0xFF) > 200 && ((trPx shr 16) and 0xFF) < 60)
        assertTrue("Expected BR blue-dominant, got #${Integer.toHexString(brPx)}", (brPx and 0xFF) > 200 && ((brPx shr 16) and 0xFF) < 60)

        // Verify center of flattened image is black ink, and outer corner padding is white
        val centerPx = out[(dstH / 2) * dstW + (dstW / 2)]
        assertTrue("Expected dark center ink, got #${Integer.toHexString(centerPx)}", ((centerPx shr 16) and 0xFF) < 40)
        val marginPx = out[10 * dstW + 10]
        assertTrue("Expected white paper margin, got #${Integer.toHexString(marginPx)}", abs(((marginPx shr 16) and 0xFF) - 255) < 10)
    }
}
