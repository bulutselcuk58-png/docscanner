package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.scanner.AutoLockTimeout
import com.example.scanner.CameraGridCustomization
import com.example.scanner.CameraGridGuide
import com.example.scanner.parseCameraGridCustomization
import com.example.scanner.serializeCameraGridCustomization
import com.example.scanner.DocumentCategory
import com.example.scanner.ExternalShareMode
import com.example.scanner.NamingTemplate
import com.example.scanner.OcrEngineMode
import com.example.scanner.PdfCompressionPreset
import com.example.scanner.PdfPageSize
import com.example.scanner.SavedPdfExportProfile
import com.example.scanner.ScanFilter
import com.example.scanner.ScanQuality
import com.example.scanner.ThemeMode
import com.example.scanner.decodeSavedPdfProfiles
import com.example.scanner.duplicateSavedPdfProfile
import com.example.scanner.encodeSavedPdfProfiles
import com.example.scanner.renameSavedPdfProfile
import com.example.ui.components.CustomEnhancePreset
import com.example.ui.components.decodeCustomEnhancePresets
import com.example.ui.components.encodeCustomEnhancePresets
import com.example.ui.components.normalizeTurkishSearch
import com.example.ui.components.removeCustomEnhancePreset
import com.example.ui.components.upsertCustomEnhancePreset
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import java.io.IOException

private val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(name = "belgetara_settings")

data class AppSettings(
    val autoEdgeDetection: Boolean = true,
    val autoCapture: Boolean = true,
    val autoAiRefine: Boolean = true,
    val autoEnhanceOnCrop: Boolean = true,
    val defaultFilter: ScanFilter = ScanFilter.AUTO,
    val pdfPageSize: PdfPageSize = PdfPageSize.A4,
    val pdfCompression: PdfCompressionPreset = PdfCompressionPreset.BALANCED,
    val pdfIncludePageNumbers: Boolean = true,
    val scanQuality: ScanQuality = ScanQuality.HIGH,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val isGridView: Boolean = true,
    val gridColumns: Int = 2,
    val recentSearchQueries: List<String> = emptyList(),
    val appLockEnabled: Boolean = false,
    val biometricUnlockEnabled: Boolean = false,
    val pinHash: String = "",
    val pinSalt: String = "",
    val failedPinAttempts: Int = 0,
    val pinLockoutUntilMs: Long = 0L,
    val lastBackupAt: Long = 0L,
    val lastBackupSizeBytes: Long = 0L,
    val includeVaultInBackup: Boolean = true,
    val namingTemplate: NamingTemplate = NamingTemplate.STANDARD,
    val namingPrefix: String = "Belge",
    val namingCustomPattern: String = "{DATE}_{CATEGORY}_{VENDOR}",
    val autoRenameOnVendor: Boolean = true,
    val driveAccountEmail: String = "",
    val driveAccountName: String = "",
    val autoDriveBackupOnSave: Boolean = false,
    val autoMoveByCategoryEnabled: Boolean = true,
    val autoClassifyAndRouteOnCapture: Boolean = true,
    val categoryFolderRules: Map<DocumentCategory, Long> = emptyMap(),
    val autoLockTimeout: AutoLockTimeout = AutoLockTimeout.IMMEDIATE,
    val autoFirestoreSyncOnSave: Boolean = false,
    val lastFirestoreSyncAt: Long = 0L,
    val lastFirestoreSyncCount: Int = 0,
    val staleBackupReminderDismissedAt: Long = 0L,
    val backupReminderDays: Int = 7,
    val trashRetentionDays: Int = 30,
    val autoOcrOnSave: Boolean = true,
    val defaultOcrEngine: OcrEngineMode = OcrEngineMode.ON_DEVICE,
    val lowLightSuggestionsEnabled: Boolean = true,
    val monthlyReceiptBudgetLimit: Double = 0.0,
    val readerPaperModeKey: String = "ORIGINAL",
    val externalShareMode: ExternalShareMode = ExternalShareMode.ASK,
    val pinnedFolderIds: Set<Long> = emptySet(),
    val folderColorMap: Map<Long, Long> = emptyMap(),
    val savedPdfProfiles: List<SavedPdfExportProfile> = emptyList(),
    val defaultPdfProfileId: String = "",
    val lastSettingsBackupAt: Long = 0L,
    val savedFilterPresets: List<SavedFilterPreset> = emptyList(),
    val customEnhancePresets: List<CustomEnhancePreset> = emptyList(),
    val preferWideAngleA4: Boolean = false,
    val cameraGridGuide: CameraGridGuide = CameraGridGuide.THIRDS,
    val cameraGridCustomization: CameraGridCustomization = CameraGridCustomization(),
    val cameraSpiritLevelEnabled: Boolean = true,
    val cameraTimerSeconds: Int = 0,
    val categoryDefaultFilters: Map<DocumentCategory, ScanFilter> = emptyMap()
) {
    val hasPinSet: Boolean get() = pinHash.isNotBlank() && pinSalt.isNotBlank()
    val isDriveConnected: Boolean get() = driveAccountEmail.isNotBlank()
    fun defaultFilterFor(category: DocumentCategory): ScanFilter =
        resolveDefaultFilterForCategory(category, categoryDefaultFilters, defaultFilter)
}

class SettingsPreferences(private val context: Context) {

    private object Keys {
        val AUTO_EDGE = booleanPreferencesKey("auto_edge_detection")
        val AUTO_CAPTURE = booleanPreferencesKey("auto_capture")
        val AUTO_AI_REFINE = booleanPreferencesKey("auto_ai_refine")
        val AUTO_ENHANCE = booleanPreferencesKey("auto_enhance_on_crop")
        val DEFAULT_FILTER = stringPreferencesKey("default_filter")
        val PDF_PAGE_SIZE = stringPreferencesKey("pdf_page_size")
        val PDF_COMPRESSION = stringPreferencesKey("pdf_compression")
        val PDF_INCLUDE_PAGE_NUMBERS = booleanPreferencesKey("pdf_include_page_numbers")
        val SCAN_QUALITY = stringPreferencesKey("scan_quality")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val IS_GRID_VIEW = booleanPreferencesKey("is_grid_view")
        val GRID_COLUMNS = intPreferencesKey("grid_columns")
        val RECENT_SEARCH_QUERIES = stringPreferencesKey("recent_search_queries")
        val APP_LOCK_ENABLED = booleanPreferencesKey("app_lock_enabled")
        val BIOMETRIC_UNLOCK_ENABLED = booleanPreferencesKey("biometric_unlock_enabled")
        val PIN_HASH = stringPreferencesKey("pin_hash")
        val PIN_SALT = stringPreferencesKey("pin_salt")
        val FAILED_PIN_ATTEMPTS = intPreferencesKey("failed_pin_attempts")
        val PIN_LOCKOUT_UNTIL = longPreferencesKey("pin_lockout_until")
        val LAST_BACKUP_AT = longPreferencesKey("last_backup_at")
        val LAST_BACKUP_SIZE = longPreferencesKey("last_backup_size")
        val INCLUDE_VAULT_BACKUP = booleanPreferencesKey("include_vault_backup")
        val NAMING_TEMPLATE = stringPreferencesKey("naming_template")
        val NAMING_PREFIX = stringPreferencesKey("naming_prefix")
        val NAMING_CUSTOM_PATTERN = stringPreferencesKey("naming_custom_pattern")
        val AUTO_RENAME_ON_VENDOR = booleanPreferencesKey("auto_rename_on_vendor")
        val DRIVE_ACCOUNT_EMAIL = stringPreferencesKey("drive_account_email")
        val DRIVE_ACCOUNT_NAME = stringPreferencesKey("drive_account_name")
        val AUTO_DRIVE_BACKUP_ON_SAVE = booleanPreferencesKey("auto_drive_backup_on_save")
        val AUTO_MOVE_BY_CATEGORY = booleanPreferencesKey("auto_move_by_category")
        val AUTO_CLASSIFY_AND_ROUTE_ON_CAPTURE = booleanPreferencesKey("auto_classify_and_route_on_capture")
        val CATEGORY_FOLDER_RULES = stringPreferencesKey("category_folder_rules")
        val AUTO_LOCK_TIMEOUT = stringPreferencesKey("auto_lock_timeout")
        val AUTO_FIRESTORE_SYNC_ON_SAVE = booleanPreferencesKey("auto_firestore_sync_on_save")
        val LAST_FIRESTORE_SYNC_AT = longPreferencesKey("last_firestore_sync_at")
        val LAST_FIRESTORE_SYNC_COUNT = intPreferencesKey("last_firestore_sync_count")
        val STALE_BACKUP_REMINDER_DISMISSED_AT = longPreferencesKey("stale_backup_reminder_dismissed_at")
        val BACKUP_REMINDER_DAYS = intPreferencesKey("backup_reminder_days")
        val TRASH_RETENTION_DAYS = intPreferencesKey("trash_retention_days")
        val AUTO_OCR_ON_SAVE = booleanPreferencesKey("auto_ocr_on_save")
        val DEFAULT_OCR_ENGINE = stringPreferencesKey("default_ocr_engine")
        val LOW_LIGHT_SUGGESTIONS_ENABLED = booleanPreferencesKey("low_light_suggestions_enabled")
        val MONTHLY_RECEIPT_BUDGET_LIMIT = doublePreferencesKey("monthly_receipt_budget_limit")
        val READER_PAPER_MODE = stringPreferencesKey("reader_paper_mode")
        val EXTERNAL_SHARE_MODE = stringPreferencesKey("external_share_mode")
        val PINNED_FOLDER_IDS = stringPreferencesKey("pinned_folder_ids")
        val FOLDER_COLOR_MAP = stringPreferencesKey("folder_color_map")
        val SAVED_PDF_PROFILES = stringPreferencesKey("saved_pdf_profiles")
        val DEFAULT_PDF_PROFILE_ID = stringPreferencesKey("default_pdf_profile_id")
        val LAST_SETTINGS_BACKUP_AT = longPreferencesKey("last_settings_backup_at")
        val SAVED_FILTER_PRESETS = stringPreferencesKey("saved_filter_presets")
        val CUSTOM_ENHANCE_PRESETS = stringPreferencesKey("custom_enhance_presets")
        val PREFER_WIDE_ANGLE_A4 = booleanPreferencesKey("prefer_wide_angle_a4")
        val CAMERA_GRID_GUIDE = stringPreferencesKey("camera_grid_guide")
        val CAMERA_GRID_CUSTOMIZATION = stringPreferencesKey("camera_grid_customization")
        val CAMERA_SPIRIT_LEVEL_ENABLED = booleanPreferencesKey("camera_spirit_level_enabled")
        val CAMERA_TIMER_SECONDS = intPreferencesKey("camera_timer_seconds")
        val CATEGORY_DEFAULT_FILTERS = stringPreferencesKey("category_default_filters")
    }

    val settings: Flow<AppSettings> = context.settingsDataStore.data
        .catch { err ->
            if (err is kotlinx.coroutines.CancellationException) throw err
            runCatching {
                com.example.core.CrashGuard.recordException(context, "Ayarlar Deposu (DataStore)", err)
            }
            emit(emptyPreferences())
        }
        .map { prefs ->
        AppSettings(
            autoEdgeDetection = prefs[Keys.AUTO_EDGE] ?: true,
            autoCapture = prefs[Keys.AUTO_CAPTURE] ?: true,
            autoAiRefine = prefs[Keys.AUTO_AI_REFINE] ?: true,
            autoEnhanceOnCrop = prefs[Keys.AUTO_ENHANCE] ?: true,
            preferWideAngleA4 = prefs[Keys.PREFER_WIDE_ANGLE_A4] ?: false,
            cameraGridGuide = prefs[Keys.CAMERA_GRID_GUIDE]
                ?.let { runCatching { CameraGridGuide.valueOf(it) }.getOrNull() }
                ?: CameraGridGuide.THIRDS,
            cameraGridCustomization = parseCameraGridCustomization(prefs[Keys.CAMERA_GRID_CUSTOMIZATION]),
            cameraSpiritLevelEnabled = prefs[Keys.CAMERA_SPIRIT_LEVEL_ENABLED] ?: true,
            cameraTimerSeconds = sanitizeCameraTimerSeconds(prefs[Keys.CAMERA_TIMER_SECONDS] ?: 0),
            defaultFilter = prefs[Keys.DEFAULT_FILTER]
                ?.let { runCatching { ScanFilter.valueOf(it) }.getOrNull() }
                ?: ScanFilter.AUTO,
            pdfPageSize = prefs[Keys.PDF_PAGE_SIZE]
                ?.let { runCatching { PdfPageSize.valueOf(it) }.getOrNull() }
                ?: PdfPageSize.A4,
            pdfCompression = prefs[Keys.PDF_COMPRESSION]
                ?.let { runCatching { PdfCompressionPreset.valueOf(it) }.getOrNull() }
                ?: PdfCompressionPreset.BALANCED,
            pdfIncludePageNumbers = prefs[Keys.PDF_INCLUDE_PAGE_NUMBERS] ?: true,
            scanQuality = prefs[Keys.SCAN_QUALITY]
                ?.let { runCatching { ScanQuality.valueOf(it) }.getOrNull() }
                ?: ScanQuality.HIGH,
            themeMode = prefs[Keys.THEME_MODE]
                ?.let { runCatching { ThemeMode.valueOf(it) }.getOrNull() }
                ?: ThemeMode.SYSTEM,
            isGridView = prefs[Keys.IS_GRID_VIEW] ?: true,
            gridColumns = (prefs[Keys.GRID_COLUMNS] ?: 2).let { if (it == 3) 3 else 2 },
            recentSearchQueries = parseStringListJson(prefs[Keys.RECENT_SEARCH_QUERIES]).take(8),
            appLockEnabled = prefs[Keys.APP_LOCK_ENABLED] ?: false,
            biometricUnlockEnabled = prefs[Keys.BIOMETRIC_UNLOCK_ENABLED] ?: false,
            pinHash = prefs[Keys.PIN_HASH] ?: "",
            pinSalt = prefs[Keys.PIN_SALT] ?: "",
            failedPinAttempts = prefs[Keys.FAILED_PIN_ATTEMPTS] ?: 0,
            pinLockoutUntilMs = prefs[Keys.PIN_LOCKOUT_UNTIL] ?: 0L,
            lastBackupAt = prefs[Keys.LAST_BACKUP_AT] ?: 0L,
            lastBackupSizeBytes = prefs[Keys.LAST_BACKUP_SIZE] ?: 0L,
            includeVaultInBackup = prefs[Keys.INCLUDE_VAULT_BACKUP] ?: true,
            namingTemplate = prefs[Keys.NAMING_TEMPLATE]
                ?.let { runCatching { NamingTemplate.valueOf(it) }.getOrNull() }
                ?: NamingTemplate.STANDARD,
            namingPrefix = prefs[Keys.NAMING_PREFIX] ?: "Belge",
            namingCustomPattern = prefs[Keys.NAMING_CUSTOM_PATTERN]
                ?.takeIf { it.isNotBlank() }
                ?: "{DATE}_{CATEGORY}_{VENDOR}",
            autoRenameOnVendor = prefs[Keys.AUTO_RENAME_ON_VENDOR] ?: true,
            driveAccountEmail = prefs[Keys.DRIVE_ACCOUNT_EMAIL] ?: "",
            driveAccountName = prefs[Keys.DRIVE_ACCOUNT_NAME] ?: "",
            autoDriveBackupOnSave = prefs[Keys.AUTO_DRIVE_BACKUP_ON_SAVE] ?: false,
            autoMoveByCategoryEnabled = prefs[Keys.AUTO_MOVE_BY_CATEGORY] ?: true,
            autoClassifyAndRouteOnCapture = prefs[Keys.AUTO_CLASSIFY_AND_ROUTE_ON_CAPTURE] ?: true,
            categoryFolderRules = parseCategoryFolderRules(prefs[Keys.CATEGORY_FOLDER_RULES]),
            autoLockTimeout = prefs[Keys.AUTO_LOCK_TIMEOUT]
                ?.let { runCatching { AutoLockTimeout.valueOf(it) }.getOrNull() }
                ?: AutoLockTimeout.IMMEDIATE,
            autoFirestoreSyncOnSave = prefs[Keys.AUTO_FIRESTORE_SYNC_ON_SAVE] ?: false,
            lastFirestoreSyncAt = prefs[Keys.LAST_FIRESTORE_SYNC_AT] ?: 0L,
            lastFirestoreSyncCount = prefs[Keys.LAST_FIRESTORE_SYNC_COUNT] ?: 0,
            staleBackupReminderDismissedAt = prefs[Keys.STALE_BACKUP_REMINDER_DISMISSED_AT] ?: 0L,
            backupReminderDays = (prefs[Keys.BACKUP_REMINDER_DAYS] ?: 7).takeIf {
                it in setOf(0, 3, 7, 14, 30)
            } ?: 7,
            trashRetentionDays = (prefs[Keys.TRASH_RETENTION_DAYS] ?: 30).takeIf {
                it in setOf(7, 14, 30, 60)
            } ?: 30,
            autoOcrOnSave = prefs[Keys.AUTO_OCR_ON_SAVE] ?: true,
            defaultOcrEngine = prefs[Keys.DEFAULT_OCR_ENGINE]
                ?.let { key -> OcrEngineMode.entries.firstOrNull { it.key == key } }
                ?: OcrEngineMode.ON_DEVICE,
            lowLightSuggestionsEnabled = prefs[Keys.LOW_LIGHT_SUGGESTIONS_ENABLED] ?: true,
            monthlyReceiptBudgetLimit = (prefs[Keys.MONTHLY_RECEIPT_BUDGET_LIMIT] ?: 0.0).coerceAtLeast(0.0),
            readerPaperModeKey = prefs[Keys.READER_PAPER_MODE]?.takeIf { it.isNotBlank() } ?: "ORIGINAL",
            externalShareMode = prefs[Keys.EXTERNAL_SHARE_MODE]
                ?.let { key -> ExternalShareMode.entries.firstOrNull { it.key == key } }
                ?: ExternalShareMode.ASK,
            pinnedFolderIds = parsePinnedFolderIds(prefs[Keys.PINNED_FOLDER_IDS]),
            folderColorMap = parseFolderColorMap(prefs[Keys.FOLDER_COLOR_MAP]),
            savedPdfProfiles = decodeSavedPdfProfiles(prefs[Keys.SAVED_PDF_PROFILES]),
            defaultPdfProfileId = prefs[Keys.DEFAULT_PDF_PROFILE_ID] ?: "",
            lastSettingsBackupAt = prefs[Keys.LAST_SETTINGS_BACKUP_AT] ?: 0L,
            savedFilterPresets = decodeSavedFilterPresets(prefs[Keys.SAVED_FILTER_PRESETS]),
            customEnhancePresets = decodeCustomEnhancePresets(prefs[Keys.CUSTOM_ENHANCE_PRESETS]),
            categoryDefaultFilters = parseCategoryDefaultFilters(prefs[Keys.CATEGORY_DEFAULT_FILTERS])
        )
    }

    suspend fun setAutoEdgeDetection(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.AUTO_EDGE] = enabled }
    }

    suspend fun setAutoCapture(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.AUTO_CAPTURE] = enabled }
    }

    suspend fun setAutoAiRefine(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.AUTO_AI_REFINE] = enabled }
    }

    suspend fun setAutoEnhanceOnCrop(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.AUTO_ENHANCE] = enabled }
    }

    suspend fun setDefaultFilter(filter: ScanFilter) {
        context.settingsDataStore.edit { it[Keys.DEFAULT_FILTER] = filter.name }
    }

    suspend fun setCategoryDefaultFilter(category: DocumentCategory, filter: ScanFilter?) {
        if (category == DocumentCategory.ALL) return
        context.settingsDataStore.edit { prefs ->
            val current = parseCategoryDefaultFilters(prefs[Keys.CATEGORY_DEFAULT_FILTERS]).toMutableMap()
            if (filter == null) {
                current.remove(category)
            } else {
                current[category] = filter
            }
            if (current.isEmpty()) {
                prefs.remove(Keys.CATEGORY_DEFAULT_FILTERS)
            } else {
                prefs[Keys.CATEGORY_DEFAULT_FILTERS] = serializeCategoryDefaultFilters(current)
            }
        }
    }

    suspend fun setPdfPageSize(size: PdfPageSize) {
        context.settingsDataStore.edit { it[Keys.PDF_PAGE_SIZE] = size.name }
    }

    suspend fun setPdfCompression(preset: PdfCompressionPreset) {
        context.settingsDataStore.edit { it[Keys.PDF_COMPRESSION] = preset.name }
    }

    suspend fun setPdfIncludePageNumbers(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.PDF_INCLUDE_PAGE_NUMBERS] = enabled }
    }

    suspend fun setScanQuality(quality: ScanQuality) {
        context.settingsDataStore.edit { it[Keys.SCAN_QUALITY] = quality.name }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.settingsDataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setGridView(grid: Boolean) {
        context.settingsDataStore.edit { it[Keys.IS_GRID_VIEW] = grid }
    }

    suspend fun setGridColumns(columns: Int) {
        val safeCols = if (columns == 3) 3 else 2
        context.settingsDataStore.edit { it[Keys.GRID_COLUMNS] = safeCols }
    }

    suspend fun recordRecentSearchQuery(query: String) {
        context.settingsDataStore.edit { prefs ->
            val current = parseStringListJson(prefs[Keys.RECENT_SEARCH_QUERIES])
            val updated = upsertRecentSearchQuery(current, query, maxItems = 8)
            prefs[Keys.RECENT_SEARCH_QUERIES] = encodeStringListJson(updated)
        }
    }

    suspend fun removeRecentSearchQuery(query: String) {
        context.settingsDataStore.edit { prefs ->
            val current = parseStringListJson(prefs[Keys.RECENT_SEARCH_QUERIES])
            val updated = removeRecentSearchQueryFromList(current, query)
            if (updated.isEmpty()) {
                prefs.remove(Keys.RECENT_SEARCH_QUERIES)
            } else {
                prefs[Keys.RECENT_SEARCH_QUERIES] = encodeStringListJson(updated)
            }
        }
    }

    suspend fun clearRecentSearchQueries() {
        context.settingsDataStore.edit { it.remove(Keys.RECENT_SEARCH_QUERIES) }
    }

    suspend fun setPreferWideAngleA4(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.PREFER_WIDE_ANGLE_A4] = enabled }
    }

    suspend fun setCameraGridGuide(guide: CameraGridGuide) {
        context.settingsDataStore.edit { it[Keys.CAMERA_GRID_GUIDE] = guide.name }
    }

    suspend fun setCameraGridCustomization(customization: CameraGridCustomization) {
        context.settingsDataStore.edit {
            it[Keys.CAMERA_GRID_CUSTOMIZATION] = serializeCameraGridCustomization(customization)
        }
    }

    suspend fun setCameraSpiritLevelEnabled(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.CAMERA_SPIRIT_LEVEL_ENABLED] = enabled }
    }

    suspend fun setCameraTimerSeconds(seconds: Int) {
        context.settingsDataStore.edit { it[Keys.CAMERA_TIMER_SECONDS] = sanitizeCameraTimerSeconds(seconds) }
    }

    suspend fun savePinCredentials(hash: String, salt: String) {
        context.settingsDataStore.edit {
            it[Keys.PIN_HASH] = hash
            it[Keys.PIN_SALT] = salt
            it[Keys.FAILED_PIN_ATTEMPTS] = 0
            it[Keys.PIN_LOCKOUT_UNTIL] = 0L
        }
    }

    suspend fun clearPinCredentials() {
        context.settingsDataStore.edit {
            it[Keys.APP_LOCK_ENABLED] = false
            it[Keys.BIOMETRIC_UNLOCK_ENABLED] = false
            it[Keys.PIN_HASH] = ""
            it[Keys.PIN_SALT] = ""
            it[Keys.FAILED_PIN_ATTEMPTS] = 0
            it[Keys.PIN_LOCKOUT_UNTIL] = 0L
        }
    }

    suspend fun setAppLockEnabled(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.APP_LOCK_ENABLED] = enabled }
    }

    suspend fun recordPinFailure(attempts: Int, lockoutUntilMs: Long) {
        context.settingsDataStore.edit {
            it[Keys.FAILED_PIN_ATTEMPTS] = attempts
            it[Keys.PIN_LOCKOUT_UNTIL] = lockoutUntilMs
        }
    }

    suspend fun resetPinFailures() {
        context.settingsDataStore.edit {
            it[Keys.FAILED_PIN_ATTEMPTS] = 0
            it[Keys.PIN_LOCKOUT_UNTIL] = 0L
        }
    }

    suspend fun recordBackupComplete(timestampMs: Long, sizeBytes: Long) {
        context.settingsDataStore.edit {
            it[Keys.LAST_BACKUP_AT] = timestampMs
            it[Keys.LAST_BACKUP_SIZE] = sizeBytes
        }
    }

    suspend fun setIncludeVaultInBackup(include: Boolean) {
        context.settingsDataStore.edit { it[Keys.INCLUDE_VAULT_BACKUP] = include }
    }

    suspend fun setBiometricUnlockEnabled(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.BIOMETRIC_UNLOCK_ENABLED] = enabled }
    }

    suspend fun setNamingTemplate(template: NamingTemplate) {
        context.settingsDataStore.edit { it[Keys.NAMING_TEMPLATE] = template.name }
    }

    suspend fun setNamingPrefix(prefix: String) {
        context.settingsDataStore.edit { it[Keys.NAMING_PREFIX] = prefix.trim().take(20) }
    }

    suspend fun setNamingCustomPattern(pattern: String) {
        val cleaned = pattern.trim().take(80).ifBlank { "{DATE}_{CATEGORY}_{VENDOR}" }
        context.settingsDataStore.edit { it[Keys.NAMING_CUSTOM_PATTERN] = cleaned }
    }

    suspend fun setAutoRenameOnVendor(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.AUTO_RENAME_ON_VENDOR] = enabled }
    }

    suspend fun setDriveAccount(email: String, displayName: String) {
        context.settingsDataStore.edit {
            it[Keys.DRIVE_ACCOUNT_EMAIL] = email.trim()
            it[Keys.DRIVE_ACCOUNT_NAME] = displayName.trim()
        }
    }

    suspend fun clearDriveAccount() {
        context.settingsDataStore.edit {
            it[Keys.DRIVE_ACCOUNT_EMAIL] = ""
            it[Keys.DRIVE_ACCOUNT_NAME] = ""
            it[Keys.AUTO_DRIVE_BACKUP_ON_SAVE] = false
        }
    }

    suspend fun setAutoDriveBackupOnSave(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.AUTO_DRIVE_BACKUP_ON_SAVE] = enabled }
    }

    suspend fun setAutoMoveByCategoryEnabled(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.AUTO_MOVE_BY_CATEGORY] = enabled }
    }

    suspend fun setAutoClassifyAndRouteOnCapture(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.AUTO_CLASSIFY_AND_ROUTE_ON_CAPTURE] = enabled }
    }

    suspend fun setCategoryFolderRule(category: DocumentCategory, folderId: Long?) {
        if (category == DocumentCategory.ALL) return
        context.settingsDataStore.edit { prefs ->
            val current = parseCategoryFolderRules(prefs[Keys.CATEGORY_FOLDER_RULES]).toMutableMap()
            if (folderId == null || folderId <= 0L) {
                current.remove(category)
            } else {
                current[category] = folderId
            }
            prefs[Keys.CATEGORY_FOLDER_RULES] = serializeCategoryFolderRules(current)
        }
    }

    suspend fun setAutoLockTimeout(timeout: AutoLockTimeout) {
        context.settingsDataStore.edit { it[Keys.AUTO_LOCK_TIMEOUT] = timeout.name }
    }

    suspend fun setAutoFirestoreSyncOnSave(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.AUTO_FIRESTORE_SYNC_ON_SAVE] = enabled }
    }

    suspend fun recordFirestoreSyncComplete(timestampMs: Long, syncedDocCount: Int) {
        context.settingsDataStore.edit {
            it[Keys.LAST_FIRESTORE_SYNC_AT] = timestampMs
            it[Keys.LAST_FIRESTORE_SYNC_COUNT] = syncedDocCount
        }
    }

    suspend fun dismissStaleBackupReminder(timestampMs: Long) {
        context.settingsDataStore.edit {
            it[Keys.STALE_BACKUP_REMINDER_DISMISSED_AT] = timestampMs
        }
    }

    suspend fun setBackupReminderDays(days: Int) {
        val safeDays = if (days in setOf(0, 3, 7, 14, 30)) days else 7
        context.settingsDataStore.edit {
            it[Keys.BACKUP_REMINDER_DAYS] = safeDays
            // Reset snooze when user explicitly changes interval
            it[Keys.STALE_BACKUP_REMINDER_DISMISSED_AT] = 0L
        }
    }

    suspend fun setTrashRetentionDays(days: Int) {
        val safeDays = if (days in setOf(7, 14, 30, 60)) days else 30
        context.settingsDataStore.edit { it[Keys.TRASH_RETENTION_DAYS] = safeDays }
    }

    suspend fun setAutoOcrOnSave(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.AUTO_OCR_ON_SAVE] = enabled }
    }

    suspend fun setDefaultOcrEngine(mode: OcrEngineMode) {
        context.settingsDataStore.edit { it[Keys.DEFAULT_OCR_ENGINE] = mode.key }
    }

    suspend fun setLowLightSuggestionsEnabled(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.LOW_LIGHT_SUGGESTIONS_ENABLED] = enabled }
    }

    suspend fun setMonthlyReceiptBudgetLimit(limit: Double) {
        context.settingsDataStore.edit { it[Keys.MONTHLY_RECEIPT_BUDGET_LIMIT] = limit.coerceAtLeast(0.0) }
    }

    suspend fun setReaderPaperModeKey(key: String) {
        context.settingsDataStore.edit { it[Keys.READER_PAPER_MODE] = key.ifBlank { "ORIGINAL" } }
    }

    suspend fun setExternalShareMode(mode: ExternalShareMode) {
        context.settingsDataStore.edit { it[Keys.EXTERNAL_SHARE_MODE] = mode.key }
    }

    suspend fun togglePinnedFolder(folderId: Long) {
        if (folderId <= 0L) return
        context.settingsDataStore.edit { prefs ->
            val current = parsePinnedFolderIds(prefs[Keys.PINNED_FOLDER_IDS]).toMutableSet()
            if (!current.add(folderId)) {
                current.remove(folderId)
            }
            prefs[Keys.PINNED_FOLDER_IDS] = current.sorted().joinToString(",")
        }
    }

    suspend fun setFolderColor(folderId: Long, colorArgb: Long?) {
        if (folderId <= 0L) return
        context.settingsDataStore.edit { prefs ->
            val current = parseFolderColorMap(prefs[Keys.FOLDER_COLOR_MAP]).toMutableMap()
            if (colorArgb == null) {
                current.remove(folderId)
            } else {
                current[folderId] = colorArgb
            }
            prefs[Keys.FOLDER_COLOR_MAP] = current.entries
                .joinToString(",") { "${it.key}=${it.value}" }
        }
    }

    suspend fun savePdfProfile(profile: SavedPdfExportProfile) {
        context.settingsDataStore.edit { prefs ->
            val current = decodeSavedPdfProfiles(prefs[Keys.SAVED_PDF_PROFILES])
                .filterNot { it.id == profile.id || it.name.equals(profile.name, ignoreCase = true) }
            val updated = (listOf(profile) + current).take(12)
            prefs[Keys.SAVED_PDF_PROFILES] = encodeSavedPdfProfiles(updated)
        }
    }

    suspend fun deletePdfProfile(profileId: String) {
        context.settingsDataStore.edit { prefs ->
            val updated = decodeSavedPdfProfiles(prefs[Keys.SAVED_PDF_PROFILES])
                .filterNot { it.id == profileId }
            prefs[Keys.SAVED_PDF_PROFILES] = encodeSavedPdfProfiles(updated)
            if (prefs[Keys.DEFAULT_PDF_PROFILE_ID] == profileId) {
                prefs.remove(Keys.DEFAULT_PDF_PROFILE_ID)
            }
        }
    }

    suspend fun saveFilterPreset(preset: SavedFilterPreset) {
        context.settingsDataStore.edit { prefs ->
            val current = decodeSavedFilterPresets(prefs[Keys.SAVED_FILTER_PRESETS])
            val updated = upsertSavedFilterPreset(current, preset, maxItems = 12)
            prefs[Keys.SAVED_FILTER_PRESETS] = encodeSavedFilterPresets(updated)
        }
    }

    suspend fun deleteFilterPreset(presetId: String) {
        context.settingsDataStore.edit { prefs ->
            val current = decodeSavedFilterPresets(prefs[Keys.SAVED_FILTER_PRESETS])
            val updated = removeSavedFilterPreset(current, presetId)
            if (updated.isEmpty()) {
                prefs.remove(Keys.SAVED_FILTER_PRESETS)
            } else {
                prefs[Keys.SAVED_FILTER_PRESETS] = encodeSavedFilterPresets(updated)
            }
        }
    }

    suspend fun saveCustomEnhancePreset(
        name: String,
        filter: ScanFilter,
        brightness: Float,
        contrast: Float,
        shadowCleanEnabled: Boolean,
        shadowStrength: Float = 1f,
        thresholdBias: Float = 0f
    ) {
        context.settingsDataStore.edit { prefs ->
            val current = decodeCustomEnhancePresets(prefs[Keys.CUSTOM_ENHANCE_PRESETS])
            val updated = upsertCustomEnhancePreset(
                existing = current,
                name = name,
                filter = filter,
                brightness = brightness,
                contrast = contrast,
                shadowCleanEnabled = shadowCleanEnabled,
                shadowStrength = shadowStrength,
                thresholdBias = thresholdBias
            )
            if (updated.isEmpty()) {
                prefs.remove(Keys.CUSTOM_ENHANCE_PRESETS)
            } else {
                prefs[Keys.CUSTOM_ENHANCE_PRESETS] = encodeCustomEnhancePresets(updated)
            }
        }
    }

    suspend fun deleteCustomEnhancePreset(presetId: String) {
        context.settingsDataStore.edit { prefs ->
            val current = decodeCustomEnhancePresets(prefs[Keys.CUSTOM_ENHANCE_PRESETS])
            val updated = removeCustomEnhancePreset(current, presetId)
            if (updated.isEmpty()) {
                prefs.remove(Keys.CUSTOM_ENHANCE_PRESETS)
            } else {
                prefs[Keys.CUSTOM_ENHANCE_PRESETS] = encodeCustomEnhancePresets(updated)
            }
        }
    }

    suspend fun setDefaultPdfProfileId(profileId: String) {
        context.settingsDataStore.edit { prefs ->
            if (profileId.isBlank()) {
                prefs.remove(Keys.DEFAULT_PDF_PROFILE_ID)
            } else {
                val exists = decodeSavedPdfProfiles(prefs[Keys.SAVED_PDF_PROFILES])
                    .any { it.id == profileId }
                if (exists) {
                    prefs[Keys.DEFAULT_PDF_PROFILE_ID] = profileId
                } else {
                    prefs.remove(Keys.DEFAULT_PDF_PROFILE_ID)
                }
            }
        }
    }

    suspend fun resetPreferencesToDefault() {
        context.settingsDataStore.edit { prefs ->
            // Reset only user preferences; preserve PIN lock, biometrics, Drive account, and sync timestamps.
            prefs.remove(Keys.AUTO_EDGE)
            prefs.remove(Keys.AUTO_CAPTURE)
            prefs.remove(Keys.AUTO_AI_REFINE)
            prefs.remove(Keys.AUTO_ENHANCE)
            prefs.remove(Keys.DEFAULT_FILTER)
            prefs.remove(Keys.CATEGORY_DEFAULT_FILTERS)
            prefs.remove(Keys.PDF_PAGE_SIZE)
            prefs.remove(Keys.PDF_COMPRESSION)
            prefs.remove(Keys.PDF_INCLUDE_PAGE_NUMBERS)
            prefs.remove(Keys.SCAN_QUALITY)
            prefs.remove(Keys.THEME_MODE)
            prefs.remove(Keys.IS_GRID_VIEW)
            prefs.remove(Keys.GRID_COLUMNS)
            prefs.remove(Keys.RECENT_SEARCH_QUERIES)
            prefs.remove(Keys.NAMING_TEMPLATE)
            prefs.remove(Keys.NAMING_PREFIX)
            prefs.remove(Keys.NAMING_CUSTOM_PATTERN)
            prefs.remove(Keys.AUTO_RENAME_ON_VENDOR)
            prefs.remove(Keys.AUTO_MOVE_BY_CATEGORY)
            prefs.remove(Keys.CATEGORY_FOLDER_RULES)
            prefs.remove(Keys.AUTO_LOCK_TIMEOUT)
            prefs.remove(Keys.BACKUP_REMINDER_DAYS)
            prefs.remove(Keys.TRASH_RETENTION_DAYS)
            prefs.remove(Keys.AUTO_OCR_ON_SAVE)
            prefs.remove(Keys.MONTHLY_RECEIPT_BUDGET_LIMIT)
            prefs.remove(Keys.READER_PAPER_MODE)
            prefs.remove(Keys.EXTERNAL_SHARE_MODE)
            prefs.remove(Keys.CAMERA_TIMER_SECONDS)
            prefs.remove(Keys.CAMERA_GRID_CUSTOMIZATION)
            prefs.remove(Keys.DEFAULT_PDF_PROFILE_ID)
        }
    }

    suspend fun renamePdfProfile(profileId: String, newName: String) {
        context.settingsDataStore.edit { prefs ->
            val updated = renameSavedPdfProfile(
                profiles = decodeSavedPdfProfiles(prefs[Keys.SAVED_PDF_PROFILES]),
                profileId = profileId,
                newName = newName
            )
            prefs[Keys.SAVED_PDF_PROFILES] = encodeSavedPdfProfiles(updated)
        }
    }

    suspend fun duplicatePdfProfile(profileId: String, newId: String) {
        context.settingsDataStore.edit { prefs ->
            val updated = duplicateSavedPdfProfile(
                profiles = decodeSavedPdfProfiles(prefs[Keys.SAVED_PDF_PROFILES]),
                profileId = profileId,
                newId = newId
            )
            prefs[Keys.SAVED_PDF_PROFILES] = encodeSavedPdfProfiles(updated)
        }
    }

    suspend fun recordSettingsBackupExport(timestampMs: Long) {
        context.settingsDataStore.edit { it[Keys.LAST_SETTINGS_BACKUP_AT] = timestampMs }
    }

    suspend fun applyBackupPayload(payload: SettingsBackupPayload) {
        val safeTrashDays = if (payload.trashRetentionDays in setOf(7, 14, 30, 60)) payload.trashRetentionDays else 30
        val safeReminderDays = if (payload.backupReminderDays in setOf(0, 3, 7, 14, 30)) payload.backupReminderDays else 7
        context.settingsDataStore.edit { prefs ->
            // Only restore non-sensitive preferences and PDF export profiles.
            // PIN credentials, lockouts, and connected cloud accounts are never overwritten.
            prefs[Keys.AUTO_EDGE] = payload.autoEdgeDetection
            prefs[Keys.AUTO_CAPTURE] = payload.autoCapture
            prefs[Keys.AUTO_AI_REFINE] = payload.autoAiRefine
            prefs[Keys.AUTO_ENHANCE] = payload.autoEnhanceOnCrop
            prefs[Keys.AUTO_OCR_ON_SAVE] = payload.autoOcrOnSave
            prefs[Keys.DEFAULT_OCR_ENGINE] = payload.defaultOcrEngine.key
            prefs[Keys.LOW_LIGHT_SUGGESTIONS_ENABLED] = payload.lowLightSuggestionsEnabled
            prefs[Keys.CAMERA_GRID_GUIDE] = payload.cameraGridGuide.name
            prefs[Keys.CAMERA_GRID_CUSTOMIZATION] = serializeCameraGridCustomization(payload.cameraGridCustomization)
            prefs[Keys.CAMERA_SPIRIT_LEVEL_ENABLED] = payload.cameraSpiritLevelEnabled
            prefs[Keys.CAMERA_TIMER_SECONDS] = sanitizeCameraTimerSeconds(payload.cameraTimerSeconds)
            prefs[Keys.DEFAULT_FILTER] = payload.defaultFilter.name
            val restoredCatFilters = payload.categoryDefaultFilters.filterKeys { it != DocumentCategory.ALL }
            if (restoredCatFilters.isEmpty()) {
                prefs.remove(Keys.CATEGORY_DEFAULT_FILTERS)
            } else {
                prefs[Keys.CATEGORY_DEFAULT_FILTERS] = serializeCategoryDefaultFilters(restoredCatFilters)
            }
            prefs[Keys.SCAN_QUALITY] = payload.scanQuality.name
            prefs[Keys.PDF_PAGE_SIZE] = payload.pdfPageSize.name
            prefs[Keys.PDF_COMPRESSION] = payload.pdfCompression.name
            prefs[Keys.PDF_INCLUDE_PAGE_NUMBERS] = payload.pdfIncludePageNumbers
            prefs[Keys.THEME_MODE] = payload.themeMode.name
            prefs[Keys.IS_GRID_VIEW] = payload.isGridView
            prefs[Keys.GRID_COLUMNS] = if (payload.gridColumns == 3) 3 else 2
            val restoredQueries = payload.recentSearchQueries
                .mapNotNull { it.trim().takeIf { s -> s.length >= 2 }?.take(48) }
                .take(8)
            if (restoredQueries.isEmpty()) {
                prefs.remove(Keys.RECENT_SEARCH_QUERIES)
            } else {
                prefs[Keys.RECENT_SEARCH_QUERIES] = encodeStringListJson(restoredQueries)
            }
            prefs[Keys.NAMING_TEMPLATE] = payload.namingTemplate.name
            prefs[Keys.NAMING_PREFIX] = payload.namingPrefix.trim().take(20)
            prefs[Keys.NAMING_CUSTOM_PATTERN] = payload.namingCustomPattern.trim().take(80)
                .ifBlank { "{DATE}_{CATEGORY}_{VENDOR}" }
            prefs[Keys.AUTO_RENAME_ON_VENDOR] = payload.autoRenameOnVendor
            prefs[Keys.TRASH_RETENTION_DAYS] = safeTrashDays
            prefs[Keys.BACKUP_REMINDER_DAYS] = safeReminderDays
            prefs[Keys.MONTHLY_RECEIPT_BUDGET_LIMIT] = payload.monthlyReceiptBudgetLimit
                .takeIf { it.isFinite() && it >= 0.0 } ?: 0.0
            prefs[Keys.READER_PAPER_MODE] = payload.readerPaperModeKey.ifBlank { "ORIGINAL" }
            prefs[Keys.EXTERNAL_SHARE_MODE] = payload.externalShareMode.key
            prefs[Keys.PINNED_FOLDER_IDS] = payload.pinnedFolderIds
                .filter { it > 0L }
                .sorted()
                .joinToString(",")
            prefs[Keys.FOLDER_COLOR_MAP] = payload.folderColorMap.entries
                .filter { it.key > 0L }
                .joinToString(",") { "${it.key}=${it.value}" }
            prefs[Keys.SAVED_PDF_PROFILES] = encodeSavedPdfProfiles(payload.savedPdfProfiles.take(12))
            if (payload.savedFilterPresets.isEmpty()) {
                prefs.remove(Keys.SAVED_FILTER_PRESETS)
            } else {
                prefs[Keys.SAVED_FILTER_PRESETS] = encodeSavedFilterPresets(payload.savedFilterPresets.take(12))
            }
        }
    }

    private fun parsePinnedFolderIds(raw: String?): Set<Long> {
        if (raw.isNullOrBlank()) return emptySet()
        return raw.split(",")
            .mapNotNull { it.trim().toLongOrNull() }
            .filter { it > 0L }
            .toSet()
    }

    private fun parseFolderColorMap(raw: String?): Map<Long, Long> {
        if (raw.isNullOrBlank()) return emptyMap()
        val result = mutableMapOf<Long, Long>()
        raw.split(",").forEach { entry ->
            val parts = entry.split("=")
            if (parts.size == 2) {
                val id = parts[0].trim().toLongOrNull()
                val argb = parts[1].trim().toLongOrNull()
                if (id != null && id > 0L && argb != null) {
                    result[id] = argb
                }
            }
        }
        return result
    }

    private fun parseCategoryFolderRules(raw: String?): Map<DocumentCategory, Long> {
        if (raw.isNullOrBlank()) return emptyMap()
        val result = mutableMapOf<DocumentCategory, Long>()
        raw.split(",").forEach { entry ->
            val parts = entry.split("=")
            if (parts.size == 2) {
                val cat = DocumentCategory.entries.firstOrNull {
                    it != DocumentCategory.ALL && it.key.equals(parts[0].trim(), ignoreCase = true)
                }
                val id = parts[1].trim().toLongOrNull()
                if (cat != null && id != null && id > 0L) {
                    result[cat] = id
                }
            }
        }
        return result
    }

    private fun serializeCategoryFolderRules(map: Map<DocumentCategory, Long>): String {
        return map.entries
            .filter { it.key != DocumentCategory.ALL && it.value > 0L }
            .joinToString(",") { "${it.key.key}=${it.value}" }
    }

    private fun parseStringListJson(raw: String?): List<String> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val value = arr.optString(i, "").trim()
                    if (value.length >= 2) add(value.take(48))
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun encodeStringListJson(list: List<String>): String {
        val arr = JSONArray()
        list.forEach { arr.put(it) }
        return arr.toString()
    }
}

fun upsertRecentSearchQuery(
    current: List<String>,
    newQuery: String,
    maxItems: Int = 8
): List<String> {
    val clean = newQuery.trim().take(48)
    if (clean.length < 2) return current
    val normalizedNew = normalizeTurkishSearch(clean)
    return buildList {
        add(clean)
        current.forEach { existing ->
            val cleanedExisting = existing.trim().take(48)
            if (cleanedExisting.length >= 2 &&
                normalizeTurkishSearch(cleanedExisting) != normalizedNew &&
                size < maxItems
            ) {
                add(cleanedExisting)
            }
        }
    }
}

fun removeRecentSearchQueryFromList(
    current: List<String>,
    queryToRemove: String
): List<String> {
    val normalizedTarget = normalizeTurkishSearch(queryToRemove.trim())
    if (normalizedTarget.isEmpty()) return current
    return current.filterNot { normalizeTurkishSearch(it.trim()) == normalizedTarget }
}

/**
 * Pure-Kotlin helper that returns the configured default scan filter for [category],
 * falling back to [globalDefault] when no category-specific override exists.
 */
fun resolveDefaultFilterForCategory(
    category: DocumentCategory,
    overrides: Map<DocumentCategory, ScanFilter>,
    globalDefault: ScanFilter
): ScanFilter {
    if (category == DocumentCategory.ALL) return globalDefault
    return overrides[category] ?: globalDefault
}

fun parseCategoryDefaultFilters(raw: String?): Map<DocumentCategory, ScanFilter> {
    if (raw.isNullOrBlank()) return emptyMap()
    val result = LinkedHashMap<DocumentCategory, ScanFilter>()
    raw.split(",").forEach { entry ->
        val parts = entry.split("=")
        if (parts.size == 2) {
            val cat = DocumentCategory.entries.firstOrNull {
                it != DocumentCategory.ALL && it.key.equals(parts[0].trim(), ignoreCase = true)
            }
            val filter = ScanFilter.entries.firstOrNull {
                it.name.equals(parts[1].trim(), ignoreCase = true)
            }
            if (cat != null && filter != null) {
                result[cat] = filter
            }
        }
    }
    return result
}

fun serializeCategoryDefaultFilters(map: Map<DocumentCategory, ScanFilter>): String {
    return map.entries
        .filter { it.key != DocumentCategory.ALL }
        .sortedBy { it.key.ordinal }
        .joinToString(",") { "${it.key.key}=${it.value.name}" }
}

/**
 * Ensures the camera self-timer setting is always one of the supported values: 0 (off), 2s, or 5s.
 */
fun sanitizeCameraTimerSeconds(raw: Int): Int = if (raw in setOf(0, 2, 5)) raw else 0

/**
 * Cycles the camera self-timer preset: Off (0) -> 2s -> 5s -> Off (0).
 */
fun nextCameraTimerSeconds(current: Int): Int = when (sanitizeCameraTimerSeconds(current)) {
    0 -> 2
    2 -> 5
    else -> 0
}

