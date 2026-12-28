package com.example.ui.components

import com.example.scanner.ExtractedFormField

data class TextStats(
    val wordCount: Int,
    val charCount: Int,
    val lineCount: Int
)

/**
 * Computes word, character (non-whitespace-trimmed length), and non-empty line counts
 * for extracted handwriting or OCR text.
 */
fun computeTextStats(text: String): TextStats {
    val trimmed = text.trim()
    if (trimmed.isEmpty()) return TextStats(wordCount = 0, charCount = 0, lineCount = 0)
    val words = trimmed.split(Regex("\\s+")).count { it.isNotBlank() }
    val lines = text.lines().count { it.isNotBlank() }
    return TextStats(wordCount = words, charCount = trimmed.length, lineCount = lines)
}

/**
 * Formats a concise Turkish stats chip label from [TextStats].
 */
fun formatTextStatsChip(stats: TextStats): String {
    return "${stats.wordCount} kelime • ${stats.charCount} karakter • ${stats.lineCount} satır"
}

/**
 * Counts Turkish-folded non-overlapping occurrences of [query] inside [text].
 */
fun countTurkishSearchMatches(text: String, query: String): Int {
    val needle = normalizeTurkishSearch(query)
    if (needle.isEmpty()) return 0
    val haystack = normalizeTurkishSearch(text)
    if (haystack.isEmpty()) return 0
    var count = 0
    var start = 0
    while (start <= haystack.length - needle.length) {
        val found = haystack.indexOf(needle, startIndex = start)
        if (found < 0) break
        count++
        start = found + needle.length
    }
    return count
}

/**
 * Returns non-empty lines matching [query] using Turkish-aware case folding.
 */
fun filterMatchingLinesTurkish(text: String, query: String): List<String> {
    val needle = normalizeTurkishSearch(query)
    if (needle.isEmpty()) return emptyList()
    return text.lines()
        .map { it.trim() }
        .filter { it.isNotEmpty() && normalizeTurkishSearch(it).contains(needle) }
}

/**
 * Filters extracted form fields using Turkish-aware matching on both label and value.
 */
fun filterFormFieldsTurkish(fields: List<ExtractedFormField>, query: String): List<ExtractedFormField> {
    val needle = normalizeTurkishSearch(query)
    if (needle.isEmpty()) return fields
    return fields.filter { field ->
        normalizeTurkishSearch("${field.label} ${field.value}").contains(needle)
    }
}

private fun escapeFormCsvCell(value: String): String {
    val needsQuotes = value.contains(',') || value.contains('"') || value.contains('\n') || value.contains('\r')
    return if (needsQuotes) "\"" + value.replace("\"", "\"\"") + "\"" else value
}

/**
 * Formats extracted form fields as RFC-4180 CSV text ("Alan,Değer") for one-tap clipboard copy.
 */
fun formatFormFieldsAsCsv(
    documentType: String,
    primaryPairs: List<Pair<String, String>>,
    fields: List<ExtractedFormField>
): String {
    val rows = buildList {
        if (documentType.isNotBlank()) add("Belge Türü" to documentType.trim())
        primaryPairs.forEach { (k, v) -> if (v.isNotBlank()) add(k.trim() to v.trim()) }
        fields.forEach { f ->
            if (f.label.isNotBlank() || f.value.isNotBlank()) {
                add(f.label.trim() to f.value.trim())
            }
        }
    }
    if (rows.isEmpty()) return ""
    return buildString {
        appendLine("Alan,Değer")
        rows.forEach { (label, value) ->
            appendLine("${escapeFormCsvCell(label)},${escapeFormCsvCell(value)}")
        }
    }.trimEnd()
}

/**
 * Turkish-aware case-insensitive substring check for Bilingual Translate sections & glossary terms.
 */
fun matchesBilingualQueryTurkish(query: String, vararg fields: String): Boolean {
    val needle = normalizeTurkishSearch(query)
    if (needle.isEmpty()) return true
    return fields.any { normalizeTurkishSearch(it).contains(needle) }
}
