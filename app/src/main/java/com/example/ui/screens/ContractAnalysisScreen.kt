package com.example.ui.screens

import android.content.ClipData
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.CompareArrows
import androidx.compose.material.icons.rounded.AlarmAdd
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.MailOutline
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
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
import androidx.compose.material3.TextButton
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
import com.example.scanner.AiContractClause
import com.example.scanner.AiContractRevisionDraft
import com.example.scanner.ContractClauseSeverity
import com.example.scanner.ContractRiskLevel
import com.example.ui.components.ContractClauseFilter
import com.example.ui.components.ContractRiskDistributionBar
import com.example.ui.components.computeContractSeverityCounts
import com.example.ui.components.filterContractClauses
import com.example.ui.components.formatContractClausesForCopy
import com.example.ui.components.formatContractReviewAsMarkdown
import com.example.ui.components.formatHighRiskClausesForCopy
import com.example.viewmodel.ContractAnalyzeUiState
import com.example.core.safeLaunchActivityResult
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ContractAnalysisScreen(
    state: ContractAnalyzeUiState,
    onBack: () -> Unit,
    onPickImageUri: (Uri) -> Unit,
    onRetry: () -> Unit = {},
    onBuildReportText: () -> String,
    onShareReport: () -> Unit,
    onNotifyCopied: () -> Unit,
    onOpenCompare: () -> Unit = {},
    onReviseClause: (Int, AiContractClause) -> Unit = { _, _ -> },
    onGenerateNegotiationReply: () -> Unit = {},
    onNegotiationReplyChange: (String) -> Unit = {},
    onShareNegotiationReply: () -> Unit = {},
    onCreateAutoReminder: () -> Unit = {},
    onExportPdf: () -> Unit = {}
) {
    val context = LocalContext.current
    val clipboard = LocalClipboard.current
    val clipboardScope = rememberCoroutineScope()
    var checkedQuestions by remember(state.analysis) { mutableStateOf(setOf<Int>()) }
    var reviewedClauseIndices by remember(state.analysis) { mutableStateOf(setOf<Int>()) }
    var onlyUnreviewedClauses by remember(state.analysis) { mutableStateOf(false) }
    var clauseFilter by remember(state.analysis) { mutableStateOf(ContractClauseFilter.ALL) }
    var clauseSearchQuery by remember(state.analysis) { mutableStateOf("") }
    val allClauses = state.analysis?.riskyClauses.orEmpty()
    val severityCounts = remember(allClauses) {
        computeContractSeverityCounts(allClauses)
    }
    val filteredClauses = remember(allClauses, clauseFilter, clauseSearchQuery, onlyUnreviewedClauses, reviewedClauseIndices) {
        val base = filterContractClauses(allClauses, clauseFilter, clauseSearchQuery)
        if (onlyUnreviewedClauses) base.filter { it.originalIndex !in reviewedClauseIndices } else base
    }

    val pickMediaLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) onPickImageUri(uri)
    }

    BackHandler { onBack() }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "Sözleşme Risk Analizi",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = state.documentTitle.ifBlank { "Riskli madde ve revizyon incelemesi" },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("contract_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Geri"
                        )
                    }
                },
                actions = {
                    if (state.analysis != null) {
                        IconButton(
                            onClick = onExportPdf,
                            modifier = Modifier.testTag("contract_export_pdf_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PictureAsPdf,
                                contentDescription = "Sözleşme risk ve revize PDF raporu",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                    IconButton(
                        onClick = onOpenCompare,
                        modifier = Modifier.testTag("contract_open_compare_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.CompareArrows,
                            contentDescription = "İki sürümü karşılaştır",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                    IconButton(
                        onClick = {
                            safeLaunchActivityResult(
                                context = context,
                                launcher = pickMediaLauncher,
                                input = PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                                source = "Sözleşme Analizi Görsel Seç"
                            )
                        },
                        enabled = !state.isLoading,
                        modifier = Modifier.testTag("contract_pick_image_action")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PhotoLibrary,
                            contentDescription = "Sözleşme görseli seç",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        },
        bottomBar = {
            if (state.analysis != null) {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shadowElevation = 6.dp,
                    tonalElevation = 2.dp
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedButton(
                            onClick = {
                                val report = onBuildReportText()
                                if (report.isNotBlank()) {
                                    clipboardScope.launch {
                                        safeCopyPlainText(context, clipboard, "Sözleşme raporu", report, "Sözleşme Rapor Kopyalama")
                                    }
                                    onNotifyCopied()
                                }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("contract_copy_report_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ContentCopy,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Kopyala")
                        }
                        Button(
                            onClick = onShareReport,
                            modifier = Modifier
                                .weight(1.2f)
                                .height(48.dp)
                                .testTag("contract_share_report_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Share,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Raporu Paylaş")
                        }
                    }
                }
            }
        }
    ) { padding ->
        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .background(MaterialTheme.colorScheme.background)
        ) {
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        val previewPath = state.sourcePreviewPath
                        if (!previewPath.isNullOrBlank()) {
                            AsyncImage(
                                model = File(previewPath),
                                contentDescription = "İncelenen sözleşme sayfası",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(144.dp)
                                    .clip(RoundedCornerShape(12.dp))
                            )
                        } else {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(126.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.padding(horizontal = 16.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Gavel,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(36.dp)
                                    )
                                    Text(
                                        text = "Sözleşme veya taahhütname görseli seçin",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = "Riskleri tarayın ve her madde için yapay zekayla revizyon taslağı üretin",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }

                        Button(
                            onClick = {
                                safeLaunchActivityResult(
                                    context = context,
                                    launcher = pickMediaLauncher,
                                    input = PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                                    source = "Sözleşme Analizi Görsel Değiştir"
                                )
                            },
                            enabled = !state.isLoading,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("contract_pick_image_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PhotoLibrary,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(if (previewPath == null) "Galeriden Sözleşme Seç" else "Başka Görsel İncele")
                        }
                    }
                }
            }

            if (state.isLoading) {
                item {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(22.dp),
                                strokeWidth = 2.5.dp
                            )
                            Column {
                                Text(
                                    text = "Sözleşme maddeleri inceleniyor…",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                Text(
                                    text = "Cezai şart, fesih koşulları ve yükümlülükler taranıyor.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                                )
                            }
                        }
                    }
                }
            }

            if (!state.errorMessage.isNullOrBlank()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.errorContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ErrorOutline,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onErrorContainer
                            )
                            Text(
                                text = state.errorMessage,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.weight(1f)
                            )
                            if (!state.isLoading && (state.sourcePreviewPath != null || state.documentId != null)) {
                                TextButton(
                                    onClick = onRetry,
                                    modifier = Modifier.testTag("contract_retry_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Refresh,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Tekrar Dene", fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                    }
                }
            }

            val analysis = state.analysis
            if (analysis != null) {
                // Overall Risk Overview Card
                item {
                    val (riskColor, riskBg) = when (analysis.overallRisk) {
                        ContractRiskLevel.LOW -> MaterialTheme.colorScheme.primary to MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                        ContractRiskLevel.MEDIUM -> MaterialTheme.colorScheme.tertiary to MaterialTheme.colorScheme.tertiary.copy(alpha = 0.14f)
                        ContractRiskLevel.HIGH -> MaterialTheme.colorScheme.error to MaterialTheme.colorScheme.error.copy(alpha = 0.14f)
                    }
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, riskColor.copy(alpha = 0.4f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("contract_overview_card")
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    color = riskBg,
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            imageVector = when (analysis.overallRisk) {
                                                ContractRiskLevel.LOW -> Icons.Rounded.VerifiedUser
                                                ContractRiskLevel.MEDIUM -> Icons.Rounded.WarningAmber
                                                ContractRiskLevel.HIGH -> Icons.Rounded.ErrorOutline
                                            },
                                            contentDescription = null,
                                            tint = riskColor,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(
                                            text = "${analysis.overallRisk.label} (${analysis.riskScore}/100)",
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold,
                                            color = riskColor
                                        )
                                    }
                                }
                                Surface(
                                    color = MaterialTheme.colorScheme.secondaryContainer,
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Text(
                                        text = analysis.contractType,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }

                            LinearProgressIndicator(
                                progress = { (analysis.riskScore / 100f).coerceIn(0f, 1f) },
                                color = riskColor,
                                trackColor = riskColor.copy(alpha = 0.16f),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(7.dp)
                                    .clip(RoundedCornerShape(999.dp))
                            )

                            if (analysis.summary.isNotBlank()) {
                                Text(
                                    text = analysis.summary,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }

                            Text(
                                text = "Not: Bu yapay zeka incelemesi ön bilgilendirme amaçlıdır, resmi hukuki danışmanlık yerine geçmez.",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            OutlinedButton(
                                onClick = onCreateAutoReminder,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("contract_auto_reminder_button")
                            ) {
                                Icon(Icons.Rounded.AlarmAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Kritik Tarihleri Hatırlatıcı Yap")
                            }
                        }
                    }
                }

                // Risky Clauses Section with Risk Filters, Search, High-Risk Copy & Per-Clause AI Revision
                if (analysis.riskyClauses.isNotEmpty()) {
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.AutoAwesome,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = "Dikkat Çeken Maddeler (${filteredClauses.size}/${analysis.riskyClauses.size})",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                if (severityCounts.critical > 0) {
                                    TextButton(
                                        onClick = {
                                            val text = formatHighRiskClausesForCopy(
                                                documentTitle = state.documentTitle,
                                                clauses = analysis.riskyClauses
                                            )
                                            if (text.isNotBlank()) {
                                                clipboardScope.launch {
                                                    safeCopyPlainText(
                                                        context = context,
                                                        clipboard = clipboard,
                                                        label = "Kritik riskli maddeler",
                                                        text = text,
                                                        source = "Sözleşme Kritik Risk Kopyalama",
                                                        onSuccess = onNotifyCopied
                                                    )
                                                }
                                            }
                                        },
                                        modifier = Modifier
                                            .height(48.dp)
                                            .testTag("contract_copy_high_risk_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.ContentCopy,
                                            contentDescription = null,
                                            modifier = Modifier.size(15.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = "Kritik (${severityCounts.critical}) Kopyala",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }
                            }

                            ContractRiskDistributionBar(
                                counts = severityCounts,
                                reviewedCount = reviewedClauseIndices.size,
                                onlyUnreviewedActive = onlyUnreviewedClauses,
                                onToggleOnlyUnreviewed = { onlyUnreviewedClauses = !onlyUnreviewedClauses },
                                onCopyMarkdownChecklist = {
                                    val md = formatContractReviewAsMarkdown(
                                        documentTitle = state.documentTitle,
                                        overallSummary = analysis.summary,
                                        clauses = analysis.riskyClauses,
                                        reviewedIndices = reviewedClauseIndices
                                    )
                                    clipboardScope.launch {
                                        safeCopyPlainText(
                                            context = context,
                                            clipboard = clipboard,
                                            label = "Sözleşme Kontrol Listesi (Markdown)",
                                            text = md,
                                            source = "Sözleşme Markdown Kopyalama",
                                            onSuccess = onNotifyCopied
                                        )
                                    }
                                }
                            )

                            OutlinedTextField(
                                value = clauseSearchQuery,
                                onValueChange = { clauseSearchQuery = it },
                                placeholder = { Text("Madde, özet veya öneride ara…", style = MaterialTheme.typography.bodySmall) },
                                leadingIcon = {
                                    Icon(Icons.Rounded.Search, contentDescription = null, modifier = Modifier.size(18.dp))
                                },
                                trailingIcon = if (clauseSearchQuery.isNotEmpty()) {
                                    {
                                        IconButton(
                                            onClick = { clauseSearchQuery = "" },
                                            modifier = Modifier.testTag("contract_clause_search_clear")
                                        ) {
                                            Icon(Icons.Rounded.Close, contentDescription = "Aramayı temizle")
                                        }
                                    }
                                } else null,
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("contract_clause_search_input")
                            )

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                ContractClauseFilter.entries.forEach { option ->
                                    val count = when (option) {
                                        ContractClauseFilter.ALL -> severityCounts.total
                                        ContractClauseFilter.CRITICAL -> severityCounts.critical
                                        ContractClauseFilter.WARNING -> severityCounts.warning
                                        ContractClauseFilter.INFO -> severityCounts.info
                                    }
                                    FilterChip(
                                        selected = clauseFilter == option,
                                        onClick = { clauseFilter = option },
                                        label = {
                                            Text(
                                                text = "${option.label} ($count)",
                                                style = MaterialTheme.typography.labelSmall
                                            )
                                        },
                                        modifier = Modifier
                                            .height(48.dp)
                                            .testTag("contract_filter_${option.name.lowercase()}")
                                    )
                                }
                                if (filteredClauses.isNotEmpty() && (clauseFilter != ContractClauseFilter.ALL || clauseSearchQuery.isNotBlank())) {
                                    OutlinedButton(
                                        onClick = {
                                            val text = formatContractClausesForCopy(
                                                documentTitle = state.documentTitle,
                                                clauses = filteredClauses.map { it.clause },
                                                heading = "Filtrelenmiş Sözleşme Maddeleri"
                                            )
                                            if (text.isNotBlank()) {
                                                clipboardScope.launch {
                                                    safeCopyPlainText(
                                                        context = context,
                                                        clipboard = clipboard,
                                                        label = "Filtrelenmiş maddeler",
                                                        text = text,
                                                        source = "Sözleşme Filtreli Kopyalama",
                                                        onSuccess = onNotifyCopied
                                                    )
                                                }
                                            }
                                        },
                                        modifier = Modifier
                                            .height(48.dp)
                                            .testTag("contract_copy_filtered_button")
                                    ) {
                                        Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(15.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Görünümü Kopyala", style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                            }
                        }
                    }
                    if (!state.revisionError.isNullOrBlank()) {
                        item {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.errorContainer,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = state.revisionError,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                    modifier = Modifier.padding(12.dp)
                                )
                            }
                        }
                    }
                    if (filteredClauses.isEmpty()) {
                        item {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("contract_clauses_empty_filter")
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "Seçili filtre veya aramaya uygun madde bulunamadı.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.weight(1f)
                                    )
                                    TextButton(
                                        onClick = {
                                            clauseFilter = ContractClauseFilter.ALL
                                            clauseSearchQuery = ""
                                        },
                                        modifier = Modifier.testTag("contract_reset_clause_filters")
                                    ) {
                                        Text("Temizle")
                                    }
                                }
                            }
                        }
                    } else {
                        items(
                            items = filteredClauses,
                            key = { "clause_${it.originalIndex}" }
                        ) { indexed ->
                            val idx = indexed.originalIndex
                            val clause = indexed.clause
                            RiskyClauseCard(
                                index = idx,
                                clause = clause,
                                isReviewed = idx in reviewedClauseIndices,
                                onToggleReviewed = {
                                    reviewedClauseIndices = if (idx in reviewedClauseIndices) {
                                        reviewedClauseIndices - idx
                                    } else {
                                        reviewedClauseIndices + idx
                                    }
                                },
                                revisionDraft = state.revisionDrafts[idx],
                                isRevising = state.revisingClauseIndex == idx,
                                anyRevising = state.revisingClauseIndex != null,
                                onRevise = { onReviseClause(idx, clause) },
                                onCopyText = { text ->
                                    clipboardScope.launch {
                                        safeCopyPlainText(context, clipboard, "Madde revizyonu", text, "Madde Revizyon Kopyalama")
                                    }
                                    onNotifyCopied()
                                }
                            )
                        }
                    }

                    // Full Negotiation Reply Draft Card
                    item {
                        Card(
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.MailOutline,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "Tüm Risklere Yanıt & Müzakere Taslağı",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = "Karşı tarafa gönderilebilecek toplu revizyon e-postası üret",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                FilledTonalButton(
                                    onClick = onGenerateNegotiationReply,
                                    enabled = !state.isGeneratingNegotiationReply,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("contract_generate_full_reply_button")
                                ) {
                                    if (state.isGeneratingNegotiationReply) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(18.dp),
                                            strokeWidth = 2.dp
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text("Yanıt taslağı hazırlanıyor…")
                                    } else {
                                        Icon(
                                            imageVector = Icons.Rounded.AutoAwesome,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = if (state.negotiationReplyText.isNotBlank()) "Taslağı Yeniden Üret" else "Müzakere Taslağı Oluştur",
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }
                                if (state.negotiationReplyText.isNotBlank()) {
                                    OutlinedTextField(
                                        value = state.negotiationReplyText,
                                        onValueChange = onNegotiationReplyChange,
                                        label = { Text("Düzenlenebilir E-posta / Yanıt Metni") },
                                        minLines = 6,
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("contract_negotiation_reply_input")
                                    )
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        OutlinedButton(
                                            onClick = {
                                                clipboardScope.launch {
                                                    safeCopyPlainText(context, clipboard, "Müzakere taslağı", state.negotiationReplyText, "Müzakere Taslağı Kopyalama")
                                                }
                                                onNotifyCopied()
                                            },
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(48.dp)
                                                .testTag("contract_copy_reply_button")
                                        ) {
                                            Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("Kopyala")
                                        }
                                        Button(
                                            onClick = onShareNegotiationReply,
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(48.dp)
                                                .testTag("contract_share_reply_button")
                                        ) {
                                            Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("Paylaş")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Key Obligations
                if (analysis.keyObligations.isNotEmpty()) {
                    item {
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "Temel Yükümlülükler ve Süreler",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                analysis.keyObligations.forEach { ob ->
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.Top
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.CheckCircle,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier
                                                .padding(top = 2.dp)
                                                .size(16.dp)
                                        )
                                        Text(
                                            text = ob,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Questions before signing checklist
                if (analysis.questionsBeforeSigning.isNotEmpty()) {
                    item {
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
                            ),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = "İmzalamadan Önce Kontrol Edin",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                HorizontalDivider(
                                    modifier = Modifier.padding(vertical = 4.dp),
                                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
                                )
                                analysis.questionsBeforeSigning.forEachIndexed { idx, q ->
                                    val checked = idx in checkedQuestions
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Checkbox(
                                            checked = checked,
                                            onCheckedChange = { isChecked ->
                                                checkedQuestions = if (isChecked) {
                                                    checkedQuestions + idx
                                                } else {
                                                    checkedQuestions - idx
                                                }
                                            }
                                        )
                                        Text(
                                            text = q,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                item { Spacer(modifier = Modifier.height(12.dp)) }
            }
        }
    }
}

@Composable
private fun RiskyClauseCard(
    index: Int,
    clause: AiContractClause,
    isReviewed: Boolean,
    onToggleReviewed: () -> Unit,
    revisionDraft: AiContractRevisionDraft?,
    isRevising: Boolean,
    anyRevising: Boolean,
    onRevise: () -> Unit,
    onCopyText: (String) -> Unit
) {
    val (accent, badgeBg) = when (clause.severity) {
        ContractClauseSeverity.CRITICAL -> MaterialTheme.colorScheme.error to MaterialTheme.colorScheme.error.copy(alpha = 0.14f)
        ContractClauseSeverity.WARNING -> MaterialTheme.colorScheme.tertiary to MaterialTheme.colorScheme.tertiary.copy(alpha = 0.15f)
        ContractClauseSeverity.INFO -> MaterialTheme.colorScheme.secondary to MaterialTheme.colorScheme.secondary.copy(alpha = 0.14f)
    }

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isReviewed) {
                MaterialTheme.colorScheme.surfaceContainerLow
            } else {
                MaterialTheme.colorScheme.surface
            }
        ),
        border = BorderStroke(
            1.dp,
            if (isReviewed) MaterialTheme.colorScheme.outlineVariant else accent.copy(alpha = 0.35f)
        ),
        modifier = Modifier.fillMaxWidth()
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
                Checkbox(
                    checked = isReviewed,
                    onCheckedChange = { onToggleReviewed() },
                    modifier = Modifier.testTag("contract_clause_reviewed_$index")
                )
                Text(
                    text = clause.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = if (isReviewed) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Surface(
                    color = badgeBg,
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = when (clause.severity) {
                                ContractClauseSeverity.CRITICAL -> Icons.Rounded.ErrorOutline
                                ContractClauseSeverity.WARNING -> Icons.Rounded.WarningAmber
                                ContractClauseSeverity.INFO -> Icons.Rounded.Info
                            },
                            contentDescription = null,
                            tint = accent,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = clause.severity.label,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = accent
                        )
                    }
                }
            }

            if (clause.excerpt.isNotBlank()) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "\"${clause.excerpt}\"",
                        style = MaterialTheme.typography.bodySmall,
                        fontStyle = FontStyle.Italic,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                    )
                }
            }

            if (clause.explanation.isNotBlank()) {
                Text(
                    text = clause.explanation,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            if (clause.recommendation.isNotBlank()) {
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Öneri: ${clause.recommendation}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                    )
                }
            }

            if (revisionDraft != null) {
                Surface(
                    color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.35f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.35f)),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Önerilen Revize Madde",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.tertiary
                            )
                            TextButton(
                                onClick = {
                                    val copyAll = buildString {
                                        if (revisionDraft.proposedClause.isNotBlank()) {
                                            appendLine("Önerilen Madde:")
                                            appendLine(revisionDraft.proposedClause)
                                            appendLine()
                                        }
                                        if (revisionDraft.replyMessage.isNotBlank()) {
                                            appendLine("Yanıt Mesajı:")
                                            append(revisionDraft.replyMessage)
                                        }
                                    }.trim()
                                    onCopyText(copyAll)
                                },
                                modifier = Modifier.testTag("contract_copy_revision_$index")
                            ) {
                                Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(14.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Kopyala", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                        if (revisionDraft.proposedClause.isNotBlank()) {
                            Text(
                                text = revisionDraft.proposedClause,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        if (revisionDraft.rationale.isNotBlank()) {
                            Text(
                                text = "Gerekçe: ${revisionDraft.rationale}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (revisionDraft.replyMessage.isNotBlank()) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                            Text(
                                text = "Yanıt Taslağı: ${revisionDraft.replyMessage}",
                                style = MaterialTheme.typography.bodySmall,
                                fontStyle = FontStyle.Italic,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }

            FilledTonalButton(
                onClick = onRevise,
                enabled = !anyRevising,
                shape = RoundedCornerShape(10.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("contract_revise_clause_$index")
            ) {
                if (isRevising) {
                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Revizyon hazırlanıyor…", style = MaterialTheme.typography.labelMedium)
                } else {
                    Icon(Icons.Rounded.EditNote, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (revisionDraft != null) "Revizyonu Yenile" else "Revizyon & Yanıt Öner",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}
