package com.example.core

import android.content.ClipData
import android.content.Context
import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.platform.Clipboard

suspend fun safeCopyPlainText(
    context: Context,
    clipboard: Clipboard,
    label: String,
    text: String,
    source: String,
    onSuccess: (() -> Unit)? = null
): Boolean {
    return runCatching {
        clipboard.setClipEntry(ClipEntry(ClipData.newPlainText(label, text)))
    }.onSuccess {
        onSuccess?.invoke()
    }.onFailure { err ->
        CrashGuard.recordException(context, source, err)
    }.isSuccess
}
