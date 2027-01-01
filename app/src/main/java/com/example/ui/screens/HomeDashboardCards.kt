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
    categoryCounts: Map<DocumentCategory, Int> = emptyMap(),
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
                val count = categoryCounts[category] ?: 0
                val chipLabel = if (count > 0) "${category.label} ($count)" else category.label
                FilterChip(
                    selected = isSelected,
                    onClick = { onCategorySelect(category) },
                    label = { Text(text = chipLabel, style = MaterialTheme.typography.labelMedium) },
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
    categoryCounts: Map<DocumentCategory, Int> = emptyMap(),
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
                val count = categoryCounts[category] ?: 0
                val chipLabel = if (count > 0) "${category.label} ($count)" else category.label
                FilterChip(
                    selected = isSelected,
                    onClick = { onCategorySelect(category) },
                    label = { Text(text = chipLabel, style = MaterialTheme.typography.labelMedium) },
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
