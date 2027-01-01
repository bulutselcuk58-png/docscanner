package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.FormatSize
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

fun formatPlainLanguageAsMarkdown(
    title: String,
    plainSummary: String,
    keyPoints: List<String>,
    checkedKeyPointIndices: Set<Int> = emptySet(),
    glossaryPairs: List<Pair<String, String>> = emptyList()
): String {
    val sb = StringBuilder()
    sb.append("# ").append(title.ifBlank { "Sade Türkçe Özeti" }).append("\n\n")
    if (plainSummary.isNotBlank()) {
        sb.append(plainSummary.trim()).append("\n\n")
    }
    if (keyPoints.isNotEmpty()) {
        val done = keyPoints.indices.count { it in checkedKeyPointIndices }
        sb.append("## Önemli Noktalar ($done / ${keyPoints.size})\n")
        keyPoints.forEachIndexed { idx, pt ->
            val mark = if (idx in checkedKeyPointIndices) "x" else " "
            sb.append("- [").append(mark).append("] ").append(pt.trim()).append('\n')
        }
        sb.append('\n')
    }
    if (glossaryPairs.isNotEmpty()) {
        sb.append("## Terimler Sözlüğü\n")
        glossaryPairs.forEach { (term, meaning) ->
            sb.append("- **").append(term.trim()).append(":** ").append(meaning.trim()).append('\n')
        }
    }
    return sb.toString().trim()
}

@Composable
fun PlainLanguageReaderControlsBar(
    fontSizeSp: Int,
    onDecreaseFont: () -> Unit,
    onIncreaseFont: () -> Unit,
    onCopyMarkdown: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.FormatSize,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
                IconButton(
                    onClick = onDecreaseFont,
                    enabled = fontSizeSp > 12,
                    modifier = Modifier.testTag("plain_language_font_decrease_button")
                ) {
                    Text(
                        text = "A-",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                }
                Text(
                    text = "${fontSizeSp}sp",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                IconButton(
                    onClick = onIncreaseFont,
                    enabled = fontSizeSp < 22,
                    modifier = Modifier.testTag("plain_language_font_increase_button")
                ) {
                    Text(
                        text = "A+",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            OutlinedButton(
                onClick = onCopyMarkdown,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("plain_language_copy_markdown_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.ContentCopy,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Markdown",
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
