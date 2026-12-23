package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.scanner.AiMeetingMinutesResult
import com.example.scanner.MeetingActionItem

/**
 * Replaces [oldName] globally across speakerTranscript segments and matching attendees,
 * preserving order and avoiding duplicate attendee entries.
 */
fun renameMeetingSpeaker(
    result: AiMeetingMinutesResult,
    oldName: String,
    newName: String
): AiMeetingMinutesResult {
    val cleanOld = oldName.trim()
    val cleanNew = newName.trim()
    if (cleanOld.isEmpty() || cleanNew.isEmpty() || cleanOld == cleanNew) return result

    val updatedTranscript = result.speakerTranscript.map { seg ->
        if (seg.speaker.trim() == cleanOld) seg.copy(speaker = cleanNew) else seg
    }
    val updatedAttendees = result.attendees
        .map { person ->
            if (person.trim().equals(cleanOld, ignoreCase = true)) cleanNew else person
        }
        .distinctBy { it.trim().lowercase() }

    return result.copy(
        speakerTranscript = updatedTranscript,
        attendees = updatedAttendees
    )
}

/**
 * Remaps completed action item indices after removing the item at [removedIndex].
 */
fun remapCompletedIndicesAfterRemoval(
    completedIndices: Set<Int>,
    removedIndex: Int
): Set<Int> = completedIndices.mapNotNull { idx ->
    when {
        idx == removedIndex -> null
        idx > removedIndex -> idx - 1
        else -> idx
    }
}.toSet()

fun updateMeetingDecision(
    result: AiMeetingMinutesResult,
    index: Int,
    newText: String
): AiMeetingMinutesResult {
    val clean = newText.trim()
    if (clean.isEmpty() || index !in result.decisions.indices) return result
    val updated = result.decisions.toMutableList().apply { this[index] = clean }
    return result.copy(decisions = updated)
}

fun addMeetingDecision(
    result: AiMeetingMinutesResult,
    text: String
): AiMeetingMinutesResult {
    val clean = text.trim()
    if (clean.isEmpty()) return result
    return result.copy(decisions = result.decisions + clean)
}

fun removeMeetingDecision(
    result: AiMeetingMinutesResult,
    index: Int
): AiMeetingMinutesResult {
    if (index !in result.decisions.indices) return result
    return result.copy(decisions = result.decisions.filterIndexed { i, _ -> i != index })
}

@Composable
fun EditMeetingHeaderDialog(
    result: AiMeetingMinutesResult,
    onDismiss: () -> Unit,
    onSave: (title: String, summary: String, nextMeetingDate: String) -> Unit
) {
    var title by remember(result.title) { mutableStateOf(result.title) }
    var summary by remember(result.summary) { mutableStateOf(result.summary) }
    var nextDate by remember(result.nextMeetingDate) { mutableStateOf(result.nextMeetingDate) }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(20.dp),
        title = { Text("Toplantı Bilgilerini Düzenle", fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Toplantı Başlığı") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("meeting_edit_title_input")
                )
                OutlinedTextField(
                    value = summary,
                    onValueChange = { summary = it },
                    label = { Text("Özet") },
                    minLines = 3,
                    maxLines = 6,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("meeting_edit_summary_input")
                )
                OutlinedTextField(
                    value = nextDate,
                    onValueChange = { nextDate = it },
                    label = { Text("Sonraki Toplantı Tarihi (isteğe bağlı)") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("meeting_edit_next_date_input")
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("İptal") }
        },
        confirmButton = {
            Button(
                onClick = { onSave(title.trim().ifBlank { result.title }, summary.trim(), nextDate.trim()) },
                enabled = title.isNotBlank(),
                modifier = Modifier.testTag("meeting_edit_header_save_button")
            ) { Text("Kaydet") }
        }
    )
}

@Composable
fun EditMeetingDecisionDialog(
    initialText: String,
    isNew: Boolean,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit,
    onDelete: (() -> Unit)? = null
) {
    var text by remember(initialText) { mutableStateOf(initialText) }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(20.dp),
        title = {
            Text(
                text = if (isNew) "Yeni Karar Ekle" else "Kararı Düzenle",
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    label = { Text("Karar metni") },
                    minLines = 2,
                    maxLines = 5,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("meeting_edit_decision_input")
                )
                if (!isNew && onDelete != null) {
                    TextButton(
                        onClick = onDelete,
                        modifier = Modifier.testTag("meeting_edit_decision_delete_button")
                    ) {
                        Text("Kararı Sil", color = MaterialTheme.colorScheme.error)
                    }
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("İptal") }
        },
        confirmButton = {
            Button(
                onClick = { onSave(text.trim()) },
                enabled = text.isNotBlank(),
                modifier = Modifier.testTag("meeting_edit_decision_save_button")
            ) { Text(if (isNew) "Ekle" else "Kaydet") }
        }
    )
}

@Composable
fun EditMeetingActionItemDialog(
    initialItem: MeetingActionItem,
    isNew: Boolean,
    onDismiss: () -> Unit,
    onSave: (MeetingActionItem) -> Unit,
    onDelete: (() -> Unit)? = null
) {
    var task by remember(initialItem) { mutableStateOf(initialItem.task) }
    var owner by remember(initialItem) { mutableStateOf(initialItem.owner) }
    var dueDate by remember(initialItem) { mutableStateOf(initialItem.dueDate) }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(20.dp),
        title = {
            Text(
                text = if (isNew) "Yeni Görev Ekle" else "Görevi Düzenle",
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = task,
                    onValueChange = { task = it },
                    label = { Text("Görev") },
                    minLines = 2,
                    maxLines = 4,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("meeting_edit_action_task_input")
                )
                OutlinedTextField(
                    value = owner,
                    onValueChange = { owner = it },
                    label = { Text("Sorumlu") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("meeting_edit_action_owner_input")
                )
                OutlinedTextField(
                    value = dueDate,
                    onValueChange = { dueDate = it },
                    label = { Text("Tarih / Termin") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("meeting_edit_action_due_input")
                )
                if (!isNew && onDelete != null) {
                    TextButton(
                        onClick = onDelete,
                        modifier = Modifier.testTag("meeting_edit_action_delete_button")
                    ) {
                        Text("Görevi Sil", color = MaterialTheme.colorScheme.error)
                    }
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("İptal") }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        MeetingActionItem(
                            task = task.trim(),
                            owner = owner.trim(),
                            dueDate = dueDate.trim()
                        )
                    )
                },
                enabled = task.isNotBlank(),
                modifier = Modifier.testTag("meeting_edit_action_save_button")
            ) { Text(if (isNew) "Ekle" else "Kaydet") }
        }
    )
}

@Composable
fun RenameMeetingSpeakerDialog(
    currentName: String,
    segmentCount: Int,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit
) {
    var name by remember(currentName) { mutableStateOf(currentName) }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(20.dp),
        title = { Text("Konuşmacı Adını Değiştir", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Bu konuşmacının $segmentCount bölümdeki ve katılımcı listesindeki adı birlikte güncellenir.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Yeni konuşmacı adı") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("meeting_edit_speaker_input")
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("İptal") }
        },
        confirmButton = {
            Button(
                onClick = { onSave(name.trim()) },
                enabled = name.isNotBlank(),
                modifier = Modifier.testTag("meeting_edit_speaker_save_button")
            ) { Text("Uygula") }
        }
    )
}
