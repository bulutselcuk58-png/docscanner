package com.example.ui.screens

import android.Manifest
import android.app.DatePickerDialog
import android.content.Intent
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
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.DriveFileMove
import androidx.compose.material.icons.rounded.AddAPhoto
import androidx.compose.material.icons.rounded.RotateRight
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
import androidx.compose.material.icons.rounded.BrandingWatermark
import androidx.compose.material.icons.rounded.CallSplit
import androidx.compose.material.icons.rounded.Chat
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CompareArrows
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
import androidx.compose.material.icons.rounded.Label
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.ManageSearch
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.NoteAlt
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.PrivacyTip
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.QuestionAnswer
import androidx.compose.material.icons.rounded.ReceiptLong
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
import androidx.compose.material.icons.rounded.FactCheck
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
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
import androidx.compose.material3.Slider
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
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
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
import com.example.scanner.formatPdfExportFilename
import com.example.security.VaultSecurityManager
import com.example.ui.components.DocumentChecklistSheet
import com.example.ui.components.DocumentOcrSearchPanel
import com.example.ui.components.FullscreenSwipeReaderDialog
import com.example.ui.components.PdfExportSheet
import com.example.ui.components.ReaderQuickToolbar
import com.example.ui.components.ReaderVisualComfortMode
import com.example.ui.components.SecureScreenEffect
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
    onApplyFilterToAllPages: (ScanFilter, Float, Float) -> Unit = { _, _, _ -> },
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
    onTransferPageToDocument: (PageEntity, Long, Boolean) -> Unit = { _, _, _ -> }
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
    val clipboard = LocalClipboardManager.current
    var showWatermarkDialog by remember { mutableStateOf(false) }
    var showTagsDialog by remember { mutableStateOf(false) }
    var showReminderDialog by remember { mutableStateOf(false) }
    var showBatchFilterSheet by remember { mutableStateOf(false) }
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
        docWithPages.document.watermarkText
    ) {
        mutableStateOf(
            PdfExportOptions(
                pageSize = settings.pdfPageSize,
                compression = settings.pdfCompression,
                customQualityPercent = settings.pdfCompression.jpegQuality,
                includePageNumbers = settings.pdfIncludePageNumbers,
                watermarkEnabled = docWithPages.document.watermarkText.isNotBlank(),
                watermarkText = docWithPages.document.watermarkText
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
    val validBookmarkedIds = remember(pages, bookmarkedPageIds) {
        val pageIds = pages.map { it.id }.toSet()
        bookmarkedPageIds.filter { it in pageIds }.toSet()
    }
    LaunchedEffect(validBookmarkedIds.size) {
        if (validBookmarkedIds.isEmpty() && showBookmarkedOnly) {
            showBookmarkedOnly = false
        }
    }

    BackHandler(enabled = showOcrSearchBar) {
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
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { showRenameDialog = true }
                            .padding(vertical = 2.dp, horizontal = 4.dp)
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
                                leadingIcon = { Icon(Icons.Rounded.Gavel, contentDescription = null, tint = Color(0xFFB45309)) },
                                text = { Text("Sözleşme Risk Analizi") },
                                onClick = {
                                    showMoreMenu = false
                                    onAnalyzeContractRisks(currentPage)
                                }
                            )
                            DropdownMenuItem(
                                leadingIcon = { Icon(Icons.Rounded.EditNote, contentDescription = null, tint = Color(0xFF0F766E)) },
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
                                leadingIcon = { Icon(Icons.Rounded.CompareArrows, contentDescription = null, tint = Color(0xFF0D9488)) },
                                text = { Text("Başka Belgeyle Karşılaştır") },
                                onClick = {
                                    showMoreMenu = false
                                    onCompareDocument()
                                }
                            )
                            DropdownMenuItem(
                                leadingIcon = { Icon(Icons.Rounded.School, contentDescription = null, tint = Color(0xFF4F46E5)) },
                                text = { Text("Çalışma Kartları & Test Üret") },
                                onClick = {
                                    showMoreMenu = false
                                    onGenerateStudyPack(currentPage)
                                }
                            )
                            DropdownMenuItem(
                                leadingIcon = { Icon(Icons.Rounded.MenuBook, contentDescription = null, tint = Color(0xFF7C3AED)) },
                                text = { Text("Sade Türkçeye Çevir (YZ)") },
                                onClick = {
                                    showMoreMenu = false
                                    onSimplifyPlainTurkish(currentPage)
                                }
                            )
                            DropdownMenuItem(
                                leadingIcon = { Icon(Icons.Rounded.GraphicEq, contentDescription = null, tint = Color(0xFF0284C7)) },
                                text = { Text("Sesli Oku & Dinleme Özeti") },
                                onClick = {
                                    showMoreMenu = false
                                    onOpenAudioReader(currentPage)
                                }
                            )
                            DropdownMenuItem(
                                leadingIcon = { Icon(Icons.Rounded.ManageSearch, contentDescription = null, tint = Color(0xFF0D9488)) },
                                text = { Text("Kişi, Kurum, Tarih & Tutar Çıkar") },
                                onClick = {
                                    showMoreMenu = false
                                    onExtractKeyEntities(currentPage)
                                }
                            )
                            DropdownMenuItem(
                                leadingIcon = { Icon(Icons.Rounded.Compress, contentDescription = null, tint = Color(0xFF0F766E)) },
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
                                leadingIcon = { Icon(Icons.Rounded.Chat, contentDescription = null, tint = Color(0xFF16A34A)) },
                                text = { Text("WhatsApp / E-posta Özeti") },
                                onClick = {
                                    showMoreMenu = false
                                    onOpenQuickMessage(currentPage)
                                }
                            )
                            DropdownMenuItem(
                                leadingIcon = { Icon(Icons.Rounded.Groups, contentDescription = null, tint = Color(0xFF7C3AED)) },
                                text = { Text("Toplantı Özeti & Görevler") },
                                onClick = {
                                    showMoreMenu = false
                                    onOpenMeetingMinutes(currentPage)
                                }
                            )
                            DropdownMenuItem(
                                leadingIcon = { Icon(Icons.Rounded.VerifiedUser, contentDescription = null, tint = Color(0xFF0F766E)) },
                                text = { Text("Garanti & İade Rehberi") },
                                onClick = {
                                    showMoreMenu = false
                                    onOpenWarrantyGuide(currentPage)
                                }
                            )
                            DropdownMenuItem(
                                leadingIcon = { Icon(Icons.Rounded.QrCode2, contentDescription = null, tint = Color(0xFF334155)) },
                                text = { Text("QR Arşiv Etiketi Üret") },
                                onClick = {
                                    showMoreMenu = false
                                    onOpenQrArchiveLabel()
                                }
                            )
                            DropdownMenuItem(
                                leadingIcon = { Icon(Icons.Rounded.PrivacyTip, contentDescription = null, tint = Color(0xFFB91C1C)) },
                                text = { Text("YZ Otomatik Sansürleme") },
                                onClick = {
                                    showMoreMenu = false
                                    onOpenSmartRedaction(currentPage)
                                }
                            )
                            DropdownMenuItem(
                                leadingIcon = { Icon(Icons.Rounded.Hd, contentDescription = null, tint = Color(0xFF0284C7)) },
                                text = { Text("Yüksek Çözünürlüklü Görsel (DPI)") },
                                onClick = {
                                    showMoreMenu = false
                                    onOpenPdfHighResImages()
                                }
                            )
                            DropdownMenuItem(
                                leadingIcon = { Icon(Icons.Rounded.FactCheck, contentDescription = null, tint = Color(0xFF0F766E)) },
                                text = { Text("Tarama Kalitesi & Kontrol") },
                                onClick = {
                                    showMoreMenu = false
                                    onRunQualityAudit()
                                }
                            )
                            DropdownMenuItem(
                                leadingIcon = { Icon(Icons.Rounded.Badge, contentDescription = null, tint = Color(0xFF0284C7)) },
                                text = { Text("Kimlik / Form Alanı Oku") },
                                onClick = {
                                    showMoreMenu = false
                                    onOpenFormExtractor(currentPage)
                                }
                            )
                            DropdownMenuItem(
                                leadingIcon = { Icon(Icons.Rounded.BrandingWatermark, contentDescription = null, tint = Color(0xFFB91C1C)) },
                                text = { Text("PDF Filigran & Bates Damga") },
                                onClick = {
                                    showMoreMenu = false
                                    onOpenPdfWatermarkTool()
                                }
                            )
                            DropdownMenuItem(
                                leadingIcon = { Icon(Icons.Rounded.Translate, contentDescription = null, tint = Color(0xFF0891B2)) },
                                text = { Text("İki Dilli Çevir & Özet") },
                                onClick = {
                                    showMoreMenu = false
                                    onOpenBilingualTranslate(currentPage)
                                }
                            )
                            DropdownMenuItem(
                                leadingIcon = { Icon(Icons.Rounded.AspectRatio, contentDescription = null, tint = Color(0xFF0F766E)) },
                                text = { Text("Tek Tip A4 PDF Hizalama") },
                                onClick = {
                                    showMoreMenu = false
                                    onOpenPdfA4Normalizer()
                                }
                            )
                            DropdownMenuItem(
                                leadingIcon = { Icon(Icons.Rounded.WarningAmber, contentDescription = null, tint = Color(0xFFDC2626)) },
                                text = { Text("Gizli Ücret & Anomali Tara") },
                                onClick = {
                                    showMoreMenu = false
                                    onOpenAnomalyAudit(currentPage)
                                }
                            )
                            DropdownMenuItem(
                                leadingIcon = { Icon(Icons.Rounded.GridView, contentDescription = null, tint = Color(0xFF0D9488)) },
                                text = { Text("Çoklu Sayfa A4 Dizim (2'li/4'lü)") },
                                onClick = {
                                    showMoreMenu = false
                                    onOpenPdfNupLayout()
                                }
                            )
                            DropdownMenuItem(
                                leadingIcon = { Icon(Icons.Rounded.AutoStories, contentDescription = null, tint = Color(0xFF0284C7)) },
                                text = { Text("Kenar Kırp & Kitapçık PDF") },
                                onClick = {
                                    showMoreMenu = false
                                    onOpenPdfBookletTrim()
                                }
                            )
                            DropdownMenuItem(
                                leadingIcon = { Icon(Icons.Rounded.VerifiedUser, contentDescription = null, tint = Color(0xFF0F766E)) },
                                text = { Text("Meta Veri Temizle & Güvenli Paketle") },
                                onClick = {
                                    showMoreMenu = false
                                    onOpenPdfPrivacyPackager()
                                }
                            )
                            DropdownMenuItem(
                                leadingIcon = { Icon(Icons.Rounded.EditNote, contentDescription = null, tint = Color(0xFF0F766E)) },
                                text = { Text("PDF Form Doldur & Damga") },
                                onClick = {
                                    showMoreMenu = false
                                    onOpenPdfFormFill()
                                }
                            )
                            DropdownMenuItem(
                                leadingIcon = { Icon(Icons.Rounded.CoPresent, contentDescription = null, tint = Color(0xFF0F766E)) },
                                text = { Text("Sunum Slayt Özeti & Notlar") },
                                onClick = {
                                    showMoreMenu = false
                                    onOpenPresentationDeck(currentPage)
                                }
                            )
                            DropdownMenuItem(
                                leadingIcon = {
                                    Icon(
                                        Icons.Rounded.Label,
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
                                leadingIcon = { Icon(Icons.Rounded.ReceiptLong, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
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
                                leadingIcon = { Icon(Icons.Rounded.BrandingWatermark, contentDescription = null) },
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
                                leadingIcon = { Icon(Icons.Rounded.MenuBook, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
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
                                leadingIcon = { Icon(Icons.Rounded.PrivacyTip, contentDescription = null, tint = Color(0xFFB91C1C)) },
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
                                leadingIcon = { Icon(Icons.AutoMirrored.Rounded.DriveFileMove, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                                text = { Text("Bu Sayfayı Başka Belgeye Taşı / Kopyala") },
                                enabled = currentPage != null,
                                onClick = {
                                    showMoreMenu = false
                                    transferTargetPage = currentPage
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
                                leadingIcon = { Icon(Icons.Rounded.Lock, contentDescription = null, tint = Color(0xFFB45309)) },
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
                                leadingIcon = { Icon(Icons.Rounded.CalendarMonth, contentDescription = null, tint = Color(0xFF2563EB)) },
                                text = { Text("Son Tarihleri Bul & Takvime Ekle") },
                                onClick = {
                                    showMoreMenu = false
                                    onExtractDeadlines(currentPage)
                                }
                            )
                            DropdownMenuItem(
                                leadingIcon = { Icon(Icons.Rounded.Collections, contentDescription = null, tint = Color(0xFF7C3AED)) },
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
                            if (pages.size >= 2) {
                                DropdownMenuItem(
                                    leadingIcon = { Icon(Icons.Rounded.AutoFixHigh, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                                    text = { Text("Tüm Sayfalara Filtre Uygula") },
                                    onClick = {
                                        showMoreMenu = false
                                        showBatchFilterSheet = true
                                    }
                                )
                                DropdownMenuItem(
                                    leadingIcon = { Icon(Icons.Rounded.CallSplit, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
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
                        clipboard.setText(AnnotatedString(txt))
                        Toast.makeText(detailContext, "OCR metni panoya kopyalandı", Toast.LENGTH_SHORT).show()
                    }
                },
                onOpenPageOcr = currentPage?.let { page -> { onOpenOcrForPage(page) } },
                onOpenAnnotatePage = currentPage?.let { page -> { onOpenAnnotatePage(page) } },
                onOpenFullscreenReader = {
                    if (pages.isNotEmpty()) {
                        readerPageIndex = currentPageIndex.coerceIn(0, pages.lastIndex)
                    }
                }
            )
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
                    onOpenNotesEditor = { showNotesSheet = true }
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
                                    Icons.Rounded.Label,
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
                            color = Color(0xFF4F46E5).copy(alpha = 0.12f),
                            border = BorderStroke(1.dp, Color(0xFF4F46E5).copy(alpha = 0.35f)),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("detail_quick_quiz_shortcut")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(Icons.Rounded.School, contentDescription = null, tint = Color(0xFF4F46E5), modifier = Modifier.size(16.dp))
                                Text("Quiz", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = Color(0xFF4F46E5))
                            }
                        }
                    }
                    item(key = "quick_compare_shortcut") {
                        Surface(
                            onClick = onCompareDocument,
                            shape = RoundedCornerShape(10.dp),
                            color = Color(0xFF0D9488).copy(alpha = 0.12f),
                            border = BorderStroke(1.dp, Color(0xFF0D9488).copy(alpha = 0.35f)),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("detail_quick_compare_shortcut")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(Icons.Rounded.CompareArrows, contentDescription = null, tint = Color(0xFF0D9488), modifier = Modifier.size(16.dp))
                                Text("Karşılaştır", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = Color(0xFF0D9488))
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
                                            tint = Color(0xFFD97706),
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
                                    color = Color(0xFFB45309).copy(alpha = 0.14f),
                                    border = BorderStroke(1.dp, Color(0xFFB45309).copy(alpha = 0.45f)),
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
                                            tint = Color(0xFFB45309),
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(
                                            text = "Yer İmli PDF",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = Color(0xFFB45309)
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
                                    isBookmarked -> Color(0xFFD97706).copy(alpha = 0.14f)
                                    else -> MaterialTheme.colorScheme.surfaceContainerLow
                                },
                                border = BorderStroke(
                                    1.dp,
                                    when {
                                        isCurrent -> MaterialTheme.colorScheme.primary
                                        isBookmarked -> Color(0xFFD97706).copy(alpha = 0.55f)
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
                                            isBookmarked -> Color(0xFFB45309)
                                            else -> MaterialTheme.colorScheme.onSurface
                                        }
                                    )
                                    if (isBookmarked) {
                                        Icon(
                                            imageVector = Icons.Rounded.Bookmark,
                                            contentDescription = "Yer imi",
                                            tint = if (isCurrent) Color(0xFFFDE68A) else Color(0xFFD97706),
                                            modifier = Modifier.size(12.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
            // Continuous Vertical PDF/Word-Style Document Reader
            val displayedPages = remember(pages, validBookmarkedIds, showBookmarkedOnly) {
                if (showBookmarkedOnly) pages.mapIndexedNotNull { idx, p -> if (p.id in validBookmarkedIds) idx to p else null }
                else pages.mapIndexed { idx, p -> idx to p }
            }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                LazyColumn(
                    state = listState,
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("vertical_document_reader")
                ) {
                    itemsIndexed(displayedPages, key = { _, pair -> pair.second.id }) { _, (origIdx, page) ->
                        VerticalDocumentPageCard(
                            page = page,
                            pageNumber = origIdx + 1,
                            totalPages = pages.size,
                            isFocused = origIdx == currentPageIndex,
                            isBookmarked = page.id in validBookmarkedIds,
                            watermarkText = docWithPages.document.watermarkText,
                            comfortMode = readingComfortMode,
                            onZoomClick = { readerPageIndex = origIdx },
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
                            if (relatedMatches.isNotEmpty()) {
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
            }

            // Inline Active-Page Management Strip + Auto-Scrolling Thumbnail Quick-Jump Strip
            if (pages.isNotEmpty()) {
                val stripListState = rememberLazyListState()
                LaunchedEffect(currentPageIndex) {
                    if (currentPageIndex in pages.indices) {
                        stripListState.animateScrollToItem((currentPageIndex - 1).coerceAtLeast(0))
                    }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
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
                                imageVector = Icons.Rounded.RotateRight,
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
        FullscreenSwipeReaderDialog(
            pages = pages,
            initialPageIndex = startIdx,
            extractedText = docWithPages.document.extractedText,
            initialComfortMode = readingComfortMode,
            onComfortModeChange = { readingComfortMode = it },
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
                        galleryPicker.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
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
                        pdfAppendLauncher.launch(arrayOf("application/pdf"))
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
        ModalBottomSheet(onDismissRequest = { showReorderSheet = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 8.dp)
            ) {
                Text("Sayfa Sırasını Düzenle", style = MaterialTheme.typography.titleLarge)
                Spacer(modifier = Modifier.height(12.dp))
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.height(320.dp)
                ) {
                    itemsIndexed(pages, key = { _, p -> p.id }) { idx, page ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            color = MaterialTheme.colorScheme.surface
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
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
    }

    // AI Summary Sheet
    if (showSummarySheet) {
        ModalBottomSheet(
            onDismissRequest = {
                showSummarySheet = false
                onDismissAiSummary()
            }
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Yapay Zeka Belge Özeti", style = MaterialTheme.typography.titleLarge)
                }

                when (summaryState) {
                    AiSummaryUiState.Idle, AiSummaryUiState.Loading -> {
                        Row(
                            modifier = Modifier.padding(vertical = 24.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.5.dp)
                            Spacer(modifier = Modifier.width(12.dp))
                            Text("Belge içeriği analiz ediliyor…", style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                    is AiSummaryUiState.Error -> {
                        Surface(
                            color = MaterialTheme.colorScheme.errorContainer,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    Icons.Rounded.ErrorOutline,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onErrorContainer
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = summaryState.message,
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }
                        }
                    }
                    is AiSummaryUiState.Success -> {
                        val s = summaryState.summary
                        if (s.title.isNotBlank()) {
                            Text(
                                text = s.title,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        if (s.detectedDate.isNotBlank() || s.detectedAmount.isNotBlank()) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                if (s.detectedDate.isNotBlank()) {
                                    Surface(
                                        color = MaterialTheme.colorScheme.primaryContainer,
                                        shape = RoundedCornerShape(8.dp)
                                    ) {
                                        Text(
                                            text = "Tarih: ${s.detectedDate}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                                if (s.detectedAmount.isNotBlank()) {
                                    Surface(
                                        color = MaterialTheme.colorScheme.tertiaryContainer,
                                        shape = RoundedCornerShape(8.dp)
                                    ) {
                                        Text(
                                            text = "Tutar: ${s.detectedAmount}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onTertiaryContainer,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                            }
                        }
                        Text(text = s.summary, style = MaterialTheme.typography.bodyMedium)
                        if (s.keyPoints.isNotEmpty()) {
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                s.keyPoints.forEach { point ->
                                    Text(
                                        text = "• $point",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                        if (s.title.isNotBlank() && s.title != docWithPages.document.title) {
                            TextButton(
                                onClick = {
                                    onRename(s.title)
                                    showSummarySheet = false
                                    onDismissAiSummary()
                                }
                            ) {
                                Text("Önerilen başlığı uygula: \"${s.title}\"")
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
            }
        }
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
                createPdfLauncher.launch("$exportName.pdf")
            },
            onShare = { opts ->
                activePdfOptions = opts
                showPdfExportSheet = false
                onSharePdfAdvanced(opts)
            },
            onDismiss = { showPdfExportSheet = false },
            hasOcrText = docWithPages.document.extractedText.isNotBlank(),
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
            onApply = { filter, brightness, contrast ->
                showBatchFilterSheet = false
                onApplyFilterToAllPages(filter, brightness, contrast)
            },
            onDismiss = { showBatchFilterSheet = false }
        )
    }

    // Document Notes & Saved OCR Text Sheet
    if (showNotesSheet) {
        var noteDraft by remember(docWithPages.document.extractedText) {
            mutableStateOf(docWithPages.document.extractedText)
        }
        ModalBottomSheet(
            onDismissRequest = { showNotesSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.NoteAlt,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Belge Notları / OCR Metni", style = MaterialTheme.typography.titleLarge)
                    }
                    if (noteDraft.isNotBlank()) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = {
                                    clipboard.setText(AnnotatedString(noteDraft))
                                    Toast.makeText(detailContext, "Metin kopyalandı", Toast.LENGTH_SHORT).show()
                                },
                                modifier = Modifier.testTag("doc_notes_copy_button")
                            ) {
                                Icon(Icons.Rounded.ContentCopy, contentDescription = "Metni kopyala")
                            }
                            IconButton(
                                onClick = {
                                    val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(Intent.EXTRA_SUBJECT, docWithPages.document.title)
                                        putExtra(Intent.EXTRA_TEXT, noteDraft)
                                    }
                                    detailContext.startActivity(Intent.createChooser(sendIntent, "Metni Paylaş"))
                                },
                                modifier = Modifier.testTag("doc_notes_share_button")
                            ) {
                                Icon(Icons.Rounded.Share, contentDescription = "Metni paylaş")
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = noteDraft,
                    onValueChange = { noteDraft = it },
                    placeholder = { Text("Bu belgeye ait notlar veya OCR metni…") },
                    minLines = 5,
                    maxLines = 10,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("doc_notes_input")
                )

                Text(
                    text = "Kaydedilen notlar ve OCR metinleri ana ekran ile Dosyalar aramasında otomatik taranır.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                if (currentPage != null) {
                    TextButton(
                        onClick = {
                            showNotesSheet = false
                            onOpenOcrForPage(currentPage)
                        },
                        modifier = Modifier.testTag("doc_notes_rescan_page_ocr_button")
                    ) {
                        Icon(Icons.Rounded.TextFields, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Aktif Sayfayı OCR ile Yeniden Tara")
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    TextButton(
                        onClick = { showNotesSheet = false },
                        modifier = Modifier.weight(1f)
                    ) { Text("İptal") }
                    Button(
                        onClick = {
                            onUpdateNotes(noteDraft)
                            showNotesSheet = false
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("doc_notes_save_button")
                    ) { Text("Kaydet") }
                }
                Spacer(modifier = Modifier.height(6.dp))
            }
        }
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
                clipboard.setText(AnnotatedString(text))
                Toast.makeText(detailContext, "Not/OCR metni kopyalandı", Toast.LENGTH_SHORT).show()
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

    // AI Receipt Extraction Sheet
    if (showReceiptSheet) {
        ModalBottomSheet(
            onDismissRequest = {
                showReceiptSheet = false
                onDismissReceiptState()
            }
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.ReceiptLong, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Fiş / Fatura Yapay Zeka Analizi", style = MaterialTheme.typography.titleLarge)
                }

                when (receiptState) {
                    ReceiptAnalyzeUiState.Idle, is ReceiptAnalyzeUiState.Loading -> {
                        Row(
                            modifier = Modifier.padding(vertical = 24.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.5.dp)
                            Spacer(modifier = Modifier.width(12.dp))
                            Text("Tutar, KDV ve tarih çıkarılıyor…", style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                    is ReceiptAnalyzeUiState.Error -> {
                        Surface(
                            color = MaterialTheme.colorScheme.errorContainer,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = receiptState.message,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.padding(14.dp)
                            )
                        }
                    }
                    is ReceiptAnalyzeUiState.Success -> {
                        val r = receiptState.data
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                ReceiptFieldRow("Satıcı / Firma", r.merchant.ifBlank { "—" })
                                ReceiptFieldRow("Tarih", r.dateText.ifBlank { "—" })
                                ReceiptFieldRow("KDV", if (r.vatAmount.isNotBlank()) "${r.vatAmount} ${r.currency}" else "—")
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                ReceiptFieldRow(
                                    label = "Toplam Tutar",
                                    value = if (r.totalAmount.isNotBlank()) "${r.totalAmount} ${r.currency}" else "—",
                                    emphasized = true
                                )
                            }
                        }
                        Text(
                            text = "Bu bilgiler belgeye kaydedildi ve Araçlar > Fiş Raporu bölümüne eklendi.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
                Button(
                    onClick = {
                        showReceiptSheet = false
                        onDismissReceiptState()
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                ) { Text("Tamam") }
                Spacer(modifier = Modifier.height(8.dp))
            }
        }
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
        ModalBottomSheet(
            onDismissRequest = onClearQualityAudit,
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Rounded.FactCheck, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Text(
                        text = "Tarama Kalitesi & Belge Kontrolü",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                }

                when {
                    qualityAuditState.isRunning -> {
                        Row(
                            modifier = Modifier.padding(vertical = 24.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.5.dp)
                            Text("Sayfa netliği, kontrast, ışık ve arşiv eksikleri denetleniyor…")
                        }
                    }
                    !qualityAuditState.errorMessage.isNullOrBlank() -> {
                        Surface(
                            color = MaterialTheme.colorScheme.errorContainer,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = qualityAuditState.errorMessage,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.padding(14.dp)
                            )
                        }
                    }
                    qualityAuditState.result != null -> {
                        val res = qualityAuditState.result
                        val sevColor = when (res.severity) {
                            QualityAuditSeverity.PASS -> Color(0xFF15803D)
                            QualityAuditSeverity.WARN -> Color(0xFFD97706)
                            QualityAuditSeverity.FAIL -> Color(0xFFDC2626)
                        }
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = sevColor.copy(alpha = 0.09f),
                            border = BorderStroke(1.dp, sevColor.copy(alpha = 0.30f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("quality_audit_summary_card")
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = sevColor
                                ) {
                                    Text(
                                        text = "${res.overallScore}/100",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = res.severity.label,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = sevColor
                                    )
                                    Text(
                                        text = "${res.pageMetrics.size} sayfa analiz edildi",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            AuditReadinessChip("OCR Metni", res.hasOcrText)
                            AuditReadinessChip("Durum Etiketi", res.hasWorkflowStatus)
                            AuditReadinessChip("Etiket / Hatırlatma", res.hasTagsOrReminder)
                        }

                        if (!res.hasOcrText && pages.isNotEmpty()) {
                            Button(
                                onClick = {
                                    onClearQualityAudit()
                                    onBatchOcrDocument()
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("quality_audit_run_ocr_button")
                            ) {
                                Icon(Icons.Rounded.TextFields, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Eksik OCR Taramasını Başlat")
                            }
                        }

                        if (res.recommendations.isNotEmpty()) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = "Öneriler & Kontroller",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    res.recommendations.forEach { rec ->
                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Text("•", fontWeight = FontWeight.Bold, color = sevColor)
                                            Text(rec, style = MaterialTheme.typography.bodySmall)
                                        }
                                    }
                                }
                            }
                        }

                        res.pageMetrics.forEach { pm ->
                            val pmColor = when (pm.severity) {
                                QualityAuditSeverity.PASS -> Color(0xFF15803D)
                                QualityAuditSeverity.WARN -> Color(0xFFD97706)
                                QualityAuditSeverity.FAIL -> Color(0xFFDC2626)
                            }
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("quality_audit_page_${pm.pageNumber}")
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "Sayfa ${pm.pageNumber} (${pm.widthPx}×${pm.heightPx} px)",
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = pm.severity.label,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = pmColor
                                        )
                                    }
                                    Text(
                                        text = "Netlik %${pm.sharpnessScore} • Kontrast %${pm.contrastScore} • Işık %${pm.brightnessScore}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    if (pm.issues.isNotEmpty()) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Icon(
                                                Icons.Rounded.WarningAmber,
                                                contentDescription = null,
                                                tint = pmColor,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Text(
                                                text = pm.issues.joinToString(" • "),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = pmColor
                                            )
                                        }
                                        val targetPage = pages.firstOrNull { it.id == pm.pageId }
                                        if (targetPage != null) {
                                            TextButton(
                                                onClick = {
                                                    onClearQualityAudit()
                                                    onEditPage(targetPage)
                                                },
                                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                                modifier = Modifier.testTag("quality_audit_fix_page_${pm.pageNumber}")
                                            ) {
                                                Text("Sayfayı Düzenle / Filtre Uygula")
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                Button(
                    onClick = onClearQualityAudit,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("quality_audit_close_button")
                ) { Text("Kapat") }
                Spacer(modifier = Modifier.height(8.dp))
            }
        }
    }

    if (showStatusDialog) {
        AlertDialog(
            onDismissRequest = { showStatusDialog = false },
            title = { Text("Belge Durum Etiketi") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    DocumentWorkflowStatus.entries.forEach { st ->
                        val isSelected = st == workflowStatus
                        val dotColor = Color(st.colorArgb)
                        Surface(
                            onClick = {
                                onChangeWorkflowStatus(st)
                                showStatusDialog = false
                            },
                            shape = RoundedCornerShape(12.dp),
                            color = if (isSelected) dotColor.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surfaceContainer,
                            border = if (isSelected) BorderStroke(1.dp, dotColor.copy(alpha = 0.5f)) else null,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("status_option_${st.key.lowercase()}")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(12.dp)
                                        .clip(CircleShape)
                                        .background(dotColor)
                                )
                                Text(
                                    text = st.label,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.weight(1f)
                                )
                                if (isSelected) {
                                    Icon(
                                        imageVector = Icons.Rounded.CheckCircle,
                                        contentDescription = "Seçili",
                                        tint = dotColor,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showStatusDialog = false }) {
                    Text("Kapat")
                }
            }
        )
    }

    // One-Tap Quick Share Presets Sheet
    if (showQuickShareSheet) {
        ModalBottomSheet(
            onDismissRequest = { showQuickShareSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.Bolt,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Tek Dokunuşla Hızlı Paylaş", style = MaterialTheme.typography.titleLarge)
                }
                Text(
                    text = "Seçtiğiniz profil ile PDF otomatik hazırlanır ve paylaşım menüsü açılır.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                QuickSharePreset.entries.forEach { preset ->
                    val icon = when (preset) {
                        QuickSharePreset.WHATSAPP -> Icons.Rounded.Share
                        QuickSharePreset.EMAIL -> Icons.Rounded.Description
                        QuickSharePreset.PRINT -> Icons.Rounded.Print
                        QuickSharePreset.ECO_TWO_UP -> Icons.Rounded.GridView
                    }
                    Surface(
                        onClick = {
                            showQuickShareSheet = false
                            activePdfOptions = activePdfOptions.applyQuickPreset(
                                preset = preset,
                                hasOcrText = docWithPages.document.extractedText.isNotBlank()
                            )
                            onQuickSharePreset(preset, activePdfOptions)
                        },
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("quick_share_preset_${preset.name.lowercase()}")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(42.dp)
                                    .background(MaterialTheme.colorScheme.primaryContainer, RoundedCornerShape(12.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = preset.label,
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = preset.label,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = preset.subtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Icon(
                                imageVector = Icons.Rounded.Share,
                                contentDescription = "Paylaş",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun QuickMetadataDialog(
    initialCategory: DocumentCategory,
    initialTags: List<String>,
    initialNotes: String,
    onCopyNotes: (String) -> Unit,
    onSave: (DocumentCategory, List<String>, String) -> Unit,
    onDismiss: () -> Unit
) {
    var selectedCategory by remember(initialCategory) { mutableStateOf(initialCategory) }
    var selectedTags by remember(initialTags) { mutableStateOf(initialTags.toSet()) }
    var customTag by remember { mutableStateOf("") }
    var notesDraft by remember(initialNotes) { mutableStateOf(initialNotes) }
    val presetTags = remember { listOf("Acil", "Ödendi", "Muhasebe", "Resmi", "Arşiv") }
    val tagChoices = remember(selectedTags) { (presetTags + selectedTags).distinct() }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Hızlı Belge Düzenle") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("Kategori", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    DocumentCategory.selectableCategories.forEach { cat ->
                        FilterChip(
                            selected = selectedCategory == cat,
                            onClick = { selectedCategory = cat },
                            label = { Text(cat.label) },
                            modifier = Modifier.testTag("quick_meta_cat_${cat.key.lowercase()}")
                        )
                    }
                }
                HorizontalDivider()
                Text("Etiketler", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = customTag,
                        onValueChange = { customTag = it },
                        placeholder = { Text("Etiket ekle…") },
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("quick_meta_tag_input")
                    )
                    TextButton(
                        onClick = {
                            val clean = customTag.trim().replace(",", "")
                            if (clean.isNotEmpty()) {
                                selectedTags = selectedTags + clean
                                customTag = ""
                            }
                        },
                        enabled = customTag.isNotBlank(),
                        modifier = Modifier.testTag("quick_meta_tag_add_btn")
                    ) { Text("Ekle") }
                }
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    tagChoices.forEach { tag ->
                        val isSel = selectedTags.any { it.equals(tag, ignoreCase = true) }
                        FilterChip(
                            selected = isSel,
                            onClick = {
                                selectedTags = if (isSel) {
                                    selectedTags.filterNot { it.equals(tag, ignoreCase = true) }.toSet()
                                } else {
                                    selectedTags + tag
                                }
                            },
                            label = { Text("#$tag") }
                        )
                    }
                }
                HorizontalDivider()
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Notlar / OCR Metni", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                    if (notesDraft.isNotBlank()) {
                        TextButton(
                            onClick = { onCopyNotes(notesDraft) },
                            modifier = Modifier.testTag("quick_meta_copy_notes_btn")
                        ) {
                            Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Kopyala")
                        }
                    }
                }
                OutlinedTextField(
                    value = notesDraft,
                    onValueChange = { notesDraft = it },
                    placeholder = { Text("Kısa not veya OCR metni…") },
                    minLines = 3,
                    maxLines = 6,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("quick_meta_notes_input")
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val pending = customTag.trim().replace(",", "")
                    val finalTags = if (pending.isNotEmpty()) (selectedTags + pending).toList() else selectedTags.toList()
                    onSave(selectedCategory, finalTags, notesDraft)
                },
                modifier = Modifier.testTag("quick_meta_save_button")
            ) { Text("Kaydet") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("İptal") }
        }
    )
}

@Composable
private fun PageTransferDocumentDialog(
    pageNumber: Int,
    candidateDocuments: List<DocumentWithPages>,
    onConfirm: (targetDocId: Long, move: Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    var moveMode by remember { mutableStateOf(true) }
    var searchFilter by remember { mutableStateOf("") }
    val filtered = remember(candidateDocuments, searchFilter) {
        val q = searchFilter.trim()
        if (q.isEmpty()) candidateDocuments
        else candidateDocuments.filter {
            com.example.ui.components.matchesDocumentTurkishQuery(
                title = it.document.title,
                extractedText = "",
                tags = it.document.tags,
                merchant = it.document.receiptMerchant,
                query = q,
                ocrOnly = false
            )
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Sayfa $pageNumber Başka Belgeye") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = moveMode,
                        onClick = { moveMode = true },
                        label = { Text("Taşı") },
                        modifier = Modifier.testTag("page_transfer_mode_move")
                    )
                    FilterChip(
                        selected = !moveMode,
                        onClick = { moveMode = false },
                        label = { Text("Kopyala") },
                        modifier = Modifier.testTag("page_transfer_mode_copy")
                    )
                }
                Text(
                    text = if (moveMode) {
                        "Sayfa bu belgeden çıkarılıp seçilen belgenin sonuna eklenir."
                    } else {
                        "Sayfanın bağımsız bir kopyası seçilen belgenin sonuna eklenir."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (candidateDocuments.size > 4) {
                    OutlinedTextField(
                        value = searchFilter,
                        onValueChange = { searchFilter = it },
                        placeholder = { Text("Hedef belge ara…") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("page_transfer_search_input")
                    )
                }
                if (filtered.isEmpty()) {
                    Text(
                        text = if (candidateDocuments.isEmpty()) {
                            "Aktarım yapılacak başka belge yok."
                        } else {
                            "Eşleşen belge bulunamadı."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(220.dp)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        filtered.forEach { target ->
                            Surface(
                                onClick = { onConfirm(target.document.id, moveMode) },
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("page_transfer_target_${target.document.id}")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Description,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = target.document.title,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Medium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${DocumentCategory.fromKey(target.document.categoryKey).label} • ${target.pages.size} sayfa",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.DriveFileMove,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("İptal") }
        }
    )
}

@Composable
private fun ReceiptFieldRow(label: String, value: String, emphasized: Boolean = false) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = if (emphasized) MaterialTheme.typography.titleSmall else MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = if (emphasized) MaterialTheme.typography.titleMedium else MaterialTheme.typography.bodyMedium,
            fontWeight = if (emphasized) FontWeight.Bold else FontWeight.SemiBold,
            color = if (emphasized) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TagsEditorDialog(
    initialTags: List<String>,
    onSave: (List<String>) -> Unit,
    onDismiss: () -> Unit
) {
    val presetTags = listOf("Acil", "Ödendi", "Muhasebe", "Resmi", "Arşiv")
    var selectedTags by remember { mutableStateOf(initialTags.toSet()) }
    var customInput by remember { mutableStateOf("") }

    val allOptions = remember(selectedTags) {
        (presetTags + selectedTags).distinct()
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Belge Etiketleri") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = customInput,
                        onValueChange = { customInput = it },
                        placeholder = { Text("Yeni etiket…") },
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("tags_custom_input")
                    )
                    TextButton(
                        onClick = {
                            val clean = customInput.trim().replace(",", "")
                            if (clean.isNotEmpty()) {
                                selectedTags = selectedTags + clean
                                customInput = ""
                            }
                        },
                        enabled = customInput.isNotBlank(),
                        modifier = Modifier.testTag("tags_add_button")
                    ) { Text("Ekle") }
                }
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    allOptions.forEach { tag ->
                        val isSel = selectedTags.any { it.equals(tag, ignoreCase = true) }
                        FilterChip(
                            selected = isSel,
                            onClick = {
                                selectedTags = if (isSel) {
                                    selectedTags.filterNot { it.equals(tag, ignoreCase = true) }.toSet()
                                } else {
                                    selectedTags + tag
                                }
                            },
                            label = { Text("#$tag") },
                            modifier = Modifier.testTag("tag_chip_${tag.lowercase()}")
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val pending = customInput.trim().replace(",", "")
                    val finalList = if (pending.isNotEmpty()) (selectedTags + pending).toList() else selectedTags.toList()
                    onSave(finalList)
                },
                modifier = Modifier.testTag("tags_save_button")
            ) { Text("Kaydet") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("İptal") }
        }
    )
}

@Composable
private fun VerticalDocumentPageCard(
    page: PageEntity,
    pageNumber: Int,
    totalPages: Int,
    isFocused: Boolean,
    isBookmarked: Boolean = false,
    watermarkText: String,
    comfortMode: ReaderVisualComfortMode,
    onZoomClick: () -> Unit,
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
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 780.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Surface(
            shape = RoundedCornerShape(8.dp),
            color = comfortMode.pageSurfaceColor(),
            shadowElevation = if (isFocused) 6.dp else 2.dp,
            border = BorderStroke(
                width = if (isFocused && totalPages > 1) 1.5.dp else 1.dp,
                color = if (isFocused && totalPages > 1) {
                    MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
                } else {
                    MaterialTheme.colorScheme.outlineVariant
                }
            ),
            modifier = Modifier
                .fillMaxWidth()
                .clickable { onZoomClick() }
                .testTag("doc_page_card_$pageNumber")
        ) {
            Box(modifier = Modifier.fillMaxWidth()) {
                if (readablePath != null) {
                    AsyncImage(
                        model = File(readablePath!!),
                        contentDescription = "Belge sayfası $pageNumber",
                        contentScale = ContentScale.FillWidth,
                        colorFilter = comfortMode.toColorFilter(),
                        modifier = Modifier.fillMaxWidth()
                    )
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

                if (watermarkText.isNotBlank()) {
                    Box(
                        modifier = Modifier.matchParentSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = watermarkText.uppercase(),
                            style = MaterialTheme.typography.displaySmall,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF0F172A).copy(alpha = 0.16f),
                            modifier = Modifier.rotate(-28f)
                        )
                    }
                }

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
                                if (isBookmarked) Color(0xFFD97706).copy(alpha = 0.92f)
                                else Color.Black.copy(alpha = 0.45f)
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (isBookmarked) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                            contentDescription = if (isBookmarked) "Yer imini kaldır" else "Sayfaya yer imi ekle",
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                // Subtle top-right quick-edit pills
                Row(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(8.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        onClick = onAnnotateClick,
                        shape = RoundedCornerShape(10.dp),
                        color = Color.Black.copy(alpha = 0.48f)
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
                        color = Color.Black.copy(alpha = 0.48f)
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
                        color = Color.Black.copy(alpha = 0.48f)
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DocumentReminderDialog(
    initialReminderAt: Long?,
    initialNote: String,
    onSave: (Long, String) -> Unit,
    onClear: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val defaultTrigger = remember(initialReminderAt) {
        initialReminderAt ?: (System.currentTimeMillis() + 7L * 24L * 60L * 60L * 1000L)
    }
    var selectedTimeMs by remember(defaultTrigger) { mutableStateOf(defaultTrigger) }
    var note by remember(initialNote) { mutableStateOf(initialNote) }
    var pendingSave by remember { mutableStateOf(false) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) {
        if (pendingSave) {
            pendingSave = false
            onSave(selectedTimeMs, note)
        }
    }

    val dateFmt = remember { SimpleDateFormat("dd MMM yyyy, HH:mm", Locale("tr", "TR")) }

    fun setOffsetDays(days: Int) {
        val cal = Calendar.getInstance().apply {
            add(Calendar.DAY_OF_YEAR, days)
            set(Calendar.HOUR_OF_DAY, 10)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        selectedTimeMs = cal.timeInMillis
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Rounded.Alarm, contentDescription = null) },
        title = { Text("Belge Hatırlatıcısı") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "Seçili tarih: ${dateFmt.format(Date(selectedTimeMs))}",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary
                )

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    val presets = listOf(
                        "Yarın" to 1,
                        "1 Hafta" to 7,
                        "1 Ay" to 30,
                        "6 Ay" to 180,
                        "1 Yıl" to 365
                    )
                    presets.forEach { (label, days) ->
                        FilterChip(
                            selected = false,
                            onClick = { setOffsetDays(days) },
                            label = { Text(label) }
                        )
                    }
                }

                TextButton(
                    onClick = {
                        val cal = Calendar.getInstance().apply { timeInMillis = selectedTimeMs }
                        DatePickerDialog(
                            context,
                            { _, year, month, dayOfMonth ->
                                val updated = Calendar.getInstance().apply {
                                    set(Calendar.YEAR, year)
                                    set(Calendar.MONTH, month)
                                    set(Calendar.DAY_OF_MONTH, dayOfMonth)
                                    set(Calendar.HOUR_OF_DAY, 10)
                                    set(Calendar.MINUTE, 0)
                                    set(Calendar.SECOND, 0)
                                    set(Calendar.MILLISECOND, 0)
                                }
                                selectedTimeMs = updated.timeInMillis
                            },
                            cal.get(Calendar.YEAR),
                            cal.get(Calendar.MONTH),
                            cal.get(Calendar.DAY_OF_MONTH)
                        ).show()
                    },
                    modifier = Modifier.testTag("reminder_pick_custom_date")
                ) {
                    Text("Takvimden Tarih Seç")
                }

                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Hatırlatma notu (isteğe bağlı)") },
                    placeholder = { Text("Örn: Son ödeme veya garanti bitişi") },
                    maxLines = 2,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("reminder_note_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                        !ReminderScheduler.hasNotificationPermission(context)
                    ) {
                        pendingSave = true
                        notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    } else {
                        onSave(selectedTimeMs, note)
                    }
                },
                modifier = Modifier.testTag("reminder_save_button")
            ) {
                Text("Kaydet")
            }
        },
        dismissButton = {
            Row {
                if (initialReminderAt != null) {
                    TextButton(
                        onClick = onClear,
                        modifier = Modifier.testTag("reminder_remove_button")
                    ) {
                        Text("Kaldır", color = MaterialTheme.colorScheme.error)
                    }
                }
                TextButton(onClick = onDismiss) {
                    Text("İptal")
                }
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun BatchFilterBottomSheet(
    pageCount: Int,
    onApply: (ScanFilter, Float, Float) -> Unit,
    onDismiss: () -> Unit
) {
    var selectedFilter by remember { mutableStateOf(ScanFilter.AUTO) }
    var brightness by remember { mutableFloatStateOf(0f) }
    var contrast by remember { mutableFloatStateOf(1f) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.AutoFixHigh,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "Tüm Sayfalara Filtre Uygula",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
            }
            Text(
                text = "Seçilen filtre ve ton ayarları $pageCount sayfanın tamamına orijinal görüntü üzerinden yeniden uygulanır.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                ScanFilter.entries.forEach { filter ->
                    FilterChip(
                        selected = selectedFilter == filter,
                        onClick = { selectedFilter = filter },
                        label = { Text(filter.shortLabel) },
                        modifier = Modifier.testTag("batch_filter_chip_${filter.name.lowercase()}")
                    )
                }
            }

            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Parlaklık", style = MaterialTheme.typography.labelMedium)
                    Text(
                        "${(brightness * 100).toInt()}%",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Slider(
                    value = brightness,
                    onValueChange = { brightness = it },
                    valueRange = -0.35f..0.35f,
                    modifier = Modifier.testTag("batch_filter_brightness_slider")
                )
            }

            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Kontrast", style = MaterialTheme.typography.labelMedium)
                    Text(
                        "${(contrast * 100).toInt()}%",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Slider(
                    value = contrast,
                    onValueChange = { contrast = it },
                    valueRange = 0.7f..1.5f,
                    modifier = Modifier.testTag("batch_filter_contrast_slider")
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f)
                ) {
                    Text("İptal")
                }
                Button(
                    onClick = { onApply(selectedFilter, brightness, contrast) },
                    modifier = Modifier
                        .weight(1.4f)
                        .height(48.dp)
                        .testTag("batch_filter_apply_button")
                ) {
                    Text("$pageCount Sayfaya Uygula")
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun OfficialStampBottomSheet(
    page: PageEntity,
    onApply: (
        stampText: String,
        includeDate: Boolean,
        customDateText: String,
        colorArgb: Int,
        centerNormX: Float,
        centerNormY: Float,
        scaleFraction: Float,
        rotationDegrees: Float
    ) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val readablePath by produceState<String?>(initialValue = null, page.processedPath) {
        value = withContext(Dispatchers.IO) {
            VaultSecurityManager.resolveReadablePath(context, page.processedPath)
        }
    }

    val todayFormatted = remember {
        SimpleDateFormat("dd.MM.yyyy", Locale("tr", "TR")).format(Date())
    }
    var selectedPreset by remember { mutableStateOf<OfficialStampPreset?>(OfficialStampPreset.APPROVED) }
    var stampText by remember { mutableStateOf(OfficialStampPreset.APPROVED.label) }
    var includeDate by remember { mutableStateOf(true) }
    var customDate by remember { mutableStateOf(todayFormatted) }
    var selectedColorArgb by remember { mutableStateOf(OfficialStampPreset.APPROVED.colorArgb) }
    var centerX by remember { mutableFloatStateOf(0.70f) }
    var centerY by remember { mutableFloatStateOf(0.80f) }
    var scaleFrac by remember { mutableFloatStateOf(0.36f) }
    var rotationDeg by remember { mutableFloatStateOf(-14f) }

    val colorChoices = listOf(
        0xFF0F766E.toInt() to "Zümrüt",
        0xFFDC2626.toInt() to "Kırmızı",
        0xFF1D4ED8.toInt() to "Lacivert",
        0xFF15803D.toInt() to "Yeşil",
        0xFFD97706.toInt() to "Kehribar",
        0xFF334155.toInt() to "Antrasit"
    )

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Verified,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "Resmi Damga & Tarih Ekle",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
            }

            // Interactive Page Placement Preview
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(220.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(14.dp))
                    .pointerInput(Unit) {
                        detectTapGestures { offset ->
                            centerX = (offset.x / size.width.coerceAtLeast(1)).coerceIn(0.14f, 0.86f)
                            centerY = (offset.y / size.height.coerceAtLeast(1)).coerceIn(0.12f, 0.88f)
                        }
                    }
                    .testTag("official_stamp_preview_box")
            ) {
                if (readablePath != null) {
                    AsyncImage(
                        model = File(readablePath!!),
                        contentDescription = "Damga önizleme sayfası",
                        contentScale = ContentScale.FillBounds,
                        modifier = Modifier.fillMaxSize()
                    )
                }

                // Live visual rubber stamp indicator positioned by normalized coordinates
                androidx.compose.foundation.layout.BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                    val boxW = maxWidth
                    val boxH = maxHeight
                    val stampColor = Color(selectedColorArgb)
                    val stampLabel = stampText.trim().ifBlank { "ONAYLANDI" }.uppercase(Locale("tr", "TR"))
                    val xOffset = (boxW * centerX) - (boxW * (scaleFrac * 0.5f))
                    val yOffset = (boxH * centerY) - 24.dp

                    Surface(
                        color = stampColor.copy(alpha = 0.12f),
                        border = BorderStroke(2.dp, stampColor),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .padding(
                                start = xOffset.coerceIn(4.dp, (boxW - 110.dp).coerceAtLeast(4.dp)),
                                top = yOffset.coerceIn(4.dp, (boxH - 54.dp).coerceAtLeast(4.dp))
                            )
                            .rotate(rotationDeg)
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = stampLabel,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = stampColor,
                                maxLines = 1
                            )
                            if (includeDate && customDate.isNotBlank()) {
                                Text(
                                    text = customDate.trim(),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = stampColor,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }

                Surface(
                    color = Color.Black.copy(alpha = 0.58f),
                    shape = RoundedCornerShape(999.dp),
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(8.dp)
                ) {
                    Text(
                        text = "Konumu seçmek için sayfa üzerine dokunun",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            // Preset Stamp Chips
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                OfficialStampPreset.entries.forEach { preset ->
                    FilterChip(
                        selected = selectedPreset == preset && stampText.equals(preset.label, ignoreCase = true),
                        onClick = {
                            selectedPreset = preset
                            stampText = preset.label
                            selectedColorArgb = preset.colorArgb
                        },
                        label = { Text(preset.label, style = MaterialTheme.typography.labelSmall) },
                        modifier = Modifier.testTag("stamp_preset_${preset.name.lowercase()}")
                    )
                }
            }

            OutlinedTextField(
                value = stampText,
                onValueChange = {
                    stampText = it.take(24)
                    selectedPreset = null
                },
                label = { Text("Damga Metni") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("official_stamp_text_input")
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Switch(
                        checked = includeDate,
                        onCheckedChange = { includeDate = it },
                        modifier = Modifier.testTag("official_stamp_date_switch")
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Tarih ekle", style = MaterialTheme.typography.titleSmall)
                }
                if (includeDate) {
                    OutlinedTextField(
                        value = customDate,
                        onValueChange = { customDate = it.take(16) },
                        label = { Text("Tarih") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1.1f)
                            .testTag("official_stamp_date_input")
                    )
                }
            }

            // Ink Color Selector (48.dp touch target preserved)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Mürekkep Rengi", style = MaterialTheme.typography.labelMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    colorChoices.forEach { (argb, name) ->
                        val isSelected = selectedColorArgb == argb
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .clickable { selectedColorArgb = argb }
                                .testTag("stamp_color_$name"),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(if (isSelected) 30.dp else 24.dp)
                                    .clip(CircleShape)
                                    .background(Color(argb))
                                    .border(
                                        width = if (isSelected) 2.5.dp else 1.dp,
                                        color = if (isSelected) MaterialTheme.colorScheme.onSurface else Color.White,
                                        shape = CircleShape
                                    )
                            )
                        }
                    }
                }
            }

            Column {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Boyut", style = MaterialTheme.typography.labelMedium)
                    Text("${(scaleFrac * 100).toInt()}%", style = MaterialTheme.typography.labelMedium)
                }
                Slider(
                    value = scaleFrac,
                    onValueChange = { scaleFrac = it },
                    valueRange = 0.22f..0.55f
                )
            }

            Column {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Eğim", style = MaterialTheme.typography.labelMedium)
                    Text("${rotationDeg.toInt()}°", style = MaterialTheme.typography.labelMedium)
                }
                Slider(
                    value = rotationDeg,
                    onValueChange = { rotationDeg = it },
                    valueRange = -25f..25f
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f)
                ) {
                    Text("İptal")
                }
                Button(
                    onClick = {
                        onApply(
                            stampText,
                            includeDate,
                            customDate,
                            selectedColorArgb,
                            centerX,
                            centerY,
                            scaleFrac,
                            rotationDeg
                        )
                    },
                    enabled = stampText.isNotBlank(),
                    modifier = Modifier
                        .weight(1.5f)
                        .height(48.dp)
                        .testTag("official_stamp_apply_button")
                ) {
                    Text("Damgayı Uygula")
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
        }
    }
}

@Composable
private fun AuditReadinessChip(label: String, isReady: Boolean) {
    val tint = if (isReady) Color(0xFF15803D) else Color(0xFFD97706)
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = tint.copy(alpha = 0.11f),
        border = BorderStroke(1.dp, tint.copy(alpha = 0.25f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                imageVector = if (isReady) Icons.Rounded.CheckCircle else Icons.Rounded.ErrorOutline,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = if (isReady) "$label: Tamam" else "$label: Eksik",
                style = MaterialTheme.typography.labelSmall,
                color = tint,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}
