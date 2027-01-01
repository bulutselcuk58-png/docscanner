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
