package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.HourglassTop
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.DocumentWithPages
import com.example.data.FolderEntity
import com.example.scanner.CaptureMode
import com.example.scanner.DocumentCategory
import com.example.scanner.DocumentChecklistItem
import com.example.scanner.DocumentWorkflowStatus
import com.example.scanner.DuplicateDocumentGroup
import com.example.scanner.ScanFilter
import com.example.scanner.ScanWorkflowPreset
import com.example.ui.components.filterPresetDescription
import java.util.UUID

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun HomePendingTasksSheet(
    pendingTaskPairs: List<Pair<DocumentWithPages, DocumentChecklistItem>>,
    onToggleChecklistItem: (Long, String) -> Unit,
    onOpenDocument: (Long) -> Unit,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Bekleyen Görevler (${pendingTaskPairs.size})",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Belgelerinizdeki tamamlanmamış kontrol maddeleri",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                TextButton(onClick = onDismiss) { Text("Kapat") }
            }
            HorizontalDivider()
            if (pendingTaskPairs.isEmpty()) {
                Text(
                    text = "Harika! Bekleyen açık görev bulunmuyor.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 12.dp)
                )
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(320.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(pendingTaskPairs, key = { (doc, item) -> "${doc.document.id}_${item.id}" }) { (doc, item) ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 8.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(
                                    checked = item.isDone,
                                    onCheckedChange = { onToggleChecklistItem(doc.document.id, item.id) },
                                    modifier = Modifier.testTag("home_pending_task_check_${item.id}")
                                )
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable {
                                            onDismiss()
                                            onOpenDocument(doc.document.id)
                                        }
                                        .padding(horizontal = 6.dp, vertical = 4.dp)
                                ) {
                                    Text(
                                        text = item.text,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Medium,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = doc.document.title,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        onDismiss()
                                        onOpenDocument(doc.document.id)
                                    }
                                ) {
                                    Icon(imageVector = Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = "Belgeyi aç")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun HomePendingDocsSheet(
    pendingStatusDocs: List<DocumentWithPages>,
    onOpenFilesTab: () -> Unit,
    onOpenDocument: (Long) -> Unit,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Bekleyen Belgeler (${pendingStatusDocs.size})",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "\"Bekliyor\" durum etiketine sahip belgeler",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                TextButton(
                    onClick = {
                        onDismiss()
                        onOpenFilesTab()
                    }
                ) { Text("Dosyalar") }
            }
            HorizontalDivider()
            if (pendingStatusDocs.isEmpty()) {
                Text(
                    text = "\"Bekliyor\" olarak işaretlenmiş belge yok.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 12.dp)
                )
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(300.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(pendingStatusDocs, key = { "pend_${it.document.id}" }) { doc ->
                        Surface(
                            onClick = {
                                onDismiss()
                                onOpenDocument(doc.document.id)
                            },
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("home_pending_doc_item_${doc.document.id}")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.HourglassTop,
                                    contentDescription = null,
                                    tint = Color(DocumentWorkflowStatus.PENDING.colorArgb)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = doc.document.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${DocumentCategory.fromKey(doc.document.categoryKey).label} • ${doc.pages.size} sayfa",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                    contentDescription = "Belgeyi aç",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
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
internal fun HomeDuplicateDocsDialog(
    duplicateGroups: List<DuplicateDocumentGroup>,
    onTrashDuplicateDocuments: (List<DocumentWithPages>) -> Unit,
    onDismiss: () -> Unit
) {
    val docsToTrash = remember(duplicateGroups) {
        duplicateGroups.flatMap { group ->
            val sorted = group.documents.map { it.docWithPages }.sortedByDescending { it.document.createdAt }
            sorted.drop(1)
        }.distinctBy { it.document.id }
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Yinelenen Belgeler (${docsToTrash.size} Kopya)") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Her grupta en yeni tarama korunur; eski kopyalar çöp kutusuna taşınır.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                duplicateGroups.take(6).forEach { group ->
                    val newest = group.documents.map { it.docWithPages }.maxByOrNull { it.document.createdAt }
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Text(
                                text = newest?.document?.title ?: "Benzer Belge Grubu",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${group.documents.size} kopya • ${group.reason}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
                if (duplicateGroups.size > 6) {
                    Text(
                        text = "+${duplicateGroups.size - 6} grup daha",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onTrashDuplicateDocuments(docsToTrash)
                    onDismiss()
                },
                enabled = docsToTrash.isNotEmpty(),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                modifier = Modifier.testTag("home_duplicates_trash_confirm")
            ) {
                Text("En Yeniyi Tut, ${docsToTrash.size} Kopyayı Çöpe At")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Vazgeç") }
        }
    )
}

@Composable
internal fun HomeWorkflowManagerDialog(
    workflowPresets: List<ScanWorkflowPreset>,
    onEditPreset: (ScanWorkflowPreset) -> Unit,
    onDeleteWorkflowPreset: (String) -> Unit,
    onRestoreDefaultWorkflows: () -> Unit,
    onCreateNew: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Özel Tarama İş Akışları") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Tek dokunuşla tarama modu, filtre, kategori, klasör ve durum uygulayan akışları yönetin.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(260.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(workflowPresets, key = { "mgr_wf_${it.id}" }) { preset ->
                        val tint = Color(preset.accentColorArgb)
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = tint.copy(alpha = 0.08f),
                            border = BorderStroke(1.dp, tint.copy(alpha = 0.25f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(text = preset.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    Text(
                                        text = preset.subtitle.ifBlank {
                                            "${preset.captureMode.label} • ${preset.defaultFilter.label} • ${preset.targetCategory.label}"
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                IconButton(onClick = { onEditPreset(preset) }) {
                                    Icon(Icons.Rounded.Edit, contentDescription = "Düzenle")
                                }
                                IconButton(onClick = { onDeleteWorkflowPreset(preset.id) }) {
                                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Sil", tint = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    TextButton(onClick = onRestoreDefaultWorkflows) {
                        Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Varsayılanlar")
                    }
                    TextButton(onClick = onCreateNew) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Yeni Ekle")
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Kapat") }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun WorkflowPresetEditorDialog(
    initial: ScanWorkflowPreset?,
    folders: List<FolderEntity>,
    onDismiss: () -> Unit,
    onSave: (ScanWorkflowPreset) -> Unit
) {
    var name by remember(initial) { mutableStateOf(initial?.name.orEmpty()) }
    var captureMode by remember(initial) { mutableStateOf(initial?.captureMode ?: CaptureMode.SINGLE) }
    var filter by remember(initial) { mutableStateOf(initial?.defaultFilter ?: ScanFilter.VIVID) }
    var category by remember(initial) { mutableStateOf(initial?.targetCategory ?: DocumentCategory.OTHER) }
    var status by remember(initial) { mutableStateOf(initial?.targetStatus ?: DocumentWorkflowStatus.NONE) }
    var folderId by remember(initial) { mutableStateOf(initial?.targetFolderId) }
    var autoTag by remember(initial) { mutableStateOf(initial?.autoTag.orEmpty()) }
    val colorChoices = listOf(0xFF0F766EL, 0xFF4F46E5L, 0xFFD97706L, 0xFF0284C7L, 0xFFDC2626L)
    var accentArgb by remember(initial) { mutableStateOf(initial?.accentColorArgb ?: 0xFF0F766EL) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Yeni Tarama İş Akışı" else "İş Akışını Düzenle") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it.take(36) },
                    label = { Text("İş Akışı Adı (Örn: Vergi Fişi)") },
                    singleLine = true,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("wf_editor_name_input")
                )

                Text("Tarama Modu", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    listOf(CaptureMode.SINGLE, CaptureMode.BATCH, CaptureMode.ID).forEach { mode ->
                        FilterChip(selected = captureMode == mode, onClick = { captureMode = mode }, label = { Text(mode.label) })
                    }
                }

                Text("Otomatik Filtre", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    ScanFilter.entries.forEach { f ->
                        FilterChip(
                            selected = filter == f,
                            onClick = { filter = f },
                            label = { Text(f.label) },
                            modifier = Modifier.testTag("wf_editor_filter_${f.name.lowercase()}")
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("wf_editor_filter_description")
                ) {
                    Text(
                        text = "${filter.label}: ${filterPresetDescription(filter)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }

                Text("Hedef Kategori", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    DocumentCategory.entries.filter { it != DocumentCategory.ALL }.forEach { cat ->
                        FilterChip(selected = category == cat, onClick = { category = cat }, label = { Text(cat.label) })
                    }
                }

                Text("Varsayılan Durum Etiketi", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    DocumentWorkflowStatus.entries.forEach { st ->
                        FilterChip(selected = status == st, onClick = { status = st }, label = { Text(st.label) })
                    }
                }

                if (folders.isNotEmpty()) {
                    Text("Hedef Klasör", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        FilterChip(selected = folderId == null, onClick = { folderId = null }, label = { Text("Otomatik / Yok") })
                        folders.forEach { fld ->
                            FilterChip(selected = folderId == fld.id, onClick = { folderId = fld.id }, label = { Text(fld.name) })
                        }
                    }
                }

                OutlinedTextField(
                    value = autoTag,
                    onValueChange = { autoTag = it.take(28) },
                    label = { Text("Otomatik Etiket (isteğe bağlı)") },
                    singleLine = true,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("Renk:", style = MaterialTheme.typography.labelMedium)
                    colorChoices.forEach { argb ->
                        val selected = accentArgb == argb
                        Surface(
                            onClick = { accentArgb = argb },
                            shape = CircleShape,
                            color = Color(argb),
                            border = if (selected) BorderStroke(2.5.dp, MaterialTheme.colorScheme.onSurface) else null,
                            modifier = Modifier.size(28.dp)
                        ) {}
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = name.isNotBlank(),
                onClick = {
                    val autoSubtitle = buildString {
                        append(captureMode.label)
                        append(" • ")
                        append(filter.label)
                        if (status != DocumentWorkflowStatus.NONE) {
                            append(" • ")
                            append(status.label)
                        }
                    }
                    onSave(
                        ScanWorkflowPreset(
                            id = initial?.id ?: "wf_${UUID.randomUUID().toString().take(8)}",
                            name = name.trim(),
                            subtitle = autoSubtitle,
                            captureMode = captureMode,
                            defaultFilter = filter,
                            targetCategory = category,
                            targetStatus = status,
                            targetFolderId = folderId,
                            autoTag = autoTag.trim(),
                            accentColorArgb = accentArgb,
                            isBuiltIn = false
                        )
                    )
                },
                modifier = Modifier.testTag("wf_editor_save_button")
            ) { Text("Kaydet") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("İptal") }
        }
    )
}

@Composable
internal fun HomeQuickFolderPickerDialog(
    docTitle: String,
    currentFolderId: Long?,
    folders: List<FolderEntity>,
    onCreateFolder: (String) -> Unit,
    onSelectFolder: (Long?) -> Unit,
    onDismiss: () -> Unit
) {
    var newFolderName by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Klasöre Taşı") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = docTitle,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = newFolderName,
                        onValueChange = { newFolderName = it },
                        placeholder = { Text("Yeni klasör…") },
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("home_quick_folder_input")
                    )
                    IconButton(
                        onClick = {
                            val clean = newFolderName.trim()
                            if (clean.isNotEmpty()) {
                                onCreateFolder(clean)
                                newFolderName = ""
                            }
                        },
                        enabled = newFolderName.isNotBlank(),
                        modifier = Modifier.testTag("home_quick_folder_create_btn")
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = "Yeni klasör ekle", tint = MaterialTheme.colorScheme.primary)
                    }
                }
                HorizontalDivider()
                Surface(
                    onClick = { onSelectFolder(null) },
                    shape = RoundedCornerShape(10.dp),
                    color = if (currentFolderId == null) {
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                    } else {
                        MaterialTheme.colorScheme.surfaceContainer
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Folder, contentDescription = null)
                        Spacer(modifier = Modifier.width(10.dp))
                        Text("Ana Klasör (Klasörsüz)")
                    }
                }
                folders.forEach { folder ->
                    Surface(
                        onClick = { onSelectFolder(folder.id) },
                        shape = RoundedCornerShape(10.dp),
                        color = if (currentFolderId == folder.id) {
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                        } else {
                            MaterialTheme.colorScheme.surfaceContainer
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Folder, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(folder.name)
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Kapat") }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun HomeQuickTagsEditorDialog(
    docTitle: String,
    initialTags: List<String>,
    availableTags: List<String>,
    onSave: (List<String>) -> Unit,
    onDismiss: () -> Unit
) {
    val presetTags = remember { listOf("Acil", "Ödendi", "Muhasebe", "Resmi", "Arşiv") }
    var selectedTags by remember(initialTags) { mutableStateOf(initialTags.toSet()) }
    var customInput by remember { mutableStateOf("") }
    val allOptions = remember(selectedTags, availableTags) {
        (presetTags + availableTags + selectedTags).distinct()
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Etiketleri Düzenle") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = docTitle,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = customInput,
                        onValueChange = { customInput = it },
                        placeholder = { Text("Yeni etiket…") },
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("home_quick_tags_input")
                    )
                    TextButton(
                        onClick = {
                            val clean = customInput.trim().replace(",", "")
                            if (clean.isNotEmpty()) {
                                selectedTags = selectedTags + clean
                                customInput = ""
                            }
                        },
                        enabled = customInput.isNotBlank()
                    ) { Text("Ekle") }
                }
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    allOptions.forEach { tag ->
                        val isSel = selectedTags.any { it.equals(tag, ignoreCase = true) }
                        FilterChip(
                            selected = isSel,
                            onClick = {
                                selectedTags = if (isSel) {
                                    selectedTags.filterNot { it.equals(tag, ignoreCase = true) }.toSet()
                                } else {
                                    selectedTags + tag
                                }
                            },
                            label = { Text("#$tag") }
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val pending = customInput.trim().replace(",", "")
                    val finalList = if (pending.isNotEmpty()) (selectedTags + pending).toList() else selectedTags.toList()
                    onSave(finalList)
                },
                modifier = Modifier.testTag("home_quick_tags_save_button")
            ) { Text("Kaydet") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("İptal") }
        }
    )
}
