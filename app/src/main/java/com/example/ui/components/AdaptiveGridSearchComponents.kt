package com.example.ui.components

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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.DriveFileMove
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.automirrored.rounded.RotateRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.CheckBox
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.FilterList
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.FolderZip
import androidx.compose.material.icons.rounded.LocalOffer
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.DocumentWithPages
import com.example.data.FolderEntity
import com.example.data.PageEntity
import com.example.data.SavedFilterPreset
import com.example.data.doesSavedFilterPresetMatch
import com.example.data.formatSavedFilterPresetSummary
import com.example.scanner.DateFilter
import com.example.scanner.DocumentCategory
import com.example.scanner.DocumentWorkflowStatus
import com.example.security.VaultSecurityManager
import com.example.ui.theme.FavoriteGold
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Computes responsive grid column count based on user's phone column preference (2 or 3)
 * and the actual available width measured via BoxWithConstraints (supporting phones, foldables, and tablets).
 */
fun computeAdaptiveGridColumns(
    preferredPhoneCols: Int,
    availableWidthDp: Int
): Int {
    val base = if (preferredPhoneCols >= 3) 3 else 2
    return when {
        availableWidthDp >= 840 -> if (base >= 3) 5 else 4
        availableWidthDp >= 600 -> if (base >= 3) 4 else 3
        else -> base
    }
}

/**
 * Computes adaptive grid spacing in dp based on compactness and available container width.
 */
fun computeAdaptiveGridSpacingDp(
    isCompact: Boolean,
    availableWidthDp: Int
): Int = when {
    availableWidthDp >= 600 -> if (isCompact) 12 else 16
    else -> if (isCompact) 8 else 12
}

@Composable
fun CategorySearchGroupBanner(
    group: DocumentCategorySearchGroup,
    testTagPrefix: String = "files",
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f),
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 4.dp, bottom = 2.dp)
            .testTag("${testTagPrefix}_search_group_${group.category.key.lowercase()}")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Category,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = group.category.label,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSecondaryContainer
                )
            }
            Text(
                text = "${group.documents.size} belge",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSecondaryContainer
            )
        }
    }
}

fun shouldUseTwoPaneFilesLayout(availableWidthDp: Int): Boolean = availableWidthDp >= 840

@Composable
fun SearchResultsQuickBatchBar(
    matchCount: Int,
    onSelectAll: (() -> Unit)? = null,
    onMergePdf: () -> Unit,
    onBatchTag: (() -> Unit)? = null,
    onMoveToFolder: (() -> Unit)? = null,
    onExportZip: (() -> Unit)? = null,
    onOpenInFiles: (() -> Unit)? = null,
    testTagPrefix: String = "search_batch",
    modifier: Modifier = Modifier
) {
    if (matchCount <= 0) return
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("${testTagPrefix}_bar")
    ) {
        LazyRow(
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            item(key = "count") {
                Text(
                    text = "$matchCount eşleşme",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(end = 4.dp)
                )
            }
            if (onSelectAll != null) {
                item(key = "select_all") {
                    AssistChip(
                        onClick = onSelectAll,
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.CheckBox,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        label = { Text("Tümünü Seç", style = MaterialTheme.typography.labelSmall) },
                        modifier = Modifier.testTag("${testTagPrefix}_select_all")
                    )
                }
            }
            item(key = "merge_pdf") {
                AssistChip(
                    onClick = onMergePdf,
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.PictureAsPdf,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    label = { Text("PDF Birleştir", style = MaterialTheme.typography.labelSmall) },
                    modifier = Modifier.testTag("${testTagPrefix}_merge_pdf")
                )
            }
            if (onMoveToFolder != null) {
                item(key = "move_folder") {
                    AssistChip(
                        onClick = onMoveToFolder,
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.DriveFileMove,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        label = { Text("Klasöre Taşı", style = MaterialTheme.typography.labelSmall) },
                        modifier = Modifier.testTag("${testTagPrefix}_move_folder")
                    )
                }
            }
            if (onExportZip != null) {
                item(key = "export_zip") {
                    AssistChip(
                        onClick = onExportZip,
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.FolderZip,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        label = { Text("ZIP Paylaş", style = MaterialTheme.typography.labelSmall) },
                        modifier = Modifier.testTag("${testTagPrefix}_export_zip")
                    )
                }
            }
            if (onBatchTag != null) {
                item(key = "batch_tag") {
                    AssistChip(
                        onClick = onBatchTag,
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.LocalOffer,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        label = { Text("Toplu Etiketle", style = MaterialTheme.typography.labelSmall) },
                        modifier = Modifier.testTag("${testTagPrefix}_tag")
                    )
                }
            }
            if (onOpenInFiles != null) {
                item(key = "open_files") {
                    AssistChip(
                        onClick = onOpenInFiles,
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.FolderOpen,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        label = { Text("Klasörlerde Aç", style = MaterialTheme.typography.labelSmall) },
                        modifier = Modifier.testTag("${testTagPrefix}_open_files")
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun QuickBatchTagsDialog(
    targetDocs: List<DocumentWithPages>,
    availableTags: List<String> = emptyList(),
    onApplyTags: (List<String>, Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    var tagsInput by remember { mutableStateOf("") }
    var replaceExisting by remember { mutableStateOf(false) }

    val smartSuggestedTags = remember(targetDocs, availableTags) {
        val tr = Locale.forLanguageTag("tr-TR")
        val combined = targetDocs.joinToString(" ") {
            "${it.document.title} ${DocumentCategory.fromKey(it.document.categoryKey).label} ${it.document.extractedText.take(400)}"
        }.lowercase(tr)
        val yearStr = SimpleDateFormat("yyyy", Locale.US).format(Date())
        buildList {
            if (listOf("fatura", "fiş", "fis", "kdv", "tutar", "toplam").any { it in combined }) add("Fatura")
            if (listOf("vergi", "beyanname", "kdv", "stopaj", "maliye").any { it in combined }) add("Vergi")
            if (listOf("sözleşme", "sozlesme", "kira", "protokol", "taahhüt").any { it in combined }) add("Sözleşme")
            if (listOf("garanti", "servis", "bakım", "bakim").any { it in combined }) add("Garanti")
            if (listOf("kimlik", "pasaport", "ehliyet", "nüfus").any { it in combined }) add("Kimlik")
            if (listOf("imza", "kaşe", "kase", "onay").any { it in combined }) add("İmzalı")
            if (listOf("iban", "dekont", "havale", "eft", "banka").any { it in combined }) add("Banka")
            add(yearStr)
            addAll(availableTags.take(4))
        }.distinct().take(8)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Sonuçlara Toplu Etiket Ata") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "${targetDocs.size} eşleşen belge için etiket yazın veya önerilere dokunun:",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = tagsInput,
                    onValueChange = { tagsInput = it },
                    placeholder = { Text("Örn. Ödendi, 2026, Vergi") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("search_batch_tags_input")
                )
                if (smartSuggestedTags.isNotEmpty()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = "Önerilen Etiketler",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        smartSuggestedTags.forEach { tag ->
                            AssistChip(
                                onClick = {
                                    val parts = tagsInput.split(",")
                                        .map { it.trim() }
                                        .filter { it.isNotEmpty() }
                                        .toMutableList()
                                    if (parts.none { it.equals(tag, ignoreCase = true) }) {
                                        parts.add(tag)
                                    }
                                    tagsInput = parts.joinToString(", ")
                                },
                                label = { Text("#$tag", style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { replaceExisting = !replaceExisting }
                ) {
                    Checkbox(
                        checked = replaceExisting,
                        onCheckedChange = { replaceExisting = it }
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Mevcut etiketlerin üzerine yaz",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val parsed = tagsInput.split(",")
                        .map { it.trim().removePrefix("#").trim() }
                        .filter { it.isNotEmpty() }
                        .distinct()
                    if (parsed.isNotEmpty()) {
                        onApplyTags(parsed, replaceExisting)
                    }
                },
                enabled = tagsInput.isNotBlank(),
                modifier = Modifier.testTag("search_batch_tags_confirm")
            ) {
                Text("Uygula")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("İptal") }
        }
    )
}

@Composable
fun QuickBatchMoveFolderDialog(
    targetDocs: List<DocumentWithPages>,
    folders: List<FolderEntity>,
    onCreateFolder: ((String) -> Unit)? = null,
    onMoveToFolder: (Long?) -> Unit,
    onDismiss: () -> Unit
) {
    var inlineFolderName by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("${targetDocs.size} Belgeyi Klasöre Taşı") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (onCreateFolder != null) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        OutlinedTextField(
                            value = inlineFolderName,
                            onValueChange = { inlineFolderName = it.take(32) },
                            placeholder = { Text("Yeni klasör adı…") },
                            singleLine = true,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("search_move_new_folder_input")
                        )
                        IconButton(
                            onClick = {
                                val clean = inlineFolderName.trim()
                                if (clean.isNotEmpty()) {
                                    onCreateFolder(clean)
                                    inlineFolderName = ""
                                }
                            },
                            enabled = inlineFolderName.isNotBlank(),
                            modifier = Modifier.testTag("search_move_create_folder_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = "Yeni klasör oluştur",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                    HorizontalDivider()
                }
                Surface(
                    onClick = { onMoveToFolder(null) },
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .testTag("search_move_root_folder")
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.Folder, contentDescription = null)
                        Spacer(modifier = Modifier.width(10.dp))
                        Text("Ana Klasör (Klasörsüz)")
                    }
                }
                folders.forEach { folder ->
                    Surface(
                        onClick = { onMoveToFolder(folder.id) },
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .testTag("search_move_folder_${folder.id}")
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Folder,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(folder.name, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("İptal") }
        }
    )
}

@Composable
fun SavedFilterPresetsRow(
    presets: List<SavedFilterPreset>,
    currentQuery: String,
    currentCategory: DocumentCategory,
    currentDateFilter: DateFilter,
    currentFavoritesOnly: Boolean,
    currentSelectedTag: String?,
    currentSearchOcrOnly: Boolean,
    onApplyPreset: (SavedFilterPreset) -> Unit,
    onDeletePreset: (SavedFilterPreset) -> Unit,
    onRequestSavePreset: (() -> Unit)? = null,
    testTagPrefix: String = "saved_filters",
    modifier: Modifier = Modifier
) {
    val hasAnyFilterActive = currentQuery.isNotBlank() ||
        currentCategory != DocumentCategory.ALL ||
        currentDateFilter != DateFilter.ALL ||
        currentFavoritesOnly ||
        !currentSelectedTag.isNullOrBlank() ||
        currentSearchOcrOnly
    val saveAction = if (hasAnyFilterActive) onRequestSavePreset else null
    if (presets.isEmpty() && saveAction == null) return

    LazyRow(
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 2.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .testTag("${testTagPrefix}_row")
    ) {
        if (saveAction != null) {
            item(key = "save_current_preset") {
                AssistChip(
                    onClick = saveAction,
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.BookmarkAdd,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    label = { Text("Filtreyi Kaydet", style = MaterialTheme.typography.labelSmall) },
                    modifier = Modifier.testTag("${testTagPrefix}_save_btn")
                )
            }
        }
        items(presets, key = { it.id }) { preset ->
            val isActive = doesSavedFilterPresetMatch(
                preset = preset,
                query = currentQuery,
                category = currentCategory,
                dateFilter = currentDateFilter,
                favoritesOnly = currentFavoritesOnly,
                selectedTag = currentSelectedTag,
                searchOcrOnly = currentSearchOcrOnly
            )
            InputChip(
                selected = isActive,
                onClick = { onApplyPreset(preset) },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Rounded.FilterList,
                        contentDescription = null,
                        modifier = Modifier.size(15.dp)
                    )
                },
                label = {
                    Text(
                        text = preset.name,
                        style = MaterialTheme.typography.labelSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                trailingIcon = {
                    IconButton(
                        onClick = { onDeletePreset(preset) },
                        modifier = Modifier.testTag("${testTagPrefix}_delete_${preset.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "${preset.name} filtresini sil",
                            modifier = Modifier.size(14.dp)
                        )
                    }
                },
                modifier = Modifier.testTag("${testTagPrefix}_chip_${preset.id}")
            )
        }
    }
}

@Composable
fun SaveFilterPresetDialog(
    query: String,
    category: DocumentCategory,
    dateFilter: DateFilter,
    favoritesOnly: Boolean,
    selectedTag: String?,
    searchOcrOnly: Boolean,
    onSave: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val suggestedName = remember(query, category, dateFilter, favoritesOnly, selectedTag) {
        buildList {
            if (query.isNotBlank()) add(query.trim().take(18))
            if (category != DocumentCategory.ALL) add(category.label)
            if (dateFilter != DateFilter.ALL) add(dateFilter.label)
            if (!selectedTag.isNullOrBlank()) add("#$selectedTag")
            if (favoritesOnly) add("Favoriler")
        }.joinToString(" • ").ifBlank { "Özel Filtre" }.take(36)
    }
    var presetName by remember(suggestedName) { mutableStateOf(suggestedName) }
    val previewSummary = remember(query, category, dateFilter, favoritesOnly, selectedTag, searchOcrOnly) {
        formatSavedFilterPresetSummary(
            SavedFilterPreset(
                id = "preview",
                name = "",
                query = query,
                categoryKey = category.key,
                dateFilter = dateFilter,
                favoritesOnly = favoritesOnly,
                selectedTag = selectedTag,
                searchOcrOnly = searchOcrOnly
            )
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Arama & Filtreyi Kaydet") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Kriterler: $previewSummary",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = presetName,
                    onValueChange = { presetName = it.take(36) },
                    label = { Text("Filtre adı") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("save_filter_preset_name_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(presetName) },
                enabled = presetName.isNotBlank(),
                modifier = Modifier.testTag("save_filter_preset_confirm_btn")
            ) {
                Text("Kaydet")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("İptal") }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FilesTabletPreviewPane(
    document: DocumentWithPages?,
    workflowStatus: DocumentWorkflowStatus,
    onOpenDocument: (Long) -> Unit,
    onSharePdf: (DocumentWithPages) -> Unit,
    onMoveToFolder: (DocumentWithPages) -> Unit,
    onEditTags: (DocumentWithPages) -> Unit,
    onRotatePage: ((PageEntity) -> Unit)? = null,
    onCopyOcrText: (String) -> Unit,
    folderName: String? = null,
    onTogglePin: ((DocumentWithPages) -> Unit)? = null,
    onToggleFavorite: ((DocumentWithPages) -> Unit)? = null,
    onDeleteDocument: ((DocumentWithPages) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        shape = RoundedCornerShape(18.dp),
        modifier = modifier
            .fillMaxHeight()
            .testTag("files_tablet_preview_pane")
    ) {
        if (document == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Description,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.outline,
                        modifier = Modifier.size(44.dp)
                    )
                    Text(
                        text = "Önizlemek için bir belge seçin",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            return@Surface
        }

        val pages = document.sortedPages
        var pageIndex by remember(document.document.id) { mutableIntStateOf(0) }
        LaunchedEffect(pages.size) {
            if (pages.isNotEmpty() && pageIndex >= pages.size) {
                pageIndex = pages.lastIndex
            }
        }
        val activePage = pages.getOrNull(pageIndex)
        val context = LocalContext.current
        val readablePath by produceState<String?>(initialValue = null, activePage?.processedPath) {
            value = activePage?.let { p ->
                withContext(Dispatchers.IO) {
                    VaultSecurityManager.resolveReadablePath(context, p.processedPath)
                }
            }
        }
        val category = DocumentCategory.fromKey(document.document.categoryKey)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = document.document.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    val dateLabel = remember(document.document.updatedAt) {
                        SimpleDateFormat("dd MMM yyyy", Locale.forLanguageTag("tr-TR"))
                            .format(Date(document.document.updatedAt))
                    }
                    Text(
                        text = "${category.label} • ${pages.size} sayfa • $dateLabel",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    if (onTogglePin != null) {
                        IconButton(
                            onClick = { onTogglePin(document) },
                            modifier = Modifier.testTag("files_tablet_pin_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PushPin,
                                contentDescription = if (document.document.isPinned) "Sabitlemeyi kaldır" else "Sabitle",
                                tint = if (document.document.isPinned) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    if (onToggleFavorite != null) {
                        IconButton(
                            onClick = { onToggleFavorite(document) },
                            modifier = Modifier.testTag("files_tablet_favorite_btn")
                        ) {
                            Icon(
                                imageVector = if (document.document.isFavorite) Icons.Rounded.Star else Icons.Rounded.StarOutline,
                                contentDescription = if (document.document.isFavorite) "Favorilerden çıkar" else "Favorilere ekle",
                                tint = if (document.document.isFavorite) FavoriteGold else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Button(
                        onClick = { onOpenDocument(document.document.id) },
                        modifier = Modifier.testTag("files_tablet_open_detail_btn")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Aç")
                    }
                }
            }

            // Preview card + page flipper
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(0.75f),
                    contentAlignment = Alignment.Center
                ) {
                    if (readablePath != null) {
                        AsyncImage(
                            model = File(readablePath!!),
                            contentDescription = "${document.document.title} Sayfa ${pageIndex + 1}",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .fillMaxSize()
                                .clickable { onOpenDocument(document.document.id) }
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.Description,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.outline,
                            modifier = Modifier.size(48.dp)
                        )
                    }
                    if (pages.size > 1) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = MaterialTheme.colorScheme.inverseSurface.copy(alpha = 0.85f),
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(10.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                IconButton(
                                    onClick = { if (pageIndex > 0) pageIndex-- },
                                    enabled = pageIndex > 0,
                                    modifier = Modifier.testTag("files_tablet_prev_page")
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                                        contentDescription = "Önceki sayfa",
                                        tint = MaterialTheme.colorScheme.inverseOnSurface
                                    )
                                }
                                Text(
                                    text = "${pageIndex + 1} / ${pages.size}",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.inverseOnSurface
                                )
                                IconButton(
                                    onClick = { if (pageIndex < pages.lastIndex) pageIndex++ },
                                    enabled = pageIndex < pages.lastIndex,
                                    modifier = Modifier.testTag("files_tablet_next_page")
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                        contentDescription = "Sonraki sayfa",
                                        tint = MaterialTheme.colorScheme.inverseOnSurface
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (!folderName.isNullOrBlank() || document.document.reminderAt != null || workflowStatus != DocumentWorkflowStatus.NONE || document.document.tagList.isNotEmpty()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (!folderName.isNullOrBlank()) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Folder,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = folderName,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Medium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                    document.document.reminderAt?.let { remAt ->
                        val remStr = remember(remAt) {
                            SimpleDateFormat("dd MMM HH:mm", Locale.forLanguageTag("tr-TR")).format(Date(remAt))
                        }
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.tertiaryContainer
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Alarm,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onTertiaryContainer,
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = remStr,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onTertiaryContainer
                                )
                            }
                        }
                    }
                    if (workflowStatus != DocumentWorkflowStatus.NONE) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer
                        ) {
                            Text(
                                text = workflowStatus.label,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                    document.document.tagList.forEach { tag ->
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                        ) {
                            Text(
                                text = "#$tag",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                OutlinedButton(
                    onClick = { onSharePdf(document) },
                    modifier = Modifier.testTag("files_tablet_share_pdf_btn")
                ) {
                    Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("PDF Paylaş")
                }
                if (activePage != null && onRotatePage != null) {
                    OutlinedButton(
                        onClick = { onRotatePage(activePage) },
                        modifier = Modifier.testTag("files_tablet_rotate_btn")
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.RotateRight, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("+90°")
                    }
                }
                OutlinedButton(
                    onClick = { onMoveToFolder(document) },
                    modifier = Modifier.testTag("files_tablet_move_btn")
                ) {
                    Icon(Icons.AutoMirrored.Rounded.DriveFileMove, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Taşı")
                }
                OutlinedButton(
                    onClick = { onEditTags(document) },
                    modifier = Modifier.testTag("files_tablet_tags_btn")
                ) {
                    Icon(Icons.Rounded.LocalOffer, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Etiket")
                }
                if (onDeleteDocument != null) {
                    OutlinedButton(
                        onClick = { onDeleteDocument(document) },
                        modifier = Modifier.testTag("files_tablet_delete_btn")
                    ) {
                        Icon(
                            Icons.Rounded.DeleteOutline,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Sil", color = MaterialTheme.colorScheme.error)
                    }
                }
            }

            val ocr = document.document.extractedText.trim()
            if (ocr.isNotEmpty()) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "OCR Metni",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold
                            )
                            IconButton(
                                onClick = { onCopyOcrText(ocr) },
                                modifier = Modifier.testTag("files_tablet_copy_ocr_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ContentCopy,
                                    contentDescription = "OCR metnini kopyala",
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        Text(
                            text = ocr.take(360) + if (ocr.length > 360) "…" else "",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 7,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

