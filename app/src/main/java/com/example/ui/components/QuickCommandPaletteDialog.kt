package com.example.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Label
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.FilterList
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.DocumentWithPages
import com.example.data.FolderEntity

import com.example.scanner.DocumentCategory
import com.example.scanner.FilesSmartCollection

enum class QuickCommandType(val label: String) {
    DOCUMENT("Belge"),
    FOLDER("Klasör"),
    CATEGORY("Kategori"),
    FILTER("Akıllı Filtre"),
    TAG("Etiket"),
    TOOL("Araç"),
    ACTION("Hızlı İşlem")
}

data class QuickCommandItem(
    val id: String,
    val title: String,
    val subtitle: String,
    val keywords: String,
    val type: QuickCommandType,
    val isRecent: Boolean = false
)

fun buildQuickCommandItems(
    documents: List<DocumentWithPages>,
    quickActions: List<QuickCommandItem>,
    recentDocIds: List<Long> = emptyList(),
    folders: List<FolderEntity> = emptyList(),
    categories: List<DocumentCategory> = emptyList(),
    smartCollections: List<FilesSmartCollection> = emptyList(),
    maxDocuments: Int = 80
): List<QuickCommandItem> {
    val docsById = documents.associateBy { it.document.id }
    val recentDocs = recentDocIds.distinct()
        .mapNotNull { docsById[it] }
        .take(5)
    val recentIdSet = recentDocs.map { it.document.id }.toSet()

    fun toCommandItem(doc: DocumentWithPages, isRecent: Boolean): QuickCommandItem {
        val catLabel = com.example.scanner.DocumentCategory.entries
            .firstOrNull { it.key == doc.document.categoryKey }?.label ?: "Belge"
        val baseSubtitle = "${doc.pages.size} sayfa • $catLabel"
        return QuickCommandItem(
            id = "doc_${doc.document.id}",
            title = doc.document.title.ifBlank { "Adsız Belge" },
            subtitle = if (isRecent) "Son açıldı • $baseSubtitle" else baseSubtitle,
            keywords = "${doc.document.tags} ${doc.document.receiptMerchant} ${doc.document.extractedText.take(200)}",
            type = QuickCommandType.DOCUMENT,
            isRecent = isRecent
        )
    }

    val recentItems = recentDocs.map { toCommandItem(it, isRecent = true) }
    val folderItems = folders.map { folder ->
        val count = documents.count { it.document.folderId == folder.id }
        QuickCommandItem(
            id = "folder_${folder.id}",
            title = folder.name,
            subtitle = "$count belge • Klasöre git",
            keywords = "klasor folder ${folder.name}",
            type = QuickCommandType.FOLDER
        )
    }
    val tagCounts = linkedMapOf<String, Int>()
    documents.forEach { doc ->
        doc.document.tagList.forEach { rawTag ->
            val clean = rawTag.trim()
            if (clean.isNotEmpty()) {
                val key = clean.lowercase(java.util.Locale.forLanguageTag("tr-TR"))
                tagCounts[key] = (tagCounts[key] ?: 0) + 1
            }
        }
    }
    val tagItems = tagCounts.entries
        .sortedByDescending { it.value }
        .take(20)
        .map { (tag, count) ->
            QuickCommandItem(
                id = "tag_$tag",
                title = "#$tag",
                subtitle = "$count belge • Etikete göre filtrele",
                keywords = "etiket tag $tag",
                type = QuickCommandType.TAG
            )
        }

    val categoryCounts = documents.groupingBy { it.document.categoryKey }.eachCount()
    val categoryItems = categories
        .filter { it != DocumentCategory.ALL }
        .map { category ->
            val count = categoryCounts[category.key] ?: 0
            QuickCommandItem(
                id = "cat_${category.key}",
                title = category.label,
                subtitle = "$count belge • Kategoriye git",
                keywords = "kategori category ${category.label} ${category.key}",
                type = QuickCommandType.CATEGORY
            )
        }

    val smartFilterItems = smartCollections
        .filter { it != FilesSmartCollection.ALL }
        .map { col ->
            QuickCommandItem(
                id = "filter_${col.key}",
                title = col.label,
                subtitle = "Belgeler • Akıllı filtreyi uygula",
                keywords = "filtre akilli koleksiyon ${col.label} ${col.key}",
                type = QuickCommandType.FILTER
            )
        }

    val remainingDocs = documents
        .filterNot { it.document.id in recentIdSet }
        .take((maxDocuments - recentItems.size).coerceAtLeast(0))
        .map { toCommandItem(it, isRecent = false) }

    return recentItems + quickActions + folderItems + smartFilterItems + categoryItems + tagItems + remainingDocs
}

fun filterQuickCommands(
    items: List<QuickCommandItem>,
    query: String,
    maxResults: Int = 20
): List<QuickCommandItem> {
    val normQuery = normalizeTurkishSearch(query).trim()
    if (normQuery.isEmpty()) return items.take(maxResults)
    val tokens = normQuery.split(" ").filter { it.isNotBlank() }
    return items.mapNotNull { item ->
        val haystack = normalizeTurkishSearch("${item.title} ${item.subtitle} ${item.keywords} ${item.type.label}")
        if (tokens.all { haystack.contains(it) }) {
            val titleNorm = normalizeTurkishSearch(item.title)
            val score = when {
                titleNorm == normQuery -> 0
                titleNorm.startsWith(normQuery) -> 1
                titleNorm.contains(normQuery) -> 2
                else -> 3
            }
            Triple(item, score, if (item.isRecent) 0 else 1)
        } else {
            null
        }
    }
        .sortedWith(compareBy({ it.second }, { it.third }))
        .map { it.first }
        .take(maxResults)
}

@Composable
fun QuickCommandPaletteDialog(
    documents: List<DocumentWithPages>,
    quickActions: List<QuickCommandItem>,
    recentDocIds: List<Long> = emptyList(),
    recentQueries: List<String> = emptyList(),
    folders: List<FolderEntity> = emptyList(),
    categories: List<DocumentCategory> = DocumentCategory.entries.filter { it != DocumentCategory.ALL },
    smartCollections: List<FilesSmartCollection> = FilesSmartCollection.entries.filter { it != FilesSmartCollection.ALL },
    onRecordQuery: (String) -> Unit = {},
    onClearRecentQueries: () -> Unit = {},
    onClearRecentDocuments: () -> Unit = {},
    onSelectDocument: (Long) -> Unit,
    onSelectFolder: (Long) -> Unit = {},
    onSelectCategory: (DocumentCategory) -> Unit = {},
    onSelectSmartCollection: (FilesSmartCollection) -> Unit = {},
    onSelectTag: (String) -> Unit = {},
    onSelectAction: (QuickCommandItem) -> Unit,
    onDismiss: () -> Unit
) {
    var query by remember { mutableStateOf("") }

    val allItems = remember(documents, quickActions, recentDocIds, folders, categories, smartCollections) {
        buildQuickCommandItems(
            documents = documents,
            quickActions = quickActions,
            recentDocIds = recentDocIds,
            folders = folders,
            categories = categories,
            smartCollections = smartCollections
        )
    }

    val filtered = remember(allItems, query) {
        filterQuickCommands(allItems, query, maxResults = 24)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.Search,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text("Hızlı Komut ve Arama")
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Belge, araç veya ayar ara…") },
                    singleLine = true,
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    trailingIcon = {
                        if (query.isNotEmpty()) {
                            IconButton(onClick = { query = "" }) {
                                Icon(Icons.Rounded.Close, contentDescription = "Aramayı temizle")
                            }
                        }
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("quick_command_input")
                )

                if (query.isBlank() && recentQueries.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Rounded.History,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "Son Aramalar",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            TextButton(
                                onClick = onClearRecentQueries,
                                modifier = Modifier.testTag("quick_command_clear_queries_btn")
                            ) {
                                Text("Temizle", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            recentQueries.forEach { recent ->
                                SuggestionChip(
                                    onClick = { query = recent },
                                    label = {
                                        Text(
                                            text = recent,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    },
                                    modifier = Modifier.testTag("quick_command_recent_query_${recent.hashCode()}")
                                )
                            }
                        }
                    }
                }

                if (query.isBlank() && recentDocIds.isNotEmpty() && filtered.any { it.isRecent }) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Son Açılan Belgeler",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        TextButton(
                            onClick = onClearRecentDocuments,
                            modifier = Modifier.testTag("quick_command_clear_recent_docs_btn")
                        ) {
                            Text("Sonları Temizle", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }

                if (filtered.isEmpty()) {
                    Text(
                        text = "Eşleşen belge, araç veya işlem bulunamadı.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 12.dp)
                    )
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 320.dp)
                    ) {
                        items(filtered, key = { it.id }) { item ->
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .clickable {
                                        if (query.isNotBlank()) {
                                            onRecordQuery(query)
                                        }
                                        when (item.type) {
                                            QuickCommandType.DOCUMENT -> {
                                                val docId = item.id.removePrefix("doc_").toLongOrNull()
                                                if (docId != null) {
                                                    onDismiss()
                                                    onSelectDocument(docId)
                                                }
                                            }
                                            QuickCommandType.FOLDER -> {
                                                val folderId = item.id.removePrefix("folder_").toLongOrNull()
                                                if (folderId != null) {
                                                    onDismiss()
                                                    onSelectFolder(folderId)
                                                }
                                            }
                                            QuickCommandType.CATEGORY -> {
                                                val catKey = item.id.removePrefix("cat_")
                                                val category = DocumentCategory.entries.firstOrNull { it.key == catKey }
                                                if (category != null) {
                                                    onDismiss()
                                                    onSelectCategory(category)
                                                }
                                            }
                                            QuickCommandType.FILTER -> {
                                                val colKey = item.id.removePrefix("filter_")
                                                val col = FilesSmartCollection.entries.firstOrNull { it.key == colKey }
                                                if (col != null) {
                                                    onDismiss()
                                                    onSelectSmartCollection(col)
                                                }
                                            }
                                            QuickCommandType.TAG -> {
                                                val tag = item.id.removePrefix("tag_")
                                                if (tag.isNotBlank()) {
                                                    onDismiss()
                                                    onSelectTag(tag)
                                                }
                                            }
                                            else -> {
                                                onDismiss()
                                                onSelectAction(item)
                                            }
                                        }
                                    }
                                    .testTag("quick_command_item_${item.id}")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = when (item.type) {
                                            QuickCommandType.DOCUMENT -> Icons.Rounded.Description
                                            QuickCommandType.FOLDER -> Icons.Rounded.Folder
                                            QuickCommandType.CATEGORY -> Icons.Rounded.Category
                                            QuickCommandType.FILTER -> Icons.Rounded.FilterList
                                            QuickCommandType.TAG -> Icons.AutoMirrored.Rounded.Label
                                            QuickCommandType.TOOL -> Icons.Rounded.AutoAwesome
                                            QuickCommandType.ACTION -> Icons.Rounded.Settings
                                        },
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = item.title,
                                            style = MaterialTheme.typography.titleSmall,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        if (item.subtitle.isNotBlank()) {
                                            Text(
                                                text = item.subtitle,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = if (item.isRecent) {
                                            MaterialTheme.colorScheme.primaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.secondaryContainer
                                        }
                                    ) {
                                        Text(
                                            text = if (item.isRecent) "Son" else item.type.label,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (item.isRecent) {
                                                MaterialTheme.colorScheme.onPrimaryContainer
                                            } else {
                                                MaterialTheme.colorScheme.onSecondaryContainer
                                            },
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                            }
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                        }
                    }
                }
                Spacer(modifier = Modifier.height(2.dp))
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Kapat")
            }
        }
    )
}
