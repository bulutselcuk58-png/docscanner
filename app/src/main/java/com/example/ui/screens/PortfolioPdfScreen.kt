package com.example.ui.screens

import com.example.ui.theme.PaperSheetInkDark
import com.example.ui.theme.PaperSheetInkMuted
import com.example.ui.theme.ToolAccentTeal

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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.SaveAlt
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.safeLaunchActivityResult
import com.example.data.DocumentWithPages
import com.example.scanner.DocumentCategory
import com.example.scanner.PdfCompressionPreset
import com.example.scanner.PortfolioPdfConfig
import com.example.viewmodel.PortfolioPdfUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PortfolioPdfScreen(
    allDocuments: List<DocumentWithPages>,
    state: PortfolioPdfUiState,
    onBack: () -> Unit,
    onToggleDocument: (Long) -> Unit,
    onMoveUp: (Long) -> Unit,
    onMoveDown: (Long) -> Unit,
    onConfigChange: (PortfolioPdfConfig) -> Unit,
    onExportAndShare: () -> Unit,
    onSaveToUri: (Uri) -> Unit
) {
    BackHandler { onBack() }

    val context = LocalContext.current
    var searchQuery by remember { mutableStateOf("") }
    val themePalette = remember {
        listOf(
            "Petrol" to "#0F766E",
            "Lacivert" to "#1E3A8A",
            "Mor" to "#6D28D9",
            "Bordo" to "#9F1239",
            "Antrasit" to "#334155"
        )
    }
    val accent = remember(state.config.accentHex) {
        runCatching { Color(android.graphics.Color.parseColor(state.config.accentHex)) }
            .getOrDefault(ToolAccentTeal)
    }

    val savePdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri ->
        if (uri != null) onSaveToUri(uri)
    }

    val docsById = remember(allDocuments) { allDocuments.associateBy { it.document.id } }
    val orderedSelectedDocs = remember(state.orderedDocIds, docsById) {
        state.orderedDocIds.mapNotNull { docsById[it] }
    }
    val filteredDocs = remember(allDocuments, searchQuery) {
        val q = searchQuery.trim().lowercase()
        if (q.isEmpty()) allDocuments
        else allDocuments.filter {
            it.document.title.lowercase().contains(q) ||
                DocumentCategory.fromKey(it.document.categoryKey).label.lowercase().contains(q)
        }
    }
    val totalContentPages = orderedSelectedDocs.sumOf { it.pages.size.coerceAtLeast(1) }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "Kapaklı Proje Dosyası PDF",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${orderedSelectedDocs.size} belge • $totalContentPages içerik sayfası",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("portfolio_back_button")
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
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.MenuBook, contentDescription = null, tint = accent)
                                Text(
                                    text = "Dosya Paketi Ayarları",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            OutlinedTextField(
                                value = state.config.title,
                                onValueChange = { onConfigChange(state.config.copy(title = it)) },
                                label = { Text("Dosya / Portföy Başlığı") },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("portfolio_title_input")
                            )
                            OutlinedTextField(
                                value = state.config.subtitle,
                                onValueChange = { onConfigChange(state.config.copy(subtitle = it)) },
                                label = { Text("Alt Başlık / Açıklama (isteğe bağlı)") },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("portfolio_subtitle_input")
                            )
                            OutlinedTextField(
                                value = state.config.preparedFor,
                                onValueChange = { onConfigChange(state.config.copy(preparedFor = it)) },
                                label = { Text("Hazırlayan / Muhatap (isteğe bağlı)") },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("portfolio_author_input")
                            )
                            OutlinedTextField(
                                value = state.config.projectCode,
                                onValueChange = { onConfigChange(state.config.copy(projectCode = it.take(32))) },
                                label = { Text("Proje / Dosya Kodu (isteğe bağlı)") },
                                placeholder = { Text("Örn: PRJ-2026-04") },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("portfolio_code_input")
                            )
                            OutlinedTextField(
                                value = state.config.executiveNote,
                                onValueChange = { onConfigChange(state.config.copy(executiveNote = it.take(400))) },
                                label = { Text("Kapak Özet Notu (isteğe bağlı)") },
                                placeholder = { Text("Kapak sayfasında görünecek kısa açıklama…") },
                                minLines = 2,
                                maxLines = 4,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("portfolio_note_input")
                            )

                            Text(
                                text = "Kapak Tema Rengi",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                items(themePalette) { (label, hex) ->
                                    val swatchColor = Color(android.graphics.Color.parseColor(hex))
                                    val selected = state.config.accentHex.equals(hex, ignoreCase = true)
                                    Surface(
                                        onClick = { onConfigChange(state.config.copy(accentHex = hex)) },
                                        shape = RoundedCornerShape(999.dp),
                                        color = if (selected) swatchColor.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surfaceContainerLow,
                                        border = BorderStroke(
                                            if (selected) 1.5.dp else 1.dp,
                                            if (selected) swatchColor else MaterialTheme.colorScheme.outlineVariant
                                        ),
                                        modifier = Modifier.testTag("portfolio_theme_${hex.removePrefix("#").lowercase()}")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(14.dp)
                                                    .clip(CircleShape)
                                                    .background(swatchColor)
                                            )
                                            Text(
                                                text = label,
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                                color = if (selected) swatchColor else MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                    }
                                }
                            }

                            if (state.config.includeCover) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = Color.White,
                                    border = BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(modifier = Modifier.fillMaxWidth().height(92.dp)) {
                                        Box(
                                            modifier = Modifier
                                                .width(10.dp)
                                                .height(92.dp)
                                                .background(accent)
                                        )
                                        Column(
                                            modifier = Modifier
                                                .weight(1f)
                                                .padding(horizontal = 12.dp, vertical = 10.dp),
                                            verticalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                                Text(
                                                    text = buildString {
                                                        if (state.config.projectCode.isNotBlank()) append("${state.config.projectCode.uppercase()} • ")
                                                        append("${orderedSelectedDocs.size} BELGE • $totalContentPages SAYFA")
                                                    },
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    color = accent,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = state.config.title.ifBlank { "Belge Dosyası" },
                                                    style = MaterialTheme.typography.titleSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    color = PaperSheetInkDark,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                            Text(
                                                text = state.config.executiveNote.ifBlank {
                                                    state.config.subtitle.ifBlank { "Kapak sayfası önizlemesi" }
                                                },
                                                style = MaterialTheme.typography.labelSmall,
                                                color = PaperSheetInkMuted,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }

                            PortfolioToggleRow(
                                label = "Profesyonel Kapak Sayfası Ekle",
                                checked = state.config.includeCover,
                                onCheckedChange = { onConfigChange(state.config.copy(includeCover = it)) },
                                testTag = "portfolio_cover_switch"
                            )
                            PortfolioToggleRow(
                                label = "Sayfa Numaralı İçindekiler Tablosu Ekle",
                                checked = state.config.includeToc,
                                onCheckedChange = { onConfigChange(state.config.copy(includeToc = it)) },
                                testTag = "portfolio_toc_switch"
                            )
                            PortfolioToggleRow(
                                label = "Her Belge Öncesine Bölüm Ayracı Ekle",
                                checked = state.config.includeSectionDividers,
                                onCheckedChange = { onConfigChange(state.config.copy(includeSectionDividers = it)) },
                                testTag = "portfolio_dividers_switch"
                            )
                            PortfolioToggleRow(
                                label = "Alt Bilgide Sayfa Numaralarını Göster",
                                checked = state.config.includePageNumbers,
                                onCheckedChange = { onConfigChange(state.config.copy(includePageNumbers = it)) },
                                testTag = "portfolio_pagenum_switch"
                            )

                            Text(
                                text = "Görsel Kalitesi",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                                PdfCompressionPreset.entries.forEachIndexed { idx, preset ->
                                    SegmentedButton(
                                        selected = state.config.compression == preset,
                                        onClick = { onConfigChange(state.config.copy(compression = preset)) },
                                        shape = SegmentedButtonDefaults.itemShape(
                                            index = idx,
                                            count = PdfCompressionPreset.entries.size
                                        ),
                                        modifier = Modifier.testTag("portfolio_quality_${preset.name.lowercase()}")
                                    ) {
                                        Text(preset.label, maxLines = 1)
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(
                                    onClick = onExportAndShare,
                                    enabled = orderedSelectedDocs.isNotEmpty() && !state.isExporting,
                                    colors = ButtonDefaults.buttonColors(containerColor = accent),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("portfolio_share_pdf_button")
                                ) {
                                    if (state.isExporting) {
                                        CircularProgressIndicator(
                                            strokeWidth = 2.dp,
                                            color = Color.White,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                    } else {
                                        Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                    }
                                    Text("PDF Oluştur & Paylaş")
                                }
                                OutlinedButton(
                                    onClick = {
                                        val name = state.config.title.trim().take(24).ifBlank { "Belge_Dosyasi" }
                                        safeLaunchActivityResult(
                                            context = context,
                                            launcher = savePdfLauncher,
                                            input = "${name}.pdf",
                                            source = "Portföy PDF Kaydetme",
                                            fallbackMessage = "PDF kaydetme penceresi açılamadı."
                                        )
                                    },
                                    enabled = orderedSelectedDocs.isNotEmpty() && !state.isExporting,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("portfolio_save_pdf_button")
                                ) {
                                    Icon(Icons.Rounded.SaveAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("PDF Kaydet")
                                }
                            }
                        }
                    }
                }

                if (orderedSelectedDocs.isNotEmpty()) {
                    item {
                        Text(
                            text = "Dosya Sırası (${orderedSelectedDocs.size} belge)",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    itemsIndexed(orderedSelectedDocs, key = { _, d -> "ord_${d.document.id}" }) { index, doc ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = accent.copy(alpha = 0.08f),
                            border = BorderStroke(1.dp, accent.copy(alpha = 0.30f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${index + 1}.",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = accent
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = doc.document.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${doc.pages.size} sayfa",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                IconButton(
                                    onClick = { onMoveUp(doc.document.id) },
                                    enabled = index > 0
                                ) {
                                    Icon(Icons.Rounded.ArrowUpward, contentDescription = "Yukarı taşı")
                                }
                                IconButton(
                                    onClick = { onMoveDown(doc.document.id) },
                                    enabled = index < orderedSelectedDocs.lastIndex
                                ) {
                                    Icon(Icons.Rounded.ArrowDownward, contentDescription = "Aşağı taşı")
                                }
                            }
                        }
                    }
                }

                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "Belgeleri Seçin",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            placeholder = { Text("Belge ara…") },
                            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                            trailingIcon = {
                                if (searchQuery.isNotEmpty()) {
                                    IconButton(onClick = { searchQuery = "" }) {
                                        Icon(Icons.Rounded.Close, contentDescription = "Temizle")
                                    }
                                }
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("portfolio_search_input")
                        )
                    }
                }

                items(filteredDocs, key = { "port_pick_${it.document.id}" }) { doc ->
                    val isSelected = doc.document.id in state.orderedDocIds
                    Surface(
                        onClick = { onToggleDocument(doc.document.id) },
                        shape = RoundedCornerShape(14.dp),
                        color = if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f) else MaterialTheme.colorScheme.surface,
                        border = BorderStroke(
                            width = if (isSelected) 1.5.dp else 1.dp,
                            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("portfolio_doc_pick_${doc.document.id}")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = if (isSelected) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                                contentDescription = if (isSelected) "Seçili" else "Seçilmedi",
                                tint = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = doc.document.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${DocumentCategory.fromKey(doc.document.categoryKey).label} • ${doc.pages.size} sayfa",
                                    style = MaterialTheme.typography.labelSmall,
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

@Composable
private fun PortfolioToggleRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.weight(1f)
        )
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(testTag)
        )
    }
}
