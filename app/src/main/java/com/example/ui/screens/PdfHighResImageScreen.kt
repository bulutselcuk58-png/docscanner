package com.example.ui.screens

import android.net.Uri
import android.text.format.Formatter
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.FolderZip
import androidx.compose.material.icons.rounded.Hd
import androidx.compose.material.icons.rounded.LibraryAdd
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.core.safeLaunchActivityResult
import com.example.scanner.ExportImageFormat
import com.example.scanner.HighResDpiPreset
import com.example.viewmodel.PdfHighResImageUiState
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PdfHighResImageScreen(
    state: PdfHighResImageUiState,
    onBack: () -> Unit,
    onPickPdfUri: (Uri) -> Unit,
    onDpiChange: (HighResDpiPreset) -> Unit,
    onFormatChange: (ExportImageFormat) -> Unit,
    onPageRangeChange: (String) -> Unit,
    onRenderPages: () -> Unit,
    onToggleSelect: (String) -> Unit,
    onSelectAll: () -> Unit,
    onSaveSelectedToGallery: () -> Unit,
    onSaveSelectedAsDocument: () -> Unit,
    onShareSelectedZip: () -> Unit,
    onShareSelectedImages: () -> Unit
) {
    val context = LocalContext.current
    val pdfPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) onPickPdfUri(uri)
    }

    BackHandler { onBack() }

    val selectedCount = state.renderedPages.count { it.isSelected }
    val allSelected = state.renderedPages.isNotEmpty() && selectedCount == state.renderedPages.size

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "Yüksek Çözünürlüklü PDF Görseli",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = state.displayName.ifBlank { "150–450 DPI PNG veya JPEG dönüştürücü" },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("pdf_hires_back_button")
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Geri")
                    }
                },
                actions = {
                    if (state.renderedPages.isNotEmpty()) {
                        TextButton(
                            onClick = onSelectAll,
                            modifier = Modifier.testTag("pdf_hires_select_all_button")
                        ) {
                            Text(if (allSelected) "Temizle" else "Tümü")
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
            )
        },
        bottomBar = {
            if (state.renderedPages.isNotEmpty() && selectedCount > 0) {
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
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = onSaveSelectedToGallery,
                                enabled = !state.isExporting && !state.isRendering,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("pdf_hires_save_gallery_button")
                            ) {
                                Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Galeri ($selectedCount)")
                            }
                            OutlinedButton(
                                onClick = onShareSelectedZip,
                                enabled = !state.isExporting && !state.isRendering,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("pdf_hires_share_zip_button")
                            ) {
                                Icon(Icons.Rounded.FolderZip, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("ZIP Paylaş")
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = onSaveSelectedAsDocument,
                                enabled = !state.isExporting && !state.isRendering,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("pdf_hires_save_doc_button")
                            ) {
                                Icon(Icons.Rounded.LibraryAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Belge Yap")
                            }
                            OutlinedButton(
                                onClick = onShareSelectedImages,
                                enabled = !state.isExporting && !state.isRendering,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("pdf_hires_share_images_button")
                            ) {
                                Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Görsel Paylaş")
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
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 680.dp),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item(span = { GridItemSpan(2) }) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        OutlinedButton(
                            onClick = {
                                safeLaunchActivityResult(
                                    context = context,
                                    launcher = pdfPicker,
                                    input = arrayOf("application/pdf"),
                                    source = "Yüksek Çözünürlüklü PDF Seçimi",
                                    fallbackMessage = "PDF seçici açılamadı."
                                )
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("pdf_hires_pick_file_button")
                        ) {
                            Icon(Icons.Rounded.UploadFile, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(if (state.sourcePdfPath == null) "Cihazdan PDF Seç" else "Farklı PDF Seç")
                        }

                        if (state.sourcePdfPath != null) {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(state.displayName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                            Text(
                                                text = "${state.totalPages} sayfa • ${Formatter.formatFileSize(context, state.sourceSizeBytes)}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }

                                    Text("Çözünürlük (DPI)", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                                        HighResDpiPreset.entries.forEachIndexed { idx, preset ->
                                            SegmentedButton(
                                                selected = state.dpiPreset == preset,
                                                onClick = { onDpiChange(preset) },
                                                shape = SegmentedButtonDefaults.itemShape(
                                                    index = idx,
                                                    count = HighResDpiPreset.entries.size
                                                ),
                                                modifier = Modifier.testTag("pdf_hires_dpi_${preset.dpi}")
                                            ) {
                                                Text(preset.label, fontWeight = FontWeight.SemiBold, maxLines = 1)
                                            }
                                        }
                                    }
                                    Text(
                                        text = state.dpiPreset.subtitle,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )

                                    Text("Görsel Formatı", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                                        ExportImageFormat.entries.forEachIndexed { idx, fmt ->
                                            SegmentedButton(
                                                selected = state.format == fmt,
                                                onClick = { onFormatChange(fmt) },
                                                shape = SegmentedButtonDefaults.itemShape(
                                                    index = idx,
                                                    count = ExportImageFormat.entries.size
                                                ),
                                                modifier = Modifier.testTag("pdf_hires_fmt_${fmt.key.lowercase()}")
                                            ) {
                                                Text(fmt.label, fontWeight = FontWeight.SemiBold, maxLines = 1)
                                            }
                                        }
                                    }

                                    OutlinedTextField(
                                        value = state.pageRangeSpec,
                                        onValueChange = onPageRangeChange,
                                        label = { Text("Sayfa Aralığı (boş = tümü)") },
                                        placeholder = { Text("Örn: 1-3, 5") },
                                        singleLine = true,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("pdf_hires_range_input")
                                    )

                                    Button(
                                        onClick = onRenderPages,
                                        enabled = !state.isRendering && !state.isLoadingSource,
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(48.dp)
                                            .testTag("pdf_hires_render_button")
                                    ) {
                                        if (state.isRendering) {
                                            CircularProgressIndicator(
                                                modifier = Modifier.size(18.dp),
                                                strokeWidth = 2.dp,
                                                color = MaterialTheme.colorScheme.onPrimary
                                            )
                                        } else {
                                            Icon(Icons.Rounded.Hd, contentDescription = null, modifier = Modifier.size(20.dp))
                                        }
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(if (state.isRendering) "Dönüştürülüyor…" else "Yüksek Çözünürlüklü Görsel Üret")
                                    }
                                }
                            }
                        }
                    }
                }

                if (state.isLoadingSource || state.isRendering) {
                    item(span = { GridItemSpan(2) }) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = if (state.isLoadingSource) {
                                        "PDF inceleniyor…"
                                    } else {
                                        "Sayfa ${state.progressCurrent} / ${state.progressTotal} (${state.dpiPreset.label}) hazırlanıyor…"
                                    },
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                if (state.isRendering && state.progressTotal > 0) {
                                    LinearProgressIndicator(
                                        progress = {
                                            (state.progressCurrent.toFloat() / state.progressTotal.toFloat()).coerceIn(0f, 1f)
                                        },
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }
                        }
                    }
                }

                if (!state.errorMessage.isNullOrBlank()) {
                    item(span = { GridItemSpan(2) }) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.errorContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = state.errorMessage,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.padding(14.dp)
                            )
                        }
                    }
                }

                if (state.sourcePdfPath == null && !state.isLoadingSource) {
                    item(span = { GridItemSpan(2) }) {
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
                                    imageVector = Icons.Rounded.Hd,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(40.dp)
                                )
                                Text(
                                    text = "PDF Sayfalarını HD Görsele Dönüştür",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Kayıtlı bir belgeden veya cihazınızdaki PDF'ten seçili sayfaları 150, 300 veya 450 DPI çözünürlükte PNG / JPEG olarak kaydedin.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                items(state.renderedPages, key = { it.id }) { item ->
                    val sizeText = Formatter.formatFileSize(context, item.sizeBytes)
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surface,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .border(
                                width = if (item.isSelected) 2.dp else 1.dp,
                                color = if (item.isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                                shape = RoundedCornerShape(14.dp)
                            )
                            .clickable { onToggleSelect(item.id) }
                    ) {
                        Column {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(0.78f)
                                    .background(MaterialTheme.colorScheme.surfaceContainerLow)
                            ) {
                                AsyncImage(
                                    model = File(item.filePath),
                                    contentDescription = "Sayfa ${item.pageNumber}",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(8.dp)
                                        .size(26.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (item.isSelected) MaterialTheme.colorScheme.primary
                                            else Color.Black.copy(alpha = 0.45f)
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (item.isSelected) {
                                        Icon(
                                            imageVector = Icons.Rounded.CheckCircle,
                                            contentDescription = "Seçildi",
                                            tint = MaterialTheme.colorScheme.onPrimary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                            Column(modifier = Modifier.padding(10.dp)) {
                                Text(
                                    text = "Sayfa ${item.pageNumber} • ${item.format.key}",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "${item.widthPx}×${item.heightPx} px • $sizeText",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
