package com.example.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.History
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Icon
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.DocumentWithPages
import com.example.data.PageEntity
import com.example.scanner.DocumentCategory
import java.io.File

data class ThumbnailIntegrityAudit(
    val totalPages: Int,
    val healthyPages: Int,
    val fallbackOriginalPages: Int,
    val missingPages: Int,
    val missingPageNumbers: List<Int>
) {
    val hasMissingPages: Boolean get() = missingPages > 0
    val hasFallbackPages: Boolean get() = fallbackOriginalPages > 0
}

/**
 * Returns every [PageEntity] in [doc] whose processed and original files are both missing on disk.
 */
fun findMissingPagesForCleanup(doc: DocumentWithPages): List<PageEntity> =
    doc.sortedPages.filter { page ->
        val processed = page.processedPath.trim()
        val original = page.originalPath.trim()
        val processedExists = processed.isNotEmpty() && File(processed).exists()
        val originalExists = original.isNotEmpty() && File(original).exists()
        !processedExists && !originalExists
    }

/**
 * Checks every scanned page of [doc] on disk to distinguish:
 * - healthy processed page files,
 * - pages safely falling back to their original image,
 * - pages whose files are missing on disk.
 */
fun auditDocumentPageThumbnails(doc: DocumentWithPages): ThumbnailIntegrityAudit {
    val pages = doc.sortedPages
    var healthy = 0
    var fallback = 0
    val missingNums = mutableListOf<Int>()

    pages.forEachIndexed { index, page ->
        val processed = page.processedPath.trim()
        val original = page.originalPath.trim()
        when {
            processed.isNotEmpty() && File(processed).exists() -> healthy++
            original.isNotEmpty() && File(original).exists() -> fallback++
            else -> missingNums.add(index + 1)
        }
    }

    return ThumbnailIntegrityAudit(
        totalPages = pages.size,
        healthyPages = healthy,
        fallbackOriginalPages = fallback,
        missingPages = missingNums.size,
        missingPageNumbers = missingNums
    )
}

data class DocumentCategorySearchGroup(
    val category: DocumentCategory,
    val documents: List<DocumentWithPages>
)

/**
 * Groups matching documents by their [DocumentCategory] in canonical category order,
 * omitting empty groups.
 */
fun groupDocumentsByCategoryForSearch(
    documents: List<DocumentWithPages>
): List<DocumentCategorySearchGroup> {
    if (documents.isEmpty()) return emptyList()
    val grouped = documents.groupBy { doc ->
        val parsed = DocumentCategory.fromKey(doc.document.categoryKey)
        if (parsed == DocumentCategory.ALL) DocumentCategory.OTHER else parsed
    }
    return DocumentCategory.entries
        .filter { it != DocumentCategory.ALL }
        .mapNotNull { category ->
            val items = grouped[category]
            if (items.isNullOrEmpty()) null else DocumentCategorySearchGroup(category, items)
        }
}

@Composable
fun RecentSearchChipsRow(
    queries: List<String>,
    onSelectQuery: (String) -> Unit,
    onRemoveQuery: (String) -> Unit,
    onClearAll: () -> Unit,
    modifier: Modifier = Modifier,
    testTagPrefix: String = "recent_search"
) {
    if (queries.isEmpty()) return
    LazyRow(
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 2.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .testTag("${testTagPrefix}_row")
    ) {
        item(key = "header") {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.padding(end = 2.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.History,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(15.dp)
                )
                Text(
                    text = "Son:",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        items(queries, key = { it }) { query ->
            InputChip(
                selected = false,
                onClick = { onSelectQuery(query) },
                label = {
                    Text(
                        text = query,
                        style = MaterialTheme.typography.labelSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                trailingIcon = {
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(18.dp)
                            .clickable(onClick = { onRemoveQuery(query) })
                            .testTag("${testTagPrefix}_remove_$query"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "$query aramasını kaldır",
                            modifier = Modifier.size(14.dp)
                        )
                    }
                },
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.testTag("${testTagPrefix}_chip_$query")
            )
        }
        item(key = "clear_all") {
            AssistChip(
                onClick = onClearAll,
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Rounded.DeleteSweep,
                        contentDescription = null,
                        modifier = Modifier.size(15.dp)
                    )
                },
                label = {
                    Text(
                        text = "Temizle",
                        style = MaterialTheme.typography.labelSmall
                    )
                },
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.testTag("${testTagPrefix}_clear_all")
            )
        }
    }
}
