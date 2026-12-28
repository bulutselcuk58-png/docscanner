package com.example.ui.components

import com.example.scanner.AiLabeledValue
import com.example.scanner.PlainLanguageExampleItem

enum class PlainRiskFilter(val label: String) {
    ALL("Tümü"),
    HIGH("Yüksek"),
    MEDIUM("Orta"),
    INFO("Bilgi")
}

/**
 * Filters labeled key-entity pairs using Turkish-aware case folding on both label and value.
 */
fun filterLabeledEntitiesTurkish(
    items: List<AiLabeledValue>,
    query: String
): List<AiLabeledValue> {
    val needle = normalizeTurkishSearch(query)
    if (needle.isEmpty()) return items
    return items.filter { item ->
        normalizeTurkishSearch("${item.context} ${item.value}").contains(needle)
    }
}

/**
 * Filters string-chip entity lists (people, organizations, locations) using Turkish-aware matching.
 */
fun filterTextEntitiesTurkish(
    items: List<String>,
    query: String
): List<String> {
    val needle = normalizeTurkishSearch(query)
    if (needle.isEmpty()) return items
    return items.filter { normalizeTurkishSearch(it).contains(needle) }
}

/**
 * Classifies a plain-language example's riskLevel string into a strongly typed [PlainRiskFilter].
 */
fun classifyPlainLanguageRisk(riskLevel: String): PlainRiskFilter {
    return when (riskLevel.trim().uppercase()) {
        "YUKSEK", "HIGH" -> PlainRiskFilter.HIGH
        "BILGI", "INFO", "LOW", "DUSUK" -> PlainRiskFilter.INFO
        else -> PlainRiskFilter.MEDIUM
    }
}

/**
 * Filters plain-language example items by selected [PlainRiskFilter].
 */
fun filterPlainLanguageExamplesByRisk(
    items: List<PlainLanguageExampleItem>,
    filter: PlainRiskFilter
): List<PlainLanguageExampleItem> {
    if (filter == PlainRiskFilter.ALL) return items
    return items.filter { classifyPlainLanguageRisk(it.riskLevel) == filter }
}

/**
 * Counts plain-language examples per [PlainRiskFilter] bucket for live filter chip badges.
 */
fun countPlainLanguageExamplesByRisk(
    items: List<PlainLanguageExampleItem>
): Map<PlainRiskFilter, Int> {
    val counts = mutableMapOf(
        PlainRiskFilter.ALL to items.size,
        PlainRiskFilter.HIGH to 0,
        PlainRiskFilter.MEDIUM to 0,
        PlainRiskFilter.INFO to 0
    )
    items.forEach { item ->
        val bucket = classifyPlainLanguageRisk(item.riskLevel)
        counts[bucket] = (counts[bucket] ?: 0) + 1
    }
    return counts
}
