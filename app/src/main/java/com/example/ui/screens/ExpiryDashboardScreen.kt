package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.DocumentWithPages
import com.example.scanner.DocumentCategory
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

private enum class ExpiryFilter(val label: String) {
    ALL("Tümü"),
    EXPIRED("Süresi Doldu"),
    CRITICAL("≤ 30 Gün"),
    UPCOMING("≤ 90 Gün"),
    UNTRACKED("Tarih Eksik")
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ExpiryDashboardScreen(
    allDocuments: List<DocumentWithPages>,
    onBack: () -> Unit,
    onOpenDocument: (Long) -> Unit,
    onScanDeadlinesWithAi: (DocumentWithPages) -> Unit,
    onAddToCalendar: (DocumentWithPages) -> Unit,
    onUpdateExpiryDate: (DocumentWithPages, Long) -> Unit
) {
    var selectedFilter by remember { mutableStateOf(ExpiryFilter.ALL) }
    var editingDoc by remember { mutableStateOf<DocumentWithPages?>(null) }

    val nowMs = remember { System.currentTimeMillis() }
    val trDateFmt = remember { SimpleDateFormat("d MMM yyyy", Locale("tr", "TR")) }

    val trackedDocs = remember(allDocuments) {
        allDocuments.filter { it.document.reminderAt != null }
            .sortedBy { it.document.reminderAt ?: Long.MAX_VALUE }
    }

    val untrackedPriorityDocs = remember(allDocuments) {
        val keywords = listOf("pasaport", "sigorta", "kasko", "poliçe", "police", "garanti", "kimlik", "ehliyet", "sözleşme", "sozlesme", "fatura")
        allDocuments.filter { d ->
            if (d.document.reminderAt != null) return@filter false
            val cat = DocumentCategory.fromKey(d.document.categoryKey)
            val titleLower = d.document.title.lowercase(Locale("tr", "TR"))
            cat == DocumentCategory.ID || cat == DocumentCategory.CONTRACT || cat == DocumentCategory.INVOICE ||
                keywords.any { it in titleLower }
        }
    }

    val expiredCount = remember(trackedDocs, nowMs) {
        trackedDocs.count { (it.document.reminderAt ?: Long.MAX_VALUE) < nowMs }
    }
    val criticalCount = remember(trackedDocs, nowMs) {
        trackedDocs.count {
            val diffDays = TimeUnit.MILLISECONDS.toDays((it.document.reminderAt ?: 0L) - nowMs)
            (it.document.reminderAt ?: 0L) >= nowMs && diffDays <= 30L
        }
    }

    val displayedTracked = remember(trackedDocs, selectedFilter, nowMs) {
        when (selectedFilter) {
            ExpiryFilter.ALL -> trackedDocs
            ExpiryFilter.EXPIRED -> trackedDocs.filter { (it.document.reminderAt ?: Long.MAX_VALUE) < nowMs }
            ExpiryFilter.CRITICAL -> trackedDocs.filter {
                val at = it.document.reminderAt ?: 0L
                at >= nowMs && TimeUnit.MILLISECONDS.toDays(at - nowMs) <= 30L
            }
            ExpiryFilter.UPCOMING -> trackedDocs.filter {
                val at = it.document.reminderAt ?: 0L
                at >= nowMs && TimeUnit.MILLISECONDS.toDays(at - nowMs) <= 90L
            }
            ExpiryFilter.UNTRACKED -> emptyList()
        }
    }

    val showUntracked = selectedFilter == ExpiryFilter.ALL || selectedFilter == ExpiryFilter.UNTRACKED

    BackHandler { onBack() }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "Son Kullanma Panosu",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Pasaport, sigorta, garanti ve sözleşme süreleri",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("expiry_dashboard_back_button")
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Geri")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 620.dp),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Summary strip
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        ExpiryStatCard(
                            label = "Süresi Doldu",
                            count = expiredCount,
                            color = Color(0xFFDC2626),
                            modifier = Modifier.weight(1f)
                        )
                        ExpiryStatCard(
                            label = "≤ 30 Gün",
                            count = criticalCount,
                            color = Color(0xFFB45309),
                            modifier = Modifier.weight(1f)
                        )
                        ExpiryStatCard(
                            label = "Takipte",
                            count = trackedDocs.size,
                            color = Color(0xFF0F766E),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                // Filters
                item {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        ExpiryFilter.entries.forEach { filter ->
                            FilterChip(
                                selected = selectedFilter == filter,
                                onClick = { selectedFilter = filter },
                                label = { Text(filter.label) },
                                modifier = Modifier.testTag("expiry_filter_${filter.name.lowercase()}")
                            )
                        }
                    }
                }

                if (displayedTracked.isNotEmpty()) {
                    item {
                        Text(
                            text = "Takip Edilen Belgeler (${displayedTracked.size})",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    items(displayedTracked, key = { "tracked_${it.document.id}" }) { dwp ->
                        val at = dwp.document.reminderAt ?: nowMs
                        val diffDays = TimeUnit.MILLISECONDS.toDays(at - nowMs)
                        val isOverdue = at < nowMs
                        val (accent, badgeText, progress) = when {
                            isOverdue -> Triple(Color(0xFFDC2626), "${(-diffDays).coerceAtLeast(1)} gün geçti", 1f)
                            diffDays == 0L -> Triple(Color(0xFFDC2626), "Bugün!", 0.98f)
                            diffDays <= 30L -> Triple(Color(0xFFB45309), "$diffDays gün kaldı", (1f - diffDays / 30f).coerceIn(0.25f, 0.95f))
                            diffDays <= 90L -> Triple(Color(0xFF2563EB), "$diffDays gün kaldı", (1f - diffDays / 120f).coerceIn(0.15f, 0.65f))
                            else -> Triple(Color(0xFF0F766E), "$diffDays gün kaldı", 0.12f)
                        }
                        val cat = DocumentCategory.fromKey(dwp.document.categoryKey)

                        Surface(
                            onClick = { onOpenDocument(dwp.document.id) },
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, accent.copy(alpha = 0.30f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("expiry_tracked_card_${dwp.document.id}")
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(40.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(accent.copy(alpha = 0.14f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = when {
                                                isOverdue -> Icons.Rounded.WarningAmber
                                                diffDays <= 30L -> Icons.Rounded.Schedule
                                                else -> Icons.Rounded.CheckCircle
                                            },
                                            contentDescription = null,
                                            tint = accent,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = dwp.document.title,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${cat.label} • ${trDateFmt.format(Date(at))}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = accent.copy(alpha = 0.14f)
                                    ) {
                                        Text(
                                            text = badgeText,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = accent,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                }

                                if (dwp.document.reminderNote.isNotBlank()) {
                                    Text(
                                        text = dwp.document.reminderNote,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }

                                LinearProgressIndicator(
                                    progress = { progress },
                                    color = accent,
                                    trackColor = accent.copy(alpha = 0.12f),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
                                        .clip(RoundedCornerShape(3.dp))
                                )

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    OutlinedButton(
                                        onClick = { onAddToCalendar(dwp) },
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(Icons.Rounded.CalendarMonth, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Takvime Ekle")
                                    }
                                    OutlinedButton(
                                        onClick = { editingDoc = dwp },
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text("Tarihi Değiştir")
                                    }
                                }
                            }
                        }
                    }
                }

                if (showUntracked && untrackedPriorityDocs.isNotEmpty()) {
                    item {
                        Text(
                            text = "Tarih Eklenmesi Önerilenler (${untrackedPriorityDocs.size})",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    items(untrackedPriorityDocs, key = { "untracked_${it.document.id}" }) { dwp ->
                        val cat = DocumentCategory.fromKey(dwp.document.categoryKey)
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Description,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = dwp.document.title,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${cat.label} • Son kullanma tarihi atanmamış",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Button(
                                        onClick = { onScanDeadlinesWithAi(dwp) },
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("YZ ile Tarih Bul")
                                    }
                                    OutlinedButton(
                                        onClick = { editingDoc = dwp },
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text("Manuel Ekle")
                                    }
                                }
                            }
                        }
                    }
                }

                if (displayedTracked.isEmpty() && (!showUntracked || untrackedPriorityDocs.isEmpty())) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CalendarMonth,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(34.dp)
                                )
                                Text(
                                    text = "Bu görünümde takip edilen belge yok.",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = "Bir belgeden 'Son Tarih & Takvim' ile otomatik tarih çıkarıp buraya ekleyebilirsiniz.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                item { Spacer(modifier = Modifier.height(16.dp)) }
            }
        }
    }

    editingDoc?.let { target ->
        val pickerState = rememberDatePickerState(
            initialSelectedDateMillis = target.document.reminderAt ?: (System.currentTimeMillis() + TimeUnit.DAYS.toMillis(30))
        )
        DatePickerDialog(
            onDismissRequest = { editingDoc = null },
            confirmButton = {
                TextButton(
                    onClick = {
                        pickerState.selectedDateMillis?.let { millis ->
                            onUpdateExpiryDate(target, millis)
                        }
                        editingDoc = null
                    }
                ) { Text("Kaydet") }
            },
            dismissButton = {
                TextButton(onClick = { editingDoc = null }) { Text("İptal") }
            }
        ) {
            DatePicker(state = pickerState)
        }
    }
}

@Composable
private fun ExpiryStatCard(
    label: String,
    count: Int,
    color: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = color.copy(alpha = 0.10f),
        border = BorderStroke(1.dp, color.copy(alpha = 0.25f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = count.toString(),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.ExtraBold,
                color = color
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
