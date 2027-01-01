package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.BrandingWatermark
import androidx.compose.material.icons.automirrored.rounded.Chat
import androidx.compose.material.icons.automirrored.rounded.CompareArrows
import androidx.compose.material.icons.automirrored.rounded.ManageSearch
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.AspectRatio
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CoPresent
import androidx.compose.material.icons.rounded.Collections
import androidx.compose.material.icons.rounded.Compress
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.GppMaybe
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Hd
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PrivacyTip
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.DocumentWithPages

data class ToolsPickerDirectOption(
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val testTag: String,
    val onClick: () -> Unit
)

/**
 * Pure JVM-testable dialog title resolver for every ToolsScreen document-picker mode.
 */
fun resolveToolsDocPickerTitle(mode: String): String = when (mode) {
    "WATERMARK" -> "Filigran için Belge Seç"
    "LONG_IMAGE" -> "Uzun Görsel için Belge Seç"
    "BATCH_OCR" -> "Toplu OCR için Belge Seç"
    "SPLIT_PAGES" -> "Sayfa Bölmek için Belge Seç"
    "CHAT" -> "Soru Sormak için Belge Seç"
    "DOCX" -> "Word (.docx) için Belge Seç"
    "AUTO_REDACT" -> "Otomatik Sansür için Belge Seç"
    "MULTI_UP_PDF" -> "2'li / 4'lü PDF için Belge Seç"
    "QUICK_PDF" -> "Hızlı Paylaşım için Belge Seç"
    "CONTRACT_RISK" -> "Sözleşme Risk Analizi"
    "BOOK_SPLIT" -> "İkiye Bölünecek Belgeyi Seç"
    "REPLY_DRAFT" -> "Dilekçe / Resmi Yanıt Yaz"
    "SEARCHABLE_PDF" -> "Aranabilir PDF için Belge Seç"
    "PDF_SECURITY" -> "PDF Şifreleme & Kilit Açma"
    "HANDWRITING" -> "El Yazısı → Dijital Metin"
    "DEADLINE_CALENDAR" -> "Son Tarih & Takvim"
    "PDF_IMAGES" -> "PDF'ten Görsel Çıkar"
    "COMPARE" -> "Belge Karşılaştırma (Belge A)"
    "STUDY_PACK" -> "Çalışma Kartları & Test Üret"
    "PLAIN_LANGUAGE" -> "Sade Türkçeye Çevir"
    "AUDIO_READER" -> "Sesli Oku & Dinleme Özeti"
    "PDF_COMPRESS" -> "PDF Boyut Küçültme"
    "KEY_ENTITIES" -> "Önemli Bilgileri Çıkar"
    "QUICK_MESSAGE" -> "WhatsApp / E-posta Özeti"
    "MEETING_MINUTES" -> "Toplantı Özeti & Görevler"
    "WARRANTY_GUIDE" -> "Garanti & İade Rehberi"
    "QR_LABEL" -> "QR Arşiv Etiketi Üret"
    "SMART_REDACT" -> "YZ Otomatik Sansürleme"
    "PDF_HIRES_IMG" -> "PDF → HD Görsel Dışa Aktar"
    "PRESENTATION_DECK" -> "Sunum Slayt Özeti & Notlar"
    "QUALITY_AUDIT" -> "Tarama Kalitesi & Belge Kontrolü"
    "FORM_EXTRACTOR" -> "Kimlik, Pasaport & Form Okuyucu"
    "PDF_WATERMARK" -> "PDF Filigran, Damga & Bates"
    "BILINGUAL_TRANSLATE" -> "İki Dilli Çeviri & Karşılaştırmalı Özet"
    "PDF_NORMALIZER" -> "Tek Tip A4 PDF Hizalama"
    "ANOMALY_AUDIT" -> "Gizli Ücret & Anomali Tarama"
    "PDF_NUP" -> "Çoklu Sayfa A4 Dizim (2'li/4'lü/6'lı)"
    "PDF_PRIVACY" -> "PDF Meta Veri Temizleme & Paketleme"
    "PDF_BOOKLET" -> "PDF Kenar Kırpma & Kitapçık"
    "PDF_FORM_FILL" -> "PDF Form Doldur & Damga"
    "PDF_TARGET_SIZE" -> "Hedef Boyutlu PDF Paketleyici"
    else -> "Çeviri için Belge Seç"
}

/**
 * Pure JVM-testable candidate document filter for tool pickers.
 */
fun filterToolsDocPickerCandidates(
    mode: String,
    documents: List<DocumentWithPages>
): List<DocumentWithPages> =
    if (mode == "SPLIT_PAGES") documents.filter { it.pages.size >= 2 } else documents

data class ToolsDocPickerCallbacks(
    val onOpenContractAnalysis: () -> Unit,
    val onOpenReplyDraft: () -> Unit,
    val onOpenPdfSecurity: () -> Unit,
    val onOpenHandwriting: () -> Unit,
    val onOpenDeadlineExtractor: () -> Unit,
    val onOpenPdfImageExtract: () -> Unit,
    val onOpenDocumentCompare: () -> Unit,
    val onOpenStudyPack: () -> Unit,
    val onOpenPlainLanguage: () -> Unit,
    val onOpenAudioReader: () -> Unit,
    val onOpenPdfCompressor: () -> Unit,
    val onOpenTargetSizePdf: () -> Unit,
    val onOpenKeyEntities: () -> Unit,
    val onOpenQuickMessage: () -> Unit,
    val onOpenMeetingMinutes: () -> Unit,
    val onOpenWarrantyGuide: () -> Unit,
    val onOpenQrArchiveLabel: () -> Unit,
    val onOpenSmartRedaction: () -> Unit,
    val onOpenPdfHighResExport: () -> Unit,
    val onOpenPresentationDeck: () -> Unit,
    val onOpenFormExtractor: () -> Unit,
    val onOpenPdfWatermark: () -> Unit,
    val onOpenBilingualTranslate: () -> Unit,
    val onOpenPdfA4Normalizer: () -> Unit,
    val onOpenAnomalyAudit: () -> Unit,
    val onOpenPdfNupLayout: () -> Unit,
    val onOpenPdfPrivacyPackager: () -> Unit,
    val onOpenPdfBookletTrim: () -> Unit,
    val onOpenPdfFormFill: () -> Unit,
    val onOpenDocumentForWatermark: (Long) -> Unit,
    val onExportLongImageDocument: (DocumentWithPages) -> Unit,
    val onOpenBatchOcrDocument: (DocumentWithPages) -> Unit,
    val onOpenSplitDocument: (Long) -> Unit,
    val onOpenDocumentChat: (DocumentWithPages) -> Unit,
    val onExportDocxDocument: (DocumentWithPages) -> Unit,
    val onOpenAutoPiiRedact: (DocumentWithPages) -> Unit,
    val onOpenMultiUpPdf: (DocumentWithPages) -> Unit,
    val onOpenQuickPdf: (DocumentWithPages) -> Unit,
    val onAnalyzeContractDocument: (DocumentWithPages) -> Unit,
    val onSplitBookSpreadPageDoc: (DocumentWithPages) -> Unit,
    val onOpenReplyDraftForDocument: (DocumentWithPages) -> Unit,
    val onExportSearchablePdfDocument: (DocumentWithPages) -> Unit,
    val onOpenPdfSecurityForDocument: (DocumentWithPages) -> Unit,
    val onOpenHandwritingForDocument: (DocumentWithPages) -> Unit,
    val onExtractDeadlinesForDocument: (DocumentWithPages) -> Unit,
    val onExtractImagesForDocument: (DocumentWithPages) -> Unit,
    val onCompareWithDocument: (DocumentWithPages) -> Unit,
    val onGenerateStudyPackForDocument: (DocumentWithPages) -> Unit,
    val onSimplifyDocument: (DocumentWithPages) -> Unit,
    val onReadAudioForDocument: (DocumentWithPages) -> Unit,
    val onCompressPdfForDocument: (DocumentWithPages) -> Unit,
    val onExtractEntitiesForDocument: (DocumentWithPages) -> Unit,
    val onQuickMessageForDocument: (DocumentWithPages) -> Unit,
    val onMeetingMinutesForDocument: (DocumentWithPages) -> Unit,
    val onWarrantyGuideForDocument: (DocumentWithPages) -> Unit,
    val onQrArchiveLabelForDocument: (DocumentWithPages) -> Unit,
    val onSmartRedactionForDocument: (DocumentWithPages) -> Unit,
    val onPdfHighResExportForDocument: (DocumentWithPages) -> Unit,
    val onPresentationForDocument: (DocumentWithPages) -> Unit,
    val onRunQualityAuditForDocument: (DocumentWithPages) -> Unit,
    val onFormExtractorForDocument: (DocumentWithPages) -> Unit,
    val onPdfWatermarkForDocument: (DocumentWithPages) -> Unit,
    val onBilingualTranslateForDocument: (DocumentWithPages) -> Unit,
    val onPdfA4NormalizerForDocument: (DocumentWithPages) -> Unit,
    val onAnomalyAuditForDocument: (DocumentWithPages) -> Unit,
    val onPdfNupLayoutForDocument: (DocumentWithPages) -> Unit,
    val onPdfPrivacyPackagerForDocument: (DocumentWithPages) -> Unit,
    val onPdfBookletTrimForDocument: (DocumentWithPages) -> Unit,
    val onPdfFormFillForDocument: (DocumentWithPages) -> Unit,
    val onOpenTargetSizePdfForDocument: (DocumentWithPages) -> Unit,
    val onOpenDocumentForOcr: (DocumentWithPages) -> Unit
)

private fun resolveDirectOptionForMode(
    mode: String,
    callbacks: ToolsDocPickerCallbacks
): ToolsPickerDirectOption? = when (mode) {
    "CONTRACT_RISK" -> ToolsPickerDirectOption(
        "Galeriden Sözleşme Fotoğrafı Seç",
        "Kayıtlı belge olmadan doğrudan görsel yükle",
        Icons.Rounded.PhotoLibrary,
        "contract_pick_gallery_option",
        callbacks.onOpenContractAnalysis
    )
    "REPLY_DRAFT" -> ToolsPickerDirectOption(
        "Doğrudan Yaz / Görsel Yükle",
        "Kayıtlı belge olmadan konu veya fotoğraf ile taslak oluştur",
        Icons.Rounded.EditNote,
        "reply_draft_direct_option",
        callbacks.onOpenReplyDraft
    )
    "PDF_SECURITY" -> ToolsPickerDirectOption(
        "Cihazdan PDF Seç (Şifrele / Kilit Aç)",
        "Harici bir PDF dosyasına şifre ekle veya şifresini kaldır",
        Icons.Rounded.Lock,
        "pdf_security_open_external_option",
        callbacks.onOpenPdfSecurity
    )
    "HANDWRITING" -> ToolsPickerDirectOption(
        "Galeriden El Yazısı Fotoğrafı Seç",
        "Kayıtlı belge olmadan doğrudan fotoğraf yükle",
        Icons.Rounded.PhotoLibrary,
        "handwriting_pick_gallery_option",
        callbacks.onOpenHandwriting
    )
    "DEADLINE_CALENDAR" -> ToolsPickerDirectOption(
        "Galeriden Belge Fotoğrafı Seç",
        "Kayıtlı belge olmadan doğrudan tarih tara",
        Icons.Rounded.CalendarMonth,
        "deadline_pick_gallery_option",
        callbacks.onOpenDeadlineExtractor
    )
    "PDF_IMAGES" -> ToolsPickerDirectOption(
        "Cihazdan PDF Seç",
        "Harici bir PDF dosyasındaki görselleri ayır",
        Icons.Rounded.Collections,
        "pdf_images_pick_external_option",
        callbacks.onOpenPdfImageExtract
    )
    "COMPARE" -> ToolsPickerDirectOption(
        "Boş Karşılaştırma Ekranını Aç",
        "Kayıtlı belge veya galeri fotoğraflarını karşılaştır",
        Icons.AutoMirrored.Rounded.CompareArrows,
        "compare_open_direct_option",
        callbacks.onOpenDocumentCompare
    )
    "STUDY_PACK" -> ToolsPickerDirectOption(
        "Galeriden Ders Notu Seç",
        "Kayıtlı belge olmadan fotoğraf yükleyip kart üret",
        Icons.Rounded.School,
        "study_pack_open_gallery_option",
        callbacks.onOpenStudyPack
    )
    "PLAIN_LANGUAGE" -> ToolsPickerDirectOption(
        "Galeriden Görsel Seç",
        "Kayıtlı belge olmadan doğrudan fotoğraf yükle",
        Icons.AutoMirrored.Rounded.MenuBook,
        "plain_language_open_gallery_option",
        callbacks.onOpenPlainLanguage
    )
    "AUDIO_READER" -> ToolsPickerDirectOption(
        "Galeriden Görsel Seç",
        "Fotoğraftan sesli dinleme özeti oluştur",
        Icons.Rounded.GraphicEq,
        "audio_reader_open_gallery_option",
        callbacks.onOpenAudioReader
    )
    "PDF_COMPRESS" -> ToolsPickerDirectOption(
        "Cihazdan PDF Seç",
        "Harici bir PDF dosyasını küçült ve karşılaştır",
        Icons.Rounded.Compress,
        "pdf_compress_open_external_option",
        callbacks.onOpenPdfCompressor
    )
    "PDF_TARGET_SIZE" -> ToolsPickerDirectOption(
        "Cihazdan PDF Seç",
        "Harici bir PDF'i 2 MB / 5 MB / 10 MB altına paketle",
        Icons.Rounded.Compress,
        "pdf_target_open_external_option",
        callbacks.onOpenTargetSizePdf
    )
    "KEY_ENTITIES" -> ToolsPickerDirectOption(
        "Galeriden Görsel Seç",
        "Kayıtlı belge olmadan doğrudan bilgi ayıkla",
        Icons.AutoMirrored.Rounded.ManageSearch,
        "key_entities_open_gallery_option",
        callbacks.onOpenKeyEntities
    )
    "QUICK_MESSAGE" -> ToolsPickerDirectOption(
        "Galeriden Görsel Seç",
        "Kayıtlı belge olmadan hızlı mesaj hazırla",
        Icons.AutoMirrored.Rounded.Chat,
        "quick_message_open_gallery_option",
        callbacks.onOpenQuickMessage
    )
    "MEETING_MINUTES" -> ToolsPickerDirectOption(
        "Görsel Seç veya Metin Yapıştır",
        "Kayıtlı belge olmadan karar & görev çıkar",
        Icons.Rounded.Groups,
        "meeting_minutes_open_gallery_option",
        callbacks.onOpenMeetingMinutes
    )
    "WARRANTY_GUIDE" -> ToolsPickerDirectOption(
        "Galeriden Görsel Seç",
        "Kayıtlı belge olmadan fatura/garanti incele",
        Icons.Rounded.VerifiedUser,
        "warranty_open_gallery_option",
        callbacks.onOpenWarrantyGuide
    )
    "QR_LABEL" -> ToolsPickerDirectOption(
        "Boş Klasör Etiketi Oluştur",
        "Fiziksel dosya veya raf için özel etiket",
        Icons.Rounded.QrCode2,
        "qr_label_open_blank_option",
        callbacks.onOpenQrArchiveLabel
    )
    "SMART_REDACT" -> ToolsPickerDirectOption(
        "Galeriden Görsel Seç",
        "T.C., IBAN, adres ve imzayı otomatik sansürle",
        Icons.Rounded.PrivacyTip,
        "smart_redact_open_gallery_option",
        callbacks.onOpenSmartRedaction
    )
    "PDF_HIRES_IMG" -> ToolsPickerDirectOption(
        "Cihazdan PDF Seç",
        "150-450 DPI yüksek çözünürlüklü PNG / JPEG üret",
        Icons.Rounded.Hd,
        "pdf_hires_open_external_option",
        callbacks.onOpenPdfHighResExport
    )
    "PRESENTATION_DECK" -> ToolsPickerDirectOption(
        "Görsel Seç veya Metin Yapıştır",
        "Kayıtlı belge olmadan 16:9 slayt ve konuşma notu üret",
        Icons.Rounded.CoPresent,
        "presentation_open_direct_option",
        callbacks.onOpenPresentationDeck
    )
    "FORM_EXTRACTOR" -> ToolsPickerDirectOption(
        "Galeriden Görsel Seç",
        "Kayıtlı belge olmadan kimlik, pasaport veya form oku",
        Icons.Rounded.Badge,
        "form_extractor_open_gallery_option",
        callbacks.onOpenFormExtractor
    )
    "PDF_WATERMARK" -> ToolsPickerDirectOption(
        "Cihazdan PDF Seç",
        "Herhangi bir PDF'e filigran, damga ve Bates numarası bas",
        Icons.AutoMirrored.Rounded.BrandingWatermark,
        "pdf_watermark_open_external_option",
        callbacks.onOpenPdfWatermark
    )
    "BILINGUAL_TRANSLATE" -> ToolsPickerDirectOption(
        "Görsel Seç veya Metin Yapıştır",
        "Kayıtlı belge olmadan yan yana çeviri & özet üret",
        Icons.Rounded.Translate,
        "bilingual_open_gallery_option",
        callbacks.onOpenBilingualTranslate
    )
    "PDF_NORMALIZER" -> ToolsPickerDirectOption(
        "Cihazdan PDF Seç",
        "Karışık boyuttaki sayfaları tek tip A4'e dönüştür",
        Icons.Rounded.AspectRatio,
        "pdf_norm_open_external_option",
        callbacks.onOpenPdfA4Normalizer
    )
    "ANOMALY_AUDIT" -> ToolsPickerDirectOption(
        "Görsel Seç veya Metin Yapıştır",
        "Kayıtlı belge olmadan gizli ücret ve KDV anomalisi tara",
        Icons.Rounded.GppMaybe,
        "anomaly_open_gallery_option",
        callbacks.onOpenAnomalyAudit
    )
    "PDF_NUP" -> ToolsPickerDirectOption(
        "Cihazdan PDF Seç",
        "Herhangi bir PDF'i tek A4'e 2'li, 4'lü veya 6'lı diz",
        Icons.Rounded.GridView,
        "pdf_nup_open_external_option",
        callbacks.onOpenPdfNupLayout
    )
    "PDF_PRIVACY" -> ToolsPickerDirectOption(
        "Cihazdan PDF Seç",
        "Herhangi bir PDF'in meta verilerini temizleyip güvenli paketle",
        Icons.Rounded.VerifiedUser,
        "pdf_privacy_open_external_option",
        callbacks.onOpenPdfPrivacyPackager
    )
    "PDF_BOOKLET" -> ToolsPickerDirectOption(
        "Cihazdan PDF Seç",
        "Herhangi bir PDF'in kenarlarını kırp ve yazdırılabilir A4 kitapçık diz",
        Icons.Rounded.AutoStories,
        "pdf_booklet_open_external_option",
        callbacks.onOpenPdfBookletTrim
    )
    "PDF_FORM_FILL" -> ToolsPickerDirectOption(
        "Cihazdan PDF Seç",
        "Herhangi bir PDF formuna metin, tik, tarih ve damga ekle",
        Icons.Rounded.EditNote,
        "pdf_form_fill_open_external_option",
        callbacks.onOpenPdfFormFill
    )
    else -> null
}

private fun dispatchDocumentSelection(
    mode: String,
    doc: DocumentWithPages,
    callbacks: ToolsDocPickerCallbacks
) {
    when (mode) {
        "WATERMARK" -> callbacks.onOpenDocumentForWatermark(doc.document.id)
        "LONG_IMAGE" -> callbacks.onExportLongImageDocument(doc)
        "BATCH_OCR" -> callbacks.onOpenBatchOcrDocument(doc)
        "SPLIT_PAGES" -> callbacks.onOpenSplitDocument(doc.document.id)
        "CHAT" -> callbacks.onOpenDocumentChat(doc)
        "DOCX" -> callbacks.onExportDocxDocument(doc)
        "AUTO_REDACT" -> callbacks.onOpenAutoPiiRedact(doc)
        "MULTI_UP_PDF" -> callbacks.onOpenMultiUpPdf(doc)
        "QUICK_PDF" -> callbacks.onOpenQuickPdf(doc)
        "CONTRACT_RISK" -> callbacks.onAnalyzeContractDocument(doc)
        "BOOK_SPLIT" -> callbacks.onSplitBookSpreadPageDoc(doc)
        "REPLY_DRAFT" -> callbacks.onOpenReplyDraftForDocument(doc)
        "SEARCHABLE_PDF" -> callbacks.onExportSearchablePdfDocument(doc)
        "PDF_SECURITY" -> callbacks.onOpenPdfSecurityForDocument(doc)
        "HANDWRITING" -> callbacks.onOpenHandwritingForDocument(doc)
        "DEADLINE_CALENDAR" -> callbacks.onExtractDeadlinesForDocument(doc)
        "PDF_IMAGES" -> callbacks.onExtractImagesForDocument(doc)
        "COMPARE" -> callbacks.onCompareWithDocument(doc)
        "STUDY_PACK" -> callbacks.onGenerateStudyPackForDocument(doc)
        "PLAIN_LANGUAGE" -> callbacks.onSimplifyDocument(doc)
        "AUDIO_READER" -> callbacks.onReadAudioForDocument(doc)
        "PDF_COMPRESS" -> callbacks.onCompressPdfForDocument(doc)
        "KEY_ENTITIES" -> callbacks.onExtractEntitiesForDocument(doc)
        "QUICK_MESSAGE" -> callbacks.onQuickMessageForDocument(doc)
        "MEETING_MINUTES" -> callbacks.onMeetingMinutesForDocument(doc)
        "WARRANTY_GUIDE" -> callbacks.onWarrantyGuideForDocument(doc)
        "QR_LABEL" -> callbacks.onQrArchiveLabelForDocument(doc)
        "SMART_REDACT" -> callbacks.onSmartRedactionForDocument(doc)
        "PDF_HIRES_IMG" -> callbacks.onPdfHighResExportForDocument(doc)
        "PRESENTATION_DECK" -> callbacks.onPresentationForDocument(doc)
        "QUALITY_AUDIT" -> callbacks.onRunQualityAuditForDocument(doc)
        "FORM_EXTRACTOR" -> callbacks.onFormExtractorForDocument(doc)
        "PDF_WATERMARK" -> callbacks.onPdfWatermarkForDocument(doc)
        "BILINGUAL_TRANSLATE" -> callbacks.onBilingualTranslateForDocument(doc)
        "PDF_NORMALIZER" -> callbacks.onPdfA4NormalizerForDocument(doc)
        "ANOMALY_AUDIT" -> callbacks.onAnomalyAuditForDocument(doc)
        "PDF_NUP" -> callbacks.onPdfNupLayoutForDocument(doc)
        "PDF_PRIVACY" -> callbacks.onPdfPrivacyPackagerForDocument(doc)
        "PDF_BOOKLET" -> callbacks.onPdfBookletTrimForDocument(doc)
        "PDF_FORM_FILL" -> callbacks.onPdfFormFillForDocument(doc)
        "PDF_TARGET_SIZE" -> callbacks.onOpenTargetSizePdfForDocument(doc)
        else -> callbacks.onOpenDocumentForOcr(doc)
    }
}

/**
 * Data-driven document picker dialog extracted from ToolsScreen, replacing ~1050 lines of
 * repeated mode cards while keeping every testTag, Turkish title, and callback intact.
 */
@Composable
fun ToolsDocumentPickerDialog(
    mode: String,
    allDocuments: List<DocumentWithPages>,
    callbacks: ToolsDocPickerCallbacks,
    onDismiss: () -> Unit
) {
    val directOption = resolveDirectOptionForMode(mode, callbacks)
    val candidates = filterToolsDocPickerCandidates(mode, allDocuments)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(resolveToolsDocPickerTitle(mode)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (directOption != null) {
                    Surface(
                        onClick = {
                            onDismiss()
                            directOption.onClick()
                        },
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag(directOption.testTag)
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = directOption.icon,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Column {
                                Text(
                                    text = directOption.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                Text(
                                    text = directOption.subtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                                )
                            }
                        }
                    }
                }
                if (allDocuments.isEmpty()) {
                    if (directOption == null) {
                        Text("Henüz taranmış belge bulunmuyor.")
                    }
                } else if (candidates.isEmpty()) {
                    Text("En az 2 sayfalı belge bulunmuyor.")
                } else {
                    LazyColumn(
                        modifier = Modifier.height(220.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        items(candidates, key = { it.document.id }) { doc ->
                            Surface(
                                onClick = {
                                    onDismiss()
                                    dispatchDocumentSelection(mode, doc, callbacks)
                                },
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text(doc.document.title, style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        text = "${doc.pages.size} sayfa",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Kapat") }
        }
    )
}
