package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.DocumentWithPages
import com.example.scanner.DocumentCategory
import com.example.scanner.DocumentWorkflowStatus
import com.example.ui.theme.AmberHighlightLight
import java.io.File
import java.util.Calendar

data class ScanActivityPoint(
    val documentId: Long,
    val createdAtMs: Long,
    val pageCount: Int,
    val status: DocumentWorkflowStatus
)

data class ScanActivitySummary(
    val todayCount: Int,
    val weekCount: Int,
    val pendingCount: Int,
    val totalPages: Int
)

fun computeScanActivitySummary(
    points: List<ScanActivityPoint>,
    nowMs: Long
): ScanActivitySummary {
    val startOfToday = Calendar.getInstance().apply {
        timeInMillis = nowMs
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }.timeInMillis
    val weekCutoff = nowMs - 7L * 24L * 60L * 60L * 1000L

    var today = 0
    var week = 0
    var pending = 0
    var pages = 0

    for (p in points) {
        if (p.createdAtMs >= startOfToday && p.createdAtMs <= nowMs + 60_000L) today++
        if (p.createdAtMs >= weekCutoff && p.createdAtMs <= nowMs + 60_000L) week++
        if (p.status == DocumentWorkflowStatus.PENDING) pending++
        pages += p.pageCount.coerceAtLeast(0)
    }

    return ScanActivitySummary(
        todayCount = today,
        weekCount = week,
        pendingCount = pending,
        totalPages = pages
    )
}

fun buildWorkflowStatusCounts(
    docIds: List<Long>,
    statuses: Map<Long, DocumentWorkflowStatus>
): Map<DocumentWorkflowStatus, Int> {
    val counts = LinkedHashMap<DocumentWorkflowStatus, Int>()
    for (status in DocumentWorkflowStatus.entries) {
        if (status != DocumentWorkflowStatus.NONE) {
            counts[status] = 0
        }
    }
    for (id in docIds) {
        val status = statuses[id] ?: DocumentWorkflowStatus.NONE
        if (status != DocumentWorkflowStatus.NONE) {
            counts[status] = (counts[status] ?: 0) + 1
        }
    }
    return counts
}

fun formatLastActivityLabel(updatedAtMs: Long, nowMs: Long): String {
    if (updatedAtMs <= 0L) return "Yeni"
    val diffMs = (nowMs - updatedAtMs).coerceAtLeast(0L)
    val minutes = diffMs / 60_000L
    val hours = diffMs / 3_600_000L
    val days = diffMs / 86_400_000L
    return when {
        minutes < 2L -> "Az önce"
        minutes < 60L -> "$minutes dk önce"
        hours < 24L -> "$hours sa önce"
        days == 1L -> "Dün"
        days < 7L -> "$days gün önce"
        else -> "${days / 7L} hafta önce"
    }
}

@Composable
fun HomeScanActivitySummaryCard(
    summary: ScanActivitySummary,
    pendingFilterActive: Boolean,
    onTapPendingFilter: () -> Unit,
    onTapStats: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
            .fillMaxWidth()
            .testTag("home_activity_summary_card")
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Günlük & Haftalık Tarama Özeti",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "İstatistikler",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { onTapStats() }
                        .padding(horizontal = 6.dp, vertical = 4.dp)
                        .testTag("home_activity_stats_link")
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ActivityStatTile(
                    value = "${summary.todayCount}",
                    label = "Bugün",
                    accentColor = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f)
                )
                ActivityStatTile(
                    value = "${summary.weekCount}",
                    label = "7 Gün",
                    accentColor = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.weight(1f)
                )
                ActivityStatTile(
                    value = "${summary.pendingCount}",
                    label = "Bekleyen",
                    accentColor = if (summary.pendingCount > 0) AmberHighlightLight else MaterialTheme.colorScheme.onSurfaceVariant,
                    highlighted = pendingFilterActive,
                    onClick = onTapPendingFilter,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("home_summary_pending_tile")
                )
                ActivityStatTile(
                    value = "${summary.totalPages}",
                    label = "Sayfa",
                    accentColor = MaterialTheme.colorScheme.tertiary,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun ActivityStatTile(
    value: String,
    label: String,
    accentColor: Color,
    highlighted: Boolean = false,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val baseModifier = if (onClick != null) {
        modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(12.dp))
            .clickable { onClick() }
    } else {
        modifier.clip(RoundedCornerShape(12.dp))
    }
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (highlighted) accentColor.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(
            width = if (highlighted) 1.5.dp else 1.dp,
            color = if (highlighted) accentColor else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)
        ),
        modifier = baseModifier
    ) {
        Column(
            modifier = Modifier.padding(vertical = 8.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = accentColor,
                maxLines = 1
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun HomeContinueDocumentCard(
    doc: DocumentWithPages,
    status: DocumentWorkflowStatus,
    nowMs: Long,
    onOpen: () -> Unit,
    onSharePdf: () -> Unit,
    modifier: Modifier = Modifier
) {
    val category = DocumentCategory.fromKey(doc.document.categoryKey)
    val thumbPath = doc.sortedPages.firstOrNull()?.processedPath
    val lastActivity = formatLastActivityLabel(doc.document.updatedAt, nowMs)

    Surface(
        onClick = onOpen,
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.42f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.32f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("home_continue_doc_card")
    ) {
        Row(
            modifier = Modifier.padding(start = 12.dp, top = 10.dp, bottom = 10.dp, end = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (!thumbPath.isNullOrBlank() && File(thumbPath).exists()) {
                AsyncImage(
                    model = File(thumbPath),
                    contentDescription = doc.document.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(50.dp)
                        .clip(RoundedCornerShape(10.dp))
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(50.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Description,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.History,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(13.dp)
                    )
                    Text(
                        text = "Kaldığın yerden devam et • $lastActivity",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text(
                    text = doc.document.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "${category.label} • ${doc.pages.size} sayfa",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (status != DocumentWorkflowStatus.NONE) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(Color(status.colorArgb))
                        )
                        Text(
                            text = status.label,
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(status.colorArgb),
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1
                        )
                    }
                }
            }
            IconButton(
                onClick = onSharePdf,
                modifier = Modifier.testTag("home_continue_doc_share")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Share,
                    contentDescription = "PDF paylaş",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                contentDescription = "Belgeyi aç",
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .padding(end = 6.dp)
                    .size(18.dp)
            )
        }
    }
}

@Composable
fun HomeWorkflowStatusFilterRow(
    selectedStatus: DocumentWorkflowStatus?,
    statusCounts: Map<DocumentWorkflowStatus, Int>,
    onSelectStatus: (DocumentWorkflowStatus?) -> Unit,
    modifier: Modifier = Modifier
) {
    val activeStatuses = listOf(
        DocumentWorkflowStatus.PENDING,
        DocumentWorkflowStatus.APPROVED,
        DocumentWorkflowStatus.PAID,
        DocumentWorkflowStatus.REJECTED,
        DocumentWorkflowStatus.ARCHIVED
    )
    LazyRow(
        contentPadding = PaddingValues(vertical = 2.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = modifier
    ) {
        item(key = "status_all") {
            FilterChip(
                selected = selectedStatus == null,
                onClick = { onSelectStatus(null) },
                label = { Text("Tüm Durumlar", style = MaterialTheme.typography.labelSmall) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                    selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.testTag("home_status_filter_all")
            )
        }
        items(activeStatuses, key = { it.key }) { status ->
            val count = statusCounts[status] ?: 0
            val selected = selectedStatus == status
            FilterChip(
                selected = selected,
                onClick = { onSelectStatus(if (selected) null else status) },
                leadingIcon = {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(Color(status.colorArgb))
                    )
                },
                label = {
                    Text(
                        text = if (count > 0) "${status.label} ($count)" else status.label,
                        style = MaterialTheme.typography.labelSmall
                    )
                },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = Color(status.colorArgb).copy(alpha = 0.18f),
                    selectedLabelColor = Color(status.colorArgb)
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.testTag("home_status_filter_${status.key.lowercase()}")
            )
        }
    }
}
