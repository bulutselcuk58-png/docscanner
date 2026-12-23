package com.example.viewmodel

import android.app.Application
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.backup.BackupArchiveManager
import com.example.backup.DriveAuthOutcome
import com.example.backup.DriveBackupFile
import com.example.backup.FirestoreSyncRepository
import com.example.backup.FirestoreSyncUiState
import com.example.backup.GoogleDriveBackupClient
import com.example.backup.OperationType
import com.example.backup.attemptAutoSignIn
import com.example.backup.friendlyFirestoreErrorMessage
import com.example.backup.handleFirestoreError
import com.example.backup.onGoogleSignInClicked
import com.example.backup.signOutFromFirebase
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
import com.example.scanner.AiContractClause
import com.example.scanner.AiContractOutcome
import com.example.scanner.AiContractRevisionDraft
import com.example.scanner.AiContractRevisionOutcome
import com.example.scanner.AiCornerOutcome
import com.example.scanner.AiDeadlineOutcome
import com.example.scanner.AiDocumentAnalyzer
import com.example.scanner.AiDocumentCompareResult
import com.example.scanner.AiDocumentSummary
import com.example.scanner.AiExtractedDeadline
import com.example.scanner.AiHandwritingOutcome
import com.example.scanner.AiHandwritingSummaryOutcome
import com.example.scanner.AiHandwritingTasksOutcome
import com.example.scanner.HandwritingSummaryResult
import com.example.scanner.HandwritingTaskItem
import com.example.scanner.TablePdfExporter
import com.example.scanner.AiImageCleanupOutcome
import com.example.scanner.AiKeyEntitiesOutcome
import com.example.scanner.AiKeyEntitiesResult
import com.example.scanner.AiMeetingMinutesOutcome
import com.example.scanner.AiMeetingMinutesResult
import com.example.scanner.AiMetadataOutcome
import com.example.scanner.AiOcrOutcome
import com.example.scanner.AiOcrResult
import com.example.scanner.AiPiiOutcome
import com.example.scanner.AiPlainExamplesOutcome
import com.example.scanner.AiPlainLanguageOutcome
import com.example.scanner.AiPlainLanguageResult
import com.example.scanner.AiFormValidationOutcome
import com.example.scanner.AiFormValidationResult
import com.example.scanner.ArchiveFormWarning
import com.example.scanner.FormValidationIssue
import com.example.scanner.BatchSecureArchivePdfConfig
import com.example.scanner.BatchSecureArchivePdfExporter
import com.example.scanner.AnomalyAuditPdfExporter
import com.example.scanner.ArchiveStatsPdfExporter
import com.example.scanner.ArchiveStatsPdfPayload
import com.example.scanner.BookmarkedPagesPdfExporter
import com.example.scanner.CatalogPdfExporter
import com.example.scanner.ContactsDirectoryStore
import com.example.scanner.ContractAnalysisPdfExporter
import com.example.scanner.DirectoryExportHelper
import com.example.scanner.DocumentComparePdfExporter
import com.example.scanner.InventoryItem
import com.example.scanner.InventoryStore
import com.example.scanner.MeetingAudioRecorder
import com.example.scanner.MeetingMinutesPdfExporter
import com.example.scanner.MeetingRecordsStore
import com.example.scanner.OfficialLetterPdfExporter
import com.example.scanner.OpenMeetingTasksPdfExporter
import com.example.scanner.PageBookmarkStore
import com.example.scanner.QuizAttemptRecord
import com.example.scanner.QuizHistoryStore
import com.example.scanner.QuizPdfExporter
import com.example.scanner.SavedContactRecord
import com.example.scanner.WeeklyControlSummaryPdfExporter
import com.example.scanner.PlainLanguageExampleItem
import com.example.scanner.ReceiptPdfReportPayload
import com.example.scanner.ReceiptReportPdfExporter
import com.example.scanner.SavedMeetingRecord
import com.example.scanner.AiQuickMessageOutcome
import com.example.scanner.AiQuickMessageResult
import com.example.scanner.AiReceiptData
import com.example.scanner.AiReceiptOutcome
import com.example.scanner.AiReplyDraftOutcome
import com.example.scanner.AiArchiveAskOutcome
import com.example.scanner.AiSearchableOcrOutcome
import com.example.scanner.AiStudyPackOutcome
import com.example.scanner.AiStudyPackResult
import com.example.scanner.AiSummaryOutcome
import com.example.scanner.AiTableOutcome
import com.example.scanner.AiTextOutcome
import com.example.scanner.AiWarrantyGuideOutcome
import com.example.scanner.AiWarrantyGuideResult
import com.example.scanner.ArchiveChatMessage
import com.example.scanner.ArchiveCitation
import com.example.scanner.ArchiveDocContext
import com.example.scanner.AutoLockTimeout
import com.example.scanner.CalendarEventHelper
import com.example.scanner.CaptureMode
import com.example.scanner.ContractClauseSeverity
import com.example.scanner.ContractRiskLevel
import com.example.scanner.DateFilter
import com.example.scanner.DeadlineEventType
import com.example.scanner.DetectedPiiItem
import com.example.scanner.DocumentCategory
import com.example.scanner.formatPdfExportFilename
import com.example.scanner.DocumentChatMessage
import com.example.scanner.DocumentChecklistItem
import com.example.scanner.DocumentEdgeDetector
import com.example.scanner.DocumentImageProcessor
import com.example.scanner.DocumentQuad
import com.example.scanner.DocumentToolsUtils
import com.example.scanner.DocumentWorkflowStatus
import com.example.scanner.DocxExporter
import com.example.scanner.ExternalShareMode
import com.example.scanner.ExternalPdfMergeItem
import com.example.scanner.ExternalPdfMergeResult
import com.example.scanner.ExternalPdfMergerHelper
import com.example.scanner.ExternalPdfSplitterHelper
import com.example.scanner.ExtractedPdfImage
import com.example.scanner.ExtractedPdfPageText
import com.example.scanner.NamingTemplate
import com.example.scanner.SavedPdfExportProfile
import com.example.scanner.NormalizedRectBox
import com.example.scanner.NormalizedStroke
import com.example.scanner.NormalizedTextStamp
import com.example.scanner.OcrRepairMode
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
import com.example.scanner.AiOpticalRestoreMode
import com.example.scanner.PdfMetadataField
import com.example.scanner.PdfOrganizeLoadResult
import com.example.scanner.PdfOrganizeSaveResult
import com.example.scanner.PdfPageLayoutMode
import com.example.scanner.PdfPageOrganizerHelper
import com.example.scanner.PdfPageSize
import com.example.scanner.PdfPrivacyInspectResult
import com.example.scanner.PdfPrivacyPackageConfig
import com.example.scanner.PdfPrivacyPackageResult
import com.example.scanner.PdfPrivacyPackagerHelper
import com.example.scanner.PdfSecurityHelper
import com.example.scanner.PdfSecurityMode
import com.example.scanner.PdfSecurityResult
import com.example.scanner.PdfSplitLoadResult
import com.example.scanner.PdfSplitMode
import com.example.scanner.PdfSplitOutputResult
import com.example.scanner.PdfTargetSizePreset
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
import com.example.scanner.PiiCategory
import com.example.scanner.ReadingPdfExporter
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
import com.example.scanner.AiBilingualStudyOutcome
import com.example.scanner.AiBilingualStudyResult
import com.example.scanner.AiBilingualTranslateResult
import com.example.scanner.BilingualPdfExporter
import com.example.scanner.PdfNormalizeConfig
import com.example.scanner.PdfNormalizeLoadResult
import com.example.scanner.PdfNormalizeOutputResult
import com.example.scanner.PdfNormalizedPageInfo
import com.example.scanner.PdfPageNormalizerHelper
import com.example.scanner.AiAnomalyScanOutcome
import com.example.scanner.AiAnomalyScanResult
import com.example.scanner.PdfNupConfig
import com.example.scanner.PdfNupLayoutHelper
import com.example.scanner.PdfNupLoadResult
import com.example.scanner.PdfNupOutputResult
import com.example.scanner.AiBudgetAnalysisOutcome
import com.example.scanner.AiBudgetAnalysisResult
import com.example.scanner.PdfBookletLoadResult
import com.example.scanner.PdfBookletOutputResult
import com.example.scanner.PdfBookletTrimConfig
import com.example.scanner.PdfBookletTrimHelper
import com.example.scanner.AiBatchOrganizeOutcome
import com.example.scanner.AiOrganizeDocInput
import com.example.scanner.AiOrganizeSuggestion
import com.example.scanner.PdfFormAnnotation
import com.example.scanner.PdfFormElementType
import com.example.scanner.PdfFormExportResult
import com.example.scanner.PdfFormFillHelper
import com.example.scanner.PdfFormInkColor
import com.example.scanner.PdfFormLoadResult
import com.example.scanner.PdfFormSizePreset
import com.example.scanner.parseFlexibleAmount
import com.example.core.FirebaseRuntimeHelper
import com.example.widget.DocScannerWidgetProvider
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import com.example.ui.components.matchesDocumentTurkishQuery
import kotlinx.coroutines.flow.first
import com.example.ui.components.matchesDocumentTurkishQuery
import kotlinx.coroutines.flow.first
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
    val readableImagePath: String? = null,
    val text: String = "",
    val previousTextForUndo: String? = null,
    val activeRepairMode: OcrRepairMode? = null,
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
    val aiCleanupStatusText: String = "",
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
    val draftDateText: String = SimpleDateFormat("dd.MM.yyyy", Locale("tr", "TR")).format(Date()),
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

    private val meetingAudioRecorder by lazy { MeetingAudioRecorder(getApplication()) }
    private val _meetingRecords = MutableStateFlow<List<SavedMeetingRecord>>(emptyList())
    val meetingRecords: StateFlow<List<SavedMeetingRecord>> = _meetingRecords.asStateFlow()

    private val _pageBookmarks = MutableStateFlow<Map<Long, Set<Long>>>(emptyMap())
    val pageBookmarks: StateFlow<Map<Long, Set<Long>>> = _pageBookmarks.asStateFlow()

    private val _quizHistory = MutableStateFlow<List<QuizAttemptRecord>>(emptyList())
    val quizHistory: StateFlow<List<QuizAttemptRecord>> = _quizHistory.asStateFlow()

    private val _personalStudyPlan = MutableStateFlow("")
    val personalStudyPlan: StateFlow<String> = _personalStudyPlan.asStateFlow()

    private val _isGeneratingStudyPlan = MutableStateFlow(false)
    val isGeneratingStudyPlan: StateFlow<Boolean> = _isGeneratingStudyPlan.asStateFlow()

    private val _archiveInsightText = MutableStateFlow("")
    val archiveInsightText: StateFlow<String> = _archiveInsightText.asStateFlow()

    private val _isGeneratingArchiveInsight = MutableStateFlow(false)
    val isGeneratingArchiveInsight: StateFlow<Boolean> = _isGeneratingArchiveInsight.asStateFlow()

    private val _controlPriorityText = MutableStateFlow("")
    val controlPriorityText: StateFlow<String> = _controlPriorityText.asStateFlow()

    private val _isGeneratingControlPriority = MutableStateFlow(false)
    val isGeneratingControlPriority: StateFlow<Boolean> = _isGeneratingControlPriority.asStateFlow()

    private val _inventoryItems = MutableStateFlow<List<InventoryItem>>(emptyList())
    val inventoryItems: StateFlow<List<InventoryItem>> = _inventoryItems.asStateFlow()

    private val _isAiExtractingInventory = MutableStateFlow(false)
    val isAiExtractingInventory: StateFlow<Boolean> = _isAiExtractingInventory.asStateFlow()

    private val _savedContacts = MutableStateFlow<List<SavedContactRecord>>(emptyList())
    val savedContacts: StateFlow<List<SavedContactRecord>> = _savedContacts.asStateFlow()

    private val _contactFollowUpDraft = MutableStateFlow("")
    val contactFollowUpDraft: StateFlow<String> = _contactFollowUpDraft.asStateFlow()

    private val _isDraftingFollowUp = MutableStateFlow(false)
    val isDraftingFollowUp: StateFlow<Boolean> = _isDraftingFollowUp.asStateFlow()

    private val _templateFilledBody = MutableStateFlow("")
    val templateFilledBody: StateFlow<String> = _templateFilledBody.asStateFlow()

    private val _isFillingTemplate = MutableStateFlow(false)
    val isFillingTemplate: StateFlow<Boolean> = _isFillingTemplate.asStateFlow()

    private val _usageProfile = MutableStateFlow("BUSINESS")
    val usageProfile: StateFlow<String> = _usageProfile.asStateFlow()

    private val _isAutoTagging = MutableStateFlow(false)
    val isAutoTagging: StateFlow<Boolean> = _isAutoTagging.asStateFlow()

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

    private val _anomalyAuditState = MutableStateFlow(AnomalyAuditUiState())
    val anomalyAuditState: StateFlow<AnomalyAuditUiState> = _anomalyAuditState.asStateFlow()

    private val _pdfNupState = MutableStateFlow(PdfNupLayoutUiState())
    val pdfNupState: StateFlow<PdfNupLayoutUiState> = _pdfNupState.asStateFlow()

    private val _pdfPrivacyState = MutableStateFlow(PdfPrivacyPackagerUiState())
    val pdfPrivacyState: StateFlow<PdfPrivacyPackagerUiState> = _pdfPrivacyState.asStateFlow()

    private val _receiptBudgetAiState = MutableStateFlow(ReceiptBudgetAiUiState())
    val receiptBudgetAiState: StateFlow<ReceiptBudgetAiUiState> = _receiptBudgetAiState.asStateFlow()

    private val _pdfBookletState = MutableStateFlow(PdfBookletTrimUiState())
    val pdfBookletState: StateFlow<PdfBookletTrimUiState> = _pdfBookletState.asStateFlow()

    private val _filesAiOrganizeState = MutableStateFlow(FilesAiOrganizeUiState())
    val filesAiOrganizeState: StateFlow<FilesAiOrganizeUiState> = _filesAiOrganizeState.asStateFlow()

    private val _pdfFormFillState = MutableStateFlow(PdfFormFillUiState())
    val pdfFormFillState: StateFlow<PdfFormFillUiState> = _pdfFormFillState.asStateFlow()

    private val _archiveAssistantState = MutableStateFlow(ArchiveAssistantUiState())
    val archiveAssistantState: StateFlow<ArchiveAssistantUiState> = _archiveAssistantState.asStateFlow()

    val workflowPresets: StateFlow<List<ScanWorkflowPreset>> = workflowPresetsStore.presets
    private val _activeWorkflowPreset = MutableStateFlow<ScanWorkflowPreset?>(null)
    val activeWorkflowPreset: StateFlow<ScanWorkflowPreset?> = _activeWorkflowPreset.asStateFlow()

    private val _batchFilterState = MutableStateFlow(BatchFilterUiState())
    val batchFilterState: StateFlow<BatchFilterUiState> = _batchFilterState.asStateFlow()

    private val _documentChatState = MutableStateFlow(DocumentChatUiState())
    val documentChatState: StateFlow<DocumentChatUiState> = _documentChatState.asStateFlow()

    private val _ocrIndexState = MutableStateFlow(OcrIndexUiState())
    val ocrIndexState: StateFlow<OcrIndexUiState> = _ocrIndexState.asStateFlow()

    private val _firestoreSyncState = MutableStateFlow(
        FirestoreSyncUiState(
            isCloudAvailable = FirebaseRuntimeHelper.ensureInitialized(getApplication())
        )
    )
    val firestoreSyncState: StateFlow<FirestoreSyncUiState> = _firestoreSyncState.asStateFlow()

    private var isAuthListenerAttached = false
    private var cachedFirestoreSyncRepo: FirestoreSyncRepository? = null

    private fun getFirebaseAuth(): FirebaseAuth? {
        return runCatching {
            val auth = FirebaseRuntimeHelper.safeFirebaseAuthOrNull(getApplication())
            if (auth != null && !isAuthListenerAttached) {
                auth.addAuthStateListener(firebaseAuthStateListener)
                isAuthListenerAttached = true
            }
            val available = auth != null
            if (_firestoreSyncState.value.isCloudAvailable != available) {
                _firestoreSyncState.update { it.copy(isCloudAvailable = available) }
            }
            auth
        }.getOrNull()
    }

    private fun getFirestoreSyncRepo(): FirestoreSyncRepository? {
        cachedFirestoreSyncRepo?.let { return it }
        if (!FirebaseRuntimeHelper.ensureInitialized(getApplication())) return null
        return runCatching {
            FirestoreSyncRepository(getApplication()).also { cachedFirestoreSyncRepo = it }
        }.getOrNull()
    }
    private var cloudObserversJob: Job? = null
    private var autoFirestoreSyncJob: Job? = null
    private var activeObservedUid: String? = null
    private val firebaseAuthStateListener = FirebaseAuth.AuthStateListener { auth ->
        val user = auth.currentUser
        if (user != null && user.uid.isNotBlank()) {
            _firestoreSyncState.update {
                it.copy(
                    userId = user.uid,
                    userEmail = user.email.orEmpty(),
                    userDisplayName = user.displayName.orEmpty(),
                    isSigningIn = false
                )
            }
            startCloudObserversForUser(user.uid)
        } else {
            stopCloudObserversSync()
            _firestoreSyncState.update {
                it.copy(
                    userId = null,
                    userEmail = "",
                    userDisplayName = "",
                    isSigningIn = false,
                    isCloudLoading = false,
                    cloudDocuments = emptyList(),
                    cloudFolders = emptyList()
                )
            }
        }
    }

    private var batchOcrJob: Job? = null
    private var ocrIndexJob: Job? = null
    private var autoBackupJob: Job? = null
    private var documentFormAuditJob: Job? = null
    private var archiveFormScanJob: Job? = null
    private var lastBackgroundedAtMs: Long = 0L
    private var lastVaultActivityMs: Long = 0L

    init {
        getFirebaseAuth()
        viewModelScope.launch {
            runCatching {
                val loaded = settingsPrefs.settings.first()
                val retentionDays = loaded.trashRetentionDays
                val retentionMs = retentionDays.coerceAtLeast(1) * 24L * 60L * 60L * 1000L
                repository.purgeExpiredTrash(retentionMs)
                if (loaded.monthlyReceiptBudgetLimit > 0.0 && _receiptBudgetAiState.value.monthlyBudgetInput.isBlank()) {
                    val formatted = if (loaded.monthlyReceiptBudgetLimit % 1.0 == 0.0) {
                        loaded.monthlyReceiptBudgetLimit.toLong().toString()
                    } else {
                        String.format(Locale.US, "%.2f", loaded.monthlyReceiptBudgetLimit)
                    }
                    _receiptBudgetAiState.update { it.copy(monthlyBudgetInput = formatted) }
                }
            }
        }
        viewModelScope.launch(Dispatchers.IO) {
            _meetingRecords.value = MeetingRecordsStore.loadAll(getApplication())
            _pageBookmarks.value = PageBookmarkStore.loadAll(getApplication())
            _quizHistory.value = QuizHistoryStore.loadAll(getApplication())
            _inventoryItems.value = InventoryStore.loadAll(getApplication())
            _savedContacts.value = ContactsDirectoryStore.loadAll(getApplication())
            val prefs = getApplication<Application>().getSharedPreferences("docscanner_profile_prefs", android.content.Context.MODE_PRIVATE)
            _usageProfile.value = prefs.getString("usage_profile", "BUSINESS") ?: "BUSINESS"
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
            val matchesQuery = matchesDocumentTurkishQuery(
                title = d.title,
                extractedText = d.extractedText,
                tags = d.tags,
                merchant = d.receiptMerchant,
                query = trimmedQuery,
                ocrOnly = ocrOnly
            )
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

    data class UndoDeleteEvent(val message: String, val docIds: Set<Long>)

    private val _undoDeleteEvent = MutableSharedFlow<UndoDeleteEvent>(extraBufferCapacity = 4)
    val undoDeleteEvent = _undoDeleteEvent.asSharedFlow()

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
            val missing = com.example.ui.components.filterDocumentsMissingOcr(allDocs)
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
            } catch (ce: kotlinx.coroutines.CancellationException) {
                throw ce
            } finally {
                _ocrIndexState.value = OcrIndexUiState()
            }
        }
    }

    fun cancelMissingOcrIndexing() {
        val job = ocrIndexJob ?: return
        if (job.isActive) {
            job.cancel()
            _ocrIndexState.value = OcrIndexUiState()
            _toastMessage.tryEmit("Toplu OCR taraması durduruldu")
        }
    }

    fun dismissStaleBackupReminder() {
        viewModelScope.launch {
            settingsPrefs.dismissStaleBackupReminder(System.currentTimeMillis())
        }
    }

    fun setBackupReminderDays(days: Int) {
        viewModelScope.launch {
            settingsPrefs.setBackupReminderDays(days)
            val label = com.example.ui.components.formatBackupReminderIntervalLabel(days)
            _toastMessage.tryEmit("Yedekleme hatırlatması: $label")
        }
    }

    fun setTrashRetentionDays(days: Int) {
        viewModelScope.launch {
            settingsPrefs.setTrashRetentionDays(days)
            val retentionMs = days.coerceIn(7, 60) * 24L * 60L * 60L * 1000L
            val purged = runCatching { repository.purgeExpiredTrash(retentionMs) }.getOrDefault(0)
            refreshStorageStats()
            val msg = if (purged > 0) {
                "Çöp kutusu süresi $days gün oldu ($purged eski belge temizlendi)"
            } else {
                "Çöp kutusu saklama süresi $days gün olarak ayarlandı"
            }
            _toastMessage.tryEmit(msg)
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
        initialFilter: ScanFilter? = null,
        autoPerspectiveShadowFix: Boolean = false,
        instantOneTapEnhance: Boolean = false,
        onNavigateToCrop: () -> Unit,
        onNavigateToOcr: () -> Unit = {},
        onNavigateToEnhance: () -> Unit = {}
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

            // Direct OCR capture shortcut (with optional one-tap perspective & shadow normalization)
            if (_captureMode.value == CaptureMode.OCR) {
                val ocrReadyBitmap = if (autoPerspectiveShadowFix || instantOneTapEnhance) {
                    withContext(Dispatchers.Default) {
                        val detQuad = if (liveQuad != null && liveQuad.area() in 0.14f..0.96f) {
                            liveQuad
                        } else {
                            val det = DocumentEdgeDetector.detectFromBitmap(bitmap)
                            if (det.detected && det.quad.area() in 0.18f..0.96f) det.quad else null
                        }
                        val baseForFix = if (detQuad != null) {
                            DocumentImageProcessor.warpPerspective(bitmap, detQuad, quality.maxDimPx)
                        } else {
                            bitmap
                        }
                        val fixed = DocumentImageProcessor.oneTapFixPerspectiveAndShadows(baseForFix)
                        if (baseForFix !== bitmap && baseForFix !== fixed) baseForFix.recycle()
                        fixed
                    }
                } else {
                    bitmap
                }
                val saved = withContext(Dispatchers.IO) {
                    DocumentImageProcessor.saveBitmapAsJpeg(
                        ocrReadyBitmap,
                        DocumentImageProcessor.getTempDir(context),
                        prefix = "ocr",
                        quality = quality.jpegQuality
                    )
                }
                if (ocrReadyBitmap !== bitmap && !ocrReadyBitmap.isRecycled) ocrReadyBitmap.recycle()
                if (!bitmap.isRecycled) bitmap.recycle()
                openOcrForImagePath(saved.absolutePath, title = "OCR Tarama", documentId = null)
                onNavigateToOcr()
                return@launch
            }

            // Dual-sided ID card mode: capture front, then back, stitch neatly onto A4
            if (_captureMode.value == CaptureMode.ID) {
                val idReadyBitmap = if (autoPerspectiveShadowFix || instantOneTapEnhance) {
                    withContext(Dispatchers.Default) {
                        val detQuad = if (liveQuad != null && liveQuad.area() in 0.14f..0.95f) {
                            liveQuad
                        } else {
                            val det = DocumentEdgeDetector.detectFromBitmap(bitmap)
                            if (det.detected && det.quad.area() in 0.16f..0.95f) det.quad else null
                        }
                        val warped = if (detQuad != null) {
                            DocumentImageProcessor.warpPerspective(bitmap, detQuad, quality.maxDimPx)
                        } else {
                            bitmap
                        }
                        val fixed = DocumentImageProcessor.oneTapFixPerspectiveAndShadows(warped)
                        if (warped !== bitmap && warped !== fixed) warped.recycle()
                        fixed
                    }
                } else {
                    bitmap
                }
                val tempSaved = withContext(Dispatchers.IO) {
                    DocumentImageProcessor.saveBitmapAsJpeg(
                        idReadyBitmap,
                        DocumentImageProcessor.getTempDir(context),
                        prefix = "id",
                        quality = quality.jpegQuality
                    )
                }
                val firstPath = idFrontTempPath
                if (firstPath == null) {
                    idFrontTempPath = tempSaved.absolutePath
                    _idFrontCaptured.value = true
                    if (idReadyBitmap !== bitmap && !idReadyBitmap.isRecycled) idReadyBitmap.recycle()
                    if (!bitmap.isRecycled) bitmap.recycle()
                    _toastMessage.tryEmit("Ön yüz kaydedildi • Şimdi arka yüzü çevirip çekin")
                    return@launch
                } else {
                    val stitchedFile = withContext(Dispatchers.Default) {
                        val frontBmp = DocumentImageProcessor.loadBitmapFromFile(firstPath, 1400)
                        val stitched = if (frontBmp != null) {
                            val combined = DocumentToolsUtils.stitchIdCardPages(frontBmp, idReadyBitmap)
                            frontBmp.recycle()
                            combined
                        } else {
                            idReadyBitmap
                        }
                        val outFile = DocumentImageProcessor.saveBitmapAsJpeg(
                            stitched,
                            DocumentImageProcessor.getTempDir(context),
                            prefix = "id_a4",
                            quality = quality.jpegQuality
                        )
                        if (stitched !== idReadyBitmap) stitched.recycle()
                        outFile
                    }
                    if (idReadyBitmap !== bitmap && !idReadyBitmap.isRecycled) idReadyBitmap.recycle()
                    if (!bitmap.isRecycled) bitmap.recycle()
                    idFrontTempPath = null
                    _idFrontCaptured.value = false
                    _pendingPages.value = listOf(
                        PendingScanPage(
                            id = UUID.randomUUID().toString(),
                            originalPath = stitchedFile.absolutePath,
                            quad = DocumentQuad.fullFrame(),
                            filter = ScanFilter.AUTO,
                            shadowCleanEnabled = autoPerspectiveShadowFix || instantOneTapEnhance,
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
                        filter = initialFilter ?: settings.value.defaultFilter,
                        shadowCleanEnabled = autoPerspectiveShadowFix || instantOneTapEnhance,
                        autoDeskewOnWarp = autoPerspectiveShadowFix || instantOneTapEnhance,
                        suggestedTitle = "Kitap Taraması",
                        suggestedCategory = DocumentCategory.NOTES
                    ),
                    PendingScanPage(
                        id = UUID.randomUUID().toString(),
                        originalPath = splitResult[1].first.absolutePath,
                        quad = splitResult[1].second,
                        filter = initialFilter ?: settings.value.defaultFilter,
                        shadowCleanEnabled = autoPerspectiveShadowFix || instantOneTapEnhance,
                        autoDeskewOnWarp = autoPerspectiveShadowFix || instantOneTapEnhance,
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
                settings.value.autoEdgeDetection || autoPerspectiveShadowFix || instantOneTapEnhance -> withContext(Dispatchers.Default) {
                    val det = DocumentEdgeDetector.detectFromBitmap(bitmap)
                    if (det.detected && det.quad.area() >= 0.18f) det.quad else DocumentQuad.defaultInset(0.04f)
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

            // Instant one-tap perspective + deskew + shadow correction straight from Camera HUD
            if (instantOneTapEnhance && _captureMode.value != CaptureMode.BATCH) {
                val activePreset = if (editingExistingPageId == null && appendTargetDocumentId == null) {
                    _activeWorkflowPreset.value
                } else null
                val targetFilter = initialFilter ?: activePreset?.defaultFilter ?: ScanFilter.AUTO

                val (cropPreviewBmp, rawDeskewed, enhancedPreview) = withContext(Dispatchers.Default) {
                    val warped = DocumentImageProcessor.warpPerspective(
                        bitmap,
                        initialQuad,
                        quality.maxDimPx
                    )
                    val straightened = DocumentImageProcessor.oneTapFixPerspectiveAndShadows(warped)
                    if (straightened !== warped) warped.recycle()
                    val preview = DocumentImageProcessor.applyFilter(
                        straightened,
                        targetFilter,
                        0f,
                        1f,
                        cleanShadows = true
                    )
                    val cropThumb = DocumentImageProcessor.loadBitmapFromFile(uprightFile.absolutePath, 1600)
                    Triple(cropThumb, straightened, preview)
                }
                if (!bitmap.isRecycled) bitmap.recycle()

                val defaultCategory = activePreset?.targetCategory ?: DocumentCategory.OTHER
                val defaultTitle = activePreset?.let { preset ->
                    val stamp = SimpleDateFormat("dd MMM", Locale("tr", "TR")).format(Date())
                    "${preset.name} • $stamp"
                } ?: generateDefaultTitle(defaultCategory)
                val defaultTags = listOfNotNull(activePreset?.autoTag?.trim()?.takeIf { it.isNotBlank() })

                val instantPage = PendingScanPage(
                    id = UUID.randomUUID().toString(),
                    originalPath = uprightFile.absolutePath,
                    quad = initialQuad,
                    filter = targetFilter,
                    shadowCleanEnabled = true,
                    autoDeskewOnWarp = true,
                    suggestedTitle = defaultTitle,
                    suggestedCategory = defaultCategory
                )

                _pendingPages.value = listOf(instantPage)
                _activePendingIndex.value = 0
                preAiCleanupBitmap = null
                _cropState.value = CropEditorState(
                    sourcePath = uprightFile.absolutePath,
                    bitmap = cropPreviewBmp,
                    quad = initialQuad,
                    rotationDegrees = 0,
                    isLoadingImage = false
                )
                _enhanceState.value = EnhanceEditorState(
                    rawCroppedBitmap = rawDeskewed,
                    previewBitmap = enhancedPreview,
                    filter = targetFilter,
                    brightness = 0f,
                    contrast = 1f,
                    rotationDegrees = 0,
                    shadowCleanEnabled = true,
                    documentTitle = defaultTitle,
                    documentCategory = defaultCategory,
                    tags = defaultTags
                )
                onNavigateToEnhance()
                _toastMessage.tryEmit("Tek dokunuşla perspektif ve gölgeler düzeltildi")
                if (settings.value.autoAiRefine && editingExistingPageId == null && appendTargetDocumentId == null && activePreset == null) {
                    suggestMetadataForEnhance(silent = true)
                }
                return@launch
            }

            bitmap.recycle()

            val newPage = PendingScanPage(
                id = UUID.randomUUID().toString(),
                originalPath = uprightFile.absolutePath,
                quad = initialQuad,
                filter = initialFilter ?: settings.value.defaultFilter,
                shadowCleanEnabled = autoPerspectiveShadowFix,
                autoDeskewOnWarp = autoPerspectiveShadowFix
            )

            if (_captureMode.value == CaptureMode.BATCH && _pendingPages.value.isNotEmpty()) {
                val nextIndex = _pendingPages.value.size
                _pendingPages.update { it + newPage }
                _activePendingIndex.value = nextIndex
                _toastMessage.tryEmit("Sayfa ${nextIndex + 1} eklendi • Düzenlemek için önizlemeye dokunun")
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
            val shouldAppend = _captureMode.value == CaptureMode.BATCH && _pendingPages.value.isNotEmpty()
            if (shouldAppend) {
                val startIdx = _pendingPages.value.size
                _pendingPages.update { it + importedPages }
                _activePendingIndex.value = startIdx
                _toastMessage.tryEmit("${importedPages.size} yeni sayfa eklendi")
            } else {
                _pendingPages.value = importedPages
                _activePendingIndex.value = 0
                if (isBookMode) {
                    _toastMessage.tryEmit("Kitap çift sayfası ${importedPages.size} sayfaya bölündü")
                }
            }
            loadCropEditorForActivePage(autoRunAi = settings.value.autoAiRefine && !isBookMode)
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

    fun quickSaveSharedImages(
        uris: List<Uri>,
        onSaved: (documentId: Long) -> Unit
    ) {
        if (uris.isEmpty()) return
        viewModelScope.launch {
            val context = getApplication<Application>()
            val quality = settings.value.scanQuality
            val defaultFilter = settings.value.defaultFilter
            val autoDetect = settings.value.autoEdgeDetection
            val autoShadow = settings.value.autoEnhanceOnCrop
            val scansDir = DocumentImageProcessor.getScansDir(context)
            val inputs = withContext(Dispatchers.IO) {
                uris.mapNotNull { uri ->
                    val bmp = DocumentImageProcessor.loadBitmapFromUri(context, uri, quality.maxDimPx)
                        ?: return@mapNotNull null
                    val origFile = DocumentImageProcessor.saveBitmapAsJpeg(
                        bmp,
                        scansDir,
                        prefix = "orig",
                        quality = quality.jpegQuality
                    )
                    val detectedQuad = if (autoDetect) {
                        val det = DocumentEdgeDetector.detectFromBitmap(bmp)
                        if (det.detected && det.quad.area() >= 0.25f) det.quad else DocumentQuad.fullFrame()
                    } else {
                        DocumentQuad.fullFrame()
                    }
                    val warped = if (detectedQuad.isRoughlyEqual(DocumentQuad.fullFrame(), 0.02f)) {
                        bmp
                    } else {
                        DocumentImageProcessor.warpPerspective(bmp, detectedQuad, quality.maxDimPx).also {
                            bmp.recycle()
                        }
                    }
                    val filtered = DocumentImageProcessor.applyFilter(
                        warped,
                        defaultFilter,
                        0f,
                        1f,
                        cleanShadows = autoShadow
                    )
                    val processedFile = DocumentImageProcessor.saveBitmapAsJpeg(
                        filtered,
                        scansDir,
                        prefix = "page",
                        quality = quality.jpegQuality
                    )
                    if (filtered !== warped) filtered.recycle()
                    if (!warped.isRecycled) warped.recycle()
                    SavedPageInput(
                        originalPath = origFile.absolutePath,
                        processedPath = processedFile.absolutePath,
                        quad = detectedQuad,
                        rotationDegrees = 0,
                        filter = defaultFilter,
                        brightness = 0f,
                        contrast = 1f,
                        aiDetected = autoDetect
                    )
                }
            }
            if (inputs.isEmpty()) {
                _toastMessage.tryEmit("Paylaşılan görseller içe aktarılamadı.")
                return@launch
            }
            val title = generateDefaultTitle(DocumentCategory.OTHER)
            val newDocId = withContext(Dispatchers.IO) {
                repository.createDocumentWithPages(
                    title = title,
                    category = DocumentCategory.OTHER,
                    pages = inputs,
                    folderId = resolveAutoFolderId(DocumentCategory.OTHER, _selectedFolderId.value)
                )
            }
            refreshStorageStats()
            refreshHomeWidget()
            triggerAutoDriveBackupIfEnabled()
            triggerAutoOcrAndTagAfterSave(newDocId)
            _toastMessage.tryEmit("${inputs.size} sayfa arşive kaydedildi")
            onSaved(newDocId)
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
        val pages = _pendingPages.value
        if (pages.isEmpty()) return
        _activePendingIndex.value = _activePendingIndex.value.coerceIn(0, pages.lastIndex)
        loadCropEditorForActivePage(autoRunAi = settings.value.autoAiRefine)
        onNavigateToCrop()
    }

    fun isEditingExistingPage(): Boolean = editingExistingPageId != null

    fun prepareAddPageFromCrop() {
        if (editingExistingPageId != null) return
        persistActiveCropToPending()
        _captureMode.value = CaptureMode.BATCH
        _toastMessage.tryEmit("Ek sayfa çekin veya galeriden seçin")
    }

    fun prepareAddPageFromEnhance() {
        if (editingExistingPageId != null) return
        persistActiveEnhanceToPending()
        _captureMode.value = CaptureMode.BATCH
        _toastMessage.tryEmit("Ek sayfa çekin veya galeriden seçin")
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
            persistActiveCropToPending()
        }
    }

    fun movePendingPageInCrop(fromIndex: Int, toIndex: Int) {
        val pages = _pendingPages.value
        if (fromIndex !in pages.indices || toIndex !in pages.indices || fromIndex == toIndex) return
        persistActiveCropToPending()
        val (reordered, nextActive) = com.example.ui.components.movePendingPage(
            pages = _pendingPages.value,
            activeIndex = _activePendingIndex.value,
            fromIndex = fromIndex,
            toIndex = toIndex
        )
        _pendingPages.value = reordered
        _activePendingIndex.value = nextActive
        _toastMessage.tryEmit("Sayfa ${toIndex + 1}. sıraya taşındı")
    }

    fun deletePendingPageInCrop(index: Int, onEmpty: () -> Unit) {
        val pages = _pendingPages.value
        if (index !in pages.indices) return
        val wasActive = index == _activePendingIndex.value
        if (!wasActive) {
            persistActiveCropToPending()
        }
        val (remaining, nextActive) = com.example.ui.components.removePendingPage(
            pages = _pendingPages.value,
            activeIndex = _activePendingIndex.value,
            removeIndex = index
        )
        _pendingPages.value = remaining
        _activePendingIndex.value = nextActive
        if (remaining.isEmpty()) {
            _cropState.value = CropEditorState()
            _toastMessage.tryEmit("Sayfa silindi")
            onEmpty()
            return
        }
        _toastMessage.tryEmit("Sayfa silindi")
        if (wasActive) {
            loadCropEditorForActivePage(autoRunAi = false)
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

                val processedRaw = if (activePage.autoDeskewOnWarp) {
                    val fixed = DocumentImageProcessor.oneTapFixPerspectiveAndShadows(warped)
                    if (fixed !== warped) warped.recycle()
                    fixed
                } else {
                    warped
                }

                val preview = DocumentImageProcessor.applyFilter(
                    processedRaw,
                    initialFilter,
                    activePage.brightness,
                    activePage.contrast,
                    cleanShadows = activePage.shadowCleanEnabled
                )
                processedRaw to preview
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

    /**
     * One-tap on-device perspective + deskew + shadow correction from CropScreen:
     * snaps edges if currently full-frame, warps perspective, straightens text skew,
     * enables shadow cleanup, applies crisp Auto Magic Color, and advances to EnhanceScreen.
     */
    fun oneTapCropFixAndEnhance(onNavigateToEnhance: () -> Unit) {
        val currentCrop = _cropState.value
        val sourceBmp = currentCrop.bitmap ?: return
        val activePage = _pendingPages.value.getOrNull(_activePendingIndex.value) ?: return

        viewModelScope.launch {
            _cropState.update { it.copy(isWarping = true) }

            val quality = settings.value.scanQuality
            val activePreset = if (editingExistingPageId == null && appendTargetDocumentId == null) {
                _activeWorkflowPreset.value
            } else null
            val targetFilter = when {
                editingExistingPageId != null && activePage.filter != ScanFilter.ORIGINAL -> activePage.filter
                activePreset != null -> activePreset.defaultFilter
                else -> ScanFilter.AUTO
            }

            val (resolvedQuad, rawDeskewed, preview) = withContext(Dispatchers.Default) {
                val snappedQuad = if (currentCrop.quad.isRoughlyEqual(DocumentQuad.fullFrame(), 0.025f)) {
                    val det = DocumentEdgeDetector.detectFromBitmap(sourceBmp)
                    if (det.detected && det.quad.area() >= 0.20f) det.quad else currentCrop.quad
                } else {
                    currentCrop.quad
                }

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
                    snappedQuad,
                    quality.maxDimPx
                )
                if (rotatedHiRes !== sourceBmp && rotatedHiRes !== hiResBase) rotatedHiRes.recycle()
                if (hiResBase !== sourceBmp && !hiResBase.isRecycled) hiResBase.recycle()

                val straightened = DocumentImageProcessor.oneTapFixPerspectiveAndShadows(warped)
                if (straightened !== warped) warped.recycle()

                val enhancedPreview = DocumentImageProcessor.applyFilter(
                    straightened,
                    targetFilter,
                    activePage.brightness,
                    activePage.contrast,
                    cleanShadows = true
                )
                Triple(snappedQuad, straightened, enhancedPreview)
            }

            _pendingPages.update { list ->
                list.mapIndexed { idx, p ->
                    if (idx == _activePendingIndex.value) {
                        p.copy(
                            quad = resolvedQuad,
                            rotationDegrees = currentCrop.rotationDegrees,
                            filter = targetFilter,
                            shadowCleanEnabled = true,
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
            _cropState.update { it.copy(quad = resolvedQuad, isWarping = false) }
            _enhanceState.value = EnhanceEditorState(
                rawCroppedBitmap = rawDeskewed,
                previewBitmap = preview,
                filter = targetFilter,
                brightness = activePage.brightness,
                contrast = activePage.contrast,
                rotationDegrees = currentCrop.rotationDegrees,
                shadowCleanEnabled = true,
                documentTitle = defaultTitle,
                documentCategory = defaultCategory,
                tags = defaultTags
            )
            onNavigateToEnhance()
            _toastMessage.tryEmit("Tek dokunuşla perspektif ve gölgeler düzeltildi")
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
                val processedRaw = if (target.autoDeskewOnWarp) {
                    val fixed = DocumentImageProcessor.oneTapFixPerspectiveAndShadows(warped)
                    if (fixed !== warped) warped.recycle()
                    fixed
                } else {
                    warped
                }
                val preview = DocumentImageProcessor.applyFilter(
                    processedRaw,
                    target.filter,
                    target.brightness,
                    target.contrast,
                    cleanShadows = target.shadowCleanEnabled
                )
                processedRaw to preview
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
            val activeIdx = _activePendingIndex.value
            _pendingPages.update { list ->
                list.mapIndexed { idx, p ->
                    if (idx == activeIdx) p.copy(quad = p.quad.rotated90CW()) else p
                }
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

    fun rotateAllPendingPages90() {
        val pages = _pendingPages.value
        if (pages.size <= 1) {
            rotateEnhanceImage90()
            return
        }
        val raw = _enhanceState.value.rawCroppedBitmap ?: return
        viewModelScope.launch {
            persistActiveEnhanceToPending()
            val rotated = withContext(Dispatchers.Default) {
                val copy = raw.copy(raw.config ?: Bitmap.Config.ARGB_8888, false)
                DocumentImageProcessor.rotateBitmap(copy, 90)
            }
            _pendingPages.update { list ->
                list.map { p ->
                    p.copy(
                        quad = p.quad.rotated90CW(),
                        rotationDegrees = (p.rotationDegrees + 90) % 360
                    )
                }
            }
            _enhanceState.update {
                it.copy(
                    rawCroppedBitmap = rotated,
                    rotationDegrees = (it.rotationDegrees + 90) % 360
                )
            }
            recomputeEnhancePreview()
            _toastMessage.tryEmit("Tüm ${pages.size} sayfa 90° döndürüldü")
        }
    }

    fun movePendingPageInEnhance(fromIndex: Int, toIndex: Int) {
        val pages = _pendingPages.value
        if (fromIndex !in pages.indices || toIndex !in pages.indices || fromIndex == toIndex) return
        persistActiveEnhanceToPending()
        val (reordered, nextActive) = com.example.ui.components.movePendingPage(
            pages = _pendingPages.value,
            activeIndex = _activePendingIndex.value,
            fromIndex = fromIndex,
            toIndex = toIndex
        )
        _pendingPages.value = reordered
        _activePendingIndex.value = nextActive
        _toastMessage.tryEmit("Sayfa ${toIndex + 1}. sıraya taşındı")
    }

    fun deletePendingPageInEnhance(index: Int, onEmpty: () -> Unit) {
        val pages = _pendingPages.value
        if (index !in pages.indices) return
        val wasActive = index == _activePendingIndex.value
        if (!wasActive) {
            persistActiveEnhanceToPending()
        }
        val (remaining, nextActive) = com.example.ui.components.removePendingPage(
            pages = _pendingPages.value,
            activeIndex = _activePendingIndex.value,
            removeIndex = index
        )
        _pendingPages.value = remaining
        _activePendingIndex.value = nextActive
        if (remaining.isEmpty()) {
            _enhanceState.value = EnhanceEditorState()
            _toastMessage.tryEmit("Sayfa silindi")
            onEmpty()
            return
        }
        _toastMessage.tryEmit("Sayfa silindi")
        if (wasActive) {
            // Force reload active enhance page since _activePendingIndex already points to target
            val target = remaining[nextActive]
            loadEnhancePage(target)
        }
    }

    private fun loadEnhancePage(target: PendingScanPage) {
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
                val processedRaw = if (target.autoDeskewOnWarp) {
                    val fixed = DocumentImageProcessor.oneTapFixPerspectiveAndShadows(warped)
                    if (fixed !== warped) warped.recycle()
                    fixed
                } else {
                    warped
                }
                val preview = DocumentImageProcessor.applyFilter(
                    processedRaw,
                    target.filter,
                    target.brightness,
                    target.contrast,
                    cleanShadows = target.shadowCleanEnabled
                )
                processedRaw to preview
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

    fun applyEnhanceSettingsToAllPendingPages() {
        val pages = _pendingPages.value
        if (pages.size <= 1) return
        val state = _enhanceState.value
        _pendingPages.value = com.example.ui.components.applyEnhanceSettingsToAllPages(
            pages = pages,
            filter = state.filter,
            brightness = state.brightness,
            contrast = state.contrast,
            shadowCleanEnabled = state.shadowCleanEnabled
        )
        val shadowNote = if (state.shadowCleanEnabled) " ve gölge temizliği" else ""
        _toastMessage.tryEmit(
            "${state.filter.shortLabel}$shadowNote tüm ${pages.size} sayfaya uygulandı"
        )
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

    /**
     * Instant offline one-tap correction in EnhanceScreen:
     * auto-deskews tilted text lines, sharpens ink, enables shadow cleanup,
     * and preserves Undo history via preAiCleanupBitmap.
     */
    fun applyOneTapLocalDeskewAndShadowClean() {
        val currentRaw = _enhanceState.value.rawCroppedBitmap ?: return
        if (_enhanceState.value.isProcessing || _enhanceState.value.isCleaningWithAi) return
        viewModelScope.launch {
            _enhanceState.update { it.copy(isProcessing = true, aiCleanupError = null) }
            val fixed = withContext(Dispatchers.Default) {
                DocumentImageProcessor.oneTapFixPerspectiveAndShadows(currentRaw)
            }
            preAiCleanupBitmap = currentRaw
            _enhanceState.update { state ->
                val nextFilter = if (state.filter == ScanFilter.ORIGINAL) ScanFilter.AUTO else state.filter
                state.copy(
                    rawCroppedBitmap = fixed,
                    filter = nextFilter,
                    shadowCleanEnabled = true,
                    canUndoAiCleanup = true,
                    isProcessing = false
                )
            }
            persistActiveEnhanceToPending()
            recomputeEnhancePreview()
            _toastMessage.tryEmit("Tek dokunuşla eğik yazı, netlik ve gölgeler düzeltildi")
        }
    }

    fun cleanEnhanceWithAi() {
        val currentRaw = _enhanceState.value.rawCroppedBitmap ?: return
        if (_enhanceState.value.isCleaningWithAi) return
        aiCleanupJob?.cancel()
        aiCleanupJob = viewModelScope.launch {
            _enhanceState.update {
                it.copy(
                    isCleaningWithAi = true,
                    aiCleanupStatusText = AiOpticalRestoreMode.FINGERS_AND_CREASES.progressText,
                    aiCleanupError = null
                )
            }
            when (val outcome = aiAnalyzer.cleanFingersAndCreasesWithAi(currentRaw)) {
                is AiImageCleanupOutcome.Success -> {
                    preAiCleanupBitmap = currentRaw
                    _enhanceState.update {
                        it.copy(
                            rawCroppedBitmap = outcome.bitmap,
                            isCleaningWithAi = false,
                            aiCleanupStatusText = "",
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
                            aiCleanupStatusText = "",
                            aiCleanupError = outcome.message
                        )
                    }
                }
            }
        }
    }

    fun restoreEnhancePerspectiveSkewAndGlareWithAi() {
        val currentRaw = _enhanceState.value.rawCroppedBitmap ?: return
        if (_enhanceState.value.isCleaningWithAi) return
        aiCleanupJob?.cancel()
        aiCleanupJob = viewModelScope.launch {
            _enhanceState.update {
                it.copy(
                    isCleaningWithAi = true,
                    aiCleanupStatusText = AiOpticalRestoreMode.PERSPECTIVE_SKEW_GLARE.progressText,
                    aiCleanupError = null
                )
            }
            when (val outcome = aiAnalyzer.restorePerspectiveSkewAndGlareWithAi(currentRaw)) {
                is AiImageCleanupOutcome.Success -> {
                    preAiCleanupBitmap = currentRaw
                    _enhanceState.update {
                        it.copy(
                            rawCroppedBitmap = outcome.bitmap,
                            isCleaningWithAi = false,
                            aiCleanupStatusText = "",
                            aiCleanupError = null,
                            canUndoAiCleanup = true
                        )
                    }
                    recomputeEnhancePreview()
                    _toastMessage.tryEmit("Perspektif, eğik yazı ve ışık parlaması düzeltildi")
                }
                is AiImageCleanupOutcome.Error -> {
                    _enhanceState.update {
                        it.copy(
                            isCleaningWithAi = false,
                            aiCleanupStatusText = "",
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
                        val extraRaw = if (pendingPage.autoDeskewOnWarp) {
                            val fixed = DocumentImageProcessor.oneTapFixPerspectiveAndShadows(warped)
                            if (fixed !== warped) warped.recycle()
                            fixed
                        } else {
                            warped
                        }
                        val filtered = DocumentImageProcessor.applyFilter(
                            extraRaw,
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
            triggerAutoOcrAndTagAfterSave(savedDocId)
            _toastMessage.tryEmit("Belge kaydedildi")
            onSaved(savedDocId)
        }
    }

    private fun triggerAutoOcrAndTagAfterSave(docId: Long) {
        if (!settings.value.autoOcrOnSave) return
        viewModelScope.launch {
            val context = getApplication<Application>()
            val doc = withContext(Dispatchers.IO) { repository.getDocumentOnce(docId) } ?: return@launch
            val docEntity = doc.document
            // Ensure invoice documents get automatic "fatura" tag without clobbering user tags
            val currentCategory = DocumentCategory.fromKey(docEntity.categoryKey)
            if (currentCategory == DocumentCategory.INVOICE && docEntity.tagList.none {
                    it.equals("fatura", ignoreCase = true) || it.equals("fiş", ignoreCase = true)
                }
            ) {
                withContext(Dispatchers.IO) {
                    repository.updateTags(docId, (docEntity.tagList + "fatura").distinct())
                }
            }
            if (docEntity.extractedText.isNotBlank() || doc.sortedPages.isEmpty()) return@launch
            val firstPath = doc.sortedPages.first().processedPath
            val bmp = withContext(Dispatchers.IO) {
                val readable = VaultSecurityManager.resolveReadablePath(context, firstPath)
                DocumentImageProcessor.loadBitmapFromFile(readable, 1400)
            } ?: return@launch
            try {
                when (val res = aiAnalyzer.extractOcrText(bmp)) {
                    is AiOcrOutcome.Success -> {
                        val extracted = res.result.fullText.trim()
                        if (extracted.isNotBlank()) {
                            withContext(Dispatchers.IO) {
                                repository.updateExtractedText(docId, extracted)
                                val lower = extracted.lowercase(Locale("tr", "TR"))
                                val inferredCat = when {
                                    currentCategory != DocumentCategory.OTHER -> currentCategory
                                    listOf("kdv", "toplam", "fatura", "e-arşiv", "matrah", "fiş no")
                                        .count { it in lower } >= 2 -> DocumentCategory.INVOICE
                                    listOf("sözleşme", "madde", "taraflar", "taahhüt")
                                        .count { it in lower } >= 2 -> DocumentCategory.CONTRACT
                                    listOf("kimlik", "nüfus", "pasaport", "sürücü belgesi")
                                        .any { it in lower } -> DocumentCategory.ID
                                    else -> currentCategory
                                }
                                if (inferredCat != currentCategory) {
                                    repository.updateCategory(docId, inferredCat)
                                }
                                val autoTag = when (inferredCat) {
                                    DocumentCategory.INVOICE -> "fatura"
                                    DocumentCategory.CONTRACT -> "sözleşme"
                                    DocumentCategory.ID -> "kimlik"
                                    else -> null
                                }
                                if (autoTag != null && docEntity.tagList.none { it.equals(autoTag, ignoreCase = true) }) {
                                    repository.updateTags(docId, (docEntity.tagList + autoTag).distinct())
                                }
                            }
                        }
                    }
                    is AiOcrOutcome.Error -> {
                        Log.d(TAG, "Background auto-OCR skipped/failed for doc $docId: ${res.message}")
                    }
                }
            } finally {
                bmp.recycle()
            }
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

    fun deleteEmptyFolders() {
        val counts = allDocumentsRaw.value.groupingBy { it.document.folderId }.eachCount()
        val empties = folders.value.filter { (counts[it.id] ?: 0) == 0 }
        if (empties.isEmpty()) {
            _toastMessage.tryEmit("Temizlenecek boş klasör yok.")
            return
        }
        viewModelScope.launch {
            empties.forEach { folder ->
                if (_selectedFolderId.value == folder.id) _selectedFolderId.value = null
                repository.deleteFolder(folder.id)
            }
            _toastMessage.tryEmit("${empties.size} boş klasör temizlendi.")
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
        val docPages = allDocumentsRaw.value
            .firstOrNull { it.document.id == documentId }
            ?.pages
            ?.sortedBy { it.pageIndex }
            ?.takeIf { it.isNotEmpty() }
            ?: listOf(page)
        _signaturePlacementState.value = SignaturePlacementState(
            documentId = documentId,
            page = page,
            selectedSignature = chosen,
            allPages = docPages,
            selectedPageIds = setOf(page.id)
        )
    }

    fun toggleSignatureTargetPage(pageId: Long) {
        _signaturePlacementState.update { s ->
            if (s == null) return@update null
            val next = s.selectedPageIds.toMutableSet()
            if (pageId in next) {
                if (next.size > 1) next.remove(pageId)
            } else {
                next.add(pageId)
            }
            s.copy(selectedPageIds = next)
        }
    }

    fun selectAllSignatureTargetPages() {
        _signaturePlacementState.update { s ->
            if (s == null) return@update null
            s.copy(selectedPageIds = s.allPages.map { it.id }.toSet())
        }
    }

    fun selectOnlyCurrentSignaturePage() {
        _signaturePlacementState.update { s ->
            if (s == null) return@update null
            s.copy(selectedPageIds = setOf(s.page.id))
        }
    }

    fun selectPlacementSignature(signature: SignatureEntity) {
        _signaturePlacementState.update { it?.copy(selectedSignature = signature) }
    }

    fun clearSignaturePlacement() {
        _signaturePlacementState.value = null
    }

    fun stampSignatureOnSelectedPages(
        signature: SignatureEntity,
        centerNormX: Float = 0.72f,
        centerNormY: Float = 0.84f,
        widthFraction: Float = 0.34f,
        stampText: String = "",
        dateText: String = "",
        stampColorArgb: Int = android.graphics.Color.parseColor("#1E3A8A"),
        onComplete: () -> Unit = {}
    ) {
        val state = _signaturePlacementState.value ?: return
        val targets = state.allPages.filter { it.id in state.selectedPageIds }.ifEmpty { listOf(state.page) }
        if (targets.size <= 1) {
            stampSignatureOnPage(
                page = targets.first(),
                signature = signature,
                centerNormX = centerNormX,
                centerNormY = centerNormY,
                widthFraction = widthFraction,
                stampText = stampText,
                dateText = dateText,
                stampColorArgb = stampColorArgb
            )
            clearSignaturePlacement()
            onComplete()
            return
        }
        viewModelScope.launch {
            val context = getApplication<Application>()
            val scansDir = DocumentImageProcessor.getScansDir(context)
            _signaturePlacementState.update {
                it?.copy(isApplyingBatch = true, batchProgressCurrent = 0, batchProgressTotal = targets.size)
            }
            var successCount = 0
            val sigBmp = withContext(Dispatchers.IO) {
                android.graphics.BitmapFactory.decodeFile(signature.imagePath)
            }
            if (sigBmp == null) {
                _signaturePlacementState.update { it?.copy(isApplyingBatch = false) }
                _toastMessage.tryEmit("İmza görseli yüklenemedi.")
                return@launch
            }
            try {
                targets.forEachIndexed { idx, targetPage ->
                    _signaturePlacementState.update {
                        it?.copy(batchProgressCurrent = idx + 1, batchProgressTotal = targets.size)
                    }
                    val savedPath = withContext(Dispatchers.IO) {
                        val pageBmp = DocumentImageProcessor.loadBitmapFromFile(targetPage.processedPath, 2200)
                            ?: return@withContext null
                        val stamped = DocumentToolsUtils.stampSignature(
                            pageBitmap = pageBmp,
                            signatureBitmap = sigBmp,
                            centerNormX = centerNormX,
                            centerNormY = centerNormY,
                            widthFraction = widthFraction,
                            stampText = stampText,
                            dateText = dateText,
                            stampColorArgb = stampColorArgb
                        )
                        val file = DocumentImageProcessor.saveBitmapAsJpeg(stamped, scansDir, "signed", 92)
                        pageBmp.recycle()
                        stamped.recycle()
                        file.absolutePath
                    }
                    if (savedPath != null) {
                        repository.updateExistingPage(
                            pageId = targetPage.id,
                            processedPath = savedPath,
                            quad = targetPage.toQuad(),
                            rotationDegrees = targetPage.rotationDegrees,
                            filter = runCatching { ScanFilter.valueOf(targetPage.filterName) }.getOrDefault(ScanFilter.AUTO),
                            brightness = targetPage.brightness,
                            contrast = targetPage.contrast,
                            aiDetected = targetPage.aiDetected
                        )
                        successCount++
                    }
                }
            } finally {
                sigBmp.recycle()
            }
            val stampNote = if (stampText.isNotBlank() || dateText.isNotBlank()) " ve kaşe/tarih" else ""
            _toastMessage.tryEmit(
                if (successCount > 0) "$successCount sayfaya imza$stampNote toplu uygulandı"
                else "İmza uygulanamadı."
            )
            clearSignaturePlacement()
            onComplete()
        }
    }

    fun stampSignatureOnPage(
        page: PageEntity,
        signature: SignatureEntity,
        centerNormX: Float = 0.72f,
        centerNormY: Float = 0.84f,
        widthFraction: Float = 0.34f,
        stampText: String = "",
        dateText: String = "",
        stampColorArgb: Int = android.graphics.Color.parseColor("#1E3A8A")
    ) {
        viewModelScope.launch {
            val context = getApplication<Application>()
            val scansDir = DocumentImageProcessor.getScansDir(context)
            val savedPath = withContext(Dispatchers.IO) {
                val pageBmp = DocumentImageProcessor.loadBitmapFromFile(page.processedPath, 2200)
                    ?: return@withContext null
                val sigBmp = android.graphics.BitmapFactory.decodeFile(signature.imagePath)
                    ?: return@withContext null
                val stamped = DocumentToolsUtils.stampSignature(
                    pageBitmap = pageBmp,
                    signatureBitmap = sigBmp,
                    centerNormX = centerNormX,
                    centerNormY = centerNormY,
                    widthFraction = widthFraction,
                    stampText = stampText,
                    dateText = dateText,
                    stampColorArgb = stampColorArgb
                )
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

    fun transferPageToDocument(
        page: PageEntity,
        targetDocumentId: Long,
        move: Boolean,
        onSourceDocumentRemoved: () -> Unit = {}
    ) {
        if (page.documentId == targetDocumentId) return
        viewModelScope.launch {
            val context = getApplication<Application>()
            val sourceDoc = repository.getDocumentOnce(page.documentId)
            val targetDoc = repository.getDocumentOnce(targetDocumentId)
            if (targetDoc == null) {
                _toastMessage.tryEmit("Hedef belge bulunamadı.")
                return@launch
            }
            val sourceLocked = sourceDoc?.document?.isLocked == true
            val targetLocked = targetDoc.document.isLocked
            val needsFileCopy = !move || sourceLocked != targetLocked

            var copiedPath: String? = null
            if (needsFileCopy) {
                copiedPath = withContext(Dispatchers.IO) {
                    runCatching {
                        val scansDir = DocumentImageProcessor.getScansDir(context)
                        val readable = VaultSecurityManager.resolveReadablePath(context, page.processedPath)
                        val srcFile = File(readable)
                        if (!srcFile.exists()) return@runCatching null
                        val destPlain = File(scansDir, "trf_${System.currentTimeMillis()}.jpg")
                        srcFile.copyTo(destPlain, overwrite = true)
                        if (targetLocked) {
                            val enc = VaultSecurityManager.encryptFileToVault(context, destPlain.absolutePath)
                            DocumentImageProcessor.deleteFileQuietly(destPlain.absolutePath)
                            enc?.absolutePath
                        } else {
                            destPlain.absolutePath
                        }
                    }.getOrNull()
                }
                if (copiedPath == null) {
                    _toastMessage.tryEmit("Sayfa dosyası hazırlanamadı.")
                    return@launch
                }
            }

            val sourceRemoved = repository.transferPageToDocument(
                page = page,
                targetDocumentId = targetDocumentId,
                move = move,
                copiedOriginalPath = copiedPath,
                copiedProcessedPath = copiedPath
            )
            if (move && sourceLocked != targetLocked) {
                withContext(Dispatchers.IO) {
                    DocumentImageProcessor.deleteFileQuietly(page.processedPath)
                    if (page.originalPath != page.processedPath) {
                        DocumentImageProcessor.deleteFileQuietly(page.originalPath)
                    }
                }
            }
            refreshStorageStats()
            val verb = if (move) "taşındı" else "kopyalandı"
            _toastMessage.tryEmit("Sayfa \"${targetDoc.document.title}\" belgesine $verb")
            if (sourceRemoved) {
                onSourceDocumentRemoved()
            }
        }
    }

    fun rotatePage90(page: PageEntity) {
        viewModelScope.launch {
            val context = getApplication<Application>()
            val newPath = withContext(Dispatchers.IO) {
                runCatching {
                    val isEncrypted = VaultSecurityManager.isVaultEncryptedPath(context, page.processedPath)
                    val readablePath = VaultSecurityManager.resolveReadablePath(context, page.processedPath)
                    val src = DocumentImageProcessor.loadBitmapFromFile(readablePath, 2400) ?: return@runCatching null
                    val rotated = DocumentImageProcessor.rotateBitmap(src, 90)
                    if (rotated !== src) src.recycle()
                    val scansDir = DocumentImageProcessor.getScansDir(context)
                    val savedFile = DocumentImageProcessor.saveBitmapAsJpeg(
                        bitmap = rotated,
                        directory = scansDir,
                        prefix = "rot",
                        quality = 92
                    )
                    if (!rotated.isRecycled) rotated.recycle()
                    if (isEncrypted) {
                        val encFile = VaultSecurityManager.encryptFileToVault(context, savedFile.absolutePath)
                        DocumentImageProcessor.deleteFileQuietly(savedFile.absolutePath)
                        encFile?.absolutePath
                    } else {
                        savedFile.absolutePath
                    }
                }.getOrNull()
            }
            if (newPath != null) {
                repository.updateExistingPage(
                    pageId = page.id,
                    processedPath = newPath,
                    quad = page.toQuad(),
                    rotationDegrees = (page.rotationDegrees + 90) % 360,
                    filter = runCatching { ScanFilter.valueOf(page.filterName) }.getOrDefault(ScanFilter.AUTO),
                    brightness = page.brightness,
                    contrast = page.contrast,
                    aiDetected = page.aiDetected
                )
                refreshStorageStats()
                _toastMessage.tryEmit("Sayfa 90° döndürüldü")
            } else {
                _toastMessage.tryEmit("Sayfa döndürülemedi.")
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
            val docId = docWithPages.document.id
            repository.moveToTrash(docId)
            refreshStorageStats()
            refreshHomeWidget()
            _undoDeleteEvent.tryEmit(
                UndoDeleteEvent(
                    message = "\"${docWithPages.document.title}\" çöp kutusuna taşındı",
                    docIds = setOf(docId)
                )
            )
            onDeleted()
        }
    }

    fun batchDeleteDocuments(docs: List<DocumentWithPages>) {
        if (docs.isEmpty()) return
        viewModelScope.launch {
            val ids = docs.map { it.document.id }.toSet()
            ids.forEach { repository.moveToTrash(it) }
            refreshStorageStats()
            refreshHomeWidget()
            _undoDeleteEvent.tryEmit(
                UndoDeleteEvent(
                    message = "${ids.size} belge çöp kutusuna taşındı",
                    docIds = ids
                )
            )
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

    fun restoreDocumentsBatch(docIds: Set<Long>) {
        if (docIds.isEmpty()) return
        viewModelScope.launch {
            docIds.forEach { repository.restoreFromTrash(it) }
            refreshStorageStats()
            refreshHomeWidget()
            _toastMessage.tryEmit("${docIds.size} belge geri yüklendi")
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

    fun permanentlyDeleteDocumentsBatch(docs: List<DocumentWithPages>) {
        if (docs.isEmpty()) return
        viewModelScope.launch {
            docs.forEach { repository.permanentlyDeleteDocument(it) }
            refreshStorageStats()
            refreshHomeWidget()
            _toastMessage.tryEmit("${docs.size} belge kalıcı olarak silindi")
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

    fun rotatePagesBatch(pages: List<PageEntity>) {
        if (pages.isEmpty()) return
        viewModelScope.launch {
            val context = getApplication<Application>()
            var rotatedCount = 0
            pages.forEach { page ->
                val newPath = withContext(Dispatchers.IO) {
                    runCatching {
                        val isEncrypted = VaultSecurityManager.isVaultEncryptedPath(context, page.processedPath)
                        val readablePath = VaultSecurityManager.resolveReadablePath(context, page.processedPath)
                        val src = DocumentImageProcessor.loadBitmapFromFile(readablePath, 2400) ?: return@runCatching null
                        val rotated = DocumentImageProcessor.rotateBitmap(src, 90)
                        if (rotated !== src) src.recycle()
                        val scansDir = DocumentImageProcessor.getScansDir(context)
                        val savedFile = DocumentImageProcessor.saveBitmapAsJpeg(
                            bitmap = rotated,
                            directory = scansDir,
                            prefix = "rot",
                            quality = 92
                        )
                        if (!rotated.isRecycled) rotated.recycle()
                        if (isEncrypted) {
                            val encFile = VaultSecurityManager.encryptFileToVault(context, savedFile.absolutePath)
                            DocumentImageProcessor.deleteFileQuietly(savedFile.absolutePath)
                            encFile?.absolutePath
                        } else {
                            savedFile.absolutePath
                        }
                    }.getOrNull()
                }
                if (newPath != null) {
                    repository.updateExistingPage(
                        pageId = page.id,
                        processedPath = newPath,
                        quad = page.toQuad(),
                        rotationDegrees = (page.rotationDegrees + 90) % 360,
                        filter = runCatching { ScanFilter.valueOf(page.filterName) }.getOrDefault(ScanFilter.AUTO),
                        brightness = page.brightness,
                        contrast = page.contrast,
                        aiDetected = page.aiDetected
                    )
                    rotatedCount++
                }
            }
            if (rotatedCount > 0) {
                refreshStorageStats()
                _toastMessage.tryEmit("$rotatedCount sayfa 90° döndürüldü")
            } else {
                _toastMessage.tryEmit("Seçili sayfalar döndürülemedi.")
            }
        }
    }

    fun deletePagesBatch(pages: List<PageEntity>, onDocumentRemoved: () -> Unit) {
        if (pages.isEmpty()) return
        viewModelScope.launch {
            var docRemoved = false
            var deletedCount = 0
            for (page in pages) {
                val removed = repository.deletePage(page)
                deletedCount++
                if (removed) {
                    docRemoved = true
                    break
                }
            }
            refreshStorageStats()
            refreshHomeWidget()
            if (docRemoved) {
                _toastMessage.tryEmit("Tüm sayfalar silindi, belge kaldırıldı")
                onDocumentRemoved()
            } else {
                _toastMessage.tryEmit("$deletedCount sayfa silindi")
            }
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
                val exportTitle = formatPdfExportFilename(
                    title = docWithPages.document.title,
                    category = DocumentCategory.fromKey(docWithPages.document.categoryKey),
                    template = options.filenameTemplate
                )
                val pdfFile = withContext(Dispatchers.IO) {
                    PdfExporter.generatePdf(
                        context = context,
                        title = exportTitle,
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
                val exportTitle = formatPdfExportFilename(
                    title = docWithPages.document.title,
                    category = DocumentCategory.fromKey(docWithPages.document.categoryKey),
                    template = options.filenameTemplate
                )
                val savedBytes = withContext(Dispatchers.IO) {
                    val tempPdf = PdfExporter.generatePdf(
                        context = context,
                        title = exportTitle,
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
                val exportTitle = formatPdfExportFilename(
                    title = docWithPages.document.title,
                    category = DocumentCategory.fromKey(docWithPages.document.categoryKey),
                    template = options.filenameTemplate
                )
                val pdfFile = withContext(Dispatchers.IO) {
                    PdfExporter.generatePdf(
                        context = context,
                        title = exportTitle,
                        imagePaths = readablePaths,
                        options = options,
                        searchableLayers = searchableLayers
                    )
                }
                PdfExporter.printPdf(context, pdfFile, exportTitle)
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
            val readable = withContext(Dispatchers.IO) {
                VaultSecurityManager.resolveReadablePath(context, imagePath)
            }
            _ocrState.update { it.copy(readableImagePath = readable) }
            val bmp = withContext(Dispatchers.IO) {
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
        repairCurrentOcr(OcrRepairMode.SPELLING_PUNCTUATION)
    }

    fun repairCurrentOcr(mode: OcrRepairMode) {
        val currentText = _ocrState.value.text
        if (currentText.isBlank()) return
        viewModelScope.launch {
            _ocrState.update {
                it.copy(
                    isTranslating = true,
                    activeRepairMode = mode,
                    error = null
                )
            }
            when (val res = aiAnalyzer.repairOcrText(currentText, mode)) {
                is AiTextOutcome.Success -> {
                    _ocrState.update {
                        it.copy(
                            isTranslating = false,
                            activeRepairMode = null,
                            previousTextForUndo = currentText,
                            text = res.text
                        )
                    }
                    _toastMessage.tryEmit("${mode.label} tamamlandı")
                }
                is AiTextOutcome.Error -> {
                    _ocrState.update {
                        it.copy(
                            isTranslating = false,
                            activeRepairMode = null,
                            error = res.message
                        )
                    }
                }
            }
        }
    }

    fun undoLastOcrChange() {
        val prev = _ocrState.value.previousTextForUndo ?: return
        _ocrState.update {
            it.copy(
                text = prev,
                previousTextForUndo = null
            )
        }
        _toastMessage.tryEmit("Önceki OCR metnine dönüldü")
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
    fun setAutoOcrOnSave(enabled: Boolean) = viewModelScope.launch { settingsPrefs.setAutoOcrOnSave(enabled) }
    fun setAutoEnhanceOnCrop(enabled: Boolean) = viewModelScope.launch { settingsPrefs.setAutoEnhanceOnCrop(enabled) }
    fun setMonthlyReceiptBudgetLimit(limit: Double) = viewModelScope.launch { settingsPrefs.setMonthlyReceiptBudgetLimit(limit) }
    fun setReaderPaperModeKey(key: String) = viewModelScope.launch { settingsPrefs.setReaderPaperModeKey(key) }
    fun setDefaultFilter(filter: ScanFilter) = viewModelScope.launch { settingsPrefs.setDefaultFilter(filter) }
    fun setPdfPageSize(size: PdfPageSize) = viewModelScope.launch { settingsPrefs.setPdfPageSize(size) }
    fun setPdfCompression(preset: PdfCompressionPreset) = viewModelScope.launch { settingsPrefs.setPdfCompression(preset) }
    fun setPdfIncludePageNumbers(enabled: Boolean) = viewModelScope.launch { settingsPrefs.setPdfIncludePageNumbers(enabled) }
    fun setScanQuality(quality: ScanQuality) = viewModelScope.launch { settingsPrefs.setScanQuality(quality) }
    fun setThemeMode(mode: ThemeMode) = viewModelScope.launch { settingsPrefs.setThemeMode(mode) }
    fun setGridView(grid: Boolean) = viewModelScope.launch { settingsPrefs.setGridView(grid) }
    fun toggleGridView() = viewModelScope.launch { settingsPrefs.setGridView(!settings.value.isGridView) }
    fun setExternalShareMode(mode: ExternalShareMode) = viewModelScope.launch {
        settingsPrefs.setExternalShareMode(mode)
        _toastMessage.tryEmit("Dış paylaşım modu: ${mode.label}")
    }
    fun togglePinnedFolder(folderId: Long) = viewModelScope.launch {
        val wasPinned = folderId in settings.value.pinnedFolderIds
        settingsPrefs.togglePinnedFolder(folderId)
        _toastMessage.tryEmit(if (wasPinned) "Klasör sabitlemesi kaldırıldı" else "Klasör başa sabitlendi")
    }
    fun setFolderColor(folderId: Long, colorArgb: Long?) = viewModelScope.launch {
        settingsPrefs.setFolderColor(folderId, colorArgb)
    }
    fun saveCustomPdfProfile(name: String, options: PdfExportOptions) {
        val trimmed = name.trim()
        if (trimmed.isBlank()) return
        viewModelScope.launch {
            val profile = SavedPdfExportProfile.fromOptions(
                id = UUID.randomUUID().toString(),
                name = trimmed,
                options = options
            )
            settingsPrefs.savePdfProfile(profile)
            _toastMessage.tryEmit("\"${profile.name}\" PDF profili kaydedildi")
        }
    }
    fun deleteCustomPdfProfile(profileId: String) = viewModelScope.launch {
        settingsPrefs.deletePdfProfile(profileId)
        _toastMessage.tryEmit("PDF profili silindi")
    }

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

    suspend fun loadTempCleanupSummary(): com.example.scanner.TempCleanupSummary = withContext(Dispatchers.IO) {
        val context = getApplication<Application>()
        val referenced = buildReferencedFilePaths()
        com.example.scanner.StorageHygieneHelper.scanTempAndOrphanFiles(
            exportDir = DocumentImageProcessor.getExportDir(context),
            tempDir = DocumentImageProcessor.getTempDir(context),
            scansDir = DocumentImageProcessor.getScansDir(context),
            referencedPaths = referenced
        ).first
    }

    private suspend fun buildReferencedFilePaths(): Set<String> {
        val all = buildList {
            addAll(allDocumentsRaw.value)
            addAll(lockedDocuments.value)
            addAll(trashedDocuments.value)
        }
        val refs = mutableSetOf<String>()
        all.forEach { dwp ->
            dwp.pages.forEach { page ->
                if (page.processedPath.isNotBlank()) refs.add(page.processedPath)
                if (page.originalPath.isNotBlank()) refs.add(page.originalPath)
            }
        }
        _pendingPages.value.forEach { pending ->
            if (pending.originalPath.isNotBlank()) refs.add(pending.originalPath)
            pending.croppedPath?.takeIf { it.isNotBlank() }?.let { refs.add(it) }
        }
        return refs
    }

    fun clearAllTempFiles(onResult: (com.example.scanner.TempCleanupSummary) -> Unit = {}) {
        viewModelScope.launch {
            val cleanedSummary = withContext(Dispatchers.IO) {
                val context = getApplication<Application>()
                val referenced = buildReferencedFilePaths()
                val (_, candidates) = com.example.scanner.StorageHygieneHelper.scanTempAndOrphanFiles(
                    exportDir = DocumentImageProcessor.getExportDir(context),
                    tempDir = DocumentImageProcessor.getTempDir(context),
                    scansDir = DocumentImageProcessor.getScansDir(context),
                    referencedPaths = referenced
                )
                val exportDir = DocumentImageProcessor.getExportDir(context)
                val tempDir = DocumentImageProcessor.getTempDir(context)
                val exportPath = exportDir.canonicalPath
                val tempPath = tempDir.canonicalPath
                var expCount = 0
                var tmpCount = 0
                var orpCount = 0
                var expBytes = 0L
                var tmpBytes = 0L
                var orpBytes = 0L
                candidates.forEach { file ->
                    val len = file.length()
                    val canon = runCatching { file.canonicalPath }.getOrNull().orEmpty()
                    if (runCatching { file.delete() }.getOrDefault(false)) {
                        when {
                            canon.startsWith(exportPath) -> {
                                expCount++
                                expBytes += len
                            }
                            canon.startsWith(tempPath) -> {
                                tmpCount++
                                tmpBytes += len
                            }
                            else -> {
                                orpCount++
                                orpBytes += len
                            }
                        }
                    }
                }
                exportDir.mkdirs()
                tempDir.mkdirs()
                com.example.scanner.TempCleanupSummary(
                    exportBytes = expBytes,
                    exportFileCount = expCount,
                    tempBytes = tmpBytes,
                    tempFileCount = tmpCount,
                    orphanBytes = orpBytes,
                    orphanFileCount = orpCount
                )
            }
            refreshStorageStats()
            val msg = if (cleanedSummary.totalFileCount > 0) {
                "${cleanedSummary.totalFileCount} geçici dosya silindi • ${DocumentImageProcessor.formatBytes(cleanedSummary.totalBytes)} yer açıldı"
            } else {
                "Temizlenecek geçici dosya bulunamadı"
            }
            _toastMessage.tryEmit(msg)
            onResult(cleanedSummary)
        }
    }

    fun clearExportCache() {
        clearAllTempFiles()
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
        lastVaultActivityMs = 0L
        viewModelScope.launch(Dispatchers.IO) {
            VaultSecurityManager.wipeVaultTempDir(getApplication())
        }
    }

    fun setAutoLockTimeout(timeout: AutoLockTimeout) {
        viewModelScope.launch {
            settingsPrefs.setAutoLockTimeout(timeout)
        }
    }

    fun touchVaultSession() {
        if (_isVaultUnlocked.value) {
            lastVaultActivityMs = System.currentTimeMillis()
        }
    }

    fun checkVaultInactivityAndLockIfNeeded(): Boolean {
        if (!_isVaultUnlocked.value) return false
        val timeoutMs = settings.value.autoLockTimeout.timeoutMs
        if (timeoutMs <= 0L) return false
        val last = lastVaultActivityMs
        if (last > 0L && (System.currentTimeMillis() - last) >= timeoutMs) {
            lockVaultAndClearTemp()
            _toastMessage.tryEmit("Gizli Kasa süre dolduğu için otomatik kilitlendi")
            return true
        }
        return false
    }

    fun lockAppOnBackground() {
        lastBackgroundedAtMs = System.currentTimeMillis()
        val s = settings.value
        if (s.autoLockTimeout == AutoLockTimeout.IMMEDIATE) {
            if (s.appLockEnabled && s.hasPinSet) {
                _isAppUnlocked.value = false
            }
            lockVaultAndClearTemp()
        }
    }

    fun onAppForegrounded() {
        val bgAt = lastBackgroundedAtMs
        lastBackgroundedAtMs = 0L
        val s = settings.value
        val timeoutMs = s.autoLockTimeout.timeoutMs
        if (bgAt > 0L && timeoutMs > 0L && (System.currentTimeMillis() - bgAt) >= timeoutMs) {
            if (s.appLockEnabled && s.hasPinSet) {
                _isAppUnlocked.value = false
            }
            lockVaultAndClearTemp()
        }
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
        triggerAutoFirestoreSyncIfEnabled()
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

    fun handleBackupFilePickedForRestore(sourceUri: Uri) {
        viewModelScope.launch {
            val context = getApplication<Application>()
            val isEncrypted = withContext(Dispatchers.IO) {
                BackupArchiveManager.isEncryptedBackupUri(context, sourceUri)
            }
            if (isEncrypted) {
                _backupState.update {
                    it.copy(
                        pendingEncryptedRestoreUri = sourceUri,
                        encryptedRestoreError = null,
                        errorMessage = null
                    )
                }
            } else {
                restoreFromUri(sourceUri)
            }
        }
    }

    fun dismissEncryptedRestorePrompt() {
        _backupState.update {
            it.copy(pendingEncryptedRestoreUri = null, encryptedRestoreError = null)
        }
    }

    fun submitEncryptedRestorePassword(password: String) {
        val uri = _backupState.value.pendingEncryptedRestoreUri ?: return
        if (password.isBlank()) {
            _backupState.update { it.copy(encryptedRestoreError = "Lütfen yedek parolasını girin.") }
            return
        }
        viewModelScope.launch {
            val context = getApplication<Application>()
            _backupState.update {
                it.copy(
                    isBusy = true,
                    statusText = "Şifreli yedek çözülüyor ve geri yükleniyor…",
                    encryptedRestoreError = null,
                    errorMessage = null
                )
            }
            try {
                val res = withContext(Dispatchers.IO) {
                    BackupArchiveManager.restoreEncryptedBackupFromUri(context, uri, password, repository)
                }
                refreshStorageStats()
                refreshHomeWidget()
                val msg = "${res.restoredDocuments} belge, ${res.restoredPages} sayfa şifreli yedekten geri yüklendi"
                _backupState.update {
                    it.copy(
                        isBusy = false,
                        pendingEncryptedRestoreUri = null,
                        encryptedRestoreError = null,
                        lastResultText = msg
                    )
                }
                _toastMessage.tryEmit(msg)
            } catch (e: Exception) {
                Log.e(TAG, "Encrypted restore failed", e)
                val err = e.localizedMessage ?: "Parola hatalı veya şifreli yedek açılamadı."
                _backupState.update {
                    it.copy(
                        isBusy = false,
                        encryptedRestoreError = err
                    )
                }
            }
        }
    }

    fun createEncryptedBackupToUri(targetUri: Uri, password: String) {
        viewModelScope.launch {
            val context = getApplication<Application>()
            _backupState.update { it.copy(isBusy = true, statusText = "Parolalı şifreli yedek (.dsvault) oluşturuluyor…", errorMessage = null) }
            try {
                val result = withContext(Dispatchers.IO) {
                    val docs = repository.getAllActiveDocumentsOnce()
                    val allFolders = repository.getAllFoldersOnce()
                    val built = BackupArchiveManager.createEncryptedBackupFile(
                        context = context,
                        documents = docs,
                        folders = allFolders,
                        includeVault = settings.value.includeVaultInBackup,
                        password = password
                    )
                    val ok = BackupArchiveManager.writeZipToUri(context, built.encryptedFile, targetUri)
                    val size = built.encryptedFile.length()
                    built.encryptedFile.delete()
                    if (!ok) throw IllegalStateException("Şifreli yedek dosyası yazılamadı.")
                    built to size
                }
                settingsPrefs.recordBackupComplete(System.currentTimeMillis(), result.second)
                val msg = "${result.first.documentCount} belge AES-256 parolalı yedek olarak kaydedildi"
                _backupState.update { it.copy(isBusy = false, lastResultText = msg) }
                _toastMessage.tryEmit(msg)
            } catch (e: Exception) {
                Log.e(TAG, "Encrypted backup failed", e)
                _backupState.update { it.copy(isBusy = false, errorMessage = e.localizedMessage) }
                _toastMessage.tryEmit("Şifreli yedek oluşturulamadı: ${e.localizedMessage ?: "hata"}")
            }
        }
    }

    fun shareEncryptedBackup(password: String) {
        viewModelScope.launch {
            val context = getApplication<Application>()
            _backupState.update { it.copy(isBusy = true, statusText = "Parolalı şifreli yedek hazırlanıyor…", errorMessage = null) }
            try {
                val built = withContext(Dispatchers.IO) {
                    val docs = repository.getAllActiveDocumentsOnce()
                    val allFolders = repository.getAllFoldersOnce()
                    BackupArchiveManager.createEncryptedBackupFile(
                        context = context,
                        documents = docs,
                        folders = allFolders,
                        includeVault = settings.value.includeVaultInBackup,
                        password = password
                    )
                }
                settingsPrefs.recordBackupComplete(System.currentTimeMillis(), built.encryptedFile.length())
                _backupState.update {
                    it.copy(
                        isBusy = false,
                        lastResultText = "${built.documentCount} belge parolalı yedek olarak paylaşıma hazır"
                    )
                }
                PdfExporter.shareFile(
                    context = context,
                    file = built.encryptedFile,
                    mimeType = "application/octet-stream",
                    chooserTitle = "Parolalı Şifreli Yedeği Paylaş (.dsvault)"
                )
            } catch (e: Exception) {
                Log.e(TAG, "Share encrypted backup failed", e)
                _backupState.update { it.copy(isBusy = false, errorMessage = e.localizedMessage) }
                _toastMessage.tryEmit("Şifreli yedek hazırlanamadı.")
            }
        }
    }

    fun setBiometricUnlockEnabled(enabled: Boolean) = viewModelScope.launch {
        settingsPrefs.setBiometricUnlockEnabled(enabled)
    }

    fun unlockAppByBiometric() {
        _isAppUnlocked.value = true
        lastBackgroundedAtMs = 0L
        viewModelScope.launch { settingsPrefs.resetPinFailures() }
    }

    fun unlockVaultByBiometric() {
        _isVaultUnlocked.value = true
        lastVaultActivityMs = System.currentTimeMillis()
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
        watermarkColorArgb: Int = android.graphics.Color.rgb(185, 28, 28),
        watermarkOpacity: Float = 0.36f,
        watermarkTiled: Boolean = true,
        watermarkIncludeDate: Boolean = true,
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
                        watermarkText = watermarkText,
                        watermarkColorArgb = watermarkColorArgb,
                        watermarkOpacity = watermarkOpacity,
                        watermarkTiled = watermarkTiled,
                        watermarkIncludeDate = watermarkIncludeDate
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
        watermarkText: String,
        watermarkColorArgb: Int = android.graphics.Color.rgb(185, 28, 28),
        watermarkOpacity: Float = 0.36f,
        watermarkTiled: Boolean = true,
        watermarkIncludeDate: Boolean = true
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
                        watermarkText = watermarkText,
                        watermarkColorArgb = watermarkColorArgb,
                        watermarkOpacity = watermarkOpacity,
                        watermarkTiled = watermarkTiled,
                        watermarkIncludeDate = watermarkIncludeDate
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
        val doc = docWithPages.document
        val likelyForm = isLikelyScannedForm(
            title = doc.title,
            categoryKey = doc.categoryKey,
            ocrText = doc.extractedText
        )
        val localResult = if (sameDoc && current.formAuditResult != null) {
            current.formAuditResult
        } else if (likelyForm) {
            buildLocalFormAuditResult(
                title = doc.title,
                categoryKey = doc.categoryKey,
                ocrText = doc.extractedText
            )
        } else {
            null
        }
        _documentChatState.value = DocumentChatUiState(
            documentId = doc.id,
            documentTitle = doc.title,
            documentCategoryKey = doc.categoryKey,
            coverPath = docWithPages.coverPath,
            extractedText = doc.extractedText,
            isLocked = doc.isLocked,
            messages = if (sameDoc) current.messages else emptyList(),
            isSending = false,
            errorMessage = null,
            isLikelyForm = likelyForm,
            isAuditingForm = false,
            formAuditResult = localResult,
            formAuditError = null,
            formWarningDismissed = if (sameDoc) current.formWarningDismissed else false
        )
        if (likelyForm && (!sameDoc || current.formAuditResult == null)) {
            runDocumentFormMissingFieldAudit(force = false)
        }
    }

    fun dismissDocumentFormWarning() {
        _documentChatState.update { it.copy(formWarningDismissed = true) }
    }

    fun runDocumentFormMissingFieldAudit(force: Boolean = true) {
        val state = _documentChatState.value
        val docId = state.documentId ?: return
        if (state.isAuditingForm && !force) return
        documentFormAuditJob?.cancel()
        _documentChatState.update {
            it.copy(
                isAuditingForm = true,
                formAuditError = null,
                formWarningDismissed = if (force) false else it.formWarningDismissed
            )
        }
        documentFormAuditJob = viewModelScope.launch {
            val context = getApplication<Application>()
            val coverBmp = withContext(Dispatchers.IO) {
                val path = state.coverPath ?: return@withContext null
                val readable = VaultSecurityManager.resolveReadablePath(context, path)
                DocumentImageProcessor.loadBitmapFromFile(readable, 1280)
            }
            val categoryLabel = DocumentCategory.fromKey(state.documentCategoryKey).label
            val outcome = aiAnalyzer.auditScannedFormMissingFields(
                documentTitle = state.documentTitle,
                categoryLabel = categoryLabel,
                ocrText = state.extractedText,
                sourceBitmap = coverBmp
            )
            coverBmp?.recycle()
            if (_documentChatState.value.documentId != docId) return@launch
            when (outcome) {
                is AiFormValidationOutcome.Success -> {
                    val localIssues = detectLocalFormMissingFieldHints(
                        title = state.documentTitle,
                        categoryKey = state.documentCategoryKey,
                        ocrText = state.extractedText
                    )
                    val mergedIssues = (outcome.result.issues + localIssues.filter { local ->
                        outcome.result.issues.none { ai ->
                            ai.fieldLabel.equals(local.fieldLabel, ignoreCase = true)
                        }
                    }).take(15)
                    val mergedResult = outcome.result.copy(
                        issues = mergedIssues,
                        statusLabel = if (mergedIssues.isNotEmpty() && outcome.result.issues.isEmpty()) {
                            "Eksik Alan Tespit Edildi"
                        } else {
                            outcome.result.statusLabel
                        }
                    )
                    _documentChatState.update {
                        it.copy(
                            isAuditingForm = false,
                            formAuditResult = mergedResult,
                            formAuditError = null,
                            isLikelyForm = it.isLikelyForm || mergedIssues.isNotEmpty()
                        )
                    }
                }
                is AiFormValidationOutcome.Error -> {
                    val fallbackLocal = buildLocalFormAuditResult(
                        title = state.documentTitle,
                        categoryKey = state.documentCategoryKey,
                        ocrText = state.extractedText
                    )
                    _documentChatState.update {
                        it.copy(
                            isAuditingForm = false,
                            formAuditResult = it.formAuditResult ?: fallbackLocal,
                            formAuditError = if (force) outcome.message else null
                        )
                    }
                }
            }
        }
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
        val auditSummary = state.formAuditResult?.let { audit ->
            if (audit.issues.isEmpty()) "" else buildString {
                appendLine("Durum: ${audit.statusLabel} (Hazırlık Skoru: %${audit.readinessScore})")
                if (audit.summary.isNotBlank()) appendLine(audit.summary)
                audit.issues.forEach { issue ->
                    appendLine("- [${issue.severity}] ${issue.fieldLabel}: ${issue.issue}")
                }
            }
        }.orEmpty()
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
                    question = trimmed,
                    formAuditSummary = auditSummary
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

    fun saveTableCsvToUri(targetUri: Uri) {
        val state = _tableExtractState.value
        if (!state.hasTable || state.isExporting) return
        viewModelScope.launch {
            _tableExtractState.update { it.copy(isExporting = true) }
            val context = getApplication<Application>()
            try {
                withContext(Dispatchers.IO) {
                    val csv = XlsxExporter.buildCsvContent(state.headers, state.rows)
                    context.contentResolver.openOutputStream(targetUri)?.use { out ->
                        // UTF-8 BOM so Turkish chars open properly in Excel
                        out.write(byteArrayOf(0xEF.toByte(), 0xBB.toByte(), 0xBF.toByte()))
                        out.write(csv.toByteArray(Charsets.UTF_8))
                    } ?: throw IllegalStateException("Dosya konumu açılamadı.")
                }
                _toastMessage.tryEmit("CSV dosyası cihaza kaydedildi")
            } catch (e: Exception) {
                Log.e(TAG, "Save CSV to Uri failed", e)
                _toastMessage.tryEmit("CSV kaydedilemedi.")
            } finally {
                _tableExtractState.update { it.copy(isExporting = false) }
            }
        }
    }

    fun shareTablePdf() {
        val state = _tableExtractState.value
        if (!state.hasTable || state.isExporting) return
        viewModelScope.launch {
            _tableExtractState.update { it.copy(isExporting = true) }
            val context = getApplication<Application>()
            try {
                val pdfFile = withContext(Dispatchers.IO) {
                    TablePdfExporter.exportToFile(
                        context = context,
                        title = state.documentTitle.ifBlank { "Taranan Tablo" },
                        headers = state.headers,
                        rows = state.rows,
                        note = state.note
                    )
                }
                if (pdfFile != null) {
                    PdfExporter.shareFile(context, pdfFile, "application/pdf", "Tablo PDF Raporu Paylaş")
                } else {
                    _toastMessage.tryEmit("PDF tablo raporu oluşturulamadı.")
                }
            } finally {
                _tableExtractState.update { it.copy(isExporting = false) }
            }
        }
    }

    fun saveTablePdfToUri(targetUri: Uri) {
        val state = _tableExtractState.value
        if (!state.hasTable || state.isExporting) return
        viewModelScope.launch {
            _tableExtractState.update { it.copy(isExporting = true) }
            val context = getApplication<Application>()
            try {
                val ok = withContext(Dispatchers.IO) {
                    TablePdfExporter.exportToUri(
                        context = context,
                        targetUri = targetUri,
                        title = state.documentTitle.ifBlank { "Taranan Tablo" },
                        headers = state.headers,
                        rows = state.rows,
                        note = state.note
                    )
                }
                _toastMessage.tryEmit(
                    if (ok) "Tablo PDF raporu cihaza kaydedildi"
                    else "Tablo PDF raporu kaydedilemedi."
                )
            } finally {
                _tableExtractState.update { it.copy(isExporting = false) }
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

    fun generateContractClauseRevision(index: Int, clause: AiContractClause) {
        val state = _contractAnalyzeState.value
        val analysis = state.analysis ?: return
        if (state.revisingClauseIndex != null) return
        viewModelScope.launch {
            _contractAnalyzeState.update { it.copy(revisingClauseIndex = index, revisionError = null) }
            when (val outcome = aiAnalyzer.generateContractRevision(analysis.contractType, analysis.summary, clause)) {
                is AiContractRevisionOutcome.Success -> {
                    _contractAnalyzeState.update {
                        it.copy(
                            revisingClauseIndex = null,
                            revisionDrafts = it.revisionDrafts + (index to outcome.draft),
                            revisionError = null
                        )
                    }
                }
                is AiContractRevisionOutcome.Error -> {
                    _contractAnalyzeState.update {
                        it.copy(revisingClauseIndex = null, revisionError = outcome.message)
                    }
                }
            }
        }
    }

    fun generateContractNegotiationReply() {
        val state = _contractAnalyzeState.value
        val analysis = state.analysis ?: return
        if (state.isGeneratingNegotiationReply || analysis.riskyClauses.isEmpty()) return
        viewModelScope.launch {
            _contractAnalyzeState.update { it.copy(isGeneratingNegotiationReply = true, revisionError = null) }
            when (val outcome = aiAnalyzer.generateContractNegotiationReply(analysis.contractType, analysis.summary, analysis.riskyClauses)) {
                is AiTextOutcome.Success -> {
                    _contractAnalyzeState.update {
                        it.copy(
                            isGeneratingNegotiationReply = false,
                            negotiationReplyText = outcome.text,
                            revisionError = null
                        )
                    }
                }
                is AiTextOutcome.Error -> {
                    _contractAnalyzeState.update {
                        it.copy(isGeneratingNegotiationReply = false, revisionError = outcome.message)
                    }
                }
            }
        }
    }

    fun updateContractNegotiationReply(text: String) {
        _contractAnalyzeState.update { it.copy(negotiationReplyText = text) }
    }

    fun shareContractNegotiationReply() {
        val state = _contractAnalyzeState.value
        val text = state.negotiationReplyText.trim()
        if (text.isBlank()) return
        val context = getApplication<Application>()
        viewModelScope.launch {
            try {
                val file = withContext(Dispatchers.IO) {
                    DocumentToolsUtils.saveTextFile(context, "${state.documentTitle.ifBlank { "Sozlesme" }}_Muzakere_Taslagi", text)
                }
                PdfExporter.shareFile(context, file, "text/plain", "Yanıt Taslağını Paylaş")
            } catch (e: Exception) {
                Log.e(TAG, "Share negotiation reply failed", e)
                _toastMessage.tryEmit("Taslak paylaşılamadı.")
            }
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

    fun shareContractAnalysisPdf() {
        val st = _contractAnalyzeState.value
        val reportText = buildContractReportText()
        if (reportText.isBlank() && st.negotiationReplyText.isBlank()) return
        val context = getApplication<Application>()
        viewModelScope.launch {
            val file = withContext(Dispatchers.IO) {
                ContractAnalysisPdfExporter.exportToFile(
                    context = context,
                    title = st.documentTitle.ifBlank { "Sozlesme_Risk_Raporu" },
                    reportText = reportText,
                    negotiationReplyText = st.negotiationReplyText
                )
            }
            if (file != null) {
                PdfExporter.shareFile(context, file, "application/pdf", "Sözleşme Risk PDF Raporu")
            } else {
                _toastMessage.tryEmit("Sözleşme PDF raporu oluşturulamadı.")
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

    fun extractTasksFromHandwriting() {
        val s = _handwritingState.value
        if (s.cleanText.isBlank() || s.isExtractingTasks) return
        viewModelScope.launch {
            _handwritingState.update { it.copy(isExtractingTasks = true, taskError = null) }
            when (val outcome = aiAnalyzer.extractTasksFromNotes(s.cleanText, s.title)) {
                is AiHandwritingTasksOutcome.Success -> {
                    _handwritingState.update {
                        it.copy(
                            isExtractingTasks = false,
                            extractedTasks = outcome.tasks,
                            tasksExtractedOnce = true,
                            taskError = null
                        )
                    }
                    if (outcome.tasks.isEmpty()) {
                        _toastMessage.tryEmit("Bu notta eylem gerektiren görev veya tarih bulunamadı.")
                    } else {
                        _toastMessage.tryEmit("${outcome.tasks.size} görev çıkarıldı")
                    }
                }
                is AiHandwritingTasksOutcome.Error -> {
                    _handwritingState.update {
                        it.copy(isExtractingTasks = false, taskError = outcome.message)
                    }
                }
            }
        }
    }

    fun toggleHandwritingTaskDone(taskId: String) {
        _handwritingState.update { s ->
            s.copy(
                extractedTasks = s.extractedTasks.map { task ->
                    if (task.id == taskId) task.copy(isDone = !task.isDone) else task
                }
            )
        }
    }

    fun generateHandwritingSummaryAndChecklist() {
        val s = _handwritingState.value
        if (s.cleanText.isBlank() || s.isGeneratingSummary) return
        viewModelScope.launch {
            _handwritingState.update { it.copy(isGeneratingSummary = true, summaryError = null) }
            when (val outcome = aiAnalyzer.generateHandwritingSummaryAndChecklist(s.cleanText, s.title)) {
                is AiHandwritingSummaryOutcome.Success -> {
                    _handwritingState.update {
                        it.copy(
                            isGeneratingSummary = false,
                            summaryResult = outcome.result,
                            summaryError = null
                        )
                    }
                    _toastMessage.tryEmit("Düzenli özet ve kontrol listesi hazır")
                }
                is AiHandwritingSummaryOutcome.Error -> {
                    _handwritingState.update {
                        it.copy(isGeneratingSummary = false, summaryError = outcome.message)
                    }
                }
            }
        }
    }

    fun toggleHandwritingChecklistDone(itemId: String) {
        _handwritingState.update { s ->
            val current = s.summaryResult ?: return@update s
            s.copy(
                summaryResult = current.copy(
                    checklistItems = current.checklistItems.map { item ->
                        if (item.id == itemId) item.copy(isDone = !item.isDone) else item
                    }
                )
            )
        }
    }

    fun saveHandwritingChecklistToDocument() {
        val s = _handwritingState.value
        val docId = s.sourceDocumentId ?: return
        val items = s.summaryResult?.checklistItems.orEmpty()
        if (items.isEmpty()) return
        val lines = items.map { item ->
            if (item.group.isNotBlank()) "[${item.group}] ${item.text}" else item.text
        }
        val added = checklistStore.addItemsBatch(docId, lines)
        _toastMessage.tryEmit(
            if (added > 0) "$added madde belge görev listesine eklendi"
            else "Bu maddeler zaten görev listesinde mevcut"
        )
    }

    fun buildHandwritingSummaryText(): String {
        val s = _handwritingState.value
        val res = s.summaryResult ?: return ""
        return buildString {
            appendLine(res.headline.ifBlank { s.title.ifBlank { "Düzenli Not Özeti" } })
            if (res.executiveSummary.isNotBlank()) {
                appendLine()
                appendLine(res.executiveSummary)
            }
            if (res.keyTakeaways.isNotEmpty()) {
                appendLine()
                appendLine("ANA ÇIKARIMLAR")
                res.keyTakeaways.forEach { appendLine("• $it") }
            }
            if (res.checklistItems.isNotEmpty()) {
                appendLine()
                appendLine("KONTROL LİSTESİ")
                res.checklistItems.forEach { item ->
                    val box = if (item.isDone) "[x]" else "[ ]"
                    val grp = if (item.group.isNotBlank()) "(${item.group}) " else ""
                    appendLine("$box $grp${item.text}")
                }
            }
        }.trim()
    }

    fun addHandwritingTaskToCalendar(task: HandwritingTaskItem) {
        val fallbackDate = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US).format(java.util.Date())
        val event = AiExtractedDeadline(
            title = task.title,
            eventType = DeadlineEventType.APPOINTMENT,
            dateIso = task.dueDateIso.ifBlank { fallbackDate },
            timeText = task.timeText,
            notes = task.notes,
            suggestedReminderDaysBefore = 1
        )
        val ok = CalendarEventHelper.openAndroidCalendarInsert(getApplication(), event)
        if (!ok) _toastMessage.tryEmit("Takvim uygulaması açılamadı.")
    }

    fun setReminderFromHandwritingTask(task: HandwritingTaskItem) {
        val docId = _handwritingState.value.sourceDocumentId ?: return
        val doc = allDocumentsRaw.value.firstOrNull { it.document.id == docId } ?: return
        val ms = if (task.dueDateIso.isNotBlank()) {
            CalendarEventHelper.parseIsoDateToMillis(task.dueDateIso, task.timeText)
        } else {
            System.currentTimeMillis() + 24L * 60L * 60L * 1000L
        } ?: return
        setDocumentReminder(doc, ms, "${task.title}${if (task.notes.isNotBlank()) " — ${task.notes}" else ""}")
    }

    fun exportHandwritingTasksIcs() {
        val s = _handwritingState.value
        val dated = s.extractedTasks.filter { it.dueDateIso.isNotBlank() }
        if (dated.isEmpty()) {
            _toastMessage.tryEmit("Takvim dosyası için tarihli görev bulunamadı.")
            return
        }
        val events = dated.map { task ->
            AiExtractedDeadline(
                title = task.title,
                eventType = DeadlineEventType.OTHER,
                dateIso = task.dueDateIso,
                timeText = task.timeText,
                notes = task.notes,
                suggestedReminderDaysBefore = 1
            )
        }
        val ok = CalendarEventHelper.shareIcsFile(
            context = getApplication(),
            events = events,
            baseName = s.title.ifBlank { "not_gorevleri" }
        )
        if (!ok) _toastMessage.tryEmit(".ics dosyası oluşturulamadı.")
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
            val (extracted, pageTexts) = withContext(Dispatchers.IO) {
                val imgs = PdfImageExtractor.extractFromDocument(context, docWithPages)
                val txts = PdfImageExtractor.extractTextPerPageFromDocument(docWithPages)
                imgs to txts
            }
            _pdfImageExtractState.update {
                it.copy(
                    isLoading = false,
                    images = extracted,
                    selectedIds = extracted.map { img -> img.id }.toSet(),
                    pageTexts = pageTexts,
                    selectedTextPages = pageTexts.filter { p -> p.text.isNotBlank() }.map { p -> p.pageNumber }.toSet(),
                    errorMessage = if (extracted.isEmpty() && pageTexts.isEmpty()) "Belgeden görsel veya metin çıkarılamadı." else null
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
        val current = _pdfImageExtractState.value
        if (current.mode == mode) return
        val uri = current.sourceUri
        if (uri == null) {
            // For saved document sources, switch cleanly between already-loaded pages & text
            _pdfImageExtractState.update { it.copy(mode = mode, errorMessage = null) }
            return
        }
        viewModelScope.launch {
            _pdfImageExtractState.update {
                it.copy(
                    mode = mode,
                    isLoading = true,
                    errorMessage = null
                )
            }
            loadPdfImagesFromUri(uri, mode)
        }
    }

    private suspend fun loadPdfImagesFromUri(uri: Uri, mode: PdfImageExtractMode) {
        val context = getApplication<Application>()
        if (mode == PdfImageExtractMode.TEXT_CONTENT) {
            val texts = withContext(Dispatchers.IO) {
                PdfImageExtractor.extractTextPerPageFromUri(context, uri)
            }
            _pdfImageExtractState.update {
                it.copy(
                    isLoading = false,
                    pageTexts = texts,
                    selectedTextPages = texts.filter { p -> p.text.isNotBlank() }.map { p -> p.pageNumber }.toSet(),
                    errorMessage = null
                )
            }
            return
        }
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
            if (s.mode == PdfImageExtractMode.TEXT_CONTENT) {
                val nonEmptyPages = s.pageTexts.filter { it.text.isNotBlank() }.map { it.pageNumber }.toSet()
                val allSelected = nonEmptyPages.isNotEmpty() && s.selectedTextPages.size == nonEmptyPages.size
                s.copy(selectedTextPages = if (allSelected) emptySet() else nonEmptyPages)
            } else {
                val allSelected = s.images.isNotEmpty() && s.selectedIds.size == s.images.size
                s.copy(selectedIds = if (allSelected) emptySet() else s.images.map { it.id }.toSet())
            }
        }
    }

    fun toggleExtractedTextPage(pageNumber: Int) {
        _pdfImageExtractState.update { s ->
            val next = s.selectedTextPages.toMutableSet()
            if (!next.add(pageNumber)) next.remove(pageNumber)
            s.copy(selectedTextPages = next)
        }
    }

    fun shareSelectedPdfText() {
        val s = _pdfImageExtractState.value
        val content = s.selectedCombinedText
        if (content.isBlank()) {
            _toastMessage.tryEmit("Paylaşılacak metin bulunamadı.")
            return
        }
        viewModelScope.launch {
            val baseName = s.sourceLabel.removeSuffix(".pdf").ifBlank { "pdf_metin" }
            val ok = withContext(Dispatchers.IO) {
                PdfImageExtractor.shareExtractedTextFile(getApplication(), content, baseName)
            }
            if (!ok) _toastMessage.tryEmit("Metin dosyası oluşturulamadı.")
        }
    }

    fun saveSelectedPdfTextToUri(uri: Uri) {
        val s = _pdfImageExtractState.value
        val content = s.selectedCombinedText
        if (content.isBlank()) {
            _toastMessage.tryEmit("Kaydedilecek metin bulunamadı.")
            return
        }
        viewModelScope.launch {
            val ok = withContext(Dispatchers.IO) {
                PdfImageExtractor.saveExtractedTextToUri(getApplication(), uri, content)
            }
            _toastMessage.tryEmit(if (ok) "PDF metni (.txt) kaydedildi" else "Metin dosyası kaydedilemedi.")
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

    fun shareCompareDiffPdf() {
        val st = _compareState.value
        val res = st.result ?: return
        val context = getApplication<Application>()
        viewModelScope.launch {
            val file = withContext(Dispatchers.IO) {
                DocumentComparePdfExporter.exportToFile(
                    context = context,
                    titleA = st.docATitle,
                    titleB = st.docBTitle,
                    result = res
                )
            }
            if (file != null) {
                PdfExporter.shareFile(context, file, "application/pdf", "Renkli Fark Raporu PDF")
            } else {
                _toastMessage.tryEmit("Karşılaştırma PDF raporu oluşturulamadı.")
            }
        }
    }

    fun saveQuizAttempt(
        title: String,
        questions: List<com.example.scanner.StudyQuizQuestion>,
        selectedAnswers: Map<Int, Int>,
        durationSeconds: Int,
        difficultyLabel: String = "Orta"
    ) {
        if (questions.isEmpty()) return
        val correctCount = selectedAnswers.entries.count { (idx, ans) ->
            questions.getOrNull(idx)?.correctIndex == ans
        }
        val missed = questions.mapIndexedNotNull { idx, q ->
            val ans = selectedAnswers[idx]
            if (ans == null || ans != q.correctIndex) q.question else null
        }
        val record = QuizAttemptRecord(
            title = title.ifBlank { "Çoktan Seçmeli Quiz" },
            totalQuestions = questions.size,
            correctCount = correctCount,
            durationSeconds = durationSeconds,
            difficultyLabel = difficultyLabel,
            missedQuestions = missed,
            questions = questions,
            selectedAnswers = selectedAnswers
        )
        val updated = listOf(record) + _quizHistory.value
        _quizHistory.value = updated
        viewModelScope.launch(Dispatchers.IO) {
            QuizHistoryStore.saveAll(getApplication(), updated)
        }
        _toastMessage.tryEmit("Quiz sonucu kaydedildi: $correctCount/${questions.size} doğru")
    }

    fun deleteQuizHistoryItem(id: String) {
        val updated = _quizHistory.value.filterNot { it.id == id }
        _quizHistory.value = updated
        viewModelScope.launch(Dispatchers.IO) {
            QuizHistoryStore.saveAll(getApplication(), updated)
        }
    }

    fun openQuizHistoryAttempt(record: QuizAttemptRecord) {
        _studyPackState.value = StudyPackUiState(
            documentId = null,
            documentTitle = record.title,
            isLoading = false,
            pack = AiStudyPackResult(
                title = record.title,
                overview = "Geçmiş deneme: ${record.correctCount}/${record.totalQuestions} doğru (%${record.scorePercent})",
                flashcards = emptyList(),
                quizQuestions = record.questions
            ),
            preferQuizTab = true
        )
    }

    fun shareQuizPdf(selectedAnswers: Map<Int, Int> = emptyMap()) {
        val pack = _studyPackState.value.pack ?: return
        if (pack.quizQuestions.isEmpty()) {
            _toastMessage.tryEmit("PDF için test sorusu bulunamadı.")
            return
        }
        val context = getApplication<Application>()
        val plan = _personalStudyPlan.value
        viewModelScope.launch {
            val file = withContext(Dispatchers.IO) {
                QuizPdfExporter.exportToFile(
                    context = context,
                    title = pack.title,
                    questions = pack.quizQuestions,
                    selectedAnswers = selectedAnswers,
                    studyPlanText = plan
                )
            }
            if (file != null) {
                PdfExporter.shareFile(context, file, "application/pdf", "Cevap Anahtarlı Quiz PDF")
            } else {
                _toastMessage.tryEmit("Quiz PDF oluşturulamadı.")
            }
        }
    }

    fun generatePersonalStudyPlan(missedQuestions: List<String>) {
        if (_isGeneratingStudyPlan.value || missedQuestions.isEmpty()) return
        val title = _studyPackState.value.pack?.title ?: _studyPackState.value.documentTitle
        viewModelScope.launch {
            _isGeneratingStudyPlan.value = true
            try {
                val text = aiAnalyzer.generatePersonalStudyPlan(missedQuestions, title)
                _personalStudyPlan.value = text.ifBlank { "Çalışma planı şu anda üretilemedi." }
            } catch (e: Exception) {
                Log.e(TAG, "Personal study plan failed", e)
                _toastMessage.tryEmit("Çalışma planı oluşturulamadı.")
            } finally {
                _isGeneratingStudyPlan.value = false
            }
        }
    }

    fun generateMonthlyArchiveInsight(statsSummary: String) {
        if (_isGeneratingArchiveInsight.value) return
        viewModelScope.launch {
            _isGeneratingArchiveInsight.value = true
            try {
                val text = aiAnalyzer.generateMonthlyArchiveInsight(statsSummary)
                _archiveInsightText.value = text
            } catch (e: Exception) {
                Log.e(TAG, "Monthly archive insight failed", e)
                _toastMessage.tryEmit("Aylık arşiv yorumu oluşturulamadı.")
            } finally {
                _isGeneratingArchiveInsight.value = false
            }
        }
    }

    fun shareArchiveStatsPdf(payload: ArchiveStatsPdfPayload) {
        val context = getApplication<Application>()
        viewModelScope.launch {
            val file = withContext(Dispatchers.IO) {
                ArchiveStatsPdfExporter.exportToFile(context, payload)
            }
            if (file != null) {
                PdfExporter.shareFile(context, file, "application/pdf", "Arşiv İstatistik Raporu PDF")
            } else {
                _toastMessage.tryEmit("Arşiv istatistik PDF raporu oluşturulamadı.")
            }
        }
    }

    fun prioritizeControlCenterTasks(tasksSummary: String) {
        if (_isGeneratingControlPriority.value || tasksSummary.isBlank()) return
        viewModelScope.launch {
            _isGeneratingControlPriority.value = true
            try {
                val text = aiAnalyzer.prioritizeOpenTasks(tasksSummary)
                _controlPriorityText.value = text
            } catch (e: Exception) {
                Log.e(TAG, "Prioritize tasks failed", e)
                _toastMessage.tryEmit("Öncelik sıralaması oluşturulamadı.")
            } finally {
                _isGeneratingControlPriority.value = false
            }
        }
    }

    fun shareWeeklyControlSummaryPdf() {
        val context = getApplication<Application>()
        val reminders = reminderDocuments.value
        val meetings = _meetingRecords.value
        val openDocTasks = allChecklists.value.values.sumOf { list -> list.count { !it.isDone } }
        val completedMeetingTasks = meetings.sumOf { rec -> rec.result.actionItems.indices.count { it in rec.completedActionIndices } }
        val completedDocTasks = allChecklists.value.values.sumOf { list -> list.count { it.isDone } }
        val priorityText = _controlPriorityText.value
        viewModelScope.launch {
            val file = withContext(Dispatchers.IO) {
                WeeklyControlSummaryPdfExporter.exportToFile(
                    context = context,
                    reminderDocs = reminders,
                    meetingRecords = meetings,
                    openDocTaskCount = openDocTasks,
                    completedTotalTasks = completedMeetingTasks + completedDocTasks,
                    priorityNote = priorityText
                )
            }
            if (file != null) {
                PdfExporter.shareFile(context, file, "application/pdf", "Haftalık Kontrol Özeti PDF")
            } else {
                _toastMessage.tryEmit("Haftalık özet PDF oluşturulamadı.")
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

    fun generateQuizForDocument(
        docWithPages: DocumentWithPages,
        quizCount: Int = 8,
        difficultyLabel: String = "Orta"
    ) {
        val targetPath = docWithPages.coverPath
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
                isLoading = true,
                preferQuizTab = true
            )
            val bmp = readable?.let { path ->
                withContext(Dispatchers.IO) { DocumentImageProcessor.loadBitmapFromFile(path, 1536) }
            }
            try {
                when (
                    val outcome = aiAnalyzer.generateMultipleChoiceQuiz(
                        sourceBitmap = bmp,
                        extraOcrText = docWithPages.document.extractedText,
                        documentTitle = docWithPages.document.title,
                        quizCount = quizCount,
                        difficultyLabel = difficultyLabel
                    )
                ) {
                    is AiStudyPackOutcome.Success -> {
                        _studyPackState.update {
                            it.copy(isLoading = false, pack = outcome.pack, errorMessage = null, preferQuizTab = true)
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
    }

    fun generateQuizFromText(
        title: String,
        rawText: String,
        quizCount: Int = 8,
        difficultyLabel: String = "Orta"
    ) {
        val cleanText = rawText.trim()
        if (cleanText.length < 20) {
            _toastMessage.tryEmit("Lütfen en az birkaç cümlelik not metni girin.")
            return
        }
        val cleanTitle = title.trim().ifBlank { "Notlarım" }
        viewModelScope.launch {
            _studyPackState.value = StudyPackUiState(
                documentId = null,
                documentTitle = cleanTitle,
                sourcePreviewPath = null,
                extraOcrText = cleanText,
                isLoading = true,
                preferQuizTab = true
            )
            when (
                val outcome = aiAnalyzer.generateMultipleChoiceQuiz(
                    sourceBitmap = null,
                    extraOcrText = cleanText,
                    documentTitle = cleanTitle,
                    quizCount = quizCount,
                    difficultyLabel = difficultyLabel
                )
            ) {
                is AiStudyPackOutcome.Success -> {
                    _studyPackState.update {
                        it.copy(isLoading = false, pack = outcome.pack, errorMessage = null, preferQuizTab = true)
                    }
                }
                is AiStudyPackOutcome.Error -> {
                    _studyPackState.update {
                        it.copy(isLoading = false, errorMessage = outcome.message)
                    }
                }
            }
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

    fun generateTargetedStudyPack(weakTopics: List<String>, missedQuestions: List<String>) {
        val s = _studyPackState.value
        if (s.isGeneratingTargeted || s.pack == null) return
        viewModelScope.launch {
            _studyPackState.update { it.copy(isGeneratingTargeted = true, targetedError = null) }
            val bmp = s.sourcePreviewPath?.let { path ->
                withContext(Dispatchers.IO) { DocumentImageProcessor.loadBitmapFromFile(path, 1536) }
            }
            try {
                when (
                    val outcome = aiAnalyzer.generateTargetedStudyPack(
                        sourceBitmap = bmp,
                        extraOcrText = s.extraOcrText,
                        documentTitle = s.documentTitle,
                        weakTopics = weakTopics,
                        missedQuestions = missedQuestions
                    )
                ) {
                    is AiStudyPackOutcome.Success -> {
                        _studyPackState.update {
                            it.copy(
                                isGeneratingTargeted = false,
                                targetedPack = outcome.pack,
                                targetedError = null
                            )
                        }
                        _toastMessage.tryEmit("Pekiştirme soruları ve açıklamalar hazır")
                    }
                    is AiStudyPackOutcome.Error -> {
                        _studyPackState.update {
                            it.copy(isGeneratingTargeted = false, targetedError = outcome.message)
                        }
                    }
                }
            } finally {
                bmp?.recycle()
            }
        }
    }

    fun clearTargetedStudyPack() {
        _studyPackState.update { it.copy(targetedPack = null, targetedError = null) }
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
                    it.copy(
                        isLoading = false,
                        result = outcome.result,
                        errorMessage = null,
                        examples = emptyList(),
                        examplesError = null,
                        isGeneratingExamples = false
                    )
                }
            }
            is AiPlainLanguageOutcome.Error -> {
                _plainLanguageState.update {
                    it.copy(isLoading = false, errorMessage = outcome.message)
                }
            }
        }
    }

    fun generatePlainLanguageExamplesNow() {
        val snapshot = _plainLanguageState.value
        val result = snapshot.result ?: return
        if (snapshot.isGeneratingExamples) return
        viewModelScope.launch {
            _plainLanguageState.update {
                it.copy(isGeneratingExamples = true, examplesError = null)
            }
            when (
                val outcome = aiAnalyzer.generatePlainLanguageExamples(
                    domain = snapshot.domain,
                    title = snapshot.documentTitle,
                    result = result,
                    ocrText = snapshot.extraOcrText
                )
            ) {
                is AiPlainExamplesOutcome.Success -> {
                    _plainLanguageState.update {
                        it.copy(
                            isGeneratingExamples = false,
                            examples = outcome.items,
                            examplesError = null
                        )
                    }
                }
                is AiPlainExamplesOutcome.Error -> {
                    _plainLanguageState.update {
                        it.copy(
                            isGeneratingExamples = false,
                            examplesError = outcome.message
                        )
                    }
                }
            }
        }
    }

    fun openAnomalyAuditFromPlainLanguage() {
        val s = _plainLanguageState.value
        _anomalyAuditState.value = AnomalyAuditUiState(
            documentId = s.documentId,
            documentTitle = s.documentTitle.ifBlank { "Sadeleştirilen Belge" },
            sourcePreviewPath = s.sourcePreviewPath,
            extraText = s.extraOcrText.ifBlank { s.result?.plainSummary.orEmpty() }
        )
        if (!s.sourcePreviewPath.isNullOrBlank() || s.extraOcrText.isNotBlank() || !s.result?.plainSummary.isNullOrBlank()) {
            runAnomalyScanNow()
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

    fun shareAudioReaderPdf(
        highlights: List<String>,
        chunks: List<String>,
        estimatedSeconds: Int?,
        isSummaryMode: Boolean
    ) {
        if (chunks.isEmpty()) return
        val context = getApplication<Application>()
        val title = _audioReaderState.value.documentTitle.ifBlank { "Sesli_Okuma_Ozeti" }
        viewModelScope.launch {
            val file = withContext(Dispatchers.IO) {
                ReadingPdfExporter.exportToFile(
                    context = context,
                    title = title,
                    highlights = highlights,
                    chunks = chunks,
                    estimatedSeconds = estimatedSeconds,
                    isSummaryMode = isSummaryMode
                )
            }
            if (file != null) {
                PdfSecurityHelper.sharePdfFile(context, file, "Bölümlü Okuma PDF'ini Paylaş")
            } else {
                _toastMessage.tryEmit("Bölümlü okuma PDF'i oluşturulamadı.")
            }
        }
    }

    fun saveAudioReaderPdfToUri(
        targetUri: Uri,
        highlights: List<String>,
        chunks: List<String>,
        estimatedSeconds: Int?,
        isSummaryMode: Boolean
    ) {
        if (chunks.isEmpty()) return
        val context = getApplication<Application>()
        val title = _audioReaderState.value.documentTitle.ifBlank { "Sesli_Okuma_Ozeti" }
        viewModelScope.launch {
            val ok = withContext(Dispatchers.IO) {
                ReadingPdfExporter.exportToUri(
                    context = context,
                    targetUri = targetUri,
                    title = title,
                    highlights = highlights,
                    chunks = chunks,
                    estimatedSeconds = estimatedSeconds,
                    isSummaryMode = isSummaryMode
                )
            }
            _toastMessage.tryEmit(
                if (ok) "Bölümlü okuma PDF'i kaydedildi"
                else "PDF kaydedilemedi."
            )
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

    fun openTargetSizePackager(initialPreset: PdfTargetSizePreset = PdfTargetSizePreset.UNDER_2_MB) {
        _pdfCompressorState.value = PdfCompressorUiState(
            targetPreset = initialPreset,
            customTargetMb = if (initialPreset.targetMb > 0f) initialPreset.targetMb else 2.0f
        )
    }

    fun openTargetSizePackagerForDocument(
        doc: DocumentWithPages,
        initialPreset: PdfTargetSizePreset = PdfTargetSizePreset.UNDER_2_MB
    ) {
        openPdfCompressorForDocument(doc)
        _pdfCompressorState.update {
            it.copy(
                targetPreset = initialPreset,
                customTargetMb = if (initialPreset.targetMb > 0f) initialPreset.targetMb else 2.0f
            )
        }
    }

    fun selectCompressLevel(level: PdfCompressLevel) {
        _pdfCompressorState.update {
            it.copy(
                level = level,
                targetPreset = PdfTargetSizePreset.NONE,
                customJpegQuality = level.jpegQuality
            )
        }
    }

    fun selectCompressTargetPreset(preset: PdfTargetSizePreset) {
        _pdfCompressorState.update {
            it.copy(
                targetPreset = preset,
                customTargetMb = if (preset.targetMb > 0f) preset.targetMb else it.customTargetMb
            )
        }
    }

    fun updateCompressCustomTargetMb(mb: Float) {
        _pdfCompressorState.update {
            it.copy(customTargetMb = mb.coerceIn(0.5f, 20f))
        }
    }

    fun toggleCompressGrayscale(enabled: Boolean) {
        _pdfCompressorState.update { it.copy(grayscale = enabled) }
    }

    fun updateCompressQuality(quality: Int) {
        _pdfCompressorState.update {
            it.copy(
                targetPreset = PdfTargetSizePreset.NONE,
                customJpegQuality = quality.coerceIn(25, 90)
            )
        }
    }

    fun runPdfCompression() {
        val s = _pdfCompressorState.value
        val src = s.sourcePdfPath ?: return
        if (s.isCompressing) return
        viewModelScope.launch {
            _pdfCompressorState.update { it.copy(isCompressing = true, errorMessage = null) }
            val context = getApplication<Application>()
            val res = withContext(Dispatchers.IO) {
                if (s.targetPreset != PdfTargetSizePreset.NONE) {
                    val targetMb = if (s.targetPreset.targetMb > 0f) s.targetPreset.targetMb else s.customTargetMb
                    val targetBytes = (targetMb * 1024f * 1024f).toLong().coerceAtLeast(250L * 1024L)
                    PdfCompressorHelper.compressPdfToTargetSize(
                        context = context,
                        sourcePdfPath = src,
                        baseName = s.sourceDisplayName,
                        targetBytes = targetBytes,
                        grayscale = s.grayscale
                    )
                } else {
                    PdfCompressorHelper.compressPdf(
                        context = context,
                        sourcePdfPath = src,
                        baseName = s.sourceDisplayName,
                        level = s.level,
                        grayscale = s.grayscale,
                        customJpegQuality = s.customJpegQuality
                    )
                }
            }
            when (res) {
                is PdfCompressResult.Success -> {
                    _pdfCompressorState.update {
                        it.copy(
                            isCompressing = false,
                            compressedFile = res.outputFile,
                            compressedSizeBytes = res.compressedSizeBytes,
                            lastTargetBytes = res.targetBytes,
                            hitTargetSize = res.hitTargetSize,
                            appliedQuality = res.appliedQuality,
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

    // --- AI Meeting Minutes, Voice Recording & Action Items ---
    fun clearMeetingMinutesState() {
        meetingAudioRecorder.stopAndDiscardIfActive()
        _meetingMinutesState.value = MeetingMinutesUiState()
    }

    fun startMeetingAudioRecording() {
        val started = meetingAudioRecorder.startRecording()
        if (started == null) {
            _toastMessage.tryEmit("Ses kaydı başlatılamadı. Mikrofon iznini kontrol edin.")
            return
        }
        _meetingMinutesState.update {
            it.copy(
                isRecordingAudio = true,
                recordingStartedAtMs = System.currentTimeMillis(),
                errorMessage = null
            )
        }
    }

    fun stopMeetingAudioRecordingAndAnalyze(autoAnalyze: Boolean = true) {
        val file = meetingAudioRecorder.stopRecording()
        if (file == null) {
            _meetingMinutesState.update {
                it.copy(
                    isRecordingAudio = false,
                    recordingStartedAtMs = 0L,
                    errorMessage = "Ses kaydı çok kısa veya kaydedilemedi."
                )
            }
            return
        }
        _meetingMinutesState.update {
            it.copy(
                documentId = null,
                documentTitle = it.documentTitle.ifBlank { "Sesli Toplantı Kaydı" },
                audioFilePath = file.absolutePath,
                audioDisplayName = file.name,
                audioMimeType = "audio/mp4",
                isRecordingAudio = false,
                recordingStartedAtMs = 0L,
                result = null,
                errorMessage = null
            )
        }
        if (autoAnalyze) {
            generateMeetingMinutesNow()
        }
    }

    fun loadMeetingAudioFromUri(uri: Uri, autoAnalyze: Boolean = false) {
        viewModelScope.launch {
            val context = getApplication<Application>()
            val copied = withContext(Dispatchers.IO) {
                runCatching {
                    val rawMime = context.contentResolver.getType(uri)
                    val displayName = context.contentResolver.query(
                        uri,
                        arrayOf(android.provider.OpenableColumns.DISPLAY_NAME),
                        null,
                        null,
                        null
                    )?.use { cursor ->
                        if (cursor.moveToFirst()) cursor.getString(0) else null
                    }?.takeIf { it.isNotBlank() } ?: "Toplanti_Sesi_${System.currentTimeMillis()}.m4a"
                    val mime = FirebaseRuntimeHelper.normalizeAudioMimeType(rawMime, displayName)
                    val ext = when {
                        displayName.contains('.') -> displayName.substringAfterLast('.').lowercase(java.util.Locale.US).take(6)
                        mime.contains("mpeg") || mime.contains("mp3") -> "mp3"
                        mime.contains("wav") -> "wav"
                        mime.contains("ogg") -> "ogg"
                        mime.contains("aac") -> "aac"
                        else -> "m4a"
                    }
                    val target = File(meetingAudioRecorder.getAudioDir(), "Import_${System.currentTimeMillis()}.$ext")
                    var total = 0L
                    val limit = 18L * 1024L * 1024L
                    context.contentResolver.openInputStream(uri)?.use { input ->
                        target.outputStream().use { out ->
                            val buf = ByteArray(16 * 1024)
                            while (true) {
                                val read = input.read(buf)
                                if (read <= 0) break
                                total += read
                                if (total > limit) {
                                    target.delete()
                                    return@runCatching Triple<File?, String, String>(null, displayName, "TOO_LARGE")
                                }
                                out.write(buf, 0, read)
                            }
                        }
                    } ?: return@runCatching null
                    Triple(target, displayName, mime)
                }.getOrNull()
            }
            if (copied == null) {
                _meetingMinutesState.update {
                    it.copy(errorMessage = "Ses dosyası açılamadı. Lütfen desteklenen bir ses dosyası seçin.")
                }
                return@launch
            }
            if (copied.first == null && copied.third == "TOO_LARGE") {
                _meetingMinutesState.update {
                    it.copy(errorMessage = "Ses dosyası 18 MB sınırını aşıyor. Lütfen daha kısa bir kayıt seçin.")
                }
                return@launch
            }
            val savedFile = copied.first ?: return@launch
            _meetingMinutesState.update {
                it.copy(
                    documentId = null,
                    documentTitle = copied.second.substringBeforeLast('.').ifBlank { "Sesli Toplantı Kaydı" },
                    audioFilePath = savedFile.absolutePath,
                    audioDisplayName = copied.second,
                    audioMimeType = copied.third,
                    isRecordingAudio = false,
                    recordingStartedAtMs = 0L,
                    result = null,
                    errorMessage = null
                )
            }
            if (autoAnalyze) {
                generateMeetingMinutesNow()
            }
        }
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
                linkedDocumentId = doc.document.id,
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

    fun clearMeetingAudioAttachment() {
        meetingAudioRecorder.stopAndDiscardIfActive()
        _meetingMinutesState.update {
            it.copy(
                audioFilePath = null,
                audioDisplayName = "",
                audioMimeType = "audio/mp4",
                isRecordingAudio = false,
                recordingStartedAtMs = 0L,
                errorMessage = null
            )
        }
    }

    fun clearMeetingImageAttachment() {
        _meetingMinutesState.update {
            it.copy(
                documentId = null,
                sourcePreviewPath = null,
                errorMessage = null
            )
        }
    }

    fun generateMeetingMinutesNow() {
        val snapshot = _meetingMinutesState.value
        if (snapshot.isLoading) return
        val hasAudio = !snapshot.audioFilePath.isNullOrBlank()
        if (snapshot.sourcePreviewPath.isNullOrBlank() && snapshot.extraText.isBlank() && !hasAudio) {
            _meetingMinutesState.update {
                it.copy(errorMessage = "Lütfen bir ses kaydı alın, ses/görsel seçin veya toplantı notu yazın.")
            }
            return
        }
        viewModelScope.launch {
            _meetingMinutesState.update { it.copy(isLoading = true, errorMessage = null) }
            val (bmp, audioBytes) = withContext(Dispatchers.IO) {
                val loadedBmp = snapshot.sourcePreviewPath?.let { path ->
                    DocumentImageProcessor.loadBitmapFromFile(path, 1536)
                }
                val loadedAudio = snapshot.audioFilePath?.let { path ->
                    runCatching {
                        val f = File(path)
                        if (f.exists() && f.length() in 1L..(18L * 1024L * 1024L)) f.readBytes() else null
                    }.getOrNull()
                }
                loadedBmp to loadedAudio
            }
            val outcome = try {
                aiAnalyzer.extractMeetingMinutes(
                    sourceBitmap = bmp,
                    extraText = snapshot.extraText,
                    documentTitle = snapshot.documentTitle,
                    audioBytes = audioBytes,
                    audioMimeType = snapshot.audioMimeType
                )
            } finally {
                bmp?.recycle()
            }
            when (outcome) {
                is AiMeetingMinutesOutcome.Success -> {
                    val newId = java.util.UUID.randomUUID().toString()
                    _meetingMinutesState.update {
                        it.copy(
                            activeRecordId = newId,
                            isLoading = false,
                            documentTitle = outcome.result.title.ifBlank { it.documentTitle },
                            result = outcome.result,
                            completedActionIndices = emptySet(),
                            errorMessage = null
                        )
                    }
                    val linkedDocId = snapshot.linkedDocumentId ?: snapshot.documentId
                    val record = SavedMeetingRecord(
                        id = newId,
                        title = outcome.result.title.ifBlank { snapshot.documentTitle.ifBlank { "Toplantı Tutanağı" } },
                        createdAt = System.currentTimeMillis(),
                        audioFilePath = snapshot.audioFilePath,
                        audioDisplayName = snapshot.audioDisplayName,
                        result = outcome.result,
                        completedActionIndices = emptySet(),
                        linkedDocumentId = linkedDocId
                    )
                    val updated = listOf(record) + _meetingRecords.value
                    _meetingRecords.value = updated
                    withContext(Dispatchers.IO) {
                        MeetingRecordsStore.saveAll(getApplication(), updated)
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

    fun openSavedMeetingRecord(record: SavedMeetingRecord) {
        _meetingMinutesState.value = MeetingMinutesUiState(
            documentId = record.linkedDocumentId,
            linkedDocumentId = record.linkedDocumentId,
            activeRecordId = record.id,
            documentTitle = record.title,
            audioFilePath = record.audioFilePath,
            audioDisplayName = record.audioDisplayName,
            audioMimeType = FirebaseRuntimeHelper.normalizeAudioMimeType(
                rawMime = null,
                fileNameOrPath = record.audioFilePath ?: record.audioDisplayName
            ),
            result = record.result,
            completedActionIndices = record.completedActionIndices
        )
    }

    fun linkMeetingToDocument(recordId: String?, docId: Long?) {
        _meetingMinutesState.update {
            if (recordId == null || it.activeRecordId == recordId) {
                it.copy(linkedDocumentId = docId, documentId = docId)
            } else {
                it
            }
        }
        val targetId = recordId ?: _meetingMinutesState.value.activeRecordId ?: return
        val updated = _meetingRecords.value.map { rec ->
            if (rec.id == targetId) rec.copy(linkedDocumentId = docId) else rec
        }
        _meetingRecords.value = updated
        viewModelScope.launch(Dispatchers.IO) {
            MeetingRecordsStore.saveAll(getApplication(), updated)
        }
        _toastMessage.tryEmit(
            if (docId != null) "Tutanak belgeye bağlandı" else "Belge bağlantısı kaldırıldı"
        )
    }

    fun toggleMeetingActionCompleted(actionIndex: Int) {
        val currentState = _meetingMinutesState.value
        val nextSet = currentState.completedActionIndices.toMutableSet()
        if (!nextSet.add(actionIndex)) nextSet.remove(actionIndex)
        _meetingMinutesState.update { it.copy(completedActionIndices = nextSet) }
        val recordId = currentState.activeRecordId ?: return
        val updated = _meetingRecords.value.map { rec ->
            if (rec.id == recordId) rec.copy(completedActionIndices = nextSet) else rec
        }
        _meetingRecords.value = updated
        viewModelScope.launch(Dispatchers.IO) {
            MeetingRecordsStore.saveAll(getApplication(), updated)
        }
    }

    fun updateMeetingMinutesResult(
        updatedResult: AiMeetingMinutesResult,
        remappedCompletedIndices: Set<Int>? = null
    ) {
        val currentState = _meetingMinutesState.value
        val validIndices = (remappedCompletedIndices ?: currentState.completedActionIndices)
            .filter { it in updatedResult.actionItems.indices }
            .toSet()
        _meetingMinutesState.update {
            it.copy(
                documentTitle = updatedResult.title.ifBlank { it.documentTitle },
                result = updatedResult,
                completedActionIndices = validIndices
            )
        }
        val recordId = currentState.activeRecordId
        if (recordId != null) {
            val updatedRecords = _meetingRecords.value.map { rec ->
                if (rec.id == recordId) {
                    rec.copy(
                        title = updatedResult.title.ifBlank { rec.title },
                        result = updatedResult,
                        completedActionIndices = validIndices
                    )
                } else {
                    rec
                }
            }
            _meetingRecords.value = updatedRecords
            viewModelScope.launch(Dispatchers.IO) {
                MeetingRecordsStore.saveAll(getApplication(), updatedRecords)
            }
        }
        _toastMessage.tryEmit("Toplantı bilgileri güncellendi.")
    }

    fun toggleMeetingRecordActionCompleted(recordId: String, actionIndex: Int) {
        var toggledSet: Set<Int>? = null
        val updated = _meetingRecords.value.map { rec ->
            if (rec.id == recordId) {
                val nextSet = rec.completedActionIndices.toMutableSet()
                if (!nextSet.add(actionIndex)) nextSet.remove(actionIndex)
                toggledSet = nextSet
                rec.copy(completedActionIndices = nextSet)
            } else {
                rec
            }
        }
        _meetingRecords.value = updated
        val currentState = _meetingMinutesState.value
        if (currentState.activeRecordId == recordId && toggledSet != null) {
            _meetingMinutesState.update { it.copy(completedActionIndices = toggledSet!!) }
        }
        viewModelScope.launch(Dispatchers.IO) {
            MeetingRecordsStore.saveAll(getApplication(), updated)
        }
    }

    fun shareAllOpenMeetingTasksPdf() {
        val records = _meetingRecords.value
        val context = getApplication<Application>()
        viewModelScope.launch {
            val file = withContext(Dispatchers.IO) {
                OpenMeetingTasksPdfExporter.exportToFile(context, records)
            }
            if (file != null) {
                PdfExporter.shareFile(context, file, "application/pdf", "Açık Toplantı Görevleri PDF")
            } else {
                _toastMessage.tryEmit("Açık görevler PDF listesi oluşturulamadı.")
            }
        }
    }

    fun deleteMeetingRecord(id: String) {
        val target = _meetingRecords.value.firstOrNull { it.id == id }
        val updated = _meetingRecords.value.filterNot { it.id == id }
        _meetingRecords.value = updated
        viewModelScope.launch(Dispatchers.IO) {
            MeetingRecordsStore.saveAll(getApplication(), updated)
            val audioPath = target?.audioFilePath
            if (!audioPath.isNullOrBlank()) {
                val file = File(audioPath)
                val audioDir = meetingAudioRecorder.getAudioDir()
                if (file.exists() && file.parentFile?.absolutePath == audioDir.absolutePath) {
                    runCatching { file.delete() }
                }
            }
        }
        _toastMessage.tryEmit("Toplantı kaydı silindi.")
    }

    fun shareMeetingMinutesPdf(result: AiMeetingMinutesResult? = null, sourceLabel: String = "") {
        val state = _meetingMinutesState.value
        val targetResult = result ?: state.result ?: return
        val label = sourceLabel.ifBlank { state.audioDisplayName.ifBlank { state.documentTitle } }
        val context = getApplication<Application>()
        viewModelScope.launch {
            val file = withContext(Dispatchers.IO) {
                MeetingMinutesPdfExporter.exportToFile(context, targetResult, label)
            }
            if (file != null) {
                PdfExporter.shareFile(context, file, "application/pdf", "Toplantı Tutanağını Paylaş")
            } else {
                _toastMessage.tryEmit("PDF raporu oluşturulamadı.")
            }
        }
    }

    fun saveMeetingMinutesPdfToUri(targetUri: Uri) {
        val state = _meetingMinutesState.value
        val targetResult = state.result ?: return
        val label = state.audioDisplayName.ifBlank { state.documentTitle }
        val context = getApplication<Application>()
        viewModelScope.launch {
            val ok = withContext(Dispatchers.IO) {
                MeetingMinutesPdfExporter.exportToUri(context, targetUri, targetResult, label)
            }
            _toastMessage.tryEmit(if (ok) "Toplantı PDF raporu kaydedildi." else "PDF raporu kaydedilemedi.")
        }
    }

    fun addMeetingItemToCalendar(title: String, rawDateText: String, notes: String = "") {
        val parsedIso = CalendarEventHelper.parseFlexibleTurkishDateIso(rawDateText)
        val fallbackIso = java.text.SimpleDateFormat("yyyy-MM-dd", Locale.US).format(
            java.util.Date(System.currentTimeMillis() + 24L * 60L * 60L * 1000L)
        )
        val timeMatch = Regex("(\\d{1,2}:\\d{2})").find(rawDateText)?.groupValues?.get(1).orEmpty()
        val event = AiExtractedDeadline(
            title = title.ifBlank { "Toplantı Görevi" }.take(90),
            dateIso = parsedIso ?: fallbackIso,
            timeText = timeMatch,
            eventType = if (title.startsWith("Sonraki Toplantı")) DeadlineEventType.APPOINTMENT else DeadlineEventType.OTHER,
            notes = buildString {
                if (notes.isNotBlank()) append(notes)
                if (parsedIso == null && rawDateText.isNotBlank()) {
                    if (isNotEmpty()) append(" • ")
                    append("Belirtilen tarih: $rawDateText")
                }
            },
            suggestedReminderDaysBefore = 1
        )
        val ok = CalendarEventHelper.openAndroidCalendarInsert(getApplication(), event)
        if (!ok) {
            _toastMessage.tryEmit("Cihazda uygun takvim uygulaması bulunamadı.")
        }
    }

    fun exportMeetingMinutesToCalendarIcs() {
        val result = _meetingMinutesState.value.result ?: return
        val events = CalendarEventHelper.buildMeetingCalendarEvents(result)
        if (events.isEmpty()) {
            _toastMessage.tryEmit("Takvime eklenecek karar veya görev bulunamadı.")
            return
        }
        val ok = CalendarEventHelper.shareIcsFile(
            context = getApplication(),
            events = events,
            baseName = result.title.ifBlank { "Toplanti_Takvimi" }
        )
        if (!ok) {
            _toastMessage.tryEmit("Takvim dosyası (.ics) oluşturulamadı.")
        }
    }

    fun exportSavedMeetingRecordToCalendarIcs(record: SavedMeetingRecord) {
        val events = CalendarEventHelper.buildMeetingCalendarEvents(record.result)
        if (events.isEmpty()) {
            addMeetingItemToCalendar(
                title = record.title,
                rawDateText = record.result.nextMeetingDate,
                notes = record.result.summary
            )
            return
        }
        val ok = CalendarEventHelper.shareIcsFile(
            context = getApplication(),
            events = events,
            baseName = record.title.ifBlank { "Toplanti_Takvimi" }
        )
        if (!ok) {
            _toastMessage.tryEmit("Takvim dosyası (.ics) oluşturulamadı.")
        }
    }

    fun createReminderFromMeetingRecord(record: SavedMeetingRecord) {
        val openAction = record.result.actionItems.firstOrNull { item ->
            val idx = record.result.actionItems.indexOf(item)
            idx !in record.completedActionIndices
        }
        val rawDate = openAction?.dueDate?.ifBlank { record.result.nextMeetingDate }
            ?: record.result.nextMeetingDate
        val title = openAction?.task?.let { "${record.title}: $it" } ?: record.title
        val notes = buildString {
            if (openAction != null && openAction.owner.isNotBlank()) append("Sorumlu: ${openAction.owner} • ")
            if (record.result.summary.isNotBlank()) append(record.result.summary.take(120))
        }
        val linkedDoc = record.linkedDocumentId?.let { id ->
            allDocumentsRaw.value.firstOrNull { it.document.id == id }
        }
        val parsedIso = CalendarEventHelper.parseFlexibleTurkishDateIso(rawDate)
        if (linkedDoc != null && parsedIso != null) {
            val triggerMs = CalendarEventHelper.parseIsoDateToMillis(parsedIso, "09:00")
            if (triggerMs != null) {
                setDocumentReminder(linkedDoc, triggerMs, title.take(120))
                _toastMessage.tryEmit("Bağlı belge için hatırlatıcı kuruldu")
                return
            }
        }
        addMeetingItemToCalendar(title = title, rawDateText = rawDate, notes = notes)
    }

    fun togglePageBookmark(docId: Long, pageId: Long) {
        val currentMap = _pageBookmarks.value.toMutableMap()
        val currentSet = currentMap[docId].orEmpty().toMutableSet()
        val added = if (pageId in currentSet) {
            currentSet.remove(pageId)
            false
        } else {
            currentSet.add(pageId)
            true
        }
        if (currentSet.isEmpty()) currentMap.remove(docId) else currentMap[docId] = currentSet
        _pageBookmarks.value = currentMap
        viewModelScope.launch(Dispatchers.IO) {
            PageBookmarkStore.saveAll(getApplication(), currentMap)
        }
        _toastMessage.tryEmit(if (added) "Sayfaya yer imi eklendi" else "Yer imi kaldırıldı")
    }

    fun exportBookmarkedPagesPdf(doc: DocumentWithPages) {
        val pageIds = _pageBookmarks.value[doc.document.id].orEmpty()
        if (pageIds.isEmpty()) {
            _toastMessage.tryEmit("Önce en az bir sayfaya yer imi ekleyin.")
            return
        }
        val context = getApplication<Application>()
        viewModelScope.launch {
            val file = withContext(Dispatchers.IO) {
                BookmarkedPagesPdfExporter.exportToFile(context, doc, pageIds)
            }
            if (file != null) {
                PdfExporter.shareFile(context, file, "application/pdf", "Yer İmli Sayfalar Özeti")
            } else {
                _toastMessage.tryEmit("Yer imli sayfalar PDF olarak oluşturulamadı.")
            }
        }
    }

    fun createAutoReminderFromWarranty() {
        val state = _warrantyGuideState.value
        val r = state.result ?: return
        val parsedIso = CalendarEventHelper.parseFlexibleTurkishDateIso(r.warrantyEndDate)
            ?: CalendarEventHelper.parseFlexibleTurkishDateIso(r.returnRights)
        if (parsedIso == null) {
            _toastMessage.tryEmit("Belgede otomatik hatırlatıcıya dönüştürülecek tarih bulunamadı.")
            return
        }
        val targetMs = CalendarEventHelper.parseIsoDateToMillis(parsedIso, "09:00") ?: return
        val remindMs = (targetMs - 7L * 24L * 60L * 60L * 1000L).takeIf { it > System.currentTimeMillis() + 60_000L }
            ?: targetMs
        val note = "Garanti bitiş tarihi: ${r.warrantyEndDate.ifBlank { parsedIso }} • ${r.productName}"
        val docId = state.documentId
        val linkedDoc = docId?.let { id -> allDocumentsRaw.value.firstOrNull { it.document.id == id } }
        if (linkedDoc != null) {
            setDocumentReminder(linkedDoc, remindMs, note)
            _toastMessage.tryEmit("Garanti hatırlatıcısı kuruldu (${CalendarEventHelper.formatShortTurkishDate(parsedIso)})")
        } else {
            val ok = CalendarEventHelper.openAndroidCalendarInsert(
                getApplication(),
                AiExtractedDeadline(
                    title = "Garanti Sonu: ${r.productName.ifBlank { "Ürün" }}",
                    dateIso = parsedIso,
                    timeText = "09:00",
                    eventType = DeadlineEventType.EXPIRY,
                    notes = note,
                    suggestedReminderDaysBefore = 7
                )
            )
            if (!ok) _toastMessage.tryEmit("Takvim uygulaması açılamadı.")
        }
    }

    fun createAutoReminderFromContract() {
        val state = _contractAnalyzeState.value
        val analysis = state.analysis ?: return
        val candidateTexts = buildList {
            add(analysis.summary)
            addAll(analysis.keyObligations)
            analysis.riskyClauses.forEach {
                add(it.excerpt)
                add(it.explanation)
            }
        }
        val parsedIso = candidateTexts.firstNotNullOfOrNull {
            CalendarEventHelper.parseFlexibleTurkishDateIso(it)
        }
        if (parsedIso == null) {
            _toastMessage.tryEmit("Sözleşme analizinde net bir kritik tarih bulunamadı.")
            return
        }
        val targetMs = CalendarEventHelper.parseIsoDateToMillis(parsedIso, "09:00") ?: return
        val remindMs = (targetMs - 3L * 24L * 60L * 60L * 1000L).takeIf { it > System.currentTimeMillis() + 60_000L }
            ?: targetMs
        val note = "Sözleşme kritik tarih (${CalendarEventHelper.formatShortTurkishDate(parsedIso)}): ${analysis.contractType}"
        val docId = state.documentId
        val linkedDoc = docId?.let { id -> allDocumentsRaw.value.firstOrNull { it.document.id == id } }
        if (linkedDoc != null) {
            setDocumentReminder(linkedDoc, remindMs, note)
            _toastMessage.tryEmit("Sözleşme hatırlatıcısı kuruldu (${CalendarEventHelper.formatShortTurkishDate(parsedIso)})")
        } else {
            val ok = CalendarEventHelper.openAndroidCalendarInsert(
                getApplication(),
                AiExtractedDeadline(
                    title = "Sözleşme Tarihi: ${state.documentTitle.ifBlank { analysis.contractType }}",
                    dateIso = parsedIso,
                    timeText = "09:00",
                    eventType = DeadlineEventType.NOTICE,
                    notes = note,
                    suggestedReminderDaysBefore = 3
                )
            )
            if (!ok) _toastMessage.tryEmit("Takvim uygulaması açılamadı.")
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
            if (r.durationHint.isNotBlank()) {
                appendLine("Süre: ${r.durationHint}")
            }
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
            if (r.speakerTranscript.isNotEmpty()) {
                appendLine()
                appendLine("KONUŞMACI AYRIMI")
                r.speakerTranscript.forEach { seg ->
                    val timePrefix = if (seg.timestamp.isNotBlank()) "[${seg.timestamp}] " else ""
                    appendLine("$timePrefix${seg.speaker}: ${seg.statement}")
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
            val (readable, ratio) = withContext(Dispatchers.IO) {
                val r = VaultSecurityManager.resolveReadablePath(context, target.processedPath)
                r to SmartRedactionHelper.getImageAspectRatio(r)
            }
            _smartRedactionState.value = SmartRedactionUiState(
                documentId = doc.document.id,
                documentTitle = doc.document.title,
                sourceImagePath = readable,
                sourceAspectRatio = ratio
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
            val ratio = withContext(Dispatchers.IO) {
                SmartRedactionHelper.getImageAspectRatio(path)
            }
            _smartRedactionState.value = SmartRedactionUiState(
                documentTitle = "Seçilen Görsel",
                sourceImagePath = path,
                sourceAspectRatio = ratio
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
                    val existingManual = _smartRedactionState.value.items.filter { it.isManual }
                    val mergedItems = outcome.items + existingManual
                    val previewFile = withContext(Dispatchers.IO) {
                        SmartRedactionHelper.renderRedactedPreviewFile(
                            context = context,
                            sourceImagePath = srcPath,
                            items = mergedItems,
                            style = _smartRedactionState.value.style
                        )
                    }
                    _smartRedactionState.update {
                        it.copy(
                            isScanning = false,
                            hasScannedOnce = true,
                            items = mergedItems,
                            redactedPreviewPath = previewFile?.absolutePath,
                            errorMessage = null
                        )
                    }
                    if (outcome.items.isEmpty()) {
                        _toastMessage.tryEmit("Yeni hassas bilgi tespit edilmedi. İsterseniz elle kutu çizebilirsiniz.")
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

    fun setSmartRedactionDrawMode(enabled: Boolean) {
        _smartRedactionState.update { it.copy(isManualDrawMode = enabled) }
    }

    fun addManualRedactionBox(left: Float, top: Float, right: Float, bottom: Float) {
        val l = left.coerceIn(0f, 0.98f)
        val t = top.coerceIn(0f, 0.98f)
        val r = right.coerceIn(l + 0.02f, 1f)
        val b = bottom.coerceIn(t + 0.015f, 1f)
        _smartRedactionState.update { state ->
            val manualCount = state.items.count { it.isManual } + 1
            val newItem = DetectedPiiItem(
                id = "manual_${System.currentTimeMillis()}_$manualCount",
                category = PiiCategory.OTHER,
                maskedPreview = "Manuel Alan #$manualCount",
                left = l,
                top = t,
                right = r,
                bottom = b,
                isSelected = true,
                isManual = true
            )
            val newUndo = (state.undoStack + listOf(state.items)).takeLast(20)
            state.copy(
                items = state.items + newItem,
                undoStack = newUndo,
                redoStack = emptyList()
            )
        }
        refreshSmartRedactionPreview()
    }

    fun undoSmartRedaction() {
        var changed = false
        _smartRedactionState.update { state ->
            val previous = state.undoStack.lastOrNull() ?: return@update state
            changed = true
            state.copy(
                items = previous,
                undoStack = state.undoStack.dropLast(1),
                redoStack = (state.redoStack + listOf(state.items)).takeLast(20)
            )
        }
        if (changed) refreshSmartRedactionPreview()
    }

    fun redoSmartRedaction() {
        var changed = false
        _smartRedactionState.update { state ->
            val next = state.redoStack.lastOrNull() ?: return@update state
            changed = true
            state.copy(
                items = next,
                redoStack = state.redoStack.dropLast(1),
                undoStack = (state.undoStack + listOf(state.items)).takeLast(20)
            )
        }
        if (changed) refreshSmartRedactionPreview()
    }

    fun deleteSmartRedactionItem(itemId: String) {
        _smartRedactionState.update { state ->
            if (state.items.none { it.id == itemId }) return@update state
            val newUndo = (state.undoStack + listOf(state.items)).takeLast(20)
            state.copy(
                items = state.items.filterNot { it.id == itemId },
                undoStack = newUndo,
                redoStack = emptyList()
            )
        }
        refreshSmartRedactionPreview()
    }

    fun clearManualRedactionBoxes() {
        var changed = false
        _smartRedactionState.update { state ->
            if (state.items.none { it.isManual }) return@update state
            changed = true
            val newUndo = (state.undoStack + listOf(state.items)).takeLast(20)
            state.copy(
                items = state.items.filterNot { it.isManual },
                undoStack = newUndo,
                redoStack = emptyList()
            )
        }
        if (changed) {
            refreshSmartRedactionPreview()
            _toastMessage.tryEmit("Manuel sansür kutuları temizlendi")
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
            val newUndo = (state.undoStack + listOf(state.items)).takeLast(20)
            state.copy(
                items = state.items.map { it.copy(isSelected = !allSelected) },
                undoStack = newUndo,
                redoStack = emptyList()
            )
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
                PdfSecurityHelper.sharePdfFile(context, pdf, "Kalıcı Sansürlü PDF Paylaş")
            } else {
                _toastMessage.tryEmit("PDF oluşturulamadı.")
            }
        }
    }

    fun saveSmartRedactedPdfToUri(targetUri: Uri) {
        val s = _smartRedactionState.value
        val srcPath = s.sourceImagePath ?: return
        if (s.items.none { it.isSelected }) {
            _toastMessage.tryEmit("En az bir sansür alanı seçin.")
            return
        }
        viewModelScope.launch {
            val context = getApplication<Application>()
            _smartRedactionState.update { it.copy(isExporting = true) }
            val ok = withContext(Dispatchers.IO) {
                SmartRedactionHelper.exportRedactedPdfToUri(
                    context = context,
                    targetUri = targetUri,
                    sourceImagePath = srcPath,
                    items = s.items,
                    style = s.style
                )
            }
            _smartRedactionState.update { it.copy(isExporting = false) }
            _toastMessage.tryEmit(
                if (ok) "Geri döndürülemez sansürlü PDF kaydedildi"
                else "Sansürlü PDF kaydedilemedi."
            )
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

    fun openMultiDocBriefingWithDocs(docIds: Set<Long>) {
        val limited = docIds.take(6).toSet()
        _multiDocBriefingState.value = MultiDocBriefingUiState(selectedDocIds = limited)
        if (docIds.size > 6) {
            _toastMessage.tryEmit("Brifing için ilk 6 belge seçildi.")
        }
        if (limited.size >= 2) {
            generateMultiDocBriefingNow()
        }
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

    fun openPortfolioPdfWithDocs(docIds: List<Long>) {
        val cleanIds = docIds.distinct()
        _portfolioPdfState.update { state ->
            state.copy(
                orderedDocIds = cleanIds,
                config = state.config.copy(
                    title = if (cleanIds.size > 1) "Proje Dosyası (${cleanIds.size} Belge)" else state.config.title
                )
            )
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
                        it.copy(
                            isLoading = false,
                            result = outcome.result,
                            errorMessage = null,
                            validationResult = null,
                            validationError = null
                        )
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

    fun validateExtractedFormFields() {
        val s = _formExtractState.value
        val res = s.result ?: return
        if (s.isValidating) return
        viewModelScope.launch {
            _formExtractState.update { it.copy(isValidating = true, validationError = null) }
            when (
                val outcome = aiAnalyzer.validateFormFields(
                    extractedResult = res,
                    templateType = s.templateType,
                    extraText = s.extraText
                )
            ) {
                is AiFormValidationOutcome.Success -> {
                    _formExtractState.update {
                        it.copy(isValidating = false, validationResult = outcome.result, validationError = null)
                    }
                }
                is AiFormValidationOutcome.Error -> {
                    _formExtractState.update {
                        it.copy(isValidating = false, validationError = outcome.message)
                    }
                }
            }
        }
    }

    fun shareBatchSecureArchivePdf(docs: List<DocumentWithPages>, config: BatchSecureArchivePdfConfig) {
        if (docs.isEmpty()) {
            _toastMessage.tryEmit("En az bir belge seçin.")
            return
        }
        val context = getApplication<Application>()
        viewModelScope.launch {
            _toastMessage.tryEmit("Güvenli arşiv PDF hazırlanıyor…")
            val file = withContext(Dispatchers.IO) {
                BatchSecureArchivePdfExporter.exportToFile(context, docs, config)
            }
            if (file != null) {
                PdfExporter.shareFile(context, file, "application/pdf", config.archiveTitle.ifBlank { "Güvenli Belge Arşivi" })
            } else {
                _toastMessage.tryEmit("Güvenli arşiv PDF oluşturulamadı.")
            }
        }
    }

    fun saveBatchSecureArchivePdfToUri(
        targetUri: Uri,
        docs: List<DocumentWithPages>,
        config: BatchSecureArchivePdfConfig
    ) {
        if (docs.isEmpty()) return
        val context = getApplication<Application>()
        viewModelScope.launch {
            _toastMessage.tryEmit("Güvenli arşiv PDF kaydediliyor…")
            val ok = withContext(Dispatchers.IO) {
                BatchSecureArchivePdfExporter.exportToUri(context, targetUri, docs, config)
            }
            _toastMessage.tryEmit(
                if (ok) "Filigranlı ve güvenli arşiv PDF kaydedildi"
                else "PDF kaydedilirken hata oluştu"
            )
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
                        it.copy(
                            isLoading = false,
                            result = outcome.result,
                            favoriteSectionIndices = emptySet(),
                            studyResult = null,
                            studyError = null,
                            errorMessage = null
                        )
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

    fun toggleBilingualFavoriteSection(sectionIndex: Int) {
        _bilingualTranslateState.update { state ->
            val updated = if (sectionIndex in state.favoriteSectionIndices) {
                state.favoriteSectionIndices - sectionIndex
            } else {
                state.favoriteSectionIndices + sectionIndex
            }
            state.copy(favoriteSectionIndices = updated)
        }
    }

    fun generateBilingualStudyGlossary() {
        val s = _bilingualTranslateState.value
        val res = s.result ?: return
        if (s.isGeneratingStudy || res.sections.isEmpty()) return
        viewModelScope.launch {
            _bilingualTranslateState.update { it.copy(isGeneratingStudy = true, studyError = null) }
            when (
                val outcome = aiAnalyzer.generateBilingualGlossaryAndNotes(
                    sourceLang = res.detectedSourceLanguage,
                    targetLang = res.targetLanguageLabel,
                    sections = res.sections
                )
            ) {
                is AiBilingualStudyOutcome.Success -> {
                    _bilingualTranslateState.update {
                        it.copy(
                            isGeneratingStudy = false,
                            studyResult = outcome.result,
                            studyError = null
                        )
                    }
                    _toastMessage.tryEmit("Terim sözlüğü ve açıklamalar hazır")
                }
                is AiBilingualStudyOutcome.Error -> {
                    _bilingualTranslateState.update {
                        it.copy(isGeneratingStudy = false, studyError = outcome.message)
                    }
                }
            }
        }
    }

    fun shareBilingualPdf() {
        val s = _bilingualTranslateState.value
        val res = s.result ?: return
        val context = getApplication<Application>()
        viewModelScope.launch {
            val file = withContext(Dispatchers.IO) {
                BilingualPdfExporter.exportToFile(
                    context = context,
                    result = res,
                    favoriteIndices = s.favoriteSectionIndices,
                    glossary = s.studyResult?.glossary.orEmpty()
                )
            }
            if (file != null) {
                PdfSecurityHelper.sharePdfFile(context, file, "İki Sütunlu Çeviri PDF Paylaş")
            } else {
                _toastMessage.tryEmit("Karşılaştırmalı PDF oluşturulamadı.")
            }
        }
    }

    fun saveBilingualPdfToUri(targetUri: Uri) {
        val s = _bilingualTranslateState.value
        val res = s.result ?: return
        val context = getApplication<Application>()
        viewModelScope.launch {
            val ok = withContext(Dispatchers.IO) {
                BilingualPdfExporter.exportToUri(
                    context = context,
                    targetUri = targetUri,
                    result = res,
                    favoriteIndices = s.favoriteSectionIndices,
                    glossary = s.studyResult?.glossary.orEmpty()
                )
            }
            _toastMessage.tryEmit(
                if (ok) "İki sütunlu karşılaştırmalı PDF kaydedildi"
                else "PDF kaydedilemedi."
            )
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
                    val star = if (sec.sectionIndex in _bilingualTranslateState.value.favoriteSectionIndices) " ★" else ""
                    appendLine("[Bölüm ${sec.sectionIndex}$star]")
                    appendLine("Orijinal: ${sec.sourceParagraph}")
                    appendLine("Çeviri:   ${sec.translatedParagraph}")
                    if (sec.note.isNotBlank()) appendLine("Not:      ${sec.note}")
                    appendLine()
                }
            }
            val glossary = _bilingualTranslateState.value.studyResult?.glossary.orEmpty()
            if (glossary.isNotEmpty()) {
                appendLine("=== TERİM SÖZLÜĞÜ ===")
                glossary.forEach { t ->
                    appendLine("• ${t.sourceTerm} → ${t.translatedTerm}: ${t.explanation}")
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

    // --- Hidden Fee & Anomaly Scanner ---
    fun clearAnomalyAuditState() {
        _anomalyAuditState.value = AnomalyAuditUiState()
    }

    fun openAnomalyAuditForDocument(doc: DocumentWithPages, page: PageEntity? = null) {
        val target = page ?: doc.sortedPages.firstOrNull()
        val context = getApplication<Application>()
        viewModelScope.launch {
            val readable = target?.let {
                withContext(Dispatchers.IO) {
                    VaultSecurityManager.resolveReadablePath(context, it.processedPath)
                }
            }
            _anomalyAuditState.value = AnomalyAuditUiState(
                documentId = doc.document.id,
                documentTitle = doc.document.title,
                sourcePreviewPath = readable,
                extraText = doc.document.extractedText
            )
            runAnomalyScanNow()
        }
    }

    fun openAnomalyAuditForUri(uri: Uri) {
        viewModelScope.launch {
            val path = saveUriToCompareTemp(uri, "anomaly_src")
            if (path == null) {
                _toastMessage.tryEmit("Görsel açılamadı.")
                return@launch
            }
            _anomalyAuditState.update {
                it.copy(
                    documentId = null,
                    documentTitle = it.documentTitle.ifBlank { "Seçilen Belge" },
                    sourcePreviewPath = path,
                    result = null,
                    errorMessage = null
                )
            }
        }
    }

    fun updateAnomalyExtraText(text: String) {
        _anomalyAuditState.update { it.copy(extraText = text) }
    }

    fun runAnomalyScanNow() {
        val s = _anomalyAuditState.value
        if (s.sourcePreviewPath == null && s.extraText.isBlank()) {
            _anomalyAuditState.update { it.copy(errorMessage = "Tarama için fatura/sözleşme görseli seçin veya metin girin.") }
            return
        }
        viewModelScope.launch {
            _anomalyAuditState.update { it.copy(isLoading = true, errorMessage = null) }
            val bmp = withContext(Dispatchers.IO) {
                s.sourcePreviewPath?.let { DocumentImageProcessor.loadBitmapFromFile(it, 1536) }
            }
            val outcome = try {
                aiAnalyzer.scanForAnomaliesAndHiddenFees(
                    sourceBitmap = bmp,
                    extraText = s.extraText,
                    documentTitle = s.documentTitle
                )
            } finally {
                bmp?.recycle()
            }
            when (outcome) {
                is AiAnomalyScanOutcome.Success -> {
                    _anomalyAuditState.update {
                        it.copy(
                            isLoading = false,
                            result = outcome.result,
                            errorMessage = null,
                            reviewedFindingIds = emptySet(),
                            disputeLetterText = "",
                            disputeError = null
                        )
                    }
                }
                is AiAnomalyScanOutcome.Error -> {
                    _anomalyAuditState.update {
                        it.copy(isLoading = false, errorMessage = outcome.message)
                    }
                }
            }
        }
    }

    fun toggleAnomalyFindingReviewed(findingId: String) {
        _anomalyAuditState.update { s ->
            val updated = if (findingId in s.reviewedFindingIds) {
                s.reviewedFindingIds - findingId
            } else {
                s.reviewedFindingIds + findingId
            }
            s.copy(reviewedFindingIds = updated)
        }
    }

    fun updateAnomalyDisputeLetter(text: String) {
        _anomalyAuditState.update { it.copy(disputeLetterText = text) }
    }

    fun generateAnomalyDisputeLetterNow() {
        val s = _anomalyAuditState.value
        val res = s.result ?: return
        if (s.isGeneratingDispute || res.findings.isEmpty()) return
        viewModelScope.launch {
            _anomalyAuditState.update { it.copy(isGeneratingDispute = true, disputeError = null) }
            when (
                val outcome = aiAnalyzer.generateAnomalyDisputeLetter(
                    documentTitle = s.documentTitle,
                    result = res,
                    selectedFindings = res.findings
                )
            ) {
                is AiTextOutcome.Success -> {
                    _anomalyAuditState.update {
                        it.copy(
                            isGeneratingDispute = false,
                            disputeLetterText = outcome.text,
                            disputeError = null
                        )
                    }
                    _toastMessage.tryEmit("İtiraz dilekçesi taslağı oluşturuldu")
                }
                is AiTextOutcome.Error -> {
                    _anomalyAuditState.update {
                        it.copy(isGeneratingDispute = false, disputeError = outcome.message)
                    }
                }
            }
        }
    }

    fun shareAnomalyAuditPdf() {
        val s = _anomalyAuditState.value
        val res = s.result ?: return
        val context = getApplication<Application>()
        viewModelScope.launch {
            val file = withContext(Dispatchers.IO) {
                AnomalyAuditPdfExporter.exportToFile(
                    context = context,
                    documentTitle = s.documentTitle,
                    result = res,
                    reviewedFindingIds = s.reviewedFindingIds,
                    disputeLetterText = s.disputeLetterText
                )
            }
            if (file != null) {
                PdfExporter.shareFile(context, file, "application/pdf", "Kanıtlı Denetim Raporu PDF")
            } else {
                _toastMessage.tryEmit("Kanıtlı PDF raporu oluşturulamadı.")
            }
        }
    }

    fun saveAnomalyAuditPdfToUri(targetUri: Uri) {
        val s = _anomalyAuditState.value
        val res = s.result ?: return
        val context = getApplication<Application>()
        viewModelScope.launch {
            val ok = withContext(Dispatchers.IO) {
                AnomalyAuditPdfExporter.exportToUri(
                    context = context,
                    targetUri = targetUri,
                    documentTitle = s.documentTitle,
                    result = res,
                    reviewedFindingIds = s.reviewedFindingIds,
                    disputeLetterText = s.disputeLetterText
                )
            }
            _toastMessage.tryEmit(
                if (ok) "Kanıtlı denetim raporu PDF olarak kaydedildi"
                else "PDF kaydedilirken hata oluştu"
            )
        }
    }

    fun buildAnomalyReportText(): String {
        val s = _anomalyAuditState.value
        val res = s.result ?: return ""
        val reviewedCount = res.findings.count { it.id in s.reviewedFindingIds }
        return buildString {
            appendLine("=== GİZLİ ÜCRET & ANOMALİ DENETİM RAPORU ===")
            appendLine("Belge: ${res.documentTitle.ifBlank { s.documentTitle }}")
            appendLine("Tür: ${res.documentKind}")
            appendLine("Güven Skoru: ${res.trustScore} / 100")
            appendLine("Kontrol Durumu: $reviewedCount / ${res.findings.size} bulgu kontrol edildi")
            if (res.totalSuspiciousAmount.isNotBlank()) {
                appendLine("Şüpheli / Ek Tutar Etkisi: ${res.totalSuspiciousAmount}")
            }
            if (res.verdictSummary.isNotBlank()) {
                appendLine()
                appendLine("Genel Değerlendirme: ${res.verdictSummary}")
            }
            if (res.findings.isNotEmpty()) {
                appendLine()
                appendLine("--- TESPİT EDİLEN BULGULAR (${res.findings.size}) ---")
                res.findings.forEachIndexed { idx, f ->
                    val statusTag = if (f.id in s.reviewedFindingIds) "[Kontrol Edildi]" else "[Bekliyor]"
                    appendLine("${idx + 1}. $statusTag [${f.severity.label}] ${f.title} (${f.category.label})")
                    if (f.amountOrImpact.isNotBlank()) appendLine("   Etki: ${f.amountOrImpact}")
                    if (f.explanation.isNotBlank()) appendLine("   Açıklama: ${f.explanation}")
                    if (f.evidenceQuote.isNotBlank()) appendLine("   Kanıt: \"${f.evidenceQuote}\"")
                    if (f.actionAdvice.isNotBlank()) appendLine("   Öneri: ${f.actionAdvice}")
                }
            }
            if (res.verifiedCleanPoints.isNotEmpty()) {
                appendLine()
                appendLine("--- DOĞRULANMIŞ TEMİZ KALEMLER ---")
                res.verifiedCleanPoints.forEach { appendLine("• $it") }
            }
            if (s.disputeLetterText.isNotBlank()) {
                appendLine()
                appendLine("--- İTİRAZ VE DÜZELTME TALEBİ METNİ ---")
                appendLine(s.disputeLetterText.trim())
            }
        }.trim()
    }

    fun shareAnomalyReportTxt() {
        val text = buildAnomalyReportText()
        if (text.isBlank()) return
        val context = getApplication<Application>()
        viewModelScope.launch {
            val file = withContext(Dispatchers.IO) {
                val out = File(DocumentImageProcessor.getExportDir(context), "Anomali_Denetimi_${System.currentTimeMillis()}.txt")
                out.writeText(text, Charsets.UTF_8)
                out
            }
            PdfExporter.shareFile(context, file, "text/plain", "Gizli Ücret & Anomali Raporu")
        }
    }

    fun saveAnomalyFindingsToChecklist() {
        val s = _anomalyAuditState.value
        val docId = s.documentId ?: return
        val findings = s.result?.findings.orEmpty()
        if (findings.isEmpty()) return
        val lines = findings.take(6).map { f ->
            val impact = if (f.amountOrImpact.isNotBlank()) " (${f.amountOrImpact})" else ""
            "[${f.severity.label}] ${f.title}$impact: ${f.actionAdvice.ifBlank { f.explanation }}"
                .take(160)
        }
        val addedCount = checklistStore.addItemsBatch(docId, lines)
        _toastMessage.tryEmit(
            if (addedCount > 0) "$addedCount anomali bulgusu belge görev listesine eklendi"
            else "Bu bulgular zaten görev listesinde mevcut"
        )
    }

    // --- Multi-page A4 N-up Layout ---
    fun clearPdfNupState() {
        _pdfNupState.value = PdfNupLayoutUiState()
    }

    fun loadPdfForNupUri(uri: Uri) {
        val context = getApplication<Application>()
        viewModelScope.launch {
            _pdfNupState.update { it.copy(isLoading = true, errorMessage = null, lastExportedFile = null) }
            val result = withContext(Dispatchers.IO) {
                PdfNupLayoutHelper.inspectPdfUri(context, uri)
            }
            when (result) {
                is PdfNupLoadResult.Success -> {
                    _pdfNupState.update {
                        it.copy(
                            documentId = null,
                            sourcePdfPath = result.tempSourcePath,
                            sourceName = result.displayName,
                            pageCount = result.pageCount,
                            sourceSizeBytes = result.sizeBytes,
                            sourceMostlyLandscape = result.sourceMostlyLandscape,
                            isLoading = false,
                            errorMessage = null
                        )
                    }
                }
                is PdfNupLoadResult.Error -> {
                    _pdfNupState.update {
                        it.copy(isLoading = false, errorMessage = result.message)
                    }
                }
            }
        }
    }

    fun openPdfNupForDocument(doc: DocumentWithPages) {
        val paths = doc.sortedPages.map { it.processedPath }
        if (paths.isEmpty()) {
            _toastMessage.tryEmit("Belgede sayfa bulunmuyor.")
            return
        }
        val context = getApplication<Application>()
        viewModelScope.launch {
            _pdfNupState.value = PdfNupLayoutUiState(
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
                        pageSize = PdfPageSize.A4,
                        compression = PdfCompressionPreset.HIGH,
                        customQualityPercent = 92
                    )
                )
                PdfNupLayoutHelper.inspectPdfFile(context, rawPdf, "${doc.document.title}.pdf").also {
                    rawPdf.delete()
                }
            }
            when (loadResult) {
                is PdfNupLoadResult.Success -> {
                    _pdfNupState.update {
                        it.copy(
                            sourcePdfPath = loadResult.tempSourcePath,
                            sourceName = loadResult.displayName,
                            pageCount = loadResult.pageCount,
                            sourceSizeBytes = loadResult.sizeBytes,
                            sourceMostlyLandscape = loadResult.sourceMostlyLandscape,
                            isLoading = false,
                            errorMessage = null
                        )
                    }
                }
                is PdfNupLoadResult.Error -> {
                    _pdfNupState.update {
                        it.copy(isLoading = false, errorMessage = loadResult.message)
                    }
                }
            }
        }
    }

    fun updatePdfNupConfig(config: PdfNupConfig) {
        _pdfNupState.update { it.copy(config = config) }
    }

    fun exportNupPdfAndShare() {
        val s = _pdfNupState.value
        val src = s.sourcePdfPath ?: return
        val context = getApplication<Application>()
        viewModelScope.launch {
            _pdfNupState.update { it.copy(isExporting = true, errorMessage = null) }
            val result = withContext(Dispatchers.IO) {
                PdfNupLayoutHelper.generateNupPdf(
                    context = context,
                    sourcePdfPath = src,
                    baseName = s.sourceName,
                    config = s.config,
                    sourceMostlyLandscape = s.sourceMostlyLandscape
                )
            }
            when (result) {
                is PdfNupOutputResult.Success -> {
                    _pdfNupState.update {
                        it.copy(
                            isExporting = false,
                            lastExportedFile = result.outputFile,
                            lastExportedSizeBytes = result.sizeBytes
                        )
                    }
                    PdfSecurityHelper.sharePdfFile(context, result.outputFile, s.sourceName.ifBlank { "Çoklu Sayfa A4 PDF" })
                }
                is PdfNupOutputResult.Error -> {
                    _pdfNupState.update {
                        it.copy(isExporting = false, errorMessage = result.message)
                    }
                }
            }
        }
    }

    fun saveNupPdfToUri(targetUri: Uri) {
        val s = _pdfNupState.value
        val src = s.sourcePdfPath ?: return
        val context = getApplication<Application>()
        viewModelScope.launch {
            _pdfNupState.update { it.copy(isExporting = true, errorMessage = null) }
            val result = withContext(Dispatchers.IO) {
                PdfNupLayoutHelper.generateNupPdf(
                    context = context,
                    sourcePdfPath = src,
                    baseName = s.sourceName,
                    config = s.config,
                    sourceMostlyLandscape = s.sourceMostlyLandscape
                )
            }
            when (result) {
                is PdfNupOutputResult.Success -> {
                    val copied = withContext(Dispatchers.IO) {
                        PdfSecurityHelper.copyPdfToUri(context, result.outputFile, targetUri)
                    }
                    _pdfNupState.update {
                        it.copy(
                            isExporting = false,
                            lastExportedFile = result.outputFile,
                            lastExportedSizeBytes = result.sizeBytes
                        )
                    }
                    _toastMessage.tryEmit(if (copied) "Çoklu sayfa A4 PDF kaydedildi" else "PDF kaydedilemedi.")
                }
                is PdfNupOutputResult.Error -> {
                    _pdfNupState.update {
                        it.copy(isExporting = false, errorMessage = result.message)
                    }
                }
            }
        }
    }

    // --- PDF Metadata Sanitizer & 1-Step Privacy Packager ---
    fun clearPdfPrivacyState() {
        _pdfPrivacyState.value = PdfPrivacyPackagerUiState()
    }

    fun loadPdfForPrivacyUri(uri: Uri) {
        val context = getApplication<Application>()
        viewModelScope.launch {
            _pdfPrivacyState.update {
                it.copy(
                    isLoading = true,
                    errorMessage = null,
                    lastPackagedFile = null,
                    lastSummaryText = ""
                )
            }
            val result = withContext(Dispatchers.IO) {
                PdfPrivacyPackagerHelper.inspectPdfUri(context, uri)
            }
            when (result) {
                is PdfPrivacyInspectResult.Success -> {
                    _pdfPrivacyState.update {
                        it.copy(
                            documentId = null,
                            sourcePdfPath = result.tempSourcePath,
                            sourceName = result.displayName,
                            pageCount = result.pageCount,
                            sourceSizeBytes = result.sizeBytes,
                            metadataFields = result.metadataFields,
                            hasXmpMetadata = result.hasXmpMetadata,
                            annotationCount = result.annotationCount,
                            hasFormFields = result.hasFormFields,
                            isEncrypted = result.isEncrypted,
                            isLoading = false,
                            errorMessage = null
                        )
                    }
                }
                is PdfPrivacyInspectResult.Error -> {
                    _pdfPrivacyState.update {
                        it.copy(isLoading = false, errorMessage = result.message)
                    }
                }
            }
        }
    }

    fun openPdfPrivacyForDocument(doc: DocumentWithPages) {
        val paths = doc.sortedPages.map { it.processedPath }
        if (paths.isEmpty()) {
            _toastMessage.tryEmit("Belgede sayfa bulunmuyor.")
            return
        }
        val context = getApplication<Application>()
        viewModelScope.launch {
            _pdfPrivacyState.value = PdfPrivacyPackagerUiState(
                documentId = doc.document.id,
                sourceName = "${doc.document.title}.pdf",
                isLoading = true
            )
            val result = withContext(Dispatchers.IO) {
                val readable = paths.map { VaultSecurityManager.resolveReadablePath(context, it) }
                val rawPdf = PdfExporter.generatePdf(
                    context = context,
                    title = doc.document.title,
                    imagePaths = readable,
                    options = PdfExportOptions(
                        pageSize = PdfPageSize.A4,
                        compression = PdfCompressionPreset.HIGH,
                        customQualityPercent = 92
                    )
                )
                PdfPrivacyPackagerHelper.inspectPdfFile(context, rawPdf, "${doc.document.title}.pdf").also {
                    rawPdf.delete()
                }
            }
            when (result) {
                is PdfPrivacyInspectResult.Success -> {
                    _pdfPrivacyState.update {
                        it.copy(
                            sourcePdfPath = result.tempSourcePath,
                            sourceName = result.displayName,
                            pageCount = result.pageCount,
                            sourceSizeBytes = result.sizeBytes,
                            metadataFields = result.metadataFields,
                            hasXmpMetadata = result.hasXmpMetadata,
                            annotationCount = result.annotationCount,
                            hasFormFields = result.hasFormFields,
                            isEncrypted = result.isEncrypted,
                            isLoading = false,
                            errorMessage = null
                        )
                    }
                }
                is PdfPrivacyInspectResult.Error -> {
                    _pdfPrivacyState.update {
                        it.copy(isLoading = false, errorMessage = result.message)
                    }
                }
            }
        }
    }

    fun updatePdfPrivacyConfig(config: PdfPrivacyPackageConfig) {
        _pdfPrivacyState.update { it.copy(config = config) }
    }

    private fun buildPrivacySummaryText(res: PdfPrivacyPackageResult.Success): String {
        val parts = buildList {
            if (res.strippedMetadataCount > 0) add("${res.strippedMetadataCount} kimlik alanı temizlendi")
            if (res.removedXmp) add("XMP izi silindi")
            if (res.removedAnnotationCount > 0) add("${res.removedAnnotationCount} ek not kaldırıldı")
            if (res.flattenedPages) add("${res.pageCount} sayfa düzleştirildi")
            if (res.passwordProtected) add("AES-128 şifre eklendi")
        }
        return if (parts.isEmpty()) {
            "Tüm standart ve gizli meta izleri temizlenerek paketlendi."
        } else {
            parts.joinToString(" • ")
        }
    }

    fun packageCleanPdfAndShare() {
        val s = _pdfPrivacyState.value
        val src = s.sourcePdfPath ?: return
        val context = getApplication<Application>()
        viewModelScope.launch {
            _pdfPrivacyState.update { it.copy(isPackaging = true, errorMessage = null) }
            val result = withContext(Dispatchers.IO) {
                PdfPrivacyPackagerHelper.sanitizeAndPackagePdf(
                    context = context,
                    sourcePdfPath = src,
                    baseName = s.sourceName,
                    config = s.config
                )
            }
            when (result) {
                is PdfPrivacyPackageResult.Success -> {
                    val summary = buildPrivacySummaryText(result)
                    _pdfPrivacyState.update {
                        it.copy(
                            isPackaging = false,
                            lastPackagedFile = result.outputFile,
                            lastPackagedSizeBytes = result.sizeBytes,
                            lastSummaryText = summary
                        )
                    }
                    PdfSecurityHelper.sharePdfFile(context, result.outputFile, s.sourceName.ifBlank { "Güvenli Temiz PDF" })
                }
                is PdfPrivacyPackageResult.Error -> {
                    _pdfPrivacyState.update {
                        it.copy(isPackaging = false, errorMessage = result.message)
                    }
                }
            }
        }
    }

    fun saveCleanPdfToUri(targetUri: Uri) {
        val s = _pdfPrivacyState.value
        val src = s.sourcePdfPath ?: return
        val context = getApplication<Application>()
        viewModelScope.launch {
            _pdfPrivacyState.update { it.copy(isPackaging = true, errorMessage = null) }
            val result = withContext(Dispatchers.IO) {
                PdfPrivacyPackagerHelper.sanitizeAndPackagePdf(
                    context = context,
                    sourcePdfPath = src,
                    baseName = s.sourceName,
                    config = s.config
                )
            }
            when (result) {
                is PdfPrivacyPackageResult.Success -> {
                    val copied = withContext(Dispatchers.IO) {
                        PdfSecurityHelper.copyPdfToUri(context, result.outputFile, targetUri)
                    }
                    val summary = buildPrivacySummaryText(result)
                    _pdfPrivacyState.update {
                        it.copy(
                            isPackaging = false,
                            lastPackagedFile = result.outputFile,
                            lastPackagedSizeBytes = result.sizeBytes,
                            lastSummaryText = summary
                        )
                    }
                    _toastMessage.tryEmit(if (copied) "Temiz güvenli PDF kaydedildi" else "PDF kaydedilemedi.")
                }
                is PdfPrivacyPackageResult.Error -> {
                    _pdfPrivacyState.update {
                        it.copy(isPackaging = false, errorMessage = result.message)
                    }
                }
            }
        }
    }

    // --- AI VAT, Expense Type & Monthly Budget Analysis ---
    fun updateMonthlyBudgetInput(raw: String) {
        val filtered = raw.filter { it.isDigit() || it == '.' || it == ',' }.take(12)
        _receiptBudgetAiState.update { it.copy(monthlyBudgetInput = filtered, errorMessage = null) }
        val parsed = com.example.scanner.parseFlexibleAmount(filtered)
        viewModelScope.launch {
            settingsPrefs.setMonthlyReceiptBudgetLimit(if (parsed > 0.0) parsed else 0.0)
        }
    }

    fun clearReceiptBudgetAi() {
        _receiptBudgetAiState.update { it.copy(result = null, errorMessage = null, isLoading = false) }
    }

    fun runReceiptBudgetAiAnalysis(docs: List<DocumentWithPages>, currency: String) {
        if (docs.isEmpty()) {
            _receiptBudgetAiState.update {
                it.copy(errorMessage = "Analiz için bu para biriminde fiş veya fatura bulunmuyor.")
            }
            return
        }
        val budgetLimit = parseFlexibleAmount(_receiptBudgetAiState.value.monthlyBudgetInput).takeIf { it > 0.0 }
        if (budgetLimit != null) {
            viewModelScope.launch { settingsPrefs.setMonthlyReceiptBudgetLimit(budgetLimit) }
        }
        viewModelScope.launch {
            _receiptBudgetAiState.update {
                it.copy(isLoading = true, errorMessage = null, analyzedCurrency = currency)
            }
            val (receiptLines, currentMonthSpend, dayOfMonth, daysInMonth) = withContext(Dispatchers.Default) {
                val cal = java.util.Calendar.getInstance()
                val curYear = cal.get(java.util.Calendar.YEAR)
                val curMonth = cal.get(java.util.Calendar.MONTH)
                val curDay = cal.get(java.util.Calendar.DAY_OF_MONTH)
                val maxDay = cal.getActualMaximum(java.util.Calendar.DAY_OF_MONTH)
                val monthKey = String.format(Locale.US, "%04d-%02d", curYear, curMonth + 1)

                var monthSpend = 0.0
                val lines = docs.take(60).map { dwp ->
                    val d = dwp.document
                    val dateRaw = d.receiptDate.ifBlank {
                        SimpleDateFormat("dd.MM.yyyy", Locale.US).format(Date(d.updatedAt))
                    }
                    val amount = parseFlexibleAmount(d.receiptTotal)
                    val vat = parseFlexibleAmount(d.receiptVat)
                    val isThisMonth = run {
                        val parts = dateRaw.split(".", "/", "-")
                        val parsedMonth = if (parts.size == 3 && parts[2].length == 4) {
                            "${parts[2]}-${parts[1].padStart(2, '0')}"
                        } else {
                            SimpleDateFormat("yyyy-MM", Locale.US).format(Date(d.updatedAt))
                        }
                        parsedMonth == monthKey
                    }
                    if (isThisMonth) monthSpend += amount
                    val merchant = d.receiptMerchant.ifBlank { d.title }
                    val ocrSnippet = d.extractedText.replace(Regex("\\s+"), " ").trim().take(120)
                    buildString {
                        append("Satıcı/Başlık: $merchant")
                        append(" | Tarih: $dateRaw")
                        append(" | Toplam: ${if (d.receiptTotal.isNotBlank()) d.receiptTotal else String.format(Locale.US, "%.2f", amount)} $currency")
                        append(" | KDV: ${if (d.receiptVat.isNotBlank()) d.receiptVat else if (vat > 0.0) String.format(Locale.US, "%.2f", vat) else "Belirtilmemiş"}")
                        if (d.tags.isNotBlank()) append(" | Etiketler: ${d.tags}")
                        if (ocrSnippet.isNotBlank()) append(" | Özet/Metin: $ocrSnippet")
                    }
                }
                QuadrupleForBudget(lines, monthSpend, curDay, maxDay)
            }

            when (
                val outcome = aiAnalyzer.analyzeReceiptsAndBudget(
                    receiptLines = receiptLines,
                    currency = currency,
                    monthlyBudgetLimit = budgetLimit,
                    currentMonthSpend = currentMonthSpend,
                    dayOfMonth = dayOfMonth,
                    daysInMonth = daysInMonth
                )
            ) {
                is AiBudgetAnalysisOutcome.Success -> {
                    _receiptBudgetAiState.update {
                        it.copy(isLoading = false, result = outcome.result, errorMessage = null)
                    }
                }
                is AiBudgetAnalysisOutcome.Error -> {
                    _receiptBudgetAiState.update {
                        it.copy(isLoading = false, errorMessage = outcome.message)
                    }
                }
            }
        }
    }

    fun shareReceiptReportPdf(payload: ReceiptPdfReportPayload) {
        val context = getApplication<Application>()
        viewModelScope.launch {
            val file = withContext(Dispatchers.IO) {
                ReceiptReportPdfExporter.exportToFile(context = context, payload = payload)
            }
            if (file != null) {
                PdfExporter.shareFile(context, file, "application/pdf", "Harcama ve Bütçe Raporu PDF")
            } else {
                _toastMessage.tryEmit("Grafikli PDF raporu oluşturulamadı.")
            }
        }
    }

    fun saveReceiptReportPdfToUri(targetUri: Uri, payload: ReceiptPdfReportPayload) {
        val context = getApplication<Application>()
        viewModelScope.launch {
            val ok = withContext(Dispatchers.IO) {
                ReceiptReportPdfExporter.exportToUri(
                    context = context,
                    targetUri = targetUri,
                    payload = payload
                )
            }
            _toastMessage.tryEmit(
                if (ok) "Harcama ve bütçe raporu PDF olarak kaydedildi"
                else "PDF kaydedilirken hata oluştu"
            )
        }
    }

    // --- PDF Margin Trim & Printable Booklet Imposition ---
    fun clearPdfBookletState() {
        _pdfBookletState.value = PdfBookletTrimUiState()
    }

    fun loadPdfForBookletUri(uri: Uri) {
        val context = getApplication<Application>()
        viewModelScope.launch {
            _pdfBookletState.update {
                it.copy(isLoading = true, errorMessage = null, lastExportedFile = null, lastSummaryText = "")
            }
            val result = withContext(Dispatchers.IO) {
                PdfBookletTrimHelper.inspectPdfUri(context, uri)
            }
            when (result) {
                is PdfBookletLoadResult.Success -> {
                    _pdfBookletState.update {
                        it.copy(
                            documentId = null,
                            sourcePdfPath = result.tempSourcePath,
                            sourceName = result.displayName,
                            pageCount = result.pageCount,
                            sourceSizeBytes = result.sizeBytes,
                            isLoading = false,
                            errorMessage = null
                        )
                    }
                }
                is PdfBookletLoadResult.Error -> {
                    _pdfBookletState.update {
                        it.copy(isLoading = false, errorMessage = result.message)
                    }
                }
            }
        }
    }

    fun openPdfBookletForDocument(doc: DocumentWithPages) {
        val paths = doc.sortedPages.map { it.processedPath }
        if (paths.isEmpty()) {
            _toastMessage.tryEmit("Belgede sayfa bulunmuyor.")
            return
        }
        val context = getApplication<Application>()
        viewModelScope.launch {
            _pdfBookletState.value = PdfBookletTrimUiState(
                documentId = doc.document.id,
                sourceName = "${doc.document.title}.pdf",
                isLoading = true
            )
            val result = withContext(Dispatchers.IO) {
                val readable = paths.map { VaultSecurityManager.resolveReadablePath(context, it) }
                val rawPdf = PdfExporter.generatePdf(
                    context = context,
                    title = doc.document.title,
                    imagePaths = readable,
                    options = PdfExportOptions(
                        pageSize = PdfPageSize.A4,
                        compression = PdfCompressionPreset.HIGH,
                        customQualityPercent = 92
                    )
                )
                PdfBookletTrimHelper.inspectPdfFile(context, rawPdf, "${doc.document.title}.pdf").also {
                    rawPdf.delete()
                }
            }
            when (result) {
                is PdfBookletLoadResult.Success -> {
                    _pdfBookletState.update {
                        it.copy(
                            sourcePdfPath = result.tempSourcePath,
                            sourceName = result.displayName,
                            pageCount = result.pageCount,
                            sourceSizeBytes = result.sizeBytes,
                            isLoading = false,
                            errorMessage = null
                        )
                    }
                }
                is PdfBookletLoadResult.Error -> {
                    _pdfBookletState.update {
                        it.copy(isLoading = false, errorMessage = result.message)
                    }
                }
            }
        }
    }

    fun updatePdfBookletConfig(config: PdfBookletTrimConfig) {
        _pdfBookletState.update { it.copy(config = config) }
    }

    private fun buildBookletSummaryText(res: PdfBookletOutputResult.Success, config: PdfBookletTrimConfig): String {
        val trimNote = if (res.trimmedAveragePercent > 0) "Ort. %${res.trimmedAveragePercent} kenar kırpıldı" else "Tam sayfa korundu"
        return if (config.printOrder == com.example.scanner.PdfBookletPrintOrder.TRIM_ONLY_SINGLE) {
            "${res.outputPageCount} sayfa kırpılarak A4'e ortalandı • $trimNote"
        } else {
            "${res.physicalSheets} A4 yaprak (${res.outputPageCount} baskı yüzü) kitapçık dizildi • $trimNote"
        }
    }

    fun exportBookletPdfAndShare() {
        val s = _pdfBookletState.value
        val src = s.sourcePdfPath ?: return
        val context = getApplication<Application>()
        viewModelScope.launch {
            _pdfBookletState.update { it.copy(isExporting = true, errorMessage = null) }
            val result = withContext(Dispatchers.IO) {
                PdfBookletTrimHelper.generateBookletOrTrimPdf(
                    context = context,
                    sourcePdfPath = src,
                    baseName = s.sourceName,
                    config = s.config
                )
            }
            when (result) {
                is PdfBookletOutputResult.Success -> {
                    val summary = buildBookletSummaryText(result, s.config)
                    _pdfBookletState.update {
                        it.copy(
                            isExporting = false,
                            lastExportedFile = result.outputFile,
                            lastExportedSizeBytes = result.sizeBytes,
                            lastSummaryText = summary
                        )
                    }
                    PdfSecurityHelper.sharePdfFile(context, result.outputFile, s.sourceName.ifBlank { "Kitapçık PDF" })
                }
                is PdfBookletOutputResult.Error -> {
                    _pdfBookletState.update {
                        it.copy(isExporting = false, errorMessage = result.message)
                    }
                }
            }
        }
    }

    fun saveBookletPdfToUri(targetUri: Uri) {
        val s = _pdfBookletState.value
        val src = s.sourcePdfPath ?: return
        val context = getApplication<Application>()
        viewModelScope.launch {
            _pdfBookletState.update { it.copy(isExporting = true, errorMessage = null) }
            val result = withContext(Dispatchers.IO) {
                PdfBookletTrimHelper.generateBookletOrTrimPdf(
                    context = context,
                    sourcePdfPath = src,
                    baseName = s.sourceName,
                    config = s.config
                )
            }
            when (result) {
                is PdfBookletOutputResult.Success -> {
                    val copied = withContext(Dispatchers.IO) {
                        PdfSecurityHelper.copyPdfToUri(context, result.outputFile, targetUri)
                    }
                    val summary = buildBookletSummaryText(result, s.config)
                    _pdfBookletState.update {
                        it.copy(
                            isExporting = false,
                            lastExportedFile = result.outputFile,
                            lastExportedSizeBytes = result.sizeBytes,
                            lastSummaryText = summary
                        )
                    }
                    _toastMessage.tryEmit(if (copied) "Kitapçık PDF kaydedildi" else "PDF kaydedilemedi.")
                }
                is PdfBookletOutputResult.Error -> {
                    _pdfBookletState.update {
                        it.copy(isExporting = false, errorMessage = result.message)
                    }
                }
            }
        }
    }

    // --- Files Tab: AI Auto-Naming, Tagging & Folder Organizer ---
    fun clearFilesAiOrganize() {
        _filesAiOrganizeState.value = FilesAiOrganizeUiState()
    }

    fun runFilesAiOrganize(targetDocs: List<DocumentWithPages>) {
        if (targetDocs.isEmpty()) {
            _toastMessage.tryEmit("Düzenlenecek belge bulunmuyor.")
            return
        }
        val context = getApplication<Application>()
        viewModelScope.launch {
            _filesAiOrganizeState.value = FilesAiOrganizeUiState(
                isVisible = true,
                isLoading = true
            )
            val prioritized = targetDocs
                .sortedWith(
                    compareByDescending<DocumentWithPages> {
                        val t = it.document.title.lowercase(Locale("tr", "TR"))
                        t.startsWith("tarama") || t.startsWith("belge") || t.startsWith("yeni") || it.document.folderId == null
                    }.thenByDescending { it.document.updatedAt }
                )
                .take(15)

            val folderNames = folders.value.map { it.name }.distinct()
            val inputs = withContext(Dispatchers.IO) {
                prioritized.map { dwp ->
                    val coverPath = dwp.coverPath
                    val coverBmp = if (dwp.document.extractedText.isBlank() && coverPath != null) {
                        val readable = VaultSecurityManager.resolveReadablePath(context, coverPath)
                        DocumentImageProcessor.loadBitmapFromFile(readable, 768)
                    } else {
                        null
                    }
                    AiOrganizeDocInput(
                        documentId = dwp.document.id,
                        currentTitle = dwp.document.title,
                        currentCategoryKey = dwp.document.categoryKey,
                        ocrSnippet = dwp.document.extractedText,
                        currentTags = dwp.document.tagList,
                        coverBitmap = coverBmp
                    )
                }
            }

            val outcome = aiAnalyzer.suggestBatchDocumentOrganization(
                inputs = inputs,
                existingFolderNames = folderNames
            )
            inputs.forEach { it.coverBitmap?.recycle() }

            when (outcome) {
                is AiBatchOrganizeOutcome.Success -> {
                    _filesAiOrganizeState.update {
                        it.copy(
                            isLoading = false,
                            suggestions = outcome.suggestions,
                            errorMessage = null
                        )
                    }
                }
                is AiBatchOrganizeOutcome.Error -> {
                    _filesAiOrganizeState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = outcome.message
                        )
                    }
                }
            }
        }
    }

    fun toggleOrganizeSuggestion(documentId: Long) {
        _filesAiOrganizeState.update { state ->
            state.copy(
                suggestions = state.suggestions.map { item ->
                    if (item.documentId == documentId) item.copy(isSelected = !item.isSelected) else item
                }
            )
        }
    }

    fun updateOrganizeSuggestionTitle(documentId: Long, newTitle: String) {
        _filesAiOrganizeState.update { state ->
            state.copy(
                suggestions = state.suggestions.map { item ->
                    if (item.documentId == documentId) item.copy(suggestedTitle = newTitle.take(64)) else item
                }
            )
        }
    }

    fun applySelectedOrganizeSuggestions(onApplied: () -> Unit = {}) {
        val selected = _filesAiOrganizeState.value.suggestions.filter { it.isSelected }
        if (selected.isEmpty()) {
            _toastMessage.tryEmit("Uygulanacak öneri seçilmedi.")
            return
        }
        viewModelScope.launch {
            _filesAiOrganizeState.update { it.copy(isApplying = true, errorMessage = null) }
            val appliedCount = withContext(Dispatchers.IO) {
                val existingFolders = repository.getAllFoldersOnce().toMutableList()
                val docsById = repository.getAllActiveDocumentsOnce().associateBy { it.document.id }
                var count = 0
                for (item in selected) {
                    val docWithPages = docsById[item.documentId] ?: continue
                    val cleanTitle = item.suggestedTitle.trim()
                    if (cleanTitle.isNotEmpty() && cleanTitle != docWithPages.document.title) {
                        repository.renameDocument(item.documentId, cleanTitle)
                    }
                    repository.updateCategory(item.documentId, item.suggestedCategory)
                    if (item.suggestedTags.isNotEmpty()) {
                        val mergedTags = (docWithPages.document.tagList + item.suggestedTags).distinct()
                        repository.updateTags(item.documentId, mergedTags)
                    }
                    val cleanFolder = item.suggestedFolderName.trim()
                    if (cleanFolder.isNotEmpty()) {
                        val matchedFolder = existingFolders.firstOrNull {
                            it.name.equals(cleanFolder, ignoreCase = true)
                        }
                        val targetFolderId = if (matchedFolder != null) {
                            matchedFolder.id
                        } else {
                            val newId = repository.createFolder(cleanFolder, "#0F766E")
                            existingFolders.add(FolderEntity(id = newId, name = cleanFolder, colorHex = "#0F766E"))
                            newId
                        }
                        repository.moveDocumentToFolder(item.documentId, targetFolderId)
                    }
                    count++
                }
                count
            }
            _filesAiOrganizeState.value = FilesAiOrganizeUiState()
            refreshHomeWidget()
            triggerAutoDriveBackupIfEnabled()
            _toastMessage.tryEmit("$appliedCount belge otomatik adlandırılıp düzenlendi")
            onApplied()
        }
    }

    fun quickAutoFolderUnfiledDocuments() {
        viewModelScope.launch {
            val movedCount = withContext(Dispatchers.IO) {
                val docs = repository.getAllActiveDocumentsOnce().filter { it.document.folderId == null }
                if (docs.isEmpty()) return@withContext 0
                val existingFolders = repository.getAllFoldersOnce().toMutableList()
                val categoryFolderMap = mapOf(
                    DocumentCategory.INVOICE to ("Faturalar & Fişler" to "#0F766E"),
                    DocumentCategory.CONTRACT to ("Sözleşmeler" to "#1E3A8A"),
                    DocumentCategory.ID to ("Kimlik & Resmi" to "#B45309"),
                    DocumentCategory.NOTES to ("Toplantı & Notlar" to "#4F46E5"),
                    DocumentCategory.REPORT to ("Raporlar" to "#0369A1")
                )
                var count = 0
                for (dwp in docs) {
                    val cat = DocumentCategory.fromKey(dwp.document.categoryKey)
                    val titleLow = dwp.document.title.lowercase(Locale("tr", "TR"))
                    val textLow = dwp.document.extractedText.take(400).lowercase(Locale("tr", "TR"))
                    val (folderName, colorHex) = categoryFolderMap[cat] ?: when {
                        titleLow.contains("fatura") || titleLow.contains("fiş") || textLow.contains("kdv") ->
                            "Faturalar & Fişler" to "#0F766E"
                        titleLow.contains("sözleşme") || textLow.contains("taraflar") || textLow.contains("madde ") ->
                            "Sözleşmeler" to "#1E3A8A"
                        titleLow.contains("garanti") || textLow.contains("garanti") ->
                            "Garanti & Servis" to "#9F1239"
                        titleLow.contains("toplantı") || titleLow.contains("tutanak") ->
                            "Toplantı & Notlar" to "#4F46E5"
                        else -> "Genel Arşiv" to "#334155"
                    }
                    val matched = existingFolders.firstOrNull {
                        it.name.equals(folderName, ignoreCase = true)
                    }
                    val folderId = if (matched != null) {
                        matched.id
                    } else {
                        val newId = repository.createFolder(folderName, colorHex)
                        existingFolders.add(FolderEntity(id = newId, name = folderName, colorHex = colorHex))
                        newId
                    }
                    repository.moveDocumentToFolder(dwp.document.id, folderId)
                    count++
                }
                count
            }
            if (movedCount > 0) {
                refreshHomeWidget()
                triggerAutoDriveBackupIfEnabled()
                _toastMessage.tryEmit("$movedCount belge otomatik olarak klasörlere yerleştirildi.")
            } else {
                _toastMessage.tryEmit("Klasörsüz belge bulunamadı.")
            }
        }
    }

    fun keepNewestAndTrashDuplicates(groupDocs: List<DocumentWithPages>) {
        if (groupDocs.size < 2) return
        val sortedNewestFirst = groupDocs.sortedByDescending { it.document.updatedAt }
        val toTrash = sortedNewestFirst.drop(1)
        if (toTrash.isEmpty()) return
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                toTrash.forEach { repository.moveToTrash(it.document.id) }
            }
            refreshStorageStats()
            refreshHomeWidget()
            _toastMessage.tryEmit("En güncel kopya korundu, ${toTrash.size} çift belge çöp kutusuna taşındı")
        }
    }

    // --- PDF Form Fill, Checkmarks, Dates & Stamps ---
    fun clearPdfFormFillState() {
        _pdfFormFillState.value = PdfFormFillUiState()
    }

    private suspend fun renderFormFillPagePreview(sourcePath: String, pageIndex: Int) {
        val context = getApplication<Application>()
        val preview = withContext(Dispatchers.IO) {
            PdfFormFillHelper.renderPagePreview(context, sourcePath, pageIndex)
        }
        _pdfFormFillState.update {
            it.copy(
                currentPageIndex = pageIndex,
                previewImagePath = preview?.previewFile?.absolutePath,
                pageAspectRatio = preview?.aspectRatio ?: it.pageAspectRatio,
                selectedAnnotationId = null,
                isLoading = false
            )
        }
    }

    fun loadPdfForFormFillUri(uri: Uri) {
        val context = getApplication<Application>()
        viewModelScope.launch {
            _pdfFormFillState.update {
                it.copy(
                    isLoading = true,
                    errorMessage = null,
                    lastExportedFile = null,
                    annotations = emptyList(),
                    selectedAnnotationId = null,
                    currentPageIndex = 0
                )
            }
            val result = withContext(Dispatchers.IO) {
                PdfFormFillHelper.inspectPdfUri(context, uri)
            }
            when (result) {
                is PdfFormLoadResult.Success -> {
                    _pdfFormFillState.update {
                        it.copy(
                            documentId = null,
                            sourcePdfPath = result.tempSourcePath,
                            sourceName = result.displayName,
                            pageCount = result.pageCount,
                            sourceSizeBytes = result.sizeBytes,
                            errorMessage = null
                        )
                    }
                    renderFormFillPagePreview(result.tempSourcePath, 0)
                }
                is PdfFormLoadResult.Error -> {
                    _pdfFormFillState.update {
                        it.copy(isLoading = false, errorMessage = result.message)
                    }
                }
            }
        }
    }

    fun openPdfFormFillForDocument(doc: DocumentWithPages) {
        val paths = doc.sortedPages.map { it.processedPath }
        if (paths.isEmpty()) {
            _toastMessage.tryEmit("Belgede sayfa bulunmuyor.")
            return
        }
        val context = getApplication<Application>()
        viewModelScope.launch {
            _pdfFormFillState.value = PdfFormFillUiState(
                documentId = doc.document.id,
                sourceName = "${doc.document.title}.pdf",
                isLoading = true
            )
            val result = withContext(Dispatchers.IO) {
                val readable = paths.map { VaultSecurityManager.resolveReadablePath(context, it) }
                val rawPdf = PdfExporter.generatePdf(
                    context = context,
                    title = doc.document.title,
                    imagePaths = readable,
                    options = PdfExportOptions(
                        pageSize = PdfPageSize.A4,
                        compression = PdfCompressionPreset.HIGH,
                        customQualityPercent = 92
                    )
                )
                PdfFormFillHelper.inspectPdfFile(context, rawPdf, "${doc.document.title}.pdf").also {
                    rawPdf.delete()
                }
            }
            when (result) {
                is PdfFormLoadResult.Success -> {
                    _pdfFormFillState.update {
                        it.copy(
                            sourcePdfPath = result.tempSourcePath,
                            sourceName = result.displayName,
                            pageCount = result.pageCount,
                            sourceSizeBytes = result.sizeBytes,
                            errorMessage = null
                        )
                    }
                    renderFormFillPagePreview(result.tempSourcePath, 0)
                }
                is PdfFormLoadResult.Error -> {
                    _pdfFormFillState.update {
                        it.copy(isLoading = false, errorMessage = result.message)
                    }
                }
            }
        }
    }

    fun selectFormFillPage(pageIndex: Int) {
        val s = _pdfFormFillState.value
        val src = s.sourcePdfPath ?: return
        if (pageIndex !in 0 until s.pageCount || pageIndex == s.currentPageIndex) return
        viewModelScope.launch {
            _pdfFormFillState.update { it.copy(isLoading = true) }
            renderFormFillPagePreview(src, pageIndex)
        }
    }

    fun setFormFillActiveTool(type: PdfFormElementType) {
        _pdfFormFillState.update { it.copy(activeTool = type, errorMessage = null) }
    }

    fun setFormFillDraftText(text: String) {
        _pdfFormFillState.update { s ->
            when (s.activeTool) {
                PdfFormElementType.DATE -> s.copy(draftDateText = text.take(40))
                PdfFormElementType.STAMP -> s.copy(draftStampText = text.take(32))
                else -> s.copy(draftText = text.take(120))
            }
        }
    }

    fun setFormFillInkColor(color: PdfFormInkColor) {
        _pdfFormFillState.update { s ->
            val selId = s.selectedAnnotationId
            val updatedList = if (selId != null) {
                s.annotations.map { if (it.id == selId) it.copy(inkColor = color) else it }
            } else {
                s.annotations
            }
            s.copy(activeInkColor = color, annotations = updatedList)
        }
    }

    fun setFormFillSizePreset(size: PdfFormSizePreset) {
        _pdfFormFillState.update { s ->
            val selId = s.selectedAnnotationId
            val updatedList = if (selId != null) {
                s.annotations.map { if (it.id == selId) it.copy(sizePreset = size) else it }
            } else {
                s.annotations
            }
            s.copy(activeSizePreset = size, annotations = updatedList)
        }
    }

    fun addFormFillAnnotationAt(xFraction: Float, yFraction: Float) {
        val s = _pdfFormFillState.value
        if (s.sourcePdfPath == null) return
        val contentText = when (s.activeTool) {
            PdfFormElementType.TEXT -> s.draftText.trim().ifBlank {
                _toastMessage.tryEmit("Önce eklenecek metni yazın veya hazır alan seçin.")
                return
            }
            PdfFormElementType.DATE -> s.draftDateText.trim().ifBlank {
                SimpleDateFormat("dd.MM.yyyy", Locale("tr", "TR")).format(Date())
            }
            PdfFormElementType.STAMP -> s.draftStampText.trim().ifBlank { "ONAYLANDI" }
            PdfFormElementType.CHECKMARK -> "✓"
            PdfFormElementType.CROSS -> "✗"
        }
        val ann = PdfFormAnnotation(
            id = UUID.randomUUID().toString().take(8),
            pageIndex = s.currentPageIndex,
            type = s.activeTool,
            xFraction = xFraction.coerceIn(0.04f, 0.96f),
            yFraction = yFraction.coerceIn(0.04f, 0.96f),
            text = contentText,
            inkColor = s.activeInkColor,
            sizePreset = s.activeSizePreset
        )
        _pdfFormFillState.update {
            it.copy(
                annotations = it.annotations + ann,
                selectedAnnotationId = ann.id,
                lastExportedFile = null
            )
        }
    }

    fun selectFormFillAnnotation(id: String?) {
        _pdfFormFillState.update { it.copy(selectedAnnotationId = id) }
    }

    fun updateFormAnnotationPosition(id: String, xFraction: Float, yFraction: Float) {
        _pdfFormFillState.update { s ->
            s.copy(
                annotations = s.annotations.map {
                    if (it.id == id) {
                        it.copy(
                            xFraction = xFraction.coerceIn(0.04f, 0.96f),
                            yFraction = yFraction.coerceIn(0.04f, 0.96f)
                        )
                    } else {
                        it
                    }
                },
                lastExportedFile = null
            )
        }
    }

    fun updateSelectedFormAnnotationText(newText: String) {
        _pdfFormFillState.update { s ->
            val selId = s.selectedAnnotationId ?: return@update s
            s.copy(
                annotations = s.annotations.map {
                    if (it.id == selId && (it.type == PdfFormElementType.TEXT || it.type == PdfFormElementType.DATE || it.type == PdfFormElementType.STAMP)) {
                        it.copy(text = newText.take(120))
                    } else {
                        it
                    }
                },
                lastExportedFile = null
            )
        }
    }

    fun deleteFormAnnotation(id: String) {
        _pdfFormFillState.update { s ->
            s.copy(
                annotations = s.annotations.filterNot { it.id == id },
                selectedAnnotationId = if (s.selectedAnnotationId == id) null else s.selectedAnnotationId,
                lastExportedFile = null
            )
        }
    }

    fun undoLastFormAnnotationOnPage() {
        _pdfFormFillState.update { s ->
            val lastOnPage = s.annotations.lastOrNull { it.pageIndex == s.currentPageIndex } ?: return@update s
            s.copy(
                annotations = s.annotations.filterNot { it.id == lastOnPage.id },
                selectedAnnotationId = if (s.selectedAnnotationId == lastOnPage.id) null else s.selectedAnnotationId,
                lastExportedFile = null
            )
        }
    }

    fun clearFormAnnotationsOnCurrentPage() {
        _pdfFormFillState.update { s ->
            s.copy(
                annotations = s.annotations.filterNot { it.pageIndex == s.currentPageIndex },
                selectedAnnotationId = null,
                lastExportedFile = null
            )
        }
    }

    fun exportFilledPdfAndShare() {
        val s = _pdfFormFillState.value
        val src = s.sourcePdfPath ?: return
        val context = getApplication<Application>()
        viewModelScope.launch {
            _pdfFormFillState.update { it.copy(isExporting = true, errorMessage = null) }
            val result = withContext(Dispatchers.IO) {
                PdfFormFillHelper.exportFilledPdf(
                    context = context,
                    sourcePdfPath = src,
                    baseName = s.sourceName,
                    annotations = s.annotations
                )
            }
            when (result) {
                is PdfFormExportResult.Success -> {
                    _pdfFormFillState.update {
                        it.copy(
                            isExporting = false,
                            lastExportedFile = result.outputFile,
                            lastExportedSizeBytes = result.sizeBytes
                        )
                    }
                    PdfSecurityHelper.sharePdfFile(context, result.outputFile, s.sourceName.ifBlank { "Doldurulmuş Form PDF" })
                }
                is PdfFormExportResult.Error -> {
                    _pdfFormFillState.update {
                        it.copy(isExporting = false, errorMessage = result.message)
                    }
                }
            }
        }
    }

    fun saveFilledPdfToUri(targetUri: Uri) {
        val s = _pdfFormFillState.value
        val src = s.sourcePdfPath ?: return
        val context = getApplication<Application>()
        viewModelScope.launch {
            _pdfFormFillState.update { it.copy(isExporting = true, errorMessage = null) }
            val result = withContext(Dispatchers.IO) {
                PdfFormFillHelper.exportFilledPdf(
                    context = context,
                    sourcePdfPath = src,
                    baseName = s.sourceName,
                    annotations = s.annotations
                )
            }
            when (result) {
                is PdfFormExportResult.Success -> {
                    val copied = withContext(Dispatchers.IO) {
                        PdfSecurityHelper.copyPdfToUri(context, result.outputFile, targetUri)
                    }
                    _pdfFormFillState.update {
                        it.copy(
                            isExporting = false,
                            lastExportedFile = result.outputFile,
                            lastExportedSizeBytes = result.sizeBytes
                        )
                    }
                    _toastMessage.tryEmit(if (copied) "Doldurulmuş form PDF kaydedildi" else "PDF kaydedilemedi.")
                }
                is PdfFormExportResult.Error -> {
                    _pdfFormFillState.update {
                        it.copy(isExporting = false, errorMessage = result.message)
                    }
                }
            }
        }
    }

    // --- Archive-Wide Multi-Document AI Assistant ---
    fun openArchiveAssistant() {
        refreshArchiveAssistantScopeCounts()
        scanScopedArchiveFormWarnings(runAiAudit = true)
    }

    fun setArchiveAssistantCategory(category: DocumentCategory) {
        _archiveAssistantState.update { it.copy(selectedCategory = category) }
        refreshArchiveAssistantScopeCounts()
        scanScopedArchiveFormWarnings(runAiAudit = true)
    }

    fun setArchiveAssistantFolder(folderId: Long?) {
        _archiveAssistantState.update { it.copy(selectedFolderId = folderId) }
        refreshArchiveAssistantScopeCounts()
        scanScopedArchiveFormWarnings(runAiAudit = true)
    }

    fun clearArchiveAssistantChat() {
        _archiveAssistantState.update { it.copy(messages = emptyList(), errorMessage = null) }
    }

    fun dismissArchiveFormWarnings() {
        _archiveAssistantState.update { it.copy(formWarningsDismissed = true) }
    }

    fun refreshArchiveFormMissingWarnings() {
        _archiveAssistantState.update { it.copy(formWarningsDismissed = false) }
        scanScopedArchiveFormWarnings(runAiAudit = true)
    }

    private fun scanScopedArchiveFormWarnings(runAiAudit: Boolean) {
        val all = allDocumentsRaw.value
        val s = _archiveAssistantState.value
        val scoped = filterDocsForArchiveAssistant(all, s.selectedCategory, s.selectedFolderId)
        val formDocs = scoped.filter { d ->
            isLikelyScannedForm(
                title = d.document.title,
                categoryKey = d.document.categoryKey,
                ocrText = d.document.extractedText
            )
        }
        val localWarnings = formDocs.mapNotNull { d ->
            val hints = detectLocalFormMissingFieldHints(
                title = d.document.title,
                categoryKey = d.document.categoryKey,
                ocrText = d.document.extractedText
            )
            if (hints.isEmpty()) null else ArchiveFormWarning(
                documentId = d.document.id,
                documentTitle = d.document.title,
                severity = if (hints.any { it.severity == "KRITIK" }) "KRITIK" else "EKSIK",
                missingFields = hints.map { it.fieldLabel }.distinct().take(5),
                summaryNote = hints.first().issue,
                isAiVerified = false
            )
        }

        _archiveAssistantState.update {
            it.copy(
                scannedFormCount = formDocs.size,
                formMissingAlerts = localWarnings,
                isScanningFormWarnings = runAiAudit && formDocs.isNotEmpty()
            )
        }

        if (!runAiAudit || formDocs.isEmpty()) return
        archiveFormScanJob?.cancel()
        archiveFormScanJob = viewModelScope.launch {
            val dateFmt = SimpleDateFormat("dd MMM yyyy", Locale("tr", "TR"))
            val contexts = withContext(Dispatchers.Default) {
                formDocs.take(10).map { d ->
                    ArchiveDocContext(
                        documentId = d.document.id,
                        title = d.document.title,
                        categoryLabel = DocumentCategory.fromKey(d.document.categoryKey).label,
                        dateLabel = dateFmt.format(Date(d.document.updatedAt)),
                        tags = d.document.tagList,
                        ocrText = d.document.extractedText
                    )
                }
            }
            val aiWarnings = aiAnalyzer.auditArchiveFormsMissingFields(contexts)
            val merged = buildList {
                val aiById = aiWarnings.associateBy { it.documentId }
                addAll(aiWarnings)
                localWarnings.forEach { lw ->
                    if (!aiById.containsKey(lw.documentId)) add(lw)
                }
            }.sortedBy { w ->
                when (w.severity) {
                    "KRITIK" -> 0
                    "EKSIK" -> 1
                    else -> 2
                }
            }
            _archiveAssistantState.update {
                it.copy(
                    formMissingAlerts = merged,
                    isScanningFormWarnings = false
                )
            }
        }
    }

    private fun isLikelyScannedForm(title: String, categoryKey: String, ocrText: String): Boolean {
        val tr = Locale("tr", "TR")
        val combined = "${title.lowercase(tr)}\n${ocrText.lowercase(tr)}"
        val formKeywords = listOf(
            "form", "başvuru", "basvuru", "dilekçe", "dilekce", "beyan", "taahhüt", "taahhut",
            "sözleşme", "sozlesme", "vekalet", "muvafakat", "anket", "kayıt", "kayit",
            "t.c.", "tc kimlik", "ad soyad", "imza", "iban", "doğum tarihi", "dogum tarihi",
            "adres", "ikametgah", "ruhsat", "kimlik", "pasaport", "ehliyet", "poliçe", "police"
        )
        val hasBlankSlots = combined.contains("____") ||
            combined.contains("....") ||
            combined.contains("[ ]") ||
            combined.contains("( )")
        val keywordHits = formKeywords.count { combined.contains(it) }
        val isFormCategory = categoryKey.equals("ID", ignoreCase = true) ||
            categoryKey.equals("CONTRACT", ignoreCase = true)
        return hasBlankSlots || keywordHits >= 2 || (isFormCategory && keywordHits >= 1)
    }

    private fun detectLocalFormMissingFieldHints(
        title: String,
        categoryKey: String,
        ocrText: String
    ): List<FormValidationIssue> {
        val trimmed = ocrText.trim()
        if (trimmed.isEmpty()) {
            return listOf(
                FormValidationIssue(
                    fieldLabel = "Metin / Alan Taraması",
                    issue = "Belge için henüz OCR metni çıkarılmamış; eksik alanların tespiti için YZ görsel denetimi çalıştırılabilir.",
                    severity = "KONTROL",
                    suggestion = "Eksik alanları görselden kontrol etmek için Form Denetle düğmesine dokunun."
                )
            )
        }
        val tr = Locale("tr", "TR")
        val lower = trimmed.lowercase(tr)
        val issues = mutableListOf<FormValidationIssue>()

        if (lower.contains("____") || lower.contains("....") || lower.contains("[ ]") || lower.contains("( )")) {
            issues += FormValidationIssue(
                fieldLabel = "Boş Bırakılmış Alanlar",
                issue = "Formda doldurulmamış çizgi veya işaretlenmemiş kutucuk (____ / [ ]) tespit edildi.",
                severity = "EKSIK",
                suggestion = "PDF Form Doldur veya belge düzenleme ekranından boş alanları tamamlayın."
            )
        }

        val mentionsImza = lower.contains("imza") || categoryKey.equals("CONTRACT", ignoreCase = true) ||
            lower.contains("dilekçe") || lower.contains("dilekce") || lower.contains("başvuru") || lower.contains("basvuru")
        if (mentionsImza) {
            val imzaBlankPattern = Regex("(imza\\s*[:\\-]?\\s*(?:[_\\.\\-]{2,}|$))", RegexOption.MULTILINE)
            if (imzaBlankPattern.containsMatchIn(lower) || (!lower.contains("imzalandı") && !lower.contains("imzalanmıştır") && !lower.contains("kaşe") && lower.contains("imza") && lower.substringAfter("imza").trim().take(18).none { it.isLetter() })) {
                issues += FormValidationIssue(
                    fieldLabel = "İmza",
                    issue = "İmza alanı boş görünüyor veya onay imzası doğrulanamadı.",
                    severity = "KRITIK",
                    suggestion = "Göndermeden önce belgeye ıslak imza veya dijital imza ekleyin."
                )
            }
        }

        val hasDate = Regex("""\b\d{1,2}[./-]\d{1,2}[./-]\d{2,4}\b""").containsMatchIn(trimmed)
        if (!hasDate && (lower.contains("tarih") || lower.contains("başvuru") || lower.contains("basvuru") || lower.contains("dilekçe") || lower.contains("dilekce"))) {
            issues += FormValidationIssue(
                fieldLabel = "Tarih",
                issue = "Formda geçerli bir tarih (GG.AA.YYYY) bulunamadı.",
                severity = "EKSIK",
                suggestion = "Belge tarihini eksiksiz yazın."
            )
        }

        if (lower.contains("t.c.") || lower.contains("tc kimlik") || lower.contains("kimlik no") || categoryKey.equals("ID", ignoreCase = true)) {
            val tc11 = Regex("""\b[1-9]\d{10}\b""").find(trimmed)
            if (tc11 == null) {
                issues += FormValidationIssue(
                    fieldLabel = "T.C. Kimlik No",
                    issue = "11 haneli geçerli T.C. Kimlik Numarası tespit edilemedi veya eksik.",
                    severity = "KRITIK",
                    suggestion = "11 haneli T.C. Kimlik Numarasını kontrol edip tamamlayın."
                )
            }
        }

        if (lower.contains("iban")) {
            val ibanValid = Regex("""TR\s?\d{2}(?:\s?\d{4}){5}\s?\d{2}""", RegexOption.IGNORE_CASE).containsMatchIn(trimmed)
            if (!ibanValid) {
                issues += FormValidationIssue(
                    fieldLabel = "IBAN",
                    issue = "TR ile başlayan 26 haneli IBAN bilgisi eksik veya hatalı görünüyor.",
                    severity = "EKSIK",
                    suggestion = "IBAN numarasını TR ile başlayacak şekilde 26 karakter olarak doğrulayın."
                )
            }
        }

        if (lower.contains("telefon") || lower.contains("gsm") || lower.contains("cep tel")) {
            val hasPhone = Regex("""(?:0?5\d{2}|2\d{2}|3\d{2}|4\d{2})[\s\-\.]?\d{3}[\s\-\.]?\d{2}[\s\-\.]?\d{2}""").containsMatchIn(trimmed)
            if (!hasPhone) {
                issues += FormValidationIssue(
                    fieldLabel = "Telefon Numarası",
                    issue = "Formda telefon alanı bulunmasına rağmen geçerli numara tespit edilemedi.",
                    severity = "EKSIK",
                    suggestion = "İletişim telefon numarasını alan koduyla ekleyin."
                )
            }
        }

        if (lower.contains("e-posta") || lower.contains("eposta") || lower.contains("e-mail") || lower.contains("mail")) {
            val hasEmail = Regex("""[A-Za-z0-9._%+\-]+@[A-Za-z0-9.\-]+\.[A-Za-z]{2,}""").containsMatchIn(trimmed)
            if (!hasEmail) {
                issues += FormValidationIssue(
                    fieldLabel = "E-posta Adresi",
                    issue = "E-posta alanı belirtilmiş ancak geçerli bir adres okunamadı.",
                    severity = "KONTROL",
                    suggestion = "Geçerli bir e-posta adresi yazılı olduğundan emin olun."
                )
            }
        }

        if (lower.contains("adres") && Regex("""adres\s*[:\-]?\s*(?:[_.\-]{2,}|$)""", RegexOption.MULTILINE).containsMatchIn(lower)) {
            issues += FormValidationIssue(
                fieldLabel = "Adres",
                issue = "Adres satırı boş bırakılmış görünüyor.",
                severity = "EKSIK",
                suggestion = "Açık ikametgah veya tebligat adresini ekleyin."
            )
        }

        return issues.distinctBy { it.fieldLabel }
    }

    private fun buildLocalFormAuditResult(
        title: String,
        categoryKey: String,
        ocrText: String
    ): AiFormValidationResult? {
        val issues = detectLocalFormMissingFieldHints(title, categoryKey, ocrText)
        if (issues.isEmpty()) return null
        val score = (100 - issues.sumOf { if (it.severity == "KRITIK") 25 else if (it.severity == "EKSIK") 15 else 8 }).coerceIn(15, 95)
        return AiFormValidationResult(
            readinessScore = score,
            statusLabel = if (issues.any { it.severity == "KRITIK" }) "Kritik Eksik / Uyarı" else "Eksik Alan Tespit Edildi",
            summary = "${issues.size} adet olası eksik veya kontrol edilmesi gereken form alanı bulundu.",
            issues = issues,
            verifiedChecks = emptyList()
        )
    }

    private fun refreshArchiveAssistantScopeCounts() {
        val all = allDocumentsRaw.value
        val s = _archiveAssistantState.value
        val scoped = filterDocsForArchiveAssistant(all, s.selectedCategory, s.selectedFolderId)
        _archiveAssistantState.update {
            it.copy(
                scopedDocCount = scoped.size,
                totalArchiveCount = all.size
            )
        }
    }

    private fun filterDocsForArchiveAssistant(
        docs: List<DocumentWithPages>,
        category: DocumentCategory,
        folderId: Long?
    ): List<DocumentWithPages> {
        return docs.filter { d ->
            val catOk = category == DocumentCategory.ALL ||
                DocumentCategory.fromKey(d.document.categoryKey) == category
            val folderOk = folderId == null || d.document.folderId == folderId
            catOk && folderOk
        }
    }

    fun askArchiveAssistant(question: String) {
        val cleaned = question.trim()
        if (cleaned.isEmpty() || _archiveAssistantState.value.isSending) return
        val all = allDocumentsRaw.value
        val s = _archiveAssistantState.value
        val scopedDocs = filterDocsForArchiveAssistant(all, s.selectedCategory, s.selectedFolderId)
        if (scopedDocs.isEmpty()) {
            _archiveAssistantState.update {
                it.copy(
                    scopedDocCount = 0,
                    totalArchiveCount = all.size,
                    errorMessage = "Seçili filtrede sorgulanacak belge yok."
                )
            }
            return
        }

        val userMsg = ArchiveChatMessage(isUser = true, text = cleaned)
        val priorHistory = s.messages
        val warningsSummary = if (s.formMissingAlerts.isEmpty()) {
            ""
        } else {
            s.formMissingAlerts.joinToString("\n") { w ->
                "- [documentId=${w.documentId}] ${w.documentTitle} (${w.severity}): Eksik alanlar: ${w.missingFields.joinToString(", ")}. Not: ${w.summaryNote}"
            }
        }
        _archiveAssistantState.update {
            it.copy(
                messages = it.messages + userMsg,
                isSending = true,
                scopedDocCount = scopedDocs.size,
                totalArchiveCount = all.size,
                errorMessage = null
            )
        }

        viewModelScope.launch {
            val dateFmt = SimpleDateFormat("dd MMM yyyy", Locale("tr", "TR"))
            val docMap = scopedDocs.associateBy { it.document.id }
            val contexts = withContext(Dispatchers.Default) {
                scopedDocs.map { d ->
                    ArchiveDocContext(
                        documentId = d.document.id,
                        title = d.document.title,
                        categoryLabel = DocumentCategory.fromKey(d.document.categoryKey).label,
                        dateLabel = dateFmt.format(Date(d.document.updatedAt)),
                        tags = d.document.tagList,
                        ocrText = d.document.extractedText
                    )
                }
            }

            when (val outcome = aiAnalyzer.askArchiveAssistant(cleaned, contexts, priorHistory, warningsSummary)) {
                is AiArchiveAskOutcome.Success -> {
                    val citations = outcome.reply.citedIds.mapNotNull { id ->
                        val doc = docMap[id] ?: return@mapNotNull null
                        ArchiveCitation(
                            documentId = id,
                            title = doc.document.title,
                            categoryLabel = DocumentCategory.fromKey(doc.document.categoryKey).label,
                            excerpt = doc.document.extractedText.trim().lineSequence().firstOrNull { it.isNotBlank() }.orEmpty().take(90)
                        )
                    }
                    val aiMsg = ArchiveChatMessage(
                        isUser = false,
                        text = outcome.reply.answerText,
                        citations = citations
                    )
                    _archiveAssistantState.update {
                        it.copy(
                            messages = it.messages + aiMsg,
                            isSending = false,
                            errorMessage = null
                        )
                    }
                }
                is AiArchiveAskOutcome.Error -> {
                    val errMsg = ArchiveChatMessage(
                        isUser = false,
                        text = outcome.message,
                        isError = true
                    )
                    _archiveAssistantState.update {
                        it.copy(
                            messages = it.messages + errMsg,
                            isSending = false,
                            errorMessage = outcome.message
                        )
                    }
                }
            }
        }
    }

    // --- Batch AL: Inventory, Contacts Directory, Template Library, Catalog PDF & Usage Profile ---
    fun setUsageProfile(profile: String) {
        val normalized = when (profile) {
            "STUDENT", "PERSONAL" -> profile
            else -> "BUSINESS"
        }
        _usageProfile.value = normalized
        val prefs = getApplication<Application>().getSharedPreferences("docscanner_profile_prefs", android.content.Context.MODE_PRIVATE)
        prefs.edit().putString("usage_profile", normalized).apply()
        val label = when (normalized) {
            "STUDENT" -> "Öğrenci"
            "PERSONAL" -> "Kişisel"
            else -> "İş"
        }
        _toastMessage.tryEmit("Kullanım profili: $label")
    }

    fun addOrUpdateInventoryItem(item: InventoryItem) {
        val current = _inventoryItems.value
        val updated = if (current.any { it.id == item.id }) {
            current.map { if (it.id == item.id) item else it }
        } else {
            listOf(item) + current
        }.sortedByDescending { it.createdAt }
        _inventoryItems.value = updated
        viewModelScope.launch(Dispatchers.IO) {
            InventoryStore.saveAll(getApplication(), updated)
        }
        _toastMessage.tryEmit("Envanter kaydı kaydedildi.")
    }

    fun deleteInventoryItem(id: String) {
        val updated = _inventoryItems.value.filterNot { it.id == id }
        _inventoryItems.value = updated
        viewModelScope.launch(Dispatchers.IO) {
            InventoryStore.saveAll(getApplication(), updated)
        }
        _toastMessage.tryEmit("Envanter kaydı silindi.")
    }

    fun extractInventoryFromDocument(doc: DocumentWithPages) {
        if (_isAiExtractingInventory.value) return
        val sourceText = doc.document.extractedText.trim()
        if (sourceText.isBlank()) {
            _toastMessage.tryEmit("Bu belgede çıkarılmış OCR metni bulunmuyor.")
            return
        }
        _isAiExtractingInventory.value = true
        viewModelScope.launch {
            try {
                val raw = aiAnalyzer.extractInventoryItemJson(sourceText, doc.document.title)
                val cleaned = raw
                    .removePrefix("```json")
                    .removePrefix("```")
                    .removeSuffix("```")
                    .trim()
                val obj = runCatching { org.json.JSONObject(cleaned) }.getOrNull()
                if (obj == null) {
                    _toastMessage.tryEmit("Belgeden yapılandırılmış envanter verisi okunamadı.")
                } else {
                    val name = obj.optString("name", "").trim().ifBlank { doc.document.title.ifBlank { "Envanter Ürünü" } }
                    val item = InventoryItem(
                        name = name,
                        brandModel = obj.optString("brandModel", "").trim(),
                        serialNumber = obj.optString("serialNumber", "").trim(),
                        purchaseDate = obj.optString("purchaseDate", "").trim(),
                        warrantyEndDate = obj.optString("warrantyEndDate", "").trim(),
                        priceText = obj.optString("priceText", "").trim(),
                        location = "Ev",
                        notes = "YZ ile ${doc.document.title} belgesinden eklendi.",
                        linkedDocId = doc.document.id
                    )
                    addOrUpdateInventoryItem(item)
                }
            } catch (e: Exception) {
                Log.e("ScannerViewModel", "extractInventoryFromDocument failed", e)
                _toastMessage.tryEmit("Envanter ayıklama başarısız oldu.")
            } finally {
                _isAiExtractingInventory.value = false
            }
        }
    }

    fun shareInventoryPdf() {
        val list = _inventoryItems.value
        if (list.isEmpty()) return
        val context = getApplication<Application>()
        viewModelScope.launch {
            val file = withContext(Dispatchers.IO) { DirectoryExportHelper.exportInventoryPdf(context, list) }
            if (file != null) PdfExporter.shareFile(context, file, "application/pdf", "Envanter Listesi PDF")
            else _toastMessage.tryEmit("Envanter PDF oluşturulamadı.")
        }
    }

    fun shareInventoryCsv() {
        val list = _inventoryItems.value
        if (list.isEmpty()) return
        val context = getApplication<Application>()
        viewModelScope.launch {
            val file = withContext(Dispatchers.IO) { DirectoryExportHelper.exportInventoryCsv(context, list) }
            if (file != null) PdfExporter.shareFile(context, file, "text/csv", "Envanter Listesi CSV")
            else _toastMessage.tryEmit("Envanter CSV oluşturulamadı.")
        }
    }

    fun addContactRecord(contact: SavedContactRecord) {
        val updated = (listOf(contact) + _savedContacts.value).sortedByDescending { it.createdAt }
        _savedContacts.value = updated
        viewModelScope.launch(Dispatchers.IO) {
            ContactsDirectoryStore.saveAll(getApplication(), updated)
        }
        _toastMessage.tryEmit("Kişi rehbere eklendi.")
    }

    fun deleteContactRecord(id: String) {
        val updated = _savedContacts.value.filterNot { it.id == id }
        _savedContacts.value = updated
        viewModelScope.launch(Dispatchers.IO) {
            ContactsDirectoryStore.saveAll(getApplication(), updated)
        }
        _toastMessage.tryEmit("Kişi rehberden silindi.")
    }

    fun draftContactFollowUp(contact: SavedContactRecord) {
        if (_isDraftingFollowUp.value) return
        _isDraftingFollowUp.value = true
        _contactFollowUpDraft.value = ""
        viewModelScope.launch {
            try {
                val msg = aiAnalyzer.draftContactFollowUpMessage(
                    fullName = contact.fullName,
                    company = contact.company,
                    role = contact.role,
                    notes = contact.notes
                )
                _contactFollowUpDraft.value = msg
            } catch (e: Exception) {
                Log.e("ScannerViewModel", "draftContactFollowUp failed", e)
                _toastMessage.tryEmit("Takip mesajı taslağı oluşturulamadı.")
            } finally {
                _isDraftingFollowUp.value = false
            }
        }
    }

    fun clearContactFollowUpDraft() {
        _contactFollowUpDraft.value = ""
    }

    fun shareContactsPdf() {
        val list = _savedContacts.value
        if (list.isEmpty()) return
        val context = getApplication<Application>()
        viewModelScope.launch {
            val file = withContext(Dispatchers.IO) { DirectoryExportHelper.exportContactsPdf(context, list) }
            if (file != null) PdfExporter.shareFile(context, file, "application/pdf", "Kartvizit Rehberi PDF")
            else _toastMessage.tryEmit("Rehber PDF oluşturulamadı.")
        }
    }

    fun shareContactsCsv() {
        val list = _savedContacts.value
        if (list.isEmpty()) return
        val context = getApplication<Application>()
        viewModelScope.launch {
            val file = withContext(Dispatchers.IO) { DirectoryExportHelper.exportContactsCsv(context, list) }
            if (file != null) PdfExporter.shareFile(context, file, "text/csv", "Kartvizit Rehberi CSV")
            else _toastMessage.tryEmit("Rehber CSV oluşturulamadı.")
        }
    }

    fun fillTemplateWithDoc(templateBody: String, doc: DocumentWithPages) {
        if (_isFillingTemplate.value) return
        val text = doc.document.extractedText.trim()
        if (text.isBlank()) {
            _toastMessage.tryEmit("Seçilen belgede OCR metni bulunmuyor.")
            return
        }
        _isFillingTemplate.value = true
        viewModelScope.launch {
            try {
                val filled = aiAnalyzer.fillTemplateWithDocument(
                    templateBody = templateBody,
                    documentTitle = doc.document.title,
                    documentText = text
                )
                if (filled.isNotBlank()) {
                    _templateFilledBody.value = filled
                    _toastMessage.tryEmit("Şablon belge bilgileriyle dolduruldu.")
                } else {
                    _toastMessage.tryEmit("Şablon doldurulamadı.")
                }
            } catch (e: Exception) {
                Log.e("ScannerViewModel", "fillTemplateWithDoc failed", e)
                _toastMessage.tryEmit("YZ şablon doldurma başarısız oldu.")
            } finally {
                _isFillingTemplate.value = false
            }
        }
    }

    fun clearTemplateFilledBody() {
        _templateFilledBody.value = ""
    }

    fun shareOfficialLetterPdf(title: String, body: String, senderName: String) {
        val context = getApplication<Application>()
        viewModelScope.launch {
            val file = withContext(Dispatchers.IO) {
                OfficialLetterPdfExporter.exportToFile(context, title, body, senderName)
            }
            if (file != null) PdfExporter.shareFile(context, file, "application/pdf", title.ifBlank { "Resmi Dilekçe PDF" })
            else _toastMessage.tryEmit("Resmi A4 PDF oluşturulamadı.")
        }
    }

    fun shareDocumentCatalogPdf() {
        shareDocumentCatalogPdfForDocs(allDocumentsRaw.value)
    }

    fun shareDocumentCatalogPdfForDocs(docs: List<DocumentWithPages>) {
        if (docs.isEmpty()) {
            _toastMessage.tryEmit("Katalog için en az bir belge seçilmiş olmalı.")
            return
        }
        val context = getApplication<Application>()
        viewModelScope.launch {
            val file = withContext(Dispatchers.IO) {
                CatalogPdfExporter.exportToFile(context, docs)
            }
            if (file != null) PdfExporter.shareFile(context, file, "application/pdf", "Özet Kartlı Belge Kataloğu PDF")
            else _toastMessage.tryEmit("Belge kataloğu PDF oluşturulamadı.")
        }
    }

    fun batchToggleFavorite(docs: List<DocumentWithPages>) {
        if (docs.isEmpty()) return
        val allFav = docs.all { it.document.isFavorite }
        val targetFav = !allFav
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                docs.forEach { repository.toggleFavorite(it.document.id, targetFav) }
            }
            refreshHomeWidget()
            _toastMessage.tryEmit(
                if (targetFav) "${docs.size} belge favorilere eklendi"
                else "${docs.size} belge favorilerden çıkarıldı"
            )
        }
    }

    fun batchTogglePin(docs: List<DocumentWithPages>) {
        if (docs.isEmpty()) return
        val allPinned = docs.all { it.document.isPinned }
        val targetPin = !allPinned
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                docs.forEach { repository.togglePin(it.document.id, targetPin) }
            }
            refreshHomeWidget()
            _toastMessage.tryEmit(
                if (targetPin) "${docs.size} belge en üste sabitlendi"
                else "${docs.size} belgenin sabitlemesi kaldırıldı"
            )
        }
    }

    private fun buildHeuristicAutoTags(dwp: DocumentWithPages): List<String> {
        val tr = Locale("tr", "TR")
        val doc = dwp.document
        val combined = "${doc.title} ${doc.extractedText.take(600)}".lowercase(tr)
        val cat = DocumentCategory.fromKey(doc.categoryKey)
        val yearStr = SimpleDateFormat("yyyy", Locale.US).format(Date(doc.updatedAt))
        return buildList {
            if (cat != DocumentCategory.ALL && cat != DocumentCategory.OTHER) add(cat.label)
            if (listOf("fatura", "fiş", "fis", "kdv", "toplam", "tutar", "ödeme", "odeme").any { it in combined }) add("Fatura")
            if (listOf("vergi", "beyanname", "stopaj", "maliye").any { it in combined }) add("Vergi")
            if (listOf("sözleşme", "sozlesme", "kira", "protokol", "taahhüt").any { it in combined }) add("Sözleşme")
            if (listOf("garanti", "servis", "bakım", "bakim").any { it in combined }) add("Garanti")
            if (listOf("kimlik", "pasaport", "ehliyet", "nüfus").any { it in combined }) add("Kimlik")
            if (listOf("imza", "kaşe", "kase", "onay").any { it in combined }) add("İmzalı")
            if (listOf("sağlık", "saglik", "rapor", "reçete", "recete", "hastane").any { it in combined }) add("Sağlık")
            if (listOf("iban", "dekont", "havale", "eft", "banka").any { it in combined }) add("Banka")
            if (listOf("toplantı", "toplanti", "tutanak", "gündem", "gundem").any { it in combined }) add("Toplantı")
            if (listOf("ders", "sınav", "sinav", "özet", "ozet", "not").any { it in combined }) add("Ders")
            add(yearStr)
        }.distinct().take(4)
    }

    fun smartAutoTagDocuments(targetDocs: List<DocumentWithPages>) {
        if (_isAutoTagging.value) return
        val targets = targetDocs.ifEmpty { allDocumentsRaw.value }
        if (targets.isEmpty()) {
            _toastMessage.tryEmit("Etiketlenecek belge bulunamadı.")
            return
        }
        _isAutoTagging.value = true
        viewModelScope.launch {
            try {
                val aiInputs = targets.take(20).map { dwp ->
                    AiDocumentAnalyzer.AiAutoTagDocInput(
                        documentId = dwp.document.id,
                        title = dwp.document.title,
                        categoryLabel = DocumentCategory.fromKey(dwp.document.categoryKey).label,
                        yearText = SimpleDateFormat("yyyy", Locale.US).format(Date(dwp.document.updatedAt)),
                        ocrSnippet = dwp.document.extractedText
                    )
                }
                val aiTagsMap = withContext(Dispatchers.IO) {
                    aiAnalyzer.suggestSmartAutoTagsBatch(aiInputs)
                }
                val updatedCount = withContext(Dispatchers.IO) {
                    var count = 0
                    targets.forEach { dwp ->
                        val aiTags = aiTagsMap[dwp.document.id].orEmpty()
                        val autoTags = if (aiTags.isNotEmpty()) aiTags else buildHeuristicAutoTags(dwp)
                        val merged = (dwp.document.tagList + autoTags)
                            .map { it.trim().replace(",", "") }
                            .filter { it.isNotEmpty() }
                            .distinct()
                        if (merged != dwp.document.tagList) {
                            repository.updateTags(dwp.document.id, merged)
                            count++
                        }
                    }
                    count
                }
                refreshHomeWidget()
                _toastMessage.tryEmit(
                    if (updatedCount > 0) "$updatedCount belge akıllı etiketlerle güncellendi"
                    else "Belgelerde zaten güncel akıllı etiketler mevcut"
                )
            } catch (e: Exception) {
                Log.e("ScannerViewModel", "smartAutoTagDocuments failed", e)
                _toastMessage.tryEmit("Akıllı etiketleme sırasında hata oluştu.")
            } finally {
                _isAutoTagging.value = false
            }
        }
    }

    // Firebase Firestore Cloud Backup & Sync
    private fun startCloudObserversForUser(uid: String) {
        if (uid.isBlank()) return
        if (activeObservedUid == uid && cloudObserversJob?.isActive == true) return
        stopCloudObserversSync()
        activeObservedUid = uid
        _firestoreSyncState.update { it.copy(isCloudLoading = true, errorMessage = null) }
        val repo = getFirestoreSyncRepo() ?: run {
            _firestoreSyncState.update {
                it.copy(
                    isCloudLoading = false,
                    isCloudAvailable = false,
                    errorMessage = FirebaseRuntimeHelper.FIREBASE_NOT_CONFIGURED_CLOUD_MESSAGE
                )
            }
            return
        }
        cloudObserversJob = viewModelScope.launch {
            combine(
                repo.observeCloudDocuments(uid),
                repo.observeCloudFolders(uid)
            ) { docs, cloudFolders ->
                docs to cloudFolders
            }.catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val root = firestoreError ?: error
                if (getFirebaseAuth()?.currentUser?.uid == uid) {
                    handleFirestoreError(root, OperationType.LIST, "users/$uid/cloud_documents")
                    _firestoreSyncState.update {
                        it.copy(
                            isCloudLoading = false,
                            errorMessage = friendlyFirestoreErrorMessage(root)
                        )
                    }
                }
            }.collect { (docs, cloudFolders) ->
                _firestoreSyncState.update {
                    it.copy(
                        isCloudLoading = false,
                        cloudDocuments = docs,
                        cloudFolders = cloudFolders
                    )
                }
            }
        }
    }

    private fun stopCloudObserversSync() {
        cloudObserversJob?.cancel()
        cloudObserversJob = null
        activeObservedUid = null
    }

    fun attemptSilentFirestoreSignIn(activityContext: Context) {
        val auth = getFirebaseAuth() ?: return
        if (auth.currentUser != null) return
        attemptAutoSignIn(
            context = activityContext,
            scope = viewModelScope,
            onAuthSuccess = { user ->
                if (user != null) {
                    _firestoreSyncState.update {
                        it.copy(
                            userId = user.uid,
                            userEmail = user.email.orEmpty(),
                            userDisplayName = user.displayName.orEmpty(),
                            errorMessage = null
                        )
                    }
                }
            }
        )
    }

    fun signInWithGoogleForFirestore(activityContext: Context) {
        _firestoreSyncState.update { it.copy(isSigningIn = true, errorMessage = null) }
        onGoogleSignInClicked(
            context = activityContext,
            scope = viewModelScope,
            onAuthSuccess = { user ->
                _firestoreSyncState.update {
                    it.copy(
                        isSigningIn = false,
                        userId = user?.uid,
                        userEmail = user?.email.orEmpty(),
                        userDisplayName = user?.displayName.orEmpty(),
                        lastResultText = "Google hesabı Firestore bulutuna bağlandı",
                        errorMessage = null
                    )
                }
                _toastMessage.tryEmit("Google hesabı Firestore bulutuna bağlandı")
            },
            onAuthCancelled = {
                _firestoreSyncState.update { it.copy(isSigningIn = false) }
            },
            onAuthError = { msg ->
                _firestoreSyncState.update {
                    it.copy(isSigningIn = false, errorMessage = msg)
                }
                _toastMessage.tryEmit(msg)
            }
        )
    }

    fun signOutFirestore(activityContext: Context) {
        autoFirestoreSyncJob?.cancel()
        signOutFromFirebase(
            context = activityContext,
            scope = viewModelScope,
            onBeforeSignOut = {
                stopCloudObserversSync()
                settingsPrefs.setAutoFirestoreSyncOnSave(false)
            },
            onSignOutComplete = {
                _firestoreSyncState.update {
                    FirestoreSyncUiState(
                        isCloudAvailable = FirebaseRuntimeHelper.isInitialized(),
                        lastResultText = "Firestore bulut oturumu kapatıldı"
                    )
                }
                _toastMessage.tryEmit("Firestore bulut oturumu kapatıldı")
            }
        )
    }

    fun setAutoFirestoreSyncOnSave(enabled: Boolean) = viewModelScope.launch {
        if (enabled && getFirebaseAuth()?.currentUser == null) {
            settingsPrefs.setAutoFirestoreSyncOnSave(false)
            _toastMessage.tryEmit("Otomatik senkronizasyon için önce Google hesabınızla giriş yapın")
            return@launch
        }
        settingsPrefs.setAutoFirestoreSyncOnSave(enabled)
        if (enabled) {
            _toastMessage.tryEmit("Belge kaydedilince Firestore'a otomatik eşitlenecek")
            syncDocumentsToFirestore(silent = true)
        }
    }

    fun syncDocumentsToFirestore(silent: Boolean = false) {
        val auth = getFirebaseAuth()
        val repo = getFirestoreSyncRepo()
        if (auth == null || repo == null) {
            if (!silent) {
                val msg = FirebaseRuntimeHelper.FIREBASE_NOT_CONFIGURED_CLOUD_MESSAGE
                _firestoreSyncState.update { it.copy(isCloudAvailable = false, errorMessage = msg) }
                _toastMessage.tryEmit(msg)
            }
            return
        }
        val user = auth.currentUser
        if (user == null || user.uid.isBlank()) {
            val msg = "Buluta yedeklemek için önce Google hesabınızla giriş yapın."
            if (!silent) {
                _firestoreSyncState.update { it.copy(errorMessage = msg) }
                _toastMessage.tryEmit(msg)
            }
            return
        }
        viewModelScope.launch {
            if (!silent) {
                _firestoreSyncState.update {
                    it.copy(
                        isSyncing = true,
                        syncStatusText = "Belgeler ve klasörler Firestore'a yükleniyor…",
                        errorMessage = null
                    )
                }
            }
            val docs = withContext(Dispatchers.IO) { repository.getAllActiveDocumentsOnce() }
            val allFolders = withContext(Dispatchers.IO) { repository.getAllFoldersOnce() }
            val result = repo.syncUpToFirestore(user.uid, docs, allFolders)
            result.onSuccess { report ->
                settingsPrefs.recordFirestoreSyncComplete(
                    timestampMs = System.currentTimeMillis(),
                    syncedDocCount = report.syncedDocuments
                )
                val vaultNote = if (report.skippedLockedImages > 0) {
                    " (${report.skippedLockedImages} kilitli kasa görseli gizlilik için cihazda tutuldu)"
                } else {
                    ""
                }
                val msg = "${report.syncedDocuments} belge, ${report.syncedPages} sayfa Firestore'a eşitlendi$vaultNote"
                _firestoreSyncState.update {
                    it.copy(
                        isSyncing = false,
                        syncStatusText = "",
                        lastResultText = msg,
                        errorMessage = null
                    )
                }
                if (!silent) _toastMessage.tryEmit(msg)
            }.onFailure { err ->
                val friendly = friendlyFirestoreErrorMessage(err)
                _firestoreSyncState.update {
                    it.copy(
                        isSyncing = false,
                        syncStatusText = "",
                        errorMessage = friendly
                    )
                }
                if (!silent) _toastMessage.tryEmit(friendly)
            }
        }
    }

    fun restoreDocumentsFromFirestore() {
        val auth = getFirebaseAuth()
        val repo = getFirestoreSyncRepo()
        if (auth == null || repo == null) {
            val msg = FirebaseRuntimeHelper.FIREBASE_NOT_CONFIGURED_CLOUD_MESSAGE
            _firestoreSyncState.update { it.copy(isCloudAvailable = false, errorMessage = msg) }
            _toastMessage.tryEmit(msg)
            return
        }
        val user = auth.currentUser
        if (user == null || user.uid.isBlank()) {
            val msg = "Buluttan geri yüklemek için önce Google hesabınızla giriş yapın."
            _firestoreSyncState.update { it.copy(errorMessage = msg) }
            _toastMessage.tryEmit(msg)
            return
        }
        viewModelScope.launch {
            _firestoreSyncState.update {
                it.copy(
                    isSyncing = true,
                    syncStatusText = "Firestore yedeği indiriliyor ve birleştiriliyor…",
                    errorMessage = null
                )
            }
            val result = repo.restoreFromFirestore(user.uid, repository)
            result.onSuccess { report ->
                refreshStorageStats()
                refreshHomeWidget()
                val msg = "${report.restoredDocuments} yeni belge, ${report.updatedDocuments} güncelleme, ${report.restoredPages} sayfa geri yüklendi"
                _firestoreSyncState.update {
                    it.copy(
                        isSyncing = false,
                        syncStatusText = "",
                        lastResultText = msg,
                        errorMessage = null
                    )
                }
                _toastMessage.tryEmit(msg)
            }.onFailure { err ->
                val friendly = friendlyFirestoreErrorMessage(err)
                _firestoreSyncState.update {
                    it.copy(
                        isSyncing = false,
                        syncStatusText = "",
                        errorMessage = friendly
                    )
                }
                _toastMessage.tryEmit(friendly)
            }
        }
    }

    fun restoreSingleCloudDocument(docSyncId: String) {
        val auth = getFirebaseAuth()
        val repo = getFirestoreSyncRepo()
        if (auth == null || repo == null) {
            val msg = FirebaseRuntimeHelper.FIREBASE_NOT_CONFIGURED_CLOUD_MESSAGE
            _firestoreSyncState.update { it.copy(isCloudAvailable = false, errorMessage = msg) }
            _toastMessage.tryEmit(msg)
            return
        }
        val user = auth.currentUser
        if (user == null || user.uid.isBlank()) {
            val msg = "Buluttan belge indirmek için önce Google hesabınızla giriş yapın."
            _firestoreSyncState.update { it.copy(errorMessage = msg) }
            _toastMessage.tryEmit(msg)
            return
        }
        viewModelScope.launch {
            _firestoreSyncState.update {
                it.copy(
                    isSyncing = true,
                    syncStatusText = "Seçilen bulut belgesi indiriliyor…",
                    errorMessage = null
                )
            }
            val result = repo.restoreSingleDocument(user.uid, docSyncId, repository)
            result.onSuccess { report ->
                refreshStorageStats()
                refreshHomeWidget()
                val msg = if (report.updatedDocuments > 0) {
                    "Belge cihazdaki kopyayla güncellendi"
                } else {
                    "Belge (${report.restoredPages} sayfa) cihaza indirildi"
                }
                _firestoreSyncState.update {
                    it.copy(
                        isSyncing = false,
                        syncStatusText = "",
                        lastResultText = msg,
                        errorMessage = null
                    )
                }
                _toastMessage.tryEmit(msg)
            }.onFailure { err ->
                val friendly = friendlyFirestoreErrorMessage(err)
                _firestoreSyncState.update {
                    it.copy(
                        isSyncing = false,
                        syncStatusText = "",
                        errorMessage = friendly
                    )
                }
                _toastMessage.tryEmit(friendly)
            }
        }
    }

    fun getLocalDocSyncMapForCurrentUser(): Map<Long, String> {
        val uid = getFirebaseAuth()?.currentUser?.uid ?: return emptyMap()
        val repo = getFirestoreSyncRepo() ?: return emptyMap()
        return repo.getLocalDocSyncMapSnapshot(uid)
    }

    fun pushLocalDocumentToCloud(localDoc: DocumentWithPages) {
        val auth = getFirebaseAuth()
        val repo = getFirestoreSyncRepo()
        if (auth == null || repo == null) {
            val msg = FirebaseRuntimeHelper.FIREBASE_NOT_CONFIGURED_CLOUD_MESSAGE
            _firestoreSyncState.update { it.copy(isCloudAvailable = false, errorMessage = msg) }
            _toastMessage.tryEmit(msg)
            return
        }
        val user = auth.currentUser
        if (user == null || user.uid.isBlank()) {
            val msg = "Buluta göndermek için önce Google hesabınızla giriş yapın."
            _firestoreSyncState.update { it.copy(errorMessage = msg) }
            _toastMessage.tryEmit(msg)
            return
        }
        viewModelScope.launch {
            _firestoreSyncState.update {
                it.copy(
                    isSyncing = true,
                    syncStatusText = "\"${localDoc.document.title}\" buluta gönderiliyor…",
                    errorMessage = null
                )
            }
            val allFolders = withContext(Dispatchers.IO) { repository.getAllFoldersOnce() }
            val result = repo.syncUpToFirestore(user.uid, listOf(localDoc), allFolders)
            result.onSuccess { report ->
                val msg = "\"${localDoc.document.title}\" (${report.syncedPages} sayfa) buluta gönderildi"
                _firestoreSyncState.update {
                    it.copy(
                        isSyncing = false,
                        syncStatusText = "",
                        lastResultText = msg,
                        errorMessage = null
                    )
                }
                _toastMessage.tryEmit(msg)
            }.onFailure { err ->
                val friendly = friendlyFirestoreErrorMessage(err)
                _firestoreSyncState.update {
                    it.copy(
                        isSyncing = false,
                        syncStatusText = "",
                        errorMessage = friendly
                    )
                }
                _toastMessage.tryEmit(friendly)
            }
        }
    }

    fun deleteCloudFirestoreDocument(docSyncId: String) {
        val repo = getFirestoreSyncRepo() ?: return
        val user = getFirebaseAuth()?.currentUser ?: return
        viewModelScope.launch {
            _firestoreSyncState.update {
                it.copy(
                    isSyncing = true,
                    syncStatusText = "Bulut kaydı siliniyor…",
                    errorMessage = null
                )
            }
            val result = repo.deleteCloudDocument(user.uid, docSyncId)
            result.onSuccess {
                _firestoreSyncState.update {
                    it.copy(
                        isSyncing = false,
                        syncStatusText = "",
                        lastResultText = "Belge Firestore bulutundan kaldırıldı"
                    )
                }
                _toastMessage.tryEmit("Bulut belgesi silindi")
            }.onFailure { err ->
                val friendly = friendlyFirestoreErrorMessage(err)
                _firestoreSyncState.update {
                    it.copy(
                        isSyncing = false,
                        syncStatusText = "",
                        errorMessage = friendly
                    )
                }
                _toastMessage.tryEmit(friendly)
            }
        }
    }

    fun updateCloudDocumentTags(docSyncId: String, tags: List<String>) {
        val repo = getFirestoreSyncRepo() ?: run {
            _toastMessage.tryEmit(FirebaseRuntimeHelper.FIREBASE_NOT_CONFIGURED_CLOUD_MESSAGE)
            return
        }
        val user = getFirebaseAuth()?.currentUser
        if (user == null || user.uid.isBlank()) {
            _toastMessage.tryEmit("Etiket güncellemek için Google hesabınızla giriş yapın")
            return
        }
        viewModelScope.launch {
            _firestoreSyncState.update {
                it.copy(
                    isSyncing = true,
                    syncStatusText = "Bulut etiketleri güncelleniyor…",
                    errorMessage = null
                )
            }
            val result = repo.updateCloudDocumentTags(
                userId = user.uid,
                docSyncId = docSyncId,
                tags = tags,
                repository = repository
            )
            result.onSuccess { savedTags ->
                val msg = if (savedTags.isEmpty()) {
                    "Belgenin bulut etiketleri temizlendi"
                } else {
                    "Bulut etiketleri güncellendi (${savedTags.size})"
                }
                _firestoreSyncState.update {
                    it.copy(
                        isSyncing = false,
                        syncStatusText = "",
                        lastResultText = msg,
                        errorMessage = null
                    )
                }
                _toastMessage.tryEmit(msg)
            }.onFailure { err ->
                val friendly = friendlyFirestoreErrorMessage(err)
                _firestoreSyncState.update {
                    it.copy(
                        isSyncing = false,
                        syncStatusText = "",
                        errorMessage = friendly
                    )
                }
                _toastMessage.tryEmit(friendly)
            }
        }
    }

    fun batchUpdateCloudDocumentTags(
        docSyncIds: List<String>,
        tags: List<String>,
        replaceExisting: Boolean
    ) {
        val repo = getFirestoreSyncRepo() ?: return
        val user = getFirebaseAuth()?.currentUser
        if (user == null || user.uid.isBlank() || docSyncIds.isEmpty()) return
        viewModelScope.launch {
            _firestoreSyncState.update {
                it.copy(
                    isSyncing = true,
                    syncStatusText = "${docSyncIds.size} belgenin etiketleri güncelleniyor…",
                    errorMessage = null
                )
            }
            val result = repo.batchUpdateCloudDocumentTags(
                userId = user.uid,
                docSyncIds = docSyncIds,
                tags = tags,
                replaceExisting = replaceExisting,
                repository = repository
            )
            result.onSuccess { updatedCount ->
                val msg = "$updatedCount bulut belgesinin etiketleri güncellendi"
                _firestoreSyncState.update {
                    it.copy(
                        isSyncing = false,
                        syncStatusText = "",
                        lastResultText = msg,
                        errorMessage = null
                    )
                }
                _toastMessage.tryEmit(msg)
            }.onFailure { err ->
                val friendly = friendlyFirestoreErrorMessage(err)
                _firestoreSyncState.update {
                    it.copy(
                        isSyncing = false,
                        syncStatusText = "",
                        errorMessage = friendly
                    )
                }
                _toastMessage.tryEmit(friendly)
            }
        }
    }

    fun batchRestoreCloudDocuments(docSyncIds: List<String>) {
        val repo = getFirestoreSyncRepo() ?: return
        val user = getFirebaseAuth()?.currentUser
        if (user == null || user.uid.isBlank() || docSyncIds.isEmpty()) return
        viewModelScope.launch {
            _firestoreSyncState.update {
                it.copy(
                    isSyncing = true,
                    syncStatusText = "${docSyncIds.size} seçili belge cihaza indiriliyor…",
                    errorMessage = null
                )
            }
            val result = repo.batchRestoreCloudDocuments(
                userId = user.uid,
                docSyncIds = docSyncIds,
                repository = repository
            )
            result.onSuccess { report ->
                refreshStorageStats()
                refreshHomeWidget()
                val msg = "${report.restoredDocuments} yeni, ${report.updatedDocuments} güncellenen belge (${report.restoredPages} sayfa) indirildi"
                _firestoreSyncState.update {
                    it.copy(
                        isSyncing = false,
                        syncStatusText = "",
                        lastResultText = msg,
                        errorMessage = null
                    )
                }
                _toastMessage.tryEmit(msg)
            }.onFailure { err ->
                val friendly = friendlyFirestoreErrorMessage(err)
                _firestoreSyncState.update {
                    it.copy(
                        isSyncing = false,
                        syncStatusText = "",
                        errorMessage = friendly
                    )
                }
                _toastMessage.tryEmit(friendly)
            }
        }
    }

    fun batchDeleteCloudDocuments(docSyncIds: List<String>) {
        val repo = getFirestoreSyncRepo() ?: return
        val user = getFirebaseAuth()?.currentUser
        if (user == null || user.uid.isBlank() || docSyncIds.isEmpty()) return
        viewModelScope.launch {
            _firestoreSyncState.update {
                it.copy(
                    isSyncing = true,
                    syncStatusText = "${docSyncIds.size} belge buluttan siliniyor…",
                    errorMessage = null
                )
            }
            val result = repo.batchDeleteCloudDocuments(user.uid, docSyncIds)
            result.onSuccess { deletedCount ->
                val msg = "$deletedCount belge Firestore bulutundan silindi"
                _firestoreSyncState.update {
                    it.copy(
                        isSyncing = false,
                        syncStatusText = "",
                        lastResultText = msg,
                        errorMessage = null
                    )
                }
                _toastMessage.tryEmit(msg)
            }.onFailure { err ->
                val friendly = friendlyFirestoreErrorMessage(err)
                _firestoreSyncState.update {
                    it.copy(
                        isSyncing = false,
                        syncStatusText = "",
                        errorMessage = friendly
                    )
                }
                _toastMessage.tryEmit(friendly)
            }
        }
    }

    private fun triggerAutoFirestoreSyncIfEnabled() {
        val currentSettings = settings.value
        val uid = getFirebaseAuth()?.currentUser?.uid
        if (!currentSettings.autoFirestoreSyncOnSave || uid.isNullOrBlank()) return
        autoFirestoreSyncJob?.cancel()
        autoFirestoreSyncJob = viewModelScope.launch {
            delay(1200L)
            syncDocumentsToFirestore(silent = true)
        }
    }

    override fun onCleared() {
        if (isAuthListenerAttached) {
            runCatching { FirebaseRuntimeHelper.safeFirebaseAuthOrNull()?.removeAuthStateListener(firebaseAuthStateListener) }
            isAuthListenerAttached = false
        }
        stopCloudObserversSync()
        autoFirestoreSyncJob?.cancel()
        meetingAudioRecorder.stopAndDiscardIfActive()
        super.onCleared()
    }
}

private data class QuadrupleForBudget<A, B, C, D>(
    val first: A,
    val second: B,
    val third: C,
    val fourth: D
)

