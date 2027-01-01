package com.example

import com.example.data.DocumentEntity
import com.example.data.DocumentWithPages
import com.example.data.PageEntity
import com.example.scanner.AiContractClause
import com.example.scanner.ContractClauseSeverity
import com.example.ui.components.cleanupHandwritingWhitespace
import com.example.ui.components.computeVaultSecurityCoverageStats
import com.example.ui.components.formatContractReviewAsMarkdown
import com.example.ui.components.formatRemindersDigestForCopy
import com.example.ui.components.joinHandwritingBrokenLines
import com.example.ui.components.lowercaseHandwritingTurkish
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ContractHandwritingRemindersVaultPassTest {

    @Test
    fun formatContractReviewAsMarkdown_includesChecklistProgressAndDetails() {
        val clauses = listOf(
            AiContractClause(
                title = "Tek Taraflı Fesih",
                severity = ContractClauseSeverity.CRITICAL,
                excerpt = "Şirket dilediği zaman feshedebilir",
                explanation = "Kiracı aleyhine dengesiz risk",
                recommendation = "30 gün ihbar süresi ekleyin"
            ),
            AiContractClause(
                title = "Yetkili Mahkeme",
                severity = ContractClauseSeverity.INFO,
                excerpt = "İstanbul mahkemeleri yetkilidir",
                explanation = "Standart madde",
                recommendation = "Değişiklik gerekmez"
            )
        )
        val md = formatContractReviewAsMarkdown(
            documentTitle = "Kira Sözleşmesi",
            overallSummary = "Genel olarak dikkatli incelenmeli.",
            clauses = clauses,
            reviewedIndices = setOf(1)
        )
        assertTrue(md.contains("# Kira Sözleşmesi"))
        assertTrue(md.contains("_İnceleme durumu: 1/2 madde tamamlandı_"))
        assertTrue(md.contains("- [ ] **[Kritik Risk]** Tek Taraflı Fesih"))
        assertTrue(md.contains("- [x] **[Bilgi]** Yetkili Mahkeme"))
    }

    @Test
    fun handwritingCleanupHelpers_normalizeWhitespaceLinesAndTurkishCase() {
        val messy = "  Merhaba   dünya  \n\n\n\nBu   ilk satır\nve devamı.  "
        assertEquals("Merhaba dünya\n\nBu ilk satır\nve devamı.", cleanupHandwritingWhitespace(messy))
        assertEquals("Merhaba dünya\n\nBu ilk satır ve devamı.", joinHandwritingBrokenLines(messy))
        assertEquals("istanbul ışığı", lowercaseHandwritingTurkish("İSTANBUL IŞIĞI"))
    }

    @Test
    fun formatRemindersDigestForCopy_formatsOverdueAndUpcomingSections() {
        val overdue = DocumentWithPages(
            document = DocumentEntity(
                id = 1L,
                title = "Elektrik Faturası",
                reminderAt = 1_700_000_000_000L,
                reminderNote = "Son ödeme günü"
            ),
            pages = emptyList()
        )
        val upcoming = DocumentWithPages(
            document = DocumentEntity(
                id = 2L,
                title = "Kasko Yenileme",
                reminderAt = 1_700_500_000_000L
            ),
            pages = emptyList()
        )
        val digest = formatRemindersDigestForCopy(listOf(overdue), listOf(upcoming))
        assertTrue(digest.contains("Hatırlatıcı Özeti (2)"))
        assertTrue(digest.contains("Süresi Geçenler (1):"))
        assertTrue(digest.contains("Elektrik Faturası"))
        assertTrue(digest.contains("(Son ödeme günü)"))
        assertTrue(digest.contains("Yaklaşanlar (1):"))
        assertTrue(digest.contains("Kasko Yenileme"))
        assertEquals("", formatRemindersDigestForCopy(emptyList(), emptyList()))
    }

    @Test
    fun computeVaultSecurityCoverageStats_calculatesPagesOcrAndTags() {
        val doc1 = DocumentWithPages(
            document = DocumentEntity(id = 1L, title = "Pasaport", extractedText = "TR123", tags = "Kimlik"),
            pages = listOf(
                PageEntity(id = 1L, documentId = 1L, pageIndex = 0, originalPath = "", processedPath = ""),
                PageEntity(id = 2L, documentId = 1L, pageIndex = 1, originalPath = "", processedPath = "")
            )
        )
        val doc2 = DocumentWithPages(
            document = DocumentEntity(id = 2L, title = "Tapu", extractedText = "", tags = ""),
            pages = listOf(
                PageEntity(id = 3L, documentId = 2L, pageIndex = 0, originalPath = "", processedPath = "")
            )
        )
        val stats = computeVaultSecurityCoverageStats(listOf(doc1, doc2))
        assertEquals(2, stats.documentCount)
        assertEquals(3, stats.totalPages)
        assertEquals(1, stats.ocrReadyCount)
        assertEquals(1, stats.missingOcrCount)
        assertEquals(50, stats.ocrPercent)
        assertEquals(50, stats.taggedPercent)
    }
}
