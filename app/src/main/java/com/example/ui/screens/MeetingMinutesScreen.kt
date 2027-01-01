package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.PlaylistAddCheck
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material.icons.rounded.EventAvailable
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Handshake
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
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
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import coil.compose.AsyncImage
import com.example.core.safeCopyPlainText
import com.example.core.safeLaunchActivityResult
import com.example.core.safeSharePlainText
import com.example.data.DocumentWithPages
import com.example.scanner.AiMeetingMinutesResult
import com.example.scanner.CalendarEventHelper
import com.example.scanner.MeetingActionItem
import com.example.ui.components.EditMeetingActionItemDialog
import com.example.ui.components.EditMeetingDecisionDialog
import com.example.ui.components.EditMeetingHeaderDialog
import com.example.ui.components.MeetingAudioPlayerCard
import com.example.ui.components.RenameMeetingSpeakerDialog
import com.example.ui.components.addMeetingDecision
import com.example.ui.components.extractDistinctMeetingOwners
import com.example.ui.components.filterMeetingActionIndices
import com.example.ui.components.formatMeetingMinutesAsMarkdown
import com.example.ui.components.formatMeetingQuickShareSummary
import com.example.ui.components.formatPendingMeetingActionsForCopy
import com.example.ui.components.normalizeTurkishSearch
import com.example.ui.components.parseTimestampToMillis
import com.example.ui.components.remapCompletedIndicesAfterRemoval
import com.example.ui.components.removeMeetingDecision
import com.example.ui.components.renameMeetingSpeaker
import com.example.ui.components.updateMeetingDecision
import com.example.viewmodel.MeetingMinutesUiState
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.io.File
import java.util.Locale

@Composable
private fun rememberMeetingSpeakerPalette(): List<Color> {
    val primary = MaterialTheme.colorScheme.primary
    val tertiary = MaterialTheme.colorScheme.tertiary
    val secondary = MaterialTheme.colorScheme.secondary
    val error = MaterialTheme.colorScheme.error
    val onPrimaryContainer = MaterialTheme.colorScheme.onPrimaryContainer
    val onSecondaryContainer = MaterialTheme.colorScheme.onSecondaryContainer
    return remember(primary, tertiary, secondary, error, onPrimaryContainer, onSecondaryContainer) {
        listOf(primary, tertiary, secondary, error, onPrimaryContainer, onSecondaryContainer)
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun MeetingMinutesScreen(
    state: MeetingMinutesUiState,
    onBack: () -> Unit,
    onSelectGalleryImage: (Uri) -> Unit,
    onExtraTextChange: (String) -> Unit,
    onGenerate: () -> Unit,
    onAddActionsToChecklist: () -> Unit,
    onBuildExportText: () -> String,
    onShareTxt: () -> Unit,
    onSelectAudioUri: (Uri) -> Unit = {},
    onStartRecording: () -> Unit = {},
    onStopRecordingAndAnalyze: () -> Unit = {},
    onSharePdf: () -> Unit = {},
    onSavePdfToUri: (Uri) -> Unit = {},
    onAddMeetingItemToCalendar: (String, String, String) -> Unit = { _, _, _ -> },
    onExportAllToCalendarIcs: () -> Unit = {},
    onToggleActionCompleted: (Int) -> Unit = {},
    onClearAudio: () -> Unit = {},
    onClearImage: () -> Unit = {},
    onUpdateResult: (AiMeetingMinutesResult, Set<Int>?) -> Unit = { _, _ -> },
    allDocuments: List<DocumentWithPages> = emptyList(),
    onLinkDocument: (Long?) -> Unit = {},
    onOpenLinkedDocument: (Long) -> Unit = {},
    onCreateReminder: (() -> Unit)? = null
) {
    BackHandler { onBack() }

    val context = LocalContext.current
    val clipboard = LocalClipboard.current
    val scope = rememberCoroutineScope()
    var seekRequest by remember { mutableStateOf<Pair<Long, Int>?>(null) }
    var actionFilter by remember { mutableIntStateOf(0) } // 0: Tümü, 1: Bekleyen, 2: Tamamlanan
    var selectedOwnerFilter by remember(state.result) { mutableStateOf<String?>(null) }
    var elapsedSeconds by remember { mutableIntStateOf(0) }
    var showEditHeaderDialog by remember { mutableStateOf(false) }
    var editingDecisionIndex by remember { mutableStateOf<Int?>(null) } // -1 = new
    var editingActionIndex by remember { mutableStateOf<Int?>(null) } // -1 = new
    var renamingSpeakerName by remember { mutableStateOf<String?>(null) }
    var showLinkDocDialog by remember { mutableStateOf(false) }
    LaunchedEffect(state.isRecordingAudio, state.recordingStartedAtMs) {
        if (!state.isRecordingAudio || state.recordingStartedAtMs <= 0L) {
            elapsedSeconds = 0
        } else {
            while (true) {
                elapsedSeconds = ((System.currentTimeMillis() - state.recordingStartedAtMs) / 1000L)
                    .toInt()
                    .coerceAtLeast(0)
                delay(500L)
            }
        }
    }

    val galleryPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) onSelectGalleryImage(uri)
    }

    val audioPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) onSelectAudioUri(uri)
    }

    val micPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            onStartRecording()
        } else {
            Toast.makeText(context, "Ses kaydı için mikrofon izni gereklidir.", Toast.LENGTH_SHORT).show()
        }
    }

    val savePdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri ->
        if (uri != null) onSavePdfToUri(uri)
    }

    val hasSource = !state.sourcePreviewPath.isNullOrBlank() ||
        state.extraText.isNotBlank() ||
        !state.audioFilePath.isNullOrBlank()
    val formattedAudioLabel = remember(state.audioDisplayName) {
        formatMeetingAudioDisplayName(state.audioDisplayName)
    }
    val accent = MaterialTheme.colorScheme.primary

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "Toplantı Özeti & Görevler",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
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
                    IconButton(onClick = onBack, modifier = Modifier.testTag("meeting_minutes_back_button")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Geri")
                    }
                },
                actions = {
                    val activeResult = state.result
                    if (activeResult != null) {
                        IconButton(
                            onClick = {
                                val md = formatMeetingMinutesAsMarkdown(
                                    result = activeResult,
                                    completedIndices = state.completedActionIndices
                                )
                                scope.launch {
                                    safeCopyPlainText(
                                        context = context,
                                        clipboard = clipboard,
                                        label = "Toplantı Özeti (Markdown)",
                                        text = md,
                                        source = "Toplantı Markdown Kopyala",
                                        onSuccess = {
                                            Toast.makeText(context, "Markdown formatında kopyalandı.", Toast.LENGTH_SHORT).show()
                                        }
                                    )
                                }
                            },
                            modifier = Modifier.testTag("meeting_minutes_copy_markdown_button")
                        ) {
                            Icon(Icons.Rounded.ContentCopy, contentDescription = "Markdown olarak kopyala")
                        }
                        IconButton(
                            onClick = { showEditHeaderDialog = true },
                            modifier = Modifier.testTag("meeting_minutes_edit_header_button")
                        ) {
                            Icon(Icons.Rounded.Edit, contentDescription = "Toplantı bilgilerini düzenle")
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface)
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
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 680.dp),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Source card (audio recording, audio file, image or note)
                item {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(
                            1.dp,
                            if (state.isRecordingAudio) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.outlineVariant
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                if (!state.sourcePreviewPath.isNullOrBlank()) {
                                    AsyncImage(
                                        model = File(state.sourcePreviewPath),
                                        contentDescription = state.documentTitle.ifBlank { "Toplantı notu" },
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .size(width = 56.dp, height = 72.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                                    )
                                } else {
                                    Box(
                                        modifier = Modifier
                                            .size(width = 56.dp, height = 64.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(
                                                if (state.isRecordingAudio) MaterialTheme.colorScheme.errorContainer
                                                else accent.copy(alpha = 0.14f)
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = when {
                                                state.isRecordingAudio -> Icons.Rounded.GraphicEq
                                                !state.audioFilePath.isNullOrBlank() -> Icons.Rounded.AudioFile
                                                else -> Icons.Rounded.Groups
                                            },
                                            contentDescription = null,
                                            tint = if (state.isRecordingAudio) MaterialTheme.colorScheme.error else accent,
                                            modifier = Modifier.size(28.dp)
                                        )
                                    }
                                }
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = when {
                                            state.isRecordingAudio -> String.format(
                                                Locale.US,
                                                "Kayıt alınıyor • %02d:%02d",
                                                elapsedSeconds / 60,
                                                elapsedSeconds % 60
                                            )
                                            !state.audioFilePath.isNullOrBlank() -> formattedAudioLabel
                                            !state.sourcePreviewPath.isNullOrBlank() -> state.documentTitle.ifBlank { "Seçilen Toplantı Notu" }
                                            else -> "Ses kaydedin, dosya veya görsel seçin"
                                        },
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = if (state.isRecordingAudio) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "Yapay zeka konuşmacıları ayırarak karar özeti ve yapılacak görevleri çıkarır.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                if (!state.sourcePreviewPath.isNullOrBlank() && state.audioFilePath.isNullOrBlank() && !state.isRecordingAudio) {
                                    IconButton(
                                        onClick = onClearImage,
                                        modifier = Modifier.testTag("meeting_minutes_clear_image_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Close,
                                            contentDescription = "Görseli kaldır",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }

                            if (!state.audioFilePath.isNullOrBlank() && !state.isRecordingAudio) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = accent.copy(alpha = 0.1f),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(start = 10.dp, end = 2.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.GraphicEq,
                                            contentDescription = null,
                                            tint = accent,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(
                                            text = "Ses kaynağı hazır",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = accent,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        IconButton(
                                            onClick = onClearAudio,
                                            modifier = Modifier.testTag("meeting_minutes_clear_audio_button")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Close,
                                                contentDescription = "Ses kaydını kaldır",
                                                tint = accent,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }
                            }

                            if (state.isRecordingAudio) {
                                Button(
                                    onClick = onStopRecordingAndAnalyze,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = MaterialTheme.colorScheme.error,
                                        contentColor = MaterialTheme.colorScheme.onError
                                    ),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("meeting_minutes_stop_record_button")
                                ) {
                                    Icon(Icons.Rounded.Stop, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Kaydı Durdur & Özetle", fontWeight = FontWeight.SemiBold, maxLines = 1)
                                }
                            } else {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Button(
                                        onClick = {
                                            val granted = ContextCompat.checkSelfPermission(
                                                context,
                                                Manifest.permission.RECORD_AUDIO
                                            ) == PackageManager.PERMISSION_GRANTED
                                            if (granted) onStartRecording()
                                            else {
                                                safeLaunchActivityResult(
                                                    context = context,
                                                    launcher = micPermLauncher,
                                                    input = Manifest.permission.RECORD_AUDIO,
                                                    source = "Toplantı Tutanağı Mikrofon İzni",
                                                    fallbackMessage = "Mikrofon izin penceresi açılamadı."
                                                )
                                            }
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = accent),
                                        shape = RoundedCornerShape(12.dp),
                                        contentPadding = PaddingValues(horizontal = 8.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .testTag("meeting_minutes_record_button")
                                    ) {
                                        Icon(Icons.Rounded.Mic, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = "Kaydet",
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            style = MaterialTheme.typography.labelLarge
                                        )
                                    }

                                    OutlinedButton(
                                        onClick = {
                                            safeLaunchActivityResult(
                                                context = context,
                                                launcher = audioPicker,
                                                input = arrayOf("audio/*"),
                                                source = "Toplantı Tutanağı Ses Seçimi",
                                                fallbackMessage = "Ses dosyası seçici açılamadı."
                                            )
                                        },
                                        shape = RoundedCornerShape(12.dp),
                                        contentPadding = PaddingValues(horizontal = 8.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .testTag("meeting_minutes_pick_audio_button")
                                    ) {
                                        Icon(Icons.Rounded.AudioFile, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = "Ses Seç",
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            style = MaterialTheme.typography.labelLarge
                                        )
                                    }

                                    OutlinedButton(
                                        onClick = {
                                            safeLaunchActivityResult(
                                                context = context,
                                                launcher = galleryPicker,
                                                input = PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                                                source = "Toplantı Tutanağı Görsel Seçimi",
                                                fallbackMessage = "Fotoğraf seçici açılamadı."
                                            )
                                        },
                                        shape = RoundedCornerShape(12.dp),
                                        contentPadding = PaddingValues(horizontal = 8.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .testTag("meeting_minutes_pick_gallery_button")
                                    ) {
                                        Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = if (!state.sourcePreviewPath.isNullOrBlank()) "Değiştir" else "Görsel",
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            style = MaterialTheme.typography.labelLarge
                                        )
                                    }
                                }
                            }

                            val linkedDoc = remember(state.linkedDocumentId, state.documentId, allDocuments) {
                                val targetId = state.linkedDocumentId ?: state.documentId
                                targetId?.let { id ->
                                    allDocuments.firstOrNull { it.document.id == id && it.document.deletedAt == null }
                                }
                            }
                            if (allDocuments.isNotEmpty() || linkedDoc != null) {
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    if (linkedDoc != null) {
                                        FilterChip(
                                            selected = true,
                                            onClick = { onOpenLinkedDocument(linkedDoc.document.id) },
                                            leadingIcon = {
                                                Icon(
                                                    Icons.Rounded.Description,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            },
                                            label = {
                                                Text(
                                                    text = "Bağlı: ${linkedDoc.document.title}",
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            },
                                            modifier = Modifier.testTag("meeting_minutes_open_linked_doc")
                                        )
                                    }
                                    if (allDocuments.isNotEmpty() && !state.activeRecordId.isNullOrBlank()) {
                                        FilterChip(
                                            selected = false,
                                            onClick = { showLinkDocDialog = true },
                                            leadingIcon = {
                                                Icon(
                                                    Icons.Rounded.Link,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            },
                                            label = { Text(if (linkedDoc != null) "Belgeyi Değiştir" else "Belge Bağla") },
                                            modifier = Modifier.testTag("meeting_minutes_link_doc_chip")
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Editable meeting notes / OCR text input
                item {
                    OutlinedTextField(
                        value = state.extraText,
                        onValueChange = onExtraTextChange,
                        label = { Text("Toplantı notu metni (isteğe bağlı)") },
                        placeholder = { Text("Notlarınızı buraya yapıştırabilir veya ek detay yazabilirsiniz…") },
                        minLines = 3,
                        maxLines = 8,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("meeting_minutes_text_input")
                    )
                }

                // Analyze button
                item {
                    Button(
                        onClick = onGenerate,
                        enabled = !state.isLoading && hasSource,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = accent),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("meeting_minutes_generate_button")
                    ) {
                        if (state.isLoading) {
                            CircularProgressIndicator(
                                color = Color.White,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text("Karar ve görevler çıkarılıyor…", fontWeight = FontWeight.SemiBold)
                        } else {
                            Icon(
                                imageVector = if (state.result == null) Icons.Rounded.AutoAwesome else Icons.Rounded.Refresh,
                                contentDescription = null
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (state.result == null) "Özet ve Görevleri Çıkar" else "Yeniden Analiz Et",
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }

                state.errorMessage?.let { err ->
                    item {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.errorContainer,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("meeting_minutes_error_banner")
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(Icons.Rounded.ErrorOutline, contentDescription = null, tint = MaterialTheme.colorScheme.onErrorContainer)
                                    Text(
                                        text = err,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onErrorContainer,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                OutlinedButton(
                                    onClick = onGenerate,
                                    enabled = !state.isLoading && !state.isRecordingAudio,
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("meeting_minutes_retry_button")
                                ) {
                                    Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Tekrar Dene")
                                }
                            }
                        }
                    }
                }

                state.result?.let { result ->
                    if (!state.audioFilePath.isNullOrBlank() && !state.isRecordingAudio) {
                        item {
                            MeetingAudioPlayerCard(
                                audioFilePath = state.audioFilePath,
                                displayName = state.audioDisplayName.ifBlank { state.documentTitle },
                                accent = accent,
                                seekRequest = seekRequest
                            )
                        }
                    }

                    // Summary card
                    item {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Text(
                                        text = result.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = accent,
                                        modifier = Modifier.weight(1f)
                                    )
                                    if (result.durationHint.isNotBlank()) {
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Surface(
                                            shape = RoundedCornerShape(999.dp),
                                            color = accent.copy(alpha = 0.12f)
                                        ) {
                                            Text(
                                                text = result.durationHint,
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = accent,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                            )
                                        }
                                    }
                                }
                                if (result.summary.isNotBlank()) {
                                    Text(
                                        text = result.summary,
                                        style = MaterialTheme.typography.bodyMedium
                                    )
                                }
                                if (result.nextMeetingDate.isNotBlank()) {
                                    val parsedNextIso = remember(result.nextMeetingDate) {
                                        CalendarEventHelper.parseFlexibleTurkishDateIso(result.nextMeetingDate)
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Icon(Icons.Rounded.Event, contentDescription = null, tint = accent, modifier = Modifier.size(16.dp))
                                            Text(
                                                text = "Sonraki Toplantı: ${result.nextMeetingDate}",
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.SemiBold,
                                                color = accent
                                            )
                                        }
                                        IconButton(
                                            onClick = {
                                                onAddMeetingItemToCalendar(
                                                    "Sonraki Toplantı: ${result.title.ifBlank { "Ekip Toplantısı" }}",
                                                    result.nextMeetingDate,
                                                    result.summary.take(180)
                                                )
                                            },
                                            modifier = Modifier.testTag("meeting_next_date_calendar_button")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.EventAvailable,
                                                contentDescription = if (parsedNextIso != null) {
                                                    "Sonraki toplantıyı takvime ekle ($parsedNextIso)"
                                                } else {
                                                    "Sonraki toplantıyı takvime ekle"
                                                },
                                                tint = accent
                                            )
                                        }
                                    }
                                }
                                if (result.attendees.isNotEmpty()) {
                                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Text(
                                            text = "Katılımcılar",
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold
                                        )
                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            result.attendees.forEach { person ->
                                                Surface(
                                                    shape = RoundedCornerShape(10.dp),
                                                    color = accent.copy(alpha = 0.1f)
                                                ) {
                                                    Text(
                                                        text = person,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = accent,
                                                        fontWeight = FontWeight.SemiBold,
                                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Decisions card
                    item {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(Icons.Rounded.Handshake, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary)
                                        Text(
                                            text = "Alınan Kararlar (${result.decisions.size})",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    IconButton(
                                        onClick = { editingDecisionIndex = -1 },
                                        modifier = Modifier.testTag("meeting_decision_add_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Add,
                                            contentDescription = "Karar ekle",
                                            tint = MaterialTheme.colorScheme.tertiary
                                        )
                                    }
                                }
                                if (result.decisions.isEmpty()) {
                                    Text(
                                        text = "PDF öncesi karar eklemek için + simgesine dokunun.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                } else {
                                    result.decisions.forEachIndexed { decIdx, decision ->
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(7.dp)
                                                    .clip(CircleShape)
                                                    .background(MaterialTheme.colorScheme.tertiary)
                                            )
                                            Text(
                                                text = decision,
                                                style = MaterialTheme.typography.bodyMedium,
                                                modifier = Modifier.weight(1f)
                                            )
                                            IconButton(
                                                onClick = { editingDecisionIndex = decIdx },
                                                modifier = Modifier.testTag("meeting_decision_edit_$decIdx")
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Edit,
                                                    contentDescription = "Kararı düzenle",
                                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Action items card with completion tracking, editing & status filter
                    item {
                        val totalActions = result.actionItems.size
                        val doneCount = result.actionItems.indices.count { it in state.completedActionIndices }
                        val progress = if (totalActions > 0) doneCount.toFloat() / totalActions.toFloat() else 0f
                        val distinctOwners = remember(result.actionItems) {
                            extractDistinctMeetingOwners(result.actionItems)
                        }
                        val visibleIndices = filterMeetingActionIndices(
                            items = result.actionItems,
                            completedIndices = state.completedActionIndices,
                            statusFilter = actionFilter,
                            selectedOwner = selectedOwnerFilter
                        )
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(Icons.Rounded.Checklist, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                                    Text(
                                        text = "Yapılacak Görevler",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.weight(1f)
                                    )
                                    if (totalActions > 0) {
                                        Surface(
                                            shape = RoundedCornerShape(999.dp),
                                            color = if (doneCount == totalActions) MaterialTheme.colorScheme.tertiaryContainer
                                            else MaterialTheme.colorScheme.secondaryContainer
                                        ) {
                                            Text(
                                                text = "$doneCount/$totalActions",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = if (doneCount == totalActions) MaterialTheme.colorScheme.onTertiaryContainer
                                                else MaterialTheme.colorScheme.onSecondaryContainer,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                            )
                                        }
                                    }
                                    IconButton(
                                        onClick = { editingActionIndex = -1 },
                                        modifier = Modifier.testTag("meeting_action_add_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Add,
                                            contentDescription = "Görev ekle",
                                            tint = MaterialTheme.colorScheme.secondary
                                        )
                                    }
                                }
                                if (totalActions == 0) {
                                    Text(
                                        text = "PDF öncesi görev eklemek için + simgesine dokunun.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                } else {

                                    LinearProgressIndicator(
                                        progress = { progress },
                                        color = if (doneCount == totalActions) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.secondary,
                                        trackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(6.dp)
                                            .clip(RoundedCornerShape(999.dp))
                                    )

                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        FilterChip(
                                            selected = actionFilter == 0,
                                            onClick = { actionFilter = 0 },
                                            label = { Text("Tümü ($totalActions)") },
                                            modifier = Modifier.testTag("meeting_action_filter_all")
                                        )
                                        FilterChip(
                                            selected = actionFilter == 1,
                                            onClick = { actionFilter = 1 },
                                            label = { Text("Bekleyen (${totalActions - doneCount})") },
                                            modifier = Modifier.testTag("meeting_action_filter_pending")
                                        )
                                        FilterChip(
                                            selected = actionFilter == 2,
                                            onClick = { actionFilter = 2 },
                                            label = { Text("Tamamlanan ($doneCount)") },
                                            modifier = Modifier.testTag("meeting_action_filter_done")
                                        )
                                        if (totalActions - doneCount > 0) {
                                            AssistChip(
                                                onClick = {
                                                    val pendingCopy = formatPendingMeetingActionsForCopy(
                                                        meetingTitle = result.title,
                                                        items = result.actionItems,
                                                        completedIndices = state.completedActionIndices
                                                    )
                                                    if (pendingCopy.isNotBlank()) {
                                                        scope.launch {
                                                            safeCopyPlainText(
                                                                context = context,
                                                                clipboard = clipboard,
                                                                label = "Açık Toplantı Görevleri",
                                                                text = pendingCopy,
                                                                source = "Açık Toplantı Görevleri Kopyala",
                                                                onSuccess = {
                                                                    Toast.makeText(context, "Açık görevler kopyalandı.", Toast.LENGTH_SHORT).show()
                                                                }
                                                            )
                                                        }
                                                    }
                                                },
                                                label = { Text("Açıkları Kopyala") },
                                                leadingIcon = {
                                                    Icon(
                                                        imageVector = Icons.Rounded.ContentCopy,
                                                        contentDescription = null,
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                },
                                                modifier = Modifier
                                                    .heightIn(min = 48.dp)
                                                    .testTag("meeting_action_copy_pending_button")
                                            )
                                        }
                                    }

                                    if (distinctOwners.size > 1) {
                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            FilterChip(
                                                selected = selectedOwnerFilter == null,
                                                onClick = { selectedOwnerFilter = null },
                                                label = { Text("Tüm Sorumlular") },
                                                modifier = Modifier
                                                    .heightIn(min = 48.dp)
                                                    .testTag("meeting_owner_filter_all")
                                            )
                                            distinctOwners.forEachIndexed { oIdx, owner ->
                                                val isOwnerSelected = selectedOwnerFilter?.equals(owner, ignoreCase = true) == true
                                                FilterChip(
                                                    selected = isOwnerSelected,
                                                    onClick = {
                                                        selectedOwnerFilter = if (isOwnerSelected) null else owner
                                                    },
                                                    label = { Text(owner, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                                    modifier = Modifier
                                                        .heightIn(min = 48.dp)
                                                        .testTag("meeting_owner_filter_$oIdx")
                                                )
                                            }
                                        }
                                    }

                                    if (visibleIndices.isEmpty()) {
                                        Text(
                                            text = "Seçilen filtreyle eşleşen görev bulunamadı.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(vertical = 6.dp)
                                        )
                                    }

                                    visibleIndices.forEach { actIdx ->
                                        val item = result.actionItems[actIdx]
                                        val isDone = actIdx in state.completedActionIndices
                                        val parsedIso = remember(item.dueDate) {
                                            CalendarEventHelper.parseFlexibleTurkishDateIso(item.dueDate)
                                        }
                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = if (isDone) MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.45f)
                                            else MaterialTheme.colorScheme.surfaceContainerLow,
                                            border = if (isDone) BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.35f)) else null,
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(start = 2.dp, end = 2.dp, top = 4.dp, bottom = 4.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Checkbox(
                                                    checked = isDone,
                                                    onCheckedChange = { onToggleActionCompleted(actIdx) },
                                                    modifier = Modifier.testTag("meeting_action_check_$actIdx")
                                                )
                                                Column(
                                                    modifier = Modifier.weight(1f),
                                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                                ) {
                                                    Text(
                                                        text = item.task,
                                                        style = MaterialTheme.typography.bodyMedium,
                                                        fontWeight = FontWeight.Medium,
                                                        textDecoration = if (isDone) TextDecoration.LineThrough else TextDecoration.None,
                                                        color = if (isDone) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface
                                                    )
                                                    val meta = buildList {
                                                        if (item.owner.isNotBlank()) add("Sorumlu: ${item.owner}")
                                                        if (item.dueDate.isNotBlank()) add("Tarih: ${item.dueDate}")
                                                        if (parsedIso != null) add("Takvim: ${CalendarEventHelper.formatShortTurkishDate(parsedIso)}")
                                                    }.joinToString(" • ")
                                                    if (meta.isNotBlank()) {
                                                        Text(
                                                            text = meta,
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                                        )
                                                    }
                                                }
                                                IconButton(
                                                    onClick = { editingActionIndex = actIdx },
                                                    modifier = Modifier.testTag("meeting_action_edit_$actIdx")
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.Edit,
                                                        contentDescription = "Görevi düzenle",
                                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                }
                                                IconButton(
                                                    onClick = {
                                                        val notes = buildList {
                                                            if (item.owner.isNotBlank()) add("Sorumlu: ${item.owner}")
                                                            if (result.title.isNotBlank()) add("Toplantı: ${result.title}")
                                                        }.joinToString(" • ")
                                                        onAddMeetingItemToCalendar(item.task, item.dueDate, notes)
                                                    },
                                                    modifier = Modifier.testTag("meeting_action_calendar_$actIdx")
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.CalendarMonth,
                                                        contentDescription = "Görevi takvime ekle",
                                                        tint = MaterialTheme.colorScheme.secondary
                                                    )
                                                }
                                            }
                                        }
                                    }
                                    val calendarEventsCount = remember(result) {
                                        CalendarEventHelper.buildMeetingCalendarEvents(result).size
                                    }
                                    if (calendarEventsCount > 0 || onCreateReminder != null) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            if (calendarEventsCount > 0) {
                                                OutlinedButton(
                                                    onClick = onExportAllToCalendarIcs,
                                                    shape = RoundedCornerShape(12.dp),
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .height(48.dp)
                                                        .testTag("meeting_export_all_calendar_ics_button")
                                                ) {
                                                    Icon(Icons.Rounded.EventAvailable, contentDescription = null, modifier = Modifier.size(18.dp))
                                                    Spacer(modifier = Modifier.width(6.dp))
                                                    Text("Takvim ($calendarEventsCount)", maxLines = 1)
                                                }
                                            }
                                            if (onCreateReminder != null) {
                                                OutlinedButton(
                                                    onClick = onCreateReminder,
                                                    shape = RoundedCornerShape(12.dp),
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .height(48.dp)
                                                        .testTag("meeting_minutes_create_reminder_button")
                                                ) {
                                                    Icon(Icons.Rounded.NotificationsActive, contentDescription = null, modifier = Modifier.size(18.dp))
                                                    Spacer(modifier = Modifier.width(6.dp))
                                                    Text("Hatırlatıcı Kur", maxLines = 1)
                                                }
                                            }
                                        }
                                    }
                                    if (state.documentId != null) {
                                        Button(
                                            onClick = onAddActionsToChecklist,
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = MaterialTheme.colorScheme.secondary,
                                                contentColor = MaterialTheme.colorScheme.onSecondary
                                            ),
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("meeting_minutes_add_checklist_button")
                                        ) {
                                            Icon(Icons.AutoMirrored.Rounded.PlaylistAddCheck, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("Görevleri Kontrol Listesine Ekle")
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Speaker diarization transcript card
                    if (result.speakerTranscript.isNotEmpty()) {
                        item {
                            val speakerPalette = rememberMeetingSpeakerPalette()
                            val speakerColorMap = remember(result.speakerTranscript, speakerPalette) {
                                val map = linkedMapOf<String, Color>()
                                result.speakerTranscript.forEach { seg ->
                                    if (seg.speaker !in map) {
                                        map[seg.speaker] = speakerPalette[map.size % speakerPalette.size]
                                    }
                                }
                                map
                            }
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.RecordVoiceOver,
                                            contentDescription = null,
                                            tint = accent
                                        )
                                        Text(
                                            text = "Konuşmacı Ayrımı (${speakerColorMap.size} konuşmacı)",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    result.speakerTranscript.forEach { seg ->
                                        val segColor = speakerColorMap[seg.speaker] ?: accent
                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = segColor.copy(alpha = 0.07f),
                                            border = BorderStroke(1.dp, segColor.copy(alpha = 0.22f)),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Column(
                                                modifier = Modifier.padding(10.dp),
                                                verticalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Surface(
                                                        onClick = { renamingSpeakerName = seg.speaker },
                                                        shape = RoundedCornerShape(8.dp),
                                                        color = segColor.copy(alpha = 0.12f),
                                                        modifier = Modifier
                                                            .minimumInteractiveComponentSize()
                                                            .testTag("meeting_speaker_rename_chip_${seg.speaker}")
                                                    ) {
                                                        Row(
                                                            verticalAlignment = Alignment.CenterVertically,
                                                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                                        ) {
                                                            Text(
                                                                text = seg.speaker,
                                                                style = MaterialTheme.typography.labelMedium,
                                                                fontWeight = FontWeight.Bold,
                                                                color = segColor
                                                            )
                                                            Icon(
                                                                imageVector = Icons.Rounded.Edit,
                                                                contentDescription = "Konuşmacı adını değiştir",
                                                                tint = segColor,
                                                                modifier = Modifier.size(13.dp)
                                                            )
                                                        }
                                                    }
                                                    if (seg.timestamp.isNotBlank()) {
                                                        val targetMs = remember(seg.timestamp) {
                                                            parseTimestampToMillis(seg.timestamp)
                                                        }
                                                        val canSeek = targetMs != null && !state.audioFilePath.isNullOrBlank()
                                                        Surface(
                                                            onClick = {
                                                                val ms = targetMs
                                                                if (ms != null && !state.audioFilePath.isNullOrBlank()) {
                                                                    seekRequest = System.nanoTime() to ms
                                                                }
                                                            },
                                                            enabled = canSeek,
                                                            shape = RoundedCornerShape(6.dp),
                                                            color = segColor.copy(alpha = 0.14f),
                                                            modifier = Modifier.minimumInteractiveComponentSize()
                                                        ) {
                                                            Text(
                                                                text = if (canSeek) "▶ ${seg.timestamp}" else seg.timestamp,
                                                                style = MaterialTheme.typography.labelSmall,
                                                                fontWeight = FontWeight.SemiBold,
                                                                color = segColor,
                                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                            )
                                                        }
                                                    }
                                                }
                                                Text(
                                                    text = seg.statement,
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    color = MaterialTheme.colorScheme.onSurface
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Professional PDF Export & Copy rows
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        val safeName = result.title.ifBlank { "Toplanti_Tutanagi" }
                                            .replace(Regex("[^\\p{L}\\p{N}_-]+"), "_")
                                            .trim('_')
                                            .take(36)
                                            .ifBlank { "Toplanti_Tutanagi" }
                                        safeLaunchActivityResult(
                                            context = context,
                                            launcher = savePdfLauncher,
                                            input = "$safeName.pdf",
                                            source = "Toplantı Tutanağı PDF Kaydetme",
                                            fallbackMessage = "PDF kaydetme penceresi açılamadı."
                                        )
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("meeting_minutes_save_pdf_button")
                                ) {
                                    Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("PDF Kaydet")
                                }
                                Button(
                                    onClick = onSharePdf,
                                    colors = ButtonDefaults.buttonColors(containerColor = accent),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("meeting_minutes_share_pdf_button")
                                ) {
                                    Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("PDF Paylaş")
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        val txt = onBuildExportText()
                                        if (txt.isNotBlank()) {
                                            scope.launch {
                                                safeCopyPlainText(
                                                    context = context,
                                                    clipboard = clipboard,
                                                    label = "Toplantı Özeti",
                                                    text = txt,
                                                    source = "Toplantı Özeti Kopyalama",
                                                    onSuccess = {
                                                        Toast.makeText(context, "Özet kopyalandı", Toast.LENGTH_SHORT).show()
                                                    }
                                                )
                                            }
                                        }
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("meeting_minutes_copy_button")
                                ) {
                                    Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Kopyala")
                                }
                                OutlinedButton(
                                    onClick = onShareTxt,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("meeting_minutes_share_button")
                                ) {
                                    Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("TXT Paylaş")
                                }
                            }
                            OutlinedButton(
                                onClick = {
                                    val quickSummary = formatMeetingQuickShareSummary(
                                        meetingTitle = result.title,
                                        summary = result.summary,
                                        items = result.actionItems,
                                        completedIndices = state.completedActionIndices
                                    )
                                    if (quickSummary.isNotBlank()) {
                                        safeSharePlainText(
                                            context = context,
                                            subject = result.title.ifBlank { "Toplantı Özeti" },
                                            text = quickSummary,
                                            chooserTitle = "Toplantı Özetini Paylaş",
                                            source = "Toplantı Hızlı Özet Paylaş"
                                        )
                                    }
                                },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("meeting_minutes_quick_share_summary_button")
                            ) {
                                Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Özet & Açık Görevleri Paylaş")
                            }
                        }
                    }
                }
            }
        }
    }

    val activeResult = state.result
    if (activeResult != null && showEditHeaderDialog) {
        EditMeetingHeaderDialog(
            result = activeResult,
            onDismiss = { showEditHeaderDialog = false },
            onSave = { title, summary, nextDate ->
                onUpdateResult(
                    activeResult.copy(title = title, summary = summary, nextMeetingDate = nextDate),
                    null
                )
                showEditHeaderDialog = false
            }
        )
    }

    val decIdx = editingDecisionIndex
    if (activeResult != null && decIdx != null) {
        val isNew = decIdx < 0
        EditMeetingDecisionDialog(
            initialText = if (isNew) "" else activeResult.decisions.getOrNull(decIdx).orEmpty(),
            isNew = isNew,
            onDismiss = { editingDecisionIndex = null },
            onSave = { newText ->
                val updated = if (isNew) {
                    addMeetingDecision(activeResult, newText)
                } else {
                    updateMeetingDecision(activeResult, decIdx, newText)
                }
                onUpdateResult(updated, null)
                editingDecisionIndex = null
            },
            onDelete = if (!isNew) {
                {
                    onUpdateResult(removeMeetingDecision(activeResult, decIdx), null)
                    editingDecisionIndex = null
                }
            } else null
        )
    }

    val actEditIdx = editingActionIndex
    if (activeResult != null && actEditIdx != null) {
        val isNew = actEditIdx < 0
        EditMeetingActionItemDialog(
            initialItem = if (isNew) MeetingActionItem("", "", "") else activeResult.actionItems.getOrNull(actEditIdx) ?: MeetingActionItem("", "", ""),
            isNew = isNew,
            onDismiss = { editingActionIndex = null },
            onSave = { savedItem ->
                val updatedActions = if (isNew) {
                    activeResult.actionItems + savedItem
                } else {
                    activeResult.actionItems.toMutableList().apply {
                        if (actEditIdx in indices) this[actEditIdx] = savedItem
                    }
                }
                onUpdateResult(activeResult.copy(actionItems = updatedActions), null)
                editingActionIndex = null
            },
            onDelete = if (!isNew) {
                {
                    val updatedActions = activeResult.actionItems.filterIndexed { i, _ -> i != actEditIdx }
                    val remapped = remapCompletedIndicesAfterRemoval(state.completedActionIndices, actEditIdx)
                    onUpdateResult(activeResult.copy(actionItems = updatedActions), remapped)
                    editingActionIndex = null
                }
            } else null
        )
    }

    val speakerToRename = renamingSpeakerName
    if (activeResult != null && speakerToRename != null) {
        val segCount = activeResult.speakerTranscript.count { it.speaker.trim() == speakerToRename.trim() }
        RenameMeetingSpeakerDialog(
            currentName = speakerToRename,
            segmentCount = segCount,
            onDismiss = { renamingSpeakerName = null },
            onSave = { newName ->
                onUpdateResult(renameMeetingSpeaker(activeResult, speakerToRename, newName), null)
                renamingSpeakerName = null
            }
        )
    }

    if (showLinkDocDialog) {
        val activeDocs = remember(allDocuments) {
            allDocuments.filter { it.document.deletedAt == null }
        }
        var docQuery by remember { mutableStateOf("") }
        val filteredDocs = remember(activeDocs, docQuery) {
            val q = normalizeTurkishSearch(docQuery)
            if (q.isEmpty()) activeDocs
            else activeDocs.filter { normalizeTurkishSearch(it.document.title).contains(q) }
        }
        AlertDialog(
            onDismissRequest = { showLinkDocDialog = false },
            title = { Text("Tutanağa Belge Bağla") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = docQuery,
                        onValueChange = { docQuery = it },
                        placeholder = { Text("Belge ara…") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(220.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (state.linkedDocumentId != null) {
                            item {
                                OutlinedButton(
                                    onClick = {
                                        onLinkDocument(null)
                                        showLinkDocDialog = false
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                ) {
                                    Text("Bağlantıyı Kaldır")
                                }
                            }
                        }
                        items(filteredDocs, key = { it.document.id }) { docWithPages ->
                            val selected = docWithPages.document.id == state.linkedDocumentId
                            Surface(
                                onClick = {
                                    onLinkDocument(docWithPages.document.id)
                                    showLinkDocDialog = false
                                },
                                shape = RoundedCornerShape(10.dp),
                                color = if (selected) accent.copy(alpha = 0.12f) else MaterialTheme.colorScheme.surfaceContainerLow,
                                border = BorderStroke(
                                    1.dp,
                                    if (selected) accent else MaterialTheme.colorScheme.outlineVariant
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .minimumInteractiveComponentSize()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Description,
                                        contentDescription = null,
                                        tint = if (selected) accent else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = docWithPages.document.title,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${docWithPages.pages.size} sayfa",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showLinkDocDialog = false }) {
                    Text("Kapat")
                }
            }
        )
    }
}

private val RECORDED_MEETING_FILE_REGEX = Regex(
    "^Toplanti_Kaydi_(\\d{4})(\\d{2})(\\d{2})_(\\d{2})(\\d{2})(\\d{2})?.*$"
)

internal fun formatMeetingAudioDisplayName(rawName: String): String {
    val clean = rawName.trim()
    if (clean.isBlank()) return "Sesli Toplantı Kaydı"
    val match = RECORDED_MEETING_FILE_REGEX.matchEntire(clean)
    return if (match != null) {
        val (y, m, d, hh, mm) = match.destructured
        "Ses Kaydı • $d.$m.$y $hh:$mm"
    } else {
        clean.substringBeforeLast('.').ifBlank { clean }
    }
}
