package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Redo
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Draw
import androidx.compose.material.icons.rounded.LibraryAdd
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.PrivacyTip
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SaveAlt
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.scanner.DetectedPiiItem
import com.example.scanner.PiiCategory
import com.example.scanner.RedactionStyle
import com.example.viewmodel.SmartRedactionUiState
import java.io.File
import kotlin.math.abs
import kotlin.math.max
import androidx.compose.ui.platform.LocalContext
import com.example.core.safeLaunchActivityResult
import kotlin.math.min

private enum class RedactionListFilter(val label: String) {
    ALL("Tümü"),
    IDENTITY("Kimlik"),
    FINANCE("Finans"),
    CONTACT("İletişim"),
    MANUAL("Manuel")
}

private fun PiiCategory.matchesFilter(filter: RedactionListFilter, isManual: Boolean): Boolean =
    when (filter) {
        RedactionListFilter.ALL -> true
        RedactionListFilter.IDENTITY -> this == PiiCategory.TC_KIMLIK || this == PiiCategory.BIRTH_DATE || this == PiiCategory.PERSON_NAME || this == PiiCategory.LICENSE_PLATE
        RedactionListFilter.FINANCE -> this == PiiCategory.IBAN || this == PiiCategory.CARD_NO || this == PiiCategory.TAX_NO
        RedactionListFilter.CONTACT -> this == PiiCategory.PHONE || this == PiiCategory.EMAIL || this == PiiCategory.ADDRESS
        RedactionListFilter.MANUAL -> isManual
    }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SmartRedactionScreen(
    state: SmartRedactionUiState,
    onBack: () -> Unit,
    onSelectGalleryImage: (Uri) -> Unit,
    onScanSensitiveInfo: () -> Unit,
    onToggleItem: (String) -> Unit,
    onDeleteItem: (String) -> Unit = {},
    onToggleSelectAll: () -> Unit,
    onStyleChange: (RedactionStyle) -> Unit,
    onDrawModeChange: (Boolean) -> Unit = {},
    onAddManualBox: (Float, Float, Float, Float) -> Unit = { _, _, _, _ -> },
    onUndo: () -> Unit = {},
    onRedo: () -> Unit = {},
    onClearManualBoxes: () -> Unit = {},
    onSaveAsNewDocument: () -> Unit,
    onSaveToGallery: () -> Unit,
    onSharePng: () -> Unit,
    onSharePdf: () -> Unit,
    onSavePdfToUri: (Uri) -> Unit = {}
) {
    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) onSelectGalleryImage(uri)
    }

    val pdfSaveLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri ->
        if (uri != null) onSavePdfToUri(uri)
    }

    var showOriginalPreview by remember { mutableStateOf(false) }
    var activeFilter by remember { mutableStateOf(RedactionListFilter.ALL) }
    var dragStart by remember { mutableStateOf<Offset?>(null) }
    var dragCurrent by remember { mutableStateOf<Offset?>(null) }

    BackHandler { onBack() }

    val context = LocalContext.current

    val selectedCount = state.items.count { it.isSelected }
    val manualCount = state.items.count { it.isManual }
    val allSelected = state.items.isNotEmpty() && selectedCount == state.items.size
    val displayImagePath = if (showOriginalPreview || state.redactedPreviewPath.isNullOrBlank()) {
        state.sourceImagePath
    } else {
        state.redactedPreviewPath
    }
    val filteredItems = remember(state.items, activeFilter) {
        state.items.filter { it.category.matchesFilter(activeFilter, it.isManual) }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "Akıllı Sansürleme & Gizlilik",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = state.documentTitle.ifBlank { "T.C., IBAN, adres, plaka, imza • Kalıcı PDF" },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("smart_redact_back_button")
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Geri")
                    }
                },
                actions = {
                    if (!state.sourceImagePath.isNullOrBlank()) {
                        IconButton(
                            onClick = { showOriginalPreview = !showOriginalPreview },
                            modifier = Modifier.testTag("smart_redact_toggle_original")
                        ) {
                            Icon(
                                imageVector = if (showOriginalPreview) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff,
                                contentDescription = if (showOriginalPreview) "Sansürlü Önizlemeye Dön" else "Orijinali Göster"
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
            )
        },
        bottomBar = {
            if (!state.sourceImagePath.isNullOrBlank() && selectedCount > 0) {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shadowElevation = 6.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Lock,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = "Kalıcı piksel sansür • Altındaki veri ve üstveri (EXIF) tamamen silinir",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = {
                                    val baseName = state.documentTitle
                                        .ifBlank { "Belge" }
                                        .replace(Regex("[^a-zA-Z0-9çğıöşüÇĞİÖŞÜ_-]"), "_")
                                        .take(36)
                                    safeLaunchActivityResult(
                                        context = context,
                                        launcher = pdfSaveLauncher,
                                        input = "${baseName}_Kalici_Sansurlu.pdf",
                                        source = "Sansürlü PDF Kaydet"
                                    )
                                },
                                enabled = !state.isExporting && !state.isScanning,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("smart_redact_save_pdf_button")
                            ) {
                                Icon(Icons.Rounded.SaveAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("PDF Kaydet", maxLines = 1)
                            }
                            OutlinedButton(
                                onClick = onSharePdf,
                                enabled = !state.isExporting && !state.isScanning,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("smart_redact_share_pdf_button")
                            ) {
                                Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("PDF Paylaş", maxLines = 1)
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = onSaveAsNewDocument,
                                enabled = !state.isExporting && !state.isScanning,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("smart_redact_save_doc_button")
                            ) {
                                Icon(Icons.Rounded.LibraryAdd, contentDescription = null, modifier = Modifier.size(17.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Arşive", maxLines = 1)
                            }
                            OutlinedButton(
                                onClick = onSaveToGallery,
                                enabled = !state.isExporting && !state.isScanning,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("smart_redact_save_gallery_button")
                            ) {
                                Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, modifier = Modifier.size(17.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Galeri", maxLines = 1)
                            }
                            OutlinedButton(
                                onClick = onSharePng,
                                enabled = !state.isExporting && !state.isScanning,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("smart_redact_share_png_button")
                            ) {
                                Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(17.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("PNG", maxLines = 1)
                            }
                        }
                    }
                }
            }
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                userScrollEnabled = !state.isManualDrawMode,
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 680.dp),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                safeLaunchActivityResult(
                                    context = context,
                                    launcher = galleryLauncher,
                                    input = PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                                    source = "Sansürleme Görsel Seç"
                                )
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("smart_redact_pick_gallery_button")
                        ) {
                            Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (state.sourceImagePath == null) "Görsel Seç" else "Başka Görsel", maxLines = 1)
                        }

                        Button(
                            onClick = onScanSensitiveInfo,
                            enabled = !state.sourceImagePath.isNullOrBlank() && !state.isScanning,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1.25f)
                                .height(48.dp)
                                .testTag("smart_redact_scan_button")
                        ) {
                            if (state.isScanning) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp,
                                    color = MaterialTheme.colorScheme.onPrimary
                                )
                            } else {
                                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                            }
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (state.isScanning) "Taranıyor…" else "YZ Hassas Veri Bul", maxLines = 1)
                        }
                    }
                }

                if (displayImagePath != null) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(
                                width = if (state.isManualDrawMode) 1.5.dp else 1.dp,
                                color = if (state.isManualDrawMode) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                // Interaction Mode + Undo/Redo toolbar
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        FilterChip(
                                            selected = !state.isManualDrawMode,
                                            onClick = { onDrawModeChange(false) },
                                            leadingIcon = {
                                                Icon(
                                                    imageVector = Icons.Rounded.TouchApp,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            },
                                            label = { Text("Kaydır / Seç", maxLines = 1) },
                                            modifier = Modifier.testTag("smart_redact_mode_browse")
                                        )
                                        FilterChip(
                                            selected = state.isManualDrawMode,
                                            onClick = { onDrawModeChange(true) },
                                            leadingIcon = {
                                                Icon(
                                                    imageVector = Icons.Rounded.Draw,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            },
                                            label = { Text("Kutu Çiz", maxLines = 1) },
                                            modifier = Modifier.testTag("smart_redact_mode_draw")
                                        )
                                    }

                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        IconButton(
                                            onClick = onUndo,
                                            enabled = state.undoStack.isNotEmpty(),
                                            modifier = Modifier.testTag("smart_redact_undo_button")
                                        ) {
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Rounded.Undo,
                                                contentDescription = "Geri Al"
                                            )
                                        }
                                        IconButton(
                                            onClick = onRedo,
                                            enabled = state.redoStack.isNotEmpty(),
                                            modifier = Modifier.testTag("smart_redact_redo_button")
                                        ) {
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Rounded.Redo,
                                                contentDescription = "İleri Al"
                                            )
                                        }
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = when {
                                            state.isManualDrawMode -> "Parmakla sürükleyip sansür kutusu çizin"
                                            showOriginalPreview -> "Orijinal Belge ($selectedCount kutu)"
                                            else -> "Sansürlü Önizleme ($selectedCount alan)"
                                        },
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = when {
                                            state.isManualDrawMode -> MaterialTheme.colorScheme.primary
                                            showOriginalPreview -> MaterialTheme.colorScheme.error
                                            else -> MaterialTheme.colorScheme.onSurface
                                        },
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    TextButton(
                                        onClick = { showOriginalPreview = !showOriginalPreview },
                                        modifier = Modifier.testTag("smart_redact_preview_switch_text")
                                    ) {
                                        Text(if (showOriginalPreview) "Sansürlü" else "Orijinal")
                                    }
                                }

                                BoxWithConstraints(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .aspectRatio(state.sourceAspectRatio.coerceIn(0.55f, 1.5f))
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(Color.Black.copy(alpha = 0.05f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    val containerW = constraints.maxWidth.toFloat().coerceAtLeast(1f)
                                    val containerH = constraints.maxHeight.toFloat().coerceAtLeast(1f)
                                    val imgRatio = state.sourceAspectRatio.coerceIn(0.35f, 3.0f)
                                    val containerRatio = containerW / containerH
                                    val drawW = if (imgRatio > containerRatio) containerW else containerH * imgRatio
                                    val drawH = if (imgRatio > containerRatio) containerW / imgRatio else containerH
                                    val offsetX = (containerW - drawW) / 2f
                                    val offsetY = (containerH - drawH) / 2f

                                    val overlayModifier = if (state.isManualDrawMode) {
                                        Modifier
                                            .fillMaxSize()
                                            .pointerInput(drawW, drawH, offsetX, offsetY) {
                                                detectDragGestures(
                                                    onDragStart = { start ->
                                                        dragStart = start
                                                        dragCurrent = start
                                                    },
                                                    onDrag = { change, _ ->
                                                        change.consume()
                                                        dragCurrent = change.position
                                                    },
                                                    onDragEnd = {
                                                        val s = dragStart
                                                        val e = dragCurrent
                                                        if (s != null && e != null) {
                                                            val dx = abs(e.x - s.x)
                                                            val dy = abs(e.y - s.y)
                                                            if (dx >= 18f && dy >= 12f) {
                                                                val nl = ((min(s.x, e.x) - offsetX) / drawW).coerceIn(0f, 1f)
                                                                val nt = ((min(s.y, e.y) - offsetY) / drawH).coerceIn(0f, 1f)
                                                                val nr = ((max(s.x, e.x) - offsetX) / drawW).coerceIn(0f, 1f)
                                                                val nb = ((max(s.y, e.y) - offsetY) / drawH).coerceIn(0f, 1f)
                                                                if (nr - nl >= 0.02f && nb - nt >= 0.015f) {
                                                                    onAddManualBox(nl, nt, nr, nb)
                                                                }
                                                            }
                                                        }
                                                        dragStart = null
                                                        dragCurrent = null
                                                    },
                                                    onDragCancel = {
                                                        dragStart = null
                                                        dragCurrent = null
                                                    }
                                                )
                                            }
                                            .testTag("smart_redact_draw_canvas")
                                    } else {
                                        Modifier.fillMaxSize()
                                    }

                                    AsyncImage(
                                        model = File(displayImagePath),
                                        contentDescription = "Belge önizlemesi",
                                        contentScale = ContentScale.Fit,
                                        modifier = Modifier.fillMaxSize()
                                    )

                                    val boxStrokeColor = MaterialTheme.colorScheme.primary
                                    val manualStrokeColor = MaterialTheme.colorScheme.error

                                    Canvas(modifier = overlayModifier) {
                                        if (state.isManualDrawMode || showOriginalPreview) {
                                            val dash = PathEffect.dashPathEffect(floatArrayOf(10f, 6f), 0f)
                                            state.items.filter { it.isSelected }.forEach { item ->
                                                val l = offsetX + item.left * drawW
                                                val t = offsetY + item.top * drawH
                                                val rw = (item.right - item.left) * drawW
                                                val rh = (item.bottom - item.top) * drawH
                                                drawRect(
                                                    color = if (item.isManual) manualStrokeColor else boxStrokeColor,
                                                    topLeft = Offset(l, t),
                                                    size = Size(rw, rh),
                                                    style = Stroke(width = 2.5f, pathEffect = dash)
                                                )
                                            }
                                        }
                                        val s = dragStart
                                        val e = dragCurrent
                                        if (s != null && e != null) {
                                            val l = min(s.x, e.x)
                                            val t = min(s.y, e.y)
                                            val rw = abs(e.x - s.x)
                                            val rh = abs(e.y - s.y)
                                            drawRect(
                                                color = manualStrokeColor.copy(alpha = 0.28f),
                                                topLeft = Offset(l, t),
                                                size = Size(rw, rh)
                                            )
                                            drawRect(
                                                color = manualStrokeColor,
                                                topLeft = Offset(l, t),
                                                size = Size(rw, rh),
                                                style = Stroke(width = 4f)
                                            )
                                        }
                                    }
                                }

                                if (manualCount > 0) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "$manualCount manuel sansür kutusu eklendi",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        TextButton(
                                            onClick = onClearManualBoxes,
                                            modifier = Modifier.testTag("smart_redact_clear_manual_button")
                                        ) {
                                            Text("Manuelleri Temizle", color = MaterialTheme.colorScheme.error)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "Sansürleme Stili",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold
                            )
                            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                                RedactionStyle.entries.forEachIndexed { idx, style ->
                                    SegmentedButton(
                                        selected = state.style == style,
                                        onClick = { onStyleChange(style) },
                                        shape = SegmentedButtonDefaults.itemShape(
                                            index = idx,
                                            count = RedactionStyle.entries.size
                                        ),
                                        modifier = Modifier.testTag("smart_redact_style_${style.key.lowercase()}")
                                    ) {
                                        Text(style.label, fontWeight = FontWeight.SemiBold, maxLines = 1)
                                    }
                                }
                            }
                        }
                    }
                } else {
                    item {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.PrivacyTip,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(40.dp)
                                )
                                Text(
                                    text = "Paylaşmadan Önce Gizli Bilgileri Kalıcı Gizleyin",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Yapay zeka T.C. Kimlik, IBAN, kart no, araç plakası, doğum tarihi, ad soyad, telefon, adres ve imzaları bulur. İsterseniz parmağınızla kutu çizip geri döndürülemez PDF olarak kaydedebilirsiniz.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                if (!state.errorMessage.isNullOrBlank()) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.errorContainer,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("smart_redact_error_banner")
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = state.errorMessage,
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                    style = MaterialTheme.typography.bodySmall
                                )
                                if (!state.sourceImagePath.isNullOrBlank()) {
                                    OutlinedButton(
                                        onClick = onScanSensitiveInfo,
                                        enabled = !state.isScanning,
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .testTag("smart_redact_retry_button")
                                    ) {
                                        Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Tekrar Tara")
                                    }
                                }
                            }
                        }
                    }
                }

                if (state.items.isNotEmpty()) {
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (selectedCount > 0) {
                                    MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.65f)
                                } else {
                                    MaterialTheme.colorScheme.surfaceContainerLow
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("smart_redact_summary_banner")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.WarningAmber,
                                        contentDescription = null,
                                        tint = if (selectedCount > 0) {
                                            MaterialTheme.colorScheme.onTertiaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = if (selectedCount > 0) {
                                            "$selectedCount/${state.items.size} alan seçili. Dışa aktarmada seçili alanlar kalıcı olarak gizlenir."
                                        } else {
                                            "Henüz sansürlenecek alan seçilmedi. Kalıcı gizleme için listeden alan işaretleyin."
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (selectedCount > 0) {
                                            MaterialTheme.colorScheme.onTertiaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        }
                                    )
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Hassas Alanlar (${state.items.size})",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                TextButton(
                                    onClick = onToggleSelectAll,
                                    modifier = Modifier.testTag("smart_redact_select_all")
                                ) {
                                    Text(if (allSelected) "Tümünü Kaldır" else "Tümünü Seç")
                                }
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                RedactionListFilter.entries.forEach { filter ->
                                    val count = state.items.count { it.category.matchesFilter(filter, it.isManual) }
                                    if (filter == RedactionListFilter.ALL || count > 0) {
                                        FilterChip(
                                            selected = activeFilter == filter,
                                            onClick = { activeFilter = filter },
                                            label = { Text("${filter.label} ($count)", maxLines = 1) },
                                            modifier = Modifier.testTag("smart_redact_filter_${filter.name.lowercase()}")
                                        )
                                    }
                                }
                            }
                        }
                    }

                    itemsIndexed(filteredItems, key = { _, it -> it.id }) { index, item ->
                        RedactionItemRow(
                            item = item,
                            index = index,
                            onToggle = { onToggleItem(item.id) },
                            onDelete = { onDeleteItem(item.id) }
                        )
                    }
                } else if (state.hasScannedOnce && !state.isScanning && state.errorMessage.isNullOrBlank()) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Otomatik hassas veri bulunamadı. Üstteki \"Kutu Çiz\" moduna geçip gizlemek istediğiniz alanı parmağınızla seçebilirsiniz.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(14.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RedactionItemRow(
    item: DetectedPiiItem,
    index: Int,
    onToggle: () -> Unit,
    onDelete: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (item.isSelected) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
        } else {
            MaterialTheme.colorScheme.surface
        },
        border = BorderStroke(
            1.dp,
            if (item.isSelected) {
                if (item.isManual) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.outlineVariant
            }
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable { onToggle() }
            .testTag("smart_redact_item_${item.category.key.lowercase()}_$index")
    ) {
        Row(
            modifier = Modifier.padding(start = 12.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = if (item.isSelected) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                contentDescription = if (item.isSelected) "Seçili" else "Seçili değil",
                tint = if (item.isSelected) {
                    if (item.isManual) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.outline
                }
            )
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = if (item.isManual) "Manuel Sansür" else item.category.label,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                    if (item.isManual) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = MaterialTheme.colorScheme.errorContainer
                        ) {
                            Text(
                                text = "Elle",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                            )
                        }
                    }
                }
                Text(
                    text = item.maskedPreview,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Checkbox(
                checked = item.isSelected,
                onCheckedChange = { onToggle() }
            )
            IconButton(
                onClick = onDelete,
                modifier = Modifier.testTag("smart_redact_delete_item_$index")
            ) {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = "Alanı Kaldır",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
