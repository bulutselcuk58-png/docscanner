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
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.EditCalendar
import androidx.compose.material.icons.rounded.EventAvailable
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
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
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RemindersScreen(
    reminderDocs: List<DocumentWithPages>,
    onBack: () -> Unit,
    onOpenDocument: (Long) -> Unit,
    onMarkDone: (DocumentWithPages) -> Unit,
    onClearReminder: (DocumentWithPages) -> Unit
) {
    val now = remember { System.currentTimeMillis() }
    val overdueDocs = remember(reminderDocs, now) {
        reminderDocs.filter { (it.document.reminderAt ?: Long.MAX_VALUE) < now }
            .sortedBy { it.document.reminderAt ?: Long.MAX_VALUE }
    }
    val upcomingDocs = remember(reminderDocs, now) {
        reminderDocs.filter { (it.document.reminderAt ?: 0L) >= now }
            .sortedBy { it.document.reminderAt ?: Long.MAX_VALUE }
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
                        totalCount = reminderDocs.size,
                        overdueCount = overdueDocs.size,
                        upcomingCount = upcomingDocs.size
                    )
                }

                if (overdueDocs.isNotEmpty()) {
                    item {
                        SectionTitleRow(
                            title = "Süresi Geçenler",
                            count = overdueDocs.size,
                            isOverdue = true
                        )
                    }
                    items(overdueDocs, key = { "overdue_${it.document.id}" }) { doc ->
                        ReminderItemCard(
                            docWithPages = doc,
                            isOverdue = true,
                            nowMs = now,
                            onOpen = { onOpenDocument(doc.document.id) },
                            onMarkDone = { onMarkDone(doc) },
                            onClear = { onClearReminder(doc) }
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
                            onClear = { onClearReminder(doc) }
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
    onClear: () -> Unit
) {
    val context = LocalContext.current
    val doc = docWithPages.document
    val reminderAt = doc.reminderAt ?: nowMs
    val dateFormat = remember { SimpleDateFormat("dd MMM yyyy, HH:mm", Locale("tr", "TR")) }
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
