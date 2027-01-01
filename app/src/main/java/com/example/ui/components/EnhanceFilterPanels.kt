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
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Contrast
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.scanner.DocumentImageProcessor
import com.example.scanner.ScanFilter
import com.example.ui.theme.OnOpticalTealDark
import com.example.ui.theme.ScannerLaserCyan
import com.example.ui.theme.StudioSurfaceDark
import com.example.ui.theme.StudioSurfaceVariantDark
import com.example.viewmodel.EnhanceEditorState
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Extracted brightness, contrast, adaptive threshold, shadow strength, fine tilt,
 * and vertical shear tuning panel for [com.example.ui.screens.EnhanceScreen].
 */
@Composable
fun EnhanceAdjustmentSlidersPanel(
    state: EnhanceEditorState,
    measuredMeanLuma: Float,
    isLowLightDetected: Boolean,
    onBrightnessChange: (Float) -> Unit,
    onContrastChange: (Float) -> Unit,
    onThresholdBiasChange: (Float) -> Unit,
    onShadowStrengthChange: (Float) -> Unit,
    onFineTiltChange: (Float) -> Unit,
    onFineShearChange: (Float) -> Unit,
    onToggleShadowClean: () -> Unit,
    onResetAdjustments: () -> Unit,
    onOpenSavePresetDialog: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp, vertical = 4.dp)
            .testTag("enhance_sliders_panel"),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            contentPadding = PaddingValues(bottom = 4.dp)
        ) {
            val (recBright, recContrast) = DocumentImageProcessor.computeRecommendedLowLightSliders(measuredMeanLuma)
            val tonePresets = listOf(
                Triple("Dengeli", 0f, 1f),
                Triple("Düşük Işık Oto", recBright, recContrast),
                Triple("Yüksek Netlik", 0.06f, 1.34f),
                Triple("Yumuşak", 0.10f, 0.90f)
            )
            items(tonePresets, key = { it.first }) { (presetLabel, b, c) ->
                val isActivePreset = abs(state.brightness - b) < 0.015f &&
                    abs(state.contrast - c) < 0.03f
                Surface(
                    onClick = {
                        onBrightnessChange(b)
                        onContrastChange(c)
                        if (presetLabel == "Düşük Işık Oto" && !state.shadowCleanEnabled) {
                            onToggleShadowClean()
                        }
                    },
                    color = if (isActivePreset) ScannerLaserCyan.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.08f),
                    border = BorderStroke(
                        1.dp,
                        if (isActivePreset) ScannerLaserCyan else Color.White.copy(alpha = 0.18f)
                    ),
                    shape = RoundedCornerShape(999.dp),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("enhance_tone_preset_${presetLabel.lowercase(Locale.ROOT).replace(' ', '_')}")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (presetLabel == "Düşük Işık Oto") {
                            Icon(
                                imageVector = Icons.Rounded.NightsStay,
                                contentDescription = null,
                                tint = if (isActivePreset) ScannerLaserCyan else Color.White.copy(alpha = 0.85f),
                                modifier = Modifier.size(13.dp)
                            )
                        }
                        Text(
                            text = presetLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isActivePreset) ScannerLaserCyan else Color.White.copy(alpha = 0.88f),
                            fontWeight = if (isActivePreset) FontWeight.Bold else FontWeight.Medium,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            val brightPct = (state.brightness * 100f).roundToInt()
            val brightLabel = if (brightPct >= 0) "+%$brightPct" else "-%${-brightPct}"
            Text(
                text = "${stringResource(R.string.enhance_brightness)}: $brightLabel",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = Color.White.copy(alpha = 0.90f)
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                val hasCustomTuning = abs(state.brightness) >= 0.01f ||
                    abs(state.contrast - 1f) >= 0.02f ||
                    abs(state.thresholdBias) >= 0.015f ||
                    abs(state.fineTiltDegrees) >= 0.2f ||
                    abs(state.fineShearX) >= 0.005f ||
                    (state.shadowCleanEnabled && state.shadowStrength < 0.97f)
                if (hasCustomTuning) {
                    TextButton(
                        onClick = onOpenSavePresetDialog,
                        modifier = Modifier.testTag("enhance_sliders_save_preset_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.BookmarkAdd,
                            contentDescription = "Ayarları ön ayar olarak kaydet",
                            tint = ScannerLaserCyan,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Kaydet", color = ScannerLaserCyan, style = MaterialTheme.typography.labelSmall)
                    }
                }
                TextButton(
                    onClick = onResetAdjustments,
                    modifier = Modifier.testTag("enhance_reset_adjustments_button")
                ) {
                    Text("Sıfırla", color = ScannerLaserCyan, style = MaterialTheme.typography.labelSmall)
                }
            }
        }
        Slider(
            value = state.brightness.coerceIn(-0.35f, 0.35f),
            onValueChange = onBrightnessChange,
            valueRange = -0.35f..0.35f,
            colors = SliderDefaults.colors(
                thumbColor = ScannerLaserCyan,
                activeTrackColor = ScannerLaserCyan
            ),
            modifier = Modifier.testTag("enhance_brightness_slider")
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "${stringResource(R.string.enhance_contrast)}: ${String.format(Locale.US, "%.2f×", state.contrast)}",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = Color.White.copy(alpha = 0.90f)
            )
            Text(
                text = if (isLowLightDetected) "Düşük ışık algılandı (${measuredMeanLuma.roundToInt()}/255)" else "Işık dengeli",
                style = MaterialTheme.typography.labelSmall,
                color = if (isLowLightDetected) ScannerLaserCyan else Color.White.copy(alpha = 0.55f)
            )
        }
        Slider(
            value = state.contrast.coerceIn(0.65f, 1.55f),
            onValueChange = onContrastChange,
            valueRange = 0.65f..1.55f,
            colors = SliderDefaults.colors(
                thumbColor = ScannerLaserCyan,
                activeTrackColor = ScannerLaserCyan
            ),
            modifier = Modifier.testTag("enhance_contrast_slider")
        )

        if (supportsThresholdTuning(state.filter)) {
            val biasPct = (state.thresholdBias * 100f).roundToInt()
            val biasText = if (biasPct >= 0) "+%$biasPct" else "-%${-biasPct}"
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Eşik Hassasiyeti: $biasText",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White.copy(alpha = 0.90f)
                )
                Text(
                    text = when {
                        biasPct <= -8 -> "Daha temiz kağıt"
                        biasPct >= 8 -> "Daha belirgin mürekkep"
                        else -> "Dengeli adaptif eşik"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = ScannerLaserCyan.copy(alpha = 0.85f)
                )
            }
            Slider(
                value = state.thresholdBias.coerceIn(-0.25f, 0.25f),
                onValueChange = onThresholdBiasChange,
                valueRange = -0.25f..0.25f,
                colors = SliderDefaults.colors(
                    thumbColor = ScannerLaserCyan,
                    activeTrackColor = ScannerLaserCyan
                ),
                modifier = Modifier.testTag("enhance_threshold_bias_slider")
            )
        }

        if (supportsShadowStrengthTuning(state.filter, state.shadowCleanEnabled)) {
            val shadowPct = (state.shadowStrength.coerceIn(0.25f, 1f) * 100f).roundToInt()
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Gölge Giderme Gücü: %$shadowPct",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White.copy(alpha = 0.90f)
                )
                Text(
                    text = if (state.shadowCleanEnabled) "Etkin" else "Otomatik filtre gücü",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (state.shadowCleanEnabled) ScannerLaserCyan else Color.White.copy(alpha = 0.55f)
                )
            }
            Slider(
                value = state.shadowStrength.coerceIn(0.25f, 1f),
                onValueChange = onShadowStrengthChange,
                valueRange = 0.25f..1f,
                colors = SliderDefaults.colors(
                    thumbColor = ScannerLaserCyan,
                    activeTrackColor = ScannerLaserCyan
                ),
                modifier = Modifier.testTag("enhance_shadow_strength_slider")
            )
        }

        val tiltLabel = String.format(Locale.US, "%+.1f°", state.fineTiltDegrees)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "İnce Açı (Eğim): $tiltLabel",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = Color.White.copy(alpha = 0.90f)
            )
            Text(
                text = if (abs(state.fineTiltDegrees) < 0.2f) "Düz" else "Manuel döndürme",
                style = MaterialTheme.typography.labelSmall,
                color = if (abs(state.fineTiltDegrees) >= 0.2f) ScannerLaserCyan else Color.White.copy(alpha = 0.55f)
            )
        }
        Slider(
            value = state.fineTiltDegrees.coerceIn(-15f, 15f),
            onValueChange = onFineTiltChange,
            valueRange = -15f..15f,
            colors = SliderDefaults.colors(
                thumbColor = ScannerLaserCyan,
                activeTrackColor = ScannerLaserCyan
            ),
            modifier = Modifier.testTag("enhance_fine_tilt_slider")
        )

        val shearPct = (state.fineShearX * 100f).roundToInt()
        val shearLabel = if (shearPct >= 0) "+%$shearPct" else "-%${-shearPct}"
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Dikey Çarpıklık: $shearLabel",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = Color.White.copy(alpha = 0.90f)
            )
            Text(
                text = if (shearPct == 0) "Dengeli" else "Grafik/metin hizalama",
                style = MaterialTheme.typography.labelSmall,
                color = if (shearPct != 0) ScannerLaserCyan else Color.White.copy(alpha = 0.55f)
            )
        }
        Slider(
            value = state.fineShearX.coerceIn(-0.20f, 0.20f),
            onValueChange = onFineShearChange,
            valueRange = -0.20f..0.20f,
            colors = SliderDefaults.colors(
                thumbColor = ScannerLaserCyan,
                activeTrackColor = ScannerLaserCyan
            ),
            modifier = Modifier.testTag("enhance_fine_shear_slider")
        )
    }
}

@Composable
fun EnhanceFilterCategoryChips(
    selectedCategory: ScanFilterCategory,
    onSelectCategory: (ScanFilterCategory) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyRow(
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 2.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        items(ScanFilterCategory.entries, key = { it.name }) { category ->
            val isSelected = category == selectedCategory
            FilterChip(
                selected = isSelected,
                onClick = { onSelectCategory(category) },
                label = {
                    Text(
                        text = category.label,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        maxLines = 1
                    )
                },
                colors = FilterChipDefaults.filterChipColors(
                    containerColor = Color.White.copy(alpha = 0.06f),
                    labelColor = Color.White.copy(alpha = 0.8f),
                    selectedContainerColor = ScannerLaserCyan.copy(alpha = 0.2f),
                    selectedLabelColor = ScannerLaserCyan
                ),
                border = FilterChipDefaults.filterChipBorder(
                    enabled = true,
                    selected = isSelected,
                    borderColor = Color.White.copy(alpha = 0.14f),
                    selectedBorderColor = ScannerLaserCyan
                ),
                modifier = Modifier
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("enhance_filter_category_${category.name.lowercase(Locale.ROOT)}")
            )
        }
    }
}

@Composable
fun EnhanceFilterThumbnailStrip(
    displayedFilters: List<ScanFilter>,
    selectedFilter: ScanFilter,
    filterThumbnails: Map<ScanFilter, Bitmap>,
    pageCount: Int,
    applyAllEnabled: Boolean,
    onSelectFilter: (ScanFilter) -> Unit,
    onApplySettingsToAll: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        LazyRow(
            contentPadding = PaddingValues(
                start = 16.dp,
                end = if (pageCount > 1) 8.dp else 16.dp,
                top = 6.dp,
                bottom = 4.dp
            ),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.weight(1f)
        ) {
            items(displayedFilters, key = { it.name }) { filter ->
                val selected = filter == selectedFilter
                val thumbBmp = filterThumbnails[filter]?.takeIf { !it.isRecycled }
                val thumbImage = remember(thumbBmp) { thumbBmp?.asImageBitmap() }
                Surface(
                    onClick = { onSelectFilter(filter) },
                    color = if (selected) ScannerLaserCyan.copy(alpha = 0.16f) else Color.White.copy(alpha = 0.06f),
                    border = BorderStroke(
                        width = if (selected) 1.8.dp else 1.dp,
                        color = if (selected) ScannerLaserCyan else Color.White.copy(alpha = 0.15f)
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .width(68.dp)
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("filter_chip_${filter.name.lowercase(Locale.ROOT)}")
                ) {
                    Column(
                        modifier = Modifier.padding(4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(StudioSurfaceVariantDark),
                            contentAlignment = Alignment.Center
                        ) {
                            if (thumbImage != null) {
                                Image(
                                    bitmap = thumbImage,
                                    contentDescription = filter.label,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                Icon(
                                    imageVector = when (filter) {
                                        ScanFilter.MAGIC_COLOR,
                                        ScanFilter.AUTO,
                                        ScanFilter.WHITEBOARD -> Icons.Rounded.AutoAwesome
                                        ScanFilter.BW_MAGIC_COLOR,
                                        ScanFilter.INK_POP -> Icons.Rounded.AutoFixHigh
                                        ScanFilter.OCR_ULTRA -> Icons.Rounded.TextFields
                                        ScanFilter.BW_HIGH_CONTRAST,
                                        ScanFilter.BW_OTSU,
                                        ScanFilter.WOLF_BW,
                                        ScanFilter.GRAY_THRESHOLD,
                                        ScanFilter.ECO_PRINT,
                                        ScanFilter.SEPIA_ARCHIVE -> Icons.Rounded.Contrast
                                        ScanFilter.LOW_LIGHT_ADAPTIVE,
                                        ScanFilter.NIGHT_ENHANCE -> Icons.Rounded.NightsStay
                                        else -> Icons.Rounded.Tune
                                    },
                                    contentDescription = filter.label,
                                    tint = if (selected) ScannerLaserCyan else Color.White.copy(alpha = 0.55f),
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            if (filter == ScanFilter.MAGIC_COLOR ||
                                filter == ScanFilter.BW_MAGIC_COLOR ||
                                filter == ScanFilter.GRAY_THRESHOLD ||
                                filter == ScanFilter.BW_HIGH_CONTRAST ||
                                filter == ScanFilter.BW_OTSU ||
                                filter == ScanFilter.WOLF_BW ||
                                filter == ScanFilter.LOW_LIGHT_ADAPTIVE ||
                                filter == ScanFilter.NIGHT_ENHANCE ||
                                filter == ScanFilter.WHITEBOARD ||
                                filter == ScanFilter.OCR_ULTRA ||
                                filter == ScanFilter.ECO_PRINT ||
                                filter == ScanFilter.INK_POP ||
                                filter == ScanFilter.SEPIA_ARCHIVE
                            ) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(3.dp)
                                        .clip(RoundedCornerShape(5.dp))
                                        .background(Color.Black.copy(alpha = 0.68f))
                                        .padding(2.dp)
                                ) {
                                    Icon(
                                        imageVector = when (filter) {
                                            ScanFilter.MAGIC_COLOR,
                                            ScanFilter.WHITEBOARD -> Icons.Rounded.AutoAwesome
                                            ScanFilter.BW_MAGIC_COLOR,
                                            ScanFilter.INK_POP -> Icons.Rounded.AutoFixHigh
                                            ScanFilter.OCR_ULTRA -> Icons.Rounded.TextFields
                                            ScanFilter.LOW_LIGHT_ADAPTIVE,
                                            ScanFilter.NIGHT_ENHANCE -> Icons.Rounded.NightsStay
                                            else -> Icons.Rounded.Contrast
                                        },
                                        contentDescription = null,
                                        tint = ScannerLaserCyan,
                                        modifier = Modifier.size(11.dp)
                                    )
                                }
                            }
                        }
                        Text(
                            text = filter.shortLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (selected) ScannerLaserCyan else Color.White.copy(alpha = 0.9f),
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
        if (pageCount > 1) {
            Surface(
                onClick = onApplySettingsToAll,
                enabled = applyAllEnabled,
                color = ScannerLaserCyan.copy(alpha = 0.16f),
                border = BorderStroke(1.dp, ScannerLaserCyan.copy(alpha = 0.6f)),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .padding(end = 16.dp)
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("enhance_apply_all_button")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DoneAll,
                        contentDescription = "Seçili filtre ve ayarları tüm sayfalara uygula",
                        tint = ScannerLaserCyan,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "Tümü ($pageCount)",
                        style = MaterialTheme.typography.labelMedium,
                        color = ScannerLaserCyan,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
fun EnhanceCustomPresetsRow(
    customPresets: List<CustomEnhancePreset>,
    activeCustomPreset: CustomEnhancePreset?,
    saveEnabled: Boolean,
    onOpenSaveDialog: () -> Unit,
    onApplyCustomPreset: (CustomEnhancePreset) -> Unit,
    onDeleteCustomPreset: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyRow(
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 2.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
    ) {
        item(key = "save_custom_preset") {
            Surface(
                onClick = onOpenSaveDialog,
                enabled = saveEnabled,
                color = ScannerLaserCyan.copy(alpha = 0.14f),
                border = BorderStroke(1.dp, ScannerLaserCyan.copy(alpha = 0.45f)),
                shape = RoundedCornerShape(999.dp),
                modifier = Modifier
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("enhance_save_custom_preset_button")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.BookmarkAdd,
                        contentDescription = "Özel ön ayar kaydet",
                        tint = ScannerLaserCyan,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "Ön Ayar Kaydet",
                        style = MaterialTheme.typography.labelSmall,
                        color = ScannerLaserCyan,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                }
            }
        }
        items(customPresets, key = { it.id }) { preset ->
            val isMatched = activeCustomPreset?.id == preset.id
            Surface(
                color = if (isMatched) ScannerLaserCyan.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.08f),
                border = BorderStroke(
                    width = if (isMatched) 1.4.dp else 1.dp,
                    color = if (isMatched) ScannerLaserCyan else Color.White.copy(alpha = 0.18f)
                ),
                shape = RoundedCornerShape(999.dp),
                modifier = Modifier
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("enhance_custom_preset_${preset.id}")
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Row(
                        modifier = Modifier
                            .clickable { onApplyCustomPreset(preset) }
                            .defaultMinSize(minHeight = 48.dp)
                            .padding(start = 12.dp, end = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Text(
                            text = preset.name,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isMatched) ScannerLaserCyan else Color.White,
                            fontWeight = if (isMatched) FontWeight.Bold else FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(
                        onClick = { onDeleteCustomPreset(preset.id) },
                        modifier = Modifier.testTag("enhance_delete_preset_${preset.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "${preset.name} ön ayarını sil",
                            tint = Color.White.copy(alpha = 0.65f),
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun EnhanceSaveCustomPresetDialog(
    state: EnhanceEditorState,
    presetNameInput: String,
    onPresetNameChange: (String) -> Unit,
    onConfirmSave: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val summary = formatEnhancePresetSummary(
        filter = state.filter,
        brightness = state.brightness,
        contrast = state.contrast,
        shadowCleanEnabled = state.shadowCleanEnabled,
        shadowStrength = state.shadowStrength,
        thresholdBias = state.thresholdBias
    )
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = StudioSurfaceDark,
        titleContentColor = Color.White,
        textContentColor = Color.White.copy(alpha = 0.85f),
        title = { Text("Özel Ön Ayar Kaydet") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Surface(
                    color = ScannerLaserCyan.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, ScannerLaserCyan.copy(alpha = 0.35f)),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = summary,
                        style = MaterialTheme.typography.labelMedium,
                        color = ScannerLaserCyan,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
                OutlinedTextField(
                    value = presetNameInput,
                    onValueChange = { if (it.length <= 24) onPresetNameChange(it) },
                    label = { Text("Ön ayar adı") },
                    placeholder = { Text("Örn. Fiş Yüksek Kontrast") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("enhance_preset_name_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val trimmed = presetNameInput.trim()
                    if (trimmed.isNotEmpty()) {
                        onConfirmSave(trimmed)
                    }
                },
                enabled = presetNameInput.trim().isNotEmpty(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = ScannerLaserCyan,
                    contentColor = OnOpticalTealDark
                ),
                modifier = Modifier.testTag("enhance_preset_confirm_save_button")
            ) {
                Text("Kaydet", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Vazgeç", color = Color.White.copy(alpha = 0.8f))
            }
        }
    )
}
