package com.example.ui.components

import com.example.scanner.AiMeetingMinutesResult
import com.example.scanner.MeetingActionItem
import java.util.Locale

/**
 * Extracts distinct non-blank action-item owners in appearance order,
 * deduplicating Turkish case-insensitively.
 */
fun extractDistinctMeetingOwners(items: List<MeetingActionItem>): List<String> {
    val seen = mutableSetOf<String>()
    val result = mutableListOf<String>()
    items.forEach { item ->
        val clean = item.owner.trim()
        if (clean.isNotEmpty()) {
            val key = clean.lowercase(Locale.forLanguageTag("tr-TR"))
            if (seen.add(key)) {
                result.add(clean)
            }
        }
    }
    return result
}

/**
 * Filters meeting action item indices by completion status
 * (0 = Tümü, 1 = Bekleyen, 2 = Tamamlanan) and optional [selectedOwner].
 */
fun filterMeetingActionIndices(
    items: List<MeetingActionItem>,
    completedIndices: Set<Int>,
    statusFilter: Int,
    selectedOwner: String?
): List<Int> {
    val ownerKey = selectedOwner?.trim()?.lowercase(Locale.forLanguageTag("tr-TR")).orEmpty()
    return items.indices.filter { idx ->
        val statusMatches = when (statusFilter) {
            1 -> idx !in completedIndices
            2 -> idx in completedIndices
            else -> true
        }
        val ownerMatches = if (ownerKey.isEmpty()) {
            true
        } else {
            items[idx].owner.trim().lowercase(Locale.forLanguageTag("tr-TR")) == ownerKey
        }
        statusMatches && ownerMatches
    }
}

/**
 * Formats an [AiMeetingMinutesResult] as clean, shareable Markdown with
 * checklist syntax for action items.
 */
fun formatMeetingMinutesAsMarkdown(
    result: AiMeetingMinutesResult,
    completedIndices: Set<Int>
): String {
    val title = result.title.trim().ifBlank { "Toplantı Notları" }
    return buildString {
        appendLine("# $title")
        val metaLine = buildList {
            result.durationHint.trim().takeIf { it.isNotEmpty() }?.let { add("Süre: $it") }
            result.nextMeetingDate.trim().takeIf { it.isNotEmpty() }?.let { add("Sonraki Toplantı: $it") }
        }.joinToString(" | ")
        if (metaLine.isNotEmpty()) {
            appendLine()
            appendLine("_${metaLine}_")
        }
        if (result.attendees.isNotEmpty()) {
            val cleanAttendees = result.attendees.map { it.trim() }.filter { it.isNotEmpty() }
            if (cleanAttendees.isNotEmpty()) {
                appendLine()
                appendLine("**Katılımcılar:** ${cleanAttendees.joinToString(", ")}")
            }
        }
        if (result.summary.isNotBlank()) {
            appendLine()
            appendLine("## Özet")
            appendLine(result.summary.trim())
        }
        val cleanDecisions = result.decisions.map { it.trim() }.filter { it.isNotEmpty() }
        if (cleanDecisions.isNotEmpty()) {
            appendLine()
            appendLine("## Alınan Kararlar")
            cleanDecisions.forEach { decision ->
                appendLine("- $decision")
            }
        }
        if (result.actionItems.isNotEmpty()) {
            appendLine()
            appendLine("## Yapılacak Görevler")
            result.actionItems.forEachIndexed { idx, item ->
                val mark = if (idx in completedIndices) "x" else " "
                val task = item.task.trim().ifBlank { "Görev ${idx + 1}" }
                val meta = buildList {
                    item.owner.trim().takeIf { it.isNotEmpty() }?.let { add("@$it") }
                    item.dueDate.trim().takeIf { it.isNotEmpty() }?.let { add("Son: $it") }
                }.joinToString(" • ")
                if (meta.isNotEmpty()) {
                    appendLine("- [$mark] $task ($meta)")
                } else {
                    appendLine("- [$mark] $task")
                }
            }
        }
    }.trim()
}
