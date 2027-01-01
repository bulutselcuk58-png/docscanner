package com.example.ui.screens

import android.net.Uri
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.SaveAlt
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Summarize
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.ViewAgenda
import androidx.compose.material.icons.rounded.ViewColumn
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.core.safeCopyPlainText
import com.example.scanner.TranslateLanguage
import com.example.ui.components.BilingualReaderControlsBar
import com.example.ui.components.formatBilingualParallelMarkdown
import com.example.viewmodel.BilingualTranslateUiState
import kotlinx.coroutines.launch
import java.io.File
import com.example.core.safeLaunchActivityResult
import java.util.Locale

private enum class BilingualViewMode(val label: String) {
    SPLIT("Yan Yana"),
    STACKED("Alt Alta"),
    FULL("Tam Çeviri"),
    FAVORITES("Favoriler"),
    GLOSSARY("Sözlük")
}

private fun localeForLanguageHint(labelOrCode: String): Locale {
    val norm = labelOrCode.lowercase(Locale.ROOT)
    return when {
        norm.contains("türk") || norm == "tr" -> Locale.forLanguageTag("tr-TR")
        norm.contains("ingil") || norm.contains("engl") || norm == "en" -> Locale.ENGLISH
        norm.contains("alman") || norm.contains("germ") || norm == "de" -> Locale.GERMAN
        norm.contains("frans") || norm.contains("fren") || norm == "fr" -> Locale.FRENCH
        norm.contains("ispan") || norm.contains("span") || norm == "es" -> Locale.forLanguageTag("es-ES")
        norm.contains("arap") || norm.contains("arab") || norm == "ar" -> Locale.forLanguageTag("ar")
        else -> Locale.getDefault()
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun BilingualTranslateScreen(
    state: BilingualTranslateUiState,
    onBack: () -> Unit,
    onSelectGalleryImage: (Uri) -> Unit,
    onTargetLanguageChange: (TranslateLanguage) -> Unit,
    onExtraTextChange: (String) -> Unit,
    onGenerate: () -> Unit,
    onToggleFavoriteSection: (Int) -> Unit = {},
    onGenerateGlossary: () -> Unit = {},
    onSharePdf: () -> Unit = {},
    onSavePdfToUri: (Uri) -> Unit = {},
    onBuildExportText: () -> String,
    onShareTxt: () -> Unit,
    onSaveToDocumentNotes: () -> Unit
) {
    val context = LocalContext.current
    val clipboard = LocalClipboard.current
    val scope = rememberCoroutineScope()
    val accent = MaterialTheme.colorScheme.primary
    var viewMode by remember { mutableStateOf(BilingualViewMode.SPLIT) }
    var searchQuery by remember { mutableStateOf("") }
    var fontSizeSp by remember { mutableIntStateOf(14) }
    var ttsRef by remember { mutableStateOf<TextToSpeech?>(null) }
    var ttsReady by remember { mutableStateOf(false) }
    var speakingKey by remember { mutableStateOf<String?>(null) }

    DisposableEffect(context) {
        var engine: TextToSpeech? = null
        engine = TextToSpeech(context.applicationContext) { status ->
            if (status == TextToSpeech.SUCCESS) {
                engine?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(utteranceId: String?) {
                        speakingKey = utteranceId
                    }

                    override fun onDone(utteranceId: String?) {
                        if (speakingKey == utteranceId) speakingKey = null
                    }

                    @Deprecated("Deprecated in Java")
                    override fun onError(utteranceId: String?) {
                        if (speakingKey == utteranceId) speakingKey = null
                    }
                })
                ttsReady = true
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

    fun speakText(key: String, text: String, languageHint: String) {
        val tts = ttsRef ?: return
        if (!ttsReady || text.isBlank()) {
            Toast.makeText(context, "Sesli okuma motoru henüz hazır değil.", Toast.LENGTH_SHORT).show()
            return
        }
        if (speakingKey == key) {
            runCatching { tts.stop() }
            speakingKey = null
            return
        }
        val locale = localeForLanguageHint(languageHint)
        val langRes = tts.setLanguage(locale)
        if (langRes == TextToSpeech.LANG_MISSING_DATA || langRes == TextToSpeech.LANG_NOT_SUPPORTED) {
            tts.language = Locale.getDefault()
        }
        speakingKey = key
        tts.speak(text.take(3500), TextToSpeech.QUEUE_FLUSH, null, key)
    }

    BackHandler {
        runCatching { ttsRef?.stop() }
        onBack()
    }

    val imagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) onSelectGalleryImage(uri)
    }

    val pdfSaveLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri ->
        if (uri != null) onSavePdfToUri(uri)
    }

    fun copyText(label: String, text: String) {
        scope.launch {
            safeCopyPlainText(
                context = context,
                clipboard = clipboard,
                label = label,
                text = text,
                source = "İki Dilli Çeviri Kopyalama",
                onSuccess = {
                    Toast.makeText(context, "$label kopyalandı.", Toast.LENGTH_SHORT).show()
                }
            )
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface),
                navigationIcon = {
                    IconButton(
                        onClick = {
                            runCatching { ttsRef?.stop() }
                            onBack()
                        },
                        modifier = Modifier.testTag("bilingual_back_button")
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Geri")
                    }
                },
                title = {
                    Column {
                        Text(
                            text = "İki Dilli Çeviri & Sözlük",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        if (state.documentTitle.isNotBlank()) {
                            Text(
                                text = state.documentTitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                },
                actions = {
                    if (speakingKey != null) {
                        IconButton(
                            onClick = {
                                runCatching { ttsRef?.stop() }
                                speakingKey = null
                            },
                            modifier = Modifier.testTag("bilingual_stop_tts_button")
                        ) {
                            Icon(Icons.Rounded.Stop, contentDescription = "Sesli okumayı durdur")
                        }
                    }
                    IconButton(
                        onClick = {
                            safeLaunchActivityResult(
                                context = context,
                                launcher = imagePicker,
                                input = PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                                source = "Çift Sütun Çeviri Görsel Seç"
                            )
                        },
                        modifier = Modifier.testTag("bilingual_pick_image_button")
                    ) {
                        Icon(Icons.Rounded.PhotoLibrary, contentDescription = "Görsel Seç")
                    }
                }
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            val previewFile = state.sourcePreviewPath?.let { File(it) }?.takeIf { it.exists() }
                            if (previewFile != null) {
                                AsyncImage(
                                    model = previewFile,
                                    contentDescription = "Kaynak belge",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(width = 56.dp, height = 74.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                )
                            } else {
                                Box(
                                    modifier = Modifier
                                        .size(width = 56.dp, height = 74.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(accent.copy(alpha = 0.12f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Rounded.Translate, contentDescription = null, tint = accent)
                                }
                            }
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = "Yan Yana Çeviri + Sözlük & Sesli Okuma",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Paragraf hizalı çeviri, terim sözlüğü, cümle açıklamaları ve iki sütunlu karşılaştırmalı PDF.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Text(
                            text = "Hedef Çeviri Dili",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            TranslateLanguage.entries.forEach { lang ->
                                FilterChip(
                                    selected = state.targetLanguage == lang,
                                    onClick = { onTargetLanguageChange(lang) },
                                    label = { Text(lang.label) },
                                    modifier = Modifier.testTag("bilingual_lang_${lang.code}")
                                )
                            }
                        }

                        OutlinedTextField(
                            value = state.extraText,
                            onValueChange = onExtraTextChange,
                            label = { Text("Ek / Yapıştırılan Metin (isteğe bağlı)") },
                            placeholder = { Text("Görsel yoksa metni buraya yapıştırabilirsiniz…") },
                            minLines = 2,
                            maxLines = 4,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("bilingual_extra_text_input")
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    safeLaunchActivityResult(
                                        context = context,
                                        launcher = imagePicker,
                                        input = PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                                        source = "Çift Sütun Çeviri Görsel Değiştir"
                                    )
                                },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("bilingual_gallery_cta")
                            ) {
                                Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Görsel Seç", maxLines = 1)
                            }
                            Button(
                                onClick = onGenerate,
                                enabled = !state.isLoading && (state.sourcePreviewPath != null || state.extraText.isNotBlank()),
                                colors = ButtonDefaults.buttonColors(containerColor = accent),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1.3f)
                                    .height(48.dp)
                                    .testTag("bilingual_generate_button")
                            ) {
                                if (state.isLoading) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        strokeWidth = 2.dp,
                                        color = Color.White
                                    )
                                } else {
                                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                                }
                                Spacer(Modifier.width(6.dp))
                                Text(if (state.isLoading) "Çevriliyor…" else "İki Dilli Çevir")
                            }
                        }
                    }
                }
            }

            state.errorMessage?.let { err ->
                item {
                    Surface(
                        color = MaterialTheme.colorScheme.errorContainer,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = err,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(14.dp)
                        )
                    }
                }
            }

            val res = state.result
            if (res != null) {
                item {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = accent.copy(alpha = 0.08f)),
                        border = BorderStroke(1.dp, accent.copy(alpha = 0.30f))
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(Icons.Rounded.Summarize, contentDescription = null, tint = accent)
                                    Text(
                                        text = "Karşılaştırmalı Özet",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = accent.copy(alpha = 0.16f)
                                ) {
                                    Text(
                                        text = "${res.detectedSourceLanguage} → ${res.targetLanguageLabel}",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = accent,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }
                            if (res.comparativeSummary.isNotBlank()) {
                                Text(
                                    text = res.comparativeSummary,
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }
                            if (res.keyPointsAndNuances.isNotEmpty()) {
                                HorizontalDivider(color = accent.copy(alpha = 0.18f))
                                Text(
                                    text = "Kritik Maddeler & Nüanslar",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = accent
                                )
                                res.keyPointsAndNuances.forEach { pt ->
                                    Text("• $pt", style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                    }
                }

                // Search bar across sections & glossary
                item {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        singleLine = true,
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                        trailingIcon = {
                            if (searchQuery.isNotBlank()) {
                                IconButton(onClick = { searchQuery = "" }) {
                                    Icon(Icons.Rounded.Close, contentDescription = "Aramayı temizle")
                                }
                            }
                        },
                        placeholder = { Text("Cümle, kelime veya terim ara…") },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("bilingual_search_input")
                    )
                }

                // Reader font controls & Markdown parallel copy
                item {
                    BilingualReaderControlsBar(
                        fontSizeSp = fontSizeSp,
                        onDecreaseFont = { if (fontSizeSp > 12) fontSizeSp -= 1 },
                        onIncreaseFont = { if (fontSizeSp < 22) fontSizeSp += 1 },
                        hasSections = res.sections.isNotEmpty(),
                        onCopyMarkdown = {
                            val md = formatBilingualParallelMarkdown(
                                documentTitle = res.documentTitle,
                                sourceLanguage = res.detectedSourceLanguage,
                                targetLanguage = res.targetLanguageLabel,
                                sections = res.sections,
                                summary = res.comparativeSummary
                            )
                            copyText("Paralel Markdown", md)
                        }
                    )
                }

                // View mode chips + Glossary trigger
                item {
                    val favCount = state.favoriteSectionIndices.size
                    val glossaryCount = state.studyResult?.glossary?.size ?: 0
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        FilterChip(
                            selected = viewMode == BilingualViewMode.SPLIT,
                            onClick = { viewMode = BilingualViewMode.SPLIT },
                            leadingIcon = { Icon(Icons.Rounded.ViewColumn, contentDescription = null, modifier = Modifier.size(16.dp)) },
                            label = { Text("Yan Yana (${res.sections.size})") },
                            modifier = Modifier.testTag("bilingual_mode_split")
                        )
                        FilterChip(
                            selected = viewMode == BilingualViewMode.STACKED,
                            onClick = { viewMode = BilingualViewMode.STACKED },
                            leadingIcon = { Icon(Icons.Rounded.ViewAgenda, contentDescription = null, modifier = Modifier.size(16.dp)) },
                            label = { Text("Alt Alta") },
                            modifier = Modifier.testTag("bilingual_mode_stacked")
                        )
                        FilterChip(
                            selected = viewMode == BilingualViewMode.FULL,
                            onClick = { viewMode = BilingualViewMode.FULL },
                            leadingIcon = { Icon(Icons.Rounded.Summarize, contentDescription = null, modifier = Modifier.size(16.dp)) },
                            label = { Text("Tam Çeviri") },
                            modifier = Modifier.testTag("bilingual_mode_full")
                        )
                        FilterChip(
                            selected = viewMode == BilingualViewMode.FAVORITES,
                            onClick = { viewMode = BilingualViewMode.FAVORITES },
                            leadingIcon = { Icon(Icons.Rounded.Star, contentDescription = null, modifier = Modifier.size(16.dp)) },
                            label = { Text("Favoriler ($favCount)") },
                            modifier = Modifier.testTag("bilingual_mode_favorites")
                        )
                        FilterChip(
                            selected = viewMode == BilingualViewMode.GLOSSARY,
                            onClick = { viewMode = BilingualViewMode.GLOSSARY },
                            leadingIcon = { Icon(Icons.AutoMirrored.Rounded.MenuBook, contentDescription = null, modifier = Modifier.size(16.dp)) },
                            label = { Text(if (glossaryCount > 0) "Sözlük ($glossaryCount)" else "Sözlük") },
                            modifier = Modifier.testTag("bilingual_mode_glossary")
                        )
                    }
                }

                // AI Glossary & Sentence Explanations Action Card
                item {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f)),
                        border = BorderStroke(1.dp, accent.copy(alpha = 0.25f))
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.MenuBook, contentDescription = null, tint = accent)
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Terim Sözlüğü & Cümle Açıklaması",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "Önemli kavramları, deyimleri ve zor cümleleri Türkçe açıklar.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Button(
                                onClick = {
                                    onGenerateGlossary()
                                    viewMode = BilingualViewMode.GLOSSARY
                                },
                                enabled = !state.isGeneratingStudy && res.sections.isNotEmpty(),
                                colors = ButtonDefaults.buttonColors(containerColor = accent),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("bilingual_generate_glossary_button")
                            ) {
                                if (state.isGeneratingStudy) {
                                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = Color.White)
                                    Spacer(Modifier.width(8.dp))
                                    Text("Sözlük Hazırlanıyor…")
                                } else {
                                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text(if (state.studyResult != null) "Sözlüğü & Açıklamaları Yenile" else "Sözlük & Açıklama Üret")
                                }
                            }
                            state.studyError?.let { sErr ->
                                Text(text = sErr, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }

                val filteredSections = res.sections.filter { sec ->
                    val matchesFav = viewMode != BilingualViewMode.FAVORITES || sec.sectionIndex in state.favoriteSectionIndices
                    val matchesQuery = com.example.ui.components.matchesBilingualQueryTurkish(
                        searchQuery,
                        sec.sourceParagraph,
                        sec.translatedParagraph,
                        sec.note
                    )
                    matchesFav && matchesQuery
                }

                when (viewMode) {
                    BilingualViewMode.FULL -> {
                        item {
                            val fullTranslated = filteredSections.joinToString("\n\n") { it.translatedParagraph }
                            Card(
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "Tam Çeviri (${res.targetLanguageLabel})",
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold,
                                            color = accent
                                        )
                                        IconButton(
                                            onClick = { speakText("full_dst", fullTranslated, res.targetLanguageLabel) },
                                            modifier = Modifier.testTag("bilingual_tts_full_button")
                                        ) {
                                            Icon(
                                                imageVector = if (speakingKey == "full_dst") Icons.Rounded.Stop else Icons.AutoMirrored.Rounded.VolumeUp,
                                                contentDescription = "Tam çeviriyi sesli oku",
                                                tint = accent
                                            )
                                        }
                                    }
                                    Text(
                                        text = fullTranslated.ifBlank { "Aramayla eşleşen metin bulunamadı." },
                                        style = MaterialTheme.typography.bodyMedium.copy(
                                            fontSize = fontSizeSp.sp,
                                            lineHeight = (fontSizeSp + 7).sp
                                        )
                                    )
                                }
                            }
                        }
                    }

                    BilingualViewMode.GLOSSARY -> {
                        val study = state.studyResult
                        if (study == null) {
                            item {
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = if (state.isGeneratingStudy) "Yapay zeka terimleri ve cümle açıklamalarını çıkarıyor…"
                                        else "Yukarıdaki \"Sözlük & Açıklama Üret\" butonuna dokunarak belgeye özel sözlük çıkarabilirsiniz.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(16.dp)
                                    )
                                }
                            }
                        } else {
                            val filteredTerms = study.glossary.filter { t ->
                                com.example.ui.components.matchesBilingualQueryTurkish(
                                    searchQuery,
                                    t.sourceTerm,
                                    t.translatedTerm,
                                    t.explanation
                                )
                            }
                            if (filteredTerms.isNotEmpty()) {
                                item {
                                    Text(
                                        text = "Terim Sözlüğü (${filteredTerms.size})",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                items(filteredTerms, key = { "${it.sourceTerm}_${it.translatedTerm}" }) { term ->
                                    val tKey = "term_${term.sourceTerm}"
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = MaterialTheme.colorScheme.surface,
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(start = 12.dp, end = 4.dp, top = 10.dp, bottom = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                ) {
                                                    Text(
                                                        text = "${term.sourceTerm} → ${term.translatedTerm}",
                                                        style = MaterialTheme.typography.labelLarge,
                                                        fontWeight = FontWeight.Bold,
                                                        color = accent
                                                    )
                                                    if (term.category.isNotBlank()) {
                                                        Surface(
                                                            shape = RoundedCornerShape(6.dp),
                                                            color = accent.copy(alpha = 0.14f)
                                                        ) {
                                                            Text(
                                                                text = term.category,
                                                                style = MaterialTheme.typography.labelSmall,
                                                                color = accent,
                                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                                            )
                                                        }
                                                    }
                                                }
                                                if (term.explanation.isNotBlank()) {
                                                    Text(term.explanation, style = MaterialTheme.typography.bodySmall)
                                                }
                                            }
                                            IconButton(
                                                onClick = { speakText(tKey, term.sourceTerm, res.detectedSourceLanguage) }
                                            ) {
                                                Icon(
                                                    imageVector = if (speakingKey == tKey) Icons.Rounded.Stop else Icons.AutoMirrored.Rounded.VolumeUp,
                                                    contentDescription = "Terimi telaffuz et",
                                                    tint = accent
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            if (study.sentenceNotes.isNotEmpty()) {
                                item {
                                    Text(
                                        text = "Cümle Cümle Açıklamalar (${study.sentenceNotes.size})",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                items(study.sentenceNotes, key = { "${it.sectionIndex}_${it.sentenceFocus}" }) { sn ->
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.45f),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(12.dp),
                                            verticalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Text(
                                                text = "Bölüm ${sn.sectionIndex} • ${sn.sentenceFocus}",
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onTertiaryContainer
                                            )
                                            Text(
                                                text = sn.explanation,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onTertiaryContainer
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    BilingualViewMode.SPLIT, BilingualViewMode.STACKED, BilingualViewMode.FAVORITES -> {
                        if (filteredSections.isEmpty()) {
                            item {
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = if (viewMode == BilingualViewMode.FAVORITES) {
                                            "Henüz favori cümle/bölüm işaretlemediniz. Kartlardaki yıldız ikonuna dokunun."
                                        } else {
                                            "Aramanızla eşleşen bölüm bulunamadı."
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(16.dp)
                                    )
                                }
                            }
                        } else {
                            items(filteredSections, key = { it.sectionIndex }) { sec ->
                                val isFav = sec.sectionIndex in state.favoriteSectionIndices
                                val srcTtsKey = "src_${sec.sectionIndex}"
                                val dstTtsKey = "dst_${sec.sectionIndex}"
                                Card(
                                    shape = RoundedCornerShape(16.dp),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                    border = BorderStroke(
                                        width = if (isFav) 1.5.dp else 1.dp,
                                        color = if (isFav) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.outlineVariant
                                    ),
                                    modifier = Modifier.testTag("bilingual_section_${sec.sectionIndex}")
                                ) {
                                    Column(
                                        modifier = Modifier.padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = "Bölüm ${sec.sectionIndex}",
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = accent
                                            )
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                IconButton(
                                                    onClick = { onToggleFavoriteSection(sec.sectionIndex) },
                                                    modifier = Modifier.testTag("bilingual_fav_${sec.sectionIndex}")
                                                ) {
                                                    Icon(
                                                        imageVector = if (isFav) Icons.Rounded.Star else Icons.Rounded.StarOutline,
                                                        contentDescription = if (isFav) "Favoriden çıkar" else "Favorilere ekle",
                                                        tint = if (isFav) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                                IconButton(
                                                    onClick = {
                                                        copyText("Bölüm ${sec.sectionIndex}", "${sec.sourceParagraph}\n---\n${sec.translatedParagraph}")
                                                    }
                                                ) {
                                                    Icon(Icons.Rounded.ContentCopy, contentDescription = "Bölümü kopyala", modifier = Modifier.size(18.dp))
                                                }
                                            }
                                        }

                                        if (viewMode == BilingualViewMode.STACKED) {
                                            Column(
                                                modifier = Modifier.fillMaxWidth(),
                                                verticalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                Surface(
                                                    shape = RoundedCornerShape(10.dp),
                                                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                                                    modifier = Modifier.fillMaxWidth()
                                                ) {
                                                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                                        Row(
                                                            modifier = Modifier.fillMaxWidth(),
                                                            horizontalArrangement = Arrangement.SpaceBetween,
                                                            verticalAlignment = Alignment.CenterVertically
                                                        ) {
                                                            Text(
                                                                text = res.detectedSourceLanguage.uppercase(),
                                                                style = MaterialTheme.typography.labelSmall,
                                                                fontWeight = FontWeight.Bold,
                                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                                            )
                                                            IconButton(
                                                                onClick = { speakText(srcTtsKey, sec.sourceParagraph, res.detectedSourceLanguage) },
                                                                modifier = Modifier.testTag("bilingual_tts_src_${sec.sectionIndex}")
                                                            ) {
                                                                Icon(
                                                                    imageVector = if (speakingKey == srcTtsKey) Icons.Rounded.Stop else Icons.AutoMirrored.Rounded.VolumeUp,
                                                                    contentDescription = "Orijinal metni sesli oku",
                                                                    modifier = Modifier.size(18.dp),
                                                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                                                )
                                                            }
                                                        }
                                                        Text(
                                                            text = sec.sourceParagraph,
                                                            style = MaterialTheme.typography.bodySmall.copy(
                                                                fontSize = fontSizeSp.sp,
                                                                lineHeight = (fontSizeSp + 6).sp
                                                            )
                                                        )
                                                    }
                                                }
                                                Surface(
                                                    shape = RoundedCornerShape(10.dp),
                                                    color = accent.copy(alpha = 0.08f),
                                                    modifier = Modifier.fillMaxWidth()
                                                ) {
                                                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                                        Row(
                                                            modifier = Modifier.fillMaxWidth(),
                                                            horizontalArrangement = Arrangement.SpaceBetween,
                                                            verticalAlignment = Alignment.CenterVertically
                                                        ) {
                                                            Text(
                                                                text = res.targetLanguageLabel.uppercase(),
                                                                style = MaterialTheme.typography.labelSmall,
                                                                fontWeight = FontWeight.Bold,
                                                                color = accent
                                                            )
                                                            IconButton(
                                                                onClick = { speakText(dstTtsKey, sec.translatedParagraph, res.targetLanguageLabel) },
                                                                modifier = Modifier.testTag("bilingual_tts_dst_${sec.sectionIndex}")
                                                            ) {
                                                                Icon(
                                                                    imageVector = if (speakingKey == dstTtsKey) Icons.Rounded.Stop else Icons.AutoMirrored.Rounded.VolumeUp,
                                                                    contentDescription = "Çeviriyi sesli oku",
                                                                    modifier = Modifier.size(18.dp),
                                                                    tint = accent
                                                                )
                                                            }
                                                        }
                                                        Text(
                                                            text = sec.translatedParagraph,
                                                            style = MaterialTheme.typography.bodySmall.copy(
                                                                fontSize = fontSizeSp.sp,
                                                                lineHeight = (fontSizeSp + 6).sp
                                                            )
                                                        )
                                                    }
                                                }
                                            }
                                        } else {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                                            ) {
                                                Surface(
                                                    shape = RoundedCornerShape(10.dp),
                                                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                                                    modifier = Modifier.weight(1f)
                                                ) {
                                                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                                        Row(
                                                            modifier = Modifier.fillMaxWidth(),
                                                            horizontalArrangement = Arrangement.SpaceBetween,
                                                            verticalAlignment = Alignment.CenterVertically
                                                        ) {
                                                            Text(
                                                                text = res.detectedSourceLanguage.uppercase(),
                                                                style = MaterialTheme.typography.labelSmall,
                                                                fontWeight = FontWeight.Bold,
                                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                                            )
                                                            IconButton(
                                                                onClick = { speakText(srcTtsKey, sec.sourceParagraph, res.detectedSourceLanguage) },
                                                                modifier = Modifier.testTag("bilingual_tts_src_${sec.sectionIndex}")
                                                            ) {
                                                                Icon(
                                                                    imageVector = if (speakingKey == srcTtsKey) Icons.Rounded.Stop else Icons.AutoMirrored.Rounded.VolumeUp,
                                                                    contentDescription = "Orijinal metni sesli oku",
                                                                    modifier = Modifier.size(18.dp),
                                                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                                                )
                                                            }
                                                        }
                                                        Text(
                                                            text = sec.sourceParagraph,
                                                            style = MaterialTheme.typography.bodySmall.copy(
                                                                fontSize = fontSizeSp.sp,
                                                                lineHeight = (fontSizeSp + 6).sp
                                                            )
                                                        )
                                                    }
                                                }
                                                Surface(
                                                    shape = RoundedCornerShape(10.dp),
                                                    color = accent.copy(alpha = 0.08f),
                                                    modifier = Modifier.weight(1f)
                                                ) {
                                                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                                        Row(
                                                            modifier = Modifier.fillMaxWidth(),
                                                            horizontalArrangement = Arrangement.SpaceBetween,
                                                            verticalAlignment = Alignment.CenterVertically
                                                        ) {
                                                            Text(
                                                                text = res.targetLanguageLabel.uppercase(),
                                                                style = MaterialTheme.typography.labelSmall,
                                                                fontWeight = FontWeight.Bold,
                                                                color = accent
                                                            )
                                                            IconButton(
                                                                onClick = { speakText(dstTtsKey, sec.translatedParagraph, res.targetLanguageLabel) },
                                                                modifier = Modifier.testTag("bilingual_tts_dst_${sec.sectionIndex}")
                                                            ) {
                                                                Icon(
                                                                    imageVector = if (speakingKey == dstTtsKey) Icons.Rounded.Stop else Icons.AutoMirrored.Rounded.VolumeUp,
                                                                    contentDescription = "Çeviriyi sesli oku",
                                                                    modifier = Modifier.size(18.dp),
                                                                    tint = accent
                                                                )
                                                            }
                                                        }
                                                        Text(
                                                            text = sec.translatedParagraph,
                                                            style = MaterialTheme.typography.bodySmall.copy(
                                                                fontSize = fontSizeSp.sp,
                                                                lineHeight = (fontSizeSp + 6).sp
                                                            )
                                                        )
                                                    }
                                                }
                                            }
                                        }

                                        if (sec.note.isNotBlank()) {
                                            Surface(
                                                shape = RoundedCornerShape(8.dp),
                                                color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.55f),
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                Text(
                                                    text = "Not: ${sec.note}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onTertiaryContainer,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Export actions including 2-column comparison PDF
                item {
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = onSharePdf,
                            colors = ButtonDefaults.buttonColors(containerColor = accent),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("bilingual_share_pdf_button")
                        ) {
                            Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("İki Sütunlu PDF")
                        }
                        OutlinedButton(
                            onClick = {
                                val baseName = res.documentTitle
                                    .ifBlank { "Iki_Dilli_Ceviri" }
                                    .replace(Regex("[^a-zA-Z0-9çğıöşüÇĞİÖŞÜ_-]"), "_")
                                    .take(36)
                                safeLaunchActivityResult(
                                    context = context,
                                    launcher = pdfSaveLauncher,
                                    input = "${baseName}_Iki_Sutun.pdf",
                                    source = "Çift Sütun Çeviri PDF Kaydet"
                                )
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("bilingual_save_pdf_button")
                        ) {
                            Icon(Icons.Rounded.SaveAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("PDF Kaydet")
                        }
                        OutlinedButton(
                            onClick = { copyText("İki Dilli Rapor", onBuildExportText()) },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("bilingual_copy_all_button")
                        ) {
                            Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Kopyala")
                        }
                        OutlinedButton(
                            onClick = onShareTxt,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("bilingual_share_txt_button")
                        ) {
                            Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("TXT Paylaş")
                        }
                        if (state.documentId != null) {
                            OutlinedButton(
                                onClick = onSaveToDocumentNotes,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("bilingual_save_notes_button")
                            ) {
                                Icon(Icons.Rounded.BookmarkAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Belge Notlarına Kaydet")
                            }
                        }
                    }
                }
            }
        }
    }
}
