package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.CloudSync
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.FolderZip
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.backup.DriveBackupFile
import com.example.data.AppSettings
import com.example.scanner.DocumentImageProcessor
import com.example.viewmodel.BackupUiState
import com.example.viewmodel.StorageStats
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BackupSyncScreen(
    settings: AppSettings,
    storageStats: StorageStats,
    lockedCount: Int,
    backupState: BackupUiState,
    onToggleIncludeVault: (Boolean) -> Unit,
    onToggleAutoDriveBackup: (Boolean) -> Unit = {},
    onConnectGoogleDrive: () -> Unit = {},
    onBackupToGoogleDrive: () -> Unit = {},
    onRefreshDriveBackups: () -> Unit = {},
    onRestoreFromDrive: (String) -> Unit = {},
    onDeleteDriveBackup: (String) -> Unit = {},
    onDisconnectGoogleDrive: () -> Unit = {},
    onDriveConsentResult: (Intent?) -> Unit = {},
    onConsumeConsentIntent: () -> Unit = {},
    onBackupToUri: (Uri) -> Unit,
    onShareBackupZip: () -> Unit,
    onRestoreFromUri: (Uri) -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    val dateFormatter = remember { SimpleDateFormat("dd MMM yyyy, HH:mm", Locale("tr", "TR")) }
    val defaultZipName = remember {
        val stamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date())
        "docscanner_yedek_$stamp.zip"
    }
    var pendingDeleteFile by remember { mutableStateOf<DriveBackupFile?>(null) }

    val consentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        onDriveConsentResult(result.data)
    }

    LaunchedEffect(backupState.pendingConsentIntent) {
        val pendingIntent = backupState.pendingConsentIntent ?: return@LaunchedEffect
        onConsumeConsentIntent()
        val request = IntentSenderRequest.Builder(pendingIntent.intentSender).build()
        consentLauncher.launch(request)
    }

    val saveBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/zip")
    ) { uri ->
        if (uri != null) onBackupToUri(uri)
    }

    val restoreBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) onRestoreFromUri(uri)
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface),
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("backup_back_button")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Geri")
                    }
                },
                title = { Text("Google Drive Yedekleme") }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Cloud Status Hero Card
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(46.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.CloudDone,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Google Drive Bulut Yedeği",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Text(
                                text = if (settings.lastBackupAt > 0L) {
                                    "Son yedek: ${dateFormatter.format(Date(settings.lastBackupAt))} (${DocumentImageProcessor.formatBytes(settings.lastBackupSizeBytes)})"
                                } else {
                                    "Henüz yedekleme yapılmadı"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        BackupMiniStat("${storageStats.documentCount}", "Belge")
                        BackupMiniStat("${storageStats.pageCount}", "Sayfa")
                        BackupMiniStat("$lockedCount", "Şifreli")
                        BackupMiniStat(DocumentImageProcessor.formatBytes(storageStats.usedBytes), "Boyut")
                    }
                }
            }

            // Connected Google Account Card
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = if (settings.isDriveConnected) Icons.Rounded.AccountCircle else Icons.Rounded.CloudOff,
                        contentDescription = null,
                        tint = if (settings.isDriveConnected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(30.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (settings.isDriveConnected) {
                                settings.driveAccountName.ifBlank { "Google Hesabı Bağlı" }
                            } else {
                                "Google Drive Hesabı Bağlı Değil"
                            },
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (settings.isDriveConnected) {
                                settings.driveAccountEmail
                            } else {
                                "Tek dokunuşla bulut yedeği için hesabınızı bağlayın"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (settings.isDriveConnected) {
                        IconButton(
                            onClick = onRefreshDriveBackups,
                            enabled = !backupState.isBusy,
                            modifier = Modifier.testTag("backup_drive_refresh_button")
                        ) {
                            Icon(Icons.Rounded.Refresh, contentDescription = "Yedekleri yenile")
                        }
                        TextButton(
                            onClick = onDisconnectGoogleDrive,
                            enabled = !backupState.isBusy
                        ) {
                            Text("Çıkış")
                        }
                    } else {
                        OutlinedButton(
                            onClick = onConnectGoogleDrive,
                            enabled = !backupState.isBusy,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.testTag("backup_drive_connect_button")
                        ) {
                            Text("Bağlan")
                        }
                    }
                }
            }

            // Primary One-Tap Google Drive Backup Button
            Button(
                onClick = onBackupToGoogleDrive,
                enabled = !backupState.isBusy,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("backup_drive_onetap_button")
            ) {
                Icon(Icons.Rounded.CloudUpload, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Google Drive'a Tek Dokunuşla Yedekle")
            }

            // Include vault switch
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Security,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Gizli Kasayı Dahil Et (Şifreli)", style = MaterialTheme.typography.titleSmall)
                        Text(
                            text = "Şifreli dosyalar yedek içinde AES-256 korumalı olarak kalır.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Switch(
                        checked = settings.includeVaultInBackup,
                        onCheckedChange = onToggleIncludeVault,
                        modifier = Modifier.testTag("backup_include_vault_switch")
                    )
                }
            }

            // Auto backup on document save switch
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CloudSync,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Belge Kaydedilince Otomatik Yedekle", style = MaterialTheme.typography.titleSmall)
                        Text(
                            text = if (settings.isDriveConnected) {
                                "Yeni tarama, PDF içe aktarma veya ayırmadan sonra Google Drive'a otomatik yedekler."
                            } else {
                                "Etkinleştirmek için yukarıdan Google Drive hesabınızı bağlayın."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Switch(
                        checked = settings.autoDriveBackupOnSave,
                        onCheckedChange = onToggleAutoDriveBackup,
                        enabled = settings.isDriveConnected || settings.autoDriveBackupOnSave,
                        modifier = Modifier.testTag("backup_auto_drive_switch")
                    )
                }
            }

            // Busy / Status / Error indicator
            if (backupState.isBusy) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.5.dp)
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = backupState.statusText.ifBlank { "İşlem sürüyor…" },
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            } else {
                if (backupState.errorMessage != null) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.errorContainer,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ErrorOutline,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onErrorContainer
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = backupState.errorMessage,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                        }
                    }
                }
                if (backupState.lastResultText.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(backupState.lastResultText, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }

            // Cloud Backups List on Google Drive
            if (settings.isDriveConnected || backupState.driveFiles.isNotEmpty()) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Google Drive Yedekleri",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            TextButton(
                                onClick = onRefreshDriveBackups,
                                enabled = !backupState.isBusy
                            ) {
                                Text("Listeyi Yenile")
                            }
                        }

                        if (backupState.driveFiles.isEmpty()) {
                            Text(
                                text = "Drive hesabınızda kayıtlı docscanner yedeği görünmüyor. Yukarıdaki butonla ilk yedeğinizi yükleyin.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            backupState.driveFiles.forEachIndexed { idx, file ->
                                if (idx > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = file.name,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Medium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        val timeLabel = formatIsoTimestamp(file.modifiedTimeIso)
                                        val sizeLabel = DocumentImageProcessor.formatBytes(file.sizeBytes)
                                        Text(
                                            text = if (timeLabel.isNotBlank()) "$sizeLabel • $timeLabel" else sizeLabel,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    OutlinedButton(
                                        onClick = { onRestoreFromDrive(file.id) },
                                        enabled = !backupState.isBusy,
                                        shape = RoundedCornerShape(10.dp),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                        modifier = Modifier.height(40.dp)
                                    ) {
                                        Icon(Icons.Rounded.CloudDownload, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Yükle", style = MaterialTheme.typography.labelSmall)
                                    }
                                    IconButton(
                                        onClick = { pendingDeleteFile = file },
                                        enabled = !backupState.isBusy
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.DeleteOutline,
                                            contentDescription = "Bulut yedeğini sil",
                                            tint = MaterialTheme.colorScheme.error
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Secondary Offline / File Picker ZIP Fallbacks
            Text(
                text = "Çevrimdışı / Dosya Seçici Seçenekleri",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            OutlinedButton(
                onClick = { saveBackupLauncher.launch(defaultZipName) },
                enabled = !backupState.isBusy,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("backup_to_drive_button")
            ) {
                Icon(Icons.Rounded.FolderZip, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Cihaza / Dosya Seçiciye ZIP Kaydet")
            }

            OutlinedButton(
                onClick = {
                    restoreBackupLauncher.launch(arrayOf("application/zip", "application/x-zip-compressed", "*/*"))
                },
                enabled = !backupState.isBusy,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("backup_restore_button")
            ) {
                Icon(Icons.Rounded.Restore, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("ZIP Dosyasından Geri Yükle")
            }

            OutlinedButton(
                onClick = onShareBackupZip,
                enabled = !backupState.isBusy,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("backup_share_zip_button")
            ) {
                Icon(Icons.Rounded.Share, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Yedek ZIP Dosyasını Paylaş")
            }

            // Helpful guidance card
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "• Tek dokunuşla yedekleme, belgelerinizi Google Drive'ınızdaki \"docscanner Yedekler\" klasörüne doğrudan yükler.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "• Geri yükleme mevcut belgelerinizi silmeden eksik taramaları, klasörleri ve notları arşivinize ekler.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "• Uygulama yalnızca kendi oluşturduğu yedek dosyalarına erişir (drive.file en az yetki ilkesi).",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }

    pendingDeleteFile?.let { target ->
        AlertDialog(
            onDismissRequest = { pendingDeleteFile = null },
            title = { Text("Bulut Yedeğini Sil?") },
            text = { Text("\"${target.name}\" dosyası Google Drive hesabınızdan kalıcı olarak silinecek.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        pendingDeleteFile = null
                        onDeleteDriveBackup(target.id)
                    }
                ) {
                    Text("Sil", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteFile = null }) {
                    Text("İptal")
                }
            }
        )
    }
}

private fun formatIsoTimestamp(iso: String): String {
    if (iso.isBlank()) return ""
    return runCatching {
        val parser = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US)
        val clean = iso.substringBefore(".").substringBefore("Z")
        val date = parser.parse(clean) ?: return ""
        SimpleDateFormat("dd MMM HH:mm", Locale("tr", "TR")).format(date)
    }.getOrDefault("")
}

@Composable
private fun BackupMiniStat(value: String, label: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onPrimaryContainer
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.78f)
        )
    }
}
