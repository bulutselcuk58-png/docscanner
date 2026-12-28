package com.example.core

import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.activity.result.ActivityResultLauncher
import androidx.core.content.FileProvider
import java.io.File

fun <I> safeLaunchActivityResult(
    context: Context,
    launcher: ActivityResultLauncher<I>,
    input: I,
    source: String,
    fallbackMessage: String = "Sistem dosya seçicisi açılamadı."
): Boolean {
    return runCatching {
        launcher.launch(input)
    }.onFailure { err ->
        CrashGuard.recordException(context, source, err)
        Toast.makeText(context, fallbackMessage, Toast.LENGTH_SHORT).show()
    }.isSuccess
}

fun safeStartActivity(
    context: Context,
    intent: Intent,
    source: String,
    fallbackMessage: String = "Bu işlemi açabilecek uygulama bulunamadı."
): Boolean {
    return runCatching {
        context.startActivity(intent)
    }.onFailure { err ->
        CrashGuard.recordException(context, source, err)
        Toast.makeText(context, fallbackMessage, Toast.LENGTH_SHORT).show()
    }.isSuccess
}

fun safeSharePlainText(
    context: Context,
    subject: String,
    text: String,
    chooserTitle: String = "Metni Paylaş",
    source: String = "Metin Paylaşımı"
): Boolean {
    val sendIntent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        if (subject.isNotBlank()) putExtra(Intent.EXTRA_SUBJECT, subject)
        putExtra(Intent.EXTRA_TEXT, text)
    }
    return safeStartActivity(
        context = context,
        intent = Intent.createChooser(sendIntent, chooserTitle),
        source = source,
        fallbackMessage = "Paylaşım uygulaması bulunamadı."
    )
}

fun safeOpenPdfFile(
    context: Context,
    file: File,
    source: String = "PDF Dosyası Aç"
): Boolean {
    if (!file.exists()) {
        Toast.makeText(context, "PDF dosyası bulunamadı.", Toast.LENGTH_SHORT).show()
        return false
    }
    return runCatching {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val viewIntent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/pdf")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        safeStartActivity(
            context = context,
            intent = Intent.createChooser(viewIntent, "PDF Görüntüleyici Seç"),
            source = source,
            fallbackMessage = "Cihazda PDF görüntüleyici uygulama bulunamadı."
        )
    }.onFailure { err ->
        CrashGuard.recordException(context, source, err)
        Toast.makeText(context, "PDF açılamadı.", Toast.LENGTH_SHORT).show()
    }.getOrDefault(false)
}

