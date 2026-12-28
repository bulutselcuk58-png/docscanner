package com.example.ui.screens

import android.content.ClipData
import android.net.Uri
import android.widget.Toast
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
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.DriveFileMove
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.automirrored.rounded.MergeType
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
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
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Lock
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
import androidx.compose.material.icons.rounded.ViewModule
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.ZoomIn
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
import androidx.compose.material3.FilledTonalButton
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
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.data.AppSettings
import com.example.data.DocumentWithPages
import com.example.data.FolderEntity
import com.example.data.PageEntity
import com.example.data.SavedFilterPreset
import com.example.scanner.AiOrganizeSuggestion
import com.example.scanner.BatchSecureArchivePdfConfig
import com.example.scanner.DateFilter
import com.example.scanner.DocumentCategory
import com.example.scanner.DocumentWorkflowStatus
import com.example.scanner.FOLDER_COLOR_PALETTE
import com.example.scanner.FilesSmartCollection
import com.example.scanner.SortOrder
import com.example.scanner.computeAvailableOcrLanguageFilters
import com.example.scanner.computeSmartCollectionCounts
import com.example.scanner.matchesOcrLanguageFilter
import com.example.scanner.matchesSmartCollection
import com.example.scanner.sortFoldersWithPins
import com.example.ui.components.AdvancedFilterSheet
import com.example.ui.components.BatchSecureArchivePdfDialog
import com.example.ui.components.CategoryFolderRulesDialog
import com.example.ui.components.CategorySearchGroupBanner
import com.example.ui.components.DocumentGridDensity
import com.example.ui.components.FilesTabletPreviewPane
import com.example.ui.components.GridCardMultiPageThumbnailStrip
import com.example.ui.components.QuickBatchMoveFolderDialog
import com.example.ui.components.QuickBatchTagsDialog
import com.example.ui.components.RecentSearchChipsRow
import com.example.ui.components.SaveFilterPresetDialog
import com.example.ui.components.SavedFilterPresetsRow
import com.example.ui.components.ScannedDocumentThumbnailPreviewSheet
import com.example.core.safeCopyPlainText
import com.example.ui.components.SearchResultsQuickBatchBar
import com.example.ui.components.buildHighlightedTitleAnnotatedString
import com.example.ui.components.computeAdaptiveGridColumns
import com.example.ui.components.computeAdaptiveGridSpacingDp
import com.example.ui.components.formatFilesBatchSummary
import com.example.ui.components.groupDocumentsByCategoryForSearch
import com.example.ui.components.resolveGridSearchSnippet
import com.example.ui.components.shouldUseTwoPaneFilesLayout
import com.example.ui.theme.FavoriteGold
import com.example.viewmodel.FilesAiOrganizeUiState
import com.example.viewmodel.OcrIndexUiState
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import com.example.core.safeLaunchActivityResult
import kotlinx.coroutines.launch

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
    selectedSmartCollection: FilesSmartCollection = FilesSmartCollection.ALL,
    onSmartCollectionSelect: (FilesSmartCollection) -> Unit = {},
    onOpenQuickCommand: () -> Unit = {},
    onSetGridColumns: (Int) -> Unit = {},
    onRecordSearchQuery: (String) -> Unit = {},
    onRemoveSearchQuery: (String) -> Unit = {},
    onClearSearchQueries: () -> Unit = {},
    onRotatePage: ((PageEntity) -> Unit)? = null,
    onAppendScanToDocument: ((Long) -> Unit)? = null,
    onCleanupMissingPages: ((DocumentWithPages) -> Unit)? = null,
    onSaveFilterPreset: (String) -> Unit = {},
    onApplySavedFilterPreset: (SavedFilterPreset) -> Unit = {},
    onDeleteSavedFilterPreset: (SavedFilterPreset) -> Unit = {},
    onExportSearchResultsZip: (List<DocumentWithPages>) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val gridDensity = if (settings.gridColumns == 3) DocumentGridDensity.COMPACT else DocumentGridDensity.COMFORTABLE
    val filesContext = LocalContext.current
    val clipboard = LocalClipboard.current
    val scope = rememberCoroutineScope()
    var groupSearchResults by remember { mutableStateOf(false) }
    var showSearchBatchTagsDialog by remember { mutableStateOf(false) }
    var showSearchMoveFolderDialog by remember { mutableStateOf(false) }
    var showSaveFilterPresetDialog by remember { mutableStateOf(false) }
    var tabletFocusedDocId by remember { mutableStateOf<Long?>(null) }
    var showLayoutMenu by remember { mutableStateOf(false) }
    var showHeaderOverflow by remember { mutableStateOf(false) }
    var showSortMenu by remember { mutableStateOf(false) }
    var showFilterSheet by remember { mutableStateOf(false) }
    var showNewFolderDialog by remember { mutableStateOf(false) }
    var quickFolderDoc by remember { mutableStateOf<DocumentWithPages?>(null) }
    var quickTagsDoc by remember { mutableStateOf<DocumentWithPages?>(null) }
    var quickPreviewDoc by remember { mutableStateOf<DocumentWithPages?>(null) }
    var quickPreviewInitialPage by remember { mutableIntStateOf(0) }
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
    var selectedOcrLanguageFilter by remember { mutableStateOf<String?>(null) }

    val sortedFolders = remember(folders, settings.pinnedFolderIds) {
        sortFoldersWithPins(folders, settings.pinnedFolderIds)
    }

    val ocrLanguageOptions = remember(documents) {
        computeAvailableOcrLanguageFilters(documents)
    }
    LaunchedEffect(ocrLanguageOptions) {
        if (selectedOcrLanguageFilter != null && ocrLanguageOptions.none { it.code == selectedOcrLanguageFilter }) {
            selectedOcrLanguageFilter = null
        }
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

    val displayedDocuments = remember(
        documents,
        allStatuses,
        selectedStatusFilter,
        selectedSmartCollection,
        selectedOcrLanguageFilter
    ) {
        val nowMs = System.currentTimeMillis()
        val filter = selectedStatusFilter
        val langFilter = selectedOcrLanguageFilter
        documents.filter { doc ->
            val st = allStatuses[doc.document.id] ?: DocumentWorkflowStatus.NONE
            val matchesStatus = filter == null || st == filter
            val matchesSmart = matchesSmartCollection(doc, selectedSmartCollection, st, nowMs)
            val matchesOcrLang = matchesOcrLanguageFilter(doc, langFilter)
            matchesStatus && matchesSmart && matchesOcrLang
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
        // Header Bar (uncluttered for 360dp+ phone screens)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 4.dp),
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
                val selectedDocsMeta = remember(selectedIds, displayedDocuments) {
                    val chosen = displayedDocuments.filter { it.document.id in selectedIds }
                    val totalPages = chosen.sumOf { it.pages.size }
                    val distinctTags = chosen
                        .flatMap { it.document.tagList }
                        .map { it.lowercase(Locale.forLanguageTag("tr-TR")) }
                        .toSet()
                        .size
                    formatFilesBatchSummary(selectedIds.size, totalPages, distinctTags)
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${selectedIds.size} belge seçildi",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = if (selectedIds.isEmpty()) "Alttan toplu işlem seçin" else selectedDocsMeta,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.testTag("files_batch_summary_text")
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
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Dosyalarım",
                        style = MaterialTheme.typography.headlineMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = when {
                            !settings.isGridView -> "Liste görünümü • ${displayedDocuments.size} belge"
                            gridDensity == DocumentGridDensity.COMPACT -> "3 sütun küçük resim ızgarası • ${displayedDocuments.size} belge"
                            else -> "2 sütun küçük resim ızgarası • ${displayedDocuments.size} belge"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(
                    onClick = onOpenQuickCommand,
                    modifier = Modifier.testTag("files_quick_command_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Bolt,
                        contentDescription = "Hızlı komut ve arama"
                    )
                }
                if (documents.isNotEmpty()) {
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
                Box {
                    IconButton(
                        onClick = { showLayoutMenu = true },
                        modifier = Modifier.testTag("files_layout_toggle")
                    ) {
                        Icon(
                            imageVector = when {
                                !settings.isGridView -> Icons.Rounded.ViewAgenda
                                gridDensity == DocumentGridDensity.COMPACT -> Icons.Rounded.ViewModule
                                else -> Icons.Rounded.GridView
                            },
                            contentDescription = "Izgara ve görünüm düzeni",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                    DropdownMenu(
                        expanded = showLayoutMenu,
                        onDismissRequest = { showLayoutMenu = false }
                    ) {
                        DropdownMenuItem(
                            leadingIcon = { Icon(Icons.Rounded.GridView, contentDescription = null) },
                            text = {
                                Text(
                                    text = "2 Sütun Izgara (Önizlemeli)",
                                    fontWeight = if (settings.isGridView && gridDensity == DocumentGridDensity.COMFORTABLE) FontWeight.Bold else FontWeight.Normal,
                                    color = if (settings.isGridView && gridDensity == DocumentGridDensity.COMFORTABLE) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                )
                            },
                            onClick = {
                                onSetGridColumns(2)
                                if (!settings.isGridView) onToggleGrid()
                                showLayoutMenu = false
                            },
                            modifier = Modifier.testTag("files_layout_2col")
                        )
                        DropdownMenuItem(
                            leadingIcon = { Icon(Icons.Rounded.ViewModule, contentDescription = null) },
                            text = {
                                Text(
                                    text = "3 Sütun Kompakt Küçük Resim",
                                    fontWeight = if (settings.isGridView && gridDensity == DocumentGridDensity.COMPACT) FontWeight.Bold else FontWeight.Normal,
                                    color = if (settings.isGridView && gridDensity == DocumentGridDensity.COMPACT) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                )
                            },
                            onClick = {
                                onSetGridColumns(3)
                                if (!settings.isGridView) onToggleGrid()
                                showLayoutMenu = false
                            },
                            modifier = Modifier.testTag("files_layout_3col")
                        )
                        DropdownMenuItem(
                            leadingIcon = { Icon(Icons.Rounded.ViewAgenda, contentDescription = null) },
                            text = {
                                Text(
                                    text = "Liste Görünümü",
                                    fontWeight = if (!settings.isGridView) FontWeight.Bold else FontWeight.Normal,
                                    color = if (!settings.isGridView) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                )
                            },
                            onClick = {
                                if (settings.isGridView) onToggleGrid()
                                showLayoutMenu = false
                            },
                            modifier = Modifier.testTag("files_layout_list")
                        )
                    }
                }
                Box {
                    IconButton(
                        onClick = { showHeaderOverflow = true },
                        modifier = Modifier.testTag("files_more_actions_button")
                    ) {
                        Icon(Icons.Rounded.MoreVert, contentDescription = "Diğer dosya araçları")
                    }
                    DropdownMenu(
                        expanded = showHeaderOverflow,
                        onDismissRequest = { showHeaderOverflow = false }
                    ) {
                        DropdownMenuItem(
                            leadingIcon = {
                                Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            },
                            text = { Text("PDF İçe Aktar") },
                            onClick = {
                                showHeaderOverflow = false
                                safeLaunchActivityResult(
                                    context = filesContext,
                                    launcher = pdfPicker,
                                    input = arrayOf("application/pdf"),
                                    source = "Dosyalar PDF İçe Aktar"
                                )
                            },
                            modifier = Modifier.testTag("files_import_pdf_button")
                        )
                        DropdownMenuItem(
                            leadingIcon = { Icon(Icons.Rounded.CreateNewFolder, contentDescription = null) },
                            text = { Text("Yeni Klasör Oluştur") },
                            onClick = {
                                showHeaderOverflow = false
                                showNewFolderDialog = true
                            },
                            modifier = Modifier.testTag("files_overflow_new_folder_button")
                        )
                        DropdownMenuItem(
                            leadingIcon = { Icon(Icons.Rounded.Timeline, contentDescription = null) },
                            text = { Text("Zaman Çizelgesi") },
                            onClick = {
                                showHeaderOverflow = false
                                onOpenTimeline()
                            },
                            modifier = Modifier.testTag("files_open_timeline_button")
                        )
                        DropdownMenuItem(
                            leadingIcon = { Icon(Icons.Rounded.BarChart, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                            text = { Text("Arşiv İstatistikleri") },
                            onClick = {
                                showHeaderOverflow = false
                                onOpenArchiveStats()
                            },
                            modifier = Modifier.testTag("files_open_archive_stats_button")
                        )
                        DropdownMenuItem(
                            leadingIcon = { Icon(Icons.AutoMirrored.Rounded.DriveFileMove, contentDescription = null) },
                            text = { Text("Klasör Kuralları") },
                            onClick = {
                                showHeaderOverflow = false
                                showRulesDialog = true
                            }
                        )
                    }
                }
            }
        }
        val emptyFolderCount = remember(folders, folderDocCounts) {
            folders.count { (folderDocCounts[it.id] ?: 0) == 0 }
        }
        if (emptyFolderCount > 0 && !isSelectionMode) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.45f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.28f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp)
                    .minimumInteractiveComponentSize()
                    .clickable(onClick = onCleanEmptyFolders)
                    .testTag("files_clean_empty_folders_banner")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Rounded.FolderOff, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                    Text(
                        text = "$emptyFolderCount boş klasörü tek dokunuşla temizle",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.error,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.weight(1f)
                    )
                    Icon(Icons.Rounded.CleaningServices, contentDescription = "Temizle", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                }
            }
        }

        // Always-Visible Search Bar & Quick Filters
        if (!isSelectionMode) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = onSearchChange,
                        placeholder = {
                            Text(
                                text = if (searchOcrOnly) {
                                    "OCR metni içinde ara…"
                                } else {
                                    "Belge adı, OCR, etiket veya firma ara…"
                                },
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                        trailingIcon = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                if (searchQuery.isNotEmpty()) {
                                    IconButton(
                                        onClick = { onSearchChange("") },
                                        modifier = Modifier.testTag("files_search_clear")
                                    ) {
                                        Icon(Icons.Rounded.Close, contentDescription = "Aramayı temizle")
                                    }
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
                                            imageVector = Icons.Rounded.Tune,
                                            contentDescription = "Gelişmiş filtreler",
                                            tint = if (activeFilterCount > 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(
                            onSearch = {
                                if (searchQuery.trim().length >= 2) {
                                    onRecordSearchQuery(searchQuery)
                                }
                            }
                        ),
                        shape = RoundedCornerShape(16.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = MaterialTheme.colorScheme.surface,
                            unfocusedContainerColor = MaterialTheme.colorScheme.surface
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("files_search_input")
                    )
                    Box {
                        Surface(
                            onClick = { showSortMenu = true },
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Box(
                                modifier = Modifier.size(52.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.Sort,
                                    contentDescription = "Sırala (${sortOrder.label})",
                                    tint = MaterialTheme.colorScheme.onSurface
                                )
                            }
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
                }

                if (searchQuery.isBlank() && settings.recentSearchQueries.isNotEmpty()) {
                    RecentSearchChipsRow(
                        queries = settings.recentSearchQueries,
                        onSelectQuery = { q ->
                            onSearchChange(q)
                            onRecordSearchQuery(q)
                        },
                        onRemoveQuery = onRemoveSearchQuery,
                        onClearAll = onClearSearchQueries,
                        testTagPrefix = "files_recent_search"
                    )
                }

                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (searchQuery.isNotBlank()) {
                        item {
                            FilterChip(
                                selected = groupSearchResults,
                                onClick = { groupSearchResults = !groupSearchResults },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Rounded.Category,
                                        contentDescription = null,
                                        modifier = Modifier.size(15.dp)
                                    )
                                },
                                label = { Text("Kategoriye Göre Grupla", style = MaterialTheme.typography.labelSmall) },
                                modifier = Modifier.testTag("files_group_search_chip")
                            )
                        }
                    }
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

                SavedFilterPresetsRow(
                    presets = settings.savedFilterPresets,
                    currentQuery = searchQuery,
                    currentCategory = selectedCategory,
                    currentDateFilter = dateFilter,
                    currentFavoritesOnly = favoritesOnly,
                    currentSelectedTag = selectedTag,
                    currentSearchOcrOnly = searchOcrOnly,
                    onApplyPreset = onApplySavedFilterPreset,
                    onDeletePreset = onDeleteSavedFilterPreset,
                    onRequestSavePreset = { showSaveFilterPresetDialog = true },
                    testTagPrefix = "files_saved_filters"
                )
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
                            onSmartCollectionSelect(
                                if (isSel && col != FilesSmartCollection.ALL) {
                                    FilesSmartCollection.ALL
                                } else {
                                    col
                                }
                            )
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

        // OCR Detected Language Filter Chips
        if (!isSelectionMode && ocrLanguageOptions.isNotEmpty()) {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.testTag("files_ocr_language_filters_row")
            ) {
                item(key = "ocr_lang_all") {
                    FilterChip(
                        selected = selectedOcrLanguageFilter == null,
                        onClick = { selectedOcrLanguageFilter = null },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.Language,
                                contentDescription = null,
                                modifier = Modifier.size(15.dp)
                            )
                        },
                        label = { Text("Tüm Diller", style = MaterialTheme.typography.labelSmall) },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.testTag("files_ocr_lang_all")
                    )
                }
                items(ocrLanguageOptions, key = { it.code }) { lang ->
                    val isSelected = selectedOcrLanguageFilter == lang.code
                    FilterChip(
                        selected = isSelected,
                        onClick = {
                            selectedOcrLanguageFilter = if (isSelected) null else lang.code
                        },
                        label = {
                            Text(
                                text = "${lang.shortCode} (${lang.count})",
                                style = MaterialTheme.typography.labelSmall
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.tertiaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.onTertiaryContainer
                        ),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.testTag("files_ocr_lang_${lang.code}")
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
                FilterChip(
                    selected = false,
                    onClick = { showNewFolderDialog = true },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.CreateNewFolder,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    label = { Text("Yeni Klasör", style = MaterialTheme.typography.labelSmall) },
                    modifier = Modifier.testTag("files_new_folder_button")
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

                    val dupColor = if (extraDuplicateCount > 0) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurfaceVariant
                    Surface(
                        onClick = { showDuplicateFinderDialog = true },
                        shape = RoundedCornerShape(12.dp),
                        color = if (extraDuplicateCount > 0) MaterialTheme.colorScheme.tertiaryContainer else MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(
                            1.dp,
                            if (extraDuplicateCount > 0) MaterialTheme.colorScheme.tertiary.copy(alpha = 0.5f) else MaterialTheme.colorScheme.outlineVariant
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
                                    color = if (extraDuplicateCount > 0) MaterialTheme.colorScheme.onTertiaryContainer else MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = if (duplicateGroups.isNotEmpty()) "${duplicateGroups.size} benzer grup" else "Kopyaları temizle",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (extraDuplicateCount > 0) MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.85f) else MaterialTheme.colorScheme.onSurfaceVariant,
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
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)),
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
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "Otomatik Klasörle ($unfiledCount belge)",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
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
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.25f)),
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
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.Tag,
                                contentDescription = "Akıllı Otomatik Etiketle",
                                tint = MaterialTheme.colorScheme.primary,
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
                            color = MaterialTheme.colorScheme.onSecondaryContainer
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

        val hasActiveSearchOrFilters = searchQuery.isNotBlank() ||
            selectedCategory != DocumentCategory.ALL ||
            selectedFolderId != null ||
            activeFilterCount > 0 ||
            selectedSmartCollection != FilesSmartCollection.ALL ||
            selectedStatusFilter != null ||
            selectedOcrLanguageFilter != null

        if (displayedDocuments.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 24.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = if (searchQuery.isNotBlank()) Icons.Rounded.Search else Icons.Rounded.Folder,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.outline,
                        modifier = Modifier.size(56.dp)
                    )
                    Text(
                        text = when {
                            searchQuery.isNotBlank() -> "\"${searchQuery.trim()}\" için eşleşen belge yok"
                            selectedStatusFilter != null -> "${selectedStatusFilter!!.label} durumunda belge yok"
                            selectedOcrLanguageFilter != null -> "Seçili OCR dilinde belge yok"
                            hasActiveSearchOrFilters -> "Seçili filtrelerle eşleşen belge yok"
                            else -> "Bu konumda belge yok"
                        },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = if (hasActiveSearchOrFilters) {
                            "Arama kelimesini değiştirin veya aktif kategori/klasör filtrelerini temizleyin."
                        } else {
                            "Taradığınız veya içe aktardığınız belgeler burada küçük resim önizlemeleriyle görünür."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                    if (hasActiveSearchOrFilters) {
                        Spacer(modifier = Modifier.height(4.dp))
                        FilledTonalButton(
                            onClick = {
                                onSearchChange("")
                                selectedStatusFilter = null
                                selectedOcrLanguageFilter = null
                                onSmartCollectionSelect(FilesSmartCollection.ALL)
                                onCategorySelect(DocumentCategory.ALL)
                                onFolderSelect(null)
                                onClearFilters()
                            },
                            modifier = Modifier.testTag("files_clear_search_filters_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Arama ve Filtreleri Temizle")
                        }
                    }
                }
            }
        } else {
            val groupedSearchDocs = remember(displayedDocuments, searchQuery, groupSearchResults) {
                if (groupSearchResults && searchQuery.isNotBlank()) {
                    groupDocumentsByCategoryForSearch(displayedDocuments)
                } else {
                    emptyList()
                }
            }
            val viewDuplicateGroups = remember(displayedDocuments) {
                if (displayedDocuments.size >= 2) findDuplicateDocumentGroups(displayedDocuments) else emptyList()
            }
            if (viewDuplicateGroups.isNotEmpty() && !isSelectionMode && (hasActiveSearchOrFilters)) {
                val viewExtraDupCount = viewDuplicateGroups.sumOf { (it.docs.size - 1).coerceAtLeast(0) }
                Surface(
                    onClick = { showDuplicateFinderDialog = true },
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.tertiaryContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.55f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp)
                        .testTag("files_view_duplicate_hint")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ContentCopy,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onTertiaryContainer,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "Bu görünümde $viewExtraDupCount benzer belge (${viewDuplicateGroups.size} grup) — İncele",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onTertiaryContainer,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
            if (searchQuery.isNotBlank() && !isSelectionMode) {
                SearchResultsQuickBatchBar(
                    matchCount = displayedDocuments.size,
                    onSelectAll = {
                        isSelectionMode = true
                        selectedIds = displayedDocuments.map { it.document.id }.toSet()
                    },
                    onMergePdf = {
                        if (searchQuery.trim().length >= 2) onRecordSearchQuery(searchQuery)
                        onMergeDocuments(displayedDocuments)
                    },
                    onBatchTag = {
                        if (searchQuery.trim().length >= 2) onRecordSearchQuery(searchQuery)
                        showSearchBatchTagsDialog = true
                    },
                    onMoveToFolder = {
                        if (searchQuery.trim().length >= 2) onRecordSearchQuery(searchQuery)
                        showSearchMoveFolderDialog = true
                    },
                    onExportZip = {
                        if (searchQuery.trim().length >= 2) onRecordSearchQuery(searchQuery)
                        onExportSearchResultsZip(displayedDocuments)
                    },
                    testTagPrefix = "files_search_batch",
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                )
            }
            BoxWithConstraints(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                val containerWidthDp = maxWidth.value.toInt()
                val isTabletSplit = shouldUseTwoPaneFilesLayout(containerWidthDp) && !isSelectionMode
                val paneWidthDp = if (isTabletSplit) (containerWidthDp * 0.58f).toInt() else containerWidthDp
                val focusedPreviewDoc = remember(displayedDocuments, tabletFocusedDocId) {
                    displayedDocuments.firstOrNull { it.document.id == tabletFocusedDocId }
                        ?: displayedDocuments.firstOrNull()
                }
                val renderDocsCollection: @Composable (Modifier) -> Unit = { listMod ->
                    if (settings.isGridView) {
                        val adaptiveCols = computeAdaptiveGridColumns(settings.gridColumns, paneWidthDp)
                        val gridSpacingDp = computeAdaptiveGridSpacingDp(
                            isCompact = gridDensity == DocumentGridDensity.COMPACT,
                            availableWidthDp = paneWidthDp
                        )
                        LazyVerticalGrid(
                            columns = GridCells.Fixed(adaptiveCols),
                            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 100.dp),
                            horizontalArrangement = Arrangement.spacedBy(gridSpacingDp.dp),
                            verticalArrangement = Arrangement.spacedBy(gridSpacingDp.dp),
                            modifier = listMod
                                .fillMaxSize()
                                .testTag("files_document_grid")
                        ) {
                            if (groupedSearchDocs.isNotEmpty()) {
                                groupedSearchDocs.forEach { group ->
                                    item(
                                        key = "files_grid_group_${group.category.key}",
                                        span = { GridItemSpan(maxLineSpan) }
                                    ) {
                                        CategorySearchGroupBanner(group = group, testTagPrefix = "files")
                                    }
                                    items(group.documents, key = { it.document.id }) { doc ->
                                        val selected = doc.document.id in selectedIds
                                        FileGridCard(
                                            doc = doc,
                                            workflowStatus = allStatuses[doc.document.id] ?: DocumentWorkflowStatus.NONE,
                                            searchQuery = searchQuery,
                                            searchOcrOnly = searchOcrOnly,
                                            isCompactGrid = gridDensity == DocumentGridDensity.COMPACT,
                                            isSelectionMode = isSelectionMode,
                                            isSelected = selected,
                                            onClick = {
                                                if (isSelectionMode) {
                                                    selectedIds = if (selected) selectedIds - doc.document.id else selectedIds + doc.document.id
                                                } else if (isTabletSplit && tabletFocusedDocId != doc.document.id) {
                                                    tabletFocusedDocId = doc.document.id
                                                } else {
                                                    if (searchQuery.trim().length >= 2) onRecordSearchQuery(searchQuery)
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
                                            onQuickPreview = { pageIdx ->
                                                if (searchQuery.trim().length >= 2) onRecordSearchQuery(searchQuery)
                                                if (isTabletSplit) {
                                                    tabletFocusedDocId = doc.document.id
                                                } else {
                                                    quickPreviewInitialPage = pageIdx
                                                    quickPreviewDoc = doc
                                                }
                                            },
                                            onTogglePin = { onTogglePin(doc) },
                                            onSharePdf = { onSharePdf(doc) },
                                            onDelete = { onBatchDelete(listOf(doc)) }
                                        )
                                    }
                                }
                            } else {
                                items(displayedDocuments, key = { it.document.id }) { doc ->
                                    val selected = doc.document.id in selectedIds
                                    FileGridCard(
                                        doc = doc,
                                        workflowStatus = allStatuses[doc.document.id] ?: DocumentWorkflowStatus.NONE,
                                        searchQuery = searchQuery,
                                        searchOcrOnly = searchOcrOnly,
                                        isCompactGrid = gridDensity == DocumentGridDensity.COMPACT,
                                        isSelectionMode = isSelectionMode,
                                        isSelected = selected,
                                        onClick = {
                                            if (isSelectionMode) {
                                                selectedIds = if (selected) selectedIds - doc.document.id else selectedIds + doc.document.id
                                            } else if (isTabletSplit && tabletFocusedDocId != doc.document.id) {
                                                tabletFocusedDocId = doc.document.id
                                            } else {
                                                if (searchQuery.trim().length >= 2) onRecordSearchQuery(searchQuery)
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
                                        onQuickPreview = { pageIdx ->
                                            if (searchQuery.trim().length >= 2) onRecordSearchQuery(searchQuery)
                                            if (isTabletSplit) {
                                                tabletFocusedDocId = doc.document.id
                                            } else {
                                                quickPreviewInitialPage = pageIdx
                                                quickPreviewDoc = doc
                                            }
                                        },
                                        onTogglePin = { onTogglePin(doc) },
                                        onSharePdf = { onSharePdf(doc) },
                                        onDelete = { onBatchDelete(listOf(doc)) }
                                    )
                                }
                            }
                        }
                    } else {
                        LazyColumn(
                            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 100.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = listMod
                                .fillMaxSize()
                                .testTag("files_document_list")
                        ) {
                            if (groupedSearchDocs.isNotEmpty()) {
                                groupedSearchDocs.forEach { group ->
                                    item(key = "files_list_group_${group.category.key}") {
                                        CategorySearchGroupBanner(group = group, testTagPrefix = "files")
                                    }
                                    items(group.documents, key = { it.document.id }) { doc ->
                                        val selected = doc.document.id in selectedIds
                                        FileListRow(
                                            doc = doc,
                                            workflowStatus = allStatuses[doc.document.id] ?: DocumentWorkflowStatus.NONE,
                                            searchQuery = searchQuery,
                                            searchOcrOnly = searchOcrOnly,
                                            isSelectionMode = isSelectionMode,
                                            isSelected = selected,
                                            onClick = {
                                                if (isSelectionMode) {
                                                    selectedIds = if (selected) selectedIds - doc.document.id else selectedIds + doc.document.id
                                                } else if (isTabletSplit && tabletFocusedDocId != doc.document.id) {
                                                    tabletFocusedDocId = doc.document.id
                                                } else {
                                                    if (searchQuery.trim().length >= 2) onRecordSearchQuery(searchQuery)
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
                                            onQuickPreview = {
                                                if (searchQuery.trim().length >= 2) onRecordSearchQuery(searchQuery)
                                                if (isTabletSplit) {
                                                    tabletFocusedDocId = doc.document.id
                                                } else {
                                                    quickPreviewInitialPage = 0
                                                    quickPreviewDoc = doc
                                                }
                                            },
                                            onTogglePin = { onTogglePin(doc) },
                                            onSharePdf = { onSharePdf(doc) },
                                            onDelete = { onBatchDelete(listOf(doc)) }
                                        )
                                    }
                                }
                            } else {
                                items(displayedDocuments, key = { it.document.id }) { doc ->
                                    val selected = doc.document.id in selectedIds
                                    FileListRow(
                                        doc = doc,
                                        workflowStatus = allStatuses[doc.document.id] ?: DocumentWorkflowStatus.NONE,
                                        searchQuery = searchQuery,
                                        searchOcrOnly = searchOcrOnly,
                                        isSelectionMode = isSelectionMode,
                                        isSelected = selected,
                                        onClick = {
                                            if (isSelectionMode) {
                                                selectedIds = if (selected) selectedIds - doc.document.id else selectedIds + doc.document.id
                                            } else if (isTabletSplit && tabletFocusedDocId != doc.document.id) {
                                                tabletFocusedDocId = doc.document.id
                                            } else {
                                                if (searchQuery.trim().length >= 2) onRecordSearchQuery(searchQuery)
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
                                        onQuickPreview = {
                                            if (searchQuery.trim().length >= 2) onRecordSearchQuery(searchQuery)
                                            if (isTabletSplit) {
                                                tabletFocusedDocId = doc.document.id
                                            } else {
                                                quickPreviewInitialPage = 0
                                                quickPreviewDoc = doc
                                            }
                                        },
                                        onTogglePin = { onTogglePin(doc) },
                                        onSharePdf = { onSharePdf(doc) },
                                        onDelete = { onBatchDelete(listOf(doc)) }
                                    )
                                }
                            }
                        }
                    }
                }

                if (isTabletSplit) {
                    Row(
                        modifier = Modifier.fillMaxSize(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1.45f)
                                .fillMaxSize()
                        ) {
                            renderDocsCollection(Modifier)
                        }
                        FilesTabletPreviewPane(
                            document = focusedPreviewDoc,
                            workflowStatus = focusedPreviewDoc?.let { allStatuses[it.document.id] ?: DocumentWorkflowStatus.NONE }
                                ?: DocumentWorkflowStatus.NONE,
                            onOpenDocument = onOpenDocument,
                            onSharePdf = onSharePdf,
                            onMoveToFolder = { doc -> quickFolderDoc = doc },
                            onEditTags = { doc -> quickTagsDoc = doc },
                            onRotatePage = onRotatePage,
                            onCopyOcrText = { ocr ->
                                scope.launch {
                                    safeCopyPlainText(
                                        context = filesContext,
                                        clipboard = clipboard,
                                        label = "OCR Metni",
                                        text = ocr,
                                        source = "Dosyalar OCR Kopyalama",
                                        onSuccess = {
                                            Toast.makeText(filesContext, "OCR metni kopyalandı", Toast.LENGTH_SHORT).show()
                                        }
                                    )
                                }
                            },
                            folderName = focusedPreviewDoc?.document?.folderId?.let { fid ->
                                folders.firstOrNull { it.id == fid }?.name
                            },
                            onTogglePin = onTogglePin,
                            onToggleFavorite = { doc -> onBatchToggleFavorite(listOf(doc)) },
                            onDeleteDocument = { doc -> onBatchDelete(listOf(doc)) },
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = 16.dp, bottom = 100.dp)
                        )
                    }
                } else {
                    renderDocsCollection(Modifier)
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
                            tint = MaterialTheme.colorScheme.primary,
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
                            tint = FavoriteGold,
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
                            tint = MaterialTheme.colorScheme.primary,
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
                            icon = Icons.AutoMirrored.Rounded.MenuBook,
                            label = "Katalog PDF",
                            enabled = selectedIds.isNotEmpty(),
                            tint = MaterialTheme.colorScheme.secondary,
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
                            tint = MaterialTheme.colorScheme.primary,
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
                            tint = MaterialTheme.colorScheme.primary,
                            testTag = "files_batch_secure_pdf_button",
                            onClick = { showBatchSecurePdfDialog = true }
                        )
                    }
                    item {
                        BatchActionPill(
                            icon = Icons.Rounded.PictureAsPdf,
                            label = "Proje PDF",
                            enabled = selectedIds.isNotEmpty(),
                            tint = MaterialTheme.colorScheme.secondary,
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
                            tint = MaterialTheme.colorScheme.primary,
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
                            tint = MaterialTheme.colorScheme.primary,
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
                            tint = MaterialTheme.colorScheme.primary,
                            testTag = "files_batch_status_button",
                            onClick = { showBatchStatusDialog = true }
                        )
                    }
                    item {
                        BatchActionPill(
                            icon = Icons.Rounded.Tag,
                            label = "Etiket",
                            enabled = selectedIds.isNotEmpty(),
                            tint = MaterialTheme.colorScheme.secondary,
                            testTag = "files_batch_tag_button",
                            onClick = { showBatchTagsDialog = true }
                        )
                    }
                    item {
                        BatchActionPill(
                            icon = Icons.Rounded.Category,
                            label = "Kategori",
                            enabled = selectedIds.isNotEmpty(),
                            tint = MaterialTheme.colorScheme.tertiary,
                            testTag = "files_batch_category_button",
                            onClick = { showBatchCategoryDialog = true }
                        )
                    }
                    item {
                        BatchActionPill(
                            icon = Icons.AutoMirrored.Rounded.MergeType,
                            label = "Birleştir",
                            enabled = selectedIds.size >= 2,
                            tint = MaterialTheme.colorScheme.primary,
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
        val livePreviewDoc = documents.firstOrNull { it.document.id == previewTarget.document.id } ?: previewTarget
        ScannedDocumentThumbnailPreviewSheet(
            doc = livePreviewDoc,
            initialPageIndex = quickPreviewInitialPage,
            searchQuery = searchQuery,
            folderName = folders.firstOrNull { it.id == livePreviewDoc.document.folderId }?.name,
            workflowStatus = allStatuses[livePreviewDoc.document.id] ?: DocumentWorkflowStatus.NONE,
            onOpenDetail = {
                quickPreviewDoc = null
                onOpenDocument(livePreviewDoc.document.id)
            },
            onSharePdf = {
                quickPreviewDoc = null
                onSharePdf(livePreviewDoc)
            },
            onDelete = {
                quickPreviewDoc = null
                onBatchDelete(listOf(livePreviewDoc))
            },
            onRotatePage = onRotatePage,
            onAppendRescanPage = onAppendScanToDocument?.let { appendFn ->
                {
                    quickPreviewDoc = null
                    appendFn(livePreviewDoc.document.id)
                }
            },
            onCleanupMissingPages = onCleanupMissingPages?.let { cleanupFn ->
                {
                    cleanupFn(livePreviewDoc)
                }
            },
            onDismiss = { quickPreviewDoc = null }
        )
    }

    if (showSearchBatchTagsDialog && displayedDocuments.isNotEmpty()) {
        QuickBatchTagsDialog(
            targetDocs = displayedDocuments,
            availableTags = availableTags,
            onApplyTags = { tags, replace ->
                onBatchApplyTags(displayedDocuments, tags, replace)
                showSearchBatchTagsDialog = false
            },
            onDismiss = { showSearchBatchTagsDialog = false }
        )
    }

    if (showSearchMoveFolderDialog && displayedDocuments.isNotEmpty()) {
        QuickBatchMoveFolderDialog(
            targetDocs = displayedDocuments,
            folders = sortedFolders,
            onCreateFolder = onCreateFolder,
            onMoveToFolder = { folderId ->
                onMoveDocsToFolder(displayedDocuments.map { it.document.id }.toSet(), folderId)
                showSearchMoveFolderDialog = false
            },
            onDismiss = { showSearchMoveFolderDialog = false }
        )
    }

    if (showSaveFilterPresetDialog) {
        SaveFilterPresetDialog(
            query = searchQuery,
            category = selectedCategory,
            dateFilter = dateFilter,
            favoritesOnly = favoritesOnly,
            selectedTag = selectedTag,
            searchOcrOnly = searchOcrOnly,
            onSave = { name ->
                onSaveFilterPreset(name)
                showSaveFilterPresetDialog = false
            },
            onDismiss = { showSaveFilterPresetDialog = false }
        )
    }

    pendingDeleteFolder?.let { folder ->
        AlertDialog(
            onDismissRequest = { pendingDeleteFolder = null },
            title = { Text("Klasörü sil?") },
            text = { Text("\"${folder.name}\" klasörü silinecek. İçindeki belgeler korunur ve klasörsüz listesine taşınır.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteFolder(folder)
                        pendingDeleteFolder = null
                    },
                    modifier = Modifier.testTag("confirm_delete_folder_btn")
                ) {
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
            val tr = Locale.forLanguageTag("tr-TR")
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






