package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import android.util.Log
import android.util.Size
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview
import androidx.camera.core.resolutionselector.ResolutionSelector
import androidx.camera.core.resolutionselector.ResolutionStrategy
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DocumentScanner
import androidx.compose.material.icons.rounded.FlashOff
import androidx.compose.material.icons.rounded.FlashOn
import androidx.compose.material.icons.rounded.Grid3x3
import androidx.compose.material.icons.rounded.PhotoLibrary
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size as ComposeSize
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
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
import com.example.scanner.NormPoint
import com.example.scanner.PendingScanPage
import com.example.ui.theme.ScannerHudSurface
import com.example.ui.theme.ScannerLaserCyan
import com.example.ui.theme.ScannerLaserGlow
import com.example.ui.theme.ScannerMaskScrim
import kotlinx.coroutines.delay
import java.io.File
import java.util.concurrent.Executors

private const val TAG = "CameraScannerScreen"

@Composable
fun CameraScannerScreen(
    settings: AppSettings,
    captureMode: CaptureMode,
    pendingPages: List<PendingScanPage>,
    idFrontCaptured: Boolean = false,
    onChangeMode: (CaptureMode) -> Unit,
    onToggleAutoCapture: (Boolean) -> Unit,
    onToggleAutoAi: (Boolean) -> Unit,
    onCapturedFile: (File, DocumentQuad?) -> Unit,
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
    var showGrid by remember { mutableStateOf(true) }
    var isCapturing by remember { mutableStateOf(false) }
    var flashFeedback by remember { mutableStateOf(false) }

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
    val analysisExecutor = remember { Executors.newSingleThreadExecutor() }

    DisposableEffect(Unit) {
        onDispose {
            analysisExecutor.shutdown()
        }
    }

    fun triggerCapture() {
        if (isCapturing) return
        isCapturing = true
        flashFeedback = true
        val outputFile = File(
            DocumentImageProcessor.getTempDir(context),
            "raw_${System.currentTimeMillis()}.jpg"
        )
        val outputOpts = ImageCapture.OutputFileOptions.Builder(outputFile).build()
        val capturedQuad = if (isDocDetected) detectedQuad else null

        imageCapture.takePicture(
            outputOpts,
            ContextCompat.getMainExecutor(context),
            object : ImageCapture.OnImageSavedCallback {
                override fun onImageSaved(outputFileResults: ImageCapture.OutputFileResults) {
                    isCapturing = false
                    stableFrames = 0
                    autoCaptureProgress = 0f
                    onCapturedFile(outputFile, capturedQuad)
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
        cameraRef?.cameraControl?.enableTorch(torchEnabled)
    }

    val statusText = when {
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

                previewView
            },
            modifier = Modifier.fillMaxSize()
        )

        // Smooth Live Polygon Overlay
        if (settings.autoEdgeDetection) {
            LiveDocumentOverlay(
                quad = detectedQuad,
                detected = isDocDetected,
                showGrid = showGrid,
                isIdMode = captureMode == CaptureMode.ID,
                isBookMode = captureMode == CaptureMode.BOOK,
                modifier = Modifier.fillMaxSize()
            )
        } else if (showGrid || captureMode == CaptureMode.ID || captureMode == CaptureMode.BOOK) {
            LiveDocumentOverlay(
                quad = null,
                detected = false,
                showGrid = showGrid,
                isIdMode = captureMode == CaptureMode.ID,
                isBookMode = captureMode == CaptureMode.BOOK,
                modifier = Modifier.fillMaxSize()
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

        // Top HUD
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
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

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    // Auto Capture Toggle Pill
                    Surface(
                        onClick = { onToggleAutoCapture(!settings.autoCapture) },
                        color = if (settings.autoCapture) ScannerLaserCyan.copy(alpha = 0.24f) else ScannerHudSurface,
                        border = BorderStroke(
                            1.dp,
                            if (settings.autoCapture) ScannerLaserCyan else Color.White.copy(alpha = 0.25f)
                        ),
                        shape = RoundedCornerShape(20.dp),
                        modifier = Modifier.testTag("camera_auto_toggle")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DocumentScanner,
                                contentDescription = null,
                                tint = if (settings.autoCapture) ScannerLaserCyan else Color.White,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = "Oto",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (settings.autoCapture) ScannerLaserCyan else Color.White
                            )
                        }
                    }

                    // AI Refine Toggle Pill
                    Surface(
                        onClick = { onToggleAutoAi(!settings.autoAiRefine) },
                        color = if (settings.autoAiRefine) ScannerLaserCyan.copy(alpha = 0.24f) else ScannerHudSurface,
                        border = BorderStroke(
                            1.dp,
                            if (settings.autoAiRefine) ScannerLaserCyan else Color.White.copy(alpha = 0.25f)
                        ),
                        shape = RoundedCornerShape(20.dp),
                        modifier = Modifier.testTag("camera_ai_toggle")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = if (settings.autoAiRefine) ScannerLaserCyan else Color.White,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = "YZ",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (settings.autoAiRefine) ScannerLaserCyan else Color.White
                            )
                        }
                    }

                    Surface(color = ScannerHudSurface, shape = CircleShape) {
                        IconButton(onClick = { showGrid = !showGrid }) {
                            Icon(
                                imageVector = Icons.Rounded.Grid3x3,
                                contentDescription = "Izgara",
                                tint = if (showGrid) ScannerLaserCyan else Color.White
                            )
                        }
                    }

                    Surface(color = ScannerHudSurface, shape = CircleShape) {
                        IconButton(onClick = { torchEnabled = !torchEnabled }) {
                            Icon(
                                imageVector = if (torchEnabled) Icons.Rounded.FlashOn else Icons.Rounded.FlashOff,
                                contentDescription = "Flaş",
                                tint = if (torchEnabled) Color(0xFFFDE047) else Color.White
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Live Detection Status Chip
            Surface(
                color = ScannerHudSurface,
                border = BorderStroke(
                    1.dp,
                    if (isDocDetected) ScannerLaserCyan.copy(alpha = 0.8f) else Color.White.copy(alpha = 0.2f)
                ),
                shape = RoundedCornerShape(20.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(if (isDocDetected) ScannerLaserCyan else Color.White.copy(alpha = 0.6f))
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = statusText,
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White
                    )
                }
            }
        }

        // Bottom Controls
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .background(ScannerHudSurface.copy(alpha = 0.88f))
                .navigationBarsPadding()
                .padding(top = 12.dp, bottom = 18.dp, start = 20.dp, end = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Mode Switcher (horizontally scrollable for all 5 CamScanner modes)
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.horizontalScroll(rememberScrollState())
            ) {
                CaptureMode.entries.forEach { mode ->
                    val selected = mode == captureMode
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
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

            Spacer(modifier = Modifier.height(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Gallery Import
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .size(width = 68.dp, height = 68.dp)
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
                        .clickable(enabled = !isCapturing) { triggerCapture() }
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

                // Batch Thumbnail Stack / Proceed Button
                Box(
                    modifier = Modifier.size(width = 68.dp, height = 68.dp),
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
                    }
                }
            }
        }
    }
}

@Composable
private fun LiveDocumentOverlay(
    quad: DocumentQuad?,
    detected: Boolean,
    showGrid: Boolean,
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

        if (showGrid) {
            val gridColor = Color.White.copy(alpha = 0.18f)
            for (i in 1..2) {
                val x = w * i / 3f
                val y = h * i / 3f
                drawLine(gridColor, Offset(x, 0f), Offset(x, h), strokeWidth = 1.dp.toPx())
                drawLine(gridColor, Offset(0f, y), Offset(w, y), strokeWidth = 1.dp.toPx())
            }
        }

        if (isBookMode) {
            val centerX = w / 2f
            drawLine(
                color = ScannerLaserCyan.copy(alpha = 0.9f),
                start = Offset(centerX, h * 0.12f),
                end = Offset(centerX, h * 0.80f),
                strokeWidth = 2.5.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(20f, 14f))
            )
            drawRect(
                color = ScannerLaserCyan.copy(alpha = 0.5f),
                topLeft = Offset(w * 0.05f, h * 0.12f),
                size = ComposeSize(w * 0.90f, h * 0.68f),
                style = Stroke(width = 1.8.dp.toPx())
            )
        }

        if (isIdMode) {
            val boxW = w * 0.84f
            val boxH = boxW / 1.586f
            val left = (w - boxW) / 2f
            val top = (h - boxH) / 2.2f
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
