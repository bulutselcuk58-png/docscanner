package com.example.scanner

import java.util.Locale

data class OfflineEntitiesResult(
    val dates: List<String> = emptyList(),
    val amounts: List<String> = emptyList(),
    val ibans: List<String> = emptyList(),
    val emails: List<String> = emptyList(),
    val phones: List<String> = emptyList(),
    val taxOrIdNumbers: List<String> = emptyList()
) {
    val isEmpty: Boolean
        get() = dates.isEmpty() &&
            amounts.isEmpty() &&
            ibans.isEmpty() &&
            emails.isEmpty() &&
            phones.isEmpty() &&
            taxOrIdNumbers.isEmpty()
}

data class OfflineClassificationResult(
    val category: DocumentCategory,
    val documentKind: ClassifiedDocumentKind,
    val suggestedTitle: String,
    val tags: List<String>,
    val confidence: Int,
    val rationale: String,
    val recommendedFolderName: String
)

/**
 * Deterministic on-device AI engine operating completely offline over ML Kit OCR text.
 * Guarantees instant Turkish summaries, classifications, entity extraction, and extractive Q&A
 * on every Android device even without internet or Gemini Nano support.
 */
object OfflineAiEngine {

    private val TR_LOCALE = Locale.forLanguageTag("tr-TR")

    private val DATE_REGEX = Regex(
        """\b(?:\d{1,2}[./-]\d{1,2}[./-]\d{2,4}|\d{4}[./-]\d{2}[./-]\d{2})\b"""
    )

    private val AMOUNT_REGEX = Regex(
        """(?i)(?:\b\d{1,3}(?:[.,]\d{3})*(?:[.,]\d{2})?\s*(?:tl|₺|try|usd|\$|eur|€|gbp|£)\b|(?:₺|\$|€|£)\s*\d{1,3}(?:[.,]\d{3})*(?:[.,]\d{2})?)"""
    )

    private val IBAN_REGEX = Regex(
        """\bTR\d{2}(?:\s?\d{4}){5}\s?\d{2}\b""",
        RegexOption.IGNORE_CASE
    )

    private val EMAIL_REGEX = Regex(
        """\b[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\.[A-Za-z]{2,}\b"""
    )

    private val PHONE_REGEX = Regex(
        """(?:\+90|0)\s*\(?\d{3}\)?[\s.-]*\d{3}[\s.-]*\d{2}[\s.-]*\d{2}\b"""
    )

    private val TAX_OR_ID_REGEX = Regex(
        """\b\d{10,11}\b"""
    )

    private val TURKISH_STOP_WORDS = setOf(
        "ve", "ile", "bir", "bu", "şu", "o", "de", "da", "ki", "mi", "mı", "mu", "mü",
        "için", "gibi", "daha", "çok", "en", "her", "veya", "ya", "hem", "ama", "fakat",
        "ancak", "çünkü", "nedir", "ne", "kim", "nasıl", "nerede", "ne", "zaman", "hangi",
        "olan", "olarak", "tarafından", "üzerine", "kadar", "sonra", "önce", "var", "yok",
        "ise", "dir", "dır", "tır", "tir", "olarak", "buna", "göre", "ait", "tüm"
    )

    private val HIGH_SIGNAL_KEYWORDS = listOf(
        "toplam", "tutar", "genel toplam", "kdv", "ödeme", "son ödeme", "vade",
        "sözleşme", "madde", "fesih", "teminat", "depozito", "kira", "ceza",
        "fatura", "makbuz", "garanti", "süre", "tarih", "onay", "imza", "borç",
        "karar", "toplantı", "görev", "sorumlu", "başvuru", "itiraz", "sonuç"
    )

    fun extractEntities(rawText: String): OfflineEntitiesResult {
        val text = rawText.trim()
        if (text.isEmpty()) return OfflineEntitiesResult()

        val dates = DATE_REGEX.findAll(text).map { it.value.trim() }.distinct().take(8).toList()
        val amounts = AMOUNT_REGEX.findAll(text).map { it.value.trim() }.distinct().take(8).toList()
        val ibans = IBAN_REGEX.findAll(text)
            .map { it.value.uppercase(Locale.ROOT).replace(Regex("\\s+"), " ").trim() }
            .distinct()
            .take(4)
            .toList()
        val emails = EMAIL_REGEX.findAll(text).map { it.value.trim() }.distinct().take(5).toList()
        val phones = PHONE_REGEX.findAll(text).map { it.value.trim() }.distinct().take(5).toList()
        val taxOrIds = TAX_OR_ID_REGEX.findAll(text)
            .map { it.value }
            .filter { candidate -> phones.none { it.replace(Regex("\\D"), "").endsWith(candidate) } }
            .distinct()
            .take(4)
            .toList()

        return OfflineEntitiesResult(
            dates = dates,
            amounts = amounts,
            ibans = ibans,
            emails = emails,
            phones = phones,
            taxOrIdNumbers = taxOrIds
        )
    }

    fun summarizeText(title: String, rawText: String): AiDocumentSummary {
        val cleanText = rawText.replace("\r\n", "\n").trim()
        val cleanTitle = title.ifBlank { "Belge Özeti" }
        if (cleanText.isBlank()) {
            return AiDocumentSummary(
                title = "$cleanTitle (Çevrimdışı)",
                summary = "Bu belgede henüz okunabilir OCR metni yok. İnternet bağlantısı kurulduğunda veya OCR yenilendiğinde ayrıntılı özet hazırlanacaktır.",
                keyPoints = emptyList(),
                detectedDate = "",
                detectedAmount = ""
            )
        }

        val entities = extractEntities(cleanText)
        val sentences = splitIntoSentences(cleanText)
        val scored = sentences.mapIndexed { idx, sentence ->
            sentence to scoreSentence(sentence, idx, sentences.size)
        }.sortedByDescending { it.second }

        val topSentences = scored
            .take(3)
            .map { it.first }
            .sortedBy { sentences.indexOf(it) }

        val summaryBody = if (topSentences.isNotEmpty()) {
            topSentences.joinToString(" ")
        } else {
            cleanText.take(260)
        }

        val keyPoints = buildList<String> {
            scored.take(5).forEach { (sentence, _) ->
                val compact = sentence.replace(Regex("\\s+"), " ").trim()
                if (compact.length >= 16 && none { it.equals(compact, ignoreCase = true) }) {
                    add(compact.take(160))
                }
            }
            if (isEmpty()) {
                if (entities.amounts.isNotEmpty()) add("Tespit edilen tutarlar: ${entities.amounts.take(3).joinToString(", ")}")
                if (entities.dates.isNotEmpty()) add("Tespit edilen tarihler: ${entities.dates.take(3).joinToString(", ")}")
                if (entities.ibans.isNotEmpty()) add("IBAN: ${entities.ibans.first()}")
            }
        }.take(5)

        val primaryAmount = pickPrimaryAmount(cleanText, entities.amounts)
        val primaryDate = entities.dates.firstOrNull().orEmpty()

        return AiDocumentSummary(
            title = "$cleanTitle (Çevrimdışı Yerel Analiz)",
            summary = "$summaryBody\n\n(Not: İnternet olmadığı için özet cihaz içi yerel analizle oluşturuldu. Bağlantı geldiğinde bulut YZ ile güncellenecek.)",
            keyPoints = keyPoints,
            detectedDate = primaryDate,
            detectedAmount = primaryAmount
        )
    }

    fun classifyText(rawText: String, currentTitle: String = ""): OfflineClassificationResult {
        val text = "$currentTitle\n$rawText".lowercase(TR_LOCALE)
        val entities = extractEntities(rawText)

        data class Rule(
            val kind: ClassifiedDocumentKind,
            val category: DocumentCategory,
            val folder: String,
            val keywords: List<String>,
            val defaultTags: List<String>
        )

        val rules = listOf(
            Rule(
                kind = ClassifiedDocumentKind.RECEIPT,
                category = DocumentCategory.INVOICE,
                folder = "Faturalar & Fişler",
                keywords = listOf("fiş", "kasa fişi", "pos", "z raporu", "mali değeri", "kdv", "nakit", "kredi kartı", "satış fişi", "eczane", "market"),
                defaultTags = listOf("fiş", "fatura", "harcama")
            ),
            Rule(
                kind = ClassifiedDocumentKind.INVOICE,
                category = DocumentCategory.INVOICE,
                folder = "Faturalar & Fişler",
                keywords = listOf("e-fatura", "e-arşiv", "fatura no", "matrah", "genel toplam", "son ödeme", "elektrik", "su faturası", "doğalgaz", "abone no"),
                defaultTags = listOf("fatura", "ödeme")
            ),
            Rule(
                kind = ClassifiedDocumentKind.CONTRACT,
                category = DocumentCategory.CONTRACT,
                folder = "Sözleşmeler",
                keywords = listOf("sözleşme", "madde 1", "taraflar", "kiracı", "kiraya veren", "fesih", "gizlilik", "taahhüt", "imza", "yükümlülük"),
                defaultTags = listOf("sözleşme", "hukuki")
            ),
            Rule(
                kind = ClassifiedDocumentKind.ID_CARD,
                category = DocumentCategory.ID,
                folder = "Kimlik & Resmi",
                keywords = listOf("t.c. kimlik", "kimlik kartı", "nüfus cüzdanı", "anne adı", "baba adı", "doğum tarihi", "pasaport", "sürücü belgesi", "ehliyet"),
                defaultTags = listOf("kimlik", "resmi")
            ),
            Rule(
                kind = ClassifiedDocumentKind.NOTES,
                category = DocumentCategory.NOTES,
                folder = "Toplantı & Notlar",
                keywords = listOf("toplantı", "tutanak", "gündem", "kararlar", "katılımcılar", "aksiyon", "ders notu", "notlar", "ödev", "konu:"),
                defaultTags = listOf("not", "toplantı")
            ),
            Rule(
                kind = ClassifiedDocumentKind.REPORT,
                category = DocumentCategory.REPORT,
                folder = "Raporlar",
                keywords = listOf("rapor", "dilekçe", "ekstre", "hesap özeti", "sonuç", "tahlil", "epikriz", "analiz", "kurumuna", "beyanname"),
                defaultTags = listOf("rapor", "resmi")
            )
        )

        var bestRule: Rule? = null
        var bestHits = 0
        for (rule in rules) {
            val hits = rule.keywords.count { kw -> text.contains(kw) }
            if (hits > bestHits) {
                bestHits = hits
                bestRule = rule
            }
        }

        val chosenKind = bestRule?.kind ?: ClassifiedDocumentKind.OTHER
        val chosenCategory = bestRule?.category ?: DocumentCategory.OTHER
        val confidence = when {
            bestHits >= 4 -> 88
            bestHits == 3 -> 78
            bestHits == 2 -> 66
            bestHits == 1 -> 52
            else -> 35
        }
        val folderName = bestRule?.folder ?: "Genel Belgeler"
        val tags = buildList<String> {
            bestRule?.defaultTags?.forEach { add(it) }
            if (entities.amounts.isNotEmpty() && none { it == "tutarlı" }) add("tutarlı")
            if (entities.ibans.isNotEmpty()) add("iban")
        }.distinct().take(5)

        val suggestedTitle = currentTitle.trim().takeIf { it.isNotBlank() && !it.startsWith("Tarama ") }
            ?: chosenKind.label

        return OfflineClassificationResult(
            category = chosenCategory,
            documentKind = chosenKind,
            suggestedTitle = suggestedTitle,
            tags = tags,
            confidence = confidence,
            rationale = if (bestHits > 0) {
                "Çevrimdışı yerel analizde $bestHits eşleşen anahtar kelime bulundu."
            } else {
                "Çevrimdışı yerel analizde belirgin kategori anahtarı bulunamadı."
            },
            recommendedFolderName = folderName
        )
    }

    fun answerQuestion(rawText: String, question: String): String {
        val cleanText = rawText.trim()
        val cleanQuestion = question.trim()
        if (cleanText.isBlank()) {
            return "Belgede aranabilir OCR metni henüz yok. İnternet geldiğinde bulut YZ ile tekrar deneyin."
        }
        if (cleanQuestion.isBlank()) {
            return "Lütfen belgeyle ilgili kısa bir soru yazın."
        }

        val qTokens = tokenizeTurkish(cleanQuestion)
        if (qTokens.isEmpty()) {
            return summarizeText("Özet", cleanText).summary
        }

        val entities = extractEntities(cleanText)
        val qLower = cleanQuestion.lowercase(TR_LOCALE)
        if (qLower.contains("tutar") || qLower.contains("fiyat") || qLower.contains("borç") || qLower.contains("ne kadar")) {
            if (entities.amounts.isNotEmpty()) {
                return "Çevrimdışı yerel taramada bulunan tutarlar: ${entities.amounts.joinToString(", ")}."
            }
        }
        if (qLower.contains("tarih") || qLower.contains("ne zaman") || qLower.contains("vade")) {
            if (entities.dates.isNotEmpty()) {
                return "Çevrimdışı yerel taramada bulunan tarihler: ${entities.dates.joinToString(", ")}."
            }
        }
        val qLowerAscii = cleanQuestion.lowercase(Locale.ROOT)
        if (qLower.contains("iban") || qLower.contains("ıban") || qLowerAscii.contains("iban") || qLower.contains("hesap")) {
            if (entities.ibans.isNotEmpty()) {
                return "Çevrimdışı yerel taramada bulunan IBAN: ${entities.ibans.joinToString(", ")}."
            }
        }

        val sentences = splitIntoSentences(cleanText)
        val matches = sentences.map { sentence ->
            val sTokens = tokenizeTurkish(sentence)
            val score = qTokens.sumOf { q ->
                when {
                    sTokens.contains(q) -> 3
                    q.length >= 4 && sTokens.any { it.startsWith(q.take(4)) } -> 2
                    sentence.lowercase(TR_LOCALE).contains(q) -> 1
                    else -> 0
                }
            }
            sentence to score
        }.filter { it.second > 0 }
            .sortedByDescending { it.second }
            .take(3)

        if (matches.isEmpty()) {
            return "Çevrimdışı yerel aramada sorunuzla doğrudan eşleşen cümle bulunamadı. İnternet bağlantısı sağlandığında bulut YZ daha derin yanıt verebilir."
        }

        return buildString {
            appendLine("Çevrimdışı yerel analiz sonucu:")
            matches.forEach { (sentence, _) ->
                append("• ").append(sentence.trim()).append('\n')
            }
        }.trim()
    }

    private fun splitIntoSentences(text: String): List<String> {
        return text
            .split(Regex("(?<=[.!?])\\s+|\\n+"))
            .map { it.replace(Regex("\\s+"), " ").trim() }
            .filter { it.length >= 12 }
    }

    private fun scoreSentence(sentence: String, index: Int, total: Int): Int {
        val lower = sentence.lowercase(TR_LOCALE)
        var score = 0
        if (index == 0 || index == 1) score += 2
        if (index == total - 1) score += 1
        if (DATE_REGEX.containsMatchIn(sentence)) score += 3
        if (AMOUNT_REGEX.containsMatchIn(sentence)) score += 4
        if (IBAN_REGEX.containsMatchIn(sentence)) score += 2
        score += HIGH_SIGNAL_KEYWORDS.count { lower.contains(it) } * 2
        if (sentence.length in 35..180) score += 2
        return score
    }

    private fun pickPrimaryAmount(text: String, amounts: List<String>): String {
        if (amounts.isEmpty()) return ""
        val lines = text.lines()
        for (line in lines) {
            val l = line.lowercase(TR_LOCALE)
            if (l.contains("genel toplam") || l.contains("toplam tutar") || l.contains("ödenecek")) {
                val m = AMOUNT_REGEX.find(line)
                if (m != null) return m.value.trim()
            }
        }
        return amounts.last()
    }

    private fun tokenizeTurkish(text: String): Set<String> {
        return text
            .lowercase(TR_LOCALE)
            .split(Regex("[^a-zçğıöşü0-9]+"))
            .filter { it.length >= 3 && it !in TURKISH_STOP_WORDS }
            .toSet()
    }
}
