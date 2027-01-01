package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.scanner.DocumentDiffItem

fun formatDocumentDiffsAsMarkdown(
    docATitle: String,
    docBTitle: String,
    changes: List<DocumentDiffItem>,
    reviewedKeys: Set<String>
): String {
    val sb = StringBuilder()
    sb.append("# Belge Karşılaştırma Raporu\n")
    sb.append("**Eski (A):** ").append(docATitle.ifBlank { "Belge A" }).append('\n')
    sb.append("**Yeni (B):** ").append(docBTitle.ifBlank { "Belge B" }).append('\n')
    val reviewedCount = changes.count { diffItemStableKey(it) in reviewedKeys }
    sb.append("**İncelenen:** ").append(reviewedCount).append(" / ").append(changes.size).append("\n\n")
    changes.forEach { item ->
        val checked = if (diffItemStableKey(item) in reviewedKeys) "x" else " "
        sb.append("- [").append(checked).append("] **")
            .append(item.sectionTitle.ifBlank { "Madde" })
            .append("** (").append(item.changeType.label)
            .append(" • ").append(item.importance.name)
            .append(")\n")
        if (item.beforeText.isNotBlank()) {
            sb.append("  - Eski: ").append(item.beforeText.replace("\n", " ").trim()).append('\n')
        }
        if (item.afterText.isNotBlank()) {
            sb.append("  - Yeni: ").append(item.afterText.replace("\n", " ").trim()).append('\n')
        }
        if (item.impactNote.isNotBlank()) {
            sb.append("  - Etki: ").append(item.impactNote.replace("\n", " ").trim()).append('\n')
        }
    }
    return sb.toString().trim()
}

fun diffItemStableKey(item: DocumentDiffItem): String {
    return "${item.changeType.name}|${item.sectionTitle}|${item.beforeText.take(40)}|${item.afterText.take(40)}"
}

@Composable
fun DocumentCompareChecklistBar(
    totalCount: Int,
    reviewedCount: Int,
    onlyUnreviewedActive: Boolean,
    onToggleOnlyUnreviewed: () -> Unit,
    onCopyMarkdown: () -> Unit,
    modifier: Modifier = Modifier
) {
    val safeTotal = totalCount.coerceAtLeast(1)
    val progress = (reviewedCount.toFloat() / safeTotal).coerceIn(0f, 1f)
    val openCount = (totalCount - reviewedCount).coerceAtLeast(0)

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
            .fillMaxWidth()
            .testTag("compare_checklist_bar")
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "İnceleme: $reviewedCount / $totalCount",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                }
                Text(
                    text = if (openCount == 0 && totalCount > 0) "Tamamlandı" else "$openCount açık",
                    style = MaterialTheme.typography.labelMedium,
                    color = if (openCount == 0 && totalCount > 0) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    }
                )
            }

            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(6.dp))
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilterChip(
                    selected = onlyUnreviewedActive,
                    onClick = onToggleOnlyUnreviewed,
                    label = {
                        Text(
                            text = "Açık ($openCount)",
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("compare_filter_unreviewed")
                )
                OutlinedButton(
                    onClick = onCopyMarkdown,
                    enabled = totalCount > 0,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("compare_copy_markdown_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ContentCopy,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Markdown Kopyala",
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}
