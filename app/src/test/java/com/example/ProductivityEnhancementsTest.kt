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
}





