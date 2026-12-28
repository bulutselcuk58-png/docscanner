package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.CompareArrows
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.backup.CloudSyncConflict
import com.example.ui.theme.AmberHighlightLight
import java.text.SimpleDateFormat
import java.util.Date

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CloudConflictCompareDialog(
    conflict: CloudSyncConflict,
    dateFormatter: SimpleDateFormat,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onPushLocalToCloud: () -> Unit,
    onRestoreCloudToLocal: () -> Unit
) {
    val local = conflict.localSnapshot
    val cloud = conflict.cloudDoc
    val localDate = local.updatedAt.takeIf { it > 0L }?.let { dateFormatter.format(Date(it)) } ?: "Bilinmiyor"
    val cloudMs = cloud.updatedAt?.toDate()?.time ?: cloud.clientUpdatedAt.takeIf { it > 0L }
    val cloudDate = cloudMs?.let { dateFormatter.format(Date(it)) } ?: "Bilinmiyor"
    val amber = AmberHighlightLight

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(22.dp),
        icon = {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.CompareArrows,
                contentDescription = null,
                tint = amber
            )
        },
        title = {
            Text(
                text = "Yerel ve Bulut Farkı",
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    conflict.reasons.forEach { reason ->
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = amber.copy(alpha = 0.14f)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.WarningAmber,
                                    contentDescription = null,
                                    tint = amber,
                                    modifier = Modifier.size(13.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = reason,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = amber
                                )
                            }
                        }
                    }
                }

                ConflictVersionCard(
                    badge = "Cihazdaki Kopya",
                    title = local.title.ifBlank { "Belge" },
                    dateText = localDate,
                    pageCountText = "${local.pageCount} sayfa",
                    tags = local.tags,
                    ocrSnippet = local.extractedText.trim().take(120),
                    accentColor = MaterialTheme.colorScheme.primary
                )

                ConflictVersionCard(
                    badge = "Buluttaki Kopya",
                    title = cloud.title.ifBlank { "Belge" },
                    dateText = cloudDate,
                    pageCountText = "${cloud.pageCount} sayfa",
                    tags = cloud.tags,
                    ocrSnippet = cloud.extractedText.trim().take(120),
                    accentColor = MaterialTheme.colorScheme.secondary
                )

                if (cloud.locked || local.isLocked) {
                    Text(
                        text = "Not: Kilitli kasa görselleri gizlilik için buluta yüklenmez.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = onPushLocalToCloud,
                        enabled = !isBusy,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("cloud_conflict_push_local_button")
                    ) {
                        Icon(Icons.Rounded.CloudUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Yereli Buluta Gönder")
                    }
                    OutlinedButton(
                        onClick = onRestoreCloudToLocal,
                        enabled = !isBusy && !cloud.locked,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("cloud_conflict_restore_cloud_button")
                    ) {
                        Icon(Icons.Rounded.CloudDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (cloud.locked) "Kasa Gizli (İndirilemez)" else "Bulutu Cihaza Al")
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Kapat") }
        }
    )
}

@Composable
private fun ConflictVersionCard(
    badge: String,
    title: String,
    dateText: String,
    pageCountText: String,
    tags: List<String>,
    ocrSnippet: String,
    accentColor: Color
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.35f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = badge,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = accentColor
            )
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "$pageCountText • $dateText",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            val cleanTags = tags.map { it.trim() }.filter { it.isNotEmpty() }
            if (cleanTags.isNotEmpty()) {
                Text(
                    text = cleanTags.joinToString(" ") { "#$it" },
                    style = MaterialTheme.typography.labelSmall,
                    color = accentColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (ocrSnippet.isNotBlank()) {
                Text(
                    text = ocrSnippet,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
