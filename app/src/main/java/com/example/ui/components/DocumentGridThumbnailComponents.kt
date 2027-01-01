package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.FitScreen
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.data.DocumentWithPages
import com.example.data.PageEntity
import com.example.scanner.DocumentCategory
import com.example.scanner.DocumentWorkflowStatus
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class DocumentGridDensity(val label: String, val minCellDp: Int) {
    COMFORTABLE("2 Sütun", 152),
    COMPACT("3 Sütun", 104)
}

/**
 * Resolves the best readable image file path for a scanned page thumbnail,
 * preferring [PageEntity.processedPath] and falling back to [PageEntity.originalPath].
 */
fun resolvePageThumbnailPath(page: PageEntity): String? {
    val processed = page.processedPath.trim()
    if (processed.isNotEmpty() && File(processed).exists()) {
        return processed
    }
    val original = page.originalPath.trim()
    if (original.isNotEmpty() && File(original).exists()) {
        return original
    }
    return null
}

/**
 * Collects up to [maxThumbnails] resolved thumbnail entries (`(sortedPageIndex, path)`)
 * for displaying a compact multi-page preview strip inside a document grid card.
 */
fun collectGridThumbnailStripPaths(
    doc: DocumentWithPages,
    maxThumbnails: Int = 3
): List<Pair<Int, String>> {
    if (maxThumbnails <= 0) return emptyList()
    return doc.sortedPages.mapIndexedNotNull { index, page ->
        resolvePageThumbnailPath(page)?.let { path -> index to path }
    }.take(maxThumbnails)
}

/**
 * Formats a human-readable filter label for a scanned page preview.
 */
fun formatScanFilterBadge(filterName: String): String = when (filterName.uppercase(Locale.ROOT)) {
    "MAGIC_COLOR" -> "Sihirli Renk"
    "BW_MAGIC_COLOR" -> "S/B Sihirli"
    "GRAY_THRESHOLD" -> "Gri Eşik"
    "BW_HIGH_CONTRAST" -> "S/B+"
    "BW_OTSU" -> "Otsu"
    "WOLF_BW" -> "Wolf"
    "BW", "BLACK_AND_WHITE" -> "Siyah-Beyaz"
    "GRAY", "GRAYSCALE" -> "Gri Ton"
    "VIVID", "MAGIC", "ENHANCED", "COLOR_POP" -> "Belge+"
    "LOW_LIGHT_ADAPTIVE" -> "Gece S/B"
    "NIGHT_ENHANCE" -> "Gece Renk"
    "BRIGHTEN" -> "Aydınlık"
    "WHITEBOARD" -> "Tahta"
    "OCR_ULTRA" -> "OCR+"
    "ECO_PRINT" -> "Toner"
    "ORIGINAL", "NONE" -> "Orijinal"
    else -> "Otomatik"
}

@Composable
fun GridCardMultiPageThumbnailStrip(
    doc: DocumentWithPages,
    onOpenPreview: () -> Unit,
    modifier: Modifier = Modifier
) {
    val thumbnails = remember(doc.document.id, doc.pages) {
        collectGridThumbnailStripPaths(doc, maxThumbnails = 3)
    }
    val totalPages = doc.pages.size
    if (totalPages <= 1 || thumbnails.isEmpty()) return

    val context = LocalContext.current
    Surface(
        onClick = onOpenPreview,
        shape = RoundedCornerShape(8.dp),
        color = Color.Black.copy(alpha = 0.56f),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.28f)),
        modifier = modifier.testTag("grid_thumb_strip_${doc.document.id}")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 3.dp),
            horizontalArrangement = Arrangement.spacedBy(3.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            thumbnails.forEach { (idx, path) ->
                AsyncImage(
                    model = ImageRequest.Builder(context)
                        .data(File(path))
                        .crossfade(true)
                        .build(),
                    contentDescription = "Sayfa ${idx + 1} küçük resmi",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(width = 18.dp, height = 24.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .border(0.75.dp, Color.White.copy(alpha = 0.7f), RoundedCornerShape(4.dp))
                )
            }
            val remaining = totalPages - thumbnails.size
            if (remaining > 0) {
                Text(
                    text = "+$remaining",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 3.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ScannedDocumentThumbnailPreviewSheet(
    doc: DocumentWithPages,
    initialPageIndex: Int = 0,
    searchQuery: String = "",
    folderName: String? = null,
    workflowStatus: DocumentWorkflowStatus = DocumentWorkflowStatus.NONE,
    onOpenDetail: () -> Unit,
    onSharePdf: () -> Unit,
    onDelete: () -> Unit,
    onRotatePage: ((PageEntity) -> Unit)? = null,
    onAppendRescanPage: (() -> Unit)? = null,
    onCleanupMissingPages: (() -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val sortedPages = remember(doc.document.id, doc.pages) { doc.sortedPages }
    var activePageIndex by remember(doc.document.id, initialPageIndex, sortedPages.size) {
        mutableIntStateOf(initialPageIndex.coerceIn(0, (sortedPages.size - 1).coerceAtLeast(0)))
    }
    var fitInsideFrame by remember(doc.document.id) { mutableStateOf(true) }
    var showFullScreenGallery by remember(doc.document.id) { mutableStateOf(false) }
    var showCleanupConfirm by remember(doc.document.id) { mutableStateOf(false) }
    val thumbnailAudit = remember(doc.document.id, doc.pages) {
        auditDocumentPageThumbnails(doc)
    }
    val context = LocalContext.current

    val activePage = sortedPages.getOrNull(activePageIndex)
    val activeImagePath = remember(activePage, doc.coverPath) {
        if (activePage != null) {
            resolvePageThumbnailPath(activePage)
        } else {
            doc.coverPath?.takeIf { File(it).exists() }
        }
    }
    val trLocale = remember { Locale.forLanguageTag("tr-TR") }
    val formattedDate = remember(doc.document.updatedAt) {
        SimpleDateFormat("dd MMM yyyy, HH:mm", trLocale).format(Date(doc.document.updatedAt))
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Document Title & Metadata Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    val highlightedTitle = buildHighlightedTitleAnnotatedString(
                        title = doc.document.title.ifBlank { "Adsız Belge" },
                        query = searchQuery,
                        highlightColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        highlightBg = MaterialTheme.colorScheme.primaryContainer
                    )
                    Text(
                        text = highlightedTitle,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = buildString {
                            append(DocumentCategory.fromKey(doc.document.categoryKey).label)
                            append(" • ${doc.pages.size} sayfa")
                            if (!folderName.isNullOrBlank()) append(" • $folderName")
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = formattedDate,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                if (workflowStatus != DocumentWorkflowStatus.NONE) {
                    val stColor = Color(workflowStatus.colorArgb)
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = stColor.copy(alpha = 0.14f)
                    ) {
                        Text(
                            text = workflowStatus.label,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = stColor,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            // Interactive Large Page Thumbnail Preview Frame
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 210.dp, max = 300.dp)
                    .aspectRatio(1.15f, matchHeightConstraintsFirst = true)
                    .clip(RoundedCornerShape(16.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerLow)
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp))
                    .testTag("preview_sheet_main_image"),
                contentAlignment = Alignment.Center
            ) {
                if (activeImagePath != null) {
                    ZoomableDocumentContainer(
                        resetKey = Pair(activePageIndex, fitInsideFrame),
                        maxScale = 4.5f,
                        doubleTapScale = 2.4f,
                        showZoomControlsOverlay = false,
                        testTagPrefix = "preview_sheet_zoom",
                        onSingleTap = { showFullScreenGallery = true },
                        modifier = Modifier.fillMaxSize()
                    ) {
                        AsyncImage(
                            model = ImageRequest.Builder(context)
                                .data(File(activeImagePath))
                                .crossfade(true)
                                .build(),
                            contentDescription = "${doc.document.title} sayfa ${activePageIndex + 1}",
                            contentScale = if (fitInsideFrame) ContentScale.Fit else ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(if (fitInsideFrame) 8.dp else 0.dp)
                        )
                    }
                } else {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier
                            .fillMaxSize()
                            .clickable { showFullScreenGallery = true }
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Description,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.outline,
                            modifier = Modifier.size(44.dp)
                        )
                        Text(
                            text = "Sayfa önizlemesi bulunamadı",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .height(48.dp)
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.Transparent, Color.Black.copy(alpha = 0.45f))
                            )
                        )
                )

                // Top-left filter & rotation badges
                if (activePage != null) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = Color.Black.copy(alpha = 0.62f),
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(8.dp)
                    ) {
                        val rotSuffix = if (activePage.rotationDegrees != 0) " • ${activePage.rotationDegrees}°" else ""
                        Text(
                            text = "${formatScanFilterBadge(activePage.filterName)}$rotSuffix",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }

                // Top-right fit/crop + full-screen zoomable gallery buttons
                Row(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = CircleShape,
                        color = Color.Black.copy(alpha = 0.56f)
                    ) {
                        IconButton(
                            onClick = { fitInsideFrame = !fitInsideFrame },
                            modifier = Modifier.testTag("preview_sheet_fit_toggle")
                        ) {
                            Icon(
                                imageVector = if (fitInsideFrame) Icons.Rounded.ZoomIn else Icons.Rounded.FitScreen,
                                contentDescription = if (fitInsideFrame) "Doldur" else "Tam sığdır",
                                tint = Color.White,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    Surface(
                        shape = CircleShape,
                        color = Color.Black.copy(alpha = 0.56f)
                    ) {
                        IconButton(
                            onClick = { showFullScreenGallery = true },
                            modifier = Modifier.testTag("preview_sheet_fullscreen_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Fullscreen,
                                contentDescription = "Tam ekran yakınlaştır",
                                tint = Color.White,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }

                // Bottom page switcher controls
                if (sortedPages.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .padding(horizontal = 6.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (sortedPages.size > 1) {
                            Surface(shape = CircleShape, color = Color.Black.copy(alpha = 0.56f)) {
                                IconButton(
                                    onClick = { if (activePageIndex > 0) activePageIndex-- },
                                    enabled = activePageIndex > 0,
                                    modifier = Modifier.testTag("preview_sheet_prev_page")
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                                        contentDescription = "Önceki sayfa",
                                        tint = if (activePageIndex > 0) Color.White else Color.White.copy(alpha = 0.4f)
                                    )
                                }
                            }
                        } else {
                            Spacer(modifier = Modifier.width(8.dp))
                        }

                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = Color.Black.copy(alpha = 0.68f)
                        ) {
                            Text(
                                text = "Sayfa ${activePageIndex + 1} / ${sortedPages.size}",
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }

                        if (sortedPages.size > 1) {
                            Surface(shape = CircleShape, color = Color.Black.copy(alpha = 0.56f)) {
                                IconButton(
                                    onClick = { if (activePageIndex < sortedPages.lastIndex) activePageIndex++ },
                                    enabled = activePageIndex < sortedPages.lastIndex,
                                    modifier = Modifier.testTag("preview_sheet_next_page")
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                        contentDescription = "Sonraki sayfa",
                                        tint = if (activePageIndex < sortedPages.lastIndex) Color.White else Color.White.copy(alpha = 0.4f)
                                    )
                                }
                            }
                        } else {
                            Spacer(modifier = Modifier.width(8.dp))
                        }
                    }
                }
            }

            // Horizontal Scanned Page Thumbnail Strip
            if (sortedPages.size > 1) {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(vertical = 2.dp),
                    modifier = Modifier.testTag("preview_sheet_thumbnail_strip")
                ) {
                    itemsIndexed(sortedPages, key = { idx, page -> "${page.id}_$idx" }) { index, page ->
                        val thumbPath = resolvePageThumbnailPath(page)
                        val isSelected = index == activePageIndex
                        Surface(
                            onClick = { activePageIndex = index },
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(
                                width = if (isSelected) 2.dp else 1.dp,
                                color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                            ),
                            modifier = Modifier
                                .size(width = 56.dp, height = 74.dp)
                                .testTag("preview_sheet_thumb_$index")
                        ) {
                            Box(modifier = Modifier.fillMaxSize()) {
                                if (thumbPath != null) {
                                    AsyncImage(
                                        model = ImageRequest.Builder(context)
                                            .data(File(thumbPath))
                                            .crossfade(true)
                                            .build(),
                                        contentDescription = "Sayfa ${index + 1}",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Rounded.Description,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.outline,
                                        modifier = Modifier
                                            .align(Alignment.Center)
                                            .size(20.dp)
                                    )
                                }
                                Surface(
                                    shape = RoundedCornerShape(5.dp),
                                    color = if (isSelected) MaterialTheme.colorScheme.primary else Color.Black.copy(alpha = 0.68f),
                                    modifier = Modifier
                                        .align(Alignment.BottomEnd)
                                        .padding(3.dp)
                                ) {
                                    Text(
                                        text = "${index + 1}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isSelected) MaterialTheme.colorScheme.onPrimary else Color.White,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (thumbnailAudit.hasMissingPages || thumbnailAudit.hasFallbackPages) {
                val isMissing = thumbnailAudit.hasMissingPages
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (isMissing) {
                        MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.72f)
                    } else {
                        MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.72f)
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("preview_sheet_integrity_notice")
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = if (isMissing) Icons.Rounded.WarningAmber else Icons.Rounded.Info,
                                contentDescription = null,
                                tint = if (isMissing) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = if (isMissing) {
                                    "${thumbnailAudit.missingPages} sayfa görseli cihazda bulunamadı (Sayfa ${thumbnailAudit.missingPageNumbers.joinToString(", ")})"
                                } else {
                                    "${thumbnailAudit.fallbackOriginalPages} sayfa orijinal tarama kopyasından gösteriliyor"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isMissing) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        }
                        if (isMissing && (onAppendRescanPage != null || onCleanupMissingPages != null)) {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                if (onAppendRescanPage != null) {
                                    OutlinedButton(
                                        onClick = {
                                            onDismiss()
                                            onAppendRescanPage()
                                        },
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                        modifier = Modifier.testTag("preview_sheet_rescan_missing")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.CameraAlt,
                                            contentDescription = null,
                                            modifier = Modifier.size(15.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Sayfa Tara", style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                                if (onCleanupMissingPages != null) {
                                    OutlinedButton(
                                        onClick = {
                                            if (thumbnailAudit.missingPages >= thumbnailAudit.totalPages) {
                                                showCleanupConfirm = true
                                            } else {
                                                onCleanupMissingPages()
                                            }
                                        },
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.5f)),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                        modifier = Modifier.testTag("preview_sheet_cleanup_missing")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.CleaningServices,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.error,
                                            modifier = Modifier.size(15.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = "Kayıp Kayıtları Temizle",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.error
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (doc.document.tagList.isNotEmpty()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    doc.document.tagList.forEach { tag ->
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer
                        ) {
                            Text(
                                text = "#$tag",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }

            val searchSnippet = resolveGridSearchSnippet(
                extractedText = doc.document.extractedText,
                tags = doc.document.tags,
                merchant = doc.document.receiptMerchant,
                query = searchQuery,
                highlightColor = MaterialTheme.colorScheme.onPrimaryContainer,
                highlightBg = MaterialTheme.colorScheme.primaryContainer
            )

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = if (searchSnippet != null) "Arama Eşleşmesi & OCR Özeti" else "Metin / OCR Özeti",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    if (searchSnippet != null) {
                        Text(
                            text = searchSnippet,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 4,
                            overflow = TextOverflow.Ellipsis
                        )
                    } else {
                        Text(
                            text = doc.document.extractedText.ifBlank {
                                "Bu belge için henüz OCR metni çıkarılmamış."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 5,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onDelete,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.45f)),
                    modifier = Modifier.testTag("files_quick_preview_delete")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = "Sil",
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(18.dp)
                    )
                }
                OutlinedButton(
                    onClick = onSharePdf,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("files_quick_preview_share")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PictureAsPdf,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("PDF Paylaş")
                }
                Button(
                    onClick = onOpenDetail,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("files_quick_preview_open")
                ) {
                    Text("Belgeyi Aç")
                }
            }
        }
    }

    if (showFullScreenGallery) {
        FullScreenPageGalleryDialog(
            doc = doc,
            initialPageIndex = activePageIndex,
            searchQuery = searchQuery,
            onRotatePage = onRotatePage,
            onAppendRescanPage = onAppendRescanPage,
            onCleanupMissingPages = onCleanupMissingPages,
            onOpenDetail = onOpenDetail,
            onDismiss = { showFullScreenGallery = false }
        )
    }

    if (showCleanupConfirm && onCleanupMissingPages != null) {
        AlertDialog(
            onDismissRequest = { showCleanupConfirm = false },
            title = { Text("Kayıp sayfaları temizle?") },
            text = {
                Text("Bu belgedeki tüm sayfa dosyaları cihazda bulunamıyor. Kayıp sayfa kayıtları temizlenirse boş kalan belge de kaldırılacaktır.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        showCleanupConfirm = false
                        onCleanupMissingPages()
                    },
                    modifier = Modifier.testTag("preview_sheet_cleanup_confirm")
                ) {
                    Text("Temizle")
                }
            },
            dismissButton = {
                TextButton(onClick = { showCleanupConfirm = false }) { Text("Vazgeç") }
            }
        )
    }
}
