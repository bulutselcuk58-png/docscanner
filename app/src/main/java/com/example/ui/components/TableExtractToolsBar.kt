package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.DensityLarge
import androidx.compose.material.icons.rounded.DensitySmall
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import java.text.Collator
import java.util.Locale

enum class TableSortDirection {
    NONE,
    ASC,
    DESC;

    fun next(): TableSortDirection = when (this) {
        NONE -> ASC
        ASC -> DESC
        DESC -> NONE
    }
}

data class TableColumnSort(
    val colIndex: Int,
    val direction: TableSortDirection
)

data class TableQualityStats(
    val visibleRows: Int,
    val totalRows: Int,
    val colCount: Int,
    val filledPercent: Int
)

fun computeTableQualityStats(
    visibleRows: List<List<String>>,
    totalRowCount: Int,
    colCount: Int
): TableQualityStats {
    val safeCols = colCount.coerceAtLeast(0)
    val totalCells = visibleRows.size * safeCols
    val filledCells = if (totalCells == 0) 0 else visibleRows.sumOf { row ->
        (0 until safeCols).count { c -> row.getOrElse(c) { "" }.isNotBlank() }
    }
    val percent = if (totalCells == 0) 0 else ((filledCells * 100f) / totalCells).toInt().coerceIn(0, 100)
    return TableQualityStats(
        visibleRows = visibleRows.size,
        totalRows = totalRowCount,
        colCount = safeCols,
        filledPercent = percent
    )
}

internal fun parseSortableTableNumber(raw: String): Double? {
    val cleaned = raw.trim()
        .replace(Regex("[₺$€£%]"), "")
        .replace(" ", "")
        .trim()
    if (cleaned.isEmpty()) return null
    val normalized = when {
        cleaned.contains(',') && cleaned.contains('.') -> {
            if (cleaned.lastIndexOf(',') > cleaned.lastIndexOf('.')) {
                cleaned.replace(".", "").replace(',', '.')
            } else {
                cleaned.replace(",", "")
            }
        }
        cleaned.contains(',') -> cleaned.replace(',', '.')
        else -> cleaned
    }
    return normalized.toDoubleOrNull()
}

fun sortIndexedTableRows(
    rows: List<IndexedTableRow>,
    sort: TableColumnSort?
): List<IndexedTableRow> {
    if (sort == null || sort.direction == TableSortDirection.NONE || rows.size < 2) {
        return rows
    }
    val collator = Collator.getInstance(Locale.forLanguageTag("tr-TR")).apply {
        strength = Collator.SECONDARY
    }
    val col = sort.colIndex
    val comparator = Comparator<IndexedTableRow> { a, b ->
        val rawA = a.cells.getOrElse(col) { "" }.trim()
        val rawB = b.cells.getOrElse(col) { "" }.trim()
        if (rawA.isEmpty() && rawB.isEmpty()) return@Comparator 0
        if (rawA.isEmpty()) return@Comparator 1
        if (rawB.isEmpty()) return@Comparator -1
        val numA = parseSortableTableNumber(rawA)
        val numB = parseSortableTableNumber(rawB)
        val cmp = if (numA != null && numB != null) {
            numA.compareTo(numB)
        } else {
            collator.compare(rawA, rawB)
        }
        if (sort.direction == TableSortDirection.DESC) -cmp else cmp
    }
    return rows.sortedWith(comparator)
}

private fun escapeMarkdownCell(raw: String): String {
    return raw.replace("\r\n", " ")
        .replace("\n", " ")
        .replace("|", "\\|")
        .trim()
}

fun formatTableAsMarkdown(
    headers: List<String>,
    rows: List<List<String>>
): String {
    val colCount = maxOf(headers.size, rows.maxOfOrNull { it.size } ?: 0)
    if (colCount == 0) return ""
    val headerCells = (0 until colCount).map { idx ->
        escapeMarkdownCell(headers.getOrElse(idx) { "Sütun ${idx + 1}" }.ifBlank { "Sütun ${idx + 1}" })
    }
    val separator = List(colCount) { "---" }
    val sb = StringBuilder()
    sb.append("| ").append(headerCells.joinToString(" | ")).append(" |\n")
    sb.append("| ").append(separator.joinToString(" | ")).append(" |")
    rows.forEach { row ->
        val cells = (0 until colCount).map { idx ->
            escapeMarkdownCell(row.getOrElse(idx) { "" })
        }
        sb.append("\n| ").append(cells.joinToString(" | ")).append(" |")
    }
    return sb.toString()
}

private fun escapeJsonString(raw: String): String {
    val sb = StringBuilder(raw.length + 2)
    sb.append('"')
    raw.forEach { ch ->
        when (ch) {
            '\\' -> sb.append("\\\\")
            '"' -> sb.append("\\\"")
            '\n' -> sb.append("\\n")
            '\r' -> sb.append("\\r")
            '\t' -> sb.append("\\t")
            else -> if (ch.code < 0x20) {
                sb.append("\\u%04x".format(ch.code))
            } else {
                sb.append(ch)
            }
        }
    }
    sb.append('"')
    return sb.toString()
}

fun formatTableAsJson(
    headers: List<String>,
    rows: List<List<String>>
): String {
    val colCount = maxOf(headers.size, rows.maxOfOrNull { it.size } ?: 0)
    if (colCount == 0 || rows.isEmpty()) return "[]"
    val keys = (0 until colCount).map { idx ->
        headers.getOrElse(idx) { "sutun_${idx + 1}" }.trim().ifBlank { "sutun_${idx + 1}" }
    }
    val sb = StringBuilder("[\n")
    rows.forEachIndexed { rIdx, row ->
        sb.append("  {")
        keys.forEachIndexed { cIdx, key ->
            val value = row.getOrElse(cIdx) { "" }.trim()
            if (cIdx > 0) sb.append(", ")
            sb.append(escapeJsonString(key)).append(": ").append(escapeJsonString(value))
        }
        sb.append("}")
        if (rIdx < rows.lastIndex) sb.append(',')
        sb.append('\n')
    }
    sb.append(']')
    return sb.toString()
}

@Composable
fun TableExtractToolsBar(
    stats: TableQualityStats,
    activeSort: TableColumnSort?,
    sortedHeaderLabel: String?,
    isCompactDensity: Boolean,
    hasVisibleRows: Boolean,
    onCopyMarkdown: () -> Unit,
    onCopyJson: () -> Unit,
    onToggleDensity: () -> Unit,
    onClearSort: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Extra quick export & view row (Markdown, JSON, Density)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(
                onClick = onCopyMarkdown,
                enabled = hasVisibleRows,
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("table_copy_markdown_button")
            ) {
                Icon(Icons.Rounded.TableChart, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Markdown", maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            OutlinedButton(
                onClick = onCopyJson,
                enabled = hasVisibleRows,
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("table_copy_json_button")
            ) {
                Icon(Icons.Rounded.Code, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("JSON", maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }

        // Compact quality summary & sort/density chips
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Text(
                    text = "Doluluk: %${stats.filledPercent}",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                )
            }

            FilterChip(
                selected = isCompactDensity,
                onClick = onToggleDensity,
                leadingIcon = {
                    Icon(
                        imageVector = if (isCompactDensity) Icons.Rounded.DensitySmall else Icons.Rounded.DensityLarge,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                },
                label = { Text(if (isCompactDensity) "Sıkışık" else "Rahat", maxLines = 1) },
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("table_density_toggle_chip")
            )

            if (activeSort != null && activeSort.direction != TableSortDirection.NONE && sortedHeaderLabel != null) {
                FilterChip(
                    selected = true,
                    onClick = onClearSort,
                    leadingIcon = {
                        Icon(
                            imageVector = if (activeSort.direction == TableSortDirection.ASC) {
                                Icons.Rounded.ArrowUpward
                            } else {
                                Icons.Rounded.ArrowDownward
                            },
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    trailingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Sıralamayı temizle",
                            modifier = Modifier.size(15.dp)
                        )
                    },
                    label = {
                        Text(
                            text = sortedHeaderLabel,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("table_clear_sort_chip")
                )
            }
        }
    }
}
