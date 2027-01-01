package com.example.ui.screens

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Paint
import android.graphics.RenderEffect
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.hardware.display.DisplayManager
import android.net.Uri
import android.os.Build
import android.util.Log
import android.util.Size
import android.view.Display
import android.view.Surface as AndroidSurface
import android.view.TextureView
import android.view.View
import android.view.ViewGroup
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.FocusMeteringAction
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview
import androidx.camera.core.resolutionselector.AspectRatioStrategy
import androidx.camera.core.resolutionselector.ResolutionSelector
import androidx.camera.core.resolutionselector.ResolutionStrategy
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FlashOn
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Straighten
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.R
import com.example.core.CrashGuard
import com.example.core.safeLaunchActivityResult
import com.example.data.AppSettings
import com.example.data.nextCameraTimerSeconds
import com.example.data.sanitizeCameraTimerSeconds
import com.example.scanner.CameraFrameQuality
import com.example.scanner.CameraFrameQualityAnalyzer
import com.example.scanner.CameraGridCustomization
import com.example.scanner.CameraGridGuide
import com.example.scanner.CaptureMode
import com.example.scanner.DocumentEdgeDetector
import com.example.scanner.DocumentImageProcessor
import com.example.scanner.DocumentQuad
import com.example.scanner.LiveTextBoundingBox
import com.example.scanner.MlKitLiveTextCornerHelper
import com.example.scanner.PendingScanPage
import com.example.scanner.ScanFilter
import com.example.scanner.evaluateLivePerspectiveCropFeedback
import com.example.scanner.sampleUprightLumaBitmapFromYPlane
import com.example.ui.components.BatchBundleProgressState
import com.example.ui.components.CameraBatchBundlingOverlay
import com.example.ui.components.CameraBatchManagerSheet
import com.example.ui.components.CameraBatchModeStatusBanner
import com.example.ui.components.CameraBatchQuickBundleDialog
import com.example.ui.components.CameraBottomControlsDock
import com.example.ui.components.CameraCropPreviewBadge
import com.example.ui.components.CameraErrorRetryCard
import com.example.ui.components.CameraFrameQualityMeterBadge
import com.example.ui.components.CameraGridCustomizationPanel
import com.example.ui.components.canBundleBatchToPdf
import com.example.ui.components.estimateBatchPdfSizeBytes
import com.example.ui.components.formatEstimatedPdfSizeLabel
import com.example.ui.components.CameraLiveGuidanceBadge
import com.example.ui.components.CameraPermissionFallback
import com.example.ui.components.CameraPreviewFilter
import com.example.ui.components.CameraSelfTimerCountdownOverlay
import com.example.ui.components.CameraZoomHudOverlay
import com.example.ui.components.LiveDocumentOverlay
import com.example.ui.components.BatchLockSoundStyle
import com.example.ui.components.BatchLockSoundVolume
import com.example.ui.components.ScannerHapticCue
import com.example.ui.components.TopDownSpiritBubbleOverlay
import com.example.ui.components.TopDownTiltState
import com.example.ui.components.batchLockSoundToggleContentDescription
import com.example.ui.components.buildScanFilterMatrixValues
import com.example.ui.components.clampPinchZoomRatio
import com.example.ui.components.computeTopDownTiltState
import com.example.ui.components.detectZoomDetentCrossed
import com.example.ui.components.evaluateCameraCaptureGuidance
import com.example.ui.components.performScannerHaptic
import com.example.ui.components.rememberBatchLockSoundPlayer
import com.example.ui.components.resolveDoubleTapZoomTarget
import com.example.ui.components.shouldInterceptVolumeKeyForCapture
import com.example.ui.components.shouldPlayBatchEdgeLockSound
import com.example.ui.components.shouldTriggerBoundaryHaptic
import com.example.ui.components.shouldTriggerEdgeSnapHaptic
import com.example.ui.theme.ScannerHudSurface
import com.example.ui.theme.ScannerLaserCyan
import com.example.ui.theme.ScannerLevelGreen
import com.example.ui.theme.ScannerWarningAmber
import kotlinx.coroutines.delay
import java.io.File
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import kotlin.math.ceil
import kotlin.math.roundToInt

internal fun shouldShowLowLightTorchPrompt(
    brightnessLuma: Float?,
    torchEnabled: Boolean,
    isCapturing: Boolean,
    hasError: Boolean
): Boolean {
    if (torchEnabled || isCapturing || hasError) return false
    val luma = brightnessLuma ?: return false
    if (!luma.isFinite()) return false
    return luma < 65f
}

internal data class CameraContentRect(
    val left: Float,
    val top: Float,
    val width: Float,
    val height: Float
)

/**
 * Computes the exact displayed rectangle of a camera frame (width/height ratio = [frameAspect])
 * inside a PreviewView of size ([viewWidth], [viewHeight]).
 * Ensures live document quad overlays align pixel-for-pixel in both FIT_CENTER and FILL_CENTER.
 */
internal fun computeCameraContentRect(
    viewWidth: Float,
    viewHeight: Float,
    frameAspect: Float,
    isFitCenter: Boolean = true
): CameraContentRect {
    if (viewWidth <= 0f || viewHeight <= 0f || !frameAspect.isFinite() || frameAspect <= 0.05f) {
        return CameraContentRect(0f, 0f, viewWidth.coerceAtLeast(0f), viewHeight.coerceAtLeast(0f))
    }
    val viewAspect = viewWidth / viewHeight
    val (contentW, contentH) = if (isFitCenter) {
        if (frameAspect > viewAspect) {
            viewWidth to (viewWidth / frameAspect)
        } else {
            (viewHeight * frameAspect) to viewHeight
        }
    } else {
        if (frameAspect > viewAspect) {
            (viewHeight * frameAspect) to viewHeight
        } else {
            viewWidth to (viewWidth / frameAspect)
        }
    }
    val left = (viewWidth - contentW) * 0.5f
    val top = (viewHeight - contentH) * 0.5f
    return CameraContentRect(left = left, top = top, width = contentW, height = contentH)
}

/**
 * Builds ergonomic camera zoom stops including the hardware ultra-wide lens (e.g. 0.6x / 0.5x)
 * when supported so users can hold the phone significantly closer to A4 documents.
 */
internal fun buildCameraZoomStops(
    minZoomRatio: Float,
    maxZoomRatio: Float
): List<Float> {
    val safeMin = if (minZoomRatio.isFinite()) minZoomRatio.coerceIn(0.4f, 1.0f) else 1.0f
    val safeMax = if (maxZoomRatio.isFinite()) maxZoomRatio.coerceAtLeast(1.0f) else 2.0f
    val stops = mutableListOf<Float>()
    if (safeMin < 0.92f) {
        val wideTarget = maxOf(safeMin, 0.6f).coerceAtMost(0.9f)
        stops.add(wideTarget)
    }
    stops.add(1.0f)
    if (safeMax >= 1.5f) stops.add(1.5f)
    if (safeMax >= 2.0f) stops.add(2.0f)
    return stops
}

internal fun formatZoomLabel(ratio: Float): String {
    val safe = if (ratio.isFinite()) ratio.coerceIn(0.4f, 10f) else 1f
    val rounded = (safe * 10f).roundToInt() / 10f
    return String.format(java.util.Locale.US, "%.1fx", rounded)
}

private const val TAG = "CameraScannerScreen"

private fun buildPreviewColorMatrix(filter: CameraPreviewFilter): ColorMatrix? {
    val scanFilter = filter.mappedScanFilter ?: return null
    val values = buildScanFilterMatrixValues(scanFilter) ?: return null
    return ColorMatrix(values)
}

private fun findTextureView(view: View): TextureView? {
    if (view is TextureView) return view
    if (view is ViewGroup) {
        for (i in 0 until view.childCount) {
            findTextureView(view.getChildAt(i))?.let { return it }
        }
    }
    return null
}

private fun applyLivePreviewFilter(previewView: PreviewView, filter: CameraPreviewFilter) {
    val matrix = buildPreviewColorMatrix(filter)
    val colorFilter = matrix?.let { ColorMatrixColorFilter(it) }
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        previewView.setRenderEffect(colorFilter?.let { RenderEffect.createColorFilterEffect(it) })
        findTextureView(previewView)?.setLayerType(View.LAYER_TYPE_NONE, null)
    } else {
        val targetView: View = findTextureView(previewView) ?: previewView
        if (colorFilter != null) {
            val paint = Paint().apply { this.colorFilter = colorFilter }
            targetView.setLayerType(View.LAYER_TYPE_HARDWARE, paint)
        } else {
            targetView.setLayerType(View.LAYER_TYPE_NONE, null)
        }
    }
}

@Composable
fun CameraScannerScreen(
    settings: AppSettings,
    captureMode: CaptureMode,
    pendingPages: List<PendingScanPage>,
    idFrontCaptured: Boolean = false,
    retakeTargetIndex: Int? = null,
    onChangeMode: (CaptureMode) -> Unit,
    onToggleAutoCapture: (Boolean) -> Unit,
    onToggleAutoAi: (Boolean) -> Unit,
    onTogglePreferWideAngleA4: (Boolean) -> Unit = {},
    onChangeGridGuide: (CameraGridGuide) -> Unit = {},
    onChangeGridCustomization: (CameraGridCustomization) -> Unit = {},
    onToggleSpiritLevel: (Boolean) -> Unit = {},
    onChangeTimerSeconds: (Int) -> Unit = {},
    onCapturedFile: (File, DocumentQuad?, ScanFilter?, Boolean, Boolean) -> Unit,
    onImportGallery: (List<Uri>) -> Unit,
    onOpenBatchReview: () -> Unit,
    batchBundleProgress: BatchBundleProgressState = BatchBundleProgressState(),
    defaultBatchBundleTitle: String = "",
    onClearPendingPages: () -> Unit = {},
    onBundleBatchToPdf: (title: String, autoFixPerspectiveAndShadows: Boolean, shareImmediately: Boolean) -> Unit = { _, _, _ -> },
    onRemovePendingPage: (Int) -> Unit = {},
    onRestorePendingPage: (Int, PendingScanPage) -> Unit = { _, _ -> },
    onMovePendingPage: (Int, Int) -> Unit = { _, _ -> },
    onStartRetakePendingPage: (Int) -> Unit = {},
    onCancelRetakePendingPage: () -> Unit = {},
    onClose: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val view = LocalView.current
    val haptic = LocalHapticFeedback.current

    var isTimerCountingDown by remember { mutableStateOf(false) }
    var countdownTotalSeconds by remember { mutableIntStateOf(0) }
    var countdownRemainingSeconds by remember { mutableIntStateOf(0) }
    var countdownProgress by remember { mutableFloatStateOf(0f) }
    var countdownInstantEnhance by remember { mutableStateOf(false) }

    fun cancelSelfTimer() {
        isTimerCountingDown = false
        countdownTotalSeconds = 0
        countdownRemainingSeconds = 0
        countdownProgress = 0f
        countdownInstantEnhance = false
    }

    var showGridCustomizePanel by remember { mutableStateOf(false) }
    var showBatchBundleDialog by remember { mutableStateOf(false) }

    BackHandler {
        when {
            batchBundleProgress.isBundling -> Unit
            showBatchBundleDialog -> showBatchBundleDialog = false
            showGridCustomizePanel -> showGridCustomizePanel = false
            isTimerCountingDown -> cancelSelfTimer()
            else -> onClose()
        }
    }

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        )
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasCameraPermission = granted
    }

    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 10)
    ) { uris ->
        if (uris.isNotEmpty()) onImportGallery(uris)
    }

    LaunchedEffect(Unit) {
        if (!hasCameraPermission) {
            safeLaunchActivityResult(
                context = context,
                launcher = permissionLauncher,
                input = Manifest.permission.CAMERA,
                source = "Kamera İzni İsteme",
                fallbackMessage = "Kamera izni ekranı açılamadı."
            )
        }
    }

    if (!hasCameraPermission) {
        CameraPermissionFallback(
            onRequestPermission = {
                safeLaunchActivityResult(
                    context = context,
                    launcher = permissionLauncher,
                    input = Manifest.permission.CAMERA,
                    source = "Kamera İzni İsteme",
                    fallbackMessage = "Kamera izni ekranı açılamadı."
                )
            },
            onPickFromGallery = {
                safeLaunchActivityResult(
                    context = context,
                    launcher = galleryLauncher,
                    input = PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                    source = "Kamera Galeri Seçici",
                    fallbackMessage = "Galeri seçici açılamadı."
                )
            },
            onClose = onClose
        )
        return
    }

    var torchEnabled by remember { mutableStateOf(false) }
    var gridGuide by remember { mutableStateOf(settings.cameraGridGuide) }
    var gridCustomization by remember { mutableStateOf(settings.cameraGridCustomization) }
    var showSpiritLevel by remember { mutableStateOf(settings.cameraSpiritLevelEnabled) }
    var timerSeconds by remember { mutableIntStateOf(sanitizeCameraTimerSeconds(settings.cameraTimerSeconds)) }
    LaunchedEffect(settings.cameraGridGuide) {
        gridGuide = settings.cameraGridGuide
    }
    LaunchedEffect(settings.cameraGridCustomization) {
        gridCustomization = settings.cameraGridCustomization
    }
    LaunchedEffect(settings.cameraSpiritLevelEnabled) {
        showSpiritLevel = settings.cameraSpiritLevelEnabled
    }
    LaunchedEffect(settings.cameraTimerSeconds) {
        timerSeconds = sanitizeCameraTimerSeconds(settings.cameraTimerSeconds)
    }
    var zoomRatio by remember { mutableFloatStateOf(1f) }
    var minZoomRatio by remember { mutableFloatStateOf(1f) }
    var maxZoomRatio by remember { mutableFloatStateOf(4f) }
    var isPinchingZoom by remember { mutableStateOf(false) }
    var showZoomHud by remember { mutableStateOf(false) }
    var zoomHudNonce by remember { mutableIntStateOf(0) }
    var zoomDetentPulse by remember { mutableStateOf(false) }
    var lastBoundaryHapticMs by remember { mutableLongStateOf(0L) }
    val zoomStops = remember(minZoomRatio, maxZoomRatio) {
        buildCameraZoomStops(minZoomRatio, maxZoomRatio)
    }
    // Instant 1:1 tracking during two-finger pinch; smooth damped spring for taps & double-tap
    val smoothZoomRatio by animateFloatAsState(
        targetValue = zoomRatio.coerceIn(minZoomRatio, maxZoomRatio),
        animationSpec = if (isPinchingZoom) {
            spring(stiffness = Spring.StiffnessHigh, dampingRatio = Spring.DampingRatioNoBouncy)
        } else {
            spring(stiffness = Spring.StiffnessMediumLow, dampingRatio = Spring.DampingRatioNoBouncy)
        },
        label = "cameraSmoothZoomRatio"
    )
    val effectiveZoomRatio = if (isPinchingZoom) zoomRatio else smoothZoomRatio
    var previewFrameAspect by remember { mutableFloatStateOf(3f / 4f) }
    var exposureStep by remember { mutableIntStateOf(0) }
    var autoPerspectiveShadowFix by remember { mutableStateOf(true) }
    var previewFilter by remember { mutableStateOf(CameraPreviewFilter.NORMAL) }
    var isCapturing by remember { mutableStateOf(false) }
    var flashFeedback by remember { mutableStateOf(false) }
    var focusTapOffset by remember { mutableStateOf<Offset?>(null) }

    // Live 2-axis top-down accelerometer spirit-level state
    var tiltState by remember { mutableStateOf(TopDownTiltState()) }
    val rollDegrees = tiltState.rollDegrees
    val pitchDegrees = tiltState.pitchDegrees

    // Live edge detection state
    var detectedQuad by remember { mutableStateOf<DocumentQuad?>(null) }
    var isDocDetected by remember { mutableStateOf(false) }
    var stableFrames by remember { mutableIntStateOf(0) }
    var lastStableQuad by remember { mutableStateOf<DocumentQuad?>(null) }
    var autoCaptureProgress by remember { mutableFloatStateOf(0f) }
    var cameraError by remember { mutableStateOf<String?>(null) }
    var cameraBindAttempt by remember { mutableIntStateOf(0) }
    var lastEdgeErrorLogMs by remember { mutableLongStateOf(0L) }
    var frameBrightnessLuma by remember { mutableStateOf<Float?>(null) }
    var frameQuality by remember { mutableStateOf<CameraFrameQuality?>(null) }
    var mlKitTextBoxes by remember { mutableStateOf<List<LiveTextBoundingBox>>(emptyList()) }
    val mlKitTextHelper = remember { MlKitLiveTextCornerHelper(minIntervalMs = 600L) }
    var lastRemovedPage by remember { mutableStateOf<Pair<Int, PendingScanPage>?>(null) }
    var showBatchManagerSheet by remember { mutableStateOf(false) }
    var wasDocDetectedForHaptic by remember { mutableStateOf(false) }
    var lastSnappedQuadForHaptic by remember { mutableStateOf<DocumentQuad?>(null) }
    var lastEdgeLockHapticMs by remember { mutableLongStateOf(0L) }
    var batchLockSoundEnabled by rememberSaveable { mutableStateOf(true) }
    var batchLockSoundStyleName by rememberSaveable { mutableStateOf(BatchLockSoundStyle.CRISP_TICK.name) }
    var batchLockSoundVolumeName by rememberSaveable { mutableStateOf(BatchLockSoundVolume.MEDIUM.name) }
    var showBatchSoundMenu by remember { mutableStateOf(false) }
    val batchLockSoundStyle = remember(batchLockSoundStyleName) {
        BatchLockSoundStyle.entries.firstOrNull { it.name == batchLockSoundStyleName }
            ?: BatchLockSoundStyle.CRISP_TICK
    }
    val batchLockSoundVolume = remember(batchLockSoundVolumeName) {
        BatchLockSoundVolume.entries.firstOrNull { it.name == batchLockSoundVolumeName }
            ?: BatchLockSoundVolume.MEDIUM
    }
    val batchLockSoundPlayer = rememberBatchLockSoundPlayer(
        style = batchLockSoundStyle,
        volume = batchLockSoundVolume
    )
    val cameraFocusRequester = remember { FocusRequester() }
    val latestCaptureMode by rememberUpdatedState(captureMode)
    val latestBatchLockSoundEnabled by rememberUpdatedState(batchLockSoundEnabled)

    LaunchedEffect(isDocDetected, detectedQuad, settings.autoEdgeDetection, isCapturing) {
        val activeDetected = settings.autoEdgeDetection && isDocDetected && !isCapturing && detectedQuad != null
        if (!activeDetected) {
            wasDocDetectedForHaptic = false
            lastSnappedQuadForHaptic = null
            return@LaunchedEffect
        }
        val currentQuad = detectedQuad ?: return@LaunchedEffect
        val now = System.currentTimeMillis()
        val elapsed = now - lastEdgeLockHapticMs
        if (
            shouldTriggerEdgeSnapHaptic(
                wasDetected = wasDocDetectedForHaptic,
                isDetected = true,
                lastSnappedQuad = lastSnappedQuadForHaptic,
                currentQuad = currentQuad,
                elapsedSinceLastHapticMs = elapsed
            )
        ) {
            lastEdgeLockHapticMs = now
            lastSnappedQuadForHaptic = currentQuad
            performScannerHaptic(view, haptic, ScannerHapticCue.EDGE_LOCK)
            if (
                shouldPlayBatchEdgeLockSound(
                    captureMode = latestCaptureMode,
                    isDocDetected = true,
                    shouldTriggerEdgeSnap = true,
                    isSoundEnabled = latestBatchLockSoundEnabled
                )
            ) {
                batchLockSoundPlayer.playLockClick(fallbackView = view)
            }
        }
        wasDocDetectedForHaptic = true
    }

    LaunchedEffect(lastRemovedPage) {
        if (lastRemovedPage != null) {
            delay(5000L)
            lastRemovedPage = null
        }
    }

    val imageCapture = remember {
        val captureResolutionSelector = ResolutionSelector.Builder()
            .setAspectRatioStrategy(AspectRatioStrategy.RATIO_4_3_FALLBACK_AUTO_STRATEGY)
            .build()
        ImageCapture.Builder()
            .setResolutionSelector(captureResolutionSelector)
            .setCaptureMode(ImageCapture.CAPTURE_MODE_MAXIMIZE_QUALITY)
            .setJpegQuality(97)
            .build()
    }
    var cameraRef by remember { mutableStateOf<Camera?>(null) }
    var previewViewRef by remember { mutableStateOf<PreviewView?>(null) }
    val analysisExecutor = remember { Executors.newSingleThreadExecutor() }

    DisposableEffect(context) {
        val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
        val displayManager = context.getSystemService(DisplayManager::class.java)
        val accel = sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        val listener = object : SensorEventListener {
            private var smoothAx = 0f
            private var smoothAy = 0f
            private var smoothAz = 9.81f
            private var hasSeed = false
            override fun onSensorChanged(event: SensorEvent?) {
                val values = event?.values ?: return
                if (values.size < 3) return
                if (!hasSeed) {
                    smoothAx = values[0]
                    smoothAy = values[1]
                    smoothAz = values[2]
                    hasSeed = true
                } else {
                    smoothAx = smoothAx * 0.76f + values[0] * 0.24f
                    smoothAy = smoothAy * 0.76f + values[1] * 0.24f
                    smoothAz = smoothAz * 0.76f + values[2] * 0.24f
                }
                val rotation = displayManager?.getDisplay(Display.DEFAULT_DISPLAY)?.rotation
                    ?: AndroidSurface.ROTATION_0
                tiltState = computeTopDownTiltState(
                    ax = smoothAx,
                    ay = smoothAy,
                    az = smoothAz,
                    displayRotation = rotation
                )
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }
        if (sensorManager != null && accel != null) {
            sensorManager.registerListener(listener, accel, SensorManager.SENSOR_DELAY_UI)
        }
        onDispose {
            sensorManager?.unregisterListener(listener)
            mlKitTextHelper.close()
            analysisExecutor.shutdown()
        }
    }

    fun triggerCapture(instantOneTapEnhance: Boolean = false) {
        if (isCapturing) return
        cancelSelfTimer()
        isCapturing = true
        flashFeedback = true
        performScannerHaptic(view, haptic, ScannerHapticCue.CAPTURE)
        val outputFile = File(
            DocumentImageProcessor.getTempDir(context),
            "raw_${System.currentTimeMillis()}.jpg"
        )
        val outputOpts = ImageCapture.OutputFileOptions.Builder(outputFile).build()
        val capturedQuad = if (isDocDetected) detectedQuad else null
        val applyPerspShadow = autoPerspectiveShadowFix || instantOneTapEnhance

        imageCapture.takePicture(
            outputOpts,
            ContextCompat.getMainExecutor(context),
            object : ImageCapture.OnImageSavedCallback {
                override fun onImageSaved(outputFileResults: ImageCapture.OutputFileResults) {
                    isCapturing = false
                    stableFrames = 0
                    autoCaptureProgress = 0f
                    onCapturedFile(
                        outputFile,
                        capturedQuad,
                        previewFilter.mappedScanFilter,
                        applyPerspShadow,
                        instantOneTapEnhance
                    )
                }

                override fun onError(exception: ImageCaptureException) {
                    Log.e(TAG, "Image capture failed", exception)
                    CrashGuard.recordException(context, "Kamera Çekim Hatası", exception)
                    isCapturing = false
                    autoCaptureProgress = 0f
                    cameraError = "Fotoğraf çekilemedi: ${exception.localizedMessage ?: "Bilinmeyen hata"}"
                }
            }
        )
    }

    fun requestManualCapture(instantOneTapEnhance: Boolean = false) {
        if (isCapturing) return
        if (isTimerCountingDown) {
            cancelSelfTimer()
            return
        }
        if (timerSeconds > 0) {
            countdownInstantEnhance = instantOneTapEnhance
            countdownTotalSeconds = timerSeconds
            countdownRemainingSeconds = timerSeconds
            countdownProgress = 1f
            isTimerCountingDown = true
        } else {
            triggerCapture(instantOneTapEnhance = instantOneTapEnhance)
        }
    }

    LaunchedEffect(isTimerCountingDown, countdownTotalSeconds) {
        if (!isTimerCountingDown || countdownTotalSeconds <= 0) return@LaunchedEffect
        val totalMs = countdownTotalSeconds * 1000L
        val stepMs = 50L
        var elapsedMs = 0L
        var lastWholeSec = countdownTotalSeconds
        countdownRemainingSeconds = countdownTotalSeconds
        countdownProgress = 1f
        performScannerHaptic(view, haptic, ScannerHapticCue.EDGE_LOCK)
        while (elapsedMs < totalMs) {
            delay(stepMs)
            elapsedMs += stepMs
            val remainingMs = (totalMs - elapsedMs).coerceAtLeast(0L)
            countdownProgress = (remainingMs.toFloat() / totalMs.toFloat()).coerceIn(0f, 1f)
            val wholeSec = ceil(remainingMs / 1000.0).toInt().coerceAtLeast(0)
            if (wholeSec != lastWholeSec && wholeSec > 0) {
                lastWholeSec = wholeSec
                countdownRemainingSeconds = wholeSec
                performScannerHaptic(view, haptic, ScannerHapticCue.EDGE_LOCK)
            }
        }
        val instantEnhance = countdownInstantEnhance
        cancelSelfTimer()
        triggerCapture(instantOneTapEnhance = instantEnhance)
    }

    LaunchedEffect(cameraError) {
        if (cameraError != null && isTimerCountingDown) {
            cancelSelfTimer()
        }
    }

    LaunchedEffect(flashFeedback) {
        if (flashFeedback) {
            delay(140)
            flashFeedback = false
        }
    }

    LaunchedEffect(torchEnabled, cameraRef) {
        runCatching { cameraRef?.cameraControl?.enableTorch(torchEnabled) }
    }

    var appliedPreferredWideZoom by remember { mutableStateOf(false) }
    DisposableEffect(cameraRef, lifecycleOwner) {
        val cam = cameraRef
        val observer = androidx.lifecycle.Observer<androidx.camera.core.ZoomState> { state ->
            val hwMin = state.minZoomRatio.coerceIn(0.4f, 1.0f)
            val hwMax = state.maxZoomRatio.coerceAtLeast(1.0f)
            minZoomRatio = hwMin
            maxZoomRatio = hwMax
            if (!appliedPreferredWideZoom && settings.preferWideAngleA4 && hwMin < 0.92f) {
                appliedPreferredWideZoom = true
                zoomRatio = maxOf(hwMin, 0.6f).coerceAtMost(0.9f)
            }
        }
        cam?.cameraInfo?.zoomState?.observe(lifecycleOwner, observer)
        onDispose {
            cam?.cameraInfo?.zoomState?.removeObserver(observer)
        }
    }

    LaunchedEffect(effectiveZoomRatio, cameraRef, minZoomRatio, maxZoomRatio) {
        val cam = cameraRef ?: return@LaunchedEffect
        runCatching { cam.cameraControl.setZoomRatio(effectiveZoomRatio.coerceIn(minZoomRatio, maxZoomRatio)) }
    }

    LaunchedEffect(zoomHudNonce, isPinchingZoom) {
        if (zoomHudNonce > 0 && !isPinchingZoom) {
            showZoomHud = true
            delay(1700L)
            showZoomHud = false
        }
    }

    LaunchedEffect(zoomDetentPulse) {
        if (zoomDetentPulse) {
            delay(180L)
            zoomDetentPulse = false
        }
    }

    LaunchedEffect(exposureStep, cameraRef) {
        val cam = cameraRef ?: return@LaunchedEffect
        val state = cam.cameraInfo.exposureState
        if (state.isExposureCompensationSupported) {
            val range = state.exposureCompensationRange
            val targetIdx = (exposureStep * 2).coerceIn(range.lower, range.upper)
            runCatching { cam.cameraControl.setExposureCompensationIndex(targetIdx) }
        }
    }

    LaunchedEffect(focusTapOffset) {
        if (focusTapOffset != null) {
            delay(1350L)
            focusTapOffset = null
        }
    }

    val isCameraLevel = tiltState.isLevel
    val baseStatusText = when {
        cameraError != null -> cameraError!!
        isTimerCountingDown -> "Zamanlayıcı: ${countdownRemainingSeconds.coerceAtLeast(1)} sn"
        isCapturing -> stringResource(R.string.camera_capturing)
        captureMode == CaptureMode.ID && idFrontCaptured -> "Ön yüz tamam • Arka yüzü çerçeveye alıp çekin"
        captureMode == CaptureMode.ID -> "Kimlik ön yüzünü çerçeveye alın"
        captureMode == CaptureMode.BOOK -> "Kitabı ortalayarak açın • İki sayfaya bölünecek"
        captureMode == CaptureMode.OCR -> "Metni netleştirip çekin • Doğrudan OCR"
        isDocDetected && autoCaptureProgress > 0.2f -> stringResource(R.string.camera_capturing)
        isDocDetected -> stringResource(R.string.camera_detected_hold)
        else -> stringResource(R.string.camera_searching)
    }
    val statusText = buildString {
        append(baseStatusText)
        if (cameraError == null && !isCapturing && !isTimerCountingDown) {
            if (showSpiritLevel) {
                append(if (isCameraLevel) " • Açı Düz" else " • Açıyı Düzelt")
            }
            if (autoPerspectiveShadowFix) append(" • Oto Düzelt")
            if (previewFilter != CameraPreviewFilter.NORMAL) append(" • ${previewFilter.label}")
        }
    }

    val launchGalleryPicker: () -> Unit = {
        cancelSelfTimer()
        safeLaunchActivityResult(
            context = context,
            launcher = galleryLauncher,
            input = PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
            source = "Kamera Galeri Seçici",
            fallbackMessage = "Galeri seçici açılamadı."
        )
    }

    LaunchedEffect(Unit) {
        runCatching { cameraFocusRequester.requestFocus() }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .focusRequester(cameraFocusRequester)
            .focusable()
            .onPreviewKeyEvent { keyEvent ->
                if (keyEvent.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                val hasModalOpen = showBatchBundleDialog ||
                    showBatchManagerSheet ||
                    showGridCustomizePanel ||
                    showBatchSoundMenu
                if (
                    shouldInterceptVolumeKeyForCapture(
                        nativeKeyCode = keyEvent.nativeKeyEvent.keyCode,
                        isCapturing = isCapturing,
                        hasError = cameraError != null,
                        hasModalOpen = hasModalOpen
                    )
                ) {
                    requestManualCapture()
                    true
                } else {
                    false
                }
            }
    ) {
        // CameraX Preview
        key(cameraBindAttempt) {
            AndroidView(
                factory = { ctx ->
                    val previewView = PreviewView(ctx).apply {
                        implementationMode = PreviewView.ImplementationMode.COMPATIBLE
                        scaleType = PreviewView.ScaleType.FIT_CENTER
                    }
                    applyLivePreviewFilter(previewView, previewFilter)

                    val providerFuture = ProcessCameraProvider.getInstance(ctx)
                    providerFuture.addListener({
                        try {
                            val provider = providerFuture.get()
                            val fullSensorSelector = ResolutionSelector.Builder()
                                .setAspectRatioStrategy(AspectRatioStrategy.RATIO_4_3_FALLBACK_AUTO_STRATEGY)
                                .build()
                            val preview = Preview.Builder()
                                .setResolutionSelector(fullSensorSelector)
                                .build().also {
                                    it.surfaceProvider = previewView.surfaceProvider
                                }

                            val resolutionSelector = ResolutionSelector.Builder()
                                .setAspectRatioStrategy(AspectRatioStrategy.RATIO_4_3_FALLBACK_AUTO_STRATEGY)
                                .setResolutionStrategy(
                                    ResolutionStrategy(
                                        Size(960, 720),
                                        ResolutionStrategy.FALLBACK_RULE_CLOSEST_HIGHER_THEN_LOWER
                                    )
                                )
                                .build()

                            val imageAnalysis = ImageAnalysis.Builder()
                                .setResolutionSelector(resolutionSelector)
                                .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                                .build()

                            var lastAnalyzeMs = 0L
                            imageAnalysis.setAnalyzer(analysisExecutor) { imageProxy ->
                                val now = System.currentTimeMillis()
                                if (now - lastAnalyzeMs < 110L) {
                                    imageProxy.close()
                                    return@setAnalyzer
                                }
                                lastAnalyzeMs = now
                                try {
                                    val yPlane = imageProxy.planes[0]
                                    val yBuf = yPlane.buffer
                                    val frameMetrics = CameraFrameQualityAnalyzer.evaluateYPlaneQuality(
                                        yBuffer = yBuf,
                                        width = imageProxy.width,
                                        height = imageProxy.height,
                                        rowStride = yPlane.rowStride,
                                        pixelStride = yPlane.pixelStride
                                    )
                                    val sampleLuma = frameMetrics?.averageLuma
                                    val rotDeg = imageProxy.imageInfo.rotationDegrees
                                    val res = DocumentEdgeDetector.detectFromYPlane(
                                        yBuffer = yBuf,
                                        width = imageProxy.width,
                                        height = imageProxy.height,
                                        rowStride = yPlane.rowStride,
                                        pixelStride = yPlane.pixelStride,
                                        rotationDegrees = rotDeg
                                    )
                                    val uprightAspect = if (rotDeg == 90 || rotDeg == 270) {
                                        imageProxy.height.toFloat() / imageProxy.width.toFloat().coerceAtLeast(1f)
                                    } else {
                                        imageProxy.width.toFloat() / imageProxy.height.toFloat().coerceAtLeast(1f)
                                    }

                                    if (settings.autoEdgeDetection && res.detected && mlKitTextHelper.shouldAnalyzeNow(now)) {
                                        val uprightBmp = sampleUprightLumaBitmapFromYPlane(
                                            yBuffer = yBuf,
                                            width = imageProxy.width,
                                            height = imageProxy.height,
                                            rowStride = yPlane.rowStride,
                                            pixelStride = yPlane.pixelStride,
                                            rotationDegrees = rotDeg
                                        )
                                        if (uprightBmp != null) {
                                            mlKitTextHelper.analyzeUprightBitmap(uprightBmp) { boxes ->
                                                ContextCompat.getMainExecutor(ctx).execute {
                                                    if (settings.autoEdgeDetection && isDocDetected) {
                                                        mlKitTextBoxes = boxes
                                                    } else {
                                                        mlKitTextBoxes = emptyList()
                                                    }
                                                }
                                            }
                                        }
                                    }

                                    ContextCompat.getMainExecutor(ctx).execute {
                                        if (uprightAspect.isFinite() && uprightAspect in 0.4f..2.5f) {
                                            previewFrameAspect = uprightAspect
                                        }
                                        frameBrightnessLuma = sampleLuma
                                        frameQuality = frameMetrics
                                        val lowLightFrame = sampleLuma != null && sampleLuma < 65f
                                        if (res.detected && settings.autoEdgeDetection) {
                                            val smoothedQuad = DocumentEdgeDetector.smoothQuadAdaptive(
                                                previous = detectedQuad,
                                                current = res.quad,
                                                isLowLight = lowLightFrame,
                                                isLevel = isCameraLevel
                                            )
                                            detectedQuad = smoothedQuad
                                            isDocDetected = true
                                            val prev = lastStableQuad
                                            if (prev != null && smoothedQuad.isRoughlyEqual(prev, if (lowLightFrame) 0.062f else 0.055f)) {
                                                stableFrames++
                                                val rawProg = (stableFrames / 9f).coerceIn(0f, 1f)
                                                val crispReady = frameMetrics?.isReadyForCrispCapture != false
                                                val prog = if (crispReady) rawProg else rawProg.coerceAtMost(0.65f)
                                                autoCaptureProgress = prog
                                                if (settings.autoCapture && crispReady && prog >= 1f && !isCapturing && !isTimerCountingDown) {
                                                    triggerCapture()
                                                }
                                            } else {
                                                lastStableQuad = smoothedQuad
                                                stableFrames = 1
                                                autoCaptureProgress = 0.08f
                                            }
                                        } else {
                                            isDocDetected = false
                                            detectedQuad = null
                                            mlKitTextBoxes = emptyList()
                                            stableFrames = 0
                                            autoCaptureProgress = 0f
                                        }
                                    }
                                } catch (e: Exception) {
                                    Log.w(TAG, "Frame edge analysis error", e)
                                    val errNow = System.currentTimeMillis()
                                    if (errNow - lastEdgeErrorLogMs >= 15_000L) {
                                        lastEdgeErrorLogMs = errNow
                                        CrashGuard.recordException(ctx, "Kamera Kenar Analizi", e)
                                    }
                                } finally {
                                    imageProxy.close()
                                }
                            }

                            provider.unbindAll()
                            cameraRef = provider.bindToLifecycle(
                                lifecycleOwner,
                                CameraSelector.DEFAULT_BACK_CAMERA,
                                preview,
                                imageCapture,
                                imageAnalysis
                            )
                            cameraError = null
                        } catch (e: Exception) {
                            Log.e(TAG, "CameraX bind failed", e)
                            CrashGuard.recordException(ctx, "Kamera Başlatma", e)
                            cameraError = "Kamera açılamadı. Tekrar deneyin veya galeriden belge seçin."
                        }
                    }, ContextCompat.getMainExecutor(ctx))

                    previewViewRef = previewView
                    previewView
                },
                update = { previewView ->
                    previewViewRef = previewView
                    applyLivePreviewFilter(previewView, previewFilter)
                },
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(cameraRef, previewViewRef, minZoomRatio, maxZoomRatio, zoomStops) {
                        detectTapGestures(
                            onTap = { tapOffset ->
                                val cam = cameraRef ?: return@detectTapGestures
                                val pv = previewViewRef ?: return@detectTapGestures
                                focusTapOffset = tapOffset
                                runCatching {
                                    val point = pv.meteringPointFactory.createPoint(tapOffset.x, tapOffset.y)
                                    val action = FocusMeteringAction.Builder(
                                        point,
                                        FocusMeteringAction.FLAG_AF or FocusMeteringAction.FLAG_AE
                                    ).setAutoCancelDuration(3, TimeUnit.SECONDS).build()
                                    cam.cameraControl.startFocusAndMetering(action)
                                }
                            },
                            onDoubleTap = {
                                if (maxZoomRatio > minZoomRatio + 0.1f) {
                                    val next = resolveDoubleTapZoomTarget(zoomRatio, minZoomRatio, maxZoomRatio)
                                    zoomRatio = next
                                    zoomHudNonce++
                                    showZoomHud = true
                                    zoomDetentPulse = true
                                    performScannerHaptic(view, haptic, ScannerHapticCue.ZOOM_DETENT)
                                }
                            }
                        )
                    }
                    .pointerInput(minZoomRatio, maxZoomRatio, zoomStops) {
                        // Zero-delay 2-finger pinch detector: ignores single-finger events so tap-to-focus stays instant
                        awaitEachGesture {
                            var pinching = false
                            try {
                                do {
                                    val event = awaitPointerEvent()
                                    val pressedCount = event.changes.count { it.pressed }
                                    if (pressedCount >= 2) {
                                        if (!pinching) {
                                            pinching = true
                                            isPinchingZoom = true
                                            showZoomHud = true
                                        }
                                        val gestureZoom = event.calculateZoom()
                                        if (gestureZoom.isFinite() && kotlin.math.abs(gestureZoom - 1f) > 0.002f) {
                                            val prev = zoomRatio
                                            val rawNext = prev * gestureZoom
                                            val next = clampPinchZoomRatio(prev, gestureZoom, minZoomRatio, maxZoomRatio)
                                            if (shouldTriggerBoundaryHaptic(prev, rawNext, minZoomRatio, maxZoomRatio)) {
                                                val now = System.currentTimeMillis()
                                                if (now - lastBoundaryHapticMs >= 260L) {
                                                    lastBoundaryHapticMs = now
                                                    zoomDetentPulse = true
                                                    performScannerHaptic(view, haptic, ScannerHapticCue.ZOOM_BOUNDARY)
                                                }
                                            } else if (detectZoomDetentCrossed(prev, next, zoomStops) != null) {
                                                zoomDetentPulse = true
                                                performScannerHaptic(view, haptic, ScannerHapticCue.ZOOM_DETENT)
                                            }
                                            zoomRatio = next
                                            showZoomHud = true
                                            zoomHudNonce++
                                        }
                                        event.changes.forEach { it.consume() }
                                    }
                                } while (event.changes.any { it.pressed })
                            } finally {
                                if (pinching) {
                                    isPinchingZoom = false
                                    zoomHudNonce++
                                }
                            }
                        }
                    }
            )
        }

        // Tap-to-Focus Reticle Indicator
        focusTapOffset?.let { pt ->
            Canvas(modifier = Modifier.fillMaxSize()) {
                val radius = 26.dp.toPx()
                drawCircle(
                    color = ScannerLaserCyan,
                    radius = radius,
                    center = pt,
                    style = Stroke(width = 2.dp.toPx())
                )
                drawCircle(
                    color = ScannerLaserCyan.copy(alpha = 0.22f),
                    radius = 6.dp.toPx(),
                    center = pt
                )
            }
        }

        val isLowLightFrame = frameBrightnessLuma?.let { it < 65f } ?: false
        val perspectiveBalance = detectedQuad?.let {
            DocumentEdgeDetector.evaluateQuadPerspectiveBalance(it)
        } ?: 0f

        val liveCropFeedback = remember(
            detectedQuad,
            isDocDetected,
            settings.autoEdgeDetection,
            previewFrameAspect,
            mlKitTextBoxes
        ) {
            val activeQuad = detectedQuad
            if (settings.autoEdgeDetection && isDocDetected && activeQuad != null) {
                evaluateLivePerspectiveCropFeedback(
                    quad = activeQuad,
                    frameAspectWidthOverHeight = previewFrameAspect,
                    textBoxes = mlKitTextBoxes
                )
            } else {
                null
            }
        }

        // Smooth Live Polygon, Animated Corner Guides, Laser Sweep & Adaptive Grid Overlay
        LiveDocumentOverlay(
            quad = if (settings.autoEdgeDetection) detectedQuad else null,
            detected = settings.autoEdgeDetection && isDocDetected,
            isAutoEdgeEnabled = settings.autoEdgeDetection,
            autoCaptureProgress = autoCaptureProgress,
            gridGuide = gridGuide,
            showSpiritLevel = showSpiritLevel,
            isIdMode = captureMode == CaptureMode.ID,
            isBookMode = captureMode == CaptureMode.BOOK,
            isLowLight = isLowLightFrame,
            rollDegrees = rollDegrees,
            pitchDegrees = pitchDegrees,
            isLevel = isCameraLevel,
            perspectiveBalance = perspectiveBalance,
            frameAspect = previewFrameAspect,
            gridCustomization = gridCustomization,
            cropFeedback = liveCropFeedback,
            modifier = Modifier.fillMaxSize()
        )

        // Optional 2-Axis Top-Down Spirit-Bubble HUD Overlay
        AnimatedVisibility(
            visible = showSpiritLevel && !isTimerCountingDown,
            enter = fadeIn(animationSpec = tween(180)),
            exit = fadeOut(animationSpec = tween(160)),
            modifier = Modifier
                .align(Alignment.Center)
                .padding(bottom = 84.dp)
        ) {
            TopDownSpiritBubbleOverlay(tiltState = tiltState)
        }

        // Self-Timer Countdown Overlay
        AnimatedVisibility(
            visible = isTimerCountingDown,
            enter = fadeIn(animationSpec = tween(120)),
            exit = fadeOut(animationSpec = tween(120)),
            modifier = Modifier.fillMaxSize()
        ) {
            CameraSelfTimerCountdownOverlay(
                remainingSeconds = countdownRemainingSeconds,
                progress = countdownProgress,
                onCancel = ::cancelSelfTimer
            )
        }

        // Shutter Flash
        if (flashFeedback) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.White.copy(alpha = 0.65f))
            )
        }

        // Minimal Uncluttered Top Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                color = ScannerHudSurface,
                shape = CircleShape
            ) {
                IconButton(
                    onClick = {
                        if (isTimerCountingDown) cancelSelfTimer() else onClose()
                    },
                    modifier = Modifier.testTag("camera_close_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Kapat",
                        tint = Color.White
                    )
                }
            }

            // Live Detection Status Chip
            Surface(
                color = ScannerHudSurface,
                border = BorderStroke(
                    1.dp,
                    if (isDocDetected) ScannerLaserCyan.copy(alpha = 0.85f) else Color.White.copy(alpha = 0.2f)
                ),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier
                    .weight(1f, fill = false)
                    .padding(horizontal = 8.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(if (isDocDetected) ScannerLaserCyan else Color.White.copy(alpha = 0.6f))
                    )
                    Spacer(modifier = Modifier.width(7.dp))
                    Text(
                        text = statusText,
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White,
                        maxLines = 1
                    )
                }
            }

            val levelBadgeColor by animateColorAsState(
                targetValue = when {
                    !showSpiritLevel -> Color.White.copy(alpha = 0.65f)
                    isCameraLevel -> ScannerLevelGreen
                    else -> ScannerWarningAmber
                },
                label = "spiritBadgeColor"
            )
            Surface(
                onClick = {
                    val next = !showSpiritLevel
                    showSpiritLevel = next
                    onToggleSpiritLevel(next)
                },
                color = ScannerHudSurface,
                border = BorderStroke(
                    1.dp,
                    if (showSpiritLevel) levelBadgeColor.copy(alpha = 0.72f) else Color.White.copy(alpha = 0.2f)
                ),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                    .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                    .testTag("camera_spirit_level_badge")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Straighten,
                        contentDescription = if (showSpiritLevel) {
                            "Su terazisini gizle"
                        } else {
                            "Su terazisini göster"
                        },
                        tint = levelBadgeColor,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = when {
                            !showSpiritLevel -> "Terazi"
                            !tiltState.isTopDownOrientation -> "Dik"
                            isCameraLevel -> "Düz"
                            else -> "${tiltState.totalTiltDegrees.roundToInt()}°"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = levelBadgeColor
                    )
                }
            }
        }

        val guidanceState = evaluateCameraCaptureGuidance(
            hasQuad = isDocDetected,
            rollDegrees = rollDegrees,
            pitchDegrees = pitchDegrees,
            brightnessLuma = frameBrightnessLuma
        )
        val showLowLightTorchPrompt = shouldShowLowLightTorchPrompt(
            brightnessLuma = frameBrightnessLuma,
            torchEnabled = torchEnabled,
            isCapturing = isCapturing,
            hasError = cameraError != null
        )
        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(top = 68.dp, start = 16.dp, end = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            CameraLiveGuidanceBadge(state = guidanceState)
            if (captureMode == CaptureMode.BATCH || pendingPages.isNotEmpty()) {
                val estimatedBatchSize = remember(pendingPages.size, settings.scanQuality.jpegQuality) {
                    if (pendingPages.isEmpty()) {
                        null
                    } else {
                        formatEstimatedPdfSizeLabel(
                            estimateBatchPdfSizeBytes(pendingPages.size, settings.scanQuality.jpegQuality)
                        )
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CameraBatchModeStatusBanner(
                        pageCount = pendingPages.size,
                        retakeTargetIndex = retakeTargetIndex,
                        estimatedSizeLabel = estimatedBatchSize,
                        onQuickBundleClick = if (canBundleBatchToPdf(pendingPages.size, batchBundleProgress.isBundling)) {
                            {
                                cancelSelfTimer()
                                showBatchBundleDialog = true
                            }
                        } else {
                            null
                        },
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (captureMode == CaptureMode.BATCH) {
                        Box {
                            Surface(
                                color = ScannerHudSurface.copy(alpha = 0.88f),
                                border = BorderStroke(
                                    1.dp,
                                    if (batchLockSoundEnabled) ScannerLaserCyan.copy(alpha = 0.65f) else Color.White.copy(alpha = 0.25f)
                                ),
                                shape = CircleShape
                            ) {
                                IconButton(
                                    onClick = { showBatchSoundMenu = true },
                                    modifier = Modifier.testTag("camera_batch_lock_sound_toggle")
                                ) {
                                    Icon(
                                        imageVector = if (batchLockSoundEnabled) {
                                            Icons.AutoMirrored.Rounded.VolumeUp
                                        } else {
                                            Icons.AutoMirrored.Rounded.VolumeOff
                                        },
                                        contentDescription = "Toplu tarama kilit sesi ayarları",
                                        tint = if (batchLockSoundEnabled) ScannerLaserCyan else Color.White.copy(alpha = 0.65f),
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                            DropdownMenu(
                                expanded = showBatchSoundMenu,
                                onDismissRequest = { showBatchSoundMenu = false },
                                modifier = Modifier.testTag("camera_batch_lock_sound_menu")
                            ) {
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = if (batchLockSoundEnabled) "Kilit Sesi: Açık" else "Kilit Sesi: Kapalı",
                                            fontWeight = FontWeight.Bold
                                        )
                                    },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = if (batchLockSoundEnabled) {
                                                Icons.AutoMirrored.Rounded.VolumeUp
                                            } else {
                                                Icons.AutoMirrored.Rounded.VolumeOff
                                            },
                                            contentDescription = batchLockSoundToggleContentDescription(batchLockSoundEnabled)
                                        )
                                    },
                                    onClick = { batchLockSoundEnabled = !batchLockSoundEnabled },
                                    modifier = Modifier.testTag("camera_batch_sound_enabled_item")
                                )
                                HorizontalDivider()
                                BatchLockSoundStyle.entries.forEach { style ->
                                    DropdownMenuItem(
                                        text = { Text("Ton: ${style.label}") },
                                        trailingIcon = if (style == batchLockSoundStyle) {
                                            { Icon(Icons.Rounded.Check, contentDescription = null) }
                                        } else {
                                            null
                                        },
                                        onClick = {
                                            batchLockSoundStyleName = style.name
                                            batchLockSoundEnabled = true
                                            batchLockSoundPlayer.prepare(style = style, volume = batchLockSoundVolume)
                                            batchLockSoundPlayer.playLockClick(fallbackView = view)
                                        },
                                        modifier = Modifier.testTag("camera_batch_sound_style_${style.name.lowercase()}")
                                    )
                                }
                                HorizontalDivider()
                                BatchLockSoundVolume.entries.forEach { vol ->
                                    DropdownMenuItem(
                                        text = { Text("Ses: ${vol.label}") },
                                        trailingIcon = if (vol == batchLockSoundVolume) {
                                            { Icon(Icons.Rounded.Check, contentDescription = null) }
                                        } else {
                                            null
                                        },
                                        onClick = {
                                            batchLockSoundVolumeName = vol.name
                                            batchLockSoundEnabled = true
                                            batchLockSoundPlayer.prepare(style = batchLockSoundStyle, volume = vol)
                                            batchLockSoundPlayer.playLockClick(fallbackView = view)
                                        },
                                        modifier = Modifier.testTag("camera_batch_sound_volume_${vol.name.lowercase()}")
                                    )
                                }
                                HorizontalDivider()
                                DropdownMenuItem(
                                    text = { Text("Sesi Dene") },
                                    leadingIcon = { Icon(Icons.Rounded.GraphicEq, contentDescription = null) },
                                    onClick = {
                                        batchLockSoundPlayer.playLockClick(fallbackView = view)
                                    },
                                    modifier = Modifier.testTag("camera_batch_sound_preview_item")
                                )
                            }
                        }
                    }
                }
            }
            CameraFrameQualityMeterBadge(quality = frameQuality)
            AnimatedVisibility(
                visible = liveCropFeedback != null && !isTimerCountingDown && !showGridCustomizePanel,
                enter = fadeIn(animationSpec = tween(160)),
                exit = fadeOut(animationSpec = tween(140))
            ) {
                liveCropFeedback?.let { feedback ->
                    CameraCropPreviewBadge(feedback = feedback)
                }
            }

            if (showLowLightTorchPrompt) {
                Surface(
                    onClick = { torchEnabled = true },
                    color = ScannerHudSurface.copy(alpha = 0.92f),
                    border = BorderStroke(1.dp, ScannerWarningAmber.copy(alpha = 0.85f)),
                    shape = RoundedCornerShape(999.dp),
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("camera_low_light_torch_suggestion")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.FlashOn,
                            contentDescription = "Düşük ışıkta flaşı aç",
                            tint = ScannerWarningAmber,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "Düşük ışık algılandı • Flaşı Aç",
                            style = MaterialTheme.typography.labelMedium,
                            color = ScannerWarningAmber,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        if (cameraError != null) {
            CameraErrorRetryCard(
                errorMessage = cameraError.orEmpty(),
                onRetry = {
                    cameraError = null
                    isCapturing = false
                    autoCaptureProgress = 0f
                    stableFrames = 0
                    cameraBindAttempt++
                },
                onPickFromGallery = launchGalleryPicker,
                modifier = Modifier.align(Alignment.Center)
            )
        }

        // Smoothly animated viewfinder pinch-to-zoom ruler & stop pills
        if (!showGridCustomizePanel && !isTimerCountingDown && cameraError == null) {
            CameraZoomHudOverlay(
                visible = showZoomHud || isPinchingZoom,
                zoomRatio = effectiveZoomRatio,
                minZoomRatio = minZoomRatio,
                maxZoomRatio = maxZoomRatio,
                zoomStops = zoomStops,
                isPinching = isPinchingZoom,
                detentPulseActive = zoomDetentPulse,
                onSelectZoomStop = { target ->
                    zoomRatio = target.coerceIn(minZoomRatio, maxZoomRatio)
                    zoomHudNonce++
                    showZoomHud = true
                    zoomDetentPulse = true
                    performScannerHaptic(view, haptic, ScannerHapticCue.ZOOM_DETENT)
                },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 248.dp, start = 20.dp, end = 20.dp)
            )
        }

        // Bottom Thumb-Zone Dock OR Live Grid Customization Panel
        if (showGridCustomizePanel) {
            CameraGridCustomizationPanel(
                gridGuide = gridGuide,
                customization = gridCustomization,
                onSelectGridGuide = { guide ->
                    gridGuide = guide
                    onChangeGridGuide(guide)
                },
                onUpdateCustomization = { updated ->
                    val safe = updated.sanitized()
                    gridCustomization = safe
                    onChangeGridCustomization(safe)
                },
                onDone = { showGridCustomizePanel = false },
                modifier = Modifier.align(Alignment.BottomCenter)
            )
        } else {
            CameraBottomControlsDock(
                pendingPages = pendingPages,
                retakeTargetIndex = retakeTargetIndex,
                lastRemovedLabel = lastRemovedPage?.let { "Sayfa ${it.first + 1} kaldırıldı" },
                previewFilter = previewFilter,
                torchEnabled = torchEnabled,
                gridGuide = gridGuide,
                isLowLightFrame = isLowLightFrame,
                showSpiritLevel = showSpiritLevel,
                isCameraLevel = isCameraLevel,
                timerSeconds = timerSeconds,
                isTimerCountingDown = isTimerCountingDown,
                timerCountdownProgress = countdownProgress,
                zoomRatio = zoomRatio,
                minZoomRatio = minZoomRatio,
                maxZoomRatio = maxZoomRatio,
                exposureStep = exposureStep,
                autoPerspectiveShadowFix = autoPerspectiveShadowFix,
                autoCaptureEnabled = settings.autoCapture,
                autoAiEnabled = settings.autoAiRefine,
                captureMode = captureMode,
                isCapturing = isCapturing,
                autoCaptureProgress = autoCaptureProgress,
                onRemovePendingPage = { index ->
                    pendingPages.getOrNull(index)?.let { removed ->
                        lastRemovedPage = index to removed
                        onRemovePendingPage(index)
                    }
                },
                onUndoRemovePendingPage = lastRemovedPage?.let { (idx, page) ->
                    {
                        onRestorePendingPage(idx, page)
                        lastRemovedPage = null
                    }
                },
                onCancelRetakePendingPage = onCancelRetakePendingPage,
                onOpenBatchManager = { showBatchManagerSheet = true },
                onOpenBatchReview = {
                    cancelSelfTimer()
                    onOpenBatchReview()
                },
                onQuickBundlePdf = if (canBundleBatchToPdf(pendingPages.size, batchBundleProgress.isBundling)) {
                    {
                        cancelSelfTimer()
                        showBatchBundleDialog = true
                    }
                } else {
                    null
                },
                onSelectPreviewFilter = { previewFilter = it },
                onToggleTorch = { torchEnabled = !torchEnabled },
                onCycleGridGuide = {
                    val next = gridGuide.next()
                    gridGuide = next
                    onChangeGridGuide(next)
                },
                onOpenGridCustomize = {
                    cancelSelfTimer()
                    showGridCustomizePanel = true
                },
                onToggleSpiritLevel = {
                    val next = !showSpiritLevel
                    showSpiritLevel = next
                    onToggleSpiritLevel(next)
                },
                onCycleTimerSeconds = {
                    cancelSelfTimer()
                    val next = nextCameraTimerSeconds(timerSeconds)
                    timerSeconds = next
                    onChangeTimerSeconds(next)
                },
                onToggleWideA4 = { wideZoomTarget ->
                    val enableWide = zoomRatio >= 0.95f
                    zoomRatio = if (enableWide) wideZoomTarget else 1.0f
                    zoomHudNonce++
                    showZoomHud = true
                    zoomDetentPulse = true
                    performScannerHaptic(view, haptic, ScannerHapticCue.ZOOM_DETENT)
                    onTogglePreferWideAngleA4(enableWide)
                },
                onChangeZoom = { next ->
                    zoomRatio = next.coerceIn(minZoomRatio, maxZoomRatio)
                    zoomHudNonce++
                    showZoomHud = true
                    zoomDetentPulse = true
                    performScannerHaptic(view, haptic, ScannerHapticCue.ZOOM_DETENT)
                },
                onCycleExposure = {
                    exposureStep = when (exposureStep) {
                        0 -> 1
                        1 -> 2
                        2 -> -1
                        else -> 0
                    }
                },
                onToggleAutoPerspectiveShadowFix = { autoPerspectiveShadowFix = !autoPerspectiveShadowFix },
                onToggleAutoCapture = { onToggleAutoCapture(!settings.autoCapture) },
                onToggleAutoAi = { onToggleAutoAi(!settings.autoAiRefine) },
                onChangeMode = { mode ->
                    cancelSelfTimer()
                    onChangeMode(mode)
                },
                onPickFromGallery = launchGalleryPicker,
                onShutterClick = { requestManualCapture(instantOneTapEnhance = false) },
                onOneTapFixCapture = { requestManualCapture(instantOneTapEnhance = true) },
                modifier = Modifier.align(Alignment.BottomCenter)
            )
        }
    }

    if (showBatchManagerSheet && pendingPages.isNotEmpty()) {
        CameraBatchManagerSheet(
            pendingPages = pendingPages,
            retakeTargetIndex = retakeTargetIndex,
            jpegQuality = settings.scanQuality.jpegQuality,
            onMovePage = onMovePendingPage,
            onRetakePage = { idx ->
                onStartRetakePendingPage(idx)
                showBatchManagerSheet = false
            },
            onRemovePage = { idx ->
                pendingPages.getOrNull(idx)?.let { removed ->
                    lastRemovedPage = idx to removed
                    onRemovePendingPage(idx)
                }
                if (pendingPages.size <= 1) {
                    showBatchManagerSheet = false
                }
            },
            onQuickBundlePdf = if (canBundleBatchToPdf(pendingPages.size, batchBundleProgress.isBundling)) {
                {
                    showBatchManagerSheet = false
                    cancelSelfTimer()
                    showBatchBundleDialog = true
                }
            } else {
                null
            },
            onClearAllPages = {
                showBatchManagerSheet = false
                lastRemovedPage = null
                onClearPendingPages()
            },
            onProceedToCrop = {
                showBatchManagerSheet = false
                cancelSelfTimer()
                onOpenBatchReview()
            },
            onDismiss = { showBatchManagerSheet = false }
        )
    }

    if (showBatchBundleDialog && pendingPages.isNotEmpty()) {
        CameraBatchQuickBundleDialog(
            pendingPages = pendingPages,
            defaultTitle = defaultBatchBundleTitle,
            defaultAutoFix = autoPerspectiveShadowFix,
            jpegQuality = settings.scanQuality.jpegQuality,
            onShareSinglePdf = { title, autoFix ->
                showBatchBundleDialog = false
                onBundleBatchToPdf(title, autoFix, true)
            },
            onCustomizePdfExport = { title, autoFix ->
                showBatchBundleDialog = false
                onBundleBatchToPdf(title, autoFix, false)
            },
            onDismiss = { showBatchBundleDialog = false }
        )
    }

    CameraBatchBundlingOverlay(progress = batchBundleProgress)
}
