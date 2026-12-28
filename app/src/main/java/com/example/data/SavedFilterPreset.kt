package com.example.data

import com.example.scanner.DateFilter
import com.example.scanner.DocumentCategory
import java.net.URLDecoder
import java.net.URLEncoder
import java.util.Locale

data class SavedFilterPreset(
    val id: String,
    val name: String,
    val query: String = "",
    val categoryKey: String = DocumentCategory.ALL.key,
    val dateFilter: DateFilter = DateFilter.ALL,
    val favoritesOnly: Boolean = false,
    val selectedTag: String? = null,
    val searchOcrOnly: Boolean = false
) {
    val category: DocumentCategory
        get() = DocumentCategory.entries.firstOrNull {
            it.key.equals(categoryKey, ignoreCase = true)
        } ?: DocumentCategory.ALL

    val hasAnyCriteria: Boolean
        get() = query.isNotBlank() ||
            category != DocumentCategory.ALL ||
            dateFilter != DateFilter.ALL ||
            favoritesOnly ||
            !selectedTag.isNullOrBlank() ||
            searchOcrOnly
}

private fun encodeField(raw: String): String = URLEncoder.encode(raw, "UTF-8")

private fun decodeField(encoded: String): String =
    runCatching { URLDecoder.decode(encoded, "UTF-8") }.getOrDefault(encoded)

fun encodeSavedFilterPresets(presets: List<SavedFilterPreset>): String {
    return presets.take(12).joinToString("\n") { p ->
        listOf(
            encodeField(p.id.trim()),
            encodeField(p.name.trim().take(36)),
            encodeField(p.query.trim().take(80)),
            p.category.key,
            p.dateFilter.name,
            p.favoritesOnly.toString(),
            encodeField(p.selectedTag.orEmpty().trim().take(36)),
            p.searchOcrOnly.toString()
        ).joinToString("|")
    }
}

fun decodeSavedFilterPresets(raw: String?): List<SavedFilterPreset> {
    if (raw.isNullOrBlank()) return emptyList()
    return raw.lineSequence()
        .map { it.trim() }
        .filter { it.isNotEmpty() }
        .mapNotNull { line ->
            val parts = line.split("|")
            if (parts.size < 8) return@mapNotNull null
            val id = decodeField(parts[0]).trim().ifBlank { return@mapNotNull null }
            val name = decodeField(parts[1]).trim().take(36).ifBlank { return@mapNotNull null }
            val query = decodeField(parts[2]).trim().take(80)
            val category = DocumentCategory.entries.firstOrNull {
                it.key.equals(parts[3].trim(), ignoreCase = true)
            } ?: DocumentCategory.ALL
            val dateFilter = runCatching { DateFilter.valueOf(parts[4].trim()) }
                .getOrDefault(DateFilter.ALL)
            val favoritesOnly = parts[5].trim().toBooleanStrictOrNull() ?: false
            val tag = decodeField(parts[6]).trim().take(36).takeIf { it.isNotEmpty() }
            val searchOcrOnly = parts[7].trim().toBooleanStrictOrNull() ?: false
            SavedFilterPreset(
                id = id,
                name = name,
                query = query,
                categoryKey = category.key,
                dateFilter = dateFilter,
                favoritesOnly = favoritesOnly,
                selectedTag = tag,
                searchOcrOnly = searchOcrOnly
            )
        }
        .distinctBy { it.id }
        .take(12)
        .toList()
}

fun upsertSavedFilterPreset(
    current: List<SavedFilterPreset>,
    preset: SavedFilterPreset,
    maxItems: Int = 12
): List<SavedFilterPreset> {
    val cleanName = preset.name.trim().take(36)
    if (cleanName.isBlank() || preset.id.isBlank()) return current
    val normalizedName = cleanName.lowercase(Locale.forLanguageTag("tr-TR"))
    val cleaned = preset.copy(
        name = cleanName,
        query = preset.query.trim().take(80),
        selectedTag = preset.selectedTag?.trim()?.take(36)?.takeIf { it.isNotEmpty() }
    )
    val rest = current.filterNot {
        it.id == cleaned.id || it.name.trim().lowercase(Locale.forLanguageTag("tr-TR")) == normalizedName
    }
    return (listOf(cleaned) + rest).take(maxItems)
}

fun removeSavedFilterPreset(
    current: List<SavedFilterPreset>,
    presetId: String
): List<SavedFilterPreset> {
    if (presetId.isBlank()) return current
    return current.filterNot { it.id == presetId }
}

fun doesSavedFilterPresetMatch(
    preset: SavedFilterPreset,
    query: String,
    category: DocumentCategory,
    dateFilter: DateFilter,
    favoritesOnly: Boolean,
    selectedTag: String?,
    searchOcrOnly: Boolean
): Boolean {
    val tr = Locale.forLanguageTag("tr-TR")
    val qMatch = preset.query.trim().lowercase(tr) == query.trim().lowercase(tr)
    val catMatch = preset.category == category
    val dateMatch = preset.dateFilter == dateFilter
    val favMatch = preset.favoritesOnly == favoritesOnly
    val tagA = preset.selectedTag.orEmpty().trim().lowercase(tr)
    val tagB = selectedTag.orEmpty().trim().lowercase(tr)
    val tagMatch = tagA == tagB
    val ocrMatch = preset.searchOcrOnly == searchOcrOnly
    return qMatch && catMatch && dateMatch && favMatch && tagMatch && ocrMatch
}

fun formatSavedFilterPresetSummary(preset: SavedFilterPreset): String {
    val parts = buildList {
        if (preset.query.isNotBlank()) add("\"${preset.query.trim()}\"")
        if (preset.category != DocumentCategory.ALL) add(preset.category.label)
        if (preset.dateFilter != DateFilter.ALL) add(preset.dateFilter.label)
        if (preset.favoritesOnly) add("Favoriler")
        if (!preset.selectedTag.isNullOrBlank()) add("#${preset.selectedTag}")
        if (preset.searchOcrOnly) add("OCR")
    }
    return if (parts.isEmpty()) "Tüm belgeler" else parts.joinToString(" • ")
}

/**
 * Merges newly extracted single-page OCR text into the document's combined extractedText.
 * Replaces existing section for that page if present, or appends cleanly.
 */
fun mergeSinglePageOcrText(
    existingDocText: String,
    pageNumber: Int,
    totalPages: Int,
    pageText: String
): String {
    val cleanPageText = pageText.trim()
    if (cleanPageText.isEmpty()) return existingDocText
    val cleanExisting = existingDocText.trim()
    if (cleanExisting.isEmpty()) {
        return if (totalPages <= 1) cleanPageText else "— Sayfa $pageNumber —\n$cleanPageText"
    }
    if (totalPages <= 1) {
        return cleanPageText
    }
    val header = "— Sayfa $pageNumber —"
    val newSection = "$header\n$cleanPageText"
    val sectionRegex = Regex(
        pattern = "(?s)" + Regex.escape(header) + "\\R.*?(?=\\R{2}— Sayfa \\d+ —|\\z)"
    )
    return if (sectionRegex.containsMatchIn(cleanExisting)) {
        sectionRegex.replace(cleanExisting) { Regex.escapeReplacement(newSection) }
    } else {
        "$cleanExisting\n\n$newSection"
    }
}
