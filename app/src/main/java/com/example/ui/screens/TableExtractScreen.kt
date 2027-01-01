package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.example.core.safeCopyPlainText
import com.example.core.safeLaunchActivityResult
import com.example.ui.components.TableChartCard
import com.example.ui.components.TableColumnSort
import com.example.ui.components.TableExtractToolsBar
import com.example.ui.components.TableSortDirection
import com.example.ui.components.ZoomableDocumentContainer
import com.example.ui.components.computeAdjacentTableCell
import com.example.ui.components.computeNumericColumnTotals
import com.example.ui.components.computeTableQualityStats
import com.example.ui.components.filterTableRowsWithIndices
import com.example.ui.components.formatTableAsCsv
import com.example.ui.components.formatTableAsJson
import com.example.ui.components.formatTableAsMarkdown
import com.example.ui.components.formatTableAsTsv
import com.example.ui.components.formatTableTotalsForCopy
import com.example.ui.components.sortIndexedTableRows
import com.example.viewmodel.TableExtractUiState
import kotlinx.coroutines.launch
import java.io.File

private data class EditingCellTarget(
    val isHeader: Boolean,
    val rowIndex: Int,
    val colIndex: Int,
    val label: String,
    val currentValue: String
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TableExtractScreen(
    state: TableExtractUiState,
    onBack: () -> Unit,
    onPickImageUri: (Uri) -> Unit,
    onUpdateTitle: (String) -> Unit,
    onUpdateHeader: (Int, String) -> Unit,
    onUpdateCell: (Int, Int, String) -> Unit,
    onAddRow: () -> Unit,
    onDeleteRow: (Int) -> Unit,
    onShareXlsx: () -> Unit,
    onSaveXlsxToUri: (Uri) -> Unit,
    onShareCsv: () -> Unit,
    onSaveCsvToUri: (Uri) -> Unit = {},
    onSharePdf: () -> Unit = {},
    onSavePdfToUri: (Uri) -> Unit = {}
) {
    var editingTarget by remember { mutableStateOf<EditingCellTarget?>(null) }
    var searchQuery by remember { mutableStateOf("") }
    var activeSort by remember { mutableStateOf<TableColumnSort?>(null) }
    var isCompactDensity by remember { mutableStateOf(true) }
    var showSourceZoomDialog by remember { mutableStateOf(false) }
    val horizontalScroll = rememberScrollState()
    val totalsScroll = rememberScrollState()
    val context = LocalContext.current
    val clipboard = LocalClipboard.current
    val scope = rememberCoroutineScope()

    val colCount = remember(state.headers, state.rows) {
        maxOf(state.headers.size, state.rows.maxOfOrNull { it.size } ?: 0)
    }
    val filteredRows = remember(state.rows, searchQuery) {
        filterTableRowsWithIndices(state.rows, searchQuery)
    }
    val displayedRows = remember(filteredRows, activeSort) {
        sortIndexedTableRows(filteredRows, activeSort)
    }
    val visiblePlainRows = remember(displayedRows) {
        displayedRows.map { it.cells }
    }
    val qualityStats = remember(visiblePlainRows, state.rows.size, colCount) {
        computeTableQualityStats(visiblePlainRows, state.rows.size, colCount)
    }
    val columnTotals = remember(state.headers, visiblePlainRows) {
        computeNumericColumnTotals(state.headers, visiblePlainRows)
    }

    val pickMediaLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) onPickImageUri(uri)
    }

    val safeFileTitle = remember(state.documentTitle) {
        state.documentTitle.ifBlank { "Taranan_Tablo" }
            .replace(Regex("[^\\p{L}\\p{N}_-]+"), "_")
            .trim('_')
            .ifBlank { "Taranan_Tablo" }
    }

    val createXlsxLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument(
            "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
        )
    ) { uri ->
        if (uri != null) onSaveXlsxToUri(uri)
    }

    val createPdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri ->
        if (uri != null) onSavePdfToUri(uri)
    }

    val createCsvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        if (uri != null) onSaveCsvToUri(uri)
    }

    BackHandler { onBack() }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "Tablo -> Excel (.xlsx)",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Hücrelere dokunarak düzenleyin ve Excel olarak aktarın",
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
                        modifier = Modifier.testTag("table_extract_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Geri"
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = {
                            safeLaunchActivityResult(
                                context = context,
                                launcher = pickMediaLauncher,
                                input = PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                                source = "Tablo Görsel Seçimi"
                            )
                        },
                        enabled = !state.isLoading,
                        modifier = Modifier.testTag("table_pick_image_action")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PhotoLibrary,
                            contentDescription = "Görsel Seç",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        },
        bottomBar = {
            if (state.hasTable) {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shadowElevation = 6.dp,
                    tonalElevation = 2.dp
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedButton(
                                onClick = onShareCsv,
                                enabled = !state.isLoading && !state.isExporting,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("table_share_csv_button")
                            ) {
                                Text("CSV Paylaş", maxLines = 1)
                            }
                            OutlinedButton(
                                onClick = {
                                    safeLaunchActivityResult(
                                        context = context,
                                        launcher = createCsvLauncher,
                                        input = "$safeFileTitle.csv",
                                        source = "Tablo CSV Kaydet"
                                    )
                                },
                                enabled = !state.isLoading && !state.isExporting,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("table_save_csv_button")
                            ) {
                                Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("CSV Kaydet", maxLines = 1)
                            }
                            OutlinedButton(
                                onClick = {
                                    safeLaunchActivityResult(
                                        context = context,
                                        launcher = createXlsxLauncher,
                                        input = "$safeFileTitle.xlsx",
                                        source = "Tablo Excel Kaydet"
                                    )
                                },
                                enabled = !state.isLoading && !state.isExporting,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("table_save_xlsx_button")
                            ) {
                                Text("XLSX Al", maxLines = 1)
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedButton(
                                onClick = {
                                    safeLaunchActivityResult(
                                        context = context,
                                        launcher = createPdfLauncher,
                                        input = "${safeFileTitle}_Rapor.pdf",
                                        source = "Tablo PDF Kaydet"
                                    )
                                },
                                enabled = !state.isLoading && !state.isExporting,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("table_save_pdf_button")
                            ) {
                                Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("PDF Kaydet", maxLines = 1)
                            }
                            Button(
                                onClick = onSharePdf,
                                enabled = !state.isLoading && !state.isExporting,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("table_share_pdf_button")
                            ) {
                                Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("PDF Paylaş", maxLines = 1)
                            }
                            Button(
                                onClick = onShareXlsx,
                                enabled = !state.isLoading && !state.isExporting,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("table_share_xlsx_button")
                            ) {
                                if (state.isExporting) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        strokeWidth = 2.dp,
                                        color = MaterialTheme.colorScheme.onPrimary
                                    )
                                } else {
                                    Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Excel", maxLines = 1)
                                }
                            }
                        }
                    }
                }
            }
        }
    ) { padding ->
        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .background(MaterialTheme.colorScheme.background)
        ) {
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        val previewPath = state.sourcePreviewPath
                        if (!previewPath.isNullOrBlank()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(150.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { showSourceZoomDialog = true }
                                    .testTag("table_source_preview_card")
                            ) {
                                AsyncImage(
                                    model = File(previewPath),
                                    contentDescription = "Tablo kaynak görseli — büyütmek için dokunun",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = MaterialTheme.colorScheme.scrim.copy(alpha = 0.65f),
                                    modifier = Modifier
                                        .align(Alignment.BottomEnd)
                                        .padding(8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.ZoomIn,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.surface,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Text(
                                            text = "Büyüt & İncele",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.surface,
                                            fontWeight = FontWeight.Medium
                                        )
                                    }
                                }
                            }
                        } else {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(132.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.TableChart,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(40.dp)
                                    )
                                    Text(
                                        text = "Tablo veya liste içeren bir görsel seçin",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = "Yapay zeka satır ve sütunları düzenlenebilir Excel (.xlsx) tablosuna dönüştürür",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }

                        Button(
                            onClick = {
                                safeLaunchActivityResult(
                                    context = context,
                                    launcher = pickMediaLauncher,
                                    input = PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                                    source = "Tablo Görsel Seçimi"
                                )
                            },
                            enabled = !state.isLoading,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("table_pick_image_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PhotoLibrary,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(if (previewPath == null) "Galeriden Tablo Görseli Seç" else "Başka Görsel Seç")
                        }
                    }
                }
            }

            if (state.isLoading) {
                item {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(22.dp),
                                strokeWidth = 2.5.dp
                            )
                            Column {
                                Text(
                                    text = "Tablo yapısı analiz ediliyor…",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                Text(
                                    text = "Sütunlar ve hücre değerleri çıkarılıyor.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                                )
                            }
                        }
                    }
                }
            }

            if (!state.errorMessage.isNullOrBlank()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.errorContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = state.errorMessage,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.padding(14.dp)
                        )
                    }
                }
            }

            if (state.hasTable) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = state.documentTitle,
                            onValueChange = onUpdateTitle,
                            label = { Text("Excel Çalışma Sayfası / Dosya Adı") },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("table_title_input")
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AutoAwesome,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = if (searchQuery.isBlank()) {
                                        "${state.rows.size} satır • ${state.headers.size} sütun"
                                    } else {
                                        "${filteredRows.size} / ${state.rows.size} satır • ${state.headers.size} sütun"
                                    },
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            TextButton(
                                onClick = onAddRow,
                                modifier = Modifier.testTag("table_add_row_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Add,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Satır Ekle")
                            }
                        }

                        if (state.note.isNotBlank()) {
                            Text(
                                text = state.note,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        // Quick Copy Row (CSV & Excel-ready TSV)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    val csv = formatTableAsCsv(state.headers, visiblePlainRows)
                                    if (csv.isNotBlank()) {
                                        scope.launch {
                                            safeCopyPlainText(
                                                context = context,
                                                clipboard = clipboard,
                                                label = "Tablo CSV",
                                                text = csv,
                                                source = "Tablo CSV Kopyalama"
                                            )
                                        }
                                    }
                                },
                                enabled = visiblePlainRows.isNotEmpty(),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("table_copy_csv_button")
                            ) {
                                Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("CSV Kopyala", maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            OutlinedButton(
                                onClick = {
                                    val tsv = formatTableAsTsv(state.headers, visiblePlainRows)
                                    if (tsv.isNotBlank()) {
                                        scope.launch {
                                            safeCopyPlainText(
                                                context = context,
                                                clipboard = clipboard,
                                                label = "Tablo (TSV)",
                                                text = tsv,
                                                source = "Tablo TSV Kopyalama"
                                            )
                                        }
                                    }
                                },
                                enabled = visiblePlainRows.isNotEmpty(),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("table_copy_tsv_button")
                            ) {
                                Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("TSV Kopyala", maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }

                        TableExtractToolsBar(
                            stats = qualityStats,
                            activeSort = activeSort,
                            sortedHeaderLabel = activeSort?.let { s ->
                                state.headers.getOrElse(s.colIndex) { "Sütun ${s.colIndex + 1}" }.ifBlank { "Sütun ${s.colIndex + 1}" }
                            },
                            isCompactDensity = isCompactDensity,
                            hasVisibleRows = visiblePlainRows.isNotEmpty(),
                            onCopyMarkdown = {
                                val md = formatTableAsMarkdown(state.headers, visiblePlainRows)
                                if (md.isNotBlank()) {
                                    scope.launch {
                                        safeCopyPlainText(
                                            context = context,
                                            clipboard = clipboard,
                                            label = "Tablo (Markdown)",
                                            text = md,
                                            source = "Tablo Markdown Kopyalama"
                                        )
                                    }
                                }
                            },
                            onCopyJson = {
                                val json = formatTableAsJson(state.headers, visiblePlainRows)
                                if (json.isNotBlank() && json != "[]") {
                                    scope.launch {
                                        safeCopyPlainText(
                                            context = context,
                                            clipboard = clipboard,
                                            label = "Tablo (JSON)",
                                            text = json,
                                            source = "Tablo JSON Kopyalama"
                                        )
                                    }
                                }
                            },
                            onToggleDensity = { isCompactDensity = !isCompactDensity },
                            onClearSort = { activeSort = null }
                        )

                        // Search & Filter Input
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            placeholder = { Text("Satırlarda ara...") },
                            leadingIcon = {
                                Icon(Icons.Rounded.Search, contentDescription = null)
                            },
                            trailingIcon = {
                                if (searchQuery.isNotEmpty()) {
                                    IconButton(
                                        onClick = { searchQuery = "" },
                                        modifier = Modifier.testTag("table_search_clear_button")
                                    ) {
                                        Icon(Icons.Rounded.Close, contentDescription = "Aramayı temizle")
                                    }
                                }
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("table_search_input")
                        )
                    }
                }

                if (columnTotals.isNotEmpty()) {
                    item {
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.secondaryContainer
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("table_totals_card")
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
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.AutoAwesome,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(
                                            text = if (searchQuery.isBlank()) {
                                                "Sayısal Sütun Toplamları"
                                            } else {
                                                "Filtrelenmiş Sütun Toplamları"
                                            },
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSecondaryContainer
                                        )
                                    }
                                    TextButton(
                                        onClick = {
                                            val summaryText = formatTableTotalsForCopy(columnTotals)
                                            if (summaryText.isNotBlank()) {
                                                scope.launch {
                                                    safeCopyPlainText(
                                                        context = context,
                                                        clipboard = clipboard,
                                                        label = "Sütun Toplamları",
                                                        text = summaryText,
                                                        source = "Tablo Toplam Kopyalama"
                                                    )
                                                }
                                            }
                                        },
                                        modifier = Modifier.testTag("table_copy_totals_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.ContentCopy,
                                            contentDescription = null,
                                            modifier = Modifier.size(15.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Kopyala")
                                    }
                                }
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(totalsScroll),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    columnTotals.forEach { total ->
                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = MaterialTheme.colorScheme.surface,
                                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                                        ) {
                                            Column(
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                                verticalArrangement = Arrangement.spacedBy(2.dp)
                                            ) {
                                                Text(
                                                    text = total.header,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = total.formattedSum,
                                                    style = MaterialTheme.typography.titleMedium,
                                                    fontWeight = FontWeight.Bold,
                                                    color = MaterialTheme.colorScheme.primary
                                                )
                                                Text(
                                                    text = "${total.numericCount} değer",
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

                item {
                    TableChartCard(
                        headers = state.headers,
                        rows = visiblePlainRows
                    )
                }

                // Header Row
                item {
                    val colCount = maxOf(state.headers.size, state.rows.maxOfOrNull { it.size } ?: 0)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(horizontalScroll)
                            .clip(RoundedCornerShape(topStart = 12.dp, topEnd = 12.dp))
                            .background(MaterialTheme.colorScheme.primaryContainer)
                            .border(
                                width = 1.dp,
                                color = MaterialTheme.colorScheme.outlineVariant,
                                shape = RoundedCornerShape(topStart = 12.dp, topEnd = 12.dp)
                            )
                    ) {
                        Box(
                            modifier = Modifier
                                .width(44.dp)
                                .height(48.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "#",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                        for (c in 0 until colCount) {
                            val headerVal = state.headers.getOrElse(c) { "Sütun ${c + 1}" }
                            val isSortedCol = activeSort?.colIndex == c && activeSort?.direction != TableSortDirection.NONE
                            Row(
                                modifier = Modifier
                                    .width(168.dp)
                                    .height(48.dp)
                                    .border(0.5.dp, MaterialTheme.colorScheme.outlineVariant),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .clickable {
                                            val nextDir = if (activeSort?.colIndex == c) {
                                                activeSort!!.direction.next()
                                            } else {
                                                TableSortDirection.ASC
                                            }
                                            activeSort = if (nextDir == TableSortDirection.NONE) null else TableColumnSort(c, nextDir)
                                        }
                                        .padding(start = 10.dp, end = 4.dp)
                                        .testTag("table_sort_header_$c"),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = headerVal.ifBlank { "Sütun ${c + 1}" },
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isSortedCol) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.onPrimaryContainer
                                        },
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    if (isSortedCol) {
                                        Icon(
                                            imageVector = if (activeSort?.direction == TableSortDirection.ASC) {
                                                Icons.Rounded.ArrowUpward
                                            } else {
                                                Icons.Rounded.ArrowDownward
                                            },
                                            contentDescription = if (activeSort?.direction == TableSortDirection.ASC) {
                                                "Artan sıralama"
                                            } else {
                                                "Azalan sıralama"
                                            },
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                }
                                IconButton(
                                    onClick = {
                                        editingTarget = EditingCellTarget(
                                            isHeader = true,
                                            rowIndex = -1,
                                            colIndex = c,
                                            label = "Sütun ${c + 1} Başlığı",
                                            currentValue = headerVal
                                        )
                                    },
                                    modifier = Modifier.testTag("table_edit_header_$c")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Edit,
                                        contentDescription = "Başlığı düzenle",
                                        tint = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.7f),
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            }
                        }
                        Spacer(modifier = Modifier.width(48.dp))
                    }
                }

                // Data Rows
                if (filteredRows.isEmpty() && searchQuery.isNotBlank()) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(20.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "Aramayla eşleşen satır bulunamadı.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                TextButton(
                                    onClick = { searchQuery = "" },
                                    modifier = Modifier.testTag("table_reset_search_button")
                                ) {
                                    Text("Filtreyi Temizle")
                                }
                            }
                        }
                    }
                } else {
                    itemsIndexed(
                        items = displayedRows,
                        key = { _, item -> "row_${item.originalIndex}" }
                    ) { displayIdx, indexedRow ->
                        val rowIdx = indexedRow.originalIndex
                        val row = indexedRow.cells
                        val rowHeight = if (isCompactDensity) 48.dp else 64.dp
                        val cellMaxLines = if (isCompactDensity) 1 else 3
                        val rowBg = if (displayIdx % 2 == 0) {
                            MaterialTheme.colorScheme.surface
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerLowest
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(horizontalScroll)
                                .background(rowBg)
                                .border(0.5.dp, MaterialTheme.colorScheme.outlineVariant),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(44.dp)
                                    .height(rowHeight),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "${rowIdx + 1}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            for (c in 0 until colCount) {
                                val cellVal = row.getOrElse(c) { "" }
                                Box(
                                    modifier = Modifier
                                        .width(168.dp)
                                        .height(rowHeight)
                                        .clickable {
                                            val colTitle = state.headers.getOrElse(c) { "Sütun ${c + 1}" }
                                            editingTarget = EditingCellTarget(
                                                isHeader = false,
                                                rowIndex = rowIdx,
                                                colIndex = c,
                                                label = "Satır ${rowIdx + 1} • $colTitle",
                                                currentValue = cellVal
                                            )
                                        }
                                        .border(0.5.dp, MaterialTheme.colorScheme.outlineVariant)
                                        .padding(horizontal = 10.dp),
                                    contentAlignment = Alignment.CenterStart
                                ) {
                                    Text(
                                        text = cellVal.ifBlank { "—" },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (cellVal.isBlank()) {
                                            MaterialTheme.colorScheme.outline
                                        } else {
                                            MaterialTheme.colorScheme.onSurface
                                        },
                                        maxLines = cellMaxLines,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            IconButton(
                                onClick = { onDeleteRow(rowIdx) },
                                modifier = Modifier.testTag("table_delete_row_$rowIdx")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.DeleteOutline,
                                    contentDescription = "Satırı sil",
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                    }
                }
            }
        }
    }

    editingTarget?.let { target ->
        var draft by remember(target) { mutableStateOf(target.currentValue) }
        val totalCols = maxOf(state.headers.size, state.rows.maxOfOrNull { it.size } ?: 0)
        val prevCoords = computeAdjacentTableCell(
            isHeader = target.isHeader,
            rowIndex = target.rowIndex,
            colIndex = target.colIndex,
            rowCount = state.rows.size,
            colCount = totalCols,
            delta = -1
        )
        val nextCoords = computeAdjacentTableCell(
            isHeader = target.isHeader,
            rowIndex = target.rowIndex,
            colIndex = target.colIndex,
            rowCount = state.rows.size,
            colCount = totalCols,
            delta = 1
        )

        fun commitAndNavigate(coords: Triple<Boolean, Int, Int>) {
            if (target.isHeader) {
                onUpdateHeader(target.colIndex, draft)
            } else {
                onUpdateCell(target.rowIndex, target.colIndex, draft)
            }
            val (nextIsHeader, nextRow, nextCol) = coords
            val nextHeaderTitle = if (nextCol == target.colIndex && target.isHeader) {
                draft.ifBlank { "Sütun ${nextCol + 1}" }
            } else {
                state.headers.getOrElse(nextCol) { "Sütun ${nextCol + 1}" }
            }
            val nextValue = if (nextIsHeader) {
                state.headers.getOrElse(nextCol) { "" }
            } else {
                state.rows.getOrNull(nextRow)?.getOrNull(nextCol) ?: ""
            }
            val nextLabel = if (nextIsHeader) {
                "Sütun ${nextCol + 1} Başlığı"
            } else {
                "Satır ${nextRow + 1} • $nextHeaderTitle"
            }
            editingTarget = EditingCellTarget(
                isHeader = nextIsHeader,
                rowIndex = nextRow,
                colIndex = nextCol,
                label = nextLabel,
                currentValue = nextValue
            )
        }

        AlertDialog(
            onDismissRequest = { editingTarget = null },
            title = { Text(target.label, style = MaterialTheme.typography.titleMedium) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = draft,
                        onValueChange = { draft = it },
                        label = { Text("Değer") },
                        maxLines = 4,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("table_cell_edit_input")
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { prevCoords?.let(::commitAndNavigate) },
                            enabled = prevCoords != null,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("table_cell_prev_button")
                        ) {
                            Text("Önceki Hücre")
                        }
                        OutlinedButton(
                            onClick = { nextCoords?.let(::commitAndNavigate) },
                            enabled = nextCoords != null,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("table_cell_next_button")
                        ) {
                            Text("Sonraki Hücre")
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (target.isHeader) {
                            onUpdateHeader(target.colIndex, draft)
                        } else {
                            onUpdateCell(target.rowIndex, target.colIndex, draft)
                        }
                        editingTarget = null
                    },
                    modifier = Modifier.testTag("table_cell_save_button")
                ) {
                    Text("Güncelle")
                }
            },
            dismissButton = {
                TextButton(onClick = { editingTarget = null }) {
                    Text("İptal")
                }
            }
        )
    }

    val zoomPreviewPath = state.sourcePreviewPath
    if (showSourceZoomDialog && !zoomPreviewPath.isNullOrBlank()) {
        Dialog(
            onDismissRequest = { showSourceZoomDialog = false },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Surface(
                color = MaterialTheme.colorScheme.background,
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("table_source_zoom_dialog")
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    ZoomableDocumentContainer(
                        modifier = Modifier.fillMaxSize(),
                        resetKey = zoomPreviewPath,
                        testTagPrefix = "table_source_zoom"
                    ) {
                        AsyncImage(
                            model = File(zoomPreviewPath),
                            contentDescription = "Yakınlaştırılmış tablo kaynak görseli",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    IconButton(
                        onClick = { showSourceZoomDialog = false },
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(16.dp)
                            .testTag("table_source_zoom_close")
                    ) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Yakınlaştırmayı kapat",
                                modifier = Modifier.padding(8.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
