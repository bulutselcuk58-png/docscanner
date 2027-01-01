package com.example

import com.example.data.DocumentEntity
import com.example.data.DocumentWithPages
import com.example.data.PageEntity
import com.example.ui.components.EnhanceExposureStatus
import com.example.ui.components.FilesHealthFilter
import com.example.ui.components.computeCloudArchiveCoverageStats
import com.example.ui.components.computeDocumentReadinessDigest
import com.example.ui.components.computeFilesHealthCounts
import com.example.ui.components.evaluateEnhanceExposure
import com.example.ui.components.matchesFilesHealthFilter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DetailEnhanceFilesCloudPassTest {

    private fun makeDoc(
        id: Long,
        text: String,
        tags: String,
        pageCount: Int
    ): DocumentWithPages = DocumentWithPages(
        document = DocumentEntity(id = id, title = "Belge $id", extractedText = text, tags = tags),
        pages = (0 until pageCount).map { idx ->
            PageEntity(
                id = id * 100L + idx,
                documentId = id,
                pageIndex = idx,
                originalPath = "/tmp/$id-$idx.jpg",
                processedPath = "/tmp/$id-$idx.jpg"
            )
        }
    )

    @Test
    fun documentReadinessDigestSummarizesOcrTagsAndPages() {
        val ready = makeDoc(1L, "Fatura toplam tutarı 1250 TL", "fatura,2026", 2)
        val readyDigest = computeDocumentReadinessDigest(ready)
        assertTrue(readyDigest.isReadyForExport)
        assertEquals(5, readyDigest.wordCount)
        assertEquals(2, readyDigest.tagCount)
        assertTrue(readyDigest.summaryLabel.contains("Hazır"))

        val incomplete = makeDoc(2L, "   ", "", 1)
        val incompleteDigest = computeDocumentReadinessDigest(incomplete)
        assertFalse(incompleteDigest.isReadyForExport)
        assertEquals(0, incompleteDigest.wordCount)
        assertTrue(incompleteDigest.summaryLabel.contains("OCR yok"))
        assertTrue(incompleteDigest.summaryLabel.contains("Etiketsiz"))
    }

    @Test
    fun enhanceExposureEvaluatorFlagsClippingAndBalancedStates() {
        assertEquals(EnhanceExposureStatus.BALANCED, evaluateEnhanceExposure(brightness = 0f, contrast = 1.0f))
        assertEquals(EnhanceExposureStatus.OVEREXPOSED, evaluateEnhanceExposure(brightness = 46f, contrast = 1.0f))
        assertEquals(EnhanceExposureStatus.UNDEREXPOSED, evaluateEnhanceExposure(brightness = -45f, contrast = 1.0f))
        assertEquals(EnhanceExposureStatus.HIGH_CONTRAST, evaluateEnhanceExposure(brightness = 0f, contrast = 1.65f))
        assertEquals(EnhanceExposureStatus.LOW_CONTRAST, evaluateEnhanceExposure(brightness = 0f, contrast = 0.65f))
        assertTrue(EnhanceExposureStatus.OVEREXPOSED.isWarning)
        assertFalse(EnhanceExposureStatus.BALANCED.isWarning)
    }

    @Test
    fun filesQuickHealthCountsAndPredicatesWork() {
        val d1 = makeDoc(1L, "Metin var", "muhasebe", 2)
        val d2 = makeDoc(2L, "", "", 1)
        val d3 = makeDoc(3L, "Sözleşme", "", 3)
        val docs = listOf(d1, d2, d3)

        val counts = computeFilesHealthCounts(docs)
        assertEquals(2, counts.untaggedCount)
        assertEquals(1, counts.noOcrCount)
        assertEquals(2, counts.multiPageCount)

        assertTrue(matchesFilesHealthFilter(d2, FilesHealthFilter.UNTAGGED))
        assertFalse(matchesFilesHealthFilter(d1, FilesHealthFilter.UNTAGGED))
        assertTrue(matchesFilesHealthFilter(d2, FilesHealthFilter.NO_OCR))
        assertTrue(matchesFilesHealthFilter(d3, FilesHealthFilter.MULTI_PAGE))
        assertTrue(matchesFilesHealthFilter(d1, FilesHealthFilter.NONE))
    }

    @Test
    fun cloudArchiveCoverageStatsHandlesZeroAndNormalRanges() {
        val empty = computeCloudArchiveCoverageStats(0, 0, 0, 0)
        assertEquals(0, empty.ocrCoveragePercent)
        assertEquals(0, empty.taggedCoveragePercent)
        assertEquals(0, empty.multiPageCount)

        val stats = computeCloudArchiveCoverageStats(
            totalCloudDocs = 8,
            docsWithOcr = 6,
            docsWithTags = 4,
            multiPageDocs = 3
        )
        assertEquals(75, stats.ocrCoveragePercent)
        assertEquals(50, stats.taggedCoveragePercent)
        assertEquals(3, stats.multiPageCount)
    }
}
