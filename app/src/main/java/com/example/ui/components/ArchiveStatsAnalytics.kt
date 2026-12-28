package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Verified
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.scanner.ArchiveCategoryStat
import com.example.scanner.DocumentCategory
import com.example.ui.theme.AmberHighlightLight
import com.example.ui.theme.OpticalTealLight
import com.example.ui.theme.ToolAccentSky

data class ArchiveHealthScoreSummary(
    val scorePercent: Int,
    val ocrCoveragePercent: Int,
    val categorizedPercent: Int,
    val statusLabel: String,
    val recommendation: String
)

fun computeArchiveHealthScore(
    totalDocs: Int,
    ocrReadyDocs: Int,
    categorizedDocs: Int,
    pendingDocs: Int
): ArchiveHealthScoreSummary {
    if (totalDocs <= 0) {
        return ArchiveHealthScoreSummary(
            scorePercent = 0,
            ocrCoveragePercent = 0,
            categorizedPercent = 0,
            statusLabel = "Arşiv boş",
            recommendation = "İlk belgenizi tarayarak sağlık puanını başlatabilirsiniz."
        )
    }
    val ocrPct = ((ocrReadyDocs.coerceIn(0, totalDocs) * 100) / totalDocs).coerceIn(0, 100)
    val catPct = ((categorizedDocs.coerceIn(0, totalDocs) * 100) / totalDocs).coerceIn(0, 100)
    val pendingPenalty = ((pendingDocs.coerceAtLeast(0) * 20) / totalDocs).coerceIn(0, 20)
    val score = ((ocrPct * 0.55) + (catPct * 0.45) - pendingPenalty).toInt().coerceIn(0, 100)

    val label = when {
        score >= 85 -> "Mükemmel"
        score >= 65 -> "İyi"
        score >= 40 -> "Geliştirilebilir"
        else -> "Düzen gerekiyor"
    }
    val recommendation = when {
        ocrPct < 60 -> "Belgelerinize toplu OCR uygulayarak arama hızını artırabilirsiniz."
        catPct < 60 -> "\"${DocumentCategory.OTHER.label}\" belgelerini doğru kategorilere taşıyın."
        pendingDocs > 0 -> "Bekliyor durumundaki $pendingDocs belgeyi gözden geçirmeniz önerilir."
        else -> "Arşiviniz düzenli ve hızlı aramaya hazır."
    }
    return ArchiveHealthScoreSummary(
        scorePercent = score,
        ocrCoveragePercent = ocrPct,
        categorizedPercent = catPct,
        statusLabel = label,
        recommendation = recommendation
    )
}

fun formatArchiveStatsShareReport(
    totalDocs: Int,
    totalPages: Int,
    ocrReadyDocs: Int,
    pendingDocs: Int,
    totalSpendFormatted: String,
    health: ArchiveHealthScoreSummary,
    categoryStats: List<ArchiveCategoryStat>
): String = buildString {
    appendLine("docscanner — Arşiv İstatistik Özeti")
    appendLine("Arşiv Sağlık Puanı: %${health.scorePercent} (${health.statusLabel})")
    appendLine("Toplam Belge: $totalDocs | Toplam Sayfa: $totalPages")
    appendLine("OCR Hazır: $ocrReadyDocs (%${health.ocrCoveragePercent}) | Kategorize: %${health.categorizedPercent}")
    if (pendingDocs > 0) appendLine("Bekleyen Belge: $pendingDocs")
    appendLine("Toplam Fiş/Fatura Harcaması: $totalSpendFormatted")
    val nonZero = categoryStats.filter { it.count > 0 }
    if (nonZero.isNotEmpty()) {
        appendLine("Kategoriler: " + nonZero.joinToString(", ") { "${it.label}: ${it.count}" })
    }
    appendLine("Öneri: ${health.recommendation}")
}

@Composable
fun ArchiveHealthScoreCard(
    health: ArchiveHealthScoreSummary,
    pendingDocs: Int,
    onCopyReport: () -> Unit,
    onShareReport: () -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = when {
        health.scorePercent >= 85 -> OpticalTealLight
        health.scorePercent >= 65 -> ToolAccentSky
        health.scorePercent >= 40 -> AmberHighlightLight
        else -> MaterialTheme.colorScheme.error
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.4f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("archive_health_score_card")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Verified,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(20.dp)
                    )
                    Column {
                        Text(
                            text = "Arşiv Sağlık Puanı",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = health.statusLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = accent,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
                Text(
                    text = "%${health.scorePercent}",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = accent
                )
            }

            LinearProgressIndicator(
                progress = { (health.scorePercent / 100f).coerceIn(0f, 1f) },
                color = accent,
                trackColor = accent.copy(alpha = 0.16f),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(4.dp))
            )

            Text(
                text = "OCR: %${health.ocrCoveragePercent} • Kategorize: %${health.categorizedPercent}" +
                    if (pendingDocs > 0) " • Bekleyen: $pendingDocs" else "",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Text(
                text = health.recommendation,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onCopyReport,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("archive_stats_copy_report_button")
                ) {
                    Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Özeti Kopyala", style = MaterialTheme.typography.labelMedium, maxLines = 1)
                }
                OutlinedButton(
                    onClick = onShareReport,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("archive_stats_share_report_button")
                ) {
                    Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Paylaş", style = MaterialTheme.typography.labelMedium, maxLines = 1)
                }
            }
        }
    }
}
