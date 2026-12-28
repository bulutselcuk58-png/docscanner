package com.example

import com.example.scanner.DocumentQuad
import com.example.scanner.NormPoint
import com.example.ui.components.EDGE_SNAP_HAPTIC_COOLDOWN_MS
import com.example.ui.components.EDGE_SNAP_HAPTIC_RESNAP_DISPLACEMENT
import com.example.ui.components.QUAD_COORD_VISIBILITY_THRESHOLD
import com.example.ui.components.QUAD_LIVE_DAMPING_RATIO
import com.example.ui.components.QUAD_SNAP_DAMPING_RATIO
import com.example.ui.components.cameraRestingGuideQuad
import com.example.ui.components.clampAnimatedQuadPoint
import com.example.ui.components.computeQuadCornerDisplacement
import com.example.ui.components.quadSnapSpringSpec
import com.example.ui.components.shouldTriggerEdgeSnapHaptic
import com.example.ui.components.shouldTriggerQuadSnapPulse
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DocumentQuadAnimationsTest {

    private val baseQuad = DocumentQuad(
        topLeft = NormPoint(0.10f, 0.15f),
        topRight = NormPoint(0.90f, 0.15f),
        bottomRight = NormPoint(0.90f, 0.85f),
        bottomLeft = NormPoint(0.10f, 0.85f)
    )

    @Test
    fun springSpecsUseSubPixelThresholdAndTunedDamping() {
        val snapSpec = quadSnapSpringSpec(isLiveCamera = false)
        val liveSpec = quadSnapSpringSpec(isLiveCamera = true)

        assertEquals(QUAD_COORD_VISIBILITY_THRESHOLD, snapSpec.visibilityThreshold)
        assertEquals(QUAD_COORD_VISIBILITY_THRESHOLD, liveSpec.visibilityThreshold)
        assertEquals(QUAD_SNAP_DAMPING_RATIO, snapSpec.dampingRatio, 1e-4f)
        assertEquals(QUAD_LIVE_DAMPING_RATIO, liveSpec.dampingRatio, 1e-4f)
        assertTrue("Crop snap spring should be snappier than live tracking", snapSpec.stiffness > liveSpec.stiffness)
        assertTrue("Snap spring should have subtle overshoot (damping < 1)", snapSpec.dampingRatio < 1f)
        assertTrue("Live spring should settle smoothly without wild wobble", liveSpec.dampingRatio in 0.65f..0.95f)
    }

    @Test
    fun cameraRestingGuideQuadMatchesViewfinderMargins() {
        val resting = cameraRestingGuideQuad()
        assertEquals(0.06f, resting.topLeft.x, 1e-4f)
        assertEquals(0.07f, resting.topLeft.y, 1e-4f)
        assertEquals(0.94f, resting.bottomRight.x, 1e-4f)
        assertEquals(0.93f, resting.bottomRight.y, 1e-4f)
    }

    @Test
    fun displacementAndSnapPulseTriggerThreshold() {
        val tinyJitter = baseQuad.copy(
            topLeft = NormPoint(0.105f, 0.152f)
        )
        assertTrue(computeQuadCornerDisplacement(baseQuad, tinyJitter) < 0.01f)
        assertFalse(shouldTriggerQuadSnapPulse(baseQuad, tinyJitter))

        val realSnap = baseQuad.copy(
            topLeft = NormPoint(0.18f, 0.20f)
        )
        assertTrue(computeQuadCornerDisplacement(baseQuad, realSnap) >= 0.09f)
        assertTrue(shouldTriggerQuadSnapPulse(baseQuad, realSnap))
        assertTrue(shouldTriggerQuadSnapPulse(null, baseQuad))
        assertFalse(shouldTriggerQuadSnapPulse(baseQuad, null))
    }

    @Test
    fun clampAnimatedQuadPointAllowsSubtleOvershootWithinMargin() {
        val slightOvershoot = clampAnimatedQuadPoint(-0.015f, 1.02f)
        assertEquals(-0.015f, slightOvershoot.x, 1e-4f)
        assertEquals(1.02f, slightOvershoot.y, 1e-4f)

        val extremeOvershoot = clampAnimatedQuadPoint(-0.25f, 1.30f)
        assertEquals(-0.04f, extremeOvershoot.x, 1e-4f)
        assertEquals(1.04f, extremeOvershoot.y, 1e-4f)
    }

    @Test
    fun edgeSnapHapticTriggersOnInitialLockAndNewPageResnapOnly() {
        // Not detected or null quad never triggers
        assertFalse(
            shouldTriggerEdgeSnapHaptic(
                wasDetected = false,
                isDetected = false,
                lastSnappedQuad = null,
                currentQuad = baseQuad,
                elapsedSinceLastHapticMs = EDGE_SNAP_HAPTIC_COOLDOWN_MS
            )
        )
        assertFalse(
            shouldTriggerEdgeSnapHaptic(
                wasDetected = false,
                isDetected = true,
                lastSnappedQuad = null,
                currentQuad = null,
                elapsedSinceLastHapticMs = EDGE_SNAP_HAPTIC_COOLDOWN_MS
            )
        )

        // Initial lock triggers once cooldown is satisfied
        assertTrue(
            shouldTriggerEdgeSnapHaptic(
                wasDetected = false,
                isDetected = true,
                lastSnappedQuad = null,
                currentQuad = baseQuad,
                elapsedSinceLastHapticMs = EDGE_SNAP_HAPTIC_COOLDOWN_MS
            )
        )

        // Cooldown suppresses back-to-back buzz even on initial lock or large jump
        assertFalse(
            shouldTriggerEdgeSnapHaptic(
                wasDetected = false,
                isDetected = true,
                lastSnappedQuad = null,
                currentQuad = baseQuad,
                elapsedSinceLastHapticMs = EDGE_SNAP_HAPTIC_COOLDOWN_MS - 1L
            )
        )

        // Minor handheld jitter while locked does not re-trigger
        val jitterQuad = baseQuad.copy(
            topLeft = NormPoint(0.115f, 0.16f),
            bottomRight = NormPoint(0.89f, 0.845f)
        )
        assertTrue(computeQuadCornerDisplacement(baseQuad, jitterQuad) < EDGE_SNAP_HAPTIC_RESNAP_DISPLACEMENT)
        assertFalse(
            shouldTriggerEdgeSnapHaptic(
                wasDetected = true,
                isDetected = true,
                lastSnappedQuad = baseQuad,
                currentQuad = jitterQuad,
                elapsedSinceLastHapticMs = EDGE_SNAP_HAPTIC_COOLDOWN_MS + 200L
            )
        )

        // Substantial corner snap onto a shifted/new page triggers fresh haptic after cooldown
        val shiftedPageQuad = baseQuad.copy(
            topLeft = NormPoint(0.22f, 0.24f),
            topRight = NormPoint(0.82f, 0.24f)
        )
        assertTrue(computeQuadCornerDisplacement(baseQuad, shiftedPageQuad) >= EDGE_SNAP_HAPTIC_RESNAP_DISPLACEMENT)
        assertTrue(
            shouldTriggerEdgeSnapHaptic(
                wasDetected = true,
                isDetected = true,
                lastSnappedQuad = baseQuad,
                currentQuad = shiftedPageQuad,
                elapsedSinceLastHapticMs = EDGE_SNAP_HAPTIC_COOLDOWN_MS
            )
        )
    }
}
