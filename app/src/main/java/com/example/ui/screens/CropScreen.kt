package com.example.ui.screens

import android.graphics.Bitmap
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.automirrored.rounded.Redo
import androidx.compose.material.icons.automirrored.rounded.RotateRight
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CropFree
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.GridOn
import androidx.compose.material.icons.rounded.RoundedCorner
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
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
import androidx.compose.ui.geometry.Size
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
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.scanner.DocumentEdgeDetector
import com.example.scanner.DocumentQuad
import com.example.scanner.NormPoint
import com.example.scanner.PendingScanPage
import com.example.scanner.ScanFilter
import com.example.ui.components.CropFineTuneOverlayBar
import com.example.ui.components.CropModeToggleBar
import com.example.ui.components.LivePerspectivePreviewStage
import com.example.ui.components.PendingPagesQuickStrip
import com.example.ui.components.QuadCorner
import com.example.ui.components.QuadHistoryState
import com.example.ui.components.ScannerHapticCue
import com.example.ui.components.ZoomableDocumentContainer
import com.example.ui.components.autoOrderQuadCorners
import com.example.ui.components.bilinearInterpolateQuad
import com.example.ui.components.computeBatchCropSummary
import com.example.ui.components.computeQuadAspectSummary
import com.example.ui.components.computeQuadEdgeMidpoints
import com.example.ui.components.computeQuadEdgeTiltDegrees
import com.example.ui.components.computeScaledHitRadius
import com.example.ui.components.drawQuadLaserAndMesh
import com.example.ui.components.evaluateCropSkewWarning
import com.example.ui.components.formatBatchCropSummaryLabel
import com.example.ui.components.formatQuadStatusPillText
import com.example.ui.components.formatQuadTiltBadgeLabel
import com.example.ui.components.getCornerPoint
import com.example.ui.components.insetQuadUniform
import com.example.ui.components.isPointInsideQuad
import com.example.ui.components.nudgeQuadCorner
import com.example.ui.components.performScannerHaptic
import com.example.ui.components.rememberAnimatedDocumentQuadState
import com.example.ui.components.pushQuadHistory
import com.example.ui.components.rectifyQuadBounds
import com.example.ui.components.redoQuadHistory
import com.example.ui.components.snapCornerToImageEdges
import com.example.ui.components.translateQuadInBounds
import com.example.ui.components.undoQuadHistory
import com.example.ui.theme.AmberContainerDark
import com.example.ui.theme.OnOpticalTealDark
import com.example.ui.theme.OnOpticalTealContainerLight
import com.example.ui.theme.ScannerHudSurface
import com.example.ui.theme.ScannerLaserCyan
import com.example.ui.theme.ScannerLaserGlow
import com.example.ui.theme.ScannerWarningAmber
import com.example.ui.theme.StudioBackgroundDark
import com.example.viewmodel.AiCornerUiState
import com.example.viewmodel.CropEditorState
import kotlinx.coroutines.delay
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.roundToInt

@Composable
fun CropScreen(
    state: CropEditorState,
    pendingPages: List<PendingScanPage> = emptyList(),
    activePageIndex: Int = 0,
    onSelectPage: (Int) -> Unit = {},
    onMovePage: (Int, Int) -> Unit = { _, _ -> },
    onDeletePage: (Int) -> Unit = {},
    onAddPage: (() -> Unit)? = null,
    onQuadChange: (DocumentQuad) -> Unit,
    onRunAiDetect: () -> Unit,
    onSnapOnDevice: () -> Unit,
    onSnapAllPages: (() -> Unit)? = null,
    onFullFrame: () -> Unit,
    onRotate90: () -> Unit,
    onSplitBookSpread: () -> Unit = {},
    onToggleAutoDeskew: () -> Unit = {},
    onSelectFilter: (ScanFilter) -> Unit = {},
    onOneTapFixAndProceed: () -> Unit = {},
    onConfirmCrop: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    val view = LocalView.current
    val haptic = LocalHapticFeedback.current
    val isEdgeDetecting = state.isAutoDetectingEdges || state.aiState is AiCornerUiState.Analyzing
    var lockSweepPulse by remember { mutableStateOf(false) }
    var lastAiState by remember { mutableStateOf(state.aiState) }
    var wasAutoDetectingEdges by remember { mutableStateOf(state.isAutoDetectingEdges) }
    var quadBeforeAutoDetect by remember { mutableStateOf(state.quad) }
    var wasWarping by remember { mutableStateOf(state.isWarping) }

    // Manual 4-corner adjustment UI state
    var isPreviewMode by remember { mutableStateOf(false) }
    var showGridOverlay by remember { mutableStateOf(true) }
    var showFineTunePanel by remember { mutableStateOf(false) }
    var selectedCorner by remember { mutableStateOf(QuadCorner.TOP_LEFT) }
    var ultraFineStep by remember { mutableStateOf(false) }
    var isDraggingQuad by remember { mutableStateOf(false) }
    var cropZoomScale by remember(state.sourcePath, activePageIndex, state.rotationDegrees) {
        mutableFloatStateOf(1f)
    }

    // Local undo/redo history keyed per active page so switching pages starts cleanly
    val historyKey = remember(state.sourcePath, activePageIndex, state.rotationDegrees) {
        "${state.sourcePath}_${activePageIndex}_${state.rotationDegrees}"
    }
    var historyState by remember(historyKey) { mutableStateOf(QuadHistoryState(current = state.quad)) }
    var suppressNextHistorySync by remember(historyKey) { mutableStateOf(false) }

    // Sync external quad mutations (AI detect, on-device auto-snap, full frame) into history
    LaunchedEffect(state.quad, isDraggingQuad) {
        if (isDraggingQuad) return@LaunchedEffect
        if (suppressNextHistorySync) {
            suppressNextHistorySync = false
            return@LaunchedEffect
        }
        if (!state.quad.isRoughlyEqual(historyState.current, threshold = 0.0008f)) {
            historyState = pushQuadHistory(historyState, state.quad)
        }
    }

    fun commitQuadWithHistory(next: DocumentQuad, hapticCue: ScannerHapticCue? = ScannerHapticCue.CORNER_GRAB) {
        val safe = next.coerceInBounds()
        historyState = pushQuadHistory(historyState, safe)
        suppressNextHistorySync = true
        if (hapticCue != null) performScannerHaptic(view, haptic, hapticCue)
        onQuadChange(safe)
    }

    fun handleUndo() {
        if (!historyState.canUndo) return
        val nextHistory = undoQuadHistory(historyState)
        historyState = nextHistory
        suppressNextHistorySync = true
        performScannerHaptic(view, haptic, ScannerHapticCue.CORNER_GRAB)
        onQuadChange(nextHistory.current)
    }

    fun handleRedo() {
        if (!historyState.canRedo) return
        val nextHistory = redoQuadHistory(historyState)
        historyState = nextHistory
        suppressNextHistorySync = true
        performScannerHaptic(view, haptic, ScannerHapticCue.CORNER_GRAB)
        onQuadChange(nextHistory.current)
    }

    LaunchedEffect(state.aiState) {
        val current = state.aiState
        if (current is AiCornerUiState.Detected && current != lastAiState) {
            performScannerHaptic(view, haptic, ScannerHapticCue.EDGE_LOCK)
            lockSweepPulse = true
            delay(650L)
            lockSweepPulse = false
        }
        lastAiState = current
    }

    LaunchedEffect(state.isAutoDetectingEdges, state.quad) {
        if (state.isAutoDetectingEdges && !wasAutoDetectingEdges) {
            quadBeforeAutoDetect = state.quad
        } else if (!state.isAutoDetectingEdges && wasAutoDetectingEdges) {
            if (!state.quad.isRoughlyEqual(quadBeforeAutoDetect, threshold = 0.01f)) {
                performScannerHaptic(view, haptic, ScannerHapticCue.EDGE_LOCK)
                lockSweepPulse = true
                delay(550L)
                lockSweepPulse = false
            }
        }
        wasAutoDetectingEdges = state.isAutoDetectingEdges
    }

    LaunchedEffect(state.isWarping) {
        if (state.isWarping && !wasWarping) {
            performScannerHaptic(view, haptic, ScannerHapticCue.PERSPECTIVE_START)
        }
        wasWarping = state.isWarping
    }

    val laserStatusLabel = remember(state.isWarping, state.isAutoDetectingEdges, state.aiState, state.perspectivePhaseLabel) {
        when {
            state.perspectivePhaseLabel.isNotBlank() -> state.perspectivePhaseLabel
            state.isWarping -> "Perspektif düzeltiliyor…"
            state.aiState is AiCornerUiState.Analyzing -> "YZ belge köşelerini tarıyor…"
            state.isAutoDetectingEdges -> "Belge kenarları taranıyor…"
            else -> ""
        }
    }

    val aspectSummary = remember(state.quad, state.bitmap) {
        val bmp = state.bitmap
        computeQuadAspectSummary(
            quad = state.quad,
            imageWidth = bmp?.width ?: 1000,
            imageHeight = bmp?.height ?: 1400
        )
    }
    val perspectiveBalance = remember(state.quad) {
        DocumentEdgeDetector.evaluateQuadPerspectiveBalance(state.quad)
    }
    val skewWarning = remember(aspectSummary, perspectiveBalance) {
        evaluateCropSkewWarning(aspectSummary, perspectiveBalance)
    }
    val quadTiltDegrees = remember(state.quad) {
        computeQuadEdgeTiltDegrees(state.quad)
    }
    val quadTiltLabel = remember(quadTiltDegrees) {
        formatQuadTiltBadgeLabel(quadTiltDegrees)
    }
    val batchCropSummaryLabel = remember(pendingPages) {
        formatBatchCropSummaryLabel(computeBatchCropSummary(pendingPages))
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(StudioBackgroundDark)
    ) {
        // Top Header with Undo/Redo & Perspective Grid toggle
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 4.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier.testTag("crop_back_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Geri",
                    tint = Color.White
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.crop_title),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = if (pendingPages.size > 1) {
                        "S.${activePageIndex + 1}/${pendingPages.size} • $batchCropSummaryLabel"
                    } else {
                        "4 köşe veya kenarı sürükleyip ince ayar yapın"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.65f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Surface(
                color = ScannerHudSurface,
                border = BorderStroke(
                    1.dp,
                    if (quadTiltDegrees >= 4.0f) ScannerWarningAmber.copy(alpha = 0.8f) else ScannerLaserCyan.copy(alpha = 0.6f)
                ),
                shape = RoundedCornerShape(999.dp),
                modifier = Modifier
                    .padding(end = 4.dp)
                    .testTag("crop_tilt_angle_badge")
            ) {
                Text(
                    text = quadTiltLabel,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = if (quadTiltDegrees >= 4.0f) ScannerWarningAmber else ScannerLaserCyan,
                    maxLines = 1,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
            IconButton(
                onClick = ::handleUndo,
                enabled = historyState.canUndo && !state.isWarping,
                modifier = Modifier.testTag("crop_undo_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.Undo,
                    contentDescription = "Son köşe değişikliğini geri al",
                    tint = if (historyState.canUndo) Color.White else Color.White.copy(alpha = 0.30f),
                    modifier = Modifier.size(21.dp)
                )
            }
            IconButton(
                onClick = ::handleRedo,
                enabled = historyState.canRedo && !state.isWarping,
                modifier = Modifier.testTag("crop_redo_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.Redo,
                    contentDescription = "Köşe değişikliğini yinele",
                    tint = if (historyState.canRedo) Color.White else Color.White.copy(alpha = 0.30f),
                    modifier = Modifier.size(21.dp)
                )
            }
            IconButton(
                onClick = { showGridOverlay = !showGridOverlay },
                enabled = !isPreviewMode,
                modifier = Modifier.testTag("crop_grid_toggle")
            ) {
                Icon(
                    imageVector = Icons.Rounded.GridOn,
                    contentDescription = if (showGridOverlay) "Perspektif ızgarasını gizle" else "Perspektif ızgarasını göster",
                    tint = when {
                        isPreviewMode -> Color.White.copy(alpha = 0.28f)
                        showGridOverlay -> ScannerLaserCyan
                        else -> Color.White.copy(alpha = 0.70f)
                    },
                    modifier = Modifier.size(21.dp)
                )
            }
        }

        // Mode Switch: Interactive 4-Corner Adjust vs Live Perspective Preview
        CropModeToggleBar(
            isPreviewMode = isPreviewMode,
            enabled = state.bitmap != null && !state.isLoadingImage && !state.isWarping,
            onSelectMode = { preview ->
                isPreviewMode = preview
                performScannerHaptic(view, haptic, ScannerHapticCue.CORNER_GRAB)
            },
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp)
        )

        // AI Status Banner
        AiDetectionStatusBanner(
            aiState = state.aiState,
            onRetryAi = onRunAiDetect
        )

        // Perspective Skew Warning Banner with 1-tap straighten
        AnimatedVisibility(
            visible = skewWarning != null && !isPreviewMode && !state.isWarping && state.bitmap != null,
            enter = fadeIn(tween(150)) + expandVertically(spring(stiffness = 380f)),
            exit = fadeOut(tween(120)) + shrinkVertically(spring(stiffness = 380f))
        ) {
            skewWarning?.let { warning ->
                val accent = if (warning.isSevere) ScannerWarningAmber else ScannerLaserCyan
                Surface(
                    color = if (warning.isSevere) AmberContainerDark.copy(alpha = 0.85f) else ScannerHudSurface,
                    border = BorderStroke(1.dp, accent.copy(alpha = 0.65f)),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp)
                        .testTag("crop_skew_warning_banner")
                ) {
                    Row(
                        modifier = Modifier.padding(start = 12.dp, end = 6.dp, top = 4.dp, bottom = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ErrorOutline,
                            contentDescription = null,
                            tint = accent,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = warning.message,
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = "Düzleştir",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = accent,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(8.dp))
                                .clickable {
                                    commitQuadWithHistory(rectifyQuadBounds(state.quad), ScannerHapticCue.EDGE_LOCK)
                                }
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                                .testTag("crop_skew_straighten_action")
                        )
                    }
                }
            }
        }

        // Interactive Crop Canvas or Live Warped Preview
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 6.dp),
            contentAlignment = Alignment.Center
        ) {
            val activeBitmap = state.bitmap
            when {
                state.isLoadingImage || activeBitmap == null -> {
                    CircularProgressIndicator(color = ScannerLaserCyan)
                }
                isPreviewMode -> {
                    val activeFilter = pendingPages.getOrNull(activePageIndex)?.filter ?: ScanFilter.ORIGINAL
                    LivePerspectivePreviewStage(
                        sourceBitmap = activeBitmap,
                        quad = state.quad,
                        summary = aspectSummary,
                        selectedFilter = activeFilter,
                        onSelectFilter = onSelectFilter,
                        onBackToAdjust = { isPreviewMode = false }
                    )
                }
                else -> {
                    ZoomableDocumentContainer(
                        resetKey = Triple(state.sourcePath, activePageIndex, state.rotationDegrees),
                        maxScale = 4.5f,
                        doubleTapScale = 2.4f,
                        enableSingleFingerPan = !isDraggingQuad,
                        showZoomControlsOverlay = true,
                        controlsPadding = PaddingValues(10.dp),
                        testTagPrefix = "crop_adjust_zoom",
                        onScaleChange = { cropZoomScale = it },
                        modifier = Modifier.fillMaxSize()
                    ) {
                        InteractiveQuadCropper(
                            bitmap = activeBitmap,
                            quad = state.quad,
                            selectedCorner = selectedCorner,
                            showGridOverlay = showGridOverlay,
                            isEdgeScanning = isEdgeDetecting || lockSweepPulse,
                            isWarpingPerspective = state.isWarping,
                            laserStatusLabel = laserStatusLabel,
                            zoomScale = cropZoomScale,
                            onSelectCorner = { selectedCorner = it },
                            onDragStateChange = { dragging ->
                                isDraggingQuad = dragging
                            },
                            onCommitQuad = { committed ->
                                commitQuadWithHistory(committed, hapticCue = null)
                            },
                            onFixCrossedCorners = {
                                commitQuadWithHistory(autoOrderQuadCorners(state.quad), ScannerHapticCue.EDGE_LOCK)
                            },
                            onHandleGrabHaptic = {
                                performScannerHaptic(view, haptic, ScannerHapticCue.CORNER_GRAB)
                            },
                            onQuadChange = onQuadChange,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }
            }
        }

        // Precision 4-Corner Micro-Nudge Panel (collapsible)
        AnimatedVisibility(
            visible = showFineTunePanel && !isPreviewMode && state.bitmap != null,
            enter = fadeIn(tween(150)) + expandVertically(spring(stiffness = 380f)),
            exit = fadeOut(tween(120)) + shrinkVertically(spring(stiffness = 380f)),
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp)
        ) {
            CropFineTuneOverlayBar(
                quad = state.quad,
                selectedCorner = selectedCorner,
                ultraFineStep = ultraFineStep,
                enabled = !state.isWarping && !state.isLoadingImage,
                onSelectCorner = { corner ->
                    selectedCorner = corner
                    performScannerHaptic(view, haptic, ScannerHapticCue.CORNER_GRAB)
                },
                onToggleStepPrecision = {
                    ultraFineStep = !ultraFineStep
                    performScannerHaptic(view, haptic, ScannerHapticCue.CORNER_GRAB)
                },
                onNudgeCorner = { dx, dy ->
                    commitQuadWithHistory(
                        nudgeQuadCorner(state.quad, selectedCorner, dx, dy),
                        hapticCue = ScannerHapticCue.CORNER_GRAB
                    )
                },
                onUniformInset = { delta ->
                    commitQuadWithHistory(
                        insetQuadUniform(state.quad, delta),
                        hapticCue = ScannerHapticCue.CORNER_GRAB
                    )
                }
            )
        }

        // Bottom Toolbar
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(ScannerHudSurface)
                .navigationBarsPadding()
                .padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            if (pendingPages.isNotEmpty()) {
                PendingPagesQuickStrip(
                    pendingPages = pendingPages,
                    activePageIndex = activePageIndex,
                    enabled = !state.isWarping && !state.isLoadingImage,
                    showFilterBadge = false,
                    showAiBadge = true,
                    testTagPrefix = "crop",
                    onSelectPage = onSelectPage,
                    onMovePage = onMovePage,
                    onRotateActivePage = onRotate90,
                    onDeletePage = onDeletePage,
                    onAddPage = onAddPage
                )
                if (pendingPages.size > 1 && onSnapAllPages != null) {
                    Spacer(modifier = Modifier.height(6.dp))
                    OutlinedButton(
                        onClick = onSnapAllPages,
                        enabled = !state.isWarping && !state.isLoadingImage,
                        border = BorderStroke(1.dp, ScannerLaserCyan.copy(alpha = 0.55f)),
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("crop_snap_all_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CropFree,
                            contentDescription = null,
                            tint = ScannerLaserCyan,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Tümünü Oto Kırp (${pendingPages.size} Sayfa)",
                            style = MaterialTheme.typography.labelLarge,
                            color = ScannerLaserCyan,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
            }

            LazyRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                item {
                    CropToolItem(
                        icon = Icons.Rounded.AutoAwesome,
                        label = stringResource(R.string.crop_ai_btn),
                        tint = ScannerLaserCyan,
                        enabled = state.aiState !is AiCornerUiState.Analyzing && !state.isWarping,
                        onClick = {
                            isPreviewMode = false
                            onRunAiDetect()
                        },
                        modifier = Modifier.testTag("crop_ai_detect_button")
                    )
                }
                item {
                    CropToolItem(
                        icon = Icons.Rounded.CropFree,
                        label = stringResource(R.string.crop_auto_btn),
                        enabled = !state.isWarping,
                        onClick = {
                            isPreviewMode = false
                            onSnapOnDevice()
                        },
                        modifier = Modifier.testTag("crop_auto_snap_button")
                    )
                }
                item {
                    CropToolItem(
                        icon = Icons.Rounded.Tune,
                        label = "İnce Ayar",
                        tint = if (showFineTunePanel && !isPreviewMode) ScannerLaserCyan else Color.White,
                        isActive = showFineTunePanel && !isPreviewMode,
                        enabled = state.bitmap != null && !state.isWarping,
                        onClick = {
                            isPreviewMode = false
                            showFineTunePanel = !showFineTunePanel
                            performScannerHaptic(view, haptic, ScannerHapticCue.CORNER_GRAB)
                        },
                        modifier = Modifier.testTag("crop_finetune_toggle")
                    )
                }
                item {
                    CropToolItem(
                        icon = Icons.Rounded.RoundedCorner,
                        label = "Düzleştir",
                        enabled = state.bitmap != null && !state.isWarping,
                        onClick = {
                            isPreviewMode = false
                            commitQuadWithHistory(rectifyQuadBounds(state.quad), ScannerHapticCue.EDGE_LOCK)
                        },
                        modifier = Modifier.testTag("crop_rectify_button")
                    )
                }
                item {
                    CropToolItem(
                        icon = Icons.Rounded.AutoFixHigh,
                        label = if (state.autoDeskewOnWarp) "Oto Eğim: Açık" else "Oto Eğim: Kapalı",
                        tint = if (state.autoDeskewOnWarp) ScannerLaserCyan else Color.White.copy(alpha = 0.72f),
                        isActive = state.autoDeskewOnWarp,
                        enabled = !state.isWarping,
                        onClick = {
                            performScannerHaptic(view, haptic, ScannerHapticCue.CORNER_GRAB)
                            onToggleAutoDeskew()
                        },
                        modifier = Modifier.testTag("crop_auto_straighten_toggle")
                    )
                }
                item {
                    CropToolItem(
                        icon = Icons.Rounded.Fullscreen,
                        label = stringResource(R.string.crop_full_btn),
                        enabled = !state.isWarping,
                        onClick = {
                            isPreviewMode = false
                            onFullFrame()
                        },
                        modifier = Modifier.testTag("crop_full_button")
                    )
                }
                item {
                    CropToolItem(
                        icon = Icons.AutoMirrored.Rounded.RotateRight,
                        label = stringResource(R.string.crop_rotate_btn),
                        enabled = !state.isWarping,
                        onClick = onRotate90,
                        modifier = Modifier.testTag("crop_rotate_button")
                    )
                }
                item {
                    CropToolItem(
                        icon = Icons.AutoMirrored.Rounded.MenuBook,
                        label = "Kitap Böl",
                        enabled = state.bitmap != null && !state.isWarping,
                        onClick = onSplitBookSpread,
                        modifier = Modifier.testTag("crop_book_split_button")
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = onOneTapFixAndProceed,
                    enabled = state.bitmap != null && !state.isWarping,
                    border = BorderStroke(1.dp, ScannerLaserCyan.copy(alpha = 0.72f)),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                        .testTag("crop_one_tap_fix_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoFixHigh,
                        contentDescription = null,
                        tint = ScannerLaserCyan,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Oto Düzelt & Gölge",
                        style = MaterialTheme.typography.labelLarge,
                        color = ScannerLaserCyan,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Button(
                    onClick = onConfirmCrop,
                    enabled = state.bitmap != null && !state.isWarping,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ScannerLaserCyan,
                        contentColor = OnOpticalTealDark
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                        .testTag("crop_confirm_button")
                ) {
                    if (state.isWarping) {
                        CircularProgressIndicator(
                            color = OnOpticalTealDark,
                            strokeWidth = 2.5.dp,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Düzeltiliyor…", style = MaterialTheme.typography.labelLarge, maxLines = 1)
                    } else {
                        Text(
                            text = stringResource(R.string.crop_confirm_btn),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AiDetectionStatusBanner(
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
private fun CropToolItem(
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
private fun InteractiveQuadCropper(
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
                            latestOnDragStateChange(false)
                        },
                        onDrag = { change, _ ->
                            val idx = activeHandleIndex
                            val startQ = dragStartQuad
                            if (idx in 0..8 && startQ != null) {
                                change.consume()
                                val updated = when (idx) {
                                    in 0..3 -> {
                                        val n = screenToNorm(change.position)
                                        when (idx) {
                                            0 -> (dragQuad ?: startQ).copy(topLeft = n)
                                            1 -> (dragQuad ?: startQ).copy(topRight = n)
                                            2 -> (dragQuad ?: startQ).copy(bottomRight = n)
                                            else -> (dragQuad ?: startQ).copy(bottomLeft = n)
                                        }
                                    }
                                    in 4..7 -> {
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
                drawCircle(
                    color = frameAccent,
                    radius = r,
                    center = mid
                )
                drawCircle(
                    color = Color.White,
                    radius = r * 0.45f,
                    center = mid
                )
            }

            // Draw 4 draggable corner handles (highlight selected corner subtly for D-pad clarity)
            cornerList.forEachIndexed { idx, pt ->
                val isDraggingThis = idx == activeHandleIndex
                val isSelectedCorner = idx == selectedCorner.index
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
                    color = frameAccent.copy(alpha = if (isDraggingThis) 0.42f else if (isSelectedCorner) 0.30f else 0.22f),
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
                drawCircle(color = frameAccent, radius = outerR, center = pt)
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
                // Crosshair inside loupe
                drawLine(
                    frameAccent,
                    Offset(loupeCenter.x - 18.dp.toPx(), loupeCenter.y),
                    Offset(loupeCenter.x + 18.dp.toPx(), loupeCenter.y),
                    strokeWidth = 1.6.dp.toPx()
                )
                drawLine(
                    frameAccent,
                    Offset(loupeCenter.x, loupeCenter.y - 18.dp.toPx()),
                    Offset(loupeCenter.x, loupeCenter.y + 18.dp.toPx()),
                    strokeWidth = 1.6.dp.toPx()
                )
                drawContext.canvas.restore()
                drawCircle(
                    color = frameAccent,
                    radius = loupeR,
                    center = loupeCenter,
                    style = Stroke(width = 3.dp.toPx())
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
