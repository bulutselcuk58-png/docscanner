package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Compare
import androidx.compose.material.icons.rounded.Contrast
import androidx.compose.material.icons.rounded.Exposure
import androidx.compose.material.icons.rounded.FilterBAndW
import androidx.compose.material.icons.rounded.Gradient
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.scanner.ScanFilter
import com.example.ui.theme.OnOpticalTealDark
import com.example.ui.theme.ScannerHudSurface
import com.example.ui.theme.ScannerLaserCyan
import java.io.File
import kotlin.math.abs
import kotlin.math.roundToInt

private const val LUMA_R = 0.2126f
private const val LUMA_G = 0.7152f
private const val LUMA_B = 0.0722f

/**
 * Pure-Kotlin real-time adjustment state for live brightness, contrast, and
 * adaptive threshold bias previewing directly on captured document views.
 */
data class RealTimeFilterAdjustments(
    val brightness: Float = 0f,
    val contrast: Float = 1f,
    val thresholdBias: Float = 0f
) {
    fun clamped(): RealTimeFilterAdjustments = RealTimeFilterAdjustments(
        brightness = brightness.coerceIn(-0.35f, 0.35f),
        contrast = contrast.coerceIn(0.65f, 1.55f),
        thresholdBias = thresholdBias.coerceIn(-0.25f, 0.25f)
    )

    val isDefault: Boolean
        get() = abs(brightness) < 0.005f &&
            abs(contrast - 1f) < 0.01f &&
            abs(thresholdBias) < 0.005f

    fun deltaFrom(baseline: RealTimeFilterAdjustments): RealTimeFilterAdjustments =
        RealTimeFilterAdjustments(
            brightness = (brightness - baseline.brightness).coerceIn(-0.35f, 0.35f),
            contrast = if (baseline.contrast > 0.01f) {
                (contrast / baseline.contrast).coerceIn(0.55f, 1.85f)
            } else {
                contrast.coerceIn(0.65f, 1.55f)
            },
            thresholdBias = (thresholdBias - baseline.thresholdBias).coerceIn(-0.25f, 0.25f)
        )
}

/**
 * Exact persisted filter state for a single page used by Undo snapshots.
 */
data class SavedPageFilterState(
    val filter: ScanFilter,
    val brightness: Float = 0f,
    val contrast: Float = 1f
)

/**
 * Snapshot storing previous saved page filters and tonal sliders so users can undo
 * the last committed filter change and restore every affected page accurately.
 */
data class FilterUndoSnapshot(
    val documentId: Long,
    val targetPageId: Long?,
    val previousStateByPageId: Map<Long, SavedPageFilterState>
) {
    fun isValidFor(docId: Long, validPageIds: Set<Long>): Boolean =
        documentId == docId && previousStateByPageId.keys.any { it in validPageIds }

    /**
     * Returns only the entries whose page IDs still exist in [validPageIds].
     */
    fun entriesFor(validPageIds: Set<Long>): Map<Long, SavedPageFilterState> =
        previousStateByPageId.filterKeys { it in validPageIds }
}

/**
 * Curated real-time enhancement filters shown directly on captured document views
 * (detail reader, fullscreen reader, and live perspective preview).
 */
fun quickRealTimeFilters(): List<ScanFilter> = listOf(
    ScanFilter.ORIGINAL,
    ScanFilter.MAGIC_COLOR,
    ScanFilter.INK_POP,
    ScanFilter.BW_MAGIC_COLOR,
    ScanFilter.GRAY,
    ScanFilter.GRAY_THRESHOLD,
    ScanFilter.BW,
    ScanFilter.BW_HIGH_CONTRAST,
    ScanFilter.BW_OTSU,
    ScanFilter.WOLF_BW,
    ScanFilter.WHITEBOARD,
    ScanFilter.OCR_ULTRA,
    ScanFilter.ECO_PRINT,
    ScanFilter.SEPIA_ARCHIVE,
    ScanFilter.LOW_LIGHT_ADAPTIVE,
    ScanFilter.NIGHT_ENHANCE,
    ScanFilter.BRIGHTEN,
    ScanFilter.VIVID
)

/**
 * Filters [availableFilters] according to [category] while preserving order.
 * Returns [availableFilters] untouched for [ScanFilterCategory.ALL].
 */
fun filterQuickStripByCategory(
    availableFilters: List<ScanFilter>,
    category: ScanFilterCategory
): List<ScanFilter> {
    if (category == ScanFilterCategory.ALL) return availableFilters
    val allowed = filtersForCategory(category).toSet()
    val filtered = availableFilters.filter { it in allowed }
    return filtered.ifEmpty { availableFilters }
}

/**
 * Returns whether committing a quick real-time filter should automatically enable
 * uneven-lighting / shadow cleanup in the full pixel pipeline.
 */
fun shouldEnableShadowCleanupForQuickFilter(filter: ScanFilter): Boolean = when (filter) {
    ScanFilter.MAGIC_COLOR,
    ScanFilter.INK_POP,
    ScanFilter.BW_MAGIC_COLOR,
    ScanFilter.GRAY_THRESHOLD,
    ScanFilter.BW_OTSU,
    ScanFilter.WOLF_BW,
    ScanFilter.LOW_LIGHT_ADAPTIVE,
    ScanFilter.WHITEBOARD,
    ScanFilter.OCR_ULTRA,
    ScanFilter.ECO_PRINT,
    ScanFilter.SEPIA_ARCHIVE -> true
    else -> false
}

/**
 * Avoids double-applying a real-time ColorMatrix when the selected preview filter
 * matches the filter already baked into the saved page bitmap.
 */
fun resolveEffectivePreviewFilter(
    savedFilter: ScanFilter,
    previewFilter: ScanFilter?
): ScanFilter? {
    val candidate = previewFilter ?: return null
    return candidate.takeIf { it != savedFilter }
}

/**
 * Parses a persisted [PageEntity.filterName] safely into a [ScanFilter].
 */
fun parseScanFilterName(filterName: String?): ScanFilter =
    runCatching { ScanFilter.valueOf(filterName.orEmpty()) }.getOrDefault(ScanFilter.AUTO)

private fun buildSaturationMatrix(saturation: Float): FloatArray {
    val invSat = 1f - saturation
    val r = invSat * LUMA_R
    val g = invSat * LUMA_G
    val b = invSat * LUMA_B
    return floatArrayOf(
        r + saturation, g, b, 0f, 0f,
        r, g + saturation, b, 0f, 0f,
        r, g, b + saturation, 0f, 0f,
        0f, 0f, 0f, 1f, 0f
    )
}

private fun buildContrastBrightnessMatrix(contrast: Float, brightnessOffset: Float): FloatArray {
    val t = (-0.5f * contrast + 0.5f) * 255f + brightnessOffset
    return floatArrayOf(
        contrast, 0f, 0f, 0f, t,
        0f, contrast, 0f, 0f, t,
        0f, 0f, contrast, 0f, t,
        0f, 0f, 0f, 1f, 0f
    )
}

/**
 * Combines two 4×5 RGBA color matrices (row-major, translation column in 0..255 space)
 * such that [first] is applied first, followed by [second].
 */
fun combineColorMatrixValues(first: FloatArray?, second: FloatArray?): FloatArray? {
    if (first == null) return second?.copyOf()
    if (second == null) return first.copyOf()
    val out = FloatArray(20)
    for (row in 0..3) {
        val rOff = row * 5
        for (col in 0..3) {
            out[rOff + col] =
                second[rOff + 0] * first[0 + col] +
                second[rOff + 1] * first[5 + col] +
                second[rOff + 2] * first[10 + col] +
                second[rOff + 3] * first[15 + col]
        }
        out[rOff + 4] =
            second[rOff + 0] * first[4] +
            second[rOff + 1] * first[9] +
            second[rOff + 2] * first[14] +
            second[rOff + 3] * first[19] +
            second[rOff + 4]
    }
    return out
}

/**
 * Builds a pure-Kotlin 4×5 RGBA color matrix matching the live camera preview calibration
 * for real-time GPU filtering across camera, crop preview, and document viewer screens.
 *
 * Returns `null` for [ScanFilter.ORIGINAL].
 */
fun buildScanFilterMatrixValues(filter: ScanFilter): FloatArray? = when (filter) {
    ScanFilter.ORIGINAL -> null
    ScanFilter.MAGIC_COLOR -> combineColorMatrixValues(
        buildSaturationMatrix(1.22f),
        buildContrastBrightnessMatrix(contrast = 1.48f, brightnessOffset = 18f)
    )
    ScanFilter.BW_MAGIC_COLOR -> combineColorMatrixValues(
        buildSaturationMatrix(0f),
        buildContrastBrightnessMatrix(contrast = 3.20f, brightnessOffset = 26f)
    )
    ScanFilter.AUTO -> combineColorMatrixValues(
        buildSaturationMatrix(1.12f),
        buildContrastBrightnessMatrix(contrast = 1.28f, brightnessOffset = 10f)
    )
    ScanFilter.VIVID -> combineColorMatrixValues(
        buildSaturationMatrix(1.08f),
        buildContrastBrightnessMatrix(contrast = 1.55f, brightnessOffset = 12f)
    )
    ScanFilter.GRAY_THRESHOLD -> combineColorMatrixValues(
        buildSaturationMatrix(0f),
        buildContrastBrightnessMatrix(contrast = 2.15f, brightnessOffset = 18f)
    )
    ScanFilter.GRAY -> buildSaturationMatrix(0f)
    ScanFilter.BW -> combineColorMatrixValues(
        buildSaturationMatrix(0f),
        buildContrastBrightnessMatrix(contrast = 3.60f, brightnessOffset = 22f)
    )
    ScanFilter.BW_HIGH_CONTRAST -> combineColorMatrixValues(
        buildSaturationMatrix(0f),
        buildContrastBrightnessMatrix(contrast = 4.40f, brightnessOffset = 28f)
    )
    ScanFilter.BW_OTSU -> combineColorMatrixValues(
        buildSaturationMatrix(0f),
        buildContrastBrightnessMatrix(contrast = 4.85f, brightnessOffset = 20f)
    )
    ScanFilter.WOLF_BW -> combineColorMatrixValues(
        buildSaturationMatrix(0f),
        buildContrastBrightnessMatrix(contrast = 3.85f, brightnessOffset = 30f)
    )
    ScanFilter.LOW_LIGHT_ADAPTIVE -> combineColorMatrixValues(
        buildSaturationMatrix(0f),
        buildContrastBrightnessMatrix(contrast = 2.65f, brightnessOffset = 34f)
    )
    ScanFilter.NIGHT_ENHANCE -> combineColorMatrixValues(
        buildSaturationMatrix(1.18f),
        buildContrastBrightnessMatrix(contrast = 1.38f, brightnessOffset = 32f)
    )
    ScanFilter.BRIGHTEN -> combineColorMatrixValues(
        buildSaturationMatrix(1.05f),
        buildContrastBrightnessMatrix(contrast = 1.15f, brightnessOffset = 30f)
    )
    ScanFilter.WHITEBOARD -> combineColorMatrixValues(
        buildSaturationMatrix(1.42f),
        buildContrastBrightnessMatrix(contrast = 1.45f, brightnessOffset = 28f)
    )
    ScanFilter.OCR_ULTRA -> combineColorMatrixValues(
        buildSaturationMatrix(0f),
        buildContrastBrightnessMatrix(contrast = 4.65f, brightnessOffset = 32f)
    )
    ScanFilter.ECO_PRINT -> combineColorMatrixValues(
        buildSaturationMatrix(0f),
        buildContrastBrightnessMatrix(contrast = 2.40f, brightnessOffset = 46f)
    )
    ScanFilter.INK_POP -> combineColorMatrixValues(
        buildSaturationMatrix(1.48f),
        buildContrastBrightnessMatrix(contrast = 1.68f, brightnessOffset = 14f)
    )
    ScanFilter.SEPIA_ARCHIVE -> combineColorMatrixValues(
        buildContrastBrightnessMatrix(contrast = 1.32f, brightnessOffset = 10f),
        floatArrayOf(
            0.393f, 0.769f, 0.189f, 0f, 12f,
            0.349f, 0.686f, 0.168f, 0f, 6f,
            0.272f, 0.534f, 0.131f, 0f, -6f,
            0f, 0f, 0f, 1f, 0f
        )
    )
}

/**
 * Builds a pure-Kotlin matrix for live brightness/contrast/threshold bias sliders,
 * optionally layered on top of a base [ScanFilter].
 */
fun buildAdjustedScanFilterMatrixValues(
    filter: ScanFilter?,
    adjustments: RealTimeFilterAdjustments
): FloatArray? {
    val safe = adjustments.clamped()
    val base = filter?.let(::buildScanFilterMatrixValues)
    val thresholdBiasOffset = if (filter == null || supportsThresholdTuning(filter)) {
        // Negative bias brightens paper / clears noise; positive bias darkens ink.
        -safe.thresholdBias * 140f
    } else {
        0f
    }
    val brightnessOffset = safe.brightness * 255f + thresholdBiasOffset
    val adjustmentMatrix = if (!safe.isDefault || abs(thresholdBiasOffset) >= 0.5f) {
        buildContrastBrightnessMatrix(
            contrast = safe.contrast,
            brightnessOffset = brightnessOffset
        )
    } else {
        null
    }
    return combineColorMatrixValues(base, adjustmentMatrix)
}

/**
 * Returns a Compose GPU [ColorFilter] combining an optional real-time [ScanFilter],
 * live brightness/contrast/threshold adjustments, and an optional secondary matrix
 * (such as reading comfort paper tinting).
 */
fun buildScanFilterColorFilter(
    filter: ScanFilter?,
    adjustments: RealTimeFilterAdjustments = RealTimeFilterAdjustments(),
    secondaryMatrix: FloatArray? = null
): ColorFilter? {
    val primary = buildAdjustedScanFilterMatrixValues(filter, adjustments)
    val combined = combineColorMatrixValues(primary, secondaryMatrix) ?: return null
    return ColorFilter.colorMatrix(ColorMatrix(combined))
}

/**
 * Builds an instant GPU delta [ColorFilter] for drag feedback in EnhanceScreen before
 * the background pixel-accurate processor finishes rendering the updated bitmap.
 */
fun buildLiveSliderDeltaColorFilter(
    baseline: RealTimeFilterAdjustments,
    current: RealTimeFilterAdjustments,
    applyThresholdBias: Boolean
): ColorFilter? {
    val delta = current.deltaFrom(baseline)
    val effective = if (applyThresholdBias) delta else delta.copy(thresholdBias = 0f)
    if (effective.isDefault) return null
    val matrix = buildAdjustedScanFilterMatrixValues(filter = null, adjustments = effective)
        ?: return null
    return ColorFilter.colorMatrix(ColorMatrix(matrix))
}

fun scanFilterDisplayIcon(filter: ScanFilter): ImageVector = when (filter) {
    ScanFilter.ORIGINAL,
    ScanFilter.SEPIA_ARCHIVE -> Icons.Rounded.Palette
    ScanFilter.MAGIC_COLOR,
    ScanFilter.WHITEBOARD -> Icons.Rounded.AutoAwesome
    ScanFilter.BW_MAGIC_COLOR,
    ScanFilter.BW,
    ScanFilter.BW_HIGH_CONTRAST,
    ScanFilter.BW_OTSU,
    ScanFilter.WOLF_BW,
    ScanFilter.LOW_LIGHT_ADAPTIVE -> Icons.Rounded.FilterBAndW
    ScanFilter.OCR_ULTRA -> Icons.Rounded.TextFields
    ScanFilter.GRAY,
    ScanFilter.GRAY_THRESHOLD -> Icons.Rounded.Gradient
    ScanFilter.ECO_PRINT,
    ScanFilter.INK_POP,
    ScanFilter.VIVID,
    ScanFilter.AUTO,
    ScanFilter.NIGHT_ENHANCE,
    ScanFilter.BRIGHTEN -> Icons.Rounded.Contrast
}

/**
 * Reusable real-time image enhancement filter strip for captured document views.
 *
 * Supports live GPU-filtered mini page thumbnails, inline brightness/contrast/threshold
 * sliders, before/after split compare toggling, one-tap Undo after commit, and live
 * batch progress display.
 */
@Composable
fun RealTimeFilterStrip(
    selectedFilter: ScanFilter,
    onSelectFilter: (ScanFilter) -> Unit,
    modifier: Modifier = Modifier,
    filters: List<ScanFilter> = quickRealTimeFilters(),
    darkHud: Boolean = false,
    thumbnailPath: String? = null,
    adjustments: RealTimeFilterAdjustments = RealTimeFilterAdjustments(),
    showAdjustmentsPanel: Boolean = false,
    onToggleAdjustmentsPanel: (() -> Unit)? = null,
    onAdjustmentsChange: ((RealTimeFilterAdjustments) -> Unit)? = null,
    compareEnabled: Boolean = false,
    onToggleCompare: (() -> Unit)? = null,
    hasPendingChange: Boolean = false,
    totalPageCount: Int = 1,
    isApplying: Boolean = false,
    applyingProgressLabel: String? = null,
    canUndoLastFilter: Boolean = false,
    onUndoLastFilter: (() -> Unit)? = null,
    onApplyCurrentPage: (() -> Unit)? = null,
    onApplyAllPages: (() -> Unit)? = null,
    onResetPreview: (() -> Unit)? = null,
    onOpenAdvanced: (() -> Unit)? = null,
    customPresets: List<CustomEnhancePreset> = emptyList(),
    onApplyCustomPreset: ((CustomEnhancePreset) -> Unit)? = null,
    onSaveCustomPreset: ((name: String, filter: ScanFilter, adjustments: RealTimeFilterAdjustments) -> Unit)? = null,
    testTagPrefix: String = "realtime_filter"
) {
    var showSavePresetDialog by remember { mutableStateOf(false) }
    var presetNameInput by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf(ScanFilterCategory.ALL) }
    val visibleFilters = remember(filters, selectedCategory) {
        filterQuickStripByCategory(filters, selectedCategory)
    }
    val containerColor = if (darkHud) {
        ScannerHudSurface.copy(alpha = 0.88f)
    } else {
        MaterialTheme.colorScheme.surface
    }
    val chipUnselectedBg = if (darkHud) {
        Color.White.copy(alpha = 0.08f)
    } else {
        MaterialTheme.colorScheme.surfaceContainerHigh
    }
    val chipSelectedBg = if (darkHud) {
        ScannerLaserCyan.copy(alpha = 0.22f)
    } else {
        MaterialTheme.colorScheme.primaryContainer
    }
    val chipUnselectedBorder = if (darkHud) {
        Color.White.copy(alpha = 0.20f)
    } else {
        MaterialTheme.colorScheme.outlineVariant
    }
    val chipSelectedBorder = if (darkHud) {
        ScannerLaserCyan
    } else {
        MaterialTheme.colorScheme.primary
    }
    val chipUnselectedContent = if (darkHud) {
        Color.White.copy(alpha = 0.90f)
    } else {
        MaterialTheme.colorScheme.onSurface
    }
    val chipSelectedContent = if (darkHud) {
        ScannerLaserCyan
    } else {
        MaterialTheme.colorScheme.onPrimaryContainer
    }
    val accentColor = if (darkHud) ScannerLaserCyan else MaterialTheme.colorScheme.primary
    val thumbnailFile = remember(thumbnailPath) {
        thumbnailPath?.let(::File)?.takeIf { it.exists() }
    }
    val showThresholdSlider = supportsThresholdTuning(selectedFilter)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(containerColor)
            .testTag("${testTagPrefix}_strip")
    ) {
        // Inline live progress banner while applying pixel-accurate enhancement
        AnimatedVisibility(
            visible = isApplying && !applyingProgressLabel.isNullOrBlank(),
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(accentColor.copy(alpha = 0.14f))
                    .padding(horizontal = 14.dp, vertical = 6.dp)
                    .testTag("${testTagPrefix}_progress_banner"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CircularProgressIndicator(
                    color = accentColor,
                    strokeWidth = 2.dp,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = applyingProgressLabel.orEmpty(),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = chipUnselectedContent
                )
            }
        }

        // Inline live Brightness / Contrast / Threshold bias sliders
        AnimatedVisibility(
            visible = showAdjustmentsPanel && onAdjustmentsChange != null,
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically()
        ) {
            if (onAdjustmentsChange != null) {
                val safeAdj = adjustments.clamped()
                val brightPct = (safeAdj.brightness * 100f).roundToInt()
                val brightText = if (brightPct >= 0) "+%$brightPct" else "-%${-brightPct}"
                val biasPct = (safeAdj.thresholdBias * 100f).roundToInt()
                val biasText = if (biasPct >= 0) "+%$biasPct" else "-%${-biasPct}"

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            if (darkHud) Color.White.copy(alpha = 0.05f)
                            else MaterialTheme.colorScheme.surfaceContainerLow
                        )
                        .padding(horizontal = 14.dp, vertical = 6.dp)
                        .testTag("${testTagPrefix}_adjustments_panel")
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Parlaklık: $brightText",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = chipUnselectedContent
                        )
                        Text(
                            text = "Kontrast: ${String.format("%.2f×", safeAdj.contrast)}",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = accentColor
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Slider(
                            value = safeAdj.brightness,
                            onValueChange = { onAdjustmentsChange(safeAdj.copy(brightness = it)) },
                            valueRange = -0.35f..0.35f,
                            colors = SliderDefaults.colors(
                                thumbColor = accentColor,
                                activeTrackColor = accentColor
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("${testTagPrefix}_brightness_slider")
                        )
                        Slider(
                            value = safeAdj.contrast,
                            onValueChange = { onAdjustmentsChange(safeAdj.copy(contrast = it)) },
                            valueRange = 0.65f..1.55f,
                            colors = SliderDefaults.colors(
                                thumbColor = accentColor,
                                activeTrackColor = accentColor
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("${testTagPrefix}_contrast_slider")
                        )
                    }

                    if (showThresholdSlider) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "S/B Eşik Hassasiyeti: $biasText",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = chipUnselectedContent
                            )
                            Text(
                                text = when {
                                    biasPct <= -8 -> "Daha temiz kağıt"
                                    biasPct >= 8 -> "Daha koyu mürekkep"
                                    else -> "Dengeli"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = accentColor
                            )
                        }
                        Slider(
                            value = safeAdj.thresholdBias,
                            onValueChange = { onAdjustmentsChange(safeAdj.copy(thresholdBias = it)) },
                            valueRange = -0.25f..0.25f,
                            colors = SliderDefaults.colors(
                                thumbColor = accentColor,
                                activeTrackColor = accentColor
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("${testTagPrefix}_threshold_slider")
                        )
                    }

                    if (onSaveCustomPreset != null) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End
                        ) {
                            TextButton(
                                onClick = {
                                    presetNameInput = ""
                                    showSavePresetDialog = true
                                },
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("${testTagPrefix}_save_preset_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.BookmarkAdd,
                                    contentDescription = "Ayarları özel ön ayar olarak kaydet",
                                    tint = accentColor,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Ön Ayar Kaydet",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = accentColor
                                )
                            }
                        }
                    }
                }
            }
        }

        if (customPresets.isNotEmpty() && onApplyCustomPreset != null) {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("${testTagPrefix}_custom_presets_row")
            ) {
                items(customPresets, key = { "preset_${it.id}" }) { preset ->
                    val matchesCurrent = selectedFilter == preset.filter &&
                        kotlin.math.abs(adjustments.brightness - preset.brightness) < 0.015f &&
                        kotlin.math.abs(adjustments.contrast - preset.contrast) < 0.02f &&
                        kotlin.math.abs(adjustments.thresholdBias - preset.thresholdBias) < 0.015f
                    Surface(
                        onClick = { onApplyCustomPreset(preset) },
                        shape = RoundedCornerShape(999.dp),
                        color = if (matchesCurrent) chipSelectedBg else chipUnselectedBg,
                        border = BorderStroke(
                            width = if (matchesCurrent) 1.5.dp else 1.dp,
                            color = if (matchesCurrent) chipSelectedBorder else chipUnselectedBorder
                        ),
                        modifier = Modifier
                            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                            .testTag("${testTagPrefix}_custom_preset_${preset.id}")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Bookmark,
                                contentDescription = "${preset.name} ön ayarını uygula",
                                tint = if (matchesCurrent) chipSelectedContent else accentColor,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = preset.name,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = if (matchesCurrent) FontWeight.Bold else FontWeight.Medium,
                                color = if (matchesCurrent) chipSelectedContent else chipUnselectedContent,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        LazyRow(
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 2.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("${testTagPrefix}_category_row")
        ) {
            items(ScanFilterCategory.entries, key = { it.name }) { category ->
                val active = category == selectedCategory
                Surface(
                    onClick = { selectedCategory = category },
                    shape = RoundedCornerShape(999.dp),
                    color = if (active) chipSelectedBg else Color.Transparent,
                    border = BorderStroke(
                        width = 1.dp,
                        color = if (active) chipSelectedBorder else chipUnselectedBorder.copy(alpha = 0.7f)
                    ),
                    modifier = Modifier
                        .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                        .testTag("${testTagPrefix}_category_${category.name.lowercase()}")
                ) {
                    Box(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = category.label,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                            color = if (active) chipSelectedContent else chipUnselectedContent.copy(alpha = 0.85f),
                            maxLines = 1
                        )
                    }
                }
            }
        }

        LazyRow(
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            items(visibleFilters, key = { it.name }) { filter ->
                val isSelected = filter == selectedFilter
                val chipColorFilter = remember(filter) {
                    buildScanFilterColorFilter(filter)
                }
                Surface(
                    onClick = { onSelectFilter(filter) },
                    shape = RoundedCornerShape(12.dp),
                    color = if (isSelected) chipSelectedBg else chipUnselectedBg,
                    border = BorderStroke(
                        width = if (isSelected) 1.6.dp else 1.dp,
                        color = if (isSelected) chipSelectedBorder else chipUnselectedBorder
                    ),
                    modifier = Modifier
                        .defaultMinSize(minWidth = 56.dp, minHeight = 48.dp)
                        .semantics { contentDescription = "${filter.label} filtresini önizle" }
                        .testTag("${testTagPrefix}_chip_${filter.name.lowercase()}")
                ) {
                    if (thumbnailFile != null) {
                        Column(
                            modifier = Modifier
                                .width(64.dp)
                                .padding(4.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(40.dp)
                                    .clip(RoundedCornerShape(7.dp))
                                    .background(Color.White)
                            ) {
                                AsyncImage(
                                    model = thumbnailFile,
                                    contentDescription = null,
                                    contentScale = ContentScale.Crop,
                                    colorFilter = chipColorFilter,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                            Text(
                                text = filter.shortLabel,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                color = if (isSelected) chipSelectedContent else chipUnselectedContent,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    } else {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = scanFilterDisplayIcon(filter),
                                contentDescription = null,
                                tint = if (isSelected) chipSelectedContent else chipUnselectedContent,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = filter.shortLabel,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                color = if (isSelected) chipSelectedContent else chipUnselectedContent,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            if (onToggleAdjustmentsPanel != null) {
                item(key = "live_sliders_toggle") {
                    val active = showAdjustmentsPanel || !adjustments.isDefault
                    Surface(
                        onClick = onToggleAdjustmentsPanel,
                        shape = RoundedCornerShape(12.dp),
                        color = if (active) chipSelectedBg else chipUnselectedBg,
                        border = BorderStroke(
                            width = if (active) 1.5.dp else 1.dp,
                            color = if (active) chipSelectedBorder else chipUnselectedBorder
                        ),
                        modifier = Modifier
                            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                            .semantics { contentDescription = "Canlı parlaklık, kontrast ve eşik sürgülerini aç" }
                            .testTag("${testTagPrefix}_sliders_toggle")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Exposure,
                                contentDescription = null,
                                tint = if (active) chipSelectedContent else chipUnselectedContent,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "Ayar",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                color = if (active) chipSelectedContent else chipUnselectedContent,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            if (onToggleCompare != null && hasPendingChange) {
                item(key = "split_compare_toggle") {
                    Surface(
                        onClick = onToggleCompare,
                        shape = RoundedCornerShape(12.dp),
                        color = if (compareEnabled) chipSelectedBg else chipUnselectedBg,
                        border = BorderStroke(
                            width = if (compareEnabled) 1.5.dp else 1.dp,
                            color = if (compareEnabled) chipSelectedBorder else chipUnselectedBorder
                        ),
                        modifier = Modifier
                            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                            .semantics { contentDescription = "Önce ve sonra karşılaştırmayı aç veya kapat" }
                            .testTag("${testTagPrefix}_compare_toggle")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Compare,
                                contentDescription = null,
                                tint = if (compareEnabled) chipSelectedContent else chipUnselectedContent,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "Kıyasla",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (compareEnabled) FontWeight.Bold else FontWeight.Medium,
                                color = if (compareEnabled) chipSelectedContent else chipUnselectedContent,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            if (canUndoLastFilter && onUndoLastFilter != null && !hasPendingChange) {
                item(key = "undo_last_filter") {
                    Surface(
                        onClick = onUndoLastFilter,
                        enabled = !isApplying,
                        shape = RoundedCornerShape(12.dp),
                        color = chipUnselectedBg,
                        border = BorderStroke(1.dp, chipSelectedBorder.copy(alpha = 0.6f)),
                        modifier = Modifier
                            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                            .semantics { contentDescription = "Son uygulanan filtreyi geri al" }
                            .testTag("${testTagPrefix}_undo_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Undo,
                                contentDescription = null,
                                tint = chipSelectedContent,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "Geri Al",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = chipSelectedContent,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            if (onOpenAdvanced != null) {
                item(key = "advanced_tune") {
                    Surface(
                        onClick = onOpenAdvanced,
                        shape = RoundedCornerShape(12.dp),
                        color = chipUnselectedBg,
                        border = BorderStroke(1.dp, chipUnselectedBorder),
                        modifier = Modifier
                            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                            .semantics { contentDescription = "Gelişmiş filtre ayarlarını aç" }
                            .testTag("${testTagPrefix}_advanced_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Tune,
                                contentDescription = null,
                                tint = chipUnselectedContent,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "İnce Ayar",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Medium,
                                color = chipUnselectedContent,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = hasPendingChange && onApplyCurrentPage != null,
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (onResetPreview != null) {
                    Surface(
                        onClick = onResetPreview,
                        enabled = !isApplying,
                        shape = RoundedCornerShape(10.dp),
                        color = chipUnselectedBg,
                        border = BorderStroke(1.dp, chipUnselectedBorder),
                        modifier = Modifier
                            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                            .testTag("${testTagPrefix}_reset_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.RestartAlt,
                                contentDescription = "Filtre önizlemesini sıfırla",
                                tint = chipUnselectedContent,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "Sıfırla",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Medium,
                                color = chipUnselectedContent
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.weight(1f))

                if (totalPageCount > 1 && onApplyAllPages != null) {
                    Surface(
                        onClick = onApplyAllPages,
                        enabled = !isApplying,
                        shape = RoundedCornerShape(10.dp),
                        color = chipSelectedBg,
                        border = BorderStroke(1.dp, chipSelectedBorder),
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("${testTagPrefix}_apply_all_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Tümüne ($totalPageCount)",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = chipSelectedContent
                            )
                        }
                    }
                }

                Surface(
                    onClick = { onApplyCurrentPage?.invoke() },
                    enabled = !isApplying,
                    shape = RoundedCornerShape(10.dp),
                    color = accentColor,
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("${testTagPrefix}_apply_page_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        if (isApplying) {
                            CircularProgressIndicator(
                                color = if (darkHud) OnOpticalTealDark else MaterialTheme.colorScheme.onPrimary,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(14.dp)
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = null,
                                tint = if (darkHud) OnOpticalTealDark else MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        Text(
                            text = if (isApplying) "Uygulanıyor…" else "Uygula",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (darkHud) OnOpticalTealDark else MaterialTheme.colorScheme.onPrimary
                        )
                    }
                }
            }
        }
    }

    if (showSavePresetDialog && onSaveCustomPreset != null) {
        AlertDialog(
            onDismissRequest = { showSavePresetDialog = false },
            title = { Text("Özel Filtre Ön Ayarı Kaydet") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Seçili filtre (${selectedFilter.label}) ve canlı parlaklık/kontrast/eşik ayarları kaydedilecek.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = presetNameInput,
                        onValueChange = { presetNameInput = it.take(28) },
                        label = { Text("Ön ayar adı") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("${testTagPrefix}_save_preset_input")
                    )
                }
            },
            confirmButton = {
                TextButton(
                    enabled = presetNameInput.trim().isNotEmpty(),
                    onClick = {
                        onSaveCustomPreset(
                            presetNameInput.trim(),
                            selectedFilter,
                            adjustments.clamped()
                        )
                        showSavePresetDialog = false
                    },
                    modifier = Modifier.testTag("${testTagPrefix}_save_preset_confirm")
                ) {
                    Text("Kaydet")
                }
            },
            dismissButton = {
                TextButton(onClick = { showSavePresetDialog = false }) {
                    Text("İptal")
                }
            }
        )
    }
}
