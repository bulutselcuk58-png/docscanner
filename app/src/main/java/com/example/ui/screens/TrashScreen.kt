package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.RestoreFromTrash
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.SelectAll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.DocumentWithPages
import com.example.scanner.DocumentCategory
import com.example.ui.components.TrashExpirationFilter
import com.example.ui.components.TrashSearchAndFilterBar
import com.example.ui.components.filterTrashedDocuments
import java.io.File
import kotlin.math.max

private const val MILLIS_PER_DAY = 24L * 60L * 60L * 1000L
const val TRASH_RETENTION_DAYS = 30

/**
 * Pure helper computing remaining retention days before automatic trash cleanup.
 */
fun computeTrashDaysRemaining(
    deletedAtMs: Long,
    nowMs: Long,
    retentionDays: Int = TRASH_RETENTION_DAYS
): Int {
    val safeRetentionMs = retentionDays.coerceAtLeast(1) * MILLIS_PER_DAY
    val elapsed = (nowMs - deletedAtMs).coerceAtLeast(0L)
    val remainingMs = (safeRetentionMs - elapsed).coerceAtLeast(0L)
    return max(1, ((remainingMs + MILLIS_PER_DAY - 1L) / MILLIS_PER_DAY).toInt())
        .coerceAtMost(retentionDays.coerceAtLeast(1))
}

/**
 * Pure helper formatting a concise Turkish countdown label for a trashed document.
 */
fun formatTrashRemainingLabel(daysLeft: Int): String = when {
    daysLeft <= 1 -> "Son gün • Yarın silinir"
    else -> "$daysLeft gün kaldı"
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TrashScreen(
    trashedDocuments: List<DocumentWithPages>,
    retentionDays: Int = TRASH_RETENTION_DAYS,
    onRestore: (Long) -> Unit,
    onDeleteForever: (DocumentWithPages) -> Unit,
    onEmptyTrash: () -> Unit,
    onRestoreBatch: (Set<Long>) -> Unit = { ids -> ids.forEach(onRestore) },
    onDeleteForeverBatch: (List<DocumentWithPages>) -> Unit = { docs -> docs.forEach(onDeleteForever) },
    onBack: () -> Unit
) {
    var showEmptyConfirm by remember { mutableStateOf(false) }
    var showBatchDeleteConfirm by remember { mutableStateOf(false) }
    var pendingDeleteDoc by remember { mutableStateOf<DocumentWithPages?>(null) }
    var isSelectionMode by remember { mutableStateOf(false) }
    var selectedIds by remember { mutableStateOf(emptySet<Long>()) }
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf(DocumentCategory.ALL) }
    var expirationFilter by remember { mutableStateOf(TrashExpirationFilter.ALL) }

    // Keep selection clean when items disappear
    LaunchedEffect(trashedDocuments) {
        val validIds = trashedDocuments.map { it.document.id }.toSet()
        val pruned = selectedIds.intersect(validIds)
        if (pruned != selectedIds) selectedIds = pruned
        if (trashedDocuments.isEmpty()) {
            isSelectionMode = false
            selectedIds = emptySet()
        }
    }

    BackHandler {
        if (isSelectionMode) {
            isSelectionMode = false
            selectedIds = emptySet()
        } else {
            onBack()
        }
    }

    val nowMs = remember(trashedDocuments) { System.currentTimeMillis() }
    val hasActiveFilters = searchQuery.isNotBlank() ||
        selectedCategory != DocumentCategory.ALL ||
        expirationFilter != TrashExpirationFilter.ALL
    val filteredTrashedDocuments = remember(
        trashedDocuments,
        searchQuery,
        selectedCategory,
        expirationFilter,
        retentionDays,
        nowMs
    ) {
        filterTrashedDocuments(
            docs = trashedDocuments,
            query = searchQuery,
            selectedCategory = selectedCategory,
            expirationFilter = expirationFilter,
            retentionDays = retentionDays,
            nowMs = nowMs
        )
    }

    val allSelected = filteredTrashedDocuments.isNotEmpty() && selectedIds.size == filteredTrashedDocuments.size
    val selectedDocs = remember(trashedDocuments, selectedIds) {
        trashedDocuments.filter { it.document.id in selectedIds }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface),
                navigationIcon = {
                    IconButton(
                        onClick = {
                            if (isSelectionMode) {
                                isSelectionMode = false
                                selectedIds = emptySet()
                            } else {
                                onBack()
                            }
                        },
                        modifier = Modifier.testTag("trash_back_button")
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Geri")
                    }
                },
                title = {
                    Column {
                        Text(
                            text = if (isSelectionMode) "${selectedIds.size} seçili" else "Çöp Kutusu",
                            style = MaterialTheme.typography.titleLarge
                        )
                        Text(
                            text = "Silinen belgeler $retentionDays gün sonra otomatik temizlenir",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                },
                actions = {
                    if (trashedDocuments.isNotEmpty()) {
                        if (isSelectionMode) {
                            IconButton(
                                onClick = {
                                    selectedIds = if (allSelected) {
                                        emptySet()
                                    } else {
                                        filteredTrashedDocuments.map { it.document.id }.toSet()
                                    }
                                },
                                modifier = Modifier.testTag("trash_select_all_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.SelectAll,
                                    contentDescription = if (allSelected) "Seçimi temizle" else "Tümünü seç",
                                    tint = if (allSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        } else {
                            TextButton(
                                onClick = {
                                    isSelectionMode = true
                                    selectedIds = emptySet()
                                },
                                modifier = Modifier.testTag("trash_toggle_select_button")
                            ) {
                                Text("Seç")
                            }
                            TextButton(
                                onClick = { showEmptyConfirm = true },
                                modifier = Modifier.testTag("trash_empty_button")
                            ) {
                                Text("Boşalt", color = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }
            )
        },
        bottomBar = {
            if (isSelectionMode && selectedIds.isNotEmpty()) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    tonalElevation = 3.dp,
                    shadowElevation = 6.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .testTag("trash_batch_action_bar")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Button(
                            onClick = {
                                val idsToRestore = selectedIds
                                onRestoreBatch(idsToRestore)
                                isSelectionMode = false
                                selectedIds = emptySet()
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("trash_batch_restore_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.RestoreFromTrash,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Geri Yükle (${selectedIds.size})", maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = { showBatchDeleteConfirm = true },
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.6f)),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("trash_batch_delete_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteForever,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Sil (${selectedIds.size})", maxLines = 1)
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        if (trashedDocuments.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.outline,
                        modifier = Modifier.size(64.dp)
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "Çöp kutusu boş",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Sildiğiniz belgeler burada $retentionDays gün güvenle saklanır.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = 12.dp,
                    bottom = if (isSelectionMode && selectedIds.isNotEmpty()) 96.dp else 20.dp
                ),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                item(key = "trash_search_filter_bar") {
                    TrashSearchAndFilterBar(
                        query = searchQuery,
                        selectedCategory = selectedCategory,
                        expirationFilter = expirationFilter,
                        shownCount = filteredTrashedDocuments.size,
                        totalCount = trashedDocuments.size,
                        hasActiveFilters = hasActiveFilters,
                        onQueryChange = { searchQuery = it },
                        onSelectCategory = { selectedCategory = it },
                        onSelectExpiration = { expirationFilter = it },
                        onResetFilters = {
                            searchQuery = ""
                            selectedCategory = DocumentCategory.ALL
                            expirationFilter = TrashExpirationFilter.ALL
                        }
                    )
                }

                if (!isSelectionMode) {
                    item(key = "trash_quick_summary") {
                        val urgentCount = trashedDocuments.count {
                            val del = it.document.deletedAt ?: nowMs
                            computeTrashDaysRemaining(del, nowMs, retentionDays = retentionDays) <= 5
                        }
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (urgentCount > 0) {
                                MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.45f)
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerLow
                            },
                            border = BorderStroke(
                                1.dp,
                                if (urgentCount > 0) {
                                    MaterialTheme.colorScheme.error.copy(alpha = 0.25f)
                                } else {
                                    MaterialTheme.colorScheme.outlineVariant
                                }
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("trash_summary_banner")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = if (urgentCount > 0) {
                                        "${trashedDocuments.size} belge • $urgentCount tanesi yakında silinecek"
                                    } else {
                                        "${trashedDocuments.size} belge çöp kutusunda"
                                    },
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (urgentCount > 0) {
                                        MaterialTheme.colorScheme.onErrorContainer
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                    modifier = Modifier.weight(1f)
                                )
                                TextButton(
                                    onClick = {
                                        isSelectionMode = true
                                        selectedIds = filteredTrashedDocuments.map { it.document.id }.toSet()
                                    },
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                    modifier = Modifier.testTag("trash_restore_all_shortcut")
                                ) {
                                    Text("Tümünü Seç", style = MaterialTheme.typography.labelMedium)
                                }
                            }
                        }
                    }
                }

                if (filteredTrashedDocuments.isEmpty()) {
                    item(key = "trash_filtered_empty") {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 24.dp)
                                .testTag("trash_filtered_empty_state")
                        ) {
                            Column(
                                modifier = Modifier.padding(20.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "Filtrelerle eşleşen silinmiş belge yok",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                                TextButton(
                                    onClick = {
                                        searchQuery = ""
                                        selectedCategory = DocumentCategory.ALL
                                        expirationFilter = TrashExpirationFilter.ALL
                                    }
                                ) {
                                    Text("Tümünü göster")
                                }
                            }
                        }
                    }
                }

                items(filteredTrashedDocuments, key = { it.document.id }) { doc ->
                    val deletedAt = doc.document.deletedAt ?: nowMs
                    val daysLeft = computeTrashDaysRemaining(deletedAt, nowMs, retentionDays = retentionDays)
                    val isSelected = doc.document.id in selectedIds
                    val badgeBg = when {
                        daysLeft <= 5 -> MaterialTheme.colorScheme.errorContainer
                        daysLeft <= 12 -> MaterialTheme.colorScheme.tertiaryContainer
                        else -> MaterialTheme.colorScheme.surfaceContainerHigh
                    }
                    val badgeFg = when {
                        daysLeft <= 5 -> MaterialTheme.colorScheme.onErrorContainer
                        daysLeft <= 12 -> MaterialTheme.colorScheme.onTertiaryContainer
                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                    }

                    val toggleSelection: () -> Unit = {
                        selectedIds = if (isSelected) {
                            selectedIds - doc.document.id
                        } else {
                            selectedIds + doc.document.id
                        }
                        if (!isSelectionMode) isSelectionMode = true
                    }

                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (isSelected) {
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f)
                        } else {
                            MaterialTheme.colorScheme.surface
                        },
                        border = BorderStroke(
                            width = if (isSelected) 1.5.dp else 1.dp,
                            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(enabled = isSelectionMode) { toggleSelection() }
                            .testTag("trash_item_${doc.document.id}")
                    ) {
                        Row(
                            modifier = Modifier.padding(
                                start = if (isSelectionMode) 4.dp else 10.dp,
                                end = 4.dp,
                                top = 10.dp,
                                bottom = 10.dp
                            ),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (isSelectionMode) {
                                Checkbox(
                                    checked = isSelected,
                                    onCheckedChange = { toggleSelection() },
                                    modifier = Modifier.testTag("trash_select_${doc.document.id}")
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .size(width = 48.dp, height = 64.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(MaterialTheme.colorScheme.surfaceContainerLow),
                                contentAlignment = Alignment.Center
                            ) {
                                val cover = doc.coverPath
                                if (cover != null && File(cover).exists()) {
                                    AsyncImage(
                                        model = File(cover),
                                        contentDescription = doc.document.title,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                } else {
                                    Icon(Icons.Rounded.Description, contentDescription = null)
                                }
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = doc.document.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = "${doc.pages.size} sayfa",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Surface(
                                        shape = RoundedCornerShape(999.dp),
                                        color = badgeBg,
                                        modifier = Modifier.testTag("trash_days_badge_${doc.document.id}")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Schedule,
                                                contentDescription = null,
                                                tint = badgeFg,
                                                modifier = Modifier.size(12.dp)
                                            )
                                            Text(
                                                text = formatTrashRemainingLabel(daysLeft),
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.SemiBold,
                                                color = badgeFg,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }
                            }
                            if (!isSelectionMode) {
                                IconButton(
                                    onClick = { onRestore(doc.document.id) },
                                    modifier = Modifier.testTag("trash_restore_${doc.document.id}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.RestoreFromTrash,
                                        contentDescription = "Geri yükle",
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                                IconButton(
                                    onClick = { pendingDeleteDoc = doc },
                                    modifier = Modifier.testTag("trash_delete_forever_${doc.document.id}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.DeleteForever,
                                        contentDescription = "Kalıcı sil",
                                        tint = MaterialTheme.colorScheme.error
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showEmptyConfirm) {
        AlertDialog(
            onDismissRequest = { showEmptyConfirm = false },
            title = { Text("Çöp kutusunu boşalt?") },
            text = { Text("Buradaki ${trashedDocuments.size} belge cihazdan kalıcı olarak silinecek ve geri alınamayacak.") },
            confirmButton = {
                TextButton(onClick = {
                    showEmptyConfirm = false
                    onEmptyTrash()
                }) { Text("Kalıcı Sil", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { showEmptyConfirm = false }) { Text("İptal") }
            }
        )
    }

    if (showBatchDeleteConfirm && selectedDocs.isNotEmpty()) {
        AlertDialog(
            onDismissRequest = { showBatchDeleteConfirm = false },
            title = { Text("Seçili belgeler kalıcı silinsin mi?") },
            text = { Text("Seçili ${selectedDocs.size} belge cihazdan kalıcı olarak silinecek ve geri alınamayacak.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showBatchDeleteConfirm = false
                        onDeleteForeverBatch(selectedDocs)
                        isSelectionMode = false
                        selectedIds = emptySet()
                    },
                    modifier = Modifier.testTag("trash_confirm_batch_delete_button")
                ) { Text("Kalıcı Sil", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { showBatchDeleteConfirm = false }) { Text("İptal") }
            }
        )
    }

    pendingDeleteDoc?.let { target ->
        AlertDialog(
            onDismissRequest = { pendingDeleteDoc = null },
            title = { Text("Kalıcı olarak sil?") },
            text = { Text("\"${target.document.title}\" geri getirilemeyecek şekilde silinecek.") },
            confirmButton = {
                TextButton(onClick = {
                    onDeleteForever(target)
                    pendingDeleteDoc = null
                }) { Text("Kalıcı Sil", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteDoc = null }) { Text("İptal") }
            }
        )
    }
}
