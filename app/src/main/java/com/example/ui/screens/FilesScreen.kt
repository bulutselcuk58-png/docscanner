package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.DriveFileMove
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MergeType
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Tag
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.Timeline
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.ViewAgenda
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.AppSettings
import com.example.data.DocumentWithPages
import com.example.data.FolderEntity
import com.example.scanner.DateFilter
import com.example.scanner.DocumentCategory
import com.example.scanner.DocumentWorkflowStatus
import com.example.scanner.SortOrder
import com.example.ui.components.AdvancedFilterSheet
import com.example.ui.components.CategoryFolderRulesDialog
import com.example.ui.theme.FavoriteGold
import com.example.viewmodel.OcrIndexUiState
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun FilesScreen(
    documents: List<DocumentWithPages>,
    folders: List<FolderEntity>,
    selectedFolderId: Long?,
    settings: AppSettings,
    searchQuery: String,
    selectedCategory: DocumentCategory,
    sortOrder: SortOrder,
    onSearchChange: (String) -> Unit,
    onCategorySelect: (DocumentCategory) -> Unit,
    onFolderSelect: (Long?) -> Unit,
    onSortChange: (SortOrder) -> Unit,
    onToggleGrid: () -> Unit,
    onCreateFolder: (String) -> Unit,
    onDeleteFolder: (FolderEntity) -> Unit,
    onOpenDocument: (Long) -> Unit,
    onTogglePin: (DocumentWithPages) -> Unit = {},
    onSharePdf: (DocumentWithPages) -> Unit,
    onMergeDocuments: (List<DocumentWithPages>) -> Unit,
    onMoveDocsToFolder: (Set<Long>, Long?) -> Unit,
    onBatchDelete: (List<DocumentWithPages>) -> Unit,
    trashedCount: Int = 0,
    onOpenTrash: () -> Unit = {},
    lockedCount: Int = 0,
    onOpenVault: () -> Unit = {},
    onImportPdf: (Uri) -> Unit = {},
    dateFilter: DateFilter = DateFilter.ALL,
    favoritesOnly: Boolean = false,
    selectedTag: String? = null,
    availableTags: List<String> = emptyList(),
    onDateFilterChange: (DateFilter) -> Unit = {},
    onFavoritesOnlyChange: (Boolean) -> Unit = {},
    onTagSelect: (String?) -> Unit = {},
    onClearFilters: () -> Unit = {},
    onBatchUpdateCategory: (Set<Long>, DocumentCategory) -> Unit = { _, _ -> },
    onBatchApplyTags: (List<DocumentWithPages>, List<String>, Boolean) -> Unit = { _, _, _ -> },
    searchOcrOnly: Boolean = false,
    onToggleSearchOcrOnly: (Boolean) -> Unit = {},
    missingOcrCount: Int = 0,
    ocrIndexState: OcrIndexUiState = OcrIndexUiState(),
    onIndexMissingOcr: () -> Unit = {},
    onToggleAutoMoveByCategory: (Boolean) -> Unit = {},
    onSetCategoryFolderRule: (DocumentCategory, Long?) -> Unit = { _, _ -> },
    onApplyCategoryFolderRulesNow: () -> Unit = {},
    onOpenTimeline: () -> Unit = {},
    allStatuses: Map<Long, DocumentWorkflowStatus> = emptyMap(),
    onBatchUpdateStatus: (Set<Long>, DocumentWorkflowStatus) -> Unit = { _, _ -> },
    folderDocCounts: Map<Long?, Int> = emptyMap(),
    totalDocsAllFoldersCount: Int? = null,
    modifier: Modifier = Modifier
) {
    var showSearch by remember { mutableStateOf(false) }
    var showSortMenu by remember { mutableStateOf(false) }
    var showFilterSheet by remember { mutableStateOf(false) }
    var showNewFolderDialog by remember { mutableStateOf(false) }
    var isSelectionMode by remember { mutableStateOf(false) }
    var selectedIds by remember { mutableStateOf(setOf<Long>()) }
    var showMoveDialog by remember { mutableStateOf(false) }
    var showBatchCategoryDialog by remember { mutableStateOf(false) }
    var showBatchTagsDialog by remember { mutableStateOf(false) }
    var showBatchStatusDialog by remember { mutableStateOf(false) }
    var showBatchDeleteConfirm by remember { mutableStateOf(false) }
    var showRulesDialog by remember { mutableStateOf(false) }
    var pendingDeleteFolder by remember { mutableStateOf<FolderEntity?>(null) }
    var selectedStatusFilter by remember { mutableStateOf<DocumentWorkflowStatus?>(null) }

    BackHandler(enabled = isSelectionMode) {
        isSelectionMode = false
        selectedIds = emptySet()
    }

    val statusCounts = remember(documents, allStatuses) {
        val counts = mutableMapOf<DocumentWorkflowStatus, Int>()
        documents.forEach { d ->
            val st = allStatuses[d.document.id] ?: DocumentWorkflowStatus.NONE
            if (st != DocumentWorkflowStatus.NONE) {
                counts[st] = (counts[st] ?: 0) + 1
            }
        }
        counts
    }

    val displayedDocuments = remember(documents, allStatuses, selectedStatusFilter) {
        val filter = selectedStatusFilter
        if (filter == null) documents
        else documents.filter { (allStatuses[it.document.id] ?: DocumentWorkflowStatus.NONE) == filter }
    }

    val activeFilterCount = (if (dateFilter != DateFilter.ALL) 1 else 0) +
        (if (favoritesOnly) 1 else 0) +
        (if (!selectedTag.isNullOrBlank()) 1 else 0)

    val pdfPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) onImportPdf(uri)
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
    Column(
        modifier = Modifier.fillMaxSize()
    ) {
        // Header Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (isSelectionMode) {
                IconButton(
                    onClick = {
                        isSelectionMode = false
                        selectedIds = emptySet()
                    },
                    modifier = Modifier.testTag("files_exit_select_mode_button")
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = "Seçimi kapat")
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${selectedIds.size} belge seçildi",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Alttan toplu işlem seçin",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                val allSelected = displayedDocuments.isNotEmpty() && selectedIds.size == displayedDocuments.size
                TextButton(
                    onClick = {
                        selectedIds = if (allSelected) emptySet() else displayedDocuments.map { it.document.id }.toSet()
                    },
                    modifier = Modifier.testTag("files_select_all_button")
                ) {
                    Text(if (allSelected) "Temizle" else "Tümünü Seç")
                }
            } else {
                Text(
                    text = "Dosyalarım",
                    style = MaterialTheme.typography.headlineMedium,
                    modifier = Modifier.weight(1f)
                )
                if (documents.isNotEmpty()) {
                    IconButton(
                        onClick = onOpenTimeline,
                        modifier = Modifier.testTag("files_open_timeline_button")
                    ) {
                        Icon(Icons.Rounded.Timeline, contentDescription = "Zaman çizelgesi")
                    }
                    IconButton(
                        onClick = {
                            isSelectionMode = true
                            selectedIds = emptySet()
                        },
                        modifier = Modifier.testTag("files_enter_select_mode_button")
                    ) {
                        Icon(Icons.Rounded.Checklist, contentDescription = "Çoklu seçim")
                    }
                }
                IconButton(
                    onClick = {
                        showSearch = !showSearch
                        if (!showSearch) onSearchChange("")
                    },
                    modifier = Modifier.testTag("files_search_toggle")
                ) {
                    Icon(if (showSearch) Icons.Rounded.Close else Icons.Rounded.Search, contentDescription = "Ara")
                }
                IconButton(
                    onClick = { showFilterSheet = true },
                    modifier = Modifier.testTag("files_filter_button")
                ) {
                    BadgedBox(
                        badge = {
                            if (activeFilterCount > 0) {
                                Badge { Text("$activeFilterCount") }
                            }
                        }
                    ) {
                        Icon(
                            Icons.Rounded.Tune,
                            contentDescription = "Filtrele",
                            tint = if (activeFilterCount > 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
                IconButton(
                    onClick = { pdfPicker.launch(arrayOf("application/pdf")) },
                    modifier = Modifier.testTag("files_import_pdf_button")
                ) {
                    Icon(
                        Icons.Rounded.PictureAsPdf,
                        contentDescription = "PDF İçe Aktar",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
                IconButton(
                    onClick = { showNewFolderDialog = true },
                    modifier = Modifier.testTag("files_new_folder_button")
                ) {
                    Icon(Icons.Rounded.CreateNewFolder, contentDescription = "Yeni klasör")
                }
                Box {
                    IconButton(onClick = { showSortMenu = true }) {
                        Icon(Icons.AutoMirrored.Rounded.Sort, contentDescription = "Sırala")
                    }
                    DropdownMenu(expanded = showSortMenu, onDismissRequest = { showSortMenu = false }) {
                        SortOrder.entries.forEach { order ->
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = order.label,
                                        fontWeight = if (order == sortOrder) FontWeight.Bold else FontWeight.Normal,
                                        color = if (order == sortOrder) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                    )
                                },
                                onClick = {
                                    onSortChange(order)
                                    showSortMenu = false
                                }
                            )
                        }
                    }
                }
                IconButton(onClick = onToggleGrid) {
                    Icon(
                        if (settings.isGridView) Icons.Rounded.ViewAgenda else Icons.Rounded.GridView,
                        contentDescription = "Görünüm"
                    )
                }
            }
        }

        AnimatedVisibility(visible = showSearch && !isSelectionMode) {
            Column(modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = onSearchChange,
                    placeholder = {
                        Text(if (searchOcrOnly) "Belgelerin OCR metninde ara…" else "Belge veya OCR metni ara…")
                    },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { onSearchChange("") }) {
                                Icon(Icons.Rounded.Close, contentDescription = "Temizle")
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surface,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surface
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp)
                        .testTag("files_search_input")
                )

                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    item {
                        FilterChip(
                            selected = !searchOcrOnly,
                            onClick = { onToggleSearchOcrOnly(false) },
                            label = { Text("Tümü", style = MaterialTheme.typography.labelSmall) },
                            modifier = Modifier.testTag("files_search_mode_all")
                        )
                    }
                    item {
                        FilterChip(
                            selected = searchOcrOnly,
                            onClick = { onToggleSearchOcrOnly(true) },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Rounded.TextFields,
                                    contentDescription = null,
                                    modifier = Modifier.size(15.dp)
                                )
                            },
                            label = { Text("Sadece OCR Metni", style = MaterialTheme.typography.labelSmall) },
                            modifier = Modifier.testTag("files_search_mode_ocr")
                        )
                    }
                    if (ocrIndexState.isIndexing || missingOcrCount > 0) {
                        item {
                            FilterChip(
                                selected = ocrIndexState.isIndexing,
                                onClick = {
                                    if (!ocrIndexState.isIndexing) onIndexMissingOcr()
                                },
                                leadingIcon = {
                                    if (ocrIndexState.isIndexing) {
                                        CircularProgressIndicator(
                                            strokeWidth = 2.dp,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    } else {
                                        Icon(
                                            imageVector = Icons.Rounded.AutoAwesome,
                                            contentDescription = null,
                                            modifier = Modifier.size(15.dp)
                                        )
                                    }
                                },
                                label = {
                                    Text(
                                        text = if (ocrIndexState.isIndexing) {
                                            "İndeksleniyor (${ocrIndexState.currentDoc}/${ocrIndexState.totalDocs})"
                                        } else {
                                            "Eksik OCR İndeksle ($missingOcrCount)"
                                        },
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                },
                                modifier = Modifier.testTag("files_index_missing_ocr")
                            )
                        }
                    }
                }
            }
        }

        // Folder Row
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item {
                val allCount = totalDocsAllFoldersCount
                FolderChip(
                    label = if (allCount != null) "Tüm Klasörler ($allCount)" else "Tüm Klasörler",
                    selected = selectedFolderId == null,
                    onClick = { onFolderSelect(null) },
                    onLongDelete = null
                )
            }
            items(folders, key = { it.id }) { folder ->
                val fCount = folderDocCounts[folder.id]
                FolderChip(
                    label = if (fCount != null) "${folder.name} ($fCount)" else folder.name,
                    selected = selectedFolderId == folder.id,
                    onClick = { onFolderSelect(folder.id) },
                    onLongDelete = { pendingDeleteFolder = folder }
                )
            }
            item {
                val activeRulesCount = settings.categoryFolderRules.size
                FilterChip(
                    selected = activeRulesCount > 0 && settings.autoMoveByCategoryEnabled,
                    onClick = { showRulesDialog = true },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.DriveFileMove,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    label = {
                        Text(
                            text = if (activeRulesCount > 0) "Kurallar ($activeRulesCount)" else "Klasör Kuralları",
                            style = MaterialTheme.typography.labelSmall
                        )
                    },
                    modifier = Modifier.testTag("files_rules_button")
                )
            }
        }

        // Category Row
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 2.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(DocumentCategory.entries) { cat ->
                FilterChip(
                    selected = cat == selectedCategory,
                    onClick = { onCategorySelect(cat) },
                    label = { Text(cat.label, style = MaterialTheme.typography.labelSmall) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer
                    ),
                    shape = RoundedCornerShape(10.dp)
                )
            }
        }

        // Status Filter Row (only statuses that exist + Tümü, or quick presets when any status exists)
        if (statusCounts.isNotEmpty() || selectedStatusFilter != null) {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item {
                    FilterChip(
                        selected = selectedStatusFilter == null,
                        onClick = { selectedStatusFilter = null },
                        label = {
                            Text(
                                text = "Tüm Durumlar",
                                style = MaterialTheme.typography.labelSmall
                            )
                        },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.testTag("files_status_filter_all")
                    )
                }
                items(
                    DocumentWorkflowStatus.entries.filter { it != DocumentWorkflowStatus.NONE }
                ) { st ->
                    val count = statusCounts[st] ?: 0
                    val stColor = Color(st.colorArgb)
                    FilterChip(
                        selected = selectedStatusFilter == st,
                        onClick = {
                            selectedStatusFilter = if (selectedStatusFilter == st) null else st
                        },
                        leadingIcon = {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(stColor)
                            )
                        },
                        label = {
                            Text(
                                text = if (count > 0) "${st.label} ($count)" else st.label,
                                style = MaterialTheme.typography.labelSmall
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = stColor.copy(alpha = 0.16f),
                            selectedLabelColor = stColor
                        ),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.testTag("files_status_filter_${st.key.lowercase()}")
                    )
                }
            }
        }

        // Selection & Trash bar
        if (!isSelectionMode) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${displayedDocuments.size} belge",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    TextButton(
                        onClick = onOpenVault,
                        modifier = Modifier.testTag("files_vault_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Lock,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = if (lockedCount > 0) "Kasa ($lockedCount)" else "Kasa",
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                    TextButton(
                        onClick = onOpenTrash,
                        modifier = Modifier.testTag("files_trash_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = if (trashedCount > 0) "Çöp ($trashedCount)" else "Çöp",
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                    if (documents.isNotEmpty()) {
                        TextButton(onClick = { isSelectionMode = true }) {
                            Text("Toplu Seç", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }
        }

        if (displayedDocuments.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Rounded.Folder,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.outline,
                        modifier = Modifier.size(56.dp)
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = if (selectedStatusFilter != null) {
                            "${selectedStatusFilter!!.label} durumunda belge yok"
                        } else {
                            "Bu konumda belge yok"
                        },
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else if (settings.isGridView) {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 152.dp),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 100.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(displayedDocuments, key = { it.document.id }) { doc ->
                    val selected = doc.document.id in selectedIds
                    FileGridCard(
                        doc = doc,
                        workflowStatus = allStatuses[doc.document.id] ?: DocumentWorkflowStatus.NONE,
                        searchQuery = searchQuery,
                        isSelectionMode = isSelectionMode,
                        isSelected = selected,
                        onClick = {
                            if (isSelectionMode) {
                                selectedIds = if (selected) selectedIds - doc.document.id else selectedIds + doc.document.id
                            } else {
                                onOpenDocument(doc.document.id)
                            }
                        }
                    )
                }
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 100.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(displayedDocuments, key = { it.document.id }) { doc ->
                    val selected = doc.document.id in selectedIds
                    FileListRow(
                        doc = doc,
                        workflowStatus = allStatuses[doc.document.id] ?: DocumentWorkflowStatus.NONE,
                        searchQuery = searchQuery,
                        isSelectionMode = isSelectionMode,
                        isSelected = selected,
                        onClick = {
                            if (isSelectionMode) {
                                selectedIds = if (selected) selectedIds - doc.document.id else selectedIds + doc.document.id
                            } else {
                                onOpenDocument(doc.document.id)
                            }
                        },
                        onTogglePin = { onTogglePin(doc) },
                        onSharePdf = { onSharePdf(doc) }
                    )
                }
            }
        }
    }

    AnimatedVisibility(
        visible = isSelectionMode,
        enter = slideInVertically { it } + fadeIn(),
        exit = slideOutVertically { it } + fadeOut(),
        modifier = Modifier
            .align(Alignment.BottomCenter)
            .padding(start = 12.dp, end = 12.dp, bottom = 92.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            tonalElevation = 6.dp,
            shadowElevation = 8.dp,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("files_batch_action_bar")
        ) {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                item {
                    BatchActionPill(
                        icon = Icons.AutoMirrored.Rounded.DriveFileMove,
                        label = "Taşı",
                        enabled = selectedIds.isNotEmpty(),
                        tint = MaterialTheme.colorScheme.primary,
                        testTag = "files_batch_move_button",
                        onClick = { showMoveDialog = true }
                    )
                }
                item {
                    BatchActionPill(
                        icon = Icons.Rounded.Verified,
                        label = "Durum",
                        enabled = selectedIds.isNotEmpty(),
                        tint = Color(0xFF0F766E),
                        testTag = "files_batch_status_button",
                        onClick = { showBatchStatusDialog = true }
                    )
                }
                item {
                    BatchActionPill(
                        icon = Icons.Rounded.Tag,
                        label = "Etiket",
                        enabled = selectedIds.isNotEmpty(),
                        tint = Color(0xFF4F46E5),
                        testTag = "files_batch_tag_button",
                        onClick = { showBatchTagsDialog = true }
                    )
                }
                item {
                    BatchActionPill(
                        icon = Icons.Rounded.Category,
                        label = "Kategori",
                        enabled = selectedIds.isNotEmpty(),
                        tint = Color(0xFFD97706),
                        testTag = "files_batch_category_button",
                        onClick = { showBatchCategoryDialog = true }
                    )
                }
                item {
                    BatchActionPill(
                        icon = Icons.Rounded.MergeType,
                        label = "Birleştir",
                        enabled = selectedIds.size >= 2,
                        tint = Color(0xFF0284C7),
                        testTag = "files_batch_merge_button",
                        onClick = {
                            val chosen = documents.filter { it.document.id in selectedIds }
                            if (chosen.isNotEmpty()) onMergeDocuments(chosen)
                            isSelectionMode = false
                            selectedIds = emptySet()
                        }
                    )
                }
                item {
                    BatchActionPill(
                        icon = Icons.Rounded.DeleteOutline,
                        label = "Sil",
                        enabled = selectedIds.isNotEmpty(),
                        tint = MaterialTheme.colorScheme.error,
                        testTag = "files_batch_delete_button",
                        onClick = { showBatchDeleteConfirm = true }
                    )
                }
            }
        }
    }
}

    if (showNewFolderDialog) {
        var name by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showNewFolderDialog = false },
            title = { Text("Yeni Klasör") },
            text = {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    placeholder = { Text("Örn. Faturalar 2026") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (name.isNotBlank()) onCreateFolder(name)
                        showNewFolderDialog = false
                    }
                ) { Text("Oluştur") }
            },
            dismissButton = {
                TextButton(onClick = { showNewFolderDialog = false }) { Text("İptal") }
            }
        )
    }

    if (showRulesDialog) {
        CategoryFolderRulesDialog(
            settings = settings,
            folders = folders,
            onToggleEnabled = onToggleAutoMoveByCategory,
            onSetRule = onSetCategoryFolderRule,
            onApplyRulesNow = onApplyCategoryFolderRulesNow,
            onDismiss = { showRulesDialog = false }
        )
    }

    if (showMoveDialog) {
        var inlineFolderName by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showMoveDialog = false },
            title = { Text("${selectedIds.size} Belgeyi Klasöre Taşı") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        OutlinedTextField(
                            value = inlineFolderName,
                            onValueChange = { inlineFolderName = it.take(32) },
                            placeholder = { Text("Yeni klasör adı…") },
                            singleLine = true,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("move_dialog_new_folder_input")
                        )
                        IconButton(
                            onClick = {
                                val clean = inlineFolderName.trim()
                                if (clean.isNotEmpty()) {
                                    onCreateFolder(clean)
                                    inlineFolderName = ""
                                }
                            },
                            enabled = inlineFolderName.isNotBlank(),
                            modifier = Modifier.testTag("move_dialog_create_folder_btn")
                        ) {
                            Icon(
                                Icons.Rounded.Add,
                                contentDescription = "Yeni klasör ekle",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                    HorizontalDivider()
                    Surface(
                        onClick = {
                            onMoveDocsToFolder(selectedIds, null)
                            showMoveDialog = false
                            isSelectionMode = false
                            selectedIds = emptySet()
                        },
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Folder, contentDescription = null)
                            Spacer(modifier = Modifier.width(10.dp))
                            Text("Ana Klasör (Klasörsüz)")
                        }
                    }
                    folders.forEach { folder ->
                        Surface(
                            onClick = {
                                onMoveDocsToFolder(selectedIds, folder.id)
                                showMoveDialog = false
                                isSelectionMode = false
                                selectedIds = emptySet()
                            },
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.Folder, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(folder.name)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showMoveDialog = false }) { Text("Kapat") }
            }
        )
    }

    if (showBatchStatusDialog) {
        AlertDialog(
            onDismissRequest = { showBatchStatusDialog = false },
            title = { Text("Toplu Durum Ata") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "${selectedIds.size} seçili belge için durum etiketi seçin:",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    DocumentWorkflowStatus.entries.forEach { st ->
                        val stColor = Color(st.colorArgb)
                        Surface(
                            onClick = {
                                onBatchUpdateStatus(selectedIds, st)
                                showBatchStatusDialog = false
                                isSelectionMode = false
                                selectedIds = emptySet()
                            },
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("batch_status_${st.key.lowercase()}")
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(12.dp)
                                        .clip(CircleShape)
                                        .background(stColor)
                                )
                                Text(
                                    text = if (st == DocumentWorkflowStatus.NONE) "Durumu Kaldır (Yok)" else st.label,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showBatchStatusDialog = false }) { Text("Kapat") }
            }
        )
    }

    pendingDeleteFolder?.let { folder ->
        AlertDialog(
            onDismissRequest = { pendingDeleteFolder = null },
            title = { Text("Klasörü sil?") },
            text = { Text("\"${folder.name}\" klasörü silinecek. İçindeki belgeler korunur ve klasörsüz listesine taşınır.") },
            confirmButton = {
                TextButton(onClick = {
                    onDeleteFolder(folder)
                    pendingDeleteFolder = null
                }) {
                    Text("Sil", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteFolder = null }) { Text("İptal") }
            }
        )
    }

    if (showBatchDeleteConfirm) {
        val chosenCount = selectedIds.size
        AlertDialog(
            onDismissRequest = { showBatchDeleteConfirm = false },
            title = { Text("Seçili belgeleri sil?") },
            text = { Text("$chosenCount belge çöp kutusuna taşınacak. İsterseniz daha sonra geri yükleyebilirsiniz.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        val chosen = documents.filter { it.document.id in selectedIds }
                        onBatchDelete(chosen)
                        showBatchDeleteConfirm = false
                        isSelectionMode = false
                        selectedIds = emptySet()
                    },
                    modifier = Modifier.testTag("files_batch_delete_confirm_button")
                ) {
                    Text("Sil", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showBatchDeleteConfirm = false }) { Text("İptal") }
            }
        )
    }

    if (showBatchCategoryDialog) {
        AlertDialog(
            onDismissRequest = { showBatchCategoryDialog = false },
            title = { Text("Toplu Kategori Ata") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "${selectedIds.size} seçili belge için yeni kategori seçin:",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    DocumentCategory.selectableCategories.forEach { cat ->
                        Surface(
                            onClick = {
                                onBatchUpdateCategory(selectedIds, cat)
                                showBatchCategoryDialog = false
                                isSelectionMode = false
                                selectedIds = emptySet()
                            },
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("batch_cat_${cat.key.lowercase()}")
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Category,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(cat.label, style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showBatchCategoryDialog = false }) { Text("Kapat") }
            }
        )
    }

    if (showBatchTagsDialog) {
        var tagsInput by remember { mutableStateOf("") }
        var replaceExisting by remember { mutableStateOf(false) }
        AlertDialog(
            onDismissRequest = { showBatchTagsDialog = false },
            title = { Text("Toplu Etiket Ata") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "${selectedIds.size} seçili belge için virgülle ayırarak etiket yazın:",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = tagsInput,
                        onValueChange = { tagsInput = it },
                        placeholder = { Text("Örn. Ödendi, 2026, Vergi") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("batch_tags_input")
                    )
                    if (availableTags.isNotEmpty()) {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(availableTags) { tag ->
                                FilterChip(
                                    selected = tagsInput.split(",").map { it.trim() }.contains(tag),
                                    onClick = {
                                        val current = tagsInput.split(",")
                                            .map { it.trim() }
                                            .filter { it.isNotEmpty() }
                                            .toMutableList()
                                        if (tag in current) current.remove(tag) else current.add(tag)
                                        tagsInput = current.joinToString(", ")
                                    },
                                    label = { Text(tag, style = MaterialTheme.typography.labelSmall) }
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
                            text = "Mevcut etiketlerin üzerine yaz",
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.weight(1f)
                        )
                        Switch(
                            checked = replaceExisting,
                            onCheckedChange = { replaceExisting = it },
                            modifier = Modifier.testTag("batch_tags_replace_switch")
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val parsed = tagsInput.split(",").map { it.trim() }.filter { it.isNotEmpty() }
                        val chosen = documents.filter { it.document.id in selectedIds }
                        onBatchApplyTags(chosen, parsed, replaceExisting)
                        showBatchTagsDialog = false
                        isSelectionMode = false
                        selectedIds = emptySet()
                    },
                    modifier = Modifier.testTag("batch_tags_save_button")
                ) { Text("Uygula") }
            },
            dismissButton = {
                TextButton(onClick = { showBatchTagsDialog = false }) { Text("İptal") }
            }
        )
    }

    if (showFilterSheet) {
        AdvancedFilterSheet(
            dateFilter = dateFilter,
            favoritesOnly = favoritesOnly,
            selectedTag = selectedTag,
            availableTags = availableTags,
            onDateFilterChange = onDateFilterChange,
            onFavoritesOnlyChange = onFavoritesOnlyChange,
            onTagSelect = onTagSelect,
            onClearAll = onClearFilters,
            onDismiss = { showFilterSheet = false }
        )
    }
}

@Composable
private fun FolderChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    onLongDelete: (() -> Unit)?
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
        border = if (selected) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Rounded.Folder,
                contentDescription = null,
                tint = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
            )
            if (onLongDelete != null && selected) {
                Spacer(modifier = Modifier.width(4.dp))
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "Klasörü sil",
                    tint = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier
                        .size(16.dp)
                        .clickable { onLongDelete() }
                )
            }
        }
    }
}

@Composable
private fun FileGridCard(
    doc: DocumentWithPages,
    workflowStatus: DocumentWorkflowStatus = DocumentWorkflowStatus.NONE,
    searchQuery: String = "",
    isSelectionMode: Boolean,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    Card(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(
            width = if (isSelected || doc.document.isPinned) 1.5.dp else 1.dp,
            color = when {
                isSelected -> MaterialTheme.colorScheme.primary
                doc.document.isPinned -> MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)
                else -> MaterialTheme.colorScheme.outlineVariant
            }
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(0.8f)
                    .background(MaterialTheme.colorScheme.surfaceContainerLow)
            ) {
                val cover = doc.coverPath
                if (cover != null && File(cover).exists()) {
                    AsyncImage(
                        model = File(cover),
                        contentDescription = doc.document.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.Description, contentDescription = null, tint = MaterialTheme.colorScheme.outline)
                    }
                }
                if (isSelectionMode) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(8.dp)
                            .size(26.dp)
                            .clip(CircleShape)
                            .background(if (isSelected) MaterialTheme.colorScheme.primary else Color.Black.copy(alpha = 0.45f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = "Seçili",
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                } else if (doc.document.isPinned || doc.document.isFavorite) {
                    Row(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(6.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (doc.document.isPinned) {
                            Box(
                                modifier = Modifier
                                    .size(24.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.9f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.PushPin,
                                    contentDescription = "Sabitlenmiş",
                                    tint = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }
                        if (doc.document.isFavorite) {
                            Icon(
                                imageVector = Icons.Rounded.Star,
                                contentDescription = "Favori",
                                tint = FavoriteGold,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
                if (doc.document.extractedText.isNotBlank()) {
                    Surface(
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.88f),
                        shape = RoundedCornerShape(6.dp),
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(6.dp)
                    ) {
                        Text(
                            text = "OCR",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                        )
                    }
                }
                Surface(
                    color = Color.Black.copy(alpha = 0.65f),
                    shape = RoundedCornerShape(6.dp),
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(6.dp)
                ) {
                    Text(
                        text = "${doc.pages.size} syf",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }
            Column(modifier = Modifier.padding(10.dp)) {
                Text(
                    text = doc.document.title,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = SimpleDateFormat("dd MMM yyyy", Locale("tr", "TR")).format(Date(doc.document.updatedAt)),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (workflowStatus != DocumentWorkflowStatus.NONE) {
                    val stColor = Color(workflowStatus.colorArgb)
                    Spacer(modifier = Modifier.height(4.dp))
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = stColor.copy(alpha = 0.14f)
                    ) {
                        Text(
                            text = workflowStatus.label,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = stColor,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
                val gridSnippet = buildOcrSearchSnippet(
                    extractedText = doc.document.extractedText,
                    query = searchQuery,
                    highlightColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    highlightBg = MaterialTheme.colorScheme.primaryContainer
                )
                if (gridSnippet != null) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        shape = RoundedCornerShape(6.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = gridSnippet,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FileListRow(
    doc: DocumentWithPages,
    workflowStatus: DocumentWorkflowStatus = DocumentWorkflowStatus.NONE,
    searchQuery: String = "",
    isSelectionMode: Boolean,
    isSelected: Boolean,
    onClick: () -> Unit,
    onTogglePin: () -> Unit,
    onSharePdf: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = if (isSelected || doc.document.isPinned) 1.5.dp else 1.dp,
            color = when {
                isSelected -> MaterialTheme.colorScheme.primary
                doc.document.isPinned -> MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)
                else -> MaterialTheme.colorScheme.outlineVariant
            }
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (isSelectionMode) {
                Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = "Seç",
                    tint = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                    modifier = Modifier.padding(end = 10.dp)
                )
            }
            Box(
                modifier = Modifier
                    .size(width = 48.dp, height = 64.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerLow),
                contentAlignment = Alignment.Center
            ) {
                val cover = doc.coverPath
                if (cover != null && File(cover).exists()) {
                    AsyncImage(
                        model = File(cover),
                        contentDescription = doc.document.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Icon(Icons.Rounded.Description, contentDescription = null)
                }
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(doc.document.title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    text = buildString {
                        append(DocumentCategory.fromKey(doc.document.categoryKey).label)
                        append(" • ")
                        append("${doc.pages.size} sayfa")
                        if (doc.document.extractedText.isNotBlank()) append(" • OCR")
                        if (doc.document.watermarkText.isNotBlank()) append(" • Filigran")
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (workflowStatus != DocumentWorkflowStatus.NONE) {
                    val stColor = Color(workflowStatus.colorArgb)
                    Spacer(modifier = Modifier.height(3.dp))
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = stColor.copy(alpha = 0.14f)
                    ) {
                        Text(
                            text = workflowStatus.label,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = stColor,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
                val rowSnippet = buildOcrSearchSnippet(
                    extractedText = doc.document.extractedText,
                    query = searchQuery,
                    highlightColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    highlightBg = MaterialTheme.colorScheme.primaryContainer
                )
                if (rowSnippet != null) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        shape = RoundedCornerShape(6.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = rowSnippet,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp)
                        )
                    }
                }
            }
            if (!isSelectionMode) {
                IconButton(onClick = onTogglePin) {
                    Icon(
                        imageVector = Icons.Rounded.PushPin,
                        contentDescription = if (doc.document.isPinned) "Sabitlemeyi kaldır" else "En üste sabitle",
                        tint = if (doc.document.isPinned) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                    )
                }
                IconButton(onClick = onSharePdf) {
                    Icon(Icons.Rounded.PictureAsPdf, contentDescription = "PDF Paylaş", tint = MaterialTheme.colorScheme.primary)
                }
            }
        }
    }
}

@Composable
private fun BatchActionPill(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    enabled: Boolean,
    tint: Color,
    testTag: String,
    onClick: () -> Unit
) {
    val activeTint = if (enabled) tint else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.35f)
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(14.dp),
        color = if (enabled) tint.copy(alpha = 0.12f) else MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, if (enabled) tint.copy(alpha = 0.25f) else MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.testTag(testTag)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = activeTint,
                modifier = Modifier.size(20.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = activeTint,
                maxLines = 1
            )
        }
    }
}




