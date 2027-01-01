package com.example.data

import android.content.Context
import com.example.core.CrashGuard
import com.example.scanner.CameraGridCustomization
import com.example.scanner.CameraGridGuide
import com.example.scanner.parseCameraGridCustomization
import com.example.scanner.serializeCameraGridCustomization
import com.example.scanner.DateFilter
import com.example.scanner.DocumentCategory
import com.example.scanner.ExternalShareMode
import com.example.scanner.NamingTemplate
import com.example.scanner.OcrEngineMode
import com.example.scanner.PageNumberFormat
import com.example.scanner.PageNumberPosition
import com.example.scanner.PdfCompressionPreset
import com.example.scanner.PdfFilenameTemplate
import com.example.scanner.PdfPageLayoutMode
import com.example.scanner.PdfPageSize
import com.example.scanner.SavedPdfExportProfile
import com.example.scanner.ScanFilter
import com.example.scanner.ScanQuality
import com.example.scanner.ThemeMode
import com.example.scanner.WatermarkStyle

const val SETTINGS_BACKUP_SCHEMA_VERSION = 1
const val SETTINGS_BACKUP_APP_ID = "docscanner"
private const val MAX_SETTINGS_BACKUP_CHARS = 1_000_000

/**
 * Pure-preference backup payload exported/imported as JSON.
 * Sensitive security values (PIN hash/salt, lockout state, Drive/cloud account credentials)
 * are intentionally excluded and never serialized or restored.
 */
data class SettingsBackupPayload(
    val schemaVersion: Int = SETTINGS_BACKUP_SCHEMA_VERSION,
    val exportedAtMs: Long = System.currentTimeMillis(),
    val autoEdgeDetection: Boolean = true,
    val autoCapture: Boolean = true,
    val autoAiRefine: Boolean = true,
    val autoEnhanceOnCrop: Boolean = true,
    val autoOcrOnSave: Boolean = true,
    val defaultOcrEngine: OcrEngineMode = OcrEngineMode.ON_DEVICE,
    val lowLightSuggestionsEnabled: Boolean = true,
    val autoClassifyAndRouteOnCapture: Boolean = true,
    val defaultFilter: ScanFilter = ScanFilter.AUTO,
    val scanQuality: ScanQuality = ScanQuality.HIGH,
    val pdfPageSize: PdfPageSize = PdfPageSize.A4,
    val pdfCompression: PdfCompressionPreset = PdfCompressionPreset.BALANCED,
    val pdfIncludePageNumbers: Boolean = true,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val isGridView: Boolean = true,
    val gridColumns: Int = 2,
    val recentSearchQueries: List<String> = emptyList(),
    val namingTemplate: NamingTemplate = NamingTemplate.STANDARD,
    val namingPrefix: String = "Belge",
    val namingCustomPattern: String = "{DATE}_{CATEGORY}_{VENDOR}",
    val autoRenameOnVendor: Boolean = true,
    val trashRetentionDays: Int = 30,
    val backupReminderDays: Int = 7,
    val monthlyReceiptBudgetLimit: Double = 0.0,
    val readerPaperModeKey: String = "ORIGINAL",
    val externalShareMode: ExternalShareMode = ExternalShareMode.ASK,
    val pinnedFolderIds: Set<Long> = emptySet(),
    val folderColorMap: Map<Long, Long> = emptyMap(),
    val savedPdfProfiles: List<SavedPdfExportProfile> = emptyList(),
    val savedFilterPresets: List<SavedFilterPreset> = emptyList(),
    val cameraGridGuide: CameraGridGuide = CameraGridGuide.THIRDS,
    val cameraGridCustomization: CameraGridCustomization = CameraGridCustomization(),
    val cameraSpiritLevelEnabled: Boolean = true,
    val cameraTimerSeconds: Int = 0,
    val categoryDefaultFilters: Map<DocumentCategory, ScanFilter> = emptyMap()
) {
    companion object {
        fun fromAppSettings(
            settings: AppSettings,
            exportedAtMs: Long = System.currentTimeMillis()
        ): SettingsBackupPayload = SettingsBackupPayload(
            schemaVersion = SETTINGS_BACKUP_SCHEMA_VERSION,
            exportedAtMs = exportedAtMs,
            autoEdgeDetection = settings.autoEdgeDetection,
            autoCapture = settings.autoCapture,
            autoAiRefine = settings.autoAiRefine,
            autoEnhanceOnCrop = settings.autoEnhanceOnCrop,
            autoOcrOnSave = settings.autoOcrOnSave,
            defaultOcrEngine = settings.defaultOcrEngine,
            lowLightSuggestionsEnabled = settings.lowLightSuggestionsEnabled,
            autoClassifyAndRouteOnCapture = settings.autoClassifyAndRouteOnCapture,
            defaultFilter = settings.defaultFilter,
            scanQuality = settings.scanQuality,
            pdfPageSize = settings.pdfPageSize,
            pdfCompression = settings.pdfCompression,
            pdfIncludePageNumbers = settings.pdfIncludePageNumbers,
            themeMode = settings.themeMode,
            isGridView = settings.isGridView,
            gridColumns = if (settings.gridColumns == 3) 3 else 2,
            recentSearchQueries = settings.recentSearchQueries
                .mapNotNull { it.trim().takeIf { s -> s.length >= 2 }?.take(48) }
                .take(8),
            namingTemplate = settings.namingTemplate,
            namingPrefix = settings.namingPrefix,
            namingCustomPattern = settings.namingCustomPattern,
            autoRenameOnVendor = settings.autoRenameOnVendor,
            trashRetentionDays = settings.trashRetentionDays,
            backupReminderDays = settings.backupReminderDays,
            monthlyReceiptBudgetLimit = settings.monthlyReceiptBudgetLimit.coerceAtLeast(0.0),
            readerPaperModeKey = settings.readerPaperModeKey.ifBlank { "ORIGINAL" },
            externalShareMode = settings.externalShareMode,
            pinnedFolderIds = settings.pinnedFolderIds.filter { it > 0L }.toSet(),
            folderColorMap = settings.folderColorMap.filterKeys { it > 0L },
            savedPdfProfiles = settings.savedPdfProfiles.take(12),
            savedFilterPresets = settings.savedFilterPresets.take(12),
            cameraGridGuide = settings.cameraGridGuide,
            cameraGridCustomization = settings.cameraGridCustomization.sanitized(),
            cameraSpiritLevelEnabled = settings.cameraSpiritLevelEnabled,
            cameraTimerSeconds = sanitizeCameraTimerSeconds(settings.cameraTimerSeconds),
            categoryDefaultFilters = settings.categoryDefaultFilters.filterKeys { it != DocumentCategory.ALL }
        )
    }
}

fun formatSettingsBackupPreviewSummary(payload: SettingsBackupPayload): List<String> {
    val lines = mutableListOf<String>()
    lines.add("Tema: ${payload.themeMode.label}")
    val layoutLabel = if (!payload.isGridView) "Liste görünümü" else "${if (payload.gridColumns == 3) 3 else 2} sütunlu ızgara"
    lines.add("Belge düzeni: $layoutLabel")
    lines.add("Dış paylaşım modu: ${payload.externalShareMode.label}")
    lines.add("Varsayılan filtre / kalite: ${payload.defaultFilter.label} • ${payload.scanQuality.label}")
    if (payload.categoryDefaultFilters.isNotEmpty()) {
        lines.add("Kategori filtre kuralları: ${payload.categoryDefaultFilters.size} adet")
    }
    lines.add("Varsayılan OCR motoru: ${payload.defaultOcrEngine.label}")
    lines.add("Düşük ışık filtre önerisi: ${if (payload.lowLightSuggestionsEnabled) "Açık" else "Kapalı"}")
    if (payload.cameraTimerSeconds > 0) {
        lines.add("Kamera zamanlayıcısı: ${payload.cameraTimerSeconds} sn")
    }
    if (payload.cameraGridGuide.isEnabled) {
        lines.add("Izgara stili: ${payload.cameraGridGuide.label} (${payload.cameraGridCustomization.summaryLabel()})")
    }
    lines.add("PDF sayfa / sıkıştırma: ${payload.pdfPageSize.label} • ${payload.pdfCompression.label}")
    lines.add("Adlandırma şablonu: ${payload.namingTemplate.label} (${payload.namingPrefix.ifBlank { "Belge" }})")
    lines.add("Çöp kutusu saklama: ${payload.trashRetentionDays} gün")
    val reminderLabel = if (payload.backupReminderDays <= 0) "Kapalı" else "${payload.backupReminderDays} günde bir"
    lines.add("Yedek hatırlatıcı: $reminderLabel")
    if (payload.monthlyReceiptBudgetLimit > 0.0) {
        lines.add("Aylık harcama hedefi: ${String.format(java.util.Locale.forLanguageTag("tr-TR"), "%.0f TL", payload.monthlyReceiptBudgetLimit)}")
    }
    lines.add("Özel PDF profilleri: ${payload.savedPdfProfiles.size} adet")
    lines.add("Sabitlenmiş klasörler: ${payload.pinnedFolderIds.size} adet • Klasör rengi: ${payload.folderColorMap.size} adet")
    if (payload.recentSearchQueries.isNotEmpty()) {
        lines.add("Kayıtlı son aramalar: ${payload.recentSearchQueries.size} adet")
    }
    if (payload.savedFilterPresets.isNotEmpty()) {
        lines.add("Kayıtlı filtre setleri: ${payload.savedFilterPresets.size} adet")
    }
    return lines
}

fun formatLastSettingsBackupLabel(timestampMs: Long): String {
    if (timestampMs <= 0L) return "Henüz JSON ayar yedeği alınmadı"
    val fmt = java.text.SimpleDateFormat("dd MMM yyyy, HH:mm", java.util.Locale.forLanguageTag("tr-TR"))
    return "Son ayar yedeği: ${fmt.format(java.util.Date(timestampMs))}"
}

fun encodeSettingsBackup(payload: SettingsBackupPayload): String {
    val sb = StringBuilder(2048)
    sb.append("{\n")
    appendField(sb, "schemaVersion", payload.schemaVersion.toString(), comma = true)
    appendStringField(sb, "app", SETTINGS_BACKUP_APP_ID, comma = true)
    appendField(sb, "exportedAtMs", payload.exportedAtMs.toString(), comma = true)
    appendField(sb, "autoEdgeDetection", payload.autoEdgeDetection.toString(), comma = true)
    appendField(sb, "autoCapture", payload.autoCapture.toString(), comma = true)
    appendField(sb, "autoAiRefine", payload.autoAiRefine.toString(), comma = true)
    appendField(sb, "autoEnhanceOnCrop", payload.autoEnhanceOnCrop.toString(), comma = true)
    appendField(sb, "autoOcrOnSave", payload.autoOcrOnSave.toString(), comma = true)
    appendStringField(sb, "defaultOcrEngine", payload.defaultOcrEngine.key, comma = true)
    appendField(sb, "lowLightSuggestionsEnabled", payload.lowLightSuggestionsEnabled.toString(), comma = true)
    appendStringField(sb, "cameraGridGuide", payload.cameraGridGuide.name, comma = true)
    appendStringField(sb, "cameraGridCustomization", serializeCameraGridCustomization(payload.cameraGridCustomization), comma = true)
    appendField(sb, "cameraSpiritLevelEnabled", payload.cameraSpiritLevelEnabled.toString(), comma = true)
    appendField(sb, "cameraTimerSeconds", sanitizeCameraTimerSeconds(payload.cameraTimerSeconds).toString(), comma = true)
    appendField(sb, "autoClassifyAndRouteOnCapture", payload.autoClassifyAndRouteOnCapture.toString(), comma = true)
    appendStringField(sb, "defaultFilter", payload.defaultFilter.name, comma = true)
    appendStringField(sb, "categoryDefaultFilters", serializeCategoryDefaultFilters(payload.categoryDefaultFilters), comma = true)
    appendStringField(sb, "scanQuality", payload.scanQuality.name, comma = true)
    appendStringField(sb, "pdfPageSize", payload.pdfPageSize.name, comma = true)
    appendStringField(sb, "pdfCompression", payload.pdfCompression.name, comma = true)
    appendField(sb, "pdfIncludePageNumbers", payload.pdfIncludePageNumbers.toString(), comma = true)
    appendStringField(sb, "themeMode", payload.themeMode.name, comma = true)
    appendField(sb, "isGridView", payload.isGridView.toString(), comma = true)
    appendField(sb, "gridColumns", (if (payload.gridColumns == 3) 3 else 2).toString(), comma = true)
    appendStringField(sb, "namingTemplate", payload.namingTemplate.name, comma = true)
    appendStringField(sb, "namingPrefix", payload.namingPrefix.trim().take(20), comma = true)
    appendStringField(sb, "namingCustomPattern", payload.namingCustomPattern.trim().take(80).ifBlank { "{DATE}_{CATEGORY}_{VENDOR}" }, comma = true)
    appendField(sb, "autoRenameOnVendor", payload.autoRenameOnVendor.toString(), comma = true)
    appendField(sb, "trashRetentionDays", (payload.trashRetentionDays.takeIf { it in setOf(7, 14, 30, 60) } ?: 30).toString(), comma = true)
    appendField(sb, "backupReminderDays", (payload.backupReminderDays.takeIf { it in setOf(0, 3, 7, 14, 30) } ?: 7).toString(), comma = true)
    val safeBudget = payload.monthlyReceiptBudgetLimit.takeIf { it.isFinite() && it >= 0.0 } ?: 0.0
    appendField(sb, "monthlyReceiptBudgetLimit", safeBudget.toString(), comma = true)
    appendStringField(sb, "readerPaperModeKey", payload.readerPaperModeKey.ifBlank { "ORIGINAL" }, comma = true)
    appendStringField(sb, "externalShareMode", payload.externalShareMode.key, comma = true)

    // recentSearchQueries
    val safeQueries = payload.recentSearchQueries
        .mapNotNull { it.trim().takeIf { s -> s.length >= 2 }?.take(48) }
        .take(8)
    sb.append("  \"recentSearchQueries\": [")
    sb.append(safeQueries.joinToString(", ") { "\"${escapeJsonString(it)}\"" })
    sb.append("],\n")

    // pinnedFolderIds
    val sortedPins = payload.pinnedFolderIds.filter { it > 0L }.sorted()
    sb.append("  \"pinnedFolderIds\": [")
    sb.append(sortedPins.joinToString(", "))
    sb.append("],\n")

    // folderColorMap
    sb.append("  \"folderColorMap\": {")
    val colorEntries = payload.folderColorMap.entries.filter { it.key > 0L }.sortedBy { it.key }
    if (colorEntries.isNotEmpty()) {
        sb.append("\n")
        colorEntries.forEachIndexed { idx, (folderId, argb) ->
            sb.append("    \"").append(folderId).append("\": ").append(argb)
            if (idx < colorEntries.lastIndex) sb.append(",")
            sb.append("\n")
        }
        sb.append("  ")
    }
    sb.append("},\n")

    // savedPdfProfiles
    val profiles = payload.savedPdfProfiles.take(12)
    sb.append("  \"savedPdfProfiles\": [")
    if (profiles.isNotEmpty()) {
        sb.append("\n")
        profiles.forEachIndexed { idx, p ->
            sb.append("    {\n")
            appendStringField(sb, "id", p.id, comma = true, indent = "      ")
            appendStringField(sb, "name", p.name.trim().take(36), comma = true, indent = "      ")
            appendStringField(sb, "pageSize", p.pageSize.name, comma = true, indent = "      ")
            appendStringField(sb, "compression", p.compression.name, comma = true, indent = "      ")
            appendField(sb, "customQualityPercent", p.customQualityPercent.coerceIn(30, 100).toString(), comma = true, indent = "      ")
            appendField(sb, "grayscaleOptimization", p.grayscaleOptimization.toString(), comma = true, indent = "      ")
            appendField(sb, "targetSizeEnabled", p.targetSizeEnabled.toString(), comma = true, indent = "      ")
            val safeTargetMb = p.targetMaxSizeMb.takeIf { it.isFinite() }?.coerceIn(0.3f, 25f) ?: 2.0f
            appendField(sb, "targetMaxSizeMb", safeTargetMb.toString(), comma = true, indent = "      ")
            appendStringField(sb, "layoutMode", p.layoutMode.name, comma = true, indent = "      ")
            appendField(sb, "includePageNumbers", p.includePageNumbers.toString(), comma = true, indent = "      ")
            appendStringField(sb, "pageNumberPosition", p.pageNumberPosition.name, comma = true, indent = "      ")
            appendStringField(sb, "pageNumberFormat", p.pageNumberFormat.name, comma = true, indent = "      ")
            appendField(sb, "watermarkEnabled", p.watermarkEnabled.toString(), comma = true, indent = "      ")
            appendStringField(sb, "watermarkText", p.watermarkText.take(60), comma = true, indent = "      ")
            val safeOpacity = p.watermarkOpacity.takeIf { it.isFinite() }?.coerceIn(0.05f, 0.9f) ?: 0.22f
            appendField(sb, "watermarkOpacity", safeOpacity.toString(), comma = true, indent = "      ")
            appendStringField(sb, "watermarkStyle", p.watermarkStyle.name, comma = true, indent = "      ")
            appendField(sb, "includeSearchableTextLayer", p.includeSearchableTextLayer.toString(), comma = true, indent = "      ")
            appendField(sb, "includeCoverPage", p.includeCoverPage.toString(), comma = true, indent = "      ")
            appendField(sb, "includeTableOfContents", p.includeTableOfContents.toString(), comma = true, indent = "      ")
            appendField(sb, "batesEnabled", p.batesEnabled.toString(), comma = true, indent = "      ")
            appendStringField(sb, "batesPrefix", p.batesPrefix.take(24), comma = true, indent = "      ")
            appendStringField(sb, "filenameTemplate", p.filenameTemplate.name, comma = false, indent = "      ")
            sb.append("    }")
            if (idx < profiles.lastIndex) sb.append(",")
            sb.append("\n")
        }
        sb.append("  ")
    }
    sb.append("],\n")

    // savedFilterPresets
    val filterPresets = payload.savedFilterPresets.take(12)
    sb.append("  \"savedFilterPresets\": [")
    if (filterPresets.isNotEmpty()) {
        sb.append("\n")
        filterPresets.forEachIndexed { idx, fp ->
            sb.append("    {\n")
            appendStringField(sb, "id", fp.id, comma = true, indent = "      ")
            appendStringField(sb, "name", fp.name.trim().take(36), comma = true, indent = "      ")
            appendStringField(sb, "query", fp.query.trim().take(80), comma = true, indent = "      ")
            appendStringField(sb, "categoryKey", fp.category.key, comma = true, indent = "      ")
            appendStringField(sb, "dateFilter", fp.dateFilter.name, comma = true, indent = "      ")
            appendField(sb, "favoritesOnly", fp.favoritesOnly.toString(), comma = true, indent = "      ")
            appendStringField(sb, "selectedTag", fp.selectedTag.orEmpty().trim().take(36), comma = true, indent = "      ")
            appendField(sb, "searchOcrOnly", fp.searchOcrOnly.toString(), comma = false, indent = "      ")
            sb.append("    }")
            if (idx < filterPresets.lastIndex) sb.append(",")
            sb.append("\n")
        }
        sb.append("  ")
    }
    sb.append("]\n")
    sb.append("}\n")
    return sb.toString()
}

fun decodeSettingsBackup(raw: String, context: Context? = null): Result<SettingsBackupPayload> {
    if (raw.isBlank()) {
        return Result.failure(IllegalArgumentException("Yedek dosyası boş."))
    }
    if (raw.length > MAX_SETTINGS_BACKUP_CHARS) {
        return Result.failure(IllegalArgumentException("Yedek dosyası beklenenden çok büyük."))
    }
    return runCatching {
        val parsed = MiniJsonParser(raw).parseValue()
        val root = parsed as? Map<*, *>
            ?: throw IllegalArgumentException("Geçersiz JSON biçimi (kök nesne bekleniyordu).")

        val appId = root["app"] as? String
        if (appId != SETTINGS_BACKUP_APP_ID) {
            throw IllegalArgumentException("Bu dosya docscanner ayar yedeği değil.")
        }
        val schemaVersion = (root["schemaVersion"] as? Number)?.toInt()
            ?: throw IllegalArgumentException("Yedek dosyasında sürüm bilgisi eksik.")
        if (schemaVersion < 1 || schemaVersion > SETTINGS_BACKUP_SCHEMA_VERSION) {
            throw IllegalArgumentException("Desteklenmeyen yedek sürümü: v$schemaVersion")
        }

        val exportedAtMs = (root["exportedAtMs"] as? Number)?.toLong() ?: System.currentTimeMillis()
        val trashDays = ((root["trashRetentionDays"] as? Number)?.toInt() ?: 30)
            .takeIf { it in setOf(7, 14, 30, 60) } ?: 30
        val reminderDays = ((root["backupReminderDays"] as? Number)?.toInt() ?: 7)
            .takeIf { it in setOf(0, 3, 7, 14, 30) } ?: 7
        val budget = (root["monthlyReceiptBudgetLimit"] as? Number)?.toDouble()
            ?.takeIf { it.isFinite() && it >= 0.0 } ?: 0.0

        val pinnedIds = (root["pinnedFolderIds"] as? List<*>)
            ?.mapNotNull { (it as? Number)?.toLong() }
            ?.filter { it > 0L }
            ?.toSet()
            ?: emptySet()

        val colorMap = mutableMapOf<Long, Long>()
        (root["folderColorMap"] as? Map<*, *>)?.forEach { (k, v) ->
            val id = (k as? String)?.toLongOrNull()
            val argb = (v as? Number)?.toLong()
            if (id != null && id > 0L && argb != null) {
                colorMap[id] = argb
            }
        }

        val profiles = (root["savedPdfProfiles"] as? List<*>)
            ?.mapNotNull { entry ->
                val map = entry as? Map<*, *> ?: return@mapNotNull null
                val id = (map["id"] as? String)?.trim()?.takeIf { it.isNotEmpty() } ?: return@mapNotNull null
                val name = (map["name"] as? String)?.trim()?.takeIf { it.isNotEmpty() }?.take(36) ?: return@mapNotNull null
                SavedPdfExportProfile(
                    id = id,
                    name = name,
                    pageSize = enumOrDefault(map["pageSize"] as? String, PdfPageSize.A4),
                    compression = enumOrDefault(map["compression"] as? String, PdfCompressionPreset.BALANCED),
                    customQualityPercent = ((map["customQualityPercent"] as? Number)?.toInt() ?: 82).coerceIn(30, 100),
                    grayscaleOptimization = map["grayscaleOptimization"] as? Boolean ?: false,
                    targetSizeEnabled = map["targetSizeEnabled"] as? Boolean ?: false,
                    targetMaxSizeMb = ((map["targetMaxSizeMb"] as? Number)?.toFloat() ?: 2.0f)
                        .takeIf { it.isFinite() }?.coerceIn(0.3f, 25f) ?: 2.0f,
                    layoutMode = enumOrDefault(map["layoutMode"] as? String, PdfPageLayoutMode.SINGLE),
                    includePageNumbers = map["includePageNumbers"] as? Boolean ?: true,
                    pageNumberPosition = enumOrDefault(map["pageNumberPosition"] as? String, PageNumberPosition.BOTTOM_CENTER),
                    pageNumberFormat = enumOrDefault(map["pageNumberFormat"] as? String, PageNumberFormat.SLASH),
                    watermarkEnabled = map["watermarkEnabled"] as? Boolean ?: false,
                    watermarkText = (map["watermarkText"] as? String).orEmpty().take(60),
                    watermarkOpacity = ((map["watermarkOpacity"] as? Number)?.toFloat() ?: 0.22f)
                        .takeIf { it.isFinite() }?.coerceIn(0.05f, 0.9f) ?: 0.22f,
                    watermarkStyle = enumOrDefault(map["watermarkStyle"] as? String, WatermarkStyle.DIAGONAL_TILED),
                    includeSearchableTextLayer = map["includeSearchableTextLayer"] as? Boolean ?: false,
                    includeCoverPage = map["includeCoverPage"] as? Boolean ?: false,
                    includeTableOfContents = map["includeTableOfContents"] as? Boolean ?: false,
                    batesEnabled = map["batesEnabled"] as? Boolean ?: false,
                    batesPrefix = (map["batesPrefix"] as? String).orEmpty().ifBlank { "BELGE-" }.take(24),
                    filenameTemplate = enumOrDefault(map["filenameTemplate"] as? String, PdfFilenameTemplate.TITLE_ONLY)
                )
            }
            ?.distinctBy { it.id }
            ?.take(12)
            ?: emptyList()

        val shareKey = root["externalShareMode"] as? String
        val shareMode = ExternalShareMode.entries.firstOrNull { it.key == shareKey } ?: ExternalShareMode.ASK

        val recentQueries = (root["recentSearchQueries"] as? List<*>)
            ?.mapNotNull { (it as? String)?.trim()?.takeIf { s -> s.length >= 2 }?.take(48) }
            ?.distinctBy { it.lowercase(java.util.Locale.forLanguageTag("tr-TR")) }
            ?.take(8)
            ?: emptyList()

        val filterPresets = (root["savedFilterPresets"] as? List<*>)
            ?.mapNotNull { entry ->
                val map = entry as? Map<*, *> ?: return@mapNotNull null
                val id = (map["id"] as? String)?.trim()?.takeIf { it.isNotEmpty() } ?: return@mapNotNull null
                val name = (map["name"] as? String)?.trim()?.takeIf { it.isNotEmpty() }?.take(36) ?: return@mapNotNull null
                val catKey = (map["categoryKey"] as? String).orEmpty()
                val category = DocumentCategory.entries.firstOrNull {
                    it.key.equals(catKey, ignoreCase = true)
                } ?: DocumentCategory.ALL
                val tag = (map["selectedTag"] as? String)?.trim()?.take(36)?.takeIf { it.isNotEmpty() }
                SavedFilterPreset(
                    id = id,
                    name = name,
                    query = (map["query"] as? String).orEmpty().trim().take(80),
                    categoryKey = category.key,
                    dateFilter = enumOrDefault(map["dateFilter"] as? String, DateFilter.ALL),
                    favoritesOnly = map["favoritesOnly"] as? Boolean ?: false,
                    selectedTag = tag,
                    searchOcrOnly = map["searchOcrOnly"] as? Boolean ?: false
                )
            }
            ?.distinctBy { it.id }
            ?.take(12)
            ?: emptyList()

        SettingsBackupPayload(
            schemaVersion = schemaVersion,
            exportedAtMs = exportedAtMs,
            autoEdgeDetection = root["autoEdgeDetection"] as? Boolean ?: true,
            autoCapture = root["autoCapture"] as? Boolean ?: true,
            autoAiRefine = root["autoAiRefine"] as? Boolean ?: true,
            autoEnhanceOnCrop = root["autoEnhanceOnCrop"] as? Boolean ?: true,
            autoOcrOnSave = root["autoOcrOnSave"] as? Boolean ?: true,
            defaultOcrEngine = (root["defaultOcrEngine"] as? String)
                ?.let { key -> OcrEngineMode.entries.firstOrNull { it.key == key } }
                ?: OcrEngineMode.ON_DEVICE,
            lowLightSuggestionsEnabled = root["lowLightSuggestionsEnabled"] as? Boolean ?: true,
            autoClassifyAndRouteOnCapture = root["autoClassifyAndRouteOnCapture"] as? Boolean ?: true,
            defaultFilter = enumOrDefault(root["defaultFilter"] as? String, ScanFilter.AUTO),
            scanQuality = enumOrDefault(root["scanQuality"] as? String, ScanQuality.HIGH),
            pdfPageSize = enumOrDefault(root["pdfPageSize"] as? String, PdfPageSize.A4),
            pdfCompression = enumOrDefault(root["pdfCompression"] as? String, PdfCompressionPreset.BALANCED),
            pdfIncludePageNumbers = root["pdfIncludePageNumbers"] as? Boolean ?: true,
            themeMode = enumOrDefault(root["themeMode"] as? String, ThemeMode.SYSTEM),
            isGridView = root["isGridView"] as? Boolean ?: true,
            gridColumns = ((root["gridColumns"] as? Number)?.toInt() ?: 2).let { if (it == 3) 3 else 2 },
            recentSearchQueries = recentQueries,
            namingTemplate = enumOrDefault(root["namingTemplate"] as? String, NamingTemplate.STANDARD),
            namingPrefix = (root["namingPrefix"] as? String)?.trim()?.take(20) ?: "Belge",
            namingCustomPattern = (root["namingCustomPattern"] as? String)?.trim()?.take(80)
                ?.ifBlank { "{DATE}_{CATEGORY}_{VENDOR}" } ?: "{DATE}_{CATEGORY}_{VENDOR}",
            autoRenameOnVendor = root["autoRenameOnVendor"] as? Boolean ?: true,
            trashRetentionDays = trashDays,
            backupReminderDays = reminderDays,
            monthlyReceiptBudgetLimit = budget,
            readerPaperModeKey = (root["readerPaperModeKey"] as? String)?.ifBlank { "ORIGINAL" } ?: "ORIGINAL",
            externalShareMode = shareMode,
            pinnedFolderIds = pinnedIds,
            folderColorMap = colorMap,
            savedPdfProfiles = profiles,
            savedFilterPresets = filterPresets,
            cameraGridGuide = enumOrDefault(root["cameraGridGuide"] as? String, CameraGridGuide.THIRDS),
            cameraGridCustomization = parseCameraGridCustomization(root["cameraGridCustomization"] as? String),
            cameraSpiritLevelEnabled = root["cameraSpiritLevelEnabled"] as? Boolean ?: true,
            cameraTimerSeconds = sanitizeCameraTimerSeconds((root["cameraTimerSeconds"] as? Number)?.toInt() ?: 0),
            categoryDefaultFilters = parseCategoryDefaultFilters(root["categoryDefaultFilters"] as? String)
        )
    }.onFailure { err ->
        if (context != null && err !is IllegalArgumentException) {
            CrashGuard.recordException(context, "Ayar Yedeği Çözümleme", err)
        }
    }
}

private inline fun <reified T : Enum<T>> enumOrDefault(raw: String?, default: T): T {
    if (raw.isNullOrBlank()) return default
    return runCatching { enumValueOf<T>(raw) }.getOrDefault(default)
}

private fun appendField(sb: StringBuilder, key: String, rawValue: String, comma: Boolean, indent: String = "  ") {
    sb.append(indent).append('"').append(escapeJsonString(key)).append("\": ").append(rawValue)
    if (comma) sb.append(',')
    sb.append('\n')
}

private fun appendStringField(sb: StringBuilder, key: String, value: String, comma: Boolean, indent: String = "  ") {
    appendField(sb, key, "\"${escapeJsonString(value)}\"", comma, indent)
}

private fun escapeJsonString(value: String): String {
    val out = StringBuilder(value.length + 8)
    for (ch in value) {
        when (ch) {
            '\\' -> out.append("\\\\")
            '"' -> out.append("\\\"")
            '\b' -> out.append("\\b")
            '\u000C' -> out.append("\\f")
            '\n' -> out.append("\\n")
            '\r' -> out.append("\\r")
            '\t' -> out.append("\\t")
            else -> if (ch.code < 0x20) {
                out.append(String.format("\\u%04x", ch.code))
            } else {
                out.append(ch)
            }
        }
    }
    return out.toString()
}

private class MiniJsonParser(private val input: String) {
    private var pos = 0

    fun parseValue(): Any? {
        skipWhitespace()
        if (pos >= input.length) throw IllegalArgumentException("Beklenmeyen dosya sonu.")
        val result = when (val ch = input[pos]) {
            '{' -> parseObject()
            '[' -> parseArray()
            '"' -> parseString()
            't' -> parseLiteral("true", true)
            'f' -> parseLiteral("false", false)
            'n' -> parseLiteral("null", null)
            '-', in '0'..'9' -> parseNumber()
            else -> throw IllegalArgumentException("Geçersiz JSON karakteri: '$ch' (konum $pos)")
        }
        return result
    }

    private fun parseObject(): Map<String, Any?> {
        pos++ // '{'
        skipWhitespace()
        val map = LinkedHashMap<String, Any?>()
        if (pos < input.length && input[pos] == '}') {
            pos++
            return map
        }
        while (true) {
            skipWhitespace()
            if (pos >= input.length || input[pos] != '"') {
                throw IllegalArgumentException("JSON nesnesinde anahtar bekleniyordu (konum $pos).")
            }
            val key = parseString()
            skipWhitespace()
            if (pos >= input.length || input[pos] != ':') {
                throw IllegalArgumentException("':' bekleniyordu (konum $pos).")
            }
            pos++
            val value = parseValue()
            map[key] = value
            skipWhitespace()
            if (pos >= input.length) throw IllegalArgumentException("Kapanmamış JSON nesnesi.")
            when (input[pos]) {
                ',' -> pos++
                '}' -> {
                    pos++
                    return map
                }
                else -> throw IllegalArgumentException("',' veya '}' bekleniyordu (konum $pos).")
            }
        }
    }

    private fun parseArray(): List<Any?> {
        pos++ // '['
        skipWhitespace()
        val list = ArrayList<Any?>()
        if (pos < input.length && input[pos] == ']') {
            pos++
            return list
        }
        while (true) {
            list.add(parseValue())
            skipWhitespace()
            if (pos >= input.length) throw IllegalArgumentException("Kapanmamış JSON dizisi.")
            when (input[pos]) {
                ',' -> pos++
                ']' -> {
                    pos++
                    return list
                }
                else -> throw IllegalArgumentException("',' veya ']' bekleniyordu (konum $pos).")
            }
        }
    }

    private fun parseString(): String {
        pos++ // opening '"'
        val sb = StringBuilder()
        while (pos < input.length) {
            val ch = input[pos++]
            when (ch) {
                '"' -> return sb.toString()
                '\\' -> {
                    if (pos >= input.length) throw IllegalArgumentException("Eksik kaçış dizisi.")
                    when (val esc = input[pos++]) {
                        '"' -> sb.append('"')
                        '\\' -> sb.append('\\')
                        '/' -> sb.append('/')
                        'b' -> sb.append('\b')
                        'f' -> sb.append('\u000C')
                        'n' -> sb.append('\n')
                        'r' -> sb.append('\r')
                        't' -> sb.append('\t')
                        'u' -> {
                            if (pos + 4 > input.length) throw IllegalArgumentException("Geçersiz unicode kaçışı.")
                            val hex = input.substring(pos, pos + 4)
                            sb.append(hex.toInt(16).toChar())
                            pos += 4
                        }
                        else -> throw IllegalArgumentException("Bilinmeyen kaçış: '\\$esc'")
                    }
                }
                else -> sb.append(ch)
            }
        }
        throw IllegalArgumentException("Kapanmamış JSON metni.")
    }

    private fun parseLiteral(literal: String, value: Any?): Any? {
        if (!input.startsWith(literal, pos)) {
            throw IllegalArgumentException("Geçersiz JSON değeri (konum $pos).")
        }
        pos += literal.length
        return value
    }

    private fun parseNumber(): Number {
        val start = pos
        if (input[pos] == '-') pos++
        while (pos < input.length && input[pos] in '0'..'9') pos++
        var isFloat = false
        if (pos < input.length && input[pos] == '.') {
            isFloat = true
            pos++
            while (pos < input.length && input[pos] in '0'..'9') pos++
        }
        if (pos < input.length && (input[pos] == 'e' || input[pos] == 'E')) {
            isFloat = true
            pos++
            if (pos < input.length && (input[pos] == '+' || input[pos] == '-')) pos++
            while (pos < input.length && input[pos] in '0'..'9') pos++
        }
        val numStr = input.substring(start, pos)
        return if (isFloat) {
            numStr.toDoubleOrNull() ?: throw IllegalArgumentException("Geçersiz sayı: $numStr")
        } else {
            numStr.toLongOrNull() ?: numStr.toDoubleOrNull()
                ?: throw IllegalArgumentException("Geçersiz sayı: $numStr")
        }
    }

    private fun skipWhitespace() {
        while (pos < input.length && input[pos] in " \t\r\n") {
            pos++
        }
    }
}
