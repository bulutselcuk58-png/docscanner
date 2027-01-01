package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.CenterFocusStrong
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CropFree
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Flare
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.ScreenRotation
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.scanner.CameraFrameQuality
import com.example.scanner.PendingScanPage
import com.example.ui.theme.ErrorLight
import com.example.ui.theme.FavoriteGold
import com.example.ui.theme.HighlightCyanSwatch
import com.example.ui.theme.PaperSheetInkDark
import com.example.ui.theme.ScannerInfoBlue
import com.example.ui.theme.ScannerLevelGreen
import com.example.ui.theme.ScannerTiltOrange
import com.example.ui.theme.StudioBackgroundDark
import com.example.ui.theme.StudioSurfaceVariantDark
import java.io.File
import kotlin.math.abs

enum class CameraGuidanceState {
    READY,
    LOW_LIGHT,
    TILTED,
    HOLD_STEADY
}

fun evaluateCameraCaptureGuidance(
    hasQuad: Boolean,
    rollDegrees: Float,
    pitchDegrees: Float,
    brightnessLuma: Float?
): CameraGuidanceState {
    if (brightnessLuma != null && brightnessLuma < 52f) {
        return CameraGuidanceState.LOW_LIGHT
    }
    if (abs(rollDegrees) > 10f || abs(pitchDegrees) > 18f) {
        return CameraGuidanceState.TILTED
    }
    if (!hasQuad) {
        return CameraGuidanceState.HOLD_STEADY
    }
    return CameraGuidanceState.READY
}

fun formatCameraGuidanceLabel(state: CameraGuidanceState): String = when (state) {
    CameraGuidanceState.READY -> "Belge hizalandı • Çekime hazır"
    CameraGuidanceState.LOW_LIGHT -> "Ortam karanlık • Flaşı açabilirsiniz"
    CameraGuidanceState.TILTED -> "Telefonu düzleştirin"
    CameraGuidanceState.HOLD_STEADY -> "Belgeyi çerçeveye alın ve sabit tutun"
}

@Composable
fun CameraLiveGuidanceBadge(
    state: CameraGuidanceState,
    modifier: Modifier = Modifier
) {
    val accent = when (state) {
        CameraGuidanceState.READY -> ScannerLevelGreen
        CameraGuidanceState.LOW_LIGHT -> FavoriteGold
        CameraGuidanceState.TILTED -> ScannerTiltOrange
        CameraGuidanceState.HOLD_STEADY -> ScannerInfoBlue
    }
    val icon = when (state) {
        CameraGuidanceState.READY -> Icons.Rounded.CheckCircle
        CameraGuidanceState.LOW_LIGHT -> Icons.Rounded.LightMode
        CameraGuidanceState.TILTED -> Icons.Rounded.ScreenRotation
        CameraGuidanceState.HOLD_STEADY -> Icons.Rounded.CropFree
    }

    Surface(
        color = StudioBackgroundDark.copy(alpha = 0.78f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.7f)),
        shape = RoundedCornerShape(16.dp),
        modifier = modifier.testTag("camera_guidance_badge_${state.name.lowercase()}")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(15.dp)
            )
            Text(
                text = formatCameraGuidanceLabel(state),
                style = MaterialTheme.typography.labelSmall,
                color = Color.White,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun CameraFrameQualityMeterBadge(
    quality: CameraFrameQuality?,
    modifier: Modifier = Modifier
) {
    if (quality == null) return
    val sharpnessColor = when {
        quality.isBlurry -> ErrorLight
        quality.sharpnessScore >= 42 -> ScannerLevelGreen
        else -> FavoriteGold
    }
    Row(
        modifier = modifier.testTag("camera_quality_meter_row"),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            color = StudioBackgroundDark.copy(alpha = 0.78f),
            border = BorderStroke(1.dp, sharpnessColor.copy(alpha = 0.65f)),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.testTag("camera_sharpness_pill")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.CenterFocusStrong,
                    contentDescription = "Canlı netlik puanı",
                    tint = sharpnessColor,
                    modifier = Modifier.size(13.dp)
                )
                Text(
                    text = if (quality.isBlurry) {
                        "Bulanık (%${quality.sharpnessScore})"
                    } else {
                        "Netlik %${quality.sharpnessScore}"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1
                )
            }
        }

        if (quality.isGlareHigh) {
            Surface(
                color = StudioBackgroundDark.copy(alpha = 0.84f),
                border = BorderStroke(1.dp, FavoriteGold.copy(alpha = 0.85f)),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.testTag("camera_glare_warning_pill")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Flare,
                        contentDescription = "Parlama uyarısı",
                        tint = FavoriteGold,
                        modifier = Modifier.size(13.dp)
                    )
                    Text(
                        text = "Parlama %${quality.glarePercent} • Açıyı değiştirin",
                        style = MaterialTheme.typography.labelSmall,
                        color = FavoriteGold,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
fun CameraBatchPreviewTray(
    pendingPages: List<PendingScanPage>,
    onRemovePage: (Int) -> Unit,
    onReviewAll: () -> Unit,
    lastRemovedLabel: String? = null,
    onUndoRemove: (() -> Unit)? = null,
    retakeTargetIndex: Int? = null,
    onCancelRetake: (() -> Unit)? = null,
    onOpenBatchManager: (() -> Unit)? = null,
    onQuickBundlePdf: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = pendingPages.isNotEmpty() || lastRemovedLabel != null || retakeTargetIndex != null,
        enter = fadeIn(),
        exit = fadeOut(),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (retakeTargetIndex != null && retakeTargetIndex in pendingPages.indices) {
                Surface(
                    color = StudioSurfaceVariantDark.copy(alpha = 0.94f),
                    border = BorderStroke(1.dp, FavoriteGold.copy(alpha = 0.8f)),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("camera_batch_retake_banner")
                ) {
                    Row(
                        modifier = Modifier.padding(start = 12.dp, end = 6.dp, top = 4.dp, bottom = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CameraAlt,
                                contentDescription = null,
                                tint = FavoriteGold,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "Sayfa ${retakeTargetIndex + 1} yeniden çekiliyor • Deklanşöre basın",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (onCancelRetake != null) {
                            TextButton(
                                onClick = onCancelRetake,
                                modifier = Modifier.testTag("camera_batch_cancel_retake_button")
                            ) {
                                Text("İptal", color = FavoriteGold, style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }
            }

            if (lastRemovedLabel != null && onUndoRemove != null) {
                Surface(
                    color = StudioSurfaceVariantDark.copy(alpha = 0.90f),
                    border = BorderStroke(1.dp, ScannerInfoBlue.copy(alpha = 0.45f)),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("camera_batch_undo_banner")
                ) {
                    Row(
                        modifier = Modifier.padding(start = 12.dp, end = 4.dp, top = 2.dp, bottom = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = lastRemovedLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { onUndoRemove() }
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                                .testTag("camera_batch_undo_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Undo,
                                contentDescription = "Silinen sayfayı geri al",
                                tint = HighlightCyanSwatch,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "Geri Al",
                                style = MaterialTheme.typography.labelSmall,
                                color = HighlightCyanSwatch,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            if (pendingPages.isNotEmpty()) {
                Surface(
                    color = PaperSheetInkDark.copy(alpha = 0.78f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("camera_batch_preview_tray")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 8.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        LazyRow(
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(end = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            itemsIndexed(
                                items = pendingPages,
                                key = { index, page -> "${page.id}_$index" }
                            ) { index, page ->
                                Box(
                                    modifier = Modifier
                                        .size(56.dp)
                                ) {
                                    AsyncImage(
                                        model = File(page.originalPath),
                                        contentDescription = "Sayfa ${index + 1}",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .size(48.dp)
                                            .align(Alignment.BottomStart)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(StudioSurfaceVariantDark)
                                            .clickable {
                                                if (onOpenBatchManager != null) onOpenBatchManager() else onReviewAll()
                                            }
                                    )
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.BottomStart)
                                            .padding(2.dp)
                                            .background(
                                                color = if (retakeTargetIndex == index) FavoriteGold else Color.Black.copy(alpha = 0.80f),
                                                shape = RoundedCornerShape(5.dp)
                                            )
                                            .padding(horizontal = 4.dp, vertical = 1.dp)
                                    ) {
                                        Text(
                                            text = "${index + 1}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (retakeTargetIndex == index) Color.Black else Color.White,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    Box(
                                        contentAlignment = Alignment.TopEnd,
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .size(48.dp)
                                            .clip(CircleShape)
                                            .clickable { onRemovePage(index) }
                                            .testTag("camera_batch_remove_$index")
                                    ) {
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier
                                                .size(20.dp)
                                                .clip(CircleShape)
                                                .background(ErrorLight.copy(alpha = 0.90f))
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Close,
                                                contentDescription = "Sayfa ${index + 1} sil",
                                                tint = Color.White,
                                                modifier = Modifier.size(12.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        if (onOpenBatchManager != null) {
                            Surface(
                                onClick = onOpenBatchManager,
                                color = Color.White.copy(alpha = 0.12f),
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.25f)),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .height(48.dp)
                                    .padding(end = 6.dp)
                                    .testTag("camera_batch_manage_button")
                            ) {
                                Box(
                                    modifier = Modifier.padding(horizontal = 10.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "Sırala",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }

                        if (onQuickBundlePdf != null) {
                            Surface(
                                onClick = onQuickBundlePdf,
                                color = HighlightCyanSwatch,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .height(48.dp)
                                    .padding(end = 6.dp)
                                    .testTag("camera_batch_bundle_pdf_button")
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 10.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.PictureAsPdf,
                                        contentDescription = "Tek PDF olarak paketle",
                                        tint = Color.Black,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = "PDF",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.Black,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }

                        Surface(
                            onClick = onReviewAll,
                            color = HighlightCyanSwatch.copy(alpha = 0.22f),
                            border = BorderStroke(1.dp, HighlightCyanSwatch),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("camera_batch_review_button")
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 10.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Text(
                                    text = "${pendingPages.size}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = HighlightCyanSwatch,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "İncele",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CameraBatchManagerSheet(
    pendingPages: List<PendingScanPage>,
    retakeTargetIndex: Int?,
    onMovePage: (fromIndex: Int, toIndex: Int) -> Unit,
    onRetakePage: (index: Int) -> Unit,
    onRemovePage: (index: Int) -> Unit,
    onProceedToCrop: () -> Unit,
    onDismiss: () -> Unit,
    jpegQuality: Int = 85,
    onQuickBundlePdf: (() -> Unit)? = null,
    onClearAllPages: (() -> Unit)? = null
) {
    val estimatedSizeLabel = formatEstimatedPdfSizeLabel(
        estimateBatchPdfSizeBytes(pendingPages.size, jpegQuality)
    )
    val filterSummary = computeBatchFilterSummary(pendingPages.map { it.filter })

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 18.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Çekilen Sayfalar (${pendingPages.size})",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "$filterSummary • Tahmini PDF: $estimatedSizeLabel",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (onClearAllPages != null && pendingPages.size >= 2) {
                    IconButton(
                        onClick = onClearAllPages,
                        modifier = Modifier.testTag("camera_batch_clear_all_button")
                    ) {
                        Icon(
                            Icons.Rounded.DeleteSweep,
                            contentDescription = "Tüm sayfaları temizle",
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("camera_batch_sheet_close")
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = "Kapat")
                }
            }

            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(280.dp)
                    .testTag("camera_batch_manager_list")
            ) {
                itemsIndexed(
                    items = pendingPages,
                    key = { index, page -> "${page.id}_$index" }
                ) { index, page ->
                    val isRetaking = retakeTargetIndex == index
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (isRetaking) {
                            MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.45f)
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerLow
                        },
                        border = BorderStroke(
                            width = if (isRetaking) 1.5.dp else 1.dp,
                            color = if (isRetaking) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.outlineVariant
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("camera_batch_manager_item_$index")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            AsyncImage(
                                model = File(page.originalPath),
                                contentDescription = "Sayfa ${index + 1} önizlemesi",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(width = 52.dp, height = 68.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Sayfa ${index + 1}",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = if (isRetaking) {
                                        "Yeniden çekim seçili"
                                    } else {
                                        page.filter.label
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isRetaking) {
                                        MaterialTheme.colorScheme.tertiary
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    }
                                )
                            }
                            IconButton(
                                onClick = { onMovePage(index, index - 1) },
                                enabled = index > 0,
                                modifier = Modifier.testTag("camera_batch_move_up_$index")
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Önceye taşı")
                            }
                            IconButton(
                                onClick = { onMovePage(index, index + 1) },
                                enabled = index < pendingPages.lastIndex,
                                modifier = Modifier.testTag("camera_batch_move_down_$index")
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = "Sonraya taşı")
                            }
                            IconButton(
                                onClick = { onRetakePage(index) },
                                modifier = Modifier.testTag("camera_batch_retake_$index")
                            ) {
                                Icon(
                                    Icons.Rounded.CameraAlt,
                                    contentDescription = "Sayfa ${index + 1} yeniden çek",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                            IconButton(
                                onClick = { onRemovePage(index) },
                                modifier = Modifier.testTag("camera_batch_delete_$index")
                            ) {
                                Icon(
                                    Icons.Rounded.DeleteOutline,
                                    contentDescription = "Sayfa ${index + 1} sil",
                                    tint = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                    }
                }
            }

            if (onQuickBundlePdf != null) {
                Button(
                    onClick = onQuickBundlePdf,
                    enabled = pendingPages.isNotEmpty(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("camera_batch_sheet_bundle_pdf_button")
                ) {
                    Icon(
                        Icons.Rounded.PictureAsPdf,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Tek PDF Olarak Paketle (${pendingPages.size} Sayfa)")
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                ) {
                    Text("Çekime Devam", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                if (onQuickBundlePdf != null) {
                    OutlinedButton(
                        onClick = onProceedToCrop,
                        enabled = pendingPages.isNotEmpty(),
                        modifier = Modifier
                            .weight(1.25f)
                            .height(48.dp)
                            .testTag("camera_batch_proceed_crop_button")
                    ) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Kırp ve Düzenle", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                } else {
                    Button(
                        onClick = onProceedToCrop,
                        enabled = pendingPages.isNotEmpty(),
                        modifier = Modifier
                            .weight(1.3f)
                            .height(48.dp)
                            .testTag("camera_batch_proceed_crop_button")
                    ) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Kırp ve Düzenle", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
        }
    }
}
