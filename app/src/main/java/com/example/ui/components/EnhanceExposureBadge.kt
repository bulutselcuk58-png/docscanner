package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BrightnessHigh
import androidx.compose.material.icons.rounded.BrightnessLow
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Contrast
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
import com.example.ui.theme.ScannerLevelGreen
import com.example.ui.theme.ScannerWarningAmber

enum class EnhanceExposureStatus(
    val label: String,
    val isWarning: Boolean
) {
    BALANCED("Pozlama Dengeli", false),
    OVEREXPOSED("Aşırı Parlak", true),
    UNDEREXPOSED("Karanlık", true),
    HIGH_CONTRAST("Sert Kontrast", true),
    LOW_CONTRAST("Soluk Kontrast", true)
}

/**
 * Pure JVM-testable live exposure & contrast clipping evaluator for EnhanceScreen sliders.
 */
fun evaluateEnhanceExposure(
    brightness: Float,
    contrast: Float,
    thresholdBias: Float = 0f
): EnhanceExposureStatus = when {
    brightness >= 42f || (brightness >= 28f && contrast >= 1.45f) || thresholdBias >= 0.35f ->
        EnhanceExposureStatus.OVEREXPOSED
    brightness <= -40f || thresholdBias <= -0.35f ->
        EnhanceExposureStatus.UNDEREXPOSED
    contrast >= 1.58f ->
        EnhanceExposureStatus.HIGH_CONTRAST
    contrast <= 0.72f ->
        EnhanceExposureStatus.LOW_CONTRAST
    else -> EnhanceExposureStatus.BALANCED
}

/**
 * Compact overlay badge warning when live brightness/contrast sliders risk clipping text or paper.
 */
@Composable
fun EnhanceExposureBadge(
    status: EnhanceExposureStatus,
    modifier: Modifier = Modifier
) {
    val accent: Color = if (status.isWarning) ScannerWarningAmber else ScannerLevelGreen
    val icon: ImageVector = when (status) {
        EnhanceExposureStatus.BALANCED -> Icons.Rounded.CheckCircle
        EnhanceExposureStatus.OVEREXPOSED -> Icons.Rounded.BrightnessHigh
        EnhanceExposureStatus.UNDEREXPOSED -> Icons.Rounded.BrightnessLow
        EnhanceExposureStatus.HIGH_CONTRAST,
        EnhanceExposureStatus.LOW_CONTRAST -> Icons.Rounded.Contrast
    }
    Surface(
        color = Color.Black.copy(alpha = 0.64f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.55f)),
        shape = RoundedCornerShape(999.dp),
        modifier = modifier.testTag("enhance_exposure_badge")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(13.dp)
            )
            Text(
                text = status.label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = accent
            )
        }
    }
}
