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
import com.example.ui.theme.FavoriteGold
import com.example.scanner.ToolCatalogCategory
import com.example.viewmodel.QrResultState

private data class CatalogToolEntry(
    val id: String,
    val title: String,
    val subtitle: String,
    val keywords: String,
    val category: ToolCatalogCategory,
    val icon: ImageVector,
    val color: Color,
    val onClick: () -> Unit
)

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
                OutlinedTextField(
                    value = toolSearchQuery,
                    onValueChange = { toolSearchQuery = it },
                    placeholder = { Text("Araç ara (örn. sansür, 300 dpi, garanti)…") },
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
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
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
                        text = if (filtered.isEmpty()) "Sonuç yok" else "${filtered.size} araç bulundu",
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
            if (filtered.isEmpty()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Rounded.Search, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(36.dp))
                            Text("Eşleşen araç bulunamadı", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text("Farklı bir anahtar kelime veya kategori deneyin.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            } else {
                items(filtered, key = { it.id }) { entry ->
                    val isPinned = entry.id in pinnedToolIds
                    Surface(
                        onClick = { launchEntry(entry) },
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(
                            width = if (isPinned) 1.5.dp else 1.dp,
                            color = if (isPinned) FavoriteGold.copy(alpha = 0.55f) else MaterialTheme.colorScheme.outlineVariant
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("tool_search_item_${entry.id}")
                    ) {
                        Row(
                            modifier = Modifier.padding(start = 12.dp, top = 8.dp, bottom = 8.dp, end = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(42.dp)
                                    .clip(RoundedCornerShape(11.dp))
                                    .background(entry.color.copy(alpha = 0.14f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(entry.icon, contentDescription = null, tint = entry.color, modifier = Modifier.size(22.dp))
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(entry.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text(entry.subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerHigh
                            ) {
                                Text(
                                    text = entry.category.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                            IconButton(
                                onClick = { onTogglePinTool(entry.id) },
                                modifier = Modifier.testTag("tool_pin_toggle_${entry.id}")
                            ) {
                                Icon(
                                    imageVector = if (isPinned) Icons.Rounded.Star else Icons.Rounded.StarOutline,
                                    contentDescription = if (isPinned) "Favoriden çıkar" else "Favoriye sabitle",
                                    tint = if (isPinned) FavoriteGold else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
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
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Sabitlenen Araçlar",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    TextButton(onClick = { showPinManagerDialog = true }) {
                        Text(if (pinnedEntries.isEmpty()) "Favori Seç" else "Düzenle (${pinnedEntries.size})")
                    }
                }
                if (pinnedEntries.isEmpty()) {
                    Surface(
                        onClick = { showPinManagerDialog = true },
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("tools_pinned_empty_card")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Rounded.StarOutline, contentDescription = null, tint = FavoriteGold)
                            Text(
                                text = "Sık kullandığınız araçları üstte sabitlemek için dokunun.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                } else {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(pinnedEntries, key = { "pinned_${it.id}" }) { entry ->
                            Surface(
                                onClick = { launchEntry(entry) },
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, entry.color.copy(alpha = 0.35f)),
                                modifier = Modifier
                                    .width(148.dp)
                                    .testTag("tool_pinned_card_${entry.id}")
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
                                        Box(
                                            modifier = Modifier
                                                .size(34.dp)
                                                .clip(RoundedCornerShape(9.dp))
                                                .background(entry.color.copy(alpha = 0.14f)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(entry.icon, contentDescription = null, tint = entry.color, modifier = Modifier.size(18.dp))
                                        }
                                        Icon(
                                            imageVector = Icons.Rounded.Star,
                                            contentDescription = "Sabitli",
                                            tint = FavoriteGold,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                    Text(
                                        text = entry.title,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1
                                    )
                                    Text(
                                        text = entry.subtitle,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }
            }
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
            Surface(
                onClick = {
                    onRecordToolUsed("archive_assistant")
                    onOpenArchiveAssistant()
                },
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("tool_archive_assistant_banner")
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(11.dp))
                            .background(MaterialTheme.colorScheme.primary),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.QuestionAnswer, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimary)
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Tüm Arşiv YZ Asistanı", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onPrimaryContainer)
                        Text("Tüm belgelerinizi tarayıp kaynaklı Türkçe yanıt alın", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f))
                    }
                }
            }
        }

        item {
            Surface(
                onClick = {
                    onRecordToolUsed("pdf_target_packager")
                    showDocPickerFor = "PDF_TARGET_SIZE"
                },
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.28f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("tool_pdf_target_packager_banner")
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(11.dp))
                            .background(MaterialTheme.colorScheme.secondaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Rounded.Compress,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Hedef Boyutlu PDF Paketleyici", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text("2 MB, 5 MB veya 10 MB altına otomatik boyut optimizasyonu", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }

        item {
            Surface(
                onClick = {
                    onRecordToolUsed("pdf_form_fill")
                    showDocPickerFor = "PDF_FORM_FILL"
                },
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("tool_pdf_form_fill_banner")
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(11.dp))
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.EditNote, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimaryContainer)
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text("PDF Form Doldurma & Damga", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text("Metin, tik ✓, tarih ve damga ekleyip doğrudan dışa aktar", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }

        item {
            Surface(
                onClick = {
                    onRecordToolUsed("pdf_privacy_packager")
                    showDocPickerFor = "PDF_PRIVACY"
                },
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("tool_pdf_privacy_banner")
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(11.dp))
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.VerifiedUser, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimaryContainer)
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text("PDF Meta Veri Temizleme & Güvenli Paketleme", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text("Paylaşım öncesi yazar, XMP ve not izlerini silip tek adımda şifreli paketle", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }

        item {
            Surface(
                onClick = {
                    onRecordToolUsed("pdf_booklet_trim")
                    showDocPickerFor = "PDF_BOOKLET"
                },
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.28f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("tool_pdf_booklet_banner")
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(11.dp))
                            .background(MaterialTheme.colorScheme.tertiaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.AutoStories, contentDescription = null, tint = MaterialTheme.colorScheme.onTertiaryContainer)
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text("PDF Kenar Kırpma & Kitapçık Dizimi", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text("Beyaz kenar boşluklarını kırpıp katlanabilir A4 kitapçık oluştur", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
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
                    onClick = {
                        onRecordToolUsed("anomaly_audit")
                        showDocPickerFor = "ANOMALY_AUDIT"
                    },
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.28f)),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("tool_anomaly_audit_banner")
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(MaterialTheme.colorScheme.errorContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.GppMaybe, contentDescription = null, tint = MaterialTheme.colorScheme.onErrorContainer)
                        }
                        Text("Anomali & Gizli Ücret", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, maxLines = 1)
                        Text("Fatura & sözleşme denetle", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                    }
                }

                Surface(
                    onClick = {
                        onRecordToolUsed("pdf_nup_layout")
                        showDocPickerFor = "PDF_NUP"
                    },
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.28f)),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("tool_pdf_nup_banner")
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(MaterialTheme.colorScheme.secondaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.GridView, contentDescription = null, tint = MaterialTheme.colorScheme.onSecondaryContainer)
                        }
                        Text("Çoklu Sayfa A4 Dizim", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, maxLines = 1)
                        Text("Tek A4'e 2'li / 4'lü / 6'lı", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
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
                    onClick = {
                        onRecordToolUsed("bilingual_translate")
                        showDocPickerFor = "BILINGUAL_TRANSLATE"
                    },
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.28f)),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("tool_bilingual_translate_banner")
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(MaterialTheme.colorScheme.tertiaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.Translate, contentDescription = null, tint = MaterialTheme.colorScheme.onTertiaryContainer)
                        }
                        Text("İki Dilli Çeviri", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, maxLines = 1)
                        Text("Yan yana & özetli", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                    }
                }

                Surface(
                    onClick = {
                        onRecordToolUsed("pdf_a4_normalizer")
                        showDocPickerFor = "PDF_NORMALIZER"
                    },
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("tool_pdf_normalizer_banner")
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(MaterialTheme.colorScheme.primaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.AspectRatio, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimaryContainer)
                        }
                        Text("Tek Tip A4 PDF", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, maxLines = 1)
                        Text("Boyutları A4'e eşitle", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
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
                    onClick = {
                        onRecordToolUsed("form_extractor")
                        showDocPickerFor = "FORM_EXTRACTOR"
                    },
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.28f)),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("tool_form_extractor_banner")
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(MaterialTheme.colorScheme.tertiaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.Badge, contentDescription = null, tint = MaterialTheme.colorScheme.onTertiaryContainer)
                        }
                        Text("Kimlik & Form Oku", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, maxLines = 1)
                        Text("Alanları otomatik çıkar", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                    }
                }

                Surface(
                    onClick = {
                        onRecordToolUsed("pdf_watermark_stamp")
                        showDocPickerFor = "PDF_WATERMARK"
                    },
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.28f)),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("tool_pdf_watermark_banner")
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(MaterialTheme.colorScheme.errorContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.BrandingWatermark, contentDescription = null, tint = MaterialTheme.colorScheme.onErrorContainer)
                        }
                        Text("PDF Filigran & Bates", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, maxLines = 1)
                        Text("Damga ve sayfa no bas", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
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
                    onClick = {
                        onRecordToolUsed("multi_doc_briefing")
                        onOpenMultiDocBriefing()
                    },
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.28f)),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("tool_multi_doc_briefing_banner")
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(MaterialTheme.colorScheme.secondaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.Summarize, contentDescription = null, tint = MaterialTheme.colorScheme.onSecondaryContainer)
                        }
                        Text("Yönetici Brifingi", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, maxLines = 1)
                        Text("Çoklu belge özeti & risk", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                    }
                }

                Surface(
                    onClick = {
                        onRecordToolUsed("portfolio_pdf")
                        onOpenPortfolioPdf()
                    },
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("tool_portfolio_pdf_banner")
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(MaterialTheme.colorScheme.primaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.MenuBook, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimaryContainer)
                        }
                        Text("Kapaklı Dosya PDF", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, maxLines = 1)
                        Text("Kapak + İçindekiler + PDF", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                    }
                }
            }
        }

        item {
            Surface(
                onClick = {
                    onRecordToolUsed("quality_audit")
                    showDocPickerFor = "QUALITY_AUDIT"
                },
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("tool_quality_audit_banner")
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(11.dp))
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.FactCheck, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimaryContainer)
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Tarama Kalitesi & Belge Kontrolü", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text("Netlik, ışık, kontrast, çözünürlük ve eksik OCR/durum denetimi", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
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
                    onClick = {
                        onRecordToolUsed("presentation_deck")
                        showDocPickerFor = "PRESENTATION_DECK"
                    },
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("tool_presentation_banner")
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
                            Icon(Icons.Rounded.CoPresent, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        }
                        Text("Sunum Slayt Özeti", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, maxLines = 1)
                        Text("Slayt + konuşma notu", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                    }
                }

                Surface(
                    onClick = {
                        onRecordToolUsed("batch_qr_sheet")
                        onOpenBatchQrSheet()
                    },
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.28f)),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("tool_batch_qr_banner")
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
                            Icon(Icons.Rounded.Print, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                        }
                        Text("Toplu QR (A4)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, maxLines = 1)
                        Text("Tek sayfada 6 veya 8 etiket", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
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
                    onClick = {
                        onRecordToolUsed("smart_redact")
                        showDocPickerFor = "SMART_REDACT"
                    },
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.28f)),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("tool_smart_redact_banner")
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
                            Icon(Icons.Rounded.PrivacyTip, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                        }
                        Text("YZ Sansürleme", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, maxLines = 1)
                        Text("T.C., IBAN, imza gizle", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                    }
                }

                Surface(
                    onClick = {
                        onRecordToolUsed("pdf_hires_img")
                        showDocPickerFor = "PDF_HIRES_IMG"
                    },
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("tool_pdf_hires_banner")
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
                            Icon(Icons.Rounded.Hd, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        }
                        Text("PDF → HD Görsel", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, maxLines = 1)
                        Text("150-450 DPI PNG/JPG", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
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
                    onClick = {
                        onRecordToolUsed("warranty")
                        showDocPickerFor = "WARRANTY_GUIDE"
                    },
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("tool_warranty_guide_banner")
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
                            Icon(Icons.Rounded.VerifiedUser, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        }
                        Text("Garanti & İade", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, maxLines = 1)
                        Text("Hak ve servis rehberi", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                    }
                }

                Surface(
                    onClick = {
                        onRecordToolUsed("qr_label")
                        showDocPickerFor = "QR_LABEL"
                    },
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.28f)),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("tool_qr_label_banner")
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
                            Icon(Icons.Rounded.QrCode2, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                        }
                        Text("QR Arşiv Etiketi", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, maxLines = 1)
                        Text("Klasör etiketi üret", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                    }
                }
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

        item {
            Surface(
                onClick = { showDocPickerFor = "PLAIN_LANGUAGE" },
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.28f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("tool_plain_language_banner")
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
                            imageVector = Icons.AutoMirrored.Rounded.MenuBook,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Hukuki / Tıbbi Metni Sadeleştir",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Ağır sözleşme, rapor ve banka evraklarını terim sözlüğüyle sade Türkçeye çevir",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        item {
            Surface(
                onClick = { showDocPickerFor = "COMPARE" },
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("tool_document_compare_banner")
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
                            imageVector = Icons.AutoMirrored.Rounded.CompareArrows,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "İki Belgeyi Karşılaştır (Fark Analizi)",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Eski ve yeni sürüm arasındaki değişen, eklenen ve silinen maddeleri bul",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        item {
            Surface(
                onClick = { showDocPickerFor = "REPLY_DRAFT" },
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("tool_reply_draft_banner")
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
                            imageVector = Icons.Rounded.EditNote,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Dilekçe & Resmi Yanıt Yaz",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Belgeye göre itiraz dilekçesi, fesih talebi veya resmi yanıt taslağı oluştur",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        item {
            ToolSection(title = "PDF ve Düzenleme") {
                ToolGridRow(
                    listOf(
                        ToolItem("PDF Birleştir", Icons.AutoMirrored.Rounded.MergeType, MaterialTheme.colorScheme.error) {
                            showMergeDialog = true
                        },
                        ToolItem("PDF Böl / Ayır", Icons.AutoMirrored.Rounded.CallSplit, MaterialTheme.colorScheme.secondary) {
                            showDocPickerFor = "SPLIT_PAGES"
                        },
                        ToolItem("PDF İçe Aktar", Icons.Rounded.PictureAsPdf, MaterialTheme.colorScheme.error) {
                            safeLaunchActivityResult(
                                context = context,
                                launcher = pdfPicker,
                                input = arrayOf("application/pdf"),
                                source = "Araçlar PDF İçe Aktar"
                            )
                        }
                    )
                )
                Spacer(modifier = Modifier.height(10.dp))
                ToolGridRow(
                    listOf(
                        ToolItem("Uzun Görsel", Icons.Rounded.ViewStream, MaterialTheme.colorScheme.primary) {
                            showDocPickerFor = "LONG_IMAGE"
                        },
                        ToolItem("Kimlik A4", Icons.Rounded.Badge, MaterialTheme.colorScheme.secondary) {
                            onOpenIdCardA4()
                        },
                        ToolItem("Filigran Ekle", Icons.AutoMirrored.Rounded.BrandingWatermark, MaterialTheme.colorScheme.tertiary) {
                            showDocPickerFor = "WATERMARK"
                        }
                    )
                )
                Spacer(modifier = Modifier.height(10.dp))
                ToolGridRow(
                    listOf(
                        ToolItem("İmza Stüdyosu", Icons.Rounded.Draw, MaterialTheme.colorScheme.primary) {
                            onOpenSignatures()
                        },
                        ToolItem("Gizli Kasa", Icons.Rounded.Lock, MaterialTheme.colorScheme.secondary) {
                            onOpenVault()
                        },
                        ToolItem("Drive Yedek", Icons.Rounded.CloudUpload, MaterialTheme.colorScheme.primary) {
                            onOpenBackup()
                        }
                    )
                )
                Spacer(modifier = Modifier.height(10.dp))
                Surface(
                    onClick = onOpenCloudArchive,
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("tool_cloud_archive_banner")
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
                                .size(40.dp)
                                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f), RoundedCornerShape(12.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CloudDone,
                                contentDescription = "Bulut Arşivi",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Firestore Bulut Arşivi & Etiket Filtreleme",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Senkronize edilmiş belgeleri listeleyin, etiketlerle filtreleyin veya cihaza indirin",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                ToolGridRow(
                    listOf(
                        ToolItem("Otomatik Sansür", Icons.Rounded.PrivacyTip, MaterialTheme.colorScheme.error) {
                            showDocPickerFor = "AUTO_REDACT"
                        },
                        ToolItem("2'li / 4'lü PDF", Icons.Rounded.GridView, MaterialTheme.colorScheme.primary) {
                            showDocPickerFor = "MULTI_UP_PDF"
                        },
                        ToolItem("Hızlı Paylaş", Icons.Rounded.Bolt, MaterialTheme.colorScheme.secondary) {
                            showDocPickerFor = "QUICK_PDF"
                        }
                    )
                )
                Spacer(modifier = Modifier.height(10.dp))
                Surface(
                    onClick = { showDocPickerFor = "BOOK_SPLIT" },
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("tool_book_split_banner")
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
                                .size(40.dp)
                                .background(MaterialTheme.colorScheme.secondary.copy(alpha = 0.14f), RoundedCornerShape(12.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.MenuBook,
                                contentDescription = "Kitap Sayfasını İkiye Böl",
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Çift Sayfa Kitap Çekimini İkiye Böl",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Tek karedeki sol ve sağ sayfayı orta kıvrımdan iki ayrı sayfaya ayır",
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
                onClick = { showDocPickerFor = "SEARCHABLE_PDF" },
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("tool_searchable_pdf_banner")
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Aranabilir PDF Oluştur (OCR)",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Metni seçilebilen, kopyalanabilen ve aranabilen PDF dosyası dışa aktar",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        item {
            Surface(
                onClick = { showDocPickerFor = "PDF_SECURITY" },
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.28f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("tool_pdf_security_banner")
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.tertiary.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Lock,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.tertiary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "PDF Şifreleme & Şifre Kaldırma",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "PDF dosyalarına parola koy, izinleri yönet veya mevcut şifreyi kaldır",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        item {
            Surface(
                onClick = { showDocPickerFor = "HANDWRITING" },
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("tool_handwriting_banner")
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Draw,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "El Yazısı → Dijital Metin",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "El yazısı defter veya tahta notlarını düzenli, kopyalanabilir metne çevir",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        item {
            Surface(
                onClick = onOpenExpiryDashboard,
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.28f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("tool_expiry_dashboard_banner")
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.error.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.EventAvailable,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Son Kullanma Panosu",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Pasaport, sigorta, garanti ve sözleşme bitiş geri sayımlarını takip et",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        item {
            Surface(
                onClick = { showDocPickerFor = "DEADLINE_CALENDAR" },
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("tool_deadline_calendar_banner")
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CalendarMonth,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Son Tarih Çıkar & Takvime Ekle",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Belgedeki ödeme, yenileme ve bitiş tarihlerini bulup takvim etkinliği yap",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        item {
            Surface(
                onClick = { showDocPickerFor = "PDF_IMAGES" },
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.28f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("tool_pdf_images_banner")
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.secondary.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Collections,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "PDF'ten Görsel Çıkar",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "PDF içindeki gömülü görselleri veya tüm sayfaları ayrı JPG/ZIP olarak kaydet",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        item {
            Surface(
                onClick = { showDocPickerFor = "DOCX" },
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("tool_export_docx_banner")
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
                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f), RoundedCornerShape(12.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Description,
                            contentDescription = "Word (.docx) Olarak Dışa Aktar",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Word (.docx) Olarak Dışa Aktar",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Taranmış sayfaları ve OCR metnini düzenlenebilir Word belgesine dönüştür",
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
        var selectedIds by remember { mutableStateOf(setOf<Long>()) }
        var title by remember { mutableStateOf("Birleştirilmiş PDF") }
        AlertDialog(
            onDismissRequest = { showMergeDialog = false },
            title = { Text("PDF Birleştir") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (allDocuments.size < 2) {
                        Text("Birleştirme için en az 2 taranmış belge gereklidir.")
                    } else {
                        OutlinedTextField(
                            value = title,
                            onValueChange = { title = it },
                            label = { Text("Çıktı Adı") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        LazyColumn(
                            modifier = Modifier.height(220.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            items(allDocuments, key = { it.document.id }) { doc ->
                                val isSel = doc.document.id in selectedIds
                                Surface(
                                    onClick = {
                                        selectedIds = if (isSel) selectedIds - doc.document.id else selectedIds + doc.document.id
                                    },
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (isSel) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainer
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.CheckCircle,
                                            contentDescription = null,
                                            tint = if (isSel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                                        )
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Column(modifier = Modifier.weight(1f)) {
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
                }
            },
            confirmButton = {
                TextButton(
                    enabled = selectedIds.size >= 2,
                    onClick = {
                        val chosen = allDocuments.filter { it.document.id in selectedIds }
                        onMergeDocuments(chosen, title)
                        showMergeDialog = false
                    }
                ) { Text("Birleştir ve Paylaş") }
            },
            dismissButton = {
                TextButton(onClick = { showMergeDialog = false }) { Text("İptal") }
            }
        )
    }

    // Document Picker for Translate / Watermark
    showDocPickerFor?.let { mode ->
        AlertDialog(
            onDismissRequest = { showDocPickerFor = null },
            title = {
                Text(
                    when (mode) {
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
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (mode == "CONTRACT_RISK") {
                        Surface(
                            onClick = {
                                showDocPickerFor = null
                                onOpenContractAnalysis()
                            },
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("contract_pick_gallery_option")
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.PhotoLibrary,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                Column {
                                    Text(
                                        text = "Galeriden Sözleşme Fotoğrafı Seç",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                    Text(
                                        text = "Kayıtlı belge olmadan doğrudan görsel yükle",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                                    )
                                }
                            }
                        }
                    }
                    if (mode == "REPLY_DRAFT") {
                        Surface(
                            onClick = {
                                showDocPickerFor = null
                                onOpenReplyDraft()
                            },
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("reply_draft_direct_option")
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.EditNote,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                Column {
                                    Text(
                                        text = "Doğrudan Yaz / Görsel Yükle",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                    Text(
                                        text = "Kayıtlı belge olmadan konu veya fotoğraf ile taslak oluştur",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                                    )
                                }
                            }
                        }
                    }
                    if (mode == "PDF_SECURITY") {
                        Surface(
                            onClick = {
                                showDocPickerFor = null
                                onOpenPdfSecurity()
                            },
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("pdf_security_open_external_option")
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Lock,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                Column {
                                    Text(
                                        text = "Cihazdan PDF Seç (Şifrele / Kilit Aç)",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                    Text(
                                        text = "Harici bir PDF dosyasına şifre ekle veya şifresini kaldır",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                                    )
                                }
                            }
                        }
                    }
                    if (mode == "HANDWRITING") {
                        Surface(
                            onClick = {
                                showDocPickerFor = null
                                onOpenHandwriting()
                            },
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("handwriting_pick_gallery_option")
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.PhotoLibrary,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                Column {
                                    Text(
                                        text = "Galeriden El Yazısı Fotoğrafı Seç",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                    Text(
                                        text = "Kayıtlı belge olmadan doğrudan fotoğraf yükle",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                                    )
                                }
                            }
                        }
                    }
                    if (mode == "DEADLINE_CALENDAR") {
                        Surface(
                            onClick = {
                                showDocPickerFor = null
                                onOpenDeadlineExtractor()
                            },
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("deadline_pick_gallery_option")
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CalendarMonth,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                Column {
                                    Text(
                                        text = "Galeriden Belge Fotoğrafı Seç",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                    Text(
                                        text = "Kayıtlı belge olmadan doğrudan tarih tara",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                                    )
                                }
                            }
                        }
                    }
                    if (mode == "PDF_IMAGES") {
                        Surface(
                            onClick = {
                                showDocPickerFor = null
                                onOpenPdfImageExtract()
                            },
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("pdf_images_pick_external_option")
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Collections,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                Column {
                                    Text(
                                        text = "Cihazdan PDF Seç",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                    Text(
                                        text = "Harici bir PDF dosyasındaki görselleri ayır",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                                    )
                                }
                            }
                        }
                    }
                    if (mode == "COMPARE") {
                        Surface(
                            onClick = {
                                showDocPickerFor = null
                                onOpenDocumentCompare()
                            },
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("compare_open_direct_option")
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.CompareArrows,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                Column {
                                    Text(
                                        text = "Boş Karşılaştırma Ekranını Aç",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                    Text(
                                        text = "Kayıtlı belge veya galeri fotoğraflarını karşılaştır",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                                    )
                                }
                            }
                        }
                    }
                    if (mode == "STUDY_PACK") {
                        Surface(
                            onClick = {
                                showDocPickerFor = null
                                onOpenStudyPack()
                            },
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("study_pack_open_gallery_option")
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.School,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                Column {
                                    Text(
                                        text = "Galeriden Ders Notu Seç",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                    Text(
                                        text = "Kayıtlı belge olmadan fotoğraf yükleyip kart üret",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                                    )
                                }
                            }
                        }
                    }
                    if (mode == "PLAIN_LANGUAGE") {
                        Surface(
                            onClick = {
                                showDocPickerFor = null
                                onOpenPlainLanguage()
                            },
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("plain_language_open_gallery_option")
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.MenuBook,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                Column {
                                    Text(
                                        text = "Galeriden Görsel Seç",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                    Text(
                                        text = "Kayıtlı belge olmadan doğrudan fotoğraf yükle",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                                    )
                                }
                            }
                        }
                    }
                    if (mode == "AUDIO_READER") {
                        Surface(
                            onClick = {
                                showDocPickerFor = null
                                onOpenAudioReader()
                            },
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("audio_reader_open_gallery_option")
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.GraphicEq,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                Column {
                                    Text(
                                        text = "Galeriden Görsel Seç",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                    Text(
                                        text = "Fotoğraftan sesli dinleme özeti oluştur",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                                    )
                                }
                            }
                        }
                    }
                    if (mode == "PDF_COMPRESS") {
                        Surface(
                            onClick = {
                                showDocPickerFor = null
                                onOpenPdfCompressor()
                            },
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("pdf_compress_open_external_option")
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Compress,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                Column {
                                    Text(
                                        text = "Cihazdan PDF Seç",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                    Text(
                                        text = "Harici bir PDF dosyasını küçült ve karşılaştır",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                                    )
                                }
                            }
                        }
                    }
                    if (mode == "PDF_TARGET_SIZE") {
                        Surface(
                            onClick = {
                                showDocPickerFor = null
                                onOpenTargetSizePdf()
                            },
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("pdf_target_open_external_option")
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Compress,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                Column {
                                    Text(
                                        text = "Cihazdan PDF Seç",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                    Text(
                                        text = "Harici bir PDF'i 2 MB / 5 MB / 10 MB altına paketle",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                                    )
                                }
                            }
                        }
                    }
                    if (mode == "KEY_ENTITIES") {
                        Surface(
                            onClick = {
                                showDocPickerFor = null
                                onOpenKeyEntities()
                            },
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("key_entities_open_gallery_option")
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ManageSearch,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                Column {
                                    Text(
                                        text = "Galeriden Görsel Seç",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                    Text(
                                        text = "Kayıtlı belge olmadan doğrudan bilgi ayıkla",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                                    )
                                }
                            }
                        }
                    }
                    if (mode == "QUICK_MESSAGE") {
                        Surface(
                            onClick = {
                                showDocPickerFor = null
                                onOpenQuickMessage()
                            },
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("quick_message_open_gallery_option")
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.Chat,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                Column {
                                    Text(
                                        text = "Galeriden Görsel Seç",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                    Text(
                                        text = "Kayıtlı belge olmadan hızlı mesaj hazırla",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                                    )
                                }
                            }
                        }
                    }
                    if (mode == "MEETING_MINUTES") {
                        Surface(
                            onClick = {
                                showDocPickerFor = null
                                onOpenMeetingMinutes()
                            },
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("meeting_minutes_open_gallery_option")
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Groups,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                Column {
                                    Text(
                                        text = "Görsel Seç veya Metin Yapıştır",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                    Text(
                                        text = "Kayıtlı belge olmadan karar & görev çıkar",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                                    )
                                }
                            }
                        }
                    }
                    if (mode == "WARRANTY_GUIDE") {
                        Surface(
                            onClick = {
                                showDocPickerFor = null
                                onOpenWarrantyGuide()
                            },
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("warranty_open_gallery_option")
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(Icons.Rounded.VerifiedUser, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimaryContainer)
                                Column {
                                    Text("Galeriden Görsel Seç", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onPrimaryContainer)
                                    Text("Kayıtlı belge olmadan fatura/garanti incele", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f))
                                }
                            }
                        }
                    }
                    if (mode == "QR_LABEL") {
                        Surface(
                            onClick = {
                                showDocPickerFor = null
                                onOpenQrArchiveLabel()
                            },
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("qr_label_open_blank_option")
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(Icons.Rounded.QrCode2, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimaryContainer)
                                Column {
                                    Text("Boş Klasör Etiketi Oluştur", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onPrimaryContainer)
                                    Text("Fiziksel dosya veya raf için özel etiket", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f))
                                }
                            }
                        }
                    }
                    if (mode == "SMART_REDACT") {
                        Surface(
                            onClick = {
                                showDocPickerFor = null
                                onOpenSmartRedaction()
                            },
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("smart_redact_open_gallery_option")
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(Icons.Rounded.PrivacyTip, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimaryContainer)
                                Column {
                                    Text("Galeriden Görsel Seç", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onPrimaryContainer)
                                    Text("T.C., IBAN, adres ve imzayı otomatik sansürle", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f))
                                }
                            }
                        }
                    }
                    if (mode == "PDF_HIRES_IMG") {
                        Surface(
                            onClick = {
                                showDocPickerFor = null
                                onOpenPdfHighResExport()
                            },
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("pdf_hires_open_external_option")
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(Icons.Rounded.Hd, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimaryContainer)
                                Column {
                                    Text("Cihazdan PDF Seç", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onPrimaryContainer)
                                    Text("150-450 DPI yüksek çözünürlüklü PNG / JPEG üret", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f))
                                }
                            }
                        }
                    }
                    if (mode == "PRESENTATION_DECK") {
                        Surface(
                            onClick = {
                                showDocPickerFor = null
                                onOpenPresentationDeck()
                            },
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("presentation_open_direct_option")
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(Icons.Rounded.CoPresent, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimaryContainer)
                                Column {
                                    Text("Görsel Seç veya Metin Yapıştır", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onPrimaryContainer)
                                    Text("Kayıtlı belge olmadan 16:9 slayt ve konuşma notu üret", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f))
                                }
                            }
                        }
                    }
                    if (mode == "FORM_EXTRACTOR") {
                        Surface(
                            onClick = {
                                showDocPickerFor = null
                                onOpenFormExtractor()
                            },
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("form_extractor_open_gallery_option")
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(Icons.Rounded.Badge, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimaryContainer)
                                Column {
                                    Text("Galeriden Görsel Seç", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onPrimaryContainer)
                                    Text("Kayıtlı belge olmadan kimlik, pasaport veya form oku", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f))
                                }
                            }
                        }
                    }
                    if (mode == "PDF_WATERMARK") {
                        Surface(
                            onClick = {
                                showDocPickerFor = null
                                onOpenPdfWatermark()
                            },
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("pdf_watermark_open_external_option")
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.BrandingWatermark, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimaryContainer)
                                Column {
                                    Text("Cihazdan PDF Seç", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onPrimaryContainer)
                                    Text("Herhangi bir PDF'e filigran, damga ve Bates numarası bas", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f))
                                }
                            }
                        }
                    }
                    if (mode == "BILINGUAL_TRANSLATE") {
                        Surface(
                            onClick = {
                                showDocPickerFor = null
                                onOpenBilingualTranslate()
                            },
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("bilingual_open_gallery_option")
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(Icons.Rounded.Translate, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimaryContainer)
                                Column {
                                    Text("Görsel Seç veya Metin Yapıştır", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onPrimaryContainer)
                                    Text("Kayıtlı belge olmadan yan yana çeviri & özet üret", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f))
                                }
                            }
                        }
                    }
                    if (mode == "PDF_NORMALIZER") {
                        Surface(
                            onClick = {
                                showDocPickerFor = null
                                onOpenPdfA4Normalizer()
                            },
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("pdf_norm_open_external_option")
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(Icons.Rounded.AspectRatio, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimaryContainer)
                                Column {
                                    Text("Cihazdan PDF Seç", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onPrimaryContainer)
                                    Text("Karışık boyuttaki sayfaları tek tip A4'e dönüştür", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f))
                                }
                            }
                        }
                    }
                    if (mode == "ANOMALY_AUDIT") {
                        Surface(
                            onClick = {
                                showDocPickerFor = null
                                onOpenAnomalyAudit()
                            },
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("anomaly_open_gallery_option")
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(Icons.Rounded.GppMaybe, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimaryContainer)
                                Column {
                                    Text("Görsel Seç veya Metin Yapıştır", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onPrimaryContainer)
                                    Text("Kayıtlı belge olmadan gizli ücret ve KDV anomalisi tara", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f))
                                }
                            }
                        }
                    }
                    if (mode == "PDF_NUP") {
                        Surface(
                            onClick = {
                                showDocPickerFor = null
                                onOpenPdfNupLayout()
                            },
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("pdf_nup_open_external_option")
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(Icons.Rounded.GridView, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimaryContainer)
                                Column {
                                    Text("Cihazdan PDF Seç", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onPrimaryContainer)
                                    Text("Herhangi bir PDF'i tek A4'e 2'li, 4'lü veya 6'lı diz", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f))
                                }
                            }
                        }
                    }
                    if (mode == "PDF_PRIVACY") {
                        Surface(
                            onClick = {
                                showDocPickerFor = null
                                onOpenPdfPrivacyPackager()
                            },
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("pdf_privacy_open_external_option")
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(Icons.Rounded.VerifiedUser, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimaryContainer)
                                Column {
                                    Text("Cihazdan PDF Seç", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onPrimaryContainer)
                                    Text("Herhangi bir PDF'in meta verilerini temizleyip güvenli paketle", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f))
                                }
                            }
                        }
                    }
                    if (mode == "PDF_BOOKLET") {
                        Surface(
                            onClick = {
                                showDocPickerFor = null
                                onOpenPdfBookletTrim()
                            },
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("pdf_booklet_open_external_option")
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(Icons.Rounded.AutoStories, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimaryContainer)
                                Column {
                                    Text("Cihazdan PDF Seç", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onPrimaryContainer)
                                    Text("Herhangi bir PDF'in kenarlarını kırp ve yazdırılabilir A4 kitapçık diz", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f))
                                }
                            }
                        }
                    }
                    if (mode == "PDF_FORM_FILL") {
                        Surface(
                            onClick = {
                                showDocPickerFor = null
                                onOpenPdfFormFill()
                            },
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("pdf_form_fill_open_external_option")
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(Icons.Rounded.EditNote, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimaryContainer)
                                Column {
                                    Text("Cihazdan PDF Seç", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onPrimaryContainer)
                                    Text("Herhangi bir PDF formuna metin, tik, tarih ve damga ekle", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f))
                                }
                            }
                        }
                    }
                    if (allDocuments.isEmpty()) {
                        if (mode != "CONTRACT_RISK" && mode != "REPLY_DRAFT" && mode != "PDF_SECURITY" && mode != "HANDWRITING" && mode != "DEADLINE_CALENDAR" && mode != "PDF_IMAGES" && mode != "COMPARE" && mode != "STUDY_PACK" && mode != "PLAIN_LANGUAGE" && mode != "AUDIO_READER" && mode != "PDF_COMPRESS" && mode != "PDF_TARGET_SIZE" && mode != "KEY_ENTITIES" && mode != "QUICK_MESSAGE" && mode != "MEETING_MINUTES" && mode != "WARRANTY_GUIDE" && mode != "QR_LABEL" && mode != "SMART_REDACT" && mode != "PDF_HIRES_IMG" && mode != "PRESENTATION_DECK" && mode != "FORM_EXTRACTOR" && mode != "PDF_WATERMARK" && mode != "BILINGUAL_TRANSLATE" && mode != "PDF_NORMALIZER" && mode != "ANOMALY_AUDIT" && mode != "PDF_NUP" && mode != "PDF_PRIVACY" && mode != "PDF_BOOKLET" && mode != "PDF_FORM_FILL") {
                            Text("Henüz taranmış belge bulunmuyor.")
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier.height(220.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            val candidates = if (mode == "SPLIT_PAGES") allDocuments.filter { it.pages.size >= 2 } else allDocuments
                            items(candidates, key = { it.document.id }) { doc ->
                                Surface(
                                    onClick = {
                                        showDocPickerFor = null
                                        when (mode) {
                                            "WATERMARK" -> onOpenDocumentForWatermark(doc.document.id)
                                            "LONG_IMAGE" -> onExportLongImageDocument(doc)
                                            "BATCH_OCR" -> onOpenBatchOcrDocument(doc)
                                            "SPLIT_PAGES" -> onOpenSplitDocument(doc.document.id)
                                            "CHAT" -> onOpenDocumentChat(doc)
                                            "DOCX" -> onExportDocxDocument(doc)
                                            "AUTO_REDACT" -> onOpenAutoPiiRedact(doc)
                                            "MULTI_UP_PDF" -> onOpenMultiUpPdf(doc)
                                            "QUICK_PDF" -> onOpenQuickPdf(doc)
                                            "CONTRACT_RISK" -> onAnalyzeContractDocument(doc)
                                            "BOOK_SPLIT" -> onSplitBookSpreadPageDoc(doc)
                                            "REPLY_DRAFT" -> onOpenReplyDraftForDocument(doc)
                                            "SEARCHABLE_PDF" -> onExportSearchablePdfDocument(doc)
                                            "PDF_SECURITY" -> onOpenPdfSecurityForDocument(doc)
                                            "HANDWRITING" -> onOpenHandwritingForDocument(doc)
                                            "DEADLINE_CALENDAR" -> onExtractDeadlinesForDocument(doc)
                                            "PDF_IMAGES" -> onExtractImagesForDocument(doc)
                                            "COMPARE" -> onCompareWithDocument(doc)
                                            "STUDY_PACK" -> onGenerateStudyPackForDocument(doc)
                                            "PLAIN_LANGUAGE" -> onSimplifyDocument(doc)
                                            "AUDIO_READER" -> onReadAudioForDocument(doc)
                                            "PDF_COMPRESS" -> onCompressPdfForDocument(doc)
                                            "KEY_ENTITIES" -> onExtractEntitiesForDocument(doc)
                                            "QUICK_MESSAGE" -> onQuickMessageForDocument(doc)
                                            "MEETING_MINUTES" -> onMeetingMinutesForDocument(doc)
                                            "WARRANTY_GUIDE" -> onWarrantyGuideForDocument(doc)
                                            "QR_LABEL" -> onQrArchiveLabelForDocument(doc)
                                            "SMART_REDACT" -> onSmartRedactionForDocument(doc)
                                            "PDF_HIRES_IMG" -> onPdfHighResExportForDocument(doc)
                                            "PRESENTATION_DECK" -> onPresentationForDocument(doc)
                                            "QUALITY_AUDIT" -> onRunQualityAuditForDocument(doc)
                                            "FORM_EXTRACTOR" -> onFormExtractorForDocument(doc)
                                            "PDF_WATERMARK" -> onPdfWatermarkForDocument(doc)
                                            "BILINGUAL_TRANSLATE" -> onBilingualTranslateForDocument(doc)
                                            "PDF_NORMALIZER" -> onPdfA4NormalizerForDocument(doc)
                                            "ANOMALY_AUDIT" -> onAnomalyAuditForDocument(doc)
                                            "PDF_NUP" -> onPdfNupLayoutForDocument(doc)
                                            "PDF_PRIVACY" -> onPdfPrivacyPackagerForDocument(doc)
                                            "PDF_BOOKLET" -> onPdfBookletTrimForDocument(doc)
                                            "PDF_FORM_FILL" -> onPdfFormFillForDocument(doc)
                                            "PDF_TARGET_SIZE" -> onOpenTargetSizePdfForDocument(doc)
                                            else -> onOpenDocumentForOcr(doc)
                                        }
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
                TextButton(onClick = { showDocPickerFor = null }) { Text("Kapat") }
            }
        )
    }

    // QR Result Dialog
    if (qrState.isLoading || qrState.resultText != null || qrState.error != null) {
        AlertDialog(
            onDismissRequest = onClearQrState,
            title = { Text("QR / Barkod Okuma") },
            text = {
                when {
                    qrState.isLoading -> Row(verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                        Spacer(modifier = Modifier.width(12.dp))
                        Text("Kod analiz ediliyor…")
                    }
                    qrState.error != null -> Text(qrState.error, color = MaterialTheme.colorScheme.error)
                    else -> Text(qrState.resultText.orEmpty())
                }
            },
            confirmButton = {
                if (qrState.resultText != null) {
                    TextButton(onClick = {
                        val text = qrState.resultText
                        scope.launch {
                            safeCopyPlainText(context, clipboard, "QR Sonucu", text, "QR Sonuç Kopyalama")
                        }
                        onClearQrState()
                    }) { Text("Kopyala") }
                }
            },
            dismissButton = {
                TextButton(onClick = onClearQrState) { Text("Kapat") }
            }
        )
    }

    if (showPinManagerDialog) {
        AlertDialog(
            onDismissRequest = { showPinManagerDialog = false },
            title = { Text("Favori Araçları Sabitle") },
            text = {
                LazyColumn(
                    modifier = Modifier.height(340.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(catalog, key = { "mgr_${it.id}" }) { entry ->
                        val isPinned = entry.id in pinnedToolIds
                        Surface(
                            onClick = { onTogglePinTool(entry.id) },
                            shape = RoundedCornerShape(12.dp),
                            color = if (isPinned) {
                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerLow
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("pin_mgr_item_${entry.id}")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(entry.icon, contentDescription = null, tint = entry.color, modifier = Modifier.size(20.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(entry.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    Text(entry.category.label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Icon(
                                    imageVector = if (isPinned) Icons.Rounded.Star else Icons.Rounded.StarOutline,
                                    contentDescription = if (isPinned) "Sabitli" else "Sabitle",
                                    tint = if (isPinned) FavoriteGold else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showPinManagerDialog = false }) { Text("Tamam") }
            }
        )
    }
}

private data class ToolItem(
    val title: String,
    val icon: ImageVector,
    val tint: Color,
    val onClick: () -> Unit
)

@Composable
private fun ToolSection(title: String, content: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground
        )
        content()
    }
}

@Composable
private fun ToolGridRow(items: List<ToolItem>) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        items.forEach { item ->
            Surface(
                onClick = item.onClick,
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier
                    .weight(1f)
                    .testTag("tool_${item.title.lowercase().replace(" ", "_")}")
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .background(item.tint.copy(alpha = 0.14f), RoundedCornerShape(12.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = item.icon,
                            contentDescription = item.title,
                            tint = item.tint,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = item.title,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2
                    )
                }
            }
        }
    }
}
