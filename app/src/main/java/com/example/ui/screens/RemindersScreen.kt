package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.AlarmOff
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.EditCalendar
import androidx.compose.material.icons.rounded.EventAvailable
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.SearchOff
import androidx.compose.material.icons.rounded.Snooze
import androidx.compose.material.icons.rounded.Today
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.DocumentWithPages
import com.example.scanner.DocumentCategory
import com.example.security.VaultSecurityManager
import com.example.ui.components.ReminderSnoozePreset
import com.example.ui.components.ReminderStatusFilter
import com.example.ui.components.RemindersSearchAndFilterBar
import com.example.ui.components.computeReminderCounts
import com.example.ui.components.computeSnoozedReminderAt
import com.example.ui.components.filterReminders
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit
import android.widget.Toast
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalClipboard
import com.example.core.safeCopyPlainText
import com.example.ui.components.formatRemindersDigestForCopy
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RemindersScreen(
    reminderDocs: List<DocumentWithPages>,
    onBack: () -> Unit,
    onOpenDocument: (Long) -> Unit,
    onMarkDone: (DocumentWithPages) -> Unit,
    onClearReminder: (DocumentWithPages) -> Unit,
    onSnoozeReminder: (DocumentWithPages, Long) -> Unit = { _, _ -> },
    onOpenQuickCommand: () -> Unit = {}
) {
    val context = LocalContext.current
    val clipboard = LocalClipboard.current
    val scope = rememberCoroutineScope()
    val now = remember { System.currentTimeMillis() }
    var searchQuery by remember { mutableStateOf("") }
    var selectedFilter by remember { mutableStateOf(ReminderStatusFilter.ALL) }

    val counts = remember(reminderDocs, now) {
        computeReminderCounts(reminderDocs, now)
    }
    val hasActiveFilters = searchQuery.isNotBlank() || selectedFilter != ReminderStatusFilter.ALL
    val filteredDocs = remember(reminderDocs, searchQuery, selectedFilter, now) {
        filterReminders(reminderDocs, searchQuery, selectedFilter, now)
    }
    val overdueDocs = remember(filteredDocs, now) {
        filteredDocs.filter { (it.document.reminderAt ?: Long.MAX_VALUE) < now }
    }
    val upcomingDocs = remember(filteredDocs, now) {
        filteredDocs.filter { (it.document.reminderAt ?: 0L) >= now }
    }

    BackHandler { onBack() }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "Hatırlatıcılar",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Fatura, sözleşme ve garanti takibi",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("reminders_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Geri"
                        )
                    }
                },
                actions = {
                    if (reminderDocs.isNotEmpty()) {
                        IconButton(
                            onClick = {
                                val digest = formatRemindersDigestForCopy(overdueDocs, upcomingDocs)
                                if (digest.isNotBlank()) {
                                    scope.launch {
                                        safeCopyPlainText(
                                            context = context,
                                            clipboard = clipboard,
                                            label = "Hatırlatıcı Özeti",
                                            text = digest,
                                            source = "Hatırlatıcı Özeti Kopyala",
                                            onSuccess = {
                                                Toast.makeText(context, "Hatırlatıcı özeti kopyalandı.", Toast.LENGTH_SHORT).show()
                                            }
                                        )
                                    }
                                }
                            },
                            modifier = Modifier.testTag("reminders_copy_digest_button")
                        ) {
                            Icon(Icons.Rounded.ContentCopy, contentDescription = "Özeti kopyala")
                        }
                    }
                    IconButton(
                        onClick = onOpenQuickCommand,
                        modifier = Modifier.testTag("reminders_quick_command_button")
                    ) {
                        Icon(Icons.Rounded.Bolt, contentDescription = "Hızlı komut ve arama")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        }
    ) { padding ->
        if (reminderDocs.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(horizontal = 32.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.size(84.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.NotificationsActive,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(40.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(20.dp))
                    Text(
                        text = "Henüz aktif hatırlatıcı yok",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Bir faturanın, sözleşmenin veya garanti belgesinin detay sayfasındaki menüden \"Hatırlatıcı Ekle / Düzenle\" seçeneğiyle son tarih belirleyebilirsiniz.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    SummaryHeaderCard(
                        totalCount = counts.total,
                        todayCount = counts.today,
                        overdueCount = counts.overdue,
                        upcomingCount = counts.upcoming
                    )
                }

                item {
                    RemindersSearchAndFilterBar(
                        query = searchQuery,
                        selectedFilter = selectedFilter,
                        counts = counts,
                        shownCount = filteredDocs.size,
                        totalCount = reminderDocs.size,
                        hasActiveFilters = hasActiveFilters,
                        onQueryChange = { searchQuery = it },
                        onSelectFilter = { selectedFilter = it },
                        onResetFilters = {
                            searchQuery = ""
                            selectedFilter = ReminderStatusFilter.ALL
                        }
                    )
                }

                if (filteredDocs.isEmpty()) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("reminders_filtered_empty_state")
                        ) {
                            Column(
                                modifier = Modifier.padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.SearchOff,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(34.dp)
                                )
                                Text(
                                    text = "Eşleşen hatırlatıcı bulunamadı",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = "Arama kelimesini veya seçili durum filtresini temizleyebilirsiniz.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                TextButton(
                                    onClick = {
                                        searchQuery = ""
                                        selectedFilter = ReminderStatusFilter.ALL
                                    },
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) {
                                    Text("Filtreleri sıfırla")
                                }
                            }
                        }
                    }
                }

                if (overdueDocs.isNotEmpty()) {
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            SectionTitleRow(
                                title = "Süresi Geçenler",
                                count = overdueDocs.size,
                                isOverdue = true
                            )
                            if (overdueDocs.size >= 2) {
                                TextButton(
                                    onClick = {
                                        overdueDocs.forEach { doc ->
                                            val nextAt = computeSnoozedReminderAt(
                                                doc.document.reminderAt,
                                                ReminderSnoozePreset.TOMORROW,
                                                now
                                            )
                                            onSnoozeReminder(doc, nextAt)
                                        }
                                        Toast.makeText(context, "${overdueDocs.size} geciken hatırlatıcı yarına ertelendi.", Toast.LENGTH_SHORT).show()
                                    },
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("reminders_snooze_all_overdue_button")
                                ) {
                                    Text("Tümünü Yarına Ertele", style = MaterialTheme.typography.labelMedium)
                                }
                            }
                        }
                    }
                    items(overdueDocs, key = { "overdue_${it.document.id}" }) { doc ->
                        ReminderItemCard(
                            docWithPages = doc,
                            isOverdue = true,
                            nowMs = now,
                            onOpen = { onOpenDocument(doc.document.id) },
                            onMarkDone = { onMarkDone(doc) },
                            onClear = { onClearReminder(doc) },
                            onSnooze = { preset ->
                                val nextAt = computeSnoozedReminderAt(doc.document.reminderAt, preset, now)
                                onSnoozeReminder(doc, nextAt)
                            }
                        )
                    }
                }

                if (upcomingDocs.isNotEmpty()) {
                    item {
                        SectionTitleRow(
                            title = "Yaklaşanlar",
                            count = upcomingDocs.size,
                            isOverdue = false
                        )
                    }
                    items(upcomingDocs, key = { "upcoming_${it.document.id}" }) { doc ->
                        ReminderItemCard(
                            docWithPages = doc,
                            isOverdue = false,
                            nowMs = now,
                            onOpen = { onOpenDocument(doc.document.id) },
                            onMarkDone = { onMarkDone(doc) },
                            onClear = { onClearReminder(doc) },
                            onSnooze = { preset ->
                                val nextAt = computeSnoozedReminderAt(doc.document.reminderAt, preset, now)
                                onSnoozeReminder(doc, nextAt)
                            }
                        )
                    }
                }

                item { Spacer(modifier = Modifier.height(24.dp)) }
            }
        }
    }
}

@Composable
private fun SummaryHeaderCard(
    totalCount: Int,
    todayCount: Int,
    overdueCount: Int,
    upcomingCount: Int
) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            ReminderStatBox("Toplam", totalCount.toString(), Icons.Rounded.Alarm)
            ReminderStatBox("Bugün", todayCount.toString(), Icons.Rounded.Today)
            ReminderStatBox("Yaklaşan", upcomingCount.toString(), Icons.Rounded.EventAvailable)
            ReminderStatBox("Gecikmiş", overdueCount.toString(), Icons.Rounded.WarningAmber)
        }
    }
}

@Composable
private fun ReminderStatBox(
    label: String,
    value: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onPrimaryContainer,
            modifier = Modifier.size(20.dp)
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onPrimaryContainer
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
        )
    }
}

@Composable
private fun SectionTitleRow(
    title: String,
    count: Int,
    isOverdue: Boolean
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 6.dp, bottom = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            color = if (isOverdue) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface
        )
        Surface(
            shape = CircleShape,
            color = if (isOverdue) {
                MaterialTheme.colorScheme.errorContainer
            } else {
                MaterialTheme.colorScheme.secondaryContainer
            }
        ) {
            Text(
                text = count.toString(),
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = if (isOverdue) {
                    MaterialTheme.colorScheme.onErrorContainer
                } else {
                    MaterialTheme.colorScheme.onSecondaryContainer
                },
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
            )
        }
    }
}

@Composable
private fun ReminderItemCard(
    docWithPages: DocumentWithPages,
    isOverdue: Boolean,
    nowMs: Long,
    onOpen: () -> Unit,
    onMarkDone: () -> Unit,
    onClear: () -> Unit,
    onSnooze: (ReminderSnoozePreset) -> Unit
) {
    val context = LocalContext.current
    val doc = docWithPages.document
    val reminderAt = doc.reminderAt ?: nowMs
    val dateFormat = remember { SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.forLanguageTag("tr-TR")) }
    val formattedDate = remember(reminderAt) { dateFormat.format(Date(reminderAt)) }
    val badgeText = remember(reminderAt, nowMs) { formatRemainingBadge(reminderAt, nowMs) }
    val categoryLabel = remember(doc.categoryKey) { DocumentCategory.fromKey(doc.categoryKey).label }

    val previewPath by produceState<String?>(initialValue = null, docWithPages.coverPath, doc.isLocked) {
        value = withContext(Dispatchers.IO) {
            val cover = docWithPages.coverPath ?: return@withContext null
            if (doc.isLocked) null else VaultSecurityManager.resolveReadablePath(context, cover)
        }
    }

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isOverdue) {
                MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.25f)
            } else {
                MaterialTheme.colorScheme.surfaceContainerLow
            }
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("reminder_item_${doc.id}")
            .clickable(onClick = onOpen)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(width = 56.dp, height = 70.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                contentAlignment = Alignment.Center
            ) {
                val path = previewPath
                if (doc.isLocked) {
                    Icon(
                        imageVector = Icons.Rounded.Lock,
                        contentDescription = "Kilitli belge",
                        tint = MaterialTheme.colorScheme.primary
                    )
                } else if (path != null) {
                    AsyncImage(
                        model = File(path),
                        contentDescription = doc.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Icon(
                        imageVector = Icons.Rounded.Description,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = if (isOverdue) {
                        MaterialTheme.colorScheme.errorContainer
                    } else {
                        MaterialTheme.colorScheme.primaryContainer
                    }
                ) {
                    Text(
                        text = badgeText,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = if (isOverdue) {
                            MaterialTheme.colorScheme.onErrorContainer
                        } else {
                            MaterialTheme.colorScheme.onPrimaryContainer
                        },
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = doc.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.EditCalendar,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = "$formattedDate • $categoryLabel",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (doc.reminderNote.isNotBlank()) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = doc.reminderNote,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Column(
                verticalArrangement = Arrangement.spacedBy(4.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                FilledTonalIconButton(
                    onClick = onMarkDone,
                    modifier = Modifier.testTag("reminder_done_${doc.id}")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = "Tamamlandı olarak işaretle"
                    )
                }
                IconButton(
                    onClick = onClear,
                    modifier = Modifier.testTag("reminder_delete_${doc.id}")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AlarmOff,
                        contentDescription = "Hatırlatıcıyı kaldır",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, end = 12.dp, bottom = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Rounded.Snooze,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = "Ertele:",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            OutlinedButton(
                onClick = { onSnooze(ReminderSnoozePreset.TOMORROW) },
                shape = RoundedCornerShape(10.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("reminder_snooze_day_${doc.id}")
            ) {
                Text(ReminderSnoozePreset.TOMORROW.label, style = MaterialTheme.typography.labelMedium)
            }
            OutlinedButton(
                onClick = { onSnooze(ReminderSnoozePreset.NEXT_WEEK) },
                shape = RoundedCornerShape(10.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("reminder_snooze_week_${doc.id}")
            ) {
                Text(ReminderSnoozePreset.NEXT_WEEK.label, style = MaterialTheme.typography.labelMedium)
            }
        }
    }
}

private fun formatRemainingBadge(triggerAtMs: Long, nowMs: Long): String {
    val diffMs = triggerAtMs - nowMs
    val diffDays = TimeUnit.MILLISECONDS.toDays(diffMs)
    val diffHours = TimeUnit.MILLISECONDS.toHours(diffMs)
    return when {
        diffMs < 0L -> {
            val pastDays = TimeUnit.MILLISECONDS.toDays(-diffMs)
            when {
                pastDays <= 0L -> "Bugün gecikti"
                pastDays == 1L -> "1 gün gecikti"
                else -> "$pastDays gün gecikti"
            }
        }
        diffHours < 24L -> if (diffHours <= 1L) "Yakında" else "$diffHours saat kaldı"
        diffDays == 1L -> "Yarın"
        diffDays < 30L -> "$diffDays gün kaldı"
        else -> "${diffDays / 30L} ay kaldı"
    }
}
