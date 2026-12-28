package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.TrendingDown
import androidx.compose.material.icons.automirrored.rounded.TrendingFlat
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.theme.OpticalTealLight
import java.util.Locale
import kotlin.math.abs

enum class ReceiptCategoryKey {
    GROCERY,
    TRANSPORT,
    UTILITIES,
    DINING,
    HEALTH,
    SHOPPING
}

fun classifyReceiptExpenseCategory(merchant: String, title: String, tags: String): ReceiptCategoryKey {
    val haystack = "$merchant $title $tags".lowercase(Locale.forLanguageTag("tr-TR"))
    return when {
        listOf(
            "migros", "bim", "a101", "şok", "sok", "carrefour", "market", "gıda", "gida",
            "manav", "kasap", "fırın", "firin", "süpermarket", "macro", "file"
        ).any { it in haystack } -> ReceiptCategoryKey.GROCERY
        listOf(
            "opet", "shell", "petrol", "bp", "total", "aytemiz", "lukoil", "yakıt", "yakit",
            "benzin", "motorin", "otogar", "bilet", "uçak", "ucak", "thy", "pegasus", "hgs",
            "taksi", "martı", "marti", "otopark"
        ).any { it in haystack } -> ReceiptCategoryKey.TRANSPORT
        listOf(
            "turkcell", "türkcell", "vodafone", "telekom", "superonline", "elektrik", "igdaş",
            "igdas", "iski", "aski", "su", "doğalgaz", "dogalgaz", "internet", "aidat", "enerjisa"
        ).any { it in haystack } -> ReceiptCategoryKey.UTILITIES
        listOf(
            "cafe", "kafe", "kahve", "starbucks", "restoran", "restaurant", "lokanta",
            "kebap", "döner", "doner", "burger", "pizza", "yemek", "pastane", "bistro"
        ).any { it in haystack } -> ReceiptCategoryKey.DINING
        listOf(
            "eczane", "hastane", "klinik", "doktor", "diş", "dis", "sağlık", "saglik",
            "medikal", "optik", "laboratuvar"
        ).any { it in haystack } -> ReceiptCategoryKey.HEALTH
        else -> ReceiptCategoryKey.SHOPPING
    }
}

data class PeriodDeltaSummary(
    val currentTotal: Double,
    val previousTotal: Double,
    val deltaAmount: Double,
    val deltaPercent: Double?,
    val trendLabel: String
)

fun computePeriodDeltaSummary(
    currentTotal: Double,
    previousTotal: Double
): PeriodDeltaSummary {
    val delta = currentTotal - previousTotal
    val pct = if (previousTotal > 0.009) ((delta / previousTotal) * 100.0) else null
    val label = when {
        previousTotal <= 0.009 && currentTotal <= 0.009 -> "Veri bekleniyor"
        previousTotal <= 0.009 -> "Önceki dönem kaydı yok"
        abs(delta) < 0.01 -> "Önceki ayla aynı"
        delta > 0.0 -> "Önceki aya göre +%${"%.1f".format(Locale.US, pct ?: 0.0)} artış"
        else -> "Önceki aya göre %${"%.1f".format(Locale.US, abs(pct ?: 0.0))} azalış"
    }
    return PeriodDeltaSummary(
        currentTotal = currentTotal,
        previousTotal = previousTotal,
        deltaAmount = delta,
        deltaPercent = pct,
        trendLabel = label
    )
}

fun matchesMissingAmountFilter(receiptTotal: String, onlyMissing: Boolean): Boolean {
    return if (!onlyMissing) true else receiptTotal.isBlank()
}

@Composable
fun ReceiptPeriodComparisonCard(
    delta: PeriodDeltaSummary,
    currentLabel: String,
    previousLabel: String,
    formattedCurrent: String,
    formattedPrevious: String,
    currency: String,
    missingCount: Int,
    onlyMissingFilterActive: Boolean,
    onToggleMissingFilter: () -> Unit,
    modifier: Modifier = Modifier
) {
    val trendColor = when {
        delta.previousTotal <= 0.009 -> MaterialTheme.colorScheme.onSurfaceVariant
        delta.deltaAmount > 0.01 -> MaterialTheme.colorScheme.error
        delta.deltaAmount < -0.01 -> OpticalTealLight
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    val trendIcon = when {
        delta.deltaAmount > 0.01 && delta.previousTotal > 0.009 -> Icons.AutoMirrored.Rounded.TrendingUp
        delta.deltaAmount < -0.01 && delta.previousTotal > 0.009 -> Icons.AutoMirrored.Rounded.TrendingDown
        else -> Icons.AutoMirrored.Rounded.TrendingFlat
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
            .fillMaxWidth()
            .testTag("receipt_period_comparison_card")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Dönem Karşılaştırması",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "$currentLabel: $formattedCurrent $currency  •  $previousLabel: $formattedPrevious $currency",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Icon(
                    imageVector = trendIcon,
                    contentDescription = delta.trendLabel,
                    tint = trendColor,
                    modifier = Modifier.size(22.dp)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = delta.trendLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = trendColor,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f)
                )
                if (missingCount > 0 || onlyMissingFilterActive) {
                    Spacer(modifier = Modifier.width(8.dp))
                    FilterChip(
                        selected = onlyMissingFilterActive,
                        onClick = onToggleMissingFilter,
                        label = {
                            Text(
                                text = "Tutarı Eksik ($missingCount)",
                                style = MaterialTheme.typography.labelSmall
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.WarningAmber,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.errorContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.onErrorContainer
                        ),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("receipt_missing_amount_filter_chip")
                    )
                }
            }
        }
    }
}
