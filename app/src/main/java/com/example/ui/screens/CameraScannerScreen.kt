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
import android.net.Uri
import android.os.Build
import android.util.Log
import android.util.Size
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
import androidx.camera.core.resolutionselector.ResolutionSelector
import androidx.camera.core.resolutionselector.ResolutionStrategy
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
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
import androidx.compose.material.icons.rounded.Exposure
import androidx.compose.material.icons.rounded.FilterBAndW
import androidx.compose.material.icons.rounded.FlashOff
import androidx.compose.material.icons.rounded.FlashOn
import androidx.compose.material.icons.rounded.Gradient
import androidx.compose.material.icons.rounded.Grid3x3
import androidx.compose.material.icons.rounded.GridOff
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Straighten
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
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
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
import com.example.data.AppSettings
import com.example.scanner.CaptureMode
import com.example.scanner.DocumentEdgeDetector
import com.example.scanner.DocumentImageProcessor
import com.example.scanner.DocumentQuad
import com.example.scanner.PendingScanPage
import com.example.scanner.ScanFilter
import com.example.ui.theme.ScannerHudSurface
import com.example.ui.theme.ScannerLaserCyan
import com.example.ui.theme.ScannerLaserGlow
import com.example.ui.theme.ScannerMaskScrim
import kotlinx.coroutines.delay
import java.io.File
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.roundToInt
import kotlin.math.sqrt

private const val TAG = "CameraScannerScreen"

private enum class CameraGridGuide(val label: String) {
    THIRDS("3×3"),
    A4_FRAME("A4"),
    NONE("Kapalı");

    fun next(): CameraGridGuide = when (this) {
        THIRDS -> A4_FRAME
        A4_FRAME -> NONE
        NONE -> THIRDS
    }
}

private enum class CameraPreviewFilter(
    val label: String,
    val testTagSuffix: String,
    val mappedScanFilter: ScanFilter?,
    val icon: androidx.compose.ui.graphics.vector.ImageVector
) {
    NORMAL("Normal", "normal", null, Icons.Rounded.Palette),
    GRAYSCALE("Gri Tonlama", "grayscale", ScanFilter.GRAY, Icons.Rounded.Gradient),
    HIGH_CONTRAST("Yüksek Kontrast", "high_contrast", ScanFilter.VIVID, Icons.Rounded.Contrast),
    BLACK_WHITE("Siyah-Beyaz", "black_white", ScanFilter.BW, Icons.Rounded.FilterBAndW)
}

private fun buildPreviewColorMatrix(filter: CameraPreviewFilter): ColorMatrix? = when (filter) {
    CameraPreviewFilter.NORMAL -> null
    CameraPreviewFilter.GRAYSCALE -> ColorMatrix().apply {
        setSaturation(0f)
    }
    CameraPreviewFilter.HIGH_CONTRAST -> {
        val c = 1.55f
        val t = (-0.5f * c + 0.5f) * 255f + 12f
        ColorMatrix().apply {
            setSaturation(1.08f)
            postConcat(
                ColorMatrix(
                    floatArrayOf(
                        c, 0f, 0f, 0f, t,
                        0f, c, 0f, 0f, t,
                        0f, 0f, c, 0f, t,
                        0f, 0f, 0f, 1f, 0f
                    )
                )
            )
        }
    }
    CameraPreviewFilter.BLACK_WHITE -> {
        val c = 3.6f
        val t = (-0.5f * c + 0.5f) * 255f + 22f
        ColorMatrix().apply {
            setSaturation(0f)
            postConcat(
                ColorMatrix(
                    floatArrayOf(
                        c, 0f, 0f, 0f, t,
                        0f, c, 0f, 0f, t,
                        0f, 0f, c, 0f, t,
                        0f, 0f, 0f, 1f, 0f
                    )
                )
            )
        }
    }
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
    onChangeMode: (CaptureMode) -> Unit,
    onToggleAutoCapture: (Boolean) -> Unit,
    onToggleAutoAi: (Boolean) -> Unit,
    onCapturedFile: (File, DocumentQuad?, ScanFilter?, Boolean, Boolean) -> Unit,
    onImportGallery: (List<Uri>) -> Unit,
    onOpenBatchReview: () -> Unit,
    onClose: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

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
            permissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    if (!hasCameraPermission) {
        CameraPermissionFallback(
            onRequestPermission = { permissionLauncher.launch(Manifest.permission.CAMERA) },
            onPickFromGallery = {
                galleryLauncher.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                )
            },
            onClose = onClose
        )
        return
    }

    var torchEnabled by remember { mutableStateOf(false) }
    var gridGuide by remember { mutableStateOf(CameraGridGuide.THIRDS) }
    var showSpiritLevel by remember { mutableStateOf(true) }
    var zoomRatio by remember { mutableFloatStateOf(1f) }
    var exposureStep by remember { mutableIntStateOf(0) }
    var autoPerspectiveShadowFix by remember { mutableStateOf(true) }
    var previewFilter by remember { mutableStateOf(CameraPreviewFilter.NORMAL) }
    var isCapturing by remember { mutableStateOf(false) }
    var flashFeedback by remember { mutableStateOf(false) }
    var focusTapOffset by remember { mutableStateOf<Offset?>(null) }

    // Live accelerometer spirit-level state (degrees)
    var rollDegrees by remember { mutableFloatStateOf(0f) }
    var pitchDegrees by remember { mutableFloatStateOf(0f) }

    // Live edge detection state
    var detectedQuad by remember { mutableStateOf<DocumentQuad?>(null) }
    var isDocDetected by remember { mutableStateOf(false) }
    var stableFrames by remember { mutableIntStateOf(0) }
    var lastStableQuad by remember { mutableStateOf<DocumentQuad?>(null) }
    var autoCaptureProgress by remember { mutableFloatStateOf(0f) }
    var cameraError by remember { mutableStateOf<String?>(null) }

    val imageCapture = remember {
        ImageCapture.Builder()
            .setCaptureMode(ImageCapture.CAPTURE_MODE_MAXIMIZE_QUALITY)
            .build()
    }
    var cameraRef by remember { mutableStateOf<Camera?>(null) }
    var previewViewRef by remember { mutableStateOf<PreviewView?>(null) }
    val analysisExecutor = remember { Executors.newSingleThreadExecutor() }

    DisposableEffect(Unit) {
        val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
        val accel = sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        val listener = object : SensorEventListener {
            private var smoothRoll = 0f
            private var smoothPitch = 0f
            override fun onSensorChanged(event: SensorEvent?) {
                val values = event?.values ?: return
                if (values.size < 3) return
                val ax = values[0]
                val ay = values[1]
                val az = values[2]
                val rollRad = atan2(-ax.toDouble(), sqrt((ay * ay + az * az).toDouble()))
                val pitchRad = atan2(-ay.toDouble(), sqrt((ax * ax + az * az).toDouble()))
                val rawRoll = Math.toDegrees(rollRad).toFloat().coerceIn(-45f, 45f)
                val rawPitch = Math.toDegrees(pitchRad).toFloat().coerceIn(-45f, 45f)
                smoothRoll = smoothRoll * 0.78f + rawRoll * 0.22f
                smoothPitch = smoothPitch * 0.78f + rawPitch * 0.22f
                rollDegrees = smoothRoll
                pitchDegrees = smoothPitch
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
                    isCapturing = false
                    autoCaptureProgress = 0f
                    cameraError = "Fotoğraf çekilemedi: ${exception.localizedMessage ?: "Hata"}"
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

    LaunchedEffect(zoomRatio, cameraRef) {
        val cam = cameraRef ?: return@LaunchedEffect
        val maxZoom = cam.cameraInfo.zoomState.value?.maxZoomRatio ?: 4f
        runCatching { cam.cameraControl.setZoomRatio(zoomRatio.coerceIn(1f, maxZoom)) }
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

    val isCameraLevel = abs(rollDegrees) <= 2.5f && abs(pitchDegrees) <= 2.5f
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
        AndroidView(
            factory = { ctx ->
                val previewView = PreviewView(ctx).apply {
                    implementationMode = PreviewView.ImplementationMode.COMPATIBLE
                    scaleType = PreviewView.ScaleType.FILL_CENTER
                }
                applyLivePreviewFilter(previewView, previewFilter)

                val providerFuture = ProcessCameraProvider.getInstance(ctx)
                providerFuture.addListener({
                    try {
                        val provider = providerFuture.get()
                        val preview = Preview.Builder().build().also {
                            it.surfaceProvider = previewView.surfaceProvider
                        }

                        val resolutionSelector = ResolutionSelector.Builder()
                            .setResolutionStrategy(
                                ResolutionStrategy(
                                    Size(640, 480),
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
                                val res = DocumentEdgeDetector.detectFromYPlane(
                                    yBuffer = yPlane.buffer,
                                    width = imageProxy.width,
                                    height = imageProxy.height,
                                    rowStride = yPlane.rowStride,
                                    pixelStride = yPlane.pixelStride,
                                    rotationDegrees = imageProxy.imageInfo.rotationDegrees
                                )

                                ContextCompat.getMainExecutor(ctx).execute {
                                    if (res.detected && settings.autoEdgeDetection) {
                                        detectedQuad = res.quad
                                        isDocDetected = true
                                        val prev = lastStableQuad
                                        if (prev != null && res.quad.isRoughlyEqual(prev, 0.055f)) {
                                            stableFrames++
                                            val prog = (stableFrames / 9f).coerceIn(0f, 1f)
                                            autoCaptureProgress = prog
                                            if (settings.autoCapture && prog >= 1f && !isCapturing) {
                                                triggerCapture()
                                            }
                                        } else {
                                            lastStableQuad = res.quad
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
                    } catch (e: Exception) {
                        Log.e(TAG, "CameraX bind failed", e)
                        cameraError = "Kamera açılamadı. Galeriden belge seçebilirsiniz."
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

        // Smooth Live Polygon & Grid Guide Overlay
        LiveDocumentOverlay(
            quad = if (settings.autoEdgeDetection) detectedQuad else null,
            detected = settings.autoEdgeDetection && isDocDetected,
            gridGuide = gridGuide,
            isIdMode = captureMode == CaptureMode.ID,
            isBookMode = captureMode == CaptureMode.BOOK,
            modifier = Modifier.fillMaxSize()
        )

        // Spirit Level HUD Overlay
        if (showSpiritLevel) {
            SpiritLevelOverlay(
                rollDegrees = rollDegrees,
                pitchDegrees = pitchDegrees,
                isLevel = isCameraLevel,
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(bottom = 110.dp)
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

            if (showSpiritLevel) {
                val levelColor by animateColorAsState(
                    targetValue = if (isCameraLevel) Color(0xFF22C55E) else Color(0xFFFBBF24),
                    label = "spiritBadgeColor"
                )
                Surface(
                    color = ScannerHudSurface,
                    border = BorderStroke(1.dp, levelColor.copy(alpha = 0.7f)),
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.testTag("camera_spirit_level_badge")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Straighten,
                            contentDescription = "Su terazisi açısı",
                            tint = levelColor,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = if (isCameraLevel) "Düz" else "${abs(rollDegrees).roundToInt()}°",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = levelColor
                        )
                    }
                }
            } else {
                Spacer(modifier = Modifier.width(48.dp))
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
                    activeColor = Color(0xFFFDE047),
                    icon = if (torchEnabled) Icons.Rounded.FlashOn else Icons.Rounded.FlashOff,
                    label = if (torchEnabled) "Flaş Açık" else "Flaş",
                    contentDescription = "Flaş aç veya kapat",
                    onClick = { torchEnabled = !torchEnabled },
                    testTag = "camera_flash_button"
                )

                OneHandQuickControlPill(
                    selected = gridGuide != CameraGridGuide.NONE,
                    activeColor = ScannerLaserCyan,
                    icon = when (gridGuide) {
                        CameraGridGuide.THIRDS -> Icons.Rounded.Grid3x3
                        CameraGridGuide.A4_FRAME -> Icons.Rounded.CropFree
                        CameraGridGuide.NONE -> Icons.Rounded.GridOff
                    },
                    label = "Izgara: ${gridGuide.label}",
                    contentDescription = "Izgara kılavuzunu değiştir",
                    onClick = { gridGuide = gridGuide.next() },
                    testTag = "camera_grid_button"
                )

                OneHandQuickControlPill(
                    selected = showSpiritLevel,
                    activeColor = if (isCameraLevel) Color(0xFF22C55E) else ScannerLaserCyan,
                    icon = Icons.Rounded.Straighten,
                    label = "Terazi",
                    contentDescription = "Su terazisini aç veya kapat",
                    onClick = { showSpiritLevel = !showSpiritLevel },
                    testTag = "camera_level_toggle"
                )

                OneHandQuickControlPill(
                    selected = zoomRatio > 1.05f,
                    activeColor = ScannerLaserCyan,
                    icon = Icons.Rounded.ZoomIn,
                    label = when {
                        zoomRatio >= 1.9f -> "2.0x"
                        zoomRatio >= 1.4f -> "1.5x"
                        else -> "1.0x"
                    },
                    contentDescription = "Yakınlaştırmayı değiştir",
                    onClick = {
                        zoomRatio = when {
                            zoomRatio < 1.3f -> 1.5f
                            zoomRatio < 1.8f -> 2.0f
                            else -> 1.0f
                        }
                    },
                    testTag = "camera_zoom_button"
                )

                OneHandQuickControlPill(
                    selected = exposureStep != 0,
                    activeColor = Color(0xFFFDE047),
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
                            galleryLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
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
private fun SpiritLevelOverlay(
    rollDegrees: Float,
    pitchDegrees: Float,
    isLevel: Boolean,
    modifier: Modifier = Modifier
) {
    val animRoll by animateFloatAsState(
        targetValue = rollDegrees,
        animationSpec = spring(stiffness = 300f),
        label = "spiritRoll"
    )
    val animPitch by animateFloatAsState(
        targetValue = pitchDegrees,
        animationSpec = spring(stiffness = 300f),
        label = "spiritPitch"
    )
    val levelColor by animateColorAsState(
        targetValue = if (isLevel) Color(0xFF22C55E) else Color.White.copy(alpha = 0.85f),
        label = "spiritColor"
    )

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Canvas(modifier = Modifier.size(width = 160.dp, height = 40.dp)) {
            val w = size.width
            val h = size.height
            val cx = w / 2f
            val cy = h / 2f

            // Outer horizon track
            drawRoundRect(
                color = Color.Black.copy(alpha = 0.42f),
                topLeft = Offset(8.dp.toPx(), cy - 9.dp.toPx()),
                size = ComposeSize(w - 16.dp.toPx(), 18.dp.toPx()),
                cornerRadius = CornerRadius(9.dp.toPx(), 9.dp.toPx())
            )
            drawRoundRect(
                color = levelColor.copy(alpha = 0.55f),
                topLeft = Offset(8.dp.toPx(), cy - 9.dp.toPx()),
                size = ComposeSize(w - 16.dp.toPx(), 18.dp.toPx()),
                cornerRadius = CornerRadius(9.dp.toPx(), 9.dp.toPx()),
                style = Stroke(width = 1.2.dp.toPx())
            )

            // Center alignment ticks
            val tickGap = 11.dp.toPx()
            drawLine(
                color = levelColor,
                start = Offset(cx - tickGap, cy - 11.dp.toPx()),
                end = Offset(cx - tickGap, cy + 11.dp.toPx()),
                strokeWidth = 1.5.dp.toPx()
            )
            drawLine(
                color = levelColor,
                start = Offset(cx + tickGap, cy - 11.dp.toPx()),
                end = Offset(cx + tickGap, cy + 11.dp.toPx()),
                strokeWidth = 1.5.dp.toPx()
            )

            // Moving bubble driven by lateral roll & slight pitch
            val maxShiftX = (w / 2f) - 20.dp.toPx()
            val bubbleX = (cx + (animRoll / 20f).coerceIn(-1f, 1f) * maxShiftX)
            val bubbleY = (cy + (animPitch / 25f).coerceIn(-1f, 1f) * 4.dp.toPx())
            drawCircle(
                color = levelColor,
                radius = 6.5.dp.toPx(),
                center = Offset(bubbleX, bubbleY)
            )
            drawCircle(
                color = Color.White.copy(alpha = 0.7f),
                radius = 2.5.dp.toPx(),
                center = Offset(bubbleX - 1.5.dp.toPx(), bubbleY - 1.5.dp.toPx())
            )
        }
    }
}

@Composable
private fun LiveDocumentOverlay(
    quad: DocumentQuad?,
    detected: Boolean,
    gridGuide: CameraGridGuide,
    isIdMode: Boolean,
    isBookMode: Boolean,
    modifier: Modifier = Modifier
) {
    val tlx by animateFloatAsState(quad?.topLeft?.x ?: 0.1f, spring(stiffness = 380f), label = "tlx")
    val tly by animateFloatAsState(quad?.topLeft?.y ?: 0.18f, spring(stiffness = 380f), label = "tly")
    val trx by animateFloatAsState(quad?.topRight?.x ?: 0.9f, spring(stiffness = 380f), label = "trx")
    val tryY by animateFloatAsState(quad?.topRight?.y ?: 0.18f, spring(stiffness = 380f), label = "try")
    val brx by animateFloatAsState(quad?.bottomRight?.x ?: 0.9f, spring(stiffness = 380f), label = "brx")
    val bry by animateFloatAsState(quad?.bottomRight?.y ?: 0.78f, spring(stiffness = 380f), label = "bry")
    val blx by animateFloatAsState(quad?.bottomLeft?.x ?: 0.1f, spring(stiffness = 380f), label = "blx")
    val bly by animateFloatAsState(quad?.bottomLeft?.y ?: 0.78f, spring(stiffness = 380f), label = "bly")

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height

        when (gridGuide) {
            CameraGridGuide.THIRDS -> {
                val gridColor = Color.White.copy(alpha = 0.20f)
                for (i in 1..2) {
                    val x = w * i / 3f
                    val y = h * i / 3f
                    drawLine(gridColor, Offset(x, 0f), Offset(x, h), strokeWidth = 1.dp.toPx())
                    drawLine(gridColor, Offset(0f, y), Offset(w, y), strokeWidth = 1.dp.toPx())
                }
            }
            CameraGridGuide.A4_FRAME -> {
                val frameW = (w * 0.80f).coerceAtMost((h * 0.56f) * 0.707f)
                val frameH = frameW / 0.707f
                val left = (w - frameW) / 2f
                val top = (h * 0.43f) - (frameH / 2f)
                drawRect(
                    color = Color.White.copy(alpha = 0.45f),
                    topLeft = Offset(left, top),
                    size = ComposeSize(frameW, frameH),
                    style = Stroke(
                        width = 1.5.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 10f))
                    )
                )
                // Center crosshairs inside A4 guide
                drawLine(
                    color = Color.White.copy(alpha = 0.28f),
                    start = Offset(w / 2f - 14.dp.toPx(), h * 0.43f),
                    end = Offset(w / 2f + 14.dp.toPx(), h * 0.43f),
                    strokeWidth = 1.2.dp.toPx()
                )
                drawLine(
                    color = Color.White.copy(alpha = 0.28f),
                    start = Offset(w / 2f, h * 0.43f - 14.dp.toPx()),
                    end = Offset(w / 2f, h * 0.43f + 14.dp.toPx()),
                    strokeWidth = 1.2.dp.toPx()
                )
            }
            CameraGridGuide.NONE -> Unit
        }

        if (isBookMode) {
            val centerX = w / 2f
            drawLine(
                color = ScannerLaserCyan.copy(alpha = 0.9f),
                start = Offset(centerX, h * 0.12f),
                end = Offset(centerX, h * 0.74f),
                strokeWidth = 2.5.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(20f, 14f))
            )
            drawRect(
                color = ScannerLaserCyan.copy(alpha = 0.5f),
                topLeft = Offset(w * 0.05f, h * 0.12f),
                size = ComposeSize(w * 0.90f, h * 0.62f),
                style = Stroke(width = 1.8.dp.toPx())
            )
        }

        if (isIdMode) {
            val boxW = w * 0.84f
            val boxH = boxW / 1.586f
            val left = (w - boxW) / 2f
            val top = (h - boxH) / 2.3f
            drawRect(
                color = ScannerLaserCyan.copy(alpha = 0.85f),
                topLeft = Offset(left, top),
                size = ComposeSize(boxW, boxH),
                style = Stroke(
                    width = 2.5.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(18f, 12f))
                )
            )
        }

        if (detected && quad != null) {
            val p1 = Offset(tlx * w, tly * h)
            val p2 = Offset(trx * w, tryY * h)
            val p3 = Offset(brx * w, bry * h)
            val p4 = Offset(blx * w, bly * h)

            val path = Path().apply {
                moveTo(p1.x, p1.y)
                lineTo(p2.x, p2.y)
                lineTo(p3.x, p3.y)
                lineTo(p4.x, p4.y)
                close()
            }

            // Fill translucent highlight inside detected document
            drawPath(path = path, color = ScannerLaserGlow)
            // Outer glow stroke
            drawPath(
                path = path,
                color = ScannerLaserCyan.copy(alpha = 0.35f),
                style = Stroke(width = 8.dp.toPx())
            )
            // Crisp laser border
            drawPath(
                path = path,
                color = ScannerLaserCyan,
                style = Stroke(width = 2.5.dp.toPx())
            )

            // Corner nodes
            listOf(p1, p2, p3, p4).forEach { corner ->
                drawCircle(color = ScannerLaserCyan, radius = 7.dp.toPx(), center = corner)
                drawCircle(color = Color.White, radius = 3.5.dp.toPx(), center = corner)
            }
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
            .background(Color(0xFF0A0F1A))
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
                    contentColor = Color(0xFF042F2E)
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
