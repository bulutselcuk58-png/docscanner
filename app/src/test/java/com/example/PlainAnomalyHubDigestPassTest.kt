package com.example

import com.example.scanner.AiMeetingMinutesResult
import com.example.scanner.AnomalyCategory
import com.example.scanner.AnomalySeverity
import com.example.scanner.ArchiveChatMessage
import com.example.scanner.ArchiveCitation
import com.example.scanner.DocumentAnomalyFinding
import com.example.scanner.MeetingActionItem
import com.example.scanner.SavedMeetingRecord
import com.example.ui.components.computeAnomalySeverityCounts
import com.example.ui.components.formatAnomalyAuditAsMarkdown
import com.example.ui.components.formatArchiveConversationAsMarkdown
import com.example.ui.components.formatDailyControlBriefingAsMarkdown
import com.example.ui.components.formatOpenMeetingTasksAsMarkdown
import com.example.ui.components.formatPlainLanguageAsMarkdown
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PlainAnomalyHubDigestPassTest {

    @Test
    fun formatPlainLanguageAsMarkdown_rendersHeaderCheckboxesAndSummary() {
        val md = formatPlainLanguageAsMarkdown(
            title = "Kira Sözleşmesi",
            plainSummary = "Bu sözleşme 1 yıllık kiralamayı düzenler.",
            keyPoints = listOf("Kira her ayın 5'inde ödenir", "Depozito 2 kira bedelidir"),
            checkedKeyPointIndices = setOf(0)
        )
        assertTrue(md.contains("# Kira Sözleşmesi"))
        assertTrue(md.contains("Bu sözleşme 1 yıllık kiralamayı düzenler."))
        assertTrue(md.contains("## Önemli Noktalar (1 / 2)"))
        assertTrue(md.contains("- [x] Kira her ayın 5'inde ödenir"))
        assertTrue(md.contains("- [ ] Depozito 2 kira bedelidir"))
    }

    @Test
    fun computeAnomalySeverityCounts_andMarkdown_reflectReviewedStateAndImpact() {
        val findings = listOf(
            DocumentAnomalyFinding(
                id = "f1",
                title = "Çift KDV",
                category = AnomalyCategory.MATH_ERROR,
                severity = AnomalySeverity.HIGH,
                amountOrImpact = "1.250 TL",
                explanation = "KDV iki kez hesaplanmış."
            ),
            DocumentAnomalyFinding(
                id = "f2",
                title = "Otomatik Yenileme",
                category = AnomalyCategory.AUTO_RENEWAL,
                severity = AnomalySeverity.MEDIUM,
                explanation = "30 gün önceden iptal edilmezse yenilenir."
            ),
            DocumentAnomalyFinding(
                id = "f3",
                title = "Bilgi Notu",
                category = AnomalyCategory.HIDDEN_FEE,
                severity = AnomalySeverity.LOW
            )
        )
        val counts = computeAnomalySeverityCounts(findings)
        assertEquals(1, counts.high)
        assertEquals(1, counts.medium)
        assertEquals(1, counts.low)
        assertEquals(3, counts.total)

        val md = formatAnomalyAuditAsMarkdown(
            documentTitle = "Telekom Faturası",
            verdictSummary = "İki kalem incelenmelidir.",
            findings = findings,
            reviewedIds = setOf("f1")
        )
        assertTrue(md.contains("**İncelenen:** 1 / 3"))
        assertTrue(md.contains("- [x] **Çift KDV** (Yüksek Risk • 1.250 TL)"))
        assertTrue(md.contains("- [ ] **Otomatik Yenileme** (Dikkat)"))
        assertTrue(md.contains("KDV iki kez hesaplanmış."))
    }

    @Test
    fun formatArchiveConversationAsMarkdown_supportsFullAndPinnedOnlyModes() {
        val messages = listOf(
            ArchiveChatMessage(id = "m1", isUser = true, text = "Son faturanın tutarı nedir?"),
            ArchiveChatMessage(
                id = "m2",
                isUser = false,
                text = "Toplam tutar 480 TL.",
                citations = listOf(ArchiveCitation(documentId = 10L, title = "Elektrik Faturası", excerpt = "480 TL"))
            ),
            ArchiveChatMessage(id = "m3", isUser = false, text = "Başka bir not.")
        )

        val full = formatArchiveConversationAsMarkdown(messages, pinnedIds = setOf("m2"), pinnedOnly = false)
        assertTrue(full.contains("# Arşiv Asistanı Sohbet Özeti"))
        assertTrue(full.contains("**Yanıt:** (Sabitli) Toplam tutar 480 TL."))
        assertTrue(full.contains("Kaynaklar: Elektrik Faturası"))
        assertTrue(full.contains("Başka bir not."))

        val pinned = formatArchiveConversationAsMarkdown(messages, pinnedIds = setOf("m2"), pinnedOnly = true)
        assertTrue(pinned.contains("# Sabitlenmiş Arşiv Yanıtları"))
        assertTrue(pinned.contains("Toplam tutar 480 TL."))
        assertFalse(pinned.contains("Başka bir not."))
    }

    @Test
    fun formatOpenMeetingTasksAsMarkdown_excludesCompletedItems() {
        val records = listOf(
            SavedMeetingRecord(
                id = "r1",
                title = "Haftalık Planlama",
                createdAt = 1_000L,
                result = AiMeetingMinutesResult(
                    title = "Haftalık Planlama",
                    summary = "Özet",
                    attendees = listOf("Ali", "Ayşe"),
                    decisions = emptyList(),
                    actionItems = listOf(
                        MeetingActionItem(task = "Teklif gönder", owner = "Ali", dueDate = "Cuma"),
                        MeetingActionItem(task = "Bütçeyi onayla", owner = "Ayşe")
                    )
                ),
                completedActionIndices = setOf(1)
            )
        )
        val md = formatOpenMeetingTasksAsMarkdown(records)
        assertTrue(md.contains("# Açık Toplantı Görevleri (1)"))
        assertTrue(md.contains("## Haftalık Planlama"))
        assertTrue(md.contains("- [ ] Teklif gönder (@Ali) — Son: Cuma"))
        assertFalse(md.contains("Bütçeyi onayla"))
    }

    @Test
    fun formatDailyControlBriefingAsMarkdown_includesAllNonEmptySections() {
        val md = formatDailyControlBriefingAsMarkdown(
            overdueTitles = listOf("Kira Ödemesi"),
            todayTitles = listOf("Vergi Beyanı"),
            openMeetingTasks = listOf("Raporu paylaş (@Can)"),
            openDocTasks = listOf("Kimlik fotokopisi")
        )
        assertTrue(md.contains("# Günlük Kontrol Özeti"))
        assertTrue(md.contains("## Geciken Hatırlatıcılar (1)"))
        assertTrue(md.contains("- [ ] Kira Ödemesi"))
        assertTrue(md.contains("## Bugün (1)"))
        assertTrue(md.contains("- [ ] Vergi Beyanı"))
        assertTrue(md.contains("## Açık Toplantı Görevleri (1)"))
        assertTrue(md.contains("## Açık Belge Görevleri (1)"))
    }
}
