package com.example.ui.components

import android.graphics.Bitmap
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CenterFocusStrong
import androidx.compose.material.icons.rounded.CropFree
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Visibility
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.scanner.DocumentImageProcessor
import com.example.scanner.DocumentQuad
import com.example.scanner.ScanFilter
import com.example.ui.theme.OnAmberHighlightDark
import com.example.ui.theme.OnOpticalTealDark
import com.example.ui.theme.ScannerHudSurface
import com.example.ui.theme.ScannerLaserCyan
import com.example.ui.theme.ScannerWarningAmber
import com.example.ui.theme.StudioSurfaceDark
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Compact segmented mode switch allowing instant toggling between interactive 4-corner
 * adjustment and live perspective-warped preview.
 */
@Composable
fun CropModeToggleBar(
    isPreviewMode: Boolean,
    enabled: Boolean,
    onSelectMode: (preview: Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = StudioSurfaceDark,
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
        shape = RoundedCornerShape(14.dp),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(3.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            CropModeSegment(
                selected = !isPreviewMode,
                enabled = enabled,
                label = "4 Köşe Ayarla",
                icon = Icons.Rounded.CropFree,
                onClick = { onSelectMode(false) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("crop_mode_adjust")
            )
            CropModeSegment(
                selected = isPreviewMode,
                enabled = enabled,
                label = "Canlı Önizleme",
                icon = Icons.Rounded.Visibility,
                onClick = { onSelectMode(true) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("crop_mode_preview")
            )
        }
    }
}

@Composable
private fun CropModeSegment(
    selected: Boolean,
    enabled: Boolean,
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bgColor = if (selected) ScannerLaserCyan else Color.Transparent
    val fgColor = if (selected) OnOpticalTealDark else Color.White.copy(alpha = if (enabled) 0.82f else 0.4f)
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .height(48.dp)
            .clip(RoundedCornerShape(11.dp))
            .background(bgColor)
            .clickable(enabled = enabled) { onClick() }
            .padding(horizontal = 10.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = fgColor,
                modifier = Modifier.size(17.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = fgColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Precision 4-corner adjustment panel featuring corner selection tabs, live normalized coordinates,
 * 4-way micro-nudge arrows, ultra-fine step toggle, and uniform border expand/shrink controls.
 */
@Composable
fun CropFineTuneOverlayBar(
    quad: DocumentQuad,
    selectedCorner: QuadCorner,
    ultraFineStep: Boolean,
    enabled: Boolean,
    onSelectCorner: (QuadCorner) -> Unit,
    onToggleStepPrecision: () -> Unit,
    onNudgeCorner: (dx: Float, dy: Float) -> Unit,
    onUniformInset: (delta: Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val step = if (ultraFineStep) 0.0025f else 0.01f
    val activePoint = getCornerPoint(quad, selectedCorner)

    Surface(
        color = StudioSurfaceDark.copy(alpha = 0.96f),
        border = BorderStroke(1.dp, ScannerLaserCyan.copy(alpha = 0.32f)),
        shape = RoundedCornerShape(16.dp),
        modifier = modifier
            .fillMaxWidth()
            .testTag("crop_finetune_panel")
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            // Corner tabs + active coordinate readout
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                QuadCorner.entries.forEach { corner ->
                    val isSelected = corner == selectedCorner
                    Surface(
                        onClick = { onSelectCorner(corner) },
                        enabled = enabled,
                        shape = RoundedCornerShape(10.dp),
                        color = if (isSelected) ScannerLaserCyan else Color.White.copy(alpha = 0.07f),
                        border = BorderStroke(
                            1.dp,
                            if (isSelected) ScannerLaserCyan else Color.White.copy(alpha = 0.16f)
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("crop_corner_chip_${corner.index}")
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                            modifier = Modifier.padding(horizontal = 2.dp)
                        ) {
                            Text(
                                text = corner.shortLabel,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (isSelected) OnOpticalTealDark else Color.White,
                                maxLines = 1
                            )
                            Text(
                                text = corner.fullLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isSelected) OnOpticalTealDark.copy(alpha = 0.85f) else Color.White.copy(alpha = 0.65f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            // Micro-nudge arrows + step precision + uniform margin inset/expand
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                // D-pad buttons
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    NudgeIconButton(
                        icon = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                        contentDescription = "Seçili köşeyi sola kaydır",
                        enabled = enabled,
                        onClick = { onNudgeCorner(-step, 0f) },
                        modifier = Modifier.testTag("crop_nudge_left")
                    )
                    NudgeIconButton(
                        icon = Icons.Rounded.KeyboardArrowUp,
                        contentDescription = "Seçili köşeyi yukarı kaydır",
                        enabled = enabled,
                        onClick = { onNudgeCorner(0f, -step) },
                        modifier = Modifier.testTag("crop_nudge_up")
                    )
                    NudgeIconButton(
                        icon = Icons.Rounded.KeyboardArrowDown,
                        contentDescription = "Seçili köşeyi aşağı kaydır",
                        enabled = enabled,
                        onClick = { onNudgeCorner(0f, step) },
                        modifier = Modifier.testTag("crop_nudge_down")
                    )
                    NudgeIconButton(
                        icon = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = "Seçili köşeyi sağa kaydır",
                        enabled = enabled,
                        onClick = { onNudgeCorner(step, 0f) },
                        modifier = Modifier.testTag("crop_nudge_right")
                    )
                }

                // Precision toggle + coordinate readout
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(enabled = enabled) { onToggleStepPrecision() }
                        .padding(horizontal = 6.dp, vertical = 4.dp)
                        .testTag("crop_step_precision_toggle")
                ) {
                    Text(
                        text = if (ultraFineStep) "Hassas %0.25" else "Normal %1",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = ScannerLaserCyan,
                        maxLines = 1
                    )
                    Text(
                        text = formatQuadCoordinateLabel(activePoint),
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.72f),
                        maxLines = 1
                    )
                }

                // Uniform margin shrink/expand
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    NudgeIconButton(
                        icon = Icons.Rounded.Remove,
                        contentDescription = "Çerçeveyi eşit daralt",
                        enabled = enabled,
                        onClick = { onUniformInset(0.015f) },
                        modifier = Modifier.testTag("crop_inset_shrink")
                    )
                    NudgeIconButton(
                        icon = Icons.Rounded.Add,
                        contentDescription = "Çerçeveyi eşit genişlet",
                        enabled = enabled,
                        onClick = { onUniformInset(-0.015f) },
                        modifier = Modifier.testTag("crop_inset_expand")
                    )
                }
            }
        }
    }
}

@Composable
private fun NudgeIconButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    IconButton(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(9.dp))
                .background(Color.White.copy(alpha = if (enabled) 0.10f else 0.04f))
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = Color.White.copy(alpha = if (enabled) 0.94f else 0.35f),
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

/**
 * Displays a live, pinch-zoomable perspective-warped preview of the currently selected 4 corners
 * before committing to the Enhance stage.
 */
@Composable
fun LivePerspectivePreviewStage(
    sourceBitmap: Bitmap,
    quad: DocumentQuad,
    summary: QuadAspectSummary,
    onBackToAdjust: () -> Unit,
    selectedFilter: ScanFilter = ScanFilter.ORIGINAL,
    onSelectFilter: ((ScanFilter) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    var previewBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var isRendering by remember { mutableStateOf(false) }

    LaunchedEffect(sourceBitmap, quad, summary.isConvex) {
        if (!summary.isConvex) {
            previewBitmap = null
            return@LaunchedEffect
        }
        isRendering = true
        val rendered = withContext(Dispatchers.Default) {
            runCatching {
                DocumentImageProcessor.warpPerspective(
                    source = sourceBitmap,
                    quad = quad,
                    maxOutputDimPx = 1400
                )
            }.getOrNull()
        }
        previewBitmap = rendered
        isRendering = false
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .testTag("crop_live_preview_stage"),
        contentAlignment = Alignment.Center
    ) {
        when {
            !summary.isConvex -> {
                Surface(
                    color = OnAmberHighlightDark.copy(alpha = 0.92f),
                    border = BorderStroke(1.dp, ScannerWarningAmber.copy(alpha = 0.8f)),
                    shape = RoundedCornerShape(16.dp),
                    onClick = onBackToAdjust,
                    modifier = Modifier.padding(24.dp)
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CenterFocusStrong,
                            contentDescription = null,
                            tint = ScannerWarningAmber,
                            modifier = Modifier.size(28.dp)
                        )
                        Text(
                            text = "Köşeler kesişiyor",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = ScannerWarningAmber
                        )
                        Text(
                            text = "Canlı perspektif önizlemesi için 4 köşe düzenleme ekranına dönüp çerçeveyi düzeltin.",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.86f)
                        )
                    }
                }
            }
            previewBitmap != null -> {
                val imgBmp = remember(previewBitmap) { previewBitmap!!.asImageBitmap() }
                val liveColorFilter = remember(selectedFilter) {
                    buildScanFilterColorFilter(selectedFilter)
                }
                ZoomableDocumentContainer(
                    resetKey = previewBitmap,
                    maxScale = 5f,
                    doubleTapScale = 2.6f,
                    showZoomControlsOverlay = true,
                    controlsPadding = PaddingValues(
                        start = 10.dp,
                        end = 10.dp,
                        top = 10.dp,
                        bottom = if (onSelectFilter != null) 74.dp else 10.dp
                    ),
                    testTagPrefix = "crop_live_preview_zoom",
                    modifier = Modifier.fillMaxSize()
                ) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        shadowElevation = 10.dp,
                        color = Color.White
                    ) {
                        Image(
                            bitmap = imgBmp,
                            contentDescription = "Canlı perspektif düzeltme önizlemesi",
                            contentScale = ContentScale.Fit,
                            colorFilter = liveColorFilter,
                            modifier = Modifier.fillMaxSize(0.96f)
                        )
                    }
                }
            }
            else -> {
                CircularProgressIndicator(color = ScannerLaserCyan)
            }
        }

        // Top overlay badge showing live output geometry
        Surface(
            color = ScannerHudSurface.copy(alpha = 0.90f),
            border = BorderStroke(1.dp, ScannerLaserCyan.copy(alpha = 0.50f)),
            shape = RoundedCornerShape(999.dp),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
            ) {
                if (isRendering) {
                    CircularProgressIndicator(
                        color = ScannerLaserCyan,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(13.dp)
                    )
                }
                Text(
                    text = if (selectedFilter == ScanFilter.ORIGINAL) {
                        "${summary.formatLabel} • ${summary.estimatedWidthPx}×${summary.estimatedHeightPx} px"
                    } else {
                        "${summary.formatLabel} • ${selectedFilter.shortLabel}"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = ScannerLaserCyan
                )
            }
        }

        if (onSelectFilter != null && summary.isConvex) {
            Surface(
                color = ScannerHudSurface.copy(alpha = 0.88f),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 6.dp)
            ) {
                RealTimeFilterStrip(
                    selectedFilter = selectedFilter,
                    onSelectFilter = onSelectFilter,
                    darkHud = true,
                    testTagPrefix = "crop_preview_filter"
                )
            }
        }
    }
}
