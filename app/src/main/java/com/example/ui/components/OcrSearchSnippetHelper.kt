package com.example.ui.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import java.util.Locale

private val TR_LOCALE = Locale.forLanguageTag("tr-TR")

/**
 * Pure helper returning a lowercase, Turkish diacritic-folded string of the exact same
 * character length as [input] (when possible) so match indices map 1:1 back to [input].
 */
fun foldTurkishChar(ch: Char): Char = when (ch) {
    'İ', 'I', 'ı', 'i' -> 'i'
    'Ş', 'ş' -> 's'
    'Ğ', 'ğ' -> 'g'
    'Ü', 'ü' -> 'u'
    'Ö', 'ö' -> 'o'
    'Ç', 'ç' -> 'c'
    else -> ch.lowercaseChar()
}

/**
 * Pure helper normalizing a string for Turkish-friendly, accent-insensitive search matching.
 */
fun normalizeTurkishSearch(input: String): String {
    if (input.isEmpty()) return ""
    val sb = StringBuilder(input.length)
    for (ch in input) {
        sb.append(foldTurkishChar(ch))
    }
    return sb.toString()
}

data class OcrSnippetMatch(
    val text: String,
    val highlightRanges: List<IntRange>,
    val totalMatchCount: Int
)

/**
 * Pure helper finding all non-overlapping Turkish case- and diacritic-insensitive
 * match ranges of [query] inside [sourceText] (up to [maxMatches]).
 */
fun findTurkishMatchRanges(
    sourceText: String,
    query: String,
    maxMatches: Int = 250
): List<IntRange> {
    val cleanQuery = query.trim()
    if (cleanQuery.isEmpty() || sourceText.isEmpty()) return emptyList()
    val foldedSrc = normalizeTurkishSearch(sourceText)
    val foldedQuery = normalizeTurkishSearch(cleanQuery)
    if (foldedQuery.isEmpty()) return emptyList()

    val matches = mutableListOf<IntRange>()
    var cursor = 0
    val step = foldedQuery.length.coerceAtLeast(1)
    while (cursor <= foldedSrc.length - foldedQuery.length && matches.size < maxMatches) {
        val found = foldedSrc.indexOf(foldedQuery, startIndex = cursor)
        if (found < 0) break
        matches.add(found until (found + foldedQuery.length))
        cursor = found + step
    }
    return matches
}

/**
 * Pure helper extracting a concise OCR snippet centered around the first match of [query]
 * (Turkish case- and diacritic-insensitive), finding all highlight ranges visible inside the
 * snippet window, and counting total matches in the full document text.
 */
fun extractOcrSnippetWindow(
    extractedText: String,
    query: String,
    charsBefore: Int = 30,
    charsAfter: Int = 54
): OcrSnippetMatch? {
    val cleanQuery = query.trim()
    if (cleanQuery.isBlank() || extractedText.isBlank()) return null

    val flat = extractedText.replace(Regex("\\s+"), " ").trim()
    if (flat.isEmpty()) return null

    val foldedFlat = normalizeTurkishSearch(flat)
    val foldedQuery = normalizeTurkishSearch(cleanQuery)
    if (foldedQuery.isBlank()) return null

    val firstIdx = foldedFlat.indexOf(foldedQuery)
    if (firstIdx < 0) return null

    // Count all non-overlapping matches across the entire flattened OCR text
    var totalMatches = 0
    var cursor = 0
    while (cursor <= foldedFlat.length - foldedQuery.length) {
        val found = foldedFlat.indexOf(foldedQuery, startIndex = cursor)
        if (found < 0) break
        totalMatches++
        cursor = found + foldedQuery.length.coerceAtLeast(1)
    }

    val start = (firstIdx - charsBefore).coerceAtLeast(0)
    val end = (firstIdx + foldedQuery.length + charsAfter).coerceAtMost(flat.length)
    val prefix = if (start > 0) "…" else ""
    val suffix = if (end < flat.length) "…" else ""
    val body = flat.substring(start, end)
    val snippetText = "$prefix$body$suffix"
    val foldedBody = foldedFlat.substring(start, end)

    val ranges = mutableListOf<IntRange>()
    var bodyCursor = 0
    while (bodyCursor <= foldedBody.length - foldedQuery.length) {
        val found = foldedBody.indexOf(foldedQuery, startIndex = bodyCursor)
        if (found < 0) break
        val hlStart = prefix.length + found
        val hlEnd = (hlStart + foldedQuery.length).coerceAtMost(snippetText.length)
        if (hlStart < hlEnd) {
            ranges.add(hlStart until hlEnd)
        }
        bodyCursor = found + foldedQuery.length.coerceAtLeast(1)
    }

    return OcrSnippetMatch(
        text = snippetText,
        highlightRanges = ranges,
        totalMatchCount = totalMatches.coerceAtLeast(1)
    )
}

/**
 * Builds a styled [AnnotatedString] highlighting every visible occurrence of [query]
 * inside [extractedText], prefixing a compact match count when multiple matches exist.
 */
fun buildHighlightedOcrAnnotatedString(
    match: OcrSnippetMatch,
    highlightColor: Color,
    highlightBg: Color,
    badgeColor: Color = highlightColor
): AnnotatedString = buildAnnotatedString {
    val badgePrefix = if (match.totalMatchCount > 1) {
        "OCR (${match.totalMatchCount}) • "
    } else {
        "OCR • "
    }
    append(badgePrefix)
    addStyle(
        style = SpanStyle(fontWeight = FontWeight.SemiBold, color = badgeColor),
        start = 0,
        end = badgePrefix.length
    )
    append(match.text)
    match.highlightRanges.forEach { range ->
        val s = badgePrefix.length + range.first
        val e = badgePrefix.length + range.last + 1
        if (s in badgePrefix.length until length && e <= length && s < e) {
            addStyle(
                style = SpanStyle(
                    fontWeight = FontWeight.Bold,
                    color = highlightColor,
                    background = highlightBg
                ),
                start = s,
                end = e
            )
        }
    }
}

/**
 * Convenience helper for Compose cards returning a ready-to-render Turkish-safe OCR snippet.
 */
fun buildTurkishOcrSearchSnippet(
    extractedText: String,
    query: String,
    highlightColor: Color,
    highlightBg: Color
): AnnotatedString? {
    val match = extractOcrSnippetWindow(extractedText, query) ?: return null
    return buildHighlightedOcrAnnotatedString(
        match = match,
        highlightColor = highlightColor,
        highlightBg = highlightBg
    )
}

/**
 * Pure helper checking whether a document's searchable fields match [query] using
 * Turkish case- and diacritic-insensitive folding (`İ/I/ı/i`, `Ş/ş`, `Ğ/ğ`, `Ü/ü`, `Ö/ö`, `Ç/ç`).
 */
fun matchesDocumentTurkishQuery(
    title: String,
    extractedText: String,
    tags: String,
    merchant: String,
    query: String,
    ocrOnly: Boolean
): Boolean {
    val cleanQuery = query.trim()
    if (cleanQuery.isEmpty()) return true
    val foldedQuery = normalizeTurkishSearch(cleanQuery)
    if (foldedQuery.isEmpty()) return true

    if (normalizeTurkishSearch(extractedText).contains(foldedQuery)) return true
    if (ocrOnly) return false

    return normalizeTurkishSearch(title).contains(foldedQuery) ||
        normalizeTurkishSearch(tags).contains(foldedQuery) ||
        normalizeTurkishSearch(merchant).contains(foldedQuery)
}

/**
 * Highlights all Turkish case- and diacritic-insensitive matches of [query] inside [title].
 */
fun buildHighlightedTitleAnnotatedString(
    title: String,
    query: String,
    highlightColor: Color,
    highlightBg: Color
): AnnotatedString {
    val cleanQuery = query.trim()
    if (cleanQuery.isEmpty() || title.isEmpty()) {
        return AnnotatedString(title)
    }
    val ranges = findTurkishMatchRanges(sourceText = title, query = cleanQuery, maxMatches = 20)
    if (ranges.isEmpty()) {
        return AnnotatedString(title)
    }
    return buildAnnotatedString {
        append(title)
        ranges.forEach { range ->
            val s = range.first.coerceIn(0, length)
            val e = (range.last + 1).coerceIn(0, length)
            if (s < e) {
                addStyle(
                    style = SpanStyle(
                        fontWeight = FontWeight.Bold,
                        color = highlightColor,
                        background = highlightBg
                    ),
                    start = s,
                    end = e
                )
            }
        }
    }
}

/**
 * Resolves the best highlighted search match snippet for a document card:
 * 1) OCR extracted text window if matched,
 * 2) Receipt merchant if matched,
 * 3) First matching tag if matched.
 */
fun resolveGridSearchSnippet(
    extractedText: String,
    tags: String,
    merchant: String,
    query: String,
    highlightColor: Color,
    highlightBg: Color,
    ocrOnly: Boolean = false
): AnnotatedString? {
    val cleanQuery = query.trim()
    if (cleanQuery.isEmpty()) return null

    buildTurkishOcrSearchSnippet(
        extractedText = extractedText,
        query = cleanQuery,
        highlightColor = highlightColor,
        highlightBg = highlightBg
    )?.let { return it }

    if (ocrOnly) return null

    val cleanMerchant = merchant.trim()
    if (cleanMerchant.isNotEmpty() && findTurkishMatchRanges(cleanMerchant, cleanQuery, maxMatches = 1).isNotEmpty()) {
        return buildHighlightedFieldSnippet(
            prefix = "Firma • ",
            value = cleanMerchant,
            query = cleanQuery,
            highlightColor = highlightColor,
            highlightBg = highlightBg
        )
    }

    val matchingTag = tags.split(",")
        .map { it.trim() }
        .firstOrNull { it.isNotEmpty() && findTurkishMatchRanges(it, cleanQuery, maxMatches = 1).isNotEmpty() }
    if (matchingTag != null) {
        return buildHighlightedFieldSnippet(
            prefix = "Etiket • #",
            value = matchingTag,
            query = cleanQuery,
            highlightColor = highlightColor,
            highlightBg = highlightBg
        )
    }

    return null
}

private fun buildHighlightedFieldSnippet(
    prefix: String,
    value: String,
    query: String,
    highlightColor: Color,
    highlightBg: Color
): AnnotatedString = buildAnnotatedString {
    append(prefix)
    addStyle(
        style = SpanStyle(fontWeight = FontWeight.SemiBold, color = highlightColor),
        start = 0,
        end = prefix.length
    )
    append(value)
    val ranges = findTurkishMatchRanges(value, query, maxMatches = 10)
    ranges.forEach { range ->
        val s = (prefix.length + range.first).coerceIn(prefix.length, length)
        val e = (prefix.length + range.last + 1).coerceIn(prefix.length, length)
        if (s < e) {
            addStyle(
                style = SpanStyle(
                    fontWeight = FontWeight.Bold,
                    color = highlightColor,
                    background = highlightBg
                ),
                start = s,
                end = e
            )
        }
    }
}


