package com.example.ui.components

import android.graphics.Bitmap
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.AutoFixOff
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Draw
import androidx.compose.material.icons.rounded.PanTool
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.scanner.DocumentImageProcessor.EraserStroke
import com.example.scanner.DocumentImageProcessor.EraserStrokePoint
import com.example.ui.theme.CameraActiveYellow
import com.example.ui.theme.OnOpticalTealDark
import com.example.ui.theme.ScannerHudSurface
import com.example.ui.theme.ScannerLaserCyan
import java.util.Locale
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.roundToInt

const val TOUCH_UP_MIN_ZOOM = 1f
const val TOUCH_UP_MAX_ZOOM = 5f

/**
 * Clamps pan offsets so the zoomed document image remains anchored around the viewport center
 * without drifting completely off-screen.
 */
fun clampTouchUpPan(
    panX: Float,
    panY: Float,
    contentWidth: Float,
    contentHeight: Float,
    zoomScale: Float
): Pair<Float, Float> {
    val safeZoom = if (zoomScale.isFinite()) zoomScale.coerceIn(TOUCH_UP_MIN_ZOOM, TOUCH_UP_MAX_ZOOM) else 1f
    if (safeZoom <= 1.001f) return 0f to 0f
    val maxPanX = (contentWidth.coerceAtLeast(0f) * (safeZoom - 1f) * 0.5f)
    val maxPanY = (contentHeight.coerceAtLeast(0f) * (safeZoom - 1f) * 0.5f)
    val clampedX = if (panX.isFinite()) panX.coerceIn(-maxPanX, maxPanX) else 0f
    val clampedY = if (panY.isFinite()) panY.coerceIn(-maxPanY, maxPanY) else 0f
    return clampedX to clampedY
}

/**
 * Converts a touch coordinate inside the outer eraser viewport into normalized 0..1 image coordinates,
 * inverting the centered graphicsLayer zoom and pan transform applied to the document preview.
 */
fun screenToNormalizedTouchUpPoint(
    screenX: Float,
    screenY: Float,
    boxWidth: Float,
    boxHeight: Float,
    imgWidth: Float,
    imgHeight: Float,
    zoomScale: Float,
    panX: Float,
    panY: Float
): EraserStrokePoint {
    val safeZoom = if (zoomScale.isFinite()) zoomScale.coerceIn(TOUCH_UP_MIN_ZOOM, TOUCH_UP_MAX_ZOOM) else 1f
    val safeImgW = imgWidth.coerceAtLeast(1f)
    val safeImgH = imgHeight.coerceAtLeast(1f)
    val localFromCenterX = (screenX - boxWidth * 0.5f - panX) / safeZoom
    val localFromCenterY = (screenY - boxHeight * 0.5f - panY) / safeZoom
    val nx = ((localFromCenterX + safeImgW * 0.5f) / safeImgW).coerceIn(0f, 1f)
    val ny = ((localFromCenterY + safeImgH * 0.5f) / safeImgH).coerceIn(0f, 1f)
    return EraserStrokePoint(x = nx, y = ny)
}

/**
 * Interactive offline stain & finger touch-up eraser overlay mounted directly over the
 * document preview in [com.example.ui.screens.EnhanceScreen]. Supports 2-finger pinch-to-zoom
 * and pan, single-finger Draw/Pan toggle, and one-tap zoom presets while mapping brush strokes
 * into exact normalized 0..1 image coordinates.
 */
@Composable
fun EnhanceTouchUpEraserStage(
    bitmap: Bitmap,
    strokes: List<EraserStroke>,
    activeStrokePoints: List<EraserStrokePoint>,
    brushRadiusFraction: Float,
    pureWhiteFill: Boolean,
    onStartStroke: (EraserStrokePoint) -> Unit,
    onAppendStrokePoint: (EraserStrokePoint) -> Unit,
    onEndStroke: () -> Unit,
    onTapPoint: (EraserStrokePoint) -> Unit,
    modifier: Modifier = Modifier
) {
    val imageBitmap = remember(bitmap) { bitmap.asImageBitmap() }
    val density = LocalDensity.current
    var cursorNorm by remember { mutableStateOf<EraserStrokePoint?>(null) }
    var zoomScale by remember { mutableFloatStateOf(1f) }
    var panOffset by remember { mutableStateOf(Offset.Zero) }
    var isPanMode by remember { mutableStateOf(false) }

    val latestOnStart by rememberUpdatedState(onStartStroke)
    val latestOnAppend by rememberUpdatedState(onAppendStrokePoint)
    val latestOnEnd by rememberUpdatedState(onEndStroke)
    val latestOnTap by rememberUpdatedState(onTapPoint)
    val latestIsPanMode by rememberUpdatedState(isPanMode)

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .clipToBounds(),
        contentAlignment = Alignment.Center
    ) {
        val boxW = with(density) { maxWidth.toPx().coerceAtLeast(1f) }
        val boxH = with(density) { maxHeight.toPx().coerceAtLeast(1f) }
        val bmpW = bitmap.width.toFloat().coerceAtLeast(1f)
        val bmpH = bitmap.height.toFloat().coerceAtLeast(1f)
        val scale = min(boxW / bmpW, boxH / bmpH)
        val imgW = bmpW * scale
        val imgH = bmpH * scale

        fun toNorm(pos: Offset): EraserStrokePoint = screenToNormalizedTouchUpPoint(
            screenX = pos.x,
            screenY = pos.y,
            boxWidth = boxW,
            boxHeight = boxH,
            imgWidth = imgW,
            imgHeight = imgH,
            zoomScale = zoomScale,
            panX = panOffset.x,
            panY = panOffset.y
        )

        fun applyZoomAndPan(targetZoom: Float, targetPanX: Float, targetPanY: Float) {
            val nextZoom = targetZoom.coerceIn(TOUCH_UP_MIN_ZOOM, TOUCH_UP_MAX_ZOOM)
            val (clampedX, clampedY) = clampTouchUpPan(
                panX = targetPanX,
                panY = targetPanY,
                contentWidth = imgW,
                contentHeight = imgH,
                zoomScale = nextZoom
            )
            zoomScale = nextZoom
            panOffset = Offset(clampedX, clampedY)
            if (nextZoom <= 1.02f && isPanMode) {
                isPanMode = false
            }
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(boxW, boxH, imgW, imgH) {
                    val touchSlop = viewConfiguration.touchSlop
                    awaitEachGesture {
                        val firstDown = awaitFirstDown(requireUnconsumed = false)
                        val downPos = firstDown.position
                        var hasMultiTouch = false
                        var strokeStarted = false
                        var panMoved = false

                        do {
                            val event = awaitPointerEvent()
                            val pressedChanges = event.changes.filter { it.pressed }
                            if (pressedChanges.size >= 2) {
                                if (!hasMultiTouch) {
                                    hasMultiTouch = true
                                    cursorNorm = null
                                    if (strokeStarted) {
                                        strokeStarted = false
                                        latestOnEnd()
                                    }
                                }
                                val zoomChange = event.calculateZoom()
                                val panChange = event.calculatePan()
                                applyZoomAndPan(
                                    targetZoom = zoomScale * zoomChange,
                                    targetPanX = panOffset.x + panChange.x,
                                    targetPanY = panOffset.y + panChange.y
                                )
                                event.changes.forEach { it.consume() }
                            } else if (pressedChanges.size == 1 && !hasMultiTouch) {
                                val change = pressedChanges.first()
                                if (latestIsPanMode) {
                                    val delta = event.calculatePan()
                                    if (hypot(change.position.x - downPos.x, change.position.y - downPos.y) > touchSlop) {
                                        panMoved = true
                                    }
                                    applyZoomAndPan(
                                        targetZoom = zoomScale,
                                        targetPanX = panOffset.x + delta.x,
                                        targetPanY = panOffset.y + delta.y
                                    )
                                    change.consume()
                                } else {
                                    val dist = hypot(
                                        change.position.x - downPos.x,
                                        change.position.y - downPos.y
                                    )
                                    if (!strokeStarted && dist > touchSlop) {
                                        strokeStarted = true
                                        val startNorm = toNorm(downPos)
                                        cursorNorm = startNorm
                                        latestOnStart(startNorm)
                                    }
                                    if (strokeStarted) {
                                        val p = toNorm(change.position)
                                        cursorNorm = p
                                        latestOnAppend(p)
                                        change.consume()
                                    }
                                }
                            }
                        } while (event.changes.any { it.pressed })

                        cursorNorm = null
                        if (strokeStarted) {
                            latestOnEnd()
                        } else if (!hasMultiTouch && !latestIsPanMode && !panMoved) {
                            latestOnTap(toNorm(downPos))
                        }
                    }
                }
                .testTag("enhance_eraser_canvas")
        ) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                shadowElevation = 10.dp,
                color = Color.White,
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(
                        width = with(density) { imgW.toDp() },
                        height = with(density) { imgH.toDp() }
                    )
                    .graphicsLayer {
                        scaleX = zoomScale
                        scaleY = zoomScale
                        translationX = panOffset.x
                        translationY = panOffset.y
                    }
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    Image(
                        bitmap = imageBitmap,
                        contentDescription = "Rötuş silgisi önizlemesi",
                        contentScale = ContentScale.FillBounds,
                        modifier = Modifier.fillMaxSize()
                    )
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val cw = size.width
                        val ch = size.height
                        val cMin = min(cw, ch)
                        val invZoom = (1f / zoomScale.coerceAtLeast(1f))

                        fun drawStroke(points: List<EraserStrokePoint>, rFrac: Float, isWhite: Boolean) {
                            if (points.isEmpty()) return
                            val strokePx = (rFrac * cMin * 2f).coerceAtLeast(6f)
                            val tint = if (isWhite) {
                                Color.White.copy(alpha = 0.85f)
                            } else {
                                ScannerLaserCyan.copy(alpha = 0.42f)
                            }
                            if (points.size == 1) {
                                drawCircle(
                                    color = tint,
                                    radius = strokePx * 0.5f,
                                    center = Offset(points[0].x * cw, points[0].y * ch)
                                )
                            } else {
                                val path = Path().apply {
                                    moveTo(points[0].x * cw, points[0].y * ch)
                                    for (i in 1 until points.size) {
                                        lineTo(points[i].x * cw, points[i].y * ch)
                                    }
                                }
                                drawPath(
                                    path = path,
                                    color = tint,
                                    style = Stroke(
                                        width = strokePx,
                                        cap = StrokeCap.Round,
                                        join = StrokeJoin.Round
                                    )
                                )
                            }
                        }

                        strokes.forEach { stroke ->
                            drawStroke(stroke.points, stroke.radiusFraction, stroke.pureWhite)
                        }
                        if (activeStrokePoints.isNotEmpty()) {
                            drawStroke(activeStrokePoints, brushRadiusFraction, pureWhiteFill)
                        }
                        cursorNorm?.let { c ->
                            val rPx = (brushRadiusFraction * cMin).coerceAtLeast(6f)
                            val center = Offset(c.x * cw, c.y * ch)
                            drawCircle(
                                color = ScannerLaserCyan,
                                radius = rPx,
                                center = center,
                                style = Stroke(width = 2.dp.toPx() * invZoom)
                            )
                            drawCircle(
                                color = Color.White.copy(alpha = 0.7f),
                                radius = rPx + 2.dp.toPx() * invZoom,
                                center = center,
                                style = Stroke(width = 1.dp.toPx() * invZoom)
                            )
                        }
                    }
                }
            }

            // Helpful subtle top status pill
            Surface(
                color = Color.Black.copy(alpha = 0.72f),
                border = BorderStroke(
                    1.dp,
                    if (isPanMode) CameraActiveYellow.copy(alpha = 0.55f) else ScannerLaserCyan.copy(alpha = 0.45f)
                ),
                shape = RoundedCornerShape(999.dp),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 8.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = if (isPanMode) Icons.Rounded.PanTool else Icons.Rounded.AutoFixOff,
                        contentDescription = null,
                        tint = if (isPanMode) CameraActiveYellow else ScannerLaserCyan,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = when {
                            isPanMode -> "Kaydır modu • İki parmakla yakınlaştırın"
                            strokes.isEmpty() -> "Parmak/leke üzerine sürün • İki parmak: büyüt"
                            else -> "${strokes.size} fırça izi hazır • Uygula'ya dokunun"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            // Bottom floating Draw/Pan & Zoom quick controls (48.dp touch targets)
            Row(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    onClick = { isPanMode = !isPanMode },
                    color = ScannerHudSurface.copy(alpha = 0.92f),
                    border = BorderStroke(
                        1.dp,
                        if (isPanMode) CameraActiveYellow else ScannerLaserCyan.copy(alpha = 0.65f)
                    ),
                    shape = RoundedCornerShape(999.dp),
                    modifier = Modifier
                        .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                        .testTag("enhance_eraser_pan_toggle")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = if (isPanMode) Icons.Rounded.PanTool else Icons.Rounded.Draw,
                            contentDescription = if (isPanMode) "Çiz moduna geç" else "Kaydır moduna geç",
                            tint = if (isPanMode) CameraActiveYellow else ScannerLaserCyan,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = if (isPanMode) "Kaydır" else "Çiz",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (isPanMode) CameraActiveYellow else ScannerLaserCyan,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    }
                }

                val isZoomed = zoomScale > 1.05f
                Surface(
                    onClick = {
                        val nextZoom = when {
                            zoomScale < 1.8f -> 2.0f
                            zoomScale < 3.2f -> 3.5f
                            else -> 1.0f
                        }
                        applyZoomAndPan(
                            targetZoom = nextZoom,
                            targetPanX = if (nextZoom <= 1.01f) 0f else panOffset.x,
                            targetPanY = if (nextZoom <= 1.01f) 0f else panOffset.y
                        )
                    },
                    color = ScannerHudSurface.copy(alpha = 0.92f),
                    border = BorderStroke(
                        1.dp,
                        if (isZoomed) ScannerLaserCyan else Color.White.copy(alpha = 0.28f)
                    ),
                    shape = RoundedCornerShape(999.dp),
                    modifier = Modifier
                        .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                        .testTag("enhance_eraser_zoom_pill")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ZoomIn,
                            contentDescription = "Yakınlaştırmayı değiştir",
                            tint = if (isZoomed) ScannerLaserCyan else Color.White,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = String.format(Locale.US, "%.1f×", zoomScale),
                            style = MaterialTheme.typography.labelMedium,
                            color = if (isZoomed) ScannerLaserCyan else Color.White,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    }
                }

                if (isZoomed) {
                    Surface(
                        onClick = { applyZoomAndPan(1f, 0f, 0f) },
                        color = ScannerHudSurface.copy(alpha = 0.92f),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.35f)),
                        shape = RoundedCornerShape(999.dp),
                        modifier = Modifier
                            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                            .testTag("enhance_eraser_reset_zoom")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.RestartAlt,
                                contentDescription = "Yakınlaştırmayı sıfırla",
                                tint = Color.White,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "Sıfırla",
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Bottom toolbar rendered while touch-up eraser mode is active in [com.example.ui.screens.EnhanceScreen].
 */
@Composable
fun EnhanceTouchUpControlsBar(
    brushRadiusFraction: Float,
    pureWhiteFill: Boolean,
    strokeCount: Int,
    canApply: Boolean,
    onBrushRadiusChange: (Float) -> Unit,
    onPureWhiteFillChange: (Boolean) -> Unit,
    onUndoStroke: () -> Unit,
    onClearStrokes: () -> Unit,
    onCancel: () -> Unit,
    onApply: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(ScannerHudSurface)
            .padding(horizontal = 16.dp, vertical = 12.dp)
            .testTag("enhance_eraser_controls"),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            val sizePct = (brushRadiusFraction * 100f).roundToInt()
            Text(
                text = "Fırça Boyutu: %$sizePct",
                style = MaterialTheme.typography.labelMedium,
                color = Color.White,
                fontWeight = FontWeight.SemiBold
            )
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                FilterChip(
                    selected = !pureWhiteFill,
                    onClick = { onPureWhiteFillChange(false) },
                    label = { Text("Kağıt Tonu", maxLines = 1) },
                    colors = FilterChipDefaults.filterChipColors(
                        containerColor = Color.White.copy(alpha = 0.08f),
                        labelColor = Color.White.copy(alpha = 0.85f),
                        selectedContainerColor = ScannerLaserCyan.copy(alpha = 0.22f),
                        selectedLabelColor = ScannerLaserCyan
                    ),
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("enhance_eraser_mode_paper")
                )
                FilterChip(
                    selected = pureWhiteFill,
                    onClick = { onPureWhiteFillChange(true) },
                    label = { Text("Saf Beyaz", maxLines = 1) },
                    colors = FilterChipDefaults.filterChipColors(
                        containerColor = Color.White.copy(alpha = 0.08f),
                        labelColor = Color.White.copy(alpha = 0.85f),
                        selectedContainerColor = ScannerLaserCyan.copy(alpha = 0.22f),
                        selectedLabelColor = ScannerLaserCyan
                    ),
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("enhance_eraser_mode_white")
                )
            }
        }

        Slider(
            value = brushRadiusFraction.coerceIn(0.02f, 0.11f),
            onValueChange = onBrushRadiusChange,
            valueRange = 0.02f..0.11f,
            colors = SliderDefaults.colors(
                thumbColor = ScannerLaserCyan,
                activeTrackColor = ScannerLaserCyan
            ),
            modifier = Modifier.testTag("enhance_eraser_size_slider")
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            IconButton(
                onClick = onUndoStroke,
                enabled = strokeCount > 0,
                modifier = Modifier.testTag("enhance_eraser_undo_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.Undo,
                    contentDescription = "Son fırça izini geri al",
                    tint = if (strokeCount > 0) Color.White else Color.White.copy(alpha = 0.35f)
                )
            }
            IconButton(
                onClick = onClearStrokes,
                enabled = strokeCount > 0,
                modifier = Modifier.testTag("enhance_eraser_clear_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.DeleteSweep,
                    contentDescription = "Tüm çizimleri temizle",
                    tint = if (strokeCount > 0) Color.White else Color.White.copy(alpha = 0.35f)
                )
            }
            Spacer(modifier = Modifier.weight(1f))
            Surface(
                onClick = onCancel,
                shape = RoundedCornerShape(12.dp),
                color = Color.White.copy(alpha = 0.10f),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.22f)),
                modifier = Modifier
                    .height(48.dp)
                    .testTag("enhance_eraser_cancel_button")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                    Text("Vazgeç", style = MaterialTheme.typography.labelMedium, color = Color.White)
                }
            }
            Button(
                onClick = onApply,
                enabled = canApply,
                colors = ButtonDefaults.buttonColors(
                    containerColor = ScannerLaserCyan,
                    contentColor = OnOpticalTealDark
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .height(48.dp)
                    .testTag("enhance_eraser_apply_button")
            ) {
                Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Uygula", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
            }
        }
    }
}
