package com.example.ui.screens

import android.content.ClipData
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.GppMaybe
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import coil.compose.AsyncImage
import com.example.core.safeCopyPlainText
import com.example.core.safeLaunchActivityResult
import com.example.scanner.AnomalySeverity
import com.example.scanner.DocumentAnomalyFinding
import com.example.ui.components.AnomalySeverityDistributionBar
import com.example.ui.components.computeAnomalySeverityCounts
import com.example.ui.components.filterAnomalyFindings
import com.example.ui.components.formatAnomalyAuditAsMarkdown
import com.example.viewmodel.AnomalyAuditUiState
import java.io.File

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AnomalyAuditScreen(
    state: AnomalyAuditUiState,
    onBack: () -> Unit,
    onSelectGalleryImage: (Uri) -> Unit,
    onExtraTextChange: (String) -> Unit,
    onRunScan: () -> Unit,
    onBuildReportText: () -> String,
    onShareReportTxt: () -> Unit,
    onSaveFindingsToChecklist: () -> Unit,
    onNotifyCopied: () -> Unit,
    onToggleReviewed: (String) -> Unit = {},
    onGenerateDisputeLetter: () -> Unit = {},
    onDisputeLetterChange: (String) -> Unit = {},
    onSharePdf: () -> Unit = {},
    onSavePdfToUri: (Uri) -> Unit = {},
    onNotifyDisputeCopied: () -> Unit = onNotifyCopied
) {
    BackHandler { onBack() }

    val context = LocalContext.current
    val clipboard = LocalClipboard.current
    val clipboardScope = rememberCoroutineScope()
    val accent = MaterialTheme.colorScheme.secondary
    var selectedSeverityFilter by remember(state.result) { mutableStateOf<AnomalySeverity?>(null) }
    var selectedReviewFilter by remember(state.result) { mutableStateOf(0) } // 0=All, 1=Open, 2=Reviewed
    var findingSearchQuery by remember(state.result) { mutableStateOf("") }

    val pickImageLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) onSelectGalleryImage(uri)
    }

    val savePdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri ->
        if (uri != null) onSavePdfToUri(uri)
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
                        modifier = Modifier.testTag("anomaly_back_button")
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Geri")
                    }
                },
                title = {
                    Column {
                        Text(
                            text = "Gizli Ücret & Anomali Tara",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = state.documentTitle.ifBlank { "Fatura, ekstre ve sözleşme denetimi" },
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
                                launcher = pickImageLauncher,
                                input = PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                                source = "Anomali Görsel Seçimi",
                                fallbackMessage = "Fotoğraf seçici açılamadı."
                            )
                        },
                        enabled = !state.isLoading,
                        modifier = Modifier.testTag("anomaly_pick_image_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PhotoLibrary,
                            contentDescription = "Galeriden belge görseli seç",
                            tint = accent
                        )
                    }
                }
            )
        },
        bottomBar = {
            val res = state.result
            if (res != null && res.hasContent) {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shadowElevation = 6.dp,
                    tonalElevation = 2.dp
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = {
                                val text = onBuildReportText()
                                if (text.isNotBlank()) {
                                    clipboardScope.launch {
                                        safeCopyPlainText(context, clipboard, "Denetim raporu", text, "Anomali Rapor Kopyalama")
                                    }
                                    onNotifyCopied()
                                }
                            },
                            modifier = Modifier.testTag("anomaly_copy_report_button")
                        ) {
                            Icon(Icons.Rounded.ContentCopy, contentDescription = "Raporu kopyala")
                        }
                        IconButton(
                            onClick = onShareReportTxt,
                            modifier = Modifier.testTag("anomaly_share_report_button")
                        ) {
                            Icon(Icons.Rounded.Share, contentDescription = "TXT raporu paylaş")
                        }
                        OutlinedButton(
                            onClick = {
                                val baseName = state.documentTitle.ifBlank { "Denetim_Raporu" }
                                    .replace(Regex("[^a-zA-Z0-9çğıöşüÇĞİÖŞÜ_-]"), "_")
                                    .take(28)
                                safeLaunchActivityResult(
                                    context = context,
                                    launcher = savePdfLauncher,
                                    input = "${baseName}_Kanitli_Rapor.pdf",
                                    source = "Anomali PDF Kaydetme",
                                    fallbackMessage = "PDF kaydetme penceresi açılamadı."
                                )
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("anomaly_save_pdf_button")
                        ) {
                            Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("PDF Kaydet", maxLines = 1)
                        }
                        Button(
                            onClick = onSharePdf,
                            colors = ButtonDefaults.buttonColors(containerColor = accent),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1.1f)
                                .height(48.dp)
                                .testTag("anomaly_share_pdf_button")
                        ) {
                            Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Kanıtlı PDF", maxLines = 1)
                        }
                    }
                }
            }
        }
    ) { padding ->
        val visibleFindings = remember(
            state.result?.findings,
            state.reviewedFindingIds,
            selectedSeverityFilter,
            selectedReviewFilter,
            findingSearchQuery
        ) {
            val all = state.result?.findings.orEmpty()
            if (all.isEmpty()) emptyList()
            else filterAnomalyFindings(
                findings = all,
                reviewedIds = state.reviewedFindingIds,
                selectedSeverity = selectedSeverityFilter,
                reviewFilter = selectedReviewFilter,
                query = findingSearchQuery
            )
        }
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
                        val previewPath = state.sourcePreviewPath
                        if (!previewPath.isNullOrBlank()) {
                            AsyncImage(
                                model = File(previewPath),
                                contentDescription = "Denetlenen belge önizlemesi",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(148.dp)
                                    .clip(RoundedCornerShape(12.dp))
                            )
                        } else {
                            Surface(
                                onClick = {
                                    safeLaunchActivityResult(
                                        context = context,
                                        launcher = pickImageLauncher,
                                        input = PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                                        source = "Anomali Görsel Seçimi",
                                        fallbackMessage = "Fotoğraf seçici açılamadı."
                                    )
                                },
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(112.dp)
                                    .testTag("anomaly_select_image_card")
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxSize(),
                                    verticalArrangement = Arrangement.Center,
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Icon(Icons.AutoMirrored.Rounded.ReceiptLong, contentDescription = null, tint = accent, modifier = Modifier.size(30.dp))
                                    Spacer(Modifier.height(6.dp))
                                    Text(
                                        text = "Fatura, ekstre veya sözleşme fotoğrafı seçin",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = "ya da aşağıya fatura/madde metni yapıştırın",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }

                        OutlinedTextField(
                            value = state.extraText,
                            onValueChange = onExtraTextChange,
                            label = { Text("Ek Metin / OCR İçeriği (İsteğe bağlı)") },
                            placeholder = { Text("Fatura kalemleri, KDV veya sözleşme maddelerini buraya yapıştırabilirsiniz…") },
                            minLines = 3,
                            maxLines = 6,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("anomaly_extra_text_input")
                        )

                        Button(
                            onClick = onRunScan,
                            enabled = !state.isLoading && (!state.sourcePreviewPath.isNullOrBlank() || state.extraText.isNotBlank()),
                            colors = ButtonDefaults.buttonColors(containerColor = accent),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("anomaly_run_scan_button")
                        ) {
                            if (state.isLoading) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp,
                                    color = Color.White
                                )
                            } else {
                                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                            }
                            Spacer(Modifier.width(8.dp))
                            Text(if (state.isLoading) "Gizli Ücret & Matematik Taranıyor…" else "Gizli Ücret ve Anomali Tara")
                        }
                    }
                }
            }

            state.errorMessage?.let { err ->
                item {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.errorContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(Icons.Rounded.ErrorOutline, contentDescription = null, tint = MaterialTheme.colorScheme.onErrorContainer)
                                Text(
                                    text = err,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End
                            ) {
                                OutlinedButton(
                                    onClick = onRunScan,
                                    enabled = !state.isLoading,
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("anomaly_retry_button")
                                ) {
                                    Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Tekrar Tara")
                                }
                            }
                        }
                    }
                }
            }

            val res = state.result
            if (res != null && res.hasContent) {
                item {
                    val scoreColor = when {
                        res.trustScore >= 80 -> MaterialTheme.colorScheme.tertiary
                        res.trustScore >= 55 -> MaterialTheme.colorScheme.secondary
                        else -> MaterialTheme.colorScheme.error
                    }
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = scoreColor.copy(alpha = 0.08f)),
                        border = BorderStroke(1.dp, scoreColor.copy(alpha = 0.30f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("anomaly_trust_summary_card")
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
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
                                    Icon(Icons.Rounded.GppMaybe, contentDescription = null, tint = scoreColor)
                                    Column {
                                        Text(
                                            text = res.documentKind.ifBlank { "Denetim Özeti" },
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = "${res.findings.size} bulgu tespit edildi",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = scoreColor.copy(alpha = 0.16f)
                                ) {
                                    Text(
                                        text = "Güven ${res.trustScore}/100",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = scoreColor,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                    )
                                }
                            }

                            LinearProgressIndicator(
                                progress = { (res.trustScore / 100f).coerceIn(0f, 1f) },
                                color = scoreColor,
                                trackColor = scoreColor.copy(alpha = 0.18f),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(7.dp)
                                    .clip(RoundedCornerShape(4.dp))
                            )

                            if (res.totalSuspiciousAmount.isNotBlank()) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f),
                                    border = BorderStroke(1.dp, scoreColor.copy(alpha = 0.25f))
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 10.dp, vertical = 8.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "Toplam Şüpheli / Ek Tutar Etkisi",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            text = res.totalSuspiciousAmount,
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold,
                                            color = scoreColor
                                        )
                                    }
                                }
                            }

                            if (res.verdictSummary.isNotBlank()) {
                                Text(
                                    text = res.verdictSummary,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }

                if (res.findings.isNotEmpty()) {
                    val reviewedCount = res.findings.count { it.id in state.reviewedFindingIds }
                    val openCount = res.findings.size - reviewedCount
                    val severityCounts = computeAnomalySeverityCounts(res.findings)

                    item(key = "review_progress_and_filters") {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            AnomalySeverityDistributionBar(
                                counts = severityCounts,
                                onCopyMarkdown = {
                                    val md = formatAnomalyAuditAsMarkdown(
                                        documentTitle = state.documentTitle,
                                        verdictSummary = res.verdictSummary,
                                        findings = res.findings,
                                        reviewedIds = state.reviewedFindingIds
                                    )
                                    clipboardScope.launch {
                                        safeCopyPlainText(
                                            context = context,
                                            clipboard = clipboard,
                                            label = "Denetim Listesi (Markdown)",
                                            text = md,
                                            source = "Anomali Markdown Kopyalama"
                                        )
                                    }
                                }
                            )
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.fillMaxWidth()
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
                                            text = "İnceleme İlerlemesi",
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Text(
                                            text = "$reviewedCount / ${res.findings.size} kontrol edildi",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = if (reviewedCount == res.findings.size) MaterialTheme.colorScheme.tertiary else accent
                                        )
                                    }
                                    LinearProgressIndicator(
                                        progress = {
                                            if (res.findings.isEmpty()) 0f
                                            else reviewedCount.toFloat() / res.findings.size.toFloat()
                                        },
                                        color = MaterialTheme.colorScheme.tertiary,
                                        trackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(6.dp)
                                            .clip(RoundedCornerShape(3.dp))
                                    )
                                    if (state.documentId != null) {
                                        OutlinedButton(
                                            onClick = onSaveFindingsToChecklist,
                                            shape = RoundedCornerShape(10.dp),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(48.dp)
                                                .testTag("anomaly_save_checklist_button")
                                        ) {
                                            Icon(Icons.Rounded.Checklist, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text("Bulguları Belge Görev Listesine Ekle")
                                        }
                                    }
                                }
                            }

                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                FilterChip(
                                    selected = selectedSeverityFilter == null,
                                    onClick = { selectedSeverityFilter = null },
                                    label = { Text("Tümü (${res.findings.size})") },
                                    modifier = Modifier.testTag("anomaly_filter_all")
                                )
                                AnomalySeverity.entries.forEach { sev ->
                                    val count = res.findings.count { it.severity == sev }
                                    if (count > 0) {
                                        FilterChip(
                                            selected = selectedSeverityFilter == sev,
                                            onClick = {
                                                selectedSeverityFilter = if (selectedSeverityFilter == sev) null else sev
                                            },
                                            label = { Text("${sev.label} ($count)") },
                                            modifier = Modifier.testTag("anomaly_filter_${sev.key.lowercase()}")
                                        )
                                    }
                                }
                            }

                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                FilterChip(
                                    selected = selectedReviewFilter == 0,
                                    onClick = { selectedReviewFilter = 0 },
                                    label = { Text("Tüm Durumlar") },
                                    modifier = Modifier.testTag("anomaly_status_all")
                                )
                                FilterChip(
                                    selected = selectedReviewFilter == 1,
                                    onClick = { selectedReviewFilter = if (selectedReviewFilter == 1) 0 else 1 },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Rounded.RadioButtonUnchecked,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    },
                                    label = { Text("Yalnızca İncelenmeyen ($openCount)") },
                                    modifier = Modifier.testTag("anomaly_status_open")
                                )
                                FilterChip(
                                    selected = selectedReviewFilter == 2,
                                    onClick = { selectedReviewFilter = if (selectedReviewFilter == 2) 0 else 2 },
                                    label = { Text("Kontrol Edildi ($reviewedCount)") },
                                    modifier = Modifier.testTag("anomaly_status_reviewed")
                                )
                            }

                            OutlinedTextField(
                                value = findingSearchQuery,
                                onValueChange = { findingSearchQuery = it },
                                placeholder = { Text("Bulgu, kategori, tutar veya alıntı ara…") },
                                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                                trailingIcon = {
                                    if (findingSearchQuery.isNotEmpty()) {
                                        IconButton(
                                            onClick = { findingSearchQuery = "" },
                                            modifier = Modifier.testTag("anomaly_search_clear_button")
                                        ) {
                                            Icon(Icons.Rounded.Close, contentDescription = "Aramayı temizle")
                                        }
                                    }
                                },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("anomaly_search_input")
                            )
                        }
                    }

                    if (visibleFindings.isEmpty()) {
                        item(key = "empty_filtered_findings") {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "Seçilen filtreye uyan bulgu bulunmuyor.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(16.dp)
                                )
                            }
                        }
                    } else {
                        items(visibleFindings, key = { it.id }) { finding ->
                            AnomalyFindingCard(
                                finding = finding,
                                isReviewed = finding.id in state.reviewedFindingIds,
                                onToggleReviewed = { onToggleReviewed(finding.id) }
                            )
                        }
                    }

                    // Objection / Dispute Letter section included in evidence-backed PDF
                    item(key = "dispute_letter_card") {
                        Card(
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Icon(Icons.Rounded.Description, contentDescription = null, tint = accent)
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "İtiraz ve Düzeltme Dilekçesi",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = "Bulguları kanıtlı resmi itiraz metnine çevirin; PDF raporuna ek olarak dahil edilir",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Button(
                                        onClick = onGenerateDisputeLetter,
                                        enabled = !state.isGeneratingDispute,
                                        colors = ButtonDefaults.buttonColors(containerColor = accent),
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .testTag("anomaly_generate_dispute_button")
                                    ) {
                                        if (state.isGeneratingDispute) {
                                            CircularProgressIndicator(
                                                modifier = Modifier.size(18.dp),
                                                strokeWidth = 2.dp,
                                                color = Color.White
                                            )
                                            Spacer(Modifier.width(8.dp))
                                            Text("Hazırlanıyor…")
                                        } else {
                                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.width(8.dp))
                                            Text(
                                                if (state.disputeLetterText.isBlank()) "İtiraz Metni Üret"
                                                else "Yeniden Üret"
                                            )
                                        }
                                    }
                                    if (state.disputeLetterText.isNotBlank()) {
                                        OutlinedButton(
                                            onClick = {
                                                clipboardScope.launch {
                                                    safeCopyPlainText(context, clipboard, "İtiraz metni", state.disputeLetterText, "İtiraz Metni Kopyalama")
                                                }
                                                onNotifyDisputeCopied()
                                            },
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier
                                                .height(48.dp)
                                                .testTag("anomaly_copy_dispute_button")
                                        ) {
                                            Icon(Icons.Rounded.ContentCopy, contentDescription = "İtiraz metnini kopyala", modifier = Modifier.size(18.dp))
                                        }
                                    }
                                }

                                state.disputeError?.let { dErr ->
                                    Text(
                                        text = dErr,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.error
                                    )
                                }

                                if (state.disputeLetterText.isNotBlank()) {
                                    OutlinedTextField(
                                        value = state.disputeLetterText,
                                        onValueChange = onDisputeLetterChange,
                                        label = { Text("İtiraz Metni (Düzenlenebilir)") },
                                        minLines = 6,
                                        maxLines = 14,
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("anomaly_dispute_input")
                                    )
                                }
                            }
                        }
                    }
                }

                if (res.verifiedCleanPoints.isNotEmpty()) {
                    item {
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.55f)),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.35f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(Icons.Rounded.VerifiedUser, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary)
                                    Text(
                                        text = "Doğrulanmış Temiz Kalemler",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onTertiaryContainer
                                    )
                                }
                                res.verifiedCleanPoints.forEach { pt ->
                                    Text(
                                        text = "• $pt",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurface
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
private fun AnomalyFindingCard(
    finding: DocumentAnomalyFinding,
    isReviewed: Boolean,
    onToggleReviewed: () -> Unit
) {
    val greenAccent = MaterialTheme.colorScheme.tertiary
    val sevColor = if (isReviewed) greenAccent else Color(finding.severity.colorArgb)
    val sevIcon = when {
        isReviewed -> Icons.Rounded.CheckCircle
        finding.severity == AnomalySeverity.HIGH -> Icons.Rounded.ErrorOutline
        finding.severity == AnomalySeverity.MEDIUM -> Icons.Rounded.WarningAmber
        else -> Icons.Rounded.Info
    }

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isReviewed) greenAccent.copy(alpha = 0.06f) else MaterialTheme.colorScheme.surface
        ),
        border = BorderStroke(1.dp, sevColor.copy(alpha = 0.35f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("anomaly_finding_${finding.id}")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(sevIcon, contentDescription = finding.severity.label, tint = sevColor, modifier = Modifier.size(20.dp))
                    Text(
                        text = finding.title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                }
                Spacer(Modifier.width(8.dp))
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = Color(finding.severity.colorArgb).copy(alpha = 0.14f)
                ) {
                    Text(
                        text = finding.severity.label,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = Color(finding.severity.colorArgb),
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow
                ) {
                    Text(
                        text = finding.category.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
                if (finding.amountOrImpact.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = sevColor.copy(alpha = 0.10f)
                    ) {
                        Text(
                            text = finding.amountOrImpact,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = sevColor,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            if (finding.explanation.isNotBlank()) {
                Text(
                    text = finding.explanation,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            if (finding.evidenceQuote.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Text(
                        text = "\"${finding.evidenceQuote}\"",
                        style = MaterialTheme.typography.bodySmall,
                        fontStyle = FontStyle.Italic,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 8.dp)
                    )
                }
            }

            if (finding.actionAdvice.isNotBlank()) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                Text(
                    text = "Önerilen Adım: ${finding.actionAdvice}",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            Surface(
                onClick = onToggleReviewed,
                shape = RoundedCornerShape(10.dp),
                color = if (isReviewed) greenAccent.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, if (isReviewed) greenAccent else MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("anomaly_check_${finding.id}")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = if (isReviewed) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                        contentDescription = null,
                        tint = if (isReviewed) greenAccent else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = if (isReviewed) "Kontrol edildi" else "Kontrol edildi olarak işaretle",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = if (isReviewed) FontWeight.Bold else FontWeight.Medium,
                        color = if (isReviewed) greenAccent else MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}
