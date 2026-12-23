package com.example

import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.rounded.DocumentScanner
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.example.scanner.CaptureMode
import com.example.scanner.DocumentCategory
import com.example.scanner.DocumentWorkflowStatus
import com.example.scanner.PdfPageLayoutMode
import com.example.scanner.SavedMeetingRecord
import com.example.security.BiometricHelper
import com.example.ui.screens.AnnotatePageScreen
import com.example.ui.screens.AnomalyAuditScreen
import com.example.ui.screens.ArchiveAssistantScreen
import com.example.ui.screens.ArchiveStatsScreen
import com.example.ui.screens.AudioReaderScreen
import com.example.ui.screens.BackupSyncScreen
import com.example.ui.screens.BatchQrSheetScreen
import com.example.ui.screens.BilingualTranslateScreen
import com.example.ui.screens.BusinessCardScreen
import com.example.ui.screens.CameraScannerScreen
import com.example.ui.screens.CloudArchiveScreen
import com.example.ui.screens.ContactsDirectoryScreen
import com.example.ui.screens.ContractAnalysisScreen
import com.example.ui.screens.CropScreen
import com.example.ui.screens.DailyControlCenterScreen
import com.example.ui.screens.DeadlineCalendarScreen
import com.example.ui.screens.DocumentChatScreen
import com.example.ui.screens.DocumentCompareScreen
import com.example.ui.screens.DocumentDetailScreen
import com.example.ui.screens.DocumentReplyScreen
import com.example.ui.screens.EnhanceScreen
import com.example.ui.screens.ExpiryDashboardScreen
import com.example.ui.screens.ExternalPdfMergerScreen
import com.example.ui.screens.ExternalPdfSplitterScreen
import com.example.ui.screens.FilesScreen
import com.example.ui.screens.FormExtractorScreen
import com.example.ui.screens.HandwritingToTextScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.IdCardA4Screen
import com.example.ui.screens.InventoryScreen
import com.example.ui.screens.KeyEntitiesScreen
import com.example.ui.screens.MeetingMinutesScreen
import com.example.ui.screens.MeetingsHubScreen
import com.example.ui.screens.MultiDocBriefingScreen
import com.example.ui.screens.OcrResultScreen
import com.example.ui.screens.PdfBookletTrimScreen
import com.example.ui.screens.PdfCompressorScreen
import com.example.ui.screens.PdfFormFillScreen
import com.example.ui.screens.PdfHighResImageScreen
import com.example.ui.screens.PdfImageExtractScreen
import com.example.ui.screens.PdfNupLayoutScreen
import com.example.ui.screens.PdfPageNormalizerScreen
import com.example.ui.screens.PdfPageOrganizerScreen
import com.example.ui.screens.PdfPrivacyPackagerScreen
import com.example.ui.screens.PdfSecurityScreen
import com.example.ui.screens.PdfWatermarkStampScreen
import com.example.ui.screens.PinLockScreen
import com.example.ui.screens.PinMode
import com.example.ui.screens.PlainLanguageScreen
import com.example.ui.screens.PortfolioPdfScreen
import com.example.ui.screens.PresentationScreen
import com.example.ui.screens.QrArchiveLabelScreen
import com.example.ui.screens.QuickMessageScreen
import com.example.ui.screens.ReceiptReportScreen
import com.example.ui.screens.RemindersScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SignaturePlacementScreen
import com.example.ui.screens.SignatureStudioScreen
import com.example.ui.screens.SmartRedactionScreen
import com.example.ui.screens.SplitPagesScreen
import com.example.ui.screens.StorageHygieneScreen
import com.example.ui.screens.StudyFlashcardsScreen
import com.example.ui.screens.TableExtractScreen
import com.example.ui.screens.TemplateLibraryScreen
import com.example.ui.screens.TimelineScreen
import com.example.ui.screens.ToolsScreen
import com.example.ui.screens.TrashScreen
import com.example.ui.screens.VaultScreen
import com.example.ui.screens.WarrantyGuideScreen
import com.example.ui.screens.ZipExportScreen
import com.example.viewmodel.ReceiptAnalyzeUiState
import com.example.viewmodel.ScannerViewModel

internal object Routes {
    const val MAIN = "main"
    const val CAMERA = "camera"
    const val CROP = "crop"
    const val ENHANCE = "enhance"
    const val DETAIL = "detail/{docId}"
    const val OCR = "ocr"
    const val SIGNATURES = "signatures"
    const val SIGN_PLACEMENT = "sign_placement"
    const val ANNOTATE = "annotate"
    const val TRASH = "trash"
    const val VAULT = "vault"
    const val PIN_SETUP = "pin_setup"
    const val PIN_VAULT = "pin_vault"
    const val BACKUP = "backup"
    const val CLOUD_ARCHIVE = "cloud_archive"
    const val ID_A4 = "id_a4"
    const val SPLIT_PAGES = "split_pages/{docId}"
    const val RECEIPT_REPORT = "receipt_report"
    const val REMINDERS = "reminders"
    const val BUSINESS_CARD = "business_card"
    const val DOCUMENT_CHAT = "document_chat"
    const val TABLE_EXTRACT = "table_extract"
    const val CONTRACT_ANALYSIS = "contract_analysis"
    const val DOCUMENT_REPLY = "document_reply"
    const val HANDWRITING = "handwriting"
    const val PDF_SECURITY = "pdf_security"
    const val EXPIRY_DASHBOARD = "expiry_dashboard"
    const val DEADLINE_CALENDAR = "deadline_calendar"
    const val PDF_IMAGE_EXTRACT = "pdf_image_extract"
    const val DOCUMENT_COMPARE = "document_compare"
    const val STUDY_FLASHCARDS = "study_flashcards"
    const val PDF_ORGANIZER = "pdf_organizer"
    const val STORAGE_HYGIENE = "storage_hygiene"
    const val PLAIN_LANGUAGE = "plain_language"
    const val AUDIO_READER = "audio_reader"
    const val PDF_COMPRESSOR = "pdf_compressor"
    const val KEY_ENTITIES = "key_entities"
    const val ZIP_EXPORT = "zip_export"
    const val TIMELINE = "timeline"
    const val QUICK_MESSAGE = "quick_message"
    const val EXTERNAL_PDF_MERGE = "external_pdf_merge"
    const val MEETING_MINUTES = "meeting_minutes"
    const val EXTERNAL_PDF_SPLIT = "external_pdf_split"
    const val WARRANTY_GUIDE = "warranty_guide"
    const val QR_ARCHIVE_LABEL = "qr_archive_label"
    const val SMART_REDACTION = "smart_redaction"
    const val PDF_HIGH_RES = "pdf_high_res"
    const val PRESENTATION_DECK = "presentation_deck"
    const val BATCH_QR_SHEET = "batch_qr_sheet"
    const val MULTI_DOC_BRIEFING = "multi_doc_briefing"
    const val PORTFOLIO_PDF = "portfolio_pdf"
    const val FORM_EXTRACTOR = "form_extractor"
    const val PDF_WATERMARK = "pdf_watermark"
    const val BILINGUAL_TRANSLATE = "bilingual_translate"
    const val PDF_A4_NORMALIZER = "pdf_a4_normalizer"
    const val ANOMALY_AUDIT = "anomaly_audit"
    const val PDF_NUP_LAYOUT = "pdf_nup_layout"
    const val PDF_PRIVACY_PACKAGER = "pdf_privacy_packager"
    const val PDF_BOOKLET_TRIM = "pdf_booklet_trim"
    const val PDF_FORM_FILL = "pdf_form_fill"
    const val ARCHIVE_ASSISTANT = "archive_assistant"
    const val DAILY_CONTROL_CENTER = "daily_control_center"
    const val ARCHIVE_STATS = "archive_stats"
    const val INVENTORY = "inventory"
    const val CONTACTS_DIRECTORY = "contacts_directory"
    const val TEMPLATE_LIBRARY = "template_library"

    fun detail(docId: Long) = "detail/$docId"
    fun splitPages(docId: Long) = "split_pages/$docId"
}

internal enum class MainTab(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    HOME("Ana Sayfa", Icons.Rounded.Home, Icons.Outlined.Home),
    FILES("Dosyalar", Icons.Rounded.Folder, Icons.Outlined.Folder),
    MEETINGS("Tutanak", Icons.Rounded.Mic, Icons.Outlined.Mic),
    TOOLS("Araçlar", Icons.Rounded.GridView, Icons.Outlined.GridView),
    SETTINGS("Ben", Icons.Rounded.Person, Icons.Outlined.Person)
}

@Composable
internal fun MainTabsScaffold(
    currentTab: MainTab,
    onSelectTab: (MainTab) -> Unit,
    navController: NavHostController,
    viewModel: ScannerViewModel,
    openVault: () -> Unit,
    biometricHardwareReady: Boolean,
    onOpenQuickPdfForDoc: (Long, PdfPageLayoutMode?) -> Unit
) {
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing,
        floatingActionButton = {
            if (currentTab == MainTab.HOME || currentTab == MainTab.TOOLS) {
                FloatingActionButton(
                    onClick = {
                        viewModel.startNewScanSession(CaptureMode.SINGLE)
                        navController.navigate(Routes.CAMERA)
                    },
                    shape = CircleShape,
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.testTag("scan_fab")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DocumentScanner,
                        contentDescription = "Belge Tara",
                        modifier = Modifier.size(26.dp)
                    )
                }
            }
        },
        bottomBar = {
            BelgeTaraBottomBar(
                selectedTab = currentTab,
                onSelectTab = onSelectTab
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = innerPadding.calculateTopPadding())
        ) {
            when (currentTab) {
                MainTab.HOME -> HomeTabContent(
                    navController = navController,
                    viewModel = viewModel,
                    onSelectTab = onSelectTab,
                    openVault = openVault
                )

                MainTab.FILES -> FilesTabContent(
                    navController = navController,
                    viewModel = viewModel,
                    openVault = openVault
                )

                MainTab.MEETINGS -> MeetingsTabContent(
                    navController = navController,
                    viewModel = viewModel,
                    bottomPadding = innerPadding.calculateBottomPadding()
                )

                MainTab.TOOLS -> ToolsTabContent(
                    navController = navController,
                    viewModel = viewModel,
                    openVault = openVault,
                    onOpenQuickPdfForDoc = onOpenQuickPdfForDoc
                )

                MainTab.SETTINGS -> SettingsTabContent(
                    navController = navController,
                    viewModel = viewModel,
                    openVault = openVault,
                    biometricHardwareReady = biometricHardwareReady
                )
            }
        }
    }
}

@Composable
private fun HomeTabContent(
    navController: NavHostController,
    viewModel: ScannerViewModel,
    onSelectTab: (MainTab) -> Unit,
    openVault: () -> Unit
) {
    val documents by viewModel.documents.collectAsStateWithLifecycle()
    val allDocumentsRaw by viewModel.allDocumentsRaw.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val selectedCategory by viewModel.selectedCategory.collectAsStateWithLifecycle()
    val sortOrder by viewModel.sortOrder.collectAsStateWithLifecycle()
    val dateFilter by viewModel.dateFilter.collectAsStateWithLifecycle()
    val favoritesOnly by viewModel.favoritesOnly.collectAsStateWithLifecycle()
    val selectedTag by viewModel.selectedTag.collectAsStateWithLifecycle()
    val availableTags by viewModel.availableTags.collectAsStateWithLifecycle()
    val searchOcrOnly by viewModel.searchOcrOnly.collectAsStateWithLifecycle()
    val ocrIndexState by viewModel.ocrIndexState.collectAsStateWithLifecycle()
    val allChecklists by viewModel.allChecklists.collectAsStateWithLifecycle()
    val allStatuses by viewModel.allStatuses.collectAsStateWithLifecycle()
    val reminderDocuments by viewModel.reminderDocuments.collectAsStateWithLifecycle()
    val recentDocIds by viewModel.recentDocIds.collectAsStateWithLifecycle()
    val recentToolIds by viewModel.recentToolIds.collectAsStateWithLifecycle()
    val lockedDocuments by viewModel.lockedDocuments.collectAsStateWithLifecycle()
    val firestoreSyncState by viewModel.firestoreSyncState.collectAsStateWithLifecycle()
    val workflowPresets by viewModel.workflowPresets.collectAsStateWithLifecycle()
    val folders by viewModel.folders.collectAsStateWithLifecycle()
    val meetingRecords by viewModel.meetingRecords.collectAsStateWithLifecycle()
    val usageProfile by viewModel.usageProfile.collectAsStateWithLifecycle()
    val missingOcrCount = remember(allDocumentsRaw) {
        allDocumentsRaw.count { it.document.extractedText.isBlank() && it.sortedPages.isNotEmpty() }
    }

    HomeScreen(
        documents = documents,
        settings = settings,
        searchQuery = searchQuery,
        selectedCategory = selectedCategory,
        sortOrder = sortOrder,
        onSearchChange = viewModel::setSearchQuery,
        onCategorySelect = viewModel::setCategory,
        onSortChange = viewModel::setSortOrder,
        onToggleGrid = viewModel::toggleGridView,
        onStartScan = { mode ->
            viewModel.startNewScanSession(mode)
            navController.navigate(Routes.CAMERA)
        },
        onImportGallery = { uris ->
            viewModel.startNewScanSession()
            viewModel.handleGalleryImport(uris) {
                navController.navigate(Routes.CROP)
            }
        },
        onImportPdf = { uri ->
            viewModel.importPdfFromUri(uri) { docId ->
                navController.navigate(Routes.detail(docId))
            }
        },
        onOpenToolsTab = { onSelectTab(MainTab.TOOLS) },
        onOpenSignatures = { navController.navigate(Routes.SIGNATURES) },
        onOpenDocument = { docId -> navController.navigate(Routes.detail(docId)) },
        onToggleFavorite = { doc -> viewModel.toggleFavorite(doc.document.id, doc.document.isFavorite) },
        onTogglePin = { doc -> viewModel.togglePin(doc.document.id, doc.document.isPinned) },
        onSharePdf = { doc -> viewModel.exportAndSharePdf(doc) },
        onDeleteDocument = { doc -> viewModel.deleteDocument(doc) },
        onOpenSettings = { onSelectTab(MainTab.SETTINGS) },
        dateFilter = dateFilter,
        favoritesOnly = favoritesOnly,
        selectedTag = selectedTag,
        availableTags = availableTags,
        onDateFilterChange = viewModel::setDateFilter,
        onFavoritesOnlyChange = viewModel::setFavoritesOnly,
        onTagSelect = viewModel::setSelectedTag,
        onClearFilters = viewModel::clearAdvancedFilters,
        searchOcrOnly = searchOcrOnly,
        onToggleSearchOcrOnly = viewModel::setSearchOcrOnly,
        missingOcrCount = missingOcrCount,
        ocrIndexState = ocrIndexState,
        onIndexMissingOcr = viewModel::indexMissingOcrTexts,
        onCancelIndexMissingOcr = viewModel::cancelMissingOcrIndexing,
        onOpenBackup = { navController.navigate(Routes.BACKUP) },
        onDismissStaleBackupReminder = viewModel::dismissStaleBackupReminder,
        allDocuments = allDocumentsRaw,
        allChecklists = allChecklists,
        allStatuses = allStatuses,
        reminderDocuments = reminderDocuments,
        onToggleChecklistItem = viewModel::toggleChecklistItem,
        onOpenReminders = { navController.navigate(Routes.REMINDERS) },
        onOpenFilesTab = { onSelectTab(MainTab.FILES) },
        recentDocIds = recentDocIds,
        onClearRecentDocs = viewModel::clearRecentDocuments,
        workflowPresets = workflowPresets,
        folders = folders,
        onRunWorkflowPreset = { preset ->
            viewModel.startScanWithWorkflowPreset(preset)
            navController.navigate(Routes.CAMERA)
        },
        onSaveWorkflowPreset = viewModel::saveWorkflowPreset,
        onDeleteWorkflowPreset = viewModel::deleteWorkflowPreset,
        onRestoreDefaultWorkflows = viewModel::restoreDefaultWorkflowPresets,
        onOpenReceiptReport = { navController.navigate(Routes.RECEIPT_REPORT) },
        onOpenArchiveAssistant = {
            viewModel.openArchiveAssistant()
            navController.navigate(Routes.ARCHIVE_ASSISTANT)
        },
        onOpenSmartRedaction = {
            viewModel.clearSmartRedactionState()
            navController.navigate(Routes.SMART_REDACTION)
        },
        meetingRecords = meetingRecords,
        onOpenDailyControlCenter = { navController.navigate(Routes.DAILY_CONTROL_CENTER) },
        onOpenMeetingRecord = { rec ->
            viewModel.openSavedMeetingRecord(rec)
            navController.navigate(Routes.MEETING_MINUTES)
        },
        onToggleMeetingTask = viewModel::toggleMeetingRecordActionCompleted,
        onExportOpenMeetingTasksPdf = viewModel::shareAllOpenMeetingTasksPdf,
        usageProfile = usageProfile,
        onChangeUsageProfile = viewModel::setUsageProfile,
        onOpenInventory = { navController.navigate(Routes.INVENTORY) },
        onOpenContactsDirectory = { navController.navigate(Routes.CONTACTS_DIRECTORY) },
        onOpenTemplateLibrary = { navController.navigate(Routes.TEMPLATE_LIBRARY) },
        onOpenArchiveStats = { navController.navigate(Routes.ARCHIVE_STATS) },
        onOpenQuizStudio = { navController.navigate(Routes.STUDY_FLASHCARDS) },
        onOpenCatalogPdf = viewModel::shareDocumentCatalogPdf,
        onMoveDocumentToFolder = viewModel::moveDocumentToFolder,
        onUpdateDocumentTags = viewModel::updateDocumentTags,
        onCreateFolder = { name -> viewModel.createFolder(name) },
        recentToolIds = recentToolIds,
        onOpenToolById = { toolId ->
            viewModel.recordToolUsed(toolId)
            when (toolId) {
                "archive_assistant" -> {
                    viewModel.openArchiveAssistant()
                    navController.navigate(Routes.ARCHIVE_ASSISTANT)
                }
                "receipts" -> navController.navigate(Routes.RECEIPT_REPORT)
                "cloud_archive" -> navController.navigate(Routes.CLOUD_ARCHIVE)
                "backup" -> navController.navigate(Routes.BACKUP)
                "vault" -> openVault()
                "hygiene" -> {
                    viewModel.refreshStorageStats()
                    navController.navigate(Routes.STORAGE_HYGIENE)
                }
                "reminders" -> navController.navigate(Routes.REMINDERS)
                "expiry" -> navController.navigate(Routes.EXPIRY_DASHBOARD)
                "control_center" -> navController.navigate(Routes.DAILY_CONTROL_CENTER)
                "archive_stats" -> navController.navigate(Routes.ARCHIVE_STATS)
                "inventory" -> navController.navigate(Routes.INVENTORY)
                "contacts_directory" -> navController.navigate(Routes.CONTACTS_DIRECTORY)
                "template_library" -> navController.navigate(Routes.TEMPLATE_LIBRARY)
                "signatures" -> navController.navigate(Routes.SIGNATURES)
                "smart_redact" -> {
                    viewModel.clearSmartRedactionState()
                    navController.navigate(Routes.SMART_REDACTION)
                }
                "contract" -> {
                    viewModel.clearContractAnalysisState()
                    navController.navigate(Routes.CONTRACT_ANALYSIS)
                }
                "study" -> {
                    viewModel.clearStudyPackState()
                    navController.navigate(Routes.STUDY_FLASHCARDS)
                }
                "meeting" -> {
                    viewModel.clearMeetingMinutesState()
                    navController.navigate(Routes.MEETING_MINUTES)
                }
                "multi_doc_briefing" -> {
                    viewModel.clearMultiDocBriefingState()
                    navController.navigate(Routes.MULTI_DOC_BRIEFING)
                }
                "pdf_merge" -> {
                    viewModel.clearExternalPdfMergeState()
                    navController.navigate(Routes.EXTERNAL_PDF_MERGE)
                }
                "pdf_split" -> {
                    viewModel.clearExternalPdfSplitState()
                    navController.navigate(Routes.EXTERNAL_PDF_SPLIT)
                }
                "pdf_org" -> {
                    viewModel.clearPdfOrganizerState()
                    navController.navigate(Routes.PDF_ORGANIZER)
                }
                "zip_export" -> {
                    viewModel.clearZipExportState()
                    navController.navigate(Routes.ZIP_EXPORT)
                }
                "pdf_target_packager" -> {
                    viewModel.openTargetSizePackager()
                    navController.navigate(Routes.PDF_COMPRESSOR)
                }
                "pdf_form_fill" -> {
                    viewModel.clearPdfFormFillState()
                    navController.navigate(Routes.PDF_FORM_FILL)
                }
                "pdf_privacy_packager" -> {
                    viewModel.clearPdfPrivacyState()
                    navController.navigate(Routes.PDF_PRIVACY_PACKAGER)
                }
                "pdf_booklet_trim" -> {
                    viewModel.clearPdfBookletState()
                    navController.navigate(Routes.PDF_BOOKLET_TRIM)
                }
                "anomaly_audit" -> {
                    viewModel.clearAnomalyAuditState()
                    navController.navigate(Routes.ANOMALY_AUDIT)
                }
                "pdf_nup_layout" -> {
                    viewModel.clearPdfNupState()
                    navController.navigate(Routes.PDF_NUP_LAYOUT)
                }
                "bilingual_translate" -> {
                    viewModel.clearBilingualState()
                    navController.navigate(Routes.BILINGUAL_TRANSLATE)
                }
                "pdf_a4_normalizer" -> {
                    viewModel.clearPdfNormalizerState()
                    navController.navigate(Routes.PDF_A4_NORMALIZER)
                }
                "form_extractor" -> {
                    viewModel.clearFormExtractState()
                    navController.navigate(Routes.FORM_EXTRACTOR)
                }
                "pdf_watermark_stamp" -> {
                    viewModel.clearPdfWatermarkState()
                    navController.navigate(Routes.PDF_WATERMARK)
                }
                "portfolio_pdf" -> {
                    viewModel.openPortfolioBuilder()
                    navController.navigate(Routes.PORTFOLIO_PDF)
                }
                "presentation_deck" -> {
                    viewModel.clearPresentationState()
                    navController.navigate(Routes.PRESENTATION_DECK)
                }
                "batch_qr_sheet" -> {
                    viewModel.openBatchQrSheet()
                    navController.navigate(Routes.BATCH_QR_SHEET)
                }
                "pdf_hires_img" -> {
                    viewModel.clearPdfHighResState()
                    navController.navigate(Routes.PDF_HIGH_RES)
                }
                "warranty" -> {
                    viewModel.clearWarrantyGuideState()
                    navController.navigate(Routes.WARRANTY_GUIDE)
                }
                "qr_label" -> {
                    viewModel.clearQrLabelState()
                    navController.navigate(Routes.QR_ARCHIVE_LABEL)
                }
                else -> onSelectTab(MainTab.TOOLS)
            }
        },
        onClearRecentTools = viewModel::clearRecentTools,
        lockedDocCount = lockedDocuments.size,
        firestoreSyncState = firestoreSyncState,
        onOpenVault = openVault,
        onOpenCloudArchive = { navController.navigate(Routes.CLOUD_ARCHIVE) },
        onTriggerCloudSync = { viewModel.syncDocumentsToFirestore(silent = false) },
        onTrashDuplicateDocuments = viewModel::batchDeleteDocuments
    )
}

@Composable
private fun FilesTabContent(
    navController: NavHostController,
    viewModel: ScannerViewModel,
    openVault: () -> Unit
) {
    val documents by viewModel.documents.collectAsStateWithLifecycle()
    val allDocumentsRaw by viewModel.allDocumentsRaw.collectAsStateWithLifecycle()
    val folders by viewModel.folders.collectAsStateWithLifecycle()
    val selectedFolderId by viewModel.selectedFolderId.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val selectedCategory by viewModel.selectedCategory.collectAsStateWithLifecycle()
    val sortOrder by viewModel.sortOrder.collectAsStateWithLifecycle()
    val trashedDocuments by viewModel.trashedDocuments.collectAsStateWithLifecycle()
    val lockedDocuments by viewModel.lockedDocuments.collectAsStateWithLifecycle()
    val dateFilter by viewModel.dateFilter.collectAsStateWithLifecycle()
    val favoritesOnly by viewModel.favoritesOnly.collectAsStateWithLifecycle()
    val selectedTag by viewModel.selectedTag.collectAsStateWithLifecycle()
    val availableTags by viewModel.availableTags.collectAsStateWithLifecycle()
    val searchOcrOnly by viewModel.searchOcrOnly.collectAsStateWithLifecycle()
    val ocrIndexState by viewModel.ocrIndexState.collectAsStateWithLifecycle()
    val allStatuses by viewModel.allStatuses.collectAsStateWithLifecycle()
    val filesAiOrganizeState by viewModel.filesAiOrganizeState.collectAsStateWithLifecycle()
    val isAutoTagging by viewModel.isAutoTagging.collectAsStateWithLifecycle()
    val folderDocCounts = remember(allDocumentsRaw) {
        allDocumentsRaw.groupingBy { it.document.folderId }.eachCount()
    }
    val missingOcrCount = remember(allDocumentsRaw) {
        allDocumentsRaw.count { it.document.extractedText.isBlank() && it.sortedPages.isNotEmpty() }
    }

    FilesScreen(
        documents = documents,
        folders = folders,
        selectedFolderId = selectedFolderId,
        settings = settings,
        searchQuery = searchQuery,
        selectedCategory = selectedCategory,
        sortOrder = sortOrder,
        onSearchChange = viewModel::setSearchQuery,
        onCategorySelect = viewModel::setCategory,
        onFolderSelect = viewModel::setSelectedFolder,
        onSortChange = viewModel::setSortOrder,
        onToggleGrid = viewModel::toggleGridView,
        onCreateFolder = { name -> viewModel.createFolder(name) },
        onDeleteFolder = viewModel::deleteFolder,
        onOpenDocument = { docId -> navController.navigate(Routes.detail(docId)) },
        onTogglePin = { doc -> viewModel.togglePin(doc.document.id, doc.document.isPinned) },
        onSharePdf = { doc -> viewModel.exportAndSharePdf(doc) },
        onMergeDocuments = { docs -> viewModel.mergeDocumentsAndSharePdf(docs) },
        onMoveDocsToFolder = viewModel::moveDocumentsToFolder,
        onBatchDelete = viewModel::batchDeleteDocuments,
        trashedCount = trashedDocuments.size,
        onOpenTrash = { navController.navigate(Routes.TRASH) },
        lockedCount = lockedDocuments.size,
        onOpenVault = openVault,
        onImportPdf = { uri ->
            viewModel.importPdfFromUri(uri) { docId ->
                navController.navigate(Routes.detail(docId))
            }
        },
        dateFilter = dateFilter,
        favoritesOnly = favoritesOnly,
        selectedTag = selectedTag,
        availableTags = availableTags,
        onDateFilterChange = viewModel::setDateFilter,
        onFavoritesOnlyChange = viewModel::setFavoritesOnly,
        onTagSelect = viewModel::setSelectedTag,
        onClearFilters = viewModel::clearAdvancedFilters,
        onBatchUpdateCategory = viewModel::batchUpdateCategory,
        onBatchApplyTags = viewModel::batchApplyTags,
        searchOcrOnly = searchOcrOnly,
        onToggleSearchOcrOnly = viewModel::setSearchOcrOnly,
        missingOcrCount = missingOcrCount,
        ocrIndexState = ocrIndexState,
        onIndexMissingOcr = viewModel::indexMissingOcrTexts,
        onCancelIndexMissingOcr = viewModel::cancelMissingOcrIndexing,
        onToggleAutoMoveByCategory = viewModel::setAutoMoveByCategoryEnabled,
        onSetCategoryFolderRule = viewModel::setCategoryFolderRule,
        onApplyCategoryFolderRulesNow = viewModel::applyCategoryFolderRulesNow,
        onOpenTimeline = { navController.navigate(Routes.TIMELINE) },
        allStatuses = allStatuses,
        onBatchUpdateStatus = viewModel::batchUpdateWorkflowStatus,
        folderDocCounts = folderDocCounts,
        totalDocsAllFoldersCount = allDocumentsRaw.size,
        aiOrganizeState = filesAiOrganizeState,
        onRunAiOrganize = viewModel::runFilesAiOrganize,
        onToggleAiOrganizeSuggestion = viewModel::toggleOrganizeSuggestion,
        onUpdateAiOrganizeTitle = viewModel::updateOrganizeSuggestionTitle,
        onApplyAiOrganize = { viewModel.applySelectedOrganizeSuggestions() },
        onDismissAiOrganize = viewModel::clearFilesAiOrganize,
        onTrashDuplicateGroupCopies = viewModel::keepNewestAndTrashDuplicates,
        onOpenArchiveAssistant = {
            viewModel.openArchiveAssistant()
            navController.navigate(Routes.ARCHIVE_ASSISTANT)
        },
        onOpenBriefingWithDocs = { ids ->
            viewModel.openMultiDocBriefingWithDocs(ids)
            navController.navigate(Routes.MULTI_DOC_BRIEFING)
        },
        onShareSecureArchivePdf = viewModel::shareBatchSecureArchivePdf,
        onSaveSecureArchivePdfToUri = viewModel::saveBatchSecureArchivePdfToUri,
        onQuickAutoFolderUnfiled = viewModel::quickAutoFolderUnfiledDocuments,
        onOpenPortfolioWithDocs = { docIds ->
            viewModel.openPortfolioPdfWithDocs(docIds)
            navController.navigate(Routes.PORTFOLIO_PDF)
        },
        onOpenArchiveStats = { navController.navigate(Routes.ARCHIVE_STATS) },
        onCleanEmptyFolders = viewModel::deleteEmptyFolders,
        isAutoTagging = isAutoTagging,
        onSmartAutoTag = viewModel::smartAutoTagDocuments,
        onBatchToggleFavorite = viewModel::batchToggleFavorite,
        onBatchTogglePin = viewModel::batchTogglePin,
        onBatchCatalogPdf = viewModel::shareDocumentCatalogPdfForDocs,
        onOpenCloudArchive = { navController.navigate(Routes.CLOUD_ARCHIVE) },
        onUpdateDocumentTags = viewModel::updateDocumentTags,
        onTogglePinFolder = viewModel::togglePinnedFolder,
        onSetFolderColor = viewModel::setFolderColor
    )
}

@Composable
private fun MeetingsTabContent(
    navController: NavHostController,
    viewModel: ScannerViewModel,
    bottomPadding: androidx.compose.ui.unit.Dp
) {
    val meetingRecords by viewModel.meetingRecords.collectAsStateWithLifecycle()
    val meetingMinutesState by viewModel.meetingMinutesState.collectAsStateWithLifecycle()
    val allDocumentsRaw by viewModel.allDocumentsRaw.collectAsStateWithLifecycle()

    MeetingsHubScreen(
        records = meetingRecords,
        isRecording = meetingMinutesState.isRecordingAudio,
        recordingStartedAtMs = meetingMinutesState.recordingStartedAtMs,
        onStartRecording = viewModel::startMeetingAudioRecording,
        onStopRecordingAndAnalyze = {
            viewModel.stopMeetingAudioRecordingAndAnalyze(true)
            navController.navigate(Routes.MEETING_MINUTES)
        },
        onPickAudioFile = { uri ->
            viewModel.loadMeetingAudioFromUri(uri, true)
            navController.navigate(Routes.MEETING_MINUTES)
        },
        onOpenNewNoteMinutes = {
            viewModel.clearMeetingMinutesState()
            navController.navigate(Routes.MEETING_MINUTES)
        },
        onOpenSavedRecord = { rec ->
            viewModel.openSavedMeetingRecord(rec)
            navController.navigate(Routes.MEETING_MINUTES)
        },
        onShareRecordPdf = { rec ->
            viewModel.shareMeetingMinutesPdf(rec.result, rec.audioDisplayName)
        },
        onDeleteRecord = viewModel::deleteMeetingRecord,
        onExportOpenTasksPdf = viewModel::shareAllOpenMeetingTasksPdf,
        documents = allDocumentsRaw,
        onToggleActionCompleted = viewModel::toggleMeetingRecordActionCompleted,
        onLinkDocument = viewModel::linkMeetingToDocument,
        onOpenDocument = { docId -> navController.navigate(Routes.detail(docId)) },
        onExportRecordCalendarIcs = viewModel::exportSavedMeetingRecordToCalendarIcs,
        onCreateRecordReminder = viewModel::createReminderFromMeetingRecord,
        modifier = Modifier.padding(bottom = bottomPadding)
    )
}

@Composable
private fun ToolsTabContent(
    navController: NavHostController,
    viewModel: ScannerViewModel,
    openVault: () -> Unit,
    onOpenQuickPdfForDoc: (Long, PdfPageLayoutMode?) -> Unit
) {
    val allDocumentsRaw by viewModel.allDocumentsRaw.collectAsStateWithLifecycle()
    val qrState by viewModel.qrState.collectAsStateWithLifecycle()
    val reminderDocuments by viewModel.reminderDocuments.collectAsStateWithLifecycle()
    val pinnedToolIds by viewModel.pinnedToolIds.collectAsStateWithLifecycle()
    val recentToolIds by viewModel.recentToolIds.collectAsStateWithLifecycle()

    ToolsScreen(
        allDocuments = allDocumentsRaw,
        qrState = qrState,
        onStartScan = { mode ->
            viewModel.startNewScanSession(mode)
            navController.navigate(Routes.CAMERA)
        },
        onImportGallery = { uris ->
            viewModel.startNewScanSession()
            viewModel.handleGalleryImport(uris) { navController.navigate(Routes.CROP) }
        },
        onImportOcrImage = { uri ->
            viewModel.handleGalleryOcrImport(uri) { navController.navigate(Routes.OCR) }
        },
        onScanQrGallery = viewModel::scanQrFromGalleryUri,
        onClearQrState = viewModel::clearQrState,
        onOpenSignatures = { navController.navigate(Routes.SIGNATURES) },
        onMergeDocuments = { docs, title -> viewModel.mergeDocumentsAndSharePdf(docs, title) },
        onOpenDocumentForWatermark = { docId -> navController.navigate(Routes.detail(docId)) },
        onOpenDocumentForOcr = { doc ->
            val firstPath = doc.sortedPages.firstOrNull()?.processedPath
            if (firstPath != null) {
                viewModel.openOcrForImagePath(
                    imagePath = firstPath,
                    title = doc.document.title,
                    documentId = doc.document.id
                )
                navController.navigate(Routes.OCR)
            }
        },
        onOpenBatchOcrDocument = { doc ->
            viewModel.openBatchOcrForDocument(doc)
            navController.navigate(Routes.OCR)
        },
        onExportLongImageDocument = viewModel::exportLongImage,
        onOpenVault = openVault,
        onOpenBackup = { navController.navigate(Routes.BACKUP) },
        onImportPdf = { uri ->
            viewModel.importPdfFromUri(uri) { docId -> navController.navigate(Routes.detail(docId)) }
        },
        onOpenIdCardA4 = { navController.navigate(Routes.ID_A4) },
        onOpenSplitDocument = { docId -> navController.navigate(Routes.splitPages(docId)) },
        onOpenReceiptReport = { navController.navigate(Routes.RECEIPT_REPORT) },
        onOpenReminders = { navController.navigate(Routes.REMINDERS) },
        reminderCount = reminderDocuments.size,
        onOpenBusinessCard = {
            viewModel.clearBusinessCardState()
            navController.navigate(Routes.BUSINESS_CARD)
        },
        onOpenDocumentChat = { doc ->
            viewModel.openDocumentChat(doc)
            navController.navigate(Routes.DOCUMENT_CHAT)
        },
        onExportDocxDocument = viewModel::exportDocumentAsDocx,
        onOpenTableExtract = {
            viewModel.clearTableExtractState()
            navController.navigate(Routes.TABLE_EXTRACT)
        },
        onOpenAutoPiiRedact = { doc ->
            val firstPage = doc.sortedPages.firstOrNull()
            if (firstPage != null) {
                viewModel.openAnnotatePage(doc.document.id, firstPage, autoScanPii = true)
                navController.navigate(Routes.ANNOTATE)
            }
        },
        onOpenMultiUpPdf = { doc ->
            onOpenQuickPdfForDoc(doc.document.id, PdfPageLayoutMode.TWO_UP)
            navController.navigate(Routes.detail(doc.document.id))
        },
        onOpenQuickPdf = { doc ->
            onOpenQuickPdfForDoc(doc.document.id, null)
            navController.navigate(Routes.detail(doc.document.id))
        },
        onOpenContractAnalysis = {
            viewModel.clearContractAnalysisState()
            navController.navigate(Routes.CONTRACT_ANALYSIS)
        },
        onAnalyzeContractDocument = { doc ->
            viewModel.analyzeContractDocument(doc)
            navController.navigate(Routes.CONTRACT_ANALYSIS)
        },
        onSplitBookSpreadPageDoc = { doc ->
            val firstPage = doc.sortedPages.firstOrNull()
            if (firstPage != null) {
                viewModel.splitBookSpreadPageOnDocument(doc, firstPage)
                navController.navigate(Routes.detail(doc.document.id))
            }
        },
        onOpenReplyDraft = {
            viewModel.clearReplyDraftState()
            navController.navigate(Routes.DOCUMENT_REPLY)
        },
        onOpenReplyDraftForDocument = { doc ->
            viewModel.openReplyDraftForDocument(doc)
            navController.navigate(Routes.DOCUMENT_REPLY)
        },
        onExportSearchablePdfDocument = { doc -> viewModel.exportSearchablePdf(doc) },
        onOpenHandwriting = {
            viewModel.clearHandwritingState()
            navController.navigate(Routes.HANDWRITING)
        },
        onOpenHandwritingForDocument = { doc ->
            viewModel.openHandwritingForDocument(doc)
            navController.navigate(Routes.HANDWRITING)
        },
        onOpenPdfSecurity = {
            viewModel.clearPdfSecurityState()
            navController.navigate(Routes.PDF_SECURITY)
        },
        onOpenPdfSecurityForDocument = { doc ->
            viewModel.openPdfSecurityForDocument(doc)
            navController.navigate(Routes.PDF_SECURITY)
        },
        onOpenExpiryDashboard = { navController.navigate(Routes.EXPIRY_DASHBOARD) },
        onOpenDeadlineExtractor = {
            viewModel.clearDeadlineState()
            navController.navigate(Routes.DEADLINE_CALENDAR)
        },
        onExtractDeadlinesForDocument = { doc ->
            viewModel.analyzeDeadlinesForDocument(doc)
            navController.navigate(Routes.DEADLINE_CALENDAR)
        },
        onOpenPdfImageExtract = {
            viewModel.clearPdfImageExtractState()
            navController.navigate(Routes.PDF_IMAGE_EXTRACT)
        },
        onExtractImagesForDocument = { doc ->
            viewModel.openPdfImageExtractForDocument(doc)
            navController.navigate(Routes.PDF_IMAGE_EXTRACT)
        },
        onOpenDocumentCompare = {
            viewModel.clearCompareState()
            navController.navigate(Routes.DOCUMENT_COMPARE)
        },
        onCompareWithDocument = { doc ->
            viewModel.clearCompareState()
            viewModel.setCompareDocumentA(doc)
            navController.navigate(Routes.DOCUMENT_COMPARE)
        },
        onOpenStudyPack = {
            viewModel.clearStudyPackState()
            navController.navigate(Routes.STUDY_FLASHCARDS)
        },
        onGenerateStudyPackForDocument = { doc ->
            viewModel.generateStudyPackForDocument(doc)
            navController.navigate(Routes.STUDY_FLASHCARDS)
        },
        onOpenPdfOrganizer = {
            viewModel.clearPdfOrganizerState()
            navController.navigate(Routes.PDF_ORGANIZER)
        },
        onOpenStorageHygiene = {
            viewModel.refreshStorageStats()
            navController.navigate(Routes.STORAGE_HYGIENE)
        },
        onOpenPlainLanguage = {
            viewModel.clearPlainLanguageState()
            navController.navigate(Routes.PLAIN_LANGUAGE)
        },
        onSimplifyDocument = { doc ->
            viewModel.simplifyDocumentToPlainTurkish(doc)
            navController.navigate(Routes.PLAIN_LANGUAGE)
        },
        onOpenAudioReader = {
            viewModel.clearAudioReaderState()
            navController.navigate(Routes.AUDIO_READER)
        },
        onReadAudioForDocument = { doc ->
            viewModel.openAudioReaderForDocument(doc)
            navController.navigate(Routes.AUDIO_READER)
        },
        onOpenPdfCompressor = {
            viewModel.clearPdfCompressorState()
            navController.navigate(Routes.PDF_COMPRESSOR)
        },
        onCompressPdfForDocument = { doc ->
            viewModel.openPdfCompressorForDocument(doc)
            navController.navigate(Routes.PDF_COMPRESSOR)
        },
        onOpenKeyEntities = {
            viewModel.clearKeyEntitiesState()
            navController.navigate(Routes.KEY_ENTITIES)
        },
        onExtractEntitiesForDocument = { doc ->
            viewModel.extractKeyEntitiesForDocument(doc)
            navController.navigate(Routes.KEY_ENTITIES)
        },
        onOpenZipExport = {
            viewModel.clearZipExportState()
            navController.navigate(Routes.ZIP_EXPORT)
        },
        onOpenTimeline = { navController.navigate(Routes.TIMELINE) },
        onOpenQuickMessage = {
            viewModel.clearQuickMessageState()
            navController.navigate(Routes.QUICK_MESSAGE)
        },
        onQuickMessageForDocument = { doc ->
            viewModel.openQuickMessageForDocument(doc)
            navController.navigate(Routes.QUICK_MESSAGE)
        },
        onOpenExternalPdfMerge = {
            viewModel.clearExternalPdfMergeState()
            navController.navigate(Routes.EXTERNAL_PDF_MERGE)
        },
        onOpenMeetingMinutes = {
            viewModel.clearMeetingMinutesState()
            navController.navigate(Routes.MEETING_MINUTES)
        },
        onMeetingMinutesForDocument = { doc ->
            viewModel.openMeetingMinutesForDocument(doc)
            navController.navigate(Routes.MEETING_MINUTES)
        },
        onOpenExternalPdfSplit = {
            viewModel.clearExternalPdfSplitState()
            navController.navigate(Routes.EXTERNAL_PDF_SPLIT)
        },
        onOpenWarrantyGuide = {
            viewModel.clearWarrantyGuideState()
            navController.navigate(Routes.WARRANTY_GUIDE)
        },
        onWarrantyGuideForDocument = { doc ->
            viewModel.openWarrantyGuideForDocument(doc)
            navController.navigate(Routes.WARRANTY_GUIDE)
        },
        onOpenQrArchiveLabel = {
            viewModel.clearQrLabelState()
            navController.navigate(Routes.QR_ARCHIVE_LABEL)
        },
        onQrArchiveLabelForDocument = { doc ->
            viewModel.openQrLabelForDocument(doc)
            navController.navigate(Routes.QR_ARCHIVE_LABEL)
        },
        onOpenSmartRedaction = {
            viewModel.clearSmartRedactionState()
            navController.navigate(Routes.SMART_REDACTION)
        },
        onSmartRedactionForDocument = { doc ->
            viewModel.openSmartRedactionForDocument(doc)
            navController.navigate(Routes.SMART_REDACTION)
        },
        onOpenPdfHighResExport = {
            viewModel.clearPdfHighResState()
            navController.navigate(Routes.PDF_HIGH_RES)
        },
        onPdfHighResExportForDocument = { doc ->
            viewModel.openPdfHighResForDocument(doc)
            navController.navigate(Routes.PDF_HIGH_RES)
        },
        onOpenPresentationDeck = {
            viewModel.clearPresentationState()
            navController.navigate(Routes.PRESENTATION_DECK)
        },
        onPresentationForDocument = { doc ->
            viewModel.openPresentationForDocument(doc)
            navController.navigate(Routes.PRESENTATION_DECK)
        },
        onOpenBatchQrSheet = {
            viewModel.openBatchQrSheet()
            navController.navigate(Routes.BATCH_QR_SHEET)
        },
        onOpenMultiDocBriefing = {
            viewModel.clearMultiDocBriefingState()
            navController.navigate(Routes.MULTI_DOC_BRIEFING)
        },
        onOpenPortfolioPdf = {
            viewModel.openPortfolioBuilder()
            navController.navigate(Routes.PORTFOLIO_PDF)
        },
        onRunQualityAuditForDocument = { doc ->
            viewModel.runQualityAuditForDocument(doc)
            navController.navigate(Routes.detail(doc.document.id))
        },
        onOpenFormExtractor = {
            viewModel.clearFormExtractState()
            navController.navigate(Routes.FORM_EXTRACTOR)
        },
        onFormExtractorForDocument = { doc ->
            viewModel.openFormExtractForDocument(doc)
            navController.navigate(Routes.FORM_EXTRACTOR)
        },
        onOpenPdfWatermark = {
            viewModel.clearPdfWatermarkState()
            navController.navigate(Routes.PDF_WATERMARK)
        },
        onPdfWatermarkForDocument = { doc ->
            viewModel.openPdfWatermarkForDocument(doc)
            navController.navigate(Routes.PDF_WATERMARK)
        },
        onOpenBilingualTranslate = {
            viewModel.clearBilingualState()
            navController.navigate(Routes.BILINGUAL_TRANSLATE)
        },
        onBilingualTranslateForDocument = { doc ->
            viewModel.openBilingualForDocument(doc)
            navController.navigate(Routes.BILINGUAL_TRANSLATE)
        },
        onOpenPdfA4Normalizer = {
            viewModel.clearPdfNormalizerState()
            navController.navigate(Routes.PDF_A4_NORMALIZER)
        },
        onPdfA4NormalizerForDocument = { doc ->
            viewModel.openPdfNormalizerForDocument(doc)
            navController.navigate(Routes.PDF_A4_NORMALIZER)
        },
        onOpenAnomalyAudit = {
            viewModel.clearAnomalyAuditState()
            navController.navigate(Routes.ANOMALY_AUDIT)
        },
        onAnomalyAuditForDocument = { doc ->
            viewModel.openAnomalyAuditForDocument(doc)
            navController.navigate(Routes.ANOMALY_AUDIT)
        },
        onOpenPdfNupLayout = {
            viewModel.clearPdfNupState()
            navController.navigate(Routes.PDF_NUP_LAYOUT)
        },
        onPdfNupLayoutForDocument = { doc ->
            viewModel.openPdfNupForDocument(doc)
            navController.navigate(Routes.PDF_NUP_LAYOUT)
        },
        onOpenPdfPrivacyPackager = {
            viewModel.clearPdfPrivacyState()
            navController.navigate(Routes.PDF_PRIVACY_PACKAGER)
        },
        onPdfPrivacyPackagerForDocument = { doc ->
            viewModel.openPdfPrivacyForDocument(doc)
            navController.navigate(Routes.PDF_PRIVACY_PACKAGER)
        },
        onOpenPdfBookletTrim = {
            viewModel.clearPdfBookletState()
            navController.navigate(Routes.PDF_BOOKLET_TRIM)
        },
        onPdfBookletTrimForDocument = { doc ->
            viewModel.openPdfBookletForDocument(doc)
            navController.navigate(Routes.PDF_BOOKLET_TRIM)
        },
        onOpenPdfFormFill = {
            viewModel.clearPdfFormFillState()
            navController.navigate(Routes.PDF_FORM_FILL)
        },
        onPdfFormFillForDocument = { doc ->
            viewModel.openPdfFormFillForDocument(doc)
            navController.navigate(Routes.PDF_FORM_FILL)
        },
        onOpenArchiveAssistant = {
            viewModel.openArchiveAssistant()
            navController.navigate(Routes.ARCHIVE_ASSISTANT)
        },
        onOpenDailyControlCenter = { navController.navigate(Routes.DAILY_CONTROL_CENTER) },
        onOpenArchiveStats = { navController.navigate(Routes.ARCHIVE_STATS) },
        onOpenInventory = { navController.navigate(Routes.INVENTORY) },
        onOpenContactsDirectory = { navController.navigate(Routes.CONTACTS_DIRECTORY) },
        onOpenTemplateLibrary = { navController.navigate(Routes.TEMPLATE_LIBRARY) },
        onOpenCatalogPdf = viewModel::shareDocumentCatalogPdf,
        onOpenTargetSizePdf = {
            viewModel.openTargetSizePackager()
            navController.navigate(Routes.PDF_COMPRESSOR)
        },
        onOpenTargetSizePdfForDocument = { doc ->
            viewModel.openTargetSizePackagerForDocument(doc)
            navController.navigate(Routes.PDF_COMPRESSOR)
        },
        onOpenCloudArchive = { navController.navigate(Routes.CLOUD_ARCHIVE) },
        pinnedToolIds = pinnedToolIds,
        recentToolIds = recentToolIds,
        onTogglePinTool = viewModel::togglePinnedTool,
        onRecordToolUsed = viewModel::recordToolUsed,
        onClearRecentTools = viewModel::clearRecentTools
    )
}

@Composable
private fun SettingsTabContent(
    navController: NavHostController,
    viewModel: ScannerViewModel,
    openVault: () -> Unit,
    biometricHardwareReady: Boolean
) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val storageStats by viewModel.storageStats.collectAsStateWithLifecycle()
    val firestoreSyncState by viewModel.firestoreSyncState.collectAsStateWithLifecycle()
    val folders by viewModel.folders.collectAsStateWithLifecycle()
    val usageProfile by viewModel.usageProfile.collectAsStateWithLifecycle()

    SettingsScreen(
        settings = settings,
        storageStats = storageStats,
        onRefreshStats = viewModel::refreshStorageStats,
        onToggleAutoEdge = viewModel::setAutoEdgeDetection,
        onToggleAutoCapture = viewModel::setAutoCapture,
        onToggleAutoAi = viewModel::setAutoAiRefine,
        onToggleAutoEnhance = viewModel::setAutoEnhanceOnCrop,
        onSelectDefaultFilter = viewModel::setDefaultFilter,
        onSelectPdfSize = viewModel::setPdfPageSize,
        onSelectPdfCompression = viewModel::setPdfCompression,
        onTogglePdfPageNumbers = viewModel::setPdfIncludePageNumbers,
        onSelectQuality = viewModel::setScanQuality,
        onSelectTheme = viewModel::setThemeMode,
        onClearCache = viewModel::clearExportCache,
        onOpenSignatures = { navController.navigate(Routes.SIGNATURES) },
        onOpenTrash = { navController.navigate(Routes.TRASH) },
        onOpenStorageHygiene = {
            viewModel.refreshStorageStats()
            navController.navigate(Routes.STORAGE_HYGIENE)
        },
        onOpenVault = openVault,
        onOpenPinSetup = { navController.navigate(Routes.PIN_SETUP) },
        onToggleAppLock = viewModel::setAppLockEnabled,
        onToggleBiometricUnlock = viewModel::setBiometricUnlockEnabled,
        biometricAvailable = biometricHardwareReady,
        onSelectNamingTemplate = viewModel::setNamingTemplate,
        onUpdateNamingPrefix = viewModel::setNamingPrefix,
        onUpdateNamingCustomPattern = viewModel::setNamingCustomPattern,
        onToggleAutoRenameOnVendor = viewModel::setAutoRenameOnVendor,
        onDisablePin = viewModel::disablePinAndLock,
        onOpenBackup = { navController.navigate(Routes.BACKUP) },
        onToggleAutoDriveBackup = viewModel::setAutoDriveBackupOnSave,
        firestoreCloudDocCount = firestoreSyncState.cloudDocuments.size,
        isFirestoreAuthenticated = firestoreSyncState.isAuthenticated,
        firestoreUserEmail = firestoreSyncState.userEmail,
        onToggleAutoFirestoreSync = viewModel::setAutoFirestoreSyncOnSave,
        folders = folders,
        onToggleAutoMoveByCategory = viewModel::setAutoMoveByCategoryEnabled,
        onSetCategoryFolderRule = viewModel::setCategoryFolderRule,
        onApplyCategoryFolderRulesNow = viewModel::applyCategoryFolderRulesNow,
        onSelectAutoLockTimeout = viewModel::setAutoLockTimeout,
        onSelectBackupReminderDays = viewModel::setBackupReminderDays,
        onToggleGridView = viewModel::setGridView,
        onSelectTrashRetentionDays = viewModel::setTrashRetentionDays,
        usageProfile = usageProfile,
        onChangeUsageProfile = viewModel::setUsageProfile,
        onToggleAutoOcrOnSave = viewModel::setAutoOcrOnSave,
        onSelectReaderPaperMode = viewModel::setReaderPaperModeKey,
        showBackButton = false
    )
}

internal fun NavGraphBuilder.registerCoreScannerRoutes(
    navController: NavHostController,
    viewModel: ScannerViewModel,
    openPdfSheetForDocId: () -> Long?,
    openPdfLayoutOverride: () -> PdfPageLayoutMode?,
    onConsumeOpenPdfSheet: () -> Unit
) {
    composable(Routes.CAMERA) {
        val settings by viewModel.settings.collectAsStateWithLifecycle()
        val captureMode by viewModel.captureMode.collectAsStateWithLifecycle()
        val pendingPages by viewModel.pendingPages.collectAsStateWithLifecycle()
        val idFrontCaptured by viewModel.idFrontCaptured.collectAsStateWithLifecycle()

        CameraScannerScreen(
            settings = settings,
            captureMode = captureMode,
            pendingPages = pendingPages,
            idFrontCaptured = idFrontCaptured,
            onChangeMode = viewModel::setCaptureMode,
            onToggleAutoCapture = viewModel::setAutoCapture,
            onToggleAutoAi = viewModel::setAutoAiRefine,
            onCapturedFile = { file, liveQuad, previewFilter, autoFixPerspShadow, instantEnhance ->
                viewModel.handleCapturedFile(
                    file = file,
                    liveQuad = liveQuad,
                    initialFilter = previewFilter,
                    autoPerspectiveShadowFix = autoFixPerspShadow,
                    instantOneTapEnhance = instantEnhance,
                    onNavigateToCrop = { navController.navigate(Routes.CROP) },
                    onNavigateToOcr = { navController.navigate(Routes.OCR) },
                    onNavigateToEnhance = {
                        navController.navigate(Routes.CROP)
                        navController.navigate(Routes.ENHANCE)
                    }
                )
            },
            onImportGallery = { uris ->
                viewModel.handleGalleryImport(uris) { navController.navigate(Routes.CROP) }
            },
            onOpenBatchReview = {
                viewModel.openPendingBatchInCrop { navController.navigate(Routes.CROP) }
            },
            onClose = { navController.popBackStack() }
        )
    }

    composable(Routes.CROP) {
        val cropState by viewModel.cropState.collectAsStateWithLifecycle()
        val pendingPages by viewModel.pendingPages.collectAsStateWithLifecycle()
        val activePendingIndex by viewModel.activePendingIndex.collectAsStateWithLifecycle()

        CropScreen(
            state = cropState,
            pendingPages = pendingPages,
            activePageIndex = activePendingIndex,
            onSelectPage = viewModel::selectPendingPageForCrop,
            onMovePage = viewModel::movePendingPageInCrop,
            onDeletePage = { idx ->
                viewModel.deletePendingPageInCrop(idx) { navController.popBackStack() }
            },
            onAddPage = if (viewModel.isEditingExistingPage()) null else {
                {
                    viewModel.prepareAddPageFromCrop()
                    if (!navController.popBackStack(Routes.CAMERA, inclusive = false)) {
                        navController.navigate(Routes.CAMERA) { launchSingleTop = true }
                    }
                }
            },
            onQuadChange = viewModel::updateCropQuad,
            onRunAiDetect = viewModel::runAiCornerDetection,
            onSnapOnDevice = viewModel::snapQuadOnDevice,
            onFullFrame = viewModel::selectFullFrameQuad,
            onRotate90 = viewModel::rotateCropImage90,
            onSplitBookSpread = viewModel::splitActiveCropAsBookSpread,
            onOneTapFixAndProceed = {
                viewModel.oneTapCropFixAndEnhance { navController.navigate(Routes.ENHANCE) }
            },
            onConfirmCrop = {
                viewModel.confirmCropAndEnhance { navController.navigate(Routes.ENHANCE) }
            },
            onBack = { navController.popBackStack() }
        )
    }

    composable(Routes.ENHANCE) {
        val enhanceState by viewModel.enhanceState.collectAsStateWithLifecycle()
        val pendingPages by viewModel.pendingPages.collectAsStateWithLifecycle()
        val activePendingIndex by viewModel.activePendingIndex.collectAsStateWithLifecycle()

        EnhanceScreen(
            state = enhanceState,
            batchCount = pendingPages.size,
            pendingPages = pendingPages,
            activePageIndex = activePendingIndex,
            onSelectPage = viewModel::selectPendingPageForEnhance,
            onMovePage = viewModel::movePendingPageInEnhance,
            onDeletePage = { idx ->
                viewModel.deletePendingPageInEnhance(idx) {
                    navController.popBackStack(Routes.CAMERA, inclusive = false)
                }
            },
            onAddPage = if (viewModel.isEditingExistingPage()) null else {
                {
                    viewModel.prepareAddPageFromEnhance()
                    if (!navController.popBackStack(Routes.CAMERA, inclusive = false)) {
                        navController.navigate(Routes.CAMERA) { launchSingleTop = true }
                    }
                }
            },
            onApplySettingsToAll = viewModel::applyEnhanceSettingsToAllPendingPages,
            onSelectFilter = viewModel::selectFilter,
            onBrightnessChange = viewModel::setEnhanceBrightness,
            onContrastChange = viewModel::setEnhanceContrast,
            onResetAdjustments = viewModel::resetEnhanceAdjustments,
            onRotate90 = viewModel::rotateEnhanceImage90,
            onTitleChange = viewModel::updateEnhanceTitle,
            onCategoryChange = viewModel::updateEnhanceCategory,
            onTagsChange = viewModel::updateEnhanceTags,
            onSuggestMetadata = { viewModel.suggestMetadataForEnhance(silent = false) },
            onToggleShadowClean = viewModel::toggleEnhanceShadowClean,
            onOneTapLocalFix = viewModel::applyOneTapLocalDeskewAndShadowClean,
            onCleanWithAi = viewModel::cleanEnhanceWithAi,
            onRestorePerspectiveSkewGlare = viewModel::restoreEnhancePerspectiveSkewAndGlareWithAi,
            onUndoAiClean = viewModel::undoEnhanceAiCleanup,
            onDismissAiCleanupError = viewModel::clearEnhanceAiCleanupError,
            onBackToCrop = { navController.popBackStack() },
            onSave = {
                viewModel.saveCurrentScan { docId ->
                    navController.navigate(Routes.detail(docId)) {
                        popUpTo(Routes.MAIN) { inclusive = false }
                    }
                }
            }
        )
    }

    composable(
        route = Routes.DETAIL,
        arguments = listOf(navArgument("docId") { type = NavType.LongType })
    ) { backStackEntry ->
        val docId = backStackEntry.arguments?.getLong("docId") ?: return@composable
        LaunchedEffect(docId) { viewModel.recordDocumentOpened(docId) }
        val docState by viewModel.observeDocument(docId).collectAsStateWithLifecycle(initialValue = null)
        val summaryState by viewModel.summaryState.collectAsStateWithLifecycle()
        val folders by viewModel.folders.collectAsStateWithLifecycle()
        val signatures by viewModel.signatures.collectAsStateWithLifecycle()
        val settings by viewModel.settings.collectAsStateWithLifecycle()
        val receiptState by viewModel.receiptState.collectAsStateWithLifecycle()
        val allDocumentsRaw by viewModel.allDocumentsRaw.collectAsStateWithLifecycle()
        val allChecklists by viewModel.allChecklists.collectAsStateWithLifecycle()
        val allStatuses by viewModel.allStatuses.collectAsStateWithLifecycle()
        val isExtractingChecklist by viewModel.isExtractingChecklist.collectAsStateWithLifecycle()
        val qualityAuditState by viewModel.qualityAuditState.collectAsStateWithLifecycle()
        val pageBookmarks by viewModel.pageBookmarks.collectAsStateWithLifecycle()

        DocumentDetailScreen(
            docWithPages = docState,
            summaryState = summaryState,
            folders = folders,
            signatures = signatures,
            settings = settings,
            onBack = { navController.popBackStack() },
            onRename = { viewModel.renameDocument(docId, it) },
            onChangeCategory = { viewModel.updateDocumentCategory(docId, it) },
            onToggleFavorite = {
                docState?.let { viewModel.toggleFavorite(docId, it.document.isFavorite) }
            },
            onTogglePin = {
                docState?.let { viewModel.togglePin(docId, it.document.isPinned) }
            },
            onMoveToFolder = { folderId -> viewModel.moveDocumentToFolder(docId, folderId) },
            onUpdateWatermark = { text -> viewModel.updateDocumentWatermark(docId, text) },
            onOpenOcrForPage = { page ->
                viewModel.openOcrForImagePath(
                    imagePath = page.processedPath,
                    title = docState?.document?.title ?: "OCR Metin",
                    documentId = docId
                )
                navController.navigate(Routes.OCR)
            },
            onOpenAnnotatePage = { page ->
                viewModel.openAnnotatePage(docId, page)
                navController.navigate(Routes.ANNOTATE)
            },
            onOpenSignaturePlacement = { page ->
                viewModel.openSignaturePlacement(docId, page)
                navController.navigate(Routes.SIGN_PLACEMENT)
            },
            onStampSignature = { page, sig, cx, cy, wf ->
                viewModel.stampSignatureOnPage(page, sig, cx, cy, wf)
            },
            onOpenSignatureStudio = { navController.navigate(Routes.SIGNATURES) },
            onDuplicatePage = viewModel::duplicatePage,
            onUpdateNotes = { text -> viewModel.updateDocumentNotes(docId, text) },
            onEditPage = { page ->
                viewModel.openExistingPageForEdit(page) { navController.navigate(Routes.CROP) }
            },
            onAddPageCamera = {
                viewModel.startAppendSession(docId)
                navController.navigate(Routes.CAMERA)
            },
            onAddPageGallery = { uris ->
                viewModel.startAppendSession(docId)
                viewModel.handleGalleryImport(uris) { navController.navigate(Routes.CROP) }
            },
            onMovePage = { from, to ->
                docState?.let { viewModel.movePage(docId, it.sortedPages, from, to) }
            },
            onRotatePage = viewModel::rotatePage90,
            onDeletePage = { page ->
                viewModel.deletePage(page) { navController.popBackStack(Routes.MAIN, false) }
            },
            onDeleteDocument = {
                docState?.let {
                    viewModel.deleteDocument(it) { navController.popBackStack(Routes.MAIN, false) }
                }
            },
            onSharePdf = { docState?.let { viewModel.exportAndSharePdf(it) } },
            onSharePdfWithOptions = { preset, includeNumbers ->
                docState?.let {
                    viewModel.exportAndSharePdf(
                        docWithPages = it,
                        compressionOverride = preset,
                        includePageNumbersOverride = includeNumbers
                    )
                }
            },
            onSharePdfAdvanced = { opts ->
                docState?.let { viewModel.exportAndSharePdfWithOptions(it, opts) }
            },
            onPrintPdfWithOptions = { preset, includeNumbers ->
                docState?.let {
                    viewModel.printDocumentPdf(
                        docWithPages = it,
                        compressionOverride = preset,
                        includePageNumbersOverride = includeNumbers
                    )
                }
            },
            onPrintPdfAdvanced = { opts ->
                docState?.let { viewModel.printDocumentPdfWithOptions(it, opts) }
            },
            onSavePdfToUri = { uri -> docState?.let { viewModel.writePdfToUri(it, uri) } },
            onSavePdfToUriWithOptions = { uri, preset, includeNumbers ->
                docState?.let {
                    viewModel.writePdfToUri(
                        docWithPages = it,
                        targetUri = uri,
                        compressionOverride = preset,
                        includePageNumbersOverride = includeNumbers
                    )
                }
            },
            onSavePdfAdvanced = { uri, opts ->
                docState?.let { viewModel.writePdfToUriWithOptions(it, uri, opts) }
            },
            onShareCurrentImage = { path -> docState?.let { viewModel.sharePageImages(it, path) } },
            onRequestAiSummary = { path -> viewModel.analyzeDocumentSummary(path) },
            onDismissAiSummary = viewModel::clearSummaryState,
            onBatchOcrDocument = {
                docState?.let {
                    viewModel.openBatchOcrForDocument(it)
                    navController.navigate(Routes.OCR)
                }
            },
            onExportLongImage = { docState?.let(viewModel::exportLongImage) },
            onAppendPdfUri = { uri -> viewModel.appendPdfPagesToDocument(docId, uri) },
            onCombineToIdA4 = {
                docState?.let {
                    viewModel.combineDocumentFirstTwoPagesToIdA4(it) { newId ->
                        navController.navigate(Routes.detail(newId))
                    }
                }
            },
            onToggleVaultLock = {
                docState?.let { doc ->
                    if (doc.document.isLocked) {
                        viewModel.removeDocumentFromVault(doc)
                    } else if (!settings.hasPinSet) {
                        navController.navigate(Routes.PIN_SETUP)
                    } else {
                        viewModel.moveDocumentToVault(doc) { navController.popBackStack() }
                    }
                }
            },
            receiptState = receiptState,
            onAnalyzeReceipt = { path ->
                docState?.let { viewModel.analyzeDocumentReceipt(it, path) }
            },
            onDismissReceiptState = viewModel::clearReceiptState,
            onUpdateTags = { tags -> viewModel.updateDocumentTags(docId, tags) },
            onOpenSplitPages = { navController.navigate(Routes.splitPages(docId)) },
            onSaveReminder = { triggerAt, note ->
                docState?.let { viewModel.setDocumentReminder(it, triggerAt, note) }
            },
            onClearReminder = { viewModel.clearDocumentReminder(docId) },
            onReadAsBusinessCard = { path ->
                viewModel.extractBusinessCardFromPath(path)
                navController.navigate(Routes.BUSINESS_CARD)
            },
            onApplyFilterToAllPages = { filter, brightness, contrast ->
                docState?.let { viewModel.applyFilterToAllPages(it, filter, brightness, contrast) }
            },
            onOpenDocumentChat = {
                docState?.let {
                    viewModel.openDocumentChat(it)
                    navController.navigate(Routes.DOCUMENT_CHAT)
                }
            },
            onExportDocx = { docState?.let(viewModel::exportDocumentAsDocx) },
            onCleanPageShadows = { page ->
                docState?.let { viewModel.cleanPageShadowsOnDocument(it, page) }
            },
            onExtractTableFromPage = { page ->
                viewModel.extractTableFromPath(
                    imagePath = page.processedPath,
                    fallbackTitle = docState?.document?.title
                )
                navController.navigate(Routes.TABLE_EXTRACT)
            },
            onStampOfficialBadge = { page, text, includeDate, dateStr, colorArgb, cx, cy, scaleFrac, rot ->
                docState?.let { doc ->
                    viewModel.stampOfficialBadgeOnPage(
                        docWithPages = doc,
                        page = page,
                        stampText = text,
                        includeDate = includeDate,
                        customDateText = dateStr,
                        colorArgb = colorArgb,
                        centerNormX = cx,
                        centerNormY = cy,
                        scaleFraction = scaleFrac,
                        rotationDegrees = rot
                    )
                }
            },
            onOpenAnnotateAutoPii = { page ->
                viewModel.openAnnotatePage(docId, page, autoScanPii = true)
                navController.navigate(Routes.ANNOTATE)
            },
            onQuickSharePreset = { preset, baseOpts ->
                docState?.let { doc -> viewModel.quickSharePdfPreset(doc, preset, baseOpts) }
            },
            onSplitBookSpreadPage = { page ->
                docState?.let { viewModel.splitBookSpreadPageOnDocument(it, page) }
            },
            onAnalyzeContractRisks = { page ->
                docState?.let { doc ->
                    viewModel.analyzeContractDocument(doc, page)
                    navController.navigate(Routes.CONTRACT_ANALYSIS)
                }
            },
            onDraftReply = { page ->
                docState?.let { doc ->
                    viewModel.openReplyDraftForDocument(doc, page)
                    navController.navigate(Routes.DOCUMENT_REPLY)
                }
            },
            onExportSearchablePdf = { docState?.let(viewModel::exportSearchablePdf) },
            onTranscribeHandwriting = { page ->
                docState?.let { doc ->
                    viewModel.openHandwritingForDocument(doc, page)
                    navController.navigate(Routes.HANDWRITING)
                }
            },
            onOpenPdfSecurity = {
                docState?.let { doc ->
                    viewModel.openPdfSecurityForDocument(doc)
                    navController.navigate(Routes.PDF_SECURITY)
                }
            },
            onApplyNamingTemplate = { docState?.let(viewModel::applyNamingTemplateToDocument) },
            onExtractDeadlines = { page ->
                docState?.let { doc ->
                    viewModel.analyzeDeadlinesForDocument(doc, page)
                    navController.navigate(Routes.DEADLINE_CALENDAR)
                }
            },
            onExtractImages = {
                docState?.let { doc ->
                    viewModel.openPdfImageExtractForDocument(doc)
                    navController.navigate(Routes.PDF_IMAGE_EXTRACT)
                }
            },
            onCompareDocument = {
                docState?.let { doc ->
                    viewModel.clearCompareState()
                    viewModel.setCompareDocumentA(doc)
                    navController.navigate(Routes.DOCUMENT_COMPARE)
                }
            },
            onGenerateStudyPack = { page ->
                docState?.let { doc ->
                    viewModel.generateStudyPackForDocument(doc, page)
                    navController.navigate(Routes.STUDY_FLASHCARDS)
                }
            },
            allDocuments = allDocumentsRaw,
            onOpenRelatedDocument = { relatedDocId -> navController.navigate(Routes.detail(relatedDocId)) },
            onSimplifyPlainTurkish = { page ->
                docState?.let { doc ->
                    viewModel.simplifyDocumentToPlainTurkish(doc, page)
                    navController.navigate(Routes.PLAIN_LANGUAGE)
                }
            },
            onOpenAudioReader = { page ->
                docState?.let { doc ->
                    viewModel.openAudioReaderForDocument(doc, page)
                    navController.navigate(Routes.AUDIO_READER)
                }
            },
            onCompressPdf = {
                docState?.let { doc ->
                    viewModel.openPdfCompressorForDocument(doc)
                    navController.navigate(Routes.PDF_COMPRESSOR)
                }
            },
            checklistItems = allChecklists[docId].orEmpty(),
            isExtractingChecklist = isExtractingChecklist,
            onAddChecklistItem = { text -> viewModel.addChecklistItem(docId, text) },
            onToggleChecklistItem = { itemId -> viewModel.toggleChecklistItem(docId, itemId) },
            onDeleteChecklistItem = { itemId -> viewModel.deleteChecklistItem(docId, itemId) },
            onClearCompletedChecklist = { viewModel.clearCompletedChecklist(docId) },
            onExtractChecklistAi = { page ->
                docState?.let { doc -> viewModel.extractChecklistItemsWithAi(doc, page) }
            },
            onExtractKeyEntities = { page ->
                docState?.let { doc ->
                    viewModel.extractKeyEntitiesForDocument(doc, page)
                    navController.navigate(Routes.KEY_ENTITIES)
                }
            },
            onOpenQuickMessage = { page ->
                docState?.let { doc ->
                    viewModel.openQuickMessageForDocument(doc, page)
                    navController.navigate(Routes.QUICK_MESSAGE)
                }
            },
            onOpenMeetingMinutes = { page ->
                docState?.let { doc ->
                    viewModel.openMeetingMinutesForDocument(doc, page)
                    navController.navigate(Routes.MEETING_MINUTES)
                }
            },
            onOpenWarrantyGuide = { page ->
                docState?.let { doc ->
                    viewModel.openWarrantyGuideForDocument(doc, page)
                    navController.navigate(Routes.WARRANTY_GUIDE)
                }
            },
            onOpenQrArchiveLabel = {
                docState?.let { doc ->
                    viewModel.openQrLabelForDocument(doc)
                    navController.navigate(Routes.QR_ARCHIVE_LABEL)
                }
            },
            onOpenSmartRedaction = { page ->
                docState?.let { doc ->
                    viewModel.openSmartRedactionForDocument(doc, page)
                    navController.navigate(Routes.SMART_REDACTION)
                }
            },
            onOpenPdfHighResImages = {
                docState?.let { doc ->
                    viewModel.openPdfHighResForDocument(doc)
                    navController.navigate(Routes.PDF_HIGH_RES)
                }
            },
            onOpenPresentationDeck = { page ->
                docState?.let { doc ->
                    viewModel.openPresentationForDocument(doc, page)
                    navController.navigate(Routes.PRESENTATION_DECK)
                }
            },
            workflowStatus = allStatuses[docId] ?: DocumentWorkflowStatus.NONE,
            onChangeWorkflowStatus = { status -> viewModel.setDocumentWorkflowStatus(docId, status) },
            qualityAuditState = qualityAuditState,
            onRunQualityAudit = { docState?.let(viewModel::runQualityAuditForDocument) },
            onClearQualityAudit = viewModel::clearQualityAuditState,
            onOpenFormExtractor = { page ->
                docState?.let { doc ->
                    viewModel.openFormExtractForDocument(doc, page)
                    navController.navigate(Routes.FORM_EXTRACTOR)
                }
            },
            onOpenPdfWatermarkTool = {
                docState?.let { doc ->
                    viewModel.openPdfWatermarkForDocument(doc)
                    navController.navigate(Routes.PDF_WATERMARK)
                }
            },
            onOpenBilingualTranslate = { page ->
                docState?.let { doc ->
                    viewModel.openBilingualForDocument(doc, page)
                    navController.navigate(Routes.BILINGUAL_TRANSLATE)
                }
            },
            onOpenPdfA4Normalizer = {
                docState?.let { doc ->
                    viewModel.openPdfNormalizerForDocument(doc)
                    navController.navigate(Routes.PDF_A4_NORMALIZER)
                }
            },
            onOpenAnomalyAudit = { page ->
                docState?.let { doc ->
                    viewModel.openAnomalyAuditForDocument(doc, page)
                    navController.navigate(Routes.ANOMALY_AUDIT)
                }
            },
            onOpenPdfNupLayout = {
                docState?.let { doc ->
                    viewModel.openPdfNupForDocument(doc)
                    navController.navigate(Routes.PDF_NUP_LAYOUT)
                }
            },
            onOpenPdfPrivacyPackager = {
                docState?.let { doc ->
                    viewModel.openPdfPrivacyForDocument(doc)
                    navController.navigate(Routes.PDF_PRIVACY_PACKAGER)
                }
            },
            onOpenPdfBookletTrim = {
                docState?.let { doc ->
                    viewModel.openPdfBookletForDocument(doc)
                    navController.navigate(Routes.PDF_BOOKLET_TRIM)
                }
            },
            onOpenPdfFormFill = {
                docState?.let { doc ->
                    viewModel.openPdfFormFillForDocument(doc)
                    navController.navigate(Routes.PDF_FORM_FILL)
                }
            },
            openPdfSheetOnStart = openPdfSheetForDocId() == docId,
            initialLayoutModeOverride = if (openPdfSheetForDocId() == docId) openPdfLayoutOverride() else null,
            onConsumeOpenPdfSheet = onConsumeOpenPdfSheet,
            bookmarkedPageIds = pageBookmarks[docId].orEmpty(),
            onTogglePageBookmark = { pageId -> viewModel.togglePageBookmark(docId, pageId) },
            onExportBookmarkedPdf = { docState?.let { viewModel.exportBookmarkedPagesPdf(it) } },
            onTransferPageToDocument = { page, targetDocId, move ->
                viewModel.transferPageToDocument(
                    page = page,
                    targetDocumentId = targetDocId,
                    move = move,
                    onSourceDocumentRemoved = { navController.popBackStack() }
                )
            }
        )
    }

    composable(Routes.OCR) {
        val context = LocalContext.current
        val ocrState by viewModel.ocrState.collectAsStateWithLifecycle()
        OcrResultScreen(
            state = ocrState,
            onTextChange = viewModel::updateOcrText,
            onTranslate = viewModel::translateCurrentOcr,
            onPolishText = viewModel::polishCurrentOcr,
            onRepairWithMode = viewModel::repairCurrentOcr,
            onUndoOcr = viewModel::undoLastOcrChange,
            onOpenTableExtract = ocrState.sourceImagePath?.takeIf { it.isNotBlank() }?.let { path ->
                {
                    viewModel.extractTableFromPath(path, ocrState.title)
                    navController.navigate(Routes.TABLE_EXTRACT)
                }
            },
            onSaveToDocument = viewModel::saveOcrTextToLinkedDocument,
            onShareTxt = viewModel::shareOcrAsTxt,
            onExportDocx = viewModel::exportOcrAsDocx,
            onCopiedNotice = { Toast.makeText(context, "Metin panoya kopyalandı", Toast.LENGTH_SHORT).show() },
            onBack = { navController.popBackStack() }
        )
    }

    composable(Routes.SIGNATURES) {
        val signatures by viewModel.signatures.collectAsStateWithLifecycle()
        SignatureStudioScreen(
            signatures = signatures,
            onSaveSignature = viewModel::saveSignature,
            onDeleteSignature = viewModel::deleteSignature,
            onBack = { navController.popBackStack() }
        )
    }

    composable(Routes.SIGN_PLACEMENT) {
        val signaturePlacementState by viewModel.signaturePlacementState.collectAsStateWithLifecycle()
        val signatures by viewModel.signatures.collectAsStateWithLifecycle()
        SignaturePlacementScreen(
            state = signaturePlacementState,
            signatures = signatures,
            onSelectSignature = viewModel::selectPlacementSignature,
            onToggleTargetPage = viewModel::toggleSignatureTargetPage,
            onSelectAllPages = viewModel::selectAllSignatureTargetPages,
            onSelectOnlyCurrentPage = viewModel::selectOnlyCurrentSignaturePage,
            onOpenStudio = { navController.navigate(Routes.SIGNATURES) },
            onApply = { sig, cx, cy, wf, stampText, dateText, stampColorArgb ->
                viewModel.stampSignatureOnSelectedPages(
                    signature = sig,
                    centerNormX = cx,
                    centerNormY = cy,
                    widthFraction = wf,
                    stampText = stampText,
                    dateText = dateText,
                    stampColorArgb = stampColorArgb
                ) {
                    navController.popBackStack()
                }
            },
            onBack = {
                viewModel.clearSignaturePlacement()
                navController.popBackStack()
            }
        )
    }

    composable(Routes.ANNOTATE) {
        val annotatePageState by viewModel.annotatePageState.collectAsStateWithLifecycle()
        AnnotatePageScreen(
            state = annotatePageState,
            onApply = { strokes, redactions, textNotes ->
                annotatePageState?.let { s ->
                    viewModel.saveAnnotatedPage(
                        page = s.page,
                        strokes = strokes,
                        redactions = redactions,
                        textNotes = textNotes
                    ) {
                        navController.popBackStack()
                    }
                }
            },
            onScanPii = viewModel::scanSensitivePiiInAnnotate,
            onTogglePiiItem = viewModel::toggleDetectedPiiItem,
            onDismissPiiError = viewModel::clearPiiError,
            onBack = {
                viewModel.clearAnnotatePage()
                navController.popBackStack()
            }
        )
    }
}

internal fun NavGraphBuilder.registerVaultBackupAndArchiveRoutes(
    activity: FragmentActivity,
    navController: NavHostController,
    viewModel: ScannerViewModel,
    biometricUnlockActive: Boolean
) {
    composable(Routes.TRASH) {
        val trashedDocuments by viewModel.trashedDocuments.collectAsStateWithLifecycle()
        val settings by viewModel.settings.collectAsStateWithLifecycle()
        TrashScreen(
            trashedDocuments = trashedDocuments,
            retentionDays = settings.trashRetentionDays,
            onRestore = viewModel::restoreDocument,
            onDeleteForever = viewModel::permanentlyDeleteDocument,
            onEmptyTrash = viewModel::emptyTrash,
            onRestoreBatch = viewModel::restoreDocumentsBatch,
            onDeleteForeverBatch = viewModel::permanentlyDeleteDocumentsBatch,
            onBack = { navController.popBackStack() }
        )
    }

    composable(Routes.VAULT) {
        val lockedDocuments by viewModel.lockedDocuments.collectAsStateWithLifecycle()
        val settings by viewModel.settings.collectAsStateWithLifecycle()
        VaultScreen(
            lockedDocuments = lockedDocuments,
            autoLockTimeout = settings.autoLockTimeout,
            onChangeAutoLockTimeout = viewModel::setAutoLockTimeout,
            onUserInteraction = viewModel::touchVaultSession,
            onCheckAutoLockExpired = viewModel::checkVaultInactivityAndLockIfNeeded,
            onOpenDocument = { docId -> navController.navigate(Routes.detail(docId)) },
            onUnlockDocument = viewModel::removeDocumentFromVault,
            onSharePdf = viewModel::exportAndSharePdf,
            onDeleteDocument = { doc -> viewModel.deleteDocument(doc) },
            onLockNow = {
                viewModel.lockVaultAndClearTemp()
                navController.popBackStack()
            },
            onBack = { navController.popBackStack() }
        )
    }

    composable(Routes.PIN_SETUP) {
        PinLockScreen(
            mode = PinMode.SETUP_PIN,
            lockoutUntilMs = 0L,
            onSubmitPin = { true },
            onSetupComplete = { pin ->
                viewModel.setupPin(pin)
                navController.popBackStack()
            },
            onBack = { navController.popBackStack() }
        )
    }

    composable(Routes.PIN_VAULT) {
        val context = LocalContext.current
        val settings by viewModel.settings.collectAsStateWithLifecycle()
        PinLockScreen(
            mode = PinMode.UNLOCK_VAULT,
            lockoutUntilMs = settings.pinLockoutUntilMs,
            biometricAvailable = biometricUnlockActive,
            onRequestBiometric = {
                BiometricHelper.authenticate(
                    activity = activity,
                    title = "Gizli Kasa",
                    subtitle = "Şifreli belgelere erişmek için doğrulayın",
                    onSuccess = {
                        viewModel.unlockVaultByBiometric()
                        navController.navigate(Routes.VAULT) {
                            popUpTo(Routes.PIN_VAULT) { inclusive = true }
                        }
                    },
                    onError = { msg -> Toast.makeText(context, msg, Toast.LENGTH_SHORT).show() }
                )
            },
            onSubmitPin = { pin ->
                val ok = viewModel.verifyPinAndUnlockVault(pin)
                if (ok) {
                    navController.navigate(Routes.VAULT) {
                        popUpTo(Routes.PIN_VAULT) { inclusive = true }
                    }
                }
                ok
            },
            onBack = { navController.popBackStack() }
        )
    }

    composable(Routes.BACKUP) {
        val context = LocalContext.current
        val settings by viewModel.settings.collectAsStateWithLifecycle()
        val storageStats by viewModel.storageStats.collectAsStateWithLifecycle()
        val lockedDocuments by viewModel.lockedDocuments.collectAsStateWithLifecycle()
        val backupState by viewModel.backupState.collectAsStateWithLifecycle()
        val firestoreSyncState by viewModel.firestoreSyncState.collectAsStateWithLifecycle()

        BackupSyncScreen(
            settings = settings,
            storageStats = storageStats,
            lockedCount = lockedDocuments.size,
            backupState = backupState,
            onToggleIncludeVault = viewModel::setIncludeVaultInBackup,
            onToggleAutoDriveBackup = viewModel::setAutoDriveBackupOnSave,
            onConnectGoogleDrive = viewModel::connectAndRefreshGoogleDrive,
            onBackupToGoogleDrive = viewModel::backupToGoogleDriveOneTap,
            onRefreshDriveBackups = viewModel::refreshDriveBackupsList,
            onRestoreFromDrive = viewModel::restoreFromGoogleDrive,
            onDeleteDriveBackup = viewModel::deleteDriveBackup,
            onDisconnectGoogleDrive = viewModel::disconnectGoogleDrive,
            onDriveConsentResult = viewModel::handleDriveConsentResult,
            onConsumeConsentIntent = viewModel::consumeDriveConsentIntent,
            onBackupToUri = viewModel::backupToUri,
            onShareBackupZip = viewModel::shareBackupZip,
            onRestoreFromUri = viewModel::restoreFromUri,
            onCreateEncryptedBackupToUri = viewModel::createEncryptedBackupToUri,
            onShareEncryptedBackup = viewModel::shareEncryptedBackup,
            onSmartRestoreFromUri = viewModel::handleBackupFilePickedForRestore,
            onSubmitEncryptedRestorePassword = viewModel::submitEncryptedRestorePassword,
            onDismissEncryptedRestorePrompt = viewModel::dismissEncryptedRestorePrompt,
            firestoreSyncState = firestoreSyncState,
            onAttemptSilentFirestoreSignIn = { viewModel.attemptSilentFirestoreSignIn(context) },
            onSignInFirestore = { viewModel.signInWithGoogleForFirestore(context) },
            onSignOutFirestore = { viewModel.signOutFirestore(context) },
            onSyncToFirestore = { viewModel.syncDocumentsToFirestore(silent = false) },
            onRestoreFromFirestore = viewModel::restoreDocumentsFromFirestore,
            onDeleteCloudDocument = viewModel::deleteCloudFirestoreDocument,
            onToggleAutoFirestoreSync = viewModel::setAutoFirestoreSyncOnSave,
            onOpenCloudArchive = { navController.navigate(Routes.CLOUD_ARCHIVE) },
            onBack = { navController.popBackStack() }
        )
    }

    composable(Routes.CLOUD_ARCHIVE) {
        val context = LocalContext.current
        val firestoreSyncState by viewModel.firestoreSyncState.collectAsStateWithLifecycle()
        val allDocumentsRaw by viewModel.allDocumentsRaw.collectAsStateWithLifecycle()
        val localSyncMap = remember(
            firestoreSyncState.userId,
            firestoreSyncState.cloudDocuments.size,
            firestoreSyncState.lastResultText
        ) {
            viewModel.getLocalDocSyncMapForCurrentUser()
        }
        CloudArchiveScreen(
            firestoreSyncState = firestoreSyncState,
            onAttemptSilentFirestoreSignIn = { viewModel.attemptSilentFirestoreSignIn(context) },
            onSignInFirestore = { viewModel.signInWithGoogleForFirestore(context) },
            onSignOutFirestore = { viewModel.signOutFirestore(context) },
            onSyncToFirestore = { viewModel.syncDocumentsToFirestore(silent = false) },
            onRestoreAllFromFirestore = viewModel::restoreDocumentsFromFirestore,
            onRestoreSingleDocument = viewModel::restoreSingleCloudDocument,
            onDeleteCloudDocument = viewModel::deleteCloudFirestoreDocument,
            onUpdateCloudDocumentTags = viewModel::updateCloudDocumentTags,
            onBatchUpdateCloudTags = viewModel::batchUpdateCloudDocumentTags,
            onBatchRestoreCloudDocuments = viewModel::batchRestoreCloudDocuments,
            onBatchDeleteCloudDocuments = viewModel::batchDeleteCloudDocuments,
            localDocuments = allDocumentsRaw,
            localSyncMap = localSyncMap,
            onPushLocalToCloud = viewModel::pushLocalDocumentToCloud,
            onBack = { navController.popBackStack() }
        )
    }

    composable(Routes.STORAGE_HYGIENE) {
        val allDocumentsRaw by viewModel.allDocumentsRaw.collectAsStateWithLifecycle()
        val storageStats by viewModel.storageStats.collectAsStateWithLifecycle()
        StorageHygieneScreen(
            allDocuments = allDocumentsRaw,
            cacheBytes = storageStats.cacheBytes,
            onBack = { navController.popBackStack() },
            onOpenDocument = { docId -> navController.navigate(Routes.detail(docId)) },
            onDeleteDocument = { doc -> viewModel.deleteDocument(doc) },
            onClearCache = { viewModel.clearAllTempFiles() },
            onLoadTempSummary = viewModel::loadTempCleanupSummary,
            onCleanAllTempFiles = { onResult -> viewModel.clearAllTempFiles(onResult) }
        )
    }

    composable(Routes.EXPIRY_DASHBOARD) {
        val allDocumentsRaw by viewModel.allDocumentsRaw.collectAsStateWithLifecycle()
        ExpiryDashboardScreen(
            allDocuments = allDocumentsRaw,
            onBack = { navController.popBackStack() },
            onOpenDocument = { docId -> navController.navigate(Routes.detail(docId)) },
            onScanDeadlinesWithAi = { doc ->
                viewModel.analyzeDeadlinesForDocument(doc)
                navController.navigate(Routes.DEADLINE_CALENDAR)
            },
            onAddToCalendar = viewModel::addDocumentExpiryToCalendar,
            onUpdateExpiryDate = { doc, dateMs ->
                viewModel.setDocumentReminder(doc, dateMs, doc.document.reminderNote.ifBlank { "Son kullanma tarihi" })
            }
        )
    }
}

internal fun NavGraphBuilder.registerPdfAndToolRoutes(
    navController: NavHostController,
    viewModel: ScannerViewModel
) {
    composable(Routes.ID_A4) {
        IdCardA4Screen(
            defaultTitle = viewModel.generateDefaultTitle(DocumentCategory.ID),
            onOpenIdCamera = {
                viewModel.startNewScanSession(CaptureMode.ID)
                navController.navigate(Routes.CAMERA)
            },
            onSaveDocument = { frontUri, backUri, title, border, labels, watermark, wmColor, wmOpacity, wmTiled, wmDate ->
                viewModel.createIdCardA4Document(
                    frontUri = frontUri,
                    backUri = backUri,
                    title = title,
                    includeBorder = border,
                    includeLabels = labels,
                    watermarkText = watermark,
                    watermarkColorArgb = wmColor,
                    watermarkOpacity = wmOpacity,
                    watermarkTiled = wmTiled,
                    watermarkIncludeDate = wmDate,
                    onSaved = { docId ->
                        navController.navigate(Routes.detail(docId)) {
                            popUpTo(Routes.MAIN) { inclusive = false }
                        }
                    }
                )
            },
            onSharePdf = { frontUri, backUri, title, border, labels, watermark, wmColor, wmOpacity, wmTiled, wmDate ->
                viewModel.shareIdCardA4Pdf(
                    frontUri = frontUri,
                    backUri = backUri,
                    title = title,
                    includeBorder = border,
                    includeLabels = labels,
                    watermarkText = watermark,
                    watermarkColorArgb = wmColor,
                    watermarkOpacity = wmOpacity,
                    watermarkTiled = wmTiled,
                    watermarkIncludeDate = wmDate
                )
            },
            onBack = { navController.popBackStack() }
        )
    }

    composable(
        route = Routes.SPLIT_PAGES,
        arguments = listOf(navArgument("docId") { type = NavType.LongType })
    ) { backStackEntry ->
        val docId = backStackEntry.arguments?.getLong("docId") ?: return@composable
        val docState by viewModel.observeDocument(docId).collectAsStateWithLifecycle(initialValue = null)
        val loadedDoc = docState
        if (loadedDoc == null) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        } else {
            SplitPagesScreen(
                docWithPages = loadedDoc,
                onCreateNewDocument = { selectedIds, title ->
                    viewModel.splitPagesToNewDocument(loadedDoc, selectedIds, title) { newId ->
                        navController.navigate(Routes.detail(newId)) {
                            popUpTo(Routes.SPLIT_PAGES) { inclusive = true }
                        }
                    }
                },
                onExportSelectedPdf = { selectedIds, title ->
                    viewModel.exportSelectedPagesPdf(loadedDoc, selectedIds, title)
                },
                onBack = { navController.popBackStack() }
            )
        }
    }

    composable(Routes.PDF_SECURITY) {
        val pdfSecurityState by viewModel.pdfSecurityState.collectAsStateWithLifecycle()
        PdfSecurityScreen(
            state = pdfSecurityState,
            onBack = { navController.popBackStack() },
            onModeSelect = viewModel::setPdfSecurityMode,
            onPickPdfUri = viewModel::pickPdfSecurityUri,
            onPasswordChange = viewModel::updatePdfSecurityPassword,
            onConfirmPasswordChange = viewModel::updatePdfSecurityConfirmPassword,
            onCurrentPasswordChange = viewModel::updatePdfSecurityCurrentPassword,
            onAllowPrintChange = viewModel::updatePdfSecurityAllowPrint,
            onAllowCopyChange = viewModel::updatePdfSecurityAllowCopy,
            onProcess = viewModel::processPdfSecurity,
            onShareResult = viewModel::shareSecuredPdf,
            onSaveResultToUri = viewModel::saveSecuredPdfToUri
        )
    }

    composable(Routes.PDF_IMAGE_EXTRACT) {
        val context = LocalContext.current
        val pdfImageExtractState by viewModel.pdfImageExtractState.collectAsStateWithLifecycle()
        PdfImageExtractScreen(
            state = pdfImageExtractState,
            onBack = { navController.popBackStack() },
            onPickPdfUri = viewModel::pickPdfForImageExtract,
            onModeSelect = viewModel::selectPdfImageExtractMode,
            onToggleSelect = viewModel::toggleExtractedImageSelection,
            onSelectAll = viewModel::toggleSelectAllExtractedImages,
            onSaveSelectedToGallery = viewModel::saveSelectedPdfImagesToGallery,
            onShareSelected = viewModel::shareSelectedPdfImages,
            onShareSelectedAsZip = viewModel::shareSelectedPdfImagesAsZip,
            onToggleTextPage = viewModel::toggleExtractedTextPage,
            onShareExtractedText = viewModel::shareSelectedPdfText,
            onSaveExtractedTextToUri = viewModel::saveSelectedPdfTextToUri,
            onCopiedTextNotice = { Toast.makeText(context, "Metin panoya kopyalandı", Toast.LENGTH_SHORT).show() }
        )
    }

    composable(Routes.PDF_ORGANIZER) {
        val pdfOrganizerState by viewModel.pdfOrganizerState.collectAsStateWithLifecycle()
        PdfPageOrganizerScreen(
            state = pdfOrganizerState,
            onBack = { navController.popBackStack() },
            onPickPdfUri = viewModel::pickPdfToOrganize,
            onMovePageLeft = viewModel::moveOrganizedPageLeft,
            onMovePageRight = viewModel::moveOrganizedPageRight,
            onRotatePage = viewModel::rotateOrganizedPage,
            onToggleDeletePage = viewModel::toggleDeleteOrganizedPage,
            onRotateAll = viewModel::rotateAllOrganizedPages,
            onShareResult = viewModel::shareOrganizedPdf,
            onSaveResultToUri = viewModel::saveOrganizedPdfToUri
        )
    }

    composable(Routes.PDF_COMPRESSOR) {
        val pdfCompressorState by viewModel.pdfCompressorState.collectAsStateWithLifecycle()
        PdfCompressorScreen(
            state = pdfCompressorState,
            onBack = { navController.popBackStack() },
            onPickPdfUri = viewModel::pickPdfToCompress,
            onSelectLevel = viewModel::selectCompressLevel,
            onSelectTargetPreset = viewModel::selectCompressTargetPreset,
            onCustomTargetMbChange = viewModel::updateCompressCustomTargetMb,
            onToggleGrayscale = viewModel::toggleCompressGrayscale,
            onQualityChange = viewModel::updateCompressQuality,
            onRunCompress = viewModel::runPdfCompression,
            onShareResult = viewModel::shareCompressedPdf,
            onSaveResultToUri = viewModel::saveCompressedPdfToUri
        )
    }

    composable(Routes.ZIP_EXPORT) {
        val allDocumentsRaw by viewModel.allDocumentsRaw.collectAsStateWithLifecycle()
        val zipExportState by viewModel.zipExportState.collectAsStateWithLifecycle()
        ZipExportScreen(
            allDocuments = allDocumentsRaw,
            state = zipExportState,
            onBack = { navController.popBackStack() },
            onCreateArchive = viewModel::createZipArchive,
            onShareZip = viewModel::shareZipArchive,
            onSaveZipToUri = viewModel::saveZipArchiveToUri
        )
    }

    composable(Routes.EXTERNAL_PDF_MERGE) {
        val externalPdfMergeState by viewModel.externalPdfMergeState.collectAsStateWithLifecycle()
        ExternalPdfMergerScreen(
            state = externalPdfMergeState,
            onBack = { navController.popBackStack() },
            onAddPdfUris = viewModel::addExternalPdfsToMerge,
            onMoveUp = viewModel::moveExternalPdfItemUp,
            onMoveDown = viewModel::moveExternalPdfItemDown,
            onRemoveItem = viewModel::removeExternalPdfItem,
            onOutputNameChange = viewModel::updateExternalPdfOutputName,
            onMerge = viewModel::runExternalPdfMerge,
            onShareMerged = viewModel::shareMergedExternalPdf,
            onSaveMergedToUri = viewModel::saveMergedExternalPdfToUri
        )
    }

    composable(Routes.EXTERNAL_PDF_SPLIT) {
        val externalPdfSplitState by viewModel.externalPdfSplitState.collectAsStateWithLifecycle()
        ExternalPdfSplitterScreen(
            state = externalPdfSplitState,
            onBack = { navController.popBackStack() },
            onPickPdfUri = viewModel::loadExternalPdfForSplit,
            onModeChange = viewModel::updateExternalPdfSplitMode,
            onRangeChange = viewModel::updateExternalPdfSplitRange,
            onPagesPerPartChange = viewModel::updateExternalPdfSplitPagesPerPart,
            onOutputNameChange = viewModel::updateExternalPdfSplitOutputName,
            onRunSplit = viewModel::runExternalPdfSplit,
            onShareOutput = viewModel::shareExternalPdfSplitOutput,
            onSaveOutputToUri = viewModel::saveExternalPdfSplitOutputToUri
        )
    }

    composable(Routes.QR_ARCHIVE_LABEL) {
        val qrLabelState by viewModel.qrLabelState.collectAsStateWithLifecycle()
        QrArchiveLabelScreen(
            state = qrLabelState,
            onBack = { navController.popBackStack() },
            onTitleChange = viewModel::updateQrLabelTitle,
            onArchiveCodeChange = viewModel::updateQrLabelCode,
            onShelfLocationChange = viewModel::updateQrLabelLocation,
            onNoteChange = viewModel::updateQrLabelNote,
            onExportPdf = viewModel::exportQrLabelPdfAndShare,
            onSharePng = viewModel::exportQrLabelPngAndShare,
            onSavePdfToUri = viewModel::saveQrLabelPdfToUri
        )
    }

    composable(Routes.PDF_HIGH_RES) {
        val pdfHighResState by viewModel.pdfHighResState.collectAsStateWithLifecycle()
        PdfHighResImageScreen(
            state = pdfHighResState,
            onBack = { navController.popBackStack() },
            onPickPdfUri = viewModel::openPdfHighResForUri,
            onDpiChange = viewModel::updatePdfHighResDpi,
            onFormatChange = viewModel::updatePdfHighResFormat,
            onPageRangeChange = viewModel::updatePdfHighResPageRange,
            onRenderPages = viewModel::renderHighResPdfPages,
            onToggleSelect = viewModel::toggleHighResPageSelection,
            onSelectAll = viewModel::toggleHighResSelectAll,
            onSaveSelectedToGallery = viewModel::saveHighResPagesToGallery,
            onSaveSelectedAsDocument = {
                viewModel.saveHighResPagesAsDocument { newDocId ->
                    navController.navigate(Routes.detail(newDocId))
                }
            },
            onShareSelectedZip = viewModel::shareHighResPagesAsZip,
            onShareSelectedImages = viewModel::shareHighResSelectedImages
        )
    }

    composable(Routes.BATCH_QR_SHEET) {
        val allDocumentsRaw by viewModel.allDocumentsRaw.collectAsStateWithLifecycle()
        val allStatuses by viewModel.allStatuses.collectAsStateWithLifecycle()
        val batchQrSheetState by viewModel.batchQrSheetState.collectAsStateWithLifecycle()
        BatchQrSheetScreen(
            allDocuments = allDocumentsRaw,
            allStatuses = allStatuses,
            state = batchQrSheetState,
            onBack = { navController.popBackStack() },
            onToggleDocument = viewModel::toggleBatchQrDocument,
            onSelectAll = viewModel::selectAllBatchQrDocuments,
            onClearSelection = viewModel::clearBatchQrSelection,
            onLayoutChange = viewModel::updateBatchQrLayout,
            onCutGuidesChange = viewModel::updateBatchQrCutGuides,
            onShelfPrefixChange = viewModel::updateBatchQrShelfPrefix,
            onExportAndSharePdf = viewModel::exportBatchQrSheetPdfAndShare,
            onSavePdfToUri = viewModel::saveBatchQrSheetPdfToUri
        )
    }

    composable(Routes.PORTFOLIO_PDF) {
        val allDocumentsRaw by viewModel.allDocumentsRaw.collectAsStateWithLifecycle()
        val portfolioPdfState by viewModel.portfolioPdfState.collectAsStateWithLifecycle()
        PortfolioPdfScreen(
            allDocuments = allDocumentsRaw,
            state = portfolioPdfState,
            onBack = { navController.popBackStack() },
            onToggleDocument = viewModel::togglePortfolioDocSelection,
            onMoveUp = viewModel::movePortfolioDocUp,
            onMoveDown = viewModel::movePortfolioDocDown,
            onConfigChange = viewModel::updatePortfolioConfig,
            onExportAndShare = viewModel::exportPortfolioPdfAndShare,
            onSaveToUri = viewModel::savePortfolioPdfToUri
        )
    }

    composable(Routes.PDF_WATERMARK) {
        val pdfWatermarkState by viewModel.pdfWatermarkState.collectAsStateWithLifecycle()
        PdfWatermarkStampScreen(
            state = pdfWatermarkState,
            onBack = { navController.popBackStack() },
            onPickPdfUri = viewModel::loadPdfForWatermarkUri,
            onConfigChange = viewModel::updatePdfWatermarkConfig,
            onExportAndShare = viewModel::exportWatermarkedPdfAndShare,
            onSaveToUri = viewModel::saveWatermarkedPdfToUri
        )
    }

    composable(Routes.PDF_A4_NORMALIZER) {
        val pdfNormalizerState by viewModel.pdfNormalizerState.collectAsStateWithLifecycle()
        PdfPageNormalizerScreen(
            state = pdfNormalizerState,
            onBack = { navController.popBackStack() },
            onPickPdfUri = viewModel::loadPdfForNormalizerUri,
            onConfigChange = viewModel::updatePdfNormalizerConfig,
            onExportAndShare = viewModel::exportNormalizedPdfAndShare,
            onSaveToUri = viewModel::saveNormalizedPdfToUri
        )
    }

    composable(Routes.PDF_NUP_LAYOUT) {
        val pdfNupState by viewModel.pdfNupState.collectAsStateWithLifecycle()
        PdfNupLayoutScreen(
            state = pdfNupState,
            onBack = { navController.popBackStack() },
            onPickPdfUri = viewModel::loadPdfForNupUri,
            onConfigChange = viewModel::updatePdfNupConfig,
            onExportAndShare = viewModel::exportNupPdfAndShare,
            onSaveToUri = viewModel::saveNupPdfToUri
        )
    }

    composable(Routes.PDF_PRIVACY_PACKAGER) {
        val pdfPrivacyState by viewModel.pdfPrivacyState.collectAsStateWithLifecycle()
        PdfPrivacyPackagerScreen(
            state = pdfPrivacyState,
            onBack = { navController.popBackStack() },
            onPickPdfUri = viewModel::loadPdfForPrivacyUri,
            onConfigChange = viewModel::updatePdfPrivacyConfig,
            onPackageAndShare = viewModel::packageCleanPdfAndShare,
            onSaveToUri = viewModel::saveCleanPdfToUri
        )
    }

    composable(Routes.PDF_BOOKLET_TRIM) {
        val pdfBookletState by viewModel.pdfBookletState.collectAsStateWithLifecycle()
        PdfBookletTrimScreen(
            state = pdfBookletState,
            onBack = { navController.popBackStack() },
            onPickPdfUri = viewModel::loadPdfForBookletUri,
            onConfigChange = viewModel::updatePdfBookletConfig,
            onExportAndShare = viewModel::exportBookletPdfAndShare,
            onSaveToUri = viewModel::saveBookletPdfToUri
        )
    }

    composable(Routes.PDF_FORM_FILL) {
        val pdfFormFillState by viewModel.pdfFormFillState.collectAsStateWithLifecycle()
        PdfFormFillScreen(
            state = pdfFormFillState,
            onBack = { navController.popBackStack() },
            onPickPdfUri = viewModel::loadPdfForFormFillUri,
            onSelectPage = viewModel::selectFormFillPage,
            onSelectTool = viewModel::setFormFillActiveTool,
            onDraftTextChange = viewModel::setFormFillDraftText,
            onSelectInkColor = viewModel::setFormFillInkColor,
            onSelectSizePreset = viewModel::setFormFillSizePreset,
            onTapCanvas = viewModel::addFormFillAnnotationAt,
            onSelectAnnotation = viewModel::selectFormFillAnnotation,
            onMoveAnnotation = viewModel::updateFormAnnotationPosition,
            onUpdateSelectedText = viewModel::updateSelectedFormAnnotationText,
            onDeleteAnnotation = viewModel::deleteFormAnnotation,
            onUndoPage = viewModel::undoLastFormAnnotationOnPage,
            onClearPage = viewModel::clearFormAnnotationsOnCurrentPage,
            onExportAndShare = viewModel::exportFilledPdfAndShare,
            onSaveToUri = viewModel::saveFilledPdfToUri
        )
    }
}

internal fun NavGraphBuilder.registerAiAndWorkspaceRoutes(
    navController: NavHostController,
    viewModel: ScannerViewModel,
    onSwitchTab: (MainTab) -> Unit
) {
    composable(Routes.RECEIPT_REPORT) {
        val allDocumentsRaw by viewModel.allDocumentsRaw.collectAsStateWithLifecycle()
        val receiptState by viewModel.receiptState.collectAsStateWithLifecycle()
        val batchReceiptState by viewModel.batchReceiptState.collectAsStateWithLifecycle()
        val receiptBudgetAiState by viewModel.receiptBudgetAiState.collectAsStateWithLifecycle()
        val analyzingDocId = (receiptState as? ReceiptAnalyzeUiState.Loading)?.documentId

        ReceiptReportScreen(
            allDocuments = allDocumentsRaw,
            analyzingDocumentId = analyzingDocId,
            isBatchAnalyzing = batchReceiptState.isRunning,
            batchProgressText = if (batchReceiptState.total > 0) {
                "${batchReceiptState.current} / ${batchReceiptState.total} işleniyor"
            } else {
                ""
            },
            onAnalyzeDocument = { doc -> viewModel.analyzeDocumentReceipt(doc) },
            onAnalyzeAllPending = viewModel::analyzeAllPendingReceipts,
            onExportCsv = viewModel::exportReceiptsCsv,
            onOpenDocument = { docId -> navController.navigate(Routes.detail(docId)) },
            onBack = { navController.popBackStack() },
            budgetAiState = receiptBudgetAiState,
            onMonthlyBudgetInputChange = viewModel::updateMonthlyBudgetInput,
            onRunBudgetAiAnalysis = viewModel::runReceiptBudgetAiAnalysis,
            onClearBudgetAi = viewModel::clearReceiptBudgetAi,
            onSharePdfReport = viewModel::shareReceiptReportPdf,
            onSavePdfReportToUri = viewModel::saveReceiptReportPdfToUri
        )
    }

    composable(Routes.REMINDERS) {
        val reminderDocuments by viewModel.reminderDocuments.collectAsStateWithLifecycle()
        RemindersScreen(
            reminderDocs = reminderDocuments,
            onBack = { navController.popBackStack() },
            onOpenDocument = { docId -> navController.navigate(Routes.detail(docId)) },
            onMarkDone = { doc ->
                viewModel.clearDocumentReminder(doc.document.id, "Hatırlatıcı tamamlandı")
            },
            onClearReminder = { doc -> viewModel.clearDocumentReminder(doc.document.id) }
        )
    }

    composable(Routes.BUSINESS_CARD) {
        val context = LocalContext.current
        val businessCardState by viewModel.businessCardState.collectAsStateWithLifecycle()
        BusinessCardScreen(
            state = businessCardState,
            onBack = { navController.popBackStack() },
            onPickImageUri = viewModel::extractBusinessCardFromUri,
            onUpdateDraft = viewModel::updateBusinessCardDraft,
            onShareVcf = viewModel::shareBusinessCardVcf,
            onNotify = { msg -> Toast.makeText(context, msg, Toast.LENGTH_SHORT).show() }
        )
    }

    composable(Routes.DOCUMENT_CHAT) {
        val context = LocalContext.current
        val allDocumentsRaw by viewModel.allDocumentsRaw.collectAsStateWithLifecycle()
        val documentChatState by viewModel.documentChatState.collectAsStateWithLifecycle()
        val activeDocForForm = documentChatState.documentId?.let { id ->
            allDocumentsRaw.firstOrNull { it.document.id == id }
        }
        DocumentChatScreen(
            state = documentChatState,
            isLocked = documentChatState.isLocked,
            onSendQuestion = viewModel::sendDocumentChatQuestion,
            onClearChat = viewModel::clearDocumentChat,
            onCopiedNotice = { Toast.makeText(context, "Yanıt panoya kopyalandı", Toast.LENGTH_SHORT).show() },
            onRunFormAudit = { viewModel.runDocumentFormMissingFieldAudit(force = true) },
            onDismissFormWarning = viewModel::dismissDocumentFormWarning,
            onOpenFormExtractor = activeDocForForm?.let { doc ->
                {
                    viewModel.openFormExtractForDocument(doc)
                    navController.navigate(Routes.FORM_EXTRACTOR)
                }
            },
            onBack = { navController.popBackStack() }
        )
    }

    composable(Routes.TABLE_EXTRACT) {
        val tableExtractState by viewModel.tableExtractState.collectAsStateWithLifecycle()
        TableExtractScreen(
            state = tableExtractState,
            onBack = { navController.popBackStack() },
            onPickImageUri = viewModel::extractTableFromUri,
            onUpdateTitle = viewModel::updateTableTitle,
            onUpdateHeader = viewModel::updateTableHeader,
            onUpdateCell = viewModel::updateTableCell,
            onAddRow = viewModel::addTableRow,
            onDeleteRow = viewModel::deleteTableRow,
            onShareXlsx = viewModel::shareTableXlsx,
            onSaveXlsxToUri = viewModel::saveTableXlsxToUri,
            onShareCsv = viewModel::shareTableCsv,
            onSaveCsvToUri = viewModel::saveTableCsvToUri,
            onSharePdf = viewModel::shareTablePdf,
            onSavePdfToUri = viewModel::saveTablePdfToUri
        )
    }

    composable(Routes.CONTRACT_ANALYSIS) {
        val context = LocalContext.current
        val contractAnalyzeState by viewModel.contractAnalyzeState.collectAsStateWithLifecycle()
        ContractAnalysisScreen(
            state = contractAnalyzeState,
            onBack = { navController.popBackStack() },
            onPickImageUri = viewModel::analyzeContractFromUri,
            onBuildReportText = viewModel::buildContractReportText,
            onShareReport = viewModel::shareContractReport,
            onNotifyCopied = { Toast.makeText(context, "Panoya kopyalandı", Toast.LENGTH_SHORT).show() },
            onOpenCompare = { navController.navigate(Routes.DOCUMENT_COMPARE) },
            onReviseClause = viewModel::generateContractClauseRevision,
            onGenerateNegotiationReply = viewModel::generateContractNegotiationReply,
            onNegotiationReplyChange = viewModel::updateContractNegotiationReply,
            onShareNegotiationReply = viewModel::shareContractNegotiationReply,
            onCreateAutoReminder = viewModel::createAutoReminderFromContract,
            onExportPdf = viewModel::shareContractAnalysisPdf
        )
    }

    composable(Routes.DOCUMENT_REPLY) {
        val context = LocalContext.current
        val replyDraftState by viewModel.replyDraftState.collectAsStateWithLifecycle()
        DocumentReplyScreen(
            state = replyDraftState,
            onBack = { navController.popBackStack() },
            onPickImageUri = viewModel::pickReplyImageFromUri,
            onPurposeSelect = viewModel::updateReplyPurpose,
            onToneSelect = viewModel::updateReplyTone,
            onUserNotesChange = viewModel::updateReplyNotes,
            onGenerateDraft = viewModel::generateReplyDraft,
            onSubjectChange = viewModel::updateDraftSubject,
            onBodyChange = viewModel::updateDraftBody,
            onBuildShareText = viewModel::buildReplyShareText,
            onShareTxt = viewModel::shareReplyAsTxt,
            onShareDocx = viewModel::shareReplyAsDocx,
            onNotifyCopied = { Toast.makeText(context, "Taslak panoya kopyalandı", Toast.LENGTH_SHORT).show() }
        )
    }

    composable(Routes.HANDWRITING) {
        val context = LocalContext.current
        val handwritingState by viewModel.handwritingState.collectAsStateWithLifecycle()
        HandwritingToTextScreen(
            state = handwritingState,
            onBack = { navController.popBackStack() },
            onPickImageUri = viewModel::transcribeHandwritingFromUri,
            onTitleChange = viewModel::updateHandwritingTitle,
            onTextChange = viewModel::updateHandwritingText,
            onSaveToDocument = viewModel::saveHandwritingToSourceDocument,
            onShareTxt = viewModel::shareHandwritingAsTxt,
            onShareDocx = viewModel::shareHandwritingAsDocx,
            onNotifyCopied = { Toast.makeText(context, "Metin panoya kopyalandı", Toast.LENGTH_SHORT).show() },
            onExtractTasks = viewModel::extractTasksFromHandwriting,
            onToggleTaskDone = viewModel::toggleHandwritingTaskDone,
            onAddTaskToCalendar = viewModel::addHandwritingTaskToCalendar,
            onSetTaskReminder = viewModel::setReminderFromHandwritingTask,
            onExportTasksIcs = viewModel::exportHandwritingTasksIcs,
            onGenerateSummary = viewModel::generateHandwritingSummaryAndChecklist,
            onToggleChecklistDone = viewModel::toggleHandwritingChecklistDone,
            onSaveChecklistToDocument = viewModel::saveHandwritingChecklistToDocument,
            onBuildSummaryText = viewModel::buildHandwritingSummaryText
        )
    }

    composable(Routes.DEADLINE_CALENDAR) {
        val deadlineState by viewModel.deadlineState.collectAsStateWithLifecycle()
        DeadlineCalendarScreen(
            state = deadlineState,
            onBack = { navController.popBackStack() },
            onPickImageUri = viewModel::analyzeDeadlinesFromUri,
            onAddEventToCalendar = viewModel::addDeadlineEventToCalendar,
            onSetInAppReminder = viewModel::setReminderFromDeadline,
            onExportAllIcs = viewModel::exportAllDeadlinesAsIcs
        )
    }

    composable(Routes.DOCUMENT_COMPARE) {
        val compareState by viewModel.compareState.collectAsStateWithLifecycle()
        val allDocumentsRaw by viewModel.allDocumentsRaw.collectAsStateWithLifecycle()
        DocumentCompareScreen(
            state = compareState,
            allDocuments = allDocumentsRaw,
            onBack = { navController.popBackStack() },
            onSelectDocA = viewModel::setCompareDocumentA,
            onSelectDocB = viewModel::setCompareDocumentB,
            onPickGalleryA = viewModel::pickCompareImageA,
            onPickGalleryB = viewModel::pickCompareImageB,
            onSwapDocuments = viewModel::swapCompareDocuments,
            onCompare = viewModel::runDocumentCompare,
            onBuildReportText = viewModel::buildCompareReportText,
            onShareReport = viewModel::shareCompareReport,
            onOpenContractAnalysis = { navController.navigate(Routes.CONTRACT_ANALYSIS) },
            onExportDiffPdf = viewModel::shareCompareDiffPdf
        )
    }

    composable(Routes.STUDY_FLASHCARDS) {
        val studyPackState by viewModel.studyPackState.collectAsStateWithLifecycle()
        val allDocumentsRaw by viewModel.allDocumentsRaw.collectAsStateWithLifecycle()
        val quizHistory by viewModel.quizHistory.collectAsStateWithLifecycle()
        val personalStudyPlan by viewModel.personalStudyPlan.collectAsStateWithLifecycle()
        val isGeneratingStudyPlan by viewModel.isGeneratingStudyPlan.collectAsStateWithLifecycle()

        StudyFlashcardsScreen(
            state = studyPackState,
            onBack = { navController.popBackStack() },
            onPickImageUri = viewModel::generateStudyPackFromUri,
            onRegenerate = viewModel::regenerateStudyPack,
            onGenerateTargeted = viewModel::generateTargetedStudyPack,
            onBuildExportText = viewModel::buildStudyPackExportText,
            onShareAsTxt = viewModel::shareStudyPackAsTxt,
            allDocuments = allDocumentsRaw,
            onGenerateQuizForDocument = viewModel::generateQuizForDocument,
            onGenerateQuizFromText = viewModel::generateQuizFromText,
            quizHistory = quizHistory,
            personalStudyPlan = personalStudyPlan,
            isGeneratingStudyPlan = isGeneratingStudyPlan,
            onSaveQuizAttempt = viewModel::saveQuizAttempt,
            onDeleteQuizHistoryItem = viewModel::deleteQuizHistoryItem,
            onOpenQuizHistoryItem = viewModel::openQuizHistoryAttempt,
            onShareQuizPdf = viewModel::shareQuizPdf,
            onGenerateStudyPlan = viewModel::generatePersonalStudyPlan
        )
    }

    composable(Routes.PLAIN_LANGUAGE) {
        val plainLanguageState by viewModel.plainLanguageState.collectAsStateWithLifecycle()
        PlainLanguageScreen(
            state = plainLanguageState,
            onBack = { navController.popBackStack() },
            onSelectDomain = viewModel::selectPlainLanguageDomain,
            onPickImageUri = viewModel::simplifyUriToPlainTurkish,
            onRerun = viewModel::rerunPlainLanguage,
            onBuildExportText = viewModel::buildPlainLanguageText,
            onShareTxt = viewModel::sharePlainLanguageAsTxt,
            onGenerateExamples = viewModel::generatePlainLanguageExamplesNow,
            onOpenAnomalyAudit = {
                viewModel.openAnomalyAuditFromPlainLanguage()
                navController.navigate(Routes.ANOMALY_AUDIT)
            }
        )
    }

    composable(Routes.AUDIO_READER) {
        val audioReaderState by viewModel.audioReaderState.collectAsStateWithLifecycle()
        AudioReaderScreen(
            state = audioReaderState,
            onBack = { navController.popBackStack() },
            onPickImageUri = viewModel::openAudioReaderForUri,
            onRegenerateSummary = viewModel::regenerateAudioSummary,
            onShareTxt = viewModel::shareAudioReaderText,
            onSharePdf = viewModel::shareAudioReaderPdf,
            onSavePdfToUri = viewModel::saveAudioReaderPdfToUri
        )
    }

    composable(Routes.KEY_ENTITIES) {
        val keyEntitiesState by viewModel.keyEntitiesState.collectAsStateWithLifecycle()
        KeyEntitiesScreen(
            state = keyEntitiesState,
            onBack = { navController.popBackStack() },
            onPickImageUri = viewModel::extractKeyEntitiesForUri,
            onRerun = viewModel::rerunKeyEntitiesExtraction,
            onBuildExportText = viewModel::buildKeyEntitiesText,
            onShareTxt = viewModel::shareKeyEntitiesAsTxt
        )
    }

    composable(Routes.TIMELINE) {
        val allDocumentsRaw by viewModel.allDocumentsRaw.collectAsStateWithLifecycle()
        val allStatuses by viewModel.allStatuses.collectAsStateWithLifecycle()
        TimelineScreen(
            allDocuments = allDocumentsRaw,
            allStatuses = allStatuses,
            onBack = { navController.popBackStack() },
            onOpenDocument = { docId -> navController.navigate(Routes.detail(docId)) }
        )
    }

    composable(Routes.QUICK_MESSAGE) {
        val quickMessageState by viewModel.quickMessageState.collectAsStateWithLifecycle()
        QuickMessageScreen(
            state = quickMessageState,
            onBack = { navController.popBackStack() },
            onSelectGalleryImage = viewModel::openQuickMessageForUri,
            onChannelChange = viewModel::updateQuickMessageChannel,
            onToneChange = viewModel::updateQuickMessageTone,
            onExtraNoteChange = viewModel::updateQuickMessageExtraNote,
            onGenerate = viewModel::generateQuickMessageNow,
            onShare = viewModel::shareQuickMessage
        )
    }

    composable(Routes.MEETING_MINUTES) {
        val meetingMinutesState by viewModel.meetingMinutesState.collectAsStateWithLifecycle()
        val allDocumentsRaw by viewModel.allDocumentsRaw.collectAsStateWithLifecycle()
        val meetingRecords by viewModel.meetingRecords.collectAsStateWithLifecycle()
        MeetingMinutesScreen(
            state = meetingMinutesState,
            onBack = { navController.popBackStack() },
            onSelectGalleryImage = viewModel::openMeetingMinutesForUri,
            onExtraTextChange = viewModel::updateMeetingMinutesExtraText,
            onGenerate = viewModel::generateMeetingMinutesNow,
            onAddActionsToChecklist = viewModel::addMeetingActionsToChecklist,
            onBuildExportText = viewModel::buildMeetingMinutesText,
            onShareTxt = viewModel::shareMeetingMinutesAsTxt,
            onSelectAudioUri = { uri -> viewModel.loadMeetingAudioFromUri(uri, false) },
            onStartRecording = viewModel::startMeetingAudioRecording,
            onStopRecordingAndAnalyze = { viewModel.stopMeetingAudioRecordingAndAnalyze(true) },
            onSharePdf = { viewModel.shareMeetingMinutesPdf() },
            onSavePdfToUri = viewModel::saveMeetingMinutesPdfToUri,
            onAddMeetingItemToCalendar = viewModel::addMeetingItemToCalendar,
            onExportAllToCalendarIcs = viewModel::exportMeetingMinutesToCalendarIcs,
            onToggleActionCompleted = viewModel::toggleMeetingActionCompleted,
            onClearAudio = viewModel::clearMeetingAudioAttachment,
            onClearImage = viewModel::clearMeetingImageAttachment,
            onUpdateResult = viewModel::updateMeetingMinutesResult,
            allDocuments = allDocumentsRaw,
            onLinkDocument = { docId ->
                viewModel.linkMeetingToDocument(meetingMinutesState.activeRecordId, docId)
            },
            onOpenLinkedDocument = { docId -> navController.navigate(Routes.detail(docId)) },
            onCreateReminder = meetingMinutesState.result?.let { currentResult ->
                {
                    val matchingRecord = meetingMinutesState.activeRecordId?.let { id ->
                        meetingRecords.firstOrNull { it.id == id }
                    } ?: SavedMeetingRecord(
                        id = meetingMinutesState.activeRecordId.orEmpty(),
                        title = currentResult.title.ifBlank { meetingMinutesState.documentTitle },
                        audioFilePath = meetingMinutesState.audioFilePath,
                        audioDisplayName = meetingMinutesState.audioDisplayName,
                        result = currentResult,
                        completedActionIndices = meetingMinutesState.completedActionIndices,
                        linkedDocumentId = meetingMinutesState.linkedDocumentId
                    )
                    viewModel.createReminderFromMeetingRecord(matchingRecord)
                }
            }
        )
    }

    composable(Routes.WARRANTY_GUIDE) {
        val warrantyGuideState by viewModel.warrantyGuideState.collectAsStateWithLifecycle()
        WarrantyGuideScreen(
            state = warrantyGuideState,
            onBack = { navController.popBackStack() },
            onSelectGalleryImage = viewModel::openWarrantyGuideForUri,
            onAnalyze = viewModel::runWarrantyGuideAnalysis,
            onBuildExportText = viewModel::buildWarrantyGuideText,
            onShareTxt = viewModel::shareWarrantyGuideAsTxt,
            onCreateAutoReminder = viewModel::createAutoReminderFromWarranty
        )
    }

    composable(Routes.SMART_REDACTION) {
        val smartRedactionState by viewModel.smartRedactionState.collectAsStateWithLifecycle()
        SmartRedactionScreen(
            state = smartRedactionState,
            onBack = { navController.popBackStack() },
            onSelectGalleryImage = viewModel::openSmartRedactionForUri,
            onScanSensitiveInfo = viewModel::scanSmartRedactionNow,
            onToggleItem = viewModel::toggleSmartRedactionItem,
            onDeleteItem = viewModel::deleteSmartRedactionItem,
            onToggleSelectAll = viewModel::toggleSmartRedactionSelectAll,
            onStyleChange = viewModel::updateSmartRedactionStyle,
            onDrawModeChange = viewModel::setSmartRedactionDrawMode,
            onAddManualBox = viewModel::addManualRedactionBox,
            onUndo = viewModel::undoSmartRedaction,
            onRedo = viewModel::redoSmartRedaction,
            onClearManualBoxes = viewModel::clearManualRedactionBoxes,
            onSaveAsNewDocument = {
                viewModel.saveSmartRedactedAsNewDocument { newDocId ->
                    navController.navigate(Routes.detail(newDocId))
                }
            },
            onSaveToGallery = viewModel::saveSmartRedactedToGallery,
            onSharePng = viewModel::shareSmartRedactedPng,
            onSharePdf = viewModel::shareSmartRedactedPdf,
            onSavePdfToUri = viewModel::saveSmartRedactedPdfToUri
        )
    }

    composable(Routes.PRESENTATION_DECK) {
        val presentationState by viewModel.presentationState.collectAsStateWithLifecycle()
        PresentationScreen(
            state = presentationState,
            onBack = { navController.popBackStack() },
            onSelectGalleryImage = viewModel::openPresentationForUri,
            onExtraTextChange = viewModel::updatePresentationExtraText,
            onSlideCountChange = viewModel::updatePresentationSlideCount,
            onIncludeNotesInPdfChange = viewModel::updatePresentationIncludeNotesInPdf,
            onGenerate = viewModel::generatePresentationNow,
            onBuildExportText = viewModel::buildPresentationNotesText,
            onShareTxt = viewModel::sharePresentationNotesAsTxt,
            onExportSlidesPdf = viewModel::exportPresentationSlidesPdfAndShare,
            onSaveSlidesPdfToUri = viewModel::savePresentationSlidesPdfToUri
        )
    }

    composable(Routes.MULTI_DOC_BRIEFING) {
        val allDocumentsRaw by viewModel.allDocumentsRaw.collectAsStateWithLifecycle()
        val multiDocBriefingState by viewModel.multiDocBriefingState.collectAsStateWithLifecycle()
        MultiDocBriefingScreen(
            allDocuments = allDocumentsRaw,
            state = multiDocBriefingState,
            onBack = { navController.popBackStack() },
            onToggleDocument = viewModel::toggleBriefingDocSelection,
            onClearSelection = viewModel::clearBriefingSelection,
            onFocusNoteChange = viewModel::updateBriefingFocusNote,
            onGenerate = viewModel::generateMultiDocBriefingNow,
            onBuildExportText = viewModel::buildMultiDocBriefingText,
            onShareTxt = viewModel::shareMultiDocBriefingAsTxt,
            onOpenArchiveAssistant = {
                viewModel.openArchiveAssistant()
                navController.navigate(Routes.ARCHIVE_ASSISTANT)
            },
            onShareSecureArchivePdf = viewModel::shareBatchSecureArchivePdf,
            onSaveSecureArchivePdfToUri = viewModel::saveBatchSecureArchivePdfToUri
        )
    }

    composable(Routes.FORM_EXTRACTOR) {
        val formExtractState by viewModel.formExtractState.collectAsStateWithLifecycle()
        FormExtractorScreen(
            state = formExtractState,
            onBack = { navController.popBackStack() },
            onSelectGalleryImage = viewModel::openFormExtractForUri,
            onTemplateChange = viewModel::updateFormTemplateType,
            onExtraTextChange = viewModel::updateFormExtraText,
            onAnalyze = viewModel::extractFormFieldsNow,
            onBuildExportText = viewModel::buildFormExportText,
            onShareCsv = viewModel::shareFormFieldsAsCsv,
            onSaveToDocumentNotes = viewModel::saveExtractedFormToDocumentNotes,
            onValidateFields = viewModel::validateExtractedFormFields
        )
    }

    composable(Routes.BILINGUAL_TRANSLATE) {
        val bilingualTranslateState by viewModel.bilingualTranslateState.collectAsStateWithLifecycle()
        BilingualTranslateScreen(
            state = bilingualTranslateState,
            onBack = { navController.popBackStack() },
            onSelectGalleryImage = viewModel::openBilingualForUri,
            onTargetLanguageChange = viewModel::updateBilingualTargetLanguage,
            onExtraTextChange = viewModel::updateBilingualExtraText,
            onGenerate = viewModel::generateBilingualNow,
            onToggleFavoriteSection = viewModel::toggleBilingualFavoriteSection,
            onGenerateGlossary = viewModel::generateBilingualStudyGlossary,
            onSharePdf = viewModel::shareBilingualPdf,
            onSavePdfToUri = viewModel::saveBilingualPdfToUri,
            onBuildExportText = viewModel::buildBilingualExportText,
            onShareTxt = viewModel::shareBilingualAsTxt,
            onSaveToDocumentNotes = viewModel::saveBilingualToDocumentNotes
        )
    }

    composable(Routes.ANOMALY_AUDIT) {
        val context = LocalContext.current
        val anomalyAuditState by viewModel.anomalyAuditState.collectAsStateWithLifecycle()
        AnomalyAuditScreen(
            state = anomalyAuditState,
            onBack = { navController.popBackStack() },
            onSelectGalleryImage = viewModel::openAnomalyAuditForUri,
            onExtraTextChange = viewModel::updateAnomalyExtraText,
            onRunScan = viewModel::runAnomalyScanNow,
            onBuildReportText = viewModel::buildAnomalyReportText,
            onShareReportTxt = viewModel::shareAnomalyReportTxt,
            onSaveFindingsToChecklist = viewModel::saveAnomalyFindingsToChecklist,
            onNotifyCopied = { Toast.makeText(context, "Anomali raporu kopyalandı", Toast.LENGTH_SHORT).show() },
            onToggleReviewed = viewModel::toggleAnomalyFindingReviewed,
            onGenerateDisputeLetter = viewModel::generateAnomalyDisputeLetterNow,
            onDisputeLetterChange = viewModel::updateAnomalyDisputeLetter,
            onSharePdf = viewModel::shareAnomalyAuditPdf,
            onSavePdfToUri = viewModel::saveAnomalyAuditPdfToUri,
            onNotifyDisputeCopied = { Toast.makeText(context, "İtiraz metni kopyalandı", Toast.LENGTH_SHORT).show() }
        )
    }

    composable(Routes.ARCHIVE_ASSISTANT) {
        val context = LocalContext.current
        val archiveAssistantState by viewModel.archiveAssistantState.collectAsStateWithLifecycle()
        val folders by viewModel.folders.collectAsStateWithLifecycle()
        ArchiveAssistantScreen(
            state = archiveAssistantState,
            folders = folders,
            onSelectCategory = viewModel::setArchiveAssistantCategory,
            onSelectFolder = viewModel::setArchiveAssistantFolder,
            onAskQuestion = viewModel::askArchiveAssistant,
            onClearChat = viewModel::clearArchiveAssistantChat,
            onOpenDocument = { docId -> navController.navigate(Routes.detail(docId)) },
            onCopiedNotice = { Toast.makeText(context, "Yanıt kopyalandı", Toast.LENGTH_SHORT).show() },
            onOpenMultiDocBriefing = {
                viewModel.clearMultiDocBriefingState()
                navController.navigate(Routes.MULTI_DOC_BRIEFING)
            },
            onRefreshFormWarnings = viewModel::refreshArchiveFormMissingWarnings,
            onDismissFormWarnings = viewModel::dismissArchiveFormWarnings,
            onBack = { navController.popBackStack() }
        )
    }

    composable(Routes.DAILY_CONTROL_CENTER) {
        val allDocumentsRaw by viewModel.allDocumentsRaw.collectAsStateWithLifecycle()
        val reminderDocuments by viewModel.reminderDocuments.collectAsStateWithLifecycle()
        val meetingRecords by viewModel.meetingRecords.collectAsStateWithLifecycle()
        val allChecklists by viewModel.allChecklists.collectAsStateWithLifecycle()
        val controlPriorityText by viewModel.controlPriorityText.collectAsStateWithLifecycle()
        val isGeneratingControlPriority by viewModel.isGeneratingControlPriority.collectAsStateWithLifecycle()

        DailyControlCenterScreen(
            allDocuments = allDocumentsRaw,
            reminderDocuments = reminderDocuments,
            meetingRecords = meetingRecords,
            allChecklists = allChecklists,
            onBack = { navController.popBackStack() },
            onOpenDocument = { docId -> navController.navigate(Routes.detail(docId)) },
            onOpenMeetingRecord = { rec ->
                viewModel.openSavedMeetingRecord(rec)
                navController.navigate(Routes.MEETING_MINUTES)
            },
            onToggleMeetingTask = viewModel::toggleMeetingRecordActionCompleted,
            onToggleDocChecklistItem = viewModel::toggleChecklistItem,
            onExportOpenTasksPdf = viewModel::shareAllOpenMeetingTasksPdf,
            onOpenQuizStudio = {
                viewModel.clearStudyPackState()
                navController.navigate(Routes.STUDY_FLASHCARDS)
            },
            onOpenReminders = { navController.navigate(Routes.REMINDERS) },
            onOpenMeetingsTab = {
                navController.popBackStack()
                onSwitchTab(MainTab.MEETINGS)
            },
            priorityText = controlPriorityText,
            isGeneratingPriority = isGeneratingControlPriority,
            onPrioritizeTasks = viewModel::prioritizeControlCenterTasks,
            onExportWeeklyPdf = viewModel::shareWeeklyControlSummaryPdf
        )
    }

    composable(Routes.ARCHIVE_STATS) {
        val allDocumentsRaw by viewModel.allDocumentsRaw.collectAsStateWithLifecycle()
        val folders by viewModel.folders.collectAsStateWithLifecycle()
        val folderDocCounts = remember(allDocumentsRaw) {
            allDocumentsRaw.groupingBy { it.document.folderId }.eachCount()
        }
        val archiveInsightText by viewModel.archiveInsightText.collectAsStateWithLifecycle()
        val isGeneratingArchiveInsight by viewModel.isGeneratingArchiveInsight.collectAsStateWithLifecycle()

        ArchiveStatsScreen(
            allDocuments = allDocumentsRaw,
            folders = folders,
            folderDocCounts = folderDocCounts.entries
                .mapNotNull { (k, v) -> k?.let { id -> id to v } }
                .toMap(),
            aiInsight = archiveInsightText,
            isGeneratingInsight = isGeneratingArchiveInsight,
            onGenerateInsight = viewModel::generateMonthlyArchiveInsight,
            onExportPdf = viewModel::shareArchiveStatsPdf,
            onDeleteEmptyFolders = viewModel::deleteEmptyFolders,
            onBack = { navController.popBackStack() }
        )
    }

    composable(Routes.INVENTORY) {
        val inventoryItems by viewModel.inventoryItems.collectAsStateWithLifecycle()
        val allDocumentsRaw by viewModel.allDocumentsRaw.collectAsStateWithLifecycle()
        val isAiExtractingInventory by viewModel.isAiExtractingInventory.collectAsStateWithLifecycle()

        InventoryScreen(
            items = inventoryItems,
            allDocuments = allDocumentsRaw,
            isAiExtracting = isAiExtractingInventory,
            onAddOrUpdate = viewModel::addOrUpdateInventoryItem,
            onDelete = viewModel::deleteInventoryItem,
            onExtractFromDocument = viewModel::extractInventoryFromDocument,
            onExportPdf = viewModel::shareInventoryPdf,
            onExportCsv = viewModel::shareInventoryCsv,
            onOpenLinkedDocument = { docId -> navController.navigate(Routes.detail(docId)) },
            onBack = { navController.popBackStack() }
        )
    }

    composable(Routes.CONTACTS_DIRECTORY) {
        val savedContacts by viewModel.savedContacts.collectAsStateWithLifecycle()
        val contactFollowUpDraft by viewModel.contactFollowUpDraft.collectAsStateWithLifecycle()
        val isDraftingFollowUp by viewModel.isDraftingFollowUp.collectAsStateWithLifecycle()

        ContactsDirectoryScreen(
            contacts = savedContacts,
            followUpDraft = contactFollowUpDraft,
            isDraftingFollowUp = isDraftingFollowUp,
            onAddContact = viewModel::addContactRecord,
            onDeleteContact = viewModel::deleteContactRecord,
            onDraftFollowUp = viewModel::draftContactFollowUp,
            onClearFollowUpDraft = viewModel::clearContactFollowUpDraft,
            onExportPdf = viewModel::shareContactsPdf,
            onExportCsv = viewModel::shareContactsCsv,
            onBack = { navController.popBackStack() }
        )
    }

    composable(Routes.TEMPLATE_LIBRARY) {
        val allDocumentsRaw by viewModel.allDocumentsRaw.collectAsStateWithLifecycle()
        val templateFilledBody by viewModel.templateFilledBody.collectAsStateWithLifecycle()
        val isFillingTemplate by viewModel.isFillingTemplate.collectAsStateWithLifecycle()

        TemplateLibraryScreen(
            allDocuments = allDocumentsRaw,
            filledBodyFromAi = templateFilledBody,
            isFillingTemplate = isFillingTemplate,
            onFillWithDocument = viewModel::fillTemplateWithDoc,
            onClearFilledBody = viewModel::clearTemplateFilledBody,
            onExportPdf = viewModel::shareOfficialLetterPdf,
            onBack = { navController.popBackStack() }
        )
    }
}

@Composable
private fun BelgeTaraBottomBar(
    selectedTab: MainTab,
    onSelectTab: (MainTab) -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 8.dp,
        tonalElevation = 2.dp
    ) {
        Column(modifier = Modifier.navigationBarsPadding()) {
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(68.dp)
                    .padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceAround
            ) {
                BottomTabItem(
                    tab = MainTab.HOME,
                    selected = selectedTab == MainTab.HOME,
                    onClick = { onSelectTab(MainTab.HOME) },
                    modifier = Modifier.weight(1f).testTag("nav_tab_home")
                )
                BottomTabItem(
                    tab = MainTab.FILES,
                    selected = selectedTab == MainTab.FILES,
                    onClick = { onSelectTab(MainTab.FILES) },
                    modifier = Modifier.weight(1f).testTag("nav_tab_files")
                )
                BottomTabItem(
                    tab = MainTab.MEETINGS,
                    selected = selectedTab == MainTab.MEETINGS,
                    onClick = { onSelectTab(MainTab.MEETINGS) },
                    modifier = Modifier.weight(1f).testTag("nav_tab_meetings")
                )
                BottomTabItem(
                    tab = MainTab.TOOLS,
                    selected = selectedTab == MainTab.TOOLS,
                    onClick = { onSelectTab(MainTab.TOOLS) },
                    modifier = Modifier.weight(1f).testTag("nav_tab_tools")
                )
                BottomTabItem(
                    tab = MainTab.SETTINGS,
                    selected = selectedTab == MainTab.SETTINGS,
                    onClick = { onSelectTab(MainTab.SETTINGS) },
                    modifier = Modifier.weight(1f).testTag("nav_tab_settings")
                )
            }
        }
    }
}

@Composable
private fun BottomTabItem(
    tab: MainTab,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = modifier
            .height(56.dp)
            .clip(CircleShape)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick
            )
    ) {
        Icon(
            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
            contentDescription = tab.label,
            tint = color,
            modifier = Modifier.size(24.dp)
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = tab.label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = color,
            maxLines = 1
        )
    }
}
