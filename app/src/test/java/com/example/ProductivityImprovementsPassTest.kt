package com.example

import android.view.KeyEvent
import com.example.data.DocumentEntity
import com.example.data.DocumentWithPages
import com.example.data.PageEntity
import com.example.ui.components.BatchLockSoundStyle
import com.example.ui.components.OCR_MAX_FONT_SIZE_SP
import com.example.ui.components.OCR_MIN_FONT_SIZE_SP
import com.example.ui.components.OcrLineSpacingPreset
import com.example.ui.components.QuickStampPreset
import com.example.ui.components.computeOcrCleanupAvailable
import com.example.ui.components.computeStaggeredStampPosition
import com.example.ui.components.filterToolsDocPickerCandidates
import com.example.ui.components.formatPinnedToolsActionLabel
import com.example.ui.components.formatPinnedToolsCountBadge
import com.example.ui.components.replaceFirstOcrOccurrence
import com.example.ui.components.resolveToolsDocPickerTitle
import com.example.ui.components.shouldInterceptVolumeKeyForCapture
import com.example.ui.components.stepOcrFontSizeSp
import com.example.ui.components.synthesizeBatchLockClickPcm
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class ProductivityImprovementsPassTest {

    @Test
    fun ocrReaderControlsAndSingleReplaceWork() {
        assertEquals(OCR_MIN_FONT_SIZE_SP, stepOcrFontSizeSp(OCR_MIN_FONT_SIZE_SP, -2))
        assertEquals(OCR_MAX_FONT_SIZE_SP, stepOcrFontSizeSp(OCR_MAX_FONT_SIZE_SP, +2))
        assertEquals(16, stepOcrFontSizeSp(15, +1))
        assertEquals(OcrLineSpacingPreset.COMFORTABLE, OcrLineSpacingPreset.NORMAL.next())
        assertEquals(OcrLineSpacingPreset.COMPACT, OcrLineSpacingPreset.COMFORTABLE.next())

        val (updated, replaced) = replaceFirstOcrOccurrence(
            text = "İstanbul ve istanbul şubeleri",
            find = "istanbul",
            replacement = "Ankara",
            ignoreCase = true
        )
        assertTrue(replaced)
        assertEquals("Ankara ve istanbul şubeleri", updated)

        val (unchanged, notReplaced) = replaceFirstOcrOccurrence("Merhaba", "yok", "var")
        assertFalse(notReplaced)
        assertEquals("Merhaba", unchanged)

        assertTrue(computeOcrCleanupAvailable("söz-\nleşme  örneği"))
        assertFalse(computeOcrCleanupAvailable("Temiz metin."))
        assertFalse(computeOcrCleanupAvailable("   "))
    }

    @Test
    fun toolsPinnedHelpersAndDocPickerHelpersWork() {
        assertEquals("Favori Seç", formatPinnedToolsActionLabel(0))
        assertEquals("Düzenle (3)", formatPinnedToolsActionLabel(3))
        assertEquals("", formatPinnedToolsCountBadge(0))
        assertEquals("4 sabitli", formatPinnedToolsCountBadge(4))

        assertEquals("PDF Şifreleme & Kilit Açma", resolveToolsDocPickerTitle("PDF_SECURITY"))
        assertEquals("Hedef Boyutlu PDF Paketleyici", resolveToolsDocPickerTitle("PDF_TARGET_SIZE"))
        assertEquals("Çeviri için Belge Seç", resolveToolsDocPickerTitle("UNKNOWN_MODE"))

        val singlePageDoc = DocumentWithPages(
            document = DocumentEntity(id = 1L, title = "Tek"),
            pages = listOf(PageEntity(id = 10L, documentId = 1L, pageIndex = 0, originalPath = "/tmp/1.jpg", processedPath = "/tmp/1.jpg"))
        )
        val multiPageDoc = DocumentWithPages(
            document = DocumentEntity(id = 2L, title = "Çoklu"),
            pages = listOf(
                PageEntity(id = 20L, documentId = 2L, pageIndex = 0, originalPath = "/tmp/2a.jpg", processedPath = "/tmp/2a.jpg"),
                PageEntity(id = 21L, documentId = 2L, pageIndex = 1, originalPath = "/tmp/2b.jpg", processedPath = "/tmp/2b.jpg")
            )
        )
        assertEquals(listOf(multiPageDoc), filterToolsDocPickerCandidates("SPLIT_PAGES", listOf(singlePageDoc, multiPageDoc)))
        assertEquals(2, filterToolsDocPickerCandidates("WATERMARK", listOf(singlePageDoc, multiPageDoc)).size)
    }

    @Test
    fun batchLockSoundStylesProduceDistinctWaveformsAndVolumeShutterGatesWork() {
        val crisp = synthesizeBatchLockClickPcm(style = BatchLockSoundStyle.CRISP_TICK)
        val soft = synthesizeBatchLockClickPcm(style = BatchLockSoundStyle.SOFT_CHIME)
        val dbl = synthesizeBatchLockClickPcm(style = BatchLockSoundStyle.DOUBLE_LOCK)

        assertFalse(crisp.contentEquals(soft))
        assertFalse(crisp.contentEquals(dbl))
        assertFalse(soft.contentEquals(dbl))
        listOf(crisp, soft, dbl).forEach { pcm ->
            assertEquals(0, pcm.first().toInt())
            assertTrue(abs(pcm.last().toInt()) < 10)
            assertTrue(pcm.maxOf { abs(it.toInt()) } in 4_000..(Short.MAX_VALUE * 0.85).toInt())
        }

        assertTrue(shouldInterceptVolumeKeyForCapture(KeyEvent.KEYCODE_VOLUME_DOWN, isCapturing = false, hasError = false, hasModalOpen = false))
        assertTrue(shouldInterceptVolumeKeyForCapture(KeyEvent.KEYCODE_VOLUME_UP, isCapturing = false, hasError = false, hasModalOpen = false))
        assertFalse(shouldInterceptVolumeKeyForCapture(KeyEvent.KEYCODE_VOLUME_DOWN, isCapturing = true, hasError = false, hasModalOpen = false))
        assertFalse(shouldInterceptVolumeKeyForCapture(KeyEvent.KEYCODE_VOLUME_DOWN, isCapturing = false, hasError = true, hasModalOpen = false))
        assertFalse(shouldInterceptVolumeKeyForCapture(KeyEvent.KEYCODE_VOLUME_DOWN, isCapturing = false, hasError = false, hasModalOpen = true))
        assertFalse(shouldInterceptVolumeKeyForCapture(KeyEvent.KEYCODE_BACK, isCapturing = false, hasError = false, hasModalOpen = false))
    }

    @Test
    fun annotateQuickStampsHaveUniqueLabelsAndStaggeredPositions() {
        val labels = QuickStampPreset.entries.map { it.label }
        assertEquals(labels.size, labels.distinct().size)
        assertTrue(labels.contains("ONAYLANDI"))
        assertTrue(labels.contains("ÖDENDİ"))

        val p0 = computeStaggeredStampPosition(0)
        val p1 = computeStaggeredStampPosition(1)
        val p2 = computeStaggeredStampPosition(2)
        assertNotEquals(p0, p1)
        assertNotEquals(p1, p2)
        listOf(p0, p1, p2).forEach { (x, y) ->
            assertTrue(x in 0.2f..0.8f)
            assertTrue(y in 0.15f..0.8f)
        }
    }
}
