package com.example.ui.components

import com.example.data.DocumentWithPages
import com.example.scanner.InventoryItem
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

private const val INVENTORY_DAY_MS = 86_400_000L
private const val INVENTORY_EXPIRING_SOON_DAYS = 90L

enum class InventorySortOption(val label: String) {
    NEWEST("En Yeni"),
    VALUE_DESC("En Değerli"),
    NAME_AZ("A-Z")
}

enum class InventoryWarrantyFilter(val label: String) {
    ALL("Tümü"),
    EXPIRING_SOON("Yaklaşan"),
    EXPIRED("Süresi Dolan")
}

enum class TimelineSortOrder(val label: String) {
    NEWEST("En Yeni"),
    OLDEST("En Eski")
}

fun parseInventoryPriceValue(priceText: String): Double {
    val cleaned = priceText.replace(Regex("[^0-9.,]"), "").trim()
    if (cleaned.isEmpty()) return 0.0

    val lastComma = cleaned.lastIndexOf(',')
    val lastDot = cleaned.lastIndexOf('.')

    val normalized = when {
        lastComma >= 0 && lastDot >= 0 -> {
            if (lastComma > lastDot) {
                cleaned.replace(".", "").replace(',', '.')
            } else {
                cleaned.replace(",", "")
            }
        }
        lastComma >= 0 -> {
            val decimals = cleaned.length - lastComma - 1
            if (decimals == 3 && cleaned.count { it == ',' } >= 1 && lastComma > 0) {
                cleaned.replace(",", "")
            } else {
                cleaned.replace(',', '.')
            }
        }
        lastDot >= 0 -> {
            val dotCount = cleaned.count { it == '.' }
            val decimals = cleaned.length - lastDot - 1
            if (dotCount > 1 || (decimals == 3 && lastDot > 0)) {
                cleaned.replace(".", "")
            } else {
                cleaned
            }
        }
        else -> cleaned
    }
    return normalized.toDoubleOrNull()?.takeIf { it.isFinite() && it >= 0.0 } ?: 0.0
}

fun parseInventoryDateMs(dateText: String): Long? {
    val trimmed = dateText.trim()
    if (trimmed.isEmpty()) return null
    val patterns = listOf("dd.MM.yyyy", "dd/MM/yyyy", "yyyy-MM-dd")
    for (pattern in patterns) {
        val parsed = runCatching {
            val fmt = SimpleDateFormat(pattern, Locale.ROOT).apply {
                isLenient = false
            }
            fmt.parse(trimmed)?.time
        }.getOrNull()
        if (parsed != null) return parsed
    }
    return null
}

private fun startOfDayMs(timestampMs: Long): Long {
    return Calendar.getInstance().apply {
        timeInMillis = timestampMs
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }.timeInMillis
}

fun filterAndSortInventory(
    items: List<InventoryItem>,
    query: String,
    location: String,
    warrantyFilter: InventoryWarrantyFilter,
    sortOption: InventorySortOption,
    nowMs: Long = System.currentTimeMillis(),
    locale: Locale = Locale.forLanguageTag("tr-TR")
): List<InventoryItem> {
    val tokens = normalizeTurkishSearch(query).split(' ').filter { it.isNotBlank() }
    val todayStart = startOfDayMs(nowMs)
    val expiringHorizon = todayStart + (INVENTORY_EXPIRING_SOON_DAYS * INVENTORY_DAY_MS)

    val filtered = items.filter { item ->
        val locOk = location == "Tümü" || item.location.equals(location, ignoreCase = true)
        val warrantyOk = when (warrantyFilter) {
            InventoryWarrantyFilter.ALL -> true
            InventoryWarrantyFilter.EXPIRING_SOON -> {
                val endMs = parseInventoryDateMs(item.warrantyEndDate)
                endMs != null && endMs in todayStart..expiringHorizon
            }
            InventoryWarrantyFilter.EXPIRED -> {
                val endMs = parseInventoryDateMs(item.warrantyEndDate)
                endMs != null && endMs < todayStart
            }
        }
        val queryOk = tokens.isEmpty() || run {
            val haystack = normalizeTurkishSearch(
                "${item.name} ${item.brandModel} ${item.serialNumber} ${item.location} ${item.notes}"
            )
            tokens.all { haystack.contains(it) }
        }
        locOk && warrantyOk && queryOk
    }

    return when (sortOption) {
        InventorySortOption.NEWEST -> filtered.sortedByDescending { it.createdAt }
        InventorySortOption.VALUE_DESC -> filtered.sortedWith(
            compareByDescending<InventoryItem> { parseInventoryPriceValue(it.priceText) }
                .thenBy { it.name.lowercase(locale) }
        )
        InventorySortOption.NAME_AZ -> filtered.sortedBy { it.name.lowercase(locale) }
    }
}

fun formatInventorySummaryReport(
    items: List<InventoryItem>,
    locale: Locale = Locale.forLanguageTag("tr-TR")
): String = buildString {
    val totalValue = items.sumOf { parseInventoryPriceValue(it.priceText) }
    appendLine("docscanner — Envanter Özeti (${items.size} kayıt)")
    if (totalValue > 0.0) {
        val nf = NumberFormat.getNumberInstance(locale).apply {
            minimumFractionDigits = 0
            maximumFractionDigits = 2
        }
        appendLine("Toplam Tahmini Değer: ${nf.format(totalValue)} TL")
    }
    if (items.isNotEmpty()) {
        appendLine()
    }
    items.forEach { item ->
        val parts = listOfNotNull(
            item.name,
            item.brandModel.takeIf { it.isNotBlank() },
            item.location.takeIf { it.isNotBlank() },
            item.serialNumber.takeIf { it.isNotBlank() }?.let { "Seri: $it" },
            item.warrantyEndDate.takeIf { it.isNotBlank() }?.let { "Garanti: $it" },
            item.priceText.takeIf { it.isNotBlank() }?.let { "Tutar: $it" }
        )
        appendLine("• ${parts.joinToString(" | ")}")
    }
}

fun matchesTimelineQuery(
    title: String,
    tags: String,
    merchant: String,
    extractedText: String,
    query: String
): Boolean {
    val tokens = normalizeTurkishSearch(query).split(' ').filter { it.isNotBlank() }
    if (tokens.isEmpty()) return true
    val haystack = normalizeTurkishSearch("$title $tags $merchant $extractedText")
    return tokens.all { haystack.contains(it) }
}

fun sortTimelineDocuments(
    docs: List<DocumentWithPages>,
    sortOrder: TimelineSortOrder
): List<DocumentWithPages> {
    return when (sortOrder) {
        TimelineSortOrder.NEWEST -> docs.sortedByDescending { it.document.createdAt }
        TimelineSortOrder.OLDEST -> docs.sortedBy { it.document.createdAt }
    }
}

fun formatTimelinePeriodSummary(
    totalDocs: Int,
    totalPages: Int,
    monthCount: Int,
    monthLabels: List<String>,
    sortOrder: TimelineSortOrder,
    generatedAtMs: Long = System.currentTimeMillis(),
    locale: Locale = Locale.forLanguageTag("tr-TR")
): String = buildString {
    val dateFmt = SimpleDateFormat("dd.MM.yyyy HH:mm", locale)
    appendLine("docscanner — Zaman Çizelgesi Dönem Özeti")
    appendLine("Sıralama: ${sortOrder.label}")
    appendLine("Toplam: $totalDocs belge • $totalPages sayfa • $monthCount ay")
    if (monthLabels.isNotEmpty()) {
        appendLine("Dönemler: ${monthLabels.joinToString(", ")}")
    }
    append("Oluşturma: ${dateFmt.format(Date(generatedAtMs))}")
}
