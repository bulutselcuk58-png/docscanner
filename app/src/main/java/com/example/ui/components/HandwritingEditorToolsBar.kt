package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.automirrored.rounded.WrapText
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.FormatSize
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import java.util.Locale

private val TR_LOCALE = Locale.forLanguageTag("tr-TR")

/**
 * Collapses redundant horizontal spaces, trims trailing spaces per line, and caps consecutive blank lines.
 */
fun cleanupHandwritingWhitespace(text: String): String {
    if (text.isBlank()) return text.trim()
    return text
        .replace("\r\n", "\n")
        .replace('\r', '\n')
        .lines()
        .joinToString("\n") { line ->
            line.trim().replace(Regex("[ \\t]{2,}"), " ")
        }
        .replace(Regex("\n{3,}"), "\n\n")
        .trim()
}

/**
 * Joins single broken line wraps inside paragraphs while preserving double-newline paragraph breaks.
 */
fun joinHandwritingBrokenLines(text: String): String {
    val cleaned = cleanupHandwritingWhitespace(text)
    if (cleaned.isBlank()) return cleaned
    return cleaned
        .split(Regex("\n{2,}"))
        .joinToString("\n\n") { paragraph ->
            paragraph.lines().joinToString(" ") { it.trim() }.replace(Regex(" {2,}"), " ")
        }
}

/**
 * Converts Turkish text into sentence-friendly lowercase while preserving proper dotless/dotted i rules.
 */
fun lowercaseHandwritingTurkish(text: String): String = text.lowercase(TR_LOCALE)

@Composable
fun HandwritingEditorToolsBar(
    fontSizeSp: Int,
    canUndo: Boolean,
    onDecreaseFontSize: () -> Unit,
    onIncreaseFontSize: () -> Unit,
    onCleanupWhitespace: () -> Unit,
    onJoinLines: () -> Unit,
    onLowercaseTurkish: () -> Unit,
    onUndo: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
            .fillMaxWidth()
            .testTag("handwriting_editor_tools_bar")
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.FormatSize,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "Yazı Boyutu: ${fontSizeSp}sp",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onDecreaseFontSize,
                        enabled = fontSizeSp > 12,
                        modifier = Modifier.testTag("handwriting_font_decrease_button")
                    ) {
                        Text("A-", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                    }
                    IconButton(
                        onClick = onIncreaseFontSize,
                        enabled = fontSizeSp < 22,
                        modifier = Modifier.testTag("handwriting_font_increase_button")
                    ) {
                        Text("A+", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                    }
                    if (canUndo) {
                        IconButton(
                            onClick = onUndo,
                            modifier = Modifier.testTag("handwriting_cleanup_undo_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Undo,
                                contentDescription = "Son düzenlemeyi geri al",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AssistChip(
                    onClick = onCleanupWhitespace,
                    label = { Text("Boşluk Temizle") },
                    leadingIcon = {
                        Icon(Icons.Rounded.AutoFixHigh, contentDescription = null, modifier = Modifier.size(16.dp))
                    },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("handwriting_cleanup_whitespace_chip")
                )
                AssistChip(
                    onClick = onJoinLines,
                    label = { Text("Satırları Birleştir") },
                    leadingIcon = {
                        Icon(Icons.AutoMirrored.Rounded.WrapText, contentDescription = null, modifier = Modifier.size(16.dp))
                    },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("handwriting_join_lines_chip")
                )
                AssistChip(
                    onClick = onLowercaseTurkish,
                    label = { Text("küçük harf") },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("handwriting_lowercase_chip")
                )
                Spacer(modifier = Modifier.width(2.dp))
            }
        }
    }
}
