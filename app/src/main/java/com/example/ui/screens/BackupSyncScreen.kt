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
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.CloudSync
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.EnhancedEncryption
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.FolderZip
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.backup.CloudDocument
import com.example.backup.DriveBackupFile
import com.example.backup.FirestoreSyncUiState
import com.example.core.safeLaunchActivityResult
import com.example.data.AppSettings
import com.example.data.formatLastSettingsBackupLabel
import com.example.scanner.DocumentCategory
import com.example.scanner.DocumentImageProcessor
import com.example.ui.components.BackupFreshnessStatusStrip
import com.example.ui.components.evaluateBackupFreshnessStatus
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
    onCreateEncryptedBackupToUri: (Uri, String) -> Unit = { _, _ -> },
    onShareEncryptedBackup: (String) -> Unit = {},
    onSmartRestoreFromUri: (Uri) -> Unit = onRestoreFromUri,
    onSubmitEncryptedRestorePassword: (String) -> Unit = {},
    onDismissEncryptedRestorePrompt: () -> Unit = {},
    firestoreSyncState: FirestoreSyncUiState = FirestoreSyncUiState(),
    onAttemptSilentFirestoreSignIn: () -> Unit = {},
    onSignInFirestore: () -> Unit = {},
    onSignOutFirestore: () -> Unit = {},
    onSyncToFirestore: () -> Unit = {},
    onRestoreFromFirestore: () -> Unit = {},
    onDeleteCloudDocument: (String) -> Unit = {},
    onToggleAutoFirestoreSync: (Boolean) -> Unit = {},
    onOpenCloudArchive: () -> Unit = {},
    onOpenQuickCommand: () -> Unit = {},
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    val backupContext = LocalContext.current

    LaunchedEffect(Unit) {
        if (!firestoreSyncState.isAuthenticated) {
            onAttemptSilentFirestoreSignIn()
        }
    }

    val dateFormatter = remember { SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.forLanguageTag("tr-TR")) }
    val defaultZipName = remember {
        val stamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date())
        "docscanner_yedek_$stamp.zip"
    }
    val defaultEncryptedName = remember {
        val stamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date())
        "docscanner_sifreli_yedek_$stamp.dsvault"
    }
    var pendingDeleteFile by remember { mutableStateOf<DriveBackupFile?>(null) }
    var pendingDeleteCloudDoc by remember { mutableStateOf<CloudDocument?>(null) }
    var encryptedExportMode by remember { mutableStateOf<String?>(null) } // "SAVE" | "SHARE"
    var pendingEncryptedExportPassword by remember { mutableStateOf("") }

    val consentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        onDriveConsentResult(result.data)
    }

    LaunchedEffect(backupState.pendingConsentIntent) {
        val pendingIntent = backupState.pendingConsentIntent ?: return@LaunchedEffect
        onConsumeConsentIntent()
        val request = IntentSenderRequest.Builder(pendingIntent.intentSender).build()
        safeLaunchActivityResult(
            context = backupContext,
            launcher = consentLauncher,
            input = request,
            source = "Google Drive İzin Ekranı",
            fallbackMessage = "Google Drive izin penceresi açılamadı."
        )
    }

    val saveBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/zip")
    ) { uri ->
        if (uri != null) onBackupToUri(uri)
    }

    val saveEncryptedBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/octet-stream")
    ) { uri ->
        val pwd = pendingEncryptedExportPassword
        pendingEncryptedExportPassword = ""
        if (uri != null && pwd.length >= 4) {
            onCreateEncryptedBackupToUri(uri, pwd)
        }
    }

    val restoreBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) onSmartRestoreFromUri(uri)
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
                title = { Text("Bulut Yedekleme ve Senkronizasyon") },
                actions = {
                    IconButton(
                        onClick = onOpenQuickCommand,
                        modifier = Modifier.testTag("backup_quick_command_button")
                    ) {
                        Icon(Icons.Rounded.Bolt, contentDescription = "Hızlı komut ve arama")
                    }
                }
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
            val freshnessStatus = remember(
                settings.lastFirestoreSyncAt,
                settings.lastBackupAt,
                settings.lastSettingsBackupAt,
                settings.backupReminderDays
            ) {
                evaluateBackupFreshnessStatus(
                    lastFirestoreSyncAtMs = settings.lastFirestoreSyncAt,
                    lastDriveBackupAtMs = settings.lastBackupAt,
                    lastSettingsBackupAtMs = settings.lastSettingsBackupAt,
                    nowMs = System.currentTimeMillis(),
                    reminderThresholdDays = settings.backupReminderDays
                )
            }
            BackupFreshnessStatusStrip(
                status = freshnessStatus,
                isBusy = backupState.isBusy || firestoreSyncState.isSyncing,
                primaryActionLabel = when {
                    firestoreSyncState.isAuthenticated -> "Şimdi Buluta Eşitle"
                    settings.isDriveConnected -> "Şimdi Google Drive'a Yedekle"
                    else -> "Google Drive'a Yedekle"
                },
                onPrimaryAction = {
                    if (firestoreSyncState.isAuthenticated) {
                        onSyncToFirestore()
                    } else {
                        onBackupToGoogleDrive()
                    }
                }
            )

            // Firebase Firestore Real-Time Cloud Sync Card
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.30f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("firestore_sync_hero_card")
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
                                    imageVector = Icons.Rounded.CloudSync,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Firebase Firestore Bulut Senkronizasyonu",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                            Text(
                                text = if (firestoreSyncState.isAuthenticated) {
                                    firestoreSyncState.userEmail.ifBlank { "Google hesabıyla oturum açıldı" }
                                } else {
                                    "Belgelerinizi cihazlar arasında gerçek zamanlı yedekleyin"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.85f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (firestoreSyncState.isAuthenticated) {
                            TextButton(
                                onClick = onSignOutFirestore,
                                enabled = !firestoreSyncState.isSyncing,
                                modifier = Modifier.testTag("firestore_signout_button")
                            ) {
                                Text("Çıkış")
                            }
                        }
                    }

                    if (!firestoreSyncState.isAuthenticated) {
                        if (!firestoreSyncState.isCloudAvailable) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.errorContainer,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.ErrorOutline,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onErrorContainer,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = "Bulut senkronizasyonu bu APK sürümünde yapılandırılmamış. google-services.json ekli güncel sürümü yükleyin.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onErrorContainer,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        } else {
                            Text(
                                text = "Belgeler, klasörler ve OCR metinleri yalnızca Google hesabınıza özel şifreli bulut alanında saklanır.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.85f)
                            )
                        }
                        Button(
                            onClick = onSignInFirestore,
                            enabled = firestoreSyncState.isCloudAvailable &&
                                !firestoreSyncState.isSigningIn &&
                                !firestoreSyncState.isSyncing,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("firestore_google_signin_button")
                        ) {
                            if (firestoreSyncState.isSigningIn) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    strokeWidth = 2.dp
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Google ile Giriş Yapılıyor…")
                            } else {
                                Icon(Icons.Rounded.AccountCircle, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    if (firestoreSyncState.isCloudAvailable) {
                                        "Google ile Giriş Yap ve Bulutu Aç"
                                    } else {
                                        "Bulut Yapılandırması Bekleniyor"
                                    }
                                )
                            }
                        }
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            BackupMiniStat("${firestoreSyncState.cloudDocuments.size}", "Bulut Belge")
                            BackupMiniStat("${firestoreSyncState.cloudFolders.size}", "Bulut Klasör")
                            BackupMiniStat(
                                value = if (settings.lastFirestoreSyncAt > 0L) {
                                    SimpleDateFormat("HH:mm", Locale.forLanguageTag("tr-TR")).format(Date(settings.lastFirestoreSyncAt))
                                } else {
                                    "—"
                                },
                                label = "Son Eşitleme"
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = onSyncToFirestore,
                                enabled = !firestoreSyncState.isSyncing,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(50.dp)
                                    .testTag("firestore_sync_now_button")
                            ) {
                                Icon(Icons.Rounded.CloudUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Buluta Eşitle")
                            }
                            OutlinedButton(
                                onClick = onRestoreFromFirestore,
                                enabled = !firestoreSyncState.isSyncing,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(50.dp)
                                    .testTag("firestore_restore_now_button")
                            ) {
                                Icon(Icons.Rounded.CloudDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Buluttan Al")
                            }
                        }

                        OutlinedButton(
                            onClick = onOpenCloudArchive,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("backup_open_cloud_archive_button")
                        ) {
                            Icon(Icons.Rounded.CloudDone, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Bulut Arşivini Aç (Etiketle Filtrele)")
                        }

                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Otomatik Firestore Senkronizasyonu",
                                        style = MaterialTheme.typography.titleSmall
                                    )
                                    Text(
                                        text = "Tarama veya düzenleme sonrası değişiklikleri buluta otomatik eşitler.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Switch(
                                    checked = settings.autoFirestoreSyncOnSave,
                                    onCheckedChange = onToggleAutoFirestoreSync,
                                    enabled = !firestoreSyncState.isSyncing,
                                    modifier = Modifier.testTag("firestore_auto_sync_switch")
                                )
                            }
                        }
                    }

                    if (firestoreSyncState.isSyncing) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = firestoreSyncState.syncStatusText.ifBlank { "Bulutla eşitleniyor…" },
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    } else {
                        if (!firestoreSyncState.errorMessage.isNullOrBlank()) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.errorContainer,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.ErrorOutline,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onErrorContainer,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = firestoreSyncState.errorMessage,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onErrorContainer
                                    )
                                }
                            }
                        } else if (firestoreSyncState.lastResultText.isNotBlank()) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.CheckCircle,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = firestoreSyncState.lastResultText,
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                }
                            }
                        }
                    }

                    if (firestoreSyncState.isAuthenticated) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("firestore_cloud_docs_list")
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "Buluttaki Belgeler (${firestoreSyncState.cloudDocuments.size})",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                if (firestoreSyncState.isCloudLoading) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = "Bulut arşivi okunuyor…",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                } else if (firestoreSyncState.cloudDocuments.isEmpty()) {
                                    Text(
                                        text = "Henüz bulutta kayıtlı belge yok. \"Buluta Eşitle\" butonuyla arşivinizi yükleyin.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                } else {
                                    firestoreSyncState.cloudDocuments.take(8).forEachIndexed { idx, cloudDoc ->
                                        if (idx > 0) {
                                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                                        }
                                        val catLabel = DocumentCategory.entries.firstOrNull {
                                            it.key.equals(cloudDoc.categoryKey, ignoreCase = true)
                                        }?.label ?: "Diğer"
                                        val syncDateMs = cloudDoc.updatedAt?.toDate()?.time
                                            ?: cloudDoc.clientUpdatedAt.takeIf { it > 0L }
                                        val syncDateText = syncDateMs?.let { dateFormatter.format(Date(it)) } ?: ""
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = cloudDoc.title.ifBlank { "Belge" },
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    fontWeight = FontWeight.Medium,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = buildString {
                                                        append("$catLabel • ${cloudDoc.pageCount} sayfa")
                                                        if (syncDateText.isNotBlank()) append(" • $syncDateText")
                                                    },
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                            IconButton(
                                                onClick = { pendingDeleteCloudDoc = cloudDoc },
                                                enabled = !firestoreSyncState.isSyncing,
                                                modifier = Modifier.testTag("firestore_delete_doc_${cloudDoc.id}")
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.DeleteOutline,
                                                    contentDescription = "Buluttan sil",
                                                    tint = MaterialTheme.colorScheme.error
                                                )
                                            }
                                        }
                                    }
                                    if (firestoreSyncState.cloudDocuments.size > 8) {
                                        Text(
                                            text = "+ ${firestoreSyncState.cloudDocuments.size - 8} belge daha bulutta saklanıyor",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Cloud Status Hero Card (Google Drive)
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

            // JSON Settings & PDF Profiles Backup Summary Card
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("backup_json_settings_summary_card")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Security,
                        contentDescription = null,
                        tint = if (settings.lastSettingsBackupAt > 0L) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "JSON Ayar & Profil Yedeği",
                            style = MaterialTheme.typography.titleSmall
                        )
                        Text(
                            text = "${formatLastSettingsBackupLabel(settings.lastSettingsBackupAt)} • ${settings.savedPdfProfiles.size} PDF profili",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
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

            // Password-Protected Local Encrypted Backup (.dsvault)
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.35f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.EnhancedEncryption,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Parolalı Şifreli Yerel Yedek (.dsvault)",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Tüm belgeler, OCR metinleri ve Gizli Kasa tek AES-256 dosyada parolanızla şifrelenir.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = { encryptedExportMode = "SAVE" },
                            enabled = !backupState.isBusy,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("backup_encrypted_save_button")
                        ) {
                            Icon(Icons.Rounded.Lock, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Şifreli Kaydet")
                        }
                        OutlinedButton(
                            onClick = { encryptedExportMode = "SHARE" },
                            enabled = !backupState.isBusy,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("backup_encrypted_share_button")
                        ) {
                            Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Paylaş")
                        }
                    }
                }
            }

            // Secondary Offline / File Picker ZIP & Restore Options
            Text(
                text = "Çevrimdışı / Dosya Seçici Seçenekleri",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            OutlinedButton(
                onClick = {
                    safeLaunchActivityResult(
                        context = backupContext,
                        launcher = saveBackupLauncher,
                        input = defaultZipName,
                        source = "Yedek Dosyası Kaydet"
                    )
                },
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
                    safeLaunchActivityResult(
                        context = backupContext,
                        launcher = restoreBackupLauncher,
                        input = arrayOf("application/zip", "application/octet-stream", "*/*"),
                        source = "Yedek Dosyası Seç"
                    )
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
                Text("Yerel Yedekten Geri Yükle (.zip / .dsvault)")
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

    encryptedExportMode?.let { mode ->
        var pwd by remember { mutableStateOf("") }
        var confirmPwd by remember { mutableStateOf("") }
        var showPwd by remember { mutableStateOf(false) }
        val mismatch = confirmPwd.isNotEmpty() && pwd != confirmPwd
        val valid = pwd.length >= 4 && pwd == confirmPwd
        AlertDialog(
            onDismissRequest = { encryptedExportMode = null },
            title = { Text("Şifreli Yedek Parolası Belirle") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Bu parolayı unutmayın; .dsvault yedek dosyası yalnızca bu parolayla çözülebilir.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = pwd,
                        onValueChange = { pwd = it },
                        label = { Text("Parola (en az 4 karakter)") },
                        singleLine = true,
                        visualTransformation = if (showPwd) VisualTransformation.None else PasswordVisualTransformation(),
                        trailingIcon = {
                            IconButton(onClick = { showPwd = !showPwd }) {
                                Icon(
                                    imageVector = if (showPwd) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                    contentDescription = "Parolayı göster/gizle"
                                )
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("backup_encrypt_password_input")
                    )
                    OutlinedTextField(
                        value = confirmPwd,
                        onValueChange = { confirmPwd = it },
                        label = { Text("Parola Tekrar") },
                        singleLine = true,
                        isError = mismatch,
                        visualTransformation = if (showPwd) VisualTransformation.None else PasswordVisualTransformation(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("backup_encrypt_password_confirm_input")
                    )
                    if (mismatch) {
                        Text("Parolalar eşleşmiyor.", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.error)
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = valid,
                    onClick = {
                        encryptedExportMode = null
                        if (mode == "SAVE") {
                            pendingEncryptedExportPassword = pwd
                            safeLaunchActivityResult(
                                context = backupContext,
                                launcher = saveEncryptedBackupLauncher,
                                input = defaultEncryptedName,
                                source = "Şifreli Yedek Kaydet"
                            )
                        } else {
                            onShareEncryptedBackup(pwd)
                        }
                    },
                    modifier = Modifier.testTag("backup_encrypt_confirm_button")
                ) {
                    Text(if (mode == "SAVE") "Kaydet" else "Oluştur ve Paylaş")
                }
            },
            dismissButton = {
                TextButton(onClick = { encryptedExportMode = null }) { Text("İptal") }
            }
        )
    }

    if (backupState.pendingEncryptedRestoreUri != null) {
        var restorePwd by remember { mutableStateOf("") }
        var showRestorePwd by remember { mutableStateOf(false) }
        AlertDialog(
            onDismissRequest = { if (!backupState.isBusy) onDismissEncryptedRestorePrompt() },
            title = { Text("Şifreli Yedeği Çöz") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Seçilen .dsvault yedek dosyasını geri yüklemek için oluştururken belirlediğiniz parolayı girin.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = restorePwd,
                        onValueChange = { restorePwd = it },
                        label = { Text("Yedek Parolası") },
                        singleLine = true,
                        visualTransformation = if (showRestorePwd) VisualTransformation.None else PasswordVisualTransformation(),
                        trailingIcon = {
                            IconButton(onClick = { showRestorePwd = !showRestorePwd }) {
                                Icon(
                                    imageVector = if (showRestorePwd) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                    contentDescription = "Parolayı göster/gizle"
                                )
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("backup_decrypt_password_input")
                    )
                    if (!backupState.encryptedRestoreError.isNullOrBlank()) {
                        Text(
                            text = backupState.encryptedRestoreError,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = restorePwd.isNotBlank() && !backupState.isBusy,
                    onClick = { onSubmitEncryptedRestorePassword(restorePwd) },
                    modifier = Modifier.testTag("backup_decrypt_confirm_button")
                ) {
                    Text("Çöz ve Geri Yükle")
                }
            },
            dismissButton = {
                TextButton(
                    enabled = !backupState.isBusy,
                    onClick = onDismissEncryptedRestorePrompt
                ) { Text("İptal") }
            }
        )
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

    pendingDeleteCloudDoc?.let { targetDoc ->
        AlertDialog(
            onDismissRequest = { pendingDeleteCloudDoc = null },
            title = { Text("Buluttan Kaldır?") },
            text = {
                Text("\"${targetDoc.title}\" belgesi ve bulut sayfaları Firebase Firestore hesabınızdan silinecek. Cihazınızdaki kopya korunur.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        pendingDeleteCloudDoc = null
                        onDeleteCloudDocument(targetDoc.id)
                    },
                    modifier = Modifier.testTag("firestore_confirm_delete_button")
                ) {
                    Text("Sil", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteCloudDoc = null }) {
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
        SimpleDateFormat("dd MMM HH:mm", Locale.forLanguageTag("tr-TR")).format(date)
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
