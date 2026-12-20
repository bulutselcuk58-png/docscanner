package com.example.scanner

import com.example.data.DocumentWithPages
import java.io.File
import java.util.Locale

data class DocumentSizeEntry(
    val docWithPages: DocumentWithPages,
    val totalBytes: Long,
    val pageCount: Int
)

data class DuplicateDocumentGroup(
    val id: String,
    val reason: String,
    val documents: List<DocumentSizeEntry>,
    val potentialSavingsBytes: Long
)

data class StorageHygieneReport(
    val totalArchiveBytes: Long = 0L,
    val duplicateGroups: List<DuplicateDocumentGroup> = emptyList(),
    val largestDocuments: List<DocumentSizeEntry> = emptyList(),
    val totalPotentialSavingsBytes: Long = 0L
)

object StorageHygieneHelper {

    fun analyze(documents: List<DocumentWithPages>): StorageHygieneReport {
        val entries = documents.map { dwp ->
            val bytes = dwp.pages.sumOf { p ->
                val proc = File(p.processedPath).let { if (it.exists()) it.length() else 0L }
                val orig = File(p.originalPath).let { if (it.exists() && p.originalPath != p.processedPath) it.length() else 0L }
                proc + orig
            }
            DocumentSizeEntry(
                docWithPages = dwp,
                totalBytes = bytes,
                pageCount = dwp.pages.size
            )
        }

        val totalArchiveBytes = entries.sumOf { it.totalBytes }
        val largest = entries.sortedByDescending { it.totalBytes }.take(20)

        // Find duplicate groups using title match, exact size+pageCount match, or OCR Jaccard overlap
        val assigned = mutableSetOf<Long>()
        val groups = mutableListOf<DuplicateDocumentGroup>()

        for (i in entries.indices) {
            val base = entries[i]
            val baseId = base.docWithPages.document.id
            if (baseId in assigned) continue

            val baseTitle = normalizeTitle(base.docWithPages.document.title)
            val baseTokens = tokenize(base.docWithPages.document.extractedText)
            val matches = mutableListOf(base)
            var matchedReason = ""

            for (j in i + 1 until entries.size) {
                val cand = entries[j]
                val candId = cand.docWithPages.document.id
                if (candId in assigned) continue

                val candTitle = normalizeTitle(cand.docWithPages.document.title)
                val candTokens = tokenize(cand.docWithPages.document.extractedText)

                val sameNormalizedTitle = baseTitle.length >= 4 && baseTitle == candTitle
                val sameSizeAndPages = base.totalBytes > 20_000L &&
                    base.pageCount > 0 &&
                    base.pageCount == cand.pageCount &&
                    kotlin.math.abs(base.totalBytes - cand.totalBytes) <= 1024L
                val highOcrOverlap = baseTokens.size >= 8 && candTokens.size >= 8 &&
                    jaccard(baseTokens, candTokens) >= 0.78

                val reason = when {
                    sameSizeAndPages -> "Aynı dosya boyutu ve sayfa sayısı"
                    highOcrOverlap -> "Yüksek OCR metin benzerliği"
                    sameNormalizedTitle -> "Aynı belge başlığı"
                    else -> null
                }
                if (reason != null) {
                    matches.add(cand)
                    if (matchedReason.isEmpty()) matchedReason = reason
                }
            }

            if (matches.size >= 2) {
                matches.forEach { assigned.add(it.docWithPages.document.id) }
                val sortedGroup = matches.sortedByDescending { it.docWithPages.document.updatedAt }
                val savings = sortedGroup.drop(1).sumOf { it.totalBytes }
                groups.add(
                    DuplicateDocumentGroup(
                        id = "dup_${sortedGroup.first().docWithPages.document.id}",
                        reason = matchedReason,
                        documents = sortedGroup,
                        potentialSavingsBytes = savings
                    )
                )
            }
        }

        val sortedGroups = groups.sortedByDescending { it.potentialSavingsBytes }
        return StorageHygieneReport(
            totalArchiveBytes = totalArchiveBytes,
            duplicateGroups = sortedGroups,
            largestDocuments = largest,
            totalPotentialSavingsBytes = sortedGroups.sumOf { it.potentialSavingsBytes }
        )
    }

    private fun normalizeTitle(raw: String): String {
        val tr = Locale("tr", "TR")
        return raw.lowercase(tr)
            .replace(Regex("\\(\\d+\\)$"), "")
            .replace(Regex("kopya|copy|yeniden|tarama"), "")
            .replace(Regex("[^a-z0-9çğıöşü]"), "")
            .trim()
    }

    private fun tokenize(text: String): Set<String> {
        if (text.isBlank()) return emptySet()
        val tr = Locale("tr", "TR")
        return text.lowercase(tr)
            .split(Regex("[^a-z0-9çğıöşü]+"))
            .filter { it.length >= 4 }
            .take(250)
            .toSet()
    }

    private fun jaccard(a: Set<String>, b: Set<String>): Double {
        if (a.isEmpty() || b.isEmpty()) return 0.0
        val inter = a.intersect(b).size
        val union = a.union(b).size
        return if (union == 0) 0.0 else inter.toDouble() / union.toDouble()
    }
}
