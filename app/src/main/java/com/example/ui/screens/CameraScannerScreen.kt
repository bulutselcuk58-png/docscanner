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
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Contrast
import androidx.compose.material.icons.rounded.CropFree
import androidx.compose.material.icons.rounded.DocumentScanner
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Exposure
import androidx.compose.material.icons.rounded.FilterBAndW
import androidx.compose.material.icons.rounded.FlashOff
import androidx.compose.material.icons.rounded.FlashOn
import androidx.compose.material.icons.rounded.Gradient
import androidx.compose.material.icons.rounded.Grid3x3
import androidx.compose.material.icons.rounded.GridOff
import androidx.compose.material.icons.rounded.GridOn
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Straighten
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size as ComposeSize
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import coil.compose.AsyncImage
import com.example.R
import com.example.core.CrashGuard
import com.example.core.safeLaunchActivityResult
import com.example.data.AppSettings
import com.example.scanner.CameraFrameQuality
import com.example.scanner.CameraFrameQualityAnalyzer
import com.example.scanner.CameraGridGuide
import com.example.scanner.CaptureMode
import com.example.scanner.DocumentEdgeDetector
import com.example.scanner.DocumentImageProcessor
import com.example.scanner.DocumentQuad
import com.example.scanner.PendingScanPage
import com.example.scanner.ScanFilter
import com.example.ui.components.CameraBatchManagerSheet
import com.example.ui.components.CameraBatchPreviewTray
import com.example.ui.components.CameraFrameQualityMeterBadge
import com.example.ui.components.CameraLiveGuidanceBadge
import com.example.ui.components.ScannerHapticCue
import com.example.ui.components.TopDownSpiritBubbleOverlay
import com.example.ui.components.TopDownTiltState
import com.example.ui.components.buildScanFilterMatrixValues
import com.example.ui.components.cameraRestingGuideQuad
import com.example.ui.components.computeAnimatedCornerFrameSpec
import com.example.ui.components.computeGridOverlayVisibilitySpec
import com.example.ui.components.computeTopDownTiltState
import com.example.ui.components.drawAnimatedCornerBrackets
import com.example.ui.components.drawLaserSweepBeam
import com.example.ui.components.drawQuadLaserAndMesh
import com.example.ui.components.drawViewfinderAlignmentGrid
import com.example.ui.components.evaluateCameraCaptureGuidance
import com.example.ui.components.performScannerHaptic
import com.example.ui.components.rememberAnimatedDocumentQuadState
import com.example.ui.components.shouldTriggerEdgeSnapHaptic
import com.example.ui.theme.CameraActiveYellow
import com.example.ui.theme.OnOpticalTealDark
import com.example.ui.theme.ScannerHudSurface
import com.example.ui.theme.ScannerLaserCyan
import com.example.ui.theme.ScannerLaserGlow
import com.example.ui.theme.ScannerLevelGreen
import com.example.ui.theme.ScannerMaskScrim
import com.example.ui.theme.ScannerWarningAmber
import com.example.ui.theme.StudioBackgroundDark
import kotlinx.coroutines.delay
import java.io.File
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import kotlin.math.abs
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

private enum class CameraPreviewFilter(
    val label: String,
    val testTagSuffix: String,
    val mappedScanFilter: ScanFilter?,
    val icon: androidx.compose.ui.graphics.vector.ImageVector
) {
    NORMAL("Normal", "normal", null, Icons.Rounded.Palette),
    MAGIC_COLOR("Sihirli Renk", "magic_color", ScanFilter.MAGIC_COLOR, Icons.Rounded.AutoAwesome),
    BW_MAGIC_COLOR("S/B Sihirli", "bw_magic_color", ScanFilter.BW_MAGIC_COLOR, Icons.Rounded.FilterBAndW),
    GRAY_THRESHOLD("Gri Eşik", "gray_threshold", ScanFilter.GRAY_THRESHOLD, Icons.Rounded.Gradient),
    GRAYSCALE("Gri Tonlama", "grayscale", ScanFilter.GRAY, Icons.Rounded.Gradient),
    HIGH_CONTRAST("Yüksek Kontrast", "high_contrast", ScanFilter.VIVID, Icons.Rounded.Contrast),
    BLACK_WHITE("Siyah-Beyaz", "black_white", ScanFilter.BW, Icons.Rounded.FilterBAndW)
}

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
    onToggleSpiritLevel: (Boolean) -> Unit = {},
    onCapturedFile: (File, DocumentQuad?, ScanFilter?, Boolean, Boolean) -> Unit,
    onImportGallery: (List<Uri>) -> Unit,
    onOpenBatchReview: () -> Unit,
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

    BackHandler { onClose() }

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
    var showSpiritLevel by remember { mutableStateOf(settings.cameraSpiritLevelEnabled) }
    LaunchedEffect(settings.cameraGridGuide) {
        gridGuide = settings.cameraGridGuide
    }
    LaunchedEffect(settings.cameraSpiritLevelEnabled) {
        showSpiritLevel = settings.cameraSpiritLevelEnabled
    }
    var zoomRatio by remember { mutableFloatStateOf(1f) }
    var minZoomRatio by remember { mutableFloatStateOf(1f) }
    var maxZoomRatio by remember { mutableFloatStateOf(4f) }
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
    var lastRemovedPage by remember { mutableStateOf<Pair<Int, PendingScanPage>?>(null) }
    var showBatchManagerSheet by remember { mutableStateOf(false) }
    var wasDocDetectedForHaptic by remember { mutableStateOf(false) }
    var lastSnappedQuadForHaptic by remember { mutableStateOf<DocumentQuad?>(null) }
    var lastEdgeLockHapticMs by remember { mutableLongStateOf(0L) }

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
            analysisExecutor.shutdown()
        }
    }

    fun triggerCapture(instantOneTapEnhance: Boolean = false) {
        if (isCapturing) return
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

    LaunchedEffect(zoomRatio, cameraRef, minZoomRatio, maxZoomRatio) {
        val cam = cameraRef ?: return@LaunchedEffect
        runCatching { cam.cameraControl.setZoomRatio(zoomRatio.coerceIn(minZoomRatio, maxZoomRatio)) }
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
        if (cameraError == null && !isCapturing) {
            if (showSpiritLevel) {
                append(if (isCameraLevel) " • Açı Düz" else " • Açıyı Düzelt")
            }
            if (autoPerspectiveShadowFix) append(" • Oto Düzelt")
            if (previewFilter != CameraPreviewFilter.NORMAL) append(" • ${previewFilter.label}")
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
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
                                            if (settings.autoCapture && crispReady && prog >= 1f && !isCapturing) {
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
                .pointerInput(cameraRef, previewViewRef) {
                    detectTapGestures { tapOffset ->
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
            modifier = Modifier.fillMaxSize()
        )

        // Optional 2-Axis Top-Down Spirit-Bubble HUD Overlay
        AnimatedVisibility(
            visible = showSpiritLevel,
            enter = fadeIn(animationSpec = tween(180)),
            exit = fadeOut(animationSpec = tween(160)),
            modifier = Modifier
                .align(Alignment.Center)
                .padding(bottom = 84.dp)
        ) {
            TopDownSpiritBubbleOverlay(tiltState = tiltState)
        }

        // Shutter Flash
        if (flashFeedback) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.White.copy(alpha = 0.65f))
            )
        }

        // Minimal Uncluttered Top Bar (All frequent toggles live in bottom one-hand thumb dock)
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
                    onClick = onClose,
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
            CameraFrameQualityMeterBadge(quality = frameQuality)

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
            Surface(
                color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.96f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.5f)),
                shape = RoundedCornerShape(16.dp),
                shadowElevation = 6.dp,
                modifier = Modifier
                    .align(Alignment.Center)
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
                        text = cameraError.orEmpty(),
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
                            onClick = {
                                cameraError = null
                                isCapturing = false
                                autoCaptureProgress = 0f
                                stableFrames = 0
                                cameraBindAttempt++
                            },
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
                            onClick = {
                                safeLaunchActivityResult(
                                    context = context,
                                    launcher = galleryLauncher,
                                    input = PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                                    source = "Kamera Galeri Seçici",
                                    fallbackMessage = "Galeri seçici açılamadı."
                                )
                            },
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

        // Bottom Thumb-Zone Dock: Quick Controls + Capture Modes + Shutter
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .background(ScannerHudSurface.copy(alpha = 0.90f))
                .navigationBarsPadding()
                .padding(top = 10.dp, bottom = 16.dp, start = 14.dp, end = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            CameraBatchPreviewTray(
                pendingPages = pendingPages,
                onRemovePage = { index ->
                    pendingPages.getOrNull(index)?.let { removed ->
                        lastRemovedPage = index to removed
                        onRemovePendingPage(index)
                    }
                },
                onReviewAll = onOpenBatchReview,
                lastRemovedLabel = lastRemovedPage?.let { "Sayfa ${it.first + 1} kaldırıldı" },
                onUndoRemove = lastRemovedPage?.let { (idx, page) ->
                    {
                        onRestorePendingPage(idx, page)
                        lastRemovedPage = null
                    }
                },
                retakeTargetIndex = retakeTargetIndex,
                onCancelRetake = onCancelRetakePendingPage,
                onOpenBatchManager = { showBatchManagerSheet = true },
                modifier = Modifier.padding(bottom = 8.dp)
            )

            // Real-time Preview Filter Modes Strip
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .testTag("camera_filter_strip")
            ) {
                CameraPreviewFilter.entries.forEach { filter ->
                    val selected = previewFilter == filter
                    Surface(
                        onClick = { previewFilter = filter },
                        color = if (selected) ScannerLaserCyan.copy(alpha = 0.26f) else Color.White.copy(alpha = 0.08f),
                        border = BorderStroke(
                            width = 1.dp,
                            color = if (selected) ScannerLaserCyan else Color.White.copy(alpha = 0.22f)
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                            .testTag("camera_filter_${filter.testTagSuffix}")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = filter.icon,
                                contentDescription = "${filter.label} önizleme filtresi",
                                tint = if (selected) ScannerLaserCyan else Color.White,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = filter.label,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (selected) ScannerLaserCyan else Color.White,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // One-Handed Quick Controls Row (Thumb Reachable)
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
            ) {
                OneHandQuickControlPill(
                    selected = torchEnabled,
                    activeColor = CameraActiveYellow,
                    icon = if (torchEnabled) Icons.Rounded.FlashOn else Icons.Rounded.FlashOff,
                    label = if (torchEnabled) "Flaş Açık" else "Flaş",
                    contentDescription = "Flaş aç veya kapat",
                    onClick = { torchEnabled = !torchEnabled },
                    testTag = "camera_flash_button"
                )

                OneHandQuickControlPill(
                    selected = gridGuide != CameraGridGuide.NONE,
                    activeColor = if (isLowLightFrame && gridGuide != CameraGridGuide.NONE) ScannerWarningAmber else ScannerLaserCyan,
                    icon = when (gridGuide) {
                        CameraGridGuide.THIRDS -> Icons.Rounded.Grid3x3
                        CameraGridGuide.PERSPECTIVE -> Icons.Rounded.GridOn
                        CameraGridGuide.A4_FRAME -> Icons.Rounded.CropFree
                        CameraGridGuide.NONE -> Icons.Rounded.GridOff
                    },
                    label = "Izgara: ${gridGuide.label}",
                    contentDescription = "Izgara kılavuzunu değiştir",
                    onClick = {
                        val next = gridGuide.next()
                        gridGuide = next
                        onChangeGridGuide(next)
                    },
                    testTag = "camera_grid_button"
                )

                OneHandQuickControlPill(
                    selected = showSpiritLevel,
                    activeColor = if (isCameraLevel) ScannerLevelGreen else ScannerLaserCyan,
                    icon = Icons.Rounded.Straighten,
                    label = "Terazi",
                    contentDescription = "Su terazisini aç veya kapat",
                    onClick = {
                        val next = !showSpiritLevel
                        showSpiritLevel = next
                        onToggleSpiritLevel(next)
                    },
                    testTag = "camera_level_toggle"
                )

                val zoomStops = remember(minZoomRatio, maxZoomRatio) {
                    buildCameraZoomStops(minZoomRatio, maxZoomRatio)
                }
                val hasUltraWide = minZoomRatio < 0.92f
                val wideZoomTarget = remember(minZoomRatio) {
                    if (minZoomRatio < 0.92f) maxOf(minZoomRatio, 0.6f).coerceAtMost(0.9f) else 1f
                }

                if (hasUltraWide) {
                    OneHandQuickControlPill(
                        selected = zoomRatio < 0.95f,
                        activeColor = ScannerLaserCyan,
                        icon = Icons.Rounded.CropFree,
                        label = "A4 Geniş",
                        contentDescription = "Yakın A4 tarama için geniş açı lensi aç veya kapat",
                        onClick = {
                            val enableWide = zoomRatio >= 0.95f
                            zoomRatio = if (enableWide) wideZoomTarget else 1.0f
                            onTogglePreferWideAngleA4(enableWide)
                        },
                        testTag = "camera_wide_a4_toggle"
                    )
                }

                OneHandQuickControlPill(
                    selected = zoomRatio !in 0.95f..1.05f,
                    activeColor = ScannerLaserCyan,
                    icon = Icons.Rounded.ZoomIn,
                    label = formatZoomLabel(zoomRatio),
                    contentDescription = "Yakınlaştırmayı değiştir",
                    onClick = {
                        val currentIdx = zoomStops.indexOfFirst { kotlin.math.abs(it - zoomRatio) < 0.12f }
                        val nextIdx = if (currentIdx < 0) 0 else (currentIdx + 1) % zoomStops.size
                        zoomRatio = zoomStops[nextIdx]
                    },
                    testTag = "camera_zoom_button"
                )

                OneHandQuickControlPill(
                    selected = exposureStep != 0,
                    activeColor = CameraActiveYellow,
                    icon = Icons.Rounded.Exposure,
                    label = when (exposureStep) {
                        1 -> "+1 EV"
                        2 -> "+2 EV"
                        -1 -> "-1 EV"
                        else -> "Işık 0"
                    },
                    contentDescription = "Pozlama parlaklığını ayarla",
                    onClick = {
                        exposureStep = when (exposureStep) {
                            0 -> 1
                            1 -> 2
                            2 -> -1
                            else -> 0
                        }
                    },
                    testTag = "camera_exposure_button"
                )

                OneHandQuickControlPill(
                    selected = autoPerspectiveShadowFix,
                    activeColor = ScannerLaserCyan,
                    icon = Icons.Rounded.AutoFixHigh,
                    label = "Oto Perspektif",
                    contentDescription = "Otomatik perspektif ve gölge düzeltmeyi aç veya kapat",
                    onClick = { autoPerspectiveShadowFix = !autoPerspectiveShadowFix },
                    testTag = "camera_auto_fix_toggle"
                )

                OneHandQuickControlPill(
                    selected = settings.autoCapture,
                    activeColor = ScannerLaserCyan,
                    icon = Icons.Rounded.DocumentScanner,
                    label = "Oto",
                    contentDescription = "Otomatik çekimi aç veya kapat",
                    onClick = { onToggleAutoCapture(!settings.autoCapture) },
                    testTag = "camera_auto_toggle"
                )

                OneHandQuickControlPill(
                    selected = settings.autoAiRefine,
                    activeColor = ScannerLaserCyan,
                    icon = Icons.Rounded.AutoAwesome,
                    label = "YZ",
                    contentDescription = "Yapay zeka kenar düzeltmeyi aç veya kapat",
                    onClick = { onToggleAutoAi(!settings.autoAiRefine) },
                    testTag = "camera_ai_toggle"
                )

                val isQuickOcr = captureMode == CaptureMode.OCR
                OneHandQuickControlPill(
                    selected = isQuickOcr,
                    activeColor = ScannerLaserCyan,
                    icon = Icons.Rounded.TextFields,
                    label = "Doğrudan OCR",
                    contentDescription = "Doğrudan OCR metin tarama modunu aç veya kapat",
                    onClick = {
                        onChangeMode(if (isQuickOcr) CaptureMode.SINGLE else CaptureMode.OCR)
                    },
                    testTag = "camera_quick_ocr_toggle"
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Mode Switcher (horizontally scrollable for all CamScanner modes)
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.horizontalScroll(rememberScrollState())
            ) {
                CaptureMode.entries.forEach { mode ->
                    val selected = mode == captureMode
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { onChangeMode(mode) }
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                            .testTag("capture_mode_${mode.name.lowercase()}")
                    ) {
                        Text(
                            text = mode.label,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (selected) ScannerLaserCyan else Color.White.copy(alpha = 0.68f),
                            maxLines = 1
                        )
                        Spacer(modifier = Modifier.height(3.dp))
                        Box(
                            modifier = Modifier
                                .size(width = 18.dp, height = 3.dp)
                                .clip(CircleShape)
                                .background(if (selected) ScannerLaserCyan else Color.Transparent)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Gallery Import
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .size(width = 72.dp, height = 68.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable {
                            safeLaunchActivityResult(
                                context = context,
                                launcher = galleryLauncher,
                                input = PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                                source = "Kamera Galeri Seçici",
                                fallbackMessage = "Galeri seçici açılamadı."
                            )
                        }
                        .testTag("camera_gallery_button"),
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PhotoLibrary,
                        contentDescription = "Galeriden seç",
                        tint = Color.White,
                        modifier = Modifier.size(26.dp)
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Galeri",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.85f)
                    )
                }

                // Shutter Button with Auto-Capture Ring
                Box(
                    modifier = Modifier
                        .size(82.dp)
                        .clip(CircleShape)
                        .clickable(enabled = !isCapturing) { triggerCapture(instantOneTapEnhance = false) }
                        .testTag("camera_shutter_button"),
                    contentAlignment = Alignment.Center
                ) {
                    val animProgress by animateFloatAsState(
                        targetValue = autoCaptureProgress,
                        animationSpec = tween(durationMillis = 120),
                        label = "autoCaptureRing"
                    )
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val strokeW = 4.dp.toPx()
                        drawCircle(
                            color = Color.White.copy(alpha = 0.45f),
                            style = Stroke(width = strokeW)
                        )
                        if (animProgress > 0.01f) {
                            drawArc(
                                color = ScannerLaserCyan,
                                startAngle = -90f,
                                sweepAngle = 360f * animProgress,
                                useCenter = false,
                                style = Stroke(width = strokeW + 2.dp.toPx(), cap = StrokeCap.Round)
                            )
                        }
                    }
                    Box(
                        modifier = Modifier
                            .size(64.dp)
                            .clip(CircleShape)
                            .background(if (isCapturing) ScannerLaserCyan else Color.White)
                    )
                }

                // Batch Thumbnail Stack / One-Tap Instant Perspective & Shadow Capture
                Box(
                    modifier = Modifier.size(width = 72.dp, height = 68.dp),
                    contentAlignment = Alignment.Center
                ) {
                    if (pendingPages.isNotEmpty()) {
                        Box(
                            modifier = Modifier
                                .size(60.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { onOpenBatchReview() }
                                .testTag("camera_batch_done_button")
                        ) {
                            AsyncImage(
                                model = File(pendingPages.last().originalPath),
                                contentDescription = "Çekilen sayfalar",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(Color.Black.copy(alpha = 0.35f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = "İlerle",
                                    tint = ScannerLaserCyan,
                                    modifier = Modifier.size(26.dp)
                                )
                            }
                            Surface(
                                color = ScannerLaserCyan,
                                shape = CircleShape,
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(3.dp)
                            ) {
                                Text(
                                    text = "${pendingPages.size}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.Black,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                )
                            }
                        }
                    } else if (captureMode != CaptureMode.BATCH) {
                        Surface(
                            onClick = { if (!isCapturing) triggerCapture(instantOneTapEnhance = true) },
                            enabled = !isCapturing,
                            color = ScannerLaserCyan.copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, ScannerLaserCyan.copy(alpha = 0.65f)),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .size(width = 72.dp, height = 64.dp)
                                .testTag("camera_one_tap_fix_capture")
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center,
                                modifier = Modifier.padding(horizontal = 4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AutoFixHigh,
                                    contentDescription = "Tek dokunuşla çek, perspektif ve gölge düzelt",
                                    tint = ScannerLaserCyan,
                                    modifier = Modifier.size(22.dp)
                                )
                                Spacer(modifier = Modifier.height(3.dp))
                                Text(
                                    text = "Oto Düzelt",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ScannerLaserCyan,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showBatchManagerSheet && pendingPages.isNotEmpty()) {
        CameraBatchManagerSheet(
            pendingPages = pendingPages,
            retakeTargetIndex = retakeTargetIndex,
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
            onProceedToCrop = {
                showBatchManagerSheet = false
                onOpenBatchReview()
            },
            onDismiss = { showBatchManagerSheet = false }
        )
    }
}

@Composable
private fun OneHandQuickControlPill(
    selected: Boolean,
    activeColor: Color,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    contentDescription: String,
    onClick: () -> Unit,
    testTag: String
) {
    Surface(
        onClick = onClick,
        color = if (selected) activeColor.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.08f),
        border = BorderStroke(
            width = 1.dp,
            color = if (selected) activeColor else Color.White.copy(alpha = 0.22f)
        ),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = if (selected) activeColor else Color.White,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(5.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = if (selected) activeColor else Color.White,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun LiveDocumentOverlay(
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
    modifier: Modifier = Modifier
) {
    val restingQuad = remember { cameraRestingGuideQuad() }
    val isDetectedVisible = detected && quad != null
    val targetQuad = if (isDetectedVisible) quad!! else restingQuad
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
    val isStrongLock = detected && isLevel && perspectiveBalance >= 0.72f && autoCaptureProgress >= 0.35f
    val activeGuideColor by animateColorAsState(
        targetValue = when {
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
            showSpiritLevel = showSpiritLevel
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

            // Fill translucent highlight inside detected document (with snap lock-in flash)
            val baseFill = if (isStrongLock) ScannerLevelGreen.copy(alpha = 0.16f) else ScannerLaserGlow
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

@Composable
private fun CameraPermissionFallback(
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
