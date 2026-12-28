package com.example.ui.screens

import com.example.ui.theme.ToolAccentTeal

import android.net.Uri
import android.text.format.Formatter
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.SaveAlt
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.safeLaunchActivityResult
import com.example.scanner.PdfPrivacyPackageConfig
import com.example.viewmodel.PdfPrivacyPackagerUiState

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun PdfPrivacyPackagerScreen(
    state: PdfPrivacyPackagerUiState,
    onBack: () -> Unit,
    onPickPdfUri: (Uri) -> Unit,
    onConfigChange: (PdfPrivacyPackageConfig) -> Unit,
    onPackageAndShare: () -> Unit,
    onSaveToUri: (Uri) -> Unit
) {
    BackHandler { onBack() }

    val context = LocalContext.current
    val accent = ToolAccentTeal
    var showPassword by remember { mutableStateOf(false) }

    val openPdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) onPickPdfUri(uri)
    }

    val savePdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri ->
        if (uri != null) onSaveToUri(uri)
    }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface),
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("pdf_privacy_back_button")
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Geri")
                    }
                },
                title = {
                    Column {
                        Text(
                            text = "PDF Meta Veri & Güvenli Paketleme",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Paylaşım öncesi gizli izleri sil ve tek adımda paketle",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = {
                            safeLaunchActivityResult(
                                context = context,
                                launcher = openPdfLauncher,
                                input = arrayOf("application/pdf"),
                                source = "Gizlilik Paketleme PDF Seçimi",
                                fallbackMessage = "PDF seçici açılamadı."
                            )
                        },
                        modifier = Modifier.testTag("pdf_privacy_pick_action")
                    ) {
                        Icon(Icons.Rounded.FolderOpen, contentDescription = "PDF Seç")
                    }
                }
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(accent.copy(alpha = 0.14f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Rounded.Shield, contentDescription = null, tint = accent)
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = state.sourceName.ifBlank { "PDF Dosyası Seçilmedi" },
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = if (state.pageCount > 0) {
                                        val sizeStr = Formatter.formatShortFileSize(context, state.sourceSizeBytes)
                                        "${state.pageCount} sayfa • $sizeStr"
                                    } else {
                                        "Yazar, cihaz, tarih, XMP ve not izlerini kontrol edin"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        OutlinedButton(
                            onClick = {
                                safeLaunchActivityResult(
                                    context = context,
                                    launcher = openPdfLauncher,
                                    input = arrayOf("application/pdf"),
                                    source = "Gizlilik Paketleme PDF Seçimi",
                                    fallbackMessage = "PDF seçici açılamadı."
                                )
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("pdf_privacy_choose_pdf_button")
                        ) {
                            Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(if (state.sourcePdfPath == null) "Cihazdan PDF Seç" else "Farklı PDF Seç")
                        }
                    }
                }
            }

            if (state.isLoading) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator()
                    }
                }
            }

            state.errorMessage?.let { err ->
                item {
                    Surface(
                        color = MaterialTheme.colorScheme.errorContainer,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = err,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(14.dp)
                        )
                    }
                }
            }

            if (state.sourcePdfPath != null) {
                // Detected Hidden Metadata & Traces Inspection Card
                item {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "Tespit Edilen Meta Veri ve Gizli İzler",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )

                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                val badgeItems = buildList {
                                    add(
                                        (if (state.metadataFields.isNotEmpty()) {
                                            "${state.metadataFields.size} Kimlik/Info Alanı"
                                        } else {
                                            "Info Alanı Temiz"
                                        }) to state.metadataFields.isNotEmpty()
                                    )
                                    add((if (state.hasXmpMetadata) "XMP XML Akışı Var" else "XMP Yok") to state.hasXmpMetadata)
                                    add(
                                        (if (state.annotationCount > 0) "${state.annotationCount} Not/Ek Açıklama"
                                        else "Ek Not Yok") to (state.annotationCount > 0)
                                    )
                                    if (state.hasFormFields) {
                                        add("AcroForm Alanları Var" to true)
                                    }
                                }
                                badgeItems.forEach { (label, hasFinding) ->
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = if (hasFinding) {
                                            MaterialTheme.colorScheme.secondaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.surfaceContainerLow
                                        },
                                        border = BorderStroke(
                                            1.dp,
                                            if (hasFinding) {
                                                MaterialTheme.colorScheme.secondary.copy(alpha = 0.35f)
                                            } else {
                                                MaterialTheme.colorScheme.outlineVariant
                                            }
                                        )
                                    ) {
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = if (hasFinding) {
                                                MaterialTheme.colorScheme.onSecondaryContainer
                                            } else {
                                                MaterialTheme.colorScheme.onSurfaceVariant
                                            },
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                        )
                                    }
                                }
                            }

                            if (state.metadataFields.isEmpty()) {
                                Text(
                                    text = "Standart yazar/cihaz alanı bulunamadı. Yine de XMP akışı ve gizli revizyon izlerini temizleyip güvenli paketleyebilirsiniz.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            } else {
                                HorizontalDivider()
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    state.metadataFields.forEach { field ->
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(
                                                text = field.label,
                                                style = MaterialTheme.typography.labelMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.weight(0.45f)
                                            )
                                            Text(
                                                text = field.value,
                                                style = MaterialTheme.typography.bodySmall,
                                                fontWeight = FontWeight.Medium,
                                                modifier = Modifier.weight(0.55f),
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // 1-Step Sanitization & Packaging Options Card
                item {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "Tek Adımda Temizlik ve Paketleme",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )

                            PrivacySwitchRow(
                                title = "Kimlik & Yazar Bilgilerini Sil (Info)",
                                subtitle = "Yazar, uygulama, cihaz, konu ve tarih alanlarını sıfırlar",
                                checked = state.config.stripInfoDict,
                                onCheckedChange = { onConfigChange(state.config.copy(stripInfoDict = it)) },
                                testTag = "pdf_privacy_strip_info_switch"
                            )

                            PrivacySwitchRow(
                                title = "XMP Gizli Meta Akışını Kaldır",
                                subtitle = "Gömülü XML düzenleme ve yazılım geçmişini siler",
                                checked = state.config.stripXmpStream,
                                onCheckedChange = { onConfigChange(state.config.copy(stripXmpStream = it)) },
                                testTag = "pdf_privacy_strip_xmp_switch"
                            )

                            PrivacySwitchRow(
                                title = "Yorum ve Ek Açıklamaları Sil",
                                subtitle = "Sayfalara eklenmiş gizli not ve ek katmanları kaldırır",
                                checked = state.config.stripAnnotations,
                                onCheckedChange = { onConfigChange(state.config.copy(stripAnnotations = it)) },
                                testTag = "pdf_privacy_strip_annotations_switch"
                            )

                            PrivacySwitchRow(
                                title = "Sayfaları Görsel Olarak Düzleştir",
                                subtitle = "Katman, form ve gizli metin izlerini kalıcı olarak tek görsele birleştirir",
                                checked = state.config.flattenToCleanImages,
                                onCheckedChange = { onConfigChange(state.config.copy(flattenToCleanImages = it)) },
                                testTag = "pdf_privacy_flatten_switch"
                            )

                            HorizontalDivider()

                            PrivacySwitchRow(
                                title = "AES-128 Şifre ile Güvenli Paketle",
                                subtitle = "Paylaşım öncesi PDF açılışına tek adımda şifre ekler",
                                checked = state.config.applyPasswordLock,
                                onCheckedChange = { onConfigChange(state.config.copy(applyPasswordLock = it)) },
                                testTag = "pdf_privacy_password_switch"
                            )

                            if (state.config.applyPasswordLock) {
                                OutlinedTextField(
                                    value = state.config.password,
                                    onValueChange = { onConfigChange(state.config.copy(password = it)) },
                                    label = { Text("PDF Açılış Şifresi") },
                                    singleLine = true,
                                    leadingIcon = { Icon(Icons.Rounded.Lock, contentDescription = null) },
                                    trailingIcon = {
                                        IconButton(onClick = { showPassword = !showPassword }) {
                                            Icon(
                                                imageVector = if (showPassword) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                                contentDescription = if (showPassword) "Şifreyi gizle" else "Şifreyi göster"
                                            )
                                        }
                                    },
                                    visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("pdf_privacy_password_input")
                                )

                                PrivacySwitchRow(
                                    title = "Yazdırmaya İzin Ver",
                                    subtitle = "Alıcı belgeyi yazıcıdan çıkarabilsin",
                                    checked = state.config.allowPrint,
                                    onCheckedChange = { onConfigChange(state.config.copy(allowPrint = it)) },
                                    testTag = "pdf_privacy_allow_print_switch"
                                )

                                PrivacySwitchRow(
                                    title = "Metin Kopyalamaya İzin Ver",
                                    subtitle = "PDF içinden metin seçilip kopyalanabilsin",
                                    checked = state.config.allowCopy,
                                    onCheckedChange = { onConfigChange(state.config.copy(allowCopy = it)) },
                                    testTag = "pdf_privacy_allow_copy_switch"
                                )
                            }
                        }
                    }
                }

                // 1-Tap Package & Share / Save
                item {
                    val readyToPackage = !state.isPackaging &&
                        (!state.config.applyPasswordLock || state.config.password.isNotBlank())

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = onPackageAndShare,
                            enabled = readyToPackage,
                            colors = ButtonDefaults.buttonColors(containerColor = accent),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1.35f)
                                .height(48.dp)
                                .testTag("pdf_privacy_package_share_button")
                        ) {
                            if (state.isPackaging) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp,
                                    color = Color.White
                                )
                            } else {
                                Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                            }
                            Spacer(Modifier.width(8.dp))
                            Text(if (state.isPackaging) "Paketleniyor…" else "Temizle & Paylaş")
                        }

                        OutlinedButton(
                            onClick = {
                                val base = state.sourceName.removeSuffix(".pdf").ifBlank { "Guvenli_Belge" }
                                safeLaunchActivityResult(
                                    context = context,
                                    launcher = savePdfLauncher,
                                    input = "${base}_Temiz.pdf",
                                    source = "Gizlilik Paketleme PDF Kaydetme",
                                    fallbackMessage = "PDF kaydetme penceresi açılamadı."
                                )
                            },
                            enabled = readyToPackage,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("pdf_privacy_save_button")
                        ) {
                            Icon(Icons.Rounded.SaveAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Kaydet")
                        }
                    }
                }

                state.lastPackagedFile?.let { file ->
                    item {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = accent.copy(alpha = 0.10f),
                            border = BorderStroke(1.dp, accent.copy(alpha = 0.30f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("pdf_privacy_result_card")
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = accent)
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Güvenli Temiz PDF Hazır",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = accent
                                    )
                                    if (state.lastSummaryText.isNotBlank()) {
                                        Text(
                                            text = state.lastSummaryText,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                    Text(
                                        text = "${file.name} (${Formatter.formatShortFileSize(context, state.lastPackagedSizeBytes)})",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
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

@Composable
private fun PrivacySwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(end = 10.dp)
        ) {
            Text(title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(testTag)
        )
    }
}
