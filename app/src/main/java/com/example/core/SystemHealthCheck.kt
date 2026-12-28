package com.example.core

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.StatFs
import androidx.core.content.ContextCompat
import com.example.data.AppDatabase
import com.example.data.SettingsPreferences
import com.example.security.BiometricHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext

enum class HealthCheckStatus(val label: String) {
    OK("Hazır"),
    WARNING("Uyarı"),
    ERROR("Sorun")
}

data class HealthCheckItem(
    val id: String,
    val title: String,
    val detail: String,
    val status: HealthCheckStatus
)

fun summarizeHealthChecks(items: List<HealthCheckItem>): String {
    val errorCount = items.count { it.status == HealthCheckStatus.ERROR }
    val warnCount = items.count { it.status == HealthCheckStatus.WARNING }
    return when {
        errorCount > 0 -> "$errorCount sorun, $warnCount uyarı tespit edildi"
        warnCount > 0 -> "Genel durum iyi ($warnCount uyarı)"
        items.isEmpty() -> "Kontrol bekleniyor"
        else -> "Tüm sistemler sorunsuz (${items.size}/${items.size})"
    }
}

object SystemHealthChecker {
    suspend fun runChecks(context: Context): List<HealthCheckItem> = withContext(Dispatchers.IO) {
        val appContext = context.applicationContext
        val results = mutableListOf<HealthCheckItem>()

        // 1. Room Database Check
        val dbItem = runCatching {
            val db = AppDatabase.getInstance(appContext)
            val docCount = db.scanDao().observeAllDocuments().first().size
            HealthCheckItem(
                id = "database",
                title = "Belge Veritabanı (Room)",
                detail = "Bağlantı aktif • $docCount kayıtlı belge",
                status = HealthCheckStatus.OK
            )
        }.getOrElse { err ->
            CrashGuard.recordException(appContext, "Sistem Sağlık: Veritabanı", err)
            HealthCheckItem(
                id = "database",
                title = "Belge Veritabanı (Room)",
                detail = "Erişim hatası: ${err.message ?: err::class.java.simpleName}",
                status = HealthCheckStatus.ERROR
            )
        }
        results.add(dbItem)

        // 2. DataStore Preferences Check
        val prefsItem = runCatching {
            val prefs = SettingsPreferences(appContext).settings.first()
            HealthCheckItem(
                id = "datastore",
                title = "Ayarlar Deposu (DataStore)",
                detail = "Okunabiliyor • ${prefs.savedPdfProfiles.size} özel PDF profili",
                status = HealthCheckStatus.OK
            )
        }.getOrElse { err ->
            CrashGuard.recordException(appContext, "Sistem Sağlık: DataStore", err)
            HealthCheckItem(
                id = "datastore",
                title = "Ayarlar Deposu (DataStore)",
                detail = "Okuma hatası: ${err.message ?: err::class.java.simpleName}",
                status = HealthCheckStatus.ERROR
            )
        }
        results.add(prefsItem)

        // 3. Free Storage Space Check
        val storageItem = runCatching {
            val stat = StatFs(appContext.filesDir.absolutePath)
            val freeMb = (stat.availableBytes / (1024L * 1024L)).coerceAtLeast(0L)
            val status = when {
                freeMb < 200L -> HealthCheckStatus.ERROR
                freeMb < 800L -> HealthCheckStatus.WARNING
                else -> HealthCheckStatus.OK
            }
            val formatted = if (freeMb >= 1024L) {
                "%.1f GB boş alan".format(freeMb / 1024f)
            } else {
                "$freeMb MB boş alan"
            }
            HealthCheckItem(
                id = "storage",
                title = "Cihaz Depolama Alanı",
                detail = formatted,
                status = status
            )
        }.getOrElse {
            HealthCheckItem(
                id = "storage",
                title = "Cihaz Depolama Alanı",
                detail = "Alan bilgisi alınamadı",
                status = HealthCheckStatus.WARNING
            )
        }
        results.add(storageItem)

        // 4. Camera Permission
        val camGranted = ContextCompat.checkSelfPermission(
            appContext,
            Manifest.permission.CAMERA
        ) == PackageManager.PERMISSION_GRANTED
        results.add(
            HealthCheckItem(
                id = "camera_perm",
                title = "Kamera İzni",
                detail = if (camGranted) "İzin verildi" else "Henüz verilmedi (taramada sorulur)",
                status = if (camGranted) HealthCheckStatus.OK else HealthCheckStatus.WARNING
            )
        )

        // 5. Notification Permission (Android 13+)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val notifGranted = ContextCompat.checkSelfPermission(
                appContext,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            results.add(
                HealthCheckItem(
                    id = "notif_perm",
                    title = "Bildirim İzni",
                    detail = if (notifGranted) "Aktif" else "Kapalı (hatırlatıcılar için açılabilir)",
                    status = if (notifGranted) HealthCheckStatus.OK else HealthCheckStatus.WARNING
                )
            )
        }

        // 6. Biometric Hardware Check
        val bioReady = runCatching { BiometricHelper.canAuthenticate(appContext) }.getOrDefault(false)
        results.add(
            HealthCheckItem(
                id = "biometric",
                title = "Biyometrik Kilit Donanımı",
                detail = if (bioReady) "Kullanıma hazır" else "Kayıtlı biyometri yok veya desteklenmiyor",
                status = if (bioReady) HealthCheckStatus.OK else HealthCheckStatus.WARNING
            )
        )

        // 7. Error History Summary
        val crashCount = CrashGuard.reportHistory.value.size
        results.add(
            HealthCheckItem(
                id = "crash_history",
                title = "Kaydedilen Hata Günlüğü",
                detail = if (crashCount == 0) {
                    "Kayıtlı beklenmeyen hata yok"
                } else {
                    "$crashCount kayıt mevcut (Hata Günlüğünden inceleyin)"
                },
                status = if (crashCount == 0) HealthCheckStatus.OK else HealthCheckStatus.WARNING
            )
        )

        results
    }
}
