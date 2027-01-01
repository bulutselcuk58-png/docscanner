package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.DriveFileMove
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material.icons.rounded.Tag
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.data.DocumentWithPages
import com.example.scanner.DocumentCategory
import com.example.ui.components.GridCardMultiPageThumbnailStrip
import com.example.ui.components.buildHighlightedTitleAnnotatedString
import com.example.ui.components.resolveGridSearchSnippet
import com.example.ui.theme.FavoriteGold
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
internal fun DocumentGridCard(
    doc: DocumentWithPages,
    searchQuery: String = "",
    searchOcrOnly: Boolean = false,
    isCompactGrid: Boolean = false,
    onClick: () -> Unit,
    onQuickPreview: () -> Unit = {},
    onTogglePin: () -> Unit,
    onToggleFavorite: () -> Unit,
    onMoveToFolder: () -> Unit,
    onEditTags: () -> Unit,
    onSharePdf: () -> Unit,
    onDelete: () -> Unit
) {
    var menuExpanded by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val category = DocumentCategory.fromKey(doc.document.categoryKey)
    val pageCount = doc.pages.size

    Box(modifier = Modifier.fillMaxWidth()) {
        if (pageCount > 1) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
                modifier = Modifier
                    .matchParentSize()
                    .padding(start = 3.dp, end = 3.dp, top = 4.dp)
            ) {}
        }
        Card(
            onClick = onClick,
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(
                width = if (doc.document.isPinned) 1.5.dp else 1.dp,
                color = if (doc.document.isPinned) MaterialTheme.colorScheme.primary.copy(alpha = 0.55f) else MaterialTheme.colorScheme.outlineVariant
            ),
            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = if (pageCount > 1) 3.dp else 0.dp)
                .testTag("doc_card_${doc.document.id}")
        ) {
            Column {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(if (isCompactGrid) 0.74f else 0.78f)
                        .background(MaterialTheme.colorScheme.surfaceContainerLow)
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
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Icon(
                                Icons.Rounded.Description,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.outline,
                                modifier = Modifier.size(40.dp)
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
                                    listOf(Color.Transparent, Color.Black.copy(alpha = 0.45f))
                                )
                            )
                    )

                    Surface(
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(8.dp)
                    ) {
                        Text(
                            text = category.label,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                        )
                    }

                    if (!isCompactGrid && doc.sortedPages.size > 1) {
                        GridCardMultiPageThumbnailStrip(
                            doc = doc,
                            onOpenPreview = onQuickPreview,
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(8.dp)
                        )
                    } else if (doc.document.extractedText.isNotBlank()) {
                        val ocrBadge = remember(doc.document.extractedText) {
                            com.example.scanner.OnDeviceOcrEngine.formatCompactOcrBadge(doc.document.extractedText)
                        }
                        Surface(
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.88f),
                            shape = RoundedCornerShape(6.dp),
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(8.dp)
                        ) {
                            Text(
                                text = ocrBadge,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }

                    Surface(
                        color = Color.Black.copy(alpha = 0.68f),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(8.dp)
                    ) {
                        Text(
                            text = "$pageCount syf",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                        )
                    }

                    Row(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (doc.document.isPinned) {
                            Box(
                                modifier = Modifier
                                    .size(24.dp)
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
                            Box(
                                modifier = Modifier
                                    .padding(start = 2.dp)
                                    .size(24.dp)
                                    .clip(CircleShape)
                                    .background(Color.Black.copy(alpha = 0.45f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Star,
                                    contentDescription = "Favori",
                                    tint = FavoriteGold,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }
                        IconButton(
                            onClick = onQuickPreview,
                            modifier = Modifier.testTag("home_grid_preview_${doc.document.id}")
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

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 12.dp, end = 2.dp, top = 8.dp, bottom = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        val highlightedHomeTitle = buildHighlightedTitleAnnotatedString(
                            title = doc.document.title,
                            query = searchQuery,
                            highlightColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            highlightBg = MaterialTheme.colorScheme.primaryContainer
                        )
                        Text(
                            text = highlightedHomeTitle,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = formatDocDate(doc.document.updatedAt),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                    }
                    Box {
                        IconButton(onClick = { menuExpanded = true }) {
                            Icon(
                                imageVector = Icons.Rounded.MoreVert,
                                contentDescription = "Seçenekler",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        DocumentActionMenu(
                            expanded = menuExpanded,
                            isPinned = doc.document.isPinned,
                            isFavorite = doc.document.isFavorite,
                            onDismiss = { menuExpanded = false },
                            onQuickPreview = { menuExpanded = false; onQuickPreview() },
                            onTogglePin = { menuExpanded = false; onTogglePin() },
                            onToggleFavorite = { menuExpanded = false; onToggleFavorite() },
                            onMoveToFolder = { menuExpanded = false; onMoveToFolder() },
                            onEditTags = { menuExpanded = false; onEditTags() },
                            onSharePdf = { menuExpanded = false; onSharePdf() },
                            onDelete = { menuExpanded = false; onDelete() }
                        )
                    }
                }

                val ocrSnippet = resolveGridSearchSnippet(
                    extractedText = doc.document.extractedText,
                    tags = doc.document.tags,
                    merchant = doc.document.receiptMerchant,
                    query = searchQuery,
                    highlightColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    highlightBg = MaterialTheme.colorScheme.primaryContainer,
                    ocrOnly = searchOcrOnly
                )
                if (ocrSnippet != null) {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 10.dp, end = 10.dp, bottom = 10.dp)
                    ) {
                        Text(
                            text = ocrSnippet,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun DocumentListCard(
    doc: DocumentWithPages,
    searchQuery: String = "",
    searchOcrOnly: Boolean = false,
    onClick: () -> Unit,
    onQuickPreview: () -> Unit = {},
    onTogglePin: () -> Unit,
    onToggleFavorite: () -> Unit,
    onMoveToFolder: () -> Unit,
    onEditTags: () -> Unit,
    onSharePdf: () -> Unit,
    onDelete: () -> Unit
) {
    var menuExpanded by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val category = DocumentCategory.fromKey(doc.document.categoryKey)

    Card(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(
            width = if (doc.document.isPinned) 1.5.dp else 1.dp,
            color = if (doc.document.isPinned) MaterialTheme.colorScheme.primary.copy(alpha = 0.55f) else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("doc_row_${doc.document.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(width = 56.dp, height = 74.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerLow)
                    .clickable(onClick = onQuickPreview),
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
                    Icon(Icons.Rounded.Description, contentDescription = null, tint = MaterialTheme.colorScheme.outline)
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    val highlightedListTitle = buildHighlightedTitleAnnotatedString(
                        title = doc.document.title,
                        query = searchQuery,
                        highlightColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        highlightBg = MaterialTheme.colorScheme.primaryContainer
                    )
                    Text(
                        text = highlightedListTitle,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (doc.document.isPinned) {
                        Spacer(modifier = Modifier.width(6.dp))
                        Surface(color = MaterialTheme.colorScheme.primaryContainer, shape = RoundedCornerShape(6.dp)) {
                            Row(
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Icon(Icons.Rounded.PushPin, contentDescription = "Sabitlenmiş", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(12.dp))
                                Text(text = "Sabitli", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onPrimaryContainer)
                            }
                        }
                    }
                    if (doc.document.isFavorite) {
                        Spacer(modifier = Modifier.width(4.dp))
                        Icon(Icons.Rounded.Star, contentDescription = "Favori", tint = FavoriteGold, modifier = Modifier.size(16.dp))
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f), shape = RoundedCornerShape(6.dp)) {
                        Text(
                            text = category.label,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                    Text(
                        text = "${doc.pages.size} sayfa",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (doc.document.extractedText.isNotBlank()) {
                        val ocrBadge = remember(doc.document.extractedText) {
                            com.example.scanner.OnDeviceOcrEngine.formatCompactOcrBadge(doc.document.extractedText)
                        }
                        Surface(color = MaterialTheme.colorScheme.tertiaryContainer, shape = RoundedCornerShape(6.dp)) {
                            Text(
                                text = ocrBadge,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onTertiaryContainer,
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                            )
                        }
                    }
                    if (doc.document.watermarkText.isNotBlank()) {
                        Surface(color = MaterialTheme.colorScheme.secondaryContainer, shape = RoundedCornerShape(6.dp)) {
                            Text(
                                text = "Filigran",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = formatDocDate(doc.document.updatedAt),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                val listSnippet = resolveGridSearchSnippet(
                    extractedText = doc.document.extractedText,
                    tags = doc.document.tags,
                    merchant = doc.document.receiptMerchant,
                    query = searchQuery,
                    highlightColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    highlightBg = MaterialTheme.colorScheme.primaryContainer,
                    ocrOnly = searchOcrOnly
                )
                if (listSnippet != null) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        shape = RoundedCornerShape(6.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = listSnippet,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            Box {
                IconButton(onClick = { menuExpanded = true }) {
                    Icon(Icons.Rounded.MoreVert, contentDescription = "Seçenekler")
                }
                DocumentActionMenu(
                    expanded = menuExpanded,
                    isPinned = doc.document.isPinned,
                    isFavorite = doc.document.isFavorite,
                    onDismiss = { menuExpanded = false },
                    onQuickPreview = { menuExpanded = false; onQuickPreview() },
                    onTogglePin = { menuExpanded = false; onTogglePin() },
                    onToggleFavorite = { menuExpanded = false; onToggleFavorite() },
                    onMoveToFolder = { menuExpanded = false; onMoveToFolder() },
                    onEditTags = { menuExpanded = false; onEditTags() },
                    onSharePdf = { menuExpanded = false; onSharePdf() },
                    onDelete = { menuExpanded = false; onDelete() }
                )
            }
        }
    }
}

@Composable
internal fun DocumentActionMenu(
    expanded: Boolean,
    isPinned: Boolean,
    isFavorite: Boolean,
    onDismiss: () -> Unit,
    onQuickPreview: () -> Unit,
    onTogglePin: () -> Unit,
    onToggleFavorite: () -> Unit,
    onMoveToFolder: () -> Unit,
    onEditTags: () -> Unit,
    onSharePdf: () -> Unit,
    onDelete: () -> Unit
) {
    DropdownMenu(expanded = expanded, onDismissRequest = onDismiss) {
        DropdownMenuItem(
            leadingIcon = { Icon(Icons.Rounded.Visibility, contentDescription = null) },
            text = { Text("Küçük Resim Önizle") },
            onClick = onQuickPreview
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
            leadingIcon = {
                Icon(
                    imageVector = if (isFavorite) Icons.Rounded.StarOutline else Icons.Rounded.Star,
                    contentDescription = null
                )
            },
            text = { Text(if (isFavorite) "Favorilerden Çıkar" else "Favorilere Ekle") },
            onClick = onToggleFavorite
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
            leadingIcon = { Icon(Icons.Rounded.PictureAsPdf, contentDescription = null) },
            text = { Text("PDF Olarak Paylaş") },
            onClick = onSharePdf
        )
        DropdownMenuItem(
            leadingIcon = { Icon(Icons.Rounded.DeleteOutline, contentDescription = null, tint = MaterialTheme.colorScheme.error) },
            text = { Text("Sil", color = MaterialTheme.colorScheme.error) },
            onClick = onDelete
        )
    }
}

private fun formatDocDate(timestamp: Long): String {
    val formatter = SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.forLanguageTag("tr-TR"))
    return formatter.format(Date(timestamp))
}

internal fun buildOcrSearchSnippet(
    extractedText: String,
    query: String,
    highlightColor: Color,
    highlightBg: Color
): AnnotatedString? = com.example.ui.components.buildTurkishOcrSearchSnippet(
    extractedText = extractedText,
    query = query,
    highlightColor = highlightColor,
    highlightBg = highlightBg
)
