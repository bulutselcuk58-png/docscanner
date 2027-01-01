package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.FormatLineSpacing
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import java.util.Locale

const val OCR_MIN_FONT_SIZE_SP = 12
const val OCR_DEFAULT_FONT_SIZE_SP = 15
const val OCR_MAX_FONT_SIZE_SP = 24

enum class OcrLineSpacingPreset(
    val label: String,
    val multiplier: Float
) {
    COMPACT("Sıkı", 1.25f),
    NORMAL("Normal", 1.48f),
    COMFORTABLE("Rahat", 1.78f);

    fun next(): OcrLineSpacingPreset {
        val list = entries
        return list[(ordinal + 1) % list.size]
    }
}

/**
 * Pure JVM-testable font size stepper for OCR text reader/editor controls.
 */
fun stepOcrFontSizeSp(
    currentSp: Int,
    deltaSp: Int,
    minSp: Int = OCR_MIN_FONT_SIZE_SP,
    maxSp: Int = OCR_MAX_FONT_SIZE_SP
): Int = (currentSp + deltaSp).coerceIn(minSp, maxSp)

/**
 * Pure JVM-testable Turkish-aware single-occurrence replacement helper.
 * Returns the updated text and whether a replacement actually occurred.
 */
fun replaceFirstOcrOccurrence(
    text: String,
    find: String,
    replacement: String,
    ignoreCase: Boolean = true
): Pair<String, Boolean> {
    if (text.isEmpty() || find.isEmpty()) return text to false
    val trLocale = Locale.forLanguageTag("tr-TR")
    val haystack = if (ignoreCase) text.lowercase(trLocale) else text
    val needle = if (ignoreCase) find.lowercase(trLocale) else find
    if (needle.isEmpty()) return text to false

    if (haystack.length != text.length) {
        val regex = Regex(Regex.escape(find), if (ignoreCase) setOf(RegexOption.IGNORE_CASE) else emptySet())
        val match = regex.find(text) ?: return text to false
        return text.replaceRange(match.range, replacement) to true
    }

    val idx = haystack.indexOf(needle)
    if (idx < 0) return text to false
    return text.replaceRange(idx, idx + needle.length, replacement) to true
}

/**
 * Pure JVM-testable indicator for whether one-tap OCR formatting cleanup would change the text.
 */
fun computeOcrCleanupAvailable(text: String): Boolean {
    if (text.isBlank()) return false
    return cleanOcrTextFormatting(text, unwrapParagraphs = true) != text
}

/**
 * Compact OCR reader ergonomics bar with font-size steppers, line-spacing cycle,
 * optional reset chip, and status pill indicating whether line cleanup is available.
 */
@Composable
fun OcrReaderControlsStrip(
    fontSizeSp: Int,
    lineSpacing: OcrLineSpacingPreset,
    cleanupAvailable: Boolean,
    onFontSizeChange: (Int) -> Unit,
    onLineSpacingCycle: () -> Unit,
    onReset: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isCustomized = fontSizeSp != OCR_DEFAULT_FONT_SIZE_SP || lineSpacing != OcrLineSpacingPreset.NORMAL

    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .testTag("ocr_reader_controls_strip"),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(horizontal = 2.dp)
            ) {
                IconButton(
                    onClick = { onFontSizeChange(stepOcrFontSizeSp(fontSizeSp, -1)) },
                    enabled = fontSizeSp > OCR_MIN_FONT_SIZE_SP,
                    modifier = Modifier.testTag("ocr_font_decrease_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Remove,
                        contentDescription = "Yazı boyutunu küçült",
                        modifier = Modifier.size(16.dp)
                    )
                }
                Text(
                    text = "${fontSizeSp}sp",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier
                        .padding(horizontal = 2.dp)
                        .testTag("ocr_font_size_label")
                )
                IconButton(
                    onClick = { onFontSizeChange(stepOcrFontSizeSp(fontSizeSp, +1)) },
                    enabled = fontSizeSp < OCR_MAX_FONT_SIZE_SP,
                    modifier = Modifier.testTag("ocr_font_increase_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = "Yazı boyutunu büyüt",
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }

        FilterChip(
            selected = lineSpacing != OcrLineSpacingPreset.NORMAL,
            onClick = onLineSpacingCycle,
            leadingIcon = {
                Icon(
                    imageVector = Icons.Rounded.FormatLineSpacing,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
            },
            label = {
                Text(
                    text = "Aralık: ${lineSpacing.label}",
                    style = MaterialTheme.typography.labelSmall
                )
            },
            modifier = Modifier.testTag("ocr_line_spacing_chip")
        )

        if (isCustomized) {
            FilterChip(
                selected = false,
                onClick = onReset,
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Rounded.RestartAlt,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                },
                label = {
                    Text(
                        text = "Sıfırla",
                        style = MaterialTheme.typography.labelSmall
                    )
                },
                modifier = Modifier.testTag("ocr_reader_reset_chip")
            )
        }

        if (cleanupAvailable) {
            Spacer(modifier = Modifier.width(2.dp))
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.72f),
                modifier = Modifier.testTag("ocr_cleanup_hint_badge")
            ) {
                Text(
                    text = "Satır temizliği hazır",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                )
            }
        }
    }
}
