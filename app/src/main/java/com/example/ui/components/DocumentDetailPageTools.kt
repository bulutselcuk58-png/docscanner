package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.CallSplit
import androidx.compose.material.icons.automirrored.rounded.DriveFileMove
import androidx.compose.material.icons.automirrored.rounded.RotateRight
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.BorderColor
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Crop
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Draw
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.NoteAlt
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import kotlinx.coroutines.delay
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
import com.example.data.PageEntity
import com.example.scanner.DocumentCategory
import com.example.scanner.DocumentWorkflowStatus
import com.example.scanner.RelatedDocumentsHelper
import com.example.security.VaultSecurityManager
import androidx.compose.runtime.produceState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

fun shouldUseTwoPaneDetailLayout(availableWidthDp: Int): Boolean = availableWidthDp >= 840

fun buildSelectedPagesSummary(selectedCount: Int, totalPages: Int): String {
    val safeTotal = totalPages.coerceAtLeast(0)
    val safeSel = selectedCount.coerceIn(0, safeTotal)
    return if (safeTotal > 0) "$safeSel / $safeTotal sayfa seçili" else "$safeSel sayfa seçili"
}

@Composable
fun DetailBatchPageToolbar(
    selectedCount: Int,
    totalPages: Int,
    onSelectAllToggle: () -> Unit,
    onRotateSelected: () -> Unit,
    onShareSelectedPdf: () -> Unit,
    onSplitSelectedPages: () -> Unit,
    onDeleteSelected: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val allSelected = totalPages > 0 && selectedCount >= totalPages
    val canSplit = selectedCount in 1 until totalPages
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        tonalElevation = 4.dp,
        shadowElevation = 6.dp,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
            .fillMaxWidth()
            .testTag("detail_page_batch_toolbar")
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 12.dp, end = 4.dp, top = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Text(
                            text = buildSelectedPagesSummary(selectedCount, totalPages),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                    TextButton(
                        onClick = onSelectAllToggle,
                        modifier = Modifier.testTag("detail_batch_select_all_btn")
                    ) {
                        Text(if (allSelected) "Temizle" else "Tümünü Seç")
                    }
                }
                IconButton(
                    onClick = onClose,
                    modifier = Modifier.testTag("detail_batch_close_btn")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Çoklu sayfa seçimini kapat"
                    )
                }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
            LazyRow(
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                item(key = "rotate") {
                    AssistChip(
                        onClick = onRotateSelected,
                        enabled = selectedCount > 0,
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.RotateRight,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        label = { Text("+90° Döndür") },
                        modifier = Modifier.testTag("detail_batch_rotate_btn")
                    )
                }
                item(key = "pdf") {
                    AssistChip(
                        onClick = onShareSelectedPdf,
                        enabled = selectedCount > 0,
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.PictureAsPdf,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        label = { Text("PDF Paylaş") },
                        modifier = Modifier.testTag("detail_batch_share_pdf_btn")
                    )
                }
                item(key = "split") {
                    AssistChip(
                        onClick = onSplitSelectedPages,
                        enabled = canSplit,
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.CallSplit,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        label = { Text("Yeni Belgeye Ayır") },
                        modifier = Modifier.testTag("detail_batch_split_btn")
                    )
                }
                item(key = "delete") {
                    AssistChip(
                        onClick = onDeleteSelected,
                        enabled = selectedCount > 0,
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        label = {
                            Text(
                                text = "Sil",
                                color = MaterialTheme.colorScheme.error
                            )
                        },
                        colors = AssistChipDefaults.assistChipColors(
                            labelColor = MaterialTheme.colorScheme.error
                        ),
                        modifier = Modifier.testTag("detail_batch_delete_btn")
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DetailInspectorSidePane(
    docWithPages: DocumentWithPages,
    currentPage: PageEntity?,
    currentPageIndex: Int,
    workflowStatus: DocumentWorkflowStatus,
    isInlineOcrBusy: Boolean,
    isBookmarked: Boolean,
    allDocuments: List<DocumentWithPages>,
    onToggleBookmark: () -> Unit,
    onRunInlinePageOcr: (PageEntity) -> Unit,
    onCopyOcrText: () -> Unit,
    onToggleOcrSearch: () -> Unit,
    onRotatePage: (PageEntity) -> Unit,
    onEditPage: (PageEntity) -> Unit,
    onAnnotatePage: (PageEntity) -> Unit,
    onSignPage: (PageEntity) -> Unit,
    onCleanShadows: (PageEntity) -> Unit,
    onOpenNotesSheet: () -> Unit,
    onOpenMetadataDialog: () -> Unit,
    onOpenRelatedDocument: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val pages = docWithPages.sortedPages
    val category = DocumentCategory.fromKey(docWithPages.document.categoryKey)
    val extractedText = docWithPages.document.extractedText.trim()
    val relatedMatches = remember(docWithPages.document.id, allDocuments) {
        RelatedDocumentsHelper.findRelated(docWithPages, allDocuments)
    }

    Surface(
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
            .fillMaxHeight()
            .testTag("detail_tablet_inspector_pane")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Belge Denetçisi",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${category.label} • ${pages.size} sayfa",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                TextButton(
                    onClick = onOpenMetadataDialog,
                    modifier = Modifier.testTag("detail_inspector_edit_meta_btn")
                ) {
                    Text("Düzenle")
                }
            }

            if (workflowStatus != DocumentWorkflowStatus.NONE || docWithPages.document.tagList.isNotEmpty()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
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
                    docWithPages.document.tagList.take(5).forEach { tag ->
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

            if (currentPage != null) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Aktif Sayfa ${currentPageIndex + 1}/${pages.size}",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    IconButton(
                        onClick = onToggleBookmark,
                        modifier = Modifier.testTag("detail_inspector_bookmark_btn")
                    ) {
                        Icon(
                            imageVector = if (isBookmarked) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                            contentDescription = if (isBookmarked) "Yer imini kaldır" else "Yer imi ekle",
                            tint = if (isBookmarked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    AssistChip(
                        onClick = { onRotatePage(currentPage) },
                        leadingIcon = { Icon(Icons.AutoMirrored.Rounded.RotateRight, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        label = { Text("+90° Döndür") },
                        modifier = Modifier.testTag("detail_inspector_rotate_btn")
                    )
                    AssistChip(
                        onClick = { onEditPage(currentPage) },
                        leadingIcon = { Icon(Icons.Rounded.Crop, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        label = { Text("Kırp & Filtre") },
                        modifier = Modifier.testTag("detail_inspector_edit_btn")
                    )
                    AssistChip(
                        onClick = { onAnnotatePage(currentPage) },
                        leadingIcon = { Icon(Icons.Rounded.BorderColor, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        label = { Text("İşaretle") },
                        modifier = Modifier.testTag("detail_inspector_annotate_btn")
                    )
                    AssistChip(
                        onClick = { onSignPage(currentPage) },
                        leadingIcon = { Icon(Icons.Rounded.Draw, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        label = { Text("İmzala") },
                        modifier = Modifier.testTag("detail_inspector_sign_btn")
                    )
                    AssistChip(
                        onClick = { onCleanShadows(currentPage) },
                        leadingIcon = { Icon(Icons.Rounded.CleaningServices, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        label = { Text("Gölge Temizle") },
                        modifier = Modifier.testTag("detail_inspector_shadow_btn")
                    )
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Text(
                    text = "Sayfa OCR & Metin",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = { onRunInlinePageOcr(currentPage) },
                        enabled = !isInlineOcrBusy,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("detail_inspector_inline_ocr_btn")
                    ) {
                        if (isInlineOcrBusy) {
                            CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(16.dp))
                        } else {
                            Icon(Icons.Rounded.TextFields, contentDescription = null, modifier = Modifier.size(16.dp))
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (isInlineOcrBusy) "Okunuyor…" else "Sayfayı OCR Oku")
                    }
                    if (extractedText.isNotEmpty()) {
                        var copiedJustNow by remember { mutableStateOf(false) }
                        LaunchedEffect(copiedJustNow) {
                            if (copiedJustNow) {
                                delay(1600)
                                copiedJustNow = false
                            }
                        }
                        IconButton(
                            onClick = {
                                onCopyOcrText()
                                copiedJustNow = true
                            },
                            modifier = Modifier.testTag("detail_inspector_copy_ocr_btn")
                        ) {
                            Icon(
                                imageVector = if (copiedJustNow) Icons.Rounded.Check else Icons.Rounded.ContentCopy,
                                contentDescription = if (copiedJustNow) "Kopyalandı" else "OCR metnini kopyala",
                                tint = if (copiedJustNow) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (extractedText.isNotEmpty()) {
                        val detectedLang = remember(extractedText) {
                            com.example.scanner.OnDeviceOcrEngine.detectLanguageHeuristic(extractedText)
                        }
                        val langBadge = remember(detectedLang) {
                            if (detectedLang.displayNameTr != "Belirlenemedi") {
                                com.example.scanner.OnDeviceOcrEngine.formatLanguageBadge(detectedLang)
                            } else ""
                        }
                        if (langBadge.isNotBlank()) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                                modifier = Modifier.testTag("detail_inspector_ocr_language_badge")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Language,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Text(
                                        text = langBadge,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                }
                            }
                        }
                        Text(
                            text = extractedText.take(420) + if (extractedText.length > 420) "…" else "",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 8,
                            overflow = TextOverflow.Ellipsis
                        )
                    } else {
                        Text(
                            text = "Bu belge için henüz OCR metni çıkarılmamış.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        TextButton(
                            onClick = onToggleOcrSearch,
                            modifier = Modifier.testTag("detail_inspector_search_ocr_btn")
                        ) {
                            Icon(Icons.Rounded.Search, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Metinde Ara")
                        }
                        TextButton(
                            onClick = onOpenNotesSheet,
                            modifier = Modifier.testTag("detail_inspector_notes_btn")
                        ) {
                            Icon(Icons.Rounded.NoteAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Tümünü Aç")
                        }
                    }
                }
            }

            if (relatedMatches.isNotEmpty()) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Text(
                    text = "İlişkili Belgeler",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
                relatedMatches.take(4).forEach { match ->
                    val relDoc = match.docWithPages
                    val ctx = LocalContext.current
                    val thumbPath by produceState<String?>(initialValue = null, relDoc.coverPath) {
                        value = relDoc.coverPath?.let { path ->
                            withContext(Dispatchers.IO) {
                                VaultSecurityManager.resolveReadablePath(ctx, path)
                            }
                        }
                    }
                    Surface(
                        onClick = { onOpenRelatedDocument(relDoc.document.id) },
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .testTag("detail_inspector_related_${relDoc.document.id}")
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            if (thumbPath != null) {
                                AsyncImage(
                                    model = File(thumbPath!!),
                                    contentDescription = relDoc.document.title,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(width = 36.dp, height = 48.dp)
                                        .clip(RoundedCornerShape(6.dp))
                                )
                            } else {
                                Box(
                                    modifier = Modifier
                                        .size(width = 36.dp, height = 48.dp)
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(MaterialTheme.colorScheme.primaryContainer),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Description,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = relDoc.document.title,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${match.reason} • ${relDoc.pages.size} sayfa",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun QuickMetadataDialog(
    initialCategory: DocumentCategory,
    initialTags: List<String>,
    initialNotes: String,
    onCopyNotes: (String) -> Unit,
    onSave: (DocumentCategory, List<String>, String) -> Unit,
    onDismiss: () -> Unit
) {
    var selectedCategory by remember(initialCategory) { mutableStateOf(initialCategory) }
    var selectedTags by remember(initialTags) { mutableStateOf(initialTags.toSet()) }
    var customTag by remember { mutableStateOf("") }
    var notesDraft by remember(initialNotes) { mutableStateOf(initialNotes) }
    val presetTags = remember { listOf("Acil", "Ödendi", "Muhasebe", "Resmi", "Arşiv") }
    val tagChoices = remember(selectedTags) { (presetTags + selectedTags).distinct() }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Hızlı Belge Düzenle") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("Kategori", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    DocumentCategory.selectableCategories.forEach { cat ->
                        FilterChip(
                            selected = selectedCategory == cat,
                            onClick = { selectedCategory = cat },
                            label = { Text(cat.label) },
                            modifier = Modifier.testTag("quick_meta_cat_${cat.key.lowercase()}")
                        )
                    }
                }
                HorizontalDivider()
                Text("Etiketler", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = customTag,
                        onValueChange = { customTag = it },
                        placeholder = { Text("Etiket ekle…") },
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("quick_meta_tag_input")
                    )
                    TextButton(
                        onClick = {
                            val clean = customTag.trim().replace(",", "")
                            if (clean.isNotEmpty()) {
                                selectedTags = selectedTags + clean
                                customTag = ""
                            }
                        },
                        enabled = customTag.isNotBlank(),
                        modifier = Modifier.testTag("quick_meta_tag_add_btn")
                    ) { Text("Ekle") }
                }
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    tagChoices.forEach { tag ->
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
                HorizontalDivider()
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Notlar / OCR Metni", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                    if (notesDraft.isNotBlank()) {
                        TextButton(
                            onClick = { onCopyNotes(notesDraft) },
                            modifier = Modifier.testTag("quick_meta_copy_notes_btn")
                        ) {
                            Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Kopyala")
                        }
                    }
                }
                OutlinedTextField(
                    value = notesDraft,
                    onValueChange = { notesDraft = it },
                    placeholder = { Text("Kısa not veya OCR metni…") },
                    minLines = 3,
                    maxLines = 6,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("quick_meta_notes_input")
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val pending = customTag.trim().replace(",", "")
                    val finalTags = if (pending.isNotEmpty()) (selectedTags + pending).toList() else selectedTags.toList()
                    onSave(selectedCategory, finalTags, notesDraft)
                },
                modifier = Modifier.testTag("quick_meta_save_button")
            ) { Text("Kaydet") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("İptal") }
        }
    )
}

@Composable
fun PageTransferDocumentDialog(
    pageNumber: Int,
    candidateDocuments: List<DocumentWithPages>,
    onConfirm: (targetDocId: Long, move: Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    var moveMode by remember { mutableStateOf(true) }
    var searchFilter by remember { mutableStateOf("") }
    val filtered = remember(candidateDocuments, searchFilter) {
        val q = searchFilter.trim()
        if (q.isEmpty()) candidateDocuments
        else candidateDocuments.filter {
            matchesDocumentTurkishQuery(
                title = it.document.title,
                extractedText = "",
                tags = it.document.tags,
                merchant = it.document.receiptMerchant,
                query = q,
                ocrOnly = false
            )
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Sayfa $pageNumber Başka Belgeye") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = moveMode,
                        onClick = { moveMode = true },
                        label = { Text("Taşı") },
                        modifier = Modifier.testTag("page_transfer_mode_move")
                    )
                    FilterChip(
                        selected = !moveMode,
                        onClick = { moveMode = false },
                        label = { Text("Kopyala") },
                        modifier = Modifier.testTag("page_transfer_mode_copy")
                    )
                }
                Text(
                    text = if (moveMode) {
                        "Sayfa bu belgeden çıkarılıp seçilen belgenin sonuna eklenir."
                    } else {
                        "Sayfanın bağımsız bir kopyası seçilen belgenin sonuna eklenir."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (candidateDocuments.size > 4) {
                    OutlinedTextField(
                        value = searchFilter,
                        onValueChange = { searchFilter = it },
                        placeholder = { Text("Hedef belge ara…") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("page_transfer_search_input")
                    )
                }
                if (filtered.isEmpty()) {
                    Text(
                        text = if (candidateDocuments.isEmpty()) {
                            "Aktarım yapılacak başka belge yok."
                        } else {
                            "Eşleşen belge bulunamadı."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(220.dp)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        filtered.forEach { target ->
                            Surface(
                                onClick = { onConfirm(target.document.id, moveMode) },
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .minimumInteractiveComponentSize()
                                    .testTag("page_transfer_target_${target.document.id}")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Description,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = target.document.title,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Medium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${DocumentCategory.fromKey(target.document.categoryKey).label} • ${target.pages.size} sayfa",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.DriveFileMove,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TagsEditorDialog(
    initialTags: List<String>,
    onSave: (List<String>) -> Unit,
    onDismiss: () -> Unit
) {
    val presetTags = listOf("Acil", "Ödendi", "Muhasebe", "Resmi", "Arşiv")
    var selectedTags by remember { mutableStateOf(initialTags.toSet()) }
    var customInput by remember { mutableStateOf("") }

    val allOptions = remember(selectedTags) {
        (presetTags + selectedTags).distinct()
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Belge Etiketleri") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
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
                            .testTag("tags_custom_input")
                    )
                    TextButton(
                        onClick = {
                            val clean = customInput.trim().replace(",", "")
                            if (clean.isNotEmpty()) {
                                selectedTags = selectedTags + clean
                                customInput = ""
                            }
                        },
                        enabled = customInput.isNotBlank(),
                        modifier = Modifier.testTag("tags_add_button")
                    ) { Text("Ekle") }
                }
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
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
                            label = { Text("#$tag") },
                            modifier = Modifier.testTag("tag_chip_${tag.lowercase()}")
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
                modifier = Modifier.testTag("tags_save_button")
            ) { Text("Kaydet") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("İptal") }
        }
    )
}
