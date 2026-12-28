package com.example.security

import android.content.Context
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricManager.Authenticators.BIOMETRIC_STRONG
import androidx.biometric.BiometricManager.Authenticators.BIOMETRIC_WEAK
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import com.example.core.CrashGuard

/**
 * Helper wrapper around AndroidX BiometricPrompt for fingerprint and face unlock
 * of both the app lock screen and the encrypted Gizli Kasa.
 */
object BiometricHelper {

    private const val ALLOWED_AUTHENTICATORS = BIOMETRIC_STRONG or BIOMETRIC_WEAK

    fun canAuthenticate(context: Context): Boolean {
        return try {
            val manager = BiometricManager.from(context)
            manager.canAuthenticate(ALLOWED_AUTHENTICATORS) == BiometricManager.BIOMETRIC_SUCCESS
        } catch (t: Throwable) {
            CrashGuard.recordException(context, "Biyometrik Donanım Kontrolü", t)
            false
        }
    }

    fun statusDescription(context: Context): String {
        val status = try {
            BiometricManager.from(context).canAuthenticate(ALLOWED_AUTHENTICATORS)
        } catch (t: Throwable) {
            CrashGuard.recordException(context, "Biyometrik Durum Kontrolü", t)
            return "Biyometrik doğrulama şu anda kullanılamıyor."
        }
        return when (status) {
            BiometricManager.BIOMETRIC_SUCCESS ->
                "Cihazınızda kayıtlı parmak izi veya yüz tanıma ile hızlı kilit açabilirsiniz."
            BiometricManager.BIOMETRIC_ERROR_NONE_ENROLLED ->
                "Cihaz ayarlarından önce bir parmak izi veya yüz tanıma ekleyin."
            BiometricManager.BIOMETRIC_ERROR_NO_HARDWARE ->
                "Bu cihazda biyometrik sensör bulunmuyor."
            else ->
                "Biyometrik doğrulama şu anda kullanılamıyor."
        }
    }

    fun authenticate(
        activity: FragmentActivity,
        title: String,
        subtitle: String,
        onSuccess: () -> Unit,
        onError: (String) -> Unit = {}
    ) {
        val executor = ContextCompat.getMainExecutor(activity)
        val callback = object : BiometricPrompt.AuthenticationCallback() {
            override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                super.onAuthenticationSucceeded(result)
                onSuccess()
            }

            override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                super.onAuthenticationError(errorCode, errString)
                // User cancelled or tapped "PIN kullan" — stay gracefully on PIN screen
                if (errorCode != BiometricPrompt.ERROR_NEGATIVE_BUTTON &&
                    errorCode != BiometricPrompt.ERROR_USER_CANCELED &&
                    errorCode != BiometricPrompt.ERROR_CANCELED
                ) {
                    onError(errString.toString())
                }
            }
        }

        val promptInfo = BiometricPrompt.PromptInfo.Builder()
            .setTitle(title)
            .setSubtitle(subtitle)
            .setAllowedAuthenticators(ALLOWED_AUTHENTICATORS)
            .setNegativeButtonText("PIN Kullan")
            .build()

        try {
            BiometricPrompt(activity, executor, callback).authenticate(promptInfo)
        } catch (t: Throwable) {
            CrashGuard.recordException(activity, "Biyometrik Doğrulama Başlatma", t)
            onError("Biyometrik doğrulama başlatılamadı. Lütfen PIN kullanın.")
        }
    }
}
