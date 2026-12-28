package com.example.ui.components

import android.view.Surface
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.scanner.CameraGridGuide
import com.example.ui.theme.ScannerHudSurface
import com.example.ui.theme.ScannerLaserCyan
import com.example.ui.theme.ScannerLevelGreen
import com.example.ui.theme.ScannerWarningAmber
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sqrt

const val TOP_DOWN_LEVEL_TOLERANCE_DEGREES = 2.5f
const val TOP_DOWN_NEAR_LEVEL_DEGREES = 6.0f
const val TOP_DOWN_BUBBLE_MAX_DEGREES = 18.0f
private const val TOP_DOWN_MIN_Z_GRAVITY = 2.5f

data class TopDownTiltState(
    val rollDegrees: Float = 0f,
    val pitchDegrees: Float = 0f,
    val totalTiltDegrees: Float = 0f,
    val isTopDownOrientation: Boolean = true,
    val isLevel: Boolean = true,
    val isAlmostLevel: Boolean = true,
    val bubbleOffsetX: Float = 0f,
    val bubbleOffsetY: Float = 0f
)

/**
 * Remaps raw accelerometer coordinates into display-oriented coordinates using [Surface] rotation
 * so the 2-axis spirit bubble moves accurately in both portrait and landscape orientations.
 */
fun remapAccelerometerToDisplay(
    ax: Float,
    ay: Float,
    az: Float,
    displayRotation: Int
): Triple<Float, Float, Float> = when (displayRotation) {
    Surface.ROTATION_90 -> Triple(-ay, ax, az)
    Surface.ROTATION_180 -> Triple(-ax, -ay, az)
    Surface.ROTATION_270 -> Triple(ay, -ax, az)
    else -> Triple(ax, ay, az)
}

/**
 * Computes 2-axis top-down tilt angles and radially clamped spirit-bubble offsets (-1..1).
 * When the device is held flat above a document (az > [TOP_DOWN_MIN_Z_GRAVITY]), both roll and
 * pitch must stay within [levelToleranceDeg] to register as flat top-down level.
 */
fun computeTopDownTiltState(
    ax: Float,
    ay: Float,
    az: Float,
    displayRotation: Int = Surface.ROTATION_0,
    levelToleranceDeg: Float = TOP_DOWN_LEVEL_TOLERANCE_DEGREES,
    maxAngleDeg: Float = TOP_DOWN_BUBBLE_MAX_DEGREES
): TopDownTiltState {
    if (!ax.isFinite() || !ay.isFinite() || !az.isFinite()) {
        return TopDownTiltState()
    }
    val (rx, ry, rz) = remapAccelerometerToDisplay(ax, ay, az, displayRotation)
    val rollRad = atan2(-rx.toDouble(), sqrt((ry * ry + rz * rz).toDouble()))
    val pitchRad = atan2(-ry.toDouble(), sqrt((rx * rx + rz * rz).toDouble()))
    val rollDeg = Math.toDegrees(rollRad).toFloat().coerceIn(-45f, 45f)
    val pitchDeg = Math.toDegrees(pitchRad).toFloat().coerceIn(-45f, 45f)

    val planarMag = hypot(rx, ry)
    val totalTiltDeg = Math.toDegrees(
        atan2(planarMag.toDouble(), rz.coerceAtLeast(0.001f).toDouble())
    ).toFloat().coerceIn(0f, 90f)
    val isTopDown = rz > TOP_DOWN_MIN_Z_GRAVITY
    val isLevel = isTopDown && abs(rollDeg) <= levelToleranceDeg && abs(pitchDeg) <= levelToleranceDeg
    val isAlmostLevel = isTopDown && totalTiltDeg <= TOP_DOWN_NEAR_LEVEL_DEGREES

    // Physical spirit-bubble direction: bubble floats toward the higher edge of the device
    val safeMax = maxAngleDeg.coerceAtLeast(4f)
    val rawBubbleX = (Math.toDegrees(atan2(rx.toDouble(), sqrt((ry * ry + rz * rz).toDouble()))).toFloat() / safeMax)
    val rawBubbleY = (-Math.toDegrees(atan2(ry.toDouble(), sqrt((rx * rx + rz * rz).toDouble()))).toFloat() / safeMax)
    val dist = hypot(rawBubbleX, rawBubbleY)
    val (clampedX, clampedY) = if (dist > 1f && dist.isFinite()) {
        (rawBubbleX / dist) to (rawBubbleY / dist)
    } else {
        rawBubbleX.coerceIn(-1f, 1f) to rawBubbleY.coerceIn(-1f, 1f)
    }

    return TopDownTiltState(
        rollDegrees = rollDeg,
        pitchDegrees = pitchDeg,
        totalTiltDegrees = totalTiltDeg,
        isTopDownOrientation = isTopDown,
        isLevel = isLevel,
        isAlmostLevel = isAlmostLevel,
        bubbleOffsetX = clampedX,
        bubbleOffsetY = clampedY
    )
}

/**
 * Circular 2-axis bull's-eye spirit-bubble overlay engineered for flat top-down document captures.
 */
@Composable
fun TopDownSpiritBubbleOverlay(
    tiltState: TopDownTiltState,
    modifier: Modifier = Modifier
) {
    val animBubbleX by animateFloatAsState(
        targetValue = tiltState.bubbleOffsetX,
        animationSpec = spring(stiffness = 280f, dampingRatio = 0.78f),
        label = "spiritBubbleX"
    )
    val animBubbleY by animateFloatAsState(
        targetValue = tiltState.bubbleOffsetY,
        animationSpec = spring(stiffness = 280f, dampingRatio = 0.78f),
        label = "spiritBubbleY"
    )
    val levelColor by animateColorAsState(
        targetValue = when {
            tiltState.isLevel -> ScannerLevelGreen
            tiltState.isAlmostLevel -> ScannerLaserCyan
            else -> ScannerWarningAmber
        },
        animationSpec = tween(durationMillis = 180),
        label = "spiritLevelRingColor"
    )

    Column(
        modifier = modifier.testTag("camera_spirit_bubble_overlay"),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Canvas(modifier = Modifier.size(92.dp)) {
            val radius = size.minDimension * 0.5f - 4.dp.toPx()
            val center = Offset(size.width * 0.5f, size.height * 0.5f)
            val targetRadius = radius * 0.30f
            val midRadius = radius * 0.65f

            // Translucent dark glass vial backdrop
            drawCircle(
                color = ScannerHudSurface.copy(alpha = 0.62f),
                radius = radius,
                center = center
            )

            // Outer calibrated bezel
            drawCircle(
                color = levelColor.copy(alpha = if (tiltState.isLevel) 0.92f else 0.58f),
                radius = radius,
                center = center,
                style = Stroke(width = if (tiltState.isLevel) 2.2.dp.toPx() else 1.4.dp.toPx())
            )

            // Mid-range degree ring
            drawCircle(
                color = Color.White.copy(alpha = 0.18f),
                radius = midRadius,
                center = center,
                style = Stroke(width = 1.dp.toPx())
            )

            // Orthogonal alignment crosshairs
            val crossColor = levelColor.copy(alpha = if (tiltState.isLevel) 0.85f else 0.42f)
            drawLine(
                color = crossColor,
                start = Offset(center.x - radius + 4.dp.toPx(), center.y),
                end = Offset(center.x - targetRadius - 2.dp.toPx(), center.y),
                strokeWidth = 1.2.dp.toPx(),
                cap = StrokeCap.Round
            )
            drawLine(
                color = crossColor,
                start = Offset(center.x + targetRadius + 2.dp.toPx(), center.y),
                end = Offset(center.x + radius - 4.dp.toPx(), center.y),
                strokeWidth = 1.2.dp.toPx(),
                cap = StrokeCap.Round
            )
            drawLine(
                color = crossColor,
                start = Offset(center.x, center.y - radius + 4.dp.toPx()),
                end = Offset(center.x, center.y - targetRadius - 2.dp.toPx()),
                strokeWidth = 1.2.dp.toPx(),
                cap = StrokeCap.Round
            )
            drawLine(
                color = crossColor,
                start = Offset(center.x, center.y + targetRadius + 2.dp.toPx()),
                end = Offset(center.x, center.y + radius - 4.dp.toPx()),
                strokeWidth = 1.2.dp.toPx(),
                cap = StrokeCap.Round
            )

            // Center bull's-eye target ring (highlights when locked flat top-down)
            if (tiltState.isLevel) {
                drawCircle(
                    color = ScannerLevelGreen.copy(alpha = 0.22f),
                    radius = targetRadius,
                    center = center
                )
            }
            drawCircle(
                color = levelColor.copy(alpha = if (tiltState.isLevel) 0.96f else 0.72f),
                radius = targetRadius,
                center = center,
                style = Stroke(width = if (tiltState.isLevel) 2.dp.toPx() else 1.3.dp.toPx())
            )

            // Moving 2-axis spirit bubble inside the calibrated vial travel
            val bubbleRadius = 9.dp.toPx()
            val maxTravel = (radius - bubbleRadius - 2.dp.toPx()).coerceAtLeast(8f)
            val bubbleCenter = Offset(
                x = center.x + animBubbleX * maxTravel,
                y = center.y + animBubbleY * maxTravel
            )

            // Soft outer halo
            drawCircle(
                color = levelColor.copy(alpha = 0.28f),
                radius = bubbleRadius + 3.dp.toPx(),
                center = bubbleCenter
            )
            // Luminous liquid-glass bubble body
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.95f),
                        levelColor.copy(alpha = 0.92f),
                        levelColor.copy(alpha = 0.68f)
                    ),
                    center = Offset(
                        bubbleCenter.x - bubbleRadius * 0.28f,
                        bubbleCenter.y - bubbleRadius * 0.28f
                    ),
                    radius = bubbleRadius * 1.4f
                ),
                radius = bubbleRadius,
                center = bubbleCenter
            )
            drawCircle(
                color = Color.White.copy(alpha = 0.85f),
                radius = bubbleRadius,
                center = bubbleCenter,
                style = Stroke(width = 1.dp.toPx())
            )
        }

        Surface(
            color = ScannerHudSurface.copy(alpha = 0.82f),
            border = BorderStroke(1.dp, levelColor.copy(alpha = 0.68f)),
            shape = RoundedCornerShape(999.dp)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                val label = when {
                    !tiltState.isTopDownOrientation -> "Üstten paralel tutun"
                    tiltState.isLevel -> "Düz • 0°"
                    else -> "${tiltState.totalTiltDegrees.roundToInt()}° Eğik"
                }
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = levelColor,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
            }
        }
    }
}

/**
 * Draws the optional alignment grid ([CameraGridGuide]) within the fitted camera content bounds.
 * Perspective tilt reticle is rendered only when [showSpiritLevel] is enabled so both overlays
 * remain independently toggleable.
 */
fun DrawScope.drawViewfinderAlignmentGrid(
    gridGuide: CameraGridGuide,
    contentLeft: Float,
    contentTop: Float,
    contentWidth: Float,
    contentHeight: Float,
    visibilitySpec: GridOverlayVisibilitySpec,
    cornerSpec: AnimatedCornerFrameSpec,
    isLowLight: Boolean,
    rollDegrees: Float,
    pitchDegrees: Float,
    isLevel: Boolean,
    showSpiritLevel: Boolean
) {
    when (gridGuide) {
        CameraGridGuide.THIRDS -> {
            val lineColor = if (isLowLight) {
                visibilitySpec.guideAccentColor.copy(alpha = visibilitySpec.primaryLineAlpha)
            } else {
                Color.White.copy(alpha = visibilitySpec.primaryLineAlpha)
            }
            for (i in 1..2) {
                val x = contentLeft + contentWidth * i / 3f
                val y = contentTop + contentHeight * i / 3f
                drawLine(
                    color = lineColor,
                    start = Offset(x, contentTop),
                    end = Offset(x, contentTop + contentHeight),
                    strokeWidth = 1.dp.toPx()
                )
                drawLine(
                    color = lineColor,
                    start = Offset(contentLeft, y),
                    end = Offset(contentLeft + contentWidth, y),
                    strokeWidth = 1.dp.toPx()
                )
            }
            // Subtle center framing crosshair ticks for top-down centering
            val cx = contentLeft + contentWidth * 0.5f
            val cy = contentTop + contentHeight * 0.5f
            val tick = 9.dp.toPx()
            val centerColor = visibilitySpec.guideAccentColor.copy(alpha = visibilitySpec.crosshairAlpha * 0.65f)
            drawLine(centerColor, Offset(cx - tick, cy), Offset(cx + tick, cy), strokeWidth = 1.2.dp.toPx(), cap = StrokeCap.Round)
            drawLine(centerColor, Offset(cx, cy - tick), Offset(cx, cy + tick), strokeWidth = 1.2.dp.toPx(), cap = StrokeCap.Round)

            if (showSpiritLevel) {
                drawPerspectiveAlignmentReticle(
                    center = Offset(cx, cy),
                    rollDegrees = rollDegrees,
                    pitchDegrees = pitchDegrees,
                    isLevel = isLevel,
                    visibility = visibilitySpec
                )
            }
        }

        CameraGridGuide.PERSPECTIVE -> {
            val topBound = contentTop + contentHeight * 0.06f
            val bottomBound = contentTop + contentHeight * 0.94f
            val leftBound = contentLeft + contentWidth * 0.06f
            val rightBound = contentLeft + contentWidth * 0.94f
            val majorColor = visibilitySpec.guideAccentColor.copy(alpha = visibilitySpec.primaryLineAlpha)
            val minorColor = Color.White.copy(alpha = visibilitySpec.secondaryLineAlpha)
            val dash = PathEffect.dashPathEffect(floatArrayOf(12f, 10f))

            for (i in 0..4) {
                val frac = i / 4f
                val isCenterAxis = i == 2
                val lineColor = if (isCenterAxis) majorColor else minorColor
                val strokeW = if (isCenterAxis) 1.4.dp.toPx() else 1.dp.toPx()
                val effect = if (isCenterAxis) null else dash
                val gx = leftBound + (rightBound - leftBound) * frac
                val gy = topBound + (bottomBound - topBound) * frac
                drawLine(lineColor, Offset(gx, topBound), Offset(gx, bottomBound), strokeWidth = strokeW, pathEffect = effect)
                drawLine(lineColor, Offset(leftBound, gy), Offset(rightBound, gy), strokeWidth = strokeW, pathEffect = effect)
            }

            val diagLen = 18.dp.toPx()
            val diagColor = visibilitySpec.guideAccentColor.copy(alpha = visibilitySpec.crosshairAlpha)
            drawLine(diagColor, Offset(leftBound, topBound), Offset(leftBound + diagLen, topBound + diagLen), strokeWidth = 1.4.dp.toPx())
            drawLine(diagColor, Offset(rightBound, topBound), Offset(rightBound - diagLen, topBound + diagLen), strokeWidth = 1.4.dp.toPx())
            drawLine(diagColor, Offset(rightBound, bottomBound), Offset(rightBound - diagLen, bottomBound - diagLen), strokeWidth = 1.4.dp.toPx())
            drawLine(diagColor, Offset(leftBound, bottomBound), Offset(leftBound + diagLen, bottomBound - diagLen), strokeWidth = 1.4.dp.toPx())

            if (showSpiritLevel) {
                drawPerspectiveAlignmentReticle(
                    center = Offset((leftBound + rightBound) * 0.5f, (topBound + bottomBound) * 0.5f),
                    rollDegrees = rollDegrees,
                    pitchDegrees = pitchDegrees,
                    isLevel = isLevel,
                    visibility = visibilitySpec
                )
            }
        }

        CameraGridGuide.A4_FRAME -> {
            val frameW = (contentWidth * 0.88f).coerceAtMost((contentHeight * 0.88f) * 0.707f)
            val frameH = frameW / 0.707f
            val left = contentLeft + (contentWidth - frameW) / 2f
            val top = contentTop + (contentHeight - frameH) / 2f
            val a4Color = if (isLowLight || isLevel) {
                visibilitySpec.guideAccentColor.copy(alpha = 0.65f)
            } else {
                Color.White.copy(alpha = 0.48f)
            }
            drawRect(
                color = a4Color,
                topLeft = Offset(left, top),
                size = Size(frameW, frameH),
                style = Stroke(
                    width = if (isLowLight) 1.8.dp.toPx() else 1.5.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 10f))
                )
            )
            drawAnimatedCornerBrackets(
                corners = listOf(
                    Offset(left, top),
                    Offset(left + frameW, top),
                    Offset(left + frameW, top + frameH),
                    Offset(left, top + frameH)
                ),
                spec = cornerSpec,
                bracketColor = Color.White.copy(alpha = 0.9f),
                glowColor = visibilitySpec.guideAccentColor
            )
            if (showSpiritLevel) {
                drawPerspectiveAlignmentReticle(
                    center = Offset(contentLeft + contentWidth * 0.5f, contentTop + contentHeight * 0.5f),
                    rollDegrees = rollDegrees,
                    pitchDegrees = pitchDegrees,
                    isLevel = isLevel,
                    visibility = visibilitySpec
                )
            }
        }

        CameraGridGuide.NONE -> {
            // Even when grid lines are off, still render a subtle tilt horizon reticle if spirit level is active
            if (showSpiritLevel) {
                drawPerspectiveAlignmentReticle(
                    center = Offset(contentLeft + contentWidth * 0.5f, contentTop + contentHeight * 0.5f),
                    rollDegrees = rollDegrees,
                    pitchDegrees = pitchDegrees,
                    isLevel = isLevel,
                    visibility = visibilitySpec
                )
            }
        }
    }
}
