package com.example.ui.screens

import android.net.Uri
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
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.BrandingWatermark
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.SaveAlt
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.scanner.PdfBatesPosition
import com.example.scanner.PdfWatermarkStampConfig
import com.example.viewmodel.PdfWatermarkUiState

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun PdfWatermarkStampScreen(
    state: PdfWatermarkUiState,
    onBack: () -> Unit,
    onPickPdfUri: (Uri) -> Unit,
    onConfigChange: (PdfWatermarkStampConfig) -> Unit,
    onExportAndShare: () -> Unit,
    onSaveToUri: (Uri) -> Unit
) {
    BackHandler { onBack() }

    val accent = Color(0xFFB91C1C)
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

    val watermarkPresets = listOf("GİZLİDİR", "TASLAK", "KOPYA", "ONAYLANDI", "İPTAL")
    val colorOptions = listOf(
        0xFFB91C1C to "Kırmızı",
        0xFF1D4ED8 to "Lacivert",
        0xFF0F766E to "Yeşil",
        0xFF334155 to "Koyu Gri"
    )

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "PDF Filigran, Damga & Numaralandırma",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        if (state.displayName.isNotBlank()) {
                            Text(
                                text = "${state.displayName} • ${state.pageCount} sayfa",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("pdf_wm_back_button")
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Geri")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface)
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 840.dp),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(42.dp)
                                        .clip(RoundedCornerShape(11.dp))
                                        .background(accent.copy(alpha = 0.12f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Rounded.BrandingWatermark, contentDescription = null, tint = accent)
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (state.sourcePdfPath != null) state.displayName else "Hedef PDF Dosyası",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = if (state.sourcePdfPath != null) {
                                            "${state.pageCount} sayfa • ${(state.sizeBytes / 1024L).coerceAtLeast(1L)} KB"
                                        } else {
                                            "Cihazdan herhangi bir PDF seçin"
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                OutlinedButton(
                                    onClick = { openPdfLauncher.launch(arrayOf("application/pdf")) },
                                    enabled = !state.isLoadingSource && !state.isExporting,
                                    modifier = Modifier.testTag("pdf_wm_pick_button")
                                ) {
                                    if (state.isLoadingSource) {
                                        CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(16.dp))
                                    } else {
                                        Icon(Icons.Rounded.FolderOpen, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(if (state.sourcePdfPath == null) "PDF Seç" else "Değiştir")
                                    }
                                }
                            }
                        }
                    }
                }

                if (!state.errorMessage.isNullOrBlank()) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.errorContainer
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(Icons.Rounded.ErrorOutline, contentDescription = null, tint = MaterialTheme.colorScheme.onErrorContainer)
                                Text(
                                    text = state.errorMessage,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onErrorContainer
                                )
                            }
                        }
                    }
                }

                item {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "Çapraz Filigran",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                watermarkPresets.forEach { preset ->
                                    FilterChip(
                                        selected = state.config.watermarkText == preset,
                                        onClick = { onConfigChange(state.config.copy(watermarkText = preset)) },
                                        label = { Text(preset) }
                                    )
                                }
                            }
                            OutlinedTextField(
                                value = state.config.watermarkText,
                                onValueChange = { onConfigChange(state.config.copy(watermarkText = it.take(32))) },
                                label = { Text("Filigran Metni (boş bırakılırsa eklenmez)") },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("pdf_wm_text_input")
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Renk", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    colorOptions.forEach { (argb, name) ->
                                        val selected = state.config.watermarkColorArgb == argb
                                        Box(
                                            modifier = Modifier
                                                .size(48.dp)
                                                .clip(CircleShape)
                                                .clickable { onConfigChange(state.config.copy(watermarkColorArgb = argb)) }
                                                .testTag("pdf_wm_color_$name"),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(if (selected) 30.dp else 24.dp)
                                                    .clip(CircleShape)
                                                    .background(Color(argb))
                                                    .border(
                                                        width = if (selected) 2.5.dp else 1.dp,
                                                        color = if (selected) MaterialTheme.colorScheme.onSurface else Color.White,
                                                        shape = CircleShape
                                                    )
                                            )
                                        }
                                    }
                                }
                            }

                            Column {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("Şeffaflık", style = MaterialTheme.typography.labelMedium)
                                    Text("${(state.config.watermarkOpacity * 100).toInt()}%", style = MaterialTheme.typography.labelMedium)
                                }
                                Slider(
                                    value = state.config.watermarkOpacity,
                                    onValueChange = { onConfigChange(state.config.copy(watermarkOpacity = it)) },
                                    valueRange = 0.12f..0.65f
                                )
                            }
                        }
                    }
                }

                item {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Sağ Üst Köşe Damgası", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Switch(
                                    checked = state.config.includeStampBadge,
                                    onCheckedChange = { onConfigChange(state.config.copy(includeStampBadge = it)) },
                                    modifier = Modifier.testTag("pdf_wm_stamp_switch")
                                )
                            }
                            if (state.config.includeStampBadge) {
                                OutlinedTextField(
                                    value = state.config.stampText,
                                    onValueChange = { onConfigChange(state.config.copy(stampText = it.take(24))) },
                                    label = { Text("Damga Metni (Örn: ARŞİV KOPYASI)") },
                                    singleLine = true,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("pdf_wm_stamp_input")
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("Damgaya bugünün tarihini ekle", style = MaterialTheme.typography.bodyMedium)
                                    Switch(
                                        checked = state.config.includeDateInStamp,
                                        onCheckedChange = { onConfigChange(state.config.copy(includeDateInStamp = it)) }
                                    )
                                }
                            }
                        }
                    }
                }

                item {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Sayfa & Bates Numaralandırma", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Switch(
                                    checked = state.config.includePageNumbers,
                                    onCheckedChange = { onConfigChange(state.config.copy(includePageNumbers = it)) },
                                    modifier = Modifier.testTag("pdf_wm_bates_switch")
                                )
                            }
                            if (state.config.includePageNumbers) {
                                OutlinedTextField(
                                    value = state.config.batesPrefix,
                                    onValueChange = { onConfigChange(state.config.copy(batesPrefix = it.take(16))) },
                                    label = { Text("Bates Ön Eki (isteğe bağlı, Örn: DOSYA)") },
                                    placeholder = { Text("Boş bırakılırsa 'Sayfa 1 / N' yazar") },
                                    singleLine = true,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("pdf_wm_bates_prefix_input")
                                )
                                Text("Konum", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                                    PdfBatesPosition.entries.forEachIndexed { idx, pos ->
                                        SegmentedButton(
                                            selected = state.config.pageNumPosition == pos,
                                            onClick = { onConfigChange(state.config.copy(pageNumPosition = pos)) },
                                            shape = SegmentedButtonDefaults.itemShape(
                                                index = idx,
                                                count = PdfBatesPosition.entries.size
                                            )
                                        ) {
                                            Text(pos.label, maxLines = 1)
                                        }
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(4.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(
                                    onClick = onExportAndShare,
                                    enabled = state.sourcePdfPath != null && !state.isExporting,
                                    colors = ButtonDefaults.buttonColors(containerColor = accent),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("pdf_wm_share_button")
                                ) {
                                    if (state.isExporting) {
                                        CircularProgressIndicator(strokeWidth = 2.dp, color = Color.White, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                    } else {
                                        Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                    }
                                    Text("Uygula & Paylaş")
                                }
                                OutlinedButton(
                                    onClick = {
                                        val clean = state.displayName.removeSuffix(".pdf").ifBlank { "Belge" }
                                        savePdfLauncher.launch("${clean}_Damgali.pdf")
                                    },
                                    enabled = state.sourcePdfPath != null && !state.isExporting,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("pdf_wm_save_button")
                                ) {
                                    Icon(Icons.Rounded.SaveAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("PDF Kaydet")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
