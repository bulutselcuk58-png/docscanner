package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.scanner.AutoLockTimeout
import com.example.scanner.DocumentCategory
import com.example.scanner.ExternalShareMode
import com.example.scanner.NamingTemplate
import com.example.scanner.PdfCompressionPreset
import com.example.scanner.PdfPageSize
import com.example.scanner.SavedPdfExportProfile
import com.example.scanner.ScanFilter
import com.example.scanner.ScanQuality
import com.example.scanner.ThemeMode
import com.example.scanner.decodeSavedPdfProfiles
import com.example.scanner.encodeSavedPdfProfiles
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
    val lastFirestoreSyncCount: Int = 0,
    val staleBackupReminderDismissedAt: Long = 0L,
    val backupReminderDays: Int = 7,
    val trashRetentionDays: Int = 30,
    val autoOcrOnSave: Boolean = true,
    val monthlyReceiptBudgetLimit: Double = 0.0,
    val readerPaperModeKey: String = "ORIGINAL",
    val externalShareMode: ExternalShareMode = ExternalShareMode.ASK,
    val pinnedFolderIds: Set<Long> = emptySet(),
    val folderColorMap: Map<Long, Long> = emptyMap(),
    val savedPdfProfiles: List<SavedPdfExportProfile> = emptyList()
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
        val STALE_BACKUP_REMINDER_DISMISSED_AT = longPreferencesKey("stale_backup_reminder_dismissed_at")
        val BACKUP_REMINDER_DAYS = intPreferencesKey("backup_reminder_days")
        val TRASH_RETENTION_DAYS = intPreferencesKey("trash_retention_days")
        val AUTO_OCR_ON_SAVE = booleanPreferencesKey("auto_ocr_on_save")
        val MONTHLY_RECEIPT_BUDGET_LIMIT = doublePreferencesKey("monthly_receipt_budget_limit")
        val READER_PAPER_MODE = stringPreferencesKey("reader_paper_mode")
        val EXTERNAL_SHARE_MODE = stringPreferencesKey("external_share_mode")
        val PINNED_FOLDER_IDS = stringPreferencesKey("pinned_folder_ids")
        val FOLDER_COLOR_MAP = stringPreferencesKey("folder_color_map")
        val SAVED_PDF_PROFILES = stringPreferencesKey("saved_pdf_profiles")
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
            lastFirestoreSyncCount = prefs[Keys.LAST_FIRESTORE_SYNC_COUNT] ?: 0,
            staleBackupReminderDismissedAt = prefs[Keys.STALE_BACKUP_REMINDER_DISMISSED_AT] ?: 0L,
            backupReminderDays = (prefs[Keys.BACKUP_REMINDER_DAYS] ?: 7).takeIf {
                it in setOf(0, 3, 7, 14, 30)
            } ?: 7,
            trashRetentionDays = (prefs[Keys.TRASH_RETENTION_DAYS] ?: 30).takeIf {
                it in setOf(7, 14, 30, 60)
            } ?: 30,
            autoOcrOnSave = prefs[Keys.AUTO_OCR_ON_SAVE] ?: true,
            monthlyReceiptBudgetLimit = (prefs[Keys.MONTHLY_RECEIPT_BUDGET_LIMIT] ?: 0.0).coerceAtLeast(0.0),
            readerPaperModeKey = prefs[Keys.READER_PAPER_MODE]?.takeIf { it.isNotBlank() } ?: "ORIGINAL",
            externalShareMode = prefs[Keys.EXTERNAL_SHARE_MODE]
                ?.let { key -> ExternalShareMode.entries.firstOrNull { it.key == key } }
                ?: ExternalShareMode.ASK,
            pinnedFolderIds = parsePinnedFolderIds(prefs[Keys.PINNED_FOLDER_IDS]),
            folderColorMap = parseFolderColorMap(prefs[Keys.FOLDER_COLOR_MAP]),
            savedPdfProfiles = decodeSavedPdfProfiles(prefs[Keys.SAVED_PDF_PROFILES])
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
}
