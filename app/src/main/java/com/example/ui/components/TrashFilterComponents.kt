package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.DocumentWithPages
import com.example.scanner.DocumentCategory
import com.example.ui.screens.computeTrashDaysRemaining

enum class TrashExpirationFilter(val label: String) {
    ALL("Tümü"),
    EXPIRING_SOON("Son 3 Gün"),
    THIS_WEEK("Son 7 Gün")
}

fun filterTrashedDocuments(
    docs: List<DocumentWithPages>,
    query: String,
    selectedCategory: DocumentCategory,
    expirationFilter: TrashExpirationFilter,
    retentionDays: Int,
    nowMs: Long
): List<DocumentWithPages> {
    val normalizedQuery = normalizeTurkishSearch(query)
    return docs.filter { dwp ->
        val doc = dwp.document
        val matchesCategory = selectedCategory == DocumentCategory.ALL ||
            DocumentCategory.fromKey(doc.categoryKey) == selectedCategory

        val daysLeft = computeTrashDaysRemaining(
            deletedAtMs = doc.deletedAt ?: nowMs,
            nowMs = nowMs,
            retentionDays = retentionDays
        )
        val matchesExpiration = when (expirationFilter) {
            TrashExpirationFilter.ALL -> true
            TrashExpirationFilter.EXPIRING_SOON -> daysLeft <= 3
            TrashExpirationFilter.THIS_WEEK -> daysLeft <= 7
        }

        val matchesQuery = normalizedQuery.isBlank() || run {
            val haystack = normalizeTurkishSearch(
                "${doc.title} ${doc.tags} ${DocumentCategory.fromKey(doc.categoryKey).label}"
            )
            normalizedQuery.split(' ').filter { it.isNotBlank() }.all { token -> haystack.contains(token) }
        }

        matchesCategory && matchesExpiration && matchesQuery
    }
}

@Composable
fun TrashSearchAndFilterBar(
    query: String,
    selectedCategory: DocumentCategory,
    expirationFilter: TrashExpirationFilter,
    shownCount: Int,
    totalCount: Int,
    hasActiveFilters: Boolean,
    onQueryChange: (String) -> Unit,
    onSelectCategory: (DocumentCategory) -> Unit,
    onSelectExpiration: (TrashExpirationFilter) -> Unit,
    onResetFilters: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        OutlinedTextField(
            value = query,
            onValueChange = onQueryChange,
            placeholder = { Text("Çöp kutusunda ara…", style = MaterialTheme.typography.bodyMedium) },
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
            trailingIcon = {
                if (query.isNotEmpty()) {
                    IconButton(
                        onClick = { onQueryChange("") },
                        modifier = Modifier.testTag("trash_search_clear")
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = "Aramayı temizle")
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("trash_search_input")
        )

        LazyRow(
            contentPadding = PaddingValues(end = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(TrashExpirationFilter.entries) { filter ->
                val selected = expirationFilter == filter
                FilterChip(
                    selected = selected,
                    onClick = { onSelectExpiration(filter) },
                    label = { Text(filter.label, style = MaterialTheme.typography.labelSmall) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = if (filter == TrashExpirationFilter.EXPIRING_SOON) {
                            MaterialTheme.colorScheme.errorContainer
                        } else {
                            MaterialTheme.colorScheme.primaryContainer
                        }
                    ),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("trash_exp_filter_${filter.name.lowercase()}")
                )
            }
            items(DocumentCategory.entries) { cat ->
                val selected = selectedCategory == cat
                FilterChip(
                    selected = selected,
                    onClick = { onSelectCategory(cat) },
                    label = { Text(cat.label, style = MaterialTheme.typography.labelSmall) },
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("trash_cat_filter_${cat.key.lowercase()}")
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = if (hasActiveFilters) "$shownCount / $totalCount belge gösteriliyor" else "Toplam $totalCount belge",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontWeight = FontWeight.Medium
            )
            if (hasActiveFilters) {
                TextButton(
                    onClick = onResetFilters,
                    modifier = Modifier.testTag("trash_reset_filters_button")
                ) {
                    Text("Filtreleri temizle", style = MaterialTheme.typography.labelSmall)
                }
            }
        }
    }
}
