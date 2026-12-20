package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface ScanDao {
    // Documents
    @Transaction
    @Query("SELECT * FROM documents WHERE deletedAt IS NULL AND isLocked = 0 ORDER BY isPinned DESC, isFavorite DESC, updatedAt DESC")
    fun observeAllDocuments(): Flow<List<DocumentWithPages>>

    @Transaction
    @Query("SELECT * FROM documents WHERE deletedAt IS NULL AND isLocked = 1 ORDER BY updatedAt DESC")
    fun observeLockedDocuments(): Flow<List<DocumentWithPages>>

    @Transaction
    @Query("SELECT * FROM documents WHERE deletedAt IS NULL AND reminderAt IS NOT NULL ORDER BY reminderAt ASC")
    fun observeDocumentsWithReminders(): Flow<List<DocumentWithPages>>

    @Transaction
    @Query("SELECT * FROM documents WHERE deletedAt IS NULL ORDER BY updatedAt DESC")
    suspend fun getAllActiveDocumentsOnce(): List<DocumentWithPages>

    @Query("SELECT * FROM folders ORDER BY name ASC")
    suspend fun getAllFoldersOnce(): List<FolderEntity>

    @Transaction
    @Query("SELECT * FROM documents WHERE deletedAt IS NOT NULL ORDER BY deletedAt DESC")
    fun observeTrashedDocuments(): Flow<List<DocumentWithPages>>

    @Transaction
    @Query("SELECT * FROM documents WHERE deletedAt IS NOT NULL AND deletedAt <= :cutoffMs")
    suspend fun getExpiredTrashedDocuments(cutoffMs: Long): List<DocumentWithPages>

    @Transaction
    @Query("SELECT * FROM documents WHERE id = :documentId")
    fun observeDocumentById(documentId: Long): Flow<DocumentWithPages?>

    @Transaction
    @Query("SELECT * FROM documents WHERE id = :documentId")
    suspend fun getDocumentByIdOnce(documentId: Long): DocumentWithPages?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDocument(document: DocumentEntity): Long

    @Update
    suspend fun updateDocument(document: DocumentEntity)

    @Query("DELETE FROM documents WHERE id = :documentId")
    suspend fun deleteDocumentById(documentId: Long)

    @Query("UPDATE documents SET deletedAt = :deletedAt WHERE id = :documentId")
    suspend fun softDeleteDocument(documentId: Long, deletedAt: Long = System.currentTimeMillis())

    @Query("UPDATE documents SET deletedAt = NULL, updatedAt = :updatedAt WHERE id = :documentId")
    suspend fun restoreDocument(documentId: Long, updatedAt: Long = System.currentTimeMillis())

    @Query("UPDATE documents SET isLocked = :isLocked, updatedAt = :updatedAt WHERE id = :documentId")
    suspend fun setDocumentLocked(documentId: Long, isLocked: Boolean, updatedAt: Long = System.currentTimeMillis())

    @Query("UPDATE documents SET title = :title, updatedAt = :updatedAt WHERE id = :documentId")
    suspend fun renameDocument(documentId: Long, title: String, updatedAt: Long = System.currentTimeMillis())

    @Query("UPDATE documents SET categoryKey = :categoryKey, updatedAt = :updatedAt WHERE id = :documentId")
    suspend fun updateCategory(documentId: Long, categoryKey: String, updatedAt: Long = System.currentTimeMillis())

    @Query("UPDATE documents SET folderId = :folderId, updatedAt = :updatedAt WHERE id = :documentId")
    suspend fun moveDocumentToFolder(documentId: Long, folderId: Long?, updatedAt: Long = System.currentTimeMillis())

    @Query("UPDATE documents SET folderId = NULL WHERE folderId = :folderId")
    suspend fun clearFolderFromDocuments(folderId: Long)

    @Query("UPDATE documents SET watermarkText = :watermarkText, updatedAt = :updatedAt WHERE id = :documentId")
    suspend fun updateWatermark(documentId: Long, watermarkText: String, updatedAt: Long = System.currentTimeMillis())

    @Query("UPDATE documents SET extractedText = :text, updatedAt = :updatedAt WHERE id = :documentId")
    suspend fun updateExtractedText(documentId: Long, text: String, updatedAt: Long = System.currentTimeMillis())

    @Query("UPDATE documents SET tags = :tags, updatedAt = :updatedAt WHERE id = :documentId")
    suspend fun updateTags(documentId: Long, tags: String, updatedAt: Long = System.currentTimeMillis())

    @Query(
        "UPDATE documents SET receiptMerchant = :merchant, receiptDate = :dateText, receiptVat = :vat, " +
            "receiptTotal = :total, receiptCurrency = :currency, updatedAt = :updatedAt WHERE id = :documentId"
    )
    suspend fun updateReceiptData(
        documentId: Long,
        merchant: String,
        dateText: String,
        vat: String,
        total: String,
        currency: String,
        updatedAt: Long = System.currentTimeMillis()
    )

    @Query("UPDATE documents SET reminderAt = :reminderAt, reminderNote = :reminderNote, updatedAt = :updatedAt WHERE id = :documentId")
    suspend fun updateReminder(
        documentId: Long,
        reminderAt: Long?,
        reminderNote: String,
        updatedAt: Long = System.currentTimeMillis()
    )

    @Query("UPDATE documents SET isFavorite = :isFavorite, updatedAt = :updatedAt WHERE id = :documentId")
    suspend fun setFavorite(documentId: Long, isFavorite: Boolean, updatedAt: Long = System.currentTimeMillis())

    @Query("UPDATE documents SET isPinned = :isPinned, updatedAt = :updatedAt WHERE id = :documentId")
    suspend fun setPinned(documentId: Long, isPinned: Boolean, updatedAt: Long = System.currentTimeMillis())

    @Query("UPDATE documents SET updatedAt = :updatedAt WHERE id = :documentId")
    suspend fun touchDocument(documentId: Long, updatedAt: Long = System.currentTimeMillis())

    // Pages
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPage(page: PageEntity): Long

    @Update
    suspend fun updatePage(page: PageEntity)

    @Update
    suspend fun updatePages(pages: List<PageEntity>)

    @Query("DELETE FROM pages WHERE id = :pageId")
    suspend fun deletePageById(pageId: Long)

    @Query("SELECT * FROM pages WHERE id = :pageId")
    suspend fun getPageById(pageId: Long): PageEntity?

    @Query("SELECT MAX(pageIndex) FROM pages WHERE documentId = :documentId")
    suspend fun getMaxPageIndex(documentId: Long): Int?

    // Folders
    @Query("SELECT * FROM folders ORDER BY name ASC")
    fun observeFolders(): Flow<List<FolderEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFolder(folder: FolderEntity): Long

    @Query("DELETE FROM folders WHERE id = :folderId")
    suspend fun deleteFolderById(folderId: Long)

    // Signatures
    @Query("SELECT * FROM signatures ORDER BY createdAt DESC")
    fun observeSignatures(): Flow<List<SignatureEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSignature(signature: SignatureEntity): Long

    @Query("DELETE FROM signatures WHERE id = :signatureId")
    suspend fun deleteSignatureById(signatureId: Long)
}
