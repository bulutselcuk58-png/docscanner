package com.example.scanner

import android.graphics.Bitmap
import android.util.Log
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

sealed interface AiBilingualOutcome {
    data class Success(val result: AiBilingualTranslateResult) : AiBilingualOutcome
    data class Error(val message: String) : AiBilingualOutcome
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
                            values = listOf("TC_KIMLIK", "IBAN", "PHONE", "CARD_NO", "TAX_NO", "EMAIL", "ADDRESS", "SIGNATURE", "OTHER"),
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
            "nextMeetingDate" to Schema.string(description = "Next meeting date/time if mentioned, else empty string")
        )
    )

    private fun meetingMinutesModelConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = meetingMinutesSchema
        maxOutputTokens = 4096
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

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T
    ): T {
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
            AiCornerOutcome.Error(e.localizedMessage ?: "Yapay zeka kenar algılama başarısız oldu.")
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
            AiSummaryOutcome.Error(e.localizedMessage ?: "Belge özetlenemedi.")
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
            AiOcrOutcome.Error(e.localizedMessage ?: "OCR işlemi başarısız oldu.")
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
            AiTextOutcome.Error(e.localizedMessage ?: "Çeviri başarısız oldu.")
        }
    }

    suspend fun polishOcrText(text: String): AiTextOutcome {
        if (text.isBlank()) return AiTextOutcome.Error("Düzenlenecek metin boş.")
        return try {
            val prompt = "Aşağıdaki OCR tarama çıktısındaki gereksiz satır kırılmalarını, bariz karakter/harf okuma hatalarını ve noktalama bozukluklarını " +
                "metnin orijinal dilini ve anlamını koruyarak profesyonelce düzelt. Yeni bilgi ekleme, sadece temizlenmiş metni döndür:\n\n$text"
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
            Log.e(TAG, "AI polish timed out", e)
            AiTextOutcome.Error("Metin düzenleme zaman aşımına uğradı.")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "AI polish failed", e)
            AiTextOutcome.Error(e.localizedMessage ?: "Metin düzenlenemedi.")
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
            AiTextOutcome.Error(e.localizedMessage ?: "Okuma başarısız oldu.")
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
            AiReceiptOutcome.Error(e.localizedMessage ?: "Fiş/fatura analizi başarısız oldu.")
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
            AiBusinessCardOutcome.Error(e.localizedMessage ?: "Kartvizit analizi başarısız oldu.")
        } finally {
            if (resized !== sourceBitmap) resized.recycle()
        }
    }

    suspend fun askAboutDocument(
        documentTitle: String,
        extractedText: String,
        sourceBitmap: Bitmap?,
        history: List<DocumentChatMessage>,
        question: String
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
                appendLine()
                appendLine("Belge adı: $documentTitle")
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
            AiTextOutcome.Error(e.localizedMessage ?: "Soru yanıtlanamadı.")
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
            AiMetadataOutcome.Error(e.localizedMessage ?: "Başlık ve etiket önerilemedi.")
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
            AiImageCleanupOutcome.Error(e.localizedMessage ?: "YZ ile parmak ve kırışıklık temizlenemedi.")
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
            AiTableOutcome.Error(e.localizedMessage ?: "Tablo çıkarılamadı.")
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
                    "Bu belge görselindeki hassas kişisel, iletişim ve finansal verileri tespit et: " +
                        "1) T.C. Kimlik Numarası / Kimlik Seri No (TC_KIMLIK), " +
                        "2) IBAN / Banka Hesap Numarası (IBAN), " +
                        "3) Telefon / Cep / Faks Numarası (PHONE), " +
                        "4) Kredi veya Banka Kartı Numarası (CARD_NO), " +
                        "5) Vergi Numarası / MERSİS / Sicil No (TAX_NO), " +
                        "6) E-posta Adresi (EMAIL), " +
                        "7) Açık Ev / İş Adresi satırları (ADDRESS), " +
                        "8) Islak İmza veya Kaşe Alanı (SIGNATURE). " +
                        "Sadece hassas değerin bulunduğu kutuyu 0..1000 aralığında (left, top, right, bottom) tam kapsayacak şekilde döndür; " +
                        "sayfanın başlık etiketini veya ilgisiz satırları kapsama. " +
                        "maskedPreview alanında gizlilik için ortasını yıldızla (örn. 12***89 veya ah***@mail.com)."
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
                    for (i in 0 until minOf(itemsJson.length(), 30)) {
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
            AiPiiOutcome.Error(e.localizedMessage ?: "Gizli bilgiler taranamadı.")
        } finally {
            if (resized !== sourceBitmap) resized.recycle()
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
            AiContractOutcome.Error(e.localizedMessage ?: "Sözleşme analizi başarısız oldu.")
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
            AiSearchableOcrOutcome.Error(e.localizedMessage ?: "Sayfa OCR işlemi başarısız oldu.")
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
            AiReplyDraftOutcome.Error(e.localizedMessage ?: "Dilekçe/yanıt taslağı oluşturulamadı.")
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
            AiHandwritingOutcome.Error(e.localizedMessage ?: "El yazısı metne dönüştürülemedi.")
        } finally {
            if (resized !== sourceBitmap) resized.recycle()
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
            AiDeadlineOutcome.Error(e.localizedMessage ?: "Tarihler analiz edilemedi.")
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
            AiCompareOutcome.Error(e.localizedMessage ?: "Belgeler karşılaştırılamadı.")
        } finally {
            if (resizedA != null && bitmapA != null && resizedA !== bitmapA) resizedA.recycle()
            if (resizedB != null && bitmapB != null && resizedB !== bitmapB) resizedB.recycle()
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
            AiStudyPackOutcome.Error(e.localizedMessage ?: "Çalışma seti oluşturulamadı.")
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
            AiPlainLanguageOutcome.Error(e.localizedMessage ?: "Belge sadeleştirilemedi.")
        } finally {
            if (resized != null && sourceBitmap != null && resized !== sourceBitmap) {
                resized.recycle()
            }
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
            AiAudioSummaryOutcome.Error(e.localizedMessage ?: "Sesli özet oluşturulamadı.")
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
            AiChecklistExtractOutcome.Error(e.localizedMessage ?: "Kontrol listesi çıkarılamadı.")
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
            AiKeyEntitiesOutcome.Error(e.localizedMessage ?: "Bilgiler çıkarılamadı.")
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
            AiQuickMessageOutcome.Error(e.localizedMessage ?: "Mesaj özeti oluşturulamadı.")
        } finally {
            if (resized != null && sourceBitmap != null && resized !== sourceBitmap) {
                resized.recycle()
            }
        }
    }

    suspend fun extractMeetingMinutes(
        sourceBitmap: Bitmap?,
        extraText: String = "",
        documentTitle: String = ""
    ): AiMeetingMinutesOutcome {
        val cleanText = extraText.trim().take(14_000)
        if (sourceBitmap == null && cleanText.isEmpty()) {
            return AiMeetingMinutesOutcome.Error("Analiz için toplantı notu görseli veya metni gereklidir.")
        }
        val resized = sourceBitmap?.let { DocumentImageProcessor.downscaleIfNeeded(it, 1536) }
        return try {
            val promptText = buildString {
                appendLine("Bu toplantı notunu, tutanağı veya el yazısı sayfa görüntüsünü dikkatle incele ve yapılandırılmış Türkçe toplantı özeti çıkar.")
                if (documentTitle.isNotBlank()) appendLine("Belge başlığı: $documentTitle")
                if (cleanText.isNotEmpty()) {
                    appendLine()
                    appendLine("Toplantı metni:")
                    appendLine(cleanText)
                }
                appendLine()
                appendLine("Kurallar:")
                appendLine("1. summary: 2-3 cümlelik net bir özet yaz.")
                appendLine("2. decisions: Alınan somut kararları madde madde yaz.")
                appendLine("3. actionItems: Yapılacak görevleri (task), varsa sorumluyu (owner) ve varsa hedef tarihi (dueDate) çıkar.")
                appendLine("4. Belgede olmayan kişi, karar veya tarih uydurma.")
            }
            val promptContent = content {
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
                    for (i in 0 until minOf(actionArr.length(), 20)) {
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

            val result = AiMeetingMinutesResult(
                title = json.optString("title", "").trim().ifBlank { documentTitle.ifBlank { "Toplantı Özeti" } },
                summary = json.optString("summary", "").trim(),
                attendees = readStringList("attendees", 15),
                decisions = readStringList("decisions", 15),
                actionItems = actions,
                nextMeetingDate = json.optString("nextMeetingDate", "").trim()
            )
            if (!result.hasContent) {
                return AiMeetingMinutesOutcome.Error("Metinden belirgin bir karar veya görev özeti çıkarılamadı.")
            }
            AiMeetingMinutesOutcome.Success(result)
        } catch (e: TimeoutCancellationException) {
            AiMeetingMinutesOutcome.Error("Toplantı analizi zaman aşımına uğradı. Lütfen tekrar deneyin.")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Meeting minutes extraction failed", e)
            AiMeetingMinutesOutcome.Error(e.localizedMessage ?: "Toplantı özeti çıkarılamadı.")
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
            AiWarrantyGuideOutcome.Error(e.localizedMessage ?: "Garanti rehberi oluşturulamadı.")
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
            AiPresentationOutcome.Error(e.localizedMessage ?: "Sunum slayt özeti üretilemedi.")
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
            AiMultiDocBriefingOutcome.Error(e.localizedMessage ?: "Yönetici brifingi oluşturulamadı.")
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
            AiFormExtractOutcome.Error(e.localizedMessage ?: "Form alanları okunamadı.")
        } finally {
            if (resized != null && sourceBitmap != null && resized !== sourceBitmap) {
                resized.recycle()
            }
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
            AiBilingualOutcome.Error(e.localizedMessage ?: "İki dilli çeviri başarısız oldu.")
        } finally {
            if (resized != null && sourceBitmap != null && resized !== sourceBitmap) {
                resized.recycle()
            }
        }
    }
}
