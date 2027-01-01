package com.example.ui.screens

import android.content.ClipData
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.BrandingWatermark
import androidx.compose.material.icons.automirrored.rounded.CallSplit
import androidx.compose.material.icons.automirrored.rounded.Chat
import androidx.compose.material.icons.automirrored.rounded.CompareArrows
import androidx.compose.material.icons.automirrored.rounded.FactCheck
import androidx.compose.material.icons.automirrored.rounded.ManageSearch
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.automirrored.rounded.MergeType
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.AspectRatio
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.Collections
import androidx.compose.material.icons.rounded.Compress
import androidx.compose.material.icons.rounded.ContactPhone
import androidx.compose.material.icons.rounded.CoPresent
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.DocumentScanner
import androidx.compose.material.icons.rounded.Draw
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.EventAvailable
import androidx.compose.material.icons.rounded.FolderZip
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.GppMaybe
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Hd
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.PrivacyTip
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.QuestionAnswer
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.Summarize
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.Timeline
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.ViewStream
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import com.example.core.safeCopyPlainText
import com.example.core.safeLaunchActivityResult
import com.example.data.DocumentWithPages
import com.example.scanner.CaptureMode
import com.example.ui.components.CatalogToolEntry
import com.example.ui.components.OfflineAiStatusBanner
import com.example.ui.components.ToolGridRow
import com.example.ui.components.ToolItem
import com.example.ui.components.ToolPinManagerDialog
import com.example.ui.components.ToolSearchResultRow
import com.example.ui.components.ToolSection
import com.example.ui.components.ToolsCompactHalfCard
import com.example.ui.components.ToolsDensityMode
import com.example.ui.components.ToolsDensityToggleChip
import com.example.ui.components.ToolsGlobalDocumentMatchRow
import com.example.ui.components.ToolsDocPickerCallbacks
import com.example.ui.components.ToolsDocumentPickerDialog
import com.example.ui.components.ToolsPinnedStripSection
import com.example.ui.components.ToolsSearchEmptyState
import com.example.ui.components.ToolsWideBannerCard
import com.example.ui.components.computeToolsFilterSummary
import com.example.ui.components.filterMatchingDocumentsForGlobalSearch
import com.example.ui.theme.FavoriteGold
import com.example.scanner.ToolCatalogCategory
import com.example.viewmodel.QrResultState

@Composable
fun ToolsScreen(
    allDocuments: List<DocumentWithPages>,
    qrState: QrResultState,
    onStartScan: (CaptureMode) -> Unit,
    onImportGallery: (List<Uri>) -> Unit,
    onImportOcrImage: (Uri) -> Unit,
    onScanQrGallery: (Uri) -> Unit,
    onClearQrState: () -> Unit,
    onOpenSignatures: () -> Unit,
    onMergeDocuments: (List<DocumentWithPages>, String) -> Unit,
    onOpenDocumentForWatermark: (Long) -> Unit,
    onOpenDocumentForOcr: (DocumentWithPages) -> Unit,
    onOpenBatchOcrDocument: (DocumentWithPages) -> Unit = {},
    onExportLongImageDocument: (DocumentWithPages) -> Unit = {},
    onOpenVault: () -> Unit = {},
    onOpenBackup: () -> Unit = {},
    onImportPdf: (Uri) -> Unit = {},
    onOpenIdCardA4: () -> Unit = {},
    onOpenSplitDocument: (Long) -> Unit = {},
    onOpenReceiptReport: () -> Unit = {},
    onOpenBusinessCard: () -> Unit = {},
    onOpenReminders: () -> Unit = {},
    reminderCount: Int = 0,
    onOpenDocumentChat: (DocumentWithPages) -> Unit = {},
    onExportDocxDocument: (DocumentWithPages) -> Unit = {},
    onOpenTableExtract: () -> Unit = {},
    onOpenAutoPiiRedact: (DocumentWithPages) -> Unit = {},
    onOpenMultiUpPdf: (DocumentWithPages) -> Unit = {},
    onOpenQuickPdf: (DocumentWithPages) -> Unit = {},
    onOpenContractAnalysis: () -> Unit = {},
    onAnalyzeContractDocument: (DocumentWithPages) -> Unit = {},
    onSplitBookSpreadPageDoc: (DocumentWithPages) -> Unit = {},
    onOpenReplyDraft: () -> Unit = {},
    onOpenReplyDraftForDocument: (DocumentWithPages) -> Unit = {},
    onExportSearchablePdfDocument: (DocumentWithPages) -> Unit = {},
    onOpenHandwriting: () -> Unit = {},
    onOpenHandwritingForDocument: (DocumentWithPages) -> Unit = {},
    onOpenPdfSecurity: () -> Unit = {},
    onOpenPdfSecurityForDocument: (DocumentWithPages) -> Unit = {},
    onOpenExpiryDashboard: () -> Unit = {},
    onOpenDeadlineExtractor: () -> Unit = {},
    onExtractDeadlinesForDocument: (DocumentWithPages) -> Unit = {},
    onOpenPdfImageExtract: () -> Unit = {},
    onExtractImagesForDocument: (DocumentWithPages) -> Unit = {},
    onOpenDocumentCompare: () -> Unit = {},
    onCompareWithDocument: (DocumentWithPages) -> Unit = {},
    onOpenStudyPack: () -> Unit = {},
    onGenerateStudyPackForDocument: (DocumentWithPages) -> Unit = {},
    onOpenPdfOrganizer: () -> Unit = {},
    onOpenStorageHygiene: () -> Unit = {},
    onOpenPlainLanguage: () -> Unit = {},
    onSimplifyDocument: (DocumentWithPages) -> Unit = {},
    onOpenAudioReader: () -> Unit = {},
    onReadAudioForDocument: (DocumentWithPages) -> Unit = {},
    onOpenPdfCompressor: () -> Unit = {},
    onCompressPdfForDocument: (DocumentWithPages) -> Unit = {},
    onOpenKeyEntities: () -> Unit = {},
    onExtractEntitiesForDocument: (DocumentWithPages) -> Unit = {},
    onOpenZipExport: () -> Unit = {},
    onOpenTimeline: () -> Unit = {},
    onOpenQuickMessage: () -> Unit = {},
    onQuickMessageForDocument: (DocumentWithPages) -> Unit = {},
    onOpenExternalPdfMerge: () -> Unit = {},
    onOpenMeetingMinutes: () -> Unit = {},
    onMeetingMinutesForDocument: (DocumentWithPages) -> Unit = {},
    onOpenExternalPdfSplit: () -> Unit = {},
    onOpenWarrantyGuide: () -> Unit = {},
    onWarrantyGuideForDocument: (DocumentWithPages) -> Unit = {},
    onOpenQrArchiveLabel: () -> Unit = {},
    onQrArchiveLabelForDocument: (DocumentWithPages) -> Unit = {},
    onOpenSmartRedaction: () -> Unit = {},
    onSmartRedactionForDocument: (DocumentWithPages) -> Unit = {},
    onOpenPdfHighResExport: () -> Unit = {},
    onPdfHighResExportForDocument: (DocumentWithPages) -> Unit = {},
    onOpenPresentationDeck: () -> Unit = {},
    onPresentationForDocument: (DocumentWithPages) -> Unit = {},
    onOpenBatchQrSheet: () -> Unit = {},
    onOpenMultiDocBriefing: () -> Unit = {},
    onOpenPortfolioPdf: () -> Unit = {},
    onRunQualityAuditForDocument: (DocumentWithPages) -> Unit = {},
    onOpenFormExtractor: () -> Unit = {},
    onFormExtractorForDocument: (DocumentWithPages) -> Unit = {},
    onOpenPdfWatermark: () -> Unit = {},
    onPdfWatermarkForDocument: (DocumentWithPages) -> Unit = {},
    onOpenBilingualTranslate: () -> Unit = {},
    onBilingualTranslateForDocument: (DocumentWithPages) -> Unit = {},
    onOpenPdfA4Normalizer: () -> Unit = {},
    onPdfA4NormalizerForDocument: (DocumentWithPages) -> Unit = {},
    onOpenAnomalyAudit: () -> Unit = {},
    onAnomalyAuditForDocument: (DocumentWithPages) -> Unit = {},
    onOpenPdfNupLayout: () -> Unit = {},
    onPdfNupLayoutForDocument: (DocumentWithPages) -> Unit = {},
    onOpenPdfPrivacyPackager: () -> Unit = {},
    onPdfPrivacyPackagerForDocument: (DocumentWithPages) -> Unit = {},
    onOpenPdfBookletTrim: () -> Unit = {},
    onPdfBookletTrimForDocument: (DocumentWithPages) -> Unit = {},
    onOpenPdfFormFill: () -> Unit = {},
    onPdfFormFillForDocument: (DocumentWithPages) -> Unit = {},
    onOpenArchiveAssistant: () -> Unit = {},
    onOpenDailyControlCenter: () -> Unit = {},
    onOpenArchiveStats: () -> Unit = {},
    onOpenInventory: () -> Unit = {},
    onOpenContactsDirectory: () -> Unit = {},
    onOpenTemplateLibrary: () -> Unit = {},
    onOpenCatalogPdf: () -> Unit = {},
    onOpenTargetSizePdf: () -> Unit = {},
    onOpenTargetSizePdfForDocument: (DocumentWithPages) -> Unit = {},
    onOpenCloudArchive: () -> Unit = {},
    pinnedToolIds: List<String> = emptyList(),
    recentToolIds: List<String> = emptyList(),
    onTogglePinTool: (String) -> Unit = {},
    onRecordToolUsed: (String) -> Unit = {},
    onClearRecentTools: () -> Unit = {},
    onOpenQuickCommand: () -> Unit = {},
    usageProfile: String = "BUSINESS",
    onChangeUsageProfile: (String) -> Unit = {},
    isOnline: Boolean = true,
    offlineAiPendingCount: Int = 0,
    onSyncOfflineAiNow: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val clipboard = LocalClipboard.current
    val scope = rememberCoroutineScope()
    var showMergeDialog by remember { mutableStateOf(false) }
    var showDocPickerFor by remember { mutableStateOf<String?>(null) }
    var showPinManagerDialog by remember { mutableStateOf(false) }
    var toolSearchQuery by remember { mutableStateOf("") }
    var selectedToolCategory by remember { mutableStateOf(ToolCatalogCategory.ALL) }

    val multiGalleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 10)
    ) { uris ->
        if (uris.isNotEmpty()) onImportGallery(uris)
    }

    val pdfPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) onImportPdf(uri)
    }

    val ocrPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) onImportOcrImage(uri)
    }

    val qrPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) onScanQrGallery(uri)
    }

    val primaryAccent = MaterialTheme.colorScheme.primary
    val secondaryAccent = MaterialTheme.colorScheme.secondary
    val tertiaryAccent = MaterialTheme.colorScheme.tertiary
    val errorAccent = MaterialTheme.colorScheme.error
    val neutralAccent = MaterialTheme.colorScheme.onSurfaceVariant
    val catalog = listOf(
        CatalogToolEntry("archive_assistant", "Tüm Arşiv YZ Asistanı", "Tüm belgelerinizi tarayıp kanıtlı Türkçe yanıt üretir", "arsiv asistan soru sor sohbet coklu belge ai tum belgeler", ToolCatalogCategory.AI, Icons.Rounded.QuestionAnswer, primaryAccent, onOpenArchiveAssistant),
        CatalogToolEntry("pdf_target_packager", "Hedef Boyutlu PDF Paketleyici (2/5/10 MB)", "E-posta veya portal sınırının altına otomatik sıkıştır", "hedef boyut pdf paketleyici 1 mb 2 mb 5 mb 10 mb sikistir email portal", ToolCatalogCategory.PDF, Icons.Rounded.Compress, secondaryAccent) { showDocPickerFor = "PDF_TARGET_SIZE" },
        CatalogToolEntry("anomaly_audit", "Gizli Ücret & Anomali Tarama", "Fatura ve sözleşmelerde gizli komisyon, KDV ve yenileme tuzakları", "gizli ucret anomali fatura kdv matematik hata komisyon yenileme tuzak ai", ToolCatalogCategory.AI, Icons.Rounded.GppMaybe, errorAccent) { showDocPickerFor = "ANOMALY_AUDIT" },
        CatalogToolEntry("pdf_privacy_packager", "PDF Meta Veri & Güvenli Paketleme", "Paylaşım öncesi yazar, XMP ve not izlerini tek adımda temizle", "pdf meta veri gizlilik temizle xmp yazar cihaz guvenli paketle sifre", ToolCatalogCategory.PDF, Icons.Rounded.VerifiedUser, primaryAccent) { showDocPickerFor = "PDF_PRIVACY" },
        CatalogToolEntry("pdf_nup_layout", "Çoklu Sayfa A4 Dizim (2'li/4'lü/6'lı)", "Birden fazla sayfayı kesim çizgili tek A4 yaprağa dizer", "coklu sayfa a4 dizim 2li 4lu 6li nup kagit tasarruf kesim", ToolCatalogCategory.PDF, Icons.Rounded.GridView, secondaryAccent) { showDocPickerFor = "PDF_NUP" },
        CatalogToolEntry("pdf_booklet_trim", "PDF Kenar Kırpma & Kitapçık", "Boş kenarları kırpıp yazdırılabilir A4 kitapçık dizer", "pdf kenar boslugu kirpma kitapcik baski booklet cift yonlu katlama", ToolCatalogCategory.PDF, Icons.Rounded.AutoStories, tertiaryAccent) { showDocPickerFor = "PDF_BOOKLET" },
        CatalogToolEntry("pdf_form_fill", "PDF Form Doldur & Damga", "PDF üzerine metin, tik ✓, çarpı ✗, tarih ve damga yerleştir", "pdf form doldur metin tik onay carpi tarih damga imza kase", ToolCatalogCategory.PDF, Icons.Rounded.EditNote, primaryAccent) { showDocPickerFor = "PDF_FORM_FILL" },
        CatalogToolEntry("bilingual_translate", "İki Dilli Çeviri & Karşılaştırmalı Özet", "Yan yana orijinal/çeviri sütunları ve nüans özeti", "iki dilli yan yana ceviri karsilastirmali ozet tercume ai", ToolCatalogCategory.AI, Icons.Rounded.Translate, tertiaryAccent) { showDocPickerFor = "BILINGUAL_TRANSLATE" },
        CatalogToolEntry("pdf_a4_normalizer", "Tek Tip A4 PDF Hizalama", "Karışık boyuttaki sayfaları tek tip A4'e eşitler", "tek tip a4 hizalama pdf boyut esitle sayfa yonu baski", ToolCatalogCategory.PDF, Icons.Rounded.AspectRatio, primaryAccent) { showDocPickerFor = "PDF_NORMALIZER" },
        CatalogToolEntry("form_extractor", "Kimlik, Pasaport & Form Okuyucu", "T.C., ad, tarih, MRZ ve form alanlarını ayıkla", "kimlik pasaport ehliyet form basvuru tc ad soyad mrz csv ai", ToolCatalogCategory.AI, Icons.Rounded.Badge, tertiaryAccent) { showDocPickerFor = "FORM_EXTRACTOR" },
        CatalogToolEntry("pdf_watermark_stamp", "PDF Filigran, Damga & Bates", "GİZLİDİR filigranı, tarih damgası ve sayfa numarası", "pdf filigran damga watermark bates sayfa numarasi onay gizlidir taslak", ToolCatalogCategory.PDF, Icons.AutoMirrored.Rounded.BrandingWatermark, errorAccent) { showDocPickerFor = "PDF_WATERMARK" },
        CatalogToolEntry("quality_audit", "Tarama Kalitesi & Belge Kontrolü", "Netlik, ışık, çözünürlük ve OCR denetimi", "kalite netlik cozunurluk isik kontrol denetim bulanik ocr", ToolCatalogCategory.ARCHIVE, Icons.AutoMirrored.Rounded.FactCheck, primaryAccent) { showDocPickerFor = "QUALITY_AUDIT" },
        CatalogToolEntry("multi_doc_briefing", "Çoklu Belge Yönetici Brifingi", "2–6 belgeyi karşılaştır ve yönetici özeti üret", "coklu belge yonetici brifing ozet karsilastir risk aksiyon ai", ToolCatalogCategory.AI, Icons.Rounded.Summarize, secondaryAccent, onOpenMultiDocBriefing),
        CatalogToolEntry("portfolio_pdf", "Kapaklı & İçindekilerli Dosya PDF", "Seçili belgeleri kapak + içindekilerle tek PDF yap", "kapak icindekiler portfoy dosya paketi pdf birlestir sayfa numarasi", ToolCatalogCategory.PDF, Icons.AutoMirrored.Rounded.MenuBook, primaryAccent, onOpenPortfolioPdf),
        CatalogToolEntry("presentation_deck", "Sunum Slayt Özeti & Notlar", "Belgeden 16:9 slayt ve konuşma metni", "sunum slayt powerpoint konusma notu ozet pdf", ToolCatalogCategory.AI, Icons.Rounded.CoPresent, primaryAccent) { showDocPickerFor = "PRESENTATION_DECK" },
        CatalogToolEntry("batch_qr_sheet", "Toplu QR Etiketi (A4)", "Seçili belgeleri tek A4'te bas", "toplu qr etiket a4 yazdir arsiv klasor", ToolCatalogCategory.EXPORT, Icons.Rounded.Print, neutralAccent, onOpenBatchQrSheet),
        CatalogToolEntry("smart_redact", "YZ Otomatik Sansürleme", "T.C., IBAN, adres, imza gizle", "sansur gizle pii tc iban adres imza karart blur mozaik", ToolCatalogCategory.AI, Icons.Rounded.PrivacyTip, errorAccent) { showDocPickerFor = "SMART_REDACT" },
        CatalogToolEntry("pdf_hires_img", "PDF → HD Görsel (DPI)", "150/300/450 DPI PNG veya JPEG", "pdf gorsel png jpg dpi yuksek cozunurluk baski hd", ToolCatalogCategory.EXPORT, Icons.Rounded.Hd, tertiaryAccent) { showDocPickerFor = "PDF_HIRES_IMG" },
        CatalogToolEntry("warranty", "Garanti & İade Rehberi", "Haklar ve yetkili servis adımları", "garanti fatura iade servis tuketici", ToolCatalogCategory.AI, Icons.Rounded.VerifiedUser, primaryAccent) { showDocPickerFor = "WARRANTY_GUIDE" },
        CatalogToolEntry("qr_label", "QR Arşiv Etiketi", "Yazdırılabilir klasör etiketi", "qr kod etiket arsiv yazdir kapak", ToolCatalogCategory.EXPORT, Icons.Rounded.QrCode2, neutralAccent) { showDocPickerFor = "QR_LABEL" },
        CatalogToolEntry("meeting", "Toplantı Özeti & Görevler", "Kararlar, katılımcılar ve aksiyonlar", "toplanti tutanak karar gorev ozet", ToolCatalogCategory.AI, Icons.Rounded.Groups, secondaryAccent) { showDocPickerFor = "MEETING_MINUTES" },
        CatalogToolEntry("quick_msg", "Hızlı Mesaj Özeti", "WhatsApp, e-posta ve kısa not", "whatsapp eposta email mesaj ozet sms", ToolCatalogCategory.AI, Icons.AutoMirrored.Rounded.Chat, primaryAccent) { showDocPickerFor = "QUICK_MESSAGE" },
        CatalogToolEntry("plain", "Sade Türkçeye Çevir", "Hukuki/tıbbi metni anlaşılır yap", "sade turkce hukuki tibbi rapor ozet", ToolCatalogCategory.AI, Icons.AutoMirrored.Rounded.MenuBook, tertiaryAccent) { showDocPickerFor = "PLAIN_LANGUAGE" },
        CatalogToolEntry("audio", "Sesli Oku & Dinleme Özeti", "Türkçe seslendirme ve özet", "sesli okuma dinle tts podcast", ToolCatalogCategory.AI, Icons.Rounded.GraphicEq, secondaryAccent) { showDocPickerFor = "AUDIO_READER" },
        CatalogToolEntry("entities", "Kişi, Tarih & Tutar Çıkar", "Yapılandırılmış bilgi ayıklama", "kisi kurum tarih tutar iban numara", ToolCatalogCategory.AI, Icons.AutoMirrored.Rounded.ManageSearch, primaryAccent) { showDocPickerFor = "KEY_ENTITIES" },
        CatalogToolEntry("contract", "Sözleşme Risk Analizi", "Kritik maddeler ve uyarılar", "sozlesme risk hukuk madde analiz", ToolCatalogCategory.AI, Icons.Rounded.Gavel, errorAccent) { showDocPickerFor = "CONTRACT_RISK" },
        CatalogToolEntry("compare", "Belge Karşılaştırma", "İki sürüm arası fark analizi", "karsilastir fark diff surum", ToolCatalogCategory.AI, Icons.AutoMirrored.Rounded.CompareArrows, secondaryAccent) { showDocPickerFor = "COMPARE" },
        CatalogToolEntry("reply", "Dilekçe & Resmi Yanıt", "İtiraz, iptal veya resmi yazı", "dilekce itiraz resmi yanit fesih", ToolCatalogCategory.AI, Icons.Rounded.EditNote, errorAccent) { showDocPickerFor = "REPLY_DRAFT" },
        CatalogToolEntry("study", "Çalışma Kartları & Test", "Notlardan soru ve flashcard", "ders kitap soru test calisma karti", ToolCatalogCategory.AI, Icons.Rounded.School, secondaryAccent) { showDocPickerFor = "STUDY_PACK" },
        CatalogToolEntry("handwriting", "El Yazısı → Metin", "El yazısını dijitale çevir", "el yazisi not ocr dijital", ToolCatalogCategory.AI, Icons.Rounded.Draw, secondaryAccent) { showDocPickerFor = "HANDWRITING" },
        CatalogToolEntry("table", "Tablodan Excel'e", "Tabloyu XLSX/CSV yap", "tablo excel xlsx csv", ToolCatalogCategory.EXPORT, Icons.Rounded.TableChart, primaryAccent, onOpenTableExtract),
        CatalogToolEntry("chat", "Belgeye Soru Sor", "Belge içeriğiyle sohbet et", "soru sor sohbet chat ai", ToolCatalogCategory.AI, Icons.Rounded.QuestionAnswer, tertiaryAccent) { showDocPickerFor = "CHAT" },
        CatalogToolEntry("deadline", "Son Tarih & Takvim", "Tarihleri bul ve takvime ekle", "son tarih takvim vade odeme hatirlatma", ToolCatalogCategory.ARCHIVE, Icons.Rounded.EventAvailable, tertiaryAccent) { showDocPickerFor = "DEADLINE_CALENDAR" },
        CatalogToolEntry("pdf_split", "PDF Böl & Sayfa Çıkar", "Aralık seç veya eşit böl", "pdf bol sayfa cikar aralik zip", ToolCatalogCategory.PDF, Icons.AutoMirrored.Rounded.CallSplit, secondaryAccent, onOpenExternalPdfSplit),
        CatalogToolEntry("pdf_merge", "PDF Birleştirici", "Harici PDF dosyalarını sırala", "pdf birlestir merge sirala", ToolCatalogCategory.PDF, Icons.AutoMirrored.Rounded.MergeType, tertiaryAccent, onOpenExternalPdfMerge),
        CatalogToolEntry("pdf_org", "PDF Sayfa Düzenleyici", "Sırala, döndür veya sayfa sil", "pdf duzenle sirala dondur sil", ToolCatalogCategory.PDF, Icons.Rounded.ViewStream, secondaryAccent, onOpenPdfOrganizer),
        CatalogToolEntry("pdf_comp", "PDF Boyut Küçültme", "Önce/sonra karşılaştırmalı sıkıştır", "pdf boyut kucult sikistir mb", ToolCatalogCategory.PDF, Icons.Rounded.Compress, primaryAccent) { showDocPickerFor = "PDF_COMPRESS" },
        CatalogToolEntry("pdf_sec", "PDF Şifrele & Kilit Aç", "AES-128 koruma veya kilit aç", "pdf sifre koru kilit ac guvenlik", ToolCatalogCategory.PDF, Icons.Rounded.Lock, errorAccent) { showDocPickerFor = "PDF_SECURITY" },
        CatalogToolEntry("pdf_img", "PDF Metin & Görsel Çıkar", "Görselleri veya metni ayrı çıkar", "pdf gorsel resim metin txt cikar png jpg", ToolCatalogCategory.PDF, Icons.Rounded.Collections, tertiaryAccent) { showDocPickerFor = "PDF_IMAGES" },
        CatalogToolEntry("searchable_pdf", "Aranabilir PDF", "Görünmez OCR metin katmanı ekle", "aranabilir pdf ocr metin", ToolCatalogCategory.PDF, Icons.Rounded.PictureAsPdf, primaryAccent) { showDocPickerFor = "SEARCHABLE_PDF" },
        CatalogToolEntry("zip_export", "ZIP Arşiv Paketi", "Toplu PDF, TXT ve CSV paketle", "zip arsiv toplu disa aktar csv", ToolCatalogCategory.EXPORT, Icons.Rounded.FolderZip, secondaryAccent, onOpenZipExport),
        CatalogToolEntry("docx", "Word (DOCX) Aktar", "Düzenlenebilir metin dosyası", "word docx disa aktar metin", ToolCatalogCategory.EXPORT, Icons.Rounded.Description, secondaryAccent) { showDocPickerFor = "DOCX" },
        CatalogToolEntry("timeline", "Zaman Çizelgesi", "Aya göre belgeleri gez", "zaman cizelgesi ay tarih arsiv", ToolCatalogCategory.ARCHIVE, Icons.Rounded.Timeline, secondaryAccent, onOpenTimeline),
        CatalogToolEntry("hygiene", "Depolama Temizleyici", "Yinelenen ve büyük dosyalar", "temizlik yinelenen buyuk dosya hafiza", ToolCatalogCategory.ARCHIVE, Icons.Rounded.Storage, primaryAccent, onOpenStorageHygiene),
        CatalogToolEntry("control_center", "Akıllı Kontrol Merkezi", "Günlük görev, tarih ve öncelik panosu", "kontrol merkezi gorev tarih bugun oncelik hatirlatma", ToolCatalogCategory.ARCHIVE, Icons.AutoMirrored.Rounded.FactCheck, primaryAccent, onOpenDailyControlCenter),
        CatalogToolEntry("archive_stats", "Arşiv İstatistik Panosu", "Grafikler, aylık rapor ve temizlik", "istatistik grafik pano analiz aylik rapor klasor", ToolCatalogCategory.ARCHIVE, Icons.Rounded.BarChart, tertiaryAccent, onOpenArchiveStats),
        CatalogToolEntry("inventory", "Ev & Ofis Envanteri", "Garanti takip defteri, PDF/CSV ve YZ ayıklama", "envanter garanti seri no esya demirbas pdf csv", ToolCatalogCategory.ARCHIVE, Icons.Rounded.Inventory2, primaryAccent, onOpenInventory),
        CatalogToolEntry("contacts_directory", "Kartvizit Rehberi", "Kişi dizini, arama ve YZ takip mesajı", "kartvizit rehber kisi telefon eposta takip mesaj pdf csv", ToolCatalogCategory.ARCHIVE, Icons.Rounded.ContactPhone, tertiaryAccent, onOpenContactsDirectory),
        CatalogToolEntry("template_library", "Dilekçe & Şablonlar", "Hazır Türkçe dilekçeler ve resmi A4 PDF", "dilekce sablon kira garanti iptal itiraz resmi yazi pdf", ToolCatalogCategory.AI, Icons.Rounded.Description, secondaryAccent, onOpenTemplateLibrary),
        CatalogToolEntry("catalog_pdf", "Belge Kataloğu PDF", "Özet kartlı, kapak görselli A4 katalog", "katalog pdf ozet kart belge listesi arsiv", ToolCatalogCategory.PDF, Icons.AutoMirrored.Rounded.MenuBook, neutralAccent, onOpenCatalogPdf),
        CatalogToolEntry("expiry", "Son Kullanma Paneli", "Yaklaşan vade ve garantiler", "son kullanma garanti vade geri sayim", ToolCatalogCategory.ARCHIVE, Icons.Rounded.CalendarMonth, tertiaryAccent, onOpenExpiryDashboard),
        CatalogToolEntry("reminders", "Hatırlatıcılar", "Aktif bildirim ve takipler", "hatirlatici bildirim alarm", ToolCatalogCategory.ARCHIVE, Icons.Rounded.NotificationsActive, tertiaryAccent, onOpenReminders),
        CatalogToolEntry("receipts", "Harcama Raporu", "Aylık fiş ve fatura grafikleri", "harcama rapor fatura fis grafik", ToolCatalogCategory.ARCHIVE, Icons.AutoMirrored.Rounded.ReceiptLong, primaryAccent, onOpenReceiptReport),
        CatalogToolEntry("business_card", "Kartvizit Okuyucu", "Kişi bilgilerini rehbere çıkar", "kartvizit rehber iletisim kisi", ToolCatalogCategory.AI, Icons.Rounded.ContactPhone, tertiaryAccent, onOpenBusinessCard),
        CatalogToolEntry("signatures", "İmza Stüdyosu", "Kayıtlı imzaları yönet", "imza kaydet ciz belge imzala", ToolCatalogCategory.ARCHIVE, Icons.Rounded.Draw, neutralAccent, onOpenSignatures),
        CatalogToolEntry("backup", "Yedekle & Senkron", "Arşiv ve Drive yedekleme", "yedek drive senkron disa aktar", ToolCatalogCategory.EXPORT, Icons.Rounded.CloudUpload, secondaryAccent, onOpenBackup),
        CatalogToolEntry("cloud_archive", "Bulut Arşivi & Etiketler", "Firestore belgelerini listele ve etiketle filtrele", "bulut arsiv firestore etiket filtre senkron cloud archive", ToolCatalogCategory.ARCHIVE, Icons.Rounded.CloudDone, tertiaryAccent, onOpenCloudArchive),
        CatalogToolEntry("vault", "Gizli Kasa", "PIN korumalı özel belgeler", "gizli kasa pin kilit ozel", ToolCatalogCategory.ARCHIVE, Icons.Rounded.PrivacyTip, neutralAccent, onOpenVault)
    )
    val catalogById = remember(catalog) { catalog.associateBy { it.id } }
    val pinnedEntries = remember(pinnedToolIds, catalogById) {
        pinnedToolIds.mapNotNull { catalogById[it] }
    }
    val recentEntries = remember(recentToolIds, catalogById) {
        recentToolIds.mapNotNull { catalogById[it] }
    }
    val launchEntry: (CatalogToolEntry) -> Unit = { entry ->
        onRecordToolUsed(entry.id)
        entry.onClick()
    }
    var densityMode by remember { mutableStateOf(ToolsDensityMode.DETAILED) }
    val matchingDocs = remember(allDocuments, toolSearchQuery) {
        if (toolSearchQuery.isBlank()) emptyList()
        else filterMatchingDocumentsForGlobalSearch(allDocuments, toolSearchQuery, limit = 5)
    }

    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Araçlar", style = MaterialTheme.typography.headlineMedium)
                        Text(
                            text = "Tüm tarama, yapay zeka OCR ve PDF araçları",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = onOpenQuickCommand,
                            modifier = Modifier.testTag("tools_quick_command_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Bolt,
                                contentDescription = "Hızlı komut ve arama"
                            )
                        }
                        TextButton(
                            onClick = { showPinManagerDialog = true },
                            modifier = Modifier.testTag("tools_manage_pins_button")
                        ) {
                            Icon(Icons.Rounded.PushPin, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Sabitle")
                        }
                    }
                }
                OfflineAiStatusBanner(
                    isOnline = isOnline,
                    pendingJobCount = offlineAiPendingCount,
                    onSyncNow = onSyncOfflineAiNow
                )
                OutlinedTextField(
                    value = toolSearchQuery,
                    onValueChange = { toolSearchQuery = it },
                    placeholder = { Text("Araç veya belge ara (örn. sansür, fatura, garanti)…") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    trailingIcon = {
                        if (toolSearchQuery.isNotEmpty()) {
                            IconButton(
                                onClick = { toolSearchQuery = "" },
                                modifier = Modifier.testTag("tools_search_clear_button")
                            ) {
                                Icon(Icons.Rounded.Close, contentDescription = "Temizle")
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("tools_search_input")
                )
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    item(key = "tools_density_toggle_item") {
                        ToolsDensityToggleChip(
                            mode = densityMode,
                            onToggle = { densityMode = densityMode.toggle() }
                        )
                    }
                    items(ToolCatalogCategory.entries, key = { it.key }) { cat ->
                        FilterChip(
                            selected = selectedToolCategory == cat,
                            onClick = { selectedToolCategory = cat },
                            label = { Text(cat.label) },
                            modifier = Modifier.testTag("tools_cat_${cat.key.lowercase()}")
                        )
                    }
                }
            }
        }

        val isFiltering = toolSearchQuery.isNotBlank() || selectedToolCategory != ToolCatalogCategory.ALL
        if (isFiltering) {
            val q = com.example.ui.components.normalizeTurkishSearch(toolSearchQuery.trim())
            val filtered = catalog
                .filter { entry ->
                    (selectedToolCategory == ToolCatalogCategory.ALL || entry.category == selectedToolCategory) &&
                        (q.isEmpty() ||
                            com.example.ui.components.normalizeTurkishSearch(entry.title).contains(q) ||
                            com.example.ui.components.normalizeTurkishSearch(entry.subtitle).contains(q) ||
                            com.example.ui.components.normalizeTurkishSearch(entry.keywords).contains(q))
                }
                .sortedByDescending { it.id in pinnedToolIds }
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("tools_search_results_header"),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = computeToolsFilterSummary(filtered.size, matchingDocs.size),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = FontWeight.SemiBold
                    )
                    TextButton(
                        onClick = {
                            toolSearchQuery = ""
                            selectedToolCategory = ToolCatalogCategory.ALL
                        },
                        modifier = Modifier.testTag("tools_clear_filters_button")
                    ) {
                        Text("Filtreyi Temizle")
                    }
                }
            }
            if (filtered.isEmpty() && matchingDocs.isEmpty()) {
                item {
                    ToolsSearchEmptyState()
                }
            } else {
                items(filtered, key = { it.id }) { entry ->
                    ToolSearchResultRow(
                        entry = entry,
                        isPinned = entry.id in pinnedToolIds,
                        onLaunch = { launchEntry(entry) },
                        onTogglePin = { onTogglePinTool(entry.id) }
                    )
                }
                if (matchingDocs.isNotEmpty()) {
                    item(key = "tools_global_doc_matches_header") {
                        Text(
                            text = "Eşleşen Belgeler",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier
                                .padding(top = 6.dp)
                                .testTag("tools_doc_matches_header")
                        )
                    }
                    items(matchingDocs, key = { "global_doc_${it.document.id}" }) { doc ->
                        ToolsGlobalDocumentMatchRow(
                            doc = doc,
                            onOpenDocument = { onOpenDocumentForOcr(doc) },
                            onQuickPdf = { onOpenQuickPdf(doc) }
                        )
                    }
                }
            }
        } else {
        val spotlightItems = com.example.ui.components.resolveRecommendedToolIdsForProfile(usageProfile)
            .mapNotNull { id -> catalogById[id] }
            .map { entry ->
                com.example.ui.components.ProfileSpotlightItem(
                    id = entry.id,
                    title = entry.title,
                    subtitle = entry.subtitle,
                    icon = entry.icon,
                    color = entry.color,
                    onClick = entry.onClick
                )
            }
        if (spotlightItems.isNotEmpty()) {
            item(key = "tools_profile_spotlight") {
                com.example.ui.components.ToolsProfileSpotlightSection(
                    usageProfile = usageProfile,
                    items = spotlightItems,
                    onChangeUsageProfile = onChangeUsageProfile,
                    onSelectItem = { item ->
                        onRecordToolUsed(item.id)
                        item.onClick()
                    }
                )
            }
        }
        item {
            ToolsPinnedStripSection(
                pinnedEntries = pinnedEntries,
                onLaunchEntry = launchEntry,
                onUnpinTool = onTogglePinTool,
                onOpenPinManager = { showPinManagerDialog = true }
            )
        }

        if (recentEntries.isNotEmpty()) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Son Kullanılanlar",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        TextButton(
                            onClick = onClearRecentTools,
                            modifier = Modifier.testTag("tools_clear_recent_button")
                        ) {
                            Text("Temizle")
                        }
                    }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(recentEntries, key = { "recent_${it.id}" }) { entry ->
                            FilterChip(
                                selected = false,
                                onClick = { launchEntry(entry) },
                                leadingIcon = {
                                    Icon(
                                        imageVector = entry.icon,
                                        contentDescription = null,
                                        tint = entry.color,
                                        modifier = Modifier.size(16.dp)
                                    )
                                },
                                label = { Text(entry.title, maxLines = 1) },
                                modifier = Modifier.testTag("tool_recent_chip_${entry.id}")
                            )
                        }
                    }
                }
            }
        }

        item {
            ToolsWideBannerCard(
                title = "Tüm Arşiv YZ Asistanı",
                subtitle = "Tüm belgelerinizi tarayıp kaynaklı Türkçe yanıt alın",
                icon = Icons.Rounded.QuestionAnswer,
                highlighted = true,
                densityMode = densityMode,
                testTag = "tool_archive_assistant_banner",
                onClick = {
                    onRecordToolUsed("archive_assistant")
                    onOpenArchiveAssistant()
                }
            )
        }
        item {
            ToolsWideBannerCard(
                title = "Hedef Boyutlu PDF Paketleyici",
                subtitle = "2 MB, 5 MB veya 10 MB altına otomatik boyut optimizasyonu",
                icon = Icons.Rounded.Compress,
                accentColor = MaterialTheme.colorScheme.secondary,
                densityMode = densityMode,
                testTag = "tool_pdf_target_packager_banner",
                onClick = {
                    onRecordToolUsed("pdf_target_packager")
                    showDocPickerFor = "PDF_TARGET_SIZE"
                }
            )
        }
        item {
            ToolsWideBannerCard(
                title = "PDF Form Doldurma & Damga",
                subtitle = "Metin, tik ✓, tarih ve damga ekleyip doğrudan dışa aktar",
                icon = Icons.Rounded.EditNote,
                accentColor = MaterialTheme.colorScheme.primary,
                densityMode = densityMode,
                testTag = "tool_pdf_form_fill_banner",
                onClick = {
                    onRecordToolUsed("pdf_form_fill")
                    showDocPickerFor = "PDF_FORM_FILL"
                }
            )
        }
        item {
            ToolsWideBannerCard(
                title = "PDF Meta Veri Temizleme & Güvenli Paketleme",
                subtitle = "Paylaşım öncesi yazar, XMP ve not izlerini silip tek adımda şifreli paketle",
                icon = Icons.Rounded.VerifiedUser,
                accentColor = MaterialTheme.colorScheme.primary,
                densityMode = densityMode,
                testTag = "tool_pdf_privacy_banner",
                onClick = {
                    onRecordToolUsed("pdf_privacy_packager")
                    showDocPickerFor = "PDF_PRIVACY"
                }
            )
        }
        item {
            ToolsWideBannerCard(
                title = "PDF Kenar Kırpma & Kitapçık Dizimi",
                subtitle = "Beyaz kenar boşluklarını kırpıp katlanabilir A4 kitapçık oluştur",
                icon = Icons.Rounded.AutoStories,
                accentColor = MaterialTheme.colorScheme.tertiary,
                densityMode = densityMode,
                testTag = "tool_pdf_booklet_banner",
                onClick = {
                    onRecordToolUsed("pdf_booklet_trim")
                    showDocPickerFor = "PDF_BOOKLET"
                }
            )
        }
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                ToolsCompactHalfCard(
                    title = "Anomali & Gizli Ücret",
                    subtitle = "Fatura & sözleşme denetle",
                    icon = Icons.Rounded.GppMaybe,
                    accentColor = MaterialTheme.colorScheme.error,
                    densityMode = densityMode,
                    testTag = "tool_anomaly_audit_banner",
                    onClick = {
                        onRecordToolUsed("anomaly_audit")
                        showDocPickerFor = "ANOMALY_AUDIT"
                    },
                    modifier = Modifier.weight(1f)
                )
                ToolsCompactHalfCard(
                    title = "Çoklu Sayfa A4 Dizim",
                    subtitle = "Tek A4'e 2'li / 4'lü / 6'lı",
                    icon = Icons.Rounded.GridView,
                    accentColor = MaterialTheme.colorScheme.secondary,
                    densityMode = densityMode,
                    testTag = "tool_pdf_nup_banner",
                    onClick = {
                        onRecordToolUsed("pdf_nup_layout")
                        showDocPickerFor = "PDF_NUP"
                    },
                    modifier = Modifier.weight(1f)
                )
            }
        }
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                ToolsCompactHalfCard(
                    title = "İki Dilli Çeviri",
                    subtitle = "Yan yana & özetli",
                    icon = Icons.Rounded.Translate,
                    accentColor = MaterialTheme.colorScheme.tertiary,
                    densityMode = densityMode,
                    testTag = "tool_bilingual_translate_banner",
                    onClick = {
                        onRecordToolUsed("bilingual_translate")
                        showDocPickerFor = "BILINGUAL_TRANSLATE"
                    },
                    modifier = Modifier.weight(1f)
                )
                ToolsCompactHalfCard(
                    title = "Tek Tip A4 PDF",
                    subtitle = "Boyutları A4'e eşitle",
                    icon = Icons.Rounded.AspectRatio,
                    accentColor = MaterialTheme.colorScheme.primary,
                    densityMode = densityMode,
                    testTag = "tool_pdf_normalizer_banner",
                    onClick = {
                        onRecordToolUsed("pdf_a4_normalizer")
                        showDocPickerFor = "PDF_NORMALIZER"
                    },
                    modifier = Modifier.weight(1f)
                )
            }
        }
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                ToolsCompactHalfCard(
                    title = "Kimlik & Form Oku",
                    subtitle = "Alanları otomatik çıkar",
                    icon = Icons.Rounded.Badge,
                    accentColor = MaterialTheme.colorScheme.tertiary,
                    densityMode = densityMode,
                    testTag = "tool_form_extractor_banner",
                    onClick = {
                        onRecordToolUsed("form_extractor")
                        showDocPickerFor = "FORM_EXTRACTOR"
                    },
                    modifier = Modifier.weight(1f)
                )
                ToolsCompactHalfCard(
                    title = "PDF Filigran & Bates",
                    subtitle = "Damga ve sayfa no bas",
                    icon = Icons.AutoMirrored.Rounded.BrandingWatermark,
                    accentColor = MaterialTheme.colorScheme.error,
                    densityMode = densityMode,
                    testTag = "tool_pdf_watermark_banner",
                    onClick = {
                        onRecordToolUsed("pdf_watermark_stamp")
                        showDocPickerFor = "PDF_WATERMARK"
                    },
                    modifier = Modifier.weight(1f)
                )
            }
        }
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                ToolsCompactHalfCard(
                    title = "Yönetici Brifingi",
                    subtitle = "Çoklu belge özeti & risk",
                    icon = Icons.Rounded.Summarize,
                    accentColor = MaterialTheme.colorScheme.secondary,
                    densityMode = densityMode,
                    testTag = "tool_multi_doc_briefing_banner",
                    onClick = {
                        onRecordToolUsed("multi_doc_briefing")
                        onOpenMultiDocBriefing()
                    },
                    modifier = Modifier.weight(1f)
                )
                ToolsCompactHalfCard(
                    title = "Kapaklı Dosya PDF",
                    subtitle = "Kapak + İçindekiler + PDF",
                    icon = Icons.AutoMirrored.Rounded.MenuBook,
                    accentColor = MaterialTheme.colorScheme.primary,
                    densityMode = densityMode,
                    testTag = "tool_portfolio_pdf_banner",
                    onClick = {
                        onRecordToolUsed("portfolio_pdf")
                        onOpenPortfolioPdf()
                    },
                    modifier = Modifier.weight(1f)
                )
            }
        }
        item {
            ToolsWideBannerCard(
                title = "Tarama Kalitesi & Belge Kontrolü",
                subtitle = "Netlik, ışık, kontrast, çözünürlük ve eksik OCR/durum denetimi",
                icon = Icons.AutoMirrored.Rounded.FactCheck,
                accentColor = MaterialTheme.colorScheme.primary,
                densityMode = densityMode,
                testTag = "tool_quality_audit_banner",
                onClick = {
                    onRecordToolUsed("quality_audit")
                    showDocPickerFor = "QUALITY_AUDIT"
                }
            )
        }
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                ToolsCompactHalfCard(
                    title = "Sunum Slayt Özeti",
                    subtitle = "Slayt + konuşma notu",
                    icon = Icons.Rounded.CoPresent,
                    accentColor = MaterialTheme.colorScheme.primary,
                    densityMode = densityMode,
                    testTag = "tool_presentation_banner",
                    onClick = {
                        onRecordToolUsed("presentation_deck")
                        showDocPickerFor = "PRESENTATION_DECK"
                    },
                    modifier = Modifier.weight(1f)
                )
                ToolsCompactHalfCard(
                    title = "Toplu QR (A4)",
                    subtitle = "Tek sayfada 6 veya 8 etiket",
                    icon = Icons.Rounded.Print,
                    accentColor = MaterialTheme.colorScheme.secondary,
                    densityMode = densityMode,
                    testTag = "tool_batch_qr_banner",
                    onClick = {
                        onRecordToolUsed("batch_qr_sheet")
                        onOpenBatchQrSheet()
                    },
                    modifier = Modifier.weight(1f)
                )
            }
        }
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                ToolsCompactHalfCard(
                    title = "YZ Sansürleme",
                    subtitle = "T.C., IBAN, imza gizle",
                    icon = Icons.Rounded.PrivacyTip,
                    accentColor = MaterialTheme.colorScheme.error,
                    densityMode = densityMode,
                    testTag = "tool_smart_redact_banner",
                    onClick = {
                        onRecordToolUsed("smart_redact")
                        showDocPickerFor = "SMART_REDACT"
                    },
                    modifier = Modifier.weight(1f)
                )
                ToolsCompactHalfCard(
                    title = "PDF → HD Görsel",
                    subtitle = "150-450 DPI PNG/JPG",
                    icon = Icons.Rounded.Hd,
                    accentColor = MaterialTheme.colorScheme.primary,
                    densityMode = densityMode,
                    testTag = "tool_pdf_hires_banner",
                    onClick = {
                        onRecordToolUsed("pdf_hires_img")
                        showDocPickerFor = "PDF_HIRES_IMG"
                    },
                    modifier = Modifier.weight(1f)
                )
            }
        }
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                ToolsCompactHalfCard(
                    title = "Garanti & İade",
                    subtitle = "Hak ve servis rehberi",
                    icon = Icons.Rounded.VerifiedUser,
                    accentColor = MaterialTheme.colorScheme.primary,
                    densityMode = densityMode,
                    testTag = "tool_warranty_guide_banner",
                    onClick = {
                        onRecordToolUsed("warranty")
                        showDocPickerFor = "WARRANTY_GUIDE"
                    },
                    modifier = Modifier.weight(1f)
                )
                ToolsCompactHalfCard(
                    title = "QR Arşiv Etiketi",
                    subtitle = "Klasör etiketi üret",
                    icon = Icons.Rounded.QrCode2,
                    accentColor = MaterialTheme.colorScheme.secondary,
                    densityMode = densityMode,
                    testTag = "tool_qr_label_banner",
                    onClick = {
                        onRecordToolUsed("qr_label")
                        showDocPickerFor = "QR_LABEL"
                    },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        item {
            ToolSection(title = "Tara ve Yakala") {
                ToolGridRow(
                    listOf(
                        ToolItem("Belge Tara", Icons.Rounded.DocumentScanner, MaterialTheme.colorScheme.primary) {
                            onStartScan(CaptureMode.SINGLE)
                        },
                        ToolItem("Kimlik Kartı", Icons.Rounded.Badge, MaterialTheme.colorScheme.secondary) {
                            onStartScan(CaptureMode.ID)
                        },
                        ToolItem("Kitap Modu", Icons.AutoMirrored.Rounded.MenuBook, MaterialTheme.colorScheme.tertiary) {
                            onStartScan(CaptureMode.BOOK)
                        }
                    )
                )
                Spacer(modifier = Modifier.height(10.dp))
                ToolGridRow(
                    listOf(
                        ToolItem("Toplu Tarama", Icons.Rounded.Collections, MaterialTheme.colorScheme.primary) {
                            onStartScan(CaptureMode.BATCH)
                        },
                        ToolItem("Görsel Aktar", Icons.Rounded.PhotoLibrary, MaterialTheme.colorScheme.tertiary) {
                            safeLaunchActivityResult(
                                context = context,
                                launcher = multiGalleryLauncher,
                                input = PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                                source = "Araçlar Çoklu Görsel Aktar"
                            )
                        },
                        ToolItem("QR / Barkod", Icons.Rounded.QrCodeScanner, MaterialTheme.colorScheme.secondary) {
                            safeLaunchActivityResult(
                                context = context,
                                launcher = qrPicker,
                                input = PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                                source = "Araçlar QR Görsel Seçimi"
                            )
                        }
                    )
                )
            }
        }

        item {
            ToolSection(title = "Dönüştür ve Yapay Zeka") {
                ToolGridRow(
                    listOf(
                        ToolItem("Kamera OCR", Icons.Rounded.TextFields, MaterialTheme.colorScheme.primary) {
                            onStartScan(CaptureMode.OCR)
                        },
                        ToolItem("Galeriden OCR", Icons.Rounded.AutoAwesome, MaterialTheme.colorScheme.secondary) {
                            safeLaunchActivityResult(
                                context = context,
                                launcher = ocrPicker,
                                input = PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                                source = "Araçlar OCR Görsel Seçimi"
                            )
                        },
                        ToolItem("Belge Çevir", Icons.Rounded.Translate, MaterialTheme.colorScheme.tertiary) {
                            showDocPickerFor = "TRANSLATE"
                        }
                    )
                )
                Spacer(modifier = Modifier.height(10.dp))
                ToolGridRow(
                    listOf(
                        ToolItem("Toplu OCR", Icons.Rounded.TextFields, MaterialTheme.colorScheme.primary) {
                            showDocPickerFor = "BATCH_OCR"
                        },
                        ToolItem("Fiş Raporu", Icons.AutoMirrored.Rounded.ReceiptLong, MaterialTheme.colorScheme.tertiary) {
                            onOpenReceiptReport()
                        },
                        ToolItem("Kartvizit Tara", Icons.Rounded.ContactPhone, MaterialTheme.colorScheme.secondary) {
                            onOpenBusinessCard()
                        }
                    )
                )
                Spacer(modifier = Modifier.height(10.dp))
                Surface(
                    onClick = onOpenTableExtract,
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("tool_table_to_excel_banner")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.16f), RoundedCornerShape(12.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.TableChart,
                                contentDescription = "Tablo Excel Dönüştürücü",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Tablo -> Excel (.xlsx) Dönüştür",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Basılı tabloları düzenlenebilir Excel elektronik tablosuna çevir",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                Surface(
                    onClick = { showDocPickerFor = "CONTRACT_RISK" },
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.4f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.3f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("tool_contract_risk_banner")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .background(MaterialTheme.colorScheme.tertiary.copy(alpha = 0.16f), RoundedCornerShape(12.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Gavel,
                                contentDescription = "Sözleşme Risk Analizi",
                                tint = MaterialTheme.colorScheme.tertiary,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Sözleşme & Taahhüt Risk Analizi",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Cayma bedeli, otomatik yenileme ve tek taraflı riskli maddeleri tespit et",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        item {
            Surface(
                onClick = { showDocPickerFor = "STUDY_PACK" },
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.3f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("tool_study_pack_banner")
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.secondary.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.School,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Çalışma Kartları & Test Üret",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Ders ve kitap notlarından otomatik kart ve çoktan seçmeli sınav oluştur",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    onClick = onOpenPdfOrganizer,
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.28f)),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("tool_pdf_organizer_banner")
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(MaterialTheme.colorScheme.error.copy(alpha = 0.14f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.SwapHoriz,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Text(
                            text = "PDF Sayfa Düzenle",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                        Text(
                            text = "Sırala, döndür, sil",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                    }
                }
                Surface(
                    onClick = onOpenStorageHygiene,
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.28f)),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("tool_storage_hygiene_banner")
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(MaterialTheme.colorScheme.tertiary.copy(alpha = 0.14f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Storage,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.tertiary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Text(
                            text = "Kopya & Temizlik",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                        Text(
                            text = "Yinelenen ve büyük",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    onClick = { showDocPickerFor = "MEETING_MINUTES" },
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.28f)),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("tool_meeting_minutes_banner")
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(MaterialTheme.colorScheme.secondary.copy(alpha = 0.14f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Groups,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary
                            )
                        }
                        Text(
                            text = "Toplantı Özeti",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                        Text(
                            text = "Karar ve görev çıkar",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                    }
                }

                Surface(
                    onClick = onOpenExternalPdfSplit,
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.28f)),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("tool_external_pdf_split_banner")
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(MaterialTheme.colorScheme.tertiary.copy(alpha = 0.14f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.CallSplit,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.tertiary
                            )
                        }
                        Text(
                            text = "PDF Böl",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                        Text(
                            text = "Aralık seç & ayır",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    onClick = { showDocPickerFor = "QUICK_MESSAGE" },
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("tool_quick_message_banner")
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Chat,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                        Text(
                            text = "Mesaj Özeti",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                        Text(
                            text = "WhatsApp ve e-posta",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                    }
                }

                Surface(
                    onClick = onOpenExternalPdfMerge,
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.28f)),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("tool_external_pdf_merge_banner")
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(MaterialTheme.colorScheme.secondary.copy(alpha = 0.14f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.MergeType,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary
                            )
                        }
                        Text(
                            text = "PDF Birleştir",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                        Text(
                            text = "Harici PDF sırala",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    onClick = onOpenZipExport,
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("tool_zip_export_banner")
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.FolderZip,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Text(
                            text = "ZIP Arşivi Yap",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                        Text(
                            text = "PDF + TXT + CSV",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                    }
                }
                Surface(
                    onClick = onOpenTimeline,
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.28f)),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("tool_timeline_banner")
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(MaterialTheme.colorScheme.secondary.copy(alpha = 0.14f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Timeline,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Text(
                            text = "Zaman Çizelgesi",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                        Text(
                            text = "Aya göre arşiv",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        item {
            Surface(
                onClick = { showDocPickerFor = "KEY_ENTITIES" },
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("tool_key_entities_banner")
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ManageSearch,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Kişi, Kurum, Tarih & Tutar Çıkar",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Belgedeki isimleri, kurumları, IBAN ve tutarları tek dokunuşla kopyala",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    onClick = { showDocPickerFor = "AUDIO_READER" },
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.28f)),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("tool_audio_reader_banner")
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(MaterialTheme.colorScheme.secondary.copy(alpha = 0.14f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.GraphicEq,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Text(
                            text = "Sesli Oku & Özet",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                        Text(
                            text = "YZ dinleme özeti",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                    }
                }
                Surface(
                    onClick = { showDocPickerFor = "PDF_COMPRESS" },
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("tool_pdf_compressor_banner")
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Compress,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Text(
                            text = "PDF Küçült",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                        Text(
                            text = "Önce / Sonra oran",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        toolsSecondaryBannersSection(
            onPickDoc = { showDocPickerFor = it },
            onOpenMergeDialog = { showMergeDialog = true },
            onImportPdf = {
                safeLaunchActivityResult(
                    context = context,
                    launcher = pdfPicker,
                    input = arrayOf("application/pdf"),
                    source = "Araçlar PDF İçe Aktar"
                )
            },
            onOpenIdCardA4 = onOpenIdCardA4,
            onOpenSignatures = onOpenSignatures,
            onOpenVault = onOpenVault,
            onOpenBackup = onOpenBackup,
            onOpenCloudArchive = onOpenCloudArchive,
            onOpenExpiryDashboard = onOpenExpiryDashboard
        )

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    onClick = { showDocPickerFor = "CHAT" },
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.25f)),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("tool_document_chat_banner")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .background(MaterialTheme.colorScheme.secondary.copy(alpha = 0.16f), RoundedCornerShape(12.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.QuestionAnswer,
                                contentDescription = "Belgeye Soru Sor",
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Text(
                            text = "Belgeye Soru Sor",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            maxLines = 1
                        )
                        Text(
                            text = "YZ ile belge içeriğini sorgula",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.85f),
                            maxLines = 2
                        )
                    }
                }

                Surface(
                    onClick = onOpenReminders,
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("tool_reminders_banner")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.16f), RoundedCornerShape(12.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.NotificationsActive,
                                    contentDescription = "Hatırlatıcılar",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                            if (reminderCount > 0) {
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = MaterialTheme.colorScheme.primary
                                ) {
                                    Text(
                                        text = reminderCount.toString(),
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onPrimary,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }
                        Text(
                            text = "Hatırlatıcılar",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            maxLines = 1
                        )
                        Text(
                            text = if (reminderCount > 0) {
                                "$reminderCount aktif bildirim kurulu"
                            } else {
                                "Fatura ve garanti takibi"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f),
                            maxLines = 2
                        )
                    }
                }
            }
        }
        }
    }

    // Merge PDF Dialog
    if (showMergeDialog) {
        ToolsMergePdfDialog(
            allDocuments = allDocuments,
            onConfirm = { chosen, title ->
                onMergeDocuments(chosen, title)
                showMergeDialog = false
            },
            onDismiss = { showMergeDialog = false }
        )
    }

    // Document Picker for Translate / Watermark
    showDocPickerFor?.let { mode ->
        ToolsDocumentPickerDialog(
            mode = mode,
            allDocuments = allDocuments,
            callbacks = ToolsDocPickerCallbacks(
                onOpenContractAnalysis = onOpenContractAnalysis,
                onOpenReplyDraft = onOpenReplyDraft,
                onOpenPdfSecurity = onOpenPdfSecurity,
                onOpenHandwriting = onOpenHandwriting,
                onOpenDeadlineExtractor = onOpenDeadlineExtractor,
                onOpenPdfImageExtract = onOpenPdfImageExtract,
                onOpenDocumentCompare = onOpenDocumentCompare,
                onOpenStudyPack = onOpenStudyPack,
                onOpenPlainLanguage = onOpenPlainLanguage,
                onOpenAudioReader = onOpenAudioReader,
                onOpenPdfCompressor = onOpenPdfCompressor,
                onOpenTargetSizePdf = onOpenTargetSizePdf,
                onOpenKeyEntities = onOpenKeyEntities,
                onOpenQuickMessage = onOpenQuickMessage,
                onOpenMeetingMinutes = onOpenMeetingMinutes,
                onOpenWarrantyGuide = onOpenWarrantyGuide,
                onOpenQrArchiveLabel = onOpenQrArchiveLabel,
                onOpenSmartRedaction = onOpenSmartRedaction,
                onOpenPdfHighResExport = onOpenPdfHighResExport,
                onOpenPresentationDeck = onOpenPresentationDeck,
                onOpenFormExtractor = onOpenFormExtractor,
                onOpenPdfWatermark = onOpenPdfWatermark,
                onOpenBilingualTranslate = onOpenBilingualTranslate,
                onOpenPdfA4Normalizer = onOpenPdfA4Normalizer,
                onOpenAnomalyAudit = onOpenAnomalyAudit,
                onOpenPdfNupLayout = onOpenPdfNupLayout,
                onOpenPdfPrivacyPackager = onOpenPdfPrivacyPackager,
                onOpenPdfBookletTrim = onOpenPdfBookletTrim,
                onOpenPdfFormFill = onOpenPdfFormFill,
                onOpenDocumentForWatermark = onOpenDocumentForWatermark,
                onExportLongImageDocument = onExportLongImageDocument,
                onOpenBatchOcrDocument = onOpenBatchOcrDocument,
                onOpenSplitDocument = onOpenSplitDocument,
                onOpenDocumentChat = onOpenDocumentChat,
                onExportDocxDocument = onExportDocxDocument,
                onOpenAutoPiiRedact = onOpenAutoPiiRedact,
                onOpenMultiUpPdf = onOpenMultiUpPdf,
                onOpenQuickPdf = onOpenQuickPdf,
                onAnalyzeContractDocument = onAnalyzeContractDocument,
                onSplitBookSpreadPageDoc = onSplitBookSpreadPageDoc,
                onOpenReplyDraftForDocument = onOpenReplyDraftForDocument,
                onExportSearchablePdfDocument = onExportSearchablePdfDocument,
                onOpenPdfSecurityForDocument = onOpenPdfSecurityForDocument,
                onOpenHandwritingForDocument = onOpenHandwritingForDocument,
                onExtractDeadlinesForDocument = onExtractDeadlinesForDocument,
                onExtractImagesForDocument = onExtractImagesForDocument,
                onCompareWithDocument = onCompareWithDocument,
                onGenerateStudyPackForDocument = onGenerateStudyPackForDocument,
                onSimplifyDocument = onSimplifyDocument,
                onReadAudioForDocument = onReadAudioForDocument,
                onCompressPdfForDocument = onCompressPdfForDocument,
                onExtractEntitiesForDocument = onExtractEntitiesForDocument,
                onQuickMessageForDocument = onQuickMessageForDocument,
                onMeetingMinutesForDocument = onMeetingMinutesForDocument,
                onWarrantyGuideForDocument = onWarrantyGuideForDocument,
                onQrArchiveLabelForDocument = onQrArchiveLabelForDocument,
                onSmartRedactionForDocument = onSmartRedactionForDocument,
                onPdfHighResExportForDocument = onPdfHighResExportForDocument,
                onPresentationForDocument = onPresentationForDocument,
                onRunQualityAuditForDocument = onRunQualityAuditForDocument,
                onFormExtractorForDocument = onFormExtractorForDocument,
                onPdfWatermarkForDocument = onPdfWatermarkForDocument,
                onBilingualTranslateForDocument = onBilingualTranslateForDocument,
                onPdfA4NormalizerForDocument = onPdfA4NormalizerForDocument,
                onAnomalyAuditForDocument = onAnomalyAuditForDocument,
                onPdfNupLayoutForDocument = onPdfNupLayoutForDocument,
                onPdfPrivacyPackagerForDocument = onPdfPrivacyPackagerForDocument,
                onPdfBookletTrimForDocument = onPdfBookletTrimForDocument,
                onPdfFormFillForDocument = onPdfFormFillForDocument,
                onOpenTargetSizePdfForDocument = onOpenTargetSizePdfForDocument,
                onOpenDocumentForOcr = onOpenDocumentForOcr
            ),
            onDismiss = { showDocPickerFor = null }
        )
    }

    // QR Result Dialog
    if (qrState.isLoading || qrState.resultText != null || qrState.error != null) {
        ToolsQrResultDialog(
            isLoading = qrState.isLoading,
            resultText = qrState.resultText,
            error = qrState.error,
            onCopy = { text ->
                scope.launch {
                    safeCopyPlainText(context, clipboard, "QR Sonucu", text, "QR Sonuç Kopyalama")
                }
                onClearQrState()
            },
            onDismiss = onClearQrState
        )
    }

    if (showPinManagerDialog) {
        ToolPinManagerDialog(
            catalog = catalog,
            pinnedToolIds = pinnedToolIds,
            onTogglePinTool = onTogglePinTool,
            onDismiss = { showPinManagerDialog = false }
        )
    }
}
