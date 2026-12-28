package com.example.ui.screens

import com.example.ui.theme.ToolAccentSky

import android.content.ClipData
import android.net.Uri
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SaveAlt
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.core.safeCopyPlainText
import com.example.viewmodel.AudioReaderUiState
import java.io.File
import java.util.Locale

import kotlinx.coroutines.delay
import com.example.core.safeLaunchActivityResult
import kotlinx.coroutines.launch

private val SpeechRates = listOf(0.75f, 1.0f, 1.25f, 1.5f, 2.0f)
private val SleepTimerMinutes = listOf(0, 5, 15, 30)

private fun splitIntoSpeechChunks(text: String): List<String> {
    val clean = text.replace(Regex("\\s+"), " ").trim()
    if (clean.isEmpty()) return emptyList()
    val rawSentences = clean.split(Regex("(?<=[.!?])\\s+"))
    val chunks = mutableListOf<String>()
    for (s in rawSentences) {
        val t = s.trim()
        if (t.isEmpty()) continue
        if (t.length <= 280) {
            chunks.add(t)
        } else {
            var remaining = t
            while (remaining.length > 280) {
                val splitAt = remaining.lastIndexOf(' ', 280).takeIf { it > 80 } ?: 280
                chunks.add(remaining.substring(0, splitAt).trim())
                remaining = remaining.substring(splitAt).trim()
            }
            if (remaining.isNotEmpty()) chunks.add(remaining)
        }
    }
    return chunks
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AudioReaderScreen(
    state: AudioReaderUiState,
    onBack: () -> Unit,
    onPickImageUri: (Uri) -> Unit,
    onRegenerateSummary: () -> Unit,
    onShareTxt: (String) -> Unit,
    onSharePdf: (List<String>, List<String>, Int?, Boolean) -> Unit = { _, _, _, _ -> },
    onSavePdfToUri: (Uri, List<String>, List<String>, Int?, Boolean) -> Unit = { _, _, _, _, _ -> }
) {
    val context = LocalContext.current
    val clipboard = LocalClipboard.current
    val clipboardScope = rememberCoroutineScope()

    var useAiSummary by remember { mutableStateOf(true) }
    var speechRate by remember { mutableFloatStateOf(1.0f) }
    var sleepTimerMinutes by remember { mutableIntStateOf(0) }
    var sleepSecondsRemaining by remember { mutableIntStateOf(0) }
    var ttsReady by remember { mutableStateOf(false) }
    var ttsError by remember { mutableStateOf<String?>(null) }
    var isPlaying by remember { mutableStateOf(false) }
    var currentChunkIndex by remember { mutableIntStateOf(0) }
    var ttsRef by remember { mutableStateOf<TextToSpeech?>(null) }

    val activeText = remember(useAiSummary, state.summaryResult, state.fullOcrText) {
        if (useAiSummary) {
            state.summaryResult?.spokenScript?.takeIf { it.isNotBlank() } ?: ""
        } else {
            state.fullOcrText.trim()
        }
    }
    val chunks = remember(activeText) { splitIntoSpeechChunks(activeText) }

    DisposableEffect(context) {
        var engine: TextToSpeech? = null
        engine = TextToSpeech(context.applicationContext) { status ->
            if (status == TextToSpeech.SUCCESS) {
                val tr = Locale.forLanguageTag("tr-TR")
                val res = engine?.setLanguage(tr)
                if (res == TextToSpeech.LANG_MISSING_DATA || res == TextToSpeech.LANG_NOT_SUPPORTED) {
                    engine?.language = Locale.getDefault()
                }
                engine?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(utteranceId: String?) {
                        val idx = utteranceId?.removePrefix("chunk_")?.toIntOrNull()
                        if (idx != null) currentChunkIndex = idx
                    }

                    override fun onDone(utteranceId: String?) {
                        val idx = utteranceId?.removePrefix("chunk_")?.toIntOrNull() ?: return
                        if (idx >= chunks.lastIndex) {
                            isPlaying = false
                            currentChunkIndex = 0
                        }
                    }

                    @Deprecated("Deprecated in Java")
                    override fun onError(utteranceId: String?) {
                        isPlaying = false
                    }
                })
                ttsReady = true
            } else {
                ttsError = "Cihazda sesli okuma motoru başlatılamadı."
            }
        }
        ttsRef = engine
        onDispose {
            runCatching {
                engine.stop()
                engine.shutdown()
            }
            ttsRef = null
        }
    }

    fun stopSpeaking(resetPosition: Boolean = true) {
        runCatching { ttsRef?.stop() }
        isPlaying = false
        if (resetPosition) currentChunkIndex = 0
    }

    fun startSpeakingFrom(startIndex: Int) {
        val tts = ttsRef ?: return
        if (!ttsReady || chunks.isEmpty()) return
        val safeStart = startIndex.coerceIn(0, chunks.lastIndex)
        tts.setSpeechRate(speechRate)
        tts.stop()
        currentChunkIndex = safeStart
        isPlaying = true
        for (i in safeStart until chunks.size) {
            val mode = if (i == safeStart) TextToSpeech.QUEUE_FLUSH else TextToSpeech.QUEUE_ADD
            val params = Bundle()
            tts.speak(chunks[i], mode, params, "chunk_$i")
        }
    }

    LaunchedEffect(activeText) {
        stopSpeaking(resetPosition = true)
    }

    LaunchedEffect(speechRate) {
        ttsRef?.setSpeechRate(speechRate)
        if (isPlaying) {
            startSpeakingFrom(currentChunkIndex)
        }
    }

    // Automatically fall back to full text tab if summary doesn't exist yet and full text does
    LaunchedEffect(state.summaryResult, state.isLoading, state.fullOcrText) {
        if (!state.isLoading && state.summaryResult == null && state.fullOcrText.isNotBlank() && state.errorMessage != null) {
            useAiSummary = false
        }
    }

    BackHandler {
        stopSpeaking(resetPosition = true)
        onBack()
    }

    LaunchedEffect(sleepTimerMinutes, isPlaying) {
        if (sleepTimerMinutes <= 0) {
            sleepSecondsRemaining = 0
            return@LaunchedEffect
        }
        if (sleepSecondsRemaining <= 0) {
            sleepSecondsRemaining = sleepTimerMinutes * 60
        }
        while (sleepSecondsRemaining > 0 && isPlaying) {
            delay(1000L)
            sleepSecondsRemaining -= 1
        }
        if (sleepSecondsRemaining == 0 && sleepTimerMinutes > 0 && isPlaying) {
            stopSpeaking(resetPosition = false)
            sleepTimerMinutes = 0
        }
    }

    val pdfSaveLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri ->
        if (uri != null && chunks.isNotEmpty()) {
            onSavePdfToUri(
                uri,
                if (useAiSummary) state.summaryResult?.highlights.orEmpty() else emptyList(),
                chunks,
                if (useAiSummary) state.summaryResult?.estimatedSeconds else null,
                useAiSummary
            )
        }
    }

    val galleryPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            stopSpeaking(resetPosition = true)
            onPickImageUri(uri)
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "Sesli Okuyucu & Özet",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (state.documentTitle.isNotBlank()) {
                            Text(
                                text = state.documentTitle,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = {
                            stopSpeaking(resetPosition = true)
                            onBack()
                        },
                        modifier = Modifier.testTag("audio_reader_back_button")
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Geri")
                    }
                },
                actions = {
                    if (activeText.isNotBlank()) {
                        IconButton(
                            onClick = {
                                clipboardScope.launch {
                                    safeCopyPlainText(context, clipboard, "Sesli okuma metni", activeText, "Sesli Okuma Kopyalama")
                                }
                            },
                            modifier = Modifier.testTag("audio_reader_copy_button")
                        ) {
                            Icon(Icons.Rounded.ContentCopy, contentDescription = "Metni kopyala")
                        }
                        IconButton(
                            onClick = { onShareTxt(activeText) },
                            modifier = Modifier.testTag("audio_reader_share_button")
                        ) {
                            Icon(Icons.Rounded.Share, contentDescription = "TXT olarak paylaş")
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 680.dp)
            ) {
                // Empty state
                if (state.sourcePreviewPath.isNullOrBlank() && state.fullOcrText.isBlank() && !state.isLoading && state.summaryResult == null) {
                    item(key = "empty_audio") {
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(64.dp)
                                        .clip(RoundedCornerShape(18.dp))
                                        .background(ToolAccentSky.copy(alpha = 0.14f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.GraphicEq,
                                        contentDescription = null,
                                        tint = ToolAccentSky,
                                        modifier = Modifier.size(32.dp)
                                    )
                                }
                                Text(
                                    text = "Belgelerinizi Dinleyerek İnceleyin",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Bir belge fotoğrafı seçin; yapay zeka doğal bir dinleme özeti hazırlasın ve cihazınız sesli olarak okusun.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Button(
                                    onClick = {
                                        safeLaunchActivityResult(
                                            context = context,
                                            launcher = galleryPicker,
                                            input = PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                                            source = "Sesli Okuyucu Görsel Seç"
                                        )
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("audio_reader_pick_gallery")
                                ) {
                                    Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, modifier = Modifier.size(20.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Galeriden Belge Seç")
                                }
                            }
                        }
                    }
                } else {
                    // Source preview header
                    if (!state.sourcePreviewPath.isNullOrBlank()) {
                        item(key = "audio_source_header") {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    AsyncImage(
                                        model = File(state.sourcePreviewPath),
                                        contentDescription = "Belge önizleme",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .size(width = 50.dp, height = 64.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = state.documentTitle.ifBlank { "Seçili Belge" },
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        val estSec = state.summaryResult?.estimatedSeconds
                                        if (estSec != null && estSec > 0) {
                                            Text(
                                                text = "Tahmini dinleme süresi: ~$estSec sn",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            safeLaunchActivityResult(
                                                context = context,
                                                launcher = galleryPicker,
                                                input = PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                                                source = "Sesli Okuyucu Görsel Değiştir"
                                            )
                                        },
                                        modifier = Modifier.testTag("audio_reader_change_image")
                                    ) {
                                        Text("Değiştir")
                                    }
                                }
                            }
                        }
                    }

                    // Mode toggle chips
                    item(key = "audio_mode_chips") {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            FilterChip(
                                selected = useAiSummary,
                                onClick = { useAiSummary = true },
                                label = { Text("Hızlı Dinleme Özeti (YZ)") },
                                modifier = Modifier.testTag("audio_mode_summary")
                            )
                            FilterChip(
                                selected = !useAiSummary,
                                onClick = { useAiSummary = false },
                                enabled = state.fullOcrText.isNotBlank(),
                                label = { Text("Tam Metin") },
                                modifier = Modifier.testTag("audio_mode_full")
                            )
                        }
                    }

                    // Player Controls Card
                    item(key = "audio_player_card") {
                        Surface(
                            shape = RoundedCornerShape(22.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(18.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.GraphicEq,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        text = when {
                                            ttsError != null -> ttsError!!
                                            !ttsReady -> "Ses motoru hazırlanıyor…"
                                            isPlaying -> "Sesli okunuyor (${currentChunkIndex + 1}/${chunks.size.coerceAtLeast(1)})"
                                            chunks.isEmpty() -> "Okunacak metin hazır değil"
                                            else -> "Dinlemeye hazır (${chunks.size} cümle)"
                                        },
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                }

                                val progress = if (chunks.isEmpty()) 0f else {
                                    ((currentChunkIndex + if (isPlaying) 1 else 0).toFloat() / chunks.size.toFloat()).coerceIn(0f, 1f)
                                }
                                LinearProgressIndicator(
                                    progress = { progress },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
                                        .clip(RoundedCornerShape(4.dp))
                                )

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    FilledTonalIconButton(
                                        onClick = {
                                            val prev = (currentChunkIndex - 1).coerceAtLeast(0)
                                            if (isPlaying) startSpeakingFrom(prev) else currentChunkIndex = prev
                                        },
                                        enabled = chunks.isNotEmpty() && currentChunkIndex > 0,
                                        modifier = Modifier
                                            .size(48.dp)
                                            .testTag("audio_prev_chunk_button")
                                    ) {
                                        Icon(Icons.Rounded.SkipPrevious, contentDescription = "Önceki cümle")
                                    }

                                    FilledTonalIconButton(
                                        onClick = { stopSpeaking(resetPosition = true) },
                                        enabled = isPlaying || currentChunkIndex > 0,
                                        modifier = Modifier
                                            .size(48.dp)
                                            .testTag("audio_stop_button")
                                    ) {
                                        Icon(Icons.Rounded.Stop, contentDescription = "Durdur")
                                    }

                                    FilledIconButton(
                                        onClick = {
                                            if (isPlaying) {
                                                stopSpeaking(resetPosition = false)
                                            } else {
                                                startSpeakingFrom(currentChunkIndex)
                                            }
                                        },
                                        enabled = ttsReady && chunks.isNotEmpty(),
                                        shape = CircleShape,
                                        modifier = Modifier
                                            .size(64.dp)
                                            .testTag("audio_play_pause_button")
                                    ) {
                                        Icon(
                                            imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                            contentDescription = if (isPlaying) "Duraklat" else "Oynat",
                                            modifier = Modifier.size(34.dp)
                                        )
                                    }

                                    FilledTonalIconButton(
                                        onClick = {
                                            val next = (currentChunkIndex + 1).coerceAtMost(chunks.lastIndex.coerceAtLeast(0))
                                            if (isPlaying) startSpeakingFrom(next) else currentChunkIndex = next
                                        },
                                        enabled = chunks.isNotEmpty() && currentChunkIndex < chunks.lastIndex,
                                        modifier = Modifier
                                            .size(48.dp)
                                            .testTag("audio_next_chunk_button")
                                    ) {
                                        Icon(Icons.Rounded.SkipNext, contentDescription = "Sonraki cümle")
                                    }

                                    FilledTonalIconButton(
                                        onClick = onRegenerateSummary,
                                        enabled = !state.isLoading,
                                        modifier = Modifier
                                            .size(48.dp)
                                            .testTag("audio_regenerate_button")
                                    ) {
                                        Icon(Icons.Rounded.Refresh, contentDescription = "Özeti yenile")
                                    }
                                }

                                LazyRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    items(SpeechRates, key = { it }) { rate ->
                                        FilterChip(
                                            selected = speechRate == rate,
                                            onClick = { speechRate = rate },
                                            label = { Text("${rate}x") },
                                            modifier = Modifier.testTag("audio_speed_$rate")
                                        )
                                    }
                                }

                                // Sleep timer row
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Bedtime,
                                        contentDescription = "Uyku zamanlayıcı",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = if (sleepSecondsRemaining > 0) {
                                            val mm = sleepSecondsRemaining / 60
                                            val ss = sleepSecondsRemaining % 60
                                            String.format(Locale.US, "Uyku: %d:%02d", mm, ss)
                                        } else {
                                            "Uyku:"
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        items(SleepTimerMinutes, key = { "sleep_$it" }) { mins ->
                                            FilterChip(
                                                selected = sleepTimerMinutes == mins,
                                                onClick = {
                                                    sleepTimerMinutes = mins
                                                    sleepSecondsRemaining = mins * 60
                                                },
                                                label = { Text(if (mins == 0) "Kapalı" else "$mins dk") },
                                                modifier = Modifier.testTag("audio_sleep_$mins")
                                            )
                                        }
                                    }
                                }

                                if (chunks.isNotEmpty()) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        OutlinedButton(
                                            onClick = {
                                                onSharePdf(
                                                    if (useAiSummary) state.summaryResult?.highlights.orEmpty() else emptyList(),
                                                    chunks,
                                                    if (useAiSummary) state.summaryResult?.estimatedSeconds else null,
                                                    useAiSummary
                                                )
                                            },
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(48.dp)
                                                .testTag("audio_share_pdf_button")
                                        ) {
                                            Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("Bölümlü PDF", maxLines = 1)
                                        }
                                        OutlinedButton(
                                            onClick = {
                                                val baseName = state.documentTitle
                                                    .ifBlank { "Sesli_Okuma" }
                                                    .replace(Regex("[^a-zA-Z0-9çğıöşüÇĞİÖŞÜ_-]"), "_")
                                                    .take(36)
                                                safeLaunchActivityResult(
                                                    context = context,
                                                    launcher = pdfSaveLauncher,
                                                    input = "${baseName}_Bolumlu_Okuma.pdf",
                                                    source = "Sesli Okuyucu PDF Kaydet"
                                                )
                                            },
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(48.dp)
                                                .testTag("audio_save_pdf_button")
                                        ) {
                                            Icon(Icons.Rounded.SaveAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("PDF Kaydet", maxLines = 1)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Loading summary card
                    if (useAiSummary && state.isLoading) {
                        item(key = "audio_loading") {
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(20.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.5.dp)
                                    Column {
                                        Text("Dinleme özeti hazırlanıyor…", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                        Text("Yapay zeka akıcı seslendirme metni oluşturuyor", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }
                        }
                    }

                    // Error card
                    if (useAiSummary && !state.isLoading && state.errorMessage != null) {
                        item(key = "audio_error") {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.errorContainer,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(state.errorMessage, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onErrorContainer)
                                    Button(onClick = onRegenerateSummary, modifier = Modifier.testTag("audio_retry_button")) {
                                        Text("Tekrar Dene")
                                    }
                                }
                            }
                        }
                    }

                    // Highlights
                    val highlights = state.summaryResult?.highlights.orEmpty()
                    if (useAiSummary && highlights.isNotEmpty() && !state.isLoading) {
                        item(key = "audio_highlights") {
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                                        Text("Öne Çıkanlar", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    }
                                    highlights.forEach { item ->
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Text("•", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                                            Text(item, style = MaterialTheme.typography.bodyMedium)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Transcript / Spoken Script Card
                    if (activeText.isNotBlank()) {
                        item(key = "audio_script") {
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = if (useAiSummary) "Seslendirme Metni" else "Belge Tam Metni",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    chunks.forEachIndexed { idx, chunk ->
                                        val isCurrent = idx == currentChunkIndex && (isPlaying || currentChunkIndex > 0)
                                        Surface(
                                            onClick = { startSpeakingFrom(idx) },
                                            shape = RoundedCornerShape(10.dp),
                                            color = if (isCurrent) {
                                                MaterialTheme.colorScheme.primaryContainer
                                            } else {
                                                Color.Transparent
                                            },
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("audio_chunk_$idx")
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 7.dp),
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                verticalAlignment = Alignment.Top
                                            ) {
                                                Surface(
                                                    shape = RoundedCornerShape(6.dp),
                                                    color = if (isCurrent) {
                                                        MaterialTheme.colorScheme.primary
                                                    } else {
                                                        MaterialTheme.colorScheme.surfaceContainerHigh
                                                    }
                                                ) {
                                                    Text(
                                                        text = "${idx + 1}",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        fontWeight = FontWeight.Bold,
                                                        color = if (isCurrent) {
                                                            MaterialTheme.colorScheme.onPrimary
                                                        } else {
                                                            MaterialTheme.colorScheme.onSurfaceVariant
                                                        },
                                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                    )
                                                }
                                                Text(
                                                    text = chunk,
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    fontWeight = if (isCurrent) FontWeight.SemiBold else FontWeight.Normal,
                                                    color = if (isCurrent) {
                                                        MaterialTheme.colorScheme.onPrimaryContainer
                                                    } else {
                                                        MaterialTheme.colorScheme.onSurface
                                                    },
                                                    modifier = Modifier.weight(1f)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
