package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.PageEntity
import com.example.security.VaultSecurityManager
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun DocumentDetailReorderSheet(
    pages: List<PageEntity>,
    onMovePage: (Int, Int) -> Unit,
    onRotatePagesBatch: (List<PageEntity>) -> Unit,
    onDeletePagesBatch: (List<PageEntity>) -> Unit,
    onDismiss: () -> Unit
) {
    var selectedPageIds by remember(pages) { mutableStateOf(emptySet<Long>()) }
    var showBatchDeleteConfirm by remember { mutableStateOf(false) }
    val selectedPages = remember(pages, selectedPageIds) {
        pages.filter { it.id in selectedPageIds }
    }
    val allSelected = pages.isNotEmpty() && selectedPageIds.size == pages.size

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Sayfa Sırasını Düzenle", style = MaterialTheme.typography.titleLarge)
                TextButton(
                    onClick = {
                        selectedPageIds = if (allSelected) emptySet() else pages.map { it.id }.toSet()
                    },
                    modifier = Modifier.testTag("detail_reorder_select_all")
                ) {
                    Text(if (allSelected) "Temizle" else "Tümünü Seç")
                }
            }
            if (selectedPages.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${selectedPages.size} seçili",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(
                        onClick = {
                            onRotatePagesBatch(selectedPages)
                            selectedPageIds = emptySet()
                        },
                        modifier = Modifier.testTag("detail_reorder_batch_rotate")
                    ) {
                        Text("+90° Döndür")
                    }
                    TextButton(
                        onClick = { showBatchDeleteConfirm = true },
                        modifier = Modifier.testTag("detail_reorder_batch_delete")
                    ) {
                        Text("Sil", color = MaterialTheme.colorScheme.error)
                    }
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.height(320.dp)
            ) {
                itemsIndexed(pages, key = { _, p -> p.id }) { idx, page ->
                    val isSelected = page.id in selectedPageIds
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(
                            width = if (isSelected) 1.5.dp else 1.dp,
                            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                        ),
                        color = if (isSelected) {
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f)
                        } else {
                            MaterialTheme.colorScheme.surface
                        }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 6.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = isSelected,
                                onCheckedChange = { checked ->
                                    selectedPageIds = if (checked) {
                                        selectedPageIds + page.id
                                    } else {
                                        selectedPageIds - page.id
                                    }
                                },
                                modifier = Modifier.testTag("detail_reorder_checkbox_${idx + 1}")
                            )
                            val itemContext = LocalContext.current
                            val thumbPath by produceState<String?>(initialValue = null, page.processedPath) {
                                value = withContext(Dispatchers.IO) {
                                    VaultSecurityManager.resolveReadablePath(itemContext, page.processedPath)
                                }
                            }
                            if (thumbPath != null) {
                                AsyncImage(
                                    model = File(thumbPath!!),
                                    contentDescription = "Sayfa ${idx + 1}",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(width = 44.dp, height = 58.dp)
                                        .clip(RoundedCornerShape(6.dp))
                                )
                            } else {
                                Box(
                                    modifier = Modifier
                                        .size(width = 44.dp, height = 58.dp)
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                text = "Sayfa ${idx + 1}",
                                style = MaterialTheme.typography.titleMedium,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(
                                onClick = { onMovePage(idx, idx - 1) },
                                enabled = idx > 0
                            ) {
                                Icon(Icons.Rounded.ArrowUpward, contentDescription = "Yukarı taşı")
                            }
                            IconButton(
                                onClick = { onMovePage(idx, idx + 1) },
                                enabled = idx < pages.lastIndex
                            ) {
                                Icon(Icons.Rounded.ArrowDownward, contentDescription = "Aşağı taşı")
                            }
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
        }
    }

    if (showBatchDeleteConfirm && selectedPages.isNotEmpty()) {
        val count = selectedPages.size
        AlertDialog(
            onDismissRequest = { showBatchDeleteConfirm = false },
            title = { Text("Seçili sayfaları sil?") },
            text = { Text("$count sayfa bu belgeden kalıcı olarak kaldırılacak.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeletePagesBatch(selectedPages)
                        selectedPageIds = emptySet()
                        showBatchDeleteConfirm = false
                    }
                ) {
                    Text("Sil", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showBatchDeleteConfirm = false }) { Text("İptal") }
            }
        )
    }
}
