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
internal fun HomeDailyControlCard(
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
internal fun HomeControlMiniStat(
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
internal fun HomeUsageProfileStrip(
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

internal fun resolveHomeRecentToolMeta(toolId: String): Pair<String, ImageVector> = when (toolId) {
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
