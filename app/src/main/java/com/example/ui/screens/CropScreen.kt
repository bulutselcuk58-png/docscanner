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
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.scanner.CameraFrameQuality
import com.example.scanner.DocumentEdgeDetector
import com.example.scanner.DocumentQuad
import com.example.scanner.PendingScanPage
import com.example.scanner.ScanFilter
import com.example.ui.components.AiDetectionStatusBanner
import com.example.ui.components.CropAspectPreset
import com.example.ui.components.CropAspectPresetsBar
import com.example.ui.components.CropFineTuneOverlayBar
import com.example.ui.components.buildAspectLockedQuad
import com.example.ui.components.CropModeToggleBar
import com.example.ui.components.CropQualityWarningBanner
import com.example.ui.components.CropToolItem
import com.example.ui.components.InteractiveQuadCropper
import com.example.ui.components.LivePerspectivePreviewStage
import com.example.ui.components.PendingPagesQuickStrip
import com.example.ui.components.QuadCorner
import com.example.ui.components.QuadHistoryState
import com.example.ui.components.ScannerHapticCue
import com.example.ui.components.ZoomableDocumentContainer
import com.example.ui.components.autoOrderQuadCorners
import com.example.ui.components.computeBatchCropSummary
import com.example.ui.components.computeQuadAspectSummary
import com.example.ui.components.computeQuadEdgeTiltDegrees
import com.example.ui.components.evaluateBitmapCropQuality
import com.example.ui.components.evaluateCropSkewWarning
import com.example.ui.components.formatBatchCropSummaryLabel
import com.example.ui.components.formatQuadTiltBadgeLabel
import com.example.ui.components.insetQuadUniform
import com.example.ui.components.nudgeQuadCorner
import com.example.ui.components.performScannerHaptic
import com.example.ui.components.pushQuadHistory
import com.example.ui.components.rectifyQuadBounds
import com.example.ui.components.redoQuadHistory
import com.example.ui.components.undoQuadHistory
import com.example.ui.theme.AmberContainerDark
import com.example.ui.theme.OnOpticalTealDark
import com.example.ui.theme.ScannerHudSurface
import com.example.ui.theme.ScannerLaserCyan
import com.example.ui.theme.ScannerWarningAmber
import com.example.ui.theme.StudioBackgroundDark
import com.example.viewmodel.AiCornerUiState
import com.example.viewmodel.CropEditorState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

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
    onApplyQuadToAllPages: (() -> Unit)? = null,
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
    var selectedAspectPreset by remember(state.sourcePath, activePageIndex) { mutableStateOf(CropAspectPreset.FREE) }
    var ultraFineStep by remember { mutableStateOf(false) }
    var isDraggingQuad by remember { mutableStateOf(false) }
    var cropZoomScale by remember(state.sourcePath, activePageIndex, state.rotationDegrees) {
        mutableFloatStateOf(1f)
    }
    var pageQuality by remember(state.sourcePath, activePageIndex) {
        mutableStateOf<CameraFrameQuality?>(null)
    }
    var qualityWarningDismissed by remember(state.sourcePath, activePageIndex) {
        mutableStateOf(false)
    }
    LaunchedEffect(state.bitmap) {
        val bmp = state.bitmap
        if (bmp == null || bmp.isRecycled) {
            pageQuality = null
        } else {
            pageQuality = withContext(Dispatchers.Default) {
                evaluateBitmapCropQuality(bmp)
            }
        }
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

        // Smart Blurry / Glare Quality Warning Banner before confirming crop
        val activeQualityWarning = pageQuality?.takeIf { !qualityWarningDismissed && (it.isBlurry || it.isGlareHigh) }
        AnimatedVisibility(
            visible = activeQualityWarning != null && !state.isWarping && state.bitmap != null,
            enter = fadeIn(tween(150)) + expandVertically(spring(stiffness = 380f)),
            exit = fadeOut(tween(120)) + shrinkVertically(spring(stiffness = 380f))
        ) {
            activeQualityWarning?.let { quality ->
                CropQualityWarningBanner(
                    quality = quality,
                    onRetake = onBack,
                    onDismiss = { qualityWarningDismissed = true }
                )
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
            val activeBitmap = state.bitmap
            if (!isPreviewMode && activeBitmap != null) {
                val imgAspect = remember(activeBitmap) {
                    if (!activeBitmap.isRecycled && activeBitmap.height > 0) {
                        activeBitmap.width.toFloat() / activeBitmap.height.toFloat()
                    } else {
                        0.75f
                    }
                }
                CropAspectPresetsBar(
                    selectedPreset = selectedAspectPreset,
                    pendingPageCount = pendingPages.size,
                    enabled = !state.isWarping && !state.isLoadingImage,
                    onSelectPreset = { preset ->
                        selectedAspectPreset = preset
                        if (preset != CropAspectPreset.FREE) {
                            val locked = buildAspectLockedQuad(state.quad, preset, imgAspect)
                            commitQuadWithHistory(locked, hapticCue = ScannerHapticCue.EDGE_LOCK)
                        }
                    },
                    onApplyQuadToAllPages = onApplyQuadToAllPages,
                    modifier = Modifier.padding(bottom = 8.dp)
                )
            }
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
