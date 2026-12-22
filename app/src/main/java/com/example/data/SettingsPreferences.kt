package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.scanner.AutoLockTimeout
import com.example.scanner.DocumentCategory
import com.example.scanner.NamingTemplate
import com.example.scanner.PdfCompressionPreset
import com.example.scanner.PdfPageSize
import com.example.scanner.ScanFilter
import com.example.scanner.ScanQuality
import com.example.scanner.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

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
    val categoryFolderRules: Map<DocumentCategory, Long> = emptyMap(),
    val autoLockTimeout: AutoLockTimeout = AutoLockTimeout.IMMEDIATE,
    val autoFirestoreSyncOnSave: Boolean = false,
    val lastFirestoreSyncAt: Long = 0L,
    val lastFirestoreSyncCount: Int = 0
) {
    val hasPinSet: Boolean get() = pinHash.isNotBlank() && pinSalt.isNotBlank()
    val isDriveConnected: Boolean get() = driveAccountEmail.isNotBlank()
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
        val CATEGORY_FOLDER_RULES = stringPreferencesKey("category_folder_rules")
        val AUTO_LOCK_TIMEOUT = stringPreferencesKey("auto_lock_timeout")
        val AUTO_FIRESTORE_SYNC_ON_SAVE = booleanPreferencesKey("auto_firestore_sync_on_save")
        val LAST_FIRESTORE_SYNC_AT = longPreferencesKey("last_firestore_sync_at")
        val LAST_FIRESTORE_SYNC_COUNT = intPreferencesKey("last_firestore_sync_count")
    }

    val settings: Flow<AppSettings> = context.settingsDataStore.data.map { prefs ->
        AppSettings(
            autoEdgeDetection = prefs[Keys.AUTO_EDGE] ?: true,
            autoCapture = prefs[Keys.AUTO_CAPTURE] ?: true,
            autoAiRefine = prefs[Keys.AUTO_AI_REFINE] ?: true,
            autoEnhanceOnCrop = prefs[Keys.AUTO_ENHANCE] ?: true,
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
            categoryFolderRules = parseCategoryFolderRules(prefs[Keys.CATEGORY_FOLDER_RULES]),
            autoLockTimeout = prefs[Keys.AUTO_LOCK_TIMEOUT]
                ?.let { runCatching { AutoLockTimeout.valueOf(it) }.getOrNull() }
                ?: AutoLockTimeout.IMMEDIATE,
            autoFirestoreSyncOnSave = prefs[Keys.AUTO_FIRESTORE_SYNC_ON_SAVE] ?: false,
            lastFirestoreSyncAt = prefs[Keys.LAST_FIRESTORE_SYNC_AT] ?: 0L,
            lastFirestoreSyncCount = prefs[Keys.LAST_FIRESTORE_SYNC_COUNT] ?: 0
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
}
