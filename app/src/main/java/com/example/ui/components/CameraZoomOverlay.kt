package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.screens.formatZoomLabel
import com.example.ui.theme.ScannerHudSurface
import com.example.ui.theme.ScannerLaserCyan
import com.example.ui.theme.ScannerLevelGreen
import kotlin.math.abs
import kotlin.math.ln

/**
 * Safely computes the next camera zoom ratio after applying a pinch [gestureZoom] multiplier,
 * clamped to the hardware [minZoom]..[maxZoom] range.
 */
fun clampPinchZoomRatio(
    currentRatio: Float,
    gestureZoom: Float,
    minZoom: Float,
    maxZoom: Float
): Float {
    val safeMin = if (minZoom.isFinite()) minZoom.coerceIn(0.4f, 1.0f) else 1.0f
    val safeMax = if (maxZoom.isFinite()) maxZoom.coerceAtLeast(safeMin) else safeMin
    val safeCurrent = if (currentRatio.isFinite()) currentRatio.coerceIn(safeMin, safeMax) else 1.0f
    val safeFactor = if (gestureZoom.isFinite() && gestureZoom > 0.05f) gestureZoom else 1.0f
    return (safeCurrent * safeFactor).coerceIn(safeMin, safeMax)
}

/**
 * Detects whether a continuous zoom change from [previousRatio] to [nextRatio] crossed a
 * notable lens detent stop in [stops]. Returns the crossed stop value for subtle haptic feedback.
 */
fun detectZoomDetentCrossed(
    previousRatio: Float,
    nextRatio: Float,
    stops: List<Float>,
    epsilon: Float = 0.015f
): Float? {
    if (!previousRatio.isFinite() || !nextRatio.isFinite() || stops.isEmpty()) return null
    if (abs(nextRatio - previousRatio) < 0.002f) return null
    val movingUp = nextRatio > previousRatio
    return stops.firstOrNull { stop ->
        if (movingUp) {
            previousRatio < stop - epsilon && nextRatio >= stop - epsilon
        } else {
            previousRatio > stop + epsilon && nextRatio <= stop + epsilon
        }
    }
}

/**
 * Returns true when the user actively pinches against the hardware min or max zoom limit.
 */
fun shouldTriggerBoundaryHaptic(
    previousRatio: Float,
    rawNextRatio: Float,
    minZoom: Float,
    maxZoom: Float
): Boolean {
    if (!previousRatio.isFinite() || !rawNextRatio.isFinite()) return false
    val safeMin = minZoom.coerceIn(0.4f, 1.0f)
    val safeMax = maxZoom.coerceAtLeast(safeMin)
    val hitMin = previousRatio > safeMin + 0.015f && rawNextRatio <= safeMin
    val hitMax = previousRatio < safeMax - 0.015f && rawNextRatio >= safeMax
    return hitMin || hitMax
}

/**
 * Maps a zoom ratio onto 0f..1f using a perceptual logarithmic scale so ultra-wide (0.5x),
 * standard (1.0x), and telephoto (2.0x/4.0x) stops feel evenly spaced.
 */
fun zoomProgressFraction(
    ratio: Float,
    minZoom: Float,
    maxZoom: Float
): Float {
    val safeMin = if (minZoom.isFinite()) minZoom.coerceIn(0.4f, 1.0f) else 1.0f
    val safeMax = if (maxZoom.isFinite()) maxZoom.coerceAtLeast(safeMin) else safeMin
    if (safeMax - safeMin < 0.02f) return 0f
    val clamped = if (ratio.isFinite()) ratio.coerceIn(safeMin, safeMax) else safeMin
    val denom = ln((safeMax / safeMin).toDouble())
    if (denom <= 1e-5) return 0f
    return (ln((clamped / safeMin).toDouble()) / denom).toFloat().coerceIn(0f, 1f)
}

/**
 * Resolves the smooth double-tap zoom toggle target for quick close-up document framing:
 * toggles between standard 1.0x and close-up 2.0x (clamped to hardware maximum).
 */
fun resolveDoubleTapZoomTarget(
    currentRatio: Float,
    minZoom: Float,
    maxZoom: Float
): Float {
    val safeMin = if (minZoom.isFinite()) minZoom.coerceIn(0.4f, 1.0f) else 1.0f
    val safeMax = if (maxZoom.isFinite()) maxZoom.coerceAtLeast(1.0f) else 1.0f
    val closeUpTarget = 2.0f.coerceIn(safeMin, safeMax)
    if (closeUpTarget <= 1.15f) return safeMax
    return if (currentRatio >= 1.45f) 1.0f.coerceIn(safeMin, safeMax) else closeUpTarget
}

/**
 * Smoothly animated viewfinder zoom HUD featuring a logarithmic ruler, hardware stop markers,
 * pulsing numeric badge, close-up framing cue, and quick tappable zoom stop pills.
 */
@Composable
fun CameraZoomHudOverlay(
    visible: Boolean,
    zoomRatio: Float,
    minZoomRatio: Float,
    maxZoomRatio: Float,
    zoomStops: List<Float>,
    isPinching: Boolean,
    detentPulseActive: Boolean,
    onSelectZoomStop: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val badgeScale by animateFloatAsState(
        targetValue = when {
            detentPulseActive -> 1.14f
            isPinching -> 1.06f
            else -> 1.0f
        },
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "cameraZoomBadgeScale"
    )
    val markerFraction = zoomProgressFraction(zoomRatio, minZoomRatio, maxZoomRatio)
    val isCloseUp = zoomRatio >= 1.75f

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(150)) +
            slideInVertically(initialOffsetY = { it / 3 }, animationSpec = spring(stiffness = Spring.StiffnessMediumLow)) +
            scaleIn(initialScale = 0.92f, animationSpec = spring(stiffness = Spring.StiffnessMediumLow)),
        exit = fadeOut(tween(220)) +
            slideOutVertically(targetOffsetY = { it / 4 }, animationSpec = tween(200)) +
            scaleOut(targetScale = 0.94f, animationSpec = tween(180)),
        modifier = modifier
    ) {
        Surface(
            color = ScannerHudSurface.copy(alpha = 0.90f),
            border = BorderStroke(
                width = 1.dp,
                color = if (isCloseUp || detentPulseActive) {
                    ScannerLaserCyan.copy(alpha = 0.80f)
                } else {
                    Color.White.copy(alpha = 0.22f)
                }
            ),
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier
                .widthIn(min = 216.dp, max = 320.dp)
                .testTag("camera_zoom_hud_overlay")
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        modifier = Modifier.graphicsLayer {
                            scaleX = badgeScale
                            scaleY = badgeScale
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ZoomIn,
                            contentDescription = "Yakınlaştırma oranı",
                            tint = if (isCloseUp) ScannerLevelGreen else ScannerLaserCyan,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = formatZoomLabel(zoomRatio),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            modifier = Modifier.testTag("camera_zoom_hud_value")
                        )
                    }
                    Text(
                        text = when {
                            isCloseUp -> "Yakın Çekim"
                            zoomRatio < 0.95f -> "Geniş Açı"
                            else -> "İki parmakla yakınlaştır"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isCloseUp) ScannerLevelGreen else Color.White.copy(alpha = 0.72f),
                        fontWeight = if (isCloseUp) FontWeight.SemiBold else FontWeight.Normal
                    )
                }

                // Logarithmic zoom ruler with lens detent ticks
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(18.dp)
                ) {
                    val trackY = size.height * 0.5f
                    val trackStart = 8.dp.toPx()
                    val trackEnd = size.width - 8.dp.toPx()
                    val trackW = (trackEnd - trackStart).coerceAtLeast(1f)

                    drawLine(
                        color = Color.White.copy(alpha = 0.26f),
                        start = Offset(trackStart, trackY),
                        end = Offset(trackEnd, trackY),
                        strokeWidth = 3.dp.toPx(),
                        cap = StrokeCap.Round
                    )

                    val activeX = trackStart + trackW * markerFraction
                    drawLine(
                        color = if (isCloseUp) ScannerLevelGreen else ScannerLaserCyan,
                        start = Offset(trackStart, trackY),
                        end = Offset(activeX, trackY),
                        strokeWidth = 3.dp.toPx(),
                        cap = StrokeCap.Round
                    )

                    // Tick markers for hardware stops
                    zoomStops.forEach { stop ->
                        val frac = zoomProgressFraction(stop, minZoomRatio, maxZoomRatio)
                        val tickX = trackStart + trackW * frac
                        val nearStop = abs(stop - zoomRatio) < 0.12f
                        drawLine(
                            color = if (nearStop) ScannerLaserCyan else Color.White.copy(alpha = 0.55f),
                            start = Offset(tickX, trackY - 5.dp.toPx()),
                            end = Offset(tickX, trackY + 5.dp.toPx()),
                            strokeWidth = if (nearStop) 2.5.dp.toPx() else 1.5.dp.toPx(),
                            cap = StrokeCap.Round
                        )
                    }

                    // Active animated thumb indicator
                    drawCircle(
                        color = Color.Black.copy(alpha = 0.5f),
                        radius = if (isPinching) 8.dp.toPx() else 7.dp.toPx(),
                        center = Offset(activeX, trackY)
                    )
                    drawCircle(
                        color = if (detentPulseActive) ScannerLevelGreen else Color.White,
                        radius = if (isPinching) 6.dp.toPx() else 5.dp.toPx(),
                        center = Offset(activeX, trackY)
                    )
                }

                // Tappable quick zoom stop pills (min 48.dp touch target)
                if (zoomStops.size > 1) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        zoomStops.forEach { stop ->
                            val isSelected = abs(stop - zoomRatio) < 0.12f
                            Surface(
                                onClick = { onSelectZoomStop(stop) },
                                color = if (isSelected) {
                                    ScannerLaserCyan.copy(alpha = 0.24f)
                                } else {
                                    Color.White.copy(alpha = 0.08f)
                                },
                                border = BorderStroke(
                                    1.dp,
                                    if (isSelected) ScannerLaserCyan else Color.White.copy(alpha = 0.18f)
                                ),
                                shape = RoundedCornerShape(999.dp),
                                modifier = Modifier
                                    .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                    .testTag("camera_zoom_stop_${formatZoomLabel(stop).replace('.', '_')}")
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                ) {
                                    Text(
                                        text = formatZoomLabel(stop),
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (isSelected) ScannerLaserCyan else Color.White.copy(alpha = 0.88f)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
