package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.NoteAdd
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Handshake
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.core.safeCopyPlainText
import com.example.core.safeLaunchActivityResult
import com.example.data.DocumentWithPages
import com.example.scanner.SavedMeetingRecord
import com.example.ui.components.MeetingAudioPlayerCard
import com.example.ui.components.formatOpenMeetingTasksAsMarkdown
import com.example.ui.components.normalizeTurkishSearch
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Dedicated quick-access tab for voice recordings and AI meeting minutes.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MeetingsHubScreen(
    records: List<SavedMeetingRecord>,
    isRecording: Boolean,
    recordingStartedAtMs: Long,
    onStartRecording: () -> Unit,
    onStopRecordingAndAnalyze: () -> Unit,
    onPickAudioFile: (Uri) -> Unit,
    onOpenNewNoteMinutes: () -> Unit,
    onOpenSavedRecord: (SavedMeetingRecord) -> Unit,
    onShareRecordPdf: (SavedMeetingRecord) -> Unit,
    onDeleteRecord: (String) -> Unit,
    onExportOpenTasksPdf: () -> Unit = {},
    documents: List<DocumentWithPages> = emptyList(),
    onToggleActionCompleted: (String, Int) -> Unit = { _, _ -> },
    onLinkDocument: (String, Long?) -> Unit = { _, _ -> },
    onOpenDocument: (Long) -> Unit = {},
    onExportRecordCalendarIcs: (SavedMeetingRecord) -> Unit = {},
    onCreateRecordReminder: (SavedMeetingRecord) -> Unit = {},
    onOpenQuickCommand: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val clipboard = LocalClipboard.current
    val clipboardScope = rememberCoroutineScope()
    val accent = MaterialTheme.colorScheme.primary
    var searchQuery by remember { mutableStateOf("") }
    var elapsedSeconds by remember { mutableIntStateOf(0) }
    var expandedAudioRecordId by remember { mutableStateOf<String?>(null) }
    var linkingRecord by remember { mutableStateOf<SavedMeetingRecord?>(null) }

    LaunchedEffect(isRecording, recordingStartedAtMs) {
        if (!isRecording || recordingStartedAtMs <= 0L) {
            elapsedSeconds = 0
        } else {
            while (true) {
                elapsedSeconds = ((System.currentTimeMillis() - recordingStartedAtMs) / 1000L).toInt().coerceAtLeast(0)
                delay(500L)
            }
        }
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

    val audioPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) onPickAudioFile(uri)
    }

    var statusFilter by remember { mutableIntStateOf(0) } // 0: Tümü, 1: Açık Görevli, 2: Tamamlanan, 3: Ses Kayıtlı
    val filteredRecords = remember(records, searchQuery, statusFilter) {
        val q = normalizeTurkishSearch(searchQuery)
        records.filter { rec ->
            val matchesQuery = q.isEmpty() ||
                normalizeTurkishSearch(rec.title).contains(q) ||
                normalizeTurkishSearch(rec.result.summary).contains(q) ||
                rec.result.decisions.any { normalizeTurkishSearch(it).contains(q) } ||
                rec.result.attendees.any { normalizeTurkishSearch(it).contains(q) } ||
                rec.result.actionItems.any {
                    normalizeTurkishSearch(it.task).contains(q) ||
                        normalizeTurkishSearch(it.owner).contains(q)
                }
            val totalTasks = rec.result.actionItems.size
            val doneTasks = rec.result.actionItems.indices.count { it in rec.completedActionIndices }
            val matchesStatus = when (statusFilter) {
                1 -> totalTasks > 0 && doneTasks < totalTasks
                2 -> totalTasks > 0 && doneTasks == totalTasks
                3 -> !rec.audioFilePath.isNullOrBlank()
                else -> true
            }
            matchesQuery && matchesStatus
        }
    }

    val dateFmt = remember { SimpleDateFormat("d MMM yyyy, HH:mm", Locale.forLanguageTag("tr-TR")) }
    val totalOpenMeetingTasks = remember(records) {
        records.sumOf { rec ->
            rec.result.actionItems.indices.count { it !in rec.completedActionIndices }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Header
        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 1.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 8.dp, top = 12.dp, bottom = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = "Ses Kayıtları & Tutanaklar",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${records.size} kayıtlı tutanak • Konuşmacı ayrımı ve PDF raporlama",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(
                    onClick = onOpenQuickCommand,
                    modifier = Modifier.testTag("meetings_quick_command_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Bolt,
                        contentDescription = "Hızlı komut ve arama"
                    )
                }
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 100.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Hero Voice Capture Card
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = if (isRecording) MaterialTheme.colorScheme.errorContainer else accent.copy(alpha = 0.09f),
                    border = BorderStroke(
                        width = 1.2.dp,
                        color = if (isRecording) MaterialTheme.colorScheme.error.copy(alpha = 0.5f)
                        else accent.copy(alpha = 0.28f)
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(52.dp)
                                    .clip(CircleShape)
                                    .background(if (isRecording) MaterialTheme.colorScheme.error else accent),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (isRecording) Icons.Rounded.Stop else Icons.Rounded.Mic,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(26.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (isRecording) {
                                        val mins = elapsedSeconds / 60
                                        val secs = elapsedSeconds % 60
                                        "Kaydediliyor… ${String.format(Locale.US, "%02d:%02d", mins, secs)}"
                                    } else {
                                        "Toplantı Sesi Kaydet"
                                    },
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isRecording) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = if (isRecording) {
                                        "Durdurduğunuzda YZ konuşmacıları ayırıp kararları ve görevleri çıkarır."
                                    } else {
                                        "Konuşmacı ayrımı, karar özeti ve profesyonel PDF tutanak üretin."
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Button(
                            onClick = {
                                if (isRecording) {
                                    onStopRecordingAndAnalyze()
                                } else {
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
                                            source = "Toplantı Merkezi Mikrofon İzni",
                                            fallbackMessage = "Mikrofon izin penceresi açılamadı."
                                        )
                                    }
                                }
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isRecording) MaterialTheme.colorScheme.error else accent
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("meetings_hub_record_button")
                        ) {
                            Icon(
                                imageVector = if (isRecording) Icons.Rounded.Stop else Icons.Rounded.Mic,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(if (isRecording) "Kaydı Durdur ve Tutanak Çıkar" else "Hızlı Ses Kaydı Başlat")
                        }

                        AnimatedVisibility(visible = !isRecording) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                FilledTonalButton(
                                    onClick = {
                                        safeLaunchActivityResult(
                                            context = context,
                                            launcher = audioPicker,
                                            input = arrayOf("audio/*"),
                                            source = "Toplantı Merkezi Ses Seçimi",
                                            fallbackMessage = "Ses dosyası seçici açılamadı."
                                        )
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("meetings_hub_pick_audio_button")
                                ) {
                                    Icon(Icons.Rounded.AudioFile, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Ses Yükle", maxLines = 1)
                                }
                                OutlinedButton(
                                    onClick = onOpenNewNoteMinutes,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("meetings_hub_new_note_button")
                                ) {
                                    Icon(Icons.AutoMirrored.Rounded.NoteAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Not / Görsel", maxLines = 1)
                                }
                            }
                        }
                    }
                }
            }

            if (records.isNotEmpty()) {
                item {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text("Tutanak, karar, görev veya katılımcı ara…") },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                        trailingIcon = {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(onClick = { searchQuery = "" }) {
                                    Icon(Icons.Rounded.Close, contentDescription = "Aramayı temizle")
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("meetings_hub_search_input")
                    )
                }
                item {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        FilterChip(
                            selected = statusFilter == 0,
                            onClick = { statusFilter = 0 },
                            label = { Text("Tümü") },
                            modifier = Modifier.testTag("meetings_filter_all")
                        )
                        FilterChip(
                            selected = statusFilter == 1,
                            onClick = { statusFilter = 1 },
                            label = { Text("Açık Görevli") },
                            modifier = Modifier.testTag("meetings_filter_open_tasks")
                        )
                        FilterChip(
                            selected = statusFilter == 2,
                            onClick = { statusFilter = 2 },
                            label = { Text("Tamamlanan") },
                            modifier = Modifier.testTag("meetings_filter_done")
                        )
                        FilterChip(
                            selected = statusFilter == 3,
                            onClick = { statusFilter = 3 },
                            label = { Text("Ses Kayıtlı") },
                            modifier = Modifier.testTag("meetings_filter_audio")
                        )
                    }
                }
                if (totalOpenMeetingTasks > 0) {
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.55f),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.35f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable(onClick = onExportOpenTasksPdf)
                                    .testTag("meetings_hub_export_open_tasks_pdf")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(
                                        Icons.Rounded.PictureAsPdf,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.tertiary,
                                        modifier = Modifier.size(22.dp)
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "Açık Görevleri Tek PDF Yap",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onTertiaryContainer
                                        )
                                        Text(
                                            text = "Tüm tutanaklardaki $totalOpenMeetingTasks açık görev yazdırılabilir kontrol listesine aktarılır.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                            OutlinedButton(
                                onClick = {
                                    val md = formatOpenMeetingTasksAsMarkdown(records)
                                    if (md.isNotBlank()) {
                                        clipboardScope.launch {
                                            safeCopyPlainText(
                                                context = context,
                                                clipboard = clipboard,
                                                label = "Açık Toplantı Görevleri (Markdown)",
                                                text = md,
                                                source = "Toplantı Merkezi Markdown Kopyalama"
                                            )
                                        }
                                        Toast.makeText(context, "$totalOpenMeetingTasks açık görev Markdown olarak kopyalandı", Toast.LENGTH_SHORT).show()
                                    }
                                },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("meetings_hub_copy_open_tasks_markdown")
                            ) {
                                Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Açık Görevleri Markdown Kopyala ($totalOpenMeetingTasks)", maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
            }

            if (filteredRecords.isEmpty()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Groups,
                                contentDescription = null,
                                tint = accent.copy(alpha = 0.7f),
                                modifier = Modifier.size(36.dp)
                            )
                            Text(
                                text = if (records.isEmpty()) "Henüz Kayıtlı Tutanak Yok" else "Aramanıza Uygun Tutanak Bulunamadı",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = "Ses kaydı başlatın veya bir toplantı ses dosyası yükleyerek konuşmacı ayrımlı PDF tutanaklar oluşturun.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            } else {
                items(filteredRecords, key = { it.id }) { rec ->
                    val linkedDoc = remember(rec.linkedDocumentId, documents) {
                        rec.linkedDocumentId?.let { id ->
                            documents.firstOrNull { it.document.id == id && it.document.deletedAt == null }
                        }
                    }
                    val isAudioExpanded = expandedAudioRecordId == rec.id && !rec.audioFilePath.isNullOrBlank()

                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onOpenSavedRecord(rec) }
                            .testTag("meeting_record_card_${rec.id}")
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.Top,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = rec.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = buildString {
                                            append(dateFmt.format(Date(rec.createdAt)))
                                            if (rec.result.durationHint.isNotBlank()) append(" • ${rec.result.durationHint}")
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Row {
                                    IconButton(
                                        onClick = { onShareRecordPdf(rec) },
                                        modifier = Modifier.testTag("meeting_record_pdf_${rec.id}")
                                    ) {
                                        Icon(
                                            Icons.Rounded.PictureAsPdf,
                                            contentDescription = "PDF Rapor Paylaş",
                                            tint = accent
                                        )
                                    }
                                    IconButton(
                                        onClick = { onDeleteRecord(rec.id) },
                                        modifier = Modifier.testTag("meeting_record_delete_${rec.id}")
                                    ) {
                                        Icon(
                                            Icons.Rounded.DeleteOutline,
                                            contentDescription = "Tutanağı Sil",
                                            tint = MaterialTheme.colorScheme.error
                                        )
                                    }
                                }
                            }

                            if (rec.result.summary.isNotBlank()) {
                                Text(
                                    text = rec.result.summary,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            // Inline quick task completion list (up to 3 tasks)
                            if (rec.result.actionItems.isNotEmpty()) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        val previewItems = rec.result.actionItems.take(3)
                                        previewItems.forEachIndexed { idx, action ->
                                            val isDone = idx in rec.completedActionIndices
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clickable { onToggleActionCompleted(rec.id, idx) }
                                                    .testTag("meeting_hub_task_check_${rec.id}_$idx")
                                            ) {
                                                Checkbox(
                                                    checked = isDone,
                                                    onCheckedChange = { onToggleActionCompleted(rec.id, idx) }
                                                )
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        text = action.task,
                                                        style = MaterialTheme.typography.bodySmall,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                        textDecoration = if (isDone) TextDecoration.LineThrough else TextDecoration.None,
                                                        color = if (isDone) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface
                                                    )
                                                    if (action.owner.isNotBlank() || action.dueDate.isNotBlank()) {
                                                        Text(
                                                            text = listOfNotNull(
                                                                action.owner.takeIf { it.isNotBlank() },
                                                                action.dueDate.takeIf { it.isNotBlank() }
                                                            ).joinToString(" • "),
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                        if (rec.result.actionItems.size > 3) {
                                            Text(
                                                text = "+${rec.result.actionItems.size - 3} görev daha • tümünü gör",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = accent,
                                                fontWeight = FontWeight.SemiBold,
                                                modifier = Modifier.padding(start = 12.dp, bottom = 4.dp)
                                            )
                                        }
                                    }
                                }
                            }

                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                if (!rec.audioFilePath.isNullOrBlank()) {
                                    RecordMetaBadge(
                                        icon = Icons.Rounded.GraphicEq,
                                        label = "Ses Kaydı",
                                        tint = MaterialTheme.colorScheme.secondary
                                    )
                                }
                                if (rec.result.speakerTranscript.isNotEmpty()) {
                                    val speakerCount = rec.result.speakerTranscript.map { it.speaker }.distinct().size
                                    RecordMetaBadge(
                                        icon = Icons.Rounded.RecordVoiceOver,
                                        label = "$speakerCount konuşmacı",
                                        tint = accent
                                    )
                                }
                                if (rec.result.decisions.isNotEmpty()) {
                                    RecordMetaBadge(
                                        icon = Icons.Rounded.Handshake,
                                        label = "${rec.result.decisions.size} karar",
                                        tint = MaterialTheme.colorScheme.tertiary
                                    )
                                }
                                if (rec.result.actionItems.isNotEmpty()) {
                                    val totalTasks = rec.result.actionItems.size
                                    val doneTasks = rec.result.actionItems.indices.count { it in rec.completedActionIndices }
                                    val allDone = doneTasks == totalTasks
                                    RecordMetaBadge(
                                        icon = if (allDone) Icons.Rounded.CheckCircle else Icons.Rounded.Checklist,
                                        label = if (allDone) "$totalTasks/$totalTasks tamamlandı" else "$doneTasks/$totalTasks görev",
                                        tint = if (allDone) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.secondary
                                    )
                                }
                            }

                            // 1-tap quick utility strip: Audio play, Document link/open, Calendar (.ics), Reminder
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                if (!rec.audioFilePath.isNullOrBlank()) {
                                    FilterChip(
                                        selected = isAudioExpanded,
                                        onClick = {
                                            expandedAudioRecordId = if (isAudioExpanded) null else rec.id
                                        },
                                        leadingIcon = {
                                            Icon(
                                                imageVector = if (isAudioExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.PlayArrow,
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        },
                                        label = { Text(if (isAudioExpanded) "Sesi Gizle" else "Ses Oynat") },
                                        modifier = Modifier.testTag("meeting_hub_play_audio_${rec.id}")
                                    )
                                }

                                if (linkedDoc != null) {
                                    FilterChip(
                                        selected = true,
                                        onClick = { onOpenDocument(linkedDoc.document.id) },
                                        leadingIcon = {
                                            Icon(
                                                imageVector = Icons.Rounded.Description,
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        },
                                        label = {
                                            Text(
                                                text = linkedDoc.document.title,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        },
                                        modifier = Modifier.testTag("meeting_hub_open_linked_doc_${rec.id}")
                                    )
                                    if (documents.isNotEmpty()) {
                                        FilterChip(
                                            selected = false,
                                            onClick = { linkingRecord = rec },
                                            leadingIcon = {
                                                Icon(
                                                    imageVector = Icons.Rounded.Link,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            },
                                            label = { Text("Bağlantı") },
                                            modifier = Modifier.testTag("meeting_hub_change_link_${rec.id}")
                                        )
                                    }
                                } else if (documents.isNotEmpty()) {
                                    FilterChip(
                                        selected = false,
                                        onClick = { linkingRecord = rec },
                                        leadingIcon = {
                                            Icon(
                                                imageVector = Icons.Rounded.Link,
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        },
                                        label = { Text("Belge Bağla") },
                                        modifier = Modifier.testTag("meeting_hub_link_doc_${rec.id}")
                                    )
                                }

                                FilterChip(
                                    selected = false,
                                    onClick = { onExportRecordCalendarIcs(rec) },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Rounded.CalendarMonth,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    },
                                    label = { Text("Takvim (.ics)") },
                                    modifier = Modifier.testTag("meeting_hub_calendar_${rec.id}")
                                )

                                FilterChip(
                                    selected = false,
                                    onClick = { onCreateRecordReminder(rec) },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Rounded.NotificationsActive,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    },
                                    label = { Text("Hatırlat") },
                                    modifier = Modifier.testTag("meeting_hub_reminder_${rec.id}")
                                )
                            }

                            AnimatedVisibility(visible = isAudioExpanded) {
                                val audioPath = rec.audioFilePath.orEmpty()
                                if (audioPath.isNotBlank()) {
                                    MeetingAudioPlayerCard(
                                        audioFilePath = audioPath,
                                        displayName = rec.audioDisplayName.ifBlank { rec.title },
                                        accent = accent
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    val activeLinkRecord = linkingRecord
    if (activeLinkRecord != null) {
        val activeDocs = remember(documents) {
            documents.filter { it.document.deletedAt == null }
        }
        var docFilter by remember(activeLinkRecord.id) { mutableStateOf("") }
        val filteredDocs = remember(activeDocs, docFilter) {
            val q = normalizeTurkishSearch(docFilter)
            if (q.isEmpty()) activeDocs
            else activeDocs.filter { normalizeTurkishSearch(it.document.title).contains(q) }
        }
        AlertDialog(
            onDismissRequest = { linkingRecord = null },
            title = { Text("Belge Bağla") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "\"${activeLinkRecord.title}\" tutanağını bir taramayla ilişkilendirin.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = docFilter,
                        onValueChange = { docFilter = it },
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
                        if (activeLinkRecord.linkedDocumentId != null) {
                            item {
                                OutlinedButton(
                                    onClick = {
                                        onLinkDocument(activeLinkRecord.id, null)
                                        linkingRecord = null
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                ) {
                                    Text("Belge Bağlantısını Kaldır")
                                }
                            }
                        }
                        items(filteredDocs, key = { it.document.id }) { docWithPages ->
                            val selected = docWithPages.document.id == activeLinkRecord.linkedDocumentId
                            Surface(
                                onClick = {
                                    onLinkDocument(activeLinkRecord.id, docWithPages.document.id)
                                    linkingRecord = null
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
                TextButton(onClick = { linkingRecord = null }) {
                    Text("Kapat")
                }
            }
        )
    }
}

@Composable
private fun RecordMetaBadge(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    tint: Color
) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = tint.copy(alpha = 0.1f)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(13.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = tint,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}
