package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DocumentScanner
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size as ComposeSize
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.scanner.CameraGridCustomization
import com.example.scanner.CameraGridGuide
import com.example.scanner.DocumentQuad
import com.example.scanner.LivePerspectiveCropFeedback
import kotlin.math.roundToInt
import com.example.ui.screens.computeCameraContentRect
import com.example.ui.theme.CameraActiveYellow
import com.example.ui.theme.OnOpticalTealDark
import com.example.ui.theme.ScannerHudSurface
import com.example.ui.theme.ScannerLaserCyan
import com.example.ui.theme.ScannerLaserGlow
import com.example.ui.theme.ScannerLevelGreen
import com.example.ui.theme.ScannerMaskScrim
import com.example.ui.theme.ScannerWarningAmber
import com.example.ui.theme.StudioBackgroundDark

/**
 * Full-screen self-timer countdown indicator shown during hands-free 2s / 5s capture.
 * Tapping anywhere on the overlay or the cancel pill aborts the capture cleanly.
 */
@Composable
fun CameraSelfTimerCountdownOverlay(
    remainingSeconds: Int,
    progress: Float,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier
) {
    val safeProgress = progress.coerceIn(0f, 1f)
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.28f))
            .clickable(onClick = onCancel)
            .testTag("camera_timer_countdown_overlay"),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Box(
                modifier = Modifier.size(136.dp),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    color = ScannerHudSurface.copy(alpha = 0.88f),
                    shape = CircleShape,
                    modifier = Modifier.fillMaxSize()
                ) {}
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val strokeW = 7.dp.toPx()
                    drawCircle(
                        color = Color.White.copy(alpha = 0.2f),
                        style = Stroke(width = strokeW)
                    )
                    drawArc(
                        color = CameraActiveYellow,
                        startAngle = -90f,
                        sweepAngle = 360f * safeProgress,
                        useCenter = false,
                        style = Stroke(width = strokeW, cap = StrokeCap.Round)
                    )
                }
                Text(
                    text = remainingSeconds.coerceAtLeast(1).toString(),
                    style = MaterialTheme.typography.displayLarge.copy(
                        fontSize = 62.sp,
                        fontWeight = FontWeight.Bold,
                        fontFeatureSettings = "tnum"
                    ),
                    color = Color.White
                )
            }

            Surface(
                onClick = onCancel,
                color = ScannerHudSurface.copy(alpha = 0.92f),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.3f)),
                shape = RoundedCornerShape(999.dp),
                modifier = Modifier
                    .defaultMinSize(minWidth = 96.dp, minHeight = 48.dp)
                    .testTag("camera_timer_cancel_button")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Zamanlayıcıyı iptal et",
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "İptal",
                        style = MaterialTheme.typography.labelLarge,
                        color = Color.White,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}

/**
 * Error banner card with Retry and Gallery fallback actions displayed if CameraX bind or capture fails.
 */
@Composable
fun CameraErrorRetryCard(
    errorMessage: String,
    onRetry: () -> Unit,
    onPickFromGallery: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.96f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.5f)),
        shape = RoundedCornerShape(16.dp),
        shadowElevation = 6.dp,
        modifier = modifier
            .padding(horizontal = 24.dp)
            .testTag("camera_error_retry_card")
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.ErrorOutline,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onErrorContainer,
                modifier = Modifier.size(32.dp)
            )
            Text(
                text = errorMessage,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onErrorContainer,
                textAlign = TextAlign.Center
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Button(
                    onClick = onRetry,
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("camera_retry_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Tekrar Dene")
                }
                OutlinedButton(
                    onClick = onPickFromGallery,
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("camera_error_gallery_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PhotoLibrary,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Galeriden Seç")
                }
            }
        }
    }
}

/**
 * Live document edge polygon, animated corner brackets, laser sweep beam, and adaptive grid overlay.
 */
@Composable
fun LiveDocumentOverlay(
    quad: DocumentQuad?,
    detected: Boolean,
    isAutoEdgeEnabled: Boolean,
    autoCaptureProgress: Float,
    gridGuide: CameraGridGuide,
    showSpiritLevel: Boolean,
    isIdMode: Boolean,
    isBookMode: Boolean,
    isLowLight: Boolean,
    rollDegrees: Float,
    pitchDegrees: Float,
    isLevel: Boolean,
    perspectiveBalance: Float,
    frameAspect: Float,
    modifier: Modifier = Modifier,
    gridCustomization: CameraGridCustomization = CameraGridCustomization(),
    cropFeedback: LivePerspectiveCropFeedback? = null
) {
    val restingQuad = remember { cameraRestingGuideQuad() }
    val isDetectedVisible = detected && quad != null
    val targetQuad = if (detected && quad != null) quad else restingQuad
    var snapPulseTrigger by remember { mutableIntStateOf(0) }
    var wasDetected by remember { mutableStateOf(false) }
    LaunchedEffect(isDetectedVisible) {
        if (isDetectedVisible && !wasDetected) {
            snapPulseTrigger++
        }
        wasDetected = isDetectedVisible
    }
    val animatedQuadState = rememberAnimatedDocumentQuadState(
        targetQuad = targetQuad,
        isLiveCamera = true,
        instant = false,
        pulseTrigger = snapPulseTrigger
    )
    val overlayAlpha by animateFloatAsState(
        targetValue = if (isDetectedVisible) 1f else 0f,
        animationSpec = tween(durationMillis = if (isDetectedVisible) 150 else 220),
        label = "detectedQuadAlpha"
    )

    val laserTransition = rememberInfiniteTransition(label = "cameraLaserSweep")
    val sweepFraction by laserTransition.animateFloat(
        initialValue = 0.04f,
        targetValue = 0.96f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1500, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "cameraSweepFraction"
    )
    val cornerBreathFraction by laserTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1750, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "cornerBreathFraction"
    )
    val hasClippedText = cropFeedback?.hasClippedTextRisk == true
    val isStrongLock = detected && !hasClippedText && (
        (isLevel && perspectiveBalance >= 0.72f && autoCaptureProgress >= 0.35f) ||
            (cropFeedback?.isReadyToCropCleanly == true)
        )
    val activeGuideColor by animateColorAsState(
        targetValue = when {
            detected && hasClippedText -> ScannerWarningAmber
            isStrongLock -> ScannerLevelGreen
            isLowLight && !detected -> ScannerWarningAmber
            else -> ScannerLaserCyan
        },
        animationSpec = tween(durationMillis = 240),
        label = "activeGuideColor"
    )

    Canvas(modifier = modifier) {
        val contentRect = computeCameraContentRect(
            viewWidth = size.width,
            viewHeight = size.height,
            frameAspect = frameAspect,
            isFitCenter = true
        )
        val cLeft = contentRect.left
        val cTop = contentRect.top
        val w = contentRect.width
        val h = contentRect.height
        val visibilitySpec = computeGridOverlayVisibilitySpec(
            isLowLight = isLowLight,
            isPerspectiveLevel = isLevel,
            defaultAccent = ScannerLaserCyan
        )
        val cornerSpec = computeAnimatedCornerFrameSpec(
            baseLegLengthPx = 22.dp.toPx(),
            breathFraction = cornerBreathFraction,
            lockProgress = autoCaptureProgress,
            isLowLight = isLowLight,
            detected = detected
        )

        drawViewfinderAlignmentGrid(
            gridGuide = gridGuide,
            contentLeft = cLeft,
            contentTop = cTop,
            contentWidth = w,
            contentHeight = h,
            visibilitySpec = visibilitySpec,
            cornerSpec = cornerSpec,
            isLowLight = isLowLight,
            rollDegrees = rollDegrees,
            pitchDegrees = pitchDegrees,
            isLevel = isLevel,
            showSpiritLevel = showSpiritLevel,
            customization = gridCustomization
        )

        if (isBookMode) {
            val bLeft = cLeft + w * 0.04f
            val bTop = cTop + h * 0.12f
            val bWidth = w * 0.92f
            val bHeight = h * 0.76f
            val centerX = bLeft + bWidth / 2f
            drawLine(
                color = activeGuideColor.copy(alpha = 0.9f),
                start = Offset(centerX, bTop),
                end = Offset(centerX, bTop + bHeight),
                strokeWidth = 2.5.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(20f, 14f))
            )
            drawRect(
                color = activeGuideColor.copy(alpha = 0.48f),
                topLeft = Offset(bLeft, bTop),
                size = ComposeSize(bWidth, bHeight),
                style = Stroke(width = 1.6.dp.toPx())
            )
            drawAnimatedCornerBrackets(
                corners = listOf(
                    Offset(bLeft, bTop),
                    Offset(bLeft + bWidth, bTop),
                    Offset(bLeft + bWidth, bTop + bHeight),
                    Offset(bLeft, bTop + bHeight)
                ),
                spec = cornerSpec,
                bracketColor = Color.White,
                glowColor = activeGuideColor
            )
        }

        if (isIdMode) {
            val boxW = w * 0.86f
            val boxH = boxW / 1.586f
            val left = cLeft + (w - boxW) / 2f
            val top = cTop + (h - boxH) / 2f
            drawRect(
                color = activeGuideColor.copy(alpha = 0.72f),
                topLeft = Offset(left, top),
                size = ComposeSize(boxW, boxH),
                style = Stroke(
                    width = 2.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(18f, 12f))
                )
            )
            drawAnimatedCornerBrackets(
                corners = listOf(
                    Offset(left, top),
                    Offset(left + boxW, top),
                    Offset(left + boxW, top + boxH),
                    Offset(left, top + boxH)
                ),
                spec = cornerSpec,
                bracketColor = Color.White,
                glowColor = activeGuideColor
            )
        }

        if (overlayAlpha > 0.01f) {
            val animQuad = animatedQuadState.value
            val snapPulse = animatedQuadState.snapPulse.value
            val p1 = Offset(cLeft + animQuad.topLeft.x * w, cTop + animQuad.topLeft.y * h)
            val p2 = Offset(cLeft + animQuad.topRight.x * w, cTop + animQuad.topRight.y * h)
            val p3 = Offset(cLeft + animQuad.bottomRight.x * w, cTop + animQuad.bottomRight.y * h)
            val p4 = Offset(cLeft + animQuad.bottomLeft.x * w, cTop + animQuad.bottomLeft.y * h)

            val path = Path().apply {
                moveTo(p1.x, p1.y)
                lineTo(p2.x, p2.y)
                lineTo(p3.x, p3.y)
                lineTo(p4.x, p4.y)
                close()
            }

            // Outside-crop exclusion mask so users see precisely what perspective correction trims away
            val outsideMask = Path().apply {
                fillType = PathFillType.EvenOdd
                addRect(androidx.compose.ui.geometry.Rect(cLeft, cTop, cLeft + w, cTop + h))
                moveTo(p1.x, p1.y)
                lineTo(p2.x, p2.y)
                lineTo(p3.x, p3.y)
                lineTo(p4.x, p4.y)
                close()
            }
            drawPath(
                path = outsideMask,
                color = Color.Black.copy(alpha = 0.42f * overlayAlpha)
            )

            // Subtle ML Kit detected text bounding boxes & clipped-edge warning indicators
            val textBlocks = cropFeedback?.textBlockBoxes.orEmpty()
            if (textBlocks.isNotEmpty()) {
                val textDash = PathEffect.dashPathEffect(floatArrayOf(8f, 6f))
                textBlocks.forEach { box ->
                    val bx = cLeft + box.left * w
                    val by = cTop + box.top * h
                    val bw = (box.width * w).coerceAtLeast(2f)
                    val bh = (box.height * h).coerceAtLeast(2f)
                    val boxColor = if (box.isClippedRisk) {
                        ScannerWarningAmber.copy(alpha = 0.92f * overlayAlpha)
                    } else {
                        ScannerLaserCyan.copy(alpha = 0.42f * overlayAlpha)
                    }
                    if (box.isClippedRisk) {
                        drawRect(
                            color = ScannerWarningAmber.copy(alpha = 0.16f * overlayAlpha),
                            topLeft = Offset(bx, by),
                            size = ComposeSize(bw, bh)
                        )
                    }
                    drawRect(
                        color = boxColor,
                        topLeft = Offset(bx, by),
                        size = ComposeSize(bw, bh),
                        style = Stroke(
                            width = (if (box.isClippedRisk) 2.dp else 1.dp).toPx(),
                            pathEffect = if (box.isClippedRisk) null else textDash
                        )
                    )
                }
            }

            // Fill translucent highlight inside detected document (with snap lock-in flash)
            val baseFill = when {
                hasClippedText -> ScannerWarningAmber.copy(alpha = 0.10f)
                isStrongLock -> ScannerLevelGreen.copy(alpha = 0.14f)
                else -> ScannerLaserGlow
            }
            drawPath(
                path = path,
                color = baseFill.copy(alpha = ((baseFill.alpha + 0.18f * snapPulse) * overlayAlpha).coerceIn(0f, 0.55f))
            )
            // Outer glow stroke (stronger in low light and during magnetic snap)
            drawPath(
                path = path,
                color = activeGuideColor.copy(alpha = ((if (isLowLight) 0.48f else 0.35f) + 0.25f * snapPulse) * overlayAlpha),
                style = Stroke(width = ((if (isLowLight) 10f else 8f) + 5f * snapPulse).dp.toPx())
            )
            // Crisp laser border
            drawPath(
                path = path,
                color = activeGuideColor.copy(alpha = overlayAlpha),
                style = Stroke(width = (2.6f + 1.8f * snapPulse).dp.toPx())
            )

            // Always show subtle interior perspective mesh on detected doc for tilt/skew clarity
            val meshAlpha = ((0.16f + 0.18f * perspectiveBalance + 0.24f * autoCaptureProgress) * overlayAlpha)
                .coerceIn(0f, 0.56f)
            drawQuadLaserAndMesh(
                p1 = p1,
                p2 = p2,
                p3 = p3,
                p4 = p4,
                sweepFraction = sweepFraction,
                showPerspectiveMesh = true,
                accentColor = activeGuideColor.copy(alpha = overlayAlpha),
                meshAlpha = meshAlpha,
                beamIntensity = (if (isLowLight) 1f else 0.92f) * overlayAlpha,
                drawCornerBrackets = false
            )

            // Animated glowing corner finder brackets around the live quad
            drawAnimatedCornerBrackets(
                corners = listOf(p1, p2, p3, p4),
                spec = cornerSpec,
                bracketColor = Color.White.copy(alpha = overlayAlpha),
                glowColor = activeGuideColor.copy(alpha = overlayAlpha)
            )

            // Corner nodes with lock pulse ring + expanding magnetic snap ripple
            val lockRingRadius = (10f + 5f * autoCaptureProgress + 2f * cornerBreathFraction).dp.toPx()
            val snapRippleRadius = (12f + (1f - snapPulse) * 20f).dp.toPx()
            listOf(p1, p2, p3, p4).forEach { corner ->
                if (snapPulse > 0.02f) {
                    drawCircle(
                        color = activeGuideColor.copy(alpha = 0.62f * snapPulse * overlayAlpha),
                        radius = snapRippleRadius,
                        center = corner,
                        style = Stroke(width = 2.2.dp.toPx())
                    )
                }
                drawCircle(
                    color = activeGuideColor.copy(alpha = (0.28f + 0.28f * autoCaptureProgress) * overlayAlpha),
                    radius = lockRingRadius,
                    center = corner
                )
                drawCircle(color = activeGuideColor.copy(alpha = overlayAlpha), radius = 6.5.dp.toPx(), center = corner)
                drawCircle(color = Color.White.copy(alpha = overlayAlpha), radius = 3.2.dp.toPx(), center = corner)
            }
        }
        if (!isDetectedVisible && isAutoEdgeEnabled && !isBookMode && !isIdMode) {
            // Animated breathing corner guides aligned inside the full 4:3 frame
            val insetShift = cornerSpec.insetFractionOffset
            val left = cLeft + w * (0.06f + insetShift)
            val right = cLeft + w * (0.94f - insetShift)
            val top = cTop + h * (0.07f + insetShift)
            val bottom = cTop + h * (0.93f - insetShift)

            // Subtle peripheral scrim outside target region so corner guides stand out in low light
            val scrimAlpha = if (isLowLight) 0.34f else 0.16f
            drawRect(color = Color.Black.copy(alpha = scrimAlpha), topLeft = Offset(cLeft, cTop), size = ComposeSize(w, (top - cTop).coerceAtLeast(0f)))
            drawRect(color = Color.Black.copy(alpha = scrimAlpha), topLeft = Offset(cLeft, bottom), size = ComposeSize(w, ((cTop + h) - bottom).coerceAtLeast(0f)))
            drawRect(color = Color.Black.copy(alpha = scrimAlpha), topLeft = Offset(cLeft, top), size = ComposeSize((left - cLeft).coerceAtLeast(0f), (bottom - top).coerceAtLeast(0f)))
            drawRect(color = Color.Black.copy(alpha = scrimAlpha), topLeft = Offset(right, top), size = ComposeSize(((cLeft + w) - right).coerceAtLeast(0f), (bottom - top).coerceAtLeast(0f)))

            // Faint perimeter guide box to anchor perspective boundaries
            drawRect(
                color = activeGuideColor.copy(alpha = if (isLowLight) 0.32f else 0.18f),
                topLeft = Offset(left, top),
                size = ComposeSize(right - left, bottom - top),
                style = Stroke(
                    width = 1.1.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 12f))
                )
            )

            // Laser sweep beam inside active corner zone
            val sweepY = top + (bottom - top) * sweepFraction
            drawLaserSweepBeam(
                start = Offset(left, sweepY),
                end = Offset(right, sweepY),
                bandHalfWidthPx = if (isLowLight) 26.dp.toPx() else 22.dp.toPx(),
                accentColor = activeGuideColor,
                intensity = if (isLowLight) 0.78f else 0.58f
            )

            // Animated L-shaped corner brackets + subtle midpoint alignment ticks
            val searchCorners = listOf(
                Offset(left, top),
                Offset(right, top),
                Offset(right, bottom),
                Offset(left, bottom)
            )
            drawAnimatedCornerBrackets(
                corners = searchCorners,
                spec = cornerSpec,
                bracketColor = if (isLowLight) Color.White else activeGuideColor.copy(alpha = 0.92f),
                glowColor = activeGuideColor
            )
            searchCorners.forEach { pt ->
                drawCircle(
                    color = activeGuideColor.copy(alpha = 0.45f + 0.35f * cornerBreathFraction),
                    radius = (3.dp + (1.5f * cornerBreathFraction).dp).toPx(),
                    center = pt
                )
            }

            // Mid-edge ticks for quick rectangular framing
            val midTick = 8.dp.toPx()
            val midX = (left + right) * 0.5f
            val midY = (top + bottom) * 0.5f
            val tickColor = activeGuideColor.copy(alpha = if (isLowLight) 0.75f else 0.45f)
            drawLine(tickColor, Offset(midX - midTick, top), Offset(midX + midTick, top), strokeWidth = 1.6.dp.toPx(), cap = StrokeCap.Round)
            drawLine(tickColor, Offset(midX - midTick, bottom), Offset(midX + midTick, bottom), strokeWidth = 1.6.dp.toPx(), cap = StrokeCap.Round)
            drawLine(tickColor, Offset(left, midY - midTick), Offset(left, midY + midTick), strokeWidth = 1.6.dp.toPx(), cap = StrokeCap.Round)
            drawLine(tickColor, Offset(right, midY - midTick), Offset(right, midY + midTick), strokeWidth = 1.6.dp.toPx(), cap = StrokeCap.Round)
        }
    }
}

/**
 * Permission prompt screen shown before the camera hardware permission is granted.
 */
@Composable
fun CameraPermissionFallback(
    onRequestPermission: () -> Unit,
    onPickFromGallery: () -> Unit,
    onClose: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(StudioBackgroundDark)
    ) {
        Image(
            painter = painterResource(id = R.drawable.img_scan_hero_1797661229383),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            alpha = 0.45f,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(ScannerMaskScrim)
        )

        IconButton(
            onClick = onClose,
            modifier = Modifier
                .statusBarsPadding()
                .padding(12.dp)
                .align(Alignment.TopStart)
        ) {
            Icon(Icons.Rounded.Close, contentDescription = "Kapat", tint = Color.White)
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Surface(
                color = ScannerLaserCyan.copy(alpha = 0.16f),
                shape = RoundedCornerShape(24.dp),
                border = BorderStroke(1.dp, ScannerLaserCyan.copy(alpha = 0.5f)),
                modifier = Modifier.size(80.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.DocumentScanner,
                        contentDescription = null,
                        tint = ScannerLaserCyan,
                        modifier = Modifier.size(40.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.height(22.dp))
            Text(
                text = stringResource(R.string.camera_permission_title),
                style = MaterialTheme.typography.headlineMedium,
                color = Color.White,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = stringResource(R.string.camera_permission_desc),
                style = MaterialTheme.typography.bodyLarge,
                color = Color.White.copy(alpha = 0.8f),
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(28.dp))
            Button(
                onClick = onRequestPermission,
                colors = ButtonDefaults.buttonColors(
                    containerColor = ScannerLaserCyan,
                    contentColor = OnOpticalTealDark
                ),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("grant_camera_permission_button")
            ) {
                Text(
                    text = stringResource(R.string.camera_grant_permission),
                    style = MaterialTheme.typography.labelLarge
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            OutlinedButton(
                onClick = onPickFromGallery,
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.4f)),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("fallback_gallery_button")
            ) {
                Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, tint = Color.White)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.camera_pick_from_gallery),
                    color = Color.White,
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
    }
}

/**
 * Compact floating preview badge showing the exact estimated rectified page proportions,
 * perspective skew angle, kept frame percentage, and ML Kit text-clipping status.
 */
@Composable
fun CameraCropPreviewBadge(
    feedback: LivePerspectiveCropFeedback,
    modifier: Modifier = Modifier
) {
    val accentColor = when {
        feedback.hasClippedTextRisk -> ScannerWarningAmber
        feedback.isReadyToCropCleanly -> ScannerLevelGreen
        else -> ScannerLaserCyan
    }
    Surface(
        color = ScannerHudSurface.copy(alpha = 0.90f),
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.72f)),
        shape = RoundedCornerShape(14.dp),
        modifier = modifier.testTag("camera_crop_preview_badge")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Live miniature rectified output wireframe matched to exact estimated aspect ratio
            Canvas(modifier = Modifier.size(width = 24.dp, height = 28.dp)) {
                val ratioHOverW = feedback.estimatedOutputAspectHeightOverWidth.coerceIn(0.45f, 2.2f)
                val maxW = size.width - 2.dp.toPx()
                val maxH = size.height - 2.dp.toPx()
                val rectW: Float
                val rectH: Float
                if (ratioHOverW >= maxH / maxW) {
                    rectH = maxH
                    rectW = (maxH / ratioHOverW).coerceAtLeast(6.dp.toPx())
                } else {
                    rectW = maxW
                    rectH = (maxW * ratioHOverW).coerceAtLeast(6.dp.toPx())
                }
                val rx = (size.width - rectW) * 0.5f
                val ry = (size.height - rectH) * 0.5f
                drawRect(
                    color = accentColor.copy(alpha = 0.22f),
                    topLeft = Offset(rx, ry),
                    size = ComposeSize(rectW, rectH)
                )
                drawRect(
                    color = accentColor,
                    topLeft = Offset(rx, ry),
                    size = ComposeSize(rectW, rectH),
                    style = Stroke(width = 1.5.dp.toPx())
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                Text(
                    text = "${feedback.paperFormatLabel} • %${feedback.coveragePercent}",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
                val skewLabel = if (feedback.skewDegrees < 2.5f) {
                    "Dik açı"
                } else {
                    "Eğim: ${feedback.skewDegrees.roundToInt()}°"
                }
                val textStatus = when {
                    feedback.hasClippedTextRisk -> " • Metin kenarda!"
                    feedback.textBlockBoxes.isNotEmpty() -> " • Metin içeride"
                    else -> ""
                }
                Text(
                    text = "$skewLabel$textStatus",
                    style = MaterialTheme.typography.labelSmall,
                    color = accentColor,
                    maxLines = 1
                )
            }
        }
    }
}

