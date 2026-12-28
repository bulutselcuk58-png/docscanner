package com.example

import com.example.scanner.ScanFilter
import com.example.ui.components.FilterUndoSnapshot
import com.example.ui.components.RealTimeFilterAdjustments
import com.example.ui.components.SavedPageFilterState
import com.example.ui.components.buildAdjustedScanFilterMatrixValues
import com.example.ui.components.buildScanFilterMatrixValues
import com.example.ui.components.combineColorMatrixValues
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
            ScanFilter.LOW_LIGHT_ADAPTIVE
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
        assertTrue(shouldEnableShadowCleanupForQuickFilter(ScanFilter.LOW_LIGHT_ADAPTIVE))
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
}
