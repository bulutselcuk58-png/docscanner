package com.example

import android.view.Surface
import com.example.data.DocumentEntity
import com.example.data.DocumentWithPages
import com.example.data.PageEntity
import com.example.scanner.CameraFrameQualityAnalyzer
import com.example.scanner.CameraGridGuide
import com.example.scanner.DocumentWorkflowStatus
import com.example.ui.components.computeTopDownTiltState
import com.example.ui.components.findCrossPageOcrHits
import com.example.ui.components.remapAccelerometerToDisplay
import com.example.ui.screens.HomeWorkspaceFocusFilter
import com.example.ui.screens.filterHomeDocumentsForWorkspace
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CameraAndWorkspaceImprovementsTest {

    @Test
    fun evaluateSamplesQualityDistinguishesCrispBlurGlareAndLowLight() {
        val gridW = 24
        val gridH = 24
        val total = gridW * gridH

        // 1. Crisp high-contrast pattern (mid-tone text-like stripes)
        val crisp = IntArray(total) { idx ->
            val x = idx % gridW
            val y = idx / gridW
            if ((x + y) % 2 == 0) 170 else 95
        }
        val crispQuality = CameraFrameQualityAnalyzer.evaluateSamplesQuality(crisp, gridW, gridH)
        assertFalse(crispQuality.isBlurry)
        assertFalse(crispQuality.isGlareHigh)
        assertFalse(crispQuality.isLowLight)
        assertTrue(crispQuality.isReadyForCrispCapture)
        assertTrue(crispQuality.sharpnessScore >= 20)

        // 2. Uniform mid-gray frame (out-of-focus / motion blur)
        val blurry = IntArray(total) { 128 }
        val blurryQuality = CameraFrameQualityAnalyzer.evaluateSamplesQuality(blurry, gridW, gridH)
        assertTrue(blurryQuality.isBlurry)
        assertFalse(blurryQuality.isLowLight)
        assertFalse(blurryQuality.isReadyForCrispCapture)
        assertEquals(0, blurryQuality.sharpnessScore)

        // 3. Specular glare blow-out (25% pixels >= 246 on bright sheet)
        val glare = IntArray(total) { idx ->
            if (idx % 4 == 0) 252 else 160
        }
        val glareQuality = CameraFrameQualityAnalyzer.evaluateSamplesQuality(glare, gridW, gridH)
        assertTrue(glareQuality.isGlareHigh)
        assertTrue(glareQuality.glarePercent >= 14)
        assertFalse(glareQuality.isReadyForCrispCapture)

        // 4. Low light scene
        val dark = IntArray(total) { 28 }
        val darkQuality = CameraFrameQualityAnalyzer.evaluateSamplesQuality(dark, gridW, gridH)
        assertTrue(darkQuality.isLowLight)
        assertFalse(darkQuality.isBlurry)
    }

    @Test
    fun findCrossPageOcrHitsMatchesAcrossCachedAndFallbackPages() {
        val pages = listOf(
            PageEntity(id = 101L, documentId = 1L, pageIndex = 0, originalPath = "", processedPath = ""),
            PageEntity(id = 102L, documentId = 1L, pageIndex = 1, originalPath = "", processedPath = ""),
            PageEntity(id = 103L, documentId = 1L, pageIndex = 2, originalPath = "", processedPath = "")
        )

        // Empty query returns no hits
        assertTrue(findCrossPageOcrHits(pages, "Fatura", emptyMap(), "   ").isEmpty())

        // Cached per-page OCR text with Turkish case & diacritic folding
        val perPageCache = mapOf(
            101L to "Müşteri Fatura Özeti\nFATURA NO: 2026-01",
            102L to "Teslimat tutanağı ve irsaliye bilgileri",
            103L to "İkinci fatura kalemi toplamı"
        )
        val cachedHits = findCrossPageOcrHits(
            pages = pages,
            docExtractedText = "",
            perPagePlainTexts = perPageCache,
            query = "fatura"
        )
        assertEquals(2, cachedHits.size)
        assertEquals(0, cachedHits[0].pageIndex)
        assertEquals(1, cachedHits[0].pageNumber)
        assertEquals(2, cachedHits[0].matchCountOnPage)
        assertEquals(2, cachedHits[1].pageIndex)
        assertEquals(3, cachedHits[1].pageNumber)
        assertEquals(1, cachedHits[1].matchCountOnPage)

        // Fallback via "— Sayfa X —" header splitting when perPage cache is empty
        val combinedText = """
            — Sayfa 1 —
            Giriş sözleşme maddeleri
            — Sayfa 2 —
            Ödeme planı ve fatura bilgisi
            — Sayfa 3 —
            İmza sayfası sözleşme onayı
        """.trimIndent()
        val fallbackHits = findCrossPageOcrHits(
            pages = pages,
            docExtractedText = combinedText,
            perPagePlainTexts = emptyMap(),
            query = "sozlesme"
        )
        assertEquals(2, fallbackHits.size)
        assertEquals(1, fallbackHits[0].pageNumber)
        assertEquals(3, fallbackHits[1].pageNumber)
    }

    @Test
    fun filterHomeDocumentsForWorkspaceAppliesFocusAndQuickFilters() {
        val docPinned = sampleDoc(id = 1L, title = "Sabit Kira Sözleşmesi", isPinned = true, categoryKey = "CONTRACT")
        val docRecentReceipt = sampleDoc(id = 2L, title = "Market Fişi", receiptTotal = "420.50", categoryKey = "INVOICE")
        val docReminder = sampleDoc(id = 3L, title = "Vergi Ödemesi", reminderAt = 1_800_000_000_000L, categoryKey = "OTHER")
        val docOther = sampleDoc(id = 4L, title = "Eski Not", categoryKey = "NOTES")
        val allDocs = listOf(docPinned, docRecentReceipt, docReminder, docOther)
        val statuses = mapOf(
            1L to DocumentWorkflowStatus.PENDING,
            3L to DocumentWorkflowStatus.APPROVED
        )

        // Focus mode when idle keeps only pinned or recent docs
        val focusIdle = filterHomeDocumentsForWorkspace(
            documents = allDocs,
            workflowStatusFilter = null,
            allStatuses = statuses,
            extraQuickFilter = null,
            focusPinnedAndRecentOnly = true,
            recentDocIds = listOf(2L),
            searchQuery = ""
        )
        assertEquals(listOf(1L, 2L), focusIdle.map { it.document.id })

        // Non-blank search bypasses focus mode restriction so full workspace is searchable
        val focusDuringSearch = filterHomeDocumentsForWorkspace(
            documents = allDocs,
            workflowStatusFilter = null,
            allStatuses = statuses,
            extraQuickFilter = null,
            focusPinnedAndRecentOnly = true,
            recentDocIds = listOf(2L),
            searchQuery = "not"
        )
        assertEquals(listOf(1L, 2L, 3L, 4L), focusDuringSearch.map { it.document.id })

        // Quick filter chips
        assertEquals(
            listOf(1L),
            filterHomeDocumentsForWorkspace(allDocs, null, statuses, HomeWorkspaceFocusFilter.PINNED_ONLY, false, emptyList()).map { it.document.id }
        )
        assertEquals(
            listOf(3L),
            filterHomeDocumentsForWorkspace(allDocs, null, statuses, HomeWorkspaceFocusFilter.REMINDERS_ONLY, false, emptyList()).map { it.document.id }
        )
        assertEquals(
            listOf(2L),
            filterHomeDocumentsForWorkspace(allDocs, null, statuses, HomeWorkspaceFocusFilter.RECEIPTS_ONLY, false, emptyList()).map { it.document.id }
        )
        assertEquals(
            listOf(3L),
            filterHomeDocumentsForWorkspace(allDocs, DocumentWorkflowStatus.APPROVED, statuses, null, false, emptyList()).map { it.document.id }
        )
    }

    private fun sampleDoc(
        id: Long,
        title: String,
        categoryKey: String = "OTHER",
        isPinned: Boolean = false,
        reminderAt: Long? = null,
        receiptTotal: String = ""
    ): DocumentWithPages {
        return DocumentWithPages(
            document = DocumentEntity(
                id = id,
                title = title,
                categoryKey = categoryKey,
                isPinned = isPinned,
                reminderAt = reminderAt,
                receiptTotal = receiptTotal
            ),
            pages = listOf(
                PageEntity(
                    id = id * 10L,
                    documentId = id,
                    pageIndex = 0,
                    originalPath = "",
                    processedPath = ""
                )
            )
        )
    }

    @Test
    fun cameraGridGuideCyclesAndTracksEnabledState() {
        assertTrue(CameraGridGuide.THIRDS.isEnabled)
        assertTrue(CameraGridGuide.PERSPECTIVE.isEnabled)
        assertTrue(CameraGridGuide.A4_FRAME.isEnabled)
        assertFalse(CameraGridGuide.NONE.isEnabled)

        assertEquals(CameraGridGuide.PERSPECTIVE, CameraGridGuide.THIRDS.next())
        assertEquals(CameraGridGuide.A4_FRAME, CameraGridGuide.PERSPECTIVE.next())
        assertEquals(CameraGridGuide.NONE, CameraGridGuide.A4_FRAME.next())
        assertEquals(CameraGridGuide.THIRDS, CameraGridGuide.NONE.next())
    }

    @Test
    fun computeTopDownTiltStateHandlesFlatTiltedVerticalAndDisplayRotations() {
        // Perfectly flat top-down (gravity along +Z)
        val flat = computeTopDownTiltState(ax = 0f, ay = 0f, az = 9.81f, displayRotation = Surface.ROTATION_0)
        assertTrue(flat.isTopDownOrientation)
        assertTrue(flat.isLevel)
        assertEquals(0f, flat.bubbleOffsetX, 1e-4f)
        assertEquals(0f, flat.bubbleOffsetY, 1e-4f)
        assertEquals(0f, flat.totalTiltDegrees, 1e-3f)

        // Tilted diagonally at steep angle: bubble is radially clamped inside unit circle
        val steep = computeTopDownTiltState(ax = 6.5f, ay = -6.5f, az = 3.2f, displayRotation = Surface.ROTATION_0)
        assertTrue(steep.isTopDownOrientation)
        assertFalse(steep.isLevel)
        assertTrue(steep.bubbleOffsetX > 0f)
        assertTrue(steep.bubbleOffsetY > 0f)
        val radius = kotlin.math.hypot(steep.bubbleOffsetX, steep.bubbleOffsetY)
        assertTrue("Bubble must stay clamped inside spirit ring ($radius)", radius <= 1.0001f)

        // Held vertically (wall shot, az ~ 0) must not read as flat top-down level
        val vertical = computeTopDownTiltState(ax = 0f, ay = 9.81f, az = 0.2f, displayRotation = Surface.ROTATION_0)
        assertFalse(vertical.isTopDownOrientation)
        assertFalse(vertical.isLevel)

        // Display rotation remapping keeps screen-relative bubble axis consistent in landscape
        val (rx90, ry90, rz90) = remapAccelerometerToDisplay(2.0f, 1.0f, 9.5f, Surface.ROTATION_90)
        assertEquals(-1.0f, rx90, 1e-4f)
        assertEquals(2.0f, ry90, 1e-4f)
        assertEquals(9.5f, rz90, 1e-4f)

        val (rx270, ry270, _) = remapAccelerometerToDisplay(2.0f, 1.0f, 9.5f, Surface.ROTATION_270)
        assertEquals(1.0f, rx270, 1e-4f)
        assertEquals(-2.0f, ry270, 1e-4f)
    }
}
