package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.InputChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.FolderEntity
import com.example.scanner.DocumentCategory
import com.example.scanner.DocumentWorkflowStatus

fun buildPreSaveDestinationLabel(
    folderName: String?,
    category: DocumentCategory,
    status: DocumentWorkflowStatus,
    isExplicitFolder: Boolean = false,
    autoFolderName: String? = null,
    autoFolderWillCreate: Boolean = false
): String {
    val folderPart = when {
        !folderName.isNullOrBlank() -> "Klasör: $folderName"
        isExplicitFolder -> "Klasörsüz"
        !autoFolderName.isNullOrBlank() && autoFolderWillCreate -> "Oto → $autoFolderName (Yeni)"
        !autoFolderName.isNullOrBlank() -> "Oto → $autoFolderName"
        else -> "Oto Klasör"
    }
    return buildString {
        append(folderPart)
        append(" • ")
        append(category.label)
        if (status != DocumentWorkflowStatus.NONE) {
            append(" • ")
            append(status.label)
        }
    }
}

fun formatBatchCropStatusMessage(snappedCount: Int, totalCount: Int): String {
    if (totalCount <= 0) return "Algılanacak sayfa bulunamadı."
    if (snappedCount <= 0) {
        return "Belirgin kenar bulunamadı, köşeleri elle ayarlayabilirsiniz."
    }
    return if (totalCount == 1) {
        "Sayfa kenarları otomatik hizalandı."
    } else {
        "$snappedCount / $totalCount sayfa için kenarlar hizalandı."
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EnhanceSaveMetadataDialog(
    initialTitle: String,
    category: DocumentCategory,
    targetFolderId: Long?,
    hasExplicitFolderSelection: Boolean,
    targetStatus: DocumentWorkflowStatus,
    tags: List<String>,
    folders: List<FolderEntity>,
    isSuggestingMetadata: Boolean,
    canSuggestMetadata: Boolean,
    allowDestinationEditing: Boolean = true,
    classificationLabel: String = "",
    classificationConfidence: Int = 0,
    classificationRationale: String = "",
    onSuggestMetadata: () -> Unit,
    onTitleConfirm: (String) -> Unit,
    onCategoryChange: (DocumentCategory) -> Unit,
    onFolderSelect: (folderId: Long?, isExplicit: Boolean) -> Unit,
    onStatusChange: (DocumentWorkflowStatus) -> Unit,
    onTagsChange: (List<String>) -> Unit,
    onCreateFolder: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var tempTitle by remember(initialTitle) { mutableStateOf(initialTitle) }
    var newTagText by remember { mutableStateOf("") }
    var showCreateFolderRow by remember { mutableStateOf(false) }
    var newFolderName by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Belge ve Kayıt Bilgileri") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(
                    onClick = onSuggestMetadata,
                    enabled = !isSuggestingMetadata && canSuggestMetadata,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("enhance_dialog_ai_suggest")
                ) {
                    if (isSuggestingMetadata) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("YZ sınıflandırıyor…")
                    } else {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("YZ ile Sınıflandır & Etiketle")
                    }
                }

                if (classificationLabel.isNotBlank() && classificationConfidence > 0) {
                    androidx.compose.material3.Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("enhance_dialog_classification_summary")
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = "YZ Sınıflandırma: $classificationLabel (%$classificationConfidence)",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            if (classificationRationale.isNotBlank()) {
                                Text(
                                    text = classificationRationale,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = tempTitle,
                    onValueChange = { tempTitle = it },
                    label = { Text("Belge Adı") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("enhance_dialog_title_input")
                )

                Text(
                    text = "Kategori",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(DocumentCategory.selectableCategories, key = { it.key }) { cat ->
                        FilterChip(
                            selected = cat == category,
                            onClick = { onCategoryChange(cat) },
                            label = { Text(cat.label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer
                            )
                        )
                    }
                }

                if (allowDestinationEditing) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Hedef Klasör",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        TextButton(
                            onClick = { showCreateFolderRow = !showCreateFolderRow },
                            modifier = Modifier.testTag("enhance_dialog_new_folder_toggle")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CreateNewFolder,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(if (showCreateFolderRow) "Gizle" else "Yeni Klasör")
                        }
                    }

                    AnimatedVisibility(visible = showCreateFolderRow) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            OutlinedTextField(
                                value = newFolderName,
                                onValueChange = { newFolderName = it.take(32) },
                                label = { Text("Klasör adı") },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("enhance_dialog_new_folder_input")
                            )
                            Button(
                                onClick = {
                                    val cleaned = newFolderName.trim()
                                    if (cleaned.isNotEmpty()) {
                                        onCreateFolder(cleaned)
                                        newFolderName = ""
                                        showCreateFolderRow = false
                                    }
                                },
                                enabled = newFolderName.trim().isNotEmpty(),
                                modifier = Modifier.testTag("enhance_dialog_new_folder_create")
                            ) {
                                Text("Oluştur")
                            }
                        }
                    }

                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        item(key = "folder_auto") {
                            FilterChip(
                                selected = !hasExplicitFolderSelection,
                                onClick = { onFolderSelect(null, false) },
                                label = { Text("Otomatik") },
                                modifier = Modifier.testTag("enhance_folder_auto_chip")
                            )
                        }
                        item(key = "folder_none") {
                            FilterChip(
                                selected = hasExplicitFolderSelection && targetFolderId == null,
                                onClick = { onFolderSelect(null, true) },
                                label = { Text("Klasörsüz") },
                                modifier = Modifier.testTag("enhance_folder_root_chip")
                            )
                        }
                        items(folders, key = { it.id }) { folder ->
                            FilterChip(
                                selected = hasExplicitFolderSelection && targetFolderId == folder.id,
                                onClick = { onFolderSelect(folder.id, true) },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Rounded.Folder,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                },
                                label = { Text(folder.name) },
                                modifier = Modifier.testTag("enhance_folder_chip_${folder.id}")
                            )
                        }
                    }

                    Text(
                        text = "İş Akışı Durumu",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(DocumentWorkflowStatus.entries, key = { it.key }) { status ->
                            FilterChip(
                                selected = targetStatus == status,
                                onClick = { onStatusChange(status) },
                                leadingIcon = {
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .clip(CircleShape)
                                            .background(Color(status.colorArgb))
                                    )
                                },
                                label = { Text(status.label) },
                                modifier = Modifier.testTag("enhance_status_chip_${status.key.lowercase()}")
                            )
                        }
                    }
                }

                Text(
                    text = "Etiketler",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold
                )
                if (tags.isNotEmpty()) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        tags.forEach { tag ->
                            InputChip(
                                selected = true,
                                onClick = { onTagsChange(tags.filterNot { it == tag }) },
                                label = { Text("#$tag") },
                                trailingIcon = {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = "$tag etiketini kaldır",
                                        modifier = Modifier.size(16.dp)
                                    )
                                },
                                colors = InputChipDefaults.inputChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer
                                )
                            )
                        }
                    }
                } else {
                    Text(
                        text = "Henüz etiket yok. İsterseniz ekleyin veya YZ Öner'i kullanın.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = newTagText,
                        onValueChange = { newTagText = it },
                        label = { Text("Yeni etiket") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        onClick = {
                            val cleaned = newTagText.trim().replace(",", "")
                            if (cleaned.isNotEmpty()) {
                                onTagsChange((tags + cleaned).distinct())
                                newTagText = ""
                            }
                        },
                        enabled = newTagText.trim().isNotEmpty(),
                        modifier = Modifier.testTag("enhance_add_tag_button")
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = "Etiket ekle")
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    onTitleConfirm(tempTitle.trim())
                    onDismiss()
                },
                modifier = Modifier.testTag("enhance_dialog_confirm_button")
            ) {
                Text(stringResource(R.string.confirm))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.cancel))
            }
        }
    )
}
