package com.example.backup

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.util.Log
import com.example.core.CrashGuard
import com.google.android.gms.auth.api.identity.AuthorizationRequest
import com.google.android.gms.auth.api.identity.AuthorizationResult
import com.google.android.gms.auth.api.identity.Identity
import com.google.android.gms.common.api.ApiException
import com.google.android.gms.common.api.Scope
import com.google.android.gms.tasks.Task
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.asRequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.net.URLEncoder
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

data class DriveUserInfo(
    val displayName: String,
    val emailAddress: String
)

data class DriveBackupFile(
    val id: String,
    val name: String,
    val sizeBytes: Long,
    val modifiedTimeIso: String
)

sealed interface DriveAuthOutcome {
    data class Authorized(val accessToken: String) : DriveAuthOutcome
    data class NeedsConsent(val pendingIntent: PendingIntent) : DriveAuthOutcome
    data class Error(val message: String) : DriveAuthOutcome
}

object GoogleDriveBackupClient {

    private const val TAG = "GoogleDriveBackupClient"
    private const val DRIVE_FILE_SCOPE = "https://www.googleapis.com/auth/drive.file"
    private const val BACKUP_FOLDER_NAME = "docscanner Yedekler"

    private val httpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(25, TimeUnit.SECONDS)
            .readTimeout(60, TimeUnit.SECONDS)
            .writeTimeout(90, TimeUnit.SECONDS)
            .build()
    }

    suspend fun requestAuthorization(context: Context): DriveAuthOutcome {
        return try {
            val request = AuthorizationRequest.builder()
                .setRequestedScopes(listOf(Scope(DRIVE_FILE_SCOPE)))
                .build()
            val result = Identity.getAuthorizationClient(context).authorize(request).awaitTask()
            val token = result.accessToken
            val resolution = result.pendingIntent
            when {
                result.hasResolution() && resolution != null -> DriveAuthOutcome.NeedsConsent(resolution)
                !token.isNullOrBlank() -> DriveAuthOutcome.Authorized(token)
                else -> DriveAuthOutcome.Error("Google Drive erişim anahtarı alınamadı.")
            }
        } catch (e: ApiException) {
            Log.w(TAG, "Drive authorization failed: status=${e.statusCode}", e)
            DriveAuthOutcome.Error(friendlyAuthError(e))
        } catch (e: Exception) {
            Log.w(TAG, "Drive authorization error", e)
            CrashGuard.recordException(context, "Google Drive Yetkilendirme", e)
            DriveAuthOutcome.Error(e.localizedMessage ?: "Google Drive bağlantısı kurulamadı.")
        }
    }

    fun parseAuthorizationResultFromIntent(context: Context, data: Intent?): DriveAuthOutcome {
        return try {
            if (data == null) {
                return DriveAuthOutcome.Error("Google Drive yetkilendirmesi iptal edildi.")
            }
            val result: AuthorizationResult = Identity.getAuthorizationClient(context)
                .getAuthorizationResultFromIntent(data)
            val token = result.accessToken
            if (!token.isNullOrBlank()) {
                DriveAuthOutcome.Authorized(token)
            } else {
                DriveAuthOutcome.Error("Google Drive erişim izni alınamadı.")
            }
        } catch (e: ApiException) {
            Log.w(TAG, "Drive consent parse failed: status=${e.statusCode}", e)
            DriveAuthOutcome.Error(friendlyAuthError(e))
        } catch (e: Exception) {
            CrashGuard.recordException(context, "Google Drive İzin Yanıtı", e)
            DriveAuthOutcome.Error(e.localizedMessage ?: "Google Drive yetkilendirmesi tamamlanamadı.")
        }
    }

    suspend fun fetchAccountInfo(accessToken: String): DriveUserInfo? = withContext(Dispatchers.IO) {
        val req = Request.Builder()
            .url("https://www.googleapis.com/drive/v3/about?fields=user(displayName,emailAddress)")
            .header("Authorization", "Bearer $accessToken")
            .get()
            .build()
        httpClient.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) return@withContext null
            val body = resp.body?.string().orEmpty()
            val user = JSONObject(body).optJSONObject("user") ?: return@withContext null
            DriveUserInfo(
                displayName = user.optString("displayName", "").trim(),
                emailAddress = user.optString("emailAddress", "").trim()
            )
        }
    }

    suspend fun uploadBackupZip(accessToken: String, zipFile: File): DriveBackupFile = withContext(Dispatchers.IO) {
        val folderId = ensureBackupFolder(accessToken)
        val metadata = JSONObject().apply {
            put("name", zipFile.name)
            put("mimeType", "application/zip")
            if (!folderId.isNullOrBlank()) {
                put("parents", org.json.JSONArray().put(folderId))
            }
            put("appProperties", JSONObject().apply { put("app", "docscanner_backup") })
        }

        val multipartBody = MultipartBody.Builder()
            .setType("multipart/related".toMediaType())
            .addPart(metadata.toString().toRequestBody("application/json; charset=UTF-8".toMediaType()))
            .addPart(zipFile.asRequestBody("application/zip".toMediaType()))
            .build()

        val req = Request.Builder()
            .url("https://www.googleapis.com/upload/drive/v3/files?uploadType=multipart&fields=id,name,size,modifiedTime")
            .header("Authorization", "Bearer $accessToken")
            .post(multipartBody)
            .build()

        httpClient.newCall(req).execute().use { resp ->
            val raw = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) {
                throw IllegalStateException(parseDriveApiError(resp.code, raw))
            }
            val json = JSONObject(raw)
            DriveBackupFile(
                id = json.getString("id"),
                name = json.optString("name", zipFile.name),
                sizeBytes = json.optString("size", "0").toLongOrNull() ?: zipFile.length(),
                modifiedTimeIso = json.optString("modifiedTime", "")
            )
        }
    }

    suspend fun listBackupFiles(accessToken: String): List<DriveBackupFile> = withContext(Dispatchers.IO) {
        val query = "trashed=false and mimeType='application/zip' and name contains 'docscanner_yedek_'"
        val encodedQ = URLEncoder.encode(query, "UTF-8")
        val url = "https://www.googleapis.com/drive/v3/files?q=$encodedQ" +
            "&orderBy=modifiedTime%20desc&pageSize=15&fields=files(id,name,size,modifiedTime)"
        val req = Request.Builder()
            .url(url)
            .header("Authorization", "Bearer $accessToken")
            .get()
            .build()

        httpClient.newCall(req).execute().use { resp ->
            val raw = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) {
                throw IllegalStateException(parseDriveApiError(resp.code, raw))
            }
            val filesJson = JSONObject(raw).optJSONArray("files") ?: return@withContext emptyList()
            buildList {
                for (i in 0 until filesJson.length()) {
                    val item = filesJson.optJSONObject(i) ?: continue
                    val id = item.optString("id")
                    if (id.isBlank()) continue
                    add(
                        DriveBackupFile(
                            id = id,
                            name = item.optString("name", "docscanner_yedek.zip"),
                            sizeBytes = item.optString("size", "0").toLongOrNull() ?: 0L,
                            modifiedTimeIso = item.optString("modifiedTime", "")
                        )
                    )
                }
            }
        }
    }

    suspend fun downloadBackupFile(accessToken: String, fileId: String, destFile: File): File = withContext(Dispatchers.IO) {
        val req = Request.Builder()
            .url("https://www.googleapis.com/drive/v3/files/$fileId?alt=media")
            .header("Authorization", "Bearer $accessToken")
            .get()
            .build()
        httpClient.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) {
                val err = resp.body?.string().orEmpty()
                throw IllegalStateException(parseDriveApiError(resp.code, err))
            }
            val stream = resp.body?.byteStream() ?: throw IllegalStateException("Drive dosyası okunamadı.")
            stream.use { input ->
                FileOutputStream(destFile).use { output ->
                    input.copyTo(output)
                }
            }
        }
        destFile
    }

    suspend fun deleteBackupFile(accessToken: String, fileId: String): Boolean = withContext(Dispatchers.IO) {
        val req = Request.Builder()
            .url("https://www.googleapis.com/drive/v3/files/$fileId")
            .header("Authorization", "Bearer $accessToken")
            .delete()
            .build()
        httpClient.newCall(req).execute().use { it.isSuccessful }
    }

    private fun ensureBackupFolder(accessToken: String): String? {
        val query = "mimeType='application/vnd.google-apps.folder' and name='$BACKUP_FOLDER_NAME' and trashed=false"
        val encodedQ = URLEncoder.encode(query, "UTF-8")
        val listReq = Request.Builder()
            .url("https://www.googleapis.com/drive/v3/files?q=$encodedQ&pageSize=1&fields=files(id,name)")
            .header("Authorization", "Bearer $accessToken")
            .get()
            .build()
        httpClient.newCall(listReq).execute().use { resp ->
            if (resp.isSuccessful) {
                val arr = JSONObject(resp.body?.string().orEmpty()).optJSONArray("files")
                val existingId = arr?.optJSONObject(0)?.optString("id")
                if (!existingId.isNullOrBlank()) return existingId
            }
        }

        val payload = JSONObject().apply {
            put("name", BACKUP_FOLDER_NAME)
            put("mimeType", "application/vnd.google-apps.folder")
        }
        val createReq = Request.Builder()
            .url("https://www.googleapis.com/drive/v3/files?fields=id")
            .header("Authorization", "Bearer $accessToken")
            .post(payload.toString().toRequestBody("application/json; charset=UTF-8".toMediaType()))
            .build()
        httpClient.newCall(createReq).execute().use { resp ->
            if (!resp.isSuccessful) return null
            return JSONObject(resp.body?.string().orEmpty()).optString("id").takeIf { it.isNotBlank() }
        }
    }

    private fun parseDriveApiError(code: Int, rawBody: String): String {
        val msg = runCatching {
            JSONObject(rawBody).optJSONObject("error")?.optString("message")
        }.getOrNull().orEmpty()
        return when (code) {
            401 -> "Google Drive oturumu süresi doldu. Lütfen tekrar bağlanın."
            403 -> "Google Drive erişim izni yetersiz. ($msg)"
            404 -> "Seçilen yedek dosyası Drive'da bulunamadı."
            else -> if (msg.isNotBlank()) "Drive hatası ($code): $msg" else "Google Drive işlemi başarısız ($code)."
        }
    }

    private fun friendlyAuthError(e: ApiException): String {
        return when (e.statusCode) {
            16 -> "Google Drive bağlantısı kullanıcı tarafından iptal edildi."
            10 -> "Google Drive OAuth istemci yapılandırması bu cihaz imzasıyla eşleşmedi (kod 10). Aşağıdaki Cihaz / Drive seçicisiyle yedekleyebilirsiniz."
            7 -> "İnternet bağlantısı kurulamadı. Lütfen bağlantınızı kontrol edin."
            else -> "Google Drive oturumu açılamadı (kod ${e.statusCode})."
        }
    }

    private suspend fun <T> Task<T>.awaitTask(): T = suspendCancellableCoroutine { cont ->
        addOnSuccessListener { result ->
            if (cont.isActive) cont.resume(result)
        }
        addOnFailureListener { exc ->
            if (cont.isActive) cont.resumeWithException(exc)
        }
        addOnCanceledListener {
            cont.cancel()
        }
    }
}
