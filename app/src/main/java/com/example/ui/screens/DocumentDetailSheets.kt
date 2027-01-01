package com.example.ui.screens

import android.Manifest
import android.app.DatePickerDialog
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.FactCheck
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.NoteAlt
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.core.safeCopyPlainText
import com.example.core.safeLaunchActivityResult
import com.example.core.safeSharePlainText
import com.example.data.PageEntity
import com.example.reminders.ReminderScheduler
import com.example.scanner.DocumentToolsUtils
import com.example.scanner.DocumentWorkflowStatus
import com.example.scanner.OfficialStampPreset
import com.example.scanner.PdfExporter
import com.example.scanner.QualityAuditSeverity
import com.example.scanner.QuickSharePreset
import com.example.scanner.ScanFilter
import com.example.security.VaultSecurityManager
import com.example.ui.components.CustomEnhancePreset
import com.example.ui.components.filterPresetDescription
import com.example.ui.components.supportsShadowStrengthTuning
import com.example.ui.components.supportsThresholdTuning
import com.example.viewmodel.AiSummaryUiState
import com.example.viewmodel.QualityAuditUiState
import com.example.viewmodel.ReceiptAnalyzeUiState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun DocumentAiSummarySheet(
    documentTitle: String,
    summaryState: AiSummaryUiState,
    onApplySuggestedTitle: (String) -> Unit,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Yapay Zeka Belge Özeti", style = MaterialTheme.typography.titleLarge)
            }

            when (summaryState) {
                AiSummaryUiState.Idle, AiSummaryUiState.Loading -> {
                    Row(
                        modifier = Modifier.padding(vertical = 24.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.5.dp)
                        Spacer(modifier = Modifier.width(12.dp))
                        Text("Belge içeriği analiz ediliyor…", style = MaterialTheme.typography.bodyMedium)
                    }
                }
                is AiSummaryUiState.Error -> {
                    Surface(
                        color = MaterialTheme.colorScheme.errorContainer,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Rounded.ErrorOutline,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onErrorContainer
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = summaryState.message,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }
                }
                is AiSummaryUiState.Success -> {
                    val s = summaryState.summary
                    if (s.title.isNotBlank()) {
                        Text(
                            text = s.title,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    if (s.detectedDate.isNotBlank() || s.detectedAmount.isNotBlank()) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (s.detectedDate.isNotBlank()) {
                                Surface(
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Text(
                                        text = "Tarih: ${s.detectedDate}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }
                            if (s.detectedAmount.isNotBlank()) {
                                Surface(
                                    color = MaterialTheme.colorScheme.tertiaryContainer,
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Text(
                                        text = "Tutar: ${s.detectedAmount}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onTertiaryContainer,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }
                    }
                    Text(text = s.summary, style = MaterialTheme.typography.bodyMedium)
                    if (s.keyPoints.isNotEmpty()) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            s.keyPoints.forEach { point ->
                                Text(
                                    text = "• $point",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                    if (s.title.isNotBlank() && s.title != documentTitle) {
                        TextButton(onClick = { onApplySuggestedTitle(s.title) }) {
                            Text("Önerilen başlığı uygula: \"${s.title}\"")
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun DocumentNotesBottomSheet(
    documentTitle: String,
    initialNotes: String,
    currentPage: PageEntity?,
    onSaveNotes: (String) -> Unit,
    onRescanPageOcr: (PageEntity) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val clipboard = LocalClipboard.current
    val scope = rememberCoroutineScope()
    var noteDraft by remember(initialNotes) { mutableStateOf(initialNotes) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.NoteAlt,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Belge Notları / OCR Metni", style = MaterialTheme.typography.titleLarge)
                }
                if (noteDraft.isNotBlank()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = {
                                scope.launch {
                                    safeCopyPlainText(
                                        context = context,
                                        clipboard = clipboard,
                                        label = "Belge Notu",
                                        text = noteDraft,
                                        source = "Belge Notu Kopyalama",
                                        onSuccess = {
                                            Toast.makeText(context, "Metin kopyalandı", Toast.LENGTH_SHORT).show()
                                        }
                                    )
                                }
                            },
                            modifier = Modifier.testTag("doc_notes_copy_button")
                        ) {
                            Icon(Icons.Rounded.ContentCopy, contentDescription = "Metni kopyala")
                        }
                        IconButton(
                            onClick = {
                                safeSharePlainText(
                                    context = context,
                                    subject = documentTitle,
                                    text = noteDraft,
                                    chooserTitle = "Metni Paylaş",
                                    source = "Belge Notu Paylaşım"
                                )
                            },
                            modifier = Modifier.testTag("doc_notes_share_button")
                        ) {
                            Icon(Icons.Rounded.Share, contentDescription = "Metni paylaş")
                        }
                        IconButton(
                            onClick = {
                                val txt = noteDraft.trim()
                                if (txt.isNotEmpty()) {
                                    scope.launch {
                                        val file = withContext(Dispatchers.IO) {
                                            runCatching {
                                                DocumentToolsUtils.saveTextFile(
                                                    context = context,
                                                    title = documentTitle.ifBlank { "Belge_OCR" },
                                                    content = txt
                                                )
                                            }.getOrNull()
                                        }
                                        if (file != null) {
                                            PdfExporter.shareFile(
                                                context = context,
                                                file = file,
                                                mimeType = "text/plain",
                                                chooserTitle = "OCR Metnini TXT Olarak Paylaş"
                                            )
                                        } else {
                                            Toast.makeText(context, "TXT dosyası oluşturulamadı", Toast.LENGTH_SHORT).show()
                                        }
                                    }
                                }
                            },
                            modifier = Modifier.testTag("doc_notes_export_txt_button")
                        ) {
                            Icon(Icons.Rounded.Description, contentDescription = "TXT dosyası olarak dışa aktar")
                        }
                    }
                }
            }

            OutlinedTextField(
                value = noteDraft,
                onValueChange = { noteDraft = it },
                placeholder = { Text("Bu belgeye ait notlar veya OCR metni…") },
                minLines = 5,
                maxLines = 10,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("doc_notes_input")
            )

            Text(
                text = "Kaydedilen notlar ve OCR metinleri ana ekran ile Dosyalar aramasında otomatik taranır.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (currentPage != null) {
                TextButton(
                    onClick = { onRescanPageOcr(currentPage) },
                    modifier = Modifier.testTag("doc_notes_rescan_page_ocr_button")
                ) {
                    Icon(Icons.Rounded.TextFields, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Aktif Sayfayı OCR ile Yeniden Tara")
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f)
                ) { Text("İptal") }
                Button(
                    onClick = { onSaveNotes(noteDraft) },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("doc_notes_save_button")
                ) { Text("Kaydet") }
            }
            Spacer(modifier = Modifier.height(6.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun DocumentReceiptAnalysisSheet(
    receiptState: ReceiptAnalyzeUiState,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.AutoMirrored.Rounded.ReceiptLong, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Fiş / Fatura Yapay Zeka Analizi", style = MaterialTheme.typography.titleLarge)
            }

            when (receiptState) {
                ReceiptAnalyzeUiState.Idle, is ReceiptAnalyzeUiState.Loading -> {
                    Row(
                        modifier = Modifier.padding(vertical = 24.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.5.dp)
                        Spacer(modifier = Modifier.width(12.dp))
                        Text("Tutar, KDV ve tarih çıkarılıyor…", style = MaterialTheme.typography.bodyMedium)
                    }
                }
                is ReceiptAnalyzeUiState.Error -> {
                    Surface(
                        color = MaterialTheme.colorScheme.errorContainer,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = receiptState.message,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(14.dp)
                        )
                    }
                }
                is ReceiptAnalyzeUiState.Success -> {
                    val r = receiptState.data
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            ReceiptFieldRow("Satıcı / Firma", r.merchant.ifBlank { "—" })
                            ReceiptFieldRow("Tarih", r.dateText.ifBlank { "—" })
                            ReceiptFieldRow("KDV", if (r.vatAmount.isNotBlank()) "${r.vatAmount} ${r.currency}" else "—")
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            ReceiptFieldRow(
                                label = "Toplam Tutar",
                                value = if (r.totalAmount.isNotBlank()) "${r.totalAmount} ${r.currency}" else "—",
                                emphasized = true
                            )
                        }
                    }
                    Text(
                        text = "Bu bilgiler belgeye kaydedildi ve Araçlar > Fiş Raporu bölümüne eklendi.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
            Button(
                onClick = onDismiss,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
            ) { Text("Tamam") }
            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}

@Composable
internal fun ReceiptFieldRow(label: String, value: String, emphasized: Boolean = false) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = if (emphasized) MaterialTheme.typography.titleSmall else MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = if (emphasized) MaterialTheme.typography.titleMedium else MaterialTheme.typography.bodyMedium,
            fontWeight = if (emphasized) FontWeight.Bold else FontWeight.SemiBold,
            color = if (emphasized) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
internal fun DocumentQualityAuditSheet(
    qualityAuditState: QualityAuditUiState,
    pages: List<PageEntity>,
    onRunBatchOcr: () -> Unit,
    onEditPage: (PageEntity) -> Unit,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.AutoMirrored.Rounded.FactCheck, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text(
                    text = "Tarama Kalitesi & Belge Kontrolü",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
            }

            when {
                qualityAuditState.isRunning -> {
                    Row(
                        modifier = Modifier.padding(vertical = 24.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.5.dp)
                        Text("Sayfa netliği, kontrast, ışık ve arşiv eksikleri denetleniyor…")
                    }
                }
                !qualityAuditState.errorMessage.isNullOrBlank() -> {
                    Surface(
                        color = MaterialTheme.colorScheme.errorContainer,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = qualityAuditState.errorMessage,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(14.dp)
                        )
                    }
                }
                qualityAuditState.result != null -> {
                    val res = qualityAuditState.result
                    val sevColor = when (res.severity) {
                        QualityAuditSeverity.PASS -> MaterialTheme.colorScheme.primary
                        QualityAuditSeverity.WARN -> MaterialTheme.colorScheme.tertiary
                        QualityAuditSeverity.FAIL -> MaterialTheme.colorScheme.error
                    }
                    val sevOnColor = when (res.severity) {
                        QualityAuditSeverity.PASS -> MaterialTheme.colorScheme.onPrimary
                        QualityAuditSeverity.WARN -> MaterialTheme.colorScheme.onTertiary
                        QualityAuditSeverity.FAIL -> MaterialTheme.colorScheme.onError
                    }
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = sevColor.copy(alpha = 0.09f),
                        border = BorderStroke(1.dp, sevColor.copy(alpha = 0.30f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("quality_audit_summary_card")
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = sevColor
                            ) {
                                Text(
                                    text = "${res.overallScore}/100",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = sevOnColor,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = res.severity.label,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = sevColor
                                )
                                Text(
                                    text = "${res.pageMetrics.size} sayfa analiz edildi",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        AuditReadinessChip("OCR Metni", res.hasOcrText)
                        AuditReadinessChip("Durum Etiketi", res.hasWorkflowStatus)
                        AuditReadinessChip("Etiket / Hatırlatma", res.hasTagsOrReminder)
                    }

                    if (!res.hasOcrText && pages.isNotEmpty()) {
                        Button(
                            onClick = {
                                onDismiss()
                                onRunBatchOcr()
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("quality_audit_run_ocr_button")
                        ) {
                            Icon(Icons.Rounded.TextFields, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Eksik OCR Taramasını Başlat")
                        }
                    }

                    if (res.recommendations.isNotEmpty()) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "Öneriler & Kontroller",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                res.recommendations.forEach { rec ->
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Text("•", fontWeight = FontWeight.Bold, color = sevColor)
                                        Text(rec, style = MaterialTheme.typography.bodySmall)
                                    }
                                }
                            }
                        }
                    }

                    res.pageMetrics.forEach { pm ->
                        val pmColor = when (pm.severity) {
                            QualityAuditSeverity.PASS -> MaterialTheme.colorScheme.primary
                            QualityAuditSeverity.WARN -> MaterialTheme.colorScheme.tertiary
                            QualityAuditSeverity.FAIL -> MaterialTheme.colorScheme.error
                        }
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("quality_audit_page_${pm.pageNumber}")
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
                                    Text(
                                        text = "Sayfa ${pm.pageNumber} (${pm.widthPx}×${pm.heightPx} px)",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = pm.severity.label,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = pmColor
                                    )
                                }
                                Text(
                                    text = "Netlik %${pm.sharpnessScore} • Kontrast %${pm.contrastScore} • Işık %${pm.brightnessScore}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (pm.issues.isNotEmpty()) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            Icons.Rounded.WarningAmber,
                                            contentDescription = null,
                                            tint = pmColor,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(
                                            text = pm.issues.joinToString(" • "),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = pmColor
                                        )
                                    }
                                    val targetPage = pages.firstOrNull { it.id == pm.pageId }
                                    if (targetPage != null) {
                                        TextButton(
                                            onClick = {
                                                onDismiss()
                                                onEditPage(targetPage)
                                            },
                                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                            modifier = Modifier.testTag("quality_audit_fix_page_${pm.pageNumber}")
                                        ) {
                                            Text("Sayfayı Düzenle / Filtre Uygula")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Button(
                onClick = onDismiss,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("quality_audit_close_button")
            ) { Text("Kapat") }
            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}

@Composable
internal fun DocumentStatusDialog(
    workflowStatus: DocumentWorkflowStatus,
    onSelectStatus: (DocumentWorkflowStatus) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Belge Durum Etiketi") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                DocumentWorkflowStatus.entries.forEach { st ->
                    val isSelected = st == workflowStatus
                    val dotColor = Color(st.colorArgb)
                    Surface(
                        onClick = { onSelectStatus(st) },
                        shape = RoundedCornerShape(12.dp),
                        color = if (isSelected) dotColor.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surfaceContainer,
                        border = if (isSelected) BorderStroke(1.dp, dotColor.copy(alpha = 0.5f)) else null,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("status_option_${st.key.lowercase()}")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(12.dp)
                                    .clip(CircleShape)
                                    .background(dotColor)
                            )
                            Text(
                                text = st.label,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f)
                            )
                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = "Seçili",
                                    tint = dotColor,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Kapat")
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun DocumentQuickShareSheet(
    onSelectPreset: (QuickSharePreset) -> Unit,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.Bolt,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text("Tek Dokunuşla Hızlı Paylaş", style = MaterialTheme.typography.titleLarge)
            }
            Text(
                text = "Seçtiğiniz profil ile PDF otomatik hazırlanır ve paylaşım menüsü açılır.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            QuickSharePreset.entries.forEach { preset ->
                val icon = when (preset) {
                    QuickSharePreset.WHATSAPP -> Icons.Rounded.Share
                    QuickSharePreset.EMAIL -> Icons.Rounded.Description
                    QuickSharePreset.ARCHIVE -> Icons.AutoMirrored.Rounded.MenuBook
                    QuickSharePreset.PRINT -> Icons.Rounded.Print
                    QuickSharePreset.ECO_TWO_UP -> Icons.Rounded.GridView
                }
                Surface(
                    onClick = { onSelectPreset(preset) },
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("quick_share_preset_${preset.name.lowercase()}")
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
                                .size(42.dp)
                                .background(MaterialTheme.colorScheme.primaryContainer, RoundedCornerShape(12.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = preset.label,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = preset.label,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = preset.subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Icon(
                            imageVector = Icons.Rounded.Share,
                            contentDescription = "Paylaş",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun DocumentReminderDialog(
    initialReminderAt: Long?,
    initialNote: String,
    onSave: (Long, String) -> Unit,
    onClear: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val defaultTrigger = remember(initialReminderAt) {
        initialReminderAt ?: (System.currentTimeMillis() + 7L * 24L * 60L * 60L * 1000L)
    }
    var selectedTimeMs by remember(defaultTrigger) { mutableStateOf(defaultTrigger) }
    var note by remember(initialNote) { mutableStateOf(initialNote) }
    var pendingSave by remember { mutableStateOf(false) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) {
        if (pendingSave) {
            pendingSave = false
            onSave(selectedTimeMs, note)
        }
    }

    val dateFmt = remember { SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.forLanguageTag("tr-TR")) }

    fun setOffsetDays(days: Int) {
        val cal = Calendar.getInstance().apply {
            add(Calendar.DAY_OF_YEAR, days)
            set(Calendar.HOUR_OF_DAY, 10)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        selectedTimeMs = cal.timeInMillis
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Rounded.Alarm, contentDescription = null) },
        title = { Text("Belge Hatırlatıcısı") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "Seçili tarih: ${dateFmt.format(Date(selectedTimeMs))}",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary
                )

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    val presets = listOf(
                        "Yarın" to 1,
                        "1 Hafta" to 7,
                        "1 Ay" to 30,
                        "6 Ay" to 180,
                        "1 Yıl" to 365
                    )
                    presets.forEach { (label, days) ->
                        FilterChip(
                            selected = false,
                            onClick = { setOffsetDays(days) },
                            label = { Text(label) }
                        )
                    }
                }

                TextButton(
                    onClick = {
                        val cal = Calendar.getInstance().apply { timeInMillis = selectedTimeMs }
                        DatePickerDialog(
                            context,
                            { _, year, month, dayOfMonth ->
                                val updated = Calendar.getInstance().apply {
                                    set(Calendar.YEAR, year)
                                    set(Calendar.MONTH, month)
                                    set(Calendar.DAY_OF_MONTH, dayOfMonth)
                                    set(Calendar.HOUR_OF_DAY, 10)
                                    set(Calendar.MINUTE, 0)
                                    set(Calendar.SECOND, 0)
                                    set(Calendar.MILLISECOND, 0)
                                }
                                selectedTimeMs = updated.timeInMillis
                            },
                            cal.get(Calendar.YEAR),
                            cal.get(Calendar.MONTH),
                            cal.get(Calendar.DAY_OF_MONTH)
                        ).show()
                    },
                    modifier = Modifier.testTag("reminder_pick_custom_date")
                ) {
                    Text("Takvimden Tarih Seç")
                }

                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Hatırlatma notu (isteğe bağlı)") },
                    placeholder = { Text("Örn: Son ödeme veya garanti bitişi") },
                    maxLines = 2,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("reminder_note_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                        !ReminderScheduler.hasNotificationPermission(context)
                    ) {
                        pendingSave = true
                        safeLaunchActivityResult(
                            context = context,
                            launcher = notificationPermissionLauncher,
                            input = Manifest.permission.POST_NOTIFICATIONS,
                            source = "Hatırlatıcı Bildirim İzni",
                            fallbackMessage = "Bildirim izni penceresi açılamadı."
                        )
                    } else {
                        onSave(selectedTimeMs, note)
                    }
                },
                modifier = Modifier.testTag("reminder_save_button")
            ) {
                Text("Kaydet")
            }
        },
        dismissButton = {
            Row {
                if (initialReminderAt != null) {
                    TextButton(
                        onClick = onClear,
                        modifier = Modifier.testTag("reminder_remove_button")
                    ) {
                        Text("Kaldır", color = MaterialTheme.colorScheme.error)
                    }
                }
                TextButton(onClick = onDismiss) {
                    Text("İptal")
                }
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
internal fun BatchFilterBottomSheet(
    pageCount: Int,
    currentPage: PageEntity?,
    initialApplyToAllPages: Boolean,
    customPresets: List<CustomEnhancePreset> = emptyList(),
    onApply: (
        filter: ScanFilter,
        brightness: Float,
        contrast: Float,
        cleanShadows: Boolean,
        shadowStrength: Float,
        thresholdBias: Float,
        targetPageId: Long?
    ) -> Unit,
    onDismiss: () -> Unit
) {
    val initialFilter = remember(currentPage?.id, currentPage?.filterName) {
        currentPage?.let { page ->
            runCatching { ScanFilter.valueOf(page.filterName) }.getOrNull()
        } ?: ScanFilter.AUTO
    }
    var selectedFilter by remember(currentPage?.id) { mutableStateOf(initialFilter) }
    var brightness by remember(currentPage?.id) { mutableFloatStateOf(currentPage?.brightness ?: 0f) }
    var contrast by remember(currentPage?.id) { mutableFloatStateOf(currentPage?.contrast ?: 1f) }
    var cleanShadows by remember { mutableStateOf(false) }
    var shadowStrength by remember { mutableFloatStateOf(1f) }
    var thresholdBias by remember { mutableFloatStateOf(0f) }
    var applyToAllPages by remember(pageCount, initialApplyToAllPages) {
        mutableStateOf(pageCount > 1 && initialApplyToAllPages)
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.AutoFixHigh,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = if (pageCount > 1 && applyToAllPages) {
                        "Tüm Sayfalara Filtre Uygula"
                    } else {
                        "Sayfa Filtresi & Gölge İyileştirme"
                    },
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
            }
            Text(
                text = if (pageCount > 1 && applyToAllPages) {
                    "Seçilen filtre ve ton ayarları $pageCount sayfanın tamamına orijinal görüntü üzerinden yeniden uygulanır."
                } else {
                    "Seçilen filtre, gölge temizliği ve ton ayarları yalnızca aktif sayfaya orijinal görüntü üzerinden yeniden uygulanır."
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (pageCount > 1 && currentPage != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = !applyToAllPages,
                        onClick = { applyToAllPages = false },
                        label = { Text("Bu Sayfa (S.${currentPage.pageIndex + 1})") },
                        modifier = Modifier.testTag("batch_filter_scope_current")
                    )
                    FilterChip(
                        selected = applyToAllPages,
                        onClick = { applyToAllPages = true },
                        label = { Text("Tüm Sayfalar ($pageCount)") },
                        modifier = Modifier.testTag("batch_filter_scope_all")
                    )
                }
            }

            if (customPresets.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Kayıtlı Özel Ön Ayarlar",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(customPresets, key = { it.id }) { preset ->
                            val isSelected = selectedFilter == preset.filter &&
                                cleanShadows == preset.shadowCleanEnabled &&
                                kotlin.math.abs(brightness - preset.brightness) < 0.015f &&
                                kotlin.math.abs(contrast - preset.contrast) < 0.02f &&
                                kotlin.math.abs(shadowStrength - preset.shadowStrength) < 0.05f &&
                                kotlin.math.abs(thresholdBias - preset.thresholdBias) < 0.02f
                            FilterChip(
                                selected = isSelected,
                                onClick = {
                                    selectedFilter = preset.filter
                                    brightness = preset.brightness
                                    contrast = preset.contrast
                                    cleanShadows = preset.shadowCleanEnabled
                                    shadowStrength = preset.shadowStrength
                                    thresholdBias = preset.thresholdBias
                                },
                                label = { Text(preset.name) },
                                modifier = Modifier.testTag("batch_filter_custom_preset_${preset.id}")
                            )
                        }
                    }
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                ScanFilter.entries.forEach { filter ->
                    FilterChip(
                        selected = selectedFilter == filter,
                        onClick = { selectedFilter = filter },
                        label = { Text(filter.shortLabel) },
                        modifier = Modifier.testTag("batch_filter_chip_${filter.name.lowercase()}")
                    )
                }
            }

            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("batch_filter_description")
            ) {
                Text(
                    text = "${selectedFilter.label}: ${filterPresetDescription(selectedFilter)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Gölge & Kırışıklık Temizle",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "Kağıt kat izlerini ve kenar gölgelerini dengeler",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = cleanShadows,
                    onCheckedChange = { cleanShadows = it },
                    modifier = Modifier.testTag("batch_filter_shadow_switch")
                )
            }

            if (supportsShadowStrengthTuning(selectedFilter, cleanShadows)) {
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Gölge Giderme Gücü", style = MaterialTheme.typography.labelMedium)
                        Text(
                            "%${(shadowStrength * 100).toInt()}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Slider(
                        value = shadowStrength,
                        onValueChange = { shadowStrength = it },
                        valueRange = 0.25f..1f,
                        modifier = Modifier.testTag("batch_filter_shadow_slider")
                    )
                }
            }

            if (supportsThresholdTuning(selectedFilter)) {
                val biasPct = (thresholdBias * 100f).toInt()
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Eşik Hassasiyeti", style = MaterialTheme.typography.labelMedium)
                        Text(
                            if (biasPct >= 0) "+%$biasPct" else "-%${-biasPct}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Slider(
                        value = thresholdBias,
                        onValueChange = { thresholdBias = it },
                        valueRange = -0.25f..0.25f,
                        modifier = Modifier.testTag("batch_filter_threshold_slider")
                    )
                }
            }

            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Parlaklık", style = MaterialTheme.typography.labelMedium)
                    Text(
                        "${(brightness * 100).toInt()}%",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Slider(
                    value = brightness,
                    onValueChange = { brightness = it },
                    valueRange = -0.35f..0.35f,
                    modifier = Modifier.testTag("batch_filter_brightness_slider")
                )
            }

            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Kontrast", style = MaterialTheme.typography.labelMedium)
                    Text(
                        "${(contrast * 100).toInt()}%",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Slider(
                    value = contrast,
                    onValueChange = { contrast = it },
                    valueRange = 0.7f..1.5f,
                    modifier = Modifier.testTag("batch_filter_contrast_slider")
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f)
                ) {
                    Text("İptal")
                }
                val targetPageId = if (pageCount > 1 && !applyToAllPages && currentPage != null) {
                    currentPage.id
                } else {
                    null
                }
                Button(
                    onClick = {
                        onApply(
                            selectedFilter,
                            brightness,
                            contrast,
                            cleanShadows,
                            shadowStrength,
                            thresholdBias,
                            targetPageId
                        )
                    },
                    modifier = Modifier
                        .weight(1.4f)
                        .height(48.dp)
                        .testTag("batch_filter_apply_button")
                ) {
                    Text(
                        text = if (targetPageId != null || pageCount == 1) {
                            "Bu Sayfaya Uygula"
                        } else {
                            "$pageCount Sayfaya Uygula"
                        }
                    )
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
internal fun OfficialStampBottomSheet(
    page: PageEntity,
    onApply: (
        stampText: String,
        includeDate: Boolean,
        customDateText: String,
        colorArgb: Int,
        centerNormX: Float,
        centerNormY: Float,
        scaleFraction: Float,
        rotationDegrees: Float
    ) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val readablePath by produceState<String?>(initialValue = null, page.processedPath) {
        value = withContext(Dispatchers.IO) {
            VaultSecurityManager.resolveReadablePath(context, page.processedPath)
        }
    }

    val todayFormatted = remember {
        SimpleDateFormat("dd.MM.yyyy", Locale.forLanguageTag("tr-TR")).format(Date())
    }
    var selectedPreset by remember { mutableStateOf<OfficialStampPreset?>(OfficialStampPreset.APPROVED) }
    var stampText by remember { mutableStateOf(OfficialStampPreset.APPROVED.label) }
    var includeDate by remember { mutableStateOf(true) }
    var customDate by remember { mutableStateOf(todayFormatted) }
    var selectedColorArgb by remember { mutableStateOf(OfficialStampPreset.APPROVED.colorArgb) }
    var centerX by remember { mutableFloatStateOf(0.70f) }
    var centerY by remember { mutableFloatStateOf(0.80f) }
    var scaleFrac by remember { mutableFloatStateOf(0.36f) }
    var rotationDeg by remember { mutableFloatStateOf(-14f) }

    val colorChoices = listOf(
        0xFF0F766E.toInt() to "Zümrüt",
        0xFFDC2626.toInt() to "Kırmızı",
        0xFF1D4ED8.toInt() to "Lacivert",
        0xFF15803D.toInt() to "Yeşil",
        0xFFD97706.toInt() to "Kehribar",
        0xFF334155.toInt() to "Antrasit"
    )

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Verified,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "Resmi Damga & Tarih Ekle",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
            }

            // Interactive Page Placement Preview
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(220.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(14.dp))
                    .pointerInput(Unit) {
                        detectTapGestures { offset ->
                            centerX = (offset.x / size.width.coerceAtLeast(1)).coerceIn(0.14f, 0.86f)
                            centerY = (offset.y / size.height.coerceAtLeast(1)).coerceIn(0.12f, 0.88f)
                        }
                    }
                    .testTag("official_stamp_preview_box")
            ) {
                if (readablePath != null) {
                    AsyncImage(
                        model = File(readablePath!!),
                        contentDescription = "Damga önizleme sayfası",
                        contentScale = ContentScale.FillBounds,
                        modifier = Modifier.fillMaxSize()
                    )
                }

                BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                    val boxW = maxWidth
                    val boxH = maxHeight
                    val stampColor = Color(selectedColorArgb)
                    val stampLabel = stampText.trim().ifBlank { "ONAYLANDI" }.uppercase(Locale.forLanguageTag("tr-TR"))
                    val xOffset = (boxW * centerX) - (boxW * (scaleFrac * 0.5f))
                    val yOffset = (boxH * centerY) - 24.dp

                    Surface(
                        color = stampColor.copy(alpha = 0.12f),
                        border = BorderStroke(2.dp, stampColor),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .padding(
                                start = xOffset.coerceIn(4.dp, (boxW - 110.dp).coerceAtLeast(4.dp)),
                                top = yOffset.coerceIn(4.dp, (boxH - 54.dp).coerceAtLeast(4.dp))
                            )
                            .rotate(rotationDeg)
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = stampLabel,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = stampColor,
                                maxLines = 1
                            )
                            if (includeDate && customDate.isNotBlank()) {
                                Text(
                                    text = customDate.trim(),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = stampColor,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }

                Surface(
                    color = Color.Black.copy(alpha = 0.58f),
                    shape = RoundedCornerShape(999.dp),
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(8.dp)
                ) {
                    Text(
                        text = "Konumu seçmek için sayfa üzerine dokunun",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                OfficialStampPreset.entries.forEach { preset ->
                    FilterChip(
                        selected = selectedPreset == preset && stampText.equals(preset.label, ignoreCase = true),
                        onClick = {
                            selectedPreset = preset
                            stampText = preset.label
                            selectedColorArgb = preset.colorArgb
                        },
                        label = { Text(preset.label, style = MaterialTheme.typography.labelSmall) },
                        modifier = Modifier.testTag("stamp_preset_${preset.name.lowercase()}")
                    )
                }
            }

            OutlinedTextField(
                value = stampText,
                onValueChange = {
                    stampText = it.take(24)
                    selectedPreset = null
                },
                label = { Text("Damga Metni") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("official_stamp_text_input")
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Switch(
                        checked = includeDate,
                        onCheckedChange = { includeDate = it },
                        modifier = Modifier.testTag("official_stamp_date_switch")
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Tarih ekle", style = MaterialTheme.typography.titleSmall)
                }
                if (includeDate) {
                    OutlinedTextField(
                        value = customDate,
                        onValueChange = { customDate = it.take(16) },
                        label = { Text("Tarih") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1.1f)
                            .testTag("official_stamp_date_input")
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Mürekkep Rengi", style = MaterialTheme.typography.labelMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    colorChoices.forEach { (argb, name) ->
                        val isSelected = selectedColorArgb == argb
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .clickable { selectedColorArgb = argb }
                                .testTag("stamp_color_$name"),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(if (isSelected) 30.dp else 24.dp)
                                    .clip(CircleShape)
                                    .background(Color(argb))
                                    .border(
                                        width = if (isSelected) 2.5.dp else 1.dp,
                                        color = if (isSelected) MaterialTheme.colorScheme.onSurface else Color.White,
                                        shape = CircleShape
                                    )
                            )
                        }
                    }
                }
            }

            Column {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Boyut", style = MaterialTheme.typography.labelMedium)
                    Text("${(scaleFrac * 100).toInt()}%", style = MaterialTheme.typography.labelMedium)
                }
                Slider(
                    value = scaleFrac,
                    onValueChange = { scaleFrac = it },
                    valueRange = 0.22f..0.55f
                )
            }

            Column {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Eğim", style = MaterialTheme.typography.labelMedium)
                    Text("${rotationDeg.toInt()}°", style = MaterialTheme.typography.labelMedium)
                }
                Slider(
                    value = rotationDeg,
                    onValueChange = { rotationDeg = it },
                    valueRange = -25f..25f
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f)
                ) {
                    Text("İptal")
                }
                Button(
                    onClick = {
                        onApply(
                            stampText,
                            includeDate,
                            customDate,
                            selectedColorArgb,
                            centerX,
                            centerY,
                            scaleFrac,
                            rotationDeg
                        )
                    },
                    enabled = stampText.isNotBlank(),
                    modifier = Modifier
                        .weight(1.5f)
                        .height(48.dp)
                        .testTag("official_stamp_apply_button")
                ) {
                    Text("Damgayı Uygula")
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
        }
    }
}

@Composable
internal fun AuditReadinessChip(label: String, isReady: Boolean) {
    val tint = if (isReady) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.tertiary
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = tint.copy(alpha = 0.11f),
        border = BorderStroke(1.dp, tint.copy(alpha = 0.25f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                imageVector = if (isReady) Icons.Rounded.CheckCircle else Icons.Rounded.ErrorOutline,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = if (isReady) "$label: Tamam" else "$label: Eksik",
                style = MaterialTheme.typography.labelSmall,
                color = tint,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}
