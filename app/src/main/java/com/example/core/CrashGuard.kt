package com.example.core

import android.content.Context
import android.content.Intent
import android.os.Handler
import android.os.Looper
import android.util.Log
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.File
import java.io.PrintWriter
import java.io.StringWriter
import java.net.URLDecoder
import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class CrashReport(
    val timestampMs: Long,
    val source: String,
    val exceptionClass: String,
    val message: String,
    val stackTrace: String
) {
    fun formattedSummary(): String {
        val dateStr = SimpleDateFormat("dd MMM yyyy HH:mm:ss", Locale.forLanguageTag("tr-TR"))
            .format(Date(timestampMs))
        return buildString {
            appendLine("Tarih: $dateStr")
            appendLine("Kaynak: $source")
            appendLine("Hata: $exceptionClass")
            if (message.isNotBlank()) appendLine("Mesaj: $message")
            appendLine("---")
            append(stackTrace.take(3500))
        }
    }
}

fun encodeCrashHistory(reports: List<CrashReport>, maxEntries: Int = CrashGuard.MAX_HISTORY_ENTRIES): String {
    return reports.take(maxEntries).joinToString(separator = "\n") { report ->
        val enc: (String) -> String = { URLEncoder.encode(it, StandardCharsets.UTF_8.name()) }
        listOf(
            report.timestampMs.toString(),
            enc(report.source),
            enc(report.exceptionClass),
            enc(report.message),
            enc(report.stackTrace.take(2500))
        ).joinToString(separator = "\t")
    }
}

fun decodeCrashHistory(raw: String?, maxEntries: Int = CrashGuard.MAX_HISTORY_ENTRIES): List<CrashReport> {
    if (raw.isNullOrBlank()) return emptyList()
    val dec: (String) -> String = {
        runCatching { URLDecoder.decode(it, StandardCharsets.UTF_8.name()) }.getOrDefault(it)
    }
    return raw.lineSequence()
        .map { it.trim() }
        .filter { it.isNotEmpty() }
        .mapNotNull { line ->
            val parts = line.split('\t')
            if (parts.size < 5) return@mapNotNull null
            val ts = parts[0].toLongOrNull() ?: return@mapNotNull null
            CrashReport(
                timestampMs = ts,
                source = dec(parts[1]),
                exceptionClass = dec(parts[2]),
                message = dec(parts[3]),
                stackTrace = dec(parts[4])
            )
        }
        .take(maxEntries)
        .toList()
}

fun formattedHistoryReport(reports: List<CrashReport>): String {
    if (reports.isEmpty()) return "Kayıtlı hata günlüğü bulunmuyor."
    return buildString {
        appendLine("docscanner Hata Günlüğü (${reports.size} kayıt)")
        appendLine("======================================")
        reports.forEachIndexed { idx, report ->
            appendLine()
            appendLine("#${idx + 1}")
            appendLine(report.formattedSummary())
        }
    }.trim()
}

/**
 * Prevents infinite UI crash loops by allowing recovery only up to [maxErrorsInWindow]
 * exceptions within [windowMs] milliseconds.
 */
class ErrorLoopGuard(
    private val maxErrorsInWindow: Int = 4,
    private val windowMs: Long = 2_000L
) {
    private val recentTimestamps = ArrayDeque<Long>()

    @Synchronized
    fun recordAndCheckEscalation(throwable: Throwable, nowMs: Long = System.currentTimeMillis()): Boolean {
        if (throwable is OutOfMemoryError || throwable is VirtualMachineError) {
            return true
        }
        while (recentTimestamps.isNotEmpty() && nowMs - recentTimestamps.first() > windowMs) {
            recentTimestamps.removeFirst()
        }
        recentTimestamps.addLast(nowMs)
        return recentTimestamps.size > maxErrorsInWindow
    }

    @Synchronized
    fun reset() {
        recentTimestamps.clear()
    }
}

/**
 * Global Error Boundary & local crash recorder for docscanner.
 *
 * - Captures main-thread UI exceptions (via a guarded Looper loop), uncaught background-thread
 *   exceptions, coroutine exceptions, and guarded action/navigation errors.
 * - Exposes [activeBoundaryError] so the Compose root can unmount the failing screen tree and
 *   show a meaningful Turkish recovery screen with Retry, Clear Cache & Retry, Home, and Copy.
 * - Persists a rolling history of up to [MAX_HISTORY_ENTRIES] reports in SharedPreferences.
 */
object CrashGuard {
    private const val TAG = "CrashGuard"
    private const val PREFS_NAME = "docscanner_crash_log"
    private const val KEY_TIMESTAMP = "last_crash_timestamp"
    private const val KEY_SOURCE = "last_crash_source"
    private const val KEY_EXCEPTION_CLASS = "last_crash_class"
    private const val KEY_MESSAGE = "last_crash_message"
    private const val KEY_STACK_TRACE = "last_crash_stack"
    private const val KEY_HISTORY = "crash_history_v1"
    private const val MAX_STACK_LENGTH = 4000
    const val MAX_HISTORY_ENTRIES = 10

    private var installed = false
    private var mainLoopGuardInstalled = false
    private val loopGuard = ErrorLoopGuard()

    private val _lastReport = MutableStateFlow<CrashReport?>(null)
    val lastReport: StateFlow<CrashReport?> = _lastReport.asStateFlow()

    private val _reportHistory = MutableStateFlow<List<CrashReport>>(emptyList())
    val reportHistory: StateFlow<List<CrashReport>> = _reportHistory.asStateFlow()

    private val _activeBoundaryError = MutableStateFlow<CrashReport?>(null)
    val activeBoundaryError: StateFlow<CrashReport?> = _activeBoundaryError.asStateFlow()

    private val _activeScreenLabel = MutableStateFlow("Ana Sayfa")
    val activeScreenLabel: StateFlow<String> = _activeScreenLabel.asStateFlow()

    @Volatile
    private var activeRoute: String? = "main"

    private val scanRoutes = setOf("camera", "crop", "enhance")

    fun install(context: Context) {
        val appContext = context.applicationContext ?: context
        val loadedHistory = loadHistory(appContext)
        _reportHistory.value = loadedHistory
        _lastReport.value = loadedHistory.firstOrNull() ?: loadReport(appContext)
        if (!installed) {
            installed = true
            val previous = Thread.getDefaultUncaughtExceptionHandler()
            Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
                if (throwable is CancellationException) return@setDefaultUncaughtExceptionHandler
                val currentScreen = _activeScreenLabel.value
                val reportSource = if (thread.name.equals("main", ignoreCase = true)) {
                    currentScreen
                } else {
                    "$currentScreen (${thread.name})"
                }
                val report = runCatching {
                    recordException(
                        context = appContext,
                        source = reportSource,
                        throwable = throwable,
                        synchronous = true
                    )
                }.getOrNull()

                val isMainThread = Looper.myLooper() == Looper.getMainLooper()
                val shouldEscalate = loopGuard.recordAndCheckEscalation(throwable)
                if (!shouldEscalate && report != null && (!isScanRoute(activeRoute) || !isMainThread)) {
                    _activeBoundaryError.value = report
                    return@setDefaultUncaughtExceptionHandler
                }
                previous?.uncaughtException(thread, throwable)
            }
        }
        installMainThreadLoopGuard(appContext)
    }

    private fun installMainThreadLoopGuard(appContext: Context) {
        if (mainLoopGuardInstalled) return
        val mainLooper = runCatching { Looper.getMainLooper() }.getOrNull() ?: return
        mainLoopGuardInstalled = true
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Handler(mainLooper).post {
            while (true) {
                try {
                    Looper.loop()
                    break
                } catch (ce: CancellationException) {
                    Log.d(TAG, "Ignored CancellationException on main looper", ce)
                } catch (t: Throwable) {
                    val source = _activeScreenLabel.value.ifBlank { "Uygulama Ekranı" }
                    val report = runCatching {
                        recordException(
                            context = appContext,
                            source = source,
                            throwable = t,
                            synchronous = true
                        )
                    }.getOrNull()

                    val shouldEscalate = loopGuard.recordAndCheckEscalation(t)
                    if (shouldEscalate || report == null) {
                        previous?.uncaughtException(Thread.currentThread(), t)
                        throw t
                    }
                    _activeBoundaryError.value = report
                }
            }
        }
    }

    fun setActiveScreen(label: String, route: String? = null) {
        val clean = label.trim()
        if (clean.isNotEmpty()) {
            _activeScreenLabel.value = clean
        }
        if (route != null) {
            activeRoute = route
        }
    }

    fun isScanRoute(route: String?): Boolean {
        if (route.isNullOrBlank()) return false
        val base = route.substringBefore("/").substringBefore("?").lowercase(Locale.ROOT)
        return base in scanRoutes
    }

    fun resolveScreenLabelForRoute(route: String?): String {
        if (route.isNullOrBlank()) return "Uygulama Ekranı"
        val base = route.substringBefore("/").substringBefore("?").lowercase(Locale.ROOT)
        return when (base) {
            "main" -> "Ana Menü"
            "camera" -> "Kamera Tarayıcı"
            "crop" -> "Kırpma Ekranı"
            "enhance" -> "Görüntü İyileştirme"
            "detail" -> "Belge Detayı"
            "ocr" -> "OCR Metin Ekranı"
            "signatures" -> "İmza Stüdyosu"
            "sign_placement" -> "İmza Yerleştirme"
            "annotate" -> "Not & İşaretleme"
            "trash" -> "Çöp Kutusu"
            "vault" -> "Gizli Kasa"
            "pin_setup" -> "PIN Kurulumu"
            "pin_vault" -> "Kasa Kilidi"
            "backup" -> "Yedekleme"
            "cloud_archive" -> "Bulut Arşivi"
            "id_a4" -> "Kimlik A4 Birleştirme"
            "split_pages" -> "Sayfa Ayırma"
            "receipt_report" -> "Fiş / Fatura Raporu"
            "reminders" -> "Hatırlatıcılar"
            "business_card" -> "Kartvizit Okuyucu"
            "document_chat" -> "Belge Sohbeti"
            "table_extract" -> "Tablo Çıkarma"
            "contract_analysis" -> "Sözleşme Analizi"
            "document_reply" -> "Yanıt Taslağı"
            "handwriting" -> "El Yazısı Tanıma"
            "pdf_security" -> "PDF Güvenlik"
            "expiry_dashboard" -> "Son Kullanma Takibi"
            "deadline_calendar" -> "Tarih Takvimi"
            "pdf_image_extract" -> "PDF Görsel Çıkarma"
            "document_compare" -> "Belge Karşılaştırma"
            "study_flashcards" -> "Çalışma Kartları"
            "pdf_organizer" -> "PDF Düzenleyici"
            "storage_hygiene" -> "Depolama Temizliği"
            "plain_language" -> "Sade Türkçe Özet"
            "audio_reader" -> "Sesli Okuyucu"
            "pdf_compressor" -> "PDF Sıkıştırma"
            "key_entities" -> "Önemli Bilgiler"
            "zip_export" -> "ZIP Dışa Aktarma"
            "timeline" -> "Zaman Çizelgesi"
            "quick_message" -> "Hızlı Mesaj"
            "external_pdf_merge" -> "PDF Birleştirme"
            "meeting_minutes" -> "Toplantı Tutanağı"
            "external_pdf_split" -> "PDF Bölme"
            "warranty_guide" -> "Garanti Rehberi"
            "qr_archive_label" -> "QR Arşiv Etiketi"
            "smart_redaction" -> "Akıllı Gizleme"
            "pdf_high_res" -> "Yüksek Çözünürlüklü PDF"
            "presentation_deck" -> "Sunum Oluşturucu"
            "batch_qr_sheet" -> "Toplu QR Sayfası"
            "multi_doc_briefing" -> "Çoklu Belge Özeti"
            "portfolio_pdf" -> "Portfolyo PDF"
            "form_extractor" -> "Form Çıkarma"
            "pdf_watermark" -> "Filigran Aracı"
            "bilingual_translate" -> "Çift Dilli Çeviri"
            "pdf_a4_normalizer" -> "A4 Standartlaştırma"
            "anomaly_audit" -> "Anomali Denetimi"
            "pdf_nup_layout" -> "Çoklu Sayfa Yerleşimi"
            "pdf_privacy_packager" -> "Gizlilik Paketleyici"
            "pdf_booklet_trim" -> "Kitapçık & Kenar Kırpma"
            "pdf_form_fill" -> "PDF Form Doldurma"
            "archive_assistant" -> "Arşiv Yardımcısı"
            "daily_control_center" -> "Günlük Kontrol Merkezi"
            "archive_stats" -> "Arşiv İstatistikleri"
            "inventory" -> "Envanter"
            "contacts_directory" -> "Kişiler Rehberi"
            "template_library" -> "Şablon Kütüphanesi"
            else -> "Ekran: $base"
        }
    }

    fun reportAndShowBoundary(
        context: Context,
        source: String,
        throwable: Throwable
    ): CrashReport {
        val report = recordException(context, source, throwable)
        _activeBoundaryError.value = report
        return report
    }

    fun dismissBoundaryError(resetLoopGuard: Boolean = true) {
        _activeBoundaryError.value = null
        if (resetLoopGuard) {
            loopGuard.reset()
        }
    }

    fun recordException(
        context: Context,
        source: String,
        throwable: Throwable,
        synchronous: Boolean = false
    ): CrashReport {
        val report = buildReport(source, throwable)
        Log.e(TAG, "Recorded error from $source: ${throwable.message}", throwable)
        val updatedHistory = (listOf(report) + _reportHistory.value)
            .distinctBy { "${it.timestampMs}_${it.exceptionClass}_${it.source}" }
            .take(MAX_HISTORY_ENTRIES)
        _reportHistory.value = updatedHistory
        _lastReport.value = report
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val editor = prefs.edit()
            .putLong(KEY_TIMESTAMP, report.timestampMs)
            .putString(KEY_SOURCE, report.source)
            .putString(KEY_EXCEPTION_CLASS, report.exceptionClass)
            .putString(KEY_MESSAGE, report.message)
            .putString(KEY_STACK_TRACE, report.stackTrace)
            .putString(KEY_HISTORY, encodeCrashHistory(updatedHistory))
        if (synchronous) {
            editor.commit()
        } else {
            editor.apply()
        }
        return report
    }

    fun buildReport(
        source: String,
        throwable: Throwable,
        timestampMs: Long = System.currentTimeMillis()
    ): CrashReport {
        val sw = StringWriter()
        throwable.printStackTrace(PrintWriter(sw))
        val compactStack = sw.toString().take(MAX_STACK_LENGTH)
        return CrashReport(
            timestampMs = timestampMs,
            source = source.trim().ifBlank { "Bilinmeyen kaynak" }.take(120),
            exceptionClass = throwable::class.java.simpleName.ifBlank { "Throwable" },
            message = throwable.message.orEmpty().trim().take(500),
            stackTrace = compactStack
        )
    }

    fun loadReport(context: Context): CrashReport? {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val ts = prefs.getLong(KEY_TIMESTAMP, 0L)
        if (ts <= 0L) return null
        val cls = prefs.getString(KEY_EXCEPTION_CLASS, null).orEmpty()
        if (cls.isBlank()) return null
        return CrashReport(
            timestampMs = ts,
            source = prefs.getString(KEY_SOURCE, "Uygulama").orEmpty(),
            exceptionClass = cls,
            message = prefs.getString(KEY_MESSAGE, "").orEmpty(),
            stackTrace = prefs.getString(KEY_STACK_TRACE, "").orEmpty()
        )
    }

    fun loadHistory(context: Context): List<CrashReport> {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val decoded = decodeCrashHistory(prefs.getString(KEY_HISTORY, null))
        if (decoded.isNotEmpty()) return decoded
        return listOfNotNull(loadReport(context))
    }

    fun clearReport(context: Context) {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().clear().apply()
        _lastReport.value = null
        _reportHistory.value = emptyList()
    }

    fun shareReportText(context: Context, text: String, subject: String = "docscanner Hata Günlüğü") {
        runCatching {
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_SUBJECT, subject)
                putExtra(Intent.EXTRA_TEXT, text)
            }
            val chooser = Intent.createChooser(intent, subject).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(chooser)
        }.onFailure {
            Log.w(TAG, "Unable to launch share sheet for crash report", it)
        }
    }

    /**
     * Safely clears only transient cache/export directories without touching documents or Room DB.
     */
    fun clearTempCacheSafe(context: Context): Long {
        var freedBytes = 0L
        val dirs = listOfNotNull(
            context.cacheDir,
            File(context.filesDir, "temp"),
            File(context.cacheDir, "exports")
        )
        dirs.forEach { dir ->
            if (!dir.exists()) return@forEach
            runCatching {
                dir.walkBottomUp().forEach { file ->
                    if (file != dir && file.isFile) {
                        val size = file.length()
                        if (file.delete()) {
                            freedBytes += size
                        }
                    }
                }
            }
        }
        return freedBytes
    }

    fun coroutineExceptionHandler(
        context: Context,
        source: String,
        showBoundary: Boolean = false
    ): CoroutineExceptionHandler = CoroutineExceptionHandler { _, throwable ->
        if (throwable is CancellationException) return@CoroutineExceptionHandler
        val report = recordException(context, source, throwable)
        if (showBoundary) {
            _activeBoundaryError.value = report
        }
    }

    inline fun safeRun(
        context: Context,
        source: String,
        showBoundary: Boolean = true,
        onError: (CrashReport) -> Unit = {},
        block: () -> Unit
    ) {
        try {
            block()
        } catch (ce: CancellationException) {
            throw ce
        } catch (t: Throwable) {
            val report = if (showBoundary) {
                reportAndShowBoundary(context, source, t)
            } else {
                recordException(context, source, t)
            }
            onError(report)
        }
    }
}
