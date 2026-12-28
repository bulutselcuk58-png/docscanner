package com.example

import com.example.backup.CloudDocument
import com.example.backup.LocalSyncSnapshot
import com.example.backup.detectCloudSyncConflicts
import com.example.scanner.AiMeetingMinutesResult
import com.example.scanner.MeetingActionItem
import com.example.scanner.MeetingSpeakerSegment
import com.example.ui.components.addMeetingDecision
import com.example.ui.components.remapCompletedIndicesAfterRemoval
import com.example.ui.components.removeMeetingDecision
import com.example.ui.components.renameMeetingSpeaker
import com.example.ui.components.updateMeetingDecision
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ProductivityEnhancementsTest {

    @Test
    fun renameMeetingSpeaker_updatesTranscriptAndDeduplicatesAttendees() {
        val initial = AiMeetingMinutesResult(
            title = "Q1 Değerlendirme",
            summary = "Özet",
            attendees = listOf("Konuşmacı 1", "Ayşe", "Mehmet"),
            decisions = listOf("Karar 1"),
            actionItems = emptyList(),
            speakerTranscript = listOf(
                MeetingSpeakerSegment("Konuşmacı 1", "00:10", "Merhaba"),
                MeetingSpeakerSegment("Mehmet", "00:25", "Başlayalım"),
                MeetingSpeakerSegment("Konuşmacı 1", "01:02", "Hedefler net")
            )
        )

        val updated = renameMeetingSpeaker(initial, "Konuşmacı 1", "Ayşe")

        assertEquals(
            listOf("Ayşe", "Mehmet", "Ayşe"),
            updated.speakerTranscript.map { it.speaker }
        )
        assertEquals(listOf("Ayşe", "Mehmet"), updated.attendees)
    }

    @Test
    fun meetingDecisionHelpers_addEditAndRemoveCleanly() {
        val base = AiMeetingMinutesResult(
            title = "Planlama",
            summary = "",
            attendees = emptyList(),
            decisions = listOf("İlk karar"),
            actionItems = listOf(MeetingActionItem("Görev A", "Ali", "Cuma"))
        )

        val added = addMeetingDecision(base, "  İkinci karar  ")
        assertEquals(listOf("İlk karar", "İkinci karar"), added.decisions)

        val edited = updateMeetingDecision(added, 0, "Güncellenen karar")
        assertEquals(listOf("Güncellenen karar", "İkinci karar"), edited.decisions)

        val removed = removeMeetingDecision(edited, 0)
        assertEquals(listOf("İkinci karar"), removed.decisions)
    }

    @Test
    fun remapCompletedIndicesAfterRemoval_shiftsHigherIndicesDown() {
        val completed = setOf(0, 2, 4)
        val remapped = remapCompletedIndicesAfterRemoval(completed, removedIndex = 2)
        assertEquals(setOf(0, 3), remapped)
    }

    @Test
    fun detectCloudSyncConflicts_reportsDifferencesAndIgnoresSyncedOrDeletedDocs() {
        val cloudSame = CloudDocument(
            id = "c_same",
            title = "Fatura 1",
            pageCount = 2,
            tags = listOf("fatura", "2026"),
            extractedText = "Toplam 100 TL",
            clientCreatedAt = 1000L,
            clientUpdatedAt = 5000L
        )
        val cloudDiff = CloudDocument(
            id = "c_diff",
            title = "Sözleşme v1",
            pageCount = 3,
            tags = listOf("hukuk"),
            extractedText = "Madde 1 eski",
            clientCreatedAt = 2000L,
            clientUpdatedAt = 6000L
        )
        val cloudDeleted = CloudDocument(
            id = "c_del",
            title = "Silinmiş",
            pageCount = 1,
            deletedAt = 9000L,
            clientCreatedAt = 3000L,
            clientUpdatedAt = 7000L
        )

        val localSame = LocalSyncSnapshot(
            localId = 10L,
            title = "Fatura 1",
            pageCount = 2,
            tags = listOf("2026", "Fatura"),
            extractedText = "Toplam 100 TL",
            createdAt = 1000L,
            updatedAt = 5500L, // within 2s tolerance
            isLocked = false
        )
        val localDiff = LocalSyncSnapshot(
            localId = 20L,
            title = "Sözleşme v2",
            pageCount = 4,
            tags = listOf("hukuk", "imzalı"),
            extractedText = "Madde 1 güncel",
            createdAt = 2000L,
            updatedAt = 12000L,
            isLocked = false
        )
        val localDeleted = LocalSyncSnapshot(
            localId = 30L,
            title = "Silinmiş",
            pageCount = 5,
            tags = emptyList(),
            extractedText = "x",
            createdAt = 3000L,
            updatedAt = 9999L,
            isLocked = false
        )

        val conflicts = detectCloudSyncConflicts(
            cloudDocs = listOf(cloudSame, cloudDiff, cloudDeleted),
            localSnapshots = listOf(localSame, localDiff, localDeleted),
            localToCloudIdMap = mapOf(10L to "c_same", 20L to "c_diff", 30L to "c_del")
        )

        assertEquals(setOf("c_diff"), conflicts.keys)
        val reasons = conflicts.getValue("c_diff").reasons
        assertTrue(reasons.any { it.contains("Başlık") })
        assertTrue(reasons.any { it.contains("Sayfa sayısı") })
        assertTrue(reasons.any { it.contains("Etiketler") })
        assertTrue(reasons.any { it.contains("OCR") })
    }

    @Test
    fun movePendingPage_reordersAndTracksActiveIndex() {
        val p1 = com.example.scanner.PendingScanPage(id = "1", originalPath = "/a.jpg")
        val p2 = com.example.scanner.PendingScanPage(id = "2", originalPath = "/b.jpg")
        val p3 = com.example.scanner.PendingScanPage(id = "3", originalPath = "/c.jpg")

        val (afterMoveActive, activeAfter1) = com.example.ui.components.movePendingPage(
            pages = listOf(p1, p2, p3),
            activeIndex = 0,
            fromIndex = 0,
            toIndex = 2
        )
        assertEquals(listOf("2", "3", "1"), afterMoveActive.map { it.id })
        assertEquals(2, activeAfter1)

        val (afterMoveOther, activeAfter2) = com.example.ui.components.movePendingPage(
            pages = listOf(p1, p2, p3),
            activeIndex = 1,
            fromIndex = 2,
            toIndex = 0
        )
        assertEquals(listOf("3", "1", "2"), afterMoveOther.map { it.id })
        assertEquals(2, activeAfter2)
    }

    @Test
    fun removePendingPage_clampsActiveIndexAndHandlesLastPage() {
        val p1 = com.example.scanner.PendingScanPage(id = "1", originalPath = "/a.jpg")
        val p2 = com.example.scanner.PendingScanPage(id = "2", originalPath = "/b.jpg")
        val p3 = com.example.scanner.PendingScanPage(id = "3", originalPath = "/c.jpg")

        val (afterRemoveBefore, idx1) = com.example.ui.components.removePendingPage(
            pages = listOf(p1, p2, p3),
            activeIndex = 2,
            removeIndex = 0
        )
        assertEquals(listOf("2", "3"), afterRemoveBefore.map { it.id })
        assertEquals(1, idx1)

        val (afterRemoveActiveLast, idx2) = com.example.ui.components.removePendingPage(
            pages = listOf(p1, p2),
            activeIndex = 1,
            removeIndex = 1
        )
        assertEquals(listOf("1"), afterRemoveActiveLast.map { it.id })
        assertEquals(0, idx2)

        val (empty, idx3) = com.example.ui.components.removePendingPage(
            pages = listOf(p1),
            activeIndex = 0,
            removeIndex = 0
        )
        assertTrue(empty.isEmpty())
        assertEquals(0, idx3)
    }

    @Test
    fun applyEnhanceSettingsToAllPages_appliesFilterBrightnessContrastAndShadow() {
        val pages = listOf(
            com.example.scanner.PendingScanPage(id = "1", originalPath = "/1.jpg", filter = com.example.scanner.ScanFilter.ORIGINAL),
            com.example.scanner.PendingScanPage(id = "2", originalPath = "/2.jpg", filter = com.example.scanner.ScanFilter.GRAY)
        )
        val updated = com.example.ui.components.applyEnhanceSettingsToAllPages(
            pages = pages,
            filter = com.example.scanner.ScanFilter.BW,
            brightness = 0.9f, // clamped to 0.4f
            contrast = 1.25f,
            shadowCleanEnabled = true
        )
        assertEquals(2, updated.size)
        updated.forEach { p ->
            assertEquals(com.example.scanner.ScanFilter.BW, p.filter)
            assertEquals(0.4f, p.brightness, 0.001f)
            assertEquals(1.25f, p.contrast, 0.001f)
            assertTrue(p.shadowCleanEnabled)
        }
    }

    @Test
    fun scanTempAndOrphanFiles_protectsReferencedAndFreshScanFiles() {
        val root = java.nio.file.Files.createTempDirectory("hygiene_test").toFile()
        try {
            val exportDir = java.io.File(root, "exports").apply { mkdirs() }
            val tempDir = java.io.File(root, "temp").apply { mkdirs() }
            val scansDir = java.io.File(root, "scans").apply { mkdirs() }

            val exportFile = java.io.File(exportDir, "out.pdf").apply { writeBytes(ByteArray(120)) }
            val tempFile = java.io.File(tempDir, "draft.jpg").apply { writeBytes(ByteArray(80)) }
            val referencedScan = java.io.File(scansDir, "keep.jpg").apply {
                writeBytes(ByteArray(200))
                setLastModified(0L)
            }
            val freshOrphan = java.io.File(scansDir, "fresh.jpg").apply {
                writeBytes(ByteArray(150))
            }
            val oldOrphan = java.io.File(scansDir, "old_orphan.jpg").apply {
                writeBytes(ByteArray(300))
                setLastModified(1_000L)
            }

            val (summary, candidates) = com.example.scanner.StorageHygieneHelper.scanTempAndOrphanFiles(
                exportDir = exportDir,
                tempDir = tempDir,
                scansDir = scansDir,
                referencedPaths = setOf(referencedScan.absolutePath),
                nowMs = 10_000_000L,
                minOrphanAgeMs = 3_600_000L
            )

            assertEquals(1, summary.exportFileCount)
            assertEquals(120L, summary.exportBytes)
            assertEquals(1, summary.tempFileCount)
            assertEquals(80L, summary.tempBytes)
            assertEquals(1, summary.orphanFileCount)
            assertEquals(300L, summary.orphanBytes)
            assertEquals(500L, summary.totalBytes)
            assertEquals(
                setOf(exportFile.canonicalPath, tempFile.canonicalPath, oldOrphan.canonicalPath),
                candidates.map { it.canonicalPath }.toSet()
            )
            assertTrue(candidates.none { it.canonicalPath == referencedScan.canonicalPath })
            assertTrue(candidates.none { it.canonicalPath == freshOrphan.canonicalPath })
        } finally {
            root.deleteRecursively()
        }
    }

    @Test
    fun shouldShowStaleBackupReminder_handlesEmptyRecentStaleAndSnooze() {
        val dayMs = 24L * 60L * 60L * 1000L
        val now = 30L * dayMs

        // Empty archive -> never show
        org.junit.Assert.assertFalse(
            com.example.ui.components.shouldShowStaleBackupReminder(
                docCount = 0,
                lastBackupAtMs = 0L,
                dismissedAtMs = 0L,
                nowMs = now
            )
        )

        // Never backed up with documents -> show
        assertTrue(
            com.example.ui.components.shouldShowStaleBackupReminder(
                docCount = 5,
                lastBackupAtMs = 0L,
                dismissedAtMs = 0L,
                nowMs = now
            )
        )

        // Backed up 2 days ago -> hide
        org.junit.Assert.assertFalse(
            com.example.ui.components.shouldShowStaleBackupReminder(
                docCount = 5,
                lastBackupAtMs = now - 2L * dayMs,
                dismissedAtMs = 0L,
                nowMs = now
            )
        )

        // Backed up 9 days ago -> show
        assertTrue(
            com.example.ui.components.shouldShowStaleBackupReminder(
                docCount = 5,
                lastBackupAtMs = now - 9L * dayMs,
                dismissedAtMs = 0L,
                nowMs = now
            )
        )

        // Stale, but snoozed 1 day ago (3-day snooze) -> hide
        org.junit.Assert.assertFalse(
            com.example.ui.components.shouldShowStaleBackupReminder(
                docCount = 5,
                lastBackupAtMs = now - 10L * dayMs,
                dismissedAtMs = now - 1L * dayMs,
                nowMs = now
            )
        )

        // Stale, and snooze expired 4 days ago -> show again
        assertTrue(
            com.example.ui.components.shouldShowStaleBackupReminder(
                docCount = 5,
                lastBackupAtMs = now - 10L * dayMs,
                dismissedAtMs = now - 4L * dayMs,
                nowMs = now
            )
        )
    }

    @Test
    fun formatStaleBackupSubtitle_formatsNeverAndDaysAgo() {
        val dayMs = 24L * 60L * 60L * 1000L
        val now = 20L * dayMs

        assertTrue(
            com.example.ui.components.formatStaleBackupSubtitle(0L, now)
                .contains("Henüz yedek alınmadı")
        )
        assertTrue(
            com.example.ui.components.formatStaleBackupSubtitle(now - 8L * dayMs, now)
                .contains("8 gün önce")
        )
    }

    @Test
    fun filterDocumentsMissingOcr_selectsOnlyBlankOcrWithPages() {
        val page = com.example.data.PageEntity(
            id = 1L,
            documentId = 1L,
            pageIndex = 0,
            originalPath = "/a.jpg",
            processedPath = "/a_p.jpg"
        )
        val missingDoc = com.example.data.DocumentWithPages(
            document = com.example.data.DocumentEntity(id = 1L, title = "Eksik OCR", extractedText = "  "),
            pages = listOf(page)
        )
        val readyDoc = com.example.data.DocumentWithPages(
            document = com.example.data.DocumentEntity(id = 2L, title = "Hazır", extractedText = "Fatura metni"),
            pages = listOf(page.copy(id = 2L, documentId = 2L))
        )
        val emptyDoc = com.example.data.DocumentWithPages(
            document = com.example.data.DocumentEntity(id = 3L, title = "Sayfasız", extractedText = ""),
            pages = emptyList()
        )

        val result = com.example.ui.components.filterDocumentsMissingOcr(
            listOf(missingDoc, readyDoc, emptyDoc)
        )
        assertEquals(listOf(1L), result.map { it.document.id })
    }

    @Test
    fun normalizeTurkishSearch_foldsTurkishCaseAndDiacritics() {
        assertEquals(
            "is sozlesmesi fatura ucreti",
            com.example.ui.components.normalizeTurkishSearch("İŞ Sözleşmesi FATURA Ücreti")
        )
        assertEquals(
            "guncel cizelge odeme",
            com.example.ui.components.normalizeTurkishSearch("Güncel Çizelge Ödeme")
        )
    }

    @Test
    fun extractOcrSnippetWindow_highlightsMultipleTurkishMatchesAndCountsAll() {
        val text = "Bu İŞ sözleşmesi kapsamında iş başlangıç tarihi ve uzaktan iş modeli detayları yer alır."
        val match = com.example.ui.components.extractOcrSnippetWindow(
            extractedText = text,
            query = "is",
            charsBefore = 20,
            charsAfter = 45
        )
        assertTrue(match != null)
        requireNotNull(match)
        assertEquals(3, match.totalMatchCount)
        assertTrue(match.highlightRanges.size >= 2)
        // Every highlighted slice folds to "is"
        match.highlightRanges.forEach { range ->
            val slice = match.text.substring(range.first, range.last + 1)
            assertEquals("is", com.example.ui.components.normalizeTurkishSearch(slice))
        }
    }

    @Test
    fun computeTrashDaysRemaining_andLabel_handleFreshUrgentAndExpired() {
        val dayMs = 24L * 60L * 60L * 1000L
        val now = 60L * dayMs

        val fresh = com.example.ui.screens.computeTrashDaysRemaining(now, now)
        assertEquals(30, fresh)
        assertEquals("30 gün kaldı", com.example.ui.screens.formatTrashRemainingLabel(fresh))

        val urgent = com.example.ui.screens.computeTrashDaysRemaining(now - 29L * dayMs - 3_600_000L, now)
        assertEquals(1, urgent)
        assertTrue(com.example.ui.screens.formatTrashRemainingLabel(urgent).contains("Son gün"))

        val overdue = com.example.ui.screens.computeTrashDaysRemaining(now - 40L * dayMs, now)
        assertEquals(1, overdue)
    }

    @Test
    fun findTurkishMatchRanges_findsAllTurkishMatchesCaseAndAccentInsensitive() {
        val src = "İŞ sözleşmesi ve iş planı kapsamında IŞIKLI fatura ile fatura özeti."
        val isRanges = com.example.ui.components.findTurkishMatchRanges(src, "is")
        assertEquals(3, isRanges.size) // İŞ, iş, IŞ

        val faturaRanges = com.example.ui.components.findTurkishMatchRanges(src, "FATURA")
        assertEquals(2, faturaRanges.size)

        val empty = com.example.ui.components.findTurkishMatchRanges(src, "   ")
        assertTrue(empty.isEmpty())
    }

    @Test
    fun backupReminderInterval_zeroDisablesBannerAndFormatsLabels() {
        val dayMs = 24L * 60L * 60L * 1000L
        val now = 30L * dayMs

        org.junit.Assert.assertFalse(
            com.example.ui.components.shouldShowStaleBackupReminder(
                docCount = 10,
                lastBackupAtMs = 0L,
                dismissedAtMs = 0L,
                nowMs = now,
                staleThresholdDays = 0
            )
        )
        assertTrue(
            com.example.ui.components.shouldShowStaleBackupReminder(
                docCount = 10,
                lastBackupAtMs = now - 4L * dayMs,
                dismissedAtMs = 0L,
                nowMs = now,
                staleThresholdDays = 3
            )
        )
        assertEquals("Kapalı", com.example.ui.components.formatBackupReminderIntervalLabel(0))
        assertEquals("14 gün", com.example.ui.components.formatBackupReminderIntervalLabel(14))
    }

    @Test
    fun matchesDocumentTurkishQuery_handlesTurkishDiacriticsAndOcrOnlyMode() {
        assertTrue(
            com.example.ui.components.matchesDocumentTurkishQuery(
                title = "İŞ Sözleşmesi",
                extractedText = "Aylık ödeme planı",
                tags = "hukuk,şirket",
                merchant = "Çiçek A.Ş.",
                query = "is sozlesmesi",
                ocrOnly = false
            )
        )
        assertTrue(
            com.example.ui.components.matchesDocumentTurkishQuery(
                title = "Fatura",
                extractedText = "Genel toplam",
                tags = "Özel,Gider",
                merchant = "Üsküdar",
                query = "uskudar",
                ocrOnly = false
            )
        )
        // ocrOnly = true ignores title, tags, and merchant
        org.junit.Assert.assertFalse(
            com.example.ui.components.matchesDocumentTurkishQuery(
                title = "İŞ Sözleşmesi",
                extractedText = "Aylık ödeme planı",
                tags = "şirket",
                merchant = "Çiçek A.Ş.",
                query = "sozlesme",
                ocrOnly = true
            )
        )
        assertTrue(
            com.example.ui.components.matchesDocumentTurkishQuery(
                title = "Fatura",
                extractedText = "ĞÜİŞÖÇ toplam tutarı",
                tags = "",
                merchant = "",
                query = "guisoc",
                ocrOnly = true
            )
        )
    }

    @Test
    fun computeTrashDaysRemaining_respectsCustomRetentionDaysAndClampsBounds() {
        val dayMs = 24L * 60L * 60L * 1000L
        val now = 100L * dayMs

        assertEquals(7, com.example.ui.screens.computeTrashDaysRemaining(now, now, retentionDays = 7))
        assertEquals(
            4,
            com.example.ui.screens.computeTrashDaysRemaining(now - 3L * dayMs, now, retentionDays = 7)
        )
        assertEquals(14, com.example.ui.screens.computeTrashDaysRemaining(now, now, retentionDays = 14))
        assertEquals(60, com.example.ui.screens.computeTrashDaysRemaining(now, now, retentionDays = 60))
        assertEquals(
            1,
            com.example.ui.screens.computeTrashDaysRemaining(now - 10L * dayMs, now, retentionDays = 7)
        )
    }

    @Test
    fun formatPdfExportFilename_formatsAllTemplatesAndSanitizesTurkishCharacters() {
        val ts = 1_767_225_600_000L // 2026-01-01 UTC
        val expectedDate = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US)
            .format(java.util.Date(ts))
        val title = "İş Sözleşmesi: #1/2026!"
        val category = com.example.scanner.DocumentCategory.CONTRACT

        assertEquals(
            "İş_Sözleşmesi_12026",
            com.example.scanner.formatPdfExportFilename(
                title = title,
                category = category,
                template = com.example.scanner.PdfFilenameTemplate.TITLE_ONLY,
                timestampMs = ts
            )
        )
        assertEquals(
            "İş_Sözleşmesi_12026_$expectedDate",
            com.example.scanner.formatPdfExportFilename(
                title = title,
                category = category,
                template = com.example.scanner.PdfFilenameTemplate.TITLE_DATE,
                timestampMs = ts
            )
        )
        assertEquals(
            "Sözleşme_İş_Sözleşmesi_12026",
            com.example.scanner.formatPdfExportFilename(
                title = title,
                category = category,
                template = com.example.scanner.PdfFilenameTemplate.CATEGORY_TITLE,
                timestampMs = ts
            )
        )
        assertEquals(
            "${expectedDate}_İş_Sözleşmesi_12026",
            com.example.scanner.formatPdfExportFilename(
                title = title,
                category = category,
                template = com.example.scanner.PdfFilenameTemplate.DATE_SCAN,
                timestampMs = ts
            )
        )
    }

    @Test
    fun computeMonthlyBudgetAlert_evaluatesDisabledUnderThresholdWarningAndExceeded() {
        org.junit.Assert.assertNull(
            com.example.scanner.computeMonthlyBudgetAlert(monthlySpend = 500.0, budgetLimit = 0.0)
        )
        org.junit.Assert.assertNull(
            com.example.scanner.computeMonthlyBudgetAlert(monthlySpend = 799.0, budgetLimit = 1000.0)
        )

        val warning = com.example.scanner.computeMonthlyBudgetAlert(monthlySpend = 850.0, budgetLimit = 1000.0)
        requireNotNull(warning)
        assertEquals(85, warning.percentUsed)
        org.junit.Assert.assertFalse(warning.isExceeded)

        val exceeded = com.example.scanner.computeMonthlyBudgetAlert(monthlySpend = 1200.0, budgetLimit = 1000.0)
        requireNotNull(exceeded)
        assertEquals(120, exceeded.percentUsed)
        assertTrue(exceeded.isExceeded)
    }

    @Test
    fun findDuplicateDocumentGroupsInMemory_detectsTitleOcrReceiptAndIgnoresTrashed() {
        val sameTitleA = com.example.data.DocumentWithPages(
            document = com.example.data.DocumentEntity(id = 1L, title = "Kira Sözleşmesi", updatedAt = 1000L),
            pages = emptyList()
        )
        val sameTitleB = com.example.data.DocumentWithPages(
            document = com.example.data.DocumentEntity(id = 2L, title = "Kira Sözleşmesi (2)", updatedAt = 3000L),
            pages = emptyList()
        )
        val trashedDup = com.example.data.DocumentWithPages(
            document = com.example.data.DocumentEntity(id = 3L, title = "Kira Sözleşmesi kopya", updatedAt = 5000L, deletedAt = 4000L),
            pages = emptyList()
        )
        val sharedTokens = "fatura odeme banka hesap bilgileri musteri numarasi tarih aciklama tutar kdv"
        val ocrA = com.example.data.DocumentWithPages(
            document = com.example.data.DocumentEntity(id = 4L, title = "Tarama 101", extractedText = sharedTokens, updatedAt = 1000L),
            pages = emptyList()
        )
        val ocrB = com.example.data.DocumentWithPages(
            document = com.example.data.DocumentEntity(id = 5L, title = "Belge XYZ", extractedText = sharedTokens, updatedAt = 2000L),
            pages = emptyList()
        )
        val receiptA = com.example.data.DocumentWithPages(
            document = com.example.data.DocumentEntity(id = 6L, title = "Fiş A", receiptMerchant = "Migros", receiptTotal = "425.50", updatedAt = 1000L),
            pages = emptyList()
        )
        val receiptB = com.example.data.DocumentWithPages(
            document = com.example.data.DocumentEntity(id = 7L, title = "Market Alışverişi", receiptMerchant = "migros", receiptTotal = "425.50", updatedAt = 2500L),
            pages = emptyList()
        )

        val groups = com.example.scanner.StorageHygieneHelper.findDuplicateDocumentGroupsInMemory(
            listOf(sameTitleA, sameTitleB, trashedDup, ocrA, ocrB, receiptA, receiptB)
        )

        assertEquals(3, groups.size)
        val titleGroup = groups.first { group -> group.documents.any { it.docWithPages.document.id == 1L } }
        assertEquals(listOf(2L, 1L), titleGroup.documents.map { it.docWithPages.document.id })
        assertTrue(groups.flatMap { it.documents }.none { it.docWithPages.document.id == 3L })
    }

    @Test
    fun readerVisualComfortMode_cyclesThroughAllFiveModesAndResolvesKeys() {
        val start = com.example.ui.components.ReaderVisualComfortMode.ORIGINAL
        val visited = listOf(
            start,
            start.next(),
            start.next().next(),
            start.next().next().next(),
            start.next().next().next().next(),
            start.next().next().next().next().next()
        )
        assertEquals(
            listOf(
                com.example.ui.components.ReaderVisualComfortMode.ORIGINAL,
                com.example.ui.components.ReaderVisualComfortMode.WARM_PAPER,
                com.example.ui.components.ReaderVisualComfortMode.MINT_PAPER,
                com.example.ui.components.ReaderVisualComfortMode.NIGHT_PAPER,
                com.example.ui.components.ReaderVisualComfortMode.CRISP_CONTRAST,
                com.example.ui.components.ReaderVisualComfortMode.ORIGINAL
            ),
            visited
        )
        assertEquals(
            com.example.ui.components.ReaderVisualComfortMode.NIGHT_PAPER,
            com.example.ui.components.ReaderVisualComfortMode.fromKey("NIGHT_PAPER")
        )
        assertEquals(
            com.example.ui.components.ReaderVisualComfortMode.ORIGINAL,
            com.example.ui.components.ReaderVisualComfortMode.fromKey("UNKNOWN_MODE")
        )
    }

    @Test
    fun savedPdfExportProfile_roundtripSerializationAndOptionsMapping() {
        val profile = com.example.scanner.SavedPdfExportProfile(
            id = "prof_1",
            name = "Vergi Arşivi (Önemli)",
            compression = com.example.scanner.PdfCompressionPreset.HIGH,
            watermarkEnabled = true,
            watermarkText = "GİZLİ | KOPYA"
        )
        val encoded = com.example.scanner.encodeSavedPdfProfiles(listOf(profile))
        val decoded = com.example.scanner.decodeSavedPdfProfiles(encoded)
        assertEquals(1, decoded.size)
        val p2 = decoded.first()
        assertEquals("prof_1", p2.id)
        assertEquals("Vergi Arşivi (Önemli)", p2.name)
        assertEquals(com.example.scanner.PdfCompressionPreset.HIGH, p2.compression)
        assertTrue(p2.watermarkEnabled)
        assertEquals("GİZLİ | KOPYA", p2.watermarkText)

        val opts = p2.toPdfExportOptions()
        assertEquals(com.example.scanner.PdfCompressionPreset.HIGH, opts.compression)
        assertEquals("GİZLİ | KOPYA", opts.watermarkText)
    }

    @Test
    fun smartCollectionsAndFolderSorting_verifyFiltersAndPins() {
        val docBlankOcr = com.example.data.DocumentWithPages(
            document = com.example.data.DocumentEntity(id = 10L, title = "Boş OCR", extractedText = "", updatedAt = System.currentTimeMillis()),
            pages = listOf(com.example.data.PageEntity(id = 1L, documentId = 10L, pageIndex = 0, originalPath = "a", processedPath = "a"))
        )
        val matchesOcr = com.example.scanner.matchesSmartCollection(
            docWithPages = docBlankOcr,
            collection = com.example.scanner.FilesSmartCollection.MISSING_OCR,
            workflowStatus = com.example.scanner.DocumentWorkflowStatus.NONE,
            nowMs = System.currentTimeMillis()
        )
        assertTrue(matchesOcr)

        val f1 = com.example.data.FolderEntity(id = 1L, name = "Normal Klasör")
        val f2 = com.example.data.FolderEntity(id = 2L, name = "Sabitli Klasör")
        val sorted = com.example.scanner.sortFoldersWithPins(listOf(f1, f2), setOf(2L))
        assertEquals(2L, sorted.first().id)
        assertEquals(1L, sorted.last().id)
    }

    @Test
    fun crashGuard_buildReportAndFormattedSummary_captureTurkishFieldsAndTruncate() {
        val longMessage = "A".repeat(700)
        val report = com.example.core.CrashGuard.buildReport(
            source = "Sekme: Dosyalar",
            throwable = IllegalStateException(longMessage),
            timestampMs = 1_767_225_600_000L
        )
        assertEquals("Sekme: Dosyalar", report.source)
        assertEquals("IllegalStateException", report.exceptionClass)
        assertEquals(500, report.message.length)
        assertTrue(report.stackTrace.contains("IllegalStateException"))

        val summary = report.formattedSummary()
        assertTrue(summary.contains("Tarih:"))
        assertTrue(summary.contains("Kaynak: Sekme: Dosyalar"))
        assertTrue(summary.contains("Hata: IllegalStateException"))
        assertTrue(summary.contains("Mesaj:"))
    }

    @Test
    fun crashGuard_routeLabelsAndScanRouteDetection_workAccurately() {
        assertTrue(com.example.core.CrashGuard.isScanRoute("camera"))
        assertTrue(com.example.core.CrashGuard.isScanRoute("crop"))
        assertTrue(com.example.core.CrashGuard.isScanRoute("enhance"))
        org.junit.Assert.assertFalse(com.example.core.CrashGuard.isScanRoute("main"))
        org.junit.Assert.assertFalse(com.example.core.CrashGuard.isScanRoute("detail/42"))
        org.junit.Assert.assertFalse(com.example.core.CrashGuard.isScanRoute("backup"))

        assertEquals("Ana Menü", com.example.core.CrashGuard.resolveScreenLabelForRoute("main"))
        assertEquals("Belge Detayı", com.example.core.CrashGuard.resolveScreenLabelForRoute("detail/{docId}"))
        assertEquals("Bulut Arşivi", com.example.core.CrashGuard.resolveScreenLabelForRoute("cloud_archive"))
        assertEquals("Toplantı Tutanağı", com.example.core.CrashGuard.resolveScreenLabelForRoute("meeting_minutes"))
        assertEquals("Kamera Tarayıcı", com.example.core.CrashGuard.resolveScreenLabelForRoute("camera"))
        assertEquals("Ekran: custom_page", com.example.core.CrashGuard.resolveScreenLabelForRoute("custom_page"))
    }

    @Test
    fun errorLoopGuard_allowsTransientErrorsAndEscalatesOnBurstOrVmError() {
        val guard = com.example.core.ErrorLoopGuard(maxErrorsInWindow = 3, windowMs = 2_000L)
        val err = IllegalStateException("geçici hata")

        org.junit.Assert.assertFalse(guard.recordAndCheckEscalation(err, nowMs = 1_000L))
        org.junit.Assert.assertFalse(guard.recordAndCheckEscalation(err, nowMs = 1_200L))
        org.junit.Assert.assertFalse(guard.recordAndCheckEscalation(err, nowMs = 1_500L))
        // 4th error inside 2s window -> escalate to prevent infinite crash loop
        assertTrue(guard.recordAndCheckEscalation(err, nowMs = 1_800L))

        // After resetting or waiting past window -> recovers again
        guard.reset()
        org.junit.Assert.assertFalse(guard.recordAndCheckEscalation(err, nowMs = 2_000L))

        // VirtualMachineError / OutOfMemoryError always escalate immediately
        assertTrue(guard.recordAndCheckEscalation(OutOfMemoryError("oom"), nowMs = 5_000L))
    }

    @Test
    fun crashHistory_roundtripEncodesSpecialCharactersAndRespectsMaxEntries() {
        val reports = (1..12).map { idx ->
            com.example.core.CrashReport(
                timestampMs = 1_767_225_600_000L + idx * 1000L,
                source = "Menü: Dosyalar\t#$idx",
                exceptionClass = "IllegalStateException",
                message = "Satır 1\nŞifre & Türkçe #$idx",
                stackTrace = "at com.example.Test(Test.kt:$idx)"
            )
        }
        val encoded = com.example.core.encodeCrashHistory(reports)
        val decoded = com.example.core.decodeCrashHistory(encoded)
        assertEquals(com.example.core.CrashGuard.MAX_HISTORY_ENTRIES, decoded.size)
        assertEquals("Menü: Dosyalar\t#1", decoded.first().source)
        assertEquals("Satır 1\nŞifre & Türkçe #1", decoded.first().message)

        val text = com.example.core.formattedHistoryReport(decoded.take(2))
        assertTrue(text.contains("docscanner Hata Günlüğü (2 kayıt)"))
        assertTrue(text.contains("#1"))
        assertTrue(text.contains("#2"))
    }

    @Test
    fun filterQuickCommands_matchesTurkishDiacriticsAndRanksExactFirst() {
        val items = listOf(
            com.example.ui.components.QuickCommandItem(
                id = "tool_settings",
                title = "Ayarlar ve Teşhis",
                subtitle = "Hata günlüğü ve sistem kontrolü",
                keywords = "ayar hata saglik",
                type = com.example.ui.components.QuickCommandType.ACTION
            ),
            com.example.ui.components.QuickCommandItem(
                id = "doc_1",
                title = "İş Sözleşmesi",
                subtitle = "3 sayfa",
                keywords = "sozlesme hukuk",
                type = com.example.ui.components.QuickCommandType.DOCUMENT
            )
        )
        val res = com.example.ui.components.filterQuickCommands(items, "is sozlesmesi")
        assertEquals(listOf("doc_1"), res.map { it.id })

        val resHealth = com.example.ui.components.filterQuickCommands(items, "teshis")
        assertEquals(listOf("tool_settings"), resHealth.map { it.id })
    }

    @Test
    fun summarizeHealthChecks_reportsOkWarningsAndErrors() {
        val allOk = listOf(
            com.example.core.HealthCheckItem("1", "DB", "OK", com.example.core.HealthCheckStatus.OK),
            com.example.core.HealthCheckItem("2", "Prefs", "OK", com.example.core.HealthCheckStatus.OK)
        )
        assertTrue(com.example.core.summarizeHealthChecks(allOk).contains("2/2"))

        val withWarn = allOk + com.example.core.HealthCheckItem("3", "İzin", "Yok", com.example.core.HealthCheckStatus.WARNING)
        assertTrue(com.example.core.summarizeHealthChecks(withWarn).contains("1 uyarı"))

        val withErr = withWarn + com.example.core.HealthCheckItem("4", "Alan", "Dolu", com.example.core.HealthCheckStatus.ERROR)
        assertTrue(com.example.core.summarizeHealthChecks(withErr).contains("1 sorun"))
    }

    @Test
    fun settingsBackupCodec_roundtripPreservesProfilesAndExcludesSecrets() {
        val profile = com.example.scanner.SavedPdfExportProfile(
            id = "tax_2026",
            name = "Vergi & Muhasebe \"A4\"",
            pageSize = com.example.scanner.PdfPageSize.A4,
            compression = com.example.scanner.PdfCompressionPreset.HIGH,
            watermarkEnabled = true,
            watermarkText = "GİZLİ\nKOPYA",
            batesEnabled = true,
            batesPrefix = "VRG-"
        )
        val settings = com.example.data.AppSettings(
            themeMode = com.example.scanner.ThemeMode.DARK,
            externalShareMode = com.example.scanner.ExternalShareMode.DIRECT_SAVE,
            trashRetentionDays = 14,
            backupReminderDays = 3,
            namingPrefix = "Evrak",
            monthlyReceiptBudgetLimit = 12500.5,
            pinnedFolderIds = setOf(2L, 7L),
            folderColorMap = mapOf(2L to 0xFF0F766EL, 7L to 0xFF7C3AEDL),
            savedPdfProfiles = listOf(profile),
            pinHash = "SUPER_SECRET_HASH",
            pinSalt = "SUPER_SECRET_SALT",
            driveAccountEmail = "secret@example.com",
            driveAccountName = "Gizli Kullanici"
        )

        val payload = com.example.data.SettingsBackupPayload.fromAppSettings(settings, exportedAtMs = 1_767_225_600_000L)
        val json = com.example.data.encodeSettingsBackup(payload)

        // Ensure sensitive credentials are never emitted into exported JSON
        org.junit.Assert.assertFalse(json.contains("SUPER_SECRET_HASH"))
        org.junit.Assert.assertFalse(json.contains("SUPER_SECRET_SALT"))
        org.junit.Assert.assertFalse(json.contains("secret@example.com"))
        org.junit.Assert.assertFalse(json.contains("pinHash"))
        org.junit.Assert.assertFalse(json.contains("pinSalt"))

        val decoded = com.example.data.decodeSettingsBackup(json).getOrThrow()
        assertEquals(com.example.scanner.ThemeMode.DARK, decoded.themeMode)
        assertEquals(com.example.scanner.ExternalShareMode.DIRECT_SAVE, decoded.externalShareMode)
        assertEquals(14, decoded.trashRetentionDays)
        assertEquals(3, decoded.backupReminderDays)
        assertEquals("Evrak", decoded.namingPrefix)
        assertEquals(12500.5, decoded.monthlyReceiptBudgetLimit, 0.001)
        assertEquals(setOf(2L, 7L), decoded.pinnedFolderIds)
        assertEquals(mapOf(2L to 0xFF0F766EL, 7L to 0xFF7C3AEDL), decoded.folderColorMap)
        assertEquals(1, decoded.savedPdfProfiles.size)
        assertEquals("Vergi & Muhasebe \"A4\"", decoded.savedPdfProfiles.first().name)
        assertEquals("GİZLİ\nKOPYA", decoded.savedPdfProfiles.first().watermarkText)
        assertEquals("VRG-", decoded.savedPdfProfiles.first().batesPrefix)
    }

    @Test
    fun settingsBackupCodec_rejectsMalformedOrForeignPayload() {
        assertTrue(com.example.data.decodeSettingsBackup("").isFailure)
        assertTrue(com.example.data.decodeSettingsBackup("{broken").isFailure)
        assertTrue(com.example.data.decodeSettingsBackup("""{"app":"other","schemaVersion":1}""").isFailure)
        assertTrue(com.example.data.decodeSettingsBackup("""{"app":"docscanner","schemaVersion":99}""").isFailure)
    }

    @Test
    fun buildQuickCommandItems_prioritizesRecentDocsWhenQueryBlank() {
        val doc1 = com.example.data.DocumentWithPages(
            document = com.example.data.DocumentEntity(id = 1L, title = "Eski Fatura", categoryKey = "RECEIPT"),
            pages = emptyList()
        )
        val doc2 = com.example.data.DocumentWithPages(
            document = com.example.data.DocumentEntity(id = 2L, title = "Son Açılan Sözleşme", categoryKey = "CONTRACT"),
            pages = emptyList()
        )
        val action = com.example.ui.components.QuickCommandItem(
            id = "act_scan",
            title = "Yeni Belge Tara",
            subtitle = "Kamera",
            keywords = "tara",
            type = com.example.ui.components.QuickCommandType.ACTION
        )

        val built = com.example.ui.components.buildQuickCommandItems(
            documents = listOf(doc1, doc2),
            quickActions = listOf(action),
            recentDocIds = listOf(2L, 999L) // 999 doesn't exist, should be skipped
        )

        assertEquals(listOf("doc_2", "act_scan", "doc_1"), built.map { it.id })
        assertTrue(built.first().isRecent)
        assertTrue(built.first().subtitle.startsWith("Son açıldı"))
        org.junit.Assert.assertFalse(built.last().isRecent)

        val blankQuery = com.example.ui.components.filterQuickCommands(built, "")
        assertEquals("doc_2", blankQuery.first().id)
    }

    @Test
    fun formatSettingsBackupPreviewSummary_listsPreferencesAndCounts() {
        val payload = com.example.data.SettingsBackupPayload(
            themeMode = com.example.scanner.ThemeMode.DARK,
            externalShareMode = com.example.scanner.ExternalShareMode.CROP,
            trashRetentionDays = 14,
            backupReminderDays = 0,
            monthlyReceiptBudgetLimit = 5000.0,
            pinnedFolderIds = setOf(1L, 2L),
            folderColorMap = mapOf(1L to 0xFF0F766EL),
            savedPdfProfiles = listOf(
                com.example.scanner.SavedPdfExportProfile(id = "p1", name = "Arşiv")
            )
        )
        val lines = com.example.data.formatSettingsBackupPreviewSummary(payload)
        assertTrue(lines.any { it.contains("14 gün") })
        assertTrue(lines.any { it.contains("Kapalı") })
        assertTrue(lines.any { it.contains("5000 TL") })
        assertTrue(lines.any { it.contains("1 adet") })
        assertTrue(lines.any { it.contains("Sabitlenmiş klasörler: 2 adet") })
    }

    @Test
    fun updateRecentQuickQueries_deduplicatesMovesToFrontAndCapsSize() {
        val initial = listOf("Fatura", "Sözleşme", "Kimlik", "Rapor", "Vergi", "Garanti")
        // Too short -> ignored
        assertEquals(initial, com.example.data.updateRecentQuickQueries(initial, " a "))
        // Duplicate (case-insensitive) -> moves to front without duplicating
        val moved = com.example.data.updateRecentQuickQueries(initial, "kimlik")
        assertEquals(6, moved.size)
        assertEquals("kimlik", moved.first())
        assertTrue(moved.count { it.equals("kimlik", ignoreCase = true) } == 1)
        // New item -> added to front and capped at 6
        val capped = com.example.data.updateRecentQuickQueries(initial, "Dekont", maxItems = 6)
        assertEquals(6, capped.size)
        assertEquals("Dekont", capped.first())
        org.junit.Assert.assertFalse(capped.contains("Garanti"))
    }

    @Test
    fun savedPdfProfileHelpers_renameAndDuplicateSafely() {
        val p1 = com.example.scanner.SavedPdfExportProfile(id = "p1", name = "Vergi")
        val p2 = com.example.scanner.SavedPdfExportProfile(id = "p2", name = "Sözleşme")

        val ignoredBlank = com.example.scanner.renameSavedPdfProfile(listOf(p1, p2), "p1", "   ")
        assertEquals("Vergi", ignoredBlank.first().name)

        val renamed = com.example.scanner.renameSavedPdfProfile(listOf(p1, p2), "p1", "  Muhasebe 2026  ")
        assertEquals("Muhasebe 2026", renamed.first { it.id == "p1" }.name)
        assertEquals("Sözleşme", renamed.first { it.id == "p2" }.name)

        val dup1 = com.example.scanner.duplicateSavedPdfProfile(renamed, "p1", newId = "p3")
        assertEquals(3, dup1.size)
        assertEquals("p3", dup1.first().id)
        assertEquals("Muhasebe 2026 (Kopya)", dup1.first().name)

        val dup2 = com.example.scanner.duplicateSavedPdfProfile(dup1, "p1", newId = "p4")
        assertEquals(4, dup2.size)
        assertEquals("p4", dup2.first().id)
        assertEquals("Muhasebe 2026 (Kopya 2)", dup2.first().name)
    }

    @Test
    fun formatLastSettingsBackupLabel_handlesNeverAndTimestamp() {
        assertEquals(
            "Henüz JSON ayar yedeği alınmadı",
            com.example.data.formatLastSettingsBackupLabel(0L)
        )
        val formatted = com.example.data.formatLastSettingsBackupLabel(1_767_225_600_000L)
        assertTrue(formatted.startsWith("Son ayar yedeği: "))
        assertTrue(formatted.contains("2026"))
    }

    @Test
    fun buildQuickCommandItems_includesFoldersAndDeduplicatedTags() {
        val folder = com.example.data.FolderEntity(id = 7L, name = "Vergi Klasörü")
        val doc1 = com.example.data.DocumentWithPages(
            document = com.example.data.DocumentEntity(id = 1L, title = "Beyanname", folderId = 7L, tags = "Vergi, 2026"),
            pages = emptyList()
        )
        val doc2 = com.example.data.DocumentWithPages(
            document = com.example.data.DocumentEntity(id = 2L, title = "Fatura", folderId = null, tags = "vergi, Muhasebe"),
            pages = emptyList()
        )
        val built = com.example.ui.components.buildQuickCommandItems(
            documents = listOf(doc1, doc2),
            quickActions = emptyList(),
            folders = listOf(folder)
        )

        val folderItem = built.firstOrNull { it.type == com.example.ui.components.QuickCommandType.FOLDER }
        requireNotNull(folderItem)
        assertEquals("folder_7", folderItem.id)
        assertTrue(folderItem.subtitle.startsWith("1 belge"))

        val tagItems = built.filter { it.type == com.example.ui.components.QuickCommandType.TAG }
        assertEquals("tag_vergi", tagItems.first().id)
        assertTrue(tagItems.first().subtitle.startsWith("2 belge"))
        assertEquals(3, tagItems.size)
    }

    @Test
    fun resolveEffectiveDefaultPdfProfile_returnsMatchOrNull() {
        val p1 = com.example.scanner.SavedPdfExportProfile(id = "a", name = "Hızlı")
        val p2 = com.example.scanner.SavedPdfExportProfile(id = "b", name = "Arşiv")

        org.junit.Assert.assertNull(com.example.scanner.resolveEffectiveDefaultPdfProfile(listOf(p1, p2), ""))
        org.junit.Assert.assertNull(com.example.scanner.resolveEffectiveDefaultPdfProfile(listOf(p1, p2), "missing"))
        assertEquals("b", com.example.scanner.resolveEffectiveDefaultPdfProfile(listOf(p1, p2), "b")?.id)
    }

    @Test
    fun buildInitialPdfExportOptions_appliesDefaultProfileAndPreservesDocumentWatermark() {
        val profileWithoutWatermark = com.example.scanner.SavedPdfExportProfile(
            id = "p_arch",
            name = "Arşiv Siyah-Beyaz",
            pageSize = com.example.scanner.PdfPageSize.LETTER,
            compression = com.example.scanner.PdfCompressionPreset.COMPACT,
            grayscaleOptimization = true,
            includeCoverPage = true,
            batesEnabled = true,
            batesPrefix = "MUH-",
            watermarkEnabled = false,
            watermarkText = ""
        )
        val profileWithWatermark = com.example.scanner.SavedPdfExportProfile(
            id = "p_conf",
            name = "Gizli",
            watermarkEnabled = true,
            watermarkText = "ŞİRKET İÇİ"
        )
        val profiles = listOf(profileWithoutWatermark, profileWithWatermark)

        // Fallback when no default profile selected
        val fallback = com.example.scanner.buildInitialPdfExportOptions(
            defaultPageSize = com.example.scanner.PdfPageSize.A4,
            defaultCompression = com.example.scanner.PdfCompressionPreset.HIGH,
            defaultIncludePageNumbers = false,
            documentWatermarkText = "  TASLAK  ",
            savedProfiles = profiles,
            defaultProfileId = ""
        )
        assertEquals(com.example.scanner.PdfPageSize.A4, fallback.pageSize)
        assertEquals(com.example.scanner.PdfCompressionPreset.HIGH, fallback.compression)
        org.junit.Assert.assertFalse(fallback.includePageNumbers)
        assertTrue(fallback.watermarkEnabled)
        assertEquals("TASLAK", fallback.watermarkText)

        // Profile applied while keeping document watermark when profile has no watermark
        val withProfile = com.example.scanner.buildInitialPdfExportOptions(
            defaultPageSize = com.example.scanner.PdfPageSize.A4,
            defaultCompression = com.example.scanner.PdfCompressionPreset.BALANCED,
            defaultIncludePageNumbers = true,
            documentWatermarkText = "KOPYA",
            savedProfiles = profiles,
            defaultProfileId = "p_arch"
        )
        assertEquals(com.example.scanner.PdfPageSize.LETTER, withProfile.pageSize)
        assertEquals(com.example.scanner.PdfCompressionPreset.COMPACT, withProfile.compression)
        assertTrue(withProfile.grayscaleOptimization)
        assertTrue(withProfile.includeCoverPage)
        assertTrue(withProfile.batesEnabled)
        assertEquals("MUH-", withProfile.batesPrefix)
        assertTrue(withProfile.watermarkEnabled)
        assertEquals("KOPYA", withProfile.watermarkText)

        // Profile watermark overrides document watermark when enabled in profile
        val withProfileWm = com.example.scanner.buildInitialPdfExportOptions(
            defaultPageSize = com.example.scanner.PdfPageSize.A4,
            defaultCompression = com.example.scanner.PdfCompressionPreset.BALANCED,
            defaultIncludePageNumbers = true,
            documentWatermarkText = "KOPYA",
            savedProfiles = profiles,
            defaultProfileId = "p_conf"
        )
        assertTrue(withProfileWm.watermarkEnabled)
        assertEquals("ŞİRKET İÇİ", withProfileWm.watermarkText)
    }

    @Test
    fun buildQuickCommandItems_includesCategoriesWithCountsAndSupportsSearch() {
        val doc1 = com.example.data.DocumentWithPages(
            document = com.example.data.DocumentEntity(id = 1L, title = "Market", categoryKey = "INVOICE"),
            pages = emptyList()
        )
        val doc2 = com.example.data.DocumentWithPages(
            document = com.example.data.DocumentEntity(id = 2L, title = "Kira", categoryKey = "CONTRACT"),
            pages = emptyList()
        )
        val doc3 = com.example.data.DocumentWithPages(
            document = com.example.data.DocumentEntity(id = 3L, title = "Elektrik", categoryKey = "INVOICE"),
            pages = emptyList()
        )

        val built = com.example.ui.components.buildQuickCommandItems(
            documents = listOf(doc1, doc2, doc3),
            quickActions = emptyList(),
            categories = com.example.scanner.DocumentCategory.entries
        )

        val categoryItems = built.filter { it.type == com.example.ui.components.QuickCommandType.CATEGORY }
        org.junit.Assert.assertFalse(categoryItems.any { it.id == "cat_ALL" })
        val invoiceCat = categoryItems.first { it.id == "cat_${com.example.scanner.DocumentCategory.INVOICE.key}" }
        assertTrue(invoiceCat.subtitle.startsWith("2 belge"))

        val filtered = com.example.ui.components.filterQuickCommands(built, "sozlesme")
        assertTrue(filtered.any {
            it.type == com.example.ui.components.QuickCommandType.CATEGORY &&
                it.id == "cat_${com.example.scanner.DocumentCategory.CONTRACT.key}"
        })
    }

    @Test
    fun buildQuickCommandItems_includesSmartCollectionsAndSupportsSearch() {
        val built = com.example.ui.components.buildQuickCommandItems(
            documents = emptyList(),
            quickActions = emptyList(),
            smartCollections = com.example.scanner.FilesSmartCollection.entries
        )

        val filterItems = built.filter { it.type == com.example.ui.components.QuickCommandType.FILTER }
        assertEquals(com.example.scanner.FilesSmartCollection.entries.size - 1, filterItems.size)
        org.junit.Assert.assertFalse(filterItems.any { it.id == "filter_ALL" })
        val ocrItem = filterItems.first { it.id == "filter_${com.example.scanner.FilesSmartCollection.MISSING_OCR.key}" }
        assertEquals(com.example.scanner.FilesSmartCollection.MISSING_OCR.label, ocrItem.title)
        assertTrue(ocrItem.subtitle.contains("Akıllı filtre"))

        val filteredByLabel = com.example.ui.components.filterQuickCommands(built, "ocr bekleyen")
        assertTrue(filteredByLabel.any {
            it.type == com.example.ui.components.QuickCommandType.FILTER &&
                it.id == "filter_${com.example.scanner.FilesSmartCollection.MISSING_OCR.key}"
        })

        val filteredByKeyword = com.example.ui.components.filterQuickCommands(built, "akilli filtre")
        assertEquals(filterItems.size, filteredByKeyword.count { it.type == com.example.ui.components.QuickCommandType.FILTER })

        val filteredUnfiled = com.example.ui.components.filterQuickCommands(built, "klasorsuz")
        assertTrue(filteredUnfiled.any {
            it.type == com.example.ui.components.QuickCommandType.FILTER &&
                it.id == "filter_${com.example.scanner.FilesSmartCollection.UNFILED.key}"
        })
    }

    @Test
    fun buildHighlightedTitleAnnotatedString_highlightsTurkishMatches() {
        val hlColor = androidx.compose.ui.graphics.Color.White
        val hlBg = androidx.compose.ui.graphics.Color.Blue
        val annotated = com.example.ui.components.buildHighlightedTitleAnnotatedString(
            title = "İş Sözleşmesi 2026",
            query = "sozlesme",
            highlightColor = hlColor,
            highlightBg = hlBg
        )
        assertEquals("İş Sözleşmesi 2026", annotated.text)
        assertEquals(1, annotated.spanStyles.size)
        val span = annotated.spanStyles.first()
        assertEquals("Sözleşme", annotated.text.substring(span.start, span.end))
    }

    @Test
    fun resolveGridSearchSnippet_fallsBackToMerchantAndTagUnlessOcrOnly() {
        val hlColor = androidx.compose.ui.graphics.Color.White
        val hlBg = androidx.compose.ui.graphics.Color.Blue

        val ocrFirst = com.example.ui.components.resolveGridSearchSnippet(
            extractedText = "Toplam Tutar: 450 TL",
            tags = "Fatura",
            merchant = "Tutar Market",
            query = "tutar",
            highlightColor = hlColor,
            highlightBg = hlBg
        )
        assertTrue(ocrFirst!!.text.startsWith("OCR •"))

        val merchantFallback = com.example.ui.components.resolveGridSearchSnippet(
            extractedText = "",
            tags = "Fatura",
            merchant = "Anadolu Elektrik A.Ş.",
            query = "anadolu",
            highlightColor = hlColor,
            highlightBg = hlBg,
            ocrOnly = false
        )
        assertEquals("Firma • Anadolu Elektrik A.Ş.", merchantFallback?.text)

        val tagFallback = com.example.ui.components.resolveGridSearchSnippet(
            extractedText = "",
            tags = "Vergi, Muhasebe",
            merchant = "",
            query = "muhasebe",
            highlightColor = hlColor,
            highlightBg = hlBg,
            ocrOnly = false
        )
        assertEquals("Etiket • #Muhasebe", tagFallback?.text)

        val suppressedInOcrOnly = com.example.ui.components.resolveGridSearchSnippet(
            extractedText = "",
            tags = "Muhasebe",
            merchant = "Anadolu",
            query = "anadolu",
            highlightColor = hlColor,
            highlightBg = hlBg,
            ocrOnly = true
        )
        org.junit.Assert.assertNull(suppressedInOcrOnly)
    }

    @Test
    fun collectGridThumbnailStripPaths_prefersProcessedAndFallsBackToOriginalInOrder() {
        val tmpDir = java.nio.file.Files.createTempDirectory("thumb_test_").toFile()
        try {
            val p1Processed = java.io.File(tmpDir, "p1_proc.jpg").apply { writeText("img1") }
            val p2Original = java.io.File(tmpDir, "p2_orig.jpg").apply { writeText("img2") }
            val p3Processed = java.io.File(tmpDir, "p3_proc.jpg").apply { writeText("img3") }
            val p4Processed = java.io.File(tmpDir, "p4_proc.jpg").apply { writeText("img4") }

            val doc = com.example.data.DocumentWithPages(
                document = com.example.data.DocumentEntity(id = 42L, title = "Çok Sayfalı Belge"),
                pages = listOf(
                    com.example.data.PageEntity(
                        id = 3L,
                        documentId = 42L,
                        pageIndex = 2,
                        originalPath = "",
                        processedPath = p3Processed.absolutePath
                    ),
                    com.example.data.PageEntity(
                        id = 1L,
                        documentId = 42L,
                        pageIndex = 0,
                        originalPath = "",
                        processedPath = p1Processed.absolutePath
                    ),
                    com.example.data.PageEntity(
                        id = 4L,
                        documentId = 42L,
                        pageIndex = 3,
                        originalPath = "",
                        processedPath = p4Processed.absolutePath
                    ),
                    com.example.data.PageEntity(
                        id = 2L,
                        documentId = 42L,
                        pageIndex = 1,
                        originalPath = p2Original.absolutePath,
                        processedPath = "/nonexistent/missing.jpg"
                    )
                )
            )

            val strip = com.example.ui.components.collectGridThumbnailStripPaths(doc, maxThumbnails = 3)
            assertEquals(3, strip.size)
            assertEquals(0 to p1Processed.absolutePath, strip[0])
            assertEquals(1 to p2Original.absolutePath, strip[1])
            assertEquals(2 to p3Processed.absolutePath, strip[2])
            assertEquals("Siyah-Beyaz", com.example.ui.components.formatScanFilterBadge("BW"))
            assertEquals("Otomatik", com.example.ui.components.formatScanFilterBadge("AUTO"))
        } finally {
            tmpDir.deleteRecursively()
        }
    }

    @Test
    fun recentSearchQueryHelpers_normalizeDeduplicateCapAndRemove() {
        var list = emptyList<String>()
        // Queries shorter than 2 chars are ignored
        list = com.example.data.upsertRecentSearchQuery(list, "a")
        assertTrue(list.isEmpty())

        list = com.example.data.upsertRecentSearchQuery(list, "  Fatura 2026  ")
        list = com.example.data.upsertRecentSearchQuery(list, "Sözleşme")
        // Turkish-folded duplicate promotes existing query to front with latest casing
        list = com.example.data.upsertRecentSearchQuery(list, "is sozlesmesi")
        list = com.example.data.upsertRecentSearchQuery(list, "İŞ Sözleşmesi")
        assertEquals(listOf("İŞ Sözleşmesi", "Sözleşme", "Fatura 2026"), list)

        // Cap at maxItems = 4
        list = com.example.data.upsertRecentSearchQuery(list, "Vergi", maxItems = 4)
        list = com.example.data.upsertRecentSearchQuery(list, "Garanti", maxItems = 4)
        assertEquals(4, list.size)
        assertEquals("Garanti", list.first())

        // Removal matches via Turkish normalization
        val afterRemove = com.example.data.removeRecentSearchQueryFromList(list, "is sozlesmesi")
        assertEquals(listOf("Garanti", "Vergi", "Sözleşme"), afterRemove)
    }

    @Test
    fun settingsBackupCodec_roundTripsGridColumnsAndRecentSearchesAndHandlesLegacyJson() {
        val payload = com.example.data.SettingsBackupPayload(
            exportedAtMs = 1_700_000_000_000L,
            isGridView = true,
            gridColumns = 3,
            recentSearchQueries = listOf("Kira Sözleşmesi", "Elektrik Faturası")
        )
        val encoded = com.example.data.encodeSettingsBackup(payload)
        val decoded = com.example.data.decodeSettingsBackup(encoded).getOrThrow()
        assertEquals(3, decoded.gridColumns)
        assertEquals(listOf("Kira Sözleşmesi", "Elektrik Faturası"), decoded.recentSearchQueries)

        val summary = com.example.data.formatSettingsBackupPreviewSummary(decoded)
        assertTrue(summary.any { it.contains("3 sütunlu ızgara") })
        assertTrue(summary.any { it.contains("2 adet") })

        // Legacy backup JSON without gridColumns / recentSearchQueries defaults safely
        val legacyJson = """
            {
              "schemaVersion": 1,
              "app": "docscanner",
              "isGridView": true
            }
        """.trimIndent()
        val legacyDecoded = com.example.data.decodeSettingsBackup(legacyJson).getOrThrow()
        assertEquals(2, legacyDecoded.gridColumns)
        assertTrue(legacyDecoded.recentSearchQueries.isEmpty())
    }

    @Test
    fun groupDocumentsByCategoryForSearch_ordersCanonicallyAndMapsAllToOther() {
        val contractDoc = com.example.data.DocumentWithPages(
            document = com.example.data.DocumentEntity(
                id = 1L,
                title = "Kira Sözleşmesi",
                categoryKey = com.example.scanner.DocumentCategory.CONTRACT.key
            ),
            pages = emptyList()
        )
        val invoiceDoc = com.example.data.DocumentWithPages(
            document = com.example.data.DocumentEntity(
                id = 2L,
                title = "İnternet Faturası",
                categoryKey = com.example.scanner.DocumentCategory.INVOICE.key
            ),
            pages = emptyList()
        )
        val allKeyDoc = com.example.data.DocumentWithPages(
            document = com.example.data.DocumentEntity(
                id = 3L,
                title = "Genel Evrak",
                categoryKey = com.example.scanner.DocumentCategory.ALL.key
            ),
            pages = emptyList()
        )

        val groups = com.example.ui.components.groupDocumentsByCategoryForSearch(
            listOf(allKeyDoc, contractDoc, invoiceDoc)
        )
        assertEquals(
            listOf(
                com.example.scanner.DocumentCategory.INVOICE,
                com.example.scanner.DocumentCategory.CONTRACT,
                com.example.scanner.DocumentCategory.OTHER
            ),
            groups.map { it.category }
        )
        assertEquals(listOf(2L), groups[0].documents.map { it.document.id })
        assertEquals(listOf(1L), groups[1].documents.map { it.document.id })
        assertEquals(listOf(3L), groups[2].documents.map { it.document.id })
    }

    @Test
    fun auditDocumentPageThumbnails_classifiesHealthyFallbackAndMissingPages() {
        val tmpDir = java.nio.file.Files.createTempDirectory("audit_test_").toFile()
        try {
            val p1Proc = java.io.File(tmpDir, "p1_proc.jpg").apply { writeText("ok") }
            val p2Orig = java.io.File(tmpDir, "p2_orig.jpg").apply { writeText("orig") }

            val doc = com.example.data.DocumentWithPages(
                document = com.example.data.DocumentEntity(id = 77L, title = "Denetim Belgesi"),
                pages = listOf(
                    com.example.data.PageEntity(
                        id = 1L,
                        documentId = 77L,
                        pageIndex = 0,
                        originalPath = "",
                        processedPath = p1Proc.absolutePath
                    ),
                    com.example.data.PageEntity(
                        id = 2L,
                        documentId = 77L,
                        pageIndex = 1,
                        originalPath = p2Orig.absolutePath,
                        processedPath = "/missing/p2_proc.jpg"
                    ),
                    com.example.data.PageEntity(
                        id = 3L,
                        documentId = 77L,
                        pageIndex = 2,
                        originalPath = "/missing/p3_orig.jpg",
                        processedPath = "/missing/p3_proc.jpg"
                    )
                )
            )

            val audit = com.example.ui.components.auditDocumentPageThumbnails(doc)
            assertEquals(3, audit.totalPages)
            assertEquals(1, audit.healthyPages)
            assertEquals(1, audit.fallbackOriginalPages)
            assertEquals(1, audit.missingPages)
            assertEquals(listOf(3), audit.missingPageNumbers)
            assertTrue(audit.hasFallbackPages)
            assertTrue(audit.hasMissingPages)
        } finally {
            tmpDir.deleteRecursively()
        }
    }

    @Test
    fun computeAdaptiveGridColumns_scalesAcrossPhoneFoldableAndTabletWidths() {
        assertEquals(2, com.example.ui.components.computeAdaptiveGridColumns(preferredPhoneCols = 2, availableWidthDp = 390))
        assertEquals(3, com.example.ui.components.computeAdaptiveGridColumns(preferredPhoneCols = 3, availableWidthDp = 390))

        assertEquals(3, com.example.ui.components.computeAdaptiveGridColumns(preferredPhoneCols = 2, availableWidthDp = 680))
        assertEquals(4, com.example.ui.components.computeAdaptiveGridColumns(preferredPhoneCols = 3, availableWidthDp = 680))

        assertEquals(4, com.example.ui.components.computeAdaptiveGridColumns(preferredPhoneCols = 2, availableWidthDp = 900))
        assertEquals(5, com.example.ui.components.computeAdaptiveGridColumns(preferredPhoneCols = 3, availableWidthDp = 900))
    }

    @Test
    fun computeAdaptiveGridSpacingDp_adaptsToCompactnessAndWidth() {
        assertEquals(8, com.example.ui.components.computeAdaptiveGridSpacingDp(isCompact = true, availableWidthDp = 400))
        assertEquals(12, com.example.ui.components.computeAdaptiveGridSpacingDp(isCompact = false, availableWidthDp = 400))
        assertEquals(12, com.example.ui.components.computeAdaptiveGridSpacingDp(isCompact = true, availableWidthDp = 720))
        assertEquals(16, com.example.ui.components.computeAdaptiveGridSpacingDp(isCompact = false, availableWidthDp = 720))
    }

    @Test
    fun findMissingPagesForCleanup_returnsOnlyPagesWithoutReadableProcessedOrOriginalFiles() {
        val tmpDir = java.nio.file.Files.createTempDirectory("cleanup_test_").toFile()
        try {
            val healthyProc = java.io.File(tmpDir, "healthy.jpg").apply { writeText("ok") }
            val fallbackOrig = java.io.File(tmpDir, "orig.jpg").apply { writeText("orig") }

            val doc = com.example.data.DocumentWithPages(
                document = com.example.data.DocumentEntity(id = 88L, title = "Onarım Testi"),
                pages = listOf(
                    com.example.data.PageEntity(
                        id = 10L,
                        documentId = 88L,
                        pageIndex = 0,
                        originalPath = "/missing/o1.jpg",
                        processedPath = healthyProc.absolutePath
                    ),
                    com.example.data.PageEntity(
                        id = 20L,
                        documentId = 88L,
                        pageIndex = 1,
                        originalPath = fallbackOrig.absolutePath,
                        processedPath = "/missing/p2.jpg"
                    ),
                    com.example.data.PageEntity(
                        id = 30L,
                        documentId = 88L,
                        pageIndex = 2,
                        originalPath = "/missing/o3.jpg",
                        processedPath = "/missing/p3.jpg"
                    )
                )
            )

            val missing = com.example.ui.components.findMissingPagesForCleanup(doc)
            assertEquals(listOf(30L), missing.map { it.id })
        } finally {
            tmpDir.deleteRecursively()
        }
    }

    @Test
    fun savedFilterPreset_encodeDecodeRoundTripAndMalformedHandling() {
        val presets = listOf(
            com.example.data.SavedFilterPreset(
                id = "p_1",
                name = "Kira & Faturalar | 2026",
                query = "Elektrik\nKDV",
                categoryKey = com.example.scanner.DocumentCategory.INVOICE.key,
                dateFilter = com.example.scanner.DateFilter.LAST_30_DAYS,
                favoritesOnly = true,
                selectedTag = "Ödendi",
                searchOcrOnly = true
            ),
            com.example.data.SavedFilterPreset(
                id = "p_2",
                name = "Sözleşmeler",
                query = "",
                categoryKey = com.example.scanner.DocumentCategory.CONTRACT.key,
                dateFilter = com.example.scanner.DateFilter.ALL,
                favoritesOnly = false,
                selectedTag = null,
                searchOcrOnly = false
            )
        )
        val encoded = com.example.data.encodeSavedFilterPresets(presets)
        val decoded = com.example.data.decodeSavedFilterPresets("$encoded\ncorrupted_line_without_pipes\n\n|missing_id")
        assertEquals(2, decoded.size)
        assertEquals("p_1", decoded[0].id)
        assertEquals("Kira & Faturalar | 2026", decoded[0].name)
        assertEquals("Elektrik\nKDV", decoded[0].query)
        assertEquals(com.example.scanner.DocumentCategory.INVOICE, decoded[0].category)
        assertEquals(com.example.scanner.DateFilter.LAST_30_DAYS, decoded[0].dateFilter)
        assertTrue(decoded[0].favoritesOnly)
        assertEquals("Ödendi", decoded[0].selectedTag)
        assertTrue(decoded[0].searchOcrOnly)

        assertEquals("p_2", decoded[1].id)
        assertEquals(null, decoded[1].selectedTag)
        assertTrue(com.example.data.decodeSavedFilterPresets(null).isEmpty())
    }

    @Test
    fun savedFilterPreset_upsertRemoveMatchAndSummaryWorkCorrectly() {
        val base = listOf(
            com.example.data.SavedFilterPreset(
                id = "1",
                name = "Faturalar",
                query = "fatura",
                categoryKey = com.example.scanner.DocumentCategory.INVOICE.key,
                dateFilter = com.example.scanner.DateFilter.TODAY,
                favoritesOnly = true,
                selectedTag = "Vergi",
                searchOcrOnly = false
            )
        )
        // Matching ignores case and leading/trailing spaces
        assertTrue(
            com.example.data.doesSavedFilterPresetMatch(
                preset = base.first(),
                query = "  FATURA ",
                category = com.example.scanner.DocumentCategory.INVOICE,
                dateFilter = com.example.scanner.DateFilter.TODAY,
                favoritesOnly = true,
                selectedTag = "vergi ",
                searchOcrOnly = false
            )
        )
        assertFalse(
            com.example.data.doesSavedFilterPresetMatch(
                preset = base.first(),
                query = "fatura",
                category = com.example.scanner.DocumentCategory.INVOICE,
                dateFilter = com.example.scanner.DateFilter.TODAY,
                favoritesOnly = true,
                selectedTag = "vergi",
                searchOcrOnly = true
            )
        )

        // Upsert deduplicates by Turkish normalized name and enforces cap
        val updated = com.example.data.upsertSavedFilterPreset(
            current = base,
            preset = com.example.data.SavedFilterPreset(id = "2", name = "  faturalar ", query = "kdv"),
            maxItems = 2
        )
        assertEquals(1, updated.size)
        assertEquals("2", updated.first().id)

        val capped = com.example.data.upsertSavedFilterPreset(
            current = com.example.data.upsertSavedFilterPreset(
                current = updated,
                preset = com.example.data.SavedFilterPreset(id = "3", name = "Sözleşme", favoritesOnly = true),
                maxItems = 2
            ),
            preset = com.example.data.SavedFilterPreset(id = "4", name = "Kimlik", searchOcrOnly = true),
            maxItems = 2
        )
        assertEquals(listOf("4", "3"), capped.map { it.id })

        val afterRemove = com.example.data.removeSavedFilterPreset(capped, "3")
        assertEquals(listOf("4"), afterRemove.map { it.id })

        val summary = com.example.data.formatSavedFilterPresetSummary(base.first())
        assertTrue(summary.contains("\"fatura\""))
        assertTrue(summary.contains("Favoriler"))
        assertTrue(summary.contains("#Vergi"))
    }

    @Test
    fun settingsBackupCodec_roundTripsSavedFilterPresets() {
        val preset = com.example.data.SavedFilterPreset(
            id = "bk_1",
            name = "2026 Faturalar",
            query = "elektrik",
            categoryKey = com.example.scanner.DocumentCategory.INVOICE.key,
            dateFilter = com.example.scanner.DateFilter.LAST_7_DAYS,
            favoritesOnly = true,
            selectedTag = "Resmi",
            searchOcrOnly = true
        )
        val payload = com.example.data.SettingsBackupPayload(
            exportedAtMs = 1_700_000_000_000L,
            savedFilterPresets = listOf(preset)
        )
        val encoded = com.example.data.encodeSettingsBackup(payload)
        val decoded = com.example.data.decodeSettingsBackup(encoded).getOrThrow()
        assertEquals(1, decoded.savedFilterPresets.size)
        assertEquals(preset, decoded.savedFilterPresets.first())

        val summary = com.example.data.formatSettingsBackupPreviewSummary(decoded)
        assertTrue(summary.any { it.contains("Kayıtlı filtre setleri") && it.contains("1 adet") })
    }

    @Test
    fun mergeSinglePageOcrText_replacesTargetSectionWithoutClobberingOtherPages() {
        val emptyDocSingle = com.example.data.mergeSinglePageOcrText(
            existingDocText = "",
            pageNumber = 1,
            totalPages = 1,
            pageText = "  Tek sayfa metni  "
        )
        assertEquals("Tek sayfa metni", emptyDocSingle)

        val initialMulti = "— Sayfa 1 —\nEski birinci sayfa\n\n— Sayfa 2 —\nİkinci sayfa sabit"
        val replacedPage1 = com.example.data.mergeSinglePageOcrText(
            existingDocText = initialMulti,
            pageNumber = 1,
            totalPages = 2,
            pageText = "Güncel birinci sayfa"
        )
        assertTrue(replacedPage1.contains("— Sayfa 1 —\nGüncel birinci sayfa"))
        assertTrue(replacedPage1.contains("— Sayfa 2 —\nİkinci sayfa sabit"))
        assertFalse(replacedPage1.contains("Eski birinci sayfa"))

        val appendedPage3 = com.example.data.mergeSinglePageOcrText(
            existingDocText = replacedPage1,
            pageNumber = 3,
            totalPages = 3,
            pageText = "Üçüncü sayfa metni"
        )
        assertTrue(appendedPage3.contains("— Sayfa 3 —\nÜçüncü sayfa metni"))
        assertTrue(appendedPage3.contains("İkinci sayfa sabit"))
    }

    @Test
    fun twoPaneLayoutHelpers_andSelectedPagesSummary_respectThresholds() {
        assertFalse(com.example.ui.components.shouldUseTwoPaneDetailLayout(600))
        assertTrue(com.example.ui.components.shouldUseTwoPaneDetailLayout(840))
        assertFalse(com.example.ui.components.shouldUseTwoPaneFilesLayout(839))
        assertTrue(com.example.ui.components.shouldUseTwoPaneFilesLayout(960))
        assertEquals(
            "3 / 8 sayfa seçili",
            com.example.ui.components.buildSelectedPagesSummary(selectedCount = 3, totalPages = 8)
        )
    }

    @Test
    fun resolveRecommendedToolIdsForProfile_returnsDistinctToolsPerProfileWithFallback() {
        val business = com.example.ui.components.resolveRecommendedToolIdsForProfile("BUSINESS")
        val student = com.example.ui.components.resolveRecommendedToolIdsForProfile("student")
        val personal = com.example.ui.components.resolveRecommendedToolIdsForProfile("PERSONAL")
        val fallback = com.example.ui.components.resolveRecommendedToolIdsForProfile("UNKNOWN")

        assertEquals(6, business.distinct().size)
        assertTrue("anomaly_audit" in business && "contract" in business && "pdf_form_fill" in business)

        assertEquals(6, student.distinct().size)
        assertTrue("study" in student && "handwriting" in student && "bilingual_translate" in student)

        assertEquals(6, personal.distinct().size)
        assertTrue("form_extractor" in personal && "warranty" in personal && "vault" in personal)

        assertEquals(business, fallback)
    }

    @Test
    fun settingsSearchAndCategoryFilter_handlesTurkishFoldingAndSectionIsolation() {
        assertTrue(
            com.example.ui.components.matchesSettingsQuery(
                query = "COZUNURL",
                "pdf sayfa boyutu sıkıştırma tarama çözünürlüğü dpi"
            )
        )
        assertTrue(
            com.example.ui.components.matchesSettingsQuery(
                query = "sifreli",
                "güvenlik gizli kasa şifreli pin"
            )
        )
        assertFalse(
            com.example.ui.components.matchesSettingsQuery(
                query = "biyometrik",
                "pdf sayfa boyutu sıkıştırma"
            )
        )

        assertTrue(
            com.example.ui.components.shouldShowSettingsSection(
                selectedCategory = com.example.ui.components.SettingsCategoryFilter.SECURITY,
                sectionCategory = com.example.ui.components.SettingsCategoryFilter.SECURITY,
                query = "pin",
                "güvenlik gizli kasa pin"
            )
        )
        assertFalse(
            com.example.ui.components.shouldShowSettingsSection(
                selectedCategory = com.example.ui.components.SettingsCategoryFilter.NAMING_PDF,
                sectionCategory = com.example.ui.components.SettingsCategoryFilter.SECURITY,
                query = "pin",
                "güvenlik gizli kasa pin"
            )
        )
        assertTrue(
            com.example.ui.components.shouldShowSettingsSection(
                selectedCategory = com.example.ui.components.SettingsCategoryFilter.ALL,
                sectionCategory = com.example.ui.components.SettingsCategoryFilter.SYSTEM,
                query = "",
                "teşhis sağlık"
            )
        )
    }

    @Test
    fun scanFlowHelpers_formatPreSaveDestinationLabelAndBatchCropStatus() {
        assertEquals(
            "Klasör: Vergi • Fatura • Ödendi",
            com.example.ui.components.buildPreSaveDestinationLabel(
                folderName = "Vergi",
                category = com.example.scanner.DocumentCategory.INVOICE,
                status = com.example.scanner.DocumentWorkflowStatus.PAID,
                isExplicitFolder = true
            )
        )
        assertEquals(
            "Klasörsüz • Sözleşme",
            com.example.ui.components.buildPreSaveDestinationLabel(
                folderName = null,
                category = com.example.scanner.DocumentCategory.CONTRACT,
                status = com.example.scanner.DocumentWorkflowStatus.NONE,
                isExplicitFolder = true
            )
        )
        assertEquals(
            "Oto Klasör • Diğer • Bekliyor",
            com.example.ui.components.buildPreSaveDestinationLabel(
                folderName = null,
                category = com.example.scanner.DocumentCategory.OTHER,
                status = com.example.scanner.DocumentWorkflowStatus.PENDING,
                isExplicitFolder = false
            )
        )

        assertEquals("Algılanacak sayfa bulunamadı.", com.example.ui.components.formatBatchCropStatusMessage(0, 0))
        assertEquals(
            "Belirgin kenar bulunamadı, köşeleri elle ayarlayabilirsiniz.",
            com.example.ui.components.formatBatchCropStatusMessage(0, 4)
        )
        assertEquals("Sayfa kenarları otomatik hizalandı.", com.example.ui.components.formatBatchCropStatusMessage(1, 1))
        assertEquals("3 / 4 sayfa için kenarlar hizalandı.", com.example.ui.components.formatBatchCropStatusMessage(3, 4))
    }

    @Test
    fun homeDashboardSummary_countsTodayWeekPendingAndPagesCorrectly() {
        val cal = java.util.Calendar.getInstance().apply {
            set(2026, java.util.Calendar.DECEMBER, 25, 14, 0, 0)
            set(java.util.Calendar.MILLISECOND, 0)
        }
        val now = cal.timeInMillis
        val dayMs = 24L * 60L * 60L * 1000L

        val points = listOf(
            com.example.ui.components.ScanActivityPoint(1L, now - 30 * 60_000L, 2, com.example.scanner.DocumentWorkflowStatus.PENDING),
            com.example.ui.components.ScanActivityPoint(2L, now - 2L * dayMs, 3, com.example.scanner.DocumentWorkflowStatus.APPROVED),
            com.example.ui.components.ScanActivityPoint(3L, now - 10L * dayMs, 5, com.example.scanner.DocumentWorkflowStatus.PENDING),
            com.example.ui.components.ScanActivityPoint(4L, now + 5L * 60_000L, 1, com.example.scanner.DocumentWorkflowStatus.NONE)
        )

        val summary = com.example.ui.components.computeScanActivitySummary(points, now)
        assertEquals(1, summary.todayCount)
        assertEquals(2, summary.weekCount)
        assertEquals(2, summary.pendingCount)
        assertEquals(11, summary.totalPages)
    }

    @Test
    fun buildWorkflowStatusCounts_ignoresNoneAndCountsEachActiveStatus() {
        val counts = com.example.ui.components.buildWorkflowStatusCounts(
            docIds = listOf(1L, 2L, 3L, 4L, 5L),
            statuses = mapOf(
                1L to com.example.scanner.DocumentWorkflowStatus.PENDING,
                2L to com.example.scanner.DocumentWorkflowStatus.PENDING,
                3L to com.example.scanner.DocumentWorkflowStatus.PAID,
                4L to com.example.scanner.DocumentWorkflowStatus.NONE
            )
        )
        assertEquals(2, counts[com.example.scanner.DocumentWorkflowStatus.PENDING])
        assertEquals(1, counts[com.example.scanner.DocumentWorkflowStatus.PAID])
        assertEquals(0, counts[com.example.scanner.DocumentWorkflowStatus.APPROVED])
        assertFalse(counts.containsKey(com.example.scanner.DocumentWorkflowStatus.NONE))
    }

    @Test
    fun formatLastActivityLabel_formatsAllRelativeRanges() {
        val now = 1_767_225_600_000L
        assertEquals("Yeni", com.example.ui.components.formatLastActivityLabel(0L, now))
        assertEquals("Az önce", com.example.ui.components.formatLastActivityLabel(now - 30_000L, now))
        assertEquals("15 dk önce", com.example.ui.components.formatLastActivityLabel(now - 15 * 60_000L, now))
        assertEquals("3 sa önce", com.example.ui.components.formatLastActivityLabel(now - 3 * 3_600_000L, now))
        assertEquals("Dün", com.example.ui.components.formatLastActivityLabel(now - 26 * 3_600_000L, now))
        assertEquals("4 gün önce", com.example.ui.components.formatLastActivityLabel(now - 4 * 86_400_000L, now))
        assertEquals("2 hafta önce", com.example.ui.components.formatLastActivityLabel(now - 15 * 86_400_000L, now))
    }

    @Test
    fun evaluateCameraCaptureGuidance_prioritizesLightTiltAndQuad() {
        val lowLight = com.example.ui.components.evaluateCameraCaptureGuidance(
            hasQuad = true,
            rollDegrees = 0f,
            pitchDegrees = 0f,
            brightnessLuma = 38f
        )
        assertEquals(com.example.ui.components.CameraGuidanceState.LOW_LIGHT, lowLight)
        assertTrue(com.example.ui.components.formatCameraGuidanceLabel(lowLight).contains("karanlık"))

        val tilted = com.example.ui.components.evaluateCameraCaptureGuidance(
            hasQuad = true,
            rollDegrees = 14f,
            pitchDegrees = 0f,
            brightnessLuma = 140f
        )
        assertEquals(com.example.ui.components.CameraGuidanceState.TILTED, tilted)

        val holdSteady = com.example.ui.components.evaluateCameraCaptureGuidance(
            hasQuad = false,
            rollDegrees = 2f,
            pitchDegrees = 3f,
            brightnessLuma = 140f
        )
        assertEquals(com.example.ui.components.CameraGuidanceState.HOLD_STEADY, holdSteady)

        val ready = com.example.ui.components.evaluateCameraCaptureGuidance(
            hasQuad = true,
            rollDegrees = 1f,
            pitchDegrees = 2f,
            brightnessLuma = 160f
        )
        assertEquals(com.example.ui.components.CameraGuidanceState.READY, ready)
        assertTrue(com.example.ui.components.formatCameraGuidanceLabel(ready).contains("hazır"))
    }

    @Test
    fun ocrResultTools_computeStatsSearchMarkdownAndSanitizeName() {
        val sample = "İŞ Sözleşmesi.\nİkinci satırda iş detayları ve ödeme planı var."
        val stats = com.example.ui.components.computeOcrTextStats(sample)
        assertEquals(10, stats.wordCount)
        assertEquals(2, stats.lineCount)
        assertEquals(1, stats.estimatedReadMinutes)

        assertEquals(2, com.example.ui.components.countOcrSearchMatches(sample, "is"))
        assertEquals(0, com.example.ui.components.countOcrSearchMatches(sample, "   "))

        val md = com.example.ui.components.formatOcrAsMarkdown("Kira Sözleşmesi", sample, stats.wordCount)
        assertTrue(md.startsWith("# Kira Sözleşmesi"))
        assertTrue(md.contains("> 10 kelime"))
        assertTrue(md.contains("ödeme planı"))

        assertEquals(
            "Fatura_2026_12",
            com.example.ui.components.sanitizeOcrExportBaseName("Fatura: 2026/12?!")
        )
        assertEquals(
            "OCR_Belge",
            com.example.ui.components.sanitizeOcrExportBaseName("   !!!  ")
        )
    }

    @Test
    fun receiptAnalytics_classifiesExpensesComputesDeltaAndFiltersMissing() {
        assertEquals(
            com.example.ui.components.ReceiptCategoryKey.GROCERY,
            com.example.ui.components.classifyReceiptExpenseCategory("Migros Jet", "Market", "")
        )
        assertEquals(
            com.example.ui.components.ReceiptCategoryKey.TRANSPORT,
            com.example.ui.components.classifyReceiptExpenseCategory("Opet Petrol", "Yakıt", "")
        )
        assertEquals(
            com.example.ui.components.ReceiptCategoryKey.UTILITIES,
            com.example.ui.components.classifyReceiptExpenseCategory("İGDAŞ", "Doğalgaz faturası", "")
        )
        assertEquals(
            com.example.ui.components.ReceiptCategoryKey.DINING,
            com.example.ui.components.classifyReceiptExpenseCategory("Starbucks", "Kahve", "")
        )
        assertEquals(
            com.example.ui.components.ReceiptCategoryKey.HEALTH,
            com.example.ui.components.classifyReceiptExpenseCategory("Merkez Eczane", "İlaç", "")
        )
        assertEquals(
            com.example.ui.components.ReceiptCategoryKey.SHOPPING,
            com.example.ui.components.classifyReceiptExpenseCategory("Örnek Mağaza", "Alışveriş", "")
        )

        val up = com.example.ui.components.computePeriodDeltaSummary(1250.0, 1000.0)
        assertEquals(250.0, up.deltaAmount, 0.001)
        assertTrue(up.trendLabel.contains("+%25.0"))

        val down = com.example.ui.components.computePeriodDeltaSummary(800.0, 1000.0)
        assertTrue(down.trendLabel.contains("%20.0 azalış"))

        val flat = com.example.ui.components.computePeriodDeltaSummary(500.0, 500.0)
        assertEquals("Önceki ayla aynı", flat.trendLabel)

        val noPrev = com.example.ui.components.computePeriodDeltaSummary(300.0, 0.0)
        assertEquals("Önceki dönem kaydı yok", noPrev.trendLabel)

        assertTrue(com.example.ui.components.matchesMissingAmountFilter("", onlyMissing = true))
        assertFalse(com.example.ui.components.matchesMissingAmountFilter("120.50", onlyMissing = true))
        assertTrue(com.example.ui.components.matchesMissingAmountFilter("120.50", onlyMissing = false))
    }

    @Test
    fun filterTrashedDocuments_filtersByTurkishQueryCategoryAndExpiration() {
        val dayMs = 86_400_000L
        val nowMs = 1_767_225_600_000L
        val retentionDays = 30

        val expiringInvoice = com.example.data.DocumentWithPages(
            document = com.example.data.DocumentEntity(
                id = 1L,
                title = "İstanbul Elektrik Faturası",
                categoryKey = com.example.scanner.DocumentCategory.INVOICE.key,
                tags = "enerji,ödeme",
                deletedAt = nowMs - (28L * dayMs) // 2 days left
            ),
            pages = emptyList()
        )
        val weekContract = com.example.data.DocumentWithPages(
            document = com.example.data.DocumentEntity(
                id = 2L,
                title = "Kira Sözleşmesi",
                categoryKey = com.example.scanner.DocumentCategory.CONTRACT.key,
                tags = "konut",
                deletedAt = nowMs - (25L * dayMs) // 5 days left
            ),
            pages = emptyList()
        )
        val freshNotes = com.example.data.DocumentWithPages(
            document = com.example.data.DocumentEntity(
                id = 3L,
                title = "Toplantı Notları",
                categoryKey = com.example.scanner.DocumentCategory.NOTES.key,
                tags = "çalışma",
                deletedAt = nowMs - (3L * dayMs) // 27 days left
            ),
            pages = emptyList()
        )
        val all = listOf(expiringInvoice, weekContract, freshNotes)

        assertEquals(
            listOf(1L),
            com.example.ui.components.filterTrashedDocuments(
                docs = all,
                query = "istanbul faturasi",
                selectedCategory = com.example.scanner.DocumentCategory.ALL,
                expirationFilter = com.example.ui.components.TrashExpirationFilter.ALL,
                retentionDays = retentionDays,
                nowMs = nowMs
            ).map { it.document.id }
        )

        assertEquals(
            listOf(1L),
            com.example.ui.components.filterTrashedDocuments(
                docs = all,
                query = "",
                selectedCategory = com.example.scanner.DocumentCategory.ALL,
                expirationFilter = com.example.ui.components.TrashExpirationFilter.EXPIRING_SOON,
                retentionDays = retentionDays,
                nowMs = nowMs
            ).map { it.document.id }
        )

        assertEquals(
            listOf(1L, 2L),
            com.example.ui.components.filterTrashedDocuments(
                docs = all,
                query = "",
                selectedCategory = com.example.scanner.DocumentCategory.ALL,
                expirationFilter = com.example.ui.components.TrashExpirationFilter.THIS_WEEK,
                retentionDays = retentionDays,
                nowMs = nowMs
            ).map { it.document.id }
        )

        assertEquals(
            listOf(2L),
            com.example.ui.components.filterTrashedDocuments(
                docs = all,
                query = "sozlesme",
                selectedCategory = com.example.scanner.DocumentCategory.CONTRACT,
                expirationFilter = com.example.ui.components.TrashExpirationFilter.THIS_WEEK,
                retentionDays = retentionDays,
                nowMs = nowMs
            ).map { it.document.id }
        )
    }

    @Test
    fun computeArchiveHealthScore_handlesEmptyPerfectAndLowCoverage() {
        val empty = com.example.ui.components.computeArchiveHealthScore(
            totalDocs = 0,
            ocrReadyDocs = 0,
            categorizedDocs = 0,
            pendingDocs = 0
        )
        assertEquals(0, empty.scorePercent)
        assertEquals("Arşiv boş", empty.statusLabel)

        val perfect = com.example.ui.components.computeArchiveHealthScore(
            totalDocs = 10,
            ocrReadyDocs = 10,
            categorizedDocs = 9,
            pendingDocs = 0
        )
        assertTrue(perfect.scorePercent >= 85)
        assertEquals("Mükemmel", perfect.statusLabel)
        assertEquals(100, perfect.ocrCoveragePercent)
        assertEquals(90, perfect.categorizedPercent)

        val lowOcr = com.example.ui.components.computeArchiveHealthScore(
            totalDocs = 10,
            ocrReadyDocs = 2,
            categorizedDocs = 10,
            pendingDocs = 0
        )
        assertTrue(lowOcr.recommendation.contains("OCR"))

        val clamped = com.example.ui.components.computeArchiveHealthScore(
            totalDocs = 5,
            ocrReadyDocs = 0,
            categorizedDocs = 0,
            pendingDocs = 50
        )
        assertEquals(0, clamped.scorePercent)
        assertEquals("Düzen gerekiyor", clamped.statusLabel)
    }

    @Test
    fun formatArchiveStatsShareReport_includesSummaryHealthAndNonZeroCategories() {
        val health = com.example.ui.components.computeArchiveHealthScore(
            totalDocs = 10,
            ocrReadyDocs = 8,
            categorizedDocs = 9,
            pendingDocs = 2
        )
        val report = com.example.ui.components.formatArchiveStatsShareReport(
            totalDocs = 10,
            totalPages = 24,
            ocrReadyDocs = 8,
            pendingDocs = 2,
            totalSpendFormatted = "1.250,00 TL",
            health = health,
            categoryStats = listOf(
                com.example.scanner.ArchiveCategoryStat("Fatura", 6, 0xFF0000),
                com.example.scanner.ArchiveCategoryStat("Sözleşme", 3, 0x00FF00),
                com.example.scanner.ArchiveCategoryStat("Kimlik", 0, 0x0000FF)
            )
        )

        assertTrue(report.contains("Arşiv Sağlık Puanı: %${health.scorePercent}"))
        assertTrue(report.contains("Toplam Belge: 10 | Toplam Sayfa: 24"))
        assertTrue(report.contains("Bekleyen Belge: 2"))
        assertTrue(report.contains("1.250,00 TL"))
        assertTrue(report.contains("Fatura: 6"))
        assertTrue(report.contains("Sözleşme: 3"))
        assertFalse(report.contains("Kimlik: 0"))
    }

    @Test
    fun remindersHelpers_countsFiltersAndSnoozesAccurately() {
        val tz = java.util.TimeZone.getTimeZone("UTC")
        val cal = java.util.Calendar.getInstance(tz).apply {
            set(2026, java.util.Calendar.DECEMBER, 25, 10, 0, 0)
            set(java.util.Calendar.MILLISECOND, 0)
        }
        val nowMs = cal.timeInMillis
        val hourMs = 3_600_000L
        val dayMs = 86_400_000L

        val overdue = com.example.data.DocumentWithPages(
            document = com.example.data.DocumentEntity(
                id = 1L,
                title = "İstanbul Su Faturası",
                categoryKey = com.example.scanner.DocumentCategory.INVOICE.key,
                reminderAt = nowMs - (2L * hourMs),
                reminderNote = "Son ödeme"
            ),
            pages = emptyList()
        )
        val today = com.example.data.DocumentWithPages(
            document = com.example.data.DocumentEntity(
                id = 2L,
                title = "Sağlık Sigortası",
                categoryKey = com.example.scanner.DocumentCategory.CONTRACT.key,
                reminderAt = nowMs + (3L * hourMs),
                reminderNote = "Poliçe yenileme"
            ),
            pages = emptyList()
        )
        val upcoming = com.example.data.DocumentWithPages(
            document = com.example.data.DocumentEntity(
                id = 3L,
                title = "Kombi Garantisi",
                categoryKey = com.example.scanner.DocumentCategory.OTHER.key,
                reminderAt = nowMs + (5L * dayMs),
                reminderNote = "Servis kontrolü"
            ),
            pages = emptyList()
        )
        val all = listOf(upcoming, overdue, today)

        val counts = com.example.ui.components.computeReminderCounts(all, nowMs, tz)
        assertEquals(3, counts.total)
        assertEquals(1, counts.overdue)
        assertEquals(1, counts.today)
        assertEquals(1, counts.upcoming)

        assertEquals(
            listOf(1L),
            com.example.ui.components.filterReminders(
                all,
                query = "istanbul odeme",
                filter = com.example.ui.components.ReminderStatusFilter.OVERDUE,
                nowMs = nowMs,
                timeZone = tz
            ).map { it.document.id }
        )
        assertEquals(
            listOf(2L),
            com.example.ui.components.filterReminders(
                all,
                query = "sigortasi",
                filter = com.example.ui.components.ReminderStatusFilter.TODAY,
                nowMs = nowMs,
                timeZone = tz
            ).map { it.document.id }
        )
        assertEquals(
            listOf(3L),
            com.example.ui.components.filterReminders(
                all,
                query = "",
                filter = com.example.ui.components.ReminderStatusFilter.UPCOMING,
                nowMs = nowMs,
                timeZone = tz
            ).map { it.document.id }
        )

        // Snoozing an overdue reminder anchors from nowMs
        assertEquals(
            nowMs + dayMs,
            com.example.ui.components.computeSnoozedReminderAt(
                overdue.document.reminderAt,
                com.example.ui.components.ReminderSnoozePreset.TOMORROW,
                nowMs
            )
        )
        // Snoozing a future reminder extends its existing scheduled time
        assertEquals(
            upcoming.document.reminderAt!! + (7L * dayMs),
            com.example.ui.components.computeSnoozedReminderAt(
                upcoming.document.reminderAt,
                com.example.ui.components.ReminderSnoozePreset.NEXT_WEEK,
                nowMs
            )
        )
    }

    @Test
    fun expiryHelpers_filtersTurkishQueryAndFormatsReport() {
        val nowMs = 1_767_225_600_000L
        val dayMs = 86_400_000L
        val expiredDoc = com.example.data.DocumentWithPages(
            document = com.example.data.DocumentEntity(
                id = 10L,
                title = "Araç Kasko Poliçesi",
                categoryKey = com.example.scanner.DocumentCategory.CONTRACT.key,
                reminderAt = nowMs - (3L * dayMs),
                reminderNote = "Yenileme gerekli"
            ),
            pages = emptyList()
        )
        val criticalDoc = com.example.data.DocumentWithPages(
            document = com.example.data.DocumentEntity(
                id = 11L,
                title = "Pasaport Başvurusu",
                categoryKey = com.example.scanner.DocumentCategory.ID.key,
                reminderAt = nowMs + (12L * dayMs),
                reminderNote = "Konsolosluk randevusu"
            ),
            pages = emptyList()
        )
        val list = listOf(criticalDoc, expiredDoc)

        assertEquals(
            listOf(10L),
            com.example.ui.components.filterExpiryDocuments(list, "arac policesi").map { it.document.id }
        )
        assertEquals(
            listOf(11L),
            com.example.ui.components.filterExpiryDocuments(list, "kimlik").map { it.document.id }
        )

        val report = com.example.ui.components.formatExpirySummaryReport(
            trackedDocs = list,
            untrackedCount = 2,
            nowMs = nowMs
        )
        assertTrue(report.contains("Takipte: 2 | Süresi Dolan: 1 | ≤ 30 Gün: 1"))
        assertTrue(report.contains("Tarih Eksik Öncelikli Belge: 2"))
        assertTrue(report.contains("Araç Kasko Poliçesi"))
        assertTrue(report.contains("Pasaport Başvurusu"))
        assertTrue(report.contains("3 gün geçti"))
        assertTrue(report.contains("12 gün kaldı"))
    }

    @Test
    fun hygieneHelpers_filtersSortsAndFormatsReport() {
        val docA = com.example.scanner.DocumentSizeEntry(
            docWithPages = com.example.data.DocumentWithPages(
                document = com.example.data.DocumentEntity(
                    id = 1L,
                    title = "Büyük Sözleşme",
                    tags = "hukuk",
                    updatedAt = 100L
                ),
                pages = emptyList()
            ),
            totalBytes = 5_000_000L,
            pageCount = 4
        )
        val docB = com.example.scanner.DocumentSizeEntry(
            docWithPages = com.example.data.DocumentWithPages(
                document = com.example.data.DocumentEntity(
                    id = 2L,
                    title = "İstanbul Faturası",
                    tags = "enerji",
                    updatedAt = 300L
                ),
                pages = emptyList()
            ),
            totalBytes = 1_500_000L,
            pageCount = 12
        )
        val entries = listOf(docA, docB)

        assertEquals(
            listOf(1L, 2L),
            com.example.ui.components.filterAndSortSizeEntries(entries, "", com.example.ui.components.HygieneSortOption.SIZE_DESC).map { it.docWithPages.document.id }
        )
        assertEquals(
            listOf(2L, 1L),
            com.example.ui.components.filterAndSortSizeEntries(entries, "", com.example.ui.components.HygieneSortOption.NEWEST).map { it.docWithPages.document.id }
        )
        assertEquals(
            listOf(2L, 1L),
            com.example.ui.components.filterAndSortSizeEntries(entries, "", com.example.ui.components.HygieneSortOption.PAGES_DESC).map { it.docWithPages.document.id }
        )
        assertEquals(
            listOf(2L),
            com.example.ui.components.filterAndSortSizeEntries(entries, "istanbul faturasi", com.example.ui.components.HygieneSortOption.SIZE_DESC).map { it.docWithPages.document.id }
        )

        val dupGroups = listOf(
            com.example.scanner.DuplicateDocumentGroup(
                id = "g1",
                reason = "Aynı başlık",
                documents = listOf(docB),
                potentialSavingsBytes = 500_000L
            ),
            com.example.scanner.DuplicateDocumentGroup(
                id = "g2",
                reason = "Benzer boyut",
                documents = listOf(docA),
                potentialSavingsBytes = 200_000L
            )
        )
        assertEquals(
            listOf("g1"),
            com.example.ui.components.filterDuplicateGroups(dupGroups, "istanbul").map { it.id }
        )

        val report = com.example.ui.components.formatStorageHygieneReport(
            report = com.example.scanner.StorageHygieneReport(
                totalArchiveBytes = 6_500_000L,
                duplicateGroups = dupGroups,
                largestDocuments = entries,
                totalPotentialSavingsBytes = 700_000L
            ),
            tempSummary = com.example.scanner.TempCleanupSummary(
                exportBytes = 1024L,
                exportFileCount = 2,
                tempBytes = 2048L,
                tempFileCount = 3
            )
        )
        assertTrue(report.contains("Yinelenen Grup Sayısı: 2"))
        assertTrue(report.contains("Büyük Sözleşme (4 sayfa)"))
        assertTrue(report.contains("PDF / Çıktı"))
    }

    @Test
    fun deadlineHelpers_filtersByUrgencyAndQueryAndFormatsReport() {
        val events = listOf(
            com.example.scanner.AiExtractedDeadline(
                title = "Elektrik Ödemesi",
                eventType = com.example.scanner.DeadlineEventType.PAYMENT,
                dateIso = "2026-12-30",
                notes = "Otomatik ödeme kontrolü"
            ),
            com.example.scanner.AiExtractedDeadline(
                title = "Doktor Randevusu",
                eventType = com.example.scanner.DeadlineEventType.APPOINTMENT,
                dateIso = "2027-01-15",
                timeText = "10:30"
            ),
            com.example.scanner.AiExtractedDeadline(
                title = "Pasaport Bitiş",
                eventType = com.example.scanner.DeadlineEventType.EXPIRY,
                dateIso = "2027-03-01"
            )
        )

        assertEquals(
            2,
            com.example.ui.components.filterDeadlineEvents(
                events,
                query = "",
                urgency = com.example.ui.components.DeadlineUrgencyFilter.CRITICAL
            ).size
        )
        assertEquals(
            listOf("Doktor Randevusu"),
            com.example.ui.components.filterDeadlineEvents(
                events,
                query = "randevu",
                urgency = com.example.ui.components.DeadlineUrgencyFilter.UPCOMING
            ).map { it.title }
        )
        assertEquals(
            listOf("Elektrik Ödemesi"),
            com.example.ui.components.filterDeadlineEvents(
                events,
                query = "odeme otomatik",
                urgency = com.example.ui.components.DeadlineUrgencyFilter.ALL
            ).map { it.title }
        )

        val summary = com.example.ui.components.formatDeadlinesSummaryReport("Fatura Dosyası", events)
        assertTrue(summary.contains("Belge: Fatura Dosyası"))
        assertTrue(summary.contains("Toplam Tarih: 3 | Kritik: 2"))
        assertTrue(summary.contains("Elektrik Ödemesi"))
        assertTrue(summary.contains("10:30"))
    }

    @Test
    fun contactsHelpers_filtersSortsAndFormatsDirectorySummary() {
        val c1 = com.example.scanner.SavedContactRecord(
            id = "1",
            fullName = "Zeynep Yılmaz",
            company = "Anadolu Teknoloji",
            role = "Müdür",
            phone = "0532 111 22 33",
            email = "zeynep@anadolu.test",
            createdAt = 100L
        )
        val c2 = com.example.scanner.SavedContactRecord(
            id = "2",
            fullName = "Ahmet Demir",
            company = "",
            phone = "0533 444 55 66",
            email = "",
            createdAt = 300L
        )
        val c3 = com.example.scanner.SavedContactRecord(
            id = "3",
            fullName = "İpek Kaya",
            company = "Beta Finans",
            phone = "",
            email = "ipek@beta.test",
            createdAt = 200L
        )
        val all = listOf(c1, c2, c3)

        assertEquals(
            listOf("2", "3", "1"),
            com.example.ui.components.filterAndSortContacts(
                all, "", com.example.ui.components.ContactQuickFilter.ALL, com.example.ui.components.ContactSortOption.NEWEST
            ).map { it.id }
        )
        assertEquals(
            listOf("2", "3", "1"),
            com.example.ui.components.filterAndSortContacts(
                all, "", com.example.ui.components.ContactQuickFilter.ALL, com.example.ui.components.ContactSortOption.NAME_AZ
            ).map { it.id }
        )
        assertEquals(
            listOf("1", "3", "2"),
            com.example.ui.components.filterAndSortContacts(
                all, "", com.example.ui.components.ContactQuickFilter.ALL, com.example.ui.components.ContactSortOption.COMPANY
            ).map { it.id }
        )
        assertEquals(
            listOf("2", "1"),
            com.example.ui.components.filterAndSortContacts(
                all, "", com.example.ui.components.ContactQuickFilter.WITH_PHONE, com.example.ui.components.ContactSortOption.NEWEST
            ).map { it.id }
        )
        assertEquals(
            listOf("3"),
            com.example.ui.components.filterAndSortContacts(
                all, "ipek beta", com.example.ui.components.ContactQuickFilter.WITH_EMAIL, com.example.ui.components.ContactSortOption.NAME_AZ
            ).map { it.id }
        )

        val summary = com.example.ui.components.formatContactsDirectorySummary(listOf(c1, c2))
        assertTrue(summary.contains("(2 kişi)"))
        assertTrue(summary.contains("Zeynep Yılmaz | Anadolu Teknoloji | Müdür | Tel: 0532 111 22 33 | E-posta: zeynep@anadolu.test"))
        assertTrue(summary.contains("Ahmet Demir | Tel: 0533 444 55 66"))
    }

    @Test
    fun warrantyHelpers_filtersTurkishTextAndComputesStepProgress() {
        val steps = listOf("Faturayı hazırlayın", "Yetkili servise başvurun", "Onarım fişini saklayın")
        assertEquals(listOf("Faturayı hazırlayın"), com.example.ui.components.filterWarrantyItems(steps, "faturayi"))
        assertEquals(listOf("Onarım fişini saklayın"), com.example.ui.components.filterWarrantyItems(steps, "onarim fisi"))
        assertTrue(com.example.ui.components.matchesWarrantyText("Sıvı teması garanti dışıdır.", "sivi temasi"))
        assertFalse(com.example.ui.components.matchesWarrantyText("Sıvı teması garanti dışıdır.", "batarya"))

        val emptyProgress = com.example.ui.components.computeWarrantyStepProgress(0, setOf(0, 1))
        assertEquals(0, emptyProgress.completedCount)
        assertEquals("%0", emptyProgress.percentLabel)

        val partial = com.example.ui.components.computeWarrantyStepProgress(4, setOf(0, 2, 99))
        assertEquals(2, partial.completedCount)
        assertEquals(4, partial.totalCount)
        assertEquals(0.5f, partial.progressFraction, 0.001f)
        assertEquals("%50", partial.percentLabel)
    }

    @Test
    fun inventoryHelpers_parsesPricesDatesFiltersSortsAndFormatsSummary() {
        assertEquals(18500.0, com.example.ui.components.parseInventoryPriceValue("18.500 TL"), 0.01)
        assertEquals(1250.50, com.example.ui.components.parseInventoryPriceValue("1.250,50 ₺"), 0.01)
        assertEquals(1250.50, com.example.ui.components.parseInventoryPriceValue("1,250.50 USD"), 0.01)
        assertEquals(0.0, com.example.ui.components.parseInventoryPriceValue("bilinmiyor"), 0.01)

        val nowMs = java.text.SimpleDateFormat("yyyy-MM-dd HH:mm", java.util.Locale.ROOT)
            .parse("2026-06-15 12:00")!!.time

        val expiredDate = "2026-06-01"
        val expiringSoonDate = "15.08.2026"
        val farFutureDate = "20/12/2027"
        assertTrue(com.example.ui.components.parseInventoryDateMs(expiredDate) != null)
        assertTrue(com.example.ui.components.parseInventoryDateMs(expiringSoonDate) != null)
        assertTrue(com.example.ui.components.parseInventoryDateMs(farFutureDate) != null)
        assertEquals(null, com.example.ui.components.parseInventoryDateMs("32.13.2026"))

        val item1 = com.example.scanner.InventoryItem(
            id = "i1",
            name = "Buzdolabı",
            brandModel = "Bosch Serie 6",
            serialNumber = "SN-100",
            warrantyEndDate = expiredDate,
            priceText = "24.000 TL",
            location = "Ev",
            createdAt = 100L
        )
        val item2 = com.example.scanner.InventoryItem(
            id = "i2",
            name = "Dizüstü Bilgisayar",
            brandModel = "ThinkPad X1",
            serialNumber = "SN-200",
            warrantyEndDate = expiringSoonDate,
            priceText = "48.500,50 TL",
            location = "Ofis",
            createdAt = 300L
        )
        val item3 = com.example.scanner.InventoryItem(
            id = "i3",
            name = "Kahve Makinesi",
            brandModel = "DeLonghi",
            serialNumber = "SN-300",
            warrantyEndDate = farFutureDate,
            priceText = "12.000 TL",
            location = "Ev",
            createdAt = 200L
        )
        val all = listOf(item1, item2, item3)

        assertEquals(
            listOf("i2", "i3", "i1"),
            com.example.ui.components.filterAndSortInventory(
                all, "", "Tümü",
                com.example.ui.components.InventoryWarrantyFilter.ALL,
                com.example.ui.components.InventorySortOption.NEWEST,
                nowMs
            ).map { it.id }
        )
        assertEquals(
            listOf("i2", "i1", "i3"),
            com.example.ui.components.filterAndSortInventory(
                all, "", "Tümü",
                com.example.ui.components.InventoryWarrantyFilter.ALL,
                com.example.ui.components.InventorySortOption.VALUE_DESC,
                nowMs
            ).map { it.id }
        )
        assertEquals(
            listOf("i1", "i2", "i3"),
            com.example.ui.components.filterAndSortInventory(
                all, "", "Tümü",
                com.example.ui.components.InventoryWarrantyFilter.ALL,
                com.example.ui.components.InventorySortOption.NAME_AZ,
                nowMs
            ).map { it.id }
        )
        assertEquals(
            listOf("i1"),
            com.example.ui.components.filterAndSortInventory(
                all, "", "Tümü",
                com.example.ui.components.InventoryWarrantyFilter.EXPIRED,
                com.example.ui.components.InventorySortOption.NEWEST,
                nowMs
            ).map { it.id }
        )
        assertEquals(
            listOf("i2"),
            com.example.ui.components.filterAndSortInventory(
                all, "dizustu", "Ofis",
                com.example.ui.components.InventoryWarrantyFilter.EXPIRING_SOON,
                com.example.ui.components.InventorySortOption.NEWEST,
                nowMs
            ).map { it.id }
        )

        val summary = com.example.ui.components.formatInventorySummaryReport(listOf(item1, item2))
        assertTrue(summary.contains("(2 kayıt)"))
        assertTrue(summary.contains("72.500,5 TL"))
        assertTrue(summary.contains("Buzdolabı | Bosch Serie 6 | Ev | Seri: SN-100"))
        assertTrue(summary.contains("Dizüstü Bilgisayar | ThinkPad X1 | Ofis"))
    }

    @Test
    fun timelineHelpers_filtersTurkishQuerySortsChronologicallyAndFormatsSummary() {
        assertTrue(
            com.example.ui.components.matchesTimelineQuery(
                title = "Şirket Elektrik Faturası",
                tags = "enerji,ofis",
                merchant = "CK Boğaziçi",
                extractedText = "Son ödeme tarihi 25 Ekim",
                query = "sirket faturasi bogazici"
            )
        )
        assertFalse(
            com.example.ui.components.matchesTimelineQuery(
                title = "Şirket Elektrik Faturası",
                tags = "enerji",
                merchant = "CK Boğaziçi",
                extractedText = "",
                query = "doğalgaz"
            )
        )

        val d1 = com.example.data.DocumentWithPages(
            document = com.example.data.DocumentEntity(id = 1L, title = "Eski Belge", createdAt = 1000L),
            pages = emptyList()
        )
        val d2 = com.example.data.DocumentWithPages(
            document = com.example.data.DocumentEntity(id = 2L, title = "Yeni Belge", createdAt = 3000L),
            pages = emptyList()
        )
        val d3 = com.example.data.DocumentWithPages(
            document = com.example.data.DocumentEntity(id = 3L, title = "Orta Belge", createdAt = 2000L),
            pages = emptyList()
        )

        assertEquals(
            listOf(2L, 3L, 1L),
            com.example.ui.components.sortTimelineDocuments(
                listOf(d1, d2, d3),
                com.example.ui.components.TimelineSortOrder.NEWEST
            ).map { it.document.id }
        )
        assertEquals(
            listOf(1L, 3L, 2L),
            com.example.ui.components.sortTimelineDocuments(
                listOf(d1, d2, d3),
                com.example.ui.components.TimelineSortOrder.OLDEST
            ).map { it.document.id }
        )

        val summary = com.example.ui.components.formatTimelinePeriodSummary(
            totalDocs = 5,
            totalPages = 14,
            monthCount = 2,
            monthLabels = listOf("Haziran 2026 (3)", "Mayıs 2026 (2)"),
            sortOrder = com.example.ui.components.TimelineSortOrder.OLDEST,
            generatedAtMs = 0L
        )
        assertTrue(summary.contains("Zaman Çizelgesi Dönem Özeti"))
        assertTrue(summary.contains("Sıralama: En Eski"))
        assertTrue(summary.contains("Toplam: 5 belge • 14 sayfa • 2 ay"))
        assertTrue(summary.contains("Haziran 2026 (3), Mayıs 2026 (2)"))
    }

    @Test
    fun edgeDetector_detectsBrightDarkReceiptAndRejectsFlatOrInvalidQuads() {
        val w = 160
        val h = 200

        // 1. Bright A4 sheet on dark desk
        val brightOnDark = FloatArray(w * h) { i ->
            val x = i % w
            val y = i / w
            if (x in 24..136 && y in 26..174) 235f else 55f
        }
        val brightRes = com.example.scanner.DocumentEdgeDetector.detectFromLuminanceGrid(brightOnDark, w, h)
        assertTrue(brightRes.detected)
        assertTrue(com.example.scanner.DocumentEdgeDetector.isValidConvexQuad(brightRes.quad))
        assertTrue(brightRes.quad.topLeft.x in 0.10f..0.22f)
        assertTrue(brightRes.quad.bottomRight.x in 0.78f..0.90f)

        // 2. Dark cover/ID on light desk (inverted contrast)
        val darkOnBright = FloatArray(w * h) { i ->
            val x = i % w
            val y = i / w
            if (x in 28..132 && y in 44..156) 45f else 225f
        }
        val darkRes = com.example.scanner.DocumentEdgeDetector.detectFromLuminanceGrid(darkOnBright, w, h)
        assertTrue(darkRes.detected)
        assertTrue(com.example.scanner.DocumentEdgeDetector.isValidConvexQuad(darkRes.quad))
        assertTrue(darkRes.quad.topLeft.y in 0.17f..0.27f)
        assertTrue(darkRes.quad.bottomRight.y in 0.73f..0.83f)

        // 3. Tall narrow receipt (~28% width)
        val receipt = FloatArray(w * h) { i ->
            val x = i % w
            val y = i / w
            if (x in 58..102 && y in 18..182) 240f else 48f
        }
        val receiptRes = com.example.scanner.DocumentEdgeDetector.detectFromLuminanceGrid(receipt, w, h)
        assertTrue(receiptRes.detected)
        assertTrue(com.example.scanner.DocumentEdgeDetector.isValidConvexQuad(receiptRes.quad))

        // 4. Flat featureless background should not falsely trigger detection
        val flat = FloatArray(w * h) { 128f }
        val flatRes = com.example.scanner.DocumentEdgeDetector.detectFromLuminanceGrid(flat, w, h)
        assertFalse(flatRes.detected)

        // 5. Self-intersecting bowtie quad must be rejected
        val bowtie = com.example.scanner.DocumentQuad(
            topLeft = com.example.scanner.NormPoint(0.1f, 0.1f),
            topRight = com.example.scanner.NormPoint(0.9f, 0.9f),
            bottomRight = com.example.scanner.NormPoint(0.9f, 0.1f),
            bottomLeft = com.example.scanner.NormPoint(0.1f, 0.9f)
        )
        assertFalse(com.example.scanner.DocumentEdgeDetector.isValidConvexQuad(bowtie))

        // 6. Upgraded ScanQuality presets
        assertTrue(com.example.scanner.ScanQuality.HIGH.maxDimPx >= 3000)
        assertTrue(com.example.scanner.ScanQuality.HIGH.jpegQuality >= 95)
        assertTrue(com.example.scanner.ScanQuality.MEDIUM.maxDimPx >= 2200)
        assertTrue(com.example.scanner.ScanQuality.COMPACT.maxDimPx >= 1600)
    }

    @Test
    fun ocrSearchHelpers_cyclesMatchesExtractsLinesAndHighlightsActiveSpan() {
        val sample = """
            Fatura No: 2026-0412
            Satıcı: Güneş Kırtasiye A.Ş.
            Toplam Tutar: 1.250,00 TL
            Kırtasiye ürünleri için düzenlenmiştir.
            
            Ödeme Şekli: Kredi Kartı
        """.trimIndent()

        // 1. Turkish-folded match cycling (wrap-around forward & backward)
        assertEquals(-1, com.example.ui.components.stepOcrMatchIndex(0, 0, 1))
        assertEquals(1, com.example.ui.components.stepOcrMatchIndex(0, 3, 1))
        assertEquals(0, com.example.ui.components.stepOcrMatchIndex(2, 3, 1))
        assertEquals(2, com.example.ui.components.stepOcrMatchIndex(0, 3, -1))
        assertEquals(1, com.example.ui.components.stepOcrMatchIndex(2, 3, -1))

        // 2. Turkish diacritic/case-insensitive line extraction & formatting for copy
        val matchingLines = com.example.ui.components.extractMatchingOcrLines(sample, "kirtasiye")
        assertEquals(2, matchingLines.size)
        assertTrue(matchingLines[0].contains("Güneş Kırtasiye"))
        assertTrue(matchingLines[1].contains("Kırtasiye ürünleri"))
        assertEquals(
            matchingLines.joinToString("\n"),
            com.example.ui.components.formatMatchingOcrLinesForCopy(sample, "kirtasiye")
        )
        assertTrue(com.example.ui.components.extractMatchingOcrLines(sample, "   ").isEmpty())
        assertTrue(com.example.ui.components.extractMatchingOcrLines(sample, "bulunamadi").isEmpty())

        // 3. Active match line extraction
        val ranges = com.example.ui.components.findTurkishMatchRanges(sample, "kirtasiye")
        assertEquals(2, ranges.size)
        assertEquals("Satıcı: Güneş Kırtasiye A.Ş.", com.example.ui.components.extractActiveOcrMatchLine(sample, ranges[0]))
        assertEquals("Kırtasiye ürünleri için düzenlenmiştir.", com.example.ui.components.extractActiveOcrMatchLine(sample, ranges[1]))
        assertEquals("", com.example.ui.components.extractActiveOcrMatchLine(sample, null))

        // 4. Highlighted AnnotatedString applies distinct active vs inactive styles
        val activeBg = androidx.compose.ui.graphics.Color.Red
        val activeFg = androidx.compose.ui.graphics.Color.White
        val matchBg = androidx.compose.ui.graphics.Color.Yellow
        val matchFg = androidx.compose.ui.graphics.Color.Black
        val highlighted = com.example.ui.components.buildOcrSearchHighlightedText(
            text = sample,
            matchRanges = ranges,
            activeIndex = 1,
            activeBg = activeBg,
            activeFg = activeFg,
            matchBg = matchBg,
            matchFg = matchFg
        )
        assertEquals(sample, highlighted.text)
        assertEquals(2, highlighted.spanStyles.size)
        assertEquals(matchBg, highlighted.spanStyles[0].item.background)
        assertEquals(activeBg, highlighted.spanStyles[1].item.background)
        assertEquals(activeFg, highlighted.spanStyles[1].item.color)
    }

    @Test
    fun contractAnalysisHelpers_filtersRiskSearchesTurkishAndFormatsHighRiskCopy() {
        val clauses = listOf(
            com.example.scanner.AiContractClause(
                title = "Cezai Şart ve Gecikme Faizi",
                severity = com.example.scanner.ContractClauseSeverity.CRITICAL,
                excerpt = "Ödeme gecikmesinde günlük %2 ceza uygulanır.",
                explanation = "Yüksek oranlı gecikme cezası mali risk doğurur.",
                recommendation = "Yıllık üst sınır eklenmesini isteyin."
            ),
            com.example.scanner.AiContractClause(
                title = "Otomatik Yenileme Süresi",
                severity = com.example.scanner.ContractClauseSeverity.WARNING,
                excerpt = "30 gün önceden bildirilmezse 1 yıl uzar.",
                explanation = "Bildirim süresi kaçırılabilir.",
                recommendation = "Bildirim süresini 15 güne indirin."
            ),
            com.example.scanner.AiContractClause(
                title = "Yetkili Mahkeme ve İcra",
                severity = com.example.scanner.ContractClauseSeverity.INFO,
                excerpt = "İstanbul Çağlayan Mahkemeleri yetkilidir.",
                explanation = "Standart yetki şartıdır.",
                recommendation = "Ek işlem gerekmez."
            ),
            com.example.scanner.AiContractClause(
                title = "Tek Taraflı Fesih Hakkı",
                severity = com.example.scanner.ContractClauseSeverity.CRITICAL,
                excerpt = "Şirket dilediği zaman sözleşmeyi feshedebilir.",
                explanation = "Müşteri aleyhine dengesiz fesih koşulu.",
                recommendation = "En az 30 gün yazılı ihbar süresi ekleyin."
            )
        )

        val counts = com.example.ui.components.computeContractSeverityCounts(clauses)
        assertEquals(4, counts.total)
        assertEquals(2, counts.critical)
        assertEquals(1, counts.warning)
        assertEquals(1, counts.info)

        // Risk filter preserves original indices for revision draft mapping
        val criticalOnly = com.example.ui.components.filterContractClauses(
            clauses,
            com.example.ui.components.ContractClauseFilter.CRITICAL,
            ""
        )
        assertEquals(listOf(0, 3), criticalOnly.map { it.originalIndex })

        // Turkish diacritic- and case-insensitive search across title/excerpt/explanation/recommendation
        val searchRes = com.example.ui.components.filterContractClauses(
            clauses,
            com.example.ui.components.ContractClauseFilter.ALL,
            "caglayan"
        )
        assertEquals(1, searchRes.size)
        assertEquals(2, searchRes[0].originalIndex)

        val combined = com.example.ui.components.filterContractClauses(
            clauses,
            com.example.ui.components.ContractClauseFilter.CRITICAL,
            "fesih"
        )
        assertEquals(1, combined.size)
        assertEquals(3, combined[0].originalIndex)

        val highRiskCopy = com.example.ui.components.formatHighRiskClausesForCopy("Kira Sözleşmesi", clauses)
        assertTrue(highRiskCopy.contains("Kritik Riskli Sözleşme Maddeleri — Kira Sözleşmesi (2)"))
        assertTrue(highRiskCopy.contains("Cezai Şart"))
        assertTrue(highRiskCopy.contains("Tek Taraflı Fesih Hakkı"))
        assertFalse(highRiskCopy.contains("Otomatik Yenileme"))

        assertEquals(
            "",
            com.example.ui.components.formatHighRiskClausesForCopy(
                "Boş Risk",
                listOf(clauses[2])
            )
        )
    }

    @Test
    fun edgeAndEnhanceHelpers_otsuSmoothQuadAndShadowDetection() {
        // 1. Otsu threshold separates bimodal dark-desk (~50) vs bright-paper (~220) luminance cleanly
        val bimodal = FloatArray(400) { idx -> if (idx < 200) 50f else 220f }
        val otsu = com.example.scanner.DocumentEdgeDetector.computeOtsuThreshold(bimodal)
        assertTrue("Otsu threshold ($otsu) should lie between 50 and 220", otsu in 50f..220f)
        assertEquals(128f, com.example.scanner.DocumentEdgeDetector.computeOtsuThreshold(FloatArray(0)))

        // 2. Quad exponential smoothing stabilizes jitter and preserves bounds
        val prev = com.example.scanner.DocumentQuad(
            topLeft = com.example.scanner.NormPoint(0.10f, 0.10f),
            topRight = com.example.scanner.NormPoint(0.90f, 0.10f),
            bottomRight = com.example.scanner.NormPoint(0.90f, 0.90f),
            bottomLeft = com.example.scanner.NormPoint(0.10f, 0.90f)
        )
        val curr = com.example.scanner.DocumentQuad(
            topLeft = com.example.scanner.NormPoint(0.20f, 0.20f),
            topRight = com.example.scanner.NormPoint(0.80f, 0.20f),
            bottomRight = com.example.scanner.NormPoint(0.80f, 0.80f),
            bottomLeft = com.example.scanner.NormPoint(0.20f, 0.80f)
        )
        val smoothed = com.example.scanner.DocumentEdgeDetector.smoothQuad(prev, curr, alpha = 0.5f)
        assertEquals(0.15f, smoothed.topLeft.x, 0.001f)
        assertEquals(0.85f, smoothed.bottomRight.y, 0.001f)
        assertEquals(curr, com.example.scanner.DocumentEdgeDetector.smoothQuad(null, curr))

        // 3. Quad coverage percentage calculation
        assertEquals(64, com.example.scanner.DocumentEdgeDetector.quadCoveragePercent(prev))
        assertEquals(36, com.example.scanner.DocumentEdgeDetector.quadCoveragePercent(curr))

        // 4. Shadow cleanup trigger detects uneven lighting & dark pages while skipping clean bright ones
        assertFalse(com.example.scanner.DocumentImageProcessor.shouldApplyShadowCleanup(listOf(218f, 222f, 220f, 215f)))
        assertTrue(com.example.scanner.DocumentImageProcessor.shouldApplyShadowCleanup(listOf(225f, 220f, 185f, 210f)))
        assertTrue(com.example.scanner.DocumentImageProcessor.shouldApplyShadowCleanup(listOf(165f, 168f, 166f, 164f)))
        assertFalse(com.example.scanner.DocumentImageProcessor.shouldApplyShadowCleanup(emptyList()))
    }

    @Test
    fun cardAndPdfHelpers_validatesAndFormatsBusinessCard() {
        val emptyDraft = com.example.scanner.AiBusinessCardData()
        val emptyWarnings = com.example.ui.components.validateBusinessCardDraft(emptyDraft)
        assertEquals(2, emptyWarnings.size)
        assertEquals("", com.example.ui.components.formatBusinessCardForCopy(emptyDraft))

        val malformedDraft = com.example.scanner.AiBusinessCardData(
            fullName = "Ayşe Yılmaz",
            phone = "1234",
            secondaryPhone = "555",
            email = "ayse.invalid"
        )
        val malformedWarnings = com.example.ui.components.validateBusinessCardDraft(malformedDraft)
        assertEquals(3, malformedWarnings.size)
        assertTrue(malformedWarnings.any { it.contains("Telefon numarası eksik") })
        assertTrue(malformedWarnings.any { it.contains("İkinci telefon") })
        assertTrue(malformedWarnings.any { it.contains("E-posta adresi") })

        val validDraft = com.example.scanner.AiBusinessCardData(
            fullName = "Mehmet Demir",
            company = "Demir Teknoloji",
            jobTitle = "Ürün Müdürü",
            phone = "+90 555 123 45 67",
            email = "mehmet@demir.com.tr",
            address = "İstanbul"
        )
        assertTrue(com.example.ui.components.validateBusinessCardDraft(validDraft).isEmpty())
        val copyText = com.example.ui.components.formatBusinessCardForCopy(validDraft)
        assertTrue(copyText.contains("Ad Soyad: Mehmet Demir"))
        assertTrue(copyText.contains("Şirket: Demir Teknoloji"))
        assertTrue(copyText.contains("Telefon: +90 555 123 45 67"))
        assertTrue(copyText.contains("E-posta: mehmet@demir.com.tr"))
        assertFalse(copyText.contains("Web:"))
    }

    @Test
    fun cardAndPdfHelpers_computesCompressionStatsTipsAndSummary() {
        val mb = 1024L * 1024L
        val shrunk = com.example.ui.components.computePdfCompressionStats(
            originalBytes = 10L * mb,
            compressedBytes = 4L * mb,
            targetPreset = com.example.scanner.PdfTargetSizePreset.UNDER_5_MB,
            customTargetMb = 5.0f
        )
        assertTrue(shrunk.didShrink)
        assertEquals(60, shrunk.savedPercent)
        assertEquals(true, shrunk.metTarget)
        assertEquals("-%60 küçüldü", shrunk.statusBadge)

        val missedTarget = com.example.ui.components.computePdfCompressionStats(
            originalBytes = 6L * mb,
            compressedBytes = 6L * mb,
            targetPreset = com.example.scanner.PdfTargetSizePreset.UNDER_2_MB,
            customTargetMb = 2.0f
        )
        assertFalse(missedTarget.didShrink)
        assertEquals(0, missedTarget.savedPercent)
        assertEquals(false, missedTarget.metTarget)
        assertEquals("Boyut değişmedi", missedTarget.statusBadge)

        val tipAlreadySmall = com.example.ui.components.recommendPdfCompressionTip(
            originalBytes = 1L * mb,
            targetPreset = com.example.scanner.PdfTargetSizePreset.UNDER_5_MB,
            customTargetMb = 5.0f,
            grayscale = false
        )
        assertTrue(tipAlreadySmall.contains("Serbest Kalite"))

        val tipLargeFree = com.example.ui.components.recommendPdfCompressionTip(
            originalBytes = 12L * mb,
            targetPreset = com.example.scanner.PdfTargetSizePreset.NONE,
            customTargetMb = 0f,
            grayscale = false
        )
        assertTrue(tipLargeFree.contains("5 MB Altı"))

        val summary = com.example.ui.components.formatPdfCompressionSummary(
            displayName = "Sozlesme.pdf",
            pageCount = 8,
            originalBytes = 10L * mb,
            compressedBytes = 4L * mb,
            targetPreset = com.example.scanner.PdfTargetSizePreset.UNDER_5_MB,
            customTargetMb = 5.0f,
            appliedQuality = 72
        )
        assertTrue(summary.contains("Sozlesme.pdf"))
        assertTrue(summary.contains("Sayfa sayısı: 8"))
        assertTrue(summary.contains("(%60)"))
        assertTrue(summary.contains("Hedef tutturuldu"))
        assertTrue(summary.contains("Uygulanan kalite: %72"))
    }

    @Test
    fun receiptAndMeetingHelpers_budgetAlertsSearchAndSummary() {
        val noBudget = com.example.ui.components.evaluateReceiptBudgetAlert(
            currentMonthSpend = 500.0,
            budgetTarget = 0.0,
            currency = "TL"
        )
        assertEquals(com.example.ui.components.ReceiptBudgetAlertLevel.NONE, noBudget.level)

        val under = com.example.ui.components.evaluateReceiptBudgetAlert(
            currentMonthSpend = 500.0,
            budgetTarget = 1000.0,
            currency = "TL"
        )
        assertEquals(com.example.ui.components.ReceiptBudgetAlertLevel.NONE, under.level)
        assertEquals(50, under.percentUsed)

        val approaching = com.example.ui.components.evaluateReceiptBudgetAlert(
            currentMonthSpend = 850.0,
            budgetTarget = 1000.0,
            currency = "TL"
        )
        assertEquals(com.example.ui.components.ReceiptBudgetAlertLevel.APPROACHING, approaching.level)
        assertTrue(approaching.message.contains("85"))

        val exceeded = com.example.ui.components.evaluateReceiptBudgetAlert(
            currentMonthSpend = 1250.0,
            budgetTarget = 1000.0,
            currency = "TL"
        )
        assertEquals(com.example.ui.components.ReceiptBudgetAlertLevel.EXCEEDED, exceeded.level)
        assertTrue(exceeded.message.contains("125"))

        assertTrue(
            com.example.ui.components.matchesReceiptSearchQuery(
                query = "sirket ig",
                title = "ŞİRKET İĞNE FATURASI",
                merchant = "ABC Kırtasiye",
                tags = "ofis",
                categoryLabel = "Alışveriş"
            )
        )
        assertFalse(
            com.example.ui.components.matchesReceiptSearchQuery(
                query = "eczane",
                title = "Market Fişi",
                merchant = "BİM",
                tags = "gıda",
                categoryLabel = "Market & Gıda"
            )
        )

        val report = com.example.ui.components.formatReceiptReportSummary(
            currency = "TL",
            docCount = 4,
            totalAmount = 1250.0,
            totalVat = 208.33,
            filterSummary = "Bu Ay",
            topCategoryLabel = "Market & Gıda",
            budgetAlert = exceeded
        )
        assertTrue(report.contains("Harcama Raporu Özeti (TL)"))
        assertTrue(report.contains("Belge sayısı: 4"))
        assertTrue(report.contains("Market & Gıda"))
        assertTrue(report.contains("Bütçe uyarısı:"))
    }

    @Test
    fun receiptAndMeetingHelpers_extractsAndFormatsOpenMeetingActions() {
        val actions = listOf(
            com.example.scanner.MeetingActionItem("Teklifi gönder", "Ayşe", "15 Ocak"),
            com.example.scanner.MeetingActionItem("Bütçeyi onayla", "Mehmet", ""),
            com.example.scanner.MeetingActionItem("Sunumu güncelle", "", "20 Ocak")
        )
        val completed = setOf(1)

        val pending = com.example.ui.components.extractPendingMeetingActions(actions, completed)
        assertEquals(2, pending.size)
        assertEquals("Teklifi gönder", pending[0].task)
        assertEquals("Sunumu güncelle", pending[1].task)

        val copyText = com.example.ui.components.formatPendingMeetingActionsForCopy(
            meetingTitle = "Haftalık Planlama",
            items = actions,
            completedIndices = completed
        )
        assertTrue(copyText.contains("Açık Görevler — Haftalık Planlama (2)"))
        assertTrue(copyText.contains("1. Teklifi gönder (Sorumlu: Ayşe • Tarih: 15 Ocak)"))
        assertTrue(copyText.contains("2. Sunumu güncelle (Tarih: 20 Ocak)"))
        assertFalse(copyText.contains("Bütçeyi onayla"))

        assertEquals(
            "",
            com.example.ui.components.formatPendingMeetingActionsForCopy(
                meetingTitle = "Biten Toplantı",
                items = actions,
                completedIndices = setOf(0, 1, 2)
            )
        )

        val quickShare = com.example.ui.components.formatMeetingQuickShareSummary(
            meetingTitle = "Haftalık Planlama",
            summary = "Q1 hedefleri netleşti.",
            items = actions,
            completedIndices = completed
        )
        assertTrue(quickShare.contains("Haftalık Planlama"))
        assertTrue(quickShare.contains("Q1 hedefleri netleşti."))
        assertTrue(quickShare.contains("Teklifi gönder"))
    }

    @Test
    fun enhancePresets_bwHighContrastAndCustomPresetCodec() {
        // 1. High-contrast B&W retains slightly fainter ink strokes while keeping bright paper white
        assertFalse(com.example.scanner.DocumentImageProcessor.computeBwInkDecision(192, 220f, highContrast = false))
        assertTrue(com.example.scanner.DocumentImageProcessor.computeBwInkDecision(192, 220f, highContrast = true))
        assertFalse(com.example.scanner.DocumentImageProcessor.computeBwInkDecision(215, 225f, highContrast = true))

        // 2. ScanFilter badge labels
        assertEquals("Sihirli Renk", com.example.ui.components.formatScanFilterBadge("MAGIC_COLOR"))
        assertEquals("S/B+", com.example.ui.components.formatScanFilterBadge("BW_HIGH_CONTRAST"))
        assertEquals("Gri Ton", com.example.ui.components.formatScanFilterBadge("GRAY"))

        // 3. Upsert clamps out-of-range values and deduplicates case-insensitively (Turkish-aware)
        var counter = 0
        val created = com.example.ui.components.upsertCustomEnhancePreset(
            existing = emptyList(),
            name = "  Fiş   Net  ",
            filter = com.example.scanner.ScanFilter.MAGIC_COLOR,
            brightness = 0.8f,
            contrast = 2.0f,
            shadowCleanEnabled = true,
            idProvider = { "p_${++counter}" }
        )
        assertEquals(1, created.size)
        assertEquals("Fiş Net", created[0].name)
        assertEquals(0.35f, created[0].brightness, 0.001f)
        assertEquals(1.55f, created[0].contrast, 0.001f)

        val updated = com.example.ui.components.upsertCustomEnhancePreset(
            existing = created,
            name = "fiş net",
            filter = com.example.scanner.ScanFilter.BW_HIGH_CONTRAST,
            brightness = 0.05f,
            contrast = 1.15f,
            shadowCleanEnabled = false,
            idProvider = { "p_${++counter}" }
        )
        assertEquals(1, updated.size)
        assertEquals("p_1", updated[0].id)
        assertEquals(com.example.scanner.ScanFilter.BW_HIGH_CONTRAST, updated[0].filter)

        // 4. Encode / decode round-trip
        val encoded = com.example.ui.components.encodeCustomEnhancePresets(updated)
        val decoded = com.example.ui.components.decodeCustomEnhancePresets(encoded)
        assertEquals(1, decoded.size)
        assertEquals(updated[0].id, decoded[0].id)
        assertEquals(updated[0].filter, decoded[0].filter)
        assertEquals(updated[0].brightness, decoded[0].brightness, 0.002f)
        assertEquals(updated[0].contrast, decoded[0].contrast, 0.002f)
        assertEquals(false, decoded[0].shadowCleanEnabled)

        // 5. Matching & summary formatting
        assertEquals(
            decoded[0],
            com.example.ui.components.findMatchingCustomEnhancePreset(
                presets = decoded,
                filter = com.example.scanner.ScanFilter.BW_HIGH_CONTRAST,
                brightness = 0.05f,
                contrast = 1.15f,
                shadowCleanEnabled = false
            )
        )
        val summary = com.example.ui.components.formatEnhancePresetSummary(
            filter = com.example.scanner.ScanFilter.MAGIC_COLOR,
            brightness = 0.12f,
            contrast = 1.25f,
            shadowCleanEnabled = true
        )
        assertTrue(summary.contains("Sihirli"))
        assertTrue(summary.contains("+%12"))
        assertTrue(summary.contains("1.25×"))
        assertTrue(summary.contains("Gölge"))

        // 6. Removal
        assertTrue(com.example.ui.components.removeCustomEnhancePreset(decoded, "p_1").isEmpty())
    }

    @Test
    fun tableExtractHelpers_parsesNumbersTotalsFiltersAndFormatsCsvTsv() {
        // 1. Flexible Turkish & US number parsing
        assertEquals(1234.56, com.example.ui.components.parseFlexibleTableNumber("1.234,56 TL")!!, 0.001)
        assertEquals(1234.56, com.example.ui.components.parseFlexibleTableNumber("$1,234.56")!!, 0.001)
        assertEquals(1250.0, com.example.ui.components.parseFlexibleTableNumber("1.250 ₺")!!, 0.001)
        assertEquals(-45.5, com.example.ui.components.parseFlexibleTableNumber("-45,5")!!, 0.001)
        assertEquals(null, com.example.ui.components.parseFlexibleTableNumber("İstanbul"))

        val headers = listOf("No", "Açıklama", "Tutar", "KDV")
        val rows = listOf(
            listOf("1", "İnternet Faturası", "1.200,50 TL", "240,10"),
            listOf("2", "Ofis, Kırtasiye", "300,00 TL", "60,00"),
            listOf("3", "Şehir İçi Kargo", "99,50 TL", "19,90")
        )

        // 2. Numeric column totals skip identifier column "No"
        val totals = com.example.ui.components.computeNumericColumnTotals(headers, rows)
        assertEquals(2, totals.size)
        assertEquals("Tutar", totals[0].header)
        assertEquals(1600.0, totals[0].sum, 0.001)
        assertEquals(3, totals[0].numericCount)
        assertEquals("KDV", totals[1].header)
        assertEquals(320.0, totals[1].sum, 0.001)

        // 3. Turkish-aware filtering preserves original row indices
        val filtered = com.example.ui.components.filterTableRowsWithIndices(rows, "kırtasıye")
        assertEquals(1, filtered.size)
        assertEquals(1, filtered[0].originalIndex)
        assertEquals("Ofis, Kırtasiye", filtered[0].cells[1])

        // 4. CSV properly quotes commas and TSV uses tabs
        val csv = com.example.ui.components.formatTableAsCsv(headers, filtered.map { it.cells })
        assertTrue(csv.contains("\"Ofis, Kırtasiye\""))
        assertTrue(csv.startsWith("No,Açıklama,Tutar,KDV"))

        val tsv = com.example.ui.components.formatTableAsTsv(headers, filtered.map { it.cells })
        assertTrue(tsv.startsWith("No\tAçıklama\tTutar\tKDV"))
        assertTrue(tsv.contains("2\tOfis, Kırtasiye\t300,00 TL\t60,00"))
    }

    @Test
    fun pdfOrganizerHelpers_computesSummaryReversesAndRestoresPages() {
        val pages = listOf(
            com.example.scanner.OrganizedPdfPage(id = "a", originalIndex = 0, thumbnailPath = "/tmp/1.jpg", rotationDegrees = 0, isDeleted = false),
            com.example.scanner.OrganizedPdfPage(id = "b", originalIndex = 1, thumbnailPath = "/tmp/2.jpg", rotationDegrees = 90, isDeleted = false),
            com.example.scanner.OrganizedPdfPage(id = "c", originalIndex = 2, thumbnailPath = "/tmp/3.jpg", rotationDegrees = 180, isDeleted = true)
        )

        // 1. Summary counts & Turkish summary line
        val summary = com.example.ui.components.computePdfOrganizerSummary(pages)
        assertEquals(3, summary.totalCount)
        assertEquals(2, summary.activeCount)
        assertEquals(1, summary.deletedCount)
        assertEquals(1, summary.rotatedCount)
        val line = com.example.ui.components.formatPdfOrganizerSummaryLine(summary)
        assertTrue(line.contains("2 aktif"))
        assertTrue(line.contains("1 döndürülmüş"))
        assertTrue(line.contains("1 silinmiş"))

        // 2. Reverse order preserves page flags
        val reversed = com.example.ui.components.reverseOrganizedPages(pages)
        assertEquals(listOf("c", "b", "a"), reversed.map { it.id })
        assertEquals(true, reversed[0].isDeleted)
        assertEquals(90, reversed[1].rotationDegrees)

        // 3. Restore all deleted clears deletion flags only
        val restored = com.example.ui.components.restoreAllDeletedOrganizedPages(pages)
        assertEquals(0, restored.count { it.isDeleted })
        assertEquals(90, restored[1].rotationDegrees)
        assertEquals(180, restored[2].rotationDegrees)
    }

    @Test
    fun textToolsHelpers_handwritingFormAndBilingualTurkishSearch() {
        // 1. Handwriting text stats & Turkish-aware match counts / line filtering
        val sample = "İstanbul toplantısı için\nışık ve imza kontrolü\nİstanbul şubesi raporu"
        val stats = com.example.ui.components.computeTextStats(sample)
        assertEquals(10, stats.wordCount)
        assertEquals(3, stats.lineCount)
        assertTrue(stats.charCount > 40)
        assertEquals("10 kelime • ${stats.charCount} karakter • 3 satır", com.example.ui.components.formatTextStatsChip(stats))
        assertEquals(2, com.example.ui.components.countTurkishSearchMatches(sample, "istanbul"))
        val matchedLines = com.example.ui.components.filterMatchingLinesTurkish(sample, "ISIK")
        assertEquals(1, matchedLines.size)
        assertTrue(matchedLines[0].contains("ışık"))

        // 2. Form Extractor Turkish-aware field filtering & CSV copy
        val fields = listOf(
            com.example.scanner.ExtractedFormField("Şehir", "İzmir, Bornova"),
            com.example.scanner.ExtractedFormField("Vergi No", "1234567890")
        )
        val filteredFields = com.example.ui.components.filterFormFieldsTurkish(fields, "ızmir")
        assertEquals(1, filteredFields.size)
        assertEquals("Şehir", filteredFields[0].label)

        val csv = com.example.ui.components.formatFormFieldsAsCsv(
            documentType = "Kimlik Formu",
            primaryPairs = listOf("Ad Soyad" to "Ayşe Yılmaz"),
            fields = fields
        )
        assertTrue(csv.startsWith("Alan,Değer"))
        assertTrue(csv.contains("Belge Türü,Kimlik Formu"))
        assertTrue(csv.contains("Ad Soyad,Ayşe Yılmaz"))
        assertTrue(csv.contains("\"İzmir, Bornova\""))

        // 3. Bilingual Translate Turkish-aware matching
        assertTrue(
            com.example.ui.components.matchesBilingualQueryTurkish(
                "iade",
                "İADE koşulu belirtilmiştir.",
                "Refund policy is stated."
            )
        )
        assertTrue(
            com.example.ui.components.matchesBilingualQueryTurkish(
                "ISLEM",
                "Transaction fee",
                "İşlem ücreti"
            )
        )
    }

    @Test
    fun reviewToolsHelpers_filtersEntitiesAndPlainLanguageRisks() {
        // 1. Labeled entity Turkish-aware filtering
        val labeled = listOf(
            com.example.scanner.AiLabeledValue(value = "TR12 0006 1005", context = "IBAN"),
            com.example.scanner.AiLabeledValue(value = "1.450,00 TL", context = "İşlem Tutarı"),
            com.example.scanner.AiLabeledValue(value = "15.01.2027", context = "Son Ödeme")
        )
        val amountMatches = com.example.ui.components.filterLabeledEntitiesTurkish(labeled, "islem")
        assertEquals(1, amountMatches.size)
        assertEquals("1.450,00 TL", amountMatches[0].value)

        // 2. Text entity Turkish-aware filtering
        val orgs = listOf("İstanbul Büyükşehir", "Ankara Teknoloji", "İzmir Liman")
        val orgMatches = com.example.ui.components.filterTextEntitiesTurkish(orgs, "ızmir")
        assertEquals(listOf("İzmir Liman"), orgMatches)

        // 3. Plain Language risk bucket classification, counts, and filtering
        val examples = listOf(
            com.example.scanner.PlainLanguageExampleItem(
                excerptOrClause = "Madde 1",
                whatItMeans = "Yüksek ceza",
                realLifeExample = "Erken fesih",
                riskLevel = "YUKSEK"
            ),
            com.example.scanner.PlainLanguageExampleItem(
                excerptOrClause = "Madde 2",
                whatItMeans = "Otomatik yenileme",
                realLifeExample = "Yıllık uzama",
                riskLevel = "ORTA"
            ),
            com.example.scanner.PlainLanguageExampleItem(
                excerptOrClause = "Madde 3",
                whatItMeans = "Standart bilgilendirme",
                realLifeExample = "Adres değişikliği",
                riskLevel = "BILGI"
            )
        )
        val counts = com.example.ui.components.countPlainLanguageExamplesByRisk(examples)
        assertEquals(3, counts[com.example.ui.components.PlainRiskFilter.ALL])
        assertEquals(1, counts[com.example.ui.components.PlainRiskFilter.HIGH])
        assertEquals(1, counts[com.example.ui.components.PlainRiskFilter.MEDIUM])
        assertEquals(1, counts[com.example.ui.components.PlainRiskFilter.INFO])

        val highOnly = com.example.ui.components.filterPlainLanguageExamplesByRisk(
            examples,
            com.example.ui.components.PlainRiskFilter.HIGH
        )
        assertEquals(1, highOnly.size)
        assertEquals("Madde 1", highOnly[0].excerptOrClause)
    }

    @Test
    fun anomalyStudyBriefingHelpers_filtersFindingsMasteryAndBriefingText() {
        // 1. Anomaly Audit Turkish-aware search + open-only filter
        val findings = listOf(
            com.example.scanner.DocumentAnomalyFinding(
                id = "a1",
                title = "Mükerrer İşlem Ücreti",
                category = com.example.scanner.AnomalyCategory.HIDDEN_FEE,
                severity = com.example.scanner.AnomalySeverity.HIGH,
                amountOrImpact = "240,00 TL",
                evidenceQuote = "Ek hizmet bedeli",
                explanation = "İki kez tahsil edilmiş",
                actionAdvice = "İade talep edin"
            ),
            com.example.scanner.DocumentAnomalyFinding(
                id = "a2",
                title = "Gecikme Faizi",
                category = com.example.scanner.AnomalyCategory.PRICE_SPIKE,
                severity = com.example.scanner.AnomalySeverity.MEDIUM,
                amountOrImpact = "%5",
                evidenceQuote = "Vade sonrası oran",
                explanation = "Sözleşmedekinden yüksek",
                actionAdvice = "İtiraz edin"
            )
        )
        val openIslem = com.example.ui.components.filterAnomalyFindings(
            findings = findings,
            reviewedIds = setOf("a2"),
            selectedSeverity = null,
            reviewFilter = 1,
            query = "islem"
        )
        assertEquals(1, openIslem.size)
        assertEquals("a1", openIslem[0].id)

        // 2. Study Flashcards mastery summary & unmastered/hard filtering
        val mastery = mapOf(0 to true, 1 to false) // total 3 -> idx 2 unreviewed
        val stats = com.example.ui.components.computeFlashcardProgressStats(3, mastery)
        assertEquals(3, stats.totalCount)
        assertEquals(1, stats.knownCount)
        assertEquals(1, stats.hardCount)
        assertEquals(2, stats.unmasteredCount)
        assertEquals(
            listOf(1, 2),
            com.example.ui.components.filterFlashcardIndices(3, mastery, com.example.ui.components.StudyCardFilterMode.UNMASTERED)
        )
        assertEquals(
            listOf(1),
            com.example.ui.components.filterFlashcardIndices(3, mastery, com.example.ui.components.StudyCardFilterMode.HARD_ONLY)
        )

        // 3. Multi-Doc Briefing Turkish search & quick summary formatting
        assertTrue(
            com.example.ui.components.matchesBriefingDocSearch(
                title = "İstanbul Kira Sözleşmesi",
                categoryLabel = "Sözleşme",
                query = "istanbul sozlesme".substringBefore(" ")
            )
        )
        assertTrue(
            com.example.ui.components.matchesBriefingDocSearch(
                title = "İş Sağlığı Formu",
                categoryLabel = "Resmi Evrak",
                query = "IS SAGLIGI"
            )
        )
        val formatted = com.example.ui.components.formatBriefingSummaryAndActions(
            title = "Q4 İhale Brifingi",
            executiveSummary = "Toplam bütçe uyumlu, teslimat tarihleri sıkı.",
            actionPlan = listOf("Tedarikçiyle SLA imzala", "KDV iadesini kontrol et")
        )
        assertTrue(formatted.contains("Q4 İhale Brifingi"))
        assertTrue(formatted.contains("Önerilen Aksiyonlar (2):"))
        assertTrue(formatted.contains("1. Tedarikçiyle SLA imzala"))
        assertTrue(formatted.contains("2. KDV iadesini kontrol et"))
    }

    @Test
    fun scanningLaserOverlay_computesQuadScanLineGridBracketsAndHapticSafely() {
        val p1 = androidx.compose.ui.geometry.Offset(100f, 100f)
        val p2 = androidx.compose.ui.geometry.Offset(300f, 120f)
        val p3 = androidx.compose.ui.geometry.Offset(340f, 500f)
        val p4 = androidx.compose.ui.geometry.Offset(60f, 480f)

        val (midStart, midEnd) = com.example.ui.components.quadScanLine(p1, p2, p3, p4, 0.5f)
        assertEquals(80f, midStart.x, 0.01f)
        assertEquals(290f, midStart.y, 0.01f)
        assertEquals(320f, midEnd.x, 0.01f)
        assertEquals(310f, midEnd.y, 0.01f)

        // Clamping beyond 0..1
        val (clampedStart, _) = com.example.ui.components.quadScanLine(p1, p2, p3, p4, -0.5f)
        assertEquals(p1.x, clampedStart.x, 0.01f)
        assertEquals(p1.y, clampedStart.y, 0.01f)

        // Perspective grid lines: 4 divisions -> 3 horizontal + 3 vertical = 6 lines
        val grid = com.example.ui.components.buildPerspectiveGridLines(p1, p2, p3, p4, divisions = 4)
        assertEquals(6, grid.size)

        // Corner brackets: 4 corners * 2 segments = 8 segments
        val brackets = com.example.ui.components.computeCornerBracketSegments(listOf(p1, p2, p3, p4), 20f)
        assertEquals(8, brackets.size)

        // Haptic helper must safely no-op when null in JVM unit tests
        com.example.ui.components.ScannerHapticCue.entries.forEach { cue ->
            com.example.ui.components.performScannerHaptic(null, null, cue)
        }
    }

    @Test
    fun compareContractChatHelpers_filtersDiffsAndFormatsTranscript() {
        val diffs = listOf(
            com.example.scanner.DocumentDiffItem(
                sectionTitle = "İade ve Fesih Şartları",
                changeType = com.example.scanner.DiffChangeType.MODIFIED,
                importance = com.example.scanner.DiffImportance.HIGH,
                beforeText = "30 gün içinde bildirim",
                afterText = "7 gün içinde yazılı bildirim",
                impactNote = "Süre daraltıldı"
            ),
            com.example.scanner.DocumentDiffItem(
                sectionTitle = "Bakım Bedeli",
                changeType = com.example.scanner.DiffChangeType.ADDED,
                importance = com.example.scanner.DiffImportance.LOW,
                beforeText = "",
                afterText = "Aylık 500 TL",
                impactNote = "Ek maliyet"
            )
        )

        // Turkish-aware query ("fesih sartlari" matches "İade ve Fesih Şartları")
        val filtered = com.example.ui.components.filterDocumentDiffs(
            changes = diffs,
            activeFilter = null,
            activeImportance = com.example.scanner.DiffImportance.HIGH,
            query = "fesih sartlari"
        )
        assertEquals(1, filtered.size)
        assertEquals("İade ve Fesih Şartları", filtered[0].sectionTitle)

        val formattedDiffs = com.example.ui.components.formatFilteredDiffsForCopy(
            docATitle = "Kira v1",
            docBTitle = "Kira v2",
            changes = filtered,
            filterLabel = "HIGH"
        )
        assertTrue(formattedDiffs.contains("BELGE KARŞILAŞTIRMA FARKLARI (1 Madde)"))
        assertTrue(formattedDiffs.contains("Eski: 30 gün içinde bildirim"))
        assertTrue(formattedDiffs.contains("Yeni: 7 gün içinde yazılı bildirim"))

        // Chat transcript & retryable detection
        val failedChat = listOf(
            com.example.scanner.DocumentChatMessage(isUser = true, text = "Kira artışı nedir?"),
            com.example.scanner.DocumentChatMessage(isUser = false, text = "TÜFE oranındadır."),
            com.example.scanner.DocumentChatMessage(isUser = true, text = "Depozito kaç TL?")
        )
        assertEquals("Depozito kaç TL?", com.example.ui.components.findRetryableChatQuestion(failedChat))
        assertEquals(null, com.example.ui.components.findRetryableChatQuestion(failedChat.dropLast(1)))

        val transcript = com.example.ui.components.formatChatTranscriptForCopy("Kira Sözleşmesi", failedChat)
        assertTrue(transcript.contains("Belge: Kira Sözleşmesi"))
        assertTrue(transcript.contains("Soru: Kira artışı nedir?"))
        assertTrue(transcript.contains("Asistan: TÜFE oranındadır."))
    }

    @Test
    fun aiDocumentClassifier_tagsAndRoutesReceiptsContractsAndIdsIntoFolders() {
        // 1. Canonical Turkish tag merging deduplicates case-insensitively & keeps user tags
        val receiptTags = com.example.scanner.mergeClassificationTags(
            kind = com.example.scanner.ClassifiedDocumentKind.RECEIPT,
            category = com.example.scanner.DocumentCategory.INVOICE,
            detectedEntity = "Migros",
            aiTags = listOf("Fiş", "market", "gıda", "FATURA"),
            existingTags = listOf("2026"),
            maxTags = 6
        )
        assertEquals(listOf("2026", "fiş", "fatura", "Migros", "market", "gıda"), receiptTags)

        val idTags = com.example.scanner.mergeClassificationTags(
            kind = com.example.scanner.ClassifiedDocumentKind.DRIVER_LICENSE,
            category = com.example.scanner.DocumentCategory.ID,
            detectedEntity = "",
            aiTags = listOf("resmi"),
            existingTags = emptyList(),
            maxTags = 6
        )
        assertEquals(listOf("kimlik", "ehliyet", "resmi"), idTags)

        // 2. Folder routing matches existing folders semantically, respects user rules, or creates standard folders
        val existingFolders = listOf(
            com.example.data.FolderEntity(id = 10L, name = "Kasa Fişlerim", colorHex = "#0F766E"),
            com.example.data.FolderEntity(id = 20L, name = "Özel Hukuk", colorHex = "#1E3A8A")
        )

        // Receipt semantically matches "Kasa Fişlerim"
        val receiptDest = com.example.scanner.resolveAutoFolderDestination(
            category = com.example.scanner.DocumentCategory.INVOICE,
            kind = com.example.scanner.ClassifiedDocumentKind.RECEIPT,
            existingFolders = existingFolders,
            categoryFolderRules = emptyMap(),
            autoMoveByCategoryEnabled = true,
            autoCreateFolders = true,
            hasExplicitFolderSelection = false,
            explicitFolderId = null
        )
        assertTrue(receiptDest is com.example.scanner.AutoFolderDestination.ExistingFolder)
        assertEquals(10L, (receiptDest as com.example.scanner.AutoFolderDestination.ExistingFolder).folder.id)

        // Contract uses explicit category rule when configured
        val contractDest = com.example.scanner.resolveAutoFolderDestination(
            category = com.example.scanner.DocumentCategory.CONTRACT,
            kind = com.example.scanner.ClassifiedDocumentKind.CONTRACT,
            existingFolders = existingFolders,
            categoryFolderRules = mapOf(com.example.scanner.DocumentCategory.CONTRACT to 20L),
            autoMoveByCategoryEnabled = true,
            autoCreateFolders = true,
            hasExplicitFolderSelection = false,
            explicitFolderId = null
        )
        assertTrue(contractDest is com.example.scanner.AutoFolderDestination.ExistingFolder)
        val contractMatch = contractDest as com.example.scanner.AutoFolderDestination.ExistingFolder
        assertEquals(20L, contractMatch.folder.id)
        assertTrue(contractMatch.viaRule)

        // ID creates "Kimlik & Resmi" folder when no ID folder exists
        val idDest = com.example.scanner.resolveAutoFolderDestination(
            category = com.example.scanner.DocumentCategory.ID,
            kind = com.example.scanner.ClassifiedDocumentKind.ID_CARD,
            existingFolders = existingFolders,
            categoryFolderRules = emptyMap(),
            autoMoveByCategoryEnabled = true,
            autoCreateFolders = true,
            hasExplicitFolderSelection = false,
            explicitFolderId = null
        )
        assertTrue(idDest is com.example.scanner.AutoFolderDestination.CreateFolder)
        assertEquals("Kimlik & Resmi", (idDest as com.example.scanner.AutoFolderDestination.CreateFolder).folderName)

        // Explicit user folder selection ("Klasörsüz" = null or custom folder) must never be overridden
        val explicitRoot = com.example.scanner.resolveAutoFolderDestination(
            category = com.example.scanner.DocumentCategory.INVOICE,
            kind = com.example.scanner.ClassifiedDocumentKind.RECEIPT,
            existingFolders = existingFolders,
            categoryFolderRules = mapOf(com.example.scanner.DocumentCategory.INVOICE to 10L),
            autoMoveByCategoryEnabled = true,
            autoCreateFolders = true,
            hasExplicitFolderSelection = true,
            explicitFolderId = null
        )
        assertEquals(com.example.scanner.AutoFolderDestination.ExplicitOverride(null), explicitRoot)

        // Generic auto-title detection & destination pill label formatting
        assertTrue(com.example.scanner.isGenericAutoTitle("Tarama 26 Ara 06:10"))
        assertTrue(com.example.scanner.isGenericAutoTitle("Belge 2026-12-26", "Belge"))
        assertFalse(com.example.scanner.isGenericAutoTitle("Migros Market Fişi", "Belge"))

        assertEquals(
            "Oto → Kimlik & Resmi (Yeni) • Kimlik",
            com.example.ui.components.buildPreSaveDestinationLabel(
                folderName = null,
                category = com.example.scanner.DocumentCategory.ID,
                status = com.example.scanner.DocumentWorkflowStatus.NONE,
                isExplicitFolder = false,
                autoFolderName = "Kimlik & Resmi",
                autoFolderWillCreate = true
            )
        )
    }

    @Test
    fun zoomableDocumentPreview_computesFocalPinchDoubleTapAndClampsOffsets() {
        val initial = com.example.ui.components.ZoomTransformState(scale = 1f, offsetX = 0f, offsetY = 0f)

        // 1. Pinching out around an off-center focal point keeps that point anchored while clamping within bounds
        val pinchedIn = com.example.ui.components.computePinchZoomTransform(
            current = initial,
            zoomChange = 2f,
            panChangeX = 0f,
            panChangeY = 0f,
            centroidX = 750f,
            centroidY = 750f,
            viewportWidth = 1000f,
            viewportHeight = 1000f,
            minScale = 1f,
            maxScale = 5f
        )
        assertEquals(2f, pinchedIn.scale, 0.001f)
        // relCentroid = (250, 250) -> newOffset = (0 - 250) * 2 + 250 = -250 (within [-500, 500])
        assertEquals(-250f, pinchedIn.offsetX, 0.001f)
        assertEquals(-250f, pinchedIn.offsetY, 0.001f)

        // 2. Over-panning beyond viewport bounds gets clamped cleanly
        val clampedPan = com.example.ui.components.computePinchZoomTransform(
            current = pinchedIn,
            zoomChange = 1f,
            panChangeX = -900f,
            panChangeY = 1200f,
            centroidX = 500f,
            centroidY = 500f,
            viewportWidth = 1000f,
            viewportHeight = 1000f
        )
        assertEquals(2f, clampedPan.scale, 0.001f)
        assertEquals(-500f, clampedPan.offsetX, 0.001f)
        assertEquals(500f, clampedPan.offsetY, 0.001f)

        // 3. Zooming above maxScale caps scale cleanly at maxScale (5f) without NaN/drift
        val maxCapped = com.example.ui.components.computePinchZoomTransform(
            current = pinchedIn,
            zoomChange = 4f,
            panChangeX = 0f,
            panChangeY = 0f,
            centroidX = 500f,
            centroidY = 500f,
            viewportWidth = 1000f,
            viewportHeight = 1000f,
            maxScale = 5f
        )
        assertEquals(5f, maxCapped.scale, 0.001f)

        // 4. Double-tap from 1.0x zooms around tapped corner and second double-tap resets smoothly to 1.0x
        val doubleTappedCorner = com.example.ui.components.computeDoubleTapZoomTransform(
            current = initial,
            tapX = 0f,
            tapY = 0f,
            viewportWidth = 1000f,
            viewportHeight = 1000f,
            doubleTapScale = 2.6f
        )
        assertEquals(2.6f, doubleTappedCorner.scale, 0.001f)
        assertEquals(800f, doubleTappedCorner.offsetX, 0.001f)
        assertEquals(800f, doubleTappedCorner.offsetY, 0.001f)

        val resetState = com.example.ui.components.computeDoubleTapZoomTransform(
            current = doubleTappedCorner,
            tapX = 200f,
            tapY = 200f,
            viewportWidth = 1000f,
            viewportHeight = 1000f
        )
        assertEquals(1f, resetState.scale, 0.001f)
        assertEquals(0f, resetState.offsetX, 0.001f)
        assertEquals(0f, resetState.offsetY, 0.001f)

        // 5. Step zoom & clamp at 1.0x zeroes offsets
        val steppedOut = com.example.ui.components.computeStepZoomTransform(
            current = doubleTappedCorner,
            targetScale = 1f,
            viewportWidth = 1000f,
            viewportHeight = 1000f
        )
        assertEquals(initial, steppedOut)
    }

    @Test
    fun pdfToolsHelpers_estimateCompressedSizePresetsAndPasswordStrength() {
        // 1. Live compressed size estimator scales with grayscale, quality, and target cap
        val largeOriginal = 10L * 1024L * 1024L
        val colorEstimate = com.example.ui.components.estimateCompressedPdfSize(
            originalBytes = largeOriginal,
            level = com.example.scanner.PdfCompressLevel.BALANCED,
            customJpegQuality = 75,
            targetPreset = com.example.scanner.PdfTargetSizePreset.NONE,
            customTargetMb = 0f,
            grayscale = false
        )
        val grayEstimate = com.example.ui.components.estimateCompressedPdfSize(
            originalBytes = largeOriginal,
            level = com.example.scanner.PdfCompressLevel.BALANCED,
            customJpegQuality = 75,
            targetPreset = com.example.scanner.PdfTargetSizePreset.NONE,
            customTargetMb = 0f,
            grayscale = true
        )
        assertTrue(grayEstimate.estimatedBytes < colorEstimate.estimatedBytes)
        assertTrue(grayEstimate.estimatedSavingsPercent > colorEstimate.estimatedSavingsPercent)
        assertTrue(grayEstimate.label.contains("-%"))

        val cappedEstimate = com.example.ui.components.estimateCompressedPdfSize(
            originalBytes = largeOriginal,
            level = com.example.scanner.PdfCompressLevel.LIGHT,
            customJpegQuality = 90,
            targetPreset = com.example.scanner.PdfTargetSizePreset.UNDER_2_MB,
            customTargetMb = 2.0f,
            grayscale = false
        )
        assertTrue(cappedEstimate.estimatedBytes <= 2L * 1024L * 1024L)

        // 2. Compression & Watermark & Security one-tap presets are valid and unique
        val compPresets = com.example.ui.components.buildPdfCompressionUseCasePresets()
        assertEquals(4, compPresets.map { it.id }.distinct().size)
        assertTrue(compPresets.any { it.id == "edevlet" && it.grayscale })

        val watermarkBundles = com.example.ui.components.buildWatermarkPresetBundles()
        assertEquals(4, watermarkBundles.map { it.id }.distinct().size)
        val batesSummary = com.example.ui.components.formatWatermarkConfigSummary(
            watermarkBundles.first { it.id == "bates_legal" }.config,
            pageCount = 5
        )
        assertTrue(batesSummary.contains("5 sayfa"))
        assertTrue(batesSummary.contains("HUKUK"))

        val securityPresets = com.example.ui.components.buildPdfSecurityPresets()
        assertEquals(3, securityPresets.map { it.id }.distinct().size)

        // 3. Password strength progression
        assertEquals(0f, com.example.ui.components.evaluatePdfPasswordStrength("   ").score, 0.001f)
        val shortStrength = com.example.ui.components.evaluatePdfPasswordStrength("abc")
        val strongStrength = com.example.ui.components.evaluatePdfPasswordStrength("B3lge!Tar@2026")
        assertTrue(strongStrength.score > shortStrength.score)
        assertEquals("Güçlü", strongStrength.label)
    }

    @Test
    fun tableAndReceiptHelpers_stepCellsAndFormatTotalsForCopy() {
        // 1. Table cell stepping moves smoothly from headers -> row 0 col 0 -> forward/back -> bounds
        val fromHeaderLast = com.example.ui.components.computeAdjacentTableCell(
            isHeader = true,
            rowIndex = -1,
            colIndex = 2,
            rowCount = 2,
            colCount = 3,
            delta = 1
        )
        assertEquals(Triple(false, 0, 0), fromHeaderLast)

        val backToHeader = com.example.ui.components.computeAdjacentTableCell(
            isHeader = false,
            rowIndex = 0,
            colIndex = 0,
            rowCount = 2,
            colCount = 3,
            delta = -1
        )
        assertEquals(Triple(true, -1, 2), backToHeader)

        org.junit.Assert.assertNull(
            com.example.ui.components.computeAdjacentTableCell(
                isHeader = true,
                rowIndex = -1,
                colIndex = 0,
                rowCount = 2,
                colCount = 3,
                delta = -1
            )
        )
        org.junit.Assert.assertNull(
            com.example.ui.components.computeAdjacentTableCell(
                isHeader = false,
                rowIndex = 1,
                colIndex = 2,
                rowCount = 2,
                colCount = 3,
                delta = 1
            )
        )

        // 2. Column totals copy formatting
        assertEquals("", com.example.ui.components.formatTableTotalsForCopy(emptyList()))
        val totalsText = com.example.ui.components.formatTableTotalsForCopy(
            listOf(
                com.example.ui.components.TableColumnTotal(
                    colIndex = 1,
                    header = "Tutar",
                    sum = 1450.5,
                    numericCount = 3,
                    formattedSum = "1.450,50"
                )
            )
        )
        assertTrue(totalsText.contains("Tutar: 1.450,50 (3 değer)"))

        // 3. Receipt category breakdown copy sorts descending by spend and formats percentages
        assertEquals(
            "",
            com.example.ui.components.formatReceiptCategoryTotalsForCopy("TL", 0.0, emptyList())
        )
        val catText = com.example.ui.components.formatReceiptCategoryTotalsForCopy(
            currency = "TL",
            totalSpend = 1000.0,
            entries = listOf(
                com.example.ui.components.ReceiptCategoryCopyEntry("Yeme & İçme", 250.0, 2, 25f),
                com.example.ui.components.ReceiptCategoryCopyEntry("Market & Gıda", 750.0, 4, 75f)
            )
        )
        assertTrue(catText.contains("Kategoriye Göre Harcama Toplamları (TL)"))
        val marketIdx = catText.indexOf("Market & Gıda")
        val diningIdx = catText.indexOf("Yeme & İçme")
        assertTrue(marketIdx in 0 until diningIdx)
        assertTrue(catText.contains("%75 • 4 fiş"))
    }

    @Test
    fun quadAdjustmentHelpers_nudgeTranslateSnapRectifyInsetAndHistory() {
        val base = com.example.scanner.DocumentQuad(
            topLeft = com.example.scanner.NormPoint(0.10f, 0.10f),
            topRight = com.example.scanner.NormPoint(0.85f, 0.12f),
            bottomRight = com.example.scanner.NormPoint(0.90f, 0.90f),
            bottomLeft = com.example.scanner.NormPoint(0.12f, 0.88f)
        )

        // 1. Nudge updates only target corner and clamps safely within [0, 1]
        val nudged = com.example.ui.components.nudgeQuadCorner(
            base,
            com.example.ui.components.QuadCorner.TOP_LEFT,
            dx = -0.25f,
            dy = 0.05f
        )
        assertEquals(0f, nudged.topLeft.x, 0.0001f)
        assertEquals(0.15f, nudged.topLeft.y, 0.0001f)
        assertEquals(base.topRight, nudged.topRight)
        assertEquals(base.bottomRight, nudged.bottomRight)
        assertEquals(base.bottomLeft, nudged.bottomLeft)

        // 2. Translate shifts all 4 corners uniformly and clamps against frame edges without collapsing
        val shifted = com.example.ui.components.translateQuadInBounds(base, dx = 0.25f, dy = -0.20f)
        assertEquals(1.0f, shifted.bottomRight.x, 0.0001f) // clamped by +0.10f
        assertEquals(0.0f, shifted.topLeft.y, 0.0001f)     // clamped by -0.10f
        assertEquals(base.topRight.x + 0.10f, shifted.topRight.x, 0.0001f)
        assertEquals(base.bottomLeft.y - 0.10f, shifted.bottomLeft.y, 0.0001f)

        // 3. Magnetic snap snaps near-border coordinates to exact 0/1 and keeps interior untouched
        val snappedMin = com.example.ui.components.snapCornerToImageEdges(
            com.example.scanner.NormPoint(0.01f, 0.99f)
        )
        assertEquals(0f, snappedMin.x, 0.0001f)
        assertEquals(1f, snappedMin.y, 0.0001f)
        val interior = com.example.scanner.NormPoint(0.25f, 0.60f)
        assertEquals(interior, com.example.ui.components.snapCornerToImageEdges(interior))

        // 4. Rectify converts skewed quad into orthogonal bounding rectangle
        val rect = com.example.ui.components.rectifyQuadBounds(base)
        assertEquals(rect.topLeft.y, rect.topRight.y, 0.0001f)
        assertEquals(rect.bottomLeft.y, rect.bottomRight.y, 0.0001f)
        assertEquals(rect.topLeft.x, rect.bottomLeft.x, 0.0001f)
        assertEquals(rect.topRight.x, rect.bottomRight.x, 0.0001f)
        assertEquals(0.10f, rect.topLeft.x, 0.0001f)
        assertEquals(0.90f, rect.topRight.x, 0.0001f)

        // 5. Uniform inset shrinks and expands relative to centroid while preserving convexity
        val shrunk = com.example.ui.components.insetQuadUniform(base, delta = 0.03f)
        assertTrue(shrunk.area() < base.area())
        assertTrue(com.example.scanner.DocumentEdgeDetector.isValidConvexQuad(shrunk))
        val expanded = com.example.ui.components.insetQuadUniform(base, delta = -0.03f)
        assertTrue(expanded.area() > base.area())
        assertTrue(com.example.scanner.DocumentEdgeDetector.isValidConvexQuad(expanded))

        // 6. Auto-order fixes crossed/twisted corners
        val crossed = com.example.scanner.DocumentQuad(
            topLeft = com.example.scanner.NormPoint(0.1f, 0.1f),
            topRight = com.example.scanner.NormPoint(0.9f, 0.9f), // swapped with bottomRight
            bottomRight = com.example.scanner.NormPoint(0.9f, 0.1f),
            bottomLeft = com.example.scanner.NormPoint(0.1f, 0.9f)
        )
        assertFalse(com.example.scanner.DocumentEdgeDetector.isValidConvexQuad(crossed))
        val fixed = com.example.ui.components.autoOrderQuadCorners(crossed)
        assertTrue(com.example.scanner.DocumentEdgeDetector.isValidConvexQuad(fixed))

        // 7. Bilinear interpolation matches corners & center of unit square
        val oTL = androidx.compose.ui.geometry.Offset(10f, 20f)
        val oTR = androidx.compose.ui.geometry.Offset(110f, 20f)
        val oBR = androidx.compose.ui.geometry.Offset(110f, 220f)
        val oBL = androidx.compose.ui.geometry.Offset(10f, 220f)
        assertEquals(oTL, com.example.ui.components.bilinearInterpolateQuad(oTL, oTR, oBR, oBL, 0f, 0f))
        assertEquals(oTR, com.example.ui.components.bilinearInterpolateQuad(oTL, oTR, oBR, oBL, 1f, 0f))
        assertEquals(oBR, com.example.ui.components.bilinearInterpolateQuad(oTL, oTR, oBR, oBL, 1f, 1f))
        assertEquals(oBL, com.example.ui.components.bilinearInterpolateQuad(oTL, oTR, oBR, oBL, 0f, 1f))
        assertEquals(
            androidx.compose.ui.geometry.Offset(60f, 120f),
            com.example.ui.components.bilinearInterpolateQuad(oTL, oTR, oBR, oBL, 0.5f, 0.5f)
        )

        // 8. Aspect summary detects A4 Dikey, Kimlik / Kart, and non-zero skew
        val a4 = com.example.scanner.DocumentQuad.fullFrame()
        val a4Summary = com.example.ui.components.computeQuadAspectSummary(a4, 2100, 2970)
        assertEquals("A4 Dikey", a4Summary.formatLabel)
        assertEquals(0, a4Summary.skewPercent)
        assertTrue(a4Summary.isConvex)

        val idSummary = com.example.ui.components.computeQuadAspectSummary(a4, 1586, 1000)
        assertEquals("Kimlik / Kart", idSummary.formatLabel)

        val skewedSummary = com.example.ui.components.computeQuadAspectSummary(
            com.example.scanner.DocumentQuad(
                topLeft = com.example.scanner.NormPoint(0.20f, 0.10f),
                topRight = com.example.scanner.NormPoint(0.80f, 0.10f),
                bottomRight = com.example.scanner.NormPoint(0.95f, 0.90f),
                bottomLeft = com.example.scanner.NormPoint(0.05f, 0.90f)
            ),
            imageWidth = 1000,
            imageHeight = 1000
        )
        assertTrue(skewedSummary.skewPercent > 20)

        // 9. History stack undo / redo / branch reset / maxHistory cap
        var h = com.example.ui.components.QuadHistoryState(current = a4, maxHistory = 3)
        val q1 = com.example.ui.components.insetQuadUniform(a4, 0.02f)
        val q2 = com.example.ui.components.insetQuadUniform(a4, 0.04f)
        val q3 = com.example.ui.components.insetQuadUniform(a4, 0.06f)
        val q4 = com.example.ui.components.insetQuadUniform(a4, 0.08f)

        h = com.example.ui.components.pushQuadHistory(h, q1)
        h = com.example.ui.components.pushQuadHistory(h, q2)
        h = com.example.ui.components.pushQuadHistory(h, q3)
        h = com.example.ui.components.pushQuadHistory(h, q4)
        assertEquals(3, h.past.size) // capped at maxHistory = 3
        assertEquals(q4, h.current)

        h = com.example.ui.components.undoQuadHistory(h)
        assertEquals(q3, h.current)
        assertTrue(h.canRedo)

        h = com.example.ui.components.redoQuadHistory(h)
        assertEquals(q4, h.current)
        assertFalse(h.canRedo)

        // New edit after undo clears redo branch
        h = com.example.ui.components.undoQuadHistory(h)
        val qBranch = com.example.ui.components.rectifyQuadBounds(q1)
        h = com.example.ui.components.pushQuadHistory(h, qBranch)
        assertEquals(qBranch, h.current)
        assertFalse(h.canRedo)
    }

    @Test
    fun signatureAndAnnotationHelpers_curvesHistoryInitialsAndBatchSummary() {
        // 1. Smooth Bezier quadratic segments
        assertTrue(com.example.ui.components.computeSmoothQuadraticSegments(emptyList()).isEmpty())
        val twoPts = listOf(
            androidx.compose.ui.geometry.Offset(0f, 0f),
            androidx.compose.ui.geometry.Offset(10f, 20f)
        )
        val seg2 = com.example.ui.components.computeSmoothQuadraticSegments(twoPts)
        assertEquals(1, seg2.size)
        assertEquals(5f, seg2[0].controlX, 0.001f)
        assertEquals(10f, seg2[0].controlY, 0.001f)
        assertEquals(10f, seg2[0].endX, 0.001f)
        assertEquals(20f, seg2[0].endY, 0.001f)

        val threePts = listOf(
            androidx.compose.ui.geometry.Offset(0f, 0f),
            androidx.compose.ui.geometry.Offset(10f, 10f),
            androidx.compose.ui.geometry.Offset(20f, 0f)
        )
        val seg3 = com.example.ui.components.computeSmoothQuadraticSegments(threePts)
        assertEquals(2, seg3.size)
        assertEquals(15f, seg3[0].endX, 0.001f)
        assertEquals(5f, seg3[0].endY, 0.001f)
        assertEquals(20f, seg3[1].endX, 0.001f)
        assertEquals(0f, seg3[1].endY, 0.001f)

        // 2. Signature undo / redo / branch reset / maxHistory cap
        fun mkStroke(seed: Float) = com.example.ui.components.SignatureStroke(
            points = listOf(
                androidx.compose.ui.geometry.Offset(seed, 0f),
                androidx.compose.ui.geometry.Offset(seed + 10f, 10f)
            ),
            colorArgb = 0xFF000000.toInt(),
            widthPx = 8f
        )
        var sigHistory = com.example.ui.components.SignatureHistoryState(maxHistory = 2)
        val s1 = mkStroke(1f)
        val s2 = mkStroke(2f)
        val s3 = mkStroke(3f)
        val sBranch = mkStroke(9f)
        sigHistory = com.example.ui.components.pushSignatureStroke(sigHistory, s1)
        sigHistory = com.example.ui.components.pushSignatureStroke(sigHistory, s2)
        sigHistory = com.example.ui.components.pushSignatureStroke(sigHistory, s3)
        assertEquals(2, sigHistory.strokes.size) // capped at 2
        assertEquals(listOf(s2, s3), sigHistory.strokes)

        sigHistory = com.example.ui.components.undoSignatureStroke(sigHistory)
        assertEquals(listOf(s2), sigHistory.strokes)
        assertTrue(sigHistory.canRedo)

        sigHistory = com.example.ui.components.redoSignatureStroke(sigHistory)
        assertEquals(listOf(s2, s3), sigHistory.strokes)
        assertFalse(sigHistory.canRedo)

        sigHistory = com.example.ui.components.undoSignatureStroke(sigHistory)
        sigHistory = com.example.ui.components.pushSignatureStroke(sigHistory, sBranch)
        assertEquals(listOf(s2, sBranch), sigHistory.strokes)
        assertFalse(sigHistory.canRedo)

        // 3. Initials & preset labels (Turkish locale safe)
        assertEquals("S.B.", com.example.ui.components.buildInitialsFromName("Selçuk Bulut"))
        assertEquals("Ç.I.", com.example.ui.components.buildInitialsFromName("çağlar ışık"))
        assertEquals("A.Y.", com.example.ui.components.buildInitialsFromName("   "))

        assertEquals("Onay", com.example.ui.components.buildSignaturePresetLabel(" Onay ", includeDate = false))
        val datedLabel = com.example.ui.components.buildSignaturePresetLabel("İmza", includeDate = true, nowMs = 0L)
        assertTrue(datedLabel.startsWith("İmza • "))

        // 4. Annotation brush presets strictly ascending
        assertTrue(com.example.ui.components.PEN_BRUSH_PRESETS.zipWithNext().all { (a, b) -> a.widthFraction < b.widthFraction })
        assertTrue(com.example.ui.components.HIGHLIGHTER_BRUSH_PRESETS.zipWithNext().all { (a, b) -> a.widthFraction < b.widthFraction })

        // 5. Files batch summary formatting
        assertEquals("3 belge • 12 sayfa", com.example.ui.components.formatFilesBatchSummary(3, 12, 0))
        assertEquals("3 belge • 12 sayfa • 4 etiket", com.example.ui.components.formatFilesBatchSummary(3, 12, 4))
    }

    @Test
    fun lowLightPostProcessingHelpers_sauvolaGammaAndSliderBounds() {
        // 1. Sauvola threshold increases as local contrast (stdDev) rises and stays in [0, 255]
        val tUniform = com.example.scanner.DocumentImageProcessor.computeSauvolaThreshold(
            localMean = 120f,
            localStdDev = 2f
        )
        val tTextRegion = com.example.scanner.DocumentImageProcessor.computeSauvolaThreshold(
            localMean = 120f,
            localStdDev = 45f
        )
        assertTrue(tTextRegion > tUniform)
        assertTrue(tUniform in 0f..255f && tTextRegion in 0f..255f)
        assertEquals(
            255f,
            com.example.scanner.DocumentImageProcessor.computeSauvolaThreshold(255f, 300f),
            0.001f
        )

        // 2. Adaptive gamma lifts dark photos strongly and leaves bright photos natural
        val darkGamma = com.example.scanner.DocumentImageProcessor.computeLowLightGamma(55f)
        val midGamma = com.example.scanner.DocumentImageProcessor.computeLowLightGamma(130f)
        val brightGamma = com.example.scanner.DocumentImageProcessor.computeLowLightGamma(210f)
        assertTrue(darkGamma < midGamma && midGamma < brightGamma)
        assertTrue(darkGamma in 0.4f..0.7f)
        assertTrue(brightGamma >= 0.9f)

        // 3. Recommended low-light sliders stay strictly within custom preset bounds
        val (darkB, darkC) = com.example.scanner.DocumentImageProcessor.computeRecommendedLowLightSliders(60f)
        val (brightB, brightC) = com.example.scanner.DocumentImageProcessor.computeRecommendedLowLightSliders(220f)
        assertTrue(darkB > brightB)
        assertTrue(darkC > brightC)
        assertTrue(darkB in 0f..0.35f && darkC in 0.65f..1.55f)
        assertTrue(brightB in 0f..0.35f && brightC in 0.65f..1.55f)

        // 4. Verify new ScanFilter entries exist with Turkish labels
        assertTrue(com.example.scanner.ScanFilter.entries.contains(com.example.scanner.ScanFilter.LOW_LIGHT_ADAPTIVE))
        assertTrue(com.example.scanner.ScanFilter.entries.contains(com.example.scanner.ScanFilter.NIGHT_ENHANCE))
        assertEquals("Gece S/B", com.example.scanner.ScanFilter.LOW_LIGHT_ADAPTIVE.shortLabel)
        assertEquals("Gece Renk", com.example.scanner.ScanFilter.NIGHT_ENHANCE.shortLabel)
    }

    @Test
    fun onDeviceOcrEngine_languageMappingNormalizationAndFallbackDetection() {
        // 1. BCP-47 to Turkish display name mapping
        assertEquals("Türkçe", com.example.scanner.OnDeviceOcrEngine.mapLanguageCodeToTurkishLabel("tr"))
        assertEquals("Türkçe", com.example.scanner.OnDeviceOcrEngine.mapLanguageCodeToTurkishLabel("tr-TR"))
        assertEquals("İngilizce", com.example.scanner.OnDeviceOcrEngine.mapLanguageCodeToTurkishLabel("en-US"))
        assertEquals("Almanca", com.example.scanner.OnDeviceOcrEngine.mapLanguageCodeToTurkishLabel("de"))
        assertEquals("Fransızca", com.example.scanner.OnDeviceOcrEngine.mapLanguageCodeToTurkishLabel("fr"))
        assertEquals("Arapça", com.example.scanner.OnDeviceOcrEngine.mapLanguageCodeToTurkishLabel("ar"))
        assertEquals("Belirlenemedi", com.example.scanner.OnDeviceOcrEngine.mapLanguageCodeToTurkishLabel("und"))

        // 2. Language badge formatting
        val badgeWithConf = com.example.scanner.OnDeviceOcrEngine.formatLanguageBadge(
            com.example.scanner.DetectedLanguageInfo("tr", "Türkçe", 94, true)
        )
        assertEquals("Türkçe (%94)", badgeWithConf)
        val badgeNoConf = com.example.scanner.OnDeviceOcrEngine.formatLanguageBadge(
            com.example.scanner.DetectedLanguageInfo("en", "İngilizce", 0, true)
        )
        assertEquals("İngilizce", badgeNoConf)
        assertEquals("", com.example.scanner.OnDeviceOcrEngine.formatLanguageBadge(null))

        // 3. Block normalization collapses excessive blank lines and trims trailing spaces
        val normalized = com.example.scanner.OnDeviceOcrEngine.normalizeRecognizedBlocks(
            listOf("  Başlık satırı   \nİkinci satır  ", "", "   ", "Alt paragraf\n\n\n\nSon satır")
        )
        assertEquals("Başlık satırı\nİkinci satır\n\nAlt paragraf\n\nSon satır", normalized)

        // 4. Candidate selection prefers highest valid non-"und" confidence
        val best = com.example.scanner.OnDeviceOcrEngine.pickBestLanguageCandidate(
            candidates = listOf("und" to 0.99f, "en" to 0.42f, "tr" to 0.87f),
            textForFallback = "Total invoice amount"
        )
        assertEquals("tr", best.bcp47Code)
        assertEquals("Türkçe", best.displayNameTr)
        assertEquals(87, best.confidencePercent)

        // 5. Fallback heuristic detects Turkish, English, German, and Arabic text accurately
        val trFallback = com.example.scanner.OnDeviceOcrEngine.pickBestLanguageCandidate(
            candidates = listOf("und" to 0.95f),
            textForFallback = "Sayın Müşteri, toplam fatura tutarı ve KDV ödeme tarihi aşağıdadır."
        )
        assertEquals("tr", trFallback.bcp47Code)
        assertTrue(trFallback.confidencePercent >= 50)

        val enFallback = com.example.scanner.OnDeviceOcrEngine.detectLanguageHeuristic(
            "Please find the total invoice amount and payment terms for this agreement."
        )
        assertEquals("en", enFallback.bcp47Code)

        val deFallback = com.example.scanner.OnDeviceOcrEngine.detectLanguageHeuristic(
            "Rechnung Datum und Gesamtbetrag mit MwSt für den Vertrag."
        )
        assertEquals("de", deFallback.bcp47Code)

        val arFallback = com.example.scanner.OnDeviceOcrEngine.detectLanguageHeuristic(
            "فاتورة الدفع والمبلغ الإجمالي"
        )
        assertEquals("ar", arFallback.bcp47Code)
    }

    @Test
    fun onDeviceSearchablePdfAndEdgeGuardHelpers_normalizeAndFallbackSafely() {
        // 1. Valid bounding box converts accurately to 0..1 unit coordinates
        val unit = com.example.scanner.OnDeviceOcrEngine.normalizeBoundingBoxToUnit(
            left = 100,
            top = 200,
            right = 500,
            bottom = 400,
            imageWidth = 1000,
            imageHeight = 2000
        )
        requireNotNull(unit)
        assertEquals(0.1f, unit[0], 0.0001f)
        assertEquals(0.1f, unit[1], 0.0001f)
        assertEquals(0.5f, unit[2], 0.0001f)
        assertEquals(0.2f, unit[3], 0.0001f)

        // 2. Out-of-bounds box clamps safely; degenerate/zero-size returns null
        val clamped = com.example.scanner.OnDeviceOcrEngine.normalizeBoundingBoxToUnit(
            left = -50,
            top = -20,
            right = 1500,
            bottom = 2500,
            imageWidth = 1000,
            imageHeight = 2000
        )
        requireNotNull(clamped)
        assertEquals(0f, clamped[0], 0.0001f)
        assertEquals(0f, clamped[1], 0.0001f)
        assertEquals(1f, clamped[2], 0.0001f)
        assertEquals(1f, clamped[3], 0.0001f)

        org.junit.Assert.assertNull(
            com.example.scanner.OnDeviceOcrEngine.normalizeBoundingBoxToUnit(10, 10, 10, 50, 100, 100)
        )
        org.junit.Assert.assertNull(
            com.example.scanner.OnDeviceOcrEngine.normalizeBoundingBoxToUnit(10, 10, 50, 50, 0, 100)
        )

        // 3. DocumentEdgeDetector guards invalid Y-plane inputs gracefully without throwing
        val emptyBuf = java.nio.ByteBuffer.allocate(0)
        val fallbackRes = com.example.scanner.DocumentEdgeDetector.detectFromYPlane(
            yBuffer = emptyBuf,
            width = 0,
            height = 0,
            rowStride = 0,
            pixelStride = 0,
            rotationDegrees = 0
        )
        org.junit.Assert.assertFalse(fallbackRes.detected)
        assertEquals(0f, fallbackRes.confidence, 0.0001f)

        // 4. StorageHygieneHelper handles non-existent directories safely
        val missingDir = java.io.File("/nonexistent_docscanner_test_dir_${System.nanoTime()}")
        val (summary, files) = com.example.scanner.StorageHygieneHelper.scanTempAndOrphanFiles(
            exportDir = missingDir,
            tempDir = missingDir,
            scansDir = missingDir,
            referencedPaths = emptySet()
        )
        assertEquals(0, summary.totalFileCount)
        assertEquals(0L, summary.totalBytes)
        assertTrue(files.isEmpty())
    }

    @Test
    fun settingsBackupOcrLowLightAndQrLabelHelpers_roundTripAndFormat() {
        // 1. SettingsBackupPayload round-trips defaultOcrEngine and lowLightSuggestionsEnabled
        val customPayload = com.example.data.SettingsBackupPayload(
            defaultOcrEngine = com.example.scanner.OcrEngineMode.AI_CLOUD,
            lowLightSuggestionsEnabled = false
        )
        val encoded = com.example.data.encodeSettingsBackup(customPayload)
        val decoded = com.example.data.decodeSettingsBackup(encoded).getOrThrow()
        assertEquals(com.example.scanner.OcrEngineMode.AI_CLOUD, decoded.defaultOcrEngine)
        assertEquals(false, decoded.lowLightSuggestionsEnabled)

        // 2. Preview summary includes OCR motor and low-light suggestion lines
        val summaryLines = com.example.data.formatSettingsBackupPreviewSummary(decoded)
        assertTrue(summaryLines.any { it.contains("Varsayılan OCR motoru: Yapay Zeka") })
        assertTrue(summaryLines.any { it.contains("Düşük ışık filtre önerisi: Kapalı") })

        // 3. Legacy JSON missing the new fields falls back to ON_DEVICE and true
        val legacyJson = """
            {
              "schemaVersion": 1,
              "app": "docscanner",
              "exportedAtMs": 1700000000000
            }
        """.trimIndent()
        val legacyDecoded = com.example.data.decodeSettingsBackup(legacyJson).getOrThrow()
        assertEquals(com.example.scanner.OcrEngineMode.ON_DEVICE, legacyDecoded.defaultOcrEngine)
        assertEquals(true, legacyDecoded.lowLightSuggestionsEnabled)

        // 4. BatchQrSheetHelper.buildLabelForDocument formats archive code and payload fields
        val doc = com.example.data.DocumentWithPages(
            document = com.example.data.DocumentEntity(
                id = 42L,
                title = "Kira Sözleşmesi",
                categoryKey = "CONTRACT"
            ),
            pages = listOf(
                com.example.data.PageEntity(
                    id = 1L,
                    documentId = 42L,
                    pageIndex = 0,
                    originalPath = "/tmp/orig.jpg",
                    processedPath = "/tmp/proc.jpg"
                )
            )
        )
        val label = com.example.scanner.BatchQrSheetHelper.buildLabelForDocument(
            doc = doc,
            workflowStatus = com.example.scanner.DocumentWorkflowStatus.APPROVED,
            shelfPrefix = "Raf B-3"
        )
        assertEquals("DOC-0042", label.archiveCode)
        assertEquals("Onaylandı", label.statusLabel)
        assertEquals(1, label.pageCount)
        assertEquals("Raf B-3", label.shelfLocation)
        assertTrue(label.qrPayload.contains("Kod: DOC-0042"))
        assertTrue(label.qrPayload.contains("Belge: Kira Sözleşmesi"))
        assertTrue(label.qrPayload.contains("Durum: Onaylandı"))
        assertTrue(label.qrPayload.contains("Sayfa: 1"))
        assertTrue(label.qrPayload.contains("Konum: Raf B-3"))
    }

    @Test
    fun formatCompactOcrBadge_mapsLanguagesAndFallbacks() {
        assertEquals("", com.example.scanner.OnDeviceOcrEngine.formatCompactOcrBadge("   "))
        assertEquals(
            "OCR • TR",
            com.example.scanner.OnDeviceOcrEngine.formatCompactOcrBadge(
                "Bu belge için fatura tutarı ve ödeme bilgileri aşağıda yer almaktadır."
            )
        )
        assertEquals(
            "OCR • EN",
            com.example.scanner.OnDeviceOcrEngine.formatCompactOcrBadge(
                "This invoice is for the monthly subscription and payment details are below."
            )
        )
        assertEquals(
            "OCR • DE",
            com.example.scanner.OnDeviceOcrEngine.formatCompactOcrBadge(
                "Diese Rechnung ist für die monatliche Zahlung und enthält die Straße."
            )
        )
        assertEquals(
            "OCR",
            com.example.scanner.OnDeviceOcrEngine.formatCompactOcrBadge("12345 67890")
        )
    }

    @Test
    fun filesArchiveOcrLanguageFilters_extractCountSortAndMatch() {
        // 1. Extraction handles blank, numeric-only, and clear Turkish/English/German samples
        org.junit.Assert.assertNull(com.example.scanner.extractOcrLanguageCode("   "))
        org.junit.Assert.assertNull(com.example.scanner.extractOcrLanguageCode("123456 7890"))
        assertEquals(
            "tr",
            com.example.scanner.extractOcrLanguageCode(
                "Bu belge için fatura tutarı ve ödeme bilgileri aşağıda yer almaktadır."
            )
        )
        assertEquals(
            "en",
            com.example.scanner.extractOcrLanguageCode(
                "This invoice is for the monthly subscription and payment details are below."
            )
        )
        assertEquals(
            "de",
            com.example.scanner.extractOcrLanguageCode(
                "Diese Rechnung ist für die monatliche Zahlung und enthält die Straße."
            )
        )

        val trDoc1 = com.example.data.DocumentWithPages(
            document = com.example.data.DocumentEntity(
                id = 1L,
                title = "Fatura 1",
                extractedText = "Sayın müşteri toplam ödeme tutarı ve fatura detayları."
            ),
            pages = emptyList()
        )
        val trDoc2 = com.example.data.DocumentWithPages(
            document = com.example.data.DocumentEntity(
                id = 2L,
                title = "Sözleşme",
                extractedText = "İş sözleşmesi kapsamında aylık maaş ve çalışma saatleri belirlendi."
            ),
            pages = emptyList()
        )
        val enDoc = com.example.data.DocumentWithPages(
            document = com.example.data.DocumentEntity(
                id = 3L,
                title = "Contract",
                extractedText = "Please review the attached agreement and invoice payment terms."
            ),
            pages = emptyList()
        )
        val emptyOcrDoc = com.example.data.DocumentWithPages(
            document = com.example.data.DocumentEntity(id = 4L, title = "Boş", extractedText = ""),
            pages = emptyList()
        )

        // 2. Options sorted by descending document count
        val options = com.example.scanner.computeAvailableOcrLanguageFilters(
            listOf(enDoc, trDoc1, emptyOcrDoc, trDoc2)
        )
        assertEquals(listOf("tr", "en"), options.map { it.code })
        assertEquals(listOf("TR", "EN"), options.map { it.shortCode })
        assertEquals(listOf("Türkçe", "İngilizce"), options.map { it.displayName })
        assertEquals(listOf(2, 1), options.map { it.count })

        // 3. Matching checks null/blank as wildcard and supports case-insensitive target code
        assertTrue(com.example.scanner.matchesOcrLanguageFilter(trDoc1, null))
        assertTrue(com.example.scanner.matchesOcrLanguageFilter(emptyOcrDoc, "  "))
        assertTrue(com.example.scanner.matchesOcrLanguageFilter(trDoc1, "TR"))
        assertFalse(com.example.scanner.matchesOcrLanguageFilter(enDoc, "tr"))
        assertFalse(com.example.scanner.matchesOcrLanguageFilter(emptyOcrDoc, "tr"))
        assertTrue(com.example.scanner.computeAvailableOcrLanguageFilters(emptyList()).isEmpty())
    }

    @Test
    fun ocrSearchHighlightAndActiveLine_extractAndHighlightWithBoundsSafety() {
        val text = "Satır 1: Kira Faturası\nSatır 2: İŞ sözleşmesi ödemesi\nSatır 3: Sonuç"
        val ranges = com.example.ui.components.findTurkishMatchRanges(text, "is")
        assertTrue(ranges.isNotEmpty())

        // 1. Active line extraction returns trimmed line containing the match and handles invalid/null safely
        val activeLine = com.example.ui.components.extractActiveOcrMatchLine(text, ranges.first())
        assertEquals("Satır 2: İŞ sözleşmesi ödemesi", activeLine)
        assertEquals("", com.example.ui.components.extractActiveOcrMatchLine(text, null))
        assertEquals("", com.example.ui.components.extractActiveOcrMatchLine("", 0..2))
        assertEquals("Satır 3: Sonuç", com.example.ui.components.extractActiveOcrMatchLine(text, 999..1005))

        // 2. Highlighted AnnotatedString preserves text and emits active + secondary spans without throwing on out-of-range
        val activeBg = androidx.compose.ui.graphics.Color.Yellow
        val activeFg = androidx.compose.ui.graphics.Color.Black
        val matchBg = androidx.compose.ui.graphics.Color.Cyan
        val matchFg = androidx.compose.ui.graphics.Color.DarkGray

        val annotated = com.example.ui.components.buildOcrSearchHighlightedText(
            text = text,
            matchRanges = ranges + listOf(500..600), // out-of-bounds range must be safely clamped/ignored
            activeIndex = 0,
            activeBg = activeBg,
            activeFg = activeFg,
            matchBg = matchBg,
            matchFg = matchFg
        )
        assertEquals(text, annotated.text)
        assertEquals(ranges.size, annotated.spanStyles.size)
        assertEquals(activeBg, annotated.spanStyles.first().item.background)
        assertEquals(activeFg, annotated.spanStyles.first().item.color)
        if (annotated.spanStyles.size > 1) {
            assertEquals(matchBg, annotated.spanStyles[1].item.background)
            assertEquals(matchFg, annotated.spanStyles[1].item.color)
        }
    }

    @Test
    fun professionalEnhancementFilters_bwMagicGrayThresholdShadowAndPresets() {
        // 1. ScanFilter & badge labels for new professional modes
        assertEquals("S/B Sihirli", com.example.scanner.ScanFilter.BW_MAGIC_COLOR.shortLabel)
        assertEquals("Gri Eşik", com.example.scanner.ScanFilter.GRAY_THRESHOLD.shortLabel)
        assertEquals("S/B Sihirli", com.example.ui.components.formatScanFilterBadge("BW_MAGIC_COLOR"))
        assertEquals("Gri Eşik", com.example.ui.components.formatScanFilterBadge("GRAY_THRESHOLD"))

        // 2. B&W Magic Color pixel classifier: pure white paper, deep black ink, smooth edge ramp, noise guard
        assertEquals(
            255,
            com.example.scanner.DocumentImageProcessor.computeBwMagicColorPixel(
                luma = 215,
                localMean = 200f,
                localStdDev = 28f
            )
        )
        assertEquals(
            12,
            com.example.scanner.DocumentImageProcessor.computeBwMagicColorPixel(
                luma = 45,
                localMean = 195f,
                localStdDev = 40f
            )
        )
        // Smooth edge anti-aliasing produces intermediate value inside the transition band
        val edgeGray = com.example.scanner.DocumentImageProcessor.computeBwMagicColorPixel(
            luma = 166,
            localMean = 198f,
            localStdDev = 25f
        )
        assertTrue(edgeGray in 13..254)
        // Flat low-variance noise patch suppresses background gray to 255
        assertEquals(
            255,
            com.example.scanner.DocumentImageProcessor.computeBwMagicColorPixel(
                luma = 140,
                localMean = 145f,
                localStdDev = 2.0f
            )
        )

        // 3. Soft grayscale thresholding: snaps paper >= threshold to 255, keeps monotonic midtones
        assertEquals(
            255,
            com.example.scanner.DocumentImageProcessor.computeSoftGrayscaleThresholdValue(
                luma = 220,
                localBackground = 220f
            )
        )
        val darkInk = com.example.scanner.DocumentImageProcessor.computeSoftGrayscaleThresholdValue(
            luma = 30,
            localBackground = 220f
        )
        val midLow = com.example.scanner.DocumentImageProcessor.computeSoftGrayscaleThresholdValue(
            luma = 100,
            localBackground = 220f
        )
        val midHigh = com.example.scanner.DocumentImageProcessor.computeSoftGrayscaleThresholdValue(
            luma = 160,
            localBackground = 220f
        )
        assertTrue(darkInk in 0..12)
        assertTrue(darkInk < midLow && midLow < midHigh && midHigh < 255)
        // Positive threshold bias raises white cutoff -> darker output for same midtone
        val darkerBiased = com.example.scanner.DocumentImageProcessor.computeSoftGrayscaleThresholdValue(
            luma = 196,
            localBackground = 215f,
            thresholdBias = 0.20f
        )
        val cleanerBiased = com.example.scanner.DocumentImageProcessor.computeSoftGrayscaleThresholdValue(
            luma = 196,
            localBackground = 215f,
            thresholdBias = -0.20f
        )
        assertTrue(cleanerBiased > darkerBiased)

        // 4. Shadow removal gain & channel blending respect strength and bounds
        assertEquals(
            1f,
            com.example.scanner.DocumentImageProcessor.computeShadowRemovalGain(120f, strength = 0f),
            0.0001f
        )
        val fullGain = com.example.scanner.DocumentImageProcessor.computeShadowRemovalGain(124f, targetWhite = 248f, strength = 1f)
        val halfGain = com.example.scanner.DocumentImageProcessor.computeShadowRemovalGain(124f, targetWhite = 248f, strength = 0.5f)
        assertEquals(2.0f, fullGain, 0.01f)
        assertEquals(1.5f, halfGain, 0.01f)
        assertEquals(150, com.example.scanner.DocumentImageProcessor.blendShadowCleanedChannel(100, 200, 0.5f))

        // 5. CustomEnhancePreset round-trips shadowStrength & thresholdBias and decodes legacy 6-field payloads
        val preset = com.example.ui.components.CustomEnhancePreset(
            id = "p_magic",
            name = "Arşiv S/B",
            filter = com.example.scanner.ScanFilter.BW_MAGIC_COLOR,
            brightness = 0.05f,
            contrast = 1.15f,
            shadowCleanEnabled = true,
            shadowStrength = 0.75f,
            thresholdBias = -0.10f
        )
        val encoded = com.example.ui.components.encodeCustomEnhancePresets(listOf(preset))
        val decoded = com.example.ui.components.decodeCustomEnhancePresets(encoded)
        assertEquals(1, decoded.size)
        assertEquals(com.example.scanner.ScanFilter.BW_MAGIC_COLOR, decoded.first().filter)
        assertEquals(0.75f, decoded.first().shadowStrength, 0.01f)
        assertEquals(-0.10f, decoded.first().thresholdBias, 0.01f)

        val legacyEncoded = "ep_1\u001FEski Ayar\u001F${com.example.scanner.ScanFilter.GRAY_THRESHOLD.name}\u001F0.000\u001F1.000\u001F1"
        val legacyDecoded = com.example.ui.components.decodeCustomEnhancePresets(legacyEncoded)
        assertEquals(1, legacyDecoded.size)
        assertEquals(1f, legacyDecoded.first().shadowStrength, 0.001f)
        assertEquals(0f, legacyDecoded.first().thresholdBias, 0.001f)
    }

    @Test
    fun filterPresetDescription_supportsThresholdAndShadowHelpers_coverAllFilters() {
        val descriptions = com.example.scanner.ScanFilter.entries.map {
            com.example.ui.components.filterPresetDescription(it)
        }
        assertTrue(descriptions.all { it.isNotBlank() })
        assertEquals(com.example.scanner.ScanFilter.entries.size, descriptions.toSet().size)

        assertTrue(com.example.ui.components.supportsThresholdTuning(com.example.scanner.ScanFilter.BW))
        assertTrue(com.example.ui.components.supportsThresholdTuning(com.example.scanner.ScanFilter.BW_MAGIC_COLOR))
        assertTrue(com.example.ui.components.supportsThresholdTuning(com.example.scanner.ScanFilter.GRAY_THRESHOLD))
        assertFalse(com.example.ui.components.supportsThresholdTuning(com.example.scanner.ScanFilter.ORIGINAL))
        assertFalse(com.example.ui.components.supportsThresholdTuning(com.example.scanner.ScanFilter.AUTO))

        assertTrue(com.example.ui.components.supportsShadowStrengthTuning(com.example.scanner.ScanFilter.MAGIC_COLOR, false))
        assertTrue(com.example.ui.components.supportsShadowStrengthTuning(com.example.scanner.ScanFilter.ORIGINAL, true))
        assertFalse(com.example.ui.components.supportsShadowStrengthTuning(com.example.scanner.ScanFilter.VIVID, false))
    }

    @Test
    fun clampSplitCompareRatio_clampsBoundsAndHandlesNaN() {
        assertEquals(0.5f, com.example.ui.components.clampSplitCompareRatio(Float.NaN), 0.0001f)
        assertEquals(0.5f, com.example.ui.components.clampSplitCompareRatio(Float.POSITIVE_INFINITY), 0.0001f)
        assertEquals(0.08f, com.example.ui.components.clampSplitCompareRatio(-0.5f), 0.0001f)
        assertEquals(0.92f, com.example.ui.components.clampSplitCompareRatio(1.4f), 0.0001f)
        assertEquals(0.62f, com.example.ui.components.clampSplitCompareRatio(0.62f), 0.0001f)
        assertEquals(0.25f, com.example.ui.components.clampSplitCompareRatio(0.10f, minRatio = 0.25f, maxRatio = 0.75f), 0.0001f)
    }

    @Test
    fun pdfToolHelpers_sanitizeFilenamesAndSafeBounds() {
        assertEquals("Birlestirilmis_PDF", com.example.scanner.sanitizeMergedPdfOutputName("   "))
        assertEquals("Birlestirilmis_PDF", com.example.scanner.sanitizeMergedPdfOutputName("***/\\?.pdf"))
        assertEquals(
            "Sözleşme_2026_Final",
            com.example.scanner.sanitizeMergedPdfOutputName("  Sözleşme 2026/Final.PDF  ")
        )
        assertTrue(
            com.example.scanner.sanitizeMergedPdfOutputName("A".repeat(80)).length <= 40
        )

        assertEquals("Kucultulmus_PDF", com.example.scanner.sanitizeCompressedPdfBaseName("   "))
        assertEquals(
            "Vergi_Beyannamesi",
            com.example.scanner.sanitizeCompressedPdfBaseName("Vergi  Beyannamesi?.pdf")
        )
        assertTrue(
            com.example.scanner.sanitizeCompressedPdfBaseName("B".repeat(80)).length <= 36
        )
    }

    @Test
    fun recommendEnhancePresetFromMetrics_coversLightingShadowColorContrastAndNaN() {
        val darkMono = com.example.ui.components.recommendEnhancePresetFromMetrics(
            meanLuma = 92f,
            lumaStdDev = 35f,
            shadowGradient = 14f,
            colorfulRatio = 0.05f
        )
        assertEquals(com.example.scanner.ScanFilter.LOW_LIGHT_ADAPTIVE, darkMono.filter)
        assertTrue(darkMono.enableShadowClean)

        val darkColor = com.example.ui.components.recommendEnhancePresetFromMetrics(
            meanLuma = 95f,
            lumaStdDev = 40f,
            shadowGradient = 15f,
            colorfulRatio = 0.34f
        )
        assertEquals(com.example.scanner.ScanFilter.NIGHT_ENHANCE, darkColor.filter)
        assertTrue(darkColor.enableShadowClean)

        val shadowMono = com.example.ui.components.recommendEnhancePresetFromMetrics(
            meanLuma = 175f,
            lumaStdDev = 48f,
            shadowGradient = 28f,
            colorfulRatio = 0.08f
        )
        assertEquals(com.example.scanner.ScanFilter.BW_MAGIC_COLOR, shadowMono.filter)
        assertTrue(shadowMono.enableShadowClean)

        val shadowColor = com.example.ui.components.recommendEnhancePresetFromMetrics(
            meanLuma = 180f,
            lumaStdDev = 50f,
            shadowGradient = 26f,
            colorfulRatio = 0.30f
        )
        assertEquals(com.example.scanner.ScanFilter.MAGIC_COLOR, shadowColor.filter)
        assertTrue(shadowColor.enableShadowClean)

        val brightColor = com.example.ui.components.recommendEnhancePresetFromMetrics(
            meanLuma = 195f,
            lumaStdDev = 55f,
            shadowGradient = 6f,
            colorfulRatio = 0.31f
        )
        assertEquals(com.example.scanner.ScanFilter.MAGIC_COLOR, brightColor.filter)
        assertFalse(brightColor.enableShadowClean)

        val fadedLowContrast = com.example.ui.components.recommendEnhancePresetFromMetrics(
            meanLuma = 185f,
            lumaStdDev = 28f,
            shadowGradient = 5f,
            colorfulRatio = 0.06f
        )
        assertEquals(com.example.scanner.ScanFilter.GRAY_THRESHOLD, fadedLowContrast.filter)
        assertFalse(fadedLowContrast.enableShadowClean)

        val crispDefault = com.example.ui.components.recommendEnhancePresetFromMetrics(
            meanLuma = 200f,
            lumaStdDev = 65f,
            shadowGradient = 6f,
            colorfulRatio = 0.05f
        )
        assertEquals(com.example.scanner.ScanFilter.BW_MAGIC_COLOR, crispDefault.filter)
        assertFalse(crispDefault.enableShadowClean)

        val nonFiniteSafe = com.example.ui.components.recommendEnhancePresetFromMetrics(
            meanLuma = Float.NaN,
            lumaStdDev = Float.POSITIVE_INFINITY,
            shadowGradient = Float.NEGATIVE_INFINITY,
            colorfulRatio = Float.NaN
        )
        assertEquals(com.example.scanner.ScanFilter.BW_MAGIC_COLOR, nonFiniteSafe.filter)
        assertFalse(nonFiniteSafe.enableShadowClean)
        assertTrue(nonFiniteSafe.reasonLabel.isNotBlank())
    }

    @Test
    fun externalPdfSplitterHelper_parsePageRangeAndSanitizeName_handleEdgeCases() {
        assertEquals(
            listOf(1, 2, 3, 5, 4),
            com.example.scanner.ExternalPdfSplitterHelper.parsePageRange("1-3, 5, 3, 4-2", maxPage = 10)
                .take(5)
        )
        // Reversed bounds & deduplication preserve valid 1..maxPage order of appearance
        assertEquals(
            listOf(1, 2, 3, 5, 4),
            com.example.scanner.ExternalPdfSplitterHelper.parsePageRange("1-3, 5, 3, 4-2, 99, 0, abc", maxPage = 5)
        )
        assertEquals(
            emptyList<Int>(),
            com.example.scanner.ExternalPdfSplitterHelper.parsePageRange("   ", maxPage = 10)
        )
        assertEquals(
            emptyList<Int>(),
            com.example.scanner.ExternalPdfSplitterHelper.parsePageRange("1-3", maxPage = 0)
        )

        assertEquals(
            "Varsayilan_Ad",
            com.example.scanner.ExternalPdfSplitterHelper.sanitizeName("   ", "Varsayilan_Ad")
        )
        assertEquals(
            "Varsayilan_Ad",
            com.example.scanner.ExternalPdfSplitterHelper.sanitizeName("***/\\?.pdf", "Varsayilan_Ad")
        )
        assertEquals(
            "Rapor_2026_Final",
            com.example.scanner.ExternalPdfSplitterHelper.sanitizeName("  Rapor 2026/Final.PDF  ", "Varsayilan_Ad")
        )
        assertEquals(
            "Arsiv_Paketi",
            com.example.scanner.ExternalPdfSplitterHelper.sanitizeName("Arsiv\\Paketi.zip", "Varsayilan_Ad")
        )
        assertTrue(
            com.example.scanner.ExternalPdfSplitterHelper.sanitizeName("C".repeat(60), "Varsayilan_Ad").length <= 36
        )
    }

    @Test
    fun documentEdgeDetector_lowLightStretchAdaptiveSmoothingAndPerspectiveBalance() {
        val w = 160
        val h = 200
        // Ultra-low-light document (compressed 32..46 luma signal)
        val dimDoc = FloatArray(w * h) { i ->
            val x = i % w
            val y = i / w
            if (x in 24..136 && y in 28..172) 45f else 32f
        }
        val dimRes = com.example.scanner.DocumentEdgeDetector.detectFromLuminanceGrid(dimDoc, w, h)
        assertTrue(dimRes.detected)
        assertTrue(com.example.scanner.DocumentEdgeDetector.isValidConvexQuad(dimRes.quad))

        // Uniform dim frame must still return undetected
        val dimFlat = FloatArray(w * h) { 36f }
        val dimFlatRes = com.example.scanner.DocumentEdgeDetector.detectFromLuminanceGrid(dimFlat, w, h)
        assertFalse(dimFlatRes.detected)

        // Adaptive quad smoothing damps jitter more strongly in low light + level
        val prev = com.example.scanner.DocumentQuad(
            topLeft = com.example.scanner.NormPoint(0.10f, 0.15f),
            topRight = com.example.scanner.NormPoint(0.90f, 0.15f),
            bottomRight = com.example.scanner.NormPoint(0.90f, 0.85f),
            bottomLeft = com.example.scanner.NormPoint(0.10f, 0.85f)
        )
        val jittered = com.example.scanner.DocumentQuad(
            topLeft = com.example.scanner.NormPoint(0.13f, 0.17f),
            topRight = com.example.scanner.NormPoint(0.88f, 0.16f),
            bottomRight = com.example.scanner.NormPoint(0.89f, 0.83f),
            bottomLeft = com.example.scanner.NormPoint(0.12f, 0.84f)
        )
        val lowLightSmoothed = com.example.scanner.DocumentEdgeDetector.smoothQuadAdaptive(
            previous = prev,
            current = jittered,
            isLowLight = true,
            isLevel = true
        )
        val brightShifted = com.example.scanner.DocumentQuad(
            topLeft = com.example.scanner.NormPoint(0.22f, 0.25f),
            topRight = com.example.scanner.NormPoint(0.86f, 0.25f),
            bottomRight = com.example.scanner.NormPoint(0.86f, 0.80f),
            bottomLeft = com.example.scanner.NormPoint(0.22f, 0.80f)
        )
        val brightSmoothed = com.example.scanner.DocumentEdgeDetector.smoothQuadAdaptive(
            previous = prev,
            current = brightShifted,
            isLowLight = false,
            isLevel = false
        )
        assertTrue(lowLightSmoothed.topLeft.x - prev.topLeft.x < 0.01f)
        assertTrue(brightSmoothed.topLeft.x - prev.topLeft.x > 0.04f)

        // Perspective balance score: rectangle ~= 1.0, tilted trapezoid < 0.85
        assertEquals(1f, com.example.scanner.DocumentEdgeDetector.evaluateQuadPerspectiveBalance(prev), 0.01f)
        val skewed = com.example.scanner.DocumentQuad(
            topLeft = com.example.scanner.NormPoint(0.25f, 0.20f),
            topRight = com.example.scanner.NormPoint(0.75f, 0.20f),
            bottomRight = com.example.scanner.NormPoint(0.95f, 0.85f),
            bottomLeft = com.example.scanner.NormPoint(0.05f, 0.85f)
        )
        assertTrue(com.example.scanner.DocumentEdgeDetector.evaluateQuadPerspectiveBalance(skewed) < 0.85f)
    }

    @Test
    fun animatedCornerAndGridSpecs_boostLowLightVisibilityAndSignalLevel() {
        val searchBright = com.example.ui.components.computeAnimatedCornerFrameSpec(
            baseLegLengthPx = 40f,
            breathFraction = 0.8f,
            lockProgress = 0f,
            isLowLight = false,
            detected = false
        )
        val searchDim = com.example.ui.components.computeAnimatedCornerFrameSpec(
            baseLegLengthPx = 40f,
            breathFraction = 0.8f,
            lockProgress = 0f,
            isLowLight = true,
            detected = false
        )
        val lockedDim = com.example.ui.components.computeAnimatedCornerFrameSpec(
            baseLegLengthPx = 40f,
            breathFraction = 0.5f,
            lockProgress = 0.9f,
            isLowLight = true,
            detected = true
        )
        assertTrue(searchDim.glowAlpha > searchBright.glowAlpha)
        assertTrue(searchDim.legLengthPx > searchBright.legLengthPx)
        assertTrue(lockedDim.strokeWidthPx > searchDim.strokeWidthPx)
        assertEquals(0f, lockedDim.insetFractionOffset, 0.0001f)

        val gridBright = com.example.ui.components.computeGridOverlayVisibilitySpec(
            isLowLight = false,
            isPerspectiveLevel = false
        )
        val gridDim = com.example.ui.components.computeGridOverlayVisibilitySpec(
            isLowLight = true,
            isPerspectiveLevel = false
        )
        val gridLevel = com.example.ui.components.computeGridOverlayVisibilitySpec(
            isLowLight = true,
            isPerspectiveLevel = true
        )
        assertTrue(gridDim.primaryLineAlpha > gridBright.primaryLineAlpha)
        assertTrue(gridDim.crosshairAlpha > gridBright.crosshairAlpha)
        assertEquals(com.example.ui.theme.ScannerWarningAmber, gridDim.guideAccentColor)
        assertEquals(com.example.ui.theme.ScannerLevelGreen, gridLevel.guideAccentColor)
    }

    @Test
    fun computeScaledHitRadius_scalesInverselyAndGuardsInvalidInputs() {
        assertEquals(48f, com.example.ui.components.computeScaledHitRadius(48f, 1f), 0.01f)
        assertEquals(24f, com.example.ui.components.computeScaledHitRadius(48f, 2f), 0.01f)
        assertEquals(12f, com.example.ui.components.computeScaledHitRadius(48f, 4f), 0.01f)
        // Clamped max scale = 6f
        assertEquals(8f, com.example.ui.components.computeScaledHitRadius(48f, 12f), 0.01f)
        // Clamped min scale = 1f
        assertEquals(48f, com.example.ui.components.computeScaledHitRadius(48f, 0.25f), 0.01f)
        // Non-finite zoom falls back to 1f and tiny base radius clamps to 8f
        assertEquals(48f, com.example.ui.components.computeScaledHitRadius(48f, Float.NaN), 0.01f)
        assertEquals(4f, com.example.ui.components.computeScaledHitRadius(2f, 2f), 0.01f)
    }

    @Test
    fun shouldShowLowLightTorchPrompt_handlesBrightnessAndCameraStates() {
        assertTrue(com.example.ui.screens.shouldShowLowLightTorchPrompt(42f, torchEnabled = false, isCapturing = false, hasError = false))
        org.junit.Assert.assertFalse(com.example.ui.screens.shouldShowLowLightTorchPrompt(65f, torchEnabled = false, isCapturing = false, hasError = false))
        org.junit.Assert.assertFalse(com.example.ui.screens.shouldShowLowLightTorchPrompt(120f, torchEnabled = false, isCapturing = false, hasError = false))
        org.junit.Assert.assertFalse(com.example.ui.screens.shouldShowLowLightTorchPrompt(30f, torchEnabled = true, isCapturing = false, hasError = false))
        org.junit.Assert.assertFalse(com.example.ui.screens.shouldShowLowLightTorchPrompt(30f, torchEnabled = false, isCapturing = true, hasError = false))
        org.junit.Assert.assertFalse(com.example.ui.screens.shouldShowLowLightTorchPrompt(30f, torchEnabled = false, isCapturing = false, hasError = true))
        org.junit.Assert.assertFalse(com.example.ui.screens.shouldShowLowLightTorchPrompt(null, torchEnabled = false, isCapturing = false, hasError = false))
        org.junit.Assert.assertFalse(com.example.ui.screens.shouldShowLowLightTorchPrompt(Float.NaN, torchEnabled = false, isCapturing = false, hasError = false))
    }

    @Test
    fun evaluateCropSkewWarning_detectsMildAndSevereSkewAndSkipsNonConvex() {
        val balanced = com.example.ui.components.QuadAspectSummary(
            estimatedWidthPx = 1000,
            estimatedHeightPx = 1414,
            aspectRatio = 0.707f,
            formatLabel = "A4",
            skewPercent = 5,
            coveragePercent = 70,
            isConvex = true
        )
        org.junit.Assert.assertNull(com.example.ui.components.evaluateCropSkewWarning(balanced, 0.94f))

        val mild = balanced.copy(skewPercent = 18)
        val mildWarning = com.example.ui.components.evaluateCropSkewWarning(mild, 0.76f)
        requireNotNull(mildWarning)
        org.junit.Assert.assertFalse(mildWarning.isSevere)
        assertEquals(76, mildWarning.balancePercent)
        assertTrue(mildWarning.message.contains("Hafif perspektif"))

        val severe = balanced.copy(skewPercent = 31)
        val severeWarning = com.example.ui.components.evaluateCropSkewWarning(severe, 0.62f)
        requireNotNull(severeWarning)
        assertTrue(severeWarning.isSevere)
        assertEquals(62, severeWarning.balancePercent)
        assertTrue(severeWarning.message.contains("Belirgin perspektif"))

        val nonConvex = severe.copy(isConvex = false)
        org.junit.Assert.assertNull(com.example.ui.components.evaluateCropSkewWarning(nonConvex, 0.50f))

        // Non-finite perspectiveBalance falls back safely to 1f (balanced unless skewPercent trips)
        org.junit.Assert.assertNull(com.example.ui.components.evaluateCropSkewWarning(balanced, Float.NaN))
    }

    @Test
    fun computeBatchCropSummaryAndLabel_tracksAdjustedAiAndFullFramePages() {
        val emptySummary = com.example.ui.components.computeBatchCropSummary(emptyList())
        assertEquals("", com.example.ui.components.formatBatchCropSummaryLabel(emptySummary))

        val aiQuad = com.example.scanner.DocumentQuad(
            topLeft = com.example.scanner.NormPoint(0.12f, 0.10f),
            topRight = com.example.scanner.NormPoint(0.88f, 0.11f),
            bottomRight = com.example.scanner.NormPoint(0.89f, 0.90f),
            bottomLeft = com.example.scanner.NormPoint(0.11f, 0.89f)
        )
        val singlePage = listOf(
            com.example.scanner.PendingScanPage(id = "1", originalPath = "/tmp/1.jpg", quad = aiQuad, aiDetected = true)
        )
        assertEquals("", com.example.ui.components.formatBatchCropSummaryLabel(com.example.ui.components.computeBatchCropSummary(singlePage)))

        val batch = listOf(
            com.example.scanner.PendingScanPage(id = "1", originalPath = "/tmp/1.jpg", quad = aiQuad, aiDetected = true),
            com.example.scanner.PendingScanPage(id = "2", originalPath = "/tmp/2.jpg", quad = com.example.scanner.DocumentQuad.fullFrame()),
            com.example.scanner.PendingScanPage(id = "3", originalPath = "/tmp/3.jpg", croppedPath = "/tmp/3_c.jpg"),
            com.example.scanner.PendingScanPage(id = "4", originalPath = "/tmp/4.jpg") // untouched default
        )
        val summary = com.example.ui.components.computeBatchCropSummary(batch)
        assertEquals(4, summary.totalPages)
        assertEquals(2, summary.croppedOrAdjustedCount)
        assertEquals(1, summary.aiDetectedCount)
        assertEquals(1, summary.fullFrameCount)
        assertEquals("2/4 kırpıldı • 1 YZ • 1 tam kare", com.example.ui.components.formatBatchCropSummaryLabel(summary))
    }

    @Test
    fun computeCameraContentRect_handlesFitCenterFillCenterAndInvalidDims() {
        // 1080x2400 portrait screen displaying 3:4 (0.75) sensor frame
        val fit = com.example.ui.screens.computeCameraContentRect(
            viewWidth = 1080f,
            viewHeight = 2400f,
            frameAspect = 0.75f,
            isFitCenter = true
        )
        assertEquals(1080f, fit.width, 0.01f)
        assertEquals(1440f, fit.height, 0.01f)
        assertEquals(0f, fit.left, 0.01f)
        assertEquals(480f, fit.top, 0.01f)

        val fill = com.example.ui.screens.computeCameraContentRect(
            viewWidth = 1080f,
            viewHeight = 2400f,
            frameAspect = 0.75f,
            isFitCenter = false
        )
        assertEquals(1800f, fill.width, 0.01f)
        assertEquals(2400f, fill.height, 0.01f)
        assertEquals(-360f, fill.left, 0.01f)
        assertEquals(0f, fill.top, 0.01f)

        val invalid = com.example.ui.screens.computeCameraContentRect(
            viewWidth = 800f,
            viewHeight = 1200f,
            frameAspect = Float.NaN
        )
        assertEquals(0f, invalid.left, 0.01f)
        assertEquals(800f, invalid.width, 0.01f)
        assertEquals(1200f, invalid.height, 0.01f)
    }

    @Test
    fun buildCameraZoomStopsAndFormatLabel_includesUltraWideWhenSupported() {
        val ultraWideStops = com.example.ui.screens.buildCameraZoomStops(minZoomRatio = 0.5f, maxZoomRatio = 4.0f)
        assertEquals(listOf(0.6f, 1.0f, 1.5f, 2.0f), ultraWideStops)

        val subtleWideStops = com.example.ui.screens.buildCameraZoomStops(minZoomRatio = 0.7f, maxZoomRatio = 1.6f)
        assertEquals(listOf(0.7f, 1.0f, 1.5f), subtleWideStops)

        val standardStops = com.example.ui.screens.buildCameraZoomStops(minZoomRatio = 1.0f, maxZoomRatio = 2.0f)
        assertEquals(listOf(1.0f, 1.5f, 2.0f), standardStops)

        val nanStops = com.example.ui.screens.buildCameraZoomStops(minZoomRatio = Float.NaN, maxZoomRatio = Float.NaN)
        assertEquals(listOf(1.0f, 1.5f, 2.0f), nanStops)

        assertEquals("0.6x", com.example.ui.screens.formatZoomLabel(0.6f))
        assertEquals("1.0x", com.example.ui.screens.formatZoomLabel(Float.NaN))
        assertEquals("1.5x", com.example.ui.screens.formatZoomLabel(1.52f))
    }

    @Test
    fun computeRectifiedOutputDimensions_compensatesForeshorteningAndClampsMaxDim() {
        val straight = com.example.scanner.DocumentImageProcessor.computeRectifiedOutputDimensions(
            topWidth = 1000f,
            bottomWidth = 1020f,
            leftHeight = 1400f,
            rightHeight = 1410f,
            maxOutputDimPx = 3000
        )
        assertEquals(1020 to 1410, straight)

        // Strongly tilted trapezoid (top edge narrower due to camera angle) boosts height
        val trapezoid = com.example.scanner.DocumentImageProcessor.computeRectifiedOutputDimensions(
            topWidth = 700f,
            bottomWidth = 1050f,
            leftHeight = 1200f,
            rightHeight = 1200f,
            maxOutputDimPx = 3000
        )
        assertEquals(1050, trapezoid.first)
        assertTrue("Expected foreshortening height boost > 1200, got ${trapezoid.second}", trapezoid.second > 1500)

        // Respects maxOutputDimPx cap
        val clamped = com.example.scanner.DocumentImageProcessor.computeRectifiedOutputDimensions(
            topWidth = 2400f,
            bottomWidth = 2400f,
            leftHeight = 3600f,
            rightHeight = 3600f,
            maxOutputDimPx = 1800
        )
        assertEquals(1800, maxOf(clamped.first, clamped.second))
        assertEquals(1200, minOf(clamped.first, clamped.second))
    }

    @Test
    fun estimateRotationCorrectionAngle_selectsConvincingPeakAndIgnoresNoise() {
        val strongPeak = com.example.scanner.DocumentImageProcessor.estimateRotationCorrectionAngle(
            scoredAngles = listOf(-12.0f to 1420.0, -6.0f to 1100.0, 4.0f to 980.0),
            zeroScore = 1000.0
        )
        assertEquals(-12.0f, strongPeak, 0.001f)

        val weakPeak = com.example.scanner.DocumentImageProcessor.estimateRotationCorrectionAngle(
            scoredAngles = listOf(-10.0f to 1020.0, 5.0f to 1015.0),
            zeroScore = 1000.0
        )
        assertEquals(0f, weakPeak, 0.001f)

        val tinyAngle = com.example.scanner.DocumentImageProcessor.estimateRotationCorrectionAngle(
            scoredAngles = listOf(0.2f to 1500.0),
            zeroScore = 1000.0
        )
        assertEquals(0f, tinyAngle, 0.001f)

        val invalid = com.example.scanner.DocumentImageProcessor.estimateRotationCorrectionAngle(
            scoredAngles = emptyList(),
            zeroScore = Double.NaN
        )
        assertEquals(0f, invalid, 0.001f)
    }

    @Test
    fun estimateHorizontalShearCorrection_rejectsNoiseAndAcceptsConsistentTilt() {
        val consistent = com.example.scanner.DocumentImageProcessor.estimateHorizontalShearCorrection(
            listOf(0.08f, 0.09f, 0.085f, 0.075f, 0.095f, -0.15f)
        )
        assertEquals(0.085f, consistent, 0.006f)

        val noisy = com.example.scanner.DocumentImageProcessor.estimateHorizontalShearCorrection(
            listOf(-0.14f, 0.12f, -0.09f, 0.15f, 0.02f, -0.11f)
        )
        assertEquals(0f, noisy, 0.001f)

        val tiny = com.example.scanner.DocumentImageProcessor.estimateHorizontalShearCorrection(
            listOf(0.008f, 0.010f, 0.009f, 0.012f)
        )
        assertEquals(0f, tiny, 0.001f)

        val tooFew = com.example.scanner.DocumentImageProcessor.estimateHorizontalShearCorrection(
            listOf(0.09f, 0.09f, 0.09f)
        )
        assertEquals(0f, tooFew, 0.001f)
    }

    @Test
    fun computeManualStraightenFitScale_preventsCornerClippingAndHandlesInvalidInputs() {
        val identity = com.example.scanner.DocumentImageProcessor.computeManualStraightenFitScale(
            width = 1000f,
            height = 1400f,
            rotationDeg = 0f,
            shearX = 0f
        )
        assertEquals(1.0f, identity, 0.001f)

        val tilted = com.example.scanner.DocumentImageProcessor.computeManualStraightenFitScale(
            width = 1000f,
            height = 1400f,
            rotationDeg = 10f,
            shearX = 0.12f
        )
        assertTrue("Expected fitScale < 1f for tilted+sheared doc, got $tilted", tilted < 0.96f && tilted >= 0.72f)

        val nanSafe = com.example.scanner.DocumentImageProcessor.computeManualStraightenFitScale(
            width = Float.NaN,
            height = 1400f,
            rotationDeg = Float.POSITIVE_INFINITY,
            shearX = Float.NaN
        )
        assertEquals(1.0f, nanSafe, 0.001f)
    }

    @Test
    fun computeQuadEdgeTiltDegreesAndLabel_detectsStraightAndTiltedQuads() {
        val straight = com.example.scanner.DocumentQuad.defaultInset(0.05f)
        val straightDeg = com.example.ui.components.computeQuadEdgeTiltDegrees(straight)
        assertEquals(0f, straightDeg, 0.05f)
        assertEquals("Düz", com.example.ui.components.formatQuadTiltBadgeLabel(straightDeg))

        val tilted = com.example.scanner.DocumentQuad(
            topLeft = com.example.scanner.NormPoint(0.10f, 0.10f),
            topRight = com.example.scanner.NormPoint(0.90f, 0.18f), // dy=0.08, dx=0.80 => ~5.71 deg
            bottomRight = com.example.scanner.NormPoint(0.90f, 0.90f),
            bottomLeft = com.example.scanner.NormPoint(0.10f, 0.90f)
        )
        val tiltedDeg = com.example.ui.components.computeQuadEdgeTiltDegrees(tilted)
        assertTrue("Expected ~5.7° tilt, got $tiltedDeg", tiltedDeg in 5.4f..6.0f)
        assertEquals("Eğim: 5.7°", com.example.ui.components.formatQuadTiltBadgeLabel(tiltedDeg))
        assertEquals("Düz", com.example.ui.components.formatQuadTiltBadgeLabel(Float.NaN))
    }

    @Test
    fun computeSafePdfRenderSize_capsTotalPixelsAndPreservesAspect() {
        // Standard A4 (595x842 pt) at 150 DPI (scale = 2.083) => ~1239x1754 (< 16 MP)
        val a4 = com.example.scanner.PdfHighResImageHelper.computeSafePdfRenderSize(
            pageWidthPts = 595,
            pageHeightPts = 842,
            targetScale = 150f / 72f,
            maxDimPx = 3000
        )
        assertEquals(1239, a4.first)
        assertEquals(1754, a4.second)

        // Huge square 5000x5000 target capped at 16 MP => 4000x4000 max
        val hugeSquare = com.example.scanner.PdfHighResImageHelper.computeSafePdfRenderSize(
            pageWidthPts = 2000,
            pageHeightPts = 2000,
            targetScale = 3.0f,
            maxDimPx = 5000,
            maxTotalPixels = 16_000_000L
        )
        assertTrue(
            "Expected pixel count <= 16M, got ${hugeSquare.first}x${hugeSquare.second}",
            hugeSquare.first.toLong() * hugeSquare.second.toLong() <= 16_000_000L
        )
        assertEquals(hugeSquare.first, hugeSquare.second)

        // Invalid/zero dimensions stay bounded and positive
        val tiny = com.example.scanner.PdfHighResImageHelper.computeSafePdfRenderSize(
            pageWidthPts = 0,
            pageHeightPts = -5,
            targetScale = Float.NaN,
            maxDimPx = 2000
        )
        assertEquals(1 to 1, tiny)
    }
}


