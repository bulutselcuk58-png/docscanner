package com.example

import com.example.data.SettingsBackupPayload
import com.example.data.decodeSettingsBackup
import com.example.data.encodeSettingsBackup
import com.example.data.parseCategoryDefaultFilters
import com.example.data.resolveDefaultFilterForCategory
import com.example.data.serializeCategoryDefaultFilters
import com.example.scanner.DocumentCategory
import com.example.scanner.DocumentImageProcessor
import com.example.scanner.ScanFilter
import com.example.ui.components.FilterUndoSnapshot
import com.example.ui.components.RealTimeFilterAdjustments
import com.example.ui.components.SavedPageFilterState
import com.example.ui.components.ScanFilterCategory
import com.example.ui.components.buildAdjustedScanFilterMatrixValues
import com.example.ui.components.buildScanFilterMatrixValues
import com.example.ui.components.combineColorMatrixValues
import com.example.ui.components.filtersForCategory
import com.example.ui.components.formatScanFilterBadge
import com.example.ui.components.parseScanFilterName
import com.example.ui.components.quickRealTimeFilters
import com.example.ui.components.resolveEffectivePreviewFilter
import com.example.ui.components.shouldEnableShadowCleanupForQuickFilter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RealTimeFilterTest {

    @Test
    fun quickRealTimeFiltersIncludesCoreDocumentFilters() {
        val filters = quickRealTimeFilters()
        assertTrue(filters.contains(ScanFilter.ORIGINAL))
        assertTrue(filters.contains(ScanFilter.MAGIC_COLOR))
        assertTrue(filters.contains(ScanFilter.BW_MAGIC_COLOR))
        assertTrue(filters.contains(ScanFilter.GRAY))
        assertTrue(filters.contains(ScanFilter.GRAY_THRESHOLD))
        assertTrue(filters.contains(ScanFilter.BW))
        assertTrue(filters.contains(ScanFilter.BW_HIGH_CONTRAST))
        assertTrue(filters.contains(ScanFilter.BW_OTSU))
        assertTrue(filters.contains(ScanFilter.WOLF_BW))
        assertTrue(filters.contains(ScanFilter.WHITEBOARD))
        assertTrue(filters.contains(ScanFilter.OCR_ULTRA))
        assertTrue(filters.contains(ScanFilter.ECO_PRINT))
        assertEquals(filters.size, filters.toSet().size)
    }

    @Test
    fun originalReturnsNullMatrix() {
        assertNull(buildScanFilterMatrixValues(ScanFilter.ORIGINAL))
    }

    @Test
    fun allNonOriginalFiltersProduceFiniteTwentyElementMatrices() {
        ScanFilter.entries
            .filter { it != ScanFilter.ORIGINAL }
            .forEach { filter ->
                val matrix = buildScanFilterMatrixValues(filter)
                assertNotNull("Expected matrix for $filter", matrix)
                assertEquals("Matrix length for $filter", 20, matrix!!.size)
                assertTrue(
                    "All entries must be finite for $filter",
                    matrix.all { it.isFinite() }
                )
            }
    }

    @Test
    fun grayscaleAndBwMatricesProduceIdenticalRgbRows() {
        val achromaticFilters = listOf(
            ScanFilter.GRAY,
            ScanFilter.GRAY_THRESHOLD,
            ScanFilter.BW,
            ScanFilter.BW_MAGIC_COLOR,
            ScanFilter.BW_HIGH_CONTRAST,
            ScanFilter.BW_OTSU,
            ScanFilter.WOLF_BW,
            ScanFilter.LOW_LIGHT_ADAPTIVE,
            ScanFilter.OCR_ULTRA,
            ScanFilter.ECO_PRINT
        )
        achromaticFilters.forEach { filter ->
            val m = buildScanFilterMatrixValues(filter)!!
            for (col in 0..4) {
                assertEquals("R/G mismatch col=$col for $filter", m[col], m[5 + col], 1e-4f)
                assertEquals("R/B mismatch col=$col for $filter", m[col], m[10 + col], 1e-4f)
            }
        }
    }

    @Test
    fun combineColorMatrixValuesHandlesNullAndComposition() {
        val gray = buildScanFilterMatrixValues(ScanFilter.GRAY)!!
        assertNull(combineColorMatrixValues(null, null))
        assertTrue(gray.contentEquals(combineColorMatrixValues(gray, null)))
        assertTrue(gray.contentEquals(combineColorMatrixValues(null, gray)))

        val warmTint = floatArrayOf(
            1.0f, 0f, 0f, 0f, 6f,
            0f, 0.95f, 0f, 0f, 2f,
            0f, 0f, 0.84f, 0f, -4f,
            0f, 0f, 0f, 1f, 0f
        )
        val combined = combineColorMatrixValues(gray, warmTint)!!
        assertEquals(20, combined.size)
        // Applying tint after grayscale preserves positive warm bias on R and negative on B
        assertEquals(6f, combined[4], 1e-4f)
        assertEquals(2f, combined[9], 1e-4f)
        assertEquals(-4f, combined[14], 1e-4f)
    }

    @Test
    fun resolveEffectivePreviewFilterSkipsDoubleApplication() {
        assertNull(resolveEffectivePreviewFilter(ScanFilter.MAGIC_COLOR, null))
        assertNull(resolveEffectivePreviewFilter(ScanFilter.MAGIC_COLOR, ScanFilter.MAGIC_COLOR))
        assertEquals(
            ScanFilter.BW,
            resolveEffectivePreviewFilter(ScanFilter.MAGIC_COLOR, ScanFilter.BW)
        )
    }

    @Test
    fun parseScanFilterNameFallsBackToAuto() {
        assertEquals(ScanFilter.MAGIC_COLOR, parseScanFilterName("MAGIC_COLOR"))
        assertEquals(ScanFilter.AUTO, parseScanFilterName("UNKNOWN_VALUE"))
        assertEquals(ScanFilter.AUTO, parseScanFilterName(null))
    }

    @Test
    fun shadowCleanupEnabledForAdaptiveQuickFilters() {
        assertTrue(shouldEnableShadowCleanupForQuickFilter(ScanFilter.MAGIC_COLOR))
        assertTrue(shouldEnableShadowCleanupForQuickFilter(ScanFilter.BW_MAGIC_COLOR))
        assertTrue(shouldEnableShadowCleanupForQuickFilter(ScanFilter.GRAY_THRESHOLD))
        assertTrue(shouldEnableShadowCleanupForQuickFilter(ScanFilter.BW_OTSU))
        assertTrue(shouldEnableShadowCleanupForQuickFilter(ScanFilter.WOLF_BW))
        assertTrue(shouldEnableShadowCleanupForQuickFilter(ScanFilter.LOW_LIGHT_ADAPTIVE))
        assertTrue(shouldEnableShadowCleanupForQuickFilter(ScanFilter.WHITEBOARD))
        assertTrue(shouldEnableShadowCleanupForQuickFilter(ScanFilter.OCR_ULTRA))
        assertTrue(shouldEnableShadowCleanupForQuickFilter(ScanFilter.ECO_PRINT))
        assertFalse(shouldEnableShadowCleanupForQuickFilter(ScanFilter.ORIGINAL))
        assertFalse(shouldEnableShadowCleanupForQuickFilter(ScanFilter.GRAY))
    }

    @Test
    fun adjustmentsClampAndComputeDeltaCorrectly() {
        val defaultAdj = RealTimeFilterAdjustments()
        assertTrue(defaultAdj.isDefault)

        val extreme = RealTimeFilterAdjustments(brightness = 2f, contrast = 5f, thresholdBias = -2f).clamped()
        assertEquals(0.35f, extreme.brightness, 1e-4f)
        assertEquals(1.55f, extreme.contrast, 1e-4f)
        assertEquals(-0.25f, extreme.thresholdBias, 1e-4f)

        val base = RealTimeFilterAdjustments(brightness = 0.1f, contrast = 1.2f, thresholdBias = 0.05f)
        val delta = RealTimeFilterAdjustments(brightness = 0.2f, contrast = 1.5f, thresholdBias = 0.15f).deltaFrom(base)
        assertEquals(0.1f, delta.brightness, 1e-4f)
        assertEquals(1.25f, delta.contrast, 1e-4f)
        assertEquals(0.10f, delta.thresholdBias, 1e-4f)
    }

    @Test
    fun adjustedMatrixAppliesThresholdBiasOnlyToThresholdFilters() {
        val adj = RealTimeFilterAdjustments(brightness = 0f, contrast = 1f, thresholdBias = 0.2f)
        val bwMatrix = buildAdjustedScanFilterMatrixValues(ScanFilter.BW, adj)!!
        val bwBase = buildScanFilterMatrixValues(ScanFilter.BW)!!
        assertTrue("Positive threshold bias should darken B&W translation", bwMatrix[4] < bwBase[4])

        val magicMatrix = buildAdjustedScanFilterMatrixValues(ScanFilter.MAGIC_COLOR, adj)!!
        val magicBase = buildScanFilterMatrixValues(ScanFilter.MAGIC_COLOR)!!
        assertEquals("Non-threshold filter ignores threshold bias", magicBase[4], magicMatrix[4], 1e-4f)
    }

    @Test
    fun filterUndoSnapshotValidatesDocumentAndPageIdsAndPreservesExactPerPageState() {
        val page10State = SavedPageFilterState(filter = ScanFilter.ORIGINAL, brightness = 0.1f, contrast = 1.15f)
        val page12State = SavedPageFilterState(filter = ScanFilter.GRAY, brightness = -0.05f, contrast = 1.3f)
        val snap = FilterUndoSnapshot(
            documentId = 42L,
            targetPageId = null,
            previousStateByPageId = mapOf(
                10L to page10State,
                12L to page12State
            )
        )
        assertTrue(snap.isValidFor(42L, setOf(10L, 11L)))
        assertFalse(snap.isValidFor(99L, setOf(10L, 11L)))
        assertFalse(snap.isValidFor(42L, setOf(11L, 13L)))

        val filtered = snap.entriesFor(setOf(10L, 11L))
        assertEquals(1, filtered.size)
        assertEquals(page10State, filtered[10L])
        assertNull(filtered[12L])

        val singleSnap = FilterUndoSnapshot(
            documentId = 42L,
            targetPageId = 10L,
            previousStateByPageId = mapOf(10L to page10State)
        )
        assertTrue(singleSnap.isValidFor(42L, setOf(10L, 11L)))
        assertFalse(singleSnap.isValidFor(42L, setOf(11L)))
    }

    @Test
    fun whiteboardPixelWhitensGlareAndBoostsMarkerInk() {
        val bg = DocumentImageProcessor.computeWhiteboardPixel(
            r = 212,
            g = 216,
            b = 210,
            localMean = 210f,
            localStdDev = 4f
        )
        assertEquals(Triple(255, 255, 255), bg)

        val blueMarker = DocumentImageProcessor.computeWhiteboardPixel(
            r = 65,
            g = 110,
            b = 185,
            localMean = 205f,
            localStdDev = 28f
        )
        assertTrue("Blue marker stays strongly blue-dominant", blueMarker.third > blueMarker.first + 80)
        assertTrue("Blue marker chroma boosted relative to input", (blueMarker.third - blueMarker.first) > (185 - 65))
    }

    @Test
    fun ocrUltraLumaWhitensNoiseAndDarkensInk() {
        val noise = DocumentImageProcessor.computeOcrUltraLuma(
            luma = 196,
            localMean = 210f,
            localStdDev = 3f
        )
        assertEquals(255, noise)

        val ink = DocumentImageProcessor.computeOcrUltraLuma(
            luma = 70,
            localMean = 195f,
            localStdDev = 32f
        )
        assertEquals(0, ink)
    }

    @Test
    fun ecoPrintLumaBleachesBackgroundAndCapsHeavyInkToner() {
        val bg = DocumentImageProcessor.computeEcoPrintLuma(
            luma = 188,
            localMean = 205f,
            localStdDev = 5f
        )
        assertEquals(255, bg)

        val darkInk = DocumentImageProcessor.computeEcoPrintLuma(
            luma = 0,
            localMean = 180f,
            localStdDev = 35f
        )
        assertTrue("Eco Print caps darkest ink to charcoal (>= 72) to save toner", darkInk in 72..120)
    }

    @Test
    fun filterCategoriesAndBadgesCoverNewPresets() {
        assertEquals(ScanFilter.entries.toList(), filtersForCategory(ScanFilterCategory.ALL))
        assertTrue(filtersForCategory(ScanFilterCategory.COLOR).contains(ScanFilter.WHITEBOARD))
        assertTrue(filtersForCategory(ScanFilterCategory.BW).containsAll(
            listOf(ScanFilter.OCR_ULTRA, ScanFilter.BW_OTSU, ScanFilter.WOLF_BW)
        ))
        assertTrue(filtersForCategory(ScanFilterCategory.GRAYSCALE).contains(ScanFilter.ECO_PRINT))
        assertTrue(filtersForCategory(ScanFilterCategory.SPECIAL).containsAll(
            listOf(ScanFilter.BW_OTSU, ScanFilter.WOLF_BW, ScanFilter.WHITEBOARD, ScanFilter.OCR_ULTRA, ScanFilter.ECO_PRINT)
        ))
        assertEquals("Otsu", formatScanFilterBadge("BW_OTSU"))
        assertEquals("Wolf", formatScanFilterBadge("WOLF_BW"))
        assertEquals("Tahta", formatScanFilterBadge("WHITEBOARD"))
        assertEquals("OCR+", formatScanFilterBadge("OCR_ULTRA"))
        assertEquals("Toner", formatScanFilterBadge("ECO_PRINT"))
    }

    @Test
    fun categoryDefaultFiltersSerializeParseAndFallbackCleanly() {
        val rules = mapOf(
            DocumentCategory.INVOICE to ScanFilter.BW_HIGH_CONTRAST,
            DocumentCategory.NOTES to ScanFilter.ECO_PRINT,
            DocumentCategory.ALL to ScanFilter.VIVID
        )
        val encoded = serializeCategoryDefaultFilters(rules)
        val decoded = parseCategoryDefaultFilters(encoded)
        assertFalse("ALL must not be serialized", decoded.containsKey(DocumentCategory.ALL))
        assertEquals(ScanFilter.BW_HIGH_CONTRAST, decoded[DocumentCategory.INVOICE])
        assertEquals(ScanFilter.ECO_PRINT, decoded[DocumentCategory.NOTES])
        assertEquals(
            ScanFilter.BW_HIGH_CONTRAST,
            resolveDefaultFilterForCategory(DocumentCategory.INVOICE, decoded, ScanFilter.AUTO)
        )
        assertEquals(
            ScanFilter.AUTO,
            resolveDefaultFilterForCategory(DocumentCategory.CONTRACT, decoded, ScanFilter.AUTO)
        )
        assertEquals(
            ScanFilter.AUTO,
            resolveDefaultFilterForCategory(DocumentCategory.ALL, decoded, ScanFilter.AUTO)
        )
    }

    @Test
    fun settingsBackupRoundTripsCategoryDefaultFilters() {
        val payload = SettingsBackupPayload(
            defaultFilter = ScanFilter.MAGIC_COLOR,
            categoryDefaultFilters = mapOf(
                DocumentCategory.INVOICE to ScanFilter.OCR_ULTRA,
                DocumentCategory.ID to ScanFilter.MAGIC_COLOR
            )
        )
        val json = encodeSettingsBackup(payload)
        val parsed = decodeSettingsBackup(json).getOrThrow()
        assertEquals(payload.categoryDefaultFilters, parsed.categoryDefaultFilters)
    }

    @Test
    fun paperSampleColorPicksBrightBackgroundOverDarkOutliers() {
        assertEquals(Triple(255, 255, 255), DocumentImageProcessor.computePaperSampleColor(emptyList()))
        val samples = listOf(
            Triple(30, 25, 20),   // dark finger/shadow
            Triple(45, 40, 35),   // dark ink
            Triple(238, 234, 224), // warm paper
            Triple(242, 238, 228), // warm paper
            Triple(244, 240, 230), // warm paper
            Triple(248, 246, 238)  // highlight
        )
        val fill = DocumentImageProcessor.computePaperSampleColor(samples)
        assertTrue("Expected bright paper tone (>= 235), got $fill", fill.first >= 235 && fill.second >= 235)
    }

    @Test
    fun computeOtsuThresholdSeparatesBimodalDocumentHistogram() {
        val hist = IntArray(256)
        // Dark ink cluster around 45
        for (i in 35..55) hist[i] = 20
        // Bright paper cluster around 225
        for (i in 215..235) hist[i] = 80
        val total = hist.sum()
        val threshold = DocumentImageProcessor.computeOtsuThreshold(hist, total)
        assertTrue("Expected Otsu split between 55 and 215, got $threshold", threshold in 56..214)

        // Degenerate empty input returns neutral 128
        assertEquals(128, DocumentImageProcessor.computeOtsuThreshold(IntArray(256), 0))
    }

    @Test
    fun computeWolfJolionThresholdAdaptsToContrastAndFadedInk() {
        val strongEdgeThresh = DocumentImageProcessor.computeWolfJolionThreshold(
            localMean = 190f,
            localStdDev = 65f,
            minLuma = 20f,
            maxStdDev = 65f,
            k = 0.30f
        )
        val fadedRegionThresh = DocumentImageProcessor.computeWolfJolionThreshold(
            localMean = 190f,
            localStdDev = 10f,
            minLuma = 20f,
            maxStdDev = 65f,
            k = 0.30f
        )
        // In uniform faded regions, Wolf-Jolion drops the threshold well below localMean to avoid background noise
        assertTrue(
            "Expected faded threshold ($fadedRegionThresh) < strong threshold ($strongEdgeThresh)",
            fadedRegionThresh < strongEdgeThresh
        )
        assertTrue(fadedRegionThresh in 100f..175f)
        assertTrue(strongEdgeThresh in 175f..210f)
    }

    @Test
    fun computeGrayscaleStretchBoundsClipsOutliersAndWidensNarrowScans() {
        val hist = IntArray(256)
        // Narrow dull scan between 70 and 195
        for (i in 70..195) hist[i] = 10
        val (blackPoint, whitePoint) = DocumentImageProcessor.computeGrayscaleStretchBounds(hist, hist.sum())
        assertTrue("Expected black point near 70..80, got $blackPoint", blackPoint in 68..85)
        assertTrue("Expected white point near 180..195, got $whitePoint", whitePoint in 175..200)
        assertTrue(whitePoint - blackPoint >= 60)

        // Fallback on empty histogram
        assertEquals(16 to 232, DocumentImageProcessor.computeGrayscaleStretchBounds(IntArray(256), 0))
    }

    @Test
    fun computeMagicColorPixelWhitensWarmPaperWhilePreservingColoredStamp() {
        // Warm off-white paper cast (low chroma, high luma)
        val (pr, pg, pb) = DocumentImageProcessor.computeMagicColorPixel(r0 = 212, g0 = 204, b0 = 186)
        assertTrue("Paper should lift brighter, got ($pr,$pg,$pb)", pr > 212 && pg > 204 && pb > 186)
        assertTrue("Warm paper cast should neutralize closer together", (pr - pb) < (212 - 186))

        // Saturated blue stamp ink must remain strongly blue and vivid
        val (sr, sg, sb) = DocumentImageProcessor.computeMagicColorPixel(r0 = 35, g0 = 70, b0 = 195)
        assertTrue("Blue stamp should stay strongly dominant, got ($sr,$sg,$sb)", sb > sr + 120 && sb > sg + 90)
    }
}

