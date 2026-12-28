package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.TextSnippet
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlin.math.ceil

data class OcrTextStats(
    val wordCount: Int,
    val charCount: Int,
    val lineCount: Int,
    val estimatedReadMinutes: Int
)

fun computeOcrTextStats(text: String): OcrTextStats {
    if (text.isBlank()) {
        return OcrTextStats(wordCount = 0, charCount = 0, lineCount = 0, estimatedReadMinutes = 0)
    }
    val words = text.split(Regex("\\s+")).count { it.isNotBlank() }
    val chars = text.length
    val lines = text.lineSequence().count { it.isNotBlank() }.coerceAtLeast(1)
    val readMinutes = ceil(words / 200.0).toInt().coerceAtLeast(1)
    return OcrTextStats(
        wordCount = words,
        charCount = chars,
        lineCount = lines,
        estimatedReadMinutes = readMinutes
    )
}

fun countOcrSearchMatches(text: String, query: String): Int {
    if (text.isBlank() || query.isBlank()) return 0
    return findTurkishMatchRanges(text, query).size
}

/**
 * Pure helper cycling the active OCR search match index with wrap-around.
 * Returns -1 when there are no matches.
 */
fun stepOcrMatchIndex(currentIndex: Int, totalMatches: Int, delta: Int): Int {
    if (totalMatches <= 0) return -1
    val safeCurrent = currentIndex.coerceIn(0, totalMatches - 1)
    val shifted = (safeCurrent + delta) % totalMatches
    return if (shifted < 0) shifted + totalMatches else shifted
}

/**
 * Pure helper returning all non-blank lines in [text] that match [query] using
 * Turkish case- and diacritic-insensitive matching.
 */
fun extractMatchingOcrLines(text: String, query: String): List<String> {
    val cleanQuery = query.trim()
    if (text.isBlank() || cleanQuery.isEmpty()) return emptyList()
    return text.lineSequence()
        .map { it.trim() }
        .filter { line -> line.isNotEmpty() && findTurkishMatchRanges(line, cleanQuery, maxMatches = 1).isNotEmpty() }
        .toList()
}

fun formatMatchingOcrLinesForCopy(text: String, query: String): String =
    extractMatchingOcrLines(text, query).joinToString(separator = "\n")

/**
 * Pure helper returning the trimmed line containing [matchRange] inside [text].
 */
fun extractActiveOcrMatchLine(text: String, matchRange: IntRange?): String {
    if (text.isEmpty() || matchRange == null) return ""
    val pos = matchRange.first.coerceIn(0, text.lastIndex)
    val lineStart = text.lastIndexOf('\n', startIndex = pos).let { if (it < 0) 0 else it + 1 }
    val lineEnd = text.indexOf('\n', startIndex = pos).let { if (it < 0) text.length else it }
    return if (lineStart <= lineEnd) text.substring(lineStart, lineEnd).trim() else ""
}

/**
 * Builds a styled [AnnotatedString] highlighting all [matchRanges] inside [text],
 * emphasizing [activeIndex] so users can scan matches visually inside full OCR text.
 */
fun buildOcrSearchHighlightedText(
    text: String,
    matchRanges: List<IntRange>,
    activeIndex: Int,
    activeBg: Color,
    activeFg: Color,
    matchBg: Color,
    matchFg: Color
): AnnotatedString = buildAnnotatedString {
    append(text)
    if (text.isEmpty() || matchRanges.isEmpty()) return@buildAnnotatedString
    matchRanges.forEachIndexed { idx, range ->
        val start = range.first.coerceIn(0, length)
        val end = (range.last + 1).coerceIn(0, length)
        if (start < end) {
            val isActive = idx == activeIndex
            addStyle(
                style = SpanStyle(
                    background = if (isActive) activeBg else matchBg,
                    color = if (isActive) activeFg else matchFg,
                    fontWeight = if (isActive) FontWeight.Bold else FontWeight.SemiBold
                ),
                start = start,
                end = end
            )
        }
    }
}

fun formatOcrAsMarkdown(title: String, text: String, wordCount: Int): String {
    val cleanTitle = title.trim().ifBlank { "OCR Belgesi" }
    return buildString {
        appendLine("# $cleanTitle")
        appendLine()
        appendLine("> $wordCount kelime")
        appendLine()
        append(text.trim())
        appendLine()
    }
}

fun sanitizeOcrExportBaseName(title: String): String {
    val cleaned = title.trim()
        .replace(Regex("[/\\\\]+"), " ")
        .replace(Regex("[^a-zA-Z0-9çğıöşüÇĞİÖŞÜ _-]+"), "")
        .replace(Regex("\\s+"), "_")
        .take(48)
    return cleaned.ifBlank { "OCR_Belge" }
}

@Composable
fun OcrInlineSearchBar(
    query: String,
    matchCount: Int,
    onQueryChange: (String) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
    activeMatchIndex: Int = 0,
    matchingLineCount: Int = 0,
    isHighlightMode: Boolean = true,
    onPreviousMatch: () -> Unit = {},
    onNextMatch: () -> Unit = {},
    onCopyActiveLine: (() -> Unit)? = null,
    onCopyAllMatches: (() -> Unit)? = null,
    onToggleHighlightMode: (() -> Unit)? = null,
    focusRequester: FocusRequester? = null
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        shape = RoundedCornerShape(14.dp),
        modifier = modifier
            .fillMaxWidth()
            .testTag("ocr_inline_search_bar")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 8.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    placeholder = { Text("OCR metninde ara…", style = MaterialTheme.typography.bodySmall) },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, modifier = Modifier.size(18.dp)) },
                    trailingIcon = if (query.isNotEmpty()) {
                        {
                            IconButton(
                                onClick = { onQueryChange("") },
                                modifier = Modifier.testTag("ocr_inline_search_clear")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Aramayı temizle",
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    } else null,
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodySmall,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .let { mod -> if (focusRequester != null) mod.focusRequester(focusRequester) else mod }
                        .testTag("ocr_inline_search_input")
                )
                if (query.isNotBlank()) {
                    Text(
                        text = if (matchCount > 0) {
                            "${(activeMatchIndex.coerceIn(0, matchCount - 1)) + 1}/$matchCount"
                        } else {
                            "0 sonuç"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = if (matchCount > 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                        modifier = Modifier
                            .padding(start = 6.dp, end = 2.dp)
                            .testTag("ocr_inline_search_count")
                    )
                    IconButton(
                        onClick = onPreviousMatch,
                        enabled = matchCount > 0,
                        modifier = Modifier.testTag("ocr_inline_search_prev")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.KeyboardArrowUp,
                            contentDescription = "Önceki eşleşme"
                        )
                    }
                    IconButton(
                        onClick = onNextMatch,
                        enabled = matchCount > 0,
                        modifier = Modifier.testTag("ocr_inline_search_next")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.KeyboardArrowDown,
                            contentDescription = "Sonraki eşleşme"
                        )
                    }
                }
                IconButton(
                    onClick = onClose,
                    modifier = Modifier.testTag("ocr_inline_search_close")
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = "Aramayı kapat")
                }
            }

            if (query.isNotBlank() && (matchCount > 0 || onToggleHighlightMode != null)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(end = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (matchCount > 0 && onCopyActiveLine != null) {
                        AssistChip(
                            onClick = onCopyActiveLine,
                            label = { Text("Satırı Kopyala", style = MaterialTheme.typography.labelSmall) },
                            leadingIcon = {
                                Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(15.dp))
                            },
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("ocr_search_copy_active_line")
                        )
                    }
                    if (matchingLineCount > 0 && onCopyAllMatches != null) {
                        AssistChip(
                            onClick = onCopyAllMatches,
                            label = { Text("Eşleşenleri Kopyala ($matchingLineCount)", style = MaterialTheme.typography.labelSmall) },
                            leadingIcon = {
                                Icon(Icons.AutoMirrored.Rounded.TextSnippet, contentDescription = null, modifier = Modifier.size(15.dp))
                            },
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("ocr_search_copy_all_matches")
                        )
                    }
                    if (onToggleHighlightMode != null) {
                        AssistChip(
                            onClick = onToggleHighlightMode,
                            label = {
                                Text(
                                    text = if (isHighlightMode) "Düzenle" else "Vurgulu Görünüm",
                                    style = MaterialTheme.typography.labelSmall
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = if (isHighlightMode) Icons.Rounded.Edit else Icons.Rounded.Visibility,
                                    contentDescription = null,
                                    modifier = Modifier.size(15.dp)
                                )
                            },
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("ocr_search_toggle_view")
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun OcrExportQuickRow(
    enabled: Boolean,
    onExportTxt: () -> Unit,
    onExportMarkdown: () -> Unit,
    modifier: Modifier = Modifier,
    onShareTxt: (() -> Unit)? = null
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        AssistChip(
            onClick = onExportTxt,
            enabled = enabled,
            label = { Text("TXT Kaydet", style = MaterialTheme.typography.labelSmall) },
            leadingIcon = {
                Icon(Icons.AutoMirrored.Rounded.TextSnippet, contentDescription = null, modifier = Modifier.size(16.dp))
            },
            modifier = Modifier
                .height(48.dp)
                .testTag("ocr_export_txt_chip")
        )
        if (onShareTxt != null) {
            AssistChip(
                onClick = onShareTxt,
                enabled = enabled,
                label = { Text("TXT Paylaş", style = MaterialTheme.typography.labelSmall) },
                leadingIcon = {
                    Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                },
                modifier = Modifier
                    .height(48.dp)
                    .testTag("ocr_share_txt_chip")
            )
        }
        AssistChip(
            onClick = onExportMarkdown,
            enabled = enabled,
            label = { Text("Markdown (.md)", style = MaterialTheme.typography.labelSmall) },
            leadingIcon = {
                Icon(Icons.Rounded.Description, contentDescription = null, modifier = Modifier.size(16.dp))
            },
            modifier = Modifier
                .height(48.dp)
                .testTag("ocr_export_md_chip")
        )
    }
}
