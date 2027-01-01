package com.example

import android.view.Surface
import com.example.data.DocumentEntity
import com.example.data.DocumentWithPages
import com.example.data.PageEntity
import com.example.data.SettingsBackupPayload
import com.example.data.decodeSettingsBackup
import com.example.data.encodeSettingsBackup
import com.example.data.nextCameraTimerSeconds
import com.example.data.sanitizeCameraTimerSeconds
import com.example.scanner.CameraFrameQualityAnalyzer
import com.example.scanner.CameraGridColor
import com.example.scanner.CameraGridCustomization
import com.example.scanner.CameraGridGuide
import com.example.scanner.CameraGridLineStyle
import com.example.scanner.DocumentImageProcessor
import com.example.scanner.DocumentQuad
import com.example.scanner.DocumentWorkflowStatus
import com.example.scanner.LiveTextBoundingBox
import com.example.scanner.NormPoint
import com.example.scanner.computeQuadCornerSkewDegrees
import com.example.scanner.evaluateLivePerspectiveCropFeedback
import com.example.scanner.isPointInsideConvexQuad
import com.example.scanner.mapMlKitRectToNormalized
import com.example.scanner.parseCameraGridCustomization
import com.example.scanner.sanitizeCameraGridOpacity
import com.example.scanner.sanitizeCameraGridStrokeWidth
import com.example.scanner.PdfExportOptions
import com.example.scanner.PdfPageLayoutMode
import com.example.scanner.QuickSharePreset
import com.example.scanner.ReadabilityGrade
import com.example.scanner.ScanFilter
import com.example.scanner.WatermarkStyle
import com.example.scanner.computeReadabilityReportFromLuma
import com.example.scanner.serializeCameraGridCustomization
import com.example.ui.components.BatchBundleProgressState
import com.example.ui.components.CropAspectPreset
import com.example.ui.components.FilesArchiveHealthSummary
import com.example.ui.components.OcrQuickEntityType
import com.example.ui.components.PdfPreviewMode
import com.example.ui.components.ScanFilterCategory
import com.example.ui.components.ToolsDensityMode
import com.example.ui.components.buildAspectLockedQuad
import com.example.ui.components.buildBatchBundleDefaultTitle
import com.example.ui.components.buildScanFilterMatrixValues
import com.example.ui.components.canBundleBatchToPdf
import com.example.ui.components.computeBatchFilterSummary
import com.example.ui.components.computeDocumentDetailFilterDigest
import com.example.ui.components.computeEnabledQuickSettingsCount
import com.example.ui.components.computeFilesArchiveHealthSummary
import com.example.ui.components.computeHomeDigestSummary
import com.example.ui.components.computeReceiptVatBreakdown
import com.example.ui.components.computeToolsFilterSummary
import com.example.ui.components.detectLikelyDuplicateDocuments
import com.example.ui.components.estimateBatchPdfSizeBytes
import com.example.ui.components.filterQuickStripByCategory
import com.example.ui.components.formatBatchApplyRatioLabel
import com.example.ui.components.formatBatchBundleStatusHint
import com.example.ui.components.formatBatchPageCountLabel
import com.example.ui.components.formatEstimatedPdfSizeLabel
import com.example.ui.components.quickRealTimeFilters
import com.example.ui.components.reorderPendingPages
import com.example.ui.components.shouldEnableShadowCleanupForQuickFilter
import com.example.ui.components.clampAnnotationPanOffset
import com.example.ui.components.clampAnnotationZoom
import com.example.ui.components.clampPinchZoomRatio
import com.example.ui.components.computeLiveWatermarkAlpha
import com.example.ui.components.computeStraightLineLengthFraction
import com.example.ui.components.estimateTotalPdfOutputSheets
import com.example.ui.components.resolveAvailablePreviewModes
import com.example.ui.components.resolveEffectivePreviewMode
import com.example.ui.components.snapLineEndPoint
import com.example.ui.components.clampTouchUpPan
import com.example.ui.components.cleanOcrTextFormatting
import com.example.ui.components.computeEdgeAngleDeviationDegrees
import com.example.ui.components.computeMagneticQuadEdgeSnap
import com.example.ui.components.computeTopDownTiltState
import com.example.ui.components.detectZoomDetentCrossed
import com.example.ui.components.extractOcrQuickEntities
import com.example.ui.components.filterMatchingDocumentsForGlobalSearch
import com.example.ui.components.findCrossPageOcrHits
import com.example.ui.components.remapAccelerometerToDisplay
import com.example.ui.components.replaceOcrOccurrences
import com.example.ui.components.resolveCameraGridBaseColor
import com.example.ui.components.resolveDoubleTapZoomTarget
import com.example.ui.components.screenToNormalizedTouchUpPoint
import com.example.ui.components.shouldTriggerBoundaryHaptic
import com.example.ui.components.zoomProgressFraction
import com.example.ui.theme.ScannerLaserCyan
import com.example.ui.theme.ScannerLevelGreen
import com.example.ui.theme.ScannerWarningAmber
import androidx.compose.ui.graphics.Color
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

    @Test
    fun cameraSelfTimerCyclesSanitizesAndRoundTripsBackup() {
        assertEquals(0, sanitizeCameraTimerSeconds(0))
        assertEquals(2, sanitizeCameraTimerSeconds(2))
        assertEquals(5, sanitizeCameraTimerSeconds(5))
        assertEquals(0, sanitizeCameraTimerSeconds(-3))
        assertEquals(0, sanitizeCameraTimerSeconds(10))

        assertEquals(2, nextCameraTimerSeconds(0))
        assertEquals(5, nextCameraTimerSeconds(2))
        assertEquals(0, nextCameraTimerSeconds(5))
        assertEquals(2, nextCameraTimerSeconds(99))

        val payload = SettingsBackupPayload(cameraTimerSeconds = 5)
        val decoded = decodeSettingsBackup(encodeSettingsBackup(payload)).getOrThrow()
        assertEquals(5, decoded.cameraTimerSeconds)

        val invalidEncoded = encodeSettingsBackup(SettingsBackupPayload(cameraTimerSeconds = 0))
            .replace("\"cameraTimerSeconds\": 0", "\"cameraTimerSeconds\": 42")
        val sanitizedDecoded = decodeSettingsBackup(invalidEncoded).getOrThrow()
        assertEquals(0, sanitizedDecoded.cameraTimerSeconds)
    }

    @Test
    fun touchUpEraserZoomPanClampingAndCoordinateMappingStayExact() {
        // At 1x zoom, pan is always anchored at origin
        val (unzoomedX, unzoomedY) = clampTouchUpPan(120f, -80f, 400f, 600f, 1f)
        assertEquals(0f, unzoomedX, 1e-4f)
        assertEquals(0f, unzoomedY, 1e-4f)

        // At 2x zoom, max pan equals half of the content size
        val (clampedX, clampedY) = clampTouchUpPan(500f, -500f, 400f, 600f, 2f)
        assertEquals(200f, clampedX, 1e-4f)
        assertEquals(-300f, clampedY, 1e-4f)

        // NaN pan inputs recover safely to 0
        val (nanX, nanY) = clampTouchUpPan(Float.NaN, Float.POSITIVE_INFINITY, 400f, 600f, 2f)
        assertEquals(0f, nanX, 1e-4f)
        assertEquals(0f, nanY, 1e-4f)

        // 1x mapping (image centered inside wider box: box=1000x1000, img=600x800)
        val p1Center = screenToNormalizedTouchUpPoint(500f, 500f, 1000f, 1000f, 600f, 800f, 1f, 0f, 0f)
        assertEquals(0.5f, p1Center.x, 1e-4f)
        assertEquals(0.5f, p1Center.y, 1e-4f)

        // 2x zoom without pan: right image edge sits at boxCenter + imgW = 500 + 600 = 1100 (clamped to 1.0)
        val p2Quarter = screenToNormalizedTouchUpPoint(500f + 300f, 500f - 400f, 1000f, 1000f, 600f, 800f, 2f, 0f, 0f)
        assertEquals(0.75f, p2Quarter.x, 1e-4f)
        assertEquals(0.25f, p2Quarter.y, 1e-4f)

        // 2x zoom with pan (+100, -50): touching shifted center maps back to (0.5, 0.5)
        val p2Panned = screenToNormalizedTouchUpPoint(600f, 450f, 1000f, 1000f, 600f, 800f, 2f, 100f, -50f)
        assertEquals(0.5f, p2Panned.x, 1e-4f)
        assertEquals(0.5f, p2Panned.y, 1e-4f)
    }

    @Test
    fun cameraGridCustomizationSanitizesRoundTripsAndResolvesColor() {
        // Clamping & NaN fallback
        assertEquals(0.2f, sanitizeCameraGridOpacity(0.01f), 1e-4f)
        assertEquals(1.0f, sanitizeCameraGridOpacity(2.5f), 1e-4f)
        assertEquals(0.6f, sanitizeCameraGridOpacity(Float.NaN), 1e-4f)
        assertEquals(0.8f, sanitizeCameraGridStrokeWidth(0.1f), 1e-4f)
        assertEquals(2.6f, sanitizeCameraGridStrokeWidth(9.0f), 1e-4f)
        assertEquals(1.2f, sanitizeCameraGridStrokeWidth(Float.POSITIVE_INFINITY), 1e-4f)

        // Serialize -> parse round-trip
        val custom = CameraGridCustomization(
            opacity = 0.85f,
            strokeWidthDp = 2.0f,
            color = CameraGridColor.CYAN,
            lineStyle = CameraGridLineStyle.DASHED,
            showCenterCrosshair = false,
            showIntersectionDots = true
        )
        val parsed = parseCameraGridCustomization(serializeCameraGridCustomization(custom))
        assertEquals(0.85f, parsed.opacity, 0.01f)
        assertEquals(2.0f, parsed.strokeWidthDp, 0.01f)
        assertEquals(CameraGridColor.CYAN, parsed.color)
        assertEquals(CameraGridLineStyle.DASHED, parsed.lineStyle)
        assertFalse(parsed.showCenterCrosshair)
        assertTrue(parsed.showIntersectionDots)

        // Blank/corrupt input falls back cleanly to defaults
        assertEquals(CameraGridCustomization(), parseCameraGridCustomization(null))
        assertEquals(CameraGridCustomization(), parseCameraGridCustomization("bad_data"))

        // Settings backup JSON round-trip preserves customization
        val encoded = encodeSettingsBackup(SettingsBackupPayload(cameraGridCustomization = custom))
        val decoded = decodeSettingsBackup(encoded).getOrThrow()
        assertEquals(parsed, decoded.cameraGridCustomization)

        // Color resolution respects AUTO vs explicit modes
        assertEquals(ScannerLevelGreen, resolveCameraGridBaseColor(CameraGridColor.AUTO, isLowLight = false, isLevel = true, defaultAccent = ScannerLaserCyan))
        assertEquals(ScannerLaserCyan, resolveCameraGridBaseColor(CameraGridColor.AUTO, isLowLight = true, isLevel = false, defaultAccent = ScannerLaserCyan))
        assertEquals(Color.White, resolveCameraGridBaseColor(CameraGridColor.AUTO, isLowLight = false, isLevel = false, defaultAccent = ScannerLaserCyan))
        assertEquals(ScannerWarningAmber, resolveCameraGridBaseColor(CameraGridColor.AMBER, isLowLight = false, isLevel = true, defaultAccent = ScannerLaserCyan))
    }

    @Test
    fun mapMlKitRectToNormalizedClampsAndNormalizesSafely() {
        val valid = mapMlKitRectToNormalized(left = 80, top = 100, right = 240, bottom = 300, imageWidth = 320, imageHeight = 400)
        assertTrue(valid != null)
        assertEquals(0.25f, valid!!.left, 1e-4f)
        assertEquals(0.25f, valid.top, 1e-4f)
        assertEquals(0.75f, valid.right, 1e-4f)
        assertEquals(0.75f, valid.bottom, 1e-4f)

        // Inverted and out-of-bounds rectangle clamps safely into 0..1
        val clamped = mapMlKitRectToNormalized(left = 350, top = -20, right = 160, bottom = 500, imageWidth = 320, imageHeight = 400)
        assertTrue(clamped != null)
        assertEquals(0.5f, clamped!!.left, 1e-4f)
        assertEquals(0.0f, clamped.top, 1e-4f)
        assertEquals(1.0f, clamped.right, 1e-4f)
        assertEquals(1.0f, clamped.bottom, 1e-4f)

        // Invalid dimensions or tiny degenerate box returns null
        assertEquals(null, mapMlKitRectToNormalized(0, 0, 100, 100, 0, 400))
        assertEquals(null, mapMlKitRectToNormalized(10, 10, 11, 200, 320, 400))
    }

    @Test
    fun isPointInsideConvexQuadHandlesInteriorBoundaryAndExterior() {
        val quad = DocumentQuad(
            topLeft = NormPoint(0.2f, 0.2f),
            topRight = NormPoint(0.8f, 0.2f),
            bottomRight = NormPoint(0.85f, 0.85f),
            bottomLeft = NormPoint(0.15f, 0.85f)
        )
        assertTrue(isPointInsideConvexQuad(NormPoint(0.5f, 0.5f), quad))
        assertTrue(isPointInsideConvexQuad(NormPoint(0.22f, 0.22f), quad, edgeMarginFraction = 0.01f))
        assertFalse(isPointInsideConvexQuad(NormPoint(0.185f, 0.5f), quad, edgeMarginFraction = 0.02f))
        assertTrue(isPointInsideConvexQuad(NormPoint(0.185f, 0.5f), quad, edgeMarginFraction = 0f))
        assertFalse(isPointInsideConvexQuad(NormPoint(0.05f, 0.5f), quad))
        assertFalse(isPointInsideConvexQuad(NormPoint(0.5f, 0.95f), quad))
    }

    @Test
    fun evaluateLivePerspectiveCropFeedbackDetectsSkewAspectAndClippedText() {
        // Clean A4 portrait rectangle inside a 3:4 portrait camera frame
        val frameAspect = 0.75f
        val a4Quad = DocumentQuad(
            topLeft = NormPoint(0.15f, 0.15f),
            topRight = NormPoint(0.85f, 0.15f),
            bottomRight = NormPoint(0.85f, 0.90f),
            bottomLeft = NormPoint(0.15f, 0.90f)
        )
        val safeText = LiveTextBoundingBox(left = 0.25f, top = 0.25f, right = 0.75f, bottom = 0.75f)
        val cleanFeedback = evaluateLivePerspectiveCropFeedback(
            quad = a4Quad,
            frameAspectWidthOverHeight = frameAspect,
            textBoxes = listOf(safeText)
        )
        assertEquals("A4 Dikey", cleanFeedback.paperFormatLabel)
        assertTrue("Expected near-zero skew, got ${cleanFeedback.skewDegrees}", cleanFeedback.skewDegrees < 2f)
        assertFalse(cleanFeedback.hasClippedTextRisk)
        assertTrue(cleanFeedback.isReadyToCropCleanly)
        assertTrue(cleanFeedback.coveragePercent >= 45)
        assertTrue(cleanFeedback.textEnvelopeBox != null)

        // Text protruding past left crop boundary triggers clipping risk
        val clippedText = LiveTextBoundingBox(left = 0.10f, top = 0.30f, right = 0.45f, bottom = 0.45f)
        val clippedFeedback = evaluateLivePerspectiveCropFeedback(
            quad = a4Quad,
            frameAspectWidthOverHeight = frameAspect,
            textBoxes = listOf(safeText, clippedText)
        )
        assertTrue(clippedFeedback.hasClippedTextRisk)
        assertFalse(clippedFeedback.isReadyToCropCleanly)
        assertFalse(clippedFeedback.textBlockBoxes[0].isClippedRisk)
        assertTrue(clippedFeedback.textBlockBoxes[1].isClippedRisk)

        // Skewed trapezoid reports significant skew angle and is not marked cleanly ready
        val skewedQuad = DocumentQuad(
            topLeft = NormPoint(0.28f, 0.18f),
            topRight = NormPoint(0.72f, 0.18f),
            bottomRight = NormPoint(0.92f, 0.88f),
            bottomLeft = NormPoint(0.08f, 0.88f)
        )
        assertTrue(computeQuadCornerSkewDegrees(skewedQuad, frameAspect) > 5f)
        val skewedFeedback = evaluateLivePerspectiveCropFeedback(
            quad = skewedQuad,
            frameAspectWidthOverHeight = frameAspect
        )
        assertTrue(skewedFeedback.skewDegrees > 5f)
        assertFalse(skewedFeedback.isReadyToCropCleanly)

        // Wide landscape card aspect ratio detection (width >> height in aspect-corrected space)
        val cardQuad = DocumentQuad(
            topLeft = NormPoint(0.10f, 0.35f),
            topRight = NormPoint(0.90f, 0.35f),
            bottomRight = NormPoint(0.90f, 0.65f),
            bottomLeft = NormPoint(0.10f, 0.65f)
        )
        val cardFeedback = evaluateLivePerspectiveCropFeedback(
            quad = cardQuad,
            frameAspectWidthOverHeight = frameAspect
        )
        assertEquals("Kart/Geniş", cardFeedback.paperFormatLabel)
    }

    @Test
    fun computeMagneticQuadEdgeSnapAndEdgeAngleReadoutStayAccurate() {
        val baseQuad = DocumentQuad(
            topLeft = NormPoint(0.20f, 0.20f),
            topRight = NormPoint(0.80f, 0.20f),
            bottomRight = NormPoint(0.80f, 0.80f),
            bottomLeft = NormPoint(0.20f, 0.80f)
        )

        // Slight vertical offset from topRight (0.01f < 0.016f) snaps horizontally straight
        val hSnap = computeMagneticQuadEdgeSnap(
            candidate = NormPoint(0.18f, 0.21f),
            quad = baseQuad,
            cornerIndex = 0,
            snapThreshold = 0.016f
        )
        assertEquals(0.20f, hSnap.point.y, 1e-4f)
        assertTrue(hSnap.snappedHorizontalTo != null)
        assertTrue(hSnap.didSnap)

        // Slight offset from BOTH adjacent corners snaps squarely into a 90-degree corner
        val bothSnap = computeMagneticQuadEdgeSnap(
            candidate = NormPoint(0.212f, 0.188f),
            quad = baseQuad,
            cornerIndex = 0,
            snapThreshold = 0.016f
        )
        assertEquals(0.20f, bothSnap.point.x, 1e-4f)
        assertEquals(0.20f, bothSnap.point.y, 1e-4f)
        assertTrue(bothSnap.snappedHorizontalTo != null)
        assertTrue(bothSnap.snappedVerticalTo != null)

        // Beyond threshold leaves point untouched
        val noSnap = computeMagneticQuadEdgeSnap(
            candidate = NormPoint(0.26f, 0.25f),
            quad = baseQuad,
            cornerIndex = 0,
            snapThreshold = 0.016f
        )
        assertEquals(0.26f, noSnap.point.x, 1e-4f)
        assertEquals(0.25f, noSnap.point.y, 1e-4f)
        assertFalse(noSnap.didSnap)

        // Edge angle deviation reads ~0 for aligned edges and > 0 for slanted edges
        assertEquals(0f, computeEdgeAngleDeviationDegrees(NormPoint(0.2f, 0.2f), NormPoint(0.8f, 0.2f), 0.75f), 0.05f)
        assertEquals(0f, computeEdgeAngleDeviationDegrees(NormPoint(0.2f, 0.2f), NormPoint(0.2f, 0.8f), 0.75f), 0.05f)
        assertTrue(computeEdgeAngleDeviationDegrees(NormPoint(0.2f, 0.2f), NormPoint(0.8f, 0.35f), 0.75f) > 10f)
    }

    @Test
    fun filterMatchingDocumentsForGlobalSearchRanksMatchesWithTurkishFolding() {
        val docPrefix = DocumentWithPages(
            document = DocumentEntity(id = 1L, title = "Fatura 2026 Ocak", categoryKey = "OTHER", updatedAt = 100L),
            pages = emptyList()
        )
        val docContains = DocumentWithPages(
            document = DocumentEntity(id = 2L, title = "Elektrik Faturası", categoryKey = "OTHER", updatedAt = 500L),
            pages = emptyList()
        )
        val docOcr = DocumentWithPages(
            document = DocumentEntity(
                id = 3L,
                title = "Notlarım",
                categoryKey = "NOTES",
                extractedText = "Müdürlük fatura özeti ektedir",
                updatedAt = 900L
            ),
            pages = emptyList()
        )
        val docOther = DocumentWithPages(
            document = DocumentEntity(id = 4L, title = "Garanti Belgesi", categoryKey = "WARRANTY", updatedAt = 1000L),
            pages = emptyList()
        )
        val all = listOf(docOther, docOcr, docContains, docPrefix)

        // Empty query returns nothing
        assertTrue(filterMatchingDocumentsForGlobalSearch(all, "   ").isEmpty())

        // Ranked: title prefix -> title contains -> OCR body
        val hits = filterMatchingDocumentsForGlobalSearch(all, "fatura", limit = 5)
        assertEquals(listOf(1L, 2L, 3L), hits.map { it.document.id })

        // Limit is strictly respected
        assertEquals(listOf(1L, 2L), filterMatchingDocumentsForGlobalSearch(all, "fatura", limit = 2).map { it.document.id })
    }

    @Test
    fun cleanOcrTextFormattingRejoinsHyphensUnwrapsParagraphsAndPreservesLists() {
        val raw = "Bu  söz-\nleşme taraflar\narasında   imzalandı.\r\n\r\nMaddeler:\n- Birinci madde\n- İkinci madde"
        val cleaned = cleanOcrTextFormatting(raw, unwrapParagraphs = true)
        assertEquals(
            "Bu sözleşme taraflar arasında imzalandı.\n\nMaddeler:\n- Birinci madde\n- İkinci madde",
            cleaned
        )
        assertEquals("", cleanOcrTextFormatting("   \r\n  "))

        val preserveBreaks = cleanOcrTextFormatting("Satır  bir\n\n\nSatır iki", unwrapParagraphs = false)
        assertEquals("Satır bir\n\nSatır iki", preserveBreaks)
    }

    @Test
    fun replaceOcrOccurrencesHandlesTurkishCaseAndCountsMatches() {
        val sample = "İstanbul şubesi ve istanbul deposu, ayrıca İSTANBUL ofisi."
        val (replaced, count) = replaceOcrOccurrences(sample, "istanbul", "Ankara", ignoreCase = true)
        assertEquals(3, count)
        assertEquals("Ankara şubesi ve Ankara deposu, ayrıca Ankara ofisi.", replaced)

        val (caseSensitive, sensitiveCount) = replaceOcrOccurrences(sample, "istanbul", "Ankara", ignoreCase = false)
        assertEquals(1, sensitiveCount)
        assertTrue(caseSensitive.contains("İstanbul şubesi"))
        assertTrue(caseSensitive.contains("ve Ankara deposu"))

        assertEquals(sample to 0, replaceOcrOccurrences(sample, "", "Ankara"))
    }

    @Test
    fun extractOcrQuickEntitiesFindsIbanEmailPhoneDateAndAmountWithoutDuplicates() {
        val text = """
            IBAN: TR12 0006 2000 1234 0006 6789 01
            Tekrar IBAN: tr120006200012340006678901
            E-posta: info@ornekfirma.com
            Tel: 0532 123 45 67
            Tarih: 14.03.2026
            Genel Toplam: 1.250,50 TL
        """.trimIndent()
        val entities = extractOcrQuickEntities(text, maxPerType = 2)
        val byType = entities.groupBy { it.type }

        assertEquals(listOf("TR120006200012340006678901"), byType[OcrQuickEntityType.IBAN]?.map { it.value })
        assertEquals(listOf("info@ornekfirma.com"), byType[OcrQuickEntityType.EMAIL]?.map { it.value })
        assertEquals(listOf("0532 123 45 67"), byType[OcrQuickEntityType.PHONE]?.map { it.value })
        assertEquals(listOf("14.03.2026"), byType[OcrQuickEntityType.DATE]?.map { it.value })
        assertEquals(listOf("1.250,50 TL"), byType[OcrQuickEntityType.AMOUNT]?.map { it.value })
        assertTrue(extractOcrQuickEntities("   ").isEmpty())
    }

    @Test
    fun cameraPinchZoomHelpersClampDetectDetentsAndMapLogarithmically() {
        // Clamping & non-finite safety
        assertEquals(1.5f, clampPinchZoomRatio(1.0f, 1.5f, 0.5f, 4.0f), 1e-4f)
        assertEquals(4.0f, clampPinchZoomRatio(3.0f, 2.0f, 0.5f, 4.0f), 1e-4f)
        assertEquals(0.5f, clampPinchZoomRatio(0.6f, 0.5f, 0.5f, 4.0f), 1e-4f)
        assertEquals(1.0f, clampPinchZoomRatio(1.0f, Float.NaN, 0.5f, 4.0f), 1e-4f)

        // Detent crossing upward & downward
        val stops = listOf(0.6f, 1.0f, 1.5f, 2.0f)
        assertEquals(1.0f, detectZoomDetentCrossed(0.88f, 1.05f, stops))
        assertEquals(1.5f, detectZoomDetentCrossed(1.62f, 1.45f, stops))
        assertEquals(null, detectZoomDetentCrossed(1.12f, 1.35f, stops))

        // Boundary haptic triggers only when pushing against min or max hardware edge
        assertTrue(shouldTriggerBoundaryHaptic(previousRatio = 3.85f, rawNextRatio = 4.10f, minZoom = 0.5f, maxZoom = 4.0f))
        assertTrue(shouldTriggerBoundaryHaptic(previousRatio = 0.58f, rawNextRatio = 0.45f, minZoom = 0.5f, maxZoom = 4.0f))
        assertFalse(shouldTriggerBoundaryHaptic(previousRatio = 4.0f, rawNextRatio = 4.2f, minZoom = 0.5f, maxZoom = 4.0f))

        // Logarithmic progress maps 1.0x exactly halfway between 0.5x and 2.0x
        assertEquals(0.5f, zoomProgressFraction(1.0f, 0.5f, 2.0f), 1e-3f)
        assertEquals(0.0f, zoomProgressFraction(0.5f, 0.5f, 2.0f), 1e-3f)
        assertEquals(1.0f, zoomProgressFraction(2.0f, 0.5f, 2.0f), 1e-3f)

        // Double-tap toggles cleanly between 1.0x and close-up 2.0x
        assertEquals(2.0f, resolveDoubleTapZoomTarget(1.0f, 0.5f, 4.0f), 1e-4f)
        assertEquals(1.0f, resolveDoubleTapZoomTarget(2.0f, 0.5f, 4.0f), 1e-4f)
        assertEquals(1.5f, resolveDoubleTapZoomTarget(1.0f, 1.0f, 1.5f), 1e-4f)
    }

    @Test
    fun pdfArchivePresetAndLivePreviewHelpersCalculateModesAndSheets() {
        val base = PdfExportOptions(includePageNumbers = false, includeCoverPage = false, includeTableOfContents = false)
        val archiveOpts = base.applyQuickPreset(QuickSharePreset.ARCHIVE, hasOcrText = true)
        assertTrue(archiveOpts.includeCoverPage)
        assertTrue(archiveOpts.includeTableOfContents)
        assertTrue(archiveOpts.includeSearchableTextLayer)
        assertTrue(archiveOpts.includePageNumbers)

        assertEquals(
            listOf(PdfPreviewMode.COVER, PdfPreviewMode.TOC, PdfPreviewMode.CONTENT),
            resolveAvailablePreviewModes(archiveOpts)
        )
        assertEquals(5, estimateTotalPdfOutputSheets(contentPages = 3, options = archiveOpts))

        // Turning off cover & TOC collapses preview mode back to CONTENT safely
        val plainOpts = archiveOpts.copy(includeCoverPage = false, includeTableOfContents = false, layoutMode = PdfPageLayoutMode.TWO_UP)
        assertEquals(listOf(PdfPreviewMode.CONTENT), resolveAvailablePreviewModes(plainOpts))
        assertEquals(PdfPreviewMode.CONTENT, resolveEffectivePreviewMode(PdfPreviewMode.COVER, plainOpts))
        assertEquals(PdfPreviewMode.CONTENT, resolveEffectivePreviewMode(PdfPreviewMode.TOC, plainOpts))
        assertEquals(2, estimateTotalPdfOutputSheets(contentPages = 3, options = plainOpts))

        // Watermark alpha clamping respects style ranges
        assertEquals(0.22f, computeLiveWatermarkAlpha(0.22f, WatermarkStyle.DIAGONAL_SINGLE), 1e-4f)
        assertEquals(0.72f, computeLiveWatermarkAlpha(0.95f, WatermarkStyle.FOOTER_BANNER), 1e-4f)
        assertEquals(0.18f, computeLiveWatermarkAlpha(0.05f, WatermarkStyle.FOOTER_BANNER), 1e-4f)
    }

    @Test
    fun annotationZoomPanAndStraightLineSnapStayAccurate() {
        assertEquals(1f, clampAnnotationZoom(0.2f), 1e-4f)
        assertEquals(5f, clampAnnotationZoom(9.5f), 1e-4f)
        assertEquals(1f, clampAnnotationZoom(Float.NaN), 1e-4f)

        assertEquals(0f to 0f, clampAnnotationPanOffset(120f, -80f, 800f, 1000f, 600f, 800f, 1f))
        val (px, py) = clampAnnotationPanOffset(5000f, -5000f, 800f, 1000f, 600f, 800f, 2f)
        assertTrue(px in 200f..300f)
        assertTrue(py in -400f..-300f)

        // Slight wobble off horizontal snaps flat when 45-degree lock is enabled
        val horiz = snapLineEndPoint(
            start = NormPoint(0.2f, 0.5f),
            end = NormPoint(0.7f, 0.53f),
            snapEnabled = true,
            aspectRatioWidthOverHeight = 0.75f
        )
        assertEquals(0.5f, horiz.y, 1e-3f)
        assertTrue(horiz.x > 0.65f)

        // Disabled snap preserves free endpoint
        val free = snapLineEndPoint(
            start = NormPoint(0.2f, 0.5f),
            end = NormPoint(0.7f, 0.53f),
            snapEnabled = false
        )
        assertEquals(0.7f, free.x, 1e-4f)
        assertEquals(0.53f, free.y, 1e-4f)

        // Length helper returns exact Euclidean distance
        assertEquals(0.5f, computeStraightLineLengthFraction(NormPoint(0.1f, 0.2f), NormPoint(0.4f, 0.6f)), 1e-4f)
    }

    @Test
    fun pageReadabilityAnalyzerScoresSharpTextHighAndLowContrastPoorly() {
        // High-contrast crisp checkerboard (simulated sharp black text on white paper)
        val w = 20
        val h = 20
        val sharpLuma = IntArray(w * h) { idx ->
            val x = idx % w
            val y = idx / w
            if ((x + y) % 2 == 0) 240 else 20
        }
        val crispReport = computeReadabilityReportFromLuma(sharpLuma, w, h)
        assertTrue("Expected high readability score, got ${crispReport.scorePercent}", crispReport.scorePercent >= 82)
        assertEquals(ReadabilityGrade.EXCELLENT, crispReport.grade)
        assertEquals(null, crispReport.suggestedFilter)

        // Flat low-contrast gray sheet should score low and suggest Otsu B&W
        val flatLuma = IntArray(w * h) { idx -> 125 + (idx % 6) }
        val flatReport = computeReadabilityReportFromLuma(flatLuma, w, h)
        assertTrue("Expected low readability score, got ${flatReport.scorePercent}", flatReport.scorePercent < 48)
        assertEquals(ReadabilityGrade.POOR, flatReport.grade)
        assertEquals(ScanFilter.BW_OTSU, flatReport.suggestedFilter)
    }

    @Test
    fun toolsDensityToggleAndFilesHealthSummaryHandleAllCases() {
        assertEquals(ToolsDensityMode.COMPACT, ToolsDensityMode.DETAILED.toggle())
        assertEquals(ToolsDensityMode.DETAILED, ToolsDensityMode.COMPACT.toggle())

        assertEquals("Sonuç yok", computeToolsFilterSummary(0, 0))
        assertEquals("4 araç bulundu", computeToolsFilterSummary(4, 0))
        assertEquals("2 belge bulundu", computeToolsFilterSummary(0, 2))
        assertEquals("3 araç • 5 belge", computeToolsFilterSummary(3, 5))

        val health: FilesArchiveHealthSummary = computeFilesArchiveHealthSummary(
            emptyFolderCount = -2,
            missingOcrCount = 7,
            lockedCount = 1
        )
        assertEquals(0, health.emptyFolderCount)
        assertEquals(7, health.missingOcrCount)
        assertEquals(1, health.lockedCount)
        assertEquals(7, health.totalActionableIssues)
    }

    @Test
    fun batchScanningAndPdfBundleHelpersWorkCorrectly() {
        // Reorder bounds and normal swaps
        val items = listOf("p1", "p2", "p3", "p4")
        assertEquals(listOf("p2", "p3", "p1", "p4"), reorderPendingPages(items, 0, 2))
        assertEquals(listOf("p4", "p1", "p2", "p3"), reorderPendingPages(items, 3, 0))
        assertEquals(items, reorderPendingPages(items, -1, 1))
        assertEquals(items, reorderPendingPages(items, 1, 9))
        assertEquals(items, reorderPendingPages(items, 2, 2))

        // Bundle eligibility
        assertFalse(canBundleBatchToPdf(pageCount = 0, isBundling = false))
        assertFalse(canBundleBatchToPdf(pageCount = 3, isBundling = true))
        assertTrue(canBundleBatchToPdf(pageCount = 1, isBundling = false))
        assertTrue(canBundleBatchToPdf(pageCount = 5, isBundling = false))

        // Page count and status hints
        assertEquals("Henüz sayfa yok", formatBatchPageCountLabel(0))
        assertEquals("1 sayfa", formatBatchPageCountLabel(1))
        assertEquals("4 sayfa", formatBatchPageCountLabel(4))
        assertEquals("Toplu Tarama • Çektikçe tek PDF'e eklenir", formatBatchBundleStatusHint(0, null))
        assertEquals("Sayfa 2 yeniden çekiliyor", formatBatchBundleStatusHint(3, 1))
        assertTrue(formatBatchBundleStatusHint(3, null).contains("3 sayfa hazır"))

        // Default title resolution
        assertEquals("Kira Sözleşmesi", buildBatchBundleDefaultTitle("  Kira Sözleşmesi  ", 4))
        assertEquals("Toplu Tarama (3 Sayfa)", buildBatchBundleDefaultTitle("   ", 3))
        assertEquals("Toplu Tarama", buildBatchBundleDefaultTitle("", 1))

        // Filter summary
        assertEquals("Varsayılan", computeBatchFilterSummary(emptyList()))
        assertEquals(ScanFilter.MAGIC_COLOR.label, computeBatchFilterSummary(listOf(ScanFilter.MAGIC_COLOR, ScanFilter.MAGIC_COLOR)))
        assertEquals("Karma filtre (2)", computeBatchFilterSummary(listOf(ScanFilter.MAGIC_COLOR, ScanFilter.GRAY)))

        // PDF size estimation & progress state
        assertEquals(0L, estimateBatchPdfSizeBytes(0, 85))
        val singleSize = estimateBatchPdfSizeBytes(1, 85)
        val multiSize = estimateBatchPdfSizeBytes(5, 85)
        assertTrue(multiSize > singleSize * 4)
        assertEquals("~0 KB", formatEstimatedPdfSizeLabel(0L))
        assertTrue(formatEstimatedPdfSizeLabel(450_000L).endsWith("KB"))
        assertTrue(formatEstimatedPdfSizeLabel(2_500_000L).endsWith("MB"))

        val progress = BatchBundleProgressState(isBundling = true, processedPages = 2, totalPages = 4)
        assertEquals(0.5f, progress.progressFraction, 0.001f)
        assertEquals(0f, BatchBundleProgressState().progressFraction, 0.001f)
    }

    @Test
    fun inkPopAndSepiaArchiveFiltersWorkCorrectly() {
        // Ink+ snaps neutral paper background to pure white
        val paper = DocumentImageProcessor.computeInkPopPixel(
            r = 212, g = 210, b = 206, localMean = 210f, localStdDev = 6f
        )
        assertEquals(Triple(255, 255, 255), paper)

        // Ink+ preserves & intensifies blue pen ink rather than flattening to gray
        val blueInk = DocumentImageProcessor.computeInkPopPixel(
            r = 45, g = 75, b = 195, localMean = 210f, localStdDev = 45f
        )
        assertTrue("Expected blue channel dominant for blue ink, got $blueInk", blueInk.third > blueInk.first + 80)

        // Sepia Archive produces warm parchment paper (R >= G >= B) and crisp espresso ink
        val sepiaPaper = DocumentImageProcessor.computeSepiaArchivePixel(
            luma = 225, localMean = 220f, localStdDev = 4f
        )
        assertTrue(sepiaPaper.first >= sepiaPaper.second && sepiaPaper.second > sepiaPaper.third)
        assertTrue(sepiaPaper.first >= 235)

        val sepiaInk = DocumentImageProcessor.computeSepiaArchivePixel(
            luma = 30, localMean = 215f, localStdDev = 42f
        )
        assertTrue(sepiaInk.first < 70 && sepiaInk.first >= sepiaInk.second && sepiaInk.second >= sepiaInk.third)

        // Both presets integrate into GPU preview matrices, shadow cleanup, and quick strip categories
        assertTrue(buildScanFilterMatrixValues(ScanFilter.INK_POP)?.size == 20)
        assertTrue(buildScanFilterMatrixValues(ScanFilter.SEPIA_ARCHIVE)?.size == 20)
        assertTrue(shouldEnableShadowCleanupForQuickFilter(ScanFilter.INK_POP))
        assertTrue(shouldEnableShadowCleanupForQuickFilter(ScanFilter.SEPIA_ARCHIVE))

        val quick = quickRealTimeFilters()
        assertTrue(quick.containsAll(listOf(ScanFilter.MAGIC_COLOR, ScanFilter.GRAY, ScanFilter.BW, ScanFilter.INK_POP, ScanFilter.SEPIA_ARCHIVE)))
        assertTrue(filterQuickStripByCategory(quick, ScanFilterCategory.COLOR).contains(ScanFilter.INK_POP))
        assertTrue(filterQuickStripByCategory(quick, ScanFilterCategory.GRAYSCALE).contains(ScanFilter.GRAY))
        assertTrue(filterQuickStripByCategory(quick, ScanFilterCategory.BW).contains(ScanFilter.BW))
        assertTrue(filterQuickStripByCategory(quick, ScanFilterCategory.SPECIAL).contains(ScanFilter.SEPIA_ARCHIVE))
        assertEquals(quick, filterQuickStripByCategory(quick, ScanFilterCategory.ALL))
    }

    @Test
    fun cropAspectHomeDigestVatBreakdownSettingsAndDetailHelpersWork() {
        // 1. Crop aspect ratio locking
        val baseQuad = DocumentQuad(
            topLeft = NormPoint(0.1f, 0.1f),
            topRight = NormPoint(0.9f, 0.1f),
            bottomRight = NormPoint(0.9f, 0.9f),
            bottomLeft = NormPoint(0.1f, 0.9f)
        )
        val idQuad = buildAspectLockedQuad(baseQuad, CropAspectPreset.ID_CARD, imageAspectWOverH = 1f)
        val idW = idQuad.topRight.x - idQuad.topLeft.x
        val idH = idQuad.bottomLeft.y - idQuad.topLeft.y
        assertTrue("ID card preset should be landscape, got w=$idW h=$idH", idW > idH * 1.4f)
        assertEquals(baseQuad, buildAspectLockedQuad(baseQuad, CropAspectPreset.FREE, 1f))
        assertEquals("Oranı Tümü (4)", formatBatchApplyRatioLabel(4))

        // 2. Home digest & duplicate detection
        val docs = listOf(
            sampleDoc(id = 1L, title = "Kira  Sözleşmesi", isPinned = true),
            sampleDoc(id = 2L, title = "kira sözleşmesi"),
            sampleDoc(id = 3L, title = "Vergi", reminderAt = 1_900_000_000_000L)
        )
        val dups = detectLikelyDuplicateDocuments(docs)
        assertEquals(1, dups.size)
        assertEquals(2, dups.first().docIds.size)
        val digest = computeHomeDigestSummary(docs, recentDocIds = listOf(3L))
        assertEquals(3L, digest.resumeDoc?.document?.id)
        assertEquals(1, digest.pinnedCount)
        assertEquals(1, digest.reminderCount)
        assertEquals(1, digest.duplicateExtraCount)

        // 3. Receipt VAT & net breakdown (1 explicit + 1 estimated at 20%)
        val vat = computeReceiptVatBreakdown(
            entries = listOf(120.0 to 20.0, 240.0 to 0.0),
            defaultVatRate = 0.20
        )
        assertEquals(360.0, vat.grossTotal, 0.01)
        assertEquals(60.0, vat.vatTotal, 0.01)
        assertEquals(300.0, vat.netTotal, 0.01)
        assertEquals(20, vat.effectiveVatRatePercent)
        assertEquals(1, vat.estimatedDocCount)

        // 4. Settings quick toggle count
        assertEquals(0, computeEnabledQuickSettingsCount(false, false, false, false))
        assertEquals(3, computeEnabledQuickSettingsCount(true, false, true, true))
        assertEquals(4, computeEnabledQuickSettingsCount(true, true, true, true))

        // 5. Document detail filter digest
        val pages = listOf(
            PageEntity(id = 1L, documentId = 1L, pageIndex = 0, originalPath = "", processedPath = "", filterName = ScanFilter.MAGIC_COLOR.name, aiDetected = true),
            PageEntity(id = 2L, documentId = 1L, pageIndex = 1, originalPath = "", processedPath = "", filterName = ScanFilter.GRAY.name, aiDetected = false)
        )
        val detailDigest = computeDocumentDetailFilterDigest(pages, documentHasExtractedText = true)
        assertEquals(2, detailDigest.pageCount)
        assertEquals("Karma (2)", detailDigest.filterSummaryLabel)
        assertTrue(detailDigest.hasOcrText)
        assertEquals(1, detailDigest.aiDetectedCount)
    }
}
