package com.example.ui.components

import com.example.scanner.DiffChangeType
import com.example.scanner.DiffImportance
import com.example.scanner.DocumentChatMessage
import com.example.scanner.DocumentDiffItem

internal fun diffChangeTypeLabel(type: DiffChangeType): String = when (type) {
    DiffChangeType.MODIFIED -> "Değişen"
    DiffChangeType.ADDED -> "Eklenen"
    DiffChangeType.REMOVED -> "Silinen"
}

internal fun diffImportanceLabel(importance: DiffImportance): String = when (importance) {
    DiffImportance.HIGH -> "Kritik"
    DiffImportance.MEDIUM -> "Orta"
    DiffImportance.LOW -> "Düşük"
}

/**
 * Filters Document Compare diffs using optional change type, importance level, and Turkish-aware search.
 */
fun filterDocumentDiffs(
    changes: List<DocumentDiffItem>,
    activeFilter: DiffChangeType?,
    activeImportance: DiffImportance?,
    query: String
): List<DocumentDiffItem> {
    val normQ = normalizeTurkishSearch(query)
    return changes.filter { item ->
        val typeOk = activeFilter == null || item.changeType == activeFilter
        val impOk = activeImportance == null || item.importance == activeImportance
        val searchOk = normQ.isEmpty() || normalizeTurkishSearch(
            "${item.sectionTitle} ${item.beforeText} ${item.afterText} ${item.impactNote} " +
                "${diffChangeTypeLabel(item.changeType)} ${diffImportanceLabel(item.importance)}"
        ).contains(normQ)
        typeOk && impOk && searchOk
    }
}

/**
 * Formats the currently filtered list of document diffs for one-tap clipboard export.
 */
fun formatFilteredDiffsForCopy(
    docATitle: String,
    docBTitle: String,
    changes: List<DocumentDiffItem>,
    filterLabel: String = ""
): String {
    if (changes.isEmpty()) return ""
    return buildString {
        appendLine("BELGE KARŞILAŞTIRMA FARKLARI (${changes.size} Madde)")
        if (docATitle.isNotBlank() || docBTitle.isNotBlank()) {
            appendLine("Belge A (Eski): ${docATitle.ifBlank { "Belge A" }}")
            appendLine("Belge B (Yeni): ${docBTitle.ifBlank { "Belge B" }}")
        }
        if (filterLabel.isNotBlank()) {
            appendLine("Filtre: $filterLabel")
        }
        appendLine()
        changes.forEachIndexed { idx, item ->
            appendLine("${idx + 1}. [${diffImportanceLabel(item.importance)} • ${diffChangeTypeLabel(item.changeType)}] ${item.sectionTitle}")
            if (item.beforeText.isNotBlank()) {
                appendLine("   Eski: ${item.beforeText.trim()}")
            }
            if (item.afterText.isNotBlank()) {
                appendLine("   Yeni: ${item.afterText.trim()}")
            }
            if (item.impactNote.isNotBlank()) {
                appendLine("   Etki: ${item.impactNote.trim()}")
            }
            if (idx < changes.lastIndex) appendLine()
        }
    }.trim()
}

/**
 * Formats the full Q&A conversation transcript in Document Chat for one-tap clipboard export.
 */
fun formatChatTranscriptForCopy(
    documentTitle: String,
    messages: List<DocumentChatMessage>
): String {
    if (messages.isEmpty()) return ""
    return buildString {
        appendLine("BELGE SOHBET KAYDI")
        if (documentTitle.isNotBlank()) {
            appendLine("Belge: $documentTitle")
        }
        appendLine()
        messages.forEachIndexed { idx, msg ->
            val speaker = if (msg.isUser) "Soru" else "Asistan"
            appendLine("$speaker: ${msg.text.trim()}")
            if (idx < messages.lastIndex) appendLine()
        }
    }.trim()
}

/**
 * Returns the latest user question if the chat ended on a user turn (eligible for retry without duplication).
 */
fun findRetryableChatQuestion(messages: List<DocumentChatMessage>): String? {
    val last = messages.lastOrNull() ?: return null
    if (!last.isUser) return null
    return last.text.trim().takeIf { it.isNotEmpty() }
}
