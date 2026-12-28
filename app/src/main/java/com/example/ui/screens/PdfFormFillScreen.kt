package com.example.ui.screens

import android.net.Uri
import android.text.format.Formatter
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckBox
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.SaveAlt
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.core.safeLaunchActivityResult
import com.example.scanner.PdfFormAnnotation
import com.example.scanner.PdfFormElementType
import com.example.scanner.PdfFormInkColor
import com.example.scanner.PdfFormSizePreset
import com.example.scanner.PdfFormStampPreset
import com.example.viewmodel.PdfFormFillUiState
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun PdfFormFillScreen(
    state: PdfFormFillUiState,
    onBack: () -> Unit,
    onPickPdfUri: (Uri) -> Unit,
    onSelectPage: (Int) -> Unit,
    onSelectTool: (PdfFormElementType) -> Unit,
    onDraftTextChange: (String) -> Unit,
    onSelectInkColor: (PdfFormInkColor) -> Unit,
    onSelectSizePreset: (PdfFormSizePreset) -> Unit,
    onTapCanvas: (Float, Float) -> Unit,
    onSelectAnnotation: (String?) -> Unit,
    onMoveAnnotation: (String, Float, Float) -> Unit,
    onUpdateSelectedText: (String) -> Unit,
    onDeleteAnnotation: (String) -> Unit,
    onUndoPage: () -> Unit,
    onClearPage: () -> Unit,
    onExportAndShare: () -> Unit,
    onSaveToUri: (Uri) -> Unit
) {
    BackHandler { onBack() }

    val context = LocalContext.current
    val accent = MaterialTheme.colorScheme.primary
    val pageAnnotations = remember(state.annotations, state.currentPageIndex) {
        state.annotations.filter { it.pageIndex == state.currentPageIndex }
    }
    val selectedAnnotation = remember(state.annotations, state.selectedAnnotationId) {
        state.annotations.firstOrNull { it.id == state.selectedAnnotationId }
    }

    val openPdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) onPickPdfUri(uri)
    }

    val savePdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri ->
        if (uri != null) onSaveToUri(uri)
    }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface),
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("pdf_form_fill_back_button")
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Geri")
                    }
                },
                title = {
                    Column {
                        Text(
                            text = "PDF Form Doldur & Damga",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Metin, tik ✓, tarih ve damga yerleştirin",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                },
                actions = {
                    if (pageAnnotations.isNotEmpty()) {
                        IconButton(
                            onClick = onUndoPage,
                            modifier = Modifier.testTag("pdf_form_fill_undo_button")
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.Undo, contentDescription = "Son öğeyi geri al")
                        }
                    }
                    IconButton(
                        onClick = {
                            safeLaunchActivityResult(
                                context = context,
                                launcher = openPdfLauncher,
                                input = arrayOf("application/pdf"),
                                source = "PDF Form Seçimi",
                                fallbackMessage = "PDF seçici açılamadı."
                            )
                        },
                        modifier = Modifier.testTag("pdf_form_fill_pick_action")
                    ) {
                        Icon(Icons.Rounded.FolderOpen, contentDescription = "PDF Seç")
                    }
                }
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(accent.copy(alpha = 0.14f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Rounded.EditNote, contentDescription = null, tint = accent)
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = state.sourceName.ifBlank { "PDF Form Seçilmedi" },
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = if (state.pageCount > 0) {
                                        val sizeStr = Formatter.formatShortFileSize(context, state.sourceSizeBytes)
                                        "${state.pageCount} sayfa • $sizeStr • ${state.annotations.size} öğe eklendi"
                                    } else {
                                        "Başvuru formlarına, sözleşmelere veya dilekçelere dokunarak yazı ve tik ekleyin"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        if (state.sourcePdfPath == null) {
                            OutlinedButton(
                                onClick = {
                                    safeLaunchActivityResult(
                                        context = context,
                                        launcher = openPdfLauncher,
                                        input = arrayOf("application/pdf"),
                                        source = "PDF Form Seçimi",
                                        fallbackMessage = "PDF seçici açılamadı."
                                    )
                                },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("pdf_form_fill_choose_pdf_button")
                            ) {
                                Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Cihazdan PDF Form Seç")
                            }
                        }
                    }
                }
            }

            if (state.isLoading) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 32.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator()
                    }
                }
            }

            if (state.errorMessage != null) {
                item {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.errorContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = state.errorMessage,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }
            }

            if (state.sourcePdfPath != null && !state.isLoading) {
                // Tool Mode Selector
                item {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "1. Eklenecek Öğeyi Seçin & Hazırlayın",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold
                            )
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(PdfFormElementType.entries, key = { it.key }) { tool ->
                                    val icon = when (tool) {
                                        PdfFormElementType.TEXT -> Icons.Rounded.TextFields
                                        PdfFormElementType.CHECKMARK -> Icons.Rounded.CheckBox
                                        PdfFormElementType.CROSS -> Icons.Rounded.Close
                                        PdfFormElementType.DATE -> Icons.Rounded.CalendarToday
                                        PdfFormElementType.STAMP -> Icons.Rounded.Verified
                                    }
                                    FilterChip(
                                        selected = state.activeTool == tool,
                                        onClick = { onSelectTool(tool) },
                                        leadingIcon = { Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp)) },
                                        label = { Text(tool.label) },
                                        modifier = Modifier.testTag("pdf_form_fill_tool_${tool.key.lowercase()}")
                                    )
                                }
                            }

                            when (state.activeTool) {
                                PdfFormElementType.TEXT -> {
                                    OutlinedTextField(
                                        value = state.draftText,
                                        onValueChange = onDraftTextChange,
                                        label = { Text("Forma yazılacak metin") },
                                        placeholder = { Text("Örn. Ahmet Yılmaz, İstanbul, Evet…") },
                                        singleLine = false,
                                        maxLines = 3,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("pdf_form_fill_text_input")
                                    )
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        listOf("Evet", "Hayır", "Okudum, onaylıyorum").forEach { quick ->
                                            FilterChip(
                                                selected = state.draftText == quick,
                                                onClick = { onDraftTextChange(quick) },
                                                label = { Text(quick, style = MaterialTheme.typography.labelSmall) }
                                            )
                                        }
                                    }
                                }

                                PdfFormElementType.DATE -> {
                                    OutlinedTextField(
                                        value = state.draftDateText,
                                        onValueChange = onDraftTextChange,
                                        label = { Text("Tarih metni") },
                                        singleLine = true,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("pdf_form_fill_date_input")
                                    )
                                    TextButton(
                                        onClick = {
                                            val today = SimpleDateFormat("dd.MM.yyyy", Locale.forLanguageTag("tr-TR")).format(Date())
                                            onDraftTextChange(today)
                                        }
                                    ) {
                                        Text("Bugünün tarihini koy")
                                    }
                                }

                                PdfFormElementType.STAMP -> {
                                    OutlinedTextField(
                                        value = state.draftStampText,
                                        onValueChange = onDraftTextChange,
                                        label = { Text("Damga metni") },
                                        singleLine = true,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("pdf_form_fill_stamp_input")
                                    )
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        PdfFormStampPreset.entries.forEach { preset ->
                                            FilterChip(
                                                selected = state.draftStampText.equals(preset.label, ignoreCase = true),
                                                onClick = { onDraftTextChange(preset.label) },
                                                label = { Text(preset.label, style = MaterialTheme.typography.labelSmall) }
                                            )
                                        }
                                    }
                                }

                                PdfFormElementType.CHECKMARK,
                                PdfFormElementType.CROSS -> {
                                    Text(
                                        text = "Sayfa üzerindeki onay kutusunun üstüne dokunun. Ekledikten sonra sürükleyerek tam hizalayabilirsiniz.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            // Ink color + size
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    PdfFormInkColor.entries.forEach { ink ->
                                        val isSelected = state.activeInkColor == ink
                                        IconButton(
                                            onClick = { onSelectInkColor(ink) },
                                            modifier = Modifier.testTag("pdf_form_ink_${ink.key.lowercase()}")
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(28.dp)
                                                    .clip(CircleShape)
                                                    .background(Color(ink.colorArgb))
                                                    .border(
                                                        width = if (isSelected) 3.dp else 1.dp,
                                                        color = if (isSelected) MaterialTheme.colorScheme.primary else Color.White,
                                                        shape = CircleShape
                                                    ),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                if (isSelected) {
                                                    Icon(
                                                        Icons.Rounded.Check,
                                                        contentDescription = ink.label,
                                                        tint = Color.White,
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    PdfFormSizePreset.entries.forEach { sz ->
                                        FilterChip(
                                            selected = state.activeSizePreset == sz,
                                            onClick = { onSelectSizePreset(sz) },
                                            label = { Text(sz.label, style = MaterialTheme.typography.labelSmall) },
                                            modifier = Modifier.testTag("pdf_form_size_${sz.key.lowercase()}")
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Page Preview & Interactive Tap/Drag Overlay
                item {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "2. Sayfaya Dokunup Yerleştirin",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold
                                )
                                if (pageAnnotations.isNotEmpty()) {
                                    TextButton(
                                        onClick = onClearPage,
                                        modifier = Modifier.testTag("pdf_form_fill_clear_page_button")
                                    ) {
                                        Text("Sayfayı Temizle", color = MaterialTheme.colorScheme.error)
                                    }
                                }
                            }

                            if (state.pageCount > 1) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    IconButton(
                                        onClick = { onSelectPage(state.currentPageIndex - 1) },
                                        enabled = state.currentPageIndex > 0,
                                        modifier = Modifier.testTag("pdf_form_prev_page_button")
                                    ) {
                                        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = "Önceki sayfa")
                                    }
                                    Text(
                                        text = "Sayfa ${state.currentPageIndex + 1} / ${state.pageCount}",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    IconButton(
                                        onClick = { onSelectPage(state.currentPageIndex + 1) },
                                        enabled = state.currentPageIndex < state.pageCount - 1,
                                        modifier = Modifier.testTag("pdf_form_next_page_button")
                                    ) {
                                        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = "Sonraki sayfa")
                                    }
                                }
                            }

                            FormPdfInteractiveCanvas(
                                previewImagePath = state.previewImagePath,
                                aspectRatio = state.pageAspectRatio,
                                annotations = pageAnnotations,
                                selectedId = state.selectedAnnotationId,
                                onTapCanvas = onTapCanvas,
                                onSelectAnnotation = onSelectAnnotation,
                                onMoveAnnotation = onMoveAnnotation
                            )
                        }
                    }
                }

                // Selected item edit / delete bar
                if (selectedAnnotation != null) {
                    item {
                        Card(
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f))
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Seçili: ${selectedAnnotation.type.label} (Sürükleyip taşıyabilirsiniz)",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    IconButton(
                                        onClick = { onDeleteAnnotation(selectedAnnotation.id) },
                                        modifier = Modifier.testTag("pdf_form_fill_delete_selected_button")
                                    ) {
                                        Icon(
                                            Icons.Rounded.DeleteOutline,
                                            contentDescription = "Seçili öğeyi sil",
                                            tint = MaterialTheme.colorScheme.error
                                        )
                                    }
                                }
                                if (selectedAnnotation.type == PdfFormElementType.TEXT ||
                                    selectedAnnotation.type == PdfFormElementType.DATE ||
                                    selectedAnnotation.type == PdfFormElementType.STAMP
                                ) {
                                    OutlinedTextField(
                                        value = selectedAnnotation.text,
                                        onValueChange = onUpdateSelectedText,
                                        label = { Text("Seçili metni düzenle") },
                                        singleLine = selectedAnnotation.type != PdfFormElementType.TEXT,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("pdf_form_fill_edit_selected_input")
                                    )
                                }
                            }
                        }
                    }
                }

                // Last exported summary
                if (state.lastExportedFile != null) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.65f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.45f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary)
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Doldurulmuş Form PDF Hazır",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onTertiaryContainer
                                    )
                                    val outStr = Formatter.formatShortFileSize(context, state.lastExportedSizeBytes)
                                    Text(
                                        text = "${state.annotations.size} öğe PDF'e işlendi • $outStr",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onTertiaryContainer
                                    )
                                }
                            }
                        }
                    }
                }

                // Export / Save actions
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = onExportAndShare,
                            enabled = !state.isExporting,
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = accent),
                            modifier = Modifier
                                .weight(1f)
                                .height(52.dp)
                                .testTag("pdf_form_fill_share_button")
                        ) {
                            if (state.isExporting) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    color = Color.White,
                                    strokeWidth = 2.dp
                                )
                                Spacer(Modifier.width(8.dp))
                            } else {
                                Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                            }
                            Text("PDF Paylaş")
                        }
                        OutlinedButton(
                            onClick = {
                                val base = state.sourceName.removeSuffix(".pdf").ifBlank { "Form" }
                                safeLaunchActivityResult(
                                    context = context,
                                    launcher = savePdfLauncher,
                                    input = "${base}_Doldurulmus.pdf",
                                    source = "PDF Form Kaydetme",
                                    fallbackMessage = "PDF kaydetme penceresi açılamadı."
                                )
                            },
                            enabled = !state.isExporting,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(52.dp)
                                .testTag("pdf_form_fill_save_button")
                        ) {
                            Icon(Icons.Rounded.SaveAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Cihaza Kaydet")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FormPdfInteractiveCanvas(
    previewImagePath: String?,
    aspectRatio: Float,
    annotations: List<PdfFormAnnotation>,
    selectedId: String?,
    onTapCanvas: (Float, Float) -> Unit,
    onSelectAnnotation: (String?) -> Unit,
    onMoveAnnotation: (String, Float, Float) -> Unit
) {
    val latestOnTap by rememberUpdatedState(onTapCanvas)
    var canvasWidthPx by remember { mutableStateOf(1f) }
    var canvasHeightPx by remember { mutableStateOf(1f) }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(aspectRatio.coerceIn(0.4f, 2.2f))
            .clip(RoundedCornerShape(12.dp))
            .background(Color.White)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(12.dp))
            .onSizeChanged { sz ->
                canvasWidthPx = sz.width.toFloat().coerceAtLeast(1f)
                canvasHeightPx = sz.height.toFloat().coerceAtLeast(1f)
            }
            .pointerInput(Unit) {
                detectTapGestures { offset ->
                    val xf = (offset.x / size.width.toFloat().coerceAtLeast(1f)).coerceIn(0.04f, 0.96f)
                    val yf = (offset.y / size.height.toFloat().coerceAtLeast(1f)).coerceIn(0.04f, 0.96f)
                    latestOnTap(xf, yf)
                }
            }
            .testTag("pdf_form_fill_canvas")
    ) {
        if (previewImagePath != null && File(previewImagePath).exists()) {
            AsyncImage(
                model = File(previewImagePath),
                contentDescription = "PDF form sayfası önizlemesi",
                contentScale = ContentScale.FillBounds,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("Önizleme hazırlanıyor…", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }

        val density = LocalDensity.current
        val boxWpx = with(density) { maxWidth.toPx() }
        val boxHpx = with(density) { maxHeight.toPx() }

        annotations.forEach { ann ->
            FormAnnotationOverlayChip(
                annotation = ann,
                isSelected = ann.id == selectedId,
                containerWidthPx = boxWpx.coerceAtLeast(canvasWidthPx),
                containerHeightPx = boxHpx.coerceAtLeast(canvasHeightPx),
                onSelect = { onSelectAnnotation(ann.id) },
                onMove = { xf, yf -> onMoveAnnotation(ann.id, xf, yf) }
            )
        }
    }
}

@Composable
private fun FormAnnotationOverlayChip(
    annotation: PdfFormAnnotation,
    isSelected: Boolean,
    containerWidthPx: Float,
    containerHeightPx: Float,
    onSelect: () -> Unit,
    onMove: (Float, Float) -> Unit
) {
    val latestAnn by rememberUpdatedState(annotation)
    val latestOnSelect by rememberUpdatedState(onSelect)
    val latestOnMove by rememberUpdatedState(onMove)
    var itemWidthPx by remember { mutableStateOf(0) }
    var itemHeightPx by remember { mutableStateOf(0) }

    val inkColor = Color(annotation.inkColor.colorArgb)
    val fontSizeSp = (annotation.sizePreset.textPt * 0.85f).sp
    val symbolSizeDp = (annotation.sizePreset.symbolPt * 1.15f).dp

    val centerX = (annotation.xFraction * containerWidthPx).roundToInt()
    val centerY = (annotation.yFraction * containerHeightPx).roundToInt()

    Box(
        modifier = Modifier
            .offset {
                IntOffset(
                    x = (centerX - itemWidthPx / 2).coerceIn(0, (containerWidthPx.toInt() - itemWidthPx).coerceAtLeast(0)),
                    y = (centerY - itemHeightPx / 2).coerceIn(0, (containerHeightPx.toInt() - itemHeightPx).coerceAtLeast(0))
                )
            }
            .onSizeChanged {
                itemWidthPx = it.width
                itemHeightPx = it.height
            }
            .then(
                if (isSelected) {
                    Modifier.border(1.5.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(6.dp))
                } else {
                    Modifier
                }
            )
            .pointerInput(annotation.id) {
                detectTapGestures {
                    latestOnSelect()
                }
            }
            .pointerInput(annotation.id, containerWidthPx, containerHeightPx) {
                detectDragGestures(
                    onDragStart = { latestOnSelect() }
                ) { change, dragAmount ->
                    change.consume()
                    val cur = latestAnn
                    val nx = (cur.xFraction + dragAmount.x / containerWidthPx.coerceAtLeast(1f)).coerceIn(0.04f, 0.96f)
                    val ny = (cur.yFraction + dragAmount.y / containerHeightPx.coerceAtLeast(1f)).coerceIn(0.04f, 0.96f)
                    latestOnMove(nx, ny)
                }
            }
            .padding(horizontal = 4.dp, vertical = 2.dp)
            .testTag("pdf_form_ann_${annotation.id}")
    ) {
        when (annotation.type) {
            PdfFormElementType.TEXT,
            PdfFormElementType.DATE -> {
                Text(
                    text = annotation.text,
                    color = inkColor,
                    fontSize = fontSizeSp,
                    fontWeight = FontWeight.Medium
                )
            }
            PdfFormElementType.CHECKMARK -> {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = "Tik işareti",
                    tint = inkColor,
                    modifier = Modifier.size(symbolSizeDp)
                )
            }
            PdfFormElementType.CROSS -> {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "Çarpı işareti",
                    tint = inkColor,
                    modifier = Modifier.size(symbolSizeDp)
                )
            }
            PdfFormElementType.STAMP -> {
                Surface(
                    shape = RoundedCornerShape(4.dp),
                    color = inkColor.copy(alpha = 0.12f),
                    border = BorderStroke(1.5.dp, inkColor)
                ) {
                    Text(
                        text = annotation.text.uppercase(Locale.forLanguageTag("tr-TR")),
                        color = inkColor,
                        fontSize = fontSizeSp,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }
        }
    }
}
