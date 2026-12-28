package com.example.ui.components

import com.example.scanner.AnomalySeverity
import com.example.scanner.DocumentAnomalyFinding

enum class StudyCardFilterMode(val label: String) {
    ALL("Tümü"),
    UNMASTERED("Tekrar Gereken"),
    HARD_ONLY("Zorlandıklarım")
}

data class StudyMasterySummary(
    val totalCount: Int,
    val knownCount: Int,
    val hardCount: Int,
    val unmasteredCount: Int
)

/**
 * Filters anomaly findings by severity, review status (0=All, 1=Open/Unreviewed, 2=Reviewed),
 * and Turkish-aware search across title, category label, amount, evidence quote, explanation, and advice.
 */
fun filterAnomalyFindings(
    findings: List<DocumentAnomalyFinding>,
    reviewedIds: Set<String>,
    selectedSeverity: AnomalySeverity?,
    reviewFilter: Int,
    query: String
): List<DocumentAnomalyFinding> {
    val needle = normalizeTurkishSearch(query)
    return findings.filter { f ->
        val sevOk = selectedSeverity == null || f.severity == selectedSeverity
        val revOk = when (reviewFilter) {
            1 -> f.id !in reviewedIds
            2 -> f.id in reviewedIds
            else -> true
        }
        val queryOk = needle.isEmpty() || normalizeTurkishSearch(
            "${f.title} ${f.category.label} ${f.amountOrImpact} ${f.evidenceQuote} ${f.explanation} ${f.actionAdvice}"
        ).contains(needle)
        sevOk && revOk && queryOk
    }
}

/**
 * Summarizes flashcard mastery status across all cards in a study pack.
 */
fun computeFlashcardProgressStats(
    totalCount: Int,
    masteryMap: Map<Int, Boolean>
): StudyMasterySummary {
    val safeTotal = totalCount.coerceAtLeast(0)
    var known = 0
    var hard = 0
    for (idx in 0 until safeTotal) {
        when (masteryMap[idx]) {
            true -> known++
            false -> hard++
            null -> Unit
        }
    }
    return StudyMasterySummary(
        totalCount = safeTotal,
        knownCount = known,
        hardCount = hard,
        unmasteredCount = (safeTotal - known).coerceAtLeast(0)
    )
}

/**
 * Returns original flashcard indices matching the selected [StudyCardFilterMode].
 */
fun filterFlashcardIndices(
    totalCount: Int,
    masteryMap: Map<Int, Boolean>,
    mode: StudyCardFilterMode
): List<Int> {
    val safeTotal = totalCount.coerceAtLeast(0)
    return (0 until safeTotal).filter { idx ->
        when (mode) {
            StudyCardFilterMode.ALL -> true
            StudyCardFilterMode.UNMASTERED -> masteryMap[idx] != true
            StudyCardFilterMode.HARD_ONLY -> masteryMap[idx] == false
        }
    }
}

/**
 * Turkish-aware search matching for Multi-Document Briefing document selection.
 */
fun matchesBriefingDocSearch(
    title: String,
    categoryLabel: String,
    query: String
): Boolean {
    val needle = normalizeTurkishSearch(query)
    if (needle.isEmpty()) return true
    return normalizeTurkishSearch("$title $categoryLabel").contains(needle)
}

/**
 * Formats a concise Turkish executive summary + numbered action plan for quick copy in Multi-Doc Briefing.
 */
fun formatBriefingSummaryAndActions(
    title: String,
    executiveSummary: String,
    actionPlan: List<String>
): String {
    val cleanTitle = title.trim().ifBlank { "Yönetici Brifingi" }
    val cleanSummary = executiveSummary.trim()
    val cleanActions = actionPlan.map { it.trim() }.filter { it.isNotEmpty() }
    if (cleanSummary.isEmpty() && cleanActions.isEmpty()) return ""
    return buildString {
        appendLine(cleanTitle)
        if (cleanSummary.isNotEmpty()) {
            appendLine()
            appendLine(cleanSummary)
        }
        if (cleanActions.isNotEmpty()) {
            appendLine()
            appendLine("Önerilen Aksiyonlar (${cleanActions.size}):")
            cleanActions.forEachIndexed { idx, action ->
                appendLine("${idx + 1}. $action")
            }
        }
    }.trim()
}
