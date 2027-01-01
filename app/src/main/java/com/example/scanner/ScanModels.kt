package com.example.scanner

import kotlin.math.abs

data class NormPoint(
    val x: Float,
    val y: Float
) {
    fun coerceInUnit(): NormPoint = NormPoint(
        x = x.coerceIn(0f, 1f),
        y = y.coerceIn(0f, 1f)
    )
}

data class DocumentQuad(
    val topLeft: NormPoint,
    val topRight: NormPoint,
    val bottomRight: NormPoint,
    val bottomLeft: NormPoint
) {
    fun coerceInBounds(): DocumentQuad = DocumentQuad(
        topLeft = topLeft.coerceInUnit(),
        topRight = topRight.coerceInUnit(),
        bottomRight = bottomRight.coerceInUnit(),
        bottomLeft = bottomLeft.coerceInUnit()
    )

    fun area(): Float {
        val x1 = topLeft.x; val y1 = topLeft.y
        val x2 = topRight.x; val y2 = topRight.y
        val x3 = bottomRight.x; val y3 = bottomRight.y
        val x4 = bottomLeft.x; val y4 = bottomLeft.y
        val s = (x1 * y2 - x2 * y1) +
            (x2 * y3 - x3 * y2) +
            (x3 * y4 - x4 * y3) +
            (x4 * y1 - x1 * y4)
        return abs(s) * 0.5f
    }

    fun isRoughlyEqual(other: DocumentQuad, threshold: Float = 0.045f): Boolean {
        return abs(topLeft.x - other.topLeft.x) < threshold &&
            abs(topLeft.y - other.topLeft.y) < threshold &&
            abs(topRight.x - other.topRight.x) < threshold &&
            abs(topRight.y - other.topRight.y) < threshold &&
            abs(bottomRight.x - other.bottomRight.x) < threshold &&
            abs(bottomRight.y - other.bottomRight.y) < threshold &&
            abs(bottomLeft.x - other.bottomLeft.x) < threshold &&
            abs(bottomLeft.y - other.bottomLeft.y) < threshold
    }

    fun rotated90CW(): DocumentQuad = DocumentQuad(
        topLeft = NormPoint(1f - bottomLeft.y, bottomLeft.x),
        topRight = NormPoint(1f - topLeft.y, topLeft.x),
        bottomRight = NormPoint(1f - topRight.y, topRight.x),
        bottomLeft = NormPoint(1f - bottomRight.y, bottomRight.x)
    ).coerceInBounds()

    companion object {
        fun fullFrame(): DocumentQuad = DocumentQuad(
            topLeft = NormPoint(0.01f, 0.01f),
            topRight = NormPoint(0.99f, 0.01f),
            bottomRight = NormPoint(0.99f, 0.99f),
            bottomLeft = NormPoint(0.01f, 0.99f)
        )

        fun defaultInset(margin: Float = 0.08f): DocumentQuad = DocumentQuad(
            topLeft = NormPoint(margin, margin),
            topRight = NormPoint(1f - margin, margin),
            bottomRight = NormPoint(1f - margin, 1f - margin),
            bottomLeft = NormPoint(margin, 1f - margin)
        )

        /** Orders any 4 arbitrary points into (topLeft, topRight, bottomRight, bottomLeft). */
        fun orderCorners(points: List<NormPoint>): DocumentQuad {
            if (points.size != 4) return fullFrame()
            val sortedBySum = points.sortedBy { it.x + it.y }
            val tl = sortedBySum.first()
            val br = sortedBySum.last()
            val remaining = points.filter { it !== tl && it !== br }
            val sortedByDiff = remaining.sortedBy { it.y - it.x }
            val tr = sortedByDiff.firstOrNull() ?: points[1]
            val bl = sortedByDiff.lastOrNull() ?: points[3]
            return DocumentQuad(tl, tr, br, bl).coerceInBounds()
        }
    }
}

enum class ScanFilter(val label: String, val shortLabel: String) {
    MAGIC_COLOR("Sihirli Renk", "Sihirli"),
    BW_MAGIC_COLOR("S/B Sihirli Renk", "S/B Sihirli"),
    AUTO("Otomatik Renk", "Otomatik"),
    VIVID("Belge+", "Belge+"),
    GRAY_THRESHOLD("Gri Eşikleme", "Gri Eşik"),
    GRAY("Gri Ton", "Gri"),
    BW("Siyah-Beyaz", "S/B"),
    BW_HIGH_CONTRAST("S/B Yüksek Kontrast", "S/B+"),
    BW_OTSU("Otsu S/B", "Otsu"),
    WOLF_BW("Wolf S/B", "Wolf"),
    LOW_LIGHT_ADAPTIVE("Düşük Işık Adaptif", "Gece S/B"),
    NIGHT_ENHANCE("Düşük Işık Renkli", "Gece Renk"),
    WHITEBOARD("Beyaz Tahta", "Tahta"),
    OCR_ULTRA("OCR Netleştirme", "OCR+"),
    ECO_PRINT("Toner Tasarrufu", "Toner"),
    INK_POP("Mürekkep+", "Mürekkep+"),
    SEPIA_ARCHIVE("Arşiv Sepya", "Sepya"),
    BRIGHTEN("Aydınlık", "Aydınlık"),
    ORIGINAL("Orijinal", "Orijinal")
}

enum class DocumentCategory(val key: String, val label: String) {
    ALL("ALL", "Tümü"),
    INVOICE("INVOICE", "Fatura"),
    CONTRACT("CONTRACT", "Sözleşme"),
    ID("ID", "Kimlik"),
    NOTES("NOTES", "Notlar"),
    REPORT("REPORT", "Rapor"),
    OTHER("OTHER", "Diğer");

    companion object {
        fun fromKey(key: String?): DocumentCategory =
            entries.firstOrNull { it.key.equals(key, ignoreCase = true) } ?: OTHER

        fun fromAiLabel(label: String?): DocumentCategory {
            if (label.isNullOrBlank()) return OTHER
            val normalized = label.trim().lowercase()
            return when {
                normalized.contains("fatura") || normalized.contains("fiş") || normalized.contains("makbuz") -> INVOICE
                normalized.contains("sözleşme") || normalized.contains("kontrat") || normalized.contains("belge") -> CONTRACT
                normalized.contains("kimlik") || normalized.contains("ehliyet") || normalized.contains("pasaport") -> ID
                normalized.contains("not") || normalized.contains("el yazı") || normalized.contains("defter") -> NOTES
                normalized.contains("rapor") || normalized.contains("form") || normalized.contains("dilekçe") -> REPORT
                else -> entries.firstOrNull { it.key.equals(label, ignoreCase = true) || it.label.equals(label, ignoreCase = true) } ?: OTHER
            }
        }

        val selectableCategories: List<DocumentCategory>
            get() = entries.filter { it != ALL }
    }
}

enum class CaptureMode(val label: String) {
    SINGLE("Tekli"),
    BATCH("Çoklu"),
    ID("Kimlik"),
    BOOK("Kitap"),
    OCR("OCR")
}

enum class SortOrder(val label: String) {
    NEWEST("En Yeni"),
    OLDEST("En Eski"),
    NAME("İsme Göre"),
    PAGES("Sayfa Sayısına Göre")
}

enum class TranslateLanguage(val code: String, val label: String) {
    TR("tr", "Türkçe"),
    EN("en", "İngilizce"),
    DE("de", "Almanca"),
    FR("fr", "Fransızca"),
    ES("es", "İspanyolca"),
    AR("ar", "Arapça")
}

enum class PdfPageSize(val label: String) {
    A4("A4 (210 × 297 mm)"),
    LETTER("Letter (8.5 × 11 in)"),
    FIT("Görsel Boyutu")
}

enum class ScanQuality(val label: String, val maxDimPx: Int, val jpegQuality: Int) {
    HIGH("Yüksek (En Net)", 3000, 96),
    MEDIUM("Orta (Dengeli)", 2200, 90),
    COMPACT("Kompakt (Küçük Boyut)", 1600, 82)
}

enum class PdfCompressionPreset(
    val label: String,
    val description: String,
    val maxDimPx: Int,
    val jpegQuality: Int
) {
    COMPACT("Küçük Dosya", "E-posta ve mesajlaşma için ideal", 1050, 62),
    BALANCED("Dengeli", "Net metin ve makul boyut", 1600, 82),
    HIGH("Yüksek Kalite", "Baskı ve arşiv için en yüksek netlik", 2200, 92)
}

enum class ThemeMode(val label: String) {
    SYSTEM("Sistem"),
    LIGHT("Açık"),
    DARK("Koyu")
}

enum class CameraGridGuide(val label: String, val fullLabel: String) {
    THIRDS("3×3", "3×3 Izgara"),
    PERSPECTIVE("Perspektif", "Perspektif Izgarası"),
    A4_FRAME("A4", "A4 Çerçevesi"),
    NONE("Kapalı", "Kapalı");

    val isEnabled: Boolean get() = this != NONE

    fun next(): CameraGridGuide = when (this) {
        THIRDS -> PERSPECTIVE
        PERSPECTIVE -> A4_FRAME
        A4_FRAME -> NONE
        NONE -> THIRDS
    }
}

enum class CameraGridColor(val label: String, val testTagSuffix: String) {
    AUTO("Otomatik", "auto"),
    WHITE("Beyaz", "white"),
    CYAN("Camgöbeği", "cyan"),
    AMBER("Amber", "amber"),
    GREEN("Yeşil", "green")
}

enum class CameraGridLineStyle(val label: String, val testTagSuffix: String) {
    SOLID("Düz", "solid"),
    DASHED("Kesikli", "dashed")
}

const val CAMERA_GRID_MIN_OPACITY = 0.2f
const val CAMERA_GRID_MAX_OPACITY = 1.0f
const val CAMERA_GRID_MIN_STROKE_DP = 0.8f
const val CAMERA_GRID_MAX_STROKE_DP = 2.6f

data class CameraGridCustomization(
    val opacity: Float = 0.6f,
    val strokeWidthDp: Float = 1.2f,
    val color: CameraGridColor = CameraGridColor.AUTO,
    val lineStyle: CameraGridLineStyle = CameraGridLineStyle.SOLID,
    val showCenterCrosshair: Boolean = true,
    val showIntersectionDots: Boolean = true
) {
    fun sanitized(): CameraGridCustomization = copy(
        opacity = sanitizeCameraGridOpacity(opacity),
        strokeWidthDp = sanitizeCameraGridStrokeWidth(strokeWidthDp)
    )

    fun summaryLabel(): String {
        val pct = (sanitizeCameraGridOpacity(opacity) * 100f).toInt()
        return "${color.label} • %$pct • ${lineStyle.label}"
    }
}

fun sanitizeCameraGridOpacity(raw: Float): Float =
    if (raw.isFinite()) raw.coerceIn(CAMERA_GRID_MIN_OPACITY, CAMERA_GRID_MAX_OPACITY) else 0.6f

fun sanitizeCameraGridStrokeWidth(raw: Float): Float =
    if (raw.isFinite()) raw.coerceIn(CAMERA_GRID_MIN_STROKE_DP, CAMERA_GRID_MAX_STROKE_DP) else 1.2f

fun serializeCameraGridCustomization(config: CameraGridCustomization): String {
    val safe = config.sanitized()
    return buildString {
        append("o=").append(String.format(java.util.Locale.US, "%.2f", safe.opacity))
        append(";w=").append(String.format(java.util.Locale.US, "%.2f", safe.strokeWidthDp))
        append(";c=").append(safe.color.name)
        append(";s=").append(safe.lineStyle.name)
        append(";x=").append(if (safe.showCenterCrosshair) "1" else "0")
        append(";d=").append(if (safe.showIntersectionDots) "1" else "0")
    }
}

fun parseCameraGridCustomization(raw: String?): CameraGridCustomization {
    if (raw.isNullOrBlank()) return CameraGridCustomization()
    var opacity = 0.6f
    var strokeWidth = 1.2f
    var color = CameraGridColor.AUTO
    var lineStyle = CameraGridLineStyle.SOLID
    var crosshair = true
    var dots = true
    raw.split(";").forEach { entry ->
        val idx = entry.indexOf('=')
        if (idx <= 0 || idx >= entry.lastIndex) return@forEach
        val key = entry.substring(0, idx).trim()
        val value = entry.substring(idx + 1).trim()
        when (key) {
            "o" -> value.toFloatOrNull()?.let { opacity = sanitizeCameraGridOpacity(it) }
            "w" -> value.toFloatOrNull()?.let { strokeWidth = sanitizeCameraGridStrokeWidth(it) }
            "c" -> CameraGridColor.entries.firstOrNull { it.name.equals(value, ignoreCase = true) }?.let { color = it }
            "s" -> CameraGridLineStyle.entries.firstOrNull { it.name.equals(value, ignoreCase = true) }?.let { lineStyle = it }
            "x" -> crosshair = value != "0" && !value.equals("false", ignoreCase = true)
            "d" -> dots = value != "0" && !value.equals("false", ignoreCase = true)
        }
    }
    return CameraGridCustomization(
        opacity = opacity,
        strokeWidthDp = strokeWidth,
        color = color,
        lineStyle = lineStyle,
        showCenterCrosshair = crosshair,
        showIntersectionDots = dots
    )
}

enum class NamingTemplate(val label: String, val patternHint: String) {
    STANDARD("Standart", "Tarama 19 Ara 14:30"),
    DATE_CATEGORY("Tarih + Kategori", "2026-12-19_Fatura"),
    DATE_CATEGORY_VENDOR("Tarih + Kategori + Firma", "2026-12-19_Fatura_Migros"),
    VENDOR_DATE("Firma + Tarih", "Migros_2026-12-19"),
    CATEGORY_VENDOR_DATE("Kategori + Firma + Tarih", "Fatura_Migros_2026-12-19"),
    CATEGORY_DATE("Kategori + Tarih", "Fatura - 19 Ara 2026"),
    PREFIX_DATE_CATEGORY("Ön Ek + Tarih + Kategori", "Belge_20261219_Fatura"),
    COMPACT_CODE("Kısa Kod", "DOC_20261219_1430"),
    CUSTOM_TEMPLATE("Özel Şablon", "{DATE}_{CATEGORY}_{VENDOR}");

    fun formatTitle(
        category: DocumentCategory = DocumentCategory.OTHER,
        customPrefix: String = "Belge",
        nowMillis: Long = System.currentTimeMillis(),
        vendor: String = "",
        title: String = "",
        customPattern: String = "{DATE}_{CATEGORY}_{VENDOR}"
    ): String {
        val catLabel = sanitizeSegment(
            if (category == DocumentCategory.ALL) DocumentCategory.OTHER.label else category.label
        ).ifBlank { "Belge" }
        val cleanPrefix = sanitizeSegment(customPrefix).ifBlank { "Belge" }.take(20)
        val cleanVendor = sanitizeSegment(vendor).take(32)
        val cleanTitle = sanitizeSegment(title).take(40)
        val trLocale = java.util.Locale.forLanguageTag("tr-TR")
        val date = java.util.Date(nowMillis)
        val isoDate = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US).format(date)
        val compactDate = java.text.SimpleDateFormat("yyyyMMdd", java.util.Locale.US).format(date)
        val compactDateTime = java.text.SimpleDateFormat("yyyyMMdd_HHmm", java.util.Locale.US).format(date)
        val trDate = java.text.SimpleDateFormat("dd MMM yyyy", trLocale).format(date)
        val trDateTime = java.text.SimpleDateFormat("dd MMM HH:mm", trLocale).format(date)

        return when (this) {
            STANDARD -> "Tarama $trDateTime"
            DATE_CATEGORY -> "${isoDate}_$catLabel"
            DATE_CATEGORY_VENDOR -> listOf(isoDate, catLabel, cleanVendor)
                .filter { it.isNotBlank() }
                .joinToString("_")
            VENDOR_DATE -> listOf(cleanVendor.ifBlank { catLabel }, isoDate)
                .filter { it.isNotBlank() }
                .joinToString("_")
            CATEGORY_VENDOR_DATE -> listOf(catLabel, cleanVendor, isoDate)
                .filter { it.isNotBlank() }
                .joinToString("_")
            CATEGORY_DATE -> "$catLabel - $trDate"
            PREFIX_DATE_CATEGORY -> "${cleanPrefix}_${compactDate}_$catLabel"
            COMPACT_CODE -> "DOC_$compactDateTime"
            CUSTOM_TEMPLATE -> {
                val pattern = customPattern.trim().ifBlank { "{DATE}_{CATEGORY}_{VENDOR}" }
                val replaced = pattern
                    .replace("{DATETIME}", compactDateTime, ignoreCase = true)
                    .replace("{DATE}", isoDate, ignoreCase = true)
                    .replace("{CATEGORY}", catLabel, ignoreCase = true)
                    .replace("{VENDOR}", cleanVendor, ignoreCase = true)
                    .replace("{TITLE}", cleanTitle, ignoreCase = true)
                    .replace("{PREFIX}", cleanPrefix, ignoreCase = true)
                sanitizeSegment(replaced)
                    .replace(Regex("[_\\-\\s]{2,}"), "_")
                    .trim('_', '-', ' ')
                    .ifBlank { "${isoDate}_$catLabel" }
            }
        }
    }

    companion object {
        val AVAILABLE_PLACEHOLDERS = listOf(
            "{DATE}" to "Tarih",
            "{CATEGORY}" to "Kategori",
            "{VENDOR}" to "Firma",
            "{TITLE}" to "Başlık",
            "{PREFIX}" to "Ön Ek"
        )

        fun sanitizeSegment(raw: String): String {
            return raw
                .replace(Regex("[/\\\\:*?\"<>|]"), "")
                .replace(Regex("\\s+"), " ")
                .trim()
        }
    }
}

data class WatermarkConfig(
    val text: String = "",
    val alpha: Float = 0.22f
)

enum class PageNumberPosition(val label: String) {
    BOTTOM_CENTER("Alt Orta"),
    BOTTOM_RIGHT("Alt Sağ"),
    BOTTOM_LEFT("Alt Sol"),
    TOP_RIGHT("Üst Sağ")
}

enum class PageNumberFormat(val label: String) {
    SLASH("1 / 5"),
    LABELED("Sayfa 1 / 5"),
    SIMPLE("1")
}

enum class WatermarkStyle(val label: String) {
    DIAGONAL_SINGLE("Tek Çapraz"),
    DIAGONAL_TILED("Döşemeli"),
    FOOTER_BANNER("Alt Bant")
}

enum class PdfPageLayoutMode(val label: String, val shortLabel: String, val pagesPerSheet: Int) {
    SINGLE("Tekli (1 Sayfa)", "Tekli", 1),
    TWO_UP("2'li Yerleşim (Sayfa Başına 2)", "2'li PDF", 2),
    FOUR_UP("4'lü Izgara (2×2)", "4'lü PDF", 4)
}

enum class QuickSharePreset(
    val label: String,
    val subtitle: String,
    val compression: PdfCompressionPreset,
    val targetSizeEnabled: Boolean,
    val targetMaxSizeMb: Float,
    val layoutMode: PdfPageLayoutMode,
    val includeSearchableText: Boolean,
    val includeCoverPage: Boolean = false,
    val includeTableOfContents: Boolean = false
) {
    WHATSAPP(
        label = "WhatsApp",
        subtitle = "≤ 1.5 MB • Hızlı sohbet paylaşımı",
        compression = PdfCompressionPreset.COMPACT,
        targetSizeEnabled = true,
        targetMaxSizeMb = 1.5f,
        layoutMode = PdfPageLayoutMode.SINGLE,
        includeSearchableText = false
    ),
    EMAIL(
        label = "E-posta",
        subtitle = "Dengeli kalite • Aranabilir metin",
        compression = PdfCompressionPreset.BALANCED,
        targetSizeEnabled = false,
        targetMaxSizeMb = 5.0f,
        layoutMode = PdfPageLayoutMode.SINGLE,
        includeSearchableText = true
    ),
    ARCHIVE(
        label = "Arşiv",
        subtitle = "Kapak + İçindekiler + OCR",
        compression = PdfCompressionPreset.BALANCED,
        targetSizeEnabled = false,
        targetMaxSizeMb = 5.0f,
        layoutMode = PdfPageLayoutMode.SINGLE,
        includeSearchableText = true,
        includeCoverPage = true,
        includeTableOfContents = true
    ),
    PRINT(
        label = "Yüksek Baskı",
        subtitle = "A4 • En net yazdırma kalitesi",
        compression = PdfCompressionPreset.HIGH,
        targetSizeEnabled = false,
        targetMaxSizeMb = 10.0f,
        layoutMode = PdfPageLayoutMode.SINGLE,
        includeSearchableText = false
    ),
    ECO_TWO_UP(
        label = "2'li Tasarruf",
        subtitle = "Tek sayfada 2 sayfa yerleşimi",
        compression = PdfCompressionPreset.BALANCED,
        targetSizeEnabled = false,
        targetMaxSizeMb = 4.0f,
        layoutMode = PdfPageLayoutMode.TWO_UP,
        includeSearchableText = false
    )
}

enum class PdfFilenameTemplate(val key: String, val label: String, val previewSuffix: String) {
    TITLE_ONLY("TITLE_ONLY", "Belge Adı", "Belge.pdf"),
    TITLE_DATE("TITLE_DATE", "Ad + Tarih", "Belge_2026-12-23.pdf"),
    CATEGORY_TITLE("CATEGORY_TITLE", "Kategori + Ad", "Fatura_Belge.pdf"),
    DATE_SCAN("DATE_SCAN", "Tarih + Ad", "2026-12-23_Belge.pdf")
}

fun sanitizePdfFilenameSegment(raw: String, fallback: String = "Belge"): String {
    val cleaned = raw
        .replace(Regex("[^a-zA-Z0-9çÇğĞıİöÖşŞüÜ _-]"), "")
        .trim()
        .replace(Regex("\\s+"), "_")
    return cleaned.ifBlank { fallback }.take(48)
}

fun formatPdfExportFilename(
    title: String,
    category: DocumentCategory,
    template: PdfFilenameTemplate,
    timestampMs: Long = System.currentTimeMillis()
): String {
    val safeTitle = sanitizePdfFilenameSegment(title, "docscanner_Dokuman")
    val dateStamp = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US)
        .format(java.util.Date(timestampMs))
    val catLabel = sanitizePdfFilenameSegment(category.label, "Belge")
    return when (template) {
        PdfFilenameTemplate.TITLE_ONLY -> safeTitle
        PdfFilenameTemplate.TITLE_DATE -> "${safeTitle}_$dateStamp"
        PdfFilenameTemplate.CATEGORY_TITLE -> "${catLabel}_$safeTitle"
        PdfFilenameTemplate.DATE_SCAN -> "${dateStamp}_$safeTitle"
    }.take(64)
}

data class MonthlyBudgetAlert(
    val monthlySpend: Double,
    val budgetLimit: Double,
    val percentUsed: Int,
    val isExceeded: Boolean
)

fun computeMonthlyBudgetAlert(monthlySpend: Double, budgetLimit: Double): MonthlyBudgetAlert? {
    if (budgetLimit <= 0.0 || monthlySpend <= 0.0) return null
    val ratio = monthlySpend / budgetLimit
    if (ratio < 0.80) return null
    val pct = kotlin.math.round(ratio * 100.0).toInt().coerceAtLeast(80)
    return MonthlyBudgetAlert(
        monthlySpend = monthlySpend,
        budgetLimit = budgetLimit,
        percentUsed = pct,
        isExceeded = monthlySpend >= budgetLimit
    )
}

data class PdfExportOptions(
    val pageSize: PdfPageSize = PdfPageSize.A4,
    val compression: PdfCompressionPreset = PdfCompressionPreset.BALANCED,
    val customQualityPercent: Int = PdfCompressionPreset.BALANCED.jpegQuality,
    val grayscaleOptimization: Boolean = false,
    val targetSizeEnabled: Boolean = false,
    val targetMaxSizeMb: Float = 2.0f,
    val layoutMode: PdfPageLayoutMode = PdfPageLayoutMode.SINGLE,
    val includePageNumbers: Boolean = true,
    val pageNumberPosition: PageNumberPosition = PageNumberPosition.BOTTOM_CENTER,
    val pageNumberFormat: PageNumberFormat = PageNumberFormat.SLASH,
    val watermarkEnabled: Boolean = false,
    val watermarkText: String = "",
    val watermarkOpacity: Float = 0.22f,
    val watermarkStyle: WatermarkStyle = WatermarkStyle.DIAGONAL_TILED,
    val includeSearchableTextLayer: Boolean = false,
    val passwordEnabled: Boolean = false,
    val pdfPassword: String = "",
    val allowPdfPrinting: Boolean = true,
    val includeCoverPage: Boolean = false,
    val coverSubtitle: String = "",
    val coverAuthorOrOrg: String = "",
    val coverNotes: String = "",
    val includeTableOfContents: Boolean = false,
    val headerText: String = "",
    val footerText: String = "",
    val batesEnabled: Boolean = false,
    val batesPrefix: String = "BELGE-",
    val batesStartNumber: Int = 1,
    val batesDigits: Int = 4,
    val filenameTemplate: PdfFilenameTemplate = PdfFilenameTemplate.TITLE_ONLY
) {
    fun formatBatesNumber(sheetZeroIndex: Int): String {
        val number = (batesStartNumber + sheetZeroIndex).coerceAtLeast(1)
        val digits = batesDigits.coerceIn(3, 8)
        return "${batesPrefix.trim()}${number.toString().padStart(digits, '0')}"
    }
    fun formatPageNumber(pageIndex: Int, totalPages: Int): String {
        val number = pageIndex + 1
        return when (pageNumberFormat) {
            PageNumberFormat.SLASH -> "$number / $totalPages"
            PageNumberFormat.LABELED -> "Sayfa $number / $totalPages"
            PageNumberFormat.SIMPLE -> "$number"
        }
    }

    fun applyQuickPreset(preset: QuickSharePreset, hasOcrText: Boolean = false): PdfExportOptions = copy(
        pageSize = if (pageSize == PdfPageSize.FIT && preset.layoutMode != PdfPageLayoutMode.SINGLE) {
            PdfPageSize.A4
        } else {
            pageSize
        },
        compression = preset.compression,
        customQualityPercent = preset.compression.jpegQuality,
        targetSizeEnabled = preset.targetSizeEnabled,
        targetMaxSizeMb = preset.targetMaxSizeMb,
        layoutMode = preset.layoutMode,
        includeSearchableTextLayer = preset.includeSearchableText && hasOcrText,
        includeCoverPage = preset.includeCoverPage,
        includeTableOfContents = preset.includeTableOfContents,
        includePageNumbers = if (preset == QuickSharePreset.ARCHIVE) true else includePageNumbers
    )
}

data class PendingScanPage(
    val id: String,
    val originalPath: String,
    val croppedPath: String? = null,
    val quad: DocumentQuad = DocumentQuad.defaultInset(),
    val rotationDegrees: Int = 0,
    val filter: ScanFilter = ScanFilter.AUTO,
    val brightness: Float = 0f,
    val contrast: Float = 1f,
    val shadowCleanEnabled: Boolean = false,
    val shadowStrength: Float = 1f,
    val thresholdBias: Float = 0f,
    val autoDeskewOnWarp: Boolean = false,
    val fineTiltDegrees: Float = 0f,
    val fineShearX: Float = 0f,
    val aiDetected: Boolean = false,
    val aiConfidence: Int = 0,
    val suggestedTitle: String? = null,
    val suggestedCategory: DocumentCategory? = null
)

data class AiCornerAnalysis(
    val quad: DocumentQuad,
    val documentDetected: Boolean,
    val confidence: Int,
    val suggestedTitle: String,
    val suggestedCategory: DocumentCategory,
    val note: String
)

data class AiDocumentSummary(
    val title: String,
    val summary: String,
    val keyPoints: List<String>,
    val detectedDate: String,
    val detectedAmount: String
)

data class AiOcrResult(
    val fullText: String,
    val language: String,
    val wordCount: Int
)

enum class DateFilter(val label: String) {
    ALL("Tüm Tarihler"),
    TODAY("Bugün"),
    LAST_7_DAYS("Son 7 Gün"),
    LAST_30_DAYS("Son 30 Gün");

    fun matches(timestampMs: Long, nowMs: Long = System.currentTimeMillis()): Boolean {
        return when (this) {
            ALL -> true
            TODAY -> (nowMs - timestampMs) <= 24L * 60L * 60L * 1000L
            LAST_7_DAYS -> (nowMs - timestampMs) <= 7L * 24L * 60L * 60L * 1000L
            LAST_30_DAYS -> (nowMs - timestampMs) <= 30L * 24L * 60L * 60L * 1000L
        }
    }
}

data class AiReceiptData(
    val merchant: String = "",
    val dateText: String = "",
    val vatAmount: String = "",
    val totalAmount: String = "",
    val currency: String = "TL",
    val categoryHint: String = "INVOICE"
)

data class AiBusinessCardData(
    val fullName: String = "",
    val company: String = "",
    val jobTitle: String = "",
    val phone: String = "",
    val secondaryPhone: String = "",
    val email: String = "",
    val website: String = "",
    val address: String = ""
) {
    val hasAnyContent: Boolean
        get() = listOf(fullName, company, jobTitle, phone, secondaryPhone, email, website, address)
            .any { it.isNotBlank() }
}

data class DocumentChatMessage(
    val id: String = java.util.UUID.randomUUID().toString(),
    val isUser: Boolean,
    val text: String,
    val timestampMs: Long = System.currentTimeMillis()
)

data class AiMetadataSuggestion(
    val title: String,
    val category: DocumentCategory,
    val tags: List<String>
)

fun parseFlexibleAmount(raw: String): Double {
    val cleaned = raw.replace(Regex("[^0-9.,-]"), "").trim()
    if (cleaned.isEmpty()) return 0.0
    val normalized = when {
        cleaned.contains(',') && cleaned.contains('.') -> {
            if (cleaned.lastIndexOf(',') > cleaned.lastIndexOf('.')) {
                cleaned.replace(".", "").replace(",", ".")
            } else {
                cleaned.replace(",", "")
            }
        }
        cleaned.contains(',') -> {
            val parts = cleaned.split(',')
            if (parts.last().length == 2) cleaned.replace(",", ".") else cleaned.replace(",", "")
        }
        else -> cleaned
    }
    return normalized.toDoubleOrNull() ?: 0.0
}

data class AiExtractedTable(
    val tableTitle: String = "",
    val headers: List<String> = emptyList(),
    val rows: List<List<String>> = emptyList(),
    val note: String = ""
) {
    val hasContent: Boolean
        get() = headers.any { it.isNotBlank() } || rows.any { row -> row.any { it.isNotBlank() } }

    val columnCount: Int
        get() = maxOf(headers.size, rows.maxOfOrNull { it.size } ?: 0)
}

enum class OfficialStampPreset(val label: String, val colorArgb: Int) {
    APPROVED("ONAYLANDI", 0xFF0F766E.toInt()),
    PAID("ÖDENDİ", 0xFF15803D.toInt()),
    CONFIDENTIAL("GİZLİ", 0xFFDC2626.toInt()),
    DRAFT("TASLAK", 0xFFD97706.toInt()),
    ORIGINAL("ORİJİNAL", 0xFF1D4ED8.toInt()),
    CANCELLED("İPTAL", 0xFF991B1B.toInt())
}

enum class PiiCategory(val key: String, val label: String) {
    TC_KIMLIK("TC_KIMLIK", "T.C. Kimlik"),
    IBAN("IBAN", "IBAN"),
    PHONE("PHONE", "Telefon"),
    CARD_NO("CARD_NO", "Kart No"),
    TAX_NO("TAX_NO", "Vergi No"),
    EMAIL("EMAIL", "E-posta"),
    ADDRESS("ADDRESS", "Adres"),
    LICENSE_PLATE("LICENSE_PLATE", "Araç Plakası"),
    BIRTH_DATE("BIRTH_DATE", "Doğum Tarihi"),
    PERSON_NAME("PERSON_NAME", "Ad Soyad"),
    SIGNATURE("SIGNATURE", "İmza"),
    OTHER("OTHER", "Gizli Bilgi");

    companion object {
        fun fromKey(raw: String?): PiiCategory =
            entries.firstOrNull { it.key.equals(raw?.trim(), ignoreCase = true) } ?: OTHER
    }
}

enum class RedactionStyle(val key: String, val label: String, val description: String) {
    BLACK_BAR("BLACK_BAR", "Siyah Şerit", "Tam opak koyu kapatma"),
    PIXELATE("PIXELATE", "Pikselleştir", "Mozaik bloklarla gizle"),
    BLUR_MASK("BLUR_MASK", "Bulanık Maske", "Yumuşak buzlu maske")
}

enum class HighResDpiPreset(
    val dpi: Int,
    val label: String,
    val subtitle: String,
    val maxDimPx: Int
) {
    STANDARD_150(150, "150 DPI", "Hızlı • Web & paylaşım", 1754),
    PRINT_300(300, "300 DPI", "Baskı kalitesi (A4)", 3508),
    ULTRA_450(450, "450 DPI", "Ultra net • İnce metin", 4600)
}

enum class ExportImageFormat(
    val key: String,
    val ext: String,
    val mimeType: String,
    val label: String
) {
    PNG("PNG", "png", "image/png", "PNG (Kayıpsız)"),
    JPEG("JPEG", "jpg", "image/jpeg", "JPEG (%95)")
}

data class HighResRenderedPage(
    val id: String,
    val pageNumber: Int,
    val filePath: String,
    val widthPx: Int,
    val heightPx: Int,
    val sizeBytes: Long,
    val format: ExportImageFormat,
    val isSelected: Boolean = true
)

data class DetectedPiiItem(
    val id: String,
    val category: PiiCategory,
    val maskedPreview: String,
    val left: Float,
    val top: Float,
    val right: Float,
    val bottom: Float,
    val isSelected: Boolean = true,
    val isManual: Boolean = false
)

enum class ContractRiskLevel(val key: String, val label: String) {
    LOW("LOW", "Düşük Risk"),
    MEDIUM("MEDIUM", "Orta Risk"),
    HIGH("HIGH", "Yüksek Risk");

    companion object {
        fun fromKey(raw: String?): ContractRiskLevel =
            entries.firstOrNull { it.key.equals(raw?.trim(), ignoreCase = true) } ?: MEDIUM
    }
}

enum class ContractClauseSeverity(val key: String, val label: String) {
    CRITICAL("CRITICAL", "Kritik Risk"),
    WARNING("WARNING", "Dikkat"),
    INFO("INFO", "Bilgi");

    companion object {
        fun fromKey(raw: String?): ContractClauseSeverity =
            entries.firstOrNull { it.key.equals(raw?.trim(), ignoreCase = true) } ?: WARNING
    }
}

data class AiContractClause(
    val title: String,
    val severity: ContractClauseSeverity,
    val excerpt: String,
    val explanation: String,
    val recommendation: String
)

data class AiContractAnalysis(
    val contractType: String,
    val overallRisk: ContractRiskLevel,
    val riskScore: Int,
    val summary: String,
    val keyObligations: List<String>,
    val riskyClauses: List<AiContractClause>,
    val questionsBeforeSigning: List<String>
)

data class AiContractRevisionDraft(
    val clauseTitle: String,
    val proposedClause: String,
    val rationale: String,
    val replyMessage: String
)

data class OcrTextBlock(
    val text: String,
    val left: Float,
    val top: Float,
    val right: Float,
    val bottom: Float
)

data class AiSearchablePageOcr(
    val fullText: String,
    val blocks: List<OcrTextBlock>
)

data class SearchablePdfPageLayer(
    val plainText: String = "",
    val blocks: List<OcrTextBlock> = emptyList()
) {
    val hasContent: Boolean
        get() = blocks.any { it.text.isNotBlank() } || plainText.isNotBlank()
}

enum class ReplyDraftPurpose(val key: String, val label: String, val hint: String) {
    FORMAL_REPLY("FORMAL_REPLY", "Resmi Yanıt", "Kurum veya karşı tarafa resmi cevap"),
    OBJECTION_PETITION("OBJECTION_PETITION", "İtiraz Dilekçesi", "Fatura, ceza veya karara itiraz"),
    CANCELLATION_REQUEST("CANCELLATION_REQUEST", "Fesih / İptal", "Abonelik, sözleşme veya hizmet iptali"),
    INFO_REQUEST("INFO_REQUEST", "Bilgi Talebi", "Resmi açıklama veya belge talebi"),
    FRIENDLY_EMAIL("FRIENDLY_EMAIL", "Nazik E-posta", "Müşteri hizmeti veya iş e-postası")
}

enum class ReplyDraftTone(val key: String, val label: String) {
    FORMAL("FORMAL", "Resmi / Hukuki"),
    POLITE("POLITE", "Kibar ve Net"),
    FIRM("FIRM", "Kararlı İtiraz")
}

data class AiReplyDraft(
    val subject: String,
    val recipientSuggestion: String,
    val draftBody: String,
    val attachmentsChecklist: List<String>,
    val tips: String
)

data class AiHandwritingResult(
    val title: String,
    val cleanText: String,
    val bulletPoints: List<String>,
    val uncertainWords: List<String>,
    val readabilityNote: String
)

enum class TaskPriority(val key: String, val label: String) {
    HIGH("HIGH", "Yüksek"),
    MEDIUM("MEDIUM", "Orta"),
    NORMAL("NORMAL", "Normal");

    companion object {
        fun fromKey(raw: String?): TaskPriority =
            entries.firstOrNull { it.key.equals(raw?.trim(), ignoreCase = true) } ?: NORMAL
    }
}

data class HandwritingTaskItem(
    val id: String,
    val title: String,
    val dueDateIso: String = "",
    val timeText: String = "",
    val priority: TaskPriority = TaskPriority.NORMAL,
    val notes: String = "",
    val isDone: Boolean = false
)

data class HandwritingChecklistItem(
    val id: String,
    val text: String,
    val group: String = "",
    val isDone: Boolean = false
)

data class HandwritingSummaryResult(
    val headline: String = "",
    val executiveSummary: String = "",
    val keyTakeaways: List<String> = emptyList(),
    val checklistItems: List<HandwritingChecklistItem> = emptyList()
)

enum class SignatureStampPreset(
    val key: String,
    val chipLabel: String,
    val stampText: String,
    val defaultIncludeDate: Boolean,
    val defaultColorArgb: Long
) {
    NONE("NONE", "Yok", "", false, 0xFF1E3A8A),
    DATE_ONLY("DATE_ONLY", "Tarih", "", true, 0xFF0F172A),
    APPROVED("APPROVED", "ONAYLANDI", "ONAYLANDI", true, 0xFF0F766E),
    REVIEWED("REVIEWED", "İNCELENDİ", "İNCELENDİ", true, 0xFF1E3A8A),
    PAID("PAID", "ÖDENDİ", "ÖDENDİ", true, 0xFFB91C1C),
    CERTIFIED_COPY("CERTIFIED_COPY", "ASLI GİBİDİR", "ASLI GİBİDİR", true, 0xFF1E3A8A),
    CUSTOM("CUSTOM", "Özel", "KONTROL EDİLDİ", true, 0xFFB91C1C)
}

enum class PdfSecurityMode(val label: String) {
    ENCRYPT("Şifre Koy"),
    UNLOCK("Şifre Kaldır")
}

enum class DeadlineEventType(val key: String, val label: String) {
    EXPIRY("EXPIRY", "Son Kullanma"),
    RENEWAL("RENEWAL", "Yenileme"),
    PAYMENT("PAYMENT", "Son Ödeme"),
    APPOINTMENT("APPOINTMENT", "Randevu"),
    NOTICE("NOTICE", "İhbar / Fesih"),
    OTHER("OTHER", "Önemli Tarih");

    companion object {
        fun fromKey(raw: String?): DeadlineEventType =
            entries.firstOrNull { it.key.equals(raw?.trim(), ignoreCase = true) } ?: OTHER
    }
}

data class AiExtractedDeadline(
    val title: String,
    val eventType: DeadlineEventType,
    val dateIso: String,
    val timeText: String = "",
    val notes: String = "",
    val suggestedReminderDaysBefore: Int = 7
)

data class AiDeadlineAnalysis(
    val documentSummary: String,
    val detectedCategoryHint: String,
    val events: List<AiExtractedDeadline>
)

enum class PdfImageExtractMode(val label: String) {
    EMBEDDED_IMAGES("Görseller"),
    RENDER_PAGES("Sayfalar"),
    TEXT_CONTENT("Metin (.txt)")
}

data class ExtractedPdfPageText(
    val pageNumber: Int,
    val text: String
)

enum class OcrRepairMode(val key: String, val label: String, val subtitle: String) {
    SPELLING_PUNCTUATION("SPELLING", "Yazım & İmla", "Hatalı harf ve noktalama düzelt"),
    FORMAT_CLEAN("FORMAT", "Başlık & Paragraf", "Kırık satırları birleştir ve düzenle"),
    TABLE_REPAIR("TABLE", "Tablo Onarımı", "Sütunları düzgün tabloya çevir")
}

enum class DiffChangeType(val key: String, val label: String) {
    MODIFIED("MODIFIED", "Değişen"),
    ADDED("ADDED", "Eklenen"),
    REMOVED("REMOVED", "Silinen");

    companion object {
        fun fromKey(raw: String?): DiffChangeType =
            entries.firstOrNull { it.key.equals(raw?.trim(), ignoreCase = true) } ?: MODIFIED
    }
}

enum class DiffImportance(val key: String, val label: String) {
    HIGH("HIGH", "Kritik"),
    MEDIUM("MEDIUM", "Orta"),
    LOW("LOW", "Düşük");

    companion object {
        fun fromKey(raw: String?): DiffImportance =
            entries.firstOrNull { it.key.equals(raw?.trim(), ignoreCase = true) } ?: MEDIUM
    }
}

data class DocumentDiffItem(
    val sectionTitle: String,
    val changeType: DiffChangeType,
    val beforeText: String = "",
    val afterText: String = "",
    val impactNote: String = "",
    val importance: DiffImportance = DiffImportance.MEDIUM
)

data class AiDocumentCompareResult(
    val summary: String,
    val similarityScore: Int,
    val riskAssessment: String,
    val changes: List<DocumentDiffItem>
)

data class StudyFlashcard(
    val front: String,
    val back: String,
    val topic: String = ""
)

data class StudyQuizQuestion(
    val question: String,
    val options: List<String>,
    val correctIndex: Int,
    val explanation: String = ""
)

data class AiStudyPackResult(
    val title: String,
    val overview: String,
    val flashcards: List<StudyFlashcard>,
    val quizQuestions: List<StudyQuizQuestion>
)

data class OrganizedPdfPage(
    val id: String,
    val originalIndex: Int,
    val thumbnailPath: String,
    val rotationDegrees: Int = 0,
    val isDeleted: Boolean = false
)

enum class PlainLanguageDomain(val key: String, val label: String) {
    LEGAL("LEGAL", "Hukuki / Sözleşme"),
    MEDICAL("MEDICAL", "Tıbbi / Rapor"),
    FINANCE("FINANCE", "Banka / Finans"),
    GENERAL("GENERAL", "Genel Sade Anlatım")
}

data class GlossaryTerm(
    val term: String,
    val plainMeaning: String
)

data class AiPlainLanguageResult(
    val title: String,
    val plainSummary: String,
    val keyPoints: List<String>,
    val glossary: List<GlossaryTerm>,
    val actionSteps: List<String>
)

data class PlainLanguageExampleItem(
    val excerptOrClause: String,
    val whatItMeans: String,
    val realLifeExample: String,
    val watchOutNote: String = "",
    val riskLevel: String = "ORTA"
)

data class AiAudioSummaryResult(
    val title: String,
    val spokenScript: String,
    val highlights: List<String>,
    val estimatedSeconds: Int
)

enum class PdfCompressLevel(
    val key: String,
    val label: String,
    val subtitle: String,
    val maxSidePx: Int,
    val jpegQuality: Int
) {
    LIGHT("LIGHT", "Hafif", "Net kalite, orta küçülme", 1600, 78),
    BALANCED("BALANCED", "Dengeli", "Önerilen netlik / boyut", 1240, 60),
    STRONG("STRONG", "Maksimum", "E-posta ve kota dostu", 920, 42)
}

data class DocumentChecklistItem(
    val id: String,
    val text: String,
    val isDone: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

data class AiLabeledValue(
    val value: String,
    val context: String = ""
)

data class AiKeyEntitiesResult(
    val title: String,
    val people: List<String>,
    val organizations: List<String>,
    val dates: List<AiLabeledValue>,
    val amounts: List<AiLabeledValue>,
    val identifiers: List<AiLabeledValue>,
    val locations: List<String>
) {
    val isEmpty: Boolean
        get() = people.isEmpty() &&
            organizations.isEmpty() &&
            dates.isEmpty() &&
            amounts.isEmpty() &&
            identifiers.isEmpty() &&
            locations.isEmpty()
}

enum class QuickMessageChannel(val key: String, val label: String) {
    WHATSAPP("WHATSAPP", "WhatsApp"),
    EMAIL("EMAIL", "E-posta"),
    SHORT_NOTE("SHORT_NOTE", "Kısa Not / SMS")
}

enum class QuickMessageTone(val key: String, val label: String) {
    FRIENDLY("FRIENDLY", "Samimi & Hızlı"),
    FORMAL("FORMAL", "Resmi & Kurumsal"),
    FOLLOW_UP("FOLLOW_UP", "Hatırlatma / Takip")
}

data class AiQuickMessageResult(
    val subject: String,
    val messageBody: String,
    val channel: QuickMessageChannel,
    val tone: QuickMessageTone
)

data class ExternalPdfMergeItem(
    val id: String,
    val tempPath: String,
    val displayName: String,
    val pageCount: Int,
    val sizeBytes: Long
)

enum class DocumentWorkflowStatus(val key: String, val label: String, val colorArgb: Long) {
    NONE("NONE", "Durum Yok", 0xFF64748B),
    PENDING("PENDING", "Bekliyor", 0xFFD97706),
    APPROVED("APPROVED", "Onaylandı", 0xFF0F766E),
    PAID("PAID", "Ödendi", 0xFF15803D),
    REJECTED("REJECTED", "İptal / Ret", 0xFFDC2626),
    ARCHIVED("ARCHIVED", "Arşivlendi", 0xFF475569);

    companion object {
        fun fromKey(raw: String?): DocumentWorkflowStatus =
            entries.firstOrNull { it.key.equals(raw, ignoreCase = true) } ?: NONE
    }
}

data class MeetingActionItem(
    val task: String,
    val owner: String = "",
    val dueDate: String = ""
)

data class MeetingSpeakerSegment(
    val speaker: String,
    val timestamp: String = "",
    val statement: String
)

data class AiMeetingMinutesResult(
    val title: String,
    val summary: String,
    val attendees: List<String>,
    val decisions: List<String>,
    val actionItems: List<MeetingActionItem>,
    val nextMeetingDate: String = "",
    val speakerTranscript: List<MeetingSpeakerSegment> = emptyList(),
    val durationHint: String = ""
) {
    val hasContent: Boolean
        get() = summary.isNotBlank() || decisions.isNotEmpty() || actionItems.isNotEmpty() || speakerTranscript.isNotEmpty()
}

data class SavedMeetingRecord(
    val id: String = java.util.UUID.randomUUID().toString(),
    val title: String,
    val createdAt: Long = System.currentTimeMillis(),
    val audioFilePath: String? = null,
    val audioDisplayName: String = "",
    val result: AiMeetingMinutesResult,
    val completedActionIndices: Set<Int> = emptySet(),
    val linkedDocumentId: Long? = null
)

enum class PdfSplitMode(val key: String, val label: String) {
    PAGE_RANGE("PAGE_RANGE", "Sayfa Aralığı Çıkar"),
    EVERY_N_PAGES("EVERY_N_PAGES", "Eşit Parçalara Böl")
}

data class AiWarrantyGuideResult(
    val productName: String,
    val brandOrSeller: String = "",
    val purchaseDate: String = "",
    val warrantyDuration: String = "",
    val warrantyEndDate: String = "",
    val serialOrInvoiceNo: String = "",
    val returnRights: String = "",
    val serviceSteps: List<String> = emptyList(),
    val coverageExclusions: List<String> = emptyList(),
    val contactInfo: String = "",
    val recommendedAction: String = ""
)

enum class ToolCatalogCategory(val key: String, val label: String) {
    ALL("ALL", "Tümü"),
    AI("AI", "Yapay Zeka"),
    PDF("PDF", "PDF Araçları"),
    ARCHIVE("ARCHIVE", "Arşiv & Düzen"),
    EXPORT("EXPORT", "Dışa Aktar")
}

enum class PresentationSlideCount(val count: Int, val label: String) {
    SHORT_5(5, "5 Slayt"),
    STANDARD_8(8, "8 Slayt"),
    DETAILED_10(10, "10 Slayt")
}

data class PresentationSlide(
    val slideNumber: Int,
    val heading: String,
    val bulletPoints: List<String> = emptyList(),
    val visualSuggestion: String = "",
    val speakerNotes: String = ""
)

data class AiPresentationResult(
    val title: String,
    val subtitle: String = "",
    val targetAudience: String = "",
    val estimatedMinutes: Int = 5,
    val slides: List<PresentationSlide> = emptyList()
) {
    val hasContent: Boolean
        get() = slides.isNotEmpty()
}

enum class BatchQrSheetLayout(
    val columns: Int,
    val rows: Int,
    val label: String,
    val subtitle: String
) {
    SIX_PER_PAGE(2, 3, "2×3 (6 Büyük Etiket)", "Klasör sırtı ve büyük dosyalar için"),
    EIGHT_PER_PAGE(2, 4, "2×4 (8 Kompakt / A4)", "Poşet dosya ve raf etiketleri için");

    val perPage: Int get() = columns * rows
}

enum class QualityAuditSeverity(val key: String, val label: String) {
    PASS("PASS", "Net & Hazır"),
    WARN("WARN", "İyileştirilebilir"),
    FAIL("FAIL", "Müdahale Gerekli")
}

data class PageQualityMetrics(
    val pageId: Long,
    val pageNumber: Int,
    val widthPx: Int,
    val heightPx: Int,
    val sharpnessScore: Int,
    val brightnessScore: Int,
    val contrastScore: Int,
    val severity: QualityAuditSeverity,
    val issues: List<String> = emptyList()
)

data class DocumentQualityAuditResult(
    val documentId: Long,
    val documentTitle: String,
    val overallScore: Int,
    val severity: QualityAuditSeverity,
    val hasOcrText: Boolean,
    val hasWorkflowStatus: Boolean,
    val hasTagsOrReminder: Boolean,
    val pageMetrics: List<PageQualityMetrics> = emptyList(),
    val recommendations: List<String> = emptyList()
)

data class MultiDocBriefingHighlight(
    val documentTitle: String,
    val keyTakeaway: String
)

data class AiMultiDocBriefingResult(
    val title: String,
    val executiveSummary: String,
    val commonThemes: List<String> = emptyList(),
    val discrepanciesAndRisks: List<String> = emptyList(),
    val documentHighlights: List<MultiDocBriefingHighlight> = emptyList(),
    val actionPlan: List<String> = emptyList()
) {
    val hasContent: Boolean
        get() = executiveSummary.isNotBlank() || documentHighlights.isNotEmpty()
}

data class PortfolioPdfConfig(
    val title: String = "Belge Dosyası",
    val subtitle: String = "",
    val preparedFor: String = "",
    val projectCode: String = "",
    val executiveNote: String = "",
    val accentHex: String = "#0F766E",
    val includeCover: Boolean = true,
    val includeToc: Boolean = true,
    val includeSectionDividers: Boolean = false,
    val includePageNumbers: Boolean = true,
    val compression: PdfCompressionPreset = PdfCompressionPreset.BALANCED
)

enum class FormTemplateType(val key: String, val label: String) {
    AUTO("AUTO", "Otomatik Algıla"),
    ID_CARD("ID_CARD", "Kimlik / Ehliyet"),
    PASSPORT("PASSPORT", "Pasaport / Vize"),
    OFFICIAL_FORM("OFFICIAL_FORM", "Resmi Form / Başvuru")
}

data class ExtractedFormField(
    val label: String,
    val value: String
)

data class AiFormExtractResult(
    val documentType: String,
    val holderName: String = "",
    val identifierNumber: String = "",
    val issueDate: String = "",
    val expiryDate: String = "",
    val issuingAuthority: String = "",
    val fields: List<ExtractedFormField> = emptyList(),
    val summaryNote: String = ""
) {
    val hasContent: Boolean
        get() = holderName.isNotBlank() || identifierNumber.isNotBlank() || fields.isNotEmpty()
}

enum class PdfBatesPosition(val key: String, val label: String) {
    BOTTOM_CENTER("BOTTOM_CENTER", "Alt Orta"),
    BOTTOM_RIGHT("BOTTOM_RIGHT", "Alt Sağ"),
    TOP_RIGHT("TOP_RIGHT", "Üst Sağ")
}

enum class PdfStampPosition(val key: String, val label: String) {
    TOP_RIGHT("TOP_RIGHT", "Üst Sağ"),
    TOP_LEFT("TOP_LEFT", "Üst Sol"),
    BOTTOM_LEFT("BOTTOM_LEFT", "Alt Sol")
}

data class PdfWatermarkStampConfig(
    val watermarkText: String = "GİZLİDİR",
    val watermarkOpacity: Float = 0.25f,
    val watermarkColorArgb: Long = 0xFFB91C1C,
    val watermarkAngleDeg: Float = 36f,
    val repeatTiledWatermark: Boolean = false,
    val includeStampBadge: Boolean = true,
    val stampText: String = "ARŞİV KOPYASI",
    val includeDateInStamp: Boolean = true,
    val includeTimeInStamp: Boolean = false,
    val stampPosition: PdfStampPosition = PdfStampPosition.TOP_RIGHT,
    val includePageNumbers: Boolean = true,
    val batesPrefix: String = "",
    val pageNumPosition: PdfBatesPosition = PdfBatesPosition.BOTTOM_RIGHT
)

data class ScanWorkflowPreset(
    val id: String,
    val name: String,
    val subtitle: String = "",
    val captureMode: CaptureMode = CaptureMode.SINGLE,
    val defaultFilter: ScanFilter = ScanFilter.VIVID,
    val targetCategory: DocumentCategory = DocumentCategory.OTHER,
    val targetStatus: DocumentWorkflowStatus = DocumentWorkflowStatus.NONE,
    val targetFolderId: Long? = null,
    val autoTag: String = "",
    val accentColorArgb: Long = 0xFF0F766E,
    val isBuiltIn: Boolean = false
)

data class BilingualSection(
    val sectionIndex: Int,
    val sourceParagraph: String,
    val translatedParagraph: String,
    val note: String = ""
)

data class AiBilingualTranslateResult(
    val detectedSourceLanguage: String = "",
    val targetLanguageLabel: String = "",
    val documentTitle: String = "",
    val comparativeSummary: String = "",
    val keyPointsAndNuances: List<String> = emptyList(),
    val sections: List<BilingualSection> = emptyList()
) {
    val hasContent: Boolean
        get() = sections.isNotEmpty() || comparativeSummary.isNotBlank()
}

data class BilingualGlossaryTerm(
    val sourceTerm: String,
    val translatedTerm: String,
    val explanation: String,
    val category: String = ""
)

data class BilingualSentenceNote(
    val sectionIndex: Int,
    val sentenceFocus: String,
    val explanation: String
)

data class AiBilingualStudyResult(
    val glossary: List<BilingualGlossaryTerm> = emptyList(),
    val sentenceNotes: List<BilingualSentenceNote> = emptyList()
)

enum class PdfNormalizeOrientation(val key: String, val label: String) {
    PORTRAIT("PORTRAIT", "Dikey A4"),
    LANDSCAPE("LANDSCAPE", "Yatay A4"),
    AUTO_PER_PAGE("AUTO_PER_PAGE", "Sayfaya Göre Otomatik")
}

enum class PdfNormalizeFitMode(val key: String, val label: String) {
    FIT_WITH_MARGINS("FIT_WITH_MARGINS", "Orantılı Sığdır"),
    FILL_CROP("FILL_CROP", "Tam Doldur"),
    CENTER_NO_UPSCALE("CENTER_NO_UPSCALE", "Büyütmeden Ortala")
}

data class PdfNormalizedPageInfo(
    val pageNumber: Int,
    val widthPt: Float,
    val heightPt: Float,
    val detectedLabel: String
)

data class PdfNormalizeConfig(
    val orientation: PdfNormalizeOrientation = PdfNormalizeOrientation.PORTRAIT,
    val fitMode: PdfNormalizeFitMode = PdfNormalizeFitMode.FIT_WITH_MARGINS,
    val marginPt: Float = 18f,
    val autoRotateToMatch: Boolean = true,
    val includePageNumbers: Boolean = false
)

enum class AnomalySeverity(val key: String, val label: String, val colorArgb: Long) {
    HIGH("HIGH", "Yüksek Risk", 0xFFDC2626),
    MEDIUM("MEDIUM", "Dikkat", 0xFFD97706),
    LOW("LOW", "Bilgi", 0xFF0F766E);

    companion object {
        fun fromKey(raw: String?): AnomalySeverity =
            entries.firstOrNull { it.key.equals(raw, ignoreCase = true) } ?: MEDIUM
    }
}

enum class AnomalyCategory(val key: String, val label: String) {
    HIDDEN_FEE("HIDDEN_FEE", "Gizli Ücret / Komisyon"),
    MATH_ERROR("MATH_ERROR", "Matematik / KDV Hatası"),
    AUTO_RENEWAL("AUTO_RENEWAL", "Otomatik Yenileme / Cayma"),
    PRICE_SPIKE("PRICE_SPIKE", "Olağandışı Artış / Ek Bedel"),
    UNFAIR_TERM("UNFAIR_TERM", "Tek Taraflı Şart");

    companion object {
        fun fromKey(raw: String?): AnomalyCategory =
            entries.firstOrNull { it.key.equals(raw, ignoreCase = true) } ?: HIDDEN_FEE
    }
}

data class DocumentAnomalyFinding(
    val id: String,
    val title: String,
    val category: AnomalyCategory,
    val severity: AnomalySeverity,
    val amountOrImpact: String = "",
    val evidenceQuote: String = "",
    val explanation: String = "",
    val actionAdvice: String = ""
)

data class AiAnomalyScanResult(
    val documentTitle: String = "",
    val documentKind: String = "",
    val trustScore: Int = 100,
    val verdictSummary: String = "",
    val totalSuspiciousAmount: String = "",
    val findings: List<DocumentAnomalyFinding> = emptyList(),
    val verifiedCleanPoints: List<String> = emptyList()
) {
    val hasContent: Boolean
        get() = verdictSummary.isNotBlank() || findings.isNotEmpty() || verifiedCleanPoints.isNotEmpty()
}

enum class PdfNupGrid(
    val columnsPortrait: Int,
    val rowsPortrait: Int,
    val columnsLandscape: Int,
    val rowsLandscape: Int,
    val pagesPerSheet: Int,
    val label: String,
    val shortLabel: String,
    val subtitle: String
) {
    TWO_UP(1, 2, 2, 1, 2, "2'li Dizim (Sayfada 2)", "2'li", "Sözleşme, fatura ve sunum notları"),
    FOUR_UP(2, 2, 2, 2, 4, "4'lü Dizim (2×2 A4)", "4'lü", "Kompakt baskı ve arşiv özeti"),
    SIX_UP(2, 3, 3, 2, 6, "6'lı Dizim (2×3 / 3×2)", "6'lı", "Maksimum kağıt ve toner tasarrufu")
}

enum class PdfNupOrientation(val key: String, val label: String) {
    AUTO("AUTO", "Otomatik"),
    PORTRAIT("PORTRAIT", "Dikey A4"),
    LANDSCAPE("LANDSCAPE", "Yatay A4")
}

data class PdfNupConfig(
    val grid: PdfNupGrid = PdfNupGrid.TWO_UP,
    val orientation: PdfNupOrientation = PdfNupOrientation.AUTO,
    val drawCellBorders: Boolean = true,
    val drawCutGuides: Boolean = false,
    val includeCellPageNumbers: Boolean = true,
    val marginPt: Float = 16f,
    val cellGapPt: Float = 10f
)

enum class AiOpticalRestoreMode(val label: String, val progressText: String) {
    FINGERS_AND_CREASES("Parmak & Leke Sil (YZ)", "YZ parmak, gölge ve kırışıklıkları temizliyor…"),
    PERSPECTIVE_SKEW_GLARE("Perspektif, Eğik & Parlama (YZ)", "YZ eğik yazıyı, perspektifi ve ışık parlamasını düzeltiyor…")
}

data class PdfMetadataField(
    val key: String,
    val label: String,
    val value: String
)

data class PdfPrivacyPackageConfig(
    val stripInfoDict: Boolean = true,
    val stripXmpStream: Boolean = true,
    val stripAnnotations: Boolean = true,
    val flattenToCleanImages: Boolean = false,
    val applyPasswordLock: Boolean = false,
    val password: String = "",
    val allowPrint: Boolean = true,
    val allowCopy: Boolean = false
)

data class AiExpenseCategoryInsight(
    val categoryName: String,
    val totalAmountText: String,
    val sharePercent: Int = 0,
    val vatRateHint: String = "",
    val note: String = ""
)

data class AiSpendingAnomalyItem(
    val title: String,
    val amountText: String = "",
    val reason: String = "",
    val severity: String = "ORTA"
)

data class AiBudgetAnalysisResult(
    val summary: String = "",
    val totalSpendText: String = "",
    val totalVatText: String = "",
    val effectiveVatRateText: String = "",
    val monthlyAverageText: String = "",
    val projectedMonthSpendText: String = "",
    val budgetStatusLabel: String = "",
    val taxDeductionSummary: String = "",
    val potentialSavingsText: String = "",
    val categoryBreakdown: List<AiExpenseCategoryInsight> = emptyList(),
    val anomalies: List<AiSpendingAnomalyItem> = emptyList(),
    val alerts: List<String> = emptyList(),
    val savingsTips: List<String> = emptyList()
) {
    val hasContent: Boolean
        get() = summary.isNotBlank() || categoryBreakdown.isNotEmpty() || savingsTips.isNotEmpty() || anomalies.isNotEmpty()
}

enum class PdfBookletPrintOrder(val key: String, val label: String, val subtitle: String) {
    DUPLEX_INTERLEAVED("DUPLEX_INTERLEAVED", "Tam Kitapçık (Ön+Arka)", "Çift yönlü yazıcılar için yaprak sırası: Ön-1, Arka-1, Ön-2…"),
    FRONTS_THEN_BACKS("FRONTS_THEN_BACKS", "Önler → Arkalar", "Tek yönlü yazıcı için önce tüm ön yüzler, sonra arka yüzler"),
    TRIM_ONLY_SINGLE("TRIM_ONLY_SINGLE", "Sadece Kenar Kırp", "Sayfaları kitapçık yapmadan beyaz kenarlarından kırpıp A4'e oturt")
}

enum class PdfBookletBindingEdge(val key: String, val label: String) {
    LEFT_TO_RIGHT("LEFT_TO_RIGHT", "Soldan Ciltli (Standart)"),
    RIGHT_TO_LEFT("RIGHT_TO_LEFT", "Sağdan Ciltli")
}

data class PdfBookletTrimConfig(
    val autoTrimWhiteMargins: Boolean = true,
    val manualTrimPercent: Int = 0,
    val extraPadPercent: Int = 2,
    val printOrder: PdfBookletPrintOrder = PdfBookletPrintOrder.DUPLEX_INTERLEAVED,
    val bindingEdge: PdfBookletBindingEdge = PdfBookletBindingEdge.LEFT_TO_RIGHT,
    val drawFoldGuide: Boolean = true,
    val includePageNumbers: Boolean = true
)

data class AiOrganizeSuggestion(
    val documentId: Long,
    val originalTitle: String,
    val suggestedTitle: String,
    val suggestedCategory: DocumentCategory,
    val suggestedTags: List<String> = emptyList(),
    val suggestedFolderName: String = "",
    val reason: String = "",
    val isSelected: Boolean = true
)

enum class PdfFormElementType(val key: String, val label: String) {
    TEXT("TEXT", "Metin"),
    CHECKMARK("CHECKMARK", "Tik ✓"),
    CROSS("CROSS", "Çarpı ✗"),
    DATE("DATE", "Tarih"),
    STAMP("STAMP", "Damga")
}

enum class PdfFormInkColor(val key: String, val label: String, val colorArgb: Long) {
    NAVY("NAVY", "Lacivert", 0xFF1E3A8A),
    BLACK("BLACK", "Siyah", 0xFF111827),
    RED("RED", "Kırmızı", 0xFFB91C1C),
    GREEN("GREEN", "Yeşil", 0xFF15803D)
}

enum class PdfFormSizePreset(val key: String, val label: String, val textPt: Float, val symbolPt: Float) {
    SMALL("SMALL", "Küçük", 10.5f, 13f),
    MEDIUM("MEDIUM", "Orta", 13.5f, 18f),
    LARGE("LARGE", "Büyük", 17f, 24f)
}

enum class PdfFormStampPreset(val label: String) {
    APPROVED("ONAYLANDI"),
    PAID("ÖDENDİ"),
    RECEIVED("TESLİM ALINDI"),
    VERIFIED("KONTROL EDİLDİ"),
    CONFIDENTIAL("GİZLİDİR")
}

data class PdfFormAnnotation(
    val id: String,
    val pageIndex: Int,
    val type: PdfFormElementType,
    val xFraction: Float,
    val yFraction: Float,
    val text: String = "",
    val inkColor: PdfFormInkColor = PdfFormInkColor.NAVY,
    val sizePreset: PdfFormSizePreset = PdfFormSizePreset.MEDIUM
)

enum class AutoLockTimeout(val key: String, val label: String, val timeoutMs: Long) {
    IMMEDIATE("IMMEDIATE", "Hemen (arka planda)", 0L),
    THIRTY_SECONDS("THIRTY_SECONDS", "30 saniye sonra", 30_000L),
    ONE_MINUTE("ONE_MINUTE", "1 dakika sonra", 60_000L),
    FIVE_MINUTES("FIVE_MINUTES", "5 dakika sonra", 300_000L),
    FIFTEEN_MINUTES("FIFTEEN_MINUTES", "15 dakika sonra", 900_000L)
}

enum class PdfTargetSizePreset(val key: String, val label: String, val targetMb: Float) {
    NONE("NONE", "Serbest Kalite", 0f),
    UNDER_1_MB("UNDER_1_MB", "1 MB Altı", 1.0f),
    UNDER_2_MB("UNDER_2_MB", "2 MB Altı", 2.0f),
    UNDER_5_MB("UNDER_5_MB", "5 MB Altı", 5.0f),
    UNDER_10_MB("UNDER_10_MB", "10 MB Altı", 10.0f)
}

data class ArchiveCitation(
    val documentId: Long,
    val title: String,
    val categoryLabel: String = "",
    val excerpt: String = ""
)

data class ArchiveChatMessage(
    val id: String = java.util.UUID.randomUUID().toString(),
    val isUser: Boolean,
    val text: String,
    val citations: List<ArchiveCitation> = emptyList(),
    val isError: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

data class FormValidationIssue(
    val fieldLabel: String,
    val issue: String,
    val severity: String = "EKSIK", // KRITIK, EKSIK, KONTROL
    val suggestion: String = ""
)

data class AiFormValidationResult(
    val readinessScore: Int = 0,
    val statusLabel: String = "",
    val summary: String = "",
    val issues: List<FormValidationIssue> = emptyList(),
    val verifiedChecks: List<String> = emptyList()
) {
    val hasContent: Boolean
        get() = summary.isNotBlank() || issues.isNotEmpty() || verifiedChecks.isNotEmpty()
}

data class BatchSecureArchivePdfConfig(
    val archiveTitle: String = "Güvenli Belge Arşivi",
    val watermarkText: String = "GİZLİ",
    val watermarkOpacity: Float = 0.22f,
    val password: String = "",
    val allowPrinting: Boolean = true,
    val includeCoverAndIndex: Boolean = true
)

data class ArchiveFormWarning(
    val documentId: Long,
    val documentTitle: String,
    val severity: String = "EKSIK", // KRITIK, EKSIK, KONTROL
    val missingFields: List<String> = emptyList(),
    val summaryNote: String = "",
    val isAiVerified: Boolean = false
)

enum class ExternalShareMode(
    val key: String,
    val label: String,
    val description: String
) {
    ASK(
        key = "ASK",
        label = "Her Zaman Sor",
        description = "Paylaşılan dosya açıldığında kırp, doğrudan kaydet veya OCR seçeneklerini göster"
    ),
    CROP(
        key = "CROP",
        label = "Kırp & Düzenle",
        description = "Paylaşılan görseli kırpma ekranına, PDF'i doğrudan arşive aç"
    ),
    DIRECT_SAVE(
        key = "DIRECT_SAVE",
        label = "Doğrudan Kaydet",
        description = "Paylaşılan görsel veya PDF'i sessizce kaydedip belge detayını aç"
    )
}

enum class FilesSmartCollection(val key: String, val label: String) {
    ALL("ALL", "Tümü"),
    THIS_WEEK("THIS_WEEK", "Bu Hafta"),
    MISSING_OCR("MISSING_OCR", "OCR Bekleyen"),
    PENDING_REVIEW("PENDING_REVIEW", "Onay Bekleyen"),
    UPCOMING_DEADLINES("UPCOMING_DEADLINES", "Yaklaşan Tarih"),
    UNFILED("UNFILED", "Klasörsüz")
}

val FOLDER_COLOR_PALETTE: List<Pair<String, Long>> = listOf(
    "Zümrüt" to 0xFF0F766E,
    "Okyanus" to 0xFF0284C7,
    "İndigo" to 0xFF4F46E5,
    "Yakut" to 0xFFBE123C,
    "Kehribar" to 0xFFD97706,
    "Erguvan" to 0xFF7C3AED
)

data class SavedPdfExportProfile(
    val id: String,
    val name: String,
    val pageSize: PdfPageSize = PdfPageSize.A4,
    val compression: PdfCompressionPreset = PdfCompressionPreset.BALANCED,
    val customQualityPercent: Int = PdfCompressionPreset.BALANCED.jpegQuality,
    val grayscaleOptimization: Boolean = false,
    val targetSizeEnabled: Boolean = false,
    val targetMaxSizeMb: Float = 2.0f,
    val layoutMode: PdfPageLayoutMode = PdfPageLayoutMode.SINGLE,
    val includePageNumbers: Boolean = true,
    val pageNumberPosition: PageNumberPosition = PageNumberPosition.BOTTOM_CENTER,
    val pageNumberFormat: PageNumberFormat = PageNumberFormat.SLASH,
    val watermarkEnabled: Boolean = false,
    val watermarkText: String = "",
    val watermarkOpacity: Float = 0.22f,
    val watermarkStyle: WatermarkStyle = WatermarkStyle.DIAGONAL_TILED,
    val includeSearchableTextLayer: Boolean = false,
    val includeCoverPage: Boolean = false,
    val includeTableOfContents: Boolean = false,
    val batesEnabled: Boolean = false,
    val batesPrefix: String = "BELGE-",
    val filenameTemplate: PdfFilenameTemplate = PdfFilenameTemplate.TITLE_ONLY
) {
    fun toPdfExportOptions(base: PdfExportOptions = PdfExportOptions()): PdfExportOptions = base.copy(
        pageSize = pageSize,
        compression = compression,
        customQualityPercent = customQualityPercent,
        grayscaleOptimization = grayscaleOptimization,
        targetSizeEnabled = targetSizeEnabled,
        targetMaxSizeMb = targetMaxSizeMb,
        layoutMode = layoutMode,
        includePageNumbers = includePageNumbers,
        pageNumberPosition = pageNumberPosition,
        pageNumberFormat = pageNumberFormat,
        watermarkEnabled = watermarkEnabled,
        watermarkText = watermarkText,
        watermarkOpacity = watermarkOpacity,
        watermarkStyle = watermarkStyle,
        includeSearchableTextLayer = includeSearchableTextLayer,
        includeCoverPage = includeCoverPage,
        includeTableOfContents = includeTableOfContents,
        batesEnabled = batesEnabled,
        batesPrefix = batesPrefix,
        filenameTemplate = filenameTemplate
    )

    companion object {
        fun fromOptions(
            id: String,
            name: String,
            options: PdfExportOptions
        ): SavedPdfExportProfile = SavedPdfExportProfile(
            id = id,
            name = name.trim().ifBlank { "Özel Profil" }.take(36),
            pageSize = options.pageSize,
            compression = options.compression,
            customQualityPercent = options.customQualityPercent,
            grayscaleOptimization = options.grayscaleOptimization,
            targetSizeEnabled = options.targetSizeEnabled,
            targetMaxSizeMb = options.targetMaxSizeMb,
            layoutMode = options.layoutMode,
            includePageNumbers = options.includePageNumbers,
            pageNumberPosition = options.pageNumberPosition,
            pageNumberFormat = options.pageNumberFormat,
            watermarkEnabled = options.watermarkEnabled,
            watermarkText = options.watermarkText,
            watermarkOpacity = options.watermarkOpacity,
            watermarkStyle = options.watermarkStyle,
            includeSearchableTextLayer = options.includeSearchableTextLayer,
            includeCoverPage = options.includeCoverPage,
            includeTableOfContents = options.includeTableOfContents,
            batesEnabled = options.batesEnabled,
            batesPrefix = options.batesPrefix,
            filenameTemplate = options.filenameTemplate
        )
    }
}

private fun urlEncodeField(raw: String): String =
    java.net.URLEncoder.encode(raw, "UTF-8")

private fun urlDecodeField(encoded: String): String =
    runCatching { java.net.URLDecoder.decode(encoded, "UTF-8") }.getOrDefault(encoded)

fun encodeSavedPdfProfiles(profiles: List<SavedPdfExportProfile>): String {
    return profiles.joinToString("\n") { p ->
        listOf(
            urlEncodeField(p.id),
            urlEncodeField(p.name),
            p.pageSize.name,
            p.compression.name,
            p.customQualityPercent.toString(),
            p.grayscaleOptimization.toString(),
            p.targetSizeEnabled.toString(),
            p.targetMaxSizeMb.toString(),
            p.layoutMode.name,
            p.includePageNumbers.toString(),
            p.pageNumberPosition.name,
            p.pageNumberFormat.name,
            p.watermarkEnabled.toString(),
            urlEncodeField(p.watermarkText),
            p.watermarkOpacity.toString(),
            p.watermarkStyle.name,
            p.includeSearchableTextLayer.toString(),
            p.includeCoverPage.toString(),
            p.includeTableOfContents.toString(),
            p.batesEnabled.toString(),
            urlEncodeField(p.batesPrefix),
            p.filenameTemplate.name
        ).joinToString("|")
    }
}

fun decodeSavedPdfProfiles(raw: String?): List<SavedPdfExportProfile> {
    if (raw.isNullOrBlank()) return emptyList()
    return raw.lineSequence()
        .map { it.trim() }
        .filter { it.isNotEmpty() }
        .mapNotNull { line ->
            val parts = line.split("|")
            if (parts.size < 22) return@mapNotNull null
            val id = urlDecodeField(parts[0]).ifBlank { return@mapNotNull null }
            val name = urlDecodeField(parts[1]).ifBlank { return@mapNotNull null }
            SavedPdfExportProfile(
                id = id,
                name = name,
                pageSize = runCatching { PdfPageSize.valueOf(parts[2]) }.getOrDefault(PdfPageSize.A4),
                compression = runCatching { PdfCompressionPreset.valueOf(parts[3]) }.getOrDefault(PdfCompressionPreset.BALANCED),
                customQualityPercent = parts[4].toIntOrNull()?.coerceIn(30, 100) ?: 82,
                grayscaleOptimization = parts[5].toBooleanStrictOrNull() ?: false,
                targetSizeEnabled = parts[6].toBooleanStrictOrNull() ?: false,
                targetMaxSizeMb = parts[7].toFloatOrNull()?.coerceIn(0.3f, 25f) ?: 2.0f,
                layoutMode = runCatching { PdfPageLayoutMode.valueOf(parts[8]) }.getOrDefault(PdfPageLayoutMode.SINGLE),
                includePageNumbers = parts[9].toBooleanStrictOrNull() ?: true,
                pageNumberPosition = runCatching { PageNumberPosition.valueOf(parts[10]) }.getOrDefault(PageNumberPosition.BOTTOM_CENTER),
                pageNumberFormat = runCatching { PageNumberFormat.valueOf(parts[11]) }.getOrDefault(PageNumberFormat.SLASH),
                watermarkEnabled = parts[12].toBooleanStrictOrNull() ?: false,
                watermarkText = urlDecodeField(parts[13]),
                watermarkOpacity = parts[14].toFloatOrNull()?.coerceIn(0.05f, 0.8f) ?: 0.22f,
                watermarkStyle = runCatching { WatermarkStyle.valueOf(parts[15]) }.getOrDefault(WatermarkStyle.DIAGONAL_TILED),
                includeSearchableTextLayer = parts[16].toBooleanStrictOrNull() ?: false,
                includeCoverPage = parts[17].toBooleanStrictOrNull() ?: false,
                includeTableOfContents = parts[18].toBooleanStrictOrNull() ?: false,
                batesEnabled = parts[19].toBooleanStrictOrNull() ?: false,
                batesPrefix = urlDecodeField(parts[20]).ifBlank { "BELGE-" },
                filenameTemplate = runCatching { PdfFilenameTemplate.valueOf(parts[21]) }.getOrDefault(PdfFilenameTemplate.TITLE_ONLY)
            )
        }
        .toList()
}

fun renameSavedPdfProfile(
    profiles: List<SavedPdfExportProfile>,
    profileId: String,
    newName: String
): List<SavedPdfExportProfile> {
    val cleanName = newName.trim().take(36)
    if (cleanName.isBlank()) return profiles
    return profiles.map { profile ->
        if (profile.id == profileId) profile.copy(name = cleanName) else profile
    }
}

fun duplicateSavedPdfProfile(
    profiles: List<SavedPdfExportProfile>,
    profileId: String,
    newId: String,
    maxProfiles: Int = 12
): List<SavedPdfExportProfile> {
    val source = profiles.firstOrNull { it.id == profileId } ?: return profiles
    val existingNames = profiles.map { it.name.lowercase(java.util.Locale.forLanguageTag("tr-TR")) }.toSet()
    val baseName = source.name.trim().take(28).ifBlank { "Özel Profil" }
    var candidate = "$baseName (Kopya)"
    var counter = 2
    while (candidate.lowercase(java.util.Locale.forLanguageTag("tr-TR")) in existingNames && counter <= 20) {
        candidate = "$baseName (Kopya $counter)"
        counter++
    }
    val copy = source.copy(
        id = newId,
        name = candidate.take(36)
    )
    return (listOf(copy) + profiles).take(maxProfiles)
}

fun resolveEffectiveDefaultPdfProfile(
    profiles: List<SavedPdfExportProfile>,
    defaultProfileId: String
): SavedPdfExportProfile? {
    if (defaultProfileId.isBlank()) return null
    return profiles.firstOrNull { it.id == defaultProfileId }
}

fun buildInitialPdfExportOptions(
    defaultPageSize: PdfPageSize,
    defaultCompression: PdfCompressionPreset,
    defaultIncludePageNumbers: Boolean,
    documentWatermarkText: String,
    savedProfiles: List<SavedPdfExportProfile>,
    defaultProfileId: String
): PdfExportOptions {
    val cleanDocWatermark = documentWatermarkText.trim()
    val fallbackBase = PdfExportOptions(
        pageSize = defaultPageSize,
        compression = defaultCompression,
        customQualityPercent = defaultCompression.jpegQuality,
        includePageNumbers = defaultIncludePageNumbers,
        watermarkEnabled = cleanDocWatermark.isNotEmpty(),
        watermarkText = cleanDocWatermark
    )
    val defaultProfile = resolveEffectiveDefaultPdfProfile(savedProfiles, defaultProfileId)
        ?: return fallbackBase
    val profileOptions = defaultProfile.toPdfExportOptions(fallbackBase)
    return if (!profileOptions.watermarkEnabled && cleanDocWatermark.isNotEmpty()) {
        profileOptions.copy(
            watermarkEnabled = true,
            watermarkText = cleanDocWatermark
        )
    } else {
        profileOptions
    }
}





