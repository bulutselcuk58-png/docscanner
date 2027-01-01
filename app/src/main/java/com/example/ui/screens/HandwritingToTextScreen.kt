package com.example.ui.screens

import android.content.ClipData
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.automirrored.rounded.TextSnippet
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckBox
import androidx.compose.material.icons.rounded.CheckBoxOutlineBlank
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Draw
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.EventAvailable
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Close
import coil.compose.AsyncImage
import com.example.core.safeCopyPlainText
import com.example.scanner.HandwritingTaskItem
import com.example.scanner.TaskPriority
import com.example.ui.components.HandwritingEditorToolsBar
import com.example.ui.components.cleanupHandwritingWhitespace
import com.example.ui.components.computeTextStats
import com.example.ui.components.countTurkishSearchMatches
import com.example.ui.components.filterMatchingLinesTurkish
import com.example.ui.components.formatTextStatsChip
import com.example.ui.components.joinHandwritingBrokenLines
import com.example.ui.components.lowercaseHandwritingTurkish
import com.example.viewmodel.HandwritingUiState
import com.example.core.safeLaunchActivityResult
import java.io.File

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun HandwritingToTextScreen(
    state: HandwritingUiState,
    onBack: () -> Unit,
    onPickImageUri: (Uri) -> Unit,
    onTitleChange: (String) -> Unit,
    onTextChange: (String) -> Unit,
    onSaveToDocument: () -> Unit,
    onShareTxt: () -> Unit,
    onShareDocx: () -> Unit,
    onNotifyCopied: () -> Unit,
    onExtractTasks: () -> Unit = {},
    onToggleTaskDone: (String) -> Unit = {},
    onAddTaskToCalendar: (HandwritingTaskItem) -> Unit = {},
    onSetTaskReminder: (HandwritingTaskItem) -> Unit = {},
    onExportTasksIcs: () -> Unit = {},
    onGenerateSummary: () -> Unit = {},
    onToggleChecklistDone: (String) -> Unit = {},
    onSaveChecklistToDocument: () -> Unit = {},
    onBuildSummaryText: () -> String = { "" }
) {
    val context = LocalContext.current
    val clipboard = LocalClipboard.current
    val clipboardScope = rememberCoroutineScope()
    var lastPickedUri by remember { mutableStateOf<Uri?>(null) }
    var searchQuery by remember { mutableStateOf("") }
    var editorFontSizeSp by remember { mutableIntStateOf(15) }
    var previousCleanText by remember(state.title) { mutableStateOf<String?>(null) }
    val textStats = remember(state.cleanText) { computeTextStats(state.cleanText) }
    val searchMatchCount = remember(state.cleanText, searchQuery) {
        countTurkishSearchMatches(state.cleanText, searchQuery)
    }
    val matchingLines = remember(state.cleanText, searchQuery) {
        filterMatchingLinesTurkish(state.cleanText, searchQuery)
    }
    val pickMediaLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            lastPickedUri = uri
            onPickImageUri(uri)
        }
    }

    BackHandler { onBack() }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "El Yazısı → Dijital Metin",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Notları metne, görev listesine ve takvime çevir",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("handwriting_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Geri"
                        )
                    }
                },
                actions = {
                    if (state.cleanText.isNotBlank()) {
                        IconButton(
                            onClick = {
                                val text = if (state.title.isNotBlank()) {
                                    "${state.title}\n\n${state.cleanText}"
                                } else {
                                    state.cleanText
                                }
                                clipboardScope.launch {
                                    safeCopyPlainText(context, clipboard, "El yazısı metni", text, "El Yazısı Kopyalama")
                                }
                                onNotifyCopied()
                            },
                            modifier = Modifier.testTag("handwriting_copy_action")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ContentCopy,
                                contentDescription = "Metni kopyala"
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 600.dp),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Source preview / picker
                item {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            if (state.sourcePreviewPath != null) {
                                AsyncImage(
                                    model = File(state.sourcePreviewPath),
                                    contentDescription = "El yazısı önizleme",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(180.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                )
                            } else {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f))
                                        .padding(vertical = 26.dp, horizontal = 16.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Draw,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(34.dp)
                                    )
                                    Text(
                                        text = "El yazısı not fotoğrafı seçin",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "El yazıları temiz metne, görev listesine ve takvim etkinliklerine dönüştürülür.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            OutlinedButton(
                                onClick = {
                                    safeLaunchActivityResult(
                                        context = context,
                                        launcher = pickMediaLauncher,
                                        input = PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                                        source = "El Yazısı Görsel Seç"
                                    )
                                },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("handwriting_pick_image_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.PhotoLibrary,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(if (state.sourcePreviewPath != null) "Başka Fotoğraf Seç" else "Galeriden El Yazısı Seç")
                            }
                        }
                    }
                }

                if (state.isLoading) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(18.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(26.dp),
                                    strokeWidth = 3.dp
                                )
                                Column {
                                    Text(
                                        text = "El yazısı çözümleniyor…",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "Satırlar, Türkçe karakterler ve maddeler düzenleniyor.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }

                if (!state.errorMessage.isNullOrBlank()) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.errorContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.ErrorOutline,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onErrorContainer
                                    )
                                    Text(
                                        text = state.errorMessage,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onErrorContainer,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.End
                                ) {
                                    OutlinedButton(
                                        onClick = {
                                            val retryUri = lastPickedUri
                                            if (retryUri != null) {
                                                onPickImageUri(retryUri)
                                            } else {
                                                safeLaunchActivityResult(
                                                    context = context,
                                                    launcher = pickMediaLauncher,
                                                    input = PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                                                    source = "El Yazısı Görsel Değiştir"
                                                )
                                            }
                                        },
                                        enabled = !state.isLoading,
                                        modifier = Modifier
                                            .height(48.dp)
                                            .testTag("handwriting_retry_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Refresh,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(if (lastPickedUri != null) "Tekrar Dene" else "Görsel Seç")
                                    }
                                }
                            }
                        }
                    }
                }

                if (state.cleanText.isNotBlank() || state.title.isNotBlank()) {
                    if (state.readabilityNote.isNotBlank()) {
                        item {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.AutoAwesome,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = state.readabilityNote,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer
                                    )
                                }
                            }
                        }
                    }

                    item {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                OutlinedTextField(
                                    value = state.title,
                                    onValueChange = onTitleChange,
                                    label = { Text("Not Başlığı") },
                                    singleLine = true,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("handwriting_title_input")
                                )

                                // Word / character / line stats chip
                                if (textStats.charCount > 0) {
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                                        modifier = Modifier.testTag("handwriting_text_stats_chip")
                                    ) {
                                        Text(
                                            text = formatTextStatsChip(textStats),
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                        )
                                    }
                                }

                                // Turkish-aware in-text search
                                if (state.cleanText.isNotBlank()) {
                                    OutlinedTextField(
                                        value = searchQuery,
                                        onValueChange = { searchQuery = it },
                                        placeholder = { Text("Metin içinde ara...") },
                                        leadingIcon = {
                                            Icon(Icons.Rounded.Search, contentDescription = null)
                                        },
                                        trailingIcon = {
                                            if (searchQuery.isNotEmpty()) {
                                                IconButton(
                                                    onClick = { searchQuery = "" },
                                                    modifier = Modifier.testTag("handwriting_search_clear_button")
                                                ) {
                                                    Icon(Icons.Rounded.Close, contentDescription = "Aramayı temizle")
                                                }
                                            }
                                        },
                                        supportingText = if (searchQuery.isNotBlank()) {
                                            {
                                                Text(
                                                    if (searchMatchCount > 0) {
                                                        "$searchMatchCount eşleşme • ${matchingLines.size} satır"
                                                    } else {
                                                        "Eşleşme bulunamadı"
                                                    }
                                                )
                                            }
                                        } else null,
                                        singleLine = true,
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("handwriting_search_input")
                                    )

                                    if (searchQuery.isNotBlank() && matchingLines.isNotEmpty()) {
                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Column(
                                                modifier = Modifier.padding(10.dp),
                                                verticalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Text(
                                                    text = "Eşleşen Satırlar (${matchingLines.size})",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    color = MaterialTheme.colorScheme.primary
                                                )
                                                matchingLines.take(5).forEach { line ->
                                                    Text(
                                                        text = "• $line",
                                                        style = MaterialTheme.typography.bodySmall,
                                                        maxLines = 2,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }

                                if (state.cleanText.isNotBlank()) {
                                    HandwritingEditorToolsBar(
                                        fontSizeSp = editorFontSizeSp,
                                        canUndo = previousCleanText != null,
                                        onDecreaseFontSize = { editorFontSizeSp = (editorFontSizeSp - 1).coerceAtLeast(12) },
                                        onIncreaseFontSize = { editorFontSizeSp = (editorFontSizeSp + 1).coerceAtMost(22) },
                                        onCleanupWhitespace = {
                                            val updated = cleanupHandwritingWhitespace(state.cleanText)
                                            if (updated != state.cleanText) {
                                                previousCleanText = state.cleanText
                                                onTextChange(updated)
                                            }
                                        },
                                        onJoinLines = {
                                            val updated = joinHandwritingBrokenLines(state.cleanText)
                                            if (updated != state.cleanText) {
                                                previousCleanText = state.cleanText
                                                onTextChange(updated)
                                            }
                                        },
                                        onLowercaseTurkish = {
                                            val updated = lowercaseHandwritingTurkish(state.cleanText)
                                            if (updated != state.cleanText) {
                                                previousCleanText = state.cleanText
                                                onTextChange(updated)
                                            }
                                        },
                                        onUndo = {
                                            previousCleanText?.let { prev ->
                                                onTextChange(prev)
                                                previousCleanText = null
                                            }
                                        }
                                    )
                                }

                                OutlinedTextField(
                                    value = state.cleanText,
                                    onValueChange = onTextChange,
                                    label = { Text("Dijital Metin (Düzenlenebilir)") },
                                    textStyle = MaterialTheme.typography.bodyLarge.copy(
                                        fontSize = editorFontSizeSp.sp,
                                        lineHeight = (editorFontSizeSp * 1.45f).sp
                                    ),
                                    minLines = 7,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("handwriting_text_input")
                                )
                            }
                        }
                    }

                    // AI Structured Summary & Interactive Checklist Card
                    item(key = "handwriting_summary_card") {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.35f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Checklist,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.tertiary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "Düzenli Özet & Kontrol Listesi",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = "Dağınık el yazısını temiz özet ve işaretlenebilir listeye çevir",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    if (state.summaryResult != null) {
                                        IconButton(
                                            onClick = {
                                                val txt = onBuildSummaryText()
                                                if (txt.isNotBlank()) {
                                                    clipboardScope.launch {
                                                        safeCopyPlainText(context, clipboard, "Özet", txt, "El Yazısı Özet Kopyalama")
                                                    }
                                                    onNotifyCopied()
                                                }
                                            },
                                            modifier = Modifier.testTag("handwriting_copy_summary_button")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.ContentCopy,
                                                contentDescription = "Özeti ve listeyi kopyala",
                                                tint = MaterialTheme.colorScheme.tertiary
                                            )
                                        }
                                    }
                                }

                                Button(
                                    onClick = onGenerateSummary,
                                    enabled = state.cleanText.isNotBlank() && !state.isGeneratingSummary,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("handwriting_generate_summary_button")
                                ) {
                                    if (state.isGeneratingSummary) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(18.dp),
                                            strokeWidth = 2.dp,
                                            color = MaterialTheme.colorScheme.onPrimary
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text("Özet ve liste hazırlanıyor…")
                                    } else {
                                        Icon(
                                            imageVector = Icons.Rounded.AutoAwesome,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = if (state.summaryResult != null) "Özeti & Listeyi Yenile"
                                            else "Düzenli Özet ve Kontrol Listesi Üret",
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }

                                if (!state.summaryError.isNullOrBlank()) {
                                    Text(
                                        text = state.summaryError,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.error
                                    )
                                }

                                state.summaryResult?.let { sum ->
                                    if (sum.headline.isNotBlank() || sum.executiveSummary.isNotBlank()) {
                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.35f),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Column(
                                                modifier = Modifier.padding(12.dp),
                                                verticalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                if (sum.headline.isNotBlank()) {
                                                    Text(
                                                        text = sum.headline,
                                                        style = MaterialTheme.typography.titleSmall,
                                                        fontWeight = FontWeight.Bold,
                                                        color = MaterialTheme.colorScheme.onSurface
                                                    )
                                                }
                                                if (sum.executiveSummary.isNotBlank()) {
                                                    Text(
                                                        text = sum.executiveSummary,
                                                        style = MaterialTheme.typography.bodyMedium,
                                                        color = MaterialTheme.colorScheme.onSurface
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    if (sum.keyTakeaways.isNotEmpty()) {
                                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Text(
                                                text = "Ana Çıkarımlar",
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                            sum.keyTakeaways.forEach { pt ->
                                                Text(
                                                    text = "• $pt",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurface
                                                )
                                            }
                                        }
                                    }

                                    if (sum.checklistItems.isNotEmpty()) {
                                        val doneCount = sum.checklistItems.count { it.isDone }
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = "Kontrol Listesi",
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Text(
                                                text = "$doneCount / ${sum.checklistItems.size} tamamlandı",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.SemiBold,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                        sum.checklistItems.forEach { item ->
                                            Surface(
                                                shape = RoundedCornerShape(10.dp),
                                                color = if (item.isDone) {
                                                    MaterialTheme.colorScheme.surfaceContainerLow
                                                } else {
                                                    MaterialTheme.colorScheme.surfaceContainerLowest
                                                },
                                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .clickable { onToggleChecklistDone(item.id) }
                                                    .testTag("handwriting_checklist_item_${item.id}")
                                            ) {
                                                Row(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .padding(horizontal = 10.dp, vertical = 10.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = if (item.isDone) Icons.Rounded.CheckBox else Icons.Rounded.CheckBoxOutlineBlank,
                                                        contentDescription = if (item.isDone) "Tamamlandı" else "Tamamlanmadı",
                                                        tint = if (item.isDone) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                                                        modifier = Modifier.size(20.dp)
                                                    )
                                                    Column(modifier = Modifier.weight(1f)) {
                                                        Text(
                                                            text = item.text,
                                                            style = MaterialTheme.typography.bodySmall,
                                                            textDecoration = if (item.isDone) TextDecoration.LineThrough else TextDecoration.None,
                                                            color = if (item.isDone) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface
                                                        )
                                                        if (item.group.isNotBlank()) {
                                                            Text(
                                                                text = item.group,
                                                                style = MaterialTheme.typography.labelSmall,
                                                                color = MaterialTheme.colorScheme.tertiary
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                        if (state.sourceDocumentId != null) {
                                            OutlinedButton(
                                                onClick = onSaveChecklistToDocument,
                                                shape = RoundedCornerShape(12.dp),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(48.dp)
                                                    .testTag("handwriting_save_checklist_to_doc")
                                            ) {
                                                Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text("Kontrol Listesini Belgeye Aktar")
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // AI Task & Calendar Extraction Card
                    item {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.EventAvailable,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "Görev Listesi & Takvim",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = "Nottaki yapılacak işleri ve tarihleri otomatik ayıkla",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    val hasDated = state.extractedTasks.any { it.dueDateIso.isNotBlank() }
                                    if (hasDated) {
                                        TextButton(
                                            onClick = onExportTasksIcs,
                                            modifier = Modifier.testTag("handwriting_export_ics_button")
                                        ) {
                                            Text(".ics")
                                        }
                                    }
                                }

                                FilledTonalButton(
                                    onClick = onExtractTasks,
                                    enabled = state.cleanText.isNotBlank() && !state.isExtractingTasks,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("handwriting_extract_tasks_button")
                                ) {
                                    if (state.isExtractingTasks) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(18.dp),
                                            strokeWidth = 2.dp
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text("Görevler ve tarihler çıkarılıyor…")
                                    } else {
                                        Icon(
                                            imageVector = Icons.Rounded.AutoAwesome,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = if (state.extractedTasks.isNotEmpty()) "Görevleri Yeniden Çıkar" else "Notlardan Görev & Takvim Çıkar",
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }

                                if (!state.taskError.isNullOrBlank()) {
                                    Text(
                                        text = state.taskError,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.error
                                    )
                                }

                                if (state.tasksExtractedOnce && state.extractedTasks.isEmpty() && !state.isExtractingTasks) {
                                    Text(
                                        text = "Bu metinde belirgin bir görev veya tarih maddesi bulunamadı.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }

                                state.extractedTasks.forEach { task ->
                                    val priorityColor = when (task.priority) {
                                        TaskPriority.HIGH -> MaterialTheme.colorScheme.error
                                        TaskPriority.MEDIUM -> MaterialTheme.colorScheme.tertiary
                                        TaskPriority.NORMAL -> MaterialTheme.colorScheme.primary
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = if (task.isDone) {
                                            MaterialTheme.colorScheme.surfaceContainerLow
                                        } else {
                                            MaterialTheme.colorScheme.surfaceContainerLowest
                                        },
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(12.dp))
                                            .clickable { onToggleTaskDone(task.id) }
                                            .testTag("handwriting_task_item_${task.id}")
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(start = 10.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
                                            verticalAlignment = Alignment.Top
                                        ) {
                                            Icon(
                                                imageVector = if (task.isDone) Icons.Rounded.CheckBox else Icons.Rounded.CheckBoxOutlineBlank,
                                                contentDescription = if (task.isDone) "Tamamlandı" else "Tamamlanmadı",
                                                tint = if (task.isDone) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                                                modifier = Modifier
                                                    .padding(top = 2.dp)
                                                    .size(22.dp)
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Column(
                                                modifier = Modifier.weight(1f),
                                                verticalArrangement = Arrangement.spacedBy(3.dp)
                                            ) {
                                                Text(
                                                    text = task.title,
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    fontWeight = FontWeight.SemiBold,
                                                    textDecoration = if (task.isDone) TextDecoration.LineThrough else TextDecoration.None,
                                                    color = if (task.isDone) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface
                                                )
                                                FlowRow(
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                                ) {
                                                    Surface(
                                                        shape = RoundedCornerShape(6.dp),
                                                        color = priorityColor.copy(alpha = 0.14f)
                                                    ) {
                                                        Text(
                                                            text = task.priority.label,
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = priorityColor,
                                                            fontWeight = FontWeight.SemiBold,
                                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                        )
                                                    }
                                                    if (task.dueDateIso.isNotBlank()) {
                                                        Surface(
                                                            shape = RoundedCornerShape(6.dp),
                                                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                                                        ) {
                                                            Row(
                                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                                                verticalAlignment = Alignment.CenterVertically,
                                                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                                                            ) {
                                                                Icon(
                                                                    imageVector = Icons.Rounded.Schedule,
                                                                    contentDescription = null,
                                                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                                                    modifier = Modifier.size(12.dp)
                                                                )
                                                                Text(
                                                                    text = buildString {
                                                                        append(task.dueDateIso)
                                                                        if (task.timeText.isNotBlank()) append(" ${task.timeText}")
                                                                    },
                                                                    style = MaterialTheme.typography.labelSmall,
                                                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                                                )
                                                            }
                                                        }
                                                    }
                                                }
                                                if (task.notes.isNotBlank()) {
                                                    Text(
                                                        text = task.notes,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                            }
                                            IconButton(
                                                onClick = { onAddTaskToCalendar(task) },
                                                modifier = Modifier.testTag("handwriting_task_cal_${task.id}")
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.CalendarMonth,
                                                    contentDescription = "Takvime ekle",
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(20.dp)
                                                )
                                            }
                                            if (state.sourceDocumentId != null) {
                                                IconButton(
                                                    onClick = { onSetTaskReminder(task) },
                                                    modifier = Modifier.testTag("handwriting_task_rem_${task.id}")
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.NotificationsActive,
                                                        contentDescription = "Hatırlatıcı kur",
                                                        tint = MaterialTheme.colorScheme.tertiary,
                                                        modifier = Modifier.size(20.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (state.bulletPoints.isNotEmpty()) {
                        item {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Checklist,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Text(
                                            text = "Öne Çıkan Maddeler",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    state.bulletPoints.forEach { point ->
                                        Text(
                                            text = "• $point",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (state.uncertainWords.isNotEmpty()) {
                        item {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.35f),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.35f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Rounded.HelpOutline,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.tertiary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Text(
                                            text = "Kontrol Edilmesi Önerilen Kelimeler",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.tertiary
                                        )
                                    }
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        state.uncertainWords.forEach { word ->
                                            SuggestionChip(
                                                onClick = {
                                                    clipboardScope.launch {
                                                        safeCopyPlainText(
                                                            context = context,
                                                            clipboard = clipboard,
                                                            label = "El Yazısı Kelime",
                                                            text = word,
                                                            source = "El Yazısı Belirsiz Kelime Kopyalama",
                                                            onSuccess = {
                                                                android.widget.Toast.makeText(
                                                                    context,
                                                                    "\"$word\" kopyalandı",
                                                                    android.widget.Toast.LENGTH_SHORT
                                                                ).show()
                                                            }
                                                        )
                                                    }
                                                },
                                                label = { Text(word) },
                                                modifier = Modifier.testTag("handwriting_uncertain_word_chip")
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Action buttons
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            if (state.sourceDocumentId != null) {
                                Button(
                                    onClick = onSaveToDocument,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(50.dp)
                                        .testTag("handwriting_save_to_doc_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Save,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Belgenin OCR Metnine Kaydet", fontWeight = FontWeight.Bold)
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                OutlinedButton(
                                    onClick = onShareTxt,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("handwriting_share_txt_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.TextSnippet,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("TXT")
                                }
                                Button(
                                    onClick = onShareDocx,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("handwriting_share_docx_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Description,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Word (.docx)")
                                }
                            }
                        }
                    }
                }

                item { Spacer(modifier = Modifier.height(16.dp)) }
            }
        }
    }
}
