package com.example.backup

import android.util.Log
import com.example.core.FirebaseRuntimeHelper
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import org.json.JSONArray
import org.json.JSONObject

enum class OperationType(val value: String) {
    CREATE("create"),
    UPDATE("update"),
    DELETE("delete"),
    LIST("list"),
    GET("get"),
    WRITE("write"),
}

fun handleFirestoreError(
    exception: Throwable,
    operationType: OperationType,
    path: String?
): String {
    val causes = generateSequence(exception) { it.cause }
    val rootError = causes.firstOrNull { it is FirebaseFirestoreException }
        ?: causes.firstOrNull { it !is CancellationException }
        ?: exception

    val auth = FirebaseRuntimeHelper.safeFirebaseAuthOrNull()
    val currentUser = auth?.currentUser

    val providerInfoList = currentUser?.providerData?.map { provider ->
        JSONObject().apply {
            put("providerId", provider.providerId)
            put("email", provider.email)
        }
    } ?: emptyList()

    val authInfoJson = JSONObject().apply {
        put("userId", currentUser?.uid)
        put("email", currentUser?.email)
        put("emailVerified", currentUser?.isEmailVerified)
        put("tenantId", currentUser?.tenantId)
        put("providerInfo", JSONArray(providerInfoList))
    }

    val errorInfoJson = JSONObject().apply {
        put("error", rootError.message ?: rootError.toString())
        put("operationType", operationType.value)
        put("path", path)
        put("authInfo", authInfoJson)
    }

    val jsonString = errorInfoJson.toString()
    Log.e("FirestoreError", "Firestore Error: $jsonString")
    return jsonString
}

fun friendlyFirestoreErrorMessage(exception: Throwable): String {
    val causes = generateSequence(exception) { it.cause }
    val fsEx = causes.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
    val raw = fsEx?.message ?: exception.localizedMessage ?: exception.toString()
    return when {
        FirebaseRuntimeHelper.isFirebaseNotInitializedError(exception) ||
            FirebaseRuntimeHelper.isFirebaseNotInitializedText(raw) ->
            FirebaseRuntimeHelper.FIREBASE_NOT_CONFIGURED_CLOUD_MESSAGE
        raw.contains("app check", ignoreCase = true) || raw.contains("appcheck", ignoreCase = true) ->
            "Güvenlik doğrulaması (App Check) tamamlanamadı. Uygulamanın güncel sürümünü kullanıp tekrar deneyin."
        raw.contains("Quota exceeded", ignoreCase = true) ->
            "Günlük Firestore kullanım kotası doldu. Kota yarın sıfırlanacaktır."
        fsEx?.code == FirebaseFirestoreException.Code.PERMISSION_DENIED ->
            "Bulut erişim izni reddedildi. Lütfen Google hesabınızla yeniden oturum açın."
        fsEx?.code == FirebaseFirestoreException.Code.UNAVAILABLE ->
            "Bulut sunucusuna şu anda ulaşılamıyor. İnternet bağlantınızı kontrol edin."
        fsEx?.code == FirebaseFirestoreException.Code.UNAUTHENTICATED ->
            "Bulut senkronizasyonu için Google oturumu gerekli."
        raw.contains("network", ignoreCase = true) || raw.contains("unable to resolve host", ignoreCase = true) ->
            "İnternet bağlantısı kurulamadı. Bağlantınızı kontrol edip tekrar deneyin."
        else -> "Bulut senkronizasyonu tamamlanamadı. Lütfen daha sonra tekrar deneyin."
    }
}
