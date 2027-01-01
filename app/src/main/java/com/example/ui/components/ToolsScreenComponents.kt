package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.DocumentWithPages
import com.example.scanner.DocumentCategory
import com.example.scanner.ToolCatalogCategory
import com.example.ui.theme.FavoriteGold

/**
 * Metadata entry for a searchable, pinnable tool in the Tools catalog.
 */
data class CatalogToolEntry(
    val id: String,
    val title: String,
    val subtitle: String,
    val keywords: String,
    val category: ToolCatalogCategory,
    val icon: ImageVector,
    val color: Color,
    val onClick: () -> Unit
)

data class ToolItem(
    val title: String,
    val icon: ImageVector,
    val tint: Color,
    val onClick: () -> Unit
)

/**
 * Pure JVM-testable helper powering unified document+tool command search inside ToolsScreen.
 * Ranks title matches ahead of OCR/category matches and caps results for fast scanning.
 */
fun filterMatchingDocumentsForGlobalSearch(
    documents: List<DocumentWithPages>,
    query: String,
    limit: Int = 5
): List<DocumentWithPages> {
    val normQ = normalizeTurkishSearch(query.trim())
    if (normQ.isEmpty() || limit <= 0) return emptyList()
    return documents
        .mapNotNull { doc ->
            val titleNorm = normalizeTurkishSearch(doc.document.title)
            val categoryNorm = normalizeTurkishSearch(
                DocumentCategory.fromKey(doc.document.categoryKey).label
            )
            val ocrNorm = normalizeTurkishSearch(doc.document.extractedText)
            val tagsNorm = normalizeTurkishSearch(doc.document.tags)
            val rank = when {
                titleNorm.startsWith(normQ) -> 0
                titleNorm.contains(normQ) -> 1
                tagsNorm.contains(normQ) -> 2
                categoryNorm.contains(normQ) -> 3
                ocrNorm.contains(normQ) -> 4
                else -> -1
            }
            if (rank >= 0) rank to doc else null
        }
        .sortedWith(compareBy<Pair<Int, DocumentWithPages>> { it.first }.thenByDescending { it.second.document.updatedAt })
        .take(limit)
        .map { it.second }
}

@Composable
fun ToolSearchResultRow(
    entry: CatalogToolEntry,
    isPinned: Boolean,
    onLaunch: () -> Unit,
    onTogglePin: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onLaunch,
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = if (isPinned) 1.5.dp else 1.dp,
            color = if (isPinned) FavoriteGold.copy(alpha = 0.55f) else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = modifier
            .fillMaxWidth()
            .testTag("tool_search_item_${entry.id}")
    ) {
        Row(
            modifier = Modifier.padding(start = 12.dp, top = 8.dp, bottom = 8.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(11.dp))
                    .background(entry.color.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(entry.icon, contentDescription = null, tint = entry.color, modifier = Modifier.size(22.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(entry.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Text(entry.subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh
            ) {
                Text(
                    text = entry.category.label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                )
            }
            IconButton(
                onClick = onTogglePin,
                modifier = Modifier.testTag("tool_pin_toggle_${entry.id}")
            ) {
                Icon(
                    imageVector = if (isPinned) Icons.Rounded.Star else Icons.Rounded.StarOutline,
                    contentDescription = if (isPinned) "Favoriden çıkar" else "Favoriye sabitle",
                    tint = if (isPinned) FavoriteGold else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

/**
 * Shows matching archive documents right below tool matches during command search in ToolsScreen.
 */
@Composable
fun ToolsGlobalDocumentMatchRow(
    doc: DocumentWithPages,
    onOpenDocument: () -> Unit,
    onQuickPdf: () -> Unit,
    modifier: Modifier = Modifier
) {
    val categoryLabel = DocumentCategory.fromKey(doc.document.categoryKey).label
    val pageCount = doc.pages.size
    Surface(
        onClick = onOpenDocument,
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
            .fillMaxWidth()
            .testTag("tools_doc_match_${doc.document.id}")
    ) {
        Row(
            modifier = Modifier.padding(start = 12.dp, top = 8.dp, bottom = 8.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Description,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(20.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = doc.document.title.ifBlank { "Adsız Belge" },
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "$categoryLabel • $pageCount sayfa",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            IconButton(
                onClick = onQuickPdf,
                modifier = Modifier.testTag("tools_doc_match_pdf_${doc.document.id}")
            ) {
                Icon(
                    imageVector = Icons.Rounded.PictureAsPdf,
                    contentDescription = "Hızlı PDF aç",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

/**
 * Searchable dialog for pinning and unpinning favorite tools directly from ToolsScreen.
 */
@Composable
fun ToolPinManagerDialog(
    catalog: List<CatalogToolEntry>,
    pinnedToolIds: List<String>,
    onTogglePinTool: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var filterQuery by remember { mutableStateOf("") }
    val filteredCatalog = remember(catalog, filterQuery, pinnedToolIds) {
        val norm = normalizeTurkishSearch(filterQuery.trim())
        catalog
            .filter { entry ->
                norm.isEmpty() ||
                    normalizeTurkishSearch(entry.title).contains(norm) ||
                    normalizeTurkishSearch(entry.keywords).contains(norm) ||
                    normalizeTurkishSearch(entry.category.label).contains(norm)
            }
            .sortedByDescending { it.id in pinnedToolIds }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Favori Araçları Sabitle (${pinnedToolIds.size})") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = filterQuery,
                    onValueChange = { filterQuery = it },
                    placeholder = { Text("Araç filtrele…") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    trailingIcon = {
                        if (filterQuery.isNotEmpty()) {
                            IconButton(onClick = { filterQuery = "" }) {
                                Icon(Icons.Rounded.Close, contentDescription = "Temizle")
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("pin_mgr_search_input")
                )
                LazyColumn(
                    modifier = Modifier.height(320.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(filteredCatalog, key = { "mgr_${it.id}" }) { entry ->
                        val isPinned = entry.id in pinnedToolIds
                        Surface(
                            onClick = { onTogglePinTool(entry.id) },
                            shape = RoundedCornerShape(12.dp),
                            color = if (isPinned) {
                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerLow
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("pin_mgr_item_${entry.id}")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(entry.icon, contentDescription = null, tint = entry.color, modifier = Modifier.size(20.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(entry.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    Text(entry.category.label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Icon(
                                    imageVector = if (isPinned) Icons.Rounded.Star else Icons.Rounded.StarOutline,
                                    contentDescription = if (isPinned) "Sabitli" else "Sabitle",
                                    tint = if (isPinned) FavoriteGold else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Tamam") }
        }
    )
}

@Composable
fun ToolSection(title: String, content: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground
        )
        content()
    }
}

@Composable
fun ToolGridRow(items: List<ToolItem>) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        items.forEach { item ->
            Surface(
                onClick = item.onClick,
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier
                    .weight(1f)
                    .testTag("tool_${item.title.lowercase().replace(" ", "_")}")
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .background(item.tint.copy(alpha = 0.14f), RoundedCornerShape(12.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = item.icon,
                            contentDescription = item.title,
                            tint = item.tint,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = item.title,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2
                    )
                }
            }
        }
    }
}
