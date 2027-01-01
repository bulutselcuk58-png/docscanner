package com.example.ui.components

import android.graphics.Bitmap
import android.graphics.Color as AndroidColor
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BlurOn
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.scanner.CameraFrameQuality
import com.example.scanner.CameraFrameQualityAnalyzer
import com.example.scanner.DocumentQuad
import com.example.scanner.NormPoint
import com.example.ui.theme.AmberContainerDark
import com.example.ui.theme.OnOpticalTealContainerLight
import com.example.ui.theme.ScannerHudSurface
import com.example.ui.theme.ScannerLaserCyan
import com.example.ui.theme.ScannerLaserGlow
import com.example.ui.theme.ScannerLevelGreen
import com.example.ui.theme.ScannerWarningAmber
import com.example.viewmodel.AiCornerUiState
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Result of magnetic alignment snapping while dragging a single corner handle.
 * When aligned horizontally or vertically with an adjacent corner, the snapped
 * guide segments highlight straight edges in real time.
 */
data class CropMagneticSnapResult(
    val point: NormPoint,
    val snappedHorizontalTo: NormPoint? = null,
    val snappedVerticalTo: NormPoint? = null
) {
    val didSnap: Boolean get() = snappedHorizontalTo != null || snappedVerticalTo != null
}

/**
 * Pure JVM-testable helper that magnetically snaps a dragged quad corner to align
 * horizontally or vertically with its two adjacent corners when within [snapThreshold].
 */
fun computeMagneticQuadEdgeSnap(
    candidate: NormPoint,
    quad: DocumentQuad,
    cornerIndex: Int,
    snapThreshold: Float = 0.016f
): CropMagneticSnapResult {
    val threshold = if (snapThreshold.isFinite()) snapThreshold.coerceIn(0f, 0.06f) else 0.016f
    if (threshold <= 0f || cornerIndex !in 0..3) {
        return CropMagneticSnapResult(point = candidate)
    }
    val corners = listOf(quad.topLeft, quad.topRight, quad.bottomRight, quad.bottomLeft)
    val prev = corners[(cornerIndex + 3) % 4]
    val next = corners[(cornerIndex + 1) % 4]

    var sx = candidate.x
    var sy = candidate.y
    var snappedV: NormPoint? = null
    var snappedH: NormPoint? = null

    val distPrevY = abs(candidate.y - prev.y)
    val distNextY = abs(candidate.y - next.y)
    val bestYDist = min(distPrevY, distNextY)
    if (bestYDist <= threshold) {
        val anchor = if (distPrevY <= distNextY) prev else next
        sy = anchor.y
        snappedH = anchor
    }

    val distPrevX = abs(candidate.x - prev.x)
    val distNextX = abs(candidate.x - next.x)
    val bestXDist = min(distPrevX, distNextX)
    if (bestXDist <= threshold) {
        val anchor = if (distPrevX <= distNextX) prev else next
        sx = anchor.x
        snappedV = anchor
    }

    return CropMagneticSnapResult(
        point = NormPoint(sx.coerceIn(0f, 1f), sy.coerceIn(0f, 1f)),
        snappedHorizontalTo = snappedH,
        snappedVerticalTo = snappedV
    )
}

/**
 * Computes the deviation in degrees (0..45°) from strictly horizontal or vertical
 * for the edge connecting [a] and [b] inside normalized space adjusted by [aspectWOverH].
 */
fun computeEdgeAngleDeviationDegrees(a: NormPoint, b: NormPoint, aspectWOverH: Float): Float {
    val safeAspect = if (aspectWOverH.isFinite() && aspectWOverH in 0.25f..4.0f) aspectWOverH else 0.75f
    val dx = abs((b.x - a.x) * safeAspect)
    val dy = abs(b.y - a.y)
    if (dx < 1e-4f && dy < 1e-4f) return 0f
    val angleDeg = Math.toDegrees(atan2(dy.toDouble(), dx.toDouble())).toFloat()
    return min(angleDeg, abs(90f - angleDeg))
}

/**
 * Samples a center-weighted 24×24 luma grid from a loaded [Bitmap] and evaluates
 * blur, glare, and low-light quality using [CameraFrameQualityAnalyzer].
 */
fun evaluateBitmapCropQuality(bitmap: Bitmap): CameraFrameQuality {
    if (bitmap.isRecycled || bitmap.width < 24 || bitmap.height < 24) {
        return CameraFrameQuality()
    }
    val gridW = 24
    val gridH = 24
    val samples = IntArray(gridW * gridH)
    val w = bitmap.width
    val h = bitmap.height
    val startX = (w * 0.12f).toInt().coerceIn(0, w - 1)
    val endX = (w * 0.88f).toInt().coerceIn(startX + 1, w)
    val startY = (h * 0.12f).toInt().coerceIn(0, h - 1)
    val endY = (h * 0.88f).toInt().coerceIn(startY + 1, h)
    val spanX = (endX - startX).coerceAtLeast(1)
    val spanY = (endY - startY).coerceAtLeast(1)

    for (gy in 0 until gridH) {
        val py = (startY + (gy * spanY) / gridH).coerceIn(0, h - 1)
        for (gx in 0 until gridW) {
            val px = (startX + (gx * spanX) / gridW).coerceIn(0, w - 1)
            val color = bitmap.getPixel(px, py)
            val r = AndroidColor.red(color)
            val g = AndroidColor.green(color)
            val b = AndroidColor.blue(color)
            samples[gy * gridW + gx] = ((r * 299 + g * 587 + b * 114) / 1000).coerceIn(0, 255)
        }
    }
    return CameraFrameQualityAnalyzer.evaluateSamplesQuality(samples, gridW, gridH)
}

/**
 * Warning banner displayed inside CropScreen when a captured or imported page
 * appears noticeably blurry or washed out by glare before applying perspective crop.
 */
@Composable
fun CropQualityWarningBanner(
    quality: CameraFrameQuality,
    onRetake: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isGlare = quality.isGlareHigh
    val icon = if (isGlare) Icons.Rounded.WbSunny else Icons.Rounded.BlurOn
    val message = when {
        quality.isBlurry && quality.isGlareHigh -> "Sayfa bulanık ve parlama yüksek (${quality.glarePercent}%). Daha net bir çekim önerilir."
        quality.isBlurry -> "Sayfa bulanık görünüyor (Netlik: %${quality.sharpnessScore}). Kaydetmeden önce yeniden çekebilirsiniz."
        else -> "Yüzeyde yüksek parlama algılandı (%${quality.glarePercent}). Okunabilirlik düşebilir."
    }

    Surface(
        color = AmberContainerDark.copy(alpha = 0.88f),
        border = BorderStroke(1.dp, ScannerWarningAmber.copy(alpha = 0.7f)),
        shape = RoundedCornerShape(12.dp),
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp)
            .testTag("crop_quality_warning_banner")
    ) {
        Row(
            modifier = Modifier.padding(start = 12.dp, end = 2.dp, top = 4.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = ScannerWarningAmber,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = message,
                style = MaterialTheme.typography.bodySmall,
                color = Color.White,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = "Yeniden Çek",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = ScannerWarningAmber,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(onClick = onRetake)
                    .padding(horizontal = 8.dp, vertical = 6.dp)
                    .testTag("crop_quality_retake_button")
            )
            IconButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("crop_quality_dismiss_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "Uyarıyı kapat",
                    tint = Color.White.copy(alpha = 0.75f),
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
fun AiDetectionStatusBanner(
    aiState: AiCornerUiState,
    onRetryAi: () -> Unit
) {
    when (aiState) {
        AiCornerUiState.Idle -> Unit
        AiCornerUiState.Analyzing -> {
            Surface(
                color = ScannerLaserCyan.copy(alpha = 0.14f),
                border = BorderStroke(1.dp, ScannerLaserCyan.copy(alpha = 0.45f)),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CircularProgressIndicator(
                        color = ScannerLaserCyan,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = stringResource(R.string.crop_ai_analyzing),
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White
                    )
                }
            }
        }
        is AiCornerUiState.Detected -> {
            Surface(
                color = OnOpticalTealContainerLight.copy(alpha = 0.72f),
                border = BorderStroke(1.dp, ScannerLaserCyan.copy(alpha = 0.5f)),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        tint = ScannerLaserCyan,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "YZ Algılandı (%${aiState.confidence}) • ${aiState.suggestedCategory.label}",
                            style = MaterialTheme.typography.labelMedium,
                            color = ScannerLaserCyan
                        )
                        Text(
                            text = aiState.note,
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.85f),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
        is AiCornerUiState.Error -> {
            Surface(
                color = AmberContainerDark.copy(alpha = 0.85f),
                border = BorderStroke(1.dp, ScannerWarningAmber.copy(alpha = 0.6f)),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ErrorOutline,
                        contentDescription = null,
                        tint = ScannerWarningAmber,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = aiState.message,
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = "Tekrar",
                        style = MaterialTheme.typography.labelMedium,
                        color = ScannerWarningAmber,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(6.dp))
                            .clickable { onRetryAi() }
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun CropToolItem(
    icon: ImageVector,
    label: String,
    tint: Color = Color.White,
    isActive: Boolean = false,
    enabled: Boolean = true,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val alpha = if (enabled) 1f else 0.4f
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(12.dp))
            .background(if (isActive) ScannerLaserCyan.copy(alpha = 0.16f) else Color.Transparent)
            .clickable(enabled = enabled) { onClick() }
            .padding(horizontal = 12.dp, vertical = 8.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = tint.copy(alpha = alpha),
            modifier = Modifier.size(21.dp)
        )
        Spacer(modifier = Modifier.height(3.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = tint.copy(alpha = alpha),
            fontWeight = if (isActive) FontWeight.Bold else FontWeight.Medium,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun InteractiveQuadCropper(
    bitmap: Bitmap,
    quad: DocumentQuad,
    selectedCorner: QuadCorner,
    showGridOverlay: Boolean,
    isEdgeScanning: Boolean,
    isWarpingPerspective: Boolean,
    laserStatusLabel: String,
    zoomScale: Float = 1f,
    onSelectCorner: (QuadCorner) -> Unit,
    onDragStateChange: (Boolean) -> Unit,
    onCommitQuad: (DocumentQuad) -> Unit,
    onFixCrossedCorners: () -> Unit,
    onHandleGrabHaptic: () -> Unit,
    onQuadChange: (DocumentQuad) -> Unit,
    modifier: Modifier = Modifier
) {
    val imageBitmap = remember(bitmap) { bitmap.asImageBitmap() }
    val density = LocalDensity.current

    // -1 = none, 0..3 = corners, 4..7 = edge midpoints, 8 = whole-quad interior drag
    var activeHandleIndex by remember(bitmap) { mutableIntStateOf(-1) }
    var dragStartOffset by remember(bitmap) { mutableStateOf(Offset.Zero) }
    var dragStartQuad by remember(bitmap) { mutableStateOf<DocumentQuad?>(null) }
    var dragQuad by remember(bitmap) { mutableStateOf<DocumentQuad?>(null) }
    var activeSnapGuideH by remember(bitmap) { mutableStateOf<Pair<NormPoint, NormPoint>?>(null) }
    var activeSnapGuideV by remember(bitmap) { mutableStateOf<Pair<NormPoint, NormPoint>?>(null) }

    val latestQuad by rememberUpdatedState(quad)
    val latestOnQuadChange by rememberUpdatedState(onQuadChange)
    val latestOnCommitQuad by rememberUpdatedState(onCommitQuad)
    val latestOnSelectCorner by rememberUpdatedState(onSelectCorner)
    val latestOnDragStateChange by rememberUpdatedState(onDragStateChange)
    val latestOnHandleGrabHaptic by rememberUpdatedState(onHandleGrabHaptic)
    val rawQuad = dragQuad ?: latestQuad

    // Trigger magnetic lock-in pulse right when auto edge scanning finishes
    var snapPulseTrigger by remember(bitmap) { mutableIntStateOf(0) }
    var wasEdgeScanning by remember(bitmap) { mutableStateOf(false) }
    LaunchedEffect(isEdgeScanning) {
        if (wasEdgeScanning && !isEdgeScanning) {
            snapPulseTrigger++
        }
        wasEdgeScanning = isEdgeScanning
    }

    // Zero-latency snapTo during manual drag; crisp low-bounce spring when snapping to detected edges
    val isManuallyDragging = activeHandleIndex in 0..8
    val animatedQuadState = rememberAnimatedDocumentQuadState(
        targetQuad = rawQuad,
        isLiveCamera = false,
        instant = isManuallyDragging,
        resetKey = bitmap,
        pulseTrigger = snapPulseTrigger
    )
    val currentQuad = if (isManuallyDragging) rawQuad else animatedQuadState.value
    val snapPulse = animatedQuadState.snapPulse.value

    val liveSummary = remember(rawQuad, bitmap.width, bitmap.height) {
        computeQuadAspectSummary(rawQuad, bitmap.width, bitmap.height)
    }
    val draggedEdgeTiltDeg = remember(rawQuad, activeHandleIndex, bitmap.width, bitmap.height) {
        val aspect = bitmap.width.toFloat() / bitmap.height.toFloat().coerceAtLeast(1f)
        val corners = listOf(rawQuad.topLeft, rawQuad.topRight, rawQuad.bottomRight, rawQuad.bottomLeft)
        when (activeHandleIndex) {
            in 0..3 -> {
                val curr = corners[activeHandleIndex]
                val prev = corners[(activeHandleIndex + 3) % 4]
                val next = corners[(activeHandleIndex + 1) % 4]
                min(
                    computeEdgeAngleDeviationDegrees(curr, prev, aspect),
                    computeEdgeAngleDeviationDegrees(curr, next, aspect)
                )
            }
            else -> null
        }
    }

    val isLaserActive = isEdgeScanning || isWarpingPerspective
    val scanTransition = rememberInfiniteTransition(label = "laserSweep")
    val sweepFraction by scanTransition.animateFloat(
        initialValue = 0.03f,
        targetValue = 0.97f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (isWarpingPerspective) 1050 else 1350, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "sweepFraction"
    )

    BoxWithConstraints(
        modifier = modifier.testTag("crop_interactive_canvas"),
        contentAlignment = Alignment.Center
    ) {
        val boxW = with(density) { maxWidth.toPx() }
        val boxH = with(density) { maxHeight.toPx() }

        val imgW = bitmap.width.toFloat().coerceAtLeast(1f)
        val imgH = bitmap.height.toFloat().coerceAtLeast(1f)
        val scale = min(boxW / imgW, boxH / imgH)
        val drawW = imgW * scale
        val drawH = imgH * scale
        val offsetX = (boxW - drawW) / 2f
        val offsetY = (boxH - drawH) / 2f

        val baseHandleHitRadius = with(density) { 48.dp.toPx() }
        val baseEdgeHitRadius = with(density) { 38.dp.toPx() }
        val handleHitRadius = computeScaledHitRadius(baseHandleHitRadius, zoomScale)
        val edgeHitRadius = computeScaledHitRadius(baseEdgeHitRadius, zoomScale)

        fun normToScreen(p: NormPoint) = Offset(
            offsetX + p.x * drawW,
            offsetY + p.y * drawH
        )

        fun screenToNorm(o: Offset) = snapCornerToImageEdges(
            NormPoint(
                ((o.x - offsetX) / drawW).coerceIn(0f, 1f),
                ((o.y - offsetY) / drawH).coerceIn(0f, 1f)
            )
        )

        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(bitmap, drawW, drawH, offsetX, offsetY) {
                    detectDragGestures(
                        onDragStart = { startPos ->
                            val q = latestQuad
                            val corners = listOf(
                                normToScreen(q.topLeft),
                                normToScreen(q.topRight),
                                normToScreen(q.bottomRight),
                                normToScreen(q.bottomLeft)
                            )
                            var bestIdx = -1
                            var bestDist = handleHitRadius
                            corners.forEachIndexed { idx, pt ->
                                val d = hypot(startPos.x - pt.x, startPos.y - pt.y)
                                if (d < bestDist) {
                                    bestDist = d
                                    bestIdx = idx
                                }
                            }
                            if (bestIdx == -1) {
                                val midpoints = computeQuadEdgeMidpoints(q).map(::normToScreen)
                                var bestEdgeDist = edgeHitRadius
                                midpoints.forEachIndexed { idx, pt ->
                                    val d = hypot(startPos.x - pt.x, startPos.y - pt.y)
                                    if (d < bestEdgeDist) {
                                        bestEdgeDist = d
                                        bestIdx = 4 + idx
                                    }
                                }
                            }
                            if (bestIdx == -1 && isPointInsideQuad(startPos, corners[0], corners[1], corners[2], corners[3])) {
                                bestIdx = 8
                            }

                            activeHandleIndex = bestIdx
                            dragStartOffset = startPos
                            dragStartQuad = if (bestIdx in 0..8) q else null
                            dragQuad = if (bestIdx in 0..8) q else null
                            activeSnapGuideH = null
                            activeSnapGuideV = null
                            if (bestIdx in 0..3) {
                                QuadCorner.fromIndex(bestIdx)?.let(latestOnSelectCorner)
                            }
                            if (bestIdx in 0..8) {
                                latestOnDragStateChange(true)
                                latestOnHandleGrabHaptic()
                            }
                        },
                        onDragEnd = {
                            val committed = dragQuad
                            activeHandleIndex = -1
                            dragStartQuad = null
                            dragQuad = null
                            activeSnapGuideH = null
                            activeSnapGuideV = null
                            latestOnDragStateChange(false)
                            if (committed != null) {
                                latestOnHandleGrabHaptic()
                                latestOnCommitQuad(committed)
                            }
                        },
                        onDragCancel = {
                            activeHandleIndex = -1
                            dragStartQuad = null
                            dragQuad = null
                            activeSnapGuideH = null
                            activeSnapGuideV = null
                            latestOnDragStateChange(false)
                        },
                        onDrag = { change, _ ->
                            val idx = activeHandleIndex
                            val startQ = dragStartQuad
                            if (idx in 0..8 && startQ != null) {
                                change.consume()
                                val updated = when (idx) {
                                    in 0..3 -> {
                                        val rawNorm = screenToNorm(change.position)
                                        val baseQ = dragQuad ?: startQ
                                        val snapResult = computeMagneticQuadEdgeSnap(
                                            candidate = rawNorm,
                                            quad = baseQ,
                                            cornerIndex = idx,
                                            snapThreshold = 0.016f
                                        )
                                        activeSnapGuideH = snapResult.snappedHorizontalTo?.let { snapResult.point to it }
                                        activeSnapGuideV = snapResult.snappedVerticalTo?.let { snapResult.point to it }
                                        val n = snapResult.point
                                        when (idx) {
                                            0 -> baseQ.copy(topLeft = n)
                                            1 -> baseQ.copy(topRight = n)
                                            2 -> baseQ.copy(bottomRight = n)
                                            else -> baseQ.copy(bottomLeft = n)
                                        }
                                    }
                                    in 4..7 -> {
                                        activeSnapGuideH = null
                                        activeSnapGuideV = null
                                        val dx = (change.position.x - dragStartOffset.x) / drawW
                                        val dy = (change.position.y - dragStartOffset.y) / drawH
                                        fun shift(p: NormPoint, ox: Float, oy: Float) =
                                            snapCornerToImageEdges(
                                                NormPoint((p.x + ox).coerceIn(0f, 1f), (p.y + oy).coerceIn(0f, 1f)),
                                                snapThreshold = 0.01f
                                            )
                                        when (idx) {
                                            4 -> startQ.copy(
                                                topLeft = shift(startQ.topLeft, 0f, dy),
                                                topRight = shift(startQ.topRight, 0f, dy)
                                            )
                                            5 -> startQ.copy(
                                                topRight = shift(startQ.topRight, dx, 0f),
                                                bottomRight = shift(startQ.bottomRight, dx, 0f)
                                            )
                                            6 -> startQ.copy(
                                                bottomRight = shift(startQ.bottomRight, 0f, dy),
                                                bottomLeft = shift(startQ.bottomLeft, 0f, dy)
                                            )
                                            else -> startQ.copy(
                                                bottomLeft = shift(startQ.bottomLeft, dx, 0f),
                                                topLeft = shift(startQ.topLeft, dx, 0f)
                                            )
                                        }
                                    }
                                    else -> {
                                        activeSnapGuideH = null
                                        activeSnapGuideV = null
                                        val dx = (change.position.x - dragStartOffset.x) / drawW
                                        val dy = (change.position.y - dragStartOffset.y) / drawH
                                        translateQuadInBounds(startQ, dx, dy)
                                    }
                                }
                                dragQuad = updated
                                latestOnQuadChange(updated)
                            }
                        }
                    )
                }
        ) {
            // Draw base bitmap
            drawImage(
                image = imageBitmap,
                dstOffset = IntOffset(offsetX.roundToInt(), offsetY.roundToInt()),
                dstSize = IntSize(drawW.roundToInt(), drawH.roundToInt())
            )

            val p1 = normToScreen(currentQuad.topLeft)
            val p2 = normToScreen(currentQuad.topRight)
            val p3 = normToScreen(currentQuad.bottomRight)
            val p4 = normToScreen(currentQuad.bottomLeft)

            val quadPath = Path().apply {
                moveTo(p1.x, p1.y)
                lineTo(p2.x, p2.y)
                lineTo(p3.x, p3.y)
                lineTo(p4.x, p4.y)
                close()
            }

            // Darken outside the selected quad using EvenOdd fill so the document stands out clearly
            val maskPath = Path().apply {
                fillType = PathFillType.EvenOdd
                addRect(Rect(left = offsetX, top = offsetY, right = offsetX + drawW, bottom = offsetY + drawH))
                moveTo(p1.x, p1.y)
                lineTo(p2.x, p2.y)
                lineTo(p3.x, p3.y)
                lineTo(p4.x, p4.y)
                close()
            }
            drawPath(
                path = maskPath,
                color = Color.Black.copy(alpha = if (isWarpingPerspective) 0.68f else 0.54f)
            )

            // Smooth quad-clipped scanning laser & perspective grid animation
            if (isLaserActive) {
                drawQuadLaserAndMesh(
                    p1 = p1,
                    p2 = p2,
                    p3 = p3,
                    p4 = p4,
                    sweepFraction = sweepFraction,
                    showPerspectiveMesh = isWarpingPerspective,
                    accentColor = ScannerLaserCyan,
                    meshAlpha = if (isWarpingPerspective) 0.50f else 0.24f,
                    beamIntensity = 1f
                )
            }

            val frameAccent = if (liveSummary.isConvex) ScannerLaserCyan else ScannerWarningAmber
            val baseFillAlpha = if (activeHandleIndex == 8) 0.14f else 0.06f
            val fillTint = if (liveSummary.isConvex) {
                ScannerLaserGlow.copy(alpha = (baseFillAlpha + 0.18f * snapPulse).coerceIn(0f, 0.42f))
            } else {
                ScannerWarningAmber.copy(alpha = (0.20f + 0.14f * snapPulse).coerceIn(0f, 0.45f))
            }

            // Subtle interior tint (brief flash when bounding box snaps to detected edges)
            drawPath(path = quadPath, color = fillTint)

            // Projective 3x3 alignment grid inside the quad (rule-of-thirds perspective guide)
            if (showGridOverlay && liveSummary.isConvex) {
                val gridStroke = 1.dp.toPx()
                val dash = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
                val gridColor = Color.White.copy(alpha = if (activeHandleIndex in 0..8) 0.55f else 0.34f)
                for (t in listOf(1f / 3f, 2f / 3f)) {
                    drawLine(
                        color = gridColor,
                        start = bilinearInterpolateQuad(p1, p2, p3, p4, t, 0f),
                        end = bilinearInterpolateQuad(p1, p2, p3, p4, t, 1f),
                        strokeWidth = gridStroke,
                        pathEffect = dash
                    )
                    drawLine(
                        color = gridColor,
                        start = bilinearInterpolateQuad(p1, p2, p3, p4, 0f, t),
                        end = bilinearInterpolateQuad(p1, p2, p3, p4, 1f, t),
                        strokeWidth = gridStroke,
                        pathEffect = dash
                    )
                }
            }

            // Magnetic horizontal/vertical corner alignment snap guide lines
            val snapDash = PathEffect.dashPathEffect(floatArrayOf(12f, 8f), 0f)
            activeSnapGuideH?.let { (a, b) ->
                val sa = normToScreen(a)
                val sb = normToScreen(b)
                drawLine(
                    color = ScannerLevelGreen.copy(alpha = 0.92f),
                    start = Offset(offsetX, sa.y),
                    end = Offset(offsetX + drawW, sb.y),
                    strokeWidth = 2.dp.toPx(),
                    pathEffect = snapDash
                )
            }
            activeSnapGuideV?.let { (a, b) ->
                val sa = normToScreen(a)
                val sb = normToScreen(b)
                drawLine(
                    color = ScannerLevelGreen.copy(alpha = 0.92f),
                    start = Offset(sa.x, offsetY),
                    end = Offset(sb.x, offsetY + drawH),
                    strokeWidth = 2.dp.toPx(),
                    pathEffect = snapDash
                )
            }

            // Soft magnetic snap glow stroke during spring lock-in
            if (snapPulse > 0.02f) {
                drawPath(
                    path = quadPath,
                    color = frameAccent.copy(alpha = 0.42f * snapPulse),
                    style = Stroke(width = (7f + 5f * snapPulse).dp.toPx())
                )
            }

            // Crisp frame border
            drawPath(
                path = quadPath,
                color = frameAccent,
                style = Stroke(width = (2.6f + 1.8f * snapPulse).dp.toPx())
            )

            // Draw L-bracket reticle ticks at each corner for tactile precision
            val cornerList = listOf(p1, p2, p3, p4)
            val tickLen = 18.dp.toPx()
            val bracketStroke = 3.6.dp.toPx()
            for (i in 0 until 4) {
                val curr = cornerList[i]
                val prev = cornerList[(i + 3) % 4]
                val next = cornerList[(i + 1) % 4]
                fun unitToward(target: Offset): Offset {
                    val dx = target.x - curr.x
                    val dy = target.y - curr.y
                    val d = hypot(dx, dy).coerceAtLeast(1f)
                    val len = min(tickLen, d * 0.3f)
                    return Offset(curr.x + (dx / d) * len, curr.y + (dy / d) * len)
                }
                drawLine(frameAccent, curr, unitToward(prev), strokeWidth = bracketStroke, cap = StrokeCap.Round)
                drawLine(frameAccent, curr, unitToward(next), strokeWidth = bracketStroke, cap = StrokeCap.Round)
            }

            // Draw 4 draggable edge-midpoint pill indicators
            val edgePairs = listOf(p1 to p2, p2 to p3, p3 to p4, p4 to p1)
            edgePairs.forEachIndexed { eIdx, (a, b) ->
                val mid = Offset((a.x + b.x) * 0.5f, (a.y + b.y) * 0.5f)
                val isEdgeActive = activeHandleIndex == (4 + eIdx)
                val r = if (isEdgeActive) 9.5.dp.toPx() else 6.5.dp.toPx()
                drawCircle(
                    color = Color.Black.copy(alpha = 0.50f),
                    radius = r + 2.dp.toPx(),
                    center = mid
                )
                drawCircle(color = frameAccent, radius = r, center = mid)
                drawCircle(color = Color.White, radius = r * 0.45f, center = mid)
            }

            // Draw 4 draggable corner handles (highlight selected corner subtly for D-pad clarity)
            cornerList.forEachIndexed { idx, pt ->
                val isDraggingThis = idx == activeHandleIndex
                val isSelectedCorner = idx == selectedCorner.index
                val isCornerSnapped = isDraggingThis && (activeSnapGuideH != null || activeSnapGuideV != null)
                val cornerColor = if (isCornerSnapped) ScannerLevelGreen else frameAccent
                val outerR = when {
                    isDraggingThis -> 18.dp.toPx()
                    isSelectedCorner -> 15.dp.toPx()
                    else -> 12.5.dp.toPx()
                }
                val innerR = when {
                    isDraggingThis -> 8.dp.toPx()
                    isSelectedCorner -> 7.dp.toPx()
                    else -> 5.5.dp.toPx()
                }
                if (snapPulse > 0.02f && !isDraggingThis) {
                    val rippleR = outerR + (4f + (1f - snapPulse) * 20f).dp.toPx()
                    drawCircle(
                        color = frameAccent.copy(alpha = 0.62f * snapPulse),
                        radius = rippleR,
                        center = pt,
                        style = Stroke(width = 2.2.dp.toPx())
                    )
                }
                drawCircle(
                    color = cornerColor.copy(alpha = if (isDraggingThis) 0.42f else if (isSelectedCorner) 0.30f else 0.22f),
                    radius = outerR + if (isSelectedCorner) 6.dp.toPx() else 4.dp.toPx(),
                    center = pt
                )
                if (isSelectedCorner && !isDraggingThis) {
                    drawCircle(
                        color = Color.White.copy(alpha = 0.72f),
                        radius = outerR + 3.dp.toPx(),
                        center = pt,
                        style = Stroke(width = 1.6.dp.toPx())
                    )
                }
                drawCircle(color = cornerColor, radius = outerR, center = pt)
                drawCircle(color = Color.White, radius = innerR, center = pt)
            }

            // Precision Magnifier Loupe when dragging a corner
            if (activeHandleIndex in 0..3) {
                val activeNorm = getCornerPoint(currentQuad, QuadCorner.fromIndex(activeHandleIndex) ?: QuadCorner.TOP_LEFT)
                val loupeR = 52.dp.toPx()
                val loupeCenter = Offset(
                    x = if (activeNorm.x < 0.5f) boxW - loupeR - 14.dp.toPx() else loupeR + 14.dp.toPx(),
                    y = loupeR + 14.dp.toPx()
                )
                val cropSize = (min(bitmap.width, bitmap.height) * 0.13f).roundToInt().coerceAtLeast(52)
                val srcX = (activeNorm.x * bitmap.width - cropSize / 2f).roundToInt()
                    .coerceIn(0, (bitmap.width - cropSize).coerceAtLeast(0))
                val srcY = (activeNorm.y * bitmap.height - cropSize / 2f).roundToInt()
                    .coerceIn(0, (bitmap.height - cropSize).coerceAtLeast(0))

                val loupePath = Path().apply {
                    addOval(
                        Rect(
                            left = loupeCenter.x - loupeR,
                            top = loupeCenter.y - loupeR,
                            right = loupeCenter.x + loupeR,
                            bottom = loupeCenter.y + loupeR
                        )
                    )
                }
                val loupeAccent = if (activeSnapGuideH != null || activeSnapGuideV != null) ScannerLevelGreen else frameAccent
                drawCircle(
                    color = Color.Black.copy(alpha = 0.62f),
                    radius = loupeR + 4.dp.toPx(),
                    center = loupeCenter
                )
                drawPath(loupePath, color = Color.Black)
                drawContext.canvas.save()
                drawContext.canvas.clipPath(loupePath)
                drawImage(
                    image = imageBitmap,
                    srcOffset = IntOffset(srcX, srcY),
                    srcSize = IntSize(
                        cropSize.coerceAtMost(bitmap.width - srcX),
                        cropSize.coerceAtMost(bitmap.height - srcY)
                    ),
                    dstOffset = IntOffset(
                        (loupeCenter.x - loupeR).roundToInt(),
                        (loupeCenter.y - loupeR).roundToInt()
                    ),
                    dstSize = IntSize((loupeR * 2).roundToInt(), (loupeR * 2).roundToInt())
                )
                drawLine(
                    loupeAccent,
                    Offset(loupeCenter.x - 18.dp.toPx(), loupeCenter.y),
                    Offset(loupeCenter.x + 18.dp.toPx(), loupeCenter.y),
                    strokeWidth = 1.6.dp.toPx()
                )
                drawLine(
                    loupeAccent,
                    Offset(loupeCenter.x, loupeCenter.y - 18.dp.toPx()),
                    Offset(loupeCenter.x, loupeCenter.y + 18.dp.toPx()),
                    strokeWidth = 1.6.dp.toPx()
                )
                drawContext.canvas.restore()
                drawCircle(
                    color = loupeAccent,
                    radius = loupeR,
                    center = loupeCenter,
                    style = Stroke(width = 3.dp.toPx())
                )
            }
        }

        // Live Drag Edge Angle Readout Badge (shows exact magnetic snap or deviation)
        AnimatedVisibility(
            visible = draggedEdgeTiltDeg != null && !isLaserActive,
            enter = fadeIn(animationSpec = tween(100)),
            exit = fadeOut(animationSpec = tween(120)),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 12.dp)
                .testTag("crop_drag_angle_badge")
        ) {
            val angle = draggedEdgeTiltDeg ?: 0f
            val isSnapped = activeSnapGuideH != null || activeSnapGuideV != null || angle < 1.0f
            val pillColor = if (isSnapped) ScannerLevelGreen else ScannerLaserCyan
            Surface(
                color = ScannerHudSurface.copy(alpha = 0.92f),
                border = BorderStroke(1.dp, pillColor.copy(alpha = 0.78f)),
                shape = RoundedCornerShape(999.dp)
            ) {
                Text(
                    text = if (isSnapped) "Düz hizalandı • 0°" else "Kenar açısı: ${angle.roundToInt()}°",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = pillColor,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                )
            }
        }

        // Floating Laser / Perspective Correction Status Pill
        AnimatedVisibility(
            visible = laserStatusLabel.isNotBlank() && isLaserActive,
            enter = fadeIn(animationSpec = tween(160)),
            exit = fadeOut(animationSpec = tween(200)),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 12.dp)
                .testTag("crop_laser_status_pill")
        ) {
            Surface(
                color = ScannerHudSurface.copy(alpha = 0.92f),
                border = BorderStroke(1.dp, ScannerLaserCyan.copy(alpha = 0.6f)),
                shape = RoundedCornerShape(999.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CircularProgressIndicator(
                        color = ScannerLaserCyan,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = laserStatusLabel,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White
                    )
                }
            }
        }

        // Live Geometry, Format, Skew & Tap-to-Fix Crossed Corners Pill
        if (liveSummary.isConvex) {
            Surface(
                color = ScannerHudSurface.copy(alpha = 0.88f),
                border = BorderStroke(1.dp, ScannerLaserCyan.copy(alpha = 0.50f)),
                shape = RoundedCornerShape(999.dp),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 10.dp)
                    .testTag("crop_quad_status_pill")
            ) {
                Text(
                    text = formatQuadStatusPillText(liveSummary),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = ScannerLaserCyan,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                )
            }
        } else {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 2.dp)
                    .minimumInteractiveComponentSize()
                    .testTag("crop_quad_status_pill")
            ) {
                Surface(
                    color = AmberContainerDark.copy(alpha = 0.94f),
                    border = BorderStroke(1.dp, ScannerWarningAmber.copy(alpha = 0.85f)),
                    shape = RoundedCornerShape(999.dp),
                    onClick = onFixCrossedCorners
                ) {
                    Text(
                        text = formatQuadStatusPillText(liveSummary),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = ScannerWarningAmber,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }
        }
    }
}
