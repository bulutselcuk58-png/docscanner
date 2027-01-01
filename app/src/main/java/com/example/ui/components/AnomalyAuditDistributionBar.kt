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
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.scanner.AnomalySeverity
import com.example.scanner.DocumentAnomalyFinding

data class AnomalySeverityCounts(
    val high: Int,
    val medium: Int,
    val low: Int
) {
    val total: Int get() = high + medium + low
}

fun computeAnomalySeverityCounts(findings: List<DocumentAnomalyFinding>): AnomalySeverityCounts {
    return AnomalySeverityCounts(
        high = findings.count { it.severity == AnomalySeverity.HIGH },
        medium = findings.count { it.severity == AnomalySeverity.MEDIUM },
        low = findings.count { it.severity == AnomalySeverity.LOW }
    )
}

fun formatAnomalyAuditAsMarkdown(
    documentTitle: String,
    verdictSummary: String,
    findings: List<DocumentAnomalyFinding>,
    reviewedIds: Set<String>
): String {
    val sb = StringBuilder()
    sb.append("# Anomali & Tutar Denetim Raporu\n")
    sb.append("**Belge:** ").append(documentTitle.ifBlank { "Belge" }).append('\n')
    val done = findings.count { it.id in reviewedIds }
    sb.append("**İncelenen:** ").append(done).append(" / ").append(findings.size).append("\n\n")
    if (verdictSummary.isNotBlank()) {
        sb.append("> ").append(verdictSummary.trim()).append("\n\n")
    }
    findings.forEach { f ->
        val mark = if (f.id in reviewedIds) "x" else " "
        sb.append("- [").append(mark).append("] **")
            .append(f.title.ifBlank { "Bulgu" })
            .append("** (").append(f.severity.label)
        if (f.amountOrImpact.isNotBlank()) {
            sb.append(" • ").append(f.amountOrImpact.trim())
        }
        sb.append(")\n")
        if (f.explanation.isNotBlank()) {
            sb.append("  - ").append(f.explanation.replace("\n", " ").trim()).append('\n')
        }
    }
    return sb.toString().trim()
}

@Composable
fun AnomalySeverityDistributionBar(
    counts: AnomalySeverityCounts,
    onCopyMarkdown: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (counts.total <= 0) return
    val highColor = MaterialTheme.colorScheme.error
    val medColor = Color(AnomalySeverity.MEDIUM.colorArgb)
    val lowColor = MaterialTheme.colorScheme.primary

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
            .fillMaxWidth()
            .testTag("anomaly_severity_distribution_bar")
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
                Text(
                    text = "Risk Dağılımı (${counts.high} Kritik • ${counts.medium} Orta • ${counts.low} Bilgi)",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(10.dp)
                    .clip(RoundedCornerShape(5.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            ) {
                if (counts.high > 0) {
                    Box(
                        modifier = Modifier
                            .weight(counts.high.toFloat())
                            .fillMaxHeight()
                            .background(highColor)
                    )
                }
                if (counts.medium > 0) {
                    Box(
                        modifier = Modifier
                            .weight(counts.medium.toFloat())
                            .fillMaxHeight()
                            .background(medColor)
                    )
                }
                if (counts.low > 0) {
                    Box(
                        modifier = Modifier
                            .weight(counts.low.toFloat())
                            .fillMaxHeight()
                            .background(lowColor)
                    )
                }
            }
            OutlinedButton(
                onClick = onCopyMarkdown,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("anomaly_copy_markdown_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.ContentCopy,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Denetim Listesini Markdown Kopyala",
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
