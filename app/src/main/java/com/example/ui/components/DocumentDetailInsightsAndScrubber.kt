package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.DocumentWithPages
import com.example.data.PageEntity
import com.example.scanner.ScanFilter
import java.io.File

data class DocumentReadinessDigest(
    val pageCount: Int,
    val hasOcrText: Boolean,
    val wordCount: Int,
    val tagCount: Int,
    val isReadyForExport: Boolean,
    val summaryLabel: String,
    val missingHint: String?
)

/**
 * Pure JVM-testable document readiness & health calculator for DocumentDetailScreen.
 */
fun computeDocumentReadinessDigest(doc: DocumentWithPages): DocumentReadinessDigest {
    val pages = doc.pages.size
    val text = doc.document.extractedText.trim()
    val hasOcr = text.isNotEmpty()
    val words = if (hasOcr) text.split(Regex("\\s+")).count { it.isNotBlank() } else 0
    val tags = doc.document.tagList.size
    val missing = buildList {
        if (!hasOcr) add("OCR yok")
        if (tags == 0) add("Etiketsiz")
    }
    val ready = hasOcr && pages > 0
    val summary = when {
        ready && tags > 0 -> "Hazır • $words kelime • $tags etiket"
        ready -> "OCR hazır • $words kelime"
        pages > 0 -> "$pages sayfa • Eksik: ${missing.joinToString(", ")}"
        else -> "Sayfa yok"
    }
    return DocumentReadinessDigest(
        pageCount = pages,
        hasOcrText = hasOcr,
        wordCount = words,
        tagCount = tags,
        isReadyForExport = ready,
        summaryLabel = summary,
        missingHint = missing.takeIf { it.isNotEmpty() }?.joinToString(" • ")
    )
}

/**
 * Compact document readiness badge + quick page-jump scrubber + one-tap copy OCR shortcut.
 */
@Composable
fun DocumentHealthAndActionsBar(
    digest: DocumentReadinessDigest,
    currentPageIndex: Int,
    onOpenPageJump: () -> Unit,
    onCopyAllOcrText: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 12.dp, vertical = 4.dp)
            .testTag("detail_health_and_actions_bar"),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            shape = RoundedCornerShape(999.dp),
            color = if (digest.isReadyForExport) {
                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f)
            } else {
                MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.78f)
            },
            modifier = Modifier.testTag("detail_health_summary_chip")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Icon(
                    imageVector = if (digest.isReadyForExport) Icons.Rounded.CheckCircle else Icons.Rounded.Info,
                    contentDescription = null,
                    tint = if (digest.isReadyForExport) {
                        MaterialTheme.colorScheme.onPrimaryContainer
                    } else {
                        MaterialTheme.colorScheme.onTertiaryContainer
                    },
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = digest.summaryLabel,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = if (digest.isReadyForExport) {
                        MaterialTheme.colorScheme.onPrimaryContainer
                    } else {
                        MaterialTheme.colorScheme.onTertiaryContainer
                    },
                    maxLines = 1
                )
            }
        }

        if (digest.pageCount >= 2) {
            FilterChip(
                selected = false,
                onClick = onOpenPageJump,
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Rounded.GridView,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                },
                label = {
                    Text(
                        text = "Sayfaya Git (${currentPageIndex + 1}/${digest.pageCount})",
                        style = MaterialTheme.typography.labelSmall
                    )
                },
                modifier = Modifier.testTag("detail_page_jump_button")
            )
        }

        if (digest.hasOcrText) {
            FilterChip(
                selected = false,
                onClick = onCopyAllOcrText,
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Rounded.ContentCopy,
                        contentDescription = null,
                        modifier = Modifier.size(15.dp)
                    )
                },
                label = {
                    Text(
                        text = "OCR Kopyala",
                        style = MaterialTheme.typography.labelSmall
                    )
                },
                modifier = Modifier.testTag("detail_copy_all_ocr_button")
            )
        }
    }
}

/**
 * Thumbnail grid bottom sheet allowing instant jump-to-page inside multi-page documents.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DocumentPageJumpSheet(
    pages: List<PageEntity>,
    currentPageIndex: Int,
    onSelectPage: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        modifier = Modifier.testTag("detail_page_jump_sheet")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Sayfa Seç (${pages.size})",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Aktif: ${currentPageIndex + 1}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 96.dp),
                contentPadding = PaddingValues(bottom = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 420.dp)
            ) {
                itemsIndexed(pages, key = { _, p -> p.id }) { idx, page ->
                    val isCurrent = idx == currentPageIndex
                    val filterLabel = parseScanFilterName(page.filterName).shortLabel
                    Surface(
                        onClick = {
                            onSelectPage(idx)
                            onDismiss()
                        },
                        shape = RoundedCornerShape(12.dp),
                        color = if (isCurrent) {
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerLow
                        },
                        border = BorderStroke(
                            width = if (isCurrent) 2.dp else 1.dp,
                            color = if (isCurrent) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                        ),
                        modifier = Modifier.testTag("detail_page_jump_item_$idx")
                    ) {
                        Column(
                            modifier = Modifier.padding(6.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(0.74f)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                            ) {
                                AsyncImage(
                                    model = File(page.processedPath),
                                    contentDescription = "Sayfa ${idx + 1}",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                                Surface(
                                    color = if (isCurrent) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        Color.Black.copy(alpha = 0.68f)
                                    },
                                    shape = RoundedCornerShape(6.dp),
                                    modifier = Modifier
                                        .align(Alignment.TopStart)
                                        .padding(4.dp)
                                ) {
                                    Text(
                                        text = "${idx + 1}",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Text(
                                    text = filterLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.width(2.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}
