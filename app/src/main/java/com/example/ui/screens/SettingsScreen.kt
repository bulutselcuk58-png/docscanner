package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.DriveFileMove
import androidx.compose.material.icons.automirrored.rounded.ViewList
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DocumentScanner
import androidx.compose.material.icons.rounded.Draw
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SuggestionChip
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.AppSettings
import com.example.data.FolderEntity
import com.example.scanner.AutoLockTimeout
import com.example.scanner.DocumentCategory
import com.example.scanner.DocumentImageProcessor
import com.example.scanner.NamingTemplate
import com.example.scanner.PdfCompressionPreset
import com.example.scanner.PdfPageSize
import com.example.scanner.ScanFilter
import com.example.scanner.ScanQuality
import com.example.scanner.ThemeMode
import com.example.ui.components.CategoryFolderRulesDialog
import com.example.ui.components.ReaderVisualComfortMode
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
    onSelectTrashRetentionDays: (Int) -> Unit = {},
    usageProfile: String = "BUSINESS",
    onChangeUsageProfile: (String) -> Unit = {},
    onToggleAutoOcrOnSave: (Boolean) -> Unit = {},
    onSelectReaderPaperMode: (String) -> Unit = {},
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
                    Text(
                        text = stringResource(R.string.settings_title),
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }

                // Archive Summary Card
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

                // Signature Studio Shortcut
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

                // Usage Profile Selector Card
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

                // Prioritized Quick Preferences Card (Default View + Auto-OCR/AI)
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
                }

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
                }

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
                    title = { Text(stringResource(R.string.settings_title)) }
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
        OptionPickerDialog(
            title = "Varsayılan Filtre",
            options = ScanFilter.entries.map { it to it.label },
            selected = settings.defaultFilter,
            onSelect = {
                onSelectDefaultFilter(it)
                showFilterDialog = false
            },
            onDismiss = { showFilterDialog = false }
        )
    }

    if (showPdfSizeDialog) {
        OptionPickerDialog(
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
        OptionPickerDialog(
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
        OptionPickerDialog(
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
        OptionPickerDialog(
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
        OptionPickerDialog(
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
        OptionPickerDialog(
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
        var prefixDraft by remember(settings.namingPrefix) { mutableStateOf(settings.namingPrefix) }
        AlertDialog(
            onDismissRequest = { showPrefixDialog = false },
            title = { Text("Özel Ön Ek") },
            text = {
                OutlinedTextField(
                    value = prefixDraft,
                    onValueChange = { prefixDraft = it.take(20) },
                    label = { Text("Örn. İş, Ofis, Evrak") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onUpdateNamingPrefix(prefixDraft.trim().ifBlank { "Belge" })
                        showPrefixDialog = false
                    }
                ) { Text("Kaydet") }
            },
            dismissButton = {
                TextButton(onClick = { showPrefixDialog = false }) { Text("İptal") }
            }
        )
    }

    if (showCustomPatternDialog) {
        var patternDraft by remember(settings.namingCustomPattern) {
            mutableStateOf(settings.namingCustomPattern)
        }
        AlertDialog(
            onDismissRequest = { showCustomPatternDialog = false },
            title = { Text("Özel İsimlendirme Şablonu") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = patternDraft,
                        onValueChange = { patternDraft = it.take(80) },
                        label = { Text("Desen") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_custom_naming_input")
                    )
                    Text(
                        text = "Yer tutucu eklemek için dokunun:",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        NamingTemplate.AVAILABLE_PLACEHOLDERS.forEach { (token, label) ->
                            SuggestionChip(
                                onClick = {
                                    patternDraft = if (patternDraft.isBlank()) {
                                        token
                                    } else {
                                        "${patternDraft.trimEnd('_', ' ')}_$token"
                                    }
                                },
                                label = { Text(label) }
                            )
                        }
                    }
                    Text(
                        text = "Önizleme: ${
                            NamingTemplate.CUSTOM_TEMPLATE.formatTitle(
                                category = DocumentCategory.INVOICE,
                                customPrefix = settings.namingPrefix,
                                vendor = "Migros",
                                title = "Market",
                                customPattern = patternDraft
                            )
                        }",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onUpdateNamingCustomPattern(patternDraft.trim().ifBlank { "{DATE}_{CATEGORY}_{VENDOR}" })
                        showCustomPatternDialog = false
                    }
                ) { Text("Kaydet") }
            },
            dismissButton = {
                TextButton(onClick = { showCustomPatternDialog = false }) { Text("İptal") }
            }
        )
    }

    if (showRulesDialog) {
        CategoryFolderRulesDialog(
            settings = settings,
            folders = folders,
            onToggleEnabled = onToggleAutoMoveByCategory,
            onSetRule = onSetCategoryFolderRule,
            onApplyRulesNow = onApplyCategoryFolderRulesNow,
            onDismiss = { showRulesDialog = false }
        )
    }
}

@Composable
private fun SettingsSectionCard(
    title: String,
    icon: ImageVector,
    content: @Composable () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 4.dp)
        ) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
        }
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                content()
            }
        }
    }
}

@Composable
private fun SettingsSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = if (testTag != null) Modifier.testTag(testTag) else Modifier
        )
    }
}

@Composable
private fun SettingsSelectRow(
    title: String,
    value: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(horizontal = 16.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(title, style = MaterialTheme.typography.titleSmall)
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.primary
        )
    }
}

@Composable
private fun <T> OptionPickerDialog(
    title: String,
    options: List<Pair<T, String>>,
    selected: T,
    onSelect: (T) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column {
                options.forEach { (value, label) ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelect(value) }
                            .padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(selected = value == selected, onClick = { onSelect(value) })
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(label, style = MaterialTheme.typography.bodyLarge)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.cancel))
            }
        }
    )
}

@Composable
private fun ArchiveStatItem(value: String, label: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
        )
    }
}
