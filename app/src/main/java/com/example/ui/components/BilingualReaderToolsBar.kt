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
import com.example.scanner.BilingualSection

fun formatBilingualParallelMarkdown(
    documentTitle: String,
    sourceLanguage: String,
    targetLanguage: String,
    sections: List<BilingualSection>,
    summary: String = ""
): String {
    val sb = StringBuilder()
    val safeTitle = documentTitle.ifBlank { "İki Dilli Çeviri" }
    sb.append("# ").append(safeTitle).append('\n')
    sb.append("**Diller:** ")
        .append(sourceLanguage.ifBlank { "Kaynak" })
        .append(" → ")
        .append(targetLanguage.ifBlank { "Hedef" })
        .append("\n\n")
    if (summary.isNotBlank()) {
        sb.append("> ").append(summary.trim()).append("\n\n")
    }
    if (sections.isNotEmpty()) {
        sb.append("| # | ")
            .append(sourceLanguage.ifBlank { "Orijinal" }.replace("|", "\\|"))
            .append(" | ")
            .append(targetLanguage.ifBlank { "Çeviri" }.replace("|", "\\|"))
            .append(" |\n")
        sb.append("| --- | --- | --- |\n")
        sections.forEach { sec ->
            val src = sec.sourceParagraph.replace("\r\n", " ").replace("\n", " ").replace("|", "\\|").trim()
            val dst = sec.translatedParagraph.replace("\r\n", " ").replace("\n", " ").replace("|", "\\|").trim()
            sb.append("| ").append(sec.sectionIndex).append(" | ").append(src).append(" | ").append(dst).append(" |\n")
        }
    }
    return sb.toString().trim()
}

@Composable
fun BilingualReaderControlsBar(
    fontSizeSp: Int,
    onDecreaseFont: () -> Unit,
    onIncreaseFont: () -> Unit,
    onCopyMarkdown: () -> Unit,
    hasSections: Boolean,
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
                    modifier = Modifier.testTag("bilingual_font_decrease_button")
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
                    modifier = Modifier.testTag("bilingual_font_increase_button")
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
                enabled = hasSections,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("bilingual_copy_markdown_button")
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
