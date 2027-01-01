package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.TextSnippet
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.DocumentWithPages
import kotlin.math.roundToInt

data class VaultSecurityCoverageStats(
    val documentCount: Int,
    val totalPages: Int,
    val ocrReadyCount: Int,
    val missingOcrCount: Int,
    val taggedCount: Int,
    val ocrPercent: Int,
    val taggedPercent: Int
)

fun computeVaultSecurityCoverageStats(docs: List<DocumentWithPages>): VaultSecurityCoverageStats {
    val total = docs.size
    val totalPages = docs.sumOf { it.pages.size }
    val ocrReady = docs.count { it.document.extractedText.isNotBlank() }
    val tagged = docs.count { it.document.tagList.isNotEmpty() }
    val ocrPct = if (total > 0) ((ocrReady.toFloat() / total) * 100f).roundToInt().coerceIn(0, 100) else 0
    val taggedPct = if (total > 0) ((tagged.toFloat() / total) * 100f).roundToInt().coerceIn(0, 100) else 0
    return VaultSecurityCoverageStats(
        documentCount = total,
        totalPages = totalPages,
        ocrReadyCount = ocrReady,
        missingOcrCount = (total - ocrReady).coerceAtLeast(0),
        taggedCount = tagged,
        ocrPercent = ocrPct,
        taggedPercent = taggedPct
    )
}

@Composable
fun VaultSecurityCoverageStrip(
    stats: VaultSecurityCoverageStats,
    onlyMissingOcr: Boolean,
    onToggleOnlyMissingOcr: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (stats.documentCount <= 0) return

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
            .fillMaxWidth()
            .testTag("vault_security_coverage_strip")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = "${stats.totalPages} şifreli sayfa • OCR %${stats.ocrPercent} • Etiketli %${stats.taggedPercent}",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "${stats.ocrReadyCount}/${stats.documentCount} belge kasa içinde aranabilir durumda",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (stats.missingOcrCount > 0 || onlyMissingOcr) {
                FilterChip(
                    selected = onlyMissingOcr,
                    onClick = onToggleOnlyMissingOcr,
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.TextSnippet,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    label = {
                        Text(
                            text = "OCR Yok (${stats.missingOcrCount})",
                            style = MaterialTheme.typography.labelSmall
                        )
                    },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("vault_missing_ocr_filter_chip")
                )
            }
        }
    }
}
