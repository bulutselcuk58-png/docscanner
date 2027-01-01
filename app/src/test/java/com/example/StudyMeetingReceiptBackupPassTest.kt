package com.example

import com.example.scanner.AiMeetingMinutesResult
import com.example.scanner.MeetingActionItem
import com.example.ui.components.BackupFreshnessLevel
import com.example.ui.components.StudyCardFilterMode
import com.example.ui.components.buildFlashcardDeckOrder
import com.example.ui.components.computeFlashcardSessionSummary
import com.example.ui.components.evaluateBackupFreshnessStatus
import com.example.ui.components.extractDistinctMeetingOwners
import com.example.ui.components.filterMeetingActionIndices
import com.example.ui.components.formatMeetingMinutesAsMarkdown
import com.example.ui.components.rankTopReceiptMerchants
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class StudyMeetingReceiptBackupPassTest {

    @Test
    fun buildFlashcardDeckOrder_respectsFilterAndDeterministicShuffle() {
        val mastery = mapOf(0 to true, 1 to false, 2 to false, 3 to true, 4 to false)

        val orderedAll = buildFlashcardDeckOrder(5, mastery, StudyCardFilterMode.ALL, isShuffled = false, shuffleSeed = 42)
        assertEquals(listOf(0, 1, 2, 3, 4), orderedAll)

        val shuffledA = buildFlashcardDeckOrder(5, mastery, StudyCardFilterMode.ALL, isShuffled = true, shuffleSeed = 42)
        val shuffledB = buildFlashcardDeckOrder(5, mastery, StudyCardFilterMode.ALL, isShuffled = true, shuffleSeed = 42)
        assertEquals(shuffledA, shuffledB)
        assertEquals(setOf(0, 1, 2, 3, 4), shuffledA.toSet())

        val hardOnly = buildFlashcardDeckOrder(5, mastery, StudyCardFilterMode.HARD_ONLY, isShuffled = false, shuffleSeed = 7)
        assertEquals(listOf(1, 2, 4), hardOnly)
    }

    @Test
    fun computeFlashcardSessionSummary_calculatesAccuracyAndCompletion() {
        val partial = computeFlashcardSessionSummary(
            totalCount = 4,
            masteryMap = mapOf(0 to true, 1 to false, 2 to true)
        )
        assertEquals(3, partial.reviewedCount)
        assertEquals(2, partial.knownCount)
        assertEquals(1, partial.hardCount)
        assertEquals(50, partial.masteryPercent)
        assertFalse(partial.isComplete)

        val done = computeFlashcardSessionSummary(
            totalCount = 4,
            masteryMap = mapOf(0 to true, 1 to true, 2 to true, 3 to false)
        )
        assertEquals(4, done.reviewedCount)
        assertEquals(75, done.masteryPercent)
        assertTrue(done.isComplete)
    }

    @Test
    fun meetingOwnerHelpers_deduplicateAndFilterTurkishCaseInsensitive() {
        val items = listOf(
            MeetingActionItem(task = "Sunum hazırla", owner = "İrem Kaya", dueDate = "Pazartesi"),
            MeetingActionItem(task = "Teklif gönder", owner = "irem kaya", dueDate = "Salı"),
            MeetingActionItem(task = "Bütçe onayı", owner = "Ahmet Yılmaz", dueDate = "Çarşamba"),
            MeetingActionItem(task = "Notları paylaş", owner = "", dueDate = "")
        )
        val owners = extractDistinctMeetingOwners(items)
        assertEquals(listOf("İrem Kaya", "Ahmet Yılmaz"), owners)

        val filtered = filterMeetingActionIndices(
            items = items,
            completedIndices = setOf(0),
            statusFilter = 1, // Bekleyen
            selectedOwner = "İREM KAYA"
        )
        assertEquals(listOf(1), filtered)
    }

    @Test
    fun formatMeetingMinutesAsMarkdown_includesChecklistAndMeta() {
        val result = AiMeetingMinutesResult(
            title = "Q1 Planlama",
            summary = "Yol haritası onaylandı.",
            durationHint = "45 dk",
            nextMeetingDate = "12 Ocak",
            attendees = listOf("Ayşe", "Mehmet"),
            decisions = listOf("Mobil sürüme odaklanılacak"),
            actionItems = listOf(
                MeetingActionItem(task = "API dokümanı", owner = "Ayşe", dueDate = "Cuma"),
                MeetingActionItem(task = "Test planı", owner = "Mehmet", dueDate = "")
            )
        )
        val md = formatMeetingMinutesAsMarkdown(result, completedIndices = setOf(0))
        assertTrue(md.contains("# Q1 Planlama"))
        assertTrue(md.contains("_Süre: 45 dk | Sonraki Toplantı: 12 Ocak_"))
        assertTrue(md.contains("**Katılımcılar:** Ayşe, Mehmet"))
        assertTrue(md.contains("## Alınan Kararlar"))
        assertTrue(md.contains("- [x] API dokümanı (@Ayşe • Son: Cuma)"))
        assertTrue(md.contains("- [ ] Test planı (@Mehmet)"))
    }

    @Test
    fun rankTopReceiptMerchants_aggregatesSortsAndComputesAverage() {
        val ranked = rankTopReceiptMerchants(
            entries = listOf(
                "Migros" to 200.0,
                "Migros" to 300.0,
                "Shell" to 1000.0,
                "" to 100.0
            ),
            limit = 5
        )
        assertEquals(3, ranked.size)
        assertEquals("Shell", ranked[0].name)
        assertEquals(1000.0, ranked[0].totalAmount, 0.01)
        assertEquals(63, ranked[0].sharePercent)

        assertEquals("Migros", ranked[1].name)
        assertEquals(2, ranked[1].receiptCount)
        assertEquals(250.0, ranked[1].averageTicket, 0.01)

        assertEquals("Diğer", ranked[2].name)
    }

    @Test
    fun evaluateBackupFreshnessStatus_handlesNeverFreshAgingAndStale() {
        val day = 24L * 60L * 60L * 1000L
        val now = 100L * day

        val never = evaluateBackupFreshnessStatus(0L, 0L, 0L, nowMs = now, reminderThresholdDays = 7)
        assertEquals(BackupFreshnessLevel.NEVER, never.level)
        assertNull(never.ageDays)
        assertEquals("Yok", never.firestoreLabel)

        val fresh = evaluateBackupFreshnessStatus(now - day, 0L, now - 10 * day, nowMs = now, reminderThresholdDays = 7)
        assertEquals(BackupFreshnessLevel.FRESH, fresh.level)
        assertEquals(1, fresh.ageDays)
        assertEquals("Dün", fresh.firestoreLabel)

        val aging = evaluateBackupFreshnessStatus(0L, now - 5 * day, 0L, nowMs = now, reminderThresholdDays = 7)
        assertEquals(BackupFreshnessLevel.AGING, aging.level)

        val stale = evaluateBackupFreshnessStatus(0L, now - 9 * day, 0L, nowMs = now, reminderThresholdDays = 7)
        assertEquals(BackupFreshnessLevel.STALE, stale.level)
        assertEquals(9, stale.ageDays)
    }
}
