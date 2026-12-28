package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CenterFocusStrong
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.CloudSync
import androidx.compose.material.icons.rounded.Collections
import androidx.compose.material.icons.rounded.ContactPhone
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.DocumentScanner
import androidx.compose.material.icons.rounded.Draw
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EventAvailable
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.HourglassTop
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.PrivacyTip
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.Today
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.UnfoldLess
import androidx.compose.material.icons.rounded.UnfoldMore
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.backup.FirestoreSyncUiState
import com.example.data.AppSettings
import com.example.data.DocumentWithPages
import com.example.data.SavedFilterPreset
import com.example.scanner.CaptureMode
import com.example.scanner.DateFilter
import com.example.scanner.DocumentCategory
import com.example.scanner.DocumentWorkflowStatus
import com.example.scanner.DuplicateDocumentGroup
import com.example.scanner.MonthlyBudgetAlert
import com.example.scanner.SavedMeetingRecord
import com.example.scanner.ScanWorkflowPreset
import com.example.ui.components.HomeBatchOcrBanner
import com.example.ui.components.HomeContinueDocumentCard
import com.example.ui.components.HomeScanActivitySummaryCard
import com.example.ui.components.HomeStaleBackupBanner
import com.example.ui.components.HomeWorkflowStatusFilterRow
import com.example.ui.components.SavedFilterPresetsRow
import com.example.ui.components.ScanActivitySummary
import com.example.viewmodel.OcrIndexUiState
import java.io.File
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

enum class HomeWorkspaceFocusFilter(val label: String) {
    PINNED_ONLY("Sabitlenenler"),
    REMINDERS_ONLY("Hatırlatmalı"),
    RECEIPTS_ONLY("Fiş / Fatura")
}

fun filterHomeDocumentsForWorkspace(
    documents: List<DocumentWithPages>,
    workflowStatusFilter: DocumentWorkflowStatus?,
    allStatuses: Map<Long, DocumentWorkflowStatus>,
    extraQuickFilter: HomeWorkspaceFocusFilter?,
    focusPinnedAndRecentOnly: Boolean,
    recentDocIds: List<Long>,
    searchQuery: String = ""
): List<DocumentWithPages> {
    val recentIdSet = recentDocIds.toSet()
    return documents.filter { docWithPages ->
        val doc = docWithPages.document
        if (workflowStatusFilter != null) {
            val status = allStatuses[doc.id] ?: DocumentWorkflowStatus.NONE
            if (status != workflowStatusFilter) return@filter false
        }
        when (extraQuickFilter) {
            HomeWorkspaceFocusFilter.PINNED_ONLY -> if (!doc.isPinned) return@filter false
            HomeWorkspaceFocusFilter.REMINDERS_ONLY -> if (doc.reminderAt == null) return@filter false
            HomeWorkspaceFocusFilter.RECEIPTS_ONLY -> {
                val isInvoice = DocumentCategory.fromKey(doc.categoryKey) == DocumentCategory.INVOICE ||
                    doc.receiptTotal.isNotBlank()
                if (!isInvoice) return@filter false
            }
            null -> Unit
        }
        if (focusPinnedAndRecentOnly && searchQuery.isBlank() && workflowStatusFilter == null && extraQuickFilter == null) {
            if (!doc.isPinned && doc.id !in recentIdSet) return@filter false
        }
        true
    }
}

@Composable
internal fun HomeWorkspaceModeBar(
    isFocusMode: Boolean,
    isDashboardCollapsed: Boolean,
    focusMatchCount: Int,
    totalDocCount: Int,
    pendingTaskCount: Int,
    onToggleFocusMode: () -> Unit,
    onToggleDashboardCollapsed: () -> Unit
) {
    LazyRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("home_workspace_mode_bar")
    ) {
        item {
            FilterChip(
                selected = isFocusMode,
                onClick = onToggleFocusMode,
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Rounded.CenterFocusStrong,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                },
                label = {
                    Text(
                        text = if (isFocusMode) {
                            "Odak Modu ($focusMatchCount)"
                        } else {
                            "Odak: Sabitlenen & Son ($focusMatchCount)"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (isFocusMode) FontWeight.Bold else FontWeight.Medium
                    )
                },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                ),
                modifier = Modifier.testTag("home_focus_mode_chip")
            )
        }
        item {
            FilterChip(
                selected = isDashboardCollapsed || isFocusMode,
                onClick = onToggleDashboardCollapsed,
                leadingIcon = {
                    Icon(
                        imageVector = if (isDashboardCollapsed || isFocusMode) {
                            Icons.Rounded.UnfoldMore
                        } else {
                            Icons.Rounded.UnfoldLess
                        },
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                },
                label = {
                    Text(
                        text = when {
                            isFocusMode -> "Kartlar Gizli (Odak)"
                            isDashboardCollapsed -> "Pano Kapalı ($totalDocCount belge • $pendingTaskCount görev)"
                            else -> "Panoyu Daralt"
                        },
                        style = MaterialTheme.typography.labelSmall
                    )
                },
                modifier = Modifier.testTag("home_collapse_dashboard_chip")
            )
        }
    }
}

@Composable
internal fun HomeCollapsedWorkspaceBanner(
    isFocusMode: Boolean,
    totalDocCount: Int,
    pendingTaskCount: Int,
    reminderCount: Int,
    onExpandDashboard: () -> Unit,
    onExitFocusMode: () -> Unit
) {
    Surface(
        onClick = if (isFocusMode) onExitFocusMode else onExpandDashboard,
        shape = RoundedCornerShape(14.dp),
        color = if (isFocusMode) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
        } else {
            MaterialTheme.colorScheme.surfaceContainerLow
        },
        border = BorderStroke(
            1.dp,
            if (isFocusMode) {
                MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
            } else {
                MaterialTheme.colorScheme.outlineVariant
            }
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("home_collapsed_workspace_banner")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = if (isFocusMode) Icons.Rounded.CenterFocusStrong else Icons.Rounded.UnfoldMore,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (isFocusMode) {
                        "Odak Modu: Yalnızca Sabitlenenler ve Sonlar"
                    } else {
                        "Çalışma Alanı Daraltıldı • $totalDocCount belge"
                    },
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = if (isFocusMode) {
                        "Tüm arşiv ve panolar için dokun"
                    } else {
                        "$pendingTaskCount görev • $reminderCount vade — Genişletmek için dokun"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = if (isFocusMode) "Tümü" else "Genişlet",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}

internal fun LazyGridScope.homeDashboardHeaderItems(
    useGridSpan: Boolean,
    isSearchVisible: Boolean,
    isFocusMode: Boolean,
    isDashboardCollapsed: Boolean,
    focusMatchCount: Int,
    sourceDocsCount: Int,
    totalPageCount: Int,
    ocrIndexedCount: Int,
    invoiceCount: Int,
    monthlySpendTotal: Double,
    pendingTaskCount: Int,
    pendingStatusCount: Int,
    upcomingReminders: List<DocumentWithPages>,
    meetingRecords: List<SavedMeetingRecord>,
    usageProfile: String,
    showWorkspaceDetails: Boolean,
    onToggleWorkspaceDetails: () -> Unit,
    recentDocs: List<DocumentWithPages>,
    continueDoc: DocumentWithPages?,
    allStatuses: Map<Long, DocumentWorkflowStatus>,
    workflowStatusCounts: Map<DocumentWorkflowStatus, Int>,
    selectedWorkflowStatusFilter: DocumentWorkflowStatus?,
    onSelectWorkflowStatusFilter: (DocumentWorkflowStatus?) -> Unit,
    activitySummary: ScanActivitySummary,
    reminderNowMs: Long,
    showBatchOcrBanner: Boolean,
    missingOcrCount: Int,
    ocrIndexState: OcrIndexUiState,
    showStaleBackupBanner: Boolean,
    lastAnyBackupAtMs: Long,
    monthlyBudgetAlert: MonthlyBudgetAlert?,
    duplicateGroups: List<DuplicateDocumentGroup>,
    lockedDocCount: Int,
    settings: AppSettings,
    firestoreSyncState: FirestoreSyncUiState,
    searchQuery: String,
    selectedCategory: DocumentCategory,
    dateFilter: DateFilter,
    favoritesOnly: Boolean,
    selectedTag: String?,
    searchOcrOnly: Boolean,
    extraQuickFilter: HomeWorkspaceFocusFilter?,
    activeFilterCount: Int,
    workflowPresets: List<ScanWorkflowPreset>,
    recentToolIds: List<String>,
    onToggleFocusMode: () -> Unit,
    onToggleDashboardCollapsed: () -> Unit,
    onExitFocusMode: () -> Unit,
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
    onManagePresets: () -> Unit,
    onOpenToolById: (String) -> Unit,
    onClearRecentTools: () -> Unit,
    onOpenDocument: (Long) -> Unit,
    onSharePdf: (DocumentWithPages) -> Unit,
    onIndexMissingOcr: () -> Unit,
    onCancelIndexMissingOcr: () -> Unit,
    onOpenBackup: () -> Unit,
    onDismissStaleBackupReminder: () -> Unit,
    onOpenReceiptReport: () -> Unit,
    onReviewDuplicates: () -> Unit,
    onOpenArchiveAssistant: () -> Unit,
    onOpenControlCenter: () -> Unit,
    onOpenTasks: () -> Unit,
    onOpenPendingDocs: () -> Unit,
    onOpenReminders: () -> Unit,
    onOpenSmartRedaction: () -> Unit,
    onOpenMeetingRecord: (SavedMeetingRecord) -> Unit,
    onToggleMeetingTask: (String, Int) -> Unit,
    onExportOpenTasksPdf: () -> Unit,
    onOpenInventory: () -> Unit,
    onOpenContactsDirectory: () -> Unit,
    onOpenTemplateLibrary: () -> Unit,
    onOpenArchiveStats: () -> Unit,
    onOpenQuizStudio: () -> Unit,
    onOpenCatalogPdf: () -> Unit,
    onOpenVault: () -> Unit,
    onOpenCloudArchive: () -> Unit,
    onTriggerCloudSync: () -> Unit,
    onClearRecentDocs: () -> Unit,
    onApplySavedFilterPreset: (SavedFilterPreset) -> Unit,
    onDeleteSavedFilterPreset: (SavedFilterPreset) -> Unit,
    onRequestSaveFilterPreset: () -> Unit,
    onCategorySelect: (DocumentCategory) -> Unit,
    onToggleFavorites: () -> Unit,
    onToggleToday: () -> Unit,
    onToggleLast7Days: () -> Unit,
    onToggleOcrOnly: () -> Unit,
    onSelectExtraQuickFilter: (HomeWorkspaceFocusFilter?) -> Unit,
    onSelectRecentSearch: (String) -> Unit,
    onResetAllFilters: () -> Unit
) {
    val spanBlock: (androidx.compose.foundation.lazy.grid.LazyGridItemSpanScope.() -> GridItemSpan)? =
        if (useGridSpan) {
            { GridItemSpan(maxLineSpan) }
        } else null

    item(key = "home_fast_dock", span = spanBlock) {
        HomeFastAccessDock(
            usageProfile = usageProfile,
            presets = workflowPresets,
            recentToolIds = recentToolIds,
            onOpenToolById = onOpenToolById,
            onClearRecentTools = onClearRecentTools,
            onScanSingle = onScanSingle,
            onScanBatch = onScanBatch,
            onImportGallery = onImportGallery,
            onImportPdf = onImportPdf,
            onScanId = onScanId,
            onScanOcr = onScanOcr,
            onOpenSignatures = onOpenSignatures,
            onOpenAllTools = onOpenAllTools,
            onChangeProfile = onChangeProfile,
            onRunPreset = onRunPreset,
            onAddPreset = onAddPreset,
            onManagePresets = onManagePresets
        )
    }

    item(key = "home_workspace_modes", span = spanBlock) {
        HomeWorkspaceModeBar(
            isFocusMode = isFocusMode,
            isDashboardCollapsed = isDashboardCollapsed,
            focusMatchCount = focusMatchCount,
            totalDocCount = sourceDocsCount,
            pendingTaskCount = pendingTaskCount,
            onToggleFocusMode = onToggleFocusMode,
            onToggleDashboardCollapsed = onToggleDashboardCollapsed
        )
    }

    if (isFocusMode || isDashboardCollapsed) {
        if (!isSearchVisible && sourceDocsCount > 0) {
            item(key = "home_collapsed_banner", span = spanBlock) {
                HomeCollapsedWorkspaceBanner(
                    isFocusMode = isFocusMode,
                    totalDocCount = sourceDocsCount,
                    pendingTaskCount = pendingTaskCount,
                    reminderCount = upcomingReminders.size,
                    onExpandDashboard = onToggleDashboardCollapsed,
                    onExitFocusMode = onExitFocusMode
                )
            }
        }
    } else {
        if (!isSearchVisible && sourceDocsCount > 0) {
            item(key = "home_activity_summary", span = spanBlock) {
                HomeScanActivitySummaryCard(
                    summary = activitySummary,
                    pendingFilterActive = selectedWorkflowStatusFilter == DocumentWorkflowStatus.PENDING,
                    onTapPendingFilter = {
                        onSelectWorkflowStatusFilter(
                            if (selectedWorkflowStatusFilter == DocumentWorkflowStatus.PENDING) null else DocumentWorkflowStatus.PENDING
                        )
                    },
                    onTapStats = onOpenArchiveStats
                )
            }
        }
        if (!isSearchVisible && selectedWorkflowStatusFilter == null && continueDoc != null) {
            item(key = "home_continue_doc", span = spanBlock) {
                HomeContinueDocumentCard(
                    doc = continueDoc,
                    status = allStatuses[continueDoc.document.id] ?: DocumentWorkflowStatus.NONE,
                    nowMs = reminderNowMs,
                    onOpen = { onOpenDocument(continueDoc.document.id) },
                    onSharePdf = { onSharePdf(continueDoc) }
                )
            }
        }
        if (showBatchOcrBanner) {
            item(key = "home_batch_ocr_banner", span = spanBlock) {
                HomeBatchOcrBanner(
                    missingOcrCount = missingOcrCount,
                    ocrIndexState = ocrIndexState,
                    onStartBatchOcr = onIndexMissingOcr,
                    onCancelBatchOcr = onCancelIndexMissingOcr
                )
            }
        }
        if (showStaleBackupBanner) {
            item(key = "home_stale_backup_banner", span = spanBlock) {
                HomeStaleBackupBanner(
                    lastBackupAtMs = lastAnyBackupAtMs,
                    nowMs = reminderNowMs,
                    onOpenBackup = onOpenBackup,
                    onDismiss = onDismissStaleBackupReminder
                )
            }
        }
        if (monthlyBudgetAlert != null) {
            item(key = "home_budget_banner", span = spanBlock) {
                HomeBudgetAlertBanner(alert = monthlyBudgetAlert, onOpenReceiptReport = onOpenReceiptReport)
            }
        }
        if (duplicateGroups.isNotEmpty()) {
            item(key = "home_duplicate_banner", span = spanBlock) {
                HomeDuplicateDocsBanner(groups = duplicateGroups, onReview = onReviewDuplicates)
            }
        }
        item(key = "home_workspace_strip", span = spanBlock) {
            HomeCompactWorkspaceStrip(
                totalDocCount = sourceDocsCount,
                totalPageCount = totalPageCount,
                ocrIndexedCount = ocrIndexedCount,
                invoiceCount = invoiceCount,
                monthlySpendTotal = monthlySpendTotal,
                pendingTaskCount = pendingTaskCount,
                pendingStatusCount = pendingStatusCount,
                reminderDocs = upcomingReminders,
                meetingRecords = meetingRecords,
                usageProfile = usageProfile,
                expanded = showWorkspaceDetails,
                onToggleExpanded = onToggleWorkspaceDetails,
                onOpenArchiveAssistant = onOpenArchiveAssistant,
                onOpenControlCenter = onOpenControlCenter,
                onOpenTasks = onOpenTasks,
                onOpenPendingDocs = onOpenPendingDocs,
                onOpenReminders = onOpenReminders,
                onOpenReceiptReport = onOpenReceiptReport,
                onOpenSmartRedaction = onOpenSmartRedaction,
                onOpenDocument = onOpenDocument,
                onOpenMeetingRecord = onOpenMeetingRecord,
                onToggleMeetingTask = onToggleMeetingTask,
                onExportOpenTasksPdf = onExportOpenTasksPdf,
                onChangeProfile = onChangeProfile,
                onOpenInventory = onOpenInventory,
                onOpenContactsDirectory = onOpenContactsDirectory,
                onOpenTemplateLibrary = onOpenTemplateLibrary,
                onOpenArchiveStats = onOpenArchiveStats,
                onOpenQuizStudio = onOpenQuizStudio,
                onOpenCatalogPdf = onOpenCatalogPdf
            )
        }
        item(key = "home_security_cloud_card", span = spanBlock) {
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
            item(key = "home_recent_docs_strip", span = spanBlock) {
                HomeRecentDocsStrip(
                    recentDocs = recentDocs,
                    onOpenDocument = onOpenDocument,
                    onSharePdf = onSharePdf,
                    onClearRecent = onClearRecentDocs
                )
            }
        }
    }

    if (!isSearchVisible && settings.savedFilterPresets.isNotEmpty()) {
        item(key = "home_saved_filter_presets", span = spanBlock) {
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
                onRequestSavePreset = onRequestSaveFilterPreset,
                testTagPrefix = "home_grid_saved_filters"
            )
        }
    }

    item(key = "home_category_chips", span = spanBlock) {
        LazyRow(
            contentPadding = PaddingValues(vertical = 2.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(DocumentCategory.entries) { category ->
                val isSelected = category == selectedCategory
                FilterChip(
                    selected = isSelected,
                    onClick = { onCategorySelect(category) },
                    label = { Text(text = category.label, style = MaterialTheme.typography.labelMedium) },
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

    item(key = "home_quick_filters", span = spanBlock) {
        HomeQuickFiltersStrip(
            favoritesOnly = favoritesOnly,
            dateFilter = dateFilter,
            searchOcrOnly = searchOcrOnly,
            extraQuickFilter = extraQuickFilter,
            hasActiveFilters = activeFilterCount > 0 ||
                selectedCategory != DocumentCategory.ALL ||
                searchOcrOnly ||
                searchQuery.isNotBlank() ||
                extraQuickFilter != null ||
                selectedWorkflowStatusFilter != null,
            recentSearchQueries = if (!isSearchVisible) settings.recentSearchQueries.take(4) else emptyList(),
            onToggleFavorites = onToggleFavorites,
            onToggleToday = onToggleToday,
            onToggleLast7Days = onToggleLast7Days,
            onToggleOcrOnly = onToggleOcrOnly,
            onSelectExtraQuickFilter = onSelectExtraQuickFilter,
            onSelectRecentSearch = onSelectRecentSearch,
            onResetAll = onResetAllFilters
        )
    }

    item(key = "home_workflow_status_row", span = spanBlock) {
        HomeWorkflowStatusFilterRow(
            selectedStatus = selectedWorkflowStatusFilter,
            statusCounts = workflowStatusCounts,
            onSelectStatus = onSelectWorkflowStatusFilter
        )
    }
}

internal fun LazyListScope.homeDashboardListHeaderItems(
    isSearchVisible: Boolean,
    isFocusMode: Boolean,
    isDashboardCollapsed: Boolean,
    focusMatchCount: Int,
    sourceDocsCount: Int,
    totalPageCount: Int,
    ocrIndexedCount: Int,
    invoiceCount: Int,
    monthlySpendTotal: Double,
    pendingTaskCount: Int,
    pendingStatusCount: Int,
    upcomingReminders: List<DocumentWithPages>,
    meetingRecords: List<SavedMeetingRecord>,
    usageProfile: String,
    showWorkspaceDetails: Boolean,
    onToggleWorkspaceDetails: () -> Unit,
    recentDocs: List<DocumentWithPages>,
    continueDoc: DocumentWithPages?,
    allStatuses: Map<Long, DocumentWorkflowStatus>,
    workflowStatusCounts: Map<DocumentWorkflowStatus, Int>,
    selectedWorkflowStatusFilter: DocumentWorkflowStatus?,
    onSelectWorkflowStatusFilter: (DocumentWorkflowStatus?) -> Unit,
    activitySummary: ScanActivitySummary,
    reminderNowMs: Long,
    showBatchOcrBanner: Boolean,
    missingOcrCount: Int,
    ocrIndexState: OcrIndexUiState,
    showStaleBackupBanner: Boolean,
    lastAnyBackupAtMs: Long,
    monthlyBudgetAlert: MonthlyBudgetAlert?,
    duplicateGroups: List<DuplicateDocumentGroup>,
    lockedDocCount: Int,
    settings: AppSettings,
    firestoreSyncState: FirestoreSyncUiState,
    searchQuery: String,
    selectedCategory: DocumentCategory,
    dateFilter: DateFilter,
    favoritesOnly: Boolean,
    selectedTag: String?,
    searchOcrOnly: Boolean,
    extraQuickFilter: HomeWorkspaceFocusFilter?,
    activeFilterCount: Int,
    workflowPresets: List<ScanWorkflowPreset>,
    recentToolIds: List<String>,
    onToggleFocusMode: () -> Unit,
    onToggleDashboardCollapsed: () -> Unit,
    onExitFocusMode: () -> Unit,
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
    onManagePresets: () -> Unit,
    onOpenToolById: (String) -> Unit,
    onClearRecentTools: () -> Unit,
    onOpenDocument: (Long) -> Unit,
    onSharePdf: (DocumentWithPages) -> Unit,
    onIndexMissingOcr: () -> Unit,
    onCancelIndexMissingOcr: () -> Unit,
    onOpenBackup: () -> Unit,
    onDismissStaleBackupReminder: () -> Unit,
    onOpenReceiptReport: () -> Unit,
    onReviewDuplicates: () -> Unit,
    onOpenArchiveAssistant: () -> Unit,
    onOpenControlCenter: () -> Unit,
    onOpenTasks: () -> Unit,
    onOpenPendingDocs: () -> Unit,
    onOpenReminders: () -> Unit,
    onOpenSmartRedaction: () -> Unit,
    onOpenMeetingRecord: (SavedMeetingRecord) -> Unit,
    onToggleMeetingTask: (String, Int) -> Unit,
    onExportOpenTasksPdf: () -> Unit,
    onOpenInventory: () -> Unit,
    onOpenContactsDirectory: () -> Unit,
    onOpenTemplateLibrary: () -> Unit,
    onOpenArchiveStats: () -> Unit,
    onOpenQuizStudio: () -> Unit,
    onOpenCatalogPdf: () -> Unit,
    onOpenVault: () -> Unit,
    onOpenCloudArchive: () -> Unit,
    onTriggerCloudSync: () -> Unit,
    onClearRecentDocs: () -> Unit,
    onApplySavedFilterPreset: (SavedFilterPreset) -> Unit,
    onDeleteSavedFilterPreset: (SavedFilterPreset) -> Unit,
    onRequestSaveFilterPreset: () -> Unit,
    onCategorySelect: (DocumentCategory) -> Unit,
    onToggleFavorites: () -> Unit,
    onToggleToday: () -> Unit,
    onToggleLast7Days: () -> Unit,
    onToggleOcrOnly: () -> Unit,
    onSelectExtraQuickFilter: (HomeWorkspaceFocusFilter?) -> Unit,
    onSelectRecentSearch: (String) -> Unit,
    onResetAllFilters: () -> Unit
) {
    item(key = "home_list_fast_dock") {
        HomeFastAccessDock(
            usageProfile = usageProfile,
            presets = workflowPresets,
            recentToolIds = recentToolIds,
            onOpenToolById = onOpenToolById,
            onClearRecentTools = onClearRecentTools,
            onScanSingle = onScanSingle,
            onScanBatch = onScanBatch,
            onImportGallery = onImportGallery,
            onImportPdf = onImportPdf,
            onScanId = onScanId,
            onScanOcr = onScanOcr,
            onOpenSignatures = onOpenSignatures,
            onOpenAllTools = onOpenAllTools,
            onChangeProfile = onChangeProfile,
            onRunPreset = onRunPreset,
            onAddPreset = onAddPreset,
            onManagePresets = onManagePresets
        )
    }

    item(key = "home_list_workspace_modes") {
        HomeWorkspaceModeBar(
            isFocusMode = isFocusMode,
            isDashboardCollapsed = isDashboardCollapsed,
            focusMatchCount = focusMatchCount,
            totalDocCount = sourceDocsCount,
            pendingTaskCount = pendingTaskCount,
            onToggleFocusMode = onToggleFocusMode,
            onToggleDashboardCollapsed = onToggleDashboardCollapsed
        )
    }

    if (isFocusMode || isDashboardCollapsed) {
        if (!isSearchVisible && sourceDocsCount > 0) {
            item(key = "home_list_collapsed_banner") {
                HomeCollapsedWorkspaceBanner(
                    isFocusMode = isFocusMode,
                    totalDocCount = sourceDocsCount,
                    pendingTaskCount = pendingTaskCount,
                    reminderCount = upcomingReminders.size,
                    onExpandDashboard = onToggleDashboardCollapsed,
                    onExitFocusMode = onExitFocusMode
                )
            }
        }
    } else {
        if (!isSearchVisible && sourceDocsCount > 0) {
            item(key = "home_list_activity_summary") {
                HomeScanActivitySummaryCard(
                    summary = activitySummary,
                    pendingFilterActive = selectedWorkflowStatusFilter == DocumentWorkflowStatus.PENDING,
                    onTapPendingFilter = {
                        onSelectWorkflowStatusFilter(
                            if (selectedWorkflowStatusFilter == DocumentWorkflowStatus.PENDING) null else DocumentWorkflowStatus.PENDING
                        )
                    },
                    onTapStats = onOpenArchiveStats
                )
            }
        }
        if (!isSearchVisible && selectedWorkflowStatusFilter == null && continueDoc != null) {
            item(key = "home_list_continue_doc") {
                HomeContinueDocumentCard(
                    doc = continueDoc,
                    status = allStatuses[continueDoc.document.id] ?: DocumentWorkflowStatus.NONE,
                    nowMs = reminderNowMs,
                    onOpen = { onOpenDocument(continueDoc.document.id) },
                    onSharePdf = { onSharePdf(continueDoc) }
                )
            }
        }
        if (showBatchOcrBanner) {
            item(key = "home_list_batch_ocr_banner") {
                HomeBatchOcrBanner(
                    missingOcrCount = missingOcrCount,
                    ocrIndexState = ocrIndexState,
                    onStartBatchOcr = onIndexMissingOcr,
                    onCancelBatchOcr = onCancelIndexMissingOcr
                )
            }
        }
        if (showStaleBackupBanner) {
            item(key = "home_list_stale_backup_banner") {
                HomeStaleBackupBanner(
                    lastBackupAtMs = lastAnyBackupAtMs,
                    nowMs = reminderNowMs,
                    onOpenBackup = onOpenBackup,
                    onDismiss = onDismissStaleBackupReminder
                )
            }
        }
        if (monthlyBudgetAlert != null) {
            item(key = "home_list_budget_banner") {
                HomeBudgetAlertBanner(alert = monthlyBudgetAlert, onOpenReceiptReport = onOpenReceiptReport)
            }
        }
        if (duplicateGroups.isNotEmpty()) {
            item(key = "home_list_duplicate_banner") {
                HomeDuplicateDocsBanner(groups = duplicateGroups, onReview = onReviewDuplicates)
            }
        }
        item(key = "home_list_workspace_strip") {
            HomeCompactWorkspaceStrip(
                totalDocCount = sourceDocsCount,
                totalPageCount = totalPageCount,
                ocrIndexedCount = ocrIndexedCount,
                invoiceCount = invoiceCount,
                monthlySpendTotal = monthlySpendTotal,
                pendingTaskCount = pendingTaskCount,
                pendingStatusCount = pendingStatusCount,
                reminderDocs = upcomingReminders,
                meetingRecords = meetingRecords,
                usageProfile = usageProfile,
                expanded = showWorkspaceDetails,
                onToggleExpanded = onToggleWorkspaceDetails,
                onOpenArchiveAssistant = onOpenArchiveAssistant,
                onOpenControlCenter = onOpenControlCenter,
                onOpenTasks = onOpenTasks,
                onOpenPendingDocs = onOpenPendingDocs,
                onOpenReminders = onOpenReminders,
                onOpenReceiptReport = onOpenReceiptReport,
                onOpenSmartRedaction = onOpenSmartRedaction,
                onOpenDocument = onOpenDocument,
                onOpenMeetingRecord = onOpenMeetingRecord,
                onToggleMeetingTask = onToggleMeetingTask,
                onExportOpenTasksPdf = onExportOpenTasksPdf,
                onChangeProfile = onChangeProfile,
                onOpenInventory = onOpenInventory,
                onOpenContactsDirectory = onOpenContactsDirectory,
                onOpenTemplateLibrary = onOpenTemplateLibrary,
                onOpenArchiveStats = onOpenArchiveStats,
                onOpenQuizStudio = onOpenQuizStudio,
                onOpenCatalogPdf = onOpenCatalogPdf
            )
        }
        item(key = "home_list_security_cloud") {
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
            item(key = "home_list_recent_docs") {
                HomeRecentDocsStrip(
                    recentDocs = recentDocs,
                    onOpenDocument = onOpenDocument,
                    onSharePdf = onSharePdf,
                    onClearRecent = onClearRecentDocs
                )
            }
        }
    }

    if (!isSearchVisible && settings.savedFilterPresets.isNotEmpty()) {
        item(key = "home_list_saved_presets") {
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
                onRequestSavePreset = onRequestSaveFilterPreset,
                testTagPrefix = "home_list_saved_filters"
            )
        }
    }

    item(key = "home_list_category_chips") {
        LazyRow(
            contentPadding = PaddingValues(vertical = 2.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(DocumentCategory.entries) { category ->
                val isSelected = category == selectedCategory
                FilterChip(
                    selected = isSelected,
                    onClick = { onCategorySelect(category) },
                    label = { Text(text = category.label, style = MaterialTheme.typography.labelMedium) },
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

    item(key = "home_list_quick_filters") {
        HomeQuickFiltersStrip(
            favoritesOnly = favoritesOnly,
            dateFilter = dateFilter,
            searchOcrOnly = searchOcrOnly,
            extraQuickFilter = extraQuickFilter,
            hasActiveFilters = activeFilterCount > 0 ||
                selectedCategory != DocumentCategory.ALL ||
                searchOcrOnly ||
                searchQuery.isNotBlank() ||
                extraQuickFilter != null ||
                selectedWorkflowStatusFilter != null,
            recentSearchQueries = if (!isSearchVisible) settings.recentSearchQueries.take(4) else emptyList(),
            onToggleFavorites = onToggleFavorites,
            onToggleToday = onToggleToday,
            onToggleLast7Days = onToggleLast7Days,
            onToggleOcrOnly = onToggleOcrOnly,
            onSelectExtraQuickFilter = onSelectExtraQuickFilter,
            onSelectRecentSearch = onSelectRecentSearch,
            onResetAll = onResetAllFilters
        )
    }

    item(key = "home_list_workflow_status") {
        HomeWorkflowStatusFilterRow(
            selectedStatus = selectedWorkflowStatusFilter,
            statusCounts = workflowStatusCounts,
            onSelectStatus = onSelectWorkflowStatusFilter
        )
    }
}

@Composable
internal fun HomeFastAccessDock(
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
                    leadingIcon = { Icon(Icons.Rounded.Badge, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    modifier = Modifier.testTag("quick_id_button")
                )
            }
            item {
                AssistChip(
                    onClick = onScanOcr,
                    label = { Text("OCR", style = MaterialTheme.typography.labelMedium) },
                    leadingIcon = { Icon(Icons.Rounded.TextFields, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    modifier = Modifier.testTag("quick_ocr_button")
                )
            }
            item {
                AssistChip(
                    onClick = onOpenSignatures,
                    label = { Text("İmza", style = MaterialTheme.typography.labelMedium) },
                    leadingIcon = { Icon(Icons.Rounded.Draw, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    modifier = Modifier.testTag("quick_sign_button")
                )
            }
            item {
                Box {
                    AssistChip(
                        onClick = { profileMenuExpanded = true },
                        label = { Text("Profil: $profileLabel", style = MaterialTheme.typography.labelMedium) },
                        leadingIcon = { Icon(Icons.Rounded.Tune, contentDescription = null, modifier = Modifier.size(16.dp)) },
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
                    label = { Text(text = preset.name, style = MaterialTheme.typography.labelMedium, maxLines = 1) },
                    leadingIcon = {
                        Icon(imageVector = modeIcon, contentDescription = null, tint = tint, modifier = Modifier.size(16.dp))
                    },
                    colors = AssistChipDefaults.assistChipColors(containerColor = tint.copy(alpha = 0.08f)),
                    border = BorderStroke(1.dp, tint.copy(alpha = 0.32f)),
                    modifier = Modifier.testTag("home_workflow_chip_${preset.id}")
                )
            }
            item {
                AssistChip(
                    onClick = onAddPreset,
                    label = { Text("Akış Ekle", style = MaterialTheme.typography.labelMedium) },
                    leadingIcon = { Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    modifier = Modifier.testTag("home_add_workflow_chip")
                )
            }
            item {
                AssistChip(
                    onClick = onManagePresets,
                    label = { Text("Akışlar", style = MaterialTheme.typography.labelMedium) },
                    leadingIcon = { Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    modifier = Modifier.testTag("home_manage_workflows_button")
                )
            }
            item {
                AssistChip(
                    onClick = onOpenAllTools,
                    label = { Text("Tümü", style = MaterialTheme.typography.labelMedium) },
                    leadingIcon = { Icon(Icons.Rounded.Apps, contentDescription = null, modifier = Modifier.size(16.dp)) },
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
                        leadingIcon = { Icon(icon, contentDescription = null, modifier = Modifier.size(15.dp)) },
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
internal fun HomeCompactWorkspaceStrip(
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
        NumberFormat.getNumberInstance(Locale.forLanguageTag("tr-TR")).apply {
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

            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                if (totalDocCount > 0) {
                    item {
                        AssistChip(
                            onClick = onOpenArchiveAssistant,
                            label = { Text("Arşive YZ Sor", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold) },
                            leadingIcon = {
                                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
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
                        leadingIcon = { Icon(Icons.Rounded.Checklist, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        modifier = Modifier.testTag("home_summary_tasks")
                    )
                }
                item {
                    AssistChip(
                        onClick = onOpenReminders,
                        label = { Text("Vade (${reminderDocs.size})", style = MaterialTheme.typography.labelMedium) },
                        leadingIcon = { Icon(Icons.Rounded.NotificationsActive, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        modifier = Modifier.testTag("home_summary_reminders")
                    )
                }
                item {
                    AssistChip(
                        onClick = onOpenPendingDocs,
                        label = { Text("Bekleyen ($pendingStatusCount)", style = MaterialTheme.typography.labelMedium) },
                        leadingIcon = { Icon(Icons.Rounded.HourglassTop, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        modifier = Modifier.testTag("home_summary_pending_status")
                    )
                }
                item {
                    AssistChip(
                        onClick = onOpenSmartRedaction,
                        label = { Text("Sansürle", style = MaterialTheme.typography.labelMedium) },
                        leadingIcon = { Icon(Icons.Rounded.PrivacyTip, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        modifier = Modifier.testTag("home_summary_redact_chip")
                    )
                }
                if (invoiceCount > 0) {
                    item {
                        AssistChip(
                            onClick = onOpenReceiptReport,
                            label = {
                                Text(
                                    text = if (monthlySpendTotal > 0.0) "₺${spendFmt.format(monthlySpendTotal)}" else "Bütçe ($invoiceCount)",
                                    style = MaterialTheme.typography.labelMedium
                                )
                            },
                            leadingIcon = { Icon(Icons.AutoMirrored.Rounded.ReceiptLong, contentDescription = null, modifier = Modifier.size(16.dp)) },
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

@Composable
internal fun HomeUpcomingDeadlinesStrip(
    reminderDocs: List<DocumentWithPages>,
    onOpenDocument: (Long) -> Unit,
    onSeeAll: () -> Unit
) {
    val nowMs = remember(reminderDocs) { System.currentTimeMillis() }
    val dateFmt = remember { SimpleDateFormat("dd MMM", Locale.forLanguageTag("tr-TR")) }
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
                Icon(Icons.Rounded.Schedule, contentDescription = null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(16.dp))
                Text(text = "Yaklaşan Son Tarihler", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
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
                    diffDays == 0 -> "Bugün" to MaterialTheme.colorScheme.tertiary
                    diffDays == 1 -> "Yarın" to MaterialTheme.colorScheme.tertiary
                    diffDays <= 7 -> "$diffDays gün" to MaterialTheme.colorScheme.secondary
                    else -> dateFmt.format(Date(targetMs)) to MaterialTheme.colorScheme.primary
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
                            Surface(shape = RoundedCornerShape(6.dp), color = badgeTint.copy(alpha = 0.14f)) {
                                Text(
                                    text = badgeLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = badgeTint,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                            Text(text = dateFmt.format(Date(targetMs)), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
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
                            text = doc.document.reminderNote.ifBlank { DocumentCategory.fromKey(doc.document.categoryKey).label },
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
internal fun HomeRecentDocsStrip(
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
                Icon(Icons.Rounded.History, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                Text(text = "Hızlı Devam Et", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
            }
            TextButton(
                onClick = onClearRecent,
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                modifier = Modifier.testTag("home_clear_recent_docs")
            ) {
                Text("Temizle", style = MaterialTheme.typography.labelSmall)
            }
        }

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
                        Icon(Icons.Rounded.Description, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimaryContainer, modifier = Modifier.size(22.dp))
                    }
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Surface(color = MaterialTheme.colorScheme.primary, shape = RoundedCornerShape(6.dp)) {
                            Text(
                                text = "Devam Et",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                        Text(text = "$topCategory • ${topRecent.pages.size} syf", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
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
                    Icon(Icons.Rounded.PictureAsPdf, contentDescription = "PDF Paylaş", tint = MaterialTheme.colorScheme.primary)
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
                                    Icon(Icons.Rounded.Description, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimaryContainer, modifier = Modifier.size(18.dp))
                                }
                            }
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(text = doc.document.title, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(text = "$catLabel • ${doc.pages.size} syf", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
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
internal fun DocumentsCountHeader(
    count: Int,
    aiEnabled: Boolean,
    isSearchVisible: Boolean = false,
    onToggleSearch: () -> Unit = {}
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(text = "$count Belge", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Surface(
                onClick = onToggleSearch,
                shape = RoundedCornerShape(8.dp),
                color = if (isSearchVisible) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
                border = BorderStroke(
                    1.dp,
                    if (isSearchVisible) MaterialTheme.colorScheme.primary.copy(alpha = 0.45f) else MaterialTheme.colorScheme.outlineVariant
                ),
                modifier = Modifier.testTag("home_grid_inline_search_chip")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(Icons.Rounded.Search, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(14.dp))
                    Text(
                        text = if (isSearchVisible) "Aramayı Gizle" else "Belgelerde Ara",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
        if (aiEnabled) {
            Surface(color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f), shape = RoundedCornerShape(8.dp)) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(13.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(text = "YZ Kenar Algılama Aktif", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onPrimaryContainer)
                }
            }
        }
    }
}

@Composable
internal fun EmptyDocumentsState(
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
            Icon(Icons.Rounded.Search, contentDescription = null, tint = MaterialTheme.colorScheme.outline, modifier = Modifier.size(64.dp))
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
                        Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(text = "Galeriden Seç", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface)
                    }
                }
            }
        }
    }
}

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
    val trLocale = remember { Locale.forLanguageTag("tr-TR") }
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

    val teal = MaterialTheme.colorScheme.primary
    val violet = MaterialTheme.colorScheme.secondary
    val amber = MaterialTheme.colorScheme.tertiary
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
                        Icon(Icons.Rounded.EventAvailable, contentDescription = null, tint = teal, modifier = Modifier.size(19.dp))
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
                        Text(text = "Kontrol", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = primary)
                        Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = "Kontrol Merkezini Aç", tint = primary, modifier = Modifier.size(14.dp))
                    }
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                HomeControlMiniStat(label = "Kritik Tarih", count = urgentReminders.size, tint = amber, onClick = onOpenControlCenter, modifier = Modifier.weight(1f))
                HomeControlMiniStat(label = "Toplantı", count = openMeetingEntries.size, tint = violet, onClick = onOpenControlCenter, modifier = Modifier.weight(1f))
                HomeControlMiniStat(label = "Belge Görevi", count = pendingDocTaskCount, tint = teal, onClick = onOpenControlCenter, modifier = Modifier.weight(1f))
            }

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
                        Icon(Icons.Rounded.NotificationsActive, contentDescription = null, tint = if (overdue) MaterialTheme.colorScheme.error else amber, modifier = Modifier.size(16.dp))
                        Text(text = docWithPages.document.title.ifBlank { "Belge" }, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                        Text(text = if (overdue) "Gecikti • ${shortFmt.format(Date(at))}" else "Bugün", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = if (overdue) MaterialTheme.colorScheme.error else amber)
                    }
                }
            }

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
                        androidx.compose.material3.Checkbox(checked = false, onCheckedChange = { onToggleMeetingTask(rec.id, idx) })
                        Column(modifier = Modifier.weight(1f)) {
                            Text(text = action.task, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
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
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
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
                            Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, tint = teal, modifier = Modifier.size(15.dp))
                            Text(text = "Açık Görevler PDF", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = teal)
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
            Text(text = count.toString(), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold, color = tint)
            Text(text = label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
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
    val profiles = listOf("BUSINESS" to "İş", "STUDENT" to "Öğrenci", "PERSONAL" to "Kişisel")
    val shortcuts = remember(usageProfile) {
        when (usageProfile) {
            "STUDENT" -> listOf(
                Triple("Quiz Stüdyo", Icons.Rounded.School, onOpenQuizStudio),
                Triple("Şablonlar", Icons.Rounded.Gavel, onOpenTemplateLibrary),
                Triple("Katalog PDF", Icons.AutoMirrored.Rounded.MenuBook, onOpenCatalogPdf),
                Triple("İstatistik", Icons.Rounded.BarChart, onOpenArchiveStats)
            )
            "PERSONAL" -> listOf(
                Triple("Envanter", Icons.Rounded.Inventory2, onOpenInventory),
                Triple("Hatırlatıcı", Icons.Rounded.EventAvailable, onOpenReminders),
                Triple("Şablonlar", Icons.Rounded.Gavel, onOpenTemplateLibrary),
                Triple("Harcama", Icons.AutoMirrored.Rounded.ReceiptLong, onOpenReceiptReport)
            )
            else -> listOf(
                Triple("Kartvizit", Icons.Rounded.ContactPhone, onOpenContactsDirectory),
                Triple("Envanter", Icons.Rounded.Inventory2, onOpenInventory),
                Triple("Şablonlar", Icons.Rounded.Gavel, onOpenTemplateLibrary),
                Triple("Katalog PDF", Icons.AutoMirrored.Rounded.MenuBook, onOpenCatalogPdf)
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
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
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
                        Icon(imageVector = icon, contentDescription = label, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                        Text(text = label, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
    }
}

private fun resolveHomeRecentToolMeta(toolId: String): Pair<String, ImageVector> = when (toolId) {
    "archive_assistant" -> "Arşiv Asistanı" to Icons.Rounded.AutoAwesome
    "receipts" -> "Harcama Raporu" to Icons.AutoMirrored.Rounded.ReceiptLong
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
internal fun HomeBudgetAlertBanner(
    alert: MonthlyBudgetAlert,
    onOpenReceiptReport: () -> Unit
) {
    val numFmt = remember {
        NumberFormat.getNumberInstance(Locale.forLanguageTag("tr-TR")).apply {
            minimumFractionDigits = 0
            maximumFractionDigits = 0
        }
    }
    val tint = if (alert.isExceeded) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.tertiary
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
            Icon(Icons.Rounded.WarningAmber, contentDescription = null, tint = tint, modifier = Modifier.size(22.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (alert.isExceeded) "Aylık Fiş Bütçesi Aşıldı (%${alert.percentUsed})" else "Aylık Bütçe Limitinin %${alert.percentUsed}'ine Ulaşıldı",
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
            Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = "Harcama raporuna git", tint = tint, modifier = Modifier.size(18.dp))
        }
    }
}

@Composable
internal fun HomeDuplicateDocsBanner(
    groups: List<DuplicateDocumentGroup>,
    onReview: () -> Unit
) {
    val extraCount = remember(groups) { groups.sumOf { (it.documents.size - 1).coerceAtLeast(0) } }
    val tint = MaterialTheme.colorScheme.secondary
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
            Icon(Icons.Rounded.ContentCopy, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(text = "${groups.size} Grupta Yinelenen Belge ($extraCount Kopya)", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = tint)
                Text(text = "En yeniyi tutup kopyaları çöpe taşımak için inceleyin.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Text(text = "İncele", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = tint)
        }
    }
}

@Composable
internal fun HomeSecurityCloudSummaryCard(
    lockedDocCount: Int,
    settings: AppSettings,
    firestoreSyncState: FirestoreSyncUiState,
    lastAnyBackupAtMs: Long,
    onOpenVault: () -> Unit,
    onOpenCloudArchive: () -> Unit,
    onTriggerCloudSync: () -> Unit,
    onOpenBackup: () -> Unit
) {
    val dateFmt = remember { SimpleDateFormat("d MMM HH:mm", Locale.forLanguageTag("tr-TR")) }
    val securityColor = if (settings.appLockEnabled && settings.hasPinSet) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
    val cloudColor = if (firestoreSyncState.isAuthenticated) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("home_security_cloud_summary_card")
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Rounded.Shield, contentDescription = null, tint = securityColor, modifier = Modifier.size(18.dp))
                    Text(text = "Güvenli Kasa & Bulut Özeti", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                }
                Text(
                    text = if (lastAnyBackupAtMs > 0L) "Son: ${dateFmt.format(Date(lastAnyBackupAtMs))}" else "Yedek yok",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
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
                            Text(text = "Gizli Kasa: $lockedDocCount", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = securityColor, maxLines = 1)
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
                    onClick = onOpenCloudArchive,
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

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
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
                    onClick = { if (firestoreSyncState.isAuthenticated) onTriggerCloudSync() else onOpenCloudArchive() },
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
                    Text(text = if (firestoreSyncState.isAuthenticated) "Buluta Eşitle" else "Buluta Bağlan", maxLines = 1, style = MaterialTheme.typography.labelMedium)
                }
            }
        }
    }
}

@Composable
internal fun HomeQuickFiltersStrip(
    favoritesOnly: Boolean,
    dateFilter: DateFilter,
    searchOcrOnly: Boolean,
    extraQuickFilter: HomeWorkspaceFocusFilter?,
    hasActiveFilters: Boolean,
    recentSearchQueries: List<String>,
    onToggleFavorites: () -> Unit,
    onToggleToday: () -> Unit,
    onToggleLast7Days: () -> Unit,
    onToggleOcrOnly: () -> Unit,
    onSelectExtraQuickFilter: (HomeWorkspaceFocusFilter?) -> Unit,
    onSelectRecentSearch: (String) -> Unit,
    onResetAll: () -> Unit
) {
    LazyRow(
        contentPadding = PaddingValues(vertical = 2.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.testTag("home_quick_filters_strip")
    ) {
        item {
            FilterChip(
                selected = favoritesOnly,
                onClick = onToggleFavorites,
                leadingIcon = {
                    Icon(
                        imageVector = if (favoritesOnly) Icons.Rounded.Star else Icons.Rounded.StarOutline,
                        contentDescription = null,
                        modifier = Modifier.size(15.dp)
                    )
                },
                label = { Text("Favoriler", style = MaterialTheme.typography.labelSmall) },
                modifier = Modifier.testTag("home_quick_filter_favorites")
            )
        }
        item {
            val isToday = dateFilter == DateFilter.TODAY
            FilterChip(
                selected = isToday,
                onClick = onToggleToday,
                leadingIcon = { Icon(Icons.Rounded.Today, contentDescription = null, modifier = Modifier.size(15.dp)) },
                label = { Text("Bugün", style = MaterialTheme.typography.labelSmall) },
                modifier = Modifier.testTag("home_quick_filter_today")
            )
        }
        item {
            val isWeek = dateFilter == DateFilter.LAST_7_DAYS
            FilterChip(
                selected = isWeek,
                onClick = onToggleLast7Days,
                leadingIcon = { Icon(Icons.Rounded.Schedule, contentDescription = null, modifier = Modifier.size(15.dp)) },
                label = { Text("Son 7 Gün", style = MaterialTheme.typography.labelSmall) },
                modifier = Modifier.testTag("home_quick_filter_week")
            )
        }
        item {
            val isPinnedFilter = extraQuickFilter == HomeWorkspaceFocusFilter.PINNED_ONLY
            FilterChip(
                selected = isPinnedFilter,
                onClick = {
                    onSelectExtraQuickFilter(if (isPinnedFilter) null else HomeWorkspaceFocusFilter.PINNED_ONLY)
                },
                leadingIcon = { Icon(Icons.Rounded.PushPin, contentDescription = null, modifier = Modifier.size(15.dp)) },
                label = { Text("Sabitlenenler", style = MaterialTheme.typography.labelSmall) },
                modifier = Modifier.testTag("home_quick_filter_pinned")
            )
        }
        item {
            val isRemindersFilter = extraQuickFilter == HomeWorkspaceFocusFilter.REMINDERS_ONLY
            FilterChip(
                selected = isRemindersFilter,
                onClick = {
                    onSelectExtraQuickFilter(if (isRemindersFilter) null else HomeWorkspaceFocusFilter.REMINDERS_ONLY)
                },
                leadingIcon = { Icon(Icons.Rounded.Alarm, contentDescription = null, modifier = Modifier.size(15.dp)) },
                label = { Text("Hatırlatmalı", style = MaterialTheme.typography.labelSmall) },
                modifier = Modifier.testTag("home_quick_filter_reminders")
            )
        }
        item {
            val isReceiptsFilter = extraQuickFilter == HomeWorkspaceFocusFilter.RECEIPTS_ONLY
            FilterChip(
                selected = isReceiptsFilter,
                onClick = {
                    onSelectExtraQuickFilter(if (isReceiptsFilter) null else HomeWorkspaceFocusFilter.RECEIPTS_ONLY)
                },
                leadingIcon = { Icon(Icons.AutoMirrored.Rounded.ReceiptLong, contentDescription = null, modifier = Modifier.size(15.dp)) },
                label = { Text("Fiş / Fatura", style = MaterialTheme.typography.labelSmall) },
                modifier = Modifier.testTag("home_quick_filter_receipts")
            )
        }
        item {
            FilterChip(
                selected = searchOcrOnly,
                onClick = onToggleOcrOnly,
                leadingIcon = { Icon(Icons.Rounded.TextFields, contentDescription = null, modifier = Modifier.size(15.dp)) },
                label = { Text("OCR İçi", style = MaterialTheme.typography.labelSmall) },
                modifier = Modifier.testTag("home_quick_filter_ocr")
            )
        }
        if (recentSearchQueries.isNotEmpty()) {
            items(recentSearchQueries, key = { "recent_$it" }) { query ->
                AssistChip(
                    onClick = { onSelectRecentSearch(query) },
                    leadingIcon = { Icon(Icons.Rounded.History, contentDescription = null, modifier = Modifier.size(14.dp)) },
                    label = {
                        Text(text = query, style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    },
                    modifier = Modifier.testTag("home_quick_recent_search")
                )
            }
        }
        if (hasActiveFilters) {
            item {
                AssistChip(
                    onClick = onResetAll,
                    leadingIcon = { Icon(Icons.Rounded.Close, contentDescription = null, modifier = Modifier.size(14.dp)) },
                    label = { Text("Sıfırla", style = MaterialTheme.typography.labelSmall) },
                    modifier = Modifier.testTag("home_quick_filter_reset")
                )
            }
        }
    }
}
