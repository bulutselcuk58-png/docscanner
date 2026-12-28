package com.example.scanner

import com.example.data.DocumentWithPages
import com.example.data.FolderEntity
import java.util.Locale

private const val WEEK_MS = 7L * 24L * 60L * 60L * 1000L
private const val FOURTEEN_DAYS_MS = 14L * 24L * 60L * 60L * 1000L

data class OcrLanguageFilterOption(
    val code: String,
    val shortCode: String,
    val displayName: String,
    val count: Int
)

fun extractOcrLanguageCode(extractedText: String): String? {
    val sample = extractedText.trim().take(400)
    if (sample.isEmpty()) return null
    val detected = OnDeviceOcrEngine.detectLanguageHeuristic(sample)
    val base = detected.bcp47Code.trim().substringBefore('-').lowercase(Locale.ROOT)
    if (base.isEmpty() || base == "und" || detected.confidencePercent < 35) {
        return null
    }
    return base
}

fun computeAvailableOcrLanguageFilters(
    docs: List<DocumentWithPages>
): List<OcrLanguageFilterOption> {
    if (docs.isEmpty()) return emptyList()
    val counts = mutableMapOf<String, Int>()
    docs.forEach { doc ->
        val code = extractOcrLanguageCode(doc.document.extractedText) ?: return@forEach
        counts[code] = (counts[code] ?: 0) + 1
    }
    if (counts.isEmpty()) return emptyList()
    return counts.entries
        .sortedWith(compareByDescending<Map.Entry<String, Int>> { it.value }.thenBy { it.key })
        .map { (code, count) ->
            OcrLanguageFilterOption(
                code = code,
                shortCode = code.uppercase(Locale.ROOT),
                displayName = OnDeviceOcrEngine.mapLanguageCodeToTurkishLabel(code),
                count = count
            )
        }
}

fun matchesOcrLanguageFilter(
    docWithPages: DocumentWithPages,
    selectedLanguageCode: String?
): Boolean {
    val target = selectedLanguageCode?.trim()?.lowercase(Locale.ROOT)?.takeIf { it.isNotEmpty() }
        ?: return true
    return extractOcrLanguageCode(docWithPages.document.extractedText) == target
}

fun matchesSmartCollection(
    docWithPages: DocumentWithPages,
    collection: FilesSmartCollection,
    workflowStatus: DocumentWorkflowStatus,
    nowMs: Long = System.currentTimeMillis()
): Boolean {
    val doc = docWithPages.document
    return when (collection) {
        FilesSmartCollection.ALL -> true
        FilesSmartCollection.THIS_WEEK -> doc.updatedAt >= nowMs - WEEK_MS
        FilesSmartCollection.MISSING_OCR -> doc.extractedText.isBlank() && docWithPages.pages.isNotEmpty()
        FilesSmartCollection.PENDING_REVIEW ->
            workflowStatus == DocumentWorkflowStatus.PENDING
        FilesSmartCollection.UPCOMING_DEADLINES -> {
            val rem = doc.reminderAt ?: return false
            rem >= nowMs - 24L * 60L * 60L * 1000L && rem <= nowMs + FOURTEEN_DAYS_MS
        }
        FilesSmartCollection.UNFILED -> doc.folderId == null
    }
}

fun computeSmartCollectionCounts(
    docs: List<DocumentWithPages>,
    statuses: Map<Long, DocumentWorkflowStatus>,
    nowMs: Long = System.currentTimeMillis()
): Map<FilesSmartCollection, Int> {
    val counts = mutableMapOf<FilesSmartCollection, Int>()
    FilesSmartCollection.entries.forEach { collection ->
        counts[collection] = if (collection == FilesSmartCollection.ALL) {
            docs.size
        } else {
            docs.count { d ->
                matchesSmartCollection(
                    docWithPages = d,
                    collection = collection,
                    workflowStatus = statuses[d.document.id] ?: DocumentWorkflowStatus.NONE,
                    nowMs = nowMs
                )
            }
        }
    }
    return counts
}

fun sortFoldersWithPins(
    folders: List<FolderEntity>,
    pinnedFolderIds: Set<Long>
): List<FolderEntity> {
    if (pinnedFolderIds.isEmpty()) return folders
    val pinned = folders.filter { it.id in pinnedFolderIds }
    val unpinned = folders.filterNot { it.id in pinnedFolderIds }
    return pinned + unpinned
}
