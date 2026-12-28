package com.example.ui.components

import com.example.scanner.ScanFilter
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * User-defined enhancement preset combining filter mode, tone sliders, and shadow cleanup.
 */
data class CustomEnhancePreset(
    val id: String,
    val name: String,
    val filter: ScanFilter,
    val brightness: Float = 0f,
    val contrast: Float = 1f,
    val shadowCleanEnabled: Boolean = false,
    val shadowStrength: Float = 1f,
    val thresholdBias: Float = 0f
)

private const val MAX_CUSTOM_ENHANCE_PRESETS = 12
private const val PRESET_RECORD_SEP = "\u001E"
private const val PRESET_FIELD_SEP = "\u001F"

fun normalizeEnhancePresetName(raw: String): String {
    return raw.trim().replace(Regex("\\s+"), " ").take(24)
}

fun upsertCustomEnhancePreset(
    existing: List<CustomEnhancePreset>,
    name: String,
    filter: ScanFilter,
    brightness: Float,
    contrast: Float,
    shadowCleanEnabled: Boolean,
    shadowStrength: Float = 1f,
    thresholdBias: Float = 0f,
    idProvider: () -> String = { "ep_${System.nanoTime()}" }
): List<CustomEnhancePreset> {
    val cleanName = normalizeEnhancePresetName(name)
    if (cleanName.isEmpty()) return existing
    val clampedBrightness = brightness.coerceIn(-0.35f, 0.35f)
    val clampedContrast = contrast.coerceIn(0.65f, 1.55f)
    val clampedShadowStrength = shadowStrength.coerceIn(0.25f, 1f)
    val clampedThresholdBias = thresholdBias.coerceIn(-0.25f, 0.25f)
    val foldedName = normalizeTurkishSearch(cleanName)
    val matchedExisting = existing.firstOrNull { normalizeTurkishSearch(it.name) == foldedName }
    val updatedPreset = CustomEnhancePreset(
        id = matchedExisting?.id ?: idProvider(),
        name = cleanName,
        filter = filter,
        brightness = clampedBrightness,
        contrast = clampedContrast,
        shadowCleanEnabled = shadowCleanEnabled,
        shadowStrength = clampedShadowStrength,
        thresholdBias = clampedThresholdBias
    )
    return buildList {
        add(updatedPreset)
        existing.forEach { preset ->
            if (preset.id != updatedPreset.id && size < MAX_CUSTOM_ENHANCE_PRESETS) {
                add(preset)
            }
        }
    }
}

fun removeCustomEnhancePreset(
    existing: List<CustomEnhancePreset>,
    id: String
): List<CustomEnhancePreset> = existing.filterNot { it.id == id }

fun findMatchingCustomEnhancePreset(
    presets: List<CustomEnhancePreset>,
    filter: ScanFilter,
    brightness: Float,
    contrast: Float,
    shadowCleanEnabled: Boolean,
    shadowStrength: Float = 1f,
    thresholdBias: Float = 0f
): CustomEnhancePreset? {
    return presets.firstOrNull { preset ->
        preset.filter == filter &&
            preset.shadowCleanEnabled == shadowCleanEnabled &&
            abs(preset.brightness - brightness) < 0.015f &&
            abs(preset.contrast - contrast) < 0.02f &&
            abs(preset.shadowStrength - shadowStrength) < 0.05f &&
            abs(preset.thresholdBias - thresholdBias) < 0.02f
    }
}

fun formatEnhancePresetSummary(
    filter: ScanFilter,
    brightness: Float,
    contrast: Float,
    shadowCleanEnabled: Boolean,
    shadowStrength: Float = 1f,
    thresholdBias: Float = 0f
): String {
    return buildList {
        add(filter.shortLabel)
        val brightPct = (brightness * 100f).roundToInt()
        if (brightPct != 0) {
            add(if (brightPct > 0) "+%$brightPct" else "-%${-brightPct}")
        }
        if (abs(contrast - 1f) >= 0.02f) {
            add(String.format(Locale.US, "%.2f×", contrast))
        }
        if (abs(thresholdBias) >= 0.02f) {
            val biasPct = (thresholdBias * 100f).roundToInt()
            add("Eşik ${if (biasPct > 0) "+$biasPct" else "$biasPct"}")
        }
        if (shadowCleanEnabled) {
            val strengthPct = (shadowStrength.coerceIn(0.25f, 1f) * 100f).roundToInt()
            add(if (strengthPct < 98) "Gölge %$strengthPct" else "Gölge")
        }
    }.joinToString(" • ")
}

private fun sanitizePresetField(value: String): String =
    value.replace(PRESET_RECORD_SEP, " ").replace(PRESET_FIELD_SEP, " ").trim()

/**
 * Pure-Kotlin serializer safe for both Android runtime and JVM unit tests.
 */
fun encodeCustomEnhancePresets(presets: List<CustomEnhancePreset>): String {
    if (presets.isEmpty()) return ""
    return presets.joinToString(PRESET_RECORD_SEP) { preset ->
        listOf(
            sanitizePresetField(preset.id),
            sanitizePresetField(preset.name),
            preset.filter.name,
            String.format(Locale.US, "%.3f", preset.brightness.coerceIn(-0.35f, 0.35f)),
            String.format(Locale.US, "%.3f", preset.contrast.coerceIn(0.65f, 1.55f)),
            if (preset.shadowCleanEnabled) "1" else "0",
            String.format(Locale.US, "%.2f", preset.shadowStrength.coerceIn(0.25f, 1f)),
            String.format(Locale.US, "%.3f", preset.thresholdBias.coerceIn(-0.25f, 0.25f))
        ).joinToString(PRESET_FIELD_SEP)
    }
}

fun decodeCustomEnhancePresets(raw: String?): List<CustomEnhancePreset> {
    if (raw.isNullOrBlank()) return emptyList()
    return raw.split(PRESET_RECORD_SEP).mapNotNull { record ->
        val parts = record.split(PRESET_FIELD_SEP)
        if (parts.size < 6) return@mapNotNull null
        val id = parts[0].trim()
        val name = normalizeEnhancePresetName(parts[1])
        val filter = ScanFilter.entries.firstOrNull { it.name == parts[2].trim() } ?: return@mapNotNull null
        val brightness = parts[3].trim().toFloatOrNull()?.coerceIn(-0.35f, 0.35f) ?: 0f
        val contrast = parts[4].trim().toFloatOrNull()?.coerceIn(0.65f, 1.55f) ?: 1f
        val shadow = parts[5].trim() == "1"
        val shadowStrength = parts.getOrNull(6)?.trim()?.toFloatOrNull()?.coerceIn(0.25f, 1f) ?: 1f
        val thresholdBias = parts.getOrNull(7)?.trim()?.toFloatOrNull()?.coerceIn(-0.25f, 0.25f) ?: 0f
        if (id.isEmpty() || name.isEmpty()) return@mapNotNull null
        CustomEnhancePreset(
            id = id,
            name = name,
            filter = filter,
            brightness = brightness,
            contrast = contrast,
            shadowCleanEnabled = shadow,
            shadowStrength = shadowStrength,
            thresholdBias = thresholdBias
        )
    }.take(MAX_CUSTOM_ENHANCE_PRESETS)
}

fun clampSplitCompareRatio(
    fraction: Float,
    minRatio: Float = 0.08f,
    maxRatio: Float = 0.92f
): Float {
    val safeMin = minRatio.coerceIn(0f, 0.45f)
    val safeMax = maxRatio.coerceIn(safeMin + 0.05f, 1f)
    return if (!fraction.isFinite()) 0.5f else fraction.coerceIn(safeMin, safeMax)
}

fun supportsThresholdTuning(filter: ScanFilter): Boolean = when (filter) {
    ScanFilter.BW_MAGIC_COLOR,
    ScanFilter.GRAY_THRESHOLD,
    ScanFilter.GRAY,
    ScanFilter.BW,
    ScanFilter.BW_HIGH_CONTRAST,
    ScanFilter.LOW_LIGHT_ADAPTIVE -> true
    else -> false
}

fun supportsShadowStrengthTuning(filter: ScanFilter, cleanShadows: Boolean): Boolean =
    cleanShadows || when (filter) {
        ScanFilter.MAGIC_COLOR,
        ScanFilter.BW_MAGIC_COLOR,
        ScanFilter.GRAY_THRESHOLD,
        ScanFilter.LOW_LIGHT_ADAPTIVE,
        ScanFilter.NIGHT_ENHANCE -> true
        else -> false
    }

fun filterPresetDescription(filter: ScanFilter): String = when (filter) {
    ScanFilter.MAGIC_COLOR -> "Renkli metni ve mührü korurken kağıdı beyazlaştırıp gölgeleri açar"
    ScanFilter.BW_MAGIC_COLOR -> "Kağıdı tertemiz beyaza çeker, harf kenarlarını yumuşatılmış koyu siyah yapar"
    ScanFilter.AUTO -> "Günlük belge çekimleri için dengeli otomatik renk ve netlik ayarı"
    ScanFilter.VIVID -> "Yazı ve çizgileri belirginleştiren canlı belge kontrastı"
    ScanFilter.GRAY_THRESHOLD -> "Yerel zemin eşiklemeyle lekeleri siler, gri tonlu mürekkebi okunaklı tutar"
    ScanFilter.GRAY -> "Klasik dengeli gri tonlama ve metin netleştirme"
    ScanFilter.BW -> "Basit ve hızlı yüksek kontrastlı siyah-beyaz çıktı"
    ScanFilter.BW_HIGH_CONTRAST -> "Soluk yazıları veya fotokopileri keskin siyah-beyaz yapan mod"
    ScanFilter.LOW_LIGHT_ADAPTIVE -> "Loş ortamda yerel adaptif eşik ile okunabilirliği kurtaran S/B mod"
    ScanFilter.NIGHT_ENHANCE -> "Karanlık çekimlerde renkleri ve metni koruyarak aydınlatır"
    ScanFilter.BRIGHTEN -> "Belgenin genel pozlamasını ve kağıt parlaklığını artırır"
    ScanFilter.ORIGINAL -> "Renk veya eşik işlemi olmadan kırpılmış ham görünümü korur"
}

data class DocumentImageMetrics(
    val meanLuma: Float,
    val lumaStdDev: Float,
    val shadowGradient: Float,
    val colorfulRatio: Float
)

data class FilterRecommendation(
    val filter: ScanFilter,
    val enableShadowClean: Boolean,
    val reasonLabel: String
)

private fun Float.finiteOr(fallback: Float): Float = if (isFinite()) this else fallback

/**
 * Pure heuristic that recommends the best enhancement preset & shadow cleanup setting
 * from sampled document luminance, contrast spread, edge shadow gradient, and chroma coverage.
 */
fun recommendEnhancePresetFromMetrics(
    meanLuma: Float,
    lumaStdDev: Float,
    shadowGradient: Float,
    colorfulRatio: Float
): FilterRecommendation {
    val luma = meanLuma.finiteOr(185f).coerceIn(0f, 255f)
    val stdDev = lumaStdDev.finiteOr(55f).coerceIn(0f, 128f)
    val gradient = shadowGradient.finiteOr(8f).coerceIn(0f, 255f)
    val color = colorfulRatio.finiteOr(0.08f).coerceIn(0f, 1f)

    return when {
        luma < 125f && color >= 0.25f -> FilterRecommendation(
            filter = ScanFilter.NIGHT_ENHANCE,
            enableShadowClean = true,
            reasonLabel = "Düşük ışıkta renkli ve okunaklı sonuç için önerildi"
        )
        luma < 125f -> FilterRecommendation(
            filter = ScanFilter.LOW_LIGHT_ADAPTIVE,
            enableShadowClean = true,
            reasonLabel = "Loş çekimde metni netleştirmek için önerildi"
        )
        gradient >= 22f && color >= 0.22f -> FilterRecommendation(
            filter = ScanFilter.MAGIC_COLOR,
            enableShadowClean = true,
            reasonLabel = "Kenar gölgesini açıp renkli mühür/vurguları korur"
        )
        gradient >= 22f -> FilterRecommendation(
            filter = ScanFilter.BW_MAGIC_COLOR,
            enableShadowClean = true,
            reasonLabel = "Düzensiz gölgeyi temizleyip kağıdı beyazlatır"
        )
        color >= 0.22f -> FilterRecommendation(
            filter = ScanFilter.MAGIC_COLOR,
            enableShadowClean = gradient >= 12f,
            reasonLabel = "Renkli tablo, imza ve mühürler için en net mod"
        )
        stdDev < 42f -> FilterRecommendation(
            filter = ScanFilter.GRAY_THRESHOLD,
            enableShadowClean = gradient >= 12f,
            reasonLabel = "Düşük kontrastlı soluk yazıyı belirginleştirir"
        )
        else -> FilterRecommendation(
            filter = ScanFilter.BW_MAGIC_COLOR,
            enableShadowClean = gradient >= 12f,
            reasonLabel = "Belge metni için yüksek keskinlik ve beyaz kağıt"
        )
    }
}

