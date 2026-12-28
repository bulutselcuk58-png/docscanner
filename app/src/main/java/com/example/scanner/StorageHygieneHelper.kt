package com.example.scanner

import android.content.Context
import com.example.core.CrashGuard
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

data class TempCleanupSummary(
    val exportBytes: Long = 0L,
    val exportFileCount: Int = 0,
    val tempBytes: Long = 0L,
    val tempFileCount: Int = 0,
    val orphanBytes: Long = 0L,
    val orphanFileCount: Int = 0
) {
    val totalBytes: Long get() = exportBytes + tempBytes + orphanBytes
    val totalFileCount: Int get() = exportFileCount + tempFileCount + orphanFileCount
}

object StorageHygieneHelper {

    fun analyze(
        documents: List<DocumentWithPages>,
        context: Context? = null
    ): StorageHygieneReport {
        val entries = documents.map { dwp ->
            val bytes = runCatching {
                dwp.pages.sumOf { p ->
                    val proc = File(p.processedPath).let { if (it.exists()) it.length() else 0L }
                    val orig = File(p.originalPath).let { if (it.exists() && p.originalPath != p.processedPath) it.length() else 0L }
                    proc + orig
                }
            }.onFailure { err ->
                context?.let { CrashGuard.recordException(it, "Depolama Hijyen Analizi", err) }
            }.getOrDefault(0L)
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

    /**
     * Pure in-memory duplicate detector safe for UI state / unit tests without touching disk I/O.
     */
    fun findDuplicateDocumentGroupsInMemory(documents: List<DocumentWithPages>): List<DuplicateDocumentGroup> {
        if (documents.size < 2) return emptyList()
        val active = documents.filter { it.document.deletedAt == null }
        if (active.size < 2) return emptyList()

        val assigned = mutableSetOf<Long>()
        val groups = mutableListOf<DuplicateDocumentGroup>()

        for (i in active.indices) {
            val base = active[i]
            val baseId = base.document.id
            if (baseId in assigned) continue

            val baseTitle = normalizeTitle(base.document.title)
            val baseTokens = tokenize(base.document.extractedText)
            val matches = mutableListOf(base)
            var matchedReason = ""

            for (j in i + 1 until active.size) {
                val cand = active[j]
                val candId = cand.document.id
                if (candId in assigned) continue

                val candTitle = normalizeTitle(cand.document.title)
                val candTokens = tokenize(cand.document.extractedText)

                val sameNormalizedTitle = baseTitle.length >= 4 && baseTitle == candTitle
                val highOcrOverlap = baseTokens.size >= 8 && candTokens.size >= 8 &&
                    jaccard(baseTokens, candTokens) >= 0.78
                val sameReceiptSignature = base.document.receiptTotal.isNotBlank() &&
                    base.document.receiptTotal == cand.document.receiptTotal &&
                    base.document.receiptMerchant.isNotBlank() &&
                    base.document.receiptMerchant.equals(cand.document.receiptMerchant, ignoreCase = true)

                val reason = when {
                    highOcrOverlap -> "Yüksek OCR metin benzerliği"
                    sameReceiptSignature -> "Aynı satıcı ve tutarlı fiş"
                    sameNormalizedTitle -> "Aynı belge başlığı"
                    else -> null
                }
                if (reason != null) {
                    matches.add(cand)
                    if (matchedReason.isEmpty()) matchedReason = reason
                }
            }

            if (matches.size >= 2) {
                matches.forEach { assigned.add(it.document.id) }
                val sortedGroup = matches.sortedByDescending { it.document.updatedAt }
                groups.add(
                    DuplicateDocumentGroup(
                        id = "dup_${sortedGroup.first().document.id}",
                        reason = matchedReason,
                        documents = sortedGroup.map {
                            DocumentSizeEntry(docWithPages = it, totalBytes = 0L, pageCount = it.pages.size)
                        },
                        potentialSavingsBytes = 0L
                    )
                )
            }
        }
        return groups
    }

    private fun normalizeTitle(raw: String): String {
        val tr = Locale.forLanguageTag("tr-TR")
        return raw.lowercase(tr)
            .replace(Regex("\\(\\d+\\)$"), "")
            .replace(Regex("kopya|copy|yeniden|tarama"), "")
            .replace(Regex("[^a-z0-9çğıöşü]"), "")
            .trim()
    }

    private fun tokenize(text: String): Set<String> {
        if (text.isBlank()) return emptySet()
        val tr = Locale.forLanguageTag("tr-TR")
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

    /**
     * Scans export cache, temp directory, and unreferenced orphan files in scansDir
     * (only orphans older than [minOrphanAgeMs] to avoid touching in-progress saves).
     */
    fun scanTempAndOrphanFiles(
        exportDir: File,
        tempDir: File,
        scansDir: File?,
        referencedPaths: Set<String>,
        nowMs: Long = System.currentTimeMillis(),
        minOrphanAgeMs: Long = 60L * 60L * 1000L,
        context: Context? = null
    ): Pair<TempCleanupSummary, List<File>> {
        val normalizedRefs = referencedPaths.mapNotNull { raw ->
            runCatching { File(raw).canonicalPath }.getOrNull()
        }.toSet()

        fun collectRegularFiles(dir: File): List<File> {
            if (!dir.exists() || !dir.isDirectory) return emptyList()
            return runCatching {
                dir.walkTopDown()
                    .onFail { _, err ->
                        context?.let { CrashGuard.recordException(it, "Depolama Geçici Dosya Tarama", err) }
                    }
                    .filter { it.isFile }
                    .toList()
            }.onFailure { err ->
                context?.let { CrashGuard.recordException(it, "Depolama Geçici Dosya Tarama", err) }
            }.getOrDefault(emptyList())
        }

        val exportFiles = collectRegularFiles(exportDir)
        val tempFiles = collectRegularFiles(tempDir).filter { f ->
            val canon = runCatching { f.canonicalPath }.getOrNull()
            canon == null || canon !in normalizedRefs
        }
        val orphanFiles = if (scansDir != null && scansDir.exists()) {
            collectRegularFiles(scansDir).filter { f ->
                val canon = runCatching { f.canonicalPath }.getOrNull() ?: return@filter false
                val isOldEnough = (nowMs - f.lastModified()) >= minOrphanAgeMs
                canon !in normalizedRefs && isOldEnough
            }
        } else {
            emptyList()
        }

        val summary = TempCleanupSummary(
            exportBytes = exportFiles.sumOf { it.length() },
            exportFileCount = exportFiles.size,
            tempBytes = tempFiles.sumOf { it.length() },
            tempFileCount = tempFiles.size,
            orphanBytes = orphanFiles.sumOf { it.length() },
            orphanFileCount = orphanFiles.size
        )
        return summary to (exportFiles + tempFiles + orphanFiles)
    }
}
