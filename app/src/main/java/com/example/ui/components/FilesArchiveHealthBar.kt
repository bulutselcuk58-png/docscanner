package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.DocumentScanner
import androidx.compose.material.icons.rounded.FolderOff
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp

data class FilesArchiveHealthSummary(
    val emptyFolderCount: Int,
    val missingOcrCount: Int,
    val lockedCount: Int
) {
    val totalActionableIssues: Int
        get() = emptyFolderCount + missingOcrCount
}

internal fun computeFilesArchiveHealthSummary(
    emptyFolderCount: Int,
    missingOcrCount: Int,
    lockedCount: Int
): FilesArchiveHealthSummary = FilesArchiveHealthSummary(
    emptyFolderCount = emptyFolderCount.coerceAtLeast(0),
    missingOcrCount = missingOcrCount.coerceAtLeast(0),
    lockedCount = lockedCount.coerceAtLeast(0)
)

/**
 * Compact one-tap archive health summary strip for FilesScreen.
 * Surfaces empty folder cleanup, missing OCR indexing, and quick vault access only when relevant.
 */
@Composable
internal fun FilesArchiveHealthBar(
    summary: FilesArchiveHealthSummary,
    isOcrIndexing: Boolean,
    onCleanEmptyFolders: () -> Unit,
    onIndexMissingOcr: () -> Unit,
    onOpenVault: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (summary.emptyFolderCount == 0 && summary.missingOcrCount == 0 && summary.lockedCount == 0) return

    LazyRow(
        modifier = modifier
            .fillMaxWidth()
            .testTag("files_archive_health_bar"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (summary.emptyFolderCount > 0) {
            item(key = "health_empty_folders") {
                AssistChip(
                    onClick = onCleanEmptyFolders,
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.FolderOff,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    label = {
                        Text(
                            text = "${summary.emptyFolderCount} boş klasörü temizle",
                            style = MaterialTheme.typography.labelMedium
                        )
                    },
                    colors = AssistChipDefaults.assistChipColors(
                        containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.45f),
                        labelColor = MaterialTheme.colorScheme.error
                    ),
                    modifier = Modifier.testTag("files_clean_empty_folders_banner")
                )
            }
        }
        if (summary.missingOcrCount > 0 && !isOcrIndexing) {
            item(key = "health_missing_ocr") {
                AssistChip(
                    onClick = onIndexMissingOcr,
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.DocumentScanner,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    label = {
                        Text(
                            text = "OCR Eksik (${summary.missingOcrCount}) • İndeksle",
                            style = MaterialTheme.typography.labelMedium
                        )
                    },
                    colors = AssistChipDefaults.assistChipColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                        labelColor = MaterialTheme.colorScheme.onPrimaryContainer
                    ),
                    modifier = Modifier.testTag("files_health_index_ocr_chip")
                )
            }
        }
        if (summary.lockedCount > 0) {
            item(key = "health_vault_count") {
                AssistChip(
                    onClick = onOpenVault,
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.Lock,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    label = {
                        Text(
                            text = "Kasa (${summary.lockedCount})",
                            style = MaterialTheme.typography.labelMedium
                        )
                    },
                    modifier = Modifier.testTag("files_health_vault_chip")
                )
            }
        }
    }
}
