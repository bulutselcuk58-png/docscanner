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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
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
import com.example.ui.theme.OpticalTealLight

private const val FRESHNESS_DAY_MS = 24L * 60L * 60L * 1000L

enum class BackupFreshnessLevel(val badgeLabel: String) {
    FRESH("Güncel"),
    AGING("Yaklaşıyor"),
    STALE("Yedek Önerilir"),
    NEVER("Yedek Yok")
}

data class BackupFreshnessStatus(
    val level: BackupFreshnessLevel,
    val newestTimestampMs: Long,
    val ageDays: Int?,
    val headline: String,
    val firestoreLabel: String,
    val driveLabel: String,
    val jsonLabel: String
)

private fun formatChannelAge(timestampMs: Long, nowMs: Long): String {
    if (timestampMs <= 0L) return "Yok"
    val days = ((nowMs - timestampMs).coerceAtLeast(0L) / FRESHNESS_DAY_MS).toInt()
    return when {
        days <= 0 -> "Bugün"
        days == 1 -> "Dün"
        else -> "$days gün önce"
    }
}

/**
 * Computes backup freshness across Firestore, Google Drive, and JSON settings backups
 * using the configured [reminderThresholdDays] (defaults to 7 days when disabled so the strip stays informative).
 */
fun evaluateBackupFreshnessStatus(
    lastFirestoreSyncAtMs: Long,
    lastDriveBackupAtMs: Long,
    lastSettingsBackupAtMs: Long,
    nowMs: Long,
    reminderThresholdDays: Int
): BackupFreshnessStatus {
    val threshold = if (reminderThresholdDays > 0) reminderThresholdDays else 7
    val newest = maxOf(lastFirestoreSyncAtMs, lastDriveBackupAtMs, lastSettingsBackupAtMs)
    val fsLabel = formatChannelAge(lastFirestoreSyncAtMs, nowMs)
    val drLabel = formatChannelAge(lastDriveBackupAtMs, nowMs)
    val jsLabel = formatChannelAge(lastSettingsBackupAtMs, nowMs)

    if (newest <= 0L) {
        return BackupFreshnessStatus(
            level = BackupFreshnessLevel.NEVER,
            newestTimestampMs = 0L,
            ageDays = null,
            headline = "Henüz hiçbir kanaldan yedek alınmadı",
            firestoreLabel = fsLabel,
            driveLabel = drLabel,
            jsonLabel = jsLabel
        )
    }

    val ageDays = ((nowMs - newest).coerceAtLeast(0L) / FRESHNESS_DAY_MS).toInt()
    val approachingThreshold = (threshold * 0.7).toInt().coerceAtLeast(1)
    val level = when {
        ageDays >= threshold -> BackupFreshnessLevel.STALE
        ageDays >= approachingThreshold && threshold >= 3 -> BackupFreshnessLevel.AGING
        else -> BackupFreshnessLevel.FRESH
    }
    val headline = when {
        ageDays <= 0 -> "Yedekleriniz bugün güncellendi"
        ageDays == 1 -> "En güncel yedek 1 gün önce alındı"
        level == BackupFreshnessLevel.STALE -> "En güncel yedek $ageDays gün önce • $threshold gün eşiği aşıldı"
        else -> "En güncel yedek $ageDays gün önce alındı"
    }
    return BackupFreshnessStatus(
        level = level,
        newestTimestampMs = newest,
        ageDays = ageDays,
        headline = headline,
        firestoreLabel = fsLabel,
        driveLabel = drLabel,
        jsonLabel = jsLabel
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BackupFreshnessStatusStrip(
    status: BackupFreshnessStatus,
    isBusy: Boolean,
    primaryActionLabel: String,
    onPrimaryAction: () -> Unit,
    modifier: Modifier = Modifier
) {
    val containerColor = when (status.level) {
        BackupFreshnessLevel.FRESH -> OpticalTealLight.copy(alpha = 0.14f)
        BackupFreshnessLevel.AGING -> MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.65f)
        BackupFreshnessLevel.STALE, BackupFreshnessLevel.NEVER -> MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.6f)
    }
    val accentColor = when (status.level) {
        BackupFreshnessLevel.FRESH -> OpticalTealLight
        BackupFreshnessLevel.AGING -> MaterialTheme.colorScheme.tertiary
        BackupFreshnessLevel.STALE, BackupFreshnessLevel.NEVER -> MaterialTheme.colorScheme.error
    }
    val icon = when (status.level) {
        BackupFreshnessLevel.FRESH -> Icons.Rounded.CheckCircle
        BackupFreshnessLevel.AGING -> Icons.Rounded.Schedule
        BackupFreshnessLevel.STALE, BackupFreshnessLevel.NEVER -> Icons.Rounded.ErrorOutline
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = containerColor,
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.35f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("backup_freshness_status_strip")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = status.level.badgeLabel,
                    tint = accentColor,
                    modifier = Modifier.size(22.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Yedekleme Tazeliği",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = accentColor.copy(alpha = 0.16f)
                        ) {
                            Text(
                                text = status.level.badgeLabel,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = accentColor,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }
                    Text(
                        text = status.headline,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                FreshnessChannelPill("Firestore", status.firestoreLabel)
                FreshnessChannelPill("Drive", status.driveLabel)
                FreshnessChannelPill("JSON", status.jsonLabel)
            }

            if (status.level != BackupFreshnessLevel.FRESH) {
                FilledTonalButton(
                    onClick = onPrimaryAction,
                    enabled = !isBusy,
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = MaterialTheme.colorScheme.surface,
                        contentColor = accentColor
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("backup_freshness_action_button")
                ) {
                    Icon(Icons.Rounded.CloudUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(primaryActionLabel, maxLines = 1)
                }
            }
        }
    }
}

@Composable
private fun FreshnessChannelPill(channel: String, value: String) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
    ) {
        Text(
            text = "$channel: $value",
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}
