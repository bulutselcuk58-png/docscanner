package com.example.ui.components

import android.os.Build
import android.view.HapticFeedbackConstants
import android.view.View
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.theme.ScannerHudSurface
import com.example.ui.theme.ScannerLaserCyan
import com.example.ui.theme.ScannerLevelGreen
import com.example.ui.theme.ScannerWarningAmber
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

data class AnimatedCornerFrameSpec(
    val insetFractionOffset: Float,
    val legLengthPx: Float,
    val strokeWidthPx: Float,
    val glowAlpha: Float
)

data class GridOverlayVisibilitySpec(
    val primaryLineAlpha: Float,
    val secondaryLineAlpha: Float,
    val crosshairAlpha: Float,
    val guideAccentColor: Color
)

/**
 * Computes animated corner bracket geometry for camera viewfinder searching & lock states,
 * boosting bracket leg length, stroke thickness, and halo glow in low light.
 */
fun computeAnimatedCornerFrameSpec(
    baseLegLengthPx: Float,
    breathFraction: Float,
    lockProgress: Float,
    isLowLight: Boolean,
    detected: Boolean
): AnimatedCornerFrameSpec {
    val safeLeg = baseLegLengthPx.coerceAtLeast(8f)
    val breath = breathFraction.coerceIn(0f, 1f)
    val lock = lockProgress.coerceIn(0f, 1f)
    return if (detected) {
        AnimatedCornerFrameSpec(
            insetFractionOffset = 0f,
            legLengthPx = safeLeg * (1.05f + 0.22f * lock),
            strokeWidthPx = (if (isLowLight) 3.4f else 2.8f) + 0.9f * lock,
            glowAlpha = ((if (isLowLight) 0.44f else 0.26f) + 0.34f * lock).coerceIn(0f, 0.9f)
        )
    } else {
        // Gentle inward/outward breathing while searching for corners
        val insetShift = (breath - 0.5f) * 0.018f
        val legPulse = 0.94f + 0.16f * breath
        AnimatedCornerFrameSpec(
            insetFractionOffset = insetShift,
            legLengthPx = safeLeg * legPulse * (if (isLowLight) 1.12f else 1f),
            strokeWidthPx = if (isLowLight) 3.1f else 2.4f,
            glowAlpha = (if (isLowLight) 0.34f else 0.16f) + 0.16f * breath
        )
    }
}

/**
 * Computes viewfinder grid line contrast and accent colors so perspective grids remain visible
 * in dark rooms and clearly signal when the device is level.
 */
fun computeGridOverlayVisibilitySpec(
    isLowLight: Boolean,
    isPerspectiveLevel: Boolean,
    defaultAccent: Color = ScannerLaserCyan
): GridOverlayVisibilitySpec {
    val accent = when {
        isPerspectiveLevel -> ScannerLevelGreen
        isLowLight -> ScannerWarningAmber
        else -> defaultAccent
    }
    return GridOverlayVisibilitySpec(
        primaryLineAlpha = if (isLowLight) 0.42f else 0.24f,
        secondaryLineAlpha = if (isLowLight) 0.28f else 0.14f,
        crosshairAlpha = if (isPerspectiveLevel) 0.88f else if (isLowLight) 0.72f else 0.48f,
        guideAccentColor = accent
    )
}

enum class ScannerHapticCue {
    EDGE_LOCK,
    CORNER_GRAB,
    PERSPECTIVE_START,
    PERSPECTIVE_DONE,
    CAPTURE,
    ZOOM_DETENT,
    ZOOM_BOUNDARY
}

/**
 * Fires a lightweight tactile cue using Android View HapticFeedbackConstants (no VIBRATE permission
 * required and respects system haptic settings), with Compose HapticFeedback fallback.
 */
fun performScannerHaptic(
    view: View?,
    hapticFeedback: HapticFeedback?,
    cue: ScannerHapticCue
) {
    runCatching {
        if (view != null) {
            val constant = when (cue) {
                ScannerHapticCue.EDGE_LOCK,
                ScannerHapticCue.ZOOM_DETENT -> {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                        HapticFeedbackConstants.SEGMENT_TICK
                    } else {
                        HapticFeedbackConstants.CLOCK_TICK
                    }
                }
                ScannerHapticCue.ZOOM_BOUNDARY -> {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                        HapticFeedbackConstants.REJECT
                    } else {
                        HapticFeedbackConstants.LONG_PRESS
                    }
                }
                ScannerHapticCue.CORNER_GRAB -> HapticFeedbackConstants.CLOCK_TICK
                ScannerHapticCue.PERSPECTIVE_START -> HapticFeedbackConstants.CONTEXT_CLICK
                ScannerHapticCue.PERSPECTIVE_DONE -> {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                        HapticFeedbackConstants.CONFIRM
                    } else {
                        HapticFeedbackConstants.LONG_PRESS
                    }
                }
                ScannerHapticCue.CAPTURE -> {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                        HapticFeedbackConstants.CONFIRM
                    } else {
                        HapticFeedbackConstants.VIRTUAL_KEY
                    }
                }
            }
            if (view.performHapticFeedback(constant)) return
        }
        val composeType = when (cue) {
            ScannerHapticCue.PERSPECTIVE_DONE,
            ScannerHapticCue.CAPTURE,
            ScannerHapticCue.ZOOM_BOUNDARY -> HapticFeedbackType.LongPress
            else -> HapticFeedbackType.TextHandleMove
        }
        hapticFeedback?.performHapticFeedback(composeType)
    }
}

fun lerpPoint(a: Offset, b: Offset, t: Float): Offset {
    val clamped = t.coerceIn(0f, 1f)
    return Offset(
        x = a.x + (b.x - a.x) * clamped,
        y = a.y + (b.y - a.y) * clamped
    )
}

/**
 * Computes the left-to-right scanline endpoints across a quad ordered [p1=TL, p2=TR, p3=BR, p4=BL].
 */
fun quadScanLine(
    p1: Offset,
    p2: Offset,
    p3: Offset,
    p4: Offset,
    fraction: Float
): Pair<Offset, Offset> {
    val clamped = fraction.coerceIn(0f, 1f)
    return lerpPoint(p1, p4, clamped) to lerpPoint(p2, p3, clamped)
}

/**
 * Builds interior horizontal and vertical perspective grid lines for a 4-point quad.
 */
fun buildPerspectiveGridLines(
    p1: Offset,
    p2: Offset,
    p3: Offset,
    p4: Offset,
    divisions: Int = 4
): List<Pair<Offset, Offset>> {
    val safeDiv = divisions.coerceIn(2, 8)
    return buildList {
        for (i in 1 until safeDiv) {
            val t = i.toFloat() / safeDiv.toFloat()
            // Horizontal perspective segment (left edge -> right edge)
            add(lerpPoint(p1, p4, t) to lerpPoint(p2, p3, t))
            // Vertical perspective segment (top edge -> bottom edge)
            add(lerpPoint(p1, p2, t) to lerpPoint(p4, p3, t))
        }
    }
}

/**
 * Computes corner bracket L-segments pointing along the edges of a quad [TL, TR, BR, BL].
 */
fun computeCornerBracketSegments(
    corners: List<Offset>,
    legLengthPx: Float
): List<Pair<Offset, Offset>> {
    if (corners.size != 4 || legLengthPx <= 0f) return emptyList()
    return buildList {
        for (i in 0 until 4) {
            val curr = corners[i]
            val prev = corners[(i + 3) % 4]
            val next = corners[(i + 1) % 4]
            val prevDist = hypot(prev.x - curr.x, prev.y - curr.y)
            val nextDist = hypot(next.x - curr.x, next.y - curr.y)
            if (prevDist > 1f) {
                val tPrev = (legLengthPx / prevDist).coerceAtMost(0.32f)
                add(curr to lerpPoint(curr, prev, tPrev))
            }
            if (nextDist > 1f) {
                val tNext = (legLengthPx / nextDist).coerceAtMost(0.32f)
                add(curr to lerpPoint(curr, next, tNext))
            }
        }
    }
}

fun DrawScope.drawAnimatedCornerBrackets(
    corners: List<Offset>,
    spec: AnimatedCornerFrameSpec,
    bracketColor: Color,
    glowColor: Color
) {
    val segments = computeCornerBracketSegments(corners, spec.legLengthPx)
    if (spec.glowAlpha > 0.02f) {
        segments.forEach { (a, b) ->
            drawLine(
                color = glowColor.copy(alpha = spec.glowAlpha),
                start = a,
                end = b,
                strokeWidth = (spec.strokeWidthPx * 2.5f).dp.toPx(),
                cap = StrokeCap.Round
            )
        }
    }
    segments.forEach { (a, b) ->
        drawLine(
            color = bracketColor,
            start = a,
            end = b,
            strokeWidth = spec.strokeWidthPx.dp.toPx(),
            cap = StrokeCap.Round
        )
    }
}

fun DrawScope.drawPerspectiveAlignmentReticle(
    center: Offset,
    rollDegrees: Float,
    pitchDegrees: Float,
    isLevel: Boolean,
    visibility: GridOverlayVisibilitySpec
) {
    val ringRadius = 15.dp.toPx()
    val accent = visibility.guideAccentColor
    drawCircle(
        color = accent.copy(alpha = visibility.crosshairAlpha * 0.45f),
        radius = ringRadius,
        center = center,
        style = Stroke(width = 1.2.dp.toPx())
    )

    // Tilted horizon bar rotating smoothly with device roll
    val barHalf = 22.dp.toPx()
    val clampedRollRad = Math.toRadians(rollDegrees.coerceIn(-30f, 30f).toDouble())
    val dx = (cos(clampedRollRad) * barHalf).toFloat()
    val dy = (sin(clampedRollRad) * barHalf).toFloat()
    val pitchOffsetY = (pitchDegrees.coerceIn(-25f, 25f) / 25f) * 10.dp.toPx()
    val reticleCenter = Offset(center.x, center.y + pitchOffsetY)

    drawLine(
        color = accent.copy(alpha = visibility.crosshairAlpha),
        start = Offset(reticleCenter.x - dx, reticleCenter.y - dy),
        end = Offset(reticleCenter.x + dx, reticleCenter.y + dy),
        strokeWidth = if (isLevel) 2.2.dp.toPx() else 1.5.dp.toPx(),
        cap = StrokeCap.Round
    )
    drawCircle(
        color = accent.copy(alpha = if (isLevel) 0.95f else 0.7f),
        radius = if (isLevel) 3.8.dp.toPx() else 2.6.dp.toPx(),
        center = center
    )
}

fun DrawScope.drawLaserSweepBeam(
    start: Offset,
    end: Offset,
    bandHalfWidthPx: Float,
    accentColor: Color = ScannerLaserCyan,
    intensity: Float = 1f
) {
    val dx = end.x - start.x
    val dy = end.y - start.y
    val len = hypot(dx, dy).coerceAtLeast(1f)
    // Unit normal perpendicular to the beam direction
    val nx = -dy / len
    val ny = dx / len
    val mid = Offset((start.x + end.x) * 0.5f, (start.y + end.y) * 0.5f)
    val bandStart = Offset(mid.x - nx * bandHalfWidthPx, mid.y - ny * bandHalfWidthPx)
    val bandEnd = Offset(mid.x + nx * bandHalfWidthPx, mid.y + ny * bandHalfWidthPx)

    val beamAlpha = intensity.coerceIn(0f, 1f)
    drawLine(
        brush = Brush.linearGradient(
            colors = listOf(
                Color.Transparent,
                accentColor.copy(alpha = 0.22f * beamAlpha),
                accentColor.copy(alpha = 0.48f * beamAlpha),
                accentColor.copy(alpha = 0.22f * beamAlpha),
                Color.Transparent
            ),
            start = bandStart,
            end = bandEnd
        ),
        start = start,
        end = end,
        strokeWidth = bandHalfWidthPx * 1.85f,
        cap = StrokeCap.Round
    )
    // Soft outer glow along the core
    drawLine(
        color = accentColor.copy(alpha = 0.55f * beamAlpha),
        start = start,
        end = end,
        strokeWidth = 6.dp.toPx(),
        cap = StrokeCap.Round
    )
    // Crisp cyan laser line
    drawLine(
        color = accentColor.copy(alpha = 0.96f * beamAlpha),
        start = start,
        end = end,
        strokeWidth = 2.4.dp.toPx(),
        cap = StrokeCap.Round
    )
    // Specular bright white center core
    drawLine(
        color = Color.White.copy(alpha = 0.9f * beamAlpha),
        start = start,
        end = end,
        strokeWidth = 1.dp.toPx(),
        cap = StrokeCap.Round
    )
}

fun DrawScope.drawQuadLaserAndMesh(
    p1: Offset,
    p2: Offset,
    p3: Offset,
    p4: Offset,
    sweepFraction: Float,
    showPerspectiveMesh: Boolean,
    accentColor: Color = ScannerLaserCyan,
    meshAlpha: Float = 0.42f,
    beamIntensity: Float = 1f,
    drawCornerBrackets: Boolean = true
) {
    val quadPath = Path().apply {
        moveTo(p1.x, p1.y)
        lineTo(p2.x, p2.y)
        lineTo(p3.x, p3.y)
        lineTo(p4.x, p4.y)
        close()
    }

    drawContext.canvas.save()
    drawContext.canvas.clipPath(quadPath)

    if (showPerspectiveMesh) {
        val gridLines = buildPerspectiveGridLines(p1, p2, p3, p4, divisions = 4)
        val dash = PathEffect.dashPathEffect(floatArrayOf(10f, 8f))
        gridLines.forEach { (a, b) ->
            drawLine(
                color = accentColor.copy(alpha = meshAlpha.coerceIn(0f, 1f)),
                start = a,
                end = b,
                strokeWidth = 1.2.dp.toPx(),
                pathEffect = dash
            )
        }
    }

    val (beamStart, beamEnd) = quadScanLine(p1, p2, p3, p4, sweepFraction)
    drawLaserSweepBeam(
        start = beamStart,
        end = beamEnd,
        bandHalfWidthPx = 24.dp.toPx(),
        accentColor = accentColor,
        intensity = beamIntensity
    )

    drawContext.canvas.restore()

    if (drawCornerBrackets) {
        // Crisp corner finder brackets
        val brackets = computeCornerBracketSegments(listOf(p1, p2, p3, p4), legLengthPx = 22.dp.toPx())
        brackets.forEach { (a, b) ->
            drawLine(
                color = Color.White.copy(alpha = 0.92f),
                start = a,
                end = b,
                strokeWidth = 3.2.dp.toPx(),
                cap = StrokeCap.Round
            )
        }
    }
}

@Composable
fun ScanningStageLaserOverlay(
    active: Boolean,
    label: String,
    showPerspectiveMesh: Boolean = false,
    accentColor: Color = ScannerLaserCyan,
    modifier: Modifier = Modifier,
    testTag: String = "scanning_laser_overlay"
) {
    AnimatedVisibility(
        visible = active,
        enter = fadeIn(animationSpec = tween(180)),
        exit = fadeOut(animationSpec = tween(220)),
        modifier = modifier.testTag(testTag)
    ) {
        val transition = rememberInfiniteTransition(label = "stageLaser")
        val sweep by transition.animateFloat(
            initialValue = 0.04f,
            targetValue = 0.96f,
            animationSpec = infiniteRepeatable(
                animation = tween(1350, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "stageSweep"
        )

        Box(modifier = Modifier.fillMaxSize()) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val padX = size.width * 0.03f
                val padY = size.height * 0.03f
                val tl = Offset(padX, padY)
                val tr = Offset(size.width - padX, padY)
                val br = Offset(size.width - padX, size.height - padY)
                val bl = Offset(padX, size.height - padY)

                drawRoundRect(
                    color = Color.Black.copy(alpha = 0.24f),
                    topLeft = tl,
                    size = Size(tr.x - tl.x, bl.y - tl.y),
                    cornerRadius = CornerRadius(10.dp.toPx(), 10.dp.toPx())
                )

                drawQuadLaserAndMesh(
                    p1 = tl,
                    p2 = tr,
                    p3 = br,
                    p4 = bl,
                    sweepFraction = sweep,
                    showPerspectiveMesh = showPerspectiveMesh,
                    accentColor = accentColor,
                    meshAlpha = 0.34f,
                    beamIntensity = 1f
                )
            }

            if (label.isNotBlank()) {
                Surface(
                    color = ScannerHudSurface.copy(alpha = 0.92f),
                    shape = RoundedCornerShape(999.dp),
                    border = BorderStroke(1.dp, accentColor.copy(alpha = 0.5f)),
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(horizontal = 16.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        CircularProgressIndicator(
                            color = accentColor,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = label,
                            color = Color.White,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
    }
}
