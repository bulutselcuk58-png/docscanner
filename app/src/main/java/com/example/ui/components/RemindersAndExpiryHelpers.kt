package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.DocumentWithPages
import com.example.scanner.DocumentCategory
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.concurrent.TimeUnit

private const val DAY_MILLIS = 86_400_000L

enum class ReminderStatusFilter(val label: String) {
    ALL("Tümü"),
    OVERDUE("Gecikmiş"),
    TODAY("Bugün"),
    UPCOMING("Yaklaşan")
}

enum class ReminderSnoozePreset(val label: String, val deltaMs: Long) {
    TOMORROW("+1 Gün", DAY_MILLIS),
    NEXT_WEEK("+1 Hafta", 7L * DAY_MILLIS)
}

data class ReminderSummaryCounts(
    val total: Int,
    val overdue: Int,
    val today: Int,
    val upcoming: Int
)

fun isSameLocalDay(
    firstMs: Long,
    secondMs: Long,
    timeZone: TimeZone = TimeZone.getDefault()
): Boolean {
    val a = Calendar.getInstance(timeZone).apply { timeInMillis = firstMs }
    val b = Calendar.getInstance(timeZone).apply { timeInMillis = secondMs }
    return a.get(Calendar.YEAR) == b.get(Calendar.YEAR) &&
        a.get(Calendar.DAY_OF_YEAR) == b.get(Calendar.DAY_OF_YEAR)
}

fun computeSnoozedReminderAt(
    currentTriggerAtMs: Long?,
    preset: ReminderSnoozePreset,
    nowMs: Long
): Long {
    val base = if (currentTriggerAtMs != null && currentTriggerAtMs > nowMs) {
        currentTriggerAtMs
    } else {
        nowMs
    }
    return base + preset.deltaMs
}

fun computeReminderCounts(
    docs: List<DocumentWithPages>,
    nowMs: Long,
    timeZone: TimeZone = TimeZone.getDefault()
): ReminderSummaryCounts {
    var overdue = 0
    var today = 0
    var upcoming = 0
    docs.forEach { dwp ->
        val at = dwp.document.reminderAt ?: return@forEach
        when {
            at < nowMs -> overdue++
            isSameLocalDay(at, nowMs, timeZone) -> today++
            else -> upcoming++
        }
    }
    return ReminderSummaryCounts(
        total = docs.size,
        overdue = overdue,
        today = today,
        upcoming = upcoming
    )
}

fun filterReminders(
    docs: List<DocumentWithPages>,
    query: String,
    filter: ReminderStatusFilter,
    nowMs: Long,
    timeZone: TimeZone = TimeZone.getDefault()
): List<DocumentWithPages> {
    val normalizedQuery = normalizeTurkishSearch(query)
    val tokens = normalizedQuery.split(' ').filter { it.isNotBlank() }

    return docs.filter { dwp ->
        val doc = dwp.document
        val at = doc.reminderAt ?: return@filter false
        val matchesStatus = when (filter) {
            ReminderStatusFilter.ALL -> true
            ReminderStatusFilter.OVERDUE -> at < nowMs
            ReminderStatusFilter.TODAY -> at >= nowMs && isSameLocalDay(at, nowMs, timeZone)
            ReminderStatusFilter.UPCOMING -> at >= nowMs && !isSameLocalDay(at, nowMs, timeZone)
        }
        val matchesQuery = tokens.isEmpty() || run {
            val haystack = normalizeTurkishSearch(
                "${doc.title} ${doc.reminderNote} ${doc.tags} ${DocumentCategory.fromKey(doc.categoryKey).label}"
            )
            tokens.all { haystack.contains(it) }
        }
        matchesStatus && matchesQuery
    }.sortedBy { it.document.reminderAt ?: Long.MAX_VALUE }
}

fun filterExpiryDocuments(
    docs: List<DocumentWithPages>,
    query: String
): List<DocumentWithPages> {
    val normalizedQuery = normalizeTurkishSearch(query)
    val tokens = normalizedQuery.split(' ').filter { it.isNotBlank() }
    if (tokens.isEmpty()) return docs

    return docs.filter { dwp ->
        val doc = dwp.document
        val haystack = normalizeTurkishSearch(
            "${doc.title} ${doc.reminderNote} ${doc.tags} ${DocumentCategory.fromKey(doc.categoryKey).label}"
        )
        tokens.all { haystack.contains(it) }
    }
}

fun formatExpirySummaryReport(
    trackedDocs: List<DocumentWithPages>,
    untrackedCount: Int,
    nowMs: Long,
    locale: Locale = Locale.forLanguageTag("tr-TR")
): String = buildString {
    val sorted = trackedDocs
        .filter { it.document.reminderAt != null }
        .sortedBy { it.document.reminderAt ?: Long.MAX_VALUE }
    val expired = sorted.count { (it.document.reminderAt ?: Long.MAX_VALUE) < nowMs }
    val critical = sorted.count {
        val at = it.document.reminderAt ?: 0L
        at >= nowMs && TimeUnit.MILLISECONDS.toDays(at - nowMs) <= 30L
    }
    val fmt = SimpleDateFormat("d MMM yyyy", locale)

    appendLine("docscanner — Son Kullanma ve Süre Özeti")
    appendLine("Takipte: ${sorted.size} | Süresi Dolan: $expired | ≤ 30 Gün: $critical")
    if (untrackedCount > 0) {
        appendLine("Tarih Eksik Öncelikli Belge: $untrackedCount")
    }

    val topItems = sorted.take(10)
    if (topItems.isNotEmpty()) {
        appendLine()
        appendLine("Öne Çıkan Belgeler:")
        topItems.forEach { dwp ->
            val at = dwp.document.reminderAt ?: return@forEach
            val diffDays = TimeUnit.MILLISECONDS.toDays(at - nowMs)
            val status = when {
                at < nowMs -> "${(-diffDays).coerceAtLeast(1)} gün geçti"
                diffDays == 0L -> "Bugün"
                else -> "$diffDays gün kaldı"
            }
            val category = DocumentCategory.fromKey(dwp.document.categoryKey).label
            appendLine("• ${dwp.document.title} ($category) — ${fmt.format(Date(at))} [$status]")
        }
    }
}

@Composable
fun RemindersSearchAndFilterBar(
    query: String,
    selectedFilter: ReminderStatusFilter,
    counts: ReminderSummaryCounts,
    shownCount: Int,
    totalCount: Int,
    hasActiveFilters: Boolean,
    onQueryChange: (String) -> Unit,
    onSelectFilter: (ReminderStatusFilter) -> Unit,
    onResetFilters: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        OutlinedTextField(
            value = query,
            onValueChange = onQueryChange,
            placeholder = {
                Text("Hatırlatıcılarda ara…", style = MaterialTheme.typography.bodyMedium)
            },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Rounded.Search,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            },
            trailingIcon = {
                if (query.isNotEmpty()) {
                    IconButton(
                        onClick = { onQueryChange("") },
                        modifier = Modifier.testTag("reminders_search_clear")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Aramayı temizle"
                        )
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("reminders_search_input")
        )

        LazyRow(
            contentPadding = PaddingValues(horizontal = 2.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(ReminderStatusFilter.entries) { filter ->
                val count = when (filter) {
                    ReminderStatusFilter.ALL -> counts.total
                    ReminderStatusFilter.OVERDUE -> counts.overdue
                    ReminderStatusFilter.TODAY -> counts.today
                    ReminderStatusFilter.UPCOMING -> counts.upcoming
                }
                FilterChip(
                    selected = selectedFilter == filter,
                    onClick = { onSelectFilter(filter) },
                    label = {
                        Text(
                            text = "${filter.label} ($count)",
                            fontWeight = if (selectedFilter == filter) FontWeight.SemiBold else FontWeight.Normal
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = if (filter == ReminderStatusFilter.OVERDUE) {
                            MaterialTheme.colorScheme.errorContainer
                        } else {
                            MaterialTheme.colorScheme.primaryContainer
                        },
                        selectedLabelColor = if (filter == ReminderStatusFilter.OVERDUE) {
                            MaterialTheme.colorScheme.onErrorContainer
                        } else {
                            MaterialTheme.colorScheme.onPrimaryContainer
                        }
                    ),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("reminders_filter_${filter.name.lowercase()}")
                )
            }
        }

        if (hasActiveFilters) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "$shownCount / $totalCount hatırlatıcı gösteriliyor",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                TextButton(
                    onClick = onResetFilters,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("reminders_reset_filters_button")
                ) {
                    Text("Filtreleri temizle")
                }
            }
        }
    }
}
