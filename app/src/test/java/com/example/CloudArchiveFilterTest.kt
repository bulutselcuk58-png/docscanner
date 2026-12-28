package com.example

import com.example.backup.CloudDocument
import com.example.ui.screens.CloudDateFilterPreset
import com.example.ui.screens.CloudDateRange
import com.example.ui.screens.matchesCloudDateFilter
import com.example.ui.screens.matchesCloudQuickSearch
import com.example.ui.screens.resolveCloudDocumentTimestamp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

class CloudArchiveFilterTest {

    private val tz: TimeZone = TimeZone.getTimeZone("Europe/Istanbul")

    private fun localTime(year: Int, monthZeroBased: Int, day: Int, hour: Int = 12): Long =
        Calendar.getInstance(tz).apply {
            set(year, monthZeroBased, day, hour, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

    private fun utcMidnight(year: Int, monthZeroBased: Int, day: Int): Long =
        Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            set(year, monthZeroBased, day, 0, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

    @Test
    fun `matches date filter presets relative to current day`() {
        val now = localTime(2026, Calendar.DECEMBER, 23, 14)
        val todayDoc = localTime(2026, Calendar.DECEMBER, 23, 1)
        val sixDaysAgo = localTime(2026, Calendar.DECEMBER, 17, 10)
        val tenDaysAgo = localTime(2026, Calendar.DECEMBER, 13, 10)
        val lastYear = localTime(2025, Calendar.DECEMBER, 31, 23)

        assertTrue(matchesCloudDateFilter(todayDoc, CloudDateFilterPreset.TODAY, nowMs = now, timeZone = tz))
        assertFalse(matchesCloudDateFilter(sixDaysAgo, CloudDateFilterPreset.TODAY, nowMs = now, timeZone = tz))

        assertTrue(matchesCloudDateFilter(sixDaysAgo, CloudDateFilterPreset.LAST_7_DAYS, nowMs = now, timeZone = tz))
        assertFalse(matchesCloudDateFilter(tenDaysAgo, CloudDateFilterPreset.LAST_7_DAYS, nowMs = now, timeZone = tz))

        assertTrue(matchesCloudDateFilter(tenDaysAgo, CloudDateFilterPreset.LAST_30_DAYS, nowMs = now, timeZone = tz))
        assertTrue(matchesCloudDateFilter(tenDaysAgo, CloudDateFilterPreset.THIS_YEAR, nowMs = now, timeZone = tz))
        assertFalse(matchesCloudDateFilter(lastYear, CloudDateFilterPreset.THIS_YEAR, nowMs = now, timeZone = tz))
    }

    @Test
    fun `matches custom UTC picker range in local timezone without off-by-one`() {
        val range = CloudDateRange(
            startUtcMs = utcMidnight(2026, Calendar.DECEMBER, 10),
            endUtcMs = utcMidnight(2026, Calendar.DECEMBER, 12)
        )
        val earlyStartDay = localTime(2026, Calendar.DECEMBER, 10, 0)
        val lateEndDay = localTime(2026, Calendar.DECEMBER, 12, 23)
        val beforeRange = localTime(2026, Calendar.DECEMBER, 9, 23)
        val afterRange = localTime(2026, Calendar.DECEMBER, 13, 0)

        assertTrue(matchesCloudDateFilter(earlyStartDay, CloudDateFilterPreset.CUSTOM, range, timeZone = tz))
        assertTrue(matchesCloudDateFilter(lateEndDay, CloudDateFilterPreset.CUSTOM, range, timeZone = tz))
        assertFalse(matchesCloudDateFilter(beforeRange, CloudDateFilterPreset.CUSTOM, range, timeZone = tz))
        assertFalse(matchesCloudDateFilter(afterRange, CloudDateFilterPreset.CUSTOM, range, timeZone = tz))
    }

    @Test
    fun `quick search matches hashtags, receipt dates, formatted dates, and multi-word queries`() {
        val doc = CloudDocument(
            id = "doc-1",
            title = "Elektrik Faturası",
            extractedText = "Son ödeme tarihi 25 Aralık",
            receiptMerchant = "BEDAŞ",
            receiptDate = "15.12.2026",
            tags = listOf("Fatura", "Ev"),
            clientUpdatedAt = localTime(2026, Calendar.DECEMBER, 20, 9)
        )
        val localeTr = Locale.forLanguageTag("tr-TR")

        assertTrue(matchesCloudQuickSearch(doc, "#fatura", "Finans", "20.12.2026 20 Ara 2026", localeTr))
        assertTrue(matchesCloudQuickSearch(doc, "bedaş #ev", "Finans", "20.12.2026 20 Ara 2026", localeTr))
        assertTrue(matchesCloudQuickSearch(doc, "15.12.2026", "Finans", "20.12.2026 20 Ara 2026", localeTr))
        assertTrue(matchesCloudQuickSearch(doc, "20 ara", "Finans", "20.12.2026 20 Ara 2026", localeTr))
        assertFalse(matchesCloudQuickSearch(doc, "#kira", "Finans", "20.12.2026 20 Ara 2026", localeTr))
        assertEquals(doc.clientUpdatedAt, resolveCloudDocumentTimestamp(doc))
    }
}
