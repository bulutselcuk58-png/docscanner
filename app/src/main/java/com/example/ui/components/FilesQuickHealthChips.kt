package com.example.ui.components

import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.LabelOff
import androidx.compose.material.icons.automirrored.rounded.TextSnippet
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.DocumentWithPages

enum class FilesHealthFilter(val label: String) {
    NONE("Tümü"),
    UNTAGGED("Etiketsiz"),
    NO_OCR("OCR Yok"),
    MULTI_PAGE("Çok Sayfalı")
}

data class FilesHealthCounts(
    val untaggedCount: Int,
    val noOcrCount: Int,
    val multiPageCount: Int
)

/**
 * Pure JVM-testable hygiene counts calculator for FilesScreen quick filter chips.
 */
fun computeFilesHealthCounts(documents: List<DocumentWithPages>): FilesHealthCounts = FilesHealthCounts(
    untaggedCount = documents.count { it.document.tagList.isEmpty() },
    noOcrCount = documents.count { it.document.extractedText.isBlank() },
    multiPageCount = documents.count { it.pages.size >= 2 }
)

/**
 * Pure JVM-testable predicate matching a document against the selected quick hygiene chip.
 */
fun matchesFilesHealthFilter(
    doc: DocumentWithPages,
    filter: FilesHealthFilter
): Boolean = when (filter) {
    FilesHealthFilter.NONE -> true
    FilesHealthFilter.UNTAGGED -> doc.document.tagList.isEmpty()
    FilesHealthFilter.NO_OCR -> doc.document.extractedText.isBlank()
    FilesHealthFilter.MULTI_PAGE -> doc.pages.size >= 2
}

@Composable
fun FilesHealthFilterChipItem(
    filter: FilesHealthFilter,
    count: Int,
    selected: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier
) {
    val icon = when (filter) {
        FilesHealthFilter.UNTAGGED -> Icons.AutoMirrored.Rounded.LabelOff
        FilesHealthFilter.NO_OCR -> Icons.AutoMirrored.Rounded.TextSnippet
        FilesHealthFilter.MULTI_PAGE -> Icons.Rounded.Layers
        FilesHealthFilter.NONE -> null
    }
    FilterChip(
        selected = selected,
        onClick = onToggle,
        leadingIcon = icon?.let {
            {
                Icon(
                    imageVector = it,
                    contentDescription = null,
                    modifier = Modifier.size(15.dp)
                )
            }
        },
        label = {
            Text(
                text = if (count > 0) "${filter.label} ($count)" else filter.label,
                style = MaterialTheme.typography.labelSmall
            )
        },
        modifier = modifier.testTag("files_health_chip_${filter.name.lowercase()}")
    )
}
