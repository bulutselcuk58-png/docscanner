package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.FactCheck
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.SaveAlt
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.scanner.FormTemplateType
import com.example.viewmodel.FormExtractUiState
import java.io.File

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun FormExtractorScreen(
    state: FormExtractUiState,
    onBack: () -> Unit,
    onSelectGalleryImage: (Uri) -> Unit,
    onTemplateChange: (FormTemplateType) -> Unit,
    onExtraTextChange: (String) -> Unit,
    onAnalyze: () -> Unit,
    onBuildExportText: () -> String,
    onShareCsv: () -> Unit,
    onSaveToDocumentNotes: () -> Unit,
    onValidateFields: () -> Unit = {}
) {
    BackHandler { onBack() }

    val context = LocalContext.current
    val accent = Color(0xFF0284C7)

    val imagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) onSelectGalleryImage(uri)
    }

    fun copyText(label: String, value: String) {
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        cm?.setPrimaryClip(ClipData.newPlainText(label, value))
        Toast.makeText(context, "$label kopyalandı", Toast.LENGTH_SHORT).show()
    }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "Kimlik, Pasaport & Form Okuyucu",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        if (state.documentTitle.isNotBlank()) {
                            Text(
                                text = state.documentTitle,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("form_extract_back_button")
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Geri")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface)
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 840.dp),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                if (!state.sourcePreviewPath.isNullOrBlank() && File(state.sourcePreviewPath).exists()) {
                                    AsyncImage(
                                        model = File(state.sourcePreviewPath),
                                        contentDescription = "Seçilen belge görseli",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .size(width = 64.dp, height = 82.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(MaterialTheme.colorScheme.surfaceContainerLow)
                                    )
                                } else {
                                    Box(
                                        modifier = Modifier
                                            .size(width = 64.dp, height = 82.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(accent.copy(alpha = 0.12f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(Icons.Rounded.Badge, contentDescription = null, tint = accent, modifier = Modifier.size(30.dp))
                                    }
                                }
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = "Yapılandırılmış Alan Çıkarma",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "Kimlik, ehliyet, pasaport veya resmi form alanlarını tek tek ayrıştırır.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    OutlinedButton(
                                        onClick = {
                                            imagePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                        },
                                        modifier = Modifier.testTag("form_extract_pick_image_button")
                                    ) {
                                        Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(if (state.sourcePreviewPath == null) "Görsel Seç" else "Görseli Değiştir")
                                    }
                                }
                            }

                            Text(
                                text = "Belge Şablonu",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                FormTemplateType.entries.forEach { tpl ->
                                    FilterChip(
                                        selected = state.templateType == tpl,
                                        onClick = { onTemplateChange(tpl) },
                                        label = { Text(tpl.label) },
                                        modifier = Modifier.testTag("form_template_${tpl.key.lowercase()}")
                                    )
                                }
                            }

                            OutlinedTextField(
                                value = state.extraText,
                                onValueChange = onExtraTextChange,
                                label = { Text("Ek Metin / OCR İçeriği (isteğe bağlı)") },
                                minLines = 2,
                                maxLines = 4,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("form_extract_extra_text")
                            )

                            Button(
                                onClick = onAnalyze,
                                enabled = !state.isLoading && (!state.sourcePreviewPath.isNullOrBlank() || state.extraText.isNotBlank()),
                                colors = ButtonDefaults.buttonColors(containerColor = accent),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("form_extract_run_button")
                            ) {
                                if (state.isLoading) {
                                    CircularProgressIndicator(
                                        strokeWidth = 2.dp,
                                        color = Color.White,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Alanlar Okunuyor…")
                                } else {
                                    Icon(
                                        imageVector = if (state.result == null) Icons.Rounded.AutoAwesome else Icons.Rounded.Refresh,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(if (state.result == null) "Form / Kimlik Alanlarını Çıkar" else "Yeniden Oku")
                                }
                            }
                        }
                    }
                }

                if (!state.errorMessage.isNullOrBlank()) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.errorContainer
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(Icons.Rounded.ErrorOutline, contentDescription = null, tint = MaterialTheme.colorScheme.onErrorContainer)
                                Text(
                                    text = state.errorMessage,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onErrorContainer
                                )
                            }
                        }
                    }
                }

                val res = state.result
                if (res != null && res.hasContent) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = accent.copy(alpha = 0.08f),
                            border = BorderStroke(1.dp, accent.copy(alpha = 0.25f)),
                            modifier = Modifier.testTag("form_extract_result_card")
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = res.documentType,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = accent
                                )
                                if (res.holderName.isNotBlank()) {
                                    FormCopyRow("Ad Soyad / Sahip", res.holderName) { copyText("Ad Soyad", res.holderName) }
                                }
                                if (res.identifierNumber.isNotBlank()) {
                                    FormCopyRow("Kimlik / Belge No", res.identifierNumber) { copyText("Belge No", res.identifierNumber) }
                                }
                                if (res.issueDate.isNotBlank()) {
                                    FormCopyRow("Veriliş Tarihi", res.issueDate) { copyText("Veriliş Tarihi", res.issueDate) }
                                }
                                if (res.expiryDate.isNotBlank()) {
                                    FormCopyRow("Son Geçerlilik", res.expiryDate) { copyText("Son Geçerlilik", res.expiryDate) }
                                }
                                if (res.issuingAuthority.isNotBlank()) {
                                    FormCopyRow("Veren Makam", res.issuingAuthority) { copyText("Veren Makam", res.issuingAuthority) }
                                }

                                if (res.summaryNote.isNotBlank()) {
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = MaterialTheme.colorScheme.surface
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(10.dp),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalAlignment = Alignment.Top
                                        ) {
                                            Icon(Icons.Rounded.Info, contentDescription = null, tint = accent, modifier = Modifier.size(16.dp))
                                            Text(res.summaryNote, style = MaterialTheme.typography.bodySmall)
                                        }
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    OutlinedButton(
                                        onClick = { copyText("Form Verileri", onBuildExportText()) },
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("form_extract_copy_all")
                                    ) {
                                        Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Tümünü Kopyala")
                                    }
                                    OutlinedButton(
                                        onClick = onShareCsv,
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("form_extract_share_csv")
                                    ) {
                                        Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("CSV Paylaş")
                                    }
                                }

                                if (state.documentId != null) {
                                    Button(
                                        onClick = onSaveToDocumentNotes,
                                        colors = ButtonDefaults.buttonColors(containerColor = accent),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(48.dp)
                                            .testTag("form_extract_save_to_doc")
                                    ) {
                                        Icon(Icons.Rounded.SaveAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Belge Notlarına Kaydet")
                                    }
                                }

                                FilledTonalButton(
                                    onClick = onValidateFields,
                                    enabled = !state.isValidating,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("form_extract_validate_button")
                                ) {
                                    if (state.isValidating) {
                                        CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text("Eksik Alanlar Kontrol Ediliyor…")
                                    } else {
                                        Icon(Icons.Rounded.FactCheck, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            if (state.validationResult == null) "Eksik Alan & Biçim Kontrolü Yap"
                                            else "Kontrolü Yenile"
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (!state.validationError.isNullOrBlank()) {
                        item {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.errorContainer
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(Icons.Rounded.ErrorOutline, contentDescription = null, tint = MaterialTheme.colorScheme.onErrorContainer)
                                    Text(
                                        text = state.validationError,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onErrorContainer
                                    )
                                }
                            }
                        }
                    }

                    val valRes = state.validationResult
                    if (valRes != null && valRes.hasContent) {
                        item {
                            val scoreColor = when {
                                valRes.readinessScore >= 85 -> Color(0xFF0F766E)
                                valRes.readinessScore >= 60 -> Color(0xFFD97706)
                                else -> MaterialTheme.colorScheme.error
                            }
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.2.dp, scoreColor.copy(alpha = 0.45f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("form_validation_result_card")
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Icon(Icons.Rounded.FactCheck, contentDescription = null, tint = scoreColor)
                                            Column {
                                                Text(
                                                    text = "Form Hazırlık & Eksik Alan Kontrolü",
                                                    style = MaterialTheme.typography.titleSmall,
                                                    fontWeight = FontWeight.Bold
                                                )
                                                Text(
                                                    text = valRes.statusLabel,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = scoreColor
                                                )
                                            }
                                        }
                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            color = scoreColor.copy(alpha = 0.14f)
                                        ) {
                                            Text(
                                                text = "${valRes.readinessScore}/100",
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = scoreColor,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                            )
                                        }
                                    }

                                    LinearProgressIndicator(
                                        progress = { (valRes.readinessScore / 100f).coerceIn(0f, 1f) },
                                        color = scoreColor,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(7.dp)
                                            .clip(RoundedCornerShape(4.dp))
                                    )

                                    if (valRes.summary.isNotBlank()) {
                                        Text(
                                            text = valRes.summary,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }

                                    if (valRes.issues.isNotEmpty()) {
                                        HorizontalDivider()
                                        Text(
                                            text = "Eksik & Hatalı Alan Uyarıları (${valRes.issues.size})",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.error
                                        )
                                        valRes.issues.forEach { issue ->
                                            val sevNorm = issue.severity.uppercase()
                                            val (sevLabel, sevBg, sevFg) = when {
                                                "KRIT" in sevNorm -> Triple(
                                                    "Kritik",
                                                    MaterialTheme.colorScheme.errorContainer,
                                                    MaterialTheme.colorScheme.onErrorContainer
                                                )
                                                "KONT" in sevNorm -> Triple(
                                                    "Kontrol",
                                                    MaterialTheme.colorScheme.secondaryContainer,
                                                    MaterialTheme.colorScheme.onSecondaryContainer
                                                )
                                                else -> Triple(
                                                    "Eksik",
                                                    Color(0xFFFEF3C7),
                                                    Color(0xFF92400E)
                                                )
                                            }
                                            Surface(
                                                shape = RoundedCornerShape(10.dp),
                                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                Column(
                                                    modifier = Modifier.padding(10.dp),
                                                    verticalArrangement = Arrangement.spacedBy(3.dp)
                                                ) {
                                                    Row(
                                                        modifier = Modifier.fillMaxWidth(),
                                                        horizontalArrangement = Arrangement.SpaceBetween,
                                                        verticalAlignment = Alignment.CenterVertically
                                                    ) {
                                                        Row(
                                                            verticalAlignment = Alignment.CenterVertically,
                                                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                                                            modifier = Modifier.weight(1f)
                                                        ) {
                                                            Icon(
                                                                Icons.Rounded.WarningAmber,
                                                                contentDescription = null,
                                                                tint = sevFg,
                                                                modifier = Modifier.size(15.dp)
                                                            )
                                                            Text(
                                                                text = issue.fieldLabel,
                                                                style = MaterialTheme.typography.labelLarge,
                                                                fontWeight = FontWeight.Bold
                                                            )
                                                        }
                                                        Surface(shape = RoundedCornerShape(6.dp), color = sevBg) {
                                                            Text(
                                                                text = sevLabel,
                                                                style = MaterialTheme.typography.labelSmall,
                                                                fontWeight = FontWeight.Bold,
                                                                color = sevFg,
                                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                            )
                                                        }
                                                    }
                                                    if (issue.issue.isNotBlank()) {
                                                        Text(
                                                            text = issue.issue,
                                                            style = MaterialTheme.typography.bodySmall,
                                                            color = MaterialTheme.colorScheme.onSurface
                                                        )
                                                    }
                                                    if (issue.suggestion.isNotBlank()) {
                                                        Text(
                                                            text = "Öneri: ${issue.suggestion}",
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = accent,
                                                            fontWeight = FontWeight.Medium
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }

                                    if (valRes.verifiedChecks.isNotEmpty()) {
                                        HorizontalDivider()
                                        Text(
                                            text = "Doğrulanan Kontroller",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = Color(0xFF0F766E)
                                        )
                                        valRes.verifiedChecks.forEach { okLine ->
                                            Row(
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                verticalAlignment = Alignment.Top
                                            ) {
                                                Icon(
                                                    Icons.Rounded.CheckCircle,
                                                    contentDescription = null,
                                                    tint = Color(0xFF0F766E),
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                Text(okLine, style = MaterialTheme.typography.bodySmall)
                                            }
                                        }
                                    }

                                    OutlinedButton(
                                        onClick = {
                                            val report = buildString {
                                                appendLine("=== FORM DOĞRULAMA RAPORU (${valRes.readinessScore}/100 - ${valRes.statusLabel}) ===")
                                                if (valRes.summary.isNotBlank()) appendLine(valRes.summary)
                                                if (valRes.issues.isNotEmpty()) {
                                                    appendLine("\nEksik / Hatalı Alanlar:")
                                                    valRes.issues.forEach {
                                                        appendLine("- [${it.severity}] ${it.fieldLabel}: ${it.issue}" +
                                                            if (it.suggestion.isNotBlank()) " (Öneri: ${it.suggestion})" else "")
                                                    }
                                                }
                                                if (valRes.verifiedChecks.isNotEmpty()) {
                                                    appendLine("\nDoğrulanan Kontroller:")
                                                    valRes.verifiedChecks.forEach { appendLine("- $it") }
                                                }
                                            }
                                            copyText("Form Kontrol Raporu", report)
                                        },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(48.dp)
                                            .testTag("form_validation_copy_report")
                                    ) {
                                        Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Kontrol Raporunu Kopyala")
                                    }
                                }
                            }
                        }
                    }

                    if (res.fields.isNotEmpty()) {
                        item {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = "Çıkarılan Tüm Alanlar (${res.fields.size})",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    res.fields.forEach { field ->
                                        FormCopyRow(field.label, field.value) {
                                            copyText(field.label, field.value)
                                        }
                                    }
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
private fun FormCopyRow(
    label: String,
    value: String,
    onCopy: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onCopy)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = value,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold
                )
            }
            Icon(
                imageVector = Icons.Rounded.ContentCopy,
                contentDescription = "$label kopyala",
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}
