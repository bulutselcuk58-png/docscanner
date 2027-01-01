package com.example.ui.screens

import android.content.ClipData
import android.net.Uri
import android.widget.Toast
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Flip
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.ThumbDown
import androidx.compose.material.icons.rounded.ThumbUp
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import com.example.core.safeCopyPlainText
import com.example.core.safeLaunchActivityResult
import com.example.data.DocumentWithPages
import com.example.scanner.QuizAttemptRecord
import com.example.scanner.StudyQuizQuestion
import com.example.ui.components.StudyCardFilterMode
import com.example.ui.components.StudyFlashcardSessionSummaryCard
import com.example.ui.components.StudyFlashcardsActionControlsRow
import com.example.ui.components.buildFlashcardDeckOrder
import com.example.ui.components.computeFlashcardProgressStats
import com.example.ui.components.computeFlashcardSessionSummary
import com.example.ui.components.filterFlashcardIndices
import com.example.viewmodel.StudyPackUiState
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun StudyFlashcardsScreen(
    state: StudyPackUiState,
    onBack: () -> Unit,
    onPickImageUri: (Uri) -> Unit,
    onRegenerate: () -> Unit,
    onGenerateTargeted: (List<String>, List<String>) -> Unit = { _, _ -> },
    onBuildExportText: () -> String,
    onShareAsTxt: () -> Unit,
    allDocuments: List<DocumentWithPages> = emptyList(),
    onGenerateQuizForDocument: (DocumentWithPages, Int, String) -> Unit = { _, _, _ -> },
    onGenerateQuizFromText: (String, String, Int, String) -> Unit = { _, _, _, _ -> },
    quizHistory: List<QuizAttemptRecord> = emptyList(),
    personalStudyPlan: String = "",
    isGeneratingStudyPlan: Boolean = false,
    onSaveQuizAttempt: (String, List<StudyQuizQuestion>, Map<Int, Int>, Int, String) -> Unit = { _, _, _, _, _ -> },
    onDeleteQuizHistoryItem: (String) -> Unit = {},
    onOpenQuizHistoryItem: (QuizAttemptRecord) -> Unit = {},
    onShareQuizPdf: (Map<Int, Int>) -> Unit = {},
    onGenerateStudyPlan: (List<String>) -> Unit = {}
) {
    BackHandler { onBack() }

    val context = LocalContext.current
    val clipboard = LocalClipboard.current
    val clipboardScope = rememberCoroutineScope()

    var activeTab by remember(state.pack, state.preferQuizTab) {
        mutableIntStateOf(if (state.preferQuizTab) 1 else 0)
    } // 0 = Flashcards, 1 = Quiz
    var showDocPickerSheet by remember { mutableStateOf(false) }
    var showNoteTextDialog by remember { mutableStateOf(false) }
    var showHistorySheet by remember { mutableStateOf(false) }
    var selectedQuizCount by remember { mutableIntStateOf(8) }
    var selectedDifficulty by remember { mutableStateOf("Orta") }
    var pastedTitle by remember { mutableStateOf("") }
    var pastedText by remember { mutableStateOf("") }
    var examMinutes by remember { mutableIntStateOf(5) }
    var isExamModeActive by remember(state.pack) { mutableStateOf(false) }
    var remainingSeconds by remember(state.pack) { mutableIntStateOf(5 * 60) }
    var elapsedExamSeconds by remember(state.pack) { mutableIntStateOf(0) }
    var examSavedForPack by remember(state.pack) { mutableStateOf(false) }
    var cardIndex by remember(state.pack) { mutableIntStateOf(0) }
    var cardFilterMode by remember(state.pack) { mutableStateOf(StudyCardFilterMode.ALL) }
    var isDeckShuffled by remember(state.pack) { mutableStateOf(false) }
    var deckShuffleSeed by remember(state.pack) { mutableIntStateOf(1) }
    var showSessionSummary by remember(state.pack) { mutableStateOf(false) }
    var showResetMasteryDialog by remember { mutableStateOf(false) }
    var isFlipped by remember(state.pack, cardIndex) { mutableStateOf(false) }
    val selectedAnswers = remember(state.pack) { mutableStateMapOf<Int, Int>() }
    val cardMastery = remember(state.pack) { mutableStateMapOf<Int, Boolean>() } // true = Bildim, false = Zorlandım
    val targetedAnswers = remember(state.targetedPack) { mutableStateMapOf<Int, Int>() }
    var targetedCardIdx by remember(state.targetedPack) { mutableIntStateOf(0) }
    var targetedFlipped by remember(state.targetedPack, targetedCardIdx) { mutableStateOf(false) }

    val galleryPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri -> if (uri != null) onPickImageUri(uri) }

    val pack = state.pack

    LaunchedEffect(isExamModeActive, pack) {
        if (!isExamModeActive || pack == null) return@LaunchedEffect
        while (isExamModeActive && remainingSeconds > 0) {
            delay(1000L)
            remainingSeconds -= 1
            elapsedExamSeconds += 1
        }
        if (remainingSeconds <= 0 && isExamModeActive) {
            isExamModeActive = false
            if (!examSavedForPack && pack.quizQuestions.isNotEmpty()) {
                examSavedForPack = true
                onSaveQuizAttempt(
                    pack.title,
                    pack.quizQuestions,
                    selectedAnswers.toMap(),
                    elapsedExamSeconds,
                    selectedDifficulty
                )
            }
            Toast.makeText(context, "Süre doldu! Quiz sonucunuz kaydedildi.", Toast.LENGTH_SHORT).show()
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                ),
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("study_back_button")
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Geri")
                    }
                },
                title = {
                    Column {
                        Text(
                            text = "Çalışma Kartları & Test",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Ders ve kitap notlarından otomatik alıştırma",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                actions = {
                    if (quizHistory.isNotEmpty()) {
                        IconButton(
                            onClick = { showHistorySheet = true },
                            modifier = Modifier.testTag("study_history_button")
                        ) {
                            Icon(Icons.Rounded.History, contentDescription = "Quiz geçmişi")
                        }
                    }
                    if (pack != null) {
                        if (pack.quizQuestions.isNotEmpty()) {
                            IconButton(
                                onClick = { onShareQuizPdf(selectedAnswers.toMap()) },
                                modifier = Modifier.testTag("study_export_quiz_pdf_button")
                            ) {
                                Icon(Icons.Rounded.PictureAsPdf, contentDescription = "Cevap anahtarlı PDF", tint = MaterialTheme.colorScheme.primary)
                            }
                        }
                        IconButton(
                            onClick = {
                                val text = onBuildExportText()
                                if (text.isNotBlank()) {
                                    clipboardScope.launch {
                                        safeCopyPlainText(context, clipboard, "Çalışma seti", text, "Çalışma Kartı Kopyalama")
                                    }
                                    Toast.makeText(context, "Çalışma seti kopyalandı", Toast.LENGTH_SHORT).show()
                                }
                            },
                            modifier = Modifier.testTag("study_copy_button")
                        ) {
                            Icon(Icons.Rounded.ContentCopy, contentDescription = "Kopyala")
                        }
                        IconButton(
                            onClick = onShareAsTxt,
                            modifier = Modifier.testTag("study_share_button")
                        ) {
                            Icon(Icons.Rounded.Share, contentDescription = "Paylaş")
                        }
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
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (pack == null && !state.isLoading) {
                item {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(58.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(MaterialTheme.colorScheme.primaryContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.School,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.size(30.dp)
                                )
                            }
                            Text(
                                text = "Notlardan Soru & Kart Üret",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = "Taranan belgelerinizden, yapıştırdığınız ders notlarından veya galeri görselinden çoktan seçmeli quiz ve çevrilebilir çalışma kartları üretin.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "Soru Sayısı & Zorluk",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    listOf(5, 8, 12).forEach { count ->
                                        FilterChip(
                                            selected = selectedQuizCount == count,
                                            onClick = { selectedQuizCount = count },
                                            label = { Text("$count soru") },
                                            modifier = Modifier.testTag("study_quiz_count_$count")
                                        )
                                    }
                                    listOf("Kolay", "Orta", "Zor").forEach { diff ->
                                        FilterChip(
                                            selected = selectedDifficulty == diff,
                                            onClick = { selectedDifficulty = diff },
                                            label = { Text(diff) },
                                            modifier = Modifier.testTag("study_quiz_diff_$diff")
                                        )
                                    }
                                }
                            }
                            if (allDocuments.isNotEmpty()) {
                                Button(
                                    onClick = { showDocPickerSheet = true },
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(50.dp)
                                        .testTag("study_pick_document_button")
                                ) {
                                    Icon(Icons.Rounded.Description, contentDescription = null)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Taranan Belgeden Quiz Üret")
                                }
                            }
                            FilledTonalButton(
                                onClick = { showNoteTextDialog = true },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("study_paste_note_button")
                            ) {
                                Icon(Icons.Rounded.EditNote, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Not Metni Yapıştır & Quiz Üret")
                            }
                            OutlinedButton(
                                onClick = {
                                    safeLaunchActivityResult(
                                        context = context,
                                        launcher = galleryPicker,
                                        input = PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                                        source = "Çalışma Kartı Görsel Seçimi",
                                        fallbackMessage = "Fotoğraf seçici açılamadı."
                                    )
                                },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("study_pick_gallery_button")
                            ) {
                                Icon(Icons.Rounded.PhotoLibrary, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Galeriden Ders Notu Seç")
                            }
                        }
                    }
                }
            }

            if (state.isLoading) {
                item {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(28.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            CircularProgressIndicator()
                            Text(
                                text = "Çalışma kartları ve test soruları hazırlanıyor…",
                                style = MaterialTheme.typography.titleSmall,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = "Bu işlem birkaç saniye sürebilir",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            state.errorMessage?.let { err ->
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
                                    Icons.Rounded.ErrorOutline,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onErrorContainer
                                )
                                Text(
                                    text = err,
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
                                    onClick = onRegenerate,
                                    enabled = !state.isLoading,
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("study_retry_button")
                                ) {
                                    Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Tekrar Dene")
                                }
                            }
                        }
                    }
                }
            }

            if (pack != null && !state.isLoading) {
                item {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.AutoAwesome,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    text = pack.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            if (pack.overview.isNotBlank()) {
                                Text(
                                    text = pack.overview,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }

                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = activeTab == 0,
                            onClick = { activeTab = 0 },
                            leadingIcon = {
                                Icon(Icons.Rounded.Flip, contentDescription = null, modifier = Modifier.size(18.dp))
                            },
                            label = { Text("Kartlar (${pack.flashcards.size})") },
                            modifier = Modifier.testTag("study_tab_flashcards")
                        )
                        FilterChip(
                            selected = activeTab == 1,
                            onClick = { activeTab = 1 },
                            leadingIcon = {
                                Icon(Icons.Rounded.Quiz, contentDescription = null, modifier = Modifier.size(18.dp))
                            },
                            label = { Text("Test (${pack.quizQuestions.size})") },
                            modifier = Modifier.testTag("study_tab_quiz")
                        )
                        Spacer(modifier = Modifier.weight(1f))
                        IconButton(
                            onClick = onRegenerate,
                            modifier = Modifier.testTag("study_regenerate_button")
                        ) {
                            Icon(Icons.Rounded.Refresh, contentDescription = "Yeniden oluştur")
                        }
                    }
                }

                if (activeTab == 0 && pack.flashcards.isNotEmpty()) {
                    val masteryStats = computeFlashcardProgressStats(pack.flashcards.size, cardMastery)
                    val sessionSummary = computeFlashcardSessionSummary(pack.flashcards.size, cardMastery)
                    val filteredCardIndices = buildFlashcardDeckOrder(
                        totalCount = pack.flashcards.size,
                        masteryMap = cardMastery,
                        mode = cardFilterMode,
                        isShuffled = isDeckShuffled,
                        shuffleSeed = deckShuffleSeed
                    )
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                StudyCardFilterMode.entries.forEach { mode ->
                                    val modeCount = when (mode) {
                                        StudyCardFilterMode.ALL -> masteryStats.totalCount
                                        StudyCardFilterMode.UNMASTERED -> masteryStats.unmasteredCount
                                        StudyCardFilterMode.HARD_ONLY -> masteryStats.hardCount
                                    }
                                    FilterChip(
                                        selected = cardFilterMode == mode,
                                        onClick = {
                                            cardFilterMode = mode
                                            showSessionSummary = false
                                            val nextIndices = buildFlashcardDeckOrder(
                                                totalCount = pack.flashcards.size,
                                                masteryMap = cardMastery,
                                                mode = mode,
                                                isShuffled = isDeckShuffled,
                                                shuffleSeed = deckShuffleSeed
                                            )
                                            if (nextIndices.isNotEmpty() && cardIndex !in nextIndices) {
                                                cardIndex = nextIndices.first()
                                                isFlipped = false
                                            }
                                        },
                                        label = { Text("${mode.label} ($modeCount)") },
                                        modifier = Modifier.testTag("study_card_filter_${mode.name.lowercase()}")
                                    )
                                }
                            }

                            StudyFlashcardsActionControlsRow(
                                isShuffled = isDeckShuffled,
                                hasMasteryProgress = cardMastery.isNotEmpty(),
                                onToggleShuffle = {
                                    if (!isDeckShuffled) {
                                        isDeckShuffled = true
                                        deckShuffleSeed += 1
                                    } else {
                                        isDeckShuffled = false
                                    }
                                    val nextOrder = buildFlashcardDeckOrder(
                                        totalCount = pack.flashcards.size,
                                        masteryMap = cardMastery,
                                        mode = cardFilterMode,
                                        isShuffled = isDeckShuffled,
                                        shuffleSeed = deckShuffleSeed
                                    )
                                    if (nextOrder.isNotEmpty()) {
                                        cardIndex = nextOrder.first()
                                        isFlipped = false
                                    }
                                    showSessionSummary = false
                                },
                                onRequestResetProgress = { showResetMasteryDialog = true }
                            )

                            if (showSessionSummary || (sessionSummary.isComplete && cardFilterMode == StudyCardFilterMode.ALL && filteredCardIndices.isNotEmpty() && filteredCardIndices.last() == cardIndex && isFlipped)) {
                                StudyFlashcardSessionSummaryCard(
                                    summary = sessionSummary,
                                    onRetryHardCards = {
                                        showSessionSummary = false
                                        cardFilterMode = StudyCardFilterMode.HARD_ONLY
                                        val hardOrder = buildFlashcardDeckOrder(
                                            totalCount = pack.flashcards.size,
                                            masteryMap = cardMastery,
                                            mode = StudyCardFilterMode.HARD_ONLY,
                                            isShuffled = isDeckShuffled,
                                            shuffleSeed = deckShuffleSeed
                                        )
                                        if (hardOrder.isNotEmpty()) {
                                            cardIndex = hardOrder.first()
                                            isFlipped = false
                                        }
                                    },
                                    onRestartDeck = {
                                        showSessionSummary = false
                                        cardFilterMode = StudyCardFilterMode.ALL
                                        val restartOrder = buildFlashcardDeckOrder(
                                            totalCount = pack.flashcards.size,
                                            masteryMap = cardMastery,
                                            mode = StudyCardFilterMode.ALL,
                                            isShuffled = isDeckShuffled,
                                            shuffleSeed = deckShuffleSeed
                                        )
                                        if (restartOrder.isNotEmpty()) {
                                            cardIndex = restartOrder.first()
                                            isFlipped = false
                                        }
                                    }
                                )
                            }

                            if (filteredCardIndices.isEmpty()) {
                                Surface(
                                    shape = RoundedCornerShape(18.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(22.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Text(
                                            text = if (cardFilterMode == StudyCardFilterMode.UNMASTERED) {
                                                "Harika! Tüm kartları bildiniz."
                                            } else {
                                                "Zorlanılan kart bulunmuyor."
                                            },
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            textAlign = TextAlign.Center
                                        )
                                        OutlinedButton(
                                            onClick = { cardFilterMode = StudyCardFilterMode.ALL },
                                            modifier = Modifier
                                                .height(48.dp)
                                                .testTag("study_reset_card_filter_button")
                                        ) {
                                            Text("Tüm Kartları Göster")
                                        }
                                    }
                                }
                            } else {
                                val actualIdx = if (cardIndex in filteredCardIndices) cardIndex else filteredCardIndices.first()
                                val posInFiltered = filteredCardIndices.indexOf(actualIdx).coerceAtLeast(0)
                                val card = pack.flashcards[actualIdx]
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = if (cardFilterMode == StudyCardFilterMode.ALL) {
                                            "Kart ${actualIdx + 1} / ${pack.flashcards.size}"
                                        } else {
                                            "Kart ${posInFiltered + 1} / ${filteredCardIndices.size} (#${actualIdx + 1})"
                                        },
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold
                                    )
                                    if (card.topic.isNotBlank()) {
                                        Surface(
                                            shape = RoundedCornerShape(999.dp),
                                            color = MaterialTheme.colorScheme.primaryContainer
                                        ) {
                                            Text(
                                                text = card.topic,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                            )
                                        }
                                    }
                                }
                                LinearProgressIndicator(
                                    progress = { (posInFiltered + 1).toFloat() / filteredCardIndices.size.toFloat() },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
                                        .clip(RoundedCornerShape(3.dp))
                                )

                                Surface(
                                    onClick = { isFlipped = !isFlipped },
                                    shape = RoundedCornerShape(22.dp),
                                    color = if (isFlipped) MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.55f) else MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(
                                        width = 1.5.dp,
                                        color = if (isFlipped) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.outlineVariant
                                    ),
                                    shadowElevation = 2.dp,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 210.dp)
                                        .testTag("study_flashcard_surface")
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(24.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.Center
                                    ) {
                                        Text(
                                            text = if (isFlipped) "CEVAP" else "SORU / KAVRAM",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isFlipped) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.primary
                                        )
                                        Spacer(modifier = Modifier.height(14.dp))
                                        Text(
                                            text = if (isFlipped) card.back else card.front,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = if (isFlipped) FontWeight.Normal else FontWeight.SemiBold,
                                            textAlign = TextAlign.Center,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Spacer(modifier = Modifier.height(18.dp))
                                        Text(
                                            text = if (isFlipped) "Soruya dönmek için dokun" else "Cevabı görmek için dokun",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }

                                // Mastery tracking buttons (Zorlandım / Bildim)
                                val currentMastery = cardMastery[actualIdx]
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    FilterChip(
                                        selected = currentMastery == false,
                                        onClick = { cardMastery[actualIdx] = false },
                                        leadingIcon = {
                                            Icon(
                                                imageVector = Icons.Rounded.ThumbDown,
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        },
                                        label = { Text("Zorlandım") },
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("study_mark_hard_button")
                                    )
                                    FilterChip(
                                        selected = currentMastery == true,
                                        onClick = {
                                            cardMastery[actualIdx] = true
                                            if (cardFilterMode != StudyCardFilterMode.ALL) {
                                                val remaining = filterFlashcardIndices(pack.flashcards.size, cardMastery, cardFilterMode)
                                                if (remaining.isNotEmpty() && actualIdx !in remaining) {
                                                    cardIndex = remaining.firstOrNull { it > actualIdx } ?: remaining.first()
                                                    isFlipped = false
                                                }
                                            }
                                        },
                                        leadingIcon = {
                                            Icon(
                                                imageVector = Icons.Rounded.ThumbUp,
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        },
                                        label = { Text("Bildim") },
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("study_mark_known_button")
                                    )
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    OutlinedButton(
                                        onClick = {
                                            if (posInFiltered > 0) {
                                                cardIndex = filteredCardIndices[posInFiltered - 1]
                                                isFlipped = false
                                            }
                                        },
                                        enabled = posInFiltered > 0,
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .testTag("study_prev_card_button")
                                    ) {
                                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = null)
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Önceki")
                                    }
                                    Button(
                                        onClick = {
                                            if (posInFiltered < filteredCardIndices.lastIndex) {
                                                cardIndex = filteredCardIndices[posInFiltered + 1]
                                                isFlipped = false
                                            } else {
                                                showSessionSummary = true
                                                cardIndex = filteredCardIndices.first()
                                                isFlipped = false
                                            }
                                        },
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .testTag("study_next_card_button")
                                    ) {
                                        Text(if (posInFiltered < filteredCardIndices.lastIndex) "Sonraki" else "Oturumu Özetle")
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null)
                                    }
                                }
                            }
                        }
                    }
                } else if (activeTab == 1) {
                    val answeredCount = selectedAnswers.size
                    val correctCount = selectedAnswers.entries.count { (qIdx, ans) ->
                        pack.quizQuestions.getOrNull(qIdx)?.correctIndex == ans
                    }
                    item {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (isExamModeActive) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f) else MaterialTheme.colorScheme.surfaceContainer,
                            border = BorderStroke(1.dp, if (isExamModeActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Skor: $correctCount / ${pack.quizQuestions.size} doğru",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    val mm = remainingSeconds / 60
                                    val ss = remainingSeconds % 60
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            Icons.Rounded.Timer,
                                            contentDescription = null,
                                            tint = if (isExamModeActive && remainingSeconds <= 30) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(
                                            text = String.format(Locale.US, "%02d:%02d", mm, ss),
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isExamModeActive && remainingSeconds <= 30) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    if (!isExamModeActive) {
                                        listOf(5, 10, 15).forEach { mins ->
                                            FilterChip(
                                                selected = examMinutes == mins,
                                                onClick = {
                                                    examMinutes = mins
                                                    remainingSeconds = mins * 60
                                                },
                                                label = { Text("$mins dk") }
                                            )
                                        }
                                    }
                                    FilledTonalButton(
                                        onClick = {
                                            if (isExamModeActive) {
                                                isExamModeActive = false
                                                if (!examSavedForPack && pack.quizQuestions.isNotEmpty()) {
                                                    examSavedForPack = true
                                                    onSaveQuizAttempt(
                                                        pack.title,
                                                        pack.quizQuestions,
                                                        selectedAnswers.toMap(),
                                                        elapsedExamSeconds,
                                                        selectedDifficulty
                                                    )
                                                }
                                            } else {
                                                remainingSeconds = examMinutes * 60
                                                elapsedExamSeconds = 0
                                                examSavedForPack = false
                                                isExamModeActive = true
                                            }
                                        },
                                        modifier = Modifier.testTag("study_exam_timer_toggle")
                                    ) {
                                        Icon(
                                            imageVector = if (isExamModeActive) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(if (isExamModeActive) "Bitir & Kaydet" else "Sınav Modu")
                                    }
                                    OutlinedButton(
                                        onClick = { onShareQuizPdf(selectedAnswers.toMap()) },
                                        modifier = Modifier.testTag("study_quiz_pdf_button")
                                    ) {
                                        Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Cevap Anahtarlı PDF")
                                    }
                                }
                                Text(
                                    text = "$answeredCount / ${pack.quizQuestions.size} soru yanıtlandı",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                    itemsIndexed(pack.quizQuestions) { qIdx, q ->
                        QuizQuestionCard(
                            index = qIdx,
                            question = q,
                            selectedOption = selectedAnswers[qIdx],
                            onSelectOption = { opt ->
                                if (qIdx !in selectedAnswers) {
                                    selectedAnswers[qIdx] = opt
                                    if (selectedAnswers.size == pack.quizQuestions.size && !examSavedForPack) {
                                        isExamModeActive = false
                                        examSavedForPack = true
                                        onSaveQuizAttempt(
                                            pack.title,
                                            pack.quizQuestions,
                                            selectedAnswers.toMap(),
                                            elapsedExamSeconds,
                                            selectedDifficulty
                                        )
                                    }
                                }
                            }
                        )
                    }
                }

                // Targeted Weak-Topics AI Reinforcement Card
                val hardTopics = cardMastery.entries
                    .filter { !it.value }
                    .mapNotNull { (idx, _) ->
                        pack.flashcards.getOrNull(idx)?.let { c ->
                            if (c.topic.isNotBlank()) "${c.topic}: ${c.front}" else c.front
                        }
                    }
                val missedQuestions = selectedAnswers.entries
                    .filter { (qIdx, ans) -> pack.quizQuestions.getOrNull(qIdx)?.correctIndex != ans }
                    .mapNotNull { (qIdx, _) -> pack.quizQuestions.getOrNull(qIdx)?.question }
                val weakCount = hardTopics.size + missedQuestions.size

                item {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f)),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Psychology,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Zorlanılan Konulardan Pekiştirme",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = if (weakCount > 0) {
                                            "${hardTopics.size} zor kart • ${missedQuestions.size} yanlış soru tespit edildi"
                                        } else {
                                            "Kartta \"Zorlandım\" işaretleyin veya testi çözün; YZ size özel soru ve açıklama üretsin"
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            Button(
                                onClick = {
                                    val fallbackTopics = if (hardTopics.isEmpty() && missedQuestions.isEmpty()) {
                                        pack.flashcards.take(3).map { it.topic.ifBlank { it.front } }
                                    } else {
                                        hardTopics
                                    }
                                    onGenerateTargeted(fallbackTopics, missedQuestions)
                                },
                                enabled = !state.isGeneratingTargeted,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("study_generate_targeted_button")
                            ) {
                                if (state.isGeneratingTargeted) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        strokeWidth = 2.dp,
                                        color = MaterialTheme.colorScheme.onPrimary
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Pekiştirme Hazırlanıyor…")
                                } else {
                                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        if (weakCount > 0) "Yeni Soru & Açıklama Üret ($weakCount)"
                                        else "Derinleştirici Yeni Soru Üret"
                                    )
                                }
                            }

                            if (missedQuestions.isNotEmpty()) {
                                OutlinedButton(
                                    onClick = { onGenerateStudyPlan(missedQuestions) },
                                    enabled = !isGeneratingStudyPlan,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("study_generate_plan_button")
                                ) {
                                    if (isGeneratingStudyPlan) {
                                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text("Çalışma Planı Hazırlanıyor…")
                                    } else {
                                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text("Yanlışlardan Kişisel Çalışma Planı Üret")
                                    }
                                }
                            }

                            if (personalStudyPlan.isNotBlank()) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = "Kişisel Çalışma Planınız (YZ)",
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Text(
                                            text = personalStudyPlan,
                                            style = MaterialTheme.typography.bodySmall
                                        )
                                    }
                                }
                            }

                            state.targetedError?.let { tErr ->
                                Text(
                                    text = tErr,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.error
                                )
                            }

                            state.targetedPack?.let { tPack ->
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                Text(
                                    text = tPack.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                if (tPack.overview.isNotBlank()) {
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = MaterialTheme.colorScheme.surface,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Text(
                                                text = "Sade Konu Açıklaması",
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                            Text(
                                                text = tPack.overview,
                                                style = MaterialTheme.typography.bodySmall
                                            )
                                        }
                                    }
                                }

                                if (tPack.flashcards.isNotEmpty()) {
                                    val tSafeIdx = targetedCardIdx.coerceIn(0, tPack.flashcards.lastIndex)
                                    val tCard = tPack.flashcards[tSafeIdx]
                                    Surface(
                                        onClick = { targetedFlipped = !targetedFlipped },
                                        shape = RoundedCornerShape(14.dp),
                                        color = if (targetedFlipped) MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.55f) else MaterialTheme.colorScheme.surface,
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("study_targeted_card_surface")
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(14.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally
                                        ) {
                                            Text(
                                                text = "Pekiştirme Kartı ${tSafeIdx + 1}/${tPack.flashcards.size} • ${if (targetedFlipped) "CEVAP" else "İPUCU"}",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                            Text(
                                                text = if (targetedFlipped) tCard.back else tCard.front,
                                                style = MaterialTheme.typography.bodyMedium,
                                                textAlign = TextAlign.Center
                                            )
                                        }
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        OutlinedButton(
                                            onClick = {
                                                if (tSafeIdx > 0) {
                                                    targetedCardIdx = tSafeIdx - 1
                                                    targetedFlipped = false
                                                }
                                            },
                                            enabled = tSafeIdx > 0,
                                            modifier = Modifier.weight(1f).height(48.dp)
                                        ) { Text("Önceki") }
                                        OutlinedButton(
                                            onClick = {
                                                targetedCardIdx = if (tSafeIdx < tPack.flashcards.lastIndex) tSafeIdx + 1 else 0
                                                targetedFlipped = false
                                            },
                                            modifier = Modifier.weight(1f).height(48.dp)
                                        ) { Text(if (tSafeIdx < tPack.flashcards.lastIndex) "Sonraki" else "Başa Dön") }
                                    }
                                }

                                tPack.quizQuestions.forEachIndexed { tqIdx, tq ->
                                    QuizQuestionCard(
                                        index = tqIdx,
                                        question = tq,
                                        selectedOption = targetedAnswers[tqIdx],
                                        onSelectOption = { opt ->
                                            if (tqIdx !in targetedAnswers) {
                                                targetedAnswers[tqIdx] = opt
                                            }
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showDocPickerSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showDocPickerSheet = false },
            sheetState = sheetState
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Belgeden Quiz Üret ($selectedQuizCount soru • $selectedDifficulty)",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Aşağıdaki belgelerden birini seçin:",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                LazyColumn(
                    modifier = Modifier.heightIn(max = 360.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(allDocuments, key = { it.document.id }) { docWithPages ->
                        val hasOcr = docWithPages.document.extractedText.isNotBlank()
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    showDocPickerSheet = false
                                    onGenerateQuizForDocument(
                                        docWithPages,
                                        selectedQuizCount,
                                        selectedDifficulty
                                    )
                                }
                                .testTag("study_doc_option_${docWithPages.document.id}")
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.Description,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = docWithPages.document.title.ifBlank { "Belge" },
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${docWithPages.pages.size} sayfa • ${if (hasOcr) "OCR metni hazır" else "Görselden analiz edilecek"}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showNoteTextDialog) {
        AlertDialog(
            onDismissRequest = { showNoteTextDialog = false },
            title = { Text("Notlardan Çoktan Seçmeli Quiz") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = pastedTitle,
                        onValueChange = { pastedTitle = it },
                        label = { Text("Konu Başlığı (isteğe bağlı)") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("study_note_title_input")
                    )
                    OutlinedTextField(
                        value = pastedText,
                        onValueChange = { pastedText = it },
                        label = { Text("Ders veya toplantı notunuzu yapıştırın") },
                        minLines = 5,
                        maxLines = 8,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("study_note_text_input")
                    )
                    Text(
                        text = "$selectedQuizCount soru • Zorluk: $selectedDifficulty",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showNoteTextDialog = false
                        onGenerateQuizFromText(
                            pastedTitle,
                            pastedText,
                            selectedQuizCount,
                            selectedDifficulty
                        )
                    },
                    enabled = pastedText.trim().length >= 20,
                    modifier = Modifier.testTag("study_note_generate_confirm")
                ) {
                    Text("Quiz Üret")
                }
            },
            dismissButton = {
                TextButton(onClick = { showNoteTextDialog = false }) {
                    Text("Vazgeç")
                }
            }
        )
    }

    if (showResetMasteryDialog) {
        AlertDialog(
            onDismissRequest = { showResetMasteryDialog = false },
            title = { Text("İlerlemeyi Sıfırla") },
            text = {
                Text("Bu destedeki tüm \"Bildim\" ve \"Zorlandım\" işaretleri temizlenecek ve ilk karta dönülecek. Devam edilsin mi?")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        cardMastery.clear()
                        cardFilterMode = StudyCardFilterMode.ALL
                        cardIndex = 0
                        isFlipped = false
                        showSessionSummary = false
                        showResetMasteryDialog = false
                        Toast.makeText(context, "Kart ilerlemesi sıfırlandı.", Toast.LENGTH_SHORT).show()
                    },
                    modifier = Modifier.testTag("study_reset_progress_confirm_button")
                ) {
                    Text("Sıfırla", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showResetMasteryDialog = false },
                    modifier = Modifier.testTag("study_reset_progress_cancel_button")
                ) {
                    Text("Vazgeç")
                }
            }
        )
    }

    if (showHistorySheet) {
        val histSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        val fmt = remember { SimpleDateFormat("d MMM yyyy, HH:mm", Locale.forLanguageTag("tr-TR")) }
        ModalBottomSheet(
            onDismissRequest = { showHistorySheet = false },
            sheetState = histSheetState
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Quiz Geçmişi & Başarı Takibi (${quizHistory.size})",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                LazyColumn(
                    modifier = Modifier.heightIn(max = 380.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(quizHistory, key = { it.id }) { rec ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    showHistorySheet = false
                                    onOpenQuizHistoryItem(rec)
                                }
                                .testTag("quiz_history_item_${rec.id}")
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = rec.title,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${fmt.format(Date(rec.createdAt))} • ${rec.difficultyLabel}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    IconButton(onClick = { onDeleteQuizHistoryItem(rec.id) }) {
                                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Sil", tint = MaterialTheme.colorScheme.error)
                                    }
                                }
                                LinearProgressIndicator(
                                    progress = { rec.scorePercent / 100f },
                                    color = if (rec.scorePercent >= 70) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
                                        .clip(RoundedCornerShape(3.dp))
                                )
                                Text(
                                    text = "${rec.correctCount}/${rec.totalQuestions} doğru (%${rec.scorePercent})",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun QuizQuestionCard(
    index: Int,
    question: StudyQuizQuestion,
    selectedOption: Int?,
    onSelectOption: (Int) -> Unit
) {
    val answered = selectedOption != null
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "${index + 1}. ${question.question}",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
            question.options.forEachIndexed { optIdx, optText ->
                val isSelected = selectedOption == optIdx
                val isCorrect = optIdx == question.correctIndex
                val bgColor = when {
                    !answered -> MaterialTheme.colorScheme.surfaceContainer
                    isCorrect -> MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.65f)
                    isSelected -> MaterialTheme.colorScheme.errorContainer
                    else -> MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.5f)
                }
                val borderColor = when {
                    !answered -> Color.Transparent
                    isCorrect -> MaterialTheme.colorScheme.tertiary
                    isSelected -> MaterialTheme.colorScheme.error
                    else -> Color.Transparent
                }
                Surface(
                    onClick = { onSelectOption(optIdx) },
                    shape = RoundedCornerShape(10.dp),
                    color = bgColor,
                    border = BorderStroke(if (borderColor == Color.Transparent) 0.dp else 1.2.dp, borderColor),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val letter = ('A' + optIdx).toString()
                        Text(
                            text = "$letter)",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = if (answered && isCorrect) MaterialTheme.colorScheme.onTertiaryContainer else MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = optText,
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.weight(1f)
                        )
                        if (answered && isCorrect) {
                            Icon(
                                Icons.Rounded.CheckCircle,
                                contentDescription = "Doğru cevap",
                                tint = MaterialTheme.colorScheme.tertiary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
            if (answered && question.explanation.isNotBlank()) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Text(
                    text = "Açıklama: ${question.explanation}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
