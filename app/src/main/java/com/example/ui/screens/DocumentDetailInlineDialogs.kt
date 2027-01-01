package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddAPhoto
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.FolderEntity
import com.example.scanner.DocumentCategory

@Composable
internal fun DocumentDetailRenameDialog(
    initialTitle: String,
    currentCategory: DocumentCategory,
    onChangeCategory: (DocumentCategory) -> Unit,
    onConfirmRename: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var tempTitle by remember(initialTitle) { mutableStateOf(initialTitle) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.detail_rename)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = tempTitle,
                    onValueChange = { tempTitle = it },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    itemsIndexed(DocumentCategory.selectableCategories) { _, cat ->
                        FilterChip(
                            selected = cat == currentCategory,
                            onClick = { onChangeCategory(cat) },
                            label = { Text(cat.label) }
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirmRename(tempTitle) }) {
                Text(stringResource(R.string.save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.cancel))
            }
        }
    )
}

@Composable
internal fun DocumentDetailDeleteDocDialog(
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Belgeyi çöp kutusuna taşı?") },
        text = { Text("Bu belge çöp kutusuna taşınacak ve 30 gün içinde geri yüklenebilecek.") },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(stringResource(R.string.detail_delete), color = MaterialTheme.colorScheme.error)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.cancel))
            }
        }
    )
}

@Composable
internal fun DocumentDetailDeletePageDialog(
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.delete_page_confirm_title)) },
        text = { Text(stringResource(R.string.delete_page_confirm_body)) },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(stringResource(R.string.detail_delete), color = MaterialTheme.colorScheme.error)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.cancel))
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun DocumentDetailAddPageSheet(
    onPickCamera: () -> Unit,
    onPickGallery: () -> Unit,
    onPickPdf: () -> Unit,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text("Sayfa Ekle", style = MaterialTheme.typography.titleLarge)
            Spacer(modifier = Modifier.height(4.dp))
            Surface(
                onClick = onPickCamera,
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.AddAPhoto, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(modifier = Modifier.width(12.dp))
                    Text("Kamera ile Tara", style = MaterialTheme.typography.titleMedium)
                }
            }
            Surface(
                onClick = onPickGallery,
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(modifier = Modifier.width(12.dp))
                    Text("Galeriden Görsel Seç", style = MaterialTheme.typography.titleMedium)
                }
            }
            Surface(
                onClick = onPickPdf,
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(modifier = Modifier.width(12.dp))
                    Text("PDF Dosyasından Sayfa Ekle", style = MaterialTheme.typography.titleMedium)
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
        }
    }
}

@Composable
internal fun DocumentDetailWatermarkDialog(
    initialWatermark: String,
    onApply: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var text by remember(initialWatermark) { mutableStateOf(initialWatermark) }
    val presets = listOf("KOPYA", "GİZLİ", "TASLAK", "ONAYLANDI")
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("PDF Filigranı") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    placeholder = { Text("Örn. GİZLİ veya KOPYA") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    itemsIndexed(presets) { _, preset ->
                        FilterChip(
                            selected = text.equals(preset, ignoreCase = true),
                            onClick = { text = preset },
                            label = { Text(preset, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }
                Text(
                    text = "Filigran önizlemede ve dışa aktarılan PDF sayfalarında çapraz olarak görünür.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onApply(text.trim()) }) { Text("Uygula") }
        },
        dismissButton = {
            Row {
                if (initialWatermark.isNotBlank()) {
                    TextButton(onClick = { onApply("") }) {
                        Text("Kaldır", color = MaterialTheme.colorScheme.error)
                    }
                }
                TextButton(onClick = onDismiss) { Text("İptal") }
            }
        }
    )
}

@Composable
internal fun DocumentDetailMoveFolderDialog(
    currentFolderId: Long?,
    folders: List<FolderEntity>,
    onSelectFolder: (Long?) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Klasöre Taşı") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Surface(
                    onClick = { onSelectFolder(null) },
                    shape = RoundedCornerShape(10.dp),
                    color = if (currentFolderId == null) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceContainer
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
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
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceContainer
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Folder, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(folder.name)
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Kapat") }
        }
    )
}

@Composable
internal fun DocumentDetailBatchDeletePagesDialog(
    countToDelete: Int,
    totalPageCount: Int,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("$countToDelete Sayfa Silinsin mi?") },
        text = {
            Text(
                if (countToDelete >= totalPageCount) {
                    "Tüm sayfalar seçili olduğu için bu işlem belgeyi de kaldırır."
                } else {
                    "Seçili $countToDelete sayfa belgeden kalıcı olarak silinecek."
                }
            )
        },
        confirmButton = {
            TextButton(
                onClick = onConfirm,
                modifier = Modifier.testTag("detail_batch_delete_confirm_btn")
            ) {
                Text(stringResource(R.string.detail_delete), color = MaterialTheme.colorScheme.error)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.cancel))
            }
        }
    )
}

@Composable
internal fun DocumentDetailBatchSplitDialog(
    selectedCount: Int,
    baseTitle: String,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var splitTitle by remember(baseTitle) {
        mutableStateOf("$baseTitle (Bölünmüş)")
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("$selectedCount Sayfayı Yeni Belgeye Ayır") },
        text = {
            OutlinedTextField(
                value = splitTitle,
                onValueChange = { splitTitle = it.take(80) },
                label = { Text("Yeni belge başlığı") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("detail_batch_split_title_input")
            )
        },
        confirmButton = {
            TextButton(
                onClick = { onConfirm(splitTitle) },
                enabled = splitTitle.isNotBlank(),
                modifier = Modifier.testTag("detail_batch_split_confirm_btn")
            ) {
                Text("Ayır")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.cancel))
            }
        }
    )
}
