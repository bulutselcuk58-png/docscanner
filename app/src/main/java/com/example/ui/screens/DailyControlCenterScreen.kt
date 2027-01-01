package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.EventAvailable
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Summarize
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import android.widget.Toast
import com.example.core.safeCopyPlainText
import com.example.data.DocumentWithPages
import com.example.scanner.DocumentChecklistItem
import com.example.scanner.MeetingActionItem
import com.example.scanner.SavedMeetingRecord
import com.example.ui.components.formatDailyControlBriefingAsMarkdown
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

private data class OpenMeetingTaskEntry(
    val record: SavedMeetingRecord,
    val actionIndex: Int,
    val action: MeetingActionItem
)

/**
 * Smart Control Center & Daily Task Board consolidating reminders, critical dates,
 * open meeting action items, and document checklist tasks in one actionable screen.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun DailyControlCenterScreen(
    allDocuments: List<DocumentWithPages>,
    reminderDocuments: List<DocumentWithPages>,
    meetingRecords: List<SavedMeetingRecord>,
    allChecklists: Map<Long, List<DocumentChecklistItem>>,
    onBack: () -> Unit,
    onOpenDocument: (Long) -> Unit,
    onOpenMeetingRecord: (SavedMeetingRecord) -> Unit,
    onToggleMeetingTask: (String, Int) -> Unit,
    onToggleDocChecklistItem: (Long, String) -> Unit,
    onExportOpenTasksPdf: () -> Unit,
    onOpenQuizStudio: () -> Unit,
    onOpenReminders: () -> Unit,
    onOpenMeetingsTab: () -> Unit,
    priorityText: String = "",
    isGeneratingPriority: Boolean = false,
    onPrioritizeTasks: (String) -> Unit = {},
    onExportWeeklyPdf: () -> Unit = {}
) {
    BackHandler { onBack() }

    val trLocale = remember { Locale.forLanguageTag("tr-TR") }
    val dateFmt = remember { SimpleDateFormat("d MMM yyyy", trLocale) }
    val dateTimeFmt = remember { SimpleDateFormat("d MMM, HH:mm", trLocale) }

    val nowMs = remember { System.currentTimeMillis() }
    val endOfTodayMs = remember {
        Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 23)
            set(Calendar.MINUTE, 59)
            set(Calendar.SECOND, 59)
            set(Calendar.MILLISECOND, 999)
        }.timeInMillis
    }
    val nextWeekMs = remember { endOfTodayMs + TimeUnit.DAYS.toMillis(7) }

    val sortedReminders = remember(reminderDocuments) {
        reminderDocuments
            .filter { it.document.reminderAt != null }
            .sortedBy { it.document.reminderAt ?: Long.MAX_VALUE }
    }
    val overdueReminders = remember(sortedReminders, nowMs) {
        sortedReminders.filter { (it.document.reminderAt ?: Long.MAX_VALUE) < nowMs }
    }
    val todayReminders = remember(sortedReminders, nowMs, endOfTodayMs) {
        sortedReminders.filter {
            val t = it.document.reminderAt ?: Long.MAX_VALUE
            t in nowMs..endOfTodayMs
        }
    }
    val upcomingWeekReminders = remember(sortedReminders, endOfTodayMs, nextWeekMs) {
        sortedReminders.filter {
            val t = it.document.reminderAt ?: Long.MAX_VALUE
            t > endOfTodayMs && t <= nextWeekMs
        }
    }

    val openMeetingTasks = remember(meetingRecords) {
        buildList {
            meetingRecords.forEach { rec ->
                rec.result.actionItems.forEachIndexed { idx, action ->
                    if (idx !in rec.completedActionIndices) {
                        add(OpenMeetingTaskEntry(rec, idx, action))
                    }
                }
            }
        }
    }

    val docsById = remember(allDocuments) { allDocuments.associateBy { it.document.id } }
    val openDocTasks = remember(allChecklists, docsById) {
        buildList {
            allChecklists.forEach { (docId, items) ->
                val doc = docsById[docId] ?: return@forEach
                items.filter { !it.isDone }.forEach { item ->
                    add(doc to item)
                }
            }
        }
    }
    val completedMeetingCount = remember(meetingRecords) {
        meetingRecords.sumOf { rec ->
            rec.result.actionItems.indices.count { it in rec.completedActionIndices }
        }
    }
    val completedDocTaskCount = remember(allChecklists) {
        allChecklists.values.sumOf { items -> items.count { it.isDone } }
    }
    val totalCompletedTasks = completedMeetingCount + completedDocTaskCount
    val totalAllTasks = totalCompletedTasks + openMeetingTasks.size + openDocTasks.size
    val completionRatio = if (totalAllTasks > 0) totalCompletedTasks.toFloat() / totalAllTasks.toFloat() else 0f
    val prioritySummaryInput = remember(overdueReminders, todayReminders, upcomingWeekReminders, openMeetingTasks) {
        buildString {
            (overdueReminders + todayReminders + upcomingWeekReminders).take(8).forEach { d ->
                val t = d.document.reminderAt ?: 0L
                val status = if (t < nowMs) "GECİKTİ" else dateFmt.format(Date(t))
                appendLine("[Tarih] ${d.document.title}: $status ${d.document.reminderNote}")
            }
            openMeetingTasks.take(12).forEach { e ->
                appendLine("[Toplantı Görevi] ${e.action.task} (Kaynak: ${e.record.title}, Sorumlu: ${e.action.owner.ifBlank { "-" }}, Hedef: ${e.action.dueDate.ifBlank { "-" }})")
            }
        }
    }

    // 0: Tümü, 1: Görevler, 2: Kritik Tarihler, 3: Yakında Bitecek (7 gün)
    var activeFilter by remember { mutableIntStateOf(0) }

    val primaryColor = MaterialTheme.colorScheme.primary
    val tealColor = MaterialTheme.colorScheme.primary
    val violetColor = MaterialTheme.colorScheme.secondary
    val amberColor = MaterialTheme.colorScheme.tertiary
    val dangerColor = MaterialTheme.colorScheme.error

    val showReminders = activeFilter == 0 || activeFilter == 2 || activeFilter == 3
    val showTasks = activeFilter == 0 || activeFilter == 1

    val criticalRemindersToShow = when (activeFilter) {
        3 -> upcomingWeekReminders
        else -> overdueReminders + todayReminders + upcomingWeekReminders
    }
    val otherReminders = if (activeFilter == 2) {
        sortedReminders.filter { (it.document.reminderAt ?: 0L) > nextWeekMs }
    } else {
        emptyList()
    }

    val hasAnyContent = (showReminders && (criticalRemindersToShow.isNotEmpty() || otherReminders.isNotEmpty())) ||
        (showTasks && (openMeetingTasks.isNotEmpty() || openDocTasks.isNotEmpty()))

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                ),
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("control_center_back_button")
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Geri")
                    }
                },
                title = {
                    Column {
                        Text(
                            text = "Akıllı Kontrol Merkezi",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Günlük görevler, kritik tarihler ve takipler",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                actions = {
                    val ccContext = LocalContext.current
                    val ccClipboard = LocalClipboard.current
                    val ccScope = rememberCoroutineScope()
                    IconButton(
                        onClick = {
                            val md = formatDailyControlBriefingAsMarkdown(
                                overdueTitles = overdueReminders.map { it.document.title },
                                todayTitles = todayReminders.map { it.document.title },
                                openMeetingTasks = openMeetingTasks.map { "${it.action.task} (${it.record.title})" },
                                openDocTasks = openDocTasks.map { "${it.second.text} (${it.first.document.title})" }
                            )
                            if (md.isNotBlank()) {
                                ccScope.launch {
                                    safeCopyPlainText(
                                        context = ccContext,
                                        clipboard = ccClipboard,
                                        label = "Günlük Kontrol Özeti (Markdown)",
                                        text = md,
                                        source = "Kontrol Merkezi Markdown Kopyalama"
                                    )
                                }
                                Toast.makeText(ccContext, "Günlük özet Markdown olarak kopyalandı", Toast.LENGTH_SHORT).show()
                            }
                        },
                        enabled = overdueReminders.isNotEmpty() || todayReminders.isNotEmpty() || openMeetingTasks.isNotEmpty() || openDocTasks.isNotEmpty(),
                        modifier = Modifier.testTag("control_center_copy_markdown_button")
                    ) {
                        Icon(
                            Icons.Rounded.ContentCopy,
                            contentDescription = "Günlük özeti Markdown kopyala",
                            tint = primaryColor
                        )
                    }
                    IconButton(
                        onClick = onExportOpenTasksPdf,
                        enabled = openMeetingTasks.isNotEmpty() || meetingRecords.isNotEmpty(),
                        modifier = Modifier.testTag("control_center_export_pdf_button")
                    ) {
                        Icon(
                            Icons.Rounded.PictureAsPdf,
                            contentDescription = "Açık toplantı görevlerini PDF yap",
                            tint = tealColor
                        )
                    }
                }
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Hero Summary Panel
            item {
                val gradient = Brush.linearGradient(
                    colors = listOf(
                        primaryColor.copy(alpha = 0.92f),
                        tealColor.copy(alpha = 0.92f)
                    )
                )
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = Color.Transparent,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .background(gradient)
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Bugünün Özeti",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                                val urgentTotal = overdueReminders.size + todayReminders.size + openMeetingTasks.size
                                Text(
                                    text = if (urgentTotal == 0) {
                                        "Acil bekleyen tarih veya toplantı görevi yok."
                                    } else {
                                        "$urgentTotal öncelikli madde dikkatinizi bekliyor."
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.White.copy(alpha = 0.88f)
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(Color.White.copy(alpha = 0.18f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.Rounded.EventAvailable,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            ControlHeroStatTile(
                                value = "${overdueReminders.size + todayReminders.size}",
                                label = "Bugün / Geciken",
                                modifier = Modifier.weight(1f)
                            )
                            ControlHeroStatTile(
                                value = "${openMeetingTasks.size}",
                                label = "Toplantı Görevi",
                                modifier = Modifier.weight(1f)
                            )
                            ControlHeroStatTile(
                                value = "${openDocTasks.size}",
                                label = "Belge Görevi",
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            // Quick Action Row
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = onExportOpenTasksPdf,
                        enabled = meetingRecords.isNotEmpty(),
                        colors = ButtonDefaults.buttonColors(containerColor = tealColor),
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("control_center_pdf_cta")
                    ) {
                        Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Açık Görev PDF", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    FilledTonalButton(
                        onClick = onOpenQuizStudio,
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("control_center_quiz_cta")
                    ) {
                        Icon(Icons.Rounded.Quiz, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Belgeden Quiz", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }

            // Completion Streak & Progress Card + Weekly PDF + AI Prioritization
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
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
                                    Icons.Rounded.LocalFireDepartment,
                                    contentDescription = null,
                                    tint = amberColor,
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    text = "Tamamlanan Görev Serisi",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Text(
                                text = "$totalCompletedTasks / $totalAllTasks (%${(completionRatio * 100).toInt()})",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = tealColor
                            )
                        }
                        LinearProgressIndicator(
                            progress = { completionRatio },
                            color = tealColor,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(7.dp)
                                .clip(RoundedCornerShape(4.dp))
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = { onPrioritizeTasks(prioritySummaryInput) },
                                enabled = !isGeneratingPriority && prioritySummaryInput.isNotBlank(),
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("control_center_ai_priority_button")
                            ) {
                                if (isGeneratingPriority) {
                                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Sıralanıyor…", maxLines = 1)
                                } else {
                                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("YZ Öncelik Sırala", maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                            FilledTonalButton(
                                onClick = onExportWeeklyPdf,
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("control_center_weekly_pdf_button")
                            ) {
                                Icon(Icons.Rounded.Summarize, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Haftalık Özet PDF", maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                        if (priorityText.isNotBlank()) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = primaryColor.copy(alpha = 0.07f),
                                border = BorderStroke(1.dp, primaryColor.copy(alpha = 0.2f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = "Aciliyet & Risk Öncelik Sırası (YZ)",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = primaryColor
                                    )
                                    Text(
                                        text = priorityText,
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Filter Chips
            item {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    FilterChip(
                        selected = activeFilter == 0,
                        onClick = { activeFilter = 0 },
                        label = { Text("Tümü") },
                        modifier = Modifier.testTag("control_filter_all")
                    )
                    FilterChip(
                        selected = activeFilter == 1,
                        onClick = { activeFilter = 1 },
                        label = { Text("Görevler (${openMeetingTasks.size + openDocTasks.size})") },
                        modifier = Modifier.testTag("control_filter_tasks")
                    )
                    FilterChip(
                        selected = activeFilter == 2,
                        onClick = { activeFilter = 2 },
                        label = { Text("Kritik Tarihler (${sortedReminders.size})") },
                        modifier = Modifier.testTag("control_filter_dates")
                    )
                    FilterChip(
                        selected = activeFilter == 3,
                        onClick = { activeFilter = 3 },
                        label = { Text("7 Gün İçinde (${upcomingWeekReminders.size})") },
                        modifier = Modifier.testTag("control_filter_week")
                    )
                }
            }

            if (showReminders && (criticalRemindersToShow.isNotEmpty() || otherReminders.isNotEmpty())) {
                item {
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
                                Icons.Rounded.NotificationsActive,
                                contentDescription = null,
                                tint = amberColor,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "Kritik Tarihler & Hatırlatıcılar",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(999.dp))
                                .clickable(onClick = onOpenReminders)
                        ) {
                            Text(
                                text = "Tümü",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                    }
                }

                items(criticalRemindersToShow + otherReminders, key = { "rem_${it.document.id}" }) { docWithPages ->
                    val at = docWithPages.document.reminderAt ?: nowMs
                    val isOverdue = at < nowMs
                    val isToday = !isOverdue && at <= endOfTodayMs
                    val badgeLabel = when {
                        isOverdue -> "Gecikti"
                        isToday -> "Bugün"
                        else -> {
                            val days = TimeUnit.MILLISECONDS.toDays(at - nowMs).coerceAtLeast(1)
                            "$days gün kaldı"
                        }
                    }
                    val badgeColor = when {
                        isOverdue -> dangerColor
                        isToday -> amberColor
                        else -> tealColor
                    }
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, if (isOverdue) dangerColor.copy(alpha = 0.45f) else MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onOpenDocument(docWithPages.document.id) }
                            .testTag("control_reminder_item_${docWithPages.document.id}")
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(badgeColor.copy(alpha = 0.12f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (isOverdue) Icons.Rounded.WarningAmber else Icons.Rounded.CalendarMonth,
                                    contentDescription = null,
                                    tint = badgeColor,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = docWithPages.document.title.ifBlank { "Belge" },
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = buildString {
                                        append(dateTimeFmt.format(Date(at)))
                                        if (docWithPages.document.reminderNote.isNotBlank()) {
                                            append(" • ${docWithPages.document.reminderNote}")
                                        }
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = badgeColor.copy(alpha = 0.12f)
                            ) {
                                Text(
                                    text = badgeLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = badgeColor,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }
            }

            if (showTasks && openMeetingTasks.isNotEmpty()) {
                item {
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
                                Icons.Rounded.Mic,
                                contentDescription = null,
                                tint = violetColor,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "Açık Toplantı Görevleri (${openMeetingTasks.size})",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = violetColor.copy(alpha = 0.12f),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(999.dp))
                                .clickable(onClick = onOpenMeetingsTab)
                        ) {
                            Text(
                                text = "Tutanaklar",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = violetColor,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                    }
                }

                items(
                    openMeetingTasks,
                    key = { "mt_${it.record.id}_${it.actionIndex}" }
                ) { entry ->
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onOpenMeetingRecord(entry.record) }
                            .testTag("control_meeting_task_${entry.record.id}_${entry.actionIndex}")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Checkbox(
                                checked = false,
                                onCheckedChange = {
                                    onToggleMeetingTask(entry.record.id, entry.actionIndex)
                                },
                                modifier = Modifier.testTag("control_meeting_check_${entry.record.id}_${entry.actionIndex}")
                            )
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(top = 6.dp, end = 8.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = entry.action.task,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Medium
                                )
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    SmallMetaTag(
                                        text = entry.record.title.ifBlank { "Toplantı" }.take(28),
                                        tint = violetColor
                                    )
                                    if (entry.action.owner.isNotBlank()) {
                                        SmallMetaTag(
                                            text = entry.action.owner,
                                            tint = tealColor
                                        )
                                    }
                                    if (entry.action.dueDate.isNotBlank()) {
                                        SmallMetaTag(
                                            text = entry.action.dueDate,
                                            tint = amberColor
                                        )
                                    } else {
                                        SmallMetaTag(
                                            text = dateFmt.format(Date(entry.record.createdAt)),
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (showTasks && openDocTasks.isNotEmpty()) {
                item {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            Icons.Rounded.Checklist,
                            contentDescription = null,
                            tint = tealColor,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "Belge Kontrol Görevleri (${openDocTasks.size})",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                items(
                    openDocTasks,
                    key = { (doc, item) -> "dt_${doc.document.id}_${item.id}" }
                ) { (doc, item) ->
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onOpenDocument(doc.document.id) }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = item.isDone,
                                onCheckedChange = {
                                    onToggleDocChecklistItem(doc.document.id, item.id)
                                }
                            )
                            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                Text(
                                    text = item.text,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Medium
                                )
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        Icons.Rounded.Description,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Text(
                                        text = doc.document.title.ifBlank { "Belge" },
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

            if (!hasAnyContent) {
                item {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(28.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = if (activeFilter == 0) Icons.Rounded.CheckCircle else Icons.Rounded.Schedule,
                                contentDescription = null,
                                tint = tealColor,
                                modifier = Modifier.size(40.dp)
                            )
                            Text(
                                text = "Bu görünümde bekleyen madde yok",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = "Sözleşme veya garanti belgelerinden kritik tarih ekleyebilir ya da toplantı kaydı oluşturarak görev takibini başlatabilirsiniz.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(24.dp)) }
        }
    }
}

@Composable
private fun ControlHeroStatTile(
    value: String,
    label: String,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = Color.White.copy(alpha = 0.16f),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.ExtraBold,
                color = Color.White
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.9f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun SmallMetaTag(
    text: String,
    tint: Color
) {
    Surface(
        shape = RoundedCornerShape(6.dp),
        color = tint.copy(alpha = 0.11f)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = tint,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
        )
    }
}
