package com.example.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.DriveFileMove
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.AppSettings
import com.example.data.formatLastSettingsBackupLabel
import com.example.scanner.DocumentImageProcessor
import com.example.ui.components.SettingsSectionCard
import com.example.ui.components.SettingsSwitchRow
import com.example.ui.components.formatBackupReminderIntervalLabel
import com.example.viewmodel.StorageStats

@Composable
internal fun SettingsStorageBackupSection(
    settings: AppSettings,
    storageStats: StorageStats,
    isFirestoreAuthenticated: Boolean,
    firestoreUserEmail: String,
    firestoreCloudDocCount: Int,
    onOpenBackup: () -> Unit,
    onToggleAutoFirestoreSync: (Boolean) -> Unit,
    onToggleAutoDriveBackup: (Boolean) -> Unit,
    onSelectBackupReminderDays: (Int) -> Unit,
    onOpenCategoryRules: () -> Unit,
    onClearCache: () -> Unit,
    onOpenStorageHygiene: () -> Unit,
    onOpenTrash: () -> Unit,
    onSelectTrashRetentionDays: (Int) -> Unit,
    onExportSettingsJson: () -> Unit,
    onImportSettingsJson: () -> Unit
) {
    SettingsSectionCard(
        title = stringResource(R.string.settings_storage_section),
        icon = Icons.Rounded.Storage
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { onOpenBackup() }
                .padding(horizontal = 16.dp, vertical = 14.dp)
                .testTag("settings_backup_row"),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Rounded.CloudUpload,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text("Bulut Senkronizasyon & Yedekleme", style = MaterialTheme.typography.titleSmall)
                Text(
                    text = when {
                        isFirestoreAuthenticated ->
                            "Firestore ($firestoreCloudDocCount belge) • Drive • .dsvault"
                        settings.lastBackupAt > 0L ->
                            "Son Drive yedeği: ${DocumentImageProcessor.formatBytes(settings.lastBackupSizeBytes)}"
                        else ->
                            "Firebase Firestore, Google Drive ve şifreli .dsvault"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Icon(
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        SettingsSwitchRow(
            title = "Otomatik Firestore Bulut Senkronizasyonu",
            subtitle = if (isFirestoreAuthenticated) {
                "${firestoreUserEmail.ifBlank { "Google hesabı" }} ile belgeleri otomatik eşitler"
            } else {
                "Etkinleştirmek için yukarıdan Google hesabınızla giriş yapın"
            },
            checked = settings.autoFirestoreSyncOnSave,
            onCheckedChange = onToggleAutoFirestoreSync,
            testTag = "settings_auto_firestore_sync_switch"
        )
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        SettingsSwitchRow(
            title = "Belge Kaydedilince Otomatik Drive Yedeği",
            subtitle = if (settings.isDriveConnected) {
                "${settings.driveAccountEmail} hesabına otomatik yedekler"
            } else {
                "Önce yukarıdan Google Drive hesabınızı bağlayın"
            },
            checked = settings.autoDriveBackupOnSave,
            onCheckedChange = onToggleAutoDriveBackup,
            testTag = "settings_auto_drive_backup_switch"
        )
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp)
                .testTag("settings_backup_reminder_interval_section"),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Column {
                Text(
                    text = "Yedekleme Hatırlatma Aralığı",
                    style = MaterialTheme.typography.titleSmall
                )
                Text(
                    text = if (settings.backupReminderDays <= 0) {
                        "Ana ekranda yedekleme hatırlatması gösterilmez"
                    } else {
                        "Son yedekleme ${settings.backupReminderDays} günü geçince ana ekranda nazikçe hatırlatır"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(3, 7, 14, 30, 0).forEach { days ->
                    val label = formatBackupReminderIntervalLabel(days)
                    FilterChip(
                        selected = settings.backupReminderDays == days,
                        onClick = { onSelectBackupReminderDays(days) },
                        label = { Text(label) },
                        modifier = Modifier.testTag("settings_backup_reminder_days_$days")
                    )
                }
            }
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { onOpenCategoryRules() }
                .padding(horizontal = 16.dp, vertical = 14.dp)
                .testTag("settings_category_rules_row"),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.DriveFileMove,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text("Akıllı Klasör Kuralları", style = MaterialTheme.typography.titleSmall)
                Text(
                    text = if (settings.categoryFolderRules.isEmpty()) {
                        "Kategoriye göre otomatik klasör ata"
                    } else {
                        "${settings.categoryFolderRules.size} kural aktif"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Icon(
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text("Toplam Arşiv", style = MaterialTheme.typography.titleSmall)
                Text(
                    text = "${storageStats.documentCount} belge • ${storageStats.pageCount} sayfa",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(
                text = DocumentImageProcessor.formatBytes(storageStats.usedBytes),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary
            )
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { onClearCache() }
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Rounded.CleaningServices,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text("Önbelleği Temizle", style = MaterialTheme.typography.titleSmall)
                Text(
                    text = "Geçici PDF ve tarama dosyaları (${DocumentImageProcessor.formatBytes(storageStats.cacheBytes)})",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { onOpenStorageHygiene() }
                .padding(horizontal = 16.dp, vertical = 14.dp)
                .testTag("settings_storage_hygiene_row"),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Rounded.Storage,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text("Yinelenenler & Büyük Dosyalar", style = MaterialTheme.typography.titleSmall)
                Text(
                    text = "Kopya belgeleri bul ve depolama alanı aç",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Icon(
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { onOpenTrash() }
                .padding(horizontal = 16.dp, vertical = 14.dp)
                .testTag("settings_trash_row"),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Rounded.DeleteOutline,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text("Çöp Kutusu", style = MaterialTheme.typography.titleSmall)
                Text(
                    text = "${storageStats.trashedCount} belge • ${settings.trashRetentionDays} gün saklanır",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Icon(
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp)
                .testTag("settings_trash_retention_section"),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Column {
                Text(
                    text = "Çöp Kutusu Otomatik Temizleme",
                    style = MaterialTheme.typography.titleSmall
                )
                Text(
                    text = "Silinen belgeler ${settings.trashRetentionDays} gün sonra kalıcı temizlenir",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(7, 14, 30, 60).forEach { days ->
                    FilterChip(
                        selected = settings.trashRetentionDays == days,
                        onClick = { onSelectTrashRetentionDays(days) },
                        label = { Text("$days gün") },
                        modifier = Modifier.testTag("settings_trash_retention_days_$days")
                    )
                }
            }
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp)
                .testTag("settings_json_backup_section"),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "Ayarlar ve PDF Profilleri Yedeği",
                    style = MaterialTheme.typography.titleSmall
                )
                Text(
                    text = "Tercihler ve özel PDF profillerini JSON olarak yedekleyin veya geri yükleyin. PIN ve hesap bilgileri yedeğe dahil edilmez.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = formatLastSettingsBackupLabel(settings.lastSettingsBackupAt),
                    style = MaterialTheme.typography.labelSmall,
                    color = if (settings.lastSettingsBackupAt > 0L) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    modifier = Modifier.testTag("settings_last_backup_label")
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilledTonalButton(
                    onClick = onExportSettingsJson,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("settings_export_backup_btn")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.FileUpload,
                        contentDescription = null
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Dışa Aktar", maxLines = 1)
                }
                OutlinedButton(
                    onClick = onImportSettingsJson,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("settings_import_backup_btn")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.FileDownload,
                        contentDescription = null
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Geri Yükle", maxLines = 1)
                }
            }
        }
    }
}
