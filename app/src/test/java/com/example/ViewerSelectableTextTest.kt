package com.example

import com.example.scanner.OcrTextBlock
import com.example.ui.components.ViewerEntityType
import com.example.ui.components.buildViewerSelectableLines
import com.example.ui.components.computeFittedContentRect
import com.example.ui.components.computeLineSelectionRange
import com.example.ui.components.extractViewerEntities
import com.example.ui.components.findLineIndexAtContainerPoint
import com.example.ui.components.findLineIndexAtNormalizedPoint
import com.example.ui.components.findMatchingLineIndices
import com.example.ui.components.formatSelectedLinesForCopy
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ViewerSelectableTextTest {

    @Test
    fun buildViewerSelectableLinesSortsInReadingOrderAndFiltersInvalidBoxes() {
        val rawBlocks = listOf(
            OcrTextBlock("Line 2", left = 0.1f, top = 0.30f, right = 0.5f, bottom = 0.35f),
            OcrTextBlock("   ", left = 0.1f, top = 0.10f, right = 0.3f, bottom = 0.14f),
            OcrTextBlock("Broken", left = 0.5f, top = 0.10f, right = 0.4f, bottom = 0.14f),
            OcrTextBlock("RightCol", left = 0.55f, top = 0.105f, right = 0.85f, bottom = 0.145f),
            OcrTextBlock("LeftCol", left = 0.1f, top = 0.10f, right = 0.4f, bottom = 0.14f)
        )
        val lines = buildViewerSelectableLines(rawBlocks)
        assertEquals(3, lines.size)
        assertEquals("LeftCol", lines[0].text)
        assertEquals(0, lines[0].index)
        assertEquals("RightCol", lines[1].text)
        assertEquals(1, lines[1].index)
        assertEquals("Line 2", lines[2].text)
        assertEquals(2, lines[2].index)
    }

    @Test
    fun computeFittedContentRectHandlesLetterboxingCorrectly() {
        // Container 1000x1000 with portrait 500x1000 image -> fits height (1000), width 500 centered at x=250
        val portraitFit = computeFittedContentRect(1000f, 1000f, 500f, 1000f)
        assertEquals(250f, portraitFit.left, 1e-3f)
        assertEquals(0f, portraitFit.top, 1e-3f)
        assertEquals(500f, portraitFit.width, 1e-3f)
        assertEquals(1000f, portraitFit.height, 1e-3f)

        // Container 1000x1000 with landscape 1000x500 image -> fits width (1000), height 500 centered at y=250
        val landscapeFit = computeFittedContentRect(1000f, 1000f, 1000f, 500f)
        assertEquals(0f, landscapeFit.left, 1e-3f)
        assertEquals(250f, landscapeFit.top, 1e-3f)
        assertEquals(1000f, landscapeFit.width, 1e-3f)
        assertEquals(500f, landscapeFit.height, 1e-3f)
    }

    @Test
    fun findLineIndexAtNormalizedPointRespectsBoundsAndPadding() {
        val lines = buildViewerSelectableLines(
            listOf(
                OcrTextBlock("Invoice #123", left = 0.10f, top = 0.20f, right = 0.45f, bottom = 0.25f),
                OcrTextBlock("Total: 250 TL", left = 0.10f, top = 0.40f, right = 0.50f, bottom = 0.45f)
            )
        )
        assertEquals(0, findLineIndexAtNormalizedPoint(lines, 0.25f, 0.22f))
        assertEquals(1, findLineIndexAtNormalizedPoint(lines, 0.48f, 0.43f))
        assertEquals(0, findLineIndexAtNormalizedPoint(lines, 0.092f, 0.22f, hitPadding = 0.015f))
        assertNull(findLineIndexAtNormalizedPoint(lines, 0.80f, 0.80f))
    }

    @Test
    fun findLineIndexAtContainerPointMapsFitAndFillBoundsAccurately() {
        val lines = buildViewerSelectableLines(
            listOf(
                OcrTextBlock("Header", left = 0.20f, top = 0.20f, right = 0.80f, bottom = 0.30f)
            )
        )
        // Portrait 500x1000 in 1000x1000 container -> drawn rect is x=[250..750], y=[0..1000]
        // Normalized x=0.50 is container x=500; normalized y=0.25 is container y=250.
        assertEquals(
            0,
            findLineIndexAtContainerPoint(
                lines = lines,
                offsetX = 500f,
                offsetY = 250f,
                containerWidth = 1000f,
                containerHeight = 1000f,
                imageWidth = 500,
                imageHeight = 1000,
                useFitBounds = true
            )
        )
        // Left letterbox margin (x=50 -> nx=-0.4) should not match
        assertNull(
            findLineIndexAtContainerPoint(
                lines = lines,
                offsetX = 50f,
                offsetY = 250f,
                containerWidth = 1000f,
                containerHeight = 1000f,
                imageWidth = 500,
                imageHeight = 1000,
                useFitBounds = true
            )
        )
        // Full fill bounds maps x=500 directly to 0.50 and y=250 to 0.25
        assertEquals(
            0,
            findLineIndexAtContainerPoint(
                lines = lines,
                offsetX = 500f,
                offsetY = 250f,
                containerWidth = 1000f,
                containerHeight = 1000f,
                imageWidth = 500,
                imageHeight = 1000,
                useFitBounds = false
            )
        )
    }

    @Test
    fun computeLineSelectionRangeAndFormatSelectedLinesForCopy() {
        val lines = buildViewerSelectableLines(
            listOf(
                OcrTextBlock("Tutar:", left = 0.10f, top = 0.20f, right = 0.25f, bottom = 0.24f),
                OcrTextBlock("1.450,00 TL", left = 0.65f, top = 0.202f, right = 0.90f, bottom = 0.242f),
                OcrTextBlock("KDV Dahil", left = 0.10f, top = 0.30f, right = 0.40f, bottom = 0.34f)
            )
        )
        assertEquals(setOf(0, 1, 2), computeLineSelectionRange(2, 0))
        assertEquals("Tutar: 1.450,00 TL", formatSelectedLinesForCopy(lines, setOf(0, 1)))
        assertEquals("Tutar: 1.450,00 TL\nKDV Dahil", formatSelectedLinesForCopy(lines, setOf(0, 1, 2)))
        assertEquals("", formatSelectedLinesForCopy(lines, emptySet()))
    }

    @Test
    fun findMatchingLineIndicesSupportsTurkishCaseAndDiacriticFolding() {
        val lines = buildViewerSelectableLines(
            listOf(
                OcrTextBlock("FATURA NO: 2026-09", left = 0.1f, top = 0.1f, right = 0.6f, bottom = 0.14f),
                OcrTextBlock("Banka İşlem Özeti", left = 0.1f, top = 0.2f, right = 0.6f, bottom = 0.24f),
                OcrTextBlock("Teşekkürler", left = 0.1f, top = 0.3f, right = 0.5f, bottom = 0.34f)
            )
        )
        assertEquals(setOf(0), findMatchingLineIndices(lines, "fatura"))
        assertEquals(setOf(1), findMatchingLineIndices(lines, "islem ozeti"))
        assertEquals(emptySet<Int>(), findMatchingLineIndices(lines, "   "))
    }

    @Test
    fun extractViewerEntitiesDetectsIbanPhoneUrlAndEmailWithoutIbanPhoneOverlap() {
        val sampleText = """
            Hesap IBAN: TR33 0006 1005 1978 6457 8413 26
            Destek Tel: +90 532 123 45 67
            İkinci Tel: 0532 123 45 67
            Web: www.belgetara.example.com/destek
            E-posta: fatura@belgetara.example.com
            Tekrar E-posta: fatura@belgetara.example.com
        """.trimIndent()

        val entities = extractViewerEntities(sampleText)
        val ibans = entities.filter { it.type == ViewerEntityType.IBAN }
        val phones = entities.filter { it.type == ViewerEntityType.PHONE }
        val urls = entities.filter { it.type == ViewerEntityType.URL }
        val emails = entities.filter { it.type == ViewerEntityType.EMAIL }

        assertEquals(1, ibans.size)
        assertEquals("TR330006100519786457841326", ibans.first().actionValue)

        // Two phone numbers present, IBAN digits must NOT produce a false-positive phone entity
        assertEquals(2, phones.size)
        assertTrue(phones.any { it.actionValue == "+905321234567" })
        assertTrue(phones.any { it.actionValue == "05321234567" })

        assertEquals(1, urls.size)
        assertEquals("https://www.belgetara.example.com/destek", urls.first().actionValue)

        // Duplicate email must be deduplicated
        assertEquals(1, emails.size)
        assertEquals("fatura@belgetara.example.com", emails.first().actionValue)
    }
}
