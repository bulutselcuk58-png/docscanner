package com.example.viewmodel

import android.app.PendingIntent
import android.graphics.Bitmap
import android.net.Uri
import com.example.backup.DriveBackupFile
import com.example.data.PageEntity
import com.example.data.SignatureEntity
import com.example.scanner.AiAnomalyScanResult
import com.example.scanner.AiAudioSummaryResult
import com.example.scanner.AiBilingualStudyResult
import com.example.scanner.AiBilingualTranslateResult
import com.example.scanner.AiBudgetAnalysisResult
import com.example.scanner.AiBusinessCardData
import com.example.scanner.AiContractAnalysis
import com.example.scanner.AiContractRevisionDraft
import com.example.scanner.AiDocumentCompareResult
import com.example.scanner.AiDocumentSummary
import com.example.scanner.AiExtractedDeadline
import com.example.scanner.AiFormExtractResult
import com.example.scanner.AiFormValidationResult
import com.example.scanner.AiKeyEntitiesResult
import com.example.scanner.AiMeetingMinutesResult
import com.example.scanner.AiMultiDocBriefingResult
import com.example.scanner.AiOrganizeSuggestion
import com.example.scanner.AiPlainLanguageResult
import com.example.scanner.AiPresentationResult
import com.example.scanner.AiQuickMessageResult
import com.example.scanner.AiReceiptData
import com.example.scanner.AiStudyPackResult
import com.example.scanner.AiWarrantyGuideResult
import com.example.scanner.ArchiveChatMessage
import com.example.scanner.ArchiveFormWarning
import com.example.scanner.BatchQrSheetLayout
import com.example.scanner.DateFilter
import com.example.scanner.DetectedPiiItem
import com.example.scanner.DocumentCategory
import com.example.scanner.DocumentChatMessage
import com.example.scanner.DocumentQuad
import com.example.scanner.DocumentQualityAuditResult
import com.example.scanner.DocumentWorkflowStatus
import com.example.scanner.ExportImageFormat
import com.example.scanner.ExternalPdfMergeItem
import com.example.scanner.ExtractedPdfImage
import com.example.scanner.ExtractedPdfPageText
import com.example.scanner.FormTemplateType
import com.example.scanner.HandwritingSummaryResult
import com.example.scanner.HandwritingTaskItem
import com.example.scanner.HighResDpiPreset
import com.example.scanner.HighResRenderedPage
import com.example.scanner.OcrEngineMode
import com.example.scanner.OcrRepairMode
import com.example.scanner.OrganizedPdfPage
import com.example.scanner.PdfBookletTrimConfig
import com.example.scanner.PdfCompressLevel
import com.example.scanner.PdfFormAnnotation
import com.example.scanner.PdfFormElementType
import com.example.scanner.PdfFormInkColor
import com.example.scanner.PdfFormSizePreset
import com.example.scanner.PdfImageExtractMode
import com.example.scanner.PdfMetadataField
import com.example.scanner.PdfNormalizeConfig
import com.example.scanner.PdfNormalizedPageInfo
import com.example.scanner.PdfNupConfig
import com.example.scanner.PdfPrivacyPackageConfig
import com.example.scanner.PdfSecurityMode
import com.example.scanner.PdfSplitMode
import com.example.scanner.PdfTargetSizePreset
import com.example.scanner.PdfWatermarkStampConfig
import com.example.scanner.PlainLanguageDomain
import com.example.scanner.PlainLanguageExampleItem
import com.example.scanner.PortfolioPdfConfig
import com.example.scanner.PresentationSlideCount
import com.example.scanner.QuickMessageChannel
import com.example.scanner.QuickMessageTone
import com.example.scanner.RedactionStyle
import com.example.scanner.ReplyDraftPurpose
import com.example.scanner.ReplyDraftTone
import com.example.scanner.ScanFilter
import com.example.scanner.TranslateLanguage
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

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
    val readableImagePath: String? = null,
    val text: String = "",
    val previousTextForUndo: String? = null,
    val activeRepairMode: OcrRepairMode? = null,
    val detectedLanguage: String = "",
    val detectedLanguageCode: String = "",
    val detectedLanguageConfidence: Int = 0,
    val engineMode: OcrEngineMode = OcrEngineMode.ON_DEVICE,
    val isDetectingLanguage: Boolean = false,
    val isFallbackUsed: Boolean = false,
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
    val pendingDriveFileId: String? = null,
    val pendingEncryptedRestoreUri: Uri? = null,
    val encryptedRestoreError: String? = null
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
    val errorMessage: String? = null,
    val revisionDrafts: Map<Int, AiContractRevisionDraft> = emptyMap(),
    val revisingClauseIndex: Int? = null,
    val isGeneratingNegotiationReply: Boolean = false,
    val negotiationReplyText: String = "",
    val revisionError: String? = null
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
    val errorMessage: String? = null,
    val isExtractingTasks: Boolean = false,
    val extractedTasks: List<HandwritingTaskItem> = emptyList(),
    val tasksExtractedOnce: Boolean = false,
    val taskError: String? = null,
    val isGeneratingSummary: Boolean = false,
    val summaryResult: HandwritingSummaryResult? = null,
    val summaryError: String? = null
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
    val pageTexts: List<ExtractedPdfPageText> = emptyList(),
    val selectedTextPages: Set<Int> = emptySet(),
    val errorMessage: String? = null
) {
    val hasSource: Boolean get() = sourceUri != null || sourceDocumentId != null
    val selectedCombinedText: String
        get() = pageTexts
            .filter { it.pageNumber in selectedTextPages && it.text.isNotBlank() }
            .joinToString("\n\n") { page ->
                if (pageTexts.size > 1) "--- Sayfa ${page.pageNumber} ---\n${page.text}" else page.text
            }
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
    val errorMessage: String? = null,
    val isGeneratingTargeted: Boolean = false,
    val targetedPack: AiStudyPackResult? = null,
    val targetedError: String? = null,
    val preferQuizTab: Boolean = false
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
    val documentCategoryKey: String = "",
    val coverPath: String? = null,
    val extractedText: String = "",
    val isLocked: Boolean = false,
    val messages: List<DocumentChatMessage> = emptyList(),
    val isSending: Boolean = false,
    val errorMessage: String? = null,
    val isLikelyForm: Boolean = false,
    val isAuditingForm: Boolean = false,
    val formAuditResult: AiFormValidationResult? = null,
    val formAuditError: String? = null,
    val formWarningDismissed: Boolean = false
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
    val isAutoDetectingEdges: Boolean = false,
    val isWarping: Boolean = false,
    val perspectivePhaseLabel: String = "",
    val aiState: AiCornerUiState = AiCornerUiState.Idle,
    val aiApplied: Boolean = false,
    val autoDeskewOnWarp: Boolean = true,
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
    val shadowStrength: Float = 1f,
    val thresholdBias: Float = 0f,
    val fineTiltDegrees: Float = 0f,
    val fineShearX: Float = 0f,
    val isProcessing: Boolean = false,
    val isCleaningWithAi: Boolean = false,
    val aiCleanupStatusText: String = "",
    val aiCleanupError: String? = null,
    val canUndoAiCleanup: Boolean = false,
    val isSaving: Boolean = false,
    val documentTitle: String = "",
    val documentCategory: DocumentCategory = DocumentCategory.OTHER,
    val tags: List<String> = emptyList(),
    val isSuggestingMetadata: Boolean = false,
    val targetFolderId: Long? = null,
    val hasExplicitFolderSelection: Boolean = false,
    val targetStatus: DocumentWorkflowStatus = DocumentWorkflowStatus.NONE,
    val classificationLabel: String = "",
    val classificationConfidence: Int = 0,
    val classificationRationale: String = "",
    val autoSuggestedFolderName: String? = null,
    val autoSuggestedFolderWillCreate: Boolean = false,
    val autoSuggestedFolderColorHex: String = "#0F766E"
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
    val errorMessage: String? = null,
    val isGeneratingExamples: Boolean = false,
    val examples: List<PlainLanguageExampleItem> = emptyList(),
    val examplesError: String? = null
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
    val targetPreset: PdfTargetSizePreset = PdfTargetSizePreset.NONE,
    val customTargetMb: Float = 2.0f,
    val grayscale: Boolean = false,
    val customJpegQuality: Int = PdfCompressLevel.BALANCED.jpegQuality,
    val isLoadingSource: Boolean = false,
    val isCompressing: Boolean = false,
    val compressedFile: File? = null,
    val compressedSizeBytes: Long = 0L,
    val lastTargetBytes: Long = 0L,
    val hitTargetSize: Boolean = true,
    val appliedQuality: Int = PdfCompressLevel.BALANCED.jpegQuality,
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
    val activeRecordId: String? = null,
    val documentTitle: String = "",
    val sourcePreviewPath: String? = null,
    val extraText: String = "",
    val audioFilePath: String? = null,
    val audioDisplayName: String = "",
    val audioMimeType: String = "audio/mp4",
    val isRecordingAudio: Boolean = false,
    val recordingStartedAtMs: Long = 0L,
    val isLoading: Boolean = false,
    val result: AiMeetingMinutesResult? = null,
    val completedActionIndices: Set<Int> = emptySet(),
    val linkedDocumentId: Long? = null,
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
    val sourceAspectRatio: Float = 0.75f,
    val items: List<DetectedPiiItem> = emptyList(),
    val undoStack: List<List<DetectedPiiItem>> = emptyList(),
    val redoStack: List<List<DetectedPiiItem>> = emptyList(),
    val isManualDrawMode: Boolean = false,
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
    val errorMessage: String? = null,
    val isValidating: Boolean = false,
    val validationResult: AiFormValidationResult? = null,
    val validationError: String? = null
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
    val result: AiBilingualTranslateResult? = null,
    val favoriteSectionIndices: Set<Int> = emptySet(),
    val isGeneratingStudy: Boolean = false,
    val studyResult: AiBilingualStudyResult? = null,
    val studyError: String? = null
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

data class AnomalyAuditUiState(
    val documentId: Long? = null,
    val documentTitle: String = "",
    val sourcePreviewPath: String? = null,
    val extraText: String = "",
    val isLoading: Boolean = false,
    val result: AiAnomalyScanResult? = null,
    val errorMessage: String? = null,
    val reviewedFindingIds: Set<String> = emptySet(),
    val isGeneratingDispute: Boolean = false,
    val disputeLetterText: String = "",
    val disputeError: String? = null
)

data class PdfNupLayoutUiState(
    val documentId: Long? = null,
    val sourcePdfPath: String? = null,
    val sourceName: String = "",
    val pageCount: Int = 0,
    val sourceSizeBytes: Long = 0L,
    val sourceMostlyLandscape: Boolean = false,
    val config: PdfNupConfig = PdfNupConfig(),
    val isLoading: Boolean = false,
    val isExporting: Boolean = false,
    val lastExportedFile: File? = null,
    val lastExportedSizeBytes: Long = 0L,
    val errorMessage: String? = null
)

data class PdfPrivacyPackagerUiState(
    val documentId: Long? = null,
    val sourcePdfPath: String? = null,
    val sourceName: String = "",
    val pageCount: Int = 0,
    val sourceSizeBytes: Long = 0L,
    val metadataFields: List<PdfMetadataField> = emptyList(),
    val hasXmpMetadata: Boolean = false,
    val annotationCount: Int = 0,
    val hasFormFields: Boolean = false,
    val isEncrypted: Boolean = false,
    val config: PdfPrivacyPackageConfig = PdfPrivacyPackageConfig(),
    val isLoading: Boolean = false,
    val isPackaging: Boolean = false,
    val lastPackagedFile: File? = null,
    val lastPackagedSizeBytes: Long = 0L,
    val lastSummaryText: String = "",
    val errorMessage: String? = null
)

data class ReceiptBudgetAiUiState(
    val monthlyBudgetInput: String = "",
    val isLoading: Boolean = false,
    val analyzedCurrency: String = "TL",
    val result: AiBudgetAnalysisResult? = null,
    val errorMessage: String? = null
)

data class PdfBookletTrimUiState(
    val documentId: Long? = null,
    val sourcePdfPath: String? = null,
    val sourceName: String = "",
    val pageCount: Int = 0,
    val sourceSizeBytes: Long = 0L,
    val config: PdfBookletTrimConfig = PdfBookletTrimConfig(),
    val isLoading: Boolean = false,
    val isExporting: Boolean = false,
    val lastExportedFile: File? = null,
    val lastExportedSizeBytes: Long = 0L,
    val lastSummaryText: String = "",
    val errorMessage: String? = null
)

data class FilesAiOrganizeUiState(
    val isVisible: Boolean = false,
    val isLoading: Boolean = false,
    val isApplying: Boolean = false,
    val suggestions: List<AiOrganizeSuggestion> = emptyList(),
    val errorMessage: String? = null
)

data class PdfFormFillUiState(
    val documentId: Long? = null,
    val sourcePdfPath: String? = null,
    val sourceName: String = "",
    val pageCount: Int = 0,
    val sourceSizeBytes: Long = 0L,
    val currentPageIndex: Int = 0,
    val previewImagePath: String? = null,
    val pageAspectRatio: Float = 595.28f / 841.89f,
    val annotations: List<PdfFormAnnotation> = emptyList(),
    val activeTool: PdfFormElementType = PdfFormElementType.TEXT,
    val draftText: String = "",
    val draftDateText: String = SimpleDateFormat("dd.MM.yyyy", Locale.forLanguageTag("tr-TR")).format(Date()),
    val draftStampText: String = "ONAYLANDI",
    val activeInkColor: PdfFormInkColor = PdfFormInkColor.NAVY,
    val activeSizePreset: PdfFormSizePreset = PdfFormSizePreset.MEDIUM,
    val selectedAnnotationId: String? = null,
    val isLoading: Boolean = false,
    val isExporting: Boolean = false,
    val lastExportedFile: File? = null,
    val lastExportedSizeBytes: Long = 0L,
    val errorMessage: String? = null
)

data class ArchiveAssistantUiState(
    val messages: List<ArchiveChatMessage> = emptyList(),
    val selectedCategory: DocumentCategory = DocumentCategory.ALL,
    val selectedFolderId: Long? = null,
    val isSending: Boolean = false,
    val scopedDocCount: Int = 0,
    val totalArchiveCount: Int = 0,
    val errorMessage: String? = null,
    val formMissingAlerts: List<ArchiveFormWarning> = emptyList(),
    val isScanningFormWarnings: Boolean = false,
    val formWarningsDismissed: Boolean = false,
    val scannedFormCount: Int = 0
)

data class SignaturePlacementState(
    val documentId: Long,
    val page: PageEntity,
    val selectedSignature: SignatureEntity? = null,
    val allPages: List<PageEntity> = listOf(page),
    val selectedPageIds: Set<Long> = setOf(page.id),
    val isApplyingBatch: Boolean = false,
    val batchProgressCurrent: Int = 0,
    val batchProgressTotal: Int = 0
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
