package com.example.ui.screens

import android.net.Uri
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.BrandingWatermark
import androidx.compose.material.icons.automirrored.rounded.CallSplit
import androidx.compose.material.icons.automirrored.rounded.Chat
import androidx.compose.material.icons.automirrored.rounded.CompareArrows
import androidx.compose.material.icons.automirrored.rounded.DriveFileMove
import androidx.compose.material.icons.automirrored.rounded.FactCheck
import androidx.compose.material.icons.automirrored.rounded.Label
import androidx.compose.material.icons.automirrored.rounded.ManageSearch
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.automirrored.rounded.RotateRight
import androidx.compose.material.icons.rounded.AddAPhoto
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.AspectRatio
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.BorderColor
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Compress
import androidx.compose.material.icons.rounded.ContactPhone
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.CoPresent
import androidx.compose.material.icons.rounded.Crop
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Draw
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Hd
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.NoteAlt
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.PrivacyTip
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.QuestionAnswer
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material.icons.rounded.Tag
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.ViewStream
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Collections
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.core.safeCopyPlainText
import com.example.core.safeLaunchActivityResult
import com.example.core.safeSharePlainText
import com.example.data.AppSettings
import com.example.data.DocumentWithPages
import com.example.data.FolderEntity
import com.example.data.PageEntity
import com.example.data.SignatureEntity
import com.example.reminders.ReminderScheduler
import com.example.scanner.DocumentCategory
import com.example.scanner.DocumentChecklistItem
import com.example.scanner.DocumentImageProcessor
import com.example.scanner.DocumentWorkflowStatus
import com.example.scanner.OfficialStampPreset
import com.example.scanner.PdfCompressionPreset
import com.example.scanner.PdfExportOptions
import com.example.scanner.PdfPageLayoutMode
import com.example.scanner.PdfPageSize
import com.example.scanner.QualityAuditSeverity
import com.example.scanner.QuickSharePreset
import com.example.scanner.RelatedDocumentsHelper
import com.example.scanner.ScanFilter
import com.example.scanner.buildInitialPdfExportOptions
import com.example.scanner.formatPdfExportFilename
import com.example.security.VaultSecurityManager
import com.example.ui.components.CustomEnhancePreset
import com.example.ui.components.DetailBatchPageToolbar
import com.example.ui.components.DetailInspectorSidePane
import com.example.ui.components.DocumentChecklistSheet
import com.example.ui.components.DocumentOcrSearchPanel
import com.example.ui.components.FilterUndoSnapshot
import com.example.ui.components.FullscreenSwipeReaderDialog
import com.example.ui.components.PageTransferDocumentDialog
import com.example.ui.components.PdfExportSheet
import com.example.ui.components.QuickMetadataDialog
import com.example.ui.components.RealTimeFilterAdjustments
import com.example.ui.components.RealTimeFilterStrip
import com.example.ui.components.ReaderQuickToolbar
import com.example.ui.components.ReaderVisualComfortMode
import com.example.ui.components.SavedPageFilterState
import com.example.ui.components.SecureScreenEffect
import com.example.ui.components.SplitCompareDocumentImage
import com.example.ui.components.TagsEditorDialog
import com.example.ui.components.ViewerOcrExtractionResult
import com.example.ui.components.ViewerSelectableTextOverlay
import com.example.ui.components.ViewerTextSelectionActionBar
import com.example.ui.components.ZoomableDocumentContainer
import com.example.ui.components.buildScanFilterColorFilter
import com.example.ui.components.buildViewerSelectableLines
import com.example.ui.components.extractViewerEntities
import com.example.ui.components.extractViewerSelectableLayerFromPath
import com.example.ui.components.filterPresetDescription
import com.example.ui.components.findCrossPageOcrHits
import com.example.ui.components.findLineIndexAtContainerPoint
import com.example.ui.components.findMatchingLineIndices
import com.example.ui.components.formatSelectedLinesForCopy
import com.example.ui.components.parseScanFilterName
import com.example.ui.components.resolveEffectivePreviewFilter
import com.example.ui.components.shouldEnableShadowCleanupForQuickFilter
import com.example.ui.components.shouldUseTwoPaneDetailLayout
import com.example.ui.components.supportsShadowStrengthTuning
import com.example.ui.components.supportsThresholdTuning
import com.example.ui.theme.FavoriteGold
import com.example.viewmodel.AiSummaryUiState
import com.example.viewmodel.QualityAuditUiState
import com.example.viewmodel.ReceiptAnalyzeUiState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DocumentDetailScreen(
    docWithPages: DocumentWithPages?,
    summaryState: AiSummaryUiState,
    folders: List<FolderEntity> = emptyList(),
    signatures: List<SignatureEntity> = emptyList(),
    settings: AppSettings = AppSettings(),
    onBack: () -> Unit,
    onRename: (String) -> Unit,
    onChangeCategory: (DocumentCategory) -> Unit,
    onToggleFavorite: () -> Unit,
    onTogglePin: () -> Unit = {},
    onMoveToFolder: (Long?) -> Unit = {},
    onUpdateWatermark: (String) -> Unit = {},
    onOpenOcrForPage: (PageEntity) -> Unit = {},
    onOpenAnnotatePage: (PageEntity) -> Unit = {},
    onOpenSignaturePlacement: (PageEntity) -> Unit = {},
    onStampSignature: (PageEntity, SignatureEntity, Float, Float, Float) -> Unit = { _, _, _, _, _ -> },
    onOpenSignatureStudio: () -> Unit = {},
    onDuplicatePage: (PageEntity) -> Unit = {},
    onUpdateNotes: (String) -> Unit = {},
    onEditPage: (PageEntity) -> Unit,
    onAddPageCamera: () -> Unit,
    onAddPageGallery: (List<Uri>) -> Unit,
    onAppendPdfUri: (Uri) -> Unit = {},
    onMovePage: (Int, Int) -> Unit,
    onRotatePage: (PageEntity) -> Unit = {},
    onDeletePage: (PageEntity) -> Unit,
    onDeleteDocument: () -> Unit,
    onSharePdf: () -> Unit,
    onSharePdfWithOptions: (PdfCompressionPreset, Boolean) -> Unit = { _, _ -> },
    onSharePdfAdvanced: (PdfExportOptions) -> Unit = { opts -> onSharePdfWithOptions(opts.compression, opts.includePageNumbers) },
    onPrintPdfWithOptions: (PdfCompressionPreset, Boolean) -> Unit = { _, _ -> },
    onPrintPdfAdvanced: (PdfExportOptions) -> Unit = { opts -> onPrintPdfWithOptions(opts.compression, opts.includePageNumbers) },
    onSavePdfToUri: (Uri) -> Unit,
    onSavePdfToUriWithOptions: (Uri, PdfCompressionPreset, Boolean) -> Unit = { _, _, _ -> },
    onSavePdfAdvanced: (Uri, PdfExportOptions) -> Unit = { uri, opts -> onSavePdfToUriWithOptions(uri, opts.compression, opts.includePageNumbers) },
    onShareCurrentImage: (String) -> Unit,
    onBatchOcrDocument: () -> Unit = {},
    onExportLongImage: () -> Unit = {},
    onCombineToIdA4: () -> Unit = {},
    onToggleVaultLock: () -> Unit = {},
    onRequestAiSummary: (String) -> Unit,
    onDismissAiSummary: () -> Unit,
    receiptState: ReceiptAnalyzeUiState = ReceiptAnalyzeUiState.Idle,
    onAnalyzeReceipt: (String?) -> Unit = {},
    onDismissReceiptState: () -> Unit = {},
    onUpdateTags: (List<String>) -> Unit = {},
    onOpenSplitPages: () -> Unit = {},
    onSaveReminder: (Long, String) -> Unit = { _, _ -> },
    onClearReminder: () -> Unit = {},
    onReadAsBusinessCard: (String) -> Unit = {},
    onApplyFilterToAllPages: (ScanFilter, Float, Float, Boolean, Float, Float, Long?) -> Unit = { _, _, _, _, _, _, _ -> },
    onOpenDocumentChat: () -> Unit = {},
    onExportDocx: () -> Unit = {},
    onCleanPageShadows: (PageEntity) -> Unit = {},
    onExtractTableFromPage: (PageEntity) -> Unit = {},
    onStampOfficialBadge: (PageEntity, String, Boolean, String, Int, Float, Float, Float, Float) -> Unit = { _, _, _, _, _, _, _, _, _ -> },
    onOpenAnnotateAutoPii: (PageEntity) -> Unit = onOpenAnnotatePage,
    onQuickSharePreset: (QuickSharePreset, PdfExportOptions) -> Unit = { _, _ -> },
    onSplitBookSpreadPage: (PageEntity) -> Unit = {},
    onAnalyzeContractRisks: (PageEntity?) -> Unit = {},
    onDraftReply: (PageEntity?) -> Unit = {},
    onExportSearchablePdf: () -> Unit = {},
    onTranscribeHandwriting: (PageEntity?) -> Unit = {},
    onOpenPdfSecurity: () -> Unit = {},
    onApplyNamingTemplate: () -> Unit = {},
    onExtractDeadlines: (PageEntity?) -> Unit = {},
    onExtractImages: () -> Unit = {},
    onCompareDocument: () -> Unit = {},
    onGenerateStudyPack: (PageEntity?) -> Unit = {},
    allDocuments: List<DocumentWithPages> = emptyList(),
    onOpenRelatedDocument: (Long) -> Unit = {},
    onSimplifyPlainTurkish: (PageEntity?) -> Unit = {},
    onOpenAudioReader: (PageEntity?) -> Unit = {},
    onCompressPdf: () -> Unit = {},
    checklistItems: List<DocumentChecklistItem> = emptyList(),
    isExtractingChecklist: Boolean = false,
    onAddChecklistItem: (String) -> Unit = {},
    onToggleChecklistItem: (String) -> Unit = {},
    onDeleteChecklistItem: (String) -> Unit = {},
    onClearCompletedChecklist: () -> Unit = {},
    onExtractChecklistAi: (PageEntity?) -> Unit = {},
    onExtractKeyEntities: (PageEntity?) -> Unit = {},
    onOpenQuickMessage: (PageEntity?) -> Unit = {},
    onOpenMeetingMinutes: (PageEntity?) -> Unit = {},
    onOpenWarrantyGuide: (PageEntity?) -> Unit = {},
    onOpenQrArchiveLabel: () -> Unit = {},
    onOpenSmartRedaction: (PageEntity?) -> Unit = {},
    onOpenPdfHighResImages: () -> Unit = {},
    onOpenPresentationDeck: (PageEntity?) -> Unit = {},
    workflowStatus: DocumentWorkflowStatus = DocumentWorkflowStatus.NONE,
    onChangeWorkflowStatus: (DocumentWorkflowStatus) -> Unit = {},
    qualityAuditState: QualityAuditUiState = QualityAuditUiState(),
    onRunQualityAudit: () -> Unit = {},
    onClearQualityAudit: () -> Unit = {},
    onOpenFormExtractor: (PageEntity?) -> Unit = {},
    onOpenPdfWatermarkTool: () -> Unit = {},
    onOpenBilingualTranslate: (PageEntity?) -> Unit = {},
    onOpenPdfA4Normalizer: () -> Unit = {},
    onOpenAnomalyAudit: (PageEntity?) -> Unit = {},
    onOpenPdfNupLayout: () -> Unit = {},
    onOpenPdfPrivacyPackager: () -> Unit = {},
    onOpenPdfBookletTrim: () -> Unit = {},
    onOpenPdfFormFill: () -> Unit = {},
    openPdfSheetOnStart: Boolean = false,
    initialLayoutModeOverride: PdfPageLayoutMode? = null,
    onConsumeOpenPdfSheet: () -> Unit = {},
    bookmarkedPageIds: Set<Long> = emptySet(),
    onTogglePageBookmark: (Long) -> Unit = {},
    onExportBookmarkedPdf: () -> Unit = {},
    onTransferPageToDocument: (PageEntity, Long, Boolean) -> Unit = { _, _, _ -> },
    onRotatePagesBatch: (List<PageEntity>) -> Unit = {},
    onDeletePagesBatch: (List<PageEntity>) -> Unit = {},
    onSaveCustomPdfProfile: (String, PdfExportOptions) -> Unit = { _, _ -> },
    onDeleteCustomPdfProfile: (String) -> Unit = {},
    onOpenQuickCommand: () -> Unit = {},
    onExportSelectedPagesPdf: (List<Long>) -> Unit = {},
    onSplitSelectedPages: (List<Long>, String) -> Unit = { _, _ -> },
    isInlineOcrBusy: Boolean = false,
    onRunInlinePageOcr: (PageEntity) -> Unit = {},
    isApplyingFilter: Boolean = false,
    filterProgressLabel: String? = null,
    onRestorePageFilterSnapshots: (Map<Long, SavedPageFilterState>) -> Unit = {},
    onSaveCustomPreset: (name: String, filter: ScanFilter, brightness: Float, contrast: Float, shadowCleanEnabled: Boolean, thresholdBias: Float) -> Unit = { _, _, _, _, _, _ -> },
    onAutoExtractedPageText: (pageNumber: Int, plainText: String) -> Unit = { _, _ -> }
) {
    BackHandler { onBack() }

    if (docWithPages == null) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        return
    }

    SecureScreenEffect(enabled = docWithPages.document.isLocked)

    val pages = docWithPages.sortedPages
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()

    val currentPageIndex by remember(pages.size) {
        derivedStateOf {
            if (pages.isEmpty()) return@derivedStateOf 0
            val visible = listState.layoutInfo.visibleItemsInfo
            if (visible.isEmpty()) return@derivedStateOf 0
            val viewportCenter = (listState.layoutInfo.viewportStartOffset + listState.layoutInfo.viewportEndOffset) / 2
            visible.minByOrNull { item ->
                val itemCenter = item.offset + item.size / 2
                kotlin.math.abs(itemCenter - viewportCenter)
            }?.index?.coerceIn(0, pages.lastIndex) ?: 0
        }
    }

    var showMoreMenu by remember { mutableStateOf(false) }
    var showRenameDialog by remember { mutableStateOf(false) }
    var showDeleteDocDialog by remember { mutableStateOf(false) }
    var showDeletePageDialog by remember { mutableStateOf<PageEntity?>(null) }
    var showReorderSheet by remember { mutableStateOf(false) }
    var showAddSheet by remember { mutableStateOf(false) }
    var showSummarySheet by remember { mutableStateOf(false) }
    val clipboard = LocalClipboard.current
    var showWatermarkDialog by remember { mutableStateOf(false) }
    var showTagsDialog by remember { mutableStateOf(false) }
    var showReminderDialog by remember { mutableStateOf(false) }
    var showBatchFilterSheet by remember { mutableStateOf(false) }
    var batchFilterInitialAllPages by remember { mutableStateOf(true) }
    var showReceiptSheet by remember { mutableStateOf(false) }
    var showNotesSheet by remember { mutableStateOf(false) }
    var showPdfExportSheet by remember { mutableStateOf(false) }
    var showQuickShareSheet by remember { mutableStateOf(false) }
    var showOfficialStampSheet by remember { mutableStateOf(false) }
    var showChecklistSheet by remember { mutableStateOf(false) }
    var showStatusDialog by remember { mutableStateOf(false) }
    var showQuickMetadataDialog by remember { mutableStateOf(false) }
    var transferTargetPage by remember { mutableStateOf<PageEntity?>(null) }
    val detailContext = LocalContext.current
    var activePdfOptions by remember(
        settings.pdfPageSize,
        settings.pdfCompression,
        settings.pdfIncludePageNumbers,
        settings.savedPdfProfiles,
        settings.defaultPdfProfileId,
        docWithPages.document.watermarkText
    ) {
        mutableStateOf(
            buildInitialPdfExportOptions(
                defaultPageSize = settings.pdfPageSize,
                defaultCompression = settings.pdfCompression,
                defaultIncludePageNumbers = settings.pdfIncludePageNumbers,
                documentWatermarkText = docWithPages.document.watermarkText,
                savedProfiles = settings.savedPdfProfiles,
                defaultProfileId = settings.defaultPdfProfileId
            )
        )
    }
    LaunchedEffect(openPdfSheetOnStart, initialLayoutModeOverride) {
        if (openPdfSheetOnStart) {
            if (initialLayoutModeOverride != null) {
                activePdfOptions = activePdfOptions.copy(
                    layoutMode = initialLayoutModeOverride,
                    pageSize = if (activePdfOptions.pageSize == PdfPageSize.FIT && initialLayoutModeOverride != PdfPageLayoutMode.SINGLE) {
                        PdfPageSize.A4
                    } else {
                        activePdfOptions.pageSize
                    }
                )
            }
            showPdfExportSheet = true
            onConsumeOpenPdfSheet()
        }
    }
    var showMoveFolderDialog by remember { mutableStateOf(false) }
    var readerPageIndex by remember { mutableStateOf<Int?>(null) }
    var showOcrSearchBar by remember { mutableStateOf(false) }
    var ocrSearchQuery by remember { mutableStateOf("") }
    var readingComfortMode by remember(settings.readerPaperModeKey) {
        mutableStateOf(ReaderVisualComfortMode.fromKey(settings.readerPaperModeKey))
    }
    var showBookmarkedOnly by remember { mutableStateOf(false) }
    var isPageSelectionMode by remember { mutableStateOf(false) }
    var selectedPageIds by remember { mutableStateOf(setOf<Long>()) }
    var showBatchDeletePagesConfirm by remember { mutableStateOf(false) }
    var showBatchSplitDialog by remember { mutableStateOf(false) }
    var zoomedInlinePageIds by remember { mutableStateOf(setOf<Long>()) }
    var quickPreviewFilters by remember(docWithPages.document.id) { mutableStateOf(emptyMap<Long, ScanFilter>()) }
    var quickPreviewAdjustments by remember(docWithPages.document.id) { mutableStateOf(emptyMap<Long, RealTimeFilterAdjustments>()) }
    var showQuickSlidersPanel by remember(docWithPages.document.id) { mutableStateOf(false) }
    var comparePageIds by remember(docWithPages.document.id) { mutableStateOf(emptySet<Long>()) }
    var splitCompareRatios by remember(docWithPages.document.id) { mutableStateOf(emptyMap<Long, Float>()) }
    var lastCommittedFilterUndo by remember(docWithPages.document.id) { mutableStateOf<FilterUndoSnapshot?>(null) }
    var isInlineTextSelectMode by remember(docWithPages.document.id) { mutableStateOf(false) }
    val inlineOcrCacheByPageKey = remember(docWithPages.document.id) { mutableStateMapOf<String, ViewerOcrExtractionResult>() }
    val inlineExtractingKeys = remember(docWithPages.document.id) { mutableStateMapOf<String, Boolean>() }
    val inlineSelectedLinesByPageId = remember(docWithPages.document.id) { mutableStateMapOf<Long, Set<Int>>() }
    val validBookmarkedIds = remember(pages, bookmarkedPageIds) {
        val pageIds = pages.map { it.id }.toSet()
        bookmarkedPageIds.filter { it in pageIds }.toSet()
    }
    LaunchedEffect(pages) {
        val validIds = pages.map { it.id }.toSet()
        selectedPageIds = selectedPageIds.filter { it in validIds }.toSet()
        quickPreviewFilters = quickPreviewFilters.filterKeys { it in validIds }
        quickPreviewAdjustments = quickPreviewAdjustments.filterKeys { it in validIds }
        comparePageIds = comparePageIds.filter { it in validIds }.toSet()
    }
    LaunchedEffect(validBookmarkedIds.size) {
        if (validBookmarkedIds.isEmpty() && showBookmarkedOnly) {
            showBookmarkedOnly = false
        }
    }
    val focusedPageForOcr = pages.getOrNull(currentPageIndex)
    LaunchedEffect(focusedPageForOcr?.id, focusedPageForOcr?.processedPath, isInlineTextSelectMode) {
        val targetPage = focusedPageForOcr ?: return@LaunchedEffect
        val key = "${targetPage.id}_${targetPage.processedPath}"
        if (inlineOcrCacheByPageKey.containsKey(key) || inlineExtractingKeys[key] == true) return@LaunchedEffect
        inlineExtractingKeys[key] = true
        try {
            val resolved = withContext(Dispatchers.IO) {
                VaultSecurityManager.resolveReadablePath(detailContext, targetPage.processedPath)
            }
            val result = extractViewerSelectableLayerFromPath(detailContext, resolved)
            inlineOcrCacheByPageKey[key] = result
            val extracted = result.layer.plainText.trim()
            if (extracted.isNotBlank()) {
                onAutoExtractedPageText(currentPageIndex + 1, extracted)
            }
        } finally {
            inlineExtractingKeys.remove(key)
        }
    }

    BackHandler(enabled = isPageSelectionMode) {
        isPageSelectionMode = false
        selectedPageIds = emptySet()
    }

    BackHandler(enabled = isInlineTextSelectMode && !isPageSelectionMode) {
        isInlineTextSelectMode = false
    }

    BackHandler(enabled = showOcrSearchBar && !isPageSelectionMode && !isInlineTextSelectMode) {
        showOcrSearchBar = false
    }

    val galleryPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 8)
    ) { uris ->
        if (uris.isNotEmpty()) onAddPageGallery(uris)
    }

    val pdfAppendLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) onAppendPdfUri(uri)
    }

    val createPdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri ->
        if (uri != null) {
            onSavePdfAdvanced(uri, activePdfOptions)
        }
    }

    val currentPage = pages.getOrNull(currentPageIndex.coerceIn(0, (pages.size - 1).coerceAtLeast(0)))
    val category = DocumentCategory.fromKey(docWithPages.document.categoryKey)

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                ),
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("detail_back_button")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Geri")
                    }
                },
                title = {
                    Column(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { showRenameDialog = true }
                            .padding(vertical = 4.dp, horizontal = 6.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = docWithPages.document.title,
                                style = MaterialTheme.typography.titleMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Icon(
                                imageVector = Icons.Rounded.Edit,
                                contentDescription = "Yeniden adlandır",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                        val wmSuffix = if (docWithPages.document.watermarkText.isNotBlank()) " • Filigran" else ""
                        Text(
                            text = "${category.label} • Sayfa ${currentPageIndex + 1}/${pages.size}$wmSuffix",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = { showOcrSearchBar = !showOcrSearchBar },
                        modifier = Modifier.testTag("detail_search_ocr_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = "Belge metninde ara",
                            tint = if (showOcrSearchBar) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        )
                    }
                    IconButton(
                        onClick = onOpenQuickCommand,
                        modifier = Modifier.testTag("detail_quick_command_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Bolt,
                            contentDescription = "Hızlı komut ve arama",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                    IconButton(
                        onClick = onTogglePin,
                        modifier = Modifier.testTag("detail_pin_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PushPin,
                            contentDescription = if (docWithPages.document.isPinned) {
                                "Sabitlemeyi kaldır"
                            } else {
                                "En üste sabitle"
                            },
                            tint = if (docWithPages.document.isPinned) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        )
                    }
                    IconButton(
                        onClick = onToggleFavorite,
                        modifier = Modifier.testTag("detail_favorite_button")
                    ) {
                        Icon(
                            imageVector = if (docWithPages.document.isFavorite) Icons.Rounded.Star else Icons.Rounded.StarOutline,
                            contentDescription = "Favori",
                            tint = if (docWithPages.document.isFavorite) FavoriteGold else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Box {
                        IconButton(
                            onClick = { showMoreMenu = true },
                            modifier = Modifier.testTag("detail_more_button")
                        ) {
                            Icon(Icons.Rounded.MoreVert, contentDescription = "Daha fazla")
                        }
                        DropdownMenu(
                            expanded = showMoreMenu,
                            onDismissRequest = { showMoreMenu = false }
                        ) {
                            DropdownMenuItem(
                                leadingIcon = { Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                                text = { Text("YZ Belge Özeti") },
                                onClick = {
                                    showMoreMenu = false
                                    currentPage?.let {
                                        showSummarySheet = true
                                        onRequestAiSummary(it.processedPath)
                                    }
                                }
                            )
                            DropdownMenuItem(
                                leadingIcon = { Icon(Icons.Rounded.Gavel, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary) },
                                text = { Text("Sözleşme Risk Analizi") },
                                onClick = {
                                    showMoreMenu = false
                                    onAnalyzeContractRisks(currentPage)
                                }
                            )
                            DropdownMenuItem(
                                leadingIcon = { Icon(Icons.Rounded.EditNote, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                                text = { Text("Dilekçe / Resmi Yanıt Yaz") },
                                onClick = {
                                    showMoreMenu = false
                                    onDraftReply(currentPage)
                                }
                            )
                            DropdownMenuItem(
                                leadingIcon = { Icon(Icons.Rounded.Draw, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                                text = { Text("El Yazısını Metne Çevir") },
                                onClick = {
                                    showMoreMenu = false
                                    onTranscribeHandwriting(currentPage)
                                }
                            )
                            DropdownMenuItem(
                                leadingIcon = { Icon(Icons.AutoMirrored.Rounded.CompareArrows, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                                text = { Text("Başka Belgeyle Karşılaştır") },
                                onClick = {
                                    showMoreMenu = false
                                    onCompareDocument()
                                }
                            )
                            DropdownMenuItem(
                                leadingIcon = { Icon(Icons.Rounded.School, contentDescription = null, tint = MaterialTheme.colorScheme.secondary) },
                                text = { Text("Çalışma Kartları & Test Üret") },
                                onClick = {
                                    showMoreMenu = false
                                    onGenerateStudyPack(currentPage)
                                }
                            )
                            DropdownMenuItem(
                                leadingIcon = { Icon(Icons.AutoMirrored.Rounded.MenuBook, contentDescription = null, tint = MaterialTheme.colorScheme.secondary) },
                                text = { Text("Sade Türkçeye Çevir (YZ)") },
                                onClick = {
                                    showMoreMenu = false
                                    onSimplifyPlainTurkish(currentPage)
                                }
                            )
                            DropdownMenuItem(
                                leadingIcon = { Icon(Icons.Rounded.GraphicEq, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                                text = { Text("Sesli Oku & Dinleme Özeti") },
                                onClick = {
                                    showMoreMenu = false
                                    onOpenAudioReader(currentPage)
                                }
                            )
                            DropdownMenuItem(
                                leadingIcon = { Icon(Icons.AutoMirrored.Rounded.ManageSearch, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                                text = { Text("Kişi, Kurum, Tarih & Tutar Çıkar") },
                                onClick = {
                                    showMoreMenu = false
                                    onExtractKeyEntities(currentPage)
                                }
                            )
                            DropdownMenuItem(
                                leadingIcon = { Icon(Icons.Rounded.Compress, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                                text = { Text("PDF Boyut Küçült & Karşılaştır") },
                                onClick = {
                                    showMoreMenu = false
                                    onCompressPdf()
                                }
                            )
                            DropdownMenuItem(
                                leadingIcon = { Icon(Icons.Rounded.Checklist, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                                text = {
                                    val done = checklistItems.count { it.isDone }
                                    Text(
                                        if (checklistItems.isEmpty()) "Kontrol Listesi / Yapılacaklar"
                                        else "Kontrol Listesi ($done/${checklistItems.size})"
                                    )
                                },
                                onClick = {
                                    showMoreMenu = false
                                    showChecklistSheet = true
                                }
                            )
                            DropdownMenuItem(
                                leadingIcon = { Icon(Icons.AutoMirrored.Rounded.Chat, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                                text = { Text("WhatsApp / E-posta Özeti") },
                                onClick = {
                                    showMoreMenu = false
                                    onOpenQuickMessage(currentPage)
                                }
                            )
                            DropdownMenuItem(
                                leadingIcon = { Icon(Icons.Rounded.Groups, contentDescription = null, tint = MaterialTheme.colorScheme.secondary) },
                                text = { Text("Toplantı Özeti & Görevler") },
                                onClick = {
                                    showMoreMenu = false
                                    onOpenMeetingMinutes(currentPage)
                                }
                            )
                            DropdownMenuItem(
                                leadingIcon = { Icon(Icons.Rounded.VerifiedUser, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                                text = { Text("Garanti & İade Rehberi") },
                                onClick = {
                                    showMoreMenu = false
                                    onOpenWarrantyGuide(currentPage)
                                }
                            )
                            DropdownMenuItem(
                                leadingIcon = { Icon(Icons.Rounded.QrCode2, contentDescription = null, tint = MaterialTheme.colorScheme.secondary) },
                                text = { Text("QR Arşiv Etiketi Üret") },
                                onClick = {
                                    showMoreMenu = false
                                    onOpenQrArchiveLabel()
                                }
                            )
                            DropdownMenuItem(
                                leadingIcon = { Icon(Icons.Rounded.PrivacyTip, contentDescription = null, tint = MaterialTheme.colorScheme.error) },
                                text = { Text("YZ Otomatik Sansürleme") },
                                onClick = {
                                    showMoreMenu = false
                                    onOpenSmartRedaction(currentPage)
                                }
                            )
                            DropdownMenuItem(
                                leadingIcon = { Icon(Icons.Rounded.Hd, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                                text = { Text("Yüksek Çözünürlüklü Görsel (DPI)") },
                                onClick = {
                                    showMoreMenu = false
                                    onOpenPdfHighResImages()
                                }
                            )
                            DropdownMenuItem(
                                leadingIcon = { Icon(Icons.AutoMirrored.Rounded.FactCheck, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                                text = { Text("Tarama Kalitesi & Kontrol") },
                                onClick = {
                                    showMoreMenu = false
                                    onRunQualityAudit()
                                }
                            )
                            DropdownMenuItem(
                                leadingIcon = { Icon(Icons.Rounded.Badge, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                                text = { Text("Kimlik / Form Alanı Oku") },
                                onClick = {
                                    showMoreMenu = false
                                    onOpenFormExtractor(currentPage)
                                }
                            )
                            DropdownMenuItem(
                                leadingIcon = { Icon(Icons.AutoMirrored.Rounded.BrandingWatermark, contentDescription = null, tint = MaterialTheme.colorScheme.error) },
                                text = { Text("PDF Filigran & Bates Damga") },
                                onClick = {
                                    showMoreMenu = false
                                    onOpenPdfWatermarkTool()
                                }
                            )
                            DropdownMenuItem(
                                leadingIcon = { Icon(Icons.Rounded.Translate, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                                text = { Text("İki Dilli Çevir & Özet") },
                                onClick = {
                                    showMoreMenu = false
                                    onOpenBilingualTranslate(currentPage)
                                }
                            )
                            DropdownMenuItem(
                                leadingIcon = { Icon(Icons.Rounded.AspectRatio, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                                text = { Text("Tek Tip A4 PDF Hizalama") },
                                onClick = {
                                    showMoreMenu = false
                                    onOpenPdfA4Normalizer()
                                }
                            )
                            DropdownMenuItem(
                                leadingIcon = { Icon(Icons.Rounded.WarningAmber, contentDescription = null, tint = MaterialTheme.colorScheme.error) },
                                text = { Text("Gizli Ücret & Anomali Tara") },
                                onClick = {
                                    showMoreMenu = false
                                    onOpenAnomalyAudit(currentPage)
                                }
                            )
                            DropdownMenuItem(
                                leadingIcon = { Icon(Icons.Rounded.GridView, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                                text = { Text("Çoklu Sayfa A4 Dizim (2'li/4'lü)") },
                                onClick = {
                                    showMoreMenu = false
                                    onOpenPdfNupLayout()
                                }
                            )
                            DropdownMenuItem(
                                leadingIcon = { Icon(Icons.Rounded.AutoStories, contentDescription = null, tint = MaterialTheme.colorScheme.secondary) },
                                text = { Text("Kenar Kırp & Kitapçık PDF") },
                                onClick = {
                                    showMoreMenu = false
                                    onOpenPdfBookletTrim()
                                }
                            )
                            DropdownMenuItem(
                                leadingIcon = { Icon(Icons.Rounded.VerifiedUser, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                                text = { Text("Meta Veri Temizle & Güvenli Paketle") },
                                onClick = {
                                    showMoreMenu = false
                                    onOpenPdfPrivacyPackager()
                                }
                            )
                            DropdownMenuItem(
                                leadingIcon = { Icon(Icons.Rounded.EditNote, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                                text = { Text("PDF Form Doldur & Damga") },
                                onClick = {
                                    showMoreMenu = false
                                    onOpenPdfFormFill()
                                }
                            )
                            DropdownMenuItem(
                                leadingIcon = { Icon(Icons.Rounded.CoPresent, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                                text = { Text("Sunum Slayt Özeti & Notlar") },
                                onClick = {
                                    showMoreMenu = false
                                    onOpenPresentationDeck(currentPage)
                                }
                            )
                            DropdownMenuItem(
                                leadingIcon = {
                                    Icon(
                                        Icons.AutoMirrored.Rounded.Label,
                                        contentDescription = null,
                                        tint = Color(workflowStatus.colorArgb)
                                    )
                                },
                                text = {
                                    Text(
                                        if (workflowStatus == DocumentWorkflowStatus.NONE) "Durum Etiketi Ekle"
                                        else "Durum: ${workflowStatus.label}"
                                    )
                                },
                                onClick = {
                                    showMoreMenu = false
                                    showStatusDialog = true
                                }
                            )
                            DropdownMenuItem(
                                leadingIcon = { Icon(Icons.Rounded.QuestionAnswer, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                                text = { Text("Belgeye Soru Sor") },
                                onClick = {
                                    showMoreMenu = false
                                    onOpenDocumentChat()
                                }
                            )
                            DropdownMenuItem(
                                leadingIcon = { Icon(Icons.AutoMirrored.Rounded.ReceiptLong, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                                text = { Text("Fiş / Fatura Analiz Et") },
                                onClick = {
                                    showMoreMenu = false
                                    showReceiptSheet = true
                                    onAnalyzeReceipt(currentPage?.processedPath)
                                }
                            )
                            DropdownMenuItem(
                                leadingIcon = { Icon(Icons.Rounded.ContactPhone, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                                text = { Text("Kartvizit Olarak Oku") },
                                onClick = {
                                    showMoreMenu = false
                                    currentPage?.let { onReadAsBusinessCard(it.processedPath) }
                                }
                            )
                            DropdownMenuItem(
                                leadingIcon = { Icon(Icons.Rounded.Alarm, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                                text = {
                                    Text(
                                        if (docWithPages.document.reminderAt != null) {
                                            "Hatırlatıcıyı Düzenle"
                                        } else {
                                            "Hatırlatıcı Ekle / Düzenle"
                                        }
                                    )
                                },
                                onClick = {
                                    showMoreMenu = false
                                    showReminderDialog = true
                                }
                            )
                            DropdownMenuItem(
                                leadingIcon = { Icon(Icons.Rounded.Translate, contentDescription = null) },
                                text = { Text("Belge Çevir / OCR") },
                                onClick = {
                                    showMoreMenu = false
                                    currentPage?.let(onOpenOcrForPage)
                                }
                            )
                            if (pages.size > 1) {
                                DropdownMenuItem(
                                    leadingIcon = { Icon(Icons.Rounded.TextFields, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                                    text = { Text("Tüm Sayfalarda Toplu OCR") },
                                    onClick = {
                                        showMoreMenu = false
                                        onBatchOcrDocument()
                                    }
                                )
                            }
                            DropdownMenuItem(
                                leadingIcon = { Icon(Icons.Rounded.ViewStream, contentDescription = null) },
                                text = { Text("Uzun Görsel Paylaş") },
                                onClick = {
                                    showMoreMenu = false
                                    onExportLongImage()
                                }
                            )
                            DropdownMenuItem(
                                leadingIcon = {
                                    Icon(
                                        if (docWithPages.document.isLocked) Icons.Rounded.LockOpen else Icons.Rounded.Lock,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                },
                                text = {
                                    Text(if (docWithPages.document.isLocked) "Gizli Kasadan Çıkar" else "Gizli Kasaya Taşı")
                                },
                                onClick = {
                                    showMoreMenu = false
                                    onToggleVaultLock()
                                }
                            )
                            DropdownMenuItem(
                                leadingIcon = { Icon(Icons.Rounded.NoteAlt, contentDescription = null) },
                                text = { Text("Belge Notları / OCR Metni") },
                                onClick = {
                                    showMoreMenu = false
                                    showNotesSheet = true
                                }
                            )
                            DropdownMenuItem(
                                leadingIcon = { Icon(Icons.Rounded.Tag, contentDescription = null) },
                                text = { Text("Etiketler (${docWithPages.document.tagList.size})") },
                                onClick = {
                                    showMoreMenu = false
                                    showTagsDialog = true
                                }
                            )
                            DropdownMenuItem(
                                leadingIcon = { Icon(Icons.AutoMirrored.Rounded.BrandingWatermark, contentDescription = null) },
                                text = { Text("Filigran Ekle / Düzenle") },
                                onClick = {
                                    showMoreMenu = false
                                    showWatermarkDialog = true
                                }
                            )
                            DropdownMenuItem(
                                leadingIcon = { Icon(Icons.Rounded.ContentCopy, contentDescription = null) },
                                text = { Text("Bu Sayfayı Çoğalt") },
                                onClick = {
                                    showMoreMenu = false
                                    currentPage?.let(onDuplicatePage)
                                }
                            )
                            DropdownMenuItem(
                                leadingIcon = { Icon(Icons.AutoMirrored.Rounded.MenuBook, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                                text = { Text("Çift Sayfayı İkiye Böl (Kitap)") },
                                onClick = {
                                    showMoreMenu = false
                                    currentPage?.let(onSplitBookSpreadPage)
                                }
                            )
                            DropdownMenuItem(
                                leadingIcon = { Icon(Icons.Rounded.CleaningServices, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                                text = { Text("Gölge & Kırışık Temizle") },
                                onClick = {
                                    showMoreMenu = false
                                    currentPage?.let(onCleanPageShadows)
                                }
                            )
                            DropdownMenuItem(
                                leadingIcon = { Icon(Icons.Rounded.TableChart, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                                text = { Text("Tabloyu Excel (.xlsx) Yap") },
                                onClick = {
                                    showMoreMenu = false
                                    currentPage?.let(onExtractTableFromPage)
                                }
                            )
                            DropdownMenuItem(
                                leadingIcon = { Icon(Icons.Rounded.Verified, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                                text = { Text("Resmi Damga / Tarih Ekle") },
                                onClick = {
                                    showMoreMenu = false
                                    if (currentPage != null) showOfficialStampSheet = true
                                }
                            )
                            DropdownMenuItem(
                                leadingIcon = { Icon(Icons.Rounded.PrivacyTip, contentDescription = null, tint = MaterialTheme.colorScheme.error) },
                                text = { Text("Gizli Bilgileri Otomatik Karart") },
                                onClick = {
                                    showMoreMenu = false
                                    currentPage?.let(onOpenAnnotateAutoPii)
                                }
                            )
                            DropdownMenuItem(
                                leadingIcon = { Icon(Icons.Rounded.Bolt, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                                text = { Text("Hızlı Paylaş (WhatsApp / Baskı)") },
                                onClick = {
                                    showMoreMenu = false
                                    showQuickShareSheet = true
                                }
                            )
                            DropdownMenuItem(
                                leadingIcon = { Icon(Icons.AutoMirrored.Rounded.DriveFileMove, contentDescription = null) },
                                text = { Text("Klasöre Taşı") },
                                onClick = {
                                    showMoreMenu = false
                                    showMoveFolderDialog = true
                                }
                            )
                            DropdownMenuItem(
                                leadingIcon = { Icon(Icons.Rounded.Checklist, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                                text = { Text(if (isPageSelectionMode) "Çoklu Sayfa Seçimini Kapat" else "Çoklu Sayfa Seç (Döndür / PDF / Sil)") },
                                enabled = pages.isNotEmpty(),
                                onClick = {
                                    showMoreMenu = false
                                    isPageSelectionMode = !isPageSelectionMode
                                    if (!isPageSelectionMode) selectedPageIds = emptySet()
                                }
                            )
                            DropdownMenuItem(
                                leadingIcon = { Icon(Icons.AutoMirrored.Rounded.DriveFileMove, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                                text = { Text("Bu Sayfayı Başka Belgeye Taşı / Kopyala") },
                                enabled = currentPage != null,
                                onClick = {
                                    showMoreMenu = false
                                    transferTargetPage = currentPage
                                }
                            )
                            DropdownMenuItem(
                                leadingIcon = { Icon(Icons.Rounded.Print, contentDescription = null) },
                                text = { Text("Yazdır") },
                                onClick = {
                                    showMoreMenu = false
                                    onPrintPdfAdvanced(activePdfOptions)
                                }
                            )
                            DropdownMenuItem(
                                leadingIcon = { Icon(Icons.Rounded.Download, contentDescription = null) },
                                text = { Text("PDF Dışa Aktar / Kaydet") },
                                onClick = {
                                    showMoreMenu = false
                                    showPdfExportSheet = true
                                }
                            )
                            DropdownMenuItem(
                                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                                text = { Text("Aranabilir PDF Oluştur (OCR)") },
                                onClick = {
                                    showMoreMenu = false
                                    onExportSearchablePdf()
                                }
                            )
                            DropdownMenuItem(
                                leadingIcon = { Icon(Icons.Rounded.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary) },
                                text = { Text("PDF Şifrele / Kilit Koy") },
                                onClick = {
                                    showMoreMenu = false
                                    onOpenPdfSecurity()
                                }
                            )
                            DropdownMenuItem(
                                leadingIcon = { Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                                text = { Text("Şablonla Otomatik Adlandır") },
                                onClick = {
                                    showMoreMenu = false
                                    onApplyNamingTemplate()
                                }
                            )
                            DropdownMenuItem(
                                leadingIcon = { Icon(Icons.Rounded.CalendarMonth, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                                text = { Text("Son Tarihleri Bul & Takvime Ekle") },
                                onClick = {
                                    showMoreMenu = false
                                    onExtractDeadlines(currentPage)
                                }
                            )
                            DropdownMenuItem(
                                leadingIcon = { Icon(Icons.Rounded.Collections, contentDescription = null, tint = MaterialTheme.colorScheme.secondary) },
                                text = { Text("Sayfaları Görsel Olarak Çıkar") },
                                onClick = {
                                    showMoreMenu = false
                                    onExtractImages()
                                }
                            )
                            DropdownMenuItem(
                                leadingIcon = { Icon(Icons.Rounded.Description, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                                text = { Text("Word (.docx) Dışa Aktar") },
                                onClick = {
                                    showMoreMenu = false
                                    onExportDocx()
                                }
                            )
                            DropdownMenuItem(
                                leadingIcon = { Icon(Icons.Rounded.Share, contentDescription = null) },
                                text = { Text("Bu Sayfayı Görsel Paylaş") },
                                onClick = {
                                    showMoreMenu = false
                                    currentPage?.let { onShareCurrentImage(it.processedPath) }
                                }
                            )
                            if (pages.isNotEmpty()) {
                                DropdownMenuItem(
                                    leadingIcon = { Icon(Icons.Rounded.AutoFixHigh, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                                    text = { Text(if (pages.size >= 2) "Sayfalara Filtre & Gölge Uygula" else "Filtre & Gölge Yeniden Uygula") },
                                    onClick = {
                                        showMoreMenu = false
                                        batchFilterInitialAllPages = pages.size >= 2
                                        showBatchFilterSheet = true
                                    }
                                )
                            }
                            if (pages.size >= 2) {
                                DropdownMenuItem(
                                    leadingIcon = { Icon(Icons.AutoMirrored.Rounded.CallSplit, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                                    text = { Text("Sayfa Böl / Ayır") },
                                    onClick = {
                                        showMoreMenu = false
                                        onOpenSplitPages()
                                    }
                                )
                                DropdownMenuItem(
                                    leadingIcon = { Icon(Icons.Rounded.Badge, contentDescription = null) },
                                    text = { Text("İlk 2 Sayfayı Tek A4 Yap") },
                                    onClick = {
                                        showMoreMenu = false
                                        onCombineToIdA4()
                                    }
                                )
                            }
                            if (pages.size > 1) {
                                DropdownMenuItem(
                                    leadingIcon = { Icon(Icons.Rounded.SwapVert, contentDescription = null) },
                                    text = { Text("Sayfaları Sırala") },
                                    onClick = {
                                        showMoreMenu = false
                                        showReorderSheet = true
                                    }
                                )
                            }
                            HorizontalDivider()
                            DropdownMenuItem(
                                leadingIcon = {
                                    Icon(
                                        Icons.Rounded.DeleteOutline,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.error
                                    )
                                },
                                text = { Text("Bu Sayfayı Sil", color = MaterialTheme.colorScheme.error) },
                                onClick = {
                                    showMoreMenu = false
                                    showDeletePageDialog = currentPage
                                }
                            )
                            DropdownMenuItem(
                                leadingIcon = {
                                    Icon(
                                        Icons.Rounded.DeleteOutline,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.error
                                    )
                                },
                                text = { Text("Belgeyi Sil", color = MaterialTheme.colorScheme.error) },
                                onClick = {
                                    showMoreMenu = false
                                    showDeleteDocDialog = true
                                }
                            )
                        }
                    }
                }
            )
        },
        bottomBar = {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shadowElevation = 6.dp,
                tonalElevation = 2.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 4.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    DetailActionItem(
                        icon = Icons.Rounded.AddAPhoto,
                        label = stringResource(R.string.detail_add_page),
                        onClick = { showAddSheet = true },
                        modifier = Modifier.testTag("detail_add_page_button")
                    )
                    DetailActionItem(
                        icon = Icons.Rounded.Crop,
                        label = stringResource(R.string.detail_edit),
                        onClick = { currentPage?.let(onEditPage) },
                        modifier = Modifier.testTag("detail_edit_button")
                    )
                    DetailActionItem(
                        icon = Icons.Rounded.BorderColor,
                        label = "İşaretle",
                        onClick = { currentPage?.let(onOpenAnnotatePage) },
                        modifier = Modifier.testTag("detail_annotate_button")
                    )
                    DetailActionItem(
                        icon = Icons.Rounded.Draw,
                        label = "İmza",
                        onClick = { currentPage?.let(onOpenSignaturePlacement) },
                        modifier = Modifier.testTag("detail_sign_button")
                    )
                    DetailActionItem(
                        icon = Icons.Rounded.TextFields,
                        label = "OCR",
                        tint = MaterialTheme.colorScheme.primary,
                        onClick = { currentPage?.let(onOpenOcrForPage) },
                        modifier = Modifier.testTag("detail_ocr_button")
                    )
                    DetailActionItem(
                        icon = Icons.Rounded.PictureAsPdf,
                        label = stringResource(R.string.detail_export_pdf),
                        onClick = { showPdfExportSheet = true },
                        modifier = Modifier.testTag("detail_pdf_button")
                    )
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(MaterialTheme.colorScheme.surfaceContainerLow)
        ) {
            if (workflowStatus != DocumentWorkflowStatus.NONE) {
                val statusColor = Color(workflowStatus.colorArgb)
                Surface(
                    onClick = { showStatusDialog = true },
                    color = statusColor.copy(alpha = 0.14f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("detail_status_banner")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(statusColor)
                        )
                        Text(
                            text = "Durum: ${workflowStatus.label}",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = statusColor,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = "Değiştir",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = statusColor
                        )
                    }
                }
            }
            if (checklistItems.isNotEmpty()) {
                val done = checklistItems.count { it.isDone }
                Surface(
                    onClick = { showChecklistSheet = true },
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("detail_checklist_banner")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Checklist,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "Kontrol Listesi: $done / ${checklistItems.size} tamamlandı",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = "Aç",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
            ReaderQuickToolbar(
                comfortMode = readingComfortMode,
                hasOcrText = docWithPages.document.extractedText.isNotBlank(),
                isSearchOpen = showOcrSearchBar,
                onToggleSearch = { showOcrSearchBar = !showOcrSearchBar },
                onCycleComfortMode = { readingComfortMode = readingComfortMode.next() },
                onCopyOcrText = {
                    val txt = docWithPages.document.extractedText.trim()
                    if (txt.isNotEmpty()) {
                        scope.launch {
                            safeCopyPlainText(
                                context = detailContext,
                                clipboard = clipboard,
                                label = "OCR Metni",
                                text = txt,
                                source = "Belge Detay OCR Kopyalama",
                                onSuccess = {
                                    Toast.makeText(detailContext, "OCR metni panoya kopyalandı", Toast.LENGTH_SHORT).show()
                                }
                            )
                        }
                    }
                },
                onExportOcrTxt = {
                    val txt = docWithPages.document.extractedText.trim()
                    if (txt.isNotEmpty()) {
                        scope.launch {
                            val file = withContext(Dispatchers.IO) {
                                runCatching {
                                    com.example.scanner.DocumentToolsUtils.saveTextFile(
                                        context = detailContext,
                                        title = docWithPages.document.title.ifBlank { "Belge_OCR" },
                                        content = txt
                                    )
                                }.getOrNull()
                            }
                            if (file != null) {
                                com.example.scanner.PdfExporter.shareFile(
                                    context = detailContext,
                                    file = file,
                                    mimeType = "text/plain",
                                    chooserTitle = "OCR Metnini TXT Olarak Paylaş"
                                )
                            } else {
                                Toast.makeText(detailContext, "TXT dosyası oluşturulamadı", Toast.LENGTH_SHORT).show()
                            }
                        }
                    }
                },
                onOpenPageOcr = currentPage?.let { page -> { onOpenOcrForPage(page) } },
                onOpenAnnotatePage = currentPage?.let { page -> { onOpenAnnotatePage(page) } },
                isTextSelectActive = isInlineTextSelectMode,
                onToggleTextSelect = {
                    isInlineTextSelectMode = !isInlineTextSelectMode
                    if (isInlineTextSelectMode) {
                        isPageSelectionMode = false
                    }
                },
                onOpenFullscreenReader = {
                    if (pages.isNotEmpty()) {
                        readerPageIndex = currentPageIndex.coerceIn(0, pages.lastIndex)
                    }
                }
            )
            val inlinePlainTextsByPageId = pages.mapNotNull { page ->
                inlineOcrCacheByPageKey["${page.id}_${page.processedPath}"]?.layer?.plainText?.let { page.id to it }
            }.toMap()
            val detailPageOcrHits = findCrossPageOcrHits(
                pages = pages,
                docExtractedText = docWithPages.document.extractedText,
                perPagePlainTexts = inlinePlainTextsByPageId,
                query = ocrSearchQuery
            )
            var activeOcrPageHitIndex by remember(ocrSearchQuery, detailPageOcrHits.size) { mutableIntStateOf(0) }
            LaunchedEffect(currentPageIndex, detailPageOcrHits) {
                val matchingIdx = detailPageOcrHits.indexOfFirst { it.pageIndex == currentPageIndex }
                if (matchingIdx >= 0) {
                    activeOcrPageHitIndex = matchingIdx
                }
            }
            AnimatedVisibility(
                visible = showOcrSearchBar,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                DocumentOcrSearchPanel(
                    extractedText = docWithPages.document.extractedText,
                    query = ocrSearchQuery,
                    onQueryChange = { ocrSearchQuery = it },
                    onClose = { showOcrSearchBar = false },
                    onRunBatchOcr = onBatchOcrDocument,
                    onOpenNotesEditor = { showNotesSheet = true },
                    pageHits = detailPageOcrHits,
                    activePageHitIndex = activeOcrPageHitIndex,
                    onSelectPageHit = { nextHitIdx ->
                        if (detailPageOcrHits.isNotEmpty()) {
                            val safeIdx = nextHitIdx.coerceIn(0, detailPageOcrHits.lastIndex)
                            activeOcrPageHitIndex = safeIdx
                            val hit = detailPageOcrHits[safeIdx]
                            val targetPageId = pages.getOrNull(hit.pageIndex)?.id
                            if (showBookmarkedOnly && targetPageId != null && targetPageId !in validBookmarkedIds) {
                                showBookmarkedOnly = false
                            }
                            scope.launch {
                                listState.animateScrollToItem(hit.pageIndex.coerceIn(0, (pages.size - 1).coerceAtLeast(0)))
                            }
                        }
                    }
                )
            }
            Surface(
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("detail_page_jump_strip")
            ) {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    item(key = "quick_multi_page_select") {
                        FilterChip(
                            selected = isPageSelectionMode,
                            onClick = {
                                isPageSelectionMode = !isPageSelectionMode
                                if (!isPageSelectionMode) {
                                    selectedPageIds = emptySet()
                                } else if (selectedPageIds.isEmpty() && currentPage != null) {
                                    selectedPageIds = setOf(currentPage.id)
                                }
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Rounded.Checklist,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            label = {
                                Text(
                                    text = if (isPageSelectionMode) "Seçim (${selectedPageIds.size})" else "Çoklu Seç",
                                    style = MaterialTheme.typography.labelSmall
                                )
                            },
                            modifier = Modifier.testTag("detail_quick_page_select_chip")
                        )
                    }
                    item(key = "quick_ocr_search") {
                        FilterChip(
                            selected = showOcrSearchBar,
                            onClick = { showOcrSearchBar = !showOcrSearchBar },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Rounded.Search,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            label = {
                                Text(
                                    text = "OCR Ara",
                                    style = MaterialTheme.typography.labelSmall
                                )
                            },
                            modifier = Modifier.testTag("detail_quick_ocr_search_chip")
                        )
                    }
                    item(key = "quick_inline_ocr_refresh") {
                        FilterChip(
                            selected = false,
                            enabled = currentPage != null && !isInlineOcrBusy,
                            onClick = { currentPage?.let(onRunInlinePageOcr) },
                            leadingIcon = {
                                if (isInlineOcrBusy) {
                                    CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(14.dp))
                                } else {
                                    Icon(
                                        imageVector = Icons.Rounded.TextFields,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            },
                            label = {
                                Text(
                                    text = if (isInlineOcrBusy) "OCR Okunuyor…" else "Hızlı OCR Yenile",
                                    style = MaterialTheme.typography.labelSmall
                                )
                            },
                            modifier = Modifier.testTag("detail_quick_inline_ocr_chip")
                        )
                    }
                    item(key = "quick_default_pdf_share") {
                        Surface(
                            onClick = { onSharePdfAdvanced(activePdfOptions) },
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.primaryContainer,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("detail_quick_default_pdf_share_chip")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.PictureAsPdf,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    "Hızlı PDF Paylaş",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                        }
                    }
                    item(key = "quick_metadata_shortcut") {
                        Surface(
                            onClick = { showQuickMetadataDialog = true },
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("detail_quick_metadata_chip")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    Icons.AutoMirrored.Rounded.Label,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    "Kategori • Etiket • Not",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                            }
                        }
                    }
                    item(key = "quick_quiz_shortcut") {
                        Surface(
                            onClick = { onGenerateStudyPack(currentPage) },
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.35f)),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("detail_quick_quiz_shortcut")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(Icons.Rounded.School, contentDescription = null, tint = MaterialTheme.colorScheme.onSecondaryContainer, modifier = Modifier.size(16.dp))
                                Text("Quiz", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSecondaryContainer)
                            }
                        }
                    }
                    item(key = "quick_compare_shortcut") {
                        Surface(
                            onClick = onCompareDocument,
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("detail_quick_compare_shortcut")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.CompareArrows, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                                Text("Karşılaştır", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                    if (validBookmarkedIds.isNotEmpty()) {
                        item(key = "bm_filter_toggle") {
                            FilterChip(
                                selected = showBookmarkedOnly,
                                onClick = { showBookmarkedOnly = !showBookmarkedOnly },
                                label = { Text("Yer İmleri (${validBookmarkedIds.size})") },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = if (showBookmarkedOnly) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                                            contentDescription = null,
                                            tint = FavoriteGold,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    },
                                    modifier = Modifier.testTag("detail_bookmark_filter_chip")
                                )
                            }
                            item(key = "bm_export_pdf") {
                                Surface(
                                    onClick = onExportBookmarkedPdf,
                                    shape = RoundedCornerShape(10.dp),
                                    color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.65f),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.45f)),
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("detail_export_bookmarked_pdf_button")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.PictureAsPdf,
                                            contentDescription = "Yer imli sayfaları PDF yap",
                                            tint = MaterialTheme.colorScheme.onTertiaryContainer,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(
                                            text = "Yer İmli PDF",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onTertiaryContainer
                                        )
                                    }
                                }
                            }
                        }
                        val jumpList = if (showBookmarkedOnly) {
                            pages.mapIndexedNotNull { idx, p ->
                                if (p.id in validBookmarkedIds) idx to p else null
                            }
                        } else {
                            pages.mapIndexed { idx, p -> idx to p }
                        }
                        items(jumpList, key = { "jump_${it.second.id}" }) { (origIdx, page) ->
                            val isCurrent = origIdx == currentPageIndex
                            val isBookmarked = page.id in validBookmarkedIds
                            Surface(
                                onClick = {
                                    scope.launch {
                                        if (showBookmarkedOnly) {
                                            val filteredIdx = jumpList.indexOfFirst { it.second.id == page.id }
                                            if (filteredIdx >= 0) listState.animateScrollToItem(filteredIdx)
                                        } else {
                                            listState.animateScrollToItem(origIdx)
                                        }
                                    }
                                },
                                shape = RoundedCornerShape(10.dp),
                                color = when {
                                    isCurrent -> MaterialTheme.colorScheme.primary
                                    isBookmarked -> MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.6f)
                                    else -> MaterialTheme.colorScheme.surfaceContainerLow
                                },
                                border = BorderStroke(
                                    1.dp,
                                    when {
                                        isCurrent -> MaterialTheme.colorScheme.primary
                                        isBookmarked -> MaterialTheme.colorScheme.tertiary.copy(alpha = 0.55f)
                                        else -> MaterialTheme.colorScheme.outlineVariant
                                    }
                                ),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("detail_jump_page_${origIdx + 1}")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = "${origIdx + 1}",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = if (isCurrent || isBookmarked) FontWeight.Bold else FontWeight.Medium,
                                        color = when {
                                            isCurrent -> MaterialTheme.colorScheme.onPrimary
                                            isBookmarked -> MaterialTheme.colorScheme.onTertiaryContainer
                                            else -> MaterialTheme.colorScheme.onSurface
                                        }
                                    )
                                    if (isBookmarked) {
                                        Icon(
                                            imageVector = Icons.Rounded.Bookmark,
                                            contentDescription = "Yer imi",
                                            tint = if (isCurrent) MaterialTheme.colorScheme.onPrimary else FavoriteGold,
                                            modifier = Modifier.size(12.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
            // Continuous Vertical PDF/Word-Style Document Reader (+ Two-Pane Inspector on Tablets >= 840dp)
            val displayedPages = remember(pages, validBookmarkedIds, showBookmarkedOnly) {
                if (showBookmarkedOnly) pages.mapIndexedNotNull { idx, p -> if (p.id in validBookmarkedIds) idx to p else null }
                else pages.mapIndexed { idx, p -> idx to p }
            }
            BoxWithConstraints(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                val useTwoPane = shouldUseTwoPaneDetailLayout(maxWidth.value.toInt())
                Row(modifier = Modifier.fillMaxSize()) {
                    Box(
                        modifier = Modifier
                            .weight(1.45f)
                            .fillMaxHeight()
                    ) {
                        LazyColumn(
                            state = listState,
                            userScrollEnabled = zoomedInlinePageIds.isEmpty() && !isInlineTextSelectMode,
                            contentPadding = PaddingValues(
                                start = 14.dp,
                                end = 14.dp,
                                top = 14.dp,
                                bottom = if (isPageSelectionMode || isInlineTextSelectMode) 128.dp else 14.dp
                            ),
                            verticalArrangement = Arrangement.spacedBy(16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .fillMaxSize()
                                .testTag("vertical_document_reader")
                        ) {
                            itemsIndexed(displayedPages, key = { _, pair -> pair.second.id }) { _, (origIdx, page) ->
                                val isSelected = page.id in selectedPageIds
                                val pageOcrKey = "${page.id}_${page.processedPath}"
                                val pageOcrResult = inlineOcrCacheByPageKey[pageOcrKey]
                                val pageSelectableLines = remember(pageOcrResult) {
                                    buildViewerSelectableLines(pageOcrResult?.layer?.blocks.orEmpty())
                                }
                                val pageSearchMatches = remember(pageSelectableLines, ocrSearchQuery) {
                                    findMatchingLineIndices(pageSelectableLines, ocrSearchQuery)
                                }
                                VerticalDocumentPageCard(
                                    page = page,
                                    pageNumber = origIdx + 1,
                                    totalPages = pages.size,
                                    isFocused = origIdx == currentPageIndex,
                                    isBookmarked = page.id in validBookmarkedIds,
                                    isSelectionMode = isPageSelectionMode,
                                    isSelected = isSelected,
                                    isTextSelectMode = isInlineTextSelectMode && !isPageSelectionMode,
                                    selectableLines = pageSelectableLines,
                                    selectedLineIndices = inlineSelectedLinesByPageId[page.id].orEmpty(),
                                    searchMatchedLineIndices = pageSearchMatches,
                                    onToggleTextLine = { lineIdx ->
                                        val cur = inlineSelectedLinesByPageId[page.id].orEmpty()
                                        inlineSelectedLinesByPageId[page.id] = if (lineIdx in cur) cur - lineIdx else cur + lineIdx
                                    },
                                    onSelectTextLineRange = { range ->
                                        inlineSelectedLinesByPageId[page.id] = range
                                    },
                                    onLongPressSelectText = { hitIdx ->
                                        isInlineTextSelectMode = true
                                        inlineSelectedLinesByPageId[page.id] = setOf(hitIdx)
                                    },
                                    watermarkText = docWithPages.document.watermarkText,
                                    comfortMode = readingComfortMode,
                                    previewFilter = quickPreviewFilters[page.id],
                                    previewAdjustments = quickPreviewAdjustments[page.id] ?: RealTimeFilterAdjustments(),
                                    compareEnabled = page.id in comparePageIds,
                                    splitRatio = splitCompareRatios[page.id] ?: 0.5f,
                                    onSplitRatioChange = { next ->
                                        splitCompareRatios = splitCompareRatios + (page.id to next)
                                    },
                                    onZoomClick = {
                                        if (isPageSelectionMode) {
                                            selectedPageIds = if (isSelected) selectedPageIds - page.id else selectedPageIds + page.id
                                        } else {
                                            readerPageIndex = origIdx
                                        }
                                    },
                                    onInlineZoomChanged = { zoomed ->
                                        zoomedInlinePageIds = if (zoomed) {
                                            zoomedInlinePageIds + page.id
                                        } else {
                                            zoomedInlinePageIds - page.id
                                        }
                                    },
                                    onLongClick = {
                                        if (!isPageSelectionMode) {
                                            isPageSelectionMode = true
                                            selectedPageIds = setOf(page.id)
                                        } else {
                                            selectedPageIds = if (isSelected) selectedPageIds - page.id else selectedPageIds + page.id
                                        }
                                    },
                                    onAnnotateClick = { onOpenAnnotatePage(page) },
                                    onEditClick = { onEditPage(page) },
                                    onToggleBookmark = { onTogglePageBookmark(page.id) }
                                )
                            }
                            item(key = "doc_end_footer") {
                                val relatedMatches = remember(docWithPages.document.id, allDocuments) {
                                    RelatedDocumentsHelper.findRelated(docWithPages, allDocuments)
                                }
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 4.dp, bottom = 12.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Text(
                                        text = "Belge sonu • Toplam ${pages.size} sayfa",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    if (!useTwoPane && relatedMatches.isNotEmpty()) {
                                        Column(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                modifier = Modifier.padding(horizontal = 2.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.AutoAwesome,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                Text(
                                                    text = "İlişkili Belgeler",
                                                    style = MaterialTheme.typography.titleSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    color = MaterialTheme.colorScheme.onSurface
                                                )
                                            }
                                            LazyRow(
                                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .testTag("related_documents_strip")
                                            ) {
                                                items(relatedMatches, key = { it.docWithPages.document.id }) { match ->
                                                    val relDoc = match.docWithPages
                                                    val thumbContext = LocalContext.current
                                                    val thumbPath by produceState<String?>(
                                                        initialValue = null,
                                                        relDoc.coverPath
                                                    ) {
                                                        value = relDoc.coverPath?.let { path ->
                                                            withContext(Dispatchers.IO) {
                                                                VaultSecurityManager.resolveReadablePath(thumbContext, path)
                                                            }
                                                        }
                                                    }
                                                    Surface(
                                                        onClick = { onOpenRelatedDocument(relDoc.document.id) },
                                                        shape = RoundedCornerShape(14.dp),
                                                        color = MaterialTheme.colorScheme.surface,
                                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                                        modifier = Modifier
                                                            .width(216.dp)
                                                            .testTag("related_doc_card_${relDoc.document.id}")
                                                    ) {
                                                        Row(
                                                            modifier = Modifier.padding(10.dp),
                                                            verticalAlignment = Alignment.CenterVertically,
                                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                                        ) {
                                                            if (thumbPath != null) {
                                                                AsyncImage(
                                                                    model = File(thumbPath!!),
                                                                    contentDescription = relDoc.document.title,
                                                                    contentScale = ContentScale.Crop,
                                                                    modifier = Modifier
                                                                        .size(width = 40.dp, height = 52.dp)
                                                                        .clip(RoundedCornerShape(8.dp))
                                                                        .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                                                                )
                                                            } else {
                                                                Box(
                                                                    modifier = Modifier
                                                                        .size(width = 40.dp, height = 52.dp)
                                                                        .clip(RoundedCornerShape(8.dp))
                                                                        .background(MaterialTheme.colorScheme.primaryContainer),
                                                                    contentAlignment = Alignment.Center
                                                                ) {
                                                                    Icon(
                                                                        imageVector = Icons.Rounded.Description,
                                                                        contentDescription = null,
                                                                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                                                        modifier = Modifier.size(20.dp)
                                                                    )
                                                                }
                                                            }
                                                            Column(
                                                                modifier = Modifier.weight(1f),
                                                                verticalArrangement = Arrangement.spacedBy(2.dp)
                                                            ) {
                                                                Text(
                                                                    text = relDoc.document.title,
                                                                    style = MaterialTheme.typography.labelLarge,
                                                                    fontWeight = FontWeight.SemiBold,
                                                                    maxLines = 1,
                                                                    overflow = TextOverflow.Ellipsis
                                                                )
                                                                Text(
                                                                    text = match.reason,
                                                                    style = MaterialTheme.typography.labelSmall,
                                                                    color = MaterialTheme.colorScheme.primary,
                                                                    maxLines = 1,
                                                                    overflow = TextOverflow.Ellipsis
                                                                )
                                                                Text(
                                                                    text = "${relDoc.pages.size} sayfa",
                                                                    style = MaterialTheme.typography.labelSmall,
                                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                                )
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // Floating Page Counter Pill (PDF reader style)
                        if (pages.size > 1) {
                            Surface(
                                color = MaterialTheme.colorScheme.inverseSurface.copy(alpha = 0.84f),
                                shape = RoundedCornerShape(20.dp),
                                shadowElevation = 3.dp,
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(top = 12.dp, end = 16.dp)
                            ) {
                                Text(
                                    text = "${currentPageIndex + 1} / ${pages.size}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.inverseOnSurface,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                        }

                        if (isPageSelectionMode) {
                            DetailBatchPageToolbar(
                                selectedCount = selectedPageIds.size,
                                totalPages = pages.size,
                                onSelectAllToggle = {
                                    selectedPageIds = if (selectedPageIds.size == pages.size) {
                                        emptySet()
                                    } else {
                                        pages.map { it.id }.toSet()
                                    }
                                },
                                onRotateSelected = {
                                    val chosen = pages.filter { it.id in selectedPageIds }
                                    if (chosen.isNotEmpty()) {
                                        onRotatePagesBatch(chosen)
                                        isPageSelectionMode = false
                                        selectedPageIds = emptySet()
                                    }
                                },
                                onShareSelectedPdf = {
                                    val orderedIds = pages.filter { it.id in selectedPageIds }.map { it.id }
                                    if (orderedIds.isNotEmpty()) {
                                        onExportSelectedPagesPdf(orderedIds)
                                        isPageSelectionMode = false
                                        selectedPageIds = emptySet()
                                    }
                                },
                                onSplitSelectedPages = {
                                    if (selectedPageIds.size in 1 until pages.size) {
                                        showBatchSplitDialog = true
                                    }
                                },
                                onDeleteSelected = {
                                    if (selectedPageIds.isNotEmpty()) {
                                        showBatchDeletePagesConfirm = true
                                    }
                                },
                                onClose = {
                                    isPageSelectionMode = false
                                    selectedPageIds = emptySet()
                                },
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .padding(horizontal = 12.dp, vertical = 10.dp)
                            )
                        }

                        val inlineActivePage = pages.getOrNull(currentPageIndex)
                        val inlineActiveKey = inlineActivePage?.let { "${it.id}_${it.processedPath}" }
                        val inlineActiveOcr = inlineActiveKey?.let { inlineOcrCacheByPageKey[it] }
                        val inlineActiveLines = remember(inlineActiveOcr) {
                            buildViewerSelectableLines(inlineActiveOcr?.layer?.blocks.orEmpty())
                        }
                        val inlineActiveSelected = inlineActivePage?.let { inlineSelectedLinesByPageId[it.id] }.orEmpty()
                        val inlineDetectedEntities = remember(inlineActiveLines, inlineActiveSelected) {
                            val entitySourceText = if (inlineActiveSelected.isNotEmpty()) {
                                formatSelectedLinesForCopy(inlineActiveLines, inlineActiveSelected)
                            } else {
                                inlineActiveLines.joinToString("\n") { it.text }
                            }
                            extractViewerEntities(entitySourceText)
                        }
                        val isInlineExtractingActive = inlineActiveKey != null && inlineExtractingKeys[inlineActiveKey] == true
                        ViewerTextSelectionActionBar(
                            visible = isInlineTextSelectMode && !isPageSelectionMode,
                            isExtracting = isInlineExtractingActive,
                            totalLineCount = inlineActiveLines.size,
                            selectedLineCount = inlineActiveSelected.size,
                            detectedEntities = inlineDetectedEntities,
                            onCopySelected = {
                                val textToCopy = formatSelectedLinesForCopy(
                                    lines = inlineActiveLines,
                                    selectedIndices = inlineActiveSelected
                                )
                                if (textToCopy.isNotBlank()) {
                                    scope.launch {
                                        safeCopyPlainText(
                                            context = detailContext,
                                            clipboard = clipboard,
                                            label = "Seçilen Belge Metni",
                                            text = textToCopy,
                                            source = "Belge Görüntüleyici Metin Seçimi",
                                            onSuccess = {
                                                Toast.makeText(detailContext, "Seçilen metin panoya kopyalandı", Toast.LENGTH_SHORT).show()
                                            }
                                        )
                                    }
                                }
                            },
                            onSelectAll = {
                                val targetId = inlineActivePage?.id ?: return@ViewerTextSelectionActionBar
                                inlineSelectedLinesByPageId[targetId] = inlineActiveLines.map { it.index }.toSet()
                            },
                            onClearOrClose = {
                                val targetId = inlineActivePage?.id
                                if (targetId != null && inlineActiveSelected.isNotEmpty()) {
                                    inlineSelectedLinesByPageId.remove(targetId)
                                } else {
                                    isInlineTextSelectMode = false
                                }
                            },
                            darkHud = false,
                            testTagPrefix = "detail_text_select",
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(horizontal = 12.dp, vertical = 10.dp)
                        )
                    }

                    if (useTwoPane) {
                        DetailInspectorSidePane(
                            docWithPages = docWithPages,
                            currentPage = currentPage,
                            currentPageIndex = currentPageIndex,
                            workflowStatus = workflowStatus,
                            isInlineOcrBusy = isInlineOcrBusy,
                            isBookmarked = currentPage?.id in validBookmarkedIds,
                            allDocuments = allDocuments,
                            onToggleBookmark = { currentPage?.let { onTogglePageBookmark(it.id) } },
                            onRunInlinePageOcr = onRunInlinePageOcr,
                            onCopyOcrText = {
                                val txt = docWithPages.document.extractedText.trim()
                                if (txt.isNotEmpty()) {
                                    scope.launch {
                                        safeCopyPlainText(
                                            context = detailContext,
                                            clipboard = clipboard,
                                            label = "OCR Metni",
                                            text = txt,
                                            source = "Belge Okuyucu OCR Kopyalama",
                                            onSuccess = {
                                                Toast.makeText(detailContext, "OCR metni panoya kopyalandı", Toast.LENGTH_SHORT).show()
                                            }
                                        )
                                    }
                                }
                            },
                            onToggleOcrSearch = { showOcrSearchBar = true },
                            onRotatePage = onRotatePage,
                            onEditPage = onEditPage,
                            onAnnotatePage = onOpenAnnotatePage,
                            onSignPage = onOpenSignaturePlacement,
                            onCleanShadows = onCleanPageShadows,
                            onOpenNotesSheet = { showNotesSheet = true },
                            onOpenMetadataDialog = { showQuickMetadataDialog = true },
                            onOpenRelatedDocument = onOpenRelatedDocument,
                            modifier = Modifier
                                .weight(1f)
                                .widthIn(min = 300.dp, max = 400.dp)
                        )
                    }
                }
            }

            // Real-time GPU Enhancement Filter Strip + Inline Active-Page Management Strip + Thumbnail Quick-Jump Strip
            if (pages.isNotEmpty()) {
                val stripListState = rememberLazyListState()
                LaunchedEffect(currentPageIndex) {
                    if (currentPageIndex in pages.indices) {
                        stripListState.animateScrollToItem((currentPageIndex - 1).coerceAtLeast(0))
                    }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                val activeDetailPage = currentPage
                val activeSavedFilter = parseScanFilterName(activeDetailPage?.filterName)
                val activePreviewFilter = activeDetailPage?.let { quickPreviewFilters[it.id] }
                val activeAdjustments = activeDetailPage?.let { quickPreviewAdjustments[it.id] } ?: RealTimeFilterAdjustments()
                val activeSelectedFilter = activePreviewFilter ?: activeSavedFilter
                val activeHasPendingChange = (activePreviewFilter != null && activePreviewFilter != activeSavedFilter) || !activeAdjustments.isDefault
                val activeThumbPath by produceState<String?>(initialValue = null, activeDetailPage?.processedPath) {
                    val path = activeDetailPage?.processedPath
                    value = if (path != null) {
                        withContext(Dispatchers.IO) {
                            VaultSecurityManager.resolveReadablePath(detailContext, path)
                        }
                    } else null
                }
                val validPageIds = remember(pages) { pages.map { it.id }.toSet() }
                val canUndoFilter = lastCommittedFilterUndo?.isValidFor(docWithPages.document.id, validPageIds) == true
                val handleCommitFilter: (ScanFilter, RealTimeFilterAdjustments, Long?) -> Unit = { chosen, adj, targetPageId ->
                    val prevMap = if (targetPageId != null) {
                        pages.firstOrNull { it.id == targetPageId }?.let {
                            mapOf(
                                it.id to SavedPageFilterState(
                                    filter = parseScanFilterName(it.filterName),
                                    brightness = it.brightness,
                                    contrast = it.contrast
                                )
                            )
                        }.orEmpty()
                    } else {
                        pages.associate {
                            it.id to SavedPageFilterState(
                                filter = parseScanFilterName(it.filterName),
                                brightness = it.brightness,
                                contrast = it.contrast
                            )
                        }
                    }
                    lastCommittedFilterUndo = FilterUndoSnapshot(
                        documentId = docWithPages.document.id,
                        targetPageId = targetPageId,
                        previousStateByPageId = prevMap
                    )
                    if (targetPageId != null) {
                        quickPreviewFilters = quickPreviewFilters - targetPageId
                        quickPreviewAdjustments = quickPreviewAdjustments - targetPageId
                        comparePageIds = comparePageIds - targetPageId
                    } else {
                        quickPreviewFilters = emptyMap()
                        quickPreviewAdjustments = emptyMap()
                        comparePageIds = emptySet()
                    }
                    val safeAdj = adj.clamped()
                    onApplyFilterToAllPages(
                        chosen,
                        safeAdj.brightness,
                        safeAdj.contrast,
                        shouldEnableShadowCleanupForQuickFilter(chosen),
                        1f,
                        safeAdj.thresholdBias,
                        targetPageId
                    )
                }
                val handleUndoLastFilter: () -> Unit = {
                    val snapshot = lastCommittedFilterUndo
                    if (snapshot != null && snapshot.isValidFor(docWithPages.document.id, validPageIds)) {
                        lastCommittedFilterUndo = null
                        val entriesToRestore = snapshot.entriesFor(validPageIds)
                        if (entriesToRestore.isNotEmpty()) {
                            onRestorePageFilterSnapshots(entriesToRestore)
                        }
                    }
                }
                if (activeDetailPage != null && !isPageSelectionMode) {
                    RealTimeFilterStrip(
                        selectedFilter = activeSelectedFilter,
                        onSelectFilter = { chosen ->
                            quickPreviewFilters = if (chosen == activeSavedFilter) {
                                quickPreviewFilters - activeDetailPage.id
                            } else {
                                quickPreviewFilters + (activeDetailPage.id to chosen)
                            }
                        },
                        thumbnailPath = activeThumbPath,
                        adjustments = activeAdjustments,
                        showAdjustmentsPanel = showQuickSlidersPanel,
                        onToggleAdjustmentsPanel = { showQuickSlidersPanel = !showQuickSlidersPanel },
                        onAdjustmentsChange = { next ->
                            quickPreviewAdjustments = if (next.isDefault) {
                                quickPreviewAdjustments - activeDetailPage.id
                            } else {
                                quickPreviewAdjustments + (activeDetailPage.id to next)
                            }
                        },
                        compareEnabled = activeDetailPage.id in comparePageIds,
                        onToggleCompare = {
                            comparePageIds = if (activeDetailPage.id in comparePageIds) {
                                comparePageIds - activeDetailPage.id
                            } else {
                                comparePageIds + activeDetailPage.id
                            }
                        },
                        hasPendingChange = activeHasPendingChange,
                        totalPageCount = pages.size,
                        isApplying = isApplyingFilter,
                        applyingProgressLabel = filterProgressLabel,
                        canUndoLastFilter = canUndoFilter,
                        onUndoLastFilter = handleUndoLastFilter,
                        onApplyCurrentPage = {
                            handleCommitFilter(activeSelectedFilter, activeAdjustments, activeDetailPage.id)
                        },
                        onApplyAllPages = if (pages.size > 1) {
                            { handleCommitFilter(activeSelectedFilter, activeAdjustments, null) }
                        } else null,
                        onResetPreview = {
                            quickPreviewFilters = quickPreviewFilters - activeDetailPage.id
                            quickPreviewAdjustments = quickPreviewAdjustments - activeDetailPage.id
                            comparePageIds = comparePageIds - activeDetailPage.id
                        },
                        onOpenAdvanced = {
                            batchFilterInitialAllPages = false
                            showBatchFilterSheet = true
                        },
                        customPresets = settings.customEnhancePresets,
                        onApplyCustomPreset = { preset ->
                            val presetFilter = preset.filter
                            val presetAdj = RealTimeFilterAdjustments(
                                brightness = preset.brightness,
                                contrast = preset.contrast,
                                thresholdBias = preset.thresholdBias
                            ).clamped()
                            quickPreviewFilters = if (presetFilter == activeSavedFilter) {
                                quickPreviewFilters - activeDetailPage.id
                            } else {
                                quickPreviewFilters + (activeDetailPage.id to presetFilter)
                            }
                            quickPreviewAdjustments = if (presetAdj.isDefault) {
                                quickPreviewAdjustments - activeDetailPage.id
                            } else {
                                quickPreviewAdjustments + (activeDetailPage.id to presetAdj)
                            }
                        },
                        onSaveCustomPreset = { name, filter, adj ->
                            val safeAdj = adj.clamped()
                            onSaveCustomPreset(
                                name,
                                filter,
                                safeAdj.brightness,
                                safeAdj.contrast,
                                shouldEnableShadowCleanupForQuickFilter(filter),
                                safeAdj.thresholdBias
                            )
                        },
                        testTagPrefix = "detail_realtime_filter"
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.surface)
                        .padding(horizontal = 8.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (pages.size > 1) {
                            IconButton(
                                onClick = {
                                    if (currentPageIndex > 0) {
                                        val target = currentPageIndex - 1
                                        onMovePage(currentPageIndex, target)
                                        scope.launch { listState.animateScrollToItem(target) }
                                    }
                                },
                                enabled = currentPageIndex > 0,
                                modifier = Modifier.testTag("detail_page_move_prev_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ArrowUpward,
                                    contentDescription = "Sayfayı öne taşı",
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            IconButton(
                                onClick = {
                                    if (currentPageIndex < pages.lastIndex) {
                                        val target = currentPageIndex + 1
                                        onMovePage(currentPageIndex, target)
                                        scope.launch { listState.animateScrollToItem(target) }
                                    }
                                },
                                enabled = currentPageIndex < pages.lastIndex,
                                modifier = Modifier.testTag("detail_page_move_next_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ArrowDownward,
                                    contentDescription = "Sayfayı arkaya taşı",
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        Text(
                            text = "Sayfa ${currentPageIndex + 1}/${pages.size}",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(start = if (pages.size > 1) 0.dp else 8.dp)
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = {
                                batchFilterInitialAllPages = false
                                showBatchFilterSheet = true
                            },
                            modifier = Modifier.testTag("detail_page_filter_inline_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoFixHigh,
                                contentDescription = "Filtre ve gölge uygula",
                                modifier = Modifier.size(19.dp)
                            )
                        }
                        IconButton(
                            onClick = { currentPage?.let(onOpenOcrForPage) },
                            modifier = Modifier.testTag("detail_page_ocr_inline_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.TextFields,
                                contentDescription = "Bu sayfayı OCR ile oku",
                                modifier = Modifier.size(19.dp)
                            )
                        }
                        IconButton(
                            onClick = { currentPage?.let(onRotatePage) },
                            modifier = Modifier.testTag("detail_page_rotate_inline_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.RotateRight,
                                contentDescription = "Bu sayfayı 90° döndür",
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        IconButton(
                            onClick = { currentPage?.let(onDuplicatePage) },
                            modifier = Modifier.testTag("detail_page_duplicate_inline_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ContentCopy,
                                contentDescription = "Bu sayfayı çoğalt",
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        IconButton(
                            onClick = { transferTargetPage = currentPage },
                            modifier = Modifier.testTag("detail_page_transfer_inline_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.DriveFileMove,
                                contentDescription = "Sayfayı başka belgeye taşı veya kopyala",
                                modifier = Modifier.size(19.dp)
                            )
                        }
                        if (pages.size > 1) {
                            IconButton(
                                onClick = { showReorderSheet = true },
                                modifier = Modifier.testTag("detail_page_reorder_inline_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.SwapVert,
                                    contentDescription = "Sayfa sırasını düzenle",
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                        IconButton(
                            onClick = { currentPage?.let { showDeletePageDialog = it } },
                            modifier = Modifier.testTag("detail_page_delete_inline_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = "Bu sayfayı sil",
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }
                }
                if (pages.size > 1) {
                    LazyRow(
                        state = stripListState,
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(MaterialTheme.colorScheme.surface)
                            .testTag("detail_thumbnail_strip")
                    ) {
                    itemsIndexed(pages, key = { _, p -> p.id }) { idx, p ->
                        val isActive = idx == currentPageIndex
                        Box(
                            modifier = Modifier
                                .size(width = 48.dp, height = 64.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .border(
                                    width = if (isActive) 2.5.dp else 1.dp,
                                    color = if (isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                                    shape = RoundedCornerShape(8.dp)
                                )
                                .clickable {
                                    scope.launch { listState.animateScrollToItem(idx) }
                                }
                                .testTag("thumbnail_page_${idx + 1}")
                        ) {
                            val stripContext = LocalContext.current
                            val stripPath by produceState<String?>(initialValue = null, p.processedPath) {
                                value = withContext(Dispatchers.IO) {
                                    VaultSecurityManager.resolveReadablePath(stripContext, p.processedPath)
                                }
                            }
                            if (stripPath != null) {
                                AsyncImage(
                                    model = File(stripPath!!),
                                    contentDescription = "Sayfa ${idx + 1}",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                            Surface(
                                color = if (isActive) MaterialTheme.colorScheme.primary else Color.Black.copy(alpha = 0.65f),
                                shape = RoundedCornerShape(4.dp),
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .padding(2.dp)
                            ) {
                                Text(
                                    text = "${idx + 1}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 4.dp)
                                )
                            }
                        }
                    }
                    }
                }
            }
        }
    }

    // Full-screen swipeable multi-page reader with pinch-to-zoom, reading comfort filter & OCR drawer
    readerPageIndex?.let { startIdx ->
        val validPageIds = remember(pages) { pages.map { it.id }.toSet() }
        val canUndoFilter = lastCommittedFilterUndo?.isValidFor(docWithPages.document.id, validPageIds) == true
        FullscreenSwipeReaderDialog(
            pages = pages,
            initialPageIndex = startIdx,
            extractedText = docWithPages.document.extractedText,
            initialComfortMode = readingComfortMode,
            onComfortModeChange = { readingComfortMode = it },
            searchQuery = ocrSearchQuery,
            previewFilters = quickPreviewFilters,
            previewAdjustments = quickPreviewAdjustments,
            onPreviewFilterChange = { pageId, filter ->
                quickPreviewFilters = if (filter == null) {
                    quickPreviewFilters - pageId
                } else {
                    quickPreviewFilters + (pageId to filter)
                }
            },
            onPreviewAdjustmentsChange = { pageId, adj ->
                quickPreviewAdjustments = if (adj == null || adj.isDefault) {
                    quickPreviewAdjustments - pageId
                } else {
                    quickPreviewAdjustments + (pageId to adj)
                }
            },
            onCommitFilter = { filter, adj, targetPageId ->
                val prevMap = if (targetPageId != null) {
                    pages.firstOrNull { it.id == targetPageId }?.let {
                        mapOf(
                            it.id to SavedPageFilterState(
                                filter = parseScanFilterName(it.filterName),
                                brightness = it.brightness,
                                contrast = it.contrast
                            )
                        )
                    }.orEmpty()
                } else {
                    pages.associate {
                        it.id to SavedPageFilterState(
                            filter = parseScanFilterName(it.filterName),
                            brightness = it.brightness,
                            contrast = it.contrast
                        )
                    }
                }
                lastCommittedFilterUndo = FilterUndoSnapshot(
                    documentId = docWithPages.document.id,
                    targetPageId = targetPageId,
                    previousStateByPageId = prevMap
                )
                if (targetPageId != null) {
                    quickPreviewFilters = quickPreviewFilters - targetPageId
                    quickPreviewAdjustments = quickPreviewAdjustments - targetPageId
                    comparePageIds = comparePageIds - targetPageId
                } else {
                    quickPreviewFilters = emptyMap()
                    quickPreviewAdjustments = emptyMap()
                    comparePageIds = emptySet()
                }
                val safeAdj = adj.clamped()
                onApplyFilterToAllPages(
                    filter,
                    safeAdj.brightness,
                    safeAdj.contrast,
                    shouldEnableShadowCleanupForQuickFilter(filter),
                    1f,
                    safeAdj.thresholdBias,
                    targetPageId
                )
            },
            isApplyingFilter = isApplyingFilter,
            applyingProgressLabel = filterProgressLabel,
            canUndoLastFilter = canUndoFilter,
            onUndoLastFilter = {
                val snapshot = lastCommittedFilterUndo
                if (snapshot != null && snapshot.isValidFor(docWithPages.document.id, validPageIds)) {
                    lastCommittedFilterUndo = null
                    val entriesToRestore = snapshot.entriesFor(validPageIds)
                    if (entriesToRestore.isNotEmpty()) {
                        onRestorePageFilterSnapshots(entriesToRestore)
                    }
                }
            },
            customPresets = settings.customEnhancePresets,
            onApplyCustomPreset = { pageId, preset ->
                val savedFilter = parseScanFilterName(pages.firstOrNull { it.id == pageId }?.filterName)
                val presetFilter = preset.filter
                val presetAdj = RealTimeFilterAdjustments(
                    brightness = preset.brightness,
                    contrast = preset.contrast,
                    thresholdBias = preset.thresholdBias
                ).clamped()
                quickPreviewFilters = if (presetFilter == savedFilter) {
                    quickPreviewFilters - pageId
                } else {
                    quickPreviewFilters + (pageId to presetFilter)
                }
                quickPreviewAdjustments = if (presetAdj.isDefault) {
                    quickPreviewAdjustments - pageId
                } else {
                    quickPreviewAdjustments + (pageId to presetAdj)
                }
            },
            onSaveCustomPreset = { name, filter, adj ->
                val safeAdj = adj.clamped()
                onSaveCustomPreset(
                    name,
                    filter,
                    safeAdj.brightness,
                    safeAdj.contrast,
                    shouldEnableShadowCleanupForQuickFilter(filter),
                    safeAdj.thresholdBias
                )
            },
            onAutoExtractedPageText = { _, pageNum, plainText ->
                onAutoExtractedPageText(pageNum, plainText)
            },
            onDismiss = { readerPageIndex = null }
        )
    }

    // Rename & Category Dialog
    if (showRenameDialog) {
        var tempTitle by remember { mutableStateOf(docWithPages.document.title) }
        AlertDialog(
            onDismissRequest = { showRenameDialog = false },
            title = { Text(stringResource(R.string.detail_rename)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = tempTitle,
                        onValueChange = { tempTitle = it },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        itemsIndexed(DocumentCategory.selectableCategories) { _, cat ->
                            FilterChip(
                                selected = cat == category,
                                onClick = { onChangeCategory(cat) },
                                label = { Text(cat.label) }
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onRename(tempTitle)
                        showRenameDialog = false
                    }
                ) {
                    Text(stringResource(R.string.save))
                }
            },
            dismissButton = {
                TextButton(onClick = { showRenameDialog = false }) {
                    Text(stringResource(R.string.cancel))
                }
            }
        )
    }

    if (showDeleteDocDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDocDialog = false },
            title = { Text("Belgeyi çöp kutusuna taşı?") },
            text = { Text("Bu belge çöp kutusuna taşınacak ve 30 gün içinde geri yüklenebilecek.") },
            confirmButton = {
                TextButton(onClick = {
                    showDeleteDocDialog = false
                    onDeleteDocument()
                }) {
                    Text(stringResource(R.string.detail_delete), color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDocDialog = false }) {
                    Text(stringResource(R.string.cancel))
                }
            }
        )
    }

    showDeletePageDialog?.let { pageToDelete ->
        AlertDialog(
            onDismissRequest = { showDeletePageDialog = null },
            title = { Text(stringResource(R.string.delete_page_confirm_title)) },
            text = { Text(stringResource(R.string.delete_page_confirm_body)) },
            confirmButton = {
                TextButton(onClick = {
                    showDeletePageDialog = null
                    onDeletePage(pageToDelete)
                }) {
                    Text(stringResource(R.string.detail_delete), color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeletePageDialog = null }) {
                    Text(stringResource(R.string.cancel))
                }
            }
        )
    }

    // Add Page Bottom Sheet
    if (showAddSheet) {
        ModalBottomSheet(
            onDismissRequest = { showAddSheet = false },
            sheetState = rememberModalBottomSheetState()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("Sayfa Ekle", style = MaterialTheme.typography.titleLarge)
                Spacer(modifier = Modifier.height(4.dp))
                Surface(
                    onClick = {
                        showAddSheet = false
                        onAddPageCamera()
                    },
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.AddAPhoto, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.width(12.dp))
                        Text("Kamera ile Tara", style = MaterialTheme.typography.titleMedium)
                    }
                }
                Surface(
                    onClick = {
                        showAddSheet = false
                        safeLaunchActivityResult(
                            context = detailContext,
                            launcher = galleryPicker,
                            input = PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                            source = "Belge Detay Görsel Ekle"
                        )
                    },
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.width(12.dp))
                        Text("Galeriden Görsel Seç", style = MaterialTheme.typography.titleMedium)
                    }
                }
                Surface(
                    onClick = {
                        showAddSheet = false
                        safeLaunchActivityResult(
                            context = detailContext,
                            launcher = pdfAppendLauncher,
                            input = arrayOf("application/pdf"),
                            source = "Belge Detay PDF Ekle"
                        )
                    },
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.width(12.dp))
                        Text("PDF Dosyasından Sayfa Ekle", style = MaterialTheme.typography.titleMedium)
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
            }
        }
    }

    // Reorder Pages Sheet
    if (showReorderSheet) {
        var selectedPageIds by remember(pages) { mutableStateOf(emptySet<Long>()) }
        var showBatchDeleteConfirm by remember { mutableStateOf(false) }
        val selectedPages = remember(pages, selectedPageIds) {
            pages.filter { it.id in selectedPageIds }
        }
        val allSelected = pages.isNotEmpty() && selectedPageIds.size == pages.size

        ModalBottomSheet(onDismissRequest = { showReorderSheet = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Sayfa Sırasını Düzenle", style = MaterialTheme.typography.titleLarge)
                    TextButton(
                        onClick = {
                            selectedPageIds = if (allSelected) emptySet() else pages.map { it.id }.toSet()
                        },
                        modifier = Modifier.testTag("detail_reorder_select_all")
                    ) {
                        Text(if (allSelected) "Temizle" else "Tümünü Seç")
                    }
                }
                if (selectedPages.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${selectedPages.size} seçili",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(
                            onClick = {
                                onRotatePagesBatch(selectedPages)
                                selectedPageIds = emptySet()
                            },
                            modifier = Modifier.testTag("detail_reorder_batch_rotate")
                        ) {
                            Text("+90° Döndür")
                        }
                        TextButton(
                            onClick = { showBatchDeleteConfirm = true },
                            modifier = Modifier.testTag("detail_reorder_batch_delete")
                        ) {
                            Text("Sil", color = MaterialTheme.colorScheme.error)
                        }
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.height(320.dp)
                ) {
                    itemsIndexed(pages, key = { _, p -> p.id }) { idx, page ->
                        val isSelected = page.id in selectedPageIds
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(
                                width = if (isSelected) 1.5.dp else 1.dp,
                                color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                            ),
                            color = if (isSelected) {
                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f)
                            } else {
                                MaterialTheme.colorScheme.surface
                            }
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 6.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(
                                    checked = isSelected,
                                    onCheckedChange = { checked ->
                                        selectedPageIds = if (checked) {
                                            selectedPageIds + page.id
                                        } else {
                                            selectedPageIds - page.id
                                        }
                                    },
                                    modifier = Modifier.testTag("detail_reorder_checkbox_${idx + 1}")
                                )
                                val itemContext = LocalContext.current
                                val thumbPath by produceState<String?>(initialValue = null, page.processedPath) {
                                    value = withContext(Dispatchers.IO) {
                                        VaultSecurityManager.resolveReadablePath(itemContext, page.processedPath)
                                    }
                                }
                                if (thumbPath != null) {
                                    AsyncImage(
                                        model = File(thumbPath!!),
                                        contentDescription = "Sayfa ${idx + 1}",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .size(width = 44.dp, height = 58.dp)
                                            .clip(RoundedCornerShape(6.dp))
                                    )
                                } else {
                                    Box(
                                        modifier = Modifier
                                            .size(width = 44.dp, height = 58.dp)
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                                    )
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Text(
                                    text = "Sayfa ${idx + 1}",
                                    style = MaterialTheme.typography.titleMedium,
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(
                                    onClick = { onMovePage(idx, idx - 1) },
                                    enabled = idx > 0
                                ) {
                                    Icon(Icons.Rounded.ArrowUpward, contentDescription = "Yukarı taşı")
                                }
                                IconButton(
                                    onClick = { onMovePage(idx, idx + 1) },
                                    enabled = idx < pages.lastIndex
                                ) {
                                    Icon(Icons.Rounded.ArrowDownward, contentDescription = "Aşağı taşı")
                                }
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
            }
        }

        if (showBatchDeleteConfirm && selectedPages.isNotEmpty()) {
            val count = selectedPages.size
            AlertDialog(
                onDismissRequest = { showBatchDeleteConfirm = false },
                title = { Text("Seçili sayfaları sil?") },
                text = { Text("$count sayfa bu belgeden kalıcı olarak kaldırılacak.") },
                confirmButton = {
                    TextButton(
                        onClick = {
                            onDeletePagesBatch(selectedPages)
                            selectedPageIds = emptySet()
                            showBatchDeleteConfirm = false
                        }
                    ) {
                        Text("Sil", color = MaterialTheme.colorScheme.error)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showBatchDeleteConfirm = false }) { Text("İptal") }
                }
            )
        }
    }

    // AI Summary Sheet
    if (showSummarySheet) {
        DocumentAiSummarySheet(
            documentTitle = docWithPages.document.title,
            summaryState = summaryState,
            onApplySuggestedTitle = { suggestedTitle ->
                onRename(suggestedTitle)
                showSummarySheet = false
                onDismissAiSummary()
            },
            onDismiss = {
                showSummarySheet = false
                onDismissAiSummary()
            }
        )
    }
    // Watermark Dialog
    if (showWatermarkDialog) {
        var text by remember { mutableStateOf(docWithPages.document.watermarkText) }
        val presets = listOf("KOPYA", "GİZLİ", "TASLAK", "ONAYLANDI")
        AlertDialog(
            onDismissRequest = { showWatermarkDialog = false },
            title = { Text("PDF Filigranı") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = text,
                        onValueChange = { text = it },
                        placeholder = { Text("Örn. GİZLİ veya KOPYA") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        itemsIndexed(presets) { _, preset ->
                            FilterChip(
                                selected = text.equals(preset, ignoreCase = true),
                                onClick = { text = preset },
                                label = { Text(preset, style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }
                    Text(
                        text = "Filigran önizlemede ve dışa aktarılan PDF sayfalarında çapraz olarak görünür.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onUpdateWatermark(text.trim())
                        showWatermarkDialog = false
                    }
                ) { Text("Uygula") }
            },
            dismissButton = {
                Row {
                    if (docWithPages.document.watermarkText.isNotBlank()) {
                        TextButton(
                            onClick = {
                                onUpdateWatermark("")
                                showWatermarkDialog = false
                            }
                        ) { Text("Kaldır", color = MaterialTheme.colorScheme.error) }
                    }
                    TextButton(onClick = { showWatermarkDialog = false }) { Text("İptal") }
                }
            }
        )
    }

    // Move to Folder Dialog
    if (showMoveFolderDialog) {
        AlertDialog(
            onDismissRequest = { showMoveFolderDialog = false },
            title = { Text("Klasöre Taşı") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Surface(
                        onClick = {
                            onMoveToFolder(null)
                            showMoveFolderDialog = false
                        },
                        shape = RoundedCornerShape(10.dp),
                        color = if (docWithPages.document.folderId == null) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceContainer
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Folder, contentDescription = null)
                            Spacer(modifier = Modifier.width(10.dp))
                            Text("Ana Klasör (Klasörsüz)")
                        }
                    }
                    folders.forEach { folder ->
                        Surface(
                            onClick = {
                                onMoveToFolder(folder.id)
                                showMoveFolderDialog = false
                            },
                            shape = RoundedCornerShape(10.dp),
                            color = if (docWithPages.document.folderId == folder.id) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.surfaceContainer
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.Folder, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(folder.name)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showMoveFolderDialog = false }) { Text("Kapat") }
            }
        )
    }

    // PDF Export Options Bottom Sheet (live preview, size optimization, page numbers, watermark & Print)
    if (showPdfExportSheet) {
        PdfExportSheet(
            pages = pages,
            initialOptions = activePdfOptions,
            onOptionsChange = { activePdfOptions = it },
            onSaveWatermarkToDocument = { wm -> onUpdateWatermark(wm) },
            onPrint = { opts ->
                activePdfOptions = opts
                showPdfExportSheet = false
                onPrintPdfAdvanced(opts)
            },
            onSave = { opts ->
                activePdfOptions = opts
                showPdfExportSheet = false
                val exportName = formatPdfExportFilename(
                    docWithPages.document.title,
                    category,
                    opts.filenameTemplate
                )
                safeLaunchActivityResult(
                    context = detailContext,
                    launcher = createPdfLauncher,
                    input = "$exportName.pdf",
                    source = "Belge Detay PDF Kaydet"
                )
            },
            onShare = { opts ->
                activePdfOptions = opts
                showPdfExportSheet = false
                onSharePdfAdvanced(opts)
            },
            onDismiss = { showPdfExportSheet = false },
            hasOcrText = docWithPages.document.extractedText.isNotBlank(),
            savedProfiles = settings.savedPdfProfiles,
            onSaveCustomProfile = onSaveCustomPdfProfile,
            onDeleteCustomProfile = onDeleteCustomPdfProfile,
            onRunBatchOcr = {
                showPdfExportSheet = false
                onBatchOcrDocument()
            },
            documentTitle = docWithPages.document.title,
            documentCategory = category
        )
    }

    if (showReminderDialog) {
        DocumentReminderDialog(
            initialReminderAt = docWithPages.document.reminderAt,
            initialNote = docWithPages.document.reminderNote,
            onSave = { triggerAt, note ->
                onSaveReminder(triggerAt, note)
                showReminderDialog = false
            },
            onClear = {
                onClearReminder()
                showReminderDialog = false
            },
            onDismiss = { showReminderDialog = false }
        )
    }

    if (showBatchFilterSheet) {
        BatchFilterBottomSheet(
            pageCount = pages.size,
            currentPage = currentPage,
            initialApplyToAllPages = batchFilterInitialAllPages,
            customPresets = settings.customEnhancePresets,
            onApply = { filter, brightness, contrast, cleanShadows, shadowStrength, thresholdBias, targetPageId ->
                showBatchFilterSheet = false
                onApplyFilterToAllPages(filter, brightness, contrast, cleanShadows, shadowStrength, thresholdBias, targetPageId)
            },
            onDismiss = { showBatchFilterSheet = false }
        )
    }

    // Document Notes & Saved OCR Text Sheet
    if (showNotesSheet) {
        DocumentNotesBottomSheet(
            documentTitle = docWithPages.document.title,
            initialNotes = docWithPages.document.extractedText,
            currentPage = currentPage,
            onSaveNotes = { updated ->
                onUpdateNotes(updated)
                showNotesSheet = false
            },
            onRescanPageOcr = { targetPage ->
                showNotesSheet = false
                onOpenOcrForPage(targetPage)
            },
            onDismiss = { showNotesSheet = false }
        )
    }

    // Custom Tags Dialog
    if (showTagsDialog) {
        TagsEditorDialog(
            initialTags = docWithPages.document.tagList,
            onSave = { updated ->
                onUpdateTags(updated)
                showTagsDialog = false
            },
            onDismiss = { showTagsDialog = false }
        )
    }

    if (showQuickMetadataDialog) {
        QuickMetadataDialog(
            initialCategory = DocumentCategory.fromKey(docWithPages.document.categoryKey),
            initialTags = docWithPages.document.tagList,
            initialNotes = docWithPages.document.extractedText,
            onCopyNotes = { text ->
                scope.launch {
                    safeCopyPlainText(
                        context = detailContext,
                        clipboard = clipboard,
                        label = "Not/OCR Metni",
                        text = text,
                        source = "Hızlı Not Kopyalama",
                        onSuccess = {
                            Toast.makeText(detailContext, "Not/OCR metni kopyalandı", Toast.LENGTH_SHORT).show()
                        }
                    )
                }
            },
            onSave = { cat, tags, notes ->
                onChangeCategory(cat)
                onUpdateTags(tags)
                onUpdateNotes(notes)
                showQuickMetadataDialog = false
            },
            onDismiss = { showQuickMetadataDialog = false }
        )
    }

    transferTargetPage?.let { pageToTransfer ->
        val candidates = remember(allDocuments, docWithPages.document.id) {
            allDocuments.filter { it.document.id != docWithPages.document.id }
        }
        PageTransferDocumentDialog(
            pageNumber = pages.indexOfFirst { it.id == pageToTransfer.id }.let { if (it >= 0) it + 1 else 1 },
            candidateDocuments = candidates,
            onConfirm = { targetDocId, move ->
                onTransferPageToDocument(pageToTransfer, targetDocId, move)
                transferTargetPage = null
            },
            onDismiss = { transferTargetPage = null }
        )
    }

    if (showBatchDeletePagesConfirm && selectedPageIds.isNotEmpty()) {
        val countToDelete = selectedPageIds.size
        AlertDialog(
            onDismissRequest = { showBatchDeletePagesConfirm = false },
            title = { Text("$countToDelete Sayfa Silinsin mi?") },
            text = {
                Text(
                    if (countToDelete >= pages.size) {
                        "Tüm sayfalar seçili olduğu için bu işlem belgeyi de kaldırır."
                    } else {
                        "Seçili $countToDelete sayfa belgeden kalıcı olarak silinecek."
                    }
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val chosen = pages.filter { it.id in selectedPageIds }
                        showBatchDeletePagesConfirm = false
                        isPageSelectionMode = false
                        selectedPageIds = emptySet()
                        if (chosen.isNotEmpty()) onDeletePagesBatch(chosen)
                    },
                    modifier = Modifier.testTag("detail_batch_delete_confirm_btn")
                ) {
                    Text(stringResource(R.string.detail_delete), color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showBatchDeletePagesConfirm = false }) {
                    Text(stringResource(R.string.cancel))
                }
            }
        )
    }

    if (showBatchSplitDialog && selectedPageIds.isNotEmpty()) {
        var splitTitle by remember(docWithPages.document.title) {
            mutableStateOf("${docWithPages.document.title} (Bölünmüş)")
        }
        AlertDialog(
            onDismissRequest = { showBatchSplitDialog = false },
            title = { Text("${selectedPageIds.size} Sayfayı Yeni Belgeye Ayır") },
            text = {
                OutlinedTextField(
                    value = splitTitle,
                    onValueChange = { splitTitle = it.take(80) },
                    label = { Text("Yeni belge başlığı") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("detail_batch_split_title_input")
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val orderedIds = pages.filter { it.id in selectedPageIds }.map { it.id }
                        showBatchSplitDialog = false
                        isPageSelectionMode = false
                        selectedPageIds = emptySet()
                        if (orderedIds.isNotEmpty()) {
                            onSplitSelectedPages(orderedIds, splitTitle)
                        }
                    },
                    enabled = splitTitle.isNotBlank(),
                    modifier = Modifier.testTag("detail_batch_split_confirm_btn")
                ) {
                    Text("Ayır")
                }
            },
            dismissButton = {
                TextButton(onClick = { showBatchSplitDialog = false }) {
                    Text(stringResource(R.string.cancel))
                }
            }
        )
    }

    // AI Receipt Extraction Sheet
    if (showReceiptSheet) {
        DocumentReceiptAnalysisSheet(
            receiptState = receiptState,
            onDismiss = {
                showReceiptSheet = false
                onDismissReceiptState()
            }
        )
    }

    if (showOfficialStampSheet && currentPage != null) {
        OfficialStampBottomSheet(
            page = currentPage,
            onApply = { stampText, includeDate, dateText, colorArgb, cx, cy, scaleFrac, rotation ->
                showOfficialStampSheet = false
                onStampOfficialBadge(
                    currentPage,
                    stampText,
                    includeDate,
                    dateText,
                    colorArgb,
                    cx,
                    cy,
                    scaleFrac,
                    rotation
                )
            },
            onDismiss = { showOfficialStampSheet = false }
        )
    }

    if (showChecklistSheet) {
        DocumentChecklistSheet(
            documentTitle = docWithPages.document.title,
            items = checklistItems,
            isExtractingAi = isExtractingChecklist,
            onAddItem = onAddChecklistItem,
            onToggleItem = onToggleChecklistItem,
            onDeleteItem = onDeleteChecklistItem,
            onClearCompleted = onClearCompletedChecklist,
            onExtractWithAi = { onExtractChecklistAi(currentPage) },
            onDismiss = { showChecklistSheet = false }
        )
    }

    if (qualityAuditState.isRunning || qualityAuditState.result != null || !qualityAuditState.errorMessage.isNullOrBlank()) {
        DocumentQualityAuditSheet(
            qualityAuditState = qualityAuditState,
            pages = pages,
            onRunBatchOcr = {
                onClearQualityAudit()
                onBatchOcrDocument()
            },
            onEditPage = { targetPage ->
                onClearQualityAudit()
                onEditPage(targetPage)
            },
            onDismiss = onClearQualityAudit
        )
    }

    if (showStatusDialog) {
        DocumentStatusDialog(
            workflowStatus = workflowStatus,
            onSelectStatus = { st ->
                onChangeWorkflowStatus(st)
                showStatusDialog = false
            },
            onDismiss = { showStatusDialog = false }
        )
    }

    // One-Tap Quick Share Presets Sheet
    if (showQuickShareSheet) {
        DocumentQuickShareSheet(
            onSelectPreset = { preset ->
                showQuickShareSheet = false
                activePdfOptions = activePdfOptions.applyQuickPreset(
                    preset = preset,
                    hasOcrText = docWithPages.document.extractedText.isNotBlank()
                )
                onQuickSharePreset(preset, activePdfOptions)
            },
            onDismiss = { showQuickShareSheet = false }
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun VerticalDocumentPageCard(
    page: PageEntity,
    pageNumber: Int,
    totalPages: Int,
    isFocused: Boolean,
    isBookmarked: Boolean = false,
    isSelectionMode: Boolean = false,
    isSelected: Boolean = false,
    isTextSelectMode: Boolean = false,
    selectableLines: List<com.example.ui.components.ViewerSelectableLine> = emptyList(),
    selectedLineIndices: Set<Int> = emptySet(),
    searchMatchedLineIndices: Set<Int> = emptySet(),
    onToggleTextLine: (Int) -> Unit = {},
    onSelectTextLineRange: (Set<Int>) -> Unit = {},
    onLongPressSelectText: (Int) -> Unit = {},
    watermarkText: String,
    comfortMode: ReaderVisualComfortMode,
    previewFilter: ScanFilter? = null,
    previewAdjustments: RealTimeFilterAdjustments = RealTimeFilterAdjustments(),
    compareEnabled: Boolean = false,
    splitRatio: Float = 0.5f,
    onSplitRatioChange: (Float) -> Unit = {},
    onZoomClick: () -> Unit,
    onInlineZoomChanged: (Boolean) -> Unit = {},
    onLongClick: () -> Unit = {},
    onAnnotateClick: () -> Unit,
    onEditClick: () -> Unit,
    onToggleBookmark: () -> Unit = {}
) {
    val context = LocalContext.current
    val readablePath by produceState<String?>(initialValue = null, page.processedPath) {
        value = withContext(Dispatchers.IO) {
            VaultSecurityManager.resolveReadablePath(context, page.processedPath)
        }
    }
    val fileSizeText = remember(page.processedPath) {
        val f = File(page.processedPath)
        if (f.exists()) DocumentImageProcessor.formatBytes(f.length()) else ""
    }
    var pageImageBoxSize by remember { mutableStateOf(IntSize.Zero) }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 780.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Surface(
            shape = RoundedCornerShape(8.dp),
            color = comfortMode.pageSurfaceColor(),
            shadowElevation = if (isFocused || isSelected) 6.dp else 2.dp,
            border = BorderStroke(
                width = when {
                    isSelected -> 2.5.dp
                    isFocused && totalPages > 1 -> 1.5.dp
                    else -> 1.dp
                },
                color = when {
                    isSelected -> MaterialTheme.colorScheme.primary
                    isFocused && totalPages > 1 -> MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
                    else -> MaterialTheme.colorScheme.outlineVariant
                }
            ),
            modifier = Modifier
                .fillMaxWidth()
                .then(
                    if (readablePath == null && !isTextSelectMode) {
                        Modifier.combinedClickable(
                            onClick = onZoomClick,
                            onLongClick = onLongClick
                        )
                    } else {
                        Modifier
                    }
                )
                .testTag("doc_page_card_$pageNumber")
        ) {
            Box(modifier = Modifier.fillMaxWidth()) {
                if (readablePath != null) {
                    ZoomableDocumentContainer(
                        resetKey = Triple(page.id, page.processedPath, page.rotationDegrees),
                        maxScale = 4.5f,
                        doubleTapScale = 2.4f,
                        enablePinch = !isSelectionMode,
                        enableDoubleTap = false,
                        enableSingleFingerPan = !isTextSelectMode,
                        fillViewport = false,
                        showZoomControlsOverlay = !isSelectionMode,
                        showIdleFinePrintChip = false,
                        testTagPrefix = "doc_page_zoom_$pageNumber",
                        onScaleChange = { scale ->
                            onInlineZoomChanged(scale > 1.03f)
                        },
                        onSingleTap = if (!isTextSelectMode) onZoomClick else null,
                        onLongPress = if (!isTextSelectMode) {
                            { pressOffset ->
                                if (!isSelectionMode && selectableLines.isNotEmpty()) {
                                    val hitIdx = findLineIndexAtContainerPoint(
                                        lines = selectableLines,
                                        offsetX = pressOffset.x,
                                        offsetY = pressOffset.y,
                                        containerWidth = pageImageBoxSize.width.toFloat(),
                                        containerHeight = pageImageBoxSize.height.toFloat(),
                                        imageWidth = 0,
                                        imageHeight = 0,
                                        useFitBounds = false
                                    )
                                    if (hitIdx != null) {
                                        onLongPressSelectText(hitIdx)
                                    } else {
                                        onLongClick()
                                    }
                                } else {
                                    onLongClick()
                                }
                            }
                        } else {
                            null
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .onSizeChanged { pageImageBoxSize = it }
                        ) {
                            val savedFilter = remember(page.filterName) { parseScanFilterName(page.filterName) }
                            val effectivePreviewFilter = resolveEffectivePreviewFilter(savedFilter, previewFilter)
                            val pageHasPending = effectivePreviewFilter != null || !previewAdjustments.isDefault
                            val composedColorFilter = remember(effectivePreviewFilter, previewAdjustments, comfortMode) {
                                buildScanFilterColorFilter(
                                    filter = effectivePreviewFilter,
                                    adjustments = previewAdjustments,
                                    secondaryMatrix = comfortMode.toMatrixValues()
                                )
                            }
                            val baselineColorFilter = remember(comfortMode) {
                                comfortMode.toColorFilter()
                            }
                            if (compareEnabled && pageHasPending) {
                                SplitCompareDocumentImage(
                                    imageFile = File(readablePath!!),
                                    contentDescription = "Belge sayfası $pageNumber",
                                    beforeColorFilter = baselineColorFilter,
                                    afterColorFilter = composedColorFilter,
                                    splitRatio = splitRatio,
                                    onSplitRatioChange = onSplitRatioChange,
                                    contentScale = ContentScale.FillWidth,
                                    testTagPrefix = "doc_page_split_$pageNumber",
                                    modifier = Modifier.fillMaxWidth()
                                )
                            } else {
                                AsyncImage(
                                    model = File(readablePath!!),
                                    contentDescription = "Belge sayfası $pageNumber",
                                    contentScale = ContentScale.FillWidth,
                                    colorFilter = composedColorFilter,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }

                            if ((isTextSelectMode || searchMatchedLineIndices.isNotEmpty()) && selectableLines.isNotEmpty()) {
                                ViewerSelectableTextOverlay(
                                    lines = selectableLines,
                                    selectedLineIndices = selectedLineIndices,
                                    enabled = isTextSelectMode,
                                    imageWidth = 0,
                                    imageHeight = 0,
                                    useFitBounds = false,
                                    searchMatchedLineIndices = searchMatchedLineIndices,
                                    onToggleLine = onToggleTextLine,
                                    onSelectRange = onSelectTextLineRange,
                                    accentColor = MaterialTheme.colorScheme.primary,
                                    testTagPrefix = "doc_page_selectable_text_$pageNumber",
                                    modifier = Modifier.matchParentSize()
                                )
                            }

                            if (watermarkText.isNotBlank()) {
                                Box(
                                    modifier = Modifier.matchParentSize(),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = watermarkText.uppercase(),
                                        style = MaterialTheme.typography.displaySmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.16f),
                                        modifier = Modifier.rotate(-28f)
                                    )
                                }
                            }
                        }
                    }
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(280.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(28.dp), strokeWidth = 2.5.dp)
                    }
                }

                if (isSelectionMode) {
                    Surface(
                        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(8.dp)
                            .minimumInteractiveComponentSize()
                            .testTag("doc_page_select_badge_$pageNumber")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Checkbox(
                                checked = isSelected,
                                onCheckedChange = { onZoomClick() }
                            )
                            Text(
                                text = "S.$pageNumber",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                } else {
                    // Top-left bookmark toggle (48dp touch target)
                    IconButton(
                        onClick = onToggleBookmark,
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(4.dp)
                            .testTag("doc_page_bookmark_$pageNumber")
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(
                                    if (isBookmarked) FavoriteGold.copy(alpha = 0.92f)
                                    else MaterialTheme.colorScheme.scrim.copy(alpha = 0.45f)
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (isBookmarked) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                                contentDescription = if (isBookmarked) "Yer imini kaldır" else "Sayfaya yer imi ekle",
                                tint = if (isBookmarked) MaterialTheme.colorScheme.onTertiary else Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                // Subtle top-right quick-edit pills (48dp minimum interactive touch targets preserved)
                Row(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Surface(
                        onClick = onAnnotateClick,
                        shape = RoundedCornerShape(10.dp),
                        color = Color.Black.copy(alpha = 0.48f),
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.BorderColor,
                                contentDescription = "İşaretle",
                                tint = Color.White,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                    Surface(
                        onClick = onEditClick,
                        shape = RoundedCornerShape(10.dp),
                        color = Color.Black.copy(alpha = 0.48f),
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Crop,
                                contentDescription = "Sayfayı düzenle",
                                tint = Color.White,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                    Surface(
                        onClick = onZoomClick,
                        shape = RoundedCornerShape(10.dp),
                        color = Color.Black.copy(alpha = 0.48f),
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ZoomIn,
                                contentDescription = "Yakınlaştır",
                                tint = Color.White,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = if (fileSizeText.isNotBlank()) "— Sayfa $pageNumber / $totalPages • $fileSizeText —" else "— Sayfa $pageNumber / $totalPages —",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun DetailActionItem(
    icon: ImageVector,
    label: String,
    tint: Color = MaterialTheme.colorScheme.onSurface,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(12.dp))
            .clickable { onClick() }
            .padding(horizontal = 6.dp, vertical = 8.dp)
    ) {
        Icon(imageVector = icon, contentDescription = label, tint = tint, modifier = Modifier.size(21.dp))
        Spacer(modifier = Modifier.height(3.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = tint,
            maxLines = 1
        )
    }
}
