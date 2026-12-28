package com.example.scanner

import com.example.data.DocumentWithPages
import java.util.Locale

data class RelatedDocumentMatch(
    val docWithPages: DocumentWithPages,
    val score: Int,
    val reason: String
)

object RelatedDocumentsHelper {

    fun findRelated(
        current: DocumentWithPages,
        allDocuments: List<DocumentWithPages>,
        maxResults: Int = 5
    ): List<RelatedDocumentMatch> {
        val currentId = current.document.id
        val currentCat = current.document.categoryKey
        val currentFolder = current.document.folderId
        val trLocale = Locale.forLanguageTag("tr-TR")
        val currentTags = current.document.tagList.map { it.lowercase(trLocale) }.toSet()
        val currentVendor = current.document.receiptMerchant.trim().lowercase(trLocale)
        val currentTokens = tokenize(current.document.title + " " + current.document.extractedText.take(1500))

        return allDocuments
            .asSequence()
            .filter { it.document.id != currentId }
            .mapNotNull { candidate ->
                var score = 0
                var topReason = ""

                val candVendor = candidate.document.receiptMerchant.trim().lowercase(trLocale)
                if (currentVendor.length >= 3 && currentVendor == candVendor) {
                    score += 45
                    topReason = "Aynı kurum / firma"
                }

                val candTags = candidate.document.tagList.map { it.lowercase(trLocale) }.toSet()
                val sharedTags = currentTags.intersect(candTags)
                if (sharedTags.isNotEmpty()) {
                    score += sharedTags.size * 22
                    if (topReason.isEmpty()) topReason = "Ortak etiket: #${sharedTags.first()}"
                }

                val candTokens = tokenize(candidate.document.title + " " + candidate.document.extractedText.take(1500))
                val overlapCount = currentTokens.intersect(candTokens).size
                if (overlapCount >= 2) {
                    score += (overlapCount * 6).coerceAtMost(36)
                    if (topReason.isEmpty()) topReason = "Benzer içerik"
                }

                if (currentFolder != null && candidate.document.folderId == currentFolder) {
                    score += 18
                    if (topReason.isEmpty()) topReason = "Aynı klasör"
                }

                if (currentCat.isNotBlank() && currentCat != DocumentCategory.OTHER.key && candidate.document.categoryKey == currentCat) {
                    score += 15
                    if (topReason.isEmpty()) topReason = DocumentCategory.fromKey(currentCat).label
                }

                if (score < 15) null
                else RelatedDocumentMatch(
                    docWithPages = candidate,
                    score = score,
                    reason = topReason.ifBlank { "Benzer belge" }
                )
            }
            .sortedByDescending { it.score }
            .take(maxResults)
            .toList()
    }

    private fun tokenize(text: String): Set<String> {
        if (text.isBlank()) return emptySet()
        val tr = Locale.forLanguageTag("tr-TR")
        val stopWords = setOf("icin", "için", "veya", "gibi", "olan", "tarih", "sayfa", "belge", "tutar", "toplam", "lira", "olan")
        return text.lowercase(tr)
            .split(Regex("[^a-z0-9çğıöşü]+"))
            .filter { it.length >= 4 && it !in stopWords }
            .take(80)
            .toSet()
    }
}
