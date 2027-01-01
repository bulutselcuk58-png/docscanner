package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

data class CloudArchiveCoverageStats(
    val totalCloudDocs: Int,
    val ocrCoveragePercent: Int,
    val taggedCoveragePercent: Int,
    val multiPageCount: Int
)

/**
 * Pure JVM-testable coverage calculator for the CloudArchiveScreen summary strip.
 */
fun computeCloudArchiveCoverageStats(
    totalCloudDocs: Int,
    docsWithOcr: Int,
    docsWithTags: Int,
    multiPageDocs: Int
): CloudArchiveCoverageStats {
    if (totalCloudDocs <= 0) {
        return CloudArchiveCoverageStats(0, 0, 0, 0)
    }
    val ocrPct = ((docsWithOcr.coerceIn(0, totalCloudDocs) * 100) / totalCloudDocs).coerceIn(0, 100)
    val tagPct = ((docsWithTags.coerceIn(0, totalCloudDocs) * 100) / totalCloudDocs).coerceIn(0, 100)
    return CloudArchiveCoverageStats(
        totalCloudDocs = totalCloudDocs,
        ocrCoveragePercent = ocrPct,
        taggedCoveragePercent = tagPct,
        multiPageCount = multiPageDocs.coerceIn(0, totalCloudDocs)
    )
}

@Composable
fun CloudArchiveCoverageStrip(
    stats: CloudArchiveCoverageStats,
    modifier: Modifier = Modifier
) {
    if (stats.totalCloudDocs <= 0) return
    Row(
        modifier = modifier
            .fillMaxWidth()
            .testTag("cloud_archive_coverage_strip"),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        CoverageMetricPill(
            label = "OCR",
            value = "%${stats.ocrCoveragePercent}",
            modifier = Modifier.weight(1f)
        )
        CoverageMetricPill(
            label = "Etiketli",
            value = "%${stats.taggedCoveragePercent}",
            modifier = Modifier.weight(1f)
        )
        CoverageMetricPill(
            label = "Çok Sayfa",
            value = "${stats.multiPageCount}",
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun CoverageMetricPill(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
