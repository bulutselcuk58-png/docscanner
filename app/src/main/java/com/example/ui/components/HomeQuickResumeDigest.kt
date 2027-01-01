package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import com.example.data.DocumentWithPages
import java.util.Locale

data class DuplicateDocumentHint(
    val normalizedTitle: String,
    val displayTitle: String,
    val docIds: List<Long>,
    val pageCount: Int
)

data class HomeDigestSummary(
    val resumeDoc: DocumentWithPages? = null,
    val pinnedCount: Int = 0,
    val reminderCount: Int = 0,
    val duplicateGroups: List<DuplicateDocumentHint> = emptyList()
) {
    val duplicateExtraCount: Int
        get() = duplicateGroups.sumOf { (it.docIds.size - 1).coerceAtLeast(0) }
}

private fun normalizeDuplicateTitle(raw: String): String {
    return raw.trim()
        .lowercase(Locale.forLanguageTag("tr-TR"))
        .replace(Regex("\\s+"), " ")
}

/**
 * Pure-Kotlin detector identifying likely duplicate scans that share the exact same
 * normalized title and non-zero page count.
 */
fun detectLikelyDuplicateDocuments(
    documents: List<DocumentWithPages>
): List<DuplicateDocumentHint> {
    if (documents.size < 2) return emptyList()
    return documents
        .filter { it.document.title.isNotBlank() && it.pages.isNotEmpty() }
        .groupBy { normalizeDuplicateTitle(it.document.title) to it.pages.size }
        .values
        .filter { it.size >= 2 }
        .map { group ->
            val sorted = group.sortedByDescending { it.document.updatedAt }
            DuplicateDocumentHint(
                normalizedTitle = normalizeDuplicateTitle(sorted.first().document.title),
                displayTitle = sorted.first().document.title.trim(),
                docIds = sorted.map { it.document.id },
                pageCount = sorted.first().pages.size
            )
        }
        .sortedByDescending { it.docIds.size }
}

fun computeHomeDigestSummary(
    documents: List<DocumentWithPages>,
    recentDocIds: List<Long> = emptyList()
): HomeDigestSummary {
    if (documents.isEmpty()) return HomeDigestSummary()
    val byId = documents.associateBy { it.document.id }
    val resume = recentDocIds.firstNotNullOfOrNull { byId[it] }
        ?: documents.maxByOrNull { it.document.updatedAt }
    val pinnedCount = documents.count { it.document.isPinned }
    val reminderCount = documents.count { it.document.reminderAt != null }
    val duplicates = detectLikelyDuplicateDocuments(documents)
    return HomeDigestSummary(
        resumeDoc = resume,
        pinnedCount = pinnedCount,
        reminderCount = reminderCount,
        duplicateGroups = duplicates
    )
}

@Composable
fun HomeQuickResumeDigestCard(
    digest: HomeDigestSummary,
    onOpenDocument: (Long) -> Unit,
    onFilterPinned: () -> Unit,
    onFilterReminders: () -> Unit,
    modifier: Modifier = Modifier
) {
    val resume = digest.resumeDoc ?: return
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
            .fillMaxWidth()
            .testTag("home_quick_resume_digest_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 48.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { onOpenDocument(resume.document.id) }
                    .padding(horizontal = 4.dp, vertical = 4.dp)
                    .testTag("home_quick_resume_row"),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.size(38.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.History,
                            contentDescription = "Son açılan belgeye devam et",
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Kaldığınız yerden devam edin",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = resume.document.title.ifBlank { "Adsız Belge" },
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "${resume.pages.size} s.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.width(4.dp))
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                    contentDescription = "Aç",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    onClick = onFilterPinned,
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("home_digest_pinned_chip")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PushPin,
                            contentDescription = "Sabitlenmiş belgeleri filtrele",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = "${digest.pinnedCount} Sabit",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1
                        )
                    }
                }
                Surface(
                    onClick = onFilterReminders,
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("home_digest_reminders_chip")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.NotificationsActive,
                            contentDescription = "Hatırlatıcılı belgeleri filtrele",
                            tint = MaterialTheme.colorScheme.tertiary,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = "${digest.reminderCount} Hatırlatıcı",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1
                        )
                    }
                }
            }

            if (digest.duplicateGroups.isNotEmpty()) {
                val topDuplicate = digest.duplicateGroups.first()
                Surface(
                    onClick = { onOpenDocument(topDuplicate.docIds.first()) },
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.5f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("home_digest_duplicate_reminder")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ContentCopy,
                            contentDescription = "Olası çift taramayı incele",
                            tint = MaterialTheme.colorScheme.onTertiaryContainer,
                            modifier = Modifier.size(16.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Olası ${digest.duplicateExtraCount} çift tarama algılandı",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onTertiaryContainer,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "\"${topDuplicate.displayTitle}\" (${topDuplicate.docIds.size} kopya • ${topDuplicate.pageCount} s.)",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.8f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Text(
                            text = "İncele",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }
    }
}
