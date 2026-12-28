package com.example.ui.components

import com.example.scanner.OrganizedPdfPage
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.abs

data class IndexedTableRow(
    val originalIndex: Int,
    val cells: List<String>
)

data class TableColumnTotal(
    val colIndex: Int,
    val header: String,
    val sum: Double,
    val numericCount: Int,
    val formattedSum: String
)

data class PdfOrganizerSummary(
    val totalCount: Int,
    val activeCount: Int,
    val deletedCount: Int,
    val rotatedCount: Int
)

private val NON_SUMMABLE_HEADER_TOKENS = setOf(
    "id", "no", "kod", "code", "sku", "tc", "tckn", "vkn", "iban",
    "tel", "telefon", "phone", "gsm", "fax", "tarih", "date", "saat",
    "time", "yil", "year", "posta", "zip", "sira", "index", "barkod", "barcode"
)

/**
 * Parses numeric values from scanned table cells handling Turkish ("1.234,56"),
 * US ("1,234.56"), plain integers, signs, spaces, and currency/percent markers.
 */
fun parseFlexibleTableNumber(raw: String): Double? {
    val cleaned = raw
        .trim()
        .replace('\u00A0', ' ')
        .replace(Regex("(?i)(?<![a-z])(tl|try|usd|eur|gbp)(?![a-z])"), "")
        .replace("₺", "")
        .replace("$", "")
        .replace("€", "")
        .replace("£", "")
        .replace("%", "")
        .replace(" ", "")
    if (cleaned.isEmpty()) return null
    if (!cleaned.any { it.isDigit() }) return null
    if (!cleaned.matches(Regex("^[+-]?[0-9.,]+$"))) return null

    val lastComma = cleaned.lastIndexOf(',')
    val lastDot = cleaned.lastIndexOf('.')

    val normalized = when {
        lastComma >= 0 && lastDot >= 0 -> {
            if (lastComma > lastDot) {
                // Turkish style: 1.234,56
                cleaned.replace(".", "").replace(',', '.')
            } else {
                // US style: 1,234.56
                cleaned.replace(",", "")
            }
        }
        lastComma >= 0 -> {
            val commaCount = cleaned.count { it == ',' }
            val digitsAfter = cleaned.length - lastComma - 1
            if (commaCount == 1 && digitsAfter in 1..2) {
                cleaned.replace(',', '.')
            } else if (digitsAfter == 3) {
                cleaned.replace(",", "")
            } else {
                cleaned.replace(',', '.')
            }
        }
        lastDot >= 0 -> {
            val dotCount = cleaned.count { it == '.' }
            val digitsAfter = cleaned.length - lastDot - 1
            if (dotCount > 1) {
                cleaned.replace(".", "")
            } else if (dotCount == 1 && digitsAfter == 3 && cleaned.substringBefore('.').trimStart('+', '-').length in 1..3) {
                // Likely thousands separator e.g. "1.250"
                cleaned.replace(".", "")
            } else {
                cleaned
            }
        }
        else -> cleaned
    }

    return normalized.toDoubleOrNull()?.takeIf { it.isFinite() }
}

private fun formatTableTotalNumber(value: Double): String {
    val isWhole = abs(value - value.toLong()) < 0.0001
    val fmt = NumberFormat.getNumberInstance(Locale.forLanguageTag("tr-TR")).apply {
        minimumFractionDigits = if (isWhole) 0 else 2
        maximumFractionDigits = 2
    }
    return fmt.format(value)
}

/**
 * Computes automatic column totals for numeric columns in a scanned table.
 * Skips identifier-like columns (e.g. No, Telefon, Tarih, IBAN, Kod).
 */
fun computeNumericColumnTotals(
    headers: List<String>,
    rows: List<List<String>>
): List<TableColumnTotal> {
    if (rows.isEmpty()) return emptyList()
    val colCount = maxOf(headers.size, rows.maxOfOrNull { it.size } ?: 0)
    if (colCount == 0) return emptyList()

    val totals = mutableListOf<TableColumnTotal>()
    for (c in 0 until colCount) {
        val header = headers.getOrElse(c) { "Sütun ${c + 1}" }.trim().ifBlank { "Sütun ${c + 1}" }
        val normalizedHeaderTokens = normalizeTurkishSearch(header)
            .split(Regex("[^a-z0-9]+"))
            .filter { it.isNotEmpty() }
            .toSet()
        if (normalizedHeaderTokens.any { it in NON_SUMMABLE_HEADER_TOKENS }) continue

        var nonEmpty = 0
        var numericCount = 0
        var sum = 0.0
        for (row in rows) {
            val cell = row.getOrElse(c) { "" }.trim()
            if (cell.isEmpty() || cell == "—" || cell == "-") continue
            nonEmpty++
            val parsed = parseFlexibleTableNumber(cell)
            if (parsed != null) {
                numericCount++
                sum += parsed
            }
        }

        val minRequired = if (nonEmpty <= 1) 1 else 2
        if (numericCount >= minRequired && nonEmpty > 0 && numericCount.toDouble() / nonEmpty >= 0.6) {
            totals.add(
                TableColumnTotal(
                    colIndex = c,
                    header = header,
                    sum = sum,
                    numericCount = numericCount,
                    formattedSum = formatTableTotalNumber(sum)
                )
            )
        }
    }
    return totals
}

/**
 * Turkish-aware row filtering that retains each row's original index for safe editing/deletion.
 */
fun filterTableRowsWithIndices(
    rows: List<List<String>>,
    query: String
): List<IndexedTableRow> {
    val needle = normalizeTurkishSearch(query)
    if (needle.isEmpty()) {
        return rows.mapIndexed { idx, cells -> IndexedTableRow(originalIndex = idx, cells = cells) }
    }
    return rows.mapIndexedNotNull { idx, cells ->
        val matched = cells.any { normalizeTurkishSearch(it).contains(needle) }
        if (matched) IndexedTableRow(originalIndex = idx, cells = cells) else null
    }
}

private fun escapeCsvCell(value: String): String {
    val needsQuotes = value.contains(',') || value.contains('"') || value.contains('\n') || value.contains('\r')
    if (!needsQuotes) return value
    return "\"" + value.replace("\"", "\"\"") + "\""
}

/**
 * Formats headers and rows as RFC-4180 CSV text for clipboard copy.
 */
fun formatTableAsCsv(
    headers: List<String>,
    rows: List<List<String>>
): String {
    val colCount = maxOf(headers.size, rows.maxOfOrNull { it.size } ?: 0)
    if (colCount == 0) return ""
    return buildString {
        if (headers.isNotEmpty()) {
            appendLine((0 until colCount).joinToString(",") { c ->
                escapeCsvCell(headers.getOrElse(c) { "Sütun ${c + 1}" })
            })
        }
        rows.forEach { row ->
            appendLine((0 until colCount).joinToString(",") { c ->
                escapeCsvCell(row.getOrElse(c) { "" })
            })
        }
    }.trimEnd()
}

/**
 * Formats headers and rows as tab-separated values (TSV), ready to paste directly into Excel/Sheets.
 */
fun formatTableAsTsv(
    headers: List<String>,
    rows: List<List<String>>
): String {
    val colCount = maxOf(headers.size, rows.maxOfOrNull { it.size } ?: 0)
    if (colCount == 0) return ""
    fun cleanCell(v: String): String = v.replace('\t', ' ').replace('\n', ' ').replace('\r', ' ').trim()
    return buildString {
        if (headers.isNotEmpty()) {
            appendLine((0 until colCount).joinToString("\t") { c ->
                cleanCell(headers.getOrElse(c) { "Sütun ${c + 1}" })
            })
        }
        rows.forEach { row ->
            appendLine((0 until colCount).joinToString("\t") { c ->
                cleanCell(row.getOrElse(c) { "" })
            })
        }
    }.trimEnd()
}

/**
 * Computes active, deleted, and rotated page counts for the PDF Page Organizer summary banner.
 */
fun computePdfOrganizerSummary(pages: List<OrganizedPdfPage>): PdfOrganizerSummary {
    val active = pages.count { !it.isDeleted }
    val deleted = pages.size - active
    val rotated = pages.count { !it.isDeleted && (((it.rotationDegrees % 360) + 360) % 360) != 0 }
    return PdfOrganizerSummary(
        totalCount = pages.size,
        activeCount = active,
        deletedCount = deleted,
        rotatedCount = rotated
    )
}

/**
 * Formats a concise Turkish status line for the PDF Page Organizer summary banner.
 */
fun formatPdfOrganizerSummaryLine(summary: PdfOrganizerSummary): String {
    val parts = mutableListOf<String>()
    parts.add("${summary.activeCount} aktif")
    if (summary.rotatedCount > 0) parts.add("${summary.rotatedCount} döndürülmüş")
    if (summary.deletedCount > 0) parts.add("${summary.deletedCount} silinmiş")
    return parts.joinToString(" • ")
}

/**
 * Reverses the order of organized pages while preserving rotation and deletion flags.
 */
fun reverseOrganizedPages(pages: List<OrganizedPdfPage>): List<OrganizedPdfPage> {
    return if (pages.size <= 1) pages else pages.asReversed()
}

/**
 * Restores all pages marked as deleted in one batch operation.
 */
fun restoreAllDeletedOrganizedPages(pages: List<OrganizedPdfPage>): List<OrganizedPdfPage> {
    return pages.map { if (it.isDeleted) it.copy(isDeleted = false) else it }
}

/**
 * Formats computed numeric column totals as clean plain text for one-tap clipboard copy.
 */
fun formatTableTotalsForCopy(totals: List<TableColumnTotal>): String {
    if (totals.isEmpty()) return ""
    return buildString {
        appendLine("Sayısal Sütun Toplamları")
        totals.forEach { col ->
            appendLine("• ${col.header}: ${col.formattedSum} (${col.numericCount} değer)")
        }
    }.trim()
}

/**
 * Steps linearly forward or backward across headers and table cells for rapid inline editing.
 * Returns Triple(isHeader, rowIndex, colIndex) or null if out of bounds or table has no columns.
 */
fun computeAdjacentTableCell(
    isHeader: Boolean,
    rowIndex: Int,
    colIndex: Int,
    rowCount: Int,
    colCount: Int,
    delta: Int
): Triple<Boolean, Int, Int>? {
    if (colCount <= 0 || delta == 0) return null
    val totalSlots = colCount + (rowCount.coerceAtLeast(0) * colCount)
    val currentLinear = if (isHeader) {
        colIndex.coerceIn(0, colCount - 1)
    } else {
        colCount + rowIndex.coerceIn(0, (rowCount - 1).coerceAtLeast(0)) * colCount + colIndex.coerceIn(0, colCount - 1)
    }
    val nextLinear = currentLinear + delta
    if (nextLinear < 0 || nextLinear >= totalSlots) return null
    return if (nextLinear < colCount) {
        Triple(true, -1, nextLinear)
    } else {
        val dataOffset = nextLinear - colCount
        Triple(false, dataOffset / colCount, dataOffset % colCount)
    }
}

