package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.DriveFileMove
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.DriveFileRenameOutline
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Tag
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.data.DocumentWithPages
import com.example.data.FolderEntity
import com.example.scanner.AiOrganizeSuggestion
import com.example.scanner.DocumentCategory
import com.example.scanner.DocumentWorkflowStatus
import com.example.scanner.FOLDER_COLOR_PALETTE
import com.example.scanner.OnDeviceOcrEngine
import com.example.ui.components.GridCardMultiPageThumbnailStrip
import com.example.ui.components.buildHighlightedTitleAnnotatedString
import com.example.ui.components.resolveGridSearchSnippet
import com.example.ui.theme.FavoriteGold
import com.example.viewmodel.FilesAiOrganizeUiState
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

internal data class DuplicateDocGroup(
    val id: String,
    val reason: String,
    val docs: List<DocumentWithPages>
)

private val DUPLICATE_TITLE_SUFFIX_REGEX = Regex("\\s*(?:\\(\\d+\\)|_\\d+|-\\s*kopya|kopya)$", RegexOption.IGNORE_CASE)
private val NON_ALNUM_TR_REGEX = Regex("[^a-z0-9çğıöşü]+")

private fun normalizeDuplicateTitle(raw: String): String {
    var s = raw.trim().lowercase(Locale.forLanguageTag("tr-TR"))
    s = DUPLICATE_TITLE_SUFFIX_REGEX.replace(s, "").trim()
    s = NON_ALNUM_TR_REGEX.replace(s, " ").trim()
    return s
}

private fun extractDuplicateTokens(text: String): Set<String> {
    if (text.isBlank()) return emptySet()
    return NON_ALNUM_TR_REGEX
        .replace(text.lowercase(Locale.forLanguageTag("tr-TR")), " ")
        .split(' ')
        .asSequence()
        .filter { it.length >= 3 }
        .take(120)
        .toSet()
}

private fun jaccardSimilarity(a: Set<String>, b: Set<String>): Float {
    if (a.isEmpty() || b.isEmpty()) return 0f
    val inter = a.count { it in b }
    if (inter == 0) return 0f
    val union = a.size + b.size - inter
    return if (union > 0) inter.toFloat() / union.toFloat() else 0f
}

internal fun findDuplicateDocumentGroups(docs: List<DocumentWithPages>): List<DuplicateDocGroup> {
    if (docs.size < 2) return emptyList()
    val n = docs.size
    val parent = IntArray(n) { it }
    val reasons = HashMap<Int, String>()

    fun find(x: Int): Int {
        var cur = x
        while (parent[cur] != cur) {
            parent[cur] = parent[parent[cur]]
            cur = parent[cur]
        }
        return cur
    }

    fun union(a: Int, b: Int, reason: String) {
        val ra = find(a)
        val rb = find(b)
        if (ra != rb) {
            parent[rb] = ra
            if (!reasons.containsKey(ra)) reasons[ra] = reason
        }
    }

    val normTitles = docs.map { normalizeDuplicateTitle(it.document.title) }
    val tokenSets = docs.map { extractDuplicateTokens(it.document.extractedText) }

    for (i in 0 until n) {
        for (j in i + 1 until n) {
            val d1 = docs[i]
            val d2 = docs[j]
            val t1 = normTitles[i]
            val t2 = normTitles[j]

            val titleMatch = t1.length >= 4 && t1 == t2
            val sameReceipt = d1.document.receiptMerchant.isNotBlank() &&
                d1.document.receiptMerchant.equals(d2.document.receiptMerchant, ignoreCase = true) &&
                d1.document.receiptTotal.isNotBlank() &&
                d1.document.receiptTotal == d2.document.receiptTotal &&
                (d1.document.receiptDate.isBlank() || d1.document.receiptDate == d2.document.receiptDate)
            val ocrSim = if (d1.pages.size == d2.pages.size && tokenSets[i].size >= 6 && tokenSets[j].size >= 6) {
                jaccardSimilarity(tokenSets[i], tokenSets[j])
            } else {
                0f
            }

            when {
                sameReceipt -> union(i, j, "Aynı satıcı ve fatura tutarı")
                ocrSim >= 0.72f -> union(i, j, "OCR metni %${(ocrSim * 100).toInt()} eşleşiyor")
                titleMatch -> union(i, j, "Aynı veya benzer başlık")
            }
        }
    }

    val clusters = (0 until n).groupBy { find(it) }
    return clusters.entries
        .filter { it.value.size >= 2 }
        .map { (root, indices) ->
            val groupDocs = indices.map { docs[it] }.sortedByDescending { it.document.updatedAt }
            DuplicateDocGroup(
                id = "dup_${groupDocs.first().document.id}_${groupDocs.size}",
                reason = reasons[root] ?: "Benzer belge",
                docs = groupDocs
            )
        }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun FilesAiOrganizeDialog(
    state: FilesAiOrganizeUiState,
    onToggleSuggestion: (Long) -> Unit,
    onUpdateTitle: (Long, String) -> Unit,
    onRetry: () -> Unit,
    onApply: () -> Unit,
    onDismiss: () -> Unit
) {
    val selectedCount = state.suggestions.count { it.isSelected }
    AlertDialog(
        onDismissRequest = { if (!state.isApplying) onDismiss() },
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text("YZ Otomatik Adlandır & Klasörle", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }
        },
        text = {
            when {
                state.isLoading -> {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CircularProgressIndicator()
                        Text(
                            text = "Belgeler taranıyor; standart ad, etiket ve klasör önerileri hazırlanıyor…",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                state.errorMessage != null && state.suggestions.isEmpty() -> {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(state.errorMessage, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                        OutlinedButton(
                            onClick = onRetry,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Tekrar Dene")
                        }
                    }
                }
                else -> {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(360.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(state.suggestions, key = { it.documentId }) { item ->
                            AiOrganizeSuggestionCard(
                                item = item,
                                onToggle = { onToggleSuggestion(item.documentId) },
                                onTitleChange = { onUpdateTitle(item.documentId, it) }
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            if (!state.isLoading && state.suggestions.isNotEmpty()) {
                Button(
                    onClick = onApply,
                    enabled = selectedCount > 0 && !state.isApplying,
                    modifier = Modifier.testTag("files_ai_organize_apply_button")
                ) {
                    if (state.isApplying) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                        Spacer(Modifier.width(8.dp))
                    }
                    Text("Seçilenleri Uygula ($selectedCount)")
                }
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                enabled = !state.isApplying,
                modifier = Modifier.testTag("files_ai_organize_dismiss_button")
            ) {
                Text("Kapat")
            }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AiOrganizeSuggestionCard(
    item: AiOrganizeSuggestion,
    onToggle: () -> Unit,
    onTitleChange: (String) -> Unit
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (item.isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.28f) else MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(
            1.dp,
            if (item.isSelected) MaterialTheme.colorScheme.primary.copy(alpha = 0.45f) else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(
                    checked = item.isSelected,
                    onCheckedChange = { onToggle() },
                    modifier = Modifier.testTag("ai_org_check_${item.documentId}")
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Eski: ${item.originalTitle}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (item.reason.isNotBlank()) {
                        Text(
                            text = item.reason,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
            OutlinedTextField(
                value = item.suggestedTitle,
                onValueChange = onTitleChange,
                label = { Text("Önerilen Başlık") },
                singleLine = true,
                leadingIcon = { Icon(Icons.Rounded.DriveFileRenameOutline, contentDescription = null, modifier = Modifier.size(18.dp)) },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("ai_org_title_${item.documentId}")
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer
                ) {
                    Text(
                        text = item.suggestedCategory.label,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                    )
                }
                if (item.suggestedFolderName.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                    ) {
                        Text(
                            text = "Klasör: ${item.suggestedFolderName}",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                        )
                    }
                }
                item.suggestedTags.forEach { tag ->
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh
                    ) {
                        Text(
                            text = "#$tag",
                            style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun DuplicateFinderDialog(
    groups: List<DuplicateDocGroup>,
    onOpenDocument: (Long) -> Unit,
    onTrashDuplicates: (List<DocumentWithPages>) -> Unit,
    onMergeGroup: (List<DocumentWithPages>) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Rounded.ContentCopy, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary)
                Text("Çift Belge Bulucu", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }
        },
        text = {
            if (groups.isEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Rounded.CleaningServices, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(40.dp))
                    Text("Çift Belge Bulunmadı", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Text(
                        text = "Arşivinizdeki belgeler benzersiz görünüyor. Başlık, OCR içeriği veya fatura bilgisi eşleşen kopyalar burada listelenir.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(360.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(groups.indices.toList(), key = { groups[it].id }) { idx ->
                        val group = groups[idx]
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = MaterialTheme.colorScheme.tertiaryContainer
                                    ) {
                                        Text(
                                            text = group.reason,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onTertiaryContainer,
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                        )
                                    }
                                    Text(
                                        text = "${group.docs.size} belge",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }

                                group.docs.forEachIndexed { docIdx, dwp ->
                                    Surface(
                                        onClick = { onOpenDocument(dwp.document.id) },
                                        shape = RoundedCornerShape(10.dp),
                                        color = MaterialTheme.colorScheme.surface,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(width = 36.dp, height = 46.dp)
                                                    .clip(RoundedCornerShape(6.dp))
                                                    .background(MaterialTheme.colorScheme.surfaceContainerLow),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                val cov = dwp.coverPath
                                                if (cov != null && File(cov).exists()) {
                                                    AsyncImage(
                                                        model = File(cov),
                                                        contentDescription = dwp.document.title,
                                                        contentScale = ContentScale.Crop,
                                                        modifier = Modifier.fillMaxSize()
                                                    )
                                                } else {
                                                    Icon(Icons.Rounded.Description, contentDescription = null, modifier = Modifier.size(18.dp))
                                                }
                                            }
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = dwp.document.title,
                                                    style = MaterialTheme.typography.labelLarge,
                                                    fontWeight = FontWeight.SemiBold,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                val dateText = SimpleDateFormat("dd MMM HH:mm", Locale.forLanguageTag("tr-TR"))
                                                    .format(Date(dwp.document.updatedAt))
                                                Text(
                                                    text = "${dwp.pages.size} syf • $dateText" + if (docIdx == 0) " • En yeni" else "",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = if (docIdx == 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    OutlinedButton(
                                        onClick = { onMergeGroup(group.docs) },
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("files_duplicate_merge_btn_$idx")
                                    ) {
                                        Text("Birleştir", maxLines = 1, style = MaterialTheme.typography.labelMedium)
                                    }
                                    Button(
                                        onClick = { onTrashDuplicates(group.docs) },
                                        modifier = Modifier
                                            .weight(1.4f)
                                            .testTag("files_duplicate_trash_btn_$idx")
                                    ) {
                                        Text("Kopyaları Çöpe At", maxLines = 1, style = MaterialTheme.typography.labelMedium)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("files_duplicate_close_button")
            ) {
                Text("Kapat")
            }
        }
    )
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun FolderChip(
    label: String,
    selected: Boolean,
    isPinned: Boolean = false,
    accentColorArgb: Long? = null,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null,
    onOpenOptions: (() -> Unit)? = null
) {
    val accentColor = accentColorArgb?.let { Color(it) }
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = when {
            selected -> accentColor ?: MaterialTheme.colorScheme.primary
            accentColor != null -> accentColor.copy(alpha = 0.08f)
            else -> MaterialTheme.colorScheme.surface
        },
        border = if (selected) null else BorderStroke(
            width = if (accentColor != null) 1.2.dp else 1.dp,
            color = accentColor?.copy(alpha = 0.45f) ?: MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            )
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (isPinned) {
                Icon(
                    imageVector = Icons.Rounded.PushPin,
                    contentDescription = "Sabitli klasör",
                    tint = if (selected) MaterialTheme.colorScheme.onPrimary else (accentColor ?: MaterialTheme.colorScheme.primary),
                    modifier = Modifier.size(14.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
            }
            if (accentColor != null && !selected) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(accentColor)
                )
                Spacer(modifier = Modifier.width(6.dp))
            } else {
                Icon(
                    imageVector = Icons.Rounded.Folder,
                    contentDescription = null,
                    tint = if (selected) MaterialTheme.colorScheme.onPrimary else (accentColor ?: MaterialTheme.colorScheme.primary),
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
            )
            if (onOpenOptions != null && selected) {
                Spacer(modifier = Modifier.width(6.dp))
                Icon(
                    imageVector = Icons.Rounded.Tune,
                    contentDescription = "Klasör seçenekleri",
                    tint = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier
                        .size(16.dp)
                        .clickable { onOpenOptions() }
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun FileGridCard(
    doc: DocumentWithPages,
    workflowStatus: DocumentWorkflowStatus = DocumentWorkflowStatus.NONE,
    searchQuery: String = "",
    searchOcrOnly: Boolean = false,
    isCompactGrid: Boolean = false,
    isSelectionMode: Boolean,
    isSelected: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit = {},
    onTagClick: (String) -> Unit = {},
    onMoveToFolder: () -> Unit = {},
    onEditTags: () -> Unit = {},
    onQuickPreview: (Int) -> Unit = {},
    onTogglePin: () -> Unit = {},
    onSharePdf: () -> Unit = {},
    onDelete: () -> Unit = {}
) {
    var menuExpanded by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val category = DocumentCategory.fromKey(doc.document.categoryKey)
    val cover = doc.coverPath

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("files_grid_card_${doc.document.id}")
    ) {
        if (doc.pages.size > 1) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
                modifier = Modifier
                    .matchParentSize()
                    .padding(start = 3.dp, end = 3.dp, top = 4.dp)
            ) {}
        }
        Card(
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(
                width = if (isSelected || doc.document.isPinned) 1.5.dp else 1.dp,
                color = when {
                    isSelected -> MaterialTheme.colorScheme.primary
                    doc.document.isPinned -> MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)
                    else -> MaterialTheme.colorScheme.outlineVariant
                }
            ),
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = if (doc.pages.size > 1) 3.dp else 0.dp)
                .clip(RoundedCornerShape(14.dp))
                .combinedClickable(
                    onClick = onClick,
                    onLongClick = onLongClick
                )
        ) {
            Column {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(if (isCompactGrid) 0.76f else 0.8f)
                        .background(MaterialTheme.colorScheme.surfaceContainerLow)
                ) {
                    if (cover != null && File(cover).exists()) {
                        AsyncImage(
                            model = ImageRequest.Builder(context)
                                .data(File(cover))
                                .crossfade(true)
                                .build(),
                            contentDescription = doc.document.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Description,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.outline,
                                modifier = Modifier.size(if (isCompactGrid) 28.dp else 36.dp)
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .height(44.dp)
                            .background(
                                Brush.verticalGradient(
                                    listOf(Color.Transparent, Color.Black.copy(alpha = 0.48f))
                                )
                            )
                    )

                    if (!isCompactGrid) {
                        Surface(
                            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.90f),
                            shape = RoundedCornerShape(7.dp),
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .padding(6.dp)
                        ) {
                            Text(
                                text = category.label,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }

                    if (isSelectionMode) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(8.dp)
                                .size(26.dp)
                                .clip(CircleShape)
                                .background(if (isSelected) MaterialTheme.colorScheme.primary else Color.Black.copy(alpha = 0.45f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = "Seçili",
                                tint = Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    } else {
                        Row(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(2.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (doc.document.isPinned) {
                                Box(
                                    modifier = Modifier
                                        .size(22.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.9f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.PushPin,
                                        contentDescription = "Sabitlenmiş",
                                        tint = MaterialTheme.colorScheme.onPrimary,
                                        modifier = Modifier.size(13.dp)
                                    )
                                }
                            }
                            if (doc.document.isFavorite) {
                                Icon(
                                    imageVector = Icons.Rounded.Star,
                                    contentDescription = "Favori",
                                    tint = FavoriteGold,
                                    modifier = Modifier
                                        .padding(start = 2.dp)
                                        .size(16.dp)
                                )
                            }
                            IconButton(
                                onClick = { onQuickPreview(0) },
                                modifier = Modifier.testTag("files_grid_preview_${doc.document.id}")
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(26.dp)
                                        .clip(CircleShape)
                                        .background(Color.Black.copy(alpha = 0.52f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.ZoomIn,
                                        contentDescription = "Küçük resim önizleme",
                                        tint = Color.White,
                                        modifier = Modifier.size(15.dp)
                                    )
                                }
                            }
                        }
                    }

                    if (!isCompactGrid && doc.sortedPages.size > 1) {
                        GridCardMultiPageThumbnailStrip(
                            doc = doc,
                            onOpenPreview = { onQuickPreview(0) },
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(6.dp)
                        )
                    } else if (doc.document.extractedText.isNotBlank()) {
                        val ocrBadge = remember(doc.document.extractedText) {
                            OnDeviceOcrEngine.formatCompactOcrBadge(doc.document.extractedText)
                        }
                        Surface(
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.88f),
                            shape = RoundedCornerShape(6.dp),
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(6.dp)
                        ) {
                            Text(
                                text = ocrBadge,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                            )
                        }
                    }

                    Surface(
                        color = Color.Black.copy(alpha = 0.65f),
                        shape = RoundedCornerShape(6.dp),
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(6.dp)
                    ) {
                        Text(
                            text = "${doc.pages.size} syf",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }

                Column(
                    modifier = Modifier.padding(
                        start = if (isCompactGrid) 8.dp else 10.dp,
                        end = 2.dp,
                        top = if (isCompactGrid) 6.dp else 8.dp,
                        bottom = if (isCompactGrid) 8.dp else 10.dp
                    )
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            val highlightedTitle = buildHighlightedTitleAnnotatedString(
                                title = doc.document.title.ifBlank { "Adsız Belge" },
                                query = searchQuery,
                                highlightColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                highlightBg = MaterialTheme.colorScheme.primaryContainer
                            )
                            Text(
                                text = highlightedTitle,
                                style = if (isCompactGrid) MaterialTheme.typography.labelLarge else MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = SimpleDateFormat("dd MMM yyyy", Locale.forLanguageTag("tr-TR"))
                                    .format(Date(doc.document.updatedAt)),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1
                            )
                        }
                        if (!isSelectionMode) {
                            Box {
                                IconButton(
                                    onClick = { menuExpanded = true },
                                    modifier = Modifier.testTag("files_grid_more_${doc.document.id}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.MoreVert,
                                        contentDescription = "Seçenekler",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(19.dp)
                                    )
                                }
                                FileCardActionMenu(
                                    expanded = menuExpanded,
                                    isPinned = doc.document.isPinned,
                                    onDismiss = { menuExpanded = false },
                                    onQuickPreview = {
                                        menuExpanded = false
                                        onQuickPreview(0)
                                    },
                                    onMoveToFolder = {
                                        menuExpanded = false
                                        onMoveToFolder()
                                    },
                                    onEditTags = {
                                        menuExpanded = false
                                        onEditTags()
                                    },
                                    onTogglePin = {
                                        menuExpanded = false
                                        onTogglePin()
                                    },
                                    onSharePdf = {
                                        menuExpanded = false
                                        onSharePdf()
                                    },
                                    onDelete = {
                                        menuExpanded = false
                                        onDelete()
                                    }
                                )
                            }
                        }
                    }
                    if (!isCompactGrid && workflowStatus != DocumentWorkflowStatus.NONE) {
                        val stColor = Color(workflowStatus.colorArgb)
                        Spacer(modifier = Modifier.height(4.dp))
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = stColor.copy(alpha = 0.14f)
                        ) {
                            Text(
                                text = workflowStatus.label,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = stColor,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                    if (!isCompactGrid && doc.document.tagList.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.horizontalScroll(rememberScrollState())
                        ) {
                            doc.document.tagList.take(3).forEach { tag ->
                                Surface(
                                    onClick = { onTagClick(tag) },
                                    shape = RoundedCornerShape(6.dp),
                                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f)
                                ) {
                                    Text(
                                        text = "#$tag",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }
                    }
                    val gridSnippet = resolveGridSearchSnippet(
                        extractedText = doc.document.extractedText,
                        tags = doc.document.tags,
                        merchant = doc.document.receiptMerchant,
                        query = searchQuery,
                        highlightColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        highlightBg = MaterialTheme.colorScheme.primaryContainer,
                        ocrOnly = searchOcrOnly
                    )
                    if (gridSnippet != null) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            shape = RoundedCornerShape(6.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(end = 8.dp)
                        ) {
                            Text(
                                text = gridSnippet,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun FileListRow(
    doc: DocumentWithPages,
    workflowStatus: DocumentWorkflowStatus = DocumentWorkflowStatus.NONE,
    searchQuery: String = "",
    searchOcrOnly: Boolean = false,
    isSelectionMode: Boolean,
    isSelected: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit = {},
    onTagClick: (String) -> Unit = {},
    onMoveToFolder: () -> Unit = {},
    onEditTags: () -> Unit = {},
    onQuickPreview: () -> Unit = {},
    onTogglePin: () -> Unit,
    onSharePdf: () -> Unit,
    onDelete: () -> Unit = {}
) {
    var menuExpanded by remember { mutableStateOf(false) }
    val context = LocalContext.current
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = if (isSelected || doc.document.isPinned) 1.5.dp else 1.dp,
            color = when {
                isSelected -> MaterialTheme.colorScheme.primary
                doc.document.isPinned -> MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)
                else -> MaterialTheme.colorScheme.outlineVariant
            }
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            )
    ) {
        Row(
            modifier = Modifier.padding(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (isSelectionMode) {
                Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = "Seç",
                    tint = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                    modifier = Modifier.padding(end = 10.dp)
                )
            }
            Box(
                modifier = Modifier
                    .size(width = 48.dp, height = 64.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerLow)
                    .clickable(enabled = !isSelectionMode, onClick = onQuickPreview),
                contentAlignment = Alignment.Center
            ) {
                val cover = doc.coverPath
                if (cover != null && File(cover).exists()) {
                    AsyncImage(
                        model = ImageRequest.Builder(context)
                            .data(File(cover))
                            .crossfade(true)
                            .build(),
                        contentDescription = doc.document.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Icon(Icons.Rounded.Description, contentDescription = null)
                }
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                val highlightedRowTitle = buildHighlightedTitleAnnotatedString(
                    title = doc.document.title.ifBlank { "Adsız Belge" },
                    query = searchQuery,
                    highlightColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    highlightBg = MaterialTheme.colorScheme.primaryContainer
                )
                Text(highlightedRowTitle, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                val ocrBadge = remember(doc.document.extractedText) {
                    OnDeviceOcrEngine.formatCompactOcrBadge(doc.document.extractedText)
                }
                Text(
                    text = buildString {
                        append(DocumentCategory.fromKey(doc.document.categoryKey).label)
                        append(" • ")
                        append("${doc.pages.size} sayfa")
                        if (ocrBadge.isNotEmpty()) append(" • $ocrBadge")
                        if (doc.document.watermarkText.isNotBlank()) append(" • Filigran")
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (workflowStatus != DocumentWorkflowStatus.NONE) {
                    val stColor = Color(workflowStatus.colorArgb)
                    Spacer(modifier = Modifier.height(3.dp))
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = stColor.copy(alpha = 0.14f)
                    ) {
                        Text(
                            text = workflowStatus.label,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = stColor,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
                if (doc.document.tagList.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.horizontalScroll(rememberScrollState())
                    ) {
                        doc.document.tagList.take(3).forEach { tag ->
                            Surface(
                                onClick = { onTagClick(tag) },
                                shape = RoundedCornerShape(6.dp),
                                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f)
                            ) {
                                Text(
                                    text = "#$tag",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                }
                val rowSnippet = resolveGridSearchSnippet(
                    extractedText = doc.document.extractedText,
                    tags = doc.document.tags,
                    merchant = doc.document.receiptMerchant,
                    query = searchQuery,
                    highlightColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    highlightBg = MaterialTheme.colorScheme.primaryContainer,
                    ocrOnly = searchOcrOnly
                )
                if (rowSnippet != null) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        shape = RoundedCornerShape(6.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = rowSnippet,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp)
                        )
                    }
                }
            }
            if (!isSelectionMode) {
                IconButton(onClick = onSharePdf) {
                    Icon(Icons.Rounded.PictureAsPdf, contentDescription = "PDF Paylaş", tint = MaterialTheme.colorScheme.primary)
                }
                Box {
                    IconButton(
                        onClick = { menuExpanded = true },
                        modifier = Modifier.testTag("files_row_more_${doc.document.id}")
                    ) {
                        Icon(Icons.Rounded.MoreVert, contentDescription = "Seçenekler")
                    }
                    FileCardActionMenu(
                        expanded = menuExpanded,
                        isPinned = doc.document.isPinned,
                        onDismiss = { menuExpanded = false },
                        onQuickPreview = {
                            menuExpanded = false
                            onQuickPreview()
                        },
                        onMoveToFolder = {
                            menuExpanded = false
                            onMoveToFolder()
                        },
                        onEditTags = {
                            menuExpanded = false
                            onEditTags()
                        },
                        onTogglePin = {
                            menuExpanded = false
                            onTogglePin()
                        },
                        onSharePdf = {
                            menuExpanded = false
                            onSharePdf()
                        },
                        onDelete = {
                            menuExpanded = false
                            onDelete()
                        }
                    )
                }
            }
        }
    }
}

@Composable
internal fun FileCardActionMenu(
    expanded: Boolean,
    isPinned: Boolean,
    onDismiss: () -> Unit,
    onQuickPreview: () -> Unit,
    onMoveToFolder: () -> Unit,
    onEditTags: () -> Unit,
    onTogglePin: () -> Unit,
    onSharePdf: () -> Unit,
    onDelete: () -> Unit
) {
    DropdownMenu(expanded = expanded, onDismissRequest = onDismiss) {
        DropdownMenuItem(
            leadingIcon = { Icon(Icons.Rounded.Visibility, contentDescription = null) },
            text = { Text("Hızlı Önizle") },
            onClick = onQuickPreview
        )
        DropdownMenuItem(
            leadingIcon = { Icon(Icons.AutoMirrored.Rounded.DriveFileMove, contentDescription = null) },
            text = { Text("Klasöre Taşı") },
            onClick = onMoveToFolder
        )
        DropdownMenuItem(
            leadingIcon = { Icon(Icons.Rounded.Tag, contentDescription = null) },
            text = { Text("Etiketleri Düzenle") },
            onClick = onEditTags
        )
        DropdownMenuItem(
            leadingIcon = {
                Icon(
                    imageVector = Icons.Rounded.PushPin,
                    contentDescription = null,
                    tint = if (isPinned) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                )
            },
            text = { Text(if (isPinned) "Sabitlemeyi Kaldır" else "En Üste Sabitle") },
            onClick = onTogglePin
        )
        DropdownMenuItem(
            leadingIcon = { Icon(Icons.Rounded.PictureAsPdf, contentDescription = null) },
            text = { Text("PDF Olarak Paylaş") },
            onClick = onSharePdf
        )
        DropdownMenuItem(
            leadingIcon = {
                Icon(Icons.Rounded.DeleteOutline, contentDescription = null, tint = MaterialTheme.colorScheme.error)
            },
            text = { Text("Sil", color = MaterialTheme.colorScheme.error) },
            onClick = onDelete
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun FileQuickTagsDialog(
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
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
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
                        modifier = Modifier.weight(1f)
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
                }
            ) { Text("Kaydet") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("İptal") }
        }
    )
}

@Composable
internal fun BatchActionPill(
    icon: ImageVector,
    label: String,
    enabled: Boolean,
    tint: Color,
    testTag: String,
    onClick: () -> Unit
) {
    val activeTint = if (enabled) tint else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.35f)
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(14.dp),
        color = if (enabled) tint.copy(alpha = 0.12f) else MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, if (enabled) tint.copy(alpha = 0.25f) else MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.testTag(testTag)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = activeTint,
                modifier = Modifier.size(20.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = activeTint,
                maxLines = 1
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun FolderOptionsDialog(
    folder: FolderEntity,
    isPinned: Boolean,
    currentColorArgb: Long?,
    onTogglePin: () -> Unit,
    onSelectColor: (Long?) -> Unit,
    onRequestDelete: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Folder,
                    contentDescription = null,
                    tint = currentColorArgb?.let { Color(it) } ?: MaterialTheme.colorScheme.primary
                )
                Text(folder.name, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Surface(
                    onClick = onTogglePin,
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("folder_options_pin_toggle")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PushPin,
                            contentDescription = null,
                            tint = if (isPinned) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = if (isPinned) "Üste Sabitlemeyi Kaldır" else "Klasörü Başa Sabitle",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                Text(
                    text = "Klasör Rengi",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = currentColorArgb == null,
                        onClick = { onSelectColor(null) },
                        label = { Text("Varsayılan") },
                        modifier = Modifier.testTag("folder_color_default")
                    )
                    FOLDER_COLOR_PALETTE.forEach { (colorName, argb) ->
                        val c = Color(argb)
                        val selected = currentColorArgb == argb
                        FilterChip(
                            selected = selected,
                            onClick = { onSelectColor(argb) },
                            leadingIcon = {
                                Box(
                                    modifier = Modifier
                                        .size(12.dp)
                                        .clip(CircleShape)
                                        .background(c)
                                )
                            },
                            label = { Text(colorName) },
                            modifier = Modifier.testTag("folder_color_${colorName.lowercase()}")
                        )
                    }
                }

                HorizontalDivider()
                OutlinedButton(
                    onClick = onRequestDelete,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("folder_options_delete_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Klasörü Sil", color = MaterialTheme.colorScheme.error)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Kapat") }
        }
    )
}
