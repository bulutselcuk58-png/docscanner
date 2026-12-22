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
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Handshake
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.NoteAdd
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.scanner.SavedMeetingRecord
import kotlinx.coroutines.delay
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
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val accent = Color(0xFF7C3AED)
    var searchQuery by remember { mutableStateOf("") }
    var elapsedSeconds by remember { mutableIntStateOf(0) }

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
        val q = searchQuery.trim().lowercase(Locale("tr", "TR"))
        records.filter { rec ->
            val matchesQuery = q.isEmpty() ||
                rec.title.lowercase(Locale("tr", "TR")).contains(q) ||
                rec.result.summary.lowercase(Locale("tr", "TR")).contains(q) ||
                rec.result.decisions.any { it.lowercase(Locale("tr", "TR")).contains(q) } ||
                rec.result.attendees.any { it.lowercase(Locale("tr", "TR")).contains(q) }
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

    val dateFmt = remember { SimpleDateFormat("d MMM yyyy, HH:mm", Locale("tr", "TR")) }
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
            Column(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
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
                    color = if (isRecording) Color(0xFFFEE2E2) else accent.copy(alpha = 0.09f),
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
                                    else micPermLauncher.launch(Manifest.permission.RECORD_AUDIO)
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
                                    onClick = { audioPicker.launch(arrayOf("audio/*")) },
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
                                    Icon(Icons.Rounded.NoteAdd, contentDescription = null, modifier = Modifier.size(18.dp))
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
                        placeholder = { Text("Tutanak, karar veya katılımcı ara…") },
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
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = Color(0xFF0F766E).copy(alpha = 0.09f),
                            border = BorderStroke(1.dp, Color(0xFF0F766E).copy(alpha = 0.28f)),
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
                                    tint = Color(0xFF0F766E),
                                    modifier = Modifier.size(22.dp)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Açık Görevleri Tek PDF Yap",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF0F766E)
                                    )
                                    Text(
                                        text = "Tüm tutanaklardaki $totalOpenMeetingTasks açık görev yazdırılabilir kontrol listesine aktarılır.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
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

                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                if (!rec.audioFilePath.isNullOrBlank()) {
                                    RecordMetaBadge(
                                        icon = Icons.Rounded.GraphicEq,
                                        label = "Ses Kaydı",
                                        tint = Color(0xFF0369A1)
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
                                        tint = Color(0xFF0F766E)
                                    )
                                }
                                if (rec.result.actionItems.isNotEmpty()) {
                                    val totalTasks = rec.result.actionItems.size
                                    val doneTasks = rec.result.actionItems.indices.count { it in rec.completedActionIndices }
                                    val allDone = doneTasks == totalTasks
                                    RecordMetaBadge(
                                        icon = if (allDone) Icons.Rounded.CheckCircle else Icons.Rounded.Checklist,
                                        label = if (allDone) "$totalTasks/$totalTasks tamamlandı" else "$doneTasks/$totalTasks görev",
                                        tint = if (allDone) Color(0xFF15803D) else Color(0xFFD97706)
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
