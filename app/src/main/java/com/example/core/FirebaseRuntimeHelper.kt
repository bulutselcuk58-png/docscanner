package com.example.core

import android.content.Context
import android.util.Log
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.CancellationException

/**
 * Guards Firebase initialization and maps Firebase/AI/Auth failures into
 * clear Turkish messages so builds missing google-services.json or hitting
 * transient service errors never crash or expose raw English stack text.
 */
object FirebaseRuntimeHelper {
    private const val TAG = "FirebaseRuntime"
    private const val GOOGLE_APP_ID_RES = "google_app_id"
    private const val GOOGLE_API_KEY_RES = "google_api_key"

    const val FIREBASE_NOT_CONFIGURED_AI_MESSAGE =
        "Yapay zeka servisi bu APK sürümünde yapılandırılmamış. " +
            "google-services.json dosyası ekli güncel sürümü yükleyip tekrar deneyin."

    const val FIREBASE_NOT_CONFIGURED_CLOUD_MESSAGE =
        "Bulut senkronizasyonu bu APK sürümünde yapılandırılmamış. " +
            "google-services.json dosyası ekli güncel sürümü yükleyip tekrar deneyin."

    fun hasFirebaseResources(context: Context): Boolean {
        val appIdRes = context.resources.getIdentifier(GOOGLE_APP_ID_RES, "string", context.packageName)
        val apiKeyRes = context.resources.getIdentifier(GOOGLE_API_KEY_RES, "string", context.packageName)
        if (appIdRes == 0 || apiKeyRes == 0) return false
        return runCatching {
            context.getString(appIdRes).isNotBlank() && context.getString(apiKeyRes).isNotBlank()
        }.getOrDefault(false)
    }

    fun isInitialized(): Boolean {
        return try {
            FirebaseApp.getInstance()
            true
        } catch (e: Throwable) {
            Log.d(TAG, "FirebaseApp not initialized yet: ${e.javaClass.simpleName}")
            false
        }
    }

    fun ensureInitialized(context: Context): Boolean {
        if (isInitialized()) return true
        val appContext = context.applicationContext ?: context
        return try {
            if (FirebaseApp.getApps(appContext).isNotEmpty()) {
                return true
            }
            if (!hasFirebaseResources(appContext)) {
                Log.w(TAG, "Firebase resources missing (google-services.json not bundled in this build).")
                return false
            }
            val app = FirebaseApp.initializeApp(appContext)
            app != null || isInitialized()
        } catch (e: Throwable) {
            Log.e(TAG, "Failed to initialize FirebaseApp", e)
            false
        }
    }

    fun safeFirebaseAuthOrNull(context: Context? = null): FirebaseAuth? {
        if (context != null && !ensureInitialized(context)) return null
        if (!isInitialized()) return null
        return try {
            FirebaseAuth.getInstance()
        } catch (e: Throwable) {
            Log.w(TAG, "FirebaseAuth unavailable: ${e.message}")
            null
        }
    }

    fun isFirebaseNotInitializedError(error: Throwable?): Boolean {
        if (error == null) return false
        return generateSequence(error) { it.cause }.any { cause ->
            isFirebaseNotInitializedText(cause.message)
        }
    }

    fun isFirebaseNotInitializedText(rawMessage: String?): Boolean {
        val msg = rawMessage.orEmpty()
        return msg.contains("Default FirebaseApp is not initialized", ignoreCase = true) ||
            msg.contains("FirebaseApp is not initialized", ignoreCase = true) ||
            msg.contains("FirebaseApp.initializeApp", ignoreCase = true)
    }

    fun friendlyAiErrorMessage(error: Throwable, fallback: String): String {
        if (error is CancellationException) throw error
        val causeMsg = generateSequence(error) { it.cause }
            .mapNotNull { it.message?.takeIf(String::isNotBlank) }
            .firstOrNull()
        return friendlyAiErrorMessageFromText(causeMsg ?: error.localizedMessage, fallback)
    }

    fun friendlyAiErrorMessageFromText(rawMessage: String?, fallback: String): String {
        val raw = rawMessage.orEmpty().trim()
        val lower = raw.lowercase()
        return when {
            isFirebaseNotInitializedText(raw) ->
                FIREBASE_NOT_CONFIGURED_AI_MESSAGE
            lower.contains("app check") || lower.contains("appcheck") ->
                "Güvenlik doğrulaması (App Check) tamamlanamadı. Uygulamayı güncel sürümle yeniden açıp tekrar deneyin."
            lower.contains("quota") ||
                lower.contains("resource_exhausted") ||
                lower.contains("resource exhausted") ||
                lower.contains("429") ||
                lower.contains("too many requests") ||
                lower.contains("rate limit") ->
                "Yapay zeka kullanım kotası geçici olarak doldu. Lütfen biraz sonra tekrar deneyin."
            lower.contains("timeout") ||
                lower.contains("deadline exceeded") ||
                lower.contains("timed out") ->
                "İstek zaman aşımına uğradı. İnternet bağlantınızı kontrol edip tekrar deneyin."
            lower.contains("unable to resolve host") ||
                lower.contains("no address associated") ||
                lower.contains("failed to connect") ||
                lower.contains("offline") ||
                lower.contains("connection refused") ||
                lower.contains("network") ||
                lower.contains("socket") ->
                "İnternet bağlantısı kurulamadı. Lütfen bağlantınızı kontrol edip tekrar deneyin."
            lower.contains("403") ||
                lower.contains("permission_denied") ||
                lower.contains("permission denied") ||
                lower.contains("api key not valid") ||
                lower.contains("unauthenticated") ||
                lower.contains("401") ->
                "Yapay zeka servisine erişim izni reddedildi. Lütfen uygulamanın güncel sürümünü ve Firebase ayarlarını kontrol edin."
            lower.contains("503") ||
                lower.contains("504") ||
                lower.contains("unavailable") ||
                lower.contains("overloaded") ||
                lower.contains("high demand") ->
                "Yapay zeka servisi şu anda yoğun. Lütfen birkaç saniye sonra tekrar deneyin."
            lower.contains("400") ||
                lower.contains("invalid_argument") ||
                lower.contains("unsupported mime") ->
                "Gönderilen dosya biçimi veya içerik işlenemedi. Farklı bir kayıt veya görsel deneyin."
            raw.isNotBlank() &&
                raw.length <= 140 &&
                !raw.contains("Exception") &&
                !raw.contains("com.google.") &&
                !raw.contains("java.") &&
                !raw.contains("firebase", ignoreCase = true) ->
                raw
            else -> fallback
        }
    }

    fun friendlyAuthErrorMessage(error: Throwable, fallback: String): String {
        if (error is CancellationException) throw error
        val raw = generateSequence(error) { it.cause }
            .mapNotNull { it.message?.takeIf(String::isNotBlank) }
            .firstOrNull()
            .orEmpty()
        val lower = raw.lowercase()
        return when {
            isFirebaseNotInitializedText(raw) -> FIREBASE_NOT_CONFIGURED_CLOUD_MESSAGE
            lower.contains("app check") || lower.contains("appcheck") ->
                "Güvenlik doğrulaması (App Check) tamamlanamadı. Güncel APK sürümünü kontrol edin."
            lower.contains("network") || lower.contains("unable to resolve") || lower.contains("timeout") ->
                "İnternet bağlantısı kurulamadı. Bağlantınızı kontrol edip tekrar deneyin."
            lower.contains("developer_error") || lower.contains("10:") || lower.contains("sha") ->
                "Google oturum yapılandırması (SHA-1) eşleşmedi. Lütfen uygulamanın güncel sürümünü kullanın."
            lower.contains("no credentials") ->
                "Bu cihazda kullanılabilir bir Google hesabı bulunamadı. Önce cihaz ayarlarından Google hesabı ekleyin."
            else -> fallback
        }
    }

    /**
     * Normalizes device-reported audio MIME types to standard IANA values accepted by Gemini.
     */
    fun normalizeAudioMimeType(rawMime: String?, fileNameOrPath: String? = null): String {
        val lowerMime = rawMime?.trim()?.lowercase(java.util.Locale.US).orEmpty()
        val ext = fileNameOrPath
            ?.substringAfterLast('.', "")
            ?.lowercase(java.util.Locale.US)
            .orEmpty()
        return when {
            lowerMime in setOf("audio/mp4", "audio/x-m4a", "audio/m4a", "audio/mp4a-latm", "audio/aac-adts") -> "audio/mp4"
            lowerMime in setOf("audio/mpeg", "audio/mp3", "audio/x-mp3", "audio/mpeg3") -> "audio/mpeg"
            lowerMime in setOf("audio/wav", "audio/x-wav", "audio/wave", "audio/vnd.wave") -> "audio/wav"
            lowerMime in setOf("audio/ogg", "audio/opus", "application/ogg") -> "audio/ogg"
            lowerMime in setOf("audio/aac", "audio/x-aac") -> "audio/aac"
            lowerMime in setOf("audio/flac", "audio/x-flac") -> "audio/flac"
            lowerMime in setOf("audio/webm") -> "audio/webm"
            lowerMime in setOf("audio/3gpp", "audio/amr") -> lowerMime
            ext == "mp3" -> "audio/mpeg"
            ext == "wav" -> "audio/wav"
            ext == "ogg" || ext == "opus" -> "audio/ogg"
            ext == "aac" -> "audio/aac"
            ext == "flac" -> "audio/flac"
            ext == "webm" -> "audio/webm"
            ext == "3gp" || ext == "3gpp" -> "audio/3gpp"
            ext == "amr" -> "audio/amr"
            lowerMime.startsWith("audio/") -> lowerMime
            else -> "audio/mp4"
        }
    }
}
