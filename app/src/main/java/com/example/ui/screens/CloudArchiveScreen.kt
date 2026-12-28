package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.CompareArrows
import androidx.compose.material.icons.automirrored.rounded.Label
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.automirrored.rounded.TextSnippet
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.CloudSync
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.DateRange
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SelectAll
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DateRangePicker
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.InputChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberDateRangePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.backup.CloudDocument
import com.example.backup.CloudSyncConflict
import com.example.backup.FirestoreSyncUiState
import com.example.backup.LocalSyncSnapshot
import com.example.backup.detectCloudSyncConflicts
import com.example.data.DocumentWithPages
import com.example.scanner.DocumentCategory
import com.example.ui.components.CloudConflictCompareDialog
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

private sealed interface CloudTagFilter {
    data object All : CloudTagFilter
    data class Tag(val keyLower: String, val label: String) : CloudTagFilter
    data object Untagged : CloudTagFilter
}

internal enum class CloudDateFilterPreset(val label: String) {
    ALL("Tümü"),
    TODAY("Bugün"),
    LAST_7_DAYS("Son 7 Gün"),
    LAST_30_DAYS("Son 30 Gün"),
    THIS_YEAR("Bu Yıl"),
    CUSTOM("Tarih Aralığı")
}

internal data class CloudDateRange(
    val startUtcMs: Long?,
    val endUtcMs: Long?
)

internal fun resolveCloudDocumentTimestamp(doc: CloudDocument): Long {
    val updated = doc.updatedAt?.toDate()?.time ?: 0L
    if (updated > 0L) return updated
    if (doc.clientUpdatedAt > 0L) return doc.clientUpdatedAt
    val created = doc.createdAt?.toDate()?.time ?: 0L
    if (created > 0L) return created
    return doc.clientCreatedAt
}

internal fun utcPickerMillisToLocalDayBoundary(
    utcMillis: Long,
    endOfDay: Boolean,
    timeZone: TimeZone = TimeZone.getDefault()
): Long {
    val utcCal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
        timeInMillis = utcMillis
    }
    val localCal = Calendar.getInstance(timeZone).apply {
        set(Calendar.YEAR, utcCal.get(Calendar.YEAR))
        set(Calendar.MONTH, utcCal.get(Calendar.MONTH))
        set(Calendar.DAY_OF_MONTH, utcCal.get(Calendar.DAY_OF_MONTH))
        if (endOfDay) {
            set(Calendar.HOUR_OF_DAY, 23)
            set(Calendar.MINUTE, 59)
            set(Calendar.SECOND, 59)
            set(Calendar.MILLISECOND, 999)
        } else {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
    }
    return localCal.timeInMillis
}

internal fun matchesCloudDateFilter(
    timestampMs: Long,
    preset: CloudDateFilterPreset,
    customRange: CloudDateRange? = null,
    nowMs: Long = System.currentTimeMillis(),
    timeZone: TimeZone = TimeZone.getDefault()
): Boolean {
    if (preset == CloudDateFilterPreset.ALL) return true
    if (timestampMs <= 0L) return false

    val endOfToday = Calendar.getInstance(timeZone).apply {
        timeInMillis = nowMs
        set(Calendar.HOUR_OF_DAY, 23)
        set(Calendar.MINUTE, 59)
        set(Calendar.SECOND, 59)
        set(Calendar.MILLISECOND, 999)
    }.timeInMillis

    return when (preset) {
        CloudDateFilterPreset.ALL -> true
        CloudDateFilterPreset.TODAY -> {
            val startOfToday = Calendar.getInstance(timeZone).apply {
                timeInMillis = nowMs
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }.timeInMillis
            timestampMs in startOfToday..endOfToday
        }
        CloudDateFilterPreset.LAST_7_DAYS -> {
            val start = Calendar.getInstance(timeZone).apply {
                timeInMillis = nowMs
                add(Calendar.DAY_OF_YEAR, -6)
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }.timeInMillis
            timestampMs in start..endOfToday
        }
        CloudDateFilterPreset.LAST_30_DAYS -> {
            val start = Calendar.getInstance(timeZone).apply {
                timeInMillis = nowMs
                add(Calendar.DAY_OF_YEAR, -29)
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }.timeInMillis
            timestampMs in start..endOfToday
        }
        CloudDateFilterPreset.THIS_YEAR -> {
            val startOfYear = Calendar.getInstance(timeZone).apply {
                timeInMillis = nowMs
                set(Calendar.MONTH, Calendar.JANUARY)
                set(Calendar.DAY_OF_MONTH, 1)
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }.timeInMillis
            val endOfYear = Calendar.getInstance(timeZone).apply {
                timeInMillis = nowMs
                set(Calendar.MONTH, Calendar.DECEMBER)
                set(Calendar.DAY_OF_MONTH, 31)
                set(Calendar.HOUR_OF_DAY, 23)
                set(Calendar.MINUTE, 59)
                set(Calendar.SECOND, 59)
                set(Calendar.MILLISECOND, 999)
            }.timeInMillis
            timestampMs in startOfYear..endOfYear
        }
        CloudDateFilterPreset.CUSTOM -> {
            val startUtc = customRange?.startUtcMs ?: return true
            val endUtc = customRange.endUtcMs ?: startUtc
            val rangeStart = utcPickerMillisToLocalDayBoundary(minOf(startUtc, endUtc), endOfDay = false, timeZone = timeZone)
            val rangeEnd = utcPickerMillisToLocalDayBoundary(maxOf(startUtc, endUtc), endOfDay = true, timeZone = timeZone)
            timestampMs in rangeStart..rangeEnd
        }
    }
}

internal fun matchesCloudQuickSearch(
    doc: CloudDocument,
    query: String,
    folderName: String,
    formattedDate: String,
    locale: Locale = Locale.forLanguageTag("tr-TR")
): Boolean {
    val cleanQuery = query.trim().lowercase(locale)
    if (cleanQuery.isEmpty()) return true

    val tokens = cleanQuery.split(Regex("\\s+")).filter { it.isNotBlank() }
    val titleLower = doc.title.lowercase(locale)
    val ocrLower = doc.extractedText.lowercase(locale)
    val merchantLower = doc.receiptMerchant.lowercase(locale)
    val folderLower = folderName.lowercase(locale)
    val receiptDateLower = doc.receiptDate.lowercase(locale)
    val dateLower = formattedDate.lowercase(locale)
    val tagsLower = doc.tags.map { it.trim().lowercase(locale) }

    return tokens.all { token ->
        if (token.startsWith("#") && token.length > 1) {
            val tagNeedle = token.removePrefix("#")
            tagsLower.any { it.contains(tagNeedle) }
        } else {
            titleLower.contains(token) ||
                ocrLower.contains(token) ||
                merchantLower.contains(token) ||
                folderLower.contains(token) ||
                receiptDateLower.contains(token) ||
                dateLower.contains(token) ||
                tagsLower.any { it.contains(token) }
        }
    }
}

private data class CloudTagFacet(
    val keyLower: String,
    val label: String,
    val count: Int
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CloudArchiveScreen(
    firestoreSyncState: FirestoreSyncUiState,
    onAttemptSilentFirestoreSignIn: () -> Unit,
    onSignInFirestore: () -> Unit,
    onSignOutFirestore: () -> Unit,
    onSyncToFirestore: () -> Unit,
    onRestoreAllFromFirestore: () -> Unit,
    onRestoreSingleDocument: (String) -> Unit,
    onDeleteCloudDocument: (String) -> Unit,
    onUpdateCloudDocumentTags: (String, List<String>) -> Unit = { _, _ -> },
    onBatchUpdateCloudTags: (List<String>, List<String>, Boolean) -> Unit = { _, _, _ -> },
    onBatchRestoreCloudDocuments: (List<String>) -> Unit = {},
    onBatchDeleteCloudDocuments: (List<String>) -> Unit = {},
    localDocuments: List<DocumentWithPages> = emptyList(),
    localSyncMap: Map<Long, String> = emptyMap(),
    onPushLocalToCloud: (DocumentWithPages) -> Unit = {},
    onOpenQuickCommand: () -> Unit = {},
    onBack: () -> Unit
) {
    val localeTr = remember { Locale.forLanguageTag("tr-TR") }
    val dateFormatter = remember { SimpleDateFormat("dd MMM yyyy, HH:mm", localeTr) }
    val shortDateFormatter = remember { SimpleDateFormat("dd MMM", localeTr) }
    val searchableDateFormatter = remember { SimpleDateFormat("dd.MM.yyyy dd MMM yyyy", localeTr) }
    var searchQuery by remember { mutableStateOf("") }
    var selectedTagFilter by remember { mutableStateOf<CloudTagFilter>(CloudTagFilter.All) }
    var selectedDatePreset by remember { mutableStateOf(CloudDateFilterPreset.ALL) }
    var customDateRange by remember { mutableStateOf<CloudDateRange?>(null) }
    var showDateRangePicker by remember { mutableStateOf(false) }
    var onlyConflicts by remember { mutableStateOf(false) }
    var activeConflict by remember { mutableStateOf<CloudSyncConflict?>(null) }
    var previewDoc by remember { mutableStateOf<CloudDocument?>(null) }
    var pendingDeleteDoc by remember { mutableStateOf<CloudDocument?>(null) }
    var editingTagsDoc by remember { mutableStateOf<CloudDocument?>(null) }

    // Multi-select state
    var isSelectionMode by remember { mutableStateOf(false) }
    var selectedDocIds by remember { mutableStateOf(setOf<String>()) }
    var showBatchTagDialog by remember { mutableStateOf(false) }
    var showBatchDeleteConfirm by remember { mutableStateOf(false) }

    BackHandler {
        if (isSelectionMode) {
            isSelectionMode = false
            selectedDocIds = emptySet()
        } else {
            onBack()
        }
    }

    LaunchedEffect(Unit) {
        if (!firestoreSyncState.isAuthenticated) {
            onAttemptSilentFirestoreSignIn()
        }
    }

    val activeCloudDocs = remember(firestoreSyncState.cloudDocuments) {
        firestoreSyncState.cloudDocuments
            .filter { it.deletedAt == null }
            .sortedByDescending { doc ->
                doc.updatedAt?.toDate()?.time ?: doc.clientUpdatedAt
            }
    }

    // Drop any selected IDs that are no longer in active cloud docs
    LaunchedEffect(activeCloudDocs) {
        val validIds = activeCloudDocs.map { it.id }.toSet()
        val pruned = selectedDocIds.intersect(validIds)
        if (pruned.size != selectedDocIds.size) {
            selectedDocIds = pruned
            if (pruned.isEmpty()) isSelectionMode = false
        }
    }

    val folderNameBySyncId = remember(firestoreSyncState.cloudFolders) {
        firestoreSyncState.cloudFolders.associate { it.id to it.name }
    }

    val tagFacets = remember(activeCloudDocs, localeTr) {
        val counts = linkedMapOf<String, Pair<String, Int>>()
        activeCloudDocs.forEach { doc ->
            val seenInDoc = hashSetOf<String>()
            doc.tags.forEach { rawTag ->
                val clean = rawTag.trim()
                if (clean.isNotEmpty()) {
                    val keyLower = clean.lowercase(localeTr)
                    if (seenInDoc.add(keyLower)) {
                        val current = counts[keyLower]
                        counts[keyLower] = if (current == null) {
                            clean to 1
                        } else {
                            current.first to (current.second + 1)
                        }
                    }
                }
            }
        }
        counts.entries
            .map { (keyLower, pair) -> CloudTagFacet(keyLower, pair.first, pair.second) }
            .sortedWith(compareByDescending<CloudTagFacet> { it.count }.thenBy { it.label.lowercase(localeTr) })
    }

    val untaggedCount = remember(activeCloudDocs) {
        activeCloudDocs.count { doc -> doc.tags.none { it.isNotBlank() } }
    }

    val activeFilterKey = (selectedTagFilter as? CloudTagFilter.Tag)?.keyLower
    LaunchedEffect(tagFacets, untaggedCount, activeFilterKey) {
        if (selectedTagFilter is CloudTagFilter.Tag && tagFacets.none { it.keyLower == activeFilterKey }) {
            selectedTagFilter = CloudTagFilter.All
        } else if (selectedTagFilter is CloudTagFilter.Untagged && untaggedCount == 0) {
            selectedTagFilter = CloudTagFilter.All
        }
    }

    val docTimestamps = remember(activeCloudDocs) {
        activeCloudDocs.associate { it.id to resolveCloudDocumentTimestamp(it) }
    }

    val datePresetCounts = remember(activeCloudDocs, docTimestamps, customDateRange) {
        val nowMs = System.currentTimeMillis()
        CloudDateFilterPreset.entries.associateWith { preset ->
            activeCloudDocs.count { doc ->
                matchesCloudDateFilter(
                    timestampMs = docTimestamps[doc.id] ?: 0L,
                    preset = preset,
                    customRange = customDateRange,
                    nowMs = nowMs
                )
            }
        }
    }

    val localSnapshots = remember(localDocuments) {
        localDocuments.filter { it.document.deletedAt == null }.map { dwp ->
            LocalSyncSnapshot(
                localId = dwp.document.id,
                title = dwp.document.title,
                pageCount = dwp.pages.size,
                tags = dwp.document.tagList,
                extractedText = dwp.document.extractedText,
                createdAt = dwp.document.createdAt,
                updatedAt = dwp.document.updatedAt,
                isLocked = dwp.document.isLocked
            )
        }
    }

    val localById = remember(localDocuments) {
        localDocuments.associateBy { it.document.id }
    }

    val conflictsByCloudId = remember(activeCloudDocs, localSnapshots, localSyncMap) {
        detectCloudSyncConflicts(activeCloudDocs, localSnapshots, localSyncMap)
    }

    LaunchedEffect(conflictsByCloudId.size) {
        if (conflictsByCloudId.isEmpty() && onlyConflicts) onlyConflicts = false
        val currentConflictId = activeConflict?.cloudDoc?.id
        if (currentConflictId != null && currentConflictId !in conflictsByCloudId) {
            activeConflict = null
        }
    }

    val activeFilterCount = remember(selectedTagFilter, selectedDatePreset, searchQuery, onlyConflicts) {
        var count = 0
        if (selectedTagFilter != CloudTagFilter.All) count++
        if (selectedDatePreset != CloudDateFilterPreset.ALL) count++
        if (searchQuery.isNotBlank()) count++
        if (onlyConflicts) count++
        count
    }

    val customDateRangeLabel = remember(customDateRange, shortDateFormatter) {
        val start = customDateRange?.startUtcMs
        val end = customDateRange?.endUtcMs
        if (start == null) {
            CloudDateFilterPreset.CUSTOM.label
        } else {
            val s = shortDateFormatter.format(Date(utcPickerMillisToLocalDayBoundary(start, endOfDay = false)))
            if (end == null || end == start) s
            else {
                val e = shortDateFormatter.format(Date(utcPickerMillisToLocalDayBoundary(end, endOfDay = false)))
                "$s – $e"
            }
        }
    }

    val filteredDocs = remember(
        activeCloudDocs,
        selectedTagFilter,
        selectedDatePreset,
        customDateRange,
        searchQuery,
        onlyConflicts,
        conflictsByCloudId,
        folderNameBySyncId,
        docTimestamps,
        searchableDateFormatter,
        localeTr
    ) {
        val nowMs = System.currentTimeMillis()
        activeCloudDocs.filter { doc ->
            if (onlyConflicts && doc.id !in conflictsByCloudId) return@filter false

            val tagMatch = when (val filter = selectedTagFilter) {
                CloudTagFilter.All -> true
                CloudTagFilter.Untagged -> doc.tags.none { it.isNotBlank() }
                is CloudTagFilter.Tag -> doc.tags.any { it.trim().lowercase(localeTr) == filter.keyLower }
            }
            if (!tagMatch) return@filter false

            val timestamp = docTimestamps[doc.id] ?: 0L
            if (!matchesCloudDateFilter(timestamp, selectedDatePreset, customDateRange, nowMs)) {
                return@filter false
            }

            if (searchQuery.isBlank()) return@filter true

            val folderName = doc.folderSyncId?.let { folderNameBySyncId[it] }.orEmpty()
            val formattedDate = if (timestamp > 0L) searchableDateFormatter.format(Date(timestamp)) else ""
            matchesCloudQuickSearch(
                doc = doc,
                query = searchQuery,
                folderName = folderName,
                formattedDate = formattedDate,
                locale = localeTr
            )
        }
    }

    fun toggleDocSelection(docId: String) {
        selectedDocIds = if (docId in selectedDocIds) {
            selectedDocIds - docId
        } else {
            selectedDocIds + docId
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface),
                navigationIcon = {
                    if (isSelectionMode) {
                        IconButton(
                            onClick = {
                                isSelectionMode = false
                                selectedDocIds = emptySet()
                            },
                            modifier = Modifier.testTag("cloud_archive_exit_select_button")
                        ) {
                            Icon(Icons.Rounded.Close, contentDescription = "Seçimi iptal et")
                        }
                    } else {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier.testTag("cloud_archive_back_button")
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Geri")
                        }
                    }
                },
                title = {
                    Column {
                        Text(
                            text = if (isSelectionMode) {
                                "${selectedDocIds.size} belge seçili"
                            } else {
                                "Bulut Arşivi"
                            },
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (firestoreSyncState.isAuthenticated && !isSelectionMode) {
                            Text(
                                text = "${activeCloudDocs.size} senkronize belge",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                },
                actions = {
                    if (firestoreSyncState.isAuthenticated) {
                        if (isSelectionMode) {
                            val visibleIds = filteredDocs.map { it.id }.toSet()
                            val allVisibleSelected = visibleIds.isNotEmpty() && visibleIds.all { it in selectedDocIds }
                            IconButton(
                                onClick = {
                                    selectedDocIds = if (allVisibleSelected) {
                                        selectedDocIds - visibleIds
                                    } else {
                                        selectedDocIds + visibleIds
                                    }
                                },
                                enabled = filteredDocs.isNotEmpty(),
                                modifier = Modifier.testTag("cloud_archive_select_all_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.SelectAll,
                                    contentDescription = if (allVisibleSelected) "Seçimi temizle" else "Tümünü seç",
                                    tint = if (allVisibleSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        } else {
                            if (activeCloudDocs.isNotEmpty()) {
                                IconButton(
                                    onClick = { isSelectionMode = true },
                                    modifier = Modifier.testTag("cloud_archive_select_mode_button")
                                ) {
                                    Icon(Icons.Rounded.Checklist, contentDescription = "Çoklu seçim")
                                }
                            }
                            IconButton(
                                onClick = onSyncToFirestore,
                                enabled = !firestoreSyncState.isSyncing,
                                modifier = Modifier.testTag("cloud_archive_sync_button")
                            ) {
                                Icon(Icons.Rounded.CloudSync, contentDescription = "Buluta eşitle")
                            }
                        }
                    }
                    if (!isSelectionMode) {
                        IconButton(
                            onClick = onOpenQuickCommand,
                            modifier = Modifier.testTag("cloud_archive_quick_command_button")
                        ) {
                            Icon(Icons.Rounded.Bolt, contentDescription = "Hızlı komut ve arama")
                        }
                    }
                }
            )
        },
        bottomBar = {
            if (firestoreSyncState.isAuthenticated && isSelectionMode) {
                Surface(
                    tonalElevation = 6.dp,
                    shadowElevation = 8.dp,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .testTag("cloud_archive_batch_bar")
                ) {
                    val hasSelection = selectedDocIds.isNotEmpty()
                    val selectedUnlockedDocs = activeCloudDocs.filter { it.id in selectedDocIds && !it.locked }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Button(
                            onClick = { showBatchTagDialog = true },
                            enabled = hasSelection && !firestoreSyncState.isSyncing,
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("cloud_archive_batch_tag_button")
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.Label, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(5.dp))
                            Text("Etiketle", maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }

                        OutlinedButton(
                            onClick = {
                                val ids = selectedUnlockedDocs.map { it.id }
                                if (ids.isNotEmpty()) {
                                    onBatchRestoreCloudDocuments(ids)
                                    isSelectionMode = false
                                    selectedDocIds = emptySet()
                                }
                            },
                            enabled = selectedUnlockedDocs.isNotEmpty() && !firestoreSyncState.isSyncing,
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("cloud_archive_batch_restore_button")
                        ) {
                            Icon(Icons.Rounded.CloudDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(5.dp))
                            Text("İndir", maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }

                        OutlinedButton(
                            onClick = { showBatchDeleteConfirm = true },
                            enabled = hasSelection && !firestoreSyncState.isSyncing,
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("cloud_archive_batch_delete_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = null,
                                tint = if (hasSelection) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = "Sil",
                                color = if (hasSelection) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        if (!firestoreSyncState.isAuthenticated) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(56.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.CloudOff,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.size(28.dp)
                                )
                            }
                        }
                        Text(
                            text = "Firebase Firestore Bulut Arşivi",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                        if (!firestoreSyncState.isCloudAvailable) {
                            CloudArchiveBanner(
                                text = "Bulut arşivi bu APK sürümünde yapılandırılmamış. google-services.json ekli güncel sürümü yükleyerek bulut erişimini etkinleştirebilirsiniz.",
                                isError = true
                            )
                        } else {
                            Text(
                                text = "Bulutta senkronize edilen belgelerinizi görüntülemek, etiketlerini düzenlemek ve cihazınıza indirmek için Google hesabınızla giriş yapın.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.85f)
                            )
                        }
                        Button(
                            onClick = onSignInFirestore,
                            enabled = firestoreSyncState.isCloudAvailable &&
                                !firestoreSyncState.isSigningIn &&
                                !firestoreSyncState.isSyncing,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("cloud_archive_google_signin_button")
                        ) {
                            if (firestoreSyncState.isSigningIn) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    strokeWidth = 2.dp
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Google ile Giriş Yapılıyor…")
                            } else {
                                Icon(Icons.Rounded.AccountCircle, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    if (firestoreSyncState.isCloudAvailable) {
                                        "Google ile Giriş Yap"
                                    } else {
                                        "Bulut Yapılandırması Bekleniyor"
                                    }
                                )
                            }
                        }
                    }
                }

                if (!firestoreSyncState.errorMessage.isNullOrBlank()) {
                    CloudArchiveBanner(
                        text = firestoreSyncState.errorMessage,
                        isError = true
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (!isSelectionMode) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Surface(
                                        shape = CircleShape,
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(38.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.Rounded.CloudDone,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.onPrimary,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = firestoreSyncState.userEmail.ifBlank { "Google Hesabı Bağlı" },
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${activeCloudDocs.size} belge • ${tagFacets.size} etiket • ${firestoreSyncState.cloudFolders.size} klasör",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    TextButton(
                                        onClick = onSignOutFirestore,
                                        enabled = !firestoreSyncState.isSyncing,
                                        modifier = Modifier.testTag("cloud_archive_signout_button")
                                    ) {
                                        Text("Çıkış")
                                    }
                                }

                                val unsyncedLocalCount = remember(localDocuments, localSyncMap) {
                                    localDocuments.count {
                                        it.document.deletedAt == null && !localSyncMap.containsKey(it.document.id)
                                    }
                                }
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (unsyncedLocalCount > 0) {
                                        MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.65f)
                                    } else {
                                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("cloud_archive_local_sync_delta_pill")
                                ) {
                                    Text(
                                        text = if (unsyncedLocalCount > 0) {
                                            "Cihazda buluta henüz gönderilmemiş $unsyncedLocalCount belge bekliyor."
                                        } else {
                                            "Cihazdaki tüm aktif belgeler bulut arşiviyle eşit."
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (unsyncedLocalCount > 0) {
                                            MaterialTheme.colorScheme.onTertiaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.onPrimaryContainer
                                        },
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                    )
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Button(
                                        onClick = onSyncToFirestore,
                                        enabled = !firestoreSyncState.isSyncing,
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .testTag("cloud_archive_sync_now_button")
                                    ) {
                                        Icon(Icons.Rounded.CloudUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Buluta Eşitle")
                                    }
                                    OutlinedButton(
                                        onClick = onRestoreAllFromFirestore,
                                        enabled = !firestoreSyncState.isSyncing && activeCloudDocs.isNotEmpty(),
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .testTag("cloud_archive_restore_all_button")
                                    ) {
                                        Icon(Icons.Rounded.CloudDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Tümünü Al")
                                    }
                                }

                                if (firestoreSyncState.isSyncing) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = firestoreSyncState.syncStatusText.ifBlank { "Bulut işlemi sürüyor…" },
                                            style = MaterialTheme.typography.bodySmall
                                        )
                                    }
                                } else if (!firestoreSyncState.errorMessage.isNullOrBlank()) {
                                    CloudArchiveBanner(text = firestoreSyncState.errorMessage, isError = true)
                                } else if (firestoreSyncState.lastResultText.isNotBlank()) {
                                    CloudArchiveBanner(text = firestoreSyncState.lastResultText, isError = false)
                                }
                            }
                        }
                    }

                    if (conflictsByCloudId.isNotEmpty()) {
                        item {
                            val amber = MaterialTheme.colorScheme.tertiary
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = amber.copy(alpha = 0.12f),
                                border = BorderStroke(1.dp, amber.copy(alpha = 0.45f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("cloud_archive_conflict_banner")
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.WarningAmber,
                                            contentDescription = null,
                                            tint = amber,
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Text(
                                            text = "${conflictsByCloudId.size} belgede yerel/bulut farkı bulundu",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        FilterChip(
                                            selected = onlyConflicts,
                                            onClick = { onlyConflicts = !onlyConflicts },
                                            label = { Text("Sadece Farklılar") },
                                            modifier = Modifier.testTag("cloud_archive_only_conflicts_chip")
                                        )
                                        Spacer(modifier = Modifier.weight(1f))
                                        Button(
                                            onClick = {
                                                activeConflict = conflictsByCloudId.values.firstOrNull()
                                            },
                                            shape = RoundedCornerShape(10.dp),
                                            modifier = Modifier
                                                .height(48.dp)
                                                .testTag("cloud_archive_review_conflict_button")
                                        ) {
                                            Icon(Icons.AutoMirrored.Rounded.CompareArrows, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("Karşılaştır")
                                        }
                                    }
                                }
                            }
                        }
                    }
                } else if (firestoreSyncState.isSyncing) {
                    item {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(vertical = 4.dp)
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = firestoreSyncState.syncStatusText.ifBlank { "Bulut işlemi sürüyor…" },
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                }

                item {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("cloud_archive_filter_bar")
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedTextField(
                                value = searchQuery,
                                onValueChange = { searchQuery = it },
                                placeholder = {
                                    Text(
                                        text = "Başlık, #etiket, tarih veya OCR ara…",
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                                trailingIcon = {
                                    if (searchQuery.isNotEmpty()) {
                                        IconButton(
                                            onClick = { searchQuery = "" },
                                            modifier = Modifier.testTag("cloud_archive_clear_search_button")
                                        ) {
                                            Icon(Icons.Rounded.Close, contentDescription = "Aramayı temizle")
                                        }
                                    }
                                },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                                    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("cloud_archive_search_input")
                            )

                            if (activeCloudDocs.isNotEmpty()) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = "Tarih & Etiket Filtreleri",
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        if (activeFilterCount > 0) {
                                            Surface(
                                                shape = CircleShape,
                                                color = MaterialTheme.colorScheme.primaryContainer
                                            ) {
                                                Text(
                                                    text = "$activeFilterCount",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                                )
                                            }
                                        }
                                    }
                                    if (activeFilterCount > 0) {
                                        TextButton(
                                            onClick = {
                                                selectedTagFilter = CloudTagFilter.All
                                                selectedDatePreset = CloudDateFilterPreset.ALL
                                                customDateRange = null
                                                searchQuery = ""
                                                onlyConflicts = false
                                            },
                                            modifier = Modifier.testTag("cloud_archive_reset_filters_button")
                                        ) {
                                            Text("Filtreyi Sıfırla")
                                        }
                                    }
                                }

                                // Quick date filter chips + custom range picker
                                LazyRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("cloud_archive_date_filter_row")
                                ) {
                                    items(CloudDateFilterPreset.entries, key = { it.name }) { preset ->
                                        val isSelected = selectedDatePreset == preset
                                        val count = datePresetCounts[preset] ?: 0
                                        val labelText = when (preset) {
                                            CloudDateFilterPreset.CUSTOM ->
                                                if (isSelected && customDateRange != null) "$customDateRangeLabel ($count)"
                                                else preset.label
                                            else -> "${preset.label} ($count)"
                                        }
                                        FilterChip(
                                            selected = isSelected,
                                            onClick = {
                                                if (preset == CloudDateFilterPreset.CUSTOM) {
                                                    showDateRangePicker = true
                                                } else {
                                                    selectedDatePreset = if (isSelected) {
                                                        CloudDateFilterPreset.ALL
                                                    } else {
                                                        preset
                                                    }
                                                }
                                            },
                                            leadingIcon = {
                                                Icon(
                                                    imageVector = if (preset == CloudDateFilterPreset.CUSTOM) {
                                                        Icons.Rounded.DateRange
                                                    } else {
                                                        Icons.Rounded.CalendarMonth
                                                    },
                                                    contentDescription = null,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            },
                                            label = { Text(labelText, maxLines = 1) },
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer
                                            ),
                                            modifier = Modifier.testTag("cloud_archive_date_${preset.name.lowercase(Locale.US)}")
                                        )
                                    }
                                }

                                // Quick tag filter chips
                                LazyRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("cloud_archive_tag_filter_row")
                                ) {
                                    item(key = "tag_all") {
                                        FilterChip(
                                            selected = selectedTagFilter == CloudTagFilter.All,
                                            onClick = { selectedTagFilter = CloudTagFilter.All },
                                            label = { Text("Tümü (${activeCloudDocs.size})") },
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer
                                            ),
                                            modifier = Modifier.testTag("cloud_archive_tag_all")
                                        )
                                    }
                                    items(tagFacets, key = { it.keyLower }) { facet ->
                                        val isSelected = (selectedTagFilter as? CloudTagFilter.Tag)?.keyLower == facet.keyLower
                                        FilterChip(
                                            selected = isSelected,
                                            onClick = {
                                                selectedTagFilter = if (isSelected) {
                                                    CloudTagFilter.All
                                                } else {
                                                    CloudTagFilter.Tag(facet.keyLower, facet.label)
                                                }
                                            },
                                            leadingIcon = {
                                                Icon(
                                                    imageVector = Icons.AutoMirrored.Rounded.Label,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            },
                                            label = { Text("#${facet.label} (${facet.count})") },
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer
                                            ),
                                            modifier = Modifier.testTag("cloud_archive_tag_${facet.keyLower}")
                                        )
                                    }
                                    if (untaggedCount > 0) {
                                        item(key = "tag_untagged") {
                                            val isSelected = selectedTagFilter == CloudTagFilter.Untagged
                                            FilterChip(
                                                selected = isSelected,
                                                onClick = {
                                                    selectedTagFilter = if (isSelected) {
                                                        CloudTagFilter.All
                                                    } else {
                                                        CloudTagFilter.Untagged
                                                    }
                                                },
                                                label = { Text("Etiketsiz ($untaggedCount)") },
                                                colors = FilterChipDefaults.filterChipColors(
                                                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer
                                                ),
                                                modifier = Modifier.testTag("cloud_archive_tag_untagged")
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                if (firestoreSyncState.isCloudLoading && activeCloudDocs.isEmpty()) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(20.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.5.dp)
                                Spacer(modifier = Modifier.width(12.dp))
                                Text("Bulut arşivi yükleniyor…", style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }
                } else if (activeCloudDocs.isEmpty()) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("cloud_archive_empty_state")
                        ) {
                            Column(
                                modifier = Modifier.padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CloudUpload,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(36.dp)
                                )
                                Text(
                                    text = "Bulutta Henüz Belge Yok",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Cihazınızdaki taranmış belgeleri ve etiketleri Firestore bulutuna yüklemek için \"Buluta Eşitle\" butonuna dokunun.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                } else if (filteredDocs.isEmpty()) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("cloud_archive_no_matches_state")
                        ) {
                            Column(
                                modifier = Modifier.padding(22.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = "Seçilen filtreye uygun belge bulunamadı",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                OutlinedButton(
                                    onClick = {
                                        selectedTagFilter = CloudTagFilter.All
                                        selectedDatePreset = CloudDateFilterPreset.ALL
                                        customDateRange = null
                                        searchQuery = ""
                                        onlyConflicts = false
                                    },
                                    modifier = Modifier.testTag("cloud_archive_clear_filters_button")
                                ) {
                                    Text("Tüm Belgeleri Göster")
                                }
                            }
                        }
                    }
                } else {
                    item {
                        Text(
                            text = "${filteredDocs.size} belge listeleniyor" +
                                if (!isSelectionMode) " • Çoklu seçim için basılı tutun" else "",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    items(filteredDocs, key = { it.id }) { cloudDoc ->
                        val isSelected = cloudDoc.id in selectedDocIds
                        val conflict = conflictsByCloudId[cloudDoc.id]
                        CloudArchiveDocCard(
                            doc = cloudDoc,
                            folderName = cloudDoc.folderSyncId?.let { folderNameBySyncId[it] },
                            dateFormatter = dateFormatter,
                            activeTagKeyLower = (selectedTagFilter as? CloudTagFilter.Tag)?.keyLower,
                            conflict = conflict,
                            isBusy = firestoreSyncState.isSyncing,
                            isSelectionMode = isSelectionMode,
                            isSelected = isSelected,
                            onCardClick = {
                                if (isSelectionMode) {
                                    toggleDocSelection(cloudDoc.id)
                                } else {
                                    previewDoc = cloudDoc
                                }
                            },
                            onCardLongClick = {
                                if (!isSelectionMode) {
                                    isSelectionMode = true
                                    selectedDocIds = selectedDocIds + cloudDoc.id
                                } else {
                                    toggleDocSelection(cloudDoc.id)
                                }
                            },
                            onToggleSelected = { toggleDocSelection(cloudDoc.id) },
                            onTagClick = { tagLabel ->
                                val keyLower = tagLabel.trim().lowercase(localeTr)
                                val current = (selectedTagFilter as? CloudTagFilter.Tag)?.keyLower
                                selectedTagFilter = if (current == keyLower) {
                                    CloudTagFilter.All
                                } else {
                                    CloudTagFilter.Tag(keyLower, tagLabel.trim())
                                }
                            },
                            onEditTags = { editingTagsDoc = cloudDoc },
                            onPreviewOcr = { previewDoc = cloudDoc },
                            onCompareConflict = conflict?.let { c -> { activeConflict = c } },
                            onDownloadToDevice = { onRestoreSingleDocument(cloudDoc.id) },
                            onRequestDelete = { pendingDeleteDoc = cloudDoc }
                        )
                    }
                }
            }
        }
    }

    activeConflict?.let { conflict ->
        val localDoc = localById[conflict.localSnapshot.localId]
        CloudConflictCompareDialog(
            conflict = conflict,
            dateFormatter = dateFormatter,
            isBusy = firestoreSyncState.isSyncing,
            onDismiss = { activeConflict = null },
            onPushLocalToCloud = {
                if (localDoc != null) {
                    onPushLocalToCloud(localDoc)
                }
                activeConflict = null
            },
            onRestoreCloudToLocal = {
                onRestoreSingleDocument(conflict.cloudDoc.id)
                activeConflict = null
            }
        )
    }

    previewDoc?.let { doc ->
        val folderName = doc.folderSyncId?.let { folderNameBySyncId[it] }
        val categoryLabel = DocumentCategory.entries.firstOrNull {
            it.key.equals(doc.categoryKey, ignoreCase = true)
        }?.label ?: "Diğer"
        AlertDialog(
            onDismissRequest = { previewDoc = null },
            title = {
                Text(
                    text = doc.title.ifBlank { "Belge" },
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = buildString {
                            append("$categoryLabel • ${doc.pageCount} sayfa")
                            if (!folderName.isNullOrBlank()) append(" • $folderName")
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    if (doc.tags.isNotEmpty()) {
                        Text(
                            text = doc.tags.filter { it.isNotBlank() }.joinToString("  ") { "#${it.trim()}" },
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Text(
                        text = doc.extractedText.trim().ifBlank { "Bu belge için henüz OCR metni senkronize edilmemiş." },
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val targetId = doc.id
                        previewDoc = null
                        onRestoreSingleDocument(targetId)
                    },
                    enabled = !firestoreSyncState.isSyncing && !doc.locked
                ) {
                    Text("Cihaza İndir")
                }
            },
            dismissButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    TextButton(
                        onClick = {
                            previewDoc = null
                            editingTagsDoc = doc
                        }
                    ) {
                        Text("Etiketle")
                    }
                    TextButton(onClick = { previewDoc = null }) {
                        Text("Kapat")
                    }
                }
            }
        )
    }

    editingTagsDoc?.let { targetDoc ->
        CloudTagEditorDialog(
            title = "\"${targetDoc.title.ifBlank { "Belge" }}\" Etiketleri",
            initialTags = targetDoc.tags,
            suggestedTags = tagFacets.map { it.label },
            showReplaceToggle = false,
            onConfirm = { newTags, _ ->
                editingTagsDoc = null
                onUpdateCloudDocumentTags(targetDoc.id, newTags)
            },
            onDismiss = { editingTagsDoc = null }
        )
    }

    if (showBatchTagDialog && selectedDocIds.isNotEmpty()) {
        CloudTagEditorDialog(
            title = "Seçili ${selectedDocIds.size} Belgeyi Etiketle",
            initialTags = emptyList(),
            suggestedTags = tagFacets.map { it.label },
            showReplaceToggle = true,
            onConfirm = { newTags, replaceExisting ->
                val ids = selectedDocIds.toList()
                showBatchTagDialog = false
                isSelectionMode = false
                selectedDocIds = emptySet()
                onBatchUpdateCloudTags(ids, newTags, replaceExisting)
            },
            onDismiss = { showBatchTagDialog = false }
        )
    }

    pendingDeleteDoc?.let { targetDoc ->
        AlertDialog(
            onDismissRequest = { pendingDeleteDoc = null },
            title = { Text("Buluttan Kaldır?") },
            text = {
                Text("\"${targetDoc.title.ifBlank { "Belge" }}\" kaydı ve bulut sayfaları Firebase Firestore hesabınızdan silinecek. Cihazınızdaki kopya korunur.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val docId = targetDoc.id
                        pendingDeleteDoc = null
                        onDeleteCloudDocument(docId)
                    },
                    modifier = Modifier.testTag("cloud_archive_confirm_delete_button")
                ) {
                    Text("Sil", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteDoc = null }) {
                    Text("İptal")
                }
            }
        )
    }

    if (showBatchDeleteConfirm && selectedDocIds.isNotEmpty()) {
        AlertDialog(
            onDismissRequest = { showBatchDeleteConfirm = false },
            title = { Text("${selectedDocIds.size} Belgeyi Buluttan Sil?") },
            text = {
                Text("Seçili ${selectedDocIds.size} bulut belgesi ve sayfaları Firestore hesabınızdan kalıcı olarak kaldırılacak. Cihazdaki yerel kopyalar silinmez.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val ids = selectedDocIds.toList()
                        showBatchDeleteConfirm = false
                        isSelectionMode = false
                        selectedDocIds = emptySet()
                        onBatchDeleteCloudDocuments(ids)
                    },
                    modifier = Modifier.testTag("cloud_archive_confirm_batch_delete_button")
                ) {
                    Text("Tümünü Sil", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showBatchDeleteConfirm = false }) {
                    Text("İptal")
                }
            }
        )
    }

    if (showDateRangePicker) {
        val pickerState = rememberDateRangePickerState(
            initialSelectedStartDateMillis = customDateRange?.startUtcMs,
            initialSelectedEndDateMillis = customDateRange?.endUtcMs
        )
        DatePickerDialog(
            onDismissRequest = { showDateRangePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        val start = pickerState.selectedStartDateMillis
                        val end = pickerState.selectedEndDateMillis
                        if (start != null) {
                            customDateRange = CloudDateRange(start, end ?: start)
                            selectedDatePreset = CloudDateFilterPreset.CUSTOM
                        }
                        showDateRangePicker = false
                    },
                    enabled = pickerState.selectedStartDateMillis != null,
                    modifier = Modifier.testTag("cloud_archive_date_range_apply_button")
                ) {
                    Text("Uygula")
                }
            },
            dismissButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (customDateRange != null) {
                        TextButton(
                            onClick = {
                                customDateRange = null
                                if (selectedDatePreset == CloudDateFilterPreset.CUSTOM) {
                                    selectedDatePreset = CloudDateFilterPreset.ALL
                                }
                                showDateRangePicker = false
                            },
                            modifier = Modifier.testTag("cloud_archive_date_range_clear_button")
                        ) {
                            Text("Temizle")
                        }
                    }
                    TextButton(onClick = { showDateRangePicker = false }) {
                        Text("İptal")
                    }
                }
            }
        ) {
            DateRangePicker(
                state = pickerState,
                title = {
                    Text(
                        text = "Tarih Aralığı Seçin",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(start = 24.dp, end = 24.dp, top = 16.dp)
                    )
                },
                showModeToggle = false,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(420.dp)
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CloudTagEditorDialog(
    title: String,
    initialTags: List<String>,
    suggestedTags: List<String>,
    showReplaceToggle: Boolean,
    onConfirm: (List<String>, Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    var tags by remember(initialTags) {
        mutableStateOf(initialTags.map { it.trim() }.filter { it.isNotEmpty() }.distinct())
    }
    var newTagInput by remember { mutableStateOf("") }
    var replaceExisting by remember { mutableStateOf(false) }
    val localeTr = remember { Locale.forLanguageTag("tr-TR") }

    val availableSuggestions = remember(suggestedTags, tags, localeTr) {
        val currentLower = tags.map { it.lowercase(localeTr) }.toSet()
        suggestedTags.filter { it.lowercase(localeTr) !in currentLower }.take(10)
    }

    fun addCurrentInput() {
        val parts = newTagInput.split(",")
            .map { it.trim() }
            .filter { it.isNotEmpty() }
        if (parts.isNotEmpty()) {
            val currentLower = tags.map { it.lowercase(localeTr) }.toMutableSet()
            val added = parts.filter { currentLower.add(it.lowercase(localeTr)) }
            tags = (tags + added).take(20)
            newTagInput = ""
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = title,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = newTagInput,
                        onValueChange = { newTagInput = it },
                        label = { Text("Yeni etiket (ör. vergi, garanti)") },
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("cloud_tag_dialog_input")
                    )
                    IconButton(
                        onClick = { addCurrentInput() },
                        enabled = newTagInput.trim().isNotEmpty(),
                        modifier = Modifier.testTag("cloud_tag_dialog_add_button")
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = "Etiket ekle")
                    }
                }

                if (tags.isNotEmpty()) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        tags.forEach { tag ->
                            InputChip(
                                selected = true,
                                onClick = { tags = tags.filterNot { it == tag } },
                                label = { Text("#$tag") },
                                trailingIcon = {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = "$tag etiketini kaldır",
                                        modifier = Modifier.size(16.dp)
                                    )
                                },
                                colors = InputChipDefaults.inputChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer
                                )
                            )
                        }
                    }
                } else {
                    Text(
                        text = if (showReplaceToggle && !replaceExisting) {
                            "Eklemek istediğiniz etiketleri yazın veya aşağıdan seçin."
                        } else {
                            "Henüz etiket eklenmedi."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                if (availableSuggestions.isNotEmpty()) {
                    Text(
                        text = "Hızlı Etiket Önerileri",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        availableSuggestions.forEach { suggestion ->
                            SuggestionChip(
                                onClick = {
                                    if (tags.size < 20) {
                                        tags = tags + suggestion
                                    }
                                },
                                label = { Text("+ #$suggestion") }
                            )
                        }
                    }
                }

                if (showReplaceToggle) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Mevcut etiketlerin üzerine yaz",
                                style = MaterialTheme.typography.labelLarge
                            )
                            Text(
                                text = if (replaceExisting) {
                                    "Eski etiketler kaldırılıp yalnızca yukarıdakiler atanır."
                                } else {
                                    "Seçilen belgelerin mevcut etiketlerine eklenir."
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = replaceExisting,
                            onCheckedChange = { replaceExisting = it },
                            modifier = Modifier.testTag("cloud_batch_tag_replace_switch")
                        )
                    }
                }
            }
        },
        confirmButton = {
            val pendingClean = newTagInput.split(",").map { it.trim() }.filter { it.isNotEmpty() }
            val effectiveTags = (tags + pendingClean).distinct().take(20)
            Button(
                onClick = { onConfirm(effectiveTags, replaceExisting) },
                enabled = if (showReplaceToggle && !replaceExisting) effectiveTags.isNotEmpty() else true,
                modifier = Modifier.testTag("cloud_tag_dialog_save_button")
            ) {
                Text("Kaydet")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("İptal")
            }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalFoundationApi::class)
@Composable
private fun CloudArchiveDocCard(
    doc: CloudDocument,
    folderName: String?,
    dateFormatter: SimpleDateFormat,
    activeTagKeyLower: String?,
    conflict: CloudSyncConflict?,
    isBusy: Boolean,
    isSelectionMode: Boolean,
    isSelected: Boolean,
    onCardClick: () -> Unit,
    onCardLongClick: () -> Unit,
    onToggleSelected: () -> Unit,
    onTagClick: (String) -> Unit,
    onEditTags: () -> Unit,
    onPreviewOcr: () -> Unit,
    onCompareConflict: (() -> Unit)?,
    onDownloadToDevice: () -> Unit,
    onRequestDelete: () -> Unit
) {
    val categoryLabel = remember(doc.categoryKey) {
        DocumentCategory.entries.firstOrNull {
            it.key.equals(doc.categoryKey, ignoreCase = true)
        }?.label ?: "Diğer"
    }
    val updatedMs = doc.updatedAt?.toDate()?.time ?: doc.clientUpdatedAt.takeIf { it > 0L }
    val dateText = remember(updatedMs) { updatedMs?.let { dateFormatter.format(Date(it)) } ?: "" }
    val cleanTags = remember(doc.tags) { doc.tags.map { it.trim() }.filter { it.isNotEmpty() } }
    val localeTr = remember { Locale.forLanguageTag("tr-TR") }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = if (isSelected) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.28f)
        } else {
            MaterialTheme.colorScheme.surface
        },
        border = BorderStroke(
            width = if (isSelected) 1.5.dp else 1.dp,
            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .combinedClickable(
                onClick = onCardClick,
                onLongClick = onCardLongClick
            )
            .testTag("cloud_archive_doc_card_${doc.id}")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (isSelectionMode) {
                    Checkbox(
                        checked = isSelected,
                        onCheckedChange = { onToggleSelected() },
                        modifier = Modifier.testTag("cloud_archive_checkbox_${doc.id}")
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = doc.title.ifBlank { "Belge" },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = buildString {
                            append("$categoryLabel • ${doc.pageCount} sayfa")
                            if (dateText.isNotBlank()) append(" • $dateText")
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (conflict != null) {
                    val amber = MaterialTheme.colorScheme.tertiary
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = amber.copy(alpha = 0.14f),
                        modifier = Modifier.testTag("cloud_archive_conflict_badge_${doc.id}")
                    ) {
                        Text(
                            text = "Farklı",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = amber,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
                if (doc.pinned) {
                    Icon(
                        imageVector = Icons.Rounded.PushPin,
                        contentDescription = "Sabitlenmiş",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                }
                if (doc.favorite) {
                    Icon(
                        imageVector = Icons.Rounded.Star,
                        contentDescription = "Favori",
                        tint = MaterialTheme.colorScheme.tertiary,
                        modifier = Modifier.size(18.dp)
                    )
                }
                if (doc.locked) {
                    Icon(
                        imageVector = Icons.Rounded.Lock,
                        contentDescription = "Kilitli kasa belgesi",
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            if (!folderName.isNullOrBlank() || doc.receiptMerchant.isNotBlank() || doc.receiptTotal.isNotBlank()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (!folderName.isNullOrBlank()) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Folder,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = folderName,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                    if (doc.receiptMerchant.isNotBlank() || doc.receiptTotal.isNotBlank()) {
                        val receiptSummary = listOf(doc.receiptMerchant, doc.receiptTotal)
                            .filter { it.isNotBlank() }
                            .joinToString(" • ")
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.65f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ReceiptLong,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onTertiaryContainer,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = receiptSummary,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onTertiaryContainer
                                )
                            }
                        }
                    }
                }
            }

            if (doc.extractedText.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(onClick = onPreviewOcr)
                        .testTag("cloud_archive_ocr_preview_${doc.id}")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.TextSnippet,
                            contentDescription = "OCR metnini önizle",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = doc.extractedText.trim(),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                cleanTags.forEach { tag ->
                    val isTagActive = activeTagKeyLower == tag.lowercase(localeTr)
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = if (isTagActive) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.secondaryContainer
                        },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(999.dp))
                            .clickable { onTagClick(tag) }
                            .testTag("cloud_archive_card_tag_${doc.id}_$tag")
                    ) {
                        Text(
                            text = "#$tag",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (isTagActive) FontWeight.Bold else FontWeight.Medium,
                            color = if (isTagActive) {
                                MaterialTheme.colorScheme.onPrimary
                            } else {
                                MaterialTheme.colorScheme.onSecondaryContainer
                            },
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }
                if (!isSelectionMode) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(999.dp))
                            .clickable(enabled = !isBusy, onClick = onEditTags)
                            .testTag("cloud_archive_edit_tags_chip_${doc.id}")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Edit,
                                contentDescription = "Bulut etiketlerini düzenle",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = if (cleanTags.isEmpty()) "Etiket Ekle" else "Düzenle",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }

            if (!isSelectionMode) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (onCompareConflict != null) {
                            Button(
                                onClick = onCompareConflict,
                                enabled = !isBusy,
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("cloud_archive_compare_${doc.id}")
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.CompareArrows, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Karşılaştır")
                            }
                        } else {
                            OutlinedButton(
                                onClick = onDownloadToDevice,
                                enabled = !isBusy && !doc.locked,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("cloud_archive_download_doc_${doc.id}")
                            ) {
                                Icon(Icons.Rounded.CloudDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(if (doc.locked) "Kasa Gizli" else "Cihaza İndir")
                            }
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = onEditTags,
                            enabled = !isBusy,
                            modifier = Modifier.testTag("cloud_archive_edit_tags_${doc.id}")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Label,
                                contentDescription = "Etiketleri düzenle",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                        IconButton(
                            onClick = onRequestDelete,
                            enabled = !isBusy,
                            modifier = Modifier.testTag("cloud_archive_delete_doc_${doc.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = "Buluttan sil",
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CloudArchiveBanner(text: String, isError: Boolean) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = if (isError) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.surface,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = if (isError) Icons.Rounded.ErrorOutline else Icons.Rounded.CheckCircle,
                contentDescription = null,
                tint = if (isError) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = text,
                style = MaterialTheme.typography.bodySmall,
                color = if (isError) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onSurface
            )
        }
    }
}
