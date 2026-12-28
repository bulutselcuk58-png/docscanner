package com.example.backup

import android.content.Context
import android.net.Uri
import com.example.core.CrashGuard
import com.example.data.DocumentEntity
import com.example.data.DocumentRepository
import com.example.data.DocumentWithPages
import com.example.data.FolderEntity
import com.example.data.PageEntity
import com.example.scanner.DocumentImageProcessor
import com.example.security.VaultSecurityManager
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.InputStream
import java.security.SecureRandom
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream
import javax.crypto.AEADBadTagException
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

data class EncryptedBackupBuildResult(
    val encryptedFile: File,
    val documentCount: Int,
    val pageCount: Int,
    val vaultDocumentCount: Int
)

data class BackupBuildResult(
    val zipFile: File,
    val documentCount: Int,
    val pageCount: Int,
    val vaultDocumentCount: Int
)

data class BackupRestoreResult(
    val restoredDocuments: Int,
    val restoredPages: Int,
    val restoredFolders: Int
)

/**
 * Builds and safely restores docscanner ZIP backup archives for Google Drive or device storage.
 * Locked vault documents remain encrypted inside the archive (AES-256-GCM .enc blobs) and
 * restore strictly enforces zip-slip path confinement and size limits.
 */
object BackupArchiveManager {

    private const val MANIFEST_NAME = "manifest.json"
    private const val MAX_RESTORE_BYTES = 250L * 1024L * 1024L
    private const val MAX_RESTORE_ENTRIES = 2_000
    private val ENCRYPTED_MAGIC = "DSVAULT1".toByteArray(Charsets.US_ASCII)
    private const val PBKDF2_ALGORITHM = "PBKDF2WithHmacSHA256"
    private const val PBKDF2_ITERATIONS = 120_000
    private const val PBKDF2_KEY_BITS = 256
    private const val SALT_LENGTH_BYTES = 16
    private const val GCM_IV_LENGTH_BYTES = 12
    private const val GCM_TAG_BITS = 128

    fun createBackupZip(
        context: Context,
        documents: List<DocumentWithPages>,
        folders: List<FolderEntity>,
        includeVault: Boolean
    ): BackupBuildResult {
        val docsToBackup = if (includeVault) documents else documents.filterNot { it.document.isLocked }
        val exportDir = DocumentImageProcessor.getExportDir(context)
        val stamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date())
        val zipFile = File(exportDir, "docscanner_yedek_${stamp}.zip")

        val manifest = JSONObject().apply {
            put("app", "docscanner")
            put("schemaVersion", 1)
            put("createdAt", System.currentTimeMillis())
        }

        val foldersArray = JSONArray()
        folders.forEach { folder ->
            foldersArray.put(
                JSONObject().apply {
                    put("id", folder.id)
                    put("name", folder.name)
                    put("colorHex", folder.colorHex)
                    put("createdAt", folder.createdAt)
                }
            )
        }
        manifest.put("folders", foldersArray)

        val docsArray = JSONArray()
        var totalPages = 0
        var vaultCount = 0

        ZipOutputStream(BufferedOutputStream(FileOutputStream(zipFile))).use { zos ->
            docsToBackup.forEach { docWithPages ->
                val d = docWithPages.document
                if (d.isLocked) vaultCount++

                val pagesArray = JSONArray()
                docWithPages.sortedPages.forEachIndexed { idx, p ->
                    val procFile = File(p.processedPath)
                    if (!procFile.exists()) return@forEachIndexed
                    val ext = if (VaultSecurityManager.isVaultEncryptedPath(context, p.processedPath)) "enc" else "jpg"
                    val entryPath = "pages/${d.id}_${idx}_${UUID.randomUUID().toString().take(8)}.$ext"
                    writeFileToZip(zos, entryPath, procFile)
                    pagesArray.put(
                        JSONObject().apply {
                            put("entryPath", entryPath)
                            put("isEncrypted", ext == "enc")
                            put("filterName", p.filterName)
                            put("brightness", p.brightness.toDouble())
                            put("contrast", p.contrast.toDouble())
                            put("rotationDegrees", p.rotationDegrees)
                            put("quadTopLeftX", p.quadTopLeftX.toDouble())
                            put("quadTopLeftY", p.quadTopLeftY.toDouble())
                            put("quadTopRightX", p.quadTopRightX.toDouble())
                            put("quadTopRightY", p.quadTopRightY.toDouble())
                            put("quadBottomRightX", p.quadBottomRightX.toDouble())
                            put("quadBottomRightY", p.quadBottomRightY.toDouble())
                            put("quadBottomLeftX", p.quadBottomLeftX.toDouble())
                            put("quadBottomLeftY", p.quadBottomLeftY.toDouble())
                            put("aiDetected", p.aiDetected)
                            put("createdAt", p.createdAt)
                        }
                    )
                    totalPages++
                }

                docsArray.put(
                    JSONObject().apply {
                        put("title", d.title)
                        put("categoryKey", d.categoryKey)
                        put("folderId", d.folderId ?: JSONObject.NULL)
                        put("watermarkText", d.watermarkText)
                        put("extractedText", d.extractedText)
                        put("isFavorite", d.isFavorite)
                        put("isPinned", d.isPinned)
                        put("isLocked", d.isLocked)
                        put("createdAt", d.createdAt)
                        put("updatedAt", d.updatedAt)
                        put("pages", pagesArray)
                    }
                )
            }

            manifest.put("documents", docsArray)
            val manifestBytes = manifest.toString().toByteArray(Charsets.UTF_8)
            zos.putNextEntry(ZipEntry(MANIFEST_NAME))
            zos.write(manifestBytes)
            zos.closeEntry()
        }

        return BackupBuildResult(
            zipFile = zipFile,
            documentCount = docsToBackup.size,
            pageCount = totalPages,
            vaultDocumentCount = vaultCount
        )
    }

    fun writeZipToUri(context: Context, zipFile: File, targetUri: Uri): Boolean {
        return try {
            context.contentResolver.openOutputStream(targetUri)?.use { out ->
                FileInputStream(zipFile).use { input -> input.copyTo(out) }
            } != null
        } catch (e: Exception) {
            CrashGuard.recordException(context, "Yedek ZIP Yazma", e)
            false
        }
    }

    fun isEncryptedBackupUri(context: Context, uri: Uri): Boolean {
        return try {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                val header = ByteArray(ENCRYPTED_MAGIC.size)
                val read = readFully(stream, header)
                read == ENCRYPTED_MAGIC.size && header.contentEquals(ENCRYPTED_MAGIC)
            } ?: false
        } catch (e: Exception) {
            CrashGuard.recordException(context, "Şifreli Yedek Kontrolü", e)
            false
        }
    }

    fun createEncryptedBackupFile(
        context: Context,
        documents: List<DocumentWithPages>,
        folders: List<FolderEntity>,
        includeVault: Boolean,
        password: String
    ): EncryptedBackupBuildResult {
        require(password.length >= 4) { "Yedek parolası en az 4 karakter olmalıdır." }
        val built = createBackupZip(
            context = context,
            documents = documents,
            folders = folders,
            includeVault = includeVault
        )
        val exportDir = DocumentImageProcessor.getExportDir(context)
        val stamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date())
        val encFile = File(exportDir, "docscanner_sifreli_yedek_${stamp}.dsvault")
        val salt = ByteArray(SALT_LENGTH_BYTES).also { SecureRandom().nextBytes(it) }
        val iv = ByteArray(GCM_IV_LENGTH_BYTES).also { SecureRandom().nextBytes(it) }
        val keyBytes = deriveBackupKey(password, salt)
        return try {
            val secretKey = SecretKeySpec(keyBytes, "AES")
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.ENCRYPT_MODE, secretKey, GCMParameterSpec(GCM_TAG_BITS, iv))

            FileOutputStream(encFile).use { fos ->
                fos.write(ENCRYPTED_MAGIC)
                fos.write(salt)
                fos.write(iv)
                FileInputStream(built.zipFile).use { fis ->
                    val buffer = ByteArray(32 * 1024)
                    while (true) {
                        val count = fis.read(buffer)
                        if (count <= 0) break
                        val encryptedChunk = cipher.update(buffer, 0, count)
                        if (encryptedChunk != null && encryptedChunk.isNotEmpty()) {
                            fos.write(encryptedChunk)
                        }
                    }
                }
                val finalBlock = cipher.doFinal()
                if (finalBlock != null && finalBlock.isNotEmpty()) {
                    fos.write(finalBlock)
                }
            }
            EncryptedBackupBuildResult(
                encryptedFile = encFile,
                documentCount = built.documentCount,
                pageCount = built.pageCount,
                vaultDocumentCount = built.vaultDocumentCount
            )
        } catch (e: Exception) {
            encFile.delete()
            throw e
        } finally {
            keyBytes.fill(0)
            runCatching { built.zipFile.delete() }
        }
    }

    suspend fun restoreEncryptedBackupFromUri(
        context: Context,
        sourceUri: Uri,
        password: String,
        repository: DocumentRepository
    ): BackupRestoreResult {
        if (password.isBlank()) {
            throw IllegalArgumentException("Şifreli yedek için parola girin.")
        }
        val tempZip = File(context.cacheDir, "dec_backup_${UUID.randomUUID()}.zip")
        var keyBytes: ByteArray? = null
        try {
            val input = context.contentResolver.openInputStream(sourceUri)
                ?: throw IllegalStateException("Şifreli yedek dosyası açılamadı.")
            input.use { rawStream ->
                val magic = ByteArray(ENCRYPTED_MAGIC.size)
                if (readFully(rawStream, magic) != ENCRYPTED_MAGIC.size || !magic.contentEquals(ENCRYPTED_MAGIC)) {
                    throw IllegalArgumentException("Geçerli bir parolalı docscanner yedeği (.dsvault) değil.")
                }
                val salt = ByteArray(SALT_LENGTH_BYTES)
                if (readFully(rawStream, salt) != SALT_LENGTH_BYTES) {
                    throw IllegalArgumentException("Şifreli yedek başlığı bozuk.")
                }
                val iv = ByteArray(GCM_IV_LENGTH_BYTES)
                if (readFully(rawStream, iv) != GCM_IV_LENGTH_BYTES) {
                    throw IllegalArgumentException("Şifreli yedek IV bilgisi eksik.")
                }

                keyBytes = deriveBackupKey(password, salt)
                val secretKey = SecretKeySpec(keyBytes, "AES")
                val cipher = Cipher.getInstance("AES/GCM/NoPadding")
                cipher.init(Cipher.DECRYPT_MODE, secretKey, GCMParameterSpec(GCM_TAG_BITS, iv))

                var totalDecrypted = 0L
                FileOutputStream(tempZip).use { fos ->
                    val buffer = ByteArray(32 * 1024)
                    while (true) {
                        val read = rawStream.read(buffer)
                        if (read <= 0) break
                        val dec = cipher.update(buffer, 0, read)
                        if (dec != null && dec.isNotEmpty()) {
                            totalDecrypted += dec.size
                            if (totalDecrypted > MAX_RESTORE_BYTES) {
                                throw SecurityException("Yedek dosyası boyut sınırını aşıyor.")
                            }
                            fos.write(dec)
                        }
                    }
                    val finalBytes = try {
                        cipher.doFinal()
                    } catch (_: AEADBadTagException) {
                        throw IllegalArgumentException("Parola hatalı veya şifreli yedek dosyası bozulmuş.")
                    }
                    if (finalBytes != null && finalBytes.isNotEmpty()) {
                        totalDecrypted += finalBytes.size
                        if (totalDecrypted > MAX_RESTORE_BYTES) {
                            throw SecurityException("Yedek dosyası boyut sınırını aşıyor.")
                        }
                        fos.write(finalBytes)
                    }
                }
            }
            return FileInputStream(tempZip).use { fis ->
                restoreBackupFromStream(context, fis, repository)
            }
        } finally {
            keyBytes?.fill(0)
            runCatching { tempZip.delete() }
        }
    }

    suspend fun restoreBackupFromUri(
        context: Context,
        sourceUri: Uri,
        repository: DocumentRepository
    ): BackupRestoreResult {
        val input = context.contentResolver.openInputStream(sourceUri)
            ?: throw IllegalStateException("Yedek dosyası açılamadı.")
        return input.use { rawStream ->
            restoreBackupFromStream(context, rawStream, repository)
        }
    }

    private suspend fun restoreBackupFromStream(
        context: Context,
        rawStream: InputStream,
        repository: DocumentRepository
    ): BackupRestoreResult {
        val tempExtractDir = File(context.cacheDir, "restore_${UUID.randomUUID()}").apply { mkdirs() }
        val baseCanonical = tempExtractDir.canonicalPath
        var extractedBytes = 0L
        var entryCount = 0

        try {
            ZipInputStream(BufferedInputStream(rawStream)).use { zis ->
                    val buffer = ByteArray(8192)
                    while (true) {
                        val entry = zis.nextEntry ?: break
                        entryCount++
                        if (entryCount > MAX_RESTORE_ENTRIES) {
                            throw SecurityException("Yedek dosyası izin verilen girdi sayısını aşıyor.")
                        }
                        if (entry.isDirectory) {
                            zis.closeEntry()
                            continue
                        }
                        val outFile = File(tempExtractDir, entry.name)
                        val outCanonical = outFile.canonicalPath
                        if (!outCanonical.startsWith(baseCanonical + File.separator)) {
                            throw SecurityException("Geçersiz arşiv yolu engellendi.")
                        }
                        outFile.parentFile?.mkdirs()
                        FileOutputStream(outFile).use { fos ->
                            while (true) {
                                val read = zis.read(buffer)
                                if (read <= 0) break
                                extractedBytes += read
                                if (extractedBytes > MAX_RESTORE_BYTES) {
                                    throw SecurityException("Yedek dosyası boyut sınırını aşıyor.")
                                }
                                fos.write(buffer, 0, read)
                            }
                        }
                        zis.closeEntry()
                    }
                }

            val manifestFile = File(tempExtractDir, MANIFEST_NAME)
            if (!manifestFile.exists()) {
                throw IllegalArgumentException("Geçerli bir docscanner yedeği değil (manifest eksik).")
            }

            val manifest = JSONObject(manifestFile.readText(Charsets.UTF_8))
            if (manifest.optString("app") != "docscanner") {
                throw IllegalArgumentException("Bu arşiv docscanner uygulamasına ait değil.")
            }

            val existingFolders = repository.getAllFoldersOnce()
            val folderNameToId = existingFolders.associate { it.name.lowercase(Locale.forLanguageTag("tr-TR")) to it.id }.toMutableMap()
            val oldFolderIdToNew = mutableMapOf<Long, Long>()
            var restoredFolders = 0

            val foldersArray = manifest.optJSONArray("folders") ?: JSONArray()
            for (i in 0 until foldersArray.length()) {
                val obj = foldersArray.optJSONObject(i) ?: continue
                val oldId = obj.optLong("id", -1L)
                val name = obj.optString("name").trim()
                if (name.isBlank()) continue
                val key = name.lowercase(Locale.forLanguageTag("tr-TR"))
                val targetId = folderNameToId[key] ?: run {
                    val created = repository.createFolder(name, obj.optString("colorHex", "#0F766E"))
                    folderNameToId[key] = created
                    restoredFolders++
                    created
                }
                if (oldId >= 0L) oldFolderIdToNew[oldId] = targetId
            }

            val scansDir = DocumentImageProcessor.getScansDir(context)
            val vaultDir = VaultSecurityManager.getVaultEncryptedDir(context)
            val docsArray = manifest.optJSONArray("documents") ?: JSONArray()
            var restoredDocs = 0
            var restoredPages = 0

            for (i in 0 until docsArray.length()) {
                val docObj = docsArray.optJSONObject(i) ?: continue
                val pagesArray = docObj.optJSONArray("pages") ?: JSONArray()
                val restoredPageEntities = mutableListOf<PageEntity>()
                val isLocked = docObj.optBoolean("isLocked", false)

                for (j in 0 until pagesArray.length()) {
                    val pObj = pagesArray.optJSONObject(j) ?: continue
                    val entryPath = pObj.optString("entryPath")
                    if (entryPath.isBlank()) continue
                    val srcFile = File(tempExtractDir, entryPath)
                    if (!srcFile.canonicalPath.startsWith(baseCanonical + File.separator) || !srcFile.exists()) continue

                    val isEnc = pObj.optBoolean("isEncrypted", false)
                    val destFile = if (isEnc || isLocked) {
                        val dest = File(vaultDir, "v_${UUID.randomUUID()}.enc")
                        srcFile.copyTo(dest, overwrite = true)
                        dest
                    } else {
                        val dest = File(scansDir, "page_${UUID.randomUUID()}.jpg")
                        srcFile.copyTo(dest, overwrite = true)
                        dest
                    }
                    restoredPageEntities.add(
                        PageEntity(
                            documentId = 0L,
                            pageIndex = j,
                            originalPath = destFile.absolutePath,
                            processedPath = destFile.absolutePath,
                            filterName = pObj.optString("filterName", "AUTO"),
                            brightness = pObj.optDouble("brightness", 0.0).toFloat(),
                            contrast = pObj.optDouble("contrast", 1.0).toFloat(),
                            rotationDegrees = pObj.optInt("rotationDegrees", 0),
                            quadTopLeftX = pObj.optDouble("quadTopLeftX", 0.02).toFloat(),
                            quadTopLeftY = pObj.optDouble("quadTopLeftY", 0.02).toFloat(),
                            quadTopRightX = pObj.optDouble("quadTopRightX", 0.98).toFloat(),
                            quadTopRightY = pObj.optDouble("quadTopRightY", 0.02).toFloat(),
                            quadBottomRightX = pObj.optDouble("quadBottomRightX", 0.98).toFloat(),
                            quadBottomRightY = pObj.optDouble("quadBottomRightY", 0.98).toFloat(),
                            quadBottomLeftX = pObj.optDouble("quadBottomLeftX", 0.02).toFloat(),
                            quadBottomLeftY = pObj.optDouble("quadBottomLeftY", 0.98).toFloat(),
                            aiDetected = pObj.optBoolean("aiDetected", false),
                            createdAt = pObj.optLong("createdAt", System.currentTimeMillis())
                        )
                    )
                }

                if (restoredPageEntities.isEmpty()) continue
                val oldFolderId = if (docObj.isNull("folderId")) null else docObj.optLong("folderId", -1L).takeIf { it >= 0L }
                val mappedFolderId = oldFolderId?.let { oldFolderIdToNew[it] }

                val docEntity = DocumentEntity(
                    title = docObj.optString("title", "Geri Yüklenen Belge"),
                    categoryKey = docObj.optString("categoryKey", "OTHER"),
                    folderId = mappedFolderId,
                    watermarkText = docObj.optString("watermarkText", ""),
                    extractedText = docObj.optString("extractedText", ""),
                    isFavorite = docObj.optBoolean("isFavorite", false),
                    isPinned = docObj.optBoolean("isPinned", false),
                    isLocked = isLocked,
                    createdAt = docObj.optLong("createdAt", System.currentTimeMillis()),
                    updatedAt = docObj.optLong("updatedAt", System.currentTimeMillis())
                )
                repository.insertRestoredDocument(docEntity, restoredPageEntities)
                restoredDocs++
                restoredPages += restoredPageEntities.size
            }

            return BackupRestoreResult(
                restoredDocuments = restoredDocs,
                restoredPages = restoredPages,
                restoredFolders = restoredFolders
            )
        } finally {
            runCatching { tempExtractDir.deleteRecursively() }
        }
    }

    private fun writeFileToZip(zos: ZipOutputStream, entryName: String, file: File) {
        zos.putNextEntry(ZipEntry(entryName))
        FileInputStream(file).use { input -> input.copyTo(zos) }
        zos.closeEntry()
    }

    private fun deriveBackupKey(password: String, salt: ByteArray): ByteArray {
        val chars = password.toCharArray()
        return try {
            val spec = PBEKeySpec(chars, salt, PBKDF2_ITERATIONS, PBKDF2_KEY_BITS)
            SecretKeyFactory.getInstance(PBKDF2_ALGORITHM).generateSecret(spec).encoded
        } finally {
            chars.fill('\u0000')
        }
    }

    private fun readFully(stream: InputStream, dest: ByteArray): Int {
        var offset = 0
        while (offset < dest.size) {
            val read = stream.read(dest, offset, dest.size - offset)
            if (read <= 0) break
            offset += read
        }
        return offset
    }
}
