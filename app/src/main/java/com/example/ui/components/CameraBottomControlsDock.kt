package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.material.icons.rounded.GridOn
import androidx.compose.material.icons.rounded.LibraryAdd
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Straighten
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.scanner.CameraGridGuide
import com.example.scanner.CaptureMode
import com.example.scanner.PendingScanPage
import com.example.scanner.ScanFilter
import com.example.ui.screens.buildCameraZoomStops
import com.example.ui.screens.formatZoomLabel
import com.example.ui.theme.CameraActiveYellow
import com.example.ui.theme.ScannerHudSurface
import com.example.ui.theme.ScannerLaserCyan
import com.example.ui.theme.ScannerLevelGreen
import com.example.ui.theme.ScannerWarningAmber
import java.io.File
import kotlin.math.abs

enum class CameraPreviewFilter(
    val label: String,
    val testTagSuffix: String,
    val mappedScanFilter: ScanFilter?,
    val icon: ImageVector
) {
    NORMAL("Normal", "normal", null, Icons.Rounded.Palette),
    MAGIC_COLOR("Sihirli Renk", "magic_color", ScanFilter.MAGIC_COLOR, Icons.Rounded.AutoAwesome),
    INK_POP("Mürekkep+", "ink_pop", ScanFilter.INK_POP, Icons.Rounded.AutoFixHigh),
    BW_MAGIC_COLOR("S/B Sihirli", "bw_magic_color", ScanFilter.BW_MAGIC_COLOR, Icons.Rounded.FilterBAndW),
    BW_HIGH_CONTRAST("S/B+", "bw_high_contrast", ScanFilter.BW_HIGH_CONTRAST, Icons.Rounded.FilterBAndW),
    BW_OTSU("Otsu S/B", "bw_otsu", ScanFilter.BW_OTSU, Icons.Rounded.FilterBAndW),
    WOLF_BW("Wolf S/B", "wolf_bw", ScanFilter.WOLF_BW, Icons.Rounded.FilterBAndW),
    GRAY_THRESHOLD("Gri Eşik", "gray_threshold", ScanFilter.GRAY_THRESHOLD, Icons.Rounded.Gradient),
    GRAYSCALE("Gri Tonlama", "grayscale", ScanFilter.GRAY, Icons.Rounded.Gradient),
    HIGH_CONTRAST("Yüksek Kontrast", "high_contrast", ScanFilter.VIVID, Icons.Rounded.Contrast),
    BLACK_WHITE("Siyah-Beyaz", "black_white", ScanFilter.BW, Icons.Rounded.FilterBAndW),
    WHITEBOARD("Tahta", "whiteboard", ScanFilter.WHITEBOARD, Icons.Rounded.AutoAwesome),
    OCR_ULTRA("OCR+", "ocr_ultra", ScanFilter.OCR_ULTRA, Icons.Rounded.TextFields),
    ECO_PRINT("Toner", "eco_print", ScanFilter.ECO_PRINT, Icons.Rounded.Contrast),
    SEPIA_ARCHIVE("Sepya", "sepia_archive", ScanFilter.SEPIA_ARCHIVE, Icons.Rounded.Palette)
}

/**
 * Bottom one-hand thumb dock for the camera viewfinder containing the batch tray,
 * real-time filter strip, quick capture toggles (including the 2s/5s self-timer),
 * mode switcher, gallery picker, shutter button, and batch/one-tap action slot.
 */
@Composable
fun CameraBottomControlsDock(
    pendingPages: List<PendingScanPage>,
    retakeTargetIndex: Int?,
    lastRemovedLabel: String?,
    previewFilter: CameraPreviewFilter,
    torchEnabled: Boolean,
    gridGuide: CameraGridGuide,
    isLowLightFrame: Boolean,
    showSpiritLevel: Boolean,
    isCameraLevel: Boolean,
    timerSeconds: Int,
    isTimerCountingDown: Boolean,
    timerCountdownProgress: Float,
    zoomRatio: Float,
    minZoomRatio: Float,
    maxZoomRatio: Float,
    exposureStep: Int,
    autoPerspectiveShadowFix: Boolean,
    autoCaptureEnabled: Boolean,
    autoAiEnabled: Boolean,
    captureMode: CaptureMode,
    isCapturing: Boolean,
    autoCaptureProgress: Float,
    onRemovePendingPage: (Int) -> Unit,
    onUndoRemovePendingPage: (() -> Unit)?,
    onCancelRetakePendingPage: () -> Unit,
    onOpenBatchManager: () -> Unit,
    onOpenBatchReview: () -> Unit,
    onQuickBundlePdf: (() -> Unit)? = null,
    onSelectPreviewFilter: (CameraPreviewFilter) -> Unit,
    onToggleTorch: () -> Unit,
    onCycleGridGuide: () -> Unit,
    onOpenGridCustomize: () -> Unit = {},
    onToggleSpiritLevel: () -> Unit,
    onCycleTimerSeconds: () -> Unit,
    onToggleWideA4: (Float) -> Unit,
    onChangeZoom: (Float) -> Unit,
    onCycleExposure: () -> Unit,
    onToggleAutoPerspectiveShadowFix: () -> Unit,
    onToggleAutoCapture: () -> Unit,
    onToggleAutoAi: () -> Unit,
    onChangeMode: (CaptureMode) -> Unit,
    onPickFromGallery: () -> Unit,
    onShutterClick: () -> Unit,
    onOneTapFixCapture: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(ScannerHudSurface.copy(alpha = 0.90f))
            .navigationBarsPadding()
            .padding(top = 10.dp, bottom = 16.dp, start = 14.dp, end = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        CameraBatchPreviewTray(
            pendingPages = pendingPages,
            onRemovePage = onRemovePendingPage,
            onReviewAll = onOpenBatchReview,
            lastRemovedLabel = lastRemovedLabel,
            onUndoRemove = onUndoRemovePendingPage,
            retakeTargetIndex = retakeTargetIndex,
            onCancelRetake = onCancelRetakePendingPage,
            onOpenBatchManager = onOpenBatchManager,
            onQuickBundlePdf = onQuickBundlePdf,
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
                    onClick = { onSelectPreviewFilter(filter) },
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
                onClick = onToggleTorch,
                testTag = "camera_flash_button"
            )

            OneHandQuickControlPill(
                selected = timerSeconds > 0,
                activeColor = CameraActiveYellow,
                icon = Icons.Rounded.Timer,
                label = if (timerSeconds > 0) "$timerSeconds sn" else "Zamanlayıcı",
                contentDescription = if (timerSeconds > 0) {
                    "Zamanlayıcı $timerSeconds saniye, değiştirmek için dokunun"
                } else {
                    "Zamanlayıcı kapalı, 2 veya 5 saniyeye ayarlamak için dokunun"
                },
                onClick = onCycleTimerSeconds,
                testTag = "camera_timer_button"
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
                onClick = onCycleGridGuide,
                testTag = "camera_grid_button"
            )

            OneHandQuickControlPill(
                selected = false,
                activeColor = ScannerLaserCyan,
                icon = Icons.Rounded.Tune,
                label = "Izgara Ayarı",
                contentDescription = "3×3 hizalama ızgarasını özelleştir",
                onClick = onOpenGridCustomize,
                testTag = "camera_grid_customize_button"
            )

            OneHandQuickControlPill(
                selected = showSpiritLevel,
                activeColor = if (isCameraLevel) ScannerLevelGreen else ScannerLaserCyan,
                icon = Icons.Rounded.Straighten,
                label = "Terazi",
                contentDescription = "Su terazisini aç veya kapat",
                onClick = onToggleSpiritLevel,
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
                    onClick = { onToggleWideA4(wideZoomTarget) },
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
                    val currentIdx = zoomStops.indexOfFirst { abs(it - zoomRatio) < 0.12f }
                    val nextIdx = if (currentIdx < 0) 0 else (currentIdx + 1) % zoomStops.size
                    onChangeZoom(zoomStops[nextIdx])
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
                onClick = onCycleExposure,
                testTag = "camera_exposure_button"
            )

            OneHandQuickControlPill(
                selected = autoPerspectiveShadowFix,
                activeColor = ScannerLaserCyan,
                icon = Icons.Rounded.AutoFixHigh,
                label = "Oto Perspektif",
                contentDescription = "Otomatik perspektif ve gölge düzeltmeyi aç veya kapat",
                onClick = onToggleAutoPerspectiveShadowFix,
                testTag = "camera_auto_fix_toggle"
            )

            OneHandQuickControlPill(
                selected = autoCaptureEnabled,
                activeColor = ScannerLaserCyan,
                icon = Icons.Rounded.DocumentScanner,
                label = "Oto",
                contentDescription = "Otomatik çekimi aç veya kapat",
                onClick = onToggleAutoCapture,
                testTag = "camera_auto_toggle"
            )

            OneHandQuickControlPill(
                selected = autoAiEnabled,
                activeColor = ScannerLaserCyan,
                icon = Icons.Rounded.AutoAwesome,
                label = "YZ",
                contentDescription = "Yapay zeka kenar düzeltmeyi aç veya kapat",
                onClick = onToggleAutoAi,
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
                    .clickable(onClick = onPickFromGallery)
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

            // Shutter Button with Auto-Capture / Self-Timer Ring
            Box(
                modifier = Modifier
                    .size(82.dp)
                    .clip(CircleShape)
                    .clickable(enabled = !isCapturing, onClick = onShutterClick)
                    .testTag("camera_shutter_button"),
                contentAlignment = Alignment.Center
            ) {
                val targetRing = if (isTimerCountingDown) timerCountdownProgress else autoCaptureProgress
                val animProgress by animateFloatAsState(
                    targetValue = targetRing,
                    animationSpec = tween(durationMillis = if (isTimerCountingDown) 60 else 120),
                    label = "autoCaptureRing"
                )
                val ringColor = if (isTimerCountingDown) CameraActiveYellow else ScannerLaserCyan
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val strokeW = 4.dp.toPx()
                    drawCircle(
                        color = Color.White.copy(alpha = 0.45f),
                        style = Stroke(width = strokeW)
                    )
                    if (animProgress > 0.01f) {
                        drawArc(
                            color = ringColor,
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
                        .background(
                            when {
                                isTimerCountingDown -> CameraActiveYellow
                                isCapturing -> ScannerLaserCyan
                                else -> Color.White
                            }
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    if (isTimerCountingDown) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Geri sayımı iptal et",
                            tint = Color.Black,
                            modifier = Modifier.size(28.dp)
                        )
                    } else if (timerSeconds > 0) {
                        Text(
                            text = "${timerSeconds}s",
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.Black,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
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
                            .clickable(onClick = onOpenBatchReview)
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
                } else if (captureMode == CaptureMode.BATCH) {
                    Surface(
                        onClick = onPickFromGallery,
                        enabled = !isCapturing,
                        color = ScannerLaserCyan.copy(alpha = 0.16f),
                        border = BorderStroke(1.dp, ScannerLaserCyan.copy(alpha = 0.65f)),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .size(width = 72.dp, height = 64.dp)
                            .testTag("camera_batch_multi_import_button")
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                            modifier = Modifier.padding(horizontal = 4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.LibraryAdd,
                                contentDescription = "Galeriden çoklu sayfa ekle",
                                tint = ScannerLaserCyan,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(modifier = Modifier.height(3.dp))
                            Text(
                                text = "Çoklu Ekle",
                                style = MaterialTheme.typography.labelSmall,
                                color = ScannerLaserCyan,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                        }
                    }
                } else {
                    Surface(
                        onClick = onOneTapFixCapture,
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

@Composable
fun OneHandQuickControlPill(
    selected: Boolean,
    activeColor: Color,
    icon: ImageVector,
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
