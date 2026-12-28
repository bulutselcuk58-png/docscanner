package com.example.ui.screens

import com.example.ui.theme.ToolAccentSlate

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.QrCode2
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
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.DocumentWithPages
import com.example.scanner.BatchQrSheetHelper
import com.example.scanner.BatchQrSheetLayout
import com.example.scanner.DocumentCategory
import com.example.scanner.DocumentWorkflowStatus
import com.example.viewmodel.BatchQrSheetUiState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import com.example.core.safeLaunchActivityResult
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BatchQrSheetScreen(
    allDocuments: List<DocumentWithPages>,
    allStatuses: Map<Long, DocumentWorkflowStatus>,
    state: BatchQrSheetUiState,
    onBack: () -> Unit,
    onToggleDocument: (Long) -> Unit,
    onSelectAll: (List<Long>) -> Unit,
    onClearSelection: () -> Unit,
    onLayoutChange: (BatchQrSheetLayout) -> Unit,
    onCutGuidesChange: (Boolean) -> Unit,
    onShelfPrefixChange: (String) -> Unit,
    onExportAndSharePdf: () -> Unit,
    onSavePdfToUri: (Uri) -> Unit
) {
    BackHandler { onBack() }

    val context = LocalContext.current
    var searchQuery by remember { mutableStateOf("") }
    var previewPath by remember { mutableStateOf<String?>(null) }

    val savePdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri ->
        if (uri != null) onSavePdfToUri(uri)
    }

    val filteredDocs = remember(allDocuments, searchQuery) {
        val q = searchQuery.trim().lowercase()
        if (q.isEmpty()) allDocuments
        else allDocuments.filter { doc ->
            doc.document.title.lowercase().contains(q) ||
                DocumentCategory.fromKey(doc.document.categoryKey).label.lowercase().contains(q)
        }
    }

    val selectedDocs = remember(allDocuments, state.selectedDocIds) {
        allDocuments.filter { it.document.id in state.selectedDocIds }
    }

    LaunchedEffect(selectedDocs, allStatuses, state.layout, state.includeCutGuides, state.shelfPrefix) {
        if (selectedDocs.isEmpty()) {
            previewPath = null
        } else {
            val rendered = withContext(Dispatchers.IO) {
                val labels = selectedDocs.map { doc ->
                    BatchQrSheetHelper.buildLabelForDocument(
                        doc = doc,
                        workflowStatus = allStatuses[doc.document.id] ?: DocumentWorkflowStatus.NONE,
                        shelfPrefix = state.shelfPrefix
                    )
                }
                BatchQrSheetHelper.renderFirstPagePreviewFile(
                    context = context,
                    labels = labels,
                    layout = state.layout,
                    includeCutGuides = state.includeCutGuides
                )?.absolutePath
            }
            previewPath = rendered
        }
    }

    val accent = ToolAccentSlate
    val pageEstimate = if (selectedDocs.isEmpty()) 0 else ((selectedDocs.size - 1) / state.layout.perPage) + 1

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "Toplu QR Etiket Sayfası (A4)",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${selectedDocs.size} belge seçili • $pageEstimate A4 sayfa",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("batch_qr_back_button")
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
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = "A4 Sayfa Düzeni",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                                BatchQrSheetLayout.entries.forEachIndexed { idx, option ->
                                    SegmentedButton(
                                        selected = state.layout == option,
                                        onClick = { onLayoutChange(option) },
                                        shape = SegmentedButtonDefaults.itemShape(
                                            index = idx,
                                            count = BatchQrSheetLayout.entries.size
                                        ),
                                        modifier = Modifier.testTag("batch_qr_layout_${option.name.lowercase()}")
                                    ) {
                                        Text(
                                            text = if (option == BatchQrSheetLayout.SIX_PER_PAGE) "2×3 (6 Büyük)" else "2×4 (8 Kompakt)",
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                            Text(
                                text = state.layout.subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            OutlinedTextField(
                                value = state.shelfPrefix,
                                onValueChange = onShelfPrefixChange,
                                label = { Text("Ortak Raf / Dolap Konumu (isteğe bağlı)") },
                                placeholder = { Text("Örn: Muhasebe Dolap B • Raf 2") },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("batch_qr_shelf_input")
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Kesim çizgilerini göster",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Medium
                                    )
                                    Text(
                                        text = "Makas veya giyotin kesimi için kesikli çerçeve",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Switch(
                                    checked = state.includeCutGuides,
                                    onCheckedChange = onCutGuidesChange,
                                    modifier = Modifier.testTag("batch_qr_cut_guides_switch")
                                )
                            }
                        }
                    }
                }

                if (previewPath != null) {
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
                                    Text(
                                        text = "A4 Sayfa Önizleme (Sayfa 1)",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "$pageEstimate sayfa",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = accent
                                    )
                                }
                                AsyncImage(
                                    model = File(previewPath!!),
                                    contentDescription = "A4 toplu QR etiket önizlemesi",
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .aspectRatio(595f / 842f)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(Color.White)
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Button(
                                        onClick = onExportAndSharePdf,
                                        enabled = selectedDocs.isNotEmpty() && !state.isExporting,
                                        colors = ButtonDefaults.buttonColors(containerColor = accent),
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("batch_qr_export_pdf_button")
                                    ) {
                                        if (state.isExporting) {
                                            CircularProgressIndicator(
                                                strokeWidth = 2.dp,
                                                color = Color.White,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                        } else {
                                            Icon(Icons.Rounded.Print, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                        }
                                        Text("Yazdır / Paylaş")
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            safeLaunchActivityResult(
                                                context = context,
                                                launcher = savePdfLauncher,
                                                input = "Toplu_QR_Etiket_A4.pdf",
                                                source = "Toplu QR PDF Kaydet"
                                            )
                                        },
                                        enabled = selectedDocs.isNotEmpty() && !state.isExporting,
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("batch_qr_save_pdf_button")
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

                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Etiketlenecek Belgeleri Seçin (${allDocuments.size})",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                TextButton(
                                    onClick = { onSelectAll(filteredDocs.map { it.document.id }) },
                                    modifier = Modifier.testTag("batch_qr_select_all_button")
                                ) {
                                    Text("Tümünü Seç")
                                }
                                if (state.selectedDocIds.isNotEmpty()) {
                                    TextButton(
                                        onClick = onClearSelection,
                                        modifier = Modifier.testTag("batch_qr_clear_button")
                                    ) {
                                        Text("Temizle")
                                    }
                                }
                            }
                        }

                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            placeholder = { Text("Belge adı veya kategori ara…") },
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
                                .testTag("batch_qr_search_input")
                        )
                    }
                }

                if (filteredDocs.isEmpty()) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(18.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(Icons.Rounded.QrCode2, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(
                                    text = if (allDocuments.isEmpty()) "Henüz kayıtlı belge bulunmuyor." else "Aramayla eşleşen belge yok.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                } else {
                    items(filteredDocs, key = { "bqr_${it.document.id}" }) { doc ->
                        val isSelected = doc.document.id in state.selectedDocIds
                        val category = DocumentCategory.fromKey(doc.document.categoryKey)
                        val status = allStatuses[doc.document.id] ?: DocumentWorkflowStatus.NONE
                        Surface(
                            onClick = { onToggleDocument(doc.document.id) },
                            shape = RoundedCornerShape(14.dp),
                            color = if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f) else MaterialTheme.colorScheme.surface,
                            border = BorderStroke(
                                width = if (isSelected) 1.5.dp else 1.dp,
                                color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("batch_qr_doc_item_${doc.document.id}")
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
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "${category.label} • ${doc.pages.size} sayfa",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        if (status != DocumentWorkflowStatus.NONE) {
                                            Surface(
                                                shape = RoundedCornerShape(6.dp),
                                                color = Color(status.colorArgb).copy(alpha = 0.14f)
                                            ) {
                                                Text(
                                                    text = status.label,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = Color(status.colorArgb),
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
