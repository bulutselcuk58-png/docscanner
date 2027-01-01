package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

data class ReceiptVatBreakdown(
    val grossTotal: Double,
    val vatTotal: Double,
    val netTotal: Double,
    val effectiveVatRatePercent: Int,
    val estimatedDocCount: Int
) {
    val netShareFraction: Float
        get() = if (grossTotal <= 0.0) 0.8f else (netTotal / grossTotal).toFloat().coerceIn(0f, 1f)
}

/**
 * Computes net base, total VAT, and effective VAT percentage across receipt entries.
 * When a receipt has a total amount but no extracted VAT field, uses [defaultVatRate]
 * (defaults to 20% KDV) as an estimate and counts it in [estimatedDocCount].
 */
fun computeReceiptVatBreakdown(
    entries: List<Pair<Double, Double>>,
    defaultVatRate: Double = 0.20
): ReceiptVatBreakdown {
    val safeRate = defaultVatRate.coerceIn(0.01, 0.50)
    var gross = 0.0
    var vat = 0.0
    var estimatedCount = 0

    entries.forEach { (amount, explicitVat) ->
        if (amount <= 0.0) return@forEach
        gross += amount
        if (explicitVat > 0.0 && explicitVat < amount) {
            vat += explicitVat
        } else {
            val estimatedVat = amount - (amount / (1.0 + safeRate))
            vat += estimatedVat
            estimatedCount++
        }
    }

    val net = (gross - vat).coerceAtLeast(0.0)
    val effectivePct = if (net > 0.0) ((vat / net) * 100.0).roundToInt().coerceIn(0, 99) else 0
    return ReceiptVatBreakdown(
        grossTotal = gross,
        vatTotal = vat,
        netTotal = net,
        effectiveVatRatePercent = effectivePct,
        estimatedDocCount = estimatedCount
    )
}

@Composable
fun ReceiptVatBreakdownSummaryCard(
    breakdown: ReceiptVatBreakdown,
    currency: String,
    formatAmount: (Double) -> String,
    modifier: Modifier = Modifier
) {
    if (breakdown.grossTotal <= 0.0) return
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
            .fillMaxWidth()
            .testTag("receipt_vat_breakdown_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AccountBalanceWallet,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "KDV ve Net Matrah Özeti",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                }
                Text(
                    text = if (breakdown.estimatedDocCount > 0) {
                        "Ort. %${breakdown.effectiveVatRatePercent} (${breakdown.estimatedDocCount} tahmini)"
                    } else {
                        "Ort. %${breakdown.effectiveVatRatePercent} KDV"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = FontWeight.SemiBold
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(10.dp)
                    .clip(RoundedCornerShape(5.dp))
                    .background(MaterialTheme.colorScheme.tertiary.copy(alpha = 0.85f))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(breakdown.netShareFraction)
                        .fillMaxHeight()
                        .background(MaterialTheme.colorScheme.primary)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = "Net Matrah",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "${formatAmount(breakdown.netTotal)} $currency",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "Toplam KDV",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "${formatAmount(breakdown.vatTotal)} $currency",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.tertiary
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "Brüt Toplam",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "${formatAmount(breakdown.grossTotal)} $currency",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}
