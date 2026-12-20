package com.example

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.fragment.app.FragmentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.isSystemInDarkTheme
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.rounded.DocumentScanner
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.core.configureAppCheck
import com.example.reminders.ReminderScheduler
import com.example.scanner.CaptureMode
import com.example.scanner.DocumentCategory
import com.example.scanner.DocumentWorkflowStatus
import com.example.scanner.PdfPageLayoutMode
import com.example.scanner.ThemeMode
import com.example.security.BiometricHelper
import com.example.ui.screens.AnnotatePageScreen
import com.example.ui.screens.AudioReaderScreen
import com.example.ui.screens.BackupSyncScreen
import com.example.ui.screens.BatchQrSheetScreen
import com.example.ui.screens.BilingualTranslateScreen
import com.example.ui.screens.BusinessCardScreen
import com.example.ui.screens.CameraScannerScreen
import com.example.ui.screens.ContractAnalysisScreen
import com.example.ui.screens.CropScreen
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
import com.example.ui.screens.KeyEntitiesScreen
import com.example.ui.screens.MeetingMinutesScreen
import com.example.ui.screens.MultiDocBriefingScreen
import com.example.ui.screens.OcrResultScreen
import com.example.ui.screens.PdfCompressorScreen
import com.example.ui.screens.PdfHighResImageScreen
import com.example.ui.screens.PdfImageExtractScreen
import com.example.ui.screens.PdfPageNormalizerScreen
import com.example.ui.screens.PdfPageOrganizerScreen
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
import com.example.ui.screens.WarrantyGuideScreen
import com.example.ui.screens.TimelineScreen
import com.example.ui.screens.ToolsScreen
import com.example.ui.screens.TrashScreen
import com.example.ui.screens.VaultScreen
import com.example.ui.screens.ZipExportScreen
import com.example.ui.theme.BelgeTaraTheme
import com.example.viewmodel.ReceiptAnalyzeUiState
import com.example.viewmodel.ScannerViewModel
import com.example.widget.DocScannerWidgetProvider
import kotlinx.coroutines.flow.collectLatest

private object ShortcutActions {
    const val QUICK_SCAN = "com.aistudio.belgetara.kmtzqr.ACTION_QUICK_SCAN"
    const val ID_SCAN = "com.aistudio.belgetara.kmtzqr.ACTION_ID_SCAN"
    const val OCR_SCAN = "com.aistudio.belgetara.kmtzqr.ACTION_OCR_SCAN"
    const val OPEN_VAULT = "com.aistudio.belgetara.kmtzqr.ACTION_OPEN_VAULT"
}

private object Routes {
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

    fun detail(docId: Long) = "detail/$docId"
    fun splitPages(docId: Long) = "split_pages/$docId"
}

private enum class MainTab(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    HOME("Ana Sayfa", Icons.Rounded.Home, Icons.Outlined.Home),
    FILES("Dosyalar", Icons.Rounded.Folder, Icons.Outlined.Folder),
    TOOLS("Araçlar", Icons.Rounded.GridView, Icons.Outlined.GridView),
    SETTINGS("Ben", Icons.Rounded.Person, Icons.Outlined.Person)
}

class MainActivity : FragmentActivity() {
    private val pendingShortcutAction = mutableStateOf<String?>(null)
    private val pendingReminderDocId = mutableStateOf<Long?>(null)

    private fun captureShortcutIntent(intent: Intent?) {
        val action = intent?.action ?: return
        if (action == ReminderScheduler.ACTION_OPEN_REMINDER_DOC) {
            val docId = intent.getLongExtra(ReminderScheduler.EXTRA_DOC_ID, -1L)
            if (docId > 0L) {
                pendingReminderDocId.value = docId
            }
            return
        }
        if (action == DocScannerWidgetProvider.ACTION_OPEN_WIDGET_DOC) {
            val docId = intent.getLongExtra(DocScannerWidgetProvider.EXTRA_DOC_ID, -1L)
            if (docId > 0L) {
                pendingReminderDocId.value = docId
            }
            return
        }
        if (action in listOf(
                ShortcutActions.QUICK_SCAN,
                ShortcutActions.ID_SCAN,
                ShortcutActions.OCR_SCAN,
                ShortcutActions.OPEN_VAULT
            )
        ) {
            pendingShortcutAction.value = action
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        captureShortcutIntent(intent)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Configure Firebase App Check with launch intent before UI, ViewModels, or Firebase calls
        configureAppCheck(this, intent)
        captureShortcutIntent(intent)

        enableEdgeToEdge()

        setContent {
            val viewModel: ScannerViewModel = viewModel()
            val settings by viewModel.settings.collectAsStateWithLifecycle()
            val context = LocalContext.current

            LaunchedEffect(Unit) {
                viewModel.toastMessage.collectLatest { msg ->
                    Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                }
            }

            val darkTheme = when (settings.themeMode) {
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
            }

            BelgeTaraTheme(darkTheme = darkTheme) {
                val navController = rememberNavController()
                val documents by viewModel.documents.collectAsStateWithLifecycle()
                val allDocumentsRaw by viewModel.allDocumentsRaw.collectAsStateWithLifecycle()
                val folders by viewModel.folders.collectAsStateWithLifecycle()
                val signatures by viewModel.signatures.collectAsStateWithLifecycle()
                val selectedFolderId by viewModel.selectedFolderId.collectAsStateWithLifecycle()
                val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
                val selectedCategory by viewModel.selectedCategory.collectAsStateWithLifecycle()
                val sortOrder by viewModel.sortOrder.collectAsStateWithLifecycle()
                val captureMode by viewModel.captureMode.collectAsStateWithLifecycle()
                val idFrontCaptured by viewModel.idFrontCaptured.collectAsStateWithLifecycle()
                val pendingPages by viewModel.pendingPages.collectAsStateWithLifecycle()
                val activePendingIndex by viewModel.activePendingIndex.collectAsStateWithLifecycle()
                val trashedDocuments by viewModel.trashedDocuments.collectAsStateWithLifecycle()
                val lockedDocuments by viewModel.lockedDocuments.collectAsStateWithLifecycle()
                val isAppUnlocked by viewModel.isAppUnlocked.collectAsStateWithLifecycle()
                val isVaultUnlocked by viewModel.isVaultUnlocked.collectAsStateWithLifecycle()
                val backupState by viewModel.backupState.collectAsStateWithLifecycle()
                val pdfImportState by viewModel.pdfImportState.collectAsStateWithLifecycle()
                val signaturePlacementState by viewModel.signaturePlacementState.collectAsStateWithLifecycle()
                val annotatePageState by viewModel.annotatePageState.collectAsStateWithLifecycle()
                val cropState by viewModel.cropState.collectAsStateWithLifecycle()
                val enhanceState by viewModel.enhanceState.collectAsStateWithLifecycle()
                val summaryState by viewModel.summaryState.collectAsStateWithLifecycle()
                val receiptState by viewModel.receiptState.collectAsStateWithLifecycle()
                val dateFilter by viewModel.dateFilter.collectAsStateWithLifecycle()
                val favoritesOnly by viewModel.favoritesOnly.collectAsStateWithLifecycle()
                val selectedTag by viewModel.selectedTag.collectAsStateWithLifecycle()
                val availableTags by viewModel.availableTags.collectAsStateWithLifecycle()
                val ocrState by viewModel.ocrState.collectAsStateWithLifecycle()
                val qrState by viewModel.qrState.collectAsStateWithLifecycle()
                val storageStats by viewModel.storageStats.collectAsStateWithLifecycle()
                val reminderDocuments by viewModel.reminderDocuments.collectAsStateWithLifecycle()
                val businessCardState by viewModel.businessCardState.collectAsStateWithLifecycle()
                val tableExtractState by viewModel.tableExtractState.collectAsStateWithLifecycle()
                val contractAnalyzeState by viewModel.contractAnalyzeState.collectAsStateWithLifecycle()
                val searchablePdfState by viewModel.searchablePdfState.collectAsStateWithLifecycle()
                val batchReceiptState by viewModel.batchReceiptState.collectAsStateWithLifecycle()
                val replyDraftState by viewModel.replyDraftState.collectAsStateWithLifecycle()
                val handwritingState by viewModel.handwritingState.collectAsStateWithLifecycle()
                val pdfSecurityState by viewModel.pdfSecurityState.collectAsStateWithLifecycle()
                val deadlineState by viewModel.deadlineState.collectAsStateWithLifecycle()
                val pdfImageExtractState by viewModel.pdfImageExtractState.collectAsStateWithLifecycle()
                val compareState by viewModel.compareState.collectAsStateWithLifecycle()
                val studyPackState by viewModel.studyPackState.collectAsStateWithLifecycle()
                val pdfOrganizerState by viewModel.pdfOrganizerState.collectAsStateWithLifecycle()
                val plainLanguageState by viewModel.plainLanguageState.collectAsStateWithLifecycle()
                val audioReaderState by viewModel.audioReaderState.collectAsStateWithLifecycle()
                val pdfCompressorState by viewModel.pdfCompressorState.collectAsStateWithLifecycle()
                val keyEntitiesState by viewModel.keyEntitiesState.collectAsStateWithLifecycle()
                val zipExportState by viewModel.zipExportState.collectAsStateWithLifecycle()
                val quickMessageState by viewModel.quickMessageState.collectAsStateWithLifecycle()
                val externalPdfMergeState by viewModel.externalPdfMergeState.collectAsStateWithLifecycle()
                val meetingMinutesState by viewModel.meetingMinutesState.collectAsStateWithLifecycle()
                val externalPdfSplitState by viewModel.externalPdfSplitState.collectAsStateWithLifecycle()
                val warrantyGuideState by viewModel.warrantyGuideState.collectAsStateWithLifecycle()
                val qrLabelState by viewModel.qrLabelState.collectAsStateWithLifecycle()
                val smartRedactionState by viewModel.smartRedactionState.collectAsStateWithLifecycle()
                val pdfHighResState by viewModel.pdfHighResState.collectAsStateWithLifecycle()
                val presentationState by viewModel.presentationState.collectAsStateWithLifecycle()
                val batchQrSheetState by viewModel.batchQrSheetState.collectAsStateWithLifecycle()
                val multiDocBriefingState by viewModel.multiDocBriefingState.collectAsStateWithLifecycle()
                val portfolioPdfState by viewModel.portfolioPdfState.collectAsStateWithLifecycle()
                val qualityAuditState by viewModel.qualityAuditState.collectAsStateWithLifecycle()
                val workflowPresets by viewModel.workflowPresets.collectAsStateWithLifecycle()
                val formExtractState by viewModel.formExtractState.collectAsStateWithLifecycle()
                val pdfWatermarkState by viewModel.pdfWatermarkState.collectAsStateWithLifecycle()
                val bilingualTranslateState by viewModel.bilingualTranslateState.collectAsStateWithLifecycle()
                val pdfNormalizerState by viewModel.pdfNormalizerState.collectAsStateWithLifecycle()
                val folderDocCounts = remember(allDocumentsRaw) {
                    allDocumentsRaw.groupingBy { it.document.folderId }.eachCount()
                }
                val pinnedToolIds by viewModel.pinnedToolIds.collectAsStateWithLifecycle()
                val recentToolIds by viewModel.recentToolIds.collectAsStateWithLifecycle()
                val recentDocIds by viewModel.recentDocIds.collectAsStateWithLifecycle()
                val allChecklists by viewModel.allChecklists.collectAsStateWithLifecycle()
                val allStatuses by viewModel.allStatuses.collectAsStateWithLifecycle()
                val isExtractingChecklist by viewModel.isExtractingChecklist.collectAsStateWithLifecycle()
                val batchFilterState by viewModel.batchFilterState.collectAsStateWithLifecycle()
                val documentChatState by viewModel.documentChatState.collectAsStateWithLifecycle()
                val searchOcrOnly by viewModel.searchOcrOnly.collectAsStateWithLifecycle()
                val ocrIndexState by viewModel.ocrIndexState.collectAsStateWithLifecycle()
                val missingOcrCount = remember(allDocumentsRaw) {
                    allDocumentsRaw.count { it.document.extractedText.isBlank() && it.sortedPages.isNotEmpty() }
                }
                val shortcutAction by pendingShortcutAction
                val reminderDocIdToOpen by pendingReminderDocId

                val biometricHardwareReady = remember { BiometricHelper.canAuthenticate(this@MainActivity) }
                val biometricUnlockActive = biometricHardwareReady && settings.biometricUnlockEnabled && settings.hasPinSet

                val lifecycleOwner = LocalLifecycleOwner.current
                DisposableEffect(lifecycleOwner) {
                    val observer = LifecycleEventObserver { _, event ->
                        if (event == Lifecycle.Event.ON_STOP) {
                            viewModel.lockAppOnBackground()
                        }
                    }
                    lifecycleOwner.lifecycle.addObserver(observer)
                    onDispose {
                        lifecycleOwner.lifecycle.removeObserver(observer)
                    }
                }

                val openVault: () -> Unit = {
                    when {
                        !settings.hasPinSet -> navController.navigate(Routes.PIN_SETUP)
                        isVaultUnlocked -> navController.navigate(Routes.VAULT)
                        else -> navController.navigate(Routes.PIN_VAULT)
                    }
                }

                val isLockedOutByAppLock = settings.appLockEnabled && settings.hasPinSet && !isAppUnlocked

                LaunchedEffect(shortcutAction, isLockedOutByAppLock) {
                    val action = shortcutAction ?: return@LaunchedEffect
                    if (!isLockedOutByAppLock) {
                        when (action) {
                            ShortcutActions.QUICK_SCAN -> {
                                viewModel.startNewScanSession(CaptureMode.SINGLE)
                                navController.navigate(Routes.CAMERA)
                            }
                            ShortcutActions.ID_SCAN -> {
                                viewModel.startNewScanSession(CaptureMode.ID)
                                navController.navigate(Routes.CAMERA)
                            }
                            ShortcutActions.OCR_SCAN -> {
                                viewModel.startNewScanSession(CaptureMode.OCR)
                                navController.navigate(Routes.CAMERA)
                            }
                            ShortcutActions.OPEN_VAULT -> openVault()
                        }
                        pendingShortcutAction.value = null
                    }
                }

                LaunchedEffect(reminderDocIdToOpen, isLockedOutByAppLock) {
                    val targetId = reminderDocIdToOpen ?: return@LaunchedEffect
                    if (!isLockedOutByAppLock) {
                        navController.navigate(Routes.detail(targetId))
                        pendingReminderDocId.value = null
                    }
                }

                var currentTab by rememberSaveable { mutableStateOf(MainTab.HOME) }
                var openPdfSheetForDocId by remember { mutableStateOf<Long?>(null) }
                var openPdfLayoutOverride by remember { mutableStateOf<PdfPageLayoutMode?>(null) }

                if (isLockedOutByAppLock) {
                    PinLockScreen(
                        mode = PinMode.UNLOCK_APP,
                        lockoutUntilMs = settings.pinLockoutUntilMs,
                        biometricAvailable = biometricUnlockActive,
                        onRequestBiometric = {
                            BiometricHelper.authenticate(
                                activity = this@MainActivity,
                                title = "docscanner Kilidini Aç",
                                subtitle = "Parmak izi veya yüz tanıma ile devam edin",
                                onSuccess = viewModel::unlockAppByBiometric,
                                onError = { msg -> Toast.makeText(context, msg, Toast.LENGTH_SHORT).show() }
                            )
                        },
                        onSubmitPin = viewModel::verifyPinAndUnlockApp
                    )
                } else {
                    NavHost(
                        navController = navController,
                        startDestination = Routes.MAIN
                    ) {
                    composable(Routes.MAIN) {
                        Scaffold(
                            containerColor = MaterialTheme.colorScheme.background,
                            contentWindowInsets = WindowInsets.safeDrawing,
                            bottomBar = {
                                BelgeTaraBottomBar(
                                    selectedTab = currentTab,
                                    onSelectTab = { currentTab = it },
                                    onCenterScanClick = {
                                        viewModel.startNewScanSession(CaptureMode.SINGLE)
                                        navController.navigate(Routes.CAMERA)
                                    }
                                )
                            }
                        ) { innerPadding ->
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(top = innerPadding.calculateTopPadding())
                            ) {
                                when (currentTab) {
                                    MainTab.HOME -> HomeScreen(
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
                                        onOpenToolsTab = { currentTab = MainTab.TOOLS },
                                        onOpenSignatures = { navController.navigate(Routes.SIGNATURES) },
                                        onOpenDocument = { docId ->
                                            navController.navigate(Routes.detail(docId))
                                        },
                                        onToggleFavorite = { doc ->
                                            viewModel.toggleFavorite(doc.document.id, doc.document.isFavorite)
                                        },
                                        onTogglePin = { doc ->
                                            viewModel.togglePin(doc.document.id, doc.document.isPinned)
                                        },
                                        onSharePdf = { doc -> viewModel.exportAndSharePdf(doc) },
                                        onDeleteDocument = { doc -> viewModel.deleteDocument(doc) },
                                        onOpenSettings = { currentTab = MainTab.SETTINGS },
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
                                        allDocuments = allDocumentsRaw,
                                        allChecklists = allChecklists,
                                        allStatuses = allStatuses,
                                        reminderDocuments = reminderDocuments,
                                        onToggleChecklistItem = viewModel::toggleChecklistItem,
                                        onOpenReminders = { navController.navigate(Routes.REMINDERS) },
                                        onOpenFilesTab = { currentTab = MainTab.FILES },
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
                                        onRestoreDefaultWorkflows = viewModel::restoreDefaultWorkflowPresets
                                    )

                                    MainTab.FILES -> FilesScreen(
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
                                        onOpenDocument = { docId ->
                                            navController.navigate(Routes.detail(docId))
                                        },
                                        onTogglePin = { doc ->
                                            viewModel.togglePin(doc.document.id, doc.document.isPinned)
                                        },
                                        onSharePdf = { doc -> viewModel.exportAndSharePdf(doc) },
                                        onMergeDocuments = { docs ->
                                            viewModel.mergeDocumentsAndSharePdf(docs)
                                        },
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
                                        onToggleAutoMoveByCategory = viewModel::setAutoMoveByCategoryEnabled,
                                        onSetCategoryFolderRule = viewModel::setCategoryFolderRule,
                                        onApplyCategoryFolderRulesNow = viewModel::applyCategoryFolderRulesNow,
                                        onOpenTimeline = { navController.navigate(Routes.TIMELINE) },
                                        allStatuses = allStatuses,
                                        onBatchUpdateStatus = viewModel::batchUpdateWorkflowStatus,
                                        folderDocCounts = folderDocCounts,
                                        totalDocsAllFoldersCount = allDocumentsRaw.size
                                    )

                                    MainTab.TOOLS -> ToolsScreen(
                                        allDocuments = allDocumentsRaw,
                                        qrState = qrState,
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
                                        onImportOcrImage = { uri ->
                                            viewModel.handleGalleryOcrImport(uri) {
                                                navController.navigate(Routes.OCR)
                                            }
                                        },
                                        onScanQrGallery = viewModel::scanQrFromGalleryUri,
                                        onClearQrState = viewModel::clearQrState,
                                        onOpenSignatures = { navController.navigate(Routes.SIGNATURES) },
                                        onMergeDocuments = { docs, title ->
                                            viewModel.mergeDocumentsAndSharePdf(docs, title)
                                        },
                                        onOpenDocumentForWatermark = { docId ->
                                            navController.navigate(Routes.detail(docId))
                                        },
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
                                            viewModel.importPdfFromUri(uri) { docId ->
                                                navController.navigate(Routes.detail(docId))
                                            }
                                        },
                                        onOpenIdCardA4 = { navController.navigate(Routes.ID_A4) },
                                        onOpenSplitDocument = { docId -> navController.navigate(Routes.splitPages(docId)) },
                                        onOpenReceiptReport = { navController.navigate(Routes.RECEIPT_REPORT) },
                                        onOpenBusinessCard = {
                                            viewModel.clearBusinessCardState()
                                            navController.navigate(Routes.BUSINESS_CARD)
                                        },
                                        onOpenReminders = { navController.navigate(Routes.REMINDERS) },
                                        reminderCount = reminderDocuments.size,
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
                                            openPdfSheetForDocId = doc.document.id
                                            openPdfLayoutOverride = PdfPageLayoutMode.TWO_UP
                                            navController.navigate(Routes.detail(doc.document.id))
                                        },
                                        onOpenQuickPdf = { doc ->
                                            openPdfSheetForDocId = doc.document.id
                                            openPdfLayoutOverride = null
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
                                        onExportSearchablePdfDocument = { doc ->
                                            viewModel.exportSearchablePdf(doc)
                                        },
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
                                        onOpenExpiryDashboard = {
                                            navController.navigate(Routes.EXPIRY_DASHBOARD)
                                        },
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
                                        pinnedToolIds = pinnedToolIds,
                                        recentToolIds = recentToolIds,
                                        onTogglePinTool = viewModel::togglePinnedTool,
                                        onRecordToolUsed = viewModel::recordToolUsed,
                                        onClearRecentTools = viewModel::clearRecentTools
                                    )

                                    MainTab.SETTINGS -> SettingsScreen(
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
                                        folders = folders,
                                        onToggleAutoMoveByCategory = viewModel::setAutoMoveByCategoryEnabled,
                                        onSetCategoryFolderRule = viewModel::setCategoryFolderRule,
                                        onApplyCategoryFolderRulesNow = viewModel::applyCategoryFolderRulesNow,
                                        showBackButton = false
                                    )
                                }
                            }
                        }
                    }

                    composable(Routes.CAMERA) {
                        CameraScannerScreen(
                            settings = settings,
                            captureMode = captureMode,
                            pendingPages = pendingPages,
                            idFrontCaptured = idFrontCaptured,
                            onChangeMode = viewModel::setCaptureMode,
                            onToggleAutoCapture = viewModel::setAutoCapture,
                            onToggleAutoAi = viewModel::setAutoAiRefine,
                            onCapturedFile = { file, liveQuad ->
                                viewModel.handleCapturedFile(
                                    file = file,
                                    liveQuad = liveQuad,
                                    onNavigateToCrop = { navController.navigate(Routes.CROP) },
                                    onNavigateToOcr = { navController.navigate(Routes.OCR) }
                                )
                            },
                            onImportGallery = { uris ->
                                viewModel.handleGalleryImport(uris) {
                                    navController.navigate(Routes.CROP)
                                }
                            },
                            onOpenBatchReview = {
                                viewModel.openPendingBatchInCrop {
                                    navController.navigate(Routes.CROP)
                                }
                            },
                            onClose = { navController.popBackStack() }
                        )
                    }

                    composable(Routes.CROP) {
                        CropScreen(
                            state = cropState,
                            pendingPages = pendingPages,
                            activePageIndex = activePendingIndex,
                            onSelectPage = viewModel::selectPendingPageForCrop,
                            onQuadChange = viewModel::updateCropQuad,
                            onRunAiDetect = viewModel::runAiCornerDetection,
                            onSnapOnDevice = viewModel::snapQuadOnDevice,
                            onFullFrame = viewModel::selectFullFrameQuad,
                            onRotate90 = viewModel::rotateCropImage90,
                            onSplitBookSpread = viewModel::splitActiveCropAsBookSpread,
                            onConfirmCrop = {
                                viewModel.confirmCropAndEnhance {
                                    navController.navigate(Routes.ENHANCE)
                                }
                            },
                            onBack = { navController.popBackStack() }
                        )
                    }

                    composable(Routes.ENHANCE) {
                        EnhanceScreen(
                            state = enhanceState,
                            batchCount = pendingPages.size,
                            pendingPages = pendingPages,
                            activePageIndex = activePendingIndex,
                            onSelectPage = viewModel::selectPendingPageForEnhance,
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
                            onCleanWithAi = viewModel::cleanEnhanceWithAi,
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
                        LaunchedEffect(docId) {
                            viewModel.recordDocumentOpened(docId)
                        }
                        val docState by viewModel.observeDocument(docId)
                            .collectAsStateWithLifecycle(initialValue = null)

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
                            onMoveToFolder = { folderId ->
                                viewModel.moveDocumentToFolder(docId, folderId)
                            },
                            onUpdateWatermark = { text ->
                                viewModel.updateDocumentWatermark(docId, text)
                            },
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
                                viewModel.openExistingPageForEdit(page) {
                                    navController.navigate(Routes.CROP)
                                }
                            },
                            onAddPageCamera = {
                                viewModel.startAppendSession(docId)
                                navController.navigate(Routes.CAMERA)
                            },
                            onAddPageGallery = { uris ->
                                viewModel.startAppendSession(docId)
                                viewModel.handleGalleryImport(uris) {
                                    navController.navigate(Routes.CROP)
                                }
                            },
                            onMovePage = { from, to ->
                                docState?.let { viewModel.movePage(docId, it.sortedPages, from, to) }
                            },
                            onDeletePage = { page ->
                                viewModel.deletePage(page) {
                                    navController.popBackStack(Routes.MAIN, false)
                                }
                            },
                            onDeleteDocument = {
                                docState?.let {
                                    viewModel.deleteDocument(it) {
                                        navController.popBackStack(Routes.MAIN, false)
                                    }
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
                                docState?.let {
                                    viewModel.exportAndSharePdfWithOptions(it, opts)
                                }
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
                                docState?.let {
                                    viewModel.printDocumentPdfWithOptions(it, opts)
                                }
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
                                docState?.let {
                                    viewModel.writePdfToUriWithOptions(it, uri, opts)
                                }
                            },
                            onShareCurrentImage = { path ->
                                docState?.let { viewModel.sharePageImages(it, path) }
                            },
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
                                        viewModel.moveDocumentToVault(doc) {
                                            navController.popBackStack()
                                        }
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
                            onClearReminder = {
                                viewModel.clearDocumentReminder(docId)
                            },
                            onReadAsBusinessCard = { path ->
                                viewModel.extractBusinessCardFromPath(path)
                                navController.navigate(Routes.BUSINESS_CARD)
                            },
                            onApplyFilterToAllPages = { filter, brightness, contrast ->
                                docState?.let {
                                    viewModel.applyFilterToAllPages(it, filter, brightness, contrast)
                                }
                            },
                            onOpenDocumentChat = {
                                docState?.let {
                                    viewModel.openDocumentChat(it)
                                    navController.navigate(Routes.DOCUMENT_CHAT)
                                }
                            },
                            onExportDocx = {
                                docState?.let(viewModel::exportDocumentAsDocx)
                            },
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
                                docState?.let { doc ->
                                    viewModel.quickSharePdfPreset(doc, preset, baseOpts)
                                }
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
                            onExportSearchablePdf = {
                                docState?.let(viewModel::exportSearchablePdf)
                            },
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
                            onApplyNamingTemplate = {
                                docState?.let(viewModel::applyNamingTemplateToDocument)
                            },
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
                            onOpenRelatedDocument = { relatedDocId ->
                                navController.navigate(Routes.detail(relatedDocId))
                            },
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
                            onChangeWorkflowStatus = { status ->
                                viewModel.setDocumentWorkflowStatus(docId, status)
                            },
                            qualityAuditState = qualityAuditState,
                            onRunQualityAudit = {
                                docState?.let(viewModel::runQualityAuditForDocument)
                            },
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
                            openPdfSheetOnStart = openPdfSheetForDocId == docId,
                            initialLayoutModeOverride = if (openPdfSheetForDocId == docId) openPdfLayoutOverride else null,
                            onConsumeOpenPdfSheet = {
                                openPdfSheetForDocId = null
                                openPdfLayoutOverride = null
                            }
                        )
                    }

                    composable(Routes.OCR) {
                        OcrResultScreen(
                            state = ocrState,
                            onTextChange = viewModel::updateOcrText,
                            onTranslate = viewModel::translateCurrentOcr,
                            onPolishText = viewModel::polishCurrentOcr,
                            onSaveToDocument = viewModel::saveOcrTextToLinkedDocument,
                            onShareTxt = viewModel::shareOcrAsTxt,
                            onExportDocx = viewModel::exportOcrAsDocx,
                            onCopiedNotice = {
                                Toast.makeText(context, "Metin panoya kopyalandı", Toast.LENGTH_SHORT).show()
                            },
                            onBack = { navController.popBackStack() }
                        )
                    }

                    composable(Routes.SIGNATURES) {
                        SignatureStudioScreen(
                            signatures = signatures,
                            onSaveSignature = viewModel::saveSignature,
                            onDeleteSignature = viewModel::deleteSignature,
                            onBack = { navController.popBackStack() }
                        )
                    }

                    composable(Routes.SIGN_PLACEMENT) {
                        SignaturePlacementScreen(
                            state = signaturePlacementState,
                            signatures = signatures,
                            onSelectSignature = viewModel::selectPlacementSignature,
                            onOpenStudio = { navController.navigate(Routes.SIGNATURES) },
                            onApply = { sig, cx, cy, wf ->
                                signaturePlacementState?.let { s ->
                                    viewModel.stampSignatureOnPage(s.page, sig, cx, cy, wf)
                                }
                                viewModel.clearSignaturePlacement()
                                navController.popBackStack()
                            },
                            onBack = {
                                viewModel.clearSignaturePlacement()
                                navController.popBackStack()
                            }
                        )
                    }

                    composable(Routes.ANNOTATE) {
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

                    composable(Routes.TRASH) {
                        TrashScreen(
                            trashedDocuments = trashedDocuments,
                            onRestore = viewModel::restoreDocument,
                            onDeleteForever = viewModel::permanentlyDeleteDocument,
                            onEmptyTrash = viewModel::emptyTrash,
                            onBack = { navController.popBackStack() }
                        )
                    }

                    composable(Routes.VAULT) {
                        VaultScreen(
                            lockedDocuments = lockedDocuments,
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
                        PinLockScreen(
                            mode = PinMode.UNLOCK_VAULT,
                            lockoutUntilMs = settings.pinLockoutUntilMs,
                            biometricAvailable = biometricUnlockActive,
                            onRequestBiometric = {
                                BiometricHelper.authenticate(
                                    activity = this@MainActivity,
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
                            onBack = { navController.popBackStack() }
                        )
                    }

                    composable(Routes.ID_A4) {
                        IdCardA4Screen(
                            defaultTitle = viewModel.generateDefaultTitle(DocumentCategory.ID),
                            onOpenIdCamera = {
                                viewModel.startNewScanSession(CaptureMode.ID)
                                navController.navigate(Routes.CAMERA)
                            },
                            onSaveDocument = { frontUri, backUri, title, border, labels, watermark ->
                                viewModel.createIdCardA4Document(
                                    frontUri = frontUri,
                                    backUri = backUri,
                                    title = title,
                                    includeBorder = border,
                                    includeLabels = labels,
                                    watermarkText = watermark,
                                    onSaved = { docId ->
                                        navController.navigate(Routes.detail(docId)) {
                                            popUpTo(Routes.MAIN) { inclusive = false }
                                        }
                                    }
                                )
                            },
                            onSharePdf = { frontUri, backUri, title, border, labels, watermark ->
                                viewModel.shareIdCardA4Pdf(
                                    frontUri = frontUri,
                                    backUri = backUri,
                                    title = title,
                                    includeBorder = border,
                                    includeLabels = labels,
                                    watermarkText = watermark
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
                        val docState by viewModel.observeDocument(docId)
                            .collectAsStateWithLifecycle(initialValue = null)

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

                    composable(Routes.RECEIPT_REPORT) {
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
                            onBack = { navController.popBackStack() }
                        )
                    }

                    composable(Routes.REMINDERS) {
                        RemindersScreen(
                            reminderDocs = reminderDocuments,
                            onBack = { navController.popBackStack() },
                            onOpenDocument = { docId -> navController.navigate(Routes.detail(docId)) },
                            onMarkDone = { doc ->
                                viewModel.clearDocumentReminder(doc.document.id, "Hatırlatıcı tamamlandı")
                            },
                            onClearReminder = { doc ->
                                viewModel.clearDocumentReminder(doc.document.id)
                            }
                        )
                    }

                    composable(Routes.BUSINESS_CARD) {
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
                        DocumentChatScreen(
                            state = documentChatState,
                            isLocked = documentChatState.isLocked,
                            onSendQuestion = viewModel::sendDocumentChatQuestion,
                            onClearChat = viewModel::clearDocumentChat,
                            onCopiedNotice = {
                                Toast.makeText(context, "Yanıt panoya kopyalandı", Toast.LENGTH_SHORT).show()
                            },
                            onBack = { navController.popBackStack() }
                        )
                    }

                    composable(Routes.TABLE_EXTRACT) {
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
                            onShareCsv = viewModel::shareTableCsv
                        )
                    }

                    composable(Routes.CONTRACT_ANALYSIS) {
                        ContractAnalysisScreen(
                            state = contractAnalyzeState,
                            onBack = { navController.popBackStack() },
                            onPickImageUri = viewModel::analyzeContractFromUri,
                            onBuildReportText = viewModel::buildContractReportText,
                            onShareReport = viewModel::shareContractReport,
                            onNotifyCopied = {
                                Toast.makeText(context, "Analiz raporu panoya kopyalandı", Toast.LENGTH_SHORT).show()
                            }
                        )
                    }

                    composable(Routes.DOCUMENT_REPLY) {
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
                            onNotifyCopied = {
                                Toast.makeText(context, "Taslak panoya kopyalandı", Toast.LENGTH_SHORT).show()
                            }
                        )
                    }

                    composable(Routes.HANDWRITING) {
                        HandwritingToTextScreen(
                            state = handwritingState,
                            onBack = { navController.popBackStack() },
                            onPickImageUri = viewModel::transcribeHandwritingFromUri,
                            onTitleChange = viewModel::updateHandwritingTitle,
                            onTextChange = viewModel::updateHandwritingText,
                            onSaveToDocument = viewModel::saveHandwritingToSourceDocument,
                            onShareTxt = viewModel::shareHandwritingAsTxt,
                            onShareDocx = viewModel::shareHandwritingAsDocx,
                            onNotifyCopied = {
                                Toast.makeText(context, "Metin panoya kopyalandı", Toast.LENGTH_SHORT).show()
                            }
                        )
                    }

                    composable(Routes.PDF_SECURITY) {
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

                    composable(Routes.EXPIRY_DASHBOARD) {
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

                    composable(Routes.DEADLINE_CALENDAR) {
                        DeadlineCalendarScreen(
                            state = deadlineState,
                            onBack = { navController.popBackStack() },
                            onPickImageUri = viewModel::analyzeDeadlinesFromUri,
                            onAddEventToCalendar = viewModel::addDeadlineEventToCalendar,
                            onSetInAppReminder = viewModel::setReminderFromDeadline,
                            onExportAllIcs = viewModel::exportAllDeadlinesAsIcs
                        )
                    }

                    composable(Routes.PDF_IMAGE_EXTRACT) {
                        PdfImageExtractScreen(
                            state = pdfImageExtractState,
                            onBack = { navController.popBackStack() },
                            onPickPdfUri = viewModel::pickPdfForImageExtract,
                            onModeSelect = viewModel::selectPdfImageExtractMode,
                            onToggleSelect = viewModel::toggleExtractedImageSelection,
                            onSelectAll = viewModel::toggleSelectAllExtractedImages,
                            onSaveSelectedToGallery = viewModel::saveSelectedPdfImagesToGallery,
                            onShareSelected = viewModel::shareSelectedPdfImages,
                            onShareSelectedAsZip = viewModel::shareSelectedPdfImagesAsZip
                        )
                    }

                    composable(Routes.DOCUMENT_COMPARE) {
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
                            onShareReport = viewModel::shareCompareReport
                        )
                    }

                    composable(Routes.STUDY_FLASHCARDS) {
                        StudyFlashcardsScreen(
                            state = studyPackState,
                            onBack = { navController.popBackStack() },
                            onPickImageUri = viewModel::generateStudyPackFromUri,
                            onRegenerate = viewModel::regenerateStudyPack,
                            onBuildExportText = viewModel::buildStudyPackExportText,
                            onShareAsTxt = viewModel::shareStudyPackAsTxt
                        )
                    }

                    composable(Routes.PDF_ORGANIZER) {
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

                    composable(Routes.STORAGE_HYGIENE) {
                        StorageHygieneScreen(
                            allDocuments = allDocumentsRaw,
                            cacheBytes = storageStats.cacheBytes,
                            onBack = { navController.popBackStack() },
                            onOpenDocument = { docId -> navController.navigate(Routes.detail(docId)) },
                            onDeleteDocument = { doc -> viewModel.deleteDocument(doc) },
                            onClearCache = {
                                viewModel.clearExportCache()
                                viewModel.refreshStorageStats()
                            }
                        )
                    }

                    composable(Routes.PLAIN_LANGUAGE) {
                        PlainLanguageScreen(
                            state = plainLanguageState,
                            onBack = { navController.popBackStack() },
                            onSelectDomain = viewModel::selectPlainLanguageDomain,
                            onPickImageUri = viewModel::simplifyUriToPlainTurkish,
                            onRerun = viewModel::rerunPlainLanguage,
                            onBuildExportText = viewModel::buildPlainLanguageText,
                            onShareTxt = viewModel::sharePlainLanguageAsTxt
                        )
                    }

                    composable(Routes.AUDIO_READER) {
                        AudioReaderScreen(
                            state = audioReaderState,
                            onBack = { navController.popBackStack() },
                            onPickImageUri = viewModel::openAudioReaderForUri,
                            onRegenerateSummary = viewModel::regenerateAudioSummary,
                            onShareTxt = viewModel::shareAudioReaderText
                        )
                    }

                    composable(Routes.PDF_COMPRESSOR) {
                        PdfCompressorScreen(
                            state = pdfCompressorState,
                            onBack = { navController.popBackStack() },
                            onPickPdfUri = viewModel::pickPdfToCompress,
                            onSelectLevel = viewModel::selectCompressLevel,
                            onToggleGrayscale = viewModel::toggleCompressGrayscale,
                            onQualityChange = viewModel::updateCompressQuality,
                            onRunCompress = viewModel::runPdfCompression,
                            onShareResult = viewModel::shareCompressedPdf,
                            onSaveResultToUri = viewModel::saveCompressedPdfToUri
                        )
                    }

                    composable(Routes.KEY_ENTITIES) {
                        KeyEntitiesScreen(
                            state = keyEntitiesState,
                            onBack = { navController.popBackStack() },
                            onPickImageUri = viewModel::extractKeyEntitiesForUri,
                            onRerun = viewModel::rerunKeyEntitiesExtraction,
                            onBuildExportText = viewModel::buildKeyEntitiesText,
                            onShareTxt = viewModel::shareKeyEntitiesAsTxt
                        )
                    }

                    composable(Routes.ZIP_EXPORT) {
                        ZipExportScreen(
                            allDocuments = allDocumentsRaw,
                            state = zipExportState,
                            onBack = { navController.popBackStack() },
                            onCreateArchive = viewModel::createZipArchive,
                            onShareZip = viewModel::shareZipArchive,
                            onSaveZipToUri = viewModel::saveZipArchiveToUri
                        )
                    }

                    composable(Routes.TIMELINE) {
                        TimelineScreen(
                            allDocuments = allDocumentsRaw,
                            allStatuses = allStatuses,
                            onBack = { navController.popBackStack() },
                            onOpenDocument = { docId -> navController.navigate(Routes.detail(docId)) }
                        )
                    }

                    composable(Routes.QUICK_MESSAGE) {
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

                    composable(Routes.EXTERNAL_PDF_MERGE) {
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

                    composable(Routes.MEETING_MINUTES) {
                        MeetingMinutesScreen(
                            state = meetingMinutesState,
                            onBack = { navController.popBackStack() },
                            onSelectGalleryImage = viewModel::openMeetingMinutesForUri,
                            onExtraTextChange = viewModel::updateMeetingMinutesExtraText,
                            onGenerate = viewModel::generateMeetingMinutesNow,
                            onAddActionsToChecklist = viewModel::addMeetingActionsToChecklist,
                            onBuildExportText = viewModel::buildMeetingMinutesText,
                            onShareTxt = viewModel::shareMeetingMinutesAsTxt
                        )
                    }

                    composable(Routes.EXTERNAL_PDF_SPLIT) {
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

                    composable(Routes.WARRANTY_GUIDE) {
                        WarrantyGuideScreen(
                            state = warrantyGuideState,
                            onBack = { navController.popBackStack() },
                            onSelectGalleryImage = viewModel::openWarrantyGuideForUri,
                            onAnalyze = viewModel::runWarrantyGuideAnalysis,
                            onBuildExportText = viewModel::buildWarrantyGuideText,
                            onShareTxt = viewModel::shareWarrantyGuideAsTxt
                        )
                    }

                    composable(Routes.QR_ARCHIVE_LABEL) {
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

                    composable(Routes.SMART_REDACTION) {
                        SmartRedactionScreen(
                            state = smartRedactionState,
                            onBack = { navController.popBackStack() },
                            onSelectGalleryImage = viewModel::openSmartRedactionForUri,
                            onScanSensitiveInfo = viewModel::scanSmartRedactionNow,
                            onToggleItem = viewModel::toggleSmartRedactionItem,
                            onToggleSelectAll = viewModel::toggleSmartRedactionSelectAll,
                            onStyleChange = viewModel::updateSmartRedactionStyle,
                            onSaveAsNewDocument = {
                                viewModel.saveSmartRedactedAsNewDocument { newDocId ->
                                    navController.navigate(Routes.detail(newDocId))
                                }
                            },
                            onSaveToGallery = viewModel::saveSmartRedactedToGallery,
                            onSharePng = viewModel::shareSmartRedactedPng,
                            onSharePdf = viewModel::shareSmartRedactedPdf
                        )
                    }

                    composable(Routes.PDF_HIGH_RES) {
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

                    composable(Routes.PRESENTATION_DECK) {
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

                    composable(Routes.BATCH_QR_SHEET) {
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

                    composable(Routes.MULTI_DOC_BRIEFING) {
                        MultiDocBriefingScreen(
                            allDocuments = allDocumentsRaw,
                            state = multiDocBriefingState,
                            onBack = { navController.popBackStack() },
                            onToggleDocument = viewModel::toggleBriefingDocSelection,
                            onClearSelection = viewModel::clearBriefingSelection,
                            onFocusNoteChange = viewModel::updateBriefingFocusNote,
                            onGenerate = viewModel::generateMultiDocBriefingNow,
                            onBuildExportText = viewModel::buildMultiDocBriefingText,
                            onShareTxt = viewModel::shareMultiDocBriefingAsTxt
                        )
                    }

                    composable(Routes.PORTFOLIO_PDF) {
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

                    composable(Routes.FORM_EXTRACTOR) {
                        FormExtractorScreen(
                            state = formExtractState,
                            onBack = { navController.popBackStack() },
                            onSelectGalleryImage = viewModel::openFormExtractForUri,
                            onTemplateChange = viewModel::updateFormTemplateType,
                            onExtraTextChange = viewModel::updateFormExtraText,
                            onAnalyze = viewModel::extractFormFieldsNow,
                            onBuildExportText = viewModel::buildFormExportText,
                            onShareCsv = viewModel::shareFormFieldsAsCsv,
                            onSaveToDocumentNotes = viewModel::saveExtractedFormToDocumentNotes
                        )
                    }

                    composable(Routes.PDF_WATERMARK) {
                        PdfWatermarkStampScreen(
                            state = pdfWatermarkState,
                            onBack = { navController.popBackStack() },
                            onPickPdfUri = viewModel::loadPdfForWatermarkUri,
                            onConfigChange = viewModel::updatePdfWatermarkConfig,
                            onExportAndShare = viewModel::exportWatermarkedPdfAndShare,
                            onSaveToUri = viewModel::saveWatermarkedPdfToUri
                        )
                    }

                    composable(Routes.BILINGUAL_TRANSLATE) {
                        BilingualTranslateScreen(
                            state = bilingualTranslateState,
                            onBack = { navController.popBackStack() },
                            onSelectGalleryImage = viewModel::openBilingualForUri,
                            onTargetLanguageChange = viewModel::updateBilingualTargetLanguage,
                            onExtraTextChange = viewModel::updateBilingualExtraText,
                            onGenerate = viewModel::generateBilingualNow,
                            onBuildExportText = viewModel::buildBilingualExportText,
                            onShareTxt = viewModel::shareBilingualAsTxt,
                            onSaveToDocumentNotes = viewModel::saveBilingualToDocumentNotes
                        )
                    }

                    composable(Routes.PDF_A4_NORMALIZER) {
                        PdfPageNormalizerScreen(
                            state = pdfNormalizerState,
                            onBack = { navController.popBackStack() },
                            onPickPdfUri = viewModel::loadPdfForNormalizerUri,
                            onConfigChange = viewModel::updatePdfNormalizerConfig,
                            onExportAndShare = viewModel::exportNormalizedPdfAndShare,
                            onSaveToUri = viewModel::saveNormalizedPdfToUri
                        )
                    }
                    }

                    if (searchablePdfState.isRunning) {
                        AlertDialog(
                            onDismissRequest = {},
                            title = { Text("Aranabilir PDF Hazırlanıyor") },
                            text = {
                                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.5.dp)
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Text(
                                            text = searchablePdfState.statusText.ifBlank { "OCR metin katmanı oluşturuluyor…" },
                                            style = MaterialTheme.typography.bodyMedium
                                        )
                                    }
                                    if (searchablePdfState.totalPages > 0) {
                                        LinearProgressIndicator(
                                            progress = {
                                                (searchablePdfState.currentPage.toFloat() / searchablePdfState.totalPages.toFloat()).coerceIn(0f, 1f)
                                            },
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                    } else {
                                        LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                                    }
                                }
                            },
                            confirmButton = {}
                        )
                    }

                    if (batchFilterState.isRunning) {
                        AlertDialog(
                            onDismissRequest = {},
                            title = { Text("Filtre Uygulanıyor") },
                            text = {
                                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.5.dp)
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Text(
                                            text = "Sayfa ${batchFilterState.currentPage} / ${batchFilterState.totalPages} işleniyor…",
                                            style = MaterialTheme.typography.bodyMedium
                                        )
                                    }
                                    if (batchFilterState.totalPages > 0) {
                                        LinearProgressIndicator(
                                            progress = {
                                                (batchFilterState.currentPage.toFloat() / batchFilterState.totalPages.toFloat()).coerceIn(0f, 1f)
                                            },
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                    }
                                }
                            },
                            confirmButton = {}
                        )
                    }

                    if (pdfImportState.isImporting) {
                        AlertDialog(
                            onDismissRequest = {},
                            title = { Text("PDF İçe Aktarılıyor") },
                            text = {
                                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.5.dp)
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Text(
                                            text = if (pdfImportState.totalPages > 0) {
                                                "Sayfa ${pdfImportState.currentPage} / ${pdfImportState.totalPages} hazırlanıyor…"
                                            } else {
                                                "PDF dosyası okunuyor…"
                                            },
                                            style = MaterialTheme.typography.bodyMedium
                                        )
                                    }
                                    if (pdfImportState.totalPages > 0) {
                                        LinearProgressIndicator(
                                            progress = {
                                                (pdfImportState.currentPage.toFloat() / pdfImportState.totalPages.toFloat()).coerceIn(0f, 1f)
                                            },
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                    }
                                }
                            },
                            confirmButton = {}
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun BelgeTaraBottomBar(
    selectedTab: MainTab,
    onSelectTab: (MainTab) -> Unit,
    onCenterScanClick: () -> Unit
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
                    .padding(horizontal = 6.dp),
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

                // Prominent Center Camera Scan Button (CamScanner-style)
                Box(
                    modifier = Modifier
                        .width(68.dp)
                        .height(56.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Surface(
                        onClick = onCenterScanClick,
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primary,
                        shadowElevation = 6.dp,
                        modifier = Modifier
                            .size(54.dp)
                            .testTag("scan_fab")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.DocumentScanner,
                                contentDescription = "Belge Tara",
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                    }
                }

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
