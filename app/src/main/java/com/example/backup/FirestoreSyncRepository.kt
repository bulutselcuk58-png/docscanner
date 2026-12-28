package com.example.backup

import android.content.Context
import android.graphics.Bitmap
import android.util.Base64
import com.example.R
import com.example.core.CrashGuard
import com.example.data.DocumentEntity
import com.example.data.DocumentRepository
import com.example.data.DocumentWithPages
import com.example.data.FolderEntity
import com.example.data.PageEntity
import com.example.scanner.DocumentCategory
import com.example.scanner.DocumentImageProcessor
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

class FirestoreSyncRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
    private val appContext: Context
) {
    // CRITICAL: Always initialize with R.string.firestore_database_id
    constructor(context: Context) : this(
        db = FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        ),
        auth = Firebase.auth,
        appContext = context.applicationContext
    )

    private val syncPrefs by lazy {
        appContext.getSharedPreferences("belgetara_firestore_sync_map", Context.MODE_PRIVATE)
    }

    private fun requireAuthenticatedUid(expectedUid: String? = null): String {
        val currentUid = auth.currentUser?.uid
        if (currentUid.isNullOrBlank()) {
            throw IllegalStateException("Bulut senkronizasyonu için Google hesabıyla giriş yapmalısınız.")
        }
        if (!expectedUid.isNullOrBlank() && currentUid != expectedUid) {
            throw IllegalStateException("Aktif Google hesabı değişti; senkronizasyon iptal edildi.")
        }
        return currentUid
    }

    fun observeCloudDocuments(userId: String): Flow<List<CloudDocument>> = flow {
        val uid = requireAuthenticatedUid(userId)
        val path = "users/$uid/cloud_documents"
        emitAll(
            db.collection("users").document(uid).collection("cloud_documents")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        CloudDocument::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.clientUpdatedAt }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw (firestoreError ?: error)
                }
        )
    }

    fun observeCloudFolders(userId: String): Flow<List<CloudFolder>> = flow {
        val uid = requireAuthenticatedUid(userId)
        val path = "users/$uid/cloud_folders"
        emitAll(
            db.collection("users").document(uid).collection("cloud_folders")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        CloudFolder::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedBy { it.name.lowercase() }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw (firestoreError ?: error)
                }
        )
    }

    suspend fun syncUpToFirestore(
        userId: String,
        documents: List<DocumentWithPages>,
        folders: List<FolderEntity>
    ): Result<CloudSyncUploadReport> {
        var currentPath = "users/$userId/cloud_documents"
        var currentOp = OperationType.WRITE
        return try {
            val uid = requireAuthenticatedUid(userId)
            val userDoc = db.collection("users").document(uid)
            val foldersCol = userDoc.collection("cloud_folders")
            val docsCol = userDoc.collection("cloud_documents")
            val pagesCol = userDoc.collection("cloud_pages")

            currentPath = foldersCol.path
            currentOp = OperationType.LIST
            val existingFolders = foldersCol.get().await()
                .toObjects(CloudFolder::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            val existingFolderIds = existingFolders.map { it.id }.toSet()

            currentPath = docsCol.path
            val existingDocs = docsCol.get().await()
                .toObjects(CloudDocument::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            val existingDocIds = existingDocs.map { it.id }.toSet()

            // 1. Sync Folders first so folderSyncId exists() rule checks succeed on documents
            val localFolderToSyncId = mutableMapOf<Long, String>()
            var syncedFolders = 0
            for (folder in folders) {
                val syncId = resolveFolderSyncId(uid, folder, existingFolders)
                localFolderToSyncId[folder.id] = syncId
                val folderRef = foldersCol.document(syncId)
                currentPath = folderRef.path

                val safeName = folder.name.trim().take(80).ifBlank { "Klasör" }
                val safeColor = folder.colorHex.trim().take(16).ifBlank { "#0F766E" }

                if (syncId in existingFolderIds) {
                    currentOp = OperationType.UPDATE
                    folderRef.update(
                        mapOf(
                            "name" to safeName,
                            "colorHex" to safeColor,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                } else {
                    currentOp = OperationType.CREATE
                    folderRef.set(
                        mapOf(
                            "userId" to uid,
                            "name" to safeName,
                            "colorHex" to safeColor,
                            "clientCreatedAt" to folder.createdAt.coerceAtLeast(0L),
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
                syncedFolders++
            }

            // 2. Sync Documents & Pages
            var syncedDocuments = 0
            var syncedPages = 0
            var skippedLockedImages = 0

            for (docWithPages in documents) {
                val d = docWithPages.document
                val docSyncId = resolveDocumentSyncId(uid, d, existingDocs)
                val docRef = docsCol.document(docSyncId)
                currentPath = docRef.path

                val mappedFolderSyncId = d.folderId?.let { localFolderToSyncId[it] }
                val safeTitle = d.title.trim().take(160).ifBlank { "Belge" }
                val safeCategory = d.categoryKey.trim().take(32).ifBlank { "OTHER" }
                val safeWatermark = d.watermarkText.trim().take(200)
                val safeExtracted = d.extractedText.take(50_000)
                val safeTags = d.tagList.map { it.take(40) }.filter { it.isNotEmpty() }.take(20)
                val safeMerchant = d.receiptMerchant.trim().take(120)
                val safeDate = d.receiptDate.trim().take(40)
                val safeVat = d.receiptVat.trim().take(40)
                val safeTotal = d.receiptTotal.trim().take(40)
                val safeCurrency = d.receiptCurrency.trim().take(16).ifBlank { "TL" }
                val safeReminderNote = d.reminderNote.trim().take(300)
                val sortedPages = docWithPages.sortedPages.take(200)
                val pageCountLong = sortedPages.size.toLong()
                val safeCreatedAt = d.createdAt.coerceAtLeast(0L)
                val safeUpdatedAt = d.updatedAt.coerceAtLeast(0L)

                if (docSyncId in existingDocIds) {
                    currentOp = OperationType.UPDATE
                    val updatePayload = mutableMapOf<String, Any>(
                        "title" to safeTitle,
                        "categoryKey" to safeCategory,
                        "folderSyncId" to (mappedFolderSyncId ?: FieldValue.delete()),
                        "watermarkText" to safeWatermark,
                        "extractedText" to safeExtracted,
                        "tags" to safeTags,
                        "receiptMerchant" to safeMerchant,
                        "receiptDate" to safeDate,
                        "receiptVat" to safeVat,
                        "receiptTotal" to safeTotal,
                        "receiptCurrency" to safeCurrency,
                        "reminderAt" to (d.reminderAt?.coerceAtLeast(0L) ?: FieldValue.delete()),
                        "reminderNote" to safeReminderNote,
                        "favorite" to d.isFavorite,
                        "pinned" to d.isPinned,
                        "locked" to d.isLocked,
                        "pageCount" to pageCountLong,
                        "deletedAt" to (d.deletedAt?.coerceAtLeast(0L) ?: FieldValue.delete()),
                        "clientUpdatedAt" to safeUpdatedAt,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                    docRef.update(updatePayload).await()
                } else {
                    currentOp = OperationType.CREATE
                    val rawCreate = mapOf<String, Any?>(
                        "userId" to uid,
                        "title" to safeTitle,
                        "categoryKey" to safeCategory,
                        "folderSyncId" to mappedFolderSyncId,
                        "watermarkText" to safeWatermark,
                        "extractedText" to safeExtracted,
                        "tags" to safeTags,
                        "receiptMerchant" to safeMerchant,
                        "receiptDate" to safeDate,
                        "receiptVat" to safeVat,
                        "receiptTotal" to safeTotal,
                        "receiptCurrency" to safeCurrency,
                        "reminderAt" to d.reminderAt?.coerceAtLeast(0L),
                        "reminderNote" to safeReminderNote,
                        "favorite" to d.isFavorite,
                        "pinned" to d.isPinned,
                        "locked" to d.isLocked,
                        "pageCount" to pageCountLong,
                        "deletedAt" to d.deletedAt?.coerceAtLeast(0L),
                        "clientCreatedAt" to safeCreatedAt,
                        "clientUpdatedAt" to safeUpdatedAt,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                    @Suppress("UNCHECKED_CAST")
                    val filteredCreate = rawCreate.filterValues { it != null } as Map<String, Any>
                    docRef.set(filteredCreate).await()
                }
                syncedDocuments++

                // Query existing pages for this doc so we update in-place & clean stale pages
                currentPath = pagesCol.path
                currentOp = OperationType.LIST
                val existingPagesSnap = pagesCol.whereEqualTo("docSyncId", docSyncId).get().await()
                val existingPageIds = existingPagesSnap.documents.map { it.id }.toSet()
                val keptPageIds = mutableSetOf<String>()

                for ((idx, page) in sortedPages.withIndex()) {
                    val pageSyncId = buildPageSyncId(docSyncId, idx)
                    keptPageIds.add(pageSyncId)
                    val pageRef = pagesCol.document(pageSyncId)
                    currentPath = pageRef.path

                    val encodedImage: String? = if (d.isLocked) {
                        skippedLockedImages++
                        null
                    } else {
                        withContext(Dispatchers.IO) {
                            encodeImageForFirestore(page.processedPath)
                        }
                    }

                    val safeFilter = page.filterName.trim().take(32).ifBlank { "AUTO" }
                    val safeBrightness = page.brightness.toDouble().coerceIn(-1.0, 1.0)
                    val safeContrast = page.contrast.toDouble().coerceIn(0.0, 5.0)
                    val safeRotation = ((page.rotationDegrees % 360) + 360) % 360

                    if (pageSyncId in existingPageIds) {
                        currentOp = OperationType.UPDATE
                        val updatePagePayload = mutableMapOf<String, Any>(
                            "pageIndex" to idx.toLong(),
                            "filterName" to safeFilter,
                            "brightness" to safeBrightness,
                            "contrast" to safeContrast,
                            "rotationDegrees" to safeRotation.toLong(),
                            "quadTopLeftX" to page.quadTopLeftX.toDouble().coerceIn(0.0, 1.0),
                            "quadTopLeftY" to page.quadTopLeftY.toDouble().coerceIn(0.0, 1.0),
                            "quadTopRightX" to page.quadTopRightX.toDouble().coerceIn(0.0, 1.0),
                            "quadTopRightY" to page.quadTopRightY.toDouble().coerceIn(0.0, 1.0),
                            "quadBottomRightX" to page.quadBottomRightX.toDouble().coerceIn(0.0, 1.0),
                            "quadBottomRightY" to page.quadBottomRightY.toDouble().coerceIn(0.0, 1.0),
                            "quadBottomLeftX" to page.quadBottomLeftX.toDouble().coerceIn(0.0, 1.0),
                            "quadBottomLeftY" to page.quadBottomLeftY.toDouble().coerceIn(0.0, 1.0),
                            "aiDetected" to page.aiDetected,
                            "imageBase64" to (encodedImage ?: FieldValue.delete()),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                        pageRef.update(updatePagePayload).await()
                    } else {
                        currentOp = OperationType.CREATE
                        val rawCreatePage = mapOf<String, Any?>(
                            "userId" to uid,
                            "docSyncId" to docSyncId,
                            "pageIndex" to idx.toLong(),
                            "filterName" to safeFilter,
                            "brightness" to safeBrightness,
                            "contrast" to safeContrast,
                            "rotationDegrees" to safeRotation.toLong(),
                            "quadTopLeftX" to page.quadTopLeftX.toDouble().coerceIn(0.0, 1.0),
                            "quadTopLeftY" to page.quadTopLeftY.toDouble().coerceIn(0.0, 1.0),
                            "quadTopRightX" to page.quadTopRightX.toDouble().coerceIn(0.0, 1.0),
                            "quadTopRightY" to page.quadTopRightY.toDouble().coerceIn(0.0, 1.0),
                            "quadBottomRightX" to page.quadBottomRightX.toDouble().coerceIn(0.0, 1.0),
                            "quadBottomRightY" to page.quadBottomRightY.toDouble().coerceIn(0.0, 1.0),
                            "quadBottomLeftX" to page.quadBottomLeftX.toDouble().coerceIn(0.0, 1.0),
                            "quadBottomLeftY" to page.quadBottomLeftY.toDouble().coerceIn(0.0, 1.0),
                            "aiDetected" to page.aiDetected,
                            "imageBase64" to encodedImage,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                        @Suppress("UNCHECKED_CAST")
                        val filteredPageCreate = rawCreatePage.filterValues { it != null } as Map<String, Any>
                        pageRef.set(filteredPageCreate).await()
                    }
                    syncedPages++
                }

                // Clean up obsolete pages if document now has fewer pages
                for (staleId in (existingPageIds - keptPageIds)) {
                    val staleRef = pagesCol.document(staleId)
                    currentPath = staleRef.path
                    currentOp = OperationType.DELETE
                    staleRef.delete().await()
                }
            }

            Result.success(
                CloudSyncUploadReport(
                    syncedFolders = syncedFolders,
                    syncedDocuments = syncedDocuments,
                    syncedPages = syncedPages,
                    skippedLockedImages = skippedLockedImages
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, currentOp, currentPath)
            Result.failure(e)
        }
    }

    suspend fun restoreFromFirestore(
        userId: String,
        repository: DocumentRepository
    ): Result<CloudSyncRestoreReport> {
        var currentPath = "users/$userId/cloud_documents"
        var currentOp = OperationType.LIST
        return try {
            val uid = requireAuthenticatedUid(userId)
            val userDoc = db.collection("users").document(uid)

            currentPath = userDoc.collection("cloud_folders").path
            val cloudFolders = userDoc.collection("cloud_folders").get().await()
                .toObjects(CloudFolder::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)

            currentPath = userDoc.collection("cloud_documents").path
            val cloudDocs = userDoc.collection("cloud_documents").get().await()
                .toObjects(CloudDocument::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)

            currentPath = userDoc.collection("cloud_pages").path
            val cloudPages = userDoc.collection("cloud_pages").get().await()
                .toObjects(CloudPage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            val pagesByDocSyncId = cloudPages.groupBy { it.docSyncId }

            val localFolders = repository.getAllFoldersOnce().toMutableList()
            val cloudToLocalFolderId = mutableMapOf<String, Long>()
            var restoredFolders = 0

            for (cf in cloudFolders) {
                val mappedLocalId = findLocalFolderId(uid, cf, localFolders)
                if (mappedLocalId != null) {
                    cloudToLocalFolderId[cf.id] = mappedLocalId
                    saveFolderMapping(uid, mappedLocalId, cf.id)
                } else {
                    val createdId = repository.createFolder(cf.name, cf.colorHex)
                    cloudToLocalFolderId[cf.id] = createdId
                    saveFolderMapping(uid, createdId, cf.id)
                    localFolders.add(
                        FolderEntity(
                            id = createdId,
                            name = cf.name,
                            colorHex = cf.colorHex,
                            createdAt = cf.clientCreatedAt.takeIf { it > 0L } ?: System.currentTimeMillis()
                        )
                    )
                    restoredFolders++
                }
            }

            val localDocs = repository.getAllActiveDocumentsOnce()
            var restoredDocuments = 0
            var updatedDocuments = 0
            var restoredPages = 0

            for (cd in cloudDocs) {
                if (cd.deletedAt != null) continue
                val existingLocal = findLocalDocument(uid, cd, localDocs)
                val targetFolderId = cd.folderSyncId?.let { cloudToLocalFolderId[it] }

                if (existingLocal != null) {
                    saveDocumentMapping(uid, existingLocal.document.id, cd.id)
                    if (cd.clientUpdatedAt > existingLocal.document.updatedAt) {
                        val localId = existingLocal.document.id
                        repository.renameDocument(localId, cd.title)
                        val category = DocumentCategory.entries.firstOrNull {
                            it.key.equals(cd.categoryKey, ignoreCase = true)
                        } ?: DocumentCategory.OTHER
                        repository.updateCategory(localId, category)
                        repository.moveDocumentToFolder(localId, targetFolderId)
                        repository.updateWatermark(localId, cd.watermarkText)
                        repository.updateExtractedText(localId, cd.extractedText)
                        repository.updateTags(localId, cd.tags)
                        repository.updateReceiptData(
                            documentId = localId,
                            merchant = cd.receiptMerchant,
                            dateText = cd.receiptDate,
                            vat = cd.receiptVat,
                            total = cd.receiptTotal,
                            currency = cd.receiptCurrency
                        )
                        repository.updateReminder(localId, cd.reminderAt, cd.reminderNote)
                        repository.toggleFavorite(localId, cd.favorite)
                        repository.togglePin(localId, cd.pinned)
                        updatedDocuments++
                    }
                    continue
                }

                // Document doesn't exist locally -> restore metadata & image pages
                val docPages = (pagesByDocSyncId[cd.id] ?: emptyList()).sortedBy { it.pageIndex }
                val restoredPageEntities = withContext(Dispatchers.IO) {
                    val scansDir = DocumentImageProcessor.getScansDir(appContext)
                    docPages.mapIndexedNotNull { idx, cp ->
                        val b64 = cp.imageBase64 ?: return@mapIndexedNotNull null
                        val savedFile = decodeImageFromFirestore(scansDir, b64) ?: return@mapIndexedNotNull null
                        PageEntity(
                            documentId = 0L,
                            pageIndex = idx,
                            originalPath = savedFile.absolutePath,
                            processedPath = savedFile.absolutePath,
                            filterName = cp.filterName,
                            brightness = cp.brightness.toFloat(),
                            contrast = cp.contrast.toFloat(),
                            rotationDegrees = cp.rotationDegrees.toInt(),
                            quadTopLeftX = cp.quadTopLeftX.toFloat(),
                            quadTopLeftY = cp.quadTopLeftY.toFloat(),
                            quadTopRightX = cp.quadTopRightX.toFloat(),
                            quadTopRightY = cp.quadTopRightY.toFloat(),
                            quadBottomRightX = cp.quadBottomRightX.toFloat(),
                            quadBottomRightY = cp.quadBottomRightY.toFloat(),
                            quadBottomLeftX = cp.quadBottomLeftX.toFloat(),
                            quadBottomLeftY = cp.quadBottomLeftY.toFloat(),
                            aiDetected = cp.aiDetected,
                            createdAt = cd.clientCreatedAt.takeIf { it > 0L } ?: System.currentTimeMillis()
                        )
                    }
                }

                if (restoredPageEntities.isNotEmpty() || !cd.locked) {
                    val docEntity = DocumentEntity(
                        title = cd.title.ifBlank { "Belge" },
                        categoryKey = cd.categoryKey.ifBlank { "OTHER" },
                        folderId = targetFolderId,
                        watermarkText = cd.watermarkText,
                        extractedText = cd.extractedText,
                        tags = cd.tags.joinToString(","),
                        receiptMerchant = cd.receiptMerchant,
                        receiptDate = cd.receiptDate,
                        receiptVat = cd.receiptVat,
                        receiptTotal = cd.receiptTotal,
                        receiptCurrency = cd.receiptCurrency.ifBlank { "TL" },
                        reminderAt = cd.reminderAt,
                        reminderNote = cd.reminderNote,
                        isFavorite = cd.favorite,
                        isPinned = cd.pinned,
                        isLocked = false,
                        deletedAt = null,
                        createdAt = cd.clientCreatedAt.takeIf { it > 0L } ?: System.currentTimeMillis(),
                        updatedAt = cd.clientUpdatedAt.takeIf { it > 0L } ?: System.currentTimeMillis()
                    )
                    val newLocalId = repository.insertRestoredDocument(docEntity, restoredPageEntities)
                    saveDocumentMapping(uid, newLocalId, cd.id)
                    restoredDocuments++
                    restoredPages += restoredPageEntities.size
                }
            }

            Result.success(
                CloudSyncRestoreReport(
                    restoredFolders = restoredFolders,
                    restoredDocuments = restoredDocuments,
                    updatedDocuments = updatedDocuments,
                    restoredPages = restoredPages
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, currentOp, currentPath)
            Result.failure(e)
        }
    }

    suspend fun restoreSingleDocument(
        userId: String,
        docSyncId: String,
        repository: DocumentRepository
    ): Result<CloudSyncRestoreReport> {
        var currentPath = "users/$userId/cloud_documents/$docSyncId"
        var currentOp = OperationType.GET
        return try {
            val uid = requireAuthenticatedUid(userId)
            require(docSyncId.isNotBlank()) { "Geçersiz bulut belge kimliği" }
            val userDoc = db.collection("users").document(uid)

            val docSnap = userDoc.collection("cloud_documents").document(docSyncId).get().await()
            val cd = docSnap.toObject(CloudDocument::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                ?: throw IllegalStateException("Bulut belgesi bulunamadı.")
            if (cd.deletedAt != null) {
                throw IllegalStateException("Bu belge bulutta silinmiş olarak işaretli.")
            }

            var targetFolderId: Long? = null
            var restoredFolders = 0
            val folderSyncId = cd.folderSyncId
            if (!folderSyncId.isNullOrBlank()) {
                val folderRef = userDoc.collection("cloud_folders").document(folderSyncId)
                currentPath = folderRef.path
                currentOp = OperationType.GET
                val cf = folderRef.get().await()
                    .toObject(CloudFolder::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                if (cf != null) {
                    val localFolders = repository.getAllFoldersOnce()
                    val existingFolderId = findLocalFolderId(uid, cf, localFolders)
                    targetFolderId = if (existingFolderId != null) {
                        saveFolderMapping(uid, existingFolderId, cf.id)
                        existingFolderId
                    } else {
                        val createdId = repository.createFolder(cf.name, cf.colorHex)
                        saveFolderMapping(uid, createdId, cf.id)
                        restoredFolders = 1
                        createdId
                    }
                }
            }

            val localDocs = repository.getAllActiveDocumentsOnce()
            val existingLocal = findLocalDocument(uid, cd, localDocs)
            if (existingLocal != null) {
                val localId = existingLocal.document.id
                saveDocumentMapping(uid, localId, cd.id)
                repository.renameDocument(localId, cd.title)
                val category = DocumentCategory.entries.firstOrNull {
                    it.key.equals(cd.categoryKey, ignoreCase = true)
                } ?: DocumentCategory.OTHER
                repository.updateCategory(localId, category)
                repository.moveDocumentToFolder(localId, targetFolderId)
                repository.updateWatermark(localId, cd.watermarkText)
                repository.updateExtractedText(localId, cd.extractedText)
                repository.updateTags(localId, cd.tags)
                repository.updateReceiptData(
                    documentId = localId,
                    merchant = cd.receiptMerchant,
                    dateText = cd.receiptDate,
                    vat = cd.receiptVat,
                    total = cd.receiptTotal,
                    currency = cd.receiptCurrency
                )
                repository.updateReminder(localId, cd.reminderAt, cd.reminderNote)
                repository.toggleFavorite(localId, cd.favorite)
                repository.togglePin(localId, cd.pinned)
                return Result.success(
                    CloudSyncRestoreReport(
                        restoredFolders = restoredFolders,
                        restoredDocuments = 0,
                        updatedDocuments = 1,
                        restoredPages = 0
                    )
                )
            }

            val pagesCol = userDoc.collection("cloud_pages")
            currentPath = pagesCol.path
            currentOp = OperationType.LIST
            val docPages = pagesCol.whereEqualTo("docSyncId", cd.id).get().await()
                .toObjects(CloudPage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                .sortedBy { it.pageIndex }

            val restoredPageEntities = withContext(Dispatchers.IO) {
                val scansDir = DocumentImageProcessor.getScansDir(appContext)
                docPages.mapIndexedNotNull { idx, cp ->
                    val b64 = cp.imageBase64 ?: return@mapIndexedNotNull null
                    val savedFile = decodeImageFromFirestore(scansDir, b64) ?: return@mapIndexedNotNull null
                    PageEntity(
                        documentId = 0L,
                        pageIndex = idx,
                        originalPath = savedFile.absolutePath,
                        processedPath = savedFile.absolutePath,
                        filterName = cp.filterName,
                        brightness = cp.brightness.toFloat(),
                        contrast = cp.contrast.toFloat(),
                        rotationDegrees = cp.rotationDegrees.toInt(),
                        quadTopLeftX = cp.quadTopLeftX.toFloat(),
                        quadTopLeftY = cp.quadTopLeftY.toFloat(),
                        quadTopRightX = cp.quadTopRightX.toFloat(),
                        quadTopRightY = cp.quadTopRightY.toFloat(),
                        quadBottomRightX = cp.quadBottomRightX.toFloat(),
                        quadBottomRightY = cp.quadBottomRightY.toFloat(),
                        quadBottomLeftX = cp.quadBottomLeftX.toFloat(),
                        quadBottomLeftY = cp.quadBottomLeftY.toFloat(),
                        aiDetected = cp.aiDetected,
                        createdAt = cd.clientCreatedAt.takeIf { it > 0L } ?: System.currentTimeMillis()
                    )
                }
            }

            if (restoredPageEntities.isEmpty() && cd.locked) {
                throw IllegalStateException("Bu kilitli kasa belgesinin görselleri gizlilik için yalnızca orijinal cihazda saklanır.")
            }

            val docEntity = DocumentEntity(
                title = cd.title.ifBlank { "Belge" },
                categoryKey = cd.categoryKey.ifBlank { "OTHER" },
                folderId = targetFolderId,
                watermarkText = cd.watermarkText,
                extractedText = cd.extractedText,
                tags = cd.tags.joinToString(","),
                receiptMerchant = cd.receiptMerchant,
                receiptDate = cd.receiptDate,
                receiptVat = cd.receiptVat,
                receiptTotal = cd.receiptTotal,
                receiptCurrency = cd.receiptCurrency.ifBlank { "TL" },
                reminderAt = cd.reminderAt,
                reminderNote = cd.reminderNote,
                isFavorite = cd.favorite,
                isPinned = cd.pinned,
                isLocked = false,
                deletedAt = null,
                createdAt = cd.clientCreatedAt.takeIf { it > 0L } ?: System.currentTimeMillis(),
                updatedAt = cd.clientUpdatedAt.takeIf { it > 0L } ?: System.currentTimeMillis()
            )
            val newLocalId = repository.insertRestoredDocument(docEntity, restoredPageEntities)
            saveDocumentMapping(uid, newLocalId, cd.id)

            Result.success(
                CloudSyncRestoreReport(
                    restoredFolders = restoredFolders,
                    restoredDocuments = 1,
                    updatedDocuments = 0,
                    restoredPages = restoredPageEntities.size
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, currentOp, currentPath)
            Result.failure(e)
        }
    }

    suspend fun deleteCloudDocument(userId: String, docSyncId: String): Result<Unit> {
        var currentPath = "users/$userId/cloud_documents/$docSyncId"
        var currentOp = OperationType.DELETE
        return try {
            val uid = requireAuthenticatedUid(userId)
            require(docSyncId.isNotBlank()) { "Geçersiz bulut belge kimliği" }
            val userDoc = db.collection("users").document(uid)
            val pagesCol = userDoc.collection("cloud_pages")

            currentPath = pagesCol.path
            currentOp = OperationType.LIST
            val matchingPages = pagesCol.whereEqualTo("docSyncId", docSyncId).get().await()
            for (pageDoc in matchingPages.documents) {
                currentPath = pageDoc.reference.path
                currentOp = OperationType.DELETE
                pageDoc.reference.delete().await()
            }

            val docRef = userDoc.collection("cloud_documents").document(docSyncId)
            currentPath = docRef.path
            currentOp = OperationType.DELETE
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, currentOp, currentPath)
            Result.failure(e)
        }
    }

    suspend fun updateCloudDocumentTags(
        userId: String,
        docSyncId: String,
        tags: List<String>,
        repository: DocumentRepository
    ): Result<List<String>> {
        var currentPath = "users/$userId/cloud_documents/$docSyncId"
        var currentOp = OperationType.UPDATE
        return try {
            val uid = requireAuthenticatedUid(userId)
            require(docSyncId.isNotBlank()) { "Geçersiz bulut belge kimliği" }
            val safeTags = sanitizeTags(tags)
            val docRef = db.collection("users").document(uid)
                .collection("cloud_documents").document(docSyncId)
            currentPath = docRef.path

            currentOp = OperationType.GET
            val snap = docRef.get().await()
            val cloudDoc = snap.toObject(
                CloudDocument::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            ) ?: throw IllegalStateException("Bulut belgesi bulunamadı.")

            val nowMs = System.currentTimeMillis().coerceAtLeast(0L)
            currentOp = OperationType.UPDATE
            docRef.update(
                mapOf(
                    "tags" to safeTags,
                    "clientUpdatedAt" to nowMs,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            val localDocs = repository.getAllActiveDocumentsOnce()
            findLocalDocument(uid, cloudDoc, localDocs)?.let { local ->
                saveDocumentMapping(uid, local.document.id, cloudDoc.id)
                repository.updateTags(local.document.id, safeTags)
            }

            Result.success(safeTags)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, currentOp, currentPath)
            Result.failure(e)
        }
    }

    suspend fun batchUpdateCloudDocumentTags(
        userId: String,
        docSyncIds: List<String>,
        tags: List<String>,
        replaceExisting: Boolean,
        repository: DocumentRepository
    ): Result<Int> {
        var currentPath = "users/$userId/cloud_documents"
        var currentOp = OperationType.UPDATE
        return try {
            val uid = requireAuthenticatedUid(userId)
            val uniqueIds = docSyncIds.map { it.trim() }.filter { it.isNotBlank() }.distinct()
            require(uniqueIds.isNotEmpty()) { "En az bir bulut belgesi seçilmelidir." }
            val inputTags = sanitizeTags(tags)
            if (!replaceExisting && inputTags.isEmpty()) {
                throw IllegalArgumentException("Eklenecek en az bir etiket girin.")
            }

            val docsCol = db.collection("users").document(uid).collection("cloud_documents")
            val localDocs = repository.getAllActiveDocumentsOnce()
            var updatedCount = 0

            for (docId in uniqueIds) {
                val docRef = docsCol.document(docId)
                currentPath = docRef.path
                currentOp = OperationType.GET
                val cloudDoc = docRef.get().await().toObject(
                    CloudDocument::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                ) ?: continue

                val nextTags = if (replaceExisting) {
                    inputTags
                } else {
                    mergeTagsCaseInsensitive(cloudDoc.tags, inputTags)
                }
                val nowMs = System.currentTimeMillis().coerceAtLeast(0L)
                currentOp = OperationType.UPDATE
                docRef.update(
                    mapOf(
                        "tags" to nextTags,
                        "clientUpdatedAt" to nowMs,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()

                findLocalDocument(uid, cloudDoc, localDocs)?.let { local ->
                    saveDocumentMapping(uid, local.document.id, cloudDoc.id)
                    repository.updateTags(local.document.id, nextTags)
                }
                updatedCount++
            }
            Result.success(updatedCount)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, currentOp, currentPath)
            Result.failure(e)
        }
    }

    suspend fun batchRestoreCloudDocuments(
        userId: String,
        docSyncIds: List<String>,
        repository: DocumentRepository
    ): Result<CloudSyncRestoreReport> {
        return try {
            val uid = requireAuthenticatedUid(userId)
            val uniqueIds = docSyncIds.map { it.trim() }.filter { it.isNotBlank() }.distinct()
            require(uniqueIds.isNotEmpty()) { "İndirilecek en az bir belge seçin." }

            var totalFolders = 0
            var totalRestored = 0
            var totalUpdated = 0
            var totalPages = 0

            for (docId in uniqueIds) {
                val single = restoreSingleDocument(uid, docId, repository)
                single.onSuccess { rep ->
                    totalFolders += rep.restoredFolders
                    totalRestored += rep.restoredDocuments
                    totalUpdated += rep.updatedDocuments
                    totalPages += rep.restoredPages
                }.onFailure { err ->
                    if (err is CancellationException) throw err
                    return Result.failure(err)
                }
            }

            Result.success(
                CloudSyncRestoreReport(
                    restoredFolders = totalFolders,
                    restoredDocuments = totalRestored,
                    updatedDocuments = totalUpdated,
                    restoredPages = totalPages
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun batchDeleteCloudDocuments(
        userId: String,
        docSyncIds: List<String>
    ): Result<Int> {
        return try {
            val uid = requireAuthenticatedUid(userId)
            val uniqueIds = docSyncIds.map { it.trim() }.filter { it.isNotBlank() }.distinct()
            require(uniqueIds.isNotEmpty()) { "Silinecek en az bir belge seçin." }

            var deleted = 0
            for (docId in uniqueIds) {
                val res = deleteCloudDocument(uid, docId)
                res.onSuccess { deleted++ }
                    .onFailure { err ->
                        if (err is CancellationException) throw err
                        return Result.failure(err)
                    }
            }
            Result.success(deleted)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun sanitizeTags(rawTags: List<String>): List<String> {
        val seenLower = hashSetOf<String>()
        val result = ArrayList<String>(rawTags.size)
        for (raw in rawTags) {
            val clean = raw.trim().replace(",", "").take(40)
            if (clean.isEmpty()) continue
            val key = clean.lowercase()
            if (seenLower.add(key)) {
                result.add(clean)
                if (result.size >= 20) break
            }
        }
        return result
    }

    private fun mergeTagsCaseInsensitive(existing: List<String>, additions: List<String>): List<String> {
        return sanitizeTags(existing + additions)
    }

    private fun resolveFolderSyncId(
        uid: String,
        folder: FolderEntity,
        existingCloudFolders: List<CloudFolder>
    ): String {
        val stored = syncPrefs.getString(folderMapKey(uid, folder.id), null)
        if (!stored.isNullOrBlank() && isValidSyncId(stored)) return stored
        val matched = existingCloudFolders.firstOrNull {
            it.clientCreatedAt == folder.createdAt && it.name.equals(folder.name, ignoreCase = true)
        } ?: existingCloudFolders.firstOrNull {
            it.name.equals(folder.name, ignoreCase = true)
        }
        val resolved = matched?.id ?: sanitizeSyncId("fld_${folder.createdAt}_${folder.id}")
        saveFolderMapping(uid, folder.id, resolved)
        return resolved
    }

    private fun resolveDocumentSyncId(
        uid: String,
        doc: DocumentEntity,
        existingCloudDocs: List<CloudDocument>
    ): String {
        val stored = syncPrefs.getString(docMapKey(uid, doc.id), null)
        if (!stored.isNullOrBlank() && isValidSyncId(stored)) return stored
        val matched = existingCloudDocs.firstOrNull {
            it.clientCreatedAt == doc.createdAt && it.title == doc.title
        }
        val resolved = matched?.id ?: sanitizeSyncId("doc_${doc.createdAt}_${doc.id}")
        saveDocumentMapping(uid, doc.id, resolved)
        return resolved
    }

    private fun findLocalFolderId(
        uid: String,
        cf: CloudFolder,
        localFolders: List<FolderEntity>
    ): Long? {
        for (folder in localFolders) {
            if (syncPrefs.getString(folderMapKey(uid, folder.id), null) == cf.id) {
                return folder.id
            }
        }
        return localFolders.firstOrNull {
            it.createdAt == cf.clientCreatedAt && it.name.equals(cf.name, ignoreCase = true)
        }?.id ?: localFolders.firstOrNull {
            it.name.equals(cf.name, ignoreCase = true)
        }?.id
    }

    private fun findLocalDocument(
        uid: String,
        cd: CloudDocument,
        localDocs: List<DocumentWithPages>
    ): DocumentWithPages? {
        for (doc in localDocs) {
            if (syncPrefs.getString(docMapKey(uid, doc.document.id), null) == cd.id) {
                return doc
            }
        }
        return localDocs.firstOrNull {
            it.document.createdAt == cd.clientCreatedAt && it.document.title == cd.title
        }
    }

    private fun saveFolderMapping(uid: String, localId: Long, syncId: String) {
        syncPrefs.edit().putString(folderMapKey(uid, localId), syncId).apply()
    }

    private fun saveDocumentMapping(uid: String, localId: Long, syncId: String) {
        syncPrefs.edit().putString(docMapKey(uid, localId), syncId).apply()
    }

    fun getLocalDocSyncMapSnapshot(uid: String): Map<Long, String> {
        if (uid.isBlank()) return emptyMap()
        val prefix = "doc_${uid}_"
        val map = mutableMapOf<Long, String>()
        syncPrefs.all.forEach { (key, value) ->
            if (key.startsWith(prefix) && value is String && value.isNotBlank()) {
                key.removePrefix(prefix).toLongOrNull()?.let { localId ->
                    map[localId] = value
                }
            }
        }
        return map
    }

    private fun folderMapKey(uid: String, localId: Long) = "fld_${uid}_$localId"
    private fun docMapKey(uid: String, localId: Long) = "doc_${uid}_$localId"

    private fun buildPageSyncId(docSyncId: String, pageIndex: Int): String =
        sanitizeSyncId("pg_${docSyncId}_$pageIndex")

    private fun sanitizeSyncId(raw: String): String {
        val cleaned = raw.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(120)
        return cleaned.ifBlank { "id_${UUID.randomUUID().toString().replace("-", "")}" }
    }

    private fun isValidSyncId(id: String): Boolean =
        id.length in 1..128 && id.matches(Regex("^[a-zA-Z0-9_\\-]+$"))

    private fun encodeImageForFirestore(path: String): String? {
        val file = File(path)
        if (!file.exists()) return null
        val bitmap = DocumentImageProcessor.loadBitmapFromFile(path, maxDimPx = 1280) ?: return null
        var working = bitmap
        val baos = ByteArrayOutputStream()
        return try {
            val maxRawBytes = 440_000
            val qualities = listOf(76, 62, 48, 36)
            for (q in qualities) {
                baos.reset()
                working.compress(Bitmap.CompressFormat.JPEG, q, baos)
                if (baos.size() <= maxRawBytes) {
                    return Base64.encodeToString(baos.toByteArray(), Base64.NO_WRAP)
                }
            }
            // Downscale further if still larger than maxRawBytes
            val maxDim = maxOf(working.width, working.height)
            if (maxDim > 840) {
                val scale = 840f / maxDim.toFloat()
                val scaled = Bitmap.createScaledBitmap(
                    working,
                    (working.width * scale).toInt().coerceAtLeast(1),
                    (working.height * scale).toInt().coerceAtLeast(1),
                    true
                )
                if (scaled !== working) {
                    working.recycle()
                    working = scaled
                }
                baos.reset()
                working.compress(Bitmap.CompressFormat.JPEG, 55, baos)
                if (baos.size() <= maxRawBytes) {
                    return Base64.encodeToString(baos.toByteArray(), Base64.NO_WRAP)
                }
                baos.reset()
                working.compress(Bitmap.CompressFormat.JPEG, 38, baos)
                if (baos.size() <= maxRawBytes) {
                    return Base64.encodeToString(baos.toByteArray(), Base64.NO_WRAP)
                }
            }
            null
        } catch (e: Exception) {
            CrashGuard.recordException(appContext, "Bulut Görsel Kodlama", e)
            null
        } finally {
            if (!working.isRecycled) working.recycle()
        }
    }

    private fun decodeImageFromFirestore(scansDir: File, base64: String): File? {
        return try {
            val bytes = Base64.decode(base64, Base64.DEFAULT)
            if (bytes.isEmpty()) return null
            scansDir.mkdirs()
            val outFile = File(scansDir, "cloud_${UUID.randomUUID()}.jpg")
            FileOutputStream(outFile).use { it.write(bytes) }
            outFile
        } catch (e: Exception) {
            CrashGuard.recordException(appContext, "Bulut Görsel Çözme", e)
            null
        }
    }
}
