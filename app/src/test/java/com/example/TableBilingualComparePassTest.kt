package com.example

import com.example.scanner.BilingualSection
import com.example.scanner.DiffChangeType
import com.example.scanner.DiffImportance
import com.example.scanner.DocumentDiffItem
import com.example.ui.components.IndexedTableRow
import com.example.ui.components.TableColumnSort
import com.example.ui.components.TableSortDirection
import com.example.ui.components.computeTableQualityStats
import com.example.ui.components.diffItemStableKey
import com.example.ui.components.formatBilingualParallelMarkdown
import com.example.ui.components.formatDocumentDiffsAsMarkdown
import com.example.ui.components.formatTableAsJson
import com.example.ui.components.formatTableAsMarkdown
import com.example.ui.components.sortIndexedTableRows
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TableBilingualComparePassTest {

    @Test
    fun tableQualityStatsComputesFillPercentage() {
        val rows = listOf(
            listOf("Ürün A", "100", "₺"),
            listOf("Ürün B", "", "₺")
        )
        val stats = computeTableQualityStats(rows, totalRowCount = 5, colCount = 3)
        assertEquals(2, stats.visibleRows)
        assertEquals(5, stats.totalRows)
        assertEquals(3, stats.colCount)
        assertEquals(83, stats.filledPercent)
    }

    @Test
    fun tableSortOrdersTurkishNumbersAndKeepsBlanksLast() {
        val rows = listOf(
            IndexedTableRow(0, listOf("A", "₺1.250,50")),
            IndexedTableRow(1, listOf("B", "")),
            IndexedTableRow(2, listOf("C", "₺90,00")),
            IndexedTableRow(3, listOf("D", "₺200"))
        )
        val asc = sortIndexedTableRows(rows, TableColumnSort(1, TableSortDirection.ASC))
        assertEquals(listOf("C", "D", "A", "B"), asc.map { it.cells[0] })

        val desc = sortIndexedTableRows(rows, TableColumnSort(1, TableSortDirection.DESC))
        assertEquals(listOf("A", "D", "C", "B"), desc.map { it.cells[0] })
    }

    @Test
    fun tableSortHandlesTurkishCollation() {
        val rows = listOf(
            IndexedTableRow(0, listOf("Şeker")),
            IndexedTableRow(1, listOf("Elma")),
            IndexedTableRow(2, listOf("Çilek")),
            IndexedTableRow(3, listOf("Armut"))
        )
        val sorted = sortIndexedTableRows(rows, TableColumnSort(0, TableSortDirection.ASC))
        assertEquals(listOf("Armut", "Çilek", "Elma", "Şeker"), sorted.map { it.cells[0] })
    }

    @Test
    fun tableMarkdownAndJsonEscapeSpecialCharacters() {
        val headers = listOf("Kalem", "Açıklama")
        val rows = listOf(
            listOf("A|B", "Satır 1\n\"Özel\"")
        )
        val md = formatTableAsMarkdown(headers, rows)
        assertTrue(md.contains("| Kalem | Açıklama |"))
        assertTrue(md.contains("| A\\|B | Satır 1 \"Özel\" |"))

        val json = formatTableAsJson(headers, rows)
        assertTrue(json.contains("\"Kalem\": \"A|B\""))
        assertTrue(json.contains("\"Açıklama\": \"Satır 1\\n\\\"Özel\\\"\""))
    }

    @Test
    fun bilingualParallelMarkdownFormatsHeaderAndTable() {
        val md = formatBilingualParallelMarkdown(
            documentTitle = "Kira Sözleşmesi",
            sourceLanguage = "İngilizce",
            targetLanguage = "Türkçe",
            sections = listOf(
                BilingualSection(
                    sectionIndex = 1,
                    sourceParagraph = "Payment is due monthly.",
                    translatedParagraph = "Ödeme aylık olarak yapılır.",
                    note = ""
                )
            ),
            summary = "Temel ödeme maddesi."
        )
        assertTrue(md.contains("# Kira Sözleşmesi"))
        assertTrue(md.contains("> Temel ödeme maddesi."))
        assertTrue(md.contains("| 1 | Payment is due monthly. | Ödeme aylık olarak yapılır. |"))
    }

    @Test
    fun documentDiffMarkdownTracksReviewedCheckboxes() {
        val item1 = DocumentDiffItem(
            changeType = DiffChangeType.MODIFIED,
            importance = DiffImportance.HIGH,
            sectionTitle = "Kira Bedeli",
            beforeText = "20.000 TL",
            afterText = "25.000 TL",
            impactNote = "%25 artış"
        )
        val item2 = DocumentDiffItem(
            changeType = DiffChangeType.ADDED,
            importance = DiffImportance.LOW,
            sectionTitle = "İletişim",
            beforeText = "",
            afterText = "Yeni e-posta eklendi.",
            impactNote = ""
        )
        val reviewed = setOf(diffItemStableKey(item1))
        val md = formatDocumentDiffsAsMarkdown(
            docATitle = "Eski.pdf",
            docBTitle = "Yeni.pdf",
            changes = listOf(item1, item2),
            reviewedKeys = reviewed
        )
        assertTrue(md.contains("**İncelenen:** 1 / 2"))
        assertTrue(md.contains("- [x] **Kira Bedeli**"))
        assertTrue(md.contains("- [ ] **İletişim**"))
        assertTrue(md.contains("Eski: 20.000 TL"))
        assertTrue(md.contains("Yeni: 25.000 TL"))
    }
}
