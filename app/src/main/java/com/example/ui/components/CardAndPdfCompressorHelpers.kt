package com.example.ui.components

import com.example.scanner.AiBusinessCardData
import com.example.scanner.PdfBatesPosition
import com.example.scanner.PdfCompressLevel
import com.example.scanner.PdfStampPosition
import com.example.scanner.PdfTargetSizePreset
import com.example.scanner.PdfWatermarkStampConfig
import java.util.Locale
import kotlin.math.roundToInt

private val SIMPLE_EMAIL_REGEX = Regex("^[^\\s@]+@[^\\s@.]+(?:\\.[^\\s@.]+)+$")
private const val BYTES_PER_MB = 1024.0 * 1024.0

/**
 * Validates extracted or edited business card fields and returns concise Turkish warnings.
 */
fun validateBusinessCardDraft(draft: AiBusinessCardData): List<String> {
    val warnings = mutableListOf<String>()
    val fullName = draft.fullName.trim()
    val company = draft.company.trim()
    val phone = draft.phone.trim()
    val secondaryPhone = draft.secondaryPhone.trim()
    val email = draft.email.trim()

    if (fullName.isBlank() && company.isBlank()) {
        warnings.add("Ad Soyad veya şirket bilgisi eksik.")
    }
    if (phone.isBlank() && secondaryPhone.isBlank() && email.isBlank()) {
        warnings.add("En az bir iletişim bilgisi (telefon veya e-posta) ekleyin.")
    }
    if (phone.isNotBlank() && phone.count { it.isDigit() } < 7) {
        warnings.add("Telefon numarası eksik görünüyor (en az 7 rakam girin).")
    }
    if (secondaryPhone.isNotBlank() && secondaryPhone.count { it.isDigit() } < 7) {
        warnings.add("İkinci telefon numarası eksik görünüyor (en az 7 rakam girin).")
    }
    if (email.isNotBlank() && !SIMPLE_EMAIL_REGEX.matches(email)) {
        warnings.add("E-posta adresi geçerli görünmüyor.")
    }
    return warnings
}

/**
 * Formats non-empty business card fields into a clean multiline Turkish text block for clipboard copy.
 */
fun formatBusinessCardForCopy(draft: AiBusinessCardData): String {
    if (!draft.hasAnyContent) return ""
    return buildList {
        draft.fullName.trim().takeIf { it.isNotEmpty() }?.let { add("Ad Soyad: $it") }
        draft.jobTitle.trim().takeIf { it.isNotEmpty() }?.let { add("Ünvan: $it") }
        draft.company.trim().takeIf { it.isNotEmpty() }?.let { add("Şirket: $it") }
        draft.phone.trim().takeIf { it.isNotEmpty() }?.let { add("Telefon: $it") }
        draft.secondaryPhone.trim().takeIf { it.isNotEmpty() }?.let { add("İkinci Telefon: $it") }
        draft.email.trim().takeIf { it.isNotEmpty() }?.let { add("E-posta: $it") }
        draft.website.trim().takeIf { it.isNotEmpty() }?.let { add("Web: $it") }
        draft.address.trim().takeIf { it.isNotEmpty() }?.let { add("Adres: $it") }
    }.joinToString("\n")
}

data class PdfCompressionStats(
    val originalBytes: Long,
    val compressedBytes: Long,
    val savedBytes: Long,
    val savedPercent: Int,
    val didShrink: Boolean,
    val targetBytes: Long,
    val metTarget: Boolean?,
    val statusBadge: String
)

/**
 * Computes savings percentage, shrink status, and target compliance for PDF compression results.
 */
fun computePdfCompressionStats(
    originalBytes: Long,
    compressedBytes: Long,
    targetPreset: PdfTargetSizePreset,
    customTargetMb: Float,
    overrideTargetBytes: Long? = null
): PdfCompressionStats {
    val safeOriginal = originalBytes.coerceAtLeast(0L)
    val safeCompressed = compressedBytes.coerceAtLeast(0L)
    val savedBytes = (safeOriginal - safeCompressed).coerceAtLeast(0L)
    val didShrink = safeOriginal > 0L && safeCompressed < safeOriginal
    val savedPercent = if (didShrink) {
        ((savedBytes.toDouble() / safeOriginal.toDouble()) * 100.0).roundToInt()
    } else {
        0
    }
    val targetBytes = when {
        overrideTargetBytes != null && overrideTargetBytes > 0L -> overrideTargetBytes
        targetPreset == PdfTargetSizePreset.NONE -> 0L
        else -> {
            val mb = if (customTargetMb > 0f) customTargetMb else targetPreset.targetMb
            (mb * BYTES_PER_MB).toLong().coerceAtLeast(0L)
        }
    }
    val metTarget = if (targetBytes > 0L) safeCompressed <= targetBytes else null
    val statusBadge = when {
        savedPercent > 0 -> "-%$savedPercent küçüldü"
        didShrink -> "<%1 küçüldü"
        safeCompressed == safeOriginal -> "Boyut değişmedi"
        else -> "Boyut küçülmedi"
    }
    return PdfCompressionStats(
        originalBytes = safeOriginal,
        compressedBytes = safeCompressed,
        savedBytes = savedBytes,
        savedPercent = savedPercent,
        didShrink = didShrink,
        targetBytes = targetBytes,
        metTarget = metTarget,
        statusBadge = statusBadge
    )
}

/**
 * Recommends a practical Turkish compression tip based on file size, preset, and grayscale option.
 */
fun recommendPdfCompressionTip(
    originalBytes: Long,
    targetPreset: PdfTargetSizePreset,
    customTargetMb: Float,
    grayscale: Boolean
): String {
    val originalMb = originalBytes.coerceAtLeast(0L) / BYTES_PER_MB
    val targetMb = when {
        targetPreset == PdfTargetSizePreset.NONE -> 0.0
        customTargetMb > 0f -> customTargetMb.toDouble()
        else -> targetPreset.targetMb.toDouble()
    }
    return when {
        targetMb > 0.0 && originalMb <= targetMb ->
            "Dosya zaten ${formatPdfBytes(targetBytesFromMb(targetMb))} hedefinin altında; okunabilirlik için Serbest Kalite seçebilirsiniz."
        targetMb in 0.1..1.5 ->
            if (!grayscale) "Sıkı portal limiti için Gri Tonlama açmak metin netliğini korurken ek alan kazandırır."
            else "Sıkı portal limiti seçili; hedefe ulaşmak için görsel ağırlıklı sayfalarda çözünürlük otomatik düşürülür."
        targetMb in 1.5..5.5 ->
            if (!grayscale) "E-posta ve resmi başvurular için dengeli bir hedef. Renkli belge değilse Gri Tonlama ek tasarruf sağlar."
            else "E-posta ve portal yüklemeleri için dengeli ve güvenli bir profil aktif."
        originalMb >= 10.0 && targetPreset == PdfTargetSizePreset.NONE ->
            "Dosya 10 MB üzerinde; e-posta veya portal yüklemeleri için 5 MB Altı ya da 10 MB Altı hedefini seçmeniz önerilir."
        originalMb >= 5.0 && targetPreset == PdfTargetSizePreset.NONE ->
            "Hızlı paylaşım için 2 MB Altı veya 5 MB Altı hedefi ve %60-70 kalite dengeli sonuç verir."
        !grayscale && originalMb >= 2.0 ->
            "Tarama metin belgelerinde Gri Tonlama açmak dosya boyutunu belirgin şekilde düşürür."
        else ->
            "Metin okunabilirliğini korumak için %65-80 arası kalite genellikle en iyi dengeyi sunar."
    }
}

private fun targetBytesFromMb(mb: Double): Long = (mb * BYTES_PER_MB).toLong().coerceAtLeast(0L)

fun formatPdfBytes(bytes: Long): String {
    val safe = bytes.coerceAtLeast(0L)
    if (safe < 1024L) return "$safe B"
    val kb = safe / 1024.0
    if (kb < 1024.0) return String.format(Locale.US, "%.1f KB", kb)
    val mb = kb / 1024.0
    return String.format(Locale.US, "%.1f MB", mb)
}

/**
 * Formats a concise Turkish compression report suitable for copying or sharing.
 */
fun formatPdfCompressionSummary(
    displayName: String,
    pageCount: Int,
    originalBytes: Long,
    compressedBytes: Long,
    targetPreset: PdfTargetSizePreset,
    customTargetMb: Float,
    appliedQuality: Int,
    overrideTargetBytes: Long? = null
): String {
    val stats = computePdfCompressionStats(
        originalBytes = originalBytes,
        compressedBytes = compressedBytes,
        targetPreset = targetPreset,
        customTargetMb = customTargetMb,
        overrideTargetBytes = overrideTargetBytes
    )
    val safeName = displayName.trim().ifBlank { "PDF Belgesi" }
    return buildString {
        appendLine("PDF Sıkıştırma Özeti — $safeName")
        appendLine("Sayfa sayısı: $pageCount")
        appendLine("Önce: ${formatPdfBytes(stats.originalBytes)}")
        appendLine("Sonra: ${formatPdfBytes(stats.compressedBytes)}")
        if (stats.didShrink) {
            appendLine("Kazanılan alan: ${formatPdfBytes(stats.savedBytes)} (%${stats.savedPercent})")
        } else {
            appendLine("Durum: ${stats.statusBadge}")
        }
        if (stats.targetBytes > 0L) {
            val targetStatus = if (stats.metTarget == true) "Hedef tutturuldu" else "Hedefin üzerinde kaldı"
            appendLine("Hedef limit (${formatPdfBytes(stats.targetBytes)}): $targetStatus")
        }
        if (appliedQuality > 0) {
            append("Uygulanan kalite: %$appliedQuality")
        }
    }.trim()
}

data class PdfCompressionEstimate(
    val estimatedBytes: Long,
    val estimatedSavingsPercent: Int,
    val label: String
)

/**
 * Estimates compressed PDF size live before running compression so users see expected savings
 * as they adjust quality, compression level, grayscale, or target size limit.
 */
fun estimateCompressedPdfSize(
    originalBytes: Long,
    level: PdfCompressLevel,
    customJpegQuality: Int,
    targetPreset: PdfTargetSizePreset,
    customTargetMb: Float,
    grayscale: Boolean
): PdfCompressionEstimate {
    val safeOriginal = originalBytes.coerceAtLeast(0L)
    if (safeOriginal == 0L) {
        return PdfCompressionEstimate(0L, 0, "Tahmini: —")
    }

    val qualityFactor = ((customJpegQuality.coerceIn(25, 90) - 20f) / 70f).coerceIn(0.15f, 1.0f)
    val levelMultiplier = when (level) {
        PdfCompressLevel.LIGHT -> 0.72
        PdfCompressLevel.BALANCED -> 0.50
        PdfCompressLevel.STRONG -> 0.34
    }
    var ratio = (levelMultiplier * (0.62 + 0.38 * qualityFactor)).coerceIn(0.16, 0.92)
    if (grayscale) {
        ratio *= 0.80
    }

    var estimatedBytes = (safeOriginal * ratio).toLong().coerceAtLeast(16_384L).coerceAtMost(safeOriginal)

    if (targetPreset != PdfTargetSizePreset.NONE) {
        val targetMb = if (customTargetMb > 0f) customTargetMb else targetPreset.targetMb
        val targetBytes = (targetMb.toDouble() * BYTES_PER_MB).toLong().coerceAtLeast(32_768L)
        if (targetBytes < estimatedBytes) {
            estimatedBytes = (targetBytes * 0.90).toLong().coerceAtLeast(16_384L)
        }
    }

    val savedPct = (((safeOriginal - estimatedBytes).toDouble() / safeOriginal.toDouble()) * 100.0)
        .roundToInt()
        .coerceIn(0, 95)

    val label = if (savedPct > 0) {
        "Tahmini: ~${formatPdfBytes(estimatedBytes)} (-%$savedPct)"
    } else {
        "Tahmini: ~${formatPdfBytes(estimatedBytes)}"
    }
    return PdfCompressionEstimate(
        estimatedBytes = estimatedBytes,
        estimatedSavingsPercent = savedPct,
        label = label
    )
}

data class PdfCompressionUseCasePreset(
    val id: String,
    val label: String,
    val targetPreset: PdfTargetSizePreset,
    val customTargetMb: Float,
    val level: PdfCompressLevel,
    val jpegQuality: Int,
    val grayscale: Boolean
)

fun buildPdfCompressionUseCasePresets(): List<PdfCompressionUseCasePreset> = listOf(
    PdfCompressionUseCasePreset(
        id = "edevlet",
        label = "E-Devlet (<2 MB)",
        targetPreset = PdfTargetSizePreset.UNDER_2_MB,
        customTargetMb = 2.0f,
        level = PdfCompressLevel.STRONG,
        jpegQuality = 55,
        grayscale = true
    ),
    PdfCompressionUseCasePreset(
        id = "whatsapp",
        label = "Hızlı Paylaş (<5 MB)",
        targetPreset = PdfTargetSizePreset.UNDER_5_MB,
        customTargetMb = 5.0f,
        level = PdfCompressLevel.BALANCED,
        jpegQuality = 65,
        grayscale = false
    ),
    PdfCompressionUseCasePreset(
        id = "crisp",
        label = "Net Kalite (%78)",
        targetPreset = PdfTargetSizePreset.NONE,
        customTargetMb = 0f,
        level = PdfCompressLevel.LIGHT,
        jpegQuality = 78,
        grayscale = false
    ),
    PdfCompressionUseCasePreset(
        id = "gray_archive",
        label = "Gri Ton Arşiv",
        targetPreset = PdfTargetSizePreset.NONE,
        customTargetMb = 0f,
        level = PdfCompressLevel.BALANCED,
        jpegQuality = 60,
        grayscale = true
    )
)

data class PdfWatermarkPresetBundle(
    val id: String,
    val label: String,
    val subtitle: String,
    val config: PdfWatermarkStampConfig
)

fun buildWatermarkPresetBundles(): List<PdfWatermarkPresetBundle> = listOf(
    PdfWatermarkPresetBundle(
        id = "confidential",
        label = "Resmi Gizli",
        subtitle = "Diyagonal gizli filigran + tarih kaşesi",
        config = PdfWatermarkStampConfig(
            watermarkText = "GİZLİDİR • {TARIH}",
            watermarkOpacity = 0.28f,
            watermarkColorArgb = 0xFFB91C1C,
            watermarkAngleDeg = 36f,
            repeatTiledWatermark = false,
            includeStampBadge = true,
            stampText = "GİZLİ EVRAK",
            includeDateInStamp = true,
            includeTimeInStamp = false,
            stampPosition = PdfStampPosition.TOP_RIGHT,
            includePageNumbers = true,
            batesPrefix = "",
            pageNumPosition = PdfBatesPosition.BOTTOM_RIGHT
        )
    ),
    PdfWatermarkPresetBundle(
        id = "approved",
        label = "Onay & Tarih",
        subtitle = "Yeşil onay kaşesi, saat damgalı",
        config = PdfWatermarkStampConfig(
            watermarkText = "ONAYLANDI",
            watermarkOpacity = 0.20f,
            watermarkColorArgb = 0xFF0F766E,
            watermarkAngleDeg = 28f,
            repeatTiledWatermark = false,
            includeStampBadge = true,
            stampText = "ONAYLANDI",
            includeDateInStamp = true,
            includeTimeInStamp = true,
            stampPosition = PdfStampPosition.TOP_RIGHT,
            includePageNumbers = true,
            batesPrefix = "",
            pageNumPosition = PdfBatesPosition.BOTTOM_CENTER
        )
    ),
    PdfWatermarkPresetBundle(
        id = "draft_tiled",
        label = "Taslak Döşeme",
        subtitle = "Tüm sayfaya tekrarlı taslak koruması",
        config = PdfWatermarkStampConfig(
            watermarkText = "TASLAK KOPYA",
            watermarkOpacity = 0.22f,
            watermarkColorArgb = 0xFF334155,
            watermarkAngleDeg = 32f,
            repeatTiledWatermark = true,
            includeStampBadge = false,
            stampText = "TASLAK",
            includeDateInStamp = false,
            includeTimeInStamp = false,
            stampPosition = PdfStampPosition.TOP_LEFT,
            includePageNumbers = true,
            batesPrefix = "",
            pageNumPosition = PdfBatesPosition.BOTTOM_RIGHT
        )
    ),
    PdfWatermarkPresetBundle(
        id = "bates_legal",
        label = "Bates Hukuk",
        subtitle = "Arşiv kopyası + hukuk seri numarası",
        config = PdfWatermarkStampConfig(
            watermarkText = "ASLI GİBİDİR",
            watermarkOpacity = 0.18f,
            watermarkColorArgb = 0xFF1D4ED8,
            watermarkAngleDeg = 35f,
            repeatTiledWatermark = false,
            includeStampBadge = true,
            stampText = "ARŞİV KOPYASI",
            includeDateInStamp = true,
            includeTimeInStamp = false,
            stampPosition = PdfStampPosition.TOP_RIGHT,
            includePageNumbers = true,
            batesPrefix = "HUKUK",
            pageNumPosition = PdfBatesPosition.BOTTOM_RIGHT
        )
    )
)

fun formatWatermarkConfigSummary(config: PdfWatermarkStampConfig, pageCount: Int): String {
    return buildString {
        appendLine("PDF Filigran & Kaşe Ayarları ($pageCount sayfa)")
        if (config.watermarkText.isNotBlank()) {
            val pattern = if (config.repeatTiledWatermark) "Döşeme" else "${config.watermarkAngleDeg.toInt()}°"
            appendLine("Filigran: ${config.watermarkText} (%${(config.watermarkOpacity * 100).toInt()}, $pattern)")
        } else {
            appendLine("Filigran: Yok")
        }
        if (config.includeStampBadge && config.stampText.isNotBlank()) {
            val dateNote = if (config.includeDateInStamp) " + Tarih" else ""
            appendLine("Kaşe: ${config.stampText} (${config.stampPosition.label}$dateNote)")
        }
        if (config.includePageNumbers) {
            val prefixNote = if (config.batesPrefix.isNotBlank()) "Bates: ${config.batesPrefix}" else "Sayfa Numarası"
            append("$prefixNote • ${config.pageNumPosition.label}")
        }
    }.trim()
}

data class PdfSecurityPreset(
    val id: String,
    val label: String,
    val description: String,
    val allowPrint: Boolean,
    val allowCopy: Boolean
)

fun buildPdfSecurityPresets(): List<PdfSecurityPreset> = listOf(
    PdfSecurityPreset(
        id = "read_only",
        label = "Salt Okunur",
        description = "Yazdırma ve kopyalama kapalı",
        allowPrint = false,
        allowCopy = false
    ),
    PdfSecurityPreset(
        id = "print_only",
        label = "Yazdırılabilir",
        description = "Yazdırma açık, metin kopyalama kapalı",
        allowPrint = true,
        allowCopy = false
    ),
    PdfSecurityPreset(
        id = "password_only",
        label = "Sadece Parola",
        description = "Açılış parolası var, yazdırma ve kopyalama açık",
        allowPrint = true,
        allowCopy = true
    )
)

data class PasswordStrengthSummary(
    val label: String,
    val score: Float
)

fun evaluatePdfPasswordStrength(password: String): PasswordStrengthSummary {
    val trimmed = password.trim()
    if (trimmed.isEmpty()) return PasswordStrengthSummary("Parola girin", 0f)
    var points = 0
    if (trimmed.length >= 6) points++
    if (trimmed.length >= 10) points++
    if (trimmed.any { it.isDigit() } && trimmed.any { it.isLetter() }) points++
    if (trimmed.any { !it.isLetterOrDigit() }) points++
    return when {
        trimmed.length < 4 -> PasswordStrengthSummary("Çok Kısa (en az 4 karakter)", 0.2f)
        points <= 1 -> PasswordStrengthSummary("Zayıf", 0.35f)
        points == 2 -> PasswordStrengthSummary("Orta", 0.65f)
        else -> PasswordStrengthSummary("Güçlü", 1.0f)
    }
}

