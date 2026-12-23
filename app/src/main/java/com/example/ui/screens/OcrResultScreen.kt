package com.example.ui.screens

import android.content.Intent
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.FormatAlignLeft
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Compare
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Spellcheck
import androidx.compose.material.icons.rounded.StopCircle
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material.icons.rounded.TableRows
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.scanner.OcrRepairMode
import com.example.scanner.TranslateLanguage
import com.example.viewmodel.OcrStudioState
import java.io.File
import java.util.Locale
import java.util.UUID

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OcrResultScreen(
    state: OcrStudioState,
    onTextChange: (String) -> Unit,
    onTranslate: (TranslateLanguage) -> Unit,
    onPolishText: () -> Unit = {},
    onRepairWithMode: (OcrRepairMode) -> Unit = { onPolishText() },
    onUndoOcr: () -> Unit = {},
    onOpenTableExtract: (() -> Unit)? = null,
    onSaveToDocument: () -> Unit,
    onShareTxt: () -> Unit,
    onExportDocx: () -> Unit = {},
    onCopiedNotice: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }
    val clipboard = LocalClipboardManager.current
    val context = LocalContext.current
    val editorFocusRequester = remember { FocusRequester() }

    val previewPath = remember(state.readableImagePath, state.sourceImagePath) {
        listOfNotNull(state.readableImagePath, state.sourceImagePath)
            .firstOrNull { path -> path.isNotBlank() && File(path).exists() }
    }
    var showSplitView by remember(previewPath) { mutableStateOf(previewPath != null) }

    var ttsReady by remember { mutableStateOf(false) }
    var isSpeaking by remember { mutableStateOf(false) }
    var speechRate by remember { mutableFloatStateOf(1.0f) }
    var ttsInstance by remember { mutableStateOf<TextToSpeech?>(null) }

    DisposableEffect(context) {
        val mainHandler = Handler(Looper.getMainLooper())
        var engine: TextToSpeech? = null
        engine = TextToSpeech(context.applicationContext) { status ->
            if (status == TextToSpeech.SUCCESS) {
                engine?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(utteranceId: String?) {
                        mainHandler.post { isSpeaking = true }
                    }

                    override fun onDone(utteranceId: String?) {
                        mainHandler.post { isSpeaking = false }
                    }

                    @Deprecated("Deprecated in Java")
                    override fun onError(utteranceId: String?) {
                        mainHandler.post { isSpeaking = false }
                    }

                    override fun onError(utteranceId: String?, errorCode: Int) {
                        mainHandler.post { isSpeaking = false }
                    }
                })
                mainHandler.post { ttsReady = true }
            }
        }
        ttsInstance = engine
        onDispose {
            mainHandler.removeCallbacksAndMessages(null)
            engine?.stop()
            engine?.shutdown()
            ttsInstance = null
        }
    }

    fun resolveLocale(languageLabel: String): Locale {
        val norm = languageLabel.trim().lowercase(Locale("tr", "TR"))
        return when {
            norm.contains("ingiliz") || norm.contains("english") -> Locale.US
            norm.contains("alman") || norm.contains("german") -> Locale.GERMANY
            norm.contains("frans") || norm.contains("french") -> Locale.FRANCE
            norm.contains("ispany") || norm.contains("spanish") -> Locale("es", "ES")
            norm.contains("arap") || norm.contains("arabic") -> Locale("ar", "SA")
            else -> Locale("tr", "TR")
        }
    }

    fun toggleSpeech() {
        val engine = ttsInstance ?: return
        if (isSpeaking) {
            engine.stop()
            isSpeaking = false
            return
        }
        val cleanText = state.text.trim()
        if (cleanText.isEmpty()) return
        val locale = resolveLocale(state.detectedLanguage)
        val avail = engine.isLanguageAvailable(locale)
        if (avail >= TextToSpeech.LANG_AVAILABLE) {
            engine.language = locale
        } else {
            engine.language = Locale.getDefault()
        }
        engine.setSpeechRate(speechRate)
        val utteranceId = UUID.randomUUID().toString()
        val maxLen = TextToSpeech.getMaxSpeechInputLength().coerceAtLeast(1000)
        val toSpeak = cleanText.take(maxLen)
        engine.speak(toSpeak, TextToSpeech.QUEUE_FLUSH, null, utteranceId)
        isSpeaking = true
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface),
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("ocr_back_button")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Geri")
                    }
                },
                title = {
                    Column {
                        Text(state.title, style = MaterialTheme.typography.titleMedium, maxLines = 1)
                        Text(
                            text = if (state.detectedLanguage.isNotBlank()) "Algılanan dil: ${state.detectedLanguage}" else "Yapay Zeka OCR ve Çeviri",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                },
                actions = {
                    if (previewPath != null) {
                        IconButton(
                            onClick = { showSplitView = !showSplitView },
                            modifier = Modifier.testTag("ocr_split_view_toggle")
                        ) {
                            Icon(
                                imageVector = if (showSplitView) Icons.Rounded.Description else Icons.Rounded.Compare,
                                contentDescription = if (showSplitView) "Tam ekran metin" else "Görsel ile karşılaştır",
                                tint = if (showSplitView) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    if (state.documentId != null) {
                        IconButton(
                            onClick = onSaveToDocument,
                            enabled = state.text.isNotBlank(),
                            modifier = Modifier.testTag("ocr_save_document_button")
                        ) {
                            Icon(Icons.Rounded.Save, contentDescription = "Belgeye kaydet")
                        }
                    }
                }
            )
        },
        bottomBar = {
            Surface(color = MaterialTheme.colorScheme.surface, shadowElevation = 6.dp) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            clipboard.setText(AnnotatedString(state.text))
                            onCopiedNotice()
                        },
                        enabled = state.text.isNotBlank(),
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("ocr_copy_button")
                    ) {
                        Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Kopyala", maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = onExportDocx,
                        enabled = state.text.isNotBlank(),
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("ocr_export_docx_button")
                    ) {
                        Icon(Icons.Rounded.Description, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Word", maxLines = 1)
                    }
                    Button(
                        onClick = onShareTxt,
                        enabled = state.text.isNotBlank(),
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("ocr_share_txt_button")
                    ) {
                        Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("TXT", maxLines = 1)
                    }
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Translate strip
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Translate, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Çevir:", style = MaterialTheme.typography.labelMedium)
                Spacer(modifier = Modifier.width(6.dp))
                LazyRow(
                    contentPadding = PaddingValues(end = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(TranslateLanguage.entries) { lang ->
                        FilterChip(
                            selected = state.detectedLanguage.equals(lang.label, ignoreCase = true),
                            onClick = { onTranslate(lang) },
                            enabled = state.text.isNotBlank() && !state.isTranslating && !state.isLoading,
                            label = { Text(lang.label, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }
            }

            // On-Device Text-to-Speech (Read Aloud) Bar
            if (!state.isLoading && state.text.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (isSpeaking) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerLow
                    },
                    border = BorderStroke(
                        1.dp,
                        if (isSpeaking) {
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)
                        } else {
                            MaterialTheme.colorScheme.outlineVariant
                        }
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            onClick = { toggleSpeech() },
                            enabled = ttsReady,
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.testTag("ocr_tts_toggle_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = if (isSpeaking) Icons.Rounded.StopCircle else Icons.Rounded.VolumeUp,
                                    contentDescription = if (isSpeaking) "Durdur" else "Sesli Oku",
                                    tint = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = if (isSpeaking) "Durdur" else "Dinle",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onPrimary
                                )
                            }
                        }
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            items(listOf(0.75f, 1.0f, 1.25f, 1.5f)) { rate ->
                                val selected = speechRate == rate
                                val label = if (rate == 1.0f) "1x" else "${rate}x"
                                FilterChip(
                                    selected = selected,
                                    onClick = {
                                        speechRate = rate
                                        if (isSpeaking) {
                                            ttsInstance?.setSpeechRate(rate)
                                        }
                                    },
                                    label = { Text(label, style = MaterialTheme.typography.labelSmall) },
                                    modifier = Modifier.testTag("ocr_tts_rate_${label}")
                                )
                            }
                        }
                    }
                }
            }

            if (state.error != null) {
                Surface(
                    color = MaterialTheme.colorScheme.errorContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.4f)),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.ErrorOutline, contentDescription = null, tint = MaterialTheme.colorScheme.onErrorContainer)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(state.error, color = MaterialTheme.colorScheme.onErrorContainer, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }

            when {
                state.isLoading -> {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        if (state.batchTotalPages > 1) {
                            val progress = (state.batchCurrentPage.toFloat() / state.batchTotalPages.toFloat()).coerceIn(0f, 1f)
                            Text(
                                text = "Toplu OCR: Sayfa ${state.batchCurrentPage} / ${state.batchTotalPages} okunuyor…",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            LinearProgressIndicator(
                                progress = { progress },
                                modifier = Modifier
                                    .fillMaxWidth(0.78f)
                                    .height(8.dp)
                                    .testTag("ocr_batch_progress")
                            )
                            if (state.text.isNotBlank()) {
                                Spacer(modifier = Modifier.height(14.dp))
                                Text(
                                    text = "${state.text.length} karakter okundu…",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        } else {
                            CircularProgressIndicator()
                            Spacer(modifier = Modifier.height(12.dp))
                            Text("Metin yapay zeka ile okunuyor…", style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }

                else -> {
                    val wordCount = state.text.split(Regex("\\s+")).count { it.isNotBlank() }
                    val charCount = state.text.length

                    // Status + Undo + Word/Char badge
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (state.isTranslating) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = state.activeRepairMode?.let { "${it.label} uygulanıyor…" } ?: "İşleniyor…",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        } else {
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(
                                    text = "$wordCount kelime • $charCount karakter",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }

                        if (state.previousTextForUndo != null && !state.isTranslating) {
                            AssistChip(
                                onClick = onUndoOcr,
                                label = { Text("Geri Al", style = MaterialTheme.typography.labelSmall) },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.Undo,
                                        contentDescription = "Son değişikliği geri al",
                                        modifier = Modifier.size(16.dp)
                                    )
                                },
                                modifier = Modifier.testTag("ocr_undo_button")
                            )
                        }
                    }

                    // One-Tap Edit, Copy & Plain-Text Share Quick Actions
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        AssistChip(
                            onClick = { editorFocusRequester.requestFocus() },
                            enabled = !state.isLoading,
                            label = { Text("Düzenle", style = MaterialTheme.typography.labelSmall) },
                            leadingIcon = {
                                Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(15.dp))
                            },
                            modifier = Modifier.testTag("ocr_quick_edit_button")
                        )
                        AssistChip(
                            onClick = {
                                clipboard.setText(AnnotatedString(state.text))
                                onCopiedNotice()
                            },
                            enabled = state.text.isNotBlank(),
                            label = { Text("Kopyala", style = MaterialTheme.typography.labelSmall) },
                            leadingIcon = {
                                Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(15.dp))
                            },
                            modifier = Modifier.testTag("ocr_quick_copy_button")
                        )
                        AssistChip(
                            onClick = {
                                val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_SUBJECT, state.title)
                                    putExtra(Intent.EXTRA_TEXT, state.text)
                                }
                                context.startActivity(Intent.createChooser(sendIntent, "Metni Paylaş"))
                            },
                            enabled = state.text.isNotBlank(),
                            label = { Text("Metni Paylaş", style = MaterialTheme.typography.labelSmall) },
                            leadingIcon = {
                                Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(15.dp))
                            },
                            modifier = Modifier.testTag("ocr_quick_share_plain_button")
                        )
                    }

                    // One-Tap Edit, Copy & Plain-Text Share Quick Actions
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        AssistChip(
                            onClick = { editorFocusRequester.requestFocus() },
                            enabled = !state.isLoading,
                            label = { Text("Düzenle", style = MaterialTheme.typography.labelSmall) },
                            leadingIcon = {
                                Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(15.dp))
                            },
                            modifier = Modifier.testTag("ocr_quick_edit_button")
                        )
                        AssistChip(
                            onClick = {
                                clipboard.setText(AnnotatedString(state.text))
                                onCopiedNotice()
                            },
                            enabled = state.text.isNotBlank(),
                            label = { Text("Kopyala", style = MaterialTheme.typography.labelSmall) },
                            leadingIcon = {
                                Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(15.dp))
                            },
                            modifier = Modifier.testTag("ocr_quick_copy_button")
                        )
                        AssistChip(
                            onClick = {
                                val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_SUBJECT, state.title)
                                    putExtra(Intent.EXTRA_TEXT, state.text)
                                }
                                context.startActivity(Intent.createChooser(sendIntent, "Metni Paylaş"))
                            },
                            enabled = state.text.isNotBlank(),
                            label = { Text("Metni Paylaş", style = MaterialTheme.typography.labelSmall) },
                            leadingIcon = {
                                Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(15.dp))
                            },
                            modifier = Modifier.testTag("ocr_quick_share_plain_button")
                        )
                    }

                    // AI Repair & Table Extractor Action Strip
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(end = 4.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        items(OcrRepairMode.entries) { mode ->
                            val isActiveMode = state.isTranslating && state.activeRepairMode == mode
                            val icon = when (mode) {
                                OcrRepairMode.SPELLING_PUNCTUATION -> Icons.Rounded.Spellcheck
                                OcrRepairMode.FORMAT_CLEAN -> Icons.AutoMirrored.Rounded.FormatAlignLeft
                                OcrRepairMode.TABLE_REPAIR -> Icons.Rounded.TableRows
                            }
                            AssistChip(
                                onClick = { onRepairWithMode(mode) },
                                enabled = state.text.isNotBlank() && !state.isTranslating && !state.isLoading,
                                label = {
                                    Text(
                                        text = mode.label,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                },
                                leadingIcon = {
                                    if (isActiveMode) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(15.dp),
                                            strokeWidth = 2.dp
                                        )
                                    } else {
                                        Icon(
                                            imageVector = icon,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                },
                                colors = AssistChipDefaults.assistChipColors(
                                    containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                                    labelColor = MaterialTheme.colorScheme.onPrimaryContainer
                                ),
                                modifier = Modifier.testTag("ocr_repair_${mode.key.lowercase()}")
                            )
                        }

                        if (onOpenTableExtract != null) {
                            item {
                                AssistChip(
                                    onClick = onOpenTableExtract,
                                    enabled = !state.isTranslating && !state.isLoading,
                                    label = {
                                        Text(
                                            text = "Tablo Çıkar",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Rounded.TableChart,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.tertiary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    },
                                    colors = AssistChipDefaults.assistChipColors(
                                        containerColor = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.6f),
                                        labelColor = MaterialTheme.colorScheme.onTertiaryContainer
                                    ),
                                    modifier = Modifier.testTag("ocr_open_table_extract_button")
                                )
                            }
                        }
                    }

                    // Adaptive Split-View Comparison or Full-Screen Editor
                    BoxWithConstraints(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                    ) {
                        val isWide = maxWidth >= 600.dp
                        val editorField: @Composable (Modifier) -> Unit = { mod ->
                            OutlinedTextField(
                                value = state.text,
                                onValueChange = onTextChange,
                                placeholder = {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Rounded.Description, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Çıkarılan metin burada görünecek")
                                    }
                                },
                                shape = RoundedCornerShape(14.dp),
                                modifier = mod
                                    .focusRequester(editorFocusRequester)
                                    .testTag("ocr_text_editor")
                            )
                        }

                        if (showSplitView && previewPath != null) {
                            if (isWide) {
                                Row(
                                    modifier = Modifier.fillMaxSize(),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    ZoomableOcrPreviewPane(
                                        imagePath = previewPath,
                                        modifier = Modifier
                                            .weight(0.46f)
                                            .fillMaxHeight()
                                    )
                                    editorField(
                                        Modifier
                                            .weight(0.54f)
                                            .fillMaxHeight()
                                    )
                                }
                            } else {
                                Column(
                                    modifier = Modifier.fillMaxSize(),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    ZoomableOcrPreviewPane(
                                        imagePath = previewPath,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .weight(0.42f)
                                    )
                                    editorField(
                                        Modifier
                                            .fillMaxWidth()
                                            .weight(0.58f)
                                    )
                                }
                            }
                        } else {
                            editorField(Modifier.fillMaxSize())
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ZoomableOcrPreviewPane(
    imagePath: String,
    modifier: Modifier = Modifier
) {
    var scale by remember(imagePath) { mutableFloatStateOf(1f) }
    var offsetX by remember(imagePath) { mutableFloatStateOf(0f) }
    var offsetY by remember(imagePath) { mutableFloatStateOf(0f) }
    var containerSize by remember { mutableStateOf(IntSize.Zero) }

    fun clampOffsets(targetScale: Float, rawX: Float, rawY: Float): Pair<Float, Float> {
        if (targetScale <= 1.01f || containerSize.width == 0 || containerSize.height == 0) {
            return 0f to 0f
        }
        val maxX = (containerSize.width * (targetScale - 1f)) / 2f
        val maxY = (containerSize.height * (targetScale - 1f)) / 2f
        return rawX.coerceIn(-maxX, maxX) to rawY.coerceIn(-maxY, maxY)
    }

    val isZoomed = scale > 1.05f || offsetX != 0f || offsetY != 0f

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .testTag("ocr_split_image_pane")
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .onSizeChanged { containerSize = it }
                .pointerInput(imagePath) {
                    detectTapGestures(
                        onDoubleTap = {
                            if (scale > 1.05f) {
                                scale = 1f
                                offsetX = 0f
                                offsetY = 0f
                            } else {
                                scale = 2.2f
                            }
                        }
                    )
                }
                .pointerInput(imagePath) {
                    detectTransformGestures { _, pan, zoom, _ ->
                        val nextScale = (scale * zoom).coerceIn(1f, 4f)
                        val (cx, cy) = clampOffsets(nextScale, offsetX + pan.x, offsetY + pan.y)
                        scale = nextScale
                        offsetX = cx
                        offsetY = cy
                    }
                }
        ) {
            AsyncImage(
                model = File(imagePath),
                contentDescription = "Kaynak belge görseli",
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        scaleX = scale
                        scaleY = scale
                        translationX = offsetX
                        translationY = offsetY
                    }
            )

            Surface(
                shape = RoundedCornerShape(8.dp),
                color = MaterialTheme.colorScheme.scrim.copy(alpha = 0.62f),
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(8.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.inverseOnSurface,
                        modifier = Modifier.size(12.dp)
                    )
                    Text(
                        text = if (isZoomed) "%${(scale * 100).toInt()}" else "Kaynak Görsel",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.inverseOnSurface
                    )
                }
            }

            if (isZoomed) {
                IconButton(
                    onClick = {
                        scale = 1f
                        offsetX = 0f
                        offsetY = 0f
                    },
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(2.dp)
                        .testTag("ocr_preview_reset_zoom")
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(MaterialTheme.colorScheme.scrim.copy(alpha = 0.62f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.RestartAlt,
                            contentDescription = "Yakınlaştırmayı sıfırla",
                            tint = MaterialTheme.colorScheme.inverseOnSurface,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}
