package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.DriveFileMove
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.CloudSync
import androidx.compose.material.icons.rounded.Collections
import androidx.compose.material.icons.rounded.ContactPhone
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.DocumentScanner
import androidx.compose.material.icons.rounded.Draw
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EventAvailable
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.HourglassTop
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.PrivacyTip
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material.icons.rounded.Tag
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.ViewAgenda
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.backup.FirestoreSyncUiState
import com.example.data.AppSettings
import com.example.data.DocumentWithPages
import com.example.data.FolderEntity
import com.example.scanner.CaptureMode
import com.example.scanner.DateFilter
import com.example.scanner.DocumentCategory
import com.example.scanner.DocumentChecklistItem
import com.example.scanner.DocumentWorkflowStatus
import com.example.scanner.DuplicateDocumentGroup
import com.example.scanner.MonthlyBudgetAlert
import com.example.scanner.SavedMeetingRecord
import com.example.scanner.ScanFilter
import com.example.scanner.ScanWorkflowPreset
import com.example.scanner.SortOrder
import com.example.scanner.StorageHygieneHelper
import com.example.scanner.computeMonthlyBudgetAlert
import com.example.scanner.parseFlexibleAmount
import com.example.ui.components.AdvancedFilterSheet
import com.example.ui.components.HomeBatchOcrBanner
import com.example.ui.components.HomeStaleBackupBanner
import com.example.ui.components.shouldShowStaleBackupReminder
import com.example.ui.theme.FavoriteGold
import com.example.viewmodel.OcrIndexUiState
import java.io.File
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.UUID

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
    modifier: Modifier = Modifier
) {
    var isSearchVisible by remember { mutableStateOf(false) }
    var sortMenuExpanded by remember { mutableStateOf(false) }
    var showFilterSheet by remember { mutableStateOf(false) }
    var pendingDeleteDoc by remember { mutableStateOf<DocumentWithPages?>(null) }
    var quickFolderDoc by remember { mutableStateOf<DocumentWithPages?>(null) }
    var quickTagsDoc by remember { mutableStateOf<DocumentWithPages?>(null) }
    var showPendingTasksSheet by remember { mutableStateOf(false) }
    var showPendingDocsSheet by remember { mutableStateOf(false) }
    var showWorkflowManagerDialog by remember { mutableStateOf(false) }
    var editingWorkflowPreset by remember { mutableStateOf<ScanWorkflowPreset?>(null) }
    var showCreateWorkflowDialog by remember { mutableStateOf(false) }
    var showWorkspaceDetails by remember { mutableStateOf(false) }
    var showDuplicatesDialog by remember { mutableStateOf(false) }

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

    val activeFilterCount = (if (dateFilter != DateFilter.ALL) 1 else 0) +
        (if (favoritesOnly) 1 else 0) +
        (if (!selectedTag.isNullOrBlank()) 1 else 0)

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
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = stringResource(R.string.tagline),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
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

                IconButton(
                    onClick = { showFilterSheet = true },
                    modifier = Modifier.testTag("home_filter_button")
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
                            contentDescription = "Filtrele",
                            tint = if (activeFilterCount > 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                Box {
                    IconButton(
                        onClick = { sortMenuExpanded = true },
                        modifier = Modifier.testTag("home_sort_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Sort,
                            contentDescription = "Sırala"
                        )
                    }
                    DropdownMenu(
                        expanded = sortMenuExpanded,
                        onDismissRequest = { sortMenuExpanded = false }
                    ) {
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

                IconButton(
                    onClick = onToggleGrid,
                    modifier = Modifier.testTag("home_layout_toggle")
                ) {
                    Icon(
                        imageVector = if (settings.isGridView) Icons.Rounded.ViewAgenda else Icons.Rounded.GridView,
                        contentDescription = "Görünüm değiştir"
                    )
                }

                IconButton(
                    onClick = onOpenSettings,
                    modifier = Modifier.testTag("home_settings_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Settings,
                        contentDescription = "Ayarlar"
                    )
                }
            }

            AnimatedVisibility(
                visible = isSearchVisible,
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = onSearchChange,
                        placeholder = {
                            Text(
                                if (searchOcrOnly) {
                                    "Belgelerin OCR metni içinde ara…"
                                } else {
                                    stringResource(R.string.search_hint)
                                }
                            )
                        },
                        leadingIcon = {
                            Icon(Icons.Rounded.Search, contentDescription = null)
                        },
                        trailingIcon = {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(onClick = { onSearchChange("") }) {
                                    Icon(Icons.Rounded.Close, contentDescription = "Temizle")
                                }
                            }
                        },
                        singleLine = true,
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
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Rounded.TextFields,
                                        contentDescription = null,
                                        modifier = Modifier.size(15.dp)
                                    )
                                },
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
                                    modifier = Modifier.testTag("home_index_missing_ocr")
                                )
                            }
                        }
                    }
                }
            }
        }

        val totalPageCount = remember(sourceDocsForSummary) {
            sourceDocsForSummary.sumOf { it.pages.size }
        }
        val ocrIndexedCount = remember(sourceDocsForSummary) {
            sourceDocsForSummary.count { it.document.extractedText.isNotBlank() }
        }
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
                    parseFlexibleAmount(docWithPages.document.receiptTotal) ?: 0.0
                } else {
                    0.0
                }
            }
        }
        val upcomingReminders = remember(reminderDocuments) {
            reminderDocuments
                .filter { it.document.reminderAt != null }
                .sortedBy { it.document.reminderAt ?: Long.MAX_VALUE }
                .take(8)
        }
        val folderNamesById = remember(folders) {
            folders.associate { it.id to it.name }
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

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentAlignment = Alignment.TopCenter
        ) {
            if (settings.isGridView) {
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 160.dp),
                    contentPadding = PaddingValues(
                        start = 16.dp,
                        end = 16.dp,
                        top = 6.dp,
                        bottom = 104.dp
                    ),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 840.dp)
                ) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        HomeFastAccessDock(
                            usageProfile = usageProfile,
                            presets = workflowPresets,
                            recentToolIds = recentToolIds,
                            onOpenToolById = onOpenToolById,
                            onClearRecentTools = onClearRecentTools,
                            onScanSingle = { onStartScan(CaptureMode.SINGLE) },
                            onScanBatch = { onStartScan(CaptureMode.BATCH) },
                            onImportGallery = {
                                galleryPicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            onImportPdf = { pdfPicker.launch(arrayOf("application/pdf")) },
                            onScanId = { onStartScan(CaptureMode.ID) },
                            onScanOcr = { onStartScan(CaptureMode.OCR) },
                            onOpenSignatures = onOpenSignatures,
                            onOpenAllTools = onOpenToolsTab,
                            onChangeProfile = onChangeUsageProfile,
                            onRunPreset = onRunWorkflowPreset,
                            onAddPreset = { showCreateWorkflowDialog = true },
                            onManagePresets = { showWorkflowManagerDialog = true }
                        )
                    }

                    if (showBatchOcrBanner) {
                        item(span = { GridItemSpan(maxLineSpan) }) {
                            HomeBatchOcrBanner(
                                missingOcrCount = missingOcrCount,
                                ocrIndexState = ocrIndexState,
                                onStartBatchOcr = onIndexMissingOcr,
                                onCancelBatchOcr = onCancelIndexMissingOcr
                            )
                        }
                    }

                    if (showStaleBackupBanner) {
                        item(span = { GridItemSpan(maxLineSpan) }) {
                            HomeStaleBackupBanner(
                                lastBackupAtMs = lastAnyBackupAtMs,
                                nowMs = reminderNowMs,
                                onOpenBackup = onOpenBackup,
                                onDismiss = onDismissStaleBackupReminder
                            )
                        }
                    }

                    if (monthlyBudgetAlert != null) {
                        item(span = { GridItemSpan(maxLineSpan) }) {
                            HomeBudgetAlertBanner(
                                alert = monthlyBudgetAlert,
                                onOpenReceiptReport = onOpenReceiptReport
                            )
                        }
                    }

                    if (duplicateGroups.isNotEmpty()) {
                        item(span = { GridItemSpan(maxLineSpan) }) {
                            HomeDuplicateDocsBanner(
                                groups = duplicateGroups,
                                onReview = { showDuplicatesDialog = true }
                            )
                        }
                    }

                    item(span = { GridItemSpan(maxLineSpan) }) {
                        HomeCompactWorkspaceStrip(
                            totalDocCount = sourceDocsForSummary.size,
                            totalPageCount = totalPageCount,
                            ocrIndexedCount = ocrIndexedCount,
                            invoiceCount = invoiceCount,
                            monthlySpendTotal = monthlySpendTotal,
                            pendingTaskCount = pendingTaskPairs.size,
                            pendingStatusCount = pendingStatusDocs.size,
                            reminderDocs = upcomingReminders,
                            meetingRecords = meetingRecords,
                            usageProfile = usageProfile,
                            expanded = showWorkspaceDetails,
                            onToggleExpanded = { showWorkspaceDetails = !showWorkspaceDetails },
                            onOpenArchiveAssistant = onOpenArchiveAssistant,
                            onOpenControlCenter = onOpenDailyControlCenter,
                            onOpenTasks = { showPendingTasksSheet = true },
                            onOpenPendingDocs = { showPendingDocsSheet = true },
                            onOpenReminders = onOpenReminders,
                            onOpenReceiptReport = onOpenReceiptReport,
                            onOpenSmartRedaction = onOpenSmartRedaction,
                            onOpenDocument = onOpenDocument,
                            onOpenMeetingRecord = onOpenMeetingRecord,
                            onToggleMeetingTask = onToggleMeetingTask,
                            onExportOpenTasksPdf = onExportOpenMeetingTasksPdf,
                            onChangeProfile = onChangeUsageProfile,
                            onOpenInventory = onOpenInventory,
                            onOpenContactsDirectory = onOpenContactsDirectory,
                            onOpenTemplateLibrary = onOpenTemplateLibrary,
                            onOpenArchiveStats = onOpenArchiveStats,
                            onOpenQuizStudio = onOpenQuizStudio,
                            onOpenCatalogPdf = onOpenCatalogPdf
                        )
                    }

                    item(span = { GridItemSpan(maxLineSpan) }) {
                        HomeSecurityCloudSummaryCard(
                            lockedDocCount = lockedDocCount,
                            settings = settings,
                            firestoreSyncState = firestoreSyncState,
                            lastAnyBackupAtMs = lastAnyBackupAtMs,
                            onOpenVault = onOpenVault,
                            onOpenCloudArchive = onOpenCloudArchive,
                            onTriggerCloudSync = onTriggerCloudSync,
                            onOpenBackup = onOpenBackup
                        )
                    }

                    if (recentDocs.isNotEmpty()) {
                        item(span = { GridItemSpan(maxLineSpan) }) {
                            HomeRecentDocsStrip(
                                recentDocs = recentDocs,
                                onOpenDocument = onOpenDocument,
                                onSharePdf = onSharePdf,
                                onClearRecent = onClearRecentDocs
                            )
                        }
                    }

                    item(span = { GridItemSpan(maxLineSpan) }) {
                        LazyRow(
                            contentPadding = PaddingValues(vertical = 2.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(DocumentCategory.entries) { category ->
                                val isSelected = category == selectedCategory
                                FilterChip(
                                    selected = isSelected,
                                    onClick = { onCategorySelect(category) },
                                    label = {
                                        Text(
                                            text = category.label,
                                            style = MaterialTheme.typography.labelMedium
                                        )
                                    },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                        selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                                    ),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.testTag("category_chip_${category.key.lowercase()}")
                                )
                            }
                        }
                    }

                    if (documents.isEmpty()) {
                        item(span = { GridItemSpan(maxLineSpan) }) {
                            EmptyDocumentsState(
                                isFiltered = searchQuery.isNotBlank() || selectedCategory != DocumentCategory.ALL || activeFilterCount > 0,
                                onStartScan = { onStartScan(CaptureMode.SINGLE) },
                                onImportGallery = {
                                    galleryPicker.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                }
                            )
                        }
                    } else {
                        item(span = { GridItemSpan(maxLineSpan) }) {
                            DocumentsCountHeader(
                                count = documents.size,
                                aiEnabled = settings.autoAiRefine
                            )
                        }
                        items(documents, key = { it.document.id }) { doc ->
                            DocumentGridCard(
                                doc = doc,
                                searchQuery = searchQuery,
                                onClick = { onOpenDocument(doc.document.id) },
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
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(
                        start = 16.dp,
                        end = 16.dp,
                        top = 6.dp,
                        bottom = 104.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 840.dp)
                ) {
                    item {
                        HomeFastAccessDock(
                            usageProfile = usageProfile,
                            presets = workflowPresets,
                            recentToolIds = recentToolIds,
                            onOpenToolById = onOpenToolById,
                            onClearRecentTools = onClearRecentTools,
                            onScanSingle = { onStartScan(CaptureMode.SINGLE) },
                            onScanBatch = { onStartScan(CaptureMode.BATCH) },
                            onImportGallery = {
                                galleryPicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            onImportPdf = { pdfPicker.launch(arrayOf("application/pdf")) },
                            onScanId = { onStartScan(CaptureMode.ID) },
                            onScanOcr = { onStartScan(CaptureMode.OCR) },
                            onOpenSignatures = onOpenSignatures,
                            onOpenAllTools = onOpenToolsTab,
                            onChangeProfile = onChangeUsageProfile,
                            onRunPreset = onRunWorkflowPreset,
                            onAddPreset = { showCreateWorkflowDialog = true },
                            onManagePresets = { showWorkflowManagerDialog = true }
                        )
                    }

                    if (showBatchOcrBanner) {
                        item {
                            HomeBatchOcrBanner(
                                missingOcrCount = missingOcrCount,
                                ocrIndexState = ocrIndexState,
                                onStartBatchOcr = onIndexMissingOcr,
                                onCancelBatchOcr = onCancelIndexMissingOcr
                            )
                        }
                    }

                    if (showStaleBackupBanner) {
                        item {
                            HomeStaleBackupBanner(
                                lastBackupAtMs = lastAnyBackupAtMs,
                                nowMs = reminderNowMs,
                                onOpenBackup = onOpenBackup,
                                onDismiss = onDismissStaleBackupReminder
                            )
                        }
                    }

                    if (monthlyBudgetAlert != null) {
                        item {
                            HomeBudgetAlertBanner(
                                alert = monthlyBudgetAlert,
                                onOpenReceiptReport = onOpenReceiptReport
                            )
                        }
                    }

                    if (duplicateGroups.isNotEmpty()) {
                        item {
                            HomeDuplicateDocsBanner(
                                groups = duplicateGroups,
                                onReview = { showDuplicatesDialog = true }
                            )
                        }
                    }

                    item {
                        HomeCompactWorkspaceStrip(
                            totalDocCount = sourceDocsForSummary.size,
                            totalPageCount = totalPageCount,
                            ocrIndexedCount = ocrIndexedCount,
                            invoiceCount = invoiceCount,
                            monthlySpendTotal = monthlySpendTotal,
                            pendingTaskCount = pendingTaskPairs.size,
                            pendingStatusCount = pendingStatusDocs.size,
                            reminderDocs = upcomingReminders,
                            meetingRecords = meetingRecords,
                            usageProfile = usageProfile,
                            expanded = showWorkspaceDetails,
                            onToggleExpanded = { showWorkspaceDetails = !showWorkspaceDetails },
                            onOpenArchiveAssistant = onOpenArchiveAssistant,
                            onOpenControlCenter = onOpenDailyControlCenter,
                            onOpenTasks = { showPendingTasksSheet = true },
                            onOpenPendingDocs = { showPendingDocsSheet = true },
                            onOpenReminders = onOpenReminders,
                            onOpenReceiptReport = onOpenReceiptReport,
                            onOpenSmartRedaction = onOpenSmartRedaction,
                            onOpenDocument = onOpenDocument,
                            onOpenMeetingRecord = onOpenMeetingRecord,
                            onToggleMeetingTask = onToggleMeetingTask,
                            onExportOpenTasksPdf = onExportOpenMeetingTasksPdf,
                            onChangeProfile = onChangeUsageProfile,
                            onOpenInventory = onOpenInventory,
                            onOpenContactsDirectory = onOpenContactsDirectory,
                            onOpenTemplateLibrary = onOpenTemplateLibrary,
                            onOpenArchiveStats = onOpenArchiveStats,
                            onOpenQuizStudio = onOpenQuizStudio,
                            onOpenCatalogPdf = onOpenCatalogPdf
                        )
                    }

                    item {
                        HomeSecurityCloudSummaryCard(
                            lockedDocCount = lockedDocCount,
                            settings = settings,
                            firestoreSyncState = firestoreSyncState,
                            lastAnyBackupAtMs = lastAnyBackupAtMs,
                            onOpenVault = onOpenVault,
                            onOpenCloudArchive = onOpenCloudArchive,
                            onTriggerCloudSync = onTriggerCloudSync,
                            onOpenBackup = onOpenBackup
                        )
                    }

                    if (recentDocs.isNotEmpty()) {
                        item {
                            HomeRecentDocsStrip(
                                recentDocs = recentDocs,
                                onOpenDocument = onOpenDocument,
                                onSharePdf = onSharePdf,
                                onClearRecent = onClearRecentDocs
                            )
                        }
                    }

                    item {
                        LazyRow(
                            contentPadding = PaddingValues(vertical = 2.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(DocumentCategory.entries) { category ->
                                val isSelected = category == selectedCategory
                                FilterChip(
                                    selected = isSelected,
                                    onClick = { onCategorySelect(category) },
                                    label = {
                                        Text(
                                            text = category.label,
                                            style = MaterialTheme.typography.labelMedium
                                        )
                                    },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                        selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                                    ),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.testTag("category_chip_${category.key.lowercase()}")
                                )
                            }
                        }
                    }

                    if (documents.isEmpty()) {
                        item {
                            EmptyDocumentsState(
                                isFiltered = searchQuery.isNotBlank() || selectedCategory != DocumentCategory.ALL || activeFilterCount > 0,
                                onStartScan = { onStartScan(CaptureMode.SINGLE) },
                                onImportGallery = {
                                    galleryPicker.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                }
                            )
                        }
                    } else {
                        item {
                            DocumentsCountHeader(
                                count = documents.size,
                                aiEnabled = settings.autoAiRefine
                            )
                        }
                        items(documents, key = { it.document.id }) { doc ->
                            DocumentListCard(
                                doc = doc,
                                searchQuery = searchQuery,
                                onClick = { onOpenDocument(doc.document.id) },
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
                    Text(
                        text = stringResource(R.string.detail_delete),
                        color = MaterialTheme.colorScheme.error
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteDoc = null }) {
                    Text(stringResource(R.string.cancel))
                }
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

    if (showDuplicatesDialog && duplicateGroups.isNotEmpty()) {
        val docsToTrash = remember(duplicateGroups) {
            duplicateGroups.flatMap { group ->
                val sorted = group.documents.map { it.docWithPages }.sortedByDescending { it.document.createdAt }
                sorted.drop(1)
            }.distinctBy { it.document.id }
        }
        AlertDialog(
            onDismissRequest = { showDuplicatesDialog = false },
            title = { Text("Yinelenen Belgeler (${docsToTrash.size} Kopya)") },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Her grupta en yeni tarama korunur; eski kopyalar çöp kutusuna taşınır.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    duplicateGroups.take(6).forEach { group ->
                        val newest = group.documents.map { it.docWithPages }.maxByOrNull { it.document.createdAt }
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Text(
                                    text = newest?.document?.title ?: "Benzer Belge Grubu",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${group.documents.size} kopya • ${group.reason}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                    if (duplicateGroups.size > 6) {
                        Text(
                            text = "+${duplicateGroups.size - 6} grup daha",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onTrashDuplicateDocuments(docsToTrash)
                        showDuplicatesDialog = false
                    },
                    enabled = docsToTrash.isNotEmpty(),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier.testTag("home_duplicates_trash_confirm")
                ) {
                    Text("En Yeniyi Tut, ${docsToTrash.size} Kopyayı Çöpe At")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDuplicatesDialog = false }) {
                    Text("Vazgeç")
                }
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

    if (showPendingTasksSheet) {
        ModalBottomSheet(
            onDismissRequest = { showPendingTasksSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Bekleyen Görevler (${pendingTaskPairs.size})",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Belgelerinizdeki tamamlanmamış kontrol maddeleri",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    TextButton(onClick = { showPendingTasksSheet = false }) {
                        Text("Kapat")
                    }
                }
                HorizontalDivider()
                if (pendingTaskPairs.isEmpty()) {
                    Text(
                        text = "Harika! Bekleyen açık görev bulunmuyor.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 12.dp)
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(320.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(pendingTaskPairs, key = { (doc, item) -> "${doc.document.id}_${item.id}" }) { (doc, item) ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 8.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Checkbox(
                                        checked = item.isDone,
                                        onCheckedChange = { onToggleChecklistItem(doc.document.id, item.id) },
                                        modifier = Modifier.testTag("home_pending_task_check_${item.id}")
                                    )
                                    Column(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clickable {
                                                showPendingTasksSheet = false
                                                onOpenDocument(doc.document.id)
                                            }
                                            .padding(horizontal = 6.dp, vertical = 4.dp)
                                    ) {
                                        Text(
                                            text = item.text,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Medium,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = doc.document.title,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    IconButton(
                                        onClick = {
                                            showPendingTasksSheet = false
                                            onOpenDocument(doc.document.id)
                                        }
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                            contentDescription = "Belgeyi aç"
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

    if (showPendingDocsSheet) {
        ModalBottomSheet(
            onDismissRequest = { showPendingDocsSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Bekleyen Belgeler (${pendingStatusDocs.size})",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "\"Bekliyor\" durum etiketine sahip belgeler",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    TextButton(
                        onClick = {
                            showPendingDocsSheet = false
                            onOpenFilesTab()
                        }
                    ) {
                        Text("Dosyalar")
                    }
                }
                HorizontalDivider()
                if (pendingStatusDocs.isEmpty()) {
                    Text(
                        text = "\"Bekliyor\" olarak işaretlenmiş belge yok.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 12.dp)
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(300.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(pendingStatusDocs, key = { "pend_${it.document.id}" }) { doc ->
                            Surface(
                                onClick = {
                                    showPendingDocsSheet = false
                                    onOpenDocument(doc.document.id)
                                },
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("home_pending_doc_item_${doc.document.id}")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.HourglassTop,
                                        contentDescription = null,
                                        tint = Color(DocumentWorkflowStatus.PENDING.colorArgb)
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
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                        contentDescription = "Belgeyi aç",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showWorkflowManagerDialog) {
        AlertDialog(
            onDismissRequest = { showWorkflowManagerDialog = false },
            title = { Text("Özel Tarama İş Akışları") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Tek dokunuşla tarama modu, filtre, kategori, klasör ve durum uygulayan akışları yönetin.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(260.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(workflowPresets, key = { "mgr_wf_${it.id}" }) { preset ->
                            val tint = Color(preset.accentColorArgb)
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = tint.copy(alpha = 0.08f),
                                border = BorderStroke(1.dp, tint.copy(alpha = 0.25f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = preset.name,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = preset.subtitle.ifBlank {
                                                "${preset.captureMode.label} • ${preset.defaultFilter.label} • ${preset.targetCategory.label}"
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    IconButton(
                                        onClick = {
                                            showWorkflowManagerDialog = false
                                            editingWorkflowPreset = preset
                                        }
                                    ) {
                                        Icon(Icons.Rounded.Edit, contentDescription = "Düzenle")
                                    }
                                    IconButton(
                                        onClick = { onDeleteWorkflowPreset(preset.id) }
                                    ) {
                                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Sil", tint = MaterialTheme.colorScheme.error)
                                    }
                                }
                            }
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        TextButton(onClick = onRestoreDefaultWorkflows) {
                            Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Varsayılanlar")
                        }
                        TextButton(
                            onClick = {
                                showWorkflowManagerDialog = false
                                showCreateWorkflowDialog = true
                            }
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Yeni Ekle")
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showWorkflowManagerDialog = false }) { Text("Kapat") }
            }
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
private fun HomeFastAccessDock(
    usageProfile: String,
    presets: List<ScanWorkflowPreset>,
    recentToolIds: List<String> = emptyList(),
    onOpenToolById: (String) -> Unit = {},
    onClearRecentTools: () -> Unit = {},
    onScanSingle: () -> Unit,
    onScanBatch: () -> Unit,
    onImportGallery: () -> Unit,
    onImportPdf: () -> Unit,
    onScanId: () -> Unit,
    onScanOcr: () -> Unit,
    onOpenSignatures: () -> Unit,
    onOpenAllTools: () -> Unit,
    onChangeProfile: (String) -> Unit,
    onRunPreset: (ScanWorkflowPreset) -> Unit,
    onAddPreset: () -> Unit,
    onManagePresets: () -> Unit
) {
    var profileMenuExpanded by remember { mutableStateOf(false) }
    val profileLabel = when (usageProfile) {
        "STUDENT" -> "Öğrenci"
        "PERSONAL" -> "Kişisel"
        else -> "İş"
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            QuickToolTile(
                label = "Akıllı Tara",
                icon = Icons.Rounded.DocumentScanner,
                tint = MaterialTheme.colorScheme.primary,
                isPrimary = true,
                onClick = onScanSingle,
                modifier = Modifier.weight(1f).testTag("quick_scan_button")
            )
            QuickToolTile(
                label = "Çoklu Tara",
                icon = Icons.Rounded.Collections,
                tint = MaterialTheme.colorScheme.secondary,
                isPrimary = false,
                onClick = onScanBatch,
                modifier = Modifier.weight(1f).testTag("quick_batch_button")
            )
            QuickToolTile(
                label = "Görsel Aktar",
                icon = Icons.Rounded.PhotoLibrary,
                tint = MaterialTheme.colorScheme.tertiary,
                isPrimary = false,
                onClick = onImportGallery,
                modifier = Modifier.weight(1f).testTag("quick_gallery_button")
            )
            QuickToolTile(
                label = "PDF Aktar",
                icon = Icons.Rounded.PictureAsPdf,
                tint = MaterialTheme.colorScheme.error,
                isPrimary = false,
                onClick = onImportPdf,
                modifier = Modifier.weight(1f).testTag("quick_pdf_import_button")
            )
        }

        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.testTag("home_quick_chips_row")
        ) {
            item {
                AssistChip(
                    onClick = onScanId,
                    label = { Text("Kimlik", style = MaterialTheme.typography.labelMedium) },
                    leadingIcon = {
                        Icon(
                            Icons.Rounded.Badge,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    modifier = Modifier.testTag("quick_id_button")
                )
            }
            item {
                AssistChip(
                    onClick = onScanOcr,
                    label = { Text("OCR", style = MaterialTheme.typography.labelMedium) },
                    leadingIcon = {
                        Icon(
                            Icons.Rounded.TextFields,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    modifier = Modifier.testTag("quick_ocr_button")
                )
            }
            item {
                AssistChip(
                    onClick = onOpenSignatures,
                    label = { Text("İmza", style = MaterialTheme.typography.labelMedium) },
                    leadingIcon = {
                        Icon(
                            Icons.Rounded.Draw,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    modifier = Modifier.testTag("quick_sign_button")
                )
            }
            item {
                Box {
                    AssistChip(
                        onClick = { profileMenuExpanded = true },
                        label = { Text("Profil: $profileLabel", style = MaterialTheme.typography.labelMedium) },
                        leadingIcon = {
                            Icon(
                                Icons.Rounded.Tune,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        modifier = Modifier.testTag("home_profile_cycle_chip")
                    )
                    DropdownMenu(
                        expanded = profileMenuExpanded,
                        onDismissRequest = { profileMenuExpanded = false }
                    ) {
                        listOf("BUSINESS" to "İş", "STUDENT" to "Öğrenci", "PERSONAL" to "Kişisel").forEach { (key, label) ->
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = if (usageProfile == key) "$label (Aktif)" else label,
                                        fontWeight = if (usageProfile == key) FontWeight.Bold else FontWeight.Normal
                                    )
                                },
                                onClick = {
                                    profileMenuExpanded = false
                                    onChangeProfile(key)
                                }
                            )
                        }
                    }
                }
            }
            items(presets, key = { "wf_${it.id}" }) { preset ->
                val tint = Color(preset.accentColorArgb)
                val modeIcon = when (preset.captureMode) {
                    CaptureMode.BATCH -> Icons.Rounded.Collections
                    CaptureMode.ID -> Icons.Rounded.Badge
                    CaptureMode.OCR -> Icons.Rounded.TextFields
                    else -> Icons.Rounded.Bolt
                }
                AssistChip(
                    onClick = { onRunPreset(preset) },
                    label = {
                        Text(
                            text = preset.name,
                            style = MaterialTheme.typography.labelMedium,
                            maxLines = 1
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = modeIcon,
                            contentDescription = null,
                            tint = tint,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    colors = AssistChipDefaults.assistChipColors(
                        containerColor = tint.copy(alpha = 0.08f)
                    ),
                    border = BorderStroke(1.dp, tint.copy(alpha = 0.32f)),
                    modifier = Modifier.testTag("home_workflow_chip_${preset.id}")
                )
            }
            item {
                AssistChip(
                    onClick = onAddPreset,
                    label = { Text("Akış Ekle", style = MaterialTheme.typography.labelMedium) },
                    leadingIcon = {
                        Icon(
                            Icons.Rounded.Add,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    modifier = Modifier.testTag("home_add_workflow_chip")
                )
            }
            item {
                AssistChip(
                    onClick = onManagePresets,
                    label = { Text("Akışlar", style = MaterialTheme.typography.labelMedium) },
                    leadingIcon = {
                        Icon(
                            Icons.Rounded.Edit,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    modifier = Modifier.testTag("home_manage_workflows_button")
                )
            }
            item {
                AssistChip(
                    onClick = onOpenAllTools,
                    label = { Text("Tümü", style = MaterialTheme.typography.labelMedium) },
                    leadingIcon = {
                        Icon(
                            Icons.Rounded.Apps,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    modifier = Modifier.testTag("quick_all_tools_button")
                )
            }
        }

        if (recentToolIds.isNotEmpty()) {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.testTag("home_recent_tools_row")
            ) {
                item(key = "recent_tools_label") {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.padding(end = 2.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.History,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "Son Araçlar:",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                items(recentToolIds.take(5), key = { "recent_tool_$it" }) { toolId ->
                    val (label, icon) = resolveHomeRecentToolMeta(toolId)
                    AssistChip(
                        onClick = { onOpenToolById(toolId) },
                        label = { Text(label, style = MaterialTheme.typography.labelSmall, maxLines = 1) },
                        leadingIcon = {
                            Icon(icon, contentDescription = null, modifier = Modifier.size(15.dp))
                        },
                        modifier = Modifier.testTag("home_recent_tool_$toolId")
                    )
                }
                item(key = "recent_tools_clear") {
                    TextButton(
                        onClick = onClearRecentTools,
                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("home_clear_recent_tools")
                    ) {
                        Text("Temizle", style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }
    }
}

@Composable
private fun HomeCompactWorkspaceStrip(
    totalDocCount: Int,
    totalPageCount: Int,
    ocrIndexedCount: Int,
    invoiceCount: Int,
    monthlySpendTotal: Double,
    pendingTaskCount: Int,
    pendingStatusCount: Int,
    reminderDocs: List<DocumentWithPages>,
    meetingRecords: List<SavedMeetingRecord>,
    usageProfile: String,
    expanded: Boolean,
    onToggleExpanded: () -> Unit,
    onOpenArchiveAssistant: () -> Unit,
    onOpenControlCenter: () -> Unit,
    onOpenTasks: () -> Unit,
    onOpenPendingDocs: () -> Unit,
    onOpenReminders: () -> Unit,
    onOpenReceiptReport: () -> Unit,
    onOpenSmartRedaction: () -> Unit,
    onOpenDocument: (Long) -> Unit,
    onOpenMeetingRecord: (SavedMeetingRecord) -> Unit,
    onToggleMeetingTask: (String, Int) -> Unit,
    onExportOpenTasksPdf: () -> Unit,
    onChangeProfile: (String) -> Unit,
    onOpenInventory: () -> Unit,
    onOpenContactsDirectory: () -> Unit,
    onOpenTemplateLibrary: () -> Unit,
    onOpenArchiveStats: () -> Unit,
    onOpenQuizStudio: () -> Unit,
    onOpenCatalogPdf: () -> Unit
) {
    val spendFmt = remember {
        NumberFormat.getNumberInstance(Locale("tr", "TR")).apply {
            minimumFractionDigits = 0
            maximumFractionDigits = 0
        }
    }
    val openMeetingTaskCount = remember(meetingRecords) {
        meetingRecords.sumOf { rec ->
            rec.result.actionItems.indices.count { it !in rec.completedActionIndices }
        }
    }
    val totalOpenCount = pendingTaskCount + pendingStatusCount + openMeetingTaskCount + reminderDocs.size

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("home_workspace_strip")
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (totalDocCount == 0) {
                            "Çalışma Alanı • Başlamaya Hazır"
                        } else {
                            "$totalDocCount belge • $totalPageCount sayfa • $ocrIndexedCount OCR"
                        },
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (totalOpenCount > 0) {
                            "$totalOpenCount açık görev / vade • Günlük özet"
                        } else {
                            "Tüm görevler ve hatırlatıcılar güncel"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    AssistChip(
                        onClick = onOpenControlCenter,
                        label = { Text("Kontrol", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold) },
                        modifier = Modifier.testTag("home_open_control_center_button")
                    )
                    IconButton(
                        onClick = onToggleExpanded,
                        modifier = Modifier.testTag("home_toggle_workspace_details")
                    ) {
                        Icon(
                            imageVector = if (expanded) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown,
                            contentDescription = if (expanded) "Özeti daralt" else "Özeti genişlet"
                        )
                    }
                }
            }

            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (totalDocCount > 0) {
                    item {
                        AssistChip(
                            onClick = onOpenArchiveAssistant,
                            label = { Text("Arşive YZ Sor", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold) },
                            leadingIcon = {
                                Icon(
                                    Icons.Rounded.AutoAwesome,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            colors = AssistChipDefaults.assistChipColors(
                                containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                            ),
                            modifier = Modifier.testTag("home_archive_assistant_card")
                        )
                    }
                }
                item {
                    AssistChip(
                        onClick = onOpenTasks,
                        label = { Text("Görev ($pendingTaskCount)", style = MaterialTheme.typography.labelMedium) },
                        leadingIcon = {
                            Icon(
                                Icons.Rounded.Checklist,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        modifier = Modifier.testTag("home_summary_tasks")
                    )
                }
                item {
                    AssistChip(
                        onClick = onOpenReminders,
                        label = { Text("Vade (${reminderDocs.size})", style = MaterialTheme.typography.labelMedium) },
                        leadingIcon = {
                            Icon(
                                Icons.Rounded.NotificationsActive,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        modifier = Modifier.testTag("home_summary_reminders")
                    )
                }
                item {
                    AssistChip(
                        onClick = onOpenPendingDocs,
                        label = { Text("Bekleyen ($pendingStatusCount)", style = MaterialTheme.typography.labelMedium) },
                        leadingIcon = {
                            Icon(
                                Icons.Rounded.HourglassTop,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        modifier = Modifier.testTag("home_summary_pending_status")
                    )
                }
                item {
                    AssistChip(
                        onClick = onOpenSmartRedaction,
                        label = { Text("Sansürle", style = MaterialTheme.typography.labelMedium) },
                        leadingIcon = {
                            Icon(
                                Icons.Rounded.PrivacyTip,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        modifier = Modifier.testTag("home_summary_redact_chip")
                    )
                }
                if (invoiceCount > 0) {
                    item {
                        AssistChip(
                            onClick = onOpenReceiptReport,
                            label = {
                                Text(
                                    text = if (monthlySpendTotal > 0.0) {
                                        "₺${spendFmt.format(monthlySpendTotal)}"
                                    } else {
                                        "Bütçe ($invoiceCount)"
                                    },
                                    style = MaterialTheme.typography.labelMedium
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    Icons.Rounded.ReceiptLong,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            modifier = Modifier.testTag("home_summary_budget_chip")
                        )
                    }
                }
            }

            AnimatedVisibility(visible = expanded) {
                Column(
                    modifier = Modifier.padding(top = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    HomeUsageProfileStrip(
                        usageProfile = usageProfile,
                        onChangeProfile = onChangeProfile,
                        onOpenInventory = onOpenInventory,
                        onOpenContactsDirectory = onOpenContactsDirectory,
                        onOpenTemplateLibrary = onOpenTemplateLibrary,
                        onOpenArchiveStats = onOpenArchiveStats,
                        onOpenQuizStudio = onOpenQuizStudio,
                        onOpenCatalogPdf = onOpenCatalogPdf,
                        onOpenReceiptReport = onOpenReceiptReport,
                        onOpenReminders = onOpenReminders
                    )
                    HomeDailyControlCard(
                        reminderDocs = reminderDocs,
                        meetingRecords = meetingRecords,
                        pendingDocTaskCount = pendingTaskCount,
                        onOpenControlCenter = onOpenControlCenter,
                        onOpenDocument = onOpenDocument,
                        onOpenMeetingRecord = onOpenMeetingRecord,
                        onToggleMeetingTask = onToggleMeetingTask,
                        onExportOpenTasksPdf = onExportOpenTasksPdf
                    )
                    if (reminderDocs.isNotEmpty()) {
                        HomeUpcomingDeadlinesStrip(
                            reminderDocs = reminderDocs,
                            onOpenDocument = onOpenDocument,
                            onSeeAll = onOpenReminders
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun WorkflowPresetEditorDialog(
    initial: ScanWorkflowPreset?,
    folders: List<FolderEntity>,
    onDismiss: () -> Unit,
    onSave: (ScanWorkflowPreset) -> Unit
) {
    var name by remember(initial) { mutableStateOf(initial?.name.orEmpty()) }
    var captureMode by remember(initial) { mutableStateOf(initial?.captureMode ?: CaptureMode.SINGLE) }
    var filter by remember(initial) { mutableStateOf(initial?.defaultFilter ?: ScanFilter.VIVID) }
    var category by remember(initial) { mutableStateOf(initial?.targetCategory ?: DocumentCategory.OTHER) }
    var status by remember(initial) { mutableStateOf(initial?.targetStatus ?: DocumentWorkflowStatus.NONE) }
    var folderId by remember(initial) { mutableStateOf(initial?.targetFolderId) }
    var autoTag by remember(initial) { mutableStateOf(initial?.autoTag.orEmpty()) }
    val colorChoices = listOf(0xFF0F766EL, 0xFF4F46E5L, 0xFFD97706L, 0xFF0284C7L, 0xFFDC2626L)
    var accentArgb by remember(initial) { mutableStateOf(initial?.accentColorArgb ?: 0xFF0F766EL) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Yeni Tarama İş Akışı" else "İş Akışını Düzenle") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it.take(36) },
                    label = { Text("İş Akışı Adı (Örn: Vergi Fişi)") },
                    singleLine = true,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("wf_editor_name_input")
                )

                Text("Tarama Modu", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    listOf(CaptureMode.SINGLE, CaptureMode.BATCH, CaptureMode.ID).forEach { mode ->
                        FilterChip(
                            selected = captureMode == mode,
                            onClick = { captureMode = mode },
                            label = { Text(mode.label) }
                        )
                    }
                }

                Text("Otomatik Filtre", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    ScanFilter.entries.forEach { f ->
                        FilterChip(
                            selected = filter == f,
                            onClick = { filter = f },
                            label = { Text(f.label) }
                        )
                    }
                }

                Text("Hedef Kategori", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    DocumentCategory.entries.filter { it != DocumentCategory.ALL }.forEach { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = { category = cat },
                            label = { Text(cat.label) }
                        )
                    }
                }

                Text("Varsayılan Durum Etiketi", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    DocumentWorkflowStatus.entries.forEach { st ->
                        FilterChip(
                            selected = status == st,
                            onClick = { status = st },
                            label = { Text(st.label) }
                        )
                    }
                }

                if (folders.isNotEmpty()) {
                    Text("Hedef Klasör", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        FilterChip(
                            selected = folderId == null,
                            onClick = { folderId = null },
                            label = { Text("Otomatik / Yok") }
                        )
                        folders.forEach { fld ->
                            FilterChip(
                                selected = folderId == fld.id,
                                onClick = { folderId = fld.id },
                                label = { Text(fld.name) }
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = autoTag,
                    onValueChange = { autoTag = it.take(28) },
                    label = { Text("Otomatik Etiket (isteğe bağlı)") },
                    singleLine = true,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Renk:", style = MaterialTheme.typography.labelMedium)
                    colorChoices.forEach { argb ->
                        val selected = accentArgb == argb
                        Surface(
                            onClick = { accentArgb = argb },
                            shape = CircleShape,
                            color = Color(argb),
                            border = if (selected) BorderStroke(2.5.dp, MaterialTheme.colorScheme.onSurface) else null,
                            modifier = Modifier.size(28.dp)
                        ) {}
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = name.isNotBlank(),
                onClick = {
                    val autoSubtitle = buildString {
                        append(captureMode.label)
                        append(" • ")
                        append(filter.label)
                        if (status != DocumentWorkflowStatus.NONE) {
                            append(" • ")
                            append(status.label)
                        }
                    }
                    onSave(
                        ScanWorkflowPreset(
                            id = initial?.id ?: "wf_${UUID.randomUUID().toString().take(8)}",
                            name = name.trim(),
                            subtitle = autoSubtitle,
                            captureMode = captureMode,
                            defaultFilter = filter,
                            targetCategory = category,
                            targetStatus = status,
                            targetFolderId = folderId,
                            autoTag = autoTag.trim(),
                            accentColorArgb = accentArgb,
                            isBuiltIn = false
                        )
                    )
                },
                modifier = Modifier.testTag("wf_editor_save_button")
            ) { Text("Kaydet") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("İptal") }
        }
    )
}



@Composable
private fun HomeUpcomingDeadlinesStrip(
    reminderDocs: List<DocumentWithPages>,
    onOpenDocument: (Long) -> Unit,
    onSeeAll: () -> Unit
) {
    val nowMs = remember(reminderDocs) { System.currentTimeMillis() }
    val dateFmt = remember { SimpleDateFormat("dd MMM", Locale("tr", "TR")) }
    val dayMs = 86_400_000L

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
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
                    imageVector = Icons.Rounded.Schedule,
                    contentDescription = null,
                    tint = Color(0xFF2563EB),
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = "Yaklaşan Son Tarihler",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            TextButton(
                onClick = onSeeAll,
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                modifier = Modifier.testTag("home_deadlines_see_all")
            ) {
                Text("Tümü (${reminderDocs.size})", style = MaterialTheme.typography.labelSmall)
            }
        }

        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.testTag("home_upcoming_deadlines_strip")
        ) {
            items(reminderDocs, key = { "due_${it.document.id}" }) { doc ->
                val targetMs = doc.document.reminderAt ?: nowMs
                val diffDays = ((targetMs - nowMs) / dayMs).toInt()
                val (badgeLabel, badgeTint) = when {
                    targetMs < nowMs -> "Gecikti" to MaterialTheme.colorScheme.error
                    diffDays == 0 -> "Bugün" to Color(0xFFD97706)
                    diffDays == 1 -> "Yarın" to Color(0xFFD97706)
                    diffDays <= 7 -> "$diffDays gün" to Color(0xFF2563EB)
                    else -> dateFmt.format(Date(targetMs)) to Color(0xFF0F766E)
                }
                Surface(
                    onClick = { onOpenDocument(doc.document.id) },
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, badgeTint.copy(alpha = 0.35f)),
                    modifier = Modifier
                        .width(204.dp)
                        .testTag("home_deadline_card_${doc.document.id}")
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = badgeTint.copy(alpha = 0.14f)
                            ) {
                                Text(
                                    text = badgeLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = badgeTint,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                            Text(
                                text = dateFmt.format(Date(targetMs)),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(
                            text = doc.document.title,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = doc.document.reminderNote.ifBlank {
                                DocumentCategory.fromKey(doc.document.categoryKey).label
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}



@Composable
private fun HomeRecentDocsStrip(
    recentDocs: List<DocumentWithPages>,
    onOpenDocument: (Long) -> Unit,
    onSharePdf: (DocumentWithPages) -> Unit,
    onClearRecent: () -> Unit
) {
    if (recentDocs.isEmpty()) return
    val topRecent = recentDocs.first()
    val otherRecents = recentDocs.drop(1)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 2.dp, bottom = 4.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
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
                    imageVector = Icons.Rounded.History,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = "Hızlı Devam Et",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            TextButton(
                onClick = onClearRecent,
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                modifier = Modifier.testTag("home_clear_recent_docs")
            ) {
                Text("Temizle", style = MaterialTheme.typography.labelSmall)
            }
        }

        // Featured Fast-Resume Card for latest opened document
        val topCategory = DocumentCategory.fromKey(topRecent.document.categoryKey).label
        Surface(
            onClick = { onOpenDocument(topRecent.document.id) },
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.28f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("home_recent_highlight_card_${topRecent.document.id}")
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                val cover = topRecent.coverPath
                if (cover != null && File(cover).exists()) {
                    AsyncImage(
                        model = File(cover),
                        contentDescription = topRecent.document.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(width = 44.dp, height = 56.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(MaterialTheme.colorScheme.surfaceContainerLow)
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(width = 44.dp, height = 56.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Description,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Surface(
                            color = MaterialTheme.colorScheme.primary,
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text(
                                text = "Devam Et",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                        Text(
                            text = "$topCategory • ${topRecent.pages.size} syf",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                    }
                    Text(
                        text = topRecent.document.title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(
                    onClick = { onSharePdf(topRecent) },
                    modifier = Modifier.testTag("home_recent_highlight_share")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PictureAsPdf,
                        contentDescription = "PDF Paylaş",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }

        if (otherRecents.isNotEmpty()) {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.testTag("home_recent_docs_strip")
            ) {
                items(otherRecents, key = { "rec_${it.document.id}" }) { doc ->
                    val catLabel = DocumentCategory.fromKey(doc.document.categoryKey).label
                    Surface(
                        onClick = { onOpenDocument(doc.document.id) },
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier
                            .width(196.dp)
                            .testTag("home_recent_doc_card_${doc.document.id}")
                    ) {
                        Row(
                            modifier = Modifier.padding(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            val cover = doc.coverPath
                            if (cover != null && File(cover).exists()) {
                                AsyncImage(
                                    model = File(cover),
                                    contentDescription = doc.document.title,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(width = 36.dp, height = 46.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(MaterialTheme.colorScheme.surfaceContainerLow)
                                )
                            } else {
                                Box(
                                    modifier = Modifier
                                        .size(width = 36.dp, height = 46.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Description,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = doc.document.title,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "$catLabel • ${doc.pages.size} syf",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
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
private fun QuickToolTile(
    label: String,
    icon: ImageVector,
    tint: Color,
    isPrimary: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = 1.dp,
            color = if (isPrimary) MaterialTheme.colorScheme.primary.copy(alpha = 0.45f) else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .background(
                        if (isPrimary) MaterialTheme.colorScheme.primary else tint.copy(alpha = 0.14f),
                        RoundedCornerShape(11.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = if (isPrimary) MaterialTheme.colorScheme.onPrimary else tint,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(modifier = Modifier.height(5.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = if (isPrimary) FontWeight.Bold else FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun DocumentsCountHeader(count: Int, aiEnabled: Boolean) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = "$count Belge",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        if (aiEnabled) {
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
                shape = RoundedCornerShape(8.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(13.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "YZ Kenar Algılama Aktif",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }
        }
    }
}

@Composable
private fun DocumentGridCard(
    doc: DocumentWithPages,
    searchQuery: String = "",
    onClick: () -> Unit,
    onTogglePin: () -> Unit,
    onToggleFavorite: () -> Unit,
    onMoveToFolder: () -> Unit,
    onEditTags: () -> Unit,
    onSharePdf: () -> Unit,
    onDelete: () -> Unit
) {
    var menuExpanded by remember { mutableStateOf(false) }
    val category = DocumentCategory.fromKey(doc.document.categoryKey)
    val pageCount = doc.pages.size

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
            .testTag("doc_card_${doc.document.id}")
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(0.78f)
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
                        Icon(
                            Icons.Rounded.Description,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.outline,
                            modifier = Modifier.size(40.dp)
                        )
                    }
                }

                // Bottom subtle gradient for page badge legibility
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

                // Category badge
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

                if (doc.document.extractedText.isNotBlank()) {
                    Surface(
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.88f),
                        shape = RoundedCornerShape(6.dp),
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(8.dp)
                    ) {
                        Text(
                            text = "OCR",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }

                // Page count badge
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

                if (doc.document.isPinned || doc.document.isFavorite) {
                    Row(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(6.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (doc.document.isPinned) {
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.9f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.PushPin,
                                    contentDescription = "Sabitlenmiş",
                                    tint = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                        }
                        if (doc.document.isFavorite) {
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .background(Color.Black.copy(alpha = 0.45f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Star,
                                    contentDescription = "Favori",
                                    tint = FavoriteGold,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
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
                    Text(
                        text = doc.document.title,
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
                        onTogglePin = {
                            menuExpanded = false
                            onTogglePin()
                        },
                        onToggleFavorite = {
                            menuExpanded = false
                            onToggleFavorite()
                        },
                        onMoveToFolder = {
                            menuExpanded = false
                            onMoveToFolder()
                        },
                        onEditTags = {
                            menuExpanded = false
                            onEditTags()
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

            val ocrSnippet = buildOcrSearchSnippet(
                extractedText = doc.document.extractedText,
                query = searchQuery,
                highlightColor = MaterialTheme.colorScheme.onPrimaryContainer,
                highlightBg = MaterialTheme.colorScheme.primaryContainer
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

@Composable
private fun DocumentListCard(
    doc: DocumentWithPages,
    searchQuery: String = "",
    onClick: () -> Unit,
    onTogglePin: () -> Unit,
    onToggleFavorite: () -> Unit,
    onMoveToFolder: () -> Unit,
    onEditTags: () -> Unit,
    onSharePdf: () -> Unit,
    onDelete: () -> Unit
) {
    var menuExpanded by remember { mutableStateOf(false) }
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
                    Icon(Icons.Rounded.Description, contentDescription = null, tint = MaterialTheme.colorScheme.outline)
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = doc.document.title,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (doc.document.isPinned) {
                        Spacer(modifier = Modifier.width(6.dp))
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer,
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.PushPin,
                                    contentDescription = "Sabitlenmiş",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(12.dp)
                                )
                                Text(
                                    text = "Sabitli",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                        }
                    }
                    if (doc.document.isFavorite) {
                        Spacer(modifier = Modifier.width(4.dp))
                        Icon(
                            Icons.Rounded.Star,
                            contentDescription = "Favori",
                            tint = FavoriteGold,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                        shape = RoundedCornerShape(6.dp)
                    ) {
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
                        Surface(
                            color = MaterialTheme.colorScheme.tertiaryContainer,
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text(
                                text = "OCR",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onTertiaryContainer,
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                            )
                        }
                    }
                    if (doc.document.watermarkText.isNotBlank()) {
                        Surface(
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            shape = RoundedCornerShape(6.dp)
                        ) {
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
                val listSnippet = buildOcrSearchSnippet(
                    extractedText = doc.document.extractedText,
                    query = searchQuery,
                    highlightColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    highlightBg = MaterialTheme.colorScheme.primaryContainer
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
                    onTogglePin = {
                        menuExpanded = false
                        onTogglePin()
                    },
                    onToggleFavorite = {
                        menuExpanded = false
                        onToggleFavorite()
                    },
                    onMoveToFolder = {
                        menuExpanded = false
                        onMoveToFolder()
                    },
                    onEditTags = {
                        menuExpanded = false
                        onEditTags()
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

@Composable
private fun DocumentActionMenu(
    expanded: Boolean,
    isPinned: Boolean,
    isFavorite: Boolean,
    onDismiss: () -> Unit,
    onTogglePin: () -> Unit,
    onToggleFavorite: () -> Unit,
    onMoveToFolder: () -> Unit,
    onEditTags: () -> Unit,
    onSharePdf: () -> Unit,
    onDelete: () -> Unit
) {
    DropdownMenu(expanded = expanded, onDismissRequest = onDismiss) {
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
            leadingIcon = {
                Icon(
                    Icons.Rounded.DeleteOutline,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error
                )
            },
            text = { Text("Sil", color = MaterialTheme.colorScheme.error) },
            onClick = onDelete
        )
    }
}

@Composable
private fun HomeQuickFolderPickerDialog(
    docTitle: String,
    currentFolderId: Long?,
    folders: List<FolderEntity>,
    onCreateFolder: (String) -> Unit,
    onSelectFolder: (Long?) -> Unit,
    onDismiss: () -> Unit
) {
    var newFolderName by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Klasöre Taşı") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = docTitle,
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
                        value = newFolderName,
                        onValueChange = { newFolderName = it },
                        placeholder = { Text("Yeni klasör…") },
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("home_quick_folder_input")
                    )
                    IconButton(
                        onClick = {
                            val clean = newFolderName.trim()
                            if (clean.isNotEmpty()) {
                                onCreateFolder(clean)
                                newFolderName = ""
                            }
                        },
                        enabled = newFolderName.isNotBlank(),
                        modifier = Modifier.testTag("home_quick_folder_create_btn")
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = "Yeni klasör ekle", tint = MaterialTheme.colorScheme.primary)
                    }
                }
                HorizontalDivider()
                Surface(
                    onClick = { onSelectFolder(null) },
                    shape = RoundedCornerShape(10.dp),
                    color = if (currentFolderId == null) {
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                    } else {
                        MaterialTheme.colorScheme.surfaceContainer
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Folder, contentDescription = null)
                        Spacer(modifier = Modifier.width(10.dp))
                        Text("Ana Klasör (Klasörsüz)")
                    }
                }
                folders.forEach { folder ->
                    Surface(
                        onClick = { onSelectFolder(folder.id) },
                        shape = RoundedCornerShape(10.dp),
                        color = if (currentFolderId == folder.id) {
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                        } else {
                            MaterialTheme.colorScheme.surfaceContainer
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Folder, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(folder.name)
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Kapat") }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun HomeQuickTagsEditorDialog(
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
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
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
                        modifier = Modifier
                            .weight(1f)
                            .testTag("home_quick_tags_input")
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
                },
                modifier = Modifier.testTag("home_quick_tags_save_button")
            ) { Text("Kaydet") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("İptal") }
        }
    )
}

@Composable
private fun EmptyDocumentsState(
    isFiltered: Boolean,
    onStartScan: () -> Unit,
    onImportGallery: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 28.dp)
            .padding(bottom = 84.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        if (!isFiltered) {
            Image(
                painter = painterResource(id = R.drawable.img_empty_scans_1797661229955),
                contentDescription = "Boş belge listesi illüstrasyonu",
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(210.dp)
                    .clip(RoundedCornerShape(24.dp))
            )
            Spacer(modifier = Modifier.height(20.dp))
        } else {
            Icon(
                imageVector = Icons.Rounded.Search,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.outline,
                modifier = Modifier.size(64.dp)
            )
            Spacer(modifier = Modifier.height(14.dp))
        }

        Text(
            text = stringResource(if (isFiltered) R.string.no_results_title else R.string.empty_title),
            style = MaterialTheme.typography.headlineMedium,
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onBackground
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = stringResource(if (isFiltered) R.string.no_results_subtitle else R.string.empty_subtitle),
            style = MaterialTheme.typography.bodyMedium,
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        if (!isFiltered) {
            Spacer(modifier = Modifier.height(22.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Surface(
                    onClick = onImportGallery,
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.testTag("empty_gallery_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Rounded.PhotoLibrary,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Galeriden Seç",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }
    }
}

private fun formatDocDate(timestamp: Long): String {
    val formatter = SimpleDateFormat("dd MMM yyyy, HH:mm", Locale("tr", "TR"))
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

@Composable
private fun HomeDailyControlCard(
    reminderDocs: List<DocumentWithPages>,
    meetingRecords: List<SavedMeetingRecord>,
    pendingDocTaskCount: Int,
    onOpenControlCenter: () -> Unit,
    onOpenDocument: (Long) -> Unit,
    onOpenMeetingRecord: (SavedMeetingRecord) -> Unit,
    onToggleMeetingTask: (String, Int) -> Unit,
    onExportOpenTasksPdf: () -> Unit
) {
    val nowMs = remember { System.currentTimeMillis() }
    val endOfTodayMs = remember {
        Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 23)
            set(Calendar.MINUTE, 59)
            set(Calendar.SECOND, 59)
            set(Calendar.MILLISECOND, 999)
        }.timeInMillis
    }
    val trLocale = remember { Locale("tr", "TR") }
    val shortFmt = remember { SimpleDateFormat("d MMM", trLocale) }

    val urgentReminders = remember(reminderDocs, endOfTodayMs) {
        reminderDocs.filter { (it.document.reminderAt ?: Long.MAX_VALUE) <= endOfTodayMs }
    }
    val openMeetingEntries = remember(meetingRecords) {
        buildList {
            meetingRecords.forEach { rec ->
                rec.result.actionItems.forEachIndexed { idx, action ->
                    if (idx !in rec.completedActionIndices) {
                        add(Triple(rec, idx, action))
                    }
                }
            }
        }
    }

    val teal = Color(0xFF0F766E)
    val violet = Color(0xFF6D28D9)
    val amber = Color(0xFFD97706)
    val primary = MaterialTheme.colorScheme.primary

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, teal.copy(alpha = 0.28f)),
        shadowElevation = 1.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("home_daily_control_card")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(teal.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.EventAvailable,
                            contentDescription = null,
                            tint = teal,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                    Column {
                        Text(
                            text = "Bugün Yapılacaklar & Kritik Tarihler",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (urgentReminders.isEmpty() && openMeetingEntries.isEmpty() && pendingDocTaskCount == 0) {
                                "Her şey yolunda • Acil bekleyen madde yok"
                            } else {
                                "${urgentReminders.size} kritik tarih • ${openMeetingEntries.size} toplantı görevi • $pendingDocTaskCount belge görevi"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Spacer(modifier = Modifier.width(6.dp))
                Surface(
                    onClick = onOpenControlCenter,
                    shape = RoundedCornerShape(999.dp),
                    color = primary.copy(alpha = 0.12f),
                    modifier = Modifier.testTag("home_open_control_center_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "Kontrol",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = primary
                        )
                        Icon(
                            Icons.AutoMirrored.Rounded.ArrowForward,
                            contentDescription = "Kontrol Merkezini Aç",
                            tint = primary,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            }

            // Compact count pills row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                HomeControlMiniStat(
                    label = "Kritik Tarih",
                    count = urgentReminders.size,
                    tint = amber,
                    onClick = onOpenControlCenter,
                    modifier = Modifier.weight(1f)
                )
                HomeControlMiniStat(
                    label = "Toplantı",
                    count = openMeetingEntries.size,
                    tint = violet,
                    onClick = onOpenControlCenter,
                    modifier = Modifier.weight(1f)
                )
                HomeControlMiniStat(
                    label = "Belge Görevi",
                    count = pendingDocTaskCount,
                    tint = teal,
                    onClick = onOpenControlCenter,
                    modifier = Modifier.weight(1f)
                )
            }

            // Top urgent reminder preview (up to 2)
            urgentReminders.take(2).forEach { docWithPages ->
                val at = docWithPages.document.reminderAt ?: nowMs
                val overdue = at < nowMs
                Surface(
                    onClick = { onOpenDocument(docWithPages.document.id) },
                    shape = RoundedCornerShape(12.dp),
                    color = (if (overdue) MaterialTheme.colorScheme.error else amber).copy(alpha = 0.08f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            Icons.Rounded.NotificationsActive,
                            contentDescription = null,
                            tint = if (overdue) MaterialTheme.colorScheme.error else amber,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = docWithPages.document.title.ifBlank { "Belge" },
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = if (overdue) "Gecikti • ${shortFmt.format(Date(at))}" else "Bugün",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (overdue) MaterialTheme.colorScheme.error else amber
                        )
                    }
                }
            }

            // Top open meeting task preview (up to 2)
            openMeetingEntries.take(2).forEach { (rec, idx, action) ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = violet.copy(alpha = 0.06f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOpenMeetingRecord(rec) }
                ) {
                    Row(
                        modifier = Modifier.padding(start = 2.dp, end = 10.dp, top = 2.dp, bottom = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = false,
                            onCheckedChange = { onToggleMeetingTask(rec.id, idx) }
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = action.task,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = buildString {
                                    append(rec.title.ifBlank { "Toplantı" }.take(24))
                                    if (action.dueDate.isNotBlank()) append(" • ${action.dueDate}")
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            if (openMeetingEntries.isNotEmpty()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    Surface(
                        onClick = onExportOpenTasksPdf,
                        shape = RoundedCornerShape(999.dp),
                        color = teal.copy(alpha = 0.12f),
                        modifier = Modifier.testTag("home_export_open_meeting_tasks_pdf")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                Icons.Rounded.PictureAsPdf,
                                contentDescription = null,
                                tint = teal,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = "Açık Görevler PDF",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = teal
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HomeControlMiniStat(
    label: String,
    count: Int,
    tint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = tint.copy(alpha = 0.08f),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 7.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = count.toString(),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.ExtraBold,
                color = tint
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun HomeUsageProfileStrip(
    usageProfile: String,
    onChangeProfile: (String) -> Unit,
    onOpenInventory: () -> Unit,
    onOpenContactsDirectory: () -> Unit,
    onOpenTemplateLibrary: () -> Unit,
    onOpenArchiveStats: () -> Unit,
    onOpenQuizStudio: () -> Unit,
    onOpenCatalogPdf: () -> Unit,
    onOpenReceiptReport: () -> Unit,
    onOpenReminders: () -> Unit
) {
    val profiles = listOf(
        "BUSINESS" to "İş",
        "STUDENT" to "Öğrenci",
        "PERSONAL" to "Kişisel"
    )
    val shortcuts = remember(usageProfile) {
        when (usageProfile) {
            "STUDENT" -> listOf(
                Triple("Quiz Stüdyo", Icons.Rounded.School, onOpenQuizStudio),
                Triple("Şablonlar", Icons.Rounded.Gavel, onOpenTemplateLibrary),
                Triple("Katalog PDF", Icons.Rounded.MenuBook, onOpenCatalogPdf),
                Triple("İstatistik", Icons.Rounded.BarChart, onOpenArchiveStats)
            )
            "PERSONAL" -> listOf(
                Triple("Envanter", Icons.Rounded.Inventory2, onOpenInventory),
                Triple("Hatırlatıcı", Icons.Rounded.EventAvailable, onOpenReminders),
                Triple("Şablonlar", Icons.Rounded.Gavel, onOpenTemplateLibrary),
                Triple("Harcama", Icons.Rounded.ReceiptLong, onOpenReceiptReport)
            )
            else -> listOf(
                Triple("Kartvizit", Icons.Rounded.ContactPhone, onOpenContactsDirectory),
                Triple("Envanter", Icons.Rounded.Inventory2, onOpenInventory),
                Triple("Şablonlar", Icons.Rounded.Gavel, onOpenTemplateLibrary),
                Triple("Katalog PDF", Icons.Rounded.MenuBook, onOpenCatalogPdf)
            )
        }
    }

    Column(
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("home_usage_profile_strip")
    ) {
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(profiles, key = { it.first }) { (key, label) ->
                FilterChip(
                    selected = usageProfile == key,
                    onClick = { onChangeProfile(key) },
                    label = { Text(label) },
                    modifier = Modifier.testTag("home_profile_chip_${key.lowercase()}")
                )
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            shortcuts.forEach { (label, icon, action) ->
                Surface(
                    onClick = action,
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("home_profile_shortcut_${label.lowercase().replace(" ", "_")}")
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 10.dp)
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = label,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

private fun resolveHomeRecentToolMeta(toolId: String): Pair<String, ImageVector> = when (toolId) {
    "archive_assistant" -> "Arşiv Asistanı" to Icons.Rounded.AutoAwesome
    "receipts" -> "Harcama Raporu" to Icons.Rounded.ReceiptLong
    "cloud_archive" -> "Bulut Arşivi" to Icons.Rounded.CloudDone
    "backup" -> "Yedekle" to Icons.Rounded.CloudSync
    "vault" -> "Gizli Kasa" to Icons.Rounded.Lock
    "hygiene" -> "Depo Temizliği" to Icons.Rounded.ContentCopy
    "reminders" -> "Hatırlatıcılar" to Icons.Rounded.NotificationsActive
    "expiry" -> "Son Kullanma" to Icons.Rounded.EventAvailable
    "control_center" -> "Kontrol Merkezi" to Icons.Rounded.Checklist
    "archive_stats" -> "İstatistikler" to Icons.Rounded.BarChart
    "inventory" -> "Envanter" to Icons.Rounded.Inventory2
    "contacts_directory" -> "Kartvizit Rehberi" to Icons.Rounded.ContactPhone
    "template_library" -> "Dilekçeler" to Icons.Rounded.Description
    "signatures" -> "İmzalar" to Icons.Rounded.Draw
    "smart_redact" -> "Sansürleme" to Icons.Rounded.PrivacyTip
    "contract" -> "Sözleşme Risk" to Icons.Rounded.Gavel
    "study" -> "Çalışma Kartları" to Icons.Rounded.School
    "meeting" -> "Toplantı Özeti" to Icons.Rounded.History
    "multi_doc_briefing" -> "Yönetici Brifingi" to Icons.Rounded.Description
    "pdf_merge" -> "PDF Birleştir" to Icons.Rounded.PictureAsPdf
    "pdf_split" -> "PDF Böl" to Icons.Rounded.PictureAsPdf
    "pdf_org" -> "PDF Düzenle" to Icons.Rounded.PictureAsPdf
    "zip_export" -> "ZIP Paketi" to Icons.Rounded.Folder
    else -> "Araç Aç" to Icons.Rounded.Apps
}

@Composable
private fun HomeBudgetAlertBanner(
    alert: MonthlyBudgetAlert,
    onOpenReceiptReport: () -> Unit
) {
    val numFmt = remember {
        NumberFormat.getNumberInstance(Locale("tr", "TR")).apply {
            minimumFractionDigits = 0
            maximumFractionDigits = 0
        }
    }
    val tint = if (alert.isExceeded) MaterialTheme.colorScheme.error else Color(0xFFD97706)
    Surface(
        onClick = onOpenReceiptReport,
        shape = RoundedCornerShape(14.dp),
        color = tint.copy(alpha = 0.10f),
        border = BorderStroke(1.dp, tint.copy(alpha = 0.36f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("home_budget_alert_banner")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.WarningAmber,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(22.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (alert.isExceeded) {
                        "Aylık Fiş Bütçesi Aşıldı (%${alert.percentUsed})"
                    } else {
                        "Aylık Bütçe Limitinin %${alert.percentUsed}'ine Ulaşıldı"
                    },
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = tint
                )
                Text(
                    text = "${numFmt.format(alert.monthlySpend)} / ${numFmt.format(alert.budgetLimit)} TL • Raporu aç",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                contentDescription = "Harcama raporuna git",
                tint = tint,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
private fun HomeDuplicateDocsBanner(
    groups: List<DuplicateDocumentGroup>,
    onReview: () -> Unit
) {
    val extraCount = remember(groups) { groups.sumOf { (it.documents.size - 1).coerceAtLeast(0) } }
    val tint = Color(0xFF0369A1)
    Surface(
        onClick = onReview,
        shape = RoundedCornerShape(14.dp),
        color = tint.copy(alpha = 0.09f),
        border = BorderStroke(1.dp, tint.copy(alpha = 0.30f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("home_duplicate_docs_banner")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.ContentCopy,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(20.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "${groups.size} Grupta Yinelenen Belge ($extraCount Kopya)",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = tint
                )
                Text(
                    text = "En yeniyi tutup kopyaları çöpe taşımak için inceleyin.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(
                text = "İncele",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = tint
            )
        }
    }
}

@Composable
private fun HomeSecurityCloudSummaryCard(
    lockedDocCount: Int,
    settings: AppSettings,
    firestoreSyncState: FirestoreSyncUiState,
    lastAnyBackupAtMs: Long,
    onOpenVault: () -> Unit,
    onOpenCloudArchive: () -> Unit,
    onTriggerCloudSync: () -> Unit,
    onOpenBackup: () -> Unit
) {
    val dateFmt = remember { SimpleDateFormat("d MMM HH:mm", Locale("tr", "TR")) }
    val securityColor = if (settings.appLockEnabled && settings.hasPinSet) Color(0xFF15803D) else Color(0xFF475569)
    val cloudColor = if (firestoreSyncState.isAuthenticated) Color(0xFF0284C7) else Color(0xFF64748B)

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("home_security_cloud_summary_card")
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
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Shield,
                        contentDescription = null,
                        tint = securityColor,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Güvenli Kasa & Bulut Özeti",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                }
                Text(
                    text = if (lastAnyBackupAtMs > 0L) "Son: ${dateFmt.format(Date(lastAnyBackupAtMs))}" else "Yedek yok",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    onClick = onOpenVault,
                    shape = RoundedCornerShape(12.dp),
                    color = securityColor.copy(alpha = 0.08f),
                    border = BorderStroke(1.dp, securityColor.copy(alpha = 0.22f)),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("home_summary_vault_tile")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = if (settings.appLockEnabled && settings.hasPinSet) Icons.Rounded.Lock else Icons.Rounded.LockOpen,
                            contentDescription = null,
                            tint = securityColor,
                            modifier = Modifier.size(16.dp)
                        )
                        Column {
                            Text(
                                text = "Gizli Kasa: $lockedDocCount",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = securityColor,
                                maxLines = 1
                            )
                            Text(
                                text = when {
                                    settings.appLockEnabled && settings.biometricUnlockEnabled -> "PIN + Biyometrik"
                                    settings.appLockEnabled && settings.hasPinSet -> "PIN Korumalı"
                                    else -> "Kilit Açık"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1
                            )
                        }
                    }
                }

                Surface(
                    onClick = {
                        if (firestoreSyncState.isAuthenticated && !firestoreSyncState.isSyncing) {
                            onOpenCloudArchive()
                        } else {
                            onOpenCloudArchive()
                        }
                    },
                    shape = RoundedCornerShape(12.dp),
                    color = cloudColor.copy(alpha = 0.08f),
                    border = BorderStroke(1.dp, cloudColor.copy(alpha = 0.22f)),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("home_summary_cloud_tile")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = if (firestoreSyncState.isAuthenticated) Icons.Rounded.CloudDone else Icons.Rounded.CloudOff,
                            contentDescription = null,
                            tint = cloudColor,
                            modifier = Modifier.size(16.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (firestoreSyncState.isSyncing) {
                                    "Eşitleniyor…"
                                } else if (firestoreSyncState.isAuthenticated) {
                                    "Bulut: ${firestoreSyncState.cloudDocuments.size}"
                                } else {
                                    "Bulut Bağlı Değil"
                                },
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = cloudColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (firestoreSyncState.isAuthenticated) "Senkronize arşiv" else "Giriş için aç",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1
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
                    onClick = onOpenBackup,
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("home_summary_backup_button")
                ) {
                    Text("Yedekleme", maxLines = 1, style = MaterialTheme.typography.labelMedium)
                }
                FilledTonalButton(
                    onClick = {
                        if (firestoreSyncState.isAuthenticated) onTriggerCloudSync()
                        else onOpenCloudArchive()
                    },
                    enabled = !firestoreSyncState.isSyncing,
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("home_summary_sync_button")
                ) {
                    Icon(Icons.Rounded.CloudSync, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (firestoreSyncState.isAuthenticated) "Buluta Eşitle" else "Buluta Bağlan",
                        maxLines = 1,
                        style = MaterialTheme.typography.labelMedium
                    )
                }
            }
        }
    }
}


