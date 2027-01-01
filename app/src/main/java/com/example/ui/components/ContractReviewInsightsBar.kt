package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.scanner.AiContractClause
import com.example.ui.theme.OpticalTealLight

/**
 * Formats a full contract analysis clause checklist as Markdown with review checkboxes.
 */
fun formatContractReviewAsMarkdown(
    documentTitle: String,
    overallSummary: String,
    clauses: List<AiContractClause>,
    reviewedIndices: Set<Int>
): String {
    val title = documentTitle.trim().ifBlank { "Sözleşme Risk İncelemesi" }
    val reviewedCount = clauses.indices.count { it in reviewedIndices }
    return buildString {
        appendLine("# $title")
        appendLine()
        appendLine("_İnceleme durumu: $reviewedCount/${clauses.size} madde tamamlandı_")
        if (overallSummary.isNotBlank()) {
            appendLine()
            appendLine("## Genel Değerlendirme")
            appendLine(overallSummary.trim())
        }
        if (clauses.isNotEmpty()) {
            appendLine()
            appendLine("## Madde Kontrol Listesi")
            clauses.forEachIndexed { idx, clause ->
                val mark = if (idx in reviewedIndices) "x" else " "
                appendLine("- [$mark] **[${clause.severity.label}]** ${clause.title.trim()}")
                if (clause.explanation.isNotBlank()) {
                    appendLine("  - Risk: ${clause.explanation.trim()}")
                }
                if (clause.recommendation.isNotBlank()) {
                    appendLine("  - Öneri: ${clause.recommendation.trim()}")
                }
            }
        }
    }.trim()
}

@Composable
fun ContractRiskDistributionBar(
    counts: ContractSeverityCounts,
    reviewedCount: Int,
    onlyUnreviewedActive: Boolean,
    onToggleOnlyUnreviewed: () -> Unit,
    onCopyMarkdownChecklist: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (counts.total <= 0) return
    val totalFloat = counts.total.toFloat().coerceAtLeast(1f)
    val unreviewedCount = (counts.total - reviewedCount).coerceAtLeast(0)

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
            .fillMaxWidth()
            .testTag("contract_risk_distribution_bar")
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
                        tint = if (reviewedCount == counts.total) OpticalTealLight else MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "İncelendi: $reviewedCount/${counts.total}",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                }
                TextButton(
                    onClick = onCopyMarkdownChecklist,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("contract_copy_markdown_checklist_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ContentCopy,
                        contentDescription = null,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Markdown", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold)
                }
            }

            // Proportional stacked risk bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            ) {
                if (counts.critical > 0) {
                    Box(
                        modifier = Modifier
                            .weight(counts.critical / totalFloat)
                            .fillMaxHeight()
                            .background(MaterialTheme.colorScheme.error)
                    )
                }
                if (counts.warning > 0) {
                    Box(
                        modifier = Modifier
                            .weight(counts.warning / totalFloat)
                            .fillMaxHeight()
                            .background(MaterialTheme.colorScheme.tertiary)
                    )
                }
                if (counts.info > 0) {
                    Box(
                        modifier = Modifier
                            .weight(counts.info / totalFloat)
                            .fillMaxHeight()
                            .background(MaterialTheme.colorScheme.primary)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Kritik ${counts.critical} • Dikkat ${counts.warning} • Bilgi ${counts.info}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f)
                )
                FilterChip(
                    selected = onlyUnreviewedActive,
                    onClick = onToggleOnlyUnreviewed,
                    label = {
                        Text(
                            text = "Açık ($unreviewedCount)",
                            style = MaterialTheme.typography.labelSmall
                        )
                    },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("contract_filter_unreviewed_chip")
                )
            }
        }
    }
}
