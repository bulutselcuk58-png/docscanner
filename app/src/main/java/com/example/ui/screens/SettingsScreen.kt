package com.example.ui.screens

import android.content.ClipData
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.DriveFileMove
import androidx.compose.material.icons.automirrored.rounded.ViewList
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DocumentScanner
import androidx.compose.material.icons.rounded.Draw
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.HealthAndSafety
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.CrashGuard
import com.example.core.HealthCheckItem
import com.example.core.SystemHealthChecker
import kotlinx.coroutines.launch
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.safeCopyPlainText
import com.example.data.AppSettings
import com.example.data.FolderEntity
import com.example.data.SettingsBackupPayload
import com.example.data.formatLastSettingsBackupLabel
import com.example.scanner.AutoLockTimeout
import com.example.scanner.CameraGridGuide
import com.example.scanner.DocumentCategory
import com.example.scanner.DocumentImageProcessor
import com.example.scanner.ExternalShareMode
import com.example.scanner.NamingTemplate
import com.example.scanner.OcrEngineMode
import com.example.scanner.PdfCompressionPreset
import com.example.scanner.PdfPageSize
import com.example.scanner.SavedPdfExportProfile
import com.example.scanner.ScanFilter
import com.example.scanner.ScanQuality
import com.example.scanner.ThemeMode
import com.example.ui.components.ArchiveStatItem
import com.example.ui.components.CategoryFolderRulesDialog
import com.example.ui.components.ReaderVisualComfortMode
import com.example.ui.components.SettingsBackupPreviewDialog
import com.example.ui.components.SettingsCategoryFilter
import com.example.ui.components.SettingsCustomNamingPatternDialog
import com.example.ui.components.SettingsDiagnosticsDialog
import com.example.ui.components.SettingsHealthCheckDialog
import com.example.ui.components.SettingsNamingPrefixDialog
import com.example.ui.components.SettingsOptionPickerDialog
import com.example.ui.components.SettingsRenamePdfProfileDialog
import com.example.ui.components.SettingsResetConfirmDialog
import com.example.ui.components.SettingsSectionCard
import com.example.ui.components.SettingsSelectRow
import com.example.ui.components.SettingsSwitchRow
import com.example.ui.components.filterPresetDescription
import com.example.ui.components.shouldShowSettingsSection
import com.example.core.safeLaunchActivityResult
import com.example.viewmodel.StorageStats

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    settings: AppSettings,
    storageStats: StorageStats,
    onRefreshStats: () -> Unit,
    onToggleAutoEdge: (Boolean) -> Unit,
    onToggleAutoCapture: (Boolean) -> Unit,
    onToggleAutoAi: (Boolean) -> Unit,
    onToggleAutoEnhance: (Boolean) -> Unit,
    onSelectDefaultFilter: (ScanFilter) -> Unit,
    onSelectPdfSize: (PdfPageSize) -> Unit,
    onSelectPdfCompression: (PdfCompressionPreset) -> Unit = {},
    onTogglePdfPageNumbers: (Boolean) -> Unit = {},
    onSelectQuality: (ScanQuality) -> Unit,
    onSelectTheme: (ThemeMode) -> Unit,
    onClearCache: () -> Unit,
    onOpenSignatures: () -> Unit = {},
    onOpenTrash: () -> Unit = {},
    onOpenStorageHygiene: () -> Unit = {},
    onOpenVault: () -> Unit = {},
    onOpenPinSetup: () -> Unit = {},
    onToggleAppLock: (Boolean) -> Unit = {},
    onToggleBiometricUnlock: (Boolean) -> Unit = {},
    biometricAvailable: Boolean = false,
    onSelectNamingTemplate: (NamingTemplate) -> Unit = {},
    onUpdateNamingPrefix: (String) -> Unit = {},
    onUpdateNamingCustomPattern: (String) -> Unit = {},
    onToggleAutoRenameOnVendor: (Boolean) -> Unit = {},
    onDisablePin: () -> Unit = {},
    onOpenBackup: () -> Unit = {},
    onToggleAutoDriveBackup: (Boolean) -> Unit = {},
    firestoreCloudDocCount: Int = 0,
    isFirestoreAuthenticated: Boolean = false,
    firestoreUserEmail: String = "",
    onToggleAutoFirestoreSync: (Boolean) -> Unit = {},
    folders: List<FolderEntity> = emptyList(),
    onToggleAutoMoveByCategory: (Boolean) -> Unit = {},
    onSetCategoryFolderRule: (DocumentCategory, Long?) -> Unit = { _, _ -> },
    onApplyCategoryFolderRulesNow: () -> Unit = {},
    onSelectAutoLockTimeout: (AutoLockTimeout) -> Unit = {},
    onSelectBackupReminderDays: (Int) -> Unit = {},
    onToggleGridView: (Boolean) -> Unit = {},
    onSelectGridColumns: (Int) -> Unit = {},
    onSelectTrashRetentionDays: (Int) -> Unit = {},
    usageProfile: String = "BUSINESS",
    onChangeUsageProfile: (String) -> Unit = {},
    onToggleAutoOcrOnSave: (Boolean) -> Unit = {},
    onSelectDefaultOcrEngine: (OcrEngineMode) -> Unit = {},
    onToggleLowLightSuggestions: (Boolean) -> Unit = {},
    onToggleAutoClassifyAndRoute: (Boolean) -> Unit = {},
    onSelectReaderPaperMode: (String) -> Unit = {},
    onSelectExternalShareMode: (ExternalShareMode) -> Unit = {},
    onSelectCameraGridGuide: (CameraGridGuide) -> Unit = {},
    onToggleCameraSpiritLevel: (Boolean) -> Unit = {},
    onDeleteCustomPdfProfile: (String) -> Unit = {},
    onRenameCustomPdfProfile: (String, String) -> Unit = { _, _ -> },
    onDuplicateCustomPdfProfile: (String) -> Unit = {},
    onSetDefaultPdfProfile: (String) -> Unit = {},
    onResetPreferencesToDefault: () -> Unit = {},
    onOpenQuickCommand: () -> Unit = {},
    onExportSettingsBackup: (Uri) -> Unit = {},
    onImportSettingsBackup: (Uri) -> Unit = {},
    pendingBackupPreview: SettingsBackupPayload? = null,
    onConfirmImportSettingsBackup: () -> Unit = {},
    onDismissSettingsBackupPreview: () -> Unit = {},
    showBackButton: Boolean = true,
    onBack: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    if (showBackButton) {
        BackHandler { onBack() }
    }

    LaunchedEffect(Unit) { onRefreshStats() }

    var showFilterDialog by remember { mutableStateOf(false) }
    var showPdfSizeDialog by remember { mutableStateOf(false) }
    var showPdfCompressionDialog by remember { mutableStateOf(false) }
    var showQualityDialog by remember { mutableStateOf(false) }
    var showThemeDialog by remember { mutableStateOf(false) }
    var showNamingDialog by remember { mutableStateOf(false) }
    var showPrefixDialog by remember { mutableStateOf(false) }
    var showCustomPatternDialog by remember { mutableStateOf(false) }
    var showRulesDialog by remember { mutableStateOf(false) }
    var showAutoLockDialog by remember { mutableStateOf(false) }
    var showDiagnosticsDialog by remember { mutableStateOf(false) }
    var showHealthCheckDialog by remember { mutableStateOf(false) }
    var showResetPrefsDialog by remember { mutableStateOf(false) }
    var healthCheckLoading by remember { mutableStateOf(false) }
    var healthCheckResults by remember { mutableStateOf<List<HealthCheckItem>>(emptyList()) }
    var renameProfileTarget by remember { mutableStateOf<SavedPdfExportProfile?>(null) }
    var renameProfileDraft by remember { mutableStateOf("") }
    var settingsSearchQuery by remember { mutableStateOf("") }
    var selectedSettingsCategory by remember { mutableStateOf(SettingsCategoryFilter.ALL) }
    val lastCrashReport by CrashGuard.lastReport.collectAsStateWithLifecycle()
    val crashHistory by CrashGuard.reportHistory.collectAsStateWithLifecycle()
    val settingsContext = LocalContext.current
    val settingsClipboard = LocalClipboard.current
    val healthScope = rememberCoroutineScope()

    val exportSettingsLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            onExportSettingsBackup(uri)
        }
    }

    val importSettingsLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            onImportSettingsBackup(uri)
        }
    }

    val runHealthChecks: () -> Unit = {
        healthCheckLoading = true
        healthScope.launch {
            healthCheckResults = runCatching {
                SystemHealthChecker.runChecks(settingsContext)
            }.onFailure { err ->
                CrashGuard.recordException(settingsContext, "Sistem Sağlık Kontrolü", err)
            }.getOrDefault(emptyList())
            healthCheckLoading = false
        }
    }

    val content: @Composable () -> Unit = {
        Column(
            modifier = modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 680.dp)
                    .fillMaxWidth()
                    .padding(
                        start = 16.dp,
                        end = 16.dp,
                        top = 12.dp,
                        bottom = if (showBackButton) 24.dp else 104.dp
                    ),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                if (!showBackButton) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = stringResource(R.string.settings_title),
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(
                            onClick = onOpenQuickCommand,
                            modifier = Modifier.testTag("settings_quick_command_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Bolt,
                                contentDescription = "Hızlı komut ve arama",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }

                // Instant Settings Search & Category Chips
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = settingsSearchQuery,
                        onValueChange = { settingsSearchQuery = it },
                        placeholder = { Text("Ayar ara (örn. PIN, OCR, yedek, PDF, tema)…") },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                        trailingIcon = {
                            if (settingsSearchQuery.isNotEmpty()) {
                                IconButton(
                                    onClick = { settingsSearchQuery = "" },
                                    modifier = Modifier.testTag("settings_search_clear_button")
                                ) {
                                    Icon(Icons.Rounded.Close, contentDescription = "Aramayı temizle")
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_search_input")
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(SettingsCategoryFilter.entries, key = { it.key }) { cat ->
                            FilterChip(
                                selected = selectedSettingsCategory == cat,
                                onClick = { selectedSettingsCategory = cat },
                                label = { Text(cat.label) },
                                modifier = Modifier.testTag("settings_cat_${cat.key.lowercase()}")
                            )
                        }
                    }
                }

                val showArchiveSummary = settingsSearchQuery.isBlank() && selectedSettingsCategory == SettingsCategoryFilter.ALL
                val showSignatures = shouldShowSettingsSection(
                    selectedSettingsCategory,
                    SettingsCategoryFilter.SCAN_APPEARANCE,
                    settingsSearchQuery,
                    "kayıtlı imzalarım imza çiz stüdyo"
                )
                val showUsageProfile = shouldShowSettingsSection(
                    selectedSettingsCategory,
                    SettingsCategoryFilter.SCAN_APPEARANCE,
                    settingsSearchQuery,
                    "kullanım profili iş öğrenci kişisel kısayol şeridi"
                )
                val showAppearanceAutoScan = shouldShowSettingsSection(
                    selectedSettingsCategory,
                    SettingsCategoryFilter.SCAN_APPEARANCE,
                    settingsSearchQuery,
                    "görünüm otomatik tarama varsayılan belge ızgara liste sütun yz ocr iyileştirme okuma kağıt rengi"
                )
                val showScanSection = shouldShowSettingsSection(
                    selectedSettingsCategory,
                    SettingsCategoryFilter.SCAN_APPEARANCE,
                    settingsSearchQuery,
                    "tarama kenar algılama otomatik çekim varsayılan filtre dış uygulama paylaşımı"
                )
                val showNamingSection = shouldShowSettingsSection(
                    selectedSettingsCategory,
                    SettingsCategoryFilter.NAMING_PDF,
                    settingsSearchQuery,
                    "otomatik isimlendirme şablon belge adı formatı özel ön ek desen firma otomatik kilit süresi"
                )
                val showPdfSection = shouldShowSettingsSection(
                    selectedSettingsCategory,
                    SettingsCategoryFilter.NAMING_PDF,
                    settingsSearchQuery,
                    "pdf sayfa boyutu sıkıştırma sayfa numarası tarama çözünürlük çözünürlüğü dpi kayıtlı profiller"
                )
                val showSecuritySection = shouldShowSettingsSection(
                    selectedSettingsCategory,
                    SettingsCategoryFilter.SECURITY,
                    settingsSearchQuery,
                    "güvenlik gizli kasa pin kilit parmak izi biyometrik aes"
                )
                val showThemeSection = shouldShowSettingsSection(
                    selectedSettingsCategory,
                    SettingsCategoryFilter.SCAN_APPEARANCE,
                    settingsSearchQuery,
                    "görünüm uygulama teması karanlık aydınlık sistem"
                )
                val showStorageBackupSection = shouldShowSettingsSection(
                    selectedSettingsCategory,
                    SettingsCategoryFilter.BACKUP_ARCHIVE,
                    settingsSearchQuery,
                    "depolama yedek bulut senkronizasyon firestore drive hatırlatma akıllı klasör kuralları önbellek yinelenenler çöp kutusu json dışa aktar geri yükle"
                )
                val showSystemDiagnosticsSection = shouldShowSettingsSection(
                    selectedSettingsCategory,
                    SettingsCategoryFilter.SYSTEM,
                    settingsSearchQuery,
                    "sistem sağlık kontrolü hata günlüğü teşhis çökme tercihleri sıfırla"
                )
                val hasAnyVisibleSection = showArchiveSummary ||
                    showSignatures ||
                    showUsageProfile ||
                    showAppearanceAutoScan ||
                    showScanSection ||
                    showNamingSection ||
                    showPdfSection ||
                    showSecuritySection ||
                    showThemeSection ||
                    showStorageBackupSection ||
                    showSystemDiagnosticsSection

                // Archive Summary Card
                if (showArchiveSummary) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = "docscanner Arşivim",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                Text(
                                    text = "Tüm taramalar cihazınızda güvenle saklanır",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                                )
                            }
                            Text(
                                text = DocumentImageProcessor.formatBytes(storageStats.usedBytes),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            ArchiveStatItem("${storageStats.documentCount}", "Belge")
                            ArchiveStatItem("${storageStats.pageCount}", "Sayfa")
                            ArchiveStatItem("${storageStats.folderCount}", "Klasör")
                            ArchiveStatItem("${storageStats.signatureCount}", "İmza")
                        }
                    }
                }
                }

                // Signature Studio Shortcut
                if (showSignatures) {
                Surface(
                    onClick = onOpenSignatures,
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("settings_signatures_row")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Draw,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Kayıtlı İmzalarım", style = MaterialTheme.typography.titleSmall)
                            Text(
                                text = "${storageStats.signatureCount} imza hazır • Çiz ve belgelere ekle",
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
                }
                }

                // Usage Profile Selector Card
                if (showUsageProfile) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("settings_usage_profile_card")
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Kullanım Profili",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Ana sayfadaki hızlı kısayol şeridi seçtiğiniz profile göre düzenlenir.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            listOf(
                                "BUSINESS" to "İş",
                                "STUDENT" to "Öğrenci",
                                "PERSONAL" to "Kişisel"
                            ).forEach { (key, label) ->
                                FilterChip(
                                    selected = usageProfile == key,
                                    onClick = { onChangeUsageProfile(key) },
                                    label = { Text(label) },
                                    modifier = Modifier.testTag("settings_profile_${key.lowercase()}")
                                )
                            }
                        }
                    }
                }
                }

                // Prioritized Quick Preferences Card (Default View + Auto-OCR/AI)
                if (showAppearanceAutoScan) {
                SettingsSectionCard(
                    title = "Görünüm & Otomatik Tarama",
                    icon = Icons.Rounded.Tune
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp)
                            .testTag("settings_default_view_section"),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Column {
                            Text(
                                text = "Varsayılan Belge Görünümü",
                                style = MaterialTheme.typography.titleSmall
                            )
                            Text(
                                text = "Ana sayfa ve klasörlerde başlangıç düzenini belirler",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            FilterChip(
                                selected = settings.isGridView,
                                onClick = { if (!settings.isGridView) onToggleGridView(true) },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Rounded.GridView,
                                        contentDescription = null
                                    )
                                },
                                label = { Text("Izgara") },
                                modifier = Modifier.testTag("settings_view_grid_chip")
                            )
                            FilterChip(
                                selected = !settings.isGridView,
                                onClick = { if (settings.isGridView) onToggleGridView(false) },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.ViewList,
                                        contentDescription = null
                                    )
                                },
                                label = { Text("Liste") },
                                modifier = Modifier.testTag("settings_view_list_chip")
                            )
                        }
                        if (settings.isGridView) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                FilterChip(
                                    selected = settings.gridColumns == 2,
                                    onClick = { onSelectGridColumns(2) },
                                    label = { Text("2 Sütun") },
                                    modifier = Modifier.testTag("settings_grid_2col_chip")
                                )
                                FilterChip(
                                    selected = settings.gridColumns == 3,
                                    onClick = { onSelectGridColumns(3) },
                                    label = { Text("3 Sütun") },
                                    modifier = Modifier.testTag("settings_grid_3col_chip")
                                )
                            }
                        }
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    SettingsSwitchRow(
                        title = "Otomatik YZ & OCR İyileştirme",
                        subtitle = "Çekim sonrası Gemini ile köşe düzeltme, otomatik adlandırma ve OCR hazırlığı",
                        checked = settings.autoAiRefine,
                        onCheckedChange = onToggleAutoAi,
                        testTag = "settings_quick_auto_ai_ocr_switch"
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    SettingsSwitchRow(
                        title = "Tarama Sonrası Otomatik OCR",
                        subtitle = "Kaydedilen yeni belgelerde arka planda metin çıkarıp akıllı kategori ve etiket öner",
                        checked = settings.autoOcrOnSave,
                        onCheckedChange = onToggleAutoOcrOnSave,
                        testTag = "settings_auto_ocr_on_save_switch"
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp)
                            .testTag("settings_default_ocr_engine_section"),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Column {
                            Text(
                                text = "Varsayılan OCR Motoru",
                                style = MaterialTheme.typography.titleSmall
                            )
                            Text(
                                text = "Yeni taramalarda ve OCR ekranında öncelikli kullanılacak motor",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OcrEngineMode.entries.forEach { mode ->
                                FilterChip(
                                    selected = settings.defaultOcrEngine == mode,
                                    onClick = { onSelectDefaultOcrEngine(mode) },
                                    label = { Text(mode.label, maxLines = 1) },
                                    modifier = Modifier.testTag("settings_ocr_engine_${mode.key.lowercase()}")
                                )
                            }
                        }
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    SettingsSwitchRow(
                        title = "Düşük Işık Filtre Önerisi",
                        subtitle = "Karanlık fotoğraflarda düzenleme ekranında Gece S/B adaptif eşik önerisini göster",
                        checked = settings.lowLightSuggestionsEnabled,
                        onCheckedChange = onToggleLowLightSuggestions,
                        testTag = "settings_low_light_suggestions_switch"
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    SettingsSwitchRow(
                        title = "Çekimde Otomatik Sınıflandır & Klasörle",
                        subtitle = "Fiş, sözleşme ve kimlikleri yakalama anında etiketleyip ilgili klasöre yerleştir",
                        checked = settings.autoClassifyAndRouteOnCapture,
                        onCheckedChange = onToggleAutoClassifyAndRoute,
                        testTag = "settings_auto_classify_route_switch"
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    SettingsSwitchRow(
                        title = "Otomatik İyileştirme",
                        subtitle = "Kırpma sonrası varsayılan filtreyi otomatik uygula",
                        checked = settings.autoEnhanceOnCrop,
                        onCheckedChange = onToggleAutoEnhance,
                        testTag = "settings_quick_auto_enhance_switch"
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp)
                            .testTag("settings_reader_paper_mode_section"),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Column {
                            Text(
                                text = "Varsayılan Okuma Kağıt Rengi",
                                style = MaterialTheme.typography.titleSmall
                            )
                            Text(
                                text = "Belge okuyucu açıldığında kullanılacak göz dostu kağıt filtresi",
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
                            ReaderVisualComfortMode.entries.forEach { mode ->
                                FilterChip(
                                    selected = settings.readerPaperModeKey == mode.key,
                                    onClick = { onSelectReaderPaperMode(mode.key) },
                                    label = { Text(mode.label) },
                                    modifier = Modifier.testTag("settings_reader_mode_${mode.key.lowercase()}")
                                )
                            }
                        }
                    }
                }
                }

                if (showScanSection) {
                SettingsSectionCard(
                    title = stringResource(R.string.settings_scan_section),
                    icon = Icons.Rounded.DocumentScanner
                ) {
                    SettingsSwitchRow(
                        title = "Otomatik Kenar Algılama",
                        subtitle = "Kamerada belge sınırlarını canlı olarak vurgula",
                        checked = settings.autoEdgeDetection,
                        onCheckedChange = onToggleAutoEdge
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    SettingsSwitchRow(
                        title = "Otomatik Çekim",
                        subtitle = "Belge sabitlendiğinde deklanşöre dokunmadan çek",
                        checked = settings.autoCapture,
                        onCheckedChange = onToggleAutoCapture
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    SettingsSelectRow(
                        title = "Varsayılan Filtre",
                        value = settings.defaultFilter.label,
                        onClick = { showFilterDialog = true }
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp)
                            .testTag("settings_camera_grid_section"),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Column {
                            Text(
                                text = "Kamera Hizalama Izgarası",
                                style = MaterialTheme.typography.titleSmall
                            )
                            Text(
                                text = "Üstten dik ve düzgün çerçeveleme için vizörde yardımcı ızgara göster",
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
                            CameraGridGuide.entries.forEach { guide ->
                                FilterChip(
                                    selected = settings.cameraGridGuide == guide,
                                    onClick = { onSelectCameraGridGuide(guide) },
                                    label = { Text(guide.label) },
                                    modifier = Modifier.testTag("settings_camera_grid_${guide.name.lowercase()}")
                                )
                            }
                        }
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    SettingsSwitchRow(
                        title = "Su Terazisi Kabarcık Göstergesi",
                        subtitle = "Üstten dik çekimler için kamerada canlı 2 eksenli hizalama terazisini göster",
                        checked = settings.cameraSpiritLevelEnabled,
                        onCheckedChange = onToggleCameraSpiritLevel,
                        testTag = "settings_camera_spirit_level_switch"
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp)
                            .testTag("settings_external_share_section"),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Column {
                            Text(
                                text = "Dış Uygulama Paylaşımı",
                                style = MaterialTheme.typography.titleSmall
                            )
                            Text(
                                text = settings.externalShareMode.description,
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
                            ExternalShareMode.entries.forEach { mode ->
                                FilterChip(
                                    selected = settings.externalShareMode == mode,
                                    onClick = { onSelectExternalShareMode(mode) },
                                    label = { Text(mode.label) },
                                    modifier = Modifier.testTag("settings_external_share_${mode.key.lowercase()}")
                                )
                            }
                        }
                    }
                }
                }

                if (showNamingSection) {
                SettingsSectionCard(
                    title = "Otomatik İsimlendirme Şablonu",
                    icon = Icons.Rounded.EditNote
                ) {
                    SettingsSelectRow(
                        title = "Belge Adı Formatı",
                        value = settings.namingTemplate.label,
                        onClick = { showNamingDialog = true }
                    )
                    if (settings.namingTemplate == NamingTemplate.PREFIX_DATE_CATEGORY) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        SettingsSelectRow(
                            title = "Özel Ön Ek",
                            value = settings.namingPrefix.ifBlank { "Belge" },
                            onClick = { showPrefixDialog = true }
                        )
                    }
                    if (settings.namingTemplate == NamingTemplate.CUSTOM_TEMPLATE) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        SettingsSelectRow(
                            title = "Özel Şablon Deseni",
                            value = settings.namingCustomPattern.ifBlank { "{DATE}_{CATEGORY}_{VENDOR}" },
                            onClick = { showCustomPatternDialog = true }
                        )
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    SettingsSwitchRow(
                        title = "Firma Algılanınca Otomatik Adlandır",
                        subtitle = "Fiş veya fatura analizinde firma adı bulunduğunda belge adını şablona göre güncelle",
                        checked = settings.autoRenameOnVendor,
                        onCheckedChange = onToggleAutoRenameOnVendor
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    SettingsSelectRow(
                        title = "Otomatik Kilit Süresi",
                        value = settings.autoLockTimeout.label,
                        onClick = { showAutoLockDialog = true },
                        modifier = Modifier.testTag("settings_autolock_timeout_row")
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Örnek",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = settings.namingTemplate.formatTitle(
                                category = DocumentCategory.INVOICE,
                                customPrefix = settings.namingPrefix,
                                vendor = "Migros",
                                title = "Market",
                                customPattern = settings.namingCustomPattern
                            ),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
                }

                if (showPdfSection) {
                SettingsSectionCard(
                    title = stringResource(R.string.settings_pdf_section),
                    icon = Icons.Rounded.PictureAsPdf
                ) {
                    SettingsSelectRow(
                        title = "PDF Sayfa Boyutu",
                        value = settings.pdfPageSize.label,
                        onClick = { showPdfSizeDialog = true }
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    SettingsSelectRow(
                        title = "PDF Sıkıştırma",
                        value = settings.pdfCompression.label,
                        onClick = { showPdfCompressionDialog = true }
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    SettingsSwitchRow(
                        title = "PDF Sayfa Numarası",
                        subtitle = "Her sayfanın altına ortalanmış 1 / N numarası ekle",
                        checked = settings.pdfIncludePageNumbers,
                        onCheckedChange = onTogglePdfPageNumbers
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    SettingsSelectRow(
                        title = "Tarama Çözünürlüğü",
                        value = settings.scanQuality.label,
                        onClick = { showQualityDialog = true }
                    )
                    if (settings.savedPdfProfiles.isNotEmpty()) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp)
                                .testTag("settings_pdf_profiles_section"),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "Kayıtlı PDF Dışa Aktarma Profilleri",
                                style = MaterialTheme.typography.titleSmall
                            )
                            Text(
                                text = "PDF paylaşım penceresinde kaydettiğiniz özel profilleri buradan yönetebilirsiniz.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            settings.savedPdfProfiles.forEach { profile ->
                                val isDefault = settings.defaultPdfProfileId == profile.id
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (isDefault) {
                                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
                                    } else {
                                        MaterialTheme.colorScheme.surfaceContainerLow
                                    },
                                    border = BorderStroke(
                                        1.dp,
                                        if (isDefault) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                                    ),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Text(
                                                    text = profile.name,
                                                    style = MaterialTheme.typography.labelLarge,
                                                    fontWeight = FontWeight.SemiBold
                                                )
                                                if (isDefault) {
                                                    Surface(
                                                        shape = RoundedCornerShape(6.dp),
                                                        color = MaterialTheme.colorScheme.primaryContainer
                                                    ) {
                                                        Text(
                                                            text = "Varsayılan",
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                        )
                                                    }
                                                }
                                            }
                                            Text(
                                                text = "${profile.pageSize.label} • ${profile.compression.label} • ${profile.layoutMode.shortLabel}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        IconButton(
                                            onClick = { onSetDefaultPdfProfile(profile.id) },
                                            modifier = Modifier.testTag("settings_default_pdf_profile_${profile.id}")
                                        ) {
                                            Icon(
                                                imageVector = if (isDefault) Icons.Rounded.Star else Icons.Rounded.StarOutline,
                                                contentDescription = if (isDefault) {
                                                    "${profile.name} varsayılan profilini kaldır"
                                                } else {
                                                    "${profile.name} profilini varsayılan yap"
                                                },
                                                tint = if (isDefault) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        IconButton(
                                            onClick = {
                                                renameProfileTarget = profile
                                                renameProfileDraft = profile.name
                                            },
                                            modifier = Modifier.testTag("settings_rename_pdf_profile_${profile.id}")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Edit,
                                                contentDescription = "${profile.name} profilini yeniden adlandır",
                                                tint = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                        IconButton(
                                            onClick = { onDuplicateCustomPdfProfile(profile.id) },
                                            modifier = Modifier.testTag("settings_duplicate_pdf_profile_${profile.id}")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.ContentCopy,
                                                contentDescription = "${profile.name} profilini kopyala",
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        IconButton(
                                            onClick = { onDeleteCustomPdfProfile(profile.id) },
                                            modifier = Modifier.testTag("settings_delete_pdf_profile_${profile.id}")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.DeleteOutline,
                                                contentDescription = "${profile.name} profilini sil",
                                                tint = MaterialTheme.colorScheme.error
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                }

                if (showSecuritySection) {
                SettingsSectionCard(
                    title = "Güvenlik ve Gizli Kasa",
                    icon = Icons.Rounded.Shield
                ) {
                    SettingsSwitchRow(
                        title = "Uygulama Kilidi (PIN)",
                        subtitle = if (settings.hasPinSet) {
                            "Uygulama açılışında 4 haneli PIN sor"
                        } else {
                            "Önce 4 haneli bir güvenlik PIN kodu belirleyin"
                        },
                        checked = settings.appLockEnabled && settings.hasPinSet,
                        onCheckedChange = { enable ->
                            if (enable && !settings.hasPinSet) {
                                onOpenPinSetup()
                            } else {
                                onToggleAppLock(enable)
                            }
                        }
                    )
                    if (biometricAvailable) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        SettingsSwitchRow(
                            title = "Parmak İzi / Yüz ile Aç",
                            subtitle = if (settings.hasPinSet) {
                                "Uygulama ve Gizli Kasa için biyometrik hızlı giriş"
                            } else {
                                "Aktifleştirmek için önce PIN kodu belirleyin"
                            },
                            checked = settings.biometricUnlockEnabled && settings.hasPinSet,
                            onCheckedChange = { enable ->
                                if (enable && !settings.hasPinSet) {
                                    onOpenPinSetup()
                                } else {
                                    onToggleBiometricUnlock(enable)
                                }
                            }
                        )
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onOpenVault() }
                            .padding(horizontal = 16.dp, vertical = 14.dp)
                            .testTag("settings_vault_row"),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Lock,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Gizli Kasa (Şifreli Klasör)", style = MaterialTheme.typography.titleSmall)
                            Text(
                                text = "${storageStats.lockedCount} belge AES-256 şifreli saklanıyor",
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
                    if (settings.hasPinSet) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        SettingsSelectRow(
                            title = "PIN Kodunu Değiştir",
                            value = "Düzenle",
                            onClick = onOpenPinSetup
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onDisablePin() }
                                .padding(horizontal = 16.dp, vertical = 14.dp)
                        ) {
                            Text(
                                text = "PIN Kilidini Kaldır",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
                }

                if (showThemeSection) {
                SettingsSectionCard(
                    title = stringResource(R.string.settings_appearance_section),
                    icon = Icons.Rounded.Palette
                ) {
                    SettingsSelectRow(
                        title = "Uygulama Teması",
                        value = settings.themeMode.label,
                        onClick = { showThemeDialog = true }
                    )
                }
                }

                if (showStorageBackupSection) {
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
                                val label = com.example.ui.components.formatBackupReminderIntervalLabel(days)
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
                            .clickable { showRulesDialog = true }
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
                                onClick = {
                                    val stamp = java.text.SimpleDateFormat(
                                        "yyyyMMdd",
                                        java.util.Locale.forLanguageTag("tr-TR")
                                    ).format(java.util.Date())
                                    safeLaunchActivityResult(
                                        context = settingsContext,
                                        launcher = exportSettingsLauncher,
                                        input = "docscanner_ayarlar_$stamp.json",
                                        source = "Ayarları Dışa Aktar"
                                    )
                                },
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
                                onClick = {
                                    safeLaunchActivityResult(
                                        context = settingsContext,
                                        launcher = importSettingsLauncher,
                                        input = arrayOf("application/json", "text/plain"),
                                        source = "Ayarları İçe Aktar"
                                    )
                                },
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

                if (showSystemDiagnosticsSection) {
                SettingsSectionCard(
                    title = "Teşhis & Sistem",
                    icon = Icons.Rounded.HealthAndSafety
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                showHealthCheckDialog = true
                                runHealthChecks()
                            }
                            .padding(horizontal = 16.dp, vertical = 14.dp)
                            .testTag("settings_health_check_row"),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.HealthAndSafety,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Sistem Sağlık Kontrolü", style = MaterialTheme.typography.titleSmall)
                            Text(
                                text = "Veritabanı, depolama, izinler ve güvenlik durumunu test et",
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
                            .clickable { showDiagnosticsDialog = true }
                            .padding(horizontal = 16.dp, vertical = 14.dp)
                            .testTag("settings_crash_diagnostics_row"),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.BugReport,
                            contentDescription = null,
                            tint = if (crashHistory.isNotEmpty() || lastCrashReport != null) {
                                MaterialTheme.colorScheme.error
                            } else {
                                MaterialTheme.colorScheme.primary
                            }
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Hata Günlüğü & Teşhis", style = MaterialTheme.typography.titleSmall)
                            val count = crashHistory.size
                            Text(
                                text = when {
                                    count > 0 -> "$count kayıt • Son: ${crashHistory.first().exceptionClass} (${crashHistory.first().source})"
                                    lastCrashReport != null -> "Son hata: ${lastCrashReport?.exceptionClass} (${lastCrashReport?.source})"
                                    else -> "Kayıtlı beklenmeyen hata yok"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = if (count > 0 || lastCrashReport != null) {
                                    MaterialTheme.colorScheme.error
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                }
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
                            .clickable { showResetPrefsDialog = true }
                            .padding(horizontal = 16.dp, vertical = 14.dp)
                            .testTag("settings_reset_preferences_row"),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.RestartAlt,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Tercihleri Varsayılana Sıfırla",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.error
                            )
                            Text(
                                text = "Tema, tarama ve PDF tercihlerini sıfırlar; belgeler, PIN ve bulut hesabı korunur",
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
                }
                }

                if (!hasAnyVisibleSection) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_empty_search_card")
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Search,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(36.dp)
                            )
                            Text(
                                text = "Eşleşen ayar bulunamadı",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Farklı bir arama kelimesi veya kategori deneyin.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            TextButton(
                                onClick = {
                                    settingsSearchQuery = ""
                                    selectedSettingsCategory = SettingsCategoryFilter.ALL
                                },
                                modifier = Modifier.testTag("settings_clear_filters_button")
                            ) {
                                Text("Filtreyi Temizle")
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "docscanner v1.0 • Cihaz İçi + Yapay Zeka Tarama",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }

    if (showBackButton) {
        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets.safeDrawing,
            topBar = {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface),
                    navigationIcon = {
                        IconButton(onClick = onBack, modifier = Modifier.testTag("settings_back_button")) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Geri")
                        }
                    },
                    title = { Text(stringResource(R.string.settings_title)) },
                    actions = {
                        IconButton(
                            onClick = onOpenQuickCommand,
                            modifier = Modifier.testTag("settings_quick_command_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Bolt,
                                contentDescription = "Hızlı komut ve arama",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                )
            }
        ) { innerPadding ->
            Column(modifier = Modifier.padding(innerPadding)) {
                content()
            }
        }
    } else {
        content()
    }

    if (showFilterDialog) {
        val filterDescriptions = remember {
            ScanFilter.entries.associateWith { filterPresetDescription(it) }
        }
        SettingsOptionPickerDialog(
            title = "Varsayılan Filtre",
            options = ScanFilter.entries.map { it to it.label },
            optionDescriptions = filterDescriptions,
            selected = settings.defaultFilter,
            onSelect = {
                onSelectDefaultFilter(it)
                showFilterDialog = false
            },
            onDismiss = { showFilterDialog = false }
        )
    }

    if (showHealthCheckDialog) {
        SettingsHealthCheckDialog(
            loading = healthCheckLoading,
            results = healthCheckResults,
            onRefresh = runHealthChecks,
            onDismiss = { showHealthCheckDialog = false }
        )
    }

    if (showDiagnosticsDialog) {
        val reportsToDisplay = if (crashHistory.isNotEmpty()) crashHistory else listOfNotNull(lastCrashReport)
        SettingsDiagnosticsDialog(
            reportsToDisplay = reportsToDisplay,
            onShare = { combined -> CrashGuard.shareReportText(settingsContext, combined) },
            onCopy = { combined ->
                healthScope.launch {
                    safeCopyPlainText(
                        context = settingsContext,
                        clipboard = settingsClipboard,
                        label = "Hata Günlüğü",
                        text = combined,
                        source = "Hata Günlüğü Kopyalama"
                    )
                }
            },
            onClear = { CrashGuard.clearReport(settingsContext) },
            onDismiss = { showDiagnosticsDialog = false }
        )
    }

    if (showPdfSizeDialog) {
        SettingsOptionPickerDialog(
            title = "PDF Sayfa Boyutu",
            options = PdfPageSize.entries.map { it to it.label },
            selected = settings.pdfPageSize,
            onSelect = {
                onSelectPdfSize(it)
                showPdfSizeDialog = false
            },
            onDismiss = { showPdfSizeDialog = false }
        )
    }

    if (showPdfCompressionDialog) {
        SettingsOptionPickerDialog(
            title = "PDF Sıkıştırma",
            options = PdfCompressionPreset.entries.map { it to "${it.label} (${it.description})" },
            selected = settings.pdfCompression,
            onSelect = {
                onSelectPdfCompression(it)
                showPdfCompressionDialog = false
            },
            onDismiss = { showPdfCompressionDialog = false }
        )
    }

    if (showQualityDialog) {
        SettingsOptionPickerDialog(
            title = "Tarama Çözünürlüğü",
            options = ScanQuality.entries.map { it to it.label },
            selected = settings.scanQuality,
            onSelect = {
                onSelectQuality(it)
                showQualityDialog = false
            },
            onDismiss = { showQualityDialog = false }
        )
    }

    if (showAutoLockDialog) {
        SettingsOptionPickerDialog(
            title = "Otomatik Kilit Süresi",
            options = AutoLockTimeout.entries.map { it to it.label },
            selected = settings.autoLockTimeout,
            onSelect = {
                onSelectAutoLockTimeout(it)
                showAutoLockDialog = false
            },
            onDismiss = { showAutoLockDialog = false }
        )
    }

    if (showThemeDialog) {
        SettingsOptionPickerDialog(
            title = "Uygulama Teması",
            options = ThemeMode.entries.map { it to it.label },
            selected = settings.themeMode,
            onSelect = {
                onSelectTheme(it)
                showThemeDialog = false
            },
            onDismiss = { showThemeDialog = false }
        )
    }

    if (showNamingDialog) {
        SettingsOptionPickerDialog(
            title = "Belge İsimlendirme Şablonu",
            options = NamingTemplate.entries.map { it to "${it.label} (${it.patternHint})" },
            selected = settings.namingTemplate,
            onSelect = {
                onSelectNamingTemplate(it)
                showNamingDialog = false
            },
            onDismiss = { showNamingDialog = false }
        )
    }

    if (showPrefixDialog) {
        SettingsNamingPrefixDialog(
            initialPrefix = settings.namingPrefix,
            onSave = {
                onUpdateNamingPrefix(it)
                showPrefixDialog = false
            },
            onDismiss = { showPrefixDialog = false }
        )
    }

    if (showCustomPatternDialog) {
        SettingsCustomNamingPatternDialog(
            initialPattern = settings.namingCustomPattern,
            namingPrefix = settings.namingPrefix,
            onSave = {
                onUpdateNamingCustomPattern(it)
                showCustomPatternDialog = false
            },
            onDismiss = { showCustomPatternDialog = false }
        )
    }

    if (showRulesDialog) {
        CategoryFolderRulesDialog(
            settings = settings,
            folders = folders,
            onToggleEnabled = onToggleAutoMoveByCategory,
            onToggleAutoCreateFolders = onToggleAutoClassifyAndRoute,
            onSetRule = onSetCategoryFolderRule,
            onApplyRulesNow = onApplyCategoryFolderRulesNow,
            onDismiss = { showRulesDialog = false }
        )
    }

    if (pendingBackupPreview != null) {
        SettingsBackupPreviewDialog(
            pendingBackupPreview = pendingBackupPreview,
            onConfirm = onConfirmImportSettingsBackup,
            onDismiss = onDismissSettingsBackupPreview
        )
    }

    val targetProfile = renameProfileTarget
    if (targetProfile != null) {
        SettingsRenamePdfProfileDialog(
            draft = renameProfileDraft,
            onDraftChange = { renameProfileDraft = it },
            onConfirm = { trimmed ->
                onRenameCustomPdfProfile(targetProfile.id, trimmed)
                renameProfileTarget = null
            },
            onDismiss = { renameProfileTarget = null }
        )
    }

    if (showResetPrefsDialog) {
        SettingsResetConfirmDialog(
            onConfirm = {
                showResetPrefsDialog = false
                onResetPreferencesToDefault()
            },
            onDismiss = { showResetPrefsDialog = false }
        )
    }
}
