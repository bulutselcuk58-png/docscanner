package com.example.ui.components

import com.example.scanner.AiContractClause
import com.example.scanner.ContractClauseSeverity

/**
 * Risk-level filter options for reviewing long contract analyses.
 */
enum class ContractClauseFilter(val label: String) {
    ALL("Tümü"),
    CRITICAL("Kritik Risk"),
    WARNING("Dikkat"),
    INFO("Bilgi")
}

data class IndexedContractClause(
    val originalIndex: Int,
    val clause: AiContractClause
)

data class ContractSeverityCounts(
    val total: Int,
    val critical: Int,
    val warning: Int,
    val info: Int
)

fun computeContractSeverityCounts(clauses: List<AiContractClause>): ContractSeverityCounts {
    var critical = 0
    var warning = 0
    var info = 0
    clauses.forEach { clause ->
        when (clause.severity) {
            ContractClauseSeverity.CRITICAL -> critical++
            ContractClauseSeverity.WARNING -> warning++
            ContractClauseSeverity.INFO -> info++
        }
    }
    return ContractSeverityCounts(
        total = clauses.size,
        critical = critical,
        warning = warning,
        info = info
    )
}

/**
 * Filters contract clauses by [severityFilter] and Turkish case-/diacritic-insensitive
 * [searchQuery] while preserving each clause's original index so revision drafts stay mapped.
 */
fun filterContractClauses(
    clauses: List<AiContractClause>,
    severityFilter: ContractClauseFilter,
    searchQuery: String
): List<IndexedContractClause> {
    val cleanQuery = normalizeTurkishSearch(searchQuery.trim())
    return clauses.mapIndexedNotNull { index, clause ->
        val matchesSeverity = when (severityFilter) {
            ContractClauseFilter.ALL -> true
            ContractClauseFilter.CRITICAL -> clause.severity == ContractClauseSeverity.CRITICAL
            ContractClauseFilter.WARNING -> clause.severity == ContractClauseSeverity.WARNING
            ContractClauseFilter.INFO -> clause.severity == ContractClauseSeverity.INFO
        }
        if (!matchesSeverity) return@mapIndexedNotNull null

        val matchesQuery = if (cleanQuery.isEmpty()) {
            true
        } else {
            normalizeTurkishSearch(clause.title).contains(cleanQuery) ||
                normalizeTurkishSearch(clause.excerpt).contains(cleanQuery) ||
                normalizeTurkishSearch(clause.explanation).contains(cleanQuery) ||
                normalizeTurkishSearch(clause.recommendation).contains(cleanQuery)
        }
        if (!matchesQuery) return@mapIndexedNotNull null

        IndexedContractClause(originalIndex = index, clause = clause)
    }
}

/**
 * Formats a concise Turkish plain-text report for a subset of contract clauses
 * (e.g., high-risk/critical items only or the currently filtered list).
 */
fun formatContractClausesForCopy(
    documentTitle: String,
    clauses: List<AiContractClause>,
    heading: String = "Kritik Riskli Sözleşme Maddeleri"
): String {
    if (clauses.isEmpty()) return ""
    val title = documentTitle.trim().ifBlank { "Sözleşme" }
    return buildString {
        appendLine("$heading — $title (${clauses.size})")
        appendLine()
        clauses.forEachIndexed { idx, clause ->
            appendLine("${idx + 1}. [${clause.severity.label}] ${clause.title.trim()}")
            if (clause.excerpt.isNotBlank()) {
                appendLine("   Metin: \"${clause.excerpt.trim()}\"")
            }
            if (clause.explanation.isNotBlank()) {
                appendLine("   Risk: ${clause.explanation.trim()}")
            }
            if (clause.recommendation.isNotBlank()) {
                appendLine("   Öneri: ${clause.recommendation.trim()}")
            }
            if (idx < clauses.lastIndex) appendLine()
        }
    }.trim()
}

fun formatHighRiskClausesForCopy(
    documentTitle: String,
    clauses: List<AiContractClause>
): String {
    val critical = clauses.filter { it.severity == ContractClauseSeverity.CRITICAL }
    return formatContractClausesForCopy(
        documentTitle = documentTitle,
        clauses = critical,
        heading = "Kritik Riskli Sözleşme Maddeleri"
    )
}
