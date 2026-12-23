package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.RotateRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Compare
import androidx.compose.material.icons.rounded.Crop
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Flare
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Tag
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.InputChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.scanner.DocumentCategory
import com.example.scanner.PendingScanPage
import com.example.scanner.ScanFilter
import com.example.ui.components.PendingPagesQuickStrip
import com.example.ui.theme.ScannerHudSurface
import com.example.ui.theme.ScannerLaserCyan
import com.example.viewmodel.EnhanceEditorState
import java.io.File

@OptIn(ExperimentalLayoutApi::class)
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
    onBrightnessChange: (Float) -> Unit,
    onContrastChange: (Float) -> Unit,
    onResetAdjustments: () -> Unit,
    onRotate90: () -> Unit,
    onTitleChange: (String) -> Unit,
    onCategoryChange: (DocumentCategory) -> Unit,
    onTagsChange: (List<String>) -> Unit = {},
    onSuggestMetadata: () -> Unit = {},
    onToggleShadowClean: () -> Unit = {},
    onOneTapLocalFix: () -> Unit = {},
    onCleanWithAi: () -> Unit = {},
    onRestorePerspectiveSkewGlare: () -> Unit = {},
    onUndoAiClean: () -> Unit = {},
    onDismissAiCleanupError: () -> Unit = {},
    onBackToCrop: () -> Unit,
    onSave: () -> Unit
) {
    BackHandler { onBackToCrop() }

    var showSliders by remember { mutableStateOf(false) }
    var isComparingOriginal by remember { mutableStateOf(false) }
    var showTitleDialog by remember { mutableStateOf(false) }

    val displayBitmap = if (isComparingOriginal) state.rawCroppedBitmap else (state.previewBitmap ?: state.rawCroppedBitmap)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0A0F1A))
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
                modifier = Modifier
                    .weight(1f)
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
                    .testTag("enhance_ai_metadata_button")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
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

            // Hold-to-Compare button
            Surface(
                color = if (isComparingOriginal) ScannerLaserCyan.copy(alpha = 0.25f) else ScannerHudSurface,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .padding(end = 4.dp)
                    .pointerInput(Unit) {
                        detectTapGestures(
                            onPress = {
                                isComparingOriginal = true
                                tryAwaitRelease()
                                isComparingOriginal = false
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
                        contentDescription = "Karşılaştır",
                        tint = if (isComparingOriginal) ScannerLaserCyan else Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        if (state.tags.isNotEmpty() || state.isSuggestingMetadata) {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                if (state.isSuggestingMetadata) {
                    item {
                        Text(
                            text = "YZ başlık ve etiket hazırlıyor…",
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
                        shape = RoundedCornerShape(999.dp)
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

        // Document Preview Stage
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 10.dp),
            contentAlignment = Alignment.Center
        ) {
            if (displayBitmap != null) {
                val imageBmp = remember(displayBitmap) { displayBitmap.asImageBitmap() }
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    shadowElevation = 10.dp,
                    color = Color.White
                ) {
                    Image(
                        bitmap = imageBmp,
                        contentDescription = "Düzeltilmiş belge önizleme",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxSize(0.98f)
                    )
                }
            } else {
                CircularProgressIndicator(color = ScannerLaserCyan)
            }

            if (state.isProcessing || state.isCleaningWithAi) {
                Surface(
                    color = ScannerHudSurface,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, ScannerLaserCyan.copy(alpha = 0.4f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CircularProgressIndicator(
                            color = ScannerLaserCyan,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = if (state.isCleaningWithAi) {
                                state.aiCleanupStatusText.ifBlank { "YZ parmak, gölge ve kırışıklıkları temizliyor…" }
                            } else {
                                "Filtre uygulanıyor…"
                            },
                            color = Color.White,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }

            if (isComparingOriginal) {
                Surface(
                    color = Color.Black.copy(alpha = 0.72f),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 12.dp)
                ) {
                    Text(
                        text = "HAM KIRPILMIŞ GÖRÜNTÜ",
                        style = MaterialTheme.typography.labelSmall,
                        color = ScannerLaserCyan,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }
        }

        // Bottom Filter & Controls Panel
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(ScannerHudSurface)
                .navigationBarsPadding()
                .padding(top = 10.dp, bottom = 14.dp)
        ) {
            // Optional Brightness/Contrast Sliders
            AnimatedVisibility(visible = showSliders) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 4.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.enhance_brightness),
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.85f)
                        )
                        TextButton(onClick = onResetAdjustments) {
                            Text("Sıfırla", color = ScannerLaserCyan, style = MaterialTheme.typography.labelSmall)
                        }
                    }
                    Slider(
                        value = state.brightness,
                        onValueChange = onBrightnessChange,
                        valueRange = -0.35f..0.35f,
                        colors = SliderDefaults.colors(
                            thumbColor = ScannerLaserCyan,
                            activeTrackColor = ScannerLaserCyan
                        )
                    )
                    Text(
                        text = stringResource(R.string.enhance_contrast),
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.85f)
                    )
                    Slider(
                        value = state.contrast,
                        onValueChange = onContrastChange,
                        valueRange = 0.65f..1.55f,
                        colors = SliderDefaults.colors(
                            thumbColor = ScannerLaserCyan,
                            activeTrackColor = ScannerLaserCyan
                        )
                    )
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
                                tint = Color(0xFF042F2E),
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Tek Dokunuş Düzelt",
                                style = MaterialTheme.typography.labelMedium,
                                color = Color(0xFF042F2E),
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
                            Text(
                                text = if (active) "Gölge Temizliği ✓" else "Gölge & Kırışık",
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

            // Filter Selector Strip + One-Tap Apply-to-All for multi-page scans
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                LazyRow(
                    contentPadding = PaddingValues(
                        start = 16.dp,
                        end = if (pendingPages.size > 1) 8.dp else 16.dp,
                        top = 6.dp,
                        bottom = 6.dp
                    ),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    items(ScanFilter.entries) { filter ->
                        val selected = filter == state.filter
                        Surface(
                            onClick = { onSelectFilter(filter) },
                            color = if (selected) ScannerLaserCyan.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.08f),
                            border = BorderStroke(
                                width = if (selected) 1.5.dp else 1.dp,
                                color = if (selected) ScannerLaserCyan else Color.White.copy(alpha = 0.16f)
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.testTag("filter_chip_${filter.name.lowercase()}")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (filter == ScanFilter.AUTO) {
                                    Icon(
                                        imageVector = Icons.Rounded.AutoAwesome,
                                        contentDescription = null,
                                        tint = if (selected) ScannerLaserCyan else Color.White.copy(alpha = 0.8f),
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                }
                                Text(
                                    text = filter.shortLabel,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (selected) ScannerLaserCyan else Color.White,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                )
                            }
                        }
                    }
                }
                if (pendingPages.size > 1) {
                    Surface(
                        onClick = onApplySettingsToAll,
                        enabled = !state.isProcessing && !state.isCleaningWithAi && !state.isSaving,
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
                                text = "Tümü (${pendingPages.size})",
                                style = MaterialTheme.typography.labelMedium,
                                color = ScannerLaserCyan,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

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
                        contentColor = Color(0xFF042F2E)
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .testTag("enhance_save_button")
                ) {
                    if (state.isSaving) {
                        CircularProgressIndicator(
                            color = Color(0xFF042F2E),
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
        var tempTitle by remember(state.documentTitle) { mutableStateOf(state.documentTitle) }
        var newTagText by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showTitleDialog = false },
            title = { Text("Belge Bilgileri") },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedButton(
                        onClick = onSuggestMetadata,
                        enabled = !state.isSuggestingMetadata && state.rawCroppedBitmap != null,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("enhance_dialog_ai_suggest")
                    ) {
                        if (state.isSuggestingMetadata) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("YZ analiz ediyor…")
                        } else {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("YZ ile Otomatik Doldur")
                        }
                    }

                    OutlinedTextField(
                        value = tempTitle,
                        onValueChange = { tempTitle = it },
                        label = { Text("Belge Adı") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Text("Kategori", style = MaterialTheme.typography.labelMedium)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(DocumentCategory.selectableCategories) { cat ->
                            FilterChip(
                                selected = cat == state.documentCategory,
                                onClick = { onCategoryChange(cat) },
                                label = { Text(cat.label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer
                                )
                            )
                        }
                    }

                    Text("Etiketler", style = MaterialTheme.typography.labelMedium)
                    if (state.tags.isNotEmpty()) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            state.tags.forEach { tag ->
                                InputChip(
                                    selected = true,
                                    onClick = { onTagsChange(state.tags.filterNot { it == tag }) },
                                    label = { Text("#$tag") },
                                    trailingIcon = {
                                        Icon(
                                            imageVector = Icons.Rounded.Close,
                                            contentDescription = "$tag etiketini kaldır",
                                            modifier = Modifier.size(16.dp)
                                        )
                                    },
                                    colors = InputChipDefaults.inputChipColors(
                                        selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer
                                    )
                                )
                            }
                        }
                    } else {
                        Text(
                            text = "Henüz etiket yok. İsterseniz ekleyin veya YZ Öner'i kullanın.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = newTagText,
                            onValueChange = { newTagText = it },
                            label = { Text("Yeni etiket") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(
                            onClick = {
                                val cleaned = newTagText.trim().replace(",", "")
                                if (cleaned.isNotEmpty()) {
                                    onTagsChange((state.tags + cleaned).distinct())
                                    newTagText = ""
                                }
                            },
                            enabled = newTagText.trim().isNotEmpty(),
                            modifier = Modifier.testTag("enhance_add_tag_button")
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = "Etiket ekle")
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onTitleChange(tempTitle.trim())
                        showTitleDialog = false
                    }
                ) {
                    Text(stringResource(R.string.confirm))
                }
            },
            dismissButton = {
                TextButton(onClick = { showTitleDialog = false }) {
                    Text(stringResource(R.string.cancel))
                }
            }
        )
    }
}
