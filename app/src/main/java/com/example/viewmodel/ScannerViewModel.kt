package com.example.viewmodel

import android.app.Application
import android.app.PendingIntent
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.backup.BackupArchiveManager
import com.example.backup.DriveAuthOutcome
import com.example.backup.DriveBackupFile
import com.example.backup.GoogleDriveBackupClient
import com.example.data.AppDatabase
import com.example.data.AppSettings
import com.example.data.DocumentChecklistStore
import com.example.data.DocumentRepository
import com.example.data.DocumentStatusStore
import com.example.data.DocumentWithPages
import com.example.data.FolderEntity
import com.example.data.PageEntity
import com.example.data.SavedPageInput
import com.example.data.SettingsPreferences
import com.example.data.SignatureEntity
import com.example.data.toQuad
import com.example.reminders.ReminderScheduler
import com.example.security.VaultSecurityManager
import com.example.scanner.AiAudioSummaryOutcome
import com.example.scanner.AiAudioSummaryResult
import com.example.scanner.AiBusinessCardData
import com.example.scanner.AiBusinessCardOutcome
import com.example.scanner.AiChecklistExtractOutcome
import com.example.scanner.AiCompareOutcome
import com.example.scanner.AiContractAnalysis
import com.example.scanner.AiContractOutcome
import com.example.scanner.AiCornerOutcome
import com.example.scanner.AiDeadlineOutcome
import com.example.scanner.AiDocumentAnalyzer
import com.example.scanner.AiDocumentCompareResult
import com.example.scanner.AiDocumentSummary
import com.example.scanner.AiExtractedDeadline
import com.example.scanner.AiHandwritingOutcome
import com.example.scanner.AiImageCleanupOutcome
import com.example.scanner.AiKeyEntitiesOutcome
import com.example.scanner.AiKeyEntitiesResult
import com.example.scanner.AiMeetingMinutesOutcome
import com.example.scanner.AiMeetingMinutesResult
import com.example.scanner.AiMetadataOutcome
import com.example.scanner.AiOcrOutcome
import com.example.scanner.AiOcrResult
import com.example.scanner.AiPiiOutcome
import com.example.scanner.AiPlainLanguageOutcome
import com.example.scanner.AiPlainLanguageResult
import com.example.scanner.AiQuickMessageOutcome
import com.example.scanner.AiQuickMessageResult
import com.example.scanner.AiReceiptData
import com.example.scanner.AiReceiptOutcome
import com.example.scanner.AiReplyDraftOutcome
import com.example.scanner.AiSearchableOcrOutcome
import com.example.scanner.AiStudyPackOutcome
import com.example.scanner.AiStudyPackResult
import com.example.scanner.AiSummaryOutcome
import com.example.scanner.AiTableOutcome
import com.example.scanner.AiTextOutcome
import com.example.scanner.AiWarrantyGuideOutcome
import com.example.scanner.AiWarrantyGuideResult
import com.example.scanner.CalendarEventHelper
import com.example.scanner.CaptureMode
import com.example.scanner.ContractClauseSeverity
import com.example.scanner.ContractRiskLevel
import com.example.scanner.DateFilter
import com.example.scanner.DeadlineEventType
import com.example.scanner.DetectedPiiItem
import com.example.scanner.DocumentCategory
import com.example.scanner.DocumentChatMessage
import com.example.scanner.DocumentChecklistItem
import com.example.scanner.DocumentEdgeDetector
import com.example.scanner.DocumentImageProcessor
import com.example.scanner.DocumentQuad
import com.example.scanner.DocumentToolsUtils
import com.example.scanner.DocumentWorkflowStatus
import com.example.scanner.DocxExporter
import com.example.scanner.ExternalPdfMergeItem
import com.example.scanner.ExternalPdfMergeResult
import com.example.scanner.ExternalPdfMergerHelper
import com.example.scanner.ExternalPdfSplitterHelper
import com.example.scanner.ExtractedPdfImage
import com.example.scanner.NamingTemplate
import com.example.scanner.NormalizedRectBox
import com.example.scanner.NormalizedStroke
import com.example.scanner.NormalizedTextStamp
import com.example.scanner.OrganizedPdfPage
import com.example.scanner.PdfCompressLevel
import com.example.scanner.PdfCompressLoadResult
import com.example.scanner.PdfCompressResult
import com.example.scanner.PdfCompressionPreset
import com.example.scanner.PdfCompressorHelper
import com.example.scanner.PdfExportOptions
import com.example.scanner.PdfExporter
import com.example.scanner.PdfImageExtractMode
import com.example.scanner.PdfImageExtractor
import com.example.scanner.PdfImporter
import com.example.scanner.PdfOrganizeLoadResult
import com.example.scanner.PdfOrganizeSaveResult
import com.example.scanner.PdfPageLayoutMode
import com.example.scanner.PdfPageOrganizerHelper
import com.example.scanner.PdfPageSize
import com.example.scanner.PdfSecurityHelper
import com.example.scanner.PdfSecurityMode
import com.example.scanner.PdfSecurityResult
import com.example.scanner.PdfSplitLoadResult
import com.example.scanner.PdfSplitMode
import com.example.scanner.PdfSplitOutputResult
import com.example.scanner.PendingScanPage
import com.example.scanner.PlainLanguageDomain
import com.example.scanner.QrArchiveLabelData
import com.example.scanner.QrArchiveLabelHelper
import com.example.scanner.QuickMessageChannel
import com.example.scanner.QuickMessageTone
import com.example.scanner.QuickSharePreset
import com.example.scanner.ReplyDraftPurpose
import com.example.scanner.ReplyDraftTone
import com.example.scanner.ScanFilter
import com.example.scanner.ScanQuality
import com.example.scanner.SearchablePdfPageLayer
import com.example.scanner.SortOrder
import com.example.scanner.ThemeMode
import com.example.scanner.TranslateLanguage
import com.example.scanner.XlsxExporter
import com.example.scanner.ZipArchiveExporter
import com.example.scanner.ZipExportResult
import com.example.data.ToolsPreferencesStore
import com.example.scanner.ExportImageFormat
import com.example.scanner.HighResDpiPreset
import com.example.scanner.HighResRenderedPage
import com.example.scanner.PdfHighResImageHelper
import com.example.scanner.RedactionStyle
import com.example.scanner.SmartRedactionHelper
import com.example.scanner.AiPresentationOutcome
import com.example.scanner.AiPresentationResult
import com.example.scanner.BatchQrSheetHelper
import com.example.scanner.BatchQrSheetLayout
import com.example.scanner.PresentationDeckHelper
import com.example.scanner.PresentationSlideCount
import com.example.scanner.AiMultiDocBriefingOutcome
import com.example.scanner.AiMultiDocBriefingResult
import com.example.scanner.DocumentQualityAuditResult
import com.example.scanner.PortfolioPdfConfig
import com.example.scanner.PortfolioPdfHelper
import com.example.scanner.QualityAuditSeverity
import com.example.scanner.ScanQualityAuditHelper
import com.example.data.WorkflowPresetsStore
import com.example.scanner.AiFormExtractOutcome
import com.example.scanner.AiFormExtractResult
import com.example.scanner.FormTemplateType
import com.example.scanner.PdfWatermarkLoadResult
import com.example.scanner.PdfWatermarkOutputResult
import com.example.scanner.PdfWatermarkStampConfig
import com.example.scanner.PdfWatermarkStampHelper
import com.example.scanner.ScanWorkflowPreset
import com.example.scanner.AiBilingualOutcome
import com.example.scanner.AiBilingualTranslateResult
import com.example.scanner.PdfNormalizeConfig
import com.example.scanner.PdfNormalizeLoadResult
import com.example.scanner.PdfNormalizeOutputResult
import com.example.scanner.PdfNormalizedPageInfo
import com.example.scanner.PdfPageNormalizerHelper
import com.example.widget.DocScannerWidgetProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

private const val TAG = "ScannerViewModel"

sealed interface AiCornerUiState {
    data object Idle : AiCornerUiState
    data object Analyzing : AiCornerUiState
    data class Detected(
        val confidence: Int,
        val note: String,
        val suggestedTitle: String,
        val suggestedCategory: DocumentCategory
    ) : AiCornerUiState
    data class Error(val message: String) : AiCornerUiState
}

sealed interface AiSummaryUiState {
    data object Idle : AiSummaryUiState
    data object Loading : AiSummaryUiState
    data class Success(val summary: AiDocumentSummary) : AiSummaryUiState
    data class Error(val message: String) : AiSummaryUiState
}

sealed interface ReceiptAnalyzeUiState {
    data object Idle : ReceiptAnalyzeUiState
    data class Loading(val documentId: Long) : ReceiptAnalyzeUiState
    data class Success(val documentId: Long, val data: AiReceiptData) : ReceiptAnalyzeUiState
    data class Error(val message: String) : ReceiptAnalyzeUiState
}

data class DocumentFilterCriteria(
    val dateFilter: DateFilter = DateFilter.ALL,
    val favoritesOnly: Boolean = false,
    val selectedTag: String? = null
) {
    val activeCount: Int
        get() = (if (dateFilter != DateFilter.ALL) 1 else 0) +
            (if (favoritesOnly) 1 else 0) +
            (if (!selectedTag.isNullOrBlank()) 1 else 0)
}

data class OcrStudioState(
    val documentId: Long? = null,
    val title: String = "OCR Metin",
    val sourceImagePath: String? = null,
    val text: String = "",
    val detectedLanguage: String = "",
    val isLoading: Boolean = false,
    val isTranslating: Boolean = false,
    val error: String? = null,
    val batchCurrentPage: Int = 0,
    val batchTotalPages: Int = 0
)

enum class PendingDriveAction {
    CONNECT_AND_LIST,
    UPLOAD_BACKUP,
    LIST_BACKUPS,
    RESTORE_BACKUP,
    DELETE_BACKUP
}

data class BackupUiState(
    val isBusy: Boolean = false,
    val statusText: String = "",
    val lastResultText: String = "",
    val errorMessage: String? = null,
    val driveFiles: List<DriveBackupFile> = emptyList(),
    val pendingConsentIntent: PendingIntent? = null,
    val pendingDriveAction: PendingDriveAction? = null,
    val pendingDriveFileId: String? = null
)

data class PdfImportUiState(
    val isImporting: Boolean = false,
    val currentPage: Int = 0,
    val totalPages: Int = 0
)

data class BusinessCardUiState(
    val sourcePreviewPath: String? = null,
    val data: AiBusinessCardData = AiBusinessCardData(),
    val isLoading: Boolean = false,
    val errorMessage: String? = null
)

data class TableExtractUiState(
    val sourcePreviewPath: String? = null,
    val documentTitle: String = "",
    val headers: List<String> = emptyList(),
    val rows: List<List<String>> = emptyList(),
    val note: String = "",
    val isLoading: Boolean = false,
    val isExporting: Boolean = false,
    val errorMessage: String? = null
) {
    val hasTable: Boolean
        get() = headers.any { it.isNotBlank() } || rows.any { r -> r.any { it.isNotBlank() } }
}

data class ContractAnalyzeUiState(
    val documentId: Long? = null,
    val documentTitle: String = "",
    val sourcePreviewPath: String? = null,
    val isLoading: Boolean = false,
    val analysis: AiContractAnalysis? = null,
    val errorMessage: String? = null
)

data class SearchablePdfUiState(
    val isRunning: Boolean = false,
    val currentPage: Int = 0,
    val totalPages: Int = 0,
    val statusText: String = ""
)

data class BatchReceiptUiState(
    val isRunning: Boolean = false,
    val current: Int = 0,
    val total: Int = 0
)

data class DocumentReplyUiState(
    val documentId: Long? = null,
    val documentTitle: String = "",
    val sourcePreviewPath: String? = null,
    val extractedText: String = "",
    val purpose: ReplyDraftPurpose = ReplyDraftPurpose.FORMAL_REPLY,
    val tone: ReplyDraftTone = ReplyDraftTone.FORMAL,
    val userNotes: String = "",
    val isLoading: Boolean = false,
    val draftSubject: String = "",
    val recipientSuggestion: String = "",
    val draftBody: String = "",
    val attachmentsChecklist: List<String> = emptyList(),
    val tips: String = "",
    val errorMessage: String? = null
)

data class HandwritingUiState(
    val sourceDocumentId: Long? = null,
    val sourcePreviewPath: String? = null,
    val isLoading: Boolean = false,
    val title: String = "",
    val cleanText: String = "",
    val bulletPoints: List<String> = emptyList(),
    val uncertainWords: List<String> = emptyList(),
    val readabilityNote: String = "",
    val errorMessage: String? = null
)

data class PdfSecurityUiState(
    val mode: PdfSecurityMode = PdfSecurityMode.ENCRYPT,
    val sourceUri: Uri? = null,
    val sourceDocumentId: Long? = null,
    val sourceLabel: String = "",
    val sourceIsEncrypted: Boolean = false,
    val currentPassword: String = "",
    val password: String = "",
    val confirmPassword: String = "",
    val allowPrint: Boolean = true,
    val allowCopy: Boolean = true,
    val isProcessing: Boolean = false,
    val outputFilePath: String? = null,
    val outputPageCount: Int = 0,
    val outputSizeBytes: Long = 0L,
    val errorMessage: String? = null
) {
    val hasSource: Boolean get() = sourceUri != null || sourceDocumentId != null
}

data class DeadlineExtractUiState(
    val documentId: Long? = null,
    val documentTitle: String = "",
    val sourcePreviewPath: String? = null,
    val isLoading: Boolean = false,
    val hasAnalyzed: Boolean = false,
    val summary: String = "",
    val detectedCategoryHint: String = "",
    val events: List<AiExtractedDeadline> = emptyList(),
    val errorMessage: String? = null
)

data class PdfImageExtractUiState(
    val sourceUri: Uri? = null,
    val sourceDocumentId: Long? = null,
    val sourceLabel: String = "",
    val mode: PdfImageExtractMode = PdfImageExtractMode.EMBEDDED_IMAGES,
    val isLoading: Boolean = false,
    val isSaving: Boolean = false,
    val images: List<ExtractedPdfImage> = emptyList(),
    val selectedIds: Set<String> = emptySet(),
    val errorMessage: String? = null
) {
    val hasSource: Boolean get() = sourceUri != null || sourceDocumentId != null
}

data class DocumentCompareUiState(
    val docAId: Long? = null,
    val docATitle: String = "",
    val docAPreviewPath: String? = null,
    val docAText: String = "",
    val docBId: Long? = null,
    val docBTitle: String = "",
    val docBPreviewPath: String? = null,
    val docBText: String = "",
    val isLoading: Boolean = false,
    val result: AiDocumentCompareResult? = null,
    val errorMessage: String? = null
) {
    val hasDocA: Boolean get() = !docAPreviewPath.isNullOrBlank() || docAText.isNotBlank()
    val hasDocB: Boolean get() = !docBPreviewPath.isNullOrBlank() || docBText.isNotBlank()
}

data class StudyPackUiState(
    val documentId: Long? = null,
    val documentTitle: String = "",
    val sourcePreviewPath: String? = null,
    val extraOcrText: String = "",
    val isLoading: Boolean = false,
    val pack: AiStudyPackResult? = null,
    val errorMessage: String? = null
)

data class PdfOrganizerUiState(
    val sourcePdfPath: String? = null,
    val sourceLabel: String = "",
    val pages: List<OrganizedPdfPage> = emptyList(),
    val isLoading: Boolean = false,
    val isSaving: Boolean = false,
    val errorMessage: String? = null
)

data class BatchFilterUiState(
    val isRunning: Boolean = false,
    val currentPage: Int = 0,
    val totalPages: Int = 0
)

data class OcrIndexUiState(
    val isIndexing: Boolean = false,
    val currentDoc: Int = 0,
    val totalDocs: Int = 0
)

data class DocumentChatUiState(
    val documentId: Long? = null,
    val documentTitle: String = "",
    val coverPath: String? = null,
    val extractedText: String = "",
    val isLocked: Boolean = false,
    val messages: List<DocumentChatMessage> = emptyList(),
    val isSending: Boolean = false,
    val errorMessage: String? = null
) {
    val hasOcrText: Boolean get() = extractedText.isNotBlank()
}

data class QrResultState(
    val isLoading: Boolean = false,
    val resultText: String? = null,
    val error: String? = null
)

data class CropEditorState(
    val sourcePath: String = "",
    val bitmap: Bitmap? = null,
    val quad: DocumentQuad = DocumentQuad.defaultInset(),
    val rotationDegrees: Int = 0,
    val isLoadingImage: Boolean = false,
    val isWarping: Boolean = false,
    val aiState: AiCornerUiState = AiCornerUiState.Idle,
    val aiApplied: Boolean = false,
    val suggestedTitle: String? = null,
    val suggestedCategory: DocumentCategory? = null
)

data class EnhanceEditorState(
    val rawCroppedBitmap: Bitmap? = null,
    val previewBitmap: Bitmap? = null,
    val filter: ScanFilter = ScanFilter.AUTO,
    val brightness: Float = 0f,
    val contrast: Float = 1f,
    val rotationDegrees: Int = 0,
    val shadowCleanEnabled: Boolean = false,
    val isProcessing: Boolean = false,
    val isCleaningWithAi: Boolean = false,
    val aiCleanupError: String? = null,
    val canUndoAiCleanup: Boolean = false,
    val isSaving: Boolean = false,
    val documentTitle: String = "",
    val documentCategory: DocumentCategory = DocumentCategory.OTHER,
    val tags: List<String> = emptyList(),
    val isSuggestingMetadata: Boolean = false
)

data class StorageStats(
    val documentCount: Int = 0,
    val pageCount: Int = 0,
    val folderCount: Int = 0,
    val signatureCount: Int = 0,
    val lockedCount: Int = 0,
    val trashedCount: Int = 0,
    val usedBytes: Long = 0L,
    val cacheBytes: Long = 0L
)

data class PlainLanguageUiState(
    val documentId: Long? = null,
    val documentTitle: String = "",
    val sourcePreviewPath: String? = null,
    val extraOcrText: String = "",
    val domain: PlainLanguageDomain = PlainLanguageDomain.LEGAL,
    val isLoading: Boolean = false,
    val result: AiPlainLanguageResult? = null,
    val errorMessage: String? = null
)

data class AudioReaderUiState(
    val documentId: Long? = null,
    val documentTitle: String = "",
    val sourcePreviewPath: String? = null,
    val fullOcrText: String = "",
    val isLoading: Boolean = false,
    val summaryResult: AiAudioSummaryResult? = null,
    val errorMessage: String? = null
)

data class PdfCompressorUiState(
    val sourcePdfPath: String? = null,
    val sourceDisplayName: String = "",
    val originalSizeBytes: Long = 0L,
    val pageCount: Int = 0,
    val beforePreviewPath: String? = null,
    val level: PdfCompressLevel = PdfCompressLevel.BALANCED,
    val grayscale: Boolean = false,
    val customJpegQuality: Int = PdfCompressLevel.BALANCED.jpegQuality,
    val isLoadingSource: Boolean = false,
    val isCompressing: Boolean = false,
    val compressedFile: File? = null,
    val compressedSizeBytes: Long = 0L,
    val afterPreviewPath: String? = null,
    val errorMessage: String? = null
)

data class KeyEntitiesUiState(
    val documentId: Long? = null,
    val documentTitle: String = "",
    val sourcePreviewPath: String? = null,
    val extraOcrText: String = "",
    val isLoading: Boolean = false,
    val result: AiKeyEntitiesResult? = null,
    val errorMessage: String? = null
)

data class ZipExportUiState(
    val isExporting: Boolean = false,
    val progressCurrent: Int = 0,
    val progressTotal: Int = 0,
    val currentDocTitle: String = "",
    val zipFile: File? = null,
    val zipSizeBytes: Long = 0L,
    val exportedDocCount: Int = 0,
    val entryCount: Int = 0,
    val errorMessage: String? = null
)

data class QuickMessageUiState(
    val documentId: Long? = null,
    val documentTitle: String = "",
    val sourcePreviewPath: String? = null,
    val extraOcrText: String = "",
    val channel: QuickMessageChannel = QuickMessageChannel.WHATSAPP,
    val tone: QuickMessageTone = QuickMessageTone.FRIENDLY,
    val extraNote: String = "",
    val isLoading: Boolean = false,
    val result: AiQuickMessageResult? = null,
    val errorMessage: String? = null
)

data class ExternalPdfMergeUiState(
    val items: List<ExternalPdfMergeItem> = emptyList(),
    val outputName: String = "Birlestirilmis_PDF",
    val isImporting: Boolean = false,
    val isMerging: Boolean = false,
    val mergedFile: File? = null,
    val mergedPageCount: Int = 0,
    val mergedSizeBytes: Long = 0L,
    val errorMessage: String? = null
)

data class MeetingMinutesUiState(
    val documentId: Long? = null,
    val documentTitle: String = "",
    val sourcePreviewPath: String? = null,
    val extraText: String = "",
    val isLoading: Boolean = false,
    val result: AiMeetingMinutesResult? = null,
    val errorMessage: String? = null
)

data class ExternalPdfSplitUiState(
    val sourcePdfPath: String? = null,
    val displayName: String = "",
    val pageCount: Int = 0,
    val sourceSizeBytes: Long = 0L,
    val mode: PdfSplitMode = PdfSplitMode.PAGE_RANGE,
    val rangeSpec: String = "",
    val pagesPerPart: Int = 2,
    val outputName: String = "Bolunmus_PDF",
    val isLoadingSource: Boolean = false,
    val isSplitting: Boolean = false,
    val outputFile: File? = null,
    val outputIsZip: Boolean = false,
    val outputMimeType: String = "application/pdf",
    val outputPartCount: Int = 0,
    val outputPageCount: Int = 0,
    val outputSizeBytes: Long = 0L,
    val errorMessage: String? = null
)

data class WarrantyGuideUiState(
    val documentId: Long? = null,
    val documentTitle: String = "",
    val sourcePreviewPath: String? = null,
    val extraText: String = "",
    val isLoading: Boolean = false,
    val result: AiWarrantyGuideResult? = null,
    val errorMessage: String? = null
)

data class QrLabelUiState(
    val documentId: Long? = null,
    val title: String = "",
    val archiveCode: String = "ARS-2026-001",
    val categoryLabel: String = "Belge",
    val statusLabel: String = "",
    val statusColorArgb: Long = 0xFF0F766E,
    val dateText: String = "",
    val pageCount: Int = 0,
    val shelfLocation: String = "",
    val note: String = "",
    val isExporting: Boolean = false
)

data class SmartRedactionUiState(
    val documentId: Long? = null,
    val documentTitle: String = "",
    val sourceImagePath: String? = null,
    val redactedPreviewPath: String? = null,
    val items: List<DetectedPiiItem> = emptyList(),
    val style: RedactionStyle = RedactionStyle.BLACK_BAR,
    val isScanning: Boolean = false,
    val hasScannedOnce: Boolean = false,
    val isExporting: Boolean = false,
    val errorMessage: String? = null
)

data class PdfHighResImageUiState(
    val sourcePdfPath: String? = null,
    val displayName: String = "",
    val totalPages: Int = 0,
    val sourceSizeBytes: Long = 0L,
    val dpiPreset: HighResDpiPreset = HighResDpiPreset.PRINT_300,
    val format: ExportImageFormat = ExportImageFormat.PNG,
    val pageRangeSpec: String = "",
    val isLoadingSource: Boolean = false,
    val isRendering: Boolean = false,
    val progressCurrent: Int = 0,
    val progressTotal: Int = 0,
    val renderedPages: List<HighResRenderedPage> = emptyList(),
    val isExporting: Boolean = false,
    val errorMessage: String? = null
)

data class PresentationUiState(
    val documentId: Long? = null,
    val documentTitle: String = "",
    val sourcePreviewPath: String? = null,
    val extraText: String = "",
    val targetSlides: PresentationSlideCount = PresentationSlideCount.STANDARD_8,
    val includeSpeakerNotesInPdf: Boolean = true,
    val isLoading: Boolean = false,
    val isExporting: Boolean = false,
    val result: AiPresentationResult? = null,
    val errorMessage: String? = null
)

data class BatchQrSheetUiState(
    val selectedDocIds: Set<Long> = emptySet(),
    val layout: BatchQrSheetLayout = BatchQrSheetLayout.SIX_PER_PAGE,
    val includeCutGuides: Boolean = true,
    val shelfPrefix: String = "",
    val isExporting: Boolean = false
)

data class MultiDocBriefingUiState(
    val selectedDocIds: Set<Long> = emptySet(),
    val focusNote: String = "",
    val isLoading: Boolean = false,
    val result: AiMultiDocBriefingResult? = null,
    val errorMessage: String? = null
)

data class PortfolioPdfUiState(
    val orderedDocIds: List<Long> = emptyList(),
    val config: PortfolioPdfConfig = PortfolioPdfConfig(),
    val isExporting: Boolean = false
)

data class QualityAuditUiState(
    val isRunning: Boolean = false,
    val result: DocumentQualityAuditResult? = null,
    val errorMessage: String? = null
)

data class FormExtractUiState(
    val documentId: Long? = null,
    val documentTitle: String = "",
    val sourcePreviewPath: String? = null,
    val extraText: String = "",
    val templateType: FormTemplateType = FormTemplateType.AUTO,
    val isLoading: Boolean = false,
    val result: AiFormExtractResult? = null,
    val errorMessage: String? = null
)

data class PdfWatermarkUiState(
    val sourcePdfPath: String? = null,
    val displayName: String = "",
    val pageCount: Int = 0,
    val sizeBytes: Long = 0L,
    val config: PdfWatermarkStampConfig = PdfWatermarkStampConfig(),
    val isLoadingSource: Boolean = false,
    val isExporting: Boolean = false,
    val errorMessage: String? = null
)

data class BilingualTranslateUiState(
    val documentId: Long? = null,
    val documentTitle: String = "",
    val sourcePreviewPath: String? = null,
    val extraText: String = "",
    val targetLanguage: TranslateLanguage = TranslateLanguage.TR,
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val result: AiBilingualTranslateResult? = null
)

data class PdfPageNormalizerUiState(
    val documentId: Long? = null,
    val sourcePdfPath: String? = null,
    val sourceName: String = "",
    val pageCount: Int = 0,
    val sourceSizeBytes: Long = 0L,
    val pages: List<PdfNormalizedPageInfo> = emptyList(),
    val distinctSizeCount: Int = 0,
    val config: PdfNormalizeConfig = PdfNormalizeConfig(),
    val isLoading: Boolean = false,
    val isExporting: Boolean = false,
    val lastExportedFile: File? = null,
    val lastExportedSizeBytes: Long = 0L,
    val errorMessage: String? = null
)



data class SignaturePlacementState(
    val documentId: Long,
    val page: PageEntity,
    val selectedSignature: SignatureEntity? = null
)

data class AnnotationPageState(
    val documentId: Long,
    val page: PageEntity,
    val readableImagePath: String = page.processedPath,
    val isLockedDocument: Boolean = false,
    val autoScanPiiOnOpen: Boolean = false,
    val isScanningPii: Boolean = false,
    val detectedPiiItems: List<DetectedPiiItem> = emptyList(),
    val piiError: String? = null,
    val piiScannedOnce: Boolean = false,
    val isSaving: Boolean = false
)

class ScannerViewModel(application: Application) : AndroidViewModel(application) {

    private val database = AppDatabase.getInstance(application)
    private val repository = DocumentRepository(database.scanDao())
    private val settingsPrefs = SettingsPreferences(application)
    private val checklistStore = DocumentChecklistStore(application)
    private val statusStore = DocumentStatusStore(application)
    private val toolsPrefsStore = ToolsPreferencesStore(application)
    private val workflowPresetsStore = WorkflowPresetsStore(application)
    private val aiAnalyzer by lazy { AiDocumentAnalyzer() }

    val allChecklists: StateFlow<Map<Long, List<DocumentChecklistItem>>> = checklistStore.allChecklists
    val allStatuses: StateFlow<Map<Long, DocumentWorkflowStatus>> = statusStore.allStatuses
    val pinnedToolIds: StateFlow<List<String>> = toolsPrefsStore.pinnedToolIds
    val recentToolIds: StateFlow<List<String>> = toolsPrefsStore.recentToolIds
    val recentDocIds: StateFlow<List<Long>> = toolsPrefsStore.recentDocIds

    private val _isExtractingChecklist = MutableStateFlow(false)
    val isExtractingChecklist: StateFlow<Boolean> = _isExtractingChecklist.asStateFlow()

    val settings: StateFlow<AppSettings> = settingsPrefs.settings.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = AppSettings()
    )

    val folders: StateFlow<List<FolderEntity>> = repository.allFolders.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val signatures: StateFlow<List<SignatureEntity>> = repository.allSignatures.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val lockedDocuments: StateFlow<List<DocumentWithPages>> = repository.lockedDocuments.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val trashedDocuments: StateFlow<List<DocumentWithPages>> = repository.trashedDocuments.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val reminderDocuments: StateFlow<List<DocumentWithPages>> = repository.documentsWithReminders.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    private val _isAppUnlocked = MutableStateFlow(false)
    val isAppUnlocked: StateFlow<Boolean> = _isAppUnlocked.asStateFlow()

    private val _isVaultUnlocked = MutableStateFlow(false)
    val isVaultUnlocked: StateFlow<Boolean> = _isVaultUnlocked.asStateFlow()

    private val _backupState = MutableStateFlow(BackupUiState())
    val backupState: StateFlow<BackupUiState> = _backupState.asStateFlow()

    private val _pdfImportState = MutableStateFlow(PdfImportUiState())
    val pdfImportState: StateFlow<PdfImportUiState> = _pdfImportState.asStateFlow()

    private val _businessCardState = MutableStateFlow(BusinessCardUiState())
    val businessCardState: StateFlow<BusinessCardUiState> = _businessCardState.asStateFlow()

    private val _tableExtractState = MutableStateFlow(TableExtractUiState())
    val tableExtractState: StateFlow<TableExtractUiState> = _tableExtractState.asStateFlow()

    private val _contractAnalyzeState = MutableStateFlow(ContractAnalyzeUiState())
    val contractAnalyzeState: StateFlow<ContractAnalyzeUiState> = _contractAnalyzeState.asStateFlow()

    private val _searchablePdfState = MutableStateFlow(SearchablePdfUiState())
    val searchablePdfState: StateFlow<SearchablePdfUiState> = _searchablePdfState.asStateFlow()

    private val _batchReceiptState = MutableStateFlow(BatchReceiptUiState())
    val batchReceiptState: StateFlow<BatchReceiptUiState> = _batchReceiptState.asStateFlow()

    private val _replyDraftState = MutableStateFlow(DocumentReplyUiState())
    val replyDraftState: StateFlow<DocumentReplyUiState> = _replyDraftState.asStateFlow()

    private val _handwritingState = MutableStateFlow(HandwritingUiState())
    val handwritingState: StateFlow<HandwritingUiState> = _handwritingState.asStateFlow()

    private val _pdfSecurityState = MutableStateFlow(PdfSecurityUiState())
    val pdfSecurityState: StateFlow<PdfSecurityUiState> = _pdfSecurityState.asStateFlow()

    private val _deadlineState = MutableStateFlow(DeadlineExtractUiState())
    val deadlineState: StateFlow<DeadlineExtractUiState> = _deadlineState.asStateFlow()

    private val _pdfImageExtractState = MutableStateFlow(PdfImageExtractUiState())
    val pdfImageExtractState: StateFlow<PdfImageExtractUiState> = _pdfImageExtractState.asStateFlow()

    private val _compareState = MutableStateFlow(DocumentCompareUiState())
    val compareState: StateFlow<DocumentCompareUiState> = _compareState.asStateFlow()

    private val _studyPackState = MutableStateFlow(StudyPackUiState())
    val studyPackState: StateFlow<StudyPackUiState> = _studyPackState.asStateFlow()

    private val _pdfOrganizerState = MutableStateFlow(PdfOrganizerUiState())
    val pdfOrganizerState: StateFlow<PdfOrganizerUiState> = _pdfOrganizerState.asStateFlow()

    private val _plainLanguageState = MutableStateFlow(PlainLanguageUiState())
    val plainLanguageState: StateFlow<PlainLanguageUiState> = _plainLanguageState.asStateFlow()

    private val _audioReaderState = MutableStateFlow(AudioReaderUiState())
    val audioReaderState: StateFlow<AudioReaderUiState> = _audioReaderState.asStateFlow()

    private val _pdfCompressorState = MutableStateFlow(PdfCompressorUiState())
    val pdfCompressorState: StateFlow<PdfCompressorUiState> = _pdfCompressorState.asStateFlow()

    private val _keyEntitiesState = MutableStateFlow(KeyEntitiesUiState())
    val keyEntitiesState: StateFlow<KeyEntitiesUiState> = _keyEntitiesState.asStateFlow()

    private val _zipExportState = MutableStateFlow(ZipExportUiState())
    val zipExportState: StateFlow<ZipExportUiState> = _zipExportState.asStateFlow()

    private val _quickMessageState = MutableStateFlow(QuickMessageUiState())
    val quickMessageState: StateFlow<QuickMessageUiState> = _quickMessageState.asStateFlow()

    private val _externalPdfMergeState = MutableStateFlow(ExternalPdfMergeUiState())
    val externalPdfMergeState: StateFlow<ExternalPdfMergeUiState> = _externalPdfMergeState.asStateFlow()

    private val _meetingMinutesState = MutableStateFlow(MeetingMinutesUiState())
    val meetingMinutesState: StateFlow<MeetingMinutesUiState> = _meetingMinutesState.asStateFlow()

    private val _externalPdfSplitState = MutableStateFlow(ExternalPdfSplitUiState())
    val externalPdfSplitState: StateFlow<ExternalPdfSplitUiState> = _externalPdfSplitState.asStateFlow()

    private val _warrantyGuideState = MutableStateFlow(WarrantyGuideUiState())
    val warrantyGuideState: StateFlow<WarrantyGuideUiState> = _warrantyGuideState.asStateFlow()

    private val _qrLabelState = MutableStateFlow(QrLabelUiState())
    val qrLabelState: StateFlow<QrLabelUiState> = _qrLabelState.asStateFlow()

    private val _smartRedactionState = MutableStateFlow(SmartRedactionUiState())
    val smartRedactionState: StateFlow<SmartRedactionUiState> = _smartRedactionState.asStateFlow()

    private val _pdfHighResState = MutableStateFlow(PdfHighResImageUiState())
    val pdfHighResState: StateFlow<PdfHighResImageUiState> = _pdfHighResState.asStateFlow()

    private val _presentationState = MutableStateFlow(PresentationUiState())
    val presentationState: StateFlow<PresentationUiState> = _presentationState.asStateFlow()

    private val _batchQrSheetState = MutableStateFlow(BatchQrSheetUiState())
    val batchQrSheetState: StateFlow<BatchQrSheetUiState> = _batchQrSheetState.asStateFlow()

    private val _multiDocBriefingState = MutableStateFlow(MultiDocBriefingUiState())
    val multiDocBriefingState: StateFlow<MultiDocBriefingUiState> = _multiDocBriefingState.asStateFlow()

    private val _portfolioPdfState = MutableStateFlow(PortfolioPdfUiState())
    val portfolioPdfState: StateFlow<PortfolioPdfUiState> = _portfolioPdfState.asStateFlow()

    private val _qualityAuditState = MutableStateFlow(QualityAuditUiState())
    val qualityAuditState: StateFlow<QualityAuditUiState> = _qualityAuditState.asStateFlow()

    private val _formExtractState = MutableStateFlow(FormExtractUiState())
    val formExtractState: StateFlow<FormExtractUiState> = _formExtractState.asStateFlow()

    private val _pdfWatermarkState = MutableStateFlow(PdfWatermarkUiState())
    val pdfWatermarkState: StateFlow<PdfWatermarkUiState> = _pdfWatermarkState.asStateFlow()

    private val _bilingualTranslateState = MutableStateFlow(BilingualTranslateUiState())
    val bilingualTranslateState: StateFlow<BilingualTranslateUiState> = _bilingualTranslateState.asStateFlow()

    private val _pdfNormalizerState = MutableStateFlow(PdfPageNormalizerUiState())
    val pdfNormalizerState: StateFlow<PdfPageNormalizerUiState> = _pdfNormalizerState.asStateFlow()



    val workflowPresets: StateFlow<List<ScanWorkflowPreset>> = workflowPresetsStore.presets
    private val _activeWorkflowPreset = MutableStateFlow<ScanWorkflowPreset?>(null)
    val activeWorkflowPreset: StateFlow<ScanWorkflowPreset?> = _activeWorkflowPreset.asStateFlow()

    private val _batchFilterState = MutableStateFlow(BatchFilterUiState())
    val batchFilterState: StateFlow<BatchFilterUiState> = _batchFilterState.asStateFlow()

    private val _documentChatState = MutableStateFlow(DocumentChatUiState())
    val documentChatState: StateFlow<DocumentChatUiState> = _documentChatState.asStateFlow()

    private val _ocrIndexState = MutableStateFlow(OcrIndexUiState())
    val ocrIndexState: StateFlow<OcrIndexUiState> = _ocrIndexState.asStateFlow()

    private var batchOcrJob: Job? = null
    private var ocrIndexJob: Job? = null
    private var autoBackupJob: Job? = null

    init {
        viewModelScope.launch {
            runCatching { repository.purgeExpiredTrash() }
        }
    }

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _searchOcrOnly = MutableStateFlow(false)
    val searchOcrOnly: StateFlow<Boolean> = _searchOcrOnly.asStateFlow()

    private val _selectedCategory = MutableStateFlow(DocumentCategory.ALL)
    val selectedCategory: StateFlow<DocumentCategory> = _selectedCategory.asStateFlow()

    private val _selectedFolderId = MutableStateFlow<Long?>(null)
    val selectedFolderId: StateFlow<Long?> = _selectedFolderId.asStateFlow()

    private val _sortOrder = MutableStateFlow(SortOrder.NEWEST)
    val sortOrder: StateFlow<SortOrder> = _sortOrder.asStateFlow()

    private val _dateFilter = MutableStateFlow(DateFilter.ALL)
    val dateFilter: StateFlow<DateFilter> = _dateFilter.asStateFlow()

    private val _favoritesOnly = MutableStateFlow(false)
    val favoritesOnly: StateFlow<Boolean> = _favoritesOnly.asStateFlow()

    private val _selectedTag = MutableStateFlow<String?>(null)
    val selectedTag: StateFlow<String?> = _selectedTag.asStateFlow()

    private val filterCriteria = combine(
        _dateFilter,
        _favoritesOnly,
        _selectedTag
    ) { date, favOnly, tag ->
        DocumentFilterCriteria(dateFilter = date, favoritesOnly = favOnly, selectedTag = tag)
    }

    val allDocumentsRaw: StateFlow<List<DocumentWithPages>> = repository.allDocuments.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val availableTags: StateFlow<List<String>> = repository.allDocuments.map { docs ->
        docs.flatMap { it.document.tagList }.distinct().sortedBy { it.lowercase(Locale("tr", "TR")) }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    private val _receiptState = MutableStateFlow<ReceiptAnalyzeUiState>(ReceiptAnalyzeUiState.Idle)
    val receiptState: StateFlow<ReceiptAnalyzeUiState> = _receiptState.asStateFlow()

    private val primaryFilteredDocs = combine(
        repository.allDocuments,
        _searchQuery,
        _selectedCategory,
        _selectedFolderId,
        combine(filterCriteria, _searchOcrOnly) { extra, ocrOnly -> extra to ocrOnly }
    ) { docs, query, category, folderId, (extra, ocrOnly) ->
        val nowMs = System.currentTimeMillis()
        val trimmedQuery = query.trim()
        docs.filter { docWithPages ->
            val d = docWithPages.document
            val matchesCat = category == DocumentCategory.ALL ||
                DocumentCategory.fromKey(d.categoryKey) == category
            val matchesFolder = folderId == null || d.folderId == folderId
            val matchesDate = extra.dateFilter.matches(d.updatedAt, nowMs)
            val matchesFav = !extra.favoritesOnly || d.isFavorite
            val matchesTag = extra.selectedTag.isNullOrBlank() ||
                d.tagList.any { it.equals(extra.selectedTag, ignoreCase = true) }
            val matchesQuery = when {
                trimmedQuery.isBlank() -> true
                ocrOnly -> d.extractedText.contains(trimmedQuery, ignoreCase = true)
                else -> d.title.contains(trimmedQuery, ignoreCase = true) ||
                    d.extractedText.contains(trimmedQuery, ignoreCase = true) ||
                    d.tags.contains(trimmedQuery, ignoreCase = true) ||
                    d.receiptMerchant.contains(trimmedQuery, ignoreCase = true)
            }
            matchesCat && matchesFolder && matchesDate && matchesFav && matchesTag && matchesQuery
        }
    }

    val documents: StateFlow<List<DocumentWithPages>> = combine(
        primaryFilteredDocs,
        _sortOrder
    ) { filtered, sort ->
        when (sort) {
            SortOrder.NEWEST -> filtered.sortedWith(
                compareByDescending<DocumentWithPages> { it.document.isPinned }
                    .thenByDescending { it.document.isFavorite }
                    .thenByDescending { it.document.updatedAt }
            )
            SortOrder.OLDEST -> filtered.sortedWith(
                compareByDescending<DocumentWithPages> { it.document.isPinned }
                    .thenByDescending { it.document.isFavorite }
                    .thenBy { it.document.updatedAt }
            )
            SortOrder.NAME -> filtered.sortedWith(
                compareByDescending<DocumentWithPages> { it.document.isPinned }
                    .thenByDescending { it.document.isFavorite }
                    .thenBy { it.document.title.lowercase(Locale("tr", "TR")) }
            )
            SortOrder.PAGES -> filtered.sortedWith(
                compareByDescending<DocumentWithPages> { it.document.isPinned }
                    .thenByDescending { it.document.isFavorite }
                    .thenByDescending { it.pages.size }
            )
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    // Capture session
    private val _captureMode = MutableStateFlow(CaptureMode.SINGLE)
    val captureMode: StateFlow<CaptureMode> = _captureMode.asStateFlow()

    private val _idFrontCaptured = MutableStateFlow(false)
    val idFrontCaptured: StateFlow<Boolean> = _idFrontCaptured.asStateFlow()
    private var idFrontTempPath: String? = null

    private val _pendingPages = MutableStateFlow<List<PendingScanPage>>(emptyList())
    val pendingPages: StateFlow<List<PendingScanPage>> = _pendingPages.asStateFlow()

    private val _activePendingIndex = MutableStateFlow(0)
    val activePendingIndex: StateFlow<Int> = _activePendingIndex.asStateFlow()

    private var appendTargetDocumentId: Long? = null
    private var editingExistingPageId: Long? = null
    private var editingExistingDocumentId: Long? = null

    private val _cropState = MutableStateFlow(CropEditorState())
    val cropState: StateFlow<CropEditorState> = _cropState.asStateFlow()

    private val _enhanceState = MutableStateFlow(EnhanceEditorState())
    val enhanceState: StateFlow<EnhanceEditorState> = _enhanceState.asStateFlow()

    private val _summaryState = MutableStateFlow<AiSummaryUiState>(AiSummaryUiState.Idle)
    val summaryState: StateFlow<AiSummaryUiState> = _summaryState.asStateFlow()

    private val _ocrState = MutableStateFlow(OcrStudioState())
    val ocrState: StateFlow<OcrStudioState> = _ocrState.asStateFlow()

    private val _qrState = MutableStateFlow(QrResultState())
    val qrState: StateFlow<QrResultState> = _qrState.asStateFlow()

    private val _signaturePlacementState = MutableStateFlow<SignaturePlacementState?>(null)
    val signaturePlacementState: StateFlow<SignaturePlacementState?> = _signaturePlacementState.asStateFlow()

    private val _annotatePageState = MutableStateFlow<AnnotationPageState?>(null)
    val annotatePageState: StateFlow<AnnotationPageState?> = _annotatePageState.asStateFlow()

    private val _storageStats = MutableStateFlow(StorageStats())
    val storageStats: StateFlow<StorageStats> = _storageStats.asStateFlow()

    private val _toastMessage = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val toastMessage = _toastMessage.asSharedFlow()

    private var aiJob: Job? = null
    private var filterJob: Job? = null
    private var aiCleanupJob: Job? = null
    private var preAiCleanupBitmap: Bitmap? = null

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun setSearchOcrOnly(ocrOnly: Boolean) {
        _searchOcrOnly.value = ocrOnly
    }

    fun indexMissingOcrTexts() {
        if (_ocrIndexState.value.isIndexing) return
        ocrIndexJob?.cancel()
        ocrIndexJob = viewModelScope.launch {
            val context = getApplication<Application>()
            val allDocs = withContext(Dispatchers.IO) { repository.getAllActiveDocumentsOnce() }
            val missing = allDocs.filter { it.document.extractedText.isBlank() && it.sortedPages.isNotEmpty() }
            if (missing.isEmpty()) {
                _toastMessage.tryEmit("Tüm belgelerin OCR metni zaten hazır")
                return@launch
            }
            var indexedCount = 0
            try {
                missing.forEachIndexed { idx, doc ->
                    _ocrIndexState.value = OcrIndexUiState(
                        isIndexing = true,
                        currentDoc = idx + 1,
                        totalDocs = missing.size
                    )
                    val firstPagePath = doc.sortedPages.first().processedPath
                    val bmp = withContext(Dispatchers.IO) {
                        val readable = VaultSecurityManager.resolveReadablePath(context, firstPagePath)
                        DocumentImageProcessor.loadBitmapFromFile(readable, 1400)
                    }
                    if (bmp != null) {
                        when (val res = aiAnalyzer.extractOcrText(bmp)) {
                            is AiOcrOutcome.Success -> {
                                val text = res.result.fullText.trim()
                                if (text.isNotBlank()) {
                                    withContext(Dispatchers.IO) {
                                        repository.updateExtractedText(doc.document.id, text)
                                    }
                                    indexedCount++
                                }
                            }
                            is AiOcrOutcome.Error -> {
                                Log.w(TAG, "OCR index failed for doc ${doc.document.id}: ${res.message}")
                            }
                        }
                        bmp.recycle()
                    }
                }
                _toastMessage.tryEmit("$indexedCount / ${missing.size} belge tam metin arama için indekslendi")
            } finally {
                _ocrIndexState.value = OcrIndexUiState()
            }
        }
    }

    fun setCategory(category: DocumentCategory) {
        _selectedCategory.value = category
    }

    fun setSelectedFolder(folderId: Long?) {
        _selectedFolderId.value = folderId
    }

    fun setSortOrder(order: SortOrder) {
        _sortOrder.value = order
    }

    fun setCaptureMode(mode: CaptureMode) {
        _captureMode.value = mode
        if (mode != CaptureMode.ID) {
            idFrontTempPath = null
            _idFrontCaptured.value = false
        }
    }

    fun observeDocument(documentId: Long) = repository.observeDocument(documentId)

    fun startNewScanSession(mode: CaptureMode = CaptureMode.SINGLE) {
        clearPendingSession()
        _activeWorkflowPreset.value = null
        _captureMode.value = mode
        appendTargetDocumentId = null
        editingExistingPageId = null
        editingExistingDocumentId = null
        idFrontTempPath = null
        _idFrontCaptured.value = false
    }

    fun startScanWithWorkflowPreset(preset: ScanWorkflowPreset) {
        startNewScanSession(preset.captureMode)
        _activeWorkflowPreset.value = preset
    }

    fun clearActiveWorkflowPreset() {
        _activeWorkflowPreset.value = null
    }

    fun saveWorkflowPreset(preset: ScanWorkflowPreset) {
        workflowPresetsStore.savePreset(preset)
        _toastMessage.tryEmit("İş akışı kaydedildi")
    }

    fun deleteWorkflowPreset(id: String) {
        workflowPresetsStore.deletePreset(id)
        _toastMessage.tryEmit("İş akışı silindi")
    }

    fun restoreDefaultWorkflowPresets() {
        workflowPresetsStore.restoreDefaults()
        _toastMessage.tryEmit("Varsayılan iş akışları geri yüklendi")
    }

    fun startAppendSession(documentId: Long) {
        clearPendingSession()
        _activeWorkflowPreset.value = null
        _captureMode.value = CaptureMode.BATCH
        appendTargetDocumentId = documentId
        editingExistingPageId = null
        editingExistingDocumentId = null
    }

    private fun clearPendingSession() {
        aiCleanupJob?.cancel()
        preAiCleanupBitmap = null
        _pendingPages.value = emptyList()
        _activePendingIndex.value = 0
        _cropState.value = CropEditorState()
        _enhanceState.value = EnhanceEditorState()
    }

    fun handleCapturedFile(
        file: File,
        liveQuad: DocumentQuad? = null,
        onNavigateToCrop: () -> Unit,
        onNavigateToOcr: () -> Unit = {}
    ) {
        viewModelScope.launch {
            val context = getApplication<Application>()
            val quality = settings.value.scanQuality
            val bitmap = withContext(Dispatchers.IO) {
                DocumentImageProcessor.loadBitmapFromFile(file.absolutePath, quality.maxDimPx)
            }
            if (bitmap == null) {
                _toastMessage.tryEmit("Görüntü okunamadı.")
                return@launch
            }

            // Direct OCR capture shortcut
            if (_captureMode.value == CaptureMode.OCR) {
                val saved = withContext(Dispatchers.IO) {
                    DocumentImageProcessor.saveBitmapAsJpeg(
                        bitmap,
                        DocumentImageProcessor.getTempDir(context),
                        prefix = "ocr",
                        quality = quality.jpegQuality
                    )
                }
                bitmap.recycle()
                openOcrForImagePath(saved.absolutePath, title = "OCR Tarama", documentId = null)
                onNavigateToOcr()
                return@launch
            }

            // Dual-sided ID card mode: capture front, then back, stitch neatly onto A4
            if (_captureMode.value == CaptureMode.ID) {
                val tempSaved = withContext(Dispatchers.IO) {
                    DocumentImageProcessor.saveBitmapAsJpeg(
                        bitmap,
                        DocumentImageProcessor.getTempDir(context),
                        prefix = "id",
                        quality = quality.jpegQuality
                    )
                }
                val firstPath = idFrontTempPath
                if (firstPath == null) {
                    idFrontTempPath = tempSaved.absolutePath
                    _idFrontCaptured.value = true
                    bitmap.recycle()
                    _toastMessage.tryEmit("Ön yüz kaydedildi • Şimdi arka yüzü çevirip çekin")
                    return@launch
                } else {
                    val stitchedFile = withContext(Dispatchers.Default) {
                        val frontBmp = DocumentImageProcessor.loadBitmapFromFile(firstPath, 1400)
                        val stitched = if (frontBmp != null) {
                            val combined = DocumentToolsUtils.stitchIdCardPages(frontBmp, bitmap)
                            frontBmp.recycle()
                            combined
                        } else {
                            bitmap
                        }
                        val outFile = DocumentImageProcessor.saveBitmapAsJpeg(
                            stitched,
                            DocumentImageProcessor.getTempDir(context),
                            prefix = "id_a4",
                            quality = quality.jpegQuality
                        )
                        if (stitched !== bitmap) stitched.recycle()
                        outFile
                    }
                    bitmap.recycle()
                    idFrontTempPath = null
                    _idFrontCaptured.value = false
                    _pendingPages.value = listOf(
                        PendingScanPage(
                            id = UUID.randomUUID().toString(),
                            originalPath = stitchedFile.absolutePath,
                            quad = DocumentQuad.fullFrame(),
                            filter = ScanFilter.AUTO,
                            suggestedTitle = "Kimlik Kartı",
                            suggestedCategory = DocumentCategory.ID
                        )
                    )
                    _activePendingIndex.value = 0
                    loadCropEditorForActivePage(autoRunAi = false)
                    onNavigateToCrop()
                    return@launch
                }
            }

            // Book spread mode: auto split left & right pages cleanly!
            if (_captureMode.value == CaptureMode.BOOK) {
                val autoDetect = settings.value.autoEdgeDetection
                val splitResult = withContext(Dispatchers.Default) {
                    val (leftBmp, rightBmp) = DocumentToolsUtils.splitBookSpread(bitmap)
                    val tempDir = DocumentImageProcessor.getTempDir(context)
                    val f1 = DocumentImageProcessor.saveBitmapAsJpeg(leftBmp, tempDir, "book_l", quality.jpegQuality)
                    val f2 = DocumentImageProcessor.saveBitmapAsJpeg(rightBmp, tempDir, "book_r", quality.jpegQuality)
                    val q1 = if (autoDetect) {
                        val det = DocumentEdgeDetector.detectFromBitmap(leftBmp)
                        if (det.detected && det.quad.area() >= 0.25f) det.quad else DocumentQuad.defaultInset(0.03f)
                    } else DocumentQuad.defaultInset(0.03f)
                    val q2 = if (autoDetect) {
                        val det = DocumentEdgeDetector.detectFromBitmap(rightBmp)
                        if (det.detected && det.quad.area() >= 0.25f) det.quad else DocumentQuad.defaultInset(0.03f)
                    } else DocumentQuad.defaultInset(0.03f)
                    leftBmp.recycle()
                    rightBmp.recycle()
                    listOf(f1 to q1, f2 to q2)
                }
                bitmap.recycle()
                _pendingPages.value = listOf(
                    PendingScanPage(
                        id = UUID.randomUUID().toString(),
                        originalPath = splitResult[0].first.absolutePath,
                        quad = splitResult[0].second,
                        filter = settings.value.defaultFilter,
                        suggestedTitle = "Kitap Taraması",
                        suggestedCategory = DocumentCategory.NOTES
                    ),
                    PendingScanPage(
                        id = UUID.randomUUID().toString(),
                        originalPath = splitResult[1].first.absolutePath,
                        quad = splitResult[1].second,
                        filter = settings.value.defaultFilter,
                        suggestedTitle = "Kitap Taraması",
                        suggestedCategory = DocumentCategory.NOTES
                    )
                )
                _activePendingIndex.value = 0
                loadCropEditorForActivePage(autoRunAi = false)
                _toastMessage.tryEmit("Kitap çekimi 2 sayfaya bölündü")
                onNavigateToCrop()
                return@launch
            }

            val initialQuad = when {
                liveQuad != null && liveQuad.area() in 0.12f..0.96f -> liveQuad
                settings.value.autoEdgeDetection -> withContext(Dispatchers.Default) {
                    DocumentEdgeDetector.detectFromBitmap(bitmap).quad
                }
                else -> DocumentQuad.defaultInset(0.06f)
            }

            val uprightFile = withContext(Dispatchers.IO) {
                DocumentImageProcessor.saveBitmapAsJpeg(
                    bitmap,
                    DocumentImageProcessor.getTempDir(context),
                    prefix = "cap",
                    quality = quality.jpegQuality
                )
            }
            bitmap.recycle()

            val newPage = PendingScanPage(
                id = UUID.randomUUID().toString(),
                originalPath = uprightFile.absolutePath,
                quad = initialQuad,
                filter = settings.value.defaultFilter
            )

            if (_captureMode.value == CaptureMode.BATCH && _pendingPages.value.isNotEmpty()) {
                _pendingPages.update { it + newPage }
                _toastMessage.tryEmit("Sayfa ${_pendingPages.value.size} eklendi")
            } else if (_captureMode.value == CaptureMode.BATCH) {
                _pendingPages.value = listOf(newPage)
                _toastMessage.tryEmit("Sayfa 1 eklendi • Devam edin veya tamamlayın")
            } else {
                _pendingPages.value = listOf(newPage)
                _activePendingIndex.value = 0
                loadCropEditorForActivePage(autoRunAi = settings.value.autoAiRefine)
                onNavigateToCrop()
            }
        }
    }

    fun handleGalleryImport(
        uris: List<Uri>,
        onNavigateToCrop: () -> Unit
    ) {
        if (uris.isEmpty()) return
        viewModelScope.launch {
            val context = getApplication<Application>()
            val quality = settings.value.scanQuality
            val isBookMode = _captureMode.value == CaptureMode.BOOK
            val autoDetect = settings.value.autoEdgeDetection
            val importedPages = withContext(Dispatchers.IO) {
                uris.flatMap { uri ->
                    val bmp = DocumentImageProcessor.loadBitmapFromUri(context, uri, quality.maxDimPx)
                        ?: return@flatMap emptyList()
                    if (isBookMode) {
                        val (leftBmp, rightBmp) = DocumentToolsUtils.splitBookSpread(bmp)
                        bmp.recycle()
                        val tempDir = DocumentImageProcessor.getTempDir(context)
                        val f1 = DocumentImageProcessor.saveBitmapAsJpeg(leftBmp, tempDir, "book_l", quality.jpegQuality)
                        val f2 = DocumentImageProcessor.saveBitmapAsJpeg(rightBmp, tempDir, "book_r", quality.jpegQuality)
                        val q1 = if (autoDetect) {
                            val det = DocumentEdgeDetector.detectFromBitmap(leftBmp)
                            if (det.detected && det.quad.area() >= 0.25f) det.quad else DocumentQuad.defaultInset(0.03f)
                        } else DocumentQuad.defaultInset(0.03f)
                        val q2 = if (autoDetect) {
                            val det = DocumentEdgeDetector.detectFromBitmap(rightBmp)
                            if (det.detected && det.quad.area() >= 0.25f) det.quad else DocumentQuad.defaultInset(0.03f)
                        } else DocumentQuad.defaultInset(0.03f)
                        leftBmp.recycle()
                        rightBmp.recycle()
                        listOf(
                            PendingScanPage(
                                id = UUID.randomUUID().toString(),
                                originalPath = f1.absolutePath,
                                quad = q1,
                                filter = settings.value.defaultFilter,
                                suggestedTitle = "Kitap Taraması",
                                suggestedCategory = DocumentCategory.NOTES
                            ),
                            PendingScanPage(
                                id = UUID.randomUUID().toString(),
                                originalPath = f2.absolutePath,
                                quad = q2,
                                filter = settings.value.defaultFilter,
                                suggestedTitle = "Kitap Taraması",
                                suggestedCategory = DocumentCategory.NOTES
                            )
                        )
                    } else {
                        val saved = DocumentImageProcessor.saveBitmapAsJpeg(
                            bmp,
                            DocumentImageProcessor.getTempDir(context),
                            prefix = "imp",
                            quality = quality.jpegQuality
                        )
                        val initialQuad = if (autoDetect) {
                            DocumentEdgeDetector.detectFromBitmap(bmp).quad
                        } else {
                            DocumentQuad.defaultInset(0.06f)
                        }
                        bmp.recycle()
                        listOf(
                            PendingScanPage(
                                id = UUID.randomUUID().toString(),
                                originalPath = saved.absolutePath,
                                quad = initialQuad,
                                filter = settings.value.defaultFilter
                            )
                        )
                    }
                }
            }
            if (importedPages.isEmpty()) {
                _toastMessage.tryEmit("Seçilen görseller yüklenemedi.")
                return@launch
            }
            _pendingPages.value = importedPages
            _activePendingIndex.value = 0
            loadCropEditorForActivePage(autoRunAi = settings.value.autoAiRefine && !isBookMode)
            if (isBookMode) {
                _toastMessage.tryEmit("Kitap çift sayfası ${importedPages.size} sayfaya bölündü")
            }
            onNavigateToCrop()
        }
    }

    fun handleGalleryOcrImport(uri: Uri, onNavigateToOcr: () -> Unit) {
        viewModelScope.launch {
            val context = getApplication<Application>()
            val path = withContext(Dispatchers.IO) {
                val bmp = DocumentImageProcessor.loadBitmapFromUri(context, uri, 1800) ?: return@withContext null
                val saved = DocumentImageProcessor.saveBitmapAsJpeg(
                    bmp,
                    DocumentImageProcessor.getTempDir(context),
                    prefix = "ocr_imp",
                    quality = 90
                )
                bmp.recycle()
                saved.absolutePath
            }
            if (path == null) {
                _toastMessage.tryEmit("Görsel yüklenemedi.")
                return@launch
            }
            openOcrForImagePath(path, title = "OCR Sonucu", documentId = null)
            onNavigateToOcr()
        }
    }

    fun scanQrFromGalleryUri(uri: Uri) {
        viewModelScope.launch {
            _qrState.value = QrResultState(isLoading = true)
            val context = getApplication<Application>()
            val bmp = withContext(Dispatchers.IO) {
                DocumentImageProcessor.loadBitmapFromUri(context, uri, 1280)
            }
            if (bmp == null) {
                _qrState.value = QrResultState(error = "Görsel okunamadı.")
                return@launch
            }
            when (val res = aiAnalyzer.readQrOrBarcode(bmp)) {
                is AiTextOutcome.Success -> _qrState.value = QrResultState(resultText = res.text)
                is AiTextOutcome.Error -> _qrState.value = QrResultState(error = res.message)
            }
            bmp.recycle()
        }
    }

    fun clearQrState() {
        _qrState.value = QrResultState()
    }

    fun openPendingBatchInCrop(onNavigateToCrop: () -> Unit) {
        if (_pendingPages.value.isEmpty()) return
        _activePendingIndex.value = 0
        loadCropEditorForActivePage(autoRunAi = settings.value.autoAiRefine)
        onNavigateToCrop()
    }

    fun openExistingPageForEdit(page: PageEntity, onNavigateToCrop: () -> Unit) {
        editingExistingPageId = page.id
        editingExistingDocumentId = page.documentId
        appendTargetDocumentId = null
        val filter = runCatching { ScanFilter.valueOf(page.filterName) }.getOrDefault(ScanFilter.AUTO)
        _pendingPages.value = listOf(
            PendingScanPage(
                id = page.id.toString(),
                originalPath = page.originalPath,
                quad = page.toQuad(),
                rotationDegrees = page.rotationDegrees,
                filter = filter,
                brightness = page.brightness,
                contrast = page.contrast,
                aiDetected = page.aiDetected
            )
        )
        _activePendingIndex.value = 0
        loadCropEditorForActivePage(autoRunAi = false)
        onNavigateToCrop()
    }

    fun loadCropEditorForActivePage(autoRunAi: Boolean = false) {
        val page = _pendingPages.value.getOrNull(_activePendingIndex.value) ?: return
        aiJob?.cancel()
        _cropState.value = CropEditorState(
            sourcePath = page.originalPath,
            quad = page.quad,
            rotationDegrees = page.rotationDegrees,
            isLoadingImage = true,
            aiApplied = page.aiDetected,
            suggestedTitle = page.suggestedTitle,
            suggestedCategory = page.suggestedCategory
        )

        viewModelScope.launch {
            val loaded = withContext(Dispatchers.IO) {
                val base = DocumentImageProcessor.loadBitmapFromFile(page.originalPath, 1600)
                if (base != null && page.rotationDegrees != 0) {
                    DocumentImageProcessor.rotateBitmap(base, page.rotationDegrees)
                } else {
                    base
                }
            }
            if (loaded == null) {
                _cropState.update { it.copy(isLoadingImage = false) }
                _toastMessage.tryEmit("Görsel açılamadı.")
                return@launch
            }
            _cropState.update { it.copy(bitmap = loaded, isLoadingImage = false) }
            if (autoRunAi) {
                runAiCornerDetection()
            }
        }
    }

    fun persistActiveCropToPending() {
        val current = _cropState.value
        val activeIdx = _activePendingIndex.value
        if (activeIdx !in _pendingPages.value.indices) return
        _pendingPages.update { list ->
            list.mapIndexed { idx, p ->
                if (idx == activeIdx) {
                    p.copy(
                        quad = current.quad,
                        rotationDegrees = current.rotationDegrees,
                        aiDetected = current.aiApplied,
                        suggestedTitle = current.suggestedTitle,
                        suggestedCategory = current.suggestedCategory
                    )
                } else p
            }
        }
    }

    fun selectPendingPageForCrop(index: Int) {
        if (index !in _pendingPages.value.indices || index == _activePendingIndex.value) return
        persistActiveCropToPending()
        _activePendingIndex.value = index
        loadCropEditorForActivePage(autoRunAi = false)
    }

    fun updateCropQuad(quad: DocumentQuad) {
        val safe = quad.coerceInBounds()
        _cropState.update { it.copy(quad = safe) }
        val activeIdx = _activePendingIndex.value
        if (activeIdx in _pendingPages.value.indices) {
            _pendingPages.update { list ->
                list.mapIndexed { idx, p -> if (idx == activeIdx) p.copy(quad = safe) else p }
            }
        }
    }

    fun snapQuadOnDevice() {
        val bmp = _cropState.value.bitmap ?: return
        viewModelScope.launch {
            val result = withContext(Dispatchers.Default) {
                DocumentEdgeDetector.detectFromBitmap(bmp)
            }
            _cropState.update {
                it.copy(
                    quad = result.quad,
                    aiState = if (result.detected) {
                        AiCornerUiState.Detected(
                            confidence = (result.confidence * 100).toInt(),
                            note = "Cihaz içi kenar algılama uygulandı.",
                            suggestedTitle = it.suggestedTitle ?: "",
                            suggestedCategory = it.suggestedCategory ?: DocumentCategory.OTHER
                        )
                    } else {
                        AiCornerUiState.Error("Belirgin kenar bulunamadı, köşeleri elle ayarlayabilirsiniz.")
                    }
                )
            }
        }
    }

    fun selectFullFrameQuad() {
        _cropState.update { it.copy(quad = DocumentQuad.fullFrame()) }
    }

    fun rotateCropImage90() {
        val current = _cropState.value
        val bmp = current.bitmap ?: return
        viewModelScope.launch {
            val rotated = withContext(Dispatchers.Default) {
                val copy = bmp.copy(bmp.config ?: Bitmap.Config.ARGB_8888, false)
                DocumentImageProcessor.rotateBitmap(copy, 90)
            }
            val newRot = (current.rotationDegrees + 90) % 360
            _cropState.update {
                it.copy(
                    bitmap = rotated,
                    rotationDegrees = newRot,
                    quad = it.quad.rotated90CW()
                )
            }
        }
    }

    fun splitActiveCropAsBookSpread() {
        val currentCrop = _cropState.value
        val activeIdx = _activePendingIndex.value
        val activePage = _pendingPages.value.getOrNull(activeIdx) ?: return
        val sourceBmp = currentCrop.bitmap ?: return
        viewModelScope.launch {
            _cropState.update { it.copy(isWarping = true) }
            val context = getApplication<Application>()
            val quality = settings.value.scanQuality
            val autoDetect = settings.value.autoEdgeDetection
            val splitPages = withContext(Dispatchers.Default) {
                val hiResBase = DocumentImageProcessor.loadBitmapFromFile(
                    activePage.originalPath,
                    quality.maxDimPx
                ) ?: sourceBmp
                val rotatedHiRes = if (currentCrop.rotationDegrees != 0) {
                    DocumentImageProcessor.rotateBitmap(hiResBase, currentCrop.rotationDegrees)
                } else hiResBase
                val warpedSpread = DocumentImageProcessor.warpPerspective(
                    rotatedHiRes,
                    currentCrop.quad,
                    quality.maxDimPx
                )
                if (rotatedHiRes !== hiResBase) rotatedHiRes.recycle()
                if (hiResBase !== sourceBmp) hiResBase.recycle()

                val (leftBmp, rightBmp) = DocumentToolsUtils.splitBookSpread(warpedSpread)
                warpedSpread.recycle()

                val tempDir = DocumentImageProcessor.getTempDir(context)
                val f1 = DocumentImageProcessor.saveBitmapAsJpeg(leftBmp, tempDir, "book_l", quality.jpegQuality)
                val f2 = DocumentImageProcessor.saveBitmapAsJpeg(rightBmp, tempDir, "book_r", quality.jpegQuality)
                val q1 = if (autoDetect) {
                    val det = DocumentEdgeDetector.detectFromBitmap(leftBmp)
                    if (det.detected && det.quad.area() >= 0.30f) det.quad else DocumentQuad.fullFrame()
                } else DocumentQuad.fullFrame()
                val q2 = if (autoDetect) {
                    val det = DocumentEdgeDetector.detectFromBitmap(rightBmp)
                    if (det.detected && det.quad.area() >= 0.30f) det.quad else DocumentQuad.fullFrame()
                } else DocumentQuad.fullFrame()
                leftBmp.recycle()
                rightBmp.recycle()

                listOf(
                    PendingScanPage(
                        id = UUID.randomUUID().toString(),
                        originalPath = f1.absolutePath,
                        quad = q1,
                        filter = activePage.filter,
                        suggestedTitle = activePage.suggestedTitle ?: "Kitap Taraması",
                        suggestedCategory = activePage.suggestedCategory ?: DocumentCategory.NOTES
                    ),
                    PendingScanPage(
                        id = UUID.randomUUID().toString(),
                        originalPath = f2.absolutePath,
                        quad = q2,
                        filter = activePage.filter,
                        suggestedTitle = activePage.suggestedTitle ?: "Kitap Taraması",
                        suggestedCategory = activePage.suggestedCategory ?: DocumentCategory.NOTES
                    )
                )
            }

            // Replace current page with the 2 split pages
            _pendingPages.update { list ->
                buildList {
                    list.forEachIndexed { idx, p ->
                        if (idx == activeIdx) {
                            addAll(splitPages)
                        } else {
                            add(p)
                        }
                    }
                }
            }
            if (editingExistingPageId != null) {
                // If splitting an existing saved page during edit, let save handle replacing cleanly or clear edit ID if multi-page
                editingExistingPageId = null
                editingExistingDocumentId = null
            }
            _cropState.update { it.copy(isWarping = false) }
            loadCropEditorForActivePage(autoRunAi = false)
            _toastMessage.tryEmit("Çift sayfa 2 ayrı sayfaya bölündü")
        }
    }

    fun runAiCornerDetection() {
        val bmp = _cropState.value.bitmap ?: return
        aiJob?.cancel()
        aiJob = viewModelScope.launch {
            _cropState.update { it.copy(aiState = AiCornerUiState.Analyzing) }
            when (val outcome = aiAnalyzer.detectDocumentCorners(bmp)) {
                is AiCornerOutcome.Success -> {
                    val analysis = outcome.analysis
                    _cropState.update {
                        it.copy(
                            quad = analysis.quad,
                            aiApplied = true,
                            suggestedTitle = analysis.suggestedTitle,
                            suggestedCategory = analysis.suggestedCategory,
                            aiState = AiCornerUiState.Detected(
                                confidence = analysis.confidence,
                                note = analysis.note,
                                suggestedTitle = analysis.suggestedTitle,
                                suggestedCategory = analysis.suggestedCategory
                            )
                        )
                    }
                }
                is AiCornerOutcome.Error -> {
                    Log.w(TAG, "AI corner error: ${outcome.message}")
                    _cropState.update { it.copy(aiState = AiCornerUiState.Error(outcome.message)) }
                }
            }
        }
    }

    fun confirmCropAndEnhance(onNavigateToEnhance: () -> Unit) {
        val currentCrop = _cropState.value
        val sourceBmp = currentCrop.bitmap ?: return
        val activePage = _pendingPages.value.getOrNull(_activePendingIndex.value) ?: return

        viewModelScope.launch {
            _cropState.update { it.copy(isWarping = true) }

            val quality = settings.value.scanQuality
            val activePreset = if (editingExistingPageId == null && appendTargetDocumentId == null) {
                _activeWorkflowPreset.value
            } else null
            val initialFilter = if (editingExistingPageId != null) {
                activePage.filter
            } else if (activePreset != null) {
                activePreset.defaultFilter
            } else if (settings.value.autoEnhanceOnCrop) {
                settings.value.defaultFilter
            } else {
                ScanFilter.ORIGINAL
            }

            val result = withContext(Dispatchers.Default) {
                val hiResBase = DocumentImageProcessor.loadBitmapFromFile(
                    activePage.originalPath,
                    quality.maxDimPx
                ) ?: sourceBmp
                val rotatedHiRes = if (currentCrop.rotationDegrees != 0) {
                    DocumentImageProcessor.rotateBitmap(hiResBase, currentCrop.rotationDegrees)
                } else {
                    hiResBase
                }
                val warped = DocumentImageProcessor.warpPerspective(
                    rotatedHiRes,
                    currentCrop.quad,
                    quality.maxDimPx
                )
                if (rotatedHiRes !== sourceBmp) rotatedHiRes.recycle()

                val preview = DocumentImageProcessor.applyFilter(
                    warped,
                    initialFilter,
                    activePage.brightness,
                    activePage.contrast,
                    cleanShadows = activePage.shadowCleanEnabled
                )
                warped to preview
            }

            _pendingPages.update { list ->
                list.mapIndexed { idx, p ->
                    if (idx == _activePendingIndex.value) {
                        p.copy(
                            quad = currentCrop.quad,
                            rotationDegrees = currentCrop.rotationDegrees,
                            filter = initialFilter,
                            aiDetected = currentCrop.aiApplied,
                            suggestedTitle = currentCrop.suggestedTitle,
                            suggestedCategory = currentCrop.suggestedCategory
                        )
                    } else p
                }
            }

            val defaultCategory = activePreset?.targetCategory
                ?: currentCrop.suggestedCategory
                ?: DocumentCategory.OTHER
            val defaultTitle = currentCrop.suggestedTitle?.takeIf { it.isNotBlank() }
                ?: activePreset?.let { preset ->
                    val stamp = SimpleDateFormat("dd MMM", Locale("tr", "TR")).format(Date())
                    "${preset.name} • $stamp"
                }
                ?: generateDefaultTitle(defaultCategory)
            val defaultTags = listOfNotNull(activePreset?.autoTag?.trim()?.takeIf { it.isNotBlank() })

            preAiCleanupBitmap = null
            _cropState.update { it.copy(isWarping = false) }
            _enhanceState.value = EnhanceEditorState(
                rawCroppedBitmap = result.first,
                previewBitmap = result.second,
                filter = initialFilter,
                brightness = activePage.brightness,
                contrast = activePage.contrast,
                rotationDegrees = currentCrop.rotationDegrees,
                shadowCleanEnabled = activePage.shadowCleanEnabled,
                documentTitle = defaultTitle,
                documentCategory = defaultCategory,
                tags = defaultTags
            )
            onNavigateToEnhance()
            if (settings.value.autoAiRefine && editingExistingPageId == null && appendTargetDocumentId == null && activePreset == null) {
                suggestMetadataForEnhance(silent = true)
            }
        }
    }

    fun selectPendingPageForEnhance(index: Int) {
        if (index !in _pendingPages.value.indices || index == _activePendingIndex.value) return
        persistActiveEnhanceToPending()
        _activePendingIndex.value = index
        val target = _pendingPages.value[index]
        val quality = settings.value.scanQuality
        val currentTitle = _enhanceState.value.documentTitle
        val currentCategory = _enhanceState.value.documentCategory
        val currentTags = _enhanceState.value.tags

        viewModelScope.launch {
            _enhanceState.update { it.copy(isProcessing = true) }
            val result = withContext(Dispatchers.Default) {
                val base = DocumentImageProcessor.loadBitmapFromFile(target.originalPath, quality.maxDimPx)
                    ?: return@withContext null
                val rotated = if (target.rotationDegrees != 0) {
                    DocumentImageProcessor.rotateBitmap(base, target.rotationDegrees)
                } else base
                val warped = DocumentImageProcessor.warpPerspective(rotated, target.quad, quality.maxDimPx)
                if (rotated !== base) rotated.recycle()
                if (base !== rotated) base.recycle()
                val preview = DocumentImageProcessor.applyFilter(
                    warped,
                    target.filter,
                    target.brightness,
                    target.contrast,
                    cleanShadows = target.shadowCleanEnabled
                )
                warped to preview
            }
            if (result == null) {
                _enhanceState.update { it.copy(isProcessing = false) }
                _toastMessage.tryEmit("Sayfa yüklenemedi.")
                return@launch
            }
            preAiCleanupBitmap = null
            _enhanceState.value = EnhanceEditorState(
                rawCroppedBitmap = result.first,
                previewBitmap = result.second,
                filter = target.filter,
                brightness = target.brightness,
                contrast = target.contrast,
                rotationDegrees = target.rotationDegrees,
                shadowCleanEnabled = target.shadowCleanEnabled,
                documentTitle = currentTitle,
                documentCategory = currentCategory,
                tags = currentTags
            )
        }
    }

    private fun persistActiveEnhanceToPending() {
        val state = _enhanceState.value
        val activeIdx = _activePendingIndex.value
        if (activeIdx !in _pendingPages.value.indices) return
        _pendingPages.update { list ->
            list.mapIndexed { idx, p ->
                if (idx == activeIdx) {
                    p.copy(
                        filter = state.filter,
                        brightness = state.brightness,
                        contrast = state.contrast,
                        rotationDegrees = state.rotationDegrees,
                        shadowCleanEnabled = state.shadowCleanEnabled
                    )
                } else p
            }
        }
    }

    fun selectFilter(filter: ScanFilter) {
        _enhanceState.update { it.copy(filter = filter) }
        persistActiveEnhanceToPending()
        recomputeEnhancePreview()
    }

    fun setEnhanceBrightness(value: Float) {
        _enhanceState.update { it.copy(brightness = value.coerceIn(-0.4f, 0.4f)) }
        persistActiveEnhanceToPending()
        recomputeEnhancePreview()
    }

    fun setEnhanceContrast(value: Float) {
        _enhanceState.update { it.copy(contrast = value.coerceIn(0.6f, 1.6f)) }
        persistActiveEnhanceToPending()
        recomputeEnhancePreview()
    }

    fun resetEnhanceAdjustments() {
        _enhanceState.update { it.copy(brightness = 0f, contrast = 1f) }
        persistActiveEnhanceToPending()
        recomputeEnhancePreview()
    }

    fun rotateEnhanceImage90() {
        val raw = _enhanceState.value.rawCroppedBitmap ?: return
        viewModelScope.launch {
            val rotated = withContext(Dispatchers.Default) {
                val copy = raw.copy(raw.config ?: Bitmap.Config.ARGB_8888, false)
                DocumentImageProcessor.rotateBitmap(copy, 90)
            }
            _enhanceState.update {
                it.copy(
                    rawCroppedBitmap = rotated,
                    rotationDegrees = (it.rotationDegrees + 90) % 360
                )
            }
            persistActiveEnhanceToPending()
            recomputeEnhancePreview()
        }
    }

    fun updateEnhanceTitle(title: String) {
        _enhanceState.update { it.copy(documentTitle = title) }
    }

    fun updateEnhanceTags(tags: List<String>) {
        val cleaned = tags.map { it.trim().replace(",", "") }.filter { it.isNotEmpty() }.distinct()
        _enhanceState.update { it.copy(tags = cleaned) }
    }

    fun suggestMetadataForEnhance(silent: Boolean = false) {
        val bmp = _enhanceState.value.rawCroppedBitmap ?: _enhanceState.value.previewBitmap ?: return
        if (_enhanceState.value.isSuggestingMetadata) return
        val titleSnapshotBefore = _enhanceState.value.documentTitle
        viewModelScope.launch {
            _enhanceState.update { it.copy(isSuggestingMetadata = true) }
            when (val outcome = aiAnalyzer.suggestDocumentMetadata(bmp)) {
                is AiMetadataOutcome.Success -> {
                    val sug = outcome.suggestion
                    _enhanceState.update { cur ->
                        val userEditedTitle = cur.documentTitle != titleSnapshotBefore
                        val mergedTags = (cur.tags + sug.tags).distinct().take(6)
                        cur.copy(
                            documentTitle = if (userEditedTitle) cur.documentTitle else sug.title,
                            documentCategory = sug.category,
                            tags = mergedTags,
                            isSuggestingMetadata = false
                        )
                    }
                    if (!silent) {
                        _toastMessage.tryEmit("YZ başlık, kategori ve etiketler önerildi")
                    }
                }
                is AiMetadataOutcome.Error -> {
                    _enhanceState.update { it.copy(isSuggestingMetadata = false) }
                    if (!silent) {
                        _toastMessage.tryEmit(outcome.message)
                    }
                }
            }
        }
    }

    fun updateEnhanceCategory(category: DocumentCategory) {
        _enhanceState.update { state ->
            val currentAutoOld = generateDefaultTitle(state.documentCategory)
            val shouldRefreshTitle = state.documentTitle.isBlank() ||
                state.documentTitle.startsWith("Tarama ") ||
                state.documentTitle == currentAutoOld ||
                DocumentCategory.selectableCategories.any { cat ->
                    state.documentTitle == settings.value.namingTemplate.formatTitle(cat, settings.value.namingPrefix)
                }
            state.copy(
                documentCategory = category,
                documentTitle = if (shouldRefreshTitle) generateDefaultTitle(category) else state.documentTitle
            )
        }
    }

    fun toggleEnhanceShadowClean() {
        val next = !_enhanceState.value.shadowCleanEnabled
        _enhanceState.update { it.copy(shadowCleanEnabled = next) }
        persistActiveEnhanceToPending()
        recomputeEnhancePreview()
    }

    fun cleanEnhanceWithAi() {
        val currentRaw = _enhanceState.value.rawCroppedBitmap ?: return
        if (_enhanceState.value.isCleaningWithAi) return
        aiCleanupJob?.cancel()
        aiCleanupJob = viewModelScope.launch {
            _enhanceState.update { it.copy(isCleaningWithAi = true, aiCleanupError = null) }
            when (val outcome = aiAnalyzer.cleanFingersAndCreasesWithAi(currentRaw)) {
                is AiImageCleanupOutcome.Success -> {
                    preAiCleanupBitmap = currentRaw
                    _enhanceState.update {
                        it.copy(
                            rawCroppedBitmap = outcome.bitmap,
                            isCleaningWithAi = false,
                            aiCleanupError = null,
                            canUndoAiCleanup = true
                        )
                    }
                    recomputeEnhancePreview()
                    _toastMessage.tryEmit("Parmak, gölge ve kırışıklıklar temizlendi")
                }
                is AiImageCleanupOutcome.Error -> {
                    _enhanceState.update {
                        it.copy(
                            isCleaningWithAi = false,
                            aiCleanupError = outcome.message
                        )
                    }
                }
            }
        }
    }

    fun undoEnhanceAiCleanup() {
        val prev = preAiCleanupBitmap ?: return
        preAiCleanupBitmap = null
        _enhanceState.update {
            it.copy(
                rawCroppedBitmap = prev,
                canUndoAiCleanup = false,
                aiCleanupError = null
            )
        }
        recomputeEnhancePreview()
        _toastMessage.tryEmit("YZ temizliği geri alındı")
    }

    fun clearEnhanceAiCleanupError() {
        _enhanceState.update { it.copy(aiCleanupError = null) }
    }

    private fun recomputeEnhancePreview() {
        val state = _enhanceState.value
        val raw = state.rawCroppedBitmap ?: return
        filterJob?.cancel()
        filterJob = viewModelScope.launch {
            _enhanceState.update { it.copy(isProcessing = true) }
            val filtered = withContext(Dispatchers.Default) {
                DocumentImageProcessor.applyFilter(
                    raw,
                    state.filter,
                    state.brightness,
                    state.contrast,
                    cleanShadows = state.shadowCleanEnabled
                )
            }
            _enhanceState.update { it.copy(previewBitmap = filtered, isProcessing = false) }
        }
    }

    fun saveCurrentScan(onSaved: (documentId: Long) -> Unit) {
        val enhance = _enhanceState.value
        val finalBitmap = enhance.previewBitmap ?: enhance.rawCroppedBitmap ?: return
        val activePage = _pendingPages.value.getOrNull(_activePendingIndex.value) ?: return

        viewModelScope.launch {
            _enhanceState.update { it.copy(isSaving = true) }
            val context = getApplication<Application>()
            val scansDir = DocumentImageProcessor.getScansDir(context)
            val quality = settings.value.scanQuality

            val savedDocId = withContext(Dispatchers.IO) {
                val processedFile = DocumentImageProcessor.saveBitmapAsJpeg(
                    finalBitmap,
                    scansDir,
                    prefix = "page",
                    quality = quality.jpegQuality
                )

                val existingPageId = editingExistingPageId
                val existingDocId = editingExistingDocumentId
                if (existingPageId != null && existingDocId != null) {
                    repository.updateExistingPage(
                        pageId = existingPageId,
                        processedPath = processedFile.absolutePath,
                        quad = activePage.quad,
                        rotationDegrees = enhance.rotationDegrees,
                        filter = enhance.filter,
                        brightness = enhance.brightness,
                        contrast = enhance.contrast,
                        aiDetected = activePage.aiDetected
                    )
                    existingDocId
                } else {
                    val srcOrig = File(activePage.originalPath)
                    val permOrig = if (srcOrig.exists()) {
                        val dest = File(scansDir, "orig_${UUID.randomUUID()}.jpg")
                        srcOrig.copyTo(dest, overwrite = true)
                        dest.absolutePath
                    } else {
                        processedFile.absolutePath
                    }

                    val inputs = mutableListOf<SavedPageInput>()

                    _pendingPages.value.forEachIndexed { idx, pendingPage ->
                        if (idx == _activePendingIndex.value) {
                            inputs.add(
                                SavedPageInput(
                                    originalPath = permOrig,
                                    processedPath = processedFile.absolutePath,
                                    quad = pendingPage.quad,
                                    rotationDegrees = enhance.rotationDegrees,
                                    filter = enhance.filter,
                                    brightness = enhance.brightness,
                                    contrast = enhance.contrast,
                                    aiDetected = pendingPage.aiDetected
                                )
                            )
                            return@forEachIndexed
                        }
                        val extraBase = DocumentImageProcessor.loadBitmapFromFile(
                            pendingPage.originalPath,
                            quality.maxDimPx
                        ) ?: return@forEachIndexed
                        val extraRotated = if (pendingPage.rotationDegrees != 0) {
                            DocumentImageProcessor.rotateBitmap(extraBase, pendingPage.rotationDegrees)
                        } else extraBase
                        val warped = DocumentImageProcessor.warpPerspective(
                            extraRotated,
                            pendingPage.quad,
                            quality.maxDimPx
                        )
                        val filtered = DocumentImageProcessor.applyFilter(
                            warped,
                            pendingPage.filter,
                            pendingPage.brightness,
                            pendingPage.contrast,
                            cleanShadows = pendingPage.shadowCleanEnabled
                        )
                        val extraProcessed = DocumentImageProcessor.saveBitmapAsJpeg(
                            filtered,
                            scansDir,
                            prefix = "page",
                            quality = quality.jpegQuality
                        )
                        val extraOrigFile = File(pendingPage.originalPath)
                        val extraPermOrig = if (extraOrigFile.exists()) {
                            val dest = File(scansDir, "orig_${UUID.randomUUID()}.jpg")
                            extraOrigFile.copyTo(dest, overwrite = true)
                            dest.absolutePath
                        } else {
                            extraProcessed.absolutePath
                        }
                        if (extraRotated !== extraBase) extraRotated.recycle()
                        extraBase.recycle()
                        warped.recycle()
                        filtered.recycle()

                        inputs.add(
                            SavedPageInput(
                                originalPath = extraPermOrig,
                                processedPath = extraProcessed.absolutePath,
                                quad = pendingPage.quad,
                                rotationDegrees = pendingPage.rotationDegrees,
                                filter = pendingPage.filter,
                                brightness = pendingPage.brightness,
                                contrast = pendingPage.contrast,
                                aiDetected = pendingPage.aiDetected
                            )
                        )
                    }

                    val appendTarget = appendTargetDocumentId
                    if (appendTarget != null) {
                        repository.appendPagesToDocument(appendTarget, inputs)
                        appendTarget
                    } else {
                        val activePreset = _activeWorkflowPreset.value
                        val targetFolderId = activePreset?.targetFolderId ?: resolveAutoFolderId(
                            category = enhance.documentCategory,
                            fallbackFolderId = _selectedFolderId.value
                        )
                        val newDocId = repository.createDocumentWithPages(
                            title = enhance.documentTitle.ifBlank { generateDefaultTitle() },
                            category = enhance.documentCategory,
                            pages = inputs,
                            folderId = targetFolderId,
                            tags = enhance.tags
                        )
                        if (activePreset != null && activePreset.targetStatus != DocumentWorkflowStatus.NONE) {
                            statusStore.setStatus(newDocId, activePreset.targetStatus)
                        }
                        newDocId
                    }
                }
            }

            _activeWorkflowPreset.value = null
            _enhanceState.update { it.copy(isSaving = false) }
            clearPendingSession()
            editingExistingPageId = null
            editingExistingDocumentId = null
            appendTargetDocumentId = null
            refreshStorageStats()
            refreshHomeWidget()
            triggerAutoDriveBackupIfEnabled()
            _toastMessage.tryEmit("Belge kaydedildi")
            onSaved(savedDocId)
        }
    }

    // Folder management
    fun createFolder(name: String, colorHex: String = "#0F766E") {
        viewModelScope.launch {
            repository.createFolder(name, colorHex)
            _toastMessage.tryEmit("Klasör oluşturuldu")
        }
    }

    fun deleteFolder(folder: FolderEntity) {
        viewModelScope.launch {
            if (_selectedFolderId.value == folder.id) _selectedFolderId.value = null
            repository.deleteFolder(folder.id)
            _toastMessage.tryEmit("Klasör silindi")
        }
    }

    fun moveDocumentToFolder(documentId: Long, folderId: Long?) {
        viewModelScope.launch {
            repository.moveDocumentToFolder(documentId, folderId)
            _toastMessage.tryEmit("Belge klasöre taşındı")
        }
    }

    fun moveDocumentsToFolder(docIds: Set<Long>, folderId: Long?) {
        viewModelScope.launch {
            docIds.forEach { repository.moveDocumentToFolder(it, folderId) }
            _toastMessage.tryEmit("${docIds.size} belge taşındı")
        }
    }

    // Signatures
    fun saveSignature(label: String, bitmap: Bitmap) {
        viewModelScope.launch {
            val context = getApplication<Application>()
            val file = withContext(Dispatchers.IO) {
                DocumentToolsUtils.saveSignaturePng(context, bitmap)
            }
            repository.saveSignature(label, file.absolutePath)
            _toastMessage.tryEmit("İmza kaydedildi")
        }
    }

    fun deleteSignature(signature: SignatureEntity) {
        viewModelScope.launch {
            repository.deleteSignature(signature)
            if (_signaturePlacementState.value?.selectedSignature?.id == signature.id) {
                _signaturePlacementState.update { it?.copy(selectedSignature = null) }
            }
            _toastMessage.tryEmit("İmza silindi")
        }
    }

    fun openSignaturePlacement(documentId: Long, page: PageEntity, initialSignature: SignatureEntity? = null) {
        val chosen = initialSignature ?: signatures.value.firstOrNull()
        _signaturePlacementState.value = SignaturePlacementState(
            documentId = documentId,
            page = page,
            selectedSignature = chosen
        )
    }

    fun selectPlacementSignature(signature: SignatureEntity) {
        _signaturePlacementState.update { it?.copy(selectedSignature = signature) }
    }

    fun clearSignaturePlacement() {
        _signaturePlacementState.value = null
    }

    fun stampSignatureOnPage(
        page: PageEntity,
        signature: SignatureEntity,
        centerNormX: Float = 0.72f,
        centerNormY: Float = 0.84f,
        widthFraction: Float = 0.34f
    ) {
        viewModelScope.launch {
            val context = getApplication<Application>()
            val scansDir = DocumentImageProcessor.getScansDir(context)
            val savedPath = withContext(Dispatchers.IO) {
                val pageBmp = DocumentImageProcessor.loadBitmapFromFile(page.processedPath, 2200)
                    ?: return@withContext null
                val sigBmp = android.graphics.BitmapFactory.decodeFile(signature.imagePath)
                    ?: return@withContext null
                val stamped = DocumentToolsUtils.stampSignature(pageBmp, sigBmp, centerNormX, centerNormY, widthFraction)
                val file = DocumentImageProcessor.saveBitmapAsJpeg(stamped, scansDir, "signed", 92)
                pageBmp.recycle()
                sigBmp.recycle()
                stamped.recycle()
                file.absolutePath
            }
            if (savedPath != null) {
                repository.updateExistingPage(
                    pageId = page.id,
                    processedPath = savedPath,
                    quad = page.toQuad(),
                    rotationDegrees = page.rotationDegrees,
                    filter = runCatching { ScanFilter.valueOf(page.filterName) }.getOrDefault(ScanFilter.AUTO),
                    brightness = page.brightness,
                    contrast = page.contrast,
                    aiDetected = page.aiDetected
                )
                _toastMessage.tryEmit("İmza belgeye eklendi")
            } else {
                _toastMessage.tryEmit("İmza eklenemedi.")
            }
        }
    }

    fun openAnnotatePage(documentId: Long, page: PageEntity, autoScanPii: Boolean = false) {
        _annotatePageState.value = AnnotationPageState(
            documentId = documentId,
            page = page,
            readableImagePath = page.processedPath,
            autoScanPiiOnOpen = autoScanPii
        )
        viewModelScope.launch {
            val context = getApplication<Application>()
            val (readable, locked) = withContext(Dispatchers.IO) {
                val doc = repository.getDocumentOnce(documentId)
                val path = VaultSecurityManager.resolveReadablePath(context, page.processedPath)
                path to (doc?.document?.isLocked == true)
            }
            _annotatePageState.update { current ->
                if (current?.page?.id == page.id) {
                    current.copy(
                        readableImagePath = readable,
                        isLockedDocument = locked
                    )
                } else current
            }
            if (autoScanPii) {
                scanSensitivePiiInAnnotate()
            }
        }
    }

    fun scanSensitivePiiInAnnotate() {
        val current = _annotatePageState.value ?: return
        if (current.isScanningPii) return
        _annotatePageState.update { it?.copy(isScanningPii = true, piiError = null) }
        viewModelScope.launch {
            val context = getApplication<Application>()
            val bmp = withContext(Dispatchers.IO) {
                val path = VaultSecurityManager.resolveReadablePath(context, current.page.processedPath)
                DocumentImageProcessor.loadBitmapFromFile(path, 1600)
            }
            if (bmp == null) {
                _annotatePageState.update {
                    it?.copy(isScanningPii = false, piiError = "Sayfa görseli okunamadı.", piiScannedOnce = true)
                }
                return@launch
            }
            when (val outcome = aiAnalyzer.detectSensitivePiiRegions(bmp)) {
                is AiPiiOutcome.Success -> {
                    _annotatePageState.update { state ->
                        if (state?.page?.id == current.page.id) {
                            state.copy(
                                isScanningPii = false,
                                detectedPiiItems = outcome.items,
                                piiError = null,
                                piiScannedOnce = true
                            )
                        } else state
                    }
                    if (outcome.items.isEmpty()) {
                        _toastMessage.tryEmit("T.C. Kimlik, IBAN veya telefon tespit edilmedi.")
                    } else {
                        _toastMessage.tryEmit("${outcome.items.size} hassas bilgi alanı işaretlendi")
                    }
                }
                is AiPiiOutcome.Error -> {
                    _annotatePageState.update { state ->
                        if (state?.page?.id == current.page.id) {
                            state.copy(
                                isScanningPii = false,
                                piiError = outcome.message,
                                piiScannedOnce = true
                            )
                        } else state
                    }
                }
            }
            bmp.recycle()
        }
    }

    fun toggleDetectedPiiItem(itemId: String) {
        _annotatePageState.update { state ->
            state?.copy(
                detectedPiiItems = state.detectedPiiItems.map { item ->
                    if (item.id == itemId) item.copy(isSelected = !item.isSelected) else item
                }
            )
        }
    }

    fun clearPiiError() {
        _annotatePageState.update { it?.copy(piiError = null) }
    }

    fun clearAnnotatePage() {
        _annotatePageState.value = null
    }

    fun saveAnnotatedPage(
        page: PageEntity,
        strokes: List<NormalizedStroke>,
        redactions: List<NormalizedRectBox>,
        textNotes: List<NormalizedTextStamp>,
        onSaved: () -> Unit
    ) {
        if (strokes.isEmpty() && redactions.isEmpty() && textNotes.isEmpty()) {
            onSaved()
            return
        }
        val isLockedDoc = _annotatePageState.value?.isLockedDocument == true
        viewModelScope.launch {
            _annotatePageState.update { it?.copy(isSaving = true) }
            val context = getApplication<Application>()
            val scansDir = DocumentImageProcessor.getScansDir(context)
            val savedPath = withContext(Dispatchers.IO) {
                val readable = VaultSecurityManager.resolveReadablePath(context, page.processedPath)
                val baseBmp = DocumentImageProcessor.loadBitmapFromFile(readable, 2200)
                    ?: return@withContext null
                val annotated = DocumentToolsUtils.renderAnnotations(
                    pageBitmap = baseBmp,
                    strokes = strokes,
                    redactions = redactions,
                    textNotes = textNotes
                )
                val outFile = DocumentImageProcessor.saveBitmapAsJpeg(annotated, scansDir, "marked", 92)
                baseBmp.recycle()
                annotated.recycle()
                if (isLockedDoc) {
                    val enc = VaultSecurityManager.encryptFileToVault(context, outFile.absolutePath)
                    if (enc != null) {
                        DocumentImageProcessor.deleteFileQuietly(outFile.absolutePath)
                        enc.absolutePath
                    } else {
                        outFile.absolutePath
                    }
                } else {
                    outFile.absolutePath
                }
            }
            if (savedPath != null) {
                repository.updateExistingPage(
                    pageId = page.id,
                    processedPath = savedPath,
                    quad = page.toQuad(),
                    rotationDegrees = page.rotationDegrees,
                    filter = runCatching { ScanFilter.valueOf(page.filterName) }.getOrDefault(ScanFilter.AUTO),
                    brightness = page.brightness,
                    contrast = page.contrast,
                    aiDetected = page.aiDetected
                )
                refreshStorageStats()
                triggerAutoDriveBackupIfEnabled()
                _annotatePageState.value = null
                _toastMessage.tryEmit("İşaretler sayfaya kaydedildi")
                onSaved()
            } else {
                _annotatePageState.update { it?.copy(isSaving = false) }
                _toastMessage.tryEmit("İşaretleme kaydedilemedi.")
            }
        }
    }

    fun duplicatePage(page: PageEntity) {
        viewModelScope.launch {
            val context = getApplication<Application>()
            val scansDir = DocumentImageProcessor.getScansDir(context)
            val copied = withContext(Dispatchers.IO) {
                val src = File(page.processedPath)
                if (!src.exists()) return@withContext null
                val dest = File(scansDir, "dup_${System.currentTimeMillis()}.jpg")
                src.copyTo(dest, overwrite = true)
                dest.absolutePath
            }
            if (copied != null) {
                repository.appendPagesToDocument(
                    documentId = page.documentId,
                    pages = listOf(
                        SavedPageInput(
                            originalPath = copied,
                            processedPath = copied,
                            quad = page.toQuad(),
                            rotationDegrees = page.rotationDegrees,
                            filter = runCatching { ScanFilter.valueOf(page.filterName) }.getOrDefault(ScanFilter.AUTO),
                            brightness = page.brightness,
                            contrast = page.contrast,
                            aiDetected = page.aiDetected
                        )
                    )
                )
                refreshStorageStats()
                _toastMessage.tryEmit("Sayfa çoğaltıldı")
            } else {
                _toastMessage.tryEmit("Sayfa çoğaltılamadı.")
            }
        }
    }

    fun updateDocumentNotes(documentId: Long, text: String) {
        viewModelScope.launch {
            repository.updateExtractedText(documentId, text.trim())
            _toastMessage.tryEmit("Belge notu kaydedildi")
        }
    }

    // Watermark
    fun updateDocumentWatermark(documentId: Long, watermarkText: String) {
        viewModelScope.launch {
            repository.updateWatermark(documentId, watermarkText)
            _toastMessage.tryEmit(
                if (watermarkText.isBlank()) "Filigran kaldırıldı" else "Filigran güncellendi"
            )
        }
    }

    private fun refreshHomeWidget() {
        DocScannerWidgetProvider.requestRefresh(getApplication())
    }

    // Document CRUD
    fun renameDocument(documentId: Long, newTitle: String) {
        viewModelScope.launch {
            repository.renameDocument(documentId, newTitle)
            refreshHomeWidget()
            _toastMessage.tryEmit("Belge adı güncellendi")
        }
    }

    fun updateDocumentCategory(documentId: Long, category: DocumentCategory) {
        viewModelScope.launch {
            val movedFolderId = withContext(Dispatchers.IO) {
                repository.updateCategory(documentId, category)
                val autoFolderId = resolveAutoFolderId(category, fallbackFolderId = null)
                if (autoFolderId != null) {
                    repository.moveDocumentToFolder(documentId, autoFolderId)
                }
                autoFolderId
            }
            refreshHomeWidget()
            if (movedFolderId != null) {
                val folderName = folders.value.firstOrNull { it.id == movedFolderId }?.name ?: "Klasör"
                _toastMessage.tryEmit("Kategori kuralına göre \"$folderName\" klasörüne taşındı")
            }
        }
    }

    fun toggleFavorite(documentId: Long, isFavorite: Boolean) {
        viewModelScope.launch {
            repository.toggleFavorite(documentId, !isFavorite)
            refreshHomeWidget()
        }
    }

    fun togglePin(documentId: Long, isPinned: Boolean) {
        viewModelScope.launch {
            val next = !isPinned
            repository.togglePin(documentId, next)
            refreshHomeWidget()
            _toastMessage.tryEmit(if (next) "Belge en üste sabitlendi" else "Sabitleme kaldırıldı")
        }
    }

    fun deleteDocument(docWithPages: DocumentWithPages, onDeleted: () -> Unit = {}) {
        viewModelScope.launch {
            repository.moveToTrash(docWithPages.document.id)
            refreshStorageStats()
            refreshHomeWidget()
            _toastMessage.tryEmit("Çöp kutusuna taşındı (30 gün saklanır)")
            onDeleted()
        }
    }

    fun batchDeleteDocuments(docs: List<DocumentWithPages>) {
        viewModelScope.launch {
            docs.forEach { repository.moveToTrash(it.document.id) }
            refreshStorageStats()
            refreshHomeWidget()
            _toastMessage.tryEmit("${docs.size} belge çöp kutusuna taşındı")
        }
    }

    fun restoreDocument(docId: Long) {
        viewModelScope.launch {
            repository.restoreFromTrash(docId)
            refreshStorageStats()
            refreshHomeWidget()
            _toastMessage.tryEmit("Belge geri yüklendi")
        }
    }

    fun permanentlyDeleteDocument(docWithPages: DocumentWithPages) {
        viewModelScope.launch {
            repository.permanentlyDeleteDocument(docWithPages)
            refreshStorageStats()
            refreshHomeWidget()
            _toastMessage.tryEmit("Belge kalıcı olarak silindi")
        }
    }

    fun emptyTrash() {
        viewModelScope.launch {
            val current = trashedDocuments.value
            if (current.isEmpty()) return@launch
            repository.emptyTrash(current)
            refreshStorageStats()
            _toastMessage.tryEmit("Çöp kutusu boşaltıldı")
        }
    }

    fun deletePage(page: PageEntity, onDocumentRemoved: () -> Unit) {
        viewModelScope.launch {
            val docRemoved = repository.deletePage(page)
            refreshStorageStats()
            if (docRemoved) {
                _toastMessage.tryEmit("Son sayfa silindi, belge kaldırıldı")
                onDocumentRemoved()
            } else {
                _toastMessage.tryEmit("Sayfa silindi")
            }
        }
    }

    fun movePage(documentId: Long, pages: List<PageEntity>, fromIndex: Int, toIndex: Int) {
        if (fromIndex !in pages.indices || toIndex !in pages.indices || fromIndex == toIndex) return
        viewModelScope.launch {
            val mutable = pages.toMutableList()
            val item = mutable.removeAt(fromIndex)
            mutable.add(toIndex, item)
            repository.reorderPages(documentId, mutable)
        }
    }

    // PDF Export & Merge
    fun exportAndSharePdf(
        docWithPages: DocumentWithPages,
        watermarkOverride: String? = null,
        compressionOverride: PdfCompressionPreset? = null,
        includePageNumbersOverride: Boolean? = null
    ) {
        val paths = docWithPages.sortedPages.map { it.processedPath }
        if (paths.isEmpty()) return
        viewModelScope.launch {
            val context = getApplication<Application>()
            val wm = watermarkOverride ?: docWithPages.document.watermarkText
            val compression = compressionOverride ?: settings.value.pdfCompression
            val includeNumbers = includePageNumbersOverride ?: settings.value.pdfIncludePageNumbers
            try {
                val pdfFile = withContext(Dispatchers.IO) {
                    val readablePaths = paths.map { VaultSecurityManager.resolveReadablePath(context, it) }
                    PdfExporter.generatePdf(
                        context = context,
                        title = docWithPages.document.title,
                        imagePaths = readablePaths,
                        pageSize = settings.value.pdfPageSize,
                        watermarkText = wm,
                        compression = compression,
                        includePageNumbers = includeNumbers
                    )
                }
                PdfExporter.shareFile(
                    context = context,
                    file = pdfFile,
                    mimeType = "application/pdf",
                    chooserTitle = "PDF Paylaş"
                )
            } catch (e: Exception) {
                Log.e(TAG, "PDF export failed", e)
                _toastMessage.tryEmit("PDF oluşturulamadı.")
            }
        }
    }

    fun mergeDocumentsAndSharePdf(docs: List<DocumentWithPages>, outputTitle: String = "Birleştirilmiş_Belge") {
        val allPaths = docs.flatMap { d -> d.sortedPages.map { it.processedPath } }
        if (allPaths.isEmpty()) return
        viewModelScope.launch {
            val context = getApplication<Application>()
            try {
                val pdfFile = withContext(Dispatchers.IO) {
                    PdfExporter.generatePdf(
                        context = context,
                        title = outputTitle,
                        imagePaths = allPaths,
                        pageSize = settings.value.pdfPageSize,
                        compression = settings.value.pdfCompression,
                        includePageNumbers = settings.value.pdfIncludePageNumbers
                    )
                }
                PdfExporter.shareFile(
                    context = context,
                    file = pdfFile,
                    mimeType = "application/pdf",
                    chooserTitle = "Birleştirilmiş PDF Paylaş"
                )
            } catch (e: Exception) {
                Log.e(TAG, "Merge PDF failed", e)
                _toastMessage.tryEmit("PDF birleştirme başarısız.")
            }
        }
    }

    fun writePdfToUri(
        docWithPages: DocumentWithPages,
        targetUri: Uri,
        compressionOverride: PdfCompressionPreset? = null,
        includePageNumbersOverride: Boolean? = null
    ) {
        val paths = docWithPages.sortedPages.map { it.processedPath }
        if (paths.isEmpty()) return
        viewModelScope.launch {
            val context = getApplication<Application>()
            val compression = compressionOverride ?: settings.value.pdfCompression
            val includeNumbers = includePageNumbersOverride ?: settings.value.pdfIncludePageNumbers
            try {
                withContext(Dispatchers.IO) {
                    val readablePaths = paths.map { VaultSecurityManager.resolveReadablePath(context, it) }
                    val tempPdf = PdfExporter.generatePdf(
                        context = context,
                        title = docWithPages.document.title,
                        imagePaths = readablePaths,
                        pageSize = settings.value.pdfPageSize,
                        watermarkText = docWithPages.document.watermarkText,
                        compression = compression,
                        includePageNumbers = includeNumbers
                    )
                    context.contentResolver.openOutputStream(targetUri)?.use { out ->
                        tempPdf.inputStream().use { input -> input.copyTo(out) }
                    }
                    tempPdf.delete()
                }
                _toastMessage.tryEmit("PDF cihaza kaydedildi")
            } catch (e: Exception) {
                Log.e(TAG, "PDF save failed", e)
                _toastMessage.tryEmit("PDF kaydedilemedi.")
            }
        }
    }

    fun printDocumentPdf(
        docWithPages: DocumentWithPages,
        compressionOverride: PdfCompressionPreset? = null,
        includePageNumbersOverride: Boolean? = null
    ) {
        val paths = docWithPages.sortedPages.map { it.processedPath }
        if (paths.isEmpty()) return
        viewModelScope.launch {
            val context = getApplication<Application>()
            val compression = compressionOverride ?: settings.value.pdfCompression
            val includeNumbers = includePageNumbersOverride ?: settings.value.pdfIncludePageNumbers
            try {
                val pdfFile = withContext(Dispatchers.IO) {
                    val readablePaths = paths.map { VaultSecurityManager.resolveReadablePath(context, it) }
                    PdfExporter.generatePdf(
                        context = context,
                        title = docWithPages.document.title,
                        imagePaths = readablePaths,
                        pageSize = settings.value.pdfPageSize,
                        watermarkText = docWithPages.document.watermarkText,
                        compression = compression,
                        includePageNumbers = includeNumbers
                    )
                }
                PdfExporter.printPdf(context, pdfFile, docWithPages.document.title)
            } catch (e: Exception) {
                Log.e(TAG, "PDF print failed", e)
                _toastMessage.tryEmit("Yazdırma başlatılamadı.")
            }
        }
    }

    private suspend fun prepareSearchablePdfLayers(
        docWithPages: DocumentWithPages,
        readablePaths: List<String>
    ): List<SearchablePdfPageLayer> {
        val total = readablePaths.size
        if (total == 0) return emptyList()
        val fallbackSplits = PdfExporter.splitOcrTextForPages(docWithPages.document.extractedText, total)
        val layers = MutableList(total) { idx ->
            SearchablePdfPageLayer(plainText = fallbackSplits.getOrElse(idx) { "" })
        }
        val collectedPageTexts = mutableListOf<String>()
        _searchablePdfState.value = SearchablePdfUiState(
            isRunning = true,
            currentPage = 0,
            totalPages = total,
            statusText = "Aranabilir PDF için OCR hazırlanıyor…"
        )
        try {
            readablePaths.forEachIndexed { idx, path ->
                _searchablePdfState.value = SearchablePdfUiState(
                    isRunning = true,
                    currentPage = idx + 1,
                    totalPages = total,
                    statusText = "Sayfa ${idx + 1} / $total OCR katmanı çıkarılıyor…"
                )
                val bmp = withContext(Dispatchers.IO) {
                    DocumentImageProcessor.loadBitmapFromFile(path, 1536)
                }
                if (bmp != null) {
                    when (val outcome = aiAnalyzer.extractSearchablePageOcr(bmp)) {
                        is AiSearchableOcrOutcome.Success -> {
                            val pageOcr = outcome.pageOcr
                            if (pageOcr.blocks.isNotEmpty() || pageOcr.fullText.isNotBlank()) {
                                layers[idx] = SearchablePdfPageLayer(
                                    plainText = pageOcr.fullText,
                                    blocks = pageOcr.blocks
                                )
                                if (pageOcr.fullText.isNotBlank()) {
                                    collectedPageTexts.add("— Sayfa ${idx + 1} —\n${pageOcr.fullText}")
                                }
                            }
                        }
                        is AiSearchableOcrOutcome.Error -> {
                            Log.w(TAG, "Page ${idx + 1} searchable OCR fallback: ${outcome.message}")
                        }
                    }
                    bmp.recycle()
                }
            }
            if (docWithPages.document.extractedText.isBlank() && collectedPageTexts.isNotEmpty()) {
                withContext(Dispatchers.IO) {
                    repository.updateExtractedText(docWithPages.document.id, collectedPageTexts.joinToString("\n\n"))
                }
            }
        } finally {
            _searchablePdfState.value = SearchablePdfUiState()
        }
        return layers
    }

    fun exportAndSharePdfWithOptions(
        docWithPages: DocumentWithPages,
        options: PdfExportOptions
    ) {
        val paths = docWithPages.sortedPages.map { it.processedPath }
        if (paths.isEmpty()) return
        viewModelScope.launch {
            val context = getApplication<Application>()
            try {
                val readablePaths = withContext(Dispatchers.IO) {
                    paths.map { VaultSecurityManager.resolveReadablePath(context, it) }
                }
                val searchableLayers = if (options.includeSearchableTextLayer) {
                    prepareSearchablePdfLayers(docWithPages, readablePaths)
                } else {
                    emptyList()
                }
                val pdfFile = withContext(Dispatchers.IO) {
                    PdfExporter.generatePdf(
                        context = context,
                        title = docWithPages.document.title,
                        imagePaths = readablePaths,
                        options = options,
                        searchableLayers = searchableLayers
                    )
                }
                if (options.includeSearchableTextLayer) {
                    _toastMessage.tryEmit("Aranabilir PDF hazır (${DocumentImageProcessor.formatBytes(pdfFile.length())})")
                } else if (options.targetSizeEnabled) {
                    _toastMessage.tryEmit("PDF hazır (${DocumentImageProcessor.formatBytes(pdfFile.length())})")
                }
                PdfExporter.shareFile(
                    context = context,
                    file = pdfFile,
                    mimeType = "application/pdf",
                    chooserTitle = if (options.includeSearchableTextLayer) "Aranabilir PDF Paylaş" else "PDF Paylaş"
                )
            } catch (e: Exception) {
                Log.e(TAG, "PDF export failed", e)
                _searchablePdfState.value = SearchablePdfUiState()
                _toastMessage.tryEmit("PDF oluşturulamadı.")
            }
        }
    }

    fun exportSearchablePdf(docWithPages: DocumentWithPages) {
        val s = settings.value
        val options = PdfExportOptions(
            pageSize = s.pdfPageSize,
            compression = s.pdfCompression,
            customQualityPercent = s.pdfCompression.jpegQuality,
            includePageNumbers = s.pdfIncludePageNumbers,
            watermarkEnabled = docWithPages.document.watermarkText.isNotBlank(),
            watermarkText = docWithPages.document.watermarkText,
            includeSearchableTextLayer = true
        )
        exportAndSharePdfWithOptions(docWithPages, options)
    }

    fun writePdfToUriWithOptions(
        docWithPages: DocumentWithPages,
        targetUri: Uri,
        options: PdfExportOptions
    ) {
        val paths = docWithPages.sortedPages.map { it.processedPath }
        if (paths.isEmpty()) return
        viewModelScope.launch {
            val context = getApplication<Application>()
            try {
                val readablePaths = withContext(Dispatchers.IO) {
                    paths.map { VaultSecurityManager.resolveReadablePath(context, it) }
                }
                val searchableLayers = if (options.includeSearchableTextLayer) {
                    prepareSearchablePdfLayers(docWithPages, readablePaths)
                } else {
                    emptyList()
                }
                val savedBytes = withContext(Dispatchers.IO) {
                    val tempPdf = PdfExporter.generatePdf(
                        context = context,
                        title = docWithPages.document.title,
                        imagePaths = readablePaths,
                        options = options,
                        searchableLayers = searchableLayers
                    )
                    val len = tempPdf.length()
                    context.contentResolver.openOutputStream(targetUri)?.use { out ->
                        tempPdf.inputStream().use { input -> input.copyTo(out) }
                    }
                    tempPdf.delete()
                    len
                }
                _toastMessage.tryEmit("PDF cihaza kaydedildi (${DocumentImageProcessor.formatBytes(savedBytes)})")
            } catch (e: Exception) {
                Log.e(TAG, "PDF save failed", e)
                _searchablePdfState.value = SearchablePdfUiState()
                _toastMessage.tryEmit("PDF kaydedilemedi.")
            }
        }
    }

    fun printDocumentPdfWithOptions(
        docWithPages: DocumentWithPages,
        options: PdfExportOptions
    ) {
        val paths = docWithPages.sortedPages.map { it.processedPath }
        if (paths.isEmpty()) return
        viewModelScope.launch {
            val context = getApplication<Application>()
            try {
                val readablePaths = withContext(Dispatchers.IO) {
                    paths.map { VaultSecurityManager.resolveReadablePath(context, it) }
                }
                val searchableLayers = if (options.includeSearchableTextLayer) {
                    prepareSearchablePdfLayers(docWithPages, readablePaths)
                } else {
                    emptyList()
                }
                val pdfFile = withContext(Dispatchers.IO) {
                    PdfExporter.generatePdf(
                        context = context,
                        title = docWithPages.document.title,
                        imagePaths = readablePaths,
                        options = options,
                        searchableLayers = searchableLayers
                    )
                }
                PdfExporter.printPdf(context, pdfFile, docWithPages.document.title)
            } catch (e: Exception) {
                Log.e(TAG, "PDF print failed", e)
                _searchablePdfState.value = SearchablePdfUiState()
                _toastMessage.tryEmit("Yazdırma başlatılamadı.")
            }
        }
    }

    fun quickSharePdfPreset(
        docWithPages: DocumentWithPages,
        preset: QuickSharePreset,
        baseOptions: PdfExportOptions = PdfExportOptions(
            pageSize = settings.value.pdfPageSize,
            compression = settings.value.pdfCompression,
            customQualityPercent = settings.value.pdfCompression.jpegQuality,
            includePageNumbers = settings.value.pdfIncludePageNumbers,
            watermarkEnabled = docWithPages.document.watermarkText.isNotBlank(),
            watermarkText = docWithPages.document.watermarkText
        )
    ) {
        val applied = baseOptions.applyQuickPreset(
            preset = preset,
            hasOcrText = docWithPages.document.extractedText.isNotBlank()
        )
        _toastMessage.tryEmit("${preset.label} profili hazırlanıyor…")
        exportAndSharePdfWithOptions(docWithPages, applied)
    }

    fun sharePageImages(docWithPages: DocumentWithPages, singlePagePath: String? = null) {
        val paths = if (singlePagePath != null) listOf(singlePagePath) else docWithPages.sortedPages.map { it.processedPath }
        if (paths.isEmpty()) return
        PdfExporter.shareMultipleImages(
            context = getApplication(),
            imagePaths = paths,
            chooserTitle = "Görsel Paylaş"
        )
    }

    // OCR & Translate
    fun openOcrForImagePath(imagePath: String, title: String, documentId: Long?) {
        _ocrState.value = OcrStudioState(
            documentId = documentId,
            title = title,
            sourceImagePath = imagePath,
            isLoading = true
        )
        viewModelScope.launch {
            val context = getApplication<Application>()
            val bmp = withContext(Dispatchers.IO) {
                val readable = VaultSecurityManager.resolveReadablePath(context, imagePath)
                DocumentImageProcessor.loadBitmapFromFile(readable, 1600)
            }
            if (bmp == null) {
                _ocrState.update { it.copy(isLoading = false, error = "Görsel okunamadı.") }
                return@launch
            }
            when (val res = aiAnalyzer.extractOcrText(bmp)) {
                is AiOcrOutcome.Success -> {
                    _ocrState.update {
                        it.copy(
                            isLoading = false,
                            text = res.result.fullText,
                            detectedLanguage = res.result.language,
                            error = null
                        )
                    }
                    if (documentId != null) {
                        repository.updateExtractedText(documentId, res.result.fullText)
                    }
                }
                is AiOcrOutcome.Error -> {
                    _ocrState.update { it.copy(isLoading = false, error = res.message) }
                }
            }
            bmp.recycle()
        }
    }

    fun updateOcrText(text: String) {
        _ocrState.update { it.copy(text = text) }
    }

    fun translateCurrentOcr(target: TranslateLanguage) {
        val currentText = _ocrState.value.text
        if (currentText.isBlank()) return
        viewModelScope.launch {
            _ocrState.update { it.copy(isTranslating = true, error = null) }
            when (val res = aiAnalyzer.translateText(currentText, target)) {
                is AiTextOutcome.Success -> {
                    _ocrState.update {
                        it.copy(
                            isTranslating = false,
                            text = res.text,
                            detectedLanguage = target.label
                        )
                    }
                    _toastMessage.tryEmit("${target.label} diline çevrildi")
                }
                is AiTextOutcome.Error -> {
                    _ocrState.update { it.copy(isTranslating = false, error = res.message) }
                }
            }
        }
    }

    fun polishCurrentOcr() {
        val currentText = _ocrState.value.text
        if (currentText.isBlank()) return
        viewModelScope.launch {
            _ocrState.update { it.copy(isTranslating = true, error = null) }
            when (val res = aiAnalyzer.polishOcrText(currentText)) {
                is AiTextOutcome.Success -> {
                    _ocrState.update { it.copy(isTranslating = false, text = res.text) }
                    _toastMessage.tryEmit("Metin yapay zeka ile düzenlendi")
                }
                is AiTextOutcome.Error -> {
                    _ocrState.update { it.copy(isTranslating = false, error = res.message) }
                }
            }
        }
    }

    fun saveOcrTextToLinkedDocument() {
        val s = _ocrState.value
        val docId = s.documentId ?: return
        viewModelScope.launch {
            repository.updateExtractedText(docId, s.text)
            triggerAutoDriveBackupIfEnabled()
            _toastMessage.tryEmit("Metin belgeye kaydedildi")
        }
    }

    fun shareOcrAsTxt() {
        val s = _ocrState.value
        if (s.text.isBlank()) return
        viewModelScope.launch {
            val context = getApplication<Application>()
            val file = withContext(Dispatchers.IO) {
                DocumentToolsUtils.saveTextFile(context, s.title, s.text)
            }
            PdfExporter.shareFile(context, file, "text/plain", "Metin Dosyası Paylaş")
        }
    }

    fun exportOcrAsDocx() {
        val s = _ocrState.value
        if (s.text.isBlank()) return
        viewModelScope.launch {
            val context = getApplication<Application>()
            try {
                val docxFile = withContext(Dispatchers.IO) {
                    DocxExporter.exportDocumentToDocx(
                        context = context,
                        title = s.title.ifBlank { "OCR Metin" },
                        categoryLabel = if (s.detectedLanguage.isNotBlank()) "Dil: ${s.detectedLanguage}" else "OCR Metni",
                        tags = emptyList(),
                        extractedText = s.text,
                        imagePaths = emptyList(),
                        includeImages = false
                    )
                }
                PdfExporter.shareFile(
                    context = context,
                    file = docxFile,
                    mimeType = "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
                    chooserTitle = "Word (.docx) Paylaş"
                )
            } catch (e: Exception) {
                Log.e(TAG, "OCR DOCX export failed", e)
                _toastMessage.tryEmit("Word dosyası oluşturulamadı: ${e.localizedMessage ?: "hata"}")
            }
        }
    }

    fun exportDocumentAsDocx(docWithPages: DocumentWithPages) {
        val pages = docWithPages.sortedPages
        if (pages.isEmpty() && docWithPages.document.extractedText.isBlank()) return
        viewModelScope.launch {
            val context = getApplication<Application>()
            try {
                _toastMessage.tryEmit("Word (.docx) belgesi hazırlanıyor…")
                val docxFile = withContext(Dispatchers.IO) {
                    val cat = DocumentCategory.fromKey(docWithPages.document.categoryKey).label
                    DocxExporter.exportDocumentToDocx(
                        context = context,
                        title = docWithPages.document.title,
                        categoryLabel = cat,
                        tags = docWithPages.document.tagList,
                        extractedText = docWithPages.document.extractedText,
                        imagePaths = pages.map { it.processedPath },
                        includeImages = true,
                        createdAtMs = docWithPages.document.createdAt
                    )
                }
                PdfExporter.shareFile(
                    context = context,
                    file = docxFile,
                    mimeType = "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
                    chooserTitle = "Word (.docx) Belgesi Paylaş"
                )
            } catch (e: Exception) {
                Log.e(TAG, "Document DOCX export failed", e)
                _toastMessage.tryEmit("Word belgesi oluşturulamadı: ${e.localizedMessage ?: "hata"}")
            }
        }
    }

    // AI Summary
    fun analyzeDocumentSummary(pagePath: String) {
        viewModelScope.launch {
            _summaryState.value = AiSummaryUiState.Loading
            val context = getApplication<Application>()
            val bmp = withContext(Dispatchers.IO) {
                val readable = VaultSecurityManager.resolveReadablePath(context, pagePath)
                DocumentImageProcessor.loadBitmapFromFile(readable, 1280)
            }
            if (bmp == null) {
                _summaryState.value = AiSummaryUiState.Error("Belge görüntüsü okunamadı.")
                return@launch
            }
            when (val outcome = aiAnalyzer.summarizeDocument(bmp)) {
                is AiSummaryOutcome.Success -> _summaryState.value = AiSummaryUiState.Success(outcome.summary)
                is AiSummaryOutcome.Error -> _summaryState.value = AiSummaryUiState.Error(outcome.message)
            }
            bmp.recycle()
        }
    }

    fun clearSummaryState() {
        _summaryState.value = AiSummaryUiState.Idle
    }

    // Settings
    fun setAutoEdgeDetection(enabled: Boolean) = viewModelScope.launch { settingsPrefs.setAutoEdgeDetection(enabled) }
    fun setAutoCapture(enabled: Boolean) = viewModelScope.launch { settingsPrefs.setAutoCapture(enabled) }
    fun setAutoAiRefine(enabled: Boolean) = viewModelScope.launch { settingsPrefs.setAutoAiRefine(enabled) }
    fun setAutoEnhanceOnCrop(enabled: Boolean) = viewModelScope.launch { settingsPrefs.setAutoEnhanceOnCrop(enabled) }
    fun setDefaultFilter(filter: ScanFilter) = viewModelScope.launch { settingsPrefs.setDefaultFilter(filter) }
    fun setPdfPageSize(size: PdfPageSize) = viewModelScope.launch { settingsPrefs.setPdfPageSize(size) }
    fun setPdfCompression(preset: PdfCompressionPreset) = viewModelScope.launch { settingsPrefs.setPdfCompression(preset) }
    fun setPdfIncludePageNumbers(enabled: Boolean) = viewModelScope.launch { settingsPrefs.setPdfIncludePageNumbers(enabled) }
    fun setScanQuality(quality: ScanQuality) = viewModelScope.launch { settingsPrefs.setScanQuality(quality) }
    fun setThemeMode(mode: ThemeMode) = viewModelScope.launch { settingsPrefs.setThemeMode(mode) }
    fun toggleGridView() = viewModelScope.launch { settingsPrefs.setGridView(!settings.value.isGridView) }

    fun refreshStorageStats() {
        viewModelScope.launch(Dispatchers.IO) {
            val context = getApplication<Application>()
            val docs = allDocumentsRaw.value
            val locked = lockedDocuments.value
            val trashed = trashedDocuments.value
            val scansBytes = DocumentImageProcessor.calculateFolderSizeBytes(
                DocumentImageProcessor.getScansDir(context)
            ) + DocumentImageProcessor.calculateFolderSizeBytes(
                VaultSecurityManager.getVaultEncryptedDir(context)
            )
            val cacheBytes = DocumentImageProcessor.calculateFolderSizeBytes(
                DocumentImageProcessor.getExportDir(context)
            ) + DocumentImageProcessor.calculateFolderSizeBytes(
                DocumentImageProcessor.getTempDir(context)
            )
            _storageStats.value = StorageStats(
                documentCount = docs.size,
                pageCount = docs.sumOf { it.pages.size },
                folderCount = folders.value.size,
                signatureCount = signatures.value.size,
                lockedCount = locked.size,
                trashedCount = trashed.size,
                usedBytes = scansBytes,
                cacheBytes = cacheBytes
            )
        }
    }

    fun clearExportCache() {
        viewModelScope.launch(Dispatchers.IO) {
            val context = getApplication<Application>()
            DocumentImageProcessor.getExportDir(context).deleteRecursively()
            DocumentImageProcessor.getExportDir(context).mkdirs()
            refreshStorageStats()
            _toastMessage.tryEmit("PDF önbelleği temizlendi")
        }
    }

    // Security: PIN App Lock & Encrypted Vault
    fun setupPin(pin: String, enableAppLock: Boolean = true) {
        viewModelScope.launch(Dispatchers.IO) {
            val (hash, salt) = VaultSecurityManager.hashPin(pin)
            settingsPrefs.savePinCredentials(hash, salt)
            settingsPrefs.setAppLockEnabled(enableAppLock)
            _isAppUnlocked.value = true
            _isVaultUnlocked.value = true
            _toastMessage.tryEmit("PIN kilidi kaydedildi")
        }
    }

    fun setAppLockEnabled(enabled: Boolean) {
        viewModelScope.launch {
            settingsPrefs.setAppLockEnabled(enabled)
            if (enabled) _isAppUnlocked.value = true
        }
    }

    fun disablePinAndLock() {
        viewModelScope.launch(Dispatchers.IO) {
            settingsPrefs.clearPinCredentials()
            _isAppUnlocked.value = true
            _isVaultUnlocked.value = false
            VaultSecurityManager.wipeVaultTempDir(getApplication())
            _toastMessage.tryEmit("PIN kilidi kaldırıldı")
        }
    }

    fun verifyPinAndUnlockApp(pin: String): Boolean {
        val current = settings.value
        val now = System.currentTimeMillis()
        if (now < current.pinLockoutUntilMs) return false
        val ok = VaultSecurityManager.verifyPin(pin, current.pinHash, current.pinSalt)
        if (ok) {
            _isAppUnlocked.value = true
            viewModelScope.launch { settingsPrefs.resetPinFailures() }
        } else {
            val nextAttempts = current.failedPinAttempts + 1
            val lockoutUntil = if (nextAttempts >= VaultSecurityManager.MAX_PIN_ATTEMPTS) {
                now + VaultSecurityManager.LOCKOUT_DURATION_MS
            } else 0L
            viewModelScope.launch {
                settingsPrefs.recordPinFailure(
                    attempts = if (lockoutUntil > 0L) 0 else nextAttempts,
                    lockoutUntilMs = lockoutUntil
                )
            }
        }
        return ok
    }

    fun verifyPinAndUnlockVault(pin: String): Boolean {
        val current = settings.value
        val now = System.currentTimeMillis()
        if (now < current.pinLockoutUntilMs) return false
        val ok = VaultSecurityManager.verifyPin(pin, current.pinHash, current.pinSalt)
        if (ok) {
            _isVaultUnlocked.value = true
            viewModelScope.launch { settingsPrefs.resetPinFailures() }
        } else {
            val nextAttempts = current.failedPinAttempts + 1
            val lockoutUntil = if (nextAttempts >= VaultSecurityManager.MAX_PIN_ATTEMPTS) {
                now + VaultSecurityManager.LOCKOUT_DURATION_MS
            } else 0L
            viewModelScope.launch {
                settingsPrefs.recordPinFailure(
                    attempts = if (lockoutUntil > 0L) 0 else nextAttempts,
                    lockoutUntilMs = lockoutUntil
                )
            }
        }
        return ok
    }

    fun lockVaultAndClearTemp() {
        _isVaultUnlocked.value = false
        viewModelScope.launch(Dispatchers.IO) {
            VaultSecurityManager.wipeVaultTempDir(getApplication())
        }
    }

    fun lockAppOnBackground() {
        val s = settings.value
        if (s.appLockEnabled && s.hasPinSet) {
            _isAppUnlocked.value = false
        }
        lockVaultAndClearTemp()
    }

    fun moveDocumentToVault(docWithPages: DocumentWithPages, onComplete: () -> Unit = {}) {
        viewModelScope.launch {
            val context = getApplication<Application>()
            withContext(Dispatchers.IO) {
                docWithPages.sortedPages.forEach { page ->
                    val oldProc = page.processedPath
                    val oldOrig = page.originalPath
                    val encProc = VaultSecurityManager.encryptFileToVault(context, oldProc)
                    val newProcPath = encProc?.absolutePath ?: oldProc
                    val newOrigPath = if (oldOrig != oldProc) {
                        VaultSecurityManager.encryptFileToVault(context, oldOrig)?.absolutePath ?: newProcPath
                    } else {
                        newProcPath
                    }
                    repository.updatePagePaths(page, newOrigPath, newProcPath)
                    if (newProcPath != oldProc) DocumentImageProcessor.deleteFileQuietly(oldProc)
                    if (oldOrig != oldProc && newOrigPath != oldOrig) DocumentImageProcessor.deleteFileQuietly(oldOrig)
                }
                repository.setDocumentLocked(docWithPages.document.id, true)
            }
            refreshStorageStats()
            refreshHomeWidget()
            _toastMessage.tryEmit("Belge şifrelenerek Gizli Kasaya taşındı")
            onComplete()
        }
    }

    fun removeDocumentFromVault(docWithPages: DocumentWithPages) {
        viewModelScope.launch {
            val context = getApplication<Application>()
            withContext(Dispatchers.IO) {
                val scansDir = DocumentImageProcessor.getScansDir(context)
                docWithPages.sortedPages.forEach { page ->
                    val oldProc = page.processedPath
                    val oldOrig = page.originalPath
                    val newProcFile = if (VaultSecurityManager.isVaultEncryptedPath(context, oldProc)) {
                        val dest = File(scansDir, "page_${UUID.randomUUID()}.jpg")
                        VaultSecurityManager.decryptVaultFile(oldProc, dest)
                    } else null
                    val newProcPath = newProcFile?.absolutePath ?: oldProc
                    val newOrigPath = if (oldOrig != oldProc && VaultSecurityManager.isVaultEncryptedPath(context, oldOrig)) {
                        val dest = File(scansDir, "orig_${UUID.randomUUID()}.jpg")
                        VaultSecurityManager.decryptVaultFile(oldOrig, dest)?.absolutePath ?: newProcPath
                    } else {
                        newProcPath
                    }
                    repository.updatePagePaths(page, newOrigPath, newProcPath)
                    if (newProcPath != oldProc) DocumentImageProcessor.deleteFileQuietly(oldProc)
                    if (oldOrig != oldProc && newOrigPath != oldOrig) DocumentImageProcessor.deleteFileQuietly(oldOrig)
                }
                repository.setDocumentLocked(docWithPages.document.id, false)
            }
            refreshStorageStats()
            refreshHomeWidget()
            _toastMessage.tryEmit("Belge Gizli Kasadan çıkarıldı")
        }
    }

    // Batch Multi-Page OCR
    fun openBatchOcrForDocument(docWithPages: DocumentWithPages) {
        val sortedPages = docWithPages.sortedPages
        if (sortedPages.isEmpty()) return
        batchOcrJob?.cancel()
        _ocrState.value = OcrStudioState(
            documentId = docWithPages.document.id,
            title = docWithPages.document.title,
            sourceImagePath = sortedPages.first().processedPath,
            isLoading = true,
            batchCurrentPage = 1,
            batchTotalPages = sortedPages.size
        )
        batchOcrJob = viewModelScope.launch {
            val context = getApplication<Application>()
            val combined = StringBuilder()
            var detectedLang = ""
            var successCount = 0

            sortedPages.forEachIndexed { idx, page ->
                _ocrState.update {
                    it.copy(
                        isLoading = true,
                        batchCurrentPage = idx + 1,
                        batchTotalPages = sortedPages.size,
                        error = null
                    )
                }
                val bmp = withContext(Dispatchers.IO) {
                    val readable = VaultSecurityManager.resolveReadablePath(context, page.processedPath)
                    DocumentImageProcessor.loadBitmapFromFile(readable, 1600)
                }
                if (bmp != null) {
                    when (val res = aiAnalyzer.extractOcrText(bmp)) {
                        is AiOcrOutcome.Success -> {
                            successCount++
                            if (detectedLang.isBlank()) detectedLang = res.result.language
                            if (combined.isNotEmpty()) combined.append("\n\n")
                            if (sortedPages.size > 1) {
                                combined.append("— Sayfa ${idx + 1} —\n")
                            }
                            combined.append(res.result.fullText.trim())
                            _ocrState.update {
                                it.copy(
                                    text = combined.toString(),
                                    detectedLanguage = detectedLang
                                )
                            }
                        }
                        is AiOcrOutcome.Error -> {
                            Log.w(TAG, "Batch OCR page ${idx + 1} failed: ${res.message}")
                        }
                    }
                    bmp.recycle()
                }
            }

            val finalText = combined.toString()
            if (successCount > 0 && finalText.isNotBlank()) {
                repository.updateExtractedText(docWithPages.document.id, finalText)
                _ocrState.update {
                    it.copy(
                        isLoading = false,
                        text = finalText,
                        detectedLanguage = detectedLang,
                        batchCurrentPage = sortedPages.size,
                        batchTotalPages = sortedPages.size
                    )
                }
                _toastMessage.tryEmit("$successCount / ${sortedPages.size} sayfa okundu ve kaydedildi")
            } else {
                _ocrState.update {
                    it.copy(
                        isLoading = false,
                        error = "Sayfalardan metin okunamadı. Bağlantınızı kontrol edip tekrar deneyin."
                    )
                }
            }
        }
    }

    // Long Vertical Image Stitch Export
    fun exportLongImage(docWithPages: DocumentWithPages) {
        val paths = docWithPages.sortedPages.map { it.processedPath }
        if (paths.isEmpty()) return
        viewModelScope.launch {
            val context = getApplication<Application>()
            _toastMessage.tryEmit("Uzun görsel hazırlanıyor…")
            try {
                val outFile = withContext(Dispatchers.IO) {
                    val readablePaths = paths.map { VaultSecurityManager.resolveReadablePath(context, it) }
                    DocumentToolsUtils.stitchLongImage(
                        context = context,
                        title = docWithPages.document.title,
                        imagePaths = readablePaths,
                        watermarkText = docWithPages.document.watermarkText
                    )
                }
                if (outFile == null) {
                    _toastMessage.tryEmit("Uzun görsel oluşturulamadı.")
                    return@launch
                }
                PdfExporter.shareFile(
                    context = context,
                    file = outFile,
                    mimeType = "image/jpeg",
                    chooserTitle = "Uzun Görsel Paylaş"
                )
            } catch (e: Exception) {
                Log.e(TAG, "Long image stitch failed", e)
                _toastMessage.tryEmit("Uzun görsel oluşturulamadı.")
            }
        }
    }

    // Google Drive / ZIP Backup & Restore
    private var cachedDriveToken: String? = null

    fun setIncludeVaultInBackup(include: Boolean) = viewModelScope.launch {
        settingsPrefs.setIncludeVaultInBackup(include)
    }

    fun setAutoDriveBackupOnSave(enabled: Boolean) = viewModelScope.launch {
        settingsPrefs.setAutoDriveBackupOnSave(enabled)
        if (enabled && !settings.value.isDriveConnected) {
            _toastMessage.tryEmit("Otomatik yedekleme için önce Google Drive hesabınızı bağlayın")
        } else if (enabled) {
            _toastMessage.tryEmit("Belge kaydedilince otomatik Google Drive yedeği alınacak")
        }
    }

    private fun triggerAutoDriveBackupIfEnabled() {
        val currentSettings = settings.value
        if (!currentSettings.autoDriveBackupOnSave || !currentSettings.isDriveConnected) return
        autoBackupJob?.cancel()
        autoBackupJob = viewModelScope.launch {
            delay(1000L)
            val context = getApplication<Application>()
            val token = cachedDriveToken ?: when (val auth = GoogleDriveBackupClient.requestAuthorization(context)) {
                is DriveAuthOutcome.Authorized -> {
                    cachedDriveToken = auth.accessToken
                    auth.accessToken
                }
                is DriveAuthOutcome.NeedsConsent, is DriveAuthOutcome.Error -> null
            } ?: return@launch

            try {
                val built = withContext(Dispatchers.IO) {
                    val docs = repository.getAllActiveDocumentsOnce()
                    val allFolders = repository.getAllFoldersOnce()
                    BackupArchiveManager.createBackupZip(
                        context = context,
                        documents = docs,
                        folders = allFolders,
                        includeVault = settings.value.includeVaultInBackup
                    )
                }
                val uploaded = try {
                    GoogleDriveBackupClient.uploadBackupZip(token, built.zipFile)
                } finally {
                    built.zipFile.delete()
                }
                settingsPrefs.recordBackupComplete(System.currentTimeMillis(), uploaded.sizeBytes)
                val updatedList = runCatching { GoogleDriveBackupClient.listBackupFiles(token) }
                    .getOrDefault(_backupState.value.driveFiles)
                _backupState.update {
                    it.copy(
                        driveFiles = updatedList,
                        lastResultText = "Otomatik Drive yedeği güncel (${built.documentCount} belge)"
                    )
                }
                _toastMessage.tryEmit("Otomatik Google Drive yedeği güncellendi")
            } catch (e: Exception) {
                Log.w(TAG, "Auto Google Drive backup failed", e)
                if (e.localizedMessage?.contains("401") == true) {
                    cachedDriveToken = null
                }
            }
        }
    }

    fun consumeDriveConsentIntent() {
        _backupState.update { it.copy(pendingConsentIntent = null) }
    }

    fun disconnectGoogleDrive() {
        cachedDriveToken = null
        viewModelScope.launch {
            settingsPrefs.clearDriveAccount()
            _backupState.update {
                it.copy(
                    driveFiles = emptyList(),
                    lastResultText = "",
                    errorMessage = null
                )
            }
            _toastMessage.tryEmit("Google Drive bağlantısı kesildi")
        }
    }

    fun connectAndRefreshGoogleDrive() {
        executeWithDriveToken(PendingDriveAction.CONNECT_AND_LIST, statusLabel = "Google Drive hesabına bağlanılıyor…")
    }

    fun backupToGoogleDriveOneTap() {
        executeWithDriveToken(PendingDriveAction.UPLOAD_BACKUP, statusLabel = "Google Drive'a yedekleniyor…")
    }

    fun refreshDriveBackupsList() {
        executeWithDriveToken(PendingDriveAction.LIST_BACKUPS, statusLabel = "Drive yedekleri listeleniyor…")
    }

    fun restoreFromGoogleDrive(fileId: String) {
        executeWithDriveToken(
            action = PendingDriveAction.RESTORE_BACKUP,
            fileId = fileId,
            statusLabel = "Drive'dan yedek indiriliyor ve geri yükleniyor…"
        )
    }

    fun deleteDriveBackup(fileId: String) {
        executeWithDriveToken(
            action = PendingDriveAction.DELETE_BACKUP,
            fileId = fileId,
            statusLabel = "Drive yedeği siliniyor…"
        )
    }

    fun handleDriveConsentResult(data: Intent?) {
        val context = getApplication<Application>()
        val pendingAction = _backupState.value.pendingDriveAction ?: PendingDriveAction.CONNECT_AND_LIST
        val pendingFileId = _backupState.value.pendingDriveFileId
        when (val outcome = GoogleDriveBackupClient.parseAuthorizationResultFromIntent(context, data)) {
            is DriveAuthOutcome.Authorized -> {
                cachedDriveToken = outcome.accessToken
                runAuthorizedDriveAction(outcome.accessToken, pendingAction, pendingFileId)
            }
            is DriveAuthOutcome.NeedsConsent -> {
                _backupState.update {
                    it.copy(
                        isBusy = false,
                        pendingConsentIntent = outcome.pendingIntent,
                        pendingDriveAction = pendingAction,
                        pendingDriveFileId = pendingFileId
                    )
                }
            }
            is DriveAuthOutcome.Error -> {
                _backupState.update {
                    it.copy(
                        isBusy = false,
                        errorMessage = outcome.message,
                        pendingConsentIntent = null,
                        pendingDriveAction = null,
                        pendingDriveFileId = null
                    )
                }
            }
        }
    }

    private fun executeWithDriveToken(
        action: PendingDriveAction,
        fileId: String? = null,
        statusLabel: String
    ) {
        viewModelScope.launch {
            val context = getApplication<Application>()
            _backupState.update {
                it.copy(
                    isBusy = true,
                    statusText = statusLabel,
                    errorMessage = null
                )
            }
            val token = cachedDriveToken
            if (!token.isNullOrBlank()) {
                runAuthorizedDriveAction(token, action, fileId)
                return@launch
            }
            when (val auth = GoogleDriveBackupClient.requestAuthorization(context)) {
                is DriveAuthOutcome.Authorized -> {
                    cachedDriveToken = auth.accessToken
                    runAuthorizedDriveAction(auth.accessToken, action, fileId)
                }
                is DriveAuthOutcome.NeedsConsent -> {
                    _backupState.update {
                        it.copy(
                            isBusy = false,
                            pendingConsentIntent = auth.pendingIntent,
                            pendingDriveAction = action,
                            pendingDriveFileId = fileId
                        )
                    }
                }
                is DriveAuthOutcome.Error -> {
                    _backupState.update {
                        it.copy(
                            isBusy = false,
                            errorMessage = auth.message,
                            pendingDriveAction = null,
                            pendingDriveFileId = null
                        )
                    }
                }
            }
        }
    }

    private fun runAuthorizedDriveAction(
        accessToken: String,
        action: PendingDriveAction,
        fileId: String?
    ) {
        viewModelScope.launch {
            val context = getApplication<Application>()
            _backupState.update { it.copy(isBusy = true, errorMessage = null) }
            try {
                // Ensure account info is fetched at least once
                if (!settings.value.isDriveConnected || action == PendingDriveAction.CONNECT_AND_LIST) {
                    val info = GoogleDriveBackupClient.fetchAccountInfo(accessToken)
                    if (info != null && info.emailAddress.isNotBlank()) {
                        settingsPrefs.setDriveAccount(info.emailAddress, info.displayName)
                    } else if (!settings.value.isDriveConnected) {
                        settingsPrefs.setDriveAccount("Google Drive Bağlı", "Google Hesabı")
                    }
                }

                when (action) {
                    PendingDriveAction.CONNECT_AND_LIST, PendingDriveAction.LIST_BACKUPS -> {
                        val files = GoogleDriveBackupClient.listBackupFiles(accessToken)
                        _backupState.update {
                            it.copy(
                                isBusy = false,
                                driveFiles = files,
                                lastResultText = if (files.isEmpty()) {
                                    "Google Drive bağlandı. Henüz bulut yedeği yok."
                                } else {
                                    "Google Drive'da ${files.size} yedek bulundu"
                                },
                                pendingDriveAction = null,
                                pendingDriveFileId = null
                            )
                        }
                    }

                    PendingDriveAction.UPLOAD_BACKUP -> {
                        _backupState.update { it.copy(statusText = "Yedek arşivi oluşturuluyor…") }
                        val built = withContext(Dispatchers.IO) {
                            val docs = repository.getAllActiveDocumentsOnce()
                            val allFolders = repository.getAllFoldersOnce()
                            BackupArchiveManager.createBackupZip(
                                context = context,
                                documents = docs,
                                folders = allFolders,
                                includeVault = settings.value.includeVaultInBackup
                            )
                        }
                        _backupState.update { it.copy(statusText = "Google Drive'a yükleniyor…") }
                        val uploaded = try {
                            GoogleDriveBackupClient.uploadBackupZip(accessToken, built.zipFile)
                        } finally {
                            built.zipFile.delete()
                        }
                        settingsPrefs.recordBackupComplete(System.currentTimeMillis(), uploaded.sizeBytes)
                        val updatedList = runCatching { GoogleDriveBackupClient.listBackupFiles(accessToken) }
                            .getOrDefault(_backupState.value.driveFiles)
                        val msg = "${built.documentCount} belge (${built.pageCount} sayfa) Google Drive'a yedeklendi"
                        _backupState.update {
                            it.copy(
                                isBusy = false,
                                driveFiles = updatedList,
                                lastResultText = msg,
                                pendingDriveAction = null,
                                pendingDriveFileId = null
                            )
                        }
                        _toastMessage.tryEmit(msg)
                    }

                    PendingDriveAction.RESTORE_BACKUP -> {
                        val targetId = fileId ?: throw IllegalArgumentException("Yedek seçilmedi.")
                        val tempZip = File(context.cacheDir, "drive_restore_${UUID.randomUUID()}.zip")
                        val res = try {
                            GoogleDriveBackupClient.downloadBackupFile(accessToken, targetId, tempZip)
                            withContext(Dispatchers.IO) {
                                BackupArchiveManager.restoreBackupFromUri(context, Uri.fromFile(tempZip), repository)
                            }
                        } finally {
                            tempZip.delete()
                        }
                        refreshStorageStats()
                        refreshHomeWidget()
                        val msg = "${res.restoredDocuments} belge, ${res.restoredPages} sayfa Drive'dan geri yüklendi"
                        _backupState.update {
                            it.copy(
                                isBusy = false,
                                lastResultText = msg,
                                pendingDriveAction = null,
                                pendingDriveFileId = null
                            )
                        }
                        _toastMessage.tryEmit(msg)
                    }

                    PendingDriveAction.DELETE_BACKUP -> {
                        val targetId = fileId ?: throw IllegalArgumentException("Yedek seçilmedi.")
                        val deleted = GoogleDriveBackupClient.deleteBackupFile(accessToken, targetId)
                        val updatedList = if (deleted) {
                            _backupState.value.driveFiles.filterNot { it.id == targetId }
                        } else {
                            _backupState.value.driveFiles
                        }
                        _backupState.update {
                            it.copy(
                                isBusy = false,
                                driveFiles = updatedList,
                                lastResultText = if (deleted) "Bulut yedeği silindi" else it.lastResultText,
                                pendingDriveAction = null,
                                pendingDriveFileId = null
                            )
                        }
                        if (deleted) _toastMessage.tryEmit("Google Drive yedeği silindi")
                    }
                }
            } catch (e: Exception) {
                Log.w(TAG, "Drive action failed", e)
                val msg = e.localizedMessage ?: "Google Drive işlemi başarısız oldu."
                if (msg.contains("401") || msg.contains("süresi doldu", ignoreCase = true)) {
                    cachedDriveToken = null
                }
                _backupState.update {
                    it.copy(
                        isBusy = false,
                        errorMessage = msg,
                        pendingDriveAction = null,
                        pendingDriveFileId = null
                    )
                }
            }
        }
    }

    fun backupToUri(targetUri: Uri) {
        viewModelScope.launch {
            val context = getApplication<Application>()
            _backupState.update { it.copy(isBusy = true, statusText = "Yedek arşivi hazırlanıyor…", errorMessage = null) }
            try {
                val result = withContext(Dispatchers.IO) {
                    val docs = repository.getAllActiveDocumentsOnce()
                    val allFolders = repository.getAllFoldersOnce()
                    val built = BackupArchiveManager.createBackupZip(
                        context = context,
                        documents = docs,
                        folders = allFolders,
                        includeVault = settings.value.includeVaultInBackup
                    )
                    val ok = BackupArchiveManager.writeZipToUri(context, built.zipFile, targetUri)
                    val size = built.zipFile.length()
                    built.zipFile.delete()
                    if (!ok) throw IllegalStateException("Dosya yazılamadı.")
                    built to size
                }
                settingsPrefs.recordBackupComplete(System.currentTimeMillis(), result.second)
                val msg = "${result.first.documentCount} belge (${result.first.pageCount} sayfa) yedeklendi"
                _backupState.update { it.copy(isBusy = false, lastResultText = msg) }
                _toastMessage.tryEmit(msg)
            } catch (e: Exception) {
                Log.e(TAG, "Backup failed", e)
                _backupState.update { it.copy(isBusy = false, errorMessage = e.localizedMessage) }
                _toastMessage.tryEmit("Yedekleme başarısız: ${e.localizedMessage ?: "hata"}")
            }
        }
    }

    fun shareBackupZip() {
        viewModelScope.launch {
            val context = getApplication<Application>()
            _backupState.update { it.copy(isBusy = true, statusText = "Paylaşılabilir yedek oluşturuluyor…", errorMessage = null) }
            try {
                val built = withContext(Dispatchers.IO) {
                    val docs = repository.getAllActiveDocumentsOnce()
                    val allFolders = repository.getAllFoldersOnce()
                    BackupArchiveManager.createBackupZip(
                        context = context,
                        documents = docs,
                        folders = allFolders,
                        includeVault = settings.value.includeVaultInBackup
                    )
                }
                settingsPrefs.recordBackupComplete(System.currentTimeMillis(), built.zipFile.length())
                _backupState.update {
                    it.copy(
                        isBusy = false,
                        lastResultText = "${built.documentCount} belge paylaşıma hazır"
                    )
                }
                PdfExporter.shareFile(
                    context = context,
                    file = built.zipFile,
                    mimeType = "application/zip",
                    chooserTitle = "Google Drive / Yedek Paylaş"
                )
            } catch (e: Exception) {
                Log.e(TAG, "Share backup failed", e)
                _backupState.update { it.copy(isBusy = false) }
                _toastMessage.tryEmit("Yedek dosyası oluşturulamadı.")
            }
        }
    }

    fun restoreFromUri(sourceUri: Uri) {
        viewModelScope.launch {
            val context = getApplication<Application>()
            _backupState.update { it.copy(isBusy = true, statusText = "Yedek doğrulanıyor ve geri yükleniyor…", errorMessage = null) }
            try {
                val res = withContext(Dispatchers.IO) {
                    BackupArchiveManager.restoreBackupFromUri(context, sourceUri, repository)
                }
                refreshStorageStats()
                refreshHomeWidget()
                val msg = "${res.restoredDocuments} belge, ${res.restoredPages} sayfa geri yüklendi"
                _backupState.update { it.copy(isBusy = false, lastResultText = msg) }
                _toastMessage.tryEmit(msg)
            } catch (e: Exception) {
                Log.e(TAG, "Restore failed", e)
                _backupState.update { it.copy(isBusy = false, errorMessage = e.localizedMessage) }
                _toastMessage.tryEmit("Geri yükleme başarısız: ${e.localizedMessage ?: "geçersiz dosya"}")
            }
        }
    }

    fun setBiometricUnlockEnabled(enabled: Boolean) = viewModelScope.launch {
        settingsPrefs.setBiometricUnlockEnabled(enabled)
    }

    fun unlockAppByBiometric() {
        _isAppUnlocked.value = true
        viewModelScope.launch { settingsPrefs.resetPinFailures() }
    }

    fun unlockVaultByBiometric() {
        _isVaultUnlocked.value = true
        viewModelScope.launch { settingsPrefs.resetPinFailures() }
    }

    fun setNamingTemplate(template: NamingTemplate) = viewModelScope.launch {
        settingsPrefs.setNamingTemplate(template)
    }

    fun setNamingPrefix(prefix: String) = viewModelScope.launch {
        settingsPrefs.setNamingPrefix(prefix)
    }

    fun setNamingCustomPattern(pattern: String) = viewModelScope.launch {
        settingsPrefs.setNamingCustomPattern(pattern)
    }

    fun setAutoRenameOnVendor(enabled: Boolean) = viewModelScope.launch {
        settingsPrefs.setAutoRenameOnVendor(enabled)
    }

    fun applyNamingTemplateToDocument(docWithPages: DocumentWithPages) {
        viewModelScope.launch {
            val s = settings.value
            val cat = DocumentCategory.fromKey(docWithPages.document.categoryKey)
            val newTitle = s.namingTemplate.formatTitle(
                category = cat,
                customPrefix = s.namingPrefix,
                nowMillis = docWithPages.document.createdAt,
                vendor = docWithPages.document.receiptMerchant,
                title = docWithPages.document.title,
                customPattern = s.namingCustomPattern
            )
            repository.renameDocument(docWithPages.document.id, newTitle)
            _toastMessage.tryEmit("Belge adı güncellendi: $newTitle")
        }
    }

    fun importPdfFromUri(uri: Uri, onImported: (documentId: Long) -> Unit) {
        viewModelScope.launch {
            val context = getApplication<Application>()
            _pdfImportState.value = PdfImportUiState(isImporting = true, currentPage = 0, totalPages = 0)
            try {
                val result = withContext(Dispatchers.IO) {
                    PdfImporter.importPdfPages(
                        context = context,
                        uri = uri,
                        jpegQuality = settings.value.scanQuality.jpegQuality,
                        onProgress = { curr, total ->
                            _pdfImportState.value = PdfImportUiState(
                                isImporting = true,
                                currentPage = curr,
                                totalPages = total
                            )
                        }
                    )
                }
                val docTitle = result.suggestedTitle.ifBlank { generateDefaultTitle(DocumentCategory.OTHER) }
                val inputs = result.pagePaths.map { path ->
                    SavedPageInput(
                        originalPath = path,
                        processedPath = path,
                        quad = DocumentQuad.fullFrame(),
                        rotationDegrees = 0,
                        filter = ScanFilter.ORIGINAL,
                        brightness = 0f,
                        contrast = 1f,
                        aiDetected = false
                    )
                }
                val newDocId = withContext(Dispatchers.IO) {
                    repository.createDocumentWithPages(
                        title = docTitle,
                        category = DocumentCategory.OTHER,
                        pages = inputs,
                        folderId = _selectedFolderId.value
                    )
                }
                _pdfImportState.value = PdfImportUiState()
                refreshStorageStats()
                refreshHomeWidget()
                triggerAutoDriveBackupIfEnabled()
                val note = if (result.truncated) {
                    "İlk ${result.pagePaths.size} sayfa içe aktarıldı (toplam ${result.totalSourcePages})"
                } else {
                    "${result.pagePaths.size} sayfalık PDF içe aktarıldı"
                }
                _toastMessage.tryEmit(note)
                onImported(newDocId)
            } catch (e: Exception) {
                Log.e(TAG, "PDF import failed", e)
                _pdfImportState.value = PdfImportUiState()
                _toastMessage.tryEmit("PDF içe aktarılamadı: ${e.localizedMessage ?: "hata"}")
            }
        }
    }

    fun appendPdfPagesToDocument(documentId: Long, uri: Uri) {
        viewModelScope.launch {
            val context = getApplication<Application>()
            _pdfImportState.value = PdfImportUiState(isImporting = true)
            try {
                val result = withContext(Dispatchers.IO) {
                    PdfImporter.importPdfPages(
                        context = context,
                        uri = uri,
                        jpegQuality = settings.value.scanQuality.jpegQuality,
                        onProgress = { curr, total ->
                            _pdfImportState.value = PdfImportUiState(
                                isImporting = true,
                                currentPage = curr,
                                totalPages = total
                            )
                        }
                    )
                }
                val inputs = result.pagePaths.map { path ->
                    SavedPageInput(
                        originalPath = path,
                        processedPath = path,
                        quad = DocumentQuad.fullFrame(),
                        rotationDegrees = 0,
                        filter = ScanFilter.ORIGINAL,
                        brightness = 0f,
                        contrast = 1f,
                        aiDetected = false
                    )
                }
                withContext(Dispatchers.IO) {
                    repository.appendPagesToDocument(documentId, inputs)
                }
                _pdfImportState.value = PdfImportUiState()
                refreshStorageStats()
                _toastMessage.tryEmit("${result.pagePaths.size} PDF sayfası belgeye eklendi")
            } catch (e: Exception) {
                Log.e(TAG, "Append PDF failed", e)
                _pdfImportState.value = PdfImportUiState()
                _toastMessage.tryEmit("PDF sayfaları eklenemedi.")
            }
        }
    }

    fun createIdCardA4Document(
        frontUri: Uri,
        backUri: Uri,
        title: String,
        includeBorder: Boolean,
        includeLabels: Boolean,
        watermarkText: String,
        onSaved: (Long) -> Unit
    ) {
        viewModelScope.launch {
            val context = getApplication<Application>()
            try {
                val savedFile = withContext(Dispatchers.IO) {
                    val fBmp = DocumentImageProcessor.loadBitmapFromUri(context, frontUri, 1500)
                        ?: throw IllegalStateException("Ön yüz görseli okunamadı.")
                    val bBmp = DocumentImageProcessor.loadBitmapFromUri(context, backUri, 1500)
                        ?: run {
                            fBmp.recycle()
                            throw IllegalStateException("Arka yüz görseli okunamadı.")
                        }
                    val sheet = DocumentToolsUtils.stitchIdCardPages(
                        front = fBmp,
                        back = bBmp,
                        includeBorder = includeBorder,
                        includeLabels = includeLabels,
                        watermarkText = watermarkText
                    )
                    fBmp.recycle()
                    bBmp.recycle()
                    val file = DocumentImageProcessor.saveBitmapAsJpeg(
                        bitmap = sheet,
                        directory = DocumentImageProcessor.getScansDir(context),
                        prefix = "id_a4",
                        quality = settings.value.scanQuality.jpegQuality
                    )
                    sheet.recycle()
                    file
                }
                val input = SavedPageInput(
                    originalPath = savedFile.absolutePath,
                    processedPath = savedFile.absolutePath,
                    quad = DocumentQuad.fullFrame(),
                    rotationDegrees = 0,
                    filter = ScanFilter.ORIGINAL,
                    brightness = 0f,
                    contrast = 1f,
                    aiDetected = false
                )
                val newDocId = withContext(Dispatchers.IO) {
                    val targetFolderId = resolveAutoFolderId(
                        category = DocumentCategory.ID,
                        fallbackFolderId = _selectedFolderId.value
                    )
                    repository.createDocumentWithPages(
                        title = title.ifBlank { generateDefaultTitle(DocumentCategory.ID) },
                        category = DocumentCategory.ID,
                        pages = listOf(input),
                        folderId = targetFolderId
                    )
                }
                refreshStorageStats()
                refreshHomeWidget()
                triggerAutoDriveBackupIfEnabled()
                _toastMessage.tryEmit("A4 kimlik sayfası kaydedildi")
                onSaved(newDocId)
            } catch (e: Exception) {
                Log.e(TAG, "ID A4 creation failed", e)
                _toastMessage.tryEmit("A4 kimlik oluşturulamadı.")
            }
        }
    }

    fun shareIdCardA4Pdf(
        frontUri: Uri,
        backUri: Uri,
        title: String,
        includeBorder: Boolean,
        includeLabels: Boolean,
        watermarkText: String
    ) {
        viewModelScope.launch {
            val context = getApplication<Application>()
            try {
                val pdfFile = withContext(Dispatchers.IO) {
                    val fBmp = DocumentImageProcessor.loadBitmapFromUri(context, frontUri, 1500)
                        ?: throw IllegalStateException("Ön yüz görseli okunamadı.")
                    val bBmp = DocumentImageProcessor.loadBitmapFromUri(context, backUri, 1500)
                        ?: run {
                            fBmp.recycle()
                            throw IllegalStateException("Arka yüz görseli okunamadı.")
                        }
                    val sheet = DocumentToolsUtils.stitchIdCardPages(
                        front = fBmp,
                        back = bBmp,
                        includeBorder = includeBorder,
                        includeLabels = includeLabels,
                        watermarkText = watermarkText
                    )
                    fBmp.recycle()
                    bBmp.recycle()
                    val tempImg = DocumentImageProcessor.saveBitmapAsJpeg(
                        bitmap = sheet,
                        directory = DocumentImageProcessor.getTempDir(context),
                        prefix = "id_a4_pdf",
                        quality = 90
                    )
                    sheet.recycle()
                    val pdf = PdfExporter.generatePdf(
                        context = context,
                        title = title.ifBlank { "Kimlik_A4" },
                        imagePaths = listOf(tempImg.absolutePath),
                        pageSize = PdfPageSize.A4,
                        compression = PdfCompressionPreset.HIGH,
                        includePageNumbers = false
                    )
                    runCatching { tempImg.delete() }
                    pdf
                }
                PdfExporter.shareFile(context, pdfFile, "application/pdf", "Kimlik A4 PDF Paylaş")
            } catch (e: Exception) {
                Log.e(TAG, "ID A4 PDF share failed", e)
                _toastMessage.tryEmit("PDF oluşturulamadı.")
            }
        }
    }

    fun combineDocumentFirstTwoPagesToIdA4(docWithPages: DocumentWithPages, onSaved: (Long) -> Unit) {
        val sorted = docWithPages.sortedPages
        if (sorted.size < 2) {
            _toastMessage.tryEmit("En az 2 sayfa gereklidir.")
            return
        }
        viewModelScope.launch {
            val context = getApplication<Application>()
            try {
                val savedFile = withContext(Dispatchers.IO) {
                    val p1 = VaultSecurityManager.resolveReadablePath(context, sorted[0].processedPath)
                    val p2 = VaultSecurityManager.resolveReadablePath(context, sorted[1].processedPath)
                    val fBmp = DocumentImageProcessor.loadBitmapFromFile(p1, 1500)
                        ?: throw IllegalStateException("İlk sayfa okunamadı.")
                    val bBmp = DocumentImageProcessor.loadBitmapFromFile(p2, 1500)
                        ?: run {
                            fBmp.recycle()
                            throw IllegalStateException("İkinci sayfa okunamadı.")
                        }
                    val sheet = DocumentToolsUtils.stitchIdCardPages(
                        front = fBmp,
                        back = bBmp,
                        includeBorder = true,
                        includeLabels = true,
                        watermarkText = docWithPages.document.watermarkText
                    )
                    fBmp.recycle()
                    bBmp.recycle()
                    val file = DocumentImageProcessor.saveBitmapAsJpeg(
                        bitmap = sheet,
                        directory = DocumentImageProcessor.getScansDir(context),
                        prefix = "id_a4",
                        quality = settings.value.scanQuality.jpegQuality
                    )
                    sheet.recycle()
                    file
                }
                val newDocId = withContext(Dispatchers.IO) {
                    repository.createDocumentWithPages(
                        title = "${docWithPages.document.title} (A4)",
                        category = DocumentCategory.ID,
                        pages = listOf(
                            SavedPageInput(
                                originalPath = savedFile.absolutePath,
                                processedPath = savedFile.absolutePath,
                                quad = DocumentQuad.fullFrame(),
                                rotationDegrees = 0,
                                filter = ScanFilter.ORIGINAL,
                                brightness = 0f,
                                contrast = 1f,
                                aiDetected = false
                            )
                        ),
                        folderId = docWithPages.document.folderId
                    )
                }
                refreshStorageStats()
                _toastMessage.tryEmit("İlk iki sayfa tek A4 sayfasında birleştirildi")
                onSaved(newDocId)
            } catch (e: Exception) {
                Log.e(TAG, "Combine to A4 failed", e)
                _toastMessage.tryEmit("Birleştirme başarısız.")
            }
        }
    }

    fun generateDefaultTitle(
        category: DocumentCategory = DocumentCategory.OTHER,
        vendor: String = "",
        title: String = "",
        timestampMs: Long = System.currentTimeMillis()
    ): String {
        val s = settings.value
        return s.namingTemplate.formatTitle(
            category = category,
            customPrefix = s.namingPrefix,
            nowMillis = timestampMs,
            vendor = vendor,
            title = title,
            customPattern = s.namingCustomPattern
        )
    }

    // Advanced Filters & Tags
    fun setDateFilter(filter: DateFilter) {
        _dateFilter.value = filter
    }

    fun setFavoritesOnly(favoritesOnly: Boolean) {
        _favoritesOnly.value = favoritesOnly
    }

    fun setSelectedTag(tag: String?) {
        _selectedTag.value = tag?.trim()?.takeIf { it.isNotEmpty() }
    }

    fun clearAdvancedFilters() {
        _dateFilter.value = DateFilter.ALL
        _favoritesOnly.value = false
        _selectedTag.value = null
        _selectedCategory.value = DocumentCategory.ALL
    }

    fun updateDocumentTags(documentId: Long, tags: List<String>) {
        viewModelScope.launch {
            repository.updateTags(documentId, tags)
            _toastMessage.tryEmit("Etiketler güncellendi")
        }
    }

    // Receipt & Invoice AI Extraction + CSV Export
    fun analyzeDocumentReceipt(docWithPages: DocumentWithPages, pagePath: String? = null) {
        val targetPath = pagePath ?: docWithPages.coverPath ?: return
        viewModelScope.launch {
            _receiptState.value = ReceiptAnalyzeUiState.Loading(docWithPages.document.id)
            val context = getApplication<Application>()
            val bmp = withContext(Dispatchers.IO) {
                val readable = VaultSecurityManager.resolveReadablePath(context, targetPath)
                DocumentImageProcessor.loadBitmapFromFile(readable, 1280)
            }
            if (bmp == null) {
                _receiptState.value = ReceiptAnalyzeUiState.Error("Fiş görseli okunamadı.")
                _toastMessage.tryEmit("Fiş görseli okunamadı.")
                return@launch
            }
            when (val outcome = aiAnalyzer.extractReceiptData(bmp)) {
                is AiReceiptOutcome.Success -> {
                    val data = outcome.data
                    withContext(Dispatchers.IO) {
                        repository.updateReceiptData(
                            documentId = docWithPages.document.id,
                            merchant = data.merchant,
                            dateText = data.dateText,
                            vat = data.vatAmount,
                            total = data.totalAmount,
                            currency = data.currency
                        )
                        val s = settings.value
                        if (s.autoRenameOnVendor && data.merchant.isNotBlank()) {
                            val cat = DocumentCategory.fromKey(docWithPages.document.categoryKey)
                            val updatedTitle = s.namingTemplate.formatTitle(
                                category = cat,
                                customPrefix = s.namingPrefix,
                                nowMillis = docWithPages.document.createdAt,
                                vendor = data.merchant,
                                title = docWithPages.document.title,
                                customPattern = s.namingCustomPattern
                            )
                            val shouldAutoRename = s.namingTemplate == NamingTemplate.DATE_CATEGORY_VENDOR ||
                                s.namingTemplate == NamingTemplate.VENDOR_DATE ||
                                s.namingTemplate == NamingTemplate.CATEGORY_VENDOR_DATE ||
                                (s.namingTemplate == NamingTemplate.CUSTOM_TEMPLATE &&
                                    s.namingCustomPattern.contains("{VENDOR}", ignoreCase = true))
                            if (shouldAutoRename && updatedTitle.isNotBlank()) {
                                repository.renameDocument(docWithPages.document.id, updatedTitle)
                            }
                        }
                    }
                    _receiptState.value = ReceiptAnalyzeUiState.Success(docWithPages.document.id, data)
                    val summaryMsg = if (data.totalAmount.isNotBlank()) {
                        "Fiş kaydedildi: ${data.totalAmount} ${data.currency}"
                    } else {
                        "Fiş analizi tamamlandı"
                    }
                    _toastMessage.tryEmit(summaryMsg)
                }
                is AiReceiptOutcome.Error -> {
                    _receiptState.value = ReceiptAnalyzeUiState.Error(outcome.message)
                    _toastMessage.tryEmit(outcome.message)
                }
            }
            bmp.recycle()
        }
    }

    fun clearReceiptState() {
        _receiptState.value = ReceiptAnalyzeUiState.Idle
    }

    fun analyzeAllPendingReceipts(docs: List<DocumentWithPages>) {
        val targets = docs.filter { it.coverPath != null && it.document.receiptTotal.isBlank() }
        if (targets.isEmpty() || _batchReceiptState.value.isRunning) return
        viewModelScope.launch {
            val context = getApplication<Application>()
            var analyzedCount = 0
            _batchReceiptState.value = BatchReceiptUiState(isRunning = true, current = 0, total = targets.size)
            try {
                targets.forEachIndexed { idx, dwp ->
                    _batchReceiptState.value = BatchReceiptUiState(
                        isRunning = true,
                        current = idx + 1,
                        total = targets.size
                    )
                    val path = dwp.coverPath ?: return@forEachIndexed
                    val bmp = withContext(Dispatchers.IO) {
                        val readable = VaultSecurityManager.resolveReadablePath(context, path)
                        DocumentImageProcessor.loadBitmapFromFile(readable, 1280)
                    } ?: return@forEachIndexed
                    when (val outcome = aiAnalyzer.extractReceiptData(bmp)) {
                        is AiReceiptOutcome.Success -> {
                            val data = outcome.data
                            withContext(Dispatchers.IO) {
                                repository.updateReceiptData(
                                    documentId = dwp.document.id,
                                    merchant = data.merchant,
                                    dateText = data.dateText,
                                    vat = data.vatAmount,
                                    total = data.totalAmount,
                                    currency = data.currency
                                )
                            }
                            analyzedCount++
                        }
                        is AiReceiptOutcome.Error -> {
                            Log.w(TAG, "Batch receipt skip ${dwp.document.id}: ${outcome.message}")
                        }
                    }
                    bmp.recycle()
                }
                _toastMessage.tryEmit("$analyzedCount fiş analiz edilip grafiklere eklendi")
            } finally {
                _batchReceiptState.value = BatchReceiptUiState()
            }
        }
    }

    fun exportReceiptsCsv(docs: List<DocumentWithPages>) {
        if (docs.isEmpty()) return
        viewModelScope.launch {
            val context = getApplication<Application>()
            val dateFmt = SimpleDateFormat("dd.MM.yyyy", Locale("tr", "TR"))
            fun csvCell(raw: String): String {
                val clean = raw.replace("\"", "\"\"").replace('\n', ' ').replace('\r', ' ')
                return "\"$clean\""
            }
            val sb = StringBuilder()
            sb.appendLine("Tarih;Satıcı;Belge;KDV;Tutar;Para Birimi")
            docs.forEach { dwp ->
                val d = dwp.document
                val dateText = d.receiptDate.ifBlank { dateFmt.format(Date(d.updatedAt)) }
                sb.appendLine(
                    listOf(
                        csvCell(dateText),
                        csvCell(d.receiptMerchant),
                        csvCell(d.title),
                        csvCell(d.receiptVat),
                        csvCell(d.receiptTotal),
                        csvCell(d.receiptCurrency.ifBlank { "TL" })
                    ).joinToString(";")
                )
            }
            try {
                val file = withContext(Dispatchers.IO) {
                    DocumentToolsUtils.saveCsvFile(context, "docscanner_Harcama_Raporu", sb.toString())
                }
                PdfExporter.shareFile(context, file, "text/csv", "CSV Harcama Raporu Paylaş")
            } catch (e: Exception) {
                Log.e(TAG, "CSV export failed", e)
                _toastMessage.tryEmit("CSV raporu oluşturulamadı.")
            }
        }
    }

    // PDF Page Splitting
    fun splitPagesToNewDocument(
        sourceDoc: DocumentWithPages,
        selectedPageIds: List<Long>,
        newTitle: String,
        onCreated: (Long) -> Unit
    ) {
        val selectedPages = selectedPageIds.mapNotNull { id ->
            sourceDoc.pages.firstOrNull { it.id == id }
        }
        if (selectedPages.isEmpty()) {
            _toastMessage.tryEmit("Lütfen en az 1 sayfa seçin.")
            return
        }
        viewModelScope.launch {
            val context = getApplication<Application>()
            try {
                val newDocId = withContext(Dispatchers.IO) {
                    val scansDir = DocumentImageProcessor.getScansDir(context)
                    val inputs = selectedPages.map { page ->
                        val readableProc = VaultSecurityManager.resolveReadablePath(context, page.processedPath)
                        val copiedProcFile = File(scansDir, "page_${UUID.randomUUID()}.jpg")
                        File(readableProc).copyTo(copiedProcFile, overwrite = true)

                        val finalProcPath = if (sourceDoc.document.isLocked) {
                            val enc = VaultSecurityManager.encryptFileToVault(context, copiedProcFile.absolutePath)
                            if (enc != null) {
                                DocumentImageProcessor.deleteFileQuietly(copiedProcFile.absolutePath)
                                enc.absolutePath
                            } else {
                                copiedProcFile.absolutePath
                            }
                        } else {
                            copiedProcFile.absolutePath
                        }

                        SavedPageInput(
                            originalPath = finalProcPath,
                            processedPath = finalProcPath,
                            quad = page.toQuad(),
                            rotationDegrees = page.rotationDegrees,
                            filter = runCatching { ScanFilter.valueOf(page.filterName) }.getOrDefault(ScanFilter.ORIGINAL),
                            brightness = page.brightness,
                            contrast = page.contrast,
                            aiDetected = page.aiDetected
                        )
                    }
                    val docId = repository.createDocumentWithPages(
                        title = newTitle.trim().ifBlank { "${sourceDoc.document.title} (Bölünmüş)" },
                        category = DocumentCategory.fromKey(sourceDoc.document.categoryKey),
                        pages = inputs,
                        folderId = sourceDoc.document.folderId
                    )
                    if (sourceDoc.document.isLocked) {
                        repository.setDocumentLocked(docId, true)
                    }
                    docId
                }
                refreshStorageStats()
                refreshHomeWidget()
                triggerAutoDriveBackupIfEnabled()
                _toastMessage.tryEmit("${selectedPages.size} sayfa yeni belge olarak ayrıldı")
                onCreated(newDocId)
            } catch (e: Exception) {
                Log.e(TAG, "Split pages failed", e)
                _toastMessage.tryEmit("Sayfalar ayrılamadı.")
            }
        }
    }

    fun exportSelectedPagesPdf(
        sourceDoc: DocumentWithPages,
        selectedPageIds: List<Long>,
        exportTitle: String
    ) {
        val selectedPages = selectedPageIds.mapNotNull { id ->
            sourceDoc.pages.firstOrNull { it.id == id }
        }
        if (selectedPages.isEmpty()) {
            _toastMessage.tryEmit("Lütfen en az 1 sayfa seçin.")
            return
        }
        viewModelScope.launch {
            val context = getApplication<Application>()
            try {
                val pdfFile = withContext(Dispatchers.IO) {
                    val readablePaths = selectedPages.map {
                        VaultSecurityManager.resolveReadablePath(context, it.processedPath)
                    }
                    PdfExporter.generatePdf(
                        context = context,
                        title = exportTitle.trim().ifBlank { "${sourceDoc.document.title}_secili" },
                        imagePaths = readablePaths,
                        pageSize = settings.value.pdfPageSize,
                        compression = settings.value.pdfCompression,
                        includePageNumbers = settings.value.pdfIncludePageNumbers
                    )
                }
                PdfExporter.shareFile(context, pdfFile, "application/pdf", "Seçili Sayfalar PDF Paylaş")
            } catch (e: Exception) {
                Log.e(TAG, "Export selected pages PDF failed", e)
                _toastMessage.tryEmit("PDF oluşturulamadı.")
            }
        }
    }

    // Bill & Warranty Reminders
    fun setDocumentReminder(docWithPages: DocumentWithPages, triggerAtMs: Long, note: String) {
        viewModelScope.launch {
            val context = getApplication<Application>()
            val cleanNote = note.trim()
            withContext(Dispatchers.IO) {
                repository.updateReminder(
                    documentId = docWithPages.document.id,
                    reminderAt = triggerAtMs,
                    note = cleanNote
                )
            }
            ReminderScheduler.scheduleReminder(
                context = context,
                documentId = docWithPages.document.id,
                documentTitle = docWithPages.document.title,
                note = cleanNote.ifBlank { "Belgenizin son tarihi yaklaştı." },
                triggerAtMs = triggerAtMs
            )
            _toastMessage.tryEmit("Hatırlatıcı kaydedildi")
        }
    }

    fun clearDocumentReminder(documentId: Long, message: String = "Hatırlatıcı kaldırıldı") {
        viewModelScope.launch {
            val context = getApplication<Application>()
            withContext(Dispatchers.IO) {
                repository.updateReminder(documentId = documentId, reminderAt = null, note = "")
            }
            ReminderScheduler.cancelReminder(context, documentId)
            _toastMessage.tryEmit(message)
        }
    }

    // Business Card Scanner & vCard Export
    fun clearBusinessCardState() {
        _businessCardState.value = BusinessCardUiState()
    }

    fun updateBusinessCardDraft(data: AiBusinessCardData) {
        _businessCardState.update { it.copy(data = data) }
    }

    fun extractBusinessCardFromUri(uri: Uri) {
        viewModelScope.launch {
            val context = getApplication<Application>()
            _businessCardState.value = BusinessCardUiState(isLoading = true)
            val tempPath = withContext(Dispatchers.IO) {
                val bmp = DocumentImageProcessor.loadBitmapFromUri(context, uri, 1600)
                    ?: return@withContext null
                val saved = DocumentImageProcessor.saveBitmapAsJpeg(
                    bitmap = bmp,
                    directory = DocumentImageProcessor.getTempDir(context),
                    prefix = "card",
                    quality = 90
                )
                bmp.recycle()
                saved.absolutePath
            }
            if (tempPath == null) {
                _businessCardState.value = BusinessCardUiState(errorMessage = "Görsel yüklenemedi.")
                return@launch
            }
            extractBusinessCardFromPath(tempPath)
        }
    }

    fun extractBusinessCardFromPath(imagePath: String) {
        viewModelScope.launch {
            val context = getApplication<Application>()
            val readablePath = withContext(Dispatchers.IO) {
                VaultSecurityManager.resolveReadablePath(context, imagePath)
            }
            _businessCardState.value = BusinessCardUiState(
                sourcePreviewPath = readablePath,
                isLoading = true
            )
            val bmp = withContext(Dispatchers.IO) {
                DocumentImageProcessor.loadBitmapFromFile(readablePath, 1280)
            }
            if (bmp == null) {
                _businessCardState.value = BusinessCardUiState(
                    sourcePreviewPath = readablePath,
                    errorMessage = "Kartvizit görseli okunamadı."
                )
                return@launch
            }
            when (val outcome = aiAnalyzer.extractBusinessCard(bmp)) {
                is AiBusinessCardOutcome.Success -> {
                    _businessCardState.value = BusinessCardUiState(
                        sourcePreviewPath = readablePath,
                        data = outcome.data,
                        isLoading = false
                    )
                    if (outcome.data.hasAnyContent) {
                        _toastMessage.tryEmit("Kartvizit bilgileri okundu")
                    } else {
                        _toastMessage.tryEmit("Kartvizit üzerinde belirgin bilgi bulunamadı")
                    }
                }
                is AiBusinessCardOutcome.Error -> {
                    _businessCardState.value = BusinessCardUiState(
                        sourcePreviewPath = readablePath,
                        isLoading = false,
                        errorMessage = outcome.message
                    )
                }
            }
            bmp.recycle()
        }
    }

    fun shareBusinessCardVcf(card: AiBusinessCardData) {
        if (!card.hasAnyContent) return
        viewModelScope.launch {
            val context = getApplication<Application>()
            try {
                val file = withContext(Dispatchers.IO) {
                    DocumentToolsUtils.saveVCardFile(context, card)
                }
                PdfExporter.shareFile(context, file, "text/x-vcard", "vCard Paylaş")
            } catch (e: Exception) {
                Log.e(TAG, "vCard share failed", e)
                _toastMessage.tryEmit("vCard dosyası oluşturulamadı.")
            }
        }
    }

    // Batch Filter Application Across All Pages
    fun applyFilterToAllPages(
        docWithPages: DocumentWithPages,
        filter: ScanFilter,
        brightness: Float,
        contrast: Float
    ) {
        val sortedPages = docWithPages.sortedPages
        if (sortedPages.isEmpty()) return
        if (_batchFilterState.value.isRunning) return

        viewModelScope.launch {
            val context = getApplication<Application>()
            val quality = settings.value.scanQuality
            val scansDir = DocumentImageProcessor.getScansDir(context)
            val isLocked = docWithPages.document.isLocked
            var updatedCount = 0

            _batchFilterState.value = BatchFilterUiState(
                isRunning = true,
                currentPage = 1,
                totalPages = sortedPages.size
            )

            try {
                sortedPages.forEachIndexed { idx, page ->
                    _batchFilterState.value = BatchFilterUiState(
                        isRunning = true,
                        currentPage = idx + 1,
                        totalPages = sortedPages.size
                    )
                    val succeeded = withContext(Dispatchers.IO) {
                        val sourceRef = page.originalPath.takeIf { File(it).exists() }
                            ?: page.processedPath
                        val readablePath = VaultSecurityManager.resolveReadablePath(context, sourceRef)
                        val baseBmp = DocumentImageProcessor.loadBitmapFromFile(readablePath, quality.maxDimPx)
                            ?: return@withContext false
                        val rotated = if (page.rotationDegrees != 0) {
                            val r = DocumentImageProcessor.rotateBitmap(baseBmp, page.rotationDegrees)
                            if (r !== baseBmp) baseBmp.recycle()
                            r
                        } else baseBmp

                        val warped = if (sourceRef == page.originalPath) {
                            val w = DocumentImageProcessor.warpPerspective(
                                rotated,
                                page.toQuad(),
                                quality.maxDimPx
                            )
                            if (w !== rotated) rotated.recycle()
                            w
                        } else {
                            rotated
                        }

                        val filtered = DocumentImageProcessor.applyFilter(
                            warped,
                            filter,
                            brightness.coerceIn(-0.4f, 0.4f),
                            contrast.coerceIn(0.6f, 1.6f)
                        )
                        if (filtered !== warped) warped.recycle()

                        val plainOut = DocumentImageProcessor.saveBitmapAsJpeg(
                            bitmap = filtered,
                            directory = scansDir,
                            prefix = "page",
                            quality = quality.jpegQuality
                        )
                        filtered.recycle()

                        val finalPath = if (isLocked) {
                            val enc = VaultSecurityManager.encryptFileToVault(context, plainOut.absolutePath)
                            if (enc != null) {
                                DocumentImageProcessor.deleteFileQuietly(plainOut.absolutePath)
                                enc.absolutePath
                            } else {
                                plainOut.absolutePath
                            }
                        } else {
                            plainOut.absolutePath
                        }

                        repository.updateExistingPage(
                            pageId = page.id,
                            processedPath = finalPath,
                            quad = page.toQuad(),
                            rotationDegrees = page.rotationDegrees,
                            filter = filter,
                            brightness = brightness.coerceIn(-0.4f, 0.4f),
                            contrast = contrast.coerceIn(0.6f, 1.6f),
                            aiDetected = page.aiDetected
                        )
                        true
                    }
                    if (succeeded) updatedCount++
                }
                _toastMessage.tryEmit("$updatedCount / ${sortedPages.size} sayfaya \"${filter.shortLabel}\" filtresi uygulandı")
            } catch (e: Exception) {
                Log.e(TAG, "Batch filter failed", e)
                _toastMessage.tryEmit("Toplu filtre uygulanamadı.")
            } finally {
                _batchFilterState.value = BatchFilterUiState()
            }
        }
    }

    // Document Q&A Chat Assistant
    fun openDocumentChat(docWithPages: DocumentWithPages) {
        val current = _documentChatState.value
        val sameDoc = current.documentId == docWithPages.document.id
        _documentChatState.value = DocumentChatUiState(
            documentId = docWithPages.document.id,
            documentTitle = docWithPages.document.title,
            coverPath = docWithPages.coverPath,
            extractedText = docWithPages.document.extractedText,
            isLocked = docWithPages.document.isLocked,
            messages = if (sameDoc) current.messages else emptyList(),
            isSending = false,
            errorMessage = null
        )
    }

    fun clearDocumentChat() {
        _documentChatState.update { it.copy(messages = emptyList(), errorMessage = null) }
    }

    fun sendDocumentChatQuestion(question: String) {
        val trimmed = question.trim()
        val state = _documentChatState.value
        if (trimmed.isEmpty() || state.isSending || state.documentId == null) return

        val userMsg = DocumentChatMessage(isUser = true, text = trimmed)
        val historyBefore = state.messages
        _documentChatState.update {
            it.copy(
                messages = it.messages + userMsg,
                isSending = true,
                errorMessage = null
            )
        }

        viewModelScope.launch {
            val context = getApplication<Application>()
            val coverBmp = withContext(Dispatchers.IO) {
                val path = state.coverPath ?: return@withContext null
                val readable = VaultSecurityManager.resolveReadablePath(context, path)
                DocumentImageProcessor.loadBitmapFromFile(readable, 1280)
            }
            when (
                val res = aiAnalyzer.askAboutDocument(
                    documentTitle = state.documentTitle,
                    extractedText = state.extractedText,
                    sourceBitmap = coverBmp,
                    history = historyBefore,
                    question = trimmed
                )
            ) {
                is AiTextOutcome.Success -> {
                    val botMsg = DocumentChatMessage(isUser = false, text = res.text)
                    _documentChatState.update {
                        it.copy(
                            messages = it.messages + botMsg,
                            isSending = false,
                            errorMessage = null
                        )
                    }
                }
                is AiTextOutcome.Error -> {
                    _documentChatState.update {
                        it.copy(
                            isSending = false,
                            errorMessage = res.message
                        )
                    }
                }
            }
            coverBmp?.recycle()
        }
    }

    // Batch Category & Tag Assignment
    fun batchUpdateCategory(documentIds: Set<Long>, category: DocumentCategory) {
        if (documentIds.isEmpty()) return
        viewModelScope.launch {
            val movedFolderId = withContext(Dispatchers.IO) {
                val autoFolderId = resolveAutoFolderId(category, fallbackFolderId = null)
                documentIds.forEach { docId ->
                    repository.updateCategory(docId, category)
                    if (autoFolderId != null) {
                        repository.moveDocumentToFolder(docId, autoFolderId)
                    }
                }
                autoFolderId
            }
            if (movedFolderId != null) {
                val folderName = folders.value.firstOrNull { it.id == movedFolderId }?.name ?: "Klasör"
                _toastMessage.tryEmit("${documentIds.size} belge \"${category.label}\" oldu ve \"$folderName\" klasörüne taşındı")
            } else {
                _toastMessage.tryEmit("${documentIds.size} belge \"${category.label}\" kategorisine atandı")
            }
        }
    }

    fun batchApplyTags(
        documents: List<DocumentWithPages>,
        tagsToAdd: List<String>,
        replaceExisting: Boolean
    ) {
        if (documents.isEmpty()) return
        val cleanedNew = tagsToAdd.map { it.trim().replace(",", "") }.filter { it.isNotEmpty() }.distinct()
        if (cleanedNew.isEmpty() && !replaceExisting) return
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                documents.forEach { docWithPages ->
                    val merged = if (replaceExisting) {
                        cleanedNew
                    } else {
                        (docWithPages.document.tagList + cleanedNew).distinct()
                    }
                    repository.updateTags(docWithPages.document.id, merged)
                }
            }
            val msg = if (replaceExisting) {
                "${documents.size} belgenin etiketleri güncellendi"
            } else {
                "${documents.size} belgeye etiket eklendi"
            }
            _toastMessage.tryEmit(msg)
        }
    }

    // On-device Shadow & Crease Cleanup for Saved Document Pages
    fun cleanPageShadowsOnDocument(docWithPages: DocumentWithPages, page: PageEntity) {
        viewModelScope.launch {
            val context = getApplication<Application>()
            val quality = settings.value.scanQuality
            val scansDir = DocumentImageProcessor.getScansDir(context)
            _toastMessage.tryEmit("Sayfa gölge ve kırışıklıkları temizleniyor…")
            try {
                val savedPath = withContext(Dispatchers.IO) {
                    val readable = VaultSecurityManager.resolveReadablePath(context, page.processedPath)
                    val bmp = DocumentImageProcessor.loadBitmapFromFile(readable, quality.maxDimPx)
                        ?: return@withContext null
                    val cleaned = DocumentImageProcessor.removeShadowsAndCreases(bmp)
                    bmp.recycle()
                    val plainOut = DocumentImageProcessor.saveBitmapAsJpeg(
                        bitmap = cleaned,
                        directory = scansDir,
                        prefix = "clean",
                        quality = quality.jpegQuality
                    )
                    cleaned.recycle()
                    if (docWithPages.document.isLocked) {
                        val enc = VaultSecurityManager.encryptFileToVault(context, plainOut.absolutePath)
                        if (enc != null) {
                            DocumentImageProcessor.deleteFileQuietly(plainOut.absolutePath)
                            enc.absolutePath
                        } else {
                            plainOut.absolutePath
                        }
                    } else {
                        plainOut.absolutePath
                    }
                }
                if (savedPath != null) {
                    repository.updateExistingPage(
                        pageId = page.id,
                        processedPath = savedPath,
                        quad = page.toQuad(),
                        rotationDegrees = page.rotationDegrees,
                        filter = runCatching { ScanFilter.valueOf(page.filterName) }.getOrDefault(ScanFilter.AUTO),
                        brightness = page.brightness,
                        contrast = page.contrast,
                        aiDetected = page.aiDetected
                    )
                    refreshStorageStats()
                    triggerAutoDriveBackupIfEnabled()
                    _toastMessage.tryEmit("Gölge ve kağıt kırışıklığı temizlendi")
                } else {
                    _toastMessage.tryEmit("Sayfa görseli okunamadı.")
                }
            } catch (e: Exception) {
                Log.e(TAG, "Clean page shadows failed", e)
                _toastMessage.tryEmit("Sayfa temizlenemedi.")
            }
        }
    }

    // Category-to-Folder Auto-Move Rules
    private suspend fun resolveAutoFolderId(
        category: DocumentCategory,
        fallbackFolderId: Long?
    ): Long? {
        val currentSettings = settings.value
        if (!currentSettings.autoMoveByCategoryEnabled) return fallbackFolderId
        val configuredId = currentSettings.categoryFolderRules[category] ?: return fallbackFolderId
        val validFolders = folders.value.ifEmpty { repository.getAllFoldersOnce() }
        return if (validFolders.any { it.id == configuredId }) configuredId else fallbackFolderId
    }

    fun setAutoMoveByCategoryEnabled(enabled: Boolean) {
        viewModelScope.launch {
            settingsPrefs.setAutoMoveByCategoryEnabled(enabled)
        }
    }

    fun setCategoryFolderRule(category: DocumentCategory, folderId: Long?) {
        viewModelScope.launch {
            settingsPrefs.setCategoryFolderRule(category, folderId)
        }
    }

    fun applyCategoryFolderRulesNow() {
        viewModelScope.launch {
            val currentSettings = settings.value
            val rules = currentSettings.categoryFolderRules
            if (rules.isEmpty()) {
                _toastMessage.tryEmit("Önce en az bir kategori için klasör kuralı seçin.")
                return@launch
            }
            val movedCount = withContext(Dispatchers.IO) {
                val validFolderIds = repository.getAllFoldersOnce().map { it.id }.toSet()
                val docs = repository.getAllActiveDocumentsOnce()
                var moved = 0
                docs.forEach { docWithPages ->
                    val cat = DocumentCategory.fromKey(docWithPages.document.categoryKey)
                    val targetFolderId = rules[cat]
                    if (targetFolderId != null && targetFolderId in validFolderIds &&
                        docWithPages.document.folderId != targetFolderId
                    ) {
                        repository.moveDocumentToFolder(docWithPages.document.id, targetFolderId)
                        moved++
                    }
                }
                moved
            }
            refreshHomeWidget()
            _toastMessage.tryEmit(
                if (movedCount > 0) "$movedCount belge kurallara göre klasörlere taşındı"
                else "Tüm belgeler zaten tanımlı klasörlerinde"
            )
        }
    }

    // Official Rubber Stamp & Date Stamp on Saved Page
    fun stampOfficialBadgeOnPage(
        docWithPages: DocumentWithPages,
        page: PageEntity,
        stampText: String,
        includeDate: Boolean,
        customDateText: String,
        colorArgb: Int,
        centerNormX: Float,
        centerNormY: Float,
        scaleFraction: Float,
        rotationDegrees: Float
    ) {
        val cleanText = stampText.trim()
        if (cleanText.isEmpty()) {
            _toastMessage.tryEmit("Lütfen damga metni girin.")
            return
        }
        viewModelScope.launch {
            val context = getApplication<Application>()
            val quality = settings.value.scanQuality
            val scansDir = DocumentImageProcessor.getScansDir(context)
            val dateLine = if (includeDate) {
                customDateText.trim().ifBlank {
                    SimpleDateFormat("dd.MM.yyyy", Locale("tr", "TR")).format(Date())
                }
            } else {
                null
            }
            try {
                val savedPath = withContext(Dispatchers.IO) {
                    val readable = VaultSecurityManager.resolveReadablePath(context, page.processedPath)
                    val baseBmp = DocumentImageProcessor.loadBitmapFromFile(readable, quality.maxDimPx)
                        ?: return@withContext null
                    val stamped = DocumentToolsUtils.stampOfficialBadge(
                        pageBitmap = baseBmp,
                        stampText = cleanText,
                        dateText = dateLine,
                        colorArgb = colorArgb,
                        centerNormX = centerNormX,
                        centerNormY = centerNormY,
                        scaleFraction = scaleFraction,
                        rotationDegrees = rotationDegrees
                    )
                    baseBmp.recycle()
                    val plainOut = DocumentImageProcessor.saveBitmapAsJpeg(
                        bitmap = stamped,
                        directory = scansDir,
                        prefix = "stamped",
                        quality = quality.jpegQuality
                    )
                    stamped.recycle()
                    if (docWithPages.document.isLocked) {
                        val enc = VaultSecurityManager.encryptFileToVault(context, plainOut.absolutePath)
                        if (enc != null) {
                            DocumentImageProcessor.deleteFileQuietly(plainOut.absolutePath)
                            enc.absolutePath
                        } else {
                            plainOut.absolutePath
                        }
                    } else {
                        plainOut.absolutePath
                    }
                }
                if (savedPath != null) {
                    repository.updateExistingPage(
                        pageId = page.id,
                        processedPath = savedPath,
                        quad = page.toQuad(),
                        rotationDegrees = page.rotationDegrees,
                        filter = runCatching { ScanFilter.valueOf(page.filterName) }.getOrDefault(ScanFilter.AUTO),
                        brightness = page.brightness,
                        contrast = page.contrast,
                        aiDetected = page.aiDetected
                    )
                    refreshStorageStats()
                    triggerAutoDriveBackupIfEnabled()
                    _toastMessage.tryEmit("Damga sayfaya eklendi")
                } else {
                    _toastMessage.tryEmit("Sayfa görseli okunamadı.")
                }
            } catch (e: Exception) {
                Log.e(TAG, "Stamp official badge failed", e)
                _toastMessage.tryEmit("Damga eklenemedi.")
            }
        }
    }

    // Table Scanner & Editable Excel (.xlsx) Export
    fun clearTableExtractState() {
        _tableExtractState.value = TableExtractUiState()
    }

    fun extractTableFromUri(uri: Uri) {
        viewModelScope.launch {
            val context = getApplication<Application>()
            _tableExtractState.value = TableExtractUiState(isLoading = true)
            val tempPath = withContext(Dispatchers.IO) {
                val bmp = DocumentImageProcessor.loadBitmapFromUri(context, uri, 1800)
                    ?: return@withContext null
                val saved = DocumentImageProcessor.saveBitmapAsJpeg(
                    bitmap = bmp,
                    directory = DocumentImageProcessor.getTempDir(context),
                    prefix = "table",
                    quality = 90
                )
                bmp.recycle()
                saved.absolutePath
            }
            if (tempPath == null) {
                _tableExtractState.value = TableExtractUiState(errorMessage = "Görsel yüklenemedi.")
                return@launch
            }
            extractTableFromPath(tempPath)
        }
    }

    fun extractTableFromPath(imagePath: String, fallbackTitle: String? = null) {
        viewModelScope.launch {
            val context = getApplication<Application>()
            val readablePath = withContext(Dispatchers.IO) {
                VaultSecurityManager.resolveReadablePath(context, imagePath)
            }
            _tableExtractState.value = TableExtractUiState(
                sourcePreviewPath = readablePath,
                isLoading = true
            )
            val bmp = withContext(Dispatchers.IO) {
                DocumentImageProcessor.loadBitmapFromFile(readablePath, 1600)
            }
            if (bmp == null) {
                _tableExtractState.value = TableExtractUiState(
                    sourcePreviewPath = readablePath,
                    errorMessage = "Tablo görseli okunamadı."
                )
                return@launch
            }
            when (val outcome = aiAnalyzer.extractTableData(bmp)) {
                is AiTableOutcome.Success -> {
                    val t = outcome.table
                    _tableExtractState.value = TableExtractUiState(
                        sourcePreviewPath = readablePath,
                        documentTitle = t.tableTitle.ifBlank { fallbackTitle ?: "Taranan Tablo" },
                        headers = t.headers,
                        rows = t.rows,
                        note = t.note,
                        isLoading = false
                    )
                    _toastMessage.tryEmit("${t.rows.size} satırlı tablo çıkarıldı")
                }
                is AiTableOutcome.Error -> {
                    _tableExtractState.value = TableExtractUiState(
                        sourcePreviewPath = readablePath,
                        isLoading = false,
                        errorMessage = outcome.message
                    )
                }
            }
            bmp.recycle()
        }
    }

    fun updateTableTitle(title: String) {
        _tableExtractState.update { it.copy(documentTitle = title) }
    }

    fun updateTableHeader(colIndex: Int, value: String) {
        _tableExtractState.update { state ->
            if (colIndex !in state.headers.indices) return@update state
            val updated = state.headers.toMutableList()
            updated[colIndex] = value
            state.copy(headers = updated)
        }
    }

    fun updateTableCell(rowIndex: Int, colIndex: Int, value: String) {
        _tableExtractState.update { state ->
            if (rowIndex !in state.rows.indices) return@update state
            val colCount = maxOf(state.headers.size, state.rows[rowIndex].size)
            if (colIndex !in 0 until colCount) return@update state
            val updatedRows = state.rows.toMutableList()
            val rowCopy = MutableList(colCount) { c -> updatedRows[rowIndex].getOrElse(c) { "" } }
            rowCopy[colIndex] = value
            updatedRows[rowIndex] = rowCopy
            state.copy(rows = updatedRows)
        }
    }

    fun addTableRow() {
        _tableExtractState.update { state ->
            val colCount = maxOf(state.headers.size, state.rows.maxOfOrNull { it.size } ?: 0).coerceAtLeast(1)
            val newHeaders = if (state.headers.isEmpty()) {
                List(colCount) { "Sütun ${it + 1}" }
            } else state.headers
            state.copy(
                headers = newHeaders,
                rows = state.rows + listOf(List(colCount) { "" })
            )
        }
    }

    fun deleteTableRow(rowIndex: Int) {
        _tableExtractState.update { state ->
            if (rowIndex !in state.rows.indices) return@update state
            val updated = state.rows.toMutableList()
            updated.removeAt(rowIndex)
            state.copy(rows = updated)
        }
    }

    fun shareTableXlsx() {
        val state = _tableExtractState.value
        if (!state.hasTable || state.isExporting) return
        viewModelScope.launch {
            _tableExtractState.update { it.copy(isExporting = true) }
            val context = getApplication<Application>()
            try {
                val file = withContext(Dispatchers.IO) {
                    XlsxExporter.exportTableToXlsx(
                        context = context,
                        title = state.documentTitle.ifBlank { "Taranan Tablo" },
                        headers = state.headers,
                        rows = state.rows
                    )
                }
                PdfExporter.shareFile(
                    context = context,
                    file = file,
                    mimeType = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                    chooserTitle = "Excel (.xlsx) Paylaş"
                )
            } catch (e: Exception) {
                Log.e(TAG, "Share XLSX failed", e)
                _toastMessage.tryEmit("Excel dosyası oluşturulamadı.")
            } finally {
                _tableExtractState.update { it.copy(isExporting = false) }
            }
        }
    }

    fun saveTableXlsxToUri(targetUri: Uri) {
        val state = _tableExtractState.value
        if (!state.hasTable || state.isExporting) return
        viewModelScope.launch {
            _tableExtractState.update { it.copy(isExporting = true) }
            val context = getApplication<Application>()
            try {
                withContext(Dispatchers.IO) {
                    val tempFile = XlsxExporter.exportTableToXlsx(
                        context = context,
                        title = state.documentTitle.ifBlank { "Taranan Tablo" },
                        headers = state.headers,
                        rows = state.rows
                    )
                    context.contentResolver.openOutputStream(targetUri)?.use { out ->
                        tempFile.inputStream().use { input -> input.copyTo(out) }
                    } ?: throw IllegalStateException("Dosya konumu açılamadı.")
                }
                _toastMessage.tryEmit("Excel (.xlsx) dosyası cihaza kaydedildi")
            } catch (e: Exception) {
                Log.e(TAG, "Save XLSX to Uri failed", e)
                _toastMessage.tryEmit("Excel dosyası kaydedilemedi.")
            } finally {
                _tableExtractState.update { it.copy(isExporting = false) }
            }
        }
    }

    fun shareTableCsv() {
        val state = _tableExtractState.value
        if (!state.hasTable) return
        viewModelScope.launch {
            val context = getApplication<Application>()
            try {
                val csvFile = withContext(Dispatchers.IO) {
                    val csv = XlsxExporter.buildCsvContent(state.headers, state.rows)
                    DocumentToolsUtils.saveCsvFile(
                        context = context,
                        title = state.documentTitle.ifBlank { "Taranan_Tablo" },
                        csvContent = csv
                    )
                }
                PdfExporter.shareFile(
                    context = context,
                    file = csvFile,
                    mimeType = "text/csv",
                    chooserTitle = "CSV Paylaş"
                )
            } catch (e: Exception) {
                Log.e(TAG, "Share table CSV failed", e)
                _toastMessage.tryEmit("CSV oluşturulamadı.")
            }
        }
    }

    // Book Spread Split for an existing saved page
    fun splitBookSpreadPageOnDocument(docWithPages: DocumentWithPages, page: PageEntity) {
        viewModelScope.launch {
            val context = getApplication<Application>()
            val quality = settings.value.scanQuality
            val scansDir = DocumentImageProcessor.getScansDir(context)
            _toastMessage.tryEmit("Çift sayfa iki kitap sayfasına bölünüyor…")
            try {
                val success = withContext(Dispatchers.IO) {
                    val readable = VaultSecurityManager.resolveReadablePath(context, page.processedPath)
                    val spreadBmp = DocumentImageProcessor.loadBitmapFromFile(readable, quality.maxDimPx)
                        ?: return@withContext false
                    val (leftBmp, rightBmp) = DocumentToolsUtils.splitBookSpread(spreadBmp)
                    spreadBmp.recycle()

                    val leftPlain = DocumentImageProcessor.saveBitmapAsJpeg(
                        bitmap = leftBmp,
                        directory = scansDir,
                        prefix = "book_l",
                        quality = quality.jpegQuality
                    )
                    val rightPlain = DocumentImageProcessor.saveBitmapAsJpeg(
                        bitmap = rightBmp,
                        directory = scansDir,
                        prefix = "book_r",
                        quality = quality.jpegQuality
                    )
                    leftBmp.recycle()
                    rightBmp.recycle()

                    val leftFinalPath = if (docWithPages.document.isLocked) {
                        VaultSecurityManager.encryptFileToVault(context, leftPlain.absolutePath)?.also {
                            DocumentImageProcessor.deleteFileQuietly(leftPlain.absolutePath)
                        }?.absolutePath ?: leftPlain.absolutePath
                    } else leftPlain.absolutePath

                    val rightFinalPath = if (docWithPages.document.isLocked) {
                        VaultSecurityManager.encryptFileToVault(context, rightPlain.absolutePath)?.also {
                            DocumentImageProcessor.deleteFileQuietly(rightPlain.absolutePath)
                        }?.absolutePath ?: rightPlain.absolutePath
                    } else rightPlain.absolutePath

                    val filter = runCatching { ScanFilter.valueOf(page.filterName) }.getOrDefault(ScanFilter.AUTO)
                    val leftInput = SavedPageInput(
                        originalPath = leftFinalPath,
                        processedPath = leftFinalPath,
                        quad = DocumentQuad.fullFrame(),
                        rotationDegrees = 0,
                        filter = filter,
                        brightness = 0f,
                        contrast = 1f,
                        aiDetected = page.aiDetected
                    )
                    val rightInput = SavedPageInput(
                        originalPath = rightFinalPath,
                        processedPath = rightFinalPath,
                        quad = DocumentQuad.fullFrame(),
                        rotationDegrees = 0,
                        filter = filter,
                        brightness = 0f,
                        contrast = 1f,
                        aiDetected = page.aiDetected
                    )
                    repository.replacePageWithSplitPages(
                        documentId = docWithPages.document.id,
                        targetPageId = page.id,
                        leftPage = leftInput,
                        rightPage = rightInput
                    )
                    true
                }
                if (success) {
                    refreshStorageStats()
                    refreshHomeWidget()
                    triggerAutoDriveBackupIfEnabled()
                    _toastMessage.tryEmit("Çift sayfa sol ve sağ sayfa olarak 2'ye bölündü")
                } else {
                    _toastMessage.tryEmit("Sayfa görseli okunamadı.")
                }
            } catch (e: Exception) {
                Log.e(TAG, "Book spread split failed", e)
                _toastMessage.tryEmit("Çift sayfa bölünemedi.")
            }
        }
    }

    // AI Contract & Fine-Print Risk Analyzer
    fun clearContractAnalysisState() {
        _contractAnalyzeState.value = ContractAnalyzeUiState()
    }

    fun analyzeContractDocument(docWithPages: DocumentWithPages, page: PageEntity? = null) {
        val targetPage = page ?: docWithPages.sortedPages.firstOrNull()
        viewModelScope.launch {
            val context = getApplication<Application>()
            val readablePath = targetPage?.let { p ->
                withContext(Dispatchers.IO) {
                    VaultSecurityManager.resolveReadablePath(context, p.processedPath)
                }
            }
            _contractAnalyzeState.value = ContractAnalyzeUiState(
                documentId = docWithPages.document.id,
                documentTitle = docWithPages.document.title,
                sourcePreviewPath = readablePath,
                isLoading = true
            )
            val bmp = readablePath?.let { path ->
                withContext(Dispatchers.IO) {
                    DocumentImageProcessor.loadBitmapFromFile(path, 1536)
                }
            }
            when (val outcome = aiAnalyzer.analyzeContractRisks(bmp, docWithPages.document.extractedText)) {
                is AiContractOutcome.Success -> {
                    _contractAnalyzeState.value = ContractAnalyzeUiState(
                        documentId = docWithPages.document.id,
                        documentTitle = docWithPages.document.title,
                        sourcePreviewPath = readablePath,
                        isLoading = false,
                        analysis = outcome.analysis
                    )
                }
                is AiContractOutcome.Error -> {
                    _contractAnalyzeState.value = ContractAnalyzeUiState(
                        documentId = docWithPages.document.id,
                        documentTitle = docWithPages.document.title,
                        sourcePreviewPath = readablePath,
                        isLoading = false,
                        errorMessage = outcome.message
                    )
                }
            }
            bmp?.recycle()
        }
    }

    fun analyzeContractFromUri(uri: Uri) {
        viewModelScope.launch {
            val context = getApplication<Application>()
            _contractAnalyzeState.value = ContractAnalyzeUiState(
                documentTitle = "Sözleşme İncelemesi",
                isLoading = true
            )
            val savedPath = withContext(Dispatchers.IO) {
                val bmp = DocumentImageProcessor.loadBitmapFromUri(context, uri, 1600)
                    ?: return@withContext null
                val saved = DocumentImageProcessor.saveBitmapAsJpeg(
                    bitmap = bmp,
                    directory = DocumentImageProcessor.getTempDir(context),
                    prefix = "contract",
                    quality = 90
                )
                bmp.recycle()
                saved.absolutePath
            }
            if (savedPath == null) {
                _contractAnalyzeState.value = ContractAnalyzeUiState(
                    errorMessage = "Görsel yüklenemedi."
                )
                return@launch
            }
            _contractAnalyzeState.value = ContractAnalyzeUiState(
                documentTitle = "Sözleşme İncelemesi",
                sourcePreviewPath = savedPath,
                isLoading = true
            )
            val bmp = withContext(Dispatchers.IO) {
                DocumentImageProcessor.loadBitmapFromFile(savedPath, 1536)
            }
            when (val outcome = aiAnalyzer.analyzeContractRisks(bmp, "")) {
                is AiContractOutcome.Success -> {
                    _contractAnalyzeState.value = ContractAnalyzeUiState(
                        documentTitle = outcome.analysis.contractType,
                        sourcePreviewPath = savedPath,
                        isLoading = false,
                        analysis = outcome.analysis
                    )
                }
                is AiContractOutcome.Error -> {
                    _contractAnalyzeState.value = ContractAnalyzeUiState(
                        documentTitle = "Sözleşme İncelemesi",
                        sourcePreviewPath = savedPath,
                        isLoading = false,
                        errorMessage = outcome.message
                    )
                }
            }
            bmp?.recycle()
        }
    }

    fun buildContractReportText(): String {
        val state = _contractAnalyzeState.value
        val analysis = state.analysis ?: return ""
        return buildString {
            appendLine("DOCSCANNER - SÖZLEŞME RİSK ANALİZİ")
            if (state.documentTitle.isNotBlank()) {
                appendLine("Belge: ${state.documentTitle}")
            }
            appendLine("Tür: ${analysis.contractType}")
            appendLine("Genel Risk: ${analysis.overallRisk.label} (${analysis.riskScore}/100)")
            appendLine()
            if (analysis.summary.isNotBlank()) {
                appendLine("Özet:")
                appendLine(analysis.summary)
                appendLine()
            }
            if (analysis.riskyClauses.isNotEmpty()) {
                appendLine("Riskli / Dikkat Çeken Maddeler:")
                analysis.riskyClauses.forEachIndexed { idx, c ->
                    appendLine("${idx + 1}. [${c.severity.label}] ${c.title}")
                    if (c.excerpt.isNotBlank()) appendLine("   Metin: \"${c.excerpt}\"")
                    if (c.explanation.isNotBlank()) appendLine("   Açıklama: ${c.explanation}")
                    if (c.recommendation.isNotBlank()) appendLine("   Öneri: ${c.recommendation}")
                    appendLine()
                }
            }
            if (analysis.keyObligations.isNotEmpty()) {
                appendLine("Temel Yükümlülükler:")
                analysis.keyObligations.forEach { appendLine("• $it") }
                appendLine()
            }
            if (analysis.questionsBeforeSigning.isNotEmpty()) {
                appendLine("İmzalamadan Önce Kontrol Edilecekler:")
                analysis.questionsBeforeSigning.forEach { appendLine("☐ $it") }
            }
        }.trim()
    }

    fun shareContractReport() {
        val text = buildContractReportText()
        if (text.isBlank()) return
        val context = getApplication<Application>()
        val title = _contractAnalyzeState.value.documentTitle.ifBlank { "Sozlesme_Risk_Raporu" }
        viewModelScope.launch {
            try {
                val file = withContext(Dispatchers.IO) {
                    DocumentToolsUtils.saveTextFile(context, "${title}_Risk_Analizi", text)
                }
                PdfExporter.shareFile(
                    context = context,
                    file = file,
                    mimeType = "text/plain",
                    chooserTitle = "Sözleşme Analiz Raporunu Paylaş"
                )
            } catch (e: Exception) {
                Log.e(TAG, "Share contract report failed", e)
                _toastMessage.tryEmit("Rapor paylaşılamadı.")
            }
        }
    }

    // AI Formal Reply & Petition Drafter
    fun clearReplyDraftState() {
        _replyDraftState.value = DocumentReplyUiState()
    }

    fun openReplyDraftForDocument(docWithPages: DocumentWithPages, page: PageEntity? = null) {
        val targetPage = page ?: docWithPages.sortedPages.firstOrNull()
        viewModelScope.launch {
            val context = getApplication<Application>()
            val readablePath = targetPage?.let { p ->
                withContext(Dispatchers.IO) {
                    VaultSecurityManager.resolveReadablePath(context, p.processedPath)
                }
            }
            _replyDraftState.value = DocumentReplyUiState(
                documentId = docWithPages.document.id,
                documentTitle = docWithPages.document.title,
                sourcePreviewPath = readablePath,
                extractedText = docWithPages.document.extractedText
            )
        }
    }

    fun pickReplyImageFromUri(uri: Uri) {
        viewModelScope.launch {
            val context = getApplication<Application>()
            val savedPath = withContext(Dispatchers.IO) {
                val bmp = DocumentImageProcessor.loadBitmapFromUri(context, uri, 1600) ?: return@withContext null
                val saved = DocumentImageProcessor.saveBitmapAsJpeg(
                    bitmap = bmp,
                    directory = DocumentImageProcessor.getTempDir(context),
                    prefix = "reply_src",
                    quality = 90
                )
                bmp.recycle()
                saved.absolutePath
            }
            if (savedPath == null) {
                _toastMessage.tryEmit("Belge görseli yüklenemedi.")
                return@launch
            }
            _replyDraftState.update {
                it.copy(
                    sourcePreviewPath = savedPath,
                    documentTitle = it.documentTitle.ifBlank { "Seçilen Belge" },
                    errorMessage = null
                )
            }
        }
    }

    fun updateReplyPurpose(purpose: ReplyDraftPurpose) {
        _replyDraftState.update { it.copy(purpose = purpose) }
    }

    fun updateReplyTone(tone: ReplyDraftTone) {
        _replyDraftState.update { it.copy(tone = tone) }
    }

    fun updateReplyNotes(notes: String) {
        _replyDraftState.update { it.copy(userNotes = notes) }
    }

    fun updateDraftSubject(subject: String) {
        _replyDraftState.update { it.copy(draftSubject = subject) }
    }

    fun updateDraftBody(body: String) {
        _replyDraftState.update { it.copy(draftBody = body) }
    }

    fun generateReplyDraft() {
        val current = _replyDraftState.value
        viewModelScope.launch {
            _replyDraftState.update { it.copy(isLoading = true, errorMessage = null) }
            val bmp = current.sourcePreviewPath?.let { path ->
                withContext(Dispatchers.IO) {
                    DocumentImageProcessor.loadBitmapFromFile(path, 1536)
                }
            }
            when (
                val outcome = aiAnalyzer.draftReplyOrPetition(
                    sourceBitmap = bmp,
                    extraOcrText = current.extractedText,
                    documentTitle = current.documentTitle,
                    purpose = current.purpose,
                    tone = current.tone,
                    userNotes = current.userNotes
                )
            ) {
                is AiReplyDraftOutcome.Success -> {
                    val draft = outcome.draft
                    _replyDraftState.update {
                        it.copy(
                            isLoading = false,
                            draftSubject = draft.subject,
                            recipientSuggestion = draft.recipientSuggestion,
                            draftBody = draft.draftBody,
                            attachmentsChecklist = draft.attachmentsChecklist,
                            tips = draft.tips,
                            errorMessage = null
                        )
                    }
                }
                is AiReplyDraftOutcome.Error -> {
                    _replyDraftState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = outcome.message
                        )
                    }
                }
            }
            bmp?.recycle()
        }
    }

    fun buildReplyShareText(): String {
        val s = _replyDraftState.value
        return buildString {
            if (s.recipientSuggestion.isNotBlank()) {
                appendLine("Muhatap: ${s.recipientSuggestion}")
            }
            if (s.draftSubject.isNotBlank()) {
                appendLine("Konu: ${s.draftSubject}")
            }
            if (s.recipientSuggestion.isNotBlank() || s.draftSubject.isNotBlank()) {
                appendLine()
            }
            append(s.draftBody.trim())
        }.trim()
    }

    fun shareReplyAsTxt() {
        val text = buildReplyShareText()
        if (text.isBlank()) return
        val context = getApplication<Application>()
        val title = _replyDraftState.value.draftSubject.ifBlank { "Dilekce_Taslagi" }
        viewModelScope.launch {
            try {
                val file = withContext(Dispatchers.IO) {
                    DocumentToolsUtils.saveTextFile(context, title, text)
                }
                PdfExporter.shareFile(
                    context = context,
                    file = file,
                    mimeType = "text/plain",
                    chooserTitle = "Dilekçe / Yanıt Paylaş"
                )
            } catch (e: Exception) {
                Log.e(TAG, "Share reply txt failed", e)
                _toastMessage.tryEmit("Taslak paylaşılamadı.")
            }
        }
    }

    fun shareReplyAsDocx() {
        val s = _replyDraftState.value
        val fullText = buildReplyShareText()
        if (fullText.isBlank()) return
        val context = getApplication<Application>()
        val title = s.draftSubject.ifBlank { "Resmi_Dilekce" }
        viewModelScope.launch {
            try {
                val file = withContext(Dispatchers.IO) {
                    DocxExporter.exportDocumentToDocx(
                        context = context,
                        title = title,
                        categoryLabel = s.purpose.label,
                        tags = listOf(s.tone.label),
                        extractedText = fullText,
                        imagePaths = emptyList(),
                        includeImages = false
                    )
                }
                PdfExporter.shareFile(
                    context = context,
                    file = file,
                    mimeType = "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
                    chooserTitle = "Word (.docx) Olarak Paylaş"
                )
            } catch (e: Exception) {
                Log.e(TAG, "Share reply docx failed", e)
                _toastMessage.tryEmit("Word belgesi oluşturulamadı.")
            }
        }
    }

    // --- AI Handwriting to Text ---
    fun clearHandwritingState() {
        _handwritingState.value = HandwritingUiState()
    }

    fun openHandwritingForDocument(docWithPages: DocumentWithPages, page: PageEntity? = null) {
        val targetPath = page?.processedPath ?: docWithPages.coverPath ?: return
        viewModelScope.launch {
            val context = getApplication<Application>()
            val readable = withContext(Dispatchers.IO) {
                VaultSecurityManager.resolveReadablePath(context, targetPath)
            }
            _handwritingState.value = HandwritingUiState(
                sourceDocumentId = docWithPages.document.id,
                sourcePreviewPath = readable,
                isLoading = true
            )
            runHandwritingTranscription(readable, docWithPages.document.id)
        }
    }

    fun transcribeHandwritingFromUri(uri: Uri) {
        viewModelScope.launch {
            val context = getApplication<Application>()
            val savedPath = withContext(Dispatchers.IO) {
                val bmp = DocumentImageProcessor.loadBitmapFromUri(context, uri, 1600) ?: return@withContext null
                val saved = DocumentImageProcessor.saveBitmapAsJpeg(
                    bitmap = bmp,
                    directory = DocumentImageProcessor.getTempDir(context),
                    prefix = "handwriting_input",
                    quality = 90
                )
                bmp.recycle()
                saved.absolutePath
            }
            if (savedPath == null) {
                _handwritingState.update { it.copy(errorMessage = "Görsel okunamadı.", isLoading = false) }
                return@launch
            }
            _handwritingState.value = HandwritingUiState(
                sourceDocumentId = null,
                sourcePreviewPath = savedPath,
                isLoading = true
            )
            runHandwritingTranscription(savedPath, null)
        }
    }

    private suspend fun runHandwritingTranscription(imagePath: String, docId: Long?) {
        val bmp = withContext(Dispatchers.IO) {
            DocumentImageProcessor.loadBitmapFromFile(imagePath, 1600)
        }
        if (bmp == null) {
            _handwritingState.update {
                it.copy(isLoading = false, errorMessage = "Görsel açılamadı. Lütfen başka bir fotoğraf deneyin.")
            }
            return
        }
        try {
            when (val outcome = aiAnalyzer.transcribeHandwriting(bmp)) {
                is AiHandwritingOutcome.Success -> {
                    val r = outcome.result
                    _handwritingState.update {
                        it.copy(
                            sourceDocumentId = docId,
                            isLoading = false,
                            title = r.title,
                            cleanText = r.cleanText,
                            bulletPoints = r.bulletPoints,
                            uncertainWords = r.uncertainWords,
                            readabilityNote = r.readabilityNote,
                            errorMessage = null
                        )
                    }
                }
                is AiHandwritingOutcome.Error -> {
                    _handwritingState.update {
                        it.copy(isLoading = false, errorMessage = outcome.message)
                    }
                }
            }
        } finally {
            bmp.recycle()
        }
    }

    fun updateHandwritingTitle(title: String) {
        _handwritingState.update { it.copy(title = title) }
    }

    fun updateHandwritingText(text: String) {
        _handwritingState.update { it.copy(cleanText = text) }
    }

    fun saveHandwritingToSourceDocument() {
        val s = _handwritingState.value
        val docId = s.sourceDocumentId ?: return
        val contentText = s.cleanText.trim()
        if (contentText.isBlank()) return
        viewModelScope.launch {
            repository.updateExtractedText(docId, contentText)
            _toastMessage.tryEmit("El yazısı metni belgeye kaydedildi")
        }
    }

    fun shareHandwritingAsTxt() {
        val s = _handwritingState.value
        val fullText = buildString {
            if (s.title.isNotBlank()) {
                appendLine(s.title)
                appendLine()
            }
            append(s.cleanText.trim())
        }.trim()
        if (fullText.isBlank()) return
        val context = getApplication<Application>()
        viewModelScope.launch {
            try {
                val file = withContext(Dispatchers.IO) {
                    DocumentToolsUtils.saveTextFile(context, s.title.ifBlank { "El_Yazisi_Notu" }, fullText)
                }
                PdfExporter.shareFile(context, file, "text/plain", "Notu Paylaş")
            } catch (e: Exception) {
                Log.e(TAG, "Share handwriting txt failed", e)
                _toastMessage.tryEmit("Metin dosyası oluşturulamadı.")
            }
        }
    }

    fun shareHandwritingAsDocx() {
        val s = _handwritingState.value
        val body = s.cleanText.trim()
        if (body.isBlank()) return
        val context = getApplication<Application>()
        val docTitle = s.title.ifBlank { "El_Yazisi_Notu" }
        viewModelScope.launch {
            try {
                val file = withContext(Dispatchers.IO) {
                    DocxExporter.exportDocumentToDocx(
                        context = context,
                        title = docTitle,
                        categoryLabel = "El Yazısı Notu",
                        tags = emptyList(),
                        extractedText = body,
                        imagePaths = emptyList(),
                        includeImages = false
                    )
                }
                PdfExporter.shareFile(
                    context = context,
                    file = file,
                    mimeType = "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
                    chooserTitle = "Word (.docx) Olarak Paylaş"
                )
            } catch (e: Exception) {
                Log.e(TAG, "Share handwriting docx failed", e)
                _toastMessage.tryEmit("Word belgesi oluşturulamadı.")
            }
        }
    }

    // --- PDF Security (Encrypt / Unlock) ---
    fun clearPdfSecurityState() {
        _pdfSecurityState.value = PdfSecurityUiState()
    }

    fun openPdfSecurityForDocument(docWithPages: DocumentWithPages) {
        _pdfSecurityState.value = PdfSecurityUiState(
            mode = PdfSecurityMode.ENCRYPT,
            sourceDocumentId = docWithPages.document.id,
            sourceLabel = "${docWithPages.document.title}.pdf",
            sourceIsEncrypted = false
        )
    }

    fun setPdfSecurityMode(mode: PdfSecurityMode) {
        _pdfSecurityState.update {
            it.copy(
                mode = mode,
                outputFilePath = null,
                errorMessage = null
            )
        }
    }

    fun pickPdfSecurityUri(uri: Uri) {
        viewModelScope.launch {
            val context = getApplication<Application>()
            val (name, encrypted) = withContext(Dispatchers.IO) {
                PdfSecurityHelper.resolveDisplayName(context, uri) to PdfSecurityHelper.isPdfEncrypted(context, uri)
            }
            _pdfSecurityState.update {
                it.copy(
                    sourceUri = uri,
                    sourceDocumentId = null,
                    sourceLabel = name,
                    sourceIsEncrypted = encrypted,
                    mode = if (encrypted) PdfSecurityMode.UNLOCK else it.mode,
                    currentPassword = "",
                    outputFilePath = null,
                    errorMessage = null
                )
            }
        }
    }

    fun updatePdfSecurityPassword(password: String) {
        _pdfSecurityState.update { it.copy(password = password, errorMessage = null) }
    }

    fun updatePdfSecurityConfirmPassword(confirm: String) {
        _pdfSecurityState.update { it.copy(confirmPassword = confirm, errorMessage = null) }
    }

    fun updatePdfSecurityCurrentPassword(current: String) {
        _pdfSecurityState.update { it.copy(currentPassword = current, errorMessage = null) }
    }

    fun updatePdfSecurityAllowPrint(allow: Boolean) {
        _pdfSecurityState.update { it.copy(allowPrint = allow) }
    }

    fun updatePdfSecurityAllowCopy(allow: Boolean) {
        _pdfSecurityState.update { it.copy(allowCopy = allow) }
    }

    fun processPdfSecurity() {
        val state = _pdfSecurityState.value
        if (!state.hasSource || state.isProcessing) return
        if (state.password.isBlank()) {
            _pdfSecurityState.update { it.copy(errorMessage = "Lütfen bir şifre girin.") }
            return
        }
        if (state.mode == PdfSecurityMode.ENCRYPT && state.password != state.confirmPassword) {
            _pdfSecurityState.update { it.copy(errorMessage = "Şifreler eşleşmiyor.") }
            return
        }
        viewModelScope.launch {
            val context = getApplication<Application>()
            _pdfSecurityState.update { it.copy(isProcessing = true, errorMessage = null, outputFilePath = null) }
            val result = withContext(Dispatchers.IO) {
                when (state.mode) {
                    PdfSecurityMode.ENCRYPT -> {
                        val docId = state.sourceDocumentId
                        if (docId != null) {
                            val dwp = allDocumentsRaw.value.firstOrNull { it.document.id == docId }
                                ?: return@withContext PdfSecurityResult.Error("Belge bulunamadı.")
                            val readablePaths = dwp.sortedPages.map { p ->
                                VaultSecurityManager.resolveReadablePath(context, p.processedPath)
                            }
                            if (readablePaths.isEmpty()) {
                                return@withContext PdfSecurityResult.Error("Belgede sayfa bulunamadı.")
                            }
                            val s = settings.value
                            val basePdf = PdfExporter.generatePdf(
                                context = context,
                                title = dwp.document.title,
                                imagePaths = readablePaths,
                                options = PdfExportOptions(
                                    pageSize = s.pdfPageSize,
                                    compression = s.pdfCompression,
                                    includePageNumbers = s.pdfIncludePageNumbers
                                )
                            )
                            try {
                                PdfSecurityHelper.encryptPdfFile(
                                    context = context,
                                    sourceFile = basePdf,
                                    baseName = dwp.document.title,
                                    userPassword = state.password,
                                    allowPrint = state.allowPrint,
                                    allowCopy = state.allowCopy
                                )
                            } finally {
                                basePdf.delete()
                            }
                        } else {
                            val uri = state.sourceUri
                                ?: return@withContext PdfSecurityResult.Error("Önce bir PDF dosyası seçin.")
                            PdfSecurityHelper.encryptPdfUri(
                                context = context,
                                sourceUri = uri,
                                baseName = state.sourceLabel,
                                userPassword = state.password,
                                allowPrint = state.allowPrint,
                                allowCopy = state.allowCopy,
                                currentPassword = state.currentPassword.takeIf { it.isNotBlank() }
                            )
                        }
                    }
                    PdfSecurityMode.UNLOCK -> {
                        val uri = state.sourceUri
                            ?: return@withContext PdfSecurityResult.Error("Şifresini kaldırmak için cihazdan bir PDF seçin.")
                        PdfSecurityHelper.unlockPdfUri(
                            context = context,
                            sourceUri = uri,
                            baseName = state.sourceLabel,
                            password = state.password
                        )
                    }
                }
            }
            when (result) {
                is PdfSecurityResult.Success -> {
                    _pdfSecurityState.update {
                        it.copy(
                            isProcessing = false,
                            outputFilePath = result.file.absolutePath,
                            outputPageCount = result.pageCount,
                            outputSizeBytes = result.sizeBytes,
                            errorMessage = null
                        )
                    }
                    val msg = if (state.mode == PdfSecurityMode.ENCRYPT) {
                        "PDF başarıyla şifrelendi"
                    } else {
                        "PDF şifresi kaldırıldı"
                    }
                    _toastMessage.tryEmit(msg)
                }
                is PdfSecurityResult.Error -> {
                    _pdfSecurityState.update {
                        it.copy(isProcessing = false, errorMessage = result.message)
                    }
                }
            }
        }
    }

    fun shareSecuredPdf() {
        val path = _pdfSecurityState.value.outputFilePath ?: return
        val file = java.io.File(path)
        if (!file.exists()) {
            _toastMessage.tryEmit("Dosya bulunamadı.")
            return
        }
        val title = if (_pdfSecurityState.value.mode == PdfSecurityMode.ENCRYPT) {
            "Şifreli PDF Paylaş"
        } else {
            "Kilitsiz PDF Paylaş"
        }
        PdfSecurityHelper.sharePdfFile(getApplication(), file, title)
    }

    fun saveSecuredPdfToUri(targetUri: Uri) {
        val path = _pdfSecurityState.value.outputFilePath ?: return
        viewModelScope.launch {
            val context = getApplication<Application>()
            val ok = withContext(Dispatchers.IO) {
                PdfSecurityHelper.copyPdfToUri(context, java.io.File(path), targetUri)
            }
            _toastMessage.tryEmit(if (ok) "PDF cihaza kaydedildi" else "PDF kaydedilemedi.")
        }
    }

    // --- AI Deadline & Calendar Extractor ---
    fun clearDeadlineState() {
        _deadlineState.value = DeadlineExtractUiState()
    }

    fun analyzeDeadlinesForDocument(docWithPages: DocumentWithPages, page: PageEntity? = null) {
        val targetPath = page?.processedPath ?: docWithPages.coverPath
        viewModelScope.launch {
            val context = getApplication<Application>()
            val readable = targetPath?.let { path ->
                withContext(Dispatchers.IO) { VaultSecurityManager.resolveReadablePath(context, path) }
            }
            _deadlineState.value = DeadlineExtractUiState(
                documentId = docWithPages.document.id,
                documentTitle = docWithPages.document.title,
                sourcePreviewPath = readable,
                isLoading = true
            )
            runDeadlineAnalysis(
                imagePath = readable,
                extraOcrText = docWithPages.document.extractedText,
                docTitle = docWithPages.document.title,
                docId = docWithPages.document.id
            )
        }
    }

    fun analyzeDeadlinesFromUri(uri: Uri) {
        viewModelScope.launch {
            val context = getApplication<Application>()
            val savedPath = withContext(Dispatchers.IO) {
                val bmp = DocumentImageProcessor.loadBitmapFromUri(context, uri, 1600) ?: return@withContext null
                val saved = DocumentImageProcessor.saveBitmapAsJpeg(
                    bitmap = bmp,
                    directory = DocumentImageProcessor.getTempDir(context),
                    prefix = "deadline_input",
                    quality = 90
                )
                bmp.recycle()
                saved.absolutePath
            }
            if (savedPath == null) {
                _deadlineState.update { it.copy(isLoading = false, errorMessage = "Görsel yüklenemedi.") }
                return@launch
            }
            _deadlineState.value = DeadlineExtractUiState(
                documentId = null,
                documentTitle = "",
                sourcePreviewPath = savedPath,
                isLoading = true
            )
            runDeadlineAnalysis(imagePath = savedPath, extraOcrText = "", docTitle = "", docId = null)
        }
    }

    private suspend fun runDeadlineAnalysis(
        imagePath: String?,
        extraOcrText: String,
        docTitle: String,
        docId: Long?
    ) {
        val bmp = imagePath?.let { path ->
            withContext(Dispatchers.IO) { DocumentImageProcessor.loadBitmapFromFile(path, 1536) }
        }
        try {
            when (val outcome = aiAnalyzer.extractDeadlines(bmp, extraOcrText, docTitle)) {
                is AiDeadlineOutcome.Success -> {
                    val a = outcome.analysis
                    _deadlineState.update {
                        it.copy(
                            documentId = docId,
                            isLoading = false,
                            hasAnalyzed = true,
                            summary = a.documentSummary,
                            detectedCategoryHint = a.detectedCategoryHint,
                            events = a.events,
                            errorMessage = null
                        )
                    }
                }
                is AiDeadlineOutcome.Error -> {
                    _deadlineState.update {
                        it.copy(isLoading = false, hasAnalyzed = true, errorMessage = outcome.message)
                    }
                }
            }
        } finally {
            bmp?.recycle()
        }
    }

    fun addDeadlineEventToCalendar(event: AiExtractedDeadline) {
        val ok = CalendarEventHelper.openAndroidCalendarInsert(getApplication(), event)
        if (!ok) _toastMessage.tryEmit("Takvim uygulaması açılamadı.")
    }

    fun setReminderFromDeadline(event: AiExtractedDeadline) {
        val docId = _deadlineState.value.documentId ?: return
        val doc = allDocumentsRaw.value.firstOrNull { it.document.id == docId } ?: return
        val ms = CalendarEventHelper.parseIsoDateToMillis(event.dateIso, event.timeText) ?: return
        setDocumentReminder(doc, ms, "${event.title}${if (event.notes.isNotBlank()) " — ${event.notes}" else ""}")
    }

    fun exportAllDeadlinesAsIcs() {
        val s = _deadlineState.value
        if (s.events.isEmpty()) return
        val ok = CalendarEventHelper.shareIcsFile(
            context = getApplication(),
            events = s.events,
            baseName = s.documentTitle.ifBlank { "belge_tarihler" }
        )
        if (!ok) _toastMessage.tryEmit(".ics dosyası oluşturulamadı.")
    }

    fun addDocumentExpiryToCalendar(docWithPages: DocumentWithPages) {
        val at = docWithPages.document.reminderAt ?: return
        val iso = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US).format(java.util.Date(at))
        val ev = AiExtractedDeadline(
            title = docWithPages.document.title,
            eventType = DeadlineEventType.EXPIRY,
            dateIso = iso,
            notes = docWithPages.document.reminderNote
        )
        addDeadlineEventToCalendar(ev)
    }

    // --- PDF Image Extractor ---
    fun clearPdfImageExtractState() {
        _pdfImageExtractState.value = PdfImageExtractUiState()
    }

    fun openPdfImageExtractForDocument(docWithPages: DocumentWithPages) {
        viewModelScope.launch {
            val context = getApplication<Application>()
            _pdfImageExtractState.value = PdfImageExtractUiState(
                sourceDocumentId = docWithPages.document.id,
                sourceLabel = "${docWithPages.document.title}.pdf",
                mode = PdfImageExtractMode.RENDER_PAGES,
                isLoading = true
            )
            val extracted = withContext(Dispatchers.IO) {
                PdfImageExtractor.extractFromDocument(context, docWithPages)
            }
            _pdfImageExtractState.update {
                it.copy(
                    isLoading = false,
                    images = extracted,
                    selectedIds = extracted.map { img -> img.id }.toSet(),
                    errorMessage = if (extracted.isEmpty()) "Belgeden görsel çıkarılamadı." else null
                )
            }
        }
    }

    fun pickPdfForImageExtract(uri: Uri) {
        viewModelScope.launch {
            val context = getApplication<Application>()
            val name = withContext(Dispatchers.IO) { PdfSecurityHelper.resolveDisplayName(context, uri) }
            val currentMode = _pdfImageExtractState.value.mode
            _pdfImageExtractState.value = PdfImageExtractUiState(
                sourceUri = uri,
                sourceDocumentId = null,
                sourceLabel = name,
                mode = currentMode,
                isLoading = true
            )
            loadPdfImagesFromUri(uri, currentMode)
        }
    }

    fun selectPdfImageExtractMode(mode: PdfImageExtractMode) {
        val uri = _pdfImageExtractState.value.sourceUri ?: return
        if (_pdfImageExtractState.value.mode == mode) return
        viewModelScope.launch {
            _pdfImageExtractState.update {
                it.copy(mode = mode, isLoading = true, images = emptyList(), selectedIds = emptySet(), errorMessage = null)
            }
            loadPdfImagesFromUri(uri, mode)
        }
    }

    private suspend fun loadPdfImagesFromUri(uri: Uri, mode: PdfImageExtractMode) {
        val context = getApplication<Application>()
        val extracted = withContext(Dispatchers.IO) {
            if (mode == PdfImageExtractMode.EMBEDDED_IMAGES) {
                PdfImageExtractor.extractEmbeddedImagesFromUri(context, uri)
            } else {
                PdfImageExtractor.renderPdfPagesFromUri(context, uri)
            }
        }
        _pdfImageExtractState.update {
            it.copy(
                isLoading = false,
                images = extracted,
                selectedIds = extracted.map { img -> img.id }.toSet(),
                errorMessage = null
            )
        }
    }

    fun toggleExtractedImageSelection(id: String) {
        _pdfImageExtractState.update { s ->
            val next = s.selectedIds.toMutableSet()
            if (!next.add(id)) next.remove(id)
            s.copy(selectedIds = next)
        }
    }

    fun toggleSelectAllExtractedImages() {
        _pdfImageExtractState.update { s ->
            val allSelected = s.images.isNotEmpty() && s.selectedIds.size == s.images.size
            s.copy(selectedIds = if (allSelected) emptySet() else s.images.map { it.id }.toSet())
        }
    }

    fun saveSelectedPdfImagesToGallery() {
        val s = _pdfImageExtractState.value
        val targets = s.images.filter { it.id in s.selectedIds }
        if (targets.isEmpty() || s.isSaving) return
        viewModelScope.launch {
            _pdfImageExtractState.update { it.copy(isSaving = true) }
            val count = withContext(Dispatchers.IO) {
                PdfImageExtractor.saveImagesToGallery(getApplication(), targets)
            }
            _pdfImageExtractState.update { it.copy(isSaving = false) }
            _toastMessage.tryEmit(if (count > 0) "$count görsel galeriye kaydedildi" else "Görseller kaydedilemedi.")
        }
    }

    fun shareSelectedPdfImages() {
        val s = _pdfImageExtractState.value
        val targets = s.images.filter { it.id in s.selectedIds }
        if (targets.isEmpty()) return
        PdfImageExtractor.shareImages(getApplication(), targets)
    }

    fun shareSelectedPdfImagesAsZip() {
        val s = _pdfImageExtractState.value
        val targets = s.images.filter { it.id in s.selectedIds }
        if (targets.isEmpty()) return
        viewModelScope.launch {
            val baseName = s.sourceLabel.removeSuffix(".pdf").ifBlank { "pdf_gorselleri" }
            val ok = withContext(Dispatchers.IO) {
                PdfImageExtractor.shareImagesAsZip(getApplication(), targets, baseName)
            }
            if (!ok) _toastMessage.tryEmit("ZIP dosyası oluşturulamadı.")
        }
    }

    // --- AI Document Compare / Diff ---
    fun clearCompareState() {
        _compareState.value = DocumentCompareUiState()
    }

    fun setCompareDocumentA(docWithPages: DocumentWithPages) {
        viewModelScope.launch {
            val context = getApplication<Application>()
            val preview = docWithPages.coverPath?.let { path ->
                withContext(Dispatchers.IO) { VaultSecurityManager.resolveReadablePath(context, path) }
            }
            _compareState.update {
                it.copy(
                    docAId = docWithPages.document.id,
                    docATitle = docWithPages.document.title,
                    docAPreviewPath = preview,
                    docAText = docWithPages.document.extractedText,
                    result = null,
                    errorMessage = null
                )
            }
        }
    }

    fun setCompareDocumentB(docWithPages: DocumentWithPages) {
        viewModelScope.launch {
            val context = getApplication<Application>()
            val preview = docWithPages.coverPath?.let { path ->
                withContext(Dispatchers.IO) { VaultSecurityManager.resolveReadablePath(context, path) }
            }
            _compareState.update {
                it.copy(
                    docBId = docWithPages.document.id,
                    docBTitle = docWithPages.document.title,
                    docBPreviewPath = preview,
                    docBText = docWithPages.document.extractedText,
                    result = null,
                    errorMessage = null
                )
            }
        }
    }

    fun pickCompareImageA(uri: Uri) {
        viewModelScope.launch {
            val savedPath = saveUriToCompareTemp(uri, "compare_a")
            if (savedPath == null) {
                _toastMessage.tryEmit("Görsel yüklenemedi.")
                return@launch
            }
            _compareState.update {
                it.copy(
                    docAId = null,
                    docATitle = "Galeri Görseli A",
                    docAPreviewPath = savedPath,
                    docAText = "",
                    result = null,
                    errorMessage = null
                )
            }
        }
    }

    fun pickCompareImageB(uri: Uri) {
        viewModelScope.launch {
            val savedPath = saveUriToCompareTemp(uri, "compare_b")
            if (savedPath == null) {
                _toastMessage.tryEmit("Görsel yüklenemedi.")
                return@launch
            }
            _compareState.update {
                it.copy(
                    docBId = null,
                    docBTitle = "Galeri Görseli B",
                    docBPreviewPath = savedPath,
                    docBText = "",
                    result = null,
                    errorMessage = null
                )
            }
        }
    }

    private suspend fun saveUriToCompareTemp(uri: Uri, prefix: String): String? = withContext(Dispatchers.IO) {
        val context = getApplication<Application>()
        val bmp = DocumentImageProcessor.loadBitmapFromUri(context, uri, 1600) ?: return@withContext null
        val saved = DocumentImageProcessor.saveBitmapAsJpeg(
            bitmap = bmp,
            directory = DocumentImageProcessor.getTempDir(context),
            prefix = prefix,
            quality = 90
        )
        bmp.recycle()
        saved.absolutePath
    }

    fun swapCompareDocuments() {
        _compareState.update { s ->
            s.copy(
                docAId = s.docBId,
                docATitle = s.docBTitle,
                docAPreviewPath = s.docBPreviewPath,
                docAText = s.docBText,
                docBId = s.docAId,
                docBTitle = s.docATitle,
                docBPreviewPath = s.docAPreviewPath,
                docBText = s.docAText,
                result = null,
                errorMessage = null
            )
        }
    }

    fun runDocumentCompare() {
        val s = _compareState.value
        if (!s.hasDocA || !s.hasDocB || s.isLoading) return
        viewModelScope.launch {
            _compareState.update { it.copy(isLoading = true, errorMessage = null, result = null) }
            val (bmpA, bmpB) = withContext(Dispatchers.IO) {
                val a = s.docAPreviewPath?.let { DocumentImageProcessor.loadBitmapFromFile(it, 1280) }
                val b = s.docBPreviewPath?.let { DocumentImageProcessor.loadBitmapFromFile(it, 1280) }
                a to b
            }
            try {
                when (
                    val outcome = aiAnalyzer.compareDocuments(
                        bitmapA = bmpA,
                        textA = s.docAText,
                        titleA = s.docATitle,
                        bitmapB = bmpB,
                        textB = s.docBText,
                        titleB = s.docBTitle
                    )
                ) {
                    is AiCompareOutcome.Success -> {
                        _compareState.update {
                            it.copy(isLoading = false, result = outcome.result, errorMessage = null)
                        }
                    }
                    is AiCompareOutcome.Error -> {
                        _compareState.update {
                            it.copy(isLoading = false, errorMessage = outcome.message)
                        }
                    }
                }
            } finally {
                bmpA?.recycle()
                bmpB?.recycle()
            }
        }
    }

    fun buildCompareReportText(): String {
        val s = _compareState.value
        val r = s.result ?: return ""
        return buildString {
            appendLine("BELGE KARŞILAŞTIRMA RAPORU")
            appendLine("Belge A (Eski): ${s.docATitle.ifBlank { "Belge A" }}")
            appendLine("Belge B (Yeni): ${s.docBTitle.ifBlank { "Belge B" }}")
            appendLine("Benzerlik Oranı: %${r.similarityScore}")
            if (r.summary.isNotBlank()) {
                appendLine()
                appendLine("Özet:")
                appendLine(r.summary)
            }
            if (r.riskAssessment.isNotBlank()) {
                appendLine()
                appendLine("Risk Değerlendirmesi:")
                appendLine(r.riskAssessment)
            }
            if (r.changes.isNotEmpty()) {
                appendLine()
                appendLine("TESPİT EDİLEN DEĞİŞİKLİKLER (${r.changes.size})")
                r.changes.forEachIndexed { idx, item ->
                    appendLine()
                    appendLine("${idx + 1}. [${item.changeType.label} • ${item.importance.label}] ${item.sectionTitle}")
                    if (item.beforeText.isNotBlank()) appendLine("   Önceki: ${item.beforeText}")
                    if (item.afterText.isNotBlank()) appendLine("   Yeni: ${item.afterText}")
                    if (item.impactNote.isNotBlank()) appendLine("   Etki: ${item.impactNote}")
                }
            }
        }.trim()
    }

    fun shareCompareReport() {
        val text = buildCompareReportText()
        if (text.isBlank()) return
        val context = getApplication<Application>()
        viewModelScope.launch {
            try {
                val file = withContext(Dispatchers.IO) {
                    DocumentToolsUtils.saveTextFile(context, "Belge_Karsilastirma_Raporu", text)
                }
                PdfExporter.shareFile(context, file, "text/plain", "Karşılaştırma Raporunu Paylaş")
            } catch (e: Exception) {
                Log.e(TAG, "Share compare report failed", e)
                _toastMessage.tryEmit("Rapor dosyası oluşturulamadı.")
            }
        }
    }

    // --- AI Study Flashcards & Quiz ---
    fun clearStudyPackState() {
        _studyPackState.value = StudyPackUiState()
    }

    fun generateStudyPackForDocument(docWithPages: DocumentWithPages, page: PageEntity? = null) {
        val targetPath = page?.processedPath ?: docWithPages.coverPath
        viewModelScope.launch {
            val context = getApplication<Application>()
            val readable = targetPath?.let { path ->
                withContext(Dispatchers.IO) { VaultSecurityManager.resolveReadablePath(context, path) }
            }
            _studyPackState.value = StudyPackUiState(
                documentId = docWithPages.document.id,
                documentTitle = docWithPages.document.title,
                sourcePreviewPath = readable,
                extraOcrText = docWithPages.document.extractedText,
                isLoading = true
            )
            executeStudyPackGeneration(
                imagePath = readable,
                extraOcrText = docWithPages.document.extractedText,
                docTitle = docWithPages.document.title
            )
        }
    }

    fun generateStudyPackFromUri(uri: Uri) {
        viewModelScope.launch {
            val savedPath = saveUriToCompareTemp(uri, "study_input")
            if (savedPath == null) {
                _studyPackState.update { it.copy(isLoading = false, errorMessage = "Görsel yüklenemedi.") }
                return@launch
            }
            _studyPackState.value = StudyPackUiState(
                documentId = null,
                documentTitle = "Ders Notu",
                sourcePreviewPath = savedPath,
                extraOcrText = "",
                isLoading = true
            )
            executeStudyPackGeneration(
                imagePath = savedPath,
                extraOcrText = "",
                docTitle = "Ders Notu"
            )
        }
    }

    fun regenerateStudyPack() {
        val s = _studyPackState.value
        if (s.isLoading || (s.sourcePreviewPath == null && s.extraOcrText.isBlank())) return
        viewModelScope.launch {
            _studyPackState.update { it.copy(isLoading = true, errorMessage = null) }
            executeStudyPackGeneration(s.sourcePreviewPath, s.extraOcrText, s.documentTitle)
        }
    }

    private suspend fun executeStudyPackGeneration(
        imagePath: String?,
        extraOcrText: String,
        docTitle: String
    ) {
        val bmp = imagePath?.let { path ->
            withContext(Dispatchers.IO) { DocumentImageProcessor.loadBitmapFromFile(path, 1536) }
        }
        try {
            when (val outcome = aiAnalyzer.generateStudyPack(bmp, extraOcrText, docTitle)) {
                is AiStudyPackOutcome.Success -> {
                    _studyPackState.update {
                        it.copy(isLoading = false, pack = outcome.pack, errorMessage = null)
                    }
                }
                is AiStudyPackOutcome.Error -> {
                    _studyPackState.update {
                        it.copy(isLoading = false, errorMessage = outcome.message)
                    }
                }
            }
        } finally {
            bmp?.recycle()
        }
    }

    fun buildStudyPackExportText(): String {
        val pack = _studyPackState.value.pack ?: return ""
        return buildString {
            appendLine(pack.title.uppercase())
            if (pack.overview.isNotBlank()) {
                appendLine()
                appendLine(pack.overview)
            }
            if (pack.flashcards.isNotEmpty()) {
                appendLine()
                appendLine("=== ÇALIŞMA KARTLARI (${pack.flashcards.size}) ===")
                pack.flashcards.forEachIndexed { idx, card ->
                    appendLine()
                    appendLine("${idx + 1}. S: ${card.front}")
                    appendLine("   C: ${card.back}")
                }
            }
            if (pack.quizQuestions.isNotEmpty()) {
                appendLine()
                appendLine("=== TEST SORULARI (${pack.quizQuestions.size}) ===")
                pack.quizQuestions.forEachIndexed { idx, q ->
                    appendLine()
                    appendLine("${idx + 1}. ${q.question}")
                    q.options.forEachIndexed { optIdx, opt ->
                        appendLine("   ${'A' + optIdx}) $opt")
                    }
                    appendLine("   Doğru Cevap: ${'A' + q.correctIndex}")
                    if (q.explanation.isNotBlank()) appendLine("   Açıklama: ${q.explanation}")
                }
            }
        }.trim()
    }

    fun shareStudyPackAsTxt() {
        val text = buildStudyPackExportText()
        if (text.isBlank()) return
        val context = getApplication<Application>()
        val title = _studyPackState.value.pack?.title ?: "Calisma_Seti"
        viewModelScope.launch {
            try {
                val file = withContext(Dispatchers.IO) {
                    DocumentToolsUtils.saveTextFile(context, title, text)
                }
                PdfExporter.shareFile(context, file, "text/plain", "Çalışma Setini Paylaş")
            } catch (e: Exception) {
                Log.e(TAG, "Share study pack failed", e)
                _toastMessage.tryEmit("Dosya oluşturulamadı.")
            }
        }
    }

    // --- External PDF Page Organizer ---
    fun clearPdfOrganizerState() {
        _pdfOrganizerState.value = PdfOrganizerUiState()
    }

    fun pickPdfToOrganize(uri: Uri) {
        viewModelScope.launch {
            val context = getApplication<Application>()
            _pdfOrganizerState.value = PdfOrganizerUiState(isLoading = true)
            when (val res = withContext(Dispatchers.IO) { PdfPageOrganizerHelper.loadPdfForEditing(context, uri) }) {
                is PdfOrganizeLoadResult.Success -> {
                    _pdfOrganizerState.value = PdfOrganizerUiState(
                        sourcePdfPath = res.tempSourcePath,
                        sourceLabel = res.displayName,
                        pages = res.pages,
                        isLoading = false
                    )
                }
                is PdfOrganizeLoadResult.Error -> {
                    _pdfOrganizerState.value = PdfOrganizerUiState(
                        isLoading = false,
                        errorMessage = res.message
                    )
                }
            }
        }
    }

    fun moveOrganizedPageLeft(index: Int) {
        _pdfOrganizerState.update { s ->
            if (index <= 0 || index >= s.pages.size) return@update s
            val next = s.pages.toMutableList()
            val item = next.removeAt(index)
            next.add(index - 1, item)
            s.copy(pages = next)
        }
    }

    fun moveOrganizedPageRight(index: Int) {
        _pdfOrganizerState.update { s ->
            if (index < 0 || index >= s.pages.lastIndex) return@update s
            val next = s.pages.toMutableList()
            val item = next.removeAt(index)
            next.add(index + 1, item)
            s.copy(pages = next)
        }
    }

    fun rotateOrganizedPage(index: Int) {
        _pdfOrganizerState.update { s ->
            if (index !in s.pages.indices) return@update s
            val next = s.pages.toMutableList()
            val p = next[index]
            next[index] = p.copy(rotationDegrees = (p.rotationDegrees + 90) % 360)
            s.copy(pages = next)
        }
    }

    fun rotateAllOrganizedPages() {
        _pdfOrganizerState.update { s ->
            s.copy(pages = s.pages.map { if (it.isDeleted) it else it.copy(rotationDegrees = (it.rotationDegrees + 90) % 360) })
        }
    }

    fun toggleDeleteOrganizedPage(index: Int) {
        _pdfOrganizerState.update { s ->
            if (index !in s.pages.indices) return@update s
            val next = s.pages.toMutableList()
            val p = next[index]
            next[index] = p.copy(isDeleted = !p.isDeleted)
            s.copy(pages = next)
        }
    }

    fun shareOrganizedPdf() {
        val s = _pdfOrganizerState.value
        val src = s.sourcePdfPath ?: return
        if (s.isSaving) return
        viewModelScope.launch {
            _pdfOrganizerState.update { it.copy(isSaving = true, errorMessage = null) }
            val context = getApplication<Application>()
            val res = withContext(Dispatchers.IO) {
                PdfPageOrganizerHelper.exportOrganizedPdf(context, src, s.sourceLabel, s.pages)
            }
            when (res) {
                is PdfOrganizeSaveResult.Success -> {
                    _pdfOrganizerState.update { it.copy(isSaving = false) }
                    PdfSecurityHelper.sharePdfFile(context, res.outputFile, "Düzenlenmiş PDF Paylaş")
                }
                is PdfOrganizeSaveResult.Error -> {
                    _pdfOrganizerState.update { it.copy(isSaving = false, errorMessage = res.message) }
                }
            }
        }
    }

    fun saveOrganizedPdfToUri(targetUri: Uri) {
        val s = _pdfOrganizerState.value
        val src = s.sourcePdfPath ?: return
        if (s.isSaving) return
        viewModelScope.launch {
            _pdfOrganizerState.update { it.copy(isSaving = true, errorMessage = null) }
            val context = getApplication<Application>()
            val res = withContext(Dispatchers.IO) {
                PdfPageOrganizerHelper.exportOrganizedPdf(context, src, s.sourceLabel, s.pages)
            }
            when (res) {
                is PdfOrganizeSaveResult.Success -> {
                    val ok = withContext(Dispatchers.IO) {
                        PdfSecurityHelper.copyPdfToUri(context, res.outputFile, targetUri)
                    }
                    _pdfOrganizerState.update { it.copy(isSaving = false) }
                    _toastMessage.tryEmit(if (ok) "Düzenlenmiş PDF kaydedildi (${res.pageCount} sayfa)" else "PDF kaydedilemedi.")
                }
                is PdfOrganizeSaveResult.Error -> {
                    _pdfOrganizerState.update { it.copy(isSaving = false, errorMessage = res.message) }
                }
            }
        }
    }

    // --- AI Plain-Language Turkish Explainer ---
    fun clearPlainLanguageState() {
        _plainLanguageState.value = PlainLanguageUiState()
    }

    fun selectPlainLanguageDomain(domain: PlainLanguageDomain) {
        val current = _plainLanguageState.value
        _plainLanguageState.value = current.copy(domain = domain)
        if (!current.isLoading && (current.sourcePreviewPath != null || current.extraOcrText.isNotBlank())) {
            rerunPlainLanguage()
        }
    }

    fun simplifyDocumentToPlainTurkish(doc: DocumentWithPages, page: PageEntity? = null) {
        val targetPage = page ?: doc.sortedPages.firstOrNull()
        val titleLower = doc.document.title.lowercase(java.util.Locale("tr", "TR"))
        val guessedDomain = when {
            doc.document.categoryKey == DocumentCategory.CONTRACT.key -> PlainLanguageDomain.LEGAL
            titleLower.contains("tahlil") || titleLower.contains("epikriz") || titleLower.contains("reçete") || titleLower.contains("hastane") || titleLower.contains("tıbbi") -> PlainLanguageDomain.MEDICAL
            doc.document.categoryKey == DocumentCategory.INVOICE.key || titleLower.contains("banka") || titleLower.contains("kredi") || titleLower.contains("ekstre") -> PlainLanguageDomain.FINANCE
            else -> PlainLanguageDomain.GENERAL
        }
        viewModelScope.launch {
            val context = getApplication<Application>()
            val readablePath = targetPage?.let {
                withContext(Dispatchers.IO) {
                    VaultSecurityManager.resolveReadablePath(context, it.processedPath)
                }
            }
            _plainLanguageState.value = PlainLanguageUiState(
                documentId = doc.document.id,
                documentTitle = doc.document.title,
                sourcePreviewPath = readablePath,
                extraOcrText = doc.document.extractedText,
                domain = guessedDomain,
                isLoading = true
            )
            executePlainLanguageAnalysis()
        }
    }

    fun simplifyUriToPlainTurkish(uri: Uri) {
        viewModelScope.launch {
            val currentDomain = _plainLanguageState.value.domain
            _plainLanguageState.value = PlainLanguageUiState(
                documentTitle = "Seçili Belge",
                domain = currentDomain,
                isLoading = true
            )
            val savedPath = saveUriToCompareTemp(uri, "plain_lang")
            if (savedPath == null) {
                _plainLanguageState.update {
                    it.copy(isLoading = false, errorMessage = "Görsel yüklenemedi. Lütfen başka bir fotoğraf seçin.")
                }
                return@launch
            }
            _plainLanguageState.update { it.copy(sourcePreviewPath = savedPath) }
            executePlainLanguageAnalysis()
        }
    }

    fun rerunPlainLanguage() {
        val current = _plainLanguageState.value
        if (current.isLoading) return
        if (current.sourcePreviewPath.isNullOrBlank() && current.extraOcrText.isBlank()) return
        viewModelScope.launch {
            _plainLanguageState.update { it.copy(isLoading = true, errorMessage = null) }
            executePlainLanguageAnalysis()
        }
    }

    private suspend fun executePlainLanguageAnalysis() {
        val snapshot = _plainLanguageState.value
        val bmp = withContext(Dispatchers.IO) {
            snapshot.sourcePreviewPath?.let { path ->
                DocumentImageProcessor.loadBitmapFromFile(path, 1536)
            }
        }
        val outcome = try {
            aiAnalyzer.simplifyToPlainTurkish(
                sourceBitmap = bmp,
                extraOcrText = snapshot.extraOcrText,
                documentTitle = snapshot.documentTitle,
                domain = snapshot.domain
            )
        } finally {
            bmp?.recycle()
        }
        when (outcome) {
            is AiPlainLanguageOutcome.Success -> {
                _plainLanguageState.update {
                    it.copy(isLoading = false, result = outcome.result, errorMessage = null)
                }
            }
            is AiPlainLanguageOutcome.Error -> {
                _plainLanguageState.update {
                    it.copy(isLoading = false, errorMessage = outcome.message)
                }
            }
        }
    }

    fun buildPlainLanguageText(): String {
        val s = _plainLanguageState.value
        val r = s.result ?: return ""
        return buildString {
            appendLine(r.title.ifBlank { s.documentTitle.ifBlank { "Sade Türkçe Özet" } })
            appendLine("Tür: ${s.domain.label}")
            appendLine()
            appendLine("ÖZET")
            appendLine(r.plainSummary)
            if (r.keyPoints.isNotEmpty()) {
                appendLine()
                appendLine("ÖNEMLİ NOKTALAR")
                r.keyPoints.forEach { appendLine("• $it") }
            }
            if (r.glossary.isNotEmpty()) {
                appendLine()
                appendLine("TERİMLER SÖZLÜĞÜ")
                r.glossary.forEach { appendLine("• ${it.term}: ${it.plainMeaning}") }
            }
            if (r.actionSteps.isNotEmpty()) {
                appendLine()
                appendLine("SONRAKİ ADIMLAR / SORULACAK SORULAR")
                r.actionSteps.forEachIndexed { idx, step -> appendLine("${idx + 1}. $step") }
            }
        }.trim()
    }

    fun sharePlainLanguageAsTxt() {
        val text = buildPlainLanguageText()
        if (text.isBlank()) return
        val context = getApplication<Application>()
        val title = _plainLanguageState.value.result?.title ?: "Sade_Ozet"
        viewModelScope.launch {
            try {
                val file = withContext(Dispatchers.IO) {
                    DocumentToolsUtils.saveTextFile(context, title, text)
                }
                PdfExporter.shareFile(context, file, "text/plain", "Sade Özeti Paylaş")
            } catch (e: Exception) {
                Log.e(TAG, "Share plain language text failed", e)
                _toastMessage.tryEmit("Dosya oluşturulamadı.")
            }
        }
    }

    // --- Audio Reader & AI Listening Summary ---
    fun clearAudioReaderState() {
        _audioReaderState.value = AudioReaderUiState()
    }

    fun openAudioReaderForDocument(doc: DocumentWithPages, page: PageEntity? = null) {
        val targetPage = page ?: doc.sortedPages.firstOrNull()
        viewModelScope.launch {
            val context = getApplication<Application>()
            val readablePath = targetPage?.let {
                withContext(Dispatchers.IO) {
                    VaultSecurityManager.resolveReadablePath(context, it.processedPath)
                }
            }
            _audioReaderState.value = AudioReaderUiState(
                documentId = doc.document.id,
                documentTitle = doc.document.title,
                sourcePreviewPath = readablePath,
                fullOcrText = doc.document.extractedText,
                isLoading = true
            )
            executeAudioSummaryGeneration()
        }
    }

    fun openAudioReaderForUri(uri: Uri) {
        viewModelScope.launch {
            _audioReaderState.value = AudioReaderUiState(
                documentTitle = "Seçili Belge",
                isLoading = true
            )
            val savedPath = saveUriToCompareTemp(uri, "audio_src")
            if (savedPath == null) {
                _audioReaderState.update {
                    it.copy(isLoading = false, errorMessage = "Görsel yüklenemedi. Lütfen başka bir fotoğraf seçin.")
                }
                return@launch
            }
            _audioReaderState.update { it.copy(sourcePreviewPath = savedPath) }
            executeAudioSummaryGeneration()
        }
    }

    fun regenerateAudioSummary() {
        val s = _audioReaderState.value
        if (s.isLoading) return
        if (s.sourcePreviewPath.isNullOrBlank() && s.fullOcrText.isBlank()) return
        viewModelScope.launch {
            _audioReaderState.update { it.copy(isLoading = true, errorMessage = null) }
            executeAudioSummaryGeneration()
        }
    }

    private suspend fun executeAudioSummaryGeneration() {
        val snapshot = _audioReaderState.value
        val bmp = withContext(Dispatchers.IO) {
            snapshot.sourcePreviewPath?.let { path ->
                DocumentImageProcessor.loadBitmapFromFile(path, 1536)
            }
        }
        val outcome = try {
            aiAnalyzer.generateAudioSummaryScript(
                sourceBitmap = bmp,
                extraOcrText = snapshot.fullOcrText,
                documentTitle = snapshot.documentTitle
            )
        } finally {
            bmp?.recycle()
        }
        when (outcome) {
            is AiAudioSummaryOutcome.Success -> {
                _audioReaderState.update {
                    it.copy(isLoading = false, summaryResult = outcome.result, errorMessage = null)
                }
            }
            is AiAudioSummaryOutcome.Error -> {
                _audioReaderState.update {
                    it.copy(isLoading = false, errorMessage = outcome.message)
                }
            }
        }
    }

    fun shareAudioReaderText(text: String) {
        if (text.isBlank()) return
        val context = getApplication<Application>()
        val title = _audioReaderState.value.documentTitle.ifBlank { "Sesli_Ozet" }
        viewModelScope.launch {
            try {
                val file = withContext(Dispatchers.IO) {
                    DocumentToolsUtils.saveTextFile(context, title, text)
                }
                PdfExporter.shareFile(context, file, "text/plain", "Sesli Özet Metnini Paylaş")
            } catch (e: Exception) {
                Log.e(TAG, "Share audio text failed", e)
                _toastMessage.tryEmit("Dosya oluşturulamadı.")
            }
        }
    }

    // --- PDF Size Compressor & Before/After Compare ---
    fun clearPdfCompressorState() {
        _pdfCompressorState.value = PdfCompressorUiState()
    }

    fun pickPdfToCompress(uri: Uri) {
        viewModelScope.launch {
            val context = getApplication<Application>()
            _pdfCompressorState.value = PdfCompressorUiState(isLoadingSource = true)
            when (val res = withContext(Dispatchers.IO) { PdfCompressorHelper.loadPdfFromUri(context, uri) }) {
                is PdfCompressLoadResult.Success -> {
                    _pdfCompressorState.value = PdfCompressorUiState(
                        sourcePdfPath = res.tempSourcePath,
                        sourceDisplayName = res.displayName,
                        originalSizeBytes = res.originalSizeBytes,
                        pageCount = res.pageCount,
                        beforePreviewPath = res.beforePreviewPath
                    )
                }
                is PdfCompressLoadResult.Error -> {
                    _pdfCompressorState.value = PdfCompressorUiState(errorMessage = res.message)
                }
            }
        }
    }

    fun openPdfCompressorForDocument(doc: DocumentWithPages) {
        val paths = doc.sortedPages.map { it.processedPath }
        if (paths.isEmpty()) {
            _toastMessage.tryEmit("Belgede sayfa bulunmuyor.")
            return
        }
        viewModelScope.launch {
            val context = getApplication<Application>()
            _pdfCompressorState.value = PdfCompressorUiState(isLoadingSource = true)
            val res = withContext(Dispatchers.IO) {
                try {
                    val readable = paths.map { VaultSecurityManager.resolveReadablePath(context, it) }
                    val generated = PdfExporter.generatePdf(
                        context = context,
                        title = doc.document.title,
                        imagePaths = readable,
                        options = PdfExportOptions(
                            pageSize = settings.value.pdfPageSize,
                            compression = PdfCompressionPreset.HIGH,
                            customQualityPercent = 92
                        )
                    )
                    PdfCompressorHelper.loadPdfFromFile(context, generated, "${doc.document.title}.pdf")
                } catch (e: Exception) {
                    Log.e(TAG, "openPdfCompressorForDocument failed", e)
                    PdfCompressLoadResult.Error("Belge PDF olarak hazırlanamadı.")
                }
            }
            when (res) {
                is PdfCompressLoadResult.Success -> {
                    _pdfCompressorState.value = PdfCompressorUiState(
                        sourcePdfPath = res.tempSourcePath,
                        sourceDisplayName = res.displayName,
                        originalSizeBytes = res.originalSizeBytes,
                        pageCount = res.pageCount,
                        beforePreviewPath = res.beforePreviewPath
                    )
                }
                is PdfCompressLoadResult.Error -> {
                    _pdfCompressorState.value = PdfCompressorUiState(errorMessage = res.message)
                }
            }
        }
    }

    fun selectCompressLevel(level: PdfCompressLevel) {
        _pdfCompressorState.update {
            it.copy(level = level, customJpegQuality = level.jpegQuality)
        }
    }

    fun toggleCompressGrayscale(enabled: Boolean) {
        _pdfCompressorState.update { it.copy(grayscale = enabled) }
    }

    fun updateCompressQuality(quality: Int) {
        _pdfCompressorState.update { it.copy(customJpegQuality = quality.coerceIn(25, 90)) }
    }

    fun runPdfCompression() {
        val s = _pdfCompressorState.value
        val src = s.sourcePdfPath ?: return
        if (s.isCompressing) return
        viewModelScope.launch {
            _pdfCompressorState.update { it.copy(isCompressing = true, errorMessage = null) }
            val context = getApplication<Application>()
            val res = withContext(Dispatchers.IO) {
                PdfCompressorHelper.compressPdf(
                    context = context,
                    sourcePdfPath = src,
                    baseName = s.sourceDisplayName,
                    level = s.level,
                    grayscale = s.grayscale,
                    customJpegQuality = s.customJpegQuality
                )
            }
            when (res) {
                is PdfCompressResult.Success -> {
                    _pdfCompressorState.update {
                        it.copy(
                            isCompressing = false,
                            compressedFile = res.outputFile,
                            compressedSizeBytes = res.compressedSizeBytes,
                            afterPreviewPath = res.afterPreviewPath,
                            errorMessage = null
                        )
                    }
                }
                is PdfCompressResult.Error -> {
                    _pdfCompressorState.update {
                        it.copy(isCompressing = false, errorMessage = res.message)
                    }
                }
            }
        }
    }

    fun shareCompressedPdf() {
        val file = _pdfCompressorState.value.compressedFile ?: return
        val context = getApplication<Application>()
        PdfSecurityHelper.sharePdfFile(context, file, "Küçültülmüş PDF Paylaş")
    }

    fun saveCompressedPdfToUri(targetUri: Uri) {
        val file = _pdfCompressorState.value.compressedFile ?: return
        viewModelScope.launch {
            val context = getApplication<Application>()
            val ok = withContext(Dispatchers.IO) {
                PdfSecurityHelper.copyPdfToUri(context, file, targetUri)
            }
            _toastMessage.tryEmit(if (ok) "Küçültülmüş PDF kaydedildi." else "PDF kaydedilemedi.")
        }
    }

    // --- Per-Document Checklist / Action Items ---
    fun addChecklistItem(docId: Long, text: String) {
        checklistStore.addItem(docId, text)
    }

    fun toggleChecklistItem(docId: Long, itemId: String) {
        checklistStore.toggleItem(docId, itemId)
    }

    fun deleteChecklistItem(docId: Long, itemId: String) {
        checklistStore.deleteItem(docId, itemId)
    }

    fun clearCompletedChecklist(docId: Long) {
        checklistStore.clearCompleted(docId)
    }

    fun extractChecklistItemsWithAi(doc: DocumentWithPages, page: PageEntity? = null) {
        if (_isExtractingChecklist.value) return
        val targetPage = page ?: doc.sortedPages.firstOrNull()
        viewModelScope.launch {
            _isExtractingChecklist.value = true
            val context = getApplication<Application>()
            val bmp = targetPage?.let { p ->
                withContext(Dispatchers.IO) {
                    val path = VaultSecurityManager.resolveReadablePath(context, p.processedPath)
                    DocumentImageProcessor.loadBitmapFromFile(path, 1536)
                }
            }
            val outcome = try {
                aiAnalyzer.extractChecklistItems(
                    sourceBitmap = bmp,
                    extraOcrText = doc.document.extractedText,
                    documentTitle = doc.document.title
                )
            } finally {
                bmp?.recycle()
            }
            _isExtractingChecklist.value = false
            when (outcome) {
                is AiChecklistExtractOutcome.Success -> {
                    val added = checklistStore.addItemsBatch(doc.document.id, outcome.items)
                    _toastMessage.tryEmit(
                        if (added > 0) "$added yapılacak madde eklendi" else "Tüm maddeler zaten listede"
                    )
                }
                is AiChecklistExtractOutcome.Error -> {
                    _toastMessage.tryEmit(outcome.message)
                }
            }
        }
    }

    // --- AI Key Entities Extractor ---
    fun clearKeyEntitiesState() {
        _keyEntitiesState.value = KeyEntitiesUiState()
    }

    fun extractKeyEntitiesForDocument(doc: DocumentWithPages, page: PageEntity? = null) {
        val targetPage = page ?: doc.sortedPages.firstOrNull()
        viewModelScope.launch {
            val context = getApplication<Application>()
            val readablePath = targetPage?.let {
                withContext(Dispatchers.IO) {
                    VaultSecurityManager.resolveReadablePath(context, it.processedPath)
                }
            }
            _keyEntitiesState.value = KeyEntitiesUiState(
                documentId = doc.document.id,
                documentTitle = doc.document.title,
                sourcePreviewPath = readablePath,
                extraOcrText = doc.document.extractedText,
                isLoading = true
            )
            executeKeyEntitiesExtraction()
        }
    }

    fun extractKeyEntitiesForUri(uri: Uri) {
        viewModelScope.launch {
            _keyEntitiesState.value = KeyEntitiesUiState(
                documentTitle = "Seçili Belge",
                isLoading = true
            )
            val savedPath = saveUriToCompareTemp(uri, "entities_src")
            if (savedPath == null) {
                _keyEntitiesState.update {
                    it.copy(isLoading = false, errorMessage = "Görsel yüklenemedi. Lütfen başka bir fotoğraf seçin.")
                }
                return@launch
            }
            _keyEntitiesState.update { it.copy(sourcePreviewPath = savedPath) }
            executeKeyEntitiesExtraction()
        }
    }

    fun rerunKeyEntitiesExtraction() {
        val s = _keyEntitiesState.value
        if (s.isLoading) return
        if (s.sourcePreviewPath.isNullOrBlank() && s.extraOcrText.isBlank()) return
        viewModelScope.launch {
            _keyEntitiesState.update { it.copy(isLoading = true, errorMessage = null) }
            executeKeyEntitiesExtraction()
        }
    }

    private suspend fun executeKeyEntitiesExtraction() {
        val snapshot = _keyEntitiesState.value
        val bmp = withContext(Dispatchers.IO) {
            snapshot.sourcePreviewPath?.let { path ->
                DocumentImageProcessor.loadBitmapFromFile(path, 1536)
            }
        }
        val outcome = try {
            aiAnalyzer.extractKeyEntities(
                sourceBitmap = bmp,
                extraOcrText = snapshot.extraOcrText,
                documentTitle = snapshot.documentTitle
            )
        } finally {
            bmp?.recycle()
        }
        when (outcome) {
            is AiKeyEntitiesOutcome.Success -> {
                _keyEntitiesState.update {
                    it.copy(isLoading = false, result = outcome.result, errorMessage = null)
                }
            }
            is AiKeyEntitiesOutcome.Error -> {
                _keyEntitiesState.update {
                    it.copy(isLoading = false, errorMessage = outcome.message)
                }
            }
        }
    }

    fun buildKeyEntitiesText(): String {
        val s = _keyEntitiesState.value
        val r = s.result ?: return ""
        return buildString {
            appendLine(r.title.ifBlank { s.documentTitle.ifBlank { "Önemli Bilgiler" } })
            if (r.amounts.isNotEmpty()) {
                appendLine()
                appendLine("TUTARLAR")
                r.amounts.forEach { appendLine("• ${if (it.context.isNotBlank()) "${it.context}: " else ""}${it.value}") }
            }
            if (r.dates.isNotEmpty()) {
                appendLine()
                appendLine("TARİHLER")
                r.dates.forEach { appendLine("• ${if (it.context.isNotBlank()) "${it.context}: " else ""}${it.value}") }
            }
            if (r.people.isNotEmpty()) {
                appendLine()
                appendLine("KİŞİLER")
                r.people.forEach { appendLine("• $it") }
            }
            if (r.organizations.isNotEmpty()) {
                appendLine()
                appendLine("KURUMLAR / FİRMALAR")
                r.organizations.forEach { appendLine("• $it") }
            }
            if (r.identifiers.isNotEmpty()) {
                appendLine()
                appendLine("NUMARA, IBAN & İLETİŞİM")
                r.identifiers.forEach { appendLine("• ${if (it.context.isNotBlank()) "${it.context}: " else ""}${it.value}") }
            }
            if (r.locations.isNotEmpty()) {
                appendLine()
                appendLine("ADRES & KONUM")
                r.locations.forEach { appendLine("• $it") }
            }
        }.trim()
    }

    fun shareKeyEntitiesAsTxt() {
        val text = buildKeyEntitiesText()
        if (text.isBlank()) return
        val context = getApplication<Application>()
        val title = _keyEntitiesState.value.result?.title ?: "Onemli_Bilgiler"
        viewModelScope.launch {
            try {
                val file = withContext(Dispatchers.IO) {
                    DocumentToolsUtils.saveTextFile(context, title, text)
                }
                PdfExporter.shareFile(context, file, "text/plain", "Önemli Bilgileri Paylaş")
            } catch (e: Exception) {
                Log.e(TAG, "Share key entities failed", e)
                _toastMessage.tryEmit("Dosya oluşturulamadı.")
            }
        }
    }

    // --- ZIP Archive Export ---
    fun clearZipExportState() {
        _zipExportState.value = ZipExportUiState()
    }

    fun createZipArchive(
        docs: List<DocumentWithPages>,
        archiveName: String,
        includePdf: Boolean,
        includeTxt: Boolean,
        includeCsv: Boolean
    ) {
        if (_zipExportState.value.isExporting) return
        viewModelScope.launch {
            _zipExportState.value = ZipExportUiState(
                isExporting = true,
                progressCurrent = 0,
                progressTotal = docs.size
            )
            val context = getApplication<Application>()
            val result = withContext(Dispatchers.IO) {
                ZipArchiveExporter.createArchive(
                    context = context,
                    documents = docs,
                    archiveName = archiveName,
                    includePdf = includePdf,
                    includeTxt = includeTxt,
                    includeIndexCsv = includeCsv,
                    pageSize = settings.value.pdfPageSize,
                    onProgress = { curr, total, label ->
                        _zipExportState.update {
                            it.copy(
                                progressCurrent = curr,
                                progressTotal = total,
                                currentDocTitle = label
                            )
                        }
                    }
                )
            }
            when (result) {
                is ZipExportResult.Success -> {
                    _zipExportState.value = ZipExportUiState(
                        isExporting = false,
                        zipFile = result.zipFile,
                        zipSizeBytes = result.sizeBytes,
                        exportedDocCount = result.documentCount,
                        entryCount = result.entryCount
                    )
                }
                is ZipExportResult.Error -> {
                    _zipExportState.value = ZipExportUiState(
                        isExporting = false,
                        errorMessage = result.message
                    )
                }
            }
        }
    }

    fun shareZipArchive() {
        val zipFile = _zipExportState.value.zipFile ?: return
        val context = getApplication<Application>()
        PdfExporter.shareFile(context, zipFile, "application/zip", "ZIP Arşivini Paylaş")
    }

    fun saveZipArchiveToUri(targetUri: Uri) {
        val zipFile = _zipExportState.value.zipFile ?: return
        viewModelScope.launch {
            val context = getApplication<Application>()
            val ok = withContext(Dispatchers.IO) {
                ZipArchiveExporter.copyZipToUri(context, zipFile, targetUri)
            }
            _toastMessage.tryEmit(if (ok) "ZIP arşivi kaydedildi." else "ZIP arşivi kaydedilemedi.")
        }
    }

    // --- Document Workflow Status Labels ---
    fun setDocumentWorkflowStatus(docId: Long, status: DocumentWorkflowStatus) {
        statusStore.setStatus(docId, status)
        val msg = if (status == DocumentWorkflowStatus.NONE) {
            "Durum etiketi kaldırıldı."
        } else {
            "Durum güncellendi: ${status.label}"
        }
        _toastMessage.tryEmit(msg)
    }

    fun batchUpdateWorkflowStatus(documentIds: Set<Long>, status: DocumentWorkflowStatus) {
        if (documentIds.isEmpty()) return
        statusStore.setStatusBatch(documentIds, status)
        val msg = if (status == DocumentWorkflowStatus.NONE) {
            "${documentIds.size} belgenin durum etiketi kaldırıldı"
        } else {
            "${documentIds.size} belge \"${status.label}\" olarak işaretlendi"
        }
        _toastMessage.tryEmit(msg)
    }



    // --- AI Quick WhatsApp / Email / Short Note Summary ---
    fun clearQuickMessageState() {
        _quickMessageState.value = QuickMessageUiState()
    }

    fun openQuickMessageForDocument(doc: DocumentWithPages, page: PageEntity? = null) {
        val targetPage = page ?: doc.sortedPages.firstOrNull()
        viewModelScope.launch {
            val context = getApplication<Application>()
            val readablePath = targetPage?.let {
                withContext(Dispatchers.IO) {
                    VaultSecurityManager.resolveReadablePath(context, it.processedPath)
                }
            }
            _quickMessageState.value = QuickMessageUiState(
                documentId = doc.document.id,
                documentTitle = doc.document.title,
                sourcePreviewPath = readablePath,
                extraOcrText = doc.document.extractedText
            )
        }
    }

    fun openQuickMessageForUri(uri: Uri) {
        viewModelScope.launch {
            val savedPath = saveUriToCompareTemp(uri, "quick_msg_src")
            if (savedPath == null) {
                _quickMessageState.update {
                    it.copy(errorMessage = "Görsel yüklenemedi. Lütfen başka bir fotoğraf seçin.")
                }
                return@launch
            }
            _quickMessageState.update {
                it.copy(
                    documentId = null,
                    documentTitle = it.documentTitle.ifBlank { "Seçilen Görsel" },
                    sourcePreviewPath = savedPath,
                    extraOcrText = "",
                    result = null,
                    errorMessage = null
                )
            }
        }
    }

    fun updateQuickMessageChannel(channel: QuickMessageChannel) {
        _quickMessageState.update { it.copy(channel = channel) }
    }

    fun updateQuickMessageTone(tone: QuickMessageTone) {
        _quickMessageState.update { it.copy(tone = tone) }
    }

    fun updateQuickMessageExtraNote(note: String) {
        _quickMessageState.update { it.copy(extraNote = note) }
    }

    fun generateQuickMessageNow() {
        val snapshot = _quickMessageState.value
        if (snapshot.isLoading) return
        if (snapshot.sourcePreviewPath.isNullOrBlank() && snapshot.extraOcrText.isBlank() && snapshot.extraNote.isBlank()) {
            _quickMessageState.update { it.copy(errorMessage = "Lütfen bir belge, görsel veya kısa not ekleyin.") }
            return
        }
        viewModelScope.launch {
            _quickMessageState.update { it.copy(isLoading = true, errorMessage = null) }
            val bmp = withContext(Dispatchers.IO) {
                snapshot.sourcePreviewPath?.let { path ->
                    DocumentImageProcessor.loadBitmapFromFile(path, 1536)
                }
            }
            val outcome = try {
                aiAnalyzer.generateQuickMessage(
                    sourceBitmap = bmp,
                    extraOcrText = snapshot.extraOcrText,
                    documentTitle = snapshot.documentTitle,
                    channel = snapshot.channel,
                    tone = snapshot.tone,
                    extraNote = snapshot.extraNote
                )
            } finally {
                bmp?.recycle()
            }
            when (outcome) {
                is AiQuickMessageOutcome.Success -> {
                    _quickMessageState.update {
                        it.copy(isLoading = false, result = outcome.result, errorMessage = null)
                    }
                }
                is AiQuickMessageOutcome.Error -> {
                    _quickMessageState.update {
                        it.copy(isLoading = false, errorMessage = outcome.message)
                    }
                }
            }
        }
    }

    fun shareQuickMessage(subject: String, body: String, asEmail: Boolean) {
        val context = getApplication<Application>()
        val trimmedBody = body.trim()
        if (trimmedBody.isEmpty()) return
        val intent = if (asEmail) {
            Intent(Intent.ACTION_SEND).apply {
                type = "message/rfc822"
                putExtra(Intent.EXTRA_SUBJECT, subject.trim())
                putExtra(Intent.EXTRA_TEXT, trimmedBody)
            }
        } else {
            Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                if (subject.isNotBlank()) putExtra(Intent.EXTRA_SUBJECT, subject.trim())
                putExtra(Intent.EXTRA_TEXT, trimmedBody)
            }
        }
        val chooserTitle = if (asEmail) "E-posta ile Gönder" else "Mesaj Özetini Paylaş"
        val chooser = Intent.createChooser(intent, chooserTitle).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching {
            context.startActivity(chooser)
        }.onFailure {
            val fallback = Intent.createChooser(
                Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_SUBJECT, subject.trim())
                    putExtra(Intent.EXTRA_TEXT, trimmedBody)
                },
                chooserTitle
            ).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
            runCatching { context.startActivity(fallback) }
        }
    }

    // --- External Multi-PDF Merger ---
    fun clearExternalPdfMergeState() {
        _externalPdfMergeState.value = ExternalPdfMergeUiState()
    }

    fun addExternalPdfsToMerge(uris: List<Uri>) {
        if (uris.isEmpty()) return
        viewModelScope.launch {
            _externalPdfMergeState.update { it.copy(isImporting = true, errorMessage = null, mergedFile = null) }
            val context = getApplication<Application>()
            val (added, errors) = withContext(Dispatchers.IO) {
                ExternalPdfMergerHelper.importPdfItems(context, uris)
            }
            _externalPdfMergeState.update { state ->
                state.copy(
                    items = state.items + added,
                    isImporting = false,
                    errorMessage = errors.takeIf { it.isNotEmpty() }?.joinToString("\n")
                )
            }
            if (added.isNotEmpty()) {
                _toastMessage.tryEmit("${added.size} PDF listeye eklendi.")
            }
        }
    }

    fun moveExternalPdfItemUp(index: Int) {
        _externalPdfMergeState.update { state ->
            if (index <= 0 || index >= state.items.size) return@update state
            val list = state.items.toMutableList()
            val item = list.removeAt(index)
            list.add(index - 1, item)
            state.copy(items = list, mergedFile = null)
        }
    }

    fun moveExternalPdfItemDown(index: Int) {
        _externalPdfMergeState.update { state ->
            if (index < 0 || index >= state.items.lastIndex) return@update state
            val list = state.items.toMutableList()
            val item = list.removeAt(index)
            list.add(index + 1, item)
            state.copy(items = list, mergedFile = null)
        }
    }

    fun removeExternalPdfItem(id: String) {
        _externalPdfMergeState.update { state ->
            state.copy(
                items = state.items.filterNot { it.id == id },
                mergedFile = null
            )
        }
    }

    fun updateExternalPdfOutputName(name: String) {
        _externalPdfMergeState.update { it.copy(outputName = name) }
    }

    fun runExternalPdfMerge() {
        val snapshot = _externalPdfMergeState.value
        if (snapshot.isMerging || snapshot.items.size < 2) return
        viewModelScope.launch {
            _externalPdfMergeState.update { it.copy(isMerging = true, errorMessage = null, mergedFile = null) }
            val context = getApplication<Application>()
            val result = withContext(Dispatchers.IO) {
                ExternalPdfMergerHelper.mergeItems(context, snapshot.items, snapshot.outputName)
            }
            when (result) {
                is ExternalPdfMergeResult.Success -> {
                    _externalPdfMergeState.update {
                        it.copy(
                            isMerging = false,
                            mergedFile = result.outputFile,
                            mergedPageCount = result.totalPages,
                            mergedSizeBytes = result.sizeBytes,
                            errorMessage = null
                        )
                    }
                }
                is ExternalPdfMergeResult.Error -> {
                    _externalPdfMergeState.update {
                        it.copy(isMerging = false, errorMessage = result.message)
                    }
                }
            }
        }
    }

    fun shareMergedExternalPdf() {
        val file = _externalPdfMergeState.value.mergedFile ?: return
        PdfSecurityHelper.sharePdfFile(getApplication(), file, "Birleştirilmiş PDF Paylaş")
    }

    fun saveMergedExternalPdfToUri(targetUri: Uri) {
        val file = _externalPdfMergeState.value.mergedFile ?: return
        viewModelScope.launch {
            val ok = withContext(Dispatchers.IO) {
                PdfSecurityHelper.copyPdfToUri(getApplication(), file, targetUri)
            }
            _toastMessage.tryEmit(if (ok) "Birleştirilmiş PDF kaydedildi." else "PDF kaydedilemedi.")
        }
    }

    // --- AI Meeting Minutes & Action Items ---
    fun clearMeetingMinutesState() {
        _meetingMinutesState.value = MeetingMinutesUiState()
    }

    fun openMeetingMinutesForDocument(doc: DocumentWithPages, page: PageEntity? = null) {
        val targetPage = page ?: doc.sortedPages.firstOrNull()
        viewModelScope.launch {
            val context = getApplication<Application>()
            val readablePath = targetPage?.let {
                withContext(Dispatchers.IO) {
                    VaultSecurityManager.resolveReadablePath(context, it.processedPath)
                }
            }
            _meetingMinutesState.value = MeetingMinutesUiState(
                documentId = doc.document.id,
                documentTitle = doc.document.title,
                sourcePreviewPath = readablePath,
                extraText = doc.document.extractedText
            )
        }
    }

    fun openMeetingMinutesForUri(uri: Uri) {
        viewModelScope.launch {
            val savedPath = saveUriToCompareTemp(uri, "meeting_src")
            if (savedPath == null) {
                _meetingMinutesState.update {
                    it.copy(errorMessage = "Görsel yüklenemedi. Lütfen başka bir fotoğraf seçin.")
                }
                return@launch
            }
            _meetingMinutesState.update {
                it.copy(
                    documentId = null,
                    documentTitle = it.documentTitle.ifBlank { "Toplantı Notu" },
                    sourcePreviewPath = savedPath,
                    result = null,
                    errorMessage = null
                )
            }
        }
    }

    fun updateMeetingMinutesExtraText(text: String) {
        _meetingMinutesState.update { it.copy(extraText = text) }
    }

    fun generateMeetingMinutesNow() {
        val snapshot = _meetingMinutesState.value
        if (snapshot.isLoading) return
        if (snapshot.sourcePreviewPath.isNullOrBlank() && snapshot.extraText.isBlank()) {
            _meetingMinutesState.update { it.copy(errorMessage = "Lütfen bir görsel seçin veya toplantı notu yazın.") }
            return
        }
        viewModelScope.launch {
            _meetingMinutesState.update { it.copy(isLoading = true, errorMessage = null) }
            val bmp = withContext(Dispatchers.IO) {
                snapshot.sourcePreviewPath?.let { path ->
                    DocumentImageProcessor.loadBitmapFromFile(path, 1536)
                }
            }
            val outcome = try {
                aiAnalyzer.extractMeetingMinutes(
                    sourceBitmap = bmp,
                    extraText = snapshot.extraText,
                    documentTitle = snapshot.documentTitle
                )
            } finally {
                bmp?.recycle()
            }
            when (outcome) {
                is AiMeetingMinutesOutcome.Success -> {
                    _meetingMinutesState.update {
                        it.copy(isLoading = false, result = outcome.result, errorMessage = null)
                    }
                }
                is AiMeetingMinutesOutcome.Error -> {
                    _meetingMinutesState.update {
                        it.copy(isLoading = false, errorMessage = outcome.message)
                    }
                }
            }
        }
    }

    fun addMeetingActionsToChecklist() {
        val snapshot = _meetingMinutesState.value
        val docId = snapshot.documentId ?: return
        val actions = snapshot.result?.actionItems.orEmpty()
        if (actions.isEmpty()) return
        actions.forEach { item ->
            val label = buildString {
                append(item.task)
                if (item.owner.isNotBlank()) append(" (${item.owner})")
                if (item.dueDate.isNotBlank()) append(" - ${item.dueDate}")
            }
            checklistStore.addItem(docId, label)
        }
        _toastMessage.tryEmit("${actions.size} görev kontrol listesine eklendi.")
    }

    fun buildMeetingMinutesText(): String {
        val r = _meetingMinutesState.value.result ?: return ""
        return buildString {
            appendLine(r.title)
            if (r.summary.isNotBlank()) {
                appendLine()
                appendLine(r.summary)
            }
            if (r.nextMeetingDate.isNotBlank()) {
                appendLine()
                appendLine("Sonraki Toplantı: ${r.nextMeetingDate}")
            }
            if (r.attendees.isNotEmpty()) {
                appendLine()
                appendLine("KATILIMCILAR: ${r.attendees.joinToString(", ")}")
            }
            if (r.decisions.isNotEmpty()) {
                appendLine()
                appendLine("ALINAN KARARLAR")
                r.decisions.forEach { appendLine("• $it") }
            }
            if (r.actionItems.isNotEmpty()) {
                appendLine()
                appendLine("YAPILACAK GÖREVLER")
                r.actionItems.forEach { a ->
                    val meta = listOfNotNull(
                        a.owner.takeIf { it.isNotBlank() },
                        a.dueDate.takeIf { it.isNotBlank() }
                    ).joinToString(" • ")
                    appendLine(if (meta.isNotBlank()) "☐ ${a.task} ($meta)" else "☐ ${a.task}")
                }
            }
        }.trim()
    }

    fun shareMeetingMinutesAsTxt() {
        val text = buildMeetingMinutesText()
        if (text.isBlank()) return
        val context = getApplication<Application>()
        val title = _meetingMinutesState.value.result?.title ?: "Toplanti_Ozeti"
        viewModelScope.launch {
            try {
                val file = withContext(Dispatchers.IO) {
                    DocumentToolsUtils.saveTextFile(context, title, text)
                }
                PdfExporter.shareFile(context, file, "text/plain", "Toplantı Özetini Paylaş")
            } catch (e: Exception) {
                Log.e(TAG, "Share meeting minutes failed", e)
                _toastMessage.tryEmit("Dosya oluşturulamadı.")
            }
        }
    }

    // --- External PDF Splitter / Page Range Extractor ---
    fun clearExternalPdfSplitState() {
        _externalPdfSplitState.value = ExternalPdfSplitUiState()
    }

    fun loadExternalPdfForSplit(uri: Uri) {
        viewModelScope.launch {
            _externalPdfSplitState.update { it.copy(isLoadingSource = true, errorMessage = null, outputFile = null) }
            val context = getApplication<Application>()
            val result = withContext(Dispatchers.IO) {
                ExternalPdfSplitterHelper.loadPdf(context, uri)
            }
            when (result) {
                is PdfSplitLoadResult.Success -> {
                    val baseName = result.displayName.removeSuffix(".pdf").removeSuffix(".PDF")
                        .ifBlank { "Bolunmus_PDF" }
                    _externalPdfSplitState.value = ExternalPdfSplitUiState(
                        sourcePdfPath = result.tempPdfPath,
                        displayName = result.displayName,
                        pageCount = result.pageCount,
                        sourceSizeBytes = result.sizeBytes,
                        rangeSpec = "1-${minOf(3, result.pageCount)}",
                        outputName = "${baseName}_parca"
                    )
                }
                is PdfSplitLoadResult.Error -> {
                    _externalPdfSplitState.update {
                        it.copy(isLoadingSource = false, errorMessage = result.message)
                    }
                }
            }
        }
    }

    fun updateExternalPdfSplitMode(mode: PdfSplitMode) {
        _externalPdfSplitState.update { it.copy(mode = mode, outputFile = null, errorMessage = null) }
    }

    fun updateExternalPdfSplitRange(range: String) {
        _externalPdfSplitState.update { it.copy(rangeSpec = range, outputFile = null) }
    }

    fun updateExternalPdfSplitPagesPerPart(pages: Int) {
        _externalPdfSplitState.update { it.copy(pagesPerPart = pages.coerceAtLeast(1), outputFile = null) }
    }

    fun updateExternalPdfSplitOutputName(name: String) {
        _externalPdfSplitState.update { it.copy(outputName = name) }
    }

    fun runExternalPdfSplit() {
        val snapshot = _externalPdfSplitState.value
        val srcPath = snapshot.sourcePdfPath ?: return
        if (snapshot.isSplitting) return
        viewModelScope.launch {
            _externalPdfSplitState.update { it.copy(isSplitting = true, errorMessage = null, outputFile = null) }
            val context = getApplication<Application>()
            val result = withContext(Dispatchers.IO) {
                when (snapshot.mode) {
                    PdfSplitMode.PAGE_RANGE -> ExternalPdfSplitterHelper.extractPageRange(
                        context = context,
                        sourcePdfPath = srcPath,
                        rangeSpec = snapshot.rangeSpec,
                        totalPages = snapshot.pageCount,
                        outputName = snapshot.outputName
                    )
                    PdfSplitMode.EVERY_N_PAGES -> ExternalPdfSplitterHelper.splitEveryNPages(
                        context = context,
                        sourcePdfPath = srcPath,
                        pagesPerPart = snapshot.pagesPerPart,
                        outputName = snapshot.outputName
                    )
                }
            }
            when (result) {
                is PdfSplitOutputResult.Success -> {
                    _externalPdfSplitState.update {
                        it.copy(
                            isSplitting = false,
                            outputFile = result.outputFile,
                            outputIsZip = result.isZip,
                            outputMimeType = result.mimeType,
                            outputPartCount = result.partCount,
                            outputPageCount = result.extractedPageCount,
                            outputSizeBytes = result.sizeBytes,
                            errorMessage = null
                        )
                    }
                }
                is PdfSplitOutputResult.Error -> {
                    _externalPdfSplitState.update {
                        it.copy(isSplitting = false, errorMessage = result.message)
                    }
                }
            }
        }
    }

    fun shareExternalPdfSplitOutput() {
        val s = _externalPdfSplitState.value
        val file = s.outputFile ?: return
        val context = getApplication<Application>()
        if (s.outputIsZip) {
            PdfExporter.shareFile(context, file, "application/zip", "Bölünmüş PDF Parçalarını Paylaş")
        } else {
            PdfSecurityHelper.sharePdfFile(context, file, "Çıkarılan PDF'i Paylaş")
        }
    }

    fun saveExternalPdfSplitOutputToUri(targetUri: Uri) {
        val s = _externalPdfSplitState.value
        val file = s.outputFile ?: return
        viewModelScope.launch {
            val context = getApplication<Application>()
            val ok = withContext(Dispatchers.IO) {
                if (s.outputIsZip) ZipArchiveExporter.copyZipToUri(context, file, targetUri)
                else PdfSecurityHelper.copyPdfToUri(context, file, targetUri)
            }
            _toastMessage.tryEmit(if (ok) "Dosya başarıyla kaydedildi." else "Dosya kaydedilemedi.")
        }
    }

    // --- AI Warranty & Consumer Rights Guide ---
    fun clearWarrantyGuideState() {
        _warrantyGuideState.value = WarrantyGuideUiState()
    }

    fun openWarrantyGuideForDocument(doc: DocumentWithPages, page: PageEntity? = null) {
        val targetPage = page ?: doc.sortedPages.firstOrNull()
        viewModelScope.launch {
            val context = getApplication<Application>()
            val readablePath = targetPage?.let {
                withContext(Dispatchers.IO) {
                    VaultSecurityManager.resolveReadablePath(context, it.processedPath)
                }
            }
            _warrantyGuideState.value = WarrantyGuideUiState(
                documentId = doc.document.id,
                documentTitle = doc.document.title,
                sourcePreviewPath = readablePath,
                extraText = doc.document.extractedText
            )
        }
    }

    fun openWarrantyGuideForUri(uri: Uri) {
        viewModelScope.launch {
            val savedPath = saveUriToCompareTemp(uri, "warranty_src")
            if (savedPath == null) {
                _warrantyGuideState.update {
                    it.copy(errorMessage = "Görsel yüklenemedi. Lütfen başka bir fotoğraf seçin.")
                }
                return@launch
            }
            _warrantyGuideState.update {
                it.copy(
                    documentId = null,
                    documentTitle = it.documentTitle.ifBlank { "Fatura / Garanti" },
                    sourcePreviewPath = savedPath,
                    extraText = "",
                    result = null,
                    errorMessage = null
                )
            }
        }
    }

    fun runWarrantyGuideAnalysis() {
        val snapshot = _warrantyGuideState.value
        if (snapshot.isLoading) return
        if (snapshot.sourcePreviewPath.isNullOrBlank() && snapshot.extraText.isBlank()) {
            _warrantyGuideState.update { it.copy(errorMessage = "Lütfen bir fatura veya garanti belgesi seçin.") }
            return
        }
        viewModelScope.launch {
            _warrantyGuideState.update { it.copy(isLoading = true, errorMessage = null) }
            val bmp = withContext(Dispatchers.IO) {
                snapshot.sourcePreviewPath?.let { path ->
                    DocumentImageProcessor.loadBitmapFromFile(path, 1536)
                }
            }
            val outcome = try {
                aiAnalyzer.analyzeWarrantyAndRights(
                    sourceBitmap = bmp,
                    extraText = snapshot.extraText,
                    documentTitle = snapshot.documentTitle
                )
            } finally {
                bmp?.recycle()
            }
            when (outcome) {
                is AiWarrantyGuideOutcome.Success -> {
                    _warrantyGuideState.update {
                        it.copy(isLoading = false, result = outcome.result, errorMessage = null)
                    }
                }
                is AiWarrantyGuideOutcome.Error -> {
                    _warrantyGuideState.update {
                        it.copy(isLoading = false, errorMessage = outcome.message)
                    }
                }
            }
        }
    }

    fun buildWarrantyGuideText(): String {
        val r = _warrantyGuideState.value.result ?: return ""
        return buildString {
            appendLine("GARANTİ & İADE REHBERİ: ${r.productName}")
            if (r.brandOrSeller.isNotBlank()) appendLine("Marka / Satıcı: ${r.brandOrSeller}")
            if (r.purchaseDate.isNotBlank()) appendLine("Satın Alma Tarihi: ${r.purchaseDate}")
            if (r.warrantyDuration.isNotBlank()) appendLine("Garanti Süresi: ${r.warrantyDuration}")
            if (r.warrantyEndDate.isNotBlank()) appendLine("Tahmini Bitiş: ${r.warrantyEndDate}")
            if (r.serialOrInvoiceNo.isNotBlank()) appendLine("Seri / Fatura No: ${r.serialOrInvoiceNo}")
            if (r.contactInfo.isNotBlank()) appendLine("İletişim: ${r.contactInfo}")
            if (r.returnRights.isNotBlank()) {
                appendLine()
                appendLine("İADE & TÜKETİCİ HAKLARI")
                appendLine(r.returnRights)
            }
            if (r.serviceSteps.isNotEmpty()) {
                appendLine()
                appendLine("SERVİS & BAŞVURU ADIMLARI")
                r.serviceSteps.forEachIndexed { idx, s -> appendLine("${idx + 1}. $s") }
            }
            if (r.coverageExclusions.isNotEmpty()) {
                appendLine()
                appendLine("GARANTİ DIŞI DURUMLAR")
                r.coverageExclusions.forEach { appendLine("• $it") }
            }
            if (r.recommendedAction.isNotBlank()) {
                appendLine()
                appendLine("Öneri: ${r.recommendedAction}")
            }
        }.trim()
    }

    fun shareWarrantyGuideAsTxt() {
        val text = buildWarrantyGuideText()
        if (text.isBlank()) return
        val context = getApplication<Application>()
        val title = _warrantyGuideState.value.result?.productName ?: "Garanti_Rehberi"
        viewModelScope.launch {
            try {
                val file = withContext(Dispatchers.IO) {
                    DocumentToolsUtils.saveTextFile(context, title, text)
                }
                PdfExporter.shareFile(context, file, "text/plain", "Garanti Rehberini Paylaş")
            } catch (e: Exception) {
                Log.e(TAG, "Share warranty guide failed", e)
                _toastMessage.tryEmit("Dosya oluşturulamadı.")
            }
        }
    }

    // --- QR Code Archive Label Generator ---
    fun clearQrLabelState() {
        val date = SimpleDateFormat("dd.MM.yyyy", Locale("tr", "TR")).format(Date())
        _qrLabelState.value = QrLabelUiState(
            title = "Yeni Arşiv Klasörü",
            archiveCode = "ARS-${SimpleDateFormat("yyyyMMdd", Locale.US).format(Date())}",
            categoryLabel = "Arşiv",
            dateText = date
        )
    }

    fun openQrLabelForDocument(doc: DocumentWithPages) {
        val status = statusStore.statusFor(doc.document.id)
        val cat = DocumentCategory.fromKey(doc.document.categoryKey)
        val dateStr = SimpleDateFormat("dd.MM.yyyy", Locale("tr", "TR")).format(Date(doc.document.createdAt))
        val prefix = cat.key.take(3).uppercase(Locale.US)
        _qrLabelState.value = QrLabelUiState(
            documentId = doc.document.id,
            title = doc.document.title,
            archiveCode = "$prefix-${doc.document.id.toString().padStart(4, '0')}",
            categoryLabel = cat.label,
            statusLabel = if (status != DocumentWorkflowStatus.NONE) status.label else "",
            statusColorArgb = status.colorArgb,
            dateText = dateStr,
            pageCount = doc.pages.size,
            note = doc.document.receiptMerchant.takeIf { it.isNotBlank() }?.let { "Firma: $it" } ?: ""
        )
    }

    fun updateQrLabelTitle(title: String) = _qrLabelState.update { it.copy(title = title) }
    fun updateQrLabelCode(code: String) = _qrLabelState.update { it.copy(archiveCode = code) }
    fun updateQrLabelLocation(loc: String) = _qrLabelState.update { it.copy(shelfLocation = loc) }
    fun updateQrLabelNote(note: String) = _qrLabelState.update { it.copy(note = note) }

    private fun buildCurrentQrLabelData(): QrArchiveLabelData {
        val s = _qrLabelState.value
        val payload = buildString {
            appendLine("DOCSCANNER ARŞİV")
            appendLine("Kod: ${s.archiveCode.ifBlank { "-" }}")
            appendLine("Belge: ${s.title.ifBlank { "Belge" }}")
            if (s.categoryLabel.isNotBlank()) appendLine("Kategori: ${s.categoryLabel}")
            if (s.statusLabel.isNotBlank()) appendLine("Durum: ${s.statusLabel}")
            if (s.dateText.isNotBlank()) appendLine("Tarih: ${s.dateText}")
            if (s.shelfLocation.isNotBlank()) appendLine("Konum: ${s.shelfLocation}")
            if (s.note.isNotBlank()) appendLine("Not: ${s.note}")
        }.trim()
        return QrArchiveLabelData(
            title = s.title,
            archiveCode = s.archiveCode.ifBlank { "ARS-001" },
            categoryLabel = s.categoryLabel,
            statusLabel = s.statusLabel,
            statusColorArgb = s.statusColorArgb.toInt(),
            dateText = s.dateText,
            pageCount = s.pageCount,
            shelfLocation = s.shelfLocation,
            note = s.note,
            qrPayload = payload
        )
    }

    fun exportQrLabelPdfAndShare() {
        val context = getApplication<Application>()
        viewModelScope.launch {
            _qrLabelState.update { it.copy(isExporting = true) }
            try {
                val file = withContext(Dispatchers.IO) {
                    QrArchiveLabelHelper.exportLabelAsPdf(context, buildCurrentQrLabelData())
                }
                PdfSecurityHelper.sharePdfFile(context, file, "QR Arşiv Etiketi PDF")
            } catch (e: Exception) {
                Log.e(TAG, "QR label PDF export failed", e)
                _toastMessage.tryEmit("PDF etiket oluşturulamadı.")
            } finally {
                _qrLabelState.update { it.copy(isExporting = false) }
            }
        }
    }

    fun exportQrLabelPngAndShare() {
        val context = getApplication<Application>()
        viewModelScope.launch {
            _qrLabelState.update { it.copy(isExporting = true) }
            try {
                val file = withContext(Dispatchers.IO) {
                    QrArchiveLabelHelper.exportLabelAsPng(context, buildCurrentQrLabelData())
                }
                PdfExporter.shareFile(context, file, "image/png", "QR Arşiv Etiketi Paylaş")
            } catch (e: Exception) {
                Log.e(TAG, "QR label PNG export failed", e)
                _toastMessage.tryEmit("PNG etiket oluşturulamadı.")
            } finally {
                _qrLabelState.update { it.copy(isExporting = false) }
            }
        }
    }

    fun saveQrLabelPdfToUri(targetUri: Uri) {
        val context = getApplication<Application>()
        viewModelScope.launch {
            _qrLabelState.update { it.copy(isExporting = true) }
            try {
                val ok = withContext(Dispatchers.IO) {
                    val file = QrArchiveLabelHelper.exportLabelAsPdf(context, buildCurrentQrLabelData())
                    val copied = PdfSecurityHelper.copyPdfToUri(context, file, targetUri)
                    file.delete()
                    copied
                }
                _toastMessage.tryEmit(if (ok) "QR etiket PDF kaydedildi." else "PDF kaydedilemedi.")
            } catch (e: Exception) {
                Log.e(TAG, "QR label save failed", e)
                _toastMessage.tryEmit("PDF kaydedilemedi.")
            } finally {
                _qrLabelState.update { it.copy(isExporting = false) }
            }
        }
    }

    // --- Tools Personalization (Pin & Recent) ---
    fun togglePinnedTool(toolId: String) {
        val nowPinned = toolsPrefsStore.togglePinnedTool(toolId)
        _toastMessage.tryEmit(if (nowPinned) "Araç favorilere sabitlendi" else "Araç favorilerden çıkarıldı")
    }

    fun recordToolUsed(toolId: String) {
        toolsPrefsStore.recordToolUsage(toolId)
    }

    fun clearRecentTools() {
        toolsPrefsStore.clearRecentTools()
        _toastMessage.tryEmit("Son kullanılan araçlar temizlendi")
    }

    // --- AI Smart Redaction Studio ---
    fun clearSmartRedactionState() {
        _smartRedactionState.value = SmartRedactionUiState()
    }

    fun openSmartRedactionForDocument(doc: DocumentWithPages, page: PageEntity? = null) {
        val target = page ?: doc.sortedPages.firstOrNull()
        if (target == null) {
            _toastMessage.tryEmit("Belgede sayfa bulunmuyor.")
            return
        }
        viewModelScope.launch {
            val context = getApplication<Application>()
            val readable = withContext(Dispatchers.IO) {
                VaultSecurityManager.resolveReadablePath(context, target.processedPath)
            }
            _smartRedactionState.value = SmartRedactionUiState(
                documentId = doc.document.id,
                documentTitle = doc.document.title,
                sourceImagePath = readable
            )
            scanSmartRedactionNow()
        }
    }

    fun openSmartRedactionForUri(uri: Uri) {
        viewModelScope.launch {
            val path = saveUriToCompareTemp(uri, "redact_src")
            if (path == null) {
                _toastMessage.tryEmit("Görsel açılamadı.")
                return@launch
            }
            _smartRedactionState.value = SmartRedactionUiState(
                documentTitle = "Seçilen Görsel",
                sourceImagePath = path
            )
            scanSmartRedactionNow()
        }
    }

    fun scanSmartRedactionNow() {
        val snapshot = _smartRedactionState.value
        val srcPath = snapshot.sourceImagePath ?: return
        if (snapshot.isScanning) return
        viewModelScope.launch {
            val context = getApplication<Application>()
            _smartRedactionState.update { it.copy(isScanning = true, errorMessage = null) }
            val bmp = withContext(Dispatchers.IO) {
                DocumentImageProcessor.loadBitmapFromFile(srcPath, 1536)
            }
            if (bmp == null) {
                _smartRedactionState.update {
                    it.copy(isScanning = false, hasScannedOnce = true, errorMessage = "Görsel okunamadı.")
                }
                return@launch
            }
            val outcome = try {
                aiAnalyzer.detectSensitivePiiRegions(bmp)
            } finally {
                bmp.recycle()
            }
            when (outcome) {
                is AiPiiOutcome.Success -> {
                    val previewFile = withContext(Dispatchers.IO) {
                        SmartRedactionHelper.renderRedactedPreviewFile(
                            context = context,
                            sourceImagePath = srcPath,
                            items = outcome.items,
                            style = _smartRedactionState.value.style
                        )
                    }
                    _smartRedactionState.update {
                        it.copy(
                            isScanning = false,
                            hasScannedOnce = true,
                            items = outcome.items,
                            redactedPreviewPath = previewFile?.absolutePath,
                            errorMessage = null
                        )
                    }
                    if (outcome.items.isEmpty()) {
                        _toastMessage.tryEmit("Hassas bilgi tespit edilmedi.")
                    } else {
                        _toastMessage.tryEmit("${outcome.items.size} hassas alan bulundu")
                    }
                }
                is AiPiiOutcome.Error -> {
                    _smartRedactionState.update {
                        it.copy(isScanning = false, hasScannedOnce = true, errorMessage = outcome.message)
                    }
                }
            }
        }
    }

    private fun refreshSmartRedactionPreview() {
        val s = _smartRedactionState.value
        val srcPath = s.sourceImagePath ?: return
        val items = s.items
        val style = s.style
        viewModelScope.launch {
            val context = getApplication<Application>()
            val preview = withContext(Dispatchers.IO) {
                SmartRedactionHelper.renderRedactedPreviewFile(context, srcPath, items, style)
            }
            _smartRedactionState.update { it.copy(redactedPreviewPath = preview?.absolutePath) }
        }
    }

    fun toggleSmartRedactionItem(itemId: String) {
        _smartRedactionState.update { state ->
            state.copy(
                items = state.items.map { item ->
                    if (item.id == itemId) item.copy(isSelected = !item.isSelected) else item
                }
            )
        }
        refreshSmartRedactionPreview()
    }

    fun toggleSmartRedactionSelectAll() {
        _smartRedactionState.update { state ->
            val allSelected = state.items.isNotEmpty() && state.items.all { it.isSelected }
            state.copy(items = state.items.map { it.copy(isSelected = !allSelected) })
        }
        refreshSmartRedactionPreview()
    }

    fun updateSmartRedactionStyle(style: RedactionStyle) {
        _smartRedactionState.update { it.copy(style = style) }
        refreshSmartRedactionPreview()
    }

    fun saveSmartRedactedAsNewDocument(onSaved: (Long) -> Unit = {}) {
        val s = _smartRedactionState.value
        val srcPath = s.sourceImagePath ?: return
        if (s.items.none { it.isSelected }) {
            _toastMessage.tryEmit("En az bir sansür alanı seçin.")
            return
        }
        viewModelScope.launch {
            val context = getApplication<Application>()
            _smartRedactionState.update { it.copy(isExporting = true) }
            try {
                val savedFile = withContext(Dispatchers.IO) {
                    val base = DocumentImageProcessor.loadBitmapFromFile(srcPath, 2200)
                        ?: throw IllegalStateException("Görsel yüklenemedi.")
                    val redacted = SmartRedactionHelper.renderRedactedBitmap(base, s.items, s.style)
                    base.recycle()
                    val scansDir = DocumentImageProcessor.getScansDir(context)
                    val file = DocumentImageProcessor.saveBitmapAsJpeg(redacted, scansDir, "redacted", 92)
                    redacted.recycle()
                    file
                }
                val input = SavedPageInput(
                    originalPath = savedFile.absolutePath,
                    processedPath = savedFile.absolutePath,
                    quad = DocumentQuad.fullFrame(),
                    rotationDegrees = 0,
                    filter = ScanFilter.ORIGINAL,
                    brightness = 0f,
                    contrast = 1f,
                    aiDetected = false
                )
                val baseTitle = s.documentTitle.ifBlank { "Belge" }
                val newDocId = withContext(Dispatchers.IO) {
                    repository.createDocumentWithPages(
                        title = "$baseTitle (Sansürlü)",
                        category = DocumentCategory.OTHER,
                        pages = listOf(input),
                        folderId = _selectedFolderId.value
                    )
                }
                refreshStorageStats()
                refreshHomeWidget()
                triggerAutoDriveBackupIfEnabled()
                _toastMessage.tryEmit("Sansürlü kopya yeni belge olarak kaydedildi")
                onSaved(newDocId)
            } catch (e: Exception) {
                Log.e(TAG, "saveSmartRedactedAsNewDocument failed", e)
                _toastMessage.tryEmit("Sansürlü belge kaydedilemedi.")
            } finally {
                _smartRedactionState.update { it.copy(isExporting = false) }
            }
        }
    }

    fun saveSmartRedactedToGallery() {
        val s = _smartRedactionState.value
        val srcPath = s.sourceImagePath ?: return
        viewModelScope.launch {
            val context = getApplication<Application>()
            _smartRedactionState.update { it.copy(isExporting = true) }
            val ok = withContext(Dispatchers.IO) {
                val png = SmartRedactionHelper.exportRedactedPng(context, srcPath, s.items, s.style) ?: return@withContext false
                val saved = SmartRedactionHelper.saveImageFileToGallery(context, png)
                png.delete()
                saved
            }
            _smartRedactionState.update { it.copy(isExporting = false) }
            _toastMessage.tryEmit(if (ok) "Sansürlü görsel galeriye kaydedildi" else "Galeriye kaydedilemedi.")
        }
    }

    fun shareSmartRedactedPng() {
        val s = _smartRedactionState.value
        val srcPath = s.sourceImagePath ?: return
        viewModelScope.launch {
            val context = getApplication<Application>()
            _smartRedactionState.update { it.copy(isExporting = true) }
            val png = withContext(Dispatchers.IO) {
                SmartRedactionHelper.exportRedactedPng(context, srcPath, s.items, s.style)
            }
            _smartRedactionState.update { it.copy(isExporting = false) }
            if (png != null) {
                PdfExporter.shareFile(context, png, "image/png", "Sansürlü Görseli Paylaş")
            } else {
                _toastMessage.tryEmit("PNG oluşturulamadı.")
            }
        }
    }

    fun shareSmartRedactedPdf() {
        val s = _smartRedactionState.value
        val srcPath = s.sourceImagePath ?: return
        viewModelScope.launch {
            val context = getApplication<Application>()
            _smartRedactionState.update { it.copy(isExporting = true) }
            val pdf = withContext(Dispatchers.IO) {
                SmartRedactionHelper.exportRedactedPdf(context, srcPath, s.items, s.style)
            }
            _smartRedactionState.update { it.copy(isExporting = false) }
            if (pdf != null) {
                PdfSecurityHelper.sharePdfFile(context, pdf, "Sansürlü PDF Paylaş")
            } else {
                _toastMessage.tryEmit("PDF oluşturulamadı.")
            }
        }
    }

    // --- High-Res PDF Pages to Images ---
    fun clearPdfHighResState() {
        _pdfHighResState.value = PdfHighResImageUiState()
    }

    fun openPdfHighResForUri(uri: Uri) {
        viewModelScope.launch {
            val context = getApplication<Application>()
            _pdfHighResState.update { it.copy(isLoadingSource = true, errorMessage = null, renderedPages = emptyList()) }
            val res = withContext(Dispatchers.IO) {
                PdfHighResImageHelper.loadExternalPdf(context, uri)
            }
            res.onSuccess { info ->
                _pdfHighResState.update {
                    it.copy(
                        sourcePdfPath = info.tempPdfPath,
                        displayName = info.displayName,
                        totalPages = info.pageCount,
                        sourceSizeBytes = info.sizeBytes,
                        pageRangeSpec = "",
                        isLoadingSource = false,
                        errorMessage = null
                    )
                }
            }.onFailure { err ->
                _pdfHighResState.update {
                    it.copy(isLoadingSource = false, errorMessage = err.localizedMessage ?: "PDF açılamadı.")
                }
            }
        }
    }

    fun openPdfHighResForDocument(doc: DocumentWithPages) {
        val paths = doc.sortedPages.map { it.processedPath }
        if (paths.isEmpty()) {
            _toastMessage.tryEmit("Belgede sayfa bulunmuyor.")
            return
        }
        viewModelScope.launch {
            val context = getApplication<Application>()
            _pdfHighResState.value = PdfHighResImageUiState(isLoadingSource = true)
            val generated = withContext(Dispatchers.IO) {
                runCatching {
                    val readable = paths.map { VaultSecurityManager.resolveReadablePath(context, it) }
                    PdfExporter.generatePdf(
                        context = context,
                        title = doc.document.title,
                        imagePaths = readable,
                        options = PdfExportOptions(
                            pageSize = settings.value.pdfPageSize,
                            compression = PdfCompressionPreset.HIGH,
                            customQualityPercent = 94
                        )
                    )
                }.getOrNull()
            }
            if (generated != null && generated.exists()) {
                _pdfHighResState.value = PdfHighResImageUiState(
                    sourcePdfPath = generated.absolutePath,
                    displayName = "${doc.document.title}.pdf",
                    totalPages = paths.size,
                    sourceSizeBytes = generated.length(),
                    isLoadingSource = false
                )
            } else {
                _pdfHighResState.value = PdfHighResImageUiState(
                    isLoadingSource = false,
                    errorMessage = "Belge PDF olarak hazırlanamadı."
                )
            }
        }
    }

    fun updatePdfHighResDpi(preset: HighResDpiPreset) {
        _pdfHighResState.update { it.copy(dpiPreset = preset) }
    }

    fun updatePdfHighResFormat(format: ExportImageFormat) {
        _pdfHighResState.update { it.copy(format = format) }
    }

    fun updatePdfHighResPageRange(spec: String) {
        _pdfHighResState.update { it.copy(pageRangeSpec = spec) }
    }

    fun renderHighResPdfPages() {
        val s = _pdfHighResState.value
        val pdfPath = s.sourcePdfPath ?: return
        if (s.isRendering) return
        val pages = PdfHighResImageHelper.parsePageSelection(s.pageRangeSpec, s.totalPages)
        if (pages.isEmpty()) {
            _pdfHighResState.update {
                it.copy(errorMessage = "Geçerli sayfa aralığı girin (1–${s.totalPages}).")
            }
            return
        }
        viewModelScope.launch {
            val context = getApplication<Application>()
            _pdfHighResState.update {
                it.copy(
                    isRendering = true,
                    progressCurrent = 0,
                    progressTotal = pages.size,
                    errorMessage = null
                )
            }
            val rendered = withContext(Dispatchers.IO) {
                PdfHighResImageHelper.renderHighResPages(
                    context = context,
                    pdfPath = pdfPath,
                    pageNumbers1Based = pages,
                    dpiPreset = s.dpiPreset,
                    format = s.format,
                    onProgress = { cur, tot ->
                        _pdfHighResState.update { st -> st.copy(progressCurrent = cur, progressTotal = tot) }
                    }
                )
            }
            _pdfHighResState.update {
                it.copy(
                    isRendering = false,
                    renderedPages = rendered,
                    errorMessage = if (rendered.isEmpty()) "Sayfalar görsele dönüştürülemedi." else null
                )
            }
            if (rendered.isNotEmpty()) {
                _toastMessage.tryEmit("${rendered.size} yüksek çözünürlüklü görsel hazır")
            }
        }
    }

    fun toggleHighResPageSelection(id: String) {
        _pdfHighResState.update { state ->
            state.copy(
                renderedPages = state.renderedPages.map { p ->
                    if (p.id == id) p.copy(isSelected = !p.isSelected) else p
                }
            )
        }
    }

    fun toggleHighResSelectAll() {
        _pdfHighResState.update { state ->
            val allSel = state.renderedPages.isNotEmpty() && state.renderedPages.all { it.isSelected }
            state.copy(renderedPages = state.renderedPages.map { it.copy(isSelected = !allSel) })
        }
    }

    fun saveHighResPagesToGallery() {
        val selected = _pdfHighResState.value.renderedPages.filter { it.isSelected }
        if (selected.isEmpty()) return
        viewModelScope.launch {
            val context = getApplication<Application>()
            _pdfHighResState.update { it.copy(isExporting = true) }
            val savedCount = withContext(Dispatchers.IO) {
                PdfHighResImageHelper.saveToGallery(context, selected)
            }
            _pdfHighResState.update { it.copy(isExporting = false) }
            _toastMessage.tryEmit(
                if (savedCount > 0) "$savedCount yüksek çözünürlüklü görsel galeriye kaydedildi"
                else "Görseller galeriye kaydedilemedi."
            )
        }
    }

    fun shareHighResPagesAsZip() {
        val s = _pdfHighResState.value
        val selected = s.renderedPages.filter { it.isSelected }
        if (selected.isEmpty()) return
        viewModelScope.launch {
            val context = getApplication<Application>()
            _pdfHighResState.update { it.copy(isExporting = true) }
            val zip = withContext(Dispatchers.IO) {
                PdfHighResImageHelper.createZipArchive(context, selected, s.displayName)
            }
            _pdfHighResState.update { it.copy(isExporting = false) }
            if (zip != null) {
                PdfExporter.shareFile(context, zip, "application/zip", "HD Görselleri ZIP Paylaş")
            } else {
                _toastMessage.tryEmit("ZIP arşivi oluşturulamadı.")
            }
        }
    }

    fun shareHighResSelectedImages() {
        val selected = _pdfHighResState.value.renderedPages.filter { it.isSelected }
        if (selected.isEmpty()) return
        PdfHighResImageHelper.shareImages(getApplication(), selected)
    }

    fun saveHighResPagesAsDocument(onSaved: (Long) -> Unit = {}) {
        val s = _pdfHighResState.value
        val selected = s.renderedPages.filter { it.isSelected }
        if (selected.isEmpty()) return
        viewModelScope.launch {
            val context = getApplication<Application>()
            _pdfHighResState.update { it.copy(isExporting = true) }
            try {
                val inputs = withContext(Dispatchers.IO) {
                    val scansDir = DocumentImageProcessor.getScansDir(context)
                    selected.mapNotNull { item ->
                        val bmp = DocumentImageProcessor.loadBitmapFromFile(item.filePath, 2400) ?: return@mapNotNull null
                        val saved = DocumentImageProcessor.saveBitmapAsJpeg(bmp, scansDir, "hires", 94)
                        bmp.recycle()
                        SavedPageInput(
                            originalPath = saved.absolutePath,
                            processedPath = saved.absolutePath,
                            quad = DocumentQuad.fullFrame(),
                            rotationDegrees = 0,
                            filter = ScanFilter.ORIGINAL,
                            brightness = 0f,
                            contrast = 1f,
                            aiDetected = false
                        )
                    }
                }
                if (inputs.isEmpty()) {
                    _toastMessage.tryEmit("Sayfalar belge olarak içe aktarılamadı.")
                    return@launch
                }
                val baseTitle = s.displayName.replace(Regex("\\.pdf$", RegexOption.IGNORE_CASE), "").ifBlank { "PDF Belgesi" }
                val newDocId = withContext(Dispatchers.IO) {
                    repository.createDocumentWithPages(
                        title = "$baseTitle (HD)",
                        category = DocumentCategory.OTHER,
                        pages = inputs,
                        folderId = _selectedFolderId.value
                    )
                }
                refreshStorageStats()
                refreshHomeWidget()
                triggerAutoDriveBackupIfEnabled()
                _toastMessage.tryEmit("${inputs.size} sayfa yeni belge olarak kaydedildi")
                onSaved(newDocId)
            } catch (e: Exception) {
                Log.e(TAG, "saveHighResPagesAsDocument failed", e)
                _toastMessage.tryEmit("Belge oluşturulamadı.")
            } finally {
                _pdfHighResState.update { it.copy(isExporting = false) }
            }
        }
    }

    // --- Presentation Slide Deck & Speaker Notes ---
    fun clearPresentationState() {
        _presentationState.value = PresentationUiState()
    }

    fun openPresentationForDocument(doc: DocumentWithPages, page: PageEntity? = null) {
        val target = page ?: doc.sortedPages.firstOrNull()
        viewModelScope.launch {
            val context = getApplication<Application>()
            val readable = if (target != null) {
                withContext(Dispatchers.IO) {
                    VaultSecurityManager.resolveReadablePath(context, target.processedPath)
                }
            } else {
                null
            }
            _presentationState.value = PresentationUiState(
                documentId = doc.document.id,
                documentTitle = doc.document.title,
                sourcePreviewPath = readable,
                extraText = doc.document.extractedText
            )
            generatePresentationNow()
        }
    }

    fun openPresentationForUri(uri: Uri) {
        viewModelScope.launch {
            val path = saveUriToCompareTemp(uri, "pres_src")
            if (path == null) {
                _toastMessage.tryEmit("Görsel açılamadı.")
                return@launch
            }
            _presentationState.update {
                it.copy(
                    documentId = null,
                    documentTitle = it.documentTitle.ifBlank { "Seçilen Görsel" },
                    sourcePreviewPath = path,
                    result = null,
                    errorMessage = null
                )
            }
        }
    }

    fun updatePresentationExtraText(text: String) {
        _presentationState.update { it.copy(extraText = text) }
    }

    fun updatePresentationSlideCount(count: PresentationSlideCount) {
        _presentationState.update { it.copy(targetSlides = count) }
    }

    fun updatePresentationIncludeNotesInPdf(include: Boolean) {
        _presentationState.update { it.copy(includeSpeakerNotesInPdf = include) }
    }

    fun generatePresentationNow() {
        val s = _presentationState.value
        if (s.sourcePreviewPath.isNullOrBlank() && s.extraText.isBlank()) {
            _presentationState.update { it.copy(errorMessage = "Sunum oluşturmak için belge görseli veya metin girin.") }
            return
        }
        if (s.isLoading) return
        viewModelScope.launch {
            _presentationState.update { it.copy(isLoading = true, errorMessage = null) }
            val bmp = s.sourcePreviewPath?.let { path ->
                withContext(Dispatchers.IO) {
                    DocumentImageProcessor.loadBitmapFromFile(path, 1536)
                }
            }
            val outcome = try {
                aiAnalyzer.generatePresentationOutline(
                    sourceBitmap = bmp,
                    extraText = s.extraText,
                    documentTitle = s.documentTitle,
                    targetSlides = s.targetSlides
                )
            } finally {
                bmp?.recycle()
            }
            when (outcome) {
                is AiPresentationOutcome.Success -> {
                    _presentationState.update {
                        it.copy(
                            isLoading = false,
                            result = outcome.result,
                            errorMessage = null
                        )
                    }
                    _toastMessage.tryEmit("${outcome.result.slides.size} slaytlık sunum hazır")
                }
                is AiPresentationOutcome.Error -> {
                    _presentationState.update {
                        it.copy(isLoading = false, errorMessage = outcome.message)
                    }
                }
            }
        }
    }

    fun buildPresentationNotesText(): String {
        val res = _presentationState.value.result ?: return ""
        return PresentationDeckHelper.buildSpeakerNotesText(res)
    }

    fun sharePresentationNotesAsTxt() {
        val res = _presentationState.value.result ?: return
        val text = PresentationDeckHelper.buildSpeakerNotesText(res)
        val context = getApplication<Application>()
        viewModelScope.launch {
            val file = withContext(Dispatchers.IO) {
                val out = File(DocumentImageProcessor.getExportDir(context), "Sunum_Notlari_${System.currentTimeMillis()}.txt")
                out.writeText(text, Charsets.UTF_8)
                out
            }
            PdfExporter.shareFile(context, file, "text/plain", "Sunum Konuşma Notları")
        }
    }

    fun exportPresentationSlidesPdfAndShare() {
        val s = _presentationState.value
        val res = s.result ?: return
        val context = getApplication<Application>()
        viewModelScope.launch {
            _presentationState.update { it.copy(isExporting = true) }
            try {
                val file = withContext(Dispatchers.IO) {
                    PresentationDeckHelper.exportSlidesPdf(
                        context = context,
                        result = res,
                        includeNotesFooter = s.includeSpeakerNotesInPdf
                    )
                }
                PdfSecurityHelper.sharePdfFile(context, file, "16:9 Sunum Slayt PDF")
            } catch (e: Exception) {
                Log.e(TAG, "exportPresentationSlidesPdfAndShare failed", e)
                _toastMessage.tryEmit("Slayt PDF oluşturulamadı.")
            } finally {
                _presentationState.update { it.copy(isExporting = false) }
            }
        }
    }

    fun savePresentationSlidesPdfToUri(targetUri: Uri) {
        val s = _presentationState.value
        val res = s.result ?: return
        val context = getApplication<Application>()
        viewModelScope.launch {
            _presentationState.update { it.copy(isExporting = true) }
            try {
                val ok = withContext(Dispatchers.IO) {
                    val file = PresentationDeckHelper.exportSlidesPdf(
                        context = context,
                        result = res,
                        includeNotesFooter = s.includeSpeakerNotesInPdf
                    )
                    val copied = PdfSecurityHelper.copyPdfToUri(context, file, targetUri)
                    file.delete()
                    copied
                }
                _toastMessage.tryEmit(if (ok) "Slayt PDF kaydedildi" else "PDF kaydedilemedi.")
            } catch (e: Exception) {
                Log.e(TAG, "savePresentationSlidesPdfToUri failed", e)
                _toastMessage.tryEmit("PDF kaydedilemedi.")
            } finally {
                _presentationState.update { it.copy(isExporting = false) }
            }
        }
    }

    // --- Batch QR Labels on A4 Sheet ---
    fun openBatchQrSheet(initialDocIds: Set<Long> = emptySet()) {
        val defaultSelection = if (initialDocIds.isNotEmpty()) {
            initialDocIds
        } else {
            allDocumentsRaw.value.take(6).map { it.document.id }.toSet()
        }
        _batchQrSheetState.update {
            it.copy(selectedDocIds = defaultSelection)
        }
    }

    fun toggleBatchQrDocument(docId: Long) {
        _batchQrSheetState.update { s ->
            val next = if (docId in s.selectedDocIds) s.selectedDocIds - docId else s.selectedDocIds + docId
            s.copy(selectedDocIds = next)
        }
    }

    fun selectAllBatchQrDocuments(docIds: List<Long>) {
        _batchQrSheetState.update { it.copy(selectedDocIds = docIds.toSet()) }
    }

    fun clearBatchQrSelection() {
        _batchQrSheetState.update { it.copy(selectedDocIds = emptySet()) }
    }

    fun updateBatchQrLayout(layout: BatchQrSheetLayout) {
        _batchQrSheetState.update { it.copy(layout = layout) }
    }

    fun updateBatchQrCutGuides(include: Boolean) {
        _batchQrSheetState.update { it.copy(includeCutGuides = include) }
    }

    fun updateBatchQrShelfPrefix(prefix: String) {
        _batchQrSheetState.update { it.copy(shelfPrefix = prefix) }
    }

    private fun buildSelectedBatchQrLabels(): List<QrArchiveLabelData> {
        val s = _batchQrSheetState.value
        val statuses = allStatuses.value
        return allDocumentsRaw.value
            .filter { it.document.id in s.selectedDocIds }
            .map { doc ->
                BatchQrSheetHelper.buildLabelForDocument(
                    doc = doc,
                    workflowStatus = statuses[doc.document.id] ?: DocumentWorkflowStatus.NONE,
                    shelfPrefix = s.shelfPrefix
                )
            }
    }

    fun exportBatchQrSheetPdfAndShare() {
        val s = _batchQrSheetState.value
        val labels = buildSelectedBatchQrLabels()
        if (labels.isEmpty()) {
            _toastMessage.tryEmit("En az bir belge seçin.")
            return
        }
        val context = getApplication<Application>()
        viewModelScope.launch {
            _batchQrSheetState.update { it.copy(isExporting = true) }
            try {
                val file = withContext(Dispatchers.IO) {
                    BatchQrSheetHelper.exportBatchA4Pdf(
                        context = context,
                        labels = labels,
                        layout = s.layout,
                        includeCutGuides = s.includeCutGuides
                    )
                }
                PdfSecurityHelper.sharePdfFile(context, file, "Toplu QR Etiket Sayfası (A4)")
            } catch (e: Exception) {
                Log.e(TAG, "exportBatchQrSheetPdfAndShare failed", e)
                _toastMessage.tryEmit("A4 etiket PDF oluşturulamadı.")
            } finally {
                _batchQrSheetState.update { it.copy(isExporting = false) }
            }
        }
    }

    fun saveBatchQrSheetPdfToUri(targetUri: Uri) {
        val s = _batchQrSheetState.value
        val labels = buildSelectedBatchQrLabels()
        if (labels.isEmpty()) return
        val context = getApplication<Application>()
        viewModelScope.launch {
            _batchQrSheetState.update { it.copy(isExporting = true) }
            try {
                val ok = withContext(Dispatchers.IO) {
                    val file = BatchQrSheetHelper.exportBatchA4Pdf(
                        context = context,
                        labels = labels,
                        layout = s.layout,
                        includeCutGuides = s.includeCutGuides
                    )
                    val copied = PdfSecurityHelper.copyPdfToUri(context, file, targetUri)
                    file.delete()
                    copied
                }
                _toastMessage.tryEmit(if (ok) "A4 QR etiket PDF kaydedildi" else "PDF kaydedilemedi.")
            } catch (e: Exception) {
                Log.e(TAG, "saveBatchQrSheetPdfToUri failed", e)
                _toastMessage.tryEmit("PDF kaydedilemedi.")
            } finally {
                _batchQrSheetState.update { it.copy(isExporting = false) }
            }
        }
    }

    // --- Recent Opened Documents ---
    fun recordDocumentOpened(docId: Long) {
        if (docId <= 0L) return
        toolsPrefsStore.recordDocumentOpened(docId)
    }

    fun clearRecentDocuments() {
        toolsPrefsStore.clearRecentDocuments()
    }

    // --- Scan Quality & Completeness Audit ---
    fun runQualityAuditForDocument(doc: DocumentWithPages) {
        if (_qualityAuditState.value.isRunning) return
        val context = getApplication<Application>()
        val status = allStatuses.value[doc.document.id] ?: DocumentWorkflowStatus.NONE
        viewModelScope.launch {
            _qualityAuditState.value = QualityAuditUiState(isRunning = true)
            try {
                val res = withContext(Dispatchers.IO) {
                    ScanQualityAuditHelper.auditDocument(
                        context = context,
                        doc = doc,
                        workflowStatus = status
                    )
                }
                _qualityAuditState.value = QualityAuditUiState(isRunning = false, result = res)
            } catch (e: Exception) {
                Log.e(TAG, "runQualityAuditForDocument failed", e)
                _qualityAuditState.value = QualityAuditUiState(
                    isRunning = false,
                    errorMessage = e.localizedMessage ?: "Tarama kalitesi denetlenemedi."
                )
            }
        }
    }

    fun clearQualityAuditState() {
        _qualityAuditState.value = QualityAuditUiState()
    }

    // --- Multi-Document AI Executive Briefing ---
    fun clearMultiDocBriefingState() {
        _multiDocBriefingState.value = MultiDocBriefingUiState()
    }

    fun toggleBriefingDocSelection(docId: Long) {
        val current = _multiDocBriefingState.value.selectedDocIds
        if (docId !in current && current.size >= 6) {
            _toastMessage.tryEmit("En fazla 6 belge seçebilirsiniz.")
            return
        }
        val next = if (docId in current) current - docId else current + docId
        _multiDocBriefingState.update { it.copy(selectedDocIds = next, errorMessage = null) }
    }

    fun clearBriefingSelection() {
        _multiDocBriefingState.update { it.copy(selectedDocIds = emptySet(), result = null, errorMessage = null) }
    }

    fun updateBriefingFocusNote(note: String) {
        _multiDocBriefingState.update { it.copy(focusNote = note) }
    }

    fun generateMultiDocBriefingNow() {
        val s = _multiDocBriefingState.value
        if (s.selectedDocIds.size < 2) {
            _multiDocBriefingState.update { it.copy(errorMessage = "Karşılaştırmalı brifing için en az 2 belge seçin.") }
            return
        }
        if (s.isLoading) return
        val selectedDocs = allDocumentsRaw.value.filter { it.document.id in s.selectedDocIds }.take(6)
        if (selectedDocs.size < 2) {
            _multiDocBriefingState.update { it.copy(errorMessage = "Seçilen belgeler bulunamadı.") }
            return
        }
        val context = getApplication<Application>()
        viewModelScope.launch {
            _multiDocBriefingState.update { it.copy(isLoading = true, errorMessage = null) }
            val loadedInputs = mutableListOf<Triple<String, String, Bitmap?>>()
            try {
                withContext(Dispatchers.IO) {
                    selectedDocs.forEach { doc ->
                        val coverPath = doc.sortedPages.firstOrNull()?.processedPath
                        val bmp = if (coverPath != null && doc.document.extractedText.isBlank()) {
                            val readable = VaultSecurityManager.resolveReadablePath(context, coverPath)
                            DocumentImageProcessor.loadBitmapFromFile(readable, 1024)
                        } else if (coverPath != null && selectedDocs.size <= 3) {
                            val readable = VaultSecurityManager.resolveReadablePath(context, coverPath)
                            DocumentImageProcessor.loadBitmapFromFile(readable, 896)
                        } else {
                            null
                        }
                        loadedInputs.add(Triple(doc.document.title, doc.document.extractedText, bmp))
                    }
                }
                val outcome = aiAnalyzer.generateMultiDocBriefing(
                    documents = loadedInputs,
                    focusNote = s.focusNote
                )
                when (outcome) {
                    is AiMultiDocBriefingOutcome.Success -> {
                        _multiDocBriefingState.update {
                            it.copy(isLoading = false, result = outcome.result, errorMessage = null)
                        }
                        _toastMessage.tryEmit("Yönetici brifingi hazır")
                    }
                    is AiMultiDocBriefingOutcome.Error -> {
                        _multiDocBriefingState.update {
                            it.copy(isLoading = false, errorMessage = outcome.message)
                        }
                    }
                }
            } finally {
                loadedInputs.forEach { (_, _, bmp) -> bmp?.recycle() }
            }
        }
    }

    fun buildMultiDocBriefingText(): String {
        val res = _multiDocBriefingState.value.result ?: return ""
        return buildString {
            appendLine(res.title)
            appendLine("=".repeat(res.title.length.coerceIn(10, 42)))
            appendLine()
            if (res.executiveSummary.isNotBlank()) {
                appendLine("YÖNETİCİ ÖZETİ")
                appendLine(res.executiveSummary)
                appendLine()
            }
            if (res.commonThemes.isNotEmpty()) {
                appendLine("ORTAK BULGULAR & TEMALAR")
                res.commonThemes.forEach { appendLine("• $it") }
                appendLine()
            }
            if (res.discrepanciesAndRisks.isNotEmpty()) {
                appendLine("ÇELİŞKİLER, EKSİKLER & RİSKLER")
                res.discrepanciesAndRisks.forEach { appendLine("• $it") }
                appendLine()
            }
            if (res.documentHighlights.isNotEmpty()) {
                appendLine("BELGE BAZLI ÖNE ÇIKANLAR")
                res.documentHighlights.forEach { appendLine("- ${it.documentTitle}: ${it.keyTakeaway}") }
                appendLine()
            }
            if (res.actionPlan.isNotEmpty()) {
                appendLine("ÖNERİLEN AKSİYON PLANI")
                res.actionPlan.forEachIndexed { idx, step -> appendLine("${idx + 1}. $step") }
            }
        }.trim()
    }

    fun shareMultiDocBriefingAsTxt() {
        val text = buildMultiDocBriefingText()
        if (text.isBlank()) return
        val context = getApplication<Application>()
        viewModelScope.launch {
            val file = withContext(Dispatchers.IO) {
                val out = File(DocumentImageProcessor.getExportDir(context), "Yonetici_Brifingi_${System.currentTimeMillis()}.txt")
                out.writeText(text, Charsets.UTF_8)
                out
            }
            PdfExporter.shareFile(context, file, "text/plain", "Çoklu Belge Yönetici Brifingi")
        }
    }

    // --- Portfolio PDF Builder (Cover + Table of Contents) ---
    fun openPortfolioBuilder(initialIds: List<Long> = emptyList()) {
        val defaultIds = if (initialIds.isNotEmpty()) {
            initialIds
        } else if (_portfolioPdfState.value.orderedDocIds.isNotEmpty()) {
            val existingSet = allDocumentsRaw.value.map { it.document.id }.toSet()
            _portfolioPdfState.value.orderedDocIds.filter { it in existingSet }
        } else {
            allDocumentsRaw.value.take(3).map { it.document.id }
        }
        _portfolioPdfState.update { it.copy(orderedDocIds = defaultIds) }
    }

    fun togglePortfolioDocSelection(docId: Long) {
        _portfolioPdfState.update { s ->
            val next = if (docId in s.orderedDocIds) {
                s.orderedDocIds - docId
            } else {
                s.orderedDocIds + docId
            }
            s.copy(orderedDocIds = next)
        }
    }

    fun movePortfolioDocUp(docId: Long) {
        _portfolioPdfState.update { s ->
            val list = s.orderedDocIds.toMutableList()
            val idx = list.indexOf(docId)
            if (idx > 0) {
                val tmp = list[idx - 1]
                list[idx - 1] = list[idx]
                list[idx] = tmp
            }
            s.copy(orderedDocIds = list)
        }
    }

    fun movePortfolioDocDown(docId: Long) {
        _portfolioPdfState.update { s ->
            val list = s.orderedDocIds.toMutableList()
            val idx = list.indexOf(docId)
            if (idx in 0 until list.lastIndex) {
                val tmp = list[idx + 1]
                list[idx + 1] = list[idx]
                list[idx] = tmp
            }
            s.copy(orderedDocIds = list)
        }
    }

    fun updatePortfolioConfig(config: PortfolioPdfConfig) {
        _portfolioPdfState.update { it.copy(config = config) }
    }

    private fun resolveOrderedPortfolioDocs(): List<DocumentWithPages> {
        val byId = allDocumentsRaw.value.associateBy { it.document.id }
        return _portfolioPdfState.value.orderedDocIds.mapNotNull { byId[it] }
    }

    fun exportPortfolioPdfAndShare() {
        val s = _portfolioPdfState.value
        val docs = resolveOrderedPortfolioDocs()
        if (docs.isEmpty()) {
            _toastMessage.tryEmit("En az bir belge seçin.")
            return
        }
        val context = getApplication<Application>()
        val statuses = allStatuses.value
        viewModelScope.launch {
            _portfolioPdfState.update { it.copy(isExporting = true) }
            try {
                val file = withContext(Dispatchers.IO) {
                    PortfolioPdfHelper.exportPortfolioPdf(
                        context = context,
                        documents = docs,
                        statuses = statuses,
                        config = s.config
                    )
                }
                PdfSecurityHelper.sharePdfFile(context, file, s.config.title.ifBlank { "Kapaklı Belge Dosyası" })
            } catch (e: Exception) {
                Log.e(TAG, "exportPortfolioPdfAndShare failed", e)
                _toastMessage.tryEmit("Dosya PDF oluşturulamadı.")
            } finally {
                _portfolioPdfState.update { it.copy(isExporting = false) }
            }
        }
    }

    fun savePortfolioPdfToUri(targetUri: Uri) {
        val s = _portfolioPdfState.value
        val docs = resolveOrderedPortfolioDocs()
        if (docs.isEmpty()) return
        val context = getApplication<Application>()
        val statuses = allStatuses.value
        viewModelScope.launch {
            _portfolioPdfState.update { it.copy(isExporting = true) }
            try {
                val ok = withContext(Dispatchers.IO) {
                    val file = PortfolioPdfHelper.exportPortfolioPdf(
                        context = context,
                        documents = docs,
                        statuses = statuses,
                        config = s.config
                    )
                    val copied = PdfSecurityHelper.copyPdfToUri(context, file, targetUri)
                    file.delete()
                    copied
                }
                _toastMessage.tryEmit(if (ok) "Kapaklı dosya PDF kaydedildi" else "PDF kaydedilemedi.")
            } catch (e: Exception) {
                Log.e(TAG, "savePortfolioPdfToUri failed", e)
                _toastMessage.tryEmit("PDF kaydedilemedi.")
            } finally {
                _portfolioPdfState.update { it.copy(isExporting = false) }
            }
        }
    }

    // --- Structured ID, Passport & Form Extractor ---
    fun clearFormExtractState() {
        _formExtractState.value = FormExtractUiState()
    }

    fun openFormExtractForDocument(doc: DocumentWithPages, page: PageEntity? = null) {
        val target = page ?: doc.sortedPages.firstOrNull()
        val context = getApplication<Application>()
        viewModelScope.launch {
            val readable = target?.let {
                withContext(Dispatchers.IO) {
                    VaultSecurityManager.resolveReadablePath(context, it.processedPath)
                }
            }
            val initialTemplate = when (DocumentCategory.fromKey(doc.document.categoryKey)) {
                DocumentCategory.ID -> FormTemplateType.ID_CARD
                DocumentCategory.REPORT -> FormTemplateType.OFFICIAL_FORM
                else -> FormTemplateType.AUTO
            }
            _formExtractState.value = FormExtractUiState(
                documentId = doc.document.id,
                documentTitle = doc.document.title,
                sourcePreviewPath = readable,
                extraText = doc.document.extractedText,
                templateType = initialTemplate
            )
            extractFormFieldsNow()
        }
    }

    fun openFormExtractForUri(uri: Uri) {
        viewModelScope.launch {
            val path = saveUriToCompareTemp(uri, "form_src")
            if (path == null) {
                _toastMessage.tryEmit("Görsel açılamadı.")
                return@launch
            }
            _formExtractState.update {
                it.copy(
                    documentId = null,
                    documentTitle = it.documentTitle.ifBlank { "Seçilen Görsel" },
                    sourcePreviewPath = path,
                    result = null,
                    errorMessage = null
                )
            }
        }
    }

    fun updateFormTemplateType(type: FormTemplateType) {
        _formExtractState.update { it.copy(templateType = type) }
    }

    fun updateFormExtraText(text: String) {
        _formExtractState.update { it.copy(extraText = text) }
    }

    fun extractFormFieldsNow() {
        val s = _formExtractState.value
        if (s.sourcePreviewPath.isNullOrBlank() && s.extraText.isBlank()) {
            _formExtractState.update { it.copy(errorMessage = "Alan okumak için belge görseli veya metin girin.") }
            return
        }
        if (s.isLoading) return
        viewModelScope.launch {
            _formExtractState.update { it.copy(isLoading = true, errorMessage = null) }
            val bmp = s.sourcePreviewPath?.let { path ->
                withContext(Dispatchers.IO) {
                    DocumentImageProcessor.loadBitmapFromFile(path, 1536)
                }
            }
            val outcome = try {
                aiAnalyzer.extractStructuredFormFields(
                    sourceBitmap = bmp,
                    extraText = s.extraText,
                    documentTitle = s.documentTitle,
                    templateType = s.templateType
                )
            } finally {
                bmp?.recycle()
            }
            when (outcome) {
                is AiFormExtractOutcome.Success -> {
                    _formExtractState.update {
                        it.copy(isLoading = false, result = outcome.result, errorMessage = null)
                    }
                    _toastMessage.tryEmit("${outcome.result.fields.size} alan çıkarıldı")
                }
                is AiFormExtractOutcome.Error -> {
                    _formExtractState.update {
                        it.copy(isLoading = false, errorMessage = outcome.message)
                    }
                }
            }
        }
    }

    fun buildFormExportText(): String {
        val res = _formExtractState.value.result ?: return ""
        return buildString {
            appendLine(res.documentType)
            if (res.holderName.isNotBlank()) appendLine("Ad Soyad / Sahip: ${res.holderName}")
            if (res.identifierNumber.isNotBlank()) appendLine("Kimlik / Belge No: ${res.identifierNumber}")
            if (res.issueDate.isNotBlank()) appendLine("Veriliş Tarihi: ${res.issueDate}")
            if (res.expiryDate.isNotBlank()) appendLine("Son Geçerlilik: ${res.expiryDate}")
            if (res.issuingAuthority.isNotBlank()) appendLine("Veren Makam: ${res.issuingAuthority}")
            if (res.fields.isNotEmpty()) {
                appendLine()
                res.fields.forEach { appendLine("${it.label}: ${it.value}") }
            }
            if (res.summaryNote.isNotBlank()) {
                appendLine()
                appendLine("Not: ${res.summaryNote}")
            }
        }.trim()
    }

    fun shareFormFieldsAsCsv() {
        val res = _formExtractState.value.result ?: return
        val csv = buildString {
            appendLine("Alan,Deger")
            fun row(k: String, v: String) {
                if (v.isNotBlank()) {
                    val ek = "\"${k.replace("\"", "\"\"")}\""
                    val ev = "\"${v.replace("\"", "\"\"")}\""
                    appendLine("$ek,$ev")
                }
            }
            row("Belge Türü", res.documentType)
            row("Ad Soyad / Sahip", res.holderName)
            row("Kimlik / Belge No", res.identifierNumber)
            row("Veriliş Tarihi", res.issueDate)
            row("Son Geçerlilik", res.expiryDate)
            row("Veren Makam", res.issuingAuthority)
            res.fields.forEach { row(it.label, it.value) }
        }
        val context = getApplication<Application>()
        viewModelScope.launch {
            val file = withContext(Dispatchers.IO) {
                val out = File(DocumentImageProcessor.getExportDir(context), "Form_Verileri_${System.currentTimeMillis()}.csv")
                out.writeText("\uFEFF$csv", Charsets.UTF_8)
                out
            }
            PdfExporter.shareFile(context, file, "text/csv", "Çıkarılan Form Alanları (CSV)")
        }
    }

    fun saveExtractedFormToDocumentNotes() {
        val s = _formExtractState.value
        val docId = s.documentId ?: return
        val formatted = buildFormExportText()
        if (formatted.isBlank()) return
        viewModelScope.launch {
            repository.updateExtractedText(docId, formatted)
            _toastMessage.tryEmit("Form alanları belge metnine kaydedildi")
        }
    }

    // --- PDF Watermark, Stamp & Bates Numbering Tool ---
    fun clearPdfWatermarkState() {
        _pdfWatermarkState.value = PdfWatermarkUiState()
    }

    fun loadPdfForWatermarkUri(uri: Uri) {
        val context = getApplication<Application>()
        viewModelScope.launch {
            _pdfWatermarkState.update { it.copy(isLoadingSource = true, errorMessage = null) }
            val result = withContext(Dispatchers.IO) {
                PdfWatermarkStampHelper.loadPdf(context, uri)
            }
            when (result) {
                is PdfWatermarkLoadResult.Success -> {
                    _pdfWatermarkState.update {
                        it.copy(
                            sourcePdfPath = result.tempPdfPath,
                            displayName = result.displayName,
                            pageCount = result.pageCount,
                            sizeBytes = result.sizeBytes,
                            isLoadingSource = false,
                            errorMessage = null
                        )
                    }
                }
                is PdfWatermarkLoadResult.Error -> {
                    _pdfWatermarkState.update {
                        it.copy(isLoadingSource = false, errorMessage = result.message)
                    }
                }
            }
        }
    }

    fun openPdfWatermarkForDocument(doc: DocumentWithPages) {
        val paths = doc.sortedPages.map { it.processedPath }
        if (paths.isEmpty()) {
            _toastMessage.tryEmit("Belgede sayfa bulunmuyor.")
            return
        }
        val context = getApplication<Application>()
        viewModelScope.launch {
            _pdfWatermarkState.value = PdfWatermarkUiState(isLoadingSource = true)
            val generated = withContext(Dispatchers.IO) {
                runCatching {
                    val readable = paths.map { VaultSecurityManager.resolveReadablePath(context, it) }
                    PdfExporter.generatePdf(
                        context = context,
                        title = doc.document.title,
                        imagePaths = readable,
                        options = PdfExportOptions(
                            pageSize = settings.value.pdfPageSize,
                            compression = PdfCompressionPreset.HIGH,
                            customQualityPercent = 92
                        )
                    )
                }.getOrNull()
            }
            if (generated != null && generated.exists()) {
                _pdfWatermarkState.value = PdfWatermarkUiState(
                    sourcePdfPath = generated.absolutePath,
                    displayName = "${doc.document.title}.pdf",
                    pageCount = paths.size,
                    sizeBytes = generated.length(),
                    isLoadingSource = false
                )
            } else {
                _pdfWatermarkState.value = PdfWatermarkUiState(
                    isLoadingSource = false,
                    errorMessage = "Belge PDF olarak hazırlanamadı."
                )
            }
        }
    }

    fun updatePdfWatermarkConfig(config: PdfWatermarkStampConfig) {
        _pdfWatermarkState.update { it.copy(config = config) }
    }

    fun exportWatermarkedPdfAndShare() {
        val s = _pdfWatermarkState.value
        val src = s.sourcePdfPath ?: return
        val context = getApplication<Application>()
        viewModelScope.launch {
            _pdfWatermarkState.update { it.copy(isExporting = true, errorMessage = null) }
            val result = withContext(Dispatchers.IO) {
                PdfWatermarkStampHelper.applyWatermarkAndStamps(
                    context = context,
                    sourcePdfPath = src,
                    baseName = s.displayName,
                    config = s.config
                )
            }
            when (result) {
                is PdfWatermarkOutputResult.Success -> {
                    _pdfWatermarkState.update { it.copy(isExporting = false) }
                    PdfSecurityHelper.sharePdfFile(context, result.outputFile, s.displayName.ifBlank { "Damgalı PDF" })
                }
                is PdfWatermarkOutputResult.Error -> {
                    _pdfWatermarkState.update { it.copy(isExporting = false, errorMessage = result.message) }
                }
            }
        }
    }

    fun saveWatermarkedPdfToUri(targetUri: Uri) {
        val s = _pdfWatermarkState.value
        val src = s.sourcePdfPath ?: return
        val context = getApplication<Application>()
        viewModelScope.launch {
            _pdfWatermarkState.update { it.copy(isExporting = true, errorMessage = null) }
            val result = withContext(Dispatchers.IO) {
                PdfWatermarkStampHelper.applyWatermarkAndStamps(
                    context = context,
                    sourcePdfPath = src,
                    baseName = s.displayName,
                    config = s.config
                )
            }
            when (result) {
                is PdfWatermarkOutputResult.Success -> {
                    val copied = withContext(Dispatchers.IO) {
                        val ok = PdfSecurityHelper.copyPdfToUri(context, result.outputFile, targetUri)
                        result.outputFile.delete()
                        ok
                    }
                    _pdfWatermarkState.update { it.copy(isExporting = false) }
                    _toastMessage.tryEmit(if (copied) "Damgalı PDF kaydedildi" else "PDF kaydedilemedi.")
                }
                is PdfWatermarkOutputResult.Error -> {
                    _pdfWatermarkState.update { it.copy(isExporting = false, errorMessage = result.message) }
                }
            }
        }
    }

    // --- Bilingual Side-by-Side Translation & Comparative Summary ---
    fun clearBilingualState() {
        _bilingualTranslateState.value = BilingualTranslateUiState()
    }

    fun openBilingualForDocument(doc: DocumentWithPages, page: PageEntity? = null) {
        val target = page ?: doc.sortedPages.firstOrNull()
        val context = getApplication<Application>()
        viewModelScope.launch {
            val readable = target?.let {
                withContext(Dispatchers.IO) {
                    VaultSecurityManager.resolveReadablePath(context, it.processedPath)
                }
            }
            _bilingualTranslateState.value = BilingualTranslateUiState(
                documentId = doc.document.id,
                documentTitle = doc.document.title,
                sourcePreviewPath = readable,
                extraText = doc.document.extractedText,
                targetLanguage = TranslateLanguage.TR
            )
            generateBilingualNow()
        }
    }

    fun openBilingualForUri(uri: Uri) {
        viewModelScope.launch {
            val path = saveUriToCompareTemp(uri, "bilingual_src")
            if (path == null) {
                _toastMessage.tryEmit("Görsel açılamadı.")
                return@launch
            }
            _bilingualTranslateState.update {
                it.copy(
                    documentId = null,
                    documentTitle = it.documentTitle.ifBlank { "Seçilen Görsel" },
                    sourcePreviewPath = path,
                    result = null,
                    errorMessage = null
                )
            }
        }
    }

    fun updateBilingualTargetLanguage(lang: TranslateLanguage) {
        _bilingualTranslateState.update { it.copy(targetLanguage = lang) }
    }

    fun updateBilingualExtraText(text: String) {
        _bilingualTranslateState.update { it.copy(extraText = text) }
    }

    fun generateBilingualNow() {
        val s = _bilingualTranslateState.value
        if (s.sourcePreviewPath == null && s.extraText.isBlank()) {
            _bilingualTranslateState.update { it.copy(errorMessage = "Çeviri için görsel seçin veya metin girin.") }
            return
        }
        viewModelScope.launch {
            _bilingualTranslateState.update { it.copy(isLoading = true, errorMessage = null) }
            val bmp = withContext(Dispatchers.IO) {
                s.sourcePreviewPath?.let { DocumentImageProcessor.loadBitmapFromFile(it, 1536) }
            }
            val outcome = try {
                aiAnalyzer.generateBilingualTranslation(
                    sourceBitmap = bmp,
                    extraText = s.extraText,
                    documentTitle = s.documentTitle,
                    targetLanguage = s.targetLanguage
                )
            } finally {
                bmp?.recycle()
            }
            when (outcome) {
                is AiBilingualOutcome.Success -> {
                    _bilingualTranslateState.update {
                        it.copy(isLoading = false, result = outcome.result, errorMessage = null)
                    }
                }
                is AiBilingualOutcome.Error -> {
                    _bilingualTranslateState.update {
                        it.copy(isLoading = false, errorMessage = outcome.message)
                    }
                }
            }
        }
    }

    fun buildBilingualExportText(): String {
        val res = _bilingualTranslateState.value.result ?: return ""
        return buildString {
            appendLine(res.documentTitle)
            appendLine("${res.detectedSourceLanguage} → ${res.targetLanguageLabel}")
            appendLine()
            if (res.comparativeSummary.isNotBlank()) {
                appendLine("=== KARŞILAŞTIRMALI ÖZET ===")
                appendLine(res.comparativeSummary)
                appendLine()
            }
            if (res.keyPointsAndNuances.isNotEmpty()) {
                appendLine("=== KRİTİK MADDELER & NÜANSLAR ===")
                res.keyPointsAndNuances.forEach { appendLine("• $it") }
                appendLine()
            }
            if (res.sections.isNotEmpty()) {
                appendLine("=== YAN YANA BÖLÜMLER ===")
                res.sections.forEach { sec ->
                    appendLine("[Bölüm ${sec.sectionIndex}]")
                    appendLine("Orijinal: ${sec.sourceParagraph}")
                    appendLine("Çeviri:   ${sec.translatedParagraph}")
                    if (sec.note.isNotBlank()) appendLine("Not:      ${sec.note}")
                    appendLine()
                }
            }
        }.trim()
    }

    fun shareBilingualAsTxt() {
        val text = buildBilingualExportText()
        if (text.isBlank()) return
        val context = getApplication<Application>()
        viewModelScope.launch {
            val file = withContext(Dispatchers.IO) {
                val out = File(DocumentImageProcessor.getExportDir(context), "Iki_Dilli_Ceviri_${System.currentTimeMillis()}.txt")
                out.writeText(text, Charsets.UTF_8)
                out
            }
            PdfExporter.shareFile(context, file, "text/plain", "İki Dilli Çeviri & Özet")
        }
    }

    fun saveBilingualToDocumentNotes() {
        val s = _bilingualTranslateState.value
        val docId = s.documentId ?: return
        val formatted = buildBilingualExportText()
        if (formatted.isBlank()) return
        viewModelScope.launch {
            repository.updateExtractedText(docId, formatted)
            _toastMessage.tryEmit("İki dilli çeviri belge metnine kaydedildi")
        }
    }

    // --- Uniform A4 PDF Page Normalizer ---
    fun clearPdfNormalizerState() {
        _pdfNormalizerState.value = PdfPageNormalizerUiState()
    }

    fun loadPdfForNormalizerUri(uri: Uri) {
        val context = getApplication<Application>()
        viewModelScope.launch {
            _pdfNormalizerState.update { it.copy(isLoading = true, errorMessage = null, lastExportedFile = null) }
            val result = withContext(Dispatchers.IO) {
                PdfPageNormalizerHelper.inspectPdfUri(context, uri)
            }
            when (result) {
                is PdfNormalizeLoadResult.Success -> {
                    _pdfNormalizerState.update {
                        it.copy(
                            documentId = null,
                            sourcePdfPath = result.tempSourcePath,
                            sourceName = result.displayName,
                            pageCount = result.pageCount,
                            sourceSizeBytes = result.sizeBytes,
                            pages = result.pages,
                            distinctSizeCount = result.distinctSizeCount,
                            isLoading = false,
                            errorMessage = null
                        )
                    }
                }
                is PdfNormalizeLoadResult.Error -> {
                    _pdfNormalizerState.update {
                        it.copy(isLoading = false, errorMessage = result.message)
                    }
                }
            }
        }
    }

    fun openPdfNormalizerForDocument(doc: DocumentWithPages) {
        val paths = doc.sortedPages.map { it.processedPath }
        if (paths.isEmpty()) {
            _toastMessage.tryEmit("Belgede sayfa bulunmuyor.")
            return
        }
        val context = getApplication<Application>()
        viewModelScope.launch {
            _pdfNormalizerState.value = PdfPageNormalizerUiState(
                documentId = doc.document.id,
                sourceName = "${doc.document.title}.pdf",
                isLoading = true
            )
            val loadResult = withContext(Dispatchers.IO) {
                val readable = paths.map { VaultSecurityManager.resolveReadablePath(context, it) }
                val rawPdf = PdfExporter.generatePdf(
                    context = context,
                    title = doc.document.title,
                    imagePaths = readable,
                    options = PdfExportOptions(
                        pageSize = PdfPageSize.FIT,
                        compression = PdfCompressionPreset.HIGH,
                        customQualityPercent = 92
                    )
                )
                PdfPageNormalizerHelper.inspectPdfFile(context, rawPdf, "${doc.document.title}.pdf").also {
                    rawPdf.delete()
                }
            }
            when (loadResult) {
                is PdfNormalizeLoadResult.Success -> {
                    _pdfNormalizerState.update {
                        it.copy(
                            sourcePdfPath = loadResult.tempSourcePath,
                            sourceName = loadResult.displayName,
                            pageCount = loadResult.pageCount,
                            sourceSizeBytes = loadResult.sizeBytes,
                            pages = loadResult.pages,
                            distinctSizeCount = loadResult.distinctSizeCount,
                            isLoading = false,
                            errorMessage = null
                        )
                    }
                }
                is PdfNormalizeLoadResult.Error -> {
                    _pdfNormalizerState.update {
                        it.copy(isLoading = false, errorMessage = loadResult.message)
                    }
                }
            }
        }
    }

    fun updatePdfNormalizerConfig(config: PdfNormalizeConfig) {
        _pdfNormalizerState.update { it.copy(config = config) }
    }

    fun exportNormalizedPdfAndShare() {
        val s = _pdfNormalizerState.value
        val src = s.sourcePdfPath ?: return
        val context = getApplication<Application>()
        viewModelScope.launch {
            _pdfNormalizerState.update { it.copy(isExporting = true, errorMessage = null) }
            val result = withContext(Dispatchers.IO) {
                PdfPageNormalizerHelper.normalizeToA4(
                    context = context,
                    sourcePdfPath = src,
                    baseName = s.sourceName,
                    config = s.config
                )
            }
            when (result) {
                is PdfNormalizeOutputResult.Success -> {
                    _pdfNormalizerState.update {
                        it.copy(
                            isExporting = false,
                            lastExportedFile = result.outputFile,
                            lastExportedSizeBytes = result.sizeBytes
                        )
                    }
                    PdfSecurityHelper.sharePdfFile(context, result.outputFile, s.sourceName.ifBlank { "A4 Hizalı PDF" })
                }
                is PdfNormalizeOutputResult.Error -> {
                    _pdfNormalizerState.update {
                        it.copy(isExporting = false, errorMessage = result.message)
                    }
                }
            }
        }
    }

    fun saveNormalizedPdfToUri(targetUri: Uri) {
        val s = _pdfNormalizerState.value
        val src = s.sourcePdfPath ?: return
        val context = getApplication<Application>()
        viewModelScope.launch {
            _pdfNormalizerState.update { it.copy(isExporting = true, errorMessage = null) }
            val result = withContext(Dispatchers.IO) {
                PdfPageNormalizerHelper.normalizeToA4(
                    context = context,
                    sourcePdfPath = src,
                    baseName = s.sourceName,
                    config = s.config
                )
            }
            when (result) {
                is PdfNormalizeOutputResult.Success -> {
                    val copied = withContext(Dispatchers.IO) {
                        val ok = PdfSecurityHelper.copyPdfToUri(context, result.outputFile, targetUri)
                        ok
                    }
                    _pdfNormalizerState.update {
                        it.copy(
                            isExporting = false,
                            lastExportedFile = result.outputFile,
                            lastExportedSizeBytes = result.sizeBytes
                        )
                    }
                    _toastMessage.tryEmit(if (copied) "Tek tip A4 PDF kaydedildi" else "PDF kaydedilemedi.")
                }
                is PdfNormalizeOutputResult.Error -> {
                    _pdfNormalizerState.update {
                        it.copy(isExporting = false, errorMessage = result.message)
                    }
                }
            }
        }
    }
}
