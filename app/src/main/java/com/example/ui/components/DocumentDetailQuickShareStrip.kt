package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Chat
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.scanner.QuickSharePreset

private fun QuickSharePreset.stripIcon(): ImageVector = when (this) {
    QuickSharePreset.WHATSAPP -> Icons.AutoMirrored.Rounded.Chat
    QuickSharePreset.EMAIL -> Icons.Rounded.Email
    QuickSharePreset.ARCHIVE -> Icons.AutoMirrored.Rounded.MenuBook
    QuickSharePreset.PRINT -> Icons.Rounded.Print
    QuickSharePreset.ECO_TWO_UP -> Icons.Rounded.GridView
}

private fun QuickSharePreset.stripShortLabel(): String = when (this) {
    QuickSharePreset.WHATSAPP -> "WhatsApp ≤1.5MB"
    QuickSharePreset.EMAIL -> "E-posta PDF"
    QuickSharePreset.ARCHIVE -> "Arşiv PDF"
    QuickSharePreset.PRINT -> "Baskı Kalitesi"
    QuickSharePreset.ECO_TWO_UP -> "2'li Tasarruf"
}

/**
 * Compact one-tap inline quick-share preset strip for DocumentDetailScreen.
 * Surfaces WhatsApp, E-posta, Baskı, 2'li Tasarruf, current image share, and PDF export
 * options directly below the toolbar without requiring the overflow menu.
 */
@Composable
fun DocumentDetailQuickShareStrip(
    canShareCurrentImage: Boolean,
    onSelectPreset: (QuickSharePreset) -> Unit,
    onShareDefaultPdf: () -> Unit,
    onShareCurrentImage: () -> Unit,
    onOpenExportOptions: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = modifier
            .fillMaxWidth()
            .testTag("detail_quick_share_strip")
    ) {
        LazyRow(
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            item(key = "qs_default_pdf") {
                QuickShareChip(
                    icon = Icons.Rounded.PictureAsPdf,
                    label = "PDF Paylaş",
                    highlighted = true,
                    testTag = "detail_qs_default_pdf",
                    onClick = onShareDefaultPdf
                )
            }
            items(QuickSharePreset.entries, key = { "qs_${it.name}" }) { preset ->
                QuickShareChip(
                    icon = preset.stripIcon(),
                    label = preset.stripShortLabel(),
                    highlighted = false,
                    testTag = "detail_qs_${preset.name.lowercase()}",
                    onClick = { onSelectPreset(preset) }
                )
            }
            if (canShareCurrentImage) {
                item(key = "qs_image") {
                    QuickShareChip(
                        icon = Icons.Rounded.Image,
                        label = "Görsel (JPG)",
                        highlighted = false,
                        testTag = "detail_qs_image",
                        onClick = onShareCurrentImage
                    )
                }
            }
            item(key = "qs_all_options") {
                QuickShareChip(
                    icon = Icons.Rounded.Tune,
                    label = "Ayarlar",
                    highlighted = false,
                    testTag = "detail_qs_options",
                    onClick = onOpenExportOptions
                )
            }
        }
    }
}

@Composable
private fun QuickShareChip(
    icon: ImageVector,
    label: String,
    highlighted: Boolean,
    testTag: String,
    onClick: () -> Unit
) {
    val bgColor = if (highlighted) {
        MaterialTheme.colorScheme.primaryContainer
    } else {
        MaterialTheme.colorScheme.surface
    }
    val borderColor = if (highlighted) {
        MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
    } else {
        MaterialTheme.colorScheme.outlineVariant
    }
    val contentColor = if (highlighted) {
        MaterialTheme.colorScheme.onPrimaryContainer
    } else {
        MaterialTheme.colorScheme.onSurface
    }
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(10.dp),
        color = bgColor,
        border = BorderStroke(1.dp, borderColor),
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (highlighted) contentColor else MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(15.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = if (highlighted) FontWeight.Bold else FontWeight.SemiBold,
                color = contentColor,
                maxLines = 1
            )
        }
    }
}
