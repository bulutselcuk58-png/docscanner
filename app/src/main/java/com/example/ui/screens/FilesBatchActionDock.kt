package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.DriveFileMove
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.automirrored.rounded.MergeType
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Summarize
import androidx.compose.material.icons.rounded.Tag
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.DocumentWithPages
import com.example.ui.theme.FavoriteGold

@Composable
internal fun FilesBatchActionDock(
    visible: Boolean,
    documents: List<DocumentWithPages>,
    displayedDocuments: List<DocumentWithPages>,
    selectedIds: Set<Long>,
    isAutoTagging: Boolean,
    onUpdateSelection: (Set<Long>) -> Unit,
    onCloseSelectionMode: () -> Unit,
    onSmartAutoTag: (List<DocumentWithPages>) -> Unit,
    onBatchToggleFavorite: (List<DocumentWithPages>) -> Unit,
    onBatchTogglePin: (List<DocumentWithPages>) -> Unit,
    onBatchCatalogPdf: (List<DocumentWithPages>) -> Unit,
    onRunAiOrganize: (List<DocumentWithPages>) -> Unit,
    onOpenBatchSecurePdf: () -> Unit,
    onOpenPortfolioWithDocs: (List<Long>) -> Unit,
    onOpenBriefingWithDocs: (Set<Long>) -> Unit,
    onSharePdf: (DocumentWithPages) -> Unit,
    onMergeDocuments: (List<DocumentWithPages>) -> Unit,
    onOpenMoveDialog: () -> Unit,
    onOpenBatchStatusDialog: () -> Unit,
    onOpenBatchTagsDialog: () -> Unit,
    onOpenBatchCategoryDialog: () -> Unit,
    onOpenBatchDeleteConfirm: () -> Unit,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = visible,
        enter = slideInVertically { it } + fadeIn(),
        exit = slideOutVertically { it } + fadeOut(),
        modifier = modifier
    ) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            tonalElevation = 6.dp,
            shadowElevation = 8.dp,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("files_batch_action_bar")
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                val allSelectedDock = displayedDocuments.isNotEmpty() && selectedIds.size == displayedDocuments.size
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 12.dp, end = 4.dp, top = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier
                            .weight(1f)
                            .horizontalScroll(rememberScrollState())
                    ) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                        ) {
                            Text(
                                text = "${selectedIds.size} seçili",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                        TextButton(
                            onClick = {
                                onUpdateSelection(
                                    if (allSelectedDock) emptySet() else displayedDocuments.map { it.document.id }.toSet()
                                )
                            },
                            modifier = Modifier.testTag("files_batch_dock_select_all")
                        ) {
                            Text(if (allSelectedDock) "Temizle" else "Tümü", style = MaterialTheme.typography.labelMedium)
                        }
                        val untaggedIds = remember(displayedDocuments) {
                            displayedDocuments.filter { it.document.tags.isBlank() }.map { it.document.id }.toSet()
                        }
                        if (untaggedIds.isNotEmpty()) {
                            TextButton(
                                onClick = { onUpdateSelection(untaggedIds) },
                                modifier = Modifier.testTag("files_batch_dock_select_untagged")
                            ) {
                                Text("Etiketsiz (${untaggedIds.size})", style = MaterialTheme.typography.labelMedium)
                            }
                        }
                        val unfiledIds = remember(displayedDocuments) {
                            displayedDocuments.filter { it.document.folderId == null }.map { it.document.id }.toSet()
                        }
                        if (unfiledIds.isNotEmpty()) {
                            TextButton(
                                onClick = { onUpdateSelection(unfiledIds) },
                                modifier = Modifier.testTag("files_batch_dock_select_unfiled")
                            ) {
                                Text("Klasörsüz (${unfiledIds.size})", style = MaterialTheme.typography.labelMedium)
                            }
                        }
                        if (displayedDocuments.isNotEmpty()) {
                            TextButton(
                                onClick = {
                                    val allIds = displayedDocuments.map { it.document.id }.toSet()
                                    onUpdateSelection(allIds - selectedIds)
                                },
                                modifier = Modifier.testTag("files_batch_dock_invert")
                            ) {
                                Text("Ters Seç", style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                    IconButton(
                        onClick = onCloseSelectionMode,
                        modifier = Modifier.testTag("files_batch_dock_close")
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = "Toplu işlem çubuğunu kapat")
                    }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    item {
                        BatchActionPill(
                            icon = Icons.Rounded.Tag,
                            label = if (isAutoTagging) "Etiketliyor" else "Oto Etiket",
                            enabled = selectedIds.isNotEmpty() && !isAutoTagging,
                            tint = MaterialTheme.colorScheme.primary,
                            testTag = "files_batch_auto_tag_button",
                            onClick = {
                                val chosen = documents.filter { it.document.id in selectedIds }
                                if (chosen.isNotEmpty()) {
                                    onSmartAutoTag(chosen)
                                    onCloseSelectionMode()
                                }
                            }
                        )
                    }
                    item {
                        BatchActionPill(
                            icon = Icons.Rounded.Star,
                            label = "Favori",
                            enabled = selectedIds.isNotEmpty(),
                            tint = FavoriteGold,
                            testTag = "files_batch_favorite_button",
                            onClick = {
                                val chosen = documents.filter { it.document.id in selectedIds }
                                if (chosen.isNotEmpty()) {
                                    onBatchToggleFavorite(chosen)
                                    onCloseSelectionMode()
                                }
                            }
                        )
                    }
                    item {
                        BatchActionPill(
                            icon = Icons.Rounded.PushPin,
                            label = "Sabitle",
                            enabled = selectedIds.isNotEmpty(),
                            tint = MaterialTheme.colorScheme.primary,
                            testTag = "files_batch_pin_button",
                            onClick = {
                                val chosen = documents.filter { it.document.id in selectedIds }
                                if (chosen.isNotEmpty()) {
                                    onBatchTogglePin(chosen)
                                    onCloseSelectionMode()
                                }
                            }
                        )
                    }
                    item {
                        BatchActionPill(
                            icon = Icons.AutoMirrored.Rounded.MenuBook,
                            label = "Katalog PDF",
                            enabled = selectedIds.isNotEmpty(),
                            tint = MaterialTheme.colorScheme.secondary,
                            testTag = "files_batch_catalog_pdf_button",
                            onClick = {
                                val chosen = displayedDocuments.filter { it.document.id in selectedIds }
                                if (chosen.isNotEmpty()) {
                                    onBatchCatalogPdf(chosen)
                                    onCloseSelectionMode()
                                }
                            }
                        )
                    }
                    item {
                        BatchActionPill(
                            icon = Icons.Rounded.AutoAwesome,
                            label = "YZ Düzenle",
                            enabled = selectedIds.isNotEmpty(),
                            tint = MaterialTheme.colorScheme.primary,
                            testTag = "files_batch_ai_organize_button",
                            onClick = {
                                val chosen = documents.filter { it.document.id in selectedIds }
                                if (chosen.isNotEmpty()) {
                                    onRunAiOrganize(chosen)
                                }
                            }
                        )
                    }
                    item {
                        BatchActionPill(
                            icon = Icons.Rounded.Lock,
                            label = "Güvenli PDF",
                            enabled = selectedIds.isNotEmpty(),
                            tint = MaterialTheme.colorScheme.primary,
                            testTag = "files_batch_secure_pdf_button",
                            onClick = onOpenBatchSecurePdf
                        )
                    }
                    item {
                        BatchActionPill(
                            icon = Icons.Rounded.PictureAsPdf,
                            label = "Proje PDF",
                            enabled = selectedIds.isNotEmpty(),
                            tint = MaterialTheme.colorScheme.secondary,
                            testTag = "files_batch_portfolio_pdf_button",
                            onClick = {
                                val ordered = displayedDocuments
                                    .map { it.document.id }
                                    .filter { it in selectedIds }
                                onCloseSelectionMode()
                                onOpenPortfolioWithDocs(ordered)
                            }
                        )
                    }
                    item {
                        BatchActionPill(
                            icon = Icons.Rounded.Summarize,
                            label = "YZ Özet",
                            enabled = selectedIds.size >= 2,
                            tint = MaterialTheme.colorScheme.primary,
                            testTag = "files_batch_briefing_button",
                            onClick = {
                                val chosenIds = selectedIds
                                onCloseSelectionMode()
                                onOpenBriefingWithDocs(chosenIds)
                            }
                        )
                    }
                    item {
                        BatchActionPill(
                            icon = Icons.Rounded.Share,
                            label = "PDF Paylaş",
                            enabled = selectedIds.isNotEmpty(),
                            tint = MaterialTheme.colorScheme.primary,
                            testTag = "files_batch_share_pdf_button",
                            onClick = {
                                val chosen = documents.filter { it.document.id in selectedIds }
                                if (chosen.size == 1) {
                                    onSharePdf(chosen.first())
                                } else if (chosen.size >= 2) {
                                    onMergeDocuments(chosen)
                                }
                                onCloseSelectionMode()
                            }
                        )
                    }
                    item {
                        BatchActionPill(
                            icon = Icons.AutoMirrored.Rounded.DriveFileMove,
                            label = "Taşı",
                            enabled = selectedIds.isNotEmpty(),
                            tint = MaterialTheme.colorScheme.primary,
                            testTag = "files_batch_move_button",
                            onClick = onOpenMoveDialog
                        )
                    }
                    item {
                        BatchActionPill(
                            icon = Icons.Rounded.Verified,
                            label = "Durum",
                            enabled = selectedIds.isNotEmpty(),
                            tint = MaterialTheme.colorScheme.primary,
                            testTag = "files_batch_status_button",
                            onClick = onOpenBatchStatusDialog
                        )
                    }
                    item {
                        BatchActionPill(
                            icon = Icons.Rounded.Tag,
                            label = "Etiket",
                            enabled = selectedIds.isNotEmpty(),
                            tint = MaterialTheme.colorScheme.secondary,
                            testTag = "files_batch_tag_button",
                            onClick = onOpenBatchTagsDialog
                        )
                    }
                    item {
                        BatchActionPill(
                            icon = Icons.Rounded.Category,
                            label = "Kategori",
                            enabled = selectedIds.isNotEmpty(),
                            tint = MaterialTheme.colorScheme.tertiary,
                            testTag = "files_batch_category_button",
                            onClick = onOpenBatchCategoryDialog
                        )
                    }
                    item {
                        BatchActionPill(
                            icon = Icons.AutoMirrored.Rounded.MergeType,
                            label = "Birleştir",
                            enabled = selectedIds.size >= 2,
                            tint = MaterialTheme.colorScheme.primary,
                            testTag = "files_batch_merge_button",
                            onClick = {
                                val chosen = documents.filter { it.document.id in selectedIds }
                                if (chosen.isNotEmpty()) onMergeDocuments(chosen)
                                onCloseSelectionMode()
                            }
                        )
                    }
                    item {
                        BatchActionPill(
                            icon = Icons.Rounded.DeleteOutline,
                            label = "Sil",
                            enabled = selectedIds.isNotEmpty(),
                            tint = MaterialTheme.colorScheme.error,
                            testTag = "files_batch_delete_button",
                            onClick = onOpenBatchDeleteConfirm
                        )
                    }
                }
            }
        }
    }
}
