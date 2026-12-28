package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.flow.first
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

  @Test
  fun `read string from context`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertTrue("Expected non-blank app_name", appName.isNotBlank())
  }

  @Test
  fun `stores recover defaults and record CrashGuard entries on malformed json`() {
    val context = ApplicationProvider.getApplicationContext<Context>()

    context.getSharedPreferences("docscanner_workflow_presets", Context.MODE_PRIVATE)
      .edit().putString("presets_json", "{corrupt_json").commit()
    context.getSharedPreferences("docscanner_checklists", Context.MODE_PRIVATE)
      .edit().putString("doc_42", "{broken_checklist").commit()
    context.getSharedPreferences("docscanner_tools_prefs", Context.MODE_PRIVATE)
      .edit().putString("pinned_tool_ids", "{broken_pinned").commit()

    java.io.File(context.filesDir, "saved_contacts.json").writeText("{bad_contacts")
    java.io.File(context.filesDir, "inventory_items.json").writeText("{bad_inventory")
    java.io.File(context.filesDir, "page_bookmarks.json").writeText("[not_an_object")

    val presetsStore = com.example.data.WorkflowPresetsStore(context)
    val checklistStore = com.example.data.DocumentChecklistStore(context)
    val toolsStore = com.example.data.ToolsPreferencesStore(context)
    val contacts = com.example.scanner.ContactsDirectoryStore.loadAll(context)
    val inventory = com.example.scanner.InventoryStore.loadAll(context)
    val bookmarks = com.example.scanner.PageBookmarkStore.loadAll(context)

    assertTrue(presetsStore.presets.value.isNotEmpty())
    assertTrue(checklistStore.itemsFor(42L).isEmpty())
    assertTrue(toolsStore.pinnedToolIds.value.isEmpty())
    assertTrue(contacts.isEmpty())
    assertTrue(inventory.isEmpty())
    assertTrue(bookmarks.isEmpty())

    val sources = com.example.core.CrashGuard.reportHistory.value.map { it.source }
    assertTrue(sources.any { it.contains("İş Akışı Ön Ayarları") })
    assertTrue(sources.any { it.contains("Belge Kontrol Listesi") })
    assertTrue(sources.any { it.contains("Araç Tercihleri") })
    assertTrue(sources.any { it.contains("Kişi Rehberi") })
    assertTrue(sources.any { it.contains("Envanter Kayıtları") })
    assertTrue(sources.any { it.contains("Sayfa Yer İmleri") })
  }

  @Test
  fun `ocr preferences quality audit and txt export work safely`() = kotlinx.coroutines.runBlocking {
    val context = ApplicationProvider.getApplicationContext<Context>()

    // 1. SettingsPreferences persists defaultOcrEngine and lowLightSuggestionsEnabled
    val prefs = com.example.data.SettingsPreferences(context)
    prefs.setDefaultOcrEngine(com.example.scanner.OcrEngineMode.AI_CLOUD)
    prefs.setLowLightSuggestionsEnabled(false)
    val saved = prefs.settings.first()
    org.junit.Assert.assertEquals(com.example.scanner.OcrEngineMode.AI_CLOUD, saved.defaultOcrEngine)
    org.junit.Assert.assertEquals(false, saved.lowLightSuggestionsEnabled)

    // Restore defaults for cleanliness
    prefs.setDefaultOcrEngine(com.example.scanner.OcrEngineMode.ON_DEVICE)
    prefs.setLowLightSuggestionsEnabled(true)

    // 2. ScanQualityAuditHelper handles missing files gracefully
    val doc = com.example.data.DocumentWithPages(
      document = com.example.data.DocumentEntity(
        id = 99L,
        title = "Eksik Dosya Testi",
        extractedText = ""
      ),
      pages = listOf(
        com.example.data.PageEntity(
          id = 1L,
          documentId = 99L,
          pageIndex = 0,
          originalPath = "/nonexistent/orig.jpg",
          processedPath = "/nonexistent/proc.jpg"
        )
      )
    )
    val audit = com.example.scanner.ScanQualityAuditHelper.auditDocument(
      context = context,
      doc = doc,
      workflowStatus = com.example.scanner.DocumentWorkflowStatus.NONE
    )
    org.junit.Assert.assertEquals(com.example.scanner.QualityAuditSeverity.FAIL, audit.severity)
    assertTrue(audit.pageMetrics.first().issues.isNotEmpty())

    // 3. StorageHygieneHelper handles missing dirs safely with context
    val missingDir = java.io.File(context.cacheDir, "missing_hygiene_${System.nanoTime()}")
    val (summary, files) = com.example.scanner.StorageHygieneHelper.scanTempAndOrphanFiles(
      exportDir = missingDir,
      tempDir = missingDir,
      scansDir = missingDir,
      referencedPaths = emptySet(),
      context = context
    )
    org.junit.Assert.assertEquals(0, summary.totalFileCount)
    assertTrue(files.isEmpty())

    // 4. DocumentToolsUtils.saveTextFile writes UTF-8 content
    val txtFile = com.example.scanner.DocumentToolsUtils.saveTextFile(
      context = context,
      title = "Türkçe OCR Testi",
      content = "Merhaba dünya — ₺150,00"
    )
    try {
      assertTrue(txtFile.exists())
      org.junit.Assert.assertEquals("Merhaba dünya — ₺150,00", txtFile.readText(Charsets.UTF_8))
    } finally {
      txtFile.delete()
    }
  }
}

