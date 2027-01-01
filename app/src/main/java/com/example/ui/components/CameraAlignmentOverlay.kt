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
import com.example.scanner.CameraGridColor
import com.example.scanner.CameraGridCustomization
import com.example.scanner.CameraGridGuide
import com.example.scanner.CameraGridLineStyle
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
 * Resolves the active base tint for alignment grid lines according to user preference
 * or automatic low-light / level feedback.
 */
fun resolveCameraGridBaseColor(
    colorMode: CameraGridColor,
    isLowLight: Boolean,
    isLevel: Boolean,
    defaultAccent: Color
): Color = when (colorMode) {
    CameraGridColor.AUTO -> when {
        isLevel -> ScannerLevelGreen
        isLowLight -> defaultAccent
        else -> Color.White
    }
    CameraGridColor.WHITE -> Color.White
    CameraGridColor.CYAN -> ScannerLaserCyan
    CameraGridColor.AMBER -> ScannerWarningAmber
    CameraGridColor.GREEN -> ScannerLevelGreen
}

/**
 * Draws the optional customizable alignment grid ([CameraGridGuide]) within the fitted camera content bounds.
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
    showSpiritLevel: Boolean,
    customization: CameraGridCustomization = CameraGridCustomization()
) {
    val safeConfig = customization.sanitized()
    val baseColor = resolveCameraGridBaseColor(
        colorMode = safeConfig.color,
        isLowLight = isLowLight,
        isLevel = isLevel,
        defaultAccent = visibilitySpec.guideAccentColor
    )
    val effectiveAlpha = safeConfig.opacity
    val primaryLineColor = baseColor.copy(alpha = effectiveAlpha)
    val shadowHaloColor = Color.Black.copy(alpha = (effectiveAlpha * 0.34f).coerceIn(0.08f, 0.38f))
    val primaryStrokePx = safeConfig.strokeWidthDp.dp.toPx()
    val haloStrokePx = primaryStrokePx + 1.4.dp.toPx()
    val linePathEffect = when (safeConfig.lineStyle) {
        CameraGridLineStyle.SOLID -> null
        CameraGridLineStyle.DASHED -> PathEffect.dashPathEffect(floatArrayOf(16f, 12f))
    }

    when (gridGuide) {
        CameraGridGuide.THIRDS -> {
            // Draw soft dark halo first so grid lines stay legible on bright white paper
            for (i in 1..2) {
                val x = contentLeft + contentWidth * i / 3f
                val y = contentTop + contentHeight * i / 3f
                drawLine(
                    color = shadowHaloColor,
                    start = Offset(x, contentTop),
                    end = Offset(x, contentTop + contentHeight),
                    strokeWidth = haloStrokePx,
                    pathEffect = linePathEffect
                )
                drawLine(
                    color = shadowHaloColor,
                    start = Offset(contentLeft, y),
                    end = Offset(contentLeft + contentWidth, y),
                    strokeWidth = haloStrokePx,
                    pathEffect = linePathEffect
                )
                drawLine(
                    color = primaryLineColor,
                    start = Offset(x, contentTop),
                    end = Offset(x, contentTop + contentHeight),
                    strokeWidth = primaryStrokePx,
                    pathEffect = linePathEffect
                )
                drawLine(
                    color = primaryLineColor,
                    start = Offset(contentLeft, y),
                    end = Offset(contentLeft + contentWidth, y),
                    strokeWidth = primaryStrokePx,
                    pathEffect = linePathEffect
                )
            }

            // Perimeter 1/3 & 2/3 alignment ticks to help keep page edges straight
            val edgeTickLen = 8.dp.toPx()
            val tickColor = baseColor.copy(alpha = (effectiveAlpha * 1.1f).coerceAtMost(1f))
            for (i in 1..2) {
                val x = contentLeft + contentWidth * i / 3f
                val y = contentTop + contentHeight * i / 3f
                drawLine(tickColor, Offset(x, contentTop), Offset(x, contentTop + edgeTickLen), strokeWidth = primaryStrokePx + 0.6.dp.toPx(), cap = StrokeCap.Round)
                drawLine(tickColor, Offset(x, contentTop + contentHeight - edgeTickLen), Offset(x, contentTop + contentHeight), strokeWidth = primaryStrokePx + 0.6.dp.toPx(), cap = StrokeCap.Round)
                drawLine(tickColor, Offset(contentLeft, y), Offset(contentLeft + edgeTickLen, y), strokeWidth = primaryStrokePx + 0.6.dp.toPx(), cap = StrokeCap.Round)
                drawLine(tickColor, Offset(contentLeft + contentWidth - edgeTickLen, y), Offset(contentLeft + contentWidth, y), strokeWidth = primaryStrokePx + 0.6.dp.toPx(), cap = StrokeCap.Round)
            }

            // Optional 3x3 intersection anchor dots
            if (safeConfig.showIntersectionDots) {
                val outerR = (safeConfig.strokeWidthDp + 2.4f).dp.toPx()
                val innerR = (safeConfig.strokeWidthDp + 1.0f).dp.toPx()
                for (ix in 1..2) {
                    for (iy in 1..2) {
                        val pt = Offset(
                            contentLeft + contentWidth * ix / 3f,
                            contentTop + contentHeight * iy / 3f
                        )
                        drawCircle(color = shadowHaloColor, radius = outerR, center = pt)
                        drawCircle(color = tickColor, radius = innerR, center = pt)
                    }
                }
            }

            val cx = contentLeft + contentWidth * 0.5f
            val cy = contentTop + contentHeight * 0.5f

            // Optional center framing crosshair + ring for centering documents
            if (safeConfig.showCenterCrosshair) {
                val tick = 11.dp.toPx()
                val crossStroke = (safeConfig.strokeWidthDp + 0.2f).dp.toPx()
                val crossColor = baseColor.copy(alpha = (effectiveAlpha * 0.95f).coerceAtLeast(0.4f))
                drawCircle(
                    color = shadowHaloColor,
                    radius = 15.dp.toPx(),
                    center = Offset(cx, cy),
                    style = Stroke(width = crossStroke + 1.dp.toPx())
                )
                drawCircle(
                    color = crossColor.copy(alpha = crossColor.alpha * 0.6f),
                    radius = 15.dp.toPx(),
                    center = Offset(cx, cy),
                    style = Stroke(width = crossStroke * 0.85f)
                )
                drawLine(shadowHaloColor, Offset(cx - tick, cy), Offset(cx + tick, cy), strokeWidth = crossStroke + 1.2.dp.toPx(), cap = StrokeCap.Round)
                drawLine(shadowHaloColor, Offset(cx, cy - tick), Offset(cx, cy + tick), strokeWidth = crossStroke + 1.2.dp.toPx(), cap = StrokeCap.Round)
                drawLine(crossColor, Offset(cx - tick, cy), Offset(cx + tick, cy), strokeWidth = crossStroke, cap = StrokeCap.Round)
                drawLine(crossColor, Offset(cx, cy - tick), Offset(cx, cy + tick), strokeWidth = crossStroke, cap = StrokeCap.Round)
            }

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
            val majorColor = primaryLineColor
            val minorColor = baseColor.copy(alpha = (effectiveAlpha * 0.62f).coerceIn(0.14f, 0.85f))
            val dash = PathEffect.dashPathEffect(floatArrayOf(12f, 10f))

            for (i in 0..4) {
                val frac = i / 4f
                val isCenterAxis = i == 2
                val lineColor = if (isCenterAxis) majorColor else minorColor
                val strokeW = if (isCenterAxis) primaryStrokePx + 0.4.dp.toPx() else primaryStrokePx
                val effect = if (isCenterAxis) linePathEffect else (linePathEffect ?: dash)
                val gx = leftBound + (rightBound - leftBound) * frac
                val gy = topBound + (bottomBound - topBound) * frac
                drawLine(shadowHaloColor, Offset(gx, topBound), Offset(gx, bottomBound), strokeWidth = strokeW + 1.dp.toPx(), pathEffect = effect)
                drawLine(shadowHaloColor, Offset(leftBound, gy), Offset(rightBound, gy), strokeWidth = strokeW + 1.dp.toPx(), pathEffect = effect)
                drawLine(lineColor, Offset(gx, topBound), Offset(gx, bottomBound), strokeWidth = strokeW, pathEffect = effect)
                drawLine(lineColor, Offset(leftBound, gy), Offset(rightBound, gy), strokeWidth = strokeW, pathEffect = effect)
            }

            val diagLen = 18.dp.toPx()
            val diagColor = baseColor.copy(alpha = (effectiveAlpha * 1.05f).coerceAtMost(1f))
            drawLine(diagColor, Offset(leftBound, topBound), Offset(leftBound + diagLen, topBound + diagLen), strokeWidth = primaryStrokePx + 0.3.dp.toPx())
            drawLine(diagColor, Offset(rightBound, topBound), Offset(rightBound - diagLen, topBound + diagLen), strokeWidth = primaryStrokePx + 0.3.dp.toPx())
            drawLine(diagColor, Offset(rightBound, bottomBound), Offset(rightBound - diagLen, bottomBound - diagLen), strokeWidth = primaryStrokePx + 0.3.dp.toPx())
            drawLine(diagColor, Offset(leftBound, bottomBound), Offset(leftBound + diagLen, bottomBound - diagLen), strokeWidth = primaryStrokePx + 0.3.dp.toPx())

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
            val frameEffect = linePathEffect ?: PathEffect.dashPathEffect(floatArrayOf(14f, 10f))
            drawRect(
                color = shadowHaloColor,
                topLeft = Offset(left, top),
                size = Size(frameW, frameH),
                style = Stroke(width = haloStrokePx, pathEffect = frameEffect)
            )
            drawRect(
                color = primaryLineColor,
                topLeft = Offset(left, top),
                size = Size(frameW, frameH),
                style = Stroke(width = primaryStrokePx + 0.3.dp.toPx(), pathEffect = frameEffect)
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
                glowColor = baseColor
            )
            if (safeConfig.showCenterCrosshair) {
                val cx = contentLeft + contentWidth * 0.5f
                val cy = contentTop + contentHeight * 0.5f
                val tick = 10.dp.toPx()
                drawLine(primaryLineColor, Offset(cx - tick, cy), Offset(cx + tick, cy), strokeWidth = primaryStrokePx, cap = StrokeCap.Round)
                drawLine(primaryLineColor, Offset(cx, cy - tick), Offset(cx, cy + tick), strokeWidth = primaryStrokePx, cap = StrokeCap.Round)
            }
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

