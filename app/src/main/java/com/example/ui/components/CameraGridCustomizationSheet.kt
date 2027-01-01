package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Grid3x3
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.scanner.CAMERA_GRID_MAX_OPACITY
import com.example.scanner.CAMERA_GRID_MAX_STROKE_DP
import com.example.scanner.CAMERA_GRID_MIN_OPACITY
import com.example.scanner.CAMERA_GRID_MIN_STROKE_DP
import com.example.scanner.CameraGridColor
import com.example.scanner.CameraGridCustomization
import com.example.scanner.CameraGridGuide
import com.example.scanner.CameraGridLineStyle
import com.example.ui.theme.OnOpticalTealDark
import com.example.ui.theme.ScannerHudSurface
import com.example.ui.theme.ScannerLaserCyan
import com.example.ui.theme.ScannerLevelGreen
import com.example.ui.theme.ScannerWarningAmber
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Compact dark-glass bottom panel overlaid on the live camera viewfinder so users can tweak
 * the 3x3 alignment grid's mode, color, style, opacity, thickness, crosshair, and intersection
 * dots while seeing live updates immediately on the viewfinder.
 */
@Composable
fun CameraGridCustomizationPanel(
    gridGuide: CameraGridGuide,
    customization: CameraGridCustomization,
    onSelectGridGuide: (CameraGridGuide) -> Unit,
    onUpdateCustomization: (CameraGridCustomization) -> Unit,
    onDone: () -> Unit,
    modifier: Modifier = Modifier
) {
    val safe = customization.sanitized()
    Surface(
        color = ScannerHudSurface.copy(alpha = 0.94f),
        border = BorderStroke(1.dp, ScannerLaserCyan.copy(alpha = 0.32f)),
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        modifier = modifier
            .fillMaxWidth()
            .testTag("camera_grid_customization_panel")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Grid3x3,
                        contentDescription = null,
                        tint = ScannerLaserCyan,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = "Izgara Özelleştirme",
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Surface(
                        onClick = {
                            onSelectGridGuide(CameraGridGuide.THIRDS)
                            onUpdateCustomization(CameraGridCustomization())
                        },
                        color = Color.White.copy(alpha = 0.08f),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.2f)),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                            .testTag("grid_sheet_reset_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.RestartAlt,
                                contentDescription = "Varsayılanlara sıfırla",
                                tint = Color.White,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "Sıfırla",
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White
                            )
                        }
                    }

                    Button(
                        onClick = onDone,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ScannerLaserCyan,
                            contentColor = OnOpticalTealDark
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("grid_sheet_done_button")
                    ) {
                        Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Tamam", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                    }
                }
            }

            // Grid Guide Mode chips
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CameraGridGuide.entries.forEach { guide ->
                    FilterChip(
                        selected = gridGuide == guide,
                        onClick = { onSelectGridGuide(guide) },
                        label = { Text(guide.label, maxLines = 1) },
                        colors = darkPanelChipColors(),
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("grid_sheet_mode_${guide.name.lowercase()}")
                    )
                }
            }

            // Color selector + Solid / Dashed style
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                CameraGridColor.entries.forEach { colorOpt ->
                    val selected = safe.color == colorOpt
                    val swatchColor = when (colorOpt) {
                        CameraGridColor.AUTO -> ScannerLaserCyan
                        CameraGridColor.WHITE -> Color.White
                        CameraGridColor.CYAN -> ScannerLaserCyan
                        CameraGridColor.AMBER -> ScannerWarningAmber
                        CameraGridColor.GREEN -> ScannerLevelGreen
                    }
                    Surface(
                        onClick = { onUpdateCustomization(safe.copy(color = colorOpt)) },
                        color = if (selected) ScannerLaserCyan.copy(alpha = 0.2f) else Color.White.copy(alpha = 0.08f),
                        border = BorderStroke(
                            width = if (selected) 1.5.dp else 1.dp,
                            color = if (selected) ScannerLaserCyan else Color.White.copy(alpha = 0.2f)
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                            .testTag("grid_sheet_color_${colorOpt.testTagSuffix}")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(14.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (colorOpt == CameraGridColor.AUTO) {
                                            Brush.linearGradient(listOf(Color.White, ScannerLevelGreen, ScannerLaserCyan))
                                        } else {
                                            Brush.linearGradient(listOf(swatchColor, swatchColor))
                                        }
                                    )
                            )
                            Text(
                                text = colorOpt.label,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (selected) ScannerLaserCyan else Color.White,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            // Line style selector
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Çizgi Stili",
                    style = MaterialTheme.typography.labelMedium,
                    color = Color.White.copy(alpha = 0.85f),
                    modifier = Modifier.weight(1f)
                )
                CameraGridLineStyle.entries.forEach { style ->
                    FilterChip(
                        selected = safe.lineStyle == style,
                        onClick = { onUpdateCustomization(safe.copy(lineStyle = style)) },
                        label = { Text(style.label, maxLines = 1) },
                        colors = darkPanelChipColors(),
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("grid_sheet_style_${style.testTagSuffix}")
                    )
                }
            }

            // Opacity slider
            Column(verticalArrangement = Arrangement.spacedBy(0.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Opaklık",
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White.copy(alpha = 0.85f)
                    )
                    Text(
                        text = "%${(safe.opacity * 100f).roundToInt()}",
                        style = MaterialTheme.typography.labelMedium,
                        color = ScannerLaserCyan,
                        fontWeight = FontWeight.Bold
                    )
                }
                Slider(
                    value = safe.opacity,
                    onValueChange = { onUpdateCustomization(safe.copy(opacity = it)) },
                    valueRange = CAMERA_GRID_MIN_OPACITY..CAMERA_GRID_MAX_OPACITY,
                    colors = SliderDefaults.colors(
                        thumbColor = ScannerLaserCyan,
                        activeTrackColor = ScannerLaserCyan
                    ),
                    modifier = Modifier.testTag("grid_sheet_opacity_slider")
                )
            }

            // Stroke thickness slider
            Column(verticalArrangement = Arrangement.spacedBy(0.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Çizgi Kalınlığı",
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White.copy(alpha = 0.85f)
                    )
                    Text(
                        text = String.format(Locale.US, "%.1f dp", safe.strokeWidthDp),
                        style = MaterialTheme.typography.labelMedium,
                        color = ScannerLaserCyan,
                        fontWeight = FontWeight.Bold
                    )
                }
                Slider(
                    value = safe.strokeWidthDp,
                    onValueChange = { onUpdateCustomization(safe.copy(strokeWidthDp = it)) },
                    valueRange = CAMERA_GRID_MIN_STROKE_DP..CAMERA_GRID_MAX_STROKE_DP,
                    colors = SliderDefaults.colors(
                        thumbColor = ScannerLaserCyan,
                        activeTrackColor = ScannerLaserCyan
                    ),
                    modifier = Modifier.testTag("grid_sheet_thickness_slider")
                )
            }

            // Toggles row for center crosshair and 3x3 intersection anchor dots
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                GridOverlayCompactSwitch(
                    label = "Merkez Artı",
                    checked = safe.showCenterCrosshair,
                    onCheckedChange = { onUpdateCustomization(safe.copy(showCenterCrosshair = it)) },
                    testTag = "grid_sheet_crosshair_switch",
                    modifier = Modifier.weight(1f)
                )
                GridOverlayCompactSwitch(
                    label = "Kesişim Noktaları",
                    checked = safe.showIntersectionDots,
                    onCheckedChange = { onUpdateCustomization(safe.copy(showIntersectionDots = it)) },
                    testTag = "grid_sheet_dots_switch",
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

/**
 * Dialog wrapper with a live miniature viewfinder preview used inside [com.example.ui.screens.SettingsScreen].
 */
@Composable
fun CameraGridCustomizationDialog(
    gridGuide: CameraGridGuide,
    customization: CameraGridCustomization,
    onSelectGridGuide: (CameraGridGuide) -> Unit,
    onUpdateCustomization: (CameraGridCustomization) -> Unit,
    onDismiss: () -> Unit
) {
    val safe = customization.sanitized()
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("3×3 Izgara Görünümü") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Live miniature preview simulating a light sheet on a dark desk
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(132.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color(0xFF1F242B))
                        .padding(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.72f)
                            .height(104.dp)
                            .align(Alignment.Center)
                            .clip(RoundedCornerShape(4.dp))
                            .background(Color(0xFFEBEFF4))
                    )
                    Canvas(modifier = Modifier.matchParentSize()) {
                        val spec = computeGridOverlayVisibilitySpec(
                            isLowLight = false,
                            isPerspectiveLevel = false,
                            defaultAccent = ScannerLaserCyan
                        )
                        val cornerSpec = computeAnimatedCornerFrameSpec(
                            baseLegLengthPx = 14.dp.toPx(),
                            breathFraction = 0.25f,
                            lockProgress = 0f,
                            isLowLight = false,
                            detected = false
                        )
                        drawViewfinderAlignmentGrid(
                            gridGuide = if (gridGuide == CameraGridGuide.NONE) CameraGridGuide.THIRDS else gridGuide,
                            contentLeft = 0f,
                            contentTop = 0f,
                            contentWidth = size.width,
                            contentHeight = size.height,
                            visibilitySpec = spec,
                            cornerSpec = cornerSpec,
                            isLowLight = false,
                            rollDegrees = 0f,
                            pitchDegrees = 0f,
                            isLevel = false,
                            showSpiritLevel = false,
                            customization = safe
                        )
                    }
                }

                // Grid mode chips
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    CameraGridGuide.entries.forEach { guide ->
                        FilterChip(
                            selected = gridGuide == guide,
                            onClick = { onSelectGridGuide(guide) },
                            label = { Text(guide.label) }
                        )
                    }
                }

                // Color chips
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    CameraGridColor.entries.forEach { colorOpt ->
                        FilterChip(
                            selected = safe.color == colorOpt,
                            onClick = { onUpdateCustomization(safe.copy(color = colorOpt)) },
                            label = { Text(colorOpt.label) }
                        )
                    }
                }

                // Line style chips
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Çizgi Stili",
                        style = MaterialTheme.typography.labelLarge,
                        modifier = Modifier.weight(1f)
                    )
                    CameraGridLineStyle.entries.forEach { style ->
                        FilterChip(
                            selected = safe.lineStyle == style,
                            onClick = { onUpdateCustomization(safe.copy(lineStyle = style)) },
                            label = { Text(style.label) }
                        )
                    }
                }

                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Opaklık", style = MaterialTheme.typography.labelLarge)
                        Text("%${(safe.opacity * 100f).roundToInt()}", style = MaterialTheme.typography.labelLarge)
                    }
                    Slider(
                        value = safe.opacity,
                        onValueChange = { onUpdateCustomization(safe.copy(opacity = it)) },
                        valueRange = CAMERA_GRID_MIN_OPACITY..CAMERA_GRID_MAX_OPACITY
                    )
                }

                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Çizgi Kalınlığı", style = MaterialTheme.typography.labelLarge)
                        Text(String.format(Locale.US, "%.1f dp", safe.strokeWidthDp), style = MaterialTheme.typography.labelLarge)
                    }
                    Slider(
                        value = safe.strokeWidthDp,
                        onValueChange = { onUpdateCustomization(safe.copy(strokeWidthDp = it)) },
                        valueRange = CAMERA_GRID_MIN_STROKE_DP..CAMERA_GRID_MAX_STROKE_DP
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Merkez Artı İşareti", style = MaterialTheme.typography.bodyMedium)
                    Switch(
                        checked = safe.showCenterCrosshair,
                        onCheckedChange = { onUpdateCustomization(safe.copy(showCenterCrosshair = it)) }
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("3×3 Kesişim Noktaları", style = MaterialTheme.typography.bodyMedium)
                    Switch(
                        checked = safe.showIntersectionDots,
                        onCheckedChange = { onUpdateCustomization(safe.copy(showIntersectionDots = it)) }
                    )
                }
            }
        },
        dismissButton = {
            TextButton(
                onClick = {
                    onSelectGridGuide(CameraGridGuide.THIRDS)
                    onUpdateCustomization(CameraGridCustomization())
                }
            ) {
                Text("Sıfırla")
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Tamam")
            }
        }
    )
}

@Composable
private fun GridOverlayCompactSwitch(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    Surface(
        color = Color.White.copy(alpha = 0.06f),
        border = BorderStroke(1.dp, if (checked) ScannerLaserCyan.copy(alpha = 0.5f) else Color.White.copy(alpha = 0.16f)),
        shape = RoundedCornerShape(12.dp),
        modifier = modifier
            .defaultMinSize(minHeight = 48.dp)
            .clickable { onCheckedChange(!checked) }
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = Color.White,
                maxLines = 1,
                modifier = Modifier.weight(1f)
            )
            Switch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = OnOpticalTealDark,
                    checkedTrackColor = ScannerLaserCyan
                )
            )
        }
    }
}

@Composable
private fun darkPanelChipColors() = FilterChipDefaults.filterChipColors(
    containerColor = Color.White.copy(alpha = 0.08f),
    labelColor = Color.White.copy(alpha = 0.88f),
    selectedContainerColor = ScannerLaserCyan.copy(alpha = 0.24f),
    selectedLabelColor = ScannerLaserCyan
)
