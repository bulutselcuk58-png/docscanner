package com.example.ui.screens

import android.graphics.Bitmap
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.RotateRight
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.AutoFixOff
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Compare
import androidx.compose.material.icons.rounded.Contrast
import androidx.compose.material.icons.rounded.Crop
import androidx.compose.material.icons.rounded.CropFree
import androidx.compose.material.icons.rounded.DocumentScanner
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Flare
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Tag
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.VerticalSplit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.FolderEntity
import com.example.scanner.DocumentCategory
import com.example.scanner.DocumentImageProcessor
import com.example.scanner.DocumentWorkflowStatus
import com.example.scanner.PageReadabilityReport
import com.example.scanner.PendingScanPage
import com.example.scanner.ReadabilityGrade
import com.example.scanner.ScanFilter
import com.example.scanner.analyzeBitmapReadability
import com.example.ui.components.CustomEnhancePreset
import com.example.ui.components.DocumentImageMetrics
import com.example.ui.components.EnhanceAdjustmentSlidersPanel
import com.example.ui.components.EnhanceCustomPresetsRow
import com.example.ui.components.EnhanceFilterCategoryChips
import com.example.ui.components.EnhanceFilterThumbnailStrip
import com.example.ui.components.EnhanceSaveCustomPresetDialog
import com.example.ui.components.EnhanceSaveMetadataDialog
import com.example.ui.components.EnhanceTouchUpControlsBar
import com.example.ui.components.EnhanceTouchUpEraserStage
import com.example.ui.components.PendingPagesQuickStrip
import com.example.ui.components.RealTimeFilterAdjustments
import com.example.ui.components.ScannerHapticCue
import com.example.ui.components.ScanningStageLaserOverlay
import com.example.ui.components.ZoomableDocumentContainer
import com.example.ui.components.ScanFilterCategory
import com.example.ui.components.EnhanceExposureBadge
import com.example.ui.components.buildLiveSliderDeltaColorFilter
import com.example.ui.components.buildPreSaveDestinationLabel
import com.example.ui.components.clampSplitCompareRatio
import com.example.ui.components.evaluateEnhanceExposure
import com.example.ui.components.filtersForCategory
import com.example.ui.components.findMatchingCustomEnhancePreset
import com.example.ui.components.formatEnhancePresetSummary
import com.example.ui.components.performScannerHaptic
import com.example.ui.components.recommendEnhancePresetFromMetrics
import com.example.ui.components.supportsShadowStrengthTuning
import com.example.ui.components.supportsThresholdTuning
import com.example.ui.theme.OnOpticalTealDark
import com.example.ui.theme.ScannerHudSurface
import com.example.ui.theme.ScannerLaserCyan
import com.example.ui.theme.ScannerLevelGreen
import com.example.ui.theme.ScannerWarningAmber
import com.example.ui.theme.StudioBackgroundDark
import com.example.ui.theme.StudioSurfaceDark
import com.example.ui.theme.StudioSurfaceVariantDark
import com.example.viewmodel.EnhanceEditorState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.max
import kotlin.math.roundToInt

@Composable
fun EnhanceScreen(
    state: EnhanceEditorState,
    batchCount: Int,
    pendingPages: List<PendingScanPage> = emptyList(),
    activePageIndex: Int = 0,
    onSelectPage: (Int) -> Unit = {},
    onMovePage: (Int, Int) -> Unit = { _, _ -> },
    onDeletePage: (Int) -> Unit = {},
    onAddPage: (() -> Unit)? = null,
    onApplySettingsToAll: () -> Unit = {},
    onSelectFilter: (ScanFilter) -> Unit,
    customPresets: List<CustomEnhancePreset> = emptyList(),
    onApplyCustomPreset: (CustomEnhancePreset) -> Unit = {},
    onSaveCustomPreset: (String) -> Unit = {},
    onDeleteCustomPreset: (String) -> Unit = {},
    onBrightnessChange: (Float) -> Unit,
    onContrastChange: (Float) -> Unit,
    onShadowStrengthChange: (Float) -> Unit = {},
    onThresholdBiasChange: (Float) -> Unit = {},
    onFineTiltChange: (Float) -> Unit = {},
    onFineShearChange: (Float) -> Unit = {},
    onResetAdjustments: () -> Unit,
    onRotate90: () -> Unit,
    onRotateAllPages: () -> Unit = {},
    onTitleChange: (String) -> Unit,
    onCategoryChange: (DocumentCategory) -> Unit,
    onTagsChange: (List<String>) -> Unit = {},
    folders: List<FolderEntity> = emptyList(),
    allowDestinationEditing: Boolean = true,
    onFolderChange: (Long?, Boolean) -> Unit = { _, _ -> },
    onStatusChange: (DocumentWorkflowStatus) -> Unit = {},
    onCreateFolder: (String) -> Unit = {},
    onSuggestMetadata: () -> Unit = {},
    onToggleShadowClean: () -> Unit = {},
    onOneTapLocalFix: () -> Unit = {},
    onApplyTouchUpEraser: (List<DocumentImageProcessor.EraserStroke>) -> Unit = {},
    onCleanWithAi: () -> Unit = {},
    onRestorePerspectiveSkewGlare: () -> Unit = {},
    onUndoAiClean: () -> Unit = {},
    onDismissAiCleanupError: () -> Unit = {},
    onBackToCrop: () -> Unit,
    onSave: () -> Unit,
    onSaveAndOcr: (() -> Unit)? = null,
    onSaveAndSharePdf: (() -> Unit)? = null,
    lowLightSuggestionsEnabled: Boolean = true
) {
    val view = LocalView.current
    val haptic = LocalHapticFeedback.current

    var showSliders by remember { mutableStateOf(false) }
    var isTouchUpMode by remember { mutableStateOf(false) }
    var eraserStrokes by remember { mutableStateOf<List<DocumentImageProcessor.EraserStroke>>(emptyList()) }
    var activeEraserPoints by remember { mutableStateOf<List<DocumentImageProcessor.EraserStrokePoint>>(emptyList()) }
    var eraserBrushRadius by remember { mutableFloatStateOf(0.045f) }
    var eraserPureWhite by remember { mutableStateOf(false) }

    BackHandler {
        if (isTouchUpMode) {
            isTouchUpMode = false
            eraserStrokes = emptyList()
            activeEraserPoints = emptyList()
        } else {
            onBackToCrop()
        }
    }

    var isComparingOriginal by remember { mutableStateOf(false) }
    var compareLocked by remember { mutableStateOf(false) }
    var isSplitComparing by remember { mutableStateOf(false) }
    var splitRatio by remember { mutableFloatStateOf(0.5f) }
    var showTitleDialog by remember { mutableStateOf(false) }
    var showSavePresetDialog by remember { mutableStateOf(false) }
    var presetNameInput by remember { mutableStateOf("") }
    var filterThumbnails by remember { mutableStateOf<Map<ScanFilter, Bitmap>>(emptyMap()) }
    var selectedFilterCategory by remember { mutableStateOf(ScanFilterCategory.ALL) }
    val displayedFilters = remember(selectedFilterCategory) {
        filtersForCategory(selectedFilterCategory)
    }
    var measuredMetrics by remember(state.rawCroppedBitmap) { mutableStateOf<DocumentImageMetrics?>(null) }
    var measuredMeanLuma by remember(state.rawCroppedBitmap) { mutableFloatStateOf(200f) }
    var wasProcessingStage by remember { mutableStateOf(state.isProcessing || state.isCleaningWithAi) }
    val currentSliderAdjustments = remember(state.brightness, state.contrast, state.thresholdBias) {
        RealTimeFilterAdjustments(
            brightness = state.brightness,
            contrast = state.contrast,
            thresholdBias = state.thresholdBias
        )
    }
    var renderedBaselineAdjustments by remember(state.rawCroppedBitmap, state.filter) {
        mutableStateOf(currentSliderAdjustments)
    }
    LaunchedEffect(state.previewBitmap, state.isProcessing) {
        if (!state.isProcessing && state.previewBitmap != null) {
            renderedBaselineAdjustments = currentSliderAdjustments
        }
    }
    val liveSliderColorFilter = remember(
        renderedBaselineAdjustments,
        currentSliderAdjustments,
        state.filter,
        state.isProcessing,
        isComparingOriginal,
        compareLocked
    ) {
        if (isComparingOriginal || compareLocked) {
            null
        } else {
            buildLiveSliderDeltaColorFilter(
                baseline = renderedBaselineAdjustments,
                current = currentSliderAdjustments,
                applyThresholdBias = supportsThresholdTuning(state.filter)
            )
        }
    }

    LaunchedEffect(Unit) {
        if (state.rawCroppedBitmap != null) {
            performScannerHaptic(view, haptic, ScannerHapticCue.PERSPECTIVE_DONE)
        }
    }

    LaunchedEffect(state.isProcessing, state.isCleaningWithAi) {
        val busy = state.isProcessing || state.isCleaningWithAi
        if (wasProcessingStage && !busy) {
            performScannerHaptic(view, haptic, ScannerHapticCue.PERSPECTIVE_DONE)
        }
        wasProcessingStage = busy
    }

    // Recycle superseded thumbnail bitmaps strictly after composition swaps away from them
    DisposableEffect(filterThumbnails) {
        val committedThumbs = filterThumbnails
        onDispose {
            committedThumbs.values.forEach { bmp ->
                if (bmp !== state.rawCroppedBitmap && bmp !== state.previewBitmap && !bmp.isRecycled) {
                    runCatching { bmp.recycle() }
                }
            }
        }
    }

    val activeCustomPreset = remember(
        customPresets,
        state.filter,
        state.brightness,
        state.contrast,
        state.shadowCleanEnabled,
        state.shadowStrength,
        state.thresholdBias
    ) {
        findMatchingCustomEnhancePreset(
            presets = customPresets,
            filter = state.filter,
            brightness = state.brightness,
            contrast = state.contrast,
            shadowCleanEnabled = state.shadowCleanEnabled,
            shadowStrength = state.shadowStrength,
            thresholdBias = state.thresholdBias
        )
    }

    // Generate lightweight live thumbnails for each enhancement preset on a background thread
    LaunchedEffect(state.rawCroppedBitmap, state.shadowCleanEnabled, state.shadowStrength) {
        val raw = state.rawCroppedBitmap
        if (raw == null || raw.isRecycled) {
            filterThumbnails = emptyMap()
            return@LaunchedEffect
        }
        val generated = withContext(Dispatchers.Default) {
            val maxDim = max(raw.width, raw.height).coerceAtLeast(1)
            val scale = (112f / maxDim.toFloat()).coerceAtMost(1f)
            val tw = (raw.width * scale).roundToInt().coerceIn(24, raw.width)
            val th = (raw.height * scale).roundToInt().coerceIn(24, raw.height)
            val mini = if (tw == raw.width && th == raw.height) {
                raw.copy(Bitmap.Config.ARGB_8888, false)
            } else {
                Bitmap.createScaledBitmap(raw, tw, th, true)
            }
            try {
                val metrics = DocumentImageProcessor.analyzeDocumentImageMetrics(mini)
                val thumbs = buildMap {
                    ScanFilter.entries.forEach { preset ->
                        put(
                            preset,
                            DocumentImageProcessor.applyFilter(
                                source = mini,
                                filter = preset,
                                brightness = 0f,
                                contrast = 1f,
                                cleanShadows = state.shadowCleanEnabled && preset != ScanFilter.ORIGINAL,
                                shadowStrength = state.shadowStrength,
                                thresholdBias = 0f
                            )
                        )
                    }
                }
                metrics to thumbs
            } finally {
                if (mini !== raw && !mini.isRecycled) {
                    runCatching { mini.recycle() }
                }
            }
        }
        measuredMetrics = generated.first
        measuredMeanLuma = generated.first.meanLuma
        filterThumbnails = generated.second
    }

    val isLowLightDetected = measuredMeanLuma < 145f
    val filterRecommendation = remember(measuredMetrics) {
        measuredMetrics?.let { m ->
            recommendEnhancePresetFromMetrics(
                meanLuma = m.meanLuma,
                lumaStdDev = m.lumaStdDev,
                shadowGradient = m.shadowGradient,
                colorfulRatio = m.colorfulRatio
            )
        }
    }

    val showingOriginal = isComparingOriginal || compareLocked
    val rawValid = state.rawCroppedBitmap?.takeIf { !it.isRecycled }
    val previewValid = state.previewBitmap?.takeIf { !it.isRecycled }
    val splitActive = isSplitComparing && !showingOriginal && rawValid != null && previewValid != null
    val displayBitmap = if (showingOriginal) rawValid else (previewValid ?: rawValid)
    val readabilityReport by produceState<PageReadabilityReport?>(initialValue = null, displayBitmap) {
        val bmp = displayBitmap
        value = if (bmp != null && !bmp.isRecycled) {
            withContext(Dispatchers.Default) {
                runCatching { analyzeBitmapReadability(bmp) }.getOrNull()
            }
        } else null
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(StudioBackgroundDark)
    ) {
        // Top Header with editable document name & category
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onBackToCrop,
                modifier = Modifier.testTag("enhance_back_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Geri",
                    tint = Color.White
                )
            }

            Column(
                verticalArrangement = Arrangement.Center,
                modifier = Modifier
                    .weight(1f)
                    .defaultMinSize(minHeight = 48.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .clickable { showTitleDialog = true }
                    .padding(horizontal = 6.dp, vertical = 4.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = state.documentTitle.ifBlank { "Yeni Belge" },
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Icon(
                        imageVector = Icons.Rounded.Edit,
                        contentDescription = "Adı düzenle",
                        tint = ScannerLaserCyan,
                        modifier = Modifier.size(16.dp)
                    )
                }
                Text(
                    text = if (pendingPages.size > 1) {
                        "${state.documentCategory.label} • Sayfa ${activePageIndex + 1}/${pendingPages.size} • ${state.filter.shortLabel}"
                    } else if (batchCount > 1) {
                        "${state.documentCategory.label} • $batchCount sayfa"
                    } else {
                        "${state.documentCategory.label} • ${state.filter.label}"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.68f)
                )
            }

            // AI Metadata Suggestion pill button
            Surface(
                onClick = onSuggestMetadata,
                enabled = !state.isSuggestingMetadata && state.rawCroppedBitmap != null,
                color = ScannerLaserCyan.copy(alpha = 0.16f),
                border = BorderStroke(1.dp, ScannerLaserCyan.copy(alpha = 0.45f)),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .padding(end = 6.dp)
                    .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                    .testTag("enhance_ai_metadata_button")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    if (state.isSuggestingMetadata) {
                        CircularProgressIndicator(
                            color = ScannerLaserCyan,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(15.dp)
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = "YZ ile başlık, kategori ve etiket öner",
                            tint = ScannerLaserCyan,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = if (state.isSuggestingMetadata) "YZ…" else "YZ Öner",
                        style = MaterialTheme.typography.labelSmall,
                        color = ScannerLaserCyan,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            // Split Before/After Curtain toggle button
            Surface(
                onClick = {
                    val next = !isSplitComparing
                    isSplitComparing = next
                    if (next) compareLocked = false
                },
                enabled = rawValid != null && previewValid != null,
                color = if (splitActive) ScannerLaserCyan.copy(alpha = 0.25f) else ScannerHudSurface,
                border = if (splitActive) BorderStroke(1.dp, ScannerLaserCyan.copy(alpha = 0.7f)) else null,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .padding(end = 4.dp)
                    .minimumInteractiveComponentSize()
                    .testTag("enhance_split_compare_button")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.VerticalSplit,
                        contentDescription = if (splitActive) "Bölünmüş karşılaştırmayı kapat" else "Bölünmüş önce/sonra karşılaştırması",
                        tint = if (splitActive) ScannerLaserCyan else Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            // Hold-or-Tap Compare button
            Surface(
                color = if (showingOriginal) ScannerLaserCyan.copy(alpha = 0.25f) else ScannerHudSurface,
                border = if (compareLocked) BorderStroke(1.dp, ScannerLaserCyan.copy(alpha = 0.7f)) else null,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .padding(end = 4.dp)
                    .minimumInteractiveComponentSize()
                    .pointerInput(Unit) {
                        detectTapGestures(
                            onPress = {
                                val startedAt = System.currentTimeMillis()
                                isComparingOriginal = true
                                val released = tryAwaitRelease()
                                isComparingOriginal = false
                                if (released) {
                                    val elapsed = System.currentTimeMillis() - startedAt
                                    if (elapsed <= 250L) {
                                        compareLocked = !compareLocked
                                    } else {
                                        compareLocked = false
                                    }
                                }
                            }
                        )
                    }
                    .testTag("enhance_compare_button")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Compare,
                        contentDescription = if (showingOriginal) "İyileştirilmiş görünüme dön" else "Orijinal ile karşılaştır",
                        tint = if (showingOriginal) ScannerLaserCyan else Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        val selectedFolderName = remember(folders, state.targetFolderId, state.hasExplicitFolderSelection) {
            if (state.hasExplicitFolderSelection) {
                folders.firstOrNull { it.id == state.targetFolderId }?.name
            } else {
                null
            }
        }

        if (allowDestinationEditing || state.tags.isNotEmpty() || state.isSuggestingMetadata) {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                if (allowDestinationEditing) {
                    item(key = "enhance_dest") {
                        Surface(
                            onClick = { showTitleDialog = true },
                            color = ScannerLaserCyan.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, ScannerLaserCyan.copy(alpha = 0.42f)),
                            shape = RoundedCornerShape(999.dp),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("enhance_destination_pill")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Folder,
                                    contentDescription = null,
                                    tint = ScannerLaserCyan,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = buildPreSaveDestinationLabel(
                                        folderName = selectedFolderName,
                                        category = state.documentCategory,
                                        status = state.targetStatus,
                                        isExplicitFolder = state.hasExplicitFolderSelection,
                                        autoFolderName = state.autoSuggestedFolderName,
                                        autoFolderWillCreate = state.autoSuggestedFolderWillCreate
                                    ),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Icon(
                                    imageVector = Icons.Rounded.Edit,
                                    contentDescription = "Hedef klasör ve durumu düzenle",
                                    tint = ScannerLaserCyan,
                                    modifier = Modifier.size(12.dp)
                                )
                            }
                        }
                    }
                }
                if (state.classificationConfidence > 0 && state.classificationLabel.isNotBlank()) {
                    item(key = "enhance_ai_classification_badge") {
                        Surface(
                            onClick = { showTitleDialog = true },
                            color = ScannerLaserCyan.copy(alpha = 0.2f),
                            border = BorderStroke(1.dp, ScannerLaserCyan.copy(alpha = 0.55f)),
                            shape = RoundedCornerShape(999.dp),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("enhance_ai_classification_badge")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AutoAwesome,
                                    contentDescription = null,
                                    tint = ScannerLaserCyan,
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = "${state.classificationLabel} • %${state.classificationConfidence}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ScannerLaserCyan,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
                if (state.isSuggestingMetadata) {
                    item(key = "enhance_ai_loading") {
                        Text(
                            text = "YZ sınıflandırıp klasör öneriyor…",
                            style = MaterialTheme.typography.labelSmall,
                            color = ScannerLaserCyan
                        )
                    }
                }
                items(state.tags) { tag ->
                    Surface(
                        onClick = { showTitleDialog = true },
                        color = Color.White.copy(alpha = 0.1f),
                        border = BorderStroke(1.dp, ScannerLaserCyan.copy(alpha = 0.3f)),
                        shape = RoundedCornerShape(999.dp),
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Tag,
                                contentDescription = null,
                                tint = ScannerLaserCyan,
                                modifier = Modifier.size(12.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = tag,
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.9f)
                            )
                        }
                    }
                }
            }
        }

        // Document Preview Stage with smooth multi-touch pinch-to-zoom & pan for inspecting fine print
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 10.dp),
            contentAlignment = Alignment.Center
        ) {
            if (isTouchUpMode && displayBitmap != null) {
                EnhanceTouchUpEraserStage(
                    bitmap = displayBitmap,
                    strokes = eraserStrokes,
                    activeStrokePoints = activeEraserPoints,
                    brushRadiusFraction = eraserBrushRadius,
                    pureWhiteFill = eraserPureWhite,
                    onStartStroke = { p -> activeEraserPoints = listOf(p) },
                    onAppendStrokePoint = { p -> activeEraserPoints = activeEraserPoints + p },
                    onEndStroke = {
                        if (activeEraserPoints.isNotEmpty()) {
                            eraserStrokes = eraserStrokes + DocumentImageProcessor.EraserStroke(
                                points = activeEraserPoints,
                                radiusFraction = eraserBrushRadius,
                                pureWhite = eraserPureWhite
                            )
                            activeEraserPoints = emptyList()
                        }
                    },
                    onTapPoint = { p ->
                        eraserStrokes = eraserStrokes + DocumentImageProcessor.EraserStroke(
                            points = listOf(p),
                            radiusFraction = eraserBrushRadius,
                            pureWhite = eraserPureWhite
                        )
                    },
                    modifier = Modifier.fillMaxSize()
                )
            } else if (displayBitmap != null) {
                val activePage = pendingPages.getOrNull(activePageIndex)
                ZoomableDocumentContainer(
                    resetKey = Triple(activePageIndex, activePage?.id, activePage?.rotationDegrees),
                    maxScale = 5f,
                    doubleTapScale = 2.6f,
                    showZoomControlsOverlay = true,
                    controlsPadding = PaddingValues(10.dp),
                    testTagPrefix = "enhance_preview_zoom",
                    modifier = Modifier.fillMaxSize()
                ) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        shadowElevation = 10.dp,
                        color = Color.White
                    ) {
                        if (splitActive) {
                            val rawImg = remember(rawValid) { rawValid.asImageBitmap() }
                            val enhancedImg = remember(previewValid) { previewValid.asImageBitmap() }
                            val density = LocalDensity.current
                            BoxWithConstraints(modifier = Modifier.fillMaxSize(0.98f)) {
                                val widthPx = with(density) { maxWidth.toPx().coerceAtLeast(1f) }
                                val handleTouchPx = with(density) { 48.dp.toPx() }
                                val clampedSplit = clampSplitCompareRatio(splitRatio)

                                Image(
                                    bitmap = rawImg,
                                    contentDescription = "Ham kırpılmış belge",
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier.fillMaxSize()
                                )
                                Image(
                                    bitmap = enhancedImg,
                                    contentDescription = "İyileştirilmiş belge",
                                    contentScale = ContentScale.Fit,
                                    colorFilter = liveSliderColorFilter,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .drawWithContent {
                                            clipRect(
                                                left = size.width * clampedSplit,
                                                top = 0f,
                                                right = size.width,
                                                bottom = size.height
                                            ) {
                                                this@drawWithContent.drawContent()
                                            }
                                        }
                                )
                                Box(
                                    modifier = Modifier
                                        .fillMaxHeight()
                                        .width(48.dp)
                                        .offset {
                                            IntOffset(
                                                x = (widthPx * clampedSplit - handleTouchPx * 0.5f).roundToInt(),
                                                y = 0
                                            )
                                        }
                                        .pointerInput(widthPx) {
                                            detectHorizontalDragGestures { change, dragAmount ->
                                                change.consume()
                                                splitRatio = clampSplitCompareRatio(
                                                    splitRatio + (dragAmount / widthPx)
                                                )
                                            }
                                        }
                                        .testTag("enhance_split_handle"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxHeight()
                                            .width(2.dp)
                                            .background(ScannerLaserCyan)
                                    )
                                    Surface(
                                        shape = CircleShape,
                                        color = ScannerLaserCyan,
                                        shadowElevation = 4.dp,
                                        border = BorderStroke(1.5.dp, OnOpticalTealDark),
                                        modifier = Modifier.size(30.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.Rounded.Compare,
                                                contentDescription = "Önce/sonra ayırıcısını sürükle",
                                                tint = OnOpticalTealDark,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        } else {
                            val imageBmp = remember(displayBitmap) { displayBitmap.asImageBitmap() }
                            Image(
                                bitmap = imageBmp,
                                contentDescription = "Düzeltilmiş belge önizleme",
                                contentScale = ContentScale.Fit,
                                colorFilter = liveSliderColorFilter,
                                modifier = Modifier.fillMaxSize(0.98f)
                            )
                        }
                    }
                }
            } else {
                CircularProgressIndicator(color = ScannerLaserCyan)
            }

            ScanningStageLaserOverlay(
                active = state.isProcessing || state.isCleaningWithAi,
                label = if (state.isCleaningWithAi) {
                    state.aiCleanupStatusText.ifBlank { "YZ parmak, gölge ve kırışıklıkları temizliyor…" }
                } else {
                    "Perspektif ve filtre uygulanıyor…"
                },
                showPerspectiveMesh = true,
                modifier = Modifier.fillMaxSize(0.98f),
                testTag = "enhance_laser_overlay"
            )

            if (showingOriginal) {
                Surface(
                    color = Color.Black.copy(alpha = 0.72f),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 12.dp)
                ) {
                    Text(
                        text = if (compareLocked) "HAM KIRPILMIŞ GÖRÜNTÜ (KİLİTLİ)" else "HAM KIRPILMIŞ GÖRÜNTÜ",
                        style = MaterialTheme.typography.labelSmall,
                        color = ScannerLaserCyan,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            } else if (splitActive) {
                Surface(
                    color = Color.Black.copy(alpha = 0.74f),
                    border = BorderStroke(1.dp, ScannerLaserCyan.copy(alpha = 0.55f)),
                    shape = RoundedCornerShape(999.dp),
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 12.dp)
                        .testTag("enhance_split_compare_badge")
                ) {
                    Text(
                        text = "HAM  ◀  %${(clampSplitCompareRatio(splitRatio) * 100f).roundToInt()}  ▶  ${state.filter.shortLabel.uppercase()}",
                        style = MaterialTheme.typography.labelSmall,
                        color = ScannerLaserCyan,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                    )
                }
            } else if (displayBitmap != null) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(top = 10.dp, start = 6.dp)
                ) {
                    Surface(
                        color = Color.Black.copy(alpha = 0.62f),
                        border = BorderStroke(1.dp, ScannerLaserCyan.copy(alpha = 0.35f)),
                        shape = RoundedCornerShape(999.dp),
                        modifier = Modifier.testTag("enhance_active_preset_badge")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(6.dp)
                                    .clip(RoundedCornerShape(3.dp))
                                    .background(ScannerLaserCyan)
                            )
                            Text(
                                text = activeCustomPreset?.name ?: state.filter.label,
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    val exposureStatus = remember(state.brightness, state.contrast, state.thresholdBias) {
                        evaluateEnhanceExposure(
                            brightness = state.brightness,
                            contrast = state.contrast,
                            thresholdBias = state.thresholdBias
                        )
                    }
                    EnhanceExposureBadge(status = exposureStatus)
                    readabilityReport?.let { report ->
                        val badgeAccent = when (report.grade) {
                            ReadabilityGrade.EXCELLENT,
                            ReadabilityGrade.GOOD -> ScannerLevelGreen
                            ReadabilityGrade.FAIR -> ScannerWarningAmber
                            ReadabilityGrade.POOR -> ScannerWarningAmber
                        }
                        val targetFilter = report.suggestedFilter?.takeIf { it != state.filter }
                        Surface(
                            onClick = { targetFilter?.let(onSelectFilter) },
                            enabled = targetFilter != null && !state.isProcessing && !state.isCleaningWithAi,
                            color = Color.Black.copy(alpha = 0.68f),
                            border = BorderStroke(1.dp, badgeAccent.copy(alpha = 0.55f)),
                            shape = RoundedCornerShape(999.dp),
                            modifier = Modifier
                                .then(if (targetFilter != null) Modifier.minimumInteractiveComponentSize() else Modifier)
                                .testTag("enhance_readability_badge")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .clip(RoundedCornerShape(3.dp))
                                        .background(badgeAccent)
                                )
                                Text(
                                    text = if (targetFilter != null && report.suggestionText != null) {
                                        "Okunabilirlik %${report.scorePercent} • ${report.suggestionText}"
                                    } else {
                                        "Okunabilirlik %${report.scorePercent} • ${report.grade.label}"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                    if (isLowLightDetected) {
                        Surface(
                            onClick = { onSelectFilter(ScanFilter.LOW_LIGHT_ADAPTIVE) },
                            enabled = !state.isProcessing && !state.isCleaningWithAi,
                            color = Color.Black.copy(alpha = 0.72f),
                            border = BorderStroke(1.dp, ScannerLaserCyan.copy(alpha = 0.6f)),
                            shape = RoundedCornerShape(999.dp),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("enhance_low_light_quality_badge")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.NightsStay,
                                    contentDescription = "Düşük ışık kalite uyarısı, dokunarak Gece S/B uygulayın",
                                    tint = ScannerLaserCyan,
                                    modifier = Modifier.size(12.dp)
                                )
                                Text(
                                    text = "Düşük Işık • ${measuredMeanLuma.roundToInt()}/255",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ScannerLaserCyan,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }

                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = 2.dp, end = 2.dp)
                        .minimumInteractiveComponentSize()
                        .testTag("enhance_edit_corners_button")
                ) {
                    Surface(
                        onClick = onBackToCrop,
                        enabled = !state.isProcessing && !state.isCleaningWithAi,
                        color = Color.Black.copy(alpha = 0.62f),
                        border = BorderStroke(1.dp, ScannerLaserCyan.copy(alpha = 0.50f)),
                        shape = RoundedCornerShape(999.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CropFree,
                                contentDescription = "4 köşeyi yeniden ayarla",
                                tint = ScannerLaserCyan,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "4 Köşe",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }

        // Bottom Filter & Controls Panel (or Touch-Up Eraser toolbar when active)
        if (isTouchUpMode) {
            EnhanceTouchUpControlsBar(
                brushRadiusFraction = eraserBrushRadius,
                pureWhiteFill = eraserPureWhite,
                strokeCount = eraserStrokes.size,
                canApply = eraserStrokes.isNotEmpty() && !state.isProcessing && !state.isCleaningWithAi,
                onBrushRadiusChange = { eraserBrushRadius = it },
                onPureWhiteFillChange = { eraserPureWhite = it },
                onUndoStroke = {
                    if (eraserStrokes.isNotEmpty()) {
                        eraserStrokes = eraserStrokes.dropLast(1)
                    }
                },
                onClearStrokes = {
                    eraserStrokes = emptyList()
                    activeEraserPoints = emptyList()
                },
                onCancel = {
                    isTouchUpMode = false
                    eraserStrokes = emptyList()
                    activeEraserPoints = emptyList()
                },
                onApply = {
                    val toApply = eraserStrokes
                    isTouchUpMode = false
                    eraserStrokes = emptyList()
                    activeEraserPoints = emptyList()
                    if (toApply.isNotEmpty()) {
                        onApplyTouchUpEraser(toApply)
                    }
                },
                modifier = Modifier.navigationBarsPadding()
            )
        } else Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(ScannerHudSurface)
                .navigationBarsPadding()
                .padding(top = 10.dp, bottom = 14.dp)
        ) {
            // Optional Brightness/Contrast Sliders & Low-Light Tone Presets
            AnimatedVisibility(visible = showSliders) {
                EnhanceAdjustmentSlidersPanel(
                    state = state,
                    measuredMeanLuma = measuredMeanLuma,
                    isLowLightDetected = isLowLightDetected,
                    onBrightnessChange = onBrightnessChange,
                    onContrastChange = onContrastChange,
                    onThresholdBiasChange = onThresholdBiasChange,
                    onShadowStrengthChange = onShadowStrengthChange,
                    onFineTiltChange = onFineTiltChange,
                    onFineShearChange = onFineShearChange,
                    onToggleShadowClean = onToggleShadowClean,
                    onResetAdjustments = onResetAdjustments,
                    onOpenSavePresetDialog = {
                        presetNameInput = ""
                        showSavePresetDialog = true
                    }
                )
            }

            val showLowLightBanner = lowLightSuggestionsEnabled && isLowLightDetected &&
                state.filter != ScanFilter.LOW_LIGHT_ADAPTIVE &&
                state.filter != ScanFilter.NIGHT_ENHANCE &&
                !state.isProcessing &&
                !state.isCleaningWithAi

            val showAutoRecBanner = !showLowLightBanner &&
                filterRecommendation != null &&
                (state.filter != filterRecommendation.filter ||
                    (filterRecommendation.enableShadowClean && !state.shadowCleanEnabled)) &&
                !state.isProcessing &&
                !state.isCleaningWithAi

            if (showAutoRecBanner) {
                Surface(
                    onClick = {
                        if (state.filter != filterRecommendation.filter) {
                            onSelectFilter(filterRecommendation.filter)
                        }
                        if (filterRecommendation.enableShadowClean && !state.shadowCleanEnabled) {
                            onToggleShadowClean()
                        }
                    },
                    color = ScannerLaserCyan.copy(alpha = 0.13f),
                    border = BorderStroke(1.dp, ScannerLaserCyan.copy(alpha = 0.50f)),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 3.dp)
                        .minimumInteractiveComponentSize()
                        .testTag("enhance_recommended_filter_banner")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = "Önerilen filtreyi uygula",
                            tint = ScannerLaserCyan,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "Önerilen: ${filterRecommendation.filter.shortLabel}" +
                                (if (filterRecommendation.enableShadowClean) " + Gölge" else "") +
                                " • ${filterRecommendation.reasonLabel}",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = "Uygula",
                            style = MaterialTheme.typography.labelSmall,
                            color = ScannerLaserCyan,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            if (showLowLightBanner) {
                Surface(
                    onClick = { onSelectFilter(ScanFilter.LOW_LIGHT_ADAPTIVE) },
                    color = ScannerLaserCyan.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, ScannerLaserCyan.copy(alpha = 0.55f)),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 3.dp)
                        .minimumInteractiveComponentSize()
                        .testTag("enhance_low_light_suggestion_banner")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.NightsStay,
                            contentDescription = "Düşük ışık filtresi önerisi",
                            tint = ScannerLaserCyan,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "Düşük ışık algılandı — Net metin için \"Gece S/B\" adaptif filtresini uygulayın",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // Quick Page Management Strip (reorder, rotate 90°, delete & thumbnail jump)
            if (pendingPages.isNotEmpty()) {
                PendingPagesQuickStrip(
                    pendingPages = pendingPages,
                    activePageIndex = activePageIndex,
                    enabled = !state.isProcessing && !state.isCleaningWithAi && !state.isSaving,
                    showFilterBadge = true,
                    showAiBadge = false,
                    testTagPrefix = "enhance",
                    onSelectPage = onSelectPage,
                    onMovePage = onMovePage,
                    onRotateActivePage = onRotate90,
                    onDeletePage = onDeletePage,
                    onAddPage = onAddPage,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
                Spacer(modifier = Modifier.height(4.dp))
            }

            // Smart Shadow, Finger & Crease Cleanup Strip
            if (state.aiCleanupError != null) {
                Surface(
                    color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.92f),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ErrorOutline,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = state.aiCleanupError,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = onDismissAiCleanupError) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Hatayı kapat",
                                tint = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }

            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item {
                    Surface(
                        onClick = onOneTapLocalFix,
                        enabled = !state.isProcessing && !state.isCleaningWithAi && !state.isSaving && state.rawCroppedBitmap != null,
                        color = ScannerLaserCyan,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("enhance_instant_fix_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoFixHigh,
                                contentDescription = "Tek dokunuşla eğik yazı ve gölge düzelt",
                                tint = OnOpticalTealDark,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Tek Dokunuş Düzelt",
                                style = MaterialTheme.typography.labelMedium,
                                color = OnOpticalTealDark,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
                item {
                    Surface(
                        onClick = {
                            eraserStrokes = emptyList()
                            activeEraserPoints = emptyList()
                            isTouchUpMode = true
                        },
                        enabled = !state.isProcessing && !state.isCleaningWithAi && !state.isSaving && state.rawCroppedBitmap != null,
                        color = ScannerLaserCyan.copy(alpha = 0.16f),
                        border = BorderStroke(1.dp, ScannerLaserCyan.copy(alpha = 0.55f)),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("enhance_touchup_eraser_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoFixOff,
                                contentDescription = "Leke ve parmak rötuş silgisi",
                                tint = ScannerLaserCyan,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Rötuş Silgisi",
                                style = MaterialTheme.typography.labelMedium,
                                color = ScannerLaserCyan,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
                item {
                    Surface(
                        onClick = onRestorePerspectiveSkewGlare,
                        enabled = !state.isCleaningWithAi && !state.isSaving && state.rawCroppedBitmap != null,
                        color = ScannerLaserCyan.copy(alpha = 0.22f),
                        border = BorderStroke(1.2.dp, ScannerLaserCyan.copy(alpha = 0.72f)),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("enhance_ai_restore_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (state.isCleaningWithAi) {
                                CircularProgressIndicator(
                                    color = ScannerLaserCyan,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(15.dp)
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Rounded.Flare,
                                    contentDescription = "Tek dokunuşla perspektif, eğik yazı ve parlama düzelt",
                                    tint = ScannerLaserCyan,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (state.isCleaningWithAi) "Düzeltiliyor…" else "Perspektif, Eğik & Parlama (YZ)",
                                style = MaterialTheme.typography.labelMedium,
                                color = ScannerLaserCyan,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
                item {
                    val active = state.shadowCleanEnabled
                    Surface(
                        onClick = onToggleShadowClean,
                        enabled = !state.isCleaningWithAi && state.rawCroppedBitmap != null,
                        color = if (active) ScannerLaserCyan.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.08f),
                        border = BorderStroke(
                            width = if (active) 1.5.dp else 1.dp,
                            color = if (active) ScannerLaserCyan else Color.White.copy(alpha = 0.22f)
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("enhance_shadow_clean_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CleaningServices,
                                contentDescription = "Gölge ve kırışıklık temizliği",
                                tint = if (active) ScannerLaserCyan else Color.White.copy(alpha = 0.9f),
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            val shadowStrengthPct = (state.shadowStrength.coerceIn(0.25f, 1f) * 100f).roundToInt()
                            Text(
                                text = when {
                                    active && shadowStrengthPct < 98 -> "Gölge • %$shadowStrengthPct ✓"
                                    active -> "Gölge Temizliği ✓"
                                    else -> "Gölge & Kırışık"
                                },
                                style = MaterialTheme.typography.labelMedium,
                                color = if (active) ScannerLaserCyan else Color.White,
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
                            )
                        }
                    }
                }
                item {
                    Surface(
                        onClick = onCleanWithAi,
                        enabled = !state.isCleaningWithAi && !state.isSaving && state.rawCroppedBitmap != null,
                        color = ScannerLaserCyan.copy(alpha = 0.16f),
                        border = BorderStroke(1.dp, ScannerLaserCyan.copy(alpha = 0.55f)),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("enhance_ai_clean_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (state.isCleaningWithAi) {
                                CircularProgressIndicator(
                                    color = ScannerLaserCyan,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(15.dp)
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Rounded.AutoFixHigh,
                                    contentDescription = "Yapay zeka ile parmak ve leke temizle",
                                    tint = ScannerLaserCyan,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (state.isCleaningWithAi) "Temizleniyor…" else "Parmak & Leke Sil (YZ)",
                                style = MaterialTheme.typography.labelMedium,
                                color = ScannerLaserCyan,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
                if (state.canUndoAiCleanup) {
                    item {
                        Surface(
                            onClick = onUndoAiClean,
                            enabled = !state.isCleaningWithAi,
                            color = Color.White.copy(alpha = 0.1f),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.25f)),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("enhance_ai_undo_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Restore,
                                    contentDescription = "YZ temizliğini geri al",
                                    tint = Color.White,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(5.dp))
                                Text(
                                    text = "Geri Al",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color.White
                                )
                            }
                        }
                    }
                }
            }

            EnhanceFilterCategoryChips(
                selectedCategory = selectedFilterCategory,
                onSelectCategory = { selectedFilterCategory = it }
            )

            EnhanceFilterThumbnailStrip(
                displayedFilters = displayedFilters,
                selectedFilter = state.filter,
                filterThumbnails = filterThumbnails,
                pageCount = pendingPages.size,
                applyAllEnabled = !state.isProcessing && !state.isCleaningWithAi && !state.isSaving,
                onSelectFilter = onSelectFilter,
                onApplySettingsToAll = onApplySettingsToAll
            )

            EnhanceCustomPresetsRow(
                customPresets = customPresets,
                activeCustomPreset = activeCustomPreset,
                saveEnabled = !state.isSaving && state.rawCroppedBitmap != null,
                onOpenSaveDialog = {
                    presetNameInput = ""
                    showSavePresetDialog = true
                },
                onApplyCustomPreset = onApplyCustomPreset,
                onDeleteCustomPreset = onDeleteCustomPreset
            )

            Spacer(modifier = Modifier.height(8.dp))

            if (allowDestinationEditing && !state.isSaving && (onSaveAndOcr != null || onSaveAndSharePdf != null)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (onSaveAndOcr != null) {
                        OutlinedButton(
                            onClick = onSaveAndOcr,
                            enabled = state.rawCroppedBitmap != null,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.25f)),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("enhance_save_and_ocr_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DocumentScanner,
                                contentDescription = "Kaydet ve OCR çalıştır",
                                tint = ScannerLaserCyan,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Kaydet & OCR",
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White,
                                maxLines = 1
                            )
                        }
                    }
                    if (onSaveAndSharePdf != null) {
                        OutlinedButton(
                            onClick = onSaveAndSharePdf,
                            enabled = state.rawCroppedBitmap != null,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.25f)),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("enhance_save_and_pdf_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PictureAsPdf,
                                contentDescription = "Kaydet ve PDF paylaş",
                                tint = ScannerLaserCyan,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Kaydet & PDF",
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            // Action Row: Crop | Rotate | Tune | Save
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onBackToCrop,
                    modifier = Modifier.testTag("enhance_recrop_button")
                ) {
                    Icon(Icons.Rounded.Crop, contentDescription = "Yeniden kırp", tint = Color.White)
                }
                IconButton(
                    onClick = onRotate90,
                    modifier = Modifier.testTag("enhance_rotate_button")
                ) {
                    Icon(Icons.AutoMirrored.Rounded.RotateRight, contentDescription = "Döndür", tint = Color.White)
                }
                if (pendingPages.size > 1) {
                    Surface(
                        onClick = onRotateAllPages,
                        shape = RoundedCornerShape(10.dp),
                        color = Color.White.copy(alpha = 0.12f),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.25f)),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("enhance_rotate_all_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.RotateRight,
                                contentDescription = "Tüm sayfaları 90° döndür",
                                tint = ScannerLaserCyan,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "Tümü 90°",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1
                            )
                        }
                    }
                }
                IconButton(
                    onClick = { showSliders = !showSliders },
                    modifier = Modifier.testTag("enhance_tune_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Tune,
                        contentDescription = "Ayarla",
                        tint = if (showSliders) ScannerLaserCyan else Color.White
                    )
                }

                Spacer(modifier = Modifier.width(4.dp))

                Button(
                    onClick = onSave,
                    enabled = !state.isSaving && state.rawCroppedBitmap != null,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ScannerLaserCyan,
                        contentColor = OnOpticalTealDark
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .testTag("enhance_save_button")
                ) {
                    if (state.isSaving) {
                        CircularProgressIndicator(
                            color = OnOpticalTealDark,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Kaydediliyor…", style = MaterialTheme.typography.labelLarge)
                    } else {
                        Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (batchCount > 1) "Tümünü Kaydet ($batchCount)" else stringResource(R.string.enhance_save),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }

    if (showTitleDialog) {
        EnhanceSaveMetadataDialog(
            initialTitle = state.documentTitle,
            category = state.documentCategory,
            targetFolderId = state.targetFolderId,
            hasExplicitFolderSelection = state.hasExplicitFolderSelection,
            targetStatus = state.targetStatus,
            tags = state.tags,
            folders = folders,
            isSuggestingMetadata = state.isSuggestingMetadata,
            canSuggestMetadata = state.rawCroppedBitmap != null,
            allowDestinationEditing = allowDestinationEditing,
            classificationLabel = state.classificationLabel,
            classificationConfidence = state.classificationConfidence,
            classificationRationale = state.classificationRationale,
            onSuggestMetadata = onSuggestMetadata,
            onTitleConfirm = onTitleChange,
            onCategoryChange = onCategoryChange,
            onFolderSelect = onFolderChange,
            onStatusChange = onStatusChange,
            onTagsChange = onTagsChange,
            onCreateFolder = onCreateFolder,
            onDismiss = { showTitleDialog = false }
        )
    }

    if (showSavePresetDialog) {
        EnhanceSaveCustomPresetDialog(
            state = state,
            presetNameInput = presetNameInput,
            onPresetNameChange = { presetNameInput = it },
            onConfirmSave = { trimmed ->
                onSaveCustomPreset(trimmed)
                showSavePresetDialog = false
            },
            onDismiss = { showSavePresetDialog = false }
        )
    }
}
