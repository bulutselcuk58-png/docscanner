package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateValueAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateCentroid
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.material.icons.rounded.ZoomOut
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import java.util.Locale
import kotlin.math.abs

@Immutable
data class ZoomTransformState(
    val scale: Float = 1f,
    val offsetX: Float = 0f,
    val offsetY: Float = 0f
)

/**
 * Clamps horizontal and vertical pan offsets so a zoomed document stays within its viewport bounds.
 */
fun clampZoomOffset(
    offsetX: Float,
    offsetY: Float,
    scale: Float,
    viewportWidth: Float,
    viewportHeight: Float
): Pair<Float, Float> {
    if (scale <= 1.001f || viewportWidth <= 0f || viewportHeight <= 0f) {
        return 0f to 0f
    }
    val maxX = (viewportWidth * (scale - 1f)) / 2f
    val maxY = (viewportHeight * (scale - 1f)) / 2f
    return offsetX.coerceIn(-maxX, maxX) to offsetY.coerceIn(-maxY, maxY)
}

/**
 * Computes the next focal-point transform for multi-touch pinch-to-zoom and drag gestures.
 * Keeps the content point under [centroidX]/[centroidY] anchored while clamping scale & bounds.
 */
fun computePinchZoomTransform(
    current: ZoomTransformState,
    zoomChange: Float,
    panChangeX: Float,
    panChangeY: Float,
    centroidX: Float,
    centroidY: Float,
    viewportWidth: Float,
    viewportHeight: Float,
    minScale: Float = 1f,
    maxScale: Float = 5f
): ZoomTransformState {
    val safeZoom = if (zoomChange.isFinite() && zoomChange > 0f) zoomChange else 1f
    val newScale = (current.scale * safeZoom).coerceIn(minScale, maxScale)
    if (newScale <= 1.001f) {
        return ZoomTransformState(scale = 1f, offsetX = 0f, offsetY = 0f)
    }

    val safeW = viewportWidth.coerceAtLeast(1f)
    val safeH = viewportHeight.coerceAtLeast(1f)
    val relCentroidX = centroidX - safeW / 2f
    val relCentroidY = centroidY - safeH / 2f
    val effectiveZoom = if (current.scale > 0.001f) newScale / current.scale else 1f

    val rawX = (current.offsetX - relCentroidX) * effectiveZoom + relCentroidX + panChangeX
    val rawY = (current.offsetY - relCentroidY) * effectiveZoom + relCentroidY + panChangeY
    val (clampedX, clampedY) = clampZoomOffset(rawX, rawY, newScale, safeW, safeH)
    return ZoomTransformState(scale = newScale, offsetX = clampedX, offsetY = clampedY)
}

/**
 * Toggles zoom on double-tap: zooms smoothly around the tapped fine-print focal point,
 * or resets cleanly back to 1.0x when already zoomed in.
 */
fun computeDoubleTapZoomTransform(
    current: ZoomTransformState,
    tapX: Float,
    tapY: Float,
    viewportWidth: Float,
    viewportHeight: Float,
    doubleTapScale: Float = 2.6f,
    maxScale: Float = 5f,
    resetThreshold: Float = 1.08f
): ZoomTransformState {
    if (current.scale > resetThreshold) {
        return ZoomTransformState(scale = 1f, offsetX = 0f, offsetY = 0f)
    }
    val targetScale = doubleTapScale.coerceIn(1f, maxScale)
    val safeW = viewportWidth.coerceAtLeast(1f)
    val safeH = viewportHeight.coerceAtLeast(1f)
    val relTapX = tapX - safeW / 2f
    val relTapY = tapY - safeH / 2f
    val effectiveZoom = if (current.scale > 0.001f) targetScale / current.scale else targetScale

    val rawX = (current.offsetX - relTapX) * effectiveZoom + relTapX
    val rawY = (current.offsetY - relTapY) * effectiveZoom + relTapY
    val (clampedX, clampedY) = clampZoomOffset(rawX, rawY, targetScale, safeW, safeH)
    return ZoomTransformState(scale = targetScale, offsetX = clampedX, offsetY = clampedY)
}

/**
 * Computes an explicit zoom-level change (e.g. from + / - buttons) while preserving focal center.
 */
fun computeStepZoomTransform(
    current: ZoomTransformState,
    targetScale: Float,
    viewportWidth: Float,
    viewportHeight: Float,
    minScale: Float = 1f,
    maxScale: Float = 5f
): ZoomTransformState {
    val clampedScale = targetScale.coerceIn(minScale, maxScale)
    if (clampedScale <= 1.001f) {
        return ZoomTransformState(scale = 1f, offsetX = 0f, offsetY = 0f)
    }
    val ratio = if (current.scale > 0.001f) clampedScale / current.scale else 1f
    val (clampedX, clampedY) = clampZoomOffset(
        offsetX = current.offsetX * ratio,
        offsetY = current.offsetY * ratio,
        scale = clampedScale,
        viewportWidth = viewportWidth,
        viewportHeight = viewportHeight
    )
    return ZoomTransformState(scale = clampedScale, offsetX = clampedX, offsetY = clampedY)
}

/**
 * Scales a touch hit radius inversely by the active zoom level so corner/handle grabs inside a
 * zoomed document keep consistent screen-space precision without swallowing adjacent handles.
 */
fun computeScaledHitRadius(
    baseHitRadiusPx: Float,
    zoomScale: Float,
    minScale: Float = 1f,
    maxScale: Float = 6f
): Float {
    val safeBase = baseHitRadiusPx.coerceAtLeast(8f)
    val safeScale = if (zoomScale.isFinite()) zoomScale.coerceIn(minScale, maxScale) else 1f
    return safeBase / safeScale
}

/**
 * Smooth multi-touch pinch-to-zoom, focal double-tap, and bounded pan container for inspecting
 * fine print across document previews, full-screen galleries, and reader views.
 *
 * When at 1.0x scale, single-finger drags pass through cleanly to parent pagers or scroll containers.
 */
@Composable
fun ZoomableDocumentContainer(
    modifier: Modifier = Modifier,
    minScale: Float = 1f,
    maxScale: Float = 5f,
    doubleTapScale: Float = 2.6f,
    resetKey: Any? = Unit,
    enablePinch: Boolean = true,
    enableDoubleTap: Boolean = true,
    enableSingleFingerPan: Boolean = true,
    fillViewport: Boolean = true,
    showZoomControlsOverlay: Boolean = true,
    showIdleFinePrintChip: Boolean = true,
    controlsPadding: PaddingValues = PaddingValues(10.dp),
    testTagPrefix: String = "doc_zoom",
    onScaleChange: (Float) -> Unit = {},
    onSingleTap: (() -> Unit)? = null,
    onLongPress: ((Offset) -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val haptic = LocalHapticFeedback.current
    var targetTransform by remember(resetKey) { mutableStateOf(ZoomTransformState()) }
    var isActivelyGesturing by remember(resetKey) { mutableStateOf(false) }
    var containerSize by remember { mutableStateOf(IntSize.Zero) }
    val latestEnableSingleFingerPan by rememberUpdatedState(enableSingleFingerPan)
    val latestOnLongPress by rememberUpdatedState(onLongPress)

    LaunchedEffect(targetTransform.scale, resetKey) {
        onScaleChange(targetTransform.scale)
    }

    val animatedScale by animateFloatAsState(
        targetValue = targetTransform.scale,
        animationSpec = if (isActivelyGesturing) {
            snap()
        } else {
            spring(
                dampingRatio = Spring.DampingRatioNoBouncy,
                stiffness = Spring.StiffnessMediumLow
            )
        },
        label = "docZoomScale"
    )
    val animatedOffset by animateValueAsState(
        targetValue = Offset(targetTransform.offsetX, targetTransform.offsetY),
        typeConverter = Offset.VectorConverter,
        animationSpec = if (isActivelyGesturing) {
            snap()
        } else {
            spring(
                dampingRatio = Spring.DampingRatioNoBouncy,
                stiffness = Spring.StiffnessMediumLow
            )
        },
        label = "docZoomOffset"
    )

    val isZoomed = targetTransform.scale > 1.05f

    val tapModifier = if (enableDoubleTap || onSingleTap != null || onLongPress != null) {
        Modifier.pointerInput(resetKey, enableDoubleTap, onSingleTap, onLongPress != null, containerSize) {
            detectTapGestures(
                onTap = onSingleTap?.let { handler -> { handler() } },
                onLongPress = if (onLongPress != null) {
                    { pressOffset ->
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        val mappedOffset = if (targetTransform.scale > 1.001f && containerSize.width > 0 && containerSize.height > 0) {
                            val halfW = containerSize.width / 2f
                            val halfH = containerSize.height / 2f
                            Offset(
                                x = (pressOffset.x - halfW - targetTransform.offsetX) / targetTransform.scale + halfW,
                                y = (pressOffset.y - halfH - targetTransform.offsetY) / targetTransform.scale + halfH
                            )
                        } else {
                            pressOffset
                        }
                        latestOnLongPress?.invoke(mappedOffset)
                    }
                } else {
                    null
                },
                onDoubleTap = if (enableDoubleTap) {
                    { tapOffset ->
                        isActivelyGesturing = false
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        targetTransform = computeDoubleTapZoomTransform(
                            current = targetTransform,
                            tapX = tapOffset.x,
                            tapY = tapOffset.y,
                            viewportWidth = containerSize.width.toFloat(),
                            viewportHeight = containerSize.height.toFloat(),
                            doubleTapScale = doubleTapScale,
                            maxScale = maxScale
                        )
                    }
                } else {
                    null
                }
            )
        }
    } else {
        Modifier
    }

    val gestureModifier = if (enablePinch) {
        Modifier.pointerInput(resetKey, minScale, maxScale, containerSize) {
            awaitEachGesture {
                awaitFirstDown(requireUnconsumed = false)
                var didTransform = false
                do {
                    val event = awaitPointerEvent()
                    if (event.changes.any { it.isConsumed }) break
                    val pointerCount = event.changes.count { it.pressed }
                    val zoomChange = event.calculateZoom()
                    val panChange = event.calculatePan()
                    val isMultiTouchPinch = pointerCount >= 2 || abs(zoomChange - 1f) > 0.008f
                    val isZoomedPan = latestEnableSingleFingerPan && targetTransform.scale > 1.03f && pointerCount >= 1 &&
                        (abs(panChange.x) > 0.25f || abs(panChange.y) > 0.25f)

                    if (isMultiTouchPinch || isZoomedPan) {
                        didTransform = true
                        isActivelyGesturing = true
                        val centroid = event.calculateCentroid(useCurrent = false)
                        val cx = if (centroid != Offset.Unspecified) centroid.x else containerSize.width / 2f
                        val cy = if (centroid != Offset.Unspecified) centroid.y else containerSize.height / 2f
                        targetTransform = computePinchZoomTransform(
                            current = targetTransform,
                            zoomChange = if (isMultiTouchPinch) zoomChange else 1f,
                            panChangeX = panChange.x,
                            panChangeY = panChange.y,
                            centroidX = cx,
                            centroidY = cy,
                            viewportWidth = containerSize.width.toFloat(),
                            viewportHeight = containerSize.height.toFloat(),
                            minScale = minScale,
                            maxScale = maxScale
                        )
                        event.changes.forEach { change ->
                            if (change.positionChanged()) change.consume()
                        }
                    }
                } while (event.changes.any { it.pressed })

                if (didTransform) {
                    isActivelyGesturing = false
                    if (targetTransform.scale <= 1.06f) {
                        targetTransform = ZoomTransformState()
                    }
                }
            }
        }
    } else {
        Modifier
    }

    Box(
        modifier = modifier
            .clipToBounds()
            .onSizeChanged { containerSize = it }
            .then(tapModifier)
            .then(gestureModifier),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .then(if (fillViewport) Modifier.fillMaxSize() else Modifier)
                .graphicsLayer {
                    scaleX = animatedScale
                    scaleY = animatedScale
                    translationX = animatedOffset.x
                    translationY = animatedOffset.y
                },
            contentAlignment = Alignment.Center,
            content = content
        )

        if (showZoomControlsOverlay) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(controlsPadding)
            ) {
                AnimatedVisibility(
                    visible = isZoomed,
                    enter = fadeIn(),
                    exit = fadeOut()
                ) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = Color.Black.copy(alpha = 0.72f),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.2f)),
                        modifier = Modifier.testTag("${testTagPrefix}_active_pill")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                            modifier = Modifier.padding(start = 4.dp, end = 6.dp)
                        ) {
                            IconButton(
                                onClick = {
                                    isActivelyGesturing = false
                                    targetTransform = computeStepZoomTransform(
                                        current = targetTransform,
                                        targetScale = (targetTransform.scale - 0.75f).coerceAtLeast(1f),
                                        viewportWidth = containerSize.width.toFloat(),
                                        viewportHeight = containerSize.height.toFloat(),
                                        minScale = minScale,
                                        maxScale = maxScale
                                    )
                                },
                                modifier = Modifier.testTag("${testTagPrefix}_zoom_out")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ZoomOut,
                                    contentDescription = "Uzaklaştır",
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Text(
                                text = "${String.format(Locale.US, "%.1f", animatedScale)}x",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                            IconButton(
                                onClick = {
                                    isActivelyGesturing = false
                                    targetTransform = computeStepZoomTransform(
                                        current = targetTransform,
                                        targetScale = (targetTransform.scale + 0.75f).coerceAtMost(maxScale),
                                        viewportWidth = containerSize.width.toFloat(),
                                        viewportHeight = containerSize.height.toFloat(),
                                        minScale = minScale,
                                        maxScale = maxScale
                                    )
                                },
                                modifier = Modifier.testTag("${testTagPrefix}_zoom_in")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ZoomIn,
                                    contentDescription = "Yakınlaştır",
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Surface(
                                onClick = {
                                    isActivelyGesturing = false
                                    targetTransform = ZoomTransformState()
                                },
                                shape = RoundedCornerShape(999.dp),
                                color = Color.White.copy(alpha = 0.16f),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("${testTagPrefix}_reset")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.RestartAlt,
                                        contentDescription = "Yakınlaştırmayı sıfırla",
                                        tint = Color.White,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = "Sıfırla",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }
                    }
                }

                AnimatedVisibility(
                    visible = showIdleFinePrintChip && !isZoomed,
                    enter = fadeIn(),
                    exit = fadeOut()
                ) {
                    Surface(
                        onClick = {
                            isActivelyGesturing = false
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            targetTransform = computeStepZoomTransform(
                                current = targetTransform,
                                targetScale = doubleTapScale,
                                viewportWidth = containerSize.width.toFloat(),
                                viewportHeight = containerSize.height.toFloat(),
                                minScale = minScale,
                                maxScale = maxScale
                            )
                        },
                        shape = RoundedCornerShape(999.dp),
                        color = Color.Black.copy(alpha = 0.62f),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.18f)),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("${testTagPrefix}_fine_print_chip")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ZoomIn,
                                contentDescription = "İnce yazıyı yakınlaştır",
                                tint = Color.White,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = "İnce Yazı",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
        }
    }
}
