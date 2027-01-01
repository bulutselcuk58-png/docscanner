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
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.PriorityHigh
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

enum class QuickStampPreset(
    val id: String,
    val label: String,
    val argbColor: Int,
    val icon: ImageVector
) {
    APPROVED("approved", "ONAYLANDI", 0xFF2E7D32.toInt(), Icons.Rounded.CheckCircle),
    PAID("paid", "ÖDENDİ", 0xFF00695C.toInt(), Icons.Rounded.Payments),
    CONFIDENTIAL("confidential", "GİZLİ", 0xFFC62828.toInt(), Icons.Rounded.Lock),
    COPY("copy", "KOPYA", 0xFF1565C0.toInt(), Icons.Rounded.ContentCopy),
    REVIEWED("reviewed", "İNCELENDİ", 0xFF6A1B9A.toInt(), Icons.Rounded.Verified),
    URGENT("urgent", "ACİL", 0xFFEF6C00.toInt(), Icons.Rounded.PriorityHigh)
}

/**
 * Pure JVM-testable staggered placement helper so consecutive quick stamps stay visible
 * instead of piling directly on top of one another.
 */
fun computeStaggeredStampPosition(existingStampCount: Int): Pair<Float, Float> {
    val idx = existingStampCount.coerceAtLeast(0) % 5
    val centerX = (0.72f - idx * 0.09f).coerceIn(0.24f, 0.78f)
    val centerY = (0.18f + idx * 0.08f).coerceIn(0.16f, 0.76f)
    return centerX to centerY
}

/**
 * One-tap quick stamp chips bar displayed in the Annotate screen Note tool.
 */
@Composable
fun AnnotateQuickStampsBar(
    onStampSelected: (QuickStampPreset) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyRow(
        modifier = modifier
            .fillMaxWidth()
            .testTag("annotate_quick_stamps_bar"),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        contentPadding = PaddingValues(horizontal = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        items(QuickStampPreset.entries, key = { it.id }) { preset ->
            val accent = Color(preset.argbColor)
            Surface(
                onClick = { onStampSelected(preset) },
                color = accent.copy(alpha = 0.2f),
                border = BorderStroke(1.dp, accent.copy(alpha = 0.78f)),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("annotate_quick_stamp_${preset.id}")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = preset.icon,
                        contentDescription = "${preset.label} damgası ekle",
                        tint = Color.White,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = preset.label,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
            }
        }
    }
}
