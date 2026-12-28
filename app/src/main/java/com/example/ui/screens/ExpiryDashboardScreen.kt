package com.example.ui.screens

import android.widget.Toast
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
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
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
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.safeCopyPlainText
import com.example.core.safeSharePlainText
import com.example.data.DocumentWithPages
import com.example.scanner.DocumentCategory
import com.example.ui.components.filterExpiryDocuments
import com.example.ui.components.formatExpirySummaryReport
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.launch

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
    onUpdateExpiryDate: (DocumentWithPages, Long) -> Unit,
    onOpenQuickCommand: () -> Unit = {}
) {
    val context = LocalContext.current
    val clipboard = LocalClipboard.current
    val scope = rememberCoroutineScope()

    var selectedFilter by remember { mutableStateOf(ExpiryFilter.ALL) }
    var searchQuery by remember { mutableStateOf("") }
    var editingDoc by remember { mutableStateOf<DocumentWithPages?>(null) }

    val nowMs = remember { System.currentTimeMillis() }
    val trLocale = remember { Locale.forLanguageTag("tr-TR") }
    val trDateFmt = remember(trLocale) { SimpleDateFormat("d MMM yyyy", trLocale) }

    val trackedDocs = remember(allDocuments) {
        allDocuments.filter { it.document.reminderAt != null }
            .sortedBy { it.document.reminderAt ?: Long.MAX_VALUE }
    }

    val untrackedPriorityDocs = remember(allDocuments, trLocale) {
        val keywords = listOf("pasaport", "sigorta", "kasko", "poliçe", "police", "garanti", "kimlik", "ehliyet", "sözleşme", "sozlesme", "fatura")
        allDocuments.filter { d ->
            if (d.document.reminderAt != null) return@filter false
            val cat = DocumentCategory.fromKey(d.document.categoryKey)
            val titleLower = d.document.title.lowercase(trLocale)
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

    val filteredByStatus = remember(trackedDocs, selectedFilter, nowMs) {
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
    val displayedTracked = remember(filteredByStatus, searchQuery) {
        filterExpiryDocuments(filteredByStatus, searchQuery)
    }
    val displayedUntracked = remember(untrackedPriorityDocs, searchQuery) {
        filterExpiryDocuments(untrackedPriorityDocs, searchQuery)
    }
    val summaryReportText = remember(trackedDocs, untrackedPriorityDocs.size, nowMs, trLocale) {
        formatExpirySummaryReport(
            trackedDocs = trackedDocs,
            untrackedCount = untrackedPriorityDocs.size,
            nowMs = nowMs,
            locale = trLocale
        )
    }

    val showUntracked = selectedFilter == ExpiryFilter.ALL || selectedFilter == ExpiryFilter.UNTRACKED
    val hasActiveFilters = searchQuery.isNotBlank() || selectedFilter != ExpiryFilter.ALL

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
                actions = {
                    IconButton(
                        onClick = {
                            safeSharePlainText(
                                context = context,
                                subject = "docscanner Son Kullanma Özeti",
                                text = summaryReportText,
                                chooserTitle = "Süre Özetini Paylaş",
                                source = "Son Kullanma Özeti Paylaşımı"
                            )
                        },
                        modifier = Modifier.testTag("expiry_topbar_share_button")
                    ) {
                        Icon(Icons.Rounded.Share, contentDescription = "Özeti paylaş")
                    }
                    IconButton(
                        onClick = onOpenQuickCommand,
                        modifier = Modifier.testTag("expiry_dashboard_quick_command_button")
                    ) {
                        Icon(Icons.Rounded.Bolt, contentDescription = "Hızlı komut ve arama")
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
                            color = MaterialTheme.colorScheme.error,
                            modifier = Modifier.weight(1f)
                        )
                        ExpiryStatCard(
                            label = "≤ 30 Gün",
                            count = criticalCount,
                            color = MaterialTheme.colorScheme.tertiary,
                            modifier = Modifier.weight(1f)
                        )
                        ExpiryStatCard(
                            label = "Takipte",
                            count = trackedDocs.size,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                // Report actions strip
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                scope.launch {
                                    safeCopyPlainText(
                                        context = context,
                                        clipboard = clipboard,
                                        label = "Son Kullanma Özeti",
                                        text = summaryReportText,
                                        source = "Son Kullanma Özeti Kopyalama",
                                        onSuccess = {
                                            Toast.makeText(context, "Süre özeti panoya kopyalandı", Toast.LENGTH_SHORT).show()
                                        }
                                    )
                                }
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("expiry_copy_report_button")
                        ) {
                            Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Özeti Kopyala")
                        }
                        OutlinedButton(
                            onClick = {
                                safeSharePlainText(
                                    context = context,
                                    subject = "docscanner Son Kullanma Özeti",
                                    text = summaryReportText,
                                    chooserTitle = "Süre Özetini Paylaş",
                                    source = "Son Kullanma Özeti Paylaşımı"
                                )
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("expiry_share_report_button")
                        ) {
                            Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Özeti Paylaş")
                        }
                    }
                }

                // Search bar
                item {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = {
                            Text("Belgelerde ara…", style = MaterialTheme.typography.bodyMedium)
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.Search,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        },
                        trailingIcon = {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(
                                    onClick = { searchQuery = "" },
                                    modifier = Modifier.testTag("expiry_search_clear")
                                ) {
                                    Icon(Icons.Rounded.Close, contentDescription = "Aramayı temizle")
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("expiry_search_input")
                    )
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
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("expiry_filter_${filter.name.lowercase()}")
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
                            isOverdue -> Triple(MaterialTheme.colorScheme.error, "${(-diffDays).coerceAtLeast(1)} gün geçti", 1f)
                            diffDays == 0L -> Triple(MaterialTheme.colorScheme.error, "Bugün!", 0.98f)
                            diffDays <= 30L -> Triple(MaterialTheme.colorScheme.tertiary, "$diffDays gün kaldı", (1f - diffDays / 30f).coerceIn(0.25f, 0.95f))
                            diffDays <= 90L -> Triple(MaterialTheme.colorScheme.secondary, "$diffDays gün kaldı", (1f - diffDays / 120f).coerceIn(0.15f, 0.65f))
                            else -> Triple(MaterialTheme.colorScheme.primary, "$diffDays gün kaldı", 0.12f)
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

                if (showUntracked && displayedUntracked.isNotEmpty()) {
                    item {
                        Text(
                            text = "Tarih Eklenmesi Önerilenler (${displayedUntracked.size})",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    items(displayedUntracked, key = { "untracked_${it.document.id}" }) { dwp ->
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
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 48.dp)
                                    ) {
                                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("YZ ile Tarih Bul")
                                    }
                                    OutlinedButton(
                                        onClick = { editingDoc = dwp },
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 48.dp)
                                    ) {
                                        Text("Manuel Ekle")
                                    }
                                }
                                OutlinedButton(
                                    onClick = {
                                        val thirtyDaysMs = System.currentTimeMillis() + TimeUnit.DAYS.toMillis(30)
                                        onUpdateExpiryDate(dwp, thirtyDaysMs)
                                    },
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                        .testTag("expiry_quick_remind_${dwp.document.id}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.NotificationsActive,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Hızlı Hatırlatıcı (+30 Gün)")
                                }
                            }
                        }
                    }
                }

                if (displayedTracked.isEmpty() && (!showUntracked || displayedUntracked.isEmpty())) {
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
                                if (hasActiveFilters) {
                                    TextButton(
                                        onClick = {
                                            searchQuery = ""
                                            selectedFilter = ExpiryFilter.ALL
                                        },
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    ) {
                                        Text("Filtreleri temizle")
                                    }
                                }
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
