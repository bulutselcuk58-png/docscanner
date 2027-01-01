package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.ViewList
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.ViewAgenda
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

/**
 * Controls how tool banners render inside ToolsScreen: spacious detailed cards or dense compact rows.
 */
enum class ToolsDensityMode(val label: String) {
    DETAILED("Detaylı"),
    COMPACT("Kompakt");

    fun toggle(): ToolsDensityMode = if (this == DETAILED) COMPACT else DETAILED
}

/**
 * Pure-Kotlin helper formatting the search result summary header for ToolsScreen.
 */
internal fun computeToolsFilterSummary(toolCount: Int, docCount: Int): String = when {
    toolCount <= 0 && docCount <= 0 -> "Sonuç yok"
    docCount <= 0 -> "$toolCount araç bulundu"
    toolCount <= 0 -> "$docCount belge bulundu"
    else -> "$toolCount araç • $docCount belge"
}

/**
 * Toggle chip switching ToolsScreen between Detailed and Compact card density.
 */
@Composable
internal fun ToolsDensityToggleChip(
    mode: ToolsDensityMode,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier
) {
    FilterChip(
        selected = mode == ToolsDensityMode.COMPACT,
        onClick = onToggle,
        leadingIcon = {
            Icon(
                imageVector = if (mode == ToolsDensityMode.COMPACT) {
                    Icons.AutoMirrored.Rounded.ViewList
                } else {
                    Icons.Rounded.ViewAgenda
                },
                contentDescription = null,
                modifier = Modifier.size(16.dp)
            )
        },
        label = { Text(mode.label, maxLines = 1) },
        modifier = modifier.testTag("tools_density_toggle")
    )
}

/**
 * Reusable full-width tool banner card supporting both Detailed and Compact densities.
 */
@Composable
internal fun ToolsWideBannerCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    onClick: () -> Unit,
    densityMode: ToolsDensityMode = ToolsDensityMode.DETAILED,
    accentColor: Color = MaterialTheme.colorScheme.primary,
    highlighted: Boolean = false,
    testTag: String,
    modifier: Modifier = Modifier
) {
    val isCompact = densityMode == ToolsDensityMode.COMPACT
    val containerColor = if (highlighted) {
        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
    } else {
        MaterialTheme.colorScheme.surface
    }
    val borderColor = if (highlighted) {
        MaterialTheme.colorScheme.primary.copy(alpha = 0.30f)
    } else {
        accentColor.copy(alpha = 0.28f)
    }
    val iconBoxColor = if (highlighted) MaterialTheme.colorScheme.primary else accentColor.copy(alpha = 0.14f)
    val iconTint = if (highlighted) MaterialTheme.colorScheme.onPrimary else accentColor
    val titleColor = if (highlighted) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
    val subtitleColor = if (highlighted) {
        MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(if (isCompact) 14.dp else 18.dp),
        color = containerColor,
        border = BorderStroke(1.dp, borderColor),
        modifier = modifier
            .fillMaxWidth()
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = if (isCompact) 12.dp else 14.dp, vertical = if (isCompact) 10.dp else 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(if (isCompact) 10.dp else 12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(if (isCompact) 32.dp else 40.dp)
                    .clip(RoundedCornerShape(if (isCompact) 9.dp else 11.dp))
                    .background(iconBoxColor),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(if (isCompact) 18.dp else 22.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = titleColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (!isCompact) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = subtitleColor,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                contentDescription = null,
                tint = subtitleColor.copy(alpha = 0.7f),
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

/**
 * Reusable half-width tool card for paired feature rows in ToolsScreen.
 */
@Composable
internal fun ToolsCompactHalfCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    onClick: () -> Unit,
    densityMode: ToolsDensityMode = ToolsDensityMode.DETAILED,
    accentColor: Color = MaterialTheme.colorScheme.primary,
    testTag: String,
    modifier: Modifier = Modifier
) {
    val isCompact = densityMode == ToolsDensityMode.COMPACT
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(if (isCompact) 14.dp else 18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.28f)),
        modifier = modifier.testTag(testTag)
    ) {
        if (isCompact) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(accentColor.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(17.dp)
                    )
                }
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
            }
        } else {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(accentColor.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(icon, contentDescription = null, tint = accentColor)
                }
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

/**
 * Clean empty-state card shown when Tools search matches neither tools nor documents.
 */
@Composable
internal fun ToolsSearchEmptyState() {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Search,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(36.dp)
            )
            Text(
                text = "Eşleşen araç veya belge bulunamadı",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Farklı bir anahtar kelime veya kategori deneyin.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
