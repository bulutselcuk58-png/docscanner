package com.example.ui.screens

import android.content.Context
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.DriveFileMove
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material.icons.rounded.Tag
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.ViewAgenda
import androidx.compose.material.icons.rounded.ViewModule
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.Image
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.R
import com.example.backup.FirestoreSyncUiState
import com.example.core.safeLaunchActivityResult
import com.example.data.AppSettings
import com.example.data.DocumentWithPages
import com.example.data.FolderEntity
import com.example.data.PageEntity
import com.example.data.SavedFilterPreset
import com.example.scanner.CaptureMode
import com.example.scanner.DateFilter
import com.example.scanner.DocumentCategory
import com.example.scanner.DocumentChecklistItem
import com.example.scanner.DocumentWorkflowStatus
import com.example.scanner.SavedMeetingRecord
import com.example.scanner.ScanWorkflowPreset
import com.example.scanner.SortOrder
import com.example.scanner.StorageHygieneHelper
import com.example.scanner.computeMonthlyBudgetAlert
import com.example.scanner.parseFlexibleAmount
import com.example.ui.components.AdvancedFilterSheet
import com.example.ui.components.DocumentGridDensity
import com.example.ui.components.GridCardMultiPageThumbnailStrip
import com.example.ui.components.QuickBatchMoveFolderDialog
import com.example.ui.components.QuickBatchTagsDialog
import com.example.ui.components.RecentSearchChipsRow
import com.example.ui.components.SaveFilterPresetDialog
import com.example.ui.components.ScannedDocumentThumbnailPreviewSheet
import com.example.ui.components.SearchResultsQuickBatchBar
import com.example.ui.components.ScanActivityPoint
import com.example.ui.components.buildHighlightedTitleAnnotatedString
import com.example.ui.components.buildWorkflowStatusCounts
import com.example.ui.components.computeAdaptiveGridColumns
import com.example.ui.components.computeAdaptiveGridSpacingDp
import com.example.ui.components.computeScanActivitySummary
import com.example.ui.components.resolveGridSearchSnippet
import com.example.ui.components.shouldShowStaleBackupReminder
import com.example.ui.theme.FavoriteGold
import com.example.viewmodel.OcrIndexUiState
import java.io.File
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

private const val HOME_PREFS_NAME = "docscanner_profile_prefs"
private const val KEY_HOME_FOCUS_MODE = "home_focus_pinned_recent"
private const val KEY_HOME_DASHBOARD_COLLAPSED = "home_dashboard_collapsed"

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    documents: List<DocumentWithPages>,
    settings: AppSettings,
    searchQuery: String,
    selectedCategory: DocumentCategory,
    sortOrder: SortOrder,
    onSearchChange: (String) -> Unit,
    onCategorySelect: (DocumentCategory) -> Unit,
    onSortChange: (SortOrder) -> Unit,
    onToggleGrid: () -> Unit,
    onStartScan: (CaptureMode) -> Unit,
    onImportGallery: (List<Uri>) -> Unit,
    onImportPdf: (Uri) -> Unit = {},
    onOpenToolsTab: () -> Unit = {},
    onOpenSignatures: () -> Unit = {},
    onOpenDocument: (Long) -> Unit,
    onTogglePin: (DocumentWithPages) -> Unit = {},
    onToggleFavorite: (DocumentWithPages) -> Unit,
    onSharePdf: (DocumentWithPages) -> Unit,
    onDeleteDocument: (DocumentWithPages) -> Unit,
    onOpenSettings: () -> Unit,
    dateFilter: DateFilter = DateFilter.ALL,
    favoritesOnly: Boolean = false,
    selectedTag: String? = null,
    availableTags: List<String> = emptyList(),
    onDateFilterChange: (DateFilter) -> Unit = {},
    onFavoritesOnlyChange: (Boolean) -> Unit = {},
    onTagSelect: (String?) -> Unit = {},
    onClearFilters: () -> Unit = {},
    searchOcrOnly: Boolean = false,
    onToggleSearchOcrOnly: (Boolean) -> Unit = {},
    missingOcrCount: Int = 0,
    ocrIndexState: OcrIndexUiState = OcrIndexUiState(),
    onIndexMissingOcr: () -> Unit = {},
    onCancelIndexMissingOcr: () -> Unit = {},
    onOpenBackup: () -> Unit = {},
    onDismissStaleBackupReminder: () -> Unit = {},
    allDocuments: List<DocumentWithPages> = emptyList(),
    allChecklists: Map<Long, List<DocumentChecklistItem>> = emptyMap(),
    allStatuses: Map<Long, DocumentWorkflowStatus> = emptyMap(),
    reminderDocuments: List<DocumentWithPages> = emptyList(),
    onToggleChecklistItem: (Long, String) -> Unit = { _, _ -> },
    onOpenReminders: () -> Unit = {},
    onOpenFilesTab: () -> Unit = {},
    recentDocIds: List<Long> = emptyList(),
    onClearRecentDocs: () -> Unit = {},
    workflowPresets: List<ScanWorkflowPreset> = emptyList(),
    folders: List<FolderEntity> = emptyList(),
    onRunWorkflowPreset: (ScanWorkflowPreset) -> Unit = {},
    onSaveWorkflowPreset: (ScanWorkflowPreset) -> Unit = {},
    onDeleteWorkflowPreset: (String) -> Unit = {},
    onRestoreDefaultWorkflows: () -> Unit = {},
    onOpenReceiptReport: () -> Unit = {},
    onOpenArchiveAssistant: () -> Unit = {},
    onOpenSmartRedaction: () -> Unit = {},
    meetingRecords: List<SavedMeetingRecord> = emptyList(),
    onOpenDailyControlCenter: () -> Unit = {},
    onOpenMeetingRecord: (SavedMeetingRecord) -> Unit = {},
    onToggleMeetingTask: (String, Int) -> Unit = { _, _ -> },
    onExportOpenMeetingTasksPdf: () -> Unit = {},
    usageProfile: String = "BUSINESS",
    onChangeUsageProfile: (String) -> Unit = {},
    onOpenInventory: () -> Unit = {},
    onOpenContactsDirectory: () -> Unit = {},
    onOpenTemplateLibrary: () -> Unit = {},
    onOpenArchiveStats: () -> Unit = {},
    onOpenQuizStudio: () -> Unit = {},
    onOpenCatalogPdf: () -> Unit = {},
    onMoveDocumentToFolder: (Long, Long?) -> Unit = { _, _ -> },
    onUpdateDocumentTags: (Long, List<String>) -> Unit = { _, _ -> },
    onCreateFolder: (String) -> Unit = {},
    recentToolIds: List<String> = emptyList(),
    onOpenToolById: (String) -> Unit = {},
    onClearRecentTools: () -> Unit = {},
    lockedDocCount: Int = 0,
    firestoreSyncState: FirestoreSyncUiState = FirestoreSyncUiState(),
    onOpenVault: () -> Unit = {},
    onOpenCloudArchive: () -> Unit = {},
    onTriggerCloudSync: () -> Unit = {},
    onTrashDuplicateDocuments: (List<DocumentWithPages>) -> Unit = {},
    onOpenQuickCommand: () -> Unit = {},
    onSetGridColumns: (Int) -> Unit = {},
    onRecordSearchQuery: (String) -> Unit = {},
    onRemoveSearchQuery: (String) -> Unit = {},
    onClearSearchQueries: () -> Unit = {},
    onMergeDocuments: (List<DocumentWithPages>) -> Unit = {},
    onBatchApplyTags: (List<DocumentWithPages>, List<String>, Boolean) -> Unit = { _, _, _ -> },
    onRotatePage: ((PageEntity) -> Unit)? = null,
    onAppendScanToDocument: ((Long) -> Unit)? = null,
    onCleanupMissingPages: ((DocumentWithPages) -> Unit)? = null,
    onSaveFilterPreset: (String) -> Unit = {},
    onApplySavedFilterPreset: (SavedFilterPreset) -> Unit = {},
    onDeleteSavedFilterPreset: (SavedFilterPreset) -> Unit = {},
    onMoveDocsToFolder: (Set<Long>, Long?) -> Unit = { _, _ -> },
    onExportSearchResultsZip: (List<DocumentWithPages>) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val homeContext = LocalContext.current
    val homePrefs = remember(homeContext) {
        homeContext.getSharedPreferences(HOME_PREFS_NAME, Context.MODE_PRIVATE)
    }
    var isFocusMode by remember {
        mutableStateOf(homePrefs.getBoolean(KEY_HOME_FOCUS_MODE, false))
    }
    var isDashboardCollapsed by remember {
        mutableStateOf(homePrefs.getBoolean(KEY_HOME_DASHBOARD_COLLAPSED, false))
    }
    var extraQuickFilter by remember { mutableStateOf<HomeWorkspaceFocusFilter?>(null) }

    val gridDensity = if (settings.gridColumns == 3) DocumentGridDensity.COMPACT else DocumentGridDensity.COMFORTABLE
    var isSearchVisible by remember { mutableStateOf(searchQuery.isNotBlank()) }
    LaunchedEffect(searchQuery) {
        if (searchQuery.isNotBlank()) isSearchVisible = true
    }
    var showLayoutMenu by remember { mutableStateOf(false) }
    var sortMenuExpanded by remember { mutableStateOf(false) }
    var showFilterSheet by remember { mutableStateOf(false) }
    var pendingDeleteDoc by remember { mutableStateOf<DocumentWithPages?>(null) }
    var quickFolderDoc by remember { mutableStateOf<DocumentWithPages?>(null) }
    var quickTagsDoc by remember { mutableStateOf<DocumentWithPages?>(null) }
    var quickPreviewDoc by remember { mutableStateOf<DocumentWithPages?>(null) }
    var showSearchBatchTagsDialog by remember { mutableStateOf(false) }
    var showSearchMoveFolderDialog by remember { mutableStateOf(false) }
    var showSaveFilterPresetDialog by remember { mutableStateOf(false) }
    var showPendingTasksSheet by remember { mutableStateOf(false) }
    var showPendingDocsSheet by remember { mutableStateOf(false) }
    var showWorkflowManagerDialog by remember { mutableStateOf(false) }
    var editingWorkflowPreset by remember { mutableStateOf<ScanWorkflowPreset?>(null) }
    var showCreateWorkflowDialog by remember { mutableStateOf(false) }
    var showWorkspaceDetails by remember { mutableStateOf(false) }
    var showDuplicatesDialog by remember { mutableStateOf(false) }
    var selectedWorkflowStatusFilter by remember { mutableStateOf<DocumentWorkflowStatus?>(null) }

    val sourceDocsForSummary = remember(allDocuments, documents) {
        if (allDocuments.isNotEmpty()) allDocuments else documents
    }
    val duplicateGroups = remember(sourceDocsForSummary) {
        StorageHygieneHelper.findDuplicateDocumentGroupsInMemory(sourceDocsForSummary)
    }
    val docsById = remember(sourceDocsForSummary) {
        sourceDocsForSummary.associateBy { it.document.id }
    }
    val pendingTaskPairs = remember(allChecklists, docsById) {
        buildList {
            allChecklists.forEach { (docId, items) ->
                val doc = docsById[docId] ?: return@forEach
                items.filter { !it.isDone }.forEach { item ->
                    add(doc to item)
                }
            }
        }
    }
    val pendingStatusDocs = remember(sourceDocsForSummary, allStatuses) {
        sourceDocsForSummary.filter { doc ->
            allStatuses[doc.document.id] == DocumentWorkflowStatus.PENDING
        }
    }
    val recentDocs = remember(recentDocIds, docsById) {
        recentDocIds.mapNotNull { docsById[it] }
    }
    val focusMatchCount = remember(documents, recentDocIds) {
        val recentSet = recentDocIds.toSet()
        documents.count { it.document.isPinned || it.document.id in recentSet }
    }
    val workflowStatusCounts = remember(sourceDocsForSummary, allStatuses) {
        buildWorkflowStatusCounts(
            docIds = sourceDocsForSummary.map { it.document.id },
            statuses = allStatuses
        )
    }
    val displayedDocuments = remember(
        documents,
        selectedWorkflowStatusFilter,
        allStatuses,
        extraQuickFilter,
        isFocusMode,
        recentDocIds,
        searchQuery
    ) {
        filterHomeDocumentsForWorkspace(
            documents = documents,
            workflowStatusFilter = selectedWorkflowStatusFilter,
            allStatuses = allStatuses,
            extraQuickFilter = extraQuickFilter,
            focusPinnedAndRecentOnly = isFocusMode,
            recentDocIds = recentDocIds,
            searchQuery = searchQuery
        )
    }
    val continueDoc = remember(recentDocs, sourceDocsForSummary) {
        recentDocs.firstOrNull() ?: sourceDocsForSummary.maxByOrNull { it.document.updatedAt }
    }

    val activeFilterCount = (if (dateFilter != DateFilter.ALL) 1 else 0) +
        (if (favoritesOnly) 1 else 0) +
        (if (!selectedTag.isNullOrBlank()) 1 else 0) +
        (if (extraQuickFilter != null) 1 else 0)

    val galleryPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 10)
    ) { uris ->
        if (uris.isNotEmpty()) {
            onImportGallery(uris)
        }
    }

    val pdfPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            onImportPdf(uri)
        }
    }

    val toggleFocusMode: () -> Unit = {
        val next = !isFocusMode
        isFocusMode = next
        homePrefs.edit().putBoolean(KEY_HOME_FOCUS_MODE, next).apply()
    }
    val exitFocusMode: () -> Unit = {
        isFocusMode = false
        homePrefs.edit().putBoolean(KEY_HOME_FOCUS_MODE, false).apply()
    }
    val toggleDashboardCollapsed: () -> Unit = {
        if (isFocusMode) {
            isFocusMode = false
            isDashboardCollapsed = false
            homePrefs.edit()
                .putBoolean(KEY_HOME_FOCUS_MODE, false)
                .putBoolean(KEY_HOME_DASHBOARD_COLLAPSED, false)
                .apply()
        } else {
            val next = !isDashboardCollapsed
            isDashboardCollapsed = next
            homePrefs.edit().putBoolean(KEY_HOME_DASHBOARD_COLLAPSED, next).apply()
        }
    }
    val launchGallery: () -> Unit = {
        safeLaunchActivityResult(
            context = homeContext,
            launcher = galleryPicker,
            input = PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
            source = "Ana Ekran Görsel Seçimi"
        )
    }
    val launchPdfImport: () -> Unit = {
        safeLaunchActivityResult(
            context = homeContext,
            launcher = pdfPicker,
            input = arrayOf("application/pdf"),
            source = "Ana Ekran PDF İçe Aktar"
        )
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Header Bar
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.background)
                .padding(horizontal = 16.dp, vertical = 10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Image(
                    painter = painterResource(id = R.drawable.docscanner_logo_fg_1797662887637),
                    contentDescription = stringResource(R.string.app_name),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(11.dp))
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.app_name),
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = stringResource(R.string.tagline),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                IconButton(
                    onClick = onOpenQuickCommand,
                    modifier = Modifier.testTag("home_quick_command_button")
                ) {
                    Icon(imageVector = Icons.Rounded.Bolt, contentDescription = "Hızlı komut ve arama")
                }

                IconButton(
                    onClick = {
                        isSearchVisible = !isSearchVisible
                        if (!isSearchVisible) onSearchChange("")
                    },
                    modifier = Modifier.testTag("home_search_toggle")
                ) {
                    Icon(
                        imageVector = if (isSearchVisible) Icons.Rounded.Close else Icons.Rounded.Search,
                        contentDescription = "Ara"
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 6.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    TextButton(
                        onClick = { showFilterSheet = true },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("home_filter_button")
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
                                contentDescription = null,
                                tint = if (activeFilterCount > 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (activeFilterCount > 0) "Filtre ($activeFilterCount)" else "Filtre",
                            style = MaterialTheme.typography.labelLarge,
                            color = if (activeFilterCount > 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box {
                            IconButton(
                                onClick = { sortMenuExpanded = true },
                                modifier = Modifier.testTag("home_sort_button")
                            ) {
                                Icon(imageVector = Icons.AutoMirrored.Rounded.Sort, contentDescription = "Sırala")
                            }
                            DropdownMenu(expanded = sortMenuExpanded, onDismissRequest = { sortMenuExpanded = false }) {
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
                                            sortMenuExpanded = false
                                        }
                                    )
                                }
                            }
                        }

                        Box {
                            IconButton(
                                onClick = { showLayoutMenu = true },
                                modifier = Modifier.testTag("home_layout_toggle")
                            ) {
                                Icon(
                                    imageVector = when {
                                        !settings.isGridView -> Icons.Rounded.ViewAgenda
                                        gridDensity == DocumentGridDensity.COMPACT -> Icons.Rounded.ViewModule
                                        else -> Icons.Rounded.GridView
                                    },
                                    contentDescription = "Görünüm düzeni"
                                )
                            }
                            DropdownMenu(expanded = showLayoutMenu, onDismissRequest = { showLayoutMenu = false }) {
                                DropdownMenuItem(
                                    leadingIcon = { Icon(Icons.Rounded.GridView, contentDescription = null) },
                                    text = {
                                        Text(
                                            text = "2 Sütun Izgara",
                                            fontWeight = if (settings.isGridView && gridDensity == DocumentGridDensity.COMFORTABLE) FontWeight.Bold else FontWeight.Normal,
                                            color = if (settings.isGridView && gridDensity == DocumentGridDensity.COMFORTABLE) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                        )
                                    },
                                    onClick = {
                                        onSetGridColumns(2)
                                        if (!settings.isGridView) onToggleGrid()
                                        showLayoutMenu = false
                                    },
                                    modifier = Modifier.testTag("home_layout_2col")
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
                                    modifier = Modifier.testTag("home_layout_3col")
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
                                    modifier = Modifier.testTag("home_layout_list")
                                )
                            }
                        }

                        IconButton(onClick = onOpenSettings, modifier = Modifier.testTag("home_settings_button")) {
                            Icon(imageVector = Icons.Rounded.Settings, contentDescription = "Ayarlar")
                        }
                    }
                }
            }

            AnimatedVisibility(visible = isSearchVisible, enter = fadeIn(), exit = fadeOut()) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = onSearchChange,
                        placeholder = {
                            Text(
                                if (searchOcrOnly) "Belgelerin OCR metni içinde ara…" else stringResource(R.string.search_hint)
                            )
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
                            unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 12.dp)
                            .testTag("home_search_input")
                    )

                    if (searchQuery.isBlank() && settings.recentSearchQueries.isNotEmpty()) {
                        RecentSearchChipsRow(
                            queries = settings.recentSearchQueries,
                            onSelectQuery = { q ->
                                onSearchChange(q)
                                onRecordSearchQuery(q)
                            },
                            onRemoveQuery = onRemoveSearchQuery,
                            onClearAll = onClearSearchQueries,
                            modifier = Modifier.padding(top = 6.dp),
                            testTagPrefix = "home_recent_search"
                        )
                    }

                    LazyRow(
                        contentPadding = PaddingValues(top = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        item {
                            FilterChip(
                                selected = !searchOcrOnly,
                                onClick = { onToggleSearchOcrOnly(false) },
                                label = { Text("Tümü", style = MaterialTheme.typography.labelSmall) },
                                modifier = Modifier.testTag("home_search_mode_all")
                            )
                        }
                        item {
                            FilterChip(
                                selected = searchOcrOnly,
                                onClick = { onToggleSearchOcrOnly(true) },
                                leadingIcon = { Icon(Icons.Rounded.TextFields, contentDescription = null, modifier = Modifier.size(15.dp)) },
                                label = { Text("Sadece OCR Metni", style = MaterialTheme.typography.labelSmall) },
                                modifier = Modifier.testTag("home_search_mode_ocr")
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
                                            CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(14.dp))
                                        } else {
                                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(15.dp))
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
                                    modifier = Modifier.testTag("home_index_missing_ocr")
                                )
                            }
                        }
                    }

                    com.example.ui.components.SavedFilterPresetsRow(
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
                        testTagPrefix = "home_saved_filters",
                        modifier = Modifier.padding(top = 4.dp)
                    )

                    if (searchQuery.isNotBlank() && documents.isNotEmpty()) {
                        SearchResultsQuickBatchBar(
                            matchCount = documents.size,
                            onMergePdf = {
                                if (searchQuery.trim().length >= 2) onRecordSearchQuery(searchQuery)
                                onMergeDocuments(documents)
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
                                onExportSearchResultsZip(documents)
                            },
                            onOpenInFiles = onOpenFilesTab,
                            testTagPrefix = "home_search_batch",
                            modifier = Modifier.padding(top = 6.dp)
                        )
                    }
                }
            }
        }

        val totalPageCount = remember(sourceDocsForSummary) { sourceDocsForSummary.sumOf { it.pages.size } }
        val ocrIndexedCount = remember(sourceDocsForSummary) { sourceDocsForSummary.count { it.document.extractedText.isNotBlank() } }
        val invoiceCount = remember(sourceDocsForSummary) {
            sourceDocsForSummary.count {
                DocumentCategory.fromKey(it.document.categoryKey) == DocumentCategory.INVOICE ||
                    it.document.receiptTotal.isNotBlank()
            }
        }
        val monthlySpendTotal = remember(sourceDocsForSummary) {
            val cal = Calendar.getInstance()
            val curYear = cal.get(Calendar.YEAR)
            val curMonth = cal.get(Calendar.MONTH)
            sourceDocsForSummary.sumOf { docWithPages ->
                cal.timeInMillis = docWithPages.document.createdAt
                if (cal.get(Calendar.YEAR) == curYear && cal.get(Calendar.MONTH) == curMonth) {
                    parseFlexibleAmount(docWithPages.document.receiptTotal)
                } else 0.0
            }
        }
        val upcomingReminders = remember(reminderDocuments) {
            reminderDocuments
                .filter { it.document.reminderAt != null }
                .sortedBy { it.document.reminderAt ?: Long.MAX_VALUE }
                .take(8)
        }
        val lastAnyBackupAtMs = maxOf(settings.lastBackupAt, settings.lastFirestoreSyncAt)
        val reminderNowMs = remember(
            settings.lastBackupAt,
            settings.lastFirestoreSyncAt,
            settings.staleBackupReminderDismissedAt,
            sourceDocsForSummary.size
        ) { System.currentTimeMillis() }
        val showStaleBackupBanner = shouldShowStaleBackupReminder(
            docCount = sourceDocsForSummary.size,
            lastBackupAtMs = lastAnyBackupAtMs,
            dismissedAtMs = settings.staleBackupReminderDismissedAt,
            nowMs = reminderNowMs,
            staleThresholdDays = settings.backupReminderDays
        )
        val showBatchOcrBanner = ocrIndexState.isIndexing || missingOcrCount > 0
        val monthlyBudgetAlert = remember(monthlySpendTotal, settings.monthlyReceiptBudgetLimit) {
            computeMonthlyBudgetAlert(monthlySpendTotal, settings.monthlyReceiptBudgetLimit)
        }
        val activitySummary = remember(sourceDocsForSummary, allStatuses, reminderNowMs) {
            computeScanActivitySummary(
                points = sourceDocsForSummary.map { doc ->
                    ScanActivityPoint(
                        documentId = doc.document.id,
                        createdAtMs = doc.document.createdAt,
                        pageCount = doc.pages.size,
                        status = allStatuses[doc.document.id] ?: DocumentWorkflowStatus.NONE
                    )
                },
                nowMs = reminderNowMs
            )
        }

        val resetAllHomeFilters: () -> Unit = {
            onSearchChange("")
            onCategorySelect(DocumentCategory.ALL)
            onToggleSearchOcrOnly(false)
            selectedWorkflowStatusFilter = null
            extraQuickFilter = null
            onClearFilters()
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentAlignment = Alignment.TopCenter
        ) {
            if (settings.isGridView) {
                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 1120.dp)
                ) {
                    val availableWidthDp = maxWidth.value.toInt()
                    val adaptiveCols = computeAdaptiveGridColumns(settings.gridColumns, availableWidthDp)
                    val gridSpacingDp = computeAdaptiveGridSpacingDp(
                        isCompact = gridDensity == DocumentGridDensity.COMPACT,
                        availableWidthDp = availableWidthDp
                    )
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(adaptiveCols),
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 104.dp),
                        horizontalArrangement = Arrangement.spacedBy(gridSpacingDp.dp),
                        verticalArrangement = Arrangement.spacedBy(gridSpacingDp.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        homeDashboardHeaderItems(
                            useGridSpan = true,
                            isSearchVisible = isSearchVisible,
                            isFocusMode = isFocusMode,
                            isDashboardCollapsed = isDashboardCollapsed,
                            focusMatchCount = focusMatchCount,
                            sourceDocsCount = sourceDocsForSummary.size,
                            totalPageCount = totalPageCount,
                            ocrIndexedCount = ocrIndexedCount,
                            invoiceCount = invoiceCount,
                            monthlySpendTotal = monthlySpendTotal,
                            pendingTaskCount = pendingTaskPairs.size,
                            pendingStatusCount = pendingStatusDocs.size,
                            upcomingReminders = upcomingReminders,
                            meetingRecords = meetingRecords,
                            usageProfile = usageProfile,
                            showWorkspaceDetails = showWorkspaceDetails,
                            onToggleWorkspaceDetails = { showWorkspaceDetails = !showWorkspaceDetails },
                            recentDocs = recentDocs,
                            continueDoc = continueDoc,
                            allStatuses = allStatuses,
                            workflowStatusCounts = workflowStatusCounts,
                            selectedWorkflowStatusFilter = selectedWorkflowStatusFilter,
                            onSelectWorkflowStatusFilter = { selectedWorkflowStatusFilter = it },
                            activitySummary = activitySummary,
                            reminderNowMs = reminderNowMs,
                            showBatchOcrBanner = showBatchOcrBanner,
                            missingOcrCount = missingOcrCount,
                            ocrIndexState = ocrIndexState,
                            showStaleBackupBanner = showStaleBackupBanner,
                            lastAnyBackupAtMs = lastAnyBackupAtMs,
                            monthlyBudgetAlert = monthlyBudgetAlert,
                            duplicateGroups = duplicateGroups,
                            lockedDocCount = lockedDocCount,
                            settings = settings,
                            firestoreSyncState = firestoreSyncState,
                            searchQuery = searchQuery,
                            selectedCategory = selectedCategory,
                            dateFilter = dateFilter,
                            favoritesOnly = favoritesOnly,
                            selectedTag = selectedTag,
                            searchOcrOnly = searchOcrOnly,
                            extraQuickFilter = extraQuickFilter,
                            activeFilterCount = activeFilterCount,
                            workflowPresets = workflowPresets,
                            recentToolIds = recentToolIds,
                            onToggleFocusMode = toggleFocusMode,
                            onToggleDashboardCollapsed = toggleDashboardCollapsed,
                            onExitFocusMode = exitFocusMode,
                            onScanSingle = { onStartScan(CaptureMode.SINGLE) },
                            onScanBatch = { onStartScan(CaptureMode.BATCH) },
                            onImportGallery = launchGallery,
                            onImportPdf = launchPdfImport,
                            onScanId = { onStartScan(CaptureMode.ID) },
                            onScanOcr = { onStartScan(CaptureMode.OCR) },
                            onOpenSignatures = onOpenSignatures,
                            onOpenAllTools = onOpenToolsTab,
                            onChangeProfile = onChangeUsageProfile,
                            onRunPreset = onRunWorkflowPreset,
                            onAddPreset = { showCreateWorkflowDialog = true },
                            onManagePresets = { showWorkflowManagerDialog = true },
                            onOpenToolById = onOpenToolById,
                            onClearRecentTools = onClearRecentTools,
                            onOpenDocument = onOpenDocument,
                            onSharePdf = onSharePdf,
                            onIndexMissingOcr = onIndexMissingOcr,
                            onCancelIndexMissingOcr = onCancelIndexMissingOcr,
                            onOpenBackup = onOpenBackup,
                            onDismissStaleBackupReminder = onDismissStaleBackupReminder,
                            onOpenReceiptReport = onOpenReceiptReport,
                            onReviewDuplicates = { showDuplicatesDialog = true },
                            onOpenArchiveAssistant = onOpenArchiveAssistant,
                            onOpenControlCenter = onOpenDailyControlCenter,
                            onOpenTasks = { showPendingTasksSheet = true },
                            onOpenPendingDocs = { showPendingDocsSheet = true },
                            onOpenReminders = onOpenReminders,
                            onOpenSmartRedaction = onOpenSmartRedaction,
                            onOpenMeetingRecord = onOpenMeetingRecord,
                            onToggleMeetingTask = onToggleMeetingTask,
                            onExportOpenTasksPdf = onExportOpenMeetingTasksPdf,
                            onOpenInventory = onOpenInventory,
                            onOpenContactsDirectory = onOpenContactsDirectory,
                            onOpenTemplateLibrary = onOpenTemplateLibrary,
                            onOpenArchiveStats = onOpenArchiveStats,
                            onOpenQuizStudio = onOpenQuizStudio,
                            onOpenCatalogPdf = onOpenCatalogPdf,
                            onOpenVault = onOpenVault,
                            onOpenCloudArchive = onOpenCloudArchive,
                            onTriggerCloudSync = onTriggerCloudSync,
                            onClearRecentDocs = onClearRecentDocs,
                            onApplySavedFilterPreset = onApplySavedFilterPreset,
                            onDeleteSavedFilterPreset = onDeleteSavedFilterPreset,
                            onRequestSaveFilterPreset = { showSaveFilterPresetDialog = true },
                            onCategorySelect = onCategorySelect,
                            onToggleFavorites = { onFavoritesOnlyChange(!favoritesOnly) },
                            onToggleToday = {
                                onDateFilterChange(if (dateFilter == DateFilter.TODAY) DateFilter.ALL else DateFilter.TODAY)
                            },
                            onToggleLast7Days = {
                                onDateFilterChange(if (dateFilter == DateFilter.LAST_7_DAYS) DateFilter.ALL else DateFilter.LAST_7_DAYS)
                            },
                            onToggleOcrOnly = {
                                onToggleSearchOcrOnly(!searchOcrOnly)
                                if (!searchOcrOnly) isSearchVisible = true
                            },
                            onSelectExtraQuickFilter = { extraQuickFilter = it },
                            onSelectRecentSearch = { q ->
                                isSearchVisible = true
                                onSearchChange(q)
                                onRecordSearchQuery(q)
                            },
                            onResetAllFilters = resetAllHomeFilters
                        )

                        if (displayedDocuments.isEmpty()) {
                            item(span = { GridItemSpan(maxLineSpan) }) {
                                EmptyDocumentsState(
                                    isFiltered = searchQuery.isNotBlank() ||
                                        selectedCategory != DocumentCategory.ALL ||
                                        activeFilterCount > 0 ||
                                        selectedWorkflowStatusFilter != null ||
                                        isFocusMode,
                                    onStartScan = { onStartScan(CaptureMode.SINGLE) },
                                    onImportGallery = launchGallery
                                )
                            }
                        } else {
                            item(span = { GridItemSpan(maxLineSpan) }) {
                                DocumentsCountHeader(
                                    count = displayedDocuments.size,
                                    aiEnabled = settings.autoAiRefine,
                                    isSearchVisible = isSearchVisible,
                                    onToggleSearch = { isSearchVisible = !isSearchVisible }
                                )
                            }
                            items(displayedDocuments, key = { it.document.id }) { doc ->
                                DocumentGridCard(
                                    doc = doc,
                                    searchQuery = searchQuery,
                                    searchOcrOnly = searchOcrOnly,
                                    isCompactGrid = gridDensity == DocumentGridDensity.COMPACT,
                                    onClick = {
                                        if (searchQuery.trim().length >= 2) onRecordSearchQuery(searchQuery)
                                        onOpenDocument(doc.document.id)
                                    },
                                    onQuickPreview = {
                                        if (searchQuery.trim().length >= 2) onRecordSearchQuery(searchQuery)
                                        quickPreviewDoc = doc
                                    },
                                    onTogglePin = { onTogglePin(doc) },
                                    onToggleFavorite = { onToggleFavorite(doc) },
                                    onMoveToFolder = { quickFolderDoc = doc },
                                    onEditTags = { quickTagsDoc = doc },
                                    onSharePdf = { onSharePdf(doc) },
                                    onDelete = { pendingDeleteDoc = doc }
                                )
                            }
                        }
                    }
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 104.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 840.dp)
                ) {
                    homeDashboardListHeaderItems(
                        isSearchVisible = isSearchVisible,
                        isFocusMode = isFocusMode,
                        isDashboardCollapsed = isDashboardCollapsed,
                        focusMatchCount = focusMatchCount,
                        sourceDocsCount = sourceDocsForSummary.size,
                        totalPageCount = totalPageCount,
                        ocrIndexedCount = ocrIndexedCount,
                        invoiceCount = invoiceCount,
                        monthlySpendTotal = monthlySpendTotal,
                        pendingTaskCount = pendingTaskPairs.size,
                        pendingStatusCount = pendingStatusDocs.size,
                        upcomingReminders = upcomingReminders,
                        meetingRecords = meetingRecords,
                        usageProfile = usageProfile,
                        showWorkspaceDetails = showWorkspaceDetails,
                        onToggleWorkspaceDetails = { showWorkspaceDetails = !showWorkspaceDetails },
                        recentDocs = recentDocs,
                        continueDoc = continueDoc,
                        allStatuses = allStatuses,
                        workflowStatusCounts = workflowStatusCounts,
                        selectedWorkflowStatusFilter = selectedWorkflowStatusFilter,
                        onSelectWorkflowStatusFilter = { selectedWorkflowStatusFilter = it },
                        activitySummary = activitySummary,
                        reminderNowMs = reminderNowMs,
                        showBatchOcrBanner = showBatchOcrBanner,
                        missingOcrCount = missingOcrCount,
                        ocrIndexState = ocrIndexState,
                        showStaleBackupBanner = showStaleBackupBanner,
                        lastAnyBackupAtMs = lastAnyBackupAtMs,
                        monthlyBudgetAlert = monthlyBudgetAlert,
                        duplicateGroups = duplicateGroups,
                        lockedDocCount = lockedDocCount,
                        settings = settings,
                        firestoreSyncState = firestoreSyncState,
                        searchQuery = searchQuery,
                        selectedCategory = selectedCategory,
                        dateFilter = dateFilter,
                        favoritesOnly = favoritesOnly,
                        selectedTag = selectedTag,
                        searchOcrOnly = searchOcrOnly,
                        extraQuickFilter = extraQuickFilter,
                        activeFilterCount = activeFilterCount,
                        workflowPresets = workflowPresets,
                        recentToolIds = recentToolIds,
                        onToggleFocusMode = toggleFocusMode,
                        onToggleDashboardCollapsed = toggleDashboardCollapsed,
                        onExitFocusMode = exitFocusMode,
                        onScanSingle = { onStartScan(CaptureMode.SINGLE) },
                        onScanBatch = { onStartScan(CaptureMode.BATCH) },
                        onImportGallery = launchGallery,
                        onImportPdf = launchPdfImport,
                        onScanId = { onStartScan(CaptureMode.ID) },
                        onScanOcr = { onStartScan(CaptureMode.OCR) },
                        onOpenSignatures = onOpenSignatures,
                        onOpenAllTools = onOpenToolsTab,
                        onChangeProfile = onChangeUsageProfile,
                        onRunPreset = onRunWorkflowPreset,
                        onAddPreset = { showCreateWorkflowDialog = true },
                        onManagePresets = { showWorkflowManagerDialog = true },
                        onOpenToolById = onOpenToolById,
                        onClearRecentTools = onClearRecentTools,
                        onOpenDocument = onOpenDocument,
                        onSharePdf = onSharePdf,
                        onIndexMissingOcr = onIndexMissingOcr,
                        onCancelIndexMissingOcr = onCancelIndexMissingOcr,
                        onOpenBackup = onOpenBackup,
                        onDismissStaleBackupReminder = onDismissStaleBackupReminder,
                        onOpenReceiptReport = onOpenReceiptReport,
                        onReviewDuplicates = { showDuplicatesDialog = true },
                        onOpenArchiveAssistant = onOpenArchiveAssistant,
                        onOpenControlCenter = onOpenDailyControlCenter,
                        onOpenTasks = { showPendingTasksSheet = true },
                        onOpenPendingDocs = { showPendingDocsSheet = true },
                        onOpenReminders = onOpenReminders,
                        onOpenSmartRedaction = onOpenSmartRedaction,
                        onOpenMeetingRecord = onOpenMeetingRecord,
                        onToggleMeetingTask = onToggleMeetingTask,
                        onExportOpenTasksPdf = onExportOpenMeetingTasksPdf,
                        onOpenInventory = onOpenInventory,
                        onOpenContactsDirectory = onOpenContactsDirectory,
                        onOpenTemplateLibrary = onOpenTemplateLibrary,
                        onOpenArchiveStats = onOpenArchiveStats,
                        onOpenQuizStudio = onOpenQuizStudio,
                        onOpenCatalogPdf = onOpenCatalogPdf,
                        onOpenVault = onOpenVault,
                        onOpenCloudArchive = onOpenCloudArchive,
                        onTriggerCloudSync = onTriggerCloudSync,
                        onClearRecentDocs = onClearRecentDocs,
                        onApplySavedFilterPreset = onApplySavedFilterPreset,
                        onDeleteSavedFilterPreset = onDeleteSavedFilterPreset,
                        onRequestSaveFilterPreset = { showSaveFilterPresetDialog = true },
                        onCategorySelect = onCategorySelect,
                        onToggleFavorites = { onFavoritesOnlyChange(!favoritesOnly) },
                        onToggleToday = {
                            onDateFilterChange(if (dateFilter == DateFilter.TODAY) DateFilter.ALL else DateFilter.TODAY)
                        },
                        onToggleLast7Days = {
                            onDateFilterChange(if (dateFilter == DateFilter.LAST_7_DAYS) DateFilter.ALL else DateFilter.LAST_7_DAYS)
                        },
                        onToggleOcrOnly = {
                            onToggleSearchOcrOnly(!searchOcrOnly)
                            if (!searchOcrOnly) isSearchVisible = true
                        },
                        onSelectExtraQuickFilter = { extraQuickFilter = it },
                        onSelectRecentSearch = { q ->
                            isSearchVisible = true
                            onSearchChange(q)
                            onRecordSearchQuery(q)
                        },
                        onResetAllFilters = resetAllHomeFilters
                    )

                    if (displayedDocuments.isEmpty()) {
                        item {
                            EmptyDocumentsState(
                                isFiltered = searchQuery.isNotBlank() ||
                                    selectedCategory != DocumentCategory.ALL ||
                                    activeFilterCount > 0 ||
                                    selectedWorkflowStatusFilter != null ||
                                    isFocusMode,
                                onStartScan = { onStartScan(CaptureMode.SINGLE) },
                                onImportGallery = launchGallery
                            )
                        }
                    } else {
                        item {
                            DocumentsCountHeader(
                                count = displayedDocuments.size,
                                aiEnabled = settings.autoAiRefine,
                                isSearchVisible = isSearchVisible,
                                onToggleSearch = { isSearchVisible = !isSearchVisible }
                            )
                        }
                        items(displayedDocuments, key = { it.document.id }) { doc ->
                            DocumentListCard(
                                doc = doc,
                                searchQuery = searchQuery,
                                searchOcrOnly = searchOcrOnly,
                                onClick = {
                                    if (searchQuery.trim().length >= 2) onRecordSearchQuery(searchQuery)
                                    onOpenDocument(doc.document.id)
                                },
                                onQuickPreview = {
                                    if (searchQuery.trim().length >= 2) onRecordSearchQuery(searchQuery)
                                    quickPreviewDoc = doc
                                },
                                onTogglePin = { onTogglePin(doc) },
                                onToggleFavorite = { onToggleFavorite(doc) },
                                onMoveToFolder = { quickFolderDoc = doc },
                                onEditTags = { quickTagsDoc = doc },
                                onSharePdf = { onSharePdf(doc) },
                                onDelete = { pendingDeleteDoc = doc }
                            )
                        }
                    }
                }
            }
        }
    }

    pendingDeleteDoc?.let { target ->
        AlertDialog(
            onDismissRequest = { pendingDeleteDoc = null },
            title = { Text(stringResource(R.string.delete_doc_confirm_title)) },
            text = { Text("\"${target.document.title}\" — ${stringResource(R.string.delete_doc_confirm_body)}") },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteDocument(target)
                        pendingDeleteDoc = null
                    }
                ) {
                    Text(text = stringResource(R.string.detail_delete), color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteDoc = null }) { Text(stringResource(R.string.cancel)) }
            }
        )
    }

    quickFolderDoc?.let { target ->
        HomeQuickFolderPickerDialog(
            docTitle = target.document.title,
            currentFolderId = target.document.folderId,
            folders = folders,
            onCreateFolder = onCreateFolder,
            onSelectFolder = { folderId ->
                onMoveDocumentToFolder(target.document.id, folderId)
                quickFolderDoc = null
            },
            onDismiss = { quickFolderDoc = null }
        )
    }

    quickTagsDoc?.let { target ->
        HomeQuickTagsEditorDialog(
            docTitle = target.document.title,
            initialTags = target.document.tagList,
            availableTags = availableTags,
            onSave = { updatedTags ->
                onUpdateDocumentTags(target.document.id, updatedTags)
                quickTagsDoc = null
            },
            onDismiss = { quickTagsDoc = null }
        )
    }

    quickPreviewDoc?.let { previewTarget ->
        val livePreviewDoc = documents.firstOrNull { it.document.id == previewTarget.document.id }
            ?: allDocuments.firstOrNull { it.document.id == previewTarget.document.id }
            ?: previewTarget
        ScannedDocumentThumbnailPreviewSheet(
            doc = livePreviewDoc,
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
                pendingDeleteDoc = livePreviewDoc
            },
            onRotatePage = onRotatePage,
            onAppendRescanPage = onAppendScanToDocument?.let { appendFn ->
                {
                    quickPreviewDoc = null
                    appendFn(livePreviewDoc.document.id)
                }
            },
            onCleanupMissingPages = onCleanupMissingPages?.let { cleanupFn ->
                { cleanupFn(livePreviewDoc) }
            },
            onDismiss = { quickPreviewDoc = null }
        )
    }

    if (showSearchBatchTagsDialog && documents.isNotEmpty()) {
        QuickBatchTagsDialog(
            targetDocs = documents,
            availableTags = availableTags,
            onApplyTags = { tags, replace ->
                onBatchApplyTags(documents, tags, replace)
                showSearchBatchTagsDialog = false
            },
            onDismiss = { showSearchBatchTagsDialog = false }
        )
    }

    if (showSearchMoveFolderDialog && documents.isNotEmpty()) {
        QuickBatchMoveFolderDialog(
            targetDocs = documents,
            folders = folders,
            onCreateFolder = onCreateFolder,
            onMoveToFolder = { folderId ->
                onMoveDocsToFolder(documents.map { it.document.id }.toSet(), folderId)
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

    if (showDuplicatesDialog && duplicateGroups.isNotEmpty()) {
        HomeDuplicateDocsDialog(
            duplicateGroups = duplicateGroups,
            onTrashDuplicateDocuments = onTrashDuplicateDocuments,
            onDismiss = { showDuplicatesDialog = false }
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

    if (showPendingTasksSheet) {
        HomePendingTasksSheet(
            pendingTaskPairs = pendingTaskPairs,
            onToggleChecklistItem = onToggleChecklistItem,
            onOpenDocument = onOpenDocument,
            onDismiss = { showPendingTasksSheet = false }
        )
    }

    if (showPendingDocsSheet) {
        HomePendingDocsSheet(
            pendingStatusDocs = pendingStatusDocs,
            onOpenFilesTab = onOpenFilesTab,
            onOpenDocument = onOpenDocument,
            onDismiss = { showPendingDocsSheet = false }
        )
    }

    if (showWorkflowManagerDialog) {
        HomeWorkflowManagerDialog(
            workflowPresets = workflowPresets,
            onEditPreset = { preset ->
                showWorkflowManagerDialog = false
                editingWorkflowPreset = preset
            },
            onDeleteWorkflowPreset = onDeleteWorkflowPreset,
            onRestoreDefaultWorkflows = onRestoreDefaultWorkflows,
            onCreateNew = {
                showWorkflowManagerDialog = false
                showCreateWorkflowDialog = true
            },
            onDismiss = { showWorkflowManagerDialog = false }
        )
    }

    if (showCreateWorkflowDialog || editingWorkflowPreset != null) {
        WorkflowPresetEditorDialog(
            initial = editingWorkflowPreset,
            folders = folders,
            onDismiss = {
                showCreateWorkflowDialog = false
                editingWorkflowPreset = null
            },
            onSave = { saved ->
                onSaveWorkflowPreset(saved)
                showCreateWorkflowDialog = false
                editingWorkflowPreset = null
            }
        )
    }
}

@Composable
private fun DocumentGridCard(
    doc: DocumentWithPages,
    searchQuery: String = "",
    searchOcrOnly: Boolean = false,
    isCompactGrid: Boolean = false,
    onClick: () -> Unit,
    onQuickPreview: () -> Unit = {},
    onTogglePin: () -> Unit,
    onToggleFavorite: () -> Unit,
    onMoveToFolder: () -> Unit,
    onEditTags: () -> Unit,
    onSharePdf: () -> Unit,
    onDelete: () -> Unit
) {
    var menuExpanded by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val category = DocumentCategory.fromKey(doc.document.categoryKey)
    val pageCount = doc.pages.size

    Box(modifier = Modifier.fillMaxWidth()) {
        if (pageCount > 1) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
                modifier = Modifier
                    .matchParentSize()
                    .padding(start = 3.dp, end = 3.dp, top = 4.dp)
            ) {}
        }
        Card(
            onClick = onClick,
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(
                width = if (doc.document.isPinned) 1.5.dp else 1.dp,
                color = if (doc.document.isPinned) MaterialTheme.colorScheme.primary.copy(alpha = 0.55f) else MaterialTheme.colorScheme.outlineVariant
            ),
            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = if (pageCount > 1) 3.dp else 0.dp)
                .testTag("doc_card_${doc.document.id}")
        ) {
            Column {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(if (isCompactGrid) 0.74f else 0.78f)
                        .background(MaterialTheme.colorScheme.surfaceContainerLow)
                ) {
                    val cover = doc.coverPath
                    if (cover != null && File(cover).exists()) {
                        AsyncImage(
                            model = ImageRequest.Builder(context)
                                .data(File(cover))
                                .crossfade(true)
                                .build(),
                            contentDescription = doc.document.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Icon(
                                Icons.Rounded.Description,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.outline,
                                modifier = Modifier.size(40.dp)
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .height(44.dp)
                            .background(
                                Brush.verticalGradient(
                                    listOf(Color.Transparent, Color.Black.copy(alpha = 0.45f))
                                )
                            )
                    )

                    Surface(
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(8.dp)
                    ) {
                        Text(
                            text = category.label,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                        )
                    }

                    if (!isCompactGrid && doc.sortedPages.size > 1) {
                        GridCardMultiPageThumbnailStrip(
                            doc = doc,
                            onOpenPreview = onQuickPreview,
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(8.dp)
                        )
                    } else if (doc.document.extractedText.isNotBlank()) {
                        val ocrBadge = remember(doc.document.extractedText) {
                            com.example.scanner.OnDeviceOcrEngine.formatCompactOcrBadge(doc.document.extractedText)
                        }
                        Surface(
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.88f),
                            shape = RoundedCornerShape(6.dp),
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(8.dp)
                        ) {
                            Text(
                                text = ocrBadge,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }

                    Surface(
                        color = Color.Black.copy(alpha = 0.68f),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(8.dp)
                    ) {
                        Text(
                            text = "$pageCount syf",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                        )
                    }

                    Row(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(2.dp),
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
                                    modifier = Modifier.size(13.dp)
                                )
                            }
                        }
                        if (doc.document.isFavorite) {
                            Box(
                                modifier = Modifier
                                    .padding(start = 2.dp)
                                    .size(24.dp)
                                    .clip(CircleShape)
                                    .background(Color.Black.copy(alpha = 0.45f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Star,
                                    contentDescription = "Favori",
                                    tint = FavoriteGold,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }
                        IconButton(
                            onClick = onQuickPreview,
                            modifier = Modifier.testTag("home_grid_preview_${doc.document.id}")
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(26.dp)
                                    .clip(CircleShape)
                                    .background(Color.Black.copy(alpha = 0.52f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ZoomIn,
                                    contentDescription = "Küçük resim önizleme",
                                    tint = Color.White,
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 12.dp, end = 2.dp, top = 8.dp, bottom = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        val highlightedHomeTitle = buildHighlightedTitleAnnotatedString(
                            title = doc.document.title,
                            query = searchQuery,
                            highlightColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            highlightBg = MaterialTheme.colorScheme.primaryContainer
                        )
                        Text(
                            text = highlightedHomeTitle,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = formatDocDate(doc.document.updatedAt),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                    }
                    Box {
                        IconButton(onClick = { menuExpanded = true }) {
                            Icon(
                                imageVector = Icons.Rounded.MoreVert,
                                contentDescription = "Seçenekler",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        DocumentActionMenu(
                            expanded = menuExpanded,
                            isPinned = doc.document.isPinned,
                            isFavorite = doc.document.isFavorite,
                            onDismiss = { menuExpanded = false },
                            onQuickPreview = { menuExpanded = false; onQuickPreview() },
                            onTogglePin = { menuExpanded = false; onTogglePin() },
                            onToggleFavorite = { menuExpanded = false; onToggleFavorite() },
                            onMoveToFolder = { menuExpanded = false; onMoveToFolder() },
                            onEditTags = { menuExpanded = false; onEditTags() },
                            onSharePdf = { menuExpanded = false; onSharePdf() },
                            onDelete = { menuExpanded = false; onDelete() }
                        )
                    }
                }

                val ocrSnippet = resolveGridSearchSnippet(
                    extractedText = doc.document.extractedText,
                    tags = doc.document.tags,
                    merchant = doc.document.receiptMerchant,
                    query = searchQuery,
                    highlightColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    highlightBg = MaterialTheme.colorScheme.primaryContainer,
                    ocrOnly = searchOcrOnly
                )
                if (ocrSnippet != null) {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 10.dp, end = 10.dp, bottom = 10.dp)
                    ) {
                        Text(
                            text = ocrSnippet,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DocumentListCard(
    doc: DocumentWithPages,
    searchQuery: String = "",
    searchOcrOnly: Boolean = false,
    onClick: () -> Unit,
    onQuickPreview: () -> Unit = {},
    onTogglePin: () -> Unit,
    onToggleFavorite: () -> Unit,
    onMoveToFolder: () -> Unit,
    onEditTags: () -> Unit,
    onSharePdf: () -> Unit,
    onDelete: () -> Unit
) {
    var menuExpanded by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val category = DocumentCategory.fromKey(doc.document.categoryKey)

    Card(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(
            width = if (doc.document.isPinned) 1.5.dp else 1.dp,
            color = if (doc.document.isPinned) MaterialTheme.colorScheme.primary.copy(alpha = 0.55f) else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("doc_row_${doc.document.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(width = 56.dp, height = 74.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerLow)
                    .clickable(onClick = onQuickPreview),
                contentAlignment = Alignment.Center
            ) {
                val cover = doc.coverPath
                if (cover != null && File(cover).exists()) {
                    AsyncImage(
                        model = ImageRequest.Builder(context)
                            .data(File(cover))
                            .crossfade(true)
                            .build(),
                        contentDescription = doc.document.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Icon(Icons.Rounded.Description, contentDescription = null, tint = MaterialTheme.colorScheme.outline)
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    val highlightedListTitle = buildHighlightedTitleAnnotatedString(
                        title = doc.document.title,
                        query = searchQuery,
                        highlightColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        highlightBg = MaterialTheme.colorScheme.primaryContainer
                    )
                    Text(
                        text = highlightedListTitle,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (doc.document.isPinned) {
                        Spacer(modifier = Modifier.width(6.dp))
                        Surface(color = MaterialTheme.colorScheme.primaryContainer, shape = RoundedCornerShape(6.dp)) {
                            Row(
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Icon(Icons.Rounded.PushPin, contentDescription = "Sabitlenmiş", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(12.dp))
                                Text(text = "Sabitli", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onPrimaryContainer)
                            }
                        }
                    }
                    if (doc.document.isFavorite) {
                        Spacer(modifier = Modifier.width(4.dp))
                        Icon(Icons.Rounded.Star, contentDescription = "Favori", tint = FavoriteGold, modifier = Modifier.size(16.dp))
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f), shape = RoundedCornerShape(6.dp)) {
                        Text(
                            text = category.label,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                    Text(
                        text = "${doc.pages.size} sayfa",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (doc.document.extractedText.isNotBlank()) {
                        val ocrBadge = remember(doc.document.extractedText) {
                            com.example.scanner.OnDeviceOcrEngine.formatCompactOcrBadge(doc.document.extractedText)
                        }
                        Surface(color = MaterialTheme.colorScheme.tertiaryContainer, shape = RoundedCornerShape(6.dp)) {
                            Text(
                                text = ocrBadge,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onTertiaryContainer,
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                            )
                        }
                    }
                    if (doc.document.watermarkText.isNotBlank()) {
                        Surface(color = MaterialTheme.colorScheme.secondaryContainer, shape = RoundedCornerShape(6.dp)) {
                            Text(
                                text = "Filigran",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = formatDocDate(doc.document.updatedAt),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                val listSnippet = resolveGridSearchSnippet(
                    extractedText = doc.document.extractedText,
                    tags = doc.document.tags,
                    merchant = doc.document.receiptMerchant,
                    query = searchQuery,
                    highlightColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    highlightBg = MaterialTheme.colorScheme.primaryContainer,
                    ocrOnly = searchOcrOnly
                )
                if (listSnippet != null) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        shape = RoundedCornerShape(6.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = listSnippet,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            Box {
                IconButton(onClick = { menuExpanded = true }) {
                    Icon(Icons.Rounded.MoreVert, contentDescription = "Seçenekler")
                }
                DocumentActionMenu(
                    expanded = menuExpanded,
                    isPinned = doc.document.isPinned,
                    isFavorite = doc.document.isFavorite,
                    onDismiss = { menuExpanded = false },
                    onQuickPreview = { menuExpanded = false; onQuickPreview() },
                    onTogglePin = { menuExpanded = false; onTogglePin() },
                    onToggleFavorite = { menuExpanded = false; onToggleFavorite() },
                    onMoveToFolder = { menuExpanded = false; onMoveToFolder() },
                    onEditTags = { menuExpanded = false; onEditTags() },
                    onSharePdf = { menuExpanded = false; onSharePdf() },
                    onDelete = { menuExpanded = false; onDelete() }
                )
            }
        }
    }
}

@Composable
private fun DocumentActionMenu(
    expanded: Boolean,
    isPinned: Boolean,
    isFavorite: Boolean,
    onDismiss: () -> Unit,
    onQuickPreview: () -> Unit,
    onTogglePin: () -> Unit,
    onToggleFavorite: () -> Unit,
    onMoveToFolder: () -> Unit,
    onEditTags: () -> Unit,
    onSharePdf: () -> Unit,
    onDelete: () -> Unit
) {
    DropdownMenu(expanded = expanded, onDismissRequest = onDismiss) {
        DropdownMenuItem(
            leadingIcon = { Icon(Icons.Rounded.Visibility, contentDescription = null) },
            text = { Text("Küçük Resim Önizle") },
            onClick = onQuickPreview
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
            leadingIcon = {
                Icon(
                    imageVector = if (isFavorite) Icons.Rounded.StarOutline else Icons.Rounded.Star,
                    contentDescription = null
                )
            },
            text = { Text(if (isFavorite) "Favorilerden Çıkar" else "Favorilere Ekle") },
            onClick = onToggleFavorite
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
            leadingIcon = { Icon(Icons.Rounded.PictureAsPdf, contentDescription = null) },
            text = { Text("PDF Olarak Paylaş") },
            onClick = onSharePdf
        )
        DropdownMenuItem(
            leadingIcon = { Icon(Icons.Rounded.DeleteOutline, contentDescription = null, tint = MaterialTheme.colorScheme.error) },
            text = { Text("Sil", color = MaterialTheme.colorScheme.error) },
            onClick = onDelete
        )
    }
}

private fun formatDocDate(timestamp: Long): String {
    val formatter = SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.forLanguageTag("tr-TR"))
    return formatter.format(Date(timestamp))
}

internal fun buildOcrSearchSnippet(
    extractedText: String,
    query: String,
    highlightColor: Color,
    highlightBg: Color
): AnnotatedString? = com.example.ui.components.buildTurkishOcrSearchSnippet(
    extractedText = extractedText,
    query = query,
    highlightColor = highlightColor,
    highlightBg = highlightBg
)
