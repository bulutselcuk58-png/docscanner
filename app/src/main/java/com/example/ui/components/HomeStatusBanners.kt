package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.StopCircle
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.DocumentWithPages
import com.example.viewmodel.OcrIndexUiState

private const val MILLIS_PER_DAY = 24L * 60L * 60L * 1000L

/**
 * Pure helper returning documents that have at least one page but no extracted OCR text yet.
 */
fun filterDocumentsMissingOcr(docs: List<DocumentWithPages>): List<DocumentWithPages> =
    docs.filter { it.document.extractedText.isBlank() && it.sortedPages.isNotEmpty() }

/**
 * Pure helper deciding whether the gentle stale-backup reminder banner should be visible.
 * - Hidden when the archive has no documents.
 * - Hidden when the most recent local backup or cloud sync is newer than [staleThresholdDays].
 * - Hidden for [snoozeDays] after the user taps "Sonra" / close.
 */
fun shouldShowStaleBackupReminder(
    docCount: Int,
    lastBackupAtMs: Long,
    dismissedAtMs: Long,
    nowMs: Long,
    staleThresholdDays: Int = 7,
    snoozeDays: Int = 3
): Boolean {
    if (docCount <= 0 || staleThresholdDays <= 0) return false
    val staleMs = staleThresholdDays * MILLIS_PER_DAY
    val snoozeMs = snoozeDays.coerceAtLeast(1) * MILLIS_PER_DAY

    val isBackupStale = lastBackupAtMs <= 0L || (nowMs - lastBackupAtMs) >= staleMs
    if (!isBackupStale) return false

    if (dismissedAtMs > 0L && (nowMs - dismissedAtMs) < snoozeMs) {
        return false
    }
    return true
}

/**
 * Pure helper formatting a concise Turkish label for the backup reminder interval setting.
 */
fun formatBackupReminderIntervalLabel(days: Int): String =
    if (days <= 0) "Kapalı" else "$days gün"

/**
 * Pure helper producing a concise Turkish subtitle for the stale-backup reminder.
 */
fun formatStaleBackupSubtitle(lastBackupAtMs: Long, nowMs: Long): String {
    if (lastBackupAtMs <= 0L) {
        return "Henüz yedek alınmadı • Belgelerinizi güvene alın"
    }
    val elapsedDays = ((nowMs - lastBackupAtMs).coerceAtLeast(0L) / MILLIS_PER_DAY).toInt()
    return if (elapsedDays <= 0) {
        "Son yedekleme güncel"
    } else {
        "Son yedek $elapsedDays gün önce • Yeni belgeler koruma dışı olabilir"
    }
}

/**
 * Prominent, compact one-tap batch OCR banner for HomeScreen.
 * Shows live progress with a Stop button while indexing, or a quick scan trigger when docs lack OCR.
 */
@Composable
fun HomeBatchOcrBanner(
    missingOcrCount: Int,
    ocrIndexState: OcrIndexUiState,
    onStartBatchOcr: () -> Unit,
    onCancelBatchOcr: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (!ocrIndexState.isIndexing && missingOcrCount <= 0) return

    val isIndexing = ocrIndexState.isIndexing
    val progress = if (isIndexing && ocrIndexState.totalDocs > 0) {
        (ocrIndexState.currentDoc.toFloat() / ocrIndexState.totalDocs.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.28f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("home_batch_ocr_banner")
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.secondary.copy(alpha = 0.14f),
                    modifier = Modifier.size(36.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        if (isIndexing) {
                            CircularProgressIndicator(
                                strokeWidth = 2.2.dp,
                                color = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(18.dp)
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isIndexing) {
                            "OCR Taranıyor (${ocrIndexState.currentDoc}/${ocrIndexState.totalDocs})"
                        } else {
                            "$missingOcrCount belgede OCR metni eksik"
                        },
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (isIndexing) {
                            "Tamamlanan belgeler hemen aranabilir olur"
                        } else {
                            "Tam metin arama için tek dokunuşla tarayın"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.78f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (isIndexing) {
                    TextButton(
                        onClick = onCancelBatchOcr,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        modifier = Modifier.testTag("home_batch_ocr_cancel_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.StopCircle,
                            contentDescription = "Toplu OCR taramasını durdur",
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Durdur",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                } else {
                    Button(
                        onClick = onStartBatchOcr,
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.secondary,
                            contentColor = MaterialTheme.colorScheme.onSecondary
                        ),
                        modifier = Modifier.testTag("home_batch_ocr_button")
                    ) {
                        Text(
                            text = "Toplu Tara",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    }
                }
            }

            if (isIndexing) {
                LinearProgressIndicator(
                    progress = { progress },
                    color = MaterialTheme.colorScheme.secondary,
                    trackColor = MaterialTheme.colorScheme.secondary.copy(alpha = 0.18f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(5.dp)
                        .clip(RoundedCornerShape(999.dp))
                )
            }
        }
    }
}

/**
 * Gentle, dismissible reminder banner shown on HomeScreen when backup/sync is stale.
 */
@Composable
fun HomeStaleBackupBanner(
    lastBackupAtMs: Long,
    nowMs: Long,
    onOpenBackup: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.55f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.28f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("home_stale_backup_banner")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, top = 8.dp, bottom = 8.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.14f),
                modifier = Modifier.size(34.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CloudUpload,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.tertiary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Yedekleme hatırlatması",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onTertiaryContainer,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = formatStaleBackupSubtitle(lastBackupAtMs, nowMs),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.8f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            TextButton(
                onClick = onOpenBackup,
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                modifier = Modifier.testTag("home_stale_backup_action_button")
            ) {
                Text(
                    text = "Yedekle",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.tertiary
                )
            }

            IconButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("home_stale_backup_dismiss_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "Hatırlatmayı ertele",
                    tint = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.72f),
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}
