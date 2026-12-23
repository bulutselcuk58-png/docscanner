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
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.DriveFileRenameOutline
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.FolderOff
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.MergeType
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Summarize
import androidx.compose.material.icons.rounded.Tag
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.Timeline
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.ViewAgenda
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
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
import com.example.scanner.AiOrganizeSuggestion
import com.example.scanner.BatchSecureArchivePdfConfig
import com.example.scanner.DateFilter
import com.example.scanner.DocumentCategory
import com.example.scanner.DocumentWorkflowStatus
import com.example.scanner.FOLDER_COLOR_PALETTE
import com.example.scanner.FilesSmartCollection
import com.example.scanner.SortOrder
import com.example.scanner.computeSmartCollectionCounts
import com.example.scanner.matchesSmartCollection
import com.example.scanner.sortFoldersWithPins
import com.example.ui.components.AdvancedFilterSheet
import com.example.ui.components.BatchSecureArchivePdfDialog
import com.example.ui.components.CategoryFolderRulesDialog
import com.example.ui.theme.FavoriteGold
import com.example.viewmodel.FilesAiOrganizeUiState
import com.example.viewmodel.OcrIndexUiState
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private data class DuplicateDocGroup(
    val id: String,
    val reason: String,
    val docs: List<DocumentWithPages>
)

private val DUPLICATE_TITLE_SUFFIX_REGEX = Regex("\\s*(?:\\(\\d+\\)|_\\d+|-\\s*kopya|kopya)$", RegexOption.IGNORE_CASE)
private val NON_ALNUM_TR_REGEX = Regex("[^a-z0-9çğıöşü]+")

private fun normalizeDuplicateTitle(raw: String): String {
    var s = raw.trim().lowercase(Locale("tr", "TR"))
    s = DUPLICATE_TITLE_SUFFIX_REGEX.replace(s, "").trim()
    s = NON_ALNUM_TR_REGEX.replace(s, " ").trim()
    return s
}

private fun extractDuplicateTokens(text: String): Set<String> {
    if (text.isBlank()) return emptySet()
    return NON_ALNUM_TR_REGEX
        .replace(text.lowercase(Locale("tr", "TR")), " ")
        .split(' ')
        .asSequence()
        .filter { it.length >= 3 }
        .take(120)
        .toSet()
}

private fun jaccardSimilarity(a: Set<String>, b: Set<String>): Float {
    if (a.isEmpty() || b.isEmpty()) return 0f
    val inter = a.count { it in b }
    if (inter == 0) return 0f
    val union = a.size + b.size - inter
    return if (union > 0) inter.toFloat() / union.toFloat() else 0f
}

private fun findDuplicateDocumentGroups(docs: List<DocumentWithPages>): List<DuplicateDocGroup> {
    if (docs.size < 2) return emptyList()
    val n = docs.size
    val parent = IntArray(n) { it }
    val reasons = HashMap<Int, String>()

    fun find(x: Int): Int {
        var cur = x
        while (parent[cur] != cur) {
            parent[cur] = parent[parent[cur]]
            cur = parent[cur]
        }
        return cur
    }

    fun union(a: Int, b: Int, reason: String) {
        val ra = find(a)
        val rb = find(b)
        if (ra != rb) {
            parent[rb] = ra
            if (!reasons.containsKey(ra)) reasons[ra] = reason
        }
    }

    val normTitles = docs.map { normalizeDuplicateTitle(it.document.title) }
    val tokenSets = docs.map { extractDuplicateTokens(it.document.extractedText) }

    for (i in 0 until n) {
        for (j in i + 1 until n) {
            val d1 = docs[i]
            val d2 = docs[j]
            val t1 = normTitles[i]
            val t2 = normTitles[j]

            val titleMatch = t1.length >= 4 && t1 == t2
            val sameReceipt = d1.document.receiptMerchant.isNotBlank() &&
                d1.document.receiptMerchant.equals(d2.document.receiptMerchant, ignoreCase = true) &&
                d1.document.receiptTotal.isNotBlank() &&
                d1.document.receiptTotal == d2.document.receiptTotal &&
                (d1.document.receiptDate.isBlank() || d1.document.receiptDate == d2.document.receiptDate)
            val ocrSim = if (d1.pages.size == d2.pages.size && tokenSets[i].size >= 6 && tokenSets[j].size >= 6) {
                jaccardSimilarity(tokenSets[i], tokenSets[j])
            } else {
                0f
            }

            when {
                sameReceipt -> union(i, j, "Aynı satıcı ve fatura tutarı")
                ocrSim >= 0.72f -> union(i, j, "OCR metni %${(ocrSim * 100).toInt()} eşleşiyor")
                titleMatch -> union(i, j, "Aynı veya benzer başlık")
            }
        }
    }

    val clusters = (0 until n).groupBy { find(it) }
    return clusters.entries
        .filter { it.value.size >= 2 }
        .map { (root, indices) ->
            val groupDocs = indices.map { docs[it] }.sortedByDescending { it.document.updatedAt }
            DuplicateDocGroup(
                id = "dup_${groupDocs.first().document.id}_${groupDocs.size}",
                reason = reasons[root] ?: "Benzer belge",
                docs = groupDocs
            )
        }
}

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
    onCancelIndexMissingOcr: () -> Unit = {},
    onToggleAutoMoveByCategory: (Boolean) -> Unit = {},
    onSetCategoryFolderRule: (DocumentCategory, Long?) -> Unit = { _, _ -> },
    onApplyCategoryFolderRulesNow: () -> Unit = {},
    onOpenTimeline: () -> Unit = {},
    allStatuses: Map<Long, DocumentWorkflowStatus> = emptyMap(),
    onBatchUpdateStatus: (Set<Long>, DocumentWorkflowStatus) -> Unit = { _, _ -> },
    folderDocCounts: Map<Long?, Int> = emptyMap(),
    totalDocsAllFoldersCount: Int? = null,
    aiOrganizeState: FilesAiOrganizeUiState = FilesAiOrganizeUiState(),
    onRunAiOrganize: (List<DocumentWithPages>) -> Unit = {},
    onToggleAiOrganizeSuggestion: (Long) -> Unit = {},
    onUpdateAiOrganizeTitle: (Long, String) -> Unit = { _, _ -> },
    onApplyAiOrganize: () -> Unit = {},
    onDismissAiOrganize: () -> Unit = {},
    onTrashDuplicateGroupCopies: (List<DocumentWithPages>) -> Unit = {},
    onOpenArchiveAssistant: () -> Unit = {},
    onOpenBriefingWithDocs: (Set<Long>) -> Unit = {},
    onShareSecureArchivePdf: (List<DocumentWithPages>, BatchSecureArchivePdfConfig) -> Unit = { _, _ -> },
    onSaveSecureArchivePdfToUri: (Uri, List<DocumentWithPages>, BatchSecureArchivePdfConfig) -> Unit = { _, _, _ -> },
    onQuickAutoFolderUnfiled: () -> Unit = {},
    onOpenPortfolioWithDocs: (List<Long>) -> Unit = {},
    onOpenArchiveStats: () -> Unit = {},
    onCleanEmptyFolders: () -> Unit = {},
    isAutoTagging: Boolean = false,
    onSmartAutoTag: (List<DocumentWithPages>) -> Unit = {},
    onBatchToggleFavorite: (List<DocumentWithPages>) -> Unit = {},
    onBatchTogglePin: (List<DocumentWithPages>) -> Unit = {},
    onBatchCatalogPdf: (List<DocumentWithPages>) -> Unit = {},
    onOpenCloudArchive: () -> Unit = {},
    onUpdateDocumentTags: (Long, List<String>) -> Unit = { _, _ -> },
    onTogglePinFolder: (Long) -> Unit = {},
    onSetFolderColor: (Long, Long?) -> Unit = { _, _ -> },
    modifier: Modifier = Modifier
) {
    var showSearch by remember { mutableStateOf(false) }
    var showSortMenu by remember { mutableStateOf(false) }
    var showFilterSheet by remember { mutableStateOf(false) }
    var showNewFolderDialog by remember { mutableStateOf(false) }
    var quickFolderDoc by remember { mutableStateOf<DocumentWithPages?>(null) }
    var quickTagsDoc by remember { mutableStateOf<DocumentWithPages?>(null) }
    var quickPreviewDoc by remember { mutableStateOf<DocumentWithPages?>(null) }
    var isSelectionMode by remember { mutableStateOf(false) }
    var selectedIds by remember { mutableStateOf(setOf<Long>()) }
    var showMoveDialog by remember { mutableStateOf(false) }
    var showBatchCategoryDialog by remember { mutableStateOf(false) }
    var showBatchTagsDialog by remember { mutableStateOf(false) }
    var showBatchStatusDialog by remember { mutableStateOf(false) }
    var showBatchSecurePdfDialog by remember { mutableStateOf(false) }
    var showBatchDeleteConfirm by remember { mutableStateOf(false) }
    var showRulesDialog by remember { mutableStateOf(false) }
    var showDuplicateFinderDialog by remember { mutableStateOf(false) }
    var pendingDeleteFolder by remember { mutableStateOf<FolderEntity?>(null) }
    var folderOptionsTarget by remember { mutableStateOf<FolderEntity?>(null) }
    var selectedStatusFilter by remember { mutableStateOf<DocumentWorkflowStatus?>(null) }
    var selectedSmartCollection by remember { mutableStateOf(FilesSmartCollection.ALL) }

    val sortedFolders = remember(folders, settings.pinnedFolderIds) {
        sortFoldersWithPins(folders, settings.pinnedFolderIds)
    }

    val duplicateGroups = remember(documents) {
        findDuplicateDocumentGroups(documents)
    }
    val extraDuplicateCount = remember(duplicateGroups) {
        duplicateGroups.sumOf { (it.docs.size - 1).coerceAtLeast(0) }
    }

    BackHandler(enabled = isSelectionMode) {
        isSelectionMode = false
        selectedIds = emptySet()
    }

    val smartCollectionCounts = remember(documents, allStatuses) {
        computeSmartCollectionCounts(documents, allStatuses)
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

    val displayedDocuments = remember(documents, allStatuses, selectedStatusFilter, selectedSmartCollection) {
        val nowMs = System.currentTimeMillis()
        val filter = selectedStatusFilter
        documents.filter { doc ->
            val st = allStatuses[doc.document.id] ?: DocumentWorkflowStatus.NONE
            val matchesStatus = filter == null || st == filter
            val matchesSmart = matchesSmartCollection(doc, selectedSmartCollection, st, nowMs)
            matchesStatus && matchesSmart
        }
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
                IconButton(
                    onClick = onOpenArchiveStats,
                    modifier = Modifier.testTag("files_open_archive_stats_button")
                ) {
                    Icon(
                        Icons.Rounded.BarChart,
                        contentDescription = "Arşiv istatistikleri",
                        tint = Color(0xFF0F766E)
                    )
                }
                IconButton(onClick = onToggleGrid) {
                    Icon(
                        if (settings.isGridView) Icons.Rounded.ViewAgenda else Icons.Rounded.GridView,
                        contentDescription = "Görünüm"
                    )
                }
            }
        }
        val emptyFolderCount = remember(folders, folderDocCounts) {
            folders.count { (folderDocCounts[it.id] ?: 0) == 0 }
        }
        if (emptyFolderCount > 0 && !isSelectionMode) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = Color(0xFFBE123C).copy(alpha = 0.08f),
                border = BorderStroke(1.dp, Color(0xFFBE123C).copy(alpha = 0.24f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp)
                    .clickable(onClick = onCleanEmptyFolders)
                    .testTag("files_clean_empty_folders_banner")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Rounded.FolderOff, contentDescription = null, tint = Color(0xFFBE123C), modifier = Modifier.size(18.dp))
                    Text(
                        text = "$emptyFolderCount boş klasörü tek dokunuşla temizle",
                        style = MaterialTheme.typography.labelLarge,
                        color = Color(0xFFBE123C),
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.weight(1f)
                    )
                    Icon(Icons.Rounded.CleaningServices, contentDescription = "Temizle", tint = Color(0xFFBE123C), modifier = Modifier.size(18.dp))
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
                            selected = selectedCategory == DocumentCategory.INVOICE,
                            onClick = {
                                onCategorySelect(if (selectedCategory == DocumentCategory.INVOICE) DocumentCategory.ALL else DocumentCategory.INVOICE)
                            },
                            label = { Text("Fatura", style = MaterialTheme.typography.labelSmall) },
                            modifier = Modifier.testTag("files_quick_invoice")
                        )
                    }
                    item {
                        FilterChip(
                            selected = selectedCategory == DocumentCategory.CONTRACT,
                            onClick = {
                                onCategorySelect(if (selectedCategory == DocumentCategory.CONTRACT) DocumentCategory.ALL else DocumentCategory.CONTRACT)
                            },
                            label = { Text("Sözleşme", style = MaterialTheme.typography.labelSmall) },
                            modifier = Modifier.testTag("files_quick_contract")
                        )
                    }
                    item {
                        FilterChip(
                            selected = favoritesOnly,
                            onClick = { onFavoritesOnlyChange(!favoritesOnly) },
                            label = { Text("Favoriler", style = MaterialTheme.typography.labelSmall) },
                            modifier = Modifier.testTag("files_quick_favorites")
                        )
                    }
                    item {
                        FilterChip(
                            selected = dateFilter == DateFilter.TODAY,
                            onClick = {
                                onDateFilterChange(if (dateFilter == DateFilter.TODAY) DateFilter.ALL else DateFilter.TODAY)
                            },
                            label = { Text("Bugün", style = MaterialTheme.typography.labelSmall) },
                            modifier = Modifier.testTag("files_quick_today")
                        )
                    }
                    item {
                        FilterChip(
                            selected = dateFilter == DateFilter.LAST_7_DAYS,
                            onClick = {
                                onDateFilterChange(if (dateFilter == DateFilter.LAST_7_DAYS) DateFilter.ALL else DateFilter.LAST_7_DAYS)
                            },
                            label = { Text("Son 7 Gün", style = MaterialTheme.typography.labelSmall) },
                            modifier = Modifier.testTag("files_quick_week")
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
                                    if (ocrIndexState.isIndexing) onCancelIndexMissingOcr() else onIndexMissingOcr()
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
                                            "Durdur (${ocrIndexState.currentDoc}/${ocrIndexState.totalDocs})"
                                        } else {
                                            "Eksik OCR Tara ($missingOcrCount)"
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

        // Smart Collections Strip
        if (!isSelectionMode && documents.isNotEmpty()) {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.testTag("files_smart_collections_row")
            ) {
                items(FilesSmartCollection.entries) { col ->
                    val cnt = smartCollectionCounts[col] ?: 0
                    val isSel = selectedSmartCollection == col
                    FilterChip(
                        selected = isSel,
                        onClick = {
                            selectedSmartCollection = if (isSel && col != FilesSmartCollection.ALL) {
                                FilesSmartCollection.ALL
                            } else {
                                col
                            }
                        },
                        label = {
                            Text(
                                text = if (cnt > 0 && col != FilesSmartCollection.ALL) "${col.label} ($cnt)" else col.label,
                                style = MaterialTheme.typography.labelSmall
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer
                        ),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.testTag("files_smart_col_${col.key.lowercase()}")
                    )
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
                    isPinned = false,
                    accentColorArgb = null,
                    onClick = { onFolderSelect(null) },
                    onLongClick = null,
                    onOpenOptions = null
                )
            }
            items(sortedFolders, key = { it.id }) { folder ->
                val fCount = folderDocCounts[folder.id]
                FolderChip(
                    label = if (fCount != null) "${folder.name} ($fCount)" else folder.name,
                    selected = selectedFolderId == folder.id,
                    isPinned = folder.id in settings.pinnedFolderIds,
                    accentColorArgb = settings.folderColorMap[folder.id],
                    onClick = { onFolderSelect(folder.id) },
                    onLongClick = { folderOptionsTarget = folder },
                    onOpenOptions = { folderOptionsTarget = folder }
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
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "${displayedDocuments.size} belge",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Surface(
                        onClick = { showSortMenu = true },
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.testTag("files_active_sort_pill")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Sort,
                                contentDescription = "Sıralama kriteri",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = sortOrder.label,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1
                            )
                        }
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.horizontalScroll(rememberScrollState())
                ) {
                    TextButton(
                        onClick = onOpenCloudArchive,
                        contentPadding = PaddingValues(horizontal = 8.dp),
                        modifier = Modifier.testTag("files_open_cloud_archive_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CloudDone,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Bulut",
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                    TextButton(
                        onClick = onOpenVault,
                        contentPadding = PaddingValues(horizontal = 8.dp),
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
                        contentPadding = PaddingValues(horizontal = 8.dp),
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
                        TextButton(
                            onClick = { isSelectionMode = true },
                            contentPadding = PaddingValues(horizontal = 8.dp)
                        ) {
                            Text("Toplu Seç", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }

            // Smart Archive Strip: AI Auto-Organizer & Duplicate Finder
            if (documents.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        onClick = { onRunAiOrganize(displayedDocuments.ifEmpty { documents }) },
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("files_ai_organize_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = "YZ Akıllı Düzenle",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "YZ Akıllı Düzenle",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "Ad, etiket & klasör öner",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.78f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    val dupColor = if (extraDuplicateCount > 0) Color(0xFFB45309) else MaterialTheme.colorScheme.onSurfaceVariant
                    Surface(
                        onClick = { showDuplicateFinderDialog = true },
                        shape = RoundedCornerShape(12.dp),
                        color = if (extraDuplicateCount > 0) Color(0xFFFEF3C7) else MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(
                            1.dp,
                            if (extraDuplicateCount > 0) Color(0xFFF59E0B).copy(alpha = 0.5f) else MaterialTheme.colorScheme.outlineVariant
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("files_duplicate_finder_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ContentCopy,
                                contentDescription = "Çift Belge Bulucu",
                                tint = dupColor,
                                modifier = Modifier.size(18.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (extraDuplicateCount > 0) "Çift Belgeler ($extraDuplicateCount)" else "Çift Belge Bul",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = if (extraDuplicateCount > 0) Color(0xFF92400E) else MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = if (duplicateGroups.isNotEmpty()) "${duplicateGroups.size} benzer grup" else "Kopyaları temizle",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (extraDuplicateCount > 0) Color(0xFF92400E).copy(alpha = 0.85f) else MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
                Surface(
                    onClick = onOpenArchiveAssistant,
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 2.dp)
                        .testTag("files_archive_assistant_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = "Tüm Arşiv YZ Asistanı",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "YZ Arşiv Asistanı",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                        Text(
                            text = "• Tüm belgelerde soru sor & kaynak bul",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.8f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                val unfiledCount = remember(documents) {
                    documents.count { it.document.folderId == null }
                }
                if (unfiledCount > 0 && selectedFolderId == null) {
                    Surface(
                        onClick = onQuickAutoFolderUnfiled,
                        shape = RoundedCornerShape(12.dp),
                        color = Color(0xFF0F766E).copy(alpha = 0.09f),
                        border = BorderStroke(1.dp, Color(0xFF0F766E).copy(alpha = 0.28f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 2.dp)
                            .testTag("files_quick_autofolder_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.DriveFileMove,
                                contentDescription = "Otomatik Klasörle",
                                tint = Color(0xFF0F766E),
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "Otomatik Klasörle ($unfiledCount belge)",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF0F766E)
                            )
                            Text(
                                text = "• Kategoriye göre tek dokunuşla yerleştir",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
                val untaggedDocsForStrip = remember(displayedDocuments) {
                    displayedDocuments.filter { it.document.tags.isBlank() }
                }
                val autoTagTargets = if (untaggedDocsForStrip.isNotEmpty()) untaggedDocsForStrip else displayedDocuments
                Surface(
                    onClick = { if (!isAutoTagging) onSmartAutoTag(autoTagTargets) },
                    shape = RoundedCornerShape(12.dp),
                    color = Color(0xFF4F46E5).copy(alpha = 0.08f),
                    border = BorderStroke(1.dp, Color(0xFF4F46E5).copy(alpha = 0.25f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 2.dp)
                        .testTag("files_smart_autotag_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (isAutoTagging) {
                            CircularProgressIndicator(
                                strokeWidth = 2.dp,
                                color = Color(0xFF4F46E5),
                                modifier = Modifier.size(16.dp)
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.Tag,
                                contentDescription = "Akıllı Otomatik Etiketle",
                                tint = Color(0xFF4F46E5),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Text(
                            text = when {
                                isAutoTagging -> "Akıllı Etiketler Üretiliyor…"
                                untaggedDocsForStrip.isNotEmpty() -> "Akıllı Oto-Etiketle (${untaggedDocsForStrip.size} etiketsiz)"
                                else -> "Tümünü Akıllı Etiketle (${displayedDocuments.size})"
                            },
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF4F46E5)
                        )
                        Text(
                            text = "• İçerikten otomatik etiket ekle",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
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
                        },
                        onLongClick = {
                            if (!isSelectionMode) {
                                isSelectionMode = true
                                selectedIds = setOf(doc.document.id)
                            } else {
                                selectedIds = if (selected) selectedIds - doc.document.id else selectedIds + doc.document.id
                            }
                        },
                        onTagClick = { tag ->
                            onTagSelect(if (selectedTag == tag) null else tag)
                        },
                        onMoveToFolder = { quickFolderDoc = doc },
                        onEditTags = { quickTagsDoc = doc },
                        onQuickPreview = { quickPreviewDoc = doc },
                        onTogglePin = { onTogglePin(doc) },
                        onSharePdf = { onSharePdf(doc) },
                        onDelete = { onBatchDelete(listOf(doc)) }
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
                        onLongClick = {
                            if (!isSelectionMode) {
                                isSelectionMode = true
                                selectedIds = setOf(doc.document.id)
                            } else {
                                selectedIds = if (selected) selectedIds - doc.document.id else selectedIds + doc.document.id
                            }
                        },
                        onTagClick = { tag ->
                            onTagSelect(if (selectedTag == tag) null else tag)
                        },
                        onMoveToFolder = { quickFolderDoc = doc },
                        onEditTags = { quickTagsDoc = doc },
                        onQuickPreview = { quickPreviewDoc = doc },
                        onTogglePin = { onTogglePin(doc) },
                        onSharePdf = { onSharePdf(doc) },
                        onDelete = { onBatchDelete(listOf(doc)) }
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
            Column(modifier = Modifier.fillMaxWidth()) {
                val allSelectedDock = displayedDocuments.isNotEmpty() && selectedIds.size == displayedDocuments.size
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 12.dp, end = 4.dp, top = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier
                            .weight(1f)
                            .horizontalScroll(rememberScrollState())
                    ) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                        ) {
                            Text(
                                text = "${selectedIds.size} seçili",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                        TextButton(
                            onClick = {
                                selectedIds = if (allSelectedDock) emptySet() else displayedDocuments.map { it.document.id }.toSet()
                            },
                            modifier = Modifier.testTag("files_batch_dock_select_all")
                        ) {
                            Text(if (allSelectedDock) "Temizle" else "Tümü", style = MaterialTheme.typography.labelMedium)
                        }
                        val untaggedIds = remember(displayedDocuments) {
                            displayedDocuments.filter { it.document.tags.isBlank() }.map { it.document.id }.toSet()
                        }
                        if (untaggedIds.isNotEmpty()) {
                            TextButton(
                                onClick = { selectedIds = untaggedIds },
                                modifier = Modifier.testTag("files_batch_dock_select_untagged")
                            ) {
                                Text("Etiketsiz (${untaggedIds.size})", style = MaterialTheme.typography.labelMedium)
                            }
                        }
                        val unfiledIds = remember(displayedDocuments) {
                            displayedDocuments.filter { it.document.folderId == null }.map { it.document.id }.toSet()
                        }
                        if (unfiledIds.isNotEmpty()) {
                            TextButton(
                                onClick = { selectedIds = unfiledIds },
                                modifier = Modifier.testTag("files_batch_dock_select_unfiled")
                            ) {
                                Text("Klasörsüz (${unfiledIds.size})", style = MaterialTheme.typography.labelMedium)
                            }
                        }
                        if (displayedDocuments.isNotEmpty()) {
                            TextButton(
                                onClick = {
                                    val allIds = displayedDocuments.map { it.document.id }.toSet()
                                    selectedIds = allIds - selectedIds
                                },
                                modifier = Modifier.testTag("files_batch_dock_invert")
                            ) {
                                Text("Ters Seç", style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                    IconButton(
                        onClick = {
                            isSelectionMode = false
                            selectedIds = emptySet()
                        },
                        modifier = Modifier.testTag("files_batch_dock_close")
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = "Toplu işlem çubuğunu kapat")
                    }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    item {
                        BatchActionPill(
                            icon = Icons.Rounded.Tag,
                            label = if (isAutoTagging) "Etiketliyor" else "Oto Etiket",
                            enabled = selectedIds.isNotEmpty() && !isAutoTagging,
                            tint = Color(0xFF4F46E5),
                            testTag = "files_batch_auto_tag_button",
                            onClick = {
                                val chosen = documents.filter { it.document.id in selectedIds }
                                if (chosen.isNotEmpty()) {
                                    onSmartAutoTag(chosen)
                                    isSelectionMode = false
                                    selectedIds = emptySet()
                                }
                            }
                        )
                    }
                    item {
                        BatchActionPill(
                            icon = Icons.Rounded.Star,
                            label = "Favori",
                            enabled = selectedIds.isNotEmpty(),
                            tint = Color(0xFFD97706),
                            testTag = "files_batch_favorite_button",
                            onClick = {
                                val chosen = documents.filter { it.document.id in selectedIds }
                                if (chosen.isNotEmpty()) {
                                    onBatchToggleFavorite(chosen)
                                    isSelectionMode = false
                                    selectedIds = emptySet()
                                }
                            }
                        )
                    }
                    item {
                        BatchActionPill(
                            icon = Icons.Rounded.PushPin,
                            label = "Sabitle",
                            enabled = selectedIds.isNotEmpty(),
                            tint = Color(0xFF0F766E),
                            testTag = "files_batch_pin_button",
                            onClick = {
                                val chosen = documents.filter { it.document.id in selectedIds }
                                if (chosen.isNotEmpty()) {
                                    onBatchTogglePin(chosen)
                                    isSelectionMode = false
                                    selectedIds = emptySet()
                                }
                            }
                        )
                    }
                    item {
                        BatchActionPill(
                            icon = Icons.Rounded.MenuBook,
                            label = "Katalog PDF",
                            enabled = selectedIds.isNotEmpty(),
                            tint = Color(0xFF334155),
                            testTag = "files_batch_catalog_pdf_button",
                            onClick = {
                                val chosen = displayedDocuments.filter { it.document.id in selectedIds }
                                if (chosen.isNotEmpty()) {
                                    onBatchCatalogPdf(chosen)
                                    isSelectionMode = false
                                    selectedIds = emptySet()
                                }
                            }
                        )
                    }
                    item {
                        BatchActionPill(
                            icon = Icons.Rounded.AutoAwesome,
                            label = "YZ Düzenle",
                            enabled = selectedIds.isNotEmpty(),
                            tint = Color(0xFF0F766E),
                            testTag = "files_batch_ai_organize_button",
                            onClick = {
                                val chosen = documents.filter { it.document.id in selectedIds }
                                if (chosen.isNotEmpty()) {
                                    onRunAiOrganize(chosen)
                                }
                            }
                        )
                    }
                    item {
                        BatchActionPill(
                            icon = Icons.Rounded.Lock,
                            label = "Güvenli PDF",
                            enabled = selectedIds.isNotEmpty(),
                            tint = Color(0xFF0F766E),
                            testTag = "files_batch_secure_pdf_button",
                            onClick = { showBatchSecurePdfDialog = true }
                        )
                    }
                    item {
                        BatchActionPill(
                            icon = Icons.Rounded.PictureAsPdf,
                            label = "Proje PDF",
                            enabled = selectedIds.isNotEmpty(),
                            tint = Color(0xFF1E3A8A),
                            testTag = "files_batch_portfolio_pdf_button",
                            onClick = {
                                val ordered = displayedDocuments
                                    .map { it.document.id }
                                    .filter { it in selectedIds }
                                isSelectionMode = false
                                selectedIds = emptySet()
                                onOpenPortfolioWithDocs(ordered)
                            }
                        )
                    }
                    item {
                        BatchActionPill(
                            icon = Icons.Rounded.Summarize,
                            label = "YZ Özet",
                            enabled = selectedIds.size >= 2,
                            tint = Color(0xFF4F46E5),
                            testTag = "files_batch_briefing_button",
                            onClick = {
                                val chosenIds = selectedIds
                                isSelectionMode = false
                                selectedIds = emptySet()
                                onOpenBriefingWithDocs(chosenIds)
                            }
                        )
                    }
                    item {
                        BatchActionPill(
                            icon = Icons.Rounded.Share,
                            label = "PDF Paylaş",
                            enabled = selectedIds.isNotEmpty(),
                            tint = Color(0xFF2563EB),
                            testTag = "files_batch_share_pdf_button",
                            onClick = {
                                val chosen = documents.filter { it.document.id in selectedIds }
                                if (chosen.size == 1) {
                                    onSharePdf(chosen.first())
                                } else if (chosen.size >= 2) {
                                    onMergeDocuments(chosen)
                                }
                                isSelectionMode = false
                                selectedIds = emptySet()
                            }
                        )
                    }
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
}

    folderOptionsTarget?.let { folder ->
        FolderOptionsDialog(
            folder = folder,
            isPinned = folder.id in settings.pinnedFolderIds,
            currentColorArgb = settings.folderColorMap[folder.id],
            onTogglePin = {
                onTogglePinFolder(folder.id)
            },
            onSelectColor = { argb ->
                onSetFolderColor(folder.id, argb)
            },
            onRequestDelete = {
                folderOptionsTarget = null
                pendingDeleteFolder = folder
            },
            onDismiss = { folderOptionsTarget = null }
        )
    }

    pendingDeleteFolder?.let { folder ->
        AlertDialog(
            onDismissRequest = { pendingDeleteFolder = null },
            title = { Text("Klasörü Sil") },
            text = { Text("${folder.name} klasörünü silmek istediğinize emin misiniz? İçindeki belgeler ana klasöre taşınır.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteFolder(folder)
                        pendingDeleteFolder = null
                    },
                    modifier = Modifier.testTag("confirm_delete_folder_btn")
                ) { Text("Sil", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteFolder = null }) { Text("İptal") }
            }
        )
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

    quickFolderDoc?.let { target ->
        var inlineFolderName by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { quickFolderDoc = null },
            title = { Text("Klasöre Taşı") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = target.document.title,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = inlineFolderName,
                            onValueChange = { inlineFolderName = it },
                            placeholder = { Text("Yeni klasör adı…") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(
                            onClick = {
                                val clean = inlineFolderName.trim()
                                if (clean.isNotEmpty()) {
                                    onCreateFolder(clean)
                                    inlineFolderName = ""
                                }
                            },
                            enabled = inlineFolderName.isNotBlank()
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = "Yeni klasör ekle", tint = MaterialTheme.colorScheme.primary)
                        }
                    }
                    HorizontalDivider()
                    Surface(
                        onClick = {
                            onMoveDocsToFolder(setOf(target.document.id), null)
                            quickFolderDoc = null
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
                                onMoveDocsToFolder(setOf(target.document.id), folder.id)
                                quickFolderDoc = null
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
                TextButton(onClick = { quickFolderDoc = null }) { Text("Kapat") }
            }
        )
    }

    quickTagsDoc?.let { target ->
        FileQuickTagsDialog(
            docTitle = target.document.title,
            initialTags = target.document.tagList,
            availableTags = availableTags,
            onSave = { tags ->
                onUpdateDocumentTags(target.document.id, tags)
                quickTagsDoc = null
            },
            onDismiss = { quickTagsDoc = null }
        )
    }

    quickFolderDoc?.let { target ->
        var inlineFolderName by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { quickFolderDoc = null },
            title = { Text("Klasöre Taşı") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = target.document.title,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = inlineFolderName,
                            onValueChange = { inlineFolderName = it },
                            placeholder = { Text("Yeni klasör adı…") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(
                            onClick = {
                                val clean = inlineFolderName.trim()
                                if (clean.isNotEmpty()) {
                                    onCreateFolder(clean)
                                    inlineFolderName = ""
                                }
                            },
                            enabled = inlineFolderName.isNotBlank()
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = "Yeni klasör ekle", tint = MaterialTheme.colorScheme.primary)
                        }
                    }
                    HorizontalDivider()
                    Surface(
                        onClick = {
                            onMoveDocsToFolder(setOf(target.document.id), null)
                            quickFolderDoc = null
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
                                onMoveDocsToFolder(setOf(target.document.id), folder.id)
                                quickFolderDoc = null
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
                TextButton(onClick = { quickFolderDoc = null }) { Text("Kapat") }
            }
        )
    }

    quickTagsDoc?.let { target ->
        FileQuickTagsDialog(
            docTitle = target.document.title,
            initialTags = target.document.tagList,
            availableTags = availableTags,
            onSave = { tags ->
                onUpdateDocumentTags(target.document.id, tags)
                quickTagsDoc = null
            },
            onDismiss = { quickTagsDoc = null }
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

    folderOptionsTarget?.let { folder ->
        FolderOptionsDialog(
            folder = folder,
            isPinned = folder.id in settings.pinnedFolderIds,
            currentColorArgb = settings.folderColorMap[folder.id],
            onTogglePin = {
                onTogglePinFolder(folder.id)
                folderOptionsTarget = null
            },
            onSelectColor = { argb ->
                onSetFolderColor(folder.id, argb)
            },
            onRequestDelete = {
                folderOptionsTarget = null
                pendingDeleteFolder = folder
            },
            onDismiss = { folderOptionsTarget = null }
        )
    }

    quickPreviewDoc?.let { previewTarget ->
        FilesQuickPreviewSheet(
            doc = previewTarget,
            folderName = folders.firstOrNull { it.id == previewTarget.document.folderId }?.name,
            workflowStatus = allStatuses[previewTarget.document.id] ?: DocumentWorkflowStatus.NONE,
            onOpenDetail = {
                quickPreviewDoc = null
                onOpenDocument(previewTarget.document.id)
            },
            onSharePdf = {
                quickPreviewDoc = null
                onSharePdf(previewTarget)
            },
            onDelete = {
                quickPreviewDoc = null
                onBatchDelete(listOf(previewTarget))
            },
            onDismiss = { quickPreviewDoc = null }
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
        val chosenDocsForTags = remember(documents, selectedIds) {
            documents.filter { it.document.id in selectedIds }
        }
        val smartSuggestedTags = remember(chosenDocsForTags) {
            val tr = Locale("tr", "TR")
            val combined = chosenDocsForTags.joinToString(" ") {
                "${it.document.title} ${DocumentCategory.fromKey(it.document.categoryKey).label} ${it.document.extractedText.take(400)}"
            }.lowercase(tr)
            val yearStr = SimpleDateFormat("yyyy", Locale.US).format(Date())
            buildList {
                if (listOf("fatura", "fiş", "fis", "kdv", "tutar", "toplam").any { it in combined }) add("Fatura")
                if (listOf("vergi", "beyanname", "kdv", "stopaj", "maliye").any { it in combined }) add("Vergi")
                if (listOf("sözleşme", "sozlesme", "kira", "protokol", "taahhüt").any { it in combined }) add("Sözleşme")
                if (listOf("garanti", "servis", "bakım", "bakim").any { it in combined }) add("Garanti")
                if (listOf("kimlik", "pasaport", "ehliyet", "nüfus").any { it in combined }) add("Kimlik")
                if (listOf("imza", "kaşe", "kase", "onay").any { it in combined }) add("İmzalı")
                if (listOf("sağlık", "saglik", "rapor", "reçete", "recete", "hastane").any { it in combined }) add("Sağlık")
                if (listOf("iban", "dekont", "havale", "eft", "banka").any { it in combined }) add("Banka")
                if (listOf("acil", "son gün", "son tarih", "vade").any { it in combined }) add("Acil")
                add(yearStr)
                add("Arşiv")
            }.distinct().take(8)
        }
        AlertDialog(
            onDismissRequest = { showBatchTagsDialog = false },
            title = { Text("Akıllı & Toplu Etiket Ata") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "${selectedIds.size} seçili belge için etiket yazın veya akıllı önerilere dokunun:",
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
                    if (smartSuggestedTags.isNotEmpty()) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.AutoAwesome,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Text(
                                        text = "Akıllı Öneriler",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    TextButton(
                                        onClick = {
                                            val current = tagsInput.split(",")
                                                .map { it.trim() }
                                                .filter { it.isNotEmpty() }
                                                .toMutableList()
                                            smartSuggestedTags.take(3).forEach { s ->
                                                if (current.none { it.equals(s, ignoreCase = true) }) current.add(s)
                                            }
                                            tagsInput = current.joinToString(", ")
                                        },
                                        modifier = Modifier.testTag("batch_tags_add_top_smart")
                                    ) {
                                        Text("İlk 3'ü Ekle", style = MaterialTheme.typography.labelSmall)
                                    }
                                    TextButton(
                                        onClick = {
                                            onSmartAutoTag(chosenDocsForTags)
                                            showBatchTagsDialog = false
                                            isSelectionMode = false
                                            selectedIds = emptySet()
                                        },
                                        enabled = !isAutoTagging,
                                        modifier = Modifier.testTag("batch_tags_ai_auto_button")
                                    ) {
                                        Text("YZ Oto-Etiketle", style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                            }
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                items(smartSuggestedTags) { tag ->
                                    val selected = tagsInput.split(",").map { it.trim() }.any { it.equals(tag, ignoreCase = true) }
                                    FilterChip(
                                        selected = selected,
                                        onClick = {
                                            val current = tagsInput.split(",")
                                                .map { it.trim() }
                                                .filter { it.isNotEmpty() }
                                                .toMutableList()
                                            val existingIdx = current.indexOfFirst { it.equals(tag, ignoreCase = true) }
                                            if (existingIdx >= 0) current.removeAt(existingIdx) else current.add(tag)
                                            tagsInput = current.joinToString(", ")
                                        },
                                        label = { Text(tag, style = MaterialTheme.typography.labelSmall) }
                                    )
                                }
                            }
                        }
                    }
                    if (availableTags.isNotEmpty()) {
                        Text(
                            text = "Mevcut Etiketler",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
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

    if (showBatchSecurePdfDialog) {
        val chosenDocs = remember(documents, selectedIds) {
            documents.filter { it.document.id in selectedIds }
        }
        if (chosenDocs.isNotEmpty()) {
            BatchSecureArchivePdfDialog(
                selectedDocCount = chosenDocs.size,
                initialTitle = if (chosenDocs.size == 1) chosenDocs.first().document.title else "Seçili Belgeler Arşivi",
                onDismiss = { showBatchSecurePdfDialog = false },
                onSharePdf = { cfg ->
                    onShareSecureArchivePdf(chosenDocs, cfg)
                    isSelectionMode = false
                    selectedIds = emptySet()
                },
                onSavePdfToUri = { uri, cfg ->
                    onSaveSecureArchivePdfToUri(uri, chosenDocs, cfg)
                    isSelectionMode = false
                    selectedIds = emptySet()
                }
            )
        }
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

    if (aiOrganizeState.isVisible) {
        FilesAiOrganizeDialog(
            state = aiOrganizeState,
            onToggleSuggestion = onToggleAiOrganizeSuggestion,
            onUpdateTitle = onUpdateAiOrganizeTitle,
            onRetry = { onRunAiOrganize(displayedDocuments.ifEmpty { documents }) },
            onApply = {
                onApplyAiOrganize()
                isSelectionMode = false
                selectedIds = emptySet()
            },
            onDismiss = onDismissAiOrganize
        )
    }

    if (showDuplicateFinderDialog) {
        DuplicateFinderDialog(
            groups = duplicateGroups,
            onOpenDocument = { docId ->
                showDuplicateFinderDialog = false
                onOpenDocument(docId)
            },
            onTrashDuplicates = { groupDocs ->
                onTrashDuplicateGroupCopies(groupDocs)
            },
            onMergeGroup = { groupDocs ->
                onMergeDocuments(groupDocs)
                showDuplicateFinderDialog = false
            },
            onDismiss = { showDuplicateFinderDialog = false }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FilesAiOrganizeDialog(
    state: FilesAiOrganizeUiState,
    onToggleSuggestion: (Long) -> Unit,
    onUpdateTitle: (Long, String) -> Unit,
    onRetry: () -> Unit,
    onApply: () -> Unit,
    onDismiss: () -> Unit
) {
    val selectedCount = state.suggestions.count { it.isSelected }
    AlertDialog(
        onDismissRequest = { if (!state.isApplying) onDismiss() },
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text("YZ Otomatik Adlandır & Klasörle", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }
        },
        text = {
            when {
                state.isLoading -> {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CircularProgressIndicator()
                        Text(
                            text = "Belgeler taranıyor; standart ad, etiket ve klasör önerileri hazırlanıyor…",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                state.errorMessage != null && state.suggestions.isEmpty() -> {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(state.errorMessage, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                        OutlinedButton(
                            onClick = onRetry,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Tekrar Dene")
                        }
                    }
                }
                else -> {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(360.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(state.suggestions, key = { it.documentId }) { item ->
                            AiOrganizeSuggestionCard(
                                item = item,
                                onToggle = { onToggleSuggestion(item.documentId) },
                                onTitleChange = { onUpdateTitle(item.documentId, it) }
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            if (!state.isLoading && state.suggestions.isNotEmpty()) {
                Button(
                    onClick = onApply,
                    enabled = selectedCount > 0 && !state.isApplying,
                    modifier = Modifier.testTag("files_ai_organize_apply_button")
                ) {
                    if (state.isApplying) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                        Spacer(Modifier.width(8.dp))
                    }
                    Text("Seçilenleri Uygula ($selectedCount)")
                }
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                enabled = !state.isApplying,
                modifier = Modifier.testTag("files_ai_organize_dismiss_button")
            ) {
                Text("Kapat")
            }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AiOrganizeSuggestionCard(
    item: AiOrganizeSuggestion,
    onToggle: () -> Unit,
    onTitleChange: (String) -> Unit
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (item.isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.28f) else MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(
            1.dp,
            if (item.isSelected) MaterialTheme.colorScheme.primary.copy(alpha = 0.45f) else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(
                    checked = item.isSelected,
                    onCheckedChange = { onToggle() },
                    modifier = Modifier.testTag("ai_org_check_${item.documentId}")
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Eski: ${item.originalTitle}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (item.reason.isNotBlank()) {
                        Text(
                            text = item.reason,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
            OutlinedTextField(
                value = item.suggestedTitle,
                onValueChange = onTitleChange,
                label = { Text("Önerilen Başlık") },
                singleLine = true,
                leadingIcon = { Icon(Icons.Rounded.DriveFileRenameOutline, contentDescription = null, modifier = Modifier.size(18.dp)) },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("ai_org_title_${item.documentId}")
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer
                ) {
                    Text(
                        text = item.suggestedCategory.label,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                    )
                }
                if (item.suggestedFolderName.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                    ) {
                        Text(
                            text = "Klasör: ${item.suggestedFolderName}",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                        )
                    }
                }
                item.suggestedTags.forEach { tag ->
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh
                    ) {
                        Text(
                            text = "#$tag",
                            style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DuplicateFinderDialog(
    groups: List<DuplicateDocGroup>,
    onOpenDocument: (Long) -> Unit,
    onTrashDuplicates: (List<DocumentWithPages>) -> Unit,
    onMergeGroup: (List<DocumentWithPages>) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Rounded.ContentCopy, contentDescription = null, tint = Color(0xFFB45309))
                Text("Çift Belge Bulucu", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }
        },
        text = {
            if (groups.isEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Rounded.CleaningServices, contentDescription = null, tint = Color(0xFF0F766E), modifier = Modifier.size(40.dp))
                    Text("Çift Belge Bulunmadı", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Text(
                        text = "Arşivinizdeki belgeler benzersiz görünüyor. Başlık, OCR içeriği veya fatura bilgisi eşleşen kopyalar burada listelenir.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(360.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(groups.indices.toList(), key = { groups[it].id }) { idx ->
                        val group = groups[idx]
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = Color(0xFFFEF3C7)
                                    ) {
                                        Text(
                                            text = group.reason,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = Color(0xFF92400E),
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                        )
                                    }
                                    Text(
                                        text = "${group.docs.size} belge",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }

                                group.docs.forEachIndexed { docIdx, dwp ->
                                    Surface(
                                        onClick = { onOpenDocument(dwp.document.id) },
                                        shape = RoundedCornerShape(10.dp),
                                        color = MaterialTheme.colorScheme.surface,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(width = 36.dp, height = 46.dp)
                                                    .clip(RoundedCornerShape(6.dp))
                                                    .background(MaterialTheme.colorScheme.surfaceContainerLow),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                val cov = dwp.coverPath
                                                if (cov != null && File(cov).exists()) {
                                                    AsyncImage(
                                                        model = File(cov),
                                                        contentDescription = dwp.document.title,
                                                        contentScale = ContentScale.Crop,
                                                        modifier = Modifier.fillMaxSize()
                                                    )
                                                } else {
                                                    Icon(Icons.Rounded.Description, contentDescription = null, modifier = Modifier.size(18.dp))
                                                }
                                            }
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = dwp.document.title,
                                                    style = MaterialTheme.typography.labelLarge,
                                                    fontWeight = FontWeight.SemiBold,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                val dateText = SimpleDateFormat("dd MMM HH:mm", Locale("tr", "TR"))
                                                    .format(Date(dwp.document.updatedAt))
                                                Text(
                                                    text = "${dwp.pages.size} syf • $dateText" + if (docIdx == 0) " • En yeni" else "",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = if (docIdx == 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    OutlinedButton(
                                        onClick = { onMergeGroup(group.docs) },
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("files_duplicate_merge_btn_$idx")
                                    ) {
                                        Text("Birleştir", maxLines = 1, style = MaterialTheme.typography.labelMedium)
                                    }
                                    Button(
                                        onClick = { onTrashDuplicates(group.docs) },
                                        modifier = Modifier
                                            .weight(1.4f)
                                            .testTag("files_duplicate_trash_btn_$idx")
                                    ) {
                                        Text("Kopyaları Çöpe At", maxLines = 1, style = MaterialTheme.typography.labelMedium)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("files_duplicate_close_button")
            ) {
                Text("Kapat")
            }
        }
    )
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun FolderChip(
    label: String,
    selected: Boolean,
    isPinned: Boolean = false,
    accentColorArgb: Long? = null,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null,
    onOpenOptions: (() -> Unit)? = null
) {
    val accentColor = accentColorArgb?.let { Color(it) }
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = when {
            selected -> accentColor ?: MaterialTheme.colorScheme.primary
            accentColor != null -> accentColor.copy(alpha = 0.08f)
            else -> MaterialTheme.colorScheme.surface
        },
        border = if (selected) null else BorderStroke(
            width = if (accentColor != null) 1.2.dp else 1.dp,
            color = accentColor?.copy(alpha = 0.45f) ?: MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            )
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (isPinned) {
                Icon(
                    imageVector = Icons.Rounded.PushPin,
                    contentDescription = "Sabitli klasör",
                    tint = if (selected) MaterialTheme.colorScheme.onPrimary else (accentColor ?: MaterialTheme.colorScheme.primary),
                    modifier = Modifier.size(14.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
            }
            if (accentColor != null && !selected) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(accentColor)
                )
                Spacer(modifier = Modifier.width(6.dp))
            } else {
                Icon(
                    imageVector = Icons.Rounded.Folder,
                    contentDescription = null,
                    tint = if (selected) MaterialTheme.colorScheme.onPrimary else (accentColor ?: MaterialTheme.colorScheme.primary),
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
            )
            if (onOpenOptions != null && selected) {
                Spacer(modifier = Modifier.width(6.dp))
                Icon(
                    imageVector = Icons.Rounded.Tune,
                    contentDescription = "Klasör seçenekleri",
                    tint = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier
                        .size(16.dp)
                        .clickable { onOpenOptions() }
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun FileGridCard(
    doc: DocumentWithPages,
    workflowStatus: DocumentWorkflowStatus = DocumentWorkflowStatus.NONE,
    searchQuery: String = "",
    isSelectionMode: Boolean,
    isSelected: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit = {},
    onTagClick: (String) -> Unit = {},
    onMoveToFolder: () -> Unit = {},
    onEditTags: () -> Unit = {},
    onQuickPreview: () -> Unit = {},
    onTogglePin: () -> Unit = {},
    onSharePdf: () -> Unit = {},
    onDelete: () -> Unit = {}
) {
    var menuExpanded by remember { mutableStateOf(false) }
    Card(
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
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            )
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
            Column(modifier = Modifier.padding(start = 10.dp, end = 2.dp, top = 8.dp, bottom = 10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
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
                    }
                    if (!isSelectionMode) {
                        Box {
                            IconButton(
                                onClick = { menuExpanded = true },
                                modifier = Modifier.testTag("files_grid_more_${doc.document.id}")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.MoreVert,
                                    contentDescription = "Seçenekler",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                            FileCardActionMenu(
                                expanded = menuExpanded,
                                isPinned = doc.document.isPinned,
                                onDismiss = { menuExpanded = false },
                                onQuickPreview = {
                                    menuExpanded = false
                                    onQuickPreview()
                                },
                                onMoveToFolder = {
                                    menuExpanded = false
                                    onMoveToFolder()
                                },
                                onEditTags = {
                                    menuExpanded = false
                                    onEditTags()
                                },
                                onTogglePin = {
                                    menuExpanded = false
                                    onTogglePin()
                                },
                                onSharePdf = {
                                    menuExpanded = false
                                    onSharePdf()
                                },
                                onDelete = {
                                    menuExpanded = false
                                    onDelete()
                                }
                            )
                        }
                    }
                }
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
                if (doc.document.tagList.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.horizontalScroll(rememberScrollState())
                    ) {
                        doc.document.tagList.take(3).forEach { tag ->
                            Surface(
                                onClick = { onTagClick(tag) },
                                shape = RoundedCornerShape(6.dp),
                                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f)
                            ) {
                                Text(
                                    text = "#$tag",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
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

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun FileListRow(
    doc: DocumentWithPages,
    workflowStatus: DocumentWorkflowStatus = DocumentWorkflowStatus.NONE,
    searchQuery: String = "",
    isSelectionMode: Boolean,
    isSelected: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit = {},
    onTagClick: (String) -> Unit = {},
    onMoveToFolder: () -> Unit = {},
    onEditTags: () -> Unit = {},
    onQuickPreview: () -> Unit = {},
    onTogglePin: () -> Unit,
    onSharePdf: () -> Unit,
    onDelete: () -> Unit = {}
) {
    var menuExpanded by remember { mutableStateOf(false) }
    Surface(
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
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            )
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
                if (doc.document.tagList.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.horizontalScroll(rememberScrollState())
                    ) {
                        doc.document.tagList.take(3).forEach { tag ->
                            Surface(
                                onClick = { onTagClick(tag) },
                                shape = RoundedCornerShape(6.dp),
                                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f)
                            ) {
                                Text(
                                    text = "#$tag",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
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
                IconButton(onClick = onSharePdf) {
                    Icon(Icons.Rounded.PictureAsPdf, contentDescription = "PDF Paylaş", tint = MaterialTheme.colorScheme.primary)
                }
                Box {
                    IconButton(
                        onClick = { menuExpanded = true },
                        modifier = Modifier.testTag("files_row_more_${doc.document.id}")
                    ) {
                        Icon(Icons.Rounded.MoreVert, contentDescription = "Seçenekler")
                    }
                    FileCardActionMenu(
                        expanded = menuExpanded,
                        isPinned = doc.document.isPinned,
                        onDismiss = { menuExpanded = false },
                        onQuickPreview = {
                            menuExpanded = false
                            onQuickPreview()
                        },
                        onMoveToFolder = {
                            menuExpanded = false
                            onMoveToFolder()
                        },
                        onEditTags = {
                            menuExpanded = false
                            onEditTags()
                        },
                        onTogglePin = {
                            menuExpanded = false
                            onTogglePin()
                        },
                        onSharePdf = {
                            menuExpanded = false
                            onSharePdf()
                        },
                        onDelete = {
                            menuExpanded = false
                            onDelete()
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun FileCardActionMenu(
    expanded: Boolean,
    isPinned: Boolean,
    onDismiss: () -> Unit,
    onQuickPreview: () -> Unit,
    onMoveToFolder: () -> Unit,
    onEditTags: () -> Unit,
    onTogglePin: () -> Unit,
    onSharePdf: () -> Unit,
    onDelete: () -> Unit
) {
    DropdownMenu(expanded = expanded, onDismissRequest = onDismiss) {
        DropdownMenuItem(
            leadingIcon = { Icon(Icons.Rounded.Visibility, contentDescription = null) },
            text = { Text("Hızlı Önizle") },
            onClick = onQuickPreview
        )
        DropdownMenuItem(
            leadingIcon = { Icon(Icons.AutoMirrored.Rounded.DriveFileMove, contentDescription = null) },
            text = { Text("Klasöre Taşı") },
            onClick = onMoveToFolder
        )
        DropdownMenuItem(
            leadingIcon = { Icon(Icons.Rounded.Tag, contentDescription = null) },
            text = { Text("Etiketleri Düzenle") },
            onClick = onEditTags
        )
        DropdownMenuItem(
            leadingIcon = {
                Icon(
                    imageVector = Icons.Rounded.PushPin,
                    contentDescription = null,
                    tint = if (isPinned) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                )
            },
            text = { Text(if (isPinned) "Sabitlemeyi Kaldır" else "En Üste Sabitle") },
            onClick = onTogglePin
        )
        DropdownMenuItem(
            leadingIcon = { Icon(Icons.Rounded.PictureAsPdf, contentDescription = null) },
            text = { Text("PDF Olarak Paylaş") },
            onClick = onSharePdf
        )
        DropdownMenuItem(
            leadingIcon = {
                Icon(Icons.Rounded.DeleteOutline, contentDescription = null, tint = MaterialTheme.colorScheme.error)
            },
            text = { Text("Sil", color = MaterialTheme.colorScheme.error) },
            onClick = onDelete
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FileQuickTagsDialog(
    docTitle: String,
    initialTags: List<String>,
    availableTags: List<String>,
    onSave: (List<String>) -> Unit,
    onDismiss: () -> Unit
) {
    val presetTags = remember { listOf("Acil", "Ödendi", "Muhasebe", "Resmi", "Arşiv") }
    var selectedTags by remember(initialTags) { mutableStateOf(initialTags.toSet()) }
    var customInput by remember { mutableStateOf("") }
    val allOptions = remember(selectedTags, availableTags) {
        (presetTags + availableTags + selectedTags).distinct()
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Etiketleri Düzenle") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = docTitle,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = customInput,
                        onValueChange = { customInput = it },
                        placeholder = { Text("Yeni etiket…") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(
                        onClick = {
                            val clean = customInput.trim().replace(",", "")
                            if (clean.isNotEmpty()) {
                                selectedTags = selectedTags + clean
                                customInput = ""
                            }
                        },
                        enabled = customInput.isNotBlank()
                    ) { Text("Ekle") }
                }
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    allOptions.forEach { tag ->
                        val isSel = selectedTags.any { it.equals(tag, ignoreCase = true) }
                        FilterChip(
                            selected = isSel,
                            onClick = {
                                selectedTags = if (isSel) {
                                    selectedTags.filterNot { it.equals(tag, ignoreCase = true) }.toSet()
                                } else {
                                    selectedTags + tag
                                }
                            },
                            label = { Text("#$tag") }
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val pending = customInput.trim().replace(",", "")
                    val finalList = if (pending.isNotEmpty()) (selectedTags + pending).toList() else selectedTags.toList()
                    onSave(finalList)
                }
            ) { Text("Kaydet") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("İptal") }
        }
    )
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FolderOptionsDialog(
    folder: FolderEntity,
    isPinned: Boolean,
    currentColorArgb: Long?,
    onTogglePin: () -> Unit,
    onSelectColor: (Long?) -> Unit,
    onRequestDelete: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Folder,
                    contentDescription = null,
                    tint = currentColorArgb?.let { Color(it) } ?: MaterialTheme.colorScheme.primary
                )
                Text(folder.name, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Surface(
                    onClick = onTogglePin,
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("folder_options_pin_toggle")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PushPin,
                            contentDescription = null,
                            tint = if (isPinned) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = if (isPinned) "Üste Sabitlemeyi Kaldır" else "Klasörü Başa Sabitle",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                Text(
                    text = "Klasör Rengi",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = currentColorArgb == null,
                        onClick = { onSelectColor(null) },
                        label = { Text("Varsayılan") },
                        modifier = Modifier.testTag("folder_color_default")
                    )
                    FOLDER_COLOR_PALETTE.forEach { (colorName, argb) ->
                        val c = Color(argb)
                        val selected = currentColorArgb == argb
                        FilterChip(
                            selected = selected,
                            onClick = { onSelectColor(argb) },
                            leadingIcon = {
                                Box(
                                    modifier = Modifier
                                        .size(12.dp)
                                        .clip(CircleShape)
                                        .background(c)
                                )
                            },
                            label = { Text(colorName) },
                            modifier = Modifier.testTag("folder_color_${colorName.lowercase()}")
                        )
                    }
                }

                HorizontalDivider()
                OutlinedButton(
                    onClick = onRequestDelete,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("folder_options_delete_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Klasörü Sil", color = MaterialTheme.colorScheme.error)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Kapat") }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun FilesQuickPreviewSheet(
    doc: DocumentWithPages,
    folderName: String?,
    workflowStatus: DocumentWorkflowStatus,
    onOpenDetail: () -> Unit,
    onSharePdf: () -> Unit,
    onDelete: () -> Unit,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(width = 72.dp, height = 96.dp)
                        .clip(RoundedCornerShape(10.dp))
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
                        Icon(
                            imageVector = Icons.Rounded.Description,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.outline
                        )
                    }
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = doc.document.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = buildString {
                            append(DocumentCategory.fromKey(doc.document.categoryKey).label)
                            append(" • ${doc.pages.size} sayfa")
                            if (!folderName.isNullOrBlank()) append(" • $folderName")
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = SimpleDateFormat("dd MMM yyyy, HH:mm", Locale("tr", "TR"))
                            .format(Date(doc.document.updatedAt)),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (workflowStatus != DocumentWorkflowStatus.NONE) {
                        val stColor = Color(workflowStatus.colorArgb)
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = stColor.copy(alpha = 0.14f)
                        ) {
                            Text(
                                text = workflowStatus.label,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = stColor,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
            }

            if (doc.document.tagList.isNotEmpty()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    doc.document.tagList.forEach { tag ->
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer
                        ) {
                            Text(
                                text = "#$tag",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "Metin / OCR Özeti",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = doc.document.extractedText.ifBlank {
                            "Bu belge için henüz OCR metni çıkarılmamış."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 6,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onDelete,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.45f)),
                    modifier = Modifier.testTag("files_quick_preview_delete")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = "Sil",
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(18.dp)
                    )
                }
                OutlinedButton(
                    onClick = onSharePdf,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("files_quick_preview_share")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PictureAsPdf,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("PDF Paylaş")
                }
                Button(
                    onClick = onOpenDetail,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("files_quick_preview_open")
                ) {
                    Text("Belgeyi Aç")
                }
            }
        }
    }
}





