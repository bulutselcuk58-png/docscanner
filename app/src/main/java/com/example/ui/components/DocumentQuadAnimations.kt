package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.remember
import androidx.compose.ui.geometry.Offset
import com.example.scanner.DocumentQuad
import com.example.scanner.NormPoint
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlin.math.hypot
import kotlin.math.max

/** Normalized coordinate threshold for sub-pixel smooth spring settling (0.05% of frame). */
const val QUAD_COORD_VISIBILITY_THRESHOLD = 0.0005f

/** Crisp magnetic snap spring used when edges lock in crop/perspective adjustment. */
const val QUAD_SNAP_DAMPING_RATIO = 0.68f
const val QUAD_SNAP_STIFFNESS = 420f

/** Slightly calmer spring for real-time camera tracking with subtle snap settle. */
const val QUAD_LIVE_DAMPING_RATIO = 0.78f
const val QUAD_LIVE_STIFFNESS = 340f

/** Minimum normalized corner movement required to trigger a visual lock-in snap pulse. */
const val QUAD_SNAP_PULSE_MIN_DISPLACEMENT = 0.025f

/** Minimum corner jump while already locked onto a page to emit a fresh re-snap haptic cue. */
const val EDGE_SNAP_HAPTIC_RESNAP_DISPLACEMENT = 0.085f

/** Minimum cooldown between consecutive automatic edge-snap haptic pulses during capture. */
const val EDGE_SNAP_HAPTIC_COOLDOWN_MS = 750L

/**
 * Returns the tuned [SpringSpec] for animating normalized perspective quad corner coordinates.
 */
fun quadSnapSpringSpec(isLiveCamera: Boolean): SpringSpec<Float> =
    if (isLiveCamera) {
        spring(
            dampingRatio = QUAD_LIVE_DAMPING_RATIO,
            stiffness = QUAD_LIVE_STIFFNESS,
            visibilityThreshold = QUAD_COORD_VISIBILITY_THRESHOLD
        )
    } else {
        spring(
            dampingRatio = QUAD_SNAP_DAMPING_RATIO,
            stiffness = QUAD_SNAP_STIFFNESS,
            visibilityThreshold = QUAD_COORD_VISIBILITY_THRESHOLD
        )
    }

/**
 * Default resting frame matching the camera viewfinder corner guides so that when a document
 * is detected the bounding box springs smoothly inward from the outer guides onto its edges.
 */
fun cameraRestingGuideQuad(): DocumentQuad = DocumentQuad(
    topLeft = NormPoint(0.06f, 0.07f),
    topRight = NormPoint(0.94f, 0.07f),
    bottomRight = NormPoint(0.94f, 0.93f),
    bottomLeft = NormPoint(0.06f, 0.93f)
)

/**
 * Computes the maximum Euclidean displacement across all four normalized corners.
 */
fun computeQuadCornerDisplacement(from: DocumentQuad, to: DocumentQuad): Float {
    val dTl = hypot(to.topLeft.x - from.topLeft.x, to.topLeft.y - from.topLeft.y)
    val dTr = hypot(to.topRight.x - from.topRight.x, to.topRight.y - from.topRight.y)
    val dBr = hypot(to.bottomRight.x - from.bottomRight.x, to.bottomRight.y - from.bottomRight.y)
    val dBl = hypot(to.bottomLeft.x - from.bottomLeft.x, to.bottomLeft.y - from.bottomLeft.y)
    return max(max(dTl, dTr), max(dBr, dBl))
}

/**
 * Determines whether a change between [previous] and [next] detected quads is meaningful enough
 * to fire a lock-in pulse ring / glow flash.
 */
fun shouldTriggerQuadSnapPulse(
    previous: DocumentQuad?,
    next: DocumentQuad?,
    minDisplacement: Float = QUAD_SNAP_PULSE_MIN_DISPLACEMENT
): Boolean {
    if (next == null) return false
    if (previous == null) return true
    return computeQuadCornerDisplacement(previous, next) >= minDisplacement
}

/**
 * Determines whether automatic corner snapping during live capture should emit a subtle haptic
 * tick. Triggers on initial edge lock or when corners jump cleanly to a new page boundary,
 * gated by [cooldownMs] so handheld tracking jitter never buzzes continuously.
 */
fun shouldTriggerEdgeSnapHaptic(
    wasDetected: Boolean,
    isDetected: Boolean,
    lastSnappedQuad: DocumentQuad?,
    currentQuad: DocumentQuad?,
    elapsedSinceLastHapticMs: Long,
    minResnapDisplacement: Float = EDGE_SNAP_HAPTIC_RESNAP_DISPLACEMENT,
    cooldownMs: Long = EDGE_SNAP_HAPTIC_COOLDOWN_MS
): Boolean {
    if (!isDetected || currentQuad == null) return false
    if (elapsedSinceLastHapticMs < cooldownMs) return false
    if (!wasDetected || lastSnappedQuad == null) return true
    return computeQuadCornerDisplacement(lastSnappedQuad, currentQuad) >= minResnapDisplacement
}

/**
 * Clamps normalized quad coordinates to keep transient spring overshoot inside a safe margin
 * while preserving the tactile magnetic settle visually.
 */
fun clampAnimatedQuadPoint(x: Float, y: Float, margin: Float = 0.04f): Offset = Offset(
    x = x.coerceIn(-margin, 1f + margin),
    y = y.coerceIn(-margin, 1f + margin)
)

/**
 * Holds 8 independent [Animatable] normalized corner coordinates and an optional snap lock-in
 * pulse value. Calling [snapTo] keeps manual drags zero-latency and ensures release never jumps.
 */
@Stable
class AnimatedDocumentQuadState(initial: DocumentQuad) {
    private val tlX = Animatable(initial.topLeft.x, visibilityThreshold = QUAD_COORD_VISIBILITY_THRESHOLD)
    private val tlY = Animatable(initial.topLeft.y, visibilityThreshold = QUAD_COORD_VISIBILITY_THRESHOLD)
    private val trX = Animatable(initial.topRight.x, visibilityThreshold = QUAD_COORD_VISIBILITY_THRESHOLD)
    private val trY = Animatable(initial.topRight.y, visibilityThreshold = QUAD_COORD_VISIBILITY_THRESHOLD)
    private val brX = Animatable(initial.bottomRight.x, visibilityThreshold = QUAD_COORD_VISIBILITY_THRESHOLD)
    private val brY = Animatable(initial.bottomRight.y, visibilityThreshold = QUAD_COORD_VISIBILITY_THRESHOLD)
    private val blX = Animatable(initial.bottomLeft.x, visibilityThreshold = QUAD_COORD_VISIBILITY_THRESHOLD)
    private val blY = Animatable(initial.bottomLeft.y, visibilityThreshold = QUAD_COORD_VISIBILITY_THRESHOLD)

    val snapPulse = Animatable(0f)

    val value: DocumentQuad
        get() {
            val tl = clampAnimatedQuadPoint(tlX.value, tlY.value)
            val tr = clampAnimatedQuadPoint(trX.value, trY.value)
            val br = clampAnimatedQuadPoint(brX.value, brY.value)
            val bl = clampAnimatedQuadPoint(blX.value, blY.value)
            return DocumentQuad(
                topLeft = NormPoint(tl.x, tl.y),
                topRight = NormPoint(tr.x, tr.y),
                bottomRight = NormPoint(br.x, br.y),
                bottomLeft = NormPoint(bl.x, bl.y)
            )
        }

    suspend fun snapTo(quad: DocumentQuad) = coroutineScope {
        launch { tlX.snapTo(quad.topLeft.x) }
        launch { tlY.snapTo(quad.topLeft.y) }
        launch { trX.snapTo(quad.topRight.x) }
        launch { trY.snapTo(quad.topRight.y) }
        launch { brX.snapTo(quad.bottomRight.x) }
        launch { brY.snapTo(quad.bottomRight.y) }
        launch { blX.snapTo(quad.bottomLeft.x) }
        launch { blY.snapTo(quad.bottomLeft.y) }
    }

    suspend fun animateTo(quad: DocumentQuad, spec: SpringSpec<Float>) = coroutineScope {
        launch { tlX.animateTo(quad.topLeft.x, spec) }
        launch { tlY.animateTo(quad.topLeft.y, spec) }
        launch { trX.animateTo(quad.topRight.x, spec) }
        launch { trY.animateTo(quad.topRight.y, spec) }
        launch { brX.animateTo(quad.bottomRight.x, spec) }
        launch { brY.animateTo(quad.bottomRight.y, spec) }
        launch { blX.animateTo(quad.bottomLeft.x, spec) }
        launch { blY.animateTo(quad.bottomLeft.y, spec) }
    }

    suspend fun triggerSnapPulse() {
        snapPulse.snapTo(1f)
        snapPulse.animateTo(
            targetValue = 0f,
            animationSpec = tween(durationMillis = 440)
        )
    }
}

/**
 * Creates and remembers an [AnimatedDocumentQuadState] that tracks [targetQuad] with spring
 * physics when idle and snaps instantaneously when [instant] is true (e.g. during corner dragging).
 */
@Composable
fun rememberAnimatedDocumentQuadState(
    targetQuad: DocumentQuad,
    isLiveCamera: Boolean,
    instant: Boolean = false,
    resetKey: Any? = Unit,
    pulseTrigger: Int = 0
): AnimatedDocumentQuadState {
    val state = remember(resetKey) { AnimatedDocumentQuadState(targetQuad) }
    val spec = remember(isLiveCamera) { quadSnapSpringSpec(isLiveCamera) }
    val previousTarget = remember(resetKey) { arrayOf<DocumentQuad?>(targetQuad) }

    LaunchedEffect(targetQuad, instant, isLiveCamera) {
        val prev = previousTarget[0]
        previousTarget[0] = targetQuad
        if (instant) {
            state.snapTo(targetQuad)
        } else {
            val shouldPulse = shouldTriggerQuadSnapPulse(prev, targetQuad)
            coroutineScope {
                launch { state.animateTo(targetQuad, spec) }
                if (shouldPulse) {
                    launch { state.triggerSnapPulse() }
                }
            }
        }
    }

    LaunchedEffect(pulseTrigger) {
        if (pulseTrigger > 0) {
            state.triggerSnapPulse()
        }
    }

    return state
}
