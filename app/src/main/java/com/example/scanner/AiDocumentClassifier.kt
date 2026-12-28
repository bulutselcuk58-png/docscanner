package com.example.scanner

import android.graphics.Bitmap
import android.util.Log
import com.example.core.FirebaseRuntimeHelper
import com.example.data.FolderEntity
import com.example.ui.components.normalizeTurkishSearch
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject
import java.util.Locale

private const val CLASSIFIER_TAG = "AiDocumentClassifier"
private const val CLASSIFIER_PRIMARY_MODEL = "gemini-4-hydrogen"
private const val CLASSIFIER_FALLBACK_MODEL = "gemini-3.5-flash-lite"
private const val CLASSIFIER_PRIMARY_TIMEOUT_MS = 25_000L
private const val CLASSIFIER_FALLBACK_TIMEOUT_MS = 35_000L

private val CLASSIFIER_TRANSIENT_HTTP_REGEX = Regex("\\b(?:429|503|504)\\b")
private val CLASSIFIER_NON_TRANSIENT_HTTP_REGEX = Regex("\\b(?:400|401|403)\\b")
private val CLASSIFIER_TRANSIENT_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded"
)

enum class ClassifiedDocumentKind(
    val key: String,
    val label: String,
    val category: DocumentCategory,
    val canonicalTags: List<String>
) {
    RECEIPT(
        key = "RECEIPT",
        label = "Fiş / Makbuz",
        category = DocumentCategory.INVOICE,
        canonicalTags = listOf("fiş", "fatura")
    ),
    INVOICE(
        key = "INVOICE",
        label = "Fatura",
        category = DocumentCategory.INVOICE,
        canonicalTags = listOf("fatura")
    ),
    CONTRACT(
        key = "CONTRACT",
        label = "Sözleşme",
        category = DocumentCategory.CONTRACT,
        canonicalTags = listOf("sözleşme")
    ),
    ID_CARD(
        key = "ID_CARD",
        label = "Kimlik Kartı",
        category = DocumentCategory.ID,
        canonicalTags = listOf("kimlik")
    ),
    PASSPORT(
        key = "PASSPORT",
        label = "Pasaport",
        category = DocumentCategory.ID,
        canonicalTags = listOf("kimlik", "pasaport")
    ),
    DRIVER_LICENSE(
        key = "DRIVER_LICENSE",
        label = "Ehliyet",
        category = DocumentCategory.ID,
        canonicalTags = listOf("kimlik", "ehliyet")
    ),
    NOTES(
        key = "NOTES",
        label = "Not / Tutanak",
        category = DocumentCategory.NOTES,
        canonicalTags = listOf("notlar")
    ),
    REPORT(
        key = "REPORT",
        label = "Rapor / Form",
        category = DocumentCategory.REPORT,
        canonicalTags = listOf("rapor")
    ),
    OTHER(
        key = "OTHER",
        label = "Diğer Belge",
        category = DocumentCategory.OTHER,
        canonicalTags = emptyList()
    );

    companion object {
        fun fromRaw(rawKind: String?, fallbackCategory: DocumentCategory = DocumentCategory.OTHER): ClassifiedDocumentKind {
            val normalized = rawKind?.trim()?.uppercase(Locale.US).orEmpty()
            entries.firstOrNull { it.key == normalized }?.let { return it }
            return when (fallbackCategory) {
                DocumentCategory.INVOICE -> INVOICE
                DocumentCategory.CONTRACT -> CONTRACT
                DocumentCategory.ID -> ID_CARD
                DocumentCategory.NOTES -> NOTES
                DocumentCategory.REPORT -> REPORT
                DocumentCategory.ALL, DocumentCategory.OTHER -> OTHER
            }
        }
    }
}

data class StandardFolderSpec(
    val name: String,
    val colorHex: String,
    val semanticKeywords: List<String>
)

sealed interface AutoFolderDestination {
    data class ExplicitOverride(val folderId: Long?) : AutoFolderDestination
    data class ExistingFolder(val folder: FolderEntity, val viaRule: Boolean) : AutoFolderDestination
    data class CreateFolder(val folderName: String, val colorHex: String) : AutoFolderDestination
    data object None : AutoFolderDestination
}

data class AiDocumentClassification(
    val kind: ClassifiedDocumentKind,
    val category: DocumentCategory,
    val suggestedTitle: String,
    val tags: List<String>,
    val detectedEntity: String = "",
    val confidence: Int = 0,
    val matchedExistingFolder: String = "",
    val recommendedFolderName: String = "",
    val rationale: String = ""
)

sealed interface AiClassificationOutcome {
    data class Success(val classification: AiDocumentClassification) : AiClassificationOutcome
    data class Error(val message: String) : AiClassificationOutcome
}

fun standardFolderSpecFor(
    category: DocumentCategory,
    kind: ClassifiedDocumentKind = ClassifiedDocumentKind.fromRaw(null, category)
): StandardFolderSpec {
    return when (category) {
        DocumentCategory.INVOICE -> StandardFolderSpec(
            name = "Faturalar & Fişler",
            colorHex = "#0F766E",
            semanticKeywords = listOf("fatura", "fis", "makbuz", "harcama", "gider", "vergi", "odeme", "alisveris")
        )
        DocumentCategory.CONTRACT -> StandardFolderSpec(
            name = "Sözleşmeler",
            colorHex = "#1E3A8A",
            semanticKeywords = listOf("sozlesme", "kontrat", "kira", "hukuk", "anlasma", "taahhut", "protokol")
        )
        DocumentCategory.ID -> StandardFolderSpec(
            name = "Kimlik & Resmi",
            colorHex = "#B45309",
            semanticKeywords = listOf("kimlik", "pasaport", "ehliyet", "resmi", "nufus", "belge", "ruhsat")
        )
        DocumentCategory.NOTES -> StandardFolderSpec(
            name = "Toplantı & Notlar",
            colorHex = "#4F46E5",
            semanticKeywords = listOf("not", "toplanti", "tutanak", "ders", "egitim", "el yazi")
        )
        DocumentCategory.REPORT -> StandardFolderSpec(
            name = "Raporlar",
            colorHex = "#0369A1",
            semanticKeywords = listOf("rapor", "analiz", "ekstre", "form", "dilekce", "beyan")
        )
        DocumentCategory.ALL, DocumentCategory.OTHER -> {
            if (kind != ClassifiedDocumentKind.OTHER && kind.category != DocumentCategory.OTHER) {
                standardFolderSpecFor(kind.category, kind)
            } else {
                StandardFolderSpec(
                    name = "Genel Arşiv",
                    colorHex = "#334155",
                    semanticKeywords = listOf("genel", "arsiv")
                )
            }
        }
    }
}

fun mergeClassificationTags(
    kind: ClassifiedDocumentKind,
    category: DocumentCategory,
    detectedEntity: String,
    aiTags: List<String>,
    existingTags: List<String>,
    maxTags: Int = 6
): List<String> {
    val result = mutableListOf<String>()
    val seenNormalized = mutableSetOf<String>()

    fun addIfNew(raw: String) {
        val cleaned = raw.trim()
            .replace(",", " ")
            .replace("#", "")
            .replace(Regex("\\s+"), " ")
            .trim()
        if (cleaned.isEmpty() || cleaned.length > 26) return
        val key = normalizeTurkishSearch(cleaned)
        if (key.isEmpty() || !seenNormalized.add(key)) return
        result.add(cleaned)
    }

    existingTags.forEach(::addIfNew)

    val canonical = if (kind.canonicalTags.isNotEmpty()) {
        kind.canonicalTags
    } else {
        ClassifiedDocumentKind.fromRaw(null, category).canonicalTags
    }
    canonical.forEach(::addIfNew)

    if (detectedEntity.isNotBlank()) {
        addIfNew(detectedEntity)
    }
    aiTags.forEach(::addIfNew)

    return result.take(maxTags.coerceAtLeast(1))
}

fun resolveAutoFolderDestination(
    category: DocumentCategory,
    kind: ClassifiedDocumentKind = ClassifiedDocumentKind.fromRaw(null, category),
    aiMatchedFolderName: String = "",
    aiRecommendedFolderName: String = "",
    existingFolders: List<FolderEntity>,
    categoryFolderRules: Map<DocumentCategory, Long>,
    autoMoveByCategoryEnabled: Boolean,
    autoCreateFolders: Boolean,
    hasExplicitFolderSelection: Boolean,
    explicitFolderId: Long?
): AutoFolderDestination {
    if (hasExplicitFolderSelection) {
        return AutoFolderDestination.ExplicitOverride(explicitFolderId)
    }
    if (!autoMoveByCategoryEnabled) {
        return AutoFolderDestination.None
    }

    val effectiveCategory = if (category != DocumentCategory.OTHER && category != DocumentCategory.ALL) {
        category
    } else {
        kind.category
    }

    // 1. User-defined category-to-folder rule always wins when valid
    val ruledFolderId = categoryFolderRules[effectiveCategory]
    if (ruledFolderId != null) {
        existingFolders.firstOrNull { it.id == ruledFolderId }?.let { ruledFolder ->
            return AutoFolderDestination.ExistingFolder(ruledFolder, viaRule = true)
        }
    }

    // 2. Direct AI match against user's existing folders
    val normalizedAiMatched = normalizeTurkishSearch(aiMatchedFolderName)
    if (normalizedAiMatched.isNotEmpty()) {
        existingFolders.firstOrNull {
            normalizeTurkishSearch(it.name) == normalizedAiMatched
        }?.let { matched ->
            return AutoFolderDestination.ExistingFolder(matched, viaRule = false)
        }
    }

    // 3. Semantic match against existing folders using Turkish standard names & keywords
    val spec = standardFolderSpecFor(effectiveCategory, kind)
    val normalizedSpecName = normalizeTurkishSearch(spec.name)
    existingFolders.firstOrNull {
        normalizeTurkishSearch(it.name) == normalizedSpecName
    }?.let { exactStandard ->
        return AutoFolderDestination.ExistingFolder(exactStandard, viaRule = false)
    }

    if (effectiveCategory != DocumentCategory.OTHER && effectiveCategory != DocumentCategory.ALL) {
        existingFolders.firstOrNull { folder ->
            val normFolder = normalizeTurkishSearch(folder.name)
            spec.semanticKeywords.any { kw -> normFolder.contains(kw) }
        }?.let { semanticMatch ->
            return AutoFolderDestination.ExistingFolder(semanticMatch, viaRule = false)
        }

        // 4. Create the clean standard folder on save when enabled
        if (autoCreateFolders) {
            return AutoFolderDestination.CreateFolder(
                folderName = spec.name,
                colorHex = spec.colorHex
            )
        }
    } else {
        val normRecommended = normalizeTurkishSearch(aiRecommendedFolderName)
        if (normRecommended.isNotEmpty()) {
            existingFolders.firstOrNull {
                normalizeTurkishSearch(it.name) == normRecommended
            }?.let { matchedRecommended ->
                return AutoFolderDestination.ExistingFolder(matchedRecommended, viaRule = false)
            }
        }
    }

    return AutoFolderDestination.None
}

fun isGenericAutoTitle(title: String, namingPrefix: String = "Belge"): Boolean {
    val trimmed = title.trim()
    if (trimmed.isEmpty()) return true
    val lower = normalizeTurkishSearch(trimmed)
    if (lower == "yeni belge" || lower == "taranmis belge" || lower == "ocr sonucu") return true
    if (lower.startsWith("tarama ")) return true
    val normPrefix = normalizeTurkishSearch(namingPrefix.ifBlank { "Belge" })
    if (normPrefix.isNotEmpty() && lower.startsWith("$normPrefix ")) return true
    return DocumentCategory.entries.any { cat ->
        val normCat = normalizeTurkishSearch(cat.label)
        normCat.isNotEmpty() && (lower == normCat || lower.startsWith("$normCat "))
    }
}

class AiDocumentClassifier {

    private val classificationSchema = Schema.obj(
        properties = mapOf(
            "documentKind" to Schema.enumeration(
                values = listOf(
                    "RECEIPT",
                    "INVOICE",
                    "CONTRACT",
                    "ID_CARD",
                    "PASSPORT",
                    "DRIVER_LICENSE",
                    "NOTES",
                    "REPORT",
                    "OTHER"
                ),
                description = "Fine-grained document kind detected from image or text"
            ),
            "category" to Schema.enumeration(
                values = listOf("INVOICE", "CONTRACT", "ID", "NOTES", "REPORT", "OTHER"),
                description = "Top-level document category code"
            ),
            "title" to Schema.string(
                description = "Concise descriptive Turkish title (2-5 words, including vendor or document type when visible)"
            ),
            "confidence" to Schema.integer(
                description = "Classification confidence percentage from 0 to 100"
            ),
            "detectedEntity" to Schema.string(
                description = "Merchant, issuer, company, or authority name if visible, else empty string"
            ),
            "tags" to Schema.array(
                items = Schema.string(),
                description = "3 to 5 concise Turkish tags without commas (e.g. fiş, fatura, sözleşme, kimlik, kira, market)"
            ),
            "matchedExistingFolder" to Schema.string(
                description = "Exact name of the best matching folder from the user's existing folder list, or empty string if none matches"
            ),
            "recommendedFolderName" to Schema.string(
                description = "Best concise Turkish folder name such as Faturalar & Fişler, Sözleşmeler, Kimlik & Resmi, Toplantı & Notlar, or Raporlar"
            ),
            "rationale" to Schema.string(
                description = "Short 1-sentence Turkish explanation of why this document was classified and routed this way"
            )
        )
    )

    private fun classificationModelConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = classificationSchema
        maxOutputTokens = 1024
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryClassifierModel by lazy {
        Firebase.ai.generativeModel(
            modelName = CLASSIFIER_PRIMARY_MODEL,
            generationConfig = classificationModelConfig(ThinkingLevel.LOW)
        )
    }

    private val fallbackClassifierModel by lazy {
        Firebase.ai.generativeModel(
            modelName = CLASSIFIER_FALLBACK_MODEL,
            generationConfig = classificationModelConfig(ThinkingLevel.MINIMAL)
        )
    }

    suspend fun classifyDocument(
        sourceBitmap: Bitmap?,
        ocrText: String = "",
        currentTitle: String = "",
        existingFolders: List<FolderEntity> = emptyList()
    ): AiClassificationOutcome {
        val cleanOcr = ocrText.trim().take(3500)
        if (sourceBitmap == null && cleanOcr.isEmpty()) {
            return AiClassificationOutcome.Error("Sınıflandırma için belge görseli veya metni bulunamadı.")
        }
        val resized = sourceBitmap?.let { DocumentImageProcessor.downscaleIfNeeded(it, 1024) }
        return try {
            val folderNames = existingFolders.map { it.name.trim() }.filter { it.isNotEmpty() }.distinct()
            val promptText = buildString {
                appendLine("Sen docscanner akıllı belge sınıflandırma ve klasörleme uzmanısın.")
                appendLine("Verilen taranmış belgeyi inceleyerek türünü, kategorisini, başlığını, arama etiketlerini ve uygun klasörünü belirle.")
                appendLine()
                appendLine("Sınıflandırma Kuralları:")
                appendLine("1. Fiş, kasa fişi, POS slipi veya makbuz -> documentKind=RECEIPT, category=INVOICE, etiketlerde mutlaka 'fiş' ve 'fatura' yer alsın, recommendedFolderName='Faturalar & Fişler'.")
                appendLine("2. E-Arşiv/E-Fatura, elektrik/su/doğalgaz/internet faturası -> documentKind=INVOICE, category=INVOICE, etiketlerde mutlaka 'fatura' yer alsın, recommendedFolderName='Faturalar & Fişler'.")
                appendLine("3. Kira, iş, hizmet, gizlilik veya taahhüt sözleşmesi -> documentKind=CONTRACT, category=CONTRACT, etiketlerde mutlaka 'sözleşme' yer alsın, recommendedFolderName='Sözleşmeler'.")
                appendLine("4. T.C. Kimlik Kartı / nüfus cüzdanı -> documentKind=ID_CARD, category=ID, etiketlerde 'kimlik'; Pasaport -> documentKind=PASSPORT ('kimlik', 'pasaport'); Sürücü belgesi -> documentKind=DRIVER_LICENSE ('kimlik', 'ehliyet'); recommendedFolderName='Kimlik & Resmi'.")
                appendLine("5. Ders notu, el yazısı not, toplantı tutanağı -> documentKind=NOTES, category=NOTES, recommendedFolderName='Toplantı & Notlar'.")
                appendLine("6. Resmi form, dilekçe, banka ekstresi, rapor -> documentKind=REPORT, category=REPORT, recommendedFolderName='Raporlar'.")
                appendLine("7. Satıcı, kurum veya taraf adı görünüyorsa detectedEntity alanına yaz ve başlıkta kullan (ör. 'Migros Market Fişi', 'Turkcell Faturası', 'Kira Sözleşmesi').")
                if (currentTitle.isNotBlank()) {
                    appendLine("Mevcut geçici başlık: $currentTitle")
                }
                if (folderNames.isNotEmpty()) {
                    appendLine("Kullanıcının mevcut klasörleri: ${folderNames.joinToString(", ")}")
                    appendLine("Bu klasörlerden anlamsal olarak tam uyan varsa matchedExistingFolder alanına adını birebir yaz; yoksa boş bırak.")
                } else {
                    appendLine("Kullanıcının henüz klasörü yok; matchedExistingFolder alanını boş bırak.")
                }
                if (cleanOcr.isNotEmpty()) {
                    appendLine()
                    appendLine("--- BELGE METNİ (OCR) ---")
                    appendLine(cleanOcr)
                }
            }

            val promptContent = content {
                if (resized != null) {
                    image(resized)
                }
                text(promptText)
            }

            val jsonString = runWithFallback(primaryClassifierModel, fallbackClassifierModel) { model ->
                val buffer = StringBuilder()
                model.generateContentStream(promptContent).collect { chunk ->
                    buffer.append(chunk.text.orEmpty())
                }
                buffer.toString()
            }

            if (jsonString.isBlank()) {
                return AiClassificationOutcome.Error("YZ sınıflandırma yanıtı alınamadı.")
            }

            val json = JSONObject(jsonString)
            val parsedCategory = DocumentCategory.fromAiLabel(json.optString("category", "OTHER"))
            val parsedKind = ClassifiedDocumentKind.fromRaw(
                rawKind = json.optString("documentKind", ""),
                fallbackCategory = parsedCategory
            )
            val effectiveCategory = if (parsedCategory != DocumentCategory.OTHER && parsedCategory != DocumentCategory.ALL) {
                parsedCategory
            } else {
                parsedKind.category
            }

            val rawTitle = json.optString("title", "").trim().ifBlank { parsedKind.label }
            val entity = json.optString("detectedEntity", "").replace(",", "").trim().take(28)
            val confidence = json.optInt("confidence", 85).coerceIn(0, 100)
            val matchedFolder = json.optString("matchedExistingFolder", "").trim()
            val recommendedFolder = json.optString("recommendedFolderName", "").trim()
                .ifBlank { standardFolderSpecFor(effectiveCategory, parsedKind).name }
            val rationale = json.optString("rationale", "").trim()

            val rawTagsArr = json.optJSONArray("tags")
            val rawAiTags = buildList {
                if (rawTagsArr != null) {
                    for (i in 0 until minOf(rawTagsArr.length(), 6)) {
                        val t = rawTagsArr.optString(i, "").replace(",", "").trim()
                        if (t.isNotEmpty() && t.length <= 26) add(t)
                    }
                }
            }
            val mergedTags = mergeClassificationTags(
                kind = parsedKind,
                category = effectiveCategory,
                detectedEntity = entity,
                aiTags = rawAiTags,
                existingTags = emptyList(),
                maxTags = 6
            )

            AiClassificationOutcome.Success(
                AiDocumentClassification(
                    kind = parsedKind,
                    category = effectiveCategory,
                    suggestedTitle = rawTitle,
                    tags = mergedTags,
                    detectedEntity = entity,
                    confidence = confidence,
                    matchedExistingFolder = matchedFolder,
                    recommendedFolderName = recommendedFolder,
                    rationale = rationale
                )
            )
        } catch (e: TimeoutCancellationException) {
            AiClassificationOutcome.Error("YZ sınıflandırması zaman aşımına uğradı.")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(CLASSIFIER_TAG, "Document classification failed", e)
            AiClassificationOutcome.Error(
                FirebaseRuntimeHelper.friendlyAiErrorMessage(e, "Belge otomatik sınıflandırılamadı.")
            )
        } finally {
            if (resized != null && resized !== sourceBitmap && !resized.isRecycled) {
                resized.recycle()
            }
        }
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        if (!FirebaseRuntimeHelper.isInitialized()) {
            throw IllegalStateException(FirebaseRuntimeHelper.FIREBASE_NOT_CONFIGURED_AI_MESSAGE)
        }
        return try {
            withTimeout(CLASSIFIER_PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: Exception) {
            if (e is CancellationException && e !is TimeoutCancellationException) throw e
            currentCoroutineContext().ensureActive()
            if (!shouldFallback(e)) throw e
            Log.w(
                CLASSIFIER_TAG,
                "Primary classification model '$CLASSIFIER_PRIMARY_MODEL' failed; falling back to '$CLASSIFIER_FALLBACK_MODEL'",
                e
            )
            withTimeout(CLASSIFIER_FALLBACK_TIMEOUT_MS) { block(fallback) }
        }
    }

    private fun shouldFallback(error: Throwable): Boolean {
        if (error is TimeoutCancellationException) return true
        if (error is RequestTimeoutException || error is QuotaExceededException || error is ServerException) return true
        val msg = generateSequence(error) { it.cause }
            .mapNotNull { it.message?.lowercase(Locale.US) }
            .joinToString(" | ")
        if (CLASSIFIER_NON_TRANSIENT_HTTP_REGEX.containsMatchIn(msg)) return false
        return CLASSIFIER_TRANSIENT_HTTP_REGEX.containsMatchIn(msg) ||
            CLASSIFIER_TRANSIENT_PHRASES.any { msg.contains(it) }
    }
}
