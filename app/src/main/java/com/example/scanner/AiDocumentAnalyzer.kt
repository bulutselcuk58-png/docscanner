package com.example.scanner

import android.graphics.Bitmap
import android.util.Log
import com.example.core.FirebaseRuntimeHelper
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.ImagePart
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ResponseModality
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "AiDocumentAnalyzer"
private const val PRIMARY_MODEL = "gemini-4-hydrogen"
private const val FALLBACK_MODEL = "gemini-3.5-flash-lite"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded"
)

sealed interface AiCornerOutcome {
    data class Success(val analysis: AiCornerAnalysis) : AiCornerOutcome
    data class Error(val message: String) : AiCornerOutcome
}

sealed interface AiSummaryOutcome {
    data class Success(val summary: AiDocumentSummary) : AiSummaryOutcome
    data class Error(val message: String) : AiSummaryOutcome
}

sealed interface AiOcrOutcome {
    data class Success(val result: AiOcrResult) : AiOcrOutcome
    data class Error(val message: String) : AiOcrOutcome
}

sealed interface AiTextOutcome {
    data class Success(val text: String) : AiTextOutcome
    data class Error(val message: String) : AiTextOutcome
}

sealed interface AiReceiptOutcome {
    data class Success(val data: AiReceiptData) : AiReceiptOutcome
    data class Error(val message: String) : AiReceiptOutcome
}

sealed interface AiBusinessCardOutcome {
    data class Success(val data: AiBusinessCardData) : AiBusinessCardOutcome
    data class Error(val message: String) : AiBusinessCardOutcome
}

sealed interface AiMetadataOutcome {
    data class Success(val suggestion: AiMetadataSuggestion) : AiMetadataOutcome
    data class Error(val message: String) : AiMetadataOutcome
}

sealed interface AiImageCleanupOutcome {
    data class Success(val bitmap: Bitmap) : AiImageCleanupOutcome
    data class Error(val message: String) : AiImageCleanupOutcome
}

sealed interface AiTableOutcome {
    data class Success(val table: AiExtractedTable) : AiTableOutcome
    data class Error(val message: String) : AiTableOutcome
}

sealed interface AiPiiOutcome {
    data class Success(val items: List<DetectedPiiItem>) : AiPiiOutcome
    data class Error(val message: String) : AiPiiOutcome
}

sealed interface AiContractOutcome {
    data class Success(val analysis: AiContractAnalysis) : AiContractOutcome
    data class Error(val message: String) : AiContractOutcome
}

sealed interface AiContractRevisionOutcome {
    data class Success(val draft: AiContractRevisionDraft) : AiContractRevisionOutcome
    data class Error(val message: String) : AiContractRevisionOutcome
}

sealed interface AiSearchableOcrOutcome {
    data class Success(val pageOcr: AiSearchablePageOcr) : AiSearchableOcrOutcome
    data class Error(val message: String) : AiSearchableOcrOutcome
}

sealed interface AiReplyDraftOutcome {
    data class Success(val draft: AiReplyDraft) : AiReplyDraftOutcome
    data class Error(val message: String) : AiReplyDraftOutcome
}

sealed interface AiHandwritingOutcome {
    data class Success(val result: AiHandwritingResult) : AiHandwritingOutcome
    data class Error(val message: String) : AiHandwritingOutcome
}

sealed interface AiHandwritingTasksOutcome {
    data class Success(val tasks: List<HandwritingTaskItem>) : AiHandwritingTasksOutcome
    data class Error(val message: String) : AiHandwritingTasksOutcome
}

sealed interface AiHandwritingSummaryOutcome {
    data class Success(val result: HandwritingSummaryResult) : AiHandwritingSummaryOutcome
    data class Error(val message: String) : AiHandwritingSummaryOutcome
}

sealed interface AiDeadlineOutcome {
    data class Success(val analysis: AiDeadlineAnalysis) : AiDeadlineOutcome
    data class Error(val message: String) : AiDeadlineOutcome
}

sealed interface AiCompareOutcome {
    data class Success(val result: AiDocumentCompareResult) : AiCompareOutcome
    data class Error(val message: String) : AiCompareOutcome
}

sealed interface AiStudyPackOutcome {
    data class Success(val pack: AiStudyPackResult) : AiStudyPackOutcome
    data class Error(val message: String) : AiStudyPackOutcome
}

sealed interface AiPlainLanguageOutcome {
    data class Success(val result: AiPlainLanguageResult) : AiPlainLanguageOutcome
    data class Error(val message: String) : AiPlainLanguageOutcome
}

sealed interface AiPlainExamplesOutcome {
    data class Success(val items: List<PlainLanguageExampleItem>) : AiPlainExamplesOutcome
    data class Error(val message: String) : AiPlainExamplesOutcome
}

sealed interface AiAudioSummaryOutcome {
    data class Success(val result: AiAudioSummaryResult) : AiAudioSummaryOutcome
    data class Error(val message: String) : AiAudioSummaryOutcome
}

sealed interface AiChecklistExtractOutcome {
    data class Success(val items: List<String>) : AiChecklistExtractOutcome
    data class Error(val message: String) : AiChecklistExtractOutcome
}

sealed interface AiKeyEntitiesOutcome {
    data class Success(val result: AiKeyEntitiesResult) : AiKeyEntitiesOutcome
    data class Error(val message: String) : AiKeyEntitiesOutcome
}

sealed interface AiQuickMessageOutcome {
    data class Success(val result: AiQuickMessageResult) : AiQuickMessageOutcome
    data class Error(val message: String) : AiQuickMessageOutcome
}

sealed interface AiMeetingMinutesOutcome {
    data class Success(val result: AiMeetingMinutesResult) : AiMeetingMinutesOutcome
    data class Error(val message: String) : AiMeetingMinutesOutcome
}

sealed interface AiWarrantyGuideOutcome {
    data class Success(val result: AiWarrantyGuideResult) : AiWarrantyGuideOutcome
    data class Error(val message: String) : AiWarrantyGuideOutcome
}

sealed interface AiPresentationOutcome {
    data class Success(val result: AiPresentationResult) : AiPresentationOutcome
    data class Error(val message: String) : AiPresentationOutcome
}

sealed interface AiMultiDocBriefingOutcome {
    data class Success(val result: AiMultiDocBriefingResult) : AiMultiDocBriefingOutcome
    data class Error(val message: String) : AiMultiDocBriefingOutcome
}

sealed interface AiFormExtractOutcome {
    data class Success(val result: AiFormExtractResult) : AiFormExtractOutcome
    data class Error(val message: String) : AiFormExtractOutcome
}

sealed interface AiFormValidationOutcome {
    data class Success(val result: AiFormValidationResult) : AiFormValidationOutcome
    data class Error(val message: String) : AiFormValidationOutcome
}

sealed interface AiBilingualOutcome {
    data class Success(val result: AiBilingualTranslateResult) : AiBilingualOutcome
    data class Error(val message: String) : AiBilingualOutcome
}

sealed interface AiBilingualStudyOutcome {
    data class Success(val result: AiBilingualStudyResult) : AiBilingualStudyOutcome
    data class Error(val message: String) : AiBilingualStudyOutcome
}

sealed interface AiAnomalyScanOutcome {
    data class Success(val result: AiAnomalyScanResult) : AiAnomalyScanOutcome
    data class Error(val message: String) : AiAnomalyScanOutcome
}

sealed interface AiBudgetAnalysisOutcome {
    data class Success(val result: AiBudgetAnalysisResult) : AiBudgetAnalysisOutcome
    data class Error(val message: String) : AiBudgetAnalysisOutcome
}

data class AiOrganizeDocInput(
    val documentId: Long,
    val currentTitle: String,
    val currentCategoryKey: String,
    val ocrSnippet: String,
    val currentTags: List<String>,
    val coverBitmap: Bitmap? = null
)

sealed interface AiBatchOrganizeOutcome {
    data class Success(val suggestions: List<AiOrganizeSuggestion>) : AiBatchOrganizeOutcome
    data class Error(val message: String) : AiBatchOrganizeOutcome
}

data class ArchiveDocContext(
    val documentId: Long,
    val title: String,
    val categoryLabel: String,
    val dateLabel: String,
    val tags: List<String>,
    val ocrText: String
)

data class ArchiveAssistantReply(
    val answerText: String,
    val citedIds: List<Long>
)

sealed interface AiArchiveAskOutcome {
    data class Success(val reply: ArchiveAssistantReply) : AiArchiveAskOutcome
    data class Error(val message: String) : AiArchiveAskOutcome
}



/**
 * Firebase AI Logic multimodal document analyzer.
 * Detects exact document corner coordinates (normalized 0..1000) for automatic perspective
 * correction, suggests concise Turkish document titles & categories, and extracts structured summaries.
 */
class AiDocumentAnalyzer {

    private val cornerSchema = Schema.obj(
        properties = mapOf(
            "documentDetected" to Schema.boolean(description = "True if a clear document, receipt, card, or page is visible"),
            "confidence" to Schema.integer(description = "Detection confidence from 0 to 100"),
            "topLeftX" to Schema.integer(description = "Top-left corner X coordinate normalized 0..1000"),
            "topLeftY" to Schema.integer(description = "Top-left corner Y coordinate normalized 0..1000"),
            "topRightX" to Schema.integer(description = "Top-right corner X coordinate normalized 0..1000"),
            "topRightY" to Schema.integer(description = "Top-right corner Y coordinate normalized 0..1000"),
            "bottomRightX" to Schema.integer(description = "Bottom-right corner X coordinate normalized 0..1000"),
            "bottomRightY" to Schema.integer(description = "Bottom-right corner Y coordinate normalized 0..1000"),
            "bottomLeftX" to Schema.integer(description = "Bottom-left corner X coordinate normalized 0..1000"),
            "bottomLeftY" to Schema.integer(description = "Bottom-left corner Y coordinate normalized 0..1000"),
            "suggestedTitle" to Schema.string(description = "Short descriptive Turkish title (2-4 words) for the document"),
            "suggestedCategory" to Schema.enumeration(
                values = listOf("INVOICE", "CONTRACT", "ID", "NOTES", "REPORT", "OTHER"),
                description = "Document category code"
            ),
            "note" to Schema.string(description = "Short Turkish status note about lighting or perspective")
        )
    )

    private val summarySchema = Schema.obj(
        properties = mapOf(
            "title" to Schema.string(description = "Suggested concise Turkish title"),
            "summary" to Schema.string(description = "Concise Turkish summary of the document in 2-3 sentences"),
            "keyPoints" to Schema.array(
                items = Schema.string(),
                description = "Up to 5 short important points extracted from the document in Turkish"
            ),
            "detectedDate" to Schema.string(description = "Primary date visible on the document or empty string"),
            "detectedAmount" to Schema.string(description = "Total amount/currency if invoice or receipt, else empty string")
        )
    )

    private fun cornerModelConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = cornerSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private fun summaryModelConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = summarySchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryCornerModel by lazy {
        Firebase.ai.generativeModel(
            modelName = PRIMARY_MODEL,
            generationConfig = cornerModelConfig(ThinkingLevel.LOW)
        )
    }

    private val fallbackCornerModel by lazy {
        Firebase.ai.generativeModel(
            modelName = FALLBACK_MODEL,
            generationConfig = cornerModelConfig(ThinkingLevel.MINIMAL)
        )
    }

    private val primarySummaryModel by lazy {
        Firebase.ai.generativeModel(
            modelName = PRIMARY_MODEL,
            generationConfig = summaryModelConfig(ThinkingLevel.LOW)
        )
    }

    private val fallbackSummaryModel by lazy {
        Firebase.ai.generativeModel(
            modelName = FALLBACK_MODEL,
            generationConfig = summaryModelConfig(ThinkingLevel.MINIMAL)
        )
    }

    private val ocrSchema = Schema.obj(
        properties = mapOf(
            "fullText" to Schema.string(description = "Exact full text transcribed from the document preserving paragraph breaks and line structure"),
            "language" to Schema.string(description = "Detected primary language name in Turkish (e.g. Türkçe, İngilizce)"),
            "wordCount" to Schema.integer(description = "Approximate number of words extracted")
        )
    )

    private fun ocrModelConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = ocrSchema
        maxOutputTokens = 8192
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryOcrModel by lazy {
        Firebase.ai.generativeModel(
            modelName = PRIMARY_MODEL,
            generationConfig = ocrModelConfig(ThinkingLevel.LOW)
        )
    }

    private val fallbackOcrModel by lazy {
        Firebase.ai.generativeModel(
            modelName = FALLBACK_MODEL,
            generationConfig = ocrModelConfig(ThinkingLevel.MINIMAL)
        )
    }

    private fun textModelConfig(level: ThinkingLevel) = generationConfig {
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryTextModel by lazy {
        Firebase.ai.generativeModel(
            modelName = PRIMARY_MODEL,
            generationConfig = textModelConfig(ThinkingLevel.LOW)
        )
    }

    private val fallbackTextModel by lazy {
        Firebase.ai.generativeModel(
            modelName = FALLBACK_MODEL,
            generationConfig = textModelConfig(ThinkingLevel.MINIMAL)
        )
    }

    private val contractRevisionSchema = Schema.obj(
        properties = mapOf(
            "proposedClause" to Schema.string(description = "Balanced, safer revised Turkish contract clause wording ready to replace the risky clause"),
            "rationale" to Schema.string(description = "Short 1-2 sentence Turkish explanation of why this revision reduces risk"),
            "replyMessage" to Schema.string(description = "Polite, professional Turkish message or email excerpt proposing this change to the counterparty")
        )
    )

    private fun contractRevisionConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = contractRevisionSchema
        maxOutputTokens = 2048
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryContractRevisionModel by lazy {
        Firebase.ai.generativeModel(
            modelName = PRIMARY_MODEL,
            generationConfig = contractRevisionConfig(ThinkingLevel.LOW)
        )
    }

    private val fallbackContractRevisionModel by lazy {
        Firebase.ai.generativeModel(
            modelName = FALLBACK_MODEL,
            generationConfig = contractRevisionConfig(ThinkingLevel.MINIMAL)
        )
    }

    private val receiptSchema = Schema.obj(
        properties = mapOf(
            "merchant" to Schema.string(description = "Store, company, or vendor name visible on the receipt/invoice"),
            "dateText" to Schema.string(description = "Invoice or receipt date formatted as dd.MM.yyyy or empty string"),
            "vatAmount" to Schema.string(description = "Total VAT/KDV amount numeric string (e.g. 42,50) or empty string"),
            "totalAmount" to Schema.string(description = "Grand total amount numeric string (e.g. 255,00) or empty string"),
            "currency" to Schema.string(description = "Currency code such as TL, USD, EUR"),
            "categoryHint" to Schema.enumeration(
                values = listOf("INVOICE", "CONTRACT", "REPORT", "OTHER"),
                description = "Document category hint"
            )
        )
    )

    private fun receiptModelConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = receiptSchema
        maxOutputTokens = 2048
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryReceiptModel by lazy {
        Firebase.ai.generativeModel(
            modelName = PRIMARY_MODEL,
            generationConfig = receiptModelConfig(ThinkingLevel.LOW)
        )
    }

    private val fallbackReceiptModel by lazy {
        Firebase.ai.generativeModel(
            modelName = FALLBACK_MODEL,
            generationConfig = receiptModelConfig(ThinkingLevel.MINIMAL)
        )
    }

    private val businessCardSchema = Schema.obj(
        properties = mapOf(
            "fullName" to Schema.string(description = "Full name of the person on the business card"),
            "company" to Schema.string(description = "Company or organization name"),
            "jobTitle" to Schema.string(description = "Job title or role"),
            "phone" to Schema.string(description = "Primary phone or mobile number"),
            "secondaryPhone" to Schema.string(description = "Secondary phone/landline/fax number or empty string"),
            "email" to Schema.string(description = "Email address or empty string"),
            "website" to Schema.string(description = "Website URL or empty string"),
            "address" to Schema.string(description = "Street/city address or empty string")
        )
    )

    private fun businessCardModelConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = businessCardSchema
        maxOutputTokens = 2048
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryBusinessCardModel by lazy {
        Firebase.ai.generativeModel(
            modelName = PRIMARY_MODEL,
            generationConfig = businessCardModelConfig(ThinkingLevel.LOW)
        )
    }

    private val fallbackBusinessCardModel by lazy {
        Firebase.ai.generativeModel(
            modelName = FALLBACK_MODEL,
            generationConfig = businessCardModelConfig(ThinkingLevel.MINIMAL)
        )
    }

    private val metadataSchema = Schema.obj(
        properties = mapOf(
            "title" to Schema.string(description = "Concise descriptive Turkish title for the document (2-5 words)"),
            "category" to Schema.enumeration(
                values = listOf("INVOICE", "CONTRACT", "ID", "NOTES", "REPORT", "OTHER"),
                description = "Best matching document category code"
            ),
            "tags" to Schema.array(
                items = Schema.string(),
                description = "2 to 4 short Turkish tags summarizing vendor, topic, or type (1-2 words each)"
            )
        )
    )

    private fun metadataModelConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = metadataSchema
        maxOutputTokens = 1024
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryMetadataModel by lazy {
        Firebase.ai.generativeModel(
            modelName = PRIMARY_MODEL,
            generationConfig = metadataModelConfig(ThinkingLevel.LOW)
        )
    }

    private val fallbackMetadataModel by lazy {
        Firebase.ai.generativeModel(
            modelName = FALLBACK_MODEL,
            generationConfig = metadataModelConfig(ThinkingLevel.MINIMAL)
        )
    }

    private val imageCleanupModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-nano-banana-2.1",
            generationConfig = generationConfig {
                responseModalities = listOf(ResponseModality.IMAGE)
            }
        )
    }

    private val tableSchema = Schema.obj(
        properties = mapOf(
            "tableTitle" to Schema.string(description = "Short descriptive Turkish title for the extracted table (2-5 words)"),
            "headers" to Schema.array(
                items = Schema.string(),
                description = "Column header labels in order from left to right"
            ),
            "rows" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "cells" to Schema.array(
                            items = Schema.string(),
                            description = "Cell values for this row matching the headers column count"
                        )
                    )
                ),
                description = "Data rows of the table in top-to-bottom order"
            ),
            "note" to Schema.string(description = "Short Turkish note if there are totals or multiple tables merged")
        )
    )

    private fun tableModelConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = tableSchema
        maxOutputTokens = 8192
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryTableModel by lazy {
        Firebase.ai.generativeModel(
            modelName = PRIMARY_MODEL,
            generationConfig = tableModelConfig(ThinkingLevel.LOW)
        )
    }

    private val fallbackTableModel by lazy {
        Firebase.ai.generativeModel(
            modelName = FALLBACK_MODEL,
            generationConfig = tableModelConfig(ThinkingLevel.MINIMAL)
        )
    }

    private val piiSchema = Schema.obj(
        properties = mapOf(
            "items" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "category" to Schema.enumeration(
                            values = listOf("TC_KIMLIK", "IBAN", "PHONE", "CARD_NO", "TAX_NO", "EMAIL", "ADDRESS", "LICENSE_PLATE", "BIRTH_DATE", "PERSON_NAME", "SIGNATURE", "OTHER"),
                            description = "Type of sensitive personal or financial identifier detected"
                        ),
                        "maskedPreview" to Schema.string(
                            description = "Masked short label preserving first 2 and last 2 characters, e.g. 12***90 or TR45***12"
                        ),
                        "left" to Schema.integer(description = "Left edge X coordinate normalized 0..1000"),
                        "top" to Schema.integer(description = "Top edge Y coordinate normalized 0..1000"),
                        "right" to Schema.integer(description = "Right edge X coordinate normalized 0..1000"),
                        "bottom" to Schema.integer(description = "Bottom edge Y coordinate normalized 0..1000")
                    )
                ),
                description = "All sensitive identifiers found on the document page"
            )
        )
    )

    private fun piiModelConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = piiSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryPiiModel by lazy {
        Firebase.ai.generativeModel(
            modelName = PRIMARY_MODEL,
            generationConfig = piiModelConfig(ThinkingLevel.LOW)
        )
    }

    private val fallbackPiiModel by lazy {
        Firebase.ai.generativeModel(
            modelName = FALLBACK_MODEL,
            generationConfig = piiModelConfig(ThinkingLevel.MINIMAL)
        )
    }

    private val contractSchema = Schema.obj(
        properties = mapOf(
            "contractType" to Schema.string(description = "Contract or commitment document type in Turkish, e.g. Kira Sözleşmesi, Abonelik Taahhütnamesi"),
            "overallRisk" to Schema.enumeration(
                values = listOf("LOW", "MEDIUM", "HIGH"),
                description = "Overall risk rating for the signer"
            ),
            "riskScore" to Schema.integer(description = "Risk score from 0 (safe) to 100 (high risk)"),
            "summary" to Schema.string(description = "Concise 2-3 sentence Turkish overview of key risks and terms"),
            "keyObligations" to Schema.array(
                items = Schema.string(),
                description = "Up to 5 concrete Turkish bullet points covering payment obligations, duration, notice periods, or penalties"
            ),
            "riskyClauses" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "title" to Schema.string(description = "Short Turkish clause title"),
                        "severity" to Schema.enumeration(
                            values = listOf("CRITICAL", "WARNING", "INFO"),
                            description = "Severity of this clause"
                        ),
                        "excerpt" to Schema.string(description = "Short relevant quote or paraphrase from the document"),
                        "explanation" to Schema.string(description = "Plain-language Turkish explanation of why this clause matters"),
                        "recommendation" to Schema.string(description = "Practical Turkish recommendation or negotiation tip")
                    )
                ),
                description = "Up to 8 notable or risky clauses ordered from highest severity to lowest"
            ),
            "questionsBeforeSigning" to Schema.array(
                items = Schema.string(),
                description = "Up to 4 short Turkish questions or checks to verify before signing"
            )
        )
    )

    private fun contractModelConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = contractSchema
        maxOutputTokens = 8192
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryContractModel by lazy {
        Firebase.ai.generativeModel(
            modelName = PRIMARY_MODEL,
            generationConfig = contractModelConfig(ThinkingLevel.LOW)
        )
    }

    private val fallbackContractModel by lazy {
        Firebase.ai.generativeModel(
            modelName = FALLBACK_MODEL,
            generationConfig = contractModelConfig(ThinkingLevel.MINIMAL)
        )
    }

    private val searchableOcrSchema = Schema.obj(
        properties = mapOf(
            "fullText" to Schema.string(description = "Full readable document text transcribed accurately line by line"),
            "blocks" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "text" to Schema.string(description = "Line or phrase text exactly as printed on the page"),
                        "left" to Schema.integer(description = "Left edge X coordinate normalized 0..1000"),
                        "top" to Schema.integer(description = "Top edge Y coordinate normalized 0..1000"),
                        "right" to Schema.integer(description = "Right edge X coordinate normalized 0..1000"),
                        "bottom" to Schema.integer(description = "Bottom edge Y coordinate normalized 0..1000")
                    )
                ),
                description = "All readable text lines with their approximate bounding boxes on the page"
            )
        )
    )

    private fun searchableOcrModelConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = searchableOcrSchema
        maxOutputTokens = 8192
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primarySearchableOcrModel by lazy {
        Firebase.ai.generativeModel(
            modelName = PRIMARY_MODEL,
            generationConfig = searchableOcrModelConfig(ThinkingLevel.LOW)
        )
    }

    private val fallbackSearchableOcrModel by lazy {
        Firebase.ai.generativeModel(
            modelName = FALLBACK_MODEL,
            generationConfig = searchableOcrModelConfig(ThinkingLevel.MINIMAL)
        )
    }

    private val replyDraftSchema = Schema.obj(
        properties = mapOf(
            "subject" to Schema.string(description = "Concise Turkish subject or petition heading"),
            "recipientSuggestion" to Schema.string(description = "Suggested recipient institution, authority, or person in Turkish"),
            "draftBody" to Schema.string(description = "Complete ready-to-send Turkish formal reply or petition body with paragraph breaks and placeholders like [Ad Soyad]"),
            "attachmentsChecklist" to Schema.array(
                items = Schema.string(),
                description = "Up to 4 recommended supporting documents to attach in Turkish"
            ),
            "tips" to Schema.string(description = "Short 1-2 sentence practical Turkish guidance before sending")
        )
    )

    private fun replyDraftModelConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = replyDraftSchema
        maxOutputTokens = 8192
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryReplyDraftModel by lazy {
        Firebase.ai.generativeModel(
            modelName = PRIMARY_MODEL,
            generationConfig = replyDraftModelConfig(ThinkingLevel.LOW)
        )
    }

    private val fallbackReplyDraftModel by lazy {
        Firebase.ai.generativeModel(
            modelName = FALLBACK_MODEL,
            generationConfig = replyDraftModelConfig(ThinkingLevel.MINIMAL)
        )
    }

    private val handwritingSchema = Schema.obj(
        properties = mapOf(
            "title" to Schema.string(description = "Short descriptive Turkish title for the handwritten note"),
            "cleanText" to Schema.string(description = "Accurately transcribed, cleaned digital text preserving original language, paragraphs, lists, and Turkish diacritics"),
            "bulletPoints" to Schema.array(
                items = Schema.string(),
                description = "Up to 6 key takeaways, tasks, or bullet points extracted from the note"
            ),
            "uncertainWords" to Schema.array(
                items = Schema.string(),
                description = "Words or short phrases whose handwriting was hard to read and should be verified by the user"
            ),
            "readabilityNote" to Schema.string(description = "Brief 1 sentence Turkish note about handwriting legibility")
        )
    )

    private fun handwritingModelConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = handwritingSchema
        maxOutputTokens = 8192
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryHandwritingModel by lazy {
        Firebase.ai.generativeModel(
            modelName = PRIMARY_MODEL,
            generationConfig = handwritingModelConfig(ThinkingLevel.LOW)
        )
    }

    private val fallbackHandwritingModel by lazy {
        Firebase.ai.generativeModel(
            modelName = FALLBACK_MODEL,
            generationConfig = handwritingModelConfig(ThinkingLevel.MINIMAL)
        )
    }

    private val deadlineSchema = Schema.obj(
        properties = mapOf(
            "documentSummary" to Schema.string(description = "Brief 1-sentence Turkish summary of what the document is"),
            "detectedCategoryHint" to Schema.string(description = "Short Turkish category hint like Pasaport, Sigorta, Garanti, Fatura, Sozlesme, Randevu"),
            "events" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "title" to Schema.string(description = "Clear concise Turkish calendar event title"),
                        "eventType" to Schema.string(description = "One of: EXPIRY, RENEWAL, PAYMENT, APPOINTMENT, NOTICE, OTHER"),
                        "dateIso" to Schema.string(description = "Date formatted strictly as yyyy-MM-dd"),
                        "timeText" to Schema.string(description = "Optional HH:mm time if explicitly present, else empty string"),
                        "notes" to Schema.string(description = "Short Turkish detail or amount/policy number if available"),
                        "suggestedReminderDaysBefore" to Schema.integer(description = "Recommended reminder lead time in days (e.g. 30 for passport/insurance, 3 for bill, 1 for appointment)")
                    )
                ),
                description = "All actionable upcoming or expiry dates found in the document"
            )
        )
    )

    private fun deadlineModelConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = deadlineSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryDeadlineModel by lazy {
        Firebase.ai.generativeModel(
            modelName = PRIMARY_MODEL,
            generationConfig = deadlineModelConfig(ThinkingLevel.LOW)
        )
    }

    private val fallbackDeadlineModel by lazy {
        Firebase.ai.generativeModel(
            modelName = FALLBACK_MODEL,
            generationConfig = deadlineModelConfig(ThinkingLevel.MINIMAL)
        )
    }

    private val handwritingTasksSchema = Schema.obj(
        properties = mapOf(
            "tasks" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "title" to Schema.string(description = "Actionable, concise Turkish task or event title"),
                        "dueDateIso" to Schema.string(description = "Optional yyyy-MM-dd date if explicitly mentioned or clearly implied, else empty string"),
                        "timeText" to Schema.string(description = "Optional HH:mm time if mentioned, else empty string"),
                        "priority" to Schema.string(description = "One of: HIGH, MEDIUM, NORMAL"),
                        "notes" to Schema.string(description = "Short Turkish context, person name, location, or amount")
                    )
                ),
                description = "Extracted actionable tasks and calendar items from handwritten or typed notes"
            )
        )
    )

    private fun handwritingTasksModelConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = handwritingTasksSchema
        maxOutputTokens = 3072
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryHandwritingTasksModel by lazy {
        Firebase.ai.generativeModel(
            modelName = PRIMARY_MODEL,
            generationConfig = handwritingTasksModelConfig(ThinkingLevel.LOW)
        )
    }

    private val fallbackHandwritingTasksModel by lazy {
        Firebase.ai.generativeModel(
            modelName = FALLBACK_MODEL,
            generationConfig = handwritingTasksModelConfig(ThinkingLevel.MINIMAL)
        )
    }

    private val handwritingSummarySchema = Schema.obj(
        properties = mapOf(
            "headline" to Schema.string(description = "Clean short Turkish headline summarizing the handwritten notes"),
            "executiveSummary" to Schema.string(description = "Structured, clear 2-4 sentence Turkish summary turning messy notes into polished prose"),
            "keyTakeaways" to Schema.array(
                items = Schema.string(description = "Concise key insight or decision in Turkish"),
                description = "3 to 6 key takeaways"
            ),
            "checklistItems" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "text" to Schema.string(description = "Concrete checkable action item in Turkish"),
                        "group" to Schema.string(description = "Short topic/category label such as Acil, Takip, Hazırlık, or Alışveriş")
                    )
                ),
                description = "Actionable checklist extracted from the notes (up to 12 items)"
            )
        )
    )

    private fun handwritingSummaryModelConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = handwritingSummarySchema
        maxOutputTokens = 3072
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryHandwritingSummaryModel by lazy {
        Firebase.ai.generativeModel(
            modelName = PRIMARY_MODEL,
            generationConfig = handwritingSummaryModelConfig(ThinkingLevel.LOW)
        )
    }

    private val fallbackHandwritingSummaryModel by lazy {
        Firebase.ai.generativeModel(
            modelName = FALLBACK_MODEL,
            generationConfig = handwritingSummaryModelConfig(ThinkingLevel.MINIMAL)
        )
    }

    private val compareSchema = Schema.obj(
        properties = mapOf(
            "summary" to Schema.string(description = "Concise 2-sentence Turkish summary of the overall differences between Document A and Document B"),
            "similarityScore" to Schema.integer(description = "Estimated content similarity percentage from 0 to 100"),
            "riskAssessment" to Schema.string(description = "Short Turkish note on legal, financial, or practical risk caused by the changes"),
            "changes" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "sectionTitle" to Schema.string(description = "Clause, heading, or topic name in Turkish"),
                        "changeType" to Schema.string(description = "One of: MODIFIED, ADDED, REMOVED"),
                        "beforeText" to Schema.string(description = "Relevant text or value from Document A (empty if ADDED)"),
                        "afterText" to Schema.string(description = "Relevant text or value from Document B (empty if REMOVED)"),
                        "impactNote" to Schema.string(description = "Short Turkish explanation of why this difference matters"),
                        "importance" to Schema.string(description = "One of: HIGH, MEDIUM, LOW")
                    )
                ),
                description = "List of all meaningful clause, number, date, obligation, or text differences found"
            )
        )
    )

    private fun compareModelConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = compareSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryCompareModel by lazy {
        Firebase.ai.generativeModel(
            modelName = PRIMARY_MODEL,
            generationConfig = compareModelConfig(ThinkingLevel.LOW)
        )
    }

    private val fallbackCompareModel by lazy {
        Firebase.ai.generativeModel(
            modelName = FALLBACK_MODEL,
            generationConfig = compareModelConfig(ThinkingLevel.MINIMAL)
        )
    }

    private val studyPackSchema = Schema.obj(
        properties = mapOf(
            "title" to Schema.string(description = "Short Turkish title for this study pack"),
            "overview" to Schema.string(description = "Concise 2-sentence Turkish summary of the key concepts covered"),
            "flashcards" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "front" to Schema.string(description = "Question, term, or prompt on the front of the flashcard in Turkish"),
                        "back" to Schema.string(description = "Clear concise answer or definition on the back in Turkish"),
                        "topic" to Schema.string(description = "Short topic badge in Turkish")
                    )
                ),
                description = "6 to 10 high-value study flashcards covering the material"
            ),
            "quizQuestions" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "question" to Schema.string(description = "Multiple-choice exam question in Turkish"),
                        "options" to Schema.array(
                            items = Schema.string(description = "Answer option text"),
                            description = "Exactly 4 answer choices"
                        ),
                        "correctIndex" to Schema.integer(description = "Zero-based index (0..3) of the correct option"),
                        "explanation" to Schema.string(description = "Short Turkish explanation of why the answer is correct")
                    )
                ),
                description = "5 multiple-choice quiz questions testing comprehension"
            )
        )
    )

    private fun studyPackModelConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = studyPackSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryStudyPackModel by lazy {
        Firebase.ai.generativeModel(
            modelName = PRIMARY_MODEL,
            generationConfig = studyPackModelConfig(ThinkingLevel.LOW)
        )
    }

    private val fallbackStudyPackModel by lazy {
        Firebase.ai.generativeModel(
            modelName = FALLBACK_MODEL,
            generationConfig = studyPackModelConfig(ThinkingLevel.MINIMAL)
        )
    }

    private val plainLanguageSchema = Schema.obj(
        properties = mapOf(
            "title" to Schema.string(description = "Short clear Turkish title describing what the document is"),
            "plainSummary" to Schema.string(description = "Warm, crystal-clear everyday Turkish explanation without jargon (2-4 short paragraphs)"),
            "keyPoints" to Schema.array(
                items = Schema.string(description = "Simple everyday Turkish bullet point"),
                description = "Most important facts, obligations, warnings, or results in plain Turkish"
            ),
            "glossary" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "term" to Schema.string(description = "Technical, legal, medical, or financial term from the document"),
                        "plainMeaning" to Schema.string(description = "Short plain Turkish explanation anyone can understand")
                    )
                ),
                description = "Up to 10 difficult terms decoded into simple Turkish"
            ),
            "actionSteps" to Schema.array(
                items = Schema.string(description = "Practical next step or question to ask a lawyer/doctor/bank"),
                description = "3 to 5 practical next steps or questions to ask"
            )
        )
    )

    private fun plainLanguageModelConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = plainLanguageSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryPlainLanguageModel by lazy {
        Firebase.ai.generativeModel(
            modelName = PRIMARY_MODEL,
            generationConfig = plainLanguageModelConfig(ThinkingLevel.LOW)
        )
    }

    private val fallbackPlainLanguageModel by lazy {
        Firebase.ai.generativeModel(
            modelName = FALLBACK_MODEL,
            generationConfig = plainLanguageModelConfig(ThinkingLevel.MINIMAL)
        )
    }

    private val plainExamplesSchema = Schema.obj(
        properties = mapOf(
            "examples" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "excerptOrClause" to Schema.string(description = "Risky, dense, or confusing passage/term from the document in Turkish"),
                        "whatItMeans" to Schema.string(description = "Direct everyday Turkish explanation of what this means for the reader"),
                        "realLifeExample" to Schema.string(description = "Concrete realistic daily-life scenario in Turkish (e.g. with simple numbers, dates, or 'Örneğin...')"),
                        "watchOutNote" to Schema.string(description = "Short practical warning or question to double-check in Turkish"),
                        "riskLevel" to Schema.string(description = "YUKSEK, ORTA, or BILGI")
                    )
                ),
                description = "3 to 6 concrete examples clarifying the riskiest or hardest parts of the document"
            )
        )
    )

    private fun plainExamplesModelConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = plainExamplesSchema
        maxOutputTokens = 3072
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryPlainExamplesModel by lazy {
        Firebase.ai.generativeModel(
            modelName = PRIMARY_MODEL,
            generationConfig = plainExamplesModelConfig(ThinkingLevel.LOW)
        )
    }

    private val fallbackPlainExamplesModel by lazy {
        Firebase.ai.generativeModel(
            modelName = FALLBACK_MODEL,
            generationConfig = plainExamplesModelConfig(ThinkingLevel.MINIMAL)
        )
    }

    private val audioSummarySchema = Schema.obj(
        properties = mapOf(
            "title" to Schema.string(description = "Short Turkish title for the spoken summary"),
            "spokenScript" to Schema.string(description = "Natural, warm, conversational Turkish narration script meant to be read aloud by text-to-speech in 30 to 60 seconds, with no markdown symbols, bullets, or asterisks"),
            "highlights" to Schema.array(
                items = Schema.string(description = "Short key takeaway in Turkish"),
                description = "3 to 5 concise takeaways"
            ),
            "estimatedSeconds" to Schema.integer(description = "Estimated speaking duration in seconds")
        )
    )

    private fun audioSummaryModelConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = audioSummarySchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryAudioSummaryModel by lazy {
        Firebase.ai.generativeModel(
            modelName = PRIMARY_MODEL,
            generationConfig = audioSummaryModelConfig(ThinkingLevel.LOW)
        )
    }

    private val fallbackAudioSummaryModel by lazy {
        Firebase.ai.generativeModel(
            modelName = FALLBACK_MODEL,
            generationConfig = audioSummaryModelConfig(ThinkingLevel.MINIMAL)
        )
    }

    private val checklistSchema = Schema.obj(
        properties = mapOf(
            "items" to Schema.array(
                items = Schema.string(description = "Short actionable Turkish to-do item extracted from the document (4-10 words)"),
                description = "3 to 8 concrete actionable tasks the user should complete based on this document"
            )
        )
    )

    private fun checklistModelConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = checklistSchema
        maxOutputTokens = 2048
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryChecklistModel by lazy {
        Firebase.ai.generativeModel(
            modelName = PRIMARY_MODEL,
            generationConfig = checklistModelConfig(ThinkingLevel.LOW)
        )
    }

    private val fallbackChecklistModel by lazy {
        Firebase.ai.generativeModel(
            modelName = FALLBACK_MODEL,
            generationConfig = checklistModelConfig(ThinkingLevel.MINIMAL)
        )
    }

    private val labeledValueSchema = Schema.obj(
        properties = mapOf(
            "value" to Schema.string(description = "Extracted exact value (date, amount, IBAN, ID/tax number, phone, email, reference code)"),
            "context" to Schema.string(description = "Short Turkish label describing what this value represents, e.g. 'Son Ödeme', 'Toplam Tutar', 'IBAN'")
        )
    )

    private val keyEntitiesSchema = Schema.obj(
        properties = mapOf(
            "title" to Schema.string(description = "Short Turkish document title"),
            "people" to Schema.array(
                items = Schema.string(description = "Person full name"),
                description = "All people mentioned in the document"
            ),
            "organizations" to Schema.array(
                items = Schema.string(description = "Company, institution, bank, or public agency name"),
                description = "All organizations mentioned in the document"
            ),
            "dates" to Schema.array(
                items = labeledValueSchema,
                description = "Important dates with short Turkish context label"
            ),
            "amounts" to Schema.array(
                items = labeledValueSchema,
                description = "Monetary amounts with currency and short Turkish context label"
            ),
            "identifiers" to Schema.array(
                items = labeledValueSchema,
                description = "IBAN, TC/Vergi no, invoice/contract/file number, phone number, or email with label"
            ),
            "locations" to Schema.array(
                items = Schema.string(description = "Address, city, or venue"),
                description = "Key addresses or locations mentioned"
            )
        )
    )

    private fun keyEntitiesModelConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = keyEntitiesSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryKeyEntitiesModel by lazy {
        Firebase.ai.generativeModel(
            modelName = PRIMARY_MODEL,
            generationConfig = keyEntitiesModelConfig(ThinkingLevel.LOW)
        )
    }

    private val fallbackKeyEntitiesModel by lazy {
        Firebase.ai.generativeModel(
            modelName = FALLBACK_MODEL,
            generationConfig = keyEntitiesModelConfig(ThinkingLevel.MINIMAL)
        )
    }

    private val quickMessageSchema = Schema.obj(
        properties = mapOf(
            "subject" to Schema.string(description = "Concise Turkish email subject line, or empty string for WhatsApp/SMS"),
            "messageBody" to Schema.string(description = "Ready-to-send Turkish message summarizing the document with key dates, amounts, and requested actions")
        )
    )

    private fun quickMessageModelConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = quickMessageSchema
        maxOutputTokens = 2048
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryQuickMessageModel by lazy {
        Firebase.ai.generativeModel(
            modelName = PRIMARY_MODEL,
            generationConfig = quickMessageModelConfig(ThinkingLevel.LOW)
        )
    }

    private val fallbackQuickMessageModel by lazy {
        Firebase.ai.generativeModel(
            modelName = FALLBACK_MODEL,
            generationConfig = quickMessageModelConfig(ThinkingLevel.MINIMAL)
        )
    }

    private val meetingMinutesSchema = Schema.obj(
        properties = mapOf(
            "title" to Schema.string(description = "Short Turkish meeting title"),
            "summary" to Schema.string(description = "2-3 sentence executive summary in Turkish"),
            "attendees" to Schema.array(Schema.string(description = "Participant name or role")),
            "decisions" to Schema.array(Schema.string(description = "Concrete decision taken during the meeting in Turkish")),
            "actionItems" to Schema.array(
                Schema.obj(
                    properties = mapOf(
                        "task" to Schema.string(description = "Specific action item in Turkish"),
                        "owner" to Schema.string(description = "Responsible person/team if mentioned, else empty string"),
                        "dueDate" to Schema.string(description = "Due date if mentioned, else empty string")
                    )
                )
            ),
            "nextMeetingDate" to Schema.string(description = "Next meeting date/time if mentioned, else empty string"),
            "durationHint" to Schema.string(description = "Estimated recording or meeting duration if discernible (e.g. '12 dk'), else empty string"),
            "speakerTranscript" to Schema.array(
                Schema.obj(
                    properties = mapOf(
                        "speaker" to Schema.string(description = "Speaker label in Turkish (e.g. 'Konuşmacı 1', or actual name/role if spoken)"),
                        "timestamp" to Schema.string(description = "Timestamp hint if audio is provided (e.g. '00:45'), else empty string"),
                        "statement" to Schema.string(description = "Concise, faithful Turkish summary/quote of what this speaker said")
                    )
                ),
                description = "Speaker-separated chronological breakdown of key statements from audio or dialogue notes"
            )
        )
    )

    private fun meetingMinutesModelConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = meetingMinutesSchema
        maxOutputTokens = 6144
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryMeetingMinutesModel by lazy {
        Firebase.ai.generativeModel(
            modelName = PRIMARY_MODEL,
            generationConfig = meetingMinutesModelConfig(ThinkingLevel.LOW)
        )
    }

    private val fallbackMeetingMinutesModel by lazy {
        Firebase.ai.generativeModel(
            modelName = FALLBACK_MODEL,
            generationConfig = meetingMinutesModelConfig(ThinkingLevel.MINIMAL)
        )
    }

    private val warrantyGuideSchema = Schema.obj(
        properties = mapOf(
            "productName" to Schema.string(description = "Product or service name from the invoice/warranty document"),
            "brandOrSeller" to Schema.string(description = "Brand, seller, or authorized store name"),
            "purchaseDate" to Schema.string(description = "Purchase date if visible, else empty string"),
            "warrantyDuration" to Schema.string(description = "Warranty duration e.g. '2 Yıl' if visible or standard legal hint"),
            "warrantyEndDate" to Schema.string(description = "Estimated or printed warranty expiration date"),
            "serialOrInvoiceNo" to Schema.string(description = "Serial number, IMEI, or invoice number"),
            "returnRights" to Schema.string(description = "Practical Turkish consumer return/withdrawal and defect rights summary"),
            "serviceSteps" to Schema.array(Schema.string(description = "Step-by-step authorized service or warranty claim instructions in Turkish")),
            "coverageExclusions" to Schema.array(Schema.string(description = "Important exclusions or user-error conditions in Turkish")),
            "contactInfo" to Schema.string(description = "Support phone, email, or website from the document"),
            "recommendedAction" to Schema.string(description = "Single clear next-step tip in Turkish")
        )
    )

    private fun warrantyGuideModelConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = warrantyGuideSchema
        maxOutputTokens = 3072
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryWarrantyGuideModel by lazy {
        Firebase.ai.generativeModel(
            modelName = PRIMARY_MODEL,
            generationConfig = warrantyGuideModelConfig(ThinkingLevel.LOW)
        )
    }

    private val fallbackWarrantyGuideModel by lazy {
        Firebase.ai.generativeModel(
            modelName = FALLBACK_MODEL,
            generationConfig = warrantyGuideModelConfig(ThinkingLevel.MINIMAL)
        )
    }

    private val presentationSchema = Schema.obj(
        properties = mapOf(
            "title" to Schema.string(description = "Compelling Turkish presentation deck title"),
            "subtitle" to Schema.string(description = "Brief 1-line Turkish subtitle or context"),
            "targetAudience" to Schema.string(description = "Short Turkish description of intended audience (e.g. Yönetim Kurulu, Müşteri, Ekip)"),
            "estimatedMinutes" to Schema.integer(description = "Estimated presentation duration in minutes"),
            "slides" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "slideNumber" to Schema.integer(description = "1-based slide index"),
                        "heading" to Schema.string(description = "Concise punchy Turkish slide title (3-7 words)"),
                        "bulletPoints" to Schema.array(
                            items = Schema.string(description = "Concise Turkish bullet point (max 14 words)"),
                            description = "3 to 5 clear bullet points for this slide"
                        ),
                        "visualSuggestion" to Schema.string(description = "Short Turkish suggestion for chart, diagram, icon, or visual layout on this slide"),
                        "speakerNotes" to Schema.string(description = "Natural 2-3 sentence Turkish presenter script / talking points for this slide")
                    )
                ),
                description = "Ordered slides forming a complete, logical presentation flow"
            )
        )
    )

    private fun presentationModelConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = presentationSchema
        maxOutputTokens = 6144
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryPresentationModel by lazy {
        Firebase.ai.generativeModel(
            modelName = PRIMARY_MODEL,
            generationConfig = presentationModelConfig(ThinkingLevel.LOW)
        )
    }

    private val fallbackPresentationModel by lazy {
        Firebase.ai.generativeModel(
            modelName = FALLBACK_MODEL,
            generationConfig = presentationModelConfig(ThinkingLevel.MINIMAL)
        )
    }

    private val multiDocBriefingSchema = Schema.obj(
        properties = mapOf(
            "title" to Schema.string(description = "Concise Turkish executive briefing title covering all analyzed documents"),
            "executiveSummary" to Schema.string(description = "Clear 3-4 sentence Turkish executive summary synthesizing all selected documents"),
            "commonThemes" to Schema.array(
                items = Schema.string(),
                description = "Key recurring facts, shared figures, or overarching themes across documents in Turkish"
            ),
            "discrepanciesAndRisks" to Schema.array(
                items = Schema.string(),
                description = "Contradictions, missing info, deadline conflicts, or financial/legal risks found across documents in Turkish"
            ),
            "documentHighlights" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "documentTitle" to Schema.string(description = "Exact or recognizable document title"),
                        "keyTakeaway" to Schema.string(description = "1-2 sentence Turkish summary of this specific document's role and core finding")
                    )
                ),
                description = "One concise highlight entry per provided document"
            ),
            "actionPlan" to Schema.array(
                items = Schema.string(),
                description = "Up to 6 prioritized next steps or decisions recommended for the executive in Turkish"
            )
        )
    )

    private fun multiDocBriefingConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = multiDocBriefingSchema
        maxOutputTokens = 6144
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryMultiDocBriefingModel by lazy {
        Firebase.ai.generativeModel(
            modelName = PRIMARY_MODEL,
            generationConfig = multiDocBriefingConfig(ThinkingLevel.LOW)
        )
    }

    private val fallbackMultiDocBriefingModel by lazy {
        Firebase.ai.generativeModel(
            modelName = FALLBACK_MODEL,
            generationConfig = multiDocBriefingConfig(ThinkingLevel.MINIMAL)
        )
    }

    private val formExtractSchema = Schema.obj(
        properties = mapOf(
            "documentType" to Schema.string(description = "Detected official document or form type in Turkish, e.g. T.C. Kimlik Kartı, Pasaport, Ehliyet, Başvuru Formu"),
            "holderName" to Schema.string(description = "Full name of the document/form holder if visible, else empty string"),
            "identifierNumber" to Schema.string(description = "Primary ID number, T.C. Kimlik No, passport number, license number, or application ref no if visible, else empty string"),
            "issueDate" to Schema.string(description = "Issue or application date if visible, else empty string"),
            "expiryDate" to Schema.string(description = "Valid-until / expiry date if visible, else empty string"),
            "issuingAuthority" to Schema.string(description = "Issuing authority, institution, or municipality if visible, else empty string"),
            "fields" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "label" to Schema.string(description = "Clear Turkish field name, e.g. Doğum Tarihi, Uyruk, Anne Adı, Adres, İmza Durumu"),
                        "value" to Schema.string(description = "Exact extracted field value")
                    )
                ),
                description = "All visible key-value fields extracted accurately from the ID, passport, or form"
            ),
            "summaryNote" to Schema.string(description = "Short 1-2 sentence Turkish note on completeness, missing fields, or validity warning")
        )
    )

    private fun formExtractModelConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = formExtractSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryFormExtractModel by lazy {
        Firebase.ai.generativeModel(
            modelName = PRIMARY_MODEL,
            generationConfig = formExtractModelConfig(ThinkingLevel.LOW)
        )
    }

    private val fallbackFormExtractModel by lazy {
        Firebase.ai.generativeModel(
            modelName = FALLBACK_MODEL,
            generationConfig = formExtractModelConfig(ThinkingLevel.MINIMAL)
        )
    }

    private val formValidationSchema = Schema.obj(
        properties = mapOf(
            "readinessScore" to Schema.integer(description = "0 to 100 completeness and validity score of the form/ID data"),
            "statusLabel" to Schema.string(description = "Short Turkish status label e.g. 'Başvuruya Hazır', 'Eksik Alan Var', 'Kritik Hata'"),
            "summary" to Schema.string(description = "2 sentence Turkish executive assessment of completeness, format errors, and missing mandatory fields"),
            "issues" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "fieldLabel" to Schema.string(description = "Affected or missing field name in Turkish"),
                        "issue" to Schema.string(description = "Clear explanation of what is missing, illegible, expired, or improperly formatted"),
                        "severity" to Schema.string(description = "Strictly one of: KRITIK, EKSIK, KONTROL"),
                        "suggestion" to Schema.string(description = "Concrete action the user should take before submitting")
                    )
                ),
                description = "List of missing mandatory fields, format mistakes (IBAN, TC Kimlik No, e-mail, phone, dates), or expired document warnings"
            ),
            "verifiedChecks" to Schema.array(
                items = Schema.string(description = "Turkish confirmation of a field or check that looks valid and complete")
            )
        )
    )

    private fun formValidationModelConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = formValidationSchema
        maxOutputTokens = 3072
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryFormValidationModel by lazy {
        Firebase.ai.generativeModel(
            modelName = PRIMARY_MODEL,
            generationConfig = formValidationModelConfig(ThinkingLevel.LOW)
        )
    }

    private val fallbackFormValidationModel by lazy {
        Firebase.ai.generativeModel(
            modelName = FALLBACK_MODEL,
            generationConfig = formValidationModelConfig(ThinkingLevel.MINIMAL)
        )
    }

    private val bilingualSchema = Schema.obj(
        properties = mapOf(
            "detectedSourceLanguage" to Schema.string(description = "Detected primary language name in Turkish (e.g., İngilizce, Almanca, Türkçe)"),
            "documentTitle" to Schema.string(description = "Concise document title in Turkish"),
            "comparativeSummary" to Schema.string(description = "2-3 sentence Turkish comparative summary explaining the core message, tone, and critical commitments of the document"),
            "keyPointsAndNuances" to Schema.array(
                items = Schema.string(),
                description = "Up to 6 key clauses, legal/financial terms, dates, or translation nuances in Turkish"
            ),
            "sections" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "sourceParagraph" to Schema.string(description = "Original paragraph, clause, or logical block in source language"),
                        "translatedParagraph" to Schema.string(description = "Accurate fluent translation of the exact same paragraph into target language"),
                        "note" to Schema.string(description = "Optional short Turkish annotation if there is a legal term, currency, or nuance; empty string otherwise")
                    )
                ),
                description = "Up to 16 aligned paragraph pairs matching original order"
            )
        )
    )

    private fun bilingualModelConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = bilingualSchema
        maxOutputTokens = 8192
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryBilingualModel by lazy {
        Firebase.ai.generativeModel(
            modelName = PRIMARY_MODEL,
            generationConfig = bilingualModelConfig(ThinkingLevel.LOW)
        )
    }

    private val fallbackBilingualModel by lazy {
        Firebase.ai.generativeModel(
            modelName = FALLBACK_MODEL,
            generationConfig = bilingualModelConfig(ThinkingLevel.MINIMAL)
        )
    }



    private val anomalyScanSchema = Schema.obj(
        properties = mapOf(
            "documentKind" to Schema.string(description = "Detected document kind in Turkish (e.g., Fatura, Abonelik Sözleşmesi, Banka Ekstresi, Kira Sözleşmesi)"),
            "trustScore" to Schema.integer(description = "Financial transparency score from 0 to 100 (100 = completely transparent, lower = more hidden fees or anomalies)"),
            "verdictSummary" to Schema.string(description = "2-3 sentence Turkish audit summary explaining overall fairness, billing accuracy, and red flags"),
            "totalSuspiciousAmount" to Schema.string(description = "Estimated total suspicious/extra fee or discrepancy with currency if measurable (e.g., '1.450,00 TL'), or empty string if none"),
            "findings" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "title" to Schema.string(description = "Short Turkish title of the anomaly or hidden fee"),
                        "category" to Schema.string(description = "One of: HIDDEN_FEE, MATH_ERROR, AUTO_RENEWAL, PRICE_SPIKE, UNFAIR_TERM"),
                        "severity" to Schema.string(description = "One of: HIGH, MEDIUM, LOW"),
                        "amountOrImpact" to Schema.string(description = "Monetary amount, percentage, or penalty impact if stated; empty string otherwise"),
                        "evidenceQuote" to Schema.string(description = "Exact short excerpt or line item from the document proving this finding"),
                        "explanation" to Schema.string(description = "Clear Turkish explanation of why this is suspicious, inconsistent, or costly"),
                        "actionAdvice" to Schema.string(description = "Concrete Turkish step the user can take (e.g., ask for fee waiver, verify VAT, send cancellation notice)")
                    )
                ),
                description = "List of up to 12 detected hidden fees, math discrepancies, automatic renewal traps, or abnormal charges"
            ),
            "verifiedCleanPoints" to Schema.array(
                items = Schema.string(),
                description = "Up to 5 things that checked out cleanly (e.g., VAT calculation matches subtotal, clear cancellation period)"
            )
        )
    )

    private fun anomalyModelConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = anomalyScanSchema
        maxOutputTokens = 8192
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryAnomalyModel by lazy {
        Firebase.ai.generativeModel(
            modelName = PRIMARY_MODEL,
            generationConfig = anomalyModelConfig(ThinkingLevel.LOW)
        )
    }

    private val fallbackAnomalyModel by lazy {
        Firebase.ai.generativeModel(
            modelName = FALLBACK_MODEL,
            generationConfig = anomalyModelConfig(ThinkingLevel.MINIMAL)
        )
    }

    private val budgetAnalysisSchema = Schema.obj(
        properties = mapOf(
            "summary" to Schema.string(description = "2-3 sentence Turkish executive summary of total expenses, VAT tax load, and monthly spending trend"),
            "totalSpendText" to Schema.string(description = "Formatted total expense sum with currency (e.g., '14.850,00 TL')"),
            "totalVatText" to Schema.string(description = "Formatted total VAT/KDV sum with currency (e.g., '2.475,00 TL')"),
            "effectiveVatRateText" to Schema.string(description = "Effective overall VAT rate percentage (e.g., '%18,4 KDV')"),
            "monthlyAverageText" to Schema.string(description = "Estimated monthly average spend with currency"),
            "projectedMonthSpendText" to Schema.string(description = "Estimated end-of-month total spend with currency based on current month pace"),
            "budgetStatusLabel" to Schema.string(description = "Short Turkish status label comparing pace vs budget target (e.g., 'Bütçe İçinde', 'Limite Yaklaşıyor', 'Bütçe Aşımı Riski', 'Hedef Girilmedi')"),
            "taxDeductionSummary" to Schema.string(description = "1-2 sentence Turkish note on deductible business/tax VAT items vs non-deductible personal expenses"),
            "potentialSavingsText" to Schema.string(description = "Estimated monthly savings range with currency if tips are followed (e.g., '1.200 – 1.800 TL/ay')"),
            "categoryBreakdown" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "categoryName" to Schema.string(description = "Clear Turkish expense category name (e.g., Market & Gıda, Akaryakıt, Fatura & Abonelik, Yeme-İçme, Sağlık, Ofis/Teknoloji)"),
                        "totalAmountText" to Schema.string(description = "Formatted category total with currency"),
                        "sharePercent" to Schema.integer(description = "Percentage share of total spend (0..100)"),
                        "vatRateHint" to Schema.string(description = "Typical VAT rate observed in this category (e.g., '%1 / %10 KDV', '%20 KDV')"),
                        "note" to Schema.string(description = "Short Turkish insight on category cost or tax deductibility")
                    )
                ),
                description = "Grouped expense breakdown sorted by highest spend first"
            ),
            "anomalies" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "title" to Schema.string(description = "Short Turkish title of the unusual expense, duplicate receipt, or spending spike"),
                        "amountText" to Schema.string(description = "Amount involved with currency"),
                        "reason" to Schema.string(description = "Concise Turkish explanation of why this stands out compared to the rest of the receipts"),
                        "severity" to Schema.string(description = "YUKSEK, ORTA, or BILGI")
                    )
                ),
                description = "Up to 5 detected spending anomalies, possible duplicate receipts, sudden spikes, or unusually high merchant totals"
            ),
            "alerts" to Schema.array(
                items = Schema.string(),
                description = "Up to 4 Turkish budget, VAT discrepancy, or unusually high vendor spending alerts"
            ),
            "savingsTips" to Schema.array(
                items = Schema.string(),
                description = "Up to 5 concrete Turkish actionable tips to reduce recurring bills, avoid spikes, or optimize VAT tracking"
            )
        )
    )

    private fun budgetModelConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = budgetAnalysisSchema
        maxOutputTokens = 6144
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryBudgetModel by lazy {
        Firebase.ai.generativeModel(
            modelName = PRIMARY_MODEL,
            generationConfig = budgetModelConfig(ThinkingLevel.LOW)
        )
    }

    private val fallbackBudgetModel by lazy {
        Firebase.ai.generativeModel(
            modelName = FALLBACK_MODEL,
            generationConfig = budgetModelConfig(ThinkingLevel.MINIMAL)
        )
    }

    private val batchOrganizeSchema = Schema.obj(
        properties = mapOf(
            "items" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "documentId" to Schema.integer(description = "Exact numeric documentId from the input list"),
                        "suggestedTitle" to Schema.string(description = "Clean, standardized concise Turkish title (2-6 words, e.g. 'Elektrik Faturası - Aralık', 'Kira Sözleşmesi')"),
                        "suggestedCategory" to Schema.enumeration(
                            values = listOf("INVOICE", "CONTRACT", "ID", "NOTES", "REPORT", "OTHER"),
                            description = "Best matching document category code"
                        ),
                        "suggestedTags" to Schema.array(
                            items = Schema.string(),
                            description = "2 to 3 concise Turkish tags (1-2 words each)"
                        ),
                        "suggestedFolderName" to Schema.string(description = "Best matching existing folder name from the user's folder list, or a concise clean Turkish folder name like 'Faturalar', 'Sözleşmeler', 'Kimlik & Resmi'"),
                        "reason" to Schema.string(description = "Very brief 1-phrase Turkish note explaining the suggestion")
                    )
                ),
                description = "One organization suggestion per input document"
            )
        )
    )

    private fun batchOrganizeModelConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = batchOrganizeSchema
        maxOutputTokens = 6144
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryBatchOrganizeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = PRIMARY_MODEL,
            generationConfig = batchOrganizeModelConfig(ThinkingLevel.LOW)
        )
    }

    private val fallbackBatchOrganizeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = FALLBACK_MODEL,
            generationConfig = batchOrganizeModelConfig(ThinkingLevel.MINIMAL)
        )
    }

    private val archiveAskSchema = Schema.obj(
        properties = mapOf(
            "answer" to Schema.string(description = "Sorunun belgelere dayalı, net ve düzenli Türkçe yanıtı"),
            "citedDocumentIds" to Schema.array(
                items = Schema.integer(),
                description = "Yanıtın dayandığı veya soruda referans verilen belgelerin documentId listesi"
            )
        )
    )

    private fun archiveAskModelConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = archiveAskSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryArchiveAskModel by lazy {
        Firebase.ai.generativeModel(
            modelName = PRIMARY_MODEL,
            generationConfig = archiveAskModelConfig(ThinkingLevel.LOW)
        )
    }

    private val fallbackArchiveAskModel by lazy {
        Firebase.ai.generativeModel(
            modelName = FALLBACK_MODEL,
            generationConfig = archiveAskModelConfig(ThinkingLevel.MINIMAL)
        )
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private fun requireFirebaseReady() {
        if (!FirebaseRuntimeHelper.isInitialized()) {
            throw IllegalStateException(FirebaseRuntimeHelper.FIREBASE_NOT_CONFIGURED_AI_MESSAGE)
        }
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        requireFirebaseReady()
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) throw e
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    suspend fun detectDocumentCorners(sourceBitmap: Bitmap): AiCornerOutcome {
        val resized = DocumentImageProcessor.downscaleIfNeeded(sourceBitmap, 1024)
        return try {
            val promptContent = content {
                image(resized)
                text(
                    "Detect the exact outer four corners of the main paper document, receipt, book page, contract, " +
                        "or ID card visible in this image for perspective correction cropping. " +
                        "Return normalized integer coordinates from 0 to 1000 where (0,0) is top-left of the image " +
                        "and (1000,1000) is bottom-right. Place each corner strictly on the document boundary edge. " +
                        "If the document fills almost the entire image, return corners close to the visible page edges. " +
                        "Provide a concise Turkish suggestedTitle (2-4 words), suggestedCategory code, confidence (0..100), " +
                        "and a brief Turkish lighting/perspective note."
                )
            }

            val jsonString = runWithFallback(primaryCornerModel, fallbackCornerModel) { model ->
                val buffer = StringBuilder()
                model.generateContentStream(promptContent).collect { chunk ->
                    buffer.append(chunk.text.orEmpty())
                }
                buffer.toString()
            }

            if (jsonString.isBlank()) {
                return AiCornerOutcome.Error("Yapay zeka boş yanıt döndürdü.")
            }

            val json = JSONObject(jsonString)
            val detected = json.optBoolean("documentDetected", true)
            val confidence = json.optInt("confidence", 80).coerceIn(0, 100)

            val rawPoints = listOf(
                NormPoint(json.getDouble("topLeftX").toFloat() / 1000f, json.getDouble("topLeftY").toFloat() / 1000f),
                NormPoint(json.getDouble("topRightX").toFloat() / 1000f, json.getDouble("topRightY").toFloat() / 1000f),
                NormPoint(json.getDouble("bottomRightX").toFloat() / 1000f, json.getDouble("bottomRightY").toFloat() / 1000f),
                NormPoint(json.getDouble("bottomLeftX").toFloat() / 1000f, json.getDouble("bottomLeftY").toFloat() / 1000f)
            )
            val quad = DocumentQuad.orderCorners(rawPoints)
            val safeQuad = if (quad.area() in 0.04f..1.0f) quad else DocumentQuad.defaultInset(0.06f)

            val title = json.optString("suggestedTitle", "Taranmış Belge").ifBlank { "Taranmış Belge" }
            val category = DocumentCategory.fromAiLabel(json.optString("suggestedCategory", "OTHER"))
            val note = json.optString("note", "Sınırlar yapay zeka ile algılandı.").ifBlank {
                "Sınırlar yapay zeka ile algılandı."
            }

            AiCornerOutcome.Success(
                AiCornerAnalysis(
                    quad = safeQuad,
                    documentDetected = detected,
                    confidence = confidence,
                    suggestedTitle = title,
                    suggestedCategory = category,
                    note = note
                )
            )
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "AI corner detection timed out", e)
            AiCornerOutcome.Error("Yapay zeka analizi zaman aşımına uğradı. Lütfen tekrar deneyin.")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "AI corner detection failed", e)
            AiCornerOutcome.Error(FirebaseRuntimeHelper.friendlyAiErrorMessage(e, "Yapay zeka kenar algılama başarısız oldu."))
        } finally {
            if (resized !== sourceBitmap) resized.recycle()
        }
    }

    suspend fun summarizeDocument(sourceBitmap: Bitmap): AiSummaryOutcome {
        val resized = DocumentImageProcessor.downscaleIfNeeded(sourceBitmap, 1280)
        return try {
            val promptContent = content {
                image(resized)
                text(
                    "Bu taranmış belgeyi dikkatle oku ve Türkçe olarak analiz et. " +
                        "Belge için kısa ve açıklayıcı bir başlık, 2-3 cümlelik özet, en fazla 5 önemli madde, " +
                        "varsa belge tarihi ve varsa toplam tutar bilgisini JSON olarak döndür. " +
                        "Bulunamayan tarih veya tutar alanlarını boş metin bırak."
                )
            }

            val jsonString = runWithFallback(primarySummaryModel, fallbackSummaryModel) { model ->
                val buffer = StringBuilder()
                model.generateContentStream(promptContent).collect { chunk ->
                    buffer.append(chunk.text.orEmpty())
                }
                buffer.toString()
            }

            if (jsonString.isBlank()) {
                return AiSummaryOutcome.Error("Yapay zeka boş özet döndürdü.")
            }

            val json = JSONObject(jsonString)
            val keyPointsArray = json.optJSONArray("keyPoints")
            val keyPoints = buildList {
                if (keyPointsArray != null) {
                    for (i in 0 until keyPointsArray.length()) {
                        val item = keyPointsArray.optString(i).trim()
                        if (item.isNotEmpty()) add(item)
                    }
                }
            }

            AiSummaryOutcome.Success(
                AiDocumentSummary(
                    title = json.optString("title", "Belge Özeti"),
                    summary = json.optString("summary", ""),
                    keyPoints = keyPoints,
                    detectedDate = json.optString("detectedDate", ""),
                    detectedAmount = json.optString("detectedAmount", "")
                )
            )
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "AI summary timed out", e)
            AiSummaryOutcome.Error("Belge özeti zaman aşımına uğradı.")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "AI summary failed", e)
            AiSummaryOutcome.Error(FirebaseRuntimeHelper.friendlyAiErrorMessage(e, "Belge özetlenemedi."))
        } finally {
            if (resized !== sourceBitmap) resized.recycle()
        }
    }

    suspend fun extractOcrText(sourceBitmap: Bitmap): AiOcrOutcome {
        val resized = DocumentImageProcessor.downscaleIfNeeded(sourceBitmap, 1600)
        return try {
            val promptContent = content {
                image(resized)
                text(
                    "Bu belge görselindeki tüm yazıları (el yazısı, basılı metin, başlıklar, tablolar) " +
                        "eksiksiz, doğru ve satır düzenini koruyarak birebir metne dök (OCR). " +
                        "Yalnızca JSON formatında fullText, language ve wordCount alanlarını döndür."
                )
            }
            val jsonString = runWithFallback(primaryOcrModel, fallbackOcrModel) { model ->
                val buffer = StringBuilder()
                model.generateContentStream(promptContent).collect { chunk ->
                    buffer.append(chunk.text.orEmpty())
                }
                buffer.toString()
            }
            if (jsonString.isBlank()) {
                return AiOcrOutcome.Error("Görselden metin çıkarılamadı.")
            }
            val json = JSONObject(jsonString)
            val fullText = json.optString("fullText", "")
            val lang = json.optString("language", "Türkçe")
            val words = json.optInt("wordCount", fullText.split(Regex("\\s+")).count { it.isNotBlank() })
            AiOcrOutcome.Success(AiOcrResult(fullText = fullText, language = lang, wordCount = words))
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "AI OCR timed out", e)
            AiOcrOutcome.Error("Metin tanıma zaman aşımına uğradı.")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "AI OCR failed", e)
            AiOcrOutcome.Error(FirebaseRuntimeHelper.friendlyAiErrorMessage(e, "OCR işlemi başarısız oldu."))
        } finally {
            if (resized !== sourceBitmap) resized.recycle()
        }
    }

    suspend fun translateText(text: String, targetLanguage: TranslateLanguage): AiTextOutcome {
        if (text.isBlank()) return AiTextOutcome.Error("Çevrilecek metin boş.")
        return try {
            val prompt = "Aşağıdaki metni anlamını ve paragraf yapısını koruyarak akıcı ${targetLanguage.label} diline çevir. Yalnızca çevrilmiş metni döndür:\n\n$text"
            val result = runWithFallback(primaryTextModel, fallbackTextModel) { model ->
                val buffer = StringBuilder()
                model.generateContentStream(prompt).collect { chunk ->
                    buffer.append(chunk.text.orEmpty())
                }
                buffer.toString()
            }
            if (result.isBlank()) {
                AiTextOutcome.Error("Çeviri yanıtı boş döndü.")
            } else {
                AiTextOutcome.Success(result.trim())
            }
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "AI translate timed out", e)
            AiTextOutcome.Error("Çeviri zaman aşımına uğradı.")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "AI translate failed", e)
            AiTextOutcome.Error(FirebaseRuntimeHelper.friendlyAiErrorMessage(e, "Çeviri başarısız oldu."))
        }
    }

    suspend fun polishOcrText(text: String): AiTextOutcome {
        return repairOcrText(text, OcrRepairMode.SPELLING_PUNCTUATION)
    }

    suspend fun repairOcrText(text: String, mode: OcrRepairMode): AiTextOutcome {
        if (text.isBlank()) return AiTextOutcome.Error("Düzenlenecek metin boş.")
        return try {
            val instruction = when (mode) {
                OcrRepairMode.SPELLING_PUNCTUATION ->
                    "Aşağıdaki OCR tarama çıktısındaki bariz harf/karakter okuma hatalarını (ör. 0/O, 1/l/I, rn/m, bozuk Türkçe karakterler), " +
                        "gereksiz boşlukları ve noktalama bozukluklarını metnin orijinal dilini ve anlamını koruyarak düzelt. " +
                        "Yeni bilgi ekleme, sadece temizlenmiş metni döndür:"
                OcrRepairMode.FORMAT_CLEAN ->
                    "Aşağıdaki OCR tarama çıktısında satır sonlarında yanlışlıkla bölünmüş cümleleri birleştir, başlıkları belirginleştir, " +
                        "maddeli listeleri ve paragrafları okunaklı ve düzenli hale getir. Sayıları, tarihleri ve anlamı kesinlikle değiştirme, " +
                        "sadece düzenlenmiş metni döndür:"
                OcrRepairMode.TABLE_REPAIR ->
                    "Aşağıdaki OCR tarama çıktısında bozulmuş veya düz metne dönüşmüş tablo/sütun satırları varsa bunları temiz ve hizalı " +
                        "Markdown tablosuna (| Sütun 1 | Sütun 2 | ...) dönüştür. Tablo dışı paragrafları ve tüm sayı/tarih/tutarları aynen koru, " +
                        "yalnızca onarılmış metni döndür:"
            }
            val prompt = "$instruction\n\n$text"
            val result = runWithFallback(primaryTextModel, fallbackTextModel) { model ->
                val buffer = StringBuilder()
                model.generateContentStream(prompt).collect { chunk ->
                    buffer.append(chunk.text.orEmpty())
                }
                buffer.toString()
            }
            if (result.isBlank()) {
                AiTextOutcome.Error("Düzenlenmiş metin boş döndü.")
            } else {
                AiTextOutcome.Success(result.trim())
            }
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "AI OCR repair timed out", e)
            AiTextOutcome.Error("Akıllı metin onarımı zaman aşımına uğradı.")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "AI OCR repair failed", e)
            AiTextOutcome.Error(FirebaseRuntimeHelper.friendlyAiErrorMessage(e, "Metin onarılamadı."))
        }
    }

    suspend fun readQrOrBarcode(sourceBitmap: Bitmap): AiTextOutcome {
        val resized = DocumentImageProcessor.downscaleIfNeeded(sourceBitmap, 1280)
        return try {
            val promptContent = content {
                image(resized)
                text(
                    "Bu görselde bir QR kod, barkod, Wi-Fi kartı veya kartvizit varsa içindeki tam veriyi (URL, numara, metin, e-posta vb.) " +
                        "net ve düzenli biçimde Türkçe olarak oku ve yazdır. Kod yoksa bunu kısaca belirt."
                )
            }
            val result = runWithFallback(primaryTextModel, fallbackTextModel) { model ->
                val buffer = StringBuilder()
                model.generateContentStream(promptContent).collect { chunk ->
                    buffer.append(chunk.text.orEmpty())
                }
                buffer.toString()
            }
            if (result.isBlank()) AiTextOutcome.Error("Kod içeriği okunamadı.")
            else AiTextOutcome.Success(result.trim())
        } catch (e: TimeoutCancellationException) {
            AiTextOutcome.Error("QR/Barkod okuma zaman aşımına uğradı.")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "QR read failed", e)
            AiTextOutcome.Error(FirebaseRuntimeHelper.friendlyAiErrorMessage(e, "Okuma başarısız oldu."))
        } finally {
            if (resized !== sourceBitmap) resized.recycle()
        }
    }

    suspend fun extractReceiptData(sourceBitmap: Bitmap): AiReceiptOutcome {
        val resized = DocumentImageProcessor.downscaleIfNeeded(sourceBitmap, 1280)
        return try {
            val promptContent = content {
                image(resized)
                text(
                    "Bu fiş veya fatura görselini dikkatle incele ve satıcı/firma adını (merchant), " +
                        "tarihini (dateText, gg.AA.yyyy formatında), toplam KDV tutarını (vatAmount), " +
                        "genel toplam tutarı (totalAmount) ve para birimini (currency: TL, EUR, USD vb.) JSON olarak döndür. " +
                        "Bulunamayan alanları boş string bırak."
                )
            }
            val jsonString = runWithFallback(primaryReceiptModel, fallbackReceiptModel) { model ->
                val buffer = StringBuilder()
                model.generateContentStream(promptContent).collect { chunk ->
                    buffer.append(chunk.text.orEmpty())
                }
                buffer.toString()
            }
            if (jsonString.isBlank()) {
                return AiReceiptOutcome.Error("Fiş bilgileri çıkarılamadı.")
            }
            val json = JSONObject(jsonString)
            AiReceiptOutcome.Success(
                AiReceiptData(
                    merchant = json.optString("merchant", "").trim(),
                    dateText = json.optString("dateText", "").trim(),
                    vatAmount = json.optString("vatAmount", "").trim(),
                    totalAmount = json.optString("totalAmount", "").trim(),
                    currency = json.optString("currency", "TL").ifBlank { "TL" }.trim(),
                    categoryHint = json.optString("categoryHint", "INVOICE").trim()
                )
            )
        } catch (e: TimeoutCancellationException) {
            AiReceiptOutcome.Error("Fiş analizi zaman aşımına uğradı.")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Receipt extraction failed", e)
            AiReceiptOutcome.Error(FirebaseRuntimeHelper.friendlyAiErrorMessage(e, "Fiş/fatura analizi başarısız oldu."))
        } finally {
            if (resized !== sourceBitmap) resized.recycle()
        }
    }

    suspend fun extractBusinessCard(sourceBitmap: Bitmap): AiBusinessCardOutcome {
        val resized = DocumentImageProcessor.downscaleIfNeeded(sourceBitmap, 1280)
        return try {
            val promptContent = content {
                image(resized)
                text(
                    "Bu kartvizit görselini dikkatle oku ve kişi adı soyadı (fullName), şirket/kurum adı (company), " +
                        "ünvan (jobTitle), birincil telefon (phone), ikincil telefon/faks (secondaryPhone), " +
                        "e-posta (email), web sitesi (website) ve adres (address) alanlarını JSON olarak döndür. " +
                        "Bulunamayan alanları boş metin olarak bırak."
                )
            }
            val jsonString = runWithFallback(primaryBusinessCardModel, fallbackBusinessCardModel) { model ->
                val buffer = StringBuilder()
                model.generateContentStream(promptContent).collect { chunk ->
                    buffer.append(chunk.text.orEmpty())
                }
                buffer.toString()
            }
            if (jsonString.isBlank()) {
                return AiBusinessCardOutcome.Error("Kartvizit bilgileri okunamadı.")
            }
            val json = JSONObject(jsonString)
            AiBusinessCardOutcome.Success(
                AiBusinessCardData(
                    fullName = json.optString("fullName", "").trim(),
                    company = json.optString("company", "").trim(),
                    jobTitle = json.optString("jobTitle", "").trim(),
                    phone = json.optString("phone", "").trim(),
                    secondaryPhone = json.optString("secondaryPhone", "").trim(),
                    email = json.optString("email", "").trim(),
                    website = json.optString("website", "").trim(),
                    address = json.optString("address", "").trim()
                )
            )
        } catch (e: TimeoutCancellationException) {
            AiBusinessCardOutcome.Error("Kartvizit analizi zaman aşımına uğradı.")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Business card extraction failed", e)
            AiBusinessCardOutcome.Error(FirebaseRuntimeHelper.friendlyAiErrorMessage(e, "Kartvizit analizi başarısız oldu."))
        } finally {
            if (resized !== sourceBitmap) resized.recycle()
        }
    }

    suspend fun askAboutDocument(
        documentTitle: String,
        extractedText: String,
        sourceBitmap: Bitmap?,
        history: List<DocumentChatMessage>,
        question: String,
        formAuditSummary: String = ""
    ): AiTextOutcome {
        val trimmedQ = question.trim()
        if (trimmedQ.isEmpty()) return AiTextOutcome.Error("Lütfen bir soru yazın.")
        val resized = sourceBitmap?.let { DocumentImageProcessor.downscaleIfNeeded(it, 1280) }
        return try {
            val recentHistory = history.takeLast(6).joinToString("\n") { msg ->
                val role = if (msg.isUser) "Kullanıcı" else "Asistan"
                "$role: ${msg.text.trim()}"
            }
            val ocrBlock = extractedText.trim().take(12_000)
            val promptText = buildString {
                appendLine("Sen bir belge analiz asistanısın. Yalnızca aşağıdaki belge içeriğine dayanarak açık, net ve Türkçe yanıt ver.")
                appendLine("Belgede yer olmayan bilgileri uydurma; bulunmuyorsa \"Bu bilgi belgede yer almıyor\" şeklinde kısaca belirt.")
                appendLine("Eğer bu belge bir form, dilekçe, sözleşme veya başvuru evrakıysa ve eksik/boş alan (imza, tarih, T.C. Kimlik No, adres, IBAN, boş satır vb.) görürsen kullanıcıyı mutlaka uyar.")
                appendLine()
                appendLine("Belge adı: $documentTitle")
                if (formAuditSummary.isNotBlank()) {
                    appendLine("Otomatik Form Eksik Alan Denetimi Özeti:")
                    appendLine(formAuditSummary.take(1500))
                    appendLine()
                }
                if (ocrBlock.isNotEmpty()) {
                    appendLine("Belgeden çıkarılan metin:")
                    appendLine(ocrBlock)
                    appendLine()
                }
                if (recentHistory.isNotBlank()) {
                    appendLine("Önceki sohbet:")
                    appendLine(recentHistory)
                    appendLine()
                }
                append("Kullanıcının sorusu: $trimmedQ")
            }

            val promptContent = content {
                if (resized != null) {
                    image(resized)
                }
                text(promptText)
            }

            val answer = runWithFallback(primaryTextModel, fallbackTextModel) { model ->
                val buffer = StringBuilder()
                model.generateContentStream(promptContent).collect { chunk ->
                    buffer.append(chunk.text.orEmpty())
                }
                buffer.toString()
            }
            if (answer.isBlank()) {
                AiTextOutcome.Error("Yapay zeka boş yanıt döndürdü.")
            } else {
                AiTextOutcome.Success(answer.trim())
            }
        } catch (e: TimeoutCancellationException) {
            AiTextOutcome.Error("Yanıt zaman aşımına uğradı. Lütfen tekrar deneyin.")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Document Q&A failed", e)
            AiTextOutcome.Error(FirebaseRuntimeHelper.friendlyAiErrorMessage(e, "Soru yanıtlanamadı."))
        } finally {
            if (resized != null && sourceBitmap != null && resized !== sourceBitmap) {
                resized.recycle()
            }
        }
    }

    suspend fun suggestDocumentMetadata(sourceBitmap: Bitmap): AiMetadataOutcome {
        val resized = DocumentImageProcessor.downscaleIfNeeded(sourceBitmap, 1024)
        return try {
            val promptContent = content {
                image(resized)
                text(
                    "Bu belge görselini incele ve Türkçe olarak: " +
                        "1) Belgeyi en iyi tanımlayan kısa, net bir başlık (title, 2-5 kelime, örn. 'Elektrik Faturası', 'Kira Sözleşmesi'), " +
                        "2) En uygun kategori kodu (category: INVOICE, CONTRACT, ID, NOTES, REPORT, OTHER), " +
                        "3) Aranmasını kolaylaştıracak 2-4 adet kısa Türkçe etiket (tags, 1-2 kelimelik, virgülsüz) JSON olarak döndür."
                )
            }
            val jsonString = runWithFallback(primaryMetadataModel, fallbackMetadataModel) { model ->
                val buffer = StringBuilder()
                model.generateContentStream(promptContent).collect { chunk ->
                    buffer.append(chunk.text.orEmpty())
                }
                buffer.toString()
            }
            if (jsonString.isBlank()) {
                return AiMetadataOutcome.Error("Başlık ve etiket önerisi alınamadı.")
            }
            val json = JSONObject(jsonString)
            val title = json.optString("title", "").trim().ifBlank { "Taranmış Belge" }
            val category = DocumentCategory.fromAiLabel(json.optString("category", "OTHER"))
            val tagsJson = json.optJSONArray("tags")
            val tags = buildList {
                if (tagsJson != null) {
                    for (i in 0 until tagsJson.length()) {
                        val tag = tagsJson.optString(i).replace(",", "").trim()
                        if (tag.isNotEmpty() && tag.length <= 24) add(tag)
                    }
                }
            }.distinct().take(5)

            AiMetadataOutcome.Success(
                AiMetadataSuggestion(
                    title = title,
                    category = category,
                    tags = tags
                )
            )
        } catch (e: TimeoutCancellationException) {
            AiMetadataOutcome.Error("YZ önerisi zaman aşımına uğradı.")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Metadata suggestion failed", e)
            AiMetadataOutcome.Error(FirebaseRuntimeHelper.friendlyAiErrorMessage(e, "Başlık ve etiket önerilemedi."))
        } finally {
            if (resized !== sourceBitmap) resized.recycle()
        }
    }

    suspend fun cleanFingersAndCreasesWithAi(sourceBitmap: Bitmap): AiImageCleanupOutcome {
        val resized = DocumentImageProcessor.downscaleIfNeeded(sourceBitmap, 1536)
        return try {
            val promptContent = content {
                image(resized)
                text(
                    "Clean and restore this scanned document image: remove any fingers, thumbs, hand shadows, " +
                        "harsh desk shadows, light glare, smudges, and paper fold creases, making the paper background " +
                        "clean and evenly lit. Strictly preserve 100% of all text, numbers, signatures, stamps, tables, " +
                        "and page layout exactly as they appear without altering or inventing any content."
                )
            }
            requireFirebaseReady()
            val response = withTimeout(60_000L) {
                imageCleanupModel.generateContent(promptContent)
            }
            val imagePart = response.candidates.firstOrNull()
                ?.content?.parts?.filterIsInstance<ImagePart>()
                ?.firstOrNull()
            val cleaned = imagePart?.image
            if (cleaned == null) {
                AiImageCleanupOutcome.Error("Yapay zeka temizlenmiş görsel döndürmedi.")
            } else {
                AiImageCleanupOutcome.Success(cleaned)
            }
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "AI image cleanup timed out", e)
            AiImageCleanupOutcome.Error("YZ görsel temizliği zaman aşımına uğradı. Lütfen tekrar deneyin.")
        } catch (e: QuotaExceededException) {
            Log.e(TAG, "AI image cleanup quota exceeded", e)
            AiImageCleanupOutcome.Error("YZ görsel temizleme kotası aşıldı. Lütfen daha sonra tekrar deneyin.")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "AI image cleanup failed", e)
            AiImageCleanupOutcome.Error(FirebaseRuntimeHelper.friendlyAiErrorMessage(e, "YZ ile parmak ve kırışıklık temizlenemedi."))
        } finally {
            if (resized !== sourceBitmap) resized.recycle()
        }
    }

    suspend fun restorePerspectiveSkewAndGlareWithAi(sourceBitmap: Bitmap): AiImageCleanupOutcome {
        val resized = DocumentImageProcessor.downscaleIfNeeded(sourceBitmap, 1536)
        return try {
            val promptContent = content {
                image(resized)
                text(
                    "Perform full optical document restoration on this scanned page: " +
                        "1) Rectify any remaining trapezoidal perspective distortion or camera tilt so page borders and paragraphs are strictly rectangular and flat. " +
                        "2) Deskew crooked, slanted, or curved text lines so all lines run perfectly horizontal and parallel. " +
                        "3) Completely eliminate flash hotspots, specular glare, glossy reflections, and uneven lighting across paper and ink. " +
                        "Strictly preserve 100% of all original text, numbers, barcodes, stamps, tables, and signatures accurately without inventing, rewriting, or omitting any detail."
                )
            }
            requireFirebaseReady()
            val response = withTimeout(60_000L) {
                imageCleanupModel.generateContent(promptContent)
            }
            val imagePart = response.candidates.firstOrNull()
                ?.content?.parts?.filterIsInstance<ImagePart>()
                ?.firstOrNull()
            val restored = imagePart?.image
            if (restored == null) {
                AiImageCleanupOutcome.Error("Yapay zeka perspektif ve parlama düzeltmesi döndürmedi.")
            } else {
                AiImageCleanupOutcome.Success(restored)
            }
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "AI optical restore timed out", e)
            AiImageCleanupOutcome.Error("YZ optik düzeltme zaman aşımına uğradı. Lütfen tekrar deneyin.")
        } catch (e: QuotaExceededException) {
            Log.e(TAG, "AI optical restore quota exceeded", e)
            AiImageCleanupOutcome.Error("YZ görsel düzeltme kotası aşıldı. Lütfen daha sonra tekrar deneyin.")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "AI optical restore failed", e)
            AiImageCleanupOutcome.Error(FirebaseRuntimeHelper.friendlyAiErrorMessage(e, "YZ ile perspektif, eğik yazı ve parlama düzeltilemedi."))
        } finally {
            if (resized !== sourceBitmap) resized.recycle()
        }
    }

    suspend fun extractTableData(sourceBitmap: Bitmap): AiTableOutcome {
        val resized = DocumentImageProcessor.downscaleIfNeeded(sourceBitmap, 1600)
        return try {
            val promptContent = content {
                image(resized)
                text(
                    "Bu görseldeki basılı veya el yazısı tabloyu, listeyi ya da fiyat/hesap çizelgesini dikkatle incele. " +
                        "Tüm sütun başlıklarını (headers) soldan sağa sırayla ve tüm veri satırlarını (rows -> cells) yukarıdan aşağıya eksiksiz çıkar. " +
                        "Her satırdaki cells dizisi başlık sayısıyla aynı uzunlukta olsun (boş hücreler için boş string kullan). " +
                        "Sayıları ve Türkçe metinleri olduğu gibi koru, tablo başlığını (tableTitle) Türkçe kısa bir ad olarak belirle."
                )
            }
            val jsonString = runWithFallback(primaryTableModel, fallbackTableModel) { model ->
                val buffer = StringBuilder()
                model.generateContentStream(promptContent).collect { chunk ->
                    buffer.append(chunk.text.orEmpty())
                }
                buffer.toString()
            }
            if (jsonString.isBlank()) {
                return AiTableOutcome.Error("Görselden tablo verisi çıkarılamadı.")
            }
            val json = JSONObject(jsonString)
            val title = json.optString("tableTitle", "").trim().ifBlank { "Taranan Tablo" }
            val note = json.optString("note", "").trim()

            val headersArray = json.optJSONArray("headers")
            val rawHeaders = buildList {
                if (headersArray != null) {
                    for (i in 0 until headersArray.length()) {
                        add(headersArray.optString(i, "").trim())
                    }
                }
            }

            val rowsArray = json.optJSONArray("rows")
            val rawRows = buildList {
                if (rowsArray != null) {
                    for (r in 0 until rowsArray.length()) {
                        val rowObj = rowsArray.optJSONObject(r)
                        val cellsArr = rowObj?.optJSONArray("cells") ?: rowsArray.optJSONArray(r)
                        if (cellsArr != null) {
                            val rowCells = buildList {
                                for (c in 0 until cellsArr.length()) {
                                    add(cellsArr.optString(c, "").trim())
                                }
                            }
                            if (rowCells.any { it.isNotEmpty() }) {
                                add(rowCells)
                            }
                        }
                    }
                }
            }

            val colCount = maxOf(rawHeaders.size, rawRows.maxOfOrNull { it.size } ?: 0)
            if (colCount == 0 || (rawHeaders.isEmpty() && rawRows.isEmpty())) {
                return AiTableOutcome.Error("Bu görselde belirgin bir tablo yapısı tespit edilemedi.")
            }

            val normalizedHeaders = List(colCount) { idx ->
                rawHeaders.getOrElse(idx) { "" }.ifBlank { "Sütun ${idx + 1}" }
            }
            val normalizedRows = rawRows.map { row ->
                List(colCount) { idx -> row.getOrElse(idx) { "" } }
            }

            AiTableOutcome.Success(
                AiExtractedTable(
                    tableTitle = title,
                    headers = normalizedHeaders,
                    rows = normalizedRows,
                    note = note
                )
            )
        } catch (e: TimeoutCancellationException) {
            AiTableOutcome.Error("Tablo analizi zaman aşımına uğradı.")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Table extraction failed", e)
            AiTableOutcome.Error(FirebaseRuntimeHelper.friendlyAiErrorMessage(e, "Tablo çıkarılamadı."))
        } finally {
            if (resized !== sourceBitmap) resized.recycle()
        }
    }

    suspend fun detectSensitivePiiRegions(sourceBitmap: Bitmap): AiPiiOutcome {
        val resized = DocumentImageProcessor.downscaleIfNeeded(sourceBitmap, 1536)
        return try {
            val promptContent = content {
                image(resized)
                text(
                    "Bu belge görselindeki hassas kişisel, iletişim, araç ve finansal verileri eksiksiz tespit et: " +
                        "1) T.C. Kimlik Numarası / Kimlik Seri No / Pasaport No (TC_KIMLIK), " +
                        "2) IBAN / Banka Hesap Numarası (IBAN), " +
                        "3) Telefon / Cep / Faks Numarası (PHONE), " +
                        "4) Kredi veya Banka Kartı Numarası (CARD_NO), " +
                        "5) Vergi Numarası / MERSİS / Sicil No (TAX_NO), " +
                        "6) E-posta Adresi (EMAIL), " +
                        "7) Açık Ev / İş Adresi satırları (ADDRESS), " +
                        "8) Türkiye Araç Plakası (örn. 34 ABC 123) (LICENSE_PLATE), " +
                        "9) Doğum Tarihi (BIRTH_DATE), " +
                        "10) Kişi Adı ve Soyadı (özellikle kimlik, sözleşme, dilekçe veya imza üstü kişisel adlar) (PERSON_NAME), " +
                        "11) Islak İmza veya Kaşe Alanı (SIGNATURE). " +
                        "Sadece hassas değerin bulunduğu kutuyu 0..1000 aralığında (left, top, right, bottom) tam kapsayacak şekilde döndür; " +
                        "alan etiketini veya ilgisiz satırları kapsama. " +
                        "maskedPreview alanında gizlilik için ortasını yıldızla (örn. 12***89, TR45***12, 34***23 veya ah***@mail.com)."
                )
            }
            val jsonString = runWithFallback(primaryPiiModel, fallbackPiiModel) { model ->
                val buffer = StringBuilder()
                model.generateContentStream(promptContent).collect { chunk ->
                    buffer.append(chunk.text.orEmpty())
                }
                buffer.toString()
            }
            if (jsonString.isBlank()) {
                return AiPiiOutcome.Error("Hassas veri analizi yanıt vermedi.")
            }
            val json = JSONObject(jsonString)
            val itemsJson = json.optJSONArray("items")
            val detected = buildList {
                if (itemsJson != null) {
                    for (i in 0 until minOf(itemsJson.length(), 40)) {
                        val obj = itemsJson.optJSONObject(i) ?: continue
                        val rawLeft = (obj.optDouble("left", -1.0) / 1000.0).toFloat()
                        val rawTop = (obj.optDouble("top", -1.0) / 1000.0).toFloat()
                        val rawRight = (obj.optDouble("right", -1.0) / 1000.0).toFloat()
                        val rawBottom = (obj.optDouble("bottom", -1.0) / 1000.0).toFloat()
                        if (rawLeft < 0f || rawTop < 0f || rawRight <= rawLeft || rawBottom <= rawTop) continue

                        val padX = 0.008f
                        val padY = 0.006f
                        val left = (rawLeft - padX).coerceIn(0f, 0.98f)
                        val top = (rawTop - padY).coerceIn(0f, 0.98f)
                        val right = (rawRight + padX).coerceIn((left + 0.015f).coerceAtMost(1f), 1f)
                        val bottom = (rawBottom + padY).coerceIn((top + 0.012f).coerceAtMost(1f), 1f)
                        if (right - left < 0.015f || bottom - top < 0.010f) continue
                        // Skip absurdly oversized boxes covering nearly the whole page
                        if ((right - left) * (bottom - top) > 0.45f) continue

                        val category = PiiCategory.fromKey(obj.optString("category", "OTHER"))
                        val preview = obj.optString("maskedPreview", "")
                            .trim()
                            .take(24)
                            .ifBlank { category.label }

                        add(
                            DetectedPiiItem(
                                id = "pii_${i}_${System.currentTimeMillis()}",
                                category = category,
                                maskedPreview = preview,
                                left = left,
                                top = top,
                                right = right,
                                bottom = bottom,
                                isSelected = true
                            )
                        )
                    }
                }
            }
            AiPiiOutcome.Success(detected)
        } catch (e: TimeoutCancellationException) {
            AiPiiOutcome.Error("Gizli bilgi taraması zaman aşımına uğradı.")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "AI PII detection failed", e)
            AiPiiOutcome.Error(FirebaseRuntimeHelper.friendlyAiErrorMessage(e, "Gizli bilgiler taranamadı."))
        } finally {
            if (resized !== sourceBitmap) resized.recycle()
        }
    }

    suspend fun generateContractRevision(
        contractType: String,
        summary: String,
        clause: AiContractClause
    ): AiContractRevisionOutcome {
        return try {
            val promptText = buildString {
                appendLine("Bir sözleşme müzakere danışmanı gibi davran. Aşağıdaki riskli madde için dengeli ve daha güvenli bir revizyon metni ile karşı tarafa gönderilebilecek kibar bir yanıt taslağı hazırla.")
                if (contractType.isNotBlank()) appendLine("Sözleşme türü: $contractType")
                if (summary.isNotBlank()) appendLine("Kısa bağlam: $summary")
                appendLine()
                appendLine("Madde başlığı: ${clause.title}")
                appendLine("Risk derecesi: ${clause.severity.label}")
                if (clause.excerpt.isNotBlank()) appendLine("Mevcut metin: ${clause.excerpt}")
                if (clause.explanation.isNotBlank()) appendLine("Risk açıklaması: ${clause.explanation}")
                if (clause.recommendation.isNotBlank()) appendLine("Ön öneri: ${clause.recommendation}")
                appendLine()
                appendLine("Kurallar: Türkçe, açık ve resmi ama yapıcı bir dil kullan. Hukuki danışmanlık iddiası olmadan doğrudan kullanılabilir taslak metinler üret.")
            }
            val jsonString = runWithFallback(primaryContractRevisionModel, fallbackContractRevisionModel) { model ->
                val buffer = StringBuilder()
                model.generateContentStream(content { text(promptText) }).collect { chunk ->
                    buffer.append(chunk.text.orEmpty())
                }
                buffer.toString()
            }
            if (jsonString.isBlank()) {
                return AiContractRevisionOutcome.Error("Revizyon önerisi oluşturulamadı.")
            }
            val json = JSONObject(jsonString)
            AiContractRevisionOutcome.Success(
                AiContractRevisionDraft(
                    clauseTitle = clause.title,
                    proposedClause = json.optString("proposedClause", "").trim(),
                    rationale = json.optString("rationale", "").trim(),
                    replyMessage = json.optString("replyMessage", "").trim()
                )
            )
        } catch (e: TimeoutCancellationException) {
            AiContractRevisionOutcome.Error("Revizyon önerisi zaman aşımına uğradı.")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Contract clause revision failed", e)
            AiContractRevisionOutcome.Error(FirebaseRuntimeHelper.friendlyAiErrorMessage(e, "Revizyon önerisi üretilemedi."))
        }
    }

    suspend fun generateContractNegotiationReply(
        contractType: String,
        summary: String,
        clauses: List<AiContractClause>
    ): AiTextOutcome {
        if (clauses.isEmpty()) {
            return AiTextOutcome.Error("Yanıt taslağı için riskli madde bulunamadı.")
        }
        return try {
            val promptText = buildString {
                appendLine("Aşağıdaki sözleşme incelemesinde tespit edilen riskli maddeler için karşı tarafa gönderilebilecek profesyonel, yapıcı ve maddeler halinde düzenlenmiş bir Türkçe revizyon/müzakere e-posta taslağı yaz.")
                if (contractType.isNotBlank()) appendLine("Sözleşme türü: $contractType")
                if (summary.isNotBlank()) appendLine("Genel özet: $summary")
                appendLine()
                appendLine("Revizyon istenecek maddeler:")
                clauses.forEachIndexed { idx, c ->
                    appendLine("${idx + 1}. [${c.severity.label}] ${c.title}: ${c.explanation}")
                    if (c.recommendation.isNotBlank()) appendLine("   Öneri: ${c.recommendation}")
                }
                appendLine()
                appendLine("E-posta konusu ile başla, kısa bir selamlama, numaralı madde değişiklik talepleri ve nazik bir kapanış içersin. Markdown kullanma.")
            }
            val result = runWithFallback(primaryTextModel, fallbackTextModel) { model ->
                val buffer = StringBuilder()
                model.generateContentStream(content { text(promptText) }).collect { chunk ->
                    buffer.append(chunk.text.orEmpty())
                }
                buffer.toString()
            }.trim()
            if (result.isBlank()) {
                AiTextOutcome.Error("Müzakere taslağı boş döndü.")
            } else {
                AiTextOutcome.Success(result)
            }
        } catch (e: TimeoutCancellationException) {
            AiTextOutcome.Error("Müzakere taslağı zaman aşımına uğradı.")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Contract negotiation reply failed", e)
            AiTextOutcome.Error(FirebaseRuntimeHelper.friendlyAiErrorMessage(e, "Müzakere taslağı oluşturulamadı."))
        }
    }

    suspend fun analyzeContractRisks(
        sourceBitmap: Bitmap?,
        extraOcrText: String = ""
    ): AiContractOutcome {
        val ocrTrimmed = extraOcrText.trim().take(14_000)
        if (sourceBitmap == null && ocrTrimmed.isEmpty()) {
            return AiContractOutcome.Error("Analiz edilecek belge görseli veya metni bulunamadı.")
        }
        val resized = sourceBitmap?.let { DocumentImageProcessor.downscaleIfNeeded(it, 1536) }
        return try {
            val promptText = buildString {
                appendLine(
                    "Bu sözleşme, taahhütname, abonelik formu veya hukuki/ticari belgeyi imzalayacak kişi açısından " +
                        "dikkatle incele ve Türkçe olarak riskli veya dikkat gerektiren maddeleri çıkar."
                )
                appendLine(
                    "Özellikle şu noktaları kontrol et: cezai şart ve cayma bedeli, otomatik yenileme ve fesih ihbar süresi, " +
                        "tek taraflı ücret/fiyat artışı yetkisi, geniş sorumluluk devri veya tazminat yükümlülüğü, " +
                        "yetkili mahkeme/tahkim, veri paylaşımı ve belirsiz taahhütler."
                )
                appendLine(
                    "Belgede gerçekten yer almayan maddeleri uydurma. Her madde için sade Türkçe açıklama (explanation) ve " +
                        "pratik bir öneri (recommendation) yaz."
                )
                if (ocrTrimmed.isNotEmpty()) {
                    appendLine()
                    appendLine("Belgeden çıkarılan ek metin:")
                    appendLine(ocrTrimmed)
                }
            }

            val promptContent = content {
                if (resized != null) {
                    image(resized)
                }
                text(promptText)
            }

            val jsonString = runWithFallback(primaryContractModel, fallbackContractModel) { model ->
                val buffer = StringBuilder()
                model.generateContentStream(promptContent).collect { chunk ->
                    buffer.append(chunk.text.orEmpty())
                }
                buffer.toString()
            }

            if (jsonString.isBlank()) {
                return AiContractOutcome.Error("Sözleşme analizi boş yanıt döndürdü.")
            }

            val json = JSONObject(jsonString)
            val contractType = json.optString("contractType", "").trim().ifBlank { "Sözleşme / Taahhütname" }
            val overallRisk = ContractRiskLevel.fromKey(json.optString("overallRisk", "MEDIUM"))
            val riskScore = json.optInt("riskScore", 50).coerceIn(0, 100)
            val summary = json.optString("summary", "").trim()

            val obligationsArr = json.optJSONArray("keyObligations")
            val keyObligations = buildList {
                if (obligationsArr != null) {
                    for (i in 0 until obligationsArr.length()) {
                        val item = obligationsArr.optString(i, "").trim()
                        if (item.isNotEmpty()) add(item)
                    }
                }
            }.take(6)

            val clausesArr = json.optJSONArray("riskyClauses")
            val riskyClauses = buildList {
                if (clausesArr != null) {
                    for (i in 0 until minOf(clausesArr.length(), 10)) {
                        val obj = clausesArr.optJSONObject(i) ?: continue
                        val title = obj.optString("title", "").trim()
                        val explanation = obj.optString("explanation", "").trim()
                        if (title.isEmpty() && explanation.isEmpty()) continue
                        add(
                            AiContractClause(
                                title = title.ifBlank { "Dikkat Gerektiren Madde" },
                                severity = ContractClauseSeverity.fromKey(obj.optString("severity", "WARNING")),
                                excerpt = obj.optString("excerpt", "").trim(),
                                explanation = explanation,
                                recommendation = obj.optString("recommendation", "").trim()
                            )
                        )
                    }
                }
            }

            val questionsArr = json.optJSONArray("questionsBeforeSigning")
            val questions = buildList {
                if (questionsArr != null) {
                    for (i in 0 until questionsArr.length()) {
                        val q = questionsArr.optString(i, "").trim()
                        if (q.isNotEmpty()) add(q)
                    }
                }
            }.take(5)

            AiContractOutcome.Success(
                AiContractAnalysis(
                    contractType = contractType,
                    overallRisk = overallRisk,
                    riskScore = riskScore,
                    summary = summary,
                    keyObligations = keyObligations,
                    riskyClauses = riskyClauses,
                    questionsBeforeSigning = questions
                )
            )
        } catch (e: TimeoutCancellationException) {
            AiContractOutcome.Error("Sözleşme analizi zaman aşımına uğradı. Lütfen tekrar deneyin.")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Contract analysis failed", e)
            AiContractOutcome.Error(FirebaseRuntimeHelper.friendlyAiErrorMessage(e, "Sözleşme analizi başarısız oldu."))
        } finally {
            if (resized != null && sourceBitmap != null && resized !== sourceBitmap) {
                resized.recycle()
            }
        }
    }

    suspend fun extractSearchablePageOcr(sourceBitmap: Bitmap): AiSearchableOcrOutcome {
        val resized = DocumentImageProcessor.downscaleIfNeeded(sourceBitmap, 1536)
        return try {
            val promptContent = content {
                image(resized)
                text(
                    "Bu taranmış belge sayfasındaki tüm okunabilir metin satırlarını (başlıklar, paragraflar, tablo hücreleri, " +
                        "dipnotlar) eksiksiz oku. Görünmez aranabilir PDF katmanı oluşturmak için hem tam metni (fullText) hem de " +
                        "her satırın/bloğun sayfadaki konumunu 0..1000 normalize koordinatlarla (left, top, right, bottom) JSON olarak döndür. " +
                        "Türkçe karakterleri (ç, ğ, ı, İ, ö, ş, ü) doğru koru."
                )
            }
            val jsonString = runWithFallback(primarySearchableOcrModel, fallbackSearchableOcrModel) { model ->
                val buffer = StringBuilder()
                model.generateContentStream(promptContent).collect { chunk ->
                    buffer.append(chunk.text.orEmpty())
                }
                buffer.toString()
            }
            if (jsonString.isBlank()) {
                return AiSearchableOcrOutcome.Error("Aranabilir PDF için metin çıkarılamadı.")
            }
            val json = JSONObject(jsonString)
            val fullText = json.optString("fullText", "").trim()
            val blocksJson = json.optJSONArray("blocks")
            val blocks = buildList {
                if (blocksJson != null) {
                    for (i in 0 until minOf(blocksJson.length(), 140)) {
                        val obj = blocksJson.optJSONObject(i) ?: continue
                        val lineText = obj.optString("text", "").trim()
                        if (lineText.isEmpty()) continue
                        val left = (obj.optDouble("left", 50.0) / 1000.0).toFloat().coerceIn(0f, 0.96f)
                        val top = (obj.optDouble("top", 50.0) / 1000.0).toFloat().coerceIn(0f, 0.97f)
                        val right = (obj.optDouble("right", 950.0) / 1000.0).toFloat().coerceIn((left + 0.02f).coerceAtMost(1f), 1f)
                        val bottom = (obj.optDouble("bottom", (top * 1000f + 24f).toDouble()) / 1000.0).toFloat()
                            .coerceIn((top + 0.012f).coerceAtMost(1f), 1f)
                        add(OcrTextBlock(text = lineText, left = left, top = top, right = right, bottom = bottom))
                    }
                }
            }
            val resolvedFullText = fullText.ifBlank {
                blocks.joinToString("\n") { it.text }
            }
            AiSearchableOcrOutcome.Success(
                AiSearchablePageOcr(
                    fullText = resolvedFullText,
                    blocks = blocks
                )
            )
        } catch (e: TimeoutCancellationException) {
            AiSearchableOcrOutcome.Error("Sayfa OCR işlemi zaman aşımına uğradı.")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Searchable page OCR failed", e)
            AiSearchableOcrOutcome.Error(FirebaseRuntimeHelper.friendlyAiErrorMessage(e, "Sayfa OCR işlemi başarısız oldu."))
        } finally {
            if (resized !== sourceBitmap) resized.recycle()
        }
    }

    suspend fun draftReplyOrPetition(
        sourceBitmap: Bitmap?,
        extraOcrText: String,
        documentTitle: String,
        purpose: ReplyDraftPurpose,
        tone: ReplyDraftTone,
        userNotes: String
    ): AiReplyDraftOutcome {
        val ocrTrimmed = extraOcrText.trim().take(12_000)
        if (sourceBitmap == null && ocrTrimmed.isEmpty() && userNotes.isBlank()) {
            return AiReplyDraftOutcome.Error("Taslak oluşturmak için belge görseli, metni veya açıklama gereklidir.")
        }
        val resized = sourceBitmap?.let { DocumentImageProcessor.downscaleIfNeeded(it, 1536) }
        return try {
            val promptText = buildString {
                appendLine("Sen deneyimli bir Türkçe resmi yazışma ve dilekçe uzmanısın.")
                appendLine("Kullanıcının taradığı belgeye dayanarak eksiksiz, gönderime hazır Türkçe bir ${purpose.label} taslağı hazırla.")
                appendLine("Üslup: ${tone.label}.")
                if (documentTitle.isNotBlank()) {
                    appendLine("Belge başlığı: $documentTitle")
                }
                if (userNotes.isNotBlank()) {
                    appendLine("Kullanıcının özel talebi / durumu: ${userNotes.trim()}")
                }
                if (ocrTrimmed.isNotEmpty()) {
                    appendLine()
                    appendLine("Belgeden çıkarılan metin:")
                    appendLine(ocrTrimmed)
                }
                appendLine()
                appendLine("Kurallar:")
                appendLine("1. Belgede yer alan gerçek tarih, tutar, sözleşme/fatura no veya kurum adını metinde doğru kullan; belgede olmayan kimlik/adres bilgilerini [Ad Soyad], [T.C. Kimlik No], [Adres], [Telefon], [Tarih] şeklinde köşeli parantez içinde bırak.")
                appendLine("2. Resmi dilekçe düzenine uygun (Makam/Muhatap hitabı, Konu, Açıklamalar, Sonuç ve İstem, İmza bloğu) akıcı ve net Türkçe paragraflar yaz.")
                appendLine("3. attachmentsChecklist listesinde gönderirken eklenmesi gereken en fazla 4 belgeyi öner.")
            }

            val promptContent = content {
                if (resized != null) {
                    image(resized)
                }
                text(promptText)
            }

            val jsonString = runWithFallback(primaryReplyDraftModel, fallbackReplyDraftModel) { model ->
                val buffer = StringBuilder()
                model.generateContentStream(promptContent).collect { chunk ->
                    buffer.append(chunk.text.orEmpty())
                }
                buffer.toString()
            }

            if (jsonString.isBlank()) {
                return AiReplyDraftOutcome.Error("Dilekçe/yanıt taslağı boş döndü.")
            }
            val json = JSONObject(jsonString)
            val attachmentsArr = json.optJSONArray("attachmentsChecklist")
            val attachments = buildList {
                if (attachmentsArr != null) {
                    for (i in 0 until attachmentsArr.length()) {
                        val item = attachmentsArr.optString(i, "").trim()
                        if (item.isNotEmpty()) add(item)
                    }
                }
            }.take(5)

            AiReplyDraftOutcome.Success(
                AiReplyDraft(
                    subject = json.optString("subject", "").trim().ifBlank { purpose.label },
                    recipientSuggestion = json.optString("recipientSuggestion", "").trim().ifBlank { "İlgili Kurum / Makam" },
                    draftBody = json.optString("draftBody", "").trim(),
                    attachmentsChecklist = attachments,
                    tips = json.optString("tips", "").trim()
                )
            )
        } catch (e: TimeoutCancellationException) {
            AiReplyDraftOutcome.Error("Taslak oluşturma zaman aşımına uğradı. Lütfen tekrar deneyin.")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Reply/petition draft failed", e)
            AiReplyDraftOutcome.Error(FirebaseRuntimeHelper.friendlyAiErrorMessage(e, "Dilekçe/yanıt taslağı oluşturulamadı."))
        } finally {
            if (resized != null && sourceBitmap != null && resized !== sourceBitmap) {
                resized.recycle()
            }
        }
    }

    suspend fun transcribeHandwriting(sourceBitmap: Bitmap): AiHandwritingOutcome {
        val resized = DocumentImageProcessor.downscaleIfNeeded(sourceBitmap, 1600)
        return try {
            val promptContent = content {
                image(resized)
                text(
                    "Bu görseldeki el yazısı notlarını (defter, beyaz tahta, ajanda, post-it vb.) son derece dikkatli oku ve " +
                        "düzgün, temiz, noktalama işaretleri ve paragraf/madde yapısı düzenlenmiş dijital metne dönüştür. " +
                        "Kurallar:\n" +
                        "1. Türkçe karakterleri (ç, ğ, ı, İ, ö, ş, ü) doğru yaz ve orijinal dili koru.\n" +
                        "2. İçeriği uydurma veya değiştirme; sadece yazıyı doğru biçimlendir ve gereksiz satır bölünmelerini birleştir.\n" +
                        "3. Okunması zor veya emin olamadığın kelimeleri uncertainWords dizisinde listele.\n" +
                        "4. Öne çıkan görevleri veya ana maddeleri bulletPoints dizisine çıkar.\n" +
                        "5. Kısa bir başlık (title) ve okunabilirlik notu (readabilityNote) ekle."
                )
            }
            val jsonString = runWithFallback(primaryHandwritingModel, fallbackHandwritingModel) { model ->
                val buffer = StringBuilder()
                model.generateContentStream(promptContent).collect { chunk ->
                    buffer.append(chunk.text.orEmpty())
                }
                buffer.toString()
            }
            if (jsonString.isBlank()) {
                return AiHandwritingOutcome.Error("El yazısından metin çıkarılamadı.")
            }
            val json = JSONObject(jsonString)
            val bulletsArr = json.optJSONArray("bulletPoints")
            val bullets = buildList {
                if (bulletsArr != null) {
                    for (i in 0 until bulletsArr.length()) {
                        val s = bulletsArr.optString(i, "").trim()
                        if (s.isNotEmpty()) add(s)
                    }
                }
            }.take(8)
            val uncertainArr = json.optJSONArray("uncertainWords")
            val uncertain = buildList {
                if (uncertainArr != null) {
                    for (i in 0 until uncertainArr.length()) {
                        val s = uncertainArr.optString(i, "").trim()
                        if (s.isNotEmpty()) add(s)
                    }
                }
            }.take(12)

            AiHandwritingOutcome.Success(
                AiHandwritingResult(
                    title = json.optString("title", "").trim().ifBlank { "El Yazısı Notu" },
                    cleanText = json.optString("cleanText", "").trim(),
                    bulletPoints = bullets,
                    uncertainWords = uncertain,
                    readabilityNote = json.optString("readabilityNote", "").trim()
                )
            )
        } catch (e: TimeoutCancellationException) {
            AiHandwritingOutcome.Error("El yazısı dönüştürme zaman aşımına uğradı. Lütfen tekrar deneyin.")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Handwriting transcription failed", e)
            AiHandwritingOutcome.Error(FirebaseRuntimeHelper.friendlyAiErrorMessage(e, "El yazısı metne dönüştürülemedi."))
        } finally {
            if (resized !== sourceBitmap) resized.recycle()
        }
    }

    suspend fun extractTasksFromNotes(
        notesText: String,
        title: String = ""
    ): AiHandwritingTasksOutcome {
        val clean = notesText.trim().take(10_000)
        if (clean.isBlank()) {
            return AiHandwritingTasksOutcome.Error("Görev çıkarmak için metin boş olamaz.")
        }
        val todayIso = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US).format(java.util.Date())
        return try {
            val promptText = buildString {
                appendLine("Aşağıdaki el yazısı veya toplantı notlarını incele. Tüm yapılacak görevleri, takip maddelerini, randevuları ve ödemeleri düzenli bir görev listesi ve takvim öğesi olarak çıkar.")
                appendLine("Bugünün tarihi: $todayIso")
                if (title.isNotBlank()) appendLine("Not başlığı: $title")
                appendLine()
                appendLine("Metin:")
                appendLine(clean)
                appendLine()
                appendLine("Kurallar:")
                appendLine("1. Başlıklar kısa, eylem odaklı ve Türkçe olsun.")
                appendLine("2. Metinde tarih/gün (örn. yarın, gelecek pazartesi, 25 Mayıs) varsa yyyy-MM-dd olarak dueDateIso alanına yaz; tarih yoksa dueDateIso boş kalsın.")
                appendLine("3. Saat varsa HH:mm olarak timeText alanına yaz; yoksa boş kalsın.")
                appendLine("4. Acil/son tarih/ödeme/kritik işler için priority = HIGH, olağan takip için MEDIUM, bilgi/düşük öncelik için NORMAL seç.")
                appendLine("5. Sadece metinde gerçekten geçen maddeleri çıkar, uydurma madde ekleme.")
            }
            val jsonString = runWithFallback(primaryHandwritingTasksModel, fallbackHandwritingTasksModel) { model ->
                val buffer = StringBuilder()
                model.generateContentStream(content { text(promptText) }).collect { chunk ->
                    buffer.append(chunk.text.orEmpty())
                }
                buffer.toString()
            }
            if (jsonString.isBlank()) {
                return AiHandwritingTasksOutcome.Error("Görev analizi boş yanıt döndürdü.")
            }
            val json = JSONObject(jsonString)
            val arr = json.optJSONArray("tasks")
            val tasks = buildList {
                if (arr != null) {
                    for (i in 0 until arr.length()) {
                        val o = arr.optJSONObject(i) ?: continue
                        val taskTitle = o.optString("title", "").trim()
                        if (taskTitle.isBlank()) continue
                        val rawDate = o.optString("dueDateIso", "").trim()
                        val validDate = if (rawDate.isNotBlank() && CalendarEventHelper.parseIsoDateToMillis(rawDate) != null) rawDate else ""
                        add(
                            HandwritingTaskItem(
                                id = "hw_task_${i}_${taskTitle.hashCode()}",
                                title = taskTitle,
                                dueDateIso = validDate,
                                timeText = o.optString("timeText", "").trim(),
                                priority = TaskPriority.fromKey(o.optString("priority", "NORMAL")),
                                notes = o.optString("notes", "").trim()
                            )
                        )
                    }
                }
            }.take(20)
            AiHandwritingTasksOutcome.Success(tasks)
        } catch (e: TimeoutCancellationException) {
            AiHandwritingTasksOutcome.Error("Görev çıkarma zaman aşımına uğradı.")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Task extraction from notes failed", e)
            AiHandwritingTasksOutcome.Error(FirebaseRuntimeHelper.friendlyAiErrorMessage(e, "Görevler çıkarılamadı."))
        }
    }

    suspend fun generateHandwritingSummaryAndChecklist(
        notesText: String,
        title: String = ""
    ): AiHandwritingSummaryOutcome {
        val clean = notesText.trim().take(12_000)
        if (clean.isBlank()) {
            return AiHandwritingSummaryOutcome.Error("Özet ve kontrol listesi için metin boş olamaz.")
        }
        return try {
            val promptText = buildString {
                appendLine("Aşağıdaki el yazısı notlarını düzenle. Dağınık cümleleri akıcı ve temiz bir DÜZENLİ ÖZET haline getir, ana çıkarımları listele ve hemen uygulanabilir bir KONTROL LİSTESİ çıkar.")
                if (title.isNotBlank()) appendLine("Not başlığı: $title")
                appendLine()
                appendLine("Not metni:")
                appendLine(clean)
                appendLine()
                appendLine("Kurallar:")
                appendLine("1. headline kısa ve açıklayıcı Türkçe başlık olsun.")
                appendLine("2. executiveSummary 2-4 net cümlede notun bütününü toplasın.")
                appendLine("3. keyTakeaways 3-6 maddelik önemli karar/bilgi listesi olsun.")
                appendLine("4. checklistItems alanındaki her öğe işaretlenebilir kısa bir aksiyon/kontrol maddesi olsun ve group alanında kısa kategori etiketi (örn. Acil, Hazırlık, Takip, Genel) taşısın.")
                appendLine("5. Metinde olmayan bilgi veya tarih uydurma.")
            }
            val jsonString = runWithFallback(primaryHandwritingSummaryModel, fallbackHandwritingSummaryModel) { model ->
                val buffer = StringBuilder()
                model.generateContentStream(content { text(promptText) }).collect { chunk ->
                    buffer.append(chunk.text.orEmpty())
                }
                buffer.toString()
            }
            if (jsonString.isBlank()) {
                return AiHandwritingSummaryOutcome.Error("Düzenli özet yanıtı boş döndü.")
            }
            val json = JSONObject(jsonString)
            val takeArr = json.optJSONArray("keyTakeaways")
            val takeaways = buildList {
                if (takeArr != null) {
                    for (i in 0 until minOf(takeArr.length(), 8)) {
                        val s = takeArr.optString(i, "").trim()
                        if (s.isNotEmpty()) add(s)
                    }
                }
            }
            val checkArr = json.optJSONArray("checklistItems")
            val checklist = buildList {
                if (checkArr != null) {
                    for (i in 0 until minOf(checkArr.length(), 15)) {
                        val o = checkArr.optJSONObject(i) ?: continue
                        val text = o.optString("text", "").trim()
                        if (text.isEmpty()) continue
                        add(
                            HandwritingChecklistItem(
                                id = "hw_chk_${i}_${text.hashCode()}",
                                text = text,
                                group = o.optString("group", "").trim()
                            )
                        )
                    }
                }
            }
            val result = HandwritingSummaryResult(
                headline = json.optString("headline", "").trim().ifBlank { title.ifBlank { "Düzenli Not Özeti" } },
                executiveSummary = json.optString("executiveSummary", "").trim(),
                keyTakeaways = takeaways,
                checklistItems = checklist
            )
            if (result.executiveSummary.isBlank() && result.checklistItems.isEmpty() && result.keyTakeaways.isEmpty()) {
                return AiHandwritingSummaryOutcome.Error("Notlardan özet veya kontrol listesi üretilemedi.")
            }
            AiHandwritingSummaryOutcome.Success(result)
        } catch (e: TimeoutCancellationException) {
            AiHandwritingSummaryOutcome.Error("Özet ve kontrol listesi zaman aşımına uğradı.")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Handwriting summary failed", e)
            AiHandwritingSummaryOutcome.Error(FirebaseRuntimeHelper.friendlyAiErrorMessage(e, "Düzenli özet oluşturulamadı."))
        }
    }

    suspend fun extractDeadlines(
        sourceBitmap: Bitmap?,
        extraOcrText: String = "",
        documentTitle: String = ""
    ): AiDeadlineOutcome {
        val ocrTrimmed = extraOcrText.trim().take(10_000)
        if (sourceBitmap == null && ocrTrimmed.isEmpty()) {
            return AiDeadlineOutcome.Error("Tarih analizi için belge görseli veya metni gereklidir.")
        }
        val resized = sourceBitmap?.let { DocumentImageProcessor.downscaleIfNeeded(it, 1536) }
        return try {
            val promptText = buildString {
                appendLine("Bu belgeyi incele ve tüm önemli tarihleri, son kullanma / geçerlilik bitiş tarihlerini, yenileme, son ödeme, fesih ihbarı veya randevu tarihlerini Türkçe olarak çıkar.")
                if (documentTitle.isNotBlank()) {
                    appendLine("Belge başlığı: $documentTitle")
                }
                if (ocrTrimmed.isNotEmpty()) {
                    appendLine()
                    appendLine("Belgeden çıkarılan metin:")
                    appendLine(ocrTrimmed)
                }
                appendLine()
                appendLine("Kurallar:")
                appendLine("1. Tarihleri mutlaka yyyy-MM-dd formatında yaz (örn. 2027-05-14). Ay/yıl belliyse ve gün yoksa ayın 1'ini kullan.")
                appendLine("2. Sadece belgeye göre gerçek tarihleri döndür, tahmini tarih uydurma.")
                appendLine("3. eventType alanı EXPIRY, RENEWAL, PAYMENT, APPOINTMENT, NOTICE veya OTHER olmalıdır.")
                appendLine("4. Pasaport/kimlik/sigorta/garanti bitişi için suggestedReminderDaysBefore değerini 30, fatura son ödeme için 3, randevu için 1 öner.")
            }
            val promptContent = content {
                if (resized != null) image(resized)
                text(promptText)
            }
            val jsonString = runWithFallback(primaryDeadlineModel, fallbackDeadlineModel) { model ->
                val buffer = StringBuilder()
                model.generateContentStream(promptContent).collect { chunk ->
                    buffer.append(chunk.text.orEmpty())
                }
                buffer.toString()
            }
            if (jsonString.isBlank()) {
                return AiDeadlineOutcome.Error("Tarih analizi boş yanıt döndürdü.")
            }
            val json = JSONObject(jsonString)
            val arr = json.optJSONArray("events")
            val events = buildList {
                if (arr != null) {
                    for (i in 0 until arr.length()) {
                        val o = arr.optJSONObject(i) ?: continue
                        val dateIso = o.optString("dateIso", "").trim()
                        if (dateIso.isBlank() || CalendarEventHelper.parseIsoDateToMillis(dateIso) == null) continue
                        add(
                            AiExtractedDeadline(
                                title = o.optString("title", "").trim().ifBlank { "Belge Tarihi" },
                                eventType = DeadlineEventType.fromKey(o.optString("eventType", "OTHER")),
                                dateIso = dateIso,
                                timeText = o.optString("timeText", "").trim(),
                                notes = o.optString("notes", "").trim(),
                                suggestedReminderDaysBefore = o.optInt("suggestedReminderDaysBefore", 7).coerceIn(0, 90)
                            )
                        )
                    }
                }
            }.sortedBy { it.dateIso }

            AiDeadlineOutcome.Success(
                AiDeadlineAnalysis(
                    documentSummary = json.optString("documentSummary", "").trim(),
                    detectedCategoryHint = json.optString("detectedCategoryHint", "").trim(),
                    events = events
                )
            )
        } catch (e: TimeoutCancellationException) {
            AiDeadlineOutcome.Error("Tarih analizi zaman aşımına uğradı.")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Deadline extraction failed", e)
            AiDeadlineOutcome.Error(FirebaseRuntimeHelper.friendlyAiErrorMessage(e, "Tarihler analiz edilemedi."))
        } finally {
            if (resized != null && sourceBitmap != null && resized !== sourceBitmap) {
                resized.recycle()
            }
        }
    }

    suspend fun compareDocuments(
        bitmapA: Bitmap?,
        textA: String,
        titleA: String,
        bitmapB: Bitmap?,
        textB: String,
        titleB: String
    ): AiCompareOutcome {
        val cleanTextA = textA.trim().take(10_000)
        val cleanTextB = textB.trim().take(10_000)
        if ((bitmapA == null && cleanTextA.isEmpty()) || (bitmapB == null && cleanTextB.isEmpty())) {
            return AiCompareOutcome.Error("Karşılaştırma için her iki belgede de görsel veya metin bulunmalıdır.")
        }
        val resizedA = bitmapA?.let { DocumentImageProcessor.downscaleIfNeeded(it, 1280) }
        val resizedB = bitmapB?.let { DocumentImageProcessor.downscaleIfNeeded(it, 1280) }
        return try {
            val promptText = buildString {
                appendLine("Aşağıdaki iki belgeyi (Belge A: Eski/İlk Sürüm, Belge B: Yeni/İkinci Sürüm) dikkatlice karşılaştır ve aralarındaki tüm anlamlı farkları Türkçe olarak çıkar.")
                appendLine("Özellikle fiyat/tutar, tarih, süre, ceza, sorumluluk, adres, isim, IBAN, madde ekleme/silme ve koşul değişikliklerini kaçırma.")
                appendLine()
                appendLine("Belge A Başlık: ${titleA.ifBlank { "Belge A (Eski)" }}")
                if (cleanTextA.isNotEmpty()) {
                    appendLine("Belge A Metni:")
                    appendLine(cleanTextA)
                }
                appendLine()
                appendLine("Belge B Başlık: ${titleB.ifBlank { "Belge B (Yeni)" }}")
                if (cleanTextB.isNotEmpty()) {
                    appendLine("Belge B Metni:")
                    appendLine(cleanTextB)
                }
                appendLine()
                appendLine("Kurallar:")
                appendLine("1. changeType değeri MODIFIED, ADDED veya REMOVED olmalıdır.")
                appendLine("2. importance değeri HIGH (kritik: tutar/tarih/hak/ceza/yükümlülük), MEDIUM veya LOW olmalıdır.")
                appendLine("3. similarityScore 0 ile 100 arasında tam sayı olmalıdır.")
                appendLine("4. Önemsiz boşluk veya küçük yazım farklarını raporlama; yalnızca anlamlı farkları listele.")
            }

            val promptContent = content {
                if (resizedA != null) {
                    text("Belge A görseli:")
                    image(resizedA)
                }
                if (resizedB != null) {
                    text("Belge B görseli:")
                    image(resizedB)
                }
                text(promptText)
            }

            val jsonString = runWithFallback(primaryCompareModel, fallbackCompareModel) { model ->
                val buffer = StringBuilder()
                model.generateContentStream(promptContent).collect { chunk ->
                    buffer.append(chunk.text.orEmpty())
                }
                buffer.toString()
            }
            if (jsonString.isBlank()) {
                return AiCompareOutcome.Error("Karşılaştırma sonucu boş döndü.")
            }

            val json = JSONObject(jsonString)
            val arr = json.optJSONArray("changes")
            val changes = buildList {
                if (arr != null) {
                    for (i in 0 until arr.length()) {
                        val o = arr.optJSONObject(i) ?: continue
                        add(
                            DocumentDiffItem(
                                sectionTitle = o.optString("sectionTitle", "").trim().ifBlank { "Madde ${i + 1}" },
                                changeType = DiffChangeType.fromKey(o.optString("changeType", "MODIFIED")),
                                beforeText = o.optString("beforeText", "").trim(),
                                afterText = o.optString("afterText", "").trim(),
                                impactNote = o.optString("impactNote", "").trim(),
                                importance = DiffImportance.fromKey(o.optString("importance", "MEDIUM"))
                            )
                        )
                    }
                }
            }.sortedBy { item ->
                when (item.importance) {
                    DiffImportance.HIGH -> 0
                    DiffImportance.MEDIUM -> 1
                    DiffImportance.LOW -> 2
                }
            }

            AiCompareOutcome.Success(
                AiDocumentCompareResult(
                    summary = json.optString("summary", "").trim(),
                    similarityScore = json.optInt("similarityScore", 0).coerceIn(0, 100),
                    riskAssessment = json.optString("riskAssessment", "").trim(),
                    changes = changes
                )
            )
        } catch (e: TimeoutCancellationException) {
            AiCompareOutcome.Error("Belge karşılaştırma zaman aşımına uğradı. Lütfen tekrar deneyin.")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Document comparison failed", e)
            AiCompareOutcome.Error(FirebaseRuntimeHelper.friendlyAiErrorMessage(e, "Belgeler karşılaştırılamadı."))
        } finally {
            if (resizedA != null && bitmapA != null && resizedA !== bitmapA) resizedA.recycle()
            if (resizedB != null && bitmapB != null && resizedB !== bitmapB) resizedB.recycle()
        }
    }

    suspend fun generateTargetedStudyPack(
        sourceBitmap: Bitmap?,
        extraOcrText: String = "",
        documentTitle: String = "",
        weakTopics: List<String>,
        missedQuestions: List<String>,
        flashcardCount: Int = 5,
        quizCount: Int = 4
    ): AiStudyPackOutcome {
        val cleanText = extraOcrText.trim().take(10_000)
        if (sourceBitmap == null && cleanText.isEmpty() && weakTopics.isEmpty() && missedQuestions.isEmpty()) {
            return AiStudyPackOutcome.Error("Pekiştirme üretmek için belge veya zorlanılan konu bilgisi gereklidir.")
        }
        val resized = sourceBitmap?.let { DocumentImageProcessor.downscaleIfNeeded(it, 1536) }
        return try {
            val promptText = buildString {
                appendLine("Öğrencinin zorlandığı veya yanlış yanıtladığı konulara özel Türkçe PEKİŞTİRME çalışma seti ve sade konu anlatımı oluştur.")
                if (documentTitle.isNotBlank()) appendLine("Belge başlığı: $documentTitle")
                if (weakTopics.isNotEmpty()) {
                    appendLine()
                    appendLine("Zorlanılan kart / konu başlıkları:")
                    weakTopics.take(12).forEach { appendLine("- $it") }
                }
                if (missedQuestions.isNotEmpty()) {
                    appendLine()
                    appendLine("Yanlış yanıtlanan test soruları:")
                    missedQuestions.take(10).forEach { appendLine("- $it") }
                }
                if (cleanText.isNotEmpty()) {
                    appendLine()
                    appendLine("Kaynak ders metni:")
                    appendLine(cleanText)
                }
                appendLine()
                appendLine("Kurallar:")
                appendLine("1. title alanında 'Pekiştirme: ...' şeklinde odak başlığı ver.")
                appendLine("2. overview alanında zorlanılan noktaları en sade, akılda kalıcı ve adım adım dille açıkla (3-5 net cümle).")
                appendLine("3. Tam olarak $flashcardCount adet hedefe yönelik yeni pekiştirme kartı üret (front: soru/ipucu, back: akılda kalıcı net açıklama, topic: alt başlık).")
                appendLine("4. Tam olarak $quizCount adet önceki sorulardan farklı, 4 şıklı yeni çoktan seçmeli test sorusu üret; her soruya öğretici explanation ekle.")
            }

            val promptContent = content {
                if (resized != null) image(resized)
                text(promptText)
            }

            val jsonString = runWithFallback(primaryStudyPackModel, fallbackStudyPackModel) { model ->
                val buffer = StringBuilder()
                model.generateContentStream(promptContent).collect { chunk ->
                    buffer.append(chunk.text.orEmpty())
                }
                buffer.toString()
            }
            if (jsonString.isBlank()) {
                return AiStudyPackOutcome.Error("Pekiştirme seti yanıtı boş döndü.")
            }
            val json = JSONObject(jsonString)
            val cardsArr = json.optJSONArray("flashcards")
            val flashcards = buildList {
                if (cardsArr != null) {
                    for (i in 0 until cardsArr.length()) {
                        val o = cardsArr.optJSONObject(i) ?: continue
                        val front = o.optString("front", "").trim()
                        val back = o.optString("back", "").trim()
                        if (front.isNotEmpty() && back.isNotEmpty()) {
                            add(
                                StudyFlashcard(
                                    front = front,
                                    back = back,
                                    topic = o.optString("topic", "").trim()
                                )
                            )
                        }
                    }
                }
            }
            val quizArr = json.optJSONArray("quizQuestions")
            val quizQuestions = buildList {
                if (quizArr != null) {
                    for (i in 0 until quizArr.length()) {
                        val o = quizArr.optJSONObject(i) ?: continue
                        val q = o.optString("question", "").trim()
                        val optArr = o.optJSONArray("options") ?: continue
                        val opts = buildList {
                            for (j in 0 until optArr.length()) {
                                val opt = optArr.optString(j, "").trim()
                                if (opt.isNotEmpty()) add(opt)
                            }
                        }
                        if (q.isNotEmpty() && opts.size >= 2) {
                            add(
                                StudyQuizQuestion(
                                    question = q,
                                    options = opts.take(4),
                                    correctIndex = o.optInt("correctIndex", 0).coerceIn(0, (opts.size - 1).coerceAtMost(3)),
                                    explanation = o.optString("explanation", "").trim()
                                )
                            )
                        }
                    }
                }
            }
            if (flashcards.isEmpty() && quizQuestions.isEmpty()) {
                return AiStudyPackOutcome.Error("Bu konular için pekiştirme içeriği üretilemedi.")
            }
            AiStudyPackOutcome.Success(
                AiStudyPackResult(
                    title = json.optString("title", "Pekiştirme Çalışma Seti").trim().ifBlank { "Pekiştirme Çalışma Seti" },
                    overview = json.optString("overview", "").trim(),
                    flashcards = flashcards,
                    quizQuestions = quizQuestions
                )
            )
        } catch (e: TimeoutCancellationException) {
            AiStudyPackOutcome.Error("Pekiştirme üretimi zaman aşımına uğradı.")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Targeted study pack generation failed", e)
            AiStudyPackOutcome.Error(FirebaseRuntimeHelper.friendlyAiErrorMessage(e, "Pekiştirme seti oluşturulamadı."))
        } finally {
            if (resized !== sourceBitmap) resized?.recycle()
        }
    }

    suspend fun generateStudyPack(
        sourceBitmap: Bitmap?,
        extraOcrText: String = "",
        documentTitle: String = "",
        flashcardCount: Int = 8,
        quizCount: Int = 5
    ): AiStudyPackOutcome {
        val cleanText = extraOcrText.trim().take(12_000)
        if (sourceBitmap == null && cleanText.isEmpty()) {
            return AiStudyPackOutcome.Error("Çalışma kartı üretmek için belge görseli veya metni gereklidir.")
        }
        val resized = sourceBitmap?.let { DocumentImageProcessor.downscaleIfNeeded(it, 1536) }
        return try {
            val promptText = buildString {
                appendLine("Bu ders notunu, kitap sayfasını veya eğitim belgesini incele ve Türkçe olarak eksiksiz bir çalışma seti (çalışma kartları + çoktan seçmeli test soruları) oluştur.")
                if (documentTitle.isNotBlank()) {
                    appendLine("Belge başlığı: $documentTitle")
                }
                if (cleanText.isNotEmpty()) {
                    appendLine()
                    appendLine("Belgeden çıkarılan metin:")
                    appendLine(cleanText)
                }
                appendLine()
                appendLine("Kurallar:")
                appendLine("1. Tam olarak $flashcardCount adet öğretici çalışma kartı (front: soru/kavram, back: kısa net cevap, topic: alt başlık) üret.")
                appendLine("2. Tam olarak $quizCount adet 4 şıklı çoktan seçmeli test sorusu üret. Her soruda tam 4 seçenek ve 0..3 arası correctIndex olsun.")
                appendLine("3. Sadece belge içeriğine dayanan doğru bilgiler kullan, uydurma bilgi ekleme.")
                appendLine("4. Her test sorusuna 1 cümlelik açıklayıcı explanation ekle.")
            }

            val promptContent = content {
                if (resized != null) image(resized)
                text(promptText)
            }

            val jsonString = runWithFallback(primaryStudyPackModel, fallbackStudyPackModel) { model ->
                val buffer = StringBuilder()
                model.generateContentStream(promptContent).collect { chunk ->
                    buffer.append(chunk.text.orEmpty())
                }
                buffer.toString()
            }
            if (jsonString.isBlank()) {
                return AiStudyPackOutcome.Error("Çalışma seti yanıtı boş döndü.")
            }

            val json = JSONObject(jsonString)
            val cardsArr = json.optJSONArray("flashcards")
            val flashcards = buildList {
                if (cardsArr != null) {
                    for (i in 0 until cardsArr.length()) {
                        val o = cardsArr.optJSONObject(i) ?: continue
                        val front = o.optString("front", "").trim()
                        val back = o.optString("back", "").trim()
                        if (front.isNotEmpty() && back.isNotEmpty()) {
                            add(
                                StudyFlashcard(
                                    front = front,
                                    back = back,
                                    topic = o.optString("topic", "").trim()
                                )
                            )
                        }
                    }
                }
            }

            val quizArr = json.optJSONArray("quizQuestions")
            val quizQuestions = buildList {
                if (quizArr != null) {
                    for (i in 0 until quizArr.length()) {
                        val o = quizArr.optJSONObject(i) ?: continue
                        val q = o.optString("question", "").trim()
                        val optArr = o.optJSONArray("options") ?: continue
                        val opts = buildList {
                            for (j in 0 until optArr.length()) {
                                val opt = optArr.optString(j, "").trim()
                                if (opt.isNotEmpty()) add(opt)
                            }
                        }
                        if (q.isNotEmpty() && opts.size >= 2) {
                            add(
                                StudyQuizQuestion(
                                    question = q,
                                    options = opts.take(4),
                                    correctIndex = o.optInt("correctIndex", 0).coerceIn(0, (opts.size - 1).coerceAtMost(3)),
                                    explanation = o.optString("explanation", "").trim()
                                )
                            )
                        }
                    }
                }
            }

            if (flashcards.isEmpty() && quizQuestions.isEmpty()) {
                return AiStudyPackOutcome.Error("Bu belgeden yeterli soru veya çalışma kartı çıkarılamadı.")
            }

            AiStudyPackOutcome.Success(
                AiStudyPackResult(
                    title = json.optString("title", "").trim().ifBlank { documentTitle.ifBlank { "Çalışma Seti" } },
                    overview = json.optString("overview", "").trim(),
                    flashcards = flashcards,
                    quizQuestions = quizQuestions
                )
            )
        } catch (e: TimeoutCancellationException) {
            AiStudyPackOutcome.Error("Çalışma seti oluşturma zaman aşımına uğradı. Lütfen tekrar deneyin.")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Study pack generation failed", e)
            AiStudyPackOutcome.Error(FirebaseRuntimeHelper.friendlyAiErrorMessage(e, "Çalışma seti oluşturulamadı."))
        } finally {
            if (resized != null && sourceBitmap != null && resized !== sourceBitmap) {
                resized.recycle()
            }
        }
    }

    suspend fun generateMultipleChoiceQuiz(
        sourceBitmap: Bitmap?,
        extraOcrText: String = "",
        documentTitle: String = "",
        quizCount: Int = 8,
        difficultyLabel: String = "Orta"
    ): AiStudyPackOutcome {
        val cleanText = extraOcrText.trim().take(14_000)
        if (sourceBitmap == null && cleanText.isEmpty()) {
            return AiStudyPackOutcome.Error("Quiz oluşturmak için belge görseli veya metin gereklidir.")
        }
        val clampedCount = quizCount.coerceIn(3, 15)
        val resized = sourceBitmap?.let { DocumentImageProcessor.downscaleIfNeeded(it, 1536) }
        return try {
            val promptText = buildString {
                appendLine("Bu belge veya ders/toplantı notunu dikkatle analiz et ve Türkçe olarak tam $clampedCount adet çoktan seçmeli quiz sorusu üret.")
                appendLine("Zorluk seviyesi: $difficultyLabel")
                if (documentTitle.isNotBlank()) {
                    appendLine("Kaynak başlık: $documentTitle")
                }
                if (cleanText.isNotEmpty()) {
                    appendLine()
                    appendLine("İçerik metni:")
                    appendLine(cleanText)
                }
                appendLine()
                appendLine("Kurallar:")
                appendLine("1. flashcards dizisine en fazla 3 adet kısa özet kavram kartı ekle (asıl odak quizQuestions olsun).")
                appendLine("2. quizQuestions dizisinde TAM OLARAK $clampedCount adet 4 şıklı çoktan seçmeli soru üret.")
                appendLine("3. Her soruda options tam 4 gerçekçi şık içersin, correctIndex 0..3 arası olsun.")
                appendLine("4. Doğru şıkları dengeli dağıt; her soruda tek bir kesin doğru yanıt olsun.")
                appendLine("5. Her sorunun explanation alanında neden doğru olduğunu 1-2 net cümleyle açıkla.")
                appendLine("6. Sadece verilen metin veya görselde geçen bilgilere dayan, uydurma bilgi ekleme.")
            }

            val promptContent = content {
                if (resized != null) image(resized)
                text(promptText)
            }

            val jsonString = runWithFallback(primaryStudyPackModel, fallbackStudyPackModel) { model ->
                val buffer = StringBuilder()
                model.generateContentStream(promptContent).collect { chunk ->
                    buffer.append(chunk.text.orEmpty())
                }
                buffer.toString()
            }
            if (jsonString.isBlank()) {
                return AiStudyPackOutcome.Error("Quiz yanıtı boş döndü.")
            }

            val json = JSONObject(jsonString)
            val cardsArr = json.optJSONArray("flashcards")
            val flashcards = buildList {
                if (cardsArr != null) {
                    for (i in 0 until cardsArr.length()) {
                        val o = cardsArr.optJSONObject(i) ?: continue
                        val front = o.optString("front", "").trim()
                        val back = o.optString("back", "").trim()
                        if (front.isNotEmpty() && back.isNotEmpty()) {
                            add(
                                StudyFlashcard(
                                    front = front,
                                    back = back,
                                    topic = o.optString("topic", "").trim()
                                )
                            )
                        }
                    }
                }
            }

            val quizArr = json.optJSONArray("quizQuestions")
            val quizQuestions = buildList {
                if (quizArr != null) {
                    for (i in 0 until quizArr.length()) {
                        val o = quizArr.optJSONObject(i) ?: continue
                        val q = o.optString("question", "").trim()
                        val optArr = o.optJSONArray("options") ?: continue
                        val opts = buildList {
                            for (j in 0 until optArr.length()) {
                                val opt = optArr.optString(j, "").trim()
                                if (opt.isNotEmpty()) add(opt)
                            }
                        }
                        if (q.isNotEmpty() && opts.size >= 2) {
                            add(
                                StudyQuizQuestion(
                                    question = q,
                                    options = opts.take(4),
                                    correctIndex = o.optInt("correctIndex", 0).coerceIn(0, (opts.size - 1).coerceAtMost(3)),
                                    explanation = o.optString("explanation", "").trim()
                                )
                            )
                        }
                    }
                }
            }

            if (quizQuestions.isEmpty()) {
                return AiStudyPackOutcome.Error("Bu içerikten çoktan seçmeli soru üretilemedi.")
            }

            AiStudyPackOutcome.Success(
                AiStudyPackResult(
                    title = json.optString("title", "").trim().ifBlank {
                        if (documentTitle.isNotBlank()) "$documentTitle — Quiz ($difficultyLabel)" else "Çoktan Seçmeli Quiz"
                    },
                    overview = json.optString("overview", "").trim(),
                    flashcards = flashcards,
                    quizQuestions = quizQuestions
                )
            )
        } catch (e: TimeoutCancellationException) {
            AiStudyPackOutcome.Error("Quiz oluşturma zaman aşımına uğradı. Lütfen tekrar deneyin.")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Multiple-choice quiz generation failed", e)
            AiStudyPackOutcome.Error(FirebaseRuntimeHelper.friendlyAiErrorMessage(e, "Quiz oluşturulamadı."))
        } finally {
            if (resized != null && sourceBitmap != null && resized !== sourceBitmap) {
                resized.recycle()
            }
        }
    }

    suspend fun simplifyToPlainTurkish(
        sourceBitmap: Bitmap?,
        extraOcrText: String = "",
        documentTitle: String = "",
        domain: PlainLanguageDomain = PlainLanguageDomain.GENERAL
    ): AiPlainLanguageOutcome {
        val cleanText = extraOcrText.trim().take(12_000)
        if (sourceBitmap == null && cleanText.isEmpty()) {
            return AiPlainLanguageOutcome.Error("Sadeleştirmek için belge görseli veya metni gereklidir.")
        }
        val resized = sourceBitmap?.let { DocumentImageProcessor.downscaleIfNeeded(it, 1536) }
        return try {
            val domainInstruction = when (domain) {
                PlainLanguageDomain.LEGAL -> "Hukuki terimleri, hak/yükümlülük, süre ve ceza maddelerini herkesin anlayacağı sade günlük Türkçeye çevir. Gerekirse avukata sorulacak soruları ekle."
                PlainLanguageDomain.MEDICAL -> "Tıbbi/laboratuvar terimlerini ve bulguları anlaşılır, sakin ve sade Türkçeyle açıkla. Kesin teşhis koyma ve doktora sorulacak soruları ekle."
                PlainLanguageDomain.FINANCE -> "Banka, kredi, faiz, masraf ve ödeme koşullarını net ve sade Türkçeyle açıkla. Dikkat edilmesi gereken ücret/taahhüt maddelerini öne çıkar."
                PlainLanguageDomain.GENERAL -> "Belgedeki karmaşık ifadeleri herkesin ilk okuyuşta anlayacağı sade ve akıcı bir Türkçeyle özetle."
            }
            val promptText = buildString {
                appendLine("Bu belgeyi incele ve aşağıdaki hedefe göre sade Türkçeye çevir:")
                appendLine(domainInstruction)
                if (documentTitle.isNotBlank()) {
                    appendLine("Belge başlığı: $documentTitle")
                }
                if (cleanText.isNotEmpty()) {
                    appendLine()
                    appendLine("Belgeden çıkarılan metin:")
                    appendLine(cleanText)
                }
                appendLine()
                appendLine("Kurallar:")
                appendLine("1. plainSummary alanında ağdalı/teknik kelimelerden kaçın, günlük Türkçe kullan.")
                appendLine("2. Belgede geçen zor/teknik terimleri glossary listesinde sade karşılıklarıyla açıkla.")
                appendLine("3. Belgede olmayan sayı, teşhis veya hukuki taahhüt uydurma.")
            }

            val promptContent = content {
                if (resized != null) image(resized)
                text(promptText)
            }

            val jsonString = runWithFallback(primaryPlainLanguageModel, fallbackPlainLanguageModel) { model ->
                val buffer = StringBuilder()
                model.generateContentStream(promptContent).collect { chunk ->
                    buffer.append(chunk.text.orEmpty())
                }
                buffer.toString()
            }
            if (jsonString.isBlank()) {
                return AiPlainLanguageOutcome.Error("Sade anlatım yanıtı boş döndü.")
            }

            val json = JSONObject(jsonString)
            val keyArr = json.optJSONArray("keyPoints")
            val keyPoints = buildList {
                if (keyArr != null) {
                    for (i in 0 until keyArr.length()) {
                        val s = keyArr.optString(i, "").trim()
                        if (s.isNotEmpty()) add(s)
                    }
                }
            }.take(8)

            val glossaryArr = json.optJSONArray("glossary")
            val glossary = buildList {
                if (glossaryArr != null) {
                    for (i in 0 until glossaryArr.length()) {
                        val o = glossaryArr.optJSONObject(i) ?: continue
                        val term = o.optString("term", "").trim()
                        val meaning = o.optString("plainMeaning", "").trim()
                        if (term.isNotEmpty() && meaning.isNotEmpty()) {
                            add(GlossaryTerm(term = term, plainMeaning = meaning))
                        }
                    }
                }
            }.take(10)

            val stepsArr = json.optJSONArray("actionSteps")
            val actionSteps = buildList {
                if (stepsArr != null) {
                    for (i in 0 until stepsArr.length()) {
                        val s = stepsArr.optString(i, "").trim()
                        if (s.isNotEmpty()) add(s)
                    }
                }
            }.take(5)

            AiPlainLanguageOutcome.Success(
                AiPlainLanguageResult(
                    title = json.optString("title", "").trim().ifBlank { documentTitle.ifBlank { "Sade Özet" } },
                    plainSummary = json.optString("plainSummary", "").trim(),
                    keyPoints = keyPoints,
                    glossary = glossary,
                    actionSteps = actionSteps
                )
            )
        } catch (e: TimeoutCancellationException) {
            AiPlainLanguageOutcome.Error("Sadeleştirme zaman aşımına uğradı. Lütfen tekrar deneyin.")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Plain language simplification failed", e)
            AiPlainLanguageOutcome.Error(FirebaseRuntimeHelper.friendlyAiErrorMessage(e, "Belge sadeleştirilemedi."))
        } finally {
            if (resized != null && sourceBitmap != null && resized !== sourceBitmap) {
                resized.recycle()
            }
        }
    }

    suspend fun generatePlainLanguageExamples(
        domain: PlainLanguageDomain,
        title: String,
        result: AiPlainLanguageResult,
        ocrText: String = ""
    ): AiPlainExamplesOutcome {
        return try {
            val promptText = buildString {
                appendLine("Aşağıdaki sade Türkçe belge özetinde kullanıcı için RİSKLİ, YAPTIRIMLI veya ANLAŞILMASI ZOR olan 4 ila 6 noktayı seç ve her biri için gerçek hayattan somut örnekli açıklama üret.")
                appendLine("Belge türü: ${domain.label}")
                if (title.isNotBlank()) appendLine("Belge başlığı: $title")
                appendLine()
                appendLine("Sade özet:")
                appendLine(result.plainSummary)
                if (result.keyPoints.isNotEmpty()) {
                    appendLine()
                    appendLine("Önemli noktalar:")
                    result.keyPoints.forEach { appendLine("- $it") }
                }
                if (result.glossary.isNotEmpty()) {
                    appendLine()
                    appendLine("Zor terimler:")
                    result.glossary.forEach { appendLine("- ${it.term}: ${it.plainMeaning}") }
                }
                if (ocrText.isNotBlank()) {
                    appendLine()
                    appendLine("Belge metni (alıntı için):")
                    appendLine(ocrText.trim().take(6_000))
                }
                appendLine()
                appendLine("Kurallar:")
                appendLine("1. Her öğede excerptOrClause kısa bir madde/ifade/terim olsun.")
                appendLine("2. realLifeExample alanında 'Örneğin...' ile başlayan somut, günlük hayatta yaşanabilecek sade bir senaryo ver (gerekirse basit rakam veya tarihle somutlaştır, ama belgedeki resmi bir veri gibi sunma).")
                appendLine("3. riskLevel yalnızca YUKSEK, ORTA veya BILGI olsun.")
                appendLine("4. Tıbbi veya hukuki kesin teşhis/hüküm verme; açıklayıcı ve sakin ol.")
            }

            val jsonString = runWithFallback(primaryPlainExamplesModel, fallbackPlainExamplesModel) { model ->
                val buffer = StringBuilder()
                model.generateContentStream(content { text(promptText) }).collect { chunk ->
                    buffer.append(chunk.text.orEmpty())
                }
                buffer.toString()
            }
            if (jsonString.isBlank()) {
                return AiPlainExamplesOutcome.Error("Örnekli açıklama yanıtı boş döndü.")
            }
            val json = JSONObject(jsonString)
            val arr = json.optJSONArray("examples")
            val items = buildList {
                if (arr != null) {
                    for (i in 0 until minOf(arr.length(), 8)) {
                        val o = arr.optJSONObject(i) ?: continue
                        val excerpt = o.optString("excerptOrClause", "").trim()
                        val means = o.optString("whatItMeans", "").trim()
                        val example = o.optString("realLifeExample", "").trim()
                        if (excerpt.isEmpty() && example.isEmpty()) continue
                        val rawRisk = o.optString("riskLevel", "ORTA").trim().uppercase()
                        val normalizedRisk = when {
                            rawRisk.contains("YUK") || rawRisk.contains("YÜK") || rawRisk.contains("HIGH") -> "YUKSEK"
                            rawRisk.contains("BIL") || rawRisk.contains("BİL") || rawRisk.contains("LOW") || rawRisk.contains("INFO") -> "BILGI"
                            else -> "ORTA"
                        }
                        add(
                            PlainLanguageExampleItem(
                                excerptOrClause = excerpt.ifBlank { "Belge Maddesi ${i + 1}" },
                                whatItMeans = means,
                                realLifeExample = example,
                                watchOutNote = o.optString("watchOutNote", "").trim(),
                                riskLevel = normalizedRisk
                            )
                        )
                    }
                }
            }
            if (items.isEmpty()) {
                AiPlainExamplesOutcome.Error("Bu belge için örnekli açıklama çıkarılamadı.")
            } else {
                AiPlainExamplesOutcome.Success(items)
            }
        } catch (e: TimeoutCancellationException) {
            AiPlainExamplesOutcome.Error("Örnekli açıklama zaman aşımına uğradı. Lütfen tekrar deneyin.")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Plain language examples failed", e)
            AiPlainExamplesOutcome.Error(FirebaseRuntimeHelper.friendlyAiErrorMessage(e, "Örnekli açıklama üretilemedi."))
        }
    }

    suspend fun generateAudioSummaryScript(
        sourceBitmap: Bitmap?,
        extraOcrText: String = "",
        documentTitle: String = ""
    ): AiAudioSummaryOutcome {
        val cleanText = extraOcrText.trim().take(12_000)
        if (sourceBitmap == null && cleanText.isEmpty()) {
            return AiAudioSummaryOutcome.Error("Sesli özet için belge görseli veya metni gereklidir.")
        }
        val resized = sourceBitmap?.let { DocumentImageProcessor.downscaleIfNeeded(it, 1536) }
        return try {
            val promptText = buildString {
                appendLine("Bu belgeyi incele ve kullanıcının arabada veya yürürken kulaklıkla dinleyebileceği akıcı bir Türkçe sesli özet metni hazırla.")
                if (documentTitle.isNotBlank()) appendLine("Belge başlığı: $documentTitle")
                if (cleanText.isNotEmpty()) {
                    appendLine()
                    appendLine("Belgedeki metin:")
                    appendLine(cleanText)
                }
                appendLine()
                appendLine("Kurallar:")
                appendLine("1. spokenScript alanı sesli okuma için doğal cümlelerle yazılmalı; madde işareti, yıldız, parantez içi sembol kullanma.")
                appendLine("2. Rakamları, önemli tarihleri, tutarları ve yapılması gerekenleri net ama kısa aktar (yaklaşık 35-60 saniye).")
                appendLine("3. Belgede olmayan bilgi uydurma.")
            }
            val promptContent = content {
                if (resized != null) image(resized)
                text(promptText)
            }
            val jsonString = runWithFallback(primaryAudioSummaryModel, fallbackAudioSummaryModel) { model ->
                val buffer = StringBuilder()
                model.generateContentStream(promptContent).collect { chunk ->
                    buffer.append(chunk.text.orEmpty())
                }
                buffer.toString()
            }
            if (jsonString.isBlank()) {
                return AiAudioSummaryOutcome.Error("Sesli özet yanıtı boş döndü.")
            }
            val json = JSONObject(jsonString)
            val script = json.optString("spokenScript", "").trim()
            if (script.isEmpty()) {
                return AiAudioSummaryOutcome.Error("Sesli özet metni üretilemedi.")
            }
            val highlightsArr = json.optJSONArray("highlights")
            val highlights = buildList {
                if (highlightsArr != null) {
                    for (i in 0 until highlightsArr.length()) {
                        val s = highlightsArr.optString(i, "").trim()
                        if (s.isNotEmpty()) add(s)
                    }
                }
            }.take(5)
            val words = script.split(Regex("\\s+")).size
            val estimatedSec = json.optInt("estimatedSeconds", 0).takeIf { it in 10..300 }
                ?: (words / 2.2).toInt().coerceIn(15, 180)
            AiAudioSummaryOutcome.Success(
                AiAudioSummaryResult(
                    title = json.optString("title", "").trim().ifBlank { documentTitle.ifBlank { "Sesli Özet" } },
                    spokenScript = script,
                    highlights = highlights,
                    estimatedSeconds = estimatedSec
                )
            )
        } catch (e: TimeoutCancellationException) {
            AiAudioSummaryOutcome.Error("Sesli özet zaman aşımına uğradı. Lütfen tekrar deneyin.")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Audio summary generation failed", e)
            AiAudioSummaryOutcome.Error(FirebaseRuntimeHelper.friendlyAiErrorMessage(e, "Sesli özet oluşturulamadı."))
        } finally {
            if (resized != null && sourceBitmap != null && resized !== sourceBitmap) {
                resized.recycle()
            }
        }
    }

    suspend fun extractChecklistItems(
        sourceBitmap: Bitmap?,
        extraOcrText: String = "",
        documentTitle: String = ""
    ): AiChecklistExtractOutcome {
        val cleanText = extraOcrText.trim().take(10_000)
        if (sourceBitmap == null && cleanText.isEmpty()) {
            return AiChecklistExtractOutcome.Error("Madde çıkarmak için belge görseli veya metni gereklidir.")
        }
        val resized = sourceBitmap?.let { DocumentImageProcessor.downscaleIfNeeded(it, 1536) }
        return try {
            val promptText = buildString {
                appendLine("Bu belgeye göre kullanıcının yapması gereken somut aksiyon maddelerini (kontrol listesi) çıkar.")
                if (documentTitle.isNotBlank()) appendLine("Belge başlığı: $documentTitle")
                if (cleanText.isNotEmpty()) {
                    appendLine()
                    appendLine("Belgedeki metin:")
                    appendLine(cleanText)
                }
                appendLine("Örnek maddeler: 'Son ödeme tarihine kadar faturayı öde', '2. sayfayı imzalayıp gönder', 'Kimlik fotokopisi ekle'. Kısa ve emir kipiyle 3-8 madde yaz.")
            }
            val promptContent = content {
                if (resized != null) image(resized)
                text(promptText)
            }
            val jsonString = runWithFallback(primaryChecklistModel, fallbackChecklistModel) { model ->
                val buffer = StringBuilder()
                model.generateContentStream(promptContent).collect { chunk ->
                    buffer.append(chunk.text.orEmpty())
                }
                buffer.toString()
            }
            if (jsonString.isBlank()) {
                return AiChecklistExtractOutcome.Error("Kontrol listesi yanıtı boş döndü.")
            }
            val json = JSONObject(jsonString)
            val arr = json.optJSONArray("items")
            val items = buildList {
                if (arr != null) {
                    for (i in 0 until arr.length()) {
                        val s = arr.optString(i, "").trim()
                        if (s.isNotEmpty()) add(s)
                    }
                }
            }.take(8)
            if (items.isEmpty()) {
                return AiChecklistExtractOutcome.Error("Belgeden yapılacak madde bulunamadı.")
            }
            AiChecklistExtractOutcome.Success(items)
        } catch (e: TimeoutCancellationException) {
            AiChecklistExtractOutcome.Error("İşlem zaman aşımına uğradı. Lütfen tekrar deneyin.")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Checklist extraction failed", e)
            AiChecklistExtractOutcome.Error(FirebaseRuntimeHelper.friendlyAiErrorMessage(e, "Kontrol listesi çıkarılamadı."))
        } finally {
            if (resized != null && sourceBitmap != null && resized !== sourceBitmap) {
                resized.recycle()
            }
        }
    }

    suspend fun extractKeyEntities(
        sourceBitmap: Bitmap?,
        extraOcrText: String = "",
        documentTitle: String = ""
    ): AiKeyEntitiesOutcome {
        val cleanText = extraOcrText.trim().take(12_000)
        if (sourceBitmap == null && cleanText.isEmpty()) {
            return AiKeyEntitiesOutcome.Error("Bilgi çıkarmak için belge görseli veya metni gereklidir.")
        }
        val resized = sourceBitmap?.let { DocumentImageProcessor.downscaleIfNeeded(it, 1536) }
        return try {
            val promptText = buildString {
                appendLine("Bu belgede geçen tüm önemli kişi, kurum/firma, tarih, tutar, kimlik/IBAN/referans numarası/iletişim bilgileri ve konumları eksiksiz çıkar.")
                if (documentTitle.isNotBlank()) appendLine("Belge başlığı: $documentTitle")
                if (cleanText.isNotEmpty()) {
                    appendLine()
                    appendLine("Belgedeki metin:")
                    appendLine(cleanText)
                }
                appendLine("Kurallar: Sadece belgede gerçekten yer alan bilgileri ekle, bilgi uydurma. Tarih/tutar/numara açıklamalarını kısa ve net Türkçe yaz.")
            }
            val promptContent = content {
                if (resized != null) image(resized)
                text(promptText)
            }
            val jsonString = runWithFallback(primaryKeyEntitiesModel, fallbackKeyEntitiesModel) { model ->
                val buffer = StringBuilder()
                model.generateContentStream(promptContent).collect { chunk ->
                    buffer.append(chunk.text.orEmpty())
                }
                buffer.toString()
            }
            if (jsonString.isBlank()) {
                return AiKeyEntitiesOutcome.Error("Bilgi çıkarma yanıtı boş döndü.")
            }
            val json = JSONObject(jsonString)

            fun readStrings(key: String, max: Int = 12): List<String> {
                val arr = json.optJSONArray(key) ?: return emptyList()
                return buildList {
                    for (i in 0 until arr.length()) {
                        val s = arr.optString(i, "").trim()
                        if (s.isNotEmpty()) add(s)
                    }
                }.distinct().take(max)
            }

            fun readLabeled(key: String, max: Int = 15): List<AiLabeledValue> {
                val arr = json.optJSONArray(key) ?: return emptyList()
                return buildList {
                    for (i in 0 until arr.length()) {
                        val o = arr.optJSONObject(i) ?: continue
                        val v = o.optString("value", "").trim()
                        val c = o.optString("context", "").trim()
                        if (v.isNotEmpty()) add(AiLabeledValue(value = v, context = c))
                    }
                }.take(max)
            }

            val result = AiKeyEntitiesResult(
                title = json.optString("title", "").trim().ifBlank { documentTitle.ifBlank { "Önemli Bilgiler" } },
                people = readStrings("people"),
                organizations = readStrings("organizations"),
                dates = readLabeled("dates"),
                amounts = readLabeled("amounts"),
                identifiers = readLabeled("identifiers"),
                locations = readStrings("locations", 8)
            )
            if (result.isEmpty) {
                return AiKeyEntitiesOutcome.Error("Belgeden öne çıkan kişi, kurum, tarih veya tutar çıkarılamadı.")
            }
            AiKeyEntitiesOutcome.Success(result)
        } catch (e: TimeoutCancellationException) {
            AiKeyEntitiesOutcome.Error("Bilgi çıkarma zaman aşımına uğradı. Lütfen tekrar deneyin.")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Key entities extraction failed", e)
            AiKeyEntitiesOutcome.Error(FirebaseRuntimeHelper.friendlyAiErrorMessage(e, "Bilgiler çıkarılamadı."))
        } finally {
            if (resized != null && sourceBitmap != null && resized !== sourceBitmap) {
                resized.recycle()
            }
        }
    }

    suspend fun generateQuickMessage(
        sourceBitmap: Bitmap?,
        extraOcrText: String = "",
        documentTitle: String = "",
        channel: QuickMessageChannel = QuickMessageChannel.WHATSAPP,
        tone: QuickMessageTone = QuickMessageTone.FRIENDLY,
        extraNote: String = ""
    ): AiQuickMessageOutcome {
        val cleanText = extraOcrText.trim().take(10_000)
        if (sourceBitmap == null && cleanText.isEmpty() && extraNote.isBlank()) {
            return AiQuickMessageOutcome.Error("Mesaj hazırlamak için belge görseli veya metni gereklidir.")
        }
        val resized = sourceBitmap?.let { DocumentImageProcessor.downscaleIfNeeded(it, 1536) }
        return try {
            val channelRule = when (channel) {
                QuickMessageChannel.WHATSAPP -> "WhatsApp için kısa, akıcı, doğrudan kopyalanıp gönderilebilecek bir mesaj yaz. Gerektiğinde sade madde satırları kullanabilirsin. subject alanı boş olsun."
                QuickMessageChannel.EMAIL -> "Profesyonel bir e-posta konu satırı (subject) ve düzenli, selamlama ve kapanış içeren bir e-posta gövdesi (messageBody) yaz."
                QuickMessageChannel.SHORT_NOTE -> "SMS veya kısa mesaj için en fazla 3-4 cümlelik, öz ve net bir özet yaz. subject alanı boş olsun."
            }
            val toneRule = when (tone) {
                QuickMessageTone.FRIENDLY -> "Ton: samimi, anlaşılır ve hızlı."
                QuickMessageTone.FORMAL -> "Ton: resmi, saygılı ve kurumsal."
                QuickMessageTone.FOLLOW_UP -> "Ton: nazik bir hatırlatma ve takip dili."
            }
            val promptText = buildString {
                appendLine("Bu belgeye göre gönderilmeye hazır bir Türkçe mesaj özeti oluştur.")
                appendLine(channelRule)
                appendLine(toneRule)
                if (documentTitle.isNotBlank()) appendLine("Belge başlığı: $documentTitle")
                if (extraNote.isNotBlank()) appendLine("Kullanıcının ek notu / isteği: ${extraNote.trim()}")
                if (cleanText.isNotEmpty()) {
                    appendLine()
                    appendLine("Belgedeki metin:")
                    appendLine(cleanText)
                }
                appendLine("Önemli tarihleri, tutarları ve yapılması gerekeni net aktar. Belgede olmayan bilgi uydurma.")
            }
            val promptContent = content {
                if (resized != null) image(resized)
                text(promptText)
            }
            val jsonString = runWithFallback(primaryQuickMessageModel, fallbackQuickMessageModel) { model ->
                val buffer = StringBuilder()
                model.generateContentStream(promptContent).collect { chunk ->
                    buffer.append(chunk.text.orEmpty())
                }
                buffer.toString()
            }
            if (jsonString.isBlank()) {
                return AiQuickMessageOutcome.Error("Mesaj özeti boş döndü.")
            }
            val json = JSONObject(jsonString)
            val body = json.optString("messageBody", "").trim()
            if (body.isEmpty()) {
                return AiQuickMessageOutcome.Error("Mesaj metni oluşturulamadı.")
            }
            AiQuickMessageOutcome.Success(
                AiQuickMessageResult(
                    subject = json.optString("subject", "").trim(),
                    messageBody = body,
                    channel = channel,
                    tone = tone
                )
            )
        } catch (e: TimeoutCancellationException) {
            AiQuickMessageOutcome.Error("İşlem zaman aşımına uğradı. Lütfen tekrar deneyin.")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Quick message generation failed", e)
            AiQuickMessageOutcome.Error(FirebaseRuntimeHelper.friendlyAiErrorMessage(e, "Mesaj özeti oluşturulamadı."))
        } finally {
            if (resized != null && sourceBitmap != null && resized !== sourceBitmap) {
                resized.recycle()
            }
        }
    }

    suspend fun extractMeetingMinutes(
        sourceBitmap: Bitmap?,
        extraText: String = "",
        documentTitle: String = "",
        audioBytes: ByteArray? = null,
        audioMimeType: String = "audio/mp4"
    ): AiMeetingMinutesOutcome {
        val cleanText = extraText.trim().take(14_000)
        val hasAudio = audioBytes != null && audioBytes.isNotEmpty()
        if (sourceBitmap == null && cleanText.isEmpty() && !hasAudio) {
            return AiMeetingMinutesOutcome.Error("Analiz için toplantı ses kaydı, görseli veya metni gereklidir.")
        }
        if (audioBytes != null && audioBytes.size > 18 * 1024 * 1024) {
            return AiMeetingMinutesOutcome.Error("Ses kaydı 18 MB sınırını aşıyor. Lütfen daha kısa veya sıkıştırılmış bir ses dosyası seçin.")
        }
        val resized = sourceBitmap?.let { DocumentImageProcessor.downscaleIfNeeded(it, 1536) }
        return try {
            val promptText = buildString {
                if (hasAudio) {
                    appendLine("Bu toplantı ses kaydını dikkatle dinle; konuşmacıları birbirinden ayırarak (diarization) yapılandırılmış Türkçe toplantı tutanağı, karar özeti ve görev listesi çıkar.")
                } else {
                    appendLine("Bu toplantı notunu, tutanağı veya el yazısı sayfa görüntüsünü dikkatle incele ve yapılandırılmış Türkçe toplantı özeti çıkar.")
                }
                if (documentTitle.isNotBlank()) appendLine("Belge / Kayıt başlığı: $documentTitle")
                if (cleanText.isNotEmpty()) {
                    appendLine()
                    appendLine("Ek toplantı metni:")
                    appendLine(cleanText)
                }
                appendLine()
                appendLine("Kurallar:")
                appendLine("1. summary: 2-4 cümlelik net bir yönetici özeti yaz.")
                appendLine("2. speakerTranscript: Ses kaydı veya konuşma varsa konuşmacıları tutarlı etiketlerle ('Konuşmacı 1', 'Konuşmacı 2' veya konuşmada geçen isim/rol) ayırıp zaman damgası (mümkünse '01:15') ve özlü Türkçe beyanlarla sırala.")
                appendLine("3. decisions: Alınan somut kararları maddeler halinde yaz.")
                appendLine("4. actionItems: Yapılacak görevleri (task), varsa sorumluyu (owner) ve varsa hedef tarihi (dueDate) çıkar.")
                appendLine("5. Kaynakta olmayan kişi, karar veya tarih uydurma.")
            }
            val promptContent = content {
                if (audioBytes != null && audioBytes.isNotEmpty()) {
                    val safeMime = FirebaseRuntimeHelper.normalizeAudioMimeType(audioMimeType)
                    inlineData(audioBytes, safeMime)
                }
                if (resized != null) image(resized)
                text(promptText)
            }
            val jsonString = runWithFallback(primaryMeetingMinutesModel, fallbackMeetingMinutesModel) { model ->
                val buffer = StringBuilder()
                model.generateContentStream(promptContent).collect { chunk ->
                    buffer.append(chunk.text.orEmpty())
                }
                buffer.toString()
            }
            if (jsonString.isBlank()) {
                return AiMeetingMinutesOutcome.Error("Toplantı özeti boş döndü.")
            }
            val json = JSONObject(jsonString)

            fun readStringList(key: String, max: Int = 15): List<String> {
                val arr = json.optJSONArray(key) ?: return emptyList()
                return buildList {
                    for (i in 0 until arr.length()) {
                        val v = arr.optString(i, "").trim()
                        if (v.isNotEmpty()) add(v)
                    }
                }.distinct().take(max)
            }

            val actionArr = json.optJSONArray("actionItems")
            val actions = buildList {
                if (actionArr != null) {
                    for (i in 0 until minOf(actionArr.length(), 25)) {
                        val obj = actionArr.optJSONObject(i) ?: continue
                        val task = obj.optString("task", "").trim()
                        if (task.isEmpty()) continue
                        add(
                            MeetingActionItem(
                                task = task,
                                owner = obj.optString("owner", "").trim(),
                                dueDate = obj.optString("dueDate", "").trim()
                            )
                        )
                    }
                }
            }

            val speakerArr = json.optJSONArray("speakerTranscript")
            val speakerSegments = buildList {
                if (speakerArr != null) {
                    for (i in 0 until minOf(speakerArr.length(), 40)) {
                        val obj = speakerArr.optJSONObject(i) ?: continue
                        val statement = obj.optString("statement", "").trim()
                        if (statement.isEmpty()) continue
                        add(
                            MeetingSpeakerSegment(
                                speaker = obj.optString("speaker", "Konuşmacı").trim().ifBlank { "Konuşmacı" },
                                timestamp = obj.optString("timestamp", "").trim(),
                                statement = statement
                            )
                        )
                    }
                }
            }

            val result = AiMeetingMinutesResult(
                title = json.optString("title", "").trim().ifBlank { documentTitle.ifBlank { "Toplantı Özeti" } },
                summary = json.optString("summary", "").trim(),
                attendees = readStringList("attendees", 15),
                decisions = readStringList("decisions", 20),
                actionItems = actions,
                nextMeetingDate = json.optString("nextMeetingDate", "").trim(),
                speakerTranscript = speakerSegments,
                durationHint = json.optString("durationHint", "").trim()
            )
            if (!result.hasContent) {
                return AiMeetingMinutesOutcome.Error("Kaynaktan belirgin bir konuşma, karar veya görev özeti çıkarılamadı.")
            }
            AiMeetingMinutesOutcome.Success(result)
        } catch (e: TimeoutCancellationException) {
            AiMeetingMinutesOutcome.Error("Toplantı analizi zaman aşımına uğradı. Lütfen tekrar deneyin.")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Meeting minutes extraction failed", e)
            AiMeetingMinutesOutcome.Error(FirebaseRuntimeHelper.friendlyAiErrorMessage(e, "Toplantı özeti çıkarılamadı."))
        } finally {
            if (resized != null && sourceBitmap != null && resized !== sourceBitmap) {
                resized.recycle()
            }
        }
    }

    suspend fun analyzeWarrantyAndRights(
        sourceBitmap: Bitmap?,
        extraText: String = "",
        documentTitle: String = ""
    ): AiWarrantyGuideOutcome {
        val cleanText = extraText.trim().take(12_000)
        if (sourceBitmap == null && cleanText.isEmpty()) {
            return AiWarrantyGuideOutcome.Error("Analiz için fatura veya garanti belgesi görseli gereklidir.")
        }
        val resized = sourceBitmap?.let { DocumentImageProcessor.downscaleIfNeeded(it, 1536) }
        return try {
            val promptText = buildString {
                appendLine("Bu fatura, fiş veya garanti belgesini dikkatle incele ve tüketici için sade Türkçe bir garanti, iade ve servis rehberi oluştur.")
                if (documentTitle.isNotBlank()) appendLine("Belge başlığı: $documentTitle")
                if (cleanText.isNotEmpty()) {
                    appendLine()
                    appendLine("Belge metni:")
                    appendLine(cleanText)
                }
                appendLine()
                appendLine("Kurallar:")
                appendLine("1. Belgede yer alan ürün, marka/satıcı, satın alma tarihi, fatura/seri numarası ve iletişim bilgilerini doğru çıkar.")
                appendLine("2. returnRights alanında Türkiye tüketici mevzuatı çerçevesinde genel iade/cayma ve ayıplı mal haklarını sade ve bilgilendirici biçimde özetle (kesin hukuki tavsiye olmadığını kısa belirt).")
                appendLine("3. serviceSteps alanında arıza/iade durumunda izlenecek pratik 3-5 adımı sırala.")
                appendLine("4. Belgede olmayan bilgileri uydurma; bulunamayan tarih/numara alanlarını boş bırak.")
            }
            val promptContent = content {
                if (resized != null) image(resized)
                text(promptText)
            }
            val jsonString = runWithFallback(primaryWarrantyGuideModel, fallbackWarrantyGuideModel) { model ->
                val buffer = StringBuilder()
                model.generateContentStream(promptContent).collect { chunk ->
                    buffer.append(chunk.text.orEmpty())
                }
                buffer.toString()
            }
            if (jsonString.isBlank()) {
                return AiWarrantyGuideOutcome.Error("Garanti rehberi boş döndü.")
            }
            val json = JSONObject(jsonString)

            fun readList(key: String, max: Int = 8): List<String> {
                val arr = json.optJSONArray(key) ?: return emptyList()
                return buildList {
                    for (i in 0 until arr.length()) {
                        val s = arr.optString(i, "").trim()
                        if (s.isNotEmpty()) add(s)
                    }
                }.distinct().take(max)
            }

            AiWarrantyGuideOutcome.Success(
                AiWarrantyGuideResult(
                    productName = json.optString("productName", "").trim().ifBlank { documentTitle.ifBlank { "Ürün / Hizmet" } },
                    brandOrSeller = json.optString("brandOrSeller", "").trim(),
                    purchaseDate = json.optString("purchaseDate", "").trim(),
                    warrantyDuration = json.optString("warrantyDuration", "").trim(),
                    warrantyEndDate = json.optString("warrantyEndDate", "").trim(),
                    serialOrInvoiceNo = json.optString("serialOrInvoiceNo", "").trim(),
                    returnRights = json.optString("returnRights", "").trim(),
                    serviceSteps = readList("serviceSteps"),
                    coverageExclusions = readList("coverageExclusions"),
                    contactInfo = json.optString("contactInfo", "").trim(),
                    recommendedAction = json.optString("recommendedAction", "").trim()
                )
            )
        } catch (e: TimeoutCancellationException) {
            AiWarrantyGuideOutcome.Error("Garanti analizi zaman aşımına uğradı. Lütfen tekrar deneyin.")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Warranty analysis failed", e)
            AiWarrantyGuideOutcome.Error(FirebaseRuntimeHelper.friendlyAiErrorMessage(e, "Garanti rehberi oluşturulamadı."))
        } finally {
            if (resized != null && sourceBitmap != null && resized !== sourceBitmap) {
                resized.recycle()
            }
        }
    }

    suspend fun generatePresentationOutline(
        sourceBitmap: Bitmap?,
        extraText: String = "",
        documentTitle: String = "",
        targetSlides: PresentationSlideCount = PresentationSlideCount.STANDARD_8
    ): AiPresentationOutcome {
        val cleanText = extraText.trim().take(15_000)
        if (sourceBitmap == null && cleanText.isEmpty()) {
            return AiPresentationOutcome.Error("Sunum oluşturmak için belge görseli veya metin gereklidir.")
        }
        val resized = sourceBitmap?.let { DocumentImageProcessor.downscaleIfNeeded(it, 1536) }
        return try {
            val promptText = buildString {
                appendLine("Bu belgeyi incele ve profesyonel, akıcı Türkçe bir sunum slayt planı ile her slayt için konuşma notları üret.")
                appendLine("Hedef slayt sayısı: tam olarak ${targetSlides.count} slayt.")
                if (documentTitle.isNotBlank()) appendLine("Belge başlığı: $documentTitle")
                if (cleanText.isNotEmpty()) {
                    appendLine()
                    appendLine("Belge metni:")
                    appendLine(cleanText)
                }
                appendLine()
                appendLine("Kurallar:")
                appendLine("1. İlk slayt giriş/amaç, orta slaytlar ana bulgular/veriler/öneriler, son slayt ise özet ve aksiyon adımları olsun.")
                appendLine("2. Her slaytın bulletPoints listesinde 3-5 kısa, vurucu madde bulunsun.")
                appendLine("3. visualSuggestion alanında o slayt için grafik, tablo, zaman çizelgesi veya şema önerisi yaz.")
                appendLine("4. speakerNotes alanında sunumu yapan kişinin sahnede/toplantıda okuyabileceği akıcı 2-3 cümlelik konuşma metni yaz.")
                appendLine("5. Belgede olmayan sayı veya iddiaları uydurma; metne sadık kal.")
            }
            val promptContent = content {
                if (resized != null) image(resized)
                text(promptText)
            }
            val jsonString = runWithFallback(primaryPresentationModel, fallbackPresentationModel) { model ->
                val buffer = StringBuilder()
                model.generateContentStream(promptContent).collect { chunk ->
                    buffer.append(chunk.text.orEmpty())
                }
                buffer.toString()
            }
            if (jsonString.isBlank()) {
                return AiPresentationOutcome.Error("Sunum planı boş döndü.")
            }
            val json = JSONObject(jsonString)
            val slidesArr = json.optJSONArray("slides")
            val slides = buildList {
                if (slidesArr != null) {
                    for (i in 0 until minOf(slidesArr.length(), 15)) {
                        val obj = slidesArr.optJSONObject(i) ?: continue
                        val heading = obj.optString("heading", "").trim()
                        val bulletsArr = obj.optJSONArray("bulletPoints")
                        val bullets = buildList {
                            if (bulletsArr != null) {
                                for (j in 0 until minOf(bulletsArr.length(), 8)) {
                                    val b = bulletsArr.optString(j, "").trim()
                                    if (b.isNotEmpty()) add(b)
                                }
                            }
                        }
                        if (heading.isEmpty() && bullets.isEmpty()) continue
                        add(
                            PresentationSlide(
                                slideNumber = obj.optInt("slideNumber", size + 1).coerceAtLeast(1),
                                heading = heading.ifBlank { "Slayt ${size + 1}" },
                                bulletPoints = bullets,
                                visualSuggestion = obj.optString("visualSuggestion", "").trim(),
                                speakerNotes = obj.optString("speakerNotes", "").trim()
                            )
                        )
                    }
                }
            }
            val result = AiPresentationResult(
                title = json.optString("title", "").trim().ifBlank { documentTitle.ifBlank { "Sunum Özeti" } },
                subtitle = json.optString("subtitle", "").trim(),
                targetAudience = json.optString("targetAudience", "").trim(),
                estimatedMinutes = json.optInt("estimatedMinutes", targetSlides.count).coerceIn(1, 60),
                slides = slides.mapIndexed { idx, s -> s.copy(slideNumber = idx + 1) }
            )
            if (!result.hasContent) {
                return AiPresentationOutcome.Error("Belgeden sunum slaytları üretilemedi.")
            }
            AiPresentationOutcome.Success(result)
        } catch (e: TimeoutCancellationException) {
            AiPresentationOutcome.Error("Sunum üretimi zaman aşımına uğradı. Lütfen tekrar deneyin.")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Presentation outline generation failed", e)
            AiPresentationOutcome.Error(FirebaseRuntimeHelper.friendlyAiErrorMessage(e, "Sunum slayt özeti üretilemedi."))
        } finally {
            if (resized != null && sourceBitmap != null && resized !== sourceBitmap) {
                resized.recycle()
            }
        }
    }

    suspend fun generateMultiDocBriefing(
        documents: List<Triple<String, String, Bitmap?>>,
        focusNote: String = ""
    ): AiMultiDocBriefingOutcome {
        if (documents.size < 2) {
            return AiMultiDocBriefingOutcome.Error("Karşılaştırmalı brifing için en az 2 belge seçin.")
        }
        val resizedBitmaps = mutableListOf<Bitmap>()
        return try {
            val promptText = buildString {
                appendLine("Aşağıdaki ${documents.size} belgeyi birlikte incele ve üst düzey yönetici özeti ile karşılaştırmalı brifing hazırla.")
                if (focusNote.isNotBlank()) {
                    appendLine("Kullanıcının özel odak noktası: ${focusNote.trim()}")
                }
                appendLine()
                documents.forEachIndexed { index, (docTitle, docText, _) ->
                    appendLine("--- BELGE ${index + 1}: $docTitle ---")
                    val snippet = docText.trim().take(3000)
                    if (snippet.isNotEmpty()) {
                        appendLine(snippet)
                    } else {
                        appendLine("(OCR metni yok; ekli görseli inceleyin)")
                    }
                    appendLine()
                }
                appendLine("Kurallar:")
                appendLine("1. Belgeleri tek tek özetlemekle kalma; aralarındaki bağlantıları, tutarsızlıkları, toplam tutarları ve ortak tarihleri yakala.")
                appendLine("2. discrepanciesAndRisks listesinde eksik bilgi, çelişen madde veya acil vade/risk varsa açıkça belirt.")
                appendLine("3. documentHighlights listesinde her belge için kısa bir değerlendirme üret.")
                appendLine("4. Tüm metinler akıcı, profesyonel Türkçe olsun; uydurma veri ekleme.")
            }

            val promptContent = content {
                documents.forEach { (_, _, bmp) ->
                    if (bmp != null) {
                        val scaled = DocumentImageProcessor.downscaleIfNeeded(bmp, 1024)
                        if (scaled !== bmp) resizedBitmaps.add(scaled)
                        image(scaled)
                    }
                }
                text(promptText)
            }

            val jsonString = runWithFallback(primaryMultiDocBriefingModel, fallbackMultiDocBriefingModel) { model ->
                val buffer = StringBuilder()
                model.generateContentStream(promptContent).collect { chunk ->
                    buffer.append(chunk.text.orEmpty())
                }
                buffer.toString()
            }

            if (jsonString.isBlank()) {
                return AiMultiDocBriefingOutcome.Error("Yönetici brifingi boş döndü.")
            }

            val json = JSONObject(jsonString)

            fun readStringList(key: String, max: Int = 10): List<String> {
                val arr = json.optJSONArray(key) ?: return emptyList()
                return buildList {
                    for (i in 0 until arr.length()) {
                        val s = arr.optString(i, "").trim()
                        if (s.isNotEmpty()) add(s)
                    }
                }.distinct().take(max)
            }

            val highlightsArr = json.optJSONArray("documentHighlights")
            val highlights = buildList {
                if (highlightsArr != null) {
                    for (i in 0 until minOf(highlightsArr.length(), 10)) {
                        val obj = highlightsArr.optJSONObject(i) ?: continue
                        val docTitle = obj.optString("documentTitle", "").trim()
                        val takeaway = obj.optString("keyTakeaway", "").trim()
                        if (docTitle.isNotEmpty() || takeaway.isNotEmpty()) {
                            add(
                                MultiDocBriefingHighlight(
                                    documentTitle = docTitle.ifBlank { "Belge ${size + 1}" },
                                    keyTakeaway = takeaway
                                )
                            )
                        }
                    }
                }
            }

            val result = AiMultiDocBriefingResult(
                title = json.optString("title", "").trim().ifBlank { "Çoklu Belge Yönetici Brifingi" },
                executiveSummary = json.optString("executiveSummary", "").trim(),
                commonThemes = readStringList("commonThemes", 8),
                discrepanciesAndRisks = readStringList("discrepanciesAndRisks", 8),
                documentHighlights = highlights,
                actionPlan = readStringList("actionPlan", 8)
            )
            if (!result.hasContent) {
                return AiMultiDocBriefingOutcome.Error("Seçilen belgelerden anlamlı bir brifing çıkarılamadı.")
            }
            AiMultiDocBriefingOutcome.Success(result)
        } catch (e: TimeoutCancellationException) {
            AiMultiDocBriefingOutcome.Error("Brifing üretimi zaman aşımına uğradı. Lütfen tekrar deneyin.")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Multi-doc briefing failed", e)
            AiMultiDocBriefingOutcome.Error(FirebaseRuntimeHelper.friendlyAiErrorMessage(e, "Yönetici brifingi oluşturulamadı."))
        } finally {
            resizedBitmaps.forEach { it.recycle() }
        }
    }

    suspend fun extractStructuredFormFields(
        sourceBitmap: Bitmap?,
        extraText: String = "",
        documentTitle: String = "",
        templateType: FormTemplateType = FormTemplateType.AUTO
    ): AiFormExtractOutcome {
        val cleanText = extraText.trim().take(12_000)
        if (sourceBitmap == null && cleanText.isEmpty()) {
            return AiFormExtractOutcome.Error("Alan okuma için belge görseli veya metni gereklidir.")
        }
        val resized = sourceBitmap?.let { DocumentImageProcessor.downscaleIfNeeded(it, 1536) }
        return try {
            val typeHint = when (templateType) {
                FormTemplateType.AUTO -> "Belge türünü otomatik tespit et (Kimlik, Ehliyet, Pasaport, Vize, Başvuru Formu, Sertifika vb.)."
                FormTemplateType.ID_CARD -> "Bu bir Kimlik Kartı veya Sürücü Belgesi (Ehliyet). Ad Soyad, T.C./Kimlik No, Seri No, Doğum Tarihi, Son Geçerlilik, Belge Türü ve diğer tüm alanları çıkar."
                FormTemplateType.PASSPORT -> "Bu bir Pasaport veya Vize belgesi. Ad Soyad, Pasaport No, Uyruk, Veriliş/Bitiş Tarihi, Veren Makam, MRZ satırındaki veriler dahil tüm alanları çıkar."
                FormTemplateType.OFFICIAL_FORM -> "Bu bir Resmi Form, Dilekçe veya Başvuru Belgesi. Başlık, Başvuran/Muhatap, Referans No, Tarih, doldurulmuş tüm form satırları ve onay/imza durumunu yapılandırılmış alanlara ayır."
            }
            val promptText = buildString {
                appendLine("Bu belgedeki tüm yapılandırılmış kimlik, pasaport veya resmi form alanlarını hatasız çıkar.")
                appendLine(typeHint)
                if (documentTitle.isNotBlank()) appendLine("Belge başlığı: $documentTitle")
                if (cleanText.isNotEmpty()) {
                    appendLine()
                    appendLine("Mevcut OCR metni:")
                    appendLine(cleanText)
                }
                appendLine()
                appendLine("Kurallar:")
                appendLine("1. Sadece belgede gerçekten okunan verileri yaz; okunamayan veya boş alanları uydurma.")
                appendLine("2. Alan adlarını (label) açık ve standart Türkçe yaz.")
                appendLine("3. summaryNote alanında geçerlilik tarihi yaklaşmışsa veya eksik/okunaksız zorunlu alan varsa kısaca belirt.")
            }
            val promptContent = content {
                if (resized != null) image(resized)
                text(promptText)
            }
            val jsonString = runWithFallback(primaryFormExtractModel, fallbackFormExtractModel) { model ->
                val buffer = StringBuilder()
                model.generateContentStream(promptContent).collect { chunk ->
                    buffer.append(chunk.text.orEmpty())
                }
                buffer.toString()
            }
            if (jsonString.isBlank()) {
                return AiFormExtractOutcome.Error("Form okuma yanıtı boş döndü.")
            }
            val json = JSONObject(jsonString)
            val fieldsArr = json.optJSONArray("fields")
            val fields = buildList {
                if (fieldsArr != null) {
                    for (i in 0 until minOf(fieldsArr.length(), 30)) {
                        val obj = fieldsArr.optJSONObject(i) ?: continue
                        val label = obj.optString("label", "").trim()
                        val value = obj.optString("value", "").trim()
                        if (label.isNotEmpty() && value.isNotEmpty()) {
                            add(ExtractedFormField(label = label, value = value))
                        }
                    }
                }
            }
            val result = AiFormExtractResult(
                documentType = json.optString("documentType", "").trim().ifBlank { templateType.label },
                holderName = json.optString("holderName", "").trim(),
                identifierNumber = json.optString("identifierNumber", "").trim(),
                issueDate = json.optString("issueDate", "").trim(),
                expiryDate = json.optString("expiryDate", "").trim(),
                issuingAuthority = json.optString("issuingAuthority", "").trim(),
                fields = fields,
                summaryNote = json.optString("summaryNote", "").trim()
            )
            if (!result.hasContent) {
                return AiFormExtractOutcome.Error("Belgeden yapılandırılmış form veya kimlik alanı çıkarılamadı.")
            }
            AiFormExtractOutcome.Success(result)
        } catch (e: TimeoutCancellationException) {
            AiFormExtractOutcome.Error("Alan okuma zaman aşımına uğradı. Lütfen tekrar deneyin.")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Structured form extraction failed", e)
            AiFormExtractOutcome.Error(FirebaseRuntimeHelper.friendlyAiErrorMessage(e, "Form alanları okunamadı."))
        } finally {
            if (resized != null && sourceBitmap != null && resized !== sourceBitmap) {
                resized.recycle()
            }
        }
    }

    suspend fun validateFormFields(
        extractedResult: AiFormExtractResult,
        templateType: FormTemplateType,
        extraText: String
    ): AiFormValidationOutcome {
        return try {
            val todayStr = java.text.SimpleDateFormat("dd.MM.yyyy", java.util.Locale("tr", "TR"))
                .format(java.util.Date())
            val prompt = buildString {
                appendLine("Sen titiz bir resmi evrak, başvuru formu ve kimlik doğrulama uzmanısın.")
                appendLine("Bugünün tarihi: $todayStr")
                appendLine("Aşağıda çıkarılmış form/kimlik verilerini eksiklik, tutarsızlık, geçerlilik tarihi ve biçim hataları açısından denetle.")
                appendLine("Belge Şablonu: ${templateType.label}")
                appendLine("Tespit Edilen Tür: ${extractedResult.documentType}")
                appendLine("Ad Soyad: ${extractedResult.holderName.ifBlank { "(BOŞ)" }}")
                appendLine("Kimlik / Belge No: ${extractedResult.identifierNumber.ifBlank { "(BOŞ)" }}")
                appendLine("Veriliş Tarihi: ${extractedResult.issueDate.ifBlank { "(BOŞ)" }}")
                appendLine("Son Geçerlilik Tarihi: ${extractedResult.expiryDate.ifBlank { "(BOŞ)" }}")
                appendLine("Veren Makam: ${extractedResult.issuingAuthority.ifBlank { "(BOŞ)" }}")
                if (extractedResult.fields.isNotEmpty()) {
                    appendLine("Diğer Alanlar:")
                    extractedResult.fields.forEach { f ->
                        appendLine("- ${f.label}: ${f.value}")
                    }
                }
                if (extraText.isNotBlank()) {
                    appendLine("Ham OCR / Ek Metin (kısaltılmış):")
                    appendLine(extraText.take(2500))
                }
                appendLine()
                appendLine("DENETİM KURALLARI:")
                appendLine("1. Belge türüne göre zorunlu alanların eksik olup olmadığını kontrol et (örn. imza, tarih, adres, iletişim, T.C. Kimlik No, seri no, geçerlilik tarihi).")
                appendLine("2. Biçim kontrolü yap: T.C. Kimlik No 11 hane mi, IBAN TR ile başlayıp 26 karakter mi, e-posta ve telefon formatı mantıklı mı, veriliş tarihi geçerlilik tarihinden önce mi?")
                appendLine("3. Son geçerlilik tarihi bugünden geçmişse veya 90 günden az kalmışsa mutlaka uyar.")
                appendLine("4. Her sorun için severity değeri kesinlikle KRITIK, EKSIK veya KONTROL olsun.")
                appendLine("5. Eksik/hatalı hiçbir şeyi gizleme ama doğru görünen kritik kontrolleri verifiedChecks listesinde göster.")
                appendLine("6. Tüm çıktıyı sade ve net Türkçe yaz.")
            }
            val jsonString = runWithFallback(primaryFormValidationModel, fallbackFormValidationModel) { model ->
                val buffer = StringBuilder()
                model.generateContentStream(prompt).collect { chunk ->
                    buffer.append(chunk.text.orEmpty())
                }
                buffer.toString()
            }
            if (jsonString.isBlank()) {
                return AiFormValidationOutcome.Error("Form kontrol yanıtı boş döndü.")
            }
            val json = JSONObject(jsonString)
            val issuesArr = json.optJSONArray("issues")
            val issues = buildList {
                if (issuesArr != null) {
                    for (i in 0 until minOf(issuesArr.length(), 20)) {
                        val obj = issuesArr.optJSONObject(i) ?: continue
                        val fieldLabel = obj.optString("fieldLabel", "").trim()
                        val issue = obj.optString("issue", "").trim()
                        if (fieldLabel.isNotEmpty() || issue.isNotEmpty()) {
                            add(
                                FormValidationIssue(
                                    fieldLabel = fieldLabel.ifBlank { "Genel Kontrol" },
                                    issue = issue,
                                    severity = obj.optString("severity", "EKSIK").trim().uppercase(java.util.Locale.US),
                                    suggestion = obj.optString("suggestion", "").trim()
                                )
                            )
                        }
                    }
                }
            }
            val verifiedArr = json.optJSONArray("verifiedChecks")
            val verified = buildList {
                if (verifiedArr != null) {
                    for (i in 0 until minOf(verifiedArr.length(), 12)) {
                        val s = verifiedArr.optString(i, "").trim()
                        if (s.isNotEmpty()) add(s)
                    }
                }
            }
            val res = AiFormValidationResult(
                readinessScore = json.optInt("readinessScore", 70).coerceIn(0, 100),
                statusLabel = json.optString("statusLabel", "").trim().ifBlank {
                    when {
                        issues.any { it.severity == "KRITIK" } -> "Kritik Hata"
                        issues.isNotEmpty() -> "Eksik Alan Var"
                        else -> "Başvuruya Hazır"
                    }
                },
                summary = json.optString("summary", "").trim(),
                issues = issues,
                verifiedChecks = verified
            )
            if (!res.hasContent) {
                return AiFormValidationOutcome.Error("Form kontrol sonucu üretilemedi.")
            }
            AiFormValidationOutcome.Success(res)
        } catch (e: TimeoutCancellationException) {
            AiFormValidationOutcome.Error("Form kontrolü zaman aşımına uğradı. Lütfen tekrar deneyin.")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Form validation failed", e)
            AiFormValidationOutcome.Error(FirebaseRuntimeHelper.friendlyAiErrorMessage(e, "Form kontrolü yapılamadı."))
        }
    }

    suspend fun generateBilingualTranslation(
        sourceBitmap: Bitmap?,
        extraText: String = "",
        documentTitle: String = "",
        targetLanguage: TranslateLanguage = TranslateLanguage.TR
    ): AiBilingualOutcome {
        val cleanText = extraText.trim().take(12_000)
        if (sourceBitmap == null && cleanText.isEmpty()) {
            return AiBilingualOutcome.Error("İki dilli çeviri için belge görseli veya metin gereklidir.")
        }
        val resized = sourceBitmap?.let { DocumentImageProcessor.downscaleIfNeeded(it, 1536) }
        return try {
            val promptText = buildString {
                appendLine("Bu belgeyi paragraf paragraf hizalı şekilde ${targetLanguage.label} diline çevir ve Türkçe karşılaştırmalı yönetici özeti çıkar.")
                if (documentTitle.isNotBlank()) appendLine("Belge başlığı: $documentTitle")
                if (cleanText.isNotEmpty()) {
                    appendLine()
                    appendLine("Belge metni / OCR çıktısı:")
                    appendLine(cleanText)
                }
                appendLine()
                appendLine("Kurallar:")
                appendLine("1. sections listesinde her mantıksal paragrafı veya maddeyi böl; sourceParagraph orijinal metni, translatedParagraph ise birebir ${targetLanguage.label} çevirisini içersin.")
                appendLine("2. Sayılar, tarihler, para birimleri, özel isimler ve madde numaraları her iki sütunda da birebir tutarlı olsun.")
                appendLine("3. Hukuki, finansal veya teknik bir terim ya da çeviri nüansı varsa note alanında Türkçe kısa açıklama ver.")
                appendLine("4. comparativeSummary ve keyPointsAndNuances alanlarını kullanıcının belgeyi hızlıca anlaması için akıcı Türkçe yaz.")
            }

            val promptContent = content {
                if (resized != null) image(resized)
                text(promptText)
            }

            val jsonString = runWithFallback(primaryBilingualModel, fallbackBilingualModel) { model ->
                val buffer = StringBuilder()
                model.generateContentStream(promptContent).collect { chunk ->
                    buffer.append(chunk.text.orEmpty())
                }
                buffer.toString()
            }

            if (jsonString.isBlank()) {
                return AiBilingualOutcome.Error("İki dilli çeviri yanıtı boş döndü.")
            }

            val json = JSONObject(jsonString)
            val notesArr = json.optJSONArray("keyPointsAndNuances")
            val nuances = buildList {
                if (notesArr != null) {
                    for (i in 0 until minOf(notesArr.length(), 8)) {
                        val s = notesArr.optString(i, "").trim()
                        if (s.isNotEmpty()) add(s)
                    }
                }
            }

            val secArr = json.optJSONArray("sections")
            val sections = buildList {
                if (secArr != null) {
                    for (i in 0 until minOf(secArr.length(), 20)) {
                        val obj = secArr.optJSONObject(i) ?: continue
                        val src = obj.optString("sourceParagraph", "").trim()
                        val dst = obj.optString("translatedParagraph", "").trim()
                        val note = obj.optString("note", "").trim()
                        if (src.isNotEmpty() || dst.isNotEmpty()) {
                            add(
                                BilingualSection(
                                    sectionIndex = size + 1,
                                    sourceParagraph = src,
                                    translatedParagraph = dst,
                                    note = note
                                )
                            )
                        }
                    }
                }
            }

            val result = AiBilingualTranslateResult(
                detectedSourceLanguage = json.optString("detectedSourceLanguage", "").trim().ifBlank { "Otomatik" },
                targetLanguageLabel = targetLanguage.label,
                documentTitle = json.optString("documentTitle", "").trim().ifBlank { documentTitle.ifBlank { "İki Dilli Belge" } },
                comparativeSummary = json.optString("comparativeSummary", "").trim(),
                keyPointsAndNuances = nuances,
                sections = sections
            )
            if (!result.hasContent) {
                return AiBilingualOutcome.Error("Belgeden çevrilecek içerik çıkarılamadı.")
            }
            AiBilingualOutcome.Success(result)
        } catch (e: TimeoutCancellationException) {
            AiBilingualOutcome.Error("İki dilli çeviri zaman aşımına uğradı. Lütfen tekrar deneyin.")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Bilingual translation failed", e)
            AiBilingualOutcome.Error(FirebaseRuntimeHelper.friendlyAiErrorMessage(e, "İki dilli çeviri başarısız oldu."))
        } finally {
            if (resized != null && sourceBitmap != null && resized !== sourceBitmap) {
                resized.recycle()
            }
        }
    }

    private val bilingualStudySchema = Schema.obj(
        properties = mapOf(
            "glossary" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "sourceTerm" to Schema.string(description = "Original term or phrase from source text"),
                        "translatedTerm" to Schema.string(description = "Equivalent term in target language"),
                        "explanation" to Schema.string(description = "Short, clear Turkish explanation and context"),
                        "category" to Schema.string(description = "Short label e.g. Hukuk, Teknik, Finans, Deyim")
                    )
                ),
                description = "Key domain terms, idioms, or legal/technical phrases"
            ),
            "sentenceNotes" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "sectionIndex" to Schema.integer(description = "1-based index of the matching section"),
                        "sentenceFocus" to Schema.string(description = "Short excerpt of the sentence or phrase explained"),
                        "explanation" to Schema.string(description = "Clear Turkish breakdown of nuance, grammar, or legal/practical meaning")
                    )
                ),
                description = "Sentence-by-sentence explanations for key or tricky lines"
            )
        )
    )

    private val primaryBilingualStudyModel by lazy {
        Firebase.ai.generativeModel(
            modelName = PRIMARY_MODEL,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = bilingualStudySchema
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig { thinkingLevel = ThinkingLevel.LOW }
            }
        )
    }

    private val fallbackBilingualStudyModel by lazy {
        Firebase.ai.generativeModel(
            modelName = FALLBACK_MODEL,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = bilingualStudySchema
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig { thinkingLevel = ThinkingLevel.MINIMAL }
            }
        )
    }

    suspend fun generateBilingualGlossaryAndNotes(
        sourceLang: String,
        targetLang: String,
        sections: List<BilingualSection>
    ): AiBilingualStudyOutcome {
        if (sections.isEmpty()) {
            return AiBilingualStudyOutcome.Error("Önce iki dilli çeviri oluşturun.")
        }
        return try {
            val promptText = buildString {
                appendLine("Aşağıdaki iki dilli çeviri ($sourceLang → $targetLang) için öğrenmeyi kolaylaştıran bir TERİM SÖZLÜĞÜ ve CÜMLE CÜMLE AÇIKLAMA rehberi hazırla.")
                appendLine("1. glossary listesinde 6–12 arası önemli terim, deyim, hukuki/finansal veya teknik ifade çıkar. Açıklamaları akıcı Türkçe yaz.")
                appendLine("2. sentenceNotes listesinde en dikkat çekici veya anlaşılması zor cümleler için sectionIndex (1'den başlayan), sentenceFocus (kısa alıntı) ve Türkçe sade açıklama (explanation) üret.")
                appendLine()
                sections.take(16).forEach { sec ->
                    appendLine("[Bölüm ${sec.sectionIndex}]")
                    appendLine("Orijinal: ${sec.sourceParagraph}")
                    appendLine("Çeviri: ${sec.translatedParagraph}")
                    appendLine()
                }
            }
            val jsonString = runWithFallback(primaryBilingualStudyModel, fallbackBilingualStudyModel) { model ->
                val buffer = StringBuilder()
                model.generateContentStream(content { text(promptText) }).collect { chunk ->
                    buffer.append(chunk.text.orEmpty())
                }
                buffer.toString()
            }
            if (jsonString.isBlank()) {
                return AiBilingualStudyOutcome.Error("Sözlük ve açıklama yanıtı boş döndü.")
            }
            val json = JSONObject(jsonString)
            val glossaryArr = json.optJSONArray("glossary")
            val glossary = buildList {
                if (glossaryArr != null) {
                    for (i in 0 until minOf(glossaryArr.length(), 15)) {
                        val o = glossaryArr.optJSONObject(i) ?: continue
                        val src = o.optString("sourceTerm", "").trim()
                        val dst = o.optString("translatedTerm", "").trim()
                        if (src.isNotEmpty() && dst.isNotEmpty()) {
                            add(
                                BilingualGlossaryTerm(
                                    sourceTerm = src,
                                    translatedTerm = dst,
                                    explanation = o.optString("explanation", "").trim(),
                                    category = o.optString("category", "").trim()
                                )
                            )
                        }
                    }
                }
            }
            val notesArr = json.optJSONArray("sentenceNotes")
            val notes = buildList {
                if (notesArr != null) {
                    for (i in 0 until minOf(notesArr.length(), 16)) {
                        val o = notesArr.optJSONObject(i) ?: continue
                        val focus = o.optString("sentenceFocus", "").trim()
                        val expl = o.optString("explanation", "").trim()
                        val idx = o.optInt("sectionIndex", 1).coerceAtLeast(1)
                        if (expl.isNotEmpty()) {
                            add(
                                BilingualSentenceNote(
                                    sectionIndex = idx,
                                    sentenceFocus = focus,
                                    explanation = expl
                                )
                            )
                        }
                    }
                }
            }
            if (glossary.isEmpty() && notes.isEmpty()) {
                return AiBilingualStudyOutcome.Error("Terim veya açıklama çıkarılamadı.")
            }
            AiBilingualStudyOutcome.Success(
                AiBilingualStudyResult(glossary = glossary, sentenceNotes = notes)
            )
        } catch (e: TimeoutCancellationException) {
            AiBilingualStudyOutcome.Error("Sözlük üretimi zaman aşımına uğradı.")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Bilingual glossary failed", e)
            AiBilingualStudyOutcome.Error(FirebaseRuntimeHelper.friendlyAiErrorMessage(e, "Sözlük ve açıklama üretilemedi."))
        }
    }

    suspend fun scanForAnomaliesAndHiddenFees(
        sourceBitmap: Bitmap?,
        extraText: String = "",
        documentTitle: String = ""
    ): AiAnomalyScanOutcome {
        val cleanText = extraText.trim().take(14_000)
        if (sourceBitmap == null && cleanText.isEmpty()) {
            return AiAnomalyScanOutcome.Error("Anomali taraması için belge görseli veya metni gereklidir.")
        }
        val resized = sourceBitmap?.let { DocumentImageProcessor.downscaleIfNeeded(it, 1536) }
        return try {
            val promptText = buildString {
                appendLine("Sen bir finansal denetim ve sözleşme müfettişisin. Bu fatura, makbuz, ekstre veya sözleşmede gizli ücretleri, beklenmedik komisyonları, matematik/KDV hesaplama tutarsızlıklarını, otomatik yenileme tuzaklarını, olağandışı fiyat artışlarını ve tek taraflı cezai şartları tara.")
                if (documentTitle.isNotBlank()) appendLine("Belge başlığı: $documentTitle")
                if (cleanText.isNotEmpty()) {
                    appendLine()
                    appendLine("Belge metni / OCR içeriği:")
                    appendLine(cleanText)
                }
                appendLine()
                appendLine("Denetim kuralları:")
                appendLine("1. Sayıları ve ara toplam + KDV = genel toplam eşitliğini mutlaka kontrol et; sapma varsa MATH_ERROR olarak raporla.")
                appendLine("2. Hizmet bedeli, dosya masrafı, gecikme faizi, bakım ücreti, otomatik yenileme/cayma bedeli gibi kalemleri HIDDEN_FEE veya AUTO_RENEWAL olarak yakala.")
                appendLine("3. Her bulguda belgeden birebir kısa bir kanıt alıntısı (evidenceQuote) ve uygulanabilir bir Türkçe aksiyon önerisi (actionAdvice) yaz.")
                appendLine("4. Belge gerçekten temizse sahte sorun üretme; trustScore'u yüksek ver (85-100) ve verifiedCleanPoints altında doğrulanmış temiz noktaları listele.")
            }

            val promptContent = content {
                if (resized != null) image(resized)
                text(promptText)
            }

            val jsonString = runWithFallback(primaryAnomalyModel, fallbackAnomalyModel) { model ->
                val buffer = StringBuilder()
                model.generateContentStream(promptContent).collect { chunk ->
                    buffer.append(chunk.text.orEmpty())
                }
                buffer.toString()
            }

            if (jsonString.isBlank()) {
                return AiAnomalyScanOutcome.Error("Anomali taraması yanıtı boş döndü.")
            }

            val json = JSONObject(jsonString)
            val cleanArr = json.optJSONArray("verifiedCleanPoints")
            val cleanPoints = buildList {
                if (cleanArr != null) {
                    for (i in 0 until minOf(cleanArr.length(), 6)) {
                        val s = cleanArr.optString(i, "").trim()
                        if (s.isNotEmpty()) add(s)
                    }
                }
            }

            val findingsArr = json.optJSONArray("findings")
            val findings = buildList {
                if (findingsArr != null) {
                    for (i in 0 until minOf(findingsArr.length(), 14)) {
                        val obj = findingsArr.optJSONObject(i) ?: continue
                        val title = obj.optString("title", "").trim()
                        val explanation = obj.optString("explanation", "").trim()
                        if (title.isEmpty() && explanation.isEmpty()) continue
                        add(
                            DocumentAnomalyFinding(
                                id = "anom_${i + 1}",
                                title = title.ifBlank { "Tespit Edilen Bulgu ${i + 1}" },
                                category = AnomalyCategory.fromKey(obj.optString("category")),
                                severity = AnomalySeverity.fromKey(obj.optString("severity")),
                                amountOrImpact = obj.optString("amountOrImpact", "").trim(),
                                evidenceQuote = obj.optString("evidenceQuote", "").trim(),
                                explanation = explanation,
                                actionAdvice = obj.optString("actionAdvice", "").trim()
                            )
                        )
                    }
                }
            }

            val result = AiAnomalyScanResult(
                documentTitle = documentTitle.ifBlank { "Finansal & Sözleşme Denetimi" },
                documentKind = json.optString("documentKind", "").trim().ifBlank { "Fatura / Sözleşme" },
                trustScore = json.optInt("trustScore", 75).coerceIn(0, 100),
                verdictSummary = json.optString("verdictSummary", "").trim(),
                totalSuspiciousAmount = json.optString("totalSuspiciousAmount", "").trim(),
                findings = findings,
                verifiedCleanPoints = cleanPoints
            )
            if (!result.hasContent) {
                return AiAnomalyScanOutcome.Error("Belgede denetlenecek yeterli finansal veya sözleşme verisi bulunamadı.")
            }
            AiAnomalyScanOutcome.Success(result)
        } catch (e: TimeoutCancellationException) {
            AiAnomalyScanOutcome.Error("Anomali taraması zaman aşımına uğradı. Lütfen tekrar deneyin.")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Anomaly scan failed", e)
            AiAnomalyScanOutcome.Error(FirebaseRuntimeHelper.friendlyAiErrorMessage(e, "Gizli ücret ve anomali taraması başarısız oldu."))
        } finally {
            if (resized != null && sourceBitmap != null && resized !== sourceBitmap) {
                resized.recycle()
            }
        }
    }

    suspend fun generateAnomalyDisputeLetter(
        documentTitle: String,
        result: AiAnomalyScanResult,
        selectedFindings: List<DocumentAnomalyFinding>
    ): AiTextOutcome {
        val activeFindings = selectedFindings.ifEmpty { result.findings }
        if (activeFindings.isEmpty()) {
            return AiTextOutcome.Error("İtiraz metni oluşturmak için en az bir bulgu gereklidir.")
        }
        return try {
            val promptText = buildString {
                appendLine("Aşağıdaki belge denetim bulgularına dayanarak ilgili kuruma, bankaya, satıcıya veya hizmet sağlayıcıya gönderilebilecek resmi, net, ölçülü ve kanıt dayanaklı bir Türkçe İTİRAZ / İNCELEME TALEBİ DİLEKÇESİ taslağı yaz.")
                appendLine("Belge başlığı: ${documentTitle.ifBlank { result.documentTitle.ifBlank { "Denetlenen Belge" } }}")
                if (result.documentKind.isNotBlank()) appendLine("Belge türü: ${result.documentKind}")
                if (result.totalSuspiciousAmount.isNotBlank()) appendLine("Şüpheli / ek tutar etkisi: ${result.totalSuspiciousAmount}")
                appendLine()
                appendLine("Dayanak bulgular:")
                activeFindings.take(10).forEachIndexed { idx, f ->
                    appendLine("${idx + 1}. [${f.severity.label}] ${f.title} (${f.category.label})")
                    if (f.amountOrImpact.isNotBlank()) appendLine("   Tutar/Etki: ${f.amountOrImpact}")
                    if (f.evidenceQuote.isNotBlank()) appendLine("   Belge alıntısı: \"${f.evidenceQuote}\"")
                    if (f.explanation.isNotBlank()) appendLine("   Gerekçe: ${f.explanation}")
                    if (f.actionAdvice.isNotBlank()) appendLine("   Talep/Öneri: ${f.actionAdvice}")
                }
                appendLine()
                appendLine("Format kuralları:")
                appendLine("- Başlık: İTİRAZ VE DÜZELTME TALEBİ (veya Konu satırı)")
                appendLine("- Tarih, Ad Soyad, T.C./Müşteri No, Belge/Fatura No gibi doldurulacak yerleri köşeli parantez içinde bırak ([Tarih], [Ad Soyad] vb.).")
                appendLine("- Her itiraz maddesini numaralandır ve belgedeki kanıt alıntısına atıf yap.")
                appendLine("- Sonuç bölümünde yazılı dönüş, tutar düzeltmesi/iadesi ve gerekirse Tüketici Hakem Heyeti / ilgili mercilere başvuru hakkının saklı tutulduğunu nazikçe belirt.")
                appendLine("- Markdown karakterleri (*, #) kullanma.")
            }
            val text = runWithFallback(primaryTextModel, fallbackTextModel) { model ->
                val buffer = StringBuilder()
                model.generateContentStream(content { text(promptText) }).collect { chunk ->
                    buffer.append(chunk.text.orEmpty())
                }
                buffer.toString()
            }.trim()
            if (text.isBlank()) {
                AiTextOutcome.Error("İtiraz metni boş döndü.")
            } else {
                AiTextOutcome.Success(text)
            }
        } catch (e: TimeoutCancellationException) {
            AiTextOutcome.Error("İtiraz metni zaman aşımına uğradı.")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Anomaly dispute letter failed", e)
            AiTextOutcome.Error(FirebaseRuntimeHelper.friendlyAiErrorMessage(e, "İtiraz metni oluşturulamadı."))
        }
    }

    suspend fun analyzeReceiptsAndBudget(
        receiptLines: List<String>,
        currency: String,
        monthlyBudgetLimit: Double?,
        currentMonthSpend: Double,
        dayOfMonth: Int,
        daysInMonth: Int
    ): AiBudgetAnalysisOutcome {
        if (receiptLines.isEmpty()) {
            return AiBudgetAnalysisOutcome.Error("KDV ve bütçe analizi için en az bir fiş veya fatura gereklidir.")
        }
        return try {
            val promptText = buildString {
                appendLine("Sen bir Türkiye mali müşaviri ve kişisel bütçe analistisin. Aşağıdaki taranmış fiş ve faturaları inceleyip KDV dağılımını, gider türlerini ve aylık bütçe gidişatını analiz et.")
                appendLine("Para birimi: $currency")
                appendLine("Bu ayın mevcut harcaması: ${String.format(java.util.Locale.US, "%.2f", currentMonthSpend)} $currency (Ayın $dayOfMonth / $daysInMonth. günü)")
                if (monthlyBudgetLimit != null && monthlyBudgetLimit > 0.0) {
                    appendLine("Kullanıcının aylık bütçe hedefi: ${String.format(java.util.Locale.US, "%.2f", monthlyBudgetLimit)} $currency")
                } else {
                    appendLine("Kullanıcı henüz aylık bütçe limiti girmedi (budgetStatusLabel için 'Hedef Girilmedi' veya trend notu ver).")
                }
                appendLine()
                appendLine("--- FİŞ VE FATURA KAYITLARI ---")
                receiptLines.take(60).forEachIndexed { idx, line ->
                    appendLine("${idx + 1}. $line")
                }
                appendLine()
                appendLine("Analiz kuralları:")
                appendLine("1. Fişlerdeki satıcı adı, OCR metni ve mevcut KDV/tutar bilgilerine bakarak gerçekçi gider türlerine ayır (Market & Gıda, Akaryakıt & Ulaşım, Fatura & Abonelik, Yeme & İçme, Sağlık, Ofis/Teknoloji vb.).")
                appendLine("2. KDV bilgisi eksik olan kayıtlar varsa Türkiye'deki standart KDV oranlarına (%1 gıda temel, %10 yeme-içme/sağlık, %20 akaryakıt/elektronik/genel) göre tahmin veya kontrol notu ekle.")
                appendLine("3. Eğer aylık bütçe hedefi verilmişse bu ayın gidişatını ($dayOfMonth/$daysInMonth gün hızı üzerinden) ay sonu tahminiyle karşılaştır ve risk varsa alerts altında uyar.")
                appendLine("4. Aynı gün/tutarlı olası mükerrer fişleri, ortalama fiş tutarının çok üstündeki ani sıçramaları, yüksek sıklıktaki küçük harcamaları ve beklenmedik KDV/ücretleri anomalies listesinde belirt.")
                appendLine("5. potentialSavingsText alanında uygulanabilir tasarruf adımlarıyla aylık tahmini kazanç aralığını yaz ve savingsTips altında somut, ölçülen verilere dayalı öneriler ver.")
                appendLine("6. Tüm metinler net, pratik ve doğal Türkçe olsun; verilen rakamlarla çelişen sahte sayılar uydurma.")
            }

            val jsonString = runWithFallback(primaryBudgetModel, fallbackBudgetModel) { model ->
                val buffer = StringBuilder()
                model.generateContentStream(content { text(promptText) }).collect { chunk ->
                    buffer.append(chunk.text.orEmpty())
                }
                buffer.toString()
            }

            if (jsonString.isBlank()) {
                return AiBudgetAnalysisOutcome.Error("YZ KDV ve bütçe analizi yanıtı boş döndü.")
            }

            val json = JSONObject(jsonString)

            fun readStringArray(key: String, maxItems: Int): List<String> {
                val arr = json.optJSONArray(key) ?: return emptyList()
                return buildList {
                    for (i in 0 until minOf(arr.length(), maxItems)) {
                        val value = arr.optString(i, "").trim()
                        if (value.isNotEmpty()) add(value)
                    }
                }
            }

            val catArr = json.optJSONArray("categoryBreakdown")
            val categories = buildList {
                if (catArr != null) {
                    for (i in 0 until minOf(catArr.length(), 10)) {
                        val obj = catArr.optJSONObject(i) ?: continue
                        val catName = obj.optString("categoryName", "").trim()
                        val amtText = obj.optString("totalAmountText", "").trim()
                        if (catName.isNotEmpty() || amtText.isNotEmpty()) {
                            add(
                                AiExpenseCategoryInsight(
                                    categoryName = catName.ifBlank { "Diğer Gider" },
                                    totalAmountText = amtText,
                                    sharePercent = obj.optInt("sharePercent", 0).coerceIn(0, 100),
                                    vatRateHint = obj.optString("vatRateHint", "").trim(),
                                    note = obj.optString("note", "").trim()
                                )
                            )
                        }
                    }
                }
            }

            val anomArr = json.optJSONArray("anomalies")
            val anomalies = buildList {
                if (anomArr != null) {
                    for (i in 0 until minOf(anomArr.length(), 6)) {
                        val obj = anomArr.optJSONObject(i) ?: continue
                        val t = obj.optString("title", "").trim()
                        val r = obj.optString("reason", "").trim()
                        if (t.isEmpty() && r.isEmpty()) continue
                        val rawSev = obj.optString("severity", "ORTA").trim().uppercase()
                        val normSev = when {
                            rawSev.contains("YUK") || rawSev.contains("YÜK") || rawSev.contains("HIGH") -> "YUKSEK"
                            rawSev.contains("BIL") || rawSev.contains("BİL") || rawSev.contains("LOW") -> "BILGI"
                            else -> "ORTA"
                        }
                        add(
                            AiSpendingAnomalyItem(
                                title = t.ifBlank { "Anormal Harcama" },
                                amountText = obj.optString("amountText", "").trim(),
                                reason = r,
                                severity = normSev
                            )
                        )
                    }
                }
            }

            val result = AiBudgetAnalysisResult(
                summary = json.optString("summary", "").trim(),
                totalSpendText = json.optString("totalSpendText", "").trim(),
                totalVatText = json.optString("totalVatText", "").trim(),
                effectiveVatRateText = json.optString("effectiveVatRateText", "").trim(),
                monthlyAverageText = json.optString("monthlyAverageText", "").trim(),
                projectedMonthSpendText = json.optString("projectedMonthSpendText", "").trim(),
                budgetStatusLabel = json.optString("budgetStatusLabel", "").trim(),
                taxDeductionSummary = json.optString("taxDeductionSummary", "").trim(),
                potentialSavingsText = json.optString("potentialSavingsText", "").trim(),
                categoryBreakdown = categories,
                anomalies = anomalies,
                alerts = readStringArray("alerts", 5),
                savingsTips = readStringArray("savingsTips", 6)
            )
            if (!result.hasContent) {
                return AiBudgetAnalysisOutcome.Error("Faturalardan anlamlı bir KDV ve bütçe raporu oluşturulamadı.")
            }
            AiBudgetAnalysisOutcome.Success(result)
        } catch (e: TimeoutCancellationException) {
            AiBudgetAnalysisOutcome.Error("KDV ve bütçe analizi zaman aşımına uğradı. Lütfen tekrar deneyin.")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Receipt budget analysis failed", e)
            AiBudgetAnalysisOutcome.Error(FirebaseRuntimeHelper.friendlyAiErrorMessage(e, "KDV ve bütçe analizi oluşturulamadı."))
        }
    }

    suspend fun suggestBatchDocumentOrganization(
        inputs: List<AiOrganizeDocInput>,
        existingFolderNames: List<String>
    ): AiBatchOrganizeOutcome {
        if (inputs.isEmpty()) {
            return AiBatchOrganizeOutcome.Error("Düzenlenecek belge bulunamadı.")
        }
        val resizedBitmaps = mutableListOf<Bitmap>()
        return try {
            val capped = inputs.take(15)
            val promptText = buildString {
                appendLine("Sen bir akıllı dijital belge arşiv yöneticisisin. Aşağıdaki belgeleri inceleyerek her biri için temiz ve standart bir Türkçe başlık, doğru kategori, 2-3 etiket ve en uygun klasör öner.")
                if (existingFolderNames.isNotEmpty()) {
                    appendLine("Kullanıcının mevcut klasörleri: ${existingFolderNames.joinToString(", ")}")
                    appendLine("Mümkün olduğunda önce mevcut klasörlerden uygun olanı seç; hiçbiri uymuyorsa kısa, genel bir Türkçe klasör adı öner (ör. Faturalar, Sözleşmeler, Kimlikler, Sağlık, Eğitim, Notlar).")
                } else {
                    appendLine("Her belge türü için kısa ve düzenli bir Türkçe klasör adı öner (ör. Faturalar, Sözleşmeler, Kimlikler, Raporlar, Notlar).")
                }
                appendLine()
                appendLine("--- DÜZENLENECEK BELGELER ---")
                capped.forEachIndexed { idx, item ->
                    appendLine("Belge #${idx + 1} | documentId=${item.documentId} | Mevcut Başlık: ${item.currentTitle} | Mevcut Kategori: ${item.currentCategoryKey}")
                    if (item.currentTags.isNotEmpty()) {
                        appendLine("  Mevcut Etiketler: ${item.currentTags.joinToString(", ")}")
                    }
                    if (item.ocrSnippet.isNotBlank()) {
                        appendLine("  OCR Metni: ${item.ocrSnippet.take(700)}")
                    } else {
                        appendLine("  OCR Metni: Yok (ekli kapak görseli varsa inceleyin)")
                    }
                }
                appendLine()
                appendLine("Kurallar:")
                appendLine("1. Her documentId için tam olarak bir öneri üret ve documentId değerini birebir koru.")
                appendLine("2. 'Tarama', 'Belge', 'PDF' gibi jenerik başlıkları belgenin içeriğini anlatan net, tutarlı başlıklara dönüştür.")
                appendLine("3. Kurum/satıcı adı, tarih veya belge konusu OCR'da geçiyorsa başlıkta mutlaka kullan.")
                appendLine("4. Tüm metinler doğal, imla kurallarına uygun Türkçe olsun.")
            }

            val promptContent = content {
                capped.take(6).forEach { item ->
                    val bmp = item.coverBitmap
                    if (bmp != null) {
                        val scaled = DocumentImageProcessor.downscaleIfNeeded(bmp, 768)
                        if (scaled !== bmp) resizedBitmaps.add(scaled)
                        image(scaled)
                    }
                }
                text(promptText)
            }

            val jsonString = runWithFallback(primaryBatchOrganizeModel, fallbackBatchOrganizeModel) { model ->
                val buffer = StringBuilder()
                model.generateContentStream(promptContent).collect { chunk ->
                    buffer.append(chunk.text.orEmpty())
                }
                buffer.toString()
            }

            if (jsonString.isBlank()) {
                return AiBatchOrganizeOutcome.Error("YZ arşiv düzenleme yanıtı boş döndü.")
            }

            val json = JSONObject(jsonString)
            val arr = json.optJSONArray("items")
            val inputById = capped.associateBy { it.documentId }
            val suggestions = buildList {
                if (arr != null) {
                    for (i in 0 until arr.length()) {
                        val obj = arr.optJSONObject(i) ?: continue
                        val docId = obj.optLong("documentId", -1L)
                        val src = inputById[docId] ?: continue
                        val title = obj.optString("suggestedTitle", "").trim().ifBlank { src.currentTitle }
                        val cat = DocumentCategory.fromAiLabel(obj.optString("suggestedCategory", src.currentCategoryKey))
                        val tagsArr = obj.optJSONArray("suggestedTags")
                        val tags = buildList {
                            if (tagsArr != null) {
                                for (t in 0 until minOf(tagsArr.length(), 4)) {
                                    val tag = tagsArr.optString(t, "").trim().replace(",", "")
                                    if (tag.isNotEmpty()) add(tag)
                                }
                            }
                        }.distinct()
                        val folder = obj.optString("suggestedFolderName", "").trim()
                        val reason = obj.optString("reason", "").trim()
                        add(
                            AiOrganizeSuggestion(
                                documentId = docId,
                                originalTitle = src.currentTitle,
                                suggestedTitle = title,
                                suggestedCategory = cat,
                                suggestedTags = tags,
                                suggestedFolderName = folder,
                                reason = reason,
                                isSelected = true
                            )
                        )
                    }
                }
            }

            if (suggestions.isEmpty()) {
                return AiBatchOrganizeOutcome.Error("Belgeler için düzenleme önerisi üretilemedi.")
            }
            AiBatchOrganizeOutcome.Success(suggestions)
        } catch (e: TimeoutCancellationException) {
            AiBatchOrganizeOutcome.Error("Akıllı düzenleme zaman aşımına uğradı. Lütfen tekrar deneyin.")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Batch document organization failed", e)
            AiBatchOrganizeOutcome.Error(FirebaseRuntimeHelper.friendlyAiErrorMessage(e, "YZ otomatik adlandırma ve düzenleme başarısız oldu."))
        } finally {
            resizedBitmaps.forEach { it.recycle() }
        }
    }

    suspend fun askArchiveAssistant(
        question: String,
        documents: List<ArchiveDocContext>,
        history: List<ArchiveChatMessage>,
        formWarningsSummary: String = ""
    ): AiArchiveAskOutcome {
        if (question.isBlank()) {
            return AiArchiveAskOutcome.Error("Lütfen bir soru yazın.")
        }
        if (documents.isEmpty()) {
            return AiArchiveAskOutcome.Error("Bu filtrede incelenecek belge bulunamadı.")
        }
        return try {
            val trLocale = java.util.Locale("tr", "TR")
            val queryTokens = question.lowercase(trLocale)
                .split(Regex("[^a-z0-9çğıöşü]+"))
                .filter { it.length >= 2 }
                .toSet()

            val rankedDocs = documents
                .map { doc ->
                    val hayTitle = doc.title.lowercase(trLocale)
                    val hayTags = doc.tags.joinToString(" ").lowercase(trLocale)
                    val hayCat = doc.categoryLabel.lowercase(trLocale)
                    val hayText = doc.ocrText.lowercase(trLocale)
                    var score = 0
                    queryTokens.forEach { tok ->
                        if (hayTitle.contains(tok)) score += 6
                        if (hayTags.contains(tok)) score += 4
                        if (hayCat.contains(tok)) score += 3
                        if (hayText.contains(tok)) score += 2
                    }
                    if (doc.ocrText.isNotBlank()) score += 1
                    doc to score
                }
                .sortedByDescending { it.second }
                .map { it.first }

            val detailedDocs = rankedDocs.take(16)
            val restDocs = rankedDocs.drop(16).take(40)

            val promptText = buildString {
                appendLine("Sen docscanner Tüm Arşiv Yapay Zeka Asistanısın. Kullanıcının taranmış belge arşivini tarayıp soruları yalnızca aşağıdaki gerçek belge kayıtlarına dayanarak yanıtla.")
                appendLine("Kurallar:")
                appendLine("1. Yanıtın net, düzenli, Türkçe ve kanıta dayalı olsun; belge adı, tarih, tutar ve eksik form alanları gibi somut bilgileri belirt.")
                appendLine("2. citedDocumentIds alanına yalnızca yanıtında gerçekten kullandığın belgelerin sayısal documentId değerlerini ekle.")
                appendLine("3. Eğer arşivde bilgi yoksa bunu dürüstçe söyle; asla uydurma tutar, tarih veya madde yazma.")
                if (formWarningsSummary.isNotBlank()) {
                    appendLine()
                    appendLine("--- OTOMATİK TESPİT EDİLEN FORM EKSİK ALAN UYARILARI ---")
                    appendLine(formWarningsSummary.take(2500))
                }
                appendLine()
                appendLine("--- DETAYLI ARŞİV BELGELERİ (${detailedDocs.size} / ${documents.size}) ---")
                detailedDocs.forEach { doc ->
                    append("[documentId=${doc.documentId}] Başlık: ${doc.title} | Kategori: ${doc.categoryLabel} | Tarih: ${doc.dateLabel}")
                    if (doc.tags.isNotEmpty()) {
                        append(" | Etiketler: ${doc.tags.joinToString(", ")}")
                    }
                    appendLine()
                    val snippet = doc.ocrText.trim().take(1200)
                    if (snippet.isNotEmpty()) {
                        appendLine("İçerik: $snippet")
                    } else {
                        appendLine("İçerik: (OCR metni henüz çıkarılmamış)")
                    }
                    appendLine()
                }
                if (restDocs.isNotEmpty()) {
                    appendLine("--- DİĞER BELGE BAŞLIKLARI ---")
                    restDocs.forEach { d ->
                        appendLine("documentId=${d.documentId}: ${d.title} (${d.categoryLabel}, ${d.dateLabel})")
                    }
                    appendLine()
                }
                val recentHistory = history.filterNot { it.isError }.takeLast(4)
                if (recentHistory.isNotEmpty()) {
                    appendLine("--- ÖNCEKİ SOHBET ---")
                    recentHistory.forEach { msg ->
                        appendLine("${if (msg.isUser) "Kullanıcı" else "Asistan"}: ${msg.text.take(400)}")
                    }
                    appendLine()
                }
                appendLine("Kullanıcının Sorusu: ${question.trim()}")
            }

            val jsonString = runWithFallback(primaryArchiveAskModel, fallbackArchiveAskModel) { model ->
                val buffer = StringBuilder()
                model.generateContentStream(promptText).collect { chunk ->
                    buffer.append(chunk.text.orEmpty())
                }
                buffer.toString()
            }

            if (jsonString.isBlank()) {
                return AiArchiveAskOutcome.Error("Arşiv asistanından yanıt alınamadı.")
            }
            val json = JSONObject(jsonString)
            val answer = json.optString("answer", "").trim()
            if (answer.isBlank()) {
                return AiArchiveAskOutcome.Error("Boş yanıt döndü. Soruyu biraz daha detaylandırın.")
            }
            val validIds = documents.map { it.documentId }.toSet()
            val arr = json.optJSONArray("citedDocumentIds")
            val cited = buildList {
                if (arr != null) {
                    for (i in 0 until arr.length()) {
                        val id = arr.optLong(i, -1L)
                        if (id in validIds) add(id)
                    }
                }
            }.distinct().take(6)

            AiArchiveAskOutcome.Success(
                ArchiveAssistantReply(
                    answerText = answer,
                    citedIds = cited
                )
            )
        } catch (e: TimeoutCancellationException) {
            AiArchiveAskOutcome.Error("Arşiv sorgusu zaman aşımına uğradı. Lütfen tekrar deneyin.")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Archive assistant query failed", e)
            AiArchiveAskOutcome.Error(FirebaseRuntimeHelper.friendlyAiErrorMessage(e, "Arşiv asistanı yanıt veremedi."))
        }
    }

    private val primaryQuickTextModel by lazy {
        Firebase.ai.generativeModel(
            modelName = PRIMARY_MODEL,
            generationConfig = generationConfig {
                maxOutputTokens = 1024
                thinkingConfig = thinkingConfig {
                    thinkingLevel = ThinkingLevel.LOW
                }
            }
        )
    }

    private val fallbackQuickTextModel by lazy {
        Firebase.ai.generativeModel(
            modelName = FALLBACK_MODEL,
            generationConfig = generationConfig {
                maxOutputTokens = 1024
                thinkingConfig = thinkingConfig {
                    thinkingLevel = ThinkingLevel.MINIMAL
                }
            }
        )
    }

    suspend fun generatePersonalStudyPlan(
        missedQuestions: List<String>,
        documentTitle: String = ""
    ): String {
        val prompt = buildString {
            appendLine("Sen bir çalışma koçusun. Öğrencinin aşağıdaki quizde yanlış yaptığı sorulara göre Türkçe, kısa, uygulanabilir ve maddeler halinde bir Kişisel Çalışma Planı hazırla (en fazla 10-12 satır, sade düz metin, markdown ** kullanma).")
            if (documentTitle.isNotBlank()) appendLine("Konu: $documentTitle")
            appendLine("Yanlış veya zorlanılan sorular:")
            missedQuestions.take(12).forEachIndexed { idx, q -> appendLine("${idx + 1}. $q") }
            appendLine("Plan şu başlıkları içersin: 1) Öncelikli Tekrar Konuları 2) 3 Günlük Hızlı Tekrar Planı 3) Sınav İpucu")
        }
        return runWithFallback(primaryQuickTextModel, fallbackQuickTextModel) { model ->
            model.generateContent(prompt).text.orEmpty().trim()
        }
    }

    suspend fun generateMonthlyArchiveInsight(statsSummary: String): String {
        val prompt = buildString {
            appendLine("Aşağıdaki belge tarama arşivi istatistiklerini incele ve Türkçe olarak en fazla 4-5 kısa cümlelik akıllı bir aylık değerlendirme ve pratik iyileştirme önerisi yaz (düz metin, markdown kullanma):")
            appendLine(statsSummary)
        }
        return runWithFallback(primaryQuickTextModel, fallbackQuickTextModel) { model ->
            model.generateContent(prompt).text.orEmpty().trim()
        }
    }

    suspend fun prioritizeOpenTasks(tasksSummary: String): String {
        val prompt = buildString {
            appendLine("Aşağıdaki açık toplantı görevlerini ve kritik belge tarihlerini aciliyet, risk ve etki sırasına göre en kritik olandan başlayarak Türkçe maddeler halinde sırala (en fazla 8 madde, her madde tek satır ve kısa gerekçeli olsun, düz metin, markdown ** kullanma):")
            appendLine(tasksSummary)
        }
        return runWithFallback(primaryQuickTextModel, fallbackQuickTextModel) { model ->
            model.generateContent(prompt).text.orEmpty().trim()
        }
    }

    suspend fun extractInventoryItemJson(
        sourceText: String,
        documentTitle: String = ""
    ): String {
        val prompt = buildString {
            appendLine("Aşağıdaki fiş, fatura veya garanti belgesi metninden bir envanter kaydı çıkar ve SADECE geçerli tek bir JSON nesnesi döndür (markdown kod bloğu kullanma).")
            appendLine("JSON anahtarları: name, brandModel, serialNumber, purchaseDate, warrantyEndDate, priceText")
            appendLine("Bulunamayan alanları boş string \"\" bırak. Tüm değerler Türkçe ve kısa olsun.")
            if (documentTitle.isNotBlank()) appendLine("Belge Başlığı: $documentTitle")
            appendLine("Metin:")
            appendLine(sourceText.take(3500))
        }
        return runWithFallback(primaryQuickTextModel, fallbackQuickTextModel) { model ->
            model.generateContent(prompt).text.orEmpty().trim()
        }
    }

    suspend fun draftContactFollowUpMessage(
        fullName: String,
        company: String,
        role: String,
        notes: String
    ): String {
        val prompt = buildString {
            appendLine("Aşağıdaki kartvizit/kişi bilgilerine dayanarak Türkçe, kibar, profesyonel ve kısa (en fazla 5-6 cümle) bir takip mesajı taslağı yaz. Markdown kullanma, doğrudan gönderilebilir düz metin olsun.")
            appendLine("Ad Soyad: $fullName")
            if (company.isNotBlank()) appendLine("Şirket: $company")
            if (role.isNotBlank()) appendLine("Unvan: $role")
            if (notes.isNotBlank()) appendLine("Not: $notes")
        }
        return runWithFallback(primaryQuickTextModel, fallbackQuickTextModel) { model ->
            model.generateContent(prompt).text.orEmpty().trim()
        }
    }

    suspend fun fillTemplateWithDocument(
        templateBody: String,
        documentTitle: String,
        documentText: String
    ): String {
        val prompt = buildString {
            appendLine("Aşağıdaki Türkçe resmi dilekçe/sözleşme şablonundaki köşeli parantezli [ ... ] yer tutucuları, verilen taranmış belgedeki gerçek bilgilerle doldur.")
            appendLine("Belgede bulunmayan bilgileri uydurma; o yer tutucuyu olduğu gibi bırak. Resmi üslubu koru, markdown kullanma, sadece doldurulmuş dilekçe metnini döndür.")
            if (documentTitle.isNotBlank()) appendLine("Kaynak Belge: $documentTitle")
            appendLine("--- BELGE METNİ ---")
            appendLine(documentText.take(3500))
            appendLine("--- ŞABLON ---")
            appendLine(templateBody.take(3500))
        }
        return runWithFallback(primaryQuickTextModel, fallbackQuickTextModel) { model ->
            model.generateContent(prompt).text.orEmpty().trim()
        }
    }

    data class AiAutoTagDocInput(
        val documentId: Long,
        val title: String,
        val categoryLabel: String,
        val yearText: String,
        val ocrSnippet: String
    )

    suspend fun suggestSmartAutoTagsBatch(docs: List<AiAutoTagDocInput>): Map<Long, List<String>> {
        if (docs.isEmpty()) return emptyMap()
        val prompt = buildString {
            appendLine("Sen docscanner akıllı arşiv etiketleyicisisin. Aşağıdaki taranmış belgelerin her biri için 2 ile 4 arası kısa, anlamlı Türkçe arama etiketi üret (ör. Fatura, Elektrik, Vergi, 2026, Sözleşme, Kira, Garanti, Banka, Sağlık, İmzalı).")
            appendLine("SADECE geçerli bir JSON nesnesi döndür; anahtarlar belge ID stringi (\"12\"), değerler string dizisi ([\"Etiket1\", \"Etiket2\"]) olsun. Markdown kod bloğu yazma.")
            docs.take(20).forEach { d ->
                appendLine("- id=${d.documentId} | Başlık=${d.title} | Kategori=${d.categoryLabel} | Yıl=${d.yearText} | Metin=${d.ocrSnippet.replace('\n', ' ').take(260)}")
            }
        }
        return try {
            val raw = runWithFallback(primaryQuickTextModel, fallbackQuickTextModel) { model ->
                model.generateContent(prompt).text.orEmpty().trim()
            }
            val cleaned = raw
                .removePrefix("```json")
                .removePrefix("```")
                .removeSuffix("```")
                .trim()
            val obj = JSONObject(cleaned)
            val result = mutableMapOf<Long, List<String>>()
            val keys = obj.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                val docId = k.toLongOrNull() ?: continue
                val arr = obj.optJSONArray(k) ?: continue
                val tags = buildList {
                    for (i in 0 until arr.length()) {
                        val t = arr.optString(i, "").trim().replace(",", "")
                        if (t.isNotEmpty() && t.length <= 24) add(t)
                    }
                }.distinct().take(4)
                if (tags.isNotEmpty()) {
                    result[docId] = tags
                }
            }
            result
        } catch (e: Exception) {
            Log.w(TAG, "suggestSmartAutoTagsBatch fallback to local heuristics", e)
            emptyMap()
        }
    }

    suspend fun auditScannedFormMissingFields(
        documentTitle: String,
        categoryLabel: String,
        ocrText: String,
        sourceBitmap: Bitmap? = null
    ): AiFormValidationOutcome {
        val cleanText = ocrText.trim().take(6000)
        if (sourceBitmap == null && cleanText.isEmpty()) {
            return AiFormValidationOutcome.Error("Form kontrolü için belge görseli veya metni bulunamadı.")
        }
        val resized = sourceBitmap?.let { DocumentImageProcessor.downscaleIfNeeded(it, 1280) }
        return try {
            val todayStr = java.text.SimpleDateFormat("dd.MM.yyyy", java.util.Locale("tr", "TR"))
                .format(java.util.Date())
            val promptText = buildString {
                appendLine("Sen titiz bir resmi evrak ve taranmış form denetim uzmanısın.")
                appendLine("Bugünün tarihi: $todayStr")
                appendLine("Aşağıdaki taranmış belgeyi incele ve varsa form/dilekçe/sözleşme/başvuru/kimlik alanlarındaki EKSİK, BOŞ BIRAKILMIŞ, İMZASIZ, TARİHSİZ veya BİÇİM HATALI alanları otomatik tespit et.")
                appendLine("Belge Başlığı: $documentTitle")
                appendLine("Kategori: $categoryLabel")
                if (cleanText.isNotEmpty()) {
                    appendLine("Belge OCR Metni:")
                    appendLine(cleanText)
                } else {
                    appendLine("OCR metni henüz yok; form alanlarını ve boşlukları doğrudan görselden analiz et.")
                }
                appendLine()
                appendLine("DENETİM KURALLARI:")
                appendLine("1. Boş çizgileri (____, .....), işaretlenmemiş kutucukları ([ ], ( )), boş bırakılan 'İmza', 'Tarih', 'Ad Soyad', 'T.C. Kimlik No', 'Adres', 'Telefon', 'E-posta', 'IBAN', 'Kaşe/Onay' alanlarını mutlaka sorun olarak raporla.")
                appendLine("2. T.C. Kimlik No (11 hane), IBAN (TR + 24 hane), tarih geçerliliği veya telefon biçimi hatalıysa uyar.")
                appendLine("3. Eğer belge bir form değilse (ör. sadece düz ders notu, makbuz veya okuma metni) ve eksik form alanı yoksa issues listesini boş bırak ve statusLabel='Eksik Alan Yok' yaz.")
                appendLine("4. Her sorun için severity değeri kesinlikle KRITIK, EKSIK veya KONTROL olsun.")
                appendLine("5. Tüm metinler net ve sade Türkçe olsun.")
            }

            val promptContent = content {
                if (resized != null) {
                    image(resized)
                }
                text(promptText)
            }

            val jsonString = runWithFallback(primaryFormValidationModel, fallbackFormValidationModel) { model ->
                val buffer = StringBuilder()
                model.generateContentStream(promptContent).collect { chunk ->
                    buffer.append(chunk.text.orEmpty())
                }
                buffer.toString()
            }
            if (jsonString.isBlank()) {
                return AiFormValidationOutcome.Error("Form eksik alan denetim yanıtı alınamadı.")
            }
            val json = JSONObject(jsonString)
            val issuesArr = json.optJSONArray("issues")
            val issues = buildList {
                if (issuesArr != null) {
                    for (i in 0 until minOf(issuesArr.length(), 15)) {
                        val obj = issuesArr.optJSONObject(i) ?: continue
                        val fieldLabel = obj.optString("fieldLabel", "").trim()
                        val issue = obj.optString("issue", "").trim()
                        if (fieldLabel.isNotEmpty() || issue.isNotEmpty()) {
                            add(
                                FormValidationIssue(
                                    fieldLabel = fieldLabel.ifBlank { "Form Alanı" },
                                    issue = issue,
                                    severity = obj.optString("severity", "EKSIK").trim().uppercase(java.util.Locale.US),
                                    suggestion = obj.optString("suggestion", "").trim()
                                )
                            )
                        }
                    }
                }
            }
            val verifiedArr = json.optJSONArray("verifiedChecks")
            val verified = buildList {
                if (verifiedArr != null) {
                    for (i in 0 until minOf(verifiedArr.length(), 10)) {
                        val s = verifiedArr.optString(i, "").trim()
                        if (s.isNotEmpty()) add(s)
                    }
                }
            }
            val res = AiFormValidationResult(
                readinessScore = json.optInt("readinessScore", if (issues.isEmpty()) 95 else 60).coerceIn(0, 100),
                statusLabel = json.optString("statusLabel", "").trim().ifBlank {
                    when {
                        issues.any { it.severity == "KRITIK" } -> "Kritik Eksik / Hata"
                        issues.isNotEmpty() -> "Eksik Alan Tespit Edildi"
                        else -> "Eksik Alan Yok"
                    }
                },
                summary = json.optString("summary", "").trim(),
                issues = issues,
                verifiedChecks = verified
            )
            AiFormValidationOutcome.Success(res)
        } catch (e: TimeoutCancellationException) {
            AiFormValidationOutcome.Error("Form denetimi zaman aşımına uğradı.")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Scanned form missing-field audit failed", e)
            AiFormValidationOutcome.Error(FirebaseRuntimeHelper.friendlyAiErrorMessage(e, "Form eksik alan denetimi yapılamadı."))
        } finally {
            if (resized != null && sourceBitmap != null && resized !== sourceBitmap) {
                resized.recycle()
            }
        }
    }

    suspend fun auditArchiveFormsMissingFields(candidates: List<ArchiveDocContext>): List<ArchiveFormWarning> {
        if (candidates.isEmpty()) return emptyList()
        val prompt = buildString {
            appendLine("Sen docscanner arşiv form denetçisisin. Aşağıdaki taranmış form/dilekçe/sözleşme/kimlik belgelerini incele.")
            appendLine("Yalnızca GERÇEKTEN eksik, boş bırakılmış (____, [ ], imzasız, tarihsiz, eksik TC/IBAN/adres/iletişim) veya hatalı alanı olan belgeleri raporla.")
            appendLine("SADECE geçerli bir JSON dizisi döndür (markdown bloğu yazma). Format:")
            appendLine("[{\"documentId\": 12, \"severity\": \"KRITIK|EKSIK|KONTROL\", \"missingFields\": [\"İmza\", \"Tarih\"], \"summaryNote\": \"İmza ve tarih bölümü boş bırakılmış.\"}]")
            appendLine("Eksik alanı olmayan belgeleri diziye ekleme. Hiç eksik yoksa [] döndür.")
            candidates.take(10).forEach { doc ->
                appendLine("- documentId=${doc.documentId} | Başlık=${doc.title} | Kategori=${doc.categoryLabel} | Metin=${doc.ocrText.replace('\n', ' ').take(900)}")
            }
        }
        return try {
            val raw = runWithFallback(primaryQuickTextModel, fallbackQuickTextModel) { model ->
                model.generateContent(prompt).text.orEmpty().trim()
            }
            val cleaned = raw
                .removePrefix("```json")
                .removePrefix("```")
                .removeSuffix("```")
                .trim()
            val arr = org.json.JSONArray(cleaned)
            val titleMap = candidates.associateBy({ it.documentId }, { it.title })
            buildList {
                for (i in 0 until minOf(arr.length(), 10)) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val docId = obj.optLong("documentId", -1L)
                    val title = titleMap[docId] ?: continue
                    val fieldsArr = obj.optJSONArray("missingFields")
                    val missingFields = buildList {
                        if (fieldsArr != null) {
                            for (j in 0 until minOf(fieldsArr.length(), 6)) {
                                val f = fieldsArr.optString(j, "").trim()
                                if (f.isNotEmpty()) add(f)
                            }
                        }
                    }
                    val note = obj.optString("summaryNote", "").trim()
                    if (missingFields.isNotEmpty() || note.isNotEmpty()) {
                        add(
                            ArchiveFormWarning(
                                documentId = docId,
                                documentTitle = title,
                                severity = obj.optString("severity", "EKSIK").trim().uppercase(java.util.Locale.US),
                                missingFields = missingFields.ifEmpty { listOf("Form Alanı") },
                                summaryNote = note.ifBlank { "Formda doldurulmamış alanlar tespit edildi." },
                                isAiVerified = true
                            )
                        )
                    }
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "auditArchiveFormsMissingFields fallback to local detections", e)
            emptyList()
        }
    }
}


