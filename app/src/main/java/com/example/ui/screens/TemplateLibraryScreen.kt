package com.example.ui.screens

import android.content.ClipData
import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import com.example.core.safeCopyPlainText
import com.example.core.safeSharePlainText
import com.example.data.DocumentWithPages

private data class OfficialTemplate(
    val id: String,
    val title: String,
    val body: String
)

private val OFFLINE_TEMPLATES = listOf(
    OfficialTemplate(
        id = "kira_ihtar",
        title = "Kira İhtarnamesi",
        body = "Sayın [Ev Sahibi / Kiracı Adı Soyadı],\n\n[Taşınmaz Adresi] adresinde bulunan taşınmaza ilişkin [Sözleşme Tarihi] tarihli kira sözleşmesi uyarınca, [Ödeme / Konu Açıklaması] hususunda gerekli düzenlemenin [Son Tarih] tarihine kadar yapılmasını rica ederim.\n\nAksi halde yasal haklarımı saklı tuttuğumu bildirir, gereğini bilgilerinize sunarım."
    ),
    OfficialTemplate(
        id = "garanti_iade",
        title = "Garanti İade Talebi",
        body = "[Firma / Yetkili Servis Adı] Müdürlüğü'ne,\n\n[Alış Tarihi] tarihinde [Fatura No] numaralı fatura ile satın almış olduğum [Ürün Adı / Marka-Model] (Seri No: [Seri No]) ürününde [Arıza Açıklaması] sorunu oluşmuştur.\n\n6502 sayılı Tüketicinin Korunması Hakkında Kanun kapsamında ürünün ayıpsız misliyle değişimini veya bedel iadesini talep ederim. Gereğini arz ederim."
    ),
    OfficialTemplate(
        id = "abonelik_iptal",
        title = "Abonelik İptal Dilekçesi",
        body = "[Hizmet Sağlayıcı / Kurum Adı] Müşteri Hizmetleri'ne,\n\nTarafıma ait [Abone / Müşteri No] numaralı [Hizmet / Paket Adı] aboneliğimin [İptal Tarihi] itibarıyla sonlandırılmasını ve ilgili tarihten sonra herhangi bir fatura düzenlenmemesini talep ederim.\n\nİptal onayının [Telefon / E-posta] üzerinden tarafıma bildirilmesini rica ederim."
    ),
    OfficialTemplate(
        id = "odeme_itiraz",
        title = "Ödeme İtiraz Dilekçesi",
        body = "[Banka / Kurum Adı] İlgili Birimine,\n\n[İşlem Tarihi] tarihinde [Kart / Hesap Son 4 Hane] numaralı hesabımdan çekilen [Tutar] tutarındaki [İşlem / Fatura Açıklaması] işlemine itiraz etmekteyim.\n\nKonunun incelenerek haksız tahsilatın tarafıma iade edilmesini ve yazılı bilgilendirme yapılmasını arz ederim."
    ),
    OfficialTemplate(
        id = "genel_dilekce",
        title = "Genel Resmi Dilekçe",
        body = "[İlgili Kurum / Makam Adı]'na,\n\n[Konu Özeti] hususunda tarafıma ait bilgilerin ve ekli belgelerin değerlendirilerek [Talep Edilen İşlem] işleminin gerçekleştirilmesini saygılarımla arz ederim.\n\nEkler:\n1. [Belge Adı]"
    ),
    OfficialTemplate(
        id = "toplanti_davet",
        title = "Toplantı Davet Yazısı",
        body = "Sayın İlgili,\n\n[Toplantı Konusu] gündemiyle düzenlenecek toplantımız [Tarih] tarihinde saat [Saat]'te [Yer / Bağlantı] üzerinden gerçekleştirilecektir.\n\nGündem Maddeleri:\n1. [Madde 1]\n2. [Madde 2]\n\nKatılımınızı teyit etmenizi rica eder, iyi çalışmalar dilerim."
    )
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TemplateLibraryScreen(
    allDocuments: List<DocumentWithPages>,
    filledBodyFromAi: String,
    isFillingTemplate: Boolean,
    onFillWithDocument: (String, DocumentWithPages) -> Unit,
    onClearFilledBody: () -> Unit,
    onExportPdf: (title: String, body: String, senderName: String) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }

    val context = LocalContext.current
    val clipboard = LocalClipboard.current
    val clipboardScope = rememberCoroutineScope()
    var selectedTemplate by remember { mutableStateOf(OFFLINE_TEMPLATES.first()) }
    var editableTitle by remember { mutableStateOf(selectedTemplate.title) }
    var senderName by remember { mutableStateOf("") }
    var editableBody by remember { mutableStateOf(selectedTemplate.body) }
    var showDocPicker by remember { mutableStateOf(false) }

    LaunchedEffect(filledBodyFromAi) {
        if (filledBodyFromAi.isNotBlank()) {
            editableBody = filledBodyFromAi
            onClearFilledBody()
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                title = { Text("Dilekçe & Şablonlar", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("templates_back_button")
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Geri")
                    }
                },
                actions = {
                    IconButton(
                        onClick = {
                            clipboardScope.launch {
                                safeCopyPlainText(context, clipboard, "Dilekçe şablonu", "$editableTitle\n\n$editableBody", "Şablon Kopyalama")
                            }
                        },
                        enabled = editableBody.isNotBlank(),
                        modifier = Modifier.testTag("templates_copy_button")
                    ) {
                        Icon(Icons.Rounded.ContentCopy, contentDescription = "Kopyala")
                    }
                    IconButton(
                        onClick = {
                            safeSharePlainText(
                                context = context,
                                subject = editableTitle,
                                text = "$editableTitle\n\n$editableBody",
                                chooserTitle = "Metni Paylaş",
                                source = "Şablon Paylaşım"
                            )
                        },
                        enabled = editableBody.isNotBlank(),
                        modifier = Modifier.testTag("templates_share_text_button")
                    ) {
                        Icon(Icons.Rounded.Share, contentDescription = "Metin paylaş")
                    }
                }
            )
        },
        modifier = modifier
    ) { innerPadding ->
        LazyColumn(
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 36.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(OFFLINE_TEMPLATES, key = { it.id }) { tpl ->
                        FilterChip(
                            selected = selectedTemplate.id == tpl.id,
                            onClick = {
                                selectedTemplate = tpl
                                editableTitle = tpl.title
                                editableBody = tpl.body
                            },
                            label = { Text(tpl.title) },
                            modifier = Modifier.testTag("template_chip_${tpl.id}")
                        )
                    }
                }
            }

            item {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Belgeden Otomatik Doldur",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Taranmış belgedeki isim, tarih ve numaraları şablona YZ ile yerleştirin.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Button(
                            onClick = { showDocPicker = true },
                            enabled = !isFillingTemplate && allDocuments.isNotEmpty(),
                            modifier = Modifier.testTag("templates_ai_fill_button")
                        ) {
                            if (isFillingTemplate) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    strokeWidth = 2.dp,
                                    color = MaterialTheme.colorScheme.onPrimary
                                )
                            } else {
                                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Doldur")
                            }
                        }
                    }
                }
            }

            item {
                OutlinedTextField(
                    value = editableTitle,
                    onValueChange = { editableTitle = it },
                    label = { Text("Dilekçe Başlığı") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("templates_title_input")
                )
            }

            item {
                OutlinedTextField(
                    value = senderName,
                    onValueChange = { senderName = it },
                    label = { Text("Ad Soyad / İmza (PDF altında görünür)") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("templates_sender_input")
                )
            }

            item {
                OutlinedTextField(
                    value = editableBody,
                    onValueChange = { editableBody = it },
                    label = { Text("Dilekçe Metni") },
                    minLines = 10,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("templates_body_input")
                )
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = { editableBody = selectedTemplate.body },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("templates_reset_button")
                    ) {
                        Text("Sıfırla")
                    }
                    Button(
                        onClick = { onExportPdf(editableTitle, editableBody, senderName) },
                        enabled = editableBody.isNotBlank(),
                        modifier = Modifier
                            .weight(1.4f)
                            .testTag("templates_export_pdf_button")
                    ) {
                        Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Resmi A4 PDF")
                    }
                }
            }
        }
    }

    if (showDocPicker) {
        ModalBottomSheet(onDismissRequest = { showDocPicker = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Bilgi Alınacak Belgeyi Seçin",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.height(320.dp)
                ) {
                    items(allDocuments, key = { it.document.id }) { doc ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    showDocPicker = false
                                    onFillWithDocument(editableBody, doc)
                                }
                                .testTag("templates_pick_doc_${doc.document.id}")
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(Icons.Rounded.Description, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = doc.document.title.ifBlank { "Belge" },
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Medium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${doc.pages.size} sayfa",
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
