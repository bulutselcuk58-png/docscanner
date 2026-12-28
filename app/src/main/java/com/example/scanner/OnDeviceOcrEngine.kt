package com.example.scanner

import android.content.Context
import android.graphics.Bitmap
import com.example.core.CrashGuard
import com.google.android.gms.tasks.Task
import com.google.mlkit.nl.languageid.LanguageIdentification
import com.google.mlkit.nl.languageid.LanguageIdentificationOptions
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import java.util.Locale
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlin.math.roundToInt
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext

enum class OcrEngineMode(val key: String, val label: String) {
    ON_DEVICE("ON_DEVICE", "Cihazda (Çevrimdışı)"),
    AI_CLOUD("AI_CLOUD", "Yapay Zeka")
}

data class DetectedLanguageInfo(
    val bcp47Code: String,
    val displayNameTr: String,
    val confidencePercent: Int,
    val isOnDevice: Boolean = true
)

data class OnDeviceOcrResult(
    val fullText: String,
    val language: DetectedLanguageInfo,
    val blockCount: Int,
    val lineCount: Int
)

sealed interface OnDeviceOcrOutcome {
    data class Success(val result: OnDeviceOcrResult) : OnDeviceOcrOutcome
    data class Error(val message: String) : OnDeviceOcrOutcome
}

private suspend fun <T> Task<T>.awaitResult(): T = suspendCancellableCoroutine { cont ->
    addOnSuccessListener { result ->
        if (cont.isActive) cont.resume(result)
    }
    addOnFailureListener { exc ->
        if (cont.isActive) cont.resumeWithException(exc)
    }
    addOnCanceledListener {
        if (cont.isActive) cont.cancel()
    }
}

object OnDeviceOcrEngine {

    private const val MIN_CONFIDENCE_THRESHOLD = 0.30f
    private const val MAX_LANG_ID_SAMPLE_CHARS = 2400

    private val KNOWN_LANGUAGE_NAMES_TR = mapOf(
        "tr" to "Türkçe",
        "en" to "İngilizce",
        "de" to "Almanca",
        "fr" to "Fransızca",
        "es" to "İspanyolca",
        "it" to "İtalyanca",
        "pt" to "Portekizce",
        "nl" to "Felemenkçe",
        "pl" to "Lehçe",
        "ru" to "Rusça",
        "uk" to "Ukraynaca",
        "ar" to "Arapça",
        "fa" to "Farsça",
        "az" to "Azerbaycanca",
        "el" to "Yunanca",
        "ro" to "Rumence",
        "sv" to "İsveççe",
        "no" to "Norveççe",
        "da" to "Danca",
        "fi" to "Fince",
        "cs" to "Çekçe",
        "hu" to "Macarca",
        "bg" to "Bulgarca",
        "zh" to "Çince",
        "ja" to "Japonca",
        "ko" to "Korece",
        "hi" to "Hintçe",
        "id" to "Endonezce",
        "vi" to "Vietnamca",
        "ku" to "Kürtçe"
    )

    private val TURKISH_STOPWORDS = setOf(
        "ve", "ile", "bir", "bu", "da", "de", "için", "olan", "olarak", "gibi",
        "kadar", "tutar", "toplam", "fatura", "tarih", "kdv", "belge", "madde",
        "sayın", "adres", "ödeme", "miktar", "tl", "vergi", "imza", "teslim"
    )

    private val ENGLISH_STOPWORDS = setOf(
        "the", "and", "for", "that", "with", "this", "from", "are", "was", "have",
        "total", "invoice", "date", "amount", "tax", "payment", "please", "thank",
        "street", "page", "agreement", "terms", "number", "subtotal"
    )

    private val GERMAN_STOPWORDS = setOf(
        "und", "der", "die", "das", "für", "mit", "von", "ist", "den", "des",
        "rechnung", "datum", "betrag", "mwst", "gesamt", "seite", "vertrag"
    )

    private val FRENCH_STOPWORDS = setOf(
        "les", "des", "est", "une", "pour", "dans", "sur", "avec", "plus", "par",
        "facture", "date", "montant", "total", "tva", "contrat", "paiement"
    )

    private val SPANISH_STOPWORDS = setOf(
        "los", "las", "una", "por", "para", "con", "del", "que", "como", "más",
        "factura", "fecha", "importe", "total", "iva", "contrato", "pago"
    )

    fun mapLanguageCodeToTurkishLabel(rawCode: String): String {
        val normalized = rawCode.trim().lowercase(Locale.ROOT)
        if (normalized.isEmpty() || normalized == "und" || normalized == "unknown") {
            return "Belirlenemedi"
        }
        val base = normalized.substringBefore('-').substringBefore('_')
        KNOWN_LANGUAGE_NAMES_TR[base]?.let { return it }
        return runCatching {
            val locale = Locale.forLanguageTag(rawCode)
            val display = locale.getDisplayLanguage(Locale.forLanguageTag("tr-TR"))
            if (display.isNotBlank() && !display.equals(base, ignoreCase = true)) {
                display.replaceFirstChar { it.titlecase(Locale.forLanguageTag("tr-TR")) }
            } else {
                base.uppercase(Locale.ROOT)
            }
        }.getOrElse { base.uppercase(Locale.ROOT) }
    }

    fun formatLanguageBadge(info: DetectedLanguageInfo?): String {
        if (info == null || info.displayNameTr.isBlank()) return ""
        return if (info.confidencePercent in 1..100) {
            "${info.displayNameTr} (%${info.confidencePercent})"
        } else {
            info.displayNameTr
        }
    }

    fun normalizeRecognizedBlocks(blocks: List<String>): String {
        if (blocks.isEmpty()) return ""
        return blocks
            .map { block ->
                block.lines()
                    .map { it.trimEnd() }
                    .joinToString("\n")
                    .trim()
            }
            .filter { it.isNotEmpty() }
            .joinToString("\n\n")
            .replace(Regex("\n{3,}"), "\n\n")
            .trim()
    }

    fun pickBestLanguageCandidate(
        candidates: List<Pair<String, Float>>,
        textForFallback: String
    ): DetectedLanguageInfo {
        val valid = candidates
            .filter { (code, conf) ->
                code.isNotBlank() && !code.equals("und", ignoreCase = true) && conf >= MIN_CONFIDENCE_THRESHOLD
            }
            .maxByOrNull { it.second }

        if (valid != null) {
            val pct = (valid.second.coerceIn(0f, 1f) * 100f).roundToInt()
            return DetectedLanguageInfo(
                bcp47Code = valid.first,
                displayNameTr = mapLanguageCodeToTurkishLabel(valid.first),
                confidencePercent = pct,
                isOnDevice = true
            )
        }
        return detectLanguageHeuristic(textForFallback)
    }

    /**
     * Returns a compact badge label such as "OCR • TR" or "OCR • EN" derived purely in-memory
     * from a short prefix of extracted OCR text (safe for list/grid cards with zero I/O).
     */
    fun formatCompactOcrBadge(text: String): String {
        val sample = text.trim().take(400)
        if (sample.isEmpty()) return ""
        val detected = detectLanguageHeuristic(sample)
        val code = detected.bcp47Code.lowercase(Locale.ROOT)
        return if (code == "und" || code.isBlank() || detected.confidencePercent < 35) {
            "OCR"
        } else {
            "OCR • ${code.substringBefore('-').uppercase(Locale.ROOT)}"
        }
    }

    fun detectLanguageHeuristic(text: String): DetectedLanguageInfo {
        val sample = text.trim()
        if (sample.isEmpty()) {
            return DetectedLanguageInfo(
                bcp47Code = "und",
                displayNameTr = "Belirlenemedi",
                confidencePercent = 0,
                isOnDevice = true
            )
        }

        // Script-level checks for non-Latin text
        var arabicCount = 0
        var cyrillicCount = 0
        var greekCount = 0
        var cjkCount = 0
        var turkishDiacritics = 0
        var germanChars = 0
        var frenchChars = 0
        var spanishChars = 0
        for (ch in sample) {
            when {
                ch in '\u0600'..'\u06FF' -> arabicCount++
                ch in '\u0400'..'\u04FF' -> cyrillicCount++
                ch in '\u0370'..'\u03FF' -> greekCount++
                ch in '\u4E00'..'\u9FFF' -> cjkCount++
                ch in "ğĞşŞıİ" -> turkishDiacritics++
                ch in "ß" -> germanChars++
                ch in "àâèêëîïôùûœçÀÂÈÊËÎÏÔÙÛŒÇ" -> frenchChars++
                ch in "ñÑ¿¡áíóúÁÍÓÚ" -> spanishChars++
            }
        }
        val nonLatinThreshold = (sample.length * 0.12f).coerceAtLeast(3f)
        when {
            arabicCount >= nonLatinThreshold -> return DetectedLanguageInfo("ar", "Arapça", 82, true)
            cyrillicCount >= nonLatinThreshold -> return DetectedLanguageInfo("ru", "Rusça", 78, true)
            greekCount >= nonLatinThreshold -> return DetectedLanguageInfo("el", "Yunanca", 78, true)
            cjkCount >= nonLatinThreshold -> return DetectedLanguageInfo("zh", "Çince", 75, true)
        }

        val tokens = sample.lowercase(Locale.forLanguageTag("tr-TR"))
            .split(Regex("[^\\p{L}]+"))
            .filter { it.length >= 2 }

        val trScore = turkishDiacritics * 2 + tokens.count { it in TURKISH_STOPWORDS } * 3
        val enScore = tokens.count { it in ENGLISH_STOPWORDS } * 3
        val deScore = germanChars * 2 + tokens.count { it in GERMAN_STOPWORDS } * 3
        val frScore = frenchChars + tokens.count { it in FRENCH_STOPWORDS } * 3
        val esScore = spanishChars + tokens.count { it in SPANISH_STOPWORDS } * 3

        val ranked = listOf(
            "tr" to trScore,
            "en" to enScore,
            "de" to deScore,
            "fr" to frScore,
            "es" to esScore
        ).sortedByDescending { it.second }

        val best = ranked.first()
        if (best.second <= 0) {
            return DetectedLanguageInfo(
                bcp47Code = "und",
                displayNameTr = "Belirlenemedi",
                confidencePercent = 0,
                isOnDevice = true
            )
        }
        val total = ranked.sumOf { it.second }.coerceAtLeast(1)
        val conf = ((best.second.toFloat() / total.toFloat()) * 90f).roundToInt().coerceIn(35, 92)
        return DetectedLanguageInfo(
            bcp47Code = best.first,
            displayNameTr = mapLanguageCodeToTurkishLabel(best.first),
            confidencePercent = conf,
            isOnDevice = true
        )
    }

    suspend fun identifyLanguage(
        text: String,
        context: Context? = null
    ): DetectedLanguageInfo = withContext(Dispatchers.Default) {
        val sample = text.trim().take(MAX_LANG_ID_SAMPLE_CHARS)
        if (sample.isEmpty()) {
            return@withContext DetectedLanguageInfo("und", "Belirlenemedi", 0, true)
        }
        val identifier = try {
            LanguageIdentification.getClient(
                LanguageIdentificationOptions.Builder()
                    .setConfidenceThreshold(MIN_CONFIDENCE_THRESHOLD)
                    .build()
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            if (context != null) CrashGuard.recordException(context, "Cihaz İçi Dil Algılama", e)
            return@withContext detectLanguageHeuristic(sample)
        }

        try {
            val candidates = identifier.identifyPossibleLanguages(sample).awaitResult()
                .map { it.languageTag to it.confidence }
            pickBestLanguageCandidate(candidates, sample)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            if (context != null) CrashGuard.recordException(context, "Cihaz İçi Dil Algılama", e)
            detectLanguageHeuristic(sample)
        } finally {
            runCatching { identifier.close() }
        }
    }

    suspend fun extractText(
        bitmap: Bitmap,
        context: Context? = null
    ): OnDeviceOcrOutcome = withContext(Dispatchers.Default) {
        val recognizer = try {
            TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            if (context != null) CrashGuard.recordException(context, "Cihaz İçi OCR", e)
            return@withContext OnDeviceOcrOutcome.Error("Cihaz içi OCR motoru başlatılamadı.")
        }

        try {
            val image = InputImage.fromBitmap(bitmap, 0)
            val visionText = recognizer.process(image).awaitResult()
            val blocks = visionText.textBlocks.map { it.text }
            val normalizedText = normalizeRecognizedBlocks(blocks).ifBlank { visionText.text.trim() }
            val lineCount = visionText.textBlocks.sumOf { it.lines.size }
            val detectedLang = if (normalizedText.isNotBlank()) {
                identifyLanguage(normalizedText, context)
            } else {
                DetectedLanguageInfo("und", "Belirlenemedi", 0, true)
            }
            OnDeviceOcrOutcome.Success(
                OnDeviceOcrResult(
                    fullText = normalizedText,
                    language = detectedLang,
                    blockCount = visionText.textBlocks.size,
                    lineCount = lineCount
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            if (context != null) CrashGuard.recordException(context, "Cihaz İçi OCR", e)
            OnDeviceOcrOutcome.Error(
                e.localizedMessage?.takeIf { it.isNotBlank() }
                    ?: "Cihaz içi OCR metin çıkaramadı."
            )
        } finally {
            runCatching { recognizer.close() }
        }
    }

    /**
     * Converts pixel bounding box coordinates to normalized 0..1 unit coordinates for
     * invisible searchable PDF text layers. Returns null for empty/degenerate boxes.
     */
    fun normalizeBoundingBoxToUnit(
        left: Int,
        top: Int,
        right: Int,
        bottom: Int,
        imageWidth: Int,
        imageHeight: Int
    ): FloatArray? {
        if (imageWidth <= 0 || imageHeight <= 0) return null
        val wf = imageWidth.toFloat()
        val hf = imageHeight.toFloat()
        val nl = (left / wf).coerceIn(0f, 1f)
        val nt = (top / hf).coerceIn(0f, 1f)
        val nr = (right / wf).coerceIn(0f, 1f)
        val nb = (bottom / hf).coerceIn(0f, 1f)
        if (nr <= nl || nb <= nt) return null
        return floatArrayOf(nl, nt, nr, nb)
    }

    /**
     * Extracts a positioned invisible text layer offline using ML Kit line bounding boxes
     * for embedding into searchable PDFs without requiring network connectivity.
     */
    suspend fun extractSearchablePageLayer(
        bitmap: Bitmap,
        context: Context? = null
    ): SearchablePdfPageLayer = withContext(Dispatchers.Default) {
        val recognizer = try {
            TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            if (context != null) CrashGuard.recordException(context, "Aranabilir PDF Cihaz İçi OCR", e)
            return@withContext SearchablePdfPageLayer()
        }

        try {
            val image = InputImage.fromBitmap(bitmap, 0)
            val visionText = recognizer.process(image).awaitResult()
            val w = bitmap.width
            val h = bitmap.height
            val positionedBlocks = mutableListOf<OcrTextBlock>()
            for (block in visionText.textBlocks) {
                if (block.lines.isNotEmpty()) {
                    for (line in block.lines) {
                        val rect = line.boundingBox ?: continue
                        val text = line.text.trim()
                        if (text.isEmpty()) continue
                        val unit = normalizeBoundingBoxToUnit(rect.left, rect.top, rect.right, rect.bottom, w, h) ?: continue
                        positionedBlocks.add(
                            OcrTextBlock(
                                text = text,
                                left = unit[0],
                                top = unit[1],
                                right = unit[2],
                                bottom = unit[3]
                            )
                        )
                    }
                } else {
                    val rect = block.boundingBox ?: continue
                    val text = block.text.trim()
                    if (text.isEmpty()) continue
                    val unit = normalizeBoundingBoxToUnit(rect.left, rect.top, rect.right, rect.bottom, w, h) ?: continue
                    positionedBlocks.add(
                        OcrTextBlock(
                            text = text,
                            left = unit[0],
                            top = unit[1],
                            right = unit[2],
                            bottom = unit[3]
                        )
                    )
                }
            }
            val plain = normalizeRecognizedBlocks(visionText.textBlocks.map { it.text })
                .ifBlank { visionText.text.trim() }
            SearchablePdfPageLayer(
                plainText = plain,
                blocks = positionedBlocks
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            if (context != null) CrashGuard.recordException(context, "Aranabilir PDF Cihaz İçi OCR", e)
            SearchablePdfPageLayer()
        } finally {
            runCatching { recognizer.close() }
        }
    }
}
