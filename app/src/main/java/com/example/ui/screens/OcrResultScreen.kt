package com.example.ui.screens

import android.content.ClipData
import android.content.Intent
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Compare
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Spellcheck
import androidx.compose.material.icons.rounded.StopCircle
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material.icons.rounded.TableRows
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Translate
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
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
import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.core.CrashGuard
import com.example.core.safeCopyPlainText
import com.example.core.safeSharePlainText
import com.example.scanner.OcrEngineMode
import com.example.scanner.OcrRepairMode
import com.example.scanner.TranslateLanguage
import com.example.ui.components.OcrExportQuickRow
import com.example.ui.components.OcrInlineSearchBar
import com.example.ui.components.buildOcrSearchHighlightedText
import com.example.ui.components.computeOcrTextStats
import com.example.ui.components.extractActiveOcrMatchLine
import com.example.ui.components.extractMatchingOcrLines
import com.example.ui.components.findTurkishMatchRanges
import com.example.ui.components.formatOcrAsMarkdown
import com.example.ui.components.formatMatchingOcrLinesForCopy
import com.example.ui.components.sanitizeOcrExportBaseName
import com.example.ui.components.stepOcrMatchIndex
import com.example.viewmodel.OcrStudioState
import java.io.File
import java.util.Locale
import java.util.UUID
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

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
    onRetryOcr: (() -> Unit)? = null,
    onSwitchEngine: (OcrEngineMode) -> Unit = {},
    onRedetectLanguage: () -> Unit = {},
    onCopiedNotice: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }
    val clipboard = LocalClipboard.current
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val editorFocusRequester = remember { FocusRequester() }
    val searchFocusRequester = remember { FocusRequester() }

    val previewPath = remember(state.readableImagePath, state.sourceImagePath) {
        listOfNotNull(state.readableImagePath, state.sourceImagePath)
            .firstOrNull { path -> path.isNotBlank() && File(path).exists() }
    }
    var showSplitView by remember(previewPath) { mutableStateOf(previewPath != null) }
    var showInlineSearch by remember { mutableStateOf(false) }
    var inlineSearchQuery by remember { mutableStateOf("") }
    var activeMatchIndex by remember { mutableIntStateOf(0) }
    var showSearchHighlightView by remember { mutableStateOf(true) }
    var justCopied by remember { mutableStateOf(false) }
    LaunchedEffect(justCopied) {
        if (justCopied) {
            delay(1800)
            justCopied = false
        }
    }
    LaunchedEffect(showInlineSearch) {
        if (showInlineSearch) {
            delay(60)
            runCatching { searchFocusRequester.requestFocus() }
        }
    }

    val txtExportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/plain")
    ) { uri ->
        if (uri != null) {
            val exportText = state.text
            if (exportText.isBlank()) {
                Toast.makeText(context, "Dışa aktarılacak metin boş", Toast.LENGTH_SHORT).show()
                return@rememberLauncherForActivityResult
            }
            scope.launch {
                val res = runCatching {
                    withContext(Dispatchers.IO) {
                        val out = context.contentResolver.openOutputStream(uri)
                            ?: error("Dosya çıkış akışı açılamadı")
                        out.use { stream ->
                            stream.write(exportText.toByteArray(Charsets.UTF_8))
                            stream.flush()
                        }
                    }
                }
                res.onSuccess {
                    Toast.makeText(context, "TXT dosyası kaydedildi", Toast.LENGTH_SHORT).show()
                }.onFailure { err ->
                    if (err is CancellationException) throw err
                    CrashGuard.recordException(context, "OCR TXT Dışa Aktarma", err)
                    Toast.makeText(context, "TXT kaydedilemedi", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    val mdExportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/markdown")
    ) { uri ->
        if (uri != null) {
            val exportText = state.text
            if (exportText.isBlank()) {
                Toast.makeText(context, "Dışa aktarılacak metin boş", Toast.LENGTH_SHORT).show()
                return@rememberLauncherForActivityResult
            }
            val stats = computeOcrTextStats(exportText)
            val md = formatOcrAsMarkdown(state.title, exportText, stats.wordCount)
            scope.launch {
                val res = runCatching {
                    withContext(Dispatchers.IO) {
                        val out = context.contentResolver.openOutputStream(uri)
                            ?: error("Dosya çıkış akışı açılamadı")
                        out.use { stream ->
                            stream.write(md.toByteArray(Charsets.UTF_8))
                            stream.flush()
                        }
                    }
                }
                res.onSuccess {
                    Toast.makeText(context, "Markdown dosyası kaydedildi", Toast.LENGTH_SHORT).show()
                }.onFailure { err ->
                    if (err is CancellationException) throw err
                    CrashGuard.recordException(context, "OCR Markdown Dışa Aktarma", err)
                    Toast.makeText(context, "Markdown kaydedilemedi", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    var ttsReady by remember { mutableStateOf(false) }
    var isSpeaking by remember { mutableStateOf(false) }
    var speechRate by remember { mutableFloatStateOf(1.0f) }
    var ttsInstance by remember { mutableStateOf<TextToSpeech?>(null) }

    DisposableEffect(context) {
        val mainHandler = Handler(Looper.getMainLooper())
        var engine: TextToSpeech? = null
        runCatching {
            engine = TextToSpeech(context.applicationContext) { status ->
                if (status == TextToSpeech.SUCCESS) {
                    runCatching {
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
                    }.onFailure { err ->
                        CrashGuard.recordException(context, "OCR Sesli Okuma Dinleyici", err)
                    }
                    mainHandler.post { ttsReady = true }
                }
            }
        }.onFailure { err ->
            CrashGuard.recordException(context, "OCR Sesli Okuma Başlatma", err)
        }
        ttsInstance = engine
        onDispose {
            mainHandler.removeCallbacksAndMessages(null)
            runCatching {
                engine?.stop()
                engine?.shutdown()
            }.onFailure { err ->
                CrashGuard.recordException(context, "OCR Sesli Okuma Kapatma", err)
            }
            ttsInstance = null
        }
    }

    fun resolveLocale(languageLabel: String, bcp47Code: String): Locale {
        val code = bcp47Code.trim().lowercase(Locale.ROOT)
        if (code.isNotEmpty() && code != "und") {
            return when (code.substringBefore('-').substringBefore('_')) {
                "tr" -> Locale.forLanguageTag("tr-TR")
                "en" -> Locale.US
                "de" -> Locale.GERMANY
                "fr" -> Locale.FRANCE
                "es" -> Locale.forLanguageTag("es-ES")
                "it" -> Locale.ITALY
                "pt" -> Locale.forLanguageTag("pt-BR")
                "ru" -> Locale.forLanguageTag("ru-RU")
                "ar" -> Locale.forLanguageTag("ar-SA")
                else -> Locale.forLanguageTag(code)
            }
        }
        val norm = languageLabel.trim().lowercase(Locale.forLanguageTag("tr-TR"))
        return when {
            norm.contains("ingiliz") || norm.contains("english") -> Locale.US
            norm.contains("alman") || norm.contains("german") -> Locale.GERMANY
            norm.contains("frans") || norm.contains("french") -> Locale.FRANCE
            norm.contains("ispany") || norm.contains("spanish") -> Locale.forLanguageTag("es-ES")
            norm.contains("arap") || norm.contains("arabic") -> Locale.forLanguageTag("ar-SA")
            else -> Locale.forLanguageTag("tr-TR")
        }
    }

    fun toggleSpeech() {
        val engine = ttsInstance ?: run {
            Toast.makeText(context, "Sesli okuma motoru henüz hazır değil", Toast.LENGTH_SHORT).show()
            return
        }
        runCatching {
            if (isSpeaking) {
                engine.stop()
                isSpeaking = false
                return
            }
            val cleanText = state.text.trim()
            if (cleanText.isEmpty()) return
            val locale = resolveLocale(state.detectedLanguage, state.detectedLanguageCode)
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
            val speakResult = engine.speak(toSpeak, TextToSpeech.QUEUE_FLUSH, null, utteranceId)
            if (speakResult == TextToSpeech.SUCCESS) {
                isSpeaking = true
            } else {
                isSpeaking = false
                Toast.makeText(context, "Sesli okuma başlatılamadı", Toast.LENGTH_SHORT).show()
            }
        }.onFailure { err ->
            isSpeaking = false
            CrashGuard.recordException(context, "OCR Sesli Okuma", err)
            Toast.makeText(context, "Sesli okuma sırasında hata oluştu", Toast.LENGTH_SHORT).show()
        }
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
                        val modeLabel = if (state.engineMode == OcrEngineMode.ON_DEVICE) "Cihazda OCR" else "Yapay Zeka OCR"
                        val langBadge = buildString {
                            if (state.detectedLanguage.isNotBlank()) {
                                append(state.detectedLanguage)
                                if (state.detectedLanguageConfidence in 1..100) {
                                    append(" (%${state.detectedLanguageConfidence})")
                                }
                            }
                        }
                        Text(
                            text = if (langBadge.isNotBlank()) "$modeLabel • $langBadge" else "$modeLabel • Çevrimdışı hazır",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                },
                actions = {
                    if (state.text.isNotBlank() && !state.isLoading) {
                        IconButton(
                            onClick = { showInlineSearch = !showInlineSearch },
                            modifier = Modifier.testTag("ocr_topbar_search_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Search,
                                contentDescription = if (showInlineSearch) "Metin içi aramayı kapat" else "Metinde ara",
                                tint = if (showInlineSearch) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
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
                            onClick = {
                                CrashGuard.safeRun(
                                    context = context,
                                    source = "OCR Belgeye Kaydet",
                                    showBoundary = false,
                                    onError = {
                                        Toast.makeText(context, "Belgeye kaydedilemedi", Toast.LENGTH_SHORT).show()
                                    }
                                ) {
                                    onSaveToDocument()
                                }
                            },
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
                            scope.launch {
                                safeCopyPlainText(
                                    context = context,
                                    clipboard = clipboard,
                                    label = "OCR Metni",
                                    text = state.text,
                                    source = "OCR Sonuç Kopyalama",
                                    onSuccess = {
                                        justCopied = true
                                        onCopiedNotice()
                                    }
                                )
                            }
                        },
                        enabled = state.text.isNotBlank(),
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("ocr_copy_button")
                    ) {
                        Icon(
                            imageVector = if (justCopied) Icons.Rounded.Check else Icons.Rounded.ContentCopy,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(if (justCopied) "Kopyalandı" else "Kopyala", maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = {
                            CrashGuard.safeRun(
                                context = context,
                                source = "OCR Word Dışa Aktar",
                                showBoundary = false,
                                onError = {
                                    Toast.makeText(context, "Word dışa aktarılamadı", Toast.LENGTH_SHORT).show()
                                }
                            ) {
                                onExportDocx()
                            }
                        },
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
                        onClick = {
                            CrashGuard.safeRun(
                                context = context,
                                source = "OCR TXT Paylaş",
                                showBoundary = false,
                                onError = {
                                    Toast.makeText(context, "TXT paylaşılamadı", Toast.LENGTH_SHORT).show()
                                }
                            ) {
                                onShareTxt()
                            }
                        },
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
            // On-device vs Cloud AI engine selector + automatic language re-detect pill
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilterChip(
                    selected = state.engineMode == OcrEngineMode.ON_DEVICE,
                    onClick = { onSwitchEngine(OcrEngineMode.ON_DEVICE) },
                    enabled = !state.isLoading && !state.sourceImagePath.isNullOrBlank(),
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.Memory,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    label = { Text("Cihazda", style = MaterialTheme.typography.labelSmall) },
                    modifier = Modifier.testTag("ocr_engine_on_device")
                )
                FilterChip(
                    selected = state.engineMode == OcrEngineMode.AI_CLOUD,
                    onClick = { onSwitchEngine(OcrEngineMode.AI_CLOUD) },
                    enabled = !state.isLoading && !state.sourceImagePath.isNullOrBlank(),
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    label = { Text("Yapay Zeka", style = MaterialTheme.typography.labelSmall) },
                    modifier = Modifier.testTag("ocr_engine_ai_cloud")
                )
                AssistChip(
                    onClick = onRedetectLanguage,
                    enabled = state.text.isNotBlank() && !state.isLoading && !state.isDetectingLanguage,
                    leadingIcon = {
                        if (state.isDetectingLanguage) {
                            CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp)
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.Language,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    },
                    label = {
                        val langText = when {
                            state.detectedLanguage.isNotBlank() && state.detectedLanguageConfidence in 1..100 ->
                                "${state.detectedLanguage} %${state.detectedLanguageConfidence}"
                            state.detectedLanguage.isNotBlank() -> state.detectedLanguage
                            else -> "Dil Algıla"
                        }
                        Text(langText, style = MaterialTheme.typography.labelSmall)
                    },
                    modifier = Modifier.testTag("ocr_redetect_language_chip")
                )
            }

            if (state.isFallbackUsed && !state.isLoading) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Memory,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = "Çevrimdışı cihaz içi OCR ile tamamlandı",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                }
            }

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
                                    imageVector = if (isSpeaking) Icons.Rounded.StopCircle else Icons.AutoMirrored.Rounded.VolumeUp,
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
                                            runCatching { ttsInstance?.setSpeechRate(rate) }
                                                .onFailure { err -> CrashGuard.recordException(context, "OCR Ses Hızı", err) }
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
                    Row(
                        modifier = Modifier.padding(start = 12.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.ErrorOutline, contentDescription = null, tint = MaterialTheme.colorScheme.onErrorContainer)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = state.error,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.weight(1f)
                        )
                        if (onRetryOcr != null && !state.isLoading) {
                            TextButton(
                                onClick = onRetryOcr,
                                modifier = Modifier.testTag("ocr_retry_button")
                            ) {
                                Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Tekrar Dene")
                            }
                        }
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
                            Text(
                                text = if (state.engineMode == OcrEngineMode.ON_DEVICE) {
                                    "Cihazda metin çıkarılıyor ve dil algılanıyor…"
                                } else {
                                    "Metin yapay zeka ile okunuyor…"
                                },
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }
                }

                else -> {
                    val textStats = remember(state.text) { computeOcrTextStats(state.text) }
                    val searchMatchRanges = remember(state.text, inlineSearchQuery) {
                        findTurkishMatchRanges(state.text, inlineSearchQuery)
                    }
                    val matchingOcrLines = remember(state.text, inlineSearchQuery) {
                        extractMatchingOcrLines(state.text, inlineSearchQuery)
                    }
                    LaunchedEffect(inlineSearchQuery, searchMatchRanges.size) {
                        activeMatchIndex = if (searchMatchRanges.isEmpty()) 0 else activeMatchIndex.coerceIn(0, searchMatchRanges.lastIndex)
                    }
                    val isHighlightActive = showInlineSearch && inlineSearchQuery.isNotBlank() && showSearchHighlightView

                    // Status + Undo + Word/Char/Read-time badge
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
                                    text = if (textStats.wordCount > 0) {
                                        "${textStats.wordCount} kelime • ${textStats.lineCount} satır • ~${textStats.estimatedReadMinutes} dk"
                                    } else {
                                        "0 kelime • 0 karakter"
                                    },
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

                    // One-Tap Edit, Copy, Share & Search Quick Actions
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        AssistChip(
                            onClick = {
                                showSearchHighlightView = false
                                runCatching { editorFocusRequester.requestFocus() }
                                    .onFailure { err -> CrashGuard.recordException(context, "OCR Editör Odaklama", err) }
                            },
                            enabled = !state.isLoading,
                            label = { Text("Düzenle", style = MaterialTheme.typography.labelSmall) },
                            leadingIcon = {
                                Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(15.dp))
                            },
                            modifier = Modifier.testTag("ocr_quick_edit_button")
                        )
                        AssistChip(
                            onClick = {
                                scope.launch {
                                    safeCopyPlainText(
                                        context = context,
                                        clipboard = clipboard,
                                        label = "OCR Metni",
                                        text = state.text,
                                        source = "OCR Hızlı Kopyalama",
                                        onSuccess = {
                                            justCopied = true
                                            onCopiedNotice()
                                        }
                                    )
                                }
                            },
                            enabled = state.text.isNotBlank(),
                            label = { Text(if (justCopied) "Kopyalandı" else "Kopyala", style = MaterialTheme.typography.labelSmall) },
                            leadingIcon = {
                                Icon(
                                    imageVector = if (justCopied) Icons.Rounded.Check else Icons.Rounded.ContentCopy,
                                    contentDescription = null,
                                    modifier = Modifier.size(15.dp)
                                )
                            },
                            modifier = Modifier.testTag("ocr_quick_copy_button")
                        )
                        AssistChip(
                            onClick = {
                                safeSharePlainText(
                                    context = context,
                                    subject = state.title,
                                    text = state.text,
                                    chooserTitle = "Metni Paylaş",
                                    source = "OCR Metin Paylaşım"
                                )
                            },
                            enabled = state.text.isNotBlank(),
                            label = { Text("Metni Paylaş", style = MaterialTheme.typography.labelSmall) },
                            leadingIcon = {
                                Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(15.dp))
                            },
                            modifier = Modifier.testTag("ocr_quick_share_plain_button")
                        )
                        AssistChip(
                            onClick = { showInlineSearch = !showInlineSearch },
                            enabled = state.text.isNotBlank(),
                            label = {
                                Text(
                                    text = if (showInlineSearch && inlineSearchQuery.isNotBlank()) {
                                        "Ara (${searchMatchRanges.size})"
                                    } else {
                                        "Ara"
                                    },
                                    style = MaterialTheme.typography.labelSmall
                                )
                            },
                            leadingIcon = {
                                Icon(Icons.Rounded.Search, contentDescription = null, modifier = Modifier.size(15.dp))
                            },
                            colors = if (showInlineSearch) {
                                AssistChipDefaults.assistChipColors(
                                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                                    labelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                    leadingIconContentColor = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            } else {
                                AssistChipDefaults.assistChipColors()
                            },
                            modifier = Modifier.testTag("ocr_quick_search_toggle")
                        )
                    }

                    if (showInlineSearch) {
                        OcrInlineSearchBar(
                            query = inlineSearchQuery,
                            matchCount = searchMatchRanges.size,
                            activeMatchIndex = activeMatchIndex,
                            matchingLineCount = matchingOcrLines.size,
                            isHighlightMode = showSearchHighlightView,
                            onQueryChange = { newQuery ->
                                inlineSearchQuery = newQuery
                                activeMatchIndex = 0
                                if (newQuery.isNotBlank()) showSearchHighlightView = true
                            },
                            onPreviousMatch = {
                                activeMatchIndex = stepOcrMatchIndex(activeMatchIndex, searchMatchRanges.size, -1)
                            },
                            onNextMatch = {
                                activeMatchIndex = stepOcrMatchIndex(activeMatchIndex, searchMatchRanges.size, 1)
                            },
                            onCopyActiveLine = {
                                val line = extractActiveOcrMatchLine(state.text, searchMatchRanges.getOrNull(activeMatchIndex))
                                if (line.isNotBlank()) {
                                    scope.launch {
                                        safeCopyPlainText(
                                            context = context,
                                            clipboard = clipboard,
                                            label = "OCR Eşleşen Satır",
                                            text = line,
                                            source = "OCR Satır Kopyalama",
                                            onSuccess = {
                                                Toast.makeText(context, "Eşleşen satır kopyalandı", Toast.LENGTH_SHORT).show()
                                            }
                                        )
                                    }
                                }
                            },
                            onCopyAllMatches = {
                                val allLines = formatMatchingOcrLinesForCopy(state.text, inlineSearchQuery)
                                if (allLines.isNotBlank()) {
                                    scope.launch {
                                        safeCopyPlainText(
                                            context = context,
                                            clipboard = clipboard,
                                            label = "OCR Eşleşmeleri",
                                            text = allLines,
                                            source = "OCR Eşleşmeleri Kopyalama",
                                            onSuccess = {
                                                Toast.makeText(
                                                    context,
                                                    "${matchingOcrLines.size} eşleşen satır kopyalandı",
                                                    Toast.LENGTH_SHORT
                                                ).show()
                                            }
                                        )
                                    }
                                }
                            },
                            onToggleHighlightMode = {
                                showSearchHighlightView = !showSearchHighlightView
                                if (!showSearchHighlightView) {
                                    runCatching { editorFocusRequester.requestFocus() }
                                }
                            },
                            focusRequester = searchFocusRequester,
                            onClose = {
                                showInlineSearch = false
                                inlineSearchQuery = ""
                                activeMatchIndex = 0
                                showSearchHighlightView = true
                            }
                        )
                    }

                    OcrExportQuickRow(
                        enabled = state.text.isNotBlank() && !state.isLoading,
                        onExportTxt = {
                            val base = sanitizeOcrExportBaseName(state.title)
                            runCatching { txtExportLauncher.launch("$base.txt") }
                                .onFailure { err ->
                                    CrashGuard.recordException(context, "OCR TXT Seçici", err)
                                    Toast.makeText(context, "Dosya seçici açılamadı", Toast.LENGTH_SHORT).show()
                                }
                        },
                        onShareTxt = {
                            CrashGuard.safeRun(
                                context = context,
                                source = "OCR TXT Hızlı Paylaşım",
                                showBoundary = false,
                                onError = {
                                    Toast.makeText(context, "TXT paylaşılamadı", Toast.LENGTH_SHORT).show()
                                }
                            ) {
                                onShareTxt()
                            }
                        },
                        onExportMarkdown = {
                            val base = sanitizeOcrExportBaseName(state.title)
                            runCatching { mdExportLauncher.launch("$base.md") }
                                .onFailure { err ->
                                    CrashGuard.recordException(context, "OCR Markdown Seçici", err)
                                    Toast.makeText(context, "Dosya seçici açılamadı", Toast.LENGTH_SHORT).show()
                                }
                        }
                    )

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
                            if (isHighlightActive) {
                                val highlightScroll = rememberScrollState()
                                var textLayoutResult by remember { mutableStateOf<TextLayoutResult?>(null) }
                                val activeBg = MaterialTheme.colorScheme.primary
                                val activeFg = MaterialTheme.colorScheme.onPrimary
                                val matchBg = MaterialTheme.colorScheme.tertiaryContainer
                                val matchFg = MaterialTheme.colorScheme.onTertiaryContainer
                                val annotated = remember(
                                    state.text,
                                    searchMatchRanges,
                                    activeMatchIndex,
                                    activeBg,
                                    activeFg,
                                    matchBg,
                                    matchFg
                                ) {
                                    buildOcrSearchHighlightedText(
                                        text = state.text,
                                        matchRanges = searchMatchRanges,
                                        activeIndex = activeMatchIndex,
                                        activeBg = activeBg,
                                        activeFg = activeFg,
                                        matchBg = matchBg,
                                        matchFg = matchFg
                                    )
                                }
                                LaunchedEffect(activeMatchIndex, searchMatchRanges, textLayoutResult) {
                                    val layout = textLayoutResult ?: return@LaunchedEffect
                                    val targetRange = searchMatchRanges.getOrNull(activeMatchIndex) ?: return@LaunchedEffect
                                    val layoutLen = layout.layoutInput.text.length
                                    if (layoutLen <= 0) return@LaunchedEffect
                                    runCatching {
                                        val offset = targetRange.first.coerceIn(0, layoutLen - 1)
                                        val box = layout.getBoundingBox(offset)
                                        val targetY = (box.top - 96f).toInt().coerceIn(0, highlightScroll.maxValue)
                                        highlightScroll.animateScrollTo(targetY)
                                    }
                                }
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
                                    modifier = mod.testTag("ocr_search_highlight_viewer")
                                ) {
                                    SelectionContainer {
                                        Text(
                                            text = annotated,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            onTextLayout = { textLayoutResult = it },
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .verticalScroll(highlightScroll)
                                                .padding(14.dp)
                                        )
                                    }
                                }
                            } else {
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
