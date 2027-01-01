package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.rounded.AspectRatio
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.CropDin
import androidx.compose.material.icons.rounded.CropFree
import androidx.compose.material.icons.rounded.CropLandscape
import androidx.compose.material.icons.rounded.CropPortrait
import androidx.compose.material.icons.rounded.DynamicFeed
import androidx.compose.material.icons.rounded.Receipt
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.scanner.DocumentQuad
import com.example.scanner.NormPoint
import com.example.ui.theme.ScannerLaserCyan
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

/**
 * Aspect-ratio lock presets for quick one-tap crop framing on documents, IDs, and receipts.
 */
enum class CropAspectPreset(
    val label: String,
    /** Desired output width / height ratio, or null when free-form. */
    val widthOverHeight: Float?,
    val icon: ImageVector,
    val testTagSuffix: String
) {
    FREE("Serbest", null, Icons.Rounded.CropFree, "free"),
    A4_PORTRAIT("A4 Dikey", 210f / 297f, Icons.Rounded.CropPortrait, "a4_portrait"),
    A4_LANDSCAPE("A4 Yatay", 297f / 210f, Icons.Rounded.CropLandscape, "a4_landscape"),
    ID_CARD("Kimlik", 85.6f / 54.0f, Icons.Rounded.Badge, "id_card"),
    SQUARE("Kare", 1f, Icons.Rounded.CropDin, "square"),
    RECEIPT("Fiş", 0.45f, Icons.Rounded.Receipt, "receipt")
}

/**
 * Computes a centered, bounded rectangular [DocumentQuad] matching [preset]'s real-world
 * width/height ratio inside an image whose natural ratio is [imageAspectWOverH].
 */
fun buildAspectLockedQuad(
    currentQuad: DocumentQuad,
    preset: CropAspectPreset,
    imageAspectWOverH: Float
): DocumentQuad {
    val targetRatio = preset.widthOverHeight ?: return currentQuad.coerceInBounds()
    val safeImgAspect = if (imageAspectWOverH.isFinite() && imageAspectWOverH in 0.25f..4.0f) {
        imageAspectWOverH
    } else {
        0.75f
    }

    val safeCurrent = currentQuad.coerceInBounds()
    val xs = listOf(safeCurrent.topLeft.x, safeCurrent.topRight.x, safeCurrent.bottomRight.x, safeCurrent.bottomLeft.x)
    val ys = listOf(safeCurrent.topLeft.y, safeCurrent.topRight.y, safeCurrent.bottomRight.y, safeCurrent.bottomLeft.y)
    val centerX = ((xs.minOrNull() ?: 0f) + (xs.maxOrNull() ?: 1f)) * 0.5f
    val centerY = ((ys.minOrNull() ?: 0f) + (ys.maxOrNull() ?: 1f)) * 0.5f

    // Desired ratio in normalized image coordinates (normW * safeImgAspect / normH = targetRatio)
    val normRatio = (targetRatio / safeImgAspect).coerceIn(0.15f, 6.0f)
    val baseSpanW = ((xs.maxOrNull() ?: 0.94f) - (xs.minOrNull() ?: 0.06f)).coerceIn(0.28f, 0.92f)
    val baseSpanH = ((ys.maxOrNull() ?: 0.94f) - (ys.minOrNull() ?: 0.06f)).coerceIn(0.28f, 0.92f)
    val area = baseSpanW * baseSpanH

    var w = kotlin.math.sqrt(area * normRatio)
    var h = w / normRatio
    val maxDim = 0.92f
    if (w > maxDim) {
        val scale = maxDim / w
        w *= scale
        h *= scale
    }
    if (h > maxDim) {
        val scale = maxDim / h
        w *= scale
        h *= scale
    }
    w = max(0.18f, min(w, 0.94f))
    h = max(0.18f, min(h, 0.94f))

    val halfW = w * 0.5f
    val halfH = h * 0.5f
    val cx = centerX.coerceIn(halfW + 0.02f, 1f - halfW - 0.02f)
    val cy = centerY.coerceIn(halfH + 0.02f, 1f - halfH - 0.02f)

    return DocumentQuad(
        topLeft = NormPoint(cx - halfW, cy - halfH),
        topRight = NormPoint(cx + halfW, cy - halfH),
        bottomRight = NormPoint(cx + halfW, cy + halfH),
        bottomLeft = NormPoint(cx - halfW, cy + halfH)
    ).coerceInBounds()
}

/**
 * Computes maximum edge skew angle (degrees) across the top and bottom edges of [quad].
 */
fun computeQuadTopBottomSkewDegrees(quad: DocumentQuad, imageAspectWOverH: Float): Float {
    val top = computeEdgeAngleDeviationDegrees(quad.topLeft, quad.topRight, imageAspectWOverH)
    val bottom = computeEdgeAngleDeviationDegrees(quad.bottomLeft, quad.bottomRight, imageAspectWOverH)
    return max(abs(top), abs(bottom))
}

fun formatBatchApplyRatioLabel(pageCount: Int): String =
    if (pageCount > 1) "Oranı Tümü ($pageCount)" else "Tümü"

@Composable
fun CropAspectPresetsBar(
    selectedPreset: CropAspectPreset,
    pendingPageCount: Int,
    enabled: Boolean,
    onSelectPreset: (CropAspectPreset) -> Unit,
    onApplyQuadToAllPages: (() -> Unit)?,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .testTag("crop_aspect_presets_bar"),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = Icons.Rounded.AspectRatio,
            contentDescription = "Kırpma en-boy oranı",
            tint = ScannerLaserCyan.copy(alpha = 0.85f),
            modifier = Modifier
                .padding(end = 2.dp)
                .size(16.dp)
        )
        CropAspectPreset.entries.forEach { preset ->
            val active = preset == selectedPreset
            Surface(
                onClick = { onSelectPreset(preset) },
                enabled = enabled,
                color = if (active) ScannerLaserCyan.copy(alpha = 0.24f) else Color.White.copy(alpha = 0.08f),
                border = BorderStroke(
                    width = if (active) 1.3.dp else 1.dp,
                    color = if (active) ScannerLaserCyan else Color.White.copy(alpha = 0.2f)
                ),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                    .testTag("crop_aspect_preset_${preset.testTagSuffix}")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = preset.icon,
                        contentDescription = null,
                        tint = if (active) ScannerLaserCyan else Color.White.copy(alpha = 0.85f),
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = preset.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (active) ScannerLaserCyan else Color.White.copy(alpha = 0.92f),
                        fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                        maxLines = 1
                    )
                }
            }
        }
        if (pendingPageCount > 1 && onApplyQuadToAllPages != null) {
            Spacer(modifier = Modifier.width(2.dp))
            Surface(
                onClick = onApplyQuadToAllPages,
                enabled = enabled,
                color = ScannerLaserCyan.copy(alpha = 0.16f),
                border = BorderStroke(1.dp, ScannerLaserCyan.copy(alpha = 0.65f)),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                    .testTag("crop_apply_quad_all_pages_button")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DynamicFeed,
                        contentDescription = "Aktif kırpma çerçevesini tüm sayfalara uygula",
                        tint = ScannerLaserCyan,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = formatBatchApplyRatioLabel(pendingPageCount),
                        style = MaterialTheme.typography.labelSmall,
                        color = ScannerLaserCyan,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                }
            }
        }
    }
}
