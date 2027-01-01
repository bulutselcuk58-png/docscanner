package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.CropFree
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

/**
 * Counts how many daily automation quick toggles are currently active (0..4).
 */
fun computeEnabledQuickSettingsCount(
    autoEdge: Boolean,
    autoCapture: Boolean,
    autoEnhance: Boolean,
    autoOcr: Boolean
): Int {
    var count = 0
    if (autoEdge) count++
    if (autoCapture) count++
    if (autoEnhance) count++
    if (autoOcr) count++
    return count
}

@Composable
fun SettingsQuickTogglesStrip(
    autoEdge: Boolean,
    autoCapture: Boolean,
    autoEnhance: Boolean,
    autoOcr: Boolean,
    onToggleAutoEdge: (Boolean) -> Unit,
    onToggleAutoCapture: (Boolean) -> Unit,
    onToggleAutoEnhance: (Boolean) -> Unit,
    onToggleAutoOcr: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val activeCount = computeEnabledQuickSettingsCount(autoEdge, autoCapture, autoEnhance, autoOcr)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("settings_quick_toggles_strip"),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Hızlı Otomasyon Anahtarları",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = MaterialTheme.colorScheme.primaryContainer
            ) {
                Text(
                    text = "$activeCount/4 aktif",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                )
            }
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            SettingsQuickTogglePill(
                label = "Oto Kenar",
                icon = Icons.Rounded.CropFree,
                checked = autoEdge,
                onClick = { onToggleAutoEdge(!autoEdge) },
                testTag = "settings_quick_auto_edge"
            )
            SettingsQuickTogglePill(
                label = "Oto Çekim",
                icon = Icons.Rounded.CameraAlt,
                checked = autoCapture,
                onClick = { onToggleAutoCapture(!autoCapture) },
                testTag = "settings_quick_auto_capture"
            )
            SettingsQuickTogglePill(
                label = "Oto İyileştir",
                icon = Icons.Rounded.AutoAwesome,
                checked = autoEnhance,
                onClick = { onToggleAutoEnhance(!autoEnhance) },
                testTag = "settings_quick_auto_enhance"
            )
            SettingsQuickTogglePill(
                label = "Oto OCR",
                icon = Icons.Rounded.TextFields,
                checked = autoOcr,
                onClick = { onToggleAutoOcr(!autoOcr) },
                testTag = "settings_quick_auto_ocr"
            )
        }
    }
}

@Composable
private fun SettingsQuickTogglePill(
    label: String,
    icon: ImageVector,
    checked: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = if (checked) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(
            width = if (checked) 1.4.dp else 1.dp,
            color = if (checked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = Modifier
            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (checked) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (checked) FontWeight.Bold else FontWeight.Medium,
                color = if (checked) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                maxLines = 1
            )
        }
    }
}
