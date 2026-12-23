package com.example.data

import com.example.scanner.DocumentCategory
import com.example.scanner.DocumentImageProcessor
import com.example.scanner.DocumentQuad
import com.example.scanner.NormPoint
import com.example.scanner.ScanFilter
import kotlinx.coroutines.flow.Flow

class DocumentRepository(private val dao: ScanDao) {

    val allDocuments: Flow<List<DocumentWithPages>> = dao.observeAllDocuments()
    val lockedDocuments: Flow<List<DocumentWithPages>> = dao.observeLockedDocuments()
    val documentsWithReminders: Flow<List<DocumentWithPages>> = dao.observeDocumentsWithReminders()
    val trashedDocuments: Flow<List<DocumentWithPages>> = dao.observeTrashedDocuments()
    val allFolders: Flow<List<FolderEntity>> = dao.observeFolders()
    val allSignatures: Flow<List<SignatureEntity>> = dao.observeSignatures()

    fun observeDocument(documentId: Long): Flow<DocumentWithPages?> =
        dao.observeDocumentById(documentId)

    suspend fun getDocumentOnce(documentId: Long): DocumentWithPages? =
        dao.getDocumentByIdOnce(documentId)

    suspend fun createDocumentWithPages(
        title: String,
        category: DocumentCategory,
        pages: List<SavedPageInput>,
        folderId: Long? = null,
        tags: List<String> = emptyList()
    ): Long {
        val now = System.currentTimeMillis()
        val cleanedTags = tags.map { it.trim().replace(",", "") }.filter { it.isNotEmpty() }.distinct().joinToString(",")
        val docId = dao.insertDocument(
            DocumentEntity(
                title = title.ifBlank { "Belge" },
                categoryKey = category.key,
                folderId = folderId,
                tags = cleanedTags,
                isFavorite = false,
                createdAt = now,
                updatedAt = now
            )
        )
        pages.forEachIndexed { index, input ->
            dao.insertPage(input.toEntity(documentId = docId, pageIndex = index))
        }
        return docId
    }

    suspend fun appendPagesToDocument(
        documentId: Long,
        pages: List<SavedPageInput>
    ) {
        val startIndex = (dao.getMaxPageIndex(documentId) ?: -1) + 1
        pages.forEachIndexed { idx, input ->
            dao.insertPage(input.toEntity(documentId = documentId, pageIndex = startIndex + idx))
        }
        dao.touchDocument(documentId)
    }

    suspend fun updateExistingPage(
        pageId: Long,
        processedPath: String,
        quad: DocumentQuad,
        rotationDegrees: Int,
        filter: ScanFilter,
        brightness: Float,
        contrast: Float,
        aiDetected: Boolean
    ) {
        val existing = dao.getPageById(pageId) ?: return
        val oldProcessed = existing.processedPath
        dao.updatePage(
            existing.copy(
                processedPath = processedPath,
                filterName = filter.name,
                brightness = brightness,
                contrast = contrast,
                rotationDegrees = rotationDegrees,
                quadTopLeftX = quad.topLeft.x,
                quadTopLeftY = quad.topLeft.y,
                quadTopRightX = quad.topRight.x,
                quadTopRightY = quad.topRight.y,
                quadBottomRightX = quad.bottomRight.x,
                quadBottomRightY = quad.bottomRight.y,
                quadBottomLeftX = quad.bottomLeft.x,
                quadBottomLeftY = quad.bottomLeft.y,
                aiDetected = aiDetected
            )
        )
        if (oldProcessed != processedPath) {
            DocumentImageProcessor.deleteFileQuietly(oldProcessed)
        }
        dao.touchDocument(existing.documentId)
    }

    suspend fun renameDocument(documentId: Long, title: String) {
        dao.renameDocument(documentId, title.trim().ifBlank { "Belge" })
    }

    suspend fun updateCategory(documentId: Long, category: DocumentCategory) {
        dao.updateCategory(documentId, category.key)
    }

    suspend fun moveDocumentToFolder(documentId: Long, folderId: Long?) {
        dao.moveDocumentToFolder(documentId, folderId)
    }

    suspend fun updateWatermark(documentId: Long, watermarkText: String) {
        dao.updateWatermark(documentId, watermarkText.trim())
    }

    suspend fun updateExtractedText(documentId: Long, text: String) {
        dao.updateExtractedText(documentId, text)
    }

    suspend fun updateTags(documentId: Long, tags: List<String>) {
        val cleaned = tags.map { it.trim().replace(",", "") }.filter { it.isNotEmpty() }.distinct().joinToString(",")
        dao.updateTags(documentId, cleaned)
    }

    suspend fun updateReceiptData(
        documentId: Long,
        merchant: String,
        dateText: String,
        vat: String,
        total: String,
        currency: String
    ) {
        dao.updateReceiptData(
            documentId = documentId,
            merchant = merchant.trim(),
            dateText = dateText.trim(),
            vat = vat.trim(),
            total = total.trim(),
            currency = currency.trim().ifBlank { "TL" }
        )
    }

    suspend fun updateReminder(documentId: Long, reminderAt: Long?, note: String) {
        dao.updateReminder(
            documentId = documentId,
            reminderAt = reminderAt,
            reminderNote = note.trim()
        )
    }

    suspend fun toggleFavorite(documentId: Long, isFavorite: Boolean) {
        dao.setFavorite(documentId, isFavorite)
    }

    suspend fun togglePin(documentId: Long, isPinned: Boolean) {
        dao.setPinned(documentId, isPinned)
    }

    suspend fun replacePageWithSplitPages(
        documentId: Long,
        targetPageId: Long,
        leftPage: SavedPageInput,
        rightPage: SavedPageInput
    ) {
        val doc = dao.getDocumentByIdOnce(documentId) ?: return
        val sorted = doc.sortedPages
        val targetIdx = sorted.indexOfFirst { it.id == targetPageId }
        if (targetIdx < 0) return
        val oldTarget = sorted[targetIdx]

        // Shift pages after targetIdx by +1
        val shifted = sorted.drop(targetIdx + 1).map { it.copy(pageIndex = it.pageIndex + 1) }
        if (shifted.isNotEmpty()) {
            dao.updatePages(shifted)
        }

        // Update existing page in place as left page
        dao.updatePage(
            oldTarget.copy(
                pageIndex = targetIdx,
                originalPath = leftPage.originalPath,
                processedPath = leftPage.processedPath,
                filterName = leftPage.filter.name,
                brightness = leftPage.brightness,
                contrast = leftPage.contrast,
                rotationDegrees = leftPage.rotationDegrees,
                quadTopLeftX = leftPage.quad.topLeft.x,
                quadTopLeftY = leftPage.quad.topLeft.y,
                quadTopRightX = leftPage.quad.topRight.x,
                quadTopRightY = leftPage.quad.topRight.y,
                quadBottomRightX = leftPage.quad.bottomRight.x,
                quadBottomRightY = leftPage.quad.bottomRight.y,
                quadBottomLeftX = leftPage.quad.bottomLeft.x,
                quadBottomLeftY = leftPage.quad.bottomLeft.y,
                aiDetected = leftPage.aiDetected
            )
        )
        // Insert right page immediately after
        dao.insertPage(rightPage.toEntity(documentId = documentId, pageIndex = targetIdx + 1))

        if (oldTarget.processedPath != leftPage.processedPath) {
            DocumentImageProcessor.deleteFileQuietly(oldTarget.processedPath)
        }
        if (oldTarget.originalPath != oldTarget.processedPath && oldTarget.originalPath != leftPage.originalPath) {
            DocumentImageProcessor.deleteFileQuietly(oldTarget.originalPath)
        }
        dao.touchDocument(documentId)
    }

    suspend fun createFolder(name: String, colorHex: String = "#0F766E"): Long =
        dao.insertFolder(FolderEntity(name = name.trim().ifBlank { "Klasör" }, colorHex = colorHex))

    suspend fun deleteFolder(folderId: Long) {
        dao.clearFolderFromDocuments(folderId)
        dao.deleteFolderById(folderId)
    }

    suspend fun saveSignature(label: String, imagePath: String): Long =
        dao.insertSignature(SignatureEntity(label = label.trim().ifBlank { "İmza" }, imagePath = imagePath))

    suspend fun deleteSignature(signature: SignatureEntity) {
        dao.deleteSignatureById(signature.id)
        DocumentImageProcessor.deleteFileQuietly(signature.imagePath)
    }

    suspend fun reorderPages(documentId: Long, reordered: List<PageEntity>) {
        val updated = reordered.mapIndexed { idx, page ->
            page.copy(pageIndex = idx)
        }
        dao.updatePages(updated)
        dao.touchDocument(documentId)
    }

    suspend fun deletePage(page: PageEntity): Boolean {
        dao.deletePageById(page.id)
        DocumentImageProcessor.deleteFileQuietly(page.processedPath)
        if (page.originalPath != page.processedPath) {
            DocumentImageProcessor.deleteFileQuietly(page.originalPath)
        }
        val remaining = dao.getDocumentByIdOnce(page.documentId)
        if (remaining == null || remaining.pages.isEmpty()) {
            dao.deleteDocumentById(page.documentId)
            return true // document removed because last page was deleted
        } else {
            reorderPages(page.documentId, remaining.sortedPages)
            return false
        }
    }

    /**
     * Moves or copies [page] into [targetDocumentId].
     * Returns true if [move] was true and the source document became empty and was removed.
     */
    suspend fun transferPageToDocument(
        page: PageEntity,
        targetDocumentId: Long,
        move: Boolean,
        copiedOriginalPath: String? = null,
        copiedProcessedPath: String? = null
    ): Boolean {
        if (page.documentId == targetDocumentId) return false
        val targetDoc = dao.getDocumentByIdOnce(targetDocumentId) ?: return false
        val startIndex = (dao.getMaxPageIndex(targetDocumentId) ?: -1) + 1
        dao.insertPage(
            page.copy(
                id = 0L,
                documentId = targetDoc.document.id,
                pageIndex = startIndex,
                originalPath = copiedOriginalPath ?: page.originalPath,
                processedPath = copiedProcessedPath ?: page.processedPath
            )
        )
        dao.touchDocument(targetDoc.document.id)

        if (move) {
            dao.deletePageById(page.id)
            val remaining = dao.getDocumentByIdOnce(page.documentId)
            if (remaining == null || remaining.pages.isEmpty()) {
                dao.deleteDocumentById(page.documentId)
                return true
            } else {
                reorderPages(page.documentId, remaining.sortedPages)
            }
        }
        return false
    }

    suspend fun moveToTrash(documentId: Long) {
        dao.softDeleteDocument(documentId, System.currentTimeMillis())
    }

    suspend fun restoreFromTrash(documentId: Long) {
        dao.restoreDocument(documentId, System.currentTimeMillis())
    }

    suspend fun deleteDocument(docWithPages: DocumentWithPages) {
        moveToTrash(docWithPages.document.id)
    }

    suspend fun permanentlyDeleteDocument(docWithPages: DocumentWithPages) {
        docWithPages.pages.forEach { page ->
            DocumentImageProcessor.deleteFileQuietly(page.processedPath)
            if (page.originalPath != page.processedPath) {
                DocumentImageProcessor.deleteFileQuietly(page.originalPath)
            }
        }
        dao.deleteDocumentById(docWithPages.document.id)
    }

    suspend fun emptyTrash(trashedDocs: List<DocumentWithPages>) {
        trashedDocs.forEach { permanentlyDeleteDocument(it) }
    }

    suspend fun purgeExpiredTrash(retentionMs: Long = 30L * 24L * 60L * 60L * 1000L): Int {
        val cutoff = System.currentTimeMillis() - retentionMs
        val expired = dao.getExpiredTrashedDocuments(cutoff)
        expired.forEach { permanentlyDeleteDocument(it) }
        return expired.size
    }

    suspend fun setDocumentLocked(documentId: Long, isLocked: Boolean) {
        dao.setDocumentLocked(documentId, isLocked, System.currentTimeMillis())
    }

    suspend fun updatePagePaths(page: PageEntity, newOriginalPath: String, newProcessedPath: String) {
        dao.updatePage(page.copy(originalPath = newOriginalPath, processedPath = newProcessedPath))
    }

    suspend fun getAllActiveDocumentsOnce(): List<DocumentWithPages> =
        dao.getAllActiveDocumentsOnce()

    suspend fun getAllFoldersOnce(): List<FolderEntity> =
        dao.getAllFoldersOnce()

    suspend fun insertRestoredDocument(
        document: DocumentEntity,
        pages: List<PageEntity>
    ): Long {
        val newDocId = dao.insertDocument(document.copy(id = 0L))
        pages.forEachIndexed { idx, p ->
            dao.insertPage(p.copy(id = 0L, documentId = newDocId, pageIndex = idx))
        }
        return newDocId
    }
}

data class SavedPageInput(
    val originalPath: String,
    val processedPath: String,
    val quad: DocumentQuad,
    val rotationDegrees: Int,
    val filter: ScanFilter,
    val brightness: Float,
    val contrast: Float,
    val aiDetected: Boolean
) {
    fun toEntity(documentId: Long, pageIndex: Int): PageEntity = PageEntity(
        documentId = documentId,
        pageIndex = pageIndex,
        originalPath = originalPath,
        processedPath = processedPath,
        filterName = filter.name,
        brightness = brightness,
        contrast = contrast,
        rotationDegrees = rotationDegrees,
        quadTopLeftX = quad.topLeft.x,
        quadTopLeftY = quad.topLeft.y,
        quadTopRightX = quad.topRight.x,
        quadTopRightY = quad.topRight.y,
        quadBottomRightX = quad.bottomRight.x,
        quadBottomRightY = quad.bottomRight.y,
        quadBottomLeftX = quad.bottomLeft.x,
        quadBottomLeftY = quad.bottomLeft.y,
        aiDetected = aiDetected
    )
}

fun PageEntity.toQuad(): DocumentQuad = DocumentQuad(
    topLeft = NormPoint(quadTopLeftX, quadTopLeftY),
    topRight = NormPoint(quadTopRightX, quadTopRightY),
    bottomRight = NormPoint(quadBottomRightX, quadBottomRightY),
    bottomLeft = NormPoint(quadBottomLeftX, quadBottomLeftY)
).coerceInBounds()
