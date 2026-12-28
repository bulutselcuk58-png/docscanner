package com.example.ui.components

import com.example.scanner.AiExtractedDeadline
import com.example.scanner.CalendarEventHelper
import com.example.scanner.DeadlineEventType
import com.example.scanner.DocumentImageProcessor
import com.example.scanner.DocumentSizeEntry
import com.example.scanner.DuplicateDocumentGroup
import com.example.scanner.StorageHygieneReport
import com.example.scanner.TempCleanupSummary

enum class HygieneSortOption(val label: String) {
    SIZE_DESC("En Büyük"),
    NEWEST("En Yeni"),
    PAGES_DESC("En Çok Sayfa")
}

enum class DeadlineUrgencyFilter(val label: String) {
    ALL("Tümü"),
    CRITICAL("Kritik"),
    UPCOMING("Yaklaşan")
}

fun filterAndSortSizeEntries(
    entries: List<DocumentSizeEntry>,
    query: String,
    sortOption: HygieneSortOption
): List<DocumentSizeEntry> {
    val tokens = normalizeTurkishSearch(query).split(' ').filter { it.isNotBlank() }
    val filtered = if (tokens.isEmpty()) {
        entries
    } else {
        entries.filter { entry ->
            val doc = entry.docWithPages.document
            val haystack = normalizeTurkishSearch("${doc.title} ${doc.tags}")
            tokens.all { haystack.contains(it) }
        }
    }
    return when (sortOption) {
        HygieneSortOption.SIZE_DESC -> filtered.sortedByDescending { it.totalBytes }
        HygieneSortOption.NEWEST -> filtered.sortedByDescending { it.docWithPages.document.updatedAt }
        HygieneSortOption.PAGES_DESC -> filtered.sortedByDescending { it.pageCount }
    }
}

fun filterDuplicateGroups(
    groups: List<DuplicateDocumentGroup>,
    query: String
): List<DuplicateDocumentGroup> {
    val tokens = normalizeTurkishSearch(query).split(' ').filter { it.isNotBlank() }
    if (tokens.isEmpty()) return groups
    return groups.filter { group ->
        val haystack = normalizeTurkishSearch(
            buildString {
                append(group.reason)
                group.documents.forEach { entry ->
                    append(' ')
                    append(entry.docWithPages.document.title)
                    append(' ')
                    append(entry.docWithPages.document.tags)
                }
            }
        )
        tokens.all { haystack.contains(it) }
    }
}

fun formatStorageHygieneReport(
    report: StorageHygieneReport,
    tempSummary: TempCleanupSummary
): String = buildString {
    appendLine("docscanner — Depolama ve Hijyen Özeti")
    appendLine("Toplam Arşiv Boyutu: ${DocumentImageProcessor.formatBytes(report.totalArchiveBytes)}")
    appendLine("Yinelenen Grup Sayısı: ${report.duplicateGroups.size}")
    if (report.totalPotentialSavingsBytes > 0L) {
        appendLine("Kopyalardan Kazanılabilir Alan: ${DocumentImageProcessor.formatBytes(report.totalPotentialSavingsBytes)}")
    }
    appendLine("Geçici Dosya Toplamı: ${DocumentImageProcessor.formatBytes(tempSummary.totalBytes)} (${tempSummary.totalFileCount} dosya)")
    appendLine("• PDF / Çıktı: ${DocumentImageProcessor.formatBytes(tempSummary.exportBytes)}")
    appendLine("• Geçici Tarama: ${DocumentImageProcessor.formatBytes(tempSummary.tempBytes)}")
    appendLine("• Artık Dosya: ${DocumentImageProcessor.formatBytes(tempSummary.orphanBytes)}")
    val top = report.largestDocuments.take(5)
    if (top.isNotEmpty()) {
        appendLine()
        appendLine("En Büyük Belgeler:")
        top.forEach { entry ->
            appendLine("• ${entry.docWithPages.document.title} (${entry.pageCount} sayfa) — ${DocumentImageProcessor.formatBytes(entry.totalBytes)}")
        }
    }
}

fun isCriticalDeadlineType(type: DeadlineEventType): Boolean =
    type == DeadlineEventType.EXPIRY || type == DeadlineEventType.PAYMENT || type == DeadlineEventType.NOTICE

fun filterDeadlineEvents(
    events: List<AiExtractedDeadline>,
    query: String,
    urgency: DeadlineUrgencyFilter
): List<AiExtractedDeadline> {
    val tokens = normalizeTurkishSearch(query).split(' ').filter { it.isNotBlank() }
    return events.filter { ev ->
        val matchesUrgency = when (urgency) {
            DeadlineUrgencyFilter.ALL -> true
            DeadlineUrgencyFilter.CRITICAL -> isCriticalDeadlineType(ev.eventType)
            DeadlineUrgencyFilter.UPCOMING -> !isCriticalDeadlineType(ev.eventType)
        }
        val matchesQuery = tokens.isEmpty() || run {
            val haystack = normalizeTurkishSearch(
                "${ev.title} ${ev.notes} ${ev.eventType.label} ${ev.dateIso} ${CalendarEventHelper.formatDisplayDate(ev.dateIso)}"
            )
            tokens.all { haystack.contains(it) }
        }
        matchesUrgency && matchesQuery
    }
}

fun formatDeadlinesSummaryReport(
    documentTitle: String,
    events: List<AiExtractedDeadline>
): String = buildString {
    appendLine("docscanner — Son Tarih Özeti")
    if (documentTitle.isNotBlank()) {
        appendLine("Belge: $documentTitle")
    }
    val criticalCount = events.count { isCriticalDeadlineType(it.eventType) }
    appendLine("Toplam Tarih: ${events.size} | Kritik: $criticalCount")
    if (events.isNotEmpty()) {
        appendLine()
        events.forEach { ev ->
            val dateDisplay = CalendarEventHelper.formatDisplayDate(ev.dateIso)
            val timeSuffix = if (ev.timeText.isNotBlank()) " ${ev.timeText}" else ""
            append("• [${ev.eventType.label}] ${ev.title} — $dateDisplay$timeSuffix")
            if (ev.notes.isNotBlank()) append(" (${ev.notes})")
            appendLine()
        }
    }
}
