package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import java.util.Locale
import kotlin.math.roundToInt

data class RankedReceiptMerchant(
    val name: String,
    val totalAmount: Double,
    val receiptCount: Int,
    val averageTicket: Double,
    val sharePercent: Int
)

/**
 * Aggregates receipt amounts by normalized merchant name (falling back to document title or "Diğer"),
 * returning up to [limit] top merchants sorted by total spend descending.
 */
fun rankTopReceiptMerchants(
    entries: List<Pair<String, Double>>,
    limit: Int = 5
): List<RankedReceiptMerchant> {
    if (entries.isEmpty() || limit <= 0) return emptyList()
    val grouped = entries.groupBy { (rawName, _) ->
        rawName.trim().ifBlank { "Diğer" }
    }
    val grandTotal = entries.sumOf { it.second.coerceAtLeast(0.0) }
    return grouped.map { (name, items) ->
        val total = items.sumOf { it.second.coerceAtLeast(0.0) }
        val count = items.size
        val avg = if (count > 0) total / count else 0.0
        val share = if (grandTotal > 0.0) {
            ((total / grandTotal) * 100.0).roundToInt().coerceIn(0, 100)
        } else {
            0
        }
        RankedReceiptMerchant(
            name = name,
            totalAmount = total,
            receiptCount = count,
            averageTicket = avg,
            sharePercent = share
        )
    }
        .sortedByDescending { it.totalAmount }
        .take(limit)
}

@Composable
fun ReceiptTopMerchantsCard(
    merchants: List<RankedReceiptMerchant>,
    totalAmount: Double,
    currency: String,
    activeSearchQuery: String,
    formatAmount: (Double) -> String,
    onSelectMerchant: (String) -> Unit,
    onClearMerchantFilter: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (merchants.isEmpty()) return
    val activeKey = activeSearchQuery.trim().lowercase(Locale.forLanguageTag("tr-TR"))
    val hasMatchingSelected = merchants.any {
        it.name.lowercase(Locale.forLanguageTag("tr-TR")) == activeKey
    }

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
            .fillMaxWidth()
            .testTag("receipt_top_merchants_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Storefront,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "En Çok Harcama Yapılan Satıcılar",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (hasMatchingSelected) {
                    TextButton(
                        onClick = onClearMerchantFilter,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("receipt_clear_merchant_filter_button")
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Tümü")
                    }
                }
            }

            Text(
                text = "Listeyi filtrelemek için bir satıcıya dokunun",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            merchants.forEachIndexed { index, merchant ->
                val isSelected = merchant.name.lowercase(Locale.forLanguageTag("tr-TR")) == activeKey
                val ratio = if (totalAmount > 0.0) {
                    (merchant.totalAmount / totalAmount).toFloat().coerceIn(0f, 1f)
                } else {
                    0f
                }
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (isSelected) {
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerLow
                    },
                    border = BorderStroke(
                        1.dp,
                        if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable {
                            if (isSelected) onClearMerchantFilter() else onSelectMerchant(merchant.name)
                        }
                        .testTag("receipt_top_merchant_row_$index")
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(24.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (index == 0) MaterialTheme.colorScheme.primary
                                        else MaterialTheme.colorScheme.secondaryContainer
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "${index + 1}",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (index == 0) MaterialTheme.colorScheme.onPrimary
                                    else MaterialTheme.colorScheme.onSecondaryContainer
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = merchant.name,
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${merchant.receiptCount} fiş • Ort. ${formatAmount(merchant.averageTicket)} $currency • %${merchant.sharePercent}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Text(
                                text = "${formatAmount(merchant.totalAmount)} $currency",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        LinearProgressIndicator(
                            progress = { ratio },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(5.dp)
                                .clip(RoundedCornerShape(3.dp))
                        )
                    }
                }
            }
        }
    }
}
