package com.example.scanner

import com.example.data.DocumentWithPages
import com.example.data.FolderEntity

private const val WEEK_MS = 7L * 24L * 60L * 60L * 1000L
private const val FOURTEEN_DAYS_MS = 14L * 24L * 60L * 60L * 1000L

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
